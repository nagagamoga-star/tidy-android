package com.naga.tidy.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naga.tidy.data.Category
import com.naga.tidy.data.CategoryTotal
import com.naga.tidy.data.FileItem
import com.naga.tidy.data.ThumbnailLoader
import com.naga.tidy.data.formatBytes
import com.naga.tidy.ui.components.IconBadge
import com.naga.tidy.ui.components.TidyCard
import com.naga.tidy.ui.components.TidyIcons
import com.naga.tidy.ui.components.TidyPrimaryButton
import com.naga.tidy.ui.components.rememberTidyHaptics
import com.naga.tidy.ui.theme.Tidy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Pieces shared by more than one screen.

@Composable
internal fun PermissionCard(
    title: String,
    body: String,
    buttonText: String,
    onClick: () -> Unit,
    secondaryText: String,
    onSecondary: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        TidyCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
            IconBadge(TidyIcons.Shield)
            Spacer(Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(18.dp))
            TidyPrimaryButton(text = buttonText, onClick = onClick, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onSecondary, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(secondaryText)
            }
        }
    }
}

@Composable
internal fun EmptyNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(16.dp)
    )
}

/** Title, subtitle and optional select actions above a list. */
@Composable
internal fun ListHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onSelectAll: (() -> Unit)? = null,
    onClear: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (onSelectAll != null) TextButton(onClick = onSelectAll) { Text("Select all") }
        if (onClear != null) TextButton(onClick = onClear) { Text("Clear") }
    }
}

/** Tappable summary row with a leading badge and a chevron. */
@Composable
internal fun NavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Tidy.extras.accent
) {
    TidyCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = icon, tint = tint)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Small label/value tile used for Used / Free / Trash figures. */
@Composable
internal fun StatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, color = valueColor, maxLines = 1)
    }
}

/** Segmented bar plus one row per non-empty category. */
@Composable
internal fun CategoryBreakdown(totals: List<CategoryTotal>, modifier: Modifier = Modifier) {
    val extras = Tidy.extras
    val scheme = MaterialTheme.colorScheme
    val shown = totals.filter { it.bytes > 0 }
    if (shown.isEmpty()) {
        Text(
            "Nothing found in the scanned folders.",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }
    val sum = shown.sumOf { it.bytes }.coerceAtLeast(1L)
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(scheme.outlineVariant),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            shown.forEach { total ->
                Box(
                    modifier = Modifier
                        .weight((total.bytes.toFloat() / sum.toFloat()).coerceAtLeast(0.02f))
                        .fillMaxHeight()
                        .background(extras.chart[total.category.ordinal % extras.chart.size])
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        shown.forEach { total ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(extras.chart[total.category.ordinal % extras.chart.size])
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(total.category.label, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                    Text(
                        "${total.count} files",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                Text(formatBytes(total.bytes), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
            }
        }
    }
}

// ------------------------------------------------------------- file rows

@Composable
internal fun FileRow(
    item: FileItem,
    checked: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extras = Tidy.extras
    val haptics = rememberTidyHaptics()
    val shape = MaterialTheme.shapes.medium
    val background by animateColorAsState(
        targetValue = if (checked) extras.accent.copy(alpha = 0.10f) else scheme.surfaceContainerLow,
        animationSpec = tween(150),
        label = "rowBackground"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) extras.accent.copy(alpha = 0.6f) else scheme.outlineVariant.copy(alpha = 0.6f),
        animationSpec = tween(150),
        label = "rowBorder"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .toggleable(value = checked, role = Role.Checkbox) {
                haptics.tick()
                onToggle()
            }
            .padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(horizontal = 8.dp))
        FileThumbnail(path = item.path, name = item.name, category = item.category)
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
                "${item.rootGroup} • ${formatDate(item.lastModifiedMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                item.path,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(formatBytes(item.sizeBytes), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
            TextButton(onClick = onOpen) { Text("Open") }
        }
    }
}

@Composable
internal fun FileThumbnail(path: String, name: String, category: Category) {
    val edgePx = with(LocalDensity.current) { 48.dp.roundToPx() }
    var bitmap by remember(path) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(path, edgePx) {
        bitmap = if (category == Category.PHOTOS || category == Category.VIDEOS) {
            ThumbnailLoader.load(path, edgePx.coerceAtLeast(48))
        } else {
            null
        }
    }
    val tint = Tidy.extras.chart[category.ordinal % Tidy.extras.chart.size]
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.14f)),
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
                style = MaterialTheme.typography.labelSmall,
                color = tint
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

internal fun formatDate(ms: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(ms))
