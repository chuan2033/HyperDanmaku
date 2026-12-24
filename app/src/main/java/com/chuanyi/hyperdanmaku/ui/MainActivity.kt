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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chuanyi.hyperdanmaku.App
import com.chuanyi.hyperdanmaku.R
import com.chuanyi.hyperdanmaku.config.Config
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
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

// An inactive module receives no bind callback. A late bind still replaces the fallback.
private const val BIND_TIMEOUT_MS = 3_000L

@Composable
private fun Content() {
    val service = App.xposed
    var loaded by remember(service) { mutableStateOf<Settings?>(null) }
    LaunchedEffect(service) {
        loaded = if (service == null) {
            delay(BIND_TIMEOUT_MS)
            Settings(null)
        } else {
            withContext(Dispatchers.IO) {
                Settings(runCatching { service.getRemotePreferences(Config.GROUP) }.getOrNull())
            }
        }
    }
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    val pageStates = rememberSaveableStateHolder()
    val back = {
        pageStates.removeState(page)
        page = page.parent ?: Page.HOME
    }

    val settings = loaded
    if (settings == null && (page == Page.HOME || page == Page.APPS)) {
        Connecting()
        return
    }
    AnimatedContent(
        targetState = if (page == Page.APPS && settings?.available != true) Page.HOME else page,
        transitionSpec = {
            val direction = if (targetState.depth > initialState.depth) 1 else -1
            slideInHorizontally { it * direction } togetherWith slideOutHorizontally { -it * direction }
        },
    ) { shown ->
        // Keeps the scroll position of the pages further up.
        pageStates.SaveableStateProvider(shown) {
            BackHandler(enabled = shown == page && shown.parent != null, onBack = back)
            when (shown) {
                Page.HOME -> if (settings != null) HomeScreen(
                    service = service,
                    settings = settings,
                    onOpenApps = { page = Page.APPS },
                    onOpenAbout = { page = Page.ABOUT },
                )
                Page.APPS -> if (settings != null) AppsScreen(settings, onBack = back)
                Page.ABOUT -> AboutScreen(onOpenLicenses = { page = Page.LICENSES }, onBack = back)
                Page.LICENSES -> LicensesScreen(onBack = back)
            }
        }
    }
}

@Composable
private fun Connecting() {
    Column(
        modifier = Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Text(stringResource(R.string.status_connecting), color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

private enum class Page(val parent: Page?) {
    HOME(null),
    APPS(HOME),
    ABOUT(HOME),
    LICENSES(ABOUT),
    ;

    val depth: Int get() = parent?.let { it.depth + 1 } ?: 0
}
