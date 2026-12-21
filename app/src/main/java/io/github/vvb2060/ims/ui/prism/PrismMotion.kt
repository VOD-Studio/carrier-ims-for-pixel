package io.github.vvb2060.ims.ui.prism

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import io.github.vvb2060.ims.ui.theme.LocalReducedMotion
import io.github.vvb2060.ims.ui.theme.PrismTheme

/**
 * Spring physics presets calibrated to DESIGN.md Section 9.2.
 * All specs degrade instantaneously to snap() when Reduced Motion is active.
 */
object PrismMotion {
    fun <T> pagePush(reduced: Boolean): AnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 1.0f, stiffness = 438f)

    fun <T> alertEnter(reduced: Boolean): AnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 1.0f, stiffness = 522.35f)

    fun <T> menuExpand(reduced: Boolean): AnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 0.754f, stiffness = 400f)

    fun <T> menuCollapse(reduced: Boolean): AnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 0.80f, stiffness = 165f)

    fun <T> lensLift(reduced: Boolean): AnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 0.98f, stiffness = 600f)

    fun <T> lensSlide(reduced: Boolean): AnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 0.85f, stiffness = 240.25f)

    fun <T> groupExpand(reduced: Boolean): AnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 1.0f, stiffness = 631.65f)

    fun <T> hoverSlide(reduced: Boolean): AnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 0.95f, stiffness = 2350f)

    fun <T> heroMorph(reduced: Boolean): AnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 0.68f, stiffness = 280f)
}

/**
 * PressLook.ink for content surfaces (cards, list rows, backup rows, log rows).
 * Strictly applies onSurface @ 10% press wash with ZERO scaling (DESIGN.md Section 9.1).
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.prismInkClickable(
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val overlayColor = PrismTheme.colors.onSurface
    val reduced = LocalReducedMotion.current
    val overlayAlpha by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.10f else 0f,
        animationSpec = PrismMotion.lensLift(reduced),
        label = "inkPressAlpha",
    )

    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick,
            onLongClick = onLongClick,
        )
    } else {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
    }

    this
        .then(clickModifier)
        .drawWithContent {
            drawContent()
            if (overlayAlpha > 0.002f) {
                drawRect(color = overlayColor.copy(alpha = overlayAlpha))
            }
        }
}

/**
 * ElasticPress for control floating surfaces (top bar buttons, floating dock,
 * pills, connected buttons, dialog actions). Uses spring expansion without Material ripple.
 */
fun Modifier.prismElasticClickable(
    enabled: Boolean = true,
    pressedScale: Float = 1.035f,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reduced = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduced) pressedScale else 1f,
        animationSpec = PrismMotion.lensLift(reduced),
        label = "elasticPressScale",
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
}

/**
 * Optional translucent surface fill simulating Liquid Glass when enabled in Appearance settings
 * (DESIGN.md Section 5.2). Falls back cleanly to crisp opaque floating surface when set to NONE.
 */
@Composable
fun Modifier.prismFloatingBackdrop(
    shape: Shape,
    baseColor: Color = PrismTheme.colors.floating,
    strong: Boolean = false,
): Modifier {
    val glass = PrismTheme.appearance.liquidGlass
    val isDark = PrismTheme.colors.isDark
    val effectiveColor = when (glass) {
        io.github.vvb2060.ims.ui.theme.LiquidGlassLevel.NONE -> baseColor
        io.github.vvb2060.ims.ui.theme.LiquidGlassLevel.STANDARD -> {
            val alpha = when {
                strong && !isDark -> 0.88f
                strong && isDark -> 0.86f
                !isDark -> 0.80f
                else -> 0.82f
            }
            baseColor.copy(alpha = alpha)
        }

        io.github.vvb2060.ims.ui.theme.LiquidGlassLevel.ULTRA -> {
            val alpha = when {
                strong && !isDark -> 0.78f
                strong && isDark -> 0.76f
                !isDark -> 0.68f
                else -> 0.72f
            }
            baseColor.copy(alpha = alpha)
        }
    }
    val specularTop = if (glass != io.github.vvb2060.ims.ui.theme.LiquidGlassLevel.NONE) {
        Color.White.copy(alpha = if (isDark) 0.14f else 0.55f)
    } else {
        Color.Transparent
    }
    return this
        .background(effectiveColor, shape)
        .drawWithContent {
            drawContent()
            if (specularTop.alpha > 0f) {
                // Subtle top specular highlight rim per DESIGN.md Section 5.2
                drawLine(
                    color = specularTop,
                    start = androidx.compose.ui.geometry.Offset(size.width * 0.14f, 1f),
                    end = androidx.compose.ui.geometry.Offset(size.width * 0.86f, 1f),
                    strokeWidth = 1.5f,
                )
            }
        }
}
