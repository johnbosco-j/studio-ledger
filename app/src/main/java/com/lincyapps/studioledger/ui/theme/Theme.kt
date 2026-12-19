package com.lincyapps.studioledger.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Studio Ledger design tokens. Source of truth: /DESIGN.md
 * Layers: Palette (primitives) → StudioColors (semantic, light/dark) → component use in screens.
 * Screens must read colours from MaterialTheme.colorScheme or Studio.colors, sizes from Studio.space /
 * Studio.radius, and text from MaterialTheme.typography or Studio.type. No raw hex or sp in screens.
 */

// ---------------------------------------------------------------- primitives
object Palette {
    val Sindoor = Color(0xFFA3153A)
    val SindoorDeep = Color(0xFF7E0F2C)
    val SindoorTint = Color(0xFFF8E3E8)
    val SindoorNight = Color(0xFFFF8FA6)
    val SindoorNightOn = Color(0xFF3D0715)
    val SindoorNightTint = Color(0xFF4A1A26)

    val Kajal = Color(0xFF211D1E)
    val InkMuted = Color(0xFF66605C)
    val Rule = Color(0xFFE4E0DB)
    val Paper = Color(0xFFF4F2EE)
    val Card = Color(0xFFFFFFFF)
    val Sunken = Color(0xFFECE9E4)

    val Haldi = Color(0xFFF2B530)
    val HaldiInk = Color(0xFF8A5A00)
    val HaldiTint = Color(0xFFFCEFCF)

    val Mehendi = Color(0xFF2F6B3A)
    val MehendiTint = Color(0xFFE1EEDF)
    val MehendiNight = Color(0xFF7FC48A)

    val Indigo = Color(0xFF34558B)      // enquiry / info only
    val IndigoNight = Color(0xFF9DB7E3)
    val Slate = Color(0xFF7D7672)       // cancelled / void
    val Error = Color(0xFFB3261E)
    val ErrorNight = Color(0xFFFFB4AB)

    // night neutrals
    val NightBg = Color(0xFF141112)
    val NightSurface = Color(0xFF1B1718)
    val NightRaised = Color(0xFF241F20)
    val NightRule = Color(0xFF3A3334)
    val NightText = Color(0xFFF1ECEA)
    val NightMuted = Color(0xFFB3AAA6)
}

// ---------------------------------------------------------------- semantic
@Immutable
data class StudioColors(
    val owed: Color,          // money still to collect (sindoor)
    val owedTint: Color,
    val paid: Color,          // mehendi
    val paidTint: Color,
    val partial: Color,       // haldi ink (text)
    val partialTint: Color,
    val today: Color,         // haldi
    val info: Color,
    val muted: Color,         // draft / cancelled / void
    val rule: Color,
    val card: Color,
    val sunken: Color,
    val figure: Color,        // hero figures
)

private val LightStudio = StudioColors(
    owed = Palette.Sindoor, owedTint = Palette.SindoorTint,
    paid = Palette.Mehendi, paidTint = Palette.MehendiTint,
    partial = Palette.HaldiInk, partialTint = Palette.HaldiTint,
    today = Palette.Haldi, info = Palette.Indigo, muted = Palette.Slate,
    rule = Palette.Rule, card = Palette.Card, sunken = Palette.Sunken, figure = Palette.Kajal,
)

private val DarkStudio = StudioColors(
    owed = Palette.SindoorNight, owedTint = Palette.SindoorNightTint,
    paid = Palette.MehendiNight, paidTint = Color(0xFF1F3323),
    partial = Palette.Haldi, partialTint = Color(0xFF3A2E12),
    today = Palette.Haldi, info = Palette.IndigoNight, muted = Palette.NightMuted,
    rule = Palette.NightRule, card = Palette.NightSurface, sunken = Palette.NightRaised, figure = Palette.NightText,
)

private val LightScheme = lightColorScheme(
    primary = Palette.Sindoor, onPrimary = Color.White,
    primaryContainer = Palette.SindoorTint, onPrimaryContainer = Palette.SindoorDeep,
    secondary = Palette.Kajal, onSecondary = Color.White,
    secondaryContainer = Palette.HaldiTint, onSecondaryContainer = Color(0xFF4A3200),
    tertiary = Palette.Mehendi, onTertiary = Color.White,
    tertiaryContainer = Palette.MehendiTint, onTertiaryContainer = Color(0xFF173A1F),
    background = Palette.Paper, onBackground = Palette.Kajal,
    surface = Palette.Paper, onSurface = Palette.Kajal,
    surfaceVariant = Palette.Sunken, onSurfaceVariant = Palette.InkMuted,
    surfaceContainerLowest = Palette.Card,
    surfaceContainerLow = Color(0xFFFAF9F7),
    surfaceContainer = Color(0xFFF0EEEA),
    surfaceContainerHigh = Palette.Sunken,
    surfaceContainerHighest = Color(0xFFE6E2DD),
    outline = Color(0xFFB9B2AD), outlineVariant = Palette.Rule,
    error = Palette.Error, onError = Color.White,
    inverseSurface = Palette.Kajal, inverseOnSurface = Palette.Paper, inversePrimary = Palette.SindoorNight,
)

