@file:Suppress("ktlint:standard:package-name")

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

package com.sentaroh.android.SMBSync2.compose

import android.app.Activity
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.Constants
import com.sentaroh.smbsync2.ui.main.HistoryRowState
import com.sentaroh.smbsync2.ui.main.HistoryTone
import com.sentaroh.smbsync2.ui.main.HistoryUiState
import com.sentaroh.smbsync2.ui.main.HistoryViewModel
import com.sentaroh.smbsync2.ui.main.ListScrollController
import com.sentaroh.smbsync2.ui.main.SelectionAction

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
        listener: HistoryTabListener,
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
                historyTabScreen(
                    state = state,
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
    warningColor: Color,
    errorColor: Color,
    scrollController: ListScrollController,
    listener: HistoryTabListener,
) {
    val listState = rememberLazyListState()
    val scrollRequest by scrollController.scrollRequest.collectAsState()
    val visibleRows = state.rows.filterNot { it.placeholder }
    LaunchedEffect(scrollRequest.id) {
        if (scrollRequest.id > 0 && visibleRows.isNotEmpty()) {
            val target = scrollRequest.position.coerceIn(0, visibleRows.size - 1)
            if (scrollRequest.smooth) {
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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
            ) {
                items(visibleRows, key = { it.index }) { row ->
                    historyRow(
                        row = row,
                        warningColor = warningColor,
                        errorColor = errorColor,
                        listener = listener,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun historyRow(
    row: HistoryRowState,
    warningColor: Color,
    errorColor: Color,
    listener: HistoryTabListener,
) {
    val normalColor = MaterialTheme.colorScheme.onSurface
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = 5.dp, bottom = 5.dp)
                .combinedClickable(
                    onClick = { listener.onRowClick(row.index) },
                    onLongClick = { listener.onRowLongClick(row.index) },
                ).padding(start = 5.dp, top = 5.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = row.seqText,
            style = MaterialTheme.typography.bodySmall,
        )
        Column(
            modifier = Modifier.weight(1f).padding(start = 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.date,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = row.time,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f).padding(start = 5.dp),
                )
                Text(
                    text = row.statusText,
                    color = toneColor(row.statusTone, normalColor, warningColor, errorColor),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 5.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.profile,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = row.requestor,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 5.dp),
                )
            }
            Text(
                text = row.countText,
                style = MaterialTheme.typography.bodySmall,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.modeLabel,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = row.modeText,
                    color = toneColor(row.modeTone, normalColor, warningColor, errorColor),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 5.dp),
                )
                Text(
                    text = ", ",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = row.elapsedText,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                text = row.transferSpeedText,
                style = MaterialTheme.typography.bodySmall,
            )
            if (row.errorText.isNotEmpty()) {
                Text(
                    text = row.errorText,
                    color = toneColor(row.errorTone, normalColor, warningColor, errorColor),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (row.selectMode) {
            Checkbox(
                checked = row.checked,
                onCheckedChange = { listener.onToggleChecked(row.index, it) },
            )
        } else {
            Box(modifier = Modifier.size(48.dp))
        }
    }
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
