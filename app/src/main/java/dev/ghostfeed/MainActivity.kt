package dev.ghostfeed

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { App() } }
    }
}

private fun loadRules(c: Context): List<Rule> =
    c.getSharedPreferences("rules", 0).getStringSet("r", emptySet())!!.map {
        val (kind, action, value) = it.split("|", limit = 3)
        Rule(Kind.valueOf(kind), value, Action.valueOf(action))
    }

private fun saveRules(c: Context, rules: List<Rule>) =
    c.getSharedPreferences("rules", 0).edit()
        .putStringSet("r", rules.map { "${it.kind}|${it.action}|${it.value}" }.toSet())
        .apply()

@Composable
fun App() {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var rules by remember { mutableStateOf(loadRules(context)) }
    var videos by remember { mutableStateOf<List<Video>?>(null) }
    var error by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(attempt) {
        error = false
        runCatching { PeerTube.load() }.onSuccess { videos = it }.onFailure { error = true }
    }

    Scaffold(bottomBar = {
        NavigationBar {
            listOf("Лента", "Фильтры").forEachIndexed { i, name ->
                NavigationBarItem(tab == i, { tab = i }, icon = { Text(if (i == 0) "▶" else "⛒") },
                    label = { Text(name) })
            }
        }
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val list = videos?.filter { decide(it, rules) != Action.HIDE }
            when {
                tab == 1 -> Filters(rules) { rules = it; saveRules(context, it) }
                error -> Button({ attempt++ }, Modifier.align(Alignment.Center)) { Text("Ошибка сети. Повторить") }
                list == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                list.isEmpty() -> Text("Нет видео", Modifier.align(Alignment.Center))
                else -> Feed(list, rules)
            }
        }
    }
}

@Composable
fun Feed(videos: List<Video>, rules: List<Rule>) {
    val pager = rememberPagerState { videos.size }
    VerticalPager(pager, Modifier.fillMaxSize().background(Color.Black)) { page ->
        val video = videos[page]
        var revealed by remember(video.url) { mutableStateOf(false) }
        Box(Modifier.fillMaxSize()) {
            if (decide(video, rules) == Action.BLUR && !revealed) {
                Text("Скрыто фильтром. Нажмите, чтобы показать",
                    Modifier.align(Alignment.Center).clickable { revealed = true }.padding(32.dp),
                    color = Color.White)
            } else {
                if (page == pager.settledPage) VideoPlayer(video.url)
                Text("${video.author}\n${video.title}",
                    Modifier.align(Alignment.TopStart).padding(16.dp), color = Color.White)
            }
        }
    }
}

@Composable
fun VideoPlayer(url: String) {
    val context = LocalContext.current
    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = true
            prepare()
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { player.pause() }
    AndroidView({ PlayerView(it) }, Modifier.fillMaxSize(), update = { it.player = player })
}

@Composable
fun Filters(rules: List<Rule>, onChange: (List<Rule>) -> Unit) {
    var text by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(Kind.WORD) }
    var hard by remember { mutableStateOf(false) }
    Column(Modifier.padding(16.dp)) {
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text("Слово, тег или автор") })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Kind.entries.forEach { k ->
                val name = when (k) { Kind.WORD -> "Слово"; Kind.TAG -> "Тег"; Kind.AUTHOR -> "Автор" }
                FilterChip(kind == k, { kind = k }, { Text(name) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(hard, { hard = it })
            Text("  Жёсткий режим (скрывать полностью)")
        }
        Button({
            val value = text.trim().removePrefix("#")
            if (value.isNotEmpty()) {
                val rule = Rule(kind, value, if (hard) Action.HIDE else Action.BLUR)
                onChange(rules.filterNot { it.kind == kind && it.value == value } + rule)
                text = ""
            }
        }) { Text("Добавить") }
        LazyColumn {
            items(rules) { r ->
                ListItem(
                    headlineContent = { Text(r.value) },
                    supportingContent = { Text("${r.kind} · ${r.action}") },
                    trailingContent = { TextButton({ onChange(rules - r) }) { Text("Удалить") } }
                )
            }
        }
    }
}