private val DarkScheme = darkColorScheme(
    primary = Palette.SindoorNight, onPrimary = Palette.SindoorNightOn,
    primaryContainer = Palette.SindoorNightTint, onPrimaryContainer = Color(0xFFFFD9E0),
    secondary = Palette.NightText, onSecondary = Palette.NightBg,
    secondaryContainer = Color(0xFF3A2E12), onSecondaryContainer = Color(0xFFFCE3A6),
    tertiary = Palette.MehendiNight, onTertiary = Color(0xFF0B2611),
    tertiaryContainer = Color(0xFF1F3323), onTertiaryContainer = Color(0xFFCDEBD0),
    background = Palette.NightBg, onBackground = Palette.NightText,
    surface = Palette.NightBg, onSurface = Palette.NightText,
    surfaceVariant = Palette.NightRaised, onSurfaceVariant = Palette.NightMuted,
    surfaceContainerLowest = Palette.NightSurface,
    surfaceContainerLow = Color(0xFF1E1A1B),
    surfaceContainer = Color(0xFF221D1E),
    surfaceContainerHigh = Palette.NightRaised,
    surfaceContainerHighest = Color(0xFF2E2829),
    outline = Color(0xFF8C8380), outlineVariant = Palette.NightRule,
    error = Palette.ErrorNight, onError = Color(0xFF690005),
    inverseSurface = Palette.NightText, inverseOnSurface = Palette.NightBg, inversePrimary = Palette.Sindoor,
)

// ---------------------------------------------------------------- space, radius, elevation
@Immutable
object Space {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val xxxl: Dp = 40.dp
    val gutter: Dp = 16.dp
    val gutterWide: Dp = 20.dp
    val section: Dp = 24.dp
    val touch: Dp = 48.dp            // minimum touch target
    val listBottom: Dp = 104.dp      // keeps last row clear of the FAB
    val maxContent: Dp = 720.dp      // cap on wide screens
}

/** Component sizes (from M3 list/chip/FAB tokens, see DESIGN.md research basis). */
@Immutable
object Sizes {
    val hairline: Dp = 1.dp
    val rowMin: Dp = 72.dp           // two-line list row
    val rowCompact: Dp = 56.dp       // one-line list row
    val chip: Dp = 32.dp
    val fab: Dp = 56.dp
    val avatar: Dp = 40.dp
    val iconSmall: Dp = 18.dp
    val icon: Dp = 24.dp
    val timeColumn: Dp = 56.dp
    val statusBar: Dp = 3.dp
    val statusBarHeight: Dp = 36.dp
    val chart: Dp = 160.dp
}

@Immutable
object Radius {
    val field: Dp = 8.dp
    val card: Dp = 14.dp
    val sheet: Dp = 24.dp
    val pill: Dp = 999.dp
}

@Immutable
object Elevation {
    val flat: Dp = 0.dp
    val floating: Dp = 6.dp
}

// ---------------------------------------------------------------- type
/** Display serif for figures and tab titles. Swap for bundled Fraunces when added (see DESIGN.md). */
val DisplayFamily: FontFamily = FontFamily.Serif
val BodyFamily: FontFamily = FontFamily.Default

private const val TNUM = "tnum"

@Immutable
object StudioType {
    val figureXL = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.SemiBold, fontSize = 40.sp, lineHeight = 44.sp, fontFeatureSettings = TNUM, letterSpacing = (-0.5).sp)
    val figureL = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp, fontFeatureSettings = TNUM, letterSpacing = (-0.3).sp)
    val figureM = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, fontFeatureSettings = TNUM)
    val moneyS = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 22.sp, fontFeatureSettings = TNUM)
    val moneyXS = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, fontFeatureSettings = TNUM)
    val pill = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp)
}

val AppTypography = Typography(
    displaySmall = StudioType.figureXL,
    headlineLarge = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(Radius.field),
    small = RoundedCornerShape(Radius.field),
    medium = RoundedCornerShape(Radius.card),
    large = RoundedCornerShape(Radius.sheet),
    extraLarge = RoundedCornerShape(Radius.sheet),
)

// ---------------------------------------------------------------- access
private val LocalStudioColors = staticCompositionLocalOf { LightStudio }

/** Token entry point for screens: Studio.colors / Studio.space / Studio.radius / Studio.type. */
object Studio {
    val colors: StudioColors @Composable @ReadOnlyComposable get() = LocalStudioColors.current
    val space = Space
    val radius = Radius
    val elevation = Elevation
    val type = StudioType
    val size = Sizes
}

@Composable
fun StudioTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalStudioColors provides if (dark) DarkStudio else LightStudio) {
        MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, typography = AppTypography, shapes = AppShapes, content = content)
    }
}

// ---------------------------------------------------------------- legacy aliases
// Kept so screens not yet migrated compile and pick up the new palette. Remove once all screens use Studio.*.
val Rose = Palette.Sindoor
val RoseDeep = Palette.SindoorDeep
val RoseTint = Palette.SindoorTint
val Gold = Palette.HaldiInk
val GoldTint = Palette.HaldiTint
val Ivory = Palette.Paper
val Ink = Palette.Kajal
val InkSoft = Palette.InkMuted
val Line = Palette.Rule
val Success = Palette.Mehendi
val Warning = Palette.HaldiInk
val Danger = Palette.Sindoor
val Info = Palette.Indigo
val MoneyStyle = TextStyle(fontFeatureSettings = TNUM, fontWeight = FontWeight.SemiBold)
val MoneyBig = StudioType.figureL
