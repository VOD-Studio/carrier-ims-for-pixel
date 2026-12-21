package io.github.vvb2060.ims.ui.prism

import android.graphics.Paint as AndroidPaint
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Corner radius token scale (DESIGN.md Section 4.2).
 * Chosen by shortest side rather than a single global constant.
 */
object AppCorner {
    val None: Dp = 0.dp
    val Xs: Dp = 4.dp
    val Sm: Dp = 8.dp
    val Md: Dp = 16.dp
    val Lg: Dp = 20.dp
    val Xl: Dp = 24.dp
    val ListGroup: Dp = 26.dp
    val Xxl: Dp = 28.dp
    val Alert: Dp = 34.dp
    val Full: Dp = 1000.dp

    private val orderedScale = listOf(Xs, Sm, Md, Lg, Xl, ListGroup, Xxl, Alert)

    /** Snaps a dynamic container to the largest token <= shortestSide / 3. */
    fun fit(shortestSide: Dp): Dp {
        val cap = shortestSide / 3f
        return orderedScale.lastOrNull { it <= cap } ?: Xs
    }

    /** Concentric radius derivation rule: outer = inner + inset. */
    fun concentric(outer: Dp, inset: Dp): Dp = (outer - inset).coerceAtLeast(Xs)
}

/**
 * Dashboard large-card radii (DESIGN.md Section 4.2).
 */
object DashboardCorner {
    val DesktopCard: Dp = 32.dp
    val MobileCard: Dp = 34.dp
    val MobileInsetBlock: Dp = 22.dp
    val DesktopInsetBlock: Dp = 20.dp
    val InsetTab: Dp = 16.dp
    val IconBadge: Dp = 14.dp
    val TableRow: Dp = 12.dp
}

/**
 * Continuous-curvature Rounded Superellipse shape (Squircle, Apple iOS 27 continuous corners).
 *
 * Replaces circular-arc RoundedRectangleShape / StadiumBorder across the entire app
 * (DESIGN.md Section 4.1). Smoothly degenerates to a true circle on squares with large radii.
 */
@Immutable
data class SuperellipseShape(
    val topStart: Dp,
    val topEnd: Dp = topStart,
    val bottomEnd: Dp = topStart,
    val bottomStart: Dp = topStart,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val tl = with(density) { (if (layoutDirection == LayoutDirection.Ltr) topStart else topEnd).toPx() }
        val tr = with(density) { (if (layoutDirection == LayoutDirection.Ltr) topEnd else topStart).toPx() }
        val br = with(density) { (if (layoutDirection == LayoutDirection.Ltr) bottomEnd else bottomStart).toPx() }
        val bl = with(density) { (if (layoutDirection == LayoutDirection.Ltr) bottomStart else bottomEnd).toPx() }
        return Outline.Generic(buildSuperellipsePath(size.width, size.height, tl, tr, br, bl))
    }

    companion object {
        val Full = SuperellipseShape(AppCorner.Full)
        val Xs = SuperellipseShape(AppCorner.Xs)
        val Sm = SuperellipseShape(AppCorner.Sm)
        val Md = SuperellipseShape(AppCorner.Md)
        val Lg = SuperellipseShape(AppCorner.Lg)
        val Xl = SuperellipseShape(AppCorner.Xl)
        val ListGroup = SuperellipseShape(AppCorner.ListGroup)
        val Xxl = SuperellipseShape(AppCorner.Xxl)
        val Alert = SuperellipseShape(AppCorner.Alert)
        val DashboardMobile = SuperellipseShape(DashboardCorner.MobileCard)
        val DashboardInset = SuperellipseShape(DashboardCorner.MobileInsetBlock)
        val IconBadge = SuperellipseShape(DashboardCorner.IconBadge)
        val TableRow = SuperellipseShape(DashboardCorner.TableRow)
        val BottomSheet = SuperellipseShape(
            topStart = AppCorner.Xxl,
            topEnd = AppCorner.Xxl,
            bottomEnd = AppCorner.None,
            bottomStart = AppCorner.None,
        )
    }
}

/**
 * Builds a G2-continuous rounded superellipse path using Apple's continuous corner cubic control
 * geometry (smoothness factor ~0.6, tangent lead p = 1.286x corner radius clamped by edge midpoint).
 */
