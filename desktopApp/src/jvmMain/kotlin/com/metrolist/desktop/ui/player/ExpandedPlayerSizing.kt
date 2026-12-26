package com.metrolist.desktop.ui.player

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp

/** Narrower and portrait windows put everything in one column. */
internal val WideLayoutMinWidth = 1100.dp

/** Room for the current lyric line when it sits under the cover. */
internal val LyricStripHeight = 72.dp

internal enum class SidePanelTab { QUEUE, LYRICS, HIDDEN }

internal data class StageSize(
    val sideBySide: Boolean,
    val coverWidth: Dp,
    val coverHeight: Dp,
    val controlsWidth: Dp,
)

private val MinControlsWidth = 360.dp
private val MaxControlsWidth = 520.dp

/** Height of the title, progress and transport rows, with the gap above them. */
private val ControlsHeight = 230.dp
private val SideBySideGap = 48.dp
private val MaxCoverWidth = 880.dp

/** Queue and lyrics share one width, so the cover stays put between them. */
internal fun sidePanelWidth(windowWidth: Dp): Dp = (windowWidth * 0.26f).coerceIn(360.dp, 440.dp)

/** Width of the transport and progress column in the bottom bar. */
internal fun barControlsWidth(barWidth: Dp): Dp = (barWidth * 0.42f).coerceIn(340.dp, 560.dp)

/** The largest cover that fits when the cover has the space to itself. */
internal fun coverOnlyHeight(
    width: Dp,
    height: Dp,
    ratio: Float,
): Dp = minOf(height, width / ratio, MaxCoverWidth / ratio).coerceAtLeast(0.dp)

/**
 * Puts the controls beside or below the cover, whichever gives the clearly larger cover. [stacked] keeps them
 * below, which centres the cover over them.
 */
internal fun stageSize(
    width: Dp,
    height: Dp,
    ratio: Float,
    stacked: Boolean = false,
): StageSize {
    val besideHeight =
        minOf(height, (width - SideBySideGap - MinControlsWidth) / ratio, MaxCoverWidth / ratio).coerceAtLeast(0.dp)
    val stackedHeight = minOf(height - ControlsHeight, width / ratio, MaxCoverWidth / ratio).coerceAtLeast(0.dp)
    return if (!stacked && besideHeight > stackedHeight * 1.1f) {
        val coverWidth = besideHeight * ratio
        StageSize(true, coverWidth, besideHeight, minOf(width - coverWidth - SideBySideGap, MaxControlsWidth))
    } else {
        val coverWidth = stackedHeight * ratio
        StageSize(false, coverWidth, stackedHeight, maxOf(coverWidth, minOf(MinControlsWidth, width)))
    }
}
