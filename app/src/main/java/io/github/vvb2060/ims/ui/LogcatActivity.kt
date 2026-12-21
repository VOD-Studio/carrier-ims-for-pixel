package io.github.vvb2060.ims.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.vvb2060.ims.R
import io.github.vvb2060.ims.model.LogLevel
import io.github.vvb2060.ims.ui.components.LogList
import io.github.vvb2060.ims.ui.prism.NullStatus
import io.github.vvb2060.ims.ui.prism.PrismBarAction
import io.github.vvb2060.ims.ui.prism.PrismGlyph
import io.github.vvb2060.ims.ui.prism.PrismMenuItem
import io.github.vvb2060.ims.ui.prism.PrismPopupMenu
import io.github.vvb2060.ims.ui.prism.PrismSearchCapsule
import io.github.vvb2060.ims.ui.prism.PrismSegmentedControl
import io.github.vvb2060.ims.ui.prism.PrismTopBar
import io.github.vvb2060.ims.ui.prism.prismHorizontalInset
import io.github.vvb2060.ims.ui.theme.PrismTheme
import io.github.vvb2060.ims.viewmodel.LogcatViewModel
import kotlinx.coroutines.launch

/**
 * Prism Logcat Viewer (DESIGN.md Section 7.3 & 8.5):
 * - Zero FABs: All controls sit in the top bar TonalButtonGroup + overflow menu.
 * - Inline compact SegmentedControl for 1-tap log level filtering (DEBUG / INFO / WARN / ERROR).
 * - Zero primaryContainer cards: Uses SurfaceLevel.Card / Block zebra rows + semantic LabelWell badges.
 */
class LogcatActivity : BaseActivity() {
    private val viewModel: LogcatViewModel by viewModels()

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val clipboardManager = context.getSystemService(ClipboardManager::class.java)
        val colors = PrismTheme.colors
        val horizontalInset = prismHorizontalInset()

        val logs = viewModel.logs
        var filter by remember { mutableStateOf(LogLevel.DEBUG) }
        var searchQuery by remember { mutableStateOf("") }
        var searchVisible by remember { mutableStateOf(false) }
        var overflowExpanded by remember { mutableStateOf(false) }

        val listState = rememberLazyListState()
        val scope = rememberCoroutineScope()

        val filteredLogs = logs.filter { entry ->
            entry.level.isLevelEnabled(filter) &&
                (searchQuery.isBlank() ||
                    entry.content.contains(searchQuery, ignoreCase = true) ||
                    entry.tag.orEmpty().contains(searchQuery, ignoreCase = true))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.page)
        ) {
            PrismTopBar(
                title = stringResource(R.string.logcat_title),
                isRootPage = false,
                subtitleBadge = filteredLogs.size.toString(),
                onBack = { finish() },
                groupedActions = listOf(
                    PrismBarAction(
                        glyph = PrismGlyph.Search,
                        contentDescription = stringResource(R.string.dump_search_placeholder),
                        onClick = {
                            searchVisible = !searchVisible
                            if (!searchVisible) searchQuery = ""
                        },
                    ),
                    PrismBarAction(
                        glyph = PrismGlyph.ArrowDown,
                        contentDescription = stringResource(R.string.logcat_scroll_bottom),
                        enabled = filteredLogs.isNotEmpty(),
                        onClick = {
                            if (filteredLogs.isNotEmpty()) {
                                scope.launch {
                                    listState.animateScrollToItem(filteredLogs.lastIndex)
                                }
                            }
                        },
                    ),
                ),
                standaloneAction = PrismBarAction(
                    glyph = PrismGlyph.MoreHorizontal,
                    contentDescription = stringResource(R.string.tools),
                    onClick = { overflowExpanded = true },
                ),
                overflowContent = {
                    PrismPopupMenu(
                        expanded = overflowExpanded,
                        onDismissRequest = { overflowExpanded = false },
                        items = listOf(
                            PrismMenuItem(
                                label = stringResource(R.string.logcat_export),
                                glyph = PrismGlyph.Share,
                                enabled = logs.isNotEmpty(),
                                onClick = { viewModel.exportLogFile() },
                            ),
                            PrismMenuItem(
                                label = stringResource(R.string.logcat_clear),
                                glyph = PrismGlyph.Trash,
                                destructive = true,
                                dividerBefore = true,
                                enabled = logs.isNotEmpty(),
                                onClick = { viewModel.clearLogs() },
                            ),
                        ),
                    )
                },
            )

            // Compact inline SegmentedControl for 1-tap log level filtering
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalInset, vertical = 4.dp)
            ) {
                PrismSegmentedControl(
                    options = LogLevel.entries,
                    selected = filter,
                    labelFor = { it.tag },
                    compact = true,
                    onSelect = { filter = it },
                )
            }

            AnimatedVisibility(
                visible = searchVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalInset, vertical = 6.dp)
                ) {
                    PrismSearchCapsule(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = stringResource(R.string.dump_search_placeholder),
                        trailingBadge = if (searchQuery.isNotBlank()) filteredLogs.size.toString() else null,
                    )
                }
            }

            if (filteredLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                ) {
                    NullStatus(
                        glyph = PrismGlyph.TerminalLogs,
                        title = stringResource(R.string.logcat_empty_title),
                        description = stringResource(R.string.logcat_empty_desc),
                        variantSeed = 0,
                    )
                }
            } else {
                LogList(
                    listState = listState,
                    logs = filteredLogs,
                    onCopyLog = { entry ->
                        val text = entry.raw.ifBlank { "${entry.time} ${entry.tag}: ${entry.content}" }
                        clipboardManager?.setPrimaryClip(ClipData.newPlainText("logcat_line", text))
                        Toast.makeText(context, R.string.logcat_copied, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
        }
    }
}
