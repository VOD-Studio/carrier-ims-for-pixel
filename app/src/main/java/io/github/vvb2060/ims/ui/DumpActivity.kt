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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.vvb2060.ims.R
import io.github.vvb2060.ims.ui.prism.NullStatus
import io.github.vvb2060.ims.ui.prism.PrismBarAction
import io.github.vvb2060.ims.ui.prism.PrismGlyph
import io.github.vvb2060.ims.ui.prism.PrismSearchCapsule
import io.github.vvb2060.ims.ui.prism.PrismTopBar
import io.github.vvb2060.ims.ui.prism.SuperellipseShape
import io.github.vvb2060.ims.ui.prism.prismHorizontalInset
import io.github.vvb2060.ims.ui.prism.prismInkClickable
import io.github.vvb2060.ims.ui.prism.technicalMono
import io.github.vvb2060.ims.ui.theme.PrismTheme
import io.github.vvb2060.ims.viewmodel.DumpViewModel

private sealed interface DumpRowItem {
    data class SectionHeader(val title: String) : DumpRowItem
    data class KeyValue(val key: String, val value: String, val raw: String) : DumpRowItem
    data class PlainLine(val text: String) : DumpRowItem
}

private fun parseDumpLines(rawText: String, query: String): List<DumpRowItem> {
    val trimmedQuery = query.trim()
    val result = mutableListOf<DumpRowItem>()
    rawText.lineSequence().forEach { line ->
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return@forEach
        if (trimmed.startsWith("[") && trimmed.endsWith("]") && trimmed.length > 2) {
            if (trimmedQuery.isEmpty() || trimmed.contains(trimmedQuery, ignoreCase = true)) {
                result.add(DumpRowItem.SectionHeader(trimmed.removePrefix("[").removeSuffix("]")))
            }
            return@forEach
        }
        if (trimmedQuery.isNotEmpty() && !trimmed.contains(trimmedQuery, ignoreCase = true)) {
            return@forEach
        }
        val eqIdx = trimmed.indexOf('=')
        if (eqIdx > 0) {
            val k = trimmed.substring(0, eqIdx).trim()
            val v = trimmed.substring(eqIdx + 1).trim()
            result.add(DumpRowItem.KeyValue(k, v, trimmed))
        } else {
            result.add(DumpRowItem.PlainLine(trimmed))
        }
    }
    return result
}

class DumpActivity : BaseActivity() {
    private val viewModel: DumpViewModel by viewModels()

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val clipboardManager = context.getSystemService(ClipboardManager::class.java)
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val colors = PrismTheme.colors
        val typo = PrismTheme.typography
        val horizontalInset = prismHorizontalInset()

        val subId = intent.getIntExtra(EXTRA_SUB_ID, -1)
        val presetText = intent.getStringExtra(EXTRA_PRESET_TEXT).orEmpty()
        val usingPresetText = presetText.isNotBlank()
        val displayText = if (usingPresetText) presetText else state.text

        var filterText by remember { mutableStateOf("") }
        var searchVisible by remember { mutableStateOf(false) }

        LaunchedEffect(subId, presetText) {
            if (!usingPresetText) {
                viewModel.loadDump(subId)
            }
        }

