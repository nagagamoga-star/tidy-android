package com.naga.tidy.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderStatsTest {

    @Test
    fun rollupAddsEachFileToEveryAncestorUpToTheScanRoot() {
        val files = listOf(
            file("/sdcard/DCIM/Camera/a.jpg", 100, "DCIM"),
            file("/sdcard/DCIM/Camera/b.jpg", 50, "DCIM"),
            file("/sdcard/DCIM/Screenshots/c.png", 20, "DCIM")
        )
        val folders = FolderStats.rollup(files, listOf("/sdcard/DCIM" to "DCIM"))

        val camera = folders.single { it.path == "/sdcard/DCIM/Camera" }
        assertEquals(150L, camera.totalBytes)
        assertEquals(2, camera.fileCount)

        val dcim = folders.single { it.path == "/sdcard/DCIM" }
        assertEquals(170L, dcim.totalBytes)
        assertEquals(3, dcim.fileCount)
    }

    @Test
    fun rankLargestOrdersByTotalSizeThenFileCount() {
        val ranked = FolderStats.rankLargest(
            listOf(
                FolderStat("/a", "a", 10, 4, "Download"),
                FolderStat("/b", "b", 90, 1, "Download"),
                FolderStat("/c", "c", 90, 3, "Download"),
                FolderStat("/empty", "empty", 0, 0, "Download")
            )
        )
        assertEquals(listOf("/c", "/b", "/a"), ranked.map { it.path })
    }

    @Test
    fun filesInFolderDoesNotMatchSiblingPrefixes() {
        val files = listOf(
            file("/sdcard/Download/keep.txt", 1, "Download"),
            file("/sdcard/Download2/other.txt", 2, "Download")
        )
        val inside = FolderStats.filesInFolder(files, "/sdcard/Download")
        assertEquals(listOf("keep.txt"), inside.map { it.name })
    }

    private fun file(path: String, size: Long, group: String) = FileItem(
        path = path,
        name = path.substringAfterLast('/'),
        sizeBytes = size,
        lastModifiedMs = 1L,
        category = Category.OTHER,
        rootGroup = group
    )
}
