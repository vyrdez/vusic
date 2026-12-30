package com.feishin.mobile.core.common

/** Network class a stream request is going over. */
enum class NetworkClass { WIFI, MOBILE, OTHER }

/** A chosen stream/download encoding. */
data class StreamQuality(val bitrateKbps: Int, val format: String) {
    val isOriginal: Boolean get() = bitrateKbps <= 0 || format == "raw"
}

/**
 * Pure policy that turns the stored quality preferences plus the current network
 * class into a concrete request. Unit-testable; the player and downloader both
 * consult it so Wi-Fi and mobile settings stay consistent.
 */
object QualityPolicy {

    val BITRATES = listOf(0, 64, 128, 192, 256, 320)
    val FORMATS = listOf("raw", "mp3", "opus", "aac")
    const val DEFAULT_TRANSCODE_BITRATE = 128
    const val DEFAULT_TRANSCODE_FORMAT = "mp3"

    fun forNetwork(
        network: NetworkClass,
        wifiBitrate: Int,
        wifiFormat: String,
        mobileBitrate: Int,
        mobileFormat: String,
    ): StreamQuality = when (network) {
        NetworkClass.WIFI -> normalize(wifiBitrate, wifiFormat)
        NetworkClass.MOBILE -> normalize(mobileBitrate, mobileFormat)
        // Ethernet/tethered behaves like Wi-Fi: unmetered.
        NetworkClass.OTHER -> normalize(wifiBitrate, wifiFormat)
    }

    /** Downloads use their own quality, independent of the playback network. */
    fun forDownload(bitrate: Int, format: String, original: Boolean): StreamQuality =
        if (original) StreamQuality(0, "raw") else normalize(bitrate, format)

    /** Ensures `isOriginal` pairs stay canonical (`0` kbps + `"raw"`). */
    fun normalize(bitrate: Int, format: String): StreamQuality {
        val normFormat = normalizeFormat(format)
        return if (bitrate <= 0 || normFormat == "raw") {
            StreamQuality(0, "raw")
        } else {
            StreamQuality(bitrate, normFormat)
        }
    }

    /** Updates format when the user changes bitrate so `raw`/bitrate never silently conflict. */
    fun onBitrateSelected(bitrate: Int, currentFormat: String): StreamQuality =
        if (bitrate <= 0) {
            StreamQuality(0, "raw")
        } else {
            val fmt = normalizeFormat(currentFormat)
            StreamQuality(bitrate, if (fmt == "raw") DEFAULT_TRANSCODE_FORMAT else fmt)
        }

    /** Updates bitrate when the user changes format so `raw`/bitrate never silently conflict. */
    fun onFormatSelected(currentBitrate: Int, format: String): StreamQuality {
        val fmt = normalizeFormat(format)
        return if (fmt == "raw") {
            StreamQuality(0, "raw")
        } else {
            StreamQuality(if (currentBitrate <= 0) DEFAULT_TRANSCODE_BITRATE else currentBitrate, fmt)
        }
    }

    fun normalizeFormat(format: String): String =
        if (format.lowercase() in FORMATS) format.lowercase() else "raw"

    /** "Original" is only meaningful with the raw container. */
    fun label(bitrate: Int, format: String): String =
        if (bitrate <= 0 || format == "raw") "Original" else "$bitrate kbps $format"
}
