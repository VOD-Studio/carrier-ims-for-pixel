package io.github.vvb2060.ims.ui

import android.app.DownloadManager
import android.app.StatusBarManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Icon as AndroidIcon
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.widget.Toast
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.vvb2060.ims.BuildConfig
import io.github.vvb2060.ims.R
import io.github.vvb2060.ims.UpdateApkCleanup
import io.github.vvb2060.ims.model.ApnDraftConfig
import io.github.vvb2060.ims.model.ConfigBackupSnapshot
import io.github.vvb2060.ims.model.Feature
import io.github.vvb2060.ims.model.FeatureValue
import io.github.vvb2060.ims.model.FeatureValueType
import io.github.vvb2060.ims.model.NetworkExitStatus
import io.github.vvb2060.ims.model.ShizukuStatus
import io.github.vvb2060.ims.model.SimSelection
import io.github.vvb2060.ims.model.SupportRules
import io.github.vvb2060.ims.model.SystemInfo
import io.github.vvb2060.ims.privileged.ImsModifier
import io.github.vvb2060.ims.ui.prism.ListTextDensity
import io.github.vvb2060.ims.ui.prism.ListTextScope
import io.github.vvb2060.ims.ui.prism.PrismAlertDialog
import io.github.vvb2060.ims.ui.prism.PrismBarAction
import io.github.vvb2060.ims.ui.prism.PrismGlyph
import io.github.vvb2060.ims.ui.prism.PrismMenuItem
import io.github.vvb2060.ims.ui.prism.PrismNavDestination
import io.github.vvb2060.ims.ui.prism.PrismPopupMenu
import io.github.vvb2060.ims.ui.prism.PrismTopBar
import io.github.vvb2060.ims.ui.prism.PrismValueRow
import io.github.vvb2060.ims.ui.prism.ResponsivePrismScaffold
import io.github.vvb2060.ims.ui.prism.SuperellipseShape
import io.github.vvb2060.ims.ui.screens.AboutTabScreen
import io.github.vvb2060.ims.ui.screens.DiagnosticsBottomSheet
import io.github.vvb2060.ims.ui.screens.ExtraTabScreen
import io.github.vvb2060.ims.ui.screens.ImsTabScreen
import io.github.vvb2060.ims.ui.theme.PrismTheme
import io.github.vvb2060.ims.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

private val REPO_SLUG = BuildConfig.GITHUB_REPO
private val REPO_NAME = REPO_SLUG.substringAfter('/', "carrier-ims-for-pixel")
private val REPO_URL = "https://github.com/$REPO_SLUG"
private val REPO_ISSUE_URL = "$REPO_URL/issues/new"
private val RELEASES_LATEST_API_URL = "https://api.github.com/repos/$REPO_SLUG/releases/latest"
private val RELEASES_LIST_API_URL = "https://api.github.com/repos/$REPO_SLUG/releases?per_page=1"
private const val UPDATE_APK_MIME_TYPE = "application/vnd.android.package-archive"
private const val UNKNOWN_INSTALLER_SOURCE_SETTINGS_SCHEME = "package:"
private val VERSION_DISPLAY_WITH_REV_REGEX = Regex("""\d+\.\d+\.\d+\.[rd]\d+""")
private val VERSION_DISPLAY_REGEX = Regex("""\d+\.\d+\.\d+""")

private data class ReleaseInfo(
    val version: String,
    val downloadUrl: String,
    val releaseNotes: String,
)

private sealed interface ReleaseFetchResult {
    data class Available(val release: ReleaseInfo) : ReleaseFetchResult
    data object NoRelease : ReleaseFetchResult
    data class Failed(val message: String) : ReleaseFetchResult
}

private data class UpdateDialogState(
    val currentVersion: String,
    val latest: ReleaseInfo,
)

private enum class CaptivePortalAction {
    FIX,
    RESTORE,
    NONE,
}

private enum class MainTab(
    val labelRes: Int,
    val glyph: PrismGlyph,
) {
    IMS(R.string.tab_ims, PrismGlyph.SignalIms),
    EXTRA(R.string.tab_extra, PrismGlyph.Toolkit),
    ABOUT(R.string.tab_about, PrismGlyph.AboutInfo),
}

private fun isChinaDomesticSim(sim: SimSelection?): Boolean {
    if (sim == null || sim.subId < 0) return false
    val iccId = sim.iccId.trim()
    if (iccId.startsWith("8986")) return true
    val mcc = sim.mcc.filter { it.isDigit() }.take(3)
    return mcc == "460"
}

private fun displayCountryIso(sim: SimSelection): String {
    val rawIso = sim.countryIso.trim()
    if (rawIso.length == 2 && rawIso.all { it.isLetter() }) {
        return rawIso.lowercase(Locale.US)
    }
    val mcc = sim.mcc.filter { it.isDigit() }.take(3)
    val mccInt = mcc.toIntOrNull()
    val derivedIso = when {
        mcc == "460" -> "cn"
        mcc == "454" -> "hk"
        mcc == "466" -> "tw"
        mccInt != null && mccInt in 310..316 -> "us"
        mccInt != null && mccInt in 440..441 -> "jp"
        mccInt != null && mccInt in 234..235 -> "gb"
        mcc == "450" -> "kr"
        mcc == "525" -> "sg"
        else -> null
    }
    return derivedIso ?: rawIso.ifBlank { "-" }
}

private fun toDisplayVersion(rawVersion: String?): String {
    val text = rawVersion?.trim().orEmpty()
    if (text.isBlank()) return ""
    val normalized = text.removePrefix("v")
    return VERSION_DISPLAY_WITH_REV_REGEX.find(normalized)?.value
        ?: VERSION_DISPLAY_REGEX.find(normalized)?.value
        ?: normalized
}

private fun defaultFeatureValue(feature: Feature): FeatureValue {
    return FeatureValue(feature.defaultValue, feature.valueType)
}

private fun buildCompleteFeatureMap(source: Map<Feature, FeatureValue>): LinkedHashMap<Feature, FeatureValue> {
    val completed = linkedMapOf<Feature, FeatureValue>()
    Feature.entries.forEach { feature ->
        completed[feature] = source[feature] ?: defaultFeatureValue(feature)
    }
    return completed
}

