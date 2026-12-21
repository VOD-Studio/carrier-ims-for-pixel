package io.github.vvb2060.ims.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.vvb2060.ims.R
import io.github.vvb2060.ims.model.ShizukuStatus
import io.github.vvb2060.ims.model.SystemInfo
import io.github.vvb2060.ims.ui.prism.AppCorner
import io.github.vvb2060.ims.ui.prism.ConnectedButtonItem
import io.github.vvb2060.ims.ui.prism.DashboardCorner
import io.github.vvb2060.ims.ui.prism.InsetGroupedSection
import io.github.vvb2060.ims.ui.prism.ListTextDensity
import io.github.vvb2060.ims.ui.prism.ListTextScope
import io.github.vvb2060.ims.ui.prism.PrismActionRow
import io.github.vvb2060.ims.ui.prism.PrismBanner
import io.github.vvb2060.ims.ui.prism.PrismConnectedButtonGroup
import io.github.vvb2060.ims.ui.prism.PrismGlyph
import io.github.vvb2060.ims.ui.prism.PrismGroupedDivider
import io.github.vvb2060.ims.ui.prism.PrismIcon
import io.github.vvb2060.ims.ui.prism.PrismOptionsRow
import io.github.vvb2060.ims.ui.prism.PrismSegmentedControl
import io.github.vvb2060.ims.ui.prism.PrismShadowPreset
import io.github.vvb2060.ims.ui.prism.PrismStatusPill
import io.github.vvb2060.ims.ui.prism.PrismToggleRow
import io.github.vvb2060.ims.ui.prism.PrismValueRow
import io.github.vvb2060.ims.ui.prism.StatusTone
import io.github.vvb2060.ims.ui.prism.SuperellipseShape
import io.github.vvb2060.ims.ui.prism.prismElasticClickable
import io.github.vvb2060.ims.ui.prism.prismHorizontalInset
import io.github.vvb2060.ims.ui.prism.prismShadow
import io.github.vvb2060.ims.ui.prism.technicalMono
import io.github.vvb2060.ims.ui.theme.AppearancePreferences
import io.github.vvb2060.ims.ui.theme.LiquidGlassLevel
import io.github.vvb2060.ims.ui.theme.PrefixIconGroup
import io.github.vvb2060.ims.ui.theme.PrismColorStyle
import io.github.vvb2060.ims.ui.theme.PrismTheme
import io.github.vvb2060.ims.ui.theme.SeedFlClashRed
import io.github.vvb2060.ims.ui.theme.SeedGreen
import io.github.vvb2060.ims.ui.theme.SeedIosBlue
import io.github.vvb2060.ims.ui.theme.SeedOrange
import io.github.vvb2060.ims.ui.theme.SeedPreset
import io.github.vvb2060.ims.ui.theme.SeedPurple
import io.github.vvb2060.ims.ui.theme.SurfaceLevel
import io.github.vvb2060.ims.ui.theme.SurfaceScope
import io.github.vvb2060.ims.ui.theme.ThemeMode

