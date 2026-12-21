package io.github.vvb2060.ims.ui.prism

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.vvb2060.ims.ui.theme.LocalReducedMotion
import io.github.vvb2060.ims.ui.theme.PrefixIconGroup
import io.github.vvb2060.ims.ui.theme.PrismTheme
import io.github.vvb2060.ims.ui.theme.SurfaceLevel
import io.github.vvb2060.ims.ui.theme.SurfaceScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Responsive horizontal inset matching iOS 27 Inset Grouped metrics (DESIGN.md Section 8.1):
 * 16dp on narrow phones (<= 400dp), 20dp on wider phones/tablets.
 */
@Composable
fun prismHorizontalInset(): Dp {
    val screenWidth = LocalConfiguration.current.screenWidthDp
    return if (screenWidth >= 400) 20.dp else 16.dp
}

/**
 * iOS 27 Inset Grouped List container (DESIGN.md Section 8.1).
 *
 * Zero border, zero shadow, 26dp continuous superellipse outer corners,
 * automatic SurfaceScope progression from page -> card.
 */
@Composable
fun InsetGroupedSection(
    modifier: Modifier = Modifier,
    header: String? = null,
    headerAction: (@Composable () -> Unit)? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val density = LocalListTextDensity.current
    val horizontalMargin = prismHorizontalInset()
    val containerColor = PrismTheme.raisedSurfaceColor()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalMargin)
    ) {
        if (!header.isNullOrBlank() || headerAction != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!header.isNullOrBlank()) {
                    Text(
                        text = header,
                        style = if (density == ListTextDensity.Compact) {
                            typo.subheadlineEmphasized
                        } else {
                            typo.headline
                        },
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                headerAction?.invoke()
            }
        }

        SurfaceScope {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SuperellipseShape.ListGroup)
                    .background(containerColor),
                content = content,
            )
        }

        if (!footer.isNullOrBlank()) {
            Text(
                text = footer,
                style = typo.footnote,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 7.dp),
            )
        }
    }
}

/**
 * Pixel-aligned hairline divider (onSurface @ 14%) aligned to row text start (DESIGN.md Section 8.1).
 */
@Composable
fun PrismGroupedDivider(
    hasPrefixIcon: Boolean = false,
) {
    val horizontalInset = prismHorizontalInset()
    val filledPrefix = PrismTheme.appearance.filledPrefixIcons
    val startIndent = if (hasPrefixIcon) {
        horizontalInset + (if (filledPrefix) 30.dp else 20.dp) + 12.dp
    } else {
        horizontalInset
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startIndent, end = horizontalInset)
            .height(0.5.dp)
            .background(PrismTheme.colors.divider)
    )
}

/**
 * Optional functional colored prefix icon badge honoring `filledPrefixIcons` (DESIGN.md Section 2.3).
 */
@Composable
fun PrefixIconBadge(
    glyph: PrismGlyph,
    group: PrefixIconGroup,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val colors = PrismTheme.colors
    val filledMode = PrismTheme.appearance.filledPrefixIcons
    if (filledMode) {
        val badgeColor = colors.prefixColor(group)
        Box(
            modifier = modifier
                .size(30.dp)
                .clip(SuperellipseShape.Sm)
                .background(badgeColor),
            contentAlignment = Alignment.Center,
        ) {
            PrismIcon(
                glyph = glyph,
                contentDescription = null,
                size = 16.dp,
                tint = Color.White,
                filled = true,
                cutoutColor = badgeColor,
            )
        }
    } else {
        PrismIcon(
            glyph = glyph,
            contentDescription = null,
            size = 20.dp,
            tint = if (active) colors.primary else colors.onSurfaceVariant,
            filled = active,
            cutoutColor = PrismTheme.currentSurfaceColor(),
            modifier = modifier,
        )
    }
}

/**
 * Custom Prism Switch aligned to 52 x 32dp with spring thumb glide & lifted press feedback
 * (DESIGN.md Section 8.1 & 5.1). Zero hard outline border.
 */
