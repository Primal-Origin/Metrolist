/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.cards.CardArtCorner
import com.metrolist.desktop.ui.cards.CardInset
import com.metrolist.desktop.ui.cards.ItemArtwork
import com.metrolist.desktop.ui.cards.MediaCard
import com.metrolist.desktop.ui.cards.canPlayFromCard
import com.metrolist.desktop.ui.cards.itemTitle
import com.metrolist.desktop.ui.cards.playCollection
import com.metrolist.desktop.ui.cards.playFromCard
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.album
import com.metrolist.shared.generated.resources.artist
import com.metrolist.shared.generated.resources.playlist
import com.metrolist.shared.generated.resources.podcast
import com.metrolist.shared.generated.resources.you
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.EpisodeItem
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.PodcastItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.thumbnailAspectRatio
import com.metrolist.shared.settings.ArtistNameAliases
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.displayName
import com.metrolist.shared.settings.displayNames
import com.metrolist.shared.ui.components.AiBadge
import com.metrolist.shared.ui.components.Artwork
import com.metrolist.shared.ui.components.isAiLabeled
import com.metrolist.shared.ui.components.libraryCover
import com.metrolist.shared.ui.screens.DownloadedCollectionIcon
import com.metrolist.shared.ui.screens.LibraryAutoPlaylist
import com.metrolist.shared.ui.screens.LibraryHeaderState
import com.metrolist.shared.ui.screens.LibraryLook
import com.metrolist.shared.utils.formatDuration
import org.jetbrains.compose.resources.stringResource

/** Auto playlists whose songs can be loaded without opening them. */
private val PlayableAutoPlaylists = setOf("liked", "downloaded", "top100", "uploaded", "cached")

private val RowArtSize = 48.dp
private val RowHeight = 60.dp

/** The library as Spotify draws it: flat cards that play from their artwork, and plain rows. */
internal object ShellLibraryLook : LibraryLook {
    override val gridGap: Dp = 4.dp
    override val cardInset: Dp = CardInset

    @Composable
    override fun Header(
        header: LibraryHeaderState,
        modifier: Modifier,
    ) = ShellLibraryHeader(header, modifier)

    @Composable
    override fun AutoPlaylist(
        playlist: LibraryAutoPlaylist,
        isGridView: Boolean,
        artworkModifier: Modifier,
    ) {
        val picked = Settings.shared.collectionCovers[playlist.type]
        val artwork: @Composable (Modifier, Dp, Dp) -> Unit = { modifier, corner, iconSize ->
            Artwork(
                thumbnail = picked,
                icon = playlist.icon,
                modifier = modifier.then(artworkModifier),
                iconSize = iconSize,
                cornerRadius = corner,
                cover = libraryCover(playlist.type).takeIf { picked == null },
            )
        }
        if (isGridView) {
            val play = {
                playCollection(
                    PlaylistItem(
                        id = "auto:${playlist.type}",
                        title = playlist.title,
                        thumbnail = null,
                        author = playlist.subtitle,
                    ),
                )
            }
            MediaCard(
                title = playlist.title,
                subtitle = listOfNotNull(playlist.badge, playlist.subtitle).joinToString(" • "),
                modifier = Modifier.fillMaxWidth(),
                onPlay = play.takeIf { playlist.type in PlayableAutoPlaylists },
            ) {
                artwork(Modifier.fillMaxSize(), CardArtCorner, 48.dp)
            }
        } else {
            LibraryRow(
                title = playlist.title,
                subtitle = listOfNotNull(playlist.badge, playlist.subtitle).joinToString(" • "),
                artwork = { artwork(Modifier.size(RowArtSize), 4.dp, 24.dp) },
            )
        }
    }

    @Composable
    override fun Item(
        item: YTItem,
        isGridView: Boolean,
        artworkModifier: Modifier,
        isCurrent: Boolean,
        isPlaying: Boolean,
        reorderHandle: (@Composable (Modifier) -> Unit)?,
    ) {
        val downloaded = (item as? PlaylistItem)?.isDownloaded == true || (item as? AlbumItem)?.isDownloaded == true
        val badge: (@Composable () -> Unit)? =
            if (item is SongItem && item.isAiLabeled()) {
                { AiBadge(Modifier.padding(end = 4.dp)) }
            } else {
                null
            }
        if (isGridView) {
            // Clicking a song already plays it, so its button only appears to pause and resume it.
            val onPlay =
                when {
                    item is SongItem && isCurrent -> ({ PlayerState.togglePlay() })
                    item !is SongItem && canPlayFromCard(item) -> ({ playFromCard(item) })
                    else -> null
                }
            Box {
                MediaCard(
                    title = itemTitle(item),
                    subtitle = librarySubtitle(item),
                    modifier = Modifier.fillMaxWidth(),
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && isPlaying,
                    onPlay = onPlay,
                    centred = item is ArtistItem,
                    subtitleBadge = badge,
                ) {
                    ItemArtwork(
                        item,
                        Modifier.fillMaxWidth().aspectRatio(item.thumbnailAspectRatio).then(artworkModifier),
                    )
                }
                if (downloaded) DownloadedCollectionIcon(Modifier.align(Alignment.TopEnd).padding(CardInset + 6.dp))
                reorderHandle?.invoke(Modifier.align(Alignment.TopStart).padding(CardInset))
            }
        } else {
            LibraryRow(
                title = itemTitle(item),
                subtitle = librarySubtitle(item),
                isCurrent = isCurrent,
                subtitleBadge = badge,
                artwork = {
                    ItemArtwork(item, Modifier.size(RowArtSize).then(artworkModifier), corner = 4.dp, iconSize = 24.dp)
                },
            ) {
                if (downloaded) DownloadedCollectionIcon()
                (item as? SongItem)?.duration?.let {
                    Text(
                        formatDuration(it * 1000L),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                reorderHandle?.invoke(Modifier)
            }
        }
    }
}

@Composable
private fun LibraryRow(
    title: String,
    subtitle: String,
    artwork: @Composable () -> Unit,
    isCurrent: Boolean = false,
    subtitleBadge: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(RowHeight)
            .clip(RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        artwork()
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                subtitleBadge?.invoke()
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

/** What the entry is, then who it is by. */
@Composable
private fun librarySubtitle(item: YTItem): String {
    val parts =
        when (item) {
            is SongItem -> {
                listOf(item.artists.displayNames())
            }

            is AlbumItem -> {
                listOf(stringResource(Res.string.album), item.artists.displayNames())
            }

            is ArtistItem -> {
                listOf(stringResource(Res.string.artist))
            }

            is PlaylistItem -> {
                listOf(
                    stringResource(Res.string.playlist),
                    if (item.isLocal) {
                        stringResource(Res.string.you)
                    } else {
                        item.author?.let { ArtistNameAliases.resolve(null, it) }.orEmpty()
                    },
                )
            }

            is PodcastItem -> {
                listOf(
                    stringResource(Res.string.podcast),
                    item.author?.let { ArtistNameAliases.resolve(null, it) }.orEmpty(),
                )
            }

            is EpisodeItem -> {
                listOf(item.author?.displayName.orEmpty())
            }

            else -> {
                emptyList()
            }
        }
    return parts.filter { it.isNotBlank() }.joinToString(" • ")
}
