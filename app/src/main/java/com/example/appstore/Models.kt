package com.example.appstore

data class StoreApp(
    val packageName: String,
    val name: String,
    val summary: String,
    val iconUrl: String?,
    val license: String? = null,
)

data class AppDetails(
    val versionName: String?,
    val apkUrl: String?,
)

/** Зеркала загрузки. Чтобы добавить своё — добавьте значение сюда и обработайте его в DetailScreen. */
enum class Mirror(val title: String) {
    FDROID("F-Droid"),
    GOOGLE_PLAY("Google Play"),
}

sealed class DlState {
    object Idle : DlState()
    data class Downloading(val progress: Float) : DlState()
    data class Failed(val message: String) : DlState()
}
