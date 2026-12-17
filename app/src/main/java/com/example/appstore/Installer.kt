package com.example.appstore

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object Installer {

    suspend fun download(context: Context, url: String, name: String, onProgress: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "apks").apply { mkdirs() }
            val file = File(dir, "$name.apk")
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            c.setRequestProperty("User-Agent", "AppndroidStore/1.0")
            try {
                if (c.responseCode !in 200..299) throw IOException("Сервер ответил ${c.responseCode}")
                val total = c.contentLengthLong
                var downloaded = 0L
                c.inputStream.use { input ->
                    file.outputStream().use { out ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            downloaded += n
                            if (total > 0) onProgress(downloaded.toFloat() / total)
                        }
                    }
                }
                if (total > 0 && downloaded != total) {
                    file.delete()
                    throw IOException("Загрузка прервана ($downloaded из $total байт)")
                }
            } finally {
                c.disconnect()
            }
            file
        }

    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /**
     * Установка через PackageInstaller, как делает Google Play.
     * Android 12+: обновление приложения, которое ставил этот же стор, проходит без окна подтверждения.
     * Первая установка и чужие приложения: Android сам покажет подтверждение (его нельзя обойти без root/Shizuku).
     * Итог приходит в InstallReceiver -> InstallEvents.
     */
    suspend fun installSession(context: Context, apk: File, pkg: String) = withContext(Dispatchers.IO) {
        val pi = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(pkg)
        if (Build.VERSION.SDK_INT >= 31) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = pi.createSession(params)
        pi.openSession(id).use { session ->
            apk.inputStream().use { input ->
                session.openWrite("base.apk", 0, apk.length()).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            val intent = Intent(context, InstallReceiver::class.java).setPackage(context.packageName)
            val pending = PendingIntent.getBroadcast(
                context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            session.commit(pending.intentSender)
        }
    }

    fun installedVersion(context: Context, pkg: String): Long? = try {
        val p = context.packageManager.getPackageInfo(pkg, 0)
        if (Build.VERSION.SDK_INT >= 28) p.longVersionCode else @Suppress("DEPRECATION") p.versionCode.toLong()
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    fun launch(context: Context, pkg: String) {
        context.packageManager.getLaunchIntentForPackage(pkg)?.let {
            context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** Копирует выбранный пользователем APK в кэш. Проверяет, что внутри именно ожидаемое приложение. */
    suspend fun copyFromUri(context: Context, uri: Uri, name: String, expectedPkg: String?, onProgress: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "apks").apply { mkdirs() }
            val file = File(dir, "$name.apk")
            val total = try {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            } catch (e: Exception) {
                -1L
            }
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Не удалось открыть файл")
            input.use { src ->
                file.outputStream().use { out ->
                    val buf = ByteArray(256 * 1024)
                    var done = 0L
                    while (true) {
                        ensureActive()
                        val n = src.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (total > 0) onProgress(done.toFloat() / total)
                    }
                }
            }
            if (expectedPkg != null) {
                val info = context.packageManager.getPackageArchiveInfo(file.path, 0)
                if (info == null || info.packageName != expectedPkg) {
                    file.delete()
                    throw IOException("Выбран не тот файл (ожидалось приложение $expectedPkg)")
                }
            }
            file
        }

    suspend fun clearCache(context: Context) = withContext(Dispatchers.IO) {
        File(context.cacheDir, "apks").listFiles()?.forEach { it.delete() }
    }

    fun openUrl(context: Context, url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            // нет браузера — ничего не делаем
        }
    }

    /** Проверяем, что скачан именно APK нужного приложения (а не страница ошибки или битый файл). */
    fun validateApk(context: Context, file: File, expectedPkg: String) {
        val info = context.packageManager.getPackageArchiveInfo(file.path, 0)
        if (info == null) {
            file.delete()
            throw IOException("Скачанный файл повреждён или это не APK")
        }
        if (info.packageName != expectedPkg) {
            file.delete()
            throw IOException("В файле другое приложение (${info.packageName})")
        }
    }
}
