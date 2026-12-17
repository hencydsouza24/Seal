package com.junkfood.seal.sticker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StickersTest {
    @Test
    fun padsToThreeAndResolvesBack() {
        val one = listOf("1_9.webp")
        assertEquals(listOf("1_9.webp", "pad1_1_9.webp", "pad2_1_9.webp"), Stickers.padded(one))
        assertEquals(one.toSet(), Stickers.padded(one).map(Stickers::realName).toSet())
        val three = listOf("1_a.webp", "2_b.webp", "3_c.webp")
        assertEquals(three, Stickers.padded(three))
    }

    @Test
    fun splitsAtThirty() {
        val files = (100..130).map { "${it}_x.webp" }
        assertEquals(listOf(30, 1), Stickers.chunk(files).map { it.size })
    }

    @Test
    fun onlyVideoLikeFilesConvert() {
        assertTrue(Stickers.canConvert("/sdcard/a b.MP4"))
        assertTrue(Stickers.canConvert("content://x/document/primary%3Aclip.webm"))
        assertFalse(Stickers.canConvert("/sdcard/song.mp3"))
        assertFalse(Stickers.canConvert(null))
    }
}
