package com.lincyapps.studioledger.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Rose = Color(0xFFB03A5B)
val RoseDeep = Color(0xFF8E2A47)
val RoseTint = Color(0xFFF7E4EA)
val Gold = Color(0xFFB8893A)
val GoldTint = Color(0xFFF6ECD9)
val Ivory = Color(0xFFFBF7F4)
val Ink = Color(0xFF1F2430)
val InkSoft = Color(0xFF5B6170)
val Line = Color(0xFFE9E1DC)
val Success = Color(0xFF1E8E5A)
val Warning = Color(0xFFC77700)
val Danger = Color(0xFFC0392B)
val Info = Color(0xFF2F6FB5)

private val Light = lightColorScheme(
    primary = Rose, onPrimary = Color.White,
    primaryContainer = RoseTint, onPrimaryContainer = RoseDeep,
    secondary = Gold, onSecondary = Color.White,
    secondaryContainer = GoldTint, onSecondaryContainer = Color(0xFF5E4413),
    tertiary = Info,
    background = Ivory, onBackground = Ink,
    surface = Ivory, onSurface = Ink,
    surfaceVariant = Color(0xFFF2ECE8), onSurfaceVariant = InkSoft,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFCFA),
    surfaceContainer = Color(0xFFF7F1EE),
    surfaceContainerHigh = Color(0xFFF2EBE7),
    surfaceContainerHighest = Color(0xFFECE4E0),
    outline = Color(0xFFCFC4BE), outlineVariant = Line,
    error = Danger, onError = Color.White,
)

private val Dark = darkColorScheme(
    primary = Color(0xFFF08AA8), onPrimary = Color(0xFF4A0F22),
    primaryContainer = Color(0xFF6E2039), onPrimaryContainer = Color(0xFFFFD9E2),
    secondary = Color(0xFFE5C07D), onSecondary = Color(0xFF3F2D00),
    secondaryContainer = Color(0xFF5A4316), onSecondaryContainer = Color(0xFFFDE5B8),
    tertiary = Color(0xFF9CC4F0),
    background = Color(0xFF17151A), onBackground = Color(0xFFEDE6E9),
    surface = Color(0xFF17151A), onSurface = Color(0xFFEDE6E9),
    surfaceVariant = Color(0xFF2A2630), onSurfaceVariant = Color(0xFFC9C0C6),
    surfaceContainerLowest = Color(0xFF120F14),
    surfaceContainerLow = Color(0xFF1E1B21),
    surfaceContainer = Color(0xFF221F26),
    surfaceContainerHigh = Color(0xFF2C2830),
    surfaceContainerHighest = Color(0xFF37323B),
    outline = Color(0xFF8F8690), outlineVariant = Color(0xFF3B363F),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
)

private val base = Typography()
val AppTypography = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

/** Tabular figures so money columns line up. */
val MoneyStyle = TextStyle(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold)
val MoneyBig = TextStyle(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold, fontSize = 26.sp)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun StudioTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppTypography, shapes = AppShapes, content = content)
}
