package com.naga.tidy.data

import java.util.Locale

/**
 * MIME-type helper used when opening a file in the system viewer.
 * Kept free of Android APIs so JVM tests can cover the mapping.
 */
object FilePreview {

    fun extensionOf(fileName: String): String =
        fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)

    fun mimeTypeForFileName(fileName: String): String {
        val ext = extensionOf(fileName)
        if (ext.isEmpty()) return FALLBACK_MIME
        return MIME_BY_EXTENSION[ext] ?: FALLBACK_MIME
    }

    fun isPreviewableMedia(fileName: String): Boolean {
        val category = categoryForExtension(extensionOf(fileName))
        return category == Category.PHOTOS || category == Category.VIDEOS
    }

    const val FALLBACK_MIME = "application/octet-stream"

    private val MIME_BY_EXTENSION: Map<String, String> = mapOf(
        "jpg" to "image/jpeg",
        "jpeg" to "image/jpeg",
        "png" to "image/png",
        "gif" to "image/gif",
        "webp" to "image/webp",
        "bmp" to "image/bmp",
        "heic" to "image/heic",
        "heif" to "image/heif",
        "dng" to "image/x-adobe-dng",
        "svg" to "image/svg+xml",
        "mp4" to "video/mp4",
        "m4v" to "video/mp4",
        "mkv" to "video/x-matroska",
        "webm" to "video/webm",
        "3gp" to "video/3gpp",
        "avi" to "video/x-msvideo",
        "mov" to "video/quicktime",
        "ts" to "video/mp2t",
        "mp3" to "audio/mpeg",
        "wav" to "audio/wav",
        "ogg" to "audio/ogg",
        "m4a" to "audio/mp4",
        "aac" to "audio/aac",
        "flac" to "audio/flac",
        "opus" to "audio/opus",
        "amr" to "audio/amr",
        "pdf" to "application/pdf",
        "txt" to "text/plain",
        "md" to "text/markdown",
        "csv" to "text/csv",
        "rtf" to "application/rtf",
        "html" to "text/html",
        "htm" to "text/html",
        "json" to "application/json",
        "xml" to "text/xml",
        "doc" to "application/msword",
        "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "xls" to "application/vnd.ms-excel",
        "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "ppt" to "application/vnd.ms-powerpoint",
        "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "odt" to "application/vnd.oasis.opendocument.text",
        "epub" to "application/epub+zip",
        "zip" to "application/zip",
        "rar" to "application/vnd.rar",
        "7z" to "application/x-7z-compressed",
        "tar" to "application/x-tar",
        "gz" to "application/gzip",
        "apk" to "application/vnd.android.package-archive"
    )
}
