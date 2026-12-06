package com.v2ray.ang.freeway

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TrafficSessionAccumulatorTest {

    @Test
    fun rateBpsComputesBytesPerSecond() {
        assertEquals(2000L, TrafficSessionAccumulator.rateBps(2000, 1000))
        assertEquals(1500L, TrafficSessionAccumulator.rateBps(3000, 2000))
        assertEquals(1L, TrafficSessionAccumulator.rateBps(1, 1000))
    }

    @Test
    fun rateBpsIsZeroForUndefinedInputs() {
        assertEquals(0L, TrafficSessionAccumulator.rateBps(0, 1000))
        assertEquals(0L, TrafficSessionAccumulator.rateBps(-5, 1000))
        assertEquals(0L, TrafficSessionAccumulator.rateBps(100, 0))
        assertEquals(0L, TrafficSessionAccumulator.rateBps(100, -10))
    }

    @Test
    fun recordAccumulatesTotalsAndDerivesRatesFromDeltas() {
        val acc = TrafficSessionAccumulator()
        acc.reset(10_000L)

        val first = acc.record(upDelta = 3000, downDelta = 6000, nowMillis = 11_000L)
        assertEquals(3000L, first.upRateBps)
        assertEquals(6000L, first.downRateBps)
        assertEquals(3000L, first.totalUpBytes)
        assertEquals(6000L, first.totalDownBytes)
        assertEquals(10_000L, first.sessionStartMillis)

        // A slower second poll: rates follow the delta over its own interval,
        // totals keep accumulating.
        val second = acc.record(upDelta = 1000, downDelta = 0, nowMillis = 13_000L)
        assertEquals(500L, second.upRateBps)
        assertEquals(0L, second.downRateBps)
        assertEquals(4000L, second.totalUpBytes)
        assertEquals(6000L, second.totalDownBytes)
        assertEquals(10_000L, second.sessionStartMillis)
    }

    @Test
    fun recordWithoutResetStartsSessionAtFirstPoll() {
        val acc = TrafficSessionAccumulator()
        val snapshot = acc.record(upDelta = 100, downDelta = 200, nowMillis = 5_000L)
        assertEquals(5_000L, snapshot.sessionStartMillis)
        assertEquals(100L, snapshot.totalUpBytes)
        assertEquals(200L, snapshot.totalDownBytes)
        // First poll has no elapsed interval, so rates are zero.
        assertEquals(0L, snapshot.upRateBps)
        assertEquals(0L, snapshot.downRateBps)
    }

    @Test
    fun resetClearsTotalsAndMovesSessionStart() {
        val acc = TrafficSessionAccumulator()
        acc.reset(1_000L)
        acc.record(upDelta = 500, downDelta = 500, nowMillis = 2_000L)
        acc.reset(9_000L)
        val snapshot = acc.record(upDelta = 10, downDelta = 20, nowMillis = 10_000L)
        assertEquals(9_000L, snapshot.sessionStartMillis)
        assertEquals(10L, snapshot.totalUpBytes)
        assertEquals(20L, snapshot.totalDownBytes)
    }

    @Test
    fun negativeDeltasNeverDecreaseTotals() {
        val acc = TrafficSessionAccumulator()
        acc.reset(0L)
        acc.record(upDelta = 100, downDelta = 100, nowMillis = 1000L)
        val snapshot = acc.record(upDelta = -50, downDelta = -50, nowMillis = 2000L)
        assertEquals(100L, snapshot.totalUpBytes)
        assertEquals(100L, snapshot.totalDownBytes)
        assertEquals(0L, snapshot.upRateBps)
    }

    @Test
    fun formatDurationFormatsHms() {
        assertEquals("0:00:00", TrafficSessionAccumulator.formatDuration(0))
        assertEquals("0:00:09", TrafficSessionAccumulator.formatDuration(9))
        assertEquals("0:01:05", TrafficSessionAccumulator.formatDuration(65))
        assertEquals("1:00:00", TrafficSessionAccumulator.formatDuration(3600))
        assertEquals("12:34:56", TrafficSessionAccumulator.formatDuration(45296))
        assertEquals("0:00:00", TrafficSessionAccumulator.formatDuration(-3))
    }
}
