/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.content.SearchState
import com.metrolist.desktop.ui.components.AsyncImage
import com.metrolist.innertubex.utils.YouTubeUrlParser
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.album
import com.metrolist.shared.generated.resources.artist
import com.metrolist.shared.generated.resources.desktop_search_from_library
import com.metrolist.shared.generated.resources.desktop_search_see_all
import com.metrolist.shared.generated.resources.episode
import com.metrolist.shared.generated.resources.playlist
import com.metrolist.shared.generated.resources.podcast
import com.metrolist.shared.generated.resources.recent_searches
import com.metrolist.shared.generated.resources.remove_from_search_history
import com.metrolist.shared.generated.resources.song
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.EpisodeItem
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.PodcastItem
import com.metrolist.shared.model.SearchSummaryPage
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.musiclink.parseExternalMusicLink
import com.metrolist.shared.settings.BlockedContent
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.displayTitle
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.state.SongMetadataState
import com.metrolist.shared.ui.components.withoutAiLabeled
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.utils.popularFirst
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds

private val LIVE_SEARCH_DELAY = 350.milliseconds
private const val MAX_PAST_QUERIES = 2
private const val MAX_QUERY_ROWS = 4
private const val MAX_RESULT_ROWS = 7
private const val MAX_LIKED_ROWS = 5
private const val MIN_ONLINE_ROWS = 3

/** One choice under the search field, listed in keyboard order. */
internal sealed interface SearchRow {
    data class Query(
        val text: String,
        val past: Boolean,
    ) : SearchRow

    data class Result(
        val item: YTItem,
        val fromLibrary: Boolean = false,
    ) : SearchRow

    data class SeeAll(
        val text: String,
    ) : SearchRow
}

/**
 * Past searches while the field is empty. While typing, matching past searches, suggestions and the top results,
 * which [SearchState] does not hold because a search there records history and takes over the search page.
 */
@Composable
internal fun rememberSearchRows(
    text: String,
    focused: Boolean,
): List<SearchRow> {
    val history = SearchState.searchHistory
    val query = text.trim()
    val live = Settings.shared.desktopLiveSearch
    var found by remember { mutableStateOf("" to emptyList<YTItem>()) }
    val library = rememberLibraryMatches(if (focused && live) query else "", MAX_LIKED_ROWS)

    LaunchedEffect(query, focused, live) {
        if (!focused || !live || !hasLiveResults(query)) return@LaunchedEffect
        // Restarting the effect on the next keystroke drops this request.
        delay(LIVE_SEARCH_DELAY)
        try {
            found = query to GlobalYouTubeRepository.instance.getSearchSummary(query).previewItems()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Suggestions stay, and See all leads to the search page, which reports the failure.
        }
    }

    if (text.isEmpty()) return history.map { SearchRow.Query(it, past = true) }
    if (!live || query.isEmpty()) return emptyList()

    val past =
        history
            .filter { it.contains(query, ignoreCase = true) && !it.equals(query, ignoreCase = true) }
            .take(MAX_PAST_QUERIES)
    val suggested =
        SearchState.searchSuggestions
            ?.queriesOtherThan(query)
            .orEmpty()
            .filterNot { suggestion -> past.any { it.equals(suggestion, ignoreCase = true) } }
            .take(MAX_QUERY_ROWS - past.size)
    // Results for a shorter or longer form of the text stay up while the next ones load.
    val (foundFor, items) = found
    val related =
        foundFor.isNotEmpty() && hasLiveResults(query) &&
            (query.startsWith(foundFor, ignoreCase = true) || foundFor.startsWith(query, ignoreCase = true))
    val results = (if (related) items else SearchState.searchSuggestions?.recommendedItems.orEmpty()).withoutAiLabeled()

    val owned = library.mapTo(hashSetOf()) { it.id }
    val online = results.filterNot { it.id in owned }.popularSongsFirst(query)

    return library.map { SearchRow.Result(it, fromLibrary = true) } +
        past.map { SearchRow.Query(it, past = true) } +
        suggested.map { SearchRow.Query(it, past = false) } +
        online.take((MAX_RESULT_ROWS - library.size).coerceAtLeast(MIN_ONLINE_ROWS)).map { SearchRow.Result(it) } +
        SearchRow.SeeAll(query)
}

/** Reorders the songs among themselves and leaves the other kinds where they are. */
private fun List<YTItem>.popularSongsFirst(query: String): List<YTItem> {
    val songs = filterIsInstance<SongItem>().popularFirst(query).iterator()
    return map { if (it is SongItem) songs.next() else it }
}

private fun hasLiveResults(query: String): Boolean =
    query.length >= 2 && parseExternalMusicLink(query) == null && !YouTubeUrlParser.isYouTubeUrl(query)

