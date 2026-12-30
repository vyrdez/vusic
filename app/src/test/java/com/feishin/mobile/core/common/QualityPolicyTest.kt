package com.feishin.mobile.core.common

import com.feishin.mobile.data.network.classifyNetwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Complements [QualityPolicyTest] in `M5LogicTest.kt` with P12.6-E tier
 * enforcement, raw/bitrate pairing, and metered Wi-Fi hotspot tests.
 */
class QualityTierEnforcementTest {

    @Test
    fun forNetworkEnforcesTierAndCanonicalizesOriginalPairs() {
        assertEquals(
            StreamQuality(0, "raw"),
            QualityPolicy.forNetwork(NetworkClass.WIFI, 0, "raw", 128, "mp3"),
        )
        assertEquals(
            StreamQuality(128, "mp3"),
            QualityPolicy.forNetwork(NetworkClass.MOBILE, 0, "raw", 128, "mp3"),
        )
        assertEquals(
            StreamQuality(320, "opus"),
            QualityPolicy.forNetwork(NetworkClass.OTHER, 320, "opus", 64, "mp3"),
        )
        // Stale mismatched pairs canonicalize cleanly to Original (0, raw)
        assertEquals(
            StreamQuality(0, "raw"),
            QualityPolicy.forNetwork(NetworkClass.WIFI, 128, "raw", 64, "mp3"),
        )
        assertEquals(
            StreamQuality(0, "raw"),
            QualityPolicy.forNetwork(NetworkClass.MOBILE, 320, "mp3", 0, "mp3"),
        )
    }

    @Test
    fun forDownloadHonorsOriginalFlagAndIsOriginal() {
        val original = QualityPolicy.forDownload(bitrate = 320, format = "mp3", original = true)
        assertEquals(StreamQuality(0, "raw"), original)
        assertTrue(original.isOriginal)

        val transcoded = QualityPolicy.forDownload(bitrate = 192, format = "OPUS", original = false)
        assertEquals(StreamQuality(192, "opus"), transcoded)
        assertFalse(transcoded.isOriginal)

        val rawFormat = QualityPolicy.forDownload(bitrate = 256, format = "raw", original = false)
        assertEquals(StreamQuality(0, "raw"), rawFormat)
        assertTrue(rawFormat.isOriginal)

        assertTrue(StreamQuality(0, "mp3").isOriginal)
        assertTrue(StreamQuality(128, "raw").isOriginal)
        assertFalse(StreamQuality(128, "mp3").isOriginal)
    }

    @Test
    fun bitrateAndFormatSelectorsEliminateRawTrap() {
        assertEquals(StreamQuality(128, "mp3"), QualityPolicy.onBitrateSelected(128, "raw"))
        assertEquals(StreamQuality(256, "opus"), QualityPolicy.onBitrateSelected(256, "opus"))
        assertEquals(StreamQuality(0, "raw"), QualityPolicy.onBitrateSelected(0, "mp3"))

        assertEquals(StreamQuality(0, "raw"), QualityPolicy.onFormatSelected(128, "raw"))
        assertEquals(StreamQuality(128, "opus"), QualityPolicy.onFormatSelected(0, "opus"))
        assertEquals(StreamQuality(320, "aac"), QualityPolicy.onFormatSelected(320, "aac"))
    }

    @Test
    fun classifyNetworkTreatsMeteredWifiHotspotAsMobile() {
        assertEquals(
            NetworkClass.WIFI,
            classifyNetwork(isWifi = true, isCellular = false, isEthernet = false, isNotMetered = true),
        )
        assertEquals(
            NetworkClass.MOBILE,
            classifyNetwork(isWifi = true, isCellular = false, isEthernet = false, isNotMetered = false),
        )
        assertEquals(
            NetworkClass.MOBILE,
            classifyNetwork(isWifi = false, isCellular = true, isEthernet = false, isNotMetered = false),
        )
        assertEquals(
            NetworkClass.MOBILE,
            classifyNetwork(isWifi = false, isCellular = true, isEthernet = false, isNotMetered = true),
        )
        assertEquals(
            NetworkClass.OTHER,
            classifyNetwork(isWifi = false, isCellular = false, isEthernet = true, isNotMetered = true),
        )
        assertEquals(
            NetworkClass.OTHER,
            classifyNetwork(isWifi = false, isCellular = false, isEthernet = true, isNotMetered = false),
        )
        assertEquals(
            NetworkClass.OTHER,
            classifyNetwork(isWifi = false, isCellular = false, isEthernet = false, isNotMetered = false),
        )
    }
}
