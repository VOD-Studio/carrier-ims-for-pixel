package io.github.vvb2060.ims.ui.prism

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.vvb2060.ims.ui.theme.LocalReducedMotion
import io.github.vvb2060.ims.ui.theme.PrismTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Unified 24x24 parametric vector glyph set (DESIGN.md Section 6.1).
 *
 * Replaces all Material Icon Fonts with crisp geometric primitives sharing uniform
 * stroke width, Round Cap, Round Join, and continuous outline <-> filled morphing
 * across three semantic roles: body, detail (cutout on fill), and line.
 */
enum class PrismGlyph {
    // Navigation Dock (solid fill = 1 in Dock)
    SignalIms,
    Toolkit,
    AboutInfo,

    // Navigation & Top Bar Controls
    Back,
    Refresh,
    MoreHorizontal,
    Search,
    Close,
    Check,
    ChevronRight,
    PickerArrows,
    Copy,
    Share,
    Trash,
    Filter,
    ArrowDown,

    // IMS & Carrier Features
    SimCard,
    RadioWaves,
    Bolt,
    PhoneVoice,
    WifiCall,
    VideoCall,
    CrossSim,
    TuneSliders,
    GlobeNetwork,
    ShieldCheck,
    Warning,
    ApnLink,
    QuickTile,
    BackupArchive,
    RestoreClock,
    DiagnosticsPulse,
    TerminalLogs,
    CodeRepo,
    BugReport,
    UpdateDownload,

    // Appearance & Theme
    Palette,
    ContrastMoon,
    SparkleGlass,
    SwatchIcons,
}

@Composable
fun PrismIcon(
    glyph: PrismGlyph,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = PrismTheme.colors.onSurface,
    filled: Boolean = false,
    cutoutColor: Color = PrismTheme.currentSurfaceColor(),
) {
    val reduced = LocalReducedMotion.current
    val fillProgress by animateFloatAsState(
        targetValue = if (filled) 1f else 0f,
        animationSpec = PrismMotion.lensLift(reduced),
        label = "glyphFill",
    )
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .size(size)
            .then(semanticsModifier)
    ) {
        val unit = this.size.minDimension / 24f
        val lineStroke = (1.85f + 0.35f * fillProgress) * unit
        val outlineStroke = 1.85f * unit
        drawPrismGlyph(
            glyph = glyph,
            u = unit,
            color = tint,
            cutout = cutoutColor,
            fill = fillProgress,
            outlineWidth = outlineStroke,
            lineWidth = lineStroke,
        )
    }
}

private fun DrawScope.stroke(width: Float) = Stroke(
    width = width,
    cap = StrokeCap.Round,
    join = StrokeJoin.Round,
)

private fun DrawScope.drawBodyOrOutline(
    path: Path,
    color: Color,
    fill: Float,
    outlineWidth: Float,
) {
    if (fill > 0.5f) {
        drawPath(path = path, color = color, style = Fill)
        drawPath(path = path, color = color, style = stroke(outlineWidth * 0.45f))
    } else {
        drawPath(path = path, color = color, style = stroke(outlineWidth))
    }
}

