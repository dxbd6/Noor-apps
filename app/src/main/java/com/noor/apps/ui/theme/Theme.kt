package com.noor.apps.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Design tokens from the demo (INVENTORY.md §0). */
object NoorColors {
    val WarmWhite = Color(0xFFFAF8F5)
    val DeepEmerald = Color(0xFF114B3A)
    val SoftGold = Color(0xFFC8A252)
    val Border = Color(0xFFE9E1D1)
    val EmeraldDark = Color(0xFF0B3327)
    val EmeraldMid = Color(0xFF1A5C46)
    val SurfaceWarm = Color(0xFFF6F1E7)
    val SurfaceWarm2 = Color(0xFFF1EBDD)
    val GoldSoft = Color(0xFFE8D9B0)
    val QazaAmber = Color(0xFFD97706)
    val NotPrayedRed = Color(0xFFDC2626)
    val JamaatGreen = Color(0xFF15803D)
    val PrayedGreen = Color(0xFF15803D)
}

private val LightScheme: ColorScheme = lightColorScheme(
    primary = NoorColors.DeepEmerald,
    onPrimary = Color.White,
    primaryContainer = NoorColors.SurfaceWarm,
    onPrimaryContainer = NoorColors.DeepEmerald,
    secondary = NoorColors.SoftGold,
    onSecondary = NoorColors.DeepEmerald,
    background = NoorColors.WarmWhite,
    onBackground = Color(0xFF1F2937),
    surface = NoorColors.WarmWhite,
    onSurface = Color(0xFF1F2937),
    surfaceVariant = NoorColors.SurfaceWarm,
    onSurfaceVariant = Color(0xFF4B5563),
    outline = NoorColors.Border,
    error = NoorColors.NotPrayedRed
)

private val DarkScheme: ColorScheme = darkColorScheme(
    primary = NoorColors.SoftGold,
    onPrimary = NoorColors.DeepEmerald,
    primaryContainer = NoorColors.EmeraldDark,
    onPrimaryContainer = NoorColors.GoldSoft,
    secondary = NoorColors.SoftGold,
    onSecondary = NoorColors.DeepEmerald,
    background = Color(0xFF0E1F18),
    onBackground = Color(0xFFF1EBDD),
    surface = Color(0xFF12261E),
    onSurface = Color(0xFFF1EBDD),
    surfaceVariant = Color(0xFF1A352A),
    onSurfaceVariant = Color(0xFFC9BFA9),
    outline = Color(0xFF2E4A3C),
    error = Color(0xFFF87171)
)

/** Demo shapes: 24px cards, 12px buttons/inputs (the Classic style). */
val NoorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp)
)

/**
 * 6 design styles (1.0.5: 4 original + 2 Nur) — visibly different
 * looks, not just colour swaps. 1.0.2: each style now has its own HEADER
 * treatment (solid emerald / flat white / bold teal / dark gold), CARD
 * treatment (bordered / flat / elevated borderless / gold-edged) and
 * spacing, so the four styles read as different designs at a glance —
 * the user rightly called 1.0.1's styles "same-same" (they only changed
 * corner radius, padding and title size). Each style pairs with a default
 * palette (applied when the style is picked); the user can still pick any
 * of the 8 colour themes afterwards.
 * 1.0.5 — "নূর স্টাইল" (Nur style, light + dark): the look of the
 * Nur E Islam app as the user asked — light: pure white background
 * with emerald-green header and accents; dark: near-black background
 * with bright green accents. Fresh-built look only: no code, assets
 * or text copied from that app — only the colour/layout idea.
 */
data class DesignStyle(
    val key: String,
    val nameBn: String,
    val nameEn: String,
    val descBn: String,
    val descEn: String,
    val paletteKey: String,
    val cardCornerDp: Int,
    val buttonCornerDp: Int,
    val cardPaddingDp: Int,
    val sectionTitleSp: Int,
    val headerBg: Color,
    val headerContent: Color,
    val cardElevationDp: Int,
    val cardBorderWidthDp: Float // 0f = borderless (elevated) cards
)

