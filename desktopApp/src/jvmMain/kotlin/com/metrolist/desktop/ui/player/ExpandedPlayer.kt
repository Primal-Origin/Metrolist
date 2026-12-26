package com.metrolist.desktop.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.app.UiState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.FullscreenBackdropLayer
import com.metrolist.desktop.ui.components.PlayerDialogState
import com.metrolist.desktop.ui.components.PlayerDialogs
import com.metrolist.desktop.ui.components.expandedPlayerCaptionInsets
import com.metrolist.desktop.ui.components.playerContentColor
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.close_fullscreen_player
import com.metrolist.shared.generated.resources.desktop_player_show_panel
import com.metrolist.shared.generated.resources.playback_reconnecting
import com.metrolist.shared.settings.PlayerBackgroundStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.PlayerControlColors
import com.metrolist.shared.ui.components.lyrics.LyricsContrastScrim
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.CursorContextMenuState
import com.metrolist.shared.ui.menu.LocalCompactContextMenu
import com.metrolist.shared.ui.menu.rememberCursorContextMenuState
import com.metrolist.shared.ui.theme.getGradientColors
import com.metrolist.shared.utils.OsUtil
import org.jetbrains.compose.resources.stringResource

/** The expanded player of the desktop layout: a large cover, queue or lyrics docked beside it, and the controls. */
@Composable
internal fun DesktopExpandedPlayer(
    seedColor: Color,
    toggleWindowFullscreen: () -> Unit,
    onBackgroundFocusChanged: (Boolean) -> Unit,
) {
    val style = Settings.shared.playerBackgroundStyle
    val focusRequester = remember { FocusRequester() }
    val menu = rememberCursorContextMenuState()
    val dialogs = remember { PlayerDialogState() }
    val windowSize = LocalWindowInfo.current.containerSize
    val windowWidthDp = with(LocalDensity.current) { windowSize.width.toDp() }
    val compact = windowSize.height > windowSize.width || windowWidthDp < WideLayoutMinWidth
    // A compact window starts on the cover, because the panel would take its place.
    val startOpen = !compact && Settings.shared.desktopPlayerPanelOpen

    LaunchedEffect(PlayerState.isExpanded) {
        if (PlayerState.isExpanded) focusRequester.requestFocus()
    }
    DisposableEffect(PlayerState.isExpanded) {
        if (PlayerState.isExpanded) ExpandedPlayerPanels.take(openQueue = startOpen)
        onDispose { ExpandedPlayerPanels.release() }
    }

    val liveTab =
        when {
            UiState.showLyricsDrawer -> SidePanelTab.LYRICS
            UiState.showPersistentPlayerDrawer -> SidePanelTab.QUEUE
            else -> SidePanelTab.HIDDEN
        }
    // The flags go back to the layout under the player while it fades out, so the last tab is held until then.
    val heldTab =
        remember {
            arrayOf(
                when {
                    !startOpen -> SidePanelTab.HIDDEN
                    UiState.showLyricsDrawer -> SidePanelTab.LYRICS
                    else -> SidePanelTab.QUEUE
                },
            )
        }
    val owned = PlayerState.isExpanded && ExpandedPlayerPanels.coversApp
    if (owned) heldTab[0] = liveTab
    val tab = heldTab[0]
    var lastOpenTab by remember { mutableStateOf(SidePanelTab.QUEUE) }

    // Tiling the window hides the panel. Widening it again brings the panel back if it was open.
    var wasCompact by remember { mutableStateOf(compact) }
    LaunchedEffect(compact) {
        if (compact == wasCompact) return@LaunchedEffect
        wasCompact = compact
        if (compact) {
            ExpandedPlayerPanels.close()
        } else if (Settings.shared.desktopPlayerPanelOpen) {
            ExpandedPlayerPanels.open(lastOpenTab)
        }
    }
    LaunchedEffect(liveTab, owned, compact) {
        if (!owned) return@LaunchedEffect
        if (liveTab != SidePanelTab.HIDDEN) lastOpenTab = liveTab
        if (!compact) Settings.shared.desktopPlayerPanelOpen = liveTab != SidePanelTab.HIDDEN
    }

    val colorScheme = MaterialTheme.colorScheme
    val contentColor = playerContentColor()
    val isSolid = style == PlayerBackgroundStyle.SOLID
    val background = if (isSolid) colorScheme.surfaceContainer else Color.Black

    Box(
        Modifier
            .fillMaxSize()
            .background(background)
            .focusRequester(focusRequester)
            .onFocusChanged { onBackgroundFocusChanged(it.isFocused) }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
    ) {
        FullscreenBackdropLayer(playerBackgroundStyle = style, seedColor = seedColor)
        if (!isSolid) {
            val hasArtwork =
                style == PlayerBackgroundStyle.BLURRED_ARTWORK || style == PlayerBackgroundStyle.LIQUID
            LyricsContrastScrim(
                backgroundColors =
                    when (style) {
                        PlayerBackgroundStyle.BLURRED_ARTWORK -> listOf(colorScheme.surfaceContainerHigh)
                        PlayerBackgroundStyle.LIQUID -> listOf(background)
                        else -> getGradientColors(seedColor)
                    },
                artworkUrl = PlayerState.currentArtworkUrl.takeIf { hasArtwork },
                artworkScrimAlpha = 0.5f,
                artworkSaturation = 1.25f,
                isLiquid = style == PlayerBackgroundStyle.LIQUID,
                visible = tab == SidePanelTab.LYRICS,
                foregroundColor = contentColor,
            )
        }

        CompositionLocalProvider(LocalCompactContextMenu provides true) {
            PlayerControlColors(darkBackdrop = contentColor.luminance() > 0.5f) {
                BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(expandedPlayerCaptionInsets())) {
                    val togglePanel = {
                        if (tab == SidePanelTab.HIDDEN) {
                            ExpandedPlayerPanels.open(lastOpenTab)
                        } else {
                            ExpandedPlayerPanels.close()
                        }
                    }
                    if (compact) {
                        CompactPlayer(contentColor, tab, menu, dialogs)
                    } else {
                        WidePlayer(maxWidth, contentColor, tab, togglePanel, menu, dialogs, toggleWindowFullscreen)
                    }
                }
            }
            PlayerDialogs(dialogs)
        }

        if (PlayerState.isReconnecting) {
            Text(
                stringResource(Res.string.playback_reconnecting),
                color = contentColor,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.align(Alignment.TopCenter).padding(8.dp),
            )
        }
    }
}

