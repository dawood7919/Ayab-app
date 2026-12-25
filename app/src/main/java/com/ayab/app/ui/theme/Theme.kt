package com.ayab.app.ui.theme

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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ayab.app.R

val Garnet = Color(0xFF9C1230)
val DeepGarnet = Color(0xFF4A0818)
val Concrete = Color(0xFFD9D4D2)

/** Roles Material has no slot for. */
@Immutable
data class AyabColors(
    /** Garnet as text, icon or outline. Lighter in dark theme, where #9C1230 is unreadable. */
    val selection: Color,
    val done: Color,
    val doneContainer: Color,
    val waiting: Color,
    val waitingContainer: Color,
    /** Unselected building floors, and the lines drawn on them. */
    val floor: Color,
    val floorDetail: Color,
)

private val LightExtra = AyabColors(
    selection = Garnet,
    done = Color(0xFF0B6B62),
    doneContainer = Color(0xFFE0F0EE),
    waiting = Color(0xFF8A5200),
    waitingContainer = Color(0xFFFAEBD6),
    floor = Concrete,
    floorDetail = Color(0xFFBDB6B3),
)
private val DarkExtra = AyabColors(
    selection = Color(0xFFFF9DB0),
    done = Color(0xFF74CFC4),
    doneContainer = Color(0xFF12302D),
    waiting = Color(0xFFF2B968),
    waitingContainer = Color(0xFF38270F),
    floor = Color(0xFF3A3639),
    floorDetail = Color(0xFF565055),
)

private val LightScheme = lightColorScheme(
    primary = Garnet, onPrimary = Color.White,
    primaryContainer = Color(0xFFF9E3E7), onPrimaryContainer = DeepGarnet,
    secondary = Color(0xFF5E5654), onSecondary = Color.White,
    secondaryContainer = Color(0xFFECE8E6), onSecondaryContainer = Color(0xFF231F20),
    background = Color(0xFFF4F1F0), onBackground = Color(0xFF1D1A1B),
    surface = Color.White, onSurface = Color(0xFF1D1A1B),
    surfaceVariant = Color(0xFFECE8E6), onSurfaceVariant = Color(0xFF5E5654),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFECE8E6),
    surfaceTint = Color.White,
    outline = Color(0xFF8A817E), outlineVariant = Concrete,
    inverseSurface = Color(0xFF2B2729), inverseOnSurface = Color.White,
    error = Color(0xFFB3261E),
)
private val DarkScheme = darkColorScheme(
    primary = Garnet, onPrimary = Color.White,
    primaryContainer = Color(0xFF4A1220), onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFFC9C2BF), onSecondary = Color(0xFF1D1A1B),
    secondaryContainer = Color(0xFF2C292C), onSecondaryContainer = Color(0xFFEDE8E6),
    background = Color(0xFF121113), onBackground = Color(0xFFF1EDEC),
    surface = Color(0xFF1E1C1F), onSurface = Color(0xFFF1EDEC),
    surfaceVariant = Color(0xFF2C292C), onSurfaceVariant = Color(0xFFBDB5B3),
    surfaceContainerLowest = Color(0xFF121113), surfaceContainerLow = Color(0xFF1E1C1F),
    surfaceContainer = Color(0xFF1E1C1F), surfaceContainerHigh = Color(0xFF252225),
    surfaceContainerHighest = Color(0xFF2C292C),
    surfaceTint = Color(0xFF1E1C1F),
    outline = Color(0xFF968D8B), outlineVariant = Color(0xFF3A3639),
    inverseSurface = Color(0xFFF1EDEC), inverseOnSurface = Color(0xFF1D1A1B),
    error = Color(0xFFFFB4AB),
)

@OptIn(ExperimentalTextApi::class)
private fun alexandria(weight: Int) =
    Font(R.font.alexandria, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

val Alexandria = FontFamily(alexandria(500), alexandria(600), alexandria(700))
val PlexArabic = FontFamily(
    Font(R.font.plex_arabic_regular, FontWeight.Normal),
    Font(R.font.plex_arabic_medium, FontWeight.Medium),
    Font(R.font.plex_arabic_semibold, FontWeight.SemiBold),
)

private fun title(size: Int, line: Int, weight: FontWeight = FontWeight.SemiBold) =
    TextStyle(fontFamily = Alexandria, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = PlexArabic, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private val AyabType = Typography(
    displayLarge = title(44, 56, FontWeight.Bold), displayMedium = title(36, 48, FontWeight.Bold), displaySmall = title(32, 44, FontWeight.Bold),
    headlineLarge = title(28, 40, FontWeight.Bold), headlineMedium = title(24, 36), headlineSmall = title(22, 32),
    titleLarge = title(19, 30), titleMedium = title(16, 26), titleSmall = title(14, 22, FontWeight.Medium),
    bodyLarge = body(16, 26), bodyMedium = body(15, 24), bodySmall = body(13, 20),
    labelLarge = body(16, 24, FontWeight.SemiBold), labelMedium = body(13, 20, FontWeight.Medium), labelSmall = body(12, 18, FontWeight.Medium),
)

private val AyabShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(14.dp), medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(30.dp),
)

private val LocalAyabColors = staticCompositionLocalOf { LightExtra }

val MaterialTheme.ayab: AyabColors
    @Composable get() = LocalAyabColors.current

/** The app is Arabic, so it is RTL whatever the phone's language is. */
@Composable
fun AyabTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalAyabColors provides if (dark) DarkExtra else LightExtra,
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialTheme(if (dark) DarkScheme else LightScheme, shapes = AyabShapes, typography = AyabType, content = content)
    }
}
