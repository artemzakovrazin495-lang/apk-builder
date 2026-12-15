package com.example.appstore

import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ───────────────────────── Карточка в списке ─────────────────────────

@Composable
fun AppCard(app: StoreApp, onClick: () -> Unit) {
    val shots by produceState<List<String>>(emptyList(), app.packageName) {
        value = Repo.screenshots(app.packageName)
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Brush.verticalGradient(listOf(Color(0x332F333D), Color(0x1AFFFFFF)))).border(1.dp, C.Border, RoundedCornerShape(26.dp)).clickable(onClick = onClick).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(app.iconUrl, 92)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(app.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.summary, fontSize = 14.sp, color = C.Gray, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            GetPill("ЗАГРУЗИТЬ", onClick)
        }
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Person, null, Modifier.size(14.dp), tint = C.Gray)
            Spacer(Modifier.width(4.dp))
            Text(
                (app.license ?: "Открытый код") + " · " + app.packageName,
                fontSize = 12.sp, color = C.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (shots.isNotEmpty()) {
            Row(Modifier.padding(top = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                shots.take(3).forEach { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.weight(1f).aspectRatio(0.56f).clip(RoundedCornerShape(16.dp)).background(C.Card),
                    )
                }
                repeat(3 - shots.take(3).size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// ───────────────────────── Сегодня / Игры / Приложения / Arcade ─────────────────────────

@Composable
fun FeedScreen(tab: Tab, vm: StoreViewModel, onOpen: (StoreApp) -> Unit) {
    val apps = vm.feeds[tab].orEmpty()
    val dateLine = remember { SimpleDateFormat("EEEE, d MMMM", Locale("ru")).format(Date()).uppercase() }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 126.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.padding(top = 12.dp, bottom = 2.dp)) {
                if (tab == Tab.TODAY) Text(dateLine, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = C.Gray)
                Text(tab.title, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (apps.isNotEmpty()) {
            item {
                val featured = apps.first()
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF243C65), Color(0xFF151B2B), Color(0xFF35244A))))
                        .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(28.dp))
                        .clickable { onOpen(featured) }.padding(18.dp)
                ) {
                    Text(if (tab == Tab.TODAY) "ВЫБОР РЕДАКЦИИ" else "РЕКОМЕНДУЕМ", color = Color(0xFF9FC8FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(featured.name, fontSize = 25.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(5.dp))
                            Text(featured.summary, fontSize = 14.sp, color = Color(0xFFD5D9E5), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(14.dp))
                            Text("Подробнее  ›", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        AppIcon(featured.iconUrl, 104)
                    }
                }
            }
            item {
                Text(
                    when (tab) {
                        Tab.TODAY -> "Популярное сегодня"
                        Tab.GAMES -> "Игры, которые стоит попробовать"
                        Tab.APPS -> "Приложения для тебя"
                        Tab.ARCADE -> "Играй и открывай новое"
                        Tab.SEARCH -> "Результаты"
                    },
                    fontSize = 21.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                )
            }
        }
        if (vm.loading && apps.isEmpty()) {
            item { Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator(color = C.Blue) } }
        }
        val err = vm.error
        if (err != null && apps.isEmpty()) {
            item { Text("Не удалось загрузить: $err", color = C.Red) }
        }
        items(apps, key = { it.packageName }) { app -> AppCard(app) { onOpen(app) } }
    }
}

// ───────────────────────── Поиск ─────────────────────────