/** The panel runs the full height on its side, so the bottom bar stays centred under the cover. */
@Composable
private fun WidePlayer(
    windowWidth: Dp,
    contentColor: Color,
    tab: SidePanelTab,
    togglePanel: () -> Unit,
    menu: CursorContextMenuState,
    dialogs: PlayerDialogState,
    toggleWindowFullscreen: () -> Unit,
) {
    val panelOpen = tab != SidePanelTab.HIDDEN
    val panelOnLeft = Settings.shared.desktopPlayerPanelLeft
    val panelWidth = sidePanelWidth(windowWidth)
    val stageWidth = if (panelOpen) windowWidth - panelWidth else windowWidth
    val controlsInBar = Settings.shared.desktopPlayerBottomBar
    val hairline = contentColor.copy(alpha = 0.08f)
    val panel: @Composable () -> Unit = {
        SidePanel(tab, contentColor, Modifier.width(panelWidth).fillMaxHeight())
    }
    val divider: @Composable () -> Unit = {
        Box(Modifier.width(1.dp).fillMaxHeight().background(hairline))
    }

    Row(Modifier.fillMaxSize()) {
        if (panelOpen && panelOnLeft) {
            panel()
            divider()
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                PlayerStage(
                    contentColor = contentColor,
                    controlsInBar = controlsInBar,
                    panelOpen = panelOpen,
                    menu = menu,
                    dialogs = dialogs,
                    modifier = Modifier.fillMaxSize(),
                )
                // Close sits away from the panel, and the button that brings the panel back sits on its side.
                if (!OsUtil.isWindows) {
                    CornerButton(
                        icon = MetrolistIcons.Rounded.KeyboardArrowDown,
                        label = stringResource(Res.string.close_fullscreen_player),
                        contentColor = contentColor,
                        onClick = PlayerState::exitExpanded,
                        modifier = Modifier.align(if (panelOnLeft) Alignment.TopEnd else Alignment.TopStart),
                    )
                }
                if (!controlsInBar && !panelOpen) {
                    CornerButton(
                        icon = MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                        label = stringResource(Res.string.desktop_player_show_panel),
                        contentColor = contentColor,
                        onClick = togglePanel,
                        modifier = Modifier.align(if (panelOnLeft) Alignment.TopStart else Alignment.TopEnd),
                    )
                }
            }
            if (controlsInBar) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(hairline))
                PlayerBar(contentColor, stageWidth, panelOpen, togglePanel, menu, dialogs, toggleWindowFullscreen)
            }
        }
        if (panelOpen && !panelOnLeft) {
            divider()
            panel()
        }
    }
}
