package com.example.bootloaderunlocker

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import rikka.shizuku.Shizuku
import android.provider.Settings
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
    var shizukuStatus by remember { mutableStateOf("Не проверено") }
    val permissionListener = remember {
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == 4102) {
                shizukuStatus = if (grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED)
                    "Разрешение выдано" else "Разрешение отклонено"
            }
        }
    }
    DisposableEffect(Unit) {
        Shizuku.addRequestPermissionResultListener(permissionListener)
        onDispose { Shizuku.removeRequestPermissionResultListener(permissionListener) }
    }
    fun refreshShizuku() {
        shizukuStatus = when {
            !Shizuku.pingBinder() -> "Shizuku не запущен"
            Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED -> "Разрешение выдано"
            else -> "Shizuku запущен, разрешение не выдано"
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
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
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
                    Text("СОСТОЯНИЕ УСТРОЙСТВА", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("LOCKED", fontSize = 30.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.weight(1f))
                        Surface(color = Color(0xFF4A3420), shape = RoundedCornerShape(50)) {
                            Text("ЗАБЛОКИРОВАН", color = Color(0xFFFFC078), modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text("Статус указан пользователем. Обычное Android-приложение не может достоверно прочитать состояние загрузчика на всех прошивках.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("ТВОЁ УСТРОЙСТВО", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    InfoLine("Производитель", brand)
                    InfoLine("Модель", model)
                    InfoLine("Android", androidVersion)
                    InfoLine("Сборка", fingerprint.ifBlank { "Недоступна" })
                    InfoLine("Профиль", "Xiaomi 17T / HyperOS")
                    InfoLine("Версия из твоего скриншота", "4.0.8.0.XPTMIXM.D02")
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("SHIZUKU", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                    Text("Статус: $shizukuStatus", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Shizuku используется только для безопасной диагностики. Даже с выданным разрешением он не снимает блокировку загрузчика и не обходит авторизацию Xiaomi.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                    Button(onClick = {
                        refreshShizuku()
                        if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                            Shizuku.requestPermission(4102)
                        } else if (!Shizuku.pingBinder()) {
                            Toast.makeText(context, "Сначала запусти Shizuku и включи его службу", Toast.LENGTH_LONG).show()
                        }
                    }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Text("Проверить / запросить разрешение")
                    }
                    OutlinedButton(onClick = { refreshShizuku() }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Text("Обновить статус Shizuku")
                    }
                }
            }

            Text("ИНСТРУМЕНТЫ", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Button(
                onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                    runCatching { context.startActivity(intent) }
                        .onFailure { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Settings, null)
                Spacer(Modifier.width(8.dp))
                Text("Открыть настройки разработчика")
            }

            OutlinedButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Android, null)
                Spacer(Modifier.width(8.dp))
                Text(if (expanded) "Скрыть инструкцию" else "Проверка OEM Unlocking")
            }
            if (expanded) {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Что проверить", fontWeight = FontWeight.Bold)
                        Text("1. Открой настройки разработчика.\n2. Найди пункт «Заводская разблокировка» / «OEM unlocking».\n3. Посмотри, доступен ли переключатель. Не включай его, если не понимаешь последствия.", color = Muted, lineHeight = 21.sp)
                        Text("Наличие переключателя само по себе не означает, что Xiaomi разрешила разблокировку.", color = Color(0xFFFFC078), fontSize = 12.sp)
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF241D19)), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ВАЖНО ПЕРЕД РАЗБЛОКИРОВКОЙ", color = Color(0xFFFFC078), fontWeight = FontWeight.Bold)
                    Text("Официальная процедура Xiaomi может требовать разрешение аккаунта и стирание пользовательских данных. Это приложение не обходит серверную проверку Xiaomi, не снимает блокировку и не обещает сохранение данных.", color = Color(0xFFE7D8C8), fontSize = 13.sp, lineHeight = 19.sp)
                }
            }
            Text("BOOTLOADER UNLOCKER PRO • локальная диагностика • без root", color = Muted, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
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
