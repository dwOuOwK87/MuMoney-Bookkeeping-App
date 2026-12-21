package com.mumoney.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

val ExpenseRed = Color(0xFFC6553F)
val ExpenseRedSoft = Color(0xFFFBE6E0)
val IncomeGreen = Color(0xFF1F876A)
val IncomeGreenSoft = Color(0xFFDDF2E9)
val BrandGold = Color(0xFFE9B45D)

private val LightColors = lightColorScheme(
    primary = Color(0xFF145F53),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6EEE5),
    onPrimaryContainer = Color(0xFF0B4037),
    secondary = Color(0xFF8A6427),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF9E7C7),
    onSecondaryContainer = Color(0xFF50390F),
    tertiary = ExpenseRed,
    onTertiary = Color.White,
    tertiaryContainer = ExpenseRedSoft,
    onTertiaryContainer = Color(0xFF692719),
    background = Color(0xFFF6F3EC),
    onBackground = Color(0xFF1B2724),
    surface = Color(0xFFFFFDF8),
    onSurface = Color(0xFF1B2724),
    surfaceVariant = Color(0xFFECE7DC),
    onSurfaceVariant = Color(0xFF5A6661),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAF7F0),
    surfaceContainer = Color(0xFFF4F0E7),
    surfaceContainerHigh = Color(0xFFEEE9DF),
    surfaceContainerHighest = Color(0xFFE8E3D8),
    outline = Color(0xFF988F82),
    outlineVariant = Color(0xFFDDD6C9),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF27332F),
    inverseOnSurface = Color(0xFFF1F0EA),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF83D6C2),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF174B43),
    onPrimaryContainer = Color(0xFFB5F1E2),
    secondary = Color(0xFFEBC27A),
    onSecondary = Color(0xFF49330A),
    secondaryContainer = Color(0xFF5D4317),
    onSecondaryContainer = Color(0xFFFFE2AD),
    tertiary = Color(0xFFFFB4A2),
    onTertiary = Color(0xFF5F1608),
    tertiaryContainer = Color(0xFF6D2B1D),
    onTertiaryContainer = Color(0xFFFFDAD2),
    background = Color(0xFF0E1614),
    onBackground = Color(0xFFE6ECE8),
    surface = Color(0xFF151F1C),
    onSurface = Color(0xFFE6ECE8),
    surfaceVariant = Color(0xFF25312E),
    onSurfaceVariant = Color(0xFFB8C4BF),
    surfaceContainerLowest = Color(0xFF0A100E),
    surfaceContainerLow = Color(0xFF131C1A),
    surfaceContainer = Color(0xFF192421),
    surfaceContainerHigh = Color(0xFF202D29),
    surfaceContainerHighest = Color(0xFF293733),
    outline = Color(0xFF87928E),
    outlineVariant = Color(0xFF374541),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFE6ECE8),
    inverseOnSurface = Color(0xFF27332F),
)

private val AppTypography: Typography
    @Composable get() {
        val base = Typography()
        return base.copy(
            displayLarge = base.displayLarge.copy(fontFamily = FontFamily.SansSerif),
            headlineLarge = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                letterSpacing = (-0.4).sp,
            ),
            headlineMedium = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 27.sp,
                lineHeight = 33.sp,
                letterSpacing = (-0.25).sp,
            ),
            headlineSmall = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 23.sp,
                lineHeight = 29.sp,
            ),
            titleLarge = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 21.sp,
                lineHeight = 27.sp,
            ),
            titleMedium = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                lineHeight = 23.sp,
            ),
            titleSmall = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                lineHeight = 20.sp,
            ),
            bodyLarge = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp,
            ),
            bodyMedium = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 21.sp,
            ),
            bodySmall = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            ),
            labelLarge = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            ),
            labelMedium = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            ),
            labelSmall = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                letterSpacing = 0.2.sp,
            ),
        )
    }

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MuMoneyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
