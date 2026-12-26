package com.metrolist.desktop.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.desktop.state.playback.ListenTogetherState
import com.metrolist.desktop.ui.components.PlayerDialogState
import com.metrolist.desktop.ui.components.PlayerProgressSection
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.desktop_player_hide_panel
import com.metrolist.shared.generated.resources.desktop_player_show_panel
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.CursorContextMenuState
import org.jetbrains.compose.resources.stringResource

/** The track on the left, transport and progress in the middle, volume and tools on the right. */
@Composable
internal fun PlayerBar(
    contentColor: Color,
    barWidth: Dp,
    panelOpen: Boolean,
    togglePanel: () -> Unit,
    menu: CursorContextMenuState,
    dialogs: PlayerDialogState,
    toggleWindowFullscreen: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Equal weights on both sides keep the transport in the true centre of the window.
        Box(Modifier.weight(1f)) {
            Box(Modifier.widthIn(max = 360.dp)) {
                TrackHeader(
                    contentColor = contentColor,
                    menu = menu,
                    dialogs = dialogs,
                    titleStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
                    artistStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                )
            }
        }
        Column(Modifier.width(barControlsWidth(barWidth)), horizontalAlignment = Alignment.CenterHorizontally) {
            if (!ListenTogetherState.isListenTogetherGuest()) Transport(contentColor, playSize = 46.dp)
            PlayerProgressSection(timeStyle = MaterialTheme.typography.bodySmall, inlineTimes = true)
        }
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolButton(
                icon = MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                label = stringResource(if (panelOpen) Res.string.desktop_player_hide_panel else Res.string.desktop_player_show_panel),
                contentColor = contentColor,
                active = panelOpen,
                onClick = togglePanel,
            )
            VolumeControl(contentColor, Modifier.weight(1f, fill = false))
            PlayerTools(contentColor, dialogs)
            FullscreenButton(contentColor, toggleWindowFullscreen)
        }
    }
}
