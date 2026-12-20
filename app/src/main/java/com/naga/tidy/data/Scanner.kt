package com.naga.tidy.data

import android.os.Environment
import android.os.StatFs
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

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
     * Finds duplicate groups among [files]. Only same-size files are hashed.
     * Files up to 50 MB are hashed in full; larger files hash the first and
     * last 1 MB plus the size, which is fast and effectively collision-free
     * for this purpose. Capped to keep a huge library responsive.
     */
    fun findDuplicates(files: List<FileItem>, maxCandidates: Int = 4000): List<DuplicateGroup> {
        val bySize = files
            .filter { it.sizeBytes > 0 }
            .groupBy { it.sizeBytes }
            .filterValues { it.size > 1 }
        val candidates = bySize.values.flatten().take(maxCandidates)
        val byHash = HashMap<String, MutableList<FileItem>>()
        for (item in candidates) {
            val hash = hashFile(File(item.path), item.sizeBytes) ?: continue
            byHash.getOrPut(hash) { mutableListOf() }.add(item)
        }
        return byHash.entries
            .filter { it.value.size > 1 }
            .map { (hash, items) ->
                DuplicateGroup(hash, items.first().sizeBytes, items.sortedBy { it.path })
            }
            .sortedByDescending { it.wastedBytes }
    }

    private fun hashFile(file: File, size: Long): String? {
        return try {
            val digest = MessageDigest.getInstance("MD5")
            digest.update(size.toString().toByteArray())
            FileInputStream(file).use { input ->
                val buffer = ByteArray(64 * 1024)
                if (size <= 50L * 1024 * 1024) {
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        digest.update(buffer, 0, read)
                    }
                } else {
                    // First 1 MB.
                    var remaining = 1024 * 1024
                    while (remaining > 0) {
                        val read = input.read(buffer, 0, minOf(buffer.size, remaining))
                        if (read <= 0) break
                        digest.update(buffer, 0, read)
                        remaining -= read
                    }
                    // Last 1 MB.
                    val skip = size - 1024L * 1024 - (1024L * 1024 - remaining)
                    if (skip > 0) input.skip(skip)
                    remaining = 1024 * 1024
                    while (remaining > 0) {
                        val read = input.read(buffer, 0, minOf(buffer.size, remaining))
                        if (read <= 0) break
                        digest.update(buffer, 0, read)
                        remaining -= read
                    }
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            null
        }
    }
}
