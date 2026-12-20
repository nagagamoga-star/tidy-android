package com.naga.tidy.data

import android.os.Environment
import java.io.File

/**
 * Tidy never deletes user files directly. "Cleaning" moves files into
 * .TidyTrash on shared storage, where they sit for 30 days and can be
 * restored to their original location. Space is not reclaimed until trash
 * is emptied or files expire.
 *
 * Each trashed file gets a sidecar "<name>.tidymeta" text file holding
 * the original absolute path and the time it was trashed. Metadata is
 * written before the move so a missing sidecar cannot make a freshly
 * trashed file look expired.
 */
object TrashManager {

    fun trashDir(): File =
        File(Environment.getExternalStorageDirectory(), ".TidyTrash")

    private fun store(): TrashStore = TrashStore(trashDir())

    /** Moves [item] to trash. Returns true on success. */
    fun moveToTrash(item: FileItem): Boolean = store().moveToTrash(item)

    fun listTrash(): List<TrashItem> = store().listTrash()

    /** Restores a trashed file to its original path. Returns true on success. */
    fun restore(item: TrashItem): Boolean = store().restore(item)

    /** Permanently deletes one trashed file (explicit user action only). */
    fun deleteForever(item: TrashItem): Boolean = store().deleteForever(item)

    /** Deletes trash older than 30 days. Returns bytes freed. */
    fun purgeExpired(): Long = store().purgeExpired()

    /** Permanently deletes every file currently in trash. Returns bytes freed. */
    fun emptyTrash(): Long = store().emptyTrash()
}
