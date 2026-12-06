package com.v2ray.ang.ui.compose

import com.v2ray.ang.ui.mobile.compose.FreeWayThemePreset
import com.v2ray.ang.ui.mobile.compose.colorScheme
import com.v2ray.ang.ui.mobile.compose.resolveEffectiveDark
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FreeWayThemePresetTest {

    @Test
    fun fromKeyResolvesEveryPreset() {
        assertEquals(FreeWayThemePreset.SKY, FreeWayThemePreset.fromKey("sky"))
        assertEquals(FreeWayThemePreset.MINT, FreeWayThemePreset.fromKey("mint"))
        assertEquals(FreeWayThemePreset.SAKURA, FreeWayThemePreset.fromKey("sakura"))
        assertEquals(FreeWayThemePreset.GRAPE, FreeWayThemePreset.fromKey("grape"))
        assertEquals(FreeWayThemePreset.NIGHT, FreeWayThemePreset.fromKey("night"))
    }

    @Test
    fun fromKeyFallsBackToSkyForUnknownValues() {
        assertEquals(FreeWayThemePreset.SKY, FreeWayThemePreset.fromKey(null))
        assertEquals(FreeWayThemePreset.SKY, FreeWayThemePreset.fromKey(""))
        assertEquals(FreeWayThemePreset.SKY, FreeWayThemePreset.fromKey("rainbow"))
    }

    @Test
    fun nightPresetAlwaysResolvesDark() {
        assertTrue(resolveEffectiveDark(FreeWayThemePreset.NIGHT, "0", systemDark = false))
        assertTrue(resolveEffectiveDark(FreeWayThemePreset.NIGHT, "1", systemDark = false))
        assertTrue(resolveEffectiveDark(FreeWayThemePreset.NIGHT, "2", systemDark = false))
        assertTrue(resolveEffectiveDark(FreeWayThemePreset.NIGHT, null, systemDark = false))
    }

    @Test
    fun pastelPresetsFollowNightModePreference() {
        // Force light wins over a dark system theme.
        assertFalse(resolveEffectiveDark(FreeWayThemePreset.SKY, "1", systemDark = true))
        // Force dark wins over a light system theme.
        assertTrue(resolveEffectiveDark(FreeWayThemePreset.MINT, "2", systemDark = false))
        // Follow-system defers to the system value.
        assertTrue(resolveEffectiveDark(FreeWayThemePreset.SAKURA, "0", systemDark = true))
        assertFalse(resolveEffectiveDark(FreeWayThemePreset.GRAPE, "0", systemDark = false))
        // Unknown stored values behave like follow-system.
        assertTrue(resolveEffectiveDark(FreeWayThemePreset.SKY, "bogus", systemDark = true))
        assertFalse(resolveEffectiveDark(FreeWayThemePreset.SKY, null, systemDark = false))
    }

    @Test
    fun everyPresetProvidesBothSchemes() {
        FreeWayThemePreset.entries.forEach { preset ->
            // Just materializing both schemes must not throw; the night
            // preset intentionally returns its dark scheme for both modes.
            preset.colorScheme(darkTheme = false)
            preset.colorScheme(darkTheme = true)
        }
    }
}
