package com.example.appstore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(primary = C.Blue, background = Color.Black, surface = Color.Black)
            ) {
                Surface(Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White) {
                    StoreRoot()
                }
            }
        }
    }
}

@Composable
fun StoreRoot(vm: StoreViewModel = viewModel()) {
    var tab by remember { mutableStateOf(Tab.TODAY) }
    var selected by remember { mutableStateOf<StoreApp?>(null) }

    val ctx = LocalContext.current
    LaunchedEffect(Unit) {
        vm.onlyAvailable = Prefs.onlyAvailable(ctx)
        vm.lens = try { LensMaterial.valueOf(Prefs.lens(ctx)) } catch (e: Exception) { LensMaterial.GLASS }
        Installer.clearCache(ctx)
    }
    BackHandler(enabled = selected != null) { selected = null }

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        BackdropBox(
            Modifier.fillMaxSize(),
            overlay = { FloatingBar(tab, { tab = it }, Modifier.align(Alignment.BottomCenter), vm.lens) },
        ) {
            if (tab == Tab.SEARCH) {
                SearchScreen(vm) { selected = it }
            } else {
                FeedScreen(tab, vm) { selected = it }
            }
        }
        selected?.let { app -> DetailScreen(app, onBack = { selected = null }) }
    }
}
