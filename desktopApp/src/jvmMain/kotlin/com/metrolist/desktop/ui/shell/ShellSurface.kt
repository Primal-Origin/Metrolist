/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.shell

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/** Where the page panel sits, so the title bar can centre the search field over it. */
internal object ShellPage {
    var centreX by mutableStateOf<Float?>(null)
}

/** The pure black theme paints every surface black, which would hide the panels. Lift them off the window. */
internal fun ColorScheme.shellPanels(): ColorScheme {
    if (surface != Color.Black) return this
    val panel = onSurface.copy(alpha = 0.07f).compositeOver(Color.Black)
    val raised = onSurface.copy(alpha = 0.14f).compositeOver(Color.Black)
    return copy(surface = panel, background = panel, surfaceContainerHigh = raised, surfaceContainerHighest = raised)
}
