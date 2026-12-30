package com.example.data.update

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.Locale

sealed interface ReleaseParseResult {
    data class Success(val release: GitHubReleaseInfo) : ReleaseParseResult
    data class Failure(val reason: String) : ReleaseParseResult
}

/**
 * Parses responses from `https://api.github.com/repos/AdityaChuhan-bot/Apna-Hisaab/releases/latest`
 * and strictly validates that APK download URLs originate over HTTPS from verified GitHub hosts.
 */
object GitHubReleaseParser {

    const val REPO_OWNER = "AdityaChuhan-bot"
    const val REPO_NAME = "Apna-Hisaab"
    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"

    private const val REPO_RELEASE_DOWNLOAD_PREFIX =
        "/$REPO_OWNER/$REPO_NAME/releases/download/"

    private val trustedAssetHosts = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com",
        "api.github.com"
    )

    fun parseLatestReleaseJson(rawJson: String): ReleaseParseResult {
        if (rawJson.isBlank()) {
            return ReleaseParseResult.Failure("Empty response from GitHub Releases.")
        }

        val json = try {
            JSONObject(rawJson)
        } catch (_: Exception) {
            return ReleaseParseResult.Failure("Received a malformed release response from GitHub.")
        }

        if (json.optBoolean("draft", false)) {
            return ReleaseParseResult.Failure("Latest GitHub release is still a draft.")
        }

        val tagName = json.optString("tag_name", "").trim()
        if (tagName.isEmpty()) {
            return ReleaseParseResult.Failure("Release tag is missing.")
        }

        if (VersionComparator.parse(tagName) is VersionComparator.ParsedVersion.Invalid) {
            return ReleaseParseResult.Failure("Release tag '$tagName' has an unrecognized version format.")
        }

        val releaseName = json.optString("name", "").trim().ifBlank { tagName }
        val releaseNotes = json.optString("body", "").trim()
            .ifBlank { "No release notes provided for this update." }
        val publishedAt = json.optString("published_at", "").trim()
        val htmlUrl = json.optString("html_url", "").trim()
            .takeIf { isTrustedGitHubPageUrl(it) }
            ?: "https://github.com/$REPO_OWNER/$REPO_NAME/releases"

        val assets = json.optJSONArray("assets")
            ?: return ReleaseParseResult.Failure("No release assets found in the latest GitHub release.")

        val apkAsset = selectApkAsset(assets)
            ?: return ReleaseParseResult.Failure("No verified APK asset was attached to the latest GitHub release.")

        val apkName = apkAsset.optString("name", "").trim()
        val downloadUrl = apkAsset.optString("browser_download_url", "").trim()
        val sizeBytes = apkAsset.optLong("size", -1L).coerceAtLeast(0L)

        if (!isTrustedGitHubApkUrl(downloadUrl)) {
            return ReleaseParseResult.Failure("Release APK URL is not from a verified GitHub host.")
        }

        return ReleaseParseResult.Success(
            GitHubReleaseInfo(
                tagName = tagName,
                displayVersion = VersionComparator.displayVersion(tagName),
                releaseName = releaseName,
                releaseNotes = releaseNotes,
                apkAssetName = apkName,
                apkDownloadUrl = downloadUrl,
                apkSizeBytes = sizeBytes,
                publishedAt = publishedAt,
                htmlUrl = htmlUrl
            )
        )
    }

    private fun selectApkAsset(assets: JSONArray): JSONObject? {
        val candidates = mutableListOf<JSONObject>()
        for (i in 0 until assets.length()) {
            val item = assets.optJSONObject(i) ?: continue
            val name = item.optString("name", "").trim()
            val url = item.optString("browser_download_url", "").trim()
            if (name.endsWith(".apk", ignoreCase = true) && isTrustedGitHubApkUrl(url)) {
                candidates.add(item)
            }
        }
        if (candidates.isEmpty()) return null

        // Prefer assets explicitly marked as Android APK MIME type, then non-unsigned APKs
        return candidates.firstOrNull {
            it.optString("content_type", "").equals("application/vnd.android.package-archive", ignoreCase = true) &&
                !it.optString("name", "").contains("unsigned", ignoreCase = true)
        } ?: candidates.firstOrNull {
            !it.optString("name", "").contains("unsigned", ignoreCase = true)
        } ?: candidates.first()
    }

    /**
     * Validates that a download URL (initial asset URL or redirect target) uses HTTPS and
     * belongs strictly to verified GitHub release infrastructure.
     */
    fun isTrustedGitHubApkUrl(url: String, allowRedirectHosts: Boolean = false): Boolean {
        if (url.isBlank()) return false
        val uri = try {
            URI(url.trim())
        } catch (_: Exception) {
            return false
        }

        val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
        if (scheme != "https") return false

        val host = uri.host?.lowercase(Locale.US) ?: return false
        if (host !in trustedAssetHosts) return false

        if (host == "github.com") {
            val path = uri.path ?: return false
            if (!path.startsWith(REPO_RELEASE_DOWNLOAD_PREFIX, ignoreCase = true)) {
                return false
            }
            if (!allowRedirectHosts && !path.endsWith(".apk", ignoreCase = true)) {
                return false
            }
        }

        return true
    }

    private fun isTrustedGitHubPageUrl(url: String): Boolean {
        if (url.isBlank()) return false
        val uri = try {
            URI(url.trim())
        } catch (_: Exception) {
            return false
        }
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
        val host = uri.host?.lowercase(Locale.US) ?: return false
        val path = uri.path ?: return false
        return scheme == "https" &&
            host == "github.com" &&
            path.startsWith("/$REPO_OWNER/$REPO_NAME/", ignoreCase = true)
    }
}
