package com.example.polarai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

@Composable
private fun GameFrame(bg: Color, score: Int, title: String, onExit: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(bg)) {
        content()
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$title  ⭐ $score", fontSize = 20.sp, color = Color.White)
            Button(onClick = onExit) { Text("Назад") }
        }
    }
}

/** 🦭 Тюлень ловит рыбу: води пальцем влево-вправо */
@Composable
fun SealGame(speed: Float, onExit: () -> Unit) {
    var score by remember { mutableIntStateOf(0) }
    var sealX by remember { mutableFloatStateOf(0.5f) }
    var fishX by remember { mutableFloatStateOf(Random.nextFloat()) }
    var fishY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { t ->
                if (last != 0L) {
                    fishY += (t - last) / 1e9f * 0.4f * speed
                    if (fishY >= 1f) {
                        if (abs(fishX - sealX) < 0.12f) score++
                        fishY = 0f
                        fishX = Random.nextFloat()
                    }
                }
                last = t
            }
        }
    }

    GameFrame(Color(0xFF8ED1FF), score, "Тюлени", onExit) {
        BoxWithConstraints(
            Modifier.fillMaxSize().pointerInput(Unit) {
                detectDragGestures { _, d -> sealX = (sealX + d.x / size.width).coerceIn(0f, 1f) }
            }
        ) {
            Text("🐟", fontSize = 36.sp, modifier = Modifier.offset(maxWidth * fishX - 18.dp, maxHeight * fishY * 0.85f))
            Text("🦭", fontSize = 64.sp, modifier = Modifier.offset(maxWidth * sealX - 32.dp, maxHeight * 0.85f))
        }
    }
}

/** 🐧 Пингвин прыгает через льдины: тапай по экрану */
@Composable
fun PenguinGame(speed: Float, onExit: () -> Unit) {
    var score by remember { mutableIntStateOf(0) }
    var py by remember { mutableFloatStateOf(0f) }
    var vy by remember { mutableFloatStateOf(0f) }
    var ox by remember { mutableFloatStateOf(1.1f) }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { t ->
                if (last != 0L) {
                    val dt = (t - last) / 1e9f
                    vy -= 2.8f * dt
                    py = (py + vy * dt).coerceAtLeast(0f)
                    if (py == 0f && vy < 0f) vy = 0f
                    ox -= dt * 0.5f * speed
                    if (ox in 0.08f..0.2f && py < 0.12f) { score = 0; ox = 1.1f }
                    if (ox < -0.1f) { score++; ox = 1.1f }
                }
                last = t
            }
        }
    }

    GameFrame(Color(0xFFCFEFFF), score, "Пингвины", onExit) {
        BoxWithConstraints(
            Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures { if (py == 0f) vy = 1.1f }
            }
        ) {
            val ground = maxHeight * 0.7f
            Box(Modifier.fillMaxWidth().height(maxHeight * 0.3f).offset(y = ground + 48.dp).background(Color.White))
            Text("🧊", fontSize = 48.sp, modifier = Modifier.offset(maxWidth * ox, ground))
            Text("🐧", fontSize = 56.sp, modifier = Modifier.offset(maxWidth * 0.12f, ground - maxHeight * py))
        }
    }
}

/** 🔒 Секретная игра «Аврора»: лови звёзды северного сияния */
@Composable
fun SecretGame(speed: Float, onExit: () -> Unit) {
    var score by remember { mutableIntStateOf(0) }
    var sx by remember { mutableFloatStateOf(0.5f) }
    var sy by remember { mutableFloatStateOf(0.5f) }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(tick) {
        delay((1300 / speed).toLong())
        sx = Random.nextFloat() * 0.85f
        sy = 0.15f + Random.nextFloat() * 0.7f
        tick++
    }

    GameFrame(Color(0xFF0B1030), score, "Аврора 🔒", onExit) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Text("🌌", fontSize = 90.sp, modifier = Modifier.align(Alignment.BottomCenter))
            Text(
                "🌟", fontSize = 52.sp,
                modifier = Modifier
                    .offset(maxWidth * sx, maxHeight * sy)
                    .clickable { score++; sx = Random.nextFloat() * 0.85f; sy = 0.15f + Random.nextFloat() * 0.7f }
            )
        }
    }
}
