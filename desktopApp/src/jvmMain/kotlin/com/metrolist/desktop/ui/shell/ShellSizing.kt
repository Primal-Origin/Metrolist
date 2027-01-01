/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.shell

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Narrower windows, such as a half-screen tile, keep the rail and open the sidebar over the page. */
internal val SidebarDockMinWidth = 1040.dp
internal val SidebarRailWidth = 80.dp
internal val SidebarOpenWidth = 288.dp

internal data class SidebarLayout(
    /** Width the sidebar takes from the page. */
    val dockedWidth: Dp,
    val dockedOpen: Boolean,
    val floating: Boolean,
)

internal fun sidebarLayout(
    windowWidth: Dp,
    folded: Boolean,
    floatingRequested: Boolean,
): SidebarLayout =
    if (windowWidth >= SidebarDockMinWidth) {
        SidebarLayout(if (folded) SidebarRailWidth else SidebarOpenWidth, dockedOpen = !folded, floating = false)
    } else {
        SidebarLayout(SidebarRailWidth, dockedOpen = false, floating = floatingRequested)
    }

/** Below this the player bar puts the progress line above a single row. */
internal val BarCompactWidth = 840.dp

/** The buttons right of the transport, listed by how long they stay as the window narrows. */
internal enum class BarItem { QUEUE, LYRICS, VOLUME, EXPAND, MINIPLAYER, DEVICES }

internal data class BarSlots(
    val items: Set<BarItem>,
    val volumeSlider: Boolean,
    /** Whether the like button fits beside the title, which needs the room more. */
    val like: Boolean,
)

/** Desktop icon buttons take the minimum interactive size. */
private val BarButtonWidth = 48.dp
private val VolumeSliderMinWidth = 72.dp
internal val LikeMinSideWidth = 260.dp
internal val BarPadding = 8.dp
internal val BarGap = 16.dp

/** Width of the transport and progress column. */
internal fun barCentreWidth(barWidth: Dp): Dp = (barWidth * 0.36f).coerceIn(300.dp, 560.dp)

/** Both sides of the bar get the same width, which keeps the transport in the middle of the window. */
internal fun barSideWidth(barWidth: Dp): Dp = ((barWidth - barCentreWidth(barWidth) - (BarPadding + BarGap) * 2) / 2).coerceAtLeast(0.dp)

/** A compact bar at least this wide keeps the transport in the middle. */
internal val BarCentredMinWidth = 600.dp

/** Room for shuffle, repeat, lyrics and queue on one side of a compact bar. */
internal val CompactModesMinSideWidth = 192.dp

/** Previous, play and next, with the gaps around them. */
private val CompactTransportWidth = 160.dp

internal fun compactSideWidth(barWidth: Dp): Dp = ((barWidth - CompactTransportWidth - BarPadding * 2 - 16.dp) / 2).coerceAtLeast(0.dp)

internal fun barSlots(barWidth: Dp): BarSlots {
    val side = barSideWidth(barWidth)
    val count = (side / BarButtonWidth).toInt().coerceIn(0, BarItem.entries.size)
    // The slider comes last: the speaker button and the keyboard's volume keys already cover it.
    val slider = count == BarItem.entries.size && side - BarButtonWidth * count >= VolumeSliderMinWidth
    return BarSlots(BarItem.entries.take(count).toSet(), slider, like = side >= LikeMinSideWidth)
}
