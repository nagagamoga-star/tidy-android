package com.naga.tidy.data

import java.io.File

data class ScanResult(
    val files: List<FileItem>,
    val folders: List<FolderStat>,
    val emptyFolders: List<EmptyFolder>,
    val roots: List<Pair<String, String>>
) {
    val emptyFiles: List<FileItem> get() = Clutter.emptyFiles(files)
    val junkFiles: List<FileItem> get() = Clutter.junkFiles(files)
    val apkFiles: List<FileItem> get() = Clutter.apkFiles(files)
}

/**
 * JVM-testable shared-storage walk. Collects files (including zero-byte
 * files), rolls folder sizes up to each scan root, and records truly empty
 * folders. Never enters .TidyTrash, Android/data, or Android/obb.
 */
object StorageWalker {

    fun walk(
        roots: List<Pair<File, String>>,
        trashDir: File? = null,
        isActive: () -> Boolean = { true },
        onProgress: (Int) -> Unit = {}
    ): ScanResult {
        val files = ArrayList<FileItem>(4096)
        val emptyFolders = ArrayList<EmptyFolder>()
        val rollup = FolderStats.Rollup()
        val rootPairs = roots.map { it.first.absolutePath to it.second }

        for ((root, group) in roots) {
            Cancellation.check(isActive)
            if (!root.isDirectory) continue
            if (ProtectedPaths.isProtected(root, trashDir)) continue

            val stack = ArrayDeque<File>()
            stack.add(root)
            while (stack.isNotEmpty()) {
                Cancellation.check(isActive)
                val dir = stack.removeLast()
                if (ProtectedPaths.isProtected(dir, trashDir)) continue

                val children = try {
                    dir.listFiles()
                } catch (_: SecurityException) {
                    null
                } ?: continue

                if (children.isEmpty() &&
                    dir.absolutePath != root.absolutePath &&
                    !ProtectedPaths.isHiddenName(dir.name)
                ) {
                    emptyFolders.add(
                        EmptyFolder(
                            path = dir.absolutePath,
                            name = dir.name,
                            rootGroup = group
                        )
                    )
                }

                for (child in children) {
                    Cancellation.check(isActive)
                    if (child.isDirectory) {
                        if (ProtectedPaths.isProtected(child, trashDir)) continue
                        stack.add(child)
                    } else if (child.isFile) {
                        val size = child.length().coerceAtLeast(0L)
                        files.add(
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
                        rollup.addFile(
                            filePath = child.absolutePath,
                            sizeBytes = size,
                            rootPath = root.absolutePath,
                            rootGroup = group
                        )
                        if (files.size % 500 == 0) onProgress(files.size)
                    }
                }
            }
        }

        onProgress(files.size)
        return ScanResult(
            files = files,
            folders = rollup.snapshot(),
            emptyFolders = emptyFolders.sortedBy { it.path },
            roots = rootPairs
        )
    }
}
