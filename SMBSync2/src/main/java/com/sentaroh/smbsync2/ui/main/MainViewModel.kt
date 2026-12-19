/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the
Software, and to permit persons to whom the Software is furnished to do so,
subject to the following conditions:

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

import androidx.lifecycle.ViewModel
import com.sentaroh.android.SMBSync2.SyncMessageItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CabSelectionState(
    val active: Boolean = false,
    val selectedCount: Int = 0,
    val totalCount: Int = 0,
)

data class MainUiState(
    val currentTab: String? = null,
    val taskCab: CabSelectionState = CabSelectionState(),
    val scheduleCab: CabSelectionState = CabSelectionState(),
    val historyCab: CabSelectionState = CabSelectionState(),
    val messages: List<SyncMessageItem> = emptyList(),
    val messageScrollPinned: Boolean = false,
)

/**
 * phase37: first per-screen ViewModel (Main tab state, CAB selection
 * snapshots, message console feed). Exposes a single StateFlow of
 * MainUiState; ActivityMain pushes state changes at the existing
 * listener points (no UX change).
 */
class MainViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    fun selectTab(tabName: String?) {
        _uiState.value = _uiState.value.copy(currentTab = tabName)
    }

    fun updateTaskCabSelection(
        active: Boolean,
        selectedCount: Int,
        totalCount: Int,
    ) {
        _uiState.value =
            _uiState.value.copy(
                taskCab = CabSelectionState(active, selectedCount, totalCount),
            )
    }

    fun updateScheduleCabSelection(
        active: Boolean,
        selectedCount: Int,
        totalCount: Int,
    ) {
        _uiState.value =
            _uiState.value.copy(
                scheduleCab = CabSelectionState(active, selectedCount, totalCount),
            )
    }

    fun updateHistoryCabSelection(
        active: Boolean,
        selectedCount: Int,
        totalCount: Int,
    ) {
        _uiState.value =
            _uiState.value.copy(
                historyCab = CabSelectionState(active, selectedCount, totalCount),
            )
    }

    fun publishMessages(messages: List<SyncMessageItem>) {
        _uiState.value = _uiState.value.copy(messages = messages.toList())
    }

    fun setMessageScrollPinned(pinned: Boolean) {
        _uiState.value = _uiState.value.copy(messageScrollPinned = pinned)
    }
}
