package io.github.vvb2060.ims.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Four-level tonal surface hierarchy from DESIGN.md Section 2.1.
 *
 * Components read [LocalSurfaceLevel] and step down one level via [raised]
 * instead of hardcoding background colors.
 */
enum class SurfaceLevel {
    Page,
    Card,
    Block,
    Inset;

    /** Returns the next surface level, clamped at [Inset] (max 4 levels). */
    fun raised(): SurfaceLevel = when (this) {
        Page -> Card
        Card -> Block
        Block -> Inset
        Inset -> Inset
    }
}

/**
 * Four static prefix icon color groups (DESIGN.md Section 2.3).
 * Hues stay clear of destructive/error red and independent of status colors.
 */
enum class PrefixIconGroup {
    Connection,
    Data,
    Settings,
    System,
}

/**
 * Semantic color tokens generated from seed color + [PrismColorStyle] + dark/pureBlack flags.
 * Strictly implements DESIGN.md Section 2.
 */
@Immutable
data class PrismColors(
    val isDark: Boolean,
    val colorStyle: PrismColorStyle,
    val pureBlack: Boolean,

    // Four-level surface hierarchy
    val page: Color,
    val card: Color,
    val block: Color,
    val inset: Color,
    val floating: Color,
    val chrome: Color,

    // Accent (strictly reserved for active/selected/primary action)
    val primary: Color,
    val onPrimary: Color,

    // APCA-calibrated neutral text & 14% divider
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val divider: Color,

    // Independent semantic status colors (never harmonized with seed)
    val success: Color,
    val successFill: Color,
    val onSuccessFill: Color,
    val successContainer: Color,

    val warning: Color,
    val warningFill: Color,
    val onWarningFill: Color,
    val warningContainer: Color,

    val error: Color,
    val errorFill: Color,
    val onErrorFill: Color,
    val errorContainer: Color,

    // iOS 27 systemRed for destructive alert actions
    val destructiveRed: Color,

    // Dual-series chart secondary color (primary @ 45% over card, never tertiary)
    val series2: Color,

    // Scrims (darken only, never blur background)
    val modalScrim: Color,
    val alertScrim: Color,

    // Focus ring (keyboard/D-pad only)
    val focusRing: Color,

    // Four static functional prefix icon groups
    val prefixConnection: Color,
    val prefixData: Color,
    val prefixSettings: Color,
    val prefixSystem: Color,
) {
    fun surfaceFor(level: SurfaceLevel, elevatedSheet: Boolean = false): Color {
        val effective = if (elevatedSheet && isDark) level.raised() else level
        return when (effective) {
            SurfaceLevel.Page -> page
            SurfaceLevel.Card -> card
            SurfaceLevel.Block -> block
            SurfaceLevel.Inset -> inset
        }
    }

    fun prefixColor(group: PrefixIconGroup): Color = when (group) {
        PrefixIconGroup.Connection -> prefixConnection
        PrefixIconGroup.Data -> prefixData
        PrefixIconGroup.Settings -> prefixSettings
        PrefixIconGroup.System -> prefixSystem
    }
}

/**
 * Lightweight perceptual CIE L*a*b* / LCh (HCT-aligned Tone + Hue + Chroma) solver
 * for exact Tone-stepped neutral surfaces and faithful seeded accent colors.
 */
object PrismHct {
    data class Lch(val l: Double, val c: Double, val h: Double)

    fun colorToLch(color: Color): Lch {
        val argb = color.toArgb()
        val r = linearize(((argb shr 16) and 0xFF) / 255.0)
        val g = linearize(((argb shr 8) and 0xFF) / 255.0)
        val b = linearize((argb and 0xFF) / 255.0)

        // sRGB -> XYZ (D65)
        val x = (0.4124564 * r + 0.3575761 * g + 0.1804375 * b) / 0.95047
        val y = (0.2126729 * r + 0.7151522 * g + 0.0721750 * b) / 1.00000
        val z = (0.0193339 * r + 0.1191920 * g + 0.9503041 * b) / 1.08883

        val fx = labF(x)
        val fy = labF(y)
        val fz = labF(z)

        val l = (116.0 * fy - 16.0).coerceIn(0.0, 100.0)
        val a = 500.0 * (fx - fy)
        val bLab = 200.0 * (fy - fz)

        val c = sqrt(a * a + bLab * bLab)
        var h = Math.toDegrees(atan2(bLab, a))
        if (h < 0.0) h += 360.0
        return Lch(l, c, h)
    }

