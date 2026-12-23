package com.chuanyi.hyperdanmaku.hook

import kotlin.math.max

/**
 * Picks start times so that danmaku never collide.
 *
 * The stock renderer permanently drops a danmaku that would hit the one ahead of it, which happens
 * easily once messages are longer than the screen. As every danmaku moves at the same speed, a lane
 * is free again as soon as the tail of its previous danmaku has entered the screen.
 *
 * Scheduling happens on the draw thread, resets on the main thread.
 */
internal class LaneScheduler(private val minSpacingMs: Long) {
    private var freeAt = LongArray(0)
    private var viewport = 0
    private var lastNow = 0L
    private var lastStart: Long? = null

    @Synchronized
    fun reset() {
        freeAt.fill(0L)
        lastStart = null
    }

    /** Returns the start time for a danmaku that needs [entryMs] to fully enter the screen. */
    @Synchronized
    fun schedule(now: Long, lanes: Int, viewport: Int, entryMs: Long): Long {
        if (lanes != freeAt.size || viewport != this.viewport) {
            freeAt = LongArray(max(1, lanes))
            this.viewport = viewport
            lastStart = null
        } else if (now < lastNow - CLOCK_JITTER_MS) {
            // The renderer restarted its clock. Smaller steps back are normal, mostly after a resume.
            reset()
        }
        lastNow = now

        val lane = freeAt.indices.minBy { freeAt[it] }
        val start = maxOf(now, freeAt[lane], lastStart?.plus(minSpacingMs) ?: now)
        freeAt[lane] = start + entryMs
        lastStart = start
        return start
    }

    private companion object {
        const val CLOCK_JITTER_MS = 500L
    }
}
