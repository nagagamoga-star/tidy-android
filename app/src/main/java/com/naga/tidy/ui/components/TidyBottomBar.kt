package com.naga.tidy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.naga.tidy.ui.theme.Tidy

data class TidyNavItem(val label: String, val icon: ImageVector)

/**
 * Compact four-slot bar. The active slot gets a tinted pill and a thin gradient
 * indicator; every slot keeps a visible text label.
 *
 * @param selectedIndex index into [items], or -1 when no tab is active.
 */
@Composable
fun TidyBottomBar(
    items: List<TidyNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val divider = scheme.outlineVariant
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(scheme.surfaceContainerLow)
            .drawBehind {
                drawLine(
                    color = divider,
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            items.forEachIndexed { index, item ->
                BottomBarItem(
                    item = item,
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    item: TidyNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = Tidy.extras
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberTidyHaptics()
    val tint by animateColorAsState(
        targetValue = if (selected) extras.accent else scheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "navTint"
    )
    val pill by animateColorAsState(
        targetValue = if (selected) extras.accent.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent,
        animationSpec = tween(180),
        label = "navPill"
    )
    val indicator by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(180),
        label = "navIndicator"
    )

    Column(
        modifier = modifier
            .height(68.dp)
            .selectable(selected = selected, role = Role.Tab) {
                if (!selected) haptics.tick()
                onClick()
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(3.dp)
                .alpha(indicator)
                .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                .background(extras.gradient)
        )
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .width(60.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(pill),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            maxLines = 1,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}
