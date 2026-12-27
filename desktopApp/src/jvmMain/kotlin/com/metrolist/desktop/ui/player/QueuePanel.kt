package com.metrolist.desktop.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.playback.ListenTogetherState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.state.playback.PlayingFrom
import com.metrolist.desktop.state.playback.SuggestedSongKeys
import com.metrolist.desktop.storage.DownloadManager
import com.metrolist.desktop.storage.DownloadState
import com.metrolist.desktop.ui.components.AsyncImage
import com.metrolist.desktop.ui.components.SongContextMenu
import com.metrolist.desktop.ui.components.showQueueRemovalUndo
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_download
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.add_to_playlist
import com.metrolist.shared.generated.resources.deselect_all
import com.metrolist.shared.generated.resources.drag_to_reorder
import com.metrolist.shared.generated.resources.liked_songs
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.n_selected
import com.metrolist.shared.generated.resources.playing_from
import com.metrolist.shared.generated.resources.queue_added_manually
import com.metrolist.shared.generated.resources.queue_autoplay
import com.metrolist.shared.generated.resources.queue_empty
import com.metrolist.shared.generated.resources.queue_jump_to_current
import com.metrolist.shared.generated.resources.queue_songs_left
import com.metrolist.shared.generated.resources.queue_time_left_hours
import com.metrolist.shared.generated.resources.queue_time_left_minutes
import com.metrolist.shared.generated.resources.remove_from_queue
import com.metrolist.shared.generated.resources.suggested_tracks
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.playback.MusicQueueEntry
import com.metrolist.shared.playback.QUEUE_SOURCE_ADDED_MANUALLY
import com.metrolist.shared.playback.isRecommendationGeneratedQueueSource
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.displayNames
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.state.SongMetadataState
import com.metrolist.shared.ui.components.isLikedAsState
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.SongStatusIcons
import com.metrolist.shared.ui.menu.cursorContextMenu
import com.metrolist.shared.ui.menu.rememberCursorContextMenuState
import com.metrolist.shared.ui.utils.DragScrollableColumn
import com.metrolist.shared.utils.formatDuration
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.math.roundToLong

private val RowShape = RoundedCornerShape(8.dp)

