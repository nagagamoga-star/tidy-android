package com.naga.tidy.data

/**
 * Pure helpers for bounded thumbnail decoding. The Android loader uses
 * these so sampling stays predictable and testable on the JVM.
 */
object ThumbnailMath {

    const val DEFAULT_EDGE_PX = 128
    const val MAX_CACHE_BYTES = 8 * 1024 * 1024

    fun inSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int = DEFAULT_EDGE_PX,
        reqHeight: Int = DEFAULT_EDGE_PX
    ): Int {
        if (width <= 0 || height <= 0) return 1
        val reqW = reqWidth.coerceAtLeast(1)
        val reqH = reqHeight.coerceAtLeast(1)
        var sample = 1
        if (height > reqH || width > reqW) {
            var halfHeight = height / 2
            var halfWidth = width / 2
            while (halfHeight / sample >= reqH && halfWidth / sample >= reqW) {
                sample *= 2
            }
        }
        return sample.coerceAtLeast(1)
    }

    fun cacheKey(path: String, lastModifiedMs: Long, sizeBytes: Long, edgePx: Int): String =
        "$path|$lastModifiedMs|$sizeBytes|$edgePx"
}
