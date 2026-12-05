package com.xbot.kotogram.core.media.extensions

import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.LocalFile
import io.xbot.tdlib.api.Minithumbnail
import io.xbot.tdlib.api.Photo
import io.xbot.tdlib.api.PhotoSize
import io.xbot.tdlib.api.RemoteFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class PhotoExtTest {
    private val small = size("s", 90, id = 1)
    private val medium = size("m", 320, id = 2)
    private val large = size("y", 1280, id = 3)
    private val photo = Photo(sizes = [large, small, medium])

    @Test
    fun theSmallestSizeThatCoversTheViewIsTaken() {
        assertEquals(medium, photo.fitting(width = 200, height = 200))
        assertEquals(small, photo.fitting(width = 50, height = 50))
    }

    @Test
    fun aViewLargerThanEverySizeTakesTheLargest() {
        assertEquals(large, photo.fitting(width = 4000, height = 4000))
    }

    @Test
    fun theThumbnailIsTheMiniThumbnailElseTheSmallestSize() {
        val bytes = byteArrayOf(1, 2, 3)
        assertSame(bytes, photo.copy(minithumbnail = Minithumbnail(width = 40, height = 40, data = bytes)).thumbnail())
        assertEquals(small.photo, photo.thumbnail())
    }

    private fun size(
        type: String,
        side: Int,
        id: Int,
    ) = PhotoSize(
        type = type,
        photo = File(id = id, local = LocalFile(), remote = RemoteFile()),
        width = side,
        height = side,
    )
}
