package com.example.appstore

import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val AI_SECTION = Section(
    title = "Нейросети",
    subtitle = "Умные ассистенты с бесплатным тарифом",
    term = "ai-free",
    picks = listOf(
        AiPick("ChatGPT", listOf("openai")),
        AiPick("Gemini", listOf("google")),
        AiPick("DeepSeek", listOf("deepseek")),
        AiPick("Qwen", listOf("alibaba", "qwen", "hangzhou")),
        AiPick("Qoder"),
        AiPick("Perplexity", listOf("perplexity")),
        AiPick("Copilot", listOf("microsoft")),
        AiPick("Grok", listOf("x.ai", "xai", "x corp")),
        AiPick("Le Chat", listOf("mistral")),
        AiPick("Kimi", listOf("moonshot", "kimi")),
        AiPick("Яндекс с Алисой", listOf("яндекс", "yandex")),
        AiPick("GigaChat", listOf("sber", "сбер")),
        AiPick("Poe", listOf("quora")),
        AiPick("Meta AI", listOf("meta")),
        AiPick("Character.AI", listOf("character")),
    ),
    alwaysShow = true,
)

private val SECTIONS: Map<Tab, List<Section>> = mapOf(
    Tab.TODAY to listOf(
        AI_SECTION,
        Section("Откройте Arcade", "Отобранные игры, в которые стоит сыграть", "arcade game"),
        Section("На базе ИИ", "Интеллектуальные возможности в лучших приложениях", "ai assistant"),
        Section("Незаменимое на каждый день", "Обновлённые инструменты и фавориты дня", "daily tools"),
    ),
    Tab.GAMES to listOf(
        Section("Экшен", "Динамичные игры на любой вкус", "action game"),
        Section("Головоломки", "Размять мозги", "puzzle game"),
        Section("Гонки", "Скорость и адреналин", "racing game"),
    ),
    Tab.APPS to listOf(
        AI_SECTION,
        Section("Продуктивность", "Делайте больше за меньшее время", "productivity"),
        Section("Фото и видео", "Снимайте и редактируйте", "photo editor"),
        Section("Музыка", "Слушайте и открывайте новое", "music player"),
    ),
    Tab.ARCADE to listOf(
        Section("Новинки Arcade", "Свежие игры без рекламы", "arcade"),
        Section("Для всей семьи", "Играйте вместе", "family game"),
        Section("Приключения", "Исследуйте новые миры", "adventure game"),
    ),
)

// ───────────────────────── Строки и карточки ─────────────────────────

@Composable
fun OnlyAvailableChip(vm: StoreViewModel) {
    val ctx = LocalContext.current
    Chip("Только доступные", if (vm.onlyAvailable) Icons.Filled.Check else Icons.Filled.Close) {
        vm.onlyAvailable = !vm.onlyAvailable
        Prefs.setOnlyAvailable(ctx, vm.onlyAvailable)
    }
}

@Composable
fun CompactRow(app: StoreApp, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app.iconUrl, 64)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(app.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(app.genre, fontSize = 13.sp, color = C.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        GetPill(priceLabel(app), onClick)
    }
}

@Composable
fun AppCard(app: StoreApp, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(app.iconUrl, 92)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(app.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.subtitle, fontSize = 14.sp, color = C.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (app.ratingCount > 0) {
                    Spacer(Modifier.height(4.dp))
                    Stars(app.rating, app.ratingCount)
                }
            }
            Spacer(Modifier.width(10.dp))
            GetPill(priceLabel(app), onClick)
        }
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Person, null, Modifier.size(14.dp), tint = C.Gray)
            Spacer(Modifier.width(4.dp))
            Text(
                listOf(app.developer, app.genre, ageWord(app.age).first).filter { it.isNotBlank() }.joinToString(" · "),
                fontSize = 12.sp, color = C.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        val shots = app.screenshots.take(3)
        if (shots.isNotEmpty()) {
            Row(Modifier.padding(top = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                shots.forEach { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.weight(1f).aspectRatio(0.56f).clip(RoundedCornerShape(16.dp)).background(C.Card),
                    )
                }
                repeat(3 - shots.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// ───────────────────────── Сегодня / Игры / Приложения / Arcade ─────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SectionBlock(s: Section, apps: List<StoreApp>, loading: Boolean, onOpen: (StoreApp) -> Unit) {
    Column(Modifier.padding(top = 22.dp)) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(2.dp))
            Icon(Icons.Filled.ChevronRight, null, Modifier.size(22.dp), tint = C.Gray)
        }
        Text(s.subtitle, fontSize = 14.sp, color = C.Gray, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 10.dp))
        if (apps.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(if (loading) 180.dp else 80.dp), Alignment.Center) {
                if (loading) CircularProgressIndicator(color = C.Blue)
                else Text("Нет доступных для скачивания", color = C.Gray, fontSize = 14.sp)
            }
        } else {
            val pages = apps.chunked(3)
            val w = LocalConfiguration.current.screenWidthDp.dp - 56.dp
            val state = rememberLazyListState()
            LazyRow(
                state = state,
                flingBehavior = rememberSnapFlingBehavior(state),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(pages) { page ->
                    Column(Modifier.width(w)) { page.forEach { a -> CompactRow(a) { onOpen(a) } } }
                }
            }
        }
    }
}

