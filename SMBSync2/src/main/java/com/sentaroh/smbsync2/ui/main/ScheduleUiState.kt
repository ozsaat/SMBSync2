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

package com.sentaroh.smbsync2.ui.main

import android.content.Context
import androidx.lifecycle.ViewModel
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.ScheduleItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * phase38: schedule-tab state for the Compose screen. The Activity
 * remains the owner of the schedule list and the AdapterScheduleList
 * mutation seam; this state is a published snapshot (one-way, same
 * pattern as MainViewModel from phase37).
 */
data class ScheduleLabels(
    val everyHour: String,
    val everyDay: String,
    val everyMonth: String,
    val dayOfWeek: String,
    val interval: String,
    val minute: String,
    val lastDayOfMonth: String,
    val daysOfWeek: List<String>,
    val allActiveProfile: String,
    val selectedProfileFormat: String,
    val executeSelectedScheduleFormat: String,
    val noScheduleMessage: String,
    val schedulerDisabledMessage: String,
    val actionActivate: String,
    val actionInactivate: String,
    val actionCopy: String,
    val actionRename: String,
    val actionDelete: String,
    val actionSelectAll: String,
    val actionUnselectAll: String,
    val actionClose: String,
    val statusEnabled: String,
    val statusDisabled: String,
    val statusError: String,
    val nextRunLabel: String,
    val runNowLabel: String,
    val taskCountFormat: String,
    val emptyTitle: String,
    val actionAddSchedule: String,
    val editSchedule: String,
    val selectSchedule: String,
    val onboardingTitle: String,
    val onboardingBody: String,
    val onboardingPermissionNote: String,
    val help: String,
) {
    companion object {
        @JvmStatic
        fun fromContext(c: Context): ScheduleLabels =
            ScheduleLabels(
                everyHour = c.getString(R.string.msgs_scheduler_main_spinner_sched_type_every_hour),
                everyDay = c.getString(R.string.msgs_scheduler_main_spinner_sched_type_every_day),
                everyMonth = c.getString(R.string.msgs_scheduler_main_spinner_sched_type_every_month),
                dayOfWeek = c.getString(R.string.msgs_scheduler_main_spinner_sched_type_day_of_week),
                interval = c.getString(R.string.msgs_scheduler_main_spinner_sched_type_interval),
                minute = c.getString(R.string.msgs_scheduler_main_dlg_hdr_minute),
                lastDayOfMonth = c.getString(R.string.msgs_scheduler_info_last_day_of_the_month),
                daysOfWeek =
                    listOf(
                        c.getString(R.string.msgs_scheduler_main_dlg_hdr_sun),
                        c.getString(R.string.msgs_scheduler_main_dlg_hdr_mon),
                        c.getString(R.string.msgs_scheduler_main_dlg_hdr_tue),
                        c.getString(R.string.msgs_scheduler_main_dlg_hdr_wed),
                        c.getString(R.string.msgs_scheduler_main_dlg_hdr_thu),
                        c.getString(R.string.msgs_scheduler_main_dlg_hdr_fri),
                        c.getString(R.string.msgs_scheduler_main_dlg_hdr_sat),
                    ),
                allActiveProfile = c.getString(R.string.msgs_scheduler_info_sync_all_active_profile),
                selectedProfileFormat = c.getString(R.string.msgs_scheduler_info_sync_selected_profile),
                executeSelectedScheduleFormat =
                    c.getString(R.string.msgs_schedule_list_edit_execute_selected_schedule_with_schedule_name),
                noScheduleMessage = c.getString(R.string.msgs_schedule_list_edit_no_schedule),
                schedulerDisabledMessage = c.getString(R.string.msgs_schedule_list_edit_scheduler_disabled),
                actionActivate = c.getString(R.string.msgs_schedule_cont_label_activate),
                actionInactivate = c.getString(R.string.msgs_schedule_cont_label_inactivate),
                actionCopy = c.getString(R.string.msgs_schedule_cont_label_copy),
                actionRename = c.getString(R.string.msgs_schedule_cont_label_rename),
                actionDelete = c.getString(R.string.msgs_schedule_cont_label_delete),
                actionSelectAll = c.getString(R.string.msgs_schedule_cont_label_select_all),
                actionUnselectAll = c.getString(R.string.msgs_schedule_cont_label_unselect_all),
                actionClose = c.getString(R.string.msgs_common_dialog_close),
                statusEnabled = c.getString(R.string.msgs_schedule_card_status_enabled),
                statusDisabled = c.getString(R.string.msgs_schedule_card_status_disabled),
                statusError = c.getString(R.string.msgs_main_sync_history_status_error),
                nextRunLabel = c.getString(R.string.msgs_schedule_card_next_run),
                runNowLabel = c.getString(R.string.msgs_schedule_card_run_now),
                taskCountFormat = c.getString(R.string.msgs_schedule_card_task_count),
                emptyTitle = c.getString(R.string.msgs_schedule_card_empty_title),
                actionAddSchedule = c.getString(R.string.msgs_schedule_cont_label_add),
                editSchedule = c.getString(R.string.msgs_schedule_card_edit),
                selectSchedule = c.getString(R.string.msgs_schedule_card_select),
                onboardingTitle = c.getString(R.string.msgs_onboarding_schedule_title),
                onboardingBody = c.getString(R.string.msgs_onboarding_schedule_body),
                onboardingPermissionNote = c.getString(R.string.msgs_onboarding_schedule_permission_note),
                help = c.getString(R.string.msgs_help),
            )
    }
}

