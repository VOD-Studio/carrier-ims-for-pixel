package io.github.vvb2060.ims.ui.prism

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Compact detail text scope (DESIGN.md Section 3.2):
 * Steps list row titles/values down one Dynamic Type rung (17->15, 13->13, min gap 24dp).
 */
enum class ListTextDensity {
    Standard,
    Compact,
}

val LocalListTextDensity = compositionLocalOf { ListTextDensity.Standard }

@Composable
fun ListTextScope(
    density: ListTextDensity,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalListTextDensity provides density, content = content)
}

/**
 * Apple iOS Dynamic Type scale with binary weight discipline (Regular / Emphasized).
 * Strictly implements DESIGN.md Section 3.1 & 3.2.
 * Business UI code must reference these tokens instead of raw fontSize/fontWeight values.
 */
@Immutable
data class PrismTypography(
    // Extended Display & Root Page Title
    val display: TextStyle,
    val pageTitle: TextStyle,

    // Core Apple Dynamic Type scale (Regular & Emphasized binary weights)
    val largeTitle: TextStyle,
    val largeTitleEmphasized: TextStyle,

    val title1: TextStyle,
    val title1Emphasized: TextStyle,

    val title2: TextStyle,
    val title2Emphasized: TextStyle,

    val title3: TextStyle,
    val title3Emphasized: TextStyle,

    val headline: TextStyle,

    val body: TextStyle,
    val bodyEmphasized: TextStyle,

    val callout: TextStyle,
    val calloutEmphasized: TextStyle,

    val subheadline: TextStyle,
    val subheadlineEmphasized: TextStyle,

    val footnote: TextStyle,
    val footnoteEmphasized: TextStyle,

    val caption1: TextStyle,
    val caption1Emphasized: TextStyle,

    val caption2: TextStyle,
    val caption2Emphasized: TextStyle,

    // Floating NavigationDock label
    val dockLabel: TextStyle,
) {
    companion object {
        val Default = PrismTypography(
            display = TextStyle(
                fontSize = 38.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.76).sp,
                fontFeatureSettings = "tnum",
            ),
            pageTitle = TextStyle(
                fontSize = 24.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.25).sp,
            ),
            largeTitle = TextStyle(
                fontSize = 34.sp,
                lineHeight = 41.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-0.4).sp,
            ),
            largeTitleEmphasized = TextStyle(
                fontSize = 34.sp,
                lineHeight = 41.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.68).sp,
            ),
            title1 = TextStyle(
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-0.3).sp,
            ),
            title1Emphasized = TextStyle(
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.56).sp,
            ),
            title2 = TextStyle(
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-0.2).sp,
            ),
            title2Emphasized = TextStyle(
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.44).sp,
            ),
            title3 = TextStyle(
                fontSize = 20.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Normal,
            ),
            title3Emphasized = TextStyle(
                fontSize = 20.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            headline = TextStyle(
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            body = TextStyle(
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal,
            ),
            bodyEmphasized = TextStyle(
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            callout = TextStyle(
                fontSize = 16.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Normal,
            ),
            calloutEmphasized = TextStyle(
                fontSize = 16.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            subheadline = TextStyle(
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal,
            ),
            subheadlineEmphasized = TextStyle(
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            footnote = TextStyle(
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Normal,
            ),
            footnoteEmphasized = TextStyle(
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            caption1 = TextStyle(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Normal,
            ),
            caption1Emphasized = TextStyle(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            caption2 = TextStyle(
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Normal,
            ),
            caption2Emphasized = TextStyle(
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            dockLabel = TextStyle(
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
        )
    }
}

val LocalPrismTypography = staticCompositionLocalOf { PrismTypography.Default }

/** Applies tabular figures (tnum) for jitter-free numeric readouts. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/** Applies monospace font with tabular figures for technical identifiers, IPs, MCC/MNC, logs. */
fun TextStyle.technicalMono(): TextStyle = copy(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum",
)
