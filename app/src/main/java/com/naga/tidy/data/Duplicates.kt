package com.naga.tidy.data

import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.security.MessageDigest

/**
 * Duplicate detection that stays responsive on a phone while refusing to
 * treat two distinct large files as copies of each other.
 *
 * Files up to [LARGE_FILE_BYTES] are hashed in full. Larger files are first
 * fingerprinted from the first, middle, and last [SAMPLE_BYTES], then every
 * surviving large-file group is verified with a full-file hash before it is
 * reported. One-tap "Select extras" therefore only ever sees verified copies.
 */
object DuplicateFinder {

    const val LARGE_FILE_BYTES = 50L * 1024 * 1024
    const val SAMPLE_BYTES = 1024 * 1024

    fun findDuplicates(
        files: List<FileItem>,
        maxCandidates: Int = 4000,
        largeFileBytes: Long = LARGE_FILE_BYTES,
        sampleBytes: Int = SAMPLE_BYTES,
        isActive: () -> Boolean = { true }
    ): List<DuplicateGroup> {
        Cancellation.check(isActive)
        val bySize = files
            .filter { it.sizeBytes > 0 }
            .groupBy { it.sizeBytes }
            .filterValues { it.size > 1 }

        val candidates = ArrayList<FileItem>()
        for (group in bySize.values) {
            Cancellation.check(isActive)
            if (candidates.size >= maxCandidates) break
            candidates.addAll(group)
        }

        val byQuickHash = HashMap<String, MutableList<FileItem>>()
        for (item in candidates) {
            Cancellation.check(isActive)
            val hash = fingerprint(
                File(item.path),
                item.sizeBytes,
                largeFileBytes,
                sampleBytes,
                isActive
            ) ?: continue
            byQuickHash.getOrPut(hash) { mutableListOf() }.add(item)
        }

        val verified = ArrayList<DuplicateGroup>()
        for ((_, items) in byQuickHash) {
            Cancellation.check(isActive)
            if (items.size < 2) continue
            val size = items.first().sizeBytes
            if (size <= largeFileBytes) {
                verified.add(
                    DuplicateGroup(
                        hash = fingerprint(
                            File(items.first().path),
                            size,
                            largeFileBytes,
                            sampleBytes,
                            isActive
                        ) ?: continue,
                        sizeBytes = size,
                        files = items.sortedBy { it.path }
                    )
                )
            } else {
                // Sample hashes can theoretically collide; confirm with a full hash
                // before anything is offered for one-tap clean-up.
                val byFull = HashMap<String, MutableList<FileItem>>()
                for (item in items) {
                    Cancellation.check(isActive)
                    val full = fullHash(File(item.path), isActive) ?: continue
                    byFull.getOrPut(full) { mutableListOf() }.add(item)
                }
                for ((full, matched) in byFull) {
                    if (matched.size > 1) {
                        verified.add(
                            DuplicateGroup(full, size, matched.sortedBy { it.path })
                        )
                    }
                }
            }
        }

        return verified.sortedByDescending { it.wastedBytes }
    }

    internal fun fingerprint(
        file: File,
        size: Long,
        largeFileBytes: Long = LARGE_FILE_BYTES,
        sampleBytes: Int = SAMPLE_BYTES,
        isActive: () -> Boolean = { true }
    ): String? {
        return if (size <= largeFileBytes) {
            fullHash(file, isActive)
        } else {
            sampleHash(file, size, sampleBytes, isActive)
        }
    }

    internal fun fullHash(file: File, isActive: () -> Boolean = { true }): String? {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    Cancellation.check(isActive)
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            }
            digest.digest().toHex()
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Fast fingerprint for files larger than the full-hash threshold:
     * size plus the first, middle, and last [sampleBytes].
     */
    internal fun sampleHash(
        file: File,
        size: Long,
        sampleBytes: Int = SAMPLE_BYTES,
        isActive: () -> Boolean = { true }
    ): String? {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(size.toString().toByteArray())
            RandomAccessFile(file, "r").use { raf ->
                val window = sampleBytes.toLong().coerceAtMost(size).toInt()
                readWindow(raf, digest, 0L, window, isActive)
                val middle = ((size - window) / 2).coerceAtLeast(0L)
                readWindow(raf, digest, middle, window, isActive)
                val last = (size - window).coerceAtLeast(0L)
                readWindow(raf, digest, last, window, isActive)
            }
            digest.digest().toHex()
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private fun readWindow(
        raf: RandomAccessFile,
        digest: MessageDigest,
        offset: Long,
        length: Int,
        isActive: () -> Boolean
    ) {
        raf.seek(offset)
        val buffer = ByteArray(64 * 1024)
        var remaining = length
        while (remaining > 0) {
            Cancellation.check(isActive)
            val read = raf.read(buffer, 0, minOf(buffer.size, remaining))
            if (read <= 0) break
            digest.update(buffer, 0, read)
            remaining -= read
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
