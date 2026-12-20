package com.naga.tidy.data

import android.os.Environment
import android.os.StatFs
import java.io.File

/**
 * Walks shared storage. Requires all-files access; without it most roots
 * simply return no files and the UI shows the permission card instead.
 *
 * Android/data and Android/obb are deliberately never entered: Android 11+
 * blocks every app from reading other apps' folders there, and there is no
 * legitimate way around that. Android/media IS readable (WhatsApp etc.).
 */
object Scanner {

    /** Folders scanned, as (directory, display group) pairs. */
    fun roots(): List<Pair<File, String>> {
        val ext = Environment.getExternalStorageDirectory()
        val names = listOf(
            Environment.DIRECTORY_DOWNLOADS,
            Environment.DIRECTORY_DCIM,
            Environment.DIRECTORY_PICTURES,
            Environment.DIRECTORY_MOVIES,
            Environment.DIRECTORY_MUSIC,
            Environment.DIRECTORY_DOCUMENTS,
            "Android/media"
        )
        return names.map { File(ext, it) to it }
    }

    /**
     * Recursive scan. [onProgress] is called with the running file count.
     * Runs on whatever thread calls it — call from Dispatchers.IO.
     */
    fun scan(onProgress: (Int) -> Unit = {}): List<FileItem> {
        val out = ArrayList<FileItem>(4096)
        val trashDir = TrashManager.trashDir()
        for ((root, group) in roots()) {
            if (!root.isDirectory) continue
            val stack = ArrayDeque<File>()
            stack.add(root)
            while (stack.isNotEmpty()) {
                val dir = stack.removeLast()
                val children = try {
                    dir.listFiles()
                } catch (e: SecurityException) {
                    null
                } ?: continue
                for (child in children) {
                    if (child.isDirectory) {
                        // Never enter Tidy's own trash or hidden system folders.
                        if (child == trashDir) continue
                        if (child.name == ".TidyTrash") continue
                        stack.add(child)
                    } else if (child.isFile) {
                        val size = child.length()
                        if (size <= 0L) continue
                        out.add(
                            FileItem(
                                path = child.absolutePath,
                                name = child.name,
                                sizeBytes = size,
                                lastModifiedMs = child.lastModified(),
                                category = categoryForExtension(
                                    child.name.substringAfterLast('.', "")
                                ),
                                rootGroup = group
                            )
                        )
                        if (out.size % 500 == 0) onProgress(out.size)
                    }
                }
            }
        }
        onProgress(out.size)
        return out
    }

    /** Lightweight scan used by the weekly reminder: old files in Downloads only. */
    fun oldDownloadsBytes(olderThanDays: Int): Long {
        val dir = File(
            Environment.getExternalStorageDirectory(),
            Environment.DIRECTORY_DOWNLOADS
        )
        if (!dir.isDirectory) return 0L
        val cutoff = System.currentTimeMillis() - olderThanDays * 86_400_000L
        var total = 0L
        val stack = ArrayDeque<File>()
        stack.add(dir)
        while (stack.isNotEmpty()) {
            val d = stack.removeLast()
            val children = try {
                d.listFiles()
            } catch (e: SecurityException) {
                null
            } ?: continue
            for (c in children) {
                if (c.isDirectory) stack.add(c)
                else if (c.isFile && c.lastModified() < cutoff) total += c.length()
            }
        }
        return total
    }

    /** (usedBytes, totalBytes) for the primary shared storage volume. */
    fun deviceSpace(): Pair<Long, Long> {
        val stat = StatFs(Environment.getExternalStorageDirectory().absolutePath)
        val total = stat.totalBytes
        val free = stat.availableBytes
        return (total - free) to total
    }

    /**
     * Finds duplicate groups among [files]. Delegates to [DuplicateFinder],
     * which fully hashes files up to 50 MB and verifies larger files with a
     * full hash after a first/middle/last sample fingerprint.
     */
    fun findDuplicates(files: List<FileItem>, maxCandidates: Int = 4000): List<DuplicateGroup> =
        DuplicateFinder.findDuplicates(files, maxCandidates)
}
