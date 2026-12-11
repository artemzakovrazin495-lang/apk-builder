package com.example.mtkrender

import android.os.Process
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Тяжёлая фоновая работа (декодинг, сеть, парсинг) идёт на самых медленных ядрах
 * с низким приоритетом, чтобы быстрые ядра оставались свободны для render-потока.
 */
object BackgroundPool {
    val executor: ExecutorService = Executors.newFixedThreadPool(2) { worker ->
        Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            Native.setAffinity(Process.myTid(), false)
            worker.run()
        }, "bg-efficiency")
    }
}
