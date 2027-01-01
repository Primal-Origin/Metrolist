/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.desktop.ui.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.app.UiState
import com.metrolist.desktop.state.playback.LyricsState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.KeepPanelLyricsLoaded
import com.metrolist.desktop.ui.components.LyricsActionsMenuCard
import com.metrolist.desktop.ui.components.SleepTimerDialog
import com.metrolist.desktop.ui.player.SidePanel
import com.metrolist.desktop.ui.player.SidePanelTab
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.lyrics_menu
import com.metrolist.shared.generated.resources.sleep_timer
import com.metrolist.shared.ui.components.PopupVisibility
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.navigationPopupSource
import org.jetbrains.compose.resources.stringResource

/**
 * The queue or lyrics docked beside the page. It is the expanded player's column on a panel like the other shell
 * panels, so only one of the two shows at a time and the tabs switch between them.
 */
@Composable
internal fun ShellSidePanel(
    lyricsOpen: Boolean,
    queueOpen: Boolean,
    colorScheme: ColorScheme,
    modifier: Modifier = Modifier,
) {
    // Remembers what was showing, so the panel keeps it while it slides shut.
    val last = remember { LastTab() }
    val tab =
        when {
            lyricsOpen -> SidePanelTab.LYRICS
            queueOpen -> SidePanelTab.QUEUE
            else -> last.tab
        }
    last.tab = tab

    MaterialTheme(colorScheme = colorScheme.shellPanels()) {
        val scheme = MaterialTheme.colorScheme
        Surface(modifier = modifier, shape = RoundedCornerShape(8.dp), color = scheme.surface) {
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 36.dp) {
                if (tab == SidePanelTab.LYRICS) KeepPanelLyricsLoaded()
                SidePanel(
                    tab = tab,
                    contentColor = scheme.onSurface,
                    visible = !PlayerState.isExpanded && !UiState.videoFullscreenObscuresPlayer,
                    tabSpacing = 16.dp,
                ) {
                    if (tab == SidePanelTab.LYRICS) {
                        LyricsMenuButton(scheme, scheme.onSurface)
                    } else {
                        SleepTimerButton(scheme.onSurface)
                    }
                }
            }
        }
    }
}

private class LastTab {
    var tab = SidePanelTab.QUEUE
}

@Composable
private fun LyricsMenuButton(
    colorScheme: ColorScheme,
    contentColor: Color,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = !expanded },
            modifier = Modifier.navigationPopupSource(),
            shapes = IconButtonDefaults.shapes(),
        ) {
            Icon(
                MetrolistIcons.Outlined.MoreVert,
                contentDescription = stringResource(Res.string.lyrics_menu),
                modifier = Modifier.size(20.dp),
                tint = contentColor.copy(alpha = 0.7f),
            )
        }
        LyricsActionsMenuCard(
            expanded = expanded,
            colorScheme = colorScheme,
            onDismiss = { expanded = false },
            onShowLyricsOffset = {
                expanded = false
                LyricsState.showLyricsOffsetEditor = true
            },
        )
    }
}

@Composable
private fun SleepTimerButton(contentColor: Color) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        Icon(
            MetrolistIcons.Outlined.Bedtime,
            contentDescription = stringResource(Res.string.sleep_timer),
            tint = contentColor.copy(alpha = 0.7f),
        )
    }
    PopupVisibility(visible = open) {
        SleepTimerDialog(onDismiss = { open = false })
    }
}
