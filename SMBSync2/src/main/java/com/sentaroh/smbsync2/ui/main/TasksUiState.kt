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
import com.sentaroh.android.SMBSync2.SyncTaskItem
import com.sentaroh.android.SMBSync2.TaskUndo
import com.sentaroh.android.Utilities.SafManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * phase38b: tasks-tab state for the Compose screen. The Activity
 * remains the owner of the task list and the AdapterSyncTask mutation
 * seam; this state is a published snapshot (one-way, same pattern as
 * ScheduleViewModel from phase38a).
 */
data class TasksLabels(
    val activeAuto: String,
    val activeManual: String,
    val activeTest: String,
    val statusRunning: String,
    val statusSuccess: String,
    val statusError: String,
    val statusCancel: String,
    val statusWarning: String,
    val typeMirror: String,
    val typeCopy: String,
    val typeMove: String,
    val typeSync: String,
    val typeArchive: String,
    val wifiOptionUnsupported: String,
    val syncHintFormat: String,
    val emptyMessage: String,
    val actionActivate: String,
    val actionInactivate: String,
    val actionCopy: String,
    val actionRename: String,
    val actionDelete: String,
    val actionMoveUp: String,
    val actionMoveDown: String,
    val actionSelectAll: String,
    val actionUnselectAll: String,
    val actionClose: String,
    val undo: String,
    val deletedFormat: String,
    val statusIdle: String,
    val emptyTitle: String,
    val actionCreateTask: String,
    val syncAction: String,
    val editTask: String,
    val selectTask: String,
    val lastSyncLabel: String,
    val summaryTasks: String,
    val onboardingTitle: String,
    val onboardingBody: String,
    val onboardingSteps: String,
    val onboardingPermissionNote: String,
    val help: String,
) {
    companion object {
        @JvmStatic
        fun fromContext(c: Context): TasksLabels =
            TasksLabels(
                activeAuto = c.getString(R.string.msgs_main_sync_list_array_activ_activ),
                activeManual = c.getString(R.string.msgs_main_sync_list_array_activ_inact),
                activeTest = c.getString(R.string.msgs_main_sync_list_array_activ_test),
                statusRunning = c.getString(R.string.msgs_main_sync_history_status_running),
                statusSuccess = c.getString(R.string.msgs_main_sync_history_status_success),
                statusError = c.getString(R.string.msgs_main_sync_history_status_error),
                statusCancel = c.getString(R.string.msgs_main_sync_history_status_cancel),
                statusWarning = c.getString(R.string.msgs_main_sync_history_status_warning),
                typeMirror = c.getString(R.string.msgs_main_sync_list_array_mtype_mirr),
                typeCopy = c.getString(R.string.msgs_main_sync_list_array_mtype_copy),
                typeMove = c.getString(R.string.msgs_main_sync_list_array_mtype_move),
                typeSync = c.getString(R.string.msgs_main_sync_list_array_mtype_sync),
                typeArchive = c.getString(R.string.msgs_main_sync_list_array_mtype_archive),
                wifiOptionUnsupported =
                    c.getString(R.string.msgs_main_permission_ap_list_no_longer_available_task_list_msg),
                syncHintFormat = c.getString(R.string.msgs_main_sync_profile),
                emptyMessage = c.getString(R.string.msgs_main_sync_task_press_add_button_to_create_new_sync_task),
                actionActivate = c.getString(R.string.msgs_prof_cont_label_activate),
                actionInactivate = c.getString(R.string.msgs_prof_cont_label_inactivate),
                actionCopy = c.getString(R.string.msgs_prof_cont_label_copy),
                actionRename = c.getString(R.string.msgs_prof_cont_label_rename),
                actionDelete = c.getString(R.string.msgs_prof_cont_label_delete),
                actionMoveUp = c.getString(R.string.msgs_prof_cont_label_up),
                actionMoveDown = c.getString(R.string.msgs_prof_cont_label_down),
                actionSelectAll = c.getString(R.string.msgs_prof_cont_label_select_all),
                actionUnselectAll = c.getString(R.string.msgs_prof_cont_label_unselect_all),
                actionClose = c.getString(R.string.msgs_common_dialog_close),
                undo = c.getString(R.string.msgs_undo),
                deletedFormat = c.getString(R.string.msgs_main_tasks_deleted_with_undo),
                statusIdle = c.getString(R.string.msgs_main_tasks_status_idle),
                emptyTitle = c.getString(R.string.msgs_no_profile_entry),
                actionCreateTask = c.getString(R.string.msgs_prof_cont_label_add_sync),
                syncAction = c.getString(R.string.msgs_menu_sync),
                editTask = c.getString(R.string.msgs_edit_sync_profile),
                selectTask = c.getString(R.string.msgs_main_tasks_select_task),
                lastSyncLabel = c.getString(R.string.msgs_main_sync_list_array_last_sync_time),
                summaryTasks = c.getString(R.string.msgs_main_tasks_summary_tasks),
                onboardingTitle = c.getString(R.string.msgs_onboarding_tasks_title),
                onboardingBody = c.getString(R.string.msgs_onboarding_tasks_body),
                onboardingSteps = c.getString(R.string.msgs_onboarding_tasks_steps),
                onboardingPermissionNote = c.getString(R.string.msgs_onboarding_permission_note),
                help = c.getString(R.string.msgs_help),
            )
    }
}

