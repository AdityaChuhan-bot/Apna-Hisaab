package com.example.data.update

/**
 * Safe version parser and comparator for GitHub release tags against installed KhataPro versions.
 *
 * Supports:
 * - Semantic versions with optional 'v'/'V' prefix, 2..4 numeric parts, optional pre-release
 *   suffixes (e.g. `v1.0.2`, `1.2`, `1.0.2-beta.1`, `v2.1.0+12`).
 * - CI auto-release tags (`build-12`) matched strictly against `^build-(\d+)$` and compared
 *   against `installedVersionCode` (or another `build-N` tag).
 *
 * Malformed or empty tags always resolve to [ParsedVersion.Invalid] and never trigger an update.
 */
object VersionComparator {

    private val semVerRegex = Regex(
        pattern = """^[vV]?(\d+(?:\.\d+){1,3})(?:-([0-9A-Za-z.-]+))?(?:\+[0-9A-Za-z.-]+)?$"""
    )

    private val buildTagRegex = Regex(
        pattern = """^build-(\d+)$""",
        option = RegexOption.IGNORE_CASE
    )

    sealed class ParsedVersion {
        data class SemVer(
            val parts: List<Long>,
            val preRelease: List<String> = emptyList()
        ) : ParsedVersion()

        data class BuildNumber(val number: Long) : ParsedVersion()

        data object Invalid : ParsedVersion()
    }

    fun parse(raw: String?): ParsedVersion {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ParsedVersion.Invalid

        semVerRegex.matchEntire(trimmed)?.let { match ->
            val numericGroup = match.groupValues[1]
            val numericParts = numericGroup.split('.').map { segment ->
                segment.toLongOrNull() ?: return ParsedVersion.Invalid
            }
            if (numericParts.any { it < 0L }) return ParsedVersion.Invalid
            val preRaw = match.groupValues[2]
            val preParts = if (preRaw.isBlank()) {
                emptyList()
            } else {
                val tokens = preRaw.split('.')
                if (tokens.any { it.isBlank() }) return ParsedVersion.Invalid
                tokens
            }
            return ParsedVersion.SemVer(parts = numericParts, preRelease = preParts)
        }

        buildTagRegex.matchEntire(trimmed)?.let { match ->
            val buildNum = match.groupValues[1].toLongOrNull() ?: return ParsedVersion.Invalid
            if (buildNum <= 0L) return ParsedVersion.Invalid
            return ParsedVersion.BuildNumber(buildNum)
        }

        return ParsedVersion.Invalid
    }

    /**
     * Returns true ONLY when [remoteTag] parses cleanly and is strictly newer than the installed
     * app version. Equal, older, or malformed tags always return false.
     */
    fun isRemoteNewer(
        installedVersionName: String,
        remoteTag: String,
        installedVersionCode: Long = 1L
    ): Boolean {
        val remote = parse(remoteTag)
        if (remote is ParsedVersion.Invalid) return false

        val installed = parse(installedVersionName)

        return when (remote) {
            is ParsedVersion.SemVer -> {
                if (installed !is ParsedVersion.SemVer) return false
                compareSemVer(remote, installed) > 0
            }
            is ParsedVersion.BuildNumber -> {
                when (installed) {
                    is ParsedVersion.BuildNumber -> remote.number > installed.number
                    is ParsedVersion.SemVer -> remote.number > installedVersionCode
                    ParsedVersion.Invalid -> false
                }
            }
            ParsedVersion.Invalid -> false
        }
    }

    /**
     * Produces a clean user-facing version label (e.g., `v1.0.2` -> `1.0.2`, `build-14` -> `build-14`).
     */
    fun displayVersion(rawTag: String): String {
        val trimmed = rawTag.trim()
        if (trimmed.isEmpty()) return ""
        return when (parse(trimmed)) {
            is ParsedVersion.SemVer -> trimmed.removePrefix("v").removePrefix("V")
            is ParsedVersion.BuildNumber -> trimmed
            ParsedVersion.Invalid -> trimmed
        }
    }

    internal fun compareSemVer(a: ParsedVersion.SemVer, b: ParsedVersion.SemVer): Int {
        val maxLen = maxOf(a.parts.size, b.parts.size)
        for (i in 0 until maxLen) {
            val av = a.parts.getOrElse(i) { 0L }
            val bv = b.parts.getOrElse(i) { 0L }
            if (av != bv) return av.compareTo(bv)
        }

        // Core version numbers are equal; stable release > pre-release
        val aHasPre = a.preRelease.isNotEmpty()
        val bHasPre = b.preRelease.isNotEmpty()
        if (!aHasPre && !bHasPre) return 0
        if (!aHasPre && bHasPre) return 1
        if (aHasPre && !bHasPre) return -1

        val preLen = maxOf(a.preRelease.size, b.preRelease.size)
        for (i in 0 until preLen) {
            if (i >= a.preRelease.size) return -1
            if (i >= b.preRelease.size) return 1
            val tokenA = a.preRelease[i]
            val tokenB = b.preRelease[i]
            val numA = tokenA.toLongOrNull()
            val numB = tokenB.toLongOrNull()
            val cmp = when {
                numA != null && numB != null -> numA.compareTo(numB)
                numA != null && numB == null -> -1 // numeric < alphanumeric per SemVer 2.0.0
                numA == null && numB != null -> 1
                else -> tokenA.compareTo(tokenB, ignoreCase = true)
            }
            if (cmp != 0) return cmp
        }
        return 0
    }
}
