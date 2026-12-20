package com.naga.tidy.data

import java.io.File
import java.util.Locale

/**
 * Classification of leftover files that are usually safe to review:
 * zero-byte files, temporary/log leftovers, and leftover APK installers.
 */
object Clutter {

    val JUNK_EXTENSIONS: Set<String> = setOf("tmp", "temp", "log", "bak")

    fun extensionOf(name: String): String =
        name.substringAfterLast('.', "").lowercase(Locale.ROOT)

    fun isEmptyFile(item: FileItem): Boolean = item.sizeBytes == 0L

    fun isJunk(item: FileItem): Boolean = item.extension in JUNK_EXTENSIONS

    fun isApk(item: FileItem): Boolean = item.extension == "apk"

    fun emptyFiles(files: List<FileItem>): List<FileItem> =
        files.filter(::isEmptyFile).sortedBy { it.path }

    fun junkFiles(files: List<FileItem>): List<FileItem> =
        files.filter(::isJunk).sortedByDescending { it.sizeBytes }

    fun apkFiles(files: List<FileItem>): List<FileItem> =
        files.filter(::isApk).sortedByDescending { it.sizeBytes }
}

/**
 * Empty-folder removal is the only time Tidy deletes a directory, and only
 * after the user confirms. The folder is listed again immediately before
 * deletion; anything that is no longer empty, unreadable, or protected is
 * left alone.
 */
object EmptyFolderCleaner {

    fun isTrulyEmpty(dir: File, trashDir: File? = null): Boolean {
        if (!dir.isDirectory) return false
        if (ProtectedPaths.isProtected(dir, trashDir)) return false
        if (ProtectedPaths.isHiddenName(dir.name)) return false
        val children = try {
            dir.listFiles()
        } catch (_: SecurityException) {
            null
        } ?: return false
        return children.isEmpty()
    }

    /**
     * Re-checks [dir] and removes it only if [listFiles] is still empty.
     * Returns true when the directory is gone afterwards.
     */
    fun removeIfStillEmpty(dir: File, trashDir: File? = null): Boolean {
        if (!isTrulyEmpty(dir, trashDir)) return false
        val children = try {
            dir.listFiles()
        } catch (_: SecurityException) {
            null
        }
        if (children == null || children.isNotEmpty()) return false
        return dir.delete() && !dir.exists()
    }
}
