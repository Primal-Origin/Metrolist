package com.metrolist.shared.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.queue
import org.jetbrains.compose.resources.stringResource

/** Queue and Lyrics tabs for the docked desktop player panel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DesktopSidePanel(
    enabled: Boolean,
    showLyrics: Boolean,
    onShowLyricsChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    lyrics: @Composable () -> Unit,
    queue: @Composable () -> Unit,
) {
    Column(modifier) {
        if (enabled) {
            PrimaryTabRow(selectedTabIndex = if (showLyrics) 1 else 0) {
                Tab(!showLyrics, { onShowLyricsChange(false) }, text = { Text(stringResource(Res.string.queue)) })
                Tab(showLyrics, { onShowLyricsChange(true) }, text = { Text(stringResource(Res.string.lyrics)) })
            }
        }
        Box(Modifier.weight(1f)) {
            if (enabled && showLyrics) lyrics() else queue()
        }
    }
}
