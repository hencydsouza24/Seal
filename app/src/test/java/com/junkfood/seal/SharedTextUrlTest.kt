package com.junkfood.seal

import com.junkfood.seal.util.matchUrlFromSharedText
import org.junit.Assert.assertEquals
import org.junit.Test

class SharedTextUrlTest {
    @Test
    fun keepsEveryLinkOnce() {
        assertEquals(
            "https://youtu.be/abc\nhttps://x.com/a/status/1",
            matchUrlFromSharedText(
                "look https://youtu.be/abc and https://x.com/a/status/1 again https://youtu.be/abc"
            ),
        )
    }

    @Test
    fun singleLink() {
        assertEquals("https://youtu.be/abc", matchUrlFromSharedText("watch https://youtu.be/abc"))
    }
}
