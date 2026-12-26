package com.metrolist.desktop.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.playback.ListenTogetherState
import com.metrolist.desktop.ui.components.LyricsSection
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.desktop_player_hide_panel
import com.metrolist.shared.generated.resources.lock_queue
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.unlock_queue
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

/** The column docked beside the cover. It draws no surface of its own, so it shares the player's background. */
@Composable
internal fun SidePanel(
    tab: SidePanelTab,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PanelTab(stringResource(Res.string.queue), tab == SidePanelTab.QUEUE, contentColor) {
                ExpandedPlayerPanels.open(SidePanelTab.QUEUE)
            }
            Spacer(Modifier.width(24.dp))
            PanelTab(stringResource(Res.string.lyrics), tab == SidePanelTab.LYRICS, contentColor) {
                ExpandedPlayerPanels.open(SidePanelTab.LYRICS)
            }
            Spacer(Modifier.weight(1f))
            val showLock = tab == SidePanelTab.QUEUE && !ListenTogetherState.isListenTogetherGuest()
            if (showLock) {
                val locked = Settings.shared.isQueueLocked
                IconButton(onClick = { Settings.shared.isQueueLocked = !locked }) {
                    Icon(
                        if (locked) MetrolistIcons.Rounded.Lock else MetrolistIcons.Rounded.LockOpen,
                        stringResource(if (locked) Res.string.unlock_queue else Res.string.lock_queue),
                        tint = contentColor.copy(alpha = 0.7f),
                    )
                }
            }
            IconButton(onClick = ExpandedPlayerPanels::close) {
                Icon(
                    MetrolistIcons.Default.Close,
                    stringResource(Res.string.desktop_player_hide_panel),
                    tint = contentColor.copy(alpha = 0.7f),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (tab == SidePanelTab.LYRICS) {
                // Smaller than the full screen lyrics, so several lines stay in view beside the cover.
                LyricsSection(
                    textSizeMultiplier = 0.65f,
                    textPosition = "LEFT",
                    allowProgressiveBlur = false,
                    // The current line sits in the upper part, leaving room to read what comes next.
                    anchorRatio = 0.25f,
                )
            } else {
                QueuePanel(contentColor)
            }
        }
    }
}

@Composable
private fun PanelTab(
    title: String,
    selected: Boolean,
    contentColor: Color,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .width(IntrinsicSize.Max)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = contentColor.copy(alpha = if (selected) 1f else 0.5f),
            maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(2.dp).background(if (selected) contentColor else Color.Transparent))
    }
}
