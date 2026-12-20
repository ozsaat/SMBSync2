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

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
*/

package com.sentaroh.smbsync2.ui.main

import com.sentaroh.android.SMBSync2.ScheduleItem
import com.sentaroh.android.SMBSync2.SyncTaskItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * phase42 oracle for the Compose app-shell mapper: destination titles/
 * selection, context primary actions (Sync, scheduler toggle, execute),
 * selection-mode hiding, utility/overflow enablement and FAB visibility.
 */
class MainShellUiStateMapperTest {
    private fun labels(): ShellLabels =
        ShellLabels(
            tasks = "tasks",
            schedule = "schedule",
            history = "history",
            messages = "messages",
            actionSync = "sync",
            actionScheduler = "scheduler",
            actionExecSchedule = "execute",
            actionSettings = "settings",
            actionAbout = "about",
            actionBrowseLog = "browse-log",
            actionExport = "export",
            actionImport = "import",
            actionLogManagement = "log-management",
            overflowDescription = "more",
            fabAddTask = "add-task",
            fabAddSchedule = "add-schedule",
            hintSyncAll = "sync-all",
            hintSyncSelected = "sync-selected",
            hintSchedulerEnable = "enable-scheduler",
            hintSchedulerDisable = "disable-scheduler",
            hintExecAll = "exec-all",
            hintExecSelected = "exec-selected",
        )

    private fun build(
        destination: ShellDestination = ShellDestination.TASKS,
        uiEnabled: Boolean = true,
        taskSyncAvailable: Boolean = false,
        scheduleHasItems: Boolean = false,
        scheduleExecutableAvailable: Boolean = false,
        schedulerSyncEnabled: Boolean = false,
        externalStorageMounted: Boolean = true,
        logOption: Boolean = false,
        taskSelectionActive: Boolean = false,
        scheduleSelectionActive: Boolean = false,
        historySelectionActive: Boolean = false,
        messageActionBarVisible: Boolean = false,
    ): ShellUiState =
        MainShellUiStateMapper.buildState(
            destination,
            labels(),
            uiEnabled,
            taskSyncAvailable,
            scheduleHasItems,
            scheduleExecutableAvailable,
            schedulerSyncEnabled,
            externalStorageMounted,
            logOption,
            taskSelectionActive,
            scheduleSelectionActive,
            historySelectionActive,
            messageActionBarVisible,
        )

    private fun ShellUiState.action(action: ShellAction): ShellActionState =
        (primaryActions + utilityActions + overflowActions).first { it.action == action }

    @Test
    fun tasks_defaultShellPublishesFourDestinationsAndAddFab() {
        val state = build()
        assertEquals("tasks", state.title)
        assertEquals(
            listOf(
                ShellDestination.TASKS,
                ShellDestination.SCHEDULE,
                ShellDestination.HISTORY,
                ShellDestination.MESSAGES,
            ),
            state.destinations.map { it.destination },
        )
        assertTrue(state.destinations.first { it.destination == ShellDestination.TASKS }.selected)
        assertEquals(0, state.primaryActions.size)
        assertTrue(state.action(ShellAction.SETTINGS).visible)
        assertTrue(state.action(ShellAction.ABOUT).visible)
        assertTrue(state.action(ShellAction.SETTINGS).enabled)
        assertFalse(state.action(ShellAction.BROWSE_LOG).visible)
        assertTrue(state.action(ShellAction.EXPORT).visible)
        assertTrue(state.action(ShellAction.LOG_MANAGEMENT).visible)
        assertTrue(state.fab.visible)
        assertEquals(ShellAction.ADD_TASK, state.fab.action)
        assertEquals("add-task", state.fab.contentDescription)
        assertFalse(state.selectionActive)
        assertEquals(listOf(ShellAction.SETTINGS, ShellAction.ABOUT), state.utilityActions.map { it.action })
        assertEquals(
            listOf(
                ShellAction.BROWSE_LOG,
                ShellAction.EXPORT,
                ShellAction.IMPORT,
                ShellAction.LOG_MANAGEMENT,
            ),
            state.overflowActions.map { it.action },
        )
    }

