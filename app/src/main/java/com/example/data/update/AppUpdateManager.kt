package com.example.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.local.AppSettings
import com.example.data.local.SettingsDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

sealed interface ReleaseFetchResponse {
    data class Success(val body: String) : ReleaseFetchResponse
    data class RateLimited(val retryAfterSeconds: Long? = null) : ReleaseFetchResponse
    data object NotFound : ReleaseFetchResponse
    data class HttpError(val code: Int, val message: String) : ReleaseFetchResponse
    data class NetworkError(val message: String) : ReleaseFetchResponse
}

sealed interface ApkDownloadResult {
    data class Success(val totalBytes: Long) : ApkDownloadResult
    data class Failure(val message: String) : ApkDownloadResult
}

interface ReleaseHttpClient {
    suspend fun fetchLatestReleaseJson(url: String): ReleaseFetchResponse

    suspend fun downloadApk(
        url: String,
        destinationFile: File,
        onProgress: (bytesDownloaded: Long, totalBytes: Long) -> Unit
    ): ApkDownloadResult
}

interface ConnectivityObserver {
    fun isInternetAvailable(): Boolean
    fun register(onConnectivityChanged: (isOnline: Boolean) -> Unit)
    fun unregister()
}

interface ApkPackageVerifier {
    fun verifyApkMatchesPackage(apkFile: File, expectedPackageName: String): Boolean
}

