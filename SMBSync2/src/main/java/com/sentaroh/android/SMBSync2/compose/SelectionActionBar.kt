@file:Suppress("ktlint:standard:package-name")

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

package com.sentaroh.android.SMBSync2.compose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sentaroh.smbsync2.ui.main.SelectionAction
import com.sentaroh.smbsync2.ui.main.SelectionBarState
import com.sentaroh.smbsync2.ui.motion.Smbsync2Motion

/**
 * phase38g: Compose selection bar replacing the framework ActionMode
 * CABs on the Compose tabs (Schedule/Tasks/History). Displays the
 * selection count ("selected/total"), a localized Close button and the
 * action labels the pure mapper marked visible. Horizontally scrollable
 * so every action stays reachable on narrow screens (720dp portrait)
 * without an overflow menu.
 */
@Composable
fun selectionActionBar(
    selection: SelectionBarState,
    onAction: (SelectionAction) -> Unit,
    onClose: () -> Unit,
) {
    val motionEnabled = rememberSmbsync2MotionEnabled()
    AnimatedVisibility(
        visible = selection.active,
        enter =
            if (motionEnabled) {
                fadeIn(tween(Smbsync2Motion.SELECTION_MS)) +
                    expandVertically(tween(Smbsync2Motion.STANDARD_MS))
            } else {
                EnterTransition.None
            },
        exit =
            if (motionEnabled) {
                fadeOut(tween(Smbsync2Motion.SELECTION_MS)) +
                    shrinkVertically(tween(Smbsync2Motion.STANDARD_MS))
            } else {
                ExitTransition.None
            },
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            tonalElevation = 3.dp,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onClose) {
                    Text(text = selection.closeLabel)
                }
                if (selection.title.isNotEmpty()) {
                    Text(
                        text = selection.title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (entry in selection.actions) {
                        TextButton(onClick = { onAction(entry.action) }) {
                            Text(
                                text = entry.label,
                                color =
                                    if (entry.action == SelectionAction.DELETE ||
                                        entry.action == SelectionAction.CLEAR
                                    ) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        Color.Unspecified
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}
