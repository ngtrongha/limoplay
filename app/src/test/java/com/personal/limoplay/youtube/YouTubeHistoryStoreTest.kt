package com.personal.limoplay.youtube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class YouTubeHistoryStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun recordPlayedDeduplicatesAndCapsAtMaxHistory() {
        val store = YouTubeHistoryStore(tempFolder.newFile("yt.json"), maxHistory = 3)
        repeat(4) { i ->
            store.recordPlayed(YouTubeItem("https://youtu.be/$i", "Video $i", "Channel", 120L + i))
        }
        val replayed = store.recordPlayed(YouTubeItem("https://youtu.be/2", "Video 2", "Channel", 122L))
        assertEquals(3, replayed.history.size)
        assertEquals("https://youtu.be/2", replayed.history.first().url)
    }

    @Test
    fun toggleFavoriteAddsAndRemovesItem() {
        val store = YouTubeHistoryStore(tempFolder.newFile("yt_fav.json"))
        val item = YouTubeItem("https://youtu.be/abc", "Nhạc Chill", "Limo", 200L)
        val added = store.toggleFavorite(item)
        assertTrue(added.favorites.any { it.url == item.url })
        val removed = store.toggleFavorite(item)
        assertFalse(removed.favorites.any { it.url == item.url })
    }
}
