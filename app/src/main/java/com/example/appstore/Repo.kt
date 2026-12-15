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

    // ───────── Каталог (App Store, публичный iTunes Search API) ─────────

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

    // ───────── Поиск Android-версии ─────────

    private fun norm(s: String) = s.lowercase().substringBefore(":").substringBefore(" - ").trim()

    /** F-Droid: точное совпадение названия. */
    private fun fdroidMatch(n: String): String? {
        val json = JSONObject(getText("https://search.f-droid.org/api/search_apps?q=" + URLEncoder.encode(n, "UTF-8")))
        val arr = json.optJSONArray("apps") ?: return null
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (norm(o.optString("name")) == n) {
                return o.optString("url").trimEnd('/').substringAfterLast('/').ifBlank { null }
            }
        }
        return null
    }

    /** Версия приложения в F-Droid: (versionCode, versionName). */
    private fun fdroidVersion(pkg: String): Pair<Long, String?>? {
        val c = open("https://f-droid.org/api/v1/packages/$pkg")
        try {
            if (c.responseCode !in 200..299) return null
            val o = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val vc = o.optLong("suggestedVersionCode", 0)
            if (vc <= 0) return null
            var vn: String? = null
            val arr = o.optJSONArray("packages")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val p = arr.getJSONObject(i)
                    if (p.optLong("versionCode") == vc) vn = p.optString("versionName")
                }
            }
            return vc to vn
        } finally {
            c.disconnect()
        }
    }

    /** Aptoide: публичный API магазина. Берём только файлы с рангом TRUSTED и совпадением названия или bundle id. */
    private fun aptoideMatch(app: StoreApp, n: String): AptoideHit? {
        val q = URLEncoder.encode(n, "UTF-8").replace("+", "%20")
        val json = JSONObject(getText("https://ws75.aptoide.com/api/7/apps/search/query=$q/limit=10"))
        val list = json.optJSONObject("datalist")?.optJSONArray("list") ?: return null
        var best: AptoideHit? = null
        for (i in 0 until list.length()) {
            val o = list.getJSONObject(i)
            val file = o.optJSONObject("file") ?: continue
            val rank = file.optJSONObject("malware")?.optString("rank") ?: ""
            if (!rank.equals("TRUSTED", ignoreCase = true)) continue
            val pkg = o.optString("package")
            val url = file.optString("path").replace("http://", "https://")
            if (pkg.isBlank() || url.isBlank()) continue
            val sameName = norm(o.optString("name")) == n
            val sameBundle = pkg.equals(app.bundleId, ignoreCase = true)
            if (!sameName && !sameBundle) continue
            val hit = AptoideHit(
                pkg = pkg,
                name = o.optString("name"),
                url = url,
                versionName = file.optString("vername").ifBlank { null },
                versionCode = file.optLong("vercode"),
                size = file.optLong("filesize"),
            )
            if (sameBundle) return hit
            if (best == null) best = hit
        }
        return best
    }

    private val resolvedCache = java.util.concurrent.ConcurrentHashMap<Long, Resolved>()

    suspend fun resolve(app: StoreApp): Resolved {
        resolvedCache[app.id]?.let { return it }
        val r = withContext(Dispatchers.IO) {
            val n = norm(app.name)
            var errors = 0
            val ap = try { aptoideMatch(app, n) } catch (e: Exception) { errors++; null }
            var fdPkg: String? = try { fdroidMatch(n) } catch (e: Exception) { errors++; null }
            var ver: Pair<Long, String?>? = try { fdPkg?.let { fdroidVersion(it) } } catch (e: Exception) { null }
            if (ver == null) {
                // пробуем пакет из Aptoide и bundle id как возможные имена пакета в F-Droid
                for (cand in listOfNotNull(ap?.pkg, app.bundleId)) {
                    val v = try { fdroidVersion(cand) } catch (e: Exception) { null }
                    if (v != null) {
                        fdPkg = cand
                        ver = v
                        break
                    }
                }
            }
            Resolved(if (ver != null) fdPkg else null, ver, ap, complete = errors < 2)
        }
        if (r.complete) resolvedCache[app.id] = r
        return r
    }

    // ───────── Проверка источников: пинг + наличие APK ─────────

    private fun headProbe(url: String, pkg: String, vn: String?, vc: Long): MirrorStatus {
        val t0 = System.nanoTime()
        val c = open(url, "HEAD")
        try {
            val code = c.responseCode
            val ping = ((System.nanoTime() - t0) / 1_000_000).toInt()
            return when {
                code in 200..299 -> MirrorStatus.Ok(ping, url, vn, vc, pkg, c.contentLengthLong.coerceAtLeast(0L))
                code == 404 -> MirrorStatus.NotListed
                else -> MirrorStatus.Unavailable
            }
        } finally {
            c.disconnect()
        }
    }

    /** IzzyOnDroid: версию берём из его собственного API. */
    private fun izzyProbe(pkg: String): MirrorStatus {
        val t0 = System.nanoTime()
        val c = open("https://apt.izzysoft.de/fdroid/api/v1/packages/$pkg")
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
            return if (vc > 0) {
                MirrorStatus.Ok(ping, "https://apt.izzysoft.de/fdroid/repo/${pkg}_$vc.apk", vn, vc, pkg)
            } else {
                MirrorStatus.NotListed
            }
        } finally {
            c.disconnect()
        }
    }

    suspend fun probe(m: Mirror, r: Resolved?): MirrorStatus = withContext(Dispatchers.IO) {
        try {
            when (m.kind) {
                Kind.AUTO -> MirrorStatus.Unavailable
                Kind.APTOIDE -> {
                    val a = r?.aptoide ?: return@withContext MirrorStatus.NotListed
                    headProbe(a.url, a.pkg, a.versionName, a.versionCode)
                }
                Kind.FDROID -> {
                    if (m == Mirror.IZZY) {
                        val pkg = r?.fdroidPkg ?: r?.aptoide?.pkg ?: return@withContext MirrorStatus.NotListed
                        izzyProbe(pkg)
                    } else {
                        val pkg = r?.fdroidPkg ?: return@withContext MirrorStatus.NotListed
                        val v = r?.fdVersion ?: return@withContext MirrorStatus.NotListed
                        headProbe("${m.base}/repo/${pkg}_${v.first}.apk", pkg, v.second, v.first)
                    }
                }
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