data class TaskFolderRoots(
    val sdcardRoot: String,
    val usbRoot: String,
)

data class TaskFolderDisplay(
    val path: String,
    val iconRes: Int,
    val disabled: Boolean,
)

enum class TaskStatusTone {
    IDLE,
    INFO,
    SUCCESS,
    WARNING,
    ERROR,
    RUNNING,
}

data class TaskStatusDisplay(
    val label: String,
    val tone: TaskStatusTone,
)

data class TasksSummary(
    val totalCount: Int = 0,
    val autoCount: Int = 0,
    val runningCount: Int = 0,
)

data class TasksOnboardingState(
    val title: String,
    val body: String,
    val steps: List<String>,
    val permissionNote: String,
    val helpLabel: String,
)

data class TaskRowState(
    val index: Int,
    val seqText: String,
    val name: String,
    val activeLabel: String,
    val activeTone: TaskStatusTone,
    val syncTypeLabel: String,
    val typeIconRes: Int,
    val masterPath: String,
    val masterIconRes: Int,
    val targetPath: String,
    val targetIconRes: Int,
    val resultText: String,
    val resultWarning: Boolean,
    val statusLabel: String,
    val statusTone: TaskStatusTone,
    val lastSyncText: String,
    val running: Boolean,
    val testMode: Boolean,
    val error: Boolean,
    val selectMode: Boolean,
    val checked: Boolean,
    val syncButtonVisible: Boolean,
    val syncHint: String,
)

data class TasksUiState
    @JvmOverloads
    constructor(
        val rows: List<TaskRowState> = emptyList(),
        val message: String? = null,
        val selection: SelectionBarState = SelectionBarState(),
        val summary: TasksSummary = TasksSummary(),
    )

data class TasksSnackbar(
    val id: Int,
    val message: String,
    val actionLabel: String,
)

class TasksViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(TasksUiState())
    val uiState: StateFlow<TasksUiState> = _uiState.asStateFlow()

    private val _snackbar = MutableStateFlow<TasksSnackbar?>(null)
    val snackbar: StateFlow<TasksSnackbar?> = _snackbar.asStateFlow()

    fun publish(state: TasksUiState) {
        _uiState.value = state
    }

    // Main-thread only. Keep the payload out of UI snapshots and SavedStateHandle.
    private var pending: TaskUndo? = null
    private var expiresAt = 0L
    private var nextId = 0

    fun offerUndo(
        undo: TaskUndo,
        message: String,
        action: String,
        now: Long,
        timeout: Long,
    ): Int {
        val id = ++nextId
        pending = undo
        expiresAt = now + timeout
        _snackbar.value = TasksSnackbar(id, message, action)
        return id
    }

    fun currentUndo(now: Long): TaskUndo? {
        if (pending != null && now >= expiresAt) discardUndo()
        return pending
    }

    fun takeUndo(
        id: Int,
        now: Long,
    ): TaskUndo? {
        if (_snackbar.value?.id != id) return null
        val undo = currentUndo(now)
        discardUndo()
        return undo
    }

    fun showSnackbar(snackbar: TasksSnackbar) {
        pending = null
        _snackbar.value = snackbar
    }

    fun clearSnackbar(id: Int) {
        if (_snackbar.value?.id == id) discardUndo()
    }

    fun discardUndo() {
        pending = null
        _snackbar.value = null
    }

    override fun onCleared() {
        discardUndo()
    }
}

data class ListScrollRequest(
    val id: Int,
    val position: Int,
    val offset: Int,
    val smooth: Boolean,
)

/**
 * phase38b scroll seam replacing the legacy ListView scroll calls from
 * Java (SyncTaskUtil/SyncTaskEditor/SyncThread/ActivityMain); shared
 * by the history tab since phase38c. The Compose LazyColumn feeds back
 * its visible item and consumes one-shot scroll requests.
 */
class ListScrollController {
    @Volatile
    var firstVisibleIndex: Int = 0
        private set

    @Volatile
    var firstVisibleScrollOffset: Int = 0
        private set

    private val _scrollRequest = MutableStateFlow(ListScrollRequest(0, 0, 0, false))
    val scrollRequest: StateFlow<ListScrollRequest> = _scrollRequest.asStateFlow()

    private var nextRequestId = 1

    fun requestScrollTo(
        position: Int,
        offset: Int,
    ) {
        if (position < 0) return
        _scrollRequest.value = ListScrollRequest(nextRequestId++, position, offset, false)
    }

    fun smoothScrollTo(position: Int) {
        if (position < 0) return
        _scrollRequest.value = ListScrollRequest(nextRequestId++, position, 0, true)
    }

    fun updateVisible(
        index: Int,
        offset: Int,
    ) {
        firstVisibleIndex = index
        firstVisibleScrollOffset = offset
    }
}

interface TaskRowTextProvider {
    fun nameError(item: SyncTaskItem): String
}

/**
 * Pure formatting/mapping half of the tasks tab (oracle-pinned by
 * TasksUiStateMapperTest). Mirrors the row formatting previously held
 * in AdapterSyncTask.getView.
 */
object TasksUiStateMapper {
    @JvmStatic
    fun buildMessage(
        itemCount: Int,
        labels: TasksLabels,
    ): String? = if (itemCount == 0) labels.emptyMessage else null

    @JvmStatic
    fun buildOnboarding(
        itemCount: Int,
        labels: TasksLabels,
    ): TasksOnboardingState? {
        if (itemCount != 0) return null
        val steps =
            labels.onboardingSteps
                .split("\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        return TasksOnboardingState(
            title = labels.onboardingTitle,
            body = labels.onboardingBody,
            steps = steps,
            permissionNote = labels.onboardingPermissionNote,
            helpLabel = labels.help,
        )
    }

    @JvmStatic
    fun formatActiveLabel(
        item: SyncTaskItem,
        labels: TasksLabels,
    ): String =
        when {
            item.isSyncTestMode() -> labels.activeTest
            item.isSyncTaskAuto() -> labels.activeAuto
            else -> labels.activeManual
        }

    @JvmStatic
    fun formatSyncType(
        item: SyncTaskItem,
        labels: TasksLabels,
    ): String =
        when (item.getSyncTaskType()) {
            SyncTaskItem.SYNC_TASK_TYPE_MIRROR -> labels.typeMirror
            SyncTaskItem.SYNC_TASK_TYPE_MOVE -> labels.typeMove
            SyncTaskItem.SYNC_TASK_TYPE_COPY -> labels.typeCopy
            SyncTaskItem.SYNC_TASK_TYPE_SYNC -> labels.typeSync
            SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE -> labels.typeArchive
            else -> "ERR"
        }

