package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class SemanticColors(
    val good: Color,
    val goodContainer: Color,
    val caution: Color,
    val cautionContainer: Color,
    val over: Color,
    val overContainer: Color,
    val border: Color,
    val textMuted: Color,
    val sidebarBg: Color,
    val sidebarElevated: Color,
    val sidebarBorder: Color,
)

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        good = GoodGreen,
        goodContainer = GoodGreenContainer,
        caution = CautionAmber,
        cautionContainer = CautionAmberContainer,
        over = OverRed,
        overContainer = OverRedContainer,
        border = LightBorder,
        textMuted = LightTextMuted,
        sidebarBg = SidebarNavy,
        sidebarElevated = SidebarNavyElevated,
        sidebarBorder = SidebarNavyBorder,
    )
}

private val RandWiseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

fun resolveAccentColor(accentKey: String): Color = when (accentKey) {
    "ocean" -> AccentOcean
    "slate" -> AccentSlateBlue
    "forest" -> AccentForest
    "amber" -> AccentAmber
    else -> TealPrimary
}

@Composable
fun RandWiseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentKey: String = "teal",
    content: @Composable () -> Unit,
) {
    val accent = resolveAccentColor(accentKey)
    val darkAccent = when (accentKey) {
        "ocean" -> Color(0xFF38BDF8)
        "slate" -> Color(0xFF60A5FA)
        "forest" -> Color(0xFF4ADE80)
        "amber" -> Color(0xFFFBBF24)
        else -> TealPrimaryLight
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = darkAccent,
            onPrimary = Color(0xFF06281F),
            primaryContainer = Color(0xFF0E3E31),
            onPrimaryContainer = Color(0xFFCCF2E6),
            secondary = SidebarNavyElevated,
            onSecondary = DarkTextPrimary,
            secondaryContainer = DarkSurfaceVariant,
            onSecondaryContainer = DarkTextPrimary,
            tertiary = CautionAmberDark,
            onTertiary = Color(0xFF2B1B00),
            background = DarkBackground,
            onBackground = DarkTextPrimary,
            surface = DarkSurface,
            onSurface = DarkTextPrimary,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkTextSecondary,
            surfaceContainerLowest = Color(0xFF080D12),
            surfaceContainerLow = Color(0xFF0F1820),
            surfaceContainer = DarkSurface,
            surfaceContainerHigh = Color(0xFF172430),
            surfaceContainerHighest = Color(0xFF1E2E3D),
            outline = DarkBorder,
            outlineVariant = Color(0xFF1F2D3B),
            error = OverRedDark,
            onError = Color(0xFF2D0A0A),
            errorContainer = OverRedDarkContainer,
            onErrorContainer = Color(0xFFFECACA),
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.12f),
            onPrimaryContainer = accent,
            secondary = SidebarNavy,
            onSecondary = Color.White,
            secondaryContainer = LightSurfaceVariant,
            onSecondaryContainer = LightTextPrimary,
            tertiary = CautionAmber,
            onTertiary = Color.White,
            background = LightBackground,
            onBackground = LightTextPrimary,
            surface = LightSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightTextSecondary,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF8FAFC),
            surfaceContainer = LightSurface,
            surfaceContainerHigh = LightSurfaceVariant,
            surfaceContainerHighest = Color(0xFFE3E9F0),
            outline = LightBorder,
            outlineVariant = Color(0xFFE9EEF3),
            error = OverRed,
            onError = Color.White,
            errorContainer = OverRedContainer,
            onErrorContainer = OverRed,
        )
    }

    val semanticColors = if (darkTheme) {
        SemanticColors(
            good = GoodGreenDark,
            goodContainer = GoodGreenDarkContainer,
            caution = CautionAmberDark,
            cautionContainer = CautionAmberDarkContainer,
            over = OverRedDark,
            overContainer = OverRedDarkContainer,
            border = DarkBorder,
            textMuted = DarkTextMuted,
            sidebarBg = Color(0xFF121B24),
            sidebarElevated = Color(0xFF1B2734),
            sidebarBorder = Color(0xFF263544),
        )
    } else {
        SemanticColors(
            good = GoodGreen,
            goodContainer = GoodGreenContainer,
            caution = CautionAmber,
            cautionContainer = CautionAmberContainer,
            over = OverRed,
            overContainer = OverRedContainer,
            border = LightBorder,
            textMuted = LightTextMuted,
            sidebarBg = SidebarNavy,
            sidebarElevated = SidebarNavyElevated,
            sidebarBorder = SidebarNavyBorder,
        )
    }

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RandWiseTypography,
            shapes = RandWiseShapes,
            content = content,
        )
    }
}
