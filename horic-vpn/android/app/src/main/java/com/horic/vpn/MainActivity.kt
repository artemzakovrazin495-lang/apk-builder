package com.horic.vpn

import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.StringReader

private val Bg = Color(0xFF080D18)
private val Panel = Color(0xFF111B2D)
private val Accent = Color(0xFF7C5CFF)
private val Muted = Color(0xFF9BA8C2)

class MainActivity : ComponentActivity() {
    private lateinit var backend: GoBackend
    private var activeTunnel: HoricTunnel? = null
    private var activeConfig: Config? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        backend = GoBackend(this)
        setContent { HoricScreen() }
    }

    @Composable
    private fun HoricScreen() {
        var configText by remember { mutableStateOf<String?>(null) }
        var configName by remember { mutableStateOf("Конфигурация не добавлена") }
        var status by remember { mutableStateOf("Импортируй WireGuard-конфигурацию") }
        var connected by remember { mutableStateOf(false) }
        var busy by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                try {
                    val text = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    if (text.isNullOrBlank() || !text.contains("[Interface]") || !text.contains("[Peer]")) {
                        status = "Файл не похож на WireGuard .conf"
                    } else {
                        configText = text
                        configName = uri.lastPathSegment?.substringAfterLast('/')?.take(32) ?: "WireGuard config"
                        status = "Конфигурация загружена на устройство"
                    }
                } catch (e: Exception) {
                    status = "Не удалось прочитать файл: ${e.message ?: "ошибка"}"
                }
            }
        }

        MaterialTheme(colorScheme = darkColorScheme(
            primary = Accent, background = Bg, surface = Panel,
            onBackground = Color.White, onSurface = Color.White
        )) {
            Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(24.dp))
                    Text("HORIC", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 5.sp)
                    Text("VPN", color = Accent, fontSize = 38.sp, fontWeight = FontWeight.Black)
                    Text("WIREGUARD • PRIVATE CONNECTION", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(42.dp))
                    Box(
                        modifier = Modifier.size(190.dp).background(Panel, RoundedCornerShape(100.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(150.dp).background(Color(0xFF192541), RoundedCornerShape(100.dp)), contentAlignment = Alignment.Center) {
                            Text(if (connected) "●" else "◉", color = if (connected) Color(0xFF3DDC97) else Accent, fontSize = 72.sp)
                        }
                    }
                    Spacer(Modifier.height(26.dp))
                    Text(if (connected) "ЗАЩИЩЕНО" else "НЕ ПОДКЛЮЧЕНО", color = if (connected) Color(0xFF3DDC97) else Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(status, color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(30.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp)) {
                            Text("ТЕКУЩАЯ КОНФИГУРАЦИЯ", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text(configName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(5.dp))
                            Text("Ключи хранятся локально на устройстве", color = Muted, fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { picker.launch(arrayOf("text/*", "application/octet-stream")) },
                        enabled = !busy && !connected,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF24314B))
                    ) { Text("ИМПОРТИРОВАТЬ .CONF", fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                busy = true
                                try {
                                    withContext(Dispatchers.IO) {
                                        if (!connected) {
                                            val raw = configText ?: error("Сначала импортируй .conf")
                                            val prepared = VpnService.prepare(this@MainActivity)
                                            if (prepared != null) {
                                                withContext(Dispatchers.Main) {
                                                    status = "Разреши создание VPN-подключения и нажми подключить снова"
                                                    startActivity(prepared)
                                                }
                                                return@withContext
                                            }
                                            val cfg = Config.parse(BufferedReader(StringReader(raw)))
                                            val tunnel = HoricTunnel()
                                            backend.setState(tunnel, Tunnel.State.UP, cfg)
                                            activeTunnel = tunnel
                                            activeConfig = cfg
                                            withContext(Dispatchers.Main) { connected = true; status = "WireGuard-туннель активен" }
                                        } else {
                                            activeTunnel?.let { backend.setState(it, Tunnel.State.DOWN, null) }
                                            activeTunnel = null
                                            activeConfig = null
                                            withContext(Dispatchers.Main) { connected = false; status = "Подключение отключено" }
                                        }
                                    }
                                } catch (e: Exception) {
                                    status = e.message ?: "Не удалось изменить состояние VPN"
                                } finally { busy = false }
                            }
                        },
                        enabled = !busy && (connected || configText != null),
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (connected) Color(0xFFB63D58) else Accent)
                    ) { Text(if (busy) "ПОДОЖДИ..." else if (connected) "ОТКЛЮЧИТЬ" else "ПОДКЛЮЧИТЬ", fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.weight(1f))
                    Text("Нет встроенных серверов. Нужен личный WireGuard .conf.", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    private class HoricTunnel : Tunnel {
        override fun getName() = "HoricVPN"
        override fun onStateChange(newState: Tunnel.State) {}
    }
}
