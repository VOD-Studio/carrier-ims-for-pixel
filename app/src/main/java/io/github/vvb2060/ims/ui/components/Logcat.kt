package io.github.vvb2060.ims.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.vvb2060.ims.model.LogEntry
import io.github.vvb2060.ims.model.LogLevel
import io.github.vvb2060.ims.ui.prism.SuperellipseShape
import io.github.vvb2060.ims.ui.prism.prismHorizontalInset
import io.github.vvb2060.ims.ui.prism.prismInkClickable
import io.github.vvb2060.ims.ui.prism.technicalMono
import io.github.vvb2060.ims.ui.theme.PrismTheme

@Composable
fun LogList(
    listState: LazyListState,
    logs: List<LogEntry>,
    onCopyLog: (LogEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val horizontalInset = prismHorizontalInset()

    LazyColumn(
        modifier = modifier.windowInsetsPadding(WindowInsets.navigationBars),
        state = listState,
        contentPadding = PaddingValues(
            start = horizontalInset,
            end = horizontalInset,
            top = 8.dp,
            bottom = 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        itemsIndexed(
            items = logs,
            key = { index, log -> "$index-${log.time}-${log.tag}-${log.content.hashCode()}" },
        ) { index, log ->
            LogItem(
                entry = log,
                alternate = index % 2 == 1,
                onClick = { onCopyLog(log) },
            )
        }
    }
}

@Composable
fun LogItem(
    entry: LogEntry,
    alternate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PrismTheme.colors
    val typo = PrismTheme.typography

    // Error entries use subtle semantic errorContainer wash; normal entries use tonal card/block zebra
    val rowBg = when {
        entry.level == LogLevel.ERROR -> colors.errorContainer
        alternate -> colors.block
        else -> colors.card
    }

    val badgeBg = when (entry.level) {
        LogLevel.DEBUG -> colors.inset
        LogLevel.INFO -> colors.primary
        LogLevel.WARN -> colors.warningFill
        LogLevel.ERROR -> colors.errorFill
    }
    val badgeFg = when (entry.level) {
        LogLevel.DEBUG -> colors.onSurfaceVariant
        LogLevel.INFO -> colors.onPrimary
        LogLevel.WARN -> colors.onWarningFill
        LogLevel.ERROR -> colors.onErrorFill
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(SuperellipseShape.TableRow)
            .background(rowBg)
            .prismInkClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            // Monospace LabelWell badge (DESIGN.md Section 3.2)
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(SuperellipseShape.Xs)
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = entry.level.tag.first().toString(),
                    style = typo.caption2Emphasized.technicalMono(),
                    color = badgeFg,
                )
            }
            if (entry.time.isNotBlank()) {
                Text(
                    text = entry.time,
                    style = typo.caption2.technicalMono(),
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            if (!entry.tag.isNullOrBlank()) {
                Text(
                    text = entry.tag,
                    style = typo.caption2Emphasized.technicalMono(),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Text(
            text = entry.content,
            style = typo.caption1.technicalMono(),
            color = if (entry.level == LogLevel.ERROR) colors.error else colors.onSurface,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
