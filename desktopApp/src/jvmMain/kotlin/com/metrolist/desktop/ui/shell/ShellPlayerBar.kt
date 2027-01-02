/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.deviceconnect.DesktopDeviceConnect
import com.metrolist.desktop.state.app.UiState
import com.metrolist.desktop.state.playback.ListenTogetherState
import com.metrolist.desktop.state.playback.LyricsState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.LocalFullscreenArtworkTextColor
import com.metrolist.desktop.ui.components.PlayerBarCover
import com.metrolist.desktop.ui.components.PlayerDialogState
import com.metrolist.desktop.ui.components.PlayerDialogs
import com.metrolist.desktop.ui.components.PlayerProgressSection
import com.metrolist.desktop.ui.components.shouldShowVideoButton
import com.metrolist.desktop.ui.player.ModeButton
import com.metrolist.desktop.ui.player.ToolButton
import com.metrolist.desktop.ui.player.TrackHeader
import com.metrolist.desktop.ui.player.Transport
import com.metrolist.desktop.ui.player.VolumeControl
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.cast
import com.metrolist.shared.generated.resources.device_connect_picker_title
import com.metrolist.shared.generated.resources.expand
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.miniplayer
import com.metrolist.shared.generated.resources.mute
import com.metrolist.shared.generated.resources.playback_reconnecting
import com.metrolist.shared.generated.resources.queue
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
import com.metrolist.shared.ui.menu.cursorContextMenu
import com.metrolist.shared.ui.menu.rememberCursorContextMenuState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource

/**
 * The player bar under the app, built from the same parts as the expanded player. Equal sides keep the transport
 * centred, and buttons that do not fit move into the track's menu.
 */
@Composable
internal fun ShellPlayerBar() {
    val colorScheme = MaterialTheme.colorScheme
    val contentColor = colorScheme.onSurface
    val menu = rememberCursorContextMenuState()
    val dialogs = remember { PlayerDialogState() }
    val barWidth =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.width
                .toDp()
        }

    Column(
        Modifier
            .fillMaxWidth()
            .cursorContextMenu(menu)
            .background(shellFrameColor())
            // Anywhere on the bar that is not a control opens the expanded player.
            .clickable(interactionSource = null, indication = null, onClick = PlayerState::enterExpanded),
    ) {
        if (barWidth < BarCompactWidth) {
            CompactBar(contentColor, barWidth, menu, dialogs)
        } else {
            WideBar(contentColor, barWidth, menu, dialogs)
        }
    }
    PlayerDialogs(dialogs)
}

@Composable
private fun WideBar(
    contentColor: Color,
    barWidth: Dp,
    menu: CursorContextMenuState,
    dialogs: PlayerDialogState,
) {
    val slots = barSlots(barWidth)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = BarPadding, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(BarGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackInfo(
            contentColor = contentColor,
            menu = menu,
            dialogs = dialogs,
            coverSize = 56.dp,
            showLike = slots.like,
            overflow = overflowActions(dialogs, shown = slots.items, withModes = false, withLike = !slots.like),
            modifier = Modifier.weight(1f),
        )
        Column(Modifier.width(barCentreWidth(barWidth)), horizontalAlignment = Alignment.CenterHorizontally) {
            if (!ListenTogetherState.isListenTogetherGuest()) Transport(contentColor, playSize = 40.dp)
            Progress()
        }
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (BarItem.DEVICES in slots.items) DevicesButton(contentColor)
            if (BarItem.MINIPLAYER in slots.items) {
                ToolButton(
                    icon = MetrolistIcons.Default.PictureInPicture,
                    label = stringResource(Res.string.miniplayer),
                    contentColor = contentColor,
                    active = PlayerState.showMiniplayer,
                    onClick = { PlayerState.showMiniplayer = !PlayerState.showMiniplayer },
                )
            }
            if (BarItem.LYRICS in slots.items) LyricsButton(contentColor)
            if (BarItem.QUEUE in slots.items) QueueButton(contentColor)
            if (BarItem.VOLUME in slots.items) {
                if (slots.volumeSlider) {
                    VolumeControl(contentColor, Modifier.widthIn(max = 148.dp).weight(1f, fill = false))
                } else {
                    VolumeControl(contentColor, showSlider = false)
                }
            }
            if (BarItem.EXPAND in slots.items) {
                ToolButton(
                    icon = MetrolistIcons.Outlined.KeyboardArrowUp,
                    label = stringResource(Res.string.expand),
                    contentColor = contentColor,
                    onClick = { PlayerState.enterExpanded() },
                )
            }
        }
    }
}

/**
 * Progress over one row. With room for it the transport sits in the middle between two equal sides, as in the wide
 * bar. A narrower window gives that room to the title.
 */
