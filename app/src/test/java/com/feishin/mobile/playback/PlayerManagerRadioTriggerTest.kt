package com.feishin.mobile.playback

import com.feishin.mobile.core.common.OfflineRadio
import com.feishin.mobile.core.common.RadioProgrammer
import com.feishin.mobile.core.common.RadioTrigger
import com.feishin.mobile.domain.model.Track
import kotlin.random.Random
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerManagerRadioTriggerTest {

    private fun track(id: String, artist: String, genre: String = "Electronic") = Track(
        id = id,
        title = "Title $id",
        album = "Album",
        albumId = "al",
        artist = artist,
        artistId = "ar_$artist",
        coverArt = null,
        durationSec = 180,
        trackNo = 1,
        year = 2024,
        genre = genre,
        suffix = "flac",
        starred = false,
    )

    @Test
    fun localDriveStartRadio_holdingTriggerPreventsConcurrentDoubleAppend() = runTest {
        val trigger = RadioTrigger()
        val seed = track("gd1:seed", artist = "Seed Artist")
        val pool = (1..60).map { track("gd1:t$it", artist = "Artist $it") }
        val queue = mutableListOf(seed)
        val batchGate = CompletableDeferred<Unit>()
        var fetchInvocations = 0

        // Simulate PlayerManager.startRadio() local/Drive branch acquiring tryBegin(gen)
        // synchronously before launching its fetch coroutine.
        val gen = trigger.newSession()
        assertTrue(trigger.tryBegin(gen))

        val startJob = launch {
            try {
                fetchInvocations++
                batchGate.await()
                val batch = OfflineRadio.pickScored(
                    seed = seed,
                    candidates = pool,
                    excludeIds = queue.map { it.id }.toSet(),
                    want = 50,
                    initialLastTrack = seed,
                    random = Random(0),
                )
                if (gen == trigger.currentGeneration()) {
                    queue.addAll(batch)
                }
            } finally {
                trigger.end(gen)
            }
        }

        // While initial local/Drive batch is in flight, queue size == 1 so
        // shouldAppend(0, 1) is true — maybeAppendRadio() must be blocked by trigger.
        assertTrue(RadioProgrammer.shouldAppend(index = 0, size = queue.size))
        assertFalse(trigger.tryBegin(gen))

        batchGate.complete(Unit)
        startJob.join()
        advanceUntilIdle()

        // Queue size is strictly 1 + 50 = 51 (never 1 + 50 + 50 = 101) with zero duplicates.
        assertEquals(1, fetchInvocations)
        assertEquals(51, queue.size)
        assertEquals(51, queue.map { it.id }.toSet().size)

        // Once finally releases the trigger, a subsequent append at the tail succeeds
        // and respects the queue tail track for seam spacing.
        assertTrue(RadioProgrammer.shouldAppend(index = 49, size = queue.size))
        assertTrue(trigger.tryBegin(gen))
        trigger.end(gen)
    }
}
