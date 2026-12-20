package com.naga.tidy.data

import java.util.Locale

enum class Category(val label: String) {
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    APKS("APKs"),
    DOCUMENTS("Documents"),
    AUDIO("Audio"),
    ARCHIVES("Archives"),
    OTHER("Other")
}

data class FileItem(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val category: Category,
    /** Top-level folder it was found in, e.g. "Downloads", "DCIM", "Android/media". */
    val rootGroup: String
) {
    val extension: String get() = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
}

data class CategoryTotal(val category: Category, val bytes: Long, val count: Int)

data class DuplicateGroup(
    val hash: String,
    val sizeBytes: Long,
    val files: List<FileItem>
) {
    /** Space recoverable by keeping one copy. */
    val wastedBytes: Long get() = sizeBytes * (files.size - 1)
}

data class TrashItem(
    val trashPath: String,
    val metaPath: String,
    val originalPath: String,
    val name: String,
    val sizeBytes: Long,
    val trashedAtMs: Long
) {
    val daysLeft: Int
        get() {
            val ageDays = (System.currentTimeMillis() - trashedAtMs) / 86_400_000L
            return (30 - ageDays).toInt().coerceAtLeast(0)
        }
}

fun reclaimableTrashBytes(items: List<TrashItem>): Long = items.sumOf { it.sizeBytes }

data class AppStorage(
    val label: String,
    val packageName: String,
    val appBytes: Long,
    val dataBytes: Long,
    val cacheBytes: Long
) {
    val totalBytes: Long get() = appBytes + dataBytes + cacheBytes
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = -1
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    return if (value >= 100) String.format(Locale.ROOT, "%.0f %s", value, units[unit])
    else String.format(Locale.ROOT, "%.1f %s", value, units[unit])
}

fun categoryForExtension(ext: String): Category = when (ext.lowercase(Locale.ROOT)) {
    "jpg", "jpeg", "png", "gif", "webp", "heic", "heif", "bmp", "svg", "dng", "raw" -> Category.PHOTOS
    "mp4", "mkv", "mov", "avi", "webm", "3gp", "m4v", "ts" -> Category.VIDEOS
    "apk", "apks", "xapk", "aab" -> Category.APKS
    "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "odt", "epub", "rtf" -> Category.DOCUMENTS
    "mp3", "wav", "ogg", "m4a", "aac", "flac", "opus", "amr" -> Category.AUDIO
    "zip", "rar", "7z", "tar", "gz", "xz", "bz2" -> Category.ARCHIVES
    else -> Category.OTHER
}