val DESIGN_STYLES: List<DesignStyle> = listOf(
    DesignStyle(
        "classic", "ক্লাসিক সবুজ", "Classic Emerald",
        "ডেমোর আসল রূপ — গাঢ় সবুজ হেডার, সোনালি কার্ড, গোলাকার",
        "The demo's original look — deep emerald header, gold-edged cards",
        "emerald", 24, 12, 16, 16,
        NoorColors.DeepEmerald, Color.White, 1, 1f
    ),
    DesignStyle(
        "minimal", "সাদা মিনিমাল", "Minimal White",
        "সাদা হেডার, চ্যাপ্টা কার্ড, হালকা রেখা, বেশি ফাঁকা জায়গা",
        "Flat white header, borderless-flat cards, airy spacing",
        "minimal", 8, 8, 20, 15,
        Color.White, Color(0xFF111827), 0, 1f
    ),
    DesignStyle(
        "modern", "বোল্ড আধুনিক", "Bold Modern",
        "উজ্জ্বল টিল হেডার, ভাসমান বড় গোলাকার কার্ড, মোটা শিরোনাম",
        "Bold teal header, floating large rounded cards, big titles",
        "ocean", 28, 16, 16, 18,
        Color(0xFF0E7490), Color.White, 4, 0f
    ),
    DesignStyle(
        "dark", "গাঢ় মার্জিত", "Dark Elegant",
        "গাঢ় হেডার সোনালি লেখা, সোনালি আভার কার্ড, শান্ত রূপ",
        "Dark header with gold text, gold-tinted cards, calm look",
        "midnight", 20, 12, 16, 16,
        Color(0xFF0F172A), NoorColors.SoftGold, 1, 1f
    ),
    DesignStyle(
        "nur", "নূর স্টাইল", "Nur Style",
        "সাদা পটভূমি, পান্না-সবুজ হেডার ও কার্ড, পরিষ্কার রূপ",
        "White background, emerald-green header and accents, clean look",
        "nur", 16, 12, 16, 16,
        Color(0xFF0E7A5F), Color.White, 1, 1f
    ),
    DesignStyle(
        "nur_dark", "নূর স্টাইল · গাঢ়", "Nur Style · Dark",
        "নূর স্টাইলের গাঢ় রূপ — প্রায় কালো পটভূমি, উজ্জ্বল সবুজ অ্যাকসেন্ট",
        "Dark variant of the Nur style — near-black background, bright green accents",
        "nur_dark", 16, 12, 16, 16,
        Color(0xFF0C0F0D), Color(0xFF34D399), 1, 1f
    )
)

fun designStyleFor(key: String): DesignStyle =
    DESIGN_STYLES.firstOrNull { it.key == key } ?: DESIGN_STYLES[0]

/** CompositionLocal so shared components (NoorCard, SectionTitle) follow
 * the active design style without threading it through every call. */
val LocalDesignStyle = staticCompositionLocalOf { DESIGN_STYLES[0] }

/**
 * Font-size setting (1.0.4, user-approved 2026-12-06). The Appearance
 * picker (ছোট/সাধারণ/বড়) stored small/normal/large in FONT_SIZE since
 * 1.0.0, but the value was NEVER applied — tapping "বড়" changed nothing
 * on screen. These are MULTIPLIERS on the device's own font scale (the
 * system accessibility setting is preserved, not replaced): small 0.85x,
 * normal 1.0x, large 1.15x. MainActivity provides a LocalDensity with
 * fontScale = systemScale * this factor at the app root, so every .sp
 * size in the app — Quran Arabic verses, Tasbih/Dhikr counter numbers,
 * all screens — scales at once, immediately, with no restart. Unknown
 * or corrupted stored values fall back to 1.0x. dp layout sizes are NOT
 * scaled (Android fontScale only affects sp), so 1.15x text may wrap
 * onto a second line but cannot break fixed-size layouts. Deliberately
 * NOT applied to exported images/PDFs (MoneyScreen poster + PdfHelper
 * draw with fixed pixel sizes on fixed-size pages — scaling them would
 * break the poster/PDF geometry).
 */
fun fontScaleFor(sizeKey: String): Float = when (sizeKey) {
    "small" -> 0.85f
    "large" -> 1.15f
    else -> 1.0f
}

/**
 * 8 design themes (INVENTORY.md §20): Emerald & Gold (default), Minimal
 * White, Midnight Dark, Ocean Teal, Desert Sand, Rosewood, Nur, Nur Dark
 * (+ system = follow the device). The theme drives the Material color scheme
 * (background / surface / primary); the gold + emerald accents in
 * NoorColors stay constant so the app keeps its identity in every theme.
 */
data class ThemePalette(
    val key: String,
    val nameBn: String,
    val nameEn: String,
    val primary: Color,
    val accent: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val onBackground: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val dark: Boolean
)

