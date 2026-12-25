package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class KasSemanticColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val heroOnSurface: Color,
    val heroMuted: Color
)

private val LightSemanticColors = KasSemanticColors(
    income = EmeraldIncome,
    incomeContainer = MintContainer,
    expense = CrimsonRed,
    expenseContainer = CrimsonContainer,
    warning = OchreGold,
    warningContainer = OchreContainer,
    onWarningContainer = OnOchreContainer,
    info = InfoTeal,
    infoContainer = InfoTealContainer,
    heroGradientStart = ForestGreen,
    heroGradientEnd = ForestGreenDeep,
    heroOnSurface = PureWhite,
    heroMuted = Color(0xFFCCF0DA)
)

private val DarkSemanticColors = KasSemanticColors(
    income = Color(0xFF4ADE80),
    incomeContainer = Color(0xFF143522),
    expense = Color(0xFFFCA5A5),
    expenseContainer = Color(0xFF471616),
    warning = Color(0xFFFCD34D),
    warningContainer = Color(0xFF452A07),
    onWarningContainer = Color(0xFFFEF3C7),
    info = Color(0xFF5EEAD4),
    infoContainer = Color(0xFF103734),
    heroGradientStart = Color(0xFF14532D),
    heroGradientEnd = Color(0xFF0A2E18),
    heroOnSurface = PureWhite,
    heroMuted = Color(0xFFBBF7D0)
)

val LocalKasColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = PureWhite,
    primaryContainer = MintContainer,
    onPrimaryContainer = OnMintContainer,
    secondary = ForestGreenBright,
    onSecondary = PureWhite,
    secondaryContainer = SoftSage,
    onSecondaryContainer = OnSoftSage,
    tertiary = OchreGold,
    onTertiary = PureWhite,
    tertiaryContainer = OchreContainer,
    onTertiaryContainer = OnOchreContainer,
    background = CanvasSage,
    onBackground = InkForest,
    surface = PureWhite,
    onSurface = InkForest,
    surfaceVariant = SurfaceTint,
    onSurfaceVariant = MutedForest,
    outline = OutlineSage,
    outlineVariant = OutlineSubtle,
    error = CrimsonRed,
    onError = PureWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = OnCrimsonContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = Color(0xFF6EE7B7),
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkSurfaceHigh,
    onSecondaryContainer = DarkInk,
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF3E1F00),
    tertiaryContainer = Color(0xFF4A2C07),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1F3227),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5C1515),
    onErrorContainer = Color(0xFFFEE2E2)
)

private val KasShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KasRtTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    CompositionLocalProvider(LocalKasColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = KasShapes,
            content = content
        )
    }
}
