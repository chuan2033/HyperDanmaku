package com.chuanyi.hyperdanmaku.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chuanyi.hyperdanmaku.BuildConfig
import com.chuanyi.hyperdanmaku.R
import com.chuanyi.hyperdanmaku.config.Config
import io.github.libxposed.service.XposedService
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.math.roundToInt

@Composable
fun HomeScreen(service: XposedService?, settings: Settings, onOpenApps: () -> Unit, onOpenAbout: () -> Unit) {
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    val backdrop = rememberLayerBackdrop()
    var lengthEdit by remember { mutableStateOf<LengthEdit?>(null) }
    var editingLength by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            GlassTopAppBar(
                title = stringResource(R.string.app_name),
                isContentScrolled = listState.canScrollBackward,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                progressiveBlur = true,
            )
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(MiuixTheme.colorScheme.surface)
                .scrollEndHaptic()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 12.dp,
                bottom = padding.calculateBottomPadding() + 12.dp,
            ),
        ) {
            item { StatusCard(service) }
            item {
                TextSection(settings, onEditLength = {
                    lengthEdit = it
                    editingLength = true
                })
            }
            item {
                Section(stringResource(R.string.section_scroll)) {
                    SwitchPreference(
                        checked = settings.steadySpeed,
                        onCheckedChange = settings::updateSteadySpeed,
                        title = stringResource(R.string.steady_speed),
                        summary = stringResource(R.string.steady_speed_summary),
                        enabled = settings.available,
                    )
                }
            }
            item {
                Section(stringResource(R.string.section_apps)) {
                    ArrowPreference(
                        title = stringResource(R.string.extra_apps),
                        summary = stringResource(R.string.extra_apps_summary),
                        endActions = {
                            Text(
                                text = stringResource(R.string.extra_apps_count, settings.extraApps.size),
                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            )
                        },
                        onClick = onOpenApps,
                        enabled = settings.available,
                    )
                }
            }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp).padding(top = 12.dp)) {
                    ArrowPreference(
                        title = stringResource(R.string.about),
                        endActions = {
                            Text(
                                text = BuildConfig.VERSION_NAME,
                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            )
                        },
                        onClick = onOpenAbout,
                    )
                }
            }
        }
        LengthDialog(lengthEdit, editingLength, backdrop, onDismiss = { editingLength = false })
    }
}

@Composable
private fun StatusCard(service: XposedService?) {
    val active = service != null
    GlassCard(
        modifier = Modifier.padding(horizontal = 12.dp),
        colors = GlassCardDefaults.colors(
            color = if (active) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.error,
        ),
    ) {
        BasicComponent(
            title = stringResource(if (active) R.string.status_active else R.string.status_inactive),
            titleColor = BasicComponentDefaults.titleColor(color = Color.White),
            summary = if (service != null) {
                remember(service) { Triple(service.frameworkName, service.frameworkVersion, service.apiVersion) }
                    .let { (name, version, api) ->
                        stringResource(R.string.status_active_summary, name, version, api)
                    }
            } else {
                stringResource(R.string.status_inactive_summary)
            },
            summaryColor = BasicComponentDefaults.summaryColor(color = Color.White.copy(alpha = 0.8f)),
        )
    }
}

@Composable
private fun TextSection(settings: Settings, onEditLength: (LengthEdit) -> Unit) {
    Section(stringResource(R.string.section_text)) {
        SwitchPreference(
            checked = settings.fullText,
            onCheckedChange = settings::updateFullText,
            title = stringResource(R.string.full_text),
            summary = stringResource(R.string.full_text_summary),
            enabled = settings.available,
        )
        AnimatedVisibility(visible = settings.fullText) {
            SwitchPreference(
                checked = settings.limitLength,
                onCheckedChange = settings::updateLimitLength,
                title = stringResource(R.string.limit_length),
                summary = stringResource(R.string.limit_length_summary),
                enabled = settings.available,
            )
        }
        AnimatedVisibility(visible = settings.fullText && settings.limitLength) {
            Column {
                LengthSlider(
                    title = stringResource(R.string.max_portrait),
                    value = settings.maxPortrait,
                    onValueChange = settings::updateMaxPortrait,
                    onEdit = onEditLength,
                    enabled = settings.available,
                )
                LengthSlider(
                    title = stringResource(R.string.max_landscape),
                    value = settings.maxLandscape,
                    onValueChange = settings::updateMaxLandscape,
                    onEdit = onEditLength,
                    enabled = settings.available,
                )
            }
        }
    }
}

/**
 * Dragging moves in steps of [LENGTH_STEP]; tapping the row opens a dialog for an exact value.
 * Only commits the value when the finger is lifted, as every write goes through the framework.
 */
@Composable
private fun LengthSlider(
    title: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    onEdit: (LengthEdit) -> Unit,
    enabled: Boolean,
) {
    var dragged by remember(value) { mutableStateOf<Float?>(null) }
    val shown = dragged?.let { (it / LENGTH_STEP).roundToInt() * LENGTH_STEP } ?: value
    SliderPreference(
        value = dragged ?: value.toFloat(),
        onValueChange = { dragged = it },
        title = title,
        valueText = stringResource(R.string.length_value, shown),
        onClick = { onEdit(LengthEdit(title, value, onValueChange)) },
        onValueChangeFinished = { onValueChange(shown) },
        valueRange = Config.LENGTH_RANGE.first.toFloat()..Config.LENGTH_RANGE.last.toFloat(),
        enabled = enabled,
    )
}

private const val LENGTH_STEP = 5
