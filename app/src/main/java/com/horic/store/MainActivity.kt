package com.horic.store

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Ink = Color(0xFF08090D)
private val Panel = Color(0xFF171922)
private val Accent = Color(0xFF6D8CFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HoricApp(this) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoricApp(context: Context) {
    val scope = rememberCoroutineScope()
    var catalog by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var filtered by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var selected by remember { mutableStateOf<AppInfo?>(null) }
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("Сегодня") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var favorites by remember { mutableStateOf(setOf<String>()) }
    var history by remember { mutableStateOf(listOf<String>()) }

    fun refresh() {
        loading = true; error = null
        scope.launch {
            try {
                val data = withContext(Dispatchers.IO) { FdroidRepository().loadCatalog() }
                catalog = data
                filtered = data
            } catch (e: Exception) {
                error = e.message ?: "Не удалось загрузить каталог"
            } finally { loading = false }
        }
    }
    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(query, catalog) {
        filtered = if (query.isBlank()) catalog else catalog.filter {
            it.name.contains(query, true) || it.packageName.contains(query, true) ||
                it.author.contains(query, true) || it.summary.contains(query, true)
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Accent,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    listOf("Сегодня", "Игры", "Приложения", "Arcade", "Поиск").forEachIndexed { index, label ->
                        val icons = listOf(Icons.Default.Today, Icons.Default.SportsEsports, Icons.Default.Apps, Icons.Default.Stars, Icons.Default.Search)
                        NavigationBarItem(
                            selected = tab == label,
                            onClick = { tab = label; selected = null },
                            icon = { Icon(icons[index], contentDescription = label) },
                            label = { Text(label, fontSize = 10.sp) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (selected != null) {
                    DetailScreen(selected!!, favorites.contains(selected!!.packageName),
                        onBack = { selected = null },
                        onFavorite = {
                            favorites = if (favorites.contains(selected!!.packageName)) favorites - selected!!.packageName
                            else favorites + selected!!.packageName
                        },
                        onDownload = { app -> downloadApk(context, app) }
                    )
                } else {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("HORIC", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 3.sp)
                            Text(if (tab == "Поиск") "Найди своё приложение" else tab, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { refresh() }) { Icon(Icons.Default.Refresh, contentDescription = "Обновить", tint = Color.White) }
                    }
                    if (tab == "Поиск") {
                        OutlinedTextField(
                            value = query, onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            placeholder = { Text("Приложения, игры, разработчики") },
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Accent, unfocusedBorderColor = Panel,
                                focusedTextColor = Color.White, unfocusedTextColor = Color.White
                            )
                        )
                        if (query.isNotBlank()) Text("Результаты поиска", Modifier.padding(18.dp), color = Color.LightGray)
                    } else {
                        Text(
                            when (tab) {
                                "Сегодня" -> "Открой что-то новое."
                                "Игры" -> "Игры из открытого каталога"
                                "Arcade" -> "Подборка приложений с открытым исходным кодом"
                                else -> "Открой полезные приложения."
                            },
                            Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            color = Color.LightGray
                        )
                    }
                    if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = Accent)
                    error?.let {
                        Column(Modifier.padding(20.dp)) {
                            Text("Не удалось обновить каталог", color = Color.White, fontWeight = FontWeight.Bold)
                            Text(it, color = Color.LightGray)
                            Button(onClick = { refresh() }) { Text("Повторить") }
                        }
                    }
                    if (!loading && error == null && filtered.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(if (catalog.isEmpty()) "Загружаем каталог…" else "Ничего не найдено", color = Color.LightGray)
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                            if (tab == "Сегодня" && query.isBlank()) {
                                item {
                                    Box(Modifier.fillMaxWidth().padding(16.dp).background(
                                        androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF263B77), Color(0xFF171922))),
                                        RoundedCornerShape(26.dp)
                                    ).padding(22.dp)) {
                                        Column {
                                            Text("ВЫБОР РЕДАКЦИИ", color = Color(0xFFB9C9FF), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                                            Spacer(Modifier.height(8.dp))
                                            Text("Открытый мир приложений", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                            Text("Тысячи проектов из каталога F-Droid", color = Color.LightGray)
                                        }
                                    }
                                }
                            }
                            item { Text(if (query.isBlank()) "Популярное и новое" else "Найдено: ${filtered.size}", Modifier.padding(start = 20.dp, top = 12.dp, bottom = 8.dp), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp) }
                            items(filtered.take(250), key = { it.packageName }) { app ->
                                AppRow(app, favorites.contains(app.packageName)) { selected = app }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppRow(app: AppInfo, favorite: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(model = app.iconUrl, contentDescription = app.name, modifier = Modifier.size(58.dp).background(Panel, RoundedCornerShape(15.dp)))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(app.name, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(app.summary, color = Color.LightGray, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(app.author, color = Color.Gray, fontSize = 11.sp)
        }
        Text(if (favorite) "♥" else "ОТКРЫТЬ", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun DetailScreen(app: AppInfo, favorite: Boolean, onBack: () -> Unit, onFavorite: () -> Unit, onDownload: (AppInfo) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Color.White) }
            Text("Приложение", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onFavorite) { Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = Accent) }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(20.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(model = app.iconUrl, contentDescription = app.name, modifier = Modifier.size(88.dp).background(Panel, RoundedCornerShape(22.dp)))
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Text(app.name, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text(app.author, color = Color.LightGray)
                        Text(app.packageName, color = Color.Gray, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(22.dp))
                Button(onClick = { onDownload(app) }, enabled = app.apkUrl != null, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Default.Download, null); Spacer(Modifier.width(8.dp)); Text("Загрузить APK")
                }
                Spacer(Modifier.height(22.dp))
                Text("О приложении", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(app.description, color = Color.LightGray, lineHeight = 22.sp)
                Spacer(Modifier.height(18.dp))
                Text("Информация", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Версия: ${app.version}", color = Color.LightGray, modifier = Modifier.padding(top = 8.dp))
                Text("Разработчик: ${app.author}", color = Color.LightGray)
                Text("Обновлено: ${app.updated}", color = Color.LightGray)
                Text("Размер APK: ${if (app.size > 0) "${app.size / 1024} КБ" else "Не указан"}", color = Color.LightGray)
                Text("Источник: ${app.source}", color = Color.LightGray)
                Spacer(Modifier.height(20.dp))
                Text("Загрузка доступна из официального репозитория F-Droid. Проверяй разрешения приложения перед установкой.", color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}

private fun downloadApk(context: Context, app: AppInfo) {
    val url = app.apkUrl ?: run {
        Toast.makeText(context, "Для этой версии нет прямого APK", Toast.LENGTH_LONG).show()
        return
    }
    try {
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(app.name)
            .setDescription("Загрузка APK из F-Droid")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "HoricStore/${app.packageName}.apk")
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
        Toast.makeText(context, "Загрузка добавлена в системный менеджер загрузок", Toast.LENGTH_LONG).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Ошибка загрузки: ${e.message}", Toast.LENGTH_LONG).show()
    }
}
