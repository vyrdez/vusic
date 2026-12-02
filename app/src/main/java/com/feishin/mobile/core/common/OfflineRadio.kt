package com.feishin.mobile.core.common

import com.feishin.mobile.domain.model.Track
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.round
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
    private val SPACING_COLLABORATOR_SPLIT_REGEX = Regex("""(?i)\s*(?:feat\.?|ft\.?|featuring|\bwith\b|;|/|×|,)\s*""")
    private val IGNORED_ARTIST_TOKENS = setOf("various artists", "unknown artist")
    private val GENRE_SPLIT_REGEX = Regex("""\s*[;/,|]\s*""")
    private const val ERA_WINDOW_YEARS = 10

    data class TierQuotas(
        val tier1: Int,
        val tier2: Int,
        val tier3: Int,
        val tier4: Int,
    ) {
        val total: Int get() = tier1 + tier2 + tier3 + tier4
    }

    internal fun computeQuotas(want: Int): TierQuotas {
        if (want <= 0) return TierQuotas(0, 0, 0, 0)
        val q1 = (want * 0.25).toInt()
        val q2 = (want * 0.40).toInt()
        val q4 = if (want >= 5) round(want * 0.10).toInt().coerceAtLeast(1) else 0
        val q3 = (want - q1 - q2 - q4).coerceAtLeast(0)
        return TierQuotas(tier1 = q1, tier2 = q2, tier3 = q3, tier4 = q4)
    }

    internal fun nonSeedArtistCap(want: Int): Int {
        if (want <= 0) return 0
        return minOf(maxOf(2, ceil(want * 0.15).toInt()), 6)
    }

    internal fun spacingArtistTokens(track: Track): Set<String> {
        val raw = track.artist.trim()
        if (raw.isEmpty()) {
            val id = track.artistId?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
            return if (id != null && id !in IGNORED_ARTIST_TOKENS) setOf(id) else emptySet()
        }
        val lowerRaw = raw.lowercase(Locale.ROOT)
        if (lowerRaw in IGNORED_ARTIST_TOKENS) return emptySet()
        val out = HashSet<String>(4)
        for (part in raw.split(SPACING_COLLABORATOR_SPLIT_REGEX)) {
            val token = part.trim().trim('(', ')', '[', ']').trim().lowercase(Locale.ROOT)
            if (token.isNotEmpty() && token !in IGNORED_ARTIST_TOKENS) {
                out += token
            }
        }
        return out
    }

    internal fun sharesArtist(a: Set<String>, b: Set<String>): Boolean =
        a.isNotEmpty() && b.isNotEmpty() && a.any { it in b }

    internal fun primaryGenre(raw: String?): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return trimmed.split(GENRE_SPLIT_REGEX)
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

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
     * Delegates to [mixTiered] to enforce 25/40/25/10 quotas, downward/sideways-only spill,
     * even Tier 1 spacing, [RadioProgrammer.MAX_CONSECUTIVE_SAME_ARTIST] = 1 via token-set
     * overlap, and per-artist caps.
     */
    fun pickScored(
        seed: Track,
        candidates: List<Track>,
        similarArtistKeys: Set<String> = emptySet(),
        excludeIds: Set<String>,
        want: Int = RadioProgrammer.BATCH_SIZE,
        initialLastTrack: Track? = seed,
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

        return mixTiered(
            seed = seed,
            tier1 = tier1,
            tier2 = tier2,
            tier3a = tier3a,
            tier3b = tier3b,
            tier4 = tier4,
            excludeIds = excludeIds,
            want = want,
            initialLastTrack = initialLastTrack,
            random = random,
        )
    }

    /**
     * Unified quota-based radio mixer ("Mostly On-Theme, Lightly Mixed").
     *
     * Enforces:
     * - `seed.id` always excluded.
     * - 25% Tier 1 / 40% Tier 2 / 25% Tier 3 (`3a` before `3b`) / 10% Tier 4 quotas.
     * - Downward/sideways-only spill; Tier 2/3/4 never spill upward into Tier 1 unless
     *   no non-seed tracks remain in the candidate pool.
     * - Non-seed per-artist cap (`nonSeedArtistCap(want)`), relaxed only if the remaining
     *   pool cannot otherwise fill `want`.
     * - Even Tier 1 spacing (`minSeedGap >= 2`, never slot `0` when non-seed exists).
     * - `MAX_CONSECUTIVE_SAME_ARTIST = 1` via token-set overlap starting from [initialLastTrack].
     */
    fun mixTiered(
        seed: Track,
        tier1: List<Track>,
        tier2: List<Track>,
        tier3a: List<Track>,
        tier3b: List<Track>,
        tier4: List<Track>,
        excludeIds: Set<String>,
        want: Int = RadioProgrammer.BATCH_SIZE,
        initialLastTrack: Track? = seed,
        random: Random = Random.Default,
    ): List<Track> {
        if (want <= 0) return emptyList()

        val excluded = if (seed.id.isNotBlank()) excludeIds + seed.id else excludeIds
        val seenIds = HashSet<String>()

        fun cleanShuffle(src: List<Track>): ArrayList<Track> {
            val out = ArrayList<Track>(src.size)
            for (t in src) {
                if (t.id !in excluded && seenIds.add(t.id)) {
                    out += t
                }
            }
            if (out.size > 1) out.shuffle(random)
            return out
        }

        val t1Pool = cleanShuffle(tier1)
        val t2Pool = cleanShuffle(tier2)
        val t3aPool = cleanShuffle(tier3a)
        val t3bPool = cleanShuffle(tier3b)
        val t3Pool = ArrayList<Track>(t3aPool.size + t3bPool.size).apply {
            addAll(t3aPool)
            addAll(t3bPool)
        }
        val t4Pool = cleanShuffle(tier4)

        val totalAvailable = t1Pool.size + t2Pool.size + t3Pool.size + t4Pool.size
        if (totalAvailable == 0) return emptyList()
        val targetSize = minOf(want, totalAvailable)

        val quotas = computeQuotas(want)
        val cap = nonSeedArtistCap(want)

        val tokenCache = HashMap<String, Set<String>>(totalAvailable * 2)
        fun tokensOf(track: Track): Set<String> =
            tokenCache.getOrPut(track.id) { spacingArtistTokens(track) }

        val nonSeedCounts = HashMap<String, Int>()
        fun canTakeNonSeed(track: Track, enforceCap: Boolean): Boolean {
            if (!enforceCap) return true
            val toks = tokensOf(track)
            if (toks.isEmpty()) return true
            return toks.all { (nonSeedCounts[it] ?: 0) < cap }
        }

        fun recordNonSeed(track: Track) {
            for (tok in tokensOf(track)) {
                nonSeedCounts[tok] = (nonSeedCounts[tok] ?: 0) + 1
            }
        }

        fun takeFromNonSeed(
            pool: ArrayList<Track>,
            dest: ArrayList<Track>,
            count: Int,
            enforceCap: Boolean,
        ): Int {
            if (count <= 0 || pool.isEmpty()) return 0
            var taken = 0
            var i = 0
            while (taken < count && i < pool.size) {
                val cand = pool[i]
                if (canTakeNonSeed(cand, enforceCap)) {
                    pool.removeAt(i)
                    recordNonSeed(cand)
                    dest += cand
                    taken++
                } else {
                    i++
                }
            }
            return taken
        }

        val pickedT1 = ArrayList<Track>(quotas.tier1)
        val pickedT2 = ArrayList<Track>(quotas.tier2)
        val pickedT3 = ArrayList<Track>(quotas.tier3)
        val pickedT4 = ArrayList<Track>(quotas.tier4)

        // 1. Primary quota draws.
        val take1 = minOf(quotas.tier1, t1Pool.size)
        repeat(take1) { pickedT1 += t1Pool.removeAt(0) }
        var rem1 = quotas.tier1 - take1

        val take2 = takeFromNonSeed(t2Pool, pickedT2, quotas.tier2, enforceCap = true)
        var rem2 = quotas.tier2 - take2

        val take3 = takeFromNonSeed(t3Pool, pickedT3, quotas.tier3, enforceCap = true)
        var rem3 = quotas.tier3 - take3

        val take4 = takeFromNonSeed(t4Pool, pickedT4, quotas.tier4, enforceCap = true)
        var rem4 = quotas.tier4 - take4

        // 2. Strict downward / sideways spill (respecting non-seed artist cap).
        // Unused Tier 1 -> Tier 2 -> Tier 3 -> Tier 4
        if (rem1 > 0) rem1 -= takeFromNonSeed(t2Pool, pickedT2, rem1, enforceCap = true)
        if (rem1 > 0) rem1 -= takeFromNonSeed(t3Pool, pickedT3, rem1, enforceCap = true)
        if (rem1 > 0) rem1 -= takeFromNonSeed(t4Pool, pickedT4, rem1, enforceCap = true)

        // Unused Tier 2 -> Tier 3 -> Tier 4
        if (rem2 > 0) rem2 -= takeFromNonSeed(t3Pool, pickedT3, rem2, enforceCap = true)
        if (rem2 > 0) rem2 -= takeFromNonSeed(t4Pool, pickedT4, rem2, enforceCap = true)

        // Unused Tier 3 -> Tier 2 -> Tier 4
        if (rem3 > 0) rem3 -= takeFromNonSeed(t2Pool, pickedT2, rem3, enforceCap = true)
        if (rem3 > 0) rem3 -= takeFromNonSeed(t4Pool, pickedT4, rem3, enforceCap = true)

        // Unused Tier 4 -> Tier 3 -> Tier 2
        if (rem4 > 0) rem4 -= takeFromNonSeed(t3Pool, pickedT3, rem4, enforceCap = true)
        if (rem4 > 0) rem4 -= takeFromNonSeed(t2Pool, pickedT2, rem4, enforceCap = true)

        // 3. Soft relaxation of non-seed per-artist cap ONLY if needed to fill targetSize.
        var stillNeeded = targetSize - (pickedT1.size + pickedT2.size + pickedT3.size + pickedT4.size)
        if (stillNeeded > 0) stillNeeded -= takeFromNonSeed(t2Pool, pickedT2, stillNeeded, enforceCap = false)
        if (stillNeeded > 0) stillNeeded -= takeFromNonSeed(t3Pool, pickedT3, stillNeeded, enforceCap = false)
        if (stillNeeded > 0) stillNeeded -= takeFromNonSeed(t4Pool, pickedT4, stillNeeded, enforceCap = false)

        // 4. Final fallback: only spill upward into Tier 1 when no non-seed tracks remain anywhere.
        if (stillNeeded > 0 && t1Pool.isNotEmpty()) {
            val extraT1 = minOf(stillNeeded, t1Pool.size)
            repeat(extraT1) { pickedT1 += t1Pool.removeAt(0) }
        }

        // 5. Interleave & space tracks:
        //    - Seed-aware start via initialLastTrack
        //    - Never place Tier 1 at index 0 when non-seed candidates exist
        //    - Even Tier 1 spacing with minSeedGap = max(2, want / max(1, q1) - 1)
        //    - MAX_CONSECUTIVE_SAME_ARTIST = 1 via token-set overlap
        val nonSeedPool = ArrayList<Track>(pickedT2.size + pickedT3.size + pickedT4.size).apply {
            addAll(pickedT2)
            addAll(pickedT3)
            addAll(pickedT4)
        }
        val t1Queue = ArrayDeque<Track>(pickedT1)
        val totalToPlace = t1Queue.size + nonSeedPool.size
        val out = ArrayList<Track>(totalToPlace)

        val minSeedGap = maxOf(2, (want / maxOf(1, quotas.tier1)) - 1)
        val effectiveGap = if (t1Queue.isNotEmpty() && nonSeedPool.isNotEmpty()) {
            minOf(minSeedGap, nonSeedPool.size / t1Queue.size)
        } else {
            0
        }

        // Track remaining counts per non-seed artist token for pigeonhole anti-clumping lookahead.
        val remainingNonSeedCounts = HashMap<String, Int>()
        for (t in nonSeedPool) {
            for (tok in tokensOf(t)) {
                remainingNonSeedCounts[tok] = (remainingNonSeedCounts[tok] ?: 0) + 1
            }
        }

        fun pickNextNonSeed(lastTokens: Set<String>): Track? {
            if (nonSeedPool.isEmpty()) return null
            // Check if any eligible artist token is at the pigeonhole threshold
            // (count * 2 > pool.size) so we schedule it now before it clumps at the tail.
            var urgentIdx = -1
            var urgentMaxCount = 0
            var firstEligibleIdx = -1
            for (idx in nonSeedPool.indices) {
                val cand = nonSeedPool[idx]
                val candTokens = tokensOf(cand)
                if (sharesArtist(candTokens, lastTokens)) continue
                if (firstEligibleIdx < 0) firstEligibleIdx = idx
                val maxTokCount = candTokens.maxOfOrNull { remainingNonSeedCounts[it] ?: 0 } ?: 0
                if (maxTokCount * 2 > nonSeedPool.size && maxTokCount > urgentMaxCount) {
                    urgentMaxCount = maxTokCount
                    urgentIdx = idx
                }
            }
            val chosenIdx = when {
                urgentIdx >= 0 -> urgentIdx
                firstEligibleIdx >= 0 -> firstEligibleIdx
                else -> 0
            }
            val chosen = nonSeedPool.removeAt(chosenIdx)
            for (tok in tokensOf(chosen)) {
                val next = (remainingNonSeedCounts[tok] ?: 1) - 1
                if (next <= 0) remainingNonSeedCounts.remove(tok) else remainingNonSeedCounts[tok] = next
            }
            return chosen
        }

        var lastTokens: Set<String> = initialLastTrack?.let { spacingArtistTokens(it) }.orEmpty()
        var nonSeedSinceLastT1 = 0

        while (out.size < totalToPlace) {
            val slot = out.size
            val nextT1 = t1Queue.firstOrNull()
            val t1ConflictsWithLast = nextT1 != null && sharesArtist(tokensOf(nextT1), lastTokens)
            val canPlaceT1 = nextT1 != null && (
                nonSeedPool.isEmpty() ||
                    (slot > 0 && nonSeedSinceLastT1 >= effectiveGap && !t1ConflictsWithLast)
                )

            val chosen: Track = if (canPlaceT1) {
                nonSeedSinceLastT1 = 0
                t1Queue.removeFirst()
            } else {
                val ns = pickNextNonSeed(lastTokens)
                if (ns != null) {
                    nonSeedSinceLastT1++
                    ns
                } else {
                    nonSeedSinceLastT1 = 0
                    t1Queue.removeFirst()
                }
            }

            out += chosen
            lastTokens = tokensOf(chosen)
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

}
