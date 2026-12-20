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
import com.sentaroh.android.SMBSync2.SyncHistoryItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * phase38c: history-tab state for the Compose screen. The Activity
 * remains the owner of the history list and the AdapterSyncHistory
 * mutation seam; this state is a published snapshot (one-way, same
 * pattern as ScheduleViewModel from phase38a / TasksViewModel from
 * phase38b).
 */
data class HistoryLabels(
    val statusSuccess: String,
    val statusError: String,
    val statusCancel: String,
    val statusWarning: String,
    val modeNormal: String,
    val modeTest: String,
    val countCopied: String,
    val countDeleted: String,
    val countIgnored: String,
    val countRetry: String,
    val modeLabel: String,
    val elapsedTimeLabel: String,
    val transferSpeedLabel: String,
    val actionShare: String,
    val actionCopy: String,
    val actionDelete: String,
    val actionSelectAll: String,
    val actionUnselectAll: String,
    val actionClose: String,
    val emptyTitle: String,
    val emptyMessage: String,
    val sectionToday: String,
    val sectionYesterday: String,
    val sectionUnknownDate: String,
) {
    companion object {
        @JvmStatic
        fun fromContext(c: Context): HistoryLabels =
            HistoryLabels(
                statusSuccess = c.getString(R.string.msgs_main_sync_history_status_success),
                statusError = c.getString(R.string.msgs_main_sync_history_status_error),
                statusCancel = c.getString(R.string.msgs_main_sync_history_status_cancel),
                statusWarning = c.getString(R.string.msgs_main_sync_history_status_warning),
                modeNormal = c.getString(R.string.msgs_main_sync_history_mode_normal),
                modeTest = c.getString(R.string.msgs_main_sync_history_mode_test),
                countCopied = c.getString(R.string.msgs_main_sync_history_count_copied),
                countDeleted = c.getString(R.string.msgs_main_sync_history_count_deleted),
                countIgnored = c.getString(R.string.msgs_main_sync_history_count_ignored),
                countRetry = c.getString(R.string.msgs_main_sync_history_count_retry),
                modeLabel = c.getString(R.string.msgs_main_sync_history_mode),
                elapsedTimeLabel = c.getString(R.string.msgs_main_sync_history_elapsed_time),
                transferSpeedLabel = c.getString(R.string.msgs_main_sync_history_transfer_speed),
                actionShare = c.getString(R.string.msgs_hist_cont_label_share),
                actionCopy = c.getString(R.string.msgs_hist_cont_label_copy),
                actionDelete = c.getString(R.string.msgs_hist_cont_label_delete),
                actionSelectAll = c.getString(R.string.msgs_hist_cont_label_select_all),
                actionUnselectAll = c.getString(R.string.msgs_hist_cont_label_unselect_all),
                actionClose = c.getString(R.string.msgs_common_dialog_close),
                emptyTitle = c.getString(R.string.msgs_history_empty_title),
                emptyMessage = c.getString(R.string.msgs_history_empty_message),
                sectionToday = c.getString(R.string.msgs_history_section_today),
                sectionYesterday = c.getString(R.string.msgs_history_section_yesterday),
                sectionUnknownDate = c.getString(R.string.msgs_history_section_unknown_date),
            )
    }
}

enum class HistoryTone {
    NORMAL,
    WARNING,
    ERROR,
}

data class HistoryRowState(
    val index: Int,
    val placeholder: Boolean,
    val seqText: String,
    val date: String,
    val time: String,
    val profile: String,
    val requestor: String,
    val statusText: String,
    val statusTone: HistoryTone,
    val countText: String,
    val modeLabel: String,
    val modeText: String,
    val modeTone: HistoryTone,
    val elapsedText: String,
    val transferSpeedText: String,
    val errorText: String,
    val errorTone: HistoryTone,
    val selectMode: Boolean,
    val checked: Boolean,
)

data class HistorySectionState(
    val key: String,
    val title: String,
    val rows: List<HistoryRowState>,
)

data class HistoryUiState
    @JvmOverloads
    constructor(
        val rows: List<HistoryRowState> = emptyList(),
        val selection: SelectionBarState = SelectionBarState(),
        val sections: List<HistorySectionState> = emptyList(),
    )

class HistoryViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    fun publish(state: HistoryUiState) {
        _uiState.value = state
    }
}

/**
 * Pure formatting/mapping half of the history tab (oracle-pinned by
 * HistoryUiStateMapperTest). Mirrors the row formatting previously held
 * in AdapterSyncHistory.getView.
 */
object HistoryUiStateMapper {
    @JvmStatic
    fun formatStatusText(
        item: SyncHistoryItem,
        labels: HistoryLabels,
    ): String =
        when (item.sync_status) {
            SyncHistoryItem.SYNC_STATUS_SUCCESS -> labels.statusSuccess
            SyncHistoryItem.SYNC_STATUS_ERROR -> labels.statusError
            SyncHistoryItem.SYNC_STATUS_CANCEL -> labels.statusCancel
            SyncHistoryItem.SYNC_STATUS_WARNING -> labels.statusWarning
            else -> ""
        }

