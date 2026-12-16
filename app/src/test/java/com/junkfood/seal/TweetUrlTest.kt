package com.junkfood.seal

import com.junkfood.seal.ui.page.downloadv2.configure.isTweetUrl
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TweetUrlTest {
    @Test
    fun matchesWholeTweets() {
        assertTrue(isTweetUrl("https://x.com/someone/status/1577719286659006464"))
        assertTrue(isTweetUrl("https://x.com/i/status/1577719286659006464?s=46&t=abc"))
        assertTrue(isTweetUrl("https://mobile.twitter.com/a_b/status/123/"))
    }

    @Test
    fun skipsEverythingElse() {
        assertFalse(isTweetUrl("https://x.com/a/status/123/video/2"))
        assertFalse(isTweetUrl("https://x.com/someone"))
        assertFalse(isTweetUrl("https://www.youtube.com/watch?v=jNQXAC9IVRw"))
        assertFalse(isTweetUrl("https://notx.com/a/status/123"))
    }
}
