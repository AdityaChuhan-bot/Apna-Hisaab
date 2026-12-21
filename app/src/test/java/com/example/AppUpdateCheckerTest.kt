package com.example

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsDataStore
import com.example.data.update.ApkDownloadResult
import com.example.data.update.ApkDownloadState
import com.example.data.update.ApkPackageVerifier
import com.example.data.update.AppUpdateManager
import com.example.data.update.ConnectivityObserver
import com.example.data.update.GitHubReleaseInfo
import com.example.data.update.GitHubReleaseParser
import com.example.data.update.ReleaseFetchResponse
import com.example.data.update.ReleaseHttpClient
import com.example.data.update.ReleaseParseResult
import com.example.data.update.UpdateCheckResult
import com.example.data.update.UpdateNotificationHelper
import com.example.data.update.UpdateNotifier
import com.example.data.update.VersionComparator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateCheckerTest {

    private lateinit var context: Context
    private lateinit var settingsDataStore: SettingsDataStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        settingsDataStore = SettingsDataStore(context)
        runBlocking { settingsDataStore.clearUpdateCheckState() }
        File(context.cacheDir, AppUpdateManager.UPDATES_SUBDIR).deleteRecursively()
    }

    // =========================================================================
    // 1. VERSION COMPARISON TESTS
    // =========================================================================

    @Test
    fun versionComparator_handlesSemVerPrefixesAndOrdering() {
        assertTrue(VersionComparator.isRemoteNewer("1.0.0", "v1.0.2"))
        assertTrue(VersionComparator.isRemoteNewer("v1.0.0", "1.1.0"))
        assertTrue(VersionComparator.isRemoteNewer("1.0.0", "V2.0.0"))
        assertTrue(VersionComparator.isRemoteNewer("1.0.2-beta.1", "v1.0.2"))

        // Equal or older must NEVER notify
        assertFalse(VersionComparator.isRemoteNewer("1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isRemoteNewer("1.0.0", "v1.0.0"))
        assertFalse(VersionComparator.isRemoteNewer("1.2.0", "v1.0.9"))
        assertFalse(VersionComparator.isRemoteNewer("1.0.2", "v1.0.2-rc.1"))
    }

    @Test
    fun versionComparator_handlesBuildTagsAndMalformedTagsSafely() {
        assertTrue(VersionComparator.isRemoteNewer("1.0.0", "build-12", installedVersionCode = 1L))
        assertFalse(VersionComparator.isRemoteNewer("1.0.0", "build-1", installedVersionCode = 1L))
        assertFalse(VersionComparator.isRemoteNewer("1.0.0", "build-2", installedVersionCode = 5L))

        // Malformed tags must safely return false and never throw
        val malformed = listOf("", "   ", "latest", "v", "v1", "v1.x.2", "build-abc", "build-0", "build--1", "1..2")
        for (tag in malformed) {
            assertFalse("Expected malformed tag '$tag' to be rejected", VersionComparator.isRemoteNewer("1.0.0", tag, 1L))
        }

        assertEquals("1.0.2", VersionComparator.displayVersion("v1.0.2"))
        assertEquals("build-14", VersionComparator.displayVersion("build-14"))
    }

    // =========================================================================
    // 2. GITHUB RELEASE API PARSING & SECURITY VALIDATION
    // =========================================================================

    @Test
    fun releaseParser_parsesSemVerAndCiBuildReleasesDynamically() {
        val semVerJson = buildReleaseJson(
            tag = "v1.2.0",
            name = "Apna Hisaab 1.2.0",
            body = "- Faster ledger search\n- Bug fixes",
            assetName = "Apna-Hisaab-v1.2.0-release.apk",
            downloadUrl = "https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases/download/v1.2.0/Apna-Hisaab-v1.2.0-release.apk",
            size = 18_432_000L
        )
        val parsed = GitHubReleaseParser.parseLatestReleaseJson(semVerJson)
        assertTrue(parsed is ReleaseParseResult.Success)
        val release = (parsed as ReleaseParseResult.Success).release
        assertEquals("v1.2.0", release.tagName)
        assertEquals("1.2.0", release.displayVersion)
        assertEquals("Apna-Hisaab-v1.2.0-release.apk", release.apkAssetName)
        assertEquals(18_432_000L, release.apkSizeBytes)

        val ciJson = buildReleaseJson(
            tag = "build-42",
            name = "Apna Hisaab Latest APK",
            body = "Automated debug build",
            assetName = "Apna-Hisaab-latest.apk",
            downloadUrl = "https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases/download/build-42/Apna-Hisaab-latest.apk",
            size = 22_000_000L
        )
        val parsedCi = GitHubReleaseParser.parseLatestReleaseJson(ciJson)
        assertTrue(parsedCi is ReleaseParseResult.Success)
        assertEquals("build-42", (parsedCi as ReleaseParseResult.Success).release.tagName)
    }

    @Test
    fun releaseParser_rejectsMalformedJsonMissingApkDraftAndUntrustedUrls() {
        assertTrue(GitHubReleaseParser.parseLatestReleaseJson("") is ReleaseParseResult.Failure)
        assertTrue(GitHubReleaseParser.parseLatestReleaseJson("{not valid json") is ReleaseParseResult.Failure)

        // Missing APK asset (only a .txt attached)
        val noApkJson = buildReleaseJson(
            tag = "v1.3.0",
            name = "No APK",
            body = "Notes",
            assetName = "checksums.txt",
            downloadUrl = "https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases/download/v1.3.0/checksums.txt"
        )
        assertTrue(GitHubReleaseParser.parseLatestReleaseJson(noApkJson) is ReleaseParseResult.Failure)

        // Untrusted non-GitHub host or insecure HTTP
        assertFalse(GitHubReleaseParser.isTrustedGitHubApkUrl("http://github.com/AdityaChuhan-bot/Apna-Hisaab/releases/download/v1.2.0/app.apk"))
        assertFalse(GitHubReleaseParser.isTrustedGitHubApkUrl("https://evil.example.com/ApnaHisaab.apk"))
        assertFalse(GitHubReleaseParser.isTrustedGitHubApkUrl("https://github.com/OtherUser/OtherRepo/releases/download/v1.2.0/app.apk"))
        assertTrue(GitHubReleaseParser.isTrustedGitHubApkUrl("https://objects.githubusercontent.com/github-production-release-asset/123", allowRedirectHosts = true))

        val untrustedAssetJson = buildReleaseJson(
            tag = "v1.4.0",
            name = "Untrusted",
            body = "Notes",
            assetName = "ApnaHisaab.apk",
            downloadUrl = "https://evil.example.com/ApnaHisaab.apk"
        )
        assertTrue(GitHubReleaseParser.parseLatestReleaseJson(untrustedAssetJson) is ReleaseParseResult.Failure)
    }

    // =========================================================================
    // 3. UPDATE CHECKER LIFECYCLE, THROTTLING, DEDUPLICATION & CONNECTIVITY
    // =========================================================================

    @Test
    fun updateManager_offlineAndRateLimitHandledGracefullyWithoutCrashing() = runBlocking {
        val fakeClient = FakeReleaseHttpClient(ReleaseFetchResponse.RateLimited(retryAfterSeconds = 120L))
        val fakeNet = FakeConnectivityObserver(online = false)
        val fakeNotifier = FakeUpdateNotifier()

        val manager = createManager(
            httpClient = fakeClient,
            connectivity = fakeNet,
            notifier = fakeNotifier
        )

        // Offline: must not call HTTP client at all
        val offlineResult = manager.checkForUpdates(force = true)
        assertTrue(offlineResult is UpdateCheckResult.Offline)
        assertEquals(0, fakeClient.fetchCount)
        assertEquals(0, fakeClient.downloadCount)

        // Online + HTTP 429 rate limited: returns RateLimited cleanly
        fakeNet.online = true
        val rateLimited = manager.checkForUpdates(force = true)
        assertTrue(rateLimited is UpdateCheckResult.RateLimited)
        assertEquals(120L, (rateLimited as UpdateCheckResult.RateLimited).retryAfterSeconds)
        assertEquals(0, fakeNotifier.notifiedTags.size)
        assertEquals(0, fakeClient.downloadCount)
    }

    @Test
    fun updateManager_notifiesOncePerReleaseRespectsThrottleAndNeverAutoDownloads() = runBlocking {
        val releaseJson = buildReleaseJson(
            tag = "v1.5.0",
            name = "Apna Hisaab v1.5.0",
            body = "Liquid glass polish & update checker",
            assetName = "Apna-Hisaab-v1.5.0.apk",
            downloadUrl = "https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases/download/v1.5.0/Apna-Hisaab-v1.5.0.apk"
        )
        val fakeClient = FakeReleaseHttpClient(ReleaseFetchResponse.Success(releaseJson))
        val fakeNet = FakeConnectivityObserver(online = true)
        val fakeNotifier = FakeUpdateNotifier()
        var currentTime = 1_750_000_000_000L

        val manager = createManager(
            httpClient = fakeClient,
            connectivity = fakeNet,
            notifier = fakeNotifier,
            clock = { currentTime }
        )

        // 1. First automatic check: fetches API, notifies ONCE, NEVER downloads
        val first = manager.checkForUpdates(force = false)
        assertTrue(first is UpdateCheckResult.UpdateAvailable)
        assertEquals(1, fakeClient.fetchCount)
        assertEquals(listOf("v1.5.0"), fakeNotifier.notifiedTags)
        assertEquals(0, fakeClient.downloadCount)

        // 2. Second automatic check 10 minutes later: throttled (no new API call, no duplicate notification)
        currentTime += 10L * 60L * 1000L
        val second = manager.checkForUpdates(force = false)
        assertTrue(second is UpdateCheckResult.UpdateAvailable)
        assertEquals(1, fakeClient.fetchCount)
        assertEquals(listOf("v1.5.0"), fakeNotifier.notifiedTags)

        // 3. Manual forced check for SAME tag: hits API, still does NOT notify a second time!
        val manualSame = manager.checkForUpdates(force = true)
        assertTrue(manualSame is UpdateCheckResult.UpdateAvailable)
        assertEquals(2, fakeClient.fetchCount)
        assertEquals(listOf("v1.5.0"), fakeNotifier.notifiedTags)
        assertEquals(0, fakeClient.downloadCount)

        // 4. After 7 hours with a brand-new release tag v1.6.0: notifies for the new tag
        currentTime += 7L * 60L * 60L * 1000L
        fakeClient.nextFetchResponse = ReleaseFetchResponse.Success(
            buildReleaseJson(
                tag = "v1.6.0",
                name = "Apna Hisaab v1.6.0",
                body = "New features",
                assetName = "Apna-Hisaab-v1.6.0.apk",
                downloadUrl = "https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases/download/v1.6.0/Apna-Hisaab-v1.6.0.apk"
            )
        )
        val newer = manager.checkForUpdates(force = false)
        assertTrue(newer is UpdateCheckResult.UpdateAvailable)
        assertEquals(3, fakeClient.fetchCount)
        assertEquals(listOf("v1.5.0", "v1.6.0"), fakeNotifier.notifiedTags)
    }

    @Test
    fun updateManager_upToDateCancelsNotificationAndNeverNotifies() = runBlocking {
        val sameVersionJson = buildReleaseJson(
            tag = "v1.0.0",
            name = "Apna Hisaab v1.0.0",
            body = "Current release",
            assetName = "Apna-Hisaab-v1.0.0.apk",
            downloadUrl = "https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases/download/v1.0.0/Apna-Hisaab-v1.0.0.apk"
        )
        val fakeClient = FakeReleaseHttpClient(ReleaseFetchResponse.Success(sameVersionJson))
        val fakeNet = FakeConnectivityObserver(online = true)
        val fakeNotifier = FakeUpdateNotifier()

        val manager = createManager(
            httpClient = fakeClient,
            connectivity = fakeNet,
            notifier = fakeNotifier,
            installedVersionName = "1.0.0"
        )

        val result = manager.checkForUpdates(force = true)
        assertTrue(result is UpdateCheckResult.UpToDate)
        assertTrue(fakeNotifier.notifiedTags.isEmpty())
        assertEquals(1, fakeNotifier.cancelCount)
    }

    @Test
    fun updateManager_connectivityRestoredTriggersAutomaticCheck() = runBlocking {
        val releaseJson = buildReleaseJson(
            tag = "v1.7.0",
            name = "Apna Hisaab v1.7.0",
            body = "Connectivity return release",
            assetName = "Apna-Hisaab-v1.7.0.apk",
            downloadUrl = "https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases/download/v1.7.0/Apna-Hisaab-v1.7.0.apk"
        )
        val fakeClient = FakeReleaseHttpClient(ReleaseFetchResponse.Success(releaseJson))
        val fakeNet = FakeConnectivityObserver(online = false)
        val fakeNotifier = FakeUpdateNotifier()

        val manager = createManager(
            httpClient = fakeClient,
            connectivity = fakeNet,
            notifier = fakeNotifier
        )
        manager.startMonitoringConnectivity()

        assertEquals(0, fakeClient.fetchCount)
        assertFalse(manager.uiState.value.isOnline)

        // Simulate internet returning
        fakeNet.emitOnline(true)

        val resolvedState = kotlinx.coroutines.withTimeout(5_000L) {
            manager.uiState.first { it.checkResult is UpdateCheckResult.UpdateAvailable }
        }

        assertTrue(resolvedState.isOnline)
        assertEquals(1, fakeClient.fetchCount)
        assertEquals(listOf("v1.7.0"), fakeNotifier.notifiedTags)
        assertEquals(0, fakeClient.downloadCount)
    }

    // =========================================================================
    // 4. MANUAL DOWNLOAD, PACKAGE VERIFICATION & FILEPROVIDER INSTALL INTENT
    // =========================================================================

    @Test
    fun manualDownload_verifiesPackageRejectsMismatchAndBuildsInstallIntentOnValidApk() = runBlocking {
        val release = GitHubReleaseInfo(
            tagName = "v1.5.0",
            displayVersion = "1.5.0",
            releaseName = "Apna Hisaab v1.5.0",
            releaseNotes = "Release notes",
            apkAssetName = "Apna-Hisaab-v1.5.0.apk",
            apkDownloadUrl = "https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases/download/v1.5.0/Apna-Hisaab-v1.5.0.apk",
            apkSizeBytes = 1024L,
            publishedAt = "2026-03-01T10:00:00Z",
            htmlUrl = "https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases/tag/v1.5.0"
        )

        // Case A: APK fails package verification -> must delete file and return Failed
        val badClient = FakeReleaseHttpClient(ReleaseFetchResponse.NotFound)
        val badManager = createManager(
            httpClient = badClient,
            connectivity = FakeConnectivityObserver(online = true),
            notifier = FakeUpdateNotifier(),
            apkVerifier = object : ApkPackageVerifier {
                override fun verifyApkMatchesPackage(apkFile: File, expectedPackageName: String): Boolean = false
            }
        )
        val failedState = badManager.downloadAndVerifyApk(release)
        assertTrue(failedState is ApkDownloadState.Failed)
        assertFalse(File(context.cacheDir, "${AppUpdateManager.UPDATES_SUBDIR}/${AppUpdateManager.UPDATE_APK_FILENAME}").exists())

        // Case B: APK matches Apna Hisaab package -> ReadyToInstall + valid FileProvider install Intent
        val goodClient = FakeReleaseHttpClient(ReleaseFetchResponse.NotFound)
        val goodManager = createManager(
            httpClient = goodClient,
            connectivity = FakeConnectivityObserver(online = true),
            notifier = FakeUpdateNotifier(),
            apkVerifier = object : ApkPackageVerifier {
                override fun verifyApkMatchesPackage(apkFile: File, expectedPackageName: String): Boolean =
                    apkFile.exists() && expectedPackageName == context.packageName
            }
        )
        val readyState = goodManager.downloadAndVerifyApk(release)
        assertTrue(readyState is ApkDownloadState.ReadyToInstall)
        val ready = readyState as ApkDownloadState.ReadyToInstall
        assertTrue(File(ready.apkFilePath).exists())

        val installIntent = goodManager.createInstallIntent(ready.apkFilePath)
        assertNotNull(installIntent)
        assertEquals(Intent.ACTION_VIEW, installIntent!!.action)
        assertEquals("application/vnd.android.package-archive", installIntent.type)
        assertEquals("content", installIntent.data?.scheme)
        assertTrue((installIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
    }

    @Test
    fun notificationHelper_postsExactTitleBodyAndDeepLinkExtra() {
        val helper = UpdateNotificationHelper(context)
        val release = GitHubReleaseInfo(
            tagName = "v1.2.3",
            displayVersion = "1.2.3",
            releaseName = "Apna Hisaab 1.2.3",
            releaseNotes = "Fixes",
            apkAssetName = "Apna-Hisaab.apk",
            apkDownloadUrl = "https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases/download/v1.2.3/Apna-Hisaab.apk",
            apkSizeBytes = 1000L,
            publishedAt = "2026-03-01T10:00:00Z",
            htmlUrl = "https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases/tag/v1.2.3"
        )

        val appShadow = Shadows.shadowOf(context as android.app.Application)
        appShadow.grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

        val posted = helper.showUpdateAvailableNotification(release)
        assertTrue(posted)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)
        val notification = shadowNm.getNotification(UpdateNotificationHelper.NOTIFICATION_ID)
        assertNotNull(notification)
        assertEquals(
            "Apna Hisaab update available",
            notification.extras.getString(android.app.Notification.EXTRA_TITLE)
        )
        assertEquals(
            "Version 1.2.3 is ready to download.",
            notification.extras.getString(android.app.Notification.EXTRA_TEXT)
        )
        val pendingIntentShadow = Shadows.shadowOf(notification.contentIntent)
        assertTrue(
            pendingIntentShadow.savedIntent.getBooleanExtra(
                UpdateNotificationHelper.EXTRA_OPEN_UPDATES,
                false
            )
        )
    }

    // =========================================================================
    // HELPERS & TEST DOUBLES
    // =========================================================================

    private fun createManager(
        httpClient: ReleaseHttpClient,
        connectivity: ConnectivityObserver,
        notifier: UpdateNotifier,
        apkVerifier: ApkPackageVerifier = object : ApkPackageVerifier {
            override fun verifyApkMatchesPackage(apkFile: File, expectedPackageName: String): Boolean = true
        },
        installedVersionName: String = "1.0.0",
        installedVersionCode: Long = 1L,
        clock: () -> Long = { 1_750_000_000_000L }
    ): AppUpdateManager = AppUpdateManager(
        context = context,
        settingsDataStore = settingsDataStore,
        notifier = notifier,
        httpClient = httpClient,
        connectivityObserver = connectivity,
        apkVerifier = apkVerifier,
        installedVersionName = installedVersionName,
        installedVersionCode = installedVersionCode,
        clock = clock,
        ioDispatcher = Dispatchers.Unconfined,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    )

    private fun buildReleaseJson(
        tag: String,
        name: String,
        body: String,
        assetName: String,
        downloadUrl: String,
        size: Long = 10_000_000L
    ): String {
        val escapedBody = body.replace("\n", "\\n")
        return """
            {
              "tag_name": "$tag",
              "name": "$name",
              "body": "$escapedBody",
              "draft": false,
              "published_at": "2026-03-01T12:00:00Z",
              "html_url": "https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases/tag/$tag",
              "assets": [
                {
                  "name": "$assetName",
                  "content_type": "application/vnd.android.package-archive",
                  "size": $size,
                  "browser_download_url": "$downloadUrl"
                }
              ]
            }
        """.trimIndent()
    }

    private class FakeReleaseHttpClient(
        var nextFetchResponse: ReleaseFetchResponse
    ) : ReleaseHttpClient {
        var fetchCount = 0
        var downloadCount = 0

        override suspend fun fetchLatestReleaseJson(url: String): ReleaseFetchResponse {
            fetchCount++
            return nextFetchResponse
        }

        override suspend fun downloadApk(
            url: String,
            destinationFile: File,
            onProgress: (bytesDownloaded: Long, totalBytes: Long) -> Unit
        ): ApkDownloadResult {
            downloadCount++
            destinationFile.parentFile?.mkdirs()
            val bytes = "FAKE_APK_PAYLOAD_BYTES".toByteArray()
            destinationFile.writeBytes(bytes)
            onProgress(bytes.size.toLong(), bytes.size.toLong())
            return ApkDownloadResult.Success(bytes.size.toLong())
        }
    }

    private class FakeConnectivityObserver(
        var online: Boolean
    ) : ConnectivityObserver {
        private var callback: ((Boolean) -> Unit)? = null

        override fun isInternetAvailable(): Boolean = online

        override fun register(onConnectivityChanged: (isOnline: Boolean) -> Unit) {
            callback = onConnectivityChanged
        }

        override fun unregister() {
            callback = null
        }

        fun emitOnline(isOnline: Boolean) {
            online = isOnline
            callback?.invoke(isOnline)
        }
    }

    private class FakeUpdateNotifier : UpdateNotifier {
        val notifiedTags = mutableListOf<String>()
        var cancelCount = 0

        override fun showUpdateAvailableNotification(release: GitHubReleaseInfo): Boolean {
            notifiedTags.add(release.tagName)
            return true
        }

        override fun cancelUpdateNotification() {
            cancelCount++
        }
    }
}