    @JvmStatic
    fun formatStatusTone(item: SyncHistoryItem): HistoryTone =
        when (item.sync_status) {
            SyncHistoryItem.SYNC_STATUS_ERROR -> HistoryTone.ERROR
            SyncHistoryItem.SYNC_STATUS_CANCEL -> HistoryTone.WARNING
            SyncHistoryItem.SYNC_STATUS_WARNING -> HistoryTone.WARNING
            else -> HistoryTone.NORMAL
        }

    @JvmStatic
    fun formatErrorTone(item: SyncHistoryItem): HistoryTone =
        when (item.sync_status) {
            SyncHistoryItem.SYNC_STATUS_ERROR -> HistoryTone.ERROR
            SyncHistoryItem.SYNC_STATUS_WARNING -> HistoryTone.WARNING
            else -> HistoryTone.NORMAL
        }

    @JvmStatic
    fun formatModeText(
        item: SyncHistoryItem,
        labels: HistoryLabels,
    ): String = if (item.sync_test_mode) labels.modeTest else labels.modeNormal

    @JvmStatic
    fun formatModeTone(item: SyncHistoryItem): HistoryTone = if (item.sync_test_mode) HistoryTone.WARNING else HistoryTone.NORMAL

    private fun safeText(value: String?): String = value ?: ""

    @JvmStatic
    fun sectionTitleForDate(
        date: String?,
        labels: HistoryLabels,
        todayDate: String,
        yesterdayDate: String,
    ): String {
        val value = safeText(date)
        return when {
            value.isEmpty() -> labels.sectionUnknownDate
            value == todayDate -> labels.sectionToday
            value == yesterdayDate -> labels.sectionYesterday
            else -> value
        }
    }

    @JvmStatic
    fun buildSections(
        rows: List<HistoryRowState>,
        labels: HistoryLabels,
        todayDate: String,
        yesterdayDate: String,
    ): List<HistorySectionState> {
        val grouped = LinkedHashMap<String, MutableList<HistoryRowState>>()
        for (row in rows) {
            if (row.placeholder) continue
            grouped.getOrPut(row.date) { ArrayList() }.add(row)
        }
        return grouped.map { (date, sectionRows) ->
            HistorySectionState(
                key = if (date.isEmpty()) "unknown" else date,
                title = sectionTitleForDate(date, labels, todayDate, yesterdayDate),
                rows = sectionRows,
            )
        }
    }

    private fun placeholderRow(index: Int): HistoryRowState =
        HistoryRowState(
            index = index,
            placeholder = true,
            seqText = "",
            date = "",
            time = "",
            profile = "",
            requestor = "",
            statusText = "",
            statusTone = HistoryTone.NORMAL,
            countText = "",
            modeLabel = "",
            modeText = "",
            modeTone = HistoryTone.NORMAL,
            elapsedText = "",
            transferSpeedText = "",
            errorText = "",
            errorTone = HistoryTone.NORMAL,
            selectMode = false,
            checked = false,
        )

    @JvmStatic
    fun buildSelection(
        selectMode: Boolean,
        selectedCount: Int,
        totalCount: Int,
        labels: HistoryLabels,
    ): SelectionBarState {
        if (!selectMode || totalCount == 0) return SelectionBarState()
        val actions = ArrayList<SelectionActionEntry>()
        if (selectedCount > 0) {
            actions.add(SelectionActionEntry(SelectionAction.SHARE, labels.actionShare))
            actions.add(SelectionActionEntry(SelectionAction.COPY, labels.actionCopy))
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
        items: List<SyncHistoryItem>,
        selectMode: Boolean,
        labels: HistoryLabels,
    ): List<HistoryRowState> =
        items.mapIndexed { index, item ->
            if (item.sync_prof.isEmpty()) {
                placeholderRow(index)
            } else {
                HistoryRowState(
                    index = index,
                    placeholder = false,
                    seqText = String.format("%1\$3d)", index + 1),
                    date = safeText(item.sync_date),
                    time = safeText(item.sync_time),
                    profile = item.sync_prof,
                    requestor = item.sync_req,
                    statusText = formatStatusText(item, labels),
                    statusTone = formatStatusTone(item),
                    countText =
                        String.format(
                            "%s %s, %s %s, %s %s, %s %s",
                            labels.countCopied,
                            item.sync_result_no_of_copied,
                            labels.countDeleted,
                            item.sync_result_no_of_deleted,
                            labels.countIgnored,
                            item.sync_result_no_of_ignored,
                            labels.countRetry,
                            item.sync_result_no_of_retry,
                        ),
                    modeLabel = labels.modeLabel,
                    modeText = formatModeText(item, labels),
                    modeTone = formatModeTone(item),
                    elapsedText = String.format("%s %s", labels.elapsedTimeLabel, item.sync_elapsed_time),
                    transferSpeedText = String.format("%s %s", labels.transferSpeedLabel, item.sync_transfer_speed),
                    errorText = safeText(item.sync_error_text),
                    errorTone = formatErrorTone(item),
                    selectMode = selectMode,
                    checked = item.isChecked,
                )
            }
        }
}