/** The top result first, then a few of each kind. */
private fun SearchSummaryPage.previewItems(): List<YTItem> {
    val all = summaries.flatMap { it.items }
    val top = summaries.firstOrNull { it.isTopResult }?.items?.firstOrNull()
    val picked =
        listOfNotNull(top) +
            all.filterIsInstance<SongItem>().take(3) +
            all.filterIsInstance<ArtistItem>().take(1) +
            all.filterIsInstance<AlbumItem>().take(2) +
            all.filterIsInstance<PlaylistItem>().take(1)
    return BlockedContent.filterItems(picked.distinctBy { it.id })
}

@Composable
internal fun SearchRows(
    rows: List<SearchRow>,
    selected: SearchRow?,
    colorScheme: ColorScheme,
    onActivate: (SearchRow) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        if ((rows.firstOrNull() as? SearchRow.Query)?.past == true && rows.all { it is SearchRow.Query }) {
            Text(
                stringResource(Res.string.recent_searches),
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        if ((rows.firstOrNull() as? SearchRow.Result)?.fromLibrary == true) {
            Text(
                stringResource(Res.string.desktop_search_from_library),
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        rows.forEach { row ->
            val isSelected = row == selected
            when (row) {
                is SearchRow.Query -> {
                    QueryRow(row, isSelected, colorScheme) { onActivate(row) }
                }

                is SearchRow.Result -> {
                    ResultRow(row.item, isSelected, colorScheme) { onActivate(row) }
                }

                is SearchRow.SeeAll -> {
                    DropdownRow(isSelected, colorScheme, onClick = { onActivate(row) }) {
                        RowIcon(MetrolistIcons.Default.Search, colorScheme.primary)
                        RowText(
                            stringResource(Res.string.desktop_search_see_all, row.text),
                            colorScheme.primary,
                            Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QueryRow(
    row: SearchRow.Query,
    selected: Boolean,
    colorScheme: ColorScheme,
    onClick: () -> Unit,
) {
    DropdownRow(selected, colorScheme, onClick = onClick) {
        RowIcon(if (row.past) MetrolistIcons.Default.History else MetrolistIcons.Default.Search, colorScheme.onSurfaceVariant)
        RowText(row.text, colorScheme.onSurface, Modifier.weight(1f))
        if (row.past) {
            IconButton(
                onClick = { SearchState.removeSearchQuery(row.text) },
                modifier = Modifier.size(32.dp),
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    MetrolistIcons.Default.Close,
                    stringResource(Res.string.remove_from_search_history, row.text),
                    modifier = Modifier.size(16.dp),
                    tint = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ResultRow(
    item: YTItem,
    selected: Boolean,
    colorScheme: ColorScheme,
    onClick: () -> Unit,
) {
    val title = (item as? SongItem)?.let { SongMetadataState.displayed(it) }?.title ?: item.displayTitle
    DropdownRow(
        selected,
        colorScheme,
        modifier = Modifier.alpha(if (item.isUnavailable) 0.38f else 1f),
        enabled = !item.isUnavailable,
        onClick = onClick,
    ) {
        val shape = if (item is ArtistItem) CircleShape else RoundedCornerShape(4.dp)
        AsyncImage(url = item.thumbnail.orEmpty(), modifier = Modifier.size(40.dp), shape = shape)
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                resultSubtitle(item),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun resultSubtitle(item: YTItem): String {
    val kind =
        when (item) {
            is SongItem -> Res.string.song
            is ArtistItem -> Res.string.artist
            is AlbumItem -> Res.string.album
            is PlaylistItem -> Res.string.playlist
            is PodcastItem -> Res.string.podcast
            is EpisodeItem -> Res.string.episode
            else -> null
        }
    val by =
        when (item) {
            is SongItem -> SongMetadataState.displayed(item).artists.joinToString { it.name }
            is AlbumItem -> item.artists.joinToString { it.name }
            is PlaylistItem -> item.author
            is PodcastItem -> item.author
            is EpisodeItem -> item.author?.name
            else -> null
        }
    return listOfNotNull(kind?.let { stringResource(it) }, by?.takeIf { it.isNotBlank() }).joinToString(" · ")
}

@Composable
private fun DropdownRow(
    selected: Boolean,
    colorScheme: ColorScheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) {
        if (selected) requester.bringIntoView()
    }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .bringIntoViewRequester(requester)
                .clip(RoundedCornerShape(6.dp))
                .background(if (selected) colorScheme.onSurface.copy(alpha = 0.1f) else Color.Transparent)
                .clickable(enabled = enabled, onClick = onClick)
                .heightIn(min = 40.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun RowIcon(
    icon: ImageVector,
    tint: Color,
) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = tint)
}

@Composable
private fun RowText(
    text: String,
    color: Color,
    modifier: Modifier,
) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
