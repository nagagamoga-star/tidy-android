package com.naga.tidy.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.naga.tidy.data.formatBytes
import com.naga.tidy.ui.components.SectionHeader
import com.naga.tidy.ui.components.TidyCard
import com.naga.tidy.ui.components.TidyIcons
import com.naga.tidy.ui.components.TidyLoadingRow
import com.naga.tidy.ui.components.TidyPrimaryButton
import com.naga.tidy.ui.theme.Tidy

/**
 * Storage tab. Recombines state the app already tracks: device totals, the
 * category breakdown, a link to the folder ranking and the trash summary.
 */
@Composable
internal fun StorageScreen(
    state: TidyUiState,
    onOpenTrash: () -> Unit,
    onOpenFolders: () -> Unit,
    onScan: () -> Unit,
    onCancelScan: () -> Unit
) {
    val extras = Tidy.extras
    val scheme = MaterialTheme.colorScheme
    val totals = remember(state.files) { state.categoryTotals }
    val total = state.deviceTotalBytes
    val used = state.deviceUsedBytes

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TidyCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "Device storage")
                if (total > 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile("Used", formatBytes(used), extras.accent, Modifier.weight(1f))
                        StatTile(
                            "Free",
                            formatBytes((total - used).coerceAtLeast(0L)),
                            extras.success,
                            Modifier.weight(1f)
                        )
                        StatTile("In trash", formatBytes(state.trashBytes), extras.warning, Modifier.weight(1f))
                    }
                } else {
                    Text(
                        "Scan to see your storage breakdown.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(14.dp))
                if (state.scanning) {
                    TidyLoadingRow(
                        label = "Scanning… ${state.scannedCount} files so far",
                        onCancel = onCancelScan
                    )
                } else {
                    TidyPrimaryButton(
                        text = if (state.hasScanned) "Scan again" else "Scan now",
                        onClick = onScan,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            TidyCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "What's taking space")
                if (state.hasScanned) {
                    Text(
                        "${state.files.size} files • ${formatBytes(state.scannedBytes)} in Downloads, " +
                            "DCIM, Pictures, Movies, Music, Documents and Android/media",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    CategoryBreakdown(totals = totals)
                } else {
                    Text(
                        "Run a scan to see photos, videos, documents and more.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            NavRow(
                icon = TidyIcons.Folder,
                title = "Largest folders",
                subtitle = "See which folders hold the most data",
                onClick = onOpenFolders
            )
        }

        item {
            NavRow(
                icon = Icons.Rounded.Delete,
                tint = extras.warning,
                title = "Trash",
                subtitle = if (state.trash.isEmpty()) {
                    "Empty. Cleaning keeps files here for 30 days."
                } else {
                    "${state.trash.size} file(s) • ${formatBytes(state.trashBytes)} reclaimable"
                },
                onClick = onOpenTrash
            )
        }
    }
}
