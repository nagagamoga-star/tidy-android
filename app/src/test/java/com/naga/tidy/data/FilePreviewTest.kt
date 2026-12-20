package com.naga.tidy.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilePreviewTest {

    @Test
    fun mimeTypesCoverCommonPhoneFiles() {
        assertEquals("image/jpeg", FilePreview.mimeTypeForFileName("Holiday.JPG"))
        assertEquals("video/mp4", FilePreview.mimeTypeForFileName("clip.mp4"))
        assertEquals("audio/mpeg", FilePreview.mimeTypeForFileName("song.mp3"))
        assertEquals("application/pdf", FilePreview.mimeTypeForFileName("notes.pdf"))
        assertEquals(
            "application/vnd.android.package-archive",
            FilePreview.mimeTypeForFileName("game.apk")
        )
        assertEquals("application/zip", FilePreview.mimeTypeForFileName("archive.zip"))
        assertEquals("text/plain", FilePreview.mimeTypeForFileName("readme.txt"))
    }

    @Test
    fun unknownOrMissingExtensionsFallBackToOctetStream() {
        assertEquals(FilePreview.FALLBACK_MIME, FilePreview.mimeTypeForFileName("mystery"))
        assertEquals(FilePreview.FALLBACK_MIME, FilePreview.mimeTypeForFileName("file.unknownext"))
        assertEquals(FilePreview.FALLBACK_MIME, FilePreview.mimeTypeForFileName(""))
    }

    @Test
    fun previewableMediaIsLimitedToPhotosAndVideos() {
        assertTrue(FilePreview.isPreviewableMedia("shot.webp"))
        assertTrue(FilePreview.isPreviewableMedia("movie.mkv"))
        assertFalse(FilePreview.isPreviewableMedia("notes.pdf"))
        assertFalse(FilePreview.isPreviewableMedia("setup.apk"))
    }
}
