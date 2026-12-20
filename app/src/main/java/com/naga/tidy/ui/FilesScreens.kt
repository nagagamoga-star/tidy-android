package com.naga.tidy.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naga.tidy.data.EmptyFolder
import com.naga.tidy.data.FileItem
import com.naga.tidy.data.FolderStat
import com.naga.tidy.data.FolderStats
import com.naga.tidy.data.formatBytes
import com.naga.tidy.ui.components.IconBadge
import com.naga.tidy.ui.components.TidyCard
import com.naga.tidy.ui.components.TidyChip
import com.naga.tidy.ui.components.TidyConfirmDialog
import com.naga.tidy.ui.components.TidyIcons
import com.naga.tidy.ui.components.TidyLoadingCard
import com.naga.tidy.ui.components.TidyPrimaryButton
import com.naga.tidy.ui.components.rememberTidyHaptics
import com.naga.tidy.ui.theme.Tidy

private enum class ClutterPane(val label: String) {
    EMPTY_FILES("Empty files"),
    EMPTY_FOLDERS("Empty folders"),
    JUNK("Junk"),
    APKS("APKs")
}

private val ListPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)

@Composable
private fun <T> ChipRow(
    entries: List<T>,
    isSelected: (T) -> Boolean,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        entries.forEach { item ->
            TidyChip(label = label(item), selected = isSelected(item), onClick = { onSelect(item) })
        }
    }
}

@Composable
internal fun FilesScreen(
    state: TidyUiState,
    pane: FilesPane,
    onPane: (FilesPane) -> Unit,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onSelect: (Set<String>) -> Unit,
    onClear: () -> Unit,
    onFindDuplicates: () -> Unit,
    onCancelScan: () -> Unit,
    onCancelDuplicates: () -> Unit,
    onOldDays: (Int) -> Unit,
    onOpenFile: (String) -> Unit,
    onRemoveEmptyFolders: (List<EmptyFolder>) -> Unit
) {
    var openFolder by remember { mutableStateOf<FolderStat?>(null) }
    LaunchedEffect(pane) { openFolder = null }

    // The ranked lists sort every scanned file; compute once per scan.
    val largest = remember(state.files) { state.largest }
    val oldFiles = remember(state.files, state.oldDays) { state.oldFiles }
    val downloads = remember(state.files) { state.downloads }

    Column(modifier = Modifier.fillMaxSize()) {
        ChipRow(
            entries = FilesPane.entries,
            isSelected = { it == pane },
            label = { it.label },
            onSelect = onPane
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (pane) {
                FilesPane.LARGEST -> FileListScreen(
                    title = "Largest files",
                    subtitle = "Top ${largest.size} by size",
                    items = largest,
                    selected = selected,
                    onToggle = onToggle,
                    onSelectAll = { onSelect(largest.map { it.path }.toSet()) },
                    onClear = onClear,
                    scanning = state.scanning,
                    onCancelScan = onCancelScan,
                    onOpenFile = onOpenFile
                )
                FilesPane.OLD -> Column(modifier = Modifier.fillMaxSize()) {
                    ChipRow(
                        entries = listOf(30, 90, 180),
                        isSelected = { it == state.oldDays },
                        label = { "$it+ days" },
                        onSelect = onOldDays
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        FileListScreen(
                            title = "Not touched in ${state.oldDays}+ days",
                            subtitle = "${oldFiles.size} files, " +
                                formatBytes(oldFiles.sumOf { it.sizeBytes }),
                            items = oldFiles,
                            selected = selected,
                            onToggle = onToggle,
                            onSelectAll = { onSelect(oldFiles.map { it.path }.toSet()) },
                            onClear = onClear,
                            scanning = state.scanning,
                            onCancelScan = onCancelScan,
                            onOpenFile = onOpenFile
                        )
                    }
                }
                FilesPane.DOWNLOADS -> DownloadsScreen(
                    items = downloads,
                    selected = selected,
                    onToggle = onToggle,
                    onSelectAll = { onSelect(downloads.map { it.path }.toSet()) },
                    onClear = onClear,
                    scanning = state.scanning,
                    onCancelScan = onCancelScan,
                    onOpenFile = onOpenFile
                )
                FilesPane.DUPLICATES -> DuplicatesScreen(
                    state = state,
                    selected = selected,
                    onToggle = onToggle,
                    onSelectExtras = {
                        onSelect(
                            state.duplicates
                                .flatMap { it.files.drop(1) }
                                .map { it.path }
                                .toSet()
                        )
                    },
                    onFind = onFindDuplicates,
                    onCancel = onCancelDuplicates,
                    onOpenFile = onOpenFile
                )
                FilesPane.FOLDERS -> FoldersScreen(
                    state = state,
                    openFolder = openFolder,
                    onOpenFolder = { openFolder = it },
                    onBack = { openFolder = null },
                    selected = selected,
                    onToggle = onToggle,
                    onSelect = onSelect,
                    onClear = onClear,
                    onCancelScan = onCancelScan,
                    onOpenFile = onOpenFile
                )
                FilesPane.CLUTTER -> ClutterScreen(
                    state = state,
                    selected = selected,
                    onToggle = onToggle,
                    onSelect = onSelect,
                    onClear = onClear,
                    onCancelScan = onCancelScan,
                    onOpenFile = onOpenFile,
                    onRemoveEmptyFolders = onRemoveEmptyFolders
                )
            }
        }
    }
}

