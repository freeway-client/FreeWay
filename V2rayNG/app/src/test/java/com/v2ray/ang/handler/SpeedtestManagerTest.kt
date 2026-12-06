package com.v2ray.ang.handler

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SpeedtestManagerTest {

    @Test
    fun computeMbpsConvertsBytesAndDuration() {
        // 5 MB in 4 seconds = 10 Mbps.
        assertEquals(10.0, SpeedtestManager.computeMbps(5_000_000, 4_000), 0.001)
        // 1 MiB in 500 ms = ~16.78 Mbps.
        assertEquals(16.777, SpeedtestManager.computeMbps(1_048_576, 500), 0.01)
    }

    @Test
    fun computeMbpsReturnsZeroForInvalidInput() {
        assertEquals(0.0, SpeedtestManager.computeMbps(0, 1_000), 0.0)
        assertEquals(0.0, SpeedtestManager.computeMbps(1_000, 0), 0.0)
        assertEquals(0.0, SpeedtestManager.computeMbps(-5, -5), 0.0)
    }

    @Test
    fun downloadSpeedResultExposesComputedMbps() {
        val result = SpeedtestManager.DownloadSpeedResult(
            bytesRead = 2_500_000,
            durationMs = 2_000,
            throughProxy = true
        )
        assertEquals(10.0, result.mbps, 0.001)
    }
}
