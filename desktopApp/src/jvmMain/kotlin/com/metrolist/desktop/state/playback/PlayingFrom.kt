package com.metrolist.desktop.state.playback

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.playback.MusicQueueEntry
import com.metrolist.shared.playback.QUEUE_SOURCE_ADDED_MANUALLY
import com.metrolist.shared.playback.isRecommendationGeneratedQueueSource

/**
 * Names the collection the queue was started from, for the "Playing from" line. Desktop playback does not keep
 * that name, so the collection screens register what they show and a new queue is matched against it.
 */
internal object PlayingFrom {
    class Source(
        val name: String,
        val songIds: Set<String>,
    )

    private const val MAX_SOURCES = 16
    private val sources = LinkedHashMap<String, Source>()
    private var resolvedKey = -1L
    private var resolvedName: String? = null

    /** Changes on every registration, so a name that was unknown can be looked up again. */
    var revision by mutableIntStateOf(0)
        private set

    fun register(
        id: String,
        name: String,
        songs: List<SongItem>,
    ) {
        if (name.isBlank() || songs.isEmpty()) return
        val key = id.removePrefix("VL")
        sources.remove(key)
        sources[key] = Source(name, songs.mapTo(hashSetOf()) { it.id })
        while (sources.size > MAX_SOURCES) sources.remove(sources.keys.first())
        revision++
    }

    /** The name is kept for as long as the queue lives, so browsing other collections does not rename it. */
    fun nameFor(entries: List<MusicQueueEntry>): String? {
        val own = entries.filter { isFromCollection(it.song) }
        val key = own.minOfOrNull { it.key } ?: return null
        if (key != resolvedKey || resolvedName == null) {
            resolvedKey = key
            resolvedName = playingFromName(own.map { it.song }, sources)
        }
        return resolvedName
    }

    private fun isFromCollection(song: SongItem): Boolean =
        !song.queueSourceTitle.isRecommendationGeneratedQueueSource() && song.queueSourceTitle != QUEUE_SOURCE_ADDED_MANUALLY
}

/** [songs] are the queued songs that neither autoplay nor the user added. */
internal fun playingFromName(
    songs: List<SongItem>,
    sources: Map<String, PlayingFrom.Source>,
): String? {
    songs.firstNotNullOfOrNull { it.queuePlaylistId }?.let { id -> sources[id]?.let { return it.name } }
    if (songs.size < 2) return null
    sources.values.lastOrNull { source -> songs.all { it.id in source.songIds } }?.let { return it.name }
    songs
        .map { it.album?.name }
        .distinct()
        .singleOrNull()
        ?.let { return it }
    return songs.map { it.artists.firstOrNull()?.name }.distinct().singleOrNull()
}
