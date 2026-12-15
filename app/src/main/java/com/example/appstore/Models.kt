package com.example.appstore

/** Карточка приложения (данные каталога App Store через публичный iTunes Search API). */
data class StoreApp(
    val id: Long,
    val bundleId: String,
    val name: String,
    val subtitle: String,
    val iconUrl: String?,
    val developer: String,
    val genre: String,
    val age: String,
    val rating: Double,
    val ratingCount: Long,
    val screenshots: List<String>,
    val description: String,
    val releaseNotes: String?,
    val version: String?,
    val updated: String?,
    val sizeBytes: Long,
    val price: String?,
    val languages: List<String>,
)

data class Section(val title: String, val subtitle: String, val term: String)

enum class Mirror(val title: String) {
    AUTO("Авто"),
    GOOGLE_PLAY("Google Play"),
    FDROID("F-Droid"),
    IZZY("IzzyOnDroid"),
}

sealed class MirrorStatus {
    object Checking : MirrorStatus()
    data class Ok(val ms: Int, val apkUrl: String?, val versionName: String?, val versionCode: Long) : MirrorStatus()
    object NotListed : MirrorStatus()
    object Unavailable : MirrorStatus()
}

sealed class DlState {
    object Idle : DlState()
    object Installing : DlState()
    data class Downloading(val progress: Float) : DlState()
    data class Failed(val message: String) : DlState()
}
