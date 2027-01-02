package com.metrolist.desktop.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.desktop.state.app.UiState
import com.metrolist.desktop.state.playback.ListenTogetherState
import com.metrolist.desktop.state.playback.LyricsState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.ActiveLyricsLine
import com.metrolist.desktop.ui.components.FullscreenArtwork
import com.metrolist.desktop.ui.components.PlayerDialogState
import com.metrolist.desktop.ui.components.PlayerProgressSection
import com.metrolist.desktop.ui.components.playerArtworkRatio
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.menu.CursorContextMenuState
import com.metrolist.shared.ui.menu.cursorContextMenu

/** The cover, with the current track and its controls beside or below it unless a bottom bar holds them. */
@Composable
internal fun PlayerStage(
    contentColor: Color,
    controlsInBar: Boolean,
    panelOpen: Boolean,
    menu: CursorContextMenuState,
    dialogs: PlayerDialogState,
    modifier: Modifier = Modifier,
) {
    // Equal padding on both sides keeps the cover centred over whatever is below it.
    // A click on the empty space around the cover closes the player.
    val stageModifier =
        modifier
            .cursorContextMenu(menu)
            .clickable(interactionSource = null, indication = null, onClick = PlayerState::exitExpanded)
            .padding(horizontal = 72.dp, vertical = 24.dp)
    if (controlsInBar) {
        CoverArea(contentColor, stageModifier)
        return
    }

    val ratio = playerArtworkRatio(PlayerState.currentTrack)
    val strip = if (Settings.shared.desktopPlayerLyricsBelowCover) LyricStripHeight else 0.dp
    BoxWithConstraints(stageModifier, contentAlignment = Alignment.Center) {
        val size = stageSize(maxWidth, maxHeight - strip, ratio, stacked = !panelOpen)
        if (size.sideBySide) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                CoverWithLyric(contentColor, size.coverWidth) { Modifier.size(size.coverWidth, size.coverHeight) }
                StageControls(size.controlsWidth, contentColor, menu, dialogs)
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                // The controls are measured first at their real height, so the last row is never squeezed.
                CoverWithLyric(contentColor, size.coverWidth, Modifier.weight(1f, fill = false)) {
                    Modifier
                        .weight(1f, fill = false)
                        .widthIn(max = size.coverWidth)
                        .aspectRatio(ratio, matchHeightConstraintsFirst = true)
                }
                StageControls(size.controlsWidth, contentColor, menu, dialogs)
            }
        }
    }
}

/** The cover alone, as large as the space allows. */
@Composable
internal fun CoverArea(
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    val ratio = playerArtworkRatio(PlayerState.currentTrack)
    val strip = if (Settings.shared.desktopPlayerLyricsBelowCover) LyricStripHeight else 0.dp
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val height = coverOnlyHeight(maxWidth, maxHeight - strip, ratio)
        CoverWithLyric(contentColor, height * ratio) { Modifier.size(height * ratio, height) }
    }
}

/** The current lyric line goes along the bottom of the cover or, by setting, in a strip under it. */
@Composable
private fun CoverWithLyric(
    contentColor: Color,
    width: Dp,
    modifier: Modifier = Modifier,
    coverModifier: ColumnScope.() -> Modifier,
) {
    val below = Settings.shared.desktopPlayerLyricsBelowCover
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        FullscreenArtwork(
            currentTrack = PlayerState.currentTrack,
            modifier = coverModifier().keepClicks(),
            shape = RoundedCornerShape(8.dp),
            visible = true,
            overlay = { if (!below) LyricOnCover() },
        )
        if (below) {
            // The strip keeps its height between lines, so the cover does not jump.
            Box(Modifier.width(width).height(LyricStripHeight), contentAlignment = Alignment.Center) {
                ActiveLyricsLine(plainColor = contentColor, modifier = Modifier.clickable(onClick = ::openLyrics))
            }
        }
    }
}

@Composable
private fun BoxScope.LyricOnCover() {
    ActiveLyricsLine(
        overArtwork = true,
        modifier = Modifier.align(Alignment.BottomCenter).clickable(onClick = ::openLyrics),
    )
}

/** Keeps a click on the cover or the controls from reaching the space behind them, which closes the player. */
internal fun Modifier.keepClicks(): Modifier = pointerInput(Unit) { detectTapGestures {} }

private fun openLyrics() {
    if (!UiState.showLyricsDrawer) LyricsState.toggleLyricsDrawer()
}

@Composable
private fun StageControls(
    width: Dp,
    contentColor: Color,
    menu: CursorContextMenuState,
    dialogs: PlayerDialogState,
) {
    Column(Modifier.width(width).keepClicks()) {
        TrackHeader(
            contentColor = contentColor,
            menu = menu,
            dialogs = dialogs,
            titleStyle = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold),
            artistStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, lineHeight = 20.sp),
        )
        Spacer(Modifier.height(16.dp))
        PlayerProgressSection()
        Spacer(Modifier.height(8.dp))
        if (!ListenTogetherState.isListenTogetherGuest()) Transport(contentColor, playSize = 60.dp)
        // Only cast and video appear here, so the row takes no height for most songs.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            PlayerTools(contentColor, dialogs)
        }
    }
}
