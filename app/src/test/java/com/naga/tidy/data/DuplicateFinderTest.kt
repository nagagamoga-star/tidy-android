package com.naga.tidy.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DuplicateFinderTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun identicalSmallFilesAreGrouped() {
        val a = write("one.txt", "same-content")
        val b = write("two.txt", "same-content")
        val groups = DuplicateFinder.findDuplicates(listOf(item(a), item(b)))
        assertEquals(1, groups.size)
        assertEquals(2, groups.single().files.size)
        assertEquals(a.length(), groups.single().wastedBytes)
    }

    @Test
    fun sameSizeDifferentContentIsNotADuplicate() {
        val a = write("a.bin", "aaaa")
        val b = write("b.bin", "bbbb")
        val groups = DuplicateFinder.findDuplicates(listOf(item(a), item(b)))
        assertTrue(groups.isEmpty())
    }

    @Test
    fun largeFilesThatShareEndsButDifferInTheMiddleAreNotDuplicates() {
        val sample = 1024
        val threshold = 4096L
        val size = 12 * 1024
        val first = ByteArray(sample) { 1 }
        val last = ByteArray(sample) { 9 }
        val middleA = ByteArray(size - 2 * sample) { 3 }
        val middleB = ByteArray(size - 2 * sample) { 4 }

        val a = writeBytes("video-a.mp4", first + middleA + last)
        val b = writeBytes("video-b.mp4", first + middleB + last)
        assertEquals(a.length(), b.length())

        val groups = DuplicateFinder.findDuplicates(
            files = listOf(item(a), item(b)),
            largeFileBytes = threshold,
            sampleBytes = sample
        )
        assertTrue(
            "Distinct large files must not be reported as duplicates",
            groups.isEmpty()
        )
    }

    @Test
    fun identicalLargeFilesAreVerifiedAndGrouped() {
        val sample = 1024
        val threshold = 4096L
        val payload = ByteArray(12 * 1024) { index -> (index % 251).toByte() }
        val a = writeBytes("copy-a.mkv", payload)
        val b = writeBytes("copy-b.mkv", payload)

        val groups = DuplicateFinder.findDuplicates(
            files = listOf(item(a), item(b)),
            largeFileBytes = threshold,
            sampleBytes = sample
        )
        assertEquals(1, groups.size)
        assertEquals(2, groups.single().files.size)
        assertEquals(
            DuplicateFinder.fullHash(a),
            groups.single().hash
        )
    }

    @Test
    fun sampleHashIncludesTheMiddleOfALargeFile() {
        val sample = 1024
        val size = 12 * 1024
        val first = ByteArray(sample) { 1 }
        val last = ByteArray(sample) { 9 }
        val a = writeBytes("a.bin", first + ByteArray(size - 2 * sample) { 3 } + last)
        val b = writeBytes("b.bin", first + ByteArray(size - 2 * sample) { 4 } + last)

        val hashA = DuplicateFinder.sampleHash(a, a.length(), sample)
        val hashB = DuplicateFinder.sampleHash(b, b.length(), sample)
        assertTrue(hashA != null && hashB != null && hashA != hashB)
    }

    private fun write(name: String, text: String): File {
        val file = tmp.newFile(name)
        file.writeText(text)
        return file
    }

    private fun writeBytes(name: String, bytes: ByteArray): File {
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
