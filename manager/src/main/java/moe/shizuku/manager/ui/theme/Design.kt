package moe.shizuku.manager.ui.theme

import androidx.annotation.StringRes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.shizuku.manager.R
import moe.shizuku.manager.ShizukuSettings

/**
 * The four looks the app can wear. They share every screen and every piece of logic; what a
 * design changes is the paint and the furniture: colours, corner radii, type, the switch, how a
 * list is grouped, the top bar and the tab bar. Bento also lays Home out as a board of tiles.
 *
 * One UI is the default, and for now the only design people get: the picker in Settings is hidden
 * ([PICKER_VISIBLE]) while the other designs are finished one at a time. The other designs' code
 * stays; flip the flag to bring the picker back. The stored value is the enum's [key], so renaming an entry here does not
 * lose anybody's choice.
 */
enum class Design(
    val key: String,
    @StringRes val labelRes: Int,
    @StringRes val summaryRes: Int
) {
    BENTO("bento", R.string.design_bento, R.string.design_bento_summary),
    APPLE("apple", R.string.design_apple, R.string.design_apple_summary),
    ONEUI("oneui", R.string.design_oneui, R.string.design_oneui_summary),
    EXPRESSIVE("expressive", R.string.design_expressive, R.string.design_expressive_summary);

    companion object {
        val Default = ONEUI

        /** Shows the design picker in Settings. Off until the other designs are finished. */
        const val PICKER_VISIBLE = false

        fun fromKey(key: String?): Design = entries.firstOrNull { it.key == key } ?: Default

        // While the picker is hidden a stored choice is ignored (kept, not erased), so nobody is
        // stuck on a design they can no longer change. Flip PICKER_VISIBLE to capture other designs.
        fun current(): Design = if (!PICKER_VISIBLE) Default else fromKey(
            ShizukuSettings.getPreferences().getString(ShizukuSettings.Keys.KEY_DESIGN, null)
        )

        fun save(design: Design) {
            ShizukuSettings.getPreferences().edit()
                .putString(ShizukuSettings.Keys.KEY_DESIGN, design.key)
                .apply()
            ThemeState.refresh()
        }
    }
}

/** The design in use. Components read it to pick their own treatment. */
val LocalDesign = staticCompositionLocalOf { Design.Default }

/**
 * Colours a Material colour scheme has no role for, which the prototypes use: the status
 * green, the feature colours Bento gives Hiding, Firewall and Autostart, and a switch track.
 */
@Immutable
data class DesignColors(
    val good: Color,
    val bad: Color,
    val hide: Color,
    val hideSoft: Color,
    val firewall: Color,
    val firewallSoft: Color,
    val autostart: Color,
    val autostartSoft: Color,
    /** The track of a switch that is off. */
    val track: Color,
    /** A quiet filled pill: a selected tab, a pressed row. */
    val pill: Color,
    /** Background of the small monospace technical labels. */
    val techBackground: Color,
)

val LocalDesignColors = staticCompositionLocalOf {
    DesignColors(
        good = Color(0xFF14A06B), bad = Color(0xFFE0433A),
        hide = Color(0xFF5B5BD6), hideSoft = Color(0xFFECECFC),
        firewall = Color(0xFFF06A1D), firewallSoft = Color(0xFFFFEFE5),
        autostart = Color(0xFF0F9D8F), autostartSoft = Color(0xFFE2F6F3),
        track = Color(0xFFB6BCC6), pill = Color(0xFFE4E4E4), techBackground = Color(0xFFF0F2F5)
    )
}

/** The handful of values each prototype's stylesheet is built from. */
private data class Palette(
    val bg: Color,
    val card: Color,
    val label: Color,
    val label2: Color,
    val label3: Color,
    val sep: Color,
    val accent: Color,
    val accentText: Color,
    val soft: Color,
    val fill: Color,
    val good: Color,
    val bad: Color,
    val badSoft: Color,
    val onBadSoft: Color,
    val pill: Color,
    val track: Color,
    val techBg: Color,
)

