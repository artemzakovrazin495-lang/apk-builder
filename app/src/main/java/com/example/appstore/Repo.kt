package com.example.appstore

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

private fun JSONArray?.strings(): List<String> =
    if (this == null) emptyList() else (0 until length()).map { getString(it) }

object Repo {

    private fun open(url: String, method: String = "GET"): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 8_000
        c.readTimeout = 8_000
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) AppndroidStore/1.0")
        return c
    }

    private fun getText(url: String): String {
        val c = open(url)
        return try {
            c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    private fun country(): String {
        val c = Locale.getDefault().country.lowercase()
        return if (c.length == 2) c else "us"
    }

    private fun parse(o: JSONObject): StoreApp {
        val desc = o.optString("description")
        return StoreApp(
            id = o.optLong("trackId"),
            bundleId = o.optString("bundleId"),
            name = o.optString("trackName"),
            subtitle = desc.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }?.take(80) ?: "",
            iconUrl = o.optString("artworkUrl512").ifBlank { o.optString("artworkUrl100") }.ifBlank { null },
            developer = o.optString("sellerName"),
            genre = o.optString("primaryGenreName"),
            age = o.optString("contentAdvisoryRating"),
            rating = o.optDouble("averageUserRating", 0.0),
            ratingCount = o.optLong("userRatingCount", 0L),
            screenshots = o.optJSONArray("screenshotUrls").strings(),
            description = desc,
            releaseNotes = o.optString("releaseNotes").ifBlank { null },
            version = o.optString("version").ifBlank { null },
            updated = o.optString("currentVersionReleaseDate").ifBlank { null },
            sizeBytes = o.optString("fileSizeBytes").toLongOrNull() ?: 0L,
            price = o.optString("formattedPrice").ifBlank { null },
            languages = o.optJSONArray("languageCodesISO2A").strings(),
        )
    }

    private val cache = HashMap<String, List<StoreApp>>()

    /** Поиск в каталоге App Store (публичный iTunes Search API). */
    suspend fun search(term: String, limit: Int = 25): List<StoreApp> {
        val key = "$term|$limit"
        cache[key]?.let { return it }
        val list = withContext(Dispatchers.IO) {
            val url = "https://itunes.apple.com/search?term=" + URLEncoder.encode(term, "UTF-8") +
                "&country=" + country() + "&media=software&entity=software&limit=" + limit + "&lang=ru_ru"
            val arr = JSONObject(getText(url)).optJSONArray("results") ?: return@withContext emptyList<StoreApp>()
            (0 until arr.length()).map { parse(arr.getJSONObject(it)) }.filter { it.name.isNotBlank() }
        }
        cache[key] = list
        return list
    }

    private fun norm(s: String) = s.lowercase().substringBefore(":").substringBefore(" - ").trim()

    /** Ищет Android-версию в F-Droid по точному названию. Не нашли — null. */
    suspend fun resolveAndroidPackage(app: StoreApp): String? = withContext(Dispatchers.IO) {
        try {
            val n = norm(app.name)
            val json = JSONObject(getText("https://search.f-droid.org/api/search_apps?q=" + URLEncoder.encode(n, "UTF-8")))
            val arr = json.optJSONArray("apps") ?: return@withContext null
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (norm(o.optString("name")) == n) {
                    return@withContext o.optString("url").trimEnd('/').substringAfterLast('/').ifBlank { null }
                }
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    private fun fdroidLike(apiBase: String, repoBase: String, pkg: String): MirrorStatus {
        val t0 = System.nanoTime()
        val c = open("$apiBase/api/v1/packages/$pkg")
        try {
            val code = c.responseCode
            val ping = ((System.nanoTime() - t0) / 1_000_000).toInt()
            if (code == 404) return MirrorStatus.NotListed
            if (code !in 200..299) return MirrorStatus.Unavailable
            val o = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val vc = o.optLong("suggestedVersionCode", 0)
            var vn: String? = null
            val arr = o.optJSONArray("packages")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val p = arr.getJSONObject(i)
                    if (p.optLong("versionCode") == vc) vn = p.optString("versionName")
                }
            }
            return if (vc > 0) MirrorStatus.Ok(ping, "$repoBase/${pkg}_$vc.apk", vn, vc) else MirrorStatus.NotListed
        } finally {
            c.disconnect()
        }
    }

    suspend fun probe(m: Mirror, app: StoreApp, androidPkg: String?): MirrorStatus = withContext(Dispatchers.IO) {
        try {
            when (m) {
                Mirror.GOOGLE_PLAY -> {
                    val t0 = System.nanoTime()
                    val q = URLEncoder.encode(app.name, "UTF-8")
                    val c = open("https://play.google.com/store/search?q=$q&c=apps", "HEAD")
                    val code = c.responseCode
                    c.disconnect()
                    val ping = ((System.nanoTime() - t0) / 1_000_000).toInt()
                    if (code in 200..399) MirrorStatus.Ok(ping, null, null, 0) else MirrorStatus.Unavailable
                }
                Mirror.FDROID ->
                    if (androidPkg == null) MirrorStatus.NotListed
                    else fdroidLike("https://f-droid.org", "https://f-droid.org/repo", androidPkg)
                Mirror.IZZY ->
                    if (androidPkg == null) MirrorStatus.NotListed
                    else fdroidLike("https://apt.izzysoft.de/fdroid", "https://apt.izzysoft.de/fdroid/repo", androidPkg)
                Mirror.AUTO -> MirrorStatus.Unavailable
            }
        } catch (e: Exception) {
            MirrorStatus.Unavailable
        }
    }

    suspend fun apkSize(url: String): Long = withContext(Dispatchers.IO) {
        try {
            val c = open(url, "HEAD")
            try {
                c.contentLengthLong.coerceAtLeast(0L)
            } finally {
                c.disconnect()
            }
        } catch (e: Exception) {
            0L
        }
    }
}
