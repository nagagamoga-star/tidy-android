package com.naga.tidy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.LocalIndication
import com.naga.tidy.ui.theme.Tidy

// ------------------------------------------------------------------ haptics

class TidyHaptics(private val feedback: HapticFeedback) {
    /** Light tick for selection and navigation. */
    fun tick() = feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)

    /** Firmer pulse for committing actions. */
    fun confirm() = feedback.performHapticFeedback(HapticFeedbackType.LongPress)
}

@Composable
fun rememberTidyHaptics(): TidyHaptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { TidyHaptics(feedback) }
}

// --------------------------------------------------------------- background

/** Midnight (or cool off-white) base with two soft ambient glows. */
@Composable
fun Modifier.tidyBackground(): Modifier {
    val base = MaterialTheme.colorScheme.background
    val extras = Tidy.extras
    return this.drawBehind {
        drawRect(base)
        drawRect(
            Brush.radialGradient(
                colors = listOf(extras.glowCyan, Color.Transparent),
                center = Offset(size.width * 0.12f, 0f),
                radius = size.width * 1.0f
            )
        )
        drawRect(
            Brush.radialGradient(
                colors = listOf(extras.glowViolet, Color.Transparent),
                center = Offset(size.width * 0.95f, size.height * 0.82f),
                radius = size.width * 1.1f
            )
        )
    }
}

// -------------------------------------------------------------------- cards

@Composable
private fun pressScale(
    interaction: MutableInteractionSource,
    enabled: Boolean,
    pressed: Float = 0.97f
): Float {
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressed else 1f,
        animationSpec = tween(durationMillis = 110),
        label = "pressScale"
    )
    return scale
}

/**
 * Layered surface: subtle vertical gradient, hairline border and (in the light
 * theme) a soft shadow. Pass [onClick] to make it pressable.
 */
@Composable
fun TidyCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val extras = Tidy.extras
    val shape = MaterialTheme.shapes.large
    val haptics = rememberTidyHaptics()
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, enabled = onClick != null, pressed = 0.975f)
    val border = if (highlighted) {
        BorderStroke(1.2.dp, extras.gradient)
    } else {
        BorderStroke(1.dp, extras.cardBorder)
    }

    var surface = modifier.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
    if (!extras.isDark) {
        surface = surface.shadow(
            elevation = 6.dp,
            shape = shape,
            ambientColor = extras.shadowTint.copy(alpha = 0.10f),
            spotColor = extras.shadowTint.copy(alpha = 0.14f)
        )
    }
    surface = surface
        .clip(shape)
        .background(extras.cardBrush)
        .border(border, shape)
    if (onClick != null) {
        surface = surface.clickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            onClickLabel = onClickLabel,
            role = Role.Button
        ) {
            haptics.tick()
            onClick()
        }
    }
    Column(modifier = surface.padding(contentPadding), content = content)
}

// ------------------------------------------------------------------ buttons

enum class TidyTone { Accent, Danger }

/** Primary action: cyan to violet gradient (or solid danger) with press feedback. */
@Composable
fun TidyPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tone: TidyTone = TidyTone.Accent
) {
    val extras = Tidy.extras
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberTidyHaptics()
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, enabled)
    val shape = RoundedCornerShape(16.dp)

    val fill: Brush = when {
        !enabled -> SolidColor(scheme.onSurface.copy(alpha = 0.12f))
        tone == TidyTone.Danger -> SolidColor(extras.danger)
        else -> extras.gradient
    }
    val content: Color = when {
        !enabled -> scheme.onSurface.copy(alpha = 0.38f)
        tone == TidyTone.Danger -> extras.onDanger
        else -> extras.onGradient
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(fill)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button
            ) {
                haptics.confirm()
                onClick()
            }
            .padding(horizontal = 22.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
    }
}

/** Quiet outlined action for secondary choices. */
@Composable
fun TidySecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme
    val extras = Tidy.extras
    val haptics = rememberTidyHaptics()
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, enabled)
    val shape = RoundedCornerShape(16.dp)
    val content = if (enabled) extras.accent else scheme.onSurface.copy(alpha = 0.38f)

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 48.dp)
            .clip(shape)
            .border(1.dp, if (enabled) scheme.outline else scheme.outlineVariant, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button
            ) {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
    }
}

// -------------------------------------------------------------------- chips

/** Single-select pill used for pane and range switches. */
@Composable
fun TidyChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extras = Tidy.extras
    val haptics = rememberTidyHaptics()
    val shape = RoundedCornerShape(50)
    val background by animateColorAsState(
        targetValue = if (selected) extras.accent.copy(alpha = 0.16f) else scheme.surfaceContainerHigh,
        animationSpec = tween(180),
        label = "chipBg"
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) extras.accent else scheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "chipFg"
    )
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(background)
            .border(
                1.dp,
                if (selected) extras.accent.copy(alpha = 0.65f) else Color.Transparent,
                shape
            )
            .selectable(selected = selected, role = Role.Tab) {
                if (!selected) haptics.tick()
                onClick()
            }
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = foreground, maxLines = 1)
    }
}

// ------------------------------------------------------------ small pieces

/** Rounded tinted tile holding a glyph. Decorative: the label next to it carries meaning. */
@Composable
fun IconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = Tidy.extras.accent,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** Small status label such as "Granted". */
@Composable
fun StatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

/** Bare loading row: lightweight spinner, label and optional cancel. */
@Composable
fun TidyLoadingRow(
    label: String,
    onCancel: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val extras = Tidy.extras
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(
            modifier = Modifier.size(26.dp),
            color = extras.accent,
            trackColor = MaterialTheme.colorScheme.outlineVariant,
            strokeWidth = 3.dp,
            strokeCap = StrokeCap.Round
        )
        Spacer(Modifier.width(14.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (onCancel != null) {
            TextButton(onClick = onCancel) { Text("Cancel") }
        }
    }
}

/** [TidyLoadingRow] on its own card, for full-pane loading states. */
@Composable
fun TidyLoadingCard(
    label: String,
    onCancel: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    TidyCard(modifier = modifier, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
        TidyLoadingRow(label = label, onCancel = onCancel)
    }
}

// ------------------------------------------------------------------ dialogs

/** Confirmation dialog shared by every destructive or committing action. */
@Composable
fun TidyConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    icon: ImageVector? = null,
    dismissLabel: String = "Cancel"
) {
    val scheme = MaterialTheme.colorScheme
    val extras = Tidy.extras
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = scheme.surfaceContainerHigh,
        titleContentColor = scheme.onSurface,
        textContentColor = scheme.onSurfaceVariant,
        icon = if (icon != null) {
            {
                IconBadge(
                    icon = icon,
                    tint = if (destructive) extras.danger else extras.accent
                )
            }
        } else null,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TidyPrimaryButton(
                text = confirmLabel,
                onClick = onConfirm,
                tone = if (destructive) TidyTone.Danger else TidyTone.Accent
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismissLabel) }
        }
    )
}
