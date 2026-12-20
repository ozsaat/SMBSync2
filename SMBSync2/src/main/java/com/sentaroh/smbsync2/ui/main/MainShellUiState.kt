/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights to use,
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
import com.sentaroh.android.SMBSync2.SyncTaskItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * phase42: destinations of the main app shell. The four-destination
 * bottom navigation replaces the retired tab-strip chrome while the
 * existing adapter/ViewPager mutation seams stay untouched.
 */
enum class ShellDestination {
    TASKS,
    SCHEDULE,
    HISTORY,
    MESSAGES,
}

/**
 * phase42: actions reachable from the shell (top app bar, overflow menu
 * and context FAB). Ids are shell-owned because the legacy menu_top.xml
 * action bar menu is retired from the main screen chrome.
 */
enum class ShellAction {
    SYNC,
    SCHEDULER_TOGGLE,
    EXEC_SCHEDULE,
    SETTINGS,
    ABOUT,
    BROWSE_LOG,
    EXPORT,
    IMPORT,
    LOG_MANAGEMENT,
    ADD_TASK,
    ADD_SCHEDULE,
}

data class ShellActionState(
    val action: ShellAction,
    val label: String,
    val visible: Boolean = true,
    val enabled: Boolean = true,
    val alternateIcon: Boolean = false,
    val longPressHint: String? = null,
)

data class ShellDestinationState(
    val destination: ShellDestination,
    val label: String,
    val selected: Boolean,
)

data class ShellFabState(
    val visible: Boolean = false,
    val action: ShellAction? = null,
    val contentDescription: String = "",
)

data class ShellLabels(
    val tasks: String,
    val schedule: String,
    val history: String,
    val messages: String,
    val actionSync: String,
    val actionScheduler: String,
    val actionExecSchedule: String,
    val actionSettings: String,
    val actionAbout: String,
    val actionBrowseLog: String,
    val actionExport: String,
    val actionImport: String,
    val actionLogManagement: String,
    val overflowDescription: String,
    val fabAddTask: String,
    val fabAddSchedule: String,
    val hintSyncAll: String,
    val hintSyncSelected: String,
    val hintSchedulerEnable: String,
    val hintSchedulerDisable: String,
    val hintExecAll: String,
    val hintExecSelected: String,
) {
    companion object {
        @JvmStatic
        fun fromContext(c: Context): ShellLabels =
            ShellLabels(
                tasks = c.getString(R.string.msgs_tab_name_prof),
                schedule = c.getString(R.string.msgs_tab_name_schedule),
                history = c.getString(R.string.msgs_tab_name_history),
                messages = c.getString(R.string.msgs_tab_name_messages),
                actionSync = c.getString(R.string.msgs_menu_sync),
                actionScheduler = c.getString(R.string.msgs_menu_scheduler),
                actionExecSchedule = c.getString(R.string.msgs_menu_exec_schedule),
                actionSettings = c.getString(R.string.msgs_menu_settings),
                actionAbout = c.getString(R.string.msgs_menu_about),
                actionBrowseLog = c.getString(R.string.msgs_menu_browse_logfile),
                actionExport = c.getString(R.string.msgs_menu_export),
                actionImport = c.getString(R.string.msgs_menu_import),
                actionLogManagement = c.getString(R.string.msgs_menu_log_management),
                overflowDescription = c.getString(R.string.msgs_menu_more_options),
                fabAddTask = c.getString(R.string.msgs_prof_cont_label_add_sync),
                fabAddSchedule = c.getString(R.string.msgs_schedule_cont_label_add),
                hintSyncAll = c.getString(R.string.msgs_main_sync_auto_profiles_toast),
                hintSyncSelected = c.getString(R.string.msgs_main_sync_selected_profiles_toast),
                hintSchedulerEnable =
                    c.getString(R.string.msgs_schedule_list_edit_scheduler_service_toggle_enable),
                hintSchedulerDisable =
                    c.getString(R.string.msgs_schedule_list_edit_scheduler_service_toggle_disable),
                hintExecAll = c.getString(R.string.msgs_schedule_list_edit_execute_all_enabled_schedule),
                hintExecSelected = c.getString(R.string.msgs_schedule_list_edit_execute_selected_schedule),
            )
    }
}

