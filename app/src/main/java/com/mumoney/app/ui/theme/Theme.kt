package com.mumoney.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.TextStyles
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

data class MoneySemanticColors(
    val expense: Color,
    val income: Color,
)

private val LightMoneySemanticColors = MoneySemanticColors(
    expense = Color(0xFFD94336),
    income = Color(0xFF0E8A6A),
)

private val DarkMoneySemanticColors = MoneySemanticColors(
    expense = Color(0xFFFF6D60),
    income = Color(0xFF39CFA2),
)

private val LocalMoneySemanticColors = staticCompositionLocalOf { LightMoneySemanticColors }

/**
 * HyperOS-inspired crisp neutral surfaces paired with MuMoney's calm jade-pine accent.
 */
private val AppLightColors = lightColorScheme(
    primary = Color(0xFF0E7C66),
    onPrimary = Color.White,
    primaryVariant = Color(0xFF159077),
    onPrimaryVariant = Color(0xFFE0F5EF),
    disabledPrimary = Color(0xFFA2CFC5),
    disabledOnPrimary = Color(0xFFF3FAF8),
    disabledPrimaryButton = Color(0xFFDCEBE7),
    disabledOnPrimaryButton = Color(0xFF84A8A0),
    disabledPrimarySlider = Color(0xFFB3DBD2),
    primaryContainer = Color(0xFFD9F0EA),
    onPrimaryContainer = Color(0xFF074236),
    sliderKeyPointForeground = Color(0xFF0E7C66),
)

private val AppDarkColors = darkColorScheme(
    primary = Color(0xFF16947A),
    onPrimary = Color.White,
    primaryVariant = Color(0xFF28B598),
    onPrimaryVariant = Color(0xFF062C24),
    disabledPrimary = Color(0xFF184A40),
    disabledOnPrimary = Color(0xFF6B998F),
    disabledPrimaryButton = Color(0xFF1D2926),
    disabledOnPrimaryButton = Color(0xFF647974),
    disabledPrimarySlider = Color(0xFF1D4F45),
    primaryContainer = Color(0xFF133E35),
    onPrimaryContainer = Color(0xFF9BEAD7),
    sliderKeyPointForeground = Color(0xFF28B598),
)

class AppTypography {
    val headlineLarge = TextStyle(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.SemiBold)
    val headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold)
    val headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold)
    val titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold)
    val titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Medium)
    val titleSmall = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium)
    val bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.Normal)
    val bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal)
    val bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal)
    val labelLarge = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
    val labelMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    val labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
}

object AppTheme {
    val colorScheme: Colors
        @Composable get() = MiuixTheme.colorScheme

    val textStyles: TextStyles
        @Composable get() = MiuixTheme.textStyles

    val typography: AppTypography = AppTypography()

    val moneyColors: MoneySemanticColors
        @Composable get() = LocalMoneySemanticColors.current
}

val Colors.onSurfaceVariant: Color get() = onSurfaceSecondary
val Colors.outlineVariant: Color get() = dividerLine

val ExpenseRed: Color
    @Composable get() = AppTheme.moneyColors.expense

val IncomeGreen: Color
    @Composable get() = AppTheme.moneyColors.income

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
    CompositionLocalProvider(
        LocalMoneySemanticColors provides if (darkTheme) DarkMoneySemanticColors else LightMoneySemanticColors,
    ) {
        MiuixTheme(
            colors = if (darkTheme) AppDarkColors else AppLightColors,
            content = content,
        )
    }
}
