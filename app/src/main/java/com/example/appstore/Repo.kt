package com.example.appstore

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Каталог F-Droid + проверка зеркал (Google Play, F-Droid, IzzyOnDroid). */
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

    private suspend fun fdroidSearch(q: String): List<StoreApp> {
        val json = JSONObject(getText("https://search.f-droid.org/api/search_apps?q=" + URLEncoder.encode(q, "UTF-8")))
        val arr = json.optJSONArray("apps") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val pkg = o.optString("url").trimEnd('/').substringAfterLast('/')
            if (pkg.isBlank()) null else StoreApp(
                packageName = pkg,
                name = o.optString("name"),
                summary = o.optString("summary"),
                iconUrl = o.optString("icon").ifBlank { null },
                license = o.optString("license").ifBlank { null },
            )
        }
    }

    /** IzzyOnDroid publishes a standard F-Droid v1 repository index. */
    private suspend fun izzySearch(q: String): List<StoreApp> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(getText("https://apt.izzysoft.de/fdroid/repo/index-v1.json"))
            val apps = root.optJSONArray("apps") ?: return@withContext emptyList()
            val needle = q.trim().lowercase()
            (0 until apps.length()).mapNotNull { i ->
                val o = apps.optJSONObject(i) ?: return@mapNotNull null
                val pkg = o.optString("packageName")
                val name = o.optString("name")
                val summaryValue = o.opt("summary")
                val summary = when (summaryValue) {
                    is JSONObject -> summaryValue.optString("en-US").ifBlank { summaryValue.optString("en") }
                    else -> summaryValue?.toString().orEmpty()
                }
                val iconValue = o.opt("icon")
                val iconPath = when (iconValue) {
                    is JSONObject -> iconValue.optString("en-US").ifBlank { iconValue.optString("en") }
                    else -> iconValue?.toString().orEmpty()
                }
                val haystack = "$name $summary $pkg".lowercase()
                if (pkg.isBlank() || (needle.isNotBlank() && !haystack.contains(needle))) null
                else StoreApp(
                    packageName = pkg,
                    name = name.ifBlank { pkg },
                    summary = summary,
                    iconUrl = iconPath.takeIf { it.isNotBlank() }?.let {
                        if (it.startsWith("http")) it else "https://apt.izzysoft.de/fdroid/repo/$it"
                    },
                    license = o.optString("license").ifBlank { null },
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private val excludedCatalogTerms = listOf(
        "adult", "porn", "xxx", "casino", "gambling", "betting",
        "sportsbook", "slot machine", "dating", "mod apk", "cracked apk",
        "premium unlocked", "cheat menu"
    )

    private fun isSuitable(app: StoreApp): Boolean {
        val text = "${app.name} ${app.summary} ${app.packageName}".lowercase()
        if (app.name.isBlank() || app.summary.isBlank()) return false
        return excludedCatalogTerms.none { text.contains(it) }
    }

    private fun relevance(app: StoreApp, query: String): Int {
        val q = query.trim().lowercase()
        if (q.isBlank()) return 0
        val name = app.name.lowercase()
        val summary = app.summary.lowercase()
        val pkg = app.packageName.lowercase()
        val tokens = q.split(Regex("[^\\\\p{L}\\\\p{N}]+")).filter { it.length >= 2 }.distinct()
        var score = 0
        if (name == q) score += 100
        if (name.startsWith(q)) score += 35
        if (name.contains(q)) score += 25
        if (summary.contains(q)) score += 8
        tokens.forEach { token ->
            if (name.contains(token)) score += 12
            if (summary.contains(token)) score += 4
            if (pkg.contains(token)) score += 2
        }
        return score
    }

    suspend fun search(q: String): List<StoreApp> = withContext(Dispatchers.IO) {
        val fdroid = async { runCatching { fdroidSearch(q) }.getOrDefault(emptyList()) }
        val izzy = async { izzySearch(q) }
        (fdroid.await() + izzy.await())
            .distinctBy { it.packageName }
            .filter(::isSuitable)
            .map { it to relevance(it, q) }
            .filter { q.isBlank() || it.second > 0 }
            .sortedByDescending { it.second }
            .take(60)
            .map { it.first }
    }

    private val shotCache = HashMap<String, List<String>>()
    private val shotGate = Semaphore(3)

    /** Скриншоты берём со страницы приложения на f-droid.org. */
    suspend fun screenshots(pkg: String): List<String> {
        shotCache[pkg]?.let { return it }
        val list = shotGate.withPermit {
            withContext(Dispatchers.IO) {
                try {
                    val html = getText("https://f-droid.org/en/packages/$pkg/")
                    Regex("""(?:https://f-droid\.org)?/repo/[^"'\s>]+/phoneScreenshots/[^"'\s>]+""")
                        .findAll(html)
                        .map { if (it.value.startsWith("/")) "https://f-droid.org" + it.value else it.value }
                        .distinct()
                        .toList()
                } catch (e: Exception) {
                    emptyList()
                }
            }
        }
        shotCache[pkg] = list
        return list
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

    suspend fun probe(m: Mirror, pkg: String): MirrorStatus = withContext(Dispatchers.IO) {
        try {
            when (m) {
                Mirror.GOOGLE_PLAY -> {
                    val t0 = System.nanoTime()
                    val c = open("https://play.google.com/store/apps/details?id=$pkg", "HEAD")
                    val code = c.responseCode
                    c.disconnect()
                    val ping = ((System.nanoTime() - t0) / 1_000_000).toInt()
                    when (code) {
                        in 200..399 -> MirrorStatus.Ok(ping, null, null, 0)
                        404 -> MirrorStatus.NotListed
                        else -> MirrorStatus.Unavailable
                    }
                }
                Mirror.FDROID -> fdroidLike("https://f-droid.org", "https://f-droid.org/repo", pkg)
                Mirror.IZZY -> fdroidLike("https://apt.izzysoft.de/fdroid", "https://apt.izzysoft.de/fdroid/repo", pkg)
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
