/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.metrolist.shared.ui.theme.toHsv

private const val GREY_SATURATION = 0.12f

/**
 * The app in the playing song's color, the way the expanded player shows it: deep shades for the surfaces and a
 * bright one for accents. A grey cover keeps the app grey.
 */
internal fun ColorScheme.tintedBySong(seed: Color): ColorScheme {
    val hsv = seed.toHsv()
    val hue = hsv[0].coerceIn(0f, 360f)
    val strength = if (hsv[1] < GREY_SATURATION) 0f else 1f

    fun shade(
        saturation: Float,
        value: Float,
    ) = Color.hsv(hue, saturation * strength, value)

    val text = shade(0.03f, 0.96f)
    val mutedText = shade(0.12f, 0.74f)
    val accent = shade(0.38f, 0.94f)
    val onAccent = shade(0.6f, 0.12f)
    val accentContainer = shade(0.55f, 0.36f)
    return copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentContainer,
        onPrimaryContainer = text,
        secondary = shade(0.22f, 0.86f),
        onSecondary = onAccent,
        secondaryContainer = shade(0.45f, 0.30f),
        onSecondaryContainer = text,
        tertiary = accent,
        onTertiary = onAccent,
        background = shade(0.58f, 0.13f),
        onBackground = text,
        surface = shade(0.58f, 0.13f),
        onSurface = text,
        surfaceDim = shade(0.6f, 0.09f),
        surfaceBright = shade(0.44f, 0.28f),
        surfaceContainerLowest = shade(0.62f, 0.07f),
        surfaceContainerLow = shade(0.58f, 0.13f),
        surfaceContainer = shade(0.55f, 0.16f),
        surfaceContainerHigh = shade(0.5f, 0.21f),
        surfaceContainerHighest = shade(0.46f, 0.26f),
        surfaceVariant = shade(0.46f, 0.23f),
        onSurfaceVariant = mutedText,
        surfaceTint = accent,
        outline = shade(0.25f, 0.52f),
        outlineVariant = shade(0.38f, 0.32f),
    )
}
