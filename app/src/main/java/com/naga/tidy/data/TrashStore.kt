package com.naga.tidy.data

import java.io.File

/**
 * File-backed trash that does not depend on Android APIs, so JVM tests can
 * cover metadata, restore, expiry, and emptying.
 *
 * Safety rules:
 * - Metadata is written *before* the file is moved, so a crash or a failed
 *   metadata write cannot leave a newly trashed file looking 30+ days old.
 * - If metadata is missing or unreadable, [listTrash] uses [nowMs] rather
 *   than the file's original last-modified time.
 */
class TrashStore(
    private val trashDir: File,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
    private val mover: (File, File) -> Boolean = { source, dest ->
        source.renameTo(dest) || copyThenDelete(source, dest)
    }
) {

    fun trashDir(): File = trashDir

    /** Moves [item] to trash. Returns true on success. */
    fun moveToTrash(item: FileItem): Boolean = moveToTrash(File(item.path))

    fun moveToTrash(source: File): Boolean {
        if (!source.isFile) return false
        if (!trashDir.exists() && !trashDir.mkdirs()) return false

        val dest = uniqueDest(source.name)
        val meta = metaFile(dest)
        val trashedAt = nowMs()

        // Write metadata first. If this fails, the original file stays put.
        try {
            meta.writeText(source.absolutePath + "\n" + trashedAt)
        } catch (e: Exception) {
            meta.delete()
            return false
        }

        val moved = try {
            mover(source, dest)
        } catch (e: Exception) {
            false
        }
        if (!moved) {
            meta.delete()
            dest.delete()
            return false
        }
        return true
    }

    fun listTrash(): List<TrashItem> {
        val files = try {
            trashDir.listFiles()
        } catch (e: SecurityException) {
            null
        } ?: return emptyList()

        val now = nowMs()
        return files
            .filter { it.isFile && !it.name.endsWith(META_SUFFIX) }
            .map { file ->
                val meta = metaFile(file)
                var original = ""
                // Never fall back to the file's old mtime: a photo last
                // touched months ago would otherwise be purged immediately.
                var trashedAt = now
                if (meta.isFile) {
                    try {
                        val lines = meta.readLines()
                        if (lines.isNotEmpty()) original = lines[0]
                        if (lines.size > 1) {
                            trashedAt = lines[1].toLongOrNull() ?: now
                        }
                    } catch (e: Exception) {
                        trashedAt = now
                    }
                } else {
                    // Best-effort repair so the next listing is stable.
                    try {
                        meta.writeText("\n$now")
                    } catch (_: Exception) {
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
            mover(source, dest)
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
        val cutoff = nowMs() - RETENTION_MS
        var freed = 0L
        for (item in listTrash()) {
            if (item.trashedAtMs < cutoff) {
                freed += item.sizeBytes
                deleteForever(item)
            }
        }
        return freed
    }

    /** Permanently deletes every file currently in trash. Returns bytes freed. */
    fun emptyTrash(): Long {
        var freed = 0L
        for (item in listTrash()) {
            freed += item.sizeBytes
            deleteForever(item)
        }
        // Sweep leftover metadata from interrupted operations.
        trashDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(META_SUFFIX) }
            ?.forEach { it.delete() }
        return freed
    }

    private fun uniqueDest(sourceName: String): File {
        var dest = File(trashDir, sourceName)
        var counter = 1
        while (dest.exists() || metaFile(dest).exists()) {
            val base = sourceName.substringBeforeLast('.', sourceName)
            val ext = sourceName.substringAfterLast('.', "")
            dest = File(
                trashDir,
                if (ext.isEmpty()) "$base ($counter)" else "$base ($counter).$ext"
            )
            counter++
        }
        return dest
    }

    private fun metaFile(trashed: File): File =
        File(trashDir, trashed.name + META_SUFFIX)

    companion object {
        const val META_SUFFIX = ".tidymeta"
        const val RETENTION_MS = 30L * 86_400_000L

        internal fun copyThenDelete(source: File, dest: File): Boolean {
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
}