    @Test
    fun tasks_syncActionVisibleOnlyWhenAvailableAndMatchesSelectionHint() {
        val auto = build(taskSyncAvailable = true)
        assertTrue(auto.action(ShellAction.SYNC).visible)
        assertEquals("sync-all", auto.action(ShellAction.SYNC).longPressHint)

        val selected =
            build(
                taskSyncAvailable = true,
                taskSelectionActive = true,
            )
        assertTrue(selected.selectionActive)
        assertTrue(selected.action(ShellAction.SYNC).visible)
        assertEquals("sync-selected", selected.action(ShellAction.SYNC).longPressHint)
        assertEquals(listOf(ShellAction.SYNC), selected.primaryActions.map { it.action })
        assertFalse(selected.action(ShellAction.SETTINGS).visible)
        assertFalse(selected.action(ShellAction.ABOUT).visible)
        assertFalse(selected.action(ShellAction.EXPORT).visible)
        assertFalse(selected.fab.visible)
        assertNull(selected.fab.action)
    }

    @Test
    fun selectionWithLogOptionHidesEveryUtilityAndOverflowAction() {
        val state = build(taskSelectionActive = true, logOption = true)
        assertTrue(state.utilityActions.none { it.visible })
        assertTrue(state.overflowActions.none { it.visible })
    }

    @Test
    fun schedule_schedulerToggleAndExecuteFollowContext() {
        val disabled =
            build(
                destination = ShellDestination.SCHEDULE,
                scheduleHasItems = true,
                scheduleExecutableAvailable = true,
                schedulerSyncEnabled = false,
            )
        assertEquals("schedule", disabled.title)
        assertTrue(disabled.action(ShellAction.SCHEDULER_TOGGLE).visible)
        assertTrue(disabled.action(ShellAction.SCHEDULER_TOGGLE).alternateIcon)
        assertEquals("enable-scheduler", disabled.action(ShellAction.SCHEDULER_TOGGLE).longPressHint)
        assertTrue(disabled.action(ShellAction.EXEC_SCHEDULE).visible)
        assertEquals("exec-all", disabled.action(ShellAction.EXEC_SCHEDULE).longPressHint)
        assertTrue(disabled.fab.visible)
        assertEquals(ShellAction.ADD_SCHEDULE, disabled.fab.action)

        val enabled =
            build(
                destination = ShellDestination.SCHEDULE,
                scheduleHasItems = true,
                scheduleExecutableAvailable = true,
                schedulerSyncEnabled = true,
                scheduleSelectionActive = true,
            )
        assertFalse(enabled.action(ShellAction.SCHEDULER_TOGGLE).alternateIcon)
        assertEquals("disable-scheduler", enabled.action(ShellAction.SCHEDULER_TOGGLE).longPressHint)
        assertEquals("exec-selected", enabled.action(ShellAction.EXEC_SCHEDULE).longPressHint)
        assertTrue(enabled.selectionActive)
        assertFalse(enabled.action(ShellAction.SETTINGS).visible)
        assertFalse(enabled.action(ShellAction.EXPORT).visible)
        assertFalse(enabled.fab.visible)
    }

    @Test
    fun schedule_withItemsButNoneExecutableKeepsToggleAndHidesExecute() {
        val auto = build(destination = ShellDestination.SCHEDULE, scheduleHasItems = true)
        assertEquals(listOf(ShellAction.SCHEDULER_TOGGLE), auto.primaryActions.map { it.action })
        assertTrue(auto.primaryActions.none { it.action == ShellAction.EXEC_SCHEDULE })
        assertTrue(auto.action(ShellAction.SCHEDULER_TOGGLE).visible)

        val selected =
            build(
                destination = ShellDestination.SCHEDULE,
                scheduleHasItems = true,
                scheduleSelectionActive = true,
            )
        assertEquals(listOf(ShellAction.SCHEDULER_TOGGLE), selected.primaryActions.map { it.action })
        assertTrue(selected.primaryActions.none { it.action == ShellAction.EXEC_SCHEDULE })
    }

    @Test
    fun schedule_noItemsHidesScheduleActions() {
        val state = build(destination = ShellDestination.SCHEDULE)
        assertTrue(state.primaryActions.isEmpty())
        assertTrue(state.fab.visible)
        assertEquals(ShellAction.ADD_SCHEDULE, state.fab.action)
    }

    @Test
    fun primaryActionsAndFabAreScopedToOwningDestination() {
        val history =
            build(
                destination = ShellDestination.HISTORY,
                taskSyncAvailable = true,
                scheduleHasItems = true,
                scheduleExecutableAvailable = true,
            )
        assertTrue(history.primaryActions.isEmpty())
        assertFalse(history.fab.visible)

        val messages =
            build(
                destination = ShellDestination.MESSAGES,
                taskSyncAvailable = true,
                scheduleHasItems = true,
                scheduleExecutableAvailable = true,
            )
        assertTrue(messages.primaryActions.isEmpty())
        assertFalse(messages.fab.visible)
    }

