package com.example.mtkrender

import android.content.Context
import android.os.PerformanceHintManager

/** ADPF: сообщает системе реальную нагрузку, чтобы DVFS/планировщик MediaTek вовремя поднимал частоты. */
class PerfHint(private val ctx: Context) {
    private var session: PerformanceHintManager.Session? = null

    fun start(tids: IntArray, targetNs: Long) {
        val m = ctx.getSystemService(PerformanceHintManager::class.java) ?: return
        session = runCatching { m.createHintSession(tids, targetNs) }.getOrNull()
    }

    fun report(actualNs: Long) {
        if (actualNs > 0) session?.reportActualWorkDuration(actualNs)
    }

    fun stop() { session?.close(); session = null }
}