fun buildSuperellipsePath(
    w: Float,
    h: Float,
    topLeft: Float,
    topRight: Float,
    bottomRight: Float,
    bottomLeft: Float,
): Path {
    val path = Path()
    if (w <= 0f || h <= 0f) return path

    val halfW = w * 0.5f
    val halfH = h * 0.5f
    val minHalf = min(halfW, halfH)

    val rTL = topLeft.coerceIn(0f, minHalf)
    val rTR = topRight.coerceIn(0f, minHalf)
    val rBR = bottomRight.coerceIn(0f, minHalf)
    val rBL = bottomLeft.coerceIn(0f, minHalf)

    // For full capsule/circle radii where radius hits half the shortest side,
    // blend smoothly toward circle kappa (0.55228475) to avoid pinch artifacts on perfect circles.
    fun cornerMetrics(r: Float, availX: Float, availY: Float): CornerMetrics {
        if (r <= 0.01f) return CornerMetrics(0f, 0f, 0f, 0f)
        val ratio = (r / minHalf).coerceIn(0f, 1f)
        // Smoothness lead smoothly reduces to 1.0 as radius approaches a true semicircle/circle
        val smooth = (1f - ((ratio - 0.72f) / 0.28f).coerceIn(0f, 1f)) * 0.28f
        val leadX = min(r * (1f + smooth), availX)
        val leadY = min(r * (1f + smooth), availY)
        // Cubic handle ratios tuned for Apple continuous curvature
        val handleNear = 0.4477f - smooth * 0.22f
        return CornerMetrics(leadX, leadY, r * handleNear, r * handleNear)
    }

    val tl = cornerMetrics(rTL, halfW, halfH)
    val tr = cornerMetrics(rTR, halfW, halfH)
    val br = cornerMetrics(rBR, halfW, halfH)
    val bl = cornerMetrics(rBL, halfW, halfH)

    // Start on top edge after top-left lead
    path.moveTo(tl.leadX, 0f)

    // Top edge -> Top-Right corner
    path.lineTo(w - tr.leadX, 0f)
    if (rTR > 0.01f) {
        path.cubicTo(
            w - tr.ctrlX, 0f,
            w, tr.ctrlY,
            w, tr.leadY,
        )
    }

    // Right edge -> Bottom-Right corner
    path.lineTo(w, h - br.leadY)
    if (rBR > 0.01f) {
        path.cubicTo(
            w, h - br.ctrlY,
            w - br.ctrlX, h,
            w - br.leadX, h,
        )
    }

    // Bottom edge -> Bottom-Left corner
    path.lineTo(bl.leadX, h)
    if (rBL > 0.01f) {
        path.cubicTo(
            bl.ctrlX, h,
            0f, h - bl.ctrlY,
            0f, h - bl.leadY,
        )
    }

    // Left edge -> Top-Left corner
    path.lineTo(0f, tl.leadY)
    if (rTL > 0.01f) {
        path.cubicTo(
            0f, tl.ctrlY,
            tl.ctrlX, 0f,
            tl.leadX, 0f,
        )
    }

    path.close()
    return path
}

private data class CornerMetrics(
    val leadX: Float,
    val leadY: Float,
    val ctrlX: Float,
    val ctrlY: Float,
)

/**
 * M3 Expressive organic scalloped cookie shape (DESIGN.md Section 4.3).
 *
 * Supports continuous morph from exact circle (morph = 0f) to N-lobed cookie (morph = 1f)
 * for cookie6Sided, cookie9Sided, and cookie12Sided.
 */
@Immutable
data class OrganicCookieShape(
    val lobes: Int,
    val morph: Float = 1f,
    val amplitude: Float = defaultAmplitude(lobes),
    val rotationDegrees: Float = 0f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        return Outline.Generic(
            buildCookiePath(
                width = size.width,
                height = size.height,
                lobes = lobes,
                amplitude = amplitude * morph.coerceIn(0f, 1f),
                rotationRad = rotationDegrees * (PI / 180.0),
            )
        )
    }

    companion object {
        fun defaultAmplitude(lobes: Int): Float = when {
            lobes <= 6 -> 0.095f
            lobes <= 9 -> 0.072f
            else -> 0.056f
        }
    }
}

