package com.chuanyi.hyperdanmaku.hook

import org.junit.Assert.assertEquals
import org.junit.Test

class MessageTextTest {
    @Test
    fun keepsWholeMessageWhenUnlimited() {
        val content = "字".repeat(1000)
        assertEquals("名字: $content", formatMessage("名字", content, 0))
    }

    @Test
    fun joinsLines() {
        assertEquals("A: b c", formatMessage("A", "b\r\n\nc", 0))
    }

    @Test
    fun limitCountsWholeCharacters() {
        assertEquals("A: 😀😀...", formatMessage("A", "😀😀😀", 5))
        assertEquals("A: 😀😀😀", formatMessage("A", "😀😀😀", 6))
    }
}
