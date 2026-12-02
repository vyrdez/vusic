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

        // Seed-aware start: index 0 is NOT Tier 1 (seed artist) when non-seed tracks exist.
        assertTrue(ids[0] !in setOf("gd1:t1_collab", "gd1:t1_amp"))
        // Both Tier 1 tracks are still included and spaced >= 2 apart.
        val t1Indices = ids.indices.filter { ids[it] in setOf("gd1:t1_collab", "gd1:t1_amp") }
        assertEquals(2, t1Indices.size)
        assertTrue("Tier 1 tracks too close: $t1Indices", t1Indices[1] - t1Indices[0] >= 2)
        // Non-seed ordering still prioritizes Tier 2 -> Tier 3a -> Tier 3b -> Tier 4.
        val nonSeedIds = ids.filterNot { it in setOf("gd1:t1_collab", "gd1:t1_amp") }
        assertEquals("gd1:t2_sim", nonSeedIds[0])
        assertEquals("gd1:t3a_era", nonSeedIds[1])
        assertEquals(setOf("gd1:t3b_old", "gd1:t3b_noyear"), nonSeedIds.subList(2, 4).toSet())
        assertEquals("gd1:t4_other", nonSeedIds[4])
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
        // Index 0 must not repeat seed artist.
        assertTrue(out[0].artist != "SeedBand")
        // Global run of consecutive same artist never exceeds MAX_CONSECUTIVE_SAME_ARTIST (1).
        for (i in 1 until out.size) {
            assertTrue(
                "Adjacent same artist at $i in ${out.map { it.artist }}",
                !OfflineRadio.sharesArtist(
                    OfflineRadio.spacingArtistTokens(out[i - 1]),
                    OfflineRadio.spacingArtistTokens(out[i]),
                ),
            )
        }
    }

    @Test
    fun mixTiered_enforcesExactQuotasAcrossAllPresets() {
        val seed = track("seed", "Electronic", artist = "Seed Artist", artistId = "ar_seed", year = 2022)
        val tier1 = (1..30).map { track("t1_$it", "Electronic", artist = "Seed Artist", artistId = "ar_seed", year = 2022) }
        val tier2 = (1..40).map { track("t2_$it", "Pop", artist = "SimArtist $it", artistId = "ar_sim_$it", year = 2021) }
        val tier3a = (1..30).map { track("t3a_$it", "Electronic", artist = "GenreArtist $it", artistId = "ar_g_$it", year = 2020) }
        val tier4 = (1..20).map { track("t4_$it", "Jazz", artist = "WildArtist $it", artistId = "ar_w_$it", year = 1995) }

        val expected = mapOf(
            10 to OfflineRadio.TierQuotas(2, 4, 3, 1),
            20 to OfflineRadio.TierQuotas(5, 8, 5, 2),
            30 to OfflineRadio.TierQuotas(7, 12, 8, 3),
            50 to OfflineRadio.TierQuotas(12, 20, 13, 5),
        )

        for ((want, q) in expected) {
            assertEquals(q, OfflineRadio.computeQuotas(want))
            assertEquals(want, q.total)
            val out = OfflineRadio.mixTiered(
                seed = seed,
                tier1 = tier1,
                tier2 = tier2,
                tier3a = tier3a,
                tier3b = emptyList(),
                tier4 = tier4,
                excludeIds = emptySet(),
                want = want,
                initialLastTrack = seed,
                random = Random(0),
            )
            assertEquals(want, out.size)
            assertEquals("Tier 1 count mismatch for want=$want", q.tier1, out.count { it.id.startsWith("t1_") })
            assertEquals("Tier 2 count mismatch for want=$want", q.tier2, out.count { it.id.startsWith("t2_") })
            assertEquals("Tier 3 count mismatch for want=$want", q.tier3, out.count { it.id.startsWith("t3a_") })
            assertEquals("Tier 4 count mismatch for want=$want", q.tier4, out.count { it.id.startsWith("t4_") })
            // Seed-aware start: index 0 never repeats seed artist.
            assertTrue("Index 0 repeated seed for want=$want", !out[0].id.startsWith("t1_"))
            // Even Tier 1 spacing: >= 2 non-seed tracks between any two Tier 1 tracks.
            val t1Positions = out.indices.filter { out[it].id.startsWith("t1_") }
            for (k in 1 until t1Positions.size) {
                val gap = t1Positions[k] - t1Positions[k - 1] - 1
                assertTrue("Tier 1 gap $gap < 2 for want=$want at $t1Positions", gap >= 2)
            }
        }
    }

    @Test
    fun spacingArtistTokens_matchesCollaboratorsAndPreservesSingleArtistNames() {
        val wwBase = OfflineRadio.spacingArtistTokens(track("1", "OST", artist = "Wuthering Waves"))
        val wwCollab = OfflineRadio.spacingArtistTokens(track("2", "OST", artist = "Wuthering Waves, lzq"))
        assertTrue(OfflineRadio.sharesArtist(wwBase, wwCollab))

        val above = OfflineRadio.spacingArtistTokens(track("3", "Trance", artist = "Above & Beyond"))
        assertEquals(setOf("above & beyond"), above)

        val lilNasX = OfflineRadio.spacingArtistTokens(track("4", "Pop", artist = "Lil Nas X"))
        assertEquals(setOf("lil nas x"), lilNasX)

        val va = OfflineRadio.spacingArtistTokens(track("5", "Pop", artist = "Various Artists"))
        val ua = OfflineRadio.spacingArtistTokens(track("6", "Pop", artist = "Unknown Artist"))
        assertTrue(va.isEmpty())
        assertTrue(ua.isEmpty())

        assertEquals("Electronic", OfflineRadio.primaryGenre("Electronic; Soundtrack"))
        assertEquals("Synthwave", OfflineRadio.primaryGenre("  Synthwave / Ambient  "))
        assertEquals(null, OfflineRadio.primaryGenre("  "))
    }

    @Test
    fun mixTiered_neverClumpsCollaboratorsAndRespectsInitialLastTrackSeam() {
        val seed = track("seed", "OST", artist = "Seed Composer", artistId = "ar_seed", year = 2024)
        val seamTail = track("tail", "OST", artist = "Wuthering Waves", artistId = "ar_ww", year = 2024)
        val tier2 = listOf(
            track("ww1", "OST", artist = "Wuthering Waves", artistId = "ar_ww1", year = 2024),
            track("ww2", "OST", artist = "Wuthering Waves, lzq", artistId = "ar_ww2", year = 2024),
            track("ww3", "OST", artist = "Wuthering Waves feat. Singer", artistId = "ar_ww3", year = 2024),
            track("ww4", "OST", artist = "Wuthering Waves / Orchestra", artistId = "ar_ww4", year = 2024),
        ) + (1..10).map { track("other_$it", "OST", artist = "Composer $it", artistId = "ar_c_$it", year = 2024) }

        val out = OfflineRadio.mixTiered(
            seed = seed,
            tier1 = emptyList(),
            tier2 = tier2,
            tier3a = emptyList(),
            tier3b = emptyList(),
            tier4 = emptyList(),
            excludeIds = emptySet(),
            want = 10,
            initialLastTrack = seamTail,
            random = Random(0),
        )

        assertEquals(10, out.size)
        // Batch seam: track 0 must not overlap with seamTail ("Wuthering Waves").
        assertTrue(
            "Track 0 collided with seamTail: ${out[0].artist}",
            !OfflineRadio.sharesArtist(
                OfflineRadio.spacingArtistTokens(seamTail),
                OfflineRadio.spacingArtistTokens(out[0]),
            ),
        )
        // Non-seed per-artist cap for want=10 is 2.
        val wwCount = out.count { "wuthering waves" in OfflineRadio.spacingArtistTokens(it) }
        assertTrue("Non-seed cap exceeded: wwCount=$wwCount", wwCount <= OfflineRadio.nonSeedArtistCap(10))
        // Zero consecutive same-artist token overlap.
        for (i in 1 until out.size) {
            assertTrue(
                "Consecutive collaborator clump at $i: ${out[i - 1].artist} -> ${out[i].artist}",
                !OfflineRadio.sharesArtist(
                    OfflineRadio.spacingArtistTokens(out[i - 1]),
                    OfflineRadio.spacingArtistTokens(out[i]),
                ),
            )
        }
    }

    @Test
    fun mixTiered_neverSpillsUpwardIntoTier1WhenNonSeedExists_andRelaxesForSingleArtistLibrary() {
        val seed = track("seed", "Rock", artist = "SeedBand", artistId = "ar_seed", year = 2022)
        val tier1 = (1..20).map { track("t1_$it", "Rock", artist = "SeedBand", artistId = "ar_seed", year = 2022) }
        val tier4 = (1..15).map { track("t4_$it", "Jazz", artist = "Alt $it", artistId = "ar_alt_$it", year = 2020) }

        // Tier 2 & 3 are empty, so their quotas must spill into Tier 4, NEVER upward into Tier 1.
        val out = OfflineRadio.mixTiered(
            seed = seed,
            tier1 = tier1,
            tier2 = emptyList(),
            tier3a = emptyList(),
            tier3b = emptyList(),
            tier4 = tier4,
            excludeIds = emptySet(),
            want = 20,
            random = Random(0),
        )
        assertEquals(20, out.size)
        assertEquals(5, out.count { it.id.startsWith("t1_") })
        assertEquals(15, out.count { it.id.startsWith("t4_") })

        // Single-artist library fallback: relaxes and fills from Tier 1 without under-filling.
        val solo = OfflineRadio.mixTiered(
            seed = seed,
            tier1 = tier1.take(10),
            tier2 = emptyList(),
            tier3a = emptyList(),
            tier3b = emptyList(),
            tier4 = emptyList(),
            excludeIds = emptySet(),
            want = 10,
            random = Random(0),
        )
        assertEquals(10, solo.size)
    }

    @Test
    fun nonSeedArtistCap_matchesSpecForAllPresets() {
        assertEquals(2, OfflineRadio.nonSeedArtistCap(10))
        assertEquals(3, OfflineRadio.nonSeedArtistCap(20))
        assertEquals(5, OfflineRadio.nonSeedArtistCap(30))
        assertEquals(6, OfflineRadio.nonSeedArtistCap(50))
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