@Composable
private fun CompactBar(
    contentColor: Color,
    barWidth: Dp,
    menu: CursorContextMenuState,
    dialogs: PlayerDialogState,
) {
    val centred = barWidth >= BarCentredMinWidth
    val showLike = !centred || compactSideWidth(barWidth) >= LikeMinSideWidth
    val shown = if (centred) setOf(BarItem.QUEUE, BarItem.LYRICS) else setOf(BarItem.QUEUE)
    val isGuest = ListenTogetherState.isListenTogetherGuest()
    val showModes = centred && !isGuest && compactSideWidth(barWidth) >= CompactModesMinSideWidth

    Column(Modifier.fillMaxWidth().padding(horizontal = BarPadding, vertical = 4.dp)) {
        Progress()
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrackInfo(
                contentColor = contentColor,
                menu = menu,
                dialogs = dialogs,
                coverSize = 48.dp,
                showLike = showLike,
                overflow = overflowActions(dialogs, shown = shown, withModes = !showModes, withLike = !showLike),
                modifier = Modifier.weight(1f),
            )
            if (!isGuest) {
                Spacer(Modifier.width(8.dp))
                Transport(contentColor, playSize = 40.dp, showModes = false, modifier = Modifier)
                Spacer(Modifier.width(8.dp))
            }
            Row(
                if (centred) Modifier.weight(1f) else Modifier,
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showModes) ModeButtons(contentColor)
                if (BarItem.LYRICS in shown) LyricsButton(contentColor)
                QueueButton(contentColor)
            }
        }
    }
}

@Composable
private fun TrackInfo(
    contentColor: Color,
    menu: CursorContextMenuState,
    dialogs: PlayerDialogState,
    coverSize: Dp,
    showLike: Boolean,
    overflow: List<PlayerMenuAction>,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        PlayerBarCover(coverSize)
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f, fill = false).widthIn(max = 340.dp)) {
            TrackHeader(
                contentColor = contentColor,
                menu = menu,
                dialogs = dialogs,
                titleStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                artistStyle = MaterialTheme.typography.bodySmall,
                showLike = showLike,
                hugText = true,
                overflowActions = overflow,
            )
        }
    }
}

