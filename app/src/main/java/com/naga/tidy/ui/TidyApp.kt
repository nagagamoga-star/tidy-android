package com.naga.tidy.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.naga.tidy.data.AppStats
import com.naga.tidy.data.FileOpener
import com.naga.tidy.data.OpenResult
import com.naga.tidy.data.formatBytes
import com.naga.tidy.ui.components.TidyBottomBar
import com.naga.tidy.ui.components.TidyCard
import com.naga.tidy.ui.components.TidyConfirmDialog
import com.naga.tidy.ui.components.TidyIcons
import com.naga.tidy.ui.components.TidyNavItem
import com.naga.tidy.ui.components.TidyPrimaryButton
import com.naga.tidy.ui.components.tidyBackground
import com.naga.tidy.ui.theme.Tidy
import com.naga.tidy.work.ReminderWorker
import java.util.Calendar

internal enum class Dest(val label: String) {
    HOME("Home"),
    STORAGE("Storage"),
    FILES("Files"),
    APPS("Apps"),
    TRASH("Trash"),
    SETTINGS("Settings")
}

internal enum class FilesPane(val label: String) {
    LARGEST("Largest"),
    OLD("Old"),
    DOWNLOADS("Downloads"),
    DUPLICATES("Duplicates"),
    FOLDERS("Folders"),
    CLUTTER("Clutter")
}

/** Destinations that have a slot in the bottom bar, in display order. */
private val navDests = listOf(Dest.HOME, Dest.STORAGE, Dest.FILES, Dest.APPS)

private val navItems = listOf(
    TidyNavItem("Home", Icons.Rounded.Home),
    TidyNavItem("Storage", TidyIcons.Storage),
    TidyNavItem("Files", TidyIcons.Folder),
    TidyNavItem("Apps", TidyIcons.Apps)
)

