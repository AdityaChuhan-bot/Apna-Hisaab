package com.example.data.update

import androidx.compose.runtime.Immutable

@Immutable
data class GitHubReleaseInfo(
    val tagName: String,
    val displayVersion: String,
    val releaseName: String,
    val releaseNotes: String,
    val apkAssetName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val publishedAt: String,
    val htmlUrl: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckResult
    data class UpToDate(val latestRelease: GitHubReleaseInfo? = null) : UpdateCheckResult
    data object Offline : UpdateCheckResult
    data class RateLimited(val retryAfterSeconds: Long? = null) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val progressFraction: Float?
    ) : ApkDownloadState
    data object Verifying : ApkDownloadState
    data class ReadyToInstall(
        val apkFilePath: String,
        val versionTag: String
    ) : ApkDownloadState
    data class Failed(val message: String) : ApkDownloadState
}

@Immutable
data class UpdateUiState(
    val installedVersionName: String = "",
    val installedVersionCode: Long = 1L,
    val isChecking: Boolean = false,
    val lastCheckedMillis: Long = 0L,
    val isOnline: Boolean = false,
    val checkResult: UpdateCheckResult? = null,
    val downloadState: ApkDownloadState = ApkDownloadState.Idle
) {
    val availableRelease: GitHubReleaseInfo?
        get() = (checkResult as? UpdateCheckResult.UpdateAvailable)?.release

    val isUpdateAvailable: Boolean
        get() = availableRelease != null
}
