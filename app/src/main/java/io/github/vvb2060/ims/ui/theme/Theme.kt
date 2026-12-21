package io.github.vvb2060.ims.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.vvb2060.ims.ui.prism.ListTextDensity
import io.github.vvb2060.ims.ui.prism.LocalListTextDensity
import io.github.vvb2060.ims.ui.prism.LocalPrismTypography
import io.github.vvb2060.ims.ui.prism.PrismTypography

val LocalPrismColors = staticCompositionLocalOf<PrismColors> {
    PrismHct.buildColors(
        seed = SeedPreset.FALLBACK_SEED,
        isDark = false,
        style = PrismColorStyle.VIVID,
        pureBlack = false,
    )
}

val LocalSurfaceLevel = compositionLocalOf { SurfaceLevel.Page }

val LocalElevatedSheet = compositionLocalOf { false }

val LocalAppearanceConfig = compositionLocalOf { AppearanceConfig() }

val LocalReducedMotion = compositionLocalOf { false }

object PrismTheme {
    val colors: PrismColors
        @Composable get() = LocalPrismColors.current

    val typography: PrismTypography
        @Composable get() = LocalPrismTypography.current

    val surfaceLevel: SurfaceLevel
        @Composable get() = LocalSurfaceLevel.current

    val elevatedSheet: Boolean
        @Composable get() = LocalElevatedSheet.current

    val appearance: AppearanceConfig
        @Composable get() = LocalAppearanceConfig.current

    val reducedMotion: Boolean
        @Composable get() = LocalReducedMotion.current

    @Composable
    fun currentSurfaceColor(): Color = colors.surfaceFor(surfaceLevel, elevatedSheet)

    @Composable
    fun raisedSurfaceColor(): Color = colors.surfaceFor(surfaceLevel.raised(), elevatedSheet)
}

/**
 * Steps the ambient [SurfaceLevel] down by one level for children inside a container.
 */
@Composable
fun SurfaceScope(
    level: SurfaceLevel = LocalSurfaceLevel.current.raised(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalSurfaceLevel provides level, content = content)
}

/**
 * Marks a sheet container so dark mode automatically shifts all surface levels up by 1
 * (page->card, card->block, block->inset) per DESIGN.md Section 2.1.
 */
@Composable
fun ElevatedSheetScope(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalElevatedSheet provides true,
        LocalSurfaceLevel provides SurfaceLevel.Page,
        content = content,
    )
}

private fun resolveSystemSeedColor(context: Context): Color {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val accentArgb = runCatching {
            context.getColor(android.R.color.system_accent1_500)
        }.getOrNull()
        if (accentArgb != null) {
            val dynamic = Color(accentArgb)
            val lch = PrismHct.colorToLch(dynamic)
            // Keep neutral system accent fallback crisp if monochrome wallpaper yields near-zero chroma
            if (lch.c >= 6.0) return dynamic
        }
    }
    return SeedPreset.FALLBACK_SEED
}

private fun isReducedMotionEnabled(context: Context): Boolean {
    return runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }.getOrDefault(false)
}

@Composable
fun TurbolImsTheme(
    darkThemeOverride: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    AppearancePreferences.ensureInitialized(context)
    val appearance by AppearancePreferences.config.collectAsStateWithLifecycle()

    val systemDark = isSystemInDarkTheme()
    val isDark = darkThemeOverride ?: when (appearance.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val seedColor = remember(appearance.seedPreset, context) {
        appearance.seedPreset.color ?: resolveSystemSeedColor(context)
    }

    val prismColors = remember(seedColor, isDark, appearance.colorStyle, appearance.pureBlack) {
        PrismHct.buildColors(
            seed = seedColor,
            isDark = isDark,
            style = appearance.colorStyle,
            pureBlack = appearance.pureBlack,
        )
    }

    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }

    // Synchronize system status & navigation bar icon luminance with active dark/light mode
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    // Bridge MaterialTheme so standard text selection/ripple/focus defaults align with Prism tokens
    val materialScheme = remember(prismColors) {
        if (prismColors.isDark) {
            darkColorScheme(
                primary = prismColors.primary,
                onPrimary = prismColors.onPrimary,
                background = prismColors.page,
                onBackground = prismColors.onSurface,
                surface = prismColors.page,
                onSurface = prismColors.onSurface,
                surfaceVariant = prismColors.block,
                onSurfaceVariant = prismColors.onSurfaceVariant,
                surfaceContainer = prismColors.card,
                surfaceContainerHigh = prismColors.block,
                surfaceContainerHighest = prismColors.inset,
                surfaceContainerLow = prismColors.chrome,
                error = prismColors.error,
                onError = prismColors.onErrorFill,
                errorContainer = prismColors.errorContainer,
                onErrorContainer = prismColors.error,
                outline = prismColors.divider,
                outlineVariant = prismColors.divider,
                scrim = prismColors.modalScrim,
            )
        } else {
            lightColorScheme(
                primary = prismColors.primary,
                onPrimary = prismColors.onPrimary,
                background = prismColors.page,
                onBackground = prismColors.onSurface,
                surface = prismColors.page,
                onSurface = prismColors.onSurface,
                surfaceVariant = prismColors.block,
                onSurfaceVariant = prismColors.onSurfaceVariant,
                surfaceBright = prismColors.card,
                surfaceContainer = prismColors.page,
                surfaceContainerHigh = prismColors.block,
                surfaceContainerHighest = prismColors.inset,
                error = prismColors.error,
                onError = prismColors.onErrorFill,
                errorContainer = prismColors.errorContainer,
                onErrorContainer = prismColors.error,
                outline = prismColors.divider,
                outlineVariant = prismColors.divider,
                scrim = prismColors.modalScrim,
            )
        }
    }

    MaterialTheme(colorScheme = materialScheme) {
        CompositionLocalProvider(
            LocalPrismColors provides prismColors,
            LocalSurfaceLevel provides SurfaceLevel.Page,
            LocalElevatedSheet provides false,
            LocalAppearanceConfig provides appearance,
            LocalPrismTypography provides PrismTypography.Default,
            LocalListTextDensity provides ListTextDensity.Standard,
            LocalReducedMotion provides reducedMotion,
            LocalContentColor provides prismColors.onSurface,
            content = content,
        )
    }
}
