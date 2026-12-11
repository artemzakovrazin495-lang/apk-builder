package com.example.mtkrender.ios

import android.graphics.Color

/**
 * Косметические темы в стиле разных поколений iOS-дизайна.
 * iOS 27 не существует как реальный продукт Apple — это вымышленная "будущая" тема
 * (тёмный графит + неон), отрисованная собственными фигурами, без логотипов/иконок Apple.
 */
enum class StatusBarStyle { NOTCH, DYNAMIC_ISLAND, HOME_BUTTON }

enum class IosVersion(
    val label: String,
    val accent: Int,
    val background: Int,
    val statusBarStyle: StatusBarStyle,
    val cornerRadius: Float,
    val supportsJailbreak: Boolean,
    val apps: List<String>,
    val dock: List<String>
) {
    V27(
        label = "iOS 27 (концепт)",
        accent = Color.parseColor("#00F5D4"),
        background = Color.parseColor("#0A0A12"),
        statusBarStyle = StatusBarStyle.DYNAMIC_ISLAND,
        cornerRadius = 46f,
        supportsJailbreak = false,
        apps = listOf("Сообщения", "Камера", "Музыка", "Карты", "Почта", "Заметки",
            "Погода", "Часы", "Калькулятор", "Настройки", "Галерея", "Браузер"),
        dock = listOf("Телефон", "Браузер", "Сообщения", "Музыка")
    ),
    V26(
        label = "iOS 26",
        accent = Color.parseColor("#0A84FF"),
        background = Color.parseColor("#101014"),
        statusBarStyle = StatusBarStyle.DYNAMIC_ISLAND,
        cornerRadius = 40f,
        supportsJailbreak = false,
        apps = listOf("Сообщения", "Камера", "Музыка", "Карты", "Почта", "Заметки",
            "Погода", "Часы", "Калькулятор", "Настройки", "Галерея", "Браузер"),
        dock = listOf("Телефон", "Браузер", "Сообщения", "Музыка")
    ),
    V18(
        label = "iOS 18",
        accent = Color.parseColor("#FF9F0A"),
        background = Color.parseColor("#1C1C1E"),
        statusBarStyle = StatusBarStyle.NOTCH,
        cornerRadius = 30f,
        supportsJailbreak = false,
        apps = listOf("Сообщения", "Камера", "Музыка", "Карты", "Почта", "Заметки",
            "Погода", "Часы", "Калькулятор", "Настройки", "Галерея", "Браузер"),
        dock = listOf("Телефон", "Браузер", "Сообщения", "Музыка")
    ),
    V16(
        label = "iOS 16",
        accent = Color.parseColor("#34C759"),
        background = Color.parseColor("#2C2C2E"),
        statusBarStyle = StatusBarStyle.HOME_BUTTON,
        cornerRadius = 18f,
        supportsJailbreak = true,
        apps = listOf("Сообщения", "Камера", "Музыка", "Карты", "Почта", "Заметки",
            "Погода", "Часы", "Калькулятор", "Настройки", "Галерея", "Браузер"),
        dock = listOf("Телефон", "Браузер", "Сообщения", "Музыка")
    );
}
