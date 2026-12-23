package com.chuanyi.hyperdanmaku.hook

import org.junit.Assert.assertEquals
import org.junit.Test

class LaneSchedulerTest {
    private val scheduler = LaneScheduler(minSpacingMs = 1200)

    private fun schedule(now: Long, entryMs: Long, lanes: Int = 1, viewport: Int = 1200) =
        scheduler.schedule(now, lanes, viewport, entryMs)

    @Test
    fun firstMessageStartsImmediately() {
        assertEquals(500, schedule(now = 500, entryMs = 9000))
    }

    @Test
    fun singleLaneWaitsForPreviousTail() {
        schedule(now = 0, entryMs = 9000)
        assertEquals(9000, schedule(now = 100, entryMs = 2000))
        assertEquals(11000, schedule(now = 200, entryMs = 2000))
    }

    @Test
    fun secondLaneOnlyWaitsForSpacing() {
        schedule(now = 0, entryMs = 9000, lanes = 2)
        assertEquals(1200, schedule(now = 0, entryMs = 5000, lanes = 2))
        assertEquals(6200, schedule(now = 0, entryMs = 5000, lanes = 2))
    }

    @Test
    fun idleLaneDoesNotDelay() {
        schedule(now = 0, entryMs = 2000)
        assertEquals(50_000, schedule(now = 50_000, entryMs = 2000))
    }

    @Test
    fun clockRestartResetsLanes() {
        schedule(now = 80_000, entryMs = 9000)
        assertEquals(10, schedule(now = 10, entryMs = 9000))
    }

    @Test
    fun rotationAndResetClearLanes() {
        schedule(now = 0, entryMs = 9000)
        assertEquals(100, schedule(now = 100, entryMs = 9000, viewport = 2608))
        scheduler.reset()
        assertEquals(200, schedule(now = 200, entryMs = 9000, viewport = 2608))
    }

    @Test
    fun smallClockStepsBackKeepTheQueue() {
        assertEquals(20_000, schedule(now = 20_000, entryMs = 9000))
        assertEquals(29_000, schedule(now = 19_970, entryMs = 2000))
        assertEquals(31_000, schedule(now = 19_990, entryMs = 2000))
    }
}