        val parsedItems = remember(displayText, filterText) {
            if (displayText.isBlank()) emptyList() else parseDumpLines(displayText, filterText)
        }
        val entryCount = remember(parsedItems) {
            parsedItems.count { it !is DumpRowItem.SectionHeader }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.page)
        ) {
            PrismTopBar(
                title = stringResource(R.string.dump_title),
                isRootPage = false,
                subtitleBadge = if (entryCount > 0) entryCount.toString() else null,
                onBack = { finish() },
                groupedActions = buildList {
                    if (displayText.isNotBlank()) {
                        add(
                            PrismBarAction(
                                glyph = PrismGlyph.Search,
                                contentDescription = stringResource(R.string.dump_filter_label),
                                onClick = {
                                    searchVisible = !searchVisible
                                    if (!searchVisible) filterText = ""
                                },
                            )
                        )
                        add(
                            PrismBarAction(
                                glyph = PrismGlyph.Copy,
                                contentDescription = stringResource(R.string.dump_copy),
                                onClick = {
                                    clipboardManager?.setPrimaryClip(
                                        ClipData.newPlainText("carrier_config_dump", displayText)
                                    )
                                    Toast.makeText(context, R.string.dump_copy_success, Toast.LENGTH_SHORT).show()
                                },
                            )
                        )
                    }
                },
            )

            AnimatedVisibility(
                visible = searchVisible && displayText.isNotBlank(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalInset, vertical = 6.dp)
                ) {
                    PrismSearchCapsule(
                        query = filterText,
                        onQueryChange = { filterText = it },
                        placeholder = stringResource(R.string.dump_search_placeholder),
                        trailingBadge = if (filterText.isNotBlank()) "$entryCount" else null,
                    )
                }
            }

            when {
                !usingPresetText && state.loading -> {
                    // Instant entrance, clean spinner — no skeleton screen (DESIGN.md Section 10.1)
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = colors.primary,
                                strokeWidth = 2.5.dp,
                            )
                            Text(
                                text = stringResource(R.string.dump_loading),
                                style = typo.footnote,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }

                !usingPresetText && state.error != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        NullStatus(
                            glyph = PrismGlyph.Warning,
                            title = stringResource(R.string.dump_title),
                            description = stringResource(R.string.dump_error, state.error.orEmpty()),
                            isError = true,
                        )
                    }
                }

                parsedItems.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        NullStatus(
                            glyph = PrismGlyph.Search,
                            title = stringResource(R.string.dump_empty_filter),
                            description = stringResource(R.string.dump_empty_filter_desc),
                            actionLabel = if (filterText.isNotBlank()) stringResource(android.R.string.cancel) else null,
                            onAction = if (filterText.isNotBlank()) ({ filterText = "" }) else null,
                            variantSeed = 1,
                        )
                    }
                }

                else -> {
                    // 120Hz lazy zebra data table (DESIGN.md Section 8.5: 12dp superellipse alternating block rows)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        contentPadding = PaddingValues(
                            start = horizontalInset,
                            end = horizontalInset,
                            top = 6.dp,
                            bottom = 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        itemsIndexed(
                            items = parsedItems,
                            key = { idx, item -> "$idx-${item.hashCode()}" },
                        ) { index, item ->
                            when (item) {
                                is DumpRowItem.SectionHeader -> {
                                    Text(
                                        text = item.title,
                                        style = typo.subheadlineEmphasized.technicalMono(),
                                        color = colors.primary,
                                        modifier = Modifier.padding(
                                            start = 6.dp,
                                            top = if (index == 0) 4.dp else 14.dp,
                                            bottom = 4.dp,
                                        ),
                                    )
                                }

                                is DumpRowItem.KeyValue -> {
                                    val rowBg = if (index % 2 == 0) colors.card else colors.block
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(SuperellipseShape.TableRow)
                                            .background(rowBg)
                                            .prismInkClickable {
                                                clipboardManager?.setPrimaryClip(
                                                    ClipData.newPlainText(item.key, item.raw)
                                                )
                                                Toast.makeText(
                                                    context,
                                                    R.string.dump_copy_success,
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = item.key,
                                            style = typo.caption1Emphasized.technicalMono(),
                                            color = colors.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = item.value.ifBlank { "(empty)" },
                                            style = typo.caption1.technicalMono(),
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                }

                                is DumpRowItem.PlainLine -> {
                                    val rowBg = if (index % 2 == 0) colors.card else colors.block
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(SuperellipseShape.TableRow)
                                            .background(rowBg)
                                            .prismInkClickable {
                                                clipboardManager?.setPrimaryClip(
                                                    ClipData.newPlainText("dump_line", item.text)
                                                )
                                                Toast.makeText(
                                                    context,
                                                    R.string.dump_copy_success,
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = item.text,
                                            style = typo.caption1.technicalMono(),
                                            color = colors.onSurface,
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

    companion object {
        const val EXTRA_SUB_ID = "extra_sub_id"
        const val EXTRA_PRESET_TEXT = "extra_preset_text"
    }
}
