@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to the following
conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.android.SMBSync2.compose

import android.app.Activity
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.compose.components.Smbsync2StatusTone
import com.sentaroh.android.SMBSync2.compose.components.emptyState
import com.sentaroh.android.SMBSync2.compose.components.sectionHeader
import com.sentaroh.android.SMBSync2.compose.components.smbsync2Card
import com.sentaroh.android.SMBSync2.compose.components.statusPill
import com.sentaroh.smbsync2.ui.main.HistoryLabels
import com.sentaroh.smbsync2.ui.main.HistoryRowState
import com.sentaroh.smbsync2.ui.main.HistoryTone
import com.sentaroh.smbsync2.ui.main.HistoryUiState
import com.sentaroh.smbsync2.ui.main.HistoryViewModel
import com.sentaroh.smbsync2.ui.main.ListScrollController
import com.sentaroh.smbsync2.ui.main.SelectionAction
import com.sentaroh.smbsync2.ui.motion.Smbsync2Motion

/**
 * phase38c: Java-friendly listener the Compose history tab dispatches
 * row interactions to. Implemented by ActivityMain; the indices are
 * adapter positions identical to the legacy AdapterSyncHistory click
 * paths.
 */
interface HistoryTabListener {
    fun onRowClick(index: Int)

    fun onRowLongClick(index: Int)

    fun onToggleChecked(
        index: Int,
        checked: Boolean,
    )

    fun onSelectionAction(action: SelectionAction)

    fun onSelectionClose()
}

object HistoryTabHost {
    @JvmStatic
    fun createView(
        activity: Activity,
        screenThemeValue: String,
        dynamicColor: Boolean,
        warningColor: Int,
        errorColor: Int,
        scrollController: ListScrollController,
        viewModel: HistoryViewModel,
        labels: HistoryLabels,
        listener: HistoryTabListener,
    ): ComposeView {
        val composeView = ComposeView(activity)
        composeView.setContent {
            val state by viewModel.uiState.collectAsState()
            smbsync2ComposeTheme(
                usedTheme = Smbsync2ThemeSetting.discriminator(screenThemeValue),
                dynamicColor = dynamicColor,
            ) {
                historyTabScreen(
                    state = state,
                    labels = labels,
                    warningColor = Color(warningColor),
                    errorColor = Color(errorColor),
                    scrollController = scrollController,
                    listener = listener,
                )
            }
        }
        return composeView
    }
}

@Composable
fun historyTabScreen(
    state: HistoryUiState,
    labels: HistoryLabels,
    warningColor: Color,
    errorColor: Color,
    scrollController: ListScrollController,
    listener: HistoryTabListener,
) {
    val listState = rememberLazyListState()
    val scrollRequest by scrollController.scrollRequest.collectAsState()
    val motionEnabled = rememberSmbsync2MotionEnabled()
    val totalItems = state.sections.fold(0) { total, section -> total + 1 + section.rows.size }
    LaunchedEffect(scrollRequest.id) {
        if (scrollRequest.id > 0 && totalItems > 0) {
            val target = scrollRequest.position.coerceIn(0, totalItems - 1)
            if (scrollRequest.smooth && motionEnabled) {
                listState.animateScrollToItem(target, scrollRequest.offset)
            } else {
                listState.scrollToItem(target, scrollRequest.offset)
            }
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) -> scrollController.updateVisible(index, offset) }
    }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            selectionActionBar(
                selection = state.selection,
                onAction = { action -> listener.onSelectionAction(action) },
                onClose = { listener.onSelectionClose() },
            )
            Crossfade(
                targetState = state.sections.isEmpty(),
                animationSpec = if (motionEnabled) tween(Smbsync2Motion.STANDARD_MS) else snap(),
            ) { isEmpty ->
                if (isEmpty) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(Smbsync2Spacing.screenGutter),
                        contentAlignment = Alignment.Center,
                    ) {
                        emptyState(
                            title = labels.emptyTitle,
                            message = labels.emptyMessage,
                            icon = painterResource(R.drawable.ms_history),
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding =
                            PaddingValues(
                                start = Smbsync2Spacing.screenGutter,
                                end = Smbsync2Spacing.screenGutter,
                                top = Smbsync2Spacing.xs,
                                bottom = 96.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.cardGap),
                    ) {
                        for (section in state.sections) {
                            item(key = "section_${section.key}") {
                                sectionHeader(
                                    title = section.title,
                                    modifier =
                                        Modifier.padding(
                                            start = Smbsync2Spacing.xs,
                                            end = Smbsync2Spacing.xs,
                                            top = Smbsync2Spacing.sm,
                                        ),
                                )
                            }
                            items(section.rows, key = { it.index }) { row ->
                                historyCard(
                                    row = row,
                                    warningColor = warningColor,
                                    errorColor = errorColor,
                                    motionEnabled = motionEnabled,
                                    listener = listener,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun historyCard(
    row: HistoryRowState,
    warningColor: Color,
    errorColor: Color,
    motionEnabled: Boolean,
    listener: HistoryTabListener,
) {
    val normalColor = MaterialTheme.colorScheme.onSurface
    val containerColor =
        if (row.selectMode && row.checked) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    val animatedContainerColor by
        animateColorAsState(
            targetValue = containerColor,
            animationSpec = if (motionEnabled) tween(Smbsync2Motion.SELECTION_MS) else snap(),
        )
    smbsync2Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { listener.onRowClick(row.index) },
                    onLongClick = { listener.onRowLongClick(row.index) },
                ),
        containerColor = animatedContainerColor,
        contentPadding = PaddingValues(Smbsync2Spacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.profile,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm),
                    ) {
                        if (row.time.isNotEmpty()) {
                            Text(
                                text = row.time,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                        if (row.requestor.isNotEmpty()) {
                            Text(
                                text = row.requestor,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (row.statusText.isNotEmpty()) {
                    statusPill(
                        label = row.statusText,
                        tone = historyStatusPillTone(row.statusTone),
                    )
                }
                if (row.selectMode) {
                    Checkbox(
                        checked = row.checked,
                        onCheckedChange = { listener.onToggleChecked(row.index, it) },
                        modifier = Modifier.semantics { contentDescription = row.profile },
                    )
                }
            }
            if (row.countText.isNotEmpty()) {
                Text(
                    text = row.countText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.xs),
            ) {
                Text(
                    text = row.modeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = row.modeText,
                    color = toneColor(row.modeTone, normalColor, warningColor, errorColor),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                text = row.elapsedText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (row.transferSpeedText.isNotEmpty()) {
                Text(
                    text = row.transferSpeedText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (row.errorText.isNotEmpty()) {
                Text(
                    text = row.errorText,
                    color = toneColor(row.errorTone, normalColor, warningColor, errorColor),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun historyStatusPillTone(tone: HistoryTone): Smbsync2StatusTone =
    when (tone) {
        HistoryTone.ERROR -> Smbsync2StatusTone.ERROR
        HistoryTone.WARNING -> Smbsync2StatusTone.WARNING
        HistoryTone.NORMAL -> Smbsync2StatusTone.SUCCESS
    }

private fun toneColor(
    tone: HistoryTone,
    normalColor: Color,
    warningColor: Color,
    errorColor: Color,
): Color =
    when (tone) {
        HistoryTone.ERROR -> errorColor
        HistoryTone.WARNING -> warningColor
        HistoryTone.NORMAL -> normalColor
    }
