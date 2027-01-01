/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.artist_play_all
import com.metrolist.shared.generated.resources.show_more
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.screens.HomeShelf
import com.metrolist.shared.ui.screens.HomeShelfHeaderAction
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ShelfHeader(
    shelf: HomeShelf,
    edge: Dp,
    onOpen: (() -> Unit)?,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = edge, end = edge - 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        shelf.thumbnail?.let { url ->
            AsyncImage(
                url,
                Modifier.size(44.dp).clip(if (shelf.headerArtistId != null) CircleShape else RoundedCornerShape(4.dp)),
            )
        }
        Column(Modifier.weight(1f)) {
            shelf.label?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                shelf.headerTitle ?: shelf.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier,
            )
        }
        val songs =
            if (shelf.headerAction == HomeShelfHeaderAction.PLAY_ALL || shelf.headerAction == HomeShelfHeaderAction.SHUFFLE) {
                shelf.items.filterIsInstance<SongItem>().filterNot { it.isUnavailable }
            } else {
                emptyList()
            }
        if (songs.isNotEmpty()) {
            if (shelf.headerAction == HomeShelfHeaderAction.PLAY_ALL) {
                HeaderAction(stringResource(Res.string.artist_play_all)) { PlayerState.playTrack(songs.first(), songs) }
            } else {
                HeaderAction(stringResource(Res.string.shuffle)) { PlayerState.shuffleQueue(songs) }
            }
        }
        if (onOpen != null) HeaderAction(stringResource(Res.string.show_more), onOpen)
    }
}

/** A quiet text link with square corners. */
@Composable
internal fun HeaderAction(
    text: String,
    onClick: () -> Unit,
) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier =
            Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}
