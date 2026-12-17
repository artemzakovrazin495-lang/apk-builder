package com.example.appstore

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("store", Context.MODE_PRIVATE)

    fun recents(c: Context): List<String> =
        (sp(c).getString("recents", "") ?: "").split("\n").filter { it.isNotBlank() }

    fun addRecent(c: Context, q: String) {
        val l = (listOf(q) + recents(c).filter { !it.equals(q, ignoreCase = true) }).take(8)
        sp(c).edit().putString("recents", l.joinToString("\n")).apply()
    }

    fun clearRecents(c: Context) = sp(c).edit().remove("recents").apply()

    fun lang(c: Context): String = sp(c).getString("lang", "ru") ?: "ru"
    fun setLang(c: Context, tag: String) = sp(c).edit().putString("lang", tag).apply()

    fun favLangs(c: Context): List<String> =
        (sp(c).getString("favs", "ru,en") ?: "").split(",").filter { it.isNotBlank() }

    fun setFavLangs(c: Context, l: List<String>) = sp(c).edit().putString("favs", l.joinToString(",")).apply()

    fun engine(c: Context): String = sp(c).getString("engine", "auto") ?: "auto"
    fun setEngine(c: Context, e: String) = sp(c).edit().putString("engine", e).apply()

    fun onlyAvailable(c: Context): Boolean = sp(c).getBoolean("only", true)
    fun setOnlyAvailable(c: Context, v: Boolean) = sp(c).edit().putBoolean("only", v).apply()

    fun localApk(c: Context, pkg: String): String? = sp(c).getString("local_$pkg", null)
    fun setLocalApk(c: Context, pkg: String, uri: String?) {
        val e = sp(c).edit()
        if (uri == null) e.remove("local_$pkg") else e.putString("local_$pkg", uri)
        e.apply()
    }

    fun lens(c: Context): String = sp(c).getString("lens", "GLASS") ?: "GLASS"
    fun setLens(c: Context, v: String) = sp(c).edit().putString("lens", v).apply()
}
