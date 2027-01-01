/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.cards.CardInset
import com.metrolist.desktop.ui.cards.CardShape
import com.metrolist.desktop.ui.cards.HoverPlayButton
import com.metrolist.desktop.ui.cards.ItemArtwork
import com.metrolist.desktop.ui.cards.MediaCard
import com.metrolist.desktop.ui.cards.canPlayFromCard
import com.metrolist.desktop.ui.cards.cardFill
import com.metrolist.desktop.ui.cards.itemSubtitle
import com.metrolist.desktop.ui.cards.itemTitle
import com.metrolist.desktop.ui.cards.playFromCard
import com.metrolist.desktop.ui.cards.rememberIsCurrent
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.canonicalHomeItemId
import com.metrolist.shared.model.thumbnailAspectRatio
import com.metrolist.shared.ui.components.DesktopHorizontalScrollControls
import com.metrolist.shared.ui.menu.onSecondaryClick
import com.metrolist.shared.ui.screens.HomeShelf
import com.metrolist.shared.ui.utils.carouselScroll

private val CardMinWidth = 160.dp
private val CardGap = 4.dp
private val SongColumnMinWidth = 300.dp
private val SongColumnGap = 8.dp
private val SongRowHeight = 56.dp
private val SongRowGap = 4.dp

/** How many equal columns of at least [minWidth] fill [available], and how wide each is. */
private fun fitColumns(
    available: Dp,
    minWidth: Dp,
    gap: Dp,
): Pair<Int, Dp> {
    val count = ((available + gap) / (minWidth + gap)).toInt().coerceAtLeast(2)
    return count to (available - gap * (count - 1)) / count
}

/** One row of cards sized so that whole cards fill the page. The rest scroll in from the side. */
@Composable
internal fun CardRow(
    shelf: HomeShelf,
    width: Dp,
    edge: Dp,
    onItemClick: (YTItem) -> Unit,
    onItemMenu: (YTItem) -> Unit,
) {
    val rowEdge = edge - CardInset
    val cardWidth = fitColumns(width - rowEdge * 2, CardMinWidth, CardGap).second
    val items = remember(shelf.items) { shelf.items.distinctBy { canonicalHomeItemId(it) } }
    val state = rememberLazyListState()

    DesktopHorizontalScrollControls(state) {
        LazyRow(
            state = state,
            modifier = Modifier.fillMaxWidth().carouselScroll(state),
            contentPadding = PaddingValues(horizontal = rowEdge),
            horizontalArrangement = Arrangement.spacedBy(CardGap),
        ) {
            items(items, key = { canonicalHomeItemId(it) }) { item ->
                val isCurrent by rememberIsCurrent(item.id)
                MediaCard(
                    title = itemTitle(item),
                    subtitle = itemSubtitle(item),
                    modifier =
                        Modifier
                            .width(cardWidth)
                            .clip(CardShape)
                            .alpha(if (item.isUnavailable) 0.4f else 1f)
                            .onSecondaryClick { onItemMenu(item) }
                            .clickable(enabled = !item.isUnavailable) { onItemClick(item) },
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && PlayerState.isPlaying,
                    onPlay = { playFromCard(item) }.takeIf { canPlayFromCard(item) },
                    centred = item is ArtistItem,
                ) {
                    ItemArtwork(item, Modifier.fillMaxWidth().aspectRatio(item.thumbnailAspectRatio))
                }
            }
        }
    }
}

/** Songs as short rows in columns, so a long section takes a few lines of the page. */
@Composable
internal fun SongColumns(
    shelf: HomeShelf,
    width: Dp,
    edge: Dp,
    onItemClick: (YTItem) -> Unit,
    onItemMenu: (YTItem) -> Unit,
) {
    val items = remember(shelf.items) { shelf.items.distinctBy { canonicalHomeItemId(it) } }
    if (items.isEmpty()) return
    val rows = (shelf.rows ?: 4).coerceIn(1, 4).coerceAtMost(items.size)
    val rowEdge = edge - 6.dp
    val columnWidth = fitColumns(width - rowEdge * 2, SongColumnMinWidth, SongColumnGap).second
    val state = rememberLazyGridState()

    DesktopHorizontalScrollControls(state) {
        LazyHorizontalGrid(
            rows = GridCells.Fixed(rows),
            state = state,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(SongRowHeight * rows + SongRowGap * (rows - 1))
                    .carouselScroll(state),
            contentPadding = PaddingValues(horizontal = rowEdge),
            horizontalArrangement = Arrangement.spacedBy(SongColumnGap),
            verticalArrangement = Arrangement.spacedBy(SongRowGap),
        ) {
            items(items, key = { canonicalHomeItemId(it) }) { item ->
                SongRow(item, Modifier.width(columnWidth), onItemClick, onItemMenu)
            }
        }
    }
}

@Composable
private fun SongRow(
    item: YTItem,
    modifier: Modifier,
    onItemClick: (YTItem) -> Unit,
    onItemMenu: (YTItem) -> Unit,
) {
    val isCurrent by rememberIsCurrent(item.id)
    val isPlaying = isCurrent && PlayerState.isPlaying
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Row(
        modifier
            .height(SongRowHeight)
            .clip(RoundedCornerShape(6.dp))
            .alpha(if (item.isUnavailable) 0.4f else 1f)
            .onSecondaryClick { onItemMenu(item) }
            .clickable(enabled = !item.isUnavailable) { onItemClick(item) }
            .hoverable(interaction)
            .background(cardFill(if (hovered) 0.08f else 0f))
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            ItemArtwork(item, Modifier.fillMaxSize(), corner = 4.dp, iconSize = 24.dp)
            if ((hovered || isPlaying) && canPlayFromCard(item)) {
                HoverPlayButton(playing = isPlaying, onClick = { playFromCard(item) }, size = 32.dp)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                itemTitle(item),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                itemSubtitle(item),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
