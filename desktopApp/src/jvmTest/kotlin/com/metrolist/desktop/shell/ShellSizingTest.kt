/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.shell

import androidx.compose.ui.unit.dp
import com.metrolist.desktop.ui.shell.BarItem
import com.metrolist.desktop.ui.shell.SidebarOpenWidth
import com.metrolist.desktop.ui.shell.SidebarRailWidth
import com.metrolist.desktop.ui.shell.barSlots
import com.metrolist.desktop.ui.shell.sidebarLayout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShellSizingTest {
    @Test
    fun wideWindowDocksTheSidebar() {
        val layout = sidebarLayout(1920.dp, folded = false, floatingRequested = false)

        assertEquals(SidebarOpenWidth, layout.dockedWidth)
        assertTrue(layout.dockedOpen)
        assertFalse(layout.floating)
    }

    @Test
    fun halfScreenKeepsTheRailAndFloatsTheSidebar() {
        val layout = sidebarLayout(960.dp, folded = false, floatingRequested = true)

        assertEquals(SidebarRailWidth, layout.dockedWidth)
        assertFalse(layout.dockedOpen)
        assertTrue(layout.floating)
    }

    @Test
    fun fullScreenBarHasEveryButtonAndTheSlider() {
        val slots = barSlots(1920.dp)

        assertEquals(BarItem.entries.toSet(), slots.items)
        assertTrue(slots.volumeSlider)
    }

    @Test
    fun halfScreenBarKeepsTheFirstButtons() {
        val slots = barSlots(960.dp)

        assertTrue(BarItem.QUEUE in slots.items)
        assertTrue(BarItem.VOLUME in slots.items)
        assertFalse(slots.volumeSlider)
        assertTrue(slots.like)
    }

    @Test
    fun narrowWideBarGivesTheLikeButtonsRoomToTheTitle() {
        assertFalse(barSlots(840.dp).like)
    }
}
