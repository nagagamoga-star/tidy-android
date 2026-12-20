package com.naga.tidy.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.naga.tidy.data.AppStats
import com.naga.tidy.data.AppStorage
import com.naga.tidy.data.Category
import com.naga.tidy.data.EmptyFolder
import com.naga.tidy.data.FileItem
import com.naga.tidy.data.FileOpener
import com.naga.tidy.data.FilePreview
import com.naga.tidy.data.FolderStat
import com.naga.tidy.data.FolderStats
import com.naga.tidy.data.OpenResult
import com.naga.tidy.data.ThumbnailLoader
import com.naga.tidy.data.TrashItem
import com.naga.tidy.data.categoryForExtension
import com.naga.tidy.data.formatBytes
import com.naga.tidy.work.ReminderWorker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class Dest(val label: String, val mark: String) {
    HOME("Home", "⌂"),
    FILES("Files", "☰"),
    APPS("Apps", "▦"),
    TRASH("Trash", "⌫"),
    SETTINGS("Settings", "⚙")
}

private enum class FilesPane(val label: String) {
    LARGEST("Largest"),
    OLD("Old"),
    DOWNLOADS("Downloads"),
    DUPLICATES("Duplicates"),
    FOLDERS("Folders"),
    CLUTTER("Clutter")
}

private enum class ClutterPane(val label: String) {
    EMPTY_FILES("Empty files"),
    EMPTY_FOLDERS("Empty folders"),
    JUNK("Junk"),
    APKS("APKs")
}

