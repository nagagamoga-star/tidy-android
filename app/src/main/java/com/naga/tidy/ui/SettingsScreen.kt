package com.naga.tidy.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.naga.tidy.ui.components.SectionHeader
import com.naga.tidy.ui.components.StatusPill
import com.naga.tidy.ui.components.TidyCard
import com.naga.tidy.ui.components.TidyChip
import com.naga.tidy.ui.components.TidySecondaryButton
import com.naga.tidy.ui.theme.Tidy

@Composable
internal fun SettingsScreen(
    state: TidyUiState,
    hasAllFiles: Boolean,
    hasUsage: Boolean,
    onReminderChange: (Boolean) -> Unit,
    onOldDays: (Int) -> Unit,
    onAllFiles: () -> Unit,
    onUsage: () -> Unit,
    onRecheck: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extras = Tidy.extras

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TidyCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Weekly reminder",
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.onSurface
                        )
                        Text(
                            "Once a week, Tidy checks Downloads for old files and " +
                                "notifies you only if there's over 500 MB worth tidying. " +
                                "It never deletes anything by itself.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = state.reminderEnabled,
                        onCheckedChange = onReminderChange,
                        modifier = Modifier.semantics { contentDescription = "Weekly reminder" }
                    )
                }
            }
        }
        item {
            TidyCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "\"Old file\" means not touched in")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 90, 180).forEach { days ->
                        TidyChip(
                            label = "$days days",
                            selected = state.oldDays == days,
                            onClick = { onOldDays(days) }
                        )
                    }
                }
            }
        }
        item {
            TidyCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "Permissions")
                PermissionRow(
                    name = "All files access",
                    granted = hasAllFiles,
                    description = "Needed to scan Downloads, photos, documents and WhatsApp media.",
                    buttonText = "All files access settings",
                    onClick = onAllFiles
                )
                Spacer(Modifier.height(16.dp))
                PermissionRow(
                    name = "Usage access",
                    granted = hasUsage,
                    description = "Needed to show app storage and cache sizes.",
                    buttonText = "Usage access settings",
                    onClick = onUsage
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onRecheck) { Text("Recheck permissions") }
            }
        }
        item {
            TidyCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "About")
                Text(
                    "Tidy is fully offline — it has no internet permission and sends " +
                        "nothing anywhere. Cleaned files go to trash for 30 days first, " +
                        "and space is reclaimed only when trash is emptied or expires. " +
                        "Android blocks all apps from reading Android/data and Android/obb, " +
                        "so game files (like CODM maps) can only be managed inside the " +
                        "game or from its system storage page.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    name: String,
    granted: Boolean,
    description: String,
    buttonText: String,
    onClick: () -> Unit
) {
    val extras = Tidy.extras
    val scheme = MaterialTheme.colorScheme
    androidx.compose.foundation.layout.Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                name,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            StatusPill(
                text = if (granted) "Granted" else "Not granted",
                color = if (granted) extras.success else extras.warning
            )
        }
        Text(
            description,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
        )
        TidySecondaryButton(text = buttonText, onClick = onClick, modifier = Modifier.fillMaxWidth())
    }
}