private fun DrawScope.drawPrismGlyph(
    glyph: PrismGlyph,
    u: Float,
    color: Color,
    cutout: Color,
    fill: Float,
    outlineWidth: Float,
    lineWidth: Float,
) {
    fun pt(x: Float, y: Float) = Offset(x * u, y * u)

    // Detail role: fades stroke out 0 -> 0.5, carves cutout 0.5 -> 1.0
    val detailColor = if (fill > 0.5f) cutout.copy(alpha = ((fill - 0.5f) * 2f).coerceIn(0f, 1f))
    else color.copy(alpha = (1f - fill * 2f).coerceIn(0f, 1f))

    when (glyph) {
        PrismGlyph.SignalIms -> {
            // Rounded signal tower + 4 ascending bars
            val bars = listOf(
                Triple(4.5f, 15.5f, 4.5f),
                Triple(9.2f, 12.2f, 7.8f),
                Triple(13.9f, 8.6f, 11.4f),
                Triple(18.6f, 4.8f, 15.2f),
            )
            val barW = if (fill > 0.5f) 2.7f * u else 2.2f * u
            bars.forEach { (x, top, h) ->
                val cr = CornerRadius(1.2f * u, 1.2f * u)
                if (fill > 0.5f) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset((x - 1.35f) * u, top * u),
                        size = Size(barW, h * u),
                        cornerRadius = cr,
                    )
                } else {
                    drawLine(
                        color = color,
                        start = pt(x, top + h),
                        end = pt(x, top),
                        strokeWidth = lineWidth * 1.15f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        PrismGlyph.Toolkit -> {
            // 2x2 superellipse bento tiles (bottom-right slightly organic/accented)
            val positions = listOf(
                Offset(3.5f, 3.5f),
                Offset(13.5f, 3.5f),
                Offset(3.5f, 13.5f),
                Offset(13.5f, 13.5f),
            )
            positions.forEachIndexed { index, pos ->
                val sz = 7.0f * u
                val corner = if (index == 3) 3.5f * u else 2.2f * u
                if (fill > 0.5f) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(pos.x * u, pos.y * u),
                        size = Size(sz, sz),
                        cornerRadius = CornerRadius(corner, corner),
                    )
                } else {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(pos.x * u, pos.y * u),
                        size = Size(sz, sz),
                        cornerRadius = CornerRadius(corner, corner),
                        style = stroke(outlineWidth),
                    )
                }
            }
        }

        PrismGlyph.AboutInfo -> {
            if (fill > 0.5f) {
                drawCircle(color = color, radius = 9.2f * u, center = pt(12f, 12f))
                drawCircle(color = detailColor, radius = 1.15f * u, center = pt(12f, 8.2f))
                drawLine(
                    color = detailColor,
                    start = pt(12f, 11.4f),
                    end = pt(12f, 16.4f),
                    strokeWidth = outlineWidth * 1.05f,
                    cap = StrokeCap.Round,
                )
            } else {
                drawCircle(color = color, radius = 9.0f * u, center = pt(12f, 12f), style = stroke(outlineWidth))
                drawCircle(color = color, radius = 1.05f * u, center = pt(12f, 8.2f))
                drawLine(
                    color = color,
                    start = pt(12f, 11.4f),
                    end = pt(12f, 16.2f),
                    strokeWidth = outlineWidth,
                    cap = StrokeCap.Round,
                )
            }
        }

        PrismGlyph.Back -> {
            val p = Path().apply {
                moveTo(14.5f * u, 5.5f * u)
                lineTo(8.0f * u, 12f * u)
                lineTo(14.5f * u, 18.5f * u)
            }
            drawPath(p, color, style = stroke(lineWidth * 1.1f))
        }

        PrismGlyph.Refresh -> {
            val rect = Rect(4.5f * u, 4.5f * u, 19.5f * u, 19.5f * u)
            drawArc(
                color = color,
                startAngle = -55f,
                sweepAngle = 295f,
                useCenter = false,
                topLeft = rect.topLeft,
                size = rect.size,
                style = stroke(lineWidth),
            )
            val arrow = Path().apply {
                moveTo(16.2f * u, 3.8f * u)
                lineTo(19.6f * u, 5.8f * u)
                lineTo(17.5f * u, 9.2f * u)
            }
            drawPath(arrow, color, style = stroke(lineWidth))
        }

        PrismGlyph.MoreHorizontal -> {
            val r = 1.55f * u
            drawCircle(color, r, pt(6f, 12f))
            drawCircle(color, r, pt(12f, 12f))
            drawCircle(color, r, pt(18f, 12f))
        }

        PrismGlyph.Search -> {
            drawCircle(color, 6.2f * u, pt(10.7f, 10.7f), style = stroke(lineWidth))
            drawLine(color, pt(15.4f, 15.4f), pt(19.6f, 19.6f), strokeWidth = lineWidth * 1.1f, cap = StrokeCap.Round)
        }

        PrismGlyph.Close -> {
            drawLine(color, pt(6.5f, 6.5f), pt(17.5f, 17.5f), strokeWidth = lineWidth, cap = StrokeCap.Round)
            drawLine(color, pt(17.5f, 6.5f), pt(6.5f, 17.5f), strokeWidth = lineWidth, cap = StrokeCap.Round)
        }

        PrismGlyph.Check -> {
            val p = Path().apply {
                moveTo(5.2f * u, 12.6f * u)
                lineTo(9.8f * u, 17.2f * u)
                lineTo(18.8f * u, 7.4f * u)
            }
            drawPath(p, color, style = stroke(lineWidth * 1.15f))
        }

        PrismGlyph.ChevronRight -> {
            val p = Path().apply {
                moveTo(9.5f * u, 6.2f * u)
                lineTo(15.2f * u, 12f * u)
                lineTo(9.5f * u, 17.8f * u)
            }
            drawPath(p, color, style = stroke(lineWidth))
        }

        PrismGlyph.PickerArrows -> {
            val up = Path().apply {
                moveTo(8.2f * u, 9.4f * u)
                lineTo(12f * u, 5.6f * u)
                lineTo(15.8f * u, 9.4f * u)
            }
            val down = Path().apply {
                moveTo(8.2f * u, 14.6f * u)
                lineTo(12f * u, 18.4f * u)
                lineTo(15.8f * u, 14.6f * u)
            }
            drawPath(up, color, style = stroke(lineWidth * 0.95f))
            drawPath(down, color, style = stroke(lineWidth * 0.95f))
        }

        PrismGlyph.Copy -> {
            drawRoundRect(
                color = color,
                topLeft = pt(8.5f, 8.5f),
                size = Size(11f * u, 11f * u),
                cornerRadius = CornerRadius(2.4f * u, 2.4f * u),
                style = if (fill > 0.5f) Fill else stroke(outlineWidth),
            )
            val back = Path().apply {
                moveTo(15.5f * u, 8.5f * u)
                lineTo(15.5f * u, 6.4f * u)
                quadraticTo(15.5f * u, 4.5f * u, 13.6f * u, 4.5f * u)
                lineTo(6.4f * u, 4.5f * u)
                quadraticTo(4.5f * u, 4.5f * u, 4.5f * u, 6.4f * u)
                lineTo(4.5f * u, 13.6f * u)
                quadraticTo(4.5f * u, 15.5f * u, 6.4f * u, 15.5f * u)
                lineTo(8.5f * u, 15.5f * u)
            }
            drawPath(back, color, style = stroke(outlineWidth))
        }

        PrismGlyph.Share -> {
            drawLine(color, pt(12f, 15.5f), pt(12f, 4.8f), strokeWidth = lineWidth, cap = StrokeCap.Round)
            val arrow = Path().apply {
                moveTo(8.2f * u, 8.4f * u)
                lineTo(12f * u, 4.5f * u)
                lineTo(15.8f * u, 8.4f * u)
            }
            drawPath(arrow, color, style = stroke(lineWidth))
            val tray = Path().apply {
                moveTo(5.2f * u, 12.5f * u)
                lineTo(5.2f * u, 17.5f * u)
                quadraticTo(5.2f * u, 19.5f * u, 7.2f * u, 19.5f * u)
                lineTo(16.8f * u, 19.5f * u)
                quadraticTo(18.8f * u, 19.5f * u, 18.8f * u, 17.5f * u)
                lineTo(18.8f * u, 12.5f * u)
            }
            drawPath(tray, color, style = stroke(lineWidth))
        }

        PrismGlyph.Trash -> {
            drawLine(color, pt(4.5f, 7f), pt(19.5f, 7f), strokeWidth = lineWidth, cap = StrokeCap.Round)
            val handle = Path().apply {
                moveTo(9.2f * u, 7f * u)
                lineTo(9.2f * u, 5.2f * u)
                quadraticTo(9.2f * u, 4.2f * u, 10.2f * u, 4.2f * u)
                lineTo(13.8f * u, 4.2f * u)
                quadraticTo(14.8f * u, 4.2f * u, 14.8f * u, 5.2f * u)
                lineTo(14.8f * u, 7f * u)
            }
            drawPath(handle, color, style = stroke(lineWidth))
            val bin = Path().apply {
                moveTo(6.6f * u, 7f * u)
                lineTo(7.4f * u, 17.8f * u)
                quadraticTo(7.6f * u, 19.6f * u, 9.4f * u, 19.6f * u)
                lineTo(14.6f * u, 19.6f * u)
                quadraticTo(16.4f * u, 19.6f * u, 16.6f * u, 17.8f * u)
                lineTo(17.4f * u, 7f * u)
                close()
            }
            drawBodyOrOutline(bin, color, fill, outlineWidth)
            drawLine(detailColor, pt(10.4f, 10.8f), pt(10.4f, 16.2f), strokeWidth = outlineWidth * 0.9f, cap = StrokeCap.Round)
            drawLine(detailColor, pt(13.6f, 10.8f), pt(13.6f, 16.2f), strokeWidth = outlineWidth * 0.9f, cap = StrokeCap.Round)
        }

        PrismGlyph.Filter -> {
            drawLine(color, pt(4.5f, 7f), pt(19.5f, 7f), strokeWidth = lineWidth, cap = StrokeCap.Round)
            drawLine(color, pt(7.2f, 12f), pt(16.8f, 12f), strokeWidth = lineWidth, cap = StrokeCap.Round)
            drawLine(color, pt(10.2f, 17f), pt(13.8f, 17f), strokeWidth = lineWidth, cap = StrokeCap.Round)
        }

        PrismGlyph.ArrowDown -> {
            drawLine(color, pt(12f, 5.5f), pt(12f, 18.2f), strokeWidth = lineWidth, cap = StrokeCap.Round)
            val head = Path().apply {
                moveTo(7.2f * u, 13.8f * u)
                lineTo(12f * u, 18.5f * u)
                lineTo(16.8f * u, 13.8f * u)
            }
            drawPath(head, color, style = stroke(lineWidth))
        }

        PrismGlyph.SimCard -> {
            val body = Path().apply {
                moveTo(7.4f * u, 3.8f * u)
                lineTo(14.2f * u, 3.8f * u)
                lineTo(18.6f * u, 8.2f * u)
                lineTo(18.6f * u, 18.4f * u)
                quadraticTo(18.6f * u, 20.2f * u, 16.8f * u, 20.2f * u)
                lineTo(7.2f * u, 20.2f * u)
                quadraticTo(5.4f * u, 20.2f * u, 5.4f * u, 18.4f * u)
                lineTo(5.4f * u, 5.6f * u)
                quadraticTo(5.4f * u, 3.8f * u, 7.4f * u, 3.8f * u)
                close()
            }
            drawBodyOrOutline(body, color, fill, outlineWidth)
            drawRoundRect(
                color = detailColor,
                topLeft = pt(8.6f, 11.4f),
                size = Size(6.8f * u, 5.4f * u),
                cornerRadius = CornerRadius(1.2f * u, 1.2f * u),
                style = stroke(outlineWidth * 0.85f),
            )
            drawLine(detailColor, pt(12f, 11.4f), pt(12f, 16.8f), strokeWidth = outlineWidth * 0.75f)
        }

        PrismGlyph.RadioWaves -> {
            drawCircle(color, 2.0f * u, pt(12f, 12f))
            listOf(5.4f, 8.6f).forEach { r ->
                val rect = Rect((12f - r) * u, (12f - r) * u, (12f + r) * u, (12f + r) * u)
                drawArc(color, -45f, 90f, false, rect.topLeft, rect.size, style = stroke(lineWidth))
                drawArc(color, 135f, 90f, false, rect.topLeft, rect.size, style = stroke(lineWidth))
            }
        }

        PrismGlyph.Bolt -> {
            val bolt = Path().apply {
                moveTo(13.4f * u, 3.6f * u)
                lineTo(6.2f * u, 13.0f * u)
                lineTo(11.6f * u, 13.0f * u)
                lineTo(10.6f * u, 20.4f * u)
                lineTo(17.8f * u, 11.0f * u)
                lineTo(12.4f * u, 11.0f * u)
                close()
            }
            drawBodyOrOutline(bolt, color, fill, outlineWidth)
        }

        PrismGlyph.PhoneVoice -> {
            val handset = Path().apply {
                moveTo(6.8f * u, 4.8f * u)
                lineTo(9.4f * u, 4.8f * u)
                lineTo(10.6f * u, 8.6f * u)
                lineTo(8.8f * u, 10.2f * u)
                quadraticTo(10.2f * u, 13.6f * u, 13.8f * u, 15.2f * u)
                lineTo(15.4f * u, 13.4f * u)
                lineTo(19.2f * u, 14.6f * u)
                lineTo(19.2f * u, 17.4f * u)
                quadraticTo(19.2f * u, 19.4f * u, 17.0f * u, 19.4f * u)
                quadraticTo(8.4f * u, 18.8f * u, 4.6f * u, 7.0f * u)
                quadraticTo(4.6f * u, 4.8f * u, 6.8f * u, 4.8f * u)
                close()
            }
            drawBodyOrOutline(handset, color, fill, outlineWidth)
        }

        PrismGlyph.WifiCall -> {
            drawCircle(color, 1.55f * u, pt(12f, 18.2f))
            listOf(4.6f, 8.2f, 11.6f).forEach { r ->
                val rect = Rect((12f - r) * u, (18.2f - r) * u, (12f + r) * u, (18.2f + r) * u)
                drawArc(color, -135f, 90f, false, rect.topLeft, rect.size, style = stroke(lineWidth))
            }
        }

        PrismGlyph.VideoCall -> {
            val cam = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = 3.8f * u,
                        top = 6.8f * u,
                        right = 15.4f * u,
                        bottom = 17.2f * u,
                        cornerRadius = CornerRadius(2.6f * u, 2.6f * u),
                    )
                )
            }
            drawBodyOrOutline(cam, color, fill, outlineWidth)
            val lens = Path().apply {
                moveTo(15.6f * u, 10.4f * u)
                lineTo(20.2f * u, 7.8f * u)
                lineTo(20.2f * u, 16.2f * u)
                lineTo(15.6f * u, 13.6f * u)
                close()
            }
            drawBodyOrOutline(lens, color, fill, outlineWidth)
        }

        PrismGlyph.CrossSim -> {
            drawLine(color, pt(5.5f, 8.5f), pt(18.5f, 8.5f), strokeWidth = lineWidth, cap = StrokeCap.Round)
            val rHead = Path().apply {
                moveTo(15.2f * u, 5.4f * u)
                lineTo(18.5f * u, 8.5f * u)
                lineTo(15.2f * u, 11.6f * u)
            }
            drawPath(rHead, color, style = stroke(lineWidth))
            drawLine(color, pt(18.5f, 15.5f), pt(5.5f, 15.5f), strokeWidth = lineWidth, cap = StrokeCap.Round)
            val lHead = Path().apply {
                moveTo(8.8f * u, 12.4f * u)
                lineTo(5.5f * u, 15.5f * u)
                lineTo(8.8f * u, 18.6f * u)
            }
            drawPath(lHead, color, style = stroke(lineWidth))
        }

        PrismGlyph.TuneSliders -> {
            val rows = listOf(Triple(7f, 9f, 19.5f), Triple(12f, 15f, 19.5f), Triple(17f, 10.5f, 19.5f))
            rows.forEach { (y, knobX, endX) ->
                drawLine(color, pt(4.5f, y), pt(knobX - 2.3f, y), strokeWidth = lineWidth, cap = StrokeCap.Round)
                drawLine(color, pt(knobX + 2.3f, y), pt(endX, y), strokeWidth = lineWidth, cap = StrokeCap.Round)
                drawCircle(
                    color = color,
                    radius = 2.0f * u,
                    center = pt(knobX, y),
                    style = if (fill > 0.5f) Fill else stroke(outlineWidth),
                )
            }
        }

        PrismGlyph.GlobeNetwork -> {
            drawCircle(color, 8.6f * u, pt(12f, 12f), style = stroke(lineWidth))
            drawLine(color, pt(3.8f, 12f), pt(20.2f, 12f), strokeWidth = lineWidth * 0.85f)
            drawOval(
                color = color,
                topLeft = pt(7.6f, 3.4f),
                size = Size(8.8f * u, 17.2f * u),
                style = stroke(lineWidth * 0.85f),
            )
        }

        PrismGlyph.ShieldCheck -> {
            val shield = Path().apply {
                moveTo(12f * u, 3.4f * u)
                lineTo(19.0f * u, 6.2f * u)
                lineTo(19.0f * u, 11.8f * u)
                cubicTo(19.0f * u, 16.4f * u, 15.8f * u, 19.4f * u, 12f * u, 20.8f * u)
                cubicTo(8.2f * u, 19.4f * u, 5.0f * u, 16.4f * u, 5.0f * u, 11.8f * u)
                lineTo(5.0f * u, 6.2f * u)
                close()
            }
            drawBodyOrOutline(shield, color, fill, outlineWidth)
            val tick = Path().apply {
                moveTo(8.6f * u, 12.2f * u)
                lineTo(10.9f * u, 14.5f * u)
                lineTo(15.6f * u, 9.6f * u)
            }
            drawPath(tick, if (fill > 0.5f) detailColor else color, style = stroke(outlineWidth))
        }

        PrismGlyph.Warning -> {
            val tri = Path().apply {
                moveTo(12f * u, 4.0f * u)
                lineTo(20.2f * u, 18.8f * u)
                lineTo(3.8f * u, 18.8f * u)
                close()
            }
            drawBodyOrOutline(tri, color, fill, outlineWidth)
            val markColor = if (fill > 0.5f) detailColor else color
            drawLine(markColor, pt(12f, 9.6f), pt(12f, 13.8f), strokeWidth = outlineWidth, cap = StrokeCap.Round)
            drawCircle(markColor, 1.05f * u, pt(12f, 16.4f))
        }

        PrismGlyph.ApnLink -> {
            val left = Path().apply {
                moveTo(10.2f * u, 15.6f * u)
                lineTo(7.8f * u, 15.6f * u)
                cubicTo(5.2f * u, 15.6f * u, 4.2f * u, 14.0f * u, 4.2f * u, 12f * u)
                cubicTo(4.2f * u, 10.0f * u, 5.2f * u, 8.4f * u, 7.8f * u, 8.4f * u)
                lineTo(10.2f * u, 8.4f * u)
            }
            val right = Path().apply {
                moveTo(13.8f * u, 8.4f * u)
                lineTo(16.2f * u, 8.4f * u)
                cubicTo(18.8f * u, 8.4f * u, 19.8f * u, 10.0f * u, 19.8f * u, 12f * u)
                cubicTo(19.8f * u, 14.0f * u, 18.8f * u, 15.6f * u, 16.2f * u, 15.6f * u)
                lineTo(13.8f * u, 15.6f * u)
            }
            drawPath(left, color, style = stroke(lineWidth))
            drawPath(right, color, style = stroke(lineWidth))
            drawLine(color, pt(9.0f, 12f), pt(15.0f, 12f), strokeWidth = lineWidth, cap = StrokeCap.Round)
        }

        PrismGlyph.QuickTile -> {
            drawRoundRect(
                color = color,
                topLeft = pt(4.2f, 4.2f),
                size = Size(6.6f * u, 6.6f * u),
                cornerRadius = CornerRadius(2.0f * u, 2.0f * u),
                style = if (fill > 0.5f) Fill else stroke(outlineWidth),
            )
            drawRoundRect(
                color = color,
                topLeft = pt(13.2f, 4.2f),
                size = Size(6.6f * u, 6.6f * u),
                cornerRadius = CornerRadius(2.0f * u, 2.0f * u),
                style = stroke(outlineWidth),
            )
            drawRoundRect(
                color = color,
                topLeft = pt(4.2f, 13.2f),
                size = Size(6.6f * u, 6.6f * u),
                cornerRadius = CornerRadius(2.0f * u, 2.0f * u),
                style = stroke(outlineWidth),
            )
            drawLine(color, pt(16.5f, 13.6f), pt(16.5f, 19.4f), strokeWidth = lineWidth, cap = StrokeCap.Round)
            drawLine(color, pt(13.6f, 16.5f), pt(19.4f, 16.5f), strokeWidth = lineWidth, cap = StrokeCap.Round)
        }

        PrismGlyph.BackupArchive -> {
            val box = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = 4.2f * u,
                        top = 7.6f * u,
                        right = 19.8f * u,
                        bottom = 19.4f * u,
                        cornerRadius = CornerRadius(2.8f * u, 2.8f * u),
                    )
                )
            }
            drawBodyOrOutline(box, color, fill, outlineWidth)
            drawLine(color, pt(5.6f, 4.8f), pt(18.4f, 4.8f), strokeWidth = lineWidth, cap = StrokeCap.Round)
            drawLine(
                if (fill > 0.5f) detailColor else color,
                pt(9.6f, 12.2f),
                pt(14.4f, 12.2f),
                strokeWidth = lineWidth,
                cap = StrokeCap.Round,
            )
        }

        PrismGlyph.RestoreClock -> {
            val rect = Rect(4.6f * u, 4.6f * u, 19.4f * u, 19.4f * u)
            drawArc(color, -145f, 305f, false, rect.topLeft, rect.size, style = stroke(lineWidth))
            val arrow = Path().apply {
                moveTo(4.6f * u, 5.4f * u)
                lineTo(4.8f * u, 9.2f * u)
                lineTo(8.6f * u, 8.8f * u)
            }
            drawPath(arrow, color, style = stroke(lineWidth))
            drawLine(color, pt(12f, 8.4f), pt(12f, 12.2f), strokeWidth = lineWidth, cap = StrokeCap.Round)
            drawLine(color, pt(12f, 12.2f), pt(15.0f, 14.0f), strokeWidth = lineWidth, cap = StrokeCap.Round)
        }

        PrismGlyph.DiagnosticsPulse -> {
            val p = Path().apply {
                moveTo(3.6f * u, 12.5f * u)
                lineTo(7.4f * u, 12.5f * u)
                lineTo(9.8f * u, 6.4f * u)
                lineTo(13.6f * u, 17.6f * u)
                lineTo(16.2f * u, 12.5f * u)
                lineTo(20.4f * u, 12.5f * u)
            }
            drawPath(p, color, style = stroke(lineWidth))
        }

        PrismGlyph.TerminalLogs -> {
            val frame = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = 3.8f * u,
                        top = 5.0f * u,
                        right = 20.2f * u,
                        bottom = 19.0f * u,
                        cornerRadius = CornerRadius(3.0f * u, 3.0f * u),
                    )
                )
            }
            drawBodyOrOutline(frame, color, fill, outlineWidth)
            val ink = if (fill > 0.5f) detailColor else color
            val prompt = Path().apply {
                moveTo(7.4f * u, 9.4f * u)
                lineTo(10.6f * u, 12.0f * u)
                lineTo(7.4f * u, 14.6f * u)
            }
            drawPath(prompt, ink, style = stroke(outlineWidth))
            drawLine(ink, pt(12.2f, 14.6f), pt(16.6f, 14.6f), strokeWidth = outlineWidth, cap = StrokeCap.Round)
        }

        PrismGlyph.CodeRepo -> {
            val left = Path().apply {
                moveTo(8.8f * u, 7.4f * u)
                lineTo(4.4f * u, 12f * u)
                lineTo(8.8f * u, 16.6f * u)
            }
            val right = Path().apply {
                moveTo(15.2f * u, 7.4f * u)
                lineTo(19.6f * u, 12f * u)
                lineTo(15.2f * u, 16.6f * u)
            }
            drawPath(left, color, style = stroke(lineWidth))
            drawPath(right, color, style = stroke(lineWidth))
            drawLine(color, pt(13.4f, 6.2f), pt(10.6f, 17.8f), strokeWidth = lineWidth * 0.9f, cap = StrokeCap.Round)
        }

        PrismGlyph.BugReport -> {
            drawCircle(color, 1.3f * u, pt(12f, 15.8f))
            drawLine(color, pt(12f, 8.2f), pt(12f, 12.6f), strokeWidth = lineWidth, cap = StrokeCap.Round)
            drawRoundRect(
                color = color,
                topLeft = pt(4.4f, 4.4f),
                size = Size(15.2f * u, 15.2f * u),
                cornerRadius = CornerRadius(4.2f * u, 4.2f * u),
                style = stroke(outlineWidth),
            )
        }

        PrismGlyph.UpdateDownload -> {
            drawLine(color, pt(12f, 4.8f), pt(12f, 14.8f), strokeWidth = lineWidth, cap = StrokeCap.Round)
            val arrow = Path().apply {
                moveTo(8.2f * u, 11.4f * u)
                lineTo(12f * u, 15.2f * u)
                lineTo(15.8f * u, 11.4f * u)
            }
            drawPath(arrow, color, style = stroke(lineWidth))
            drawLine(color, pt(5.4f, 19.2f), pt(18.6f, 19.2f), strokeWidth = lineWidth, cap = StrokeCap.Round)
        }

        PrismGlyph.Palette -> {
            drawCircle(color, 8.4f * u, pt(12f, 12f), style = if (fill > 0.5f) Fill else stroke(outlineWidth))
            val dotColor = if (fill > 0.5f) detailColor else color
            drawCircle(dotColor, 1.25f * u, pt(9.0f, 9.6f))
            drawCircle(dotColor, 1.25f * u, pt(14.8f, 9.4f))
            drawCircle(dotColor, 1.25f * u, pt(8.6f, 14.2f))
            drawCircle(dotColor, 1.45f * u, pt(14.8f, 14.4f))
        }

        PrismGlyph.ContrastMoon -> {
            val moon = Path().apply {
                moveTo(15.2f * u, 4.6f * u)
                cubicTo(9.4f * u, 4.8f * u, 5.0f * u, 9.4f * u, 5.2f * u, 14.8f * u)
                cubicTo(5.4f * u, 18.8f * u, 9.8f * u, 20.6f * u, 14.4f * u, 19.4f * u)
                cubicTo(17.2f * u, 18.6f * u, 19.2f * u, 16.4f * u, 19.6f * u, 14.2f * u)
                cubicTo(15.0f * u, 15.2f * u, 11.6f * u, 11.6f * u, 13.0f * u, 7.2f * u)
                cubicTo(13.4f * u, 6.0f * u, 14.2f * u, 5.1f * u, 15.2f * u, 4.6f * u)
                close()
            }
            drawBodyOrOutline(moon, color, fill, outlineWidth)
        }

        PrismGlyph.SparkleGlass -> {
            val star = Path().apply {
                moveTo(12f * u, 3.8f * u)
                quadraticTo(12.6f * u, 11.4f * u, 20.2f * u, 12f * u)
                quadraticTo(12.6f * u, 12.6f * u, 12f * u, 20.2f * u)
                quadraticTo(11.4f * u, 12.6f * u, 3.8f * u, 12f * u)
                quadraticTo(11.4f * u, 11.4f * u, 12f * u, 3.8f * u)
                close()
            }
            drawBodyOrOutline(star, color, fill, outlineWidth)
        }

        PrismGlyph.SwatchIcons -> {
            val angles = listOf(0.0, 120.0, 240.0)
            angles.forEach { deg ->
                val rad = (deg - 90.0) * PI / 180.0
                val cx = (12.0 + 4.4 * cos(rad)).toFloat() * u
                val cy = (12.4 + 4.4 * sin(rad)).toFloat() * u
                drawCircle(
                    color = color,
                    radius = 3.4f * u,
                    center = Offset(cx, cy),
                    style = if (fill > 0.5f) Fill else stroke(outlineWidth * 0.9f),
                )
            }
        }
    }
}
