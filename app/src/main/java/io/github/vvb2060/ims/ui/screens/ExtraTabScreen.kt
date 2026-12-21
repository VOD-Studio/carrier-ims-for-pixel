package io.github.vvb2060.ims.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.vvb2060.ims.R
import io.github.vvb2060.ims.model.ConfigBackupSnapshot
import io.github.vvb2060.ims.model.NetworkExitStatus
import io.github.vvb2060.ims.model.ShizukuStatus
import io.github.vvb2060.ims.model.SimSelection
import io.github.vvb2060.ims.tiles.SIM1IMSStatusTileService
import io.github.vvb2060.ims.tiles.SIM1VoLTETileService
import io.github.vvb2060.ims.tiles.SIM2IMSStatusTileService
import io.github.vvb2060.ims.tiles.SIM2VoLTETileService
import io.github.vvb2060.ims.ui.prism.AppCorner
import io.github.vvb2060.ims.ui.prism.ConnectedButtonItem
import io.github.vvb2060.ims.ui.prism.InsetGroupedSection
import io.github.vvb2060.ims.ui.prism.ListTextDensity
import io.github.vvb2060.ims.ui.prism.ListTextScope
import io.github.vvb2060.ims.ui.prism.NullStatus
import io.github.vvb2060.ims.ui.prism.PrismActionRow
import io.github.vvb2060.ims.ui.prism.PrismBanner
import io.github.vvb2060.ims.ui.prism.PrismConnectedButtonGroup
import io.github.vvb2060.ims.ui.prism.PrismGlyph
import io.github.vvb2060.ims.ui.prism.PrismGroupedDivider
import io.github.vvb2060.ims.ui.prism.PrismMenuItem
import io.github.vvb2060.ims.ui.prism.PrismPillButton
import io.github.vvb2060.ims.ui.prism.PrismPopupMenu
import io.github.vvb2060.ims.ui.prism.PrismSelectionRow
import io.github.vvb2060.ims.ui.prism.PrismStatusPill
import io.github.vvb2060.ims.ui.prism.PrismToggleRow
import io.github.vvb2060.ims.ui.prism.PrismValueRow
import io.github.vvb2060.ims.ui.prism.StatusTone
import io.github.vvb2060.ims.ui.prism.SuperellipseShape
import io.github.vvb2060.ims.ui.prism.prismHorizontalInset
import io.github.vvb2060.ims.ui.prism.prismInkClickable
import io.github.vvb2060.ims.ui.prism.technicalMono
import io.github.vvb2060.ims.ui.theme.PrefixIconGroup
import io.github.vvb2060.ims.ui.theme.PrismTheme
import io.github.vvb2060.ims.ui.theme.SurfaceLevel
import io.github.vvb2060.ims.ui.theme.SurfaceScope
import io.github.vvb2060.ims.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ExtraTabScreen(
    shizukuStatus: ShizukuStatus,
    selectedSim: SimSelection?,
    allSimList: List<SimSelection>,
    isDomesticSim: Boolean,
    tiktokEnabled: Boolean,
    featureSwitchesEnabled: Boolean,
    checkingCaptivePortalStatus: Boolean,
    fixingCaptivePortal: Boolean,
    captivePortalFixState: MainViewModel.CaptivePortalFixState?,
    networkExitChecking: Boolean,
    networkExitStatus: NetworkExitStatus?,
    networkExitError: String?,
    configBackups: List<ConfigBackupSnapshot>,
    displayCountryIso: (SimSelection) -> String,
    bottomPadding: Dp,
    onSelectSim: (SimSelection) -> Unit,
    onCopyValue: (String) -> Unit,
    onFixCaptivePortal: () -> Unit,
    onTikTokFixChange: (Boolean) -> Unit,
    onCheckNetworkExit: () -> Unit,
    onOpenApnSettings: () -> Unit,
    onPrepareApn: () -> Unit,
    onAddQuickTile: (Class<*>, Int) -> Unit,
    onBackupConfig: () -> Unit,
    onRestoreBackup: (ConfigBackupSnapshot) -> Unit,
    onDeleteBackup: (ConfigBackupSnapshot) -> Unit,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val horizontalInset = prismHorizontalInset()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (shizukuStatus != ShizukuStatus.READY) {
            item(key = "extra_shizuku_banner") {
                PrismBanner(
                    title = stringResource(R.string.extra_requires_shizuku_title),
                    body = stringResource(R.string.captive_portal_fix_requires_shizuku),
                    tone = StatusTone.Warning,
                    glyph = PrismGlyph.Warning,
                )
            }
        }

        // 1. SIM Selector (independent SIM switch for Extra tools)
        item(key = "extra_sim_selector") {
            InsetGroupedSection(
                header = stringResource(R.string.section_extra_sim),
            ) {
                if (allSimList.isEmpty()) {
                    Text(
                        text = stringResource(R.string.select_single_sim),
                        style = typo.footnote,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = horizontalInset, vertical = 16.dp),
                    )
                } else {
                    allSimList.forEachIndexed { index, sim ->
                        PrismSelectionRow(
                            title = sim.showTitle,
                            subtitle = "MCC ${sim.mcc.ifBlank { "-" }} · MNC ${sim.mnc.ifBlank { "-" }} · ISO ${displayCountryIso(sim).uppercase(Locale.US)}",
                            subtitleMono = true,
                            selected = selectedSim?.subId == sim.subId,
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
        }

        // 2. Region Compatibility & TikTok Network Fix
        item(key = "region_compat") {
            InsetGroupedSection(
                header = stringResource(R.string.region_compat_title),
                footer = if (!isDomesticSim && selectedSim != null) {
                    stringResource(R.string.tiktok_network_fix_unavailable)
                } else {
                    null
                },
            ) {
                val sim = selectedSim
                if (sim == null || sim.subId < 0) {
                    Text(
                        text = stringResource(R.string.select_single_sim),
                        style = typo.footnote,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = horizontalInset, vertical = 16.dp),
                    )
                } else {
                    ListTextScope(ListTextDensity.Compact) {
                        val mccMnc = "${sim.mcc.ifBlank { "-" }}/${sim.mnc.ifBlank { "-" }}"
                        val iso = displayCountryIso(sim).uppercase(Locale.US)
                        val iccidLast = sim.iccId.takeLast(4).ifBlank { "----" }

                        PrismValueRow(
                            label = "MCC / MNC",
                            value = mccMnc,
                            monospaceValue = true,
                            onCopyClick = { onCopyValue(mccMnc) },
                        )
                        PrismGroupedDivider()
                        PrismValueRow(
                            label = "ISO",
                            value = iso,
                            monospaceValue = true,
                            onCopyClick = { onCopyValue(iso) },
                        )
                        PrismGroupedDivider()
                        PrismValueRow(
                            label = "ICCID",
                            value = "•••• $iccidLast",
                            monospaceValue = true,
                            onCopyClick = if (sim.iccId.isNotBlank()) ({ onCopyValue(sim.iccId) }) else null,
                        )
                        PrismGroupedDivider()
                        PrismValueRow(
                            label = stringResource(R.string.region_mainland_sim),
                            value = "",
                            trailingBadge = {
                                PrismStatusPill(
                                    label = stringResource(
                                        if (isDomesticSim) R.string.region_status_yes else R.string.region_status_no
                                    ),
                                    tone = if (isDomesticSim) StatusTone.Success else StatusTone.Neutral,
                                    compact = true,
                                )
                            },
                        )
                    }
                    PrismGroupedDivider()
                    PrismToggleRow(
                        title = stringResource(R.string.tiktok_network_fix),
                        subtitle = if (isDomesticSim) {
                            stringResource(R.string.tiktok_network_fix_desc)
                        } else {
                            stringResource(R.string.tiktok_network_fix_unavailable)
                        },
                        checked = tiktokEnabled && isDomesticSim,
                        enabled = featureSwitchesEnabled && isDomesticSim,
                        glyph = PrismGlyph.GlobeNetwork,
                        iconGroup = PrefixIconGroup.Data,
                        onCheckedChange = onTikTokFixChange,
                    )
                }
            }
        }

        // 3. APN Check & Apply
        item(key = "apn_tools") {
            val hasSingleSim = selectedSim != null && selectedSim.subId >= 0
            InsetGroupedSection(
                header = stringResource(R.string.apn_sim_title),
            ) {
                PrismActionRow(
                    title = stringResource(R.string.open_apn_settings),
                    showChevron = true,
                    glyph = PrismGlyph.ApnLink,
                    iconGroup = PrefixIconGroup.Connection,
                    onClick = onOpenApnSettings,
                )
                PrismGroupedDivider(hasPrefixIcon = true)
                PrismActionRow(
                    title = stringResource(R.string.apn_auto_apply),
                    enabled = hasSingleSim,
                    glyph = PrismGlyph.Bolt,
                    iconGroup = PrefixIconGroup.Data,
                    onClick = onPrepareApn,
                    trailingContent = {
                        PrismStatusPill(
                            label = stringResource(R.string.apn_confirm_apply),
                            tone = if (hasSingleSim) StatusTone.Primary else StatusTone.Neutral,
                            compact = true,
                        )
                    },
                )
            }
        }

        // 4. Network Verification Fix (Captive Portal) & Network Exit Check
        item(key = "network_tools") {
            InsetGroupedSection(
                header = stringResource(R.string.section_network_tools),
            ) {
                // Captive Portal Fix block
                CaptivePortalSectionItem(
                    shizukuStatus = shizukuStatus,
                    checking = checkingCaptivePortalStatus,
                    fixing = fixingCaptivePortal,
                    state = captivePortalFixState,
                    onFixCaptivePortal = onFixCaptivePortal,
                )
                PrismGroupedDivider()
                // Network Exit IP Bento block
                NetworkExitSectionItem(
                    checking = networkExitChecking,
                    status = networkExitStatus,
                    error = networkExitError,
                    onCheck = onCheckNetworkExit,
                    onCopyIp = onCopyValue,
                )
            }
        }

        // 5. Quick Settings Tiles (2x2 Connected Button Groups)
        item(key = "quick_tiles") {
            InsetGroupedSection(
                header = stringResource(R.string.qs_guide_title),
                footer = stringResource(R.string.qs_guide_desc),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PrismConnectedButtonGroup(
                        outerCorner = AppCorner.Md,
                        innerCorner = AppCorner.Sm,
                        height = 44.dp,
                        items = listOf(
                            ConnectedButtonItem(
                                label = stringResource(R.string.qs_add_volte_sim_1),
                                glyph = PrismGlyph.QuickTile,
                                onClick = {
                                    onAddQuickTile(
                                        SIM1VoLTETileService::class.java,
                                        R.string.qs_toggle_tile_title_sim_1,
                                    )
                                },
                            ),
                            ConnectedButtonItem(
                                label = stringResource(R.string.qs_add_ims_sim_1),
                                glyph = PrismGlyph.QuickTile,
                                onClick = {
                                    onAddQuickTile(
                                        SIM1IMSStatusTileService::class.java,
                                        R.string.qs_status_tile_title_sim_1,
                                    )
                                },
                            ),
                        ),
                    )
                    PrismConnectedButtonGroup(
                        outerCorner = AppCorner.Md,
                        innerCorner = AppCorner.Sm,
                        height = 44.dp,
                        items = listOf(
                            ConnectedButtonItem(
                                label = stringResource(R.string.qs_add_volte_sim_2),
                                glyph = PrismGlyph.QuickTile,
                                onClick = {
                                    onAddQuickTile(
                                        SIM2VoLTETileService::class.java,
                                        R.string.qs_toggle_tile_title_sim_2,
                                    )
                                },
                            ),
                            ConnectedButtonItem(
                                label = stringResource(R.string.qs_add_ims_sim_2),
                                glyph = PrismGlyph.QuickTile,
                                onClick = {
                                    onAddQuickTile(
                                        SIM2IMSStatusTileService::class.java,
                                        R.string.qs_status_tile_title_sim_2,
                                    )
                                },
                            ),
                        ),
                    )
                }
            }
        }

        // 6. Config Backups (with NullStatus empty state & context popup menu — zero trailing more buttons)
        item(key = "config_backups") {
            val canBackup = selectedSim != null && selectedSim.subId >= 0
            InsetGroupedSection(
                header = stringResource(R.string.config_backup_title),
                headerAction = {
                    PrismPillButton(
                        label = stringResource(R.string.config_backup_action),
                        enabled = canBackup,
                        primary = true,
                        height = 34.dp,
                        onClick = onBackupConfig,
                    )
                },
                footer = if (canBackup) {
                    stringResource(R.string.config_backup_desc, selectedSim.showTitle)
                } else {
                    stringResource(R.string.select_single_sim)
                },
            ) {
                if (configBackups.isEmpty()) {
                    NullStatus(
                        glyph = PrismGlyph.BackupArchive,
                        title = stringResource(R.string.config_backup_empty),
                        compact = true,
                        variantSeed = 2,
                    )
                } else {
                    configBackups.forEachIndexed { index, backup ->
                        BackupRowItem(
                            backup = backup,
                            onRestore = { onRestoreBackup(backup) },
                            onDelete = { onDeleteBackup(backup) },
                        )
                        if (index < configBackups.lastIndex) {
                            PrismGroupedDivider(hasPrefixIcon = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CaptivePortalSectionItem(
    shizukuStatus: ShizukuStatus,
    checking: Boolean,
    fixing: Boolean,
    state: MainViewModel.CaptivePortalFixState?,
    onFixCaptivePortal: () -> Unit,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val horizontalInset = prismHorizontalInset()

    val isReady = shizukuStatus == ShizukuStatus.READY
    val mode = state?.mode ?: MainViewModel.CaptivePortalFixMode.NEED_FIX
    val buttonEnabled = isReady && !fixing && !checking && mode != MainViewModel.CaptivePortalFixMode.NORMAL

    val statusTextRes = when {
        checking -> R.string.captive_portal_fix_status_checking
        mode == MainViewModel.CaptivePortalFixMode.CAN_RESTORE -> R.string.captive_portal_fix_status_restorable
        mode == MainViewModel.CaptivePortalFixMode.NORMAL -> R.string.captive_portal_fix_status_normal
        else -> R.string.captive_portal_fix_status_need_fix
    }
    val actionTextRes = when {
        fixing && mode == MainViewModel.CaptivePortalFixMode.CAN_RESTORE -> R.string.captive_portal_restore_running
        fixing -> R.string.captive_portal_fix_running
        checking -> R.string.captive_portal_fix_checking
        mode == MainViewModel.CaptivePortalFixMode.CAN_RESTORE -> R.string.captive_portal_fix_restore_action
        mode == MainViewModel.CaptivePortalFixMode.NORMAL -> R.string.captive_portal_fix_normal_action
        else -> R.string.captive_portal_fix_action
    }
    val pillTone = when {
        checking -> StatusTone.Neutral
        mode == MainViewModel.CaptivePortalFixMode.NORMAL -> StatusTone.Success
        mode == MainViewModel.CaptivePortalFixMode.CAN_RESTORE -> StatusTone.Primary
        else -> StatusTone.Warning
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalInset, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.captive_portal_fix_title),
                style = typo.bodyEmphasized,
                color = colors.onSurface,
            )
            PrismStatusPill(
                label = stringResource(actionTextRes),
                tone = pillTone,
                compact = true,
            )
        }
        Text(
            text = stringResource(statusTextRes),
            style = typo.footnote,
            color = colors.onSurfaceVariant,
        )
        PrismPillButton(
            label = stringResource(actionTextRes),
            glyph = if (mode == MainViewModel.CaptivePortalFixMode.CAN_RESTORE) {
                PrismGlyph.RestoreClock
            } else {
                PrismGlyph.ShieldCheck
            },
            enabled = buttonEnabled,
            primary = mode != MainViewModel.CaptivePortalFixMode.CAN_RESTORE,
            onClick = onFixCaptivePortal,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun NetworkExitSectionItem(
    checking: Boolean,
    status: NetworkExitStatus?,
    error: String?,
    onCheck: () -> Unit,
    onCopyIp: (String) -> Unit,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val horizontalInset = prismHorizontalInset()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalInset, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.network_exit_title),
                    style = typo.bodyEmphasized,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.network_exit_desc),
                    style = typo.footnote,
                    color = colors.onSurfaceVariant,
                )
            }
            PrismPillButton(
                label = stringResource(
                    if (checking) R.string.network_exit_checking else R.string.network_exit_action
                ),
                enabled = !checking,
                primary = status == null,
                height = 38.dp,
                onClick = onCheck,
            )
        }

        if (checking) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(SuperellipseShape.Full),
                color = colors.primary,
                trackColor = colors.inset,
            )
        }

        if (error != null) {
            Text(
                text = stringResource(R.string.network_exit_failed, error),
                style = typo.footnote,
                color = colors.error,
            )
        }

        if (status != null) {
            SurfaceScope(level = SurfaceLevel.Block) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SuperellipseShape.DashboardInset)
                        .background(colors.block)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Tap-to-copy large monospace IP address (DESIGN.md Section 3.1 & 10.1)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SuperellipseShape.Sm)
                            .prismInkClickable { onCopyIp(status.ip) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = status.ip,
                            style = typo.title3Emphasized.technicalMono(),
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        PrismStatusPill(
                            label = status.ipVersion,
                            tone = StatusTone.Neutral,
                            compact = true,
                        )
                    }

                    val region = listOf(status.country, status.region, status.city)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    if (region.isNotBlank()) {
                        Text(
                            text = region,
                            style = typo.footnoteEmphasized,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = status.org,
                            style = typo.caption1,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val risky = status.risk.contains("VPN", ignoreCase = true) ||
                            status.risk.contains("机房")
                        PrismStatusPill(
                            label = status.risk,
                            tone = if (risky) StatusTone.Warning else StatusTone.Success,
                            compact = true,
                        )
                    }

                    // 3-column reachability bento row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ReachabilityChip(
                            name = "Google",
                            reachable = status.googleReachable,
                            modifier = Modifier.weight(1f),
                        )
                        ReachabilityChip(
                            name = "TikTok",
                            reachable = status.tiktokReachable,
                            modifier = Modifier.weight(1f),
                        )
                        ReachabilityChip(
                            name = "204",
                            reachable = status.captivePortalReachable,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReachabilityChip(
    name: String,
    reachable: Boolean?,
    modifier: Modifier = Modifier,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography
    val dotColor = when (reachable) {
        true -> colors.successFill
        false -> colors.errorFill
        null -> colors.onSurfaceVariant.copy(alpha = 0.45f)
    }
    val statusText = when (reachable) {
        true -> "OK"
        false -> "FAIL"
        null -> "N/A"
    }

    Row(
        modifier = modifier
            .clip(SuperellipseShape.Sm)
            .background(colors.inset)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(SuperellipseShape.Full)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text(
            text = "$name $statusText",
            style = typo.caption2Emphasized.technicalMono(),
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BackupRowItem(
    backup: ConfigBackupSnapshot,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember(backup.id) { mutableStateOf(false) }
    val timeText = remember(backup.createdAtMillis) {
        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(backup.createdAtMillis))
    }
    val mccMnc = "${backup.mcc.ifBlank { "-" }}/${backup.mnc.ifBlank { "-" }}"

    Box(modifier = Modifier.fillMaxWidth()) {
        PrismActionRow(
            title = backup.name,
            subtitle = "$timeText · MCC/MNC $mccMnc",
            glyph = PrismGlyph.BackupArchive,
            iconGroup = PrefixIconGroup.System,
            showChevron = true,
            onClick = { menuExpanded = true },
            onLongClick = { menuExpanded = true },
        )

        Box(modifier = Modifier.align(Alignment.BottomEnd).padding(end = prismHorizontalInset())) {
            PrismPopupMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                items = listOf(
                    PrismMenuItem(
                        label = stringResource(R.string.config_backup_restore),
                        glyph = PrismGlyph.RestoreClock,
                        onClick = onRestore,
                    ),
                    PrismMenuItem(
                        label = stringResource(R.string.config_backup_delete),
                        glyph = PrismGlyph.Trash,
                        destructive = true,
                        dividerBefore = true,
                        onClick = onDelete,
                    ),
                ),
            )
        }
    }
}
