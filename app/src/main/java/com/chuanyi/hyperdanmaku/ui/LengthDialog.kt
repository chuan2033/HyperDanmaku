package com.chuanyi.hyperdanmaku.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.chuanyi.hyperdanmaku.R
import com.chuanyi.hyperdanmaku.config.Config
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** One use of [LengthDialog]; the current value starts out selected so that typing replaces it. */
@Stable
class LengthEdit(val title: String, value: Int, val onConfirm: (Int) -> Unit) {
    val input = value.toString().let { TextFieldState(it, TextRange(0, it.length)) }
    val result get() = input.text.toString().toIntOrNull()?.takeIf { it in Config.LENGTH_RANGE }
}

/** [edit] stays set after [show] turns false, so the content is still there for the exit animation. */
@Composable
internal fun LengthDialog(edit: LengthEdit?, show: Boolean, backdrop: Backdrop, onDismiss: () -> Unit) {
    val confirm = {
        edit?.result?.let {
            edit.onConfirm(it)
            onDismiss()
        }
        Unit
    }
    GlassDialog(
        show = show,
        onDismissRequest = onDismiss,
        backdrop = backdrop,
        title = edit?.title,
        summary = stringResource(R.string.length_range, Config.LENGTH_RANGE.first, Config.LENGTH_RANGE.last),
    ) {
        if (edit == null) return@GlassDialog
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(edit) { focusRequester.requestFocus() }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GlassTextField(
                state = edit.input,
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                inputTransformation = DigitsOnly,
                onKeyboardAction = { confirm() },
                lineLimits = TextFieldLineLimits.SingleLine,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassDialogButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.cancel), style = MiuixTheme.textStyles.button)
                }
                GlassDialogButton(
                    onClick = confirm,
                    modifier = Modifier.weight(1f),
                    enabled = edit.result != null,
                    role = GlassDialogButtonRole.Primary,
                ) {
                    Text(stringResource(R.string.confirm), style = MiuixTheme.textStyles.button)
                }
            }
        }
    }
}

private const val MAX_DIGITS = 3

private val DigitsOnly = InputTransformation {
    if (length > MAX_DIGITS || asCharSequence().any { it !in '0'..'9' }) revertAllChanges()
}
