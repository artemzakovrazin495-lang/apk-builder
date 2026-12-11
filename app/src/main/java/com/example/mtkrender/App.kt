package com.example.mtkrender

import android.app.Application
import android.util.Log

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        MemoryManager.init()
        BackgroundPool.executor.execute {
            Log.i("mtkrender", MemArena.reserve(64))
            Log.i("mtkrender", MemArena.lockAll())
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        MemoryManager.onTrim(level)
    }

    override fun onLowMemory() {
        super.onLowMemory()
        MemoryManager.evictAll()
    }
}
