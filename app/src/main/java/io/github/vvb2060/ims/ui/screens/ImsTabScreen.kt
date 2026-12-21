package io.github.vvb2060.ims.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.vvb2060.ims.R
import io.github.vvb2060.ims.model.Feature
import io.github.vvb2060.ims.model.FeatureValue
import io.github.vvb2060.ims.model.FeatureValueType
import io.github.vvb2060.ims.model.ShizukuStatus
import io.github.vvb2060.ims.model.SimSelection
import io.github.vvb2060.ims.ui.prism.AppCorner
import io.github.vvb2060.ims.ui.prism.DashboardCorner
import io.github.vvb2060.ims.ui.prism.InsetGroupedSection
import io.github.vvb2060.ims.ui.prism.NullStatus
import io.github.vvb2060.ims.ui.prism.OrganicCookieShape
import io.github.vvb2060.ims.ui.prism.PrismBottomSheet
import io.github.vvb2060.ims.ui.prism.PrismGlyph
import io.github.vvb2060.ims.ui.prism.PrismGroupedDivider
import io.github.vvb2060.ims.ui.prism.PrismIcon
import io.github.vvb2060.ims.ui.prism.PrismMotion
import io.github.vvb2060.ims.ui.prism.PrismPillButton
import io.github.vvb2060.ims.ui.prism.PrismSelectionRow
import io.github.vvb2060.ims.ui.prism.PrismShadowPreset
import io.github.vvb2060.ims.ui.prism.PrismStatusPill
import io.github.vvb2060.ims.ui.prism.PrismToggleRow
import io.github.vvb2060.ims.ui.prism.StatusTone
import io.github.vvb2060.ims.ui.prism.SuperellipseShape
import io.github.vvb2060.ims.ui.prism.buildCookiePath
import io.github.vvb2060.ims.ui.prism.prismElasticClickable
import io.github.vvb2060.ims.ui.prism.prismHorizontalInset
import io.github.vvb2060.ims.ui.prism.prismInkClickable
import io.github.vvb2060.ims.ui.prism.prismShadow
import io.github.vvb2060.ims.ui.prism.technicalMono
import io.github.vvb2060.ims.ui.theme.LocalReducedMotion
import io.github.vvb2060.ims.ui.theme.PrefixIconGroup
import io.github.vvb2060.ims.ui.theme.PrismTheme
import io.github.vvb2060.ims.ui.theme.SurfaceLevel
import io.github.vvb2060.ims.ui.theme.SurfaceScope
import java.util.Locale

private val fiveGFeatures = listOf(
    Feature.FIVE_G_NR,
    Feature.VONR,
    Feature.FIVE_G_THRESHOLDS,
    Feature.FIVE_G_PLUS_ICON,
)

private val voiceAndFourGFeatures = listOf(
    Feature.VOLTE,
    Feature.SHOW_4G_FOR_LTE,
    Feature.VOWIFI,
    Feature.VT,
    Feature.CROSS_SIM,
    Feature.UT,
)

private fun glyphForFeature(feature: Feature): PrismGlyph = when (feature) {
    Feature.FIVE_G_NR -> PrismGlyph.SignalIms
    Feature.VONR -> PrismGlyph.PhoneVoice
    Feature.FIVE_G_THRESHOLDS -> PrismGlyph.TuneSliders
    Feature.FIVE_G_PLUS_ICON -> PrismGlyph.Bolt
    Feature.VOLTE -> PrismGlyph.PhoneVoice
    Feature.SHOW_4G_FOR_LTE -> PrismGlyph.RadioWaves
    Feature.VOWIFI -> PrismGlyph.WifiCall
    Feature.VT -> PrismGlyph.VideoCall
    Feature.CROSS_SIM -> PrismGlyph.CrossSim
    Feature.UT -> PrismGlyph.TuneSliders
    else -> PrismGlyph.SignalIms
}

