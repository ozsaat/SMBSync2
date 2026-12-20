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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.compose.components.Smbsync2StatusTone
import com.sentaroh.android.SMBSync2.compose.components.emptyState
import com.sentaroh.android.SMBSync2.compose.components.onboardingCard
import com.sentaroh.android.SMBSync2.compose.components.primaryActionButton
import com.sentaroh.android.SMBSync2.compose.components.sectionHeader
import com.sentaroh.android.SMBSync2.compose.components.smbsync2Card
import com.sentaroh.android.SMBSync2.compose.components.statusPill
import com.sentaroh.smbsync2.ui.main.ScheduleLabels
import com.sentaroh.smbsync2.ui.main.ScheduleRowState
import com.sentaroh.smbsync2.ui.main.ScheduleStatusTone
import com.sentaroh.smbsync2.ui.main.ScheduleUiState
import com.sentaroh.smbsync2.ui.main.ScheduleUiStateMapper
import com.sentaroh.smbsync2.ui.main.ScheduleViewModel
import com.sentaroh.smbsync2.ui.main.SelectionAction
import com.sentaroh.smbsync2.ui.motion.Smbsync2Motion

/**
 * phase38: Java-friendly listener the Compose schedule tab dispatches
 * row interactions to. Implemented by ActivityMain; the indices are
 * adapter positions identical to the legacy AdapterScheduleList
 * click paths.
 */
interface ScheduleTabListener {
    fun onRowClick(index: Int)

    fun onRowLongClick(index: Int)

    fun onToggleEnabled(
        index: Int,
        checked: Boolean,
    )

    fun onToggleChecked(
        index: Int,
        checked: Boolean,
    )

    fun onSyncClick(index: Int)

    fun onSelectionAction(action: SelectionAction)

    fun onSelectionClose()

    fun onAddSchedule()

    fun onHelp()
}

object ScheduleTabHost {
    @JvmStatic
    fun createView(
        activity: Activity,
        screenThemeValue: String,
        dynamicColor: Boolean,
        viewModel: ScheduleViewModel,
        labels: ScheduleLabels,
        listener: ScheduleTabListener,
    ): ComposeView {
        val composeView = ComposeView(activity)
        composeView.setContent {
            val state by viewModel.uiState.collectAsState()
            smbsync2ComposeTheme(
                usedTheme = Smbsync2ThemeSetting.discriminator(screenThemeValue),
                dynamicColor = dynamicColor,
            ) {
                scheduleTabScreen(
                    state = state,
                    labels = labels,
                    listener = listener,
                )
            }
        }
        return composeView
    }
}