enum class ScheduleStatusTone {
    ACTIVE,
    PAUSED,
    ERROR,
}

data class ScheduleRowState(
    val index: Int,
    val name: String,
    val nextInfo: String,
    val timeInfo: String,
    val recurrenceText: String,
    val taskSummaryText: String,
    val taskCountText: String,
    val statusLabel: String,
    val statusTone: ScheduleStatusTone,
    val errorText: String,
    val enabled: Boolean,
    val checked: Boolean,
    val selectMode: Boolean,
    val schedulerEnabled: Boolean,
    val syncButtonVisible: Boolean,
    val syncHint: String,
)

data class ScheduleUiState(
    val rows: List<ScheduleRowState> = emptyList(),
    val message: String? = null,
    val schedulerEnabled: Boolean = true,
    val selection: SelectionBarState = SelectionBarState(),
)

data class ScheduleOnboardingState(
    val title: String,
    val body: String,
    val permissionNote: String,
    val helpLabel: String,
)

class ScheduleViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    fun publish(state: ScheduleUiState) {
        _uiState.value = state
    }
}

interface ScheduleRowTextProvider {
    fun nextInfo(item: ScheduleItem): String

    fun error(item: ScheduleItem): String
}

/**
 * Pure formatting/mapping half of the schedule tab (oracle-pinned by
 * ScheduleUiStateMapperTest). Mirrors the row formatting previously
 * held in AdapterScheduleList.getView.
 */
object ScheduleUiStateMapper {
    @JvmStatic
    fun buildMessage(
        itemCount: Int,
        schedulerEnabled: Boolean,
        labels: ScheduleLabels,
    ): String? =
        when {
            itemCount == 0 -> labels.noScheduleMessage
            !schedulerEnabled -> labels.schedulerDisabledMessage
            else -> null
        }

    @JvmStatic
    fun buildOnboarding(
        itemCount: Int,
        labels: ScheduleLabels,
    ): ScheduleOnboardingState? {
        if (itemCount != 0) return null
        return ScheduleOnboardingState(
            title = labels.onboardingTitle,
            body = labels.onboardingBody,
            permissionNote = labels.onboardingPermissionNote,
            helpLabel = labels.help,
        )
    }

    @JvmStatic
    fun formatTimeInfo(
        item: ScheduleItem,
        labels: ScheduleLabels,
    ): String =
        when (item.scheduleType) {
            ScheduleItem.SCHEDULER_SCHEDULE_TYPE_EVERY_HOURS -> {
                labels.everyHour + " " + item.scheduleMinutes + " " + labels.minute
            }

            ScheduleItem.SCHEDULER_SCHEDULE_TYPE_EVERY_DAY -> {
                labels.everyDay + " " + item.scheduleHours + ":" + item.scheduleMinutes
            }

            ScheduleItem.SCHEDULER_SCHEDULE_TYPE_EVERY_MONTH -> {
                val day = if (item.scheduleDay == "99") labels.lastDayOfMonth else item.scheduleDay
                labels.everyMonth + " " + day + " " + item.scheduleHours + ":" + item.scheduleMinutes
            }

            ScheduleItem.SCHEDULER_SCHEDULE_TYPE_DAY_OF_THE_WEEK -> {
                val days = item.scheduleDayOfTheWeek
                val selected =
                    labels.daysOfWeek.indices
                        .filter { i -> days.getOrElse(i) { '0' } == '1' }
                        .joinToString(",") { i -> labels.daysOfWeek[i] }
                labels.dayOfWeek + " " + selected + " " + item.scheduleHours + ":" + item.scheduleMinutes
            }

            ScheduleItem.SCHEDULER_SCHEDULE_TYPE_INTERVAL -> {
                labels.interval + " " + item.scheduleMinutes + " " + labels.minute
            }

            else -> {
                ""
            }
        }

