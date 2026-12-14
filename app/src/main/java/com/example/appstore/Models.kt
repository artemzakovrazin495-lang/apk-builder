package com.example.appstore

data class StoreApp(
    val packageName: String,
    val name: String,
    val summary: String,
    val iconUrl: String?,
    val license: String?,
)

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