/**
 * The desktop queue. Rows have a fixed height and no shader effects or running animations, so scrolling only
 * costs the rows on screen.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun QueuePanel(
    contentColor: Color,
    centred: Boolean = false,
) {
    val queueState by PlayerState.queue.state.collectAsState()
    val metadataRevision by SongMetadataState.revision.collectAsState()
    val entries = queueState.entries
    val currentIndex = queueState.currentIndex
    val aliases = Settings.shared.artistNameAliases
    val songs = remember(entries, metadataRevision) { entries.map { SongMetadataState.apply(it.song) } }
    val related = PlayerState.relatedSongs
    val suggestionKeys = remember { SuggestedSongKeys() }
    val suggestions = remember(related) { suggestionKeys.update(related).entries.toList() }
    val downloads =
        remember {
            DownloadManager.downloadStates
                .map { states -> states.filterValues { it == DownloadState.DOWNLOADED }.keys }
                .distinctUntilChanged()
        }
    val downloadedIds by downloads.collectAsState(emptySet())

    val videoId = PlayerState.currentTrack?.id
    LaunchedEffect(videoId) {
        if (videoId != null) PlayerState.fetchRelated(videoId)
    }

    val canControl = !ListenTogetherState.isListenTogetherGuest()
    val canEdit = canControl && !Settings.shared.isQueueLocked

    var selected by remember { mutableStateOf(emptySet<Long>()) }
    var anchor by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(entries) {
        val keys = entries.mapTo(hashSetOf()) { it.key }
        selected = selected.filterTo(hashSetOf()) { it in keys }
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val reorderState =
        rememberReorderableLazyListState(listState) { from, to ->
            val fromKey = from.key as? Long
            val toKey = to.key as? Long
            // Suggestions carry negative keys and headings carry strings. Neither is part of the queue.
            if (fromKey != null && toKey != null && fromKey >= 0 && toKey >= 0) {
                listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
                PlayerState.moveQueueItem(fromKey, toKey, selected)
            }
        }

    val currentKey = entries.getOrNull(currentIndex)?.key
    var lastIndex by remember { mutableIntStateOf(-1) }
    LaunchedEffect(currentKey) {
        val index = entries.indexOfFirst { it.key == currentKey }
        if (index < 0) return@LaunchedEffect
        if (lastIndex < 0) {
            listState.scrollToItem(index)
        } else if (listState.layoutInfo.visibleItemsInfo.any { it.index == lastIndex }) {
            // Follow the music only while the person is looking at the current song.
            listState.animateScrollToItem(index)
        }
        lastIndex = index
    }
    val currentIsOffscreen by remember(currentIndex) {
        derivedStateOf {
            val visible = listState.layoutInfo.visibleItemsInfo
            visible.isNotEmpty() && currentIndex >= 0 &&
                (currentIndex < visible.first().index || currentIndex > visible.last().index)
        }
    }

    val windowInfo = LocalWindowInfo.current

    fun onRowClick(key: Long) {
        val modifiers = windowInfo.keyboardModifiers
        val keys = entries.map { it.key }
        when {
            modifiers.isShiftPressed -> {
                val start = keys.indexOf(anchor ?: currentKey).coerceAtLeast(0)
                val end = keys.indexOf(key)
                selected = keys.subList(minOf(start, end), maxOf(start, end) + 1).toSet()
                return
            }

            modifiers.isCtrlPressed || modifiers.isMetaPressed -> {
                selected = if (key in selected) selected - key else selected + key
            }

            else -> {
                selected = emptySet()
                if (canControl) {
                    if (key == currentKey) PlayerState.togglePlay() else PlayerState.playQueueOccurrence(key)
                }
            }
        }
        anchor = key
    }

    Column(Modifier.fillMaxSize()) {
        if (selected.isEmpty()) {
            QueueSummary(
                entries = entries,
                currentIndex = currentIndex,
                contentColor = contentColor,
                centred = centred,
                jumpToCurrent =
                    if (currentIsOffscreen) {
                        { scope.launch { listState.animateScrollToItem(currentIndex) } }
                    } else {
                        null
                    },
            )
        } else {
            SelectionBar(
                songs = entries.indices.filter { entries[it].key in selected }.map { songs[it] },
                contentColor = contentColor,
                onRemove =
                    if (canEdit) {
                        {
                            val indices = entries.indices.filterTo(hashSetOf()) { entries[it].key in selected }
                            PlayerState.removeQueueItems(indices)?.let(::showQueueRemovalUndo)
                            selected = emptySet()
                        }
                    } else {
                        null
                    },
                onClear = { selected = emptySet() },
            )
        }

        if (entries.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.queue_empty), color = contentColor.copy(alpha = 0.6f))
            }
        } else {
            DragScrollableColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(entries.size, key = { entries[it].key }) { index ->
                    val entry = entries[index]
                    val song = songs[index]
                    ReorderableItem(reorderState, key = entry.key, enabled = canEdit) {
                        QueueRow(
                            song = song,
                            artists = remember(song, aliases) { song.artists.displayNames() },
                            contentColor = contentColor,
                            isCurrent = index == currentIndex,
                            isPast = index < currentIndex,
                            isSelected = entry.key in selected,
                            isDownloaded = song.id in downloadedIds,
                            onClick = { onRowClick(entry.key) },
                            onRemove =
                                if (canEdit) {
                                    { PlayerState.removeQueueOccurrence(entry.key)?.let(::showQueueRemovalUndo) }
                                } else {
                                    null
                                },
                            handle = if (canEdit) Modifier.draggableHandle() else null,
                        )
                    }
                }
                if (suggestions.isNotEmpty()) {
                    item(key = "suggested-heading") {
                        Text(
                            stringResource(Res.string.suggested_tracks),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            modifier = Modifier.padding(start = 8.dp, top = 24.dp, bottom = 8.dp),
                        )
                    }
                    items(suggestions, key = { it.key }) { suggestion ->
                        val song = suggestion.value
                        QueueRow(
                            song = song,
                            artists = remember(song, aliases) { song.artists.displayNames() },
                            contentColor = contentColor,
                            isCurrent = false,
                            isPast = false,
                            isSelected = false,
                            isDownloaded = song.id in downloadedIds,
                            onClick = { if (canControl) PlayerState.playTrack(song, related) },
                            onRemove = null,
                            handle = null,
                        )
                    }
                }
            }
        }
    }
}

/** "Playing from", the number of songs left and the time left. */
@Composable
private fun QueueSummary(
    entries: List<MusicQueueEntry>,
    currentIndex: Int,
    contentColor: Color,
    centred: Boolean,
    jumpToCurrent: (() -> Unit)?,
) {
    val current = entries.getOrNull(currentIndex)?.song
    val sourceRevision = PlayingFrom.revision
    val named = remember(entries, sourceRevision) { PlayingFrom.nameFor(entries) }
    val likedIds by SongLikeState.likedSongIds.collectAsState()
    // Nearly all is enough: a long queue can hold a few songs whose like is not synced.
    val mostlyLiked =
        remember(entries, likedIds) { entries.size > 1 && entries.count { it.song.id in likedIds } >= entries.size * 0.9 }
    val collection = named ?: if (mostlyLiked) stringResource(Res.string.liked_songs) else null
    val source =
        when {
            current == null -> null
            current.queueSourceTitle.isRecommendationGeneratedQueueSource() -> stringResource(Res.string.queue_autoplay)
            current.queueSourceTitle == QUEUE_SOURCE_ADDED_MANUALLY -> stringResource(Res.string.queue_added_manually)
            else -> collection
        }
    val left = (entries.size - currentIndex - 1).coerceAtLeast(0)
    val upcomingSeconds =
        remember(entries, currentIndex) {
            val upcoming = entries.drop(currentIndex + 1).map { it.song.duration }
            // A total that misses some songs would be wrong, so none is shown.
            if (upcoming.any { it == null }) null else upcoming.sumOf { it ?: 0L }
        }

    val startPadding = if (centred) 0.dp else 8.dp
    Row(
        Modifier.fillMaxWidth().padding(start = startPadding, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A centred summary has a button slot of equal width on each side, filled or not.
        if (centred) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { QueueLockButton(contentColor) }
        }
        Column(Modifier.weight(1f), horizontalAlignment = if (centred) Alignment.CenterHorizontally else Alignment.Start) {
            if (source != null) {
                Text(
                    stringResource(Res.string.playing_from),
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.55f),
                )
                Text(
                    source,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val count = pluralStringResource(Res.plurals.queue_songs_left, left, left)
            val time = upcomingSeconds?.let { timeLeft(it) }
            Text(
                if (time != null) "$count, $time" else count,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (jumpToCurrent != null) {
            IconButton(onClick = jumpToCurrent) {
                Icon(
                    MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                    stringResource(Res.string.queue_jump_to_current),
                    tint = contentColor,
                )
            }
        } else if (centred) {
            Spacer(Modifier.size(48.dp))
        }
    }
}

/** The rest of the current song plus [upcomingSeconds]. Only a change of the shown minute recomposes. */
@Composable
private fun timeLeft(upcomingSeconds: Long): String {
    val position = PlayerState.playbackPosition.collectAsState()
    val duration = PlayerState.playbackDuration.collectAsState()
    val minutes by remember(upcomingSeconds) {
        derivedStateOf {
            val currentMs = (duration.value - position.value).coerceAtLeast(0L)
            ((upcomingSeconds * 1000L + currentMs) / 60_000.0).roundToLong()
        }
    }
    return if (minutes < 60) {
        stringResource(Res.string.queue_time_left_minutes, minutes.toInt())
    } else {
        stringResource(Res.string.queue_time_left_hours, (minutes / 60).toInt(), (minutes % 60).toInt())
    }
}

@Composable
private fun SelectionBar(
    songs: List<SongItem>,
    contentColor: Color,
    onRemove: (() -> Unit)?,
    onClear: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            pluralStringResource(Res.plurals.n_selected, songs.size, songs.size),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        if (onRemove != null) {
            IconButton(onClick = onRemove) {
                Icon(MetrolistIcons.Default.Delete, stringResource(Res.string.remove_from_queue), tint = contentColor)
            }
        }
        IconButton(onClick = { PlayerState.showAddToPlaylistSongs = songs }) {
            Icon(MetrolistIcons.AutoMirrored.Outlined.PlaylistAdd, stringResource(Res.string.add_to_playlist), tint = contentColor)
        }
        IconButton(onClick = { DownloadManager.downloadAll(songs) }) {
            Icon(MetrolistIcons.Outlined.Download, stringResource(Res.string.action_download), tint = contentColor)
        }
        IconButton(onClick = { SongLikeState.addLikes(songs) }) {
            Icon(MetrolistIcons.Outlined.FavoriteBorder, stringResource(Res.string.action_like), tint = contentColor)
        }
        IconButton(onClick = onClear) {
            Icon(MetrolistIcons.Default.Close, stringResource(Res.string.deselect_all), tint = contentColor)
        }
    }
}

@Composable
private fun QueueRow(
    song: SongItem,
    artists: String,
    contentColor: Color,
    isCurrent: Boolean,
    isPast: Boolean,
    isSelected: Boolean,
    isDownloaded: Boolean,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?,
    handle: Modifier?,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pointerMenu = rememberCursorContextMenuState()
    val buttonMenu = rememberCursorContextMenuState()
    val background =
        when {
            isSelected -> contentColor.copy(alpha = 0.18f)
            isCurrent -> contentColor.copy(alpha = 0.12f)
            hovered -> contentColor.copy(alpha = 0.07f)
            else -> Color.Transparent
        }
    val secondary = contentColor.copy(alpha = 0.6f)

    Box(Modifier.cursorContextMenu(pointerMenu)) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RowShape)
                .background(background)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(horizontal = 8.dp)
                .alpha(if (isPast && !hovered) 0.55f else 1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                AsyncImage(url = song.thumbnail.orEmpty(), shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxSize())
                if (isCurrent || hovered) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
                    Icon(
                        when {
                            isCurrent && PlayerState.isPlaying && hovered -> MetrolistIcons.Rounded.Pause
                            isCurrent && PlayerState.isPlaying -> MetrolistIcons.Outlined.Equalizer
                            else -> MetrolistIcons.Rounded.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = Color.White,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (song.isExplicit) StatusIcon(SongStatusIcons.Explicit, secondary)
                    if (SongLikeState.isLikedAsState(song.id)) StatusIcon(SongStatusIcons.Liked, secondary)
                    if (isDownloaded) StatusIcon(SongStatusIcons.Downloaded, secondary)
                    Text(
                        artists,
                        style = MaterialTheme.typography.bodySmall,
                        color = secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // Both states stay composed: removing the handle on hover loss would cancel a drag in progress.
            Box(Modifier.width(80.dp), contentAlignment = Alignment.CenterEnd) {
                Text(
                    song.duration?.let { formatDuration(it * 1000L) }.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.5f),
                    modifier = Modifier.padding(end = 8.dp).alpha(if (hovered) 0f else 1f),
                )
                Row(Modifier.alpha(if (hovered) 1f else 0f), verticalAlignment = Alignment.CenterVertically) {
                    if (handle != null) {
                        Box(handle.size(36.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                MetrolistIcons.Default.DragHandle,
                                stringResource(Res.string.drag_to_reorder),
                                Modifier.size(20.dp),
                                tint = secondary,
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = buttonMenu::openAnchored, modifier = Modifier.size(36.dp)) {
                            Icon(
                                MetrolistIcons.Rounded.MoreVert,
                                stringResource(Res.string.more_options),
                                Modifier.size(20.dp),
                                tint = secondary,
                            )
                        }
                        if (buttonMenu.expanded) {
                            SongContextMenu(
                                song = song,
                                expanded = true,
                                onRemoveFromPlaylist = onRemove,
                                removeLabel = stringResource(Res.string.remove_from_queue),
                                onDismiss = buttonMenu::dismiss,
                            )
                        }
                    }
                }
            }
        }
        if (pointerMenu.expanded) {
            SongContextMenu(
                song = song,
                expanded = true,
                offset = pointerMenu.offset,
                onRemoveFromPlaylist = onRemove,
                removeLabel = stringResource(Res.string.remove_from_queue),
                onDismiss = pointerMenu::dismiss,
            )
        }
    }
}

@Composable
private fun StatusIcon(
    icon: ImageVector,
    tint: Color,
) {
    Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 4.dp).size(12.dp), tint = tint)
}
