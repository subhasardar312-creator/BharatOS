package com.bharatos.launcher.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * BHARAT Shared UI Component Library (Architecture v2.0 Part 3):
 * Implements all 17 reusable components supporting Light, Dark, AMOLED, and High-Contrast Accessibility.
 */

@Composable
fun BharatButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = LocalBharatColors.current.primary
) {
    val tokens = LocalBharatColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(BharatRadius.lg),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = if (tokens.isDark && containerColor == Color.White) Color.Black else Color.Black
        ),
        modifier = modifier
    ) {
        Text(text, style = BharatTypographyTokens.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun BharatIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalBharatColors.current.textPrimary,
    containerColor: Color = LocalBharatColors.current.surfaceVariant
) {
    val tokens = LocalBharatColors.current
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, tokens.outline, CircleShape)
            .clickable(role = Role.Button) { onClick() }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun BharatCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalBharatColors.current
    val shape = RoundedCornerShape(BharatRadius.xl)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tokens.surface)
            .border(1.dp, tokens.outline, shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(BharatSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BharatSpacing.sm),
        content = content
    )
}

@Composable
fun BharatSwitch(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBharatColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = BharatSpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = BharatSpacing.md)) {
            Text(title, color = tokens.textPrimary, style = BharatTypographyTokens.titleMedium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = tokens.textSecondary, style = BharatTypographyTokens.bodySmall)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun BharatSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    valueText: String? = null,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBharatColors.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(BharatSpacing.xs)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = tokens.textPrimary, style = BharatTypographyTokens.bodyMedium)
            if (valueText != null) {
                Text(valueText, color = tokens.primary, style = BharatTypographyTokens.labelMedium)
            }
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = valueRange)
    }
}

@Composable
fun BharatDialog(
    title: String,
    message: String,
    confirmText: String,
    dismissText: String? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalBharatColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surface,
        title = { Text(title, color = tokens.textPrimary, style = BharatTypographyTokens.titleLarge) },
        text = { Text(message, color = tokens.textSecondary, style = BharatTypographyTokens.bodyMedium) },
        confirmButton = { BharatButton(confirmText, onClick = onConfirm) },
        dismissButton = dismissText?.let { lbl -> { TextButton(onClick = onDismiss) { Text(lbl, color = tokens.textSecondary) } } }
    )
}

@Composable
fun BharatBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!visible) return
    val tokens = LocalBharatColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable { onDismiss() }
            .padding(BharatSpacing.lg),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(BharatRadius.xxl))
                .background(tokens.surface)
                .border(1.dp, tokens.outline, RoundedCornerShape(BharatRadius.xxl))
                .clickable(enabled = false) {}
                .padding(BharatSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(BharatSpacing.md),
            content = content
        )
    }
}

@Composable
fun BharatNavigationBar(
    items: List<Pair<String, ImageVector>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBharatColors.current
    NavigationBar(
        containerColor = tokens.surface,
        modifier = modifier
    ) {
        items.forEachIndexed { idx, (label, icon) ->
            NavigationBarItem(
                selected = idx == selectedIndex,
                onClick = { onSelect(idx) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label, style = BharatTypographyTokens.labelSmall, maxLines = 1) }
            )
        }
    }
}

@Composable
fun BharatTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val tokens = LocalBharatColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = BharatSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BharatSpacing.md)
    ) {
        if (onBack != null) {
            BharatIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = tokens.textPrimary, style = BharatTypographyTokens.headingMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = tokens.textSecondary, style = BharatTypographyTokens.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
    }
}

@Composable
fun BharatSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBharatColors.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(placeholder, color = tokens.textSecondary, style = BharatTypographyTokens.bodySmall) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.textSecondary) },
        trailingIcon = if (query.isNotEmpty()) {
            { IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = tokens.textSecondary) } }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(BharatRadius.lg),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = tokens.textPrimary,
            unfocusedTextColor = tokens.textPrimary,
            focusedBorderColor = tokens.primary,
            unfocusedBorderColor = tokens.outline
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun BharatTile(
    title: String,
    icon: ImageVector,
    active: Boolean,
    statusBadge: String? = null,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBharatColors.current
    val bg by animateColorAsState(
        targetValue = if (active) tokens.primary else tokens.surfaceVariant,
        label = "bharat_tile_bg"
    )
    val fg = if (active) Color.Black else tokens.textPrimary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(BharatRadius.lg))
            .background(bg)
            .border(1.dp, tokens.outline, RoundedCornerShape(BharatRadius.lg))
            .clickable { onClick() }
            .padding(BharatSpacing.md),
        verticalArrangement = Arrangement.spacedBy(BharatSpacing.xs)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (isLoading) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp), color = fg)
            } else {
                Icon(icon, contentDescription = title, tint = fg, modifier = Modifier.size(20.dp))
            }
            if (!statusBadge.isNullOrBlank()) {
                Text(statusBadge, color = fg.copy(alpha = 0.78f), fontSize = 9.sp)
            }
        }
        Text(title, color = fg, style = BharatTypographyTokens.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun BharatWidget(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    BharatCard(modifier = modifier, onClick = onClick) {
        Text(title, color = LocalBharatColors.current.accent, style = BharatTypographyTokens.labelMedium)
        content()
    }
}

@Composable
fun BharatToggle(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBharatColors.current
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) tokens.primary else tokens.surfaceVariant)
            .border(1.dp, tokens.outline, CircleShape)
            .clickable { onClick() }
            .padding(horizontal = BharatSpacing.md, vertical = BharatSpacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) Color.Black else tokens.textPrimary, style = BharatTypographyTokens.labelMedium)
    }
}

@Composable
fun BharatProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = LocalBharatColors.current.primary
) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        color = color,
        modifier = modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
    )
}

@Composable
fun BharatLoadingIndicator(
    label: String? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBharatColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BharatSpacing.sm)
    ) {
        CircularProgressIndicator(strokeWidth = 2.5.dp, color = tokens.primary, modifier = Modifier.size(20.dp))
        if (!label.isNullOrBlank()) {
            Text(label, color = tokens.textSecondary, style = BharatTypographyTokens.bodySmall)
        }
    }
}

@Composable
fun BharatToast(
    message: String,
    isError: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBharatColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BharatRadius.md))
            .background(tokens.surface)
            .border(1.dp, if (isError) tokens.error else tokens.primary, RoundedCornerShape(BharatRadius.md))
            .padding(horizontal = BharatSpacing.md, vertical = BharatSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(message, color = if (isError) tokens.error else tokens.textPrimary, style = BharatTypographyTokens.bodySmall)
    }
}

@Composable
fun BharatNotificationCard(
    appName: String,
    title: String,
    body: String,
    timestampText: String,
    onClick: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBharatColors.current
    BharatCard(modifier = modifier, onClick = onClick) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(appName, color = tokens.primary, style = BharatTypographyTokens.labelMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BharatSpacing.sm)) {
                Text(timestampText, color = tokens.textSecondary, style = BharatTypographyTokens.labelSmall)
                if (onDismiss != null) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Dismiss notification",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(16.dp).clickable { onDismiss() }
                    )
                }
            }
        }
        Text(title, color = tokens.textPrimary, style = BharatTypographyTokens.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (body.isNotBlank()) {
            Text(body, color = tokens.textSecondary, style = BharatTypographyTokens.bodySmall, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
    }
}