@Composable
fun TidyApp(viewModel: TidyViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var dest by remember { mutableStateOf(Dest.HOME) }
    var filesPane by remember { mutableStateOf(FilesPane.LARGEST) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showCleanConfirm by remember { mutableStateOf(false) }
    var permissionTick by remember { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permissionTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasAllFiles = remember(permissionTick, dest) {
        Environment.isExternalStorageManager()
    }
    val hasUsage = remember(permissionTick, dest) { AppStats.hasUsageAccess(context) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(hasAllFiles) {
        if (hasAllFiles) {
            viewModel.refreshTrash()
            viewModel.refreshDeviceSpace()
            if (!state.hasScanned && !state.scanning) viewModel.scan()
        }
    }
    LaunchedEffect(dest, filesPane) {
        selected = emptySet()
        if (dest == Dest.APPS && hasUsage) viewModel.loadApps()
        if (dest == Dest.TRASH || dest == Dest.HOME) viewModel.refreshTrash()
    }

    val selectedItems = remember(selected, state.files) {
        state.files.filter { it.path in selected }
    }

    fun openPath(path: String) {
        when (FileOpener.open(context, path)) {
            OpenResult.OPENED -> Unit
            OpenResult.MISSING -> viewModel.showMessage("That file is no longer there.")
            OpenResult.NO_APP -> viewModel.showMessage(
                "No app on this phone can open that file type."
            )
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                Dest.entries.forEach { item ->
                    NavigationBarItem(
                        selected = dest == item,
                        onClick = { dest = item },
                        icon = { Text(item.mark) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Text(
                "Tidy",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)
            )
            Text(
                "Find space. Move files to trash. Empty trash when you want the space back.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (!hasAllFiles && dest != Dest.APPS && dest != Dest.SETTINGS) {
                    PermissionCard(
                        title = "Tidy needs access to your files",
                        body = "To find big and old files, Tidy needs \"All files access\". " +
                            "Tap below, turn it on for Tidy, then come back. " +
                            "Tidy works fully offline and never deletes anything without you.",
                        buttonText = "Open settings",
                        onClick = { openAllFilesSettings(context) },
                        secondaryText = "I've turned it on",
                        onSecondary = { permissionTick++ }
                    )
                } else {
                    when (dest) {
                        Dest.HOME -> HomeScreen(
                            state = state,
                            onScan = { viewModel.scan() },
                            onCancelScan = { viewModel.cancelScan() },
                            onOpenFiles = { pane ->
                                filesPane = pane
                                dest = Dest.FILES
                            },
                            onOpenTrash = { dest = Dest.TRASH },
                            onOpenApps = { dest = Dest.APPS }
                        )
                        Dest.FILES -> FilesScreen(
                            state = state,
                            pane = filesPane,
                            onPane = { filesPane = it },
                            selected = selected,
                            onToggle = { path ->
                                selected = if (path in selected) selected - path else selected + path
                            },
                            onSelect = { selected = it },
                            onClear = { selected = emptySet() },
                            onFindDuplicates = { viewModel.findDuplicates() },
                            onCancelScan = { viewModel.cancelScan() },
                            onCancelDuplicates = { viewModel.cancelDuplicates() },
                            onOldDays = { viewModel.setOldDays(it) },
                            onOpenFile = { openPath(it) },
                            onRemoveEmptyFolders = { viewModel.removeEmptyFolders(it) }
                        )
                        Dest.APPS -> AppsScreen(
                            state = state,
                            hasUsage = hasUsage,
                            onGrant = { openUsageAccessSettings(context) },
                            onGrantedCheck = { permissionTick++ },
                            onOpenApp = { pkg -> openAppStorageSettings(context, pkg) }
                        )
                        Dest.TRASH -> TrashScreen(
                            trash = state.trash,
                            trashBytes = state.trashBytes,
                            onRestore = { viewModel.restore(it) },
                            onDeleteForever = { viewModel.deleteForever(it) },
                            onEmptyTrash = { viewModel.emptyTrash() },
                            onOpenFile = { openPath(it) }
                        )
                        Dest.SETTINGS -> SettingsScreen(
                            state = state,
                            hasAllFiles = hasAllFiles,
                            hasUsage = hasUsage,
                            onReminderChange = { enabled ->
                                viewModel.setReminderEnabled(enabled)
                                if (enabled) ReminderWorker.schedule(context)
                                else ReminderWorker.cancel(context)
                            },
                            onOldDays = { viewModel.setOldDays(it) },
                            onAllFiles = { openAllFilesSettings(context) },
                            onUsage = { openUsageAccessSettings(context) },
                            onRecheck = { permissionTick++ }
                        )
                    }
                }
            }

            if (selectedItems.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "${selectedItems.size} selected • " +
                                formatBytes(selectedItems.sumOf { it.sizeBytes }),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Moving to trash holds these files for 30 days. " +
                                "Space is not freed until trash is emptied.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { selected = emptySet() }) { Text("Clear") }
                            Button(onClick = { showCleanConfirm = true }) {
                                Text("Move to trash")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCleanConfirm) {
        AlertDialog(
            onDismissRequest = { showCleanConfirm = false },
            title = { Text("Move to trash?") },
            text = {
                Text(
                    "${selectedItems.size} file(s), " +
                        "${formatBytes(selectedItems.sumOf { it.sizeBytes })} total, " +
                        "will move to Tidy's trash and be kept for 30 days. " +
                        "You can restore them from the Trash tab. " +
                        "This does not free space yet — empty trash when you want the space back."
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.moveToTrash(selectedItems)
                    selected = emptySet()
                    showCleanConfirm = false
                }) { Text("Move to trash") }
            },
            dismissButton = {
                TextButton(onClick = { showCleanConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

// ---------------------------------------------------------------- Home

@Composable
private fun HomeScreen(
    state: TidyUiState,
    onScan: () -> Unit,
    onCancelScan: () -> Unit,
    onOpenFiles: (FilesPane) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenApps: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Device storage", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    if (state.deviceTotalBytes > 0) {
                        val fraction =
                            state.deviceUsedBytes.toFloat() / state.deviceTotalBytes.toFloat()
                        LinearProgressIndicator(
                            progress = { fraction.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${formatBytes(state.deviceUsedBytes)} used of " +
                                "${formatBytes(state.deviceTotalBytes)} • " +
                                "${formatBytes(state.deviceTotalBytes - state.deviceUsedBytes)} free"
                        )
                    } else {
                        Text("Scan to see your storage breakdown.")
                    }
                    Spacer(Modifier.height(12.dp))
                    if (state.scanning) {
                        ScanProgressRow(
                            label = "Scanning… ${state.scannedCount} files so far",
                            onCancel = onCancelScan
                        )
                    } else {
                        Button(onClick = onScan) {
                            Text(if (state.hasScanned) "Scan again" else "Scan now")
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenTrash() }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Trash", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    if (state.trash.isEmpty()) {
                        Text(
                            "Trash is empty. Cleaning moves files here for 30 days " +
                                "instead of deleting them.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text(
                            "${formatBytes(state.trashBytes)} reclaimable • " +
                                "${state.trash.size} file(s) held for 30 days"
                        )
                        Text(
                            "This space is not free yet. Open Trash to restore files " +
                                "or empty trash now.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item {
            Text("Tidy up", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onOpenFiles(FilesPane.LARGEST) }) { Text("Largest") }
                OutlinedButton(onClick = { onOpenFiles(FilesPane.OLD) }) { Text("Old files") }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onOpenFiles(FilesPane.DUPLICATES) }) { Text("Duplicates") }
                OutlinedButton(onClick = { onOpenFiles(FilesPane.FOLDERS) }) { Text("Folders") }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onOpenFiles(FilesPane.CLUTTER) }) { Text("Clutter") }
                OutlinedButton(onClick = onOpenApps) { Text("Apps") }
            }
        }

        if (state.hasScanned) {
            item {
                Text(
                    "Found ${state.files.size} files • ${formatBytes(state.scannedBytes)} " +
                        "in Downloads, DCIM, Pictures, Movies, Music, Documents and Android/media",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            items(state.categoryTotals) { total ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(total.category.label, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${total.count} files",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(formatBytes(total.bytes), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Files

@Composable
private fun FilesScreen(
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

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilesPane.entries.forEach { item ->
                if (item == pane) {
                    Button(onClick = { onPane(item) }) { Text(item.label) }
                } else {
                    OutlinedButton(onClick = { onPane(item) }) { Text(item.label) }
                }
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (pane) {
                FilesPane.LARGEST -> FileListScreen(
                    title = "Largest files",
                    subtitle = "Top ${state.largest.size} by size",
                    items = state.largest,
                    selected = selected,
                    onToggle = onToggle,
                    onSelectAll = { onSelect(state.largest.map { it.path }.toSet()) },
                    onClear = onClear,
                    scanning = state.scanning,
                    onCancelScan = onCancelScan,
                    onOpenFile = onOpenFile
                )
                FilesPane.OLD -> Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(30, 90, 180).forEach { days ->
                            if (state.oldDays == days) {
                                Button(onClick = { onOldDays(days) }) {
                                    Text("$days+ days")
                                }
                            } else {
                                OutlinedButton(onClick = { onOldDays(days) }) {
                                    Text("$days+ days")
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        FileListScreen(
                            title = "Not touched in ${state.oldDays}+ days",
                            subtitle = "${state.oldFiles.size} files, " +
                                formatBytes(state.oldFiles.sumOf { it.sizeBytes }),
                            items = state.oldFiles,
                            selected = selected,
                            onToggle = onToggle,
                            onSelectAll = { onSelect(state.oldFiles.map { it.path }.toSet()) },
                            onClear = onClear,
                            scanning = state.scanning,
                            onCancelScan = onCancelScan,
                            onOpenFile = onOpenFile
                        )
                    }
                }
                FilesPane.DOWNLOADS -> DownloadsScreen(
                    items = state.downloads,
                    selected = selected,
                    onToggle = onToggle,
                    onSelectAll = { onSelect(state.downloads.map { it.path }.toSet()) },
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
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onSelectAll) { Text("Select all") }
            TextButton(onClick = onClear) { Text("Clear") }
        }
        if (scanning) {
            ScanProgressRow(
                label = "Scanning…",
                onCancel = onCancelScan,
                modifier = Modifier.padding(16.dp)
            )
        } else if (items.isEmpty()) {
            Text(
                "Nothing here. Run a scan from Home, or enjoy the space.",
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(items, key = { it.path }) { item ->
                    FileRow(
                        item = item,
                        checked = item.path in selected,
                        onToggle = { onToggle(item.path) },
                        onOpen = { onOpenFile(item.path) }
                    )
                    HorizontalDivider()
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
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Downloads by type", fontWeight = FontWeight.SemiBold)
                Text(
                    "${items.size} files • ${formatBytes(items.sumOf { it.sizeBytes })}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = onSelectAll) { Text("Select all") }
            TextButton(onClick = onClear) { Text("Clear") }
        }
        if (scanning) {
            ScanProgressRow(
                label = "Scanning…",
                onCancel = onCancelScan,
                modifier = Modifier.padding(16.dp)
            )
        } else if (items.isEmpty()) {
            Text("Downloads is empty (or not scanned yet).", modifier = Modifier.padding(16.dp))
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                grouped.forEach { (category, files) ->
                    item(key = "header-${category.name}") {
                        Text(
                            "${category.label} • ${files.size} files • " +
                                formatBytes(files.sumOf { it.sizeBytes }),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
                        )
                    }
                    items(files, key = { it.path }) { item ->
                        FileRow(
                            item = item,
                            checked = item.path in selected,
                            onToggle = { onToggle(item.path) },
                            onOpen = { onOpenFile(item.path) }
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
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
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Duplicates", fontWeight = FontWeight.SemiBold)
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
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (state.duplicates.isNotEmpty()) {
                TextButton(onClick = onSelectExtras) { Text("Select extras") }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (state.findingDuplicates) {
            ScanProgressRow(
                label = "Hashing same-size files…",
                onCancel = onCancel,
                modifier = Modifier.padding(16.dp)
            )
        } else if (!state.duplicatesChecked) {
            Button(onClick = onFind, modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Find duplicates")
            }
        } else if (state.duplicates.isEmpty()) {
            Text("No duplicates found.", modifier = Modifier.padding(16.dp))
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                state.duplicates.forEach { group ->
                    item(key = "dup-${group.hash}") {
                        Text(
                            "${group.files.size} copies • ${formatBytes(group.sizeBytes)} each • " +
                                "${formatBytes(group.wastedBytes)} recoverable",
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
                        )
                    }
                    items(group.files, key = { it.path }) { item ->
                        FileRow(
                            item = item,
                            checked = item.path in selected,
                            onToggle = { onToggle(item.path) },
                            onOpen = { onOpenFile(item.path) }
                        )
                        HorizontalDivider()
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
        ScanProgressRow(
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
                TextButton(onClick = onBack) { Text("Back") }
                Column(modifier = Modifier.weight(1f)) {
                    Text(openFolder.name, fontWeight = FontWeight.SemiBold, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                    Text(
                        "${files.size} files • ${formatBytes(files.sumOf { it.sizeBytes })}",
                        style = MaterialTheme.typography.bodySmall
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
        Text(
            "Largest folders",
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Text(
            "Sizes include every scanned file inside the folder. Tap a folder to review its files.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        if (!state.hasScanned) {
            Text("Run a scan from Home to rank folders.", modifier = Modifier.padding(16.dp))
        } else if (state.largestFolders.isEmpty()) {
            Text("No folders to show.", modifier = Modifier.padding(16.dp))
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(state.largestFolders, key = { it.path }) { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenFolder(folder) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                folder.name,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${folder.rootGroup} • ${folder.fileCount} files",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                folder.path,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(formatBytes(folder.totalBytes), fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider()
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ClutterPane.entries.forEach { item ->
                if (item == pane) {
                    Button(onClick = { pane = item }) { Text(item.label) }
                } else {
                    OutlinedButton(onClick = { pane = item }) { Text(item.label) }
                }
            }
        }

        if (state.scanning) {
            ScanProgressRow(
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
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Empty folders", fontWeight = FontWeight.SemiBold)
                            Text(
                                "${folders.size} truly empty folder(s). Scan roots, hidden " +
                                    "folders, .TidyTrash, Android/data and Android/obb are never listed.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    if (chosen.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { selectedFolders = emptySet() }) { Text("Clear") }
                            Button(onClick = { confirmFolders = true }) {
                                Text("Remove ${chosen.size}")
                            }
                        }
                    }
                    if (!state.hasScanned) {
                        Text("Run a scan from Home first.", modifier = Modifier.padding(16.dp))
                    } else if (folders.isEmpty()) {
                        Text(
                            "No empty folders found. Scan again after moving files if a folder is now empty.",
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(folders, key = { it.path }) { folder ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedFolders = if (folder.path in selectedFolders) {
                                                selectedFolders - folder.path
                                            } else {
                                                selectedFolders + folder.path
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = folder.path in selectedFolders,
                                        onCheckedChange = {
                                            selectedFolders = if (folder.path in selectedFolders) {
                                                selectedFolders - folder.path
                                            } else {
                                                selectedFolders + folder.path
                                            }
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(folder.name, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${folder.rootGroup} • ${folder.path}",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }

                if (confirmFolders) {
                    AlertDialog(
                        onDismissRequest = { confirmFolders = false },
                        title = { Text("Remove empty folders?") },
                        text = {
                            Text(
                                "${chosen.size} folder(s) will be removed only if they are still " +
                                    "empty when Tidy checks them again. Folders that gained a file " +
                                    "are left alone. This cannot be undone from Trash."
                            )
                        },
                        confirmButton = {
                            Button(onClick = {
                                onRemoveEmptyFolders(chosen)
                                selectedFolders = emptySet()
                                confirmFolders = false
                            }) { Text("Remove empty folders") }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmFolders = false }) { Text("Cancel") }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FileRow(
    item: FileItem,
    checked: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        FileThumbnail(path = item.path, name = item.name, category = item.category)
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                item.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium
            )
            Text(
                "${item.rootGroup} • ${formatDate(item.lastModifiedMs)}",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                item.path,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(formatBytes(item.sizeBytes), fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onOpen) { Text("Open") }
        }
    }
}

@Composable
private fun FileThumbnail(path: String, name: String, category: Category) {
    val edgePx = with(LocalDensity.current) { 48.dp.roundToPx() }
    var bitmap by remember(path) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(path, edgePx) {
        bitmap = if (category == Category.PHOTOS || category == Category.VIDEOS) {
            ThumbnailLoader.load(path, edgePx.coerceAtLeast(48))
        } else {
            null
        }
    }
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                thumbnailFallback(category),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun thumbnailFallback(category: Category): String = when (category) {
    Category.PHOTOS -> "IMG"
    Category.VIDEOS -> "VID"
    Category.APKS -> "APK"
    Category.DOCUMENTS -> "DOC"
    Category.AUDIO -> "AUD"
    Category.ARCHIVES -> "ZIP"
    Category.OTHER -> "FILE"
}

@Composable
private fun ScanProgressRow(
    label: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.width(12.dp))
        Text(label, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onCancel) { Text("Cancel") }
    }
}

// ---------------------------------------------------------------- Apps

@Composable
private fun AppsScreen(
    state: TidyUiState,
    hasUsage: Boolean,
    onGrant: () -> Unit,
    onGrantedCheck: () -> Unit,
    onOpenApp: (String) -> Unit
) {
    if (!hasUsage) {
        PermissionCard(
            title = "See which apps use the most space",
            body = "Tidy needs \"Usage access\" to read each app's storage and cache size. " +
                "Tap below, find Tidy in the list, and turn it on. " +
                "Tidy can only report sizes — clearing an app's cache happens on its " +
                "system storage page, which Tidy links you to.",
            buttonText = "Open usage access settings",
            onClick = onGrant,
            secondaryText = "I've turned it on",
            onSecondary = onGrantedCheck
        )
        return
    }

    val codm = state.apps.firstOrNull { it.packageName == AppStats.CODM_PACKAGE }
    val others = state.apps.filter { it.packageName != AppStats.CODM_PACKAGE }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("Apps by cache size", fontWeight = FontWeight.SemiBold)
            Text(
                "Tap an app to open its system storage page, where you can clear its cache. " +
                    "Android doesn't let Tidy clear another app's cache or delete its files.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
        }
        if (state.appsLoading) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Spacer(Modifier.width(12.dp))
                    Text("Reading app sizes…")
                }
            }
        }
        if (codm != null) {
            item { CodmCard(codm, onOpen = { onOpenApp(codm.packageName) }) }
        } else if (!state.appsLoading && state.apps.isNotEmpty()) {
            item {
                Text(
                    "Call of Duty: Mobile is not installed, or Android has not made it visible yet.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        items(others, key = { it.packageName }) { app ->
            AppRow(app, onClick = { onOpenApp(app.packageName) })
        }
        if (!state.appsLoading && state.apps.isEmpty()) {
            item {
                Text(
                    "No apps to show yet. If usage access is on, try leaving and returning to this screen.",
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun CodmCard(app: AppStorage, onOpen: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Call of Duty: Mobile", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Total ${formatBytes(app.totalBytes)} • App ${formatBytes(app.appBytes)} • " +
                    "Data ${formatBytes(app.dataBytes)} • Cache ${formatBytes(app.cacheBytes)}"
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "CODM's maps and resources live in Android/data, which Android blocks " +
                    "every app from reading — so Tidy can't list or delete individual " +
                    "game files. Use CODM's in-game resource manager to remove maps you " +
                    "don't play, or clear cache from its storage page.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = onOpen) { Text("Open CODM storage page") }
        }
    }
}

@Composable
private fun AppRow(app: AppStorage, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(app.label, fontWeight = FontWeight.Medium, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                Text(
                    "Total ${formatBytes(app.totalBytes)} • Data ${formatBytes(app.dataBytes)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(formatBytes(app.cacheBytes), fontWeight = FontWeight.SemiBold)
                Text("cache", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

// ---------------------------------------------------------------- Trash

@Composable
private fun TrashScreen(
    trash: List<TrashItem>,
    trashBytes: Long,
    onRestore: (TrashItem) -> Unit,
    onDeleteForever: (TrashItem) -> Unit,
    onEmptyTrash: () -> Unit,
    onOpenFile: (String) -> Unit
) {
    var confirmDelete by remember { mutableStateOf<TrashItem?>(null) }
    var confirmEmpty by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "Trash",
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Text(
            "${trash.size} file(s) • ${formatBytes(trashBytes)} reclaimable. " +
                "Files stay here for 30 days so you can restore them. " +
                "Space is freed only when trash is emptied or a file expires.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(8.dp))
        if (trash.isNotEmpty()) {
            Button(
                onClick = { confirmEmpty = true },
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Text("Empty trash now")
            }
            Spacer(Modifier.height(8.dp))
        }
        if (trash.isEmpty()) {
            Text("Trash is empty.", modifier = Modifier.padding(16.dp))
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(trash, key = { it.trashPath }) { item ->
                    val category = categoryForExtension(FilePreview.extensionOf(item.name))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FileThumbnail(
                            path = item.trashPath,
                            name = item.name,
                            category = category
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "${formatBytes(item.sizeBytes)} • ${item.daysLeft} day(s) left",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (item.originalPath.isNotEmpty()) {
                                Text(
                                    item.originalPath,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            TextButton(onClick = { onOpenFile(item.trashPath) }) { Text("Open") }
                            TextButton(onClick = { onRestore(item) }) { Text("Restore") }
                            TextButton(onClick = { confirmDelete = item }) { Text("Delete") }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    confirmDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete forever?") },
            text = {
                Text(
                    "\"${item.name}\" (${formatBytes(item.sizeBytes)}) will be permanently " +
                        "deleted and that space will be reclaimed. This can't be undone."
                )
            },
            confirmButton = {
                Button(onClick = {
                    onDeleteForever(item)
                    confirmDelete = null
                }) { Text("Delete forever") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            title = { Text("Empty trash now?") },
            text = {
                Text(
                    "${trash.size} file(s), ${formatBytes(trashBytes)}, will be permanently " +
                        "deleted and that space will be reclaimed. This can't be undone."
                )
            },
            confirmButton = {
                Button(onClick = {
                    onEmptyTrash()
                    confirmEmpty = false
                }) { Text("Empty trash now") }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmpty = false }) { Text("Cancel") }
            }
        )
    }
}

// ---------------------------------------------------------------- Settings

@Composable
private fun SettingsScreen(
    state: TidyUiState,
    hasAllFiles: Boolean,
    hasUsage: Boolean,
    onReminderChange: (Boolean) -> Unit,
    onOldDays: (Int) -> Unit,
    onAllFiles: () -> Unit,
    onUsage: () -> Unit,
    onRecheck: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Weekly reminder", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Once a week, Tidy checks Downloads for old files and " +
                                "notifies you only if there's over 500 MB worth tidying. " +
                                "It never deletes anything by itself.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = state.reminderEnabled,
                        onCheckedChange = onReminderChange
                    )
                }
            }
        }
        item {
            Text("\"Old file\" means not touched in", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 90, 180).forEach { days ->
                    if (state.oldDays == days) {
                        Button(onClick = { onOldDays(days) }) { Text("$days days") }
                    } else {
                        OutlinedButton(onClick = { onOldDays(days) }) { Text("$days days") }
                    }
                }
            }
        }
        item {
            Text("Permissions", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(
                "All files access: ${if (hasAllFiles) "granted" else "not granted"} — " +
                    "needed to scan Downloads, photos, documents and WhatsApp media."
            )
            Spacer(Modifier.height(4.dp))
            OutlinedButton(onClick = onAllFiles) { Text("All files access settings") }
            Spacer(Modifier.height(12.dp))
            Text(
                "Usage access: ${if (hasUsage) "granted" else "not granted"} — " +
                    "needed to show app storage and cache sizes."
            )
            Spacer(Modifier.height(4.dp))
            OutlinedButton(onClick = onUsage) { Text("Usage access settings") }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onRecheck) { Text("Recheck permissions") }
        }
        item {
            Text("About", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Tidy is fully offline — it has no internet permission and sends " +
                    "nothing anywhere. Cleaned files go to trash for 30 days first, " +
                    "and space is reclaimed only when trash is emptied or expires. " +
                    "Android blocks all apps from reading Android/data and Android/obb, " +
                    "so game files (like CODM maps) can only be managed inside the " +
                    "game or from its system storage page.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

// ---------------------------------------------------------------- Shared

@Composable
private fun PermissionCard(
    title: String,
    body: String,
    buttonText: String,
    onClick: () -> Unit,
    secondaryText: String,
    onSecondary: () -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(title, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(body)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onClick) { Text(buttonText) }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onSecondary) { Text(secondaryText) }
            }
        }
    }
}

private fun formatDate(ms: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(ms))

private fun openAllFilesSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
        Uri.parse("package:${context.packageName}")
    )
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
    }
}

private fun openUsageAccessSettings(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    } catch (e: Exception) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}

private fun openAppStorageSettings(context: Context, packageName: String) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:$packageName")
    )
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        // App was uninstalled between listing and tap; nothing to open.
    }
}
