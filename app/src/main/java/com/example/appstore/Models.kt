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
    APKPURE("APKPure"), APKMIRROR("APKMirror"), UPTODOWN("Uptodown"),
    APKCOMBO("APKCombo"), APTOIDE("Aptoide"), APKMONK("APKMonk"),
    APKDL("APKDL"), APKFAB("APKFab"), APKHERE("APKHere"),
    APKSUM("APKSum"), APK4FUN("APK4Fun"), ANDROIDAPKSFREE("AndroidAPKsFree"),
    APKFREE("APKFree"), APPBRAIN("AppBrain"), APKAWARD("APKAward"),
    APKFOLLOW("APKFollow"), REVDL("RevDL"), MOBOG("Mob.org"),
    TRASHBOX("TrashBox"), SLIDEME("SlideME"),
    // Скрытый движок прямой загрузки APK:
    FDROID("F-Droid"), IZZY("IzzyOnDroid"),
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
