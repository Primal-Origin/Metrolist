package com.metrolist.desktop.player

import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.playback.PlayingFrom
import com.metrolist.desktop.state.playback.registeredName
import com.metrolist.desktop.state.playback.savedName
import com.metrolist.desktop.state.playback.sharedName
import com.metrolist.desktop.ui.player.coverOnlyHeight
import com.metrolist.desktop.ui.player.stageSize
import com.metrolist.shared.model.AlbumTiny
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.QueuePlaylist
import com.metrolist.shared.model.SongItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExpandedPlayerTest {
    private fun song(
        id: String,
        artist: String = id,
        album: String? = null,
        playlist: String? = null,
    ) = SongItem(
        id = id,
        title = id,
        thumbnail = null,
        artists = listOf(ArtistTiny(id = null, name = artist)),
        album = album?.let { AlbumTiny(id = null, name = it) },
        queuePlaylist = playlist?.let { QueuePlaylist(id = it, title = null) },
    )

    @Test
    fun wideStagePutsControlsBesideTheCover() {
        val size = stageSize(width = 1056.dp, height = 784.dp, ratio = 1f)

        assertTrue(size.sideBySide)
        assertEquals(648.dp, size.coverHeight)
        assertEquals(360.dp, size.controlsWidth)
    }

    @Test
    fun narrowStagePutsControlsBelowTheCover() {
        val size = stageSize(width = 640.dp, height = 720.dp, ratio = 1f)

        assertFalse(size.sideBySide)
        assertEquals(490.dp, size.coverHeight)
    }

    @Test
    fun hiddenPanelKeepsTheCoverCentredOverTheControls() {
        assertFalse(stageSize(width = 1400.dp, height = 784.dp, ratio = 1f, stacked = true).sideBySide)
    }

    @Test
    fun coverFillsTheStageWhenControlsAreInTheBar() {
        assertEquals(600.dp, coverOnlyHeight(width = 1000.dp, height = 600.dp, ratio = 1f))
        assertEquals(400.dp, coverOnlyHeight(width = 400.dp, height = 600.dp, ratio = 1f))
    }

    @Test
    fun registeredPlaylistNamesTheQueue() {
        val songs = listOf(song("a", playlist = "PL1"), song("b", playlist = "PL1"))

        assertEquals("Mix", registeredName(songs, mapOf("PL1" to PlayingFrom.Source("Mix", setOf("a")))))
    }

    @Test
    fun playlistTitleCarriedByTheQueueNeedsNoRegistration() {
        val queued = song("a").copy(queuePlaylist = QueuePlaylist(id = "PL2", title = "Drive"))

        assertEquals("Drive", registeredName(listOf(queued), emptyMap()))
    }

    @Test
    fun collectionHoldingEveryQueuedSongNamesTheQueue() {
        val sources = mapOf("local:liked" to PlayingFrom.Source("Liked", setOf("a", "b", "c")))

        assertEquals("Liked", registeredName(listOf(song("b"), song("a")), sources))
    }

    @Test
    fun savedNameAppliesOnlyWhileItsSongsAreQueued() {
        assertEquals("Mix", savedName(listOf(song("b"), song("a")), "a,b\nMix"))
        assertNull(savedName(listOf(song("a")), "a,b\nMix"))
        assertNull(savedName(listOf(song("a")), ""))
    }

    @Test
    fun unknownCollectionFallsBackToTheSharedAlbumThenArtist() {
        assertEquals("LP", sharedName(listOf(song("a", album = "LP"), song("b", album = "LP"))))
        assertEquals("X", sharedName(listOf(song("a", artist = "X"), song("b", artist = "X"))))
        assertNull(sharedName(listOf(song("a"), song("b"))))
    }
}
