package com.v2ray.ang.ui.mobile.main.component

import com.v2ray.ang.enums.RoutingType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class FreeWayRoutingModeTest {

    @Test
    fun fromPrefResolvesEveryMode() {
        assertEquals(FreeWayRoutingMode.Rule, FreeWayRoutingMode.fromPref("rule"))
        assertEquals(FreeWayRoutingMode.Global, FreeWayRoutingMode.fromPref("global"))
        assertEquals(FreeWayRoutingMode.Custom, FreeWayRoutingMode.fromPref("custom"))
    }

    @Test
    fun fromPrefFallsBackToRuleForUnknownValues() {
        assertEquals(FreeWayRoutingMode.Rule, FreeWayRoutingMode.fromPref(null))
        assertEquals(FreeWayRoutingMode.Rule, FreeWayRoutingMode.fromPref(""))
        assertEquals(FreeWayRoutingMode.Rule, FreeWayRoutingMode.fromPref("black"))
    }

    @Test
    fun ruleAndGlobalMapToPresetRulesets() {
        assertEquals(RoutingType.WHITE, FreeWayRoutingMode.Rule.presetType)
        assertEquals(RoutingType.GLOBAL, FreeWayRoutingMode.Global.presetType)
    }

    @Test
    fun customModeHasNoPresetSoUserRulesetsStayUntouched() {
        assertNull(FreeWayRoutingMode.Custom.presetType)
    }
}
