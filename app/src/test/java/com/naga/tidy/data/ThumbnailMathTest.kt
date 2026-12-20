package com.naga.tidy.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailMathTest {

    @Test
    fun inSampleSizeKeepsSmallImagesAtFullResolution() {
        assertEquals(1, ThumbnailMath.inSampleSize(80, 60, 128, 128))
    }

    @Test
    fun inSampleSizeDownscalesLargePhotos() {
        val sample = ThumbnailMath.inSampleSize(4000, 3000, 128, 128)
        assertTrue(sample >= 8)
        assertEquals(0, sample % 2)
    }

    @Test
    fun cacheKeyChangesWhenTheFileIsRewritten() {
        val first = ThumbnailMath.cacheKey("/sdcard/DCIM/a.jpg", 10L, 20L, 128)
        val rewritten = ThumbnailMath.cacheKey("/sdcard/DCIM/a.jpg", 11L, 20L, 128)
        assertTrue(first != rewritten)
    }
}
