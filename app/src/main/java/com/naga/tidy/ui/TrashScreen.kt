package com.naga.tidy.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naga.tidy.data.FilePreview
import com.naga.tidy.data.TrashItem
import com.naga.tidy.data.categoryForExtension
import com.naga.tidy.data.formatBytes
import com.naga.tidy.ui.components.TidyCard
import com.naga.tidy.ui.components.TidyConfirmDialog
import com.naga.tidy.ui.components.TidyIcons
import com.naga.tidy.ui.components.TidyPrimaryButton
import com.naga.tidy.ui.components.TidyTone
import com.naga.tidy.ui.theme.Tidy

@Composable
internal fun TrashScreen(
    trash: List<TrashItem>,
    trashBytes: Long,
    onRestore: (TrashItem) -> Unit,
    onDeleteForever: (TrashItem) -> Unit,
    onEmptyTrash: () -> Unit,
    onOpenFile: (String) -> Unit
) {
    var confirmDelete by remember { mutableStateOf<TrashItem?>(null) }
    var confirmEmpty by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    Column(modifier = Modifier.fillMaxSize()) {
        TidyCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
        ) {
            Text(
                "${trash.size} file(s) • ${formatBytes(trashBytes)} reclaimable",
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface
            )
            Text(
                "Files stay here for 30 days so you can restore them. " +
                    "Space is freed only when trash is emptied or a file expires.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (trash.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                TidyPrimaryButton(
                    text = "Empty trash now",
                    icon = Icons.Rounded.Delete,
                    tone = TidyTone.Danger,
                    onClick = { confirmEmpty = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (trash.isEmpty()) {
            EmptyNote("Trash is empty.")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(trash, key = { it.trashPath }) { item ->
                    val category = categoryForExtension(FilePreview.extensionOf(item.name))
                    TidyCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FileThumbnail(path = item.trashPath, name = item.name, category = category)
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
                                    "${formatBytes(item.sizeBytes)} • ${item.daysLeft} day(s) left",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                                if (item.originalPath.isNotEmpty()) {
                                    Text(
                                        item.originalPath,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { onOpenFile(item.trashPath) }) { Text("Open") }
                            TextButton(onClick = { onRestore(item) }) { Text("Restore") }
                            TextButton(
                                onClick = { confirmDelete = item },
                                colors = ButtonDefaults.textButtonColors(contentColor = Tidy.extras.danger)
                            ) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }

    confirmDelete?.let { item ->
        TidyConfirmDialog(
            title = "Delete forever?",
            message = "\"${item.name}\" (${formatBytes(item.sizeBytes)}) will be permanently " +
                "deleted and that space will be reclaimed. This can't be undone.",
            confirmLabel = "Delete forever",
            destructive = true,
            icon = Icons.Rounded.Delete,
            onConfirm = {
                onDeleteForever(item)
                confirmDelete = null
            },
            onDismiss = { confirmDelete = null }
        )
    }

    if (confirmEmpty) {
        TidyConfirmDialog(
            title = "Empty trash now?",
            message = "${trash.size} file(s), ${formatBytes(trashBytes)}, will be permanently " +
                "deleted and that space will be reclaimed. This can't be undone.",
            confirmLabel = "Empty trash now",
            destructive = true,
            icon = Icons.Rounded.Delete,
            onConfirm = {
                onEmptyTrash()
                confirmEmpty = false
            },
            onDismiss = { confirmEmpty = false }
        )
    }
}
