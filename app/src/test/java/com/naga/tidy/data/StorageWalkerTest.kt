package com.naga.tidy.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

class StorageWalkerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun walkIncludesZeroByteFilesAndRollsFolderSizes() {
        val root = tmp.newFolder("Download")
        File(root, "big.bin").writeBytes(ByteArray(100) { 1 })
        File(root, "empty.txt").writeBytes(ByteArray(0))
        val nested = File(root, "Camera").apply { mkdirs() }
        File(nested, "shot.jpg").writeBytes(ByteArray(40) { 2 })

        val result = StorageWalker.walk(listOf(root to "Download"))

        assertEquals(3, result.files.size)
        assertTrue(result.files.any { it.name == "empty.txt" && it.sizeBytes == 0L })
        val download = result.folders.single { it.path == root.absolutePath }
        assertEquals(140L, download.totalBytes)
        assertEquals(3, download.fileCount)
        val camera = result.folders.single { it.path == nested.absolutePath }
        assertEquals(40L, camera.totalBytes)
        assertEquals(1, camera.fileCount)
    }

    @Test
    fun walkRecordsTrulyEmptyFoldersAndSkipsTrashAndHiddenDirs() {
        val root = tmp.newFolder("Documents")
        val empty = File(root, "vacant").apply { mkdirs() }
        File(root, ".secret").mkdirs()
        val trash = File(root, ".TidyTrash").apply { mkdirs() }
        File(trash, "held.jpg").writeText("keep")
        File(root, "notes.txt").writeText("hello")

        val result = StorageWalker.walk(
            roots = listOf(root to "Documents"),
            trashDir = trash
        )

        assertEquals(listOf(empty.absolutePath), result.emptyFolders.map { it.path })
        assertFalse(result.files.any { it.path.startsWith(trash.absolutePath) })
        assertFalse(result.emptyFolders.any { it.name.startsWith(".") })
    }

    @Test
    fun walkNeverEntersAndroidDataOrObb() {
        val root = tmp.newFolder("AndroidMedia")
        val data = File(root, "Android/data/com.example").apply { mkdirs() }
        File(data, "secret.bin").writeBytes(ByteArray(50) { 3 })
        val obb = File(root, "Android/obb/com.example").apply { mkdirs() }
        File(obb, "main.obb").writeBytes(ByteArray(80) { 4 })
        File(root, "visible.jpg").writeBytes(ByteArray(10) { 5 })

        val result = StorageWalker.walk(listOf(root to "Android/media"))

        assertEquals(1, result.files.size)
        assertEquals("visible.jpg", result.files.single().name)
        assertFalse(result.files.any { ProtectedPaths.isAndroidPrivate(it.path) })
    }

    @Test
    fun walkStopsWhenCancelled() {
        val root = tmp.newFolder("Movies")
        repeat(20) { index ->
            File(root, "clip-$index.mp4").writeBytes(ByteArray(8) { 1 })
        }
        var seen = 0
        try {
            StorageWalker.walk(
                roots = listOf(root to "Movies"),
                isActive = {
                    seen++
                    seen < 5
                }
            )
            fail("Expected the walk to stop when cancelled")
        } catch (e: CancellationException) {
            assertTrue(seen >= 5)
        }
    }

    @Test
    fun clutterHelpersClassifyEmptyJunkAndApkFiles() {
        val files = listOf(
            item("zero.txt", 0, "txt"),
            item("scratch.tmp", 12, "tmp"),
            item("old.LOG", 8, "LOG"),
            item("setup.apk", 500, "apk"),
            item("photo.jpg", 90, "jpg")
        )
        assertEquals(listOf("zero.txt"), Clutter.emptyFiles(files).map { it.name })
        assertEquals(setOf("scratch.tmp", "old.LOG"), Clutter.junkFiles(files).map { it.name }.toSet())
        assertEquals(listOf("setup.apk"), Clutter.apkFiles(files).map { it.name })
    }

    private fun item(name: String, size: Long, ext: String) = FileItem(
        path = "/sdcard/Download/$name",
        name = name,
        sizeBytes = size,
        lastModifiedMs = 1L,
        category = categoryForExtension(ext),
        rootGroup = "Download"
    )
}
