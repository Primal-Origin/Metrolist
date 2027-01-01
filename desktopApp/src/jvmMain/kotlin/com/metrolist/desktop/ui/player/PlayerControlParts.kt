package com.metrolist.desktop.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.app.UiState
import com.metrolist.desktop.state.playback.ListenTogetherState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.PlayerDialogState
import com.metrolist.desktop.ui.components.PlayerMoreMenu
import com.metrolist.desktop.ui.components.PlayerTrackHeader
import com.metrolist.desktop.ui.components.shouldShowVideoButton
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.cast
import com.metrolist.shared.generated.resources.exit_fullscreen
import com.metrolist.shared.generated.resources.fullscreen
import com.metrolist.shared.generated.resources.loading
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.mute
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.subtitles
import com.metrolist.shared.generated.resources.video_viewer
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.isLikedAsState
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.CursorContextMenuState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource

/** Title and artists with the like and more buttons. [centred] puts one button on each side of the text. */
@Composable
internal fun TrackHeader(
    contentColor: Color,
    menu: CursorContextMenuState,
    dialogs: PlayerDialogState,
    titleStyle: TextStyle,
    artistStyle: TextStyle,
    centred: Boolean = false,
    overflowActions: List<PlayerMenuAction> = emptyList(),
    showLike: Boolean = true,
    hugText: Boolean = false,
) {
    val track = PlayerState.currentTrack
    val like: @Composable () -> Unit = {
        val liked = track?.let { SongLikeState.isLikedAsState(it.id) } == true
        ToolButton(
            icon = if (liked) MetrolistIcons.Rounded.Favorite else MetrolistIcons.Rounded.FavoriteBorder,
            label = stringResource(Res.string.action_like),
            contentColor = contentColor,
            active = liked,
            onClick = { track?.let(PlayerState::toggleLike) },
        )
    }
    PlayerTrackHeader(
        hugText = hugText,
        currentTrack = track,
        textColor = contentColor,
        titleStyle = titleStyle,
        artistStyle = artistStyle,
        leading = like.takeIf { centred },
        actions = {
            if (!centred && showLike) like()
            PlayerMoreMenu(
                playerMenu = menu,
                dialogs = dialogs,
                overflowActions = overflowActions,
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
}

private const val LOADER_SHARE = 0.62f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun Transport(
    contentColor: Color,
    playSize: Dp,
    showModes: Boolean = true,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val isPlaying = PlayerState.isPlaying
    val repeatMode = PlayerState.repeatMode
    val onContent = if (contentColor.luminance() > 0.5f) Color.Black else Color.White
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (showModes) 16.dp else 0.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showModes) {
            ModeButton(
                icon = MetrolistIcons.Rounded.Shuffle,
                label = stringResource(Res.string.shuffle),
                active = PlayerState.shuffleEnabled,
                contentColor = contentColor,
                onClick = PlayerState::toggleShuffle,
            )
        }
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
                .size(playSize)
                .clip(CircleShape)
                .background(contentColor)
                .clickable(onClick = PlayerState::togglePlay),
            contentAlignment = Alignment.Center,
        ) {
            if (PlayerState.isPlaybackLoading) {
                val loading = stringResource(Res.string.loading)
                LoadingIndicator(
                    modifier = Modifier.size(playSize * LOADER_SHARE).semantics { contentDescription = loading },
                    color = onContent,
                )
            } else {
                Icon(
                    if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                    stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                    Modifier.size(playSize * 0.54f),
                    tint = onContent,
                )
            }
        }
        IconButton(onClick = { PlayerState.skipNext() }, modifier = Modifier.size(48.dp)) {
            Icon(MetrolistIcons.Rounded.SkipNext, stringResource(Res.string.next), Modifier.size(32.dp), tint = contentColor)
        }
        if (showModes) {
            ModeButton(
                icon = if (repeatMode == RepeatMode.ONE) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat,
                label = stringResource(Res.string.repeat),
                active = repeatMode != RepeatMode.OFF,
                contentColor = contentColor,
                onClick = PlayerState::cycleRepeatMode,
            )
        }
    }
}

/** A toggle that marks its on state with a dot, so it reads on any background. */
@Composable
internal fun ModeButton(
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
internal fun ToolButton(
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

/** Cast, video and subtitle buttons, each only when it applies. */
@Composable
internal fun PlayerTools(
    contentColor: Color,
    dialogs: PlayerDialogState,
) {
    val castConnection =
        remember {
            PlayerState.castManager.state
                .map { it.isConnected }
                .distinctUntilChanged()
        }
    val isCasting by castConnection.collectAsState(PlayerState.castManager.state.value.isConnected)
    val isGuest = ListenTogetherState.isListenTogetherGuest()
    Row(verticalAlignment = Alignment.CenterVertically) {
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
    }
}

@Composable
internal fun FullscreenButton(
    contentColor: Color,
    onClick: () -> Unit,
) {
    val isFullscreen = PlayerState.isFullscreen || UiState.isNativeFullscreen
    ToolButton(
        if (isFullscreen) MetrolistIcons.Outlined.FullscreenExit else MetrolistIcons.Outlined.Fullscreen,
        stringResource(if (isFullscreen) Res.string.exit_fullscreen else Res.string.fullscreen),
        contentColor,
        onClick = onClick,
    )
}

/** A button placed in a corner of the player. */
@Composable
internal fun CornerButton(
    icon: ImageVector,
    label: String,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier.padding(16.dp)) {
        Icon(icon, label, tint = contentColor.copy(alpha = 0.8f))
    }
}

@Composable
internal fun VolumeControl(
    contentColor: Color,
    modifier: Modifier = Modifier,
    showSlider: Boolean = true,
) {
    val volume = PlayerState.volume
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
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
        if (!showSlider) return@Row
        Box(
            Modifier
                .widthIn(max = 104.dp)
                .fillMaxWidth()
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
