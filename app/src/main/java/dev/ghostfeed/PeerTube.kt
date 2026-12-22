package dev.ghostfeed

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.*
import org.json.JSONObject

object PeerTube {
    private const val BASE = "https://framatube.org/api/v1"

    private fun get(path: String): JSONObject {
        val c = URL(BASE + path).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 10_000
        return try {
            JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        } finally {
            c.disconnect()
        }
    }

    suspend fun load(): List<Video> = withContext(Dispatchers.IO) {
        val data = get("/videos?count=15&sort=-publishedAt&nsfw=false").getJSONArray("data")
        (0 until data.length()).map { i ->
            val id = data.getJSONObject(i).getString("uuid")
            async { runCatching { details(id) }.getOrNull() }
        }.awaitAll().filterNotNull()
    }

    private fun details(id: String): Video? {
        val o = get("/videos/$id")
        val hls = o.optJSONArray("streamingPlaylists")?.optJSONObject(0)?.optString("playlistUrl")
        val file = o.optJSONArray("files")?.optJSONObject(0)?.optString("fileUrl")
        val url = hls?.takeIf { it.isNotBlank() } ?: file?.takeIf { it.isNotBlank() } ?: return null
        val tags = o.optJSONArray("tags")
        return Video(
            title = o.getString("name"),
            author = o.getJSONObject("account").getString("displayName"),
            tags = (0 until (tags?.length() ?: 0)).map { tags!!.getString(it) }.toSet(),
            url = url
        )
    }
}
