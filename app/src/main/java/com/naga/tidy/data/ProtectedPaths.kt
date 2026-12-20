package com.naga.tidy.data

import java.io.File

/**
 * Paths Tidy must never enter, list as clutter, or remove.
 * Android 11+ already blocks Android/data and Android/obb; .TidyTrash is
 * Tidy's own holding area and must stay intact until the user empties Trash.
 */
object ProtectedPaths {

    fun isProtected(file: File, trashDir: File? = null): Boolean {
        if (trashDir != null && samePath(file, trashDir)) return true
        return isProtectedPath(file.absolutePath)
    }

    fun isProtectedPath(path: String): Boolean {
        val normalised = path.replace('\\', '/')
        if (normalised.endsWith("/.TidyTrash") || normalised.contains("/.TidyTrash/")) return true
        val name = normalised.substringAfterLast('/')
        if (name == ".TidyTrash") return true
        return isAndroidPrivate(normalised)
    }

    fun isAndroidPrivate(path: String): Boolean {
        val normalised = path.replace('\\', '/')
        return normalised.endsWith("/Android/data") ||
            normalised.contains("/Android/data/") ||
            normalised.endsWith("/Android/obb") ||
            normalised.contains("/Android/obb/")
    }

    fun isHiddenName(name: String): Boolean = name.startsWith(".")

    private fun samePath(a: File, b: File): Boolean =
        a.absolutePath == b.absolutePath
}
