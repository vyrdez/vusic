package com.feishin.mobile.core.common

import com.feishin.mobile.domain.model.Track
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineRadioTest {

    private fun track(
        id: String,
        genre: String?,
        artist: String = "a",
        artistId: String? = artist,
        year: Int? = null,
        path: String = "",
        sourceProfileId: String? = null,
    ) = Track(
        id = id,
        title = id,
        album = "al",
        albumId = "al",
        artist = artist,
        artistId = artistId,
        coverArt = null,
        durationSec = 100,
        trackNo = null,
        year = year,
        genre = genre,
        suffix = "flac",
        starred = false,
        path = path,
        sourceProfileId = sourceProfileId,
    )

    private val downloaded = listOf(
        track("r1", "Rock"),
        track("r2", "Rock"),
        track("r3", "Rock"),
        track("p1", "Pop"),
        track("p2", "Pop"),
        track("x1", null),
    )

    @Test
    fun sameGenreFirstThenOthers() {
        val out = OfflineRadio.pick(downloaded, "Rock", emptySet(), want = 6)
        assertEquals(listOf("r1", "r2", "r3", "p1", "p2", "x1"), out.map { it.id })
    }

    @Test
    fun pickOverloadCombinesDownloadedAndDriveTracks() {
        val drive = listOf(track("d1", "Rock"), track("d2", "Jazz"))
        val out = OfflineRadio.pick(downloaded, drive, "Rock", setOf("r1"), want = 10)
        assertEquals(listOf("r2", "r3", "d1", "p1", "p2", "x1", "d2"), out.map { it.id })
    }

    @Test
    fun respectsWant() {
        val out = OfflineRadio.pick(downloaded, "Rock", emptySet(), want = 2)
        assertEquals(listOf("r1", "r2"), out.map { it.id })
    }

    @Test
    fun excludesQueueAndHistory() {
        val out = OfflineRadio.pick(downloaded, "Rock", setOf("r1", "p1"), want = 10)
        assertEquals(listOf("r2", "r3", "p2", "x1"), out.map { it.id })
    }

    @Test
    fun emptyWhenNothingDownloaded() {
        assertTrue(OfflineRadio.pick(emptyList(), "Rock", emptySet()).isEmpty())
    }

    @Test
    fun emptyWhenEverythingExcluded() {
        val out = OfflineRadio.pick(downloaded, "Rock", downloaded.map { it.id }.toSet())
        assertTrue(out.isEmpty())
    }

    @Test
    fun noGenreFallsBackToAnyOrder() {
        val out = OfflineRadio.pick(downloaded, null, emptySet(), want = 3)
        assertEquals(3, out.size)
    }

    @Test
    fun neverDuplicates() {
        val dupes = downloaded + downloaded
        val out = OfflineRadio.pick(dupes, "Rock", emptySet(), want = 20)
        assertEquals(out.size, out.map { it.id }.toSet().size)
    }

    @Test
    fun pickScored_ranksFourTiersDeterministicallyWithRandom0() {
        val seed = track(
            id = "gd1:seed",
            genre = "Electronic / Synthwave",
            artist = "A",
            artistId = "gd1:ar:a",
            year = 2020,
            sourceProfileId = "gd1",
        )
        val tier1Collab = track(
            id = "gd1:t1_collab",
            genre = "Pop",
            artist = "A feat. B",
            artistId = "gd1:ar:ab",
            year = 2001,
        )
        val tier1Amp = track(
            id = "gd1:t1_amp",
            genre = "Jazz",
            artist = "Guest & A",
            artistId = "gd1:ar:ga",
            year = 1995,
        )
        val tier2Similar = track(
            id = "gd1:t2_sim",
            genre = "Classical",
            artist = "CoOccur Artist",
            artistId = "gd1:ar:co",
            year = 1990,
        )
        val tier3aGenreEra = track(
            id = "gd1:t3a_era",
            genre = "Synthwave; Ambient",
            artist = "Era Band",
            artistId = "gd1:ar:era",
            year = 2012,
        )
        val tier3bGenreOld = track(
            id = "gd1:t3b_old",
            genre = "Electronic",
            artist = "Old Band",
            artistId = "gd1:ar:old",
            year = 2005,
        )
        val tier3bGenreNullYear = track(
            id = "gd1:t3b_noyear",
            genre = "synthwave",
            artist = "Timeless Band",
            artistId = "gd1:ar:tl",
            year = null,
        )
        val tier4Fallback = track(
            id = "gd1:t4_other",
            genre = "Jazz",
            artist = "Fallback Band",
            artistId = "gd1:ar:fb",
            year = 2020,
        )
        val excludedTrack = track(
            id = "gd1:excluded",
            genre = "Electronic",
            artist = "A",
            artistId = "gd1:ar:a",
            year = 2020,
        )

        val candidates = listOf(
            tier4Fallback,
            tier3bGenreOld,
            tier3aGenreEra,
            tier2Similar,
            tier1Collab,
            tier1Amp,
            tier3bGenreNullYear,
            excludedTrack,
            seed,
        )

        val out = OfflineRadio.pickScored(
            seed = seed,
            candidates = candidates,
            similarArtistKeys = setOf("cooccur artist"),
            excludeIds = setOf("gd1:excluded"),
            want = 10,
            random = Random(0),
        )

        val ids = out.map { it.id }
        assertTrue("gd1:excluded" !in ids)
        assertTrue("gd1:seed" !in ids)
        assertEquals(7, ids.size)

        // Strict tier ordering: Tier 1 (0..1) -> Tier 2 (2) -> Tier 3a (3) -> Tier 3b (4..5) -> Tier 4 (6)
        assertEquals(setOf("gd1:t1_collab", "gd1:t1_amp"), ids.subList(0, 2).toSet())
        assertEquals("gd1:t2_sim", ids[2])
        assertEquals("gd1:t3a_era", ids[3])
        assertEquals(setOf("gd1:t3b_old", "gd1:t3b_noyear"), ids.subList(4, 6).toSet())
        assertEquals("gd1:t4_other", ids[6])
    }

    @Test
    fun pickScored_enforcesMaxConsecutiveSameArtistAcrossTiersWithoutLowerTierPreemption() {
        val seed = track(
            id = "seed",
            genre = "Rock",
            artist = "SeedBand",
            artistId = "ar_seed",
            year = 2020,
        )
        // Tier 1 has 4 tracks by SeedBand; Tier 2 has 1 track by SimBand;
        // Tier 3a has 2 tracks by CrossArtist; Tier 3b has 1 track by CrossArtist + 1 by AltBand.
        val t1a = track("t1_1", "Rock", artist = "SeedBand", artistId = "ar_seed", year = 2020)
        val t1b = track("t1_2", "Rock", artist = "SeedBand", artistId = "ar_seed", year = 2021)
        val t1c = track("t1_3", "Rock", artist = "SeedBand", artistId = "ar_seed", year = 2022)
        val t1d = track("t1_4", "Rock", artist = "SeedBand", artistId = "ar_seed", year = 2023)
        val t2Sim = track("t2_sim", "Jazz", artist = "SimBand", artistId = "ar_sim", year = 1990)
        val t3a1 = track("t3a_1", "Rock", artist = "CrossArtist", artistId = "ar_cross", year = 2019)
        val t3a2 = track("t3a_2", "Rock", artist = "CrossArtist", artistId = "ar_cross", year = 2020)
        val t3bCross = track("t3b_cross", "Rock", artist = "CrossArtist", artistId = "ar_cross", year = 1995)
        val t3bAlt = track("t3b_alt", "Rock", artist = "AltBand", artistId = "ar_alt", year = 1995)
        val t4Fallback = track("t4_1", "Pop", artist = "PopBand", artistId = "ar_pop", year = 2020)

        val out = OfflineRadio.pickScored(
            seed = seed,
            candidates = listOf(t1a, t1b, t1c, t1d, t2Sim, t3a1, t3a2, t3bCross, t3bAlt, t4Fallback),
            similarArtistKeys = setOf("simband"),
            excludeIds = emptySet(),
            want = 10,
            random = Random(0),
        )

        assertEquals(10, out.size)
        // Global run of consecutive same artist never exceeds MAX_CONSECUTIVE_SAME_ARTIST (2).
        var run = 0
        var last: String? = null
        for (item in out) {
            if (item.artist == last) run++ else {
                last = item.artist
                run = 1
            }
            assertTrue(
                "Consecutive run for ${item.artist} exceeded 2 in ${out.map { it.artist }}",
                run <= RadioProgrammer.MAX_CONSECUTIVE_SAME_ARTIST,
            )
        }
        // First 5 items must be the 4 Tier-1 tracks + the 1 Tier-2 breaker (Tier 3/4 did NOT preempt Tier 1).
        assertEquals(
            setOf("t1_1", "t1_2", "t1_3", "t1_4", "t2_sim"),
            out.take(5).map { it.id }.toSet(),
        )
        // Fallback Tier 4 must still be last.
        assertEquals("t4_1", out.last().id)
    }

    @Test
    fun pickScored_deduplicatesAndPreservesFirstOccurrence() {
        val seed = track("seed", "Rock", artist = "Seed", artistId = "ar_seed", year = 2020)
        val downloadedCopy = track("gd1:d1", "Rock", artist = "Other", artistId = "ar_other", year = 2020, path = "/local/d1.flac")
        val driveCopy = track("gd1:d1", "Rock", artist = "Other", artistId = "ar_other", year = 2020, path = "")

        val out = OfflineRadio.pickScored(
            seed = seed,
            candidates = listOf(downloadedCopy, driveCopy),
            excludeIds = emptySet(),
            want = 5,
            random = Random(0),
        )

        assertEquals(1, out.size)
        assertEquals("/local/d1.flac", out.single().path)
    }
}
