package com.metrolist.desktop.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.unit.Dp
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

/**
 * The column docked beside the cover, or filling a narrow window when [centred]. It draws no surface of its own,
 * so it shares the player's background.
 */
@Composable
internal fun SidePanel(
    tab: SidePanelTab,
    contentColor: Color,
    modifier: Modifier = Modifier,
    centred: Boolean = false,
    mirrored: Boolean = false,
    visible: Boolean = true,
    tabSpacing: Dp = 24.dp,
    actions: @Composable () -> Unit = {},
) {
    Column(modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
        PanelHeader(tab, contentColor, centred, mirrored, tabSpacing, actions)
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (tab == SidePanelTab.LYRICS) {
                // Smaller than the full screen lyrics, so several lines stay in view.
                LyricsSection(
                    textSizeMultiplier = 0.65f,
                    textPosition = if (centred) "CENTER" else "LEFT",
                    allowProgressiveBlur = false,
                    // The current line sits in the upper part, leaving room to read what comes next.
                    anchorRatio = 0.25f,
                    textColor = contentColor,
                    visible = visible,
                )
            } else {
                QueuePanel(contentColor, centred)
            }
        }
    }
}

/**
 * The tabs and the close button, which stays on the outer edge of the window: on the right, or on the left when
 * [mirrored]. A [centred] header holds its lock in the queue summary, to keep the tabs in the middle.
 */
@Composable
private fun PanelHeader(
    tab: SidePanelTab,
    contentColor: Color,
    centred: Boolean,
    mirrored: Boolean,
    tabSpacing: Dp,
    actions: @Composable () -> Unit,
) {
    val tabs: @Composable () -> Unit = {
        // A narrow docked panel closes the tabs up to keep its buttons on screen.
        Row(Modifier.padding(horizontal = tabSpacing - 16.dp), horizontalArrangement = Arrangement.spacedBy(tabSpacing)) {
            PanelTab(stringResource(Res.string.queue), tab == SidePanelTab.QUEUE, contentColor) {
                ExpandedPlayerPanels.open(SidePanelTab.QUEUE)
            }
            PanelTab(stringResource(Res.string.lyrics), tab == SidePanelTab.LYRICS, contentColor) {
                ExpandedPlayerPanels.open(SidePanelTab.LYRICS)
            }
        }
    }
    val close: @Composable () -> Unit = {
        IconButton(onClick = ExpandedPlayerPanels::close) {
            Icon(
                MetrolistIcons.Default.Close,
                stringResource(Res.string.desktop_player_hide_panel),
                tint = contentColor.copy(alpha = 0.8f),
            )
        }
    }
    val lock: @Composable () -> Unit = {
        if (tab == SidePanelTab.QUEUE) QueueLockButton(contentColor)
    }

    val height = Modifier.fillMaxWidth().height(48.dp)
    if (centred) {
        Box(height) {
            Box(Modifier.align(Alignment.Center)) { tabs() }
            Box(Modifier.align(Alignment.CenterEnd)) { close() }
        }
        return
    }
    Row(height, verticalAlignment = Alignment.CenterVertically) {
        if (mirrored) {
            close()
            lock()
            Spacer(Modifier.weight(1f))
            tabs()
        } else {
            tabs()
            Spacer(Modifier.weight(1f))
            actions()
            lock()
            close()
        }
    }
}

/** Stops the queue from being reordered or trimmed by accident. Guests cannot edit it, so they get nothing. */
@Composable
internal fun QueueLockButton(contentColor: Color) {
    if (ListenTogetherState.isListenTogetherGuest()) return
    val locked = Settings.shared.isQueueLocked
    IconButton(onClick = { Settings.shared.isQueueLocked = !locked }) {
        Icon(
            if (locked) MetrolistIcons.Rounded.Lock else MetrolistIcons.Rounded.LockOpen,
            stringResource(if (locked) Res.string.unlock_queue else Res.string.lock_queue),
            tint = contentColor.copy(alpha = 0.7f),
        )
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
