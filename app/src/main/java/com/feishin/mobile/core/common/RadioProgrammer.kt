package com.feishin.mobile.core.common

import com.feishin.mobile.domain.model.Track

/**
 * Pure radio (auto-DJ) policy and queue-building math. Kept free of Android and
 * repository types so it is fully unit-testable; [com.feishin.mobile.playback.RadioFetcher]
 * supplies the network candidates and [com.feishin.mobile.playback.PlayerManager]
 * owns the trigger wiring.
 */
object RadioProgrammer {
    /** Songs fetched per radio batch. */
    const val BATCH_SIZE = 20

    /**
     * Append trigger: playback at [index] is within two songs of the end.
     * For a 20-song queue that is index 17 (the 18th song).
     */
    const val APPEND_THRESHOLD = 3

    /** Never play more than this many songs by the same artist back-to-back. */
    const val MAX_CONSECUTIVE_SAME_ARTIST = 1

    /** How many played song ids are remembered for de-duplication. */
    const val RECENT_HISTORY_CAP = 50

    fun shouldAppend(index: Int, size: Int): Boolean =
        size > 0 && index >= 0 && index >= size - APPEND_THRESHOLD

    /**
     * De-duplicates [candidates] against [excludeIds] (current queue + recent
     * history) and orders the survivors so the same artist never appears more
     * than [MAX_CONSECUTIVE_SAME_ARTIST] times in a row where possible.
     * Returns at most [want] tracks.
     */
    fun buildBatch(
        candidates: List<Track>,
        excludeIds: Set<String>,
        want: Int = BATCH_SIZE,
        initialLastTrack: Track? = null,
        seedArtistTokens: Set<String> = emptySet(),
    ): List<Track> {
        if (want <= 0) return emptyList()
        val seenIds = HashSet<String>(candidates.size)
        val fresh = ArrayList<Track>(candidates.size)
        for (t in candidates) {
            if (t.id !in excludeIds && seenIds.add(t.id)) {
                fresh += t
            }
        }
        if (fresh.isEmpty()) return emptyList()

        val targetSize = minOf(want, fresh.size)
        val cap = OfflineRadio.nonSeedArtistCap(want)
        val tokenCache = HashMap<String, Set<String>>(fresh.size * 2)
        fun tokensOf(track: Track): Set<String> =
            tokenCache.getOrPut(track.id) { OfflineRadio.spacingArtistTokens(track) }

        val nonSeedCounts = HashMap<String, Int>()
        val selected = ArrayList<Track>(targetSize)
        val deferred = ArrayList<Track>()

        for (t in fresh) {
            if (selected.size >= targetSize) break
            val toks = tokensOf(t)
            val isSeed = seedArtistTokens.isNotEmpty() && OfflineRadio.sharesArtist(toks, seedArtistTokens)
            if (isSeed || toks.isEmpty() || toks.all { (nonSeedCounts[it] ?: 0) < cap }) {
                selected += t
                if (!isSeed) {
                    for (tok in toks) nonSeedCounts[tok] = (nonSeedCounts[tok] ?: 0) + 1
                }
            } else {
                deferred += t
            }
        }
        if (selected.size < targetSize && deferred.isNotEmpty()) {
            val need = minOf(targetSize - selected.size, deferred.size)
            for (i in 0 until need) selected += deferred[i]
        }

        // Order selected tracks with MAX_CONSECUTIVE_SAME_ARTIST = 1 using token-set overlap
        // and pigeonhole urgency lookahead so no single artist dominates or clumps.
        val remainingCounts = HashMap<String, Int>()
        for (t in selected) {
            for (tok in tokensOf(t)) {
                remainingCounts[tok] = (remainingCounts[tok] ?: 0) + 1
            }
        }

        val out = ArrayList<Track>(selected.size)
        var lastTokens: Set<String> = initialLastTrack?.let { OfflineRadio.spacingArtistTokens(it) }.orEmpty()

        while (selected.isNotEmpty() && out.size < want) {
            var urgentIdx = -1
            var urgentMaxCount = 0
            var firstEligibleIdx = -1
            for (idx in selected.indices) {
                val cand = selected[idx]
                val candTokens = tokensOf(cand)
                if (OfflineRadio.sharesArtist(candTokens, lastTokens)) continue
                if (firstEligibleIdx < 0) firstEligibleIdx = idx
                val maxTokCount = candTokens.maxOfOrNull { remainingCounts[it] ?: 0 } ?: 0
                if (maxTokCount * 2 > selected.size && maxTokCount > urgentMaxCount) {
                    urgentMaxCount = maxTokCount
                    urgentIdx = idx
                }
            }
            val chosenIdx = when {
                urgentIdx >= 0 -> urgentIdx
                firstEligibleIdx >= 0 -> firstEligibleIdx
                else -> 0
            }
            val chosen = selected.removeAt(chosenIdx)
            val chosenTokens = tokensOf(chosen)
            for (tok in chosenTokens) {
                val next = (remainingCounts[tok] ?: 1) - 1
                if (next <= 0) remainingCounts.remove(tok) else remainingCounts[tok] = next
            }
            out += chosen
            lastTokens = chosenTokens
        }
        return out
    }
}

/**
 * Session-scoped memory of what radio has played or queued. Unlike the
 * rolling recent history, this only resets when radio stops, so a long
 * session never loops back to songs it already played. Oldest ids fall off
 * past [cap] so a marathon session can't grow it without bound.
 */
class RadioMemory(private val cap: Int = 500) {
    private val ids = LinkedHashSet<String>()

    fun clear() {
        ids.clear()
    }

    fun remember(id: String) {
        ids.add(id)
        while (ids.size > cap) {
            val it = ids.iterator()
            it.next()
            it.remove()
        }
    }

    fun snapshot(): Set<String> = ids.toSet()
}

/**
 * Guards radio background appends so fast taps, repeated track transitions and
 * retries can never stack two fetches or apply a stale batch.
 */
class RadioTrigger {
    private var generation = 0
    private var inFlight = false

    /** Starts a new radio session, invalidating any in-flight batch. */
    fun newSession(): Int {
        inFlight = false
        return ++generation
    }

    /** Cancels radio (new user playback, queue cleared): stale batches die. */
    fun cancel() {
        generation++
        inFlight = false
    }

    fun currentGeneration(): Int = generation

    /** True exactly once per generation until [end] / [cancel] / [newSession]. */
    fun tryBegin(gen: Int): Boolean {
        if (gen != generation || inFlight) return false
        inFlight = true
        return true
    }

    fun end(gen: Int) {
        if (gen == generation) inFlight = false
    }
}
