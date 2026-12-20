package com.naga.tidy.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naga.tidy.data.AppStats
import com.naga.tidy.data.AppStorage
import com.naga.tidy.data.formatBytes
import com.naga.tidy.ui.components.TidyCard
import com.naga.tidy.ui.components.TidyLoadingCard
import com.naga.tidy.ui.components.TidyPrimaryButton
import com.naga.tidy.ui.theme.Tidy

@Composable
internal fun AppsScreen(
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
    val maxCache = remember(state.apps) { state.apps.maxOfOrNull { it.cacheBytes } ?: 0L }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "Apps by cache size",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Tap an app to open its system storage page, where you can clear its cache. " +
                    "Android doesn't let Tidy clear another app's cache or delete its files.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
        }
        if (state.appsLoading) {
            item { TidyLoadingCard(label = "Reading app sizes…", onCancel = null) }
        }
        if (codm != null) {
            item { CodmCard(codm, onOpen = { onOpenApp(codm.packageName) }) }
        } else if (!state.appsLoading && state.apps.isNotEmpty()) {
            item {
                Text(
                    "Call of Duty: Mobile is not installed, or Android has not made it visible yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(others, key = { it.packageName }) { app ->
            AppRow(app, maxCache = maxCache, onClick = { onOpenApp(app.packageName) })
        }
        if (!state.appsLoading && state.apps.isEmpty()) {
            item {
                EmptyNote(
                    "No apps to show yet. If usage access is on, try leaving and returning to this screen."
                )
            }
        }
    }
}

@Composable
private fun CodmCard(app: AppStorage, onOpen: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    TidyCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
        Text(
            "Call of Duty: Mobile",
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Total ${formatBytes(app.totalBytes)} • App ${formatBytes(app.appBytes)} • " +
                "Data ${formatBytes(app.dataBytes)} • Cache ${formatBytes(app.cacheBytes)}",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "CODM's maps and resources live in Android/data, which Android blocks " +
                "every app from reading — so Tidy can't list or delete individual " +
                "game files. Use CODM's in-game resource manager to remove maps you " +
                "don't play, or clear cache from its storage page.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        TidyPrimaryButton(
            text = "Open CODM storage page",
            onClick = onOpen,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AppRow(app: AppStorage, maxCache: Long, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val extras = Tidy.extras
    val share = if (maxCache > 0) (app.cacheBytes.toFloat() / maxCache.toFloat()).coerceIn(0f, 1f) else 0f
    TidyCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        onClickLabel = "Open storage settings for ${app.label}",
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(extras.accentSecondary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    app.label.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                    style = MaterialTheme.typography.titleSmall,
                    color = extras.accentSecondary,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    app.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Total ${formatBytes(app.totalBytes)} • Data ${formatBytes(app.dataBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatBytes(app.cacheBytes),
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface
                )
                Text("cache", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(scheme.outlineVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(share)
                    .clip(RoundedCornerShape(2.dp))
                    .background(extras.gradient)
            )
        }
    }
}
