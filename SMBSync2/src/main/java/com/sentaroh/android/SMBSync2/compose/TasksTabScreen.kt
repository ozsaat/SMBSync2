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
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.Constants
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.smbsync2.ui.main.ListScrollController
import com.sentaroh.smbsync2.ui.main.SelectionAction
import com.sentaroh.smbsync2.ui.main.TaskRowState
import com.sentaroh.smbsync2.ui.main.TasksSnackbar
import com.sentaroh.smbsync2.ui.main.TasksUiState
import com.sentaroh.smbsync2.ui.main.TasksViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
}

object TasksTabHost {
    @JvmStatic
    fun createView(
        activity: Activity,
        screenThemeValue: String,
        dynamicColor: Boolean,
        warningColor: Int,
        runningColor: Int,
        testModeColor: Int,
        errorColor: Int,
        scrollController: ListScrollController,
        viewModel: TasksViewModel,
        listener: TasksTabListener,
    ): ComposeView {
        val composeView = ComposeView(activity)
        composeView.setContent {
            val state by viewModel.uiState.collectAsState()
            val snackbar by viewModel.snackbar.collectAsState()
            smbsync2ComposeTheme(
                usedTheme =
                    when (screenThemeValue) {
                        Constants.SMBSYNC2_SCREEN_THEME_LIGHT -> 1
                        Constants.SMBSYNC2_SCREEN_THEME_BLACK -> 2
                        else -> 0
                    },
                dynamicColor = dynamicColor,
            ) {
                tasksTabScreen(
                    state = state,
                    snackbar = snackbar,
                    warningColor = Color(warningColor),
                    runningColor = Color(runningColor),
                    testModeColor = Color(testModeColor),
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
fun tasksTabScreen(
    state: TasksUiState,
    snackbar: TasksSnackbar?,
    warningColor: Color,
    runningColor: Color,
    testModeColor: Color,
    errorColor: Color,
    scrollController: ListScrollController,
    listener: TasksTabListener,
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
                if (state.rows.isEmpty() && state.message != null) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = state.message,
                            color = warningColor,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                } else {
                    state.message?.let { message ->
                        Text(
                            text = message,
                            color = warningColor,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 10.dp, top = 4.dp, end = 10.dp, bottom = 4.dp),
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                    ) {
                        items(state.rows, key = { it.index }) { row ->
                            taskRow(
                                row = row,
                                warningColor = warningColor,
                                runningColor = runningColor,
                                testModeColor = testModeColor,
                                errorColor = errorColor,
                                listener = listener,
                            )
                        }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun taskRow(
    row: TaskRowState,
    warningColor: Color,
    runningColor: Color,
    testModeColor: Color,
    errorColor: Color,
    listener: TasksTabListener,
) {
    val background =
        when {
            row.error -> errorColor
            row.testMode -> testModeColor
            row.running -> runningColor
            else -> Color.Transparent
        }
    val tooltipState = rememberTooltipState()
    val scope = rememberCoroutineScope()
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = 5.dp, bottom = 5.dp)
                .background(background)
                .combinedClickable(
                    onClick = { listener.onRowClick(row.index) },
                    onLongClick = { listener.onRowLongClick(row.index) },
                ).padding(start = 5.dp, top = 5.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.seqText,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = row.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 5.dp, end = 5.dp),
                )
                Text(
                    text = row.syncTypeLabel,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = ",  ",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = row.activeLabel,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(row.masterIconRes),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = row.masterPath,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 2.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ms_arrow_right),
                    contentDescription = null,
                    modifier = Modifier.width(12.dp).height(18.dp),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                    painter = painterResource(row.targetIconRes),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = row.targetPath,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 2.dp),
                )
            }
            if (row.resultText.isNotEmpty()) {
                Text(
                    text = row.resultText,
                    color = if (row.resultWarning) warningColor else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 5.dp),
                )
            }
        }
        if (row.selectMode) {
            Checkbox(
                checked = row.checked,
                onCheckedChange = { listener.onToggleChecked(row.index, it) },
            )
        } else if (row.syncButtonVisible) {
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text(text = row.syncHint) } },
                state = tooltipState,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(60.dp)
                            .combinedClickable(
                                onClick = { listener.onSyncClick(row.index) },
                                onLongClick = {
                                    scope.launch {
                                        tooltipState.show()
                                        delay(2000)
                                        tooltipState.dismiss()
                                    }
                                },
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ms_sync),
                        contentDescription = row.syncHint,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        } else {
            Box(modifier = Modifier.size(60.dp))
        }
    }
}