val THEMES: List<ThemePalette> = listOf(
    ThemePalette(
        "emerald", "পান্না ও সোনা", "Emerald & Gold",
        NoorColors.DeepEmerald, NoorColors.SoftGold,
        NoorColors.WarmWhite, NoorColors.WarmWhite, NoorColors.SurfaceWarm,
        Color(0xFF1F2937), Color(0xFF1F2937), Color(0xFF4B5563), false
    ),
    ThemePalette(
        "minimal", "সাদা", "Minimal White",
        Color(0xFF111827), NoorColors.SoftGold,
        Color.White, Color.White, Color(0xFFF3F4F6),
        Color(0xFF111827), Color(0xFF111827), Color(0xFF6B7280), false
    ),
    ThemePalette(
        "midnight", "গভীর রাত", "Midnight Dark",
        NoorColors.SoftGold, NoorColors.SoftGold,
        Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF273449),
        Color(0xFFF1F5F9), Color(0xFFF1F5F9), Color(0xFF94A3B8), true
    ),
    ThemePalette(
        "ocean", "সমুদ্র", "Ocean Teal",
        Color(0xFF0E7490), Color(0xFF2DD4BF),
        Color(0xFFF0FDFA), Color(0xFFFFFFFF), Color(0xFFCCFBF1),
        Color(0xFF134E4A), Color(0xFF134E4A), Color(0xFF475569), false
    ),
    ThemePalette(
        "desert", "মরুভূমি", "Desert Sand",
        Color(0xFF92400E), Color(0xFFD97706),
        Color(0xFFFFFBEB), Color(0xFFFFFDF5), Color(0xFFFEF3C7),
        Color(0xFF451A03), Color(0xFF451A03), Color(0xFF78716C), false
    ),
    ThemePalette(
        "rosewood", "গোলাপ কাঠ", "Rosewood",
        Color(0xFF7F1D1D), NoorColors.SoftGold,
        Color(0xFFFFF7F5), Color(0xFFFFFFFF), Color(0xFFFDECEA),
        Color(0xFF3F0D0D), Color(0xFF3F0D0D), Color(0xFF78716C), false
    ),
    ThemePalette(
        "nur", "নূর", "Nur",
        Color(0xFF0E7A5F), Color(0xFF10B981),
        Color.White, Color.White, Color(0xFFEFF7F3),
        Color(0xFF111827), Color(0xFF111827), Color(0xFF6B7280), false
    ),
    ThemePalette(
        "nur_dark", "নূর গাঢ়", "Nur Dark",
        Color(0xFF34D399), Color(0xFF34D399),
        Color(0xFF0C0F0D), Color(0xFF141A17), Color(0xFF1F2723),
        Color(0xFFE9EFEA), Color(0xFFE9EFEA), Color(0xFF9AA7A0), true
    )
)

private fun schemeFor(p: ThemePalette): ColorScheme {
    return if (p.dark) darkColorScheme(
        primary = p.primary, onPrimary = NoorColors.DeepEmerald,
        primaryContainer = p.surfaceVariant, onPrimaryContainer = p.accent,
        secondary = p.accent, onSecondary = NoorColors.DeepEmerald,
        background = p.background, onBackground = p.onBackground,
        surface = p.surface, onSurface = p.onSurface,
        surfaceVariant = p.surfaceVariant, onSurfaceVariant = p.onSurfaceVariant,
        outline = p.surfaceVariant, error = Color(0xFFF87171)
    ) else lightColorScheme(
        primary = p.primary, onPrimary = Color.White,
        primaryContainer = p.surfaceVariant, onPrimaryContainer = p.primary,
        secondary = p.accent, onSecondary = p.primary,
        background = p.background, onBackground = p.onBackground,
        surface = p.surface, onSurface = p.onSurface,
        surfaceVariant = p.surfaceVariant, onSurfaceVariant = p.onSurfaceVariant,
        outline = NoorColors.Border, error = NoorColors.NotPrayedRed
    )
}

@Composable
fun NoorTheme(
    themeName: String = "emerald",
    darkTheme: Boolean = false,
    designStyle: DesignStyle = DESIGN_STYLES[0],
    content: @Composable () -> Unit
) {
    val palette = THEMES.firstOrNull { it.key == themeName } ?: THEMES[0]
    val scheme = if (themeName == "system") {
        if (darkTheme) DarkScheme else LightScheme
    } else schemeFor(palette)
    val shapes = Shapes(
        small = RoundedCornerShape(designStyle.buttonCornerDp.dp),
        medium = RoundedCornerShape(designStyle.cardCornerDp.dp),
        large = RoundedCornerShape((designStyle.cardCornerDp + 4).dp)
    )
    CompositionLocalProvider(LocalDesignStyle provides designStyle) {
        MaterialTheme(
            colorScheme = scheme,
            shapes = shapes,
            content = content
        )
    }
}

