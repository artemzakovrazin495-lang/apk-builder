package com.example.appstore

import androidx.compose.foundation.background
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

object C {
    val Bg = Color.Black
    val Card = Color(0xB820222A)
    val Card2 = Color(0xAA30333C)
    val Gray = Color(0xFF8E8E93)
    val Blue = Color(0xFF0A84FF)
    val Green = Color(0xFF30D158)
    val Orange = Color(0xFFFF9F0A)
    val Red = Color(0xFFFF453A)
    val Border = Color(0x48FFFFFF)
    val Glass = Color(0xB820222A)
}

enum class Tab(val title: String, val icon: ImageVector, val query: String?) {
    TODAY("Сегодня", Icons.Filled.Newspaper, "privacy"),
    GAMES("Игры", Icons.Filled.RocketLaunch, "game"),
    APPS("Приложения", Icons.Filled.Layers, "tools"),
    ARCADE("Arcade", Icons.Filled.SportsEsports, "puzzle"),
    SEARCH("Поиск", Icons.Filled.Search, null),
}

@Composable
fun CircleButton(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(46.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(Color(0xCC383B45), Color(0x9920232B)))).border(1.dp, C.Border, CircleShape).clickable(onClick = onClick),
        Alignment.Center,
    ) { Icon(icon, desc, tint = Color.White) }
}

/** Плавающая «стеклянная» нижняя панель, как в App Store. */
@Composable
fun FloatingBar(tab: Tab, onTab: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val tabs = Tab.values()
    val index = tabs.indexOf(tab).coerceAtLeast(0)
    val shape = RoundedCornerShape(34.dp)

    // Левая и правая кромки двигаются независимо, создавая эффект жидкой пилюли.
    val left = remember { Animatable(index.toFloat()) }
    val right = remember { Animatable(index + 1f) }
    var prev by remember { mutableStateOf(index) }

    val leading = spring<Float>(dampingRatio = 0.62f, stiffness = 420f)
    val trailing = spring<Float>(dampingRatio = 0.95f, stiffness = 170f)

    LaunchedEffect(index) {
        val toRight = index >= prev
        prev = index
        launch { left.animateTo(index.toFloat(), if (toRight) trailing else leading) }
        launch { right.animateTo(index + 1f, if (toRight) leading else trailing) }
    }

    var barSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier
            .padding(horizontal = 14.dp)
            .navigationBarsPadding()
            .padding(bottom = 8.dp)
            .fillMaxWidth()
            .height(68.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xE632353E), Color(0xB8171920))))
            .border(1.dp, C.Border, shape)
            .onSizeChanged { barSize = it }
    ) {
        Spacer(
            Modifier.matchParentSize().drawBehind {
                if (barSize == IntSize.Zero) return@drawBehind
                val pad = 4.dp.toPx()
                val gap = 2.dp.toPx()
                val unit = (size.width - pad * 2) / tabs.size
                val l = pad + left.value * unit + gap
                val r = pad + right.value * unit - gap
                val w = (r - l).coerceAtLeast(unit * 0.6f)
                val top = pad
                val h = size.height - pad * 2
                val cr = CornerRadius(h / 2f)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0x3AFFFFFF), Color(0x1AFFFFFF))),
                    topLeft = Offset(l, top),
                    size = Size(w, h),
                    cornerRadius = cr,
                )
                drawRoundRect(
                    color = Color(0x55FFFFFF),
                    topLeft = Offset(l, top),
                    size = Size(w, h),
                    cornerRadius = cr,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        )

        Row(
            Modifier.fillMaxSize().padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            tabs.forEachIndexed { i, t ->
                val sel = i == index
                val tint by animateColorAsState(
                    if (sel) C.Blue else Color.White,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 300f),
                    label = "tint",
                )
                val scale by animateFloatAsState(
                    if (sel) 1.06f else 1f,
                    animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
                    label = "scale",
                )
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(30.dp))
                        .clickable { onTab(t) },
                    Arrangement.Center,
                    Alignment.CenterHorizontally,
                ) {
                    Icon(
                        t.icon, t.title, tint = tint,
                        modifier = Modifier.size(24.dp).graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        },
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        t.title, fontSize = 10.sp, color = tint,
                        maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold,
                    )
                }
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
        modifier = Modifier.clip(CircleShape).background(Color(0x330A84FF)).clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    )
}

@Composable
fun Chip(text: String, trailing: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(Brush.verticalGradient(listOf(Color(0xCC383B45), Color(0x9920232B)))).border(1.dp, C.Border, CircleShape).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        Spacer(Modifier.width(4.dp))
        Icon(trailing, null, Modifier.size(16.dp), tint = Color.White)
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
