package com.naga.tidy.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class EmptyFolderCleanerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun removesAFolderOnlyWhenItIsStillEmpty() {
        val empty = tmp.newFolder("vacant")
        assertTrue(EmptyFolderCleaner.isTrulyEmpty(empty))
        assertTrue(EmptyFolderCleaner.removeIfStillEmpty(empty))
        assertFalse(empty.exists())
    }

    @Test
    fun refusesToRemoveAFolderThatGainedAFile() {
        val dir = tmp.newFolder("maybe-empty")
        assertTrue(EmptyFolderCleaner.isTrulyEmpty(dir))
        File(dir, "appeared.txt").writeText("surprise")
        assertFalse(EmptyFolderCleaner.removeIfStillEmpty(dir))
        assertTrue(dir.isDirectory)
        assertTrue(File(dir, "appeared.txt").isFile)
    }

    @Test
    fun refusesTrashHiddenAndAndroidPrivateFolders() {
        val trash = tmp.newFolder(".TidyTrash")
        val hidden = tmp.newFolder(".cache")
        val data = File(tmp.root, "Android/data/com.example").apply { mkdirs() }
        val obb = File(tmp.root, "Android/obb/com.example").apply { mkdirs() }

        assertFalse(EmptyFolderCleaner.removeIfStillEmpty(trash, trashDir = trash))
        assertTrue(trash.isDirectory)
        assertFalse(EmptyFolderCleaner.removeIfStillEmpty(hidden))
        assertTrue(hidden.isDirectory)
        assertFalse(EmptyFolderCleaner.removeIfStillEmpty(data))
        assertTrue(data.isDirectory)
        assertFalse(EmptyFolderCleaner.removeIfStillEmpty(obb))
        assertTrue(obb.isDirectory)
    }

    @Test
    fun unreadableListingIsNotTreatedAsEmpty() {
        val missing = File(tmp.root, "already-gone")
        assertFalse(EmptyFolderCleaner.isTrulyEmpty(missing))
        assertFalse(EmptyFolderCleaner.removeIfStillEmpty(missing))
    }
}