private fun iconGroupForFeature(feature: Feature): PrefixIconGroup = when (feature) {
    Feature.FIVE_G_NR,
    Feature.VOLTE,
    Feature.VOWIFI -> PrefixIconGroup.Connection

    Feature.FIVE_G_PLUS_ICON,
    Feature.SHOW_4G_FOR_LTE,
    Feature.VT -> PrefixIconGroup.Data

    Feature.FIVE_G_THRESHOLDS,
    Feature.VONR,
    Feature.CROSS_SIM -> PrefixIconGroup.Settings

    else -> PrefixIconGroup.System
}

@Composable
fun ImsTabScreen(
    shizukuStatus: ShizukuStatus,
    allSimList: List<SimSelection>,
    selectedSim: SimSelection?,
    imsRegistrationStatusBySubId: Map<Int, Boolean?>,
    imsRegistrationLoadingBySubId: Map<Int, Boolean>,
    featureSwitches: Map<Feature, FeatureValue>,
    featureSwitchesEnabled: Boolean,
    displayCountryIso: (SimSelection) -> String,
    bottomPadding: Dp,
    onRefresh: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onSelectSim: (SimSelection) -> Unit,
    onImsRegistrationToggle: (Int, Boolean) -> Unit,
    onFeatureSwitchChange: (Feature, FeatureValue) -> Unit,
) {
    val isSelectAllSim = selectedSim?.subId == -1
    val realSims = allSimList.filter { it.subId >= 0 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // 1. Hero Status Card (FlClash Dashboard Status Card language with cookie12 + cookie9 morph)
        item(key = "ims_hero") {
            ImsHeroStatusCard(
                shizukuStatus = shizukuStatus,
                selectedSim = selectedSim,
                realSims = realSims,
                imsRegistrationStatusBySubId = imsRegistrationStatusBySubId,
                imsRegistrationLoadingBySubId = imsRegistrationLoadingBySubId,
                displayCountryIso = displayCountryIso,
                featureSwitchesEnabled = featureSwitchesEnabled,
                onRefresh = onRefresh,
                onRequestShizukuPermission = onRequestShizukuPermission,
                onImsRegistrationToggle = onImsRegistrationToggle,
            )
        }

        if (shizukuStatus != ShizukuStatus.READY) {
            item(key = "shizuku_empty") {
                val isNoPerm = shizukuStatus == ShizukuStatus.NO_PERMISSION
                NullStatus(
                    glyph = if (isNoPerm) PrismGlyph.ShieldCheck else PrismGlyph.Warning,
                    title = stringResource(R.string.ims_hero_shizuku_title),
                    description = stringResource(
                        if (isNoPerm) R.string.ims_hero_shizuku_no_perm_desc
                        else R.string.ims_hero_shizuku_not_running_desc
                    ),
                    isError = shizukuStatus == ShizukuStatus.NOT_RUNNING,
                    actionLabel = stringResource(
                        if (isNoPerm) R.string.request_permission else R.string.refresh_permission
                    ),
                    onAction = if (isNoPerm) onRequestShizukuPermission else onRefresh,
                    variantSeed = if (isNoPerm) 1 else 0,
                )
            }
        } else {
            // 2. SIM Card Selector (Inset Grouped List with trailing primary Check, never primaryContainer)
            item(key = "sim_selector") {
                InsetGroupedSection(
                    header = stringResource(R.string.sim_card),
                ) {
                    allSimList.forEachIndexed { index, sim ->
                        val subtitle = if (sim.subId >= 0) {
                            val mcc = sim.mcc.ifBlank { "-" }
                            val mnc = sim.mnc.ifBlank { "-" }
                            val iso = displayCountryIso(sim).uppercase(Locale.US)
                            "MCC $mcc · MNC $mnc · ISO $iso"
                        } else {
                            stringResource(R.string.ims_registration_per_sim_desc)
                        }
                        PrismSelectionRow(
                            title = sim.showTitle,
                            subtitle = subtitle,
                            subtitleMono = sim.subId >= 0,
                            selected = selectedSim?.subId == sim.subId &&
                                selectedSim.simSlotIndex == sim.simSlotIndex,
                            glyph = PrismGlyph.SimCard,
                            iconGroup = PrefixIconGroup.Connection,
                            onClick = { onSelectSim(sim) },
                        )
                        if (index < allSimList.lastIndex) {
                            PrismGroupedDivider(hasPrefixIcon = true)
                        }
                    }
                }
            }

            // 3. 5G Network & Signal Group
            item(key = "group_5g") {
                InsetGroupedSection(
                    header = stringResource(R.string.section_5g_network),
                ) {
                    fiveGFeatures.forEachIndexed { index, feature ->
                        val checked = (featureSwitches[feature]?.data ?: feature.defaultValue) as Boolean
                        PrismToggleRow(
                            title = stringResource(feature.showTitleRes),
                            subtitle = stringResource(feature.showDescriptionRes),
                            checked = checked,
                            enabled = featureSwitchesEnabled,
                            glyph = glyphForFeature(feature),
                            iconGroup = iconGroupForFeature(feature),
                            onCheckedChange = {
                                onFeatureSwitchChange(
                                    feature,
                                    FeatureValue(it, FeatureValueType.BOOLEAN)
                                )
                            },
                        )
                        if (index < fiveGFeatures.lastIndex) {
                            PrismGroupedDivider(hasPrefixIcon = true)
                        }
                    }
                }
            }

            // 4. 4G & Voice Calling Group
            item(key = "group_4g_voice") {
                InsetGroupedSection(
                    header = stringResource(R.string.section_4g_voice),
                    footer = stringResource(
                        if (isSelectAllSim) R.string.ims_registration_per_sim_desc
                        else R.string.all_sim_switch_only_desc
                    ),
                ) {
                    voiceAndFourGFeatures.forEachIndexed { index, feature ->
                        val checked = (featureSwitches[feature]?.data ?: feature.defaultValue) as Boolean
                        PrismToggleRow(
                            title = stringResource(feature.showTitleRes),
                            subtitle = stringResource(feature.showDescriptionRes),
                            checked = checked,
                            enabled = featureSwitchesEnabled,
                            glyph = glyphForFeature(feature),
                            iconGroup = iconGroupForFeature(feature),
                            onCheckedChange = {
                                onFeatureSwitchChange(
                                    feature,
                                    FeatureValue(it, FeatureValueType.BOOLEAN)
                                )
                            },
                        )
                        if (index < voiceAndFourGFeatures.lastIndex) {
                            PrismGroupedDivider(hasPrefixIcon = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImsHeroStatusCard(
    shizukuStatus: ShizukuStatus,
    selectedSim: SimSelection?,
    realSims: List<SimSelection>,
    imsRegistrationStatusBySubId: Map<Int, Boolean?>,
    imsRegistrationLoadingBySubId: Map<Int, Boolean>,
    displayCountryIso: (SimSelection) -> String,
    featureSwitchesEnabled: Boolean,
    onRefresh: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onImsRegistrationToggle: (Int, Boolean) -> Unit,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val reduced = LocalReducedMotion.current
    val horizontalMargin = prismHorizontalInset()

    val isReady = shizukuStatus == ShizukuStatus.READY
    val isSingleSim = isReady && selectedSim != null && selectedSim.subId >= 0
    val isAllSim = isReady && selectedSim?.subId == -1

    val activeSubId = selectedSim?.subId?.takeIf { it >= 0 }
    val singleImsStatus = activeSubId?.let { imsRegistrationStatusBySubId[it] }
    val singleLoading = activeSubId != null && imsRegistrationLoadingBySubId[activeSubId] == true
    val allRegistered = isAllSim && realSims.isNotEmpty() && realSims.all { imsRegistrationStatusBySubId[it.subId] == true }
    val isRegistered = (isSingleSim && singleImsStatus == true) || allRegistered

    // Organic morph states (DESIGN.md Section 4.3: cookie9 button + cookie12 backdrop)
    val cookieMorph by animateFloatAsState(
        targetValue = if (isRegistered) 1f else 0f,
        animationSpec = PrismMotion.heroMorph(reduced),
        label = "heroCookieMorph",
    )
    val backdropScale by animateFloatAsState(
        targetValue = if (isRegistered) 1.12f else 1.0f,
        animationSpec = PrismMotion.heroMorph(reduced),
        label = "heroBackdropScale",
    )
    val backdropRotation by animateFloatAsState(
        targetValue = if (isRegistered) 30f else 0f,
        animationSpec = PrismMotion.heroMorph(reduced),
        label = "heroBackdropRotation",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "registeringSpin")
    val loadingRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "loadingSpinAngle",
    )

    val pillLabel: String
    val pillTone: StatusTone
    val titleText: String
    val subtitleText: String
    val heroTint: Color
    val heroButtonBg: Color
    val heroButtonFg: Color
    val heroGlyph: PrismGlyph

    when {
        shizukuStatus == ShizukuStatus.NOT_RUNNING -> {
            pillLabel = stringResource(R.string.shizuku_badge_not_running)
            pillTone = StatusTone.Error
            titleText = stringResource(R.string.ims_hero_shizuku_title)
            subtitleText = stringResource(R.string.shizuku_not_running_msg)
            heroTint = colors.error
            heroButtonBg = colors.errorFill
            heroButtonFg = colors.onErrorFill
            heroGlyph = PrismGlyph.Refresh
        }

        shizukuStatus == ShizukuStatus.NO_PERMISSION -> {
            pillLabel = stringResource(R.string.shizuku_badge_no_permission)
            pillTone = StatusTone.Warning
            titleText = stringResource(R.string.ims_hero_shizuku_title)
            subtitleText = stringResource(R.string.shizuku_no_permission_msg)
            heroTint = colors.warning
            heroButtonBg = colors.primary
            heroButtonFg = colors.onPrimary
            heroGlyph = PrismGlyph.ShieldCheck
        }

        shizukuStatus == ShizukuStatus.CHECKING -> {
            pillLabel = stringResource(R.string.shizuku_badge_checking)
            pillTone = StatusTone.Neutral
            titleText = stringResource(R.string.brand_name)
            subtitleText = stringResource(R.string.shizuku_checking)
            heroTint = colors.primary
            heroButtonBg = colors.block
            heroButtonFg = colors.onSurfaceVariant
            heroGlyph = PrismGlyph.Refresh
        }

        shizukuStatus == ShizukuStatus.NEED_UPDATE -> {
            pillLabel = stringResource(R.string.shizuku_badge_need_update)
            pillTone = StatusTone.Warning
            titleText = "Shizuku"
            subtitleText = stringResource(R.string.update_shizuku)
            heroTint = colors.warning
            heroButtonBg = colors.warningFill
            heroButtonFg = colors.onWarningFill
            heroGlyph = PrismGlyph.Warning
        }

        isAllSim -> {
            val registeredCount = realSims.count { imsRegistrationStatusBySubId[it.subId] == true }
            pillLabel = "$registeredCount/${realSims.size} ${stringResource(R.string.ims_hero_registered)}"
            pillTone = if (allRegistered) StatusTone.Success else StatusTone.Primary
            titleText = stringResource(R.string.ims_hero_all_sim_title)
            subtitleText = stringResource(R.string.ims_registration_per_sim_desc)
            heroTint = if (allRegistered) colors.success else colors.primary
            heroButtonBg = if (allRegistered) colors.successFill else colors.primary
            heroButtonFg = if (allRegistered) colors.onSuccessFill else colors.onPrimary
            heroGlyph = if (allRegistered) PrismGlyph.ShieldCheck else PrismGlyph.RadioWaves
        }

        singleLoading -> {
            pillLabel = stringResource(R.string.ims_hero_registering)
            pillTone = StatusTone.Primary
            titleText = selectedSim.carrierName.ifBlank { selectedSim.displayName }
            subtitleText = stringResource(R.string.ims_registration_status_registering_desc)
            heroTint = colors.primary
            heroButtonBg = colors.primary
            heroButtonFg = colors.onPrimary
            heroGlyph = PrismGlyph.RadioWaves
        }

        singleImsStatus == true -> {
            pillLabel = stringResource(R.string.ims_hero_registered)
            pillTone = StatusTone.Success
            titleText = selectedSim.carrierName.ifBlank { selectedSim.displayName }
            subtitleText = "SIM ${selectedSim.simSlotIndex + 1} · MCC ${selectedSim.mcc.ifBlank { "-" }} · MNC ${selectedSim.mnc.ifBlank { "-" }} · ISO ${displayCountryIso(selectedSim).uppercase(Locale.US)}"
            heroTint = colors.success
            heroButtonBg = colors.successFill
            heroButtonFg = colors.onSuccessFill
            heroGlyph = PrismGlyph.ShieldCheck
        }

        singleImsStatus == false -> {
            pillLabel = stringResource(R.string.ims_hero_unregistered)
            pillTone = StatusTone.Error
            titleText = selectedSim.carrierName.ifBlank { selectedSim.displayName }
            subtitleText = stringResource(R.string.ims_hero_tap_register)
            heroTint = colors.error
            heroButtonBg = colors.primary
            heroButtonFg = colors.onPrimary
            heroGlyph = PrismGlyph.RadioWaves
        }

        else -> {
            pillLabel = stringResource(R.string.ims_hero_unknown)
            pillTone = StatusTone.Neutral
            titleText = selectedSim?.carrierName?.ifBlank { selectedSim.displayName }
                ?: stringResource(R.string.brand_name)
            subtitleText = selectedSim?.takeIf { it.subId >= 0 }?.let { sim ->
                "SIM ${sim.simSlotIndex + 1} · MCC ${sim.mcc.ifBlank { "-" }} · MNC ${sim.mnc.ifBlank { "-" }}"
            } ?: stringResource(R.string.ims_registration_status_unknown_desc)
            heroTint = colors.primary
            heroButtonBg = colors.primary
            heroButtonFg = colors.onPrimary
            heroGlyph = PrismGlyph.RadioWaves
        }
    }

    val animatedButtonBg by animateColorAsState(
        targetValue = heroButtonBg,
        animationSpec = PrismMotion.lensLift(reduced),
        label = "heroButtonBg",
    )

    val cardShape = SuperellipseShape.DashboardMobile
    SurfaceScope(level = SurfaceLevel.Card) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalMargin)
                .prismShadow(PrismShadowPreset.DashboardE1, DashboardCorner.MobileCard, colors.isDark, colors.card)
                .clip(cardShape)
                .background(colors.card),
        ) {
            // Subtle M3 Expressive cookie12Sided backdrop on right (DESIGN.md Section 4.3)
            Canvas(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(164.dp)
                    .graphicsLayer {
                        translationX = 34.dp.toPx()
                        scaleX = backdropScale
                        scaleY = backdropScale
                        rotationZ = if (singleLoading && !reduced) loadingRotation * 0.4f else backdropRotation
                    }
            ) {
                val path = buildCookiePath(
                    width = size.width,
                    height = size.height,
                    lobes = 12,
                    amplitude = OrganicCookieShape.defaultAmplitude(12),
                )
                drawPath(path = path, color = heroTint.copy(alpha = 0.10f))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PrismStatusPill(
                            label = pillLabel,
                            tone = pillTone,
                            solid = false,
                        )
                        Text(
                            text = titleText.ifBlank { stringResource(R.string.brand_name) },
                            style = typo.title2Emphasized,
                            color = colors.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = subtitleText,
                            style = if (isSingleSim && singleImsStatus == true) {
                                typo.footnote.technicalMono()
                            } else {
                                typo.footnote
                            },
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Main interactive morphing Circle <-> cookie9Sided button
                    val buttonEnabled = when {
                        shizukuStatus == ShizukuStatus.NO_PERMISSION -> true
                        shizukuStatus != ShizukuStatus.READY -> true
                        isSingleSim -> !singleLoading && featureSwitchesEnabled && singleImsStatus != true
                        else -> false
                    }
                    val buttonShape = OrganicCookieShape(
                        lobes = 9,
                        morph = if (singleLoading) 0.75f else cookieMorph,
                        rotationDegrees = when {
                            singleLoading && !reduced -> loadingRotation
                            else -> cookieMorph * 40f // 2*pi/9
                        },
                    )
                    if (!isAllSim) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(buttonShape)
                                .background(animatedButtonBg)
                                .prismElasticClickable(
                                    enabled = buttonEnabled,
                                    pressedScale = 1.05f,
                                    onClick = {
                                        when {
                                            shizukuStatus == ShizukuStatus.NO_PERMISSION -> onRequestShizukuPermission()
                                            shizukuStatus != ShizukuStatus.READY -> onRefresh()
                                            activeSubId != null -> onImsRegistrationToggle(activeSubId, true)
                                        }
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            PrismIcon(
                                glyph = heroGlyph,
                                contentDescription = pillLabel,
                                size = 28.dp,
                                tint = heroButtonFg,
                                filled = true,
                                cutoutColor = animatedButtonBg,
                            )
                        }
                    }
                }

                // Per-SIM registration inset block when All SIM is active
                if (isAllSim && realSims.isNotEmpty()) {
                    SurfaceScope(level = SurfaceLevel.Block) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SuperellipseShape.DashboardInset)
                                .background(colors.block)
                                .padding(vertical = 4.dp),
                        ) {
                            realSims.forEachIndexed { idx, sim ->
                                val st = imsRegistrationStatusBySubId[sim.subId]
                                val loading = imsRegistrationLoadingBySubId[sim.subId] == true
                                val statusLabel = when {
                                    loading -> stringResource(R.string.ims_registration_status_registering)
                                    st == true -> stringResource(R.string.ims_hero_registered)
                                    st == false -> stringResource(R.string.ims_hero_unregistered)
                                    else -> stringResource(R.string.ims_hero_unknown)
                                }
                                val tone = when {
                                    loading -> StatusTone.Primary
                                    st == true -> StatusTone.Success
                                    st == false -> StatusTone.Error
                                    else -> StatusTone.Neutral
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .prismInkClickable(enabled = !loading && featureSwitchesEnabled && st != true) {
                                            onImsRegistrationToggle(sim.subId, true)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sim.showTitle,
                                            style = typo.subheadlineEmphasized,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "MCC ${sim.mcc.ifBlank { "-" }} · MNC ${sim.mnc.ifBlank { "-" }}",
                                            style = typo.caption1.technicalMono(),
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                    PrismStatusPill(
                                        label = statusLabel,
                                        tone = tone,
                                        compact = true,
                                    )
                                }
                                if (idx < realSims.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp)
                                            .height(0.5.dp)
                                            .background(colors.divider)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DiagnosticsBottomSheet(
    running: Boolean,
    lines: List<String>,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography

    PrismBottomSheet(
        title = stringResource(R.string.diagnostics_menu),
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(
                        if (running) R.string.diagnostics_running else R.string.diagnostics_finished
                    ),
                    style = typo.footnote,
                    color = colors.onSurfaceVariant,
                )
                PrismStatusPill(
                    label = if (running) "${lines.size}…" else "${lines.size}",
                    tone = if (running) StatusTone.Primary else StatusTone.Success,
                    compact = true,
                )
            }

            if (running) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(SuperellipseShape.Full),
                    color = colors.primary,
                    trackColor = colors.inset,
                )
            }

            val consoleBg = PrismTheme.raisedSurfaceColor()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 220.dp, max = 420.dp)
                    .clip(SuperellipseShape.Lg)
                    .background(consoleBg)
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = lines.joinToString("\n").ifBlank { stringResource(R.string.diagnostics_empty) },
                    style = typo.caption1.technicalMono(),
                    color = colors.onSurface,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PrismPillButton(
                    label = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    primary = false,
                    modifier = Modifier.weight(1f),
                )
                PrismPillButton(
                    label = stringResource(R.string.dump_copy),
                    glyph = PrismGlyph.Copy,
                    enabled = lines.isNotEmpty(),
                    onClick = onCopy,
                    primary = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
