package com.example.appstore

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.StarHalf
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

object C {
    val Bg = Color.Black
    val Card = Color(0xFF1C1C1E)
    val Card2 = Color(0xFF2C2C2E)
    val Gray = Color(0xFF8E8E93)
    val Blue = Color(0xFF0A84FF)
    val Green = Color(0xFF30D158)
    val Orange = Color(0xFFFF9F0A)
    val Red = Color(0xFFFF453A)
    val Border = Color(0x33FFFFFF)
}

enum class Tab(val title: String, val icon: ImageVector) {
    TODAY("Сегодня", Icons.Filled.Newspaper),
    GAMES("Игры", Icons.Filled.RocketLaunch),
    APPS("Приложения", Icons.Filled.Layers),
    ARCADE("Arcade", Icons.Filled.SportsEsports),
    SEARCH("Поиск", Icons.Filled.Search),
}

// ───────────────────────── Стекло (размытие фона под элементом) ─────────────────────────

/** Слой с содержимым экрана — его размывают стеклянные элементы, лежащие поверх. */
val LocalBackdrop = compositionLocalOf<GraphicsLayer?> { null }

/**
 * Контент записывается в слой; overlay (панели, меню, кнопки) рисуется поверх
 * и может использовать Modifier.glass() — настоящее размытие того, что под ними.
 */
@Composable
fun BackdropBox(
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit,
    content: @Composable () -> Unit,
) {
    val layer = rememberGraphicsLayer()
    Box(modifier) {
        Box(
            Modifier.fillMaxSize().drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            }
        ) { content() }
        CompositionLocalProvider(LocalBackdrop provides layer) { overlay() }
    }
}

/** «Жидкое стекло»: размытый фон + лёгкая подсветка + светлая кромка. Вне BackdropBox — обычная тёмная заливка. */
@Composable
fun Modifier.glass(shape: Shape): Modifier {
    val source = LocalBackdrop.current
    val blurLayer = rememberGraphicsLayer()
    var origin by remember { mutableStateOf(Offset.Zero) }
    if (Build.VERSION.SDK_INT >= 31) {
        SideEffect { blurLayer.renderEffect = BlurEffect(48f, 48f, TileMode.Clamp) }
    }
    val rim = Brush.linearGradient(listOf(Color(0x99FFFFFF), Color(0x14FFFFFF), Color(0x66FFFFFF)))
    if (source == null) {
        return this.clip(shape).background(C.Card).border(1.dp, rim, shape)
    }
    val fill = if (Build.VERSION.SDK_INT >= 31) Color(0x59101012) else Color(0xE61C1C1E)
    val shine = Brush.verticalGradient(listOf(Color(0x2EFFFFFF), Color(0x08FFFFFF)))
    return this
        .onGloballyPositioned { origin = it.positionInRoot() }
        .clip(shape)
        .drawWithContent {
            blurLayer.record { translate(-origin.x, -origin.y) { drawLayer(source) } }
            drawLayer(blurLayer)
            drawRect(fill)
            drawRect(shine)
            drawContent()
        }
        .border(1.dp, rim, shape)
}

// ───────────────────────── Компоненты ─────────────────────────

@Composable
fun CircleButton(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(Modifier.size(46.dp).glass(CircleShape).clickable(onClick = onClick), Alignment.Center) {
        Icon(icon, desc, tint = Color.White)
    }
}

/** Плавающая стеклянная панель вкладок. */
@Composable
fun FloatingBar(tab: Tab, onTab: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(34.dp)
    Row(
        modifier
            .padding(horizontal = 14.dp)
            .navigationBarsPadding()
            .padding(bottom = 8.dp)
            .fillMaxWidth()
            .height(68.dp)
            .glass(shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Tab.values().forEach { t ->
            val sel = t == tab
            val tint = if (sel) C.Blue else Color.White
            val bubble = RoundedCornerShape(30.dp)
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(bubble)
                    .background(if (sel) Color(0x33FFFFFF) else Color.Transparent)
                    .clickable { onTab(t) },
                Arrangement.Center,
                Alignment.CenterHorizontally,
            ) {
                Icon(t.icon, t.title, tint = tint, modifier = Modifier.size(24.dp))
                Spacer(Modifier.height(2.dp))
                Text(t.title, fontSize = 10.sp, color = tint, maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun AppIcon(url: String?, size: Int) {
    val shape = RoundedCornerShape((size * 0.225f).dp)
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(size.dp).clip(shape).background(C.Card).border(1.dp, C.Border, shape),
    )
}

@Composable
fun GetPill(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = C.Blue,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        maxLines = 1,
        modifier = Modifier.clip(CircleShape).background(Color(0x330A84FF)).clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    )
}

@Composable
fun Chip(text: String, trailing: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.glass(CircleShape).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        Spacer(Modifier.width(4.dp))
        Icon(trailing, null, Modifier.size(16.dp), tint = Color.White)
    }
}

@Composable
fun Stars(rating: Double, count: Long = 0, iconSize: Int = 11) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..5) {
            val icon = when {
                rating >= i -> Icons.Filled.Star
                rating >= i - 0.5 -> Icons.Filled.StarHalf
                else -> Icons.Filled.StarBorder
            }
            Icon(icon, null, Modifier.size(iconSize.dp), tint = C.Gray)
        }
        if (count > 0) {
            Spacer(Modifier.width(4.dp))
            Text(compactCount(count), fontSize = 12.sp, color = C.Gray)
        }
    }
}

@Composable
fun PingBadge(s: MirrorStatus?) {
    val (label, color) = when (s) {
        null, MirrorStatus.Checking -> "…" to C.Gray
        is MirrorStatus.Ok -> "${s.ms} ms" to (if (s.ms < 600) C.Green else C.Orange)
        MirrorStatus.NotListed -> "Нет в списке" to C.Gray
        MirrorStatus.Unavailable -> "Недоступно" to C.Red
    }
    Text(
        label,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun Divider1() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(C.Card2))
}
