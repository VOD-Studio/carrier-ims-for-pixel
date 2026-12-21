package io.github.vvb2060.ims.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PrismHctTest {
    @Test
    fun lightModeSurfaceHierarchyAlternatesGrayPaperGrayDeepGray() {
        val colors = PrismHct.buildColors(
            seed = SeedIosBlue,
            isDark = false,
            style = PrismColorStyle.VIVID,
            pureBlack = false,
        )
        val lPage = PrismHct.colorToLch(colors.page).l
        val lCard = PrismHct.colorToLch(colors.card).l
        val lBlock = PrismHct.colorToLch(colors.block).l
        val lInset = PrismHct.colorToLch(colors.inset).l

        // Light mode: card (~98, not 100) > page (~94) == block (~94) > inset (~90)
        assertTrue(lCard > lPage && lCard < 99.5, "card tone should be ~98 (was $lCard)")
        assertTrue(lPage > lInset, "page tone ($lPage) should be lighter than inset ($lInset)")
        assertTrue(kotlin.math.abs(lPage - lBlock) < 1.0, "page and block tones should match (~94)")
        assertEquals(colors.card, colors.floating)
    }

    @Test
    fun darkModeSurfaceHierarchyBrightensMonotonically() {
        val dark = PrismHct.buildColors(
            seed = SeedIosBlue,
            isDark = true,
            style = PrismColorStyle.VIVID,
            pureBlack = false,
        )
        val lPage = PrismHct.colorToLch(dark.page).l
        val lCard = PrismHct.colorToLch(dark.card).l
        val lBlock = PrismHct.colorToLch(dark.block).l
        val lInset = PrismHct.colorToLch(dark.inset).l

        assertTrue(lPage < lCard, "dark page ($lPage) < card ($lCard)")
        assertTrue(lCard < lBlock, "dark card ($lCard) < block ($lBlock)")
        assertTrue(lBlock < lInset, "dark block ($lBlock) < inset ($lInset)")
        assertEquals(dark.block, dark.floating)
    }

    @Test
    fun pureBlackModeUsesTrueBlackPage() {
        val oled = PrismHct.buildColors(
            seed = SeedFlClashRed,
            isDark = true,
            style = PrismColorStyle.VIVID,
            pureBlack = true,
        )
        assertEquals(Color.Black, oled.page)
        assertTrue(PrismHct.colorToLch(oled.card).l > 12.0)
    }

    @Test
    fun elevatedSheetShiftsSurfaceLevelsUpInDarkModeOnly() {
        val light = PrismHct.buildColors(SeedIosBlue, isDark = false, PrismColorStyle.VIVID, false)
        val dark = PrismHct.buildColors(SeedIosBlue, isDark = true, PrismColorStyle.VIVID, false)

        assertEquals(light.page, light.surfaceFor(SurfaceLevel.Page, elevatedSheet = true))
        assertEquals(dark.card, dark.surfaceFor(SurfaceLevel.Page, elevatedSheet = true))
        assertEquals(dark.block, dark.surfaceFor(SurfaceLevel.Card, elevatedSheet = true))
        assertEquals(dark.inset, dark.surfaceFor(SurfaceLevel.Block, elevatedSheet = true))
        assertEquals(dark.inset, dark.surfaceFor(SurfaceLevel.Inset, elevatedSheet = true))
    }

    @Test
    fun vividKeepsNeutralSurfacesWhileTintedAppliesSeedChroma() {
        val vivid = PrismHct.buildColors(SeedFlClashRed, isDark = false, PrismColorStyle.VIVID, false)
        val tinted = PrismHct.buildColors(SeedFlClashRed, isDark = false, PrismColorStyle.TINTED, false)

        assertTrue(PrismHct.colorToLch(vivid.page).c < 1.5, "vivid surface must stay neutral")
        assertTrue(PrismHct.colorToLch(tinted.page).c in 3.0..11.0, "tinted surface should carry clamped seed chroma")
    }

    @Test
    fun monochromeProducesAchromaticAccent() {
        val monoLight = PrismHct.buildColors(SeedFlClashRed, isDark = false, PrismColorStyle.MONOCHROME, false)
        val monoDark = PrismHct.buildColors(SeedFlClashRed, isDark = true, PrismColorStyle.MONOCHROME, false)

        assertTrue(PrismHct.colorToLch(monoLight.primary).c < 1.0)
        assertTrue(PrismHct.colorToLch(monoDark.primary).c < 1.0)
        assertTrue(PrismHct.contrastRatio(monoLight.onPrimary, monoLight.primary) >= 10.0)
        assertTrue(PrismHct.contrastRatio(monoDark.onPrimary, monoDark.primary) >= 10.0)
    }

    @Test
    fun semanticStatusColorsRemainIndependentOfSeedColor() {
        val fromBlue = PrismHct.buildColors(SeedIosBlue, isDark = true, PrismColorStyle.VIVID, false)
        val fromRed = PrismHct.buildColors(SeedFlClashRed, isDark = true, PrismColorStyle.VIVID, false)

        assertEquals(fromBlue.success, fromRed.success)
        assertEquals(fromBlue.warning, fromRed.warning)
        assertEquals(fromBlue.error, fromRed.error)
        assertEquals(fromBlue.successContainer, fromRed.successContainer)
        assertEquals(fromBlue.warningContainer, fromRed.warningContainer)
        assertEquals(fromBlue.errorContainer, fromRed.errorContainer)
    }

    @Test
    fun lightVividYellowClampsToneForWhiteTextContrast() {
        val yellow = PrismHct.buildColors(SeedYellow, isDark = false, PrismColorStyle.VIVID, false)
        assertTrue(
            PrismHct.contrastRatio(yellow.onPrimary, yellow.primary) >= 3.0,
            "vivid light primary must maintain readable contrast against white text",
        )
    }
}
