package com.example.appstore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF0A84FF),
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceVariant = Color(0xFF1C1C1E),
                )
            ) { StoreRoot() }
        }
    }
}

enum class Tab(val title: String, val icon: ImageVector, val query: String?) {
    TODAY("Сегодня", Icons.Filled.Today, "privacy"),
    GAMES("Игры", Icons.Filled.SportsEsports, "game"),
    APPS("Приложения", Icons.Filled.Layers, "tools"),
    SEARCH("Поиск", Icons.Filled.Search, null),
}

@Composable
fun StoreRoot(vm: StoreViewModel = viewModel()) {
    var tab by remember { mutableStateOf(Tab.TODAY) }
    var selected by remember { mutableStateOf<StoreApp?>(null) }

    LaunchedEffect(Unit) { vm.load(Tab.TODAY.query!!) }
    BackHandler(enabled = selected != null) { selected = null }

    val app = selected
    if (app != null) {
        DetailScreen(app, onBack = { selected = null })
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF111111)) {
                Tab.values().forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = {
                            tab = t
                            if (t.query != null) vm.load(t.query) else { vm.query = ""; vm.results = emptyList() }
                        },
                        icon = { Icon(t.icon, contentDescription = t.title) },
                        label = { Text(t.title, fontSize = 11.sp) },
                    )
                }
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).statusBarsPadding().padding(horizontal = 16.dp)) {
            Text(tab.title, fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 12.dp))

            if (tab == Tab.SEARCH) {
                OutlinedTextField(
                    value = vm.query,
                    onValueChange = { vm.query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Игры, приложения, F-Droid…") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.load(vm.query) }),
                )
                Spacer(Modifier.height(8.dp))
            }

            when {
                vm.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator() }
                vm.error != null -> Text("Не удалось загрузить: ${vm.error}", color = Color(0xFFFF453A))
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(vm.results, key = { it.packageName }) { app -> AppRow(app) { selected = app } }
                }
            }
        }
    }
}

@Composable
fun AppRow(app: StoreApp, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app.iconUrl, 60)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(app.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(app.summary, fontSize = 13.sp, color = Color.Gray, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
            Text("Открыть", Modifier.padding(horizontal = 14.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
fun AppIcon(url: String?, size: Int) {
    AsyncImage(
        model = url,
        contentDescription = null,
        modifier = Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.22f).dp)).background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

@Composable
fun DetailScreen(app: StoreApp, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var mirror by remember { mutableStateOf(Mirror.FDROID) }
    var menu by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf<AppDetails?>(null) }
    var dl by remember { mutableStateOf<DlState>(DlState.Idle) }

    LaunchedEffect(app) {
        try { details = FDroidApi.details(app) } catch (_: Exception) { }
    }

    fun startInstall() {
        val url = details?.apkUrl ?: run { dl = DlState.Failed("APK не найден на этом зеркале"); return }
        if (!Installer.canInstall(ctx)) { Installer.openInstallPermission(ctx); return }
        scope.launch {
            dl = DlState.Downloading(0f)
            try {
                val file = withContext(Dispatchers.IO) {
                    Installer.download(ctx, url, app.packageName) { dl = DlState.Downloading(it) }
                }
                dl = DlState.Idle
                Installer.install(ctx, file)
            } catch (e: Exception) {
                dl = DlState.Failed(e.message ?: "Ошибка загрузки")
            }
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().padding(16.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.Top) {
            AppIcon(app.iconUrl, 110)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(app.name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(app.summary, color = Color.Gray, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            val d = dl
            Button(
                onClick = {
                    if (mirror == Mirror.GOOGLE_PLAY) Installer.openGooglePlay(ctx, app.packageName) else startInstall()
                },
                enabled = d !is DlState.Downloading,
                shape = RoundedCornerShape(50),
            ) {
                Text(
                    when {
                        d is DlState.Downloading -> "${(d.progress * 100).toInt()}%"
                        mirror == Mirror.GOOGLE_PLAY -> "Открыть в Google Play"
                        else -> "Установить"
                    }
                )
            }
            Spacer(Modifier.width(12.dp))
            Box {
                AssistChip(onClick = { menu = true }, label = { Text("Зеркало: ${mirror.title}") })
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    Mirror.values().forEach { m ->
                        DropdownMenuItem(text = { Text(m.title) }, onClick = { mirror = m; menu = false })
                    }
                }
            }
        }

        (dl as? DlState.Downloading)?.let {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { it.progress }, modifier = Modifier.fillMaxWidth())
        }
        (dl as? DlState.Failed)?.let { Text(it.message, color = Color(0xFFFF453A), modifier = Modifier.padding(top = 8.dp)) }

        Spacer(Modifier.height(20.dp))
        Text("О приложении", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Пакет: ${app.packageName}", color = Color.Gray, fontSize = 14.sp)
        details?.versionName?.let { Text("Версия: $it", color = Color.Gray, fontSize = 14.sp) }
        app.license?.let { Text("Лицензия: $it", color = Color.Gray, fontSize = 14.sp) }
    }
}