@Composable
fun SearchScreen(vm: StoreViewModel, onOpen: (StoreApp) -> Unit) {
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current
    val fr = remember { FocusRequester() }
    var recents by remember { mutableStateOf(Prefs.recents(ctx)) }

    fun doSearch(q: String) {
        val t = q.trim()
        if (t.isEmpty()) return
        vm.query = t
        Prefs.addRecent(ctx, t)
        recents = Prefs.recents(ctx)
        vm.search(t)
        focus.clearFocus()
    }

    LaunchedEffect(Unit) { if (!vm.searched) fr.requestFocus() }

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp)) {
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).height(48.dp).clip(CircleShape).background(C.Card).border(1.dp, C.Border, CircleShape)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Search, null, tint = C.Gray)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (vm.query.isEmpty()) Text("Игры, приложения и другое", color = C.Gray, fontSize = 16.sp)
                    BasicTextField(
                        value = vm.query,
                        onValueChange = { vm.query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                        cursorBrush = SolidColor(C.Blue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { doSearch(vm.query) }),
                        modifier = Modifier.fillMaxWidth().focusRequester(fr),
                    )
                }
                Icon(Icons.Filled.Mic, null, tint = C.Gray)
            }
            Spacer(Modifier.width(10.dp))
            CircleButton(Icons.Filled.Close, "Закрыть") { vm.clearSearch(); focus.clearFocus() }
        }

        val err = vm.error
        when {
            !vm.searched -> {
                Row(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Недавние запросы", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (recents.isNotEmpty()) {
                        Text(
                            "Очистить", color = C.Blue, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { Prefs.clearRecents(ctx); recents = emptyList() },
                        )
                    }
                }
                recents.forEach { r ->
                    Row(Modifier.fillMaxWidth().clickable { doSearch(r) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.History, null, Modifier.size(20.dp), tint = C.Gray)
                        Spacer(Modifier.width(12.dp))
                        Text(r, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            vm.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator(color = C.Blue) }
            err != null -> Text("Не удалось загрузить: $err", color = C.Red, modifier = Modifier.padding(top = 16.dp))
            vm.results.isEmpty() -> Text("Ничего не найдено", color = C.Gray, modifier = Modifier.padding(top = 16.dp))
            else -> LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp)) {
                items(vm.results, key = { it.packageName }) { app -> AppCard(app) { onOpen(app) } }
            }
        }
    }
}

// ───────────────────────── Страница приложения ─────────────────────────

private data class Stat(val label: String, val value: String, val sub: String)

