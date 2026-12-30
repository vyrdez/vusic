package com.feishin.mobile.playback

import com.feishin.mobile.core.common.StableCacheKey
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrefetchManagerTest {

    @Test
    fun subsonicMobile128Mp3DoesNotSatisfyWifiOriginal() {
        val mobileKey = StableCacheKey.keyFor(
            "https://nav.example.com/rest/stream.view?id=s1&maxBitRate=128&format=mp3&u=alice&t=1&s=a",
            profileId = "p1",
        )
        val wifiOriginalUrl = "https://nav.example.com/rest/stream.view?id=s1&u=alice&t=2&s=b"
        val wifiOriginalKey = StableCacheKey.keyFor(wifiOriginalUrl, profileId = "p1")

        assertFalse(isGoogleDriveStreamUrl(wifiOriginalUrl))
        assertFalse(
            isCachedQualityMatch(
                cachedKey = mobileKey,
                expectedKey = wifiOriginalKey,
                isGoogleDrive = false,
            ),
        )
    }

    @Test
    fun subsonicMatchingQualitySatisfiesCacheCheck() {
        val mobileKey = StableCacheKey.keyFor(
            "https://nav.example.com/rest/stream.view?id=s1&maxBitRate=128&format=mp3&u=alice&t=1&s=a",
            profileId = "p1",
        )
        val refreshedMobileKey = StableCacheKey.keyFor(
            "https://nav.example.com/rest/stream.view?id=s1&maxBitRate=128&format=mp3&u=alice&t=9&s=z",
            profileId = "p1",
        )

        assertTrue(
            isCachedQualityMatch(
                cachedKey = mobileKey,
                expectedKey = refreshedMobileKey,
                isGoogleDrive = false,
            ),
        )
    }

    @Test
    fun jellyfinMobile128Mp3DoesNotSatisfyWifiOriginal() {
        val mobileKey = StableCacheKey.keyFor(
            "https://jf.example.com/Audio/j1/universal?UserId=u1&MaxStreamingBitrate=128000&AudioCodec=mp3&Container=mp3&TranscodingProtocol=http",
            profileId = "jf1",
        )
        val wifiOriginalUrl = "https://jf.example.com/Audio/j1/stream?static=true"
        val wifiOriginalKey = StableCacheKey.keyFor(wifiOriginalUrl, profileId = "jf1")

        assertFalse(isGoogleDriveStreamUrl(wifiOriginalUrl))
        assertFalse(
            isCachedQualityMatch(
                cachedKey = mobileKey,
                expectedKey = wifiOriginalKey,
                isGoogleDrive = false,
            ),
        )
    }

    @Test
    fun googleDriveRawCacheSatisfiesBothWifiAndMobile() {
        val driveUrl = "https://www.googleapis.com/drive/v3/files/drv-7?alt=media"
        val driveKey = StableCacheKey.keyFor(driveUrl, profileId = "gd1")

        assertTrue(isGoogleDriveStreamUrl(driveUrl))
        assertTrue(
            isCachedQualityMatch(
                cachedKey = driveKey,
                expectedKey = driveKey,
                isGoogleDrive = true,
            ),
        )
        assertTrue(
            isCachedQualityMatch(
                cachedKey = "gd1:https://www.googleapis.com/drive/v3/files/drv-7",
                expectedKey = "gd1:https://www.googleapis.com/drive/v3/files/drv-7?maxBitRate=128&format=mp3",
                isGoogleDrive = true,
            ),
        )
    }
}