    @JvmStatic
    fun formatTypeIcon(item: SyncTaskItem): Int =
        when (item.getSyncTaskType()) {
            SyncTaskItem.SYNC_TASK_TYPE_MIRROR -> R.drawable.ms_sync
            SyncTaskItem.SYNC_TASK_TYPE_MOVE -> R.drawable.ms_arrow_right
            SyncTaskItem.SYNC_TASK_TYPE_COPY -> R.drawable.ms_folder
            SyncTaskItem.SYNC_TASK_TYPE_SYNC -> R.drawable.ms_rotate_right
            SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE -> R.drawable.ms_archive
            else -> R.drawable.ms_sync
        }

    @JvmStatic
    fun formatActiveTone(item: SyncTaskItem): TaskStatusTone =
        when {
            item.isSyncTestMode() -> TaskStatusTone.WARNING
            item.isSyncTaskAuto() -> TaskStatusTone.INFO
            else -> TaskStatusTone.IDLE
        }

    @JvmStatic
    fun formatStatusPill(
        item: SyncTaskItem,
        labels: TasksLabels,
        resultWarning: Boolean,
    ): TaskStatusDisplay {
        if (item.isSyncTaskRunning()) {
            return TaskStatusDisplay(labels.statusRunning, TaskStatusTone.RUNNING)
        }
        if (resultWarning || item.isSyncTaskError()) {
            return TaskStatusDisplay(labels.statusError, TaskStatusTone.ERROR)
        }
        if (item.getLastSyncTime().isEmpty()) {
            return TaskStatusDisplay(labels.statusIdle, TaskStatusTone.IDLE)
        }
        return when (item.getLastSyncResult()) {
            SyncTaskItem.SYNC_STATUS_SUCCESS -> TaskStatusDisplay(labels.statusSuccess, TaskStatusTone.SUCCESS)
            SyncTaskItem.SYNC_STATUS_CANCEL -> TaskStatusDisplay(labels.statusCancel, TaskStatusTone.IDLE)
            SyncTaskItem.SYNC_STATUS_ERROR -> TaskStatusDisplay(labels.statusError, TaskStatusTone.ERROR)
            SyncTaskItem.SYNC_STATUS_WARNING -> TaskStatusDisplay(labels.statusWarning, TaskStatusTone.WARNING)
            else -> TaskStatusDisplay(labels.statusIdle, TaskStatusTone.IDLE)
        }
    }

    @JvmStatic
    fun buildSummary(items: List<SyncTaskItem>): TasksSummary {
        var autoCount = 0
        var runningCount = 0
        for (item in items) {
            if (item.isSyncTaskAuto() && !item.isSyncTestMode()) autoCount++
            if (item.isSyncTaskRunning()) runningCount++
        }
        return TasksSummary(items.size, autoCount, runningCount)
    }

    @JvmStatic
    fun formatStatus(
        item: SyncTaskItem,
        labels: TasksLabels,
    ): String =
        if (item.isSyncTaskRunning()) {
            labels.statusRunning
        } else {
            when (item.getLastSyncResult()) {
                SyncTaskItem.SYNC_STATUS_SUCCESS -> labels.statusSuccess
                SyncTaskItem.SYNC_STATUS_CANCEL -> labels.statusCancel
                SyncTaskItem.SYNC_STATUS_ERROR -> labels.statusError
                SyncTaskItem.SYNC_STATUS_WARNING -> labels.statusWarning
                else -> ""
            }
        }

    private fun directoryWithSlash(dir: String): String = if (dir.startsWith("/")) dir.substring(1) else dir