private fun openApnSettings(context: Context, selectedSim: SimSelection?) {
    val subId = selectedSim?.subId ?: -1
    if (subId < 0) {
        Toast.makeText(context, R.string.select_single_sim, Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(Settings.ACTION_APN_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        .putExtra(Settings.EXTRA_SUB_ID, subId)
        .putExtra(SubscriptionManager.EXTRA_SUBSCRIPTION_INDEX, subId)
        .putExtra("sub_id", subId)
        .putExtra("subscription", subId)
    if (intent.resolveActivity(context.packageManager) == null) {
        Toast.makeText(context, R.string.apn_settings_open_failed, Toast.LENGTH_LONG).show()
        return
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, R.string.apn_settings_open_failed, Toast.LENGTH_LONG).show()
    }
}

private fun requestAddQuickSettingsTile(
    context: Context,
    tileClass: Class<*>,
    label: String,
) {
    val statusBarManager = context.getSystemService(StatusBarManager::class.java)
    if (statusBarManager == null) {
        Toast.makeText(context, R.string.qs_tile_add_failed, Toast.LENGTH_LONG).show()
        return
    }
    runCatching {
        statusBarManager.requestAddTileService(
            ComponentName(context, tileClass),
            label,
            AndroidIcon.createWithResource(context, R.mipmap.ic_launcher),
            context.mainExecutor,
        ) { resultCode ->
            val messageRes = when (resultCode) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> R.string.qs_tile_added
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> R.string.qs_tile_already_added
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> R.string.qs_tile_not_added
                else -> R.string.qs_tile_add_failed
            }
            Toast.makeText(context, messageRes, Toast.LENGTH_SHORT).show()
        }
    }.onFailure {
        Toast.makeText(context, R.string.qs_tile_add_failed, Toast.LENGTH_LONG).show()
    }
}

private fun syncFeatureState(
    target: MutableMap<Feature, FeatureValue>,
    source: Map<Feature, FeatureValue>,
) {
    target.clear()
    target.putAll(buildCompleteFeatureMap(source))
}

private fun buildIssueBody(
    context: Context,
    systemInfo: SystemInfo,
    shizukuStatus: ShizukuStatus,
    issueFailureLogs: String,
): String {
    val shizukuStatusText = when (shizukuStatus) {
        ShizukuStatus.CHECKING -> context.getString(R.string.shizuku_checking)
        ShizukuStatus.NOT_RUNNING -> context.getString(R.string.shizuku_not_running)
        ShizukuStatus.NO_PERMISSION -> context.getString(R.string.shizuku_no_permission)
        ShizukuStatus.READY -> context.getString(R.string.shizuku_ready)
        else -> "UNKNOWN"
    }
    return buildString {
        appendLine("App Version: ${systemInfo.appVersionName}")
        appendLine("Device Model: ${systemInfo.deviceModel}")
        appendLine("Android Version: ${systemInfo.androidVersion}")
        appendLine("Patch Date: ${systemInfo.securityPatchVersion}")
        appendLine("Shizuku Status: $shizukuStatusText")
        if (issueFailureLogs.isNotBlank()) {
            appendLine()
            appendLine("Switch Failure Logs:")
            append(issueFailureLogs)
        }
    }.trim()
}

private fun dumpValueText(value: Any?): String {
    return when (value) {
        null -> "null"
        is IntArray -> value.joinToString(prefix = "[", postfix = "]")
        is LongArray -> value.joinToString(prefix = "[", postfix = "]")
        is DoubleArray -> value.joinToString(prefix = "[", postfix = "]")
        is BooleanArray -> value.joinToString(prefix = "[", postfix = "]")
        is Array<*> -> value.joinToString(prefix = "[", postfix = "]")
        else -> value.toString()
    }
}

@Suppress("DEPRECATION")
private fun buildEditableConfigSnapshotText(
    selectedSim: SimSelection,
    featureMap: Map<Feature, FeatureValue>,
    countryMccInput: String,
    resolvedCountryIsoForApply: String?,
    bundleForApply: Bundle,
    captivePortalState: MainViewModel.CaptivePortalFixState?,
): String {
    val sortedBundleKeys = bundleForApply.keySet().sorted()
    return buildString {
        appendLine("[selected_sim]")
        appendLine("sim.show_title=${selectedSim.showTitle}")
        appendLine("sim.sub_id=${selectedSim.subId}")
        appendLine("sim.slot_index=${selectedSim.simSlotIndex}")
        appendLine("sim.current_mcc=${selectedSim.mcc}")
        appendLine("sim.current_mnc=${selectedSim.mnc}")
        appendLine("sim.current_iso=${selectedSim.countryIso}")
        appendLine()

        appendLine("[feature_inputs]")
        Feature.entries.forEach { feature ->
            val value = featureMap[feature]?.data ?: feature.defaultValue
            appendLine("feature.${feature.name.lowercase(Locale.US)}=${dumpValueText(value)}")
        }
        appendLine("input.country_mcc=$countryMccInput")
        appendLine("apply.country_iso_resolved=${resolvedCountryIsoForApply ?: ""}")
        appendLine()

        appendLine("[carrier_config_bundle_for_apply]")
        if (sortedBundleKeys.isEmpty()) {
            appendLine("(empty)")
        } else {
            sortedBundleKeys.forEach { key ->
                appendLine("$key=${dumpValueText(bundleForApply.get(key))}")
            }
        }
        appendLine()

        appendLine("[network_verification]")
        if (captivePortalState == null) {
            appendLine("captive_portal.mode=unknown")
            appendLine("captive_portal.http_url=")
            appendLine("captive_portal.https_url=")
        } else {
            appendLine("captive_portal.mode=${captivePortalState.mode}")
            appendLine("captive_portal.http_url=${captivePortalState.httpUrl}")
            appendLine("captive_portal.https_url=${captivePortalState.httpsUrl}")
        }
    }.trim()
}

class MainActivity : BaseActivity() {
    private val viewModel: MainViewModel by viewModels()
    private var pendingUpdateDownloadId: Long = -1L
    private var pendingUpdateFileName: String? = null
    private var pendingUpdateTargetVersion: String? = null
    private var updateReceiverRegistered = false
    private val updateDownloadReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
            val downloadId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
            if (downloadId == -1L || downloadId != pendingUpdateDownloadId) return
            pendingUpdateDownloadId = -1L
            handleUpdateDownloadComplete(downloadId)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        registerReceiver(updateDownloadReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        updateReceiverRegistered = true
    }

    @Composable
    override fun Content() {
        val context = LocalContext.current

        val systemInfo by viewModel.systemInfo.collectAsStateWithLifecycle()
        val shizukuStatus by viewModel.shizukuStatus.collectAsStateWithLifecycle()
        val allSimList by viewModel.allSimList.collectAsStateWithLifecycle()
        val issueFailureLogs by viewModel.issueFailureLogs.collectAsStateWithLifecycle()
        val uriHandler = LocalUriHandler.current
        val clipboardManager = context.getSystemService(ClipboardManager::class.java)

        val scope = rememberCoroutineScope()
        var selectedTab by remember { mutableStateOf(MainTab.IMS) }
        var selectedSim by remember { mutableStateOf<SimSelection?>(null) }
        var showShizukuUpdateDialog by remember { mutableStateOf(false) }
        var pendingAutoSelectSimAfterReady by remember { mutableStateOf(false) }
        val imsRegistrationStatusMap = remember { mutableStateMapOf<Int, Boolean?>() }
        val imsRegistrationLoadingMap = remember { mutableStateMapOf<Int, Boolean>() }
        var applyingConfiguration by remember { mutableStateOf(false) }
        var checkingUpdate by remember { mutableStateOf(false) }
        var hasUpdateAvailable by remember { mutableStateOf(false) }
        var latestAvailableVersion by remember { mutableStateOf<String?>(null) }
        var fixingCaptivePortal by remember { mutableStateOf(false) }
        var checkingCaptivePortalStatus by remember { mutableStateOf(false) }
        var captivePortalFixState by remember { mutableStateOf<MainViewModel.CaptivePortalFixState?>(null) }
        var updateDialogState by remember { mutableStateOf<UpdateDialogState?>(null) }
        var showDiagnosticsSheet by remember { mutableStateOf(false) }
        var diagnosticsRunning by remember { mutableStateOf(false) }
        var diagnosticsJob by remember { mutableStateOf<Job?>(null) }
        var showImsToolsMenu by remember { mutableStateOf(false) }
        var showRestoreDefaultDialog by remember { mutableStateOf(false) }
        var networkExitChecking by remember { mutableStateOf(false) }
        var networkExitStatus by remember { mutableStateOf<NetworkExitStatus?>(null) }
        var networkExitError by remember { mutableStateOf<String?>(null) }
        var apnDraft by remember { mutableStateOf<ApnDraftConfig?>(null) }
        var apnDraftSim by remember { mutableStateOf<SimSelection?>(null) }
        var applyingApn by remember { mutableStateOf(false) }
        var configBackups by remember { mutableStateOf<List<ConfigBackupSnapshot>>(emptyList()) }
        var pendingBackupRestore by remember { mutableStateOf<ConfigBackupSnapshot?>(null) }
        var pendingBackupRestoreSim by remember { mutableStateOf<SimSelection?>(null) }
        val diagnosticsLines = remember { mutableStateListOf<String>() }
        val featureSwitches = remember { mutableStateMapOf<Feature, FeatureValue>() }
        val committedFeatureSwitches = remember { mutableStateMapOf<Feature, FeatureValue>() }
        val countryMccDraftBySubId = remember { mutableStateMapOf<Int, String>() }
        val committedCountryMccBySubId = remember { mutableStateMapOf<Int, String>() }

        val copyToClipboard: (String) -> Unit = { value ->
            if (value.isNotBlank()) {
                clipboardManager?.setPrimaryClip(ClipData.newPlainText("carrier_ims", value))
                Toast.makeText(context, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
            }
        }

        val submitIssueAction: () -> Unit = {
            val issueBody = buildIssueBody(
                context = context,
                systemInfo = systemInfo,
                shizukuStatus = shizukuStatus,
                issueFailureLogs = issueFailureLogs,
            )
            clipboardManager?.setPrimaryClip(
                ClipData.newPlainText("turboims_issue_info", issueBody)
            )
            Toast.makeText(context, R.string.issue_info_copied, Toast.LENGTH_SHORT).show()
            uriHandler.openUri(REPO_ISSUE_URL)
        }

        LaunchedEffect(shizukuStatus) {
            if (shizukuStatus == ShizukuStatus.NEED_UPDATE) {
                showShizukuUpdateDialog = true
            }
            pendingAutoSelectSimAfterReady = shizukuStatus == ShizukuStatus.READY
            if (shizukuStatus == ShizukuStatus.READY) {
                checkingCaptivePortalStatus = true
                captivePortalFixState = viewModel.queryCaptivePortalFixState()
                checkingCaptivePortalStatus = false
            } else {
                checkingCaptivePortalStatus = false
                captivePortalFixState = null
            }
        }

        LaunchedEffect(Unit) {
            if (checkingUpdate) return@LaunchedEffect
            checkingUpdate = true
            val currentVersion = BuildConfig.VERSION_NAME
            val result = fetchLatestReleaseInfo()
            checkingUpdate = false
            val release = (result as? ReleaseFetchResult.Available)?.release
            hasUpdateAvailable = release != null && isVersionNewer(release.version, currentVersion)
            latestAvailableVersion = if (hasUpdateAvailable) release?.version else null
        }

        LaunchedEffect(Unit) {
            configBackups = viewModel.loadConfigBackups()
        }

        LaunchedEffect(allSimList) {
            val validSubIds = allSimList.filter { it.subId >= 0 }.map { it.subId }.toSet()
            imsRegistrationStatusMap.keys.toList()
                .filterNot { validSubIds.contains(it) }
                .forEach { imsRegistrationStatusMap.remove(it) }
            imsRegistrationLoadingMap.keys.toList()
                .filterNot { validSubIds.contains(it) }
                .forEach { imsRegistrationLoadingMap.remove(it) }
            countryMccDraftBySubId.keys.toList()
                .filterNot { validSubIds.contains(it) }
                .forEach { countryMccDraftBySubId.remove(it) }
            committedCountryMccBySubId.keys.toList()
                .filterNot { validSubIds.contains(it) }
                .forEach { committedCountryMccBySubId.remove(it) }
            val currentSelected = selectedSim
            if (currentSelected == null) {
                selectedSim = allSimList.firstOrNull()
                return@LaunchedEffect
            }
            val stillExists = allSimList.any {
                it.subId == currentSelected.subId && it.simSlotIndex == currentSelected.simSlotIndex
            }
            if (!stillExists) {
                selectedSim = allSimList.firstOrNull()
            }
        }

        LaunchedEffect(allSimList, pendingAutoSelectSimAfterReady) {
            if (!pendingAutoSelectSimAfterReady) return@LaunchedEffect
            val firstSingleSim = allSimList.firstOrNull { it.subId >= 0 } ?: return@LaunchedEffect
            if (selectedSim == null || selectedSim?.subId == -1) {
                selectedSim = firstSingleSim
            }
            pendingAutoSelectSimAfterReady = false
        }

        LaunchedEffect(selectedSim, shizukuStatus, allSimList) {
            val currentSelected = selectedSim ?: return@LaunchedEffect
            committedFeatureSwitches.clear()
            val currentConfig = if (shizukuStatus == ShizukuStatus.READY && currentSelected.subId >= 0) {
                viewModel.loadCurrentConfiguration(currentSelected.subId)
            } else {
                null
            }
            if (currentConfig != null) {
                committedFeatureSwitches.putAll(currentConfig)
            } else {
                val savedConfig = viewModel.loadConfiguration(currentSelected.subId)
                if (savedConfig != null) {
                    committedFeatureSwitches.putAll(savedConfig)
                } else {
                    committedFeatureSwitches.putAll(viewModel.loadDefaultPreferences())
                }
            }
            syncFeatureState(featureSwitches, committedFeatureSwitches)
            if (currentSelected.subId >= 0) {
                val savedMcc = viewModel.loadSavedCountryMccOverride(currentSelected.subId)
                countryMccDraftBySubId[currentSelected.subId] = savedMcc
                committedCountryMccBySubId[currentSelected.subId] = savedMcc
                imsRegistrationStatusMap[currentSelected.subId] =
                    if (shizukuStatus == ShizukuStatus.READY) {
                        viewModel.readImsRegistrationStatus(currentSelected.subId)
                    } else {
                        null
                    }
            } else {
                allSimList.filter { it.subId >= 0 }.forEach { sim ->
                    imsRegistrationStatusMap[sim.subId] =
                        if (shizukuStatus == ShizukuStatus.READY) {
                            viewModel.readImsRegistrationStatus(sim.subId)
                        } else {
                            null
                        }
                }
            }
        }

        val handleFeatureSwitchChange: (SimSelection?, Feature, FeatureValue) -> Unit =
            handleFeatureSwitchChange@{ targetSim, feature, value ->
                when (feature.valueType) {
                    FeatureValueType.STRING -> {
                        featureSwitches[feature] = value
                    }

                    FeatureValueType.BOOLEAN -> {
                        val sim = targetSim
                        val previousUiValue = featureSwitches[feature] ?: defaultFeatureValue(feature)
                        val previousCommittedValue =
                            committedFeatureSwitches[feature] ?: defaultFeatureValue(feature)
                        featureSwitches[feature] = value
                        committedFeatureSwitches[feature] = value
                        if (applyingConfiguration) {
                            featureSwitches[feature] = previousUiValue
                            committedFeatureSwitches[feature] = previousCommittedValue
                            return@handleFeatureSwitchChange
                        }
                        if (sim == null || shizukuStatus != ShizukuStatus.READY) {
                            featureSwitches[feature] = previousUiValue
                            committedFeatureSwitches[feature] = previousCommittedValue
                            Toast.makeText(
                                context,
                                R.string.shizuku_not_running_msg,
                                Toast.LENGTH_LONG,
                            ).show()
                            return@handleFeatureSwitchChange
                        }
                        scope.launch {
                            applyingConfiguration = true
                            try {
                                val resultMsg = viewModel.onApplyConfiguration(
                                    sim,
                                    buildCompleteFeatureMap(committedFeatureSwitches),
                                    countryMccOverride = sim.subId
                                        .takeIf { it >= 0 }
                                        ?.let { countryMccDraftBySubId[it].orEmpty() },
                                )
                                if (resultMsg != null) {
                                    if ((value.data as? Boolean) == true) {
                                        viewModel.appendSwitchFailureLog(
                                            action = feature.name,
                                            subId = sim.subId.takeIf { it >= 0 },
                                            stage = "apply_switch_enable",
                                            backendMessage = resultMsg,
                                        )
                                    }
                                    featureSwitches[feature] = previousUiValue
                                    committedFeatureSwitches[feature] = previousCommittedValue
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.config_failed, resultMsg),
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                            } finally {
                                applyingConfiguration = false
                            }
                        }
                    }
                }
            }

        val refreshAllAction: () -> Unit = {
            viewModel.updateShizukuStatus()
            if (shizukuStatus == ShizukuStatus.READY) {
                scope.launch {
                    val hasValidSim = viewModel.refreshSimListNow()
                    val currentSim = selectedSim
                    if (currentSim != null && currentSim.subId >= 0) {
                        imsRegistrationStatusMap[currentSim.subId] =
                            viewModel.readImsRegistrationStatus(currentSim.subId)
                    }
                    if (selectedTab == MainTab.EXTRA) {
                        checkingCaptivePortalStatus = true
                        captivePortalFixState = viewModel.queryCaptivePortalFixState()
                        checkingCaptivePortalStatus = false
                    }
                    val messageRes = if (hasValidSim) {
                        R.string.sim_list_refresh
                    } else {
                        R.string.sim_list_refresh_failed_restart_shizuku
                    }
                    val duration = if (hasValidSim) Toast.LENGTH_SHORT else Toast.LENGTH_LONG
                    Toast.makeText(context, messageRes, duration).show()
                }
            }
        }

        val checkUpdateAction: () -> Unit = checkUpdate@{
            if (checkingUpdate) return@checkUpdate
            scope.launch {
                checkingUpdate = true
                Toast.makeText(context, R.string.update_checking, Toast.LENGTH_SHORT).show()
                val currentVersion = BuildConfig.VERSION_NAME
                val result = fetchLatestReleaseInfo()
                checkingUpdate = false
                when (result) {
                    is ReleaseFetchResult.NoRelease -> {
                        hasUpdateAvailable = false
                        latestAvailableVersion = null
                        Toast.makeText(context, R.string.update_no_release, Toast.LENGTH_SHORT).show()
                        return@launch
                    }

                    is ReleaseFetchResult.Failed -> {
                        hasUpdateAvailable = false
                        latestAvailableVersion = null
                        Toast.makeText(
                            context,
                            this@MainActivity.getString(R.string.update_check_failed, result.message),
                            Toast.LENGTH_LONG,
                        ).show()
                        return@launch
                    }

                    is ReleaseFetchResult.Available -> {
                        val release = result.release
                        if (!isVersionNewer(release.version, currentVersion)) {
                            hasUpdateAvailable = false
                            latestAvailableVersion = null
                            Toast.makeText(context, R.string.update_latest, Toast.LENGTH_SHORT).show()
                            return@launch
                        }
                        hasUpdateAvailable = true
                        latestAvailableVersion = release.version
                        updateDialogState = UpdateDialogState(
                            currentVersion = currentVersion,
                            latest = release,
                        )
                    }
                }
            }
        }

        val openLogcatAction: () -> Unit = {
            startActivity(Intent(this@MainActivity, LogcatActivity::class.java))
        }

        val dumpConfigAction: () -> Unit = dumpConfig@{
            val sim = selectedSim
            if (sim == null || sim.subId < 0) {
                Toast.makeText(context, R.string.select_single_sim, Toast.LENGTH_SHORT).show()
                return@dumpConfig
            }
            scope.launch {
                val mapToDump = buildCompleteFeatureMap(featureSwitches)
                val resolvedCountryIso = viewModel.resolveCountryIsoOverridePreview(sim, mapToDump)
                val bundleForApply = ImsModifier.buildBundle(
                    carrierName = null,
                    countryISO = resolvedCountryIso,
                    countryMcc = null,
                    countryMncHint = sim.mnc,
                    enableVoLTE = (mapToDump[Feature.VOLTE]?.data ?: true) as Boolean,
                    enableVoWiFi = (mapToDump[Feature.VOWIFI]?.data ?: true) as Boolean,
                    enableVT = (mapToDump[Feature.VT]?.data ?: true) as Boolean,
                    enableVoNR = (mapToDump[Feature.VONR]?.data ?: true) as Boolean,
                    enableCrossSIM = (mapToDump[Feature.CROSS_SIM]?.data ?: true) as Boolean,
                    enableUT = (mapToDump[Feature.UT]?.data ?: true) as Boolean,
                    enable5GNR = (mapToDump[Feature.FIVE_G_NR]?.data ?: true) as Boolean,
                    enable5GThreshold = (mapToDump[Feature.FIVE_G_THRESHOLDS]?.data ?: true) as Boolean,
                    enable5GPlusIcon = (mapToDump[Feature.FIVE_G_PLUS_ICON]?.data ?: true) as Boolean,
                    enableShow4GForLTE = (mapToDump[Feature.SHOW_4G_FOR_LTE]?.data ?: false) as Boolean,
                )
                val snapshotText = buildEditableConfigSnapshotText(
                    selectedSim = sim,
                    featureMap = mapToDump,
                    countryMccInput = countryMccDraftBySubId[sim.subId].orEmpty(),
                    resolvedCountryIsoForApply = resolvedCountryIso,
                    bundleForApply = bundleForApply,
                    captivePortalState = captivePortalFixState ?: viewModel.queryCaptivePortalFixState(),
                )
                startActivity(
                    Intent(this@MainActivity, DumpActivity::class.java)
                        .putExtra(DumpActivity.EXTRA_SUB_ID, sim.subId)
                        .putExtra(DumpActivity.EXTRA_PRESET_TEXT, snapshotText)
                )
            }
        }

        val runDiagnosticsAction: () -> Unit = runDiag@{
            val sim = selectedSim
            if (sim == null || sim.subId < 0) {
                Toast.makeText(context, R.string.select_single_sim, Toast.LENGTH_SHORT).show()
                return@runDiag
            }
            if (shizukuStatus != ShizukuStatus.READY) {
                Toast.makeText(context, R.string.shizuku_not_running_msg, Toast.LENGTH_LONG).show()
                return@runDiag
            }
            diagnosticsJob?.cancel()
            diagnosticsLines.clear()
            showDiagnosticsSheet = true
            diagnosticsRunning = true
            diagnosticsJob = scope.launch {
                try {
                    val appMapSnapshot = buildCompleteFeatureMap(featureSwitches)
                    viewModel.runShizukuDiagnostics(
                        selectedSim = sim,
                        visibleSimList = allSimList,
                        appFeatureMap = appMapSnapshot,
                    ).collect { line ->
                        diagnosticsLines.add(line)
                    }
                } catch (t: Throwable) {
                    diagnosticsLines.add("❌ 诊断异常：${t.javaClass.simpleName} (${t.message ?: "unknown"})")
                    Toast.makeText(context, R.string.diagnostics_failed, Toast.LENGTH_LONG).show()
                } finally {
                    diagnosticsRunning = false
                }
            }
        }

        val resetFeaturesAction: () -> Unit = reset@{
            val sim = selectedSim
            if (sim == null || sim.subId < 0) {
                Toast.makeText(context, R.string.select_single_sim, Toast.LENGTH_SHORT).show()
                return@reset
            }
            if (shizukuStatus != ShizukuStatus.READY) {
                Toast.makeText(context, R.string.shizuku_not_running_msg, Toast.LENGTH_LONG).show()
                return@reset
            }
            if (applyingConfiguration) return@reset
            scope.launch {
                applyingConfiguration = true
                try {
                    val success = viewModel.onResetConfiguration(sim)
                    if (!success) return@launch
                    val currentConfig = viewModel.loadCurrentConfiguration(sim.subId)
                    if (currentConfig != null) {
                        syncFeatureState(committedFeatureSwitches, currentConfig)
                        syncFeatureState(featureSwitches, committedFeatureSwitches)
                        countryMccDraftBySubId[sim.subId] = viewModel.loadSavedCountryMccOverride(sim.subId)
                        committedCountryMccBySubId[sim.subId] = countryMccDraftBySubId[sim.subId].orEmpty()
                        imsRegistrationStatusMap[sim.subId] = viewModel.readImsRegistrationStatus(sim.subId)
                    } else {
                        syncFeatureState(committedFeatureSwitches, viewModel.loadDefaultPreferences())
                        syncFeatureState(featureSwitches, committedFeatureSwitches)
                        countryMccDraftBySubId[sim.subId] = ""
                        committedCountryMccBySubId[sim.subId] = ""
                    }
                } finally {
                    applyingConfiguration = false
                }
            }
        }

        val fixCaptivePortalAction = fixCaptivePortal@{
            if (fixingCaptivePortal) return@fixCaptivePortal
            if (shizukuStatus != ShizukuStatus.READY) {
                Toast.makeText(context, R.string.shizuku_not_running_msg, Toast.LENGTH_LONG).show()
                return@fixCaptivePortal
            }
            scope.launch {
                val action = when (captivePortalFixState?.mode) {
                    MainViewModel.CaptivePortalFixMode.CAN_RESTORE -> CaptivePortalAction.RESTORE
                    MainViewModel.CaptivePortalFixMode.NORMAL -> CaptivePortalAction.NONE
                    else -> CaptivePortalAction.FIX
                }
                if (action == CaptivePortalAction.NONE) return@launch
                fixingCaptivePortal = true
                val resultMsg = when (action) {
                    CaptivePortalAction.FIX -> viewModel.applyCaptivePortalCnUrls()
                    CaptivePortalAction.RESTORE -> viewModel.restoreCaptivePortalDefaultUrls()
                    CaptivePortalAction.NONE -> null
                }
                fixingCaptivePortal = false
                if (resultMsg == null) {
                    Toast.makeText(
                        context,
                        if (action == CaptivePortalAction.RESTORE) {
                            R.string.captive_portal_restore_success
                        } else {
                            R.string.captive_portal_fix_success
                        },
                        Toast.LENGTH_LONG,
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        context.getString(
                            if (action == CaptivePortalAction.RESTORE) {
                                R.string.captive_portal_restore_failed
                            } else {
                                R.string.captive_portal_fix_failed
                            },
                            resultMsg,
                        ),
                        Toast.LENGTH_LONG,
                    ).show()
                }
                checkingCaptivePortalStatus = true
                captivePortalFixState = viewModel.queryCaptivePortalFixState()
                checkingCaptivePortalStatus = false
            }
        }

        val restoreBackupAction =
            restoreBackup@{ sim: SimSelection?, backup: ConfigBackupSnapshot, allowMismatch: Boolean ->
                if (sim == null || sim.subId < 0) {
                    Toast.makeText(context, R.string.select_single_sim, Toast.LENGTH_SHORT).show()
                    return@restoreBackup
                }
                if (shizukuStatus != ShizukuStatus.READY) {
                    Toast.makeText(context, R.string.shizuku_not_running_msg, Toast.LENGTH_LONG).show()
                    return@restoreBackup
                }
                if (!allowMismatch && SupportRules.requiresBackupMismatchConfirmation(backup, sim.mcc, sim.mnc)) {
                    pendingBackupRestore = backup
                    pendingBackupRestoreSim = sim
                    return@restoreBackup
                }
                scope.launch {
                    applyingConfiguration = true
                    try {
                        val resultMsg = viewModel.onApplyConfiguration(
                            sim,
                            buildCompleteFeatureMap(backup.featureValues),
                            countryMccOverride = backup.countryMccOverride,
                        )
                        if (resultMsg == null) {
                            syncFeatureState(committedFeatureSwitches, backup.featureValues)
                            syncFeatureState(featureSwitches, backup.featureValues)
                            countryMccDraftBySubId[sim.subId] = backup.countryMccOverride
                            committedCountryMccBySubId[sim.subId] = backup.countryMccOverride
                            Toast.makeText(context, R.string.config_backup_restored, Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                context,
                                context.getString(R.string.config_failed, resultMsg),
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    } finally {
                        applyingConfiguration = false
                    }
                }
            }

        val navDestinations = MainTab.entries.mapIndexed { index, tab ->
            PrismNavDestination(
                key = index,
                label = stringResource(tab.labelRes),
                glyph = tab.glyph,
                badgeDot = tab == MainTab.ABOUT && hasUpdateAvailable,
            )
        }

        val isSingleSimReady = shizukuStatus == ShizukuStatus.READY && selectedSim != null && selectedSim!!.subId >= 0

        ResponsivePrismScaffold(
            destinations = navDestinations,
            selectedIndex = selectedTab.ordinal,
            onSelect = { index -> selectedTab = MainTab.entries[index] },
            topBar = {
                when (selectedTab) {
                    MainTab.IMS -> {
                        PrismTopBar(
                            title = stringResource(R.string.app_name),
                            isRootPage = true,
                            groupedActions = listOf(
                                PrismBarAction(
                                    glyph = PrismGlyph.Refresh,
                                    contentDescription = stringResource(R.string.refresh_permission),
                                    onClick = refreshAllAction,
                                )
                            ),
                            standaloneAction = if (isSingleSimReady) {
                                PrismBarAction(
                                    glyph = PrismGlyph.MoreHorizontal,
                                    contentDescription = stringResource(R.string.tools),
                                    enabled = !applyingConfiguration,
                                    onClick = { showImsToolsMenu = true },
                                )
                            } else {
                                null
                            },
                            overflowContent = {
                                PrismPopupMenu(
                                    expanded = showImsToolsMenu,
                                    onDismissRequest = { showImsToolsMenu = false },
                                    items = listOf(
                                        PrismMenuItem(
                                            label = stringResource(R.string.diagnostics_menu),
                                            glyph = PrismGlyph.DiagnosticsPulse,
                                            onClick = runDiagnosticsAction,
                                        ),
                                        PrismMenuItem(
                                            label = stringResource(R.string.dump_config),
                                            glyph = PrismGlyph.TerminalLogs,
                                            onClick = dumpConfigAction,
                                        ),
                                        PrismMenuItem(
                                            label = stringResource(R.string.reset_config),
                                            glyph = PrismGlyph.RestoreClock,
                                            destructive = true,
                                            dividerBefore = true,
                                            onClick = { showRestoreDefaultDialog = true },
                                        ),
                                    ),
                                )
                            },
                        )
                    }

                    MainTab.EXTRA -> {
                        PrismTopBar(
                            title = stringResource(R.string.tab_extra),
                            isRootPage = true,
                            standaloneAction = PrismBarAction(
                                glyph = PrismGlyph.Refresh,
                                contentDescription = stringResource(R.string.refresh_short),
                                onClick = refreshAllAction,
                            ),
                        )
                    }

                    MainTab.ABOUT -> {
                        PrismTopBar(
                            title = stringResource(R.string.tab_about),
                            isRootPage = true,
                            groupedActions = listOf(
                                PrismBarAction(
                                    glyph = PrismGlyph.TerminalLogs,
                                    contentDescription = stringResource(R.string.action_logcat),
                                    onClick = openLogcatAction,
                                ),
                                PrismBarAction(
                                    glyph = PrismGlyph.UpdateDownload,
                                    contentDescription = stringResource(R.string.action_update),
                                    enabled = !checkingUpdate,
                                    badgeDot = hasUpdateAvailable,
                                    onClick = checkUpdateAction,
                                ),
                            ),
                            standaloneAction = PrismBarAction(
                                glyph = PrismGlyph.Refresh,
                                contentDescription = stringResource(R.string.refresh_permission),
                                onClick = refreshAllAction,
                            ),
                        )
                    }
                }
            },
        ) { bottomPadding ->
            when (selectedTab) {
                MainTab.IMS -> {
                    ImsTabScreen(
                        shizukuStatus = shizukuStatus,
                        allSimList = allSimList,
                        selectedSim = selectedSim,
                        imsRegistrationStatusBySubId = imsRegistrationStatusMap,
                        imsRegistrationLoadingBySubId = imsRegistrationLoadingMap,
                        featureSwitches = featureSwitches,
                        featureSwitchesEnabled = !applyingConfiguration,
                        displayCountryIso = ::displayCountryIso,
                        bottomPadding = bottomPadding,
                        onRefresh = refreshAllAction,
                        onRequestShizukuPermission = { viewModel.requestShizukuPermission(0) },
                        onSelectSim = { selectedSim = it },
                        onImsRegistrationToggle = { subId, targetChecked ->
                            if (!targetChecked || applyingConfiguration) return@ImsTabScreen
                            if (shizukuStatus != ShizukuStatus.READY) {
                                Toast.makeText(context, R.string.shizuku_not_running_msg, Toast.LENGTH_LONG).show()
                                return@ImsTabScreen
                            }
                            val sim = allSimList.firstOrNull { it.subId == subId }
                            if (sim == null) {
                                Toast.makeText(context, R.string.select_single_sim, Toast.LENGTH_SHORT).show()
                                return@ImsTabScreen
                            }
                            scope.launch {
                                applyingConfiguration = true
                                imsRegistrationLoadingMap[subId] = true
                                val oldVolteUi =
                                    featureSwitches[Feature.VOLTE] ?: defaultFeatureValue(Feature.VOLTE)
                                val oldVowifiUi =
                                    featureSwitches[Feature.VOWIFI] ?: defaultFeatureValue(Feature.VOWIFI)
                                val oldVolteCommitted =
                                    committedFeatureSwitches[Feature.VOLTE] ?: defaultFeatureValue(Feature.VOLTE)
                                val oldVowifiCommitted =
                                    committedFeatureSwitches[Feature.VOWIFI] ?: defaultFeatureValue(Feature.VOWIFI)
                                try {
                                    val enabledValue = FeatureValue(true, FeatureValueType.BOOLEAN)
                                    featureSwitches[Feature.VOLTE] = enabledValue
                                    featureSwitches[Feature.VOWIFI] = enabledValue
                                    committedFeatureSwitches[Feature.VOLTE] = enabledValue
                                    committedFeatureSwitches[Feature.VOWIFI] = enabledValue
                                    Toast.makeText(
                                        context,
                                        R.string.ims_register_apply_then_register,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    val applyResultMsg = viewModel.onApplyConfiguration(
                                        sim,
                                        buildCompleteFeatureMap(committedFeatureSwitches),
                                        countryMccOverride = countryMccDraftBySubId[sim.subId].orEmpty(),
                                    )
                                    if (applyResultMsg != null) {
                                        viewModel.appendSwitchFailureLog(
                                            action = "IMS_REGISTER",
                                            subId = sim.subId,
                                            stage = "apply_before_register",
                                            backendMessage = applyResultMsg,
                                        )
                                        featureSwitches[Feature.VOLTE] = oldVolteUi
                                        featureSwitches[Feature.VOWIFI] = oldVowifiUi
                                        committedFeatureSwitches[Feature.VOLTE] = oldVolteCommitted
                                        committedFeatureSwitches[Feature.VOWIFI] = oldVowifiCommitted
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.ims_register_apply_failed, applyResultMsg),
                                            Toast.LENGTH_LONG,
                                        ).show()
                                        return@launch
                                    }
                                    val registerResult = viewModel.registerIms(sim.subId)
                                    imsRegistrationStatusMap[subId] = registerResult.registered
                                    if (registerResult.backendErrorMessage != null) {
                                        viewModel.appendSwitchFailureLog(
                                            action = "IMS_REGISTER",
                                            subId = sim.subId,
                                            stage = "restart_ims",
                                            backendMessage = registerResult.backendErrorMessage,
                                        )
                                    }
                                } finally {
                                    imsRegistrationLoadingMap[subId] = false
                                    applyingConfiguration = false
                                }
                            }
                        },
                        onFeatureSwitchChange = { feature, value ->
                            handleFeatureSwitchChange(selectedSim, feature, value)
                        },
                    )
                }

                MainTab.EXTRA -> {
                    val extraSimList = allSimList.filter { it.subId >= 0 }
                    val extraSelectedSim = selectedSim?.takeIf { it.subId >= 0 } ?: extraSimList.firstOrNull()
                    ExtraTabScreen(
                        shizukuStatus = shizukuStatus,
                        selectedSim = extraSelectedSim,
                        allSimList = extraSimList,
                        isDomesticSim = isChinaDomesticSim(extraSelectedSim),
                        tiktokEnabled = (featureSwitches[Feature.TIKTOK_NETWORK_FIX]?.data as? Boolean) == true,
                        featureSwitchesEnabled = !applyingConfiguration,
                        checkingCaptivePortalStatus = checkingCaptivePortalStatus,
                        fixingCaptivePortal = fixingCaptivePortal,
                        captivePortalFixState = captivePortalFixState,
                        networkExitChecking = networkExitChecking,
                        networkExitStatus = networkExitStatus,
                        networkExitError = networkExitError,
                        configBackups = configBackups,
                        displayCountryIso = ::displayCountryIso,
                        bottomPadding = bottomPadding,
                        onSelectSim = { selectedSim = it },
                        onCopyValue = copyToClipboard,
                        onFixCaptivePortal = fixCaptivePortalAction,
                        onTikTokFixChange = { enabled ->
                            handleFeatureSwitchChange(
                                extraSelectedSim,
                                Feature.TIKTOK_NETWORK_FIX,
                                FeatureValue(enabled, FeatureValueType.BOOLEAN),
                            )
                        },
                        onCheckNetworkExit = {
                            if (networkExitChecking) return@ExtraTabScreen
                            scope.launch {
                                networkExitChecking = true
                                networkExitError = null
                                val result = viewModel.checkNetworkExit()
                                networkExitStatus = result.getOrNull()
                                networkExitError = result.exceptionOrNull()?.message
                                networkExitChecking = false
                            }
                        },
                        onOpenApnSettings = { openApnSettings(context, extraSelectedSim) },
                        onPrepareApn = {
                            val sim = extraSelectedSim
                            if (sim == null || sim.subId < 0) {
                                Toast.makeText(context, R.string.select_single_sim, Toast.LENGTH_SHORT).show()
                                return@ExtraTabScreen
                            }
                            val draft = viewModel.buildSuggestedApnConfig(sim)
                            val validation = SupportRules.validateApnDraft(draft)
                            if (validation != null) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.apn_draft_invalid, validation),
                                    Toast.LENGTH_LONG,
                                ).show()
                                return@ExtraTabScreen
                            }
                            apnDraftSim = sim
                            apnDraft = draft
                        },
                        onAddQuickTile = { tileClass, labelRes ->
                            requestAddQuickSettingsTile(
                                context = context,
                                tileClass = tileClass,
                                label = context.getString(labelRes),
                            )
                        },
                        onBackupConfig = {
                            val sim = extraSelectedSim
                            if (sim == null || sim.subId < 0) {
                                Toast.makeText(context, R.string.select_single_sim, Toast.LENGTH_SHORT).show()
                                return@ExtraTabScreen
                            }
                            viewModel.saveConfigBackup(
                                selectedSim = sim,
                                featureMap = buildCompleteFeatureMap(featureSwitches),
                                name = sim.showTitle,
                                countryMccOverride = countryMccDraftBySubId[sim.subId].orEmpty(),
                            )
                            configBackups = viewModel.loadConfigBackups()
                            Toast.makeText(context, R.string.config_backup_saved, Toast.LENGTH_SHORT).show()
                        },
                        onRestoreBackup = { backup -> restoreBackupAction(extraSelectedSim, backup, false) },
                        onDeleteBackup = { backup ->
                            viewModel.deleteConfigBackup(backup.id)
                            configBackups = viewModel.loadConfigBackups()
                        },
                    )
                }

                MainTab.ABOUT -> {
                    AboutTabScreen(
                        systemInfo = systemInfo,
                        displayVersion = toDisplayVersion(systemInfo.appVersionName),
                        shizukuStatus = shizukuStatus,
                        checkingUpdate = checkingUpdate,
                        hasUpdateAvailable = hasUpdateAvailable,
                        latestAvailableVersion = latestAvailableVersion?.let(::toDisplayVersion),
                        hasFailureLogs = issueFailureLogs.isNotBlank(),
                        bottomPadding = bottomPadding,
                        onOpenRepo = { uriHandler.openUri(REPO_URL) },
                        onIssueClick = submitIssueAction,
                        onCheckUpdate = checkUpdateAction,
                        onLogcatClick = openLogcatAction,
                        onRequestShizukuPermission = { viewModel.requestShizukuPermission(0) },
                        onCopyValue = copyToClipboard,
                    )
                }
            }
        }

        // --- Prism Modal Dialogs & Bottom Sheets ---

        if (showRestoreDefaultDialog) {
            PrismAlertDialog(
                title = stringResource(R.string.restore_confirm_title),
                bodyText = stringResource(R.string.restore_confirm_message),
                confirmText = stringResource(R.string.restore_confirm_action),
                dismissText = stringResource(android.R.string.cancel),
                confirmDestructive = true,
                onDismissRequest = { showRestoreDefaultDialog = false },
                onConfirm = {
                    showRestoreDefaultDialog = false
                    resetFeaturesAction()
                },
            )
        }

        apnDraft?.let { draft ->
            PrismAlertDialog(
                title = stringResource(R.string.apn_confirm_title),
                confirmText = stringResource(R.string.apn_confirm_apply),
                dismissText = stringResource(android.R.string.cancel),
                confirmEnabled = !applyingApn,
                dismissEnabled = !applyingApn,
                onDismissRequest = {
                    if (!applyingApn) {
                        apnDraft = null
                        apnDraftSim = null
                    }
                },
                onConfirm = {
                    val sim = apnDraftSim
                    if (sim == null || sim.subId < 0) {
                        Toast.makeText(context, R.string.select_single_sim, Toast.LENGTH_SHORT).show()
                        apnDraft = null
                        apnDraftSim = null
                        return@PrismAlertDialog
                    }
                    if (shizukuStatus != ShizukuStatus.READY) {
                        Toast.makeText(context, R.string.shizuku_not_running_msg, Toast.LENGTH_LONG).show()
                        return@PrismAlertDialog
                    }
                    scope.launch {
                        applyingApn = true
                        val resultMsg = viewModel.applyApnConfig(sim, draft)
                        applyingApn = false
                        apnDraft = null
                        apnDraftSim = null
                        Toast.makeText(
                            context,
                            if (resultMsg == null) {
                                context.getString(R.string.apn_apply_success)
                            } else {
                                context.getString(R.string.apn_apply_failed, resultMsg)
                            },
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                },
            ) {
                ListTextScope(ListTextDensity.Compact) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        PrismValueRow(label = stringResource(R.string.apn_name), value = draft.name)
                        PrismValueRow(label = "APN", value = draft.apn, monospaceValue = true)
                        PrismValueRow(label = stringResource(R.string.apn_type), value = draft.type, monospaceValue = true)
                        PrismValueRow(label = "MCC/MNC", value = "${draft.mcc}/${draft.mnc}", monospaceValue = true)
                        if (applyingApn) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(SuperellipseShape.Full),
                                color = PrismTheme.colors.primary,
                                trackColor = PrismTheme.colors.inset,
                            )
                        }
                    }
                }
            }
        }

        pendingBackupRestore?.let { backup ->
            val restoreSim = pendingBackupRestoreSim
            PrismAlertDialog(
                title = stringResource(R.string.config_backup_mismatch_title),
                bodyText = stringResource(
                    R.string.config_backup_mismatch_message,
                    "${backup.mcc.ifBlank { "-" }}/${backup.mnc.ifBlank { "-" }}",
                    "${restoreSim?.mcc.orEmpty().ifBlank { "-" }}/${restoreSim?.mnc.orEmpty().ifBlank { "-" }}",
                ),
                confirmText = stringResource(R.string.config_backup_restore_anyway),
                dismissText = stringResource(android.R.string.cancel),
                confirmDestructive = true,
                onDismissRequest = {
                    pendingBackupRestore = null
                    pendingBackupRestoreSim = null
                },
                onConfirm = {
                    pendingBackupRestore = null
                    pendingBackupRestoreSim = null
                    restoreBackupAction(restoreSim, backup, true)
                },
            )
        }

        if (showShizukuUpdateDialog) {
            PrismAlertDialog(
                title = "Shizuku",
                bodyText = stringResource(R.string.update_shizuku),
                confirmText = stringResource(android.R.string.ok),
                onDismissRequest = { showShizukuUpdateDialog = false },
                onConfirm = { showShizukuUpdateDialog = false },
            )
        }

        updateDialogState?.let { state ->
            PrismAlertDialog(
                title = stringResource(R.string.update_found_title, state.latest.version),
                bodyText = stringResource(
                    R.string.update_found_message,
                    state.currentVersion,
                    state.latest.version,
                ),
                confirmText = stringResource(R.string.update_download_install),
                dismissText = stringResource(android.R.string.cancel),
                onDismissRequest = { updateDialogState = null },
                onConfirm = {
                    updateDialogState = null
                    startUpdateDownload(state.latest)
                },
            )
        }

        if (showDiagnosticsSheet) {
            DiagnosticsBottomSheet(
                running = diagnosticsRunning,
                lines = diagnosticsLines,
                onCopy = {
                    val content = diagnosticsLines.joinToString("\n")
                    clipboardManager?.setPrimaryClip(
                        ClipData.newPlainText("carrier_ims_diagnostics", content)
                    )
                    Toast.makeText(context, R.string.dump_copy_success, Toast.LENGTH_SHORT).show()
                },
                onDismiss = {
                    diagnosticsJob?.cancel()
                    diagnosticsRunning = false
                    showDiagnosticsSheet = false
                },
            )
        }
    }

    private fun startUpdateDownload(release: ReleaseInfo) {
        val manager = getSystemService(DownloadManager::class.java)
        if (manager == null) {
            Toast.makeText(this, R.string.update_download_failed, Toast.LENGTH_LONG).show()
            return
        }
        val fileName = buildUpdateApkFileName(release.version)
        val request = DownloadManager.Request(release.downloadUrl.toUri())
            .setTitle("Carrier IMS ${release.version}")
            .setDescription(release.releaseNotes.ifBlank { release.version })
            .setMimeType(UPDATE_APK_MIME_TYPE)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, fileName)
        runCatching {
            pendingUpdateDownloadId = manager.enqueue(request)
            pendingUpdateFileName = fileName
            pendingUpdateTargetVersion = release.version
        }.onSuccess {
            Toast.makeText(this, R.string.update_download_started, Toast.LENGTH_SHORT).show()
        }.onFailure {
            pendingUpdateTargetVersion = null
            Toast.makeText(this, R.string.update_download_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun handleUpdateDownloadComplete(downloadId: Long) {
        val manager = getSystemService(DownloadManager::class.java)
        if (manager == null) {
            Toast.makeText(this, R.string.update_download_failed, Toast.LENGTH_LONG).show()
            return
        }
        val query = DownloadManager.Query().setFilterById(downloadId)
        val cursor = manager.query(query) ?: run {
            Toast.makeText(this, R.string.update_download_failed, Toast.LENGTH_LONG).show()
            return
        }
        cursor.use {
            if (!it.moveToFirst()) {
                Toast.makeText(this, R.string.update_download_failed, Toast.LENGTH_LONG).show()
                return
            }
            val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            when (status) {
                DownloadManager.STATUS_SUCCESSFUL -> {
                    Toast.makeText(this, R.string.update_download_complete, Toast.LENGTH_SHORT).show()
                    installDownloadedApk(downloadId)
                }

                else -> {
                    val reason = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                    Toast.makeText(
                        this,
                        getString(R.string.update_download_error_reason, reason.toString()),
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }
    }

    private fun installDownloadedApk(downloadId: Long) {
        if (!packageManager.canRequestPackageInstalls()) {
            Toast.makeText(this, R.string.update_install_permission_required, Toast.LENGTH_LONG).show()
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    (UNKNOWN_INSTALLER_SOURCE_SETTINGS_SCHEME + packageName).toUri(),
                )
            )
            return
        }

        val manager = getSystemService(DownloadManager::class.java)
        var uri = manager?.getUriForDownloadedFile(downloadId)
        if (uri == null) {
            val fileName = pendingUpdateFileName ?: return
            val apkFile = File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)
            if (!apkFile.exists()) {
                Toast.makeText(this, R.string.update_download_failed, Toast.LENGTH_LONG).show()
                return
            }
            uri = FileProvider.getUriForFile(this, "$packageName.logcat_fileprovider", apkFile)
        }

        val installIntent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, UPDATE_APK_MIME_TYPE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val apkFileName = pendingUpdateFileName
        if (!apkFileName.isNullOrBlank()) {
            UpdateApkCleanup.markPendingInstall(
                context = this,
                apkFileName = apkFileName,
                fromVersion = BuildConfig.VERSION_NAME,
                targetVersion = pendingUpdateTargetVersion,
            )
        }
        runCatching { startActivity(installIntent) }.onFailure {
            Toast.makeText(this, R.string.update_download_failed, Toast.LENGTH_LONG).show()
        }
    }

    private suspend fun fetchLatestReleaseInfo(): ReleaseFetchResult {
        return withContext(Dispatchers.IO) {
            runCatching {
                val (code, body) = httpGetGitHubApi(RELEASES_LATEST_API_URL)
                when {
                    code in 200..299 -> parseReleaseJson(JSONObject(body))
                    code == HttpURLConnection.HTTP_NOT_FOUND -> {
                        val (listCode, listBody) = httpGetGitHubApi(RELEASES_LIST_API_URL)
                        if (listCode !in 200..299) {
                            ReleaseFetchResult.Failed("HTTP $listCode")
                        } else {
                            val array = JSONArray(listBody)
                            if (array.length() == 0) {
                                ReleaseFetchResult.NoRelease
                            } else {
                                val first = array.optJSONObject(0)
                                    ?: return@runCatching ReleaseFetchResult.NoRelease
                                parseReleaseJson(first)
                            }
                        }
                    }

                    else -> ReleaseFetchResult.Failed("HTTP $code")
                }
            }.getOrElse { error ->
                ReleaseFetchResult.Failed(error.message ?: error.javaClass.simpleName)
            }
        }
    }

    private fun httpGetGitHubApi(apiUrl: String): Pair<Int, String> {
        val connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "$REPO_NAME-UpdateChecker")
        }
        try {
            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            return responseCode to body
        } finally {
            connection.disconnect()
        }
    }

    private fun parseReleaseJson(json: JSONObject): ReleaseFetchResult {
        val tagName = json.optString("tag_name").ifBlank { json.optString("name") }
        val releaseNotes = json.optString("body", "")
        val assets = json.optJSONArray("assets")
        var preferredApkUrl: String? = null
        var fallbackApkUrl: String? = null
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val url = asset.optString("browser_download_url")
                if (url.endsWith(".apk", ignoreCase = true)) {
                    if (!url.contains("debug", ignoreCase = true)) {
                        preferredApkUrl = url
                        break
                    } else if (fallbackApkUrl == null) {
                        fallbackApkUrl = url
                    }
                }
            }
        }
        val apkUrl = preferredApkUrl ?: fallbackApkUrl
        if (tagName.isBlank()) return ReleaseFetchResult.Failed("invalid release tag")
        if (apkUrl.isNullOrBlank()) return ReleaseFetchResult.Failed(getString(R.string.update_no_apk))
        return ReleaseFetchResult.Available(ReleaseInfo(tagName, apkUrl, releaseNotes))
    }

    override fun onResume() {
        super.onResume()
        viewModel.updateShizukuStatus()
    }

    override fun onDestroy() {
        if (updateReceiverRegistered) {
            unregisterReceiver(updateDownloadReceiver)
            updateReceiverRegistered = false
        }
        super.onDestroy()
    }
}

