package com.example.appstore

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Открытый каталог F-Droid: поиск + ссылка на APK. */
object FDroidApi {

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 15_000
        c.setRequestProperty("User-Agent", "AppndroidStore/1.0")
        return try {
            c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    suspend fun search(q: String): List<StoreApp> = withContext(Dispatchers.IO) {
        val json = JSONObject(get("https://search.f-droid.org/api/search_apps?q=" + URLEncoder.encode(q, "UTF-8")))
        val arr = json.optJSONArray("apps") ?: return@withContext emptyList()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            // url вида https://f-droid.org/en/packages/<package>/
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

    suspend fun details(app: StoreApp): AppDetails = withContext(Dispatchers.IO) {
        val o = JSONObject(get("https://f-droid.org/api/v1/packages/${app.packageName}"))
        val code = o.optLong("suggestedVersionCode", 0)
        var versionName: String? = null
        val pk = o.optJSONArray("packages")
        if (pk != null) {
            for (i in 0 until pk.length()) {
                val p = pk.getJSONObject(i)
                if (p.optLong("versionCode") == code) versionName = p.optString("versionName")
            }
        }
        AppDetails(
            versionName = versionName,
            apkUrl = if (code > 0) "https://f-droid.org/repo/${app.packageName}_$code.apk" else null,
        )
    }
}