@Composable
fun TidyApp(viewModel: TidyViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var dest by remember { mutableStateOf(Dest.HOME) }
    var trashReturn by remember { mutableStateOf(Dest.HOME) }
    var filesPane by remember { mutableStateOf(FilesPane.LARGEST) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showCleanConfirm by remember { mutableStateOf(false) }
    var permissionTick by remember { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val greeting = remember { timeOfDayGreeting() }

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
        if (dest == Dest.TRASH || dest == Dest.HOME || dest == Dest.STORAGE) viewModel.refreshTrash()
    }

    BackHandler(enabled = dest != Dest.HOME) {
        dest = if (dest == Dest.TRASH) trashReturn else Dest.HOME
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

    fun openTrash() {
        trashReturn = if (dest == Dest.STORAGE) Dest.STORAGE else Dest.HOME
        dest = Dest.TRASH
    }

    fun openFiles(pane: FilesPane) {
        filesPane = pane
        dest = Dest.FILES
    }

    Box(modifier = Modifier.fillMaxSize().tidyBackground()) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbar) { data -> TidySnackbar(data) } },
            bottomBar = {
                TidyBottomBar(
                    items = navItems,
                    selectedIndex = when (dest) {
                        Dest.TRASH -> navDests.indexOf(Dest.STORAGE)
                        else -> navDests.indexOf(dest)
                    },
                    onSelect = { dest = navDests[it] }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                TidyHeader(
                    dest = dest,
                    greeting = greeting,
                    onSettings = { dest = Dest.SETTINGS },
                    onBack = { dest = if (dest == Dest.TRASH) trashReturn else Dest.HOME }
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = dest,
                        transitionSpec = {
                            (fadeIn(tween(220, delayMillis = 60)) +
                                slideInVertically(tween(260)) { it / 40 }) togetherWith
                                fadeOut(tween(110))
                        },
                        label = "screen",
                        modifier = Modifier.fillMaxSize()
                    ) { target ->
                        if (!hasAllFiles && target != Dest.APPS && target != Dest.SETTINGS) {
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
                            when (target) {
                                Dest.HOME -> HomeScreen(
                                    state = state,
                                    onSmartClean = {
                                        if (state.hasScanned) openFiles(FilesPane.CLUTTER)
                                        else viewModel.scan()
                                    },
                                    onScanAgain = { viewModel.scan() },
                                    onCancelScan = { viewModel.cancelScan() },
                                    onOpenFiles = { openFiles(it) },
                                    onOpenTrash = { openTrash() }
                                )
                                Dest.STORAGE -> StorageScreen(
                                    state = state,
                                    onOpenTrash = { openTrash() },
                                    onOpenFolders = { openFiles(FilesPane.FOLDERS) },
                                    onScan = { viewModel.scan() },
                                    onCancelScan = { viewModel.cancelScan() }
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
                }

                AnimatedVisibility(
                    visible = selectedItems.isNotEmpty(),
                    enter = slideInVertically(tween(220)) { it } + fadeIn(tween(220)),
                    exit = ExitTransition.None
                ) {
                    SelectionBar(
                        count = selectedItems.size,
                        bytes = selectedItems.sumOf { it.sizeBytes },
                        onClear = { selected = emptySet() },
                        onMoveToTrash = { showCleanConfirm = true }
                    )
                }
            }
        }
    }

    if (showCleanConfirm) {
        TidyConfirmDialog(
            title = "Move to trash?",
            message = "${selectedItems.size} file(s), " +
                "${formatBytes(selectedItems.sumOf { it.sizeBytes })} total, " +
                "will move to Tidy's trash and be kept for 30 days. " +
                "You can restore them from Trash (on Home or Storage). " +
                "This does not free space yet — empty trash when you want the space back.",
            confirmLabel = "Move to trash",
            icon = Icons.Rounded.Delete,
            onConfirm = {
                viewModel.moveToTrash(selectedItems)
                selected = emptySet()
                showCleanConfirm = false
            },
            onDismiss = { showCleanConfirm = false }
        )
    }
}

// ---------------------------------------------------------------- chrome

@Composable
private fun TidyHeader(
    dest: Dest,
    greeting: String,
    onSettings: () -> Unit,
    onBack: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extras = Tidy.extras
    val secondary = dest == Dest.TRASH || dest == Dest.SETTINGS
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (secondary) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Spacer(Modifier.width(4.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(extras.gradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    TidyIcons.Bolt,
                    contentDescription = null,
                    tint = extras.onGradient,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "TIDY",
                style = MaterialTheme.typography.labelSmall,
                color = extras.accent
            )
            Text(
                if (dest == Dest.HOME) greeting else dest.label,
                style = MaterialTheme.typography.headlineSmall,
                color = scheme.onSurface,
                maxLines = 1
            )
        }
        if (!secondary) {
            IconButton(onClick = onSettings) {
                Icon(
                    Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = scheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SelectionBar(
    count: Int,
    bytes: Long,
    onClear: () -> Unit,
    onMoveToTrash: () -> Unit
) {
    TidyCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        highlighted = true
    ) {
        Text(
            "$count selected • ${formatBytes(bytes)}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            "Moving to trash holds these files for 30 days. " +
                "Space is not freed until trash is emptied.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onClear) { Text("Clear") }
            Spacer(Modifier.width(8.dp))
            TidyPrimaryButton(
                text = "Move to trash",
                icon = Icons.Rounded.Delete,
                onClick = onMoveToTrash
            )
        }
    }
}

@Composable
private fun TidySnackbar(data: SnackbarData) {
    val scheme = MaterialTheme.colorScheme
    Snackbar(
        snackbarData = data,
        modifier = Modifier.padding(12.dp),
        shape = MaterialTheme.shapes.medium,
        containerColor = scheme.surfaceContainerHighest,
        contentColor = scheme.onSurface,
        actionColor = Tidy.extras.accent
    )
}

private fun timeOfDayGreeting(): String =
    when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }

// -------------------------------------------------------- system intents

internal fun openAllFilesSettings(context: Context) {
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

internal fun openUsageAccessSettings(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    } catch (e: Exception) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}

internal fun openAppStorageSettings(context: Context, packageName: String) {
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
