@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.compose.components.Smbsync2StatusTone
import com.sentaroh.android.SMBSync2.compose.components.emptyState
import com.sentaroh.android.SMBSync2.compose.components.onboardingCard
import com.sentaroh.android.SMBSync2.compose.components.primaryActionButton
import com.sentaroh.android.SMBSync2.compose.components.smbsync2Card
import com.sentaroh.android.SMBSync2.compose.components.smbsync2SnackbarHost
import com.sentaroh.android.SMBSync2.compose.components.statusPill
import com.sentaroh.smbsync2.ui.main.ListScrollController
import com.sentaroh.smbsync2.ui.main.SelectionAction
import com.sentaroh.smbsync2.ui.main.TaskRowState
import com.sentaroh.smbsync2.ui.main.TaskStatusTone
import com.sentaroh.smbsync2.ui.main.TasksLabels
import com.sentaroh.smbsync2.ui.main.TasksSnackbar
import com.sentaroh.smbsync2.ui.main.TasksSummary
import com.sentaroh.smbsync2.ui.main.TasksUiState
import com.sentaroh.smbsync2.ui.main.TasksUiStateMapper
import com.sentaroh.smbsync2.ui.main.TasksViewModel
import com.sentaroh.smbsync2.ui.motion.Smbsync2Motion

/**
 * phase38b: Java-friendly listener the Compose tasks tab dispatches row
 * interactions to. Implemented by ActivityMain; the indices are adapter
 * positions identical to the legacy AdapterSyncTask click paths.
 */
interface TasksTabListener {
    fun onRowClick(index: Int)

    fun onRowLongClick(index: Int)

    fun onToggleChecked(
        index: Int,
        checked: Boolean,
    )

    fun onSyncClick(index: Int)

    fun onSelectionAction(action: SelectionAction)

    fun onSelectionClose()

    fun onSnackbarAction(id: Int)

    fun onSnackbarDismissed(id: Int)

    fun onAddTask()

    fun onHelp()
}

object TasksTabHost {
    @JvmStatic
    fun createView(
        activity: Activity,
        screenThemeValue: String,
        dynamicColor: Boolean,
        scrollController: ListScrollController,
        viewModel: TasksViewModel,
        labels: TasksLabels,
        listener: TasksTabListener,
    ): ComposeView {
        val composeView = ComposeView(activity)
        composeView.setContent {
            val state by viewModel.uiState.collectAsState()
            val snackbar by viewModel.snackbar.collectAsState()
            smbsync2ComposeTheme(
                usedTheme = Smbsync2ThemeSetting.discriminator(screenThemeValue),
                dynamicColor = dynamicColor,
            ) {
                tasksTabScreen(
                    state = state,
                    labels = labels,
                    snackbar = snackbar,
                    scrollController = scrollController,
                    listener = listener,
                )
            }
        }
        return composeView
    }
}

