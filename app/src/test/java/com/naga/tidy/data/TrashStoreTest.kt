package com.naga.tidy.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TrashStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun metadataIsWrittenBeforeTheFileIsMoved() {
        val trashDir = tmp.newFolder("trash")
        val source = tmp.newFile("holiday.jpg")
        source.writeText("photo-bytes")

        var metaPresentWhenMoveStarted = false
        val store = TrashStore(
            trashDir = trashDir,
            nowMs = { 1_700_000_000_000L },
            mover = { from, to ->
                val meta = File(trashDir, to.name + TrashStore.META_SUFFIX)
                metaPresentWhenMoveStarted = meta.isFile &&
                    meta.readLines().getOrNull(1) == "1700000000000"
                from.renameTo(to)
            }
        )

        assertTrue(store.moveToTrash(source))
        assertTrue(metaPresentWhenMoveStarted)
        assertFalse(source.exists())
        assertTrue(File(trashDir, "holiday.jpg").isFile)
        val listed = store.listTrash().single()
        assertEquals(source.absolutePath, listed.originalPath)
        assertEquals(1_700_000_000_000L, listed.trashedAtMs)
    }

    @Test
    fun failedMetadataWriteLeavesTheOriginalFileAlone() {
        // A file where the trash directory should be makes the metadata write fail.
        val trashAsFile = tmp.newFile("not-a-directory")
        val source = tmp.newFile("keep-me.txt")
        source.writeText("important")

        val store = TrashStore(trashAsFile)
        assertFalse(store.moveToTrash(source))
        assertTrue(source.isFile)
        assertEquals("important", source.readText())
    }

    @Test
    fun missingMetadataUsesNowInsteadOfTheFilesOldModifiedTime() {
        val trashDir = tmp.newFolder("trash")
        val orphan = File(trashDir, "old-photo.jpg")
        orphan.writeText("bytes")
        val ancient = 1_000_000L
        assertTrue(orphan.setLastModified(ancient))

        val now = 1_800_000_000_000L
        val store = TrashStore(trashDir, nowMs = { now })
        val listed = store.listTrash().single()

        assertEquals(now, listed.trashedAtMs)
        assertEquals(0L, store.purgeExpired())
        assertTrue(orphan.isFile)
    }

    @Test
    fun restorePutsTheFileBackAndRemovesMetadata() {
        val trashDir = tmp.newFolder("trash")
        val originalDir = tmp.newFolder("Download")
        val source = File(originalDir, "notes.txt")
        source.writeText("hello")
        val store = TrashStore(trashDir, nowMs = { 50L })

        assertTrue(store.moveToTrash(source))
        val item = store.listTrash().single()
        assertTrue(store.restore(item))

        assertTrue(source.isFile)
        assertEquals("hello", source.readText())
        assertTrue(store.listTrash().isEmpty())
        assertFalse(File(item.metaPath).exists())
    }

    @Test
    fun restoreRenamesWhenTheOriginalPathIsOccupied() {
        val trashDir = tmp.newFolder("trash")
        val originalDir = tmp.newFolder("Docs")
        val source = File(originalDir, "report.pdf")
        source.writeText("trashed-copy")
        val store = TrashStore(trashDir)

        assertTrue(store.moveToTrash(source))
        File(originalDir, "report.pdf").writeText("newer-copy")

        val item = store.listTrash().single()
        assertTrue(store.restore(item))
        assertEquals("newer-copy", File(originalDir, "report.pdf").readText())
        assertEquals("trashed-copy", File(originalDir, "report (restored).pdf").readText())
    }

    @Test
    fun purgeExpiredRemovesOnlyFilesOlderThanThirtyDays() {
        val trashDir = tmp.newFolder("trash")
        var now = 10_000_000_000L
        val store = TrashStore(trashDir, nowMs = { now })

        val oldFile = tmp.newFile("old.bin")
        oldFile.writeBytes(ByteArray(20) { 1 })
        val freshFile = tmp.newFile("fresh.bin")
        freshFile.writeBytes(ByteArray(8) { 2 })

        assertTrue(store.moveToTrash(oldFile))
        now += TrashStore.RETENTION_MS + 1
        assertTrue(store.moveToTrash(freshFile))

        val freed = store.purgeExpired()
        assertEquals(20L, freed)
        val remaining = store.listTrash()
        assertEquals(1, remaining.size)
        assertEquals("fresh.bin", remaining.single().name)
    }

    @Test
    fun emptyTrashDeletesEveryHeldFileAndReportsReclaimedBytes() {
        val trashDir = tmp.newFolder("trash")
        val store = TrashStore(trashDir)
        val a = tmp.newFile("a.apk")
        a.writeBytes(ByteArray(11))
        val b = tmp.newFile("b.zip")
        b.writeBytes(ByteArray(7))

        assertTrue(store.moveToTrash(a))
        assertTrue(store.moveToTrash(b))
        assertEquals(18L, reclaimableTrashBytes(store.listTrash()))

        assertEquals(18L, store.emptyTrash())
        assertTrue(store.listTrash().isEmpty())
        assertEquals(0, trashDir.listFiles()?.size ?: 0)
    }
}
