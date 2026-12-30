package com.feishin.mobile.core.common

object VersionComparator {
    private val SEMVER_REGEX = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)(?:[-+].*)?$", RegexOption.IGNORE_CASE)

    fun normalize(version: String): String {
        val trimmed = version.trim()
        return if (trimmed.startsWith('v', ignoreCase = true)) {
            trimmed.substring(1)
        } else {
            trimmed
        }
    }

    fun parse(version: String): Triple<Int, Int, Int>? {
        val match = SEMVER_REGEX.matchEntire(version.trim()) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: return null
        val patch = match.groupValues[3].toIntOrNull() ?: return null
        return Triple(major, minor, patch)
    }

    fun isNewer(remote: String, current: String): Boolean {
        val remoteVersion = parse(remote) ?: return false
        val currentVersion = parse(current) ?: return false
        return when {
            remoteVersion.first != currentVersion.first -> remoteVersion.first > currentVersion.first
            remoteVersion.second != currentVersion.second -> remoteVersion.second > currentVersion.second
            else -> remoteVersion.third > currentVersion.third
        }
    }
}
