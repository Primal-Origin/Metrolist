package com.metrolist.desktop.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.metrolist.desktop.ui.components.PlayerDialogs
import com.metrolist.desktop.ui.components.PlayerMoreMenu
import com.metrolist.desktop.ui.components.PlayerProgressSection
import com.metrolist.desktop.ui.components.PlayerTrackHeader
import com.metrolist.desktop.ui.components.playerArtworkRatio
import com.metrolist.desktop.ui.components.shouldShowVideoButton
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.cast
import com.metrolist.shared.generated.resources.exit_fullscreen
import com.metrolist.shared.generated.resources.fullscreen
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.mute
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.subtitles
import com.metrolist.shared.generated.resources.video_viewer
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.ui.components.isLikedAsState
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.CursorContextMenuState
import com.metrolist.shared.ui.menu.cursorContextMenu
import com.metrolist.shared.ui.menu.rememberCursorContextMenuState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource

/** The cover with the current track and its controls, beside or below it. */
@Composable
internal fun PlayerStage(
    contentColor: Color,
    panelHidden: Boolean,
    toggleWindowFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val menu = rememberCursorContextMenuState()
    val dialogs = remember { PlayerDialogState() }
    val ratio = playerArtworkRatio(PlayerState.currentTrack)

    BoxWithConstraints(
        modifier.cursorContextMenu(menu).padding(start = 72.dp, end = 40.dp, top = 24.dp, bottom = 24.dp),
        contentAlignment = Alignment.Center,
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
    PlayerDialogs(dialogs)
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
    val track = PlayerState.currentTrack
    Column(Modifier.width(width)) {
        PlayerTrackHeader(
            currentTrack = track,
            textColor = contentColor,
            titleStyle = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold),
            artistStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, lineHeight = 20.sp),
            actions = {
                val liked = track?.let { SongLikeState.isLikedAsState(it.id) } == true
                ToolButton(
                    icon = if (liked) MetrolistIcons.Rounded.Favorite else MetrolistIcons.Rounded.FavoriteBorder,
                    label = stringResource(Res.string.action_like),
                    contentColor = contentColor,
                    active = liked,
                    onClick = { track?.let(PlayerState::toggleLike) },
                )
                PlayerMoreMenu(
                    playerMenu = menu,
                    dialogs = dialogs,
                    content = {
                        ToolButton(
                            icon = MetrolistIcons.Rounded.MoreVert,
                            label = stringResource(Res.string.more_options),
                            contentColor = contentColor,
                            onClick = menu::openAnchored,
                        )
                    },
                )
            },
        )
        Spacer(Modifier.height(16.dp))
        PlayerProgressSection()
        Spacer(Modifier.height(8.dp))
        if (!ListenTogetherState.isListenTogetherGuest()) {
            Transport(contentColor)
            Spacer(Modifier.height(12.dp))
        }
        ToolRow(contentColor, panelHidden, dialogs, toggleWindowFullscreen)
    }
}

@Composable
private fun Transport(contentColor: Color) {
    val isPlaying = PlayerState.isPlaying
    val repeatMode = PlayerState.repeatMode
    val onContent = if (contentColor.luminance() > 0.5f) Color.Black else Color.White
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModeButton(
            icon = MetrolistIcons.Rounded.Shuffle,
            label = stringResource(Res.string.shuffle),
            active = PlayerState.shuffleEnabled,
            contentColor = contentColor,
            onClick = PlayerState::toggleShuffle,
        )
        IconButton(
            onClick = { PlayerState.skipPrevious() },
            enabled = PlayerState.canSkipPrevious,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                MetrolistIcons.Rounded.SkipPrevious,
                stringResource(Res.string.previous),
                Modifier.size(32.dp),
                tint = contentColor,
            )
        }
        Box(
            Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(contentColor)
                .clickable(onClick = PlayerState::togglePlay),
            contentAlignment = Alignment.Center,
        ) {
            if (PlayerState.isPlaybackLoading) {
                CircularProgressIndicator(Modifier.size(26.dp), color = onContent, strokeWidth = 3.dp)
            } else {
                Icon(
                    if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                    stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                    Modifier.size(32.dp),
                    tint = onContent,
                )
            }
        }
        IconButton(onClick = { PlayerState.skipNext() }, modifier = Modifier.size(48.dp)) {
            Icon(MetrolistIcons.Rounded.SkipNext, stringResource(Res.string.next), Modifier.size(32.dp), tint = contentColor)
        }
        ModeButton(
            icon = if (repeatMode == RepeatMode.ONE) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat,
            label = stringResource(Res.string.repeat),
            active = repeatMode != RepeatMode.OFF,
            contentColor = contentColor,
            onClick = PlayerState::cycleRepeatMode,
        )
    }
}

