package com.v2ray.ang.dto

import java.io.Serializable

/**
 * Locale-neutral live traffic snapshot sent from the daemon for presentation
 * by the UI process. Rates are bytes per second; totals are bytes accumulated
 * over the current connection session (proxy + direct outbounds).
 */
data class TrafficUpdateMessage(
    val upRateBps: Long,
    val downRateBps: Long,
    val totalUpBytes: Long,
    val totalDownBytes: Long,
    val sessionStartMillis: Long,
) : Serializable
