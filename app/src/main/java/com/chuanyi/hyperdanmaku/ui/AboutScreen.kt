package com.chuanyi.hyperdanmaku.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chuanyi.hyperdanmaku.BuildConfig
import com.chuanyi.hyperdanmaku.R
import com.chuanyi.hyperdanmaku.ui.effect.BgEffectBackground
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private const val GITHUB = "https://github.com"
private const val REPOSITORY = "chuan2033/HyperDanmaku"
private val DEVELOPERS = listOf("chuan2033", "MiChongs")

@Composable
fun AboutScreen(onOpenLicenses: () -> Unit, onBack: () -> Unit) {
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    // The page is sampled by the bar, the effect alone by the app name drawn on top of it.
    val pageBackdrop = rememberLayerBackdrop()
    val effectBackdrop = rememberLayerBackdrop()
    // How far the header has been scrolled away, from 0 to 1.
    val progress by remember {
        computedStateOf {
            val height = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == 0 }?.size ?: 0
            when {
                listState.firstVisibleItemIndex > 0 -> 1f
                height == 0 -> 0f
                else -> (listState.firstVisibleItemScrollOffset.toFloat() / height).coerceIn(0f, 1f)
            }
        }
    }
    val titleVisible by remember { computedStateOf { progress >= 0.45f } }
    val titleAlpha = animateFloatAsState(if (titleVisible) 1f else 0f, tween(200))
    val openUrl = rememberUrlOpener()

    Scaffold(
        topBar = {
            GlassTopAppBar(
                title = stringResource(R.string.about),
                isContentScrolled = listState.canScrollBackward,
                expandable = false,
                progressiveBlur = true,
                backdrop = pageBackdrop,
                scrollBehavior = scrollBehavior,
                titleAlpha = { titleAlpha.value },
                navigationIcon = { BackButton(onBack) },
            )
        },
    ) { padding ->
        BgEffectBackground(
            dynamicBackground = true,
            modifier = Modifier.fillMaxSize().layerBackdrop(pageBackdrop),
            bgModifier = Modifier.layerBackdrop(effectBackdrop),
            isFullSize = true,
            alpha = { 1f - progress },
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 12.dp,
                ),
            ) {
                item {
                    // Stays in place and fades while the cards scroll over it.
                    Header(
                        backdrop = effectBackdrop,
                        progress = { progress },
                        modifier = Modifier.graphicsLayer {
                            translationY = listState.firstVisibleItemScrollOffset.toFloat()
                        },
                    )
                }
                item {
                    // Keep enough scroll range to collapse the whole header even on tall screens.
                    Box {
                        Spacer(Modifier.fillParentMaxHeight())
                        Column {
                            Section(stringResource(R.string.developers)) {
                                DEVELOPERS.forEach { login ->
                                    ArrowPreference(title = login, onClick = { openUrl("$GITHUB/$login") })
                                }
                            }
                            Section(stringResource(R.string.project)) {
                                ArrowPreference(
                                    title = stringResource(R.string.app_name),
                                    onClick = { openUrl("$GITHUB/$REPOSITORY") },
                                )
                                ArrowPreference(title = stringResource(R.string.licenses), onClick = onOpenLicenses)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.fadeOnScroll(progress: () -> Float, start: Float) = graphicsLayer {
    val fraction = ((progress() - start) / 0.15f).coerceIn(0f, 1f)
    alpha = 1f - fraction
    scaleX = 1f - fraction * 0.05f
    scaleY = scaleX
}

@Composable
private fun Header(backdrop: Backdrop, progress: () -> Float, modifier: Modifier = Modifier) {
    val dark = isSystemInDarkTheme()
    Column(
        modifier = modifier.fillMaxWidth().padding(top = 48.dp, bottom = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(ICON_SIZE).fadeOnScroll(progress, 0.35f)
                .clip(RoundedCornerShape(24.dp)).background(ICON_BACKGROUND),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                // Adaptive icon layers are 108dp, of which the launcher shows the middle 72dp.
                modifier = Modifier.requiredSize(ICON_SIZE * 1.5f),
            )
        }
        Text(
            text = stringResource(R.string.app_name),
            modifier = Modifier
                .padding(top = 12.dp, bottom = 5.dp)
                .fadeOnScroll(progress, 0.20f)
                .textureBlur(
                    backdrop = backdrop,
                    shape = RoundedCornerShape(16.dp),
                    blurRadius = 100f,
                    colors = BlurDefaults.blurColors(blendColors = if (dark) NAME_BLEND_DARK else NAME_BLEND_LIGHT),
                    contentBlendMode = BlendMode.DstIn,
                ),
            color = MiuixTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
            fontSize = 35.sp,
        )
        Text(
            text = stringResource(R.string.version_value, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
            modifier = Modifier.fadeOnScroll(progress, 0.05f),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 14.sp,
        )
    }
}

private val ICON_SIZE = 88.dp

/** Same as drawable/ic_launcher_background. */
private val ICON_BACKGROUND = Color(0xFF3482FF)

/** Blend colors of the logo text in the miuix example app. */
private val NAME_BLEND_LIGHT = listOf(
    BlendColorEntry(Color(0xCC4A4A4A), BlurBlendMode.ColorBurn),
    BlendColorEntry(Color(0xFF4F4F4F), BlurBlendMode.LinearLight),
    BlendColorEntry(Color(0xFF1AF200), BlurBlendMode.Lab),
)
private val NAME_BLEND_DARK = listOf(
    BlendColorEntry(Color(0xE6A1A1A1), BlurBlendMode.ColorDodge),
    BlendColorEntry(Color(0x4DE6E6E6), BlurBlendMode.LinearLight),
    BlendColorEntry(Color(0xFF1AF500), BlurBlendMode.Lab),
)
