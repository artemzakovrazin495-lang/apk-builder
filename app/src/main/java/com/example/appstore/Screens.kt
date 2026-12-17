package com.example.appstore

import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.NorthEast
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLifecycleOwner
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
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

private val VPN_SECTION = Section(
    title = "VPN",
    subtitle = "Популярные VPN. Доступность и работа зависят от региона",
    term = "vpn-picks",
    picks = listOf(
        AiPick("Proton VPN", listOf("proton")),
        AiPick("1.1.1.1", listOf("cloudflare")),
        AiPick("Windscribe", listOf("windscribe")),
        AiPick("Psiphon", listOf("psiphon")),
        AiPick("Amnezia", listOf("amnezia")),
        AiPick("Outline", listOf("jigsaw", "google")),
        AiPick("Hiddify", listOf("hiddify")),
        AiPick("WireGuard", listOf("wireguard")),
        AiPick("NordVPN", listOf("nord")),
        AiPick("Surfshark", listOf("surfshark")),
        AiPick("Mullvad", listOf("mullvad")),
        AiPick("TunnelBear", listOf("tunnelbear")),
        AiPick("Orbot", listOf("guardian", "tor project")),
    ),
    alwaysShow = true,
)

private val PRIVACY_SECTION = Section(
    title = "Приватность",
    subtitle = "Браузеры, почта и пароли без слежки",
    term = "privacy-picks",
    picks = listOf(
        AiPick("Brave", listOf("brave")),
        AiPick("DuckDuckGo", listOf("duckduckgo")),
        AiPick("Firefox", listOf("mozilla")),
        AiPick("Signal", listOf("signal")),
        AiPick("Proton Mail", listOf("proton")),
        AiPick("Bitwarden", listOf("bitwarden")),
    ),
    alwaysShow = true,
)

private val CREATIVE_SECTION = Section(
    title = "ИИ для творчества и работы",
    subtitle = "Картинки, видео, музыка, тексты",
    term = "ai-creative",
    picks = listOf(
        AiPick("Canva", listOf("canva")),
        AiPick("CapCut", listOf("bytedance", "lemon")),
        AiPick("Suno", listOf("suno")),
        AiPick("ElevenLabs", listOf("elevenlabs")),
        AiPick("Runway", listOf("runway")),
        AiPick("Leonardo", listOf("leonardo")),
        AiPick("Notion", listOf("notion")),
        AiPick("Grammarly", listOf("grammarly")),
    ),
    alwaysShow = true,
)

private val HERO = listOf(
    Triple("Нейросети бесплатно", "Ассистенты, похожие на Claude", Brush.linearGradient(listOf(Color(0xFF7B2FF7), Color(0xFF2F6BFF)))),
    Triple("VPN", "Популярные сервисы одним списком", Brush.linearGradient(listOf(Color(0xFF00B4A6), Color(0xFF0A84FF)))),
    Triple("Приватность", "Браузеры, почта, пароли", Brush.linearGradient(listOf(Color(0xFFFF7A18), Color(0xFFE5246B)))),
)
private val HERO_TARGETS = listOf("ai-free", "vpn-picks", "privacy-picks")