@Composable
fun PrismSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = PrismTheme.colors
    val reduced = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled && checked -> colors.primary.copy(alpha = 0.42f)
            !enabled -> colors.inset.copy(alpha = 0.6f)
            checked -> colors.primary
            else -> colors.inset
        },
        animationSpec = PrismMotion.lensLift(reduced),
        label = "switchTrackColor",
    )

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = PrismMotion.lensLift(reduced),
        label = "switchThumbOffset",
    )

    val thumbWidth by animateDpAsState(
        targetValue = if (pressed && enabled) 31.dp else 26.dp,
        animationSpec = PrismMotion.lensLift(reduced),
        label = "switchThumbWidth",
    )
    val thumbShiftAdjust = if (pressed && enabled && checked) (-5).dp else 0.dp

    val thumbColor = if (checked) colors.onPrimary else {
        if (colors.isDark) colors.onSurface else Color.White
    }

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(SuperellipseShape.Full)
            .background(trackColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(vertical = 3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = (thumbOffset + thumbShiftAdjust).coerceAtLeast(2.dp))
                .size(width = thumbWidth, height = 26.dp)
                .clip(SuperellipseShape.Full)
                .background(thumbColor.copy(alpha = if (enabled) 1f else 0.7f))
        )
    }
}

/**
 * Standard Inset Grouped Toggle row (`ListItem.toggle`, DESIGN.md Section 8.1).
 * Whole row clickable, concise single-fact subtitle, zero card scale on press.
 */
@Composable
fun PrismToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    glyph: PrismGlyph? = null,
    iconGroup: PrefixIconGroup = PrefixIconGroup.Connection,
    enabled: Boolean = true,
    trailingOverride: (@Composable () -> Unit)? = null,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val density = LocalListTextDensity.current
    val horizontalInset = prismHorizontalInset()
    val minHeight = when {
        subtitle != null && density == ListTextDensity.Compact -> 58.dp
        subtitle != null -> 62.dp
        density == ListTextDensity.Compact -> 51.dp
        else -> 53.dp
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .prismInkClickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = horizontalInset, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (glyph != null) {
            PrefixIconBadge(glyph = glyph, group = iconGroup, active = false)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = if (density == ListTextDensity.Compact) typo.subheadline else typo.body,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = typo.footnote,
                    color = colors.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.6f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailingOverride != null) {
            trailingOverride()
        } else {
            PrismSwitch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}

/**
 * Single-selection grouped row (`SelectionCheck` in primary, neutral card background — NEVER primaryContainer!).
 */
@Composable
fun PrismSelectionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    subtitleMono: Boolean = false,
    glyph: PrismGlyph? = null,
    iconGroup: PrefixIconGroup = PrefixIconGroup.Connection,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val horizontalInset = prismHorizontalInset()
    val minHeight = if (subtitle != null) 62.dp else 53.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .prismInkClickable(onClick = onClick)
            .padding(horizontal = horizontalInset, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (glyph != null) {
            PrefixIconBadge(glyph = glyph, group = iconGroup, active = selected)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = if (selected) typo.bodyEmphasized else typo.body,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = if (subtitleMono) typo.footnote.technicalMono() else typo.footnote,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            PrismIcon(
                glyph = PrismGlyph.Check,
                contentDescription = null,
                size = 20.dp,
                tint = colors.primary,
            )
        }
    }
}

/**
 * iOS Pop-up Row (`ListItem.options`, DESIGN.md Section 8.1):
 * Displays current value + up/down picker arrows, opens text-only PrismPopupMenu on tap.
 */
