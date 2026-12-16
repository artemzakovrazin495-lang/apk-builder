package com.horic.store

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class FdroidRepository {
    private val client = OkHttpClient.Builder()
        .callTimeout(90, TimeUnit.SECONDS)
        .build()
    private val indexUrl = "https://f-droid.org/repo/index-v1.json"
    private val repo = "https://f-droid.org/repo/"

    fun loadCatalog(): List<AppInfo> {
        val request = Request.Builder().url(indexUrl).header("User-Agent", "HoricStore/1.0").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("F-Droid вернул HTTP ${response.code}")
            val body = response.body?.string() ?: error("Пустой ответ каталога")
            val root = JSONObject(body)
            val apps = root.getJSONArray("apps")
            val result = ArrayList<AppInfo>(apps.length())
            for (i in 0 until apps.length()) {
                val item = apps.optJSONObject(i) ?: continue
                val packageName = item.optString("packageName")
                if (packageName.isBlank()) continue
                val versions = root.optJSONObject("packages")?.optJSONArray(packageName)
                val latest = if (versions != null && versions.length() > 0) versions.optJSONObject(0) else null
                val icon = item.optString("icon").takeIf { it.isNotBlank() && it != "null" }?.let { repo + it }
                val apk = latest?.optString("apkName")?.takeIf { it.isNotBlank() && it != "null" }?.let { repo + it }
                val summary = item.optString("summary").ifBlank { item.optString("description").take(150) }
                result.add(
                    AppInfo(
                        packageName = packageName,
                        name = item.optString("name").ifBlank { packageName },
                        summary = summary,
                        description = item.optString("description").ifBlank { summary },
                        iconUrl = icon,
                        author = item.optString("authorName").ifBlank { "Не указан" },
                        version = latest?.optString("versionName")?.ifBlank { "Неизвестно" } ?: "Неизвестно",
                        apkUrl = apk,
                        size = latest?.optLong("size") ?: 0L,
                        updated = item.optString("lastUpdated").ifBlank { "Не указана" }
                    )
                )
            }
            return result.sortedBy { it.name.lowercase() }
        }
    }
}
