package com.bebshaos.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/*
 * Every Material component (dialogs, menus, date pickers, snackbars) reads this
 * scheme, so screens that still use stock Material widgets pick up the same
 * brand, neutrals and radii as the custom ones.
 *
 * The app is light-only for now: most screens were drawn for a light canvas, and
 * a half-dark app looks broken. Dark mode can come back once every screen reads
 * colours from the theme.
 */
private val LightColors = lightColorScheme(
    primary = BsColors.Brand,
    onPrimary = Color.White,
    primaryContainer = BsColors.BrandSubtle,
    onPrimaryContainer = BsColors.BrandStrong,
    inversePrimary = BsColors.BrandBorder,
    secondary = BsColors.InkSecondary,
    onSecondary = Color.White,
    secondaryContainer = BsColors.SurfaceSunken,
    onSecondaryContainer = BsColors.Ink,
    tertiary = BsColors.Success,
    onTertiary = Color.White,
    tertiaryContainer = BsColors.SuccessSubtle,
    onTertiaryContainer = BsColors.Success,
    background = BsColors.Canvas,
    onBackground = BsColors.Ink,
    surface = BsColors.Surface,
    onSurface = BsColors.Ink,
    surfaceVariant = BsColors.SurfaceSunken,
    onSurfaceVariant = BsColors.InkSecondary,
    surfaceTint = Color.Transparent,
    inverseSurface = BsColors.InkSurface,
    inverseOnSurface = Color.White,
    error = BsColors.Danger,
    onError = Color.White,
    errorContainer = BsColors.DangerSubtle,
    onErrorContainer = BsColors.Danger,
    outline = BsColors.BorderStrong,
    outlineVariant = BsColors.Border,
    scrim = BsColors.Scrim,
    surfaceBright = BsColors.Surface,
    surfaceDim = BsColors.SurfaceSunken,
    surfaceContainerLowest = BsColors.Surface,
    surfaceContainerLow = BsColors.Surface,
    surfaceContainer = BsColors.Surface,
    surfaceContainerHigh = BsColors.Surface,
    surfaceContainerHighest = BsColors.SurfaceSunken
)

@Composable
fun BebshaOSTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = BsTypography,
        shapes = BsShapes,
        content = content
    )
}
