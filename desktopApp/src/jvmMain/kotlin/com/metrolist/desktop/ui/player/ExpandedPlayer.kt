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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
import com.metrolist.shared.generated.resources.playback_reconnecting
import com.metrolist.shared.settings.PlayerBackgroundStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.PlayerControlColors
import com.metrolist.shared.ui.components.lyrics.LyricsContrastScrim
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.rememberCursorContextMenuState
import com.metrolist.shared.ui.theme.getGradientColors
import com.metrolist.shared.utils.OsUtil
import org.jetbrains.compose.resources.stringResource

/** The expanded player of the desktop layout: a large cover, queue or lyrics docked on the right, and the controls. */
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
    LaunchedEffect(PlayerState.isExpanded) {
        if (PlayerState.isExpanded) focusRequester.requestFocus()
    }
    DisposableEffect(PlayerState.isExpanded) {
        if (PlayerState.isExpanded) ExpandedPlayerPanels.take()
        onDispose { ExpandedPlayerPanels.release() }
    }

    val liveTab =
        when {
            UiState.showLyricsDrawer -> SidePanelTab.LYRICS
            UiState.showPersistentPlayerDrawer -> SidePanelTab.QUEUE
            else -> SidePanelTab.HIDDEN
        }
    // The flags go back to the layout under the player while it fades out, so the last tab is held until then.
    val heldTab = remember { arrayOf(if (UiState.showLyricsDrawer) SidePanelTab.LYRICS else SidePanelTab.QUEUE) }
    if (PlayerState.isExpanded && ExpandedPlayerPanels.coversApp) heldTab[0] = liveTab
    val tab = heldTab[0]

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

        PlayerControlColors(darkBackdrop = contentColor.luminance() > 0.5f) {
            BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(expandedPlayerCaptionInsets())) {
                val windowWidth = maxWidth
                val panelWidth = sidePanelWidth(tab, windowWidth)
                val controlsInBar = Settings.shared.desktopPlayerBottomBar
                val panelHidden = tab == SidePanelTab.HIDDEN
                val hairline = contentColor.copy(alpha = 0.08f)
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        PlayerStage(
                            contentColor = contentColor,
                            controlsInBar = controlsInBar,
                            panelHidden = panelHidden,
                            menu = menu,
                            dialogs = dialogs,
                            toggleWindowFullscreen = toggleWindowFullscreen,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        if (!panelHidden) {
                            Box(Modifier.width(1.dp).fillMaxHeight().background(hairline))
                            SidePanel(tab, contentColor, Modifier.width(panelWidth).fillMaxHeight())
                        }
                    }
                    if (controlsInBar) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(hairline))
                        PlayerBar(contentColor, windowWidth, panelHidden, menu, dialogs, toggleWindowFullscreen)
                    }
                }
                if (!OsUtil.isWindows) {
                    IconButton(
                        onClick = PlayerState::exitExpanded,
                        modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
                    ) {
                        Icon(
                            MetrolistIcons.Rounded.KeyboardArrowDown,
                            stringResource(Res.string.close_fullscreen_player),
                            tint = contentColor.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }
        PlayerDialogs(dialogs)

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
