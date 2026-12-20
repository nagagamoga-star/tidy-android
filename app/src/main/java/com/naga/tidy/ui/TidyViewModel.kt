package com.naga.tidy.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.naga.tidy.data.AppStats
import com.naga.tidy.data.AppStorage
import com.naga.tidy.data.Category
import com.naga.tidy.data.CategoryTotal
import com.naga.tidy.data.DuplicateGroup
import com.naga.tidy.data.FileItem
import com.naga.tidy.data.Prefs
import com.naga.tidy.data.Scanner
import com.naga.tidy.data.TrashItem
import com.naga.tidy.data.TrashManager
import com.naga.tidy.data.formatBytes
import com.naga.tidy.data.reclaimableTrashBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TidyUiState(
    val scanning: Boolean = false,
    val scannedCount: Int = 0,
    val hasScanned: Boolean = false,
    val files: List<FileItem> = emptyList(),
    val deviceUsedBytes: Long = 0,
    val deviceTotalBytes: Long = 0,
    val oldDays: Int = 90,
    val duplicates: List<DuplicateGroup> = emptyList(),
    val findingDuplicates: Boolean = false,
    val duplicatesChecked: Boolean = false,
    val apps: List<AppStorage> = emptyList(),
    val appsLoading: Boolean = false,
    val trash: List<TrashItem> = emptyList(),
    val reminderEnabled: Boolean = true,
    val message: String? = null
) {
    val categoryTotals: List<CategoryTotal>
        get() = Category.entries.map { category ->
            val inCategory = files.filter { it.category == category }
            CategoryTotal(category, inCategory.sumOf { it.sizeBytes }, inCategory.size)
        }.sortedByDescending { it.bytes }

    val scannedBytes: Long get() = files.sumOf { it.sizeBytes }

    val largest: List<FileItem>
        get() = files.sortedByDescending { it.sizeBytes }.take(300)

    val oldFiles: List<FileItem>
        get() {
            val cutoff = System.currentTimeMillis() - oldDays * 86_400_000L
            return files.filter { it.lastModifiedMs < cutoff }
                .sortedByDescending { it.sizeBytes }
                .take(300)
        }

    val downloads: List<FileItem>
        get() = files.filter { it.rootGroup == "Download" }
            .sortedByDescending { it.sizeBytes }

    val trashBytes: Long get() = reclaimableTrashBytes(trash)
}

class TidyViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(
        TidyUiState(
            oldDays = Prefs.oldDays(application),
            reminderEnabled = Prefs.reminderEnabled(application)
        )
    )
    val state: StateFlow<TidyUiState> = _state.asStateFlow()

    fun scan() {
        if (_state.value.scanning) return
        _state.value = _state.value.copy(scanning = true, scannedCount = 0)
        viewModelScope.launch {
            val files = withContext(Dispatchers.IO) {
                TrashManager.purgeExpired()
                Scanner.scan { count ->
                    _state.value = _state.value.copy(scannedCount = count)
                }
            }
            val (used, total) = withContext(Dispatchers.IO) { Scanner.deviceSpace() }
            val trash = withContext(Dispatchers.IO) { TrashManager.listTrash() }
            _state.value = _state.value.copy(
                scanning = false,
                hasScanned = true,
                files = files,
                deviceUsedBytes = used,
                deviceTotalBytes = total,
                trash = trash,
                duplicates = emptyList(),
                duplicatesChecked = false
            )
        }
    }

    fun setOldDays(days: Int) {
        Prefs.setOldDays(getApplication<Application>(), days)
        _state.value = _state.value.copy(oldDays = days)
    }

    fun findDuplicates() {
        if (_state.value.findingDuplicates) return
        _state.value = _state.value.copy(findingDuplicates = true)
        viewModelScope.launch {
            val groups = withContext(Dispatchers.IO) {
                Scanner.findDuplicates(_state.value.files)
            }
            _state.value = _state.value.copy(
                duplicates = groups,
                findingDuplicates = false,
                duplicatesChecked = true
            )
        }
    }

    fun loadApps() {
        if (_state.value.appsLoading) return
        _state.value = _state.value.copy(appsLoading = true)
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) { AppStats.loadApps(getApplication<Application>()) }
            _state.value = _state.value.copy(apps = apps, appsLoading = false)
        }
    }

    fun refreshTrash() {
        viewModelScope.launch {
            val trash = withContext(Dispatchers.IO) { TrashManager.listTrash() }
            _state.value = _state.value.copy(trash = trash)
        }
    }

    fun refreshDeviceSpace() {
        viewModelScope.launch {
            val (used, total) = withContext(Dispatchers.IO) { Scanner.deviceSpace() }
            _state.value = _state.value.copy(
                deviceUsedBytes = used,
                deviceTotalBytes = total
            )
        }
    }

    /** Moves the given files to trash (never deletes outright). */
    fun moveToTrash(items: List<FileItem>) {
        viewModelScope.launch {
            val movedPaths = withContext(Dispatchers.IO) {
                items.filter { TrashManager.moveToTrash(it) }.map { it.path }.toSet()
            }
            val trash = withContext(Dispatchers.IO) { TrashManager.listTrash() }
            val held = items.filter { it.path in movedPaths }.sumOf { it.sizeBytes }
            _state.value = _state.value.copy(
                files = _state.value.files.filter { it.path !in movedPaths },
                duplicates = _state.value.duplicates
                    .map { group ->
                        group.copy(files = group.files.filter { it.path !in movedPaths })
                    }
                    .filter { it.files.size > 1 },
                trash = trash,
                message = if (movedPaths.isEmpty()) {
                    "Couldn't move those files. They may already be gone."
                } else {
                    "Moved ${movedPaths.size} file(s) to trash. " +
                        "${formatBytes(held)} is still held there for 30 days — " +
                        "space is freed only when trash is emptied or expires."
                }
            )
        }
    }

    fun restore(item: TrashItem) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { TrashManager.restore(item) }
            val trash = withContext(Dispatchers.IO) { TrashManager.listTrash() }
            _state.value = _state.value.copy(
                trash = trash,
                message = if (ok) "Restored ${item.name}."
                else "Couldn't restore ${item.name}."
            )
            if (ok) scan()
        }
    }

    fun deleteForever(item: TrashItem) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { TrashManager.deleteForever(item) }
            val trash = withContext(Dispatchers.IO) { TrashManager.listTrash() }
            val (used, total) = withContext(Dispatchers.IO) { Scanner.deviceSpace() }
            _state.value = _state.value.copy(
                trash = trash,
                deviceUsedBytes = used,
                deviceTotalBytes = total,
                message = "Permanently deleted ${item.name} and reclaimed ${formatBytes(item.sizeBytes)}."
            )
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            val before = _state.value.trashBytes
            val freed = withContext(Dispatchers.IO) { TrashManager.emptyTrash() }
            val trash = withContext(Dispatchers.IO) { TrashManager.listTrash() }
            val (used, total) = withContext(Dispatchers.IO) { Scanner.deviceSpace() }
            _state.value = _state.value.copy(
                trash = trash,
                deviceUsedBytes = used,
                deviceTotalBytes = total,
                message = if (freed > 0 || before > 0) {
                    "Emptied trash and reclaimed ${formatBytes(freed)}."
                } else {
                    "Trash was already empty."
                }
            )
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        Prefs.setReminderEnabled(getApplication<Application>(), enabled)
        _state.value = _state.value.copy(reminderEnabled = enabled)
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }
}