private val SECTIONS: Map<Tab, List<Section>> = mapOf(
    Tab.TODAY to listOf(
        AI_SECTION,
        VPN_SECTION,
        PRIVACY_SECTION,
        CREATIVE_SECTION,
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
        CREATIVE_SECTION,
        PRIVACY_SECTION,
        VPN_SECTION,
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
fun LensChip(vm: StoreViewModel) {
    val ctx = LocalContext.current
    Chip("Линза: ${vm.lens.title}", Icons.Filled.Refresh) {
        val all = LensMaterial.values()
        vm.lens = all[(vm.lens.ordinal + 1) % all.size]
        Prefs.setLens(ctx, vm.lens.name)
    }
}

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
                listOf(app.developer, app.genre, if (app.age.isBlank()) "" else ageWord(app.age).first).filter { it.isNotBlank() }.joinToString(" · "),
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
fun HeroRow(cards: List<Triple<String, String, Brush>>, onClick: (Int) -> Unit) {
    val w = LocalConfiguration.current.screenWidthDp.dp - 56.dp
    LazyRow(
        Modifier.padding(top = 16.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(cards) { i, c ->
            Box(
                Modifier.width(w).height(170.dp).clip(RoundedCornerShape(28.dp)).background(c.third)
                    .clickable { onClick(i) }.padding(20.dp)
            ) {
                Column(Modifier.align(Alignment.BottomStart)) {
                    Text(c.first, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(c.second, fontSize = 14.sp, color = Color(0xCCFFFFFF))
                }
            }
        }
    }
}

@Composable
fun FeedScreen(tab: Tab, vm: StoreViewModel, onOpen: (StoreApp) -> Unit) {
    val secs = SECTIONS[tab].orEmpty()
    val dateLine = remember { SimpleDateFormat("EEEE, d MMMM", Locale("ru")).format(Date()).uppercase() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val err = vm.error
    val errShown = err != null && secs.all { vm.sections[it.term].isNullOrEmpty() }
    val hero = tab == Tab.TODAY

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        state = listState,
        contentPadding = PaddingValues(bottom = 130.dp),
    ) {
        item {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                if (tab == Tab.TODAY) Text(dateLine, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = C.Gray)
                Text(tab.title, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    OnlyAvailableChip(vm)
                    Spacer(Modifier.width(8.dp))
                    LensChip(vm)
                }
            }
        }
        if (hero) {
            item {
                HeroRow(HERO) { i ->
                    val k = secs.indexOfFirst { it.term == HERO_TARGETS[i] }
                    if (k >= 0) scope.launch { listState.animateScrollToItem(2 + (if (errShown) 1 else 0) + k) }
                }
            }
        }
        if (errShown) {
            item { Text("Не удалось загрузить: $err", color = C.Red, modifier = Modifier.padding(16.dp)) }
        }
        secs.forEach { s ->
            item(key = s.term) {
                // секция грузится, только когда до неё доскроллили
                LaunchedEffect(s.term) { vm.loadSections(listOf(s)) }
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

        Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState())) {
            OnlyAvailableChip(vm)
            Spacer(Modifier.width(8.dp))
            LensChip(vm)
        }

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
    var localUri by remember { mutableStateOf<String?>(null) }
    var pendingInstall by remember { mutableStateOf(false) }
    var activePkg by remember { mutableStateOf<String?>(null) }
    var pendingFile by remember { mutableStateOf<File?>(null) }
    var awaitingPerm by remember { mutableStateOf(false) }
    var resumeTick by remember { mutableStateOf(0) }
    var showDiag by remember { mutableStateOf(false) }
    var lastSilentError by remember { mutableStateOf<String?>(null) }
    var revSort by remember { mutableStateOf("mostrecent") }
    var reviews by remember { mutableStateOf<List<Review>>(emptyList()) }
    var revPage by remember { mutableStateOf(0) }
    var revLoading by remember { mutableStateOf(false) }
    var revEnd by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) { }
            val pkg = res?.local?.pkg
            if (pkg != null) {
                Prefs.setLocalApk(ctx, pkg, uri.toString())
                localUri = uri.toString()
            }
        } else {
            pendingInstall = false
        }
    }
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

    fun refreshLocal(r: Resolved?) {
        val l = r?.local
        val u = localUri
        status[Mirror.LOCAL] = when {
            l == null -> MirrorStatus.NotListed
            u == null -> MirrorStatus.NeedFile
            else -> MirrorStatus.Ok(0, u, l.versionName, l.versionCode, l.pkg, l.sizeBytes)
        }
    }

    fun refreshPings(r: Resolved?) {
        Mirror.values().filter { it.kind != Kind.AUTO && it.kind != Kind.LOCAL }.forEach { m ->
            status[m] = MirrorStatus.Checking
            scope.launch { status[m] = Repo.probe(m, r) }
        }
        refreshLocal(r)
    }

    LaunchedEffect(app.id) {
        val r = Repo.resolve(app)
        res = r
        r.local?.let { l ->
            localUri = Prefs.localApk(ctx, l.pkg)
            mirror = Mirror.LOCAL
        }
        resolved = true
        refreshPings(r)
    }

    LaunchedEffect(localUri) { refreshLocal(res) }

    LaunchedEffect(openMenu) {
        if (openMenu == 3) rootOk = withContext(Dispatchers.IO) { SilentInstaller.rootReady() }
    }

    /** Список источников по порядку: выбранный вручную или все рабочие от самого быстрого к медленному. */
    fun candidates(): List<Pair<Mirror, MirrorStatus.Ok>> {
        fun ok(m: Mirror): MirrorStatus.Ok? = (status[m] as? MirrorStatus.Ok)?.takeIf { it.apkUrl != null }
        if (res?.local != null) return listOfNotNull(ok(Mirror.LOCAL)?.let { Mirror.LOCAL to it })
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
    LaunchedEffect(pickNow?.second?.pkg, res) {
        installed = Installer.installedVersion(ctx, pickNow?.second?.pkg ?: res?.local?.pkg ?: app.bundleId)
    }

    // Скачанный файл: сначала Shizuku/root (без окна), затем системный установщик.
    suspend fun finishInstall(f: File, pk: String) {
        when (val r = SilentInstaller.install(ctx, f, engine)) {
            is SilentResult.Success -> {
                installed = Installer.installedVersion(ctx, pk)
                dl = DlState.Idle
                return
            }
            is SilentResult.Failed -> {
                lastSilentError = r.message
                if (engine != "auto") {
                    // выбран Shizuku/Root вручную — не уходим молча в обычный установщик, показываем причину
                    dl = DlState.Failed(r.message)
                    return
                }
            }
            SilentResult.NotAvailable -> Unit
        }
        if (!Installer.canInstall(ctx)) {
            pendingFile = f
            awaitingPerm = true
            activePkg = pk
            dl = DlState.Failed("Разрешите этому приложению установку: включите переключатель в открывшихся настройках и вернитесь — установка продолжится сама.")
            Installer.openInstallPermission(ctx)
            return
        }
        activePkg = pk
        dl = DlState.Installing
        Installer.installSession(ctx, f, pk)
    }

    fun install() {
        val cands = candidates()
        if (cands.isEmpty()) {
            dl = if (!resolved || status.values.any { it is MirrorStatus.Checking }) {
                DlState.Failed("Проверяю зеркала… попробуйте ещё раз")
            } else {
                DlState.Failed("Этого приложения нет на доступных зеркалах (подробности — ниже)")
            }
            showDiag = true
            return
        }
        job = scope.launch {
            dl = DlState.Downloading(0f)
            try {
                var file: File? = null
                var pkg: String? = null
                var lastErr: String? = null
                // если зеркало не отвечает или отдало битый файл — берём следующее по скорости
                for (c in cands) {
                    val url = c.second.apkUrl ?: continue
                    val p = c.second.pkg ?: continue
                    try {
                        val got = if (url.startsWith("content://")) {
                            Installer.copyFromUri(ctx, Uri.parse(url), p, p) { dl = DlState.Downloading(it) }
                        } else {
                            Installer.download(ctx, url, p) { dl = DlState.Downloading(it) }.also { Installer.validateApk(ctx, it, p) }
                        }
                        file = got
                        pkg = p
                        break
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lastErr = "${c.first.title}: ${e.message}"
                        dl = DlState.Downloading(0f)
                        if (url.startsWith("content://")) {
                            // файл исчез или выбран не тот — просим выбрать заново
                            Prefs.setLocalApk(ctx, p, null)
                            localUri = null
                        }
                    }
                }
                val f = file
                val pk = pkg
                if (f == null || pk == null) {
                    dl = DlState.Failed(lastErr ?: "Не удалось скачать ни с одного зеркала")
                    showDiag = true
                    return@launch
                }
                finishInstall(f, pk)
            } catch (e: CancellationException) {
                dl = DlState.Idle
                throw e
            } catch (e: Exception) {
                dl = DlState.Failed(e.message ?: "Ошибка установки")
            }
        }
    }

    // вернулись из настроек разрешения — продолжаем установку уже скачанного файла
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) resumeTick++ }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(resumeTick) {
        val f = pendingFile
        val pk = activePkg
        if (awaitingPerm && f != null && pk != null && Installer.canInstall(ctx)) {
            awaitingPerm = false
            pendingFile = null
            try {
                finishInstall(f, pk)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                dl = DlState.Failed(e.message ?: "Ошибка установки")
            }
        }
    }

    // если окно установки так и не появилось — не висим вечно на «Установка…»
    LaunchedEffect(dl) {
        if (dl is DlState.Installing) {
            delay(60_000)
            if (dl is DlState.Installing) {
                dl = DlState.Failed("Окно установки не появилось. Проверьте, что включена «Установка неизвестных приложений» для этого приложения, либо выберите установщик Shizuku.")
                showDiag = true
            }
        }
    }

    // после выбора файла сразу запускаем установку
    LaunchedEffect(pendingInstall, status[Mirror.LOCAL]) {
        if (pendingInstall && status[Mirror.LOCAL] is MirrorStatus.Ok) {
            pendingInstall = false
            install()
        }
    }

    fun primary() {
        if (res?.local != null && localUri == null) {
            pendingInstall = true
            picker.launch(arrayOf("*/*"))
            return
        }
        val inst = installed
        val latest = chosen()?.second?.versionCode ?: 0L
        if (inst != null && latest <= inst) {
            Installer.launch(ctx, chosen()?.second?.pkg ?: res?.local?.pkg ?: app.bundleId)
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

    fun loadMoreReviews() {
        if (app.id < 0) { revEnd = true; return } // отзывы App Store есть только у приложений из его каталога
        if (revLoading || revEnd) return
        revLoading = true
        val page = revPage + 1
        val sort = revSort
        scope.launch {
            val got = try {
                Repo.reviews(app, sort, page)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
            if (sort == revSort) {
                reviews = reviews + got
                revPage = page
                if (got.size < 20) revEnd = true
            }
            revLoading = false
        }
    }

    LaunchedEffect(app.id, revSort) {
        reviews = emptyList()
        revPage = 0
        revEnd = false
        revLoading = false
        loadMoreReviews()
    }

    BackHandler(enabled = viewer != null || openMenu != 0) {
        if (viewer != null) viewer = null else openMenu = 0
    }

    LaunchedEffect(Unit) {
        InstallEvents.flow.collect { r ->
            if (r.pkg != null && r.pkg == activePkg) {
                if (r.status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                    // системное окно «Установить?» — запускаем из видимого экрана
                    val confirm = r.confirm
                    if (confirm != null) {
                        try {
                            ctx.startActivity(confirm)
                        } catch (e: Exception) {
                            dl = DlState.Failed("Не удалось открыть окно установки: ${e.message}")
                        }
                    }
                } else {
                    installed = Installer.installedVersion(ctx, r.pkg)
                    dl = when (r.status) {
                        PackageInstaller.STATUS_SUCCESS -> DlState.Idle
                        PackageInstaller.STATUS_FAILURE_ABORTED ->
                            DlState.Failed("Установка отменена. Если окна не было — проверьте «Установку неизвестных приложений» или выберите установщик Shizuku.")
                        else -> DlState.Failed(r.message ?: "Не удалось установить (код ${r.status})")
                    }
                }
            }
        }
    }

    val mirrorEntries = if (res?.local != null) listOf(Mirror.AUTO, Mirror.LOCAL)
    else Mirror.values().filter { it.kind != Kind.LOCAL }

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
                        Modifier.menuAt(a, 320), mirror, status, mirrorEntries,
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
                                res?.local != null && localUri == null -> "ВЫБРАТЬ APK"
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
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                Text("Искать в:", color = C.Gray, fontSize = 13.sp)
                Spacer(Modifier.width(8.dp))
                Chip("RuStore", Icons.Filled.NorthEast) {
                    Installer.openUrl(ctx, "https://www.rustore.ru/catalog/search?query=" + Uri.encode(app.name))
                }
                Spacer(Modifier.width(8.dp))
                Chip("Uptodown", Icons.Filled.NorthEast) {
                    val slug = app.name.lowercase().substringBefore(":").replace(Regex("[^a-z0-9]+"), "-").trim('-')
                    Installer.openUrl(
                        ctx,
                        if (slug.isEmpty()) "https://uptodown-android.ru.uptodown.com/android"
                        else "https://$slug.ru.uptodown.com/android",
                    )
                }
            }
            res?.local?.let { l ->
                Text(l.note, color = C.Orange, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                if (localUri != null) {
                    Text(
                        "Выбрать другой файл", color = C.Blue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 6.dp).clickable { pendingInstall = false; picker.launch(arrayOf("*/*")) },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                if (showDiag) "Скрыть подробности установки" else "Подробности установки",
                color = C.Blue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { showDiag = !showDiag }.padding(vertical = 4.dp),
            )
            if (showDiag) {
                val lines = buildList {
                    add("Пакет: " + (res?.local?.pkg ?: res?.fdroidPkg ?: res?.aptoide?.pkg ?: "не найден"))
                    add("Установка из этого приложения разрешена: " + if (Installer.canInstall(ctx)) "да" else "НЕТ")
                    add(
                        "Установщик: $engineTitle · Shizuku: " +
                            if (SilentInstaller.shizukuReady()) "готов"
                            else if (SilentInstaller.shizukuRunning()) "нет разрешения"
                            else "не запущен"
                    )
                    lastSilentError?.let { add("Ошибка Shizuku/root: $it") }
                    Mirror.values().filter { it.kind != Kind.AUTO }.forEach { m ->
                        val txt = when (val st = status[m]) {
                            null, MirrorStatus.Checking -> "проверяю…"
                            is MirrorStatus.Ok -> "ok, ${st.ms} мс"
                            MirrorStatus.NeedFile -> "нужен файл"
                            MirrorStatus.NotListed -> "нет в списке"
                            MirrorStatus.Unavailable -> "недоступно" + (Repo.diag[m.name]?.let { " ($it)" } ?: "")
                        }
                        add("${m.title}: $txt")
                    }
                    Repo.diag["APTOIDE_INFO"]?.let { add("Aptoide: $it") }
                }
                Column(Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(14.dp)).background(C.Card).padding(12.dp)) {
                    lines.forEach { Text(it, fontSize = 12.sp, color = C.Gray) }
                }
            }

            Spacer(Modifier.height(16.dp))
            Divider1()

            val (ageMain, ageSub) = ageWord(app.age)
            val cells = buildList {
                if (app.ratingCount > 0) {
                    add(Stat("ОЦЕНОК: " + compactCount(app.ratingCount).uppercase(), "%.1f".format(app.rating), "", app.rating))
                }
                if (app.age.isNotBlank()) add(Stat("ВОЗРАСТ", ageMain, ageSub))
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
                Text(if (app.id < 0) "Скриншоты из Aptoide" else "Скриншоты из App Store", color = C.Gray, fontSize = 15.sp, modifier = Modifier.weight(1f))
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
            Spacer(Modifier.height(24.dp))
            ReviewsSection(
                app, reviews, revSort, revLoading, !revEnd && reviews.isNotEmpty(), lang,
                onSort = { revSort = it }, onMore = { loadMoreReviews() },
            )
            Spacer(Modifier.height(16.dp))
            Text(app.developer, color = C.Blue, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("Разработчик", color = C.Gray, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Text(
                "Android-пакет: " + (res?.local?.pkg ?: res?.fdroidPkg ?: res?.aptoide?.pkg ?: if (resolved) "не найден" else "ищу…"),
                fontSize = 12.sp, color = C.Gray,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ───────────────────────── Стеклянные меню ─────────────────────────

@Composable
fun MirrorMenu(modifier: Modifier, selected: Mirror, status: Map<Mirror, MirrorStatus>, entries: List<Mirror>, onPick: (Mirror) -> Unit, onRefresh: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Column(modifier.width(320.dp).heightIn(max = 460.dp).glass(shape).padding(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Зеркало загрузки", fontSize = 13.sp, color = C.Gray, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.Refresh, "Обновить", Modifier.size(20.dp).clickable(onClick = onRefresh), tint = C.Gray)
        }
        LazyColumn(Modifier.weight(1f, fill = false)) {
            items(entries, key = { it.name }) { m ->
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


// ───────────────────────── Оценки и отзывы ─────────────────────────

@Composable
fun ReviewCard(r: Review, lang: String) {
    var expanded by remember { mutableStateOf(false) }
    var text by remember(r) { mutableStateOf(r.text) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.width(300.dp).clip(RoundedCornerShape(20.dp)).background(C.Card)
            .clickable { expanded = !expanded }.padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(fmtDay(r.date) ?: "", fontSize = 12.sp, color = C.Gray)
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Stars(r.rating.toDouble(), 0, 12)
            Spacer(Modifier.weight(1f))
            Text(r.author, fontSize = 12.sp, color = C.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(8.dp))
        Text(text, fontSize = 14.sp, maxLines = if (expanded) Int.MAX_VALUE else 7, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        Text(
            if (busy) "Перевожу…" else "Перевести",
            color = C.Blue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable {
                if (!busy) {
                    busy = true
                    scope.launch {
                        try {
                            text = Translator.translate(r.text, lang)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            // оставляем оригинал
                        }
                        busy = false
                    }
                }
            },
        )
    }
}

@Composable
fun ReviewsSection(
    app: StoreApp,
    reviews: List<Review>,
    sort: String,
    loading: Boolean,
    canMore: Boolean,
    lang: String,
    onSort: (String) -> Unit,
    onMore: () -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Оценки и отзывы", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Row(Modifier.clip(CircleShape).background(C.Card).padding(2.dp)) {
                listOf("mostrecent" to "Новые", "mosthelpful" to "Полезные").forEach { (id, title) ->
                    Text(
                        title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        color = if (sort == id) Color.White else C.Gray,
                        modifier = Modifier.clip(CircleShape)
                            .background(if (sort == id) Color(0x33FFFFFF) else Color.Transparent)
                            .clickable { onSort(id) }.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
        if (app.ratingCount > 0) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("%.1f".format(app.rating), fontSize = 44.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.padding(bottom = 8.dp)) {
                    Stars(app.rating, 0, 14)
                    Text("${compactCount(app.ratingCount)} оценок", fontSize = 13.sp, color = C.Gray)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        when {
            loading && reviews.isEmpty() ->
                Box(Modifier.fillMaxWidth().height(80.dp), Alignment.Center) { CircularProgressIndicator(color = C.Blue) }
            reviews.isEmpty() -> Text("Отзывов пока нет", color = C.Gray, fontSize = 14.sp)
            else -> LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(reviews) { r -> ReviewCard(r, lang) }
                if (canMore) {
                    item {
                        Box(Modifier.width(110.dp).height(120.dp).clickable { onMore() }, Alignment.Center) {
                            if (loading) CircularProgressIndicator(color = C.Blue)
                            else Text("Ещё", color = C.Blue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
