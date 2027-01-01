/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SearchRankingTest {
    @Test
    fun findsASongByNameAndAMisspeltArtist() {
        assertNotNull(SearchRanking("mood 24kgolden").score("Mood (feat. iann dior)", "24kGoldn"))
        assertNotNull(SearchRanking("save your tears weekend").score("Save Your Tears", "The Weeknd"))
        assertNotNull(SearchRanking("heatwaves glas animls").score("Heat Waves", "Glass Animals"))
    }

    @Test
    fun forgivesOneWrongWordOnlyInLongerQueries() {
        assertNotNull(SearchRanking("heat waves drake").score("Heat Waves", "Glass Animals"))
        assertNull(SearchRanking("heat drake").score("Heat Waves", "Glass Animals"))
        assertNull(SearchRanking("older").score("Heat Waves", "Glass Animals"))
    }

    @Test
    fun ranksTheCloserTitleFirst() {
        val ranking = SearchRanking("older")
        val exact = ranking.score("older", "Isabel LaRosa")!!
        val loose = ranking.score("Colder", "Someone")!!
        assertTrue(exact > loose)
    }

    @Test
    fun findsAHalfTypedArtistWithoutMatchingAcrossWords() {
        assertNotNull(SearchRanking("devil barr").score("Devil", "Barren Gates"))
        assertNull(SearchRanking("devil").score("Casa de Vidro", "VALORANT"))
    }

    @Test
    fun readsPlayCounts() {
        assertEquals(195_000_000L, playCountOf("195m plays"))
        assertEquals(1_200_000L, playCountOf("1.2M views"))
        assertEquals(1_234L, playCountOf("1,234 plays"))
        assertEquals(0L, playCountOf(null))
    }
}
