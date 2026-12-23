package com.chuanyi.hyperdanmaku.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.chuanyi.hyperdanmaku.App
import com.chuanyi.hyperdanmaku.config.Config
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        setContent {
            MiuixTheme(controller = remember { ThemeController() }) {
                Content()
            }
        }
    }
}

@Composable
private fun Content() {
    val service = App.xposed
    val settings = remember(service) {
        Settings(runCatching { service?.getRemotePreferences(Config.GROUP) }.getOrNull())
    }
    var showApps by rememberSaveable { mutableStateOf(false) }

    AnimatedContent(
        targetState = showApps && settings.available,
        transitionSpec = {
            val direction = if (targetState) 1 else -1
            slideInHorizontally { it * direction } togetherWith slideOutHorizontally { -it * direction }
        },
    ) { apps ->
        if (apps) {
            BackHandler { showApps = false }
            AppsScreen(settings, onBack = { showApps = false })
        } else {
            HomeScreen(service, settings, onOpenApps = { showApps = true })
        }
    }
}
