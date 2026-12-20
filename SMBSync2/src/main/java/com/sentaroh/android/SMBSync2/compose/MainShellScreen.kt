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
import android.view.View
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.compose.components.smbsync2IconButton
import com.sentaroh.android.SMBSync2.compose.components.smbsync2TopAppBar
import com.sentaroh.smbsync2.ui.main.MainShellViewModel
import com.sentaroh.smbsync2.ui.main.ShellAction
import com.sentaroh.smbsync2.ui.main.ShellActionState
import com.sentaroh.smbsync2.ui.main.ShellDestination
import com.sentaroh.smbsync2.ui.main.ShellUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * phase42: Java-friendly listener the Compose main shell dispatches
 * destination, top action and FAB events to. Implemented by
 * ActivityMain; the ViewPager/adapter mutation seams stay owned by the
 * activity.
 */
interface MainShellListener {
    fun onDestinationSelected(destination: ShellDestination)

    fun onAction(action: ShellAction)
}

object MainShellHost {
    @JvmStatic
    fun createView(
        activity: Activity,
        screenThemeValue: String,
        dynamicColor: Boolean,
        viewModel: MainShellViewModel,
        listener: MainShellListener,
        contentView: View,
    ): ComposeView {
        val composeView = ComposeView(activity)
        composeView.setContent {
            val state by viewModel.uiState.collectAsState()
            smbsync2ComposeTheme(
                usedTheme = Smbsync2ThemeSetting.discriminator(screenThemeValue),
                dynamicColor = dynamicColor,
            ) {
                mainShellScreen(
                    state = state,
                    listener = listener,
                    content = {
                        AndroidView(
                            factory = { contentView },
                            modifier = Modifier.fillMaxSize(),
                        )
                    },
                )
            }
        }
        return composeView
    }
}

@Composable
fun mainShellScreen(
    state: ShellUiState,
    listener: MainShellListener,
    content: @Composable () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            smbsync2TopAppBar(
                title = state.title,
                actions = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        for (action in state.primaryActions) {
                            if (action.visible) {
                                shellTopAction(action = action, listener = listener)
                            }
                        }
                        for (action in state.utilityActions) {
                            if (action.visible) {
                                shellTopAction(action = action, listener = listener)
                            }
                        }
                        if (state.overflowActions.any { it.visible }) {
                            shellOverflowMenu(state = state, listener = listener)
                        }
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                for (destination in state.destinations) {
                    NavigationBarItem(
                        selected = destination.selected,
                        onClick = { listener.onDestinationSelected(destination.destination) },
                        icon = {
                            Icon(
                                painter = painterResource(destinationIcon(destination.destination)),
                                contentDescription = null,
                            )
                        },
                        label = {
                            Text(
                                text = destination.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        alwaysShowLabel = true,
                    )
                }
            }
        },
        floatingActionButton = {
            val fab = state.fab
            val action = fab.action
            if (fab.visible && action != null) {
                FloatingActionButton(
                    onClick = { listener.onAction(action) },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ms_add),
                        contentDescription = fab.contentDescription,
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun shellTopAction(
    action: ShellActionState,
    listener: MainShellListener,
) {
    if (action.longPressHint != null) {
        val tooltipState = rememberTooltipState()
        val scope = rememberCoroutineScope()
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
            tooltip = { PlainTooltip { Text(text = action.longPressHint) } },
            state = tooltipState,
        ) {
            shellActionIcon(
                action = action,
                onClick = { if (action.enabled) listener.onAction(action.action) },
                onLongClick = {
                    scope.launch {
                        tooltipState.show()
                        delay(2000)
                        tooltipState.dismiss()
                    }
                },
            )
        }
    } else {
        shellActionIcon(
            action = action,
            onClick = { if (action.enabled) listener.onAction(action.action) },
            onLongClick = null,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun shellActionIcon(
    action: ShellActionState,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val tint =
        if (action.enabled) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        }
    if (onLongClick != null) {
        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .combinedClickable(
                        enabled = true,
                        onClick = onClick,
                        onLongClick = onLongClick,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(actionIcon(action)),
                contentDescription = action.label,
                tint = tint,
            )
        }
    } else {
        smbsync2IconButton(
            iconRes = actionIcon(action),
            contentDescription = action.label,
            onClick = onClick,
            enabled = action.enabled,
            tint = tint,
        )
    }
}

@Composable
private fun shellOverflowMenu(
    state: ShellUiState,
    listener: MainShellListener,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        smbsync2IconButton(
            iconRes = R.drawable.ms_more_vert,
            contentDescription = state.overflowDescription,
            onClick = { expanded = true },
            tint = MaterialTheme.colorScheme.onSurface,
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            for ((index, action) in state.overflowActions.withIndex()) {
                if (action.visible) {
                    if (action.action == ShellAction.LOG_MANAGEMENT && index > 0) {
                        HorizontalDivider()
                    }
                    DropdownMenuItem(
                        text = { Text(text = action.label) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(actionIcon(action)),
                                contentDescription = null,
                            )
                        },
                        enabled = action.enabled,
                        onClick = {
                            expanded = false
                            listener.onAction(action.action)
                        },
                    )
                }
            }
        }
    }
}

private fun destinationIcon(destination: ShellDestination): Int =
    when (destination) {
        ShellDestination.TASKS -> R.drawable.ms_sync
        ShellDestination.SCHEDULE -> R.drawable.ms_schedule
        ShellDestination.HISTORY -> R.drawable.ms_history
        ShellDestination.MESSAGES -> R.drawable.ms_message
    }

private fun actionIcon(action: ShellActionState): Int =
    when (action.action) {
        ShellAction.SYNC -> {
            R.drawable.ms_sync
        }

        ShellAction.SCHEDULER_TOGGLE -> {
            if (action.alternateIcon) {
                R.drawable.ms_event_busy
            } else {
                R.drawable.ms_schedule
            }
        }

        ShellAction.EXEC_SCHEDULE -> {
            R.drawable.ms_history
        }

        ShellAction.SETTINGS -> {
            R.drawable.ms_settings
        }

        ShellAction.ABOUT -> {
            R.drawable.ms_info
        }

        ShellAction.BROWSE_LOG, ShellAction.EXPORT, ShellAction.IMPORT -> {
            R.drawable.ms_file_open
        }

        ShellAction.LOG_MANAGEMENT -> {
            R.drawable.ms_folder
        }

        ShellAction.ADD_TASK, ShellAction.ADD_SCHEDULE -> {
            R.drawable.ms_add
        }
    }