/** A toggle that marks its on state with a dot, so it reads on any background. */
@Composable
private fun ModeButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    contentColor: Color,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
            Icon(icon, label, Modifier.size(22.dp), tint = contentColor.copy(alpha = if (active) 1f else 0.45f))
            if (active) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(contentColor),
                )
            }
        }
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    contentColor: Color,
    onClick: () -> Unit,
    active: Boolean = false,
) {
    IconButton(onClick = onClick) {
        Icon(icon, label, Modifier.size(22.dp), tint = contentColor.copy(alpha = if (active) 1f else 0.7f))
    }
}

@Composable
private fun ToolRow(
    contentColor: Color,
    panelHidden: Boolean,
    dialogs: PlayerDialogState,
    toggleWindowFullscreen: () -> Unit,
) {
    val castConnection =
        remember {
            PlayerState.castManager.state
                .map { it.isConnected }
                .distinctUntilChanged()
        }
    val isCasting by castConnection.collectAsState(PlayerState.castManager.state.value.isConnected)
    val isGuest = ListenTogetherState.isListenTogetherGuest()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        VolumeControl(contentColor)
        Spacer(Modifier.weight(1f))
        if (panelHidden) {
            ToolButton(
                MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                stringResource(Res.string.queue),
                contentColor,
                onClick = UiState::togglePersistentPlayerDrawer,
            )
            ToolButton(
                MetrolistIcons.Outlined.Lyrics,
                stringResource(Res.string.lyrics),
                contentColor,
                onClick = { LyricsState.toggleLyricsDrawer() },
            )
        }
        if (!isGuest && Settings.shared.isPlayerCastButtonVisible) {
            ToolButton(
                MetrolistIcons.Outlined.Cast,
                stringResource(Res.string.cast),
                contentColor,
                active = isCasting,
                onClick = { dialogs.showCast = true },
            )
        }
        if (shouldShowVideoButton() && Settings.shared.showPlayerVideoButton) {
            ToolButton(
                MetrolistIcons.Filled.Movie,
                stringResource(Res.string.video_viewer),
                contentColor,
                onClick = PlayerState::toggleFullscreenVideo,
            )
        }
        if (PlayerState.isVideoActive) {
            ToolButton(
                MetrolistIcons.Default.ClosedCaption,
                stringResource(Res.string.subtitles),
                contentColor,
                active = PlayerState.isSubtitleActive,
                onClick = { PlayerState.isSubtitleActive = !PlayerState.isSubtitleActive },
            )
        }
        val isFullscreen = PlayerState.isFullscreen || UiState.isNativeFullscreen
        ToolButton(
            if (isFullscreen) MetrolistIcons.Outlined.FullscreenExit else MetrolistIcons.Outlined.Fullscreen,
            stringResource(if (isFullscreen) Res.string.exit_fullscreen else Res.string.fullscreen),
            contentColor,
            onClick = toggleWindowFullscreen,
        )
    }
}

@Composable
private fun VolumeControl(contentColor: Color) {
    val volume = PlayerState.volume
    Row(verticalAlignment = Alignment.CenterVertically) {
        ToolButton(
            icon =
                if (volume <= 0f) {
                    MetrolistIcons.AutoMirrored.Filled.VolumeOff
                } else {
                    MetrolistIcons.AutoMirrored.Filled.VolumeUp
                },
            label = stringResource(Res.string.mute),
            contentColor = contentColor,
            onClick = {
                if (PlayerState.volume > 0f) {
                    PlayerState.previousVolume = PlayerState.volume
                    PlayerState.setVolumeLevel(0f)
                } else {
                    PlayerState.setVolumeLevel(PlayerState.previousVolume)
                }
            },
        )
        Box(
            Modifier
                .width(104.dp)
                .height(24.dp)
                .pointerInput(Unit) {
                    detectTapGestures { PlayerState.setVolumeLevel(it.x / size.width) }
                }.pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        PlayerState.setVolumeLevel(change.position.x / size.width)
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(4.dp).background(contentColor.copy(alpha = 0.2f)))
            Box(Modifier.fillMaxWidth(volume.coerceIn(0f, 1f)).height(4.dp).background(contentColor))
        }
    }
}
