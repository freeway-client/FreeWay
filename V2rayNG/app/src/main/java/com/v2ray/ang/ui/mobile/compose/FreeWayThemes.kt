package com.v2ray.ang.ui.mobile.compose

import androidx.annotation.StringRes
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.v2ray.ang.R

/**
 * FreeWay color presets: five switchable identities applied app-wide through
 * [AppTheme]. The pastel presets ship a light scheme plus a harmonized dark
 * variant (used when night mode is on); [NIGHT] is a dark-only identity and
 * forces dark rendering wherever it is selected.
 */
enum class FreeWayThemePreset(
    val key: String,
    @StringRes val labelRes: Int,
    val swatch: Color
) {
    SKY("sky", R.string.freeway_theme_sky, Color(0xFF29B6F6)),
    MINT("mint", R.string.freeway_theme_mint, Color(0xFF2FD3A6)),
    SAKURA("sakura", R.string.freeway_theme_sakura, Color(0xFFF27BA7)),
    GRAPE("grape", R.string.freeway_theme_grape, Color(0xFF9575CD)),
    NIGHT("night", R.string.freeway_theme_night, Color(0xFF35507A));

    companion object {
        fun fromKey(key: String?): FreeWayThemePreset =
            entries.firstOrNull { it.key == key } ?: SKY
    }
}

/**
 * Resolves whether the UI renders dark for [preset] combined with the stored
 * night-mode preference ("0" follow system, "1" force light, "2" force
 * dark). The night preset always renders dark.
 */
fun resolveEffectiveDark(preset: FreeWayThemePreset, nightMode: String?, systemDark: Boolean): Boolean {
    if (preset == FreeWayThemePreset.NIGHT) return true
    return when (nightMode) {
        "1" -> false
        "2" -> true
        else -> systemDark
    }
}

/** The Material color scheme for this preset in the requested mode. */
fun FreeWayThemePreset.colorScheme(darkTheme: Boolean): ColorScheme = when (this) {
    FreeWayThemePreset.SKY -> if (darkTheme) SkyDark else SkyLight
    FreeWayThemePreset.MINT -> if (darkTheme) MintDark else MintLight
    FreeWayThemePreset.SAKURA -> if (darkTheme) SakuraDark else SakuraLight
    FreeWayThemePreset.GRAPE -> if (darkTheme) GrapeDark else GrapeLight
    FreeWayThemePreset.NIGHT -> NightScheme
}

private val SkyLight = lightColorScheme(
    primary = Color(0xFF0288D1),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC4E9FD),
    onPrimaryContainer = Color(0xFF003A5C),
    secondary = Color(0xFF00897B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFB2DFDB),
    onSecondaryContainer = Color(0xFF00382E),
    tertiary = Color(0xFF00A896),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFB8F1E6),
    onTertiaryContainer = Color(0xFF00382E),
    background = Color(0xFFF3FAFE),
    onBackground = Color(0xFF10222E),
    surface = Color(0xFFFDFEFF),
    onSurface = Color(0xFF10222E),
    surfaceVariant = Color(0xFFD9EDF7),
    onSurfaceVariant = Color(0xFF3D5566),
    outline = Color(0xFF6E8CA0),
    outlineVariant = Color(0xFFC3DCEA),
    inverseSurface = Color(0xFF12303F),
    inverseOnSurface = Color(0xFFDFF3FD),
    inversePrimary = Color(0xFF7FD4FF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF8FD),
    surfaceContainer = Color(0xFFE6F3FB),
    surfaceContainerHigh = Color(0xFFDCEEF9),
    surfaceContainerHighest = Color(0xFFCFE7F5)
)

private val SkyDark = darkColorScheme(
    primary = Color(0xFF4FC3F7),
    onPrimary = Color(0xFF00344D),
    primaryContainer = Color(0xFF01579B),
    onPrimaryContainer = Color(0xFFC4E9FD),
    secondary = Color(0xFF4DB6AC),
    onSecondary = Color(0xFF00382E),
    secondaryContainer = Color(0xFF00695C),
    onSecondaryContainer = Color(0xFFB2DFDB),
    tertiary = Color(0xFF3EDBB5),
    onTertiary = Color(0xFF00382E),
    tertiaryContainer = Color(0xFF00594A),
    onTertiaryContainer = Color(0xFFB8F1E6),
    background = Color(0xFF0A1826),
    onBackground = Color(0xFFDCEEF7),
    surface = Color(0xFF0E2233),
    onSurface = Color(0xFFDCEEF7),
    surfaceVariant = Color(0xFF27465C),
    onSurfaceVariant = Color(0xFFA9C6D8),
    outline = Color(0xFF5B7A90),
    outlineVariant = Color(0xFF27465C),
    inverseSurface = Color(0xFFDCEEF7),
    inverseOnSurface = Color(0xFF0A1826),
    inversePrimary = Color(0xFF0288D1),
    surfaceContainerLowest = Color(0xFF060F18),
    surfaceContainerLow = Color(0xFF0C1E2E),
    surfaceContainer = Color(0xFF102838),
    surfaceContainerHigh = Color(0xFF16334A),
    surfaceContainerHighest = Color(0xFF1D4059)
)

