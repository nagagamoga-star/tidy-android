package com.naga.tidy.data

import android.os.Environment
import java.io.File

/**
 * Tidy never deletes user files directly. "Cleaning" moves files into
 * .TidyTrash on shared storage, where they sit for 30 days and can be
 * restored to their original location. Only expired trash (30+ days) or
 * files the user explicitly permanently-deletes from the Trash screen
 * are actually removed.
 *
 * Each trashed file gets a sidecar "<name>.tidymeta" text file holding
 * the original absolute path and the time it was trashed.
 */
object TrashManager {

    private const val META_SUFFIX = ".tidymeta"
    private const val RETENTION_MS = 30L * 86_400_000L

    fun trashDir(): File =
        File(Environment.getExternalStorageDirectory(), ".TidyTrash")

    /** Moves [item] to trash. Returns true on success. */
    fun moveToTrash(item: FileItem): Boolean {
        val source = File(item.path)
        if (!source.isFile) return false
        val dir = trashDir()
        if (!dir.exists() && !dir.mkdirs()) return false

        var dest = File(dir, source.name)
        var counter = 1
        while (dest.exists() || File(dir, dest.name + META_SUFFIX).exists()) {
            val base = source.name.substringBeforeLast('.', source.name)
            val ext = source.name.substringAfterLast('.', "")
            dest = File(dir, if (ext.isEmpty()) "$base ($counter)" else "$base ($counter).$ext")
            counter++
        }

        val moved = try {
            source.renameTo(dest) || copyThenDelete(source, dest)
        } catch (e: Exception) {
            false
        }
        if (!moved) return false

        return try {
            File(dir, dest.name + META_SUFFIX).writeText(
                source.absolutePath + "\n" + System.currentTimeMillis()
            )
            true
        } catch (e: Exception) {
            // File is in trash even if metadata failed; listTrash() will
            // still surface it with an unknown original path.
            true
        }
    }

    fun listTrash(): List<TrashItem> {
        val dir = trashDir()
        val files = try {
            dir.listFiles()
        } catch (e: SecurityException) {
            null
        } ?: return emptyList()

        return files
            .filter { it.isFile && !it.name.endsWith(META_SUFFIX) }
            .map { file ->
                val meta = File(dir, file.name + META_SUFFIX)
                var original = ""
                var trashedAt = file.lastModified()
                if (meta.isFile) {
                    try {
                        val lines = meta.readLines()
                        if (lines.isNotEmpty()) original = lines[0]
                        if (lines.size > 1) trashedAt = lines[1].toLongOrNull() ?: trashedAt
                    } catch (e: Exception) {
                        // Keep defaults.
                    }
                }
                TrashItem(
                    trashPath = file.absolutePath,
                    metaPath = meta.absolutePath,
                    originalPath = original,
                    name = file.name,
                    sizeBytes = file.length(),
                    trashedAtMs = trashedAt
                )
            }
            .sortedByDescending { it.trashedAtMs }
    }

    /** Restores a trashed file to its original path. Returns true on success. */
    fun restore(item: TrashItem): Boolean {
        if (item.originalPath.isEmpty()) return false
        val source = File(item.trashPath)
        if (!source.isFile) return false
        var dest = File(item.originalPath)
        dest.parentFile?.mkdirs()
        if (dest.exists()) {
            val base = dest.name.substringBeforeLast('.', dest.name)
            val ext = dest.name.substringAfterLast('.', "")
            dest = File(
                dest.parentFile,
                if (ext.isEmpty()) "$base (restored)" else "$base (restored).$ext"
            )
        }
        val moved = try {
            source.renameTo(dest) || copyThenDelete(source, dest)
        } catch (e: Exception) {
            false
        }
        if (moved) File(item.metaPath).delete()
        return moved
    }

    /** Permanently deletes one trashed file (explicit user action only). */
    fun deleteForever(item: TrashItem): Boolean {
        val ok = File(item.trashPath).delete()
        File(item.metaPath).delete()
        return ok
    }

    /** Deletes trash older than 30 days. Returns bytes freed. */
    fun purgeExpired(): Long {
        val cutoff = System.currentTimeMillis() - RETENTION_MS
        var freed = 0L
        for (item in listTrash()) {
            if (item.trashedAtMs < cutoff) {
                freed += item.sizeBytes
                deleteForever(item)
            }
        }
        return freed
    }

    private fun copyThenDelete(source: File, dest: File): Boolean {
        return try {
            source.inputStream().use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            if (dest.length() == source.length()) {
                source.delete()
            } else {
                dest.delete()
                false
            }
        } catch (e: Exception) {
            dest.delete()
            false
        }
    }
}
