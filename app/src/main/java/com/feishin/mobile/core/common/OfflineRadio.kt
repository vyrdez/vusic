package com.feishin.mobile.core.common

import com.feishin.mobile.domain.model.Track
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

/**
 * Pure offline-radio selection. With no network, radio draws only from what is
 * already downloaded: same-genre songs first, then anything else, minus what is
 * already queued or recently played. When online for a backend without server
 * radio mixes (such as Google Drive), indexed Drive tracks can be combined with
 * downloaded songs while keeping the same genre-first, duplicate-free behavior.
 */
object OfflineRadio {

    private val COLLABORATOR_SPLIT_REGEX = Regex("""(?i)\s*(?:feat\.?|ft\.?|featuring|&|,|×|\bx\b)\s*""")
    private val GENRE_SPLIT_REGEX = Regex("""\s*[;/,|]\s*""")
    private const val ERA_WINDOW_YEARS = 10

    fun pick(
        downloaded: List<Track>,
        driveTracks: List<Track>,
        seedGenre: String?,
        excludeIds: Set<String>,
        want: Int = 20,
    ): List<Track> = pick(
        downloaded = downloaded + driveTracks,
        seedGenre = seedGenre,
        excludeIds = excludeIds,
        want = want,
    )

    fun pick(
        downloaded: List<Track>,
        seedGenre: String?,
        excludeIds: Set<String>,
        want: Int = 20,
    ): List<Track> {
        if (want <= 0) return emptyList()
        val pool = downloaded.filter { it.id !in excludeIds }
        if (pool.isEmpty()) return emptyList()
        val genre = seedGenre?.takeIf { it.isNotBlank() }
        val sameGenre = if (genre == null) emptyList() else pool.filter { it.genre.equals(genre, true) }
        val others = pool.filterNot { it.genre.equals(genre, true) }
        val out = ArrayList<Track>(minOf(want, pool.size))
        val seen = HashSet<String>()
        for (t in sameGenre + others) {
            if (out.size >= want) break
            if (seen.add(t.id)) out += t
        }
        return out
    }

