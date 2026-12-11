package com.example.mtkrender

import android.graphics.Bitmap
import android.util.LruCache

/** Кэш битмапов с жёстким лимитом и реакцией на onTrimMemory. Хранит только Bitmap, без ссылок на Context/Activity. */
object MemoryManager {
    @Volatile private var cache: LruCache<String, Bitmap>? = null

    fun init() {
        val budget = (Runtime.getRuntime().maxMemory() / 6).toInt()
        cache = object : LruCache<String, Bitmap>(budget) {
            override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
        }
    }

    fun get(key: String): Bitmap? = cache?.get(key)
    fun put(key: String, bmp: Bitmap) { cache?.put(key, bmp) }
    fun evictAll() { cache?.evictAll() }

    fun onTrim(level: Int) {
        val c = cache ?: return
        when {
            level >= 40 -> c.evictAll()                    // TRIM_MEMORY_BACKGROUND и выше
            level >= 15 -> c.trimToSize(c.size() / 2)      // RUNNING_CRITICAL / UI_HIDDEN
            level >= 10 -> c.trimToSize(c.size() * 3 / 4)  // RUNNING_LOW
        }
    }
}