@Composable
fun DetailScreen(app: StoreApp, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var mirror by remember { mutableStateOf(Mirror.AUTO) }
    var menu by remember { mutableStateOf(false) }
    var engine by remember { mutableStateOf(Prefs.engine(ctx)) }
    var rootOk by remember { mutableStateOf(false) }
    var engineMenu by remember { mutableStateOf(false) }
    val status = remember { mutableStateMapOf<Mirror, MirrorStatus>() }
    var size by remember { mutableStateOf(0L) }
    var dl by remember { mutableStateOf<DlState>(DlState.Idle) }
    var job by remember { mutableStateOf<Job?>(null) }
    var installed by remember { mutableStateOf(Installer.installedVersion(ctx, app.packageName)) }
    var shots by remember { mutableStateOf<List<String>>(emptyList()) }
    var viewer by remember { mutableStateOf<Int?>(null) }

    var langMenu by remember { mutableStateOf(false) }
    var lang by remember { mutableStateOf(Prefs.lang(ctx)) }
    var favs by remember { mutableStateOf(Prefs.favLangs(ctx)) }
    var text by remember { mutableStateOf(app.summary) }
    var translating by remember { mutableStateOf(false) }
    var tError by remember { mutableStateOf<String?>(null) }

    fun refreshPings() {
        Mirror.values().filter { it != Mirror.AUTO }.forEach { m ->
            status[m] = MirrorStatus.Checking
            scope.launch { status[m] = Repo.probe(m, app.packageName) }
        }
    }

    LaunchedEffect(app.packageName) {
        refreshPings()
        shots = Repo.screenshots(app.packageName)
    }

    LaunchedEffect(engineMenu) {
        if (engineMenu) rootOk = withContext(Dispatchers.IO) { SilentInstaller.rootReady() }
    }

    fun chosen(): Pair<Mirror, MirrorStatus.Ok>? {
        if (mirror == Mirror.AUTO) {
            return listOf(Mirror.FDROID, Mirror.IZZY)
                .mapNotNull { m -> (status[m] as? MirrorStatus.Ok)?.takeIf { it.apkUrl != null }?.let { m to it } }
                .minByOrNull { it.second.ms }
        }
        val ok = status[mirror] as? MirrorStatus.Ok ?: return null
        return if (ok.apkUrl != null) mirror to ok else null
    }

    val pickNow = chosen()
    LaunchedEffect(pickNow?.second?.apkUrl) {
        size = pickNow?.second?.apkUrl?.let { Repo.apkSize(it) } ?: 0L
    }

    fun install() {
        if (mirror == Mirror.GOOGLE_PLAY) {
            Installer.openGooglePlay(ctx, app.packageName)
            return
        }
        if (mirror !in listOf(Mirror.AUTO, Mirror.FDROID, Mirror.IZZY)) {
            Repo.discoveryUrl(mirror, app.packageName)?.let { url ->
                ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
            }
            return
        }
        job = scope.launch {
            dl = DlState.Downloading(0f)
            try {
                // В режиме «Авто» ждём проверки зеркал и сами выбираем доступное APK.
                var pick = chosen()
                if (pick == null && mirror == Mirror.AUTO) {
                    var attempts = 0
                    while (attempts < 60 && status.values.any { it is MirrorStatus.Checking }) {
                        delay(250)
                        pick = chosen()
                        if (pick != null) break
                        attempts++
                    }
                }
                if (pick == null) throw IllegalStateException("Для этого приложения не найден прямой APK. Попробуй Google Play.")
                // APK загружается прямо в приложение; браузер не открывается.
                val cached = Installer.cachedApk(ctx, app.packageName)
                val f = cached ?: Installer.download(ctx, pick.second.apkUrl!!, app.packageName) {
                    dl = DlState.Downloading(it)
                }
                if (SilentInstaller.install(ctx, f, engine)) {
                    installed = Installer.installedVersion(ctx, app.packageName)
                    dl = DlState.Idle
                    return@launch
                }
                if (!Installer.canInstall(ctx)) {
                    dl = DlState.Idle
                    Installer.openInstallPermission(ctx)
                    return@launch
                }
                dl = DlState.Installing
                Installer.installSession(ctx, f, app.packageName)
            } catch (e: CancellationException) {
                dl = DlState.Idle
                throw e
            } catch (e: Exception) {
                dl = DlState.Failed(e.message ?: "Ошибка загрузки")
            }
        }
    }

    fun primary() {
        if (mirror == Mirror.GOOGLE_PLAY) {
            Installer.openGooglePlay(ctx, app.packageName)
            return
        }
        if (mirror !in listOf(Mirror.AUTO, Mirror.FDROID, Mirror.IZZY)) {
            Repo.discoveryUrl(mirror, app.packageName)?.let { url ->
                ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
            }
            return
        }
        val inst = installed
        val latest = chosen()?.second?.versionCode ?: 0L
        if (inst != null && latest <= inst) {
            Installer.launch(ctx, app.packageName)
            return
        }
        install()
    }

    fun translate() {
        translating = true
        tError = null
        scope.launch {
            try {
                text = Translator.translate(app.summary, lang)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                tError = e.message ?: "Не удалось перевести"
            }
            translating = false
        }
    }

    BackHandler(enabled = viewer != null) { viewer = null }

    val engineTitle = when (engine) {
        "shizuku" -> "Shizuku"
        "root" -> "Root"
        "standard" -> "Обычный"
        else -> "Авто"
    }

    LaunchedEffect(app.packageName) {
        InstallEvents.flow.collect { r ->
            if (r.pkg == app.packageName) {
                installed = Installer.installedVersion(ctx, app.packageName)
                dl = when (r.status) {
                    PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> DlState.Idle
                    else -> DlState.Failed(r.message ?: "Не удалось установить")
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            CircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Назад", onBack)
            Spacer(Modifier.height(16.dp))

            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brush.verticalGradient(listOf(Color(0x332F333D), Color(0x1AFFFFFF)))).border(1.dp, C.Border, RoundedCornerShape(28.dp)).padding(16.dp), verticalAlignment = Alignment.Top) {
                AppIcon(app.iconUrl, 118)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(app.summary, fontSize = 15.sp, color = C.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val d = dl
                        if (d is DlState.Downloading) {
                            Box(Modifier.size(40.dp).clip(CircleShape).clickable { job?.cancel() }, Alignment.Center) {
                                CircularProgressIndicator(
                                    progress = { d.progress },
                                    modifier = Modifier.fillMaxSize(),
                                    color = C.Blue,
                                    trackColor = C.Card2,
                                    strokeWidth = 3.dp,
                                )
                                Icon(Icons.Filled.Pause, "Отмена", Modifier.size(16.dp), tint = C.Blue)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("${(d.progress * 100).toInt()}%", fontSize = 12.sp, color = C.Gray)
                        } else if (d is DlState.Installing) {
                            CircularProgressIndicator(Modifier.size(28.dp), color = C.Blue, strokeWidth = 3.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Установка…", fontSize = 13.sp, color = C.Gray)
                        } else {
                            val latest = pickNow?.second?.versionCode ?: 0L
                            val inst = installed
                            val label = when {
                                mirror == Mirror.GOOGLE_PLAY -> "В PLAY"
                                mirror !in listOf(Mirror.AUTO, Mirror.FDROID, Mirror.IZZY) -> "ОТКРЫТЬ ПОИСК"
                                inst != null && latest > inst -> "ОБНОВИТЬ"
                                inst != null -> "ОТКРЫТЬ"
                                else -> "ЗАГРУЗИТЬ"
                            }
                            GetPill(label) { primary() }
                        }
                        Spacer(Modifier.weight(1f))
                        Icon(
                            Icons.Filled.IosShare, "Поделиться", tint = C.Blue,
                            modifier = Modifier.size(26.dp).clickable {
                                val i = Intent(Intent.ACTION_SEND).setType("text/plain")
                                    .putExtra(Intent.EXTRA_TEXT, "https://f-droid.org/packages/${app.packageName}")
                                ctx.startActivity(Intent.createChooser(i, null))
                            },
                        )
                    }
                }
            }

            (dl as? DlState.Failed)?.let { Text(it.message, color = C.Red, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }

            Spacer(Modifier.height(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Источник загрузки", fontSize = 12.sp, color = C.Gray)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            pickNow != null -> "Авто · ${pickNow.first.title}"
                            status.values.any { it is MirrorStatus.Checking } -> "Ищем источник…"
                            else -> "Автоматический выбор"
                        },
                        fontSize = 12.sp, color = C.Blue, fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("APKMirror", Icons.Filled.NorthEast) {
                        val query = java.net.URLEncoder.encode(app.name, "UTF-8")
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.apkmirror.com/?post_type=app_release&searchtype=apk&s=$query")))
                    }
                    Chip("Google Play", Icons.Filled.NorthEast) { Installer.openGooglePlay(ctx, app.packageName) }
                }
                Spacer(Modifier.height(8.dp))
                Box {
                    Chip("Установщик: $engineTitle", Icons.Filled.ExpandMore) { engineMenu = true }
                    if (engineMenu) {
                        val dy = with(LocalDensity.current) { 44.dp.roundToPx() }
                        Popup(
                            alignment = Alignment.TopStart,
                            offset = IntOffset(0, dy),
                            onDismissRequest = { engineMenu = false },
                            properties = PopupProperties(focusable = true),
                        ) {
                            EngineMenu(engine, rootOk) { selected ->
                                engine = selected
                                Prefs.setEngine(ctx, selected)
                                if (selected == "shizuku" && !SilentInstaller.shizukuReady()) SilentInstaller.requestShizuku()
                                engineMenu = false
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Divider1()

            val info = pickNow?.second
                ?: (status[Mirror.FDROID] as? MirrorStatus.Ok)
                ?: (status[Mirror.IZZY] as? MirrorStatus.Ok)
            val cells = buildList {
                info?.let { o -> o.versionName?.let { add(Stat("ВЕРСИЯ", it, "сборка ${o.versionCode}")) } }
                app.license?.let { add(Stat("ЛИЦЕНЗИЯ", it, "Открытый код")) }
                if (size > 0) add(Stat("РАЗМЕР", "%.1f".format(size / 1048576.0), "МБ"))
                add(Stat("ИСТОЧНИК", (pickNow?.first ?: mirror).title, "Зеркало"))
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.verticalGradient(listOf(Color(0x332F333D), Color(0x1AFFFFFF)))).border(1.dp, C.Border, RoundedCornerShape(22.dp)).horizontalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
                cells.forEachIndexed { i, s ->
                    if (i > 0) Box(Modifier.padding(vertical = 4.dp).width(1.dp).height(52.dp).background(C.Card2))
                    Column(Modifier.widthIn(min = 120.dp).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = C.Gray)
                        Text(s.value, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text(s.sub, fontSize = 12.sp, color = C.Gray)
                    }
                }
            }
            Divider1()

            Spacer(Modifier.height(18.dp))
            Text("Описание", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.verticalGradient(listOf(Color(0x332F333D), Color(0x1AFFFFFF)))).border(1.dp, C.Border, RoundedCornerShape(22.dp)).padding(16.dp)) {
                Text(text, fontSize = 15.sp, lineHeight = 23.sp)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.clip(CircleShape).clickable { translate() }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Translate, null, Modifier.size(18.dp), tint = C.Blue)
                    Spacer(Modifier.width(6.dp))
                    Text(if (translating) "Перевожу…" else "Перевести", color = C.Blue, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
                Spacer(Modifier.width(12.dp))
                Box {
                    Chip(lang.uppercase(), Icons.Filled.ExpandMore) { langMenu = true }
                    if (langMenu) {
                        val dy = with(LocalDensity.current) { 44.dp.roundToPx() }
                        Popup(
                            alignment = Alignment.TopStart,
                            offset = IntOffset(0, dy),
                            onDismissRequest = { langMenu = false },
                            properties = PopupProperties(focusable = true),
                        ) {
                            LanguageMenu(
                                current = lang,
                                favs = favs,
                                onPick = { lang = it; Prefs.setLang(ctx, it); langMenu = false; translate() },
                                onFav = { tag ->
                                    favs = if (tag in favs) favs - tag else favs + tag
                                    Prefs.setFavLangs(ctx, favs)
                                },
                            )
                        }
                    }
                }
            }
            tError?.let { Text(it, color = C.Red, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)) }

            if (shots.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                Text("Предпросмотр", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                LazyRow(Modifier.fillMaxWidth().height(340.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(shots) { i, url ->
                        AsyncImage(
                            model = url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.width(165.dp).fillMaxSize().clip(RoundedCornerShape(22.dp)).background(C.Card)
                                .clickable { viewer = i },
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.PhoneAndroid, null, Modifier.size(18.dp), tint = C.Gray)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.TabletAndroid, null, Modifier.size(18.dp), tint = C.Gray)
                Spacer(Modifier.width(10.dp))
                Text("Телефон Android, планшет", color = C.Gray, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.ExpandMore, null, tint = C.Gray)
            }
            Spacer(Modifier.height(8.dp))
            Text(app.packageName, fontSize = 12.sp, color = C.Gray)
            Spacer(Modifier.height(24.dp))
        }

        viewer?.let { start -> ScreenshotViewer(shots, start) { viewer = null } }
    }
}

@Composable
fun EngineMenu(current: String, rootOk: Boolean, onPick: (String) -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    val shizuku = when {
        SilentInstaller.shizukuReady() -> " ✓"
        SilentInstaller.shizukuRunning() -> " (нужно разрешение)"
        else -> " (не запущен)"
    }
    val choices = listOf(
        "auto" to "Авто (Shizuku → Root → обычный)",
        "shizuku" to "Shizuku (без окна)$shizuku",
        "root" to ("Root (без окна)" + if (rootOk) " ✓" else ""),
        "standard" to "Обычный (с подтверждением)",
    )
    Column(Modifier.width(300.dp).heightIn(max = 360.dp).clip(shape).background(C.Glass).border(1.dp, C.Border, shape).padding(10.dp)) {
        Text("Установщик", fontSize = 13.sp, color = C.Gray, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
        choices.forEach { (id, label) ->
            val selected = id == current
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(if (selected) Color(0x33FFFFFF) else Color.Transparent)
                    .clickable { onPick(id) }.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (selected) Icon(Icons.Filled.Check, null, Modifier.size(18.dp), tint = C.Blue)
            }
        }
    }
}

// ───────────────────────── Шторка «Зеркало загрузки» ─────────────────────────

@Composable
fun MirrorMenu(selected: Mirror, status: Map<Mirror, MirrorStatus>, onPick: (Mirror) -> Unit, onRefresh: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Column(Modifier.width(320.dp).heightIn(max = 460.dp).clip(shape).background(C.Glass).border(1.dp, C.Border, shape).padding(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Зеркало загрузки", fontSize = 13.sp, color = C.Gray, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.Refresh, "Обновить", Modifier.size(20.dp).clickable(onClick = onRefresh), tint = C.Gray)
        }
        LazyColumn(Modifier.weight(1f, fill = false)) {
            items(Mirror.values().filter { it != Mirror.FDROID && it != Mirror.IZZY }, key = { it.name }) { m ->
                val sel = m == selected
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(if (sel) Color(0x33FFFFFF) else Color.Transparent)
                        .clickable { onPick(m) }.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(m.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (m != Mirror.AUTO) PingBadge(status[m])
                    if (sel) {
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Filled.Check, null, Modifier.size(18.dp), tint = C.Blue)
                    }
                }
            }
        }
    }
}

// ───────────────────────── Выбор языка ─────────────────────────

private data class Lang(val tag: String, val label: String)

private val LANGS = listOf(
    Lang("ru", "Russian · Русский"), Lang("en", "English · English"), Lang("ar", "Arabic · العربية"),
    Lang("tr", "Turkish · Türkçe"), Lang("fr", "French · Français"), Lang("de", "German · Deutsch"),
    Lang("es", "Spanish · Español"), Lang("it", "Italian · Italiano"), Lang("pt", "Portuguese · Português"),
    Lang("uk", "Ukrainian · Українська"), Lang("pl", "Polish · Polski"), Lang("zh", "Chinese · 中文"),
    Lang("ja", "Japanese · 日本語"), Lang("ko", "Korean · 한국어"), Lang("hi", "Hindi · हिन्दी"),
    Lang("nl", "Dutch · Nederlands"), Lang("id", "Indonesian · Bahasa Indonesia"),
    Lang("vi", "Vietnamese · Tiếng Việt"), Lang("fa", "Persian · فارسی"), Lang("he", "Hebrew · עברית"),
)

@Composable
fun LanguageMenu(current: String, favs: List<String>, onPick: (String) -> Unit, onFav: (String) -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    var q by remember { mutableStateOf("") }
    val filtered = LANGS.filter { q.isBlank() || it.label.contains(q, ignoreCase = true) }
    val fav = filtered.filter { it.tag in favs }
    val rest = filtered.filter { it.tag !in favs }

    @Composable
    fun Row1(l: Lang) {
        val isFav = l.tag in favs
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(if (l.tag == current) Color(0x33FFFFFF) else Color.Transparent)
                .clickable { onPick(l.tag) }.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (isFav) Icons.Filled.Star else Icons.Filled.StarBorder, "Избранное",
                Modifier.size(22.dp).clickable { onFav(l.tag) }, tint = if (isFav) C.Orange else C.Gray,
            )
            Spacer(Modifier.width(12.dp))
            Text(l.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (l.tag == current) Icon(Icons.Filled.Check, null, Modifier.size(18.dp), tint = C.Blue)
        }
    }

    Column(Modifier.width(300.dp).heightIn(max = 420.dp).clip(shape).background(C.Glass).border(1.dp, C.Border, shape).padding(10.dp)) {
        Row(
            Modifier.fillMaxWidth().height(40.dp).clip(CircleShape).background(C.Card2).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Search, null, Modifier.size(18.dp), tint = C.Gray)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (q.isEmpty()) Text("Поиск языка...", color = C.Gray, fontSize = 14.sp)
                BasicTextField(
                    value = q, onValueChange = { q = it }, singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(C.Blue), modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        LazyColumn(Modifier.weight(1f, fill = false)) {
            if (fav.isNotEmpty()) {
                item { Text("ИЗБРАННОЕ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = C.Gray, modifier = Modifier.padding(10.dp, 12.dp, 10.dp, 4.dp)) }
                items(fav, key = { it.tag }) { Row1(it) }
            }
            item { Text("ВСЕ ЯЗЫКИ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = C.Gray, modifier = Modifier.padding(10.dp, 12.dp, 10.dp, 4.dp)) }
            items(rest, key = { it.tag }) { Row1(it) }
        }
    }
}

// ───────────────────────── Просмотр скриншотов ─────────────────────────

@Composable
fun ScreenshotViewer(urls: List<String>, start: Int, onClose: () -> Unit) {
    val pager = rememberPagerState(initialPage = start, pageCount = { urls.size })
    Box(Modifier.fillMaxSize().background(Color(0xF2000000))) {
        HorizontalPager(
            pager,
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(top = 64.dp, bottom = 56.dp),
            contentPadding = PaddingValues(horizontal = 24.dp),
            pageSpacing = 12.dp,
        ) { page ->
            AsyncImage(
                model = urls[page],
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)),
            )
        }
        Box(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp)) {
            CircleButton(Icons.Filled.Close, "Закрыть", onClose)
        }
        Text(
            "${pager.currentPage + 1} / ${urls.size}",
            color = Color.White, fontSize = 14.sp,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp),
        )
    }
}