    /**
     * 4-tier local scoring selection:
     * 1. Same artist (matching `seed.artistId` or normalized `seed.artist` / collaborator tokens)
     * 2. Similar artists (matching `similarArtistKeys` from local playlists & play history)
     * 3a. Same multi-genre token + within ±10 years of `seed.year`
     * 3b. Same multi-genre token (other eras or missing year)
     * 4. Fallback pool
     *
     * Shuffles within each tier with [random], then fills sequentially while carrying
     * `(lastArtist, consecutiveRun)` across tier boundaries so [RadioProgrammer.MAX_CONSECUTIVE_SAME_ARTIST]
     * holds globally without letting lower-tier tracks preempt higher tiers.
     */
    fun pickScored(
        seed: Track,
        candidates: List<Track>,
        similarArtistKeys: Set<String> = emptySet(),
        excludeIds: Set<String>,
        want: Int = RadioProgrammer.BATCH_SIZE,
        random: Random = Random.Default,
    ): List<Track> {
        if (want <= 0 || candidates.isEmpty()) return emptyList()

        val excluded = if (seed.id.isNotBlank()) excludeIds + seed.id else excludeIds
        val seenIds = HashSet<String>(candidates.size)
        val uniquePool = ArrayList<Track>(candidates.size)
        for (track in candidates) {
            if (track.id !in excluded && seenIds.add(track.id)) {
                uniquePool += track
            }
        }
        if (uniquePool.isEmpty()) return emptyList()

        val seedArtistId = seed.artistId?.trim()?.takeIf { it.isNotEmpty() }?.lowercase(Locale.ROOT)
        val seedArtistTokens = artistTokens(seed.artist)
        val normalizedSimilar = HashSet<String>(similarArtistKeys.size * 2)
        for (raw in similarArtistKeys) {
            val trimmed = raw.trim().lowercase(Locale.ROOT)
            if (trimmed.isEmpty()) continue
            normalizedSimilar += trimmed
            normalizedSimilar += artistTokens(trimmed)
        }
        val seedGenreTokens = genreTokens(seed.genre)
        val seedYear = seed.year

        val tier1 = ArrayList<Track>()
        val tier2 = ArrayList<Track>()
        val tier3a = ArrayList<Track>()
        val tier3b = ArrayList<Track>()
        val tier4 = ArrayList<Track>()

        for (track in uniquePool) {
            val candArtistId = track.artistId?.trim()?.takeIf { it.isNotEmpty() }?.lowercase(Locale.ROOT)
            val candTokens = artistTokens(track.artist)
            val isTier1 = (seedArtistId != null && candArtistId == seedArtistId) ||
                (seedArtistTokens.isNotEmpty() && candTokens.any { it in seedArtistTokens })
            if (isTier1) {
                tier1 += track
                continue
            }

            if (normalizedSimilar.isNotEmpty()) {
                val candProfileId = track.sourceProfileId?.takeIf { it.isNotBlank() }
                    ?: GlobalId.profileIdOrNull(track.id)
                val candStrippedId = candArtistId?.let {
                    stripProfilePrefix(it, candProfileId).lowercase(Locale.ROOT)
                }?.takeIf { it.isNotEmpty() }
                val isTier2 = candTokens.any { it in normalizedSimilar } ||
                    (candArtistId != null && candArtistId in normalizedSimilar) ||
                    (candStrippedId != null && candStrippedId in normalizedSimilar)
                if (isTier2) {
                    tier2 += track
                    continue
                }
            }

            if (seedGenreTokens.isNotEmpty()) {
                val candGenres = genreTokens(track.genre)
                if (candGenres.any { it in seedGenreTokens }) {
                    val trackYear = track.year
                    if (trackYear != null && seedYear != null && abs(trackYear - seedYear) <= ERA_WINDOW_YEARS) {
                        tier3a += track
                    } else {
                        tier3b += track
                    }
                    continue
                }
            }

            tier4 += track
        }

        val queues = listOf(tier1, tier2, tier3a, tier3b, tier4)
        for (q in queues) {
            if (q.size > 1) q.shuffle(random)
        }

        val out = ArrayList<Track>(minOf(want, uniquePool.size))
        var lastArtist: String? = null
        var consecutiveRun = 0

        while (out.size < want) {
            var chosen: Track? = null
            for (q in queues) {
                if (q.isEmpty()) continue
                val idx = q.indexOfFirst { track ->
                    val key = track.consecutiveArtistKey()
                    !(key == lastArtist && consecutiveRun >= RadioProgrammer.MAX_CONSECUTIVE_SAME_ARTIST)
                }
                if (idx >= 0) {
                    chosen = q.removeAt(idx)
                    break
                }
            }
            if (chosen == null) {
                val fallbackQueue = queues.firstOrNull { it.isNotEmpty() } ?: break
                chosen = fallbackQueue.removeAt(0)
            }
            out += chosen
            val key = chosen.consecutiveArtistKey()
            if (key == lastArtist) {
                consecutiveRun++
            } else {
                lastArtist = key
                consecutiveRun = 1
            }
        }
        return out
    }

    internal fun artistTokens(raw: String): Set<String> {
        val full = raw.trim().lowercase(Locale.ROOT)
        if (full.isEmpty()) return emptySet()
        val out = HashSet<String>(4)
        out += full
        for (part in raw.split(COLLABORATOR_SPLIT_REGEX)) {
            val token = part.trim().lowercase(Locale.ROOT)
            if (token.isNotEmpty()) out += token
        }
        return out
    }

    internal fun genreTokens(raw: String?): Set<String> {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return emptySet()
        val out = HashSet<String>(4)
        for (part in trimmed.split(GENRE_SPLIT_REGEX)) {
            val token = part.trim().lowercase(Locale.ROOT)
            if (token.isNotEmpty()) out += token
        }
        return out
    }

    internal fun stripProfilePrefix(raw: String, profileId: String? = null): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val pid = profileId?.trim()?.takeIf { it.isNotEmpty() }
        if (pid != null && trimmed.startsWith("$pid:", ignoreCase = true)) {
            return trimmed.substring(pid.length + 1)
        }
        val parsed = GlobalId.parse(trimmed) ?: return trimmed
        // Drive artist/album keys can already be unprefixed ("ar:<hash>", "al:<hash>").
        return if (parsed.first.equals("ar", ignoreCase = true) || parsed.first.equals("al", ignoreCase = true)) {
            trimmed
        } else {
            parsed.second
        }
    }

    private fun Track.consecutiveArtistKey(): String =
        artist.trim().lowercase(Locale.ROOT)
            .ifEmpty { artistId?.trim()?.lowercase(Locale.ROOT).orEmpty() }
            .ifEmpty { "__unknown__" }
}
