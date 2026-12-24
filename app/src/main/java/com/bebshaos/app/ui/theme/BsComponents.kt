package com.bebshaos.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * BebshaOS component kit. Flat white cards on a warm canvas, no outlines around
 * containers, no gradients, glows or shadows. Hierarchy comes from type size and
 * space; one dark hero card per screen carries the figure that matters most.
 */

/** Semantic tone shared by badges, icon badges and stat deltas. */
enum class BsTone { Neutral, Brand, Success, Warning, Danger, Info }

private fun BsTone.fg(): Color = when (this) {
    BsTone.Neutral -> BsColors.InkSecondary
    BsTone.Brand -> BsColors.Brand
    BsTone.Success -> BsColors.Success
    BsTone.Warning -> BsColors.Warning
    BsTone.Danger -> BsColors.Danger
    BsTone.Info -> BsColors.Info
}

private fun BsTone.bg(): Color = when (this) {
    BsTone.Neutral -> BsColors.SurfaceSunken
    BsTone.Brand -> BsColors.BrandSubtle
    BsTone.Success -> BsColors.SuccessSubtle
    BsTone.Warning -> BsColors.WarningSubtle
    BsTone.Danger -> BsColors.DangerSubtle
    BsTone.Info -> BsColors.InfoSubtle
}

fun BsTone.contentColor(): Color = fg()
fun BsTone.containerColor(): Color = bg()

// ─── Buttons ────────────────────────────────────────────────────────────────

@Composable
fun BsPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    danger: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = BsSize.controlHeight),
        shape = RoundedCornerShape(BsRadius.control),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (danger) BsColors.Danger else BsColors.Brand,
            contentColor = Color.White,
            disabledContainerColor = BsColors.SurfaceSunken,
            disabledContentColor = BsColors.InkDisabled
        ),
        elevation = null,
        contentPadding = PaddingValues(horizontal = BsSpacing.lg, vertical = BsSpacing.xs)
    ) {
        ButtonContent(text, leadingIcon, loading, Color.White)
    }
}

@Composable
fun BsSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    danger: Boolean = false
) {
    val fg = if (danger) BsColors.Danger else BsColors.Ink
    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = BsSize.controlHeight),
        shape = RoundedCornerShape(BsRadius.control),
        border = BorderStroke(1.dp, if (enabled) BsColors.BorderStrong else BsColors.Border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = BsColors.Surface,
            contentColor = fg,
            disabledContentColor = BsColors.InkDisabled
        ),
        contentPadding = PaddingValues(horizontal = BsSpacing.lg, vertical = BsSpacing.xs)
    ) {
        ButtonContent(text, leadingIcon, loading, fg)
    }
}

@Composable
fun BsTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false
) {
    TextButton(onClick = onClick, enabled = enabled, modifier = modifier) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (!enabled) BsColors.InkDisabled else if (danger) BsColors.Danger else BsColors.Brand
        )
    }
}

@Composable
private fun RowScope.ButtonContent(text: String, icon: ImageVector?, loading: Boolean, tint: Color) {
    if (loading) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = tint)
        Spacer(Modifier.width(BsSpacing.sm))
    } else if (icon != null) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(BsSpacing.sm))
    }
    Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

// ─── Inputs ─────────────────────────────────────────────────────────────────

@Composable
fun bsTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = BsColors.Surface,
    unfocusedContainerColor = BsColors.Surface,
    disabledContainerColor = BsColors.SurfaceSunken,
    errorContainerColor = BsColors.Surface,
    focusedBorderColor = BsColors.Brand,
    unfocusedBorderColor = BsColors.BorderStrong,
    disabledBorderColor = BsColors.Border,
    errorBorderColor = BsColors.Danger,
    focusedTextColor = BsColors.Ink,
    unfocusedTextColor = BsColors.Ink,
    disabledTextColor = BsColors.InkSecondary,
    cursorColor = BsColors.Brand,
    focusedPlaceholderColor = BsColors.InkMuted,
    unfocusedPlaceholderColor = BsColors.InkMuted,
    focusedLeadingIconColor = BsColors.InkSecondary,
    unfocusedLeadingIconColor = BsColors.InkMuted,
    focusedTrailingIconColor = BsColors.InkSecondary,
    unfocusedTrailingIconColor = BsColors.InkMuted,
    focusedLabelColor = BsColors.Brand,
    unfocusedLabelColor = BsColors.InkSecondary
)

/** Field label sitting above its input. */
@Composable
fun BsFieldLabel(text: String, modifier: Modifier = Modifier, required: Boolean = false) {
    Row(modifier = modifier.padding(bottom = 6.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = BsColors.InkSecondary)
        if (required) Text(" *", style = MaterialTheme.typography.labelMedium, color = BsColors.Danger)
    }
}

/**
 * Text input with the label above the box (easier to scan than floating labels
 * in long Bangla forms) and helper / error text below.
 */
