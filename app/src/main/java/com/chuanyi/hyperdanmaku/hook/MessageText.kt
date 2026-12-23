package com.chuanyi.hyperdanmaku.hook

private val LINE_BREAKS = Regex("[\\r\\n]+")

/** Builds the single-line danmaku text; [maxLength] <= 0 means unlimited. */
internal fun formatMessage(title: String, content: String, maxLength: Int): String {
    val text = "$title: $content".replace(LINE_BREAKS, " ").trim()
    if (maxLength <= 0 || text.codePointCount(0, text.length) <= maxLength) return text
    return text.substring(0, text.offsetByCodePoints(0, maxLength)) + "..."
}
