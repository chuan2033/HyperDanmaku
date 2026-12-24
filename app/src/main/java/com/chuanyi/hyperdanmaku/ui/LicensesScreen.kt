package com.chuanyi.hyperdanmaku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chuanyi.hyperdanmaku.R
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private class Library(val name: String, val author: String, val url: String, val license: String = "Apache-2.0")

/** Everything on releaseRuntimeClasspath plus the compile-only libxposed API, with licenses taken from the POMs. */
private val LIBRARIES = listOf(
    Library("miuix", "compose-miuix-ui", "https://github.com/compose-miuix-ui/miuix"),
    Library("libxposed api", "libxposed", "https://github.com/libxposed/api"),
    Library("libxposed service", "libxposed", "https://github.com/libxposed/service"),
    Library("AndroidX", "The Android Open Source Project", "https://github.com/androidx/androidx"),
    Library("Compose Multiplatform", "JetBrains", "https://github.com/JetBrains/compose-multiplatform"),
    Library("Kotlin", "JetBrains", "https://github.com/JetBrains/kotlin"),
    Library("kotlinx.coroutines", "JetBrains", "https://github.com/Kotlin/kotlinx.coroutines"),
    Library("kotlinx.serialization", "JetBrains", "https://github.com/Kotlin/kotlinx.serialization"),
    Library("JetBrains Java Annotations", "JetBrains", "https://github.com/JetBrains/java-annotations"),
    Library("MaterialKolor", "Jordon de Hoog", "https://github.com/jordond/materialkolor", "MIT, Apache-2.0"),
    Library("Poko", "Drew Hamilton", "https://github.com/drewhamilton/Poko"),
    Library("Guava ListenableFuture", "Google", "https://github.com/google/guava"),
    Library("JSpecify", "The JSpecify Authors", "https://github.com/jspecify/jspecify"),
)

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    val backdrop = rememberLayerBackdrop()
    val openUrl = rememberUrlOpener()
    Scaffold(
        topBar = {
            GlassTopAppBar(
                title = stringResource(R.string.licenses),
                isContentScrolled = listState.canScrollBackward,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                progressiveBlur = true,
                navigationIcon = { BackButton(onBack) },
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
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 12.dp,
            ),
        ) {
            items(LIBRARIES, key = { it.name }) { library ->
                GlassCard(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    ArrowPreference(
                        title = library.name,
                        summary = "${library.author} · ${library.license}",
                        onClick = { openUrl(library.url) },
                    )
                }
            }
        }
    }
}