// Bento Board: bento.css
private val BentoLight = Palette(
    bg = Color(0xFFEEF0F3), card = Color.White, label = Color(0xFF14161A),
    label2 = Color(0xFF5D6470), label3 = Color(0xFFB6BCC6), sep = Color(0xFFE6E8EC),
    accent = Color(0xFF2F6BFF), accentText = Color(0xFF1F4FD1), soft = Color(0xFFEAF0FF),
    fill = Color(0xFFF0F2F5), good = Color(0xFF14A06B), bad = Color(0xFFE0433A),
    badSoft = Color(0xFFFDE8E6), onBadSoft = Color(0xFF8C1D18), pill = Color(0xFFEAF0FF),
    track = Color(0xFFB6BCC6), techBg = Color(0xFFF0F2F5)
)
private val BentoDark = Palette(
    bg = Color(0xFF0C0D10), card = Color(0xFF17191E), label = Color(0xFFF2F3F5),
    label2 = Color(0xFF9AA1AD), label3 = Color(0xFF4A505B), sep = Color(0xFF262930),
    accent = Color(0xFF6E97FF), accentText = Color(0xFFA9C1FF), soft = Color(0xFF1A2440),
    fill = Color(0xFF22252C), good = Color(0xFF3DD598), bad = Color(0xFFFF6B61),
    badSoft = Color(0xFF3B1412), onBadSoft = Color(0xFFFFB4AB), pill = Color(0xFF1A2440),
    track = Color(0xFF4A505B), techBg = Color(0xFF22252C)
)

// Apple: apple.css (iOS system colours)
private val AppleLight = Palette(
    bg = Color(0xFFF2F2F7), card = Color.White, label = Color.Black,
    label2 = Color(0xFF6C6C70), label3 = Color(0xFFC4C4C7), sep = Color(0xFFC6C6C8),
    accent = Color(0xFF007AFF), accentText = Color(0xFF007AFF), soft = Color(0xFFE0EEFF),
    fill = Color(0xFFE9E9EB), good = Color(0xFF34C759), bad = Color(0xFFFF3B30),
    badSoft = Color(0xFFFFE5E3), onBadSoft = Color(0xFF9B1C14), pill = Color(0xFFE9E9EB),
    track = Color(0xFFE9E9EB), techBg = Color(0xFFE9E9EB)
)
private val AppleDark = Palette(
    bg = Color.Black, card = Color(0xFF1C1C1E), label = Color.White,
    label2 = Color(0xFF98989F), label3 = Color(0xFF5A5A5E), sep = Color(0xFF38383A),
    accent = Color(0xFF0A84FF), accentText = Color(0xFF0A84FF), soft = Color(0xFF0B2A4D),
    fill = Color(0xFF2C2C2E), good = Color(0xFF30D158), bad = Color(0xFFFF453A),
    badSoft = Color(0xFF3A1513), onBadSoft = Color(0xFFFFB4AB), pill = Color(0xFF2C2C2E),
    track = Color(0xFF39393D), techBg = Color(0xFF2C2C2E)
)

// One UI: oneui.css
private val OneUiLight = Palette(
    bg = Color(0xFFF4F4F4), card = Color.White, label = Color(0xFF111111),
    label2 = Color(0xFF6B6B6B), label3 = Color(0xFFB5B5B5), sep = Color(0xFFE6E6E6),
    accent = Color(0xFF3E91FF), accentText = Color(0xFF0062D1), soft = Color(0xFFE8F1FF),
    fill = Color(0xFFEDEFF2), good = Color(0xFF2DB25C), bad = Color(0xFFE5393D),
    badSoft = Color(0xFFFDE7E7), onBadSoft = Color(0xFF8E1518), pill = Color(0xFFE4E4E4),
    track = Color(0xFFC9C9C9), techBg = Color(0xFFEDEFF2)
)
private val OneUiDark = Palette(
    bg = Color.Black, card = Color(0xFF171717), label = Color(0xFFFAFAFA),
    label2 = Color(0xFFA3A3A3), label3 = Color(0xFF5C5C5C), sep = Color(0xFF2A2A2A),
    accent = Color(0xFF3E91FF), accentText = Color(0xFF6FAEFF), soft = Color(0xFF0F2441),
    fill = Color(0xFF262A30), good = Color(0xFF3FCB70), bad = Color(0xFFFF5A5E),
    badSoft = Color(0xFF3A1416), onBadSoft = Color(0xFFFFB4B5), pill = Color(0xFF2F2F2F),
    track = Color(0xFF4A4A4A), techBg = Color(0xFF262A30)
)

private fun palette(design: Design, dark: Boolean): Palette? = when (design) {
    Design.BENTO -> if (dark) BentoDark else BentoLight
    Design.APPLE -> if (dark) AppleDark else AppleLight
    Design.ONEUI -> if (dark) OneUiDark else OneUiLight
    Design.EXPRESSIVE -> null
}