@Composable
fun scheduleTabScreen(
    state: ScheduleUiState,
    labels: ScheduleLabels,
    listener: ScheduleTabListener,
) {
    val listState = rememberLazyListState()
    val motionEnabled = rememberSmbsync2MotionEnabled()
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
                    val onboarding = ScheduleUiStateMapper.buildOnboarding(state.rows.size, labels)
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
                            message = state.message ?: labels.noScheduleMessage,
                            icon = painterResource(R.drawable.ms_schedule),
                            action = {
                                primaryActionButton(
                                    text = labels.actionAddSchedule,
                                    onClick = { listener.onAddSchedule() },
                                    iconRes = R.drawable.ms_add,
                                )
                            },
                        )
                        if (onboarding != null) {
                            Spacer(modifier = Modifier.height(Smbsync2Spacing.lg))
                            onboardingCard(
                                title = onboarding.title,
                                body = onboarding.body,
                                steps = emptyList(),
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
                    state.message?.let { message ->
                        scheduleWarningBanner(message)
                    }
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
                        val enabledRows = state.rows.filter { it.enabled }
                        val disabledRows = state.rows.filter { !it.enabled }
                        if (enabledRows.isNotEmpty()) {
                            item(key = "section_enabled") {
                                sectionHeader(
                                    title = labels.statusEnabled,
                                    modifier =
                                        Modifier.padding(
                                            start = Smbsync2Spacing.xs,
                                            end = Smbsync2Spacing.xs,
                                            top = Smbsync2Spacing.sm,
                                        ),
                                )
                            }
                            items(enabledRows, key = { it.index }) { row ->
                                scheduleCard(
                                    row = row,
                                    labels = labels,
                                    motionEnabled = motionEnabled,
                                    listener = listener,
                                )
                            }
                        }
                        if (disabledRows.isNotEmpty()) {
                            item(key = "section_disabled") {
                                sectionHeader(
                                    title = labels.statusDisabled,
                                    modifier =
                                        Modifier.padding(
                                            start = Smbsync2Spacing.xs,
                                            end = Smbsync2Spacing.xs,
                                            top = Smbsync2Spacing.sm,
                                        ),
                                )
                            }
                            items(disabledRows, key = { it.index }) { row ->
                                scheduleCard(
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
}

@Composable
private fun scheduleWarningBanner(message: String) {
    val statusColors = smbsync2StatusColors()
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = Smbsync2Spacing.screenGutter,
                    end = Smbsync2Spacing.screenGutter,
                    top = Smbsync2Spacing.sm,
                ),
    ) {
        smbsync2Card(
            modifier = Modifier.fillMaxWidth(),
            containerColor = statusColors.warningContainer,
            contentPadding = PaddingValues(Smbsync2Spacing.md),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ms_warning),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = statusColors.warning,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = statusColors.warning,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun scheduleCard(
    row: ScheduleRowState,
    labels: ScheduleLabels,
    motionEnabled: Boolean,
    listener: ScheduleTabListener,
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
                    onClickLabel =
                        if (row.selectMode) {
                            labels.selectSchedule
                        } else {
                            labels.editSchedule
                        },
                    onLongClickLabel =
                        if (row.selectMode) {
                            null
                        } else {
                            labels.selectSchedule
                        },
                ),
        containerColor = animatedContainerColor,
        contentPadding = PaddingValues(Smbsync2Spacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.md),
            ) {
                scheduleTypeIcon(row)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = row.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = row.recurrenceText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (row.selectMode) {
                    Checkbox(
                        checked = row.checked,
                        onCheckedChange = { listener.onToggleChecked(row.index, it) },
                        modifier =
                            Modifier.semantics {
                                contentDescription = row.name + " " + labels.selectSchedule
                            },
                    )
                } else {
                    Switch(
                        checked = row.enabled,
                        enabled = row.schedulerEnabled,
                        onCheckedChange = { listener.onToggleEnabled(row.index, it) },
                        modifier = Modifier.semantics { contentDescription = row.name },
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm),
            ) {
                statusPill(
                    label = row.statusLabel,
                    tone = statusPillTone(row.statusTone),
                )
                if (row.taskCountText.isNotEmpty()) {
                    statusPill(
                        label = row.taskCountText,
                        tone = Smbsync2StatusTone.INFO,
                    )
                }
            }
            if (row.errorText.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = statusColors.errorContainer,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(Smbsync2Spacing.md),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ms_error),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = statusColors.error,
                        )
                        Text(
                            text = row.errorText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = statusColors.error,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text(
                    text = row.nextInfo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.xs)) {
                    Text(
                        text = labels.nextRunLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = row.nextInfo,
                        style = MaterialTheme.typography.bodyLarge,
                        color =
                            if (row.enabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = row.taskSummaryText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (row.syncButtonVisible) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    primaryActionButton(
                        text = labels.runNowLabel,
                        onClick = { listener.onSyncClick(row.index) },
                        modifier = Modifier.semantics { contentDescription = row.syncHint },
                        iconRes = R.drawable.ms_schedule,
                    )
                }
            }
        }
    }
}

@Composable
private fun scheduleTypeIcon(row: ScheduleRowState) {
    val statusColors = smbsync2StatusColors()
    val containerColor =
        when {
            row.errorText.isNotEmpty() -> statusColors.errorContainer
            !row.enabled -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> statusColors.infoContainer
        }
    val contentColor =
        when {
            row.errorText.isNotEmpty() -> statusColors.error
            !row.enabled -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> statusColors.info
        }
    Surface(
        modifier = Modifier.size(44.dp),
        shape = MaterialTheme.shapes.small,
        color = containerColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ms_schedule),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = contentColor,
            )
        }
    }
}

private fun statusPillTone(tone: ScheduleStatusTone): Smbsync2StatusTone =
    when (tone) {
        ScheduleStatusTone.ACTIVE -> Smbsync2StatusTone.SUCCESS
        ScheduleStatusTone.PAUSED -> Smbsync2StatusTone.NEUTRAL
        ScheduleStatusTone.ERROR -> Smbsync2StatusTone.ERROR
    }