data class ShellUiState(
    val destination: ShellDestination = ShellDestination.TASKS,
    val title: String = "",
    val destinations: List<ShellDestinationState> = emptyList(),
    val primaryActions: List<ShellActionState> = emptyList(),
    val utilityActions: List<ShellActionState> = emptyList(),
    val overflowActions: List<ShellActionState> = emptyList(),
    val overflowDescription: String = "",
    val selectionActive: Boolean = false,
    val schedulerEnabled: Boolean = true,
    val fab: ShellFabState = ShellFabState(),
)

class MainShellViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ShellUiState())
    val uiState: StateFlow<ShellUiState> = _uiState.asStateFlow()

    fun publish(state: ShellUiState) {
        _uiState.value = state
    }
}

fun interface MainShellScheduleValidator {
    fun isValid(schedule: ScheduleItem): Boolean
}

/**
 * phase42: pure availability predicates matching the legacy
 * onPrepareOptionsMenu rules (oracle-pinned by
 * MainShellUiStateMapperTest). Kept out of ActivityMain so the
 * auto/selection/error/validity combinations stay JVM-testable.
 */
object MainShellAvailability {
    @JvmStatic
    fun hasSyncableTask(
        tasks: List<SyncTaskItem>?,
        taskSelectionActive: Boolean,
    ): Boolean {
        if (tasks == null) return false
        for (task in tasks) {
            if ((task.isSyncTaskAuto() && !task.isSyncTestMode()) || taskSelectionActive) {
                if (!task.isSyncTaskError()) return true
            }
        }
        return false
    }

    @JvmStatic
    fun hasExecutableSchedule(
        schedules: List<ScheduleItem>?,
        scheduleSelectionActive: Boolean,
        validator: MainShellScheduleValidator,
    ): Boolean {
        if (schedules == null) return false
        for (schedule in schedules) {
            if (schedule.scheduleEnabled || scheduleSelectionActive) {
                if (validator.isValid(schedule)) return true
            }
        }
        return false
    }
}

/**
 * phase42: pure shell-state mapper (oracle-pinned by
 * MainShellUiStateMapperTest). Decides titles, destination list,
 * context top actions, legacy overflow actions and context FAB from the
 * activity's published snapshot; no Android calls here.
 */
