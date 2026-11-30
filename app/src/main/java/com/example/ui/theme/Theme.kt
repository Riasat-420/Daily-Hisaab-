package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DailyHisabLightScheme = lightColorScheme(
    primary = PrimaryGreen,
    onPrimary = Color.White,
    primaryContainer = AccentGreenSoft,
    onPrimaryContainer = PrimaryGreenDeep,
    secondary = AccentGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3F4EC),
    onSecondaryContainer = PrimaryGreenDeep,
    tertiary = ExpenseAccent,
    onTertiary = Color.White,
    tertiaryContainer = ExpenseSoftLight,
    onTertiaryContainer = Color(0xFF6B2B15),
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFDFEFD),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = Color(0xFFF0F3EF),
    surfaceContainerHighest = Color(0xFFE5ECE7),
    outline = LightOutline,
    outlineVariant = Color(0xFFE3EAE5),
    error = ExpenseAccent,
    onError = Color.White,
    errorContainer = ExpenseSoftLight,
    onErrorContainer = Color(0xFF6B2B15)
)

private val DailyHisabDarkScheme = darkColorScheme(
    primary = AccentGreen,
    onPrimary = Color(0xFF062518),
    primaryContainer = Color(0xFF144B33),
    onPrimaryContainer = Color(0xFFCFF5E4),
    secondary = Color(0xFF56C99D),
    onSecondary = Color(0xFF072B1D),
    secondaryContainer = Color(0xFF1D4434),
    onSecondaryContainer = Color(0xFFD5F5E7),
    tertiary = ExpenseAccent,
    onTertiary = Color(0xFF2B0F06),
    tertiaryContainer = ExpenseSoftDark,
    onTertiaryContainer = Color(0xFFFFD8CB),
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = Color(0xFF111C17),
    surfaceContainerLow = Color(0xFF172620),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceElevated,
    surfaceContainerHighest = Color(0xFF2A4539),
    outline = DarkOutline,
    outlineVariant = Color(0xFF263E34),
    error = ExpenseAccent,
    onError = Color(0xFF2B0F06),
    errorContainer = ExpenseSoftDark,
    onErrorContainer = Color(0xFFFFD8CB)
)

data class HisabExtendedColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val custodyWarning: Color,
    val custodyWarningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val heroStart: Color,
    val heroEnd: Color
)

val LightExtendedColors = HisabExtendedColors(
    income = PrimaryGreen,
    incomeContainer = AccentGreenSoft,
    expense = ExpenseAccent,
    expenseContainer = ExpenseSoftLight,
    custodyWarning = CustodyAmber,
    custodyWarningContainer = CustodySoftLight,
    info = InfoSlate,
    infoContainer = InfoSoftLight,
    heroStart = PrimaryGreen,
    heroEnd = PrimaryGreenDeep
)

val DarkExtendedColors = HisabExtendedColors(
    income = AccentGreen,
    incomeContainer = Color(0xFF163D2C),
    expense = ExpenseAccent,
    expenseContainer = ExpenseSoftDark,
    custodyWarning = Color(0xFFEBB445),
    custodyWarningContainer = CustodySoftDark,
    info = Color(0xFF6BB2C7),
    infoContainer = InfoSoftDark,
    heroStart = Color(0xFF145638),
    heroEnd = Color(0xFF0D3A25)
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

val DailyHisabShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun DailyHisabTheme(
    darkTheme: Boolean = false,
    isUrdu: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DailyHisabDarkScheme else DailyHisabLightScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val layoutDirection = if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
    val typography = buildAppTypography(isUrdu = isUrdu)
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalExtendedColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = DailyHisabShapes,
            content = content
        )
    }
}