@Composable
fun AboutTabScreen(
    systemInfo: SystemInfo,
    displayVersion: String,
    shizukuStatus: ShizukuStatus,
    checkingUpdate: Boolean,
    hasUpdateAvailable: Boolean,
    latestAvailableVersion: String?,
    hasFailureLogs: Boolean,
    bottomPadding: Dp,
    onOpenRepo: () -> Unit,
    onIssueClick: () -> Unit,
    onCheckUpdate: () -> Unit,
    onLogcatClick: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onCopyValue: (String) -> Unit,
) {
    val context = LocalContext.current
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val appearance = PrismTheme.appearance
    val horizontalInset = prismHorizontalInset()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // 1. Brand Hero Card + 4-way ConnectedButtonGroup
        item(key = "brand_hero") {
            val cardShape = SuperellipseShape.DashboardMobile
            SurfaceScope(level = SurfaceLevel.Card) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalInset)
                        .prismShadow(PrismShadowPreset.DashboardE1, DashboardCorner.MobileCard, colors.isDark, colors.card)
                        .clip(cardShape)
                        .background(colors.card)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(SuperellipseShape.IconBadge)
                                .background(colors.inset),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = null,
                                modifier = Modifier.size(46.dp),
                                contentScale = ContentScale.Fit,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.brand_name),
                                style = typo.title3Emphasized,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.brand_subtitle),
                                style = typo.footnote,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 2.dp),
                            ) {
                                PrismStatusPill(
                                    label = "v$displayVersion",
                                    tone = StatusTone.Neutral,
                                    compact = true,
                                )
                                if (hasUpdateAvailable && !latestAvailableVersion.isNullOrBlank()) {
                                    PrismStatusPill(
                                        label = stringResource(
                                            R.string.update_available_inline,
                                            latestAvailableVersion,
                                        ),
                                        tone = StatusTone.Success,
                                        compact = true,
                                        modifier = Modifier.prismElasticClickable(
                                            enabled = !checkingUpdate,
                                            onClick = onCheckUpdate,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    PrismConnectedButtonGroup(
                        outerCorner = AppCorner.concentric(DashboardCorner.MobileCard, 20.dp),
                        innerCorner = AppCorner.Sm,
                        height = 44.dp,
                        items = listOf(
                            ConnectedButtonItem(
                                label = stringResource(R.string.action_repo),
                                glyph = PrismGlyph.CodeRepo,
                                onClick = onOpenRepo,
                            ),
                            ConnectedButtonItem(
                                label = stringResource(R.string.action_issue),
                                glyph = PrismGlyph.BugReport,
                                onClick = onIssueClick,
                            ),
                            ConnectedButtonItem(
                                label = stringResource(
                                    if (hasUpdateAvailable) R.string.action_update_available
                                    else R.string.action_update
                                ),
                                glyph = PrismGlyph.UpdateDownload,
                                enabled = !checkingUpdate,
                                badgeDot = hasUpdateAvailable,
                                onClick = onCheckUpdate,
                            ),
                            ConnectedButtonItem(
                                label = stringResource(R.string.action_logcat),
                                glyph = PrismGlyph.TerminalLogs,
                                onClick = onLogcatClick,
                            ),
                        ),
                    )
                }
            }
        }

        // 2. Failure logs alert banner
        if (hasFailureLogs) {
            item(key = "issue_hint_banner") {
                PrismBanner(
                    title = stringResource(R.string.issue_failure_hint_title),
                    body = stringResource(R.string.issue_failure_hint_desc),
                    tone = StatusTone.Error,
                    glyph = PrismGlyph.Warning,
                    actionLabel = stringResource(R.string.issue_failure_submit),
                    onAction = onIssueClick,
                )
            }
        }

        // 3. Appearance Settings (Theme Mode, Accent Seed, 4 ColorStyles, Pure Black, Prefix Icons, Liquid Glass)
        item(key = "appearance_settings") {
            val themeLabels = mapOf(
                ThemeMode.SYSTEM to stringResource(R.string.appearance_theme_system),
                ThemeMode.LIGHT to stringResource(R.string.appearance_theme_light),
                ThemeMode.DARK to stringResource(R.string.appearance_theme_dark),
            )
            val styleLabels = mapOf(
                PrismColorStyle.VIVID to stringResource(R.string.appearance_style_vivid),
                PrismColorStyle.TINTED to stringResource(R.string.appearance_style_tinted),
                PrismColorStyle.SOFT to stringResource(R.string.appearance_style_soft),
                PrismColorStyle.MONOCHROME to stringResource(R.string.appearance_style_monochrome),
            )
            val glassLabels = mapOf(
                LiquidGlassLevel.NONE to stringResource(R.string.appearance_glass_none),
                LiquidGlassLevel.STANDARD to stringResource(R.string.appearance_glass_standard),
                LiquidGlassLevel.ULTRA to stringResource(R.string.appearance_glass_ultra),
            )

            InsetGroupedSection(
                header = stringResource(R.string.appearance_section),
            ) {
                // Theme Mode SegmentedControl
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalInset, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.appearance_theme_mode),
                        style = typo.subheadlineEmphasized,
                        color = colors.onSurface,
                    )
                    PrismSegmentedControl(
                        options = ThemeMode.entries,
                        selected = appearance.themeMode,
                        labelFor = { themeLabels[it].orEmpty() },
                        onSelect = { mode ->
                            AppearancePreferences.update(context) { it.copy(themeMode = mode) }
                        },
                    )
                }

                PrismGroupedDivider()

                // Accent Seed Palette Swatches (System Dynamic + 8 Presets)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalInset),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.appearance_accent_color),
                            style = typo.subheadlineEmphasized,
                            color = colors.onSurface,
                        )
                        if (appearance.seedPreset == SeedPreset.SYSTEM) {
                            Text(
                                text = stringResource(R.string.appearance_seed_system),
                                style = typo.footnote,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = horizontalInset),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SeedPreset.entries.forEach { preset ->
                            SeedSwatchItem(
                                preset = preset,
                                selected = appearance.seedPreset == preset,
                                onClick = {
                                    AppearancePreferences.update(context) { it.copy(seedPreset = preset) }
                                },
                            )
                        }
                    }
                }

                PrismGroupedDivider()

                // Color Style Picker (Vivid / Tinted / Soft / Monochrome)
                PrismOptionsRow(
                    title = stringResource(R.string.appearance_color_style),
                    options = PrismColorStyle.entries,
                    selected = appearance.colorStyle,
                    labelFor = { styleLabels[it].orEmpty() },
                    glyph = PrismGlyph.Palette,
                    iconGroup = PrefixIconGroup.Settings,
                    onSelect = { style ->
                        AppearancePreferences.update(context) { it.copy(colorStyle = style) }
                    },
                )

                PrismGroupedDivider(hasPrefixIcon = true)

                // Pure Black OLED Dark Mode
                PrismToggleRow(
                    title = stringResource(R.string.appearance_pure_black),
                    subtitle = stringResource(R.string.appearance_pure_black_desc),
                    checked = appearance.pureBlack,
                    glyph = PrismGlyph.ContrastMoon,
                    iconGroup = PrefixIconGroup.System,
                    onCheckedChange = { enabled ->
                        AppearancePreferences.update(context) { it.copy(pureBlack = enabled) }
                    },
                )

                PrismGroupedDivider(hasPrefixIcon = true)

                // Optional Colored Prefix Icons
                PrismToggleRow(
                    title = stringResource(R.string.appearance_prefix_icons),
                    subtitle = stringResource(R.string.appearance_prefix_icons_desc),
                    checked = appearance.filledPrefixIcons,
                    glyph = PrismGlyph.SwatchIcons,
                    iconGroup = PrefixIconGroup.Data,
                    onCheckedChange = { enabled ->
                        AppearancePreferences.update(context) { it.copy(filledPrefixIcons = enabled) }
                    },
                )

                PrismGroupedDivider(hasPrefixIcon = true)

                // Liquid Glass surface option
                PrismOptionsRow(
                    title = stringResource(R.string.appearance_liquid_glass),
                    options = LiquidGlassLevel.entries,
                    selected = appearance.liquidGlass,
                    labelFor = { glassLabels[it].orEmpty() },
                    glyph = PrismGlyph.SparkleGlass,
                    iconGroup = PrefixIconGroup.Connection,
                    onSelect = { level ->
                        AppearancePreferences.update(context) { it.copy(liquidGlass = level) }
                    },
                )
            }
        }

        // 4. System Info (Compact detail text density)
        item(key = "system_info") {
            val shizukuLabel: String
            val shizukuTone: StatusTone
            when (shizukuStatus) {
                ShizukuStatus.READY -> {
                    shizukuLabel = stringResource(R.string.shizuku_badge_ready)
                    shizukuTone = StatusTone.Success
                }

                ShizukuStatus.NOT_RUNNING -> {
                    shizukuLabel = stringResource(R.string.shizuku_badge_not_running)
                    shizukuTone = StatusTone.Error
                }

                ShizukuStatus.NO_PERMISSION -> {
                    shizukuLabel = stringResource(R.string.shizuku_badge_no_permission)
                    shizukuTone = StatusTone.Warning
                }

                ShizukuStatus.NEED_UPDATE -> {
                    shizukuLabel = stringResource(R.string.shizuku_badge_need_update)
                    shizukuTone = StatusTone.Warning
                }

                ShizukuStatus.CHECKING -> {
                    shizukuLabel = stringResource(R.string.shizuku_badge_checking)
                    shizukuTone = StatusTone.Neutral
                }
            }

            ListTextScope(ListTextDensity.Compact) {
                InsetGroupedSection(
                    header = stringResource(R.string.system_info),
                ) {
                    PrismValueRow(
                        label = stringResource(R.string.label_shizuku),
                        value = "",
                        trailingBadge = {
                            PrismStatusPill(
                                label = shizukuLabel,
                                tone = shizukuTone,
                                compact = true,
                            )
                        },
                    )
                    if (shizukuStatus == ShizukuStatus.NO_PERMISSION) {
                        PrismGroupedDivider()
                        PrismActionRow(
                            title = stringResource(R.string.request_permission),
                            glyph = PrismGlyph.ShieldCheck,
                            iconGroup = PrefixIconGroup.Connection,
                            showChevron = true,
                            onClick = onRequestShizukuPermission,
                        )
                    }
                    PrismGroupedDivider()
                    PrismValueRow(
                        label = stringResource(R.string.label_version),
                        value = displayVersion,
                        monospaceValue = true,
                        onCopyClick = { onCopyValue(systemInfo.appVersionName) },
                    )
                    PrismGroupedDivider()
                    PrismValueRow(
                        label = stringResource(R.string.label_device),
                        value = systemInfo.deviceModel,
                        onCopyClick = { onCopyValue(systemInfo.deviceModel) },
                    )
                    PrismGroupedDivider()
                    PrismValueRow(
                        label = stringResource(R.string.label_android),
                        value = systemInfo.androidVersion,
                        monospaceValue = true,
                        onCopyClick = { onCopyValue(systemInfo.androidVersion) },
                    )
                    PrismGroupedDivider()
                    PrismValueRow(
                        label = stringResource(R.string.label_patch),
                        value = systemInfo.securityPatchVersion,
                        monospaceValue = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun SeedSwatchItem(
    preset: SeedPreset,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = PrismTheme.colors
    val shape = SuperellipseShape.Sm
    val outerModifier = if (selected) {
        Modifier
            .size(40.dp)
            .clip(SuperellipseShape(11.dp))
            .border(2.dp, colors.primary, SuperellipseShape(11.dp))
            .padding(3.dp)
    } else {
        Modifier
            .size(40.dp)
            .padding(3.dp)
    }

    Box(
        modifier = outerModifier.prismElasticClickable(pressedScale = 1.08f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val fillModifier = if (preset.color != null) {
            Modifier
                .size(34.dp)
                .clip(shape)
                .background(preset.color)
        } else {
            Modifier
                .size(34.dp)
                .clip(shape)
                .background(
                    Brush.sweepGradient(
                        listOf(
                            SeedIosBlue,
                            SeedPurple,
                            SeedFlClashRed,
                            SeedOrange,
                            SeedGreen,
                            SeedIosBlue,
                        )
                    )
                )
        }

        Box(
            modifier = fillModifier,
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                val checkTint = if (preset == SeedPreset.YELLOW) Color(0xFF1F1600) else Color.White
                PrismIcon(
                    glyph = PrismGlyph.Check,
                    contentDescription = null,
                    size = 16.dp,
                    tint = checkTint,
                )
            } else if (preset == SeedPreset.SYSTEM) {
                PrismIcon(
                    glyph = PrismGlyph.SparkleGlass,
                    contentDescription = null,
                    size = 15.dp,
                    tint = Color.White,
                    filled = true,
                    cutoutColor = colors.primary,
                )
            }
        }
    }
}