object MainShellUiStateMapper {
    @JvmStatic
    fun buildState(
        destination: ShellDestination,
        labels: ShellLabels,
        uiEnabled: Boolean,
        taskSyncAvailable: Boolean,
        scheduleHasItems: Boolean,
        scheduleExecutableAvailable: Boolean,
        schedulerSyncEnabled: Boolean,
        externalStorageMounted: Boolean,
        logOption: Boolean,
        taskSelectionActive: Boolean,
        scheduleSelectionActive: Boolean,
        historySelectionActive: Boolean,
        messageActionBarVisible: Boolean,
    ): ShellUiState {
        val selectionActive =
            when (destination) {
                ShellDestination.TASKS -> taskSelectionActive
                ShellDestination.SCHEDULE -> scheduleSelectionActive
                ShellDestination.HISTORY -> historySelectionActive
                ShellDestination.MESSAGES -> messageActionBarVisible
            }
        val destinations =
            listOf(
                ShellDestinationState(ShellDestination.TASKS, labels.tasks, destination == ShellDestination.TASKS),
                ShellDestinationState(
                    ShellDestination.SCHEDULE,
                    labels.schedule,
                    destination == ShellDestination.SCHEDULE,
                ),
                ShellDestinationState(
                    ShellDestination.HISTORY,
                    labels.history,
                    destination == ShellDestination.HISTORY,
                ),
                ShellDestinationState(
                    ShellDestination.MESSAGES,
                    labels.messages,
                    destination == ShellDestination.MESSAGES,
                ),
            )
        val title =
            when (destination) {
                ShellDestination.TASKS -> labels.tasks
                ShellDestination.SCHEDULE -> labels.schedule
                ShellDestination.HISTORY -> labels.history
                ShellDestination.MESSAGES -> labels.messages
            }
        val primaryActions = ArrayList<ShellActionState>()
        if (uiEnabled) {
            if (destination == ShellDestination.TASKS && taskSyncAvailable) {
                primaryActions.add(
                    ShellActionState(
                        action = ShellAction.SYNC,
                        label = labels.actionSync,
                        longPressHint = if (taskSelectionActive) labels.hintSyncSelected else labels.hintSyncAll,
                    ),
                )
            }
            if (destination == ShellDestination.SCHEDULE && scheduleHasItems) {
                primaryActions.add(
                    ShellActionState(
                        action = ShellAction.SCHEDULER_TOGGLE,
                        label = labels.actionScheduler,
                        alternateIcon = !schedulerSyncEnabled,
                        longPressHint =
                            if (schedulerSyncEnabled) {
                                labels.hintSchedulerDisable
                            } else {
                                labels.hintSchedulerEnable
                            },
                    ),
                )
                if (scheduleExecutableAvailable) {
                    primaryActions.add(
                        ShellActionState(
                            action = ShellAction.EXEC_SCHEDULE,
                            label = labels.actionExecSchedule,
                            longPressHint =
                                if (scheduleSelectionActive) {
                                    labels.hintExecSelected
                                } else {
                                    labels.hintExecAll
                                },
                        ),
                    )
                }
            }
        }
        val utilityActions =
            listOf(
                ShellActionState(
                    action = ShellAction.SETTINGS,
                    label = labels.actionSettings,
                    visible = !selectionActive,
                    enabled = uiEnabled,
                ),
                ShellActionState(
                    action = ShellAction.ABOUT,
                    label = labels.actionAbout,
                    visible = !selectionActive,
                    enabled = uiEnabled,
                ),
            )
        val overflowActions =
            listOf(
                ShellActionState(
                    action = ShellAction.BROWSE_LOG,
                    label = labels.actionBrowseLog,
                    visible = !selectionActive && logOption,
                    enabled = externalStorageMounted && logOption,
                ),
                ShellActionState(
                    action = ShellAction.EXPORT,
                    label = labels.actionExport,
                    visible = !selectionActive,
                    enabled = uiEnabled && externalStorageMounted,
                ),
                ShellActionState(
                    action = ShellAction.IMPORT,
                    label = labels.actionImport,
                    visible = !selectionActive,
                    enabled = uiEnabled && externalStorageMounted,
                ),
                ShellActionState(
                    action = ShellAction.LOG_MANAGEMENT,
                    label = labels.actionLogManagement,
                    visible = !selectionActive,
                    enabled = uiEnabled && externalStorageMounted,
                ),
            )
        val fab =
            when {
                uiEnabled && !selectionActive && destination == ShellDestination.TASKS -> {
                    ShellFabState(
                        visible = true,
                        action = ShellAction.ADD_TASK,
                        contentDescription = labels.fabAddTask,
                    )
                }

                uiEnabled && !selectionActive && destination == ShellDestination.SCHEDULE -> {
                    ShellFabState(
                        visible = true,
                        action = ShellAction.ADD_SCHEDULE,
                        contentDescription = labels.fabAddSchedule,
                    )
                }

                else -> {
                    ShellFabState()
                }
            }
        return ShellUiState(
            destination = destination,
            title = title,
            destinations = destinations,
            primaryActions = primaryActions,
            utilityActions = utilityActions,
            overflowActions = overflowActions,
            overflowDescription = labels.overflowDescription,
            selectionActive = selectionActive,
            schedulerEnabled = schedulerSyncEnabled,
            fab = fab,
        )
    }
}
