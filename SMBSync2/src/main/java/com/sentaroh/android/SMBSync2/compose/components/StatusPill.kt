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

package com.sentaroh.android.SMBSync2.compose.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.compose.Smbsync2PillShape
import com.sentaroh.android.SMBSync2.compose.Smbsync2Spacing
import com.sentaroh.android.SMBSync2.compose.smbsync2StatusColors

enum class Smbsync2StatusTone {
    NEUTRAL,
    SUCCESS,
    WARNING,
    ERROR,
    INFO,
    RUNNING,
}

private data class StatusPillColors(
    val container: Color,
    val content: Color,
)

@Composable
private fun statusPillColors(tone: Smbsync2StatusTone): StatusPillColors {
    val status = smbsync2StatusColors()
    return when (tone) {
        Smbsync2StatusTone.NEUTRAL -> {
            StatusPillColors(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Smbsync2StatusTone.SUCCESS -> {
            StatusPillColors(status.successContainer, status.success)
        }

        Smbsync2StatusTone.WARNING -> {
            StatusPillColors(status.warningContainer, status.warning)
        }

        Smbsync2StatusTone.ERROR -> {
            StatusPillColors(status.errorContainer, status.error)
        }

        Smbsync2StatusTone.INFO -> {
            StatusPillColors(status.infoContainer, status.info)
        }

        Smbsync2StatusTone.RUNNING -> {
            StatusPillColors(status.runningContainer, status.running)
        }
    }
}

/**
 * phase41 status pill: labelSmall in a full-pill tonal container driven
 * by the theme-aware semantic status tokens. Optional leading icon is
 * decorative (null contentDescription).
 */
@Composable
fun statusPill(
    label: String,
    tone: Smbsync2StatusTone,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
) {
    val colors = statusPillColors(tone)
    Surface(
        modifier = modifier,
        shape = Smbsync2PillShape,
        color = colors.container,
    ) {
        Row(
            modifier =
                Modifier.padding(
                    horizontal = Smbsync2Spacing.sm + Smbsync2Spacing.xs,
                    vertical = Smbsync2Spacing.xs,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.xs),
        ) {
            if (icon != null) {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    tint = colors.content,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.content,
            )
        }
    }
}
