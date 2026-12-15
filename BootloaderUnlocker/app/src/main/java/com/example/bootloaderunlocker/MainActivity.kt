package com.example.bootloaderunlocker

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.content.pm.PackageManager
import android.widget.Toast
import rikka.shizuku.Shizuku
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF090B10)
private val Panel = Color(0xFF171B24)
private val Accent = Color(0xFF8B7CFF)
private val Muted = Color(0xFF9AA3B2)
private const val SHIZUKU_REQUEST_CODE = 4102

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { UnlockerScreen() }
    }
}

@Composable
private fun UnlockerScreen() {
    val context = LocalContext.current
    val model = Build.MODEL.ifBlank { "Не определена" }
    val brand = Build.MANUFACTURER.orEmpty()
    val androidVersion = Build.VERSION.RELEASE.orEmpty()
    val fingerprint = Build.DISPLAY.orEmpty()
    var expanded by remember { mutableStateOf(false) }
    var shizukuStatus by remember { mutableStateOf("Нажми «CONNECT SHIZUKU» для проверки") }
    var diagnostics by remember { mutableStateOf("Диагностика ещё не запускалась") }

    val permissionListener = remember {
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == SHIZUKU_REQUEST_CODE) {
                shizukuStatus = if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    "Подключено: разрешение Shizuku выдано"
                } else {
                    "Разрешение Shizuku отклонено"
                }
            }
        }
    }

    val binderReceivedListener = remember {
        Shizuku.OnBinderReceivedListener {
            shizukuStatus = "Служба Shizuku обнаружена — проверь разрешение"
        }
    }
    val binderDeadListener = remember {
        Shizuku.OnBinderDeadListener {
            shizukuStatus = "Связь с Shizuku потеряна. Запусти службу снова."
        }
    }

    DisposableEffect(Unit) {
        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        onDispose {
            Shizuku.removeRequestPermissionResultListener(permissionListener)
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
        }
    }

    fun refreshShizuku() {
        shizukuStatus = try {
            when {
                !Shizuku.pingBinder() -> "Shizuku не запущен или служба недоступна"
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED ->
                    "Подключено: разрешение Shizuku выдано"
                else -> "Служба найдена, приложению нужно разрешение"
            }
        } catch (e: Exception) {
            "Ошибка проверки Shizuku: ${e.javaClass.simpleName}"
        }
    }

    fun requestShizuku() {
        try {
            if (!Shizuku.pingBinder()) {
                shizukuStatus = "Shizuku не запущен"
                Toast.makeText(context, "Сначала запусти Shizuku и его службу", Toast.LENGTH_LONG).show()
                runCatching {
                    context.startActivity(context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api"))
                }
                return
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                shizukuStatus = "Подключено: разрешение уже выдано"
            } else {
                shizukuStatus = "Ожидаю подтверждения разрешения…"
                Shizuku.requestPermission(SHIZUKU_REQUEST_CODE)
            }
        } catch (e: Exception) {
            shizukuStatus = "Не удалось подключиться: ${e.javaClass.simpleName}"
        }
    }

    fun runDiagnostics() {
        refreshShizuku()
        val shizuku = runCatching {
            if (!Shizuku.pingBinder()) "не запущен"
            else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) "запущен, разрешение выдано"
            else "запущен, разрешение не выдано"
        }.getOrElse { "ошибка проверки" }
        diagnostics = buildString {
            appendLine("ПРОВЕРКА ЗАВЕРШЕНА")
            appendLine("Устройство: $brand $model")
            appendLine("Android: $androidVersion")
            appendLine("Сборка: ${fingerprint.ifBlank { "недоступна" }}")
            appendLine("Shizuku: $shizuku")
            appendLine()
            append("Это диагностическая проверка. Она не меняет загрузчик, не прошивает разделы и не обходит авторизацию Xiaomi.")
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            background = Bg,
            surface = Panel,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().background(Bg)
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Accent.copy(alpha = .18f), shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Default.Lock, null, tint = Accent, modifier = Modifier.padding(13.dp).size(28.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("BOOTLOADER", fontSize = 23.sp, fontWeight = FontWeight.Black)
                    Text("UNLOCKER PRO", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("СОСТОЯНИЕ ЗАГРУЗЧИКА", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("LOCKED", fontSize = 30.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.weight(1f))
                        Surface(color = Color(0xFF4A3420), shape = RoundedCornerShape(50)) {
                            Text("ЗАБЛОКИРОВАН", color = Color(0xFFFFC078), modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text("Это исходный статус, который ты сообщил. Приложение не утверждает, что самостоятельно прочитало состояние загрузчика.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("ТВОЁ УСТРОЙСТВО", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    InfoLine("Производитель", brand)
                    InfoLine("Модель", model)
                    InfoLine("Android", androidVersion)
                    InfoLine("Сборка", fingerprint.ifBlank { "Недоступна" })
                    InfoLine("Целевая модель", "Xiaomi 17T")
                    InfoLine("Прошивка из скриншота", "4.0.8.0.XPTMIXM.D02")
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("SHIZUKU CONNECTION", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                    Text("Статус: $shizukuStatus", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("1. Запусти службу Shizuku. 2. Нажми CONNECT. 3. Подтверди запрос в Shizuku.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                    Button(onClick = { requestShizuku() }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
                        Text("CONNECT SHIZUKU")
                    }
                    OutlinedButton(onClick = { refreshShizuku() }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Text("Проверить соединение")
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("RUN DIAGNOSTICS", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                    Text("Запускает безопасную проверку устройства и состояния Shizuku. Никакие разделы памяти не изменяются.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                    Button(onClick = { runDiagnostics() }, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(8.dp))
                        Text("RUN")
                    }
                    Text(diagnostics, color = Color(0xFFD4D9E3), fontSize = 12.sp, lineHeight = 18.sp)
                }
            }

            Text("ДОПОЛНИТЕЛЬНЫЕ НАСТРОЙКИ", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Button(
                onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        .onFailure { Toast.makeText(context, "Не удалось открыть специальные возможности", Toast.LENGTH_LONG).show() }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Android, null)
                Spacer(Modifier.width(8.dp))
                Text("Открыть специальные возможности")
            }
            OutlinedButton(
                onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                    runCatching { context.startActivity(intent) }
                        .onFailure { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Settings, null)
                Spacer(Modifier.width(8.dp))
                Text("Настройки разработчика")
            }

            OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Text(if (expanded) "Скрыть официальный порядок" else "Официальный порядок разблокировки")
            }
            if (expanded) {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Важно для Xiaomi", fontWeight = FontWeight.Bold)
                        Text("Используй только официальный способ Xiaomi для своей модели и региона. Условия могут включать привязку Mi Account, ожидание одобрения и сброс пользовательских данных. Перед продолжением сделай резервную копию.", color = Muted, lineHeight = 21.sp)
                        Text("Shizuku и специальные возможности не заменяют разрешение Xiaomi.", color = Color(0xFFFFC078), fontSize = 12.sp)
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF241D19)), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ЧЕСТНОЕ ОГРАНИЧЕНИЕ", color = Color(0xFFFFC078), fontWeight = FontWeight.Bold)
                    Text("Это помощник и диагностика, а не эксплойт. Приложение не обходит серверную авторизацию Xiaomi, не выполняет скрытую разблокировку и не обещает сохранение данных.", color = Color(0xFFE7D8C8), fontSize = 13.sp, lineHeight = 19.sp)
                }
            }
            Text("BOOTLOADER UNLOCKER PRO • безопасная диагностика", color = Muted, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        Text(label, color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.2f))
    }
}