    @Test
    fun historyAndMessagesSelectionStateUsesPerDestinationFlag() {
        val history =
            build(
                destination = ShellDestination.HISTORY,
                historySelectionActive = true,
            )
        assertTrue(history.selectionActive)
        assertFalse(history.fab.visible)
        assertTrue(history.primaryActions.isEmpty())

        val messages =
            build(
                destination = ShellDestination.MESSAGES,
                historySelectionActive = true,
            )
        assertFalse(messages.selectionActive)
        assertTrue(messages.action(ShellAction.SETTINGS).visible)

        val messageBar =
            build(
                destination = ShellDestination.MESSAGES,
                messageActionBarVisible = true,
            )
        assertTrue(messageBar.selectionActive)
        assertFalse(messageBar.action(ShellAction.SETTINGS).visible)
        assertFalse(messageBar.fab.visible)
    }

    @Test
    fun uiDisabledKeepsUtilityAndOverflowVisibleButDisabled() {
        val state = build(uiEnabled = false, taskSyncAvailable = true)
        assertTrue(state.primaryActions.isEmpty())
        assertTrue(state.action(ShellAction.SETTINGS).visible)
        assertFalse(state.action(ShellAction.SETTINGS).enabled)
        assertTrue(state.action(ShellAction.EXPORT).visible)
        assertFalse(state.action(ShellAction.EXPORT).enabled)
        assertFalse(state.fab.visible)
    }

    @Test
    fun overflowLogVisibilityAndStorageGatesFollowLegacyRules() {
        val hidden = build(logOption = false)
        assertFalse(hidden.action(ShellAction.BROWSE_LOG).visible)

        val visible = build(logOption = true)
        assertTrue(visible.action(ShellAction.BROWSE_LOG).visible)
        assertTrue(visible.action(ShellAction.BROWSE_LOG).enabled)

        val unmounted = build(logOption = true, externalStorageMounted = false)
        assertTrue(unmounted.action(ShellAction.BROWSE_LOG).visible)
        assertFalse(unmounted.action(ShellAction.BROWSE_LOG).enabled)
        assertFalse(unmounted.action(ShellAction.EXPORT).enabled)
        assertFalse(unmounted.action(ShellAction.IMPORT).enabled)
        assertFalse(unmounted.action(ShellAction.LOG_MANAGEMENT).enabled)
    }

    @Test
    fun availabilitySyncMatchesLegacyAutoTestErrorAndSelectionRules() {
        val auto = SyncTaskItem().apply { setSyncTaskAuto(true) }
        val manual = SyncTaskItem().apply { setSyncTaskAuto(false) }
        val test =
            SyncTaskItem().apply {
                setSyncTaskAuto(true)
                setSyncTestMode(true)
            }
        val error =
            SyncTaskItem().apply {
                setSyncTaskAuto(true)
                setSyncTaskNameError(true)
            }

        assertTrue(MainShellAvailability.hasSyncableTask(listOf(auto), false))
        assertFalse(MainShellAvailability.hasSyncableTask(listOf(manual), false))
        assertFalse(MainShellAvailability.hasSyncableTask(listOf(test), false))
        assertFalse(MainShellAvailability.hasSyncableTask(listOf(error), false))
        assertFalse(MainShellAvailability.hasSyncableTask(emptyList(), true))
        assertFalse(MainShellAvailability.hasSyncableTask(null, true))

        assertTrue(MainShellAvailability.hasSyncableTask(listOf(manual), true))
        assertTrue(MainShellAvailability.hasSyncableTask(listOf(test), true))
        assertFalse(MainShellAvailability.hasSyncableTask(listOf(error), true))
    }

    @Test
    fun availabilityScheduleMatchesLegacyEnabledSelectionAndValidityRules() {
        val enabled = ScheduleItem().apply { scheduleEnabled = true }
        val disabled = ScheduleItem().apply { scheduleEnabled = false }
        val validator = MainShellScheduleValidator { it.scheduleName != "invalid" }

        assertTrue(MainShellAvailability.hasExecutableSchedule(listOf(enabled), false, validator))
        assertFalse(MainShellAvailability.hasExecutableSchedule(listOf(disabled), false, validator))
        assertTrue(MainShellAvailability.hasExecutableSchedule(listOf(disabled), true, validator))
        assertFalse(MainShellAvailability.hasExecutableSchedule(emptyList(), true, validator))
        assertFalse(MainShellAvailability.hasExecutableSchedule(null, true, validator))

        val invalid =
            ScheduleItem().apply {
                scheduleEnabled = true
                scheduleName = "invalid"
            }
        assertFalse(MainShellAvailability.hasExecutableSchedule(listOf(invalid), true, validator))
    }
}