@Composable
fun FeedScreen(tab: Tab, vm: StoreViewModel, onOpen: (StoreApp) -> Unit) {
    val secs = SECTIONS[tab].orEmpty()
    val dateLine = remember { SimpleDateFormat("EEEE, d MMMM", Locale("ru")).format(Date()).uppercase() }
    LaunchedEffect(tab) { vm.loadSections(secs) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 130.dp)) {
        item {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                if (tab == Tab.TODAY) Text(dateLine, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = C.Gray)
                Text(tab.title, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                OnlyAvailableChip(vm)
            }
        }
        val err = vm.error
        if (err != null && secs.all { vm.sections[it.term].isNullOrEmpty() }) {
            item { Text("Не удалось загрузить: $err", color = C.Red, modifier = Modifier.padding(16.dp)) }
        }
        secs.forEach { s ->
            item(key = s.term) {
                val raw = vm.sections[s.term].orEmpty()
                val shown = if (s.alwaysShow) raw else vm.visible(raw)
                val loading = !vm.sections.containsKey(s.term) || (!s.alwaysShow && vm.pending(raw))
                SectionBlock(s, shown, loading, onOpen)
            }
        }
    }
}

// ───────────────────────── Поиск ─────────────────────────

private fun suggestionText(s: String, q: String): AnnotatedString = buildAnnotatedString {
    if (q.isNotEmpty() && s.startsWith(q)) {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) { append(q) }
        withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = Color(0xFFC7C7CC))) { append(s.substring(q.length)) }
    } else {
        withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = Color(0xFFC7C7CC))) { append(s) }
    }
}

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
                Modifier.weight(1f).height(48.dp).clip(CircleShape).background(C.Card).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Search, null, tint = C.Gray)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (vm.query.isEmpty()) Text("Игры, приложения и другое", color = C.Gray, fontSize = 16.sp)
                    BasicTextField(
                        value = vm.query,
                        onValueChange = { vm.onQueryChange(it) },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                        cursorBrush = SolidColor(C.Blue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { doSearch(vm.query) }),
                        modifier = Modifier.fillMaxWidth().focusRequester(fr),
                    )
                }
                if (vm.query.isNotEmpty()) {
                    Icon(
                        Icons.Filled.Close, "Очистить", Modifier.size(20.dp).clickable { vm.onQueryChange("") },
                        tint = C.Gray,
                    )
                } else {
                    Icon(Icons.Filled.Mic, null, tint = C.Gray)
                }
            }
            Spacer(Modifier.width(10.dp))
            CircleButton(Icons.Filled.Close, "Закрыть") { vm.clearSearch(); focus.clearFocus() }
        }

        Row(Modifier.padding(top = 10.dp)) { OnlyAvailableChip(vm) }

        val err = vm.error
        val q = vm.query.trim()
        val shown = vm.visible(vm.results)
        when {
            vm.searched -> when {
                vm.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator(color = C.Blue) }
                err != null -> Text("Не удалось загрузить: $err", color = C.Red, modifier = Modifier.padding(top = 16.dp))
                vm.results.isEmpty() -> Text("Ничего не найдено", color = C.Gray, modifier = Modifier.padding(top = 16.dp))
                shown.isEmpty() ->
                    if (vm.pending(vm.results)) {
                        Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator(color = C.Blue) }
                    } else {
                        Text(
                            "Ничего доступного для скачивания. Отключите фильтр «Только доступные».",
                            color = C.Gray, modifier = Modifier.padding(top = 16.dp),
                        )
                    }
                else -> LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 130.dp)) {
                    items(shown, key = { it.id }) { app -> AppCard(app) { onOpen(app) } }
                }
            }
            q.isEmpty() -> {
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
            else -> {
                val ql = q.lowercase()
                Column(Modifier.padding(top = 12.dp)) {
                    (listOf(ql) + vm.suggestions.map { it.lowercase() }).distinct().forEach { s ->
                        Row(
                            Modifier.fillMaxWidth().clickable { doSearch(s) }.padding(vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Search, null, Modifier.size(16.dp), tint = C.Gray)
                            Spacer(Modifier.width(14.dp))
                            Text(suggestionText(s, ql), fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x14FFFFFF)))
                    }
                }
            }
        }
    }
}

