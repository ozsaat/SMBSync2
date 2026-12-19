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

package com.sentaroh.smbsync2.ui.main

import android.content.Context
import androidx.lifecycle.ViewModel
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.SyncMessageItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * phase39a: message-console state for the Compose screen. The message
 * list remains owned by GlobalParameters (mGp.syncMessageList) and the
 * Activity publishes a snapshot on every list change, mirroring the
 * phase38 Compose-tab pattern.
 */
data class MessageConsoleLabels(
    val mirrorTaskStarted: String,
    val mirrorTaskResultOk: String,
    val mirrorTaskResultCancel: String,
    val mirrorTaskFileDeleted: String,
    val mirrorTaskDirDeleted: String,
    val mirrorTaskFileReplaced: String,
    val mirrorConfirmMoveCancel: String,
    val mirrorConfirmCopyCancel: String,
    val mirrorConfirmDeleteCancel: String,
    val mirrorConfirmArchiveDateTimeFromFileCancel: String,
    val mirrorTaskFileIgnored: String,
    val actionPinActive: String,
    val actionPinInactive: String,
    val actionClear: String,
    val actionClose: String,
) {
    companion object {
        @JvmStatic
        fun fromContext(c: Context): MessageConsoleLabels =
            MessageConsoleLabels(
                mirrorTaskStarted = c.getString(R.string.msgs_mirror_task_started),
                mirrorTaskResultOk = c.getString(R.string.msgs_mirror_task_result_ok),
                mirrorTaskResultCancel = c.getString(R.string.msgs_mirror_task_result_cancel),
                mirrorTaskFileDeleted = c.getString(R.string.msgs_mirror_task_file_deleted),
                mirrorTaskDirDeleted = c.getString(R.string.msgs_mirror_task_dir_deleted),
                mirrorTaskFileReplaced = c.getString(R.string.msgs_mirror_task_file_replaced),
                mirrorConfirmMoveCancel = c.getString(R.string.msgs_mirror_confirm_move_cancel),
                mirrorConfirmCopyCancel = c.getString(R.string.msgs_mirror_confirm_copy_cancel),
                mirrorConfirmDeleteCancel = c.getString(R.string.msgs_mirror_confirm_delete_cancel),
                mirrorConfirmArchiveDateTimeFromFileCancel =
                    c.getString(R.string.msgs_mirror_confirm_archive_date_time_from_file_cancel),
                mirrorTaskFileIgnored = c.getString(R.string.msgs_mirror_task_file_ignored),
                actionPinActive = c.getString(R.string.msgs_msg_cont_label_pinned_active),
                actionPinInactive = c.getString(R.string.msgs_msg_cont_label_pinned_inactive),
                actionClear = c.getString(R.string.msgs_msg_cont_label_clear),
                actionClose = c.getString(R.string.msgs_common_dialog_close),
            )
    }
}

enum class MessageTone {
    NORMAL,
    WARNING,
    ERROR,
    SYNC_STARTED,
    SYNC_SUCCESS,
    SYNC_CANCEL,
    FILE_DELETE,
    FILE_REPLACE,
}

data class MessageRowState(
    val index: Int,
    val date: String,
    val time: String,
    val title: String,
    val path: String,
    val type: String,
    val message: String,
    val headerTone: MessageTone,
    val typeTone: MessageTone,
)

data class MessageConsoleUiState(
    val rows: List<MessageRowState> = emptyList(),
    val pinned: Boolean = false,
    val actionBar: SelectionBarState = SelectionBarState(),
)

class MessageConsoleViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(MessageConsoleUiState())
    val uiState: StateFlow<MessageConsoleUiState> = _uiState.asStateFlow()

    fun publish(state: MessageConsoleUiState) {
        _uiState.value = state
    }
}

/**
 * Pure formatting/mapping half of the message console (oracle-pinned by
 * MessageConsoleUiStateMapperTest). Mirrors the row colors and visibility
 * rules previously held in AdapterSyncMessage.getView.
 */
object MessageConsoleUiStateMapper {
    private fun safeText(value: String?): String = value ?: ""

    @JvmStatic
    fun formatHeaderTone(
        item: SyncMessageItem,
        labels: MessageConsoleLabels,
    ): MessageTone =
        when (safeText(item.getCategory())) {
            "W" -> {
                MessageTone.WARNING
            }

            "E" -> {
                MessageTone.ERROR
            }

            else -> {
                val message = safeText(item.getMessage())
                when {
                    message.endsWith(labels.mirrorTaskStarted) -> {
                        MessageTone.SYNC_STARTED
                    }

                    message.endsWith(labels.mirrorTaskResultOk) -> {
                        MessageTone.SYNC_SUCCESS
                    }

                    message.endsWith(labels.mirrorTaskResultCancel) -> {
                        MessageTone.SYNC_CANCEL
                    }

                    else -> {
                        MessageTone.NORMAL
                    }
                }
            }
        }

    @JvmStatic
    fun formatTypeTone(
        item: SyncMessageItem,
        labels: MessageConsoleLabels,
    ): MessageTone {
        val baseTone =
            when (safeText(item.getCategory())) {
                "W" -> MessageTone.WARNING
                "E" -> MessageTone.ERROR
                else -> MessageTone.NORMAL
            }
        val type = safeText(item.getType())
        return when {
            type == labels.mirrorTaskFileDeleted ||
                type == labels.mirrorTaskDirDeleted -> {
                MessageTone.FILE_DELETE
            }

            type == labels.mirrorTaskFileReplaced -> {
                MessageTone.FILE_REPLACE
            }

            type == labels.mirrorConfirmMoveCancel ||
                type == labels.mirrorConfirmCopyCancel ||
                type == labels.mirrorConfirmDeleteCancel ||
                type == labels.mirrorConfirmArchiveDateTimeFromFileCancel ||
                type == labels.mirrorTaskFileIgnored -> {
                MessageTone.SYNC_CANCEL
            }

            else -> {
                baseTone
            }
        }
    }

    @JvmStatic
    fun buildRows(
        items: List<SyncMessageItem>,
        labels: MessageConsoleLabels,
    ): List<MessageRowState> =
        items.mapIndexed { index, item ->
            MessageRowState(
                index = index,
                date = safeText(item.getDate()),
                time = safeText(item.getTime()),
                title = safeText(item.getTitle()),
                path = safeText(item.getPath()),
                type = safeText(item.getType()),
                message = safeText(item.getMessage()),
                headerTone = formatHeaderTone(item, labels),
                typeTone = formatTypeTone(item, labels),
            )
        }

    @JvmStatic
    fun buildActionBar(
        visible: Boolean,
        pinned: Boolean,
        hasMessages: Boolean,
        labels: MessageConsoleLabels,
    ): SelectionBarState {
        if (!visible || !hasMessages) return SelectionBarState()
        val pinLabel = if (pinned) labels.actionPinInactive else labels.actionPinActive
        val actions =
            listOf(
                SelectionActionEntry(SelectionAction.PIN, pinLabel),
                SelectionActionEntry(SelectionAction.CLEAR, labels.actionClear),
            )
        return SelectionBarState(
            active = true,
            actions = actions,
            closeLabel = labels.actionClose,
            titleText = "",
        )
    }
}