private val MintLight = lightColorScheme(
    primary = Color(0xFF009E77),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB9F0DC),
    onPrimaryContainer = Color(0xFF00382A),
    secondary = Color(0xFF26A69A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC2EFE7),
    onSecondaryContainer = Color(0xFF00382E),
    tertiary = Color(0xFF5FB878),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD3F2DC),
    onTertiaryContainer = Color(0xFF0B3D24),
    background = Color(0xFFF2FBF7),
    onBackground = Color(0xFF12271F),
    surface = Color(0xFFFDFFFE),
    onSurface = Color(0xFF12271F),
    surfaceVariant = Color(0xFFD8F0E5),
    onSurfaceVariant = Color(0xFF3D5A4E),
    outline = Color(0xFF6FA08F),
    outlineVariant = Color(0xFFC2E4D6),
    inverseSurface = Color(0xFF12352A),
    inverseOnSurface = Color(0xFFDFF7EC),
    inversePrimary = Color(0xFF5FE3BC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFFAF4),
    surfaceContainer = Color(0xFFE4F5EC),
    surfaceContainerHigh = Color(0xFFD8EFE2),
    surfaceContainerHighest = Color(0xFFC9E9D8)
)

private val MintDark = darkColorScheme(
    primary = Color(0xFF3EDBB5),
    onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF065F46),
    onPrimaryContainer = Color(0xFFB9F0DC),
    secondary = Color(0xFF4DB6AC),
    onSecondary = Color(0xFF00382E),
    secondaryContainer = Color(0xFF0B4F43),
    onSecondaryContainer = Color(0xFFC2EFE7),
    tertiary = Color(0xFF7ED491),
    onTertiary = Color(0xFF0B3D24),
    tertiaryContainer = Color(0xFF14532D),
    onTertiaryContainer = Color(0xFFD3F2DC),
    background = Color(0xFF0A1F1A),
    onBackground = Color(0xFFDCF5E9),
    surface = Color(0xFF0E2A23),
    onSurface = Color(0xFFDCF5E9),
    surfaceVariant = Color(0xFF274E42),
    onSurfaceVariant = Color(0xFFA9D8C6),
    outline = Color(0xFF5B9080),
    outlineVariant = Color(0xFF274E42),
    inverseSurface = Color(0xFFDCF5E9),
    inverseOnSurface = Color(0xFF0A1F1A),
    inversePrimary = Color(0xFF009E77),
    surfaceContainerLowest = Color(0xFF061511),
    surfaceContainerLow = Color(0xFF0C241E),
    surfaceContainer = Color(0xFF103028),
    surfaceContainerHigh = Color(0xFF173D33),
    surfaceContainerHighest = Color(0xFF1E4A3E)
)

private val SakuraLight = lightColorScheme(
    primary = Color(0xFFE75480),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9E8),
    onPrimaryContainer = Color(0xFF5C1030),
    secondary = Color(0xFFAB7DB8),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF0DFF7),
    onSecondaryContainer = Color(0xFF3A1A4D),
    tertiary = Color(0xFFF27BA7),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE3EE),
    onTertiaryContainer = Color(0xFF5C1030),
    background = Color(0xFFFFF5F9),
    onBackground = Color(0xFF2E1620),
    surface = Color(0xFFFFFDFF),
    onSurface = Color(0xFF2E1620),
    surfaceVariant = Color(0xFFF7DEE9),
    onSurfaceVariant = Color(0xFF66424F),
    outline = Color(0xFFB08093),
    outlineVariant = Color(0xFFF0CFDC),
    inverseSurface = Color(0xFF3D2230),
    inverseOnSurface = Color(0xFFFFE3EE),
    inversePrimary = Color(0xFFFF9EBB),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFEFF5),
    surfaceContainer = Color(0xFFFEE6EF),
    surfaceContainerHigh = Color(0xFFFBDCE8),
    surfaceContainerHighest = Color(0xFFF7CFDF)
)

private val SakuraDark = darkColorScheme(
    primary = Color(0xFFF48FB1),
    onPrimary = Color(0xFF5C1030),
    primaryContainer = Color(0xFF7A2447),
    onPrimaryContainer = Color(0xFFFFD9E8),
    secondary = Color(0xFFCE93D8),
    onSecondary = Color(0xFF3A1A4D),
    secondaryContainer = Color(0xFF4A2B5C),
    onSecondaryContainer = Color(0xFFF0DFF7),
    tertiary = Color(0xFFF8A5C2),
    onTertiary = Color(0xFF5C1030),
    tertiaryContainer = Color(0xFF66203C),
    onTertiaryContainer = Color(0xFFFFE3EE),
    background = Color(0xFF22101A),
    onBackground = Color(0xFFF9E3EC),
    surface = Color(0xFF2C1622),
    onSurface = Color(0xFFF9E3EC),
    surfaceVariant = Color(0xFF4E2C3D),
    onSurfaceVariant = Color(0xFFD8A9BE),
    outline = Color(0xFF90677C),
    outlineVariant = Color(0xFF4E2C3D),
    inverseSurface = Color(0xFFF9E3EC),
    inverseOnSurface = Color(0xFF22101A),
    inversePrimary = Color(0xFFE75480),
    surfaceContainerLowest = Color(0xFF180A12),
    surfaceContainerLow = Color(0xFF26121E),
    surfaceContainer = Color(0xFF301826),
    surfaceContainerHigh = Color(0xFF3B2030),
    surfaceContainerHighest = Color(0xFF47273A)
)

