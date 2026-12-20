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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.compose.Smbsync2Spacing

/**
 * phase41 Quiet Confidence card: tonal container (default
 * surfaceContainerLow), 20dp corners, flat (no shadow), 16dp inner
 * padding. Optional onClick turns it into a clickable surface with the
 * Material ripple.
 */
@Composable
fun smbsync2Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(Smbsync2Spacing.lg),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape: Shape = MaterialTheme.shapes.medium,
    content: @Composable ColumnScope.() -> Unit,
) {
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
        ) {
            body()
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            body()
        }
    }
}

/**
 * phase41 grouped-settings card: a card with an optional section header
 * followed by a divider and the caller's rows (typically
 * Smbsync2ListItem entries separated by HorizontalDivider).
 */
@Composable
fun smbsync2SettingsGroupCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit,
) {
    smbsync2Card(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = Smbsync2Spacing.xs),
        containerColor = containerColor,
    ) {
        if (title != null) {
            sectionHeader(
                title = title,
                modifier =
                    Modifier.padding(
                        start = Smbsync2Spacing.lg,
                        end = Smbsync2Spacing.lg,
                        top = Smbsync2Spacing.md,
                        bottom = Smbsync2Spacing.sm,
                    ),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        content()
    }
}