/**
 * The design's own colour scheme, or null for Material Expressive, which keeps the app's
 * Material You / accent-seeded scheme.
 */
fun designColorScheme(design: Design, dark: Boolean): ColorScheme? {
    val p = palette(design, dark) ?: return null
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = p.accent,
        onPrimary = Color.White,
        primaryContainer = p.soft,
        onPrimaryContainer = p.accentText,
        inversePrimary = p.accent,
        secondary = p.label2,
        onSecondary = p.card,
        secondaryContainer = p.pill,
        onSecondaryContainer = p.label,
        tertiary = p.accent,
        onTertiary = Color.White,
        tertiaryContainer = p.soft,
        onTertiaryContainer = p.label,
        background = p.bg,
        onBackground = p.label,
        surface = p.bg,
        onSurface = p.label,
        surfaceVariant = p.fill,
        onSurfaceVariant = p.label2,
        surfaceTint = Color.Transparent,
        inverseSurface = p.label,
        inverseOnSurface = p.bg,
        error = p.bad,
        onError = Color.White,
        errorContainer = p.badSoft,
        onErrorContainer = p.onBadSoft,
        outline = p.label3,
        outlineVariant = p.sep,
        scrim = Color.Black,
        surfaceBright = p.card,
        surfaceDim = p.bg,
        surfaceContainerLowest = p.card,
        surfaceContainerLow = p.card,
        surfaceContainer = p.card,
        surfaceContainerHigh = p.card,
        surfaceContainerHighest = p.fill,
    )
}

/** The extra colours for a design; Material Expressive takes its from the scheme. */
fun designColors(design: Design, dark: Boolean, scheme: ColorScheme): DesignColors {
    val p = palette(design, dark)
    return DesignColors(
        good = p?.good ?: if (dark) Color(0xFF9DD67D) else Color(0xFF386A20),
        bad = p?.bad ?: scheme.error,
        hide = if (dark) Color(0xFF8B8BF5) else Color(0xFF5B5BD6),
        hideSoft = if (dark) Color(0xFF22224A) else Color(0xFFECECFC),
        firewall = if (dark) Color(0xFFFF8A47) else Color(0xFFF06A1D),
        firewallSoft = if (dark) Color(0xFF3A2213) else Color(0xFFFFEFE5),
        autostart = if (dark) Color(0xFF3CCDBD) else Color(0xFF0F9D8F),
        autostartSoft = if (dark) Color(0xFF0F302C) else Color(0xFFE2F6F3),
        track = p?.track ?: scheme.surfaceContainerHighest,
        pill = p?.pill ?: scheme.secondaryContainer,
        techBackground = p?.techBg ?: scheme.surfaceContainerHighest,
    )
}

/** Corner radii from each prototype: Apple's 10pt groups, One UI's 26dp cards, Bento's 24dp tiles. */
fun designShapes(design: Design): Shapes = when (design) {
    Design.BENTO -> Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )
    Design.APPLE -> Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(10.dp),
        extraLarge = RoundedCornerShape(14.dp),
    )
    Design.ONEUI -> Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(26.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )
    Design.EXPRESSIVE -> Shapes(
        large = RoundedCornerShape(24.dp),
    )
}

/**
 * Type per design. Only weight and a few sizes move: the prototypes name SF, Samsung One and
 * Plus Jakarta Sans, none of which the app ships, so all four stay on the system font.
 */
fun designTypography(design: Design): Typography {
    val base = Typography()
    return when (design) {
        Design.BENTO -> base.copy(
            headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
            headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            titleLarge = base.titleLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp),
            titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
            titleSmall = base.titleSmall.copy(fontWeight = FontWeight.Bold),
            bodyLarge = base.bodyLarge.copy(fontSize = 15.sp, lineHeight = 21.sp),
            bodyMedium = base.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp),
        )
        Design.APPLE -> base.copy(
            titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
            titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
            bodyLarge = base.bodyLarge.copy(fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = (-0.2).sp),
            bodyMedium = base.bodyMedium.copy(fontSize = 15.sp, lineHeight = 20.sp),
        )
        Design.ONEUI -> base.copy(
            titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
            titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            bodyLarge = base.bodyLarge.copy(fontSize = 17.sp, lineHeight = 22.sp),
            bodyMedium = base.bodyMedium.copy(fontSize = 14.sp, lineHeight = 19.sp),
        )
        Design.EXPRESSIVE -> base
    }
}
