package com.naga.tidy.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Lean in-memory thumbnail cache. Decoding happens on Dispatchers.IO and
 * never keeps more than [ThumbnailMath.MAX_CACHE_BYTES] of bitmaps, so a
 * long photo list cannot exhaust the heap.
 */
object ThumbnailLoader {

    private val cache = object : LruCache<String, Bitmap>(ThumbnailMath.MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount.coerceAtLeast(1)
    }

    suspend fun load(path: String, edgePx: Int = ThumbnailMath.DEFAULT_EDGE_PX): Bitmap? =
        withContext(Dispatchers.IO) {
            val file = File(path)
            if (!file.isFile) return@withContext null
            val key = ThumbnailMath.cacheKey(path, file.lastModified(), file.length(), edgePx)
            cache.get(key)?.let { return@withContext it }
            val decoded = decode(file, edgePx) ?: return@withContext null
            cache.put(key, decoded)
            decoded
        }

    fun evictAll() {
        cache.evictAll()
    }

    private fun decode(file: File, edgePx: Int): Bitmap? {
        val category = categoryForExtension(file.name.substringAfterLast('.', ""))
        return try {
            when (category) {
                Category.PHOTOS -> decodeImage(file, edgePx)
                Category.VIDEOS -> decodeVideo(file, edgePx)
                else -> null
            }
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            cache.evictAll()
            null
        }
    }

    private fun decodeImage(file: File, edgePx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val sample = ThumbnailMath.inSampleSize(bounds.outWidth, bounds.outHeight, edgePx, edgePx)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    private fun decodeVideo(file: File, edgePx: Int): Bitmap? {
        val sized = try {
            ThumbnailUtils.createVideoThumbnail(file, Size(edgePx, edgePx), null)
        } catch (_: Exception) {
            null
        }
        if (sized != null) return sized

        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }
}
