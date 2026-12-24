package com.chuanyi.hyperdanmaku.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chuanyi.hyperdanmaku.R
import com.chuanyi.hyperdanmaku.config.Config
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassSearchOverlay
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.glassSearchBarTransition
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import java.text.Collator

private const val GET_INSTALLED_APPS = "com.android.permission.GET_INSTALLED_APPS"
private const val ICON_SIZE_DP = 40
private val SEARCH_RESULT_GAP = 12.dp

private class AppInfo(val packageName: String, val label: String)

@Composable
fun AppsScreen(settings: Settings, onBack: () -> Unit) {
    val context = LocalContext.current
    var reload by remember { mutableIntStateOf(0) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { reload++ }
    LaunchedEffect(Unit) {
        if (needsAppListPermission(context)) permission.launch(GET_INSTALLED_APPS)
    }

    val apps by produceState<List<AppInfo>?>(null, reload) {
        val selected = settings.extraApps
        value = withContext(Dispatchers.IO) { loadApps(context, selected) }
    }
    var searching by rememberSaveable { mutableStateOf(false) }

    val searchBarAlpha = rememberGlassSearchBarAlpha(searching)
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    val backdrop = rememberLayerBackdrop()
    Box(Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.graphicsLayer { alpha = searchBarAlpha.value },
            topBar = {
                GlassTopAppBar(
                    title = stringResource(R.string.extra_apps),
                    isContentScrolled = listState.canScrollBackward,
                    contentModifier = Modifier.glassSearchBarTransition(searching) { 1f },
                    backdrop = backdrop,
                    scrollBehavior = scrollBehavior,
                    progressiveBlur = true,
                    navigationIcon = { BackButton(onBack) },
                    actions = {
                        BarButton(MiuixIcons.Symbol.Search, stringResource(R.string.search_apps)) { searching = true }
                    },
                )
            },
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
                    .background(MiuixTheme.colorScheme.surface),
            ) {
                AppList(
                    apps = apps,
                    settings = settings,
                    listState = listState,
                    contentPadding = PaddingValues(
                        top = padding.calculateTopPadding() + 4.dp,
                        bottom = padding.calculateBottomPadding() + 12.dp,
                    ),
                    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                )
            }
        }
        AppSearch(apps, settings, searching, onDismiss = { searching = false })
    }
}

@Composable
private fun AppSearch(apps: List<AppInfo>?, settings: Settings, expanded: Boolean, onDismiss: () -> Unit) {
    val listState = rememberLazyListState()
    GlassSearchOverlay(
        expanded = expanded,
        onDismissRequest = onDismiss,
        label = stringResource(R.string.search_apps),
        scrollMaterialThreshold = GlassSearchOverlayDefaults.VerticalPadding + SEARCH_RESULT_GAP,
        scrollOffset = {
            when {
                listState.layoutInfo.totalItemsCount == 0 -> 0f
                listState.firstVisibleItemIndex > 0 -> Float.MAX_VALUE
                else -> listState.firstVisibleItemScrollOffset.toFloat()
            }
        },
    ) { query ->
        val text = query.trim()
        if (text.isEmpty()) return@GlassSearchOverlay
        val results = remember(apps, text) {
            apps?.filter { it.label.contains(text, ignoreCase = true) || it.packageName.contains(text, ignoreCase = true) }
        }
        val insets = WindowInsets.systemBars.asPaddingValues()
        AppList(
            apps = results,
            settings = settings,
            listState = listState,
            contentPadding = PaddingValues(
                top = insets.calculateTopPadding() + GlassSearchOverlayDefaults.BarHeight +
                    GlassSearchOverlayDefaults.VerticalPadding * 2 + SEARCH_RESULT_GAP,
                bottom = insets.calculateBottomPadding() + 12.dp,
            ),
        )
    }
}

/** Shows a progress indicator while [apps] is null. */
@Composable
private fun AppList(
    apps: List<AppInfo>?,
    settings: Settings,
    listState: LazyListState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    if (apps.isNullOrEmpty()) {
        Box(Modifier.fillMaxSize().padding(contentPadding).imePadding(), contentAlignment = Alignment.Center) {
            if (apps == null) {
                CircularProgressIndicator()
            } else {
                Text(stringResource(R.string.no_apps), color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
        }
        return
    }
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .scrollEndHaptic()
            .then(modifier),
        contentPadding = contentPadding,
    ) {
        items(apps, key = { it.packageName }) { app ->
            GlassCard(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                SwitchPreference(
                    checked = app.packageName in settings.extraApps,
                    onCheckedChange = { settings.setExtraApp(app.packageName, it) },
                    title = app.label,
                    summary = app.packageName,
                    startAction = { AppIcon(app.packageName) },
                )
            }
        }
    }
}

@Composable
private fun AppIcon(packageName: String) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(null, packageName) {
        value = withContext(Dispatchers.IO) { loadIcon(context, packageName) }
    }
    Box(Modifier.padding(end = 4.dp).size(ICON_SIZE_DP.dp)) {
        icon?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
    }
}

private fun loadIcon(context: Context, packageName: String): ImageBitmap? = runCatching {
    val size = (ICON_SIZE_DP * context.resources.displayMetrics.density).toInt()
    val drawable = context.packageManager.getApplicationIcon(packageName)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    drawable.setBounds(0, 0, size, size)
    drawable.draw(Canvas(bitmap))
    bitmap.asImageBitmap()
}.getOrNull()

/** The permission only exists on HyperOS; other systems do not know it. */
private fun needsAppListPermission(context: Context): Boolean {
    val defined = runCatching { context.packageManager.getPermissionInfo(GET_INSTALLED_APPS, 0) }.isSuccess
    return defined && context.checkSelfPermission(GET_INSTALLED_APPS) != PackageManager.PERMISSION_GRANTED
}

/** Launchable apps the stock list does not cover, with the already [selected] ones first. */
private fun loadApps(context: Context, selected: Set<String>): List<AppInfo> {
    val pm = context.packageManager
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val collator = Collator.getInstance()
    return pm.queryIntentActivities(launcher, PackageManager.ResolveInfoFlags.of(0))
        .map { it.activityInfo.applicationInfo }
        .distinctBy { it.packageName }
        .filter { it.packageName !in Config.STOCK_APPS && it.packageName != context.packageName }
        .map { AppInfo(it.packageName, it.loadLabel(pm).toString()) }
        .sortedWith(compareByDescending<AppInfo> { it.packageName in selected }.thenBy(collator) { it.label })
}
