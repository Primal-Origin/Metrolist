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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.cards.HoverPlayButton
import com.metrolist.desktop.ui.cards.ItemArtwork
import com.metrolist.desktop.ui.cards.canPlayFromCard
import com.metrolist.desktop.ui.cards.cardFill
import com.metrolist.desktop.ui.cards.itemTitle
import com.metrolist.desktop.ui.cards.playFromCard
import com.metrolist.desktop.ui.cards.rememberIsCurrent
import com.metrolist.desktop.ui.shell.SidebarEntry
import com.metrolist.desktop.ui.shell.SidebarFilter
import com.metrolist.desktop.ui.shell.sidebarEntries
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.show_less
import com.metrolist.shared.generated.resources.show_more
import com.metrolist.shared.generated.resources.speed_dial_surprise_action
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.canonicalHomeItemId
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.onSecondaryClick
import com.metrolist.shared.ui.navigation.Screen
import com.metrolist.shared.ui.screens.HomeShelf
import org.jetbrains.compose.resources.stringResource

private const val TILE_COUNT = 8
private val FourColumnMinWidth = 780.dp
private val TileHeight = 56.dp
private val TileShape = RoundedCornerShape(6.dp)

/** The speed dial as two rows of four tiles, or four rows of two in a narrow window. */
@Composable
internal fun QuickAccessGrid(
    shelf: HomeShelf,
    width: Dp,
    edge: Dp,
    onItemClick: (YTItem) -> Unit,
    onItemMenu: (YTItem) -> Unit,
    onSurpriseMenu: () -> Unit,
) {
    val items = remember(shelf.items) { shelf.items.distinctBy { canonicalHomeItemId(it) } }
    if (items.isEmpty()) return
    var expanded by rememberSaveable { mutableStateOf(false) }
    val columns = if (width - edge * 2 >= FourColumnMinWidth) 4 else 2
    val surprise = shelf.speedDialSurprisePinned == true || items.size < TILE_COUNT
    val limit = if (surprise) TILE_COUNT - 1 else TILE_COUNT
    // A null entry is the surprise tile.
    val tiles: List<YTItem?> =
        buildList {
            addAll(if (expanded) items else items.take(limit))
            if (surprise) add(null)
        }

    Column(Modifier.fillMaxWidth().padding(horizontal = edge), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item ->
                    if (item != null) {
                        ItemTile(item, Modifier.weight(1f), onItemClick, onItemMenu)
                    } else {
                        SurpriseTile(
                            modifier = Modifier.weight(1f),
                            onClick = { items.filterNot { it.isUnavailable }.randomOrNull()?.let(onItemClick) },
                            onMenu = onSurpriseMenu,
                        )
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (items.size > limit) {
            HeaderAction(stringResource(if (expanded) Res.string.show_less else Res.string.show_more)) {
                expanded = !expanded
            }
        }
    }
}

/** Liked songs and the saved playlists as tiles, for a Home that has no speed dial to fill them. */
@Composable
internal fun LibraryQuickGrid(route: Screen) {
    val entries = sidebarEntries(SidebarFilter.PLAYLISTS, route).take(TILE_COUNT)
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 28.dp)) {
        val edge = if (maxWidth >= 840.dp) 24.dp else 16.dp
        val columns = if (maxWidth - edge * 2 >= FourColumnMinWidth) 4 else 2
        Column(Modifier.fillMaxWidth().padding(horizontal = edge), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            entries.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { entry -> EntryTile(entry, Modifier.weight(1f)) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun EntryTile(
    entry: SidebarEntry,
    modifier: Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        modifier
            .height(TileHeight)
            .clip(TileShape)
            .clickable(onClick = entry.onClick)
            .hoverable(interaction)
            .background(cardFill(if (hovered) 0.16f else 0.08f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        entry.artwork(Modifier.size(TileHeight))
        TileTitle(entry.title, entry.isPlaying, Modifier.weight(1f))
    }
}

@Composable
private fun ItemTile(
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
            .height(TileHeight)
            .clip(TileShape)
            .onSecondaryClick { onItemMenu(item) }
            .clickable(enabled = !item.isUnavailable) { onItemClick(item) }
            .hoverable(interaction)
            .background(cardFill(if (hovered) 0.16f else 0.08f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemArtwork(item, Modifier.size(TileHeight), corner = 0.dp, iconSize = 24.dp)
        TileTitle(itemTitle(item), isCurrent, Modifier.weight(1f))
        if ((hovered || isPlaying) && canPlayFromCard(item)) {
            HoverPlayButton(
                playing = isPlaying,
                onClick = { playFromCard(item) },
                modifier = Modifier.padding(end = 8.dp),
                size = 36.dp,
            )
        }
    }
}

@Composable
private fun SurpriseTile(
    modifier: Modifier,
    onClick: () -> Unit,
    onMenu: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Row(
        modifier
            .height(TileHeight)
            .clip(TileShape)
            .onSecondaryClick(onMenu)
            .clickable(onClick = onClick)
            .hoverable(interaction)
            .background(cardFill(if (hovered) 0.16f else 0.08f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(TileHeight).background(MaterialTheme.colorScheme.primaryContainer), Alignment.Center) {
            Icon(
                MetrolistIcons.Rounded.Shuffle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxSize().padding(16.dp),
            )
        }
        TileTitle(stringResource(Res.string.speed_dial_surprise_action), false, Modifier.weight(1f))
    }
}

@Composable
private fun TileTitle(
    title: String,
    isCurrent: Boolean,
    modifier: Modifier,
) {
    Text(
        title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Bold,
        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(horizontal = 10.dp),
    )
}
