package com.v2ray.ang.freeway

import com.v2ray.ang.dto.TrafficUpdateMessage

/**
 * Pure per-session traffic accounting used by the daemon's stats loop.
 *
 * The core traffic counters are cumulative only between queries (each query
 * resets them), so every poll hands this accumulator the bytes seen since the
 * previous poll plus the wall-clock time of the poll. Rates are derived from
 * those deltas; totals accumulate for the lifetime of one session.
 */
class TrafficSessionAccumulator {

    var sessionStartMillis: Long = 0L
        private set
    var totalUpBytes: Long = 0L
        private set
    var totalDownBytes: Long = 0L
        private set

    private var lastPollMillis: Long = 0L

    /** Starts a fresh session at [nowMillis]; totals and rate baseline reset. */
    fun reset(nowMillis: Long) {
        sessionStartMillis = nowMillis
        totalUpBytes = 0L
        totalDownBytes = 0L
        lastPollMillis = nowMillis
    }

    /**
     * Records one poll. [upDelta]/[downDelta] are bytes counted by the core
     * since the previous poll. Returns the snapshot to publish, with rates
     * computed over the time since the previous poll (or since [reset]).
     */
    fun record(upDelta: Long, downDelta: Long, nowMillis: Long): TrafficUpdateMessage {
        if (sessionStartMillis == 0L) reset(nowMillis)
        val elapsedMillis = nowMillis - lastPollMillis
        totalUpBytes += upDelta.coerceAtLeast(0L)
        totalDownBytes += downDelta.coerceAtLeast(0L)
        lastPollMillis = nowMillis
        return TrafficUpdateMessage(
            upRateBps = rateBps(upDelta, elapsedMillis),
            downRateBps = rateBps(downDelta, elapsedMillis),
            totalUpBytes = totalUpBytes,
            totalDownBytes = totalDownBytes,
            sessionStartMillis = sessionStartMillis
        )
    }

    companion object {
        /** Bytes-per-second rate for [deltaBytes] over [elapsedMillis]; 0 when undefined. */
        fun rateBps(deltaBytes: Long, elapsedMillis: Long): Long {
            if (deltaBytes <= 0L || elapsedMillis <= 0L) return 0L
            return deltaBytes * 1000L / elapsedMillis
        }

        /** Formats a duration as H:MM:SS (hours not zero-padded, unbounded). */
        fun formatDuration(totalSeconds: Long): String {
            val seconds = totalSeconds.coerceAtLeast(0L)
            val hours = seconds / 3600
            val minutes = (seconds % 3600) / 60
            val secs = seconds % 60
            return "%d:%02d:%02d".format(hours, minutes, secs)
        }
    }
}