private fun buildUpdateApkFileName(version: String): String {
    val sanitized = version.replace(Regex("[^0-9A-Za-z._-]"), "_")
    return "CarrierIMSForPixel-$sanitized.apk"
}

private data class ParsedVersion(
    val baseParts: List<Int>,
    val revisionCode: Int,
    val channelRank: Int,
)

private fun parseVersion(version: String): ParsedVersion? {
    val normalized = version.trim().removePrefix("v").removePrefix("V")
    val baseMatch = Regex("\\d+(?:\\.\\d+){1,2}").find(normalized) ?: return null
    val baseParts = baseMatch.value.split('.').map { it.toIntOrNull() ?: 0 }
    val suffix = normalized.substring(baseMatch.range.last + 1)
    val channelMatch = Regex("(?:^|[._-])([rRdD])(\\d+)").find(suffix)
    val channel = channelMatch?.groupValues?.getOrNull(1)?.lowercase(Locale.US)
    val revisionCode = channelMatch?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
    val channelRank = when (channel) {
        "r" -> 2
        "d" -> 1
        else -> 0
    }
    return ParsedVersion(baseParts, revisionCode, channelRank)
}

private fun compareVersionParts(left: List<Int>, right: List<Int>): Int {
    val maxSize = maxOf(left.size, right.size)
    for (index in 0 until maxSize) {
        val l = left.getOrElse(index) { 0 }
        val r = right.getOrElse(index) { 0 }
        if (l != r) return l.compareTo(r)
    }
    return 0
}

private fun isVersionNewer(latest: String, current: String): Boolean {
    val latestVersion = parseVersion(latest)
    val currentVersion = parseVersion(current)
    if (latestVersion == null || currentVersion == null) {
        return latest.trim() != current.trim()
    }
    val baseCompare = compareVersionParts(latestVersion.baseParts, currentVersion.baseParts)
    if (baseCompare != 0) return baseCompare > 0
    if (latestVersion.revisionCode != currentVersion.revisionCode) {
        return latestVersion.revisionCode > currentVersion.revisionCode
    }
    return latestVersion.channelRank > currentVersion.channelRank
}
