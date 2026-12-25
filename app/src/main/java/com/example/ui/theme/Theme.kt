package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalBrowserTheme = staticCompositionLocalOf { BrowserThemes.first() }

private val QuestShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun QuestChromeTheme(
    themeSpec: BrowserThemeSpec = BrowserThemes.first(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (themeSpec.isDark) {
        darkColorScheme(
            primary = themeSpec.primaryAccent,
            onPrimary = themeSpec.onPrimary,
            secondary = themeSpec.secondaryAccent,
            onSecondary = themeSpec.onPrimary,
            background = themeSpec.tabStripBg,
            onBackground = themeSpec.textPrimary,
            surface = themeSpec.toolbarBg,
            onSurface = themeSpec.textPrimary,
            surfaceVariant = themeSpec.surfaceCard,
            onSurfaceVariant = themeSpec.textSecondary,
            outline = themeSpec.borderColor,
            error = themeSpec.dangerColor,
        )
    } else {
        lightColorScheme(
            primary = themeSpec.primaryAccent,
            onPrimary = themeSpec.onPrimary,
            secondary = themeSpec.secondaryAccent,
            onSecondary = themeSpec.onPrimary,
            background = themeSpec.tabStripBg,
            onBackground = themeSpec.textPrimary,
            surface = themeSpec.toolbarBg,
            onSurface = themeSpec.textPrimary,
            surfaceVariant = themeSpec.surfaceCard,
            onSurfaceVariant = themeSpec.textSecondary,
            outline = themeSpec.borderColor,
            error = themeSpec.dangerColor,
        )
    }

    CompositionLocalProvider(LocalBrowserTheme provides themeSpec) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QuestChromeTypography,
            shapes = QuestShapes,
            content = content,
        )
    }
}
