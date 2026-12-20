package com.naga.tidy.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naga.tidy.data.TrashItem
import com.naga.tidy.data.formatBytes
import com.naga.tidy.ui.components.IconBadge
import com.naga.tidy.ui.components.SectionHeader
import com.naga.tidy.ui.components.StorageRing
import com.naga.tidy.ui.components.TidyCard
import com.naga.tidy.ui.components.TidyIcons
import com.naga.tidy.ui.components.TidyLoadingRow
import com.naga.tidy.ui.components.TidyPrimaryButton
import com.naga.tidy.ui.theme.Tidy
import kotlin.math.roundToInt

@Composable
internal fun HomeScreen(
    state: TidyUiState,
    onSmartClean: () -> Unit,
    onScanAgain: () -> Unit,
    onCancelScan: () -> Unit,
    onOpenFiles: (FilesPane) -> Unit,
    onOpenTrash: () -> Unit
) {
    // These getters sort the whole file list, so compute them once per scan.
    val downloads = remember(state.files) { state.downloads }
    val largest = remember(state.files) { state.largest }
    val old = remember(state.files, state.oldDays) { state.oldFiles }
    val totals = remember(state.files) { state.categoryTotals }
    val recent = remember(state.trash) {
        state.trash.sortedByDescending { it.trashedAtMs }.take(3)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            StorageHero(
                state = state,
                onSmartClean = onSmartClean,
                onScanAgain = onScanAgain,
                onCancelScan = onCancelScan
            )
        }

        item {
            Column {
                SectionHeader(title = "Quick access")
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickTile(
                        icon = TidyIcons.Download,
                        title = "Downloads",
                        detail = if (state.hasScanned) {
                            "${downloads.size} files • ${formatBytes(downloads.sumOf { it.sizeBytes })}"
                        } else "Not scanned yet",
                        tint = Tidy.extras.chart[0],
                        onClick = { onOpenFiles(FilesPane.DOWNLOADS) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        icon = TidyIcons.File,
                        title = "Large files",
                        detail = if (state.hasScanned) {
                            largest.firstOrNull()?.let { "Biggest ${formatBytes(it.sizeBytes)}" }
                                ?: "None found"
                        } else "Not scanned yet",
                        tint = Tidy.extras.chart[1],
                        onClick = { onOpenFiles(FilesPane.LARGEST) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickTile(
                        icon = TidyIcons.Clock,
                        title = "Old files",
                        detail = if (state.hasScanned) {
                            "${formatBytes(old.sumOf { it.sizeBytes })} • ${state.oldDays}+ days"
                        } else "Not scanned yet",
                        tint = Tidy.extras.chart[3],
                        onClick = { onOpenFiles(FilesPane.OLD) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        icon = TidyIcons.Copy,
                        title = "Duplicates",
                        detail = when {
                            state.findingDuplicates -> "Checking…"
                            state.duplicatesChecked ->
                                "${state.duplicates.size} groups • " +
                                    formatBytes(state.duplicates.sumOf { it.wastedBytes })
                            else -> "Tap to find"
                        },
                        tint = Tidy.extras.chart[2],
                        onClick = { onOpenFiles(FilesPane.DUPLICATES) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (state.hasScanned) {
            item {
                TidyCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(title = "Storage breakdown")
                    Text(
                        "${state.files.size} files • ${formatBytes(state.scannedBytes)} in Downloads, " +
                            "DCIM, Pictures, Movies, Music, Documents and Android/media",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    CategoryBreakdown(totals = totals)
                }
            }
        }

        item {
            RecentCleanup(
                recent = recent,
                totalCount = state.trash.size,
                trashBytes = state.trashBytes,
                onOpenTrash = onOpenTrash
            )
        }
    }
}

@Composable
private fun StorageHero(
    state: TidyUiState,
    onSmartClean: () -> Unit,
    onScanAgain: () -> Unit,
    onCancelScan: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extras = Tidy.extras
    val total = state.deviceTotalBytes
    val used = state.deviceUsedBytes
    val known = total > 0
    val fraction = if (known) used.toFloat() / total.toFloat() else null
    val free = (total - used).coerceAtLeast(0L)
    val description = if (known) {
        "Storage ${((fraction ?: 0f) * 100f).roundToInt()} percent used. " +
            "${formatBytes(used)} used of ${formatBytes(total)}, ${formatBytes(free)} free."
    } else {
        "Storage usage has not been measured yet."
    }

    TidyCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            StorageRing(
                usedFraction = fraction,
                centerValue = if (known) formatBytes(used) else "—",
                centerCaption = if (known) "used of ${formatBytes(total)}" else "Not measured yet",
                description = description,
                modifier = Modifier
                    .fillMaxWidth(0.74f)
                    .widthIn(max = 260.dp)
            )
        }
        if (known) {
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Used", formatBytes(used), extras.accent, Modifier.weight(1f))
                StatTile("Free", formatBytes(free), extras.success, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(16.dp))
        if (state.scanning) {
            TidyLoadingRow(
                label = "Scanning… ${state.scannedCount} files so far",
                onCancel = onCancelScan
            )
        } else {
            TidyPrimaryButton(
                text = "Smart Clean",
                icon = TidyIcons.Bolt,
                onClick = onSmartClean,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (state.hasScanned) {
                        "Review empty files, empty folders, junk and old installers. " +
                            "Nothing moves until you confirm."
                    } else {
                        "Scans your media and download folders. " +
                            "Nothing is deleted without your confirmation."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (state.hasScanned) {
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = onScanAgain) { Text("Scan again") }
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    title: String,
    detail: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TidyCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(modifier = Modifier.heightIn(min = 96.dp)) {
            IconBadge(icon = icon, tint = tint, size = 40.dp)
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentCleanup(
    recent: List<TrashItem>,
    totalCount: Int,
    trashBytes: Long,
    onOpenTrash: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    TidyCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(
            title = "Recent cleanup",
            actionLabel = "Open Trash",
            onAction = onOpenTrash
        )
        if (recent.isEmpty()) {
            Text(
                "Nothing in Trash. Cleaning moves files here for 30 days instead of deleting them.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        } else {
            recent.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconBadge(
                        icon = Icons.Rounded.Delete,
                        tint = Tidy.extras.warning,
                        size = 36.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            item.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${formatBytes(item.sizeBytes)} • ${relativeDay(item.trashedAtMs)} • " +
                                "${item.daysLeft} day(s) left",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "$totalCount file(s) • ${formatBytes(trashBytes)} reclaimable. " +
                    "This space is not free until trash is emptied.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
    }
}

private fun relativeDay(ms: Long): String {
    val days = ((System.currentTimeMillis() - ms) / 86_400_000L).toInt()
    return when {
        days <= 0 -> "Today"
        days == 1 -> "Yesterday"
        else -> "$days days ago"
    }
}
