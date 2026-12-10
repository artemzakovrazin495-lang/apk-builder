package com.example.polarai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { CHAT, SEAL, PENGUIN, SECRET }

private const val SECRET_WORD = "аврора" // секретное слово: измени на своё

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { App() } }
    }
}

@Composable
fun App() {
    var screen by remember { mutableStateOf(Screen.CHAT) }
    var speed by remember { mutableFloatStateOf(1f) }
    val back = { screen = Screen.CHAT }
    when (screen) {
        Screen.CHAT -> ChatScreen { s, sp -> speed = sp; screen = s }
        Screen.SEAL -> SealGame(speed, back)
        Screen.PENGUIN -> PenguinGame(speed, back)
        Screen.SECRET -> SecretGame(speed, back)
    }
}

@Composable
fun ChatScreen(openGame: (Screen, Float) -> Unit) {
    val ctx = LocalContext.current
    val ai = remember { LocalAi(ctx) }
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf("🤖 Привет! Напиши «тюлени» или «пингвины». Можно добавить «быстро» или «медленно». Ещё я знаю анекдоты и факты. Есть и секретная игра 😉") }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val ok = withContext(Dispatchers.IO) { ai.load() }
        if (ok) messages.add("🤖 Офлайн-модель загружена.")
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().padding(12.dp)) {
        LazyColumn(Modifier.weight(1f)) {
            items(messages) { Text(it, Modifier.padding(vertical = 4.dp)) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(input, { input = it }, Modifier.weight(1f), placeholder = { Text("Сообщение") })
            Spacer(Modifier.width(8.dp))
            Button(enabled = !busy && input.isNotBlank(), onClick = {
                val text = input.trim(); input = ""
                messages.add("👤 $text")
                val low = text.lowercase()
                if (low.startsWith("/key ")) {
                    ai.saveKey(text.substring(5)); messages.add("🤖 Ключ сохранён. Теперь я отвечаю онлайн."); return@Button
                }
                val speed = when {
                    "быстр" in low -> 2f
                    "медлен" in low -> 0.6f
                    else -> 1f
                }
                when {
                    SECRET_WORD in low -> openGame(Screen.SECRET, speed)
                    "тюлен" in low -> openGame(Screen.SEAL, speed)
                    "пингвин" in low -> openGame(Screen.PENGUIN, speed)
                    else -> scope.launch {
                        busy = true
                        val answer = withContext(Dispatchers.Default) { ai.ask(text) }
                        messages.add("🤖 $answer")
                        busy = false
                    }
                }
            }) { Text("➤") }
        }
    }
}
