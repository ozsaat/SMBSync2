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
import androidx.compose.foundation.background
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.Constants
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.smbsync2.ui.main.ScheduleRowState
import com.sentaroh.smbsync2.ui.main.ScheduleUiState
import com.sentaroh.smbsync2.ui.main.ScheduleViewModel
import com.sentaroh.smbsync2.ui.main.SelectionAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
}

object ScheduleTabHost {
    @JvmStatic
    fun createView(
        activity: Activity,
        screenThemeValue: String,
        dynamicColor: Boolean,
        warningColor: Int,
        disabledBackground: Int,
        viewModel: ScheduleViewModel,
        listener: ScheduleTabListener,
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
                scheduleTabScreen(
                    state = state,
                    warningColor = Color(warningColor),
                    disabledBackground = Color(disabledBackground),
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
    warningColor: Color,
    disabledBackground: Color,
    listener: ScheduleTabListener,
) {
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
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(state.rows, key = { it.index }) { row ->
                        scheduleRow(
                            row = row,
                            warningColor = warningColor,
                            disabledBackground = disabledBackground,
                            listener = listener,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun scheduleRow(
    row: ScheduleRowState,
    warningColor: Color,
    disabledBackground: Color,
    listener: ScheduleTabListener,
) {
    val background = if (row.schedulerEnabled) Color.Transparent else disabledBackground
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
            Text(
                text = row.name,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = row.nextInfo,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 20.dp),
            )
            Text(
                text = row.timeInfo,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 20.dp),
            )
            if (row.errorText.isNotEmpty()) {
                Text(
                    text = row.errorText,
                    color = warningColor,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 20.dp),
                )
            }
        }
        if (row.selectMode) {
            Checkbox(
                checked = row.checked,
                onCheckedChange = { listener.onToggleChecked(row.index, it) },
            )
        } else {
            Switch(
                checked = row.enabled,
                enabled = row.schedulerEnabled,
                onCheckedChange = { listener.onToggleEnabled(row.index, it) },
            )
        }
        if (row.syncButtonVisible) {
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text(text = row.syncHint) } },
                state = tooltipState,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(50.dp)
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
                        painter = painterResource(R.drawable.ms_schedule),
                        contentDescription = row.syncHint,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        } else {
            Box(modifier = Modifier.size(50.dp))
        }
    }
}
