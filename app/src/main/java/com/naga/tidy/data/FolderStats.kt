package com.naga.tidy.data

import java.io.File

data class FolderStat(
    val path: String,
    val name: String,
    val totalBytes: Long,
    val fileCount: Int,
    val rootGroup: String
)

data class EmptyFolder(
    val path: String,
    val name: String,
    val rootGroup: String
)

/**
 * Pure folder-size rollup and ranking. The scanner feeds every visited file
 * into [Rollup]; tests can do the same without touching Android storage.
 */
object FolderStats {

    class Rollup {
        private val folders = LinkedHashMap<String, Acc>()

        fun addFile(filePath: String, sizeBytes: Long, rootPath: String, rootGroup: String) {
            var dir = File(filePath).parentFile ?: return
            val stopAt = File(rootPath).absolutePath
            while (true) {
                val path = dir.absolutePath
                val acc = folders.getOrPut(path) {
                    Acc(
                        name = dir.name.ifEmpty { path },
                        rootGroup = rootGroup
                    )
                }
                acc.totalBytes += sizeBytes.coerceAtLeast(0L)
                acc.fileCount += 1
                if (path == stopAt) break
                dir = dir.parentFile ?: break
            }
        }

        fun snapshot(): List<FolderStat> =
            folders.map { (path, acc) ->
                FolderStat(
                    path = path,
                    name = acc.name,
                    totalBytes = acc.totalBytes,
                    fileCount = acc.fileCount,
                    rootGroup = acc.rootGroup
                )
            }

        private class Acc(
            val name: String,
            val rootGroup: String,
            var totalBytes: Long = 0L,
            var fileCount: Int = 0
        )
    }

    fun rollup(
        files: List<FileItem>,
        roots: List<Pair<String, String>>
    ): List<FolderStat> {
        val acc = Rollup()
        for (file in files) {
            val root = roots.firstOrNull { (rootPath, _) ->
                file.path == rootPath || file.path.startsWith(rootPath + File.separator)
            } ?: continue
            acc.addFile(file.path, file.sizeBytes, root.first, root.second)
        }
        return acc.snapshot()
    }

    fun rankLargest(folders: List<FolderStat>, limit: Int = 200): List<FolderStat> =
        folders
            .filter { it.fileCount > 0 }
            .sortedWith(
                compareByDescending<FolderStat> { it.totalBytes }
                    .thenByDescending { it.fileCount }
                    .thenBy { it.path }
            )
            .take(limit)

    fun filesInFolder(files: List<FileItem>, folderPath: String): List<FileItem> {
        val prefix = if (folderPath.endsWith(File.separator)) {
            folderPath
        } else {
            folderPath + File.separator
        }
        return files
            .filter { it.path.startsWith(prefix) }
            .sortedByDescending { it.sizeBytes }
    }
}
