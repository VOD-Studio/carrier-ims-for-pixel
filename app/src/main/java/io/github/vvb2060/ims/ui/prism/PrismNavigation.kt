package io.github.vvb2060.ims.ui.prism

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.vvb2060.ims.ui.theme.LocalReducedMotion
import io.github.vvb2060.ims.ui.theme.PrismTheme
import io.github.vvb2060.ims.ui.theme.SurfaceLevel

@Immutable
data class PrismNavDestination<T>(
    val key: T,
    val label: String,
    val glyph: PrismGlyph,
    val badgeDot: Boolean = false,
)

@Immutable
data class PrismBarAction(
    val glyph: PrismGlyph,
    val contentDescription: String,
    val enabled: Boolean = true,
    val badgeDot: Boolean = false,
    val badgeColor: Color? = null,
    val onClick: () -> Unit,
)

/**
 * Unified Prism Top Bar (DESIGN.md Section 3.2 & 7.3).
 *
 * - Root screen: Leading [pageTitle] (24sp Bold), no back button.
 * - Secondary push screen: Leading Back pill + [headline] (17sp SemiBold).
 * - Zero FAB policy: All primary/secondary actions sit in fused 44dp [TonalButtonGroup]
 *   with standalone overflow pill when present.
 */
@Composable
fun PrismTopBar(
    title: String,
    modifier: Modifier = Modifier,
    isRootPage: Boolean = true,
    subtitleBadge: String? = null,
    onBack: (() -> Unit)? = null,
    groupedActions: List<PrismBarAction> = emptyList(),
    standaloneAction: PrismBarAction? = null,
    overflowContent: (@Composable () -> Unit)? = null,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!isRootPage && onBack != null) {
            PrismFloatingIconPill(
                action = PrismBarAction(
                    glyph = PrismGlyph.Back,
                    contentDescription = "Back",
                    onClick = onBack,
                )
            )
        }

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = if (isRootPage) typo.pageTitle else typo.headline,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitleBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(SuperellipseShape.Full)
                        .background(colors.inset)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = subtitleBadge,
                        style = typo.caption2Emphasized.tabular(),
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }

        if (groupedActions.isNotEmpty()) {
            PrismTonalButtonGroup(actions = groupedActions)
        }

        if (standaloneAction != null) {
            Box {
                PrismFloatingIconPill(action = standaloneAction)
                overflowContent?.invoke()
            }
        }
    }
}

/**
 * Fused 44dp pill container merging up to 2 adjacent top-bar actions (DESIGN.md Section 7.3).
 */
@Composable
fun PrismTonalButtonGroup(
    actions: List<PrismBarAction>,
    modifier: Modifier = Modifier,
) {
    val colors = PrismTheme.colors
    val shape = SuperellipseShape.Full
    Row(
        modifier = modifier
            .height(44.dp)
            .prismShadow(PrismShadowPreset.LiftedLens, AppCorner.Full, colors.isDark, colors.floating)
            .clip(shape)
            .prismFloatingBackdrop(shape = shape, baseColor = colors.floating)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        actions.forEach { action ->
            PrismBarIconCell(action = action)
        }
    }
}

@Composable
fun PrismFloatingIconPill(
    action: PrismBarAction,
    modifier: Modifier = Modifier,
) {
    val colors = PrismTheme.colors
    val shape = SuperellipseShape.Full
    Box(
        modifier = modifier
            .size(44.dp)
            .prismShadow(PrismShadowPreset.LiftedLens, AppCorner.Full, colors.isDark, colors.floating)
            .clip(shape)
            .prismFloatingBackdrop(shape = shape, baseColor = colors.floating),
        contentAlignment = Alignment.Center,
    ) {
        PrismBarIconCell(action = action)
    }
}

@Composable
private fun PrismBarIconCell(action: PrismBarAction) {
    val colors = PrismTheme.colors
    val tint = if (action.enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.4f)
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(SuperellipseShape.Full)
            .prismElasticClickable(enabled = action.enabled, pressedScale = 1.06f, onClick = action.onClick),
        contentAlignment = Alignment.Center,
    ) {
        PrismIcon(
            glyph = action.glyph,
            contentDescription = action.contentDescription,
            size = 20.dp,
            tint = tint,
            filled = false,
            cutoutColor = colors.floating,
        )
        if (action.badgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .size(7.dp)
                    .clip(SuperellipseShape.Full)
                    .background(action.badgeColor ?: colors.successFill)
            )
        }
    }
}

/**
 * Floating Capsule NavigationDock for mobile screens (<= 600dp).
 *
 * Exact DESIGN.md Section 7.3 metrics:
 * - Height: 62dp full superellipse capsule
 * - Outer margin: 21dp horizontal & bottom above navigation bar inset
 * - Inner item height: 54dp (4dp inset), width: 86dp fixed for 2-3 tabs
 * - Glyph: 18dp SOLID (fill = true per iOS Tab Bar rule), Label: 10dp Medium
 * - Active pill: neutral floating.next surface + primary tint on glyph & label
 */