@Composable
fun BsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    helper: String? = null,
    error: String? = null,
    required: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    prefix: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge
) {
    Column(modifier) {
        if (label != null) BsFieldLabel(label, required = required)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            readOnly = readOnly,
            singleLine = singleLine,
            minLines = minLines,
            isError = error != null,
            textStyle = textStyle,
            placeholder = placeholder?.let { { Text(it, style = textStyle) } },
            leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(BsSize.icon)) } },
            trailingIcon = trailing,
            prefix = prefix?.let { { Text(it, style = textStyle, color = BsColors.InkSecondary) } },
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            shape = RoundedCornerShape(BsRadius.control),
            colors = bsTextFieldColors()
        )
        val support = error ?: helper
        if (support != null) {
            Text(
                support,
                style = MaterialTheme.typography.bodySmall,
                color = if (error != null) BsColors.Danger else BsColors.InkMuted,
                modifier = Modifier.padding(top = BsSpacing.xs)
            )
        }
    }
}

/**
 * Read-only field that opens a menu of [options]. Shows [placeholder] when
 * nothing is selected.
 */
@Composable
fun <T> BsDropdownField(
    selected: T?,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "নির্বাচন করুন",
    helper: String? = null,
    required: Boolean = false,
    enabled: Boolean = true
) {
    var open by remember { mutableStateOf(false) }
    Column(modifier) {
        if (label != null) BsFieldLabel(label, required = required)
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(BsRadius.control))
                    .background(if (enabled) BsColors.Surface else BsColors.SurfaceSunken)
                    .border(1.dp, if (open) BsColors.Brand else BsColors.BorderStrong, RoundedCornerShape(BsRadius.control))
                    .clickable(enabled = enabled) { open = true }
                    .padding(horizontal = BsSpacing.lg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selected?.let(optionLabel) ?: placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (selected == null) BsColors.InkMuted else BsColors.Ink,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = BsColors.InkMuted)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { option ->
                    val isSel = option == selected
                    DropdownMenuItem(
                        text = {
                            Text(
                                optionLabel(option),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSel) BsColors.Brand else BsColors.Ink
                            )
                        },
                        trailingIcon = if (isSel) {
                            { Icon(Icons.Outlined.Check, contentDescription = null, tint = BsColors.Brand, modifier = Modifier.size(18.dp)) }
                        } else null,
                        onClick = { open = false; onSelect(option) }
                    )
                }
            }
        }
        if (helper != null) {
            Text(helper, style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted, modifier = Modifier.padding(top = BsSpacing.xs))
        }
    }
}

// ─── Containers ─────────────────────────────────────────────────────────────

/** White, rounded, no outline. Pass [borderColor] only to mark a state (selected, urgent). */
@Composable
fun BsCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(BsSpacing.lg),
    color: Color = BsColors.Surface,
    borderColor: Color = Color.Transparent,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(BsRadius.card)
    Column(
        modifier = modifier
            .clip(shape)
            .background(color)
            .then(if (borderColor != Color.Transparent) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

/** The dark card that carries a screen's most important figure. One per screen. */
@Composable
fun BsHeroCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) = BsCard(modifier.fillMaxWidth(), onClick, contentPadding, color = BsColors.InkSurface, content = content)

/** Small label over a figure, for the row of side figures inside a [BsHeroCard]. */
@Composable
fun BsHeroFigure(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = BsColors.OnInk, onClick: (() -> Unit)? = null) {
    Column(
        modifier
            .clip(RoundedCornerShape(BsRadius.sm))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = BsSpacing.sm)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = BsColors.OnInkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = BsType.Amount, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Section title with an optional text action on the right ("সব দেখুন"). */
@Composable
fun BsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    subtitle: String? = null
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = BsColors.Ink)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
        }
        if (actionLabel != null && onAction != null) {
            Text(
                actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = BsColors.Brand,
                modifier = Modifier
                    .clip(RoundedCornerShape(BsRadius.sm))
                    .clickable(onClick = onAction)
                    .padding(horizontal = BsSpacing.sm, vertical = BsSpacing.xs)
            )
        }
    }
}

/** Square icon holder. Neutral by default; tones are for status, not decoration. */
@Composable
fun BsIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tone: BsTone = BsTone.Neutral,
    size: Dp = BsSize.iconBadge
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(BsRadius.sm))
            .background(tone.bg()),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (tone == BsTone.Neutral) BsColors.Ink else tone.fg(), modifier = Modifier.size(size * 0.5f))
    }
}

/**
 * One line in a list: optional leading icon, title + subtitle, and either a
 * trailing value (amount) with caption or a chevron when it navigates.
 */