    @JvmStatic
    fun formatMasterDisplay(
        item: SyncTaskItem,
        roots: TaskFolderRoots,
    ): TaskFolderDisplay {
        val dir = directoryWithSlash(item.getMasterDirectoryName())
        return when (item.getMasterFolderType()) {
            SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL -> {
                val path =
                    if (dir.isEmpty()) {
                        item.getMasterLocalMountPoint()
                    } else {
                        item.getMasterLocalMountPoint() + "/" + dir
                    }
                TaskFolderDisplay(path, R.drawable.ms_smartphone, false)
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD -> {
                val root = roots.sdcardRoot
                val path = if (dir.isEmpty()) root else root + "/" + dir
                if (root == SafManager.UNKNOWN_SDCARD_DIRECTORY) {
                    TaskFolderDisplay(path, R.drawable.ms_block, true)
                } else {
                    TaskFolderDisplay(path, R.drawable.ms_sd_card, false)
                }
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_USB -> {
                val root = roots.usbRoot
                val path = if (dir.isEmpty()) root else root + "/" + dir
                if (root == SafManager.UNKNOWN_USB_DIRECTORY) {
                    TaskFolderDisplay(path, R.drawable.ms_block, true)
                } else {
                    TaskFolderDisplay(path, R.drawable.ms_usb, false)
                }
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_SMB -> {
                val host =
                    if (item.getMasterSmbAddr().isEmpty()) {
                        item.getMasterSmbHostName()
                    } else {
                        item.getMasterSmbAddr()
                    }
                val share = item.getMasterSmbShareName()
                val path =
                    if (dir.isEmpty()) {
                        "smb://" + host + "/" + share
                    } else {
                        "smb://" + host + "/" + share + "/" + dir
                    }
                TaskFolderDisplay(path, R.drawable.ms_dns, false)
            }

            else -> {
                TaskFolderDisplay("", R.drawable.ms_dns, false)
            }
        }
    }

    @JvmStatic
    fun formatTargetDisplay(
        item: SyncTaskItem,
        roots: TaskFolderRoots,
    ): TaskFolderDisplay {
        val dir = directoryWithSlash(item.getTargetDirectoryName())
        return when (item.getTargetFolderType()) {
            SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL -> {
                val path =
                    if (dir.isEmpty()) {
                        item.getTargetLocalMountPoint()
                    } else {
                        item.getTargetLocalMountPoint() + "/" + dir
                    }
                TaskFolderDisplay(path, R.drawable.ms_smartphone, false)
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD -> {
                val root = roots.sdcardRoot
                val path = if (dir.isEmpty()) root else root + "/" + dir
                if (root == SafManager.UNKNOWN_SDCARD_DIRECTORY) {
                    TaskFolderDisplay(path, R.drawable.ms_block, true)
                } else {
                    TaskFolderDisplay(path, R.drawable.ms_sd_card, false)
                }
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_USB -> {
                val root = roots.usbRoot
                val path = if (dir.isEmpty()) root else root + "/" + dir
                if (root == SafManager.UNKNOWN_USB_DIRECTORY) {
                    TaskFolderDisplay(path, R.drawable.ms_block, true)
                } else {
                    TaskFolderDisplay(path, R.drawable.ms_usb, false)
                }
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_ZIP -> {
                val path = item.getTargetLocalMountPoint() + item.getTargetZipOutputFileName()
                if (item.isTargetZipUseExternalSdcard() && roots.sdcardRoot == SafManager.UNKNOWN_SDCARD_DIRECTORY) {
                    TaskFolderDisplay(path, R.drawable.ms_block, true)
                } else {
                    TaskFolderDisplay(path, R.drawable.ms_archive, false)
                }
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_SMB -> {
                val host =
                    if (item.getTargetSmbAddr().isEmpty()) {
                        item.getTargetSmbHostName()
                    } else {
                        item.getTargetSmbAddr()
                    }
                val share = item.getTargetSmbShareName()
                val path =
                    if (dir.isEmpty()) {
                        "smb://" + host + "/" + share
                    } else {
                        "smb://" + host + "/" + share + "/" + dir
                    }
                TaskFolderDisplay(path, R.drawable.ms_dns, false)
            }

            else -> {
                TaskFolderDisplay("", R.drawable.ms_dns, false)
            }
        }
    }

    @JvmStatic
    fun buildSelection(
        selectMode: Boolean,
        selectedCount: Int,
        totalCount: Int,
        anySelectedAuto: Boolean,
        anySelectedManual: Boolean,
        anySelectedTestMode: Boolean,
        labels: TasksLabels,
    ): SelectionBarState {
        if (!selectMode || totalCount == 0) return SelectionBarState()
        val actions = ArrayList<SelectionActionEntry>()
        if (selectedCount > 0 && anySelectedManual && !anySelectedTestMode) {
            actions.add(SelectionActionEntry(SelectionAction.ACTIVATE, labels.actionActivate))
        }
        if (selectedCount > 0 && anySelectedAuto && !anySelectedTestMode) {
            actions.add(SelectionActionEntry(SelectionAction.INACTIVATE, labels.actionInactivate))
        }
        if (selectedCount == 1) {
            actions.add(SelectionActionEntry(SelectionAction.COPY, labels.actionCopy))
            actions.add(SelectionActionEntry(SelectionAction.RENAME, labels.actionRename))
        }
        if (selectedCount > 0) {
            actions.add(SelectionActionEntry(SelectionAction.DELETE, labels.actionDelete))
        }
        if (selectedCount == 1) {
            actions.add(SelectionActionEntry(SelectionAction.MOVE_UP, labels.actionMoveUp))
            actions.add(SelectionActionEntry(SelectionAction.MOVE_DOWN, labels.actionMoveDown))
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
        items: List<SyncTaskItem>,
        selectMode: Boolean,
        labels: TasksLabels,
        textProvider: TaskRowTextProvider,
        roots: TaskFolderRoots,
    ): List<TaskRowState> =
        items.mapIndexed { index, item ->
            val nameError = textProvider.nameError(item)
            val wifiError = item.getSyncTaskWifiOptionError()
            val master = formatMasterDisplay(item, roots)
            val target = formatTargetDisplay(item, roots)
            val disableSyncButton =
                nameError.isNotEmpty() || wifiError || master.disabled || target.disabled
            val lastSyncTime = item.getLastSyncTime()
            val resultText: String
            val resultWarning: Boolean
            when {
                nameError.isNotEmpty() -> {
                    resultText = nameError
                    resultWarning = true
                }

                wifiError -> {
                    resultText = labels.wifiOptionUnsupported
                    resultWarning = true
                }

                lastSyncTime.isNotEmpty() -> {
                    resultText = lastSyncTime + " - " + formatStatus(item, labels)
                    resultWarning = false
                }

                else -> {
                    resultText = ""
                    resultWarning = false
                }
            }
            val status = formatStatusPill(item, labels, resultWarning)
            TaskRowState(
                index = index,
                seqText = String.format("%1\$3d)", index + 1),
                name = item.getSyncTaskName(),
                activeLabel = formatActiveLabel(item, labels),
                activeTone = formatActiveTone(item),
                syncTypeLabel = formatSyncType(item, labels),
                typeIconRes = formatTypeIcon(item),
                masterPath = master.path,
                masterIconRes = master.iconRes,
                targetPath = target.path,
                targetIconRes = target.iconRes,
                resultText = resultText,
                resultWarning = resultWarning,
                statusLabel = status.label,
                statusTone = status.tone,
                lastSyncText = lastSyncTime,
                running = item.isSyncTaskRunning(),
                testMode = item.isSyncTestMode(),
                error = item.isSyncTaskError(),
                selectMode = selectMode,
                checked = item.isChecked(),
                syncButtonVisible = !selectMode && !(item.isSyncTaskError() || disableSyncButton),
                syncHint = String.format(labels.syncHintFormat, item.getSyncTaskName()),
            )
        }
}
