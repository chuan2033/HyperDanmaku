package com.chuanyi.hyperdanmaku.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chuanyi.hyperdanmaku.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    SmallTitle(text = title, modifier = Modifier.padding(top = 12.dp))
    GlassCard(modifier = Modifier.padding(horizontal = 12.dp), content = content)
}

@Composable
internal fun BackButton(onBack: () -> Unit) {
    BarButton(MiuixIcons.Symbol.ChevronBackward, stringResource(R.string.back), onBack)
}

@Composable
internal fun BarButton(symbol: VariableSymbol, description: String, onClick: () -> Unit) {
    GlassIconButton(onClick = onClick) {
        Icon(
            painter = rememberSymbolPainter(symbol),
            contentDescription = description,
            modifier = Modifier.size(28.dp),
            tint = MiuixTheme.colorScheme.onSurface,
        )
    }
}

/** Opens links in the browser, doing nothing if the device has none. */
@Composable
internal fun rememberUrlOpener(): (String) -> Unit {
    val uriHandler = LocalUriHandler.current
    return remember(uriHandler) {
        { url ->
            try {
                uriHandler.openUri(url)
            } catch (_: IllegalArgumentException) {
                // No app can open the link.
            }
        }
    }
}
