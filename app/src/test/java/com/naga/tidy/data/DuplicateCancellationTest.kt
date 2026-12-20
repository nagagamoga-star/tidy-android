package com.naga.tidy.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

class DuplicateCancellationTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun findDuplicatesStopsWhenCancelled() {
        val a = write("one.bin", ByteArray(128 * 1024) { 7 })
        val b = write("two.bin", ByteArray(128 * 1024) { 7 })
        var checks = 0
        try {
            DuplicateFinder.findDuplicates(
                files = listOf(item(a), item(b)),
                isActive = {
                    checks++
                    checks < 3
                }
            )
            fail("Expected duplicate search to stop when cancelled")
        } catch (e: CancellationException) {
            assertTrue(checks >= 3)
        }
    }

    @Test
    fun emptyFilesAreIgnoredByDuplicateDetection() {
        val a = tmp.newFile("empty-a.txt")
        val b = tmp.newFile("empty-b.txt")
        assertEquals(0L, a.length())
        assertEquals(0L, b.length())
        val groups = DuplicateFinder.findDuplicates(listOf(item(a), item(b)))
        assertTrue(groups.isEmpty())
    }

    private fun write(name: String, bytes: ByteArray): File {
        val file = tmp.newFile(name)
        file.writeBytes(bytes)
        return file
    }

    private fun item(file: File) = FileItem(
        path = file.absolutePath,
        name = file.name,
        sizeBytes = file.length(),
        lastModifiedMs = file.lastModified(),
        category = categoryForExtension(file.extension),
        rootGroup = "Download"
    )
}
