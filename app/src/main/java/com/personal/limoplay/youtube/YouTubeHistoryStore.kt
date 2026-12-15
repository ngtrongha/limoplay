package com.personal.limoplay.youtube

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Local JSON store for YouTube watch history (max 50) and favorites.
 */
class YouTubeHistoryStore(private val file: File, private val maxHistory: Int = 50) {

    data class Snapshot(
        val history: List<YouTubeItem>,
        val favorites: List<YouTubeItem>
    )

    @Synchronized
    fun load(): Snapshot {
        if (!file.exists()) return Snapshot(emptyList(), emptyList())
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            Snapshot(
                history = decodeList(root.optJSONArray("history")),
                favorites = decodeList(root.optJSONArray("favorites"))
            )
        }.getOrDefault(Snapshot(emptyList(), emptyList()))
    }

    @Synchronized
    fun recordPlayed(item: YouTubeItem): Snapshot {
        val current = load()
        val updatedHistory = (listOf(item) + current.history.filterNot { it.url == item.url }).take(maxHistory)
        val next = current.copy(history = updatedHistory)
        save(next)
        return next
    }

    @Synchronized
    fun toggleFavorite(item: YouTubeItem): Snapshot {
        val current = load()
        val exists = current.favorites.any { it.url == item.url }
        val updatedFavorites = if (exists) {
            current.favorites.filterNot { it.url == item.url }
        } else {
            listOf(item) + current.favorites
        }
        val next = current.copy(favorites = updatedFavorites)
        save(next)
        return next
    }

    private fun save(snapshot: Snapshot) {
        file.parentFile?.mkdirs()
        val root = JSONObject()
        root.put("history", encodeList(snapshot.history))
        root.put("favorites", encodeList(snapshot.favorites))
        file.writeText(root.toString(), Charsets.UTF_8)
    }

    private fun encodeList(items: List<YouTubeItem>): JSONArray = JSONArray().apply {
        items.forEach { item ->
            put(
                JSONObject().apply {
                    put("url", item.url)
                    put("title", item.title)
                    put("uploader", item.uploader)
                    put("durationSec", item.durationSec)
                }
            )
        }
    }

    private fun decodeList(arr: JSONArray?): List<YouTubeItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url", "")
                if (url.isBlank()) continue
                add(
                    YouTubeItem(
                        url = url,
                        title = obj.optString("title", ""),
                        uploader = obj.optString("uploader", ""),
                        durationSec = obj.optLong("durationSec", 0L)
                    )
                )
            }
        }
    }
}
