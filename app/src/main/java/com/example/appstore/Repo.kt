package com.example.appstore

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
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

    /** Последние причины сбоев по источникам — показываются в «Подробностях установки». */
    val diag = java.util.concurrent.ConcurrentHashMap<String, String>()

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

    /**
     * Каталог: витрина страны устройства + витрина США, чтобы находились и приложения,
     * которых нет в местном App Store (например, недоступные в России).
     */
    suspend fun search(term: String, limit: Int = 25): List<StoreApp> {
        val key = "$term|$limit"
        cache[key]?.let { return it }
        val list = withContext(Dispatchers.IO) {
            val lists = ArrayList<List<StoreApp>>()
            var lastError: Exception? = null
            for (c in listOf(country(), "us").distinct()) {
                try {
                    val url = "https://itunes.apple.com/search?term=" + URLEncoder.encode(term, "UTF-8") +
                        "&country=" + c + "&media=software&entity=software&limit=" + limit + "&lang=ru_ru"
                    val arr = JSONObject(getText(url)).optJSONArray("results")
                    lists.add(
                        if (arr == null) emptyList()
                        else (0 until arr.length()).map { parse(arr.getJSONObject(it)) }.filter { it.name.isNotBlank() }
                    )
                } catch (e: Exception) {
                    lastError = e
                }
            }
            if (lists.isEmpty()) throw (lastError ?: IllegalStateException("Нет ответа каталога"))
            // чередуем результаты витрин и убираем повторы
            val seen = HashSet<Long>()
            val out = ArrayList<StoreApp>()
            val maxLen = lists.maxOf { it.size }
            for (i in 0 until maxLen) {
                for (l in lists) {
                    if (i < l.size && seen.add(l[i].id)) out.add(l[i])
                }
            }
            out.take(limit + limit / 2)
        }
        cache[key] = list
        return list
    }

    /** Ручная подборка: для каждого пункта ищем приложение по названию и разработчику, оставляем бесплатные. */
    private val curatedGate = Semaphore(6)

    suspend fun curated(picks: List<AiPick>): List<StoreApp> = coroutineScope {
        picks.map { p ->
            async {
                curatedGate.withPermit {
                    try {
                        val q = p.query.lowercase()
                        search(p.query, 8).firstOrNull { a ->
                            val n = norm(a.name)
                            (n.startsWith(q) || n.contains(q)) &&
                                (p.devHints.isEmpty() || p.devHints.any { h -> a.developer.lowercase().contains(h) })
                        }
                    } catch (e: Exception) {
                        null
                    }
                }
            }
        }.awaitAll().filterNotNull().filter { priceLabel(it) == "ЗАГРУЗИТЬ" }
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

    /**
     * Aptoide: публичный API магазина. Берём только файлы с рангом TRUSTED.
     * Среди совпадений выбираем лучшее: bundle id > имя разработчика в имени пакета > точное название
     * (чтобы не взять клон с тем же названием).
     */
    private fun aptoideMatch(app: StoreApp, n: String): AptoideHit? {
        val q = URLEncoder.encode(n, "UTF-8").replace("+", "%20")
        val json = JSONObject(getText("https://ws75.aptoide.com/api/7/apps/search/query=$q/limit=25"))
        val list = json.optJSONObject("datalist")?.optJSONArray("list") ?: return null
        val devToken = app.developer.lowercase().split(Regex("[^a-z0-9]+")).firstOrNull { it.length >= 3 } ?: ""
        var best: AptoideHit? = null
        var bestScore = 0
        var skipped = 0
        for (i in 0 until list.length()) {
            val o = list.getJSONObject(i)
            val file = o.optJSONObject("file") ?: continue
            val rank = file.optJSONObject("malware")?.optString("rank") ?: ""
            if (!rank.equals("TRUSTED", ignoreCase = true)) {
                skipped++
                continue
            }
            val pkg = o.optString("package")
            val url = file.optString("path").replace("http://", "https://")
            if (pkg.isBlank() || url.isBlank()) continue
            val sameName = norm(o.optString("name")) == n
            val sameBundle = pkg.equals(app.bundleId, ignoreCase = true)
            if (!sameName && !sameBundle) continue
            val devMatch = devToken.isNotEmpty() && pkg.lowercase().contains(devToken)
            val score = (if (sameBundle) 4 else 0) + (if (devMatch) 2 else 0) + (if (sameName) 1 else 0)
            if (score > bestScore) {
                bestScore = score
                best = AptoideHit(
                    pkg = pkg,
                    name = o.optString("name"),
                    url = url,
                    versionName = file.optString("vername").ifBlank { null },
                    versionCode = file.optLong("vercode"),
                    size = file.optLong("filesize"),
                )
            }
        }
        diag["APTOIDE_INFO"] = "результатов ${list.length()}, пропущено по рангу $skipped, подходящее: ${if (best != null) "найдено" else "нет"}"
        return best
    }

    private val resolvedCache = java.util.concurrent.ConcurrentHashMap<Long, Resolved>()

    suspend fun resolve(app: StoreApp): Resolved {
        resolvedCache[app.id]?.let { return it }
        app.aptoide?.let { hit ->
            val r1 = Resolved(null, null, hit, true, null)
            resolvedCache[app.id] = r1
            return r1
        }
        LocalApks.match(app)?.let { l ->
            val r0 = Resolved(null, null, null, true, l)
            resolvedCache[app.id] = r0
            return r0
        }
        val r = withContext(Dispatchers.IO) {
            val n = norm(app.name)
            var errors = 0
            val ap = try {
                aptoideMatch(app, n)
            } catch (e: Exception) {
                errors++
                diag["APTOIDE_INFO"] = "ошибка запроса: " + e.javaClass.simpleName + " " + (e.message ?: "")
                null
            }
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

    private fun headProbe(url: String, pkg: String, vn: String?, vc: Long, tag: String): MirrorStatus {
        val t0 = System.nanoTime()
        val c = open(url, "HEAD")
        try {
            val code = c.responseCode
            val ping = ((System.nanoTime() - t0) / 1_000_000).toInt()
            return when {
                code in 200..299 -> MirrorStatus.Ok(ping, url, vn, vc, pkg, c.contentLengthLong.coerceAtLeast(0L))
                code == 404 -> MirrorStatus.NotListed
                else -> {
                    diag[tag] = "HTTP $code"
                    MirrorStatus.Unavailable
                }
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
            if (code !in 200..299) {
                diag["IZZY"] = "HTTP $code"
                return MirrorStatus.Unavailable
            }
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
                Kind.AUTO, Kind.LOCAL -> MirrorStatus.Unavailable
                Kind.APTOIDE -> {
                    val a = r?.aptoide ?: return@withContext MirrorStatus.NotListed
                    headProbe(a.url, a.pkg, a.versionName, a.versionCode, m.name)
                }
                Kind.FDROID -> {
                    if (m == Mirror.IZZY) {
                        val pkg = r?.fdroidPkg ?: r?.aptoide?.pkg ?: return@withContext MirrorStatus.NotListed
                        izzyProbe(pkg)
                    } else {
                        val pkg = r?.fdroidPkg ?: return@withContext MirrorStatus.NotListed
                        val v = r?.fdVersion ?: return@withContext MirrorStatus.NotListed
                        headProbe("${m.base}/repo/${pkg}_${v.first}.apk", pkg, v.second, v.first, m.name)
                    }
                }
            }
        } catch (e: Exception) {
            diag[m.name] = e.javaClass.simpleName + ": " + (e.message ?: "")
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

    /** Прямой поиск по каталогу Aptoide (публичный API). Только файлы с рангом TRUSTED. */
    suspend fun searchAptoide(term: String, limit: Int = 20): List<StoreApp> = withContext(Dispatchers.IO) {
        try {
            val q = URLEncoder.encode(term, "UTF-8").replace("+", "%20")
            val json = JSONObject(getText("https://ws75.aptoide.com/api/7/apps/search/query=$q/limit=$limit"))
            val list = json.optJSONObject("datalist")?.optJSONArray("list") ?: return@withContext emptyList<StoreApp>()
            val out = ArrayList<StoreApp>()
            for (i in 0 until list.length()) {
                val o = list.getJSONObject(i)
                val file = o.optJSONObject("file") ?: continue
                val rank = file.optJSONObject("malware")?.optString("rank") ?: ""
                if (!rank.equals("TRUSTED", ignoreCase = true)) continue
                val pkg = o.optString("package")
                val url = file.optString("path").replace("http://", "https://")
                if (pkg.isBlank() || url.isBlank()) continue
                val rating = o.optJSONObject("stats")?.optJSONObject("rating")
                val store = o.optJSONObject("store")?.optString("name")?.ifBlank { null } ?: "Aptoide"
                val shots = ArrayList<String>()
                val sa = o.optJSONObject("media")?.optJSONArray("screenshots")
                if (sa != null) {
                    for (j in 0 until sa.length()) {
                        val u = sa.optJSONObject(j)?.optString("url")
                        if (!u.isNullOrBlank()) shots.add(u.replace("http://", "https://"))
                    }
                }
                val hit = AptoideHit(
                    pkg = pkg,
                    name = o.optString("name"),
                    url = url,
                    versionName = file.optString("vername").ifBlank { null },
                    versionCode = file.optLong("vercode"),
                    size = file.optLong("filesize"),
                )
                out.add(
                    StoreApp(
                        id = -((pkg.hashCode().toLong() and 0x7fffffffL) + 1L),
                        bundleId = pkg,
                        name = hit.name,
                        subtitle = store,
                        iconUrl = o.optString("icon").ifBlank { null }?.replace("http://", "https://"),
                        developer = store,
                        genre = "Aptoide",
                        age = "",
                        rating = rating?.optDouble("avg", 0.0) ?: 0.0,
                        ratingCount = rating?.optLong("total", 0L) ?: 0L,
                        screenshots = shots,
                        description = "",
                        releaseNotes = null,
                        version = hit.versionName,
                        updated = null,
                        sizeBytes = hit.size,
                        price = null,
                        languages = emptyList(),
                        aptoide = hit,
                    )
                )
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Отзывы из публичной RSS-ленты App Store. sort: mostrecent | mosthelpful. */
    suspend fun reviews(app: StoreApp, sort: String, page: Int): List<Review> = withContext(Dispatchers.IO) {
        for (c in listOf(country(), "us").distinct()) {
            try {
                val url = "https://itunes.apple.com/$c/rss/customerreviews/page=$page/id=${app.id}/sortby=$sort/json"
                val feed = JSONObject(getText(url)).optJSONObject("feed") ?: continue
                val entry = feed.opt("entry")
                val arr: JSONArray = when (entry) {
                    is JSONArray -> entry
                    is JSONObject -> JSONArray().put(entry)
                    else -> continue
                }
                val out = ArrayList<Review>()
                for (i in 0 until arr.length()) {
                    val e = arr.getJSONObject(i)
                    val rating = e.optJSONObject("im:rating")?.optString("label")?.toIntOrNull() ?: continue
                    out.add(
                        Review(
                            author = e.optJSONObject("author")?.optJSONObject("name")?.optString("label") ?: "",
                            rating = rating,
                            title = e.optJSONObject("title")?.optString("label") ?: "",
                            text = e.optJSONObject("content")?.optString("label") ?: "",
                            date = e.optJSONObject("updated")?.optString("label"),
                        )
                    )
                }
                if (out.isNotEmpty()) return@withContext out
            } catch (e: Exception) {
                // пробуем следующую витрину
            }
        }
        emptyList<Review>()
    }
}

/** Приложения, для которых APK приносит сам пользователь. */
object LocalApks {
    private val list = listOf(
        LocalApk(
            title = "Perplexity",
            devHint = "perplexity",
            pkg = "ai.perplexity.app.android",
            versionName = "2.84.0",
            versionCode = 260596L,
            sizeBytes = 147_788_071L,
            note = "Ваш файл Perplexity_AI.apk (v2.84.0). Подпись не от Perplexity (самоподписанный сертификат «C=EU»), " +
                "похоже на пересобранный APK: проверьте источник. Поверх версии из магазина он не встанет.",
        ),
    )

    fun match(app: StoreApp): LocalApk? = list.firstOrNull {
        app.name.lowercase().startsWith(it.title.lowercase()) && app.developer.lowercase().contains(it.devHint)
    }
}