    /**
     * Converts perceptual (hue 0..360, chroma 0..130, tone 0..100) into an in-gamut sRGB [Color],
     * preserving exact Tone (CIE L*) and Hue while clamping Chroma to the sRGB gamut boundary.
     */
    fun fromToneChromaHue(tone: Double, chroma: Double, hue: Double): Color {
        val clampedTone = tone.coerceIn(0.0, 100.0)
        if (clampedTone <= 0.01) return Color.Black
        if (clampedTone >= 99.99) return Color.White
        val rad = hue * PI / 180.0
        val cosH = cos(rad)
        val sinH = sin(rad)

        // Fast path if desired chroma fits in sRGB gamut
        lchToSrgbOrNull(clampedTone, chroma.coerceAtLeast(0.0), cosH, sinH)?.let { return it }

        // Binary search maximum in-gamut chroma at exact tone & hue
        var low = 0.0
        var high = chroma.coerceAtLeast(0.0)
        var best = lchToSrgbClamped(clampedTone, 0.0, cosH, sinH)
        repeat(16) {
            val mid = (low + high) * 0.5
            val candidate = lchToSrgbOrNull(clampedTone, mid, cosH, sinH)
            if (candidate != null) {
                best = candidate
                low = mid
            } else {
                high = mid
            }
        }
        return best
    }

