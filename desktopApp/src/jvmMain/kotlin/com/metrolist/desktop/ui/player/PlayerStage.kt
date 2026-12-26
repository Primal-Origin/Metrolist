package com.metrolist.desktop.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import com.metrolist.shared.ui.menu.CursorContextMenuState
import com.metrolist.shared.ui.menu.cursorContextMenu

/** The cover, with the current track and its controls beside or below it unless a bottom bar holds them. */
@Composable
internal fun PlayerStage(
    contentColor: Color,
    controlsInBar: Boolean,
    panelHidden: Boolean,
    menu: CursorContextMenuState,
    dialogs: PlayerDialogState,
    toggleWindowFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ratio = playerArtworkRatio(PlayerState.currentTrack)
    val startPadding = 72.dp
    val endPadding = if (controlsInBar) 72.dp else 40.dp

    BoxWithConstraints(
        modifier.cursorContextMenu(menu).padding(start = startPadding, end = endPadding, top = 24.dp, bottom = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (controlsInBar) {
            val height = coverOnlyHeight(maxWidth, maxHeight, ratio)
            Cover(Modifier.size(height * ratio, height))
        } else {
            BesideStage(contentColor, ratio, maxWidth, maxHeight, panelHidden, menu, dialogs, toggleWindowFullscreen)
        }
    }
}

/** The controls beside or below the cover. */
@Composable
private fun BesideStage(
    contentColor: Color,
    ratio: Float,
    maxWidth: Dp,
    maxHeight: Dp,
    panelHidden: Boolean,
    menu: CursorContextMenuState,
    dialogs: PlayerDialogState,
    toggleWindowFullscreen: () -> Unit,
) {
    val size = stageSize(maxWidth, maxHeight, ratio)
    val controls: @Composable () -> Unit = {
        StageControls(size.controlsWidth, contentColor, panelHidden, menu, dialogs, toggleWindowFullscreen)
    }
    if (size.sideBySide) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(48.dp)) {
            Cover(Modifier.size(size.coverWidth, size.coverHeight))
            controls()
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            // The controls are measured first at their real height, so the last row is never squeezed.
            Cover(
                Modifier
                    .weight(1f, fill = false)
                    .widthIn(max = size.coverWidth)
                    .aspectRatio(ratio, matchHeightConstraintsFirst = true),
            )
            controls()
        }
    }
}

@Composable
private fun Cover(modifier: Modifier) {
    FullscreenArtwork(
        currentTrack = PlayerState.currentTrack,
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        visible = true,
        overlay = { CoverLyric() },
    )
}

/** The current lyric line along the bottom of the cover. It hides itself while the lyrics tab is open. */
@Composable
private fun BoxScope.CoverLyric() {
    ActiveLyricsLine(
        overArtwork = true,
        modifier =
            Modifier.align(Alignment.BottomCenter).clickable {
                if (!UiState.showLyricsDrawer) LyricsState.toggleLyricsDrawer()
            },
    )
}

@Composable
private fun StageControls(
    width: Dp,
    contentColor: Color,
    panelHidden: Boolean,
    menu: CursorContextMenuState,
    dialogs: PlayerDialogState,
    toggleWindowFullscreen: () -> Unit,
) {
    Column(Modifier.width(width)) {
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
        if (!ListenTogetherState.isListenTogetherGuest()) {
            Transport(contentColor, playSize = 60.dp)
            Spacer(Modifier.height(12.dp))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            VolumeControl(contentColor, Modifier.weight(1f, fill = false))
            Spacer(Modifier.weight(1f))
            PlayerTools(contentColor, panelHidden, dialogs, toggleWindowFullscreen)
        }
    }
}
