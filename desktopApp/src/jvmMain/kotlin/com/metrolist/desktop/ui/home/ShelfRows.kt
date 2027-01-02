/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.cards.CardInset
import com.metrolist.desktop.ui.cards.CardShape
import com.metrolist.desktop.ui.cards.ItemArtwork
import com.metrolist.desktop.ui.cards.MediaCard
import com.metrolist.desktop.ui.cards.canPlayFromCard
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