    @JvmStatic
    fun formatSyncProfile(
        item: ScheduleItem,
        labels: ScheduleLabels,
    ): String =
        if (item.syncAutoSyncTask) {
            labels.allActiveProfile
        } else {
            String.format(labels.selectedProfileFormat, item.syncTaskList)
        }

    @JvmStatic
    fun formatTaskCount(
        item: ScheduleItem,
        labels: ScheduleLabels,
    ): String {
        if (item.syncAutoSyncTask) return ""
        val count = item.syncTaskList.split(",").count { it.trim().isNotEmpty() }
        return String.format(labels.taskCountFormat, count)
    }

    @JvmStatic
    fun buildSelection(
        selectMode: Boolean,
        selectedCount: Int,
        totalCount: Int,
        anySelectedEnabled: Boolean,
        anySelectedDisabled: Boolean,
        labels: ScheduleLabels,
    ): SelectionBarState {
        if (!selectMode || totalCount == 0) return SelectionBarState()
        val actions = ArrayList<SelectionActionEntry>()
        if (selectedCount > 0 && anySelectedDisabled) {
            actions.add(SelectionActionEntry(SelectionAction.ACTIVATE, labels.actionActivate))
        }
        if (selectedCount > 0 && anySelectedEnabled) {
            actions.add(SelectionActionEntry(SelectionAction.INACTIVATE, labels.actionInactivate))
        }
        if (selectedCount == 1) {
            actions.add(SelectionActionEntry(SelectionAction.COPY, labels.actionCopy))
            actions.add(SelectionActionEntry(SelectionAction.RENAME, labels.actionRename))
        }
        if (selectedCount > 0) {
            actions.add(SelectionActionEntry(SelectionAction.DELETE, labels.actionDelete))
        }
        if (selectedCount != totalCount) {
            actions.add(SelectionActionEntry(SelectionAction.SELECT_ALL, labels.actionSelectAll))
        }
        if (selectedCount > 0) {
            actions.add(SelectionActionEntry(SelectionAction.UNSELECT_ALL, labels.actionUnselectAll))
        }
        return SelectionBarState(
            active = true,
            selectedCount = selectedCount,
            totalCount = totalCount,
            actions = actions,
            closeLabel = labels.actionClose,
        )
    }

    @JvmStatic
    fun buildRows(
        items: List<ScheduleItem>,
        schedulerEnabled: Boolean,
        selectMode: Boolean,
        labels: ScheduleLabels,
        textProvider: ScheduleRowTextProvider,
    ): List<ScheduleRowState> {
        val rows =
            items.mapIndexed { index, item ->
                val error = textProvider.error(item)
                val recurrence = formatTimeInfo(item, labels)
                val taskSummary = formatSyncProfile(item, labels)
                val statusLabel =
                    when {
                        error.isNotEmpty() -> labels.statusError
                        item.scheduleEnabled -> labels.statusEnabled
                        else -> labels.statusDisabled
                    }
                val statusTone =
                    when {
                        error.isNotEmpty() -> ScheduleStatusTone.ERROR
                        item.scheduleEnabled -> ScheduleStatusTone.ACTIVE
                        else -> ScheduleStatusTone.PAUSED
                    }
                ScheduleRowState(
                    index = index,
                    name = item.scheduleName,
                    nextInfo = textProvider.nextInfo(item),
                    timeInfo = recurrence + " " + taskSummary,
                    recurrenceText = recurrence,
                    taskSummaryText = taskSummary,
                    taskCountText = formatTaskCount(item, labels),
                    statusLabel = statusLabel,
                    statusTone = statusTone,
                    errorText = error,
                    enabled = item.scheduleEnabled,
                    checked = item.isChecked,
                    selectMode = selectMode,
                    schedulerEnabled = schedulerEnabled,
                    syncButtonVisible = !selectMode && error.isEmpty(),
                    syncHint = String.format(labels.executeSelectedScheduleFormat, item.scheduleName),
                )
            }
        val (enabledRows, disabledRows) = rows.partition { it.enabled }
        return enabledRows + disabledRows
    }
}
