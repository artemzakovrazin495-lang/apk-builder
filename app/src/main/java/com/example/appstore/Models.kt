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
    /** Если приложение пришло прямо из Aptoide — готовая ссылка на APK. */
    val aptoide: AptoideHit? = null,
)

/** Приложение из подборки: название в App Store + подстроки имени разработчика (защита от однофамильцев). */
data class AiPick(val query: String, val devHints: List<String> = emptyList())

/** Секция ленты. Если задан picks — это ручная подборка; alwaysShow — не прятать фильтром «Только доступные». */
data class Section(
    val title: String,
    val subtitle: String,
    val term: String,
    val picks: List<AiPick> = emptyList(),
    val alwaysShow: Boolean = false,
)

enum class Kind { AUTO, FDROID, APTOIDE, LOCAL }

/** Источники APK. F-Droid-зеркала отдают одни и те же подписанные файлы F-Droid; Авто выбирает самый быстрый. */
enum class Mirror(val title: String, val kind: Kind, val base: String = "") {
    AUTO("Авто (самый быстрый)", Kind.AUTO),
    LOCAL("Мой APK-файл", Kind.LOCAL),
    FDROID("F-Droid", Kind.FDROID, "https://f-droid.org"),
    FDROID_EU("F-Droid · Европа", Kind.FDROID, "https://mirror.cyberbits.eu/fdroid"),
    FDROID_DE("F-Droid · Германия", Kind.FDROID, "https://ftp.fau.de/fdroid"),
    FDROID_DK("F-Droid · Дания", Kind.FDROID, "https://mirrors.dotsrc.org/fdroid"),
    FDROID_AT("F-Droid · Австрия", Kind.FDROID, "https://mirror.kumi.systems/fdroid"),
    FDROID_US("F-Droid · США", Kind.FDROID, "https://plug-mirror.rcac.purdue.edu/fdroid"),
    FDROID_CN("F-Droid · Китай", Kind.FDROID, "https://mirrors.tuna.tsinghua.edu.cn/fdroid"),
    FDROID_US2("F-Droid · США (OSUOSL)", Kind.FDROID, "https://ftp.osuosl.org/pub/fdroid"),
    FDROID_CN2("F-Droid · Китай (NJU)", Kind.FDROID, "https://mirrors.nju.edu.cn/fdroid"),
    FDROID_CN3("F-Droid · Китай (USTC)", Kind.FDROID, "https://mirrors.ustc.edu.cn/fdroid"),
    FDROID_FR("F-Droid · Франция", Kind.FDROID, "https://fdroid.tetaneutral.net/fdroid"),
    FDROID_ASIA("F-Droid · Азия", Kind.FDROID, "https://mirror.freedif.org/fdroid"),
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
    val complete: Boolean = true,
    val local: LocalApk? = null,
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
    object NeedFile : MirrorStatus()
    object NotListed : MirrorStatus()
    object Unavailable : MirrorStatus()
}

sealed class DlState {
    object Idle : DlState()
    object Installing : DlState()
    data class Downloading(val progress: Float) : DlState()
    data class Failed(val message: String) : DlState()
}

/** APK, который пользователь поставляет сам (выбирает файл на телефоне один раз). */
data class LocalApk(
    val title: String,
    val devHint: String,
    val pkg: String,
    val versionName: String,
    val versionCode: Long,
    val sizeBytes: Long,
    val note: String,
)

data class Review(
    val author: String,
    val rating: Int,
    val title: String,
    val text: String,
    val date: String?,
)

/** Материал линзы: показатель преломления, дисперсия (радужная кайма), увеличение, «толщина» и ширина скоса. */
enum class LensMaterial(
    val title: String,
    val eta: Float,
    val disp: Float,
    val mag: Float,
    val thick: Float,
    val bevel: Float,
) {
    WATER("Вода", 1.33f, 0.004f, 1.12f, 0.55f, 0.38f),
    GLASS("Стекло", 1.50f, 0.012f, 1.25f, 0.75f, 0.40f),
    DIAMOND("Алмаз", 2.42f, 0.060f, 1.40f, 1.00f, 0.44f),
}
