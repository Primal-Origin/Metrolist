package com.metrolist.desktop.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.desktop.state.playback.ListenTogetherState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.PlayerDialogState
import com.metrolist.desktop.ui.components.PlayerProgressSection
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.close_fullscreen_player
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.CursorContextMenuState
import com.metrolist.shared.ui.menu.cursorContextMenu
import com.metrolist.shared.utils.OsUtil
import org.jetbrains.compose.resources.stringResource

/** One centred column for tiled and portrait windows: the cover or the panel, with the controls below. */
@Composable
internal fun CompactPlayer(
    contentColor: Color,
    tab: SidePanelTab,
    menu: CursorContextMenuState,
    dialogs: PlayerDialogState,
) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (tab == SidePanelTab.HIDDEN) {
                CoverArea(
                    contentColor,
                    Modifier
                        .fillMaxSize()
                        .cursorContextMenu(menu)
                        .clickable(interactionSource = null, indication = null, onClick = PlayerState::exitExpanded)
                        .padding(start = 32.dp, end = 32.dp, top = 56.dp, bottom = 16.dp),
                )
            } else {
                SidePanel(tab, contentColor, Modifier.fillMaxSize(), centred = true)
            }
            if (!OsUtil.isWindows) {
                CornerButton(
                    icon = MetrolistIcons.Rounded.KeyboardArrowDown,
                    label = stringResource(Res.string.close_fullscreen_player),
                    contentColor = contentColor,
                    onClick = PlayerState::exitExpanded,
                    modifier = Modifier.align(Alignment.TopStart),
                )
            }
        }
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TrackHeader(
                contentColor = contentColor,
                menu = menu,
                dialogs = dialogs,
                titleStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                artistStyle = MaterialTheme.typography.bodyMedium,
                centred = true,
            )
            Spacer(Modifier.height(8.dp))
            PlayerProgressSection()
            if (!ListenTogetherState.isListenTogetherGuest()) Transport(contentColor, playSize = 56.dp)
            // No spacing: the tools row is often empty, and a gap before it would push the buttons off centre.
            Row(verticalAlignment = Alignment.CenterVertically) {
                PanelChoice(SidePanelTab.LYRICS, tab, contentColor)
                PanelChoice(SidePanelTab.QUEUE, tab, contentColor)
                PlayerTools(contentColor, dialogs)
            }
        }
    }
}

/** Shows its panel over the cover, or goes back to the cover when that panel is already open. */
@Composable
private fun PanelChoice(
    choice: SidePanelTab,
    current: SidePanelTab,
    contentColor: Color,
) {
    val isLyrics = choice == SidePanelTab.LYRICS
    ToolButton(
        icon = if (isLyrics) MetrolistIcons.Outlined.Lyrics else MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
        label = stringResource(if (isLyrics) Res.string.lyrics else Res.string.queue),
        contentColor = contentColor,
        active = current == choice,
        onClick = { if (current == choice) ExpandedPlayerPanels.close() else ExpandedPlayerPanels.open(choice) },
    )
}