@Composable
private fun FileListScreen(
    title: String,
    subtitle: String,
    items: List<FileItem>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClear: () -> Unit,
    scanning: Boolean,
    onCancelScan: () -> Unit,
    onOpenFile: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ListHeader(title = title, subtitle = subtitle, onSelectAll = onSelectAll, onClear = onClear)
        if (scanning) {
            TidyLoadingCard(
                label = "Scanning…",
                onCancel = onCancelScan,
                modifier = Modifier.padding(16.dp)
            )
        } else if (items.isEmpty()) {
            EmptyNote("Nothing here. Run a scan from Home, or enjoy the space.")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = ListPadding,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.path }) { item ->
                    FileRow(
                        item = item,
                        checked = item.path in selected,
                        onToggle = { onToggle(item.path) },
                        onOpen = { onOpenFile(item.path) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadsScreen(
    items: List<FileItem>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClear: () -> Unit,
    scanning: Boolean,
    onCancelScan: () -> Unit,
    onOpenFile: (String) -> Unit
) {
    val grouped = remember(items) {
        items.groupBy { it.category }
            .entries
            .sortedByDescending { entry -> entry.value.sumOf { it.sizeBytes } }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        ListHeader(
            title = "Downloads by type",
            subtitle = "${items.size} files • ${formatBytes(items.sumOf { it.sizeBytes })}",
            onSelectAll = onSelectAll,
            onClear = onClear
        )
        if (scanning) {
            TidyLoadingCard(
                label = "Scanning…",
                onCancel = onCancelScan,
                modifier = Modifier.padding(16.dp)
            )
        } else if (items.isEmpty()) {
            EmptyNote("Downloads is empty (or not scanned yet).")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = ListPadding,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                grouped.forEach { (category, files) ->
                    item(key = "header-${category.name}") {
                        GroupLabel(
                            "${category.label} • ${files.size} files • " +
                                formatBytes(files.sumOf { it.sizeBytes })
                        )
                    }
                    items(files, key = { it.path }) { item ->
                        FileRow(
                            item = item,
                            checked = item.path in selected,
                            onToggle = { onToggle(item.path) },
                            onOpen = { onOpenFile(item.path) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = Tidy.extras.accent,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 0.dp)
    )
}

@Composable
private fun DuplicatesScreen(
    state: TidyUiState,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onSelectExtras: () -> Unit,
    onFind: () -> Unit,
    onCancel: () -> Unit,
    onOpenFile: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Duplicates",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    when {
                        state.findingDuplicates -> "Checking file contents…"
                        state.duplicatesChecked ->
                            "${state.duplicates.size} groups • " +
                                formatBytes(state.duplicates.sumOf { it.wastedBytes }) +
                                " recoverable"
                        else -> "Same size and same content. Files over 50 MB are fully verified " +
                            "before they are listed. The first copy in each group is kept."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.duplicates.isNotEmpty()) {
                TextButton(onClick = onSelectExtras) { Text("Select extras") }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (state.findingDuplicates) {
            TidyLoadingCard(
                label = "Hashing same-size files…",
                onCancel = onCancel,
                modifier = Modifier.padding(16.dp)
            )
        } else if (!state.duplicatesChecked) {
            TidyPrimaryButton(
                text = "Find duplicates",
                icon = TidyIcons.Copy,
                onClick = onFind,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        } else if (state.duplicates.isEmpty()) {
            EmptyNote("No duplicates found.")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = ListPadding,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.duplicates.forEach { group ->
                    item(key = "dup-${group.hash}") {
                        GroupLabel(
                            "${group.files.size} copies • ${formatBytes(group.sizeBytes)} each • " +
                                "${formatBytes(group.wastedBytes)} recoverable"
                        )
                    }
                    items(group.files, key = { it.path }) { item ->
                        FileRow(
                            item = item,
                            checked = item.path in selected,
                            onToggle = { onToggle(item.path) },
                            onOpen = { onOpenFile(item.path) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FoldersScreen(
    state: TidyUiState,
    openFolder: FolderStat?,
    onOpenFolder: (FolderStat) -> Unit,
    onBack: () -> Unit,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onSelect: (Set<String>) -> Unit,
    onClear: () -> Unit,
    onCancelScan: () -> Unit,
    onOpenFile: (String) -> Unit
) {
    if (state.scanning) {
        TidyLoadingCard(
            label = "Scanning…",
            onCancel = onCancelScan,
            modifier = Modifier.padding(16.dp)
        )
        return
    }

    if (openFolder != null) {
        val files = remember(state.files, openFolder.path) {
            FolderStats.filesInFolder(state.files, openFolder.path)
        }
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text("Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        openFolder.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${files.size} files • ${formatBytes(files.sumOf { it.sizeBytes })}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            FileListScreen(
                title = openFolder.rootGroup,
                subtitle = openFolder.path,
                items = files,
                selected = selected,
                onToggle = onToggle,
                onSelectAll = { onSelect(files.map { it.path }.toSet()) },
                onClear = onClear,
                scanning = false,
                onCancelScan = onCancelScan,
                onOpenFile = onOpenFile
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ListHeader(
            title = "Largest folders",
            subtitle = "Sizes include every scanned file inside the folder. " +
                "Tap a folder to review its files."
        )
        if (!state.hasScanned) {
            EmptyNote("Run a scan from Home to rank folders.")
        } else if (state.largestFolders.isEmpty()) {
            EmptyNote("No folders to show.")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = ListPadding,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.largestFolders, key = { it.path }) { folder ->
                    TidyCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenFolder(folder) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(icon = TidyIcons.Folder, size = 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    folder.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${folder.rootGroup} • ${folder.fileCount} files",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    folder.path,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                formatBytes(folder.totalBytes),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClutterScreen(
    state: TidyUiState,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onSelect: (Set<String>) -> Unit,
    onClear: () -> Unit,
    onCancelScan: () -> Unit,
    onOpenFile: (String) -> Unit,
    onRemoveEmptyFolders: (List<EmptyFolder>) -> Unit
) {
    var pane by remember { mutableStateOf(ClutterPane.EMPTY_FILES) }
    var selectedFolders by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmFolders by remember { mutableStateOf(false) }
    LaunchedEffect(pane) {
        selectedFolders = emptySet()
        onClear()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ChipRow(
            entries = ClutterPane.entries,
            isSelected = { it == pane },
            label = { it.label },
            onSelect = { pane = it }
        )

        if (state.scanning) {
            TidyLoadingCard(
                label = "Scanning…",
                onCancel = onCancelScan,
                modifier = Modifier.padding(16.dp)
            )
            return
        }

        when (pane) {
            ClutterPane.EMPTY_FILES -> FileListScreen(
                title = "Empty files",
                subtitle = "${state.emptyFiles.size} zero-byte file(s). Safe to review; they go to Trash.",
                items = state.emptyFiles,
                selected = selected,
                onToggle = onToggle,
                onSelectAll = { onSelect(state.emptyFiles.map { it.path }.toSet()) },
                onClear = onClear,
                scanning = false,
                onCancelScan = onCancelScan,
                onOpenFile = onOpenFile
            )
            ClutterPane.JUNK -> FileListScreen(
                title = "Junk files",
                subtitle = "${state.junkFiles.size} .tmp, .temp, .log or .bak file(s)",
                items = state.junkFiles,
                selected = selected,
                onToggle = onToggle,
                onSelectAll = { onSelect(state.junkFiles.map { it.path }.toSet()) },
                onClear = onClear,
                scanning = false,
                onCancelScan = onCancelScan,
                onOpenFile = onOpenFile
            )
            ClutterPane.APKS -> FileListScreen(
                title = "APK installers",
                subtitle = "${state.apkFiles.size} leftover .apk file(s) • " +
                    formatBytes(state.apkFiles.sumOf { it.sizeBytes }),
                items = state.apkFiles,
                selected = selected,
                onToggle = onToggle,
                onSelectAll = { onSelect(state.apkFiles.map { it.path }.toSet()) },
                onClear = onClear,
                scanning = false,
                onCancelScan = onCancelScan,
                onOpenFile = onOpenFile
            )
            ClutterPane.EMPTY_FOLDERS -> {
                val folders = state.emptyFolders
                val chosen = folders.filter { it.path in selectedFolders }
                Column(modifier = Modifier.fillMaxSize()) {
                    ListHeader(
                        title = "Empty folders",
                        subtitle = "${folders.size} truly empty folder(s). Scan roots, hidden " +
                            "folders, .TidyTrash, Android/data and Android/obb are never listed."
                    )
                    if (chosen.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { selectedFolders = emptySet() }) { Text("Clear") }
                            Spacer(Modifier.width(8.dp))
                            TidyPrimaryButton(
                                text = "Remove ${chosen.size}",
                                onClick = { confirmFolders = true }
                            )
                        }
                    }
                    if (!state.hasScanned) {
                        EmptyNote("Run a scan from Home first.")
                    } else if (folders.isEmpty()) {
                        EmptyNote(
                            "No empty folders found. Scan again after moving files if a folder is now empty."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = ListPadding,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(folders, key = { it.path }) { folder ->
                                EmptyFolderRow(
                                    folder = folder,
                                    checked = folder.path in selectedFolders,
                                    onToggle = {
                                        selectedFolders = if (folder.path in selectedFolders) {
                                            selectedFolders - folder.path
                                        } else {
                                            selectedFolders + folder.path
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                if (confirmFolders) {
                    TidyConfirmDialog(
                        title = "Remove empty folders?",
                        message = "${chosen.size} folder(s) will be removed only if they are still " +
                            "empty when Tidy checks them again. Folders that gained a file " +
                            "are left alone. This cannot be undone from Trash.",
                        confirmLabel = "Remove empty folders",
                        destructive = true,
                        icon = TidyIcons.Folder,
                        onConfirm = {
                            onRemoveEmptyFolders(chosen)
                            selectedFolders = emptySet()
                            confirmFolders = false
                        },
                        onDismiss = { confirmFolders = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyFolderRow(folder: EmptyFolder, checked: Boolean, onToggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val extras = Tidy.extras
    val haptics = rememberTidyHaptics()
    val shape = MaterialTheme.shapes.medium
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (checked) extras.accent.copy(alpha = 0.10f) else scheme.surfaceContainerLow)
            .border(
                1.dp,
                if (checked) extras.accent.copy(alpha = 0.6f) else scheme.outlineVariant.copy(alpha = 0.6f),
                shape
            )
            .toggleable(value = checked, role = Role.Checkbox) {
                haptics.tick()
                onToggle()
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(end = 12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                folder.name,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurface
            )
            Text(
                "${folder.rootGroup} • ${folder.path}",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
