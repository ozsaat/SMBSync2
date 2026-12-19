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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.Constants
import com.sentaroh.smbsync2.ui.main.ListScrollController
import com.sentaroh.smbsync2.ui.main.MessageConsoleUiState
import com.sentaroh.smbsync2.ui.main.MessageConsoleViewModel
import com.sentaroh.smbsync2.ui.main.MessageRowState
import com.sentaroh.smbsync2.ui.main.MessageTone
import com.sentaroh.smbsync2.ui.main.SelectionAction

/**
 * phase39a: Java-friendly listener the Compose message console
 * dispatches interactions to. Implemented by ActivityMain; long-press
 * opens the in-screen action bar (pin/unpin + clear) replacing the
 * retired cab_message ActionMode.
 */
interface MessageConsoleListener {
    fun onRowLongClick()

    fun onSelectionAction(action: SelectionAction)

    fun onSelectionClose()
}

object MessageConsoleHost {
    @JvmStatic
    fun createView(
        activity: Activity,
        screenThemeValue: String,
        dynamicColor: Boolean,
        warningColor: Int,
        errorColor: Int,
        syncStartedColor: Int,
        syncSuccessColor: Int,
        syncCancelColor: Int,
        fileDeleteColor: Int,
        fileReplaceColor: Int,
        scrollController: ListScrollController,
        viewModel: MessageConsoleViewModel,
        listener: MessageConsoleListener,
    ): ComposeView {
        val composeView = ComposeView(activity)
        composeView.setContent {
            val state by viewModel.uiState.collectAsState()
            smbsync2ComposeTheme(
                usedTheme =
                    when (screenThemeValue) {
                        Constants.SMBSYNC2_SCREEN_THEME_LIGHT -> 1
                        Constants.SMBSYNC2_SCREEN_THEME_BLACK -> 2
                        else -> 0
                    },
                dynamicColor = dynamicColor,
            ) {
                messageConsoleScreen(
                    state = state,
                    warningColor = Color(warningColor),
                    errorColor = Color(errorColor),
                    syncStartedColor = Color(syncStartedColor),
                    syncSuccessColor = Color(syncSuccessColor),
                    syncCancelColor = Color(syncCancelColor),
                    fileDeleteColor = Color(fileDeleteColor),
                    fileReplaceColor = Color(fileReplaceColor),
                    scrollController = scrollController,
                    listener = listener,
                )
            }
        }
        return composeView
    }
}

@Composable
fun messageConsoleScreen(
    state: MessageConsoleUiState,
    warningColor: Color,
    errorColor: Color,
    syncStartedColor: Color,
    syncSuccessColor: Color,
    syncCancelColor: Color,
    fileDeleteColor: Color,
    fileReplaceColor: Color,
    scrollController: ListScrollController,
    listener: MessageConsoleListener,
) {
    val listState = rememberLazyListState()
    val scrollRequest by scrollController.scrollRequest.collectAsState()
    LaunchedEffect(scrollRequest.id) {
        if (scrollRequest.id > 0 && state.rows.isNotEmpty()) {
            val target = scrollRequest.position.coerceIn(0, state.rows.size - 1)
            if (scrollRequest.smooth) {
                listState.animateScrollToItem(target, scrollRequest.offset)
            } else {
                listState.scrollToItem(target, scrollRequest.offset)
            }
        }
    }
    var lastCount by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(state.rows.size) {
        val previous = lastCount
        lastCount = state.rows.size
        val shouldFollow =
            !state.pinned &&
                state.rows.isNotEmpty() &&
                if (previous == null) scrollRequest.id == 0 else state.rows.size != previous
        if (shouldFollow) listState.scrollToItem(state.rows.lastIndex)
    }
    var lastPinned by remember { mutableStateOf(state.pinned) }
    LaunchedEffect(state.pinned) {
        val previous = lastPinned
        lastPinned = state.pinned
        if (previous && !state.pinned && state.rows.isNotEmpty()) {
            listState.scrollToItem(state.rows.lastIndex)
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
                selection = state.actionBar,
                onAction = { action -> listener.onSelectionAction(action) },
                onClose = { listener.onSelectionClose() },
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
            ) {
                items(state.rows, key = { it.index }) { row ->
                    messageRow(
                        row = row,
                        warningColor = warningColor,
                        errorColor = errorColor,
                        syncStartedColor = syncStartedColor,
                        syncSuccessColor = syncSuccessColor,
                        syncCancelColor = syncCancelColor,
                        fileDeleteColor = fileDeleteColor,
                        fileReplaceColor = fileReplaceColor,
                        listener = listener,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun messageRow(
    row: MessageRowState,
    warningColor: Color,
    errorColor: Color,
    syncStartedColor: Color,
    syncSuccessColor: Color,
    syncCancelColor: Color,
    fileDeleteColor: Color,
    fileReplaceColor: Color,
    listener: MessageConsoleListener,
) {
    val normalColor = MaterialTheme.colorScheme.onSurface
    val headerColor =
        messageToneColor(
            row.headerTone,
            normalColor,
            warningColor,
            errorColor,
            syncStartedColor,
            syncSuccessColor,
            syncCancelColor,
            fileDeleteColor,
            fileReplaceColor,
        )
    val typeColor =
        messageToneColor(
            row.typeTone,
            normalColor,
            warningColor,
            errorColor,
            syncStartedColor,
            syncSuccessColor,
            syncCancelColor,
            fileDeleteColor,
            fileReplaceColor,
        )
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = {},
                    onLongClick = { listener.onRowLongClick() },
                ).padding(vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(modifier = Modifier.padding(start = 5.dp)) {
            Text(
                text = row.date,
                color = headerColor,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = row.time,
                color = headerColor,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 5.dp),
            )
        }
        if (row.title.isNotEmpty()) {
            Text(
                text = row.title,
                color = headerColor,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 20.dp),
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (row.path.isNotEmpty()) {
                Text(
                    text = row.path,
                    color = headerColor,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (row.type.isNotEmpty()) {
                Text(
                    text = row.type,
                    color = typeColor,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (row.message.isNotEmpty()) {
                Text(
                    text = row.message,
                    color = headerColor,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

private fun messageToneColor(
    tone: MessageTone,
    normalColor: Color,
    warningColor: Color,
    errorColor: Color,
    syncStartedColor: Color,
    syncSuccessColor: Color,
    syncCancelColor: Color,
    fileDeleteColor: Color,
    fileReplaceColor: Color,
): Color =
    when (tone) {
        MessageTone.NORMAL -> normalColor
        MessageTone.WARNING -> warningColor
        MessageTone.ERROR -> errorColor
        MessageTone.SYNC_STARTED -> syncStartedColor
        MessageTone.SYNC_SUCCESS -> syncSuccessColor
        MessageTone.SYNC_CANCEL -> syncCancelColor
        MessageTone.FILE_DELETE -> fileDeleteColor
        MessageTone.FILE_REPLACE -> fileReplaceColor
    }