@Composable
fun <T> PrismOptionsRow(
    title: String,
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    glyph: PrismGlyph? = null,
    iconGroup: PrefixIconGroup = PrefixIconGroup.Settings,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val horizontalInset = prismHorizontalInset()
    var menuExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (subtitle != null) 62.dp else 53.dp)
                .prismInkClickable { menuExpanded = true }
                .padding(horizontal = horizontalInset, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (glyph != null) {
                PrefixIconBadge(glyph = glyph, group = iconGroup)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = typo.body,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = typo.footnote,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = labelFor(selected),
                    style = typo.subheadline,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                PrismIcon(
                    glyph = PrismGlyph.PickerArrows,
                    contentDescription = null,
                    size = 16.dp,
                    tint = colors.onSurfaceVariant,
                )
            }
        }

        Box(modifier = Modifier.align(Alignment.BottomEnd).padding(end = horizontalInset)) {
            PrismPopupMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                items = options.map { option ->
                    PrismMenuItem(
                        label = labelFor(option),
                        selected = option == selected,
                        onClick = { onSelect(option) },
                    )
                },
            )
        }
    }
}

/**
 * Navigation / Action row (`ListItem.open` or clean action row).
 */
@Composable
fun PrismActionRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingText: String? = null,
    showChevron: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true,
    glyph: PrismGlyph? = null,
    iconGroup: PrefixIconGroup = PrefixIconGroup.System,
    onLongClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val density = LocalListTextDensity.current
    val horizontalInset = prismHorizontalInset()
    val minHeight = when {
        subtitle != null && density == ListTextDensity.Compact -> 58.dp
        subtitle != null -> 62.dp
        density == ListTextDensity.Compact -> 51.dp
        else -> 53.dp
    }
    val titleColor = when {
        !enabled -> colors.onSurfaceVariant.copy(alpha = 0.5f)
        destructive -> colors.destructiveRed
        else -> colors.onSurface
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .prismInkClickable(enabled = enabled, onLongClick = onLongClick, onClick = onClick)
            .padding(horizontal = horizontalInset, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (glyph != null) {
            PrefixIconBadge(glyph = glyph, group = iconGroup)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = if (density == ListTextDensity.Compact) typo.subheadline else typo.body,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = typo.footnote,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailingContent != null) {
            trailingContent()
        } else {
            if (!trailingText.isNullOrBlank()) {
                Text(
                    text = trailingText,
                    style = typo.subheadline.tabular(),
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showChevron) {
                PrismIcon(
                    glyph = PrismGlyph.ChevronRight,
                    contentDescription = null,
                    size = 16.dp,
                    tint = colors.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        }
    }
}

/**
 * Key-Value readout row (`ListTextScope.compact` aware, DESIGN.md Section 3.2 & 10.1).
 * Only enable [onCopyClick] on values a user actually pastes elsewhere (IP, MCC/MNC, ICCID, model).
 */
@Composable
fun PrismValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    monospaceValue: Boolean = false,
    valueColor: Color? = null,
    onCopyClick: (() -> Unit)? = null,
    trailingBadge: (@Composable () -> Unit)? = null,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val density = LocalListTextDensity.current
    val horizontalInset = prismHorizontalInset()
    val minHeight = if (density == ListTextDensity.Compact) 48.dp else 53.dp

    val rowModifier = if (onCopyClick != null) {
        modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .prismInkClickable(onClick = onCopyClick)
    } else {
        modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
    }

    Row(
        modifier = rowModifier.padding(horizontal = horizontalInset, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text(
            text = label,
            style = if (density == ListTextDensity.Compact) typo.subheadline else typo.body,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (trailingBadge != null) {
                trailingBadge()
            } else {
                val baseStyle = if (density == ListTextDensity.Compact) typo.subheadline else typo.body
                Text(
                    text = value.ifBlank { "-" },
                    style = if (monospaceValue) baseStyle.technicalMono() else baseStyle.tabular(),
                    color = valueColor ?: colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

enum class StatusTone {
    Success,
    Warning,
    Error,
    Primary,
    Neutral,
}

/**
 * Semantic status pill using StatusFills or StatusWashes (DESIGN.md Section 2.3).
 */
@Composable
fun PrismStatusPill(
    label: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
    solid: Boolean = false,
    compact: Boolean = false,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography

    val bgColor = when (tone) {
        StatusTone.Success -> if (solid) colors.successFill else colors.successContainer
        StatusTone.Warning -> if (solid) colors.warningFill else colors.warningContainer
        StatusTone.Error -> if (solid) colors.errorFill else colors.errorContainer
        StatusTone.Primary -> if (solid) colors.primary else colors.primary.copy(alpha = 0.14f)
        StatusTone.Neutral -> colors.inset
    }
    val fgColor = when (tone) {
        StatusTone.Success -> if (solid) colors.onSuccessFill else colors.success
        StatusTone.Warning -> if (solid) colors.onWarningFill else colors.warning
        StatusTone.Error -> if (solid) colors.onErrorFill else colors.error
        StatusTone.Primary -> if (solid) colors.onPrimary else colors.primary
        StatusTone.Neutral -> colors.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .clip(SuperellipseShape.Full)
            .background(bgColor)
            .padding(
                horizontal = if (compact) 8.dp else 11.dp,
                vertical = if (compact) 3.dp else 5.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = (if (compact) typo.caption2Emphasized else typo.footnoteEmphasized).tabular(),
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Full-capsule pill button with ElasticPress physics (DESIGN.md Section 6.1 & 9.1).
 * Icons inside filled buttons always use solid fill = true.
 */
@Composable
fun PrismPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: PrismGlyph? = null,
    enabled: Boolean = true,
    primary: Boolean = true,
    destructive: Boolean = false,
    height: Dp = 44.dp,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val bgColor = when {
        !enabled -> colors.inset
        destructive -> colors.destructiveRed
        primary -> colors.primary
        else -> colors.block
    }
    val fgColor = when {
        !enabled -> colors.onSurfaceVariant.copy(alpha = 0.55f)
        destructive -> Color.White
        primary -> colors.onPrimary
        else -> colors.onSurface
    }

    Row(
        modifier = modifier
            .height(height)
            .clip(SuperellipseShape.Full)
            .background(bgColor)
            .prismElasticClickable(enabled = enabled, pressedScale = 1.025f, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (glyph != null) {
            PrismIcon(
                glyph = glyph,
                contentDescription = null,
                size = 17.dp,
                tint = fgColor,
                filled = primary || destructive,
                cutoutColor = bgColor,
            )
            Spacer(modifier = Modifier.width(7.dp))
        }
        Text(
            text = label,
            style = typo.subheadlineEmphasized,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Page-level SegmentedControl (DESIGN.md Section 8.3).
 *
 * - Standard height: 44dp (4dp inset, 36dp solid primary sliding thumb)
 * - Compact height: 32dp (3dp inset, 26dp sliding thumb)
 * - Sliding spring thumb with subtle lift on press
 */
@Composable
fun <T> PrismSegmentedControl(
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    if (options.isEmpty()) return
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val reduced = LocalReducedMotion.current
    val trackHeight = if (compact) 34.dp else 44.dp
    val inset = if (compact) 3.dp else 4.dp
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val trackColor = if (PrismTheme.surfaceLevel == SurfaceLevel.Page) colors.card else colors.block

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(trackHeight)
            .clip(SuperellipseShape.Full)
            .background(trackColor)
            .padding(inset),
    ) {
        val segmentWidth = maxWidth / options.size
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = PrismMotion.lensSlide(reduced),
            label = "segmentedThumbOffset",
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .height(trackHeight - inset * 2)
                .clip(SuperellipseShape.Full)
                .background(colors.primary),
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEach { option ->
                val isSelected = option == selected
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                    animationSpec = PrismMotion.lensLift(reduced),
                    label = "segmentedTextColor",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(trackHeight - inset * 2)
                        .clip(SuperellipseShape.Full)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(option) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labelFor(option),
                        style = if (compact) typo.footnoteEmphasized else typo.subheadlineEmphasized,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Dashboard Card ConnectedButtonGroup (DESIGN.md Section 8.3).
 *
 * Outer corners match concentric card radius; inner corners are 10dp;
 * elastic press feedback without heavy ripples.
 */
data class ConnectedButtonItem(
    val label: String,
    val glyph: PrismGlyph? = null,
    val selected: Boolean = false,
    val enabled: Boolean = true,
    val badgeDot: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
fun PrismConnectedButtonGroup(
    items: List<ConnectedButtonItem>,
    modifier: Modifier = Modifier,
    outerCorner: Dp = AppCorner.Lg,
    innerCorner: Dp = 10.dp,
    height: Dp = 44.dp,
) {
    if (items.isEmpty()) return
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEachIndexed { index, item ->
            val isFirst = index == 0
            val isLast = index == items.lastIndex
            val shape = SuperellipseShape(
                topStart = if (isFirst) outerCorner else innerCorner,
                bottomStart = if (isFirst) outerCorner else innerCorner,
                topEnd = if (isLast) outerCorner else innerCorner,
                bottomEnd = if (isLast) outerCorner else innerCorner,
            )
            val bg = when {
                !item.enabled -> colors.block.copy(alpha = 0.55f)
                item.selected -> colors.primary
                else -> colors.block
            }
            val fg = when {
                !item.enabled -> colors.onSurfaceVariant.copy(alpha = 0.45f)
                item.selected -> colors.onPrimary
                else -> colors.onSurface
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(height)
                    .clip(shape)
                    .background(bg)
                    .prismElasticClickable(enabled = item.enabled, pressedScale = 1.03f, onClick = item.onClick)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (item.glyph != null) {
                    Box {
                        PrismIcon(
                            glyph = item.glyph,
                            contentDescription = null,
                            size = 16.dp,
                            tint = fg,
                            filled = item.selected,
                            cutoutColor = bg,
                        )
                        if (item.badgeDot) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                                    .size(6.dp)
                                    .clip(SuperellipseShape.Full)
                                    .background(colors.successFill)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Text(
                    text = item.label,
                    style = typo.footnoteEmphasized,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Semantic wash banner (DESIGN.md Section 2.3): uses StatusWashes (never saturated fills for backgrounds).
 */
@Composable
fun PrismBanner(
    title: String,
    body: String,
    tone: StatusTone,
    glyph: PrismGlyph,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val horizontalMargin = prismHorizontalInset()
    val containerColor = when (tone) {
        StatusTone.Success -> colors.successContainer
        StatusTone.Warning -> colors.warningContainer
        StatusTone.Error -> colors.errorContainer
        StatusTone.Primary -> colors.primary.copy(alpha = 0.12f)
        StatusTone.Neutral -> colors.card
    }
    val accentColor = when (tone) {
        StatusTone.Success -> colors.success
        StatusTone.Warning -> colors.warning
        StatusTone.Error -> colors.error
        StatusTone.Primary -> colors.primary
        StatusTone.Neutral -> colors.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalMargin)
            .clip(SuperellipseShape.Xl)
            .background(containerColor)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PrismIcon(
            glyph = glyph,
            contentDescription = null,
            size = 22.dp,
            tint = accentColor,
            filled = true,
            cutoutColor = containerColor,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = typo.subheadlineEmphasized,
                color = colors.onSurface,
            )
            Text(
                text = body,
                style = typo.footnote,
                color = colors.onSurfaceVariant,
            )
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            PrismPillButton(
                label = actionLabel,
                onClick = onAction,
                primary = tone != StatusTone.Error,
                destructive = tone == StatusTone.Error,
                height = 36.dp,
            )
        }
    }
}

/**
 * Capsule search bar (DESIGN.md Section 4.5 & 7.3).
 * No idle border; focus ring only when focused; no character counter; autocorrect disabled.
 */
@Composable
fun PrismSearchCapsule(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    trailingBadge: String? = null,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = SuperellipseShape.Full
    val fill = colors.floating

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(fill)
            .then(
                if (focused) Modifier.border(1.5.dp, colors.primary, shape) else Modifier
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PrismIcon(
            glyph = PrismGlyph.Search,
            contentDescription = null,
            size = 18.dp,
            tint = if (focused) colors.primary else colors.onSurfaceVariant,
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = typo.subheadline,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = typo.subheadline.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                interactionSource = interactionSource,
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Search,
                ),
                keyboardActions = KeyboardActions.Default,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!trailingBadge.isNullOrBlank()) {
            Text(
                text = trailingBadge,
                style = typo.caption2Emphasized.tabular(),
                color = colors.onSurfaceVariant,
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(SuperellipseShape.Full)
                    .background(colors.inset)
                    .prismElasticClickable { onQueryChange("") },
                contentAlignment = Alignment.Center,
            ) {
                PrismIcon(
                    glyph = PrismGlyph.Close,
                    contentDescription = "Clear",
                    size = 14.dp,
                    tint = colors.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Procedural Empty State illustration (`NullStatus`, DESIGN.md Section 6.2).
 *
 * Zero bitmap resources: renders an organic cookie/superellipse 15% wash backdrop,
 * geometric constellation accents, spring entrance, solid functional glyph,
 * title, subtitle, and optional pill CTA button.
 */
@Composable
fun NullStatus(
    glyph: PrismGlyph,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    isError: Boolean = false,
    compact: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    variantSeed: Int = 0,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val reduced = LocalReducedMotion.current
    val accent = if (isError) colors.error else colors.primary

    var entered by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { entered = true }

    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.78f,
        animationSpec = PrismMotion.heroMorph(reduced),
        label = "nullStatusScale",
    )
    val rotation by animateFloatAsState(
        targetValue = if (entered) 0f else -18f,
        animationSpec = PrismMotion.heroMorph(reduced),
        label = "nullStatusRot",
    )

    val graphicSize = if (compact) 72.dp else 104.dp
    val lobes = when (Math.floorMod(variantSeed, 3)) {
        0 -> 9
        1 -> 12
        else -> 6
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = if (compact) 20.dp else 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(graphicSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .size(graphicSize)
                    .graphicsLayer { rotationZ = rotation }
            ) {
                val cookie = buildCookiePath(
                    width = size.width * 0.78f,
                    height = size.height * 0.78f,
                    lobes = lobes,
                    amplitude = OrganicCookieShape.defaultAmplitude(lobes),
                )
                drawContext.canvas.save()
                drawContext.canvas.translate(size.width * 0.11f, size.height * 0.11f)
                drawPath(cookie, color = accent.copy(alpha = 0.15f))
                drawContext.canvas.restore()

                // Constellation dots orbiting the organic shape
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val orbit = size.minDimension * 0.45f
                val dots = listOf(
                    Triple(-38.0, 3.2f, 0.40f),
                    Triple(24.0, 2.2f, 0.28f),
                    Triple(142.0, 2.8f, 0.34f),
                    Triple(215.0, 1.9f, 0.24f),
                )
                dots.forEach { (deg, rDp, alpha) ->
                    val rad = (deg + variantSeed * 25.0) * PI / 180.0
                    drawCircle(
                        color = accent.copy(alpha = alpha),
                        radius = rDp.dp.toPx(),
                        center = Offset(
                            cx + (orbit * cos(rad)).toFloat(),
                            cy + (orbit * sin(rad)).toFloat(),
                        ),
                    )
                }
            }

            PrismIcon(
                glyph = glyph,
                contentDescription = null,
                size = if (compact) 28.dp else 36.dp,
                tint = accent,
                filled = true,
                cutoutColor = PrismTheme.currentSurfaceColor(),
            )
        }

        Text(
            text = title,
            style = if (compact) typo.subheadlineEmphasized else typo.headline,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )

        if (!description.isNullOrBlank()) {
            Text(
                text = description,
                style = typo.footnote,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            PrismPillButton(
                label = actionLabel,
                onClick = onAction,
                primary = !isError,
                destructive = isError,
                height = 42.dp,
            )
        }
    }
}
