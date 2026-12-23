package com.bebshaos.app.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * BebshaOS colour tokens.
 *
 * One brand colour (terracotta, taken from the logo), a warm neutral ramp for
 * everything structural, and four semantic colours that only ever mean one thing:
 *   Success = money in / profit / in stock
 *   Danger  = money out owed, loss, out of stock, destructive actions
 *   Warning = low stock, expiring soon, pending
 *   Info    = neutral notices (sync, tips)
 * Screens should read these through [BsColors] (or MaterialTheme.colorScheme),
 * never through raw hex values.
 */
object BsColors {
    // Brand
    val Brand = Color(0xFF9A3F17)
    val BrandStrong = Color(0xFF7A2F10)
    val BrandSubtle = Color(0xFFFBEFE8)
    val BrandBorder = Color(0xFFF0D5C6)

    // Neutrals (warm stone)
    val Canvas = Color(0xFFF7F5F2)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceSunken = Color(0xFFF2EFEB)
    val Border = Color(0xFFE7E2DC)
    val BorderStrong = Color(0xFFD3CBC2)
    val Ink = Color(0xFF1F1A17)
    val InkSecondary = Color(0xFF574E47)
    val InkMuted = Color(0xFF7D736C)
    val InkDisabled = Color(0xFFB4ABA3)
    val Scrim = Color(0x66000000)

    // Semantic
    val Success = Color(0xFF15803D)
    val SuccessSubtle = Color(0xFFE7F4EC)
    val Warning = Color(0xFFB45309)
    val WarningSubtle = Color(0xFFFDF2E2)
    val Danger = Color(0xFFB91C1C)
    val DangerSubtle = Color(0xFFFBEAEA)
    val Info = Color(0xFF2A5A9E)
    val InfoSubtle = Color(0xFFEAF0F8)

    // Dark surfaces (receipt previews, dark mode)
    val InkSurface = Color(0xFF1C1917)
    val InkSurfaceRaised = Color(0xFF292524)
}

// Legacy names still imported by a few screens; they now point at the tokens above.
val BronzePrimary = BsColors.Brand
val EmeraldPrimary = BsColors.Success
val GoldAccent = BsColors.Warning
val ErrorRed = BsColors.Danger
val Slate500 = BsColors.InkMuted
