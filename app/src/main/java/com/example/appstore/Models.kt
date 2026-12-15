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

enum class Kind { AUTO, FDROID, APTOIDE }

/** Источники APK. F-Droid-зеркала отдают одни и те же подписанные файлы F-Droid; Авто выбирает самый быстрый. */
enum class Mirror(val title: String, val kind: Kind, val base: String = "") {
    AUTO("Авто (самый быстрый)", Kind.AUTO),
    FDROID("F-Droid", Kind.FDROID, "https://f-droid.org"),
    FDROID_EU("F-Droid · Европа", Kind.FDROID, "https://mirror.cyberbits.eu/fdroid"),
    FDROID_DE("F-Droid · Германия", Kind.FDROID, "https://ftp.fau.de/fdroid"),
    FDROID_DK("F-Droid · Дания", Kind.FDROID, "https://mirrors.dotsrc.org/fdroid"),
    FDROID_AT("F-Droid · Австрия", Kind.FDROID, "https://mirror.kumi.systems/fdroid"),
    FDROID_AGDSN("F-Droid · Германия 2", Kind.FDROID, "https://ftp.agdsn.de/fdroid"),
    FDROID_LEVEL66("F-Droid · Германия 3", Kind.FDROID, "https://mirror.level66.network/fdroid"),
    FDROID_US("F-Droid · США", Kind.FDROID, "https://plug-mirror.rcac.purdue.edu/fdroid"),
    FDROID_LYSATOR("F-Droid · Швеция", Kind.FDROID, "https://ftp.lysator.liu.se/pub/fdroid"),
    FDROID_FREEDIF("F-Droid · Сингапур", Kind.FDROID, "https://mirror.freedif.org/fdroid"),
    FDROID_OSSP("F-Droid · Тайвань", Kind.FDROID, "https://mirror.ossplanet.net/fdroid"),
    FDROID_CN("F-Droid · Китай", Kind.FDROID, "https://mirrors.tuna.tsinghua.edu.cn/fdroid"),
    IZZY("IzzyOnDroid", Kind.FDROID, "https://apt.izzysoft.de/fdroid"),
    APTOIDE("Aptoide", Kind.APTOIDE),
}

data class AptoideHit(
    val pkg: String,
    val name: String,
    val url: String,
    val versionName: String?,
    val versionCode: Long,
    val size: Long,
)

/** Что нашли на Android-стороне для приложения из App Store. */
data class Resolved(
    val fdroidPkg: String?,
    val fdVersion: Pair<Long, String?>?,
    val aptoide: AptoideHit?,
)

sealed class MirrorStatus {
    object Checking : MirrorStatus()
    data class Ok(
        val ms: Int,
        val apkUrl: String?,
        val versionName: String?,
        val versionCode: Long,
        val pkg: String? = null,
        val size: Long = 0L,
    ) : MirrorStatus()
    object NotListed : MirrorStatus()
    object Unavailable : MirrorStatus()
}

sealed class DlState {
    object Idle : DlState()
    object Installing : DlState()
    data class Downloading(val progress: Float) : DlState()
    data class Failed(val message: String) : DlState()
}
