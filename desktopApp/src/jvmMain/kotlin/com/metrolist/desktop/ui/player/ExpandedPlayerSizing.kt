package com.metrolist.desktop.ui.player

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp

/** Narrower or portrait windows keep the stacked player. */
internal val DesktopPlayerMinWidth = 880.dp

internal enum class SidePanelTab { QUEUE, LYRICS, HIDDEN }

internal data class StageSize(
    val sideBySide: Boolean,
    val coverWidth: Dp,
    val coverHeight: Dp,
    val controlsWidth: Dp,
)

private val MinControlsWidth = 360.dp
private val MaxControlsWidth = 520.dp

/** Height of the title, progress, transport and tool rows, with the gap above them. */
private val ControlsHeight = 240.dp
private val SideBySideGap = 48.dp
private val MaxCoverWidth = 880.dp

internal fun sidePanelWidth(
    tab: SidePanelTab,
    windowWidth: Dp,
): Dp =
    when (tab) {
        SidePanelTab.QUEUE -> (windowWidth * 0.24f).coerceIn(340.dp, 420.dp)
        SidePanelTab.LYRICS -> (windowWidth * 0.36f).coerceIn(420.dp, 640.dp)
        SidePanelTab.HIDDEN -> 0.dp
    }

/** Puts the controls beside or below the cover, whichever gives the clearly larger cover. */
internal fun stageSize(
    width: Dp,
    height: Dp,
    ratio: Float,
): StageSize {
    val besideHeight =
        minOf(height, (width - SideBySideGap - MinControlsWidth) / ratio, MaxCoverWidth / ratio).coerceAtLeast(0.dp)
    val stackedHeight = minOf(height - ControlsHeight, width / ratio, MaxCoverWidth / ratio).coerceAtLeast(0.dp)
    return if (besideHeight > stackedHeight * 1.1f) {
        val coverWidth = besideHeight * ratio
        StageSize(true, coverWidth, besideHeight, minOf(width - coverWidth - SideBySideGap, MaxControlsWidth))
    } else {
        val coverWidth = stackedHeight * ratio
        StageSize(false, coverWidth, stackedHeight, maxOf(coverWidth, minOf(MinControlsWidth, width)))
    }
}
