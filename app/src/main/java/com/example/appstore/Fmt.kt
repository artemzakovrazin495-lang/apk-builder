package com.example.appstore

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

fun compactCount(n: Long): String = when {
    n >= 1_000_000 -> String.format(Locale("ru"), "%.1f млн", n / 1_000_000.0)
    n >= 1_000 -> String.format(Locale("ru"), "%.1f тыс.", n / 1_000.0)
    else -> n.toString()
}

fun fmtDate(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    return try {
        val src = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val d = src.parse(iso) ?: return null
        SimpleDateFormat("d MMM yyyy 'г.'", Locale("ru")).format(d)
    } catch (e: Exception) {
        null
    }
}

/** Возраст: (крупный текст, подпись). */
fun ageWord(age: String): Pair<String, String> = when (age) {
    "4+" -> "Для всех" to "4+"
    "9+" -> "9+" to "Для детей от 9 лет"
    "12+" -> "12+" to "Для детей от 12 лет"
    "17+" -> "Только со взрослыми" to "17+"
    else -> (age.ifBlank { "—" }) to "Возраст"
}

fun priceLabel(app: StoreApp): String {
    val p = app.price
    return if (p.isNullOrBlank() || p.equals("Бесплатно", true) || p.equals("Free", true) || p.equals("Gratis", true)) {
        "ЗАГРУЗИТЬ"
    } else {
        p
    }
}
