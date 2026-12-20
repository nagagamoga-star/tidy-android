package com.naga.tidy.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatAndCategoryTest {

    @Test
    fun formatBytesUsesReadableUnits() {
        assertEquals("0 B", formatBytes(0))
        assertEquals("512 B", formatBytes(512))
        assertEquals("1.0 KB", formatBytes(1024))
        assertEquals("1.5 KB", formatBytes(1536))
        assertEquals("100 KB", formatBytes(100L * 1024))
        assertEquals("1.0 MB", formatBytes(1024L * 1024))
        assertEquals("1.0 GB", formatBytes(1024L * 1024 * 1024))
    }

    @Test
    fun categoryForExtensionRecognisesCommonTypes() {
        assertEquals(Category.PHOTOS, categoryForExtension("JPG"))
        assertEquals(Category.VIDEOS, categoryForExtension("mp4"))
        assertEquals(Category.APKS, categoryForExtension("apk"))
        assertEquals(Category.DOCUMENTS, categoryForExtension("pdf"))
        assertEquals(Category.AUDIO, categoryForExtension("flac"))
        assertEquals(Category.ARCHIVES, categoryForExtension("zip"))
        assertEquals(Category.OTHER, categoryForExtension("iso"))
        assertEquals(Category.OTHER, categoryForExtension(""))
    }

    @Test
    fun reclaimableTrashBytesSumsHeldFiles() {
        val items = listOf(
            TrashItem("/t/a", "/t/a.tidymeta", "/sd/a", "a", 10, 1L),
            TrashItem("/t/b", "/t/b.tidymeta", "/sd/b", "b", 25, 2L)
        )
        assertEquals(35L, reclaimableTrashBytes(items))
    }
}