class HttpURLConnectionReleaseClient(
    private val userAgent: String = "ApnaHisaab-Android/${BuildConfig.VERSION_NAME}",
    private val connectTimeoutMs: Int = 12_000,
    private val readTimeoutMs: Int = 20_000
) : ReleaseHttpClient {

    companion object {
        private const val MAX_REDIRECTS = 5
        private const val MAX_APK_SIZE_BYTES = 250L * 1024L * 1024L // 250 MB safety cap
        private const val BUFFER_SIZE = 16 * 1024
    }

    override suspend fun fetchLatestReleaseJson(url: String): ReleaseFetchResponse =
        withContext(Dispatchers.IO) {
            if (!url.startsWith("https://", ignoreCase = true)) {
                return@withContext ReleaseFetchResponse.NetworkError("Only HTTPS update endpoints are allowed.")
            }

            var connection: HttpURLConnection? = null
            try {
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = connectTimeoutMs
                    readTimeout = readTimeoutMs
                    instanceFollowRedirects = true
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                    setRequestProperty("User-Agent", userAgent)
                }

                val statusCode = connection.responseCode
                when {
                    statusCode in 200..299 -> {
                        val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        ReleaseFetchResponse.Success(body)
                    }
                    statusCode == 404 -> ReleaseFetchResponse.NotFound
                    statusCode == 429 || (statusCode == 403 && isRateLimitResponse(connection)) -> {
                        ReleaseFetchResponse.RateLimited(parseRetryAfterSeconds(connection))
                    }
                    statusCode == 403 -> {
                        ReleaseFetchResponse.HttpError(
                            code = statusCode,
                            message = "GitHub temporarily rejected the update request (HTTP 403)."
                        )
                    }
                    else -> {
                        ReleaseFetchResponse.HttpError(
                            code = statusCode,
                            message = "GitHub Releases returned HTTP $statusCode. Please try again later."
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (ioe: IOException) {
                ReleaseFetchResponse.NetworkError(
                    ioe.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Unable to reach GitHub. Check your internet connection."
                )
            } catch (e: Exception) {
                ReleaseFetchResponse.NetworkError(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Unexpected error while checking for updates."
                )
            } finally {
                connection?.disconnect()
            }
        }

    override suspend fun downloadApk(
        url: String,
        destinationFile: File,
        onProgress: (bytesDownloaded: Long, totalBytes: Long) -> Unit
    ): ApkDownloadResult = withContext(Dispatchers.IO) {
        if (!GitHubReleaseParser.isTrustedGitHubApkUrl(url, allowRedirectHosts = false)) {
            return@withContext ApkDownloadResult.Failure("Download blocked: untrusted release URL.")
        }

        var currentUrl = url
        var redirects = 0

        while (redirects <= MAX_REDIRECTS) {
            currentCoroutineContext().ensureActive()
            if (!GitHubReleaseParser.isTrustedGitHubApkUrl(currentUrl, allowRedirectHosts = redirects > 0)) {
                return@withContext ApkDownloadResult.Failure("Download blocked: redirected to an unverified host.")
            }

            var connection: HttpURLConnection? = null
            try {
                connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = connectTimeoutMs
                    readTimeout = 30_000
                    instanceFollowRedirects = false
                    setRequestProperty("Accept", "application/octet-stream")
                    setRequestProperty("User-Agent", userAgent)
                }

                val code = connection.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = connection.getHeaderField("Location")?.trim().orEmpty()
                    connection.disconnect()
                    if (location.isBlank()) {
                        return@withContext ApkDownloadResult.Failure("Invalid redirect received while downloading APK.")
                    }
                    currentUrl = resolveRedirectUrl(currentUrl, location)
                    redirects++
                    continue
                }

                if (code !in 200..299) {
                    return@withContext ApkDownloadResult.Failure(
                        "Failed to download update (HTTP $code). Please try again."
                    )
                }

                val totalBytes = connection.contentLengthLong.coerceAtLeast(-1L)
                if (totalBytes > MAX_APK_SIZE_BYTES) {
                    return@withContext ApkDownloadResult.Failure("APK file size exceeds the allowed safety limit.")
                }

                destinationFile.parentFile?.mkdirs()
                var bytesReadTotal = 0L
                var lastProgressEmitBytes = 0L
                val buffer = ByteArray(BUFFER_SIZE)

                connection.inputStream.use { input ->
                    FileOutputStream(destinationFile).use { output ->
                        onProgress(0L, totalBytes)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            bytesReadTotal += read
                            if (bytesReadTotal > MAX_APK_SIZE_BYTES) {
                                return@withContext ApkDownloadResult.Failure("Downloaded APK exceeded safety limit.")
                            }
                            if (bytesReadTotal - lastProgressEmitBytes >= 64 * 1024 ||
                                (totalBytes > 0L && bytesReadTotal >= totalBytes)
                            ) {
                                lastProgressEmitBytes = bytesReadTotal
                                onProgress(bytesReadTotal, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }

                if (bytesReadTotal <= 0L) {
                    return@withContext ApkDownloadResult.Failure("Downloaded APK file was empty.")
                }

                onProgress(bytesReadTotal, if (totalBytes > 0L) totalBytes else bytesReadTotal)
                return@withContext ApkDownloadResult.Success(bytesReadTotal)
            } catch (ce: CancellationException) {
                throw ce
            } catch (ioe: IOException) {
                return@withContext ApkDownloadResult.Failure(
                    ioe.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Network error interrupted the download. Please retry."
                )
            } catch (e: Exception) {
                return@withContext ApkDownloadResult.Failure(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Unable to download update package."
                )
            } finally {
                connection?.disconnect()
            }
        }

        ApkDownloadResult.Failure("Too many redirects while downloading APK.")
    }

    private fun resolveRedirectUrl(baseUrl: String, location: String): String {
        return try {
            URI(baseUrl).resolve(location).toString()
        } catch (_: Exception) {
            location
        }
    }

    private fun isRateLimitResponse(connection: HttpURLConnection): Boolean {
        val remaining = connection.getHeaderField("X-RateLimit-Remaining")?.trim()
        val retryAfter = connection.getHeaderField("Retry-After")?.trim()
        return remaining == "0" || !retryAfter.isNullOrBlank()
    }

    private fun parseRetryAfterSeconds(connection: HttpURLConnection): Long? {
        connection.getHeaderField("Retry-After")?.trim()?.toLongOrNull()?.let { seconds ->
            if (seconds > 0L) return seconds
        }
        val resetEpochSeconds = connection.getHeaderField("X-RateLimit-Reset")?.trim()?.toLongOrNull()
        if (resetEpochSeconds != null) {
            val nowSeconds = System.currentTimeMillis() / 1000L
            val delta = resetEpochSeconds - nowSeconds
            if (delta > 0L) return delta
        }
        return null
    }
}

class AndroidConnectivityObserver(
    private val context: Context
) : ConnectivityObserver {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private var activeCallback: ConnectivityManager.NetworkCallback? = null

    override fun isInternetAvailable(): Boolean {
        val cm = connectivityManager ?: return false
        return runCatching {
            val activeNetwork = cm.activeNetwork ?: return false
            val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
            val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            if (!hasInternet) return false
            val hasTransport = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
            hasTransport
        }.getOrDefault(false)
    }

    override fun register(onConnectivityChanged: (isOnline: Boolean) -> Unit) {
        val cm = connectivityManager ?: return
        if (activeCallback != null) return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                onConnectivityChanged(true)
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val online = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                onConnectivityChanged(online)
            }

            override fun onLost(network: Network) {
                onConnectivityChanged(isInternetAvailable())
            }
        }
        runCatching {
            cm.registerDefaultNetworkCallback(callback)
            activeCallback = callback
        }
    }

    override fun unregister() {
        val cm = connectivityManager ?: return
        val callback = activeCallback ?: return
        runCatching {
            cm.unregisterNetworkCallback(callback)
        }
        activeCallback = null
    }
}

class AndroidApkPackageVerifier(
    private val context: Context
) : ApkPackageVerifier {

    override fun verifyApkMatchesPackage(apkFile: File, expectedPackageName: String): Boolean {
        if (!apkFile.exists() || !apkFile.isFile || apkFile.length() <= 0L) return false
        return runCatching {
            val pm = context.packageManager
            @Suppress("DEPRECATION")
            val flags = PackageManager.GET_SIGNATURES
            @Suppress("DEPRECATION")
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
                ?: return@runCatching false
            @Suppress("DEPRECATION")
            val installedInfo = pm.getPackageInfo(expectedPackageName, flags)
            @Suppress("DEPRECATION")
            val archiveSignatures = archiveInfo.signatures?.toSet().orEmpty()
            @Suppress("DEPRECATION")
            val installedSignatures = installedInfo.signatures?.toSet().orEmpty()
            val newer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                archiveInfo.longVersionCode > installedInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                (archiveInfo.versionCode > installedInfo.versionCode)
            }
            archiveInfo.packageName == expectedPackageName &&
                archiveSignatures.isNotEmpty() && archiveSignatures == installedSignatures && newer
        }.getOrDefault(false)
    }
}

/**
 * Notification-only GitHub Release Update Checker and manual-only APK downloader/installer bridge.
 *
 * Guarantees:
 * - Checks `AdityaChuhan-bot/Khatapro` latest release on launch and when connectivity returns,
 *   throttled by [AUTO_CHECK_INTERVAL_MS] to prevent excessive GitHub API requests.
 * - Never auto-downloads or auto-installs an APK. Downloads occur ONLY when [startDownload] is
 *   explicitly triggered by the user.
 * - Never notifies more than once for the same release tag.
 * - Verifies HTTPS GitHub hosts on download & redirects and checks packageName match before
 *   handing off to Android's system PackageInstaller via FileProvider.
 */
class AppUpdateManager(
    private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val notifier: UpdateNotifier = UpdateNotificationHelper(context),
    private val httpClient: ReleaseHttpClient = HttpURLConnectionReleaseClient(),
    private val connectivityObserver: ConnectivityObserver = AndroidConnectivityObserver(context),
    private val apkVerifier: ApkPackageVerifier = AndroidApkPackageVerifier(context),
    private val installedVersionName: String = BuildConfig.VERSION_NAME,
    private val installedVersionCode: Long = BuildConfig.VERSION_CODE.toLong(),
    private val clock: () -> Long = System::currentTimeMillis,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {

    companion object {
        /** Minimum interval between automatic GitHub API update checks (6 hours). */
        const val AUTO_CHECK_INTERVAL_MS: Long = 6L * 60L * 60L * 1000L
        const val UPDATES_SUBDIR: String = "updates"
        const val UPDATE_APK_FILENAME: String = "khatapro_update.apk"
        const val UPDATE_APK_PART_FILENAME: String = "khatapro_update.apk.part"
    }

    private val initialOnline = connectivityObserver.isInternetAvailable()
    private val _uiState = MutableStateFlow(
        UpdateUiState(
            installedVersionName = installedVersionName,
            installedVersionCode = installedVersionCode,
            isOnline = initialOnline
        )
    )
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    private val checkInProgress = AtomicBoolean(false)
    private var downloadJob: Job? = null
    private var wasOnline = initialOnline

    init {
        scope.launch(ioDispatcher) {
            hydrateFromSettings()
        }
    }

    private suspend fun hydrateFromSettings() {
        runCatching {
            val settings = settingsDataStore.settingsFlow.first()
            val cachedRelease = settings.toCachedReleaseOrNull()
            val hydratedResult = when {
                cachedRelease != null && VersionComparator.isRemoteNewer(
                    installedVersionName = installedVersionName,
                    remoteTag = cachedRelease.tagName,
                    installedVersionCode = installedVersionCode
                ) -> UpdateCheckResult.UpdateAvailable(cachedRelease)
                settings.lastUpdateCheckMillis > 0L -> UpdateCheckResult.UpToDate(cachedRelease)
                else -> null
            }

            _uiState.update { current ->
                current.copy(
                    lastCheckedMillis = settings.lastUpdateCheckMillis,
                    isOnline = connectivityObserver.isInternetAvailable(),
                    checkResult = current.checkResult ?: hydratedResult
                )
            }
        }
    }

    fun startMonitoringConnectivity() {
        if (BuildConfig.QA_BUILD) return
        connectivityObserver.register { online ->
            val becameOnline = online && !wasOnline
            wasOnline = online
            _uiState.update { it.copy(isOnline = online) }
            if (becameOnline) {
                scope.launch(ioDispatcher) {
                    checkForUpdates(force = false)
                }
            }
        }
    }

    fun stopMonitoringConnectivity() {
        connectivityObserver.unregister()
    }

    fun checkForUpdatesOnLaunch() {
        if (BuildConfig.QA_BUILD) return
        scope.launch(ioDispatcher) {
            checkForUpdates(force = false)
        }
    }

    fun checkForUpdatesManual() {
        scope.launch(ioDispatcher) {
            checkForUpdates(force = true)
        }
    }

    /**
     * Checks GitHub Releases API for a newer version.
     * - When [force] is false, respects [AUTO_CHECK_INTERVAL_MS] throttling.
     * - Never starts an APK download.
     */
    suspend fun checkForUpdates(force: Boolean): UpdateCheckResult {
        if (BuildConfig.QA_BUILD) {
            val result = UpdateCheckResult.Error("Updates are disabled for the QA test app. Download a new QA build from Actions.")
            _uiState.update { it.copy(isChecking = false, checkResult = result) }
            return result
        }
        val online = connectivityObserver.isInternetAvailable()
        _uiState.update { it.copy(isOnline = online) }

        if (!online) {
            val existingAvailable = _uiState.value.checkResult as? UpdateCheckResult.UpdateAvailable
            val result = if (force || existingAvailable == null) {
                UpdateCheckResult.Offline
            } else {
                existingAvailable
            }
            _uiState.update { it.copy(isChecking = false, checkResult = result) }
            return result
        }

        if (!checkInProgress.compareAndSet(false, true)) {
            return _uiState.value.checkResult ?: UpdateCheckResult.UpToDate()
        }

        return try {
            val settings = settingsDataStore.settingsFlow.first()
            val now = clock()
            val elapsed = now - settings.lastUpdateCheckMillis

            if (!force && settings.lastUpdateCheckMillis > 0L && elapsed in 0L until AUTO_CHECK_INTERVAL_MS) {
                val cached = settings.toCachedReleaseOrNull()
                val cachedResult = if (cached != null && VersionComparator.isRemoteNewer(
                        installedVersionName = installedVersionName,
                        remoteTag = cached.tagName,
                        installedVersionCode = installedVersionCode
                    )
                ) {
                    UpdateCheckResult.UpdateAvailable(cached)
                } else {
                    UpdateCheckResult.UpToDate(cached)
                }
                _uiState.update {
                    it.copy(
                        isChecking = false,
                        lastCheckedMillis = settings.lastUpdateCheckMillis,
                        checkResult = cachedResult
                    )
                }
                return cachedResult
            }

            _uiState.update { it.copy(isChecking = true) }

            val response = withContext(ioDispatcher) {
                httpClient.fetchLatestReleaseJson(GitHubReleaseParser.LATEST_RELEASE_API_URL)
            }

            val finalResult: UpdateCheckResult = when (response) {
                is ReleaseFetchResponse.Success -> {
                    when (val parsed = GitHubReleaseParser.parseLatestReleaseJson(response.body)) {
                        is ReleaseParseResult.Success -> {
                            val release = parsed.release
                            settingsDataStore.recordUpdateCheck(
                                checkedAtMillis = now,
                                tagName = release.tagName,
                                releaseName = release.releaseName,
                                releaseNotes = release.releaseNotes,
                                apkAssetName = release.apkAssetName,
                                apkDownloadUrl = release.apkDownloadUrl,
                                apkSizeBytes = release.apkSizeBytes,
                                publishedAt = release.publishedAt,
                                htmlUrl = release.htmlUrl
                            )

                            val isNewer = VersionComparator.isRemoteNewer(
                                installedVersionName = installedVersionName,
                                remoteTag = release.tagName,
                                installedVersionCode = installedVersionCode
                            )

                            if (isNewer) {
                                if (settings.lastNotifiedUpdateTag != release.tagName) {
                                    val posted = notifier.showUpdateAvailableNotification(release)
                                    if (posted) {
                                        settingsDataStore.recordNotifiedUpdateTag(release.tagName)
                                    }
                                }
                                UpdateCheckResult.UpdateAvailable(release)
                            } else {
                                notifier.cancelUpdateNotification()
                                UpdateCheckResult.UpToDate(release)
                            }
                        }
                        is ReleaseParseResult.Failure -> {
                            UpdateCheckResult.Error(parsed.reason)
                        }
                    }
                }
                is ReleaseFetchResponse.NotFound -> {
                    settingsDataStore.recordUpdateCheck(checkedAtMillis = now)
                    notifier.cancelUpdateNotification()
                    UpdateCheckResult.UpToDate(null)
                }
                is ReleaseFetchResponse.RateLimited -> {
                    UpdateCheckResult.RateLimited(response.retryAfterSeconds)
                }
                is ReleaseFetchResponse.HttpError -> {
                    UpdateCheckResult.Error(response.message)
                }
                is ReleaseFetchResponse.NetworkError -> {
                    if (!connectivityObserver.isInternetAvailable()) {
                        UpdateCheckResult.Offline
                    } else {
                        UpdateCheckResult.Error(response.message)
                    }
                }
            }

            val updatedLastChecked = when (finalResult) {
                is UpdateCheckResult.UpdateAvailable,
                is UpdateCheckResult.UpToDate -> now
                else -> settings.lastUpdateCheckMillis
            }

            _uiState.update {
                it.copy(
                    isChecking = false,
                    lastCheckedMillis = updatedLastChecked,
                    checkResult = finalResult
                )
            }
            finalResult
        } catch (ce: CancellationException) {
            _uiState.update { it.copy(isChecking = false) }
            throw ce
        } catch (e: Exception) {
            val err = UpdateCheckResult.Error(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not check for updates right now."
            )
            _uiState.update { it.copy(isChecking = false, checkResult = err) }
            err
        } finally {
            checkInProgress.set(false)
        }
    }

    /**
     * Manual-only APK download trigger. Called strictly when the user taps the Update button.
     */
    fun startDownload(release: GitHubReleaseInfo) {
        if (downloadJob?.isActive == true) return
        downloadJob = scope.launch(ioDispatcher) {
            downloadAndVerifyApk(release)
        }
    }

    /**
     * Suspending manual download + package verification pipeline (also directly testable).
     */
    suspend fun downloadAndVerifyApk(release: GitHubReleaseInfo): ApkDownloadState {
        if (BuildConfig.QA_BUILD) {
            val failed = ApkDownloadState.Failed("Release updates are disabled for the QA test app.")
            _uiState.update { it.copy(downloadState = failed) }
            return failed
        }
        if (!connectivityObserver.isInternetAvailable()) {
            val failed = ApkDownloadState.Failed("No internet connection. Connect to Wi-Fi or mobile data and retry.")
            _uiState.update { it.copy(isOnline = false, downloadState = failed) }
            return failed
        }

        if (!GitHubReleaseParser.isTrustedGitHubApkUrl(release.apkDownloadUrl, allowRedirectHosts = false)) {
            val failed = ApkDownloadState.Failed("Blocked download: APK link is not from a verified GitHub release.")
            _uiState.update { it.copy(downloadState = failed) }
            return failed
        }

        val updatesDir = File(context.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }
        val partFile = File(updatesDir, UPDATE_APK_PART_FILENAME)
        val finalApkFile = File(updatesDir, UPDATE_APK_FILENAME)
        runCatching { partFile.delete() }
        runCatching { finalApkFile.delete() }

        _uiState.update {
            it.copy(
                downloadState = ApkDownloadState.Downloading(
                    bytesDownloaded = 0L,
                    totalBytes = release.apkSizeBytes.takeIf { s -> s > 0L } ?: -1L,
                    progressFraction = if (release.apkSizeBytes > 0L) 0f else null
                )
            )
        }

        return try {
            val result = httpClient.downloadApk(
                url = release.apkDownloadUrl,
                destinationFile = partFile
            ) { bytesDownloaded, totalBytes ->
                val expectedTotal = when {
                    totalBytes > 0L -> totalBytes
                    release.apkSizeBytes > 0L -> release.apkSizeBytes
                    else -> -1L
                }
                val fraction = if (expectedTotal > 0L) {
                    (bytesDownloaded.toFloat() / expectedTotal.toFloat()).coerceIn(0f, 1f)
                } else {
                    null
                }
                _uiState.update {
                    it.copy(
                        downloadState = ApkDownloadState.Downloading(
                            bytesDownloaded = bytesDownloaded,
                            totalBytes = expectedTotal,
                            progressFraction = fraction
                        )
                    )
                }
            }

            when (result) {
                is ApkDownloadResult.Failure -> {
                    runCatching { partFile.delete() }
                    val failed = ApkDownloadState.Failed(result.message)
                    _uiState.update { it.copy(downloadState = failed) }
                    failed
                }
                is ApkDownloadResult.Success -> {
                    if (!partFile.renameTo(finalApkFile)) {
                        partFile.copyTo(finalApkFile, overwrite = true)
                        runCatching { partFile.delete() }
                    }

                    _uiState.update { it.copy(downloadState = ApkDownloadState.Verifying) }

                    val packageMatches = apkVerifier.verifyApkMatchesPackage(
                        apkFile = finalApkFile,
                        expectedPackageName = context.packageName
                    )

                    if (!packageMatches) {
                        runCatching { finalApkFile.delete() }
                        val failed = ApkDownloadState.Failed(
                            "Update verification failed: the APK must match the installed app, signing certificate, and have a higher version code. It was discarded. Do not uninstall without backing up your data."
                        )
                        _uiState.update { it.copy(downloadState = failed) }
                        failed
                    } else {
                        val ready = ApkDownloadState.ReadyToInstall(
                            apkFilePath = finalApkFile.absolutePath,
                            versionTag = release.tagName
                        )
                        _uiState.update { it.copy(downloadState = ready) }
                        ready
                    }
                }
            }
        } catch (ce: CancellationException) {
            runCatching { partFile.delete() }
            _uiState.update { it.copy(downloadState = ApkDownloadState.Idle) }
            throw ce
        } catch (e: Exception) {
            runCatching { partFile.delete() }
            runCatching { finalApkFile.delete() }
            val failed = ApkDownloadState.Failed(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Download failed unexpectedly. Please retry."
            )
            _uiState.update { it.copy(downloadState = failed) }
            failed
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        val updatesDir = File(context.cacheDir, UPDATES_SUBDIR)
        runCatching { File(updatesDir, UPDATE_APK_PART_FILENAME).delete() }
        _uiState.update { it.copy(downloadState = ApkDownloadState.Idle) }
    }

    fun resetDownloadError() {
        _uiState.update {
            if (it.downloadState is ApkDownloadState.Failed) {
                it.copy(downloadState = ApkDownloadState.Idle)
            } else {
                it
            }
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun createUnknownSourcesSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Creates a FileProvider-backed ACTION_VIEW Intent that opens Android's standard PackageInstaller
     * so the user explicitly reviews and confirms installation.
     */
    fun createInstallIntent(apkFilePath: String): Intent? {
        return runCatching {
            val updatesDir = File(context.cacheDir, UPDATES_SUBDIR).canonicalFile
            val apkFile = File(apkFilePath).canonicalFile
            if (!apkFile.path.startsWith(updatesDir.path + File.separator) || !apkFile.exists()) {
                return null
            }
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }.getOrNull()
    }

    private fun AppSettings.toCachedReleaseOrNull(): GitHubReleaseInfo? {
        if (cachedReleaseTag.isBlank() || cachedReleaseApkUrl.isBlank()) return null
        if (!GitHubReleaseParser.isTrustedGitHubApkUrl(cachedReleaseApkUrl)) return null
        if (VersionComparator.parse(cachedReleaseTag) is VersionComparator.ParsedVersion.Invalid) return null
        return GitHubReleaseInfo(
            tagName = cachedReleaseTag,
            displayVersion = VersionComparator.displayVersion(cachedReleaseTag),
            releaseName = cachedReleaseName.ifBlank { cachedReleaseTag },
            releaseNotes = cachedReleaseNotes.ifBlank { "No release notes provided for this update." },
            apkAssetName = cachedReleaseApkName.ifBlank { "Apna-Hisaab.apk" },
            apkDownloadUrl = cachedReleaseApkUrl,
            apkSizeBytes = cachedReleaseApkSize.coerceAtLeast(0L),
            publishedAt = cachedReleasePublishedAt,
            htmlUrl = cachedReleaseHtmlUrl.ifBlank {
                "https://github.com/${GitHubReleaseParser.REPO_OWNER}/${GitHubReleaseParser.REPO_NAME}/releases"
            }
        )
    }
}
