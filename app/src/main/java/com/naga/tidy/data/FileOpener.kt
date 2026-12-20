package com.naga.tidy.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File

enum class OpenResult {
    OPENED,
    MISSING,
    NO_APP
}

/**
 * Opens a scanned file in whatever system viewer the phone already has.
 * URIs are granted read-only through FileProvider; Tidy never copies the
 * file off the device.
 */
object FileOpener {

    fun mimeType(fileName: String): String {
        val mapped = FilePreview.mimeTypeForFileName(fileName)
        if (mapped != FilePreview.FALLBACK_MIME) return mapped
        val ext = FilePreview.extensionOf(fileName)
        if (ext.isEmpty()) return FilePreview.FALLBACK_MIME
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: FilePreview.FALLBACK_MIME
    }

    fun open(context: Context, path: String): OpenResult {
        val file = File(path)
        if (!file.isFile) return OpenResult.MISSING
        // Trash copies may be previewed; Android/data and Android/obb stay closed.
        if (ProtectedPaths.isAndroidPrivate(file.absolutePath)) return OpenResult.MISSING

        val uri = try {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (_: Exception) {
            return OpenResult.MISSING
        }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType(file.name))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val resolvable = intent.resolveActivity(context.packageManager) != null
        if (!resolvable) return OpenResult.NO_APP

        return try {
            context.startActivity(intent)
            OpenResult.OPENED
        } catch (_: ActivityNotFoundException) {
            OpenResult.NO_APP
        } catch (_: Exception) {
            OpenResult.NO_APP
        }
    }
}