@Composable
private fun Progress() {
    // The shared progress row assumes a dark backdrop for its times, which would vanish on a light theme.
    CompositionLocalProvider(LocalFullscreenArtworkTextColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
        PlayerProgressSection(timeStyle = MaterialTheme.typography.labelSmall, inlineTimes = true)
    }
    if (PlayerState.isReconnecting) {
        Text(
            stringResource(Res.string.playback_reconnecting),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ModeButtons(contentColor: Color) {
    val repeatMode = PlayerState.repeatMode
    ModeButton(
        icon = MetrolistIcons.Rounded.Shuffle,
        label = stringResource(Res.string.shuffle),
        active = PlayerState.shuffleEnabled,
        contentColor = contentColor,
        onClick = PlayerState::toggleShuffle,
    )
    ModeButton(
        icon = if (repeatMode == RepeatMode.ONE) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat,
        label = stringResource(Res.string.repeat),
        active = repeatMode != RepeatMode.OFF,
        contentColor = contentColor,
        onClick = PlayerState::cycleRepeatMode,
    )
}

@Composable
private fun LyricsButton(contentColor: Color) {
    ToolButton(
        icon = MetrolistIcons.Outlined.Lyrics,
        label = stringResource(Res.string.lyrics),
        contentColor = contentColor,
        active = UiState.showLyricsDrawer,
        onClick = { LyricsState.toggleLyricsDrawer() },
    )
}

@Composable
private fun QueueButton(contentColor: Color) {
    ToolButton(
        icon = MetrolistIcons.AutoMirrored.Rounded.QueueMusic,
        label = stringResource(Res.string.queue),
        contentColor = contentColor,
        active = UiState.showPersistentPlayerDrawer,
        onClick = UiState::togglePersistentPlayerDrawer,
    )
}

@Composable
private fun DevicesButton(contentColor: Color) {
    val remote by DesktopDeviceConnect.manager.remote.state
        .collectAsState()
    ToolButton(
        icon = MetrolistIcons.Outlined.Devices,
        label = stringResource(Res.string.device_connect_picker_title),
        contentColor = contentColor,
        active = UiState.showDeviceConnectPanel || remote.sessionId != null,
        onClick = UiState::toggleDeviceConnectPanel,
    )
}

/** What the bar has no room for, plus cast, video and subtitles, which never get a button of their own here. */
@Composable
private fun overflowActions(
    dialogs: PlayerDialogState,
    shown: Set<BarItem>,
    withModes: Boolean,
    withLike: Boolean,
): List<PlayerMenuAction> {
    val isGuest = ListenTogetherState.isListenTogetherGuest()
    val castConnection =
        remember {
            PlayerState.castManager.state
                .map { it.isConnected }
                .distinctUntilChanged()
        }
    val isCasting by castConnection.collectAsState(PlayerState.castManager.state.value.isConnected)
    val shuffle = stringResource(Res.string.shuffle)
    val repeat = stringResource(Res.string.repeat)
    val lyrics = stringResource(Res.string.lyrics)
    val queue = stringResource(Res.string.queue)
    val mute = stringResource(Res.string.mute)
    val expand = stringResource(Res.string.expand)
    val miniplayer = stringResource(Res.string.miniplayer)
    val devices = stringResource(Res.string.device_connect_picker_title)
    val cast = stringResource(Res.string.cast)
    val video = stringResource(Res.string.video_viewer)
    val subtitles = stringResource(Res.string.subtitles)
    val like = stringResource(Res.string.action_like)
    val track = PlayerState.currentTrack
    val liked = track?.let { SongLikeState.isLikedAsState(it.id) } == true

    return buildList {
        if (withLike && track != null) {
            add(
                PlayerMenuAction(
                    icon = if (liked) MetrolistIcons.Rounded.Favorite else MetrolistIcons.Rounded.FavoriteBorder,
                    title = like,
                    selected = liked,
                    onClick = { PlayerState.toggleLike(track) },
                ),
            )
        }
        if (withModes && !isGuest) {
            add(
                PlayerMenuAction(
                    icon = MetrolistIcons.Rounded.Shuffle,
                    title = shuffle,
                    selected = PlayerState.shuffleEnabled,
                    onClick = PlayerState::toggleShuffle,
                ),
            )
            val repeatMode = PlayerState.repeatMode
            add(
                PlayerMenuAction(
                    icon = if (repeatMode == RepeatMode.ONE) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat,
                    title = repeat,
                    selected = repeatMode != RepeatMode.OFF,
                    onClick = PlayerState::cycleRepeatMode,
                ),
            )
        }
        if (BarItem.QUEUE !in shown) {
            add(PlayerMenuAction(MetrolistIcons.AutoMirrored.Rounded.QueueMusic, queue) { UiState.togglePersistentPlayerDrawer() })
        }
        if (BarItem.LYRICS !in shown) {
            add(PlayerMenuAction(MetrolistIcons.Outlined.Lyrics, lyrics) { LyricsState.toggleLyricsDrawer() })
        }
        if (BarItem.VOLUME !in shown) {
            add(
                PlayerMenuAction(
                    icon = MetrolistIcons.AutoMirrored.Filled.VolumeOff,
                    title = mute,
                    selected = PlayerState.volume <= 0f,
                    onClick = {
                        if (PlayerState.volume > 0f) {
                            PlayerState.previousVolume = PlayerState.volume
                            PlayerState.setVolumeLevel(0f)
                        } else {
                            PlayerState.setVolumeLevel(PlayerState.previousVolume)
                        }
                    },
                ),
            )
        }
        if (BarItem.EXPAND !in shown) {
            add(PlayerMenuAction(MetrolistIcons.Outlined.KeyboardArrowUp, expand) { PlayerState.enterExpanded() })
        }
        if (BarItem.MINIPLAYER !in shown) {
            add(
                PlayerMenuAction(MetrolistIcons.Default.PictureInPicture, miniplayer) {
                    PlayerState.showMiniplayer = !PlayerState.showMiniplayer
                },
            )
        }
        if (BarItem.DEVICES !in shown) {
            add(PlayerMenuAction(MetrolistIcons.Outlined.Devices, devices) { UiState.toggleDeviceConnectPanel() })
        }
        if (!isGuest && Settings.shared.isPlayerCastButtonVisible) {
            add(
                PlayerMenuAction(
                    icon = MetrolistIcons.Outlined.Cast,
                    title = cast,
                    selected = isCasting,
                    onClick = { dialogs.showCast = true },
                ),
            )
        }
        if (shouldShowVideoButton() && Settings.shared.showPlayerVideoButton) {
            add(PlayerMenuAction(MetrolistIcons.Filled.Movie, video) { PlayerState.requestVideoMode() })
        }
        if (PlayerState.isVideoActive) {
            add(
                PlayerMenuAction(
                    icon = MetrolistIcons.Default.ClosedCaption,
                    title = subtitles,
                    selected = PlayerState.isSubtitleActive,
                    onClick = { PlayerState.isSubtitleActive = !PlayerState.isSubtitleActive },
                ),
            )
        }
    }
}