@Composable
fun BsListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingTone: BsTone = BsTone.Neutral,
    leading: (@Composable () -> Unit)? = null,
    trailingText: String? = null,
    trailingCaption: String? = null,
    trailingColor: Color = BsColors.Ink,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 64.dp)
            .padding(horizontal = BsSpacing.lg, vertical = BsSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            leading != null -> { leading(); Spacer(Modifier.width(BsSpacing.md)) }
            leadingIcon != null -> { BsIconBadge(leadingIcon, tone = leadingTone); Spacer(Modifier.width(BsSpacing.md)) }
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = BsColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailingText != null || trailingCaption != null) {
            Spacer(Modifier.width(BsSpacing.md))
            Column(horizontalAlignment = Alignment.End) {
                if (trailingText != null) Text(trailingText, style = BsType.Amount, color = trailingColor)
                if (trailingCaption != null) Text(trailingCaption, style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(BsSpacing.sm))
            trailing()
        }
        if (showChevron) {
            Spacer(Modifier.width(BsSpacing.xs))
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = BsColors.InkDisabled, modifier = Modifier.size(BsSize.icon))
        }
    }
}

@Composable
fun BsDivider(modifier: Modifier = Modifier, inset: Dp = 0.dp) {
    HorizontalDivider(modifier = modifier.padding(start = inset), thickness = 1.dp, color = BsColors.Border)
}

// ─── Chips, badges, segmented ───────────────────────────────────────────────

/** Filter chip: white when off, solid ink when on. */
@Composable
fun BsChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .heightIn(min = BsSize.controlHeightSmall)
            .clip(shape)
            .background(if (selected) BsColors.InkSurface else BsColors.Surface)
            .border(1.dp, if (selected) BsColors.InkSurface else BsColors.Border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = BsSpacing.lg, vertical = BsSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = if (selected) BsColors.OnInk else BsColors.InkSecondary, modifier = Modifier.size(BsSize.iconSmall))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) BsColors.OnInk else BsColors.InkSecondary,
            maxLines = 1
        )
    }
}

/** Small status pill: "স্টক কম", "মেয়াদ শেষ", "+১২%". */
@Composable
fun BsBadge(text: String, modifier: Modifier = Modifier, tone: BsTone = BsTone.Neutral) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = tone.fg(),
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(BsRadius.xs))
            .background(tone.bg())
            .padding(horizontal = BsSpacing.sm, vertical = 3.dp)
    )
}

/** Two-to-four option switch with a sunken track. */
@Composable
fun BsSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BsRadius.control))
            .background(BsColors.Border)
            .padding(BsSpacing.xs)
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(BsRadius.sm))
                    .background(if (sel) BsColors.Surface else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (sel) BsColors.Ink else BsColors.InkSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ─── Bars & figures ─────────────────────────────────────────────────────────

/**
 * Flat top bar on the canvas colour: back arrow, title (+ optional subtitle) and
 * trailing actions. Handles the status bar inset itself.
 */
@Composable
fun BsTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(color = BsColors.Canvas, modifier = modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .heightIn(min = 64.dp)
                    .padding(start = if (onBack != null) BsSpacing.xs else BsSpacing.lg, end = BsSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "ফিরে যান", tint = BsColors.Ink)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = BsColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (subtitle != null) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, content = actions)
            }
        }
    }
}

/** KPI tile: label, figure, and an optional delta badge or caption. */
@Composable
fun BsStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    caption: String? = null,
    delta: String? = null,
    deltaTone: BsTone = BsTone.Neutral,
    valueColor: Color = BsColors.Ink,
    onClick: (() -> Unit)? = null
) {
    BsCard(modifier = modifier, onClick = onClick, contentPadding = PaddingValues(BsSpacing.lg)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = BsColors.InkMuted, modifier = Modifier.size(BsSize.iconSmall))
                Spacer(Modifier.width(6.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, color = BsColors.InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(6.dp))
        Text(value, style = BsType.AmountLarge, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (delta != null || caption != null) {
            Spacer(Modifier.height(BsSpacing.xs))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (delta != null) BsBadge(delta, tone = deltaTone)
                if (caption != null) {
                    Text(caption, style = MaterialTheme.typography.labelSmall, color = BsColors.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Initial-letter avatar on a brand-subtle disc. */
@Composable
fun BsAvatar(initial: String, modifier: Modifier = Modifier, size: Dp = 36.dp, onClick: (() -> Unit)? = null) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(BsColors.BrandSubtle)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(initial, style = MaterialTheme.typography.titleSmall, color = BsColors.BrandStrong)
    }
}

/** Inline notice for tips, sync state and warnings. */
@Composable
fun BsNotice(
    text: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector? = null,
    tone: BsTone = BsTone.Info,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BsRadius.card))
            .background(tone.bg())
            .padding(horizontal = 14.dp, vertical = BsSpacing.md),
        verticalAlignment = Alignment.Top
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tone.fg(), modifier = Modifier.padding(top = 2.dp).size(18.dp))
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleSmall, color = tone.fg())
            Text(text, style = MaterialTheme.typography.bodySmall, color = BsColors.InkSecondary)
        }
        if (trailing != null) trailing()
    }
}
