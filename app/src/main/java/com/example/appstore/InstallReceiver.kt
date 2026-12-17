package com.example.appstore

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import kotlinx.coroutines.flow.MutableSharedFlow

data class InstallResult(val pkg: String?, val status: Int, val message: String?, val confirm: Intent? = null)

object InstallEvents {
    val flow = MutableSharedFlow<InstallResult>(extraBufferCapacity = 8)
}

/** Принимает ответ системного PackageInstaller. */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)
        val pkg = intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            // Android требует подтверждение (первая установка и т.п.) — показываем системное окно
            val confirm: Intent? = if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_INTENT)
            }
            if (InstallEvents.flow.subscriptionCount.value > 0) {
                // экран открыт — окно подтверждения запустит он (из видимой Activity это всегда разрешено)
                InstallEvents.flow.tryEmit(InstallResult(pkg, status, null, confirm))
            } else {
                confirm?.let {
                    it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(it)
                }
            }
        } else {
            InstallEvents.flow.tryEmit(InstallResult(pkg, status, intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)))
        }
    }
}