    fun relativeLuminance(color: Color): Double {
        val argb = color.toArgb()
        val r = linearize(((argb shr 16) and 0xFF) / 255.0)
        val g = linearize(((argb shr 8) and 0xFF) / 255.0)
        val b = linearize((argb and 0xFF) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun buildColors(
        seed: Color,
        isDark: Boolean,
        style: PrismColorStyle,
        pureBlack: Boolean,
    ): PrismColors {
        val seedLch = colorToLch(seed)
        val seedHue = if (seedLch.c < 4.0) 255.0 else seedLch.h

        // Surface chroma per ColorStyle (Section 2.2)
        val surfaceChroma = when (style) {
            PrismColorStyle.TINTED -> min(seedLch.c * 0.22, 10.0)
            PrismColorStyle.VIVID,
            PrismColorStyle.SOFT,
            PrismColorStyle.MONOCHROME -> 0.0
        }

        // Exact 4-level surface tones (Section 2.1)
        val page: Color
        val card: Color
        val block: Color
        val inset: Color
        val floating: Color
        val chrome: Color

        if (!isDark) {
            // Light mode alternates: Gray(94) -> Paper(98) -> Gray(94) -> DeepGray(90)
            page = fromToneChromaHue(94.0, surfaceChroma, seedHue)
            card = fromToneChromaHue(98.0, surfaceChroma * 0.6, seedHue)
            block = fromToneChromaHue(94.0, surfaceChroma, seedHue)
            inset = fromToneChromaHue(90.0, surfaceChroma * 1.1, seedHue)
            floating = card
            chrome = fromToneChromaHue(90.0, surfaceChroma * 1.1, seedHue)
        } else {
            // Dark mode strictly monotonic upward: 6(or 0) -> 15 -> 21 -> 27
            page = if (pureBlack) Color.Black else fromToneChromaHue(6.0, surfaceChroma * 0.8, seedHue)
            card = fromToneChromaHue(15.0, surfaceChroma, seedHue)
            block = fromToneChromaHue(21.0, surfaceChroma, seedHue)
            inset = fromToneChromaHue(27.0, surfaceChroma, seedHue)
            floating = block
            chrome = fromToneChromaHue(10.0, surfaceChroma * 0.9, seedHue)
        }

        // Primary & OnPrimary per ColorStyle (Section 2.2)
        val primary: Color
        val onPrimary: Color
        when (style) {
            PrismColorStyle.MONOCHROME -> {
                if (!isDark) {
                    primary = Color(0xFF141414)
                    onPrimary = Color.White
                } else {
                    primary = Color(0xFFF5F5F5)
                    onPrimary = Color(0xFF111111)
                }
            }

            PrismColorStyle.SOFT -> {
                if (!isDark) {
                    primary = fromToneChromaHue(44.0, min(seedLch.c, 58.0).coerceAtLeast(24.0), seedHue)
                    onPrimary = Color.White
                } else {
                    primary = fromToneChromaHue(78.0, min(seedLch.c, 52.0).coerceAtLeast(22.0), seedHue)
                    onPrimary = fromToneChromaHue(18.0, min(seedLch.c, 36.0), seedHue)
                }
            }

            PrismColorStyle.VIVID,
            PrismColorStyle.TINTED -> {
                if (!isDark) {
                    // Preserve seed faithfully; clamp tone downward if white contrast < ~3.0 (e.g. Yellow)
                    var targetTone = seedLch.l.coerceIn(38.0, 62.0)
                    var candidate = fromToneChromaHue(targetTone, seedLch.c, seedHue)
                    while (contrastRatio(Color.White, candidate) < 3.05 && targetTone > 34.0) {
                        targetTone -= 2.5
                        candidate = fromToneChromaHue(targetTone, seedLch.c, seedHue)
                    }
                    primary = candidate
                    onPrimary = Color.White
                } else {
                    // iOS-style slightly brightened vibrant accent in dark mode
                    val targetTone = max(seedLch.l + 7.0, 60.0).coerceAtMost(72.0)
                    val candidate = fromToneChromaHue(targetTone, max(seedLch.c * 0.96, 12.0), seedHue)
                    primary = candidate
                    onPrimary = if (contrastRatio(Color.White, candidate) >= 3.2) Color.White else Color(0xFF121212)
                }
            }
        }

        // APCA-calibrated text hierarchy (Dark mode > Material default Tone 90)
        val onSurface = if (!isDark) {
            fromToneChromaHue(11.0, surfaceChroma * 0.3, seedHue)
        } else {
            fromToneChromaHue(95.0, surfaceChroma * 0.2, seedHue)
        }
        val onSurfaceVariant = if (!isDark) {
            fromToneChromaHue(42.0, surfaceChroma * 0.4, seedHue)
        } else {
            fromToneChromaHue(68.0, surfaceChroma * 0.3, seedHue)
        }
        val divider = onSurface.copy(alpha = 0.14f)

        // Independent Semantic Status Colors (never harmonized with seed)
        val isSoft = style == PrismColorStyle.SOFT
        val successHue = 145.0
        val warningHue = 58.0
        val errorHue = 26.0

        val success = if (!isDark) Color(0xFF1E8E3E) else Color(0xFF4ADE80)
        val warning = if (!isDark) Color(0xFFC26D00) else Color(0xFFFFB020)
        val error = if (!isDark) Color(0xFFD93025) else Color(0xFFFF6B6B)

        val successFill = when {
            isSoft && !isDark -> fromToneChromaHue(44.0, 44.0, successHue)
            isSoft && isDark -> fromToneChromaHue(76.0, 42.0, successHue)
            !isDark -> Color(0xFF28A745)
            else -> Color(0xFF34C759)
        }
        val onSuccessFill = if (isSoft && isDark) Color(0xFF0A2912) else Color.White

        val warningFill = when {
            isSoft && !isDark -> fromToneChromaHue(50.0, 48.0, warningHue)
            isSoft && isDark -> fromToneChromaHue(78.0, 46.0, warningHue)
            !isDark -> Color(0xFFE07A00)
            else -> Color(0xFFFF9F0A)
        }
        val onWarningFill = if (isDark) Color(0xFF1F1400) else Color.White

        val errorFill = when {
            isSoft && !isDark -> fromToneChromaHue(46.0, 48.0, errorHue)
            isSoft && isDark -> fromToneChromaHue(76.0, 46.0, errorHue)
            !isDark -> Color(0xFFE53935)
            else -> Color(0xFFFF453A)
        }
        val onErrorFill = if (isSoft && isDark) Color(0xFF3A0706) else Color.White

        // Low-chroma washes capped uniformly to errorContainer level
        val successContainer = if (!isDark) {
            fromToneChromaHue(92.0, 18.0, successHue)
        } else {
            fromToneChromaHue(22.0, 22.0, successHue)
        }
        val warningContainer = if (!isDark) {
            fromToneChromaHue(92.0, 20.0, warningHue)
        } else {
            fromToneChromaHue(23.0, 24.0, warningHue)
        }
        val errorContainer = if (!isDark) {
            fromToneChromaHue(92.0, 19.0, errorHue)
        } else {
            fromToneChromaHue(22.0, 24.0, errorHue)
        }

        // iOS 27 systemRed for destructive dialog buttons
        val destructiveRed = if (!isDark) Color(0xFFFF383C) else Color(0xFFFF4245)

        // Chart secondary series = primary @ 45% composited over card (never tertiary)
        val series2 = primary.copy(alpha = 0.45f).compositeOver(card)

        // Four static functional prefix icon groups (avoiding error red)
        val prefixConnection = if (!isDark) Color(0xFF007AFF) else Color(0xFF0A84FF)
        val prefixData = if (!isDark) Color(0xFF2FA85A) else Color(0xFF30D158)
        val prefixSettings = if (!isDark) Color(0xFF8B5CF6) else Color(0xFFA78BFA)
        val prefixSystem = if (!isDark) Color(0xFF5E6A7A) else Color(0xFF8E9AA9)

        return PrismColors(
            isDark = isDark,
            colorStyle = style,
            pureBlack = pureBlack,
            page = page,
            card = card,
            block = block,
            inset = inset,
            floating = floating,
            chrome = chrome,
            primary = primary,
            onPrimary = onPrimary,
            onSurface = onSurface,
            onSurfaceVariant = onSurfaceVariant,
            divider = divider,
            success = success,
            successFill = successFill,
            onSuccessFill = onSuccessFill,
            successContainer = successContainer,
            warning = warning,
            warningFill = warningFill,
            onWarningFill = onWarningFill,
            warningContainer = warningContainer,
            error = error,
            errorFill = errorFill,
            onErrorFill = onErrorFill,
            errorContainer = errorContainer,
            destructiveRed = destructiveRed,
            series2 = series2,
            modalScrim = Color.Black.copy(alpha = 0.32f),
            alertScrim = Color.Black.copy(alpha = if (isDark) 0.48f else 0.20f),
            focusRing = primary,
            prefixConnection = prefixConnection,
            prefixData = prefixData,
            prefixSettings = prefixSettings,
            prefixSystem = prefixSystem,
        )
    }

    private fun linearize(channel: Double): Double {
        return if (channel <= 0.04045) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
    }

    private fun delinearize(linear: Double): Double {
        val clamped = linear.coerceIn(0.0, 1.0)
        return if (clamped <= 0.0031308) 12.92 * clamped else 1.055 * clamped.pow(1.0 / 2.4) - 0.055
    }

    private fun labF(t: Double): Double {
        return if (t > 0.008856) cbrt(t) else 7.787 * t + 16.0 / 116.0
    }

    private fun labInvF(ft: Double): Double {
        val cube = ft * ft * ft
        return if (cube > 0.008856) cube else (ft - 16.0 / 116.0) / 7.787
    }

    private fun lchToLinearRgb(l: Double, c: Double, cosH: Double, sinH: Double): Triple<Double, Double, Double> {
        val a = c * cosH
        val b = c * sinH
        val fy = (l + 16.0) / 116.0
        val fx = fy + a / 500.0
        val fz = fy - b / 200.0

        val x = 0.95047 * labInvF(fx)
        val y = 1.00000 * labInvF(fy)
        val z = 1.08883 * labInvF(fz)

        val r = 3.2404542 * x - 1.5371385 * y - 0.4985314 * z
        val g = -0.9692660 * x + 1.8760108 * y + 0.0415560 * z
        val bl = 0.0556434 * x - 0.2040259 * y + 1.0572252 * z
        return Triple(r, g, bl)
    }

    private fun lchToSrgbOrNull(l: Double, c: Double, cosH: Double, sinH: Double): Color? {
        val (r, g, b) = lchToLinearRgb(l, c, cosH, sinH)
        val eps = 0.0008
        if (r < -eps || r > 1.0 + eps || g < -eps || g > 1.0 + eps || b < -eps || b > 1.0 + eps) {
            return null
        }
        return Color(
            red = (delinearize(r) * 255.0).roundToInt().coerceIn(0, 255),
            green = (delinearize(g) * 255.0).roundToInt().coerceIn(0, 255),
            blue = (delinearize(b) * 255.0).roundToInt().coerceIn(0, 255),
        )
    }

    private fun lchToSrgbClamped(l: Double, c: Double, cosH: Double, sinH: Double): Color {
        val (r, g, b) = lchToLinearRgb(l, c, cosH, sinH)
        return Color(
            red = (delinearize(r) * 255.0).roundToInt().coerceIn(0, 255),
            green = (delinearize(g) * 255.0).roundToInt().coerceIn(0, 255),
            blue = (delinearize(b) * 255.0).roundToInt().coerceIn(0, 255),
        )
    }
}
