/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.shell

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.metrolist.shared.settings.Settings

/** Where the page panel sits, so the title bar can centre the search field over it. */
internal object ShellPage {
    var centreX by mutableStateOf<Float?>(null)
}

/** The window around the panels. Dark themes paint it darker than the panels, so they read as cards on it. */
@Composable
internal fun shellFrameColor(): Color {
    val colorScheme = MaterialTheme.colorScheme
    val panels = Settings.shared.desktopSidebar && colorScheme.surface.luminance() < 0.5f
    return if (panels) colorScheme.surfaceContainerLowest else colorScheme.surfaceContainer
}

/** Colors for what sits on [shellFrameColor]: the panels, and the fields and buttons of the title bar. */
internal fun ColorScheme.shellPanels(): ColorScheme =
    when {
        surface.luminance() >= 0.5f -> {
            this
        }

        // The pure black theme paints every surface black, which would hide them all. Lift them off the window.
        surfaceContainer == Color.Black -> {
            val panel = onSurface.copy(alpha = 0.07f).compositeOver(Color.Black)
            val raised = onSurface.copy(alpha = 0.14f).compositeOver(Color.Black)
            copy(surface = panel, background = panel, surfaceContainerHigh = raised, surfaceContainerHighest = raised)
        }

        else -> {
            copy(surface = surfaceContainerLow, background = surfaceContainerLow, surfaceContainerLow = surfaceContainer)
        }
    }