@Composable
fun tasksTabScreen(
    state: TasksUiState,
    labels: TasksLabels,
    snackbar: TasksSnackbar?,
    scrollController: ListScrollController,
    listener: TasksTabListener,
) {
    val listState = rememberLazyListState()
    val scrollRequest by scrollController.scrollRequest.collectAsState()
    val motionEnabled = rememberSmbsync2MotionEnabled()
    LaunchedEffect(scrollRequest.id) {
        if (scrollRequest.id > 0 && state.rows.isNotEmpty()) {
            val target = scrollRequest.position.coerceIn(0, state.rows.size - 1)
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
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbar?.id) {
        val current = snackbar ?: return@LaunchedEffect
        val result =
            snackbarHostState.showSnackbar(
                message = current.message,
                actionLabel = current.actionLabel,
                duration = SnackbarDuration.Long,
            )
        if (result == SnackbarResult.ActionPerformed) {
            listener.onSnackbarAction(current.id)
        } else {
            listener.onSnackbarDismissed(current.id)
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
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
                    targetState = state.rows.isEmpty(),
                    animationSpec = if (motionEnabled) tween(Smbsync2Motion.STANDARD_MS) else snap(),
                ) { isEmpty ->
                    if (isEmpty) {
                        val onboarding = TasksUiStateMapper.buildOnboarding(state.rows.size, labels)
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(Smbsync2Spacing.screenGutter),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            emptyState(
                                title = labels.emptyTitle,
                                message = state.message ?: labels.emptyMessage,
                                icon = painterResource(R.drawable.ms_sync),
                                action = {
                                    primaryActionButton(
                                        text = labels.actionCreateTask,
                                        onClick = { listener.onAddTask() },
                                        iconRes = R.drawable.ms_add,
                                    )
                                },
                            )
                            if (onboarding != null) {
                                Spacer(modifier = Modifier.height(Smbsync2Spacing.lg))
                                onboardingCard(
                                    title = onboarding.title,
                                    body = onboarding.body,
                                    steps = onboarding.steps,
                                    permissionNote = onboarding.permissionNote,
                                    actions = {
                                        TextButton(onClick = { listener.onHelp() }) {
                                            Text(text = onboarding.helpLabel)
                                        }
                                    },
                                )
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            tasksSummaryHeader(state.summary, labels)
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
                                items(state.rows, key = { it.index }) { row ->
                                    taskCard(
                                        row = row,
                                        labels = labels,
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
        smbsync2SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(Smbsync2Spacing.sm),
        )
    }
}

@Composable
private fun tasksSummaryHeader(
    summary: TasksSummary,
    labels: TasksLabels,
) {
    val statusColors = smbsync2StatusColors()
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = Smbsync2Spacing.screenGutter,
                    end = Smbsync2Spacing.screenGutter,
                    top = Smbsync2Spacing.sm,
                    bottom = Smbsync2Spacing.xs,
                ),
    ) {
        smbsync2Card(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentPadding = PaddingValues(Smbsync2Spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.md),
            ) {
                summaryStat(
                    value = summary.totalCount,
                    label = labels.summaryTasks,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                summaryStat(
                    value = summary.autoCount,
                    label = labels.activeAuto,
                    valueColor = statusColors.info,
                    modifier = Modifier.weight(1f),
                )
                summaryStat(
                    value = summary.runningCount,
                    label = labels.statusRunning,
                    valueColor = if (summary.runningCount > 0) statusColors.running else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun summaryStat(
    value: Int,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun taskCard(
    row: TaskRowState,
    labels: TasksLabels,
    motionEnabled: Boolean,
    listener: TasksTabListener,
) {
    val statusColors = smbsync2StatusColors()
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
                    onClickLabel = labels.editTask,
                    onLongClickLabel = labels.selectTask,
                ),
        containerColor = animatedContainerColor,
        contentPadding = PaddingValues(Smbsync2Spacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.md),
            ) {
                taskTypeIcon(row)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = row.syncTypeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (row.selectMode) {
                    Checkbox(
                        checked = row.checked,
                        onCheckedChange = { listener.onToggleChecked(row.index, it) },
                        modifier = Modifier.semantics { contentDescription = row.name },
                    )
                } else if (row.syncButtonVisible) {
                    primaryActionButton(
                        text = labels.syncAction,
                        onClick = { listener.onSyncClick(row.index) },
                        modifier = Modifier.semantics { contentDescription = row.syncHint },
                        iconRes = R.drawable.ms_sync,
                    )
                }
            }
            sourceDestinationRow(row)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm),
            ) {
                statusPill(
                    label = row.statusLabel,
                    tone = statusPillTone(row.statusTone),
                )
                statusPill(
                    label = row.activeLabel,
                    tone = statusPillTone(row.activeTone),
                )
            }
            if (row.lastSyncText.isNotEmpty()) {
                Text(
                    text = labels.lastSyncLabel + " " + row.lastSyncText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (row.resultWarning && row.resultText.isNotEmpty()) {
                Text(
                    text = row.resultText,
                    color = statusColors.warning,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (row.running) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = statusColors.running,
                    trackColor = statusColors.runningContainer,
                )
            }
        }
    }
}

@Composable
private fun taskTypeIcon(row: TaskRowState) {
    val statusColors = smbsync2StatusColors()
    val containerColor =
        when {
            row.running -> statusColors.runningContainer
            row.error -> statusColors.errorContainer
            row.testMode -> statusColors.warningContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val contentColor =
        when {
            row.running -> statusColors.running
            row.error -> statusColors.error
            row.testMode -> statusColors.warning
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    Surface(
        modifier = Modifier.size(44.dp),
        shape = MaterialTheme.shapes.small,
        color = containerColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(row.typeIconRes),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = contentColor,
            )
        }
    }
}

@Composable
private fun sourceDestinationRow(row: TaskRowState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.xs),
    ) {
        Icon(
            painter = painterResource(row.masterIconRes),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = row.masterPath,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            painter = painterResource(R.drawable.ms_arrow_right),
            contentDescription = null,
            modifier = Modifier.width(14.dp).height(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
            painter = painterResource(row.targetIconRes),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = row.targetPath,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun statusPillTone(tone: TaskStatusTone): Smbsync2StatusTone =
    when (tone) {
        TaskStatusTone.IDLE -> Smbsync2StatusTone.NEUTRAL
        TaskStatusTone.INFO -> Smbsync2StatusTone.INFO
        TaskStatusTone.SUCCESS -> Smbsync2StatusTone.SUCCESS
        TaskStatusTone.WARNING -> Smbsync2StatusTone.WARNING
        TaskStatusTone.ERROR -> Smbsync2StatusTone.ERROR
        TaskStatusTone.RUNNING -> Smbsync2StatusTone.RUNNING
    }
