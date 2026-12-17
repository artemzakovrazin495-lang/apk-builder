package com.example.appstore

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.File
import java.util.concurrent.TimeUnit

sealed class SilentResult {
    object Success : SilentResult()
    data class Failed(val message: String) : SilentResult()
    object NotAvailable : SilentResult()
}

/** Установка без окна подтверждения: через Shizuku или root. */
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

    private fun hint(out: String): String = when {
        out.contains("INCOMPATIBLE", true) || out.contains("signatures do not match", true) ->
            "\nПодпись файла отличается от уже установленной версии. Удалите установленную версию " +
                "(данные приложения пропадут) и повторите."
        out.contains("USER_RESTRICTED", true) || out.contains("USB", true) || out.contains("canceled by user", true) ->
            "\nПрошивка требует подтверждение «Установка через USB». В «Для разработчиков» включите " +
                "«Установка через USB» (на ColorOS / realme / OnePlus — «Отключить контроль разрешений») и повторите."
        else -> ""
    }

    suspend fun install(ctx: Context, apk: File, engine: String): SilentResult = withContext(Dispatchers.IO) {
        when (engine) {
            "shizuku" ->
                if (shizukuReady()) runShizuku(ctx, apk)
                else {
                    requestShizuku()
                    SilentResult.Failed("Shizuku не запущен или нет разрешения. Откройте Shizuku, запустите его и разрешите доступ этому приложению.")
                }
            "root" ->
                if (rootReady()) runRoot(ctx, apk) else SilentResult.Failed("Root недоступен")
            "auto" -> when {
                shizukuReady() -> runShizuku(ctx, apk)
                rootReady() -> runRoot(ctx, apk)
                else -> SilentResult.NotAvailable
            }
            else -> SilentResult.NotAvailable
        }
    }

    // Shizuku API 13: newProcess приватный — вызываем через рефлексию.
    private fun newShizukuProcess(cmd: Array<String>): Process {
        val m = Shizuku::class.java.getDeclaredMethod(
            "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java
        )
        m.isAccessible = true
        return m.invoke(null, cmd, null, null) as Process
    }

    // pm install от имени shell. APK передаём через stdin (-S), потому что shell не читает приватный cache приложения.
    private fun runShizuku(ctx: Context, apk: File): SilentResult = try {
        val p = newShizukuProcess(arrayOf("sh", "-c", "pm install -r -i ${ctx.packageName} -S ${apk.length()}"))
        apk.inputStream().use { it.copyTo(p.outputStream) }
        p.outputStream.flush()
        p.outputStream.close()
        val out = p.inputStream.bufferedReader().readText()
        val err = p.errorStream.bufferedReader().readText()
        p.waitFor()
        if (out.contains("Success")) {
            SilentResult.Success
        } else {
            val m = (out + "\n" + err).trim().take(300)
            SilentResult.Failed((if (m.isBlank()) "pm не вернул ответ" else m) + hint(m))
        }
    } catch (e: Throwable) {
        SilentResult.Failed("Shizuku: " + (e.message ?: e.javaClass.simpleName))
    }

    private fun runRoot(ctx: Context, apk: File): SilentResult = try {
        val p = Runtime.getRuntime().exec(
            arrayOf("su", "-c", "pm install -r -i ${ctx.packageName} '${apk.absolutePath}'")
        )
        val out = p.inputStream.bufferedReader().readText()
        val err = p.errorStream.bufferedReader().readText()
        p.waitFor()
        if (out.contains("Success")) {
            SilentResult.Success
        } else {
            val m = (out + "\n" + err).trim().take(300)
            SilentResult.Failed((if (m.isBlank()) "pm не вернул ответ" else m) + hint(m))
        }
    } catch (e: Throwable) {
        SilentResult.Failed("Root: " + (e.message ?: e.javaClass.simpleName))
    }
}
