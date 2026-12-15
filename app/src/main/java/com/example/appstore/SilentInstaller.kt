package com.example.appstore

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.File
import java.util.concurrent.TimeUnit

/** Установка без окна подтверждения: через Shizuku или root. Иначе — false (нужен обычный установщик). */
object SilentInstaller {

    fun shizukuRunning(): Boolean = try { Shizuku.pingBinder() } catch (e: Throwable) { false }

    fun shizukuReady(): Boolean = try {
        shizukuRunning() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (e: Throwable) { false }

    fun requestShizuku() {
        try { Shizuku.requestPermission(1001) } catch (_: Throwable) { }
    }

    /** Блокирующая проверка (вызывает su) — только из фонового потока. */
    fun rootReady(): Boolean = try {
        val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
        p.waitFor(3, TimeUnit.SECONDS) && p.inputStream.bufferedReader().readText().contains("uid=0")
    } catch (e: Throwable) { false }

    /** true = установлено без окна; false = нужен обычный установщик. */
    suspend fun install(ctx: Context, apk: File, engine: String): Boolean = withContext(Dispatchers.IO) {
        when (engine) {
            "shizuku" -> shizuku(ctx, apk)
            "root" -> root(ctx, apk)
            "auto" -> when {
                shizukuReady() -> shizuku(ctx, apk)
                rootReady() -> root(ctx, apk)
                else -> false
            }
            else -> false
        }
    }

    private fun newShizukuProcess(cmd: Array<String>): Process {
        val m = Shizuku::class.java.getDeclaredMethod(
            "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java
        )
        m.isAccessible = true
        return m.invoke(null, cmd, null, null) as Process
    }

    // pm install от имени shell. APK передаём через stdin (-S), потому что shell не читает приватный cache приложения.
    private fun shizuku(ctx: Context, apk: File): Boolean = try {
        if (!shizukuReady()) {
            requestShizuku()
            false
        } else {
            val p = newShizukuProcess(arrayOf("sh", "-c", "pm install -r -i ${ctx.packageName} -S ${apk.length()}"))
            apk.inputStream().use { it.copyTo(p.outputStream) }
            p.outputStream.flush()
            p.outputStream.close()
            val out = p.inputStream.bufferedReader().readText()
            p.waitFor()
            out.contains("Success")
        }
    } catch (e: Throwable) { false }

    private fun root(ctx: Context, apk: File): Boolean = try {
        val p = Runtime.getRuntime().exec(
            arrayOf("su", "-c", "pm install -r -i ${ctx.packageName} '${apk.absolutePath}'")
        )
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor()
        out.contains("Success")
    } catch (e: Throwable) { false }
}
