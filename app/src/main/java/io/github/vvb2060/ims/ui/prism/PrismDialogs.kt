package io.github.vvb2060.ims.ui.prism

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.DropdownMenu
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.vvb2060.ims.ui.theme.ElevatedSheetScope
import io.github.vvb2060.ims.ui.theme.LocalReducedMotion
import io.github.vvb2060.ims.ui.theme.PrismTheme
import io.github.vvb2060.ims.ui.theme.SurfaceLevel
import io.github.vvb2060.ims.ui.theme.SurfaceScope

/**
 * Prism Popup Menu (DESIGN.md Section 5.2 & 8.4).
 * Floating superellipse (16dp), trailing Check for selected item, danger items in error color.
 */
data class PrismMenuItem(
    val label: String,
    val glyph: PrismGlyph? = null,
    val selected: Boolean = false,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val dividerBefore: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
fun PrismPopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<PrismMenuItem>,
    modifier: Modifier = Modifier,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.widthIn(min = 196.dp, max = 280.dp),
        shape = SuperellipseShape.Md,
        containerColor = colors.floating,
        tonalElevation = 0.dp,
        shadowElevation = 10.dp,
    ) {
        items.forEach { item ->
            if (item.dividerBefore) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .height(0.5.dp)
                        .background(colors.divider)
                )
            }
            val fg = when {
                !item.enabled -> colors.onSurfaceVariant.copy(alpha = 0.45f)
                item.destructive -> colors.error
                else -> colors.onSurface
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .prismInkClickable(enabled = item.enabled) {
                        onDismissRequest()
                        item.onClick()
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (item.glyph != null) {
                    PrismIcon(
                        glyph = item.glyph,
                        contentDescription = null,
                        size = 18.dp,
                        tint = fg,
                        cutoutColor = colors.floating,
                    )
                }
                Text(
                    text = item.label,
                    style = typo.subheadline,
                    color = fg,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.selected) {
                    PrismIcon(
                        glyph = PrismGlyph.Check,
                        contentDescription = null,
                        size = 16.dp,
                        tint = colors.primary,
                    )
                }
            }
        }
    }
}

/**
 * Prism AlertDialog aligned to iOS 27 UIAlertController (DESIGN.md Section 8.4 & 9.2):
 * - Width: 320dp, Corner: 34dp superellipse
 * - Body padding: 30dp horizontal, 22dp top
 * - Full-pill 48dp buttons (16dp outer margin, 8dp gap), Cancel left / Primary right
 * - Destructive confirm uses iOS 27 systemRed
 * - Entrance spring scale 1.2 -> 1.0 + fade; darkens scrim only (never blurs)
 */
@Composable
fun PrismAlertDialog(
    title: String,
    onDismissRequest: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String? = null,
    onDismissAction: (() -> Unit)? = null,
    confirmDestructive: Boolean = false,
    confirmEnabled: Boolean = true,
    dismissEnabled: Boolean = true,
    bodyText: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val reduced = LocalReducedMotion.current

    var visible by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { visible = true }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 1.16f,
        animationSpec = PrismMotion.alertEnter(reduced),
        label = "alertScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = PrismMotion.alertEnter(reduced),
        label = "alertAlpha",
    )

    Dialog(
        onDismissRequest = { if (dismissEnabled) onDismissRequest() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = dismissEnabled,
            dismissOnClickOutside = dismissEnabled,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.alertScrim.copy(alpha = colors.alertScrim.alpha * alpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = dismissEnabled,
                    onClick = onDismissRequest,
                ),
            contentAlignment = Alignment.Center,
        ) {
            val alertShape = SuperellipseShape.Alert
            SurfaceScope(level = if (colors.isDark) SurfaceLevel.Block else SurfaceLevel.Card) {
                Column(
                    modifier = Modifier
                        .width(320.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                        }
                        .prismShadow(PrismShadowPreset.Menu, AppCorner.Alert, colors.isDark, colors.floating)
                        .clip(alertShape)
                        .prismFloatingBackdrop(shape = alertShape, baseColor = colors.floating, strong = true)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}, // absorb clicks inside dialog
                        ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 30.dp, end = 30.dp, top = 24.dp, bottom = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = title,
                            style = typo.headline,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        if (!bodyText.isNullOrBlank()) {
                            Text(
                                text = bodyText,
                                style = typo.subheadline,
                                color = colors.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (content != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            content()
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!dismissText.isNullOrBlank()) {
                            PrismPillButton(
                                label = dismissText,
                                onClick = { (onDismissAction ?: onDismissRequest)() },
                                primary = false,
                                enabled = dismissEnabled,
                                height = 48.dp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        PrismPillButton(
                            label = confirmText,
                            onClick = onConfirm,
                            primary = !confirmDestructive,
                            destructive = confirmDestructive,
                            enabled = confirmEnabled,
                            height = 48.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Prism Bottom Sheet (DESIGN.md Section 2.1, 3.2 & 8.4):
 * - 28dp top superellipse corners
 * - ElevatedSheetScope: dark mode shifts every surface level up by 1 (page->card, card->block)
 * - Centered headline title
 * - 32% non-blurred modal scrim
 */
@Composable
fun PrismBottomSheet(
    title: String,
    onDismissRequest: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val reduced = LocalReducedMotion.current

    var visible by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { visible = true }

    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = PrismMotion.pagePush(reduced),
        label = "sheetSlide",
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.modalScrim.copy(alpha = colors.modalScrim.alpha * progress))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            ElevatedSheetScope {
                val sheetSurface = PrismTheme.currentSurfaceColor()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .graphicsLayer {
                            translationY = (1f - progress) * 260f
                        }
                        .clip(SuperellipseShape.BottomSheet)
                        .background(sheetSurface)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .imePadding()
                        .padding(bottom = 16.dp),
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 4.dp)
                                .clip(SuperellipseShape.Full)
                                .background(colors.onSurface.copy(alpha = 0.22f))
                        )
                    }

                    // Centered headline title per Section 3.2
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = title,
                            style = typo.headline,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.Center),
                        )
                        Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                            if (trailingAction != null) {
                                trailingAction()
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(SuperellipseShape.Full)
                                        .background(PrismTheme.raisedSurfaceColor())
                                        .prismElasticClickable(onClick = onDismissRequest),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    PrismIcon(
                                        glyph = PrismGlyph.Close,
                                        contentDescription = "Close",
                                        size = 15.dp,
                                        tint = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    content()
                }
            }
        }
    }
}