fun buildCookiePath(
    width: Float,
    height: Float,
    lobes: Int,
    amplitude: Float,
    rotationRad: Double = 0.0,
): Path {
    val path = Path()
    val cx = width * 0.5f
    val cy = height * 0.5f
    val maxR = min(cx, cy)
    val baseR = maxR / (1f + amplitude)
    val steps = (lobes * 14).coerceAtLeast(72)

    for (i in 0..steps) {
        val theta = (i.toDouble() / steps.toDouble()) * 2.0 * PI
        val r = baseR * (1.0 + amplitude * cos(lobes * theta))
        val angle = theta + rotationRad
        val x = cx + (r * cos(angle)).toFloat()
        val y = cy + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * Restrained analytical shadows from DESIGN.md Section 4.4.
 * Applied ONLY to Dashboard cards and Floating surfaces (Dock, PopupMenu, AlertDialog).
 * Never applied to scrollable grouped list cards or regular list rows.
 */
enum class PrismShadowPreset {
    DashboardE1,
    DashboardE2,
    Menu,
    LiftedLens,
}

fun Modifier.prismShadow(
    preset: PrismShadowPreset,
    cornerRadius: Dp,
    isDark: Boolean,
    surfaceColor: Color = Color.Transparent,
): Modifier = drawBehind {
    val layers = when (preset) {
        PrismShadowPreset.DashboardE1 -> if (!isDark) {
            listOf(
                ShadowLayer(0.5.dp, 2.dp, 0.dp, 0.05f),
                ShadowLayer(2.dp, 6.dp, 0.dp, 0.04f),
                ShadowLayer(10.dp, 24.dp, (-4).dp, 0.08f),
            )
        } else {
            listOf(
                ShadowLayer(1.dp, 3.dp, 0.dp, 0.42f),
                ShadowLayer(10.dp, 24.dp, (-4).dp, 0.48f),
            )
        }

        PrismShadowPreset.DashboardE2 -> if (!isDark) {
            listOf(
                ShadowLayer(1.dp, 3.dp, 0.dp, 0.06f),
                ShadowLayer(10.dp, 24.dp, 0.dp, 0.08f),
                ShadowLayer(24.dp, 48.dp, (-8).dp, 0.16f),
            )
        } else {
            listOf(
                ShadowLayer(2.dp, 6.dp, 0.dp, 0.45f),
                ShadowLayer(24.dp, 48.dp, (-8).dp, 0.62f),
            )
        }

        PrismShadowPreset.Menu -> {
            val alpha = if (!isDark) 0.118f else 0.19f
            listOf(ShadowLayer(8.dp, 26.dp, 0.dp, alpha))
        }

        PrismShadowPreset.LiftedLens -> {
            val alpha = if (!isDark) 0.055f else 0.165f
            listOf(ShadowLayer(6.dp, 10.dp, 0.dp, alpha))
        }
    }

    val radiusPx = cornerRadius.toPx()
    drawIntoCanvas { canvas ->
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            color = if (surfaceColor.alpha > 0f) surfaceColor.toArgb() else android.graphics.Color.TRANSPARENT
        }
        layers.forEach { layer ->
            val spreadPx = layer.spread.toPx()
            val w = (size.width + spreadPx * 2f).coerceAtLeast(1f)
            val h = (size.height + spreadPx * 2f).coerceAtLeast(1f)
            val shadowPath = buildSuperellipsePath(w, h, radiusPx, radiusPx, radiusPx, radiusPx)
            paint.setShadowLayer(
                layer.blur.toPx().coerceAtLeast(0.5f),
                0f,
                layer.offsetY.toPx(),
                Color.Black.copy(alpha = layer.alpha).toArgb(),
            )
            canvas.nativeCanvas.save()
            canvas.nativeCanvas.translate(-spreadPx, -spreadPx)
            canvas.nativeCanvas.drawPath(shadowPath.asAndroidPath(), paint)
            canvas.nativeCanvas.restore()
        }
    }
}

private data class ShadowLayer(
    val offsetY: Dp,
    val blur: Dp,
    val spread: Dp,
    val alpha: Float,
)