// ───────────────────────── Страница приложения ─────────────────────────

private data class Stat(val label: String, val value: String, val sub: String, val stars: Double? = null)

@Composable
private fun Modifier.menuAt(anchor: IntOffset, widthDp: Int): Modifier {
    val screenW = LocalConfiguration.current.screenWidthDp
    val density = LocalDensity.current
    val maxX = with(density) { (screenW - widthDp - 16).dp.roundToPx() }.coerceAtLeast(0)
    return this.offset { IntOffset(anchor.x.coerceIn(0, maxX), anchor.y + 8.dp.roundToPx()) }
}

@Composable
fun DetailScreen(app: StoreApp, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var res by remember { mutableStateOf<Resolved?>(null) }
    var resolved by remember { mutableStateOf(false) }
    var mirror by remember { mutableStateOf(Mirror.AUTO) }
    var engine by remember { mutableStateOf(Prefs.engine(ctx)) }
    var rootOk by remember { mutableStateOf(false) }
    var openMenu by remember { mutableStateOf(0) } // 0 нет, 1 зеркало, 2 язык, 3 установщик
    val anchors = remember { mutableStateMapOf<Int, IntOffset>() }
    val status = remember { mutableStateMapOf<Mirror, MirrorStatus>() }
    var size by remember { mutableStateOf(0L) }
    var dl by remember { mutableStateOf<DlState>(DlState.Idle) }
    var job by remember { mutableStateOf<Job?>(null) }
    var installed by remember { mutableStateOf<Long?>(null) }
    var viewer by remember { mutableStateOf<Int?>(null) }

    var lang by remember { mutableStateOf(Prefs.lang(ctx)) }
    var favs by remember { mutableStateOf(Prefs.favLangs(ctx)) }
    var notes by remember { mutableStateOf(app.releaseNotes) }
    var translating by remember { mutableStateOf(false) }
    var tError by remember { mutableStateOf<String?>(null) }
    var descExpanded by remember { mutableStateOf(false) }

    fun refreshPings(r: Resolved?) {
        Mirror.values().filter { it.kind != Kind.AUTO }.forEach { m ->
            status[m] = MirrorStatus.Checking
            scope.launch { status[m] = Repo.probe(m, r) }
        }
    }

    LaunchedEffect(app.id) {
        val r = Repo.resolve(app)
        res = r
        resolved = true
        refreshPings(r)
    }

    LaunchedEffect(openMenu) {
        if (openMenu == 3) rootOk = withContext(Dispatchers.IO) { SilentInstaller.rootReady() }
    }

    /** Список источников по порядку: выбранный вручную или все рабочие от самого быстрого к медленному. */
    fun candidates(): List<Pair<Mirror, MirrorStatus.Ok>> {
        fun ok(m: Mirror): MirrorStatus.Ok? = (status[m] as? MirrorStatus.Ok)?.takeIf { it.apkUrl != null }
        if (mirror != Mirror.AUTO) return listOfNotNull(ok(mirror)?.let { mirror to it })
        val fd = Mirror.values().filter { it.kind == Kind.FDROID }
            .mapNotNull { m -> ok(m)?.let { m to it } }
            .sortedBy { it.second.ms }
        return fd + listOfNotNull(ok(Mirror.APTOIDE)?.let { Mirror.APTOIDE to it })
    }

    fun chosen() = candidates().firstOrNull()

    val pickNow = chosen()
    LaunchedEffect(pickNow?.second?.apkUrl) {
        size = pickNow?.second?.size?.takeIf { it > 0 } ?: pickNow?.second?.apkUrl?.let { Repo.apkSize(it) } ?: 0L
    }
    LaunchedEffect(pickNow?.second?.pkg) {
        installed = Installer.installedVersion(ctx, pickNow?.second?.pkg ?: app.bundleId)
    }

    fun install() {
        val cands = candidates()
        if (cands.isEmpty()) {
            dl = if (!resolved || status.values.any { it is MirrorStatus.Checking }) {
                DlState.Failed("Проверяю зеркала… попробуйте ещё раз")
            } else {
                DlState.Failed("Этого приложения нет на доступных зеркалах")
            }
            return
        }
        job = scope.launch {
            dl = DlState.Downloading(0f)
            try {
                var file: File? = null
                var pkg: String? = null
                var lastErr: String? = null
                // если зеркало не отвечает — берём следующее по скорости
                for (c in cands) {
                    val url = c.second.apkUrl ?: continue
                    val p = c.second.pkg ?: continue
                    try {
                        file = Installer.download(ctx, url, p) { dl = DlState.Downloading(it) }
                        pkg = p
                        break
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lastErr = e.message
                        dl = DlState.Downloading(0f)
                    }
                }
                val f = file
                val pk = pkg
                if (f == null || pk == null) {
                    dl = DlState.Failed(lastErr ?: "Не удалось скачать ни с одного зеркала")
                    return@launch
                }
                // 1) тихая установка через Shizuku / root (без окна подтверждения)
                when (val r = SilentInstaller.install(ctx, f, engine)) {
                    is SilentResult.Success -> {
                        installed = Installer.installedVersion(ctx, pk)
                        dl = DlState.Idle
                        return@launch
                    }
                    is SilentResult.Failed -> if (engine != "auto") {
                        // выбран Shizuku/Root вручную — не уходим молча в обычный установщик, показываем причину
                        dl = DlState.Failed(r.message)
                        return@launch
                    }
                    SilentResult.NotAvailable -> Unit
                }
                // 2) обычный установщик Android
                if (!Installer.canInstall(ctx)) {
                    dl = DlState.Idle
                    Installer.openInstallPermission(ctx)
                    return@launch
                }
                dl = DlState.Installing
                Installer.installSession(ctx, f, pk)
            } catch (e: CancellationException) {
                dl = DlState.Idle
                throw e
            } catch (e: Exception) {
                dl = DlState.Failed(e.message ?: "Ошибка загрузки")
            }
        }
    }

    fun primary() {
        val inst = installed
        val latest = chosen()?.second?.versionCode ?: 0L
        if (inst != null && latest <= inst) {
            Installer.launch(ctx, chosen()?.second?.pkg ?: app.bundleId)
            return
        }
        install()
    }

    fun translate() {
        val src = app.releaseNotes ?: app.description
        translating = true
        tError = null
        scope.launch {
            try {
                notes = Translator.translate(src, lang)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                tError = e.message ?: "Не удалось перевести"
            }
            translating = false
        }
    }

    BackHandler(enabled = viewer != null || openMenu != 0) {
        if (viewer != null) viewer = null else openMenu = 0
    }

    LaunchedEffect(Unit) {
        InstallEvents.flow.collect { r ->
            val pkg = chosen()?.second?.pkg ?: app.bundleId
            if (r.pkg == pkg) {
                installed = Installer.installedVersion(ctx, pkg)
                dl = when (r.status) {
                    PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> DlState.Idle
                    else -> DlState.Failed(r.message ?: "Не удалось установить")
                }
            }
        }
    }

    val engineTitle = when (engine) {
        "shizuku" -> "Shizuku"
        "root" -> "Root"
        "standard" -> "Обычный"
        else -> "Авто"
    }

    BackdropBox(
        Modifier.fillMaxSize().background(C.Bg),
        overlay = {
            Box(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(start = 16.dp, top = 8.dp)) {
                CircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Назад", onBack)
            }
            if (openMenu != 0) {
                Box(
                    Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        openMenu = 0
                    }
                )
                val a = anchors[openMenu] ?: IntOffset.Zero
                when (openMenu) {
                    1 -> MirrorMenu(
                        Modifier.menuAt(a, 320), mirror, status,
                        onPick = { mirror = it; openMenu = 0 },
                        onRefresh = { refreshPings(res) },
                    )
                    2 -> LanguageMenu(
                        Modifier.menuAt(a, 300), lang, favs,
                        onPick = { lang = it; Prefs.setLang(ctx, it); openMenu = 0; translate() },
                        onFav = { tag ->
                            favs = if (tag in favs) favs - tag else favs + tag
                            Prefs.setFavLangs(ctx, favs)
                        },
                    )
                    3 -> EngineMenu(
                        Modifier.menuAt(a, 300), engine, rootOk,
                        onPick = {
                            engine = it
                            Prefs.setEngine(ctx, it)
                            if (it == "shizuku" && !SilentInstaller.shizukuReady()) SilentInstaller.requestShizuku()
                            openMenu = 0
                        },
                    )
                }
            }
            viewer?.let { ScreenshotViewer(app.screenshots, it) { viewer = null } }
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(64.dp))

            Row(verticalAlignment = Alignment.Top) {
                AppIcon(app.iconUrl, 118)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(app.subtitle, fontSize = 15.sp, color = C.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                    .putExtra(Intent.EXTRA_TEXT, "${app.name} — ${app.developer}")
                                ctx.startActivity(Intent.createChooser(i, null))
                            },
                        )
                    }
                }
            }

            (dl as? DlState.Failed)?.let { Text(it.message, color = C.Red, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.onGloballyPositioned {
                    val p = it.positionInRoot()
                    anchors[1] = IntOffset(p.x.roundToInt(), (p.y + it.size.height).roundToInt())
                }) { Chip("Зеркало: ${mirror.title}", Icons.Filled.ExpandMore) { openMenu = 1 } }
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.onGloballyPositioned {
                val p = it.positionInRoot()
                anchors[3] = IntOffset(p.x.roundToInt(), (p.y + it.size.height).roundToInt())
            }) { Chip("Установщик: $engineTitle", Icons.Filled.ExpandMore) { openMenu = 3 } }

            Spacer(Modifier.height(16.dp))
            Divider1()

            val (ageMain, ageSub) = ageWord(app.age)
            val cells = buildList {
                if (app.ratingCount > 0) {
                    add(Stat("ОЦЕНОК: " + compactCount(app.ratingCount).uppercase(), "%.1f".format(app.rating), "", app.rating))
                }
                add(Stat("ВОЗРАСТ", ageMain, ageSub))
                if (app.genre.isNotBlank()) add(Stat("ЖАНР", app.genre, "Категория"))
                if (app.developer.isNotBlank()) add(Stat("РАЗРАБОТЧИК", app.developer, ""))
                app.languages.firstOrNull()?.let {
                    add(Stat("ЯЗЫК", it, if (app.languages.size > 1) "+ ${app.languages.size - 1}" else ""))
                }
                val bytes = if (app.sizeBytes > 0) app.sizeBytes else size
                if (bytes > 0) add(Stat("РАЗМЕР", "%.1f".format(bytes / 1048576.0), "МБ"))
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 14.dp)) {
                cells.forEachIndexed { i, s ->
                    if (i > 0) Box(Modifier.padding(vertical = 4.dp).width(1.dp).height(52.dp).background(C.Card2))
                    Column(Modifier.widthIn(min = 120.dp, max = 190.dp).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = C.Gray, maxLines = 1)
                        Text(
                            s.value, fontSize = if (s.value.length > 12) 15.sp else 20.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        if (s.stars != null) Stars(s.stars, 0, 12) else Text(s.sub, fontSize = 12.sp, color = C.Gray, maxLines = 1)
                    }
                }
            }
            Divider1()

            val shownNotes = notes
            if (shownNotes != null) {
                Spacer(Modifier.height(18.dp))
                Text("Что нового", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Row {
                    Text(app.version?.let { "Версия $it" } ?: "", fontSize = 14.sp, color = C.Gray, modifier = Modifier.weight(1f))
                    Text(fmtDate(app.updated) ?: "", fontSize = 14.sp, color = C.Gray)
                }
                Spacer(Modifier.height(8.dp))
                Text(shownNotes, fontSize = 15.sp, maxLines = 8, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.clip(CircleShape).clickable { translate() }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Translate, null, Modifier.size(18.dp), tint = C.Blue)
                    Spacer(Modifier.width(6.dp))
                    Text(if (translating) "Перевожу…" else "Перевести", color = C.Blue, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
                Spacer(Modifier.width(12.dp))
                Box(Modifier.onGloballyPositioned {
                    val p = it.positionInRoot()
                    anchors[2] = IntOffset(p.x.roundToInt(), (p.y + it.size.height).roundToInt())
                }) { Chip(lang.uppercase(), Icons.Filled.ExpandMore) { openMenu = 2 } }
            }
            tError?.let { Text(it, color = C.Red, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)) }

            if (app.screenshots.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                Text("Предпросмотр", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                LazyRow(Modifier.fillMaxWidth().height(340.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(app.screenshots) { i, url ->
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
                Spacer(Modifier.width(10.dp))
                Text("Скриншоты из App Store", color = C.Gray, fontSize = 15.sp, modifier = Modifier.weight(1f))
            }

            if (app.description.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Text(
                    app.description, fontSize = 15.sp,
                    maxLines = if (descExpanded) Int.MAX_VALUE else 5, overflow = TextOverflow.Ellipsis,
                )
                if (!descExpanded) {
                    Text(
                        "ещё", color = C.Blue, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.align(Alignment.End).clickable { descExpanded = true }.padding(vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(app.developer, color = C.Blue, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("Разработчик", color = C.Gray, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Text(
                "Android-пакет: " + (res?.fdroidPkg ?: res?.aptoide?.pkg ?: if (resolved) "не найден" else "ищу…"),
                fontSize = 12.sp, color = C.Gray,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ───────────────────────── Стеклянные меню ─────────────────────────

@Composable
fun MirrorMenu(modifier: Modifier, selected: Mirror, status: Map<Mirror, MirrorStatus>, onPick: (Mirror) -> Unit, onRefresh: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Column(modifier.width(320.dp).heightIn(max = 460.dp).glass(shape).padding(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Зеркало загрузки", fontSize = 13.sp, color = C.Gray, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.Refresh, "Обновить", Modifier.size(20.dp).clickable(onClick = onRefresh), tint = C.Gray)
        }
        LazyColumn(Modifier.weight(1f, fill = false)) {
            items(Mirror.values().toList(), key = { it.name }) { m ->
                val sel = m == selected
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(if (sel) Color(0x33FFFFFF) else Color.Transparent)
                        .clickable { onPick(m) }.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(m.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (m.kind != Kind.AUTO) PingBadge(status[m])
                    if (sel) {
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Filled.Check, null, Modifier.size(18.dp), tint = C.Blue)
                    }
                }
            }
        }
    }
}

@Composable
fun EngineMenu(modifier: Modifier, current: String, rootOk: Boolean, onPick: (String) -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    val shizuku = when {
        SilentInstaller.shizukuReady() -> " ✓"
        SilentInstaller.shizukuRunning() -> " (нужно разрешение)"
        else -> " (не запущен)"
    }
    val items = listOf(
        "auto" to "Авто (Shizuku → Root → обычный)",
        "shizuku" to "Shizuku (без окна)$shizuku",
        "root" to ("Root (без окна)" + if (rootOk) " ✓" else ""),
        "standard" to "Обычный (с подтверждением)",
    )
    Column(modifier.width(300.dp).glass(shape).padding(10.dp)) {
        Text("Установщик", fontSize = 13.sp, color = C.Gray, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
        items.forEach { (id, label) ->
            val sel = id == current
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(if (sel) Color(0x33FFFFFF) else Color.Transparent)
                    .clickable { onPick(id) }.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (sel) Icon(Icons.Filled.Check, null, Modifier.size(18.dp), tint = C.Blue)
            }
        }
    }
}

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
fun LanguageMenu(modifier: Modifier, current: String, favs: List<String>, onPick: (String) -> Unit, onFav: (String) -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    var q by remember { mutableStateOf("") }
    val filtered = LANGS.filter { q.isBlank() || it.label.contains(q, ignoreCase = true) }
    val fav = filtered.filter { it.tag in favs }
    val rest = filtered.filter { it.tag !in favs }

    @Composable
    fun LangRow(l: Lang) {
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

    Column(modifier.width(300.dp).heightIn(max = 420.dp).glass(shape).padding(10.dp)) {
        Row(
            Modifier.fillMaxWidth().height(40.dp).clip(CircleShape).background(Color(0x33FFFFFF)).padding(horizontal = 12.dp),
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
                items(fav, key = { it.tag }) { LangRow(it) }
            }
            item { Text("ВСЕ ЯЗЫКИ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = C.Gray, modifier = Modifier.padding(10.dp, 12.dp, 10.dp, 4.dp)) }
            items(rest, key = { it.tag }) { LangRow(it) }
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