private val GrapeLight = lightColorScheme(
    primary = Color(0xFF7E57C2),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCCBFA),
    onPrimaryContainer = Color(0xFF2A1060),
    secondary = Color(0xFF5C6BC0),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD3D9F5),
    onSecondaryContainer = Color(0xFF1A2350),
    tertiary = Color(0xFF9575CD),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE9DFFA),
    onTertiaryContainer = Color(0xFF2A1060),
    background = Color(0xFFF7F4FE),
    onBackground = Color(0xFF1E1830),
    surface = Color(0xFFFEFDFF),
    onSurface = Color(0xFF1E1830),
    surfaceVariant = Color(0xFFE4DEF5),
    onSurfaceVariant = Color(0xFF50456B),
    outline = Color(0xFF8D81AC),
    outlineVariant = Color(0xFFD5CCEC),
    inverseSurface = Color(0xFF2C2450),
    inverseOnSurface = Color(0xFFE9DFFA),
    inversePrimary = Color(0xFFC5B0F5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1EBFC),
    surfaceContainer = Color(0xFFEAE2F9),
    surfaceContainerHigh = Color(0xFFE0D5F4),
    surfaceContainerHighest = Color(0xFFD5C6EF)
)

private val GrapeDark = darkColorScheme(
    primary = Color(0xFFB39DDB),
    onPrimary = Color(0xFF2A1060),
    primaryContainer = Color(0xFF4527A0),
    onPrimaryContainer = Color(0xFFDCCBFA),
    secondary = Color(0xFF9FA8DA),
    onSecondary = Color(0xFF1A2350),
    secondaryContainer = Color(0xFF303F6E),
    onSecondaryContainer = Color(0xFFD3D9F5),
    tertiary = Color(0xFFCEB8F5),
    onTertiary = Color(0xFF2A1060),
    tertiaryContainer = Color(0xFF38227A),
    onTertiaryContainer = Color(0xFFE9DFFA),
    background = Color(0xFF171226),
    onBackground = Color(0xFFE9E2FA),
    surface = Color(0xFF1F1836),
    onSurface = Color(0xFFE9E2FA),
    surfaceVariant = Color(0xFF3B3260),
    onSurfaceVariant = Color(0xFFBDB0DE),
    outline = Color(0xFF776FA0),
    outlineVariant = Color(0xFF3B3260),
    inverseSurface = Color(0xFFE9E2FA),
    inverseOnSurface = Color(0xFF171226),
    inversePrimary = Color(0xFF7E57C2),
    surfaceContainerLowest = Color(0xFF0F0B1E),
    surfaceContainerLow = Color(0xFF1A142E),
    surfaceContainer = Color(0xFF221A3C),
    surfaceContainerHigh = Color(0xFF2B2149),
    surfaceContainerHighest = Color(0xFF342857)
)

private val NightScheme = darkColorScheme(
    primary = Color(0xFF82B1FF),
    onPrimary = Color(0xFF0A1E42),
    primaryContainer = Color(0xFF1C2B4A),
    onPrimaryContainer = Color(0xFFC9DBFF),
    secondary = Color(0xFF64B5F6),
    onSecondary = Color(0xFF0A2440),
    secondaryContainer = Color(0xFF16324F),
    onSecondaryContainer = Color(0xFFC4E0FD),
    tertiary = Color(0xFF4DD0E1),
    onTertiary = Color(0xFF00363D),
    tertiaryContainer = Color(0xFF0E3A44),
    onTertiaryContainer = Color(0xFFB2EBF2),
    background = Color(0xFF070D1A),
    onBackground = Color(0xFFD9E4F8),
    surface = Color(0xFF0C1626),
    onSurface = Color(0xFFD9E4F8),
    surfaceVariant = Color(0xFF22314F),
    onSurfaceVariant = Color(0xFFA9BCD9),
    outline = Color(0xFF54678A),
    outlineVariant = Color(0xFF22314F),
    inverseSurface = Color(0xFFD9E4F8),
    inverseOnSurface = Color(0xFF070D1A),
    inversePrimary = Color(0xFF2F6BD8),
    surfaceContainerLowest = Color(0xFF04080F),
    surfaceContainerLow = Color(0xFF0A1322),
    surfaceContainer = Color(0xFF0E1A2E),
    surfaceContainerHigh = Color(0xFF14233C),
    surfaceContainerHighest = Color(0xFF1A2C4A)
)
