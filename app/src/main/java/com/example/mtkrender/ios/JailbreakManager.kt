package com.example.mtkrender.ios

import android.content.Context
import android.os.Handler
import android.os.Looper

/**
 * ВАЖНО: это косметическая симуляция внутри песочницы самого приложения.
 * Никакого реального повышения привилегий, патчинга ядра, su-бинарников или
 * обхода системы Android здесь нет и не будет — только флаг в SharedPreferences
 * и визуальная анимация, разблокирующая тему/иконки внутри оболочки.
 */
object JailbreakManager {
    private const val PREFS = "ios_shell_prefs"
    private const val KEY_JB = "jailbroken_v16"

    fun isJailbroken(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_JB, false)

    fun reset(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_JB, false).apply()
    }

    /** Имитация процесса "патчинга" шагами с задержкой — чисто визуальный эффект. */
    fun performSimulatedJailbreak(
        ctx: Context,
        onStep: (text: String, progress: Int) -> Unit,
        onDone: () -> Unit
    ) {
        val steps = listOf(
            "Поиск контрольной суммы ядра..." to 20,
            "Патч sandbox-профиля (симуляция)..." to 45,
            "Распаковка tweak-репозитория..." to 70,
            "Установка Cydia-подобного значка..." to 90,
            "Готово" to 100
        )
        val handler = Handler(Looper.getMainLooper())
        steps.forEachIndexed { i, (text, progress) ->
            handler.postDelayed({
                onStep(text, progress)
                if (i == steps.lastIndex) {
                    ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .edit().putBoolean(KEY_JB, true).apply()
                    onDone()
                }
            }, i * 500L)
        }
    }
}
