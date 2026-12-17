package com.junkfood.seal.util

import com.junkfood.seal.util.DownloadUtil.filesForVideo
import org.junit.Assert.assertEquals
import org.junit.Test

class FilesForVideoTest {
    private val paths = listOf("/dl/Some User [111].mp4", "/dl/Some User [222].mp4")

    @Test
    fun picksTheFileWithThisId() {
        assertEquals(listOf("/dl/Some User [222].mp4"), filesForVideo(paths, "222"))
    }

    @Test
    fun keepsEverythingWhenTheTemplateHasNoId() {
        val noId = listOf("/dl/Some User.mp4")
        assertEquals(noId, filesForVideo(noId, "222"))
    }
}
