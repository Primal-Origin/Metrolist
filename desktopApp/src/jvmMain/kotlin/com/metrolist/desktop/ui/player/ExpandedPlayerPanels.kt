package com.metrolist.desktop.ui.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.metrolist.desktop.state.app.UiState
import com.metrolist.desktop.state.playback.LyricsState
import com.metrolist.shared.settings.Settings

/**
 * While the desktop player covers the app it owns the queue and lyrics flags, so the existing shortcuts and menu
 * items still work. The layout under it keeps the panels it had, which avoids laying out a second, hidden queue.
 */
internal object ExpandedPlayerPanels {
    private var owned by mutableStateOf(false)
    private var homeQueue by mutableStateOf(false)
    private var homeLyrics by mutableStateOf(false)

    val coversApp: Boolean get() = owned
    val queueBehindPlayer: Boolean get() = if (owned) homeQueue else UiState.showPersistentPlayerDrawer
    val lyricsBehindPlayer: Boolean get() = if (owned) homeLyrics else UiState.showLyricsDrawer

    fun take(openQueue: Boolean) {
        if (owned) return
        homeQueue = UiState.showPersistentPlayerDrawer
        homeLyrics = UiState.showLyricsDrawer
        owned = true
        UiState.playerPanels.canShowBoth = false
        if (!openQueue) {
            close()
        } else if (!UiState.showLyricsDrawer) {
            UiState.showPersistentPlayerDrawer = true
        }
    }

    fun open(tab: SidePanelTab) {
        when (tab) {
            SidePanelTab.QUEUE -> UiState.showPersistentPlayerDrawer = true
            SidePanelTab.LYRICS -> if (!UiState.showLyricsDrawer) LyricsState.toggleLyricsDrawer()
            SidePanelTab.HIDDEN -> close()
        }
    }

    fun close() {
        UiState.showPersistentPlayerDrawer = false
        UiState.showLyricsDrawer = false
    }

    fun release() {
        if (!owned) return
        UiState.playerPanels.canShowBoth = !Settings.shared.desktopSidebar
        UiState.showPersistentPlayerDrawer = homeQueue
        UiState.showLyricsDrawer = homeLyrics
        owned = false
    }
}
