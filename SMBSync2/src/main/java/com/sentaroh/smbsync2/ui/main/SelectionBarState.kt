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

/**
 * phase38g: selection-mode actions shown by the Compose selection bar
 * that replaces the framework ActionMode CABs on the Schedule, Tasks
 * and History tabs. The ids mirror the retired cab_*.xml menu ids.
 */
enum class SelectionAction {
    ACTIVATE,
    INACTIVATE,
    COPY,
    RENAME,
    DELETE,
    MOVE_UP,
    MOVE_DOWN,
    SELECT_ALL,
    UNSELECT_ALL,
    SHARE,
    PIN,
    CLEAR,
}

data class SelectionActionEntry(
    val action: SelectionAction,
    val label: String,
)

/**
 * Published snapshot of a tab's selection mode. Pure mapper output:
 * ActivityMain feeds adapter state into the per-screen UiStateMapper,
 * which decides which actions are visible (same visibility rules the
 * legacy CAB menus used).
 */
data class SelectionBarState(
    val active: Boolean = false,
    val selectedCount: Int = 0,
    val totalCount: Int = 0,
    val actions: List<SelectionActionEntry> = emptyList(),
    val closeLabel: String = "",
    val titleText: String? = null,
) {
    val title: String
        get() = titleText ?: "$selectedCount/$totalCount"
}