@Composable
fun <T> PrismFloatingDock(
    destinations: List<PrismNavDestination<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val reduced = LocalReducedMotion.current
    val selectedIndex = destinations.indexOfFirst { it.key == selected }.coerceAtLeast(0)
    val activePillBg = if (colors.isDark) colors.inset else colors.block

    val itemWidth: Dp = 86.dp
    val dockPadding: Dp = 4.dp
    val dockWidth: Dp = (itemWidth * destinations.size) + (dockPadding * 2)
    val capsuleShape = SuperellipseShape.Full

    val indicatorOffset by animateDpAsState(
        targetValue = itemWidth * selectedIndex,
        animationSpec = PrismMotion.lensSlide(reduced),
        label = "dockIndicatorOffset",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 21.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(dockWidth)
                .height(62.dp)
                .prismShadow(PrismShadowPreset.Menu, AppCorner.Full, colors.isDark, colors.floating)
                .clip(capsuleShape)
                .prismFloatingBackdrop(shape = capsuleShape, baseColor = colors.floating)
                .padding(dockPadding),
        ) {
            // Sliding neutral active capsule behind selected item
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(itemWidth)
                    .height(54.dp)
                    .clip(SuperellipseShape.Full)
                    .background(activePillBg),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { dest ->
                    val isSelected = dest.key == selected
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val itemScale by animateFloatAsState(
                        targetValue = if (pressed && !reduced) 1.07f else 1f,
                        animationSpec = PrismMotion.lensLift(reduced),
                        label = "dockItemScale",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) colors.primary else colors.onSurfaceVariant,
                        animationSpec = PrismMotion.lensLift(reduced),
                        label = "dockContentColor",
                    )

                    Box(
                        modifier = Modifier
                            .width(itemWidth)
                            .height(54.dp)
                            .graphicsLayer {
                                scaleX = itemScale
                                scaleY = itemScale
                            }
                            .clip(SuperellipseShape.Full)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onSelect(dest.key) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box {
                                PrismIcon(
                                    glyph = dest.glyph,
                                    contentDescription = dest.label,
                                    size = 18.dp,
                                    tint = contentColor,
                                    filled = true, // All Dock icons solid per Section 6.1 iOS Tab Bar rule
                                    cutoutColor = if (isSelected) activePillBg else colors.floating,
                                )
                                if (dest.badgeDot) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 3.dp, y = (-2).dp)
                                            .size(6.dp)
                                            .clip(SuperellipseShape.Full)
                                            .background(colors.successFill)
                                    )
                                }
                            }
                            Text(
                                text = dest.label,
                                style = typo.dockLabel,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Wide-screen / Landscape / Foldable left rail (> 600dp) matching DESIGN.md Section 7.1 & 7.3.
 * Uses Chrome surface + 14% hairline divider + vertical primary bar on selected item.
 */
@Composable
fun <T> PrismNavigationSidebar(
    destinations: List<PrismNavDestination<T>>,
    selected: T,
    expanded: Boolean,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val railWidth = if (expanded) 188.dp else 76.dp

    Row(
        modifier = modifier
            .fillMaxHeight()
            .width(railWidth)
            .background(colors.chrome)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 10.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            destinations.forEach { dest ->
                val isSelected = dest.key == selected
                val bgColor = if (isSelected) colors.surfaceFor(SurfaceLevel.Card) else Color.Transparent
                val itemShape = SuperellipseShape.Md

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(itemShape)
                        .background(bgColor)
                        .prismInkClickable { onSelect(dest.key) }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center,
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(20.dp)
                                .clip(SuperellipseShape.Full)
                                .background(colors.primary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Box {
                        PrismIcon(
                            glyph = dest.glyph,
                            contentDescription = dest.label,
                            size = 20.dp,
                            tint = if (isSelected) colors.primary else colors.onSurfaceVariant,
                            filled = isSelected,
                            cutoutColor = if (isSelected) bgColor else colors.chrome,
                        )
                        if (dest.badgeDot) {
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
                    if (expanded) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = dest.label,
                            style = if (isSelected) typo.subheadlineEmphasized else typo.subheadline,
                            color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Single allowed window chrome hairline divider (14% onSurface)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(0.5.dp)
                .background(colors.divider)
        )
    }
}

/**
 * Responsive screen breakpoint helper (DESIGN.md Section 7.1).
 */
@Composable
fun ResponsivePrismScaffold(
    destinations: List<PrismNavDestination<Int>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    topBar: @Composable () -> Unit,
    content: @Composable (bottomContentPadding: Dp) -> Unit,
) {
    val colors = PrismTheme.colors
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .background(colors.page)
    ) {
        val isWide = maxWidth > 600.dp
        val isDesktop = maxWidth > 840.dp

        if (isWide) {
            Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                PrismNavigationSidebar(
                    destinations = destinations,
                    selected = selectedIndex,
                    expanded = isDesktop,
                    onSelect = onSelect,
                )
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    topBar()
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        content(24.dp + navBarBottom)
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                Column(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                    topBar()
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        content(108.dp + navBarBottom) // Clearance for floating 62dp NavigationDock + system nav bar
                    }
                }
                PrismFloatingDock(
                    destinations = destinations,
                    selected = selectedIndex,
                    onSelect = onSelect,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
