package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val BloodDarkColorScheme = darkColorScheme(
    primary = CrimsonBright,
    onPrimary = Color.White,
    primaryContainer = BurgundyContainer,
    onPrimaryContainer = RoseTint,
    secondary = EmeraldSignal,
    onSecondary = Color(0xFF031A12),
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = EmeraldTint,
    tertiary = AmberSignal,
    onTertiary = Color(0xFF2B1600),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = AmberTint,
    background = Obsidian,
    onBackground = DarkOnSurface,
    surface = Obsidian,
    onSurface = DarkOnSurface,
    surfaceVariant = CharcoalHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = CharcoalLow,
    surfaceContainer = CharcoalMid,
    surfaceContainerHigh = CharcoalHigh,
    surfaceContainerHighest = CharcoalHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
)

private val BloodLightColorScheme = lightColorScheme(
    primary = CrimsonDeep,
    onPrimary = Color.White,
    primaryContainer = RoseTint,
    onPrimaryContainer = BurgundyContainer,
    secondary = EmeraldDark,
    onSecondary = Color.White,
    secondaryContainer = EmeraldTint,
    onSecondaryContainer = EmeraldContainerDark,
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = AmberTint,
    onTertiaryContainer = AmberContainerDark,
    background = LightBg,
    onBackground = LightOnSurface,
    surface = LightBg,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurfaceMid,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = Color(0xFFDC2626),
    onError = Color.White,
)

val BloodShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BloodBrowserTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) BloodDarkColorScheme else BloodLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BloodTypography,
        shapes = BloodShapes,
        content = content,
    )
}
