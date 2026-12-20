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
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS
FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER
IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN
CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.smbsync2.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplicationPasswordPanelUiStateTest {
    @Test
    fun toggles_areExactlyTheFiveLegacyToggles() {
        assertEquals(
            setOf(
                PasswordPanelToggle.AUTH_TIMEOUT,
                PasswordPanelToggle.APP_STARTUP,
                PasswordPanelToggle.EDIT_TASK,
                PasswordPanelToggle.EXPORT_TASK,
                PasswordPanelToggle.INIT_SMB_ACCOUNT,
            ),
            PasswordPanelToggle.values().toSet(),
        )
    }

    @Test
    fun buildState_createdComesFromNonEmptyHash() {
        val empty =
            ApplicationPasswordPanelMapper.buildState(
                passwordHash = "",
                useAuthTimeout = true,
                useAppStartup = false,
                useEditTask = false,
                useExportTask = false,
                initSmbAccount = false,
            )
        assertFalse(empty.passwordCreated)
        assertTrue(empty.useAuthTimeout)
        assertFalse(empty.useAppStartup)
        assertFalse(empty.useEditTask)
        assertFalse(empty.useExportTask)
        assertFalse(empty.initSmbAccount)

        val created =
            ApplicationPasswordPanelMapper.buildState(
                passwordHash = "hash",
                useAuthTimeout = false,
                useAppStartup = true,
                useEditTask = true,
                useExportTask = true,
                initSmbAccount = true,
            )
        assertTrue(created.passwordCreated)
        assertFalse(created.useAuthTimeout)
        assertTrue(created.useAppStartup)
        assertTrue(created.useEditTask)
        assertTrue(created.useExportTask)
        assertTrue(created.initSmbAccount)
    }

    @Test
    fun statusText_selectsCreatedOrNotCreatedLabel() {
        assertEquals(
            "created-label",
            ApplicationPasswordPanelMapper.statusText(true, "created-label", "missing-label"),
        )
        assertEquals(
            "missing-label",
            ApplicationPasswordPanelMapper.statusText(false, "created-label", "missing-label"),
        )
    }

    @Test
    fun enableGates_mirrorLegacyPanel() {
        val notCreated = ApplicationPasswordPanelState(passwordCreated = false)
        assertTrue(ApplicationPasswordPanelMapper.canCreate(notCreated))
        assertFalse(ApplicationPasswordPanelMapper.canModify(notCreated))
        for (toggle in PasswordPanelToggle.values()) {
            assertFalse(
                "toggle $toggle must stay disabled until a password exists",
                ApplicationPasswordPanelMapper.toggleEnabled(notCreated, toggle),
            )
        }

        val created = ApplicationPasswordPanelState(passwordCreated = true)
        assertFalse(ApplicationPasswordPanelMapper.canCreate(created))
        assertTrue(ApplicationPasswordPanelMapper.canModify(created))
        for (toggle in PasswordPanelToggle.values()) {
            assertTrue(ApplicationPasswordPanelMapper.toggleEnabled(created, toggle))
        }
    }

    @Test
    fun toggleCheckedAndWithToggle_roundTripEveryToggle() {
        val base = ApplicationPasswordPanelState(passwordCreated = true, useAuthTimeout = false)
        for (toggle in PasswordPanelToggle.values()) {
            assertFalse(
                "default $toggle should be unchecked",
                ApplicationPasswordPanelMapper.toggleChecked(base, toggle),
            )
            val on = ApplicationPasswordPanelMapper.withToggle(base, toggle, true)
            assertTrue(
                "toggle $toggle should be checked after update",
                ApplicationPasswordPanelMapper.toggleChecked(on, toggle),
            )
            assertTrue(on.passwordCreated)
            for (other in PasswordPanelToggle.values()) {
                if (other != toggle) {
                    assertFalse(
                        "updating $toggle must not change $other",
                        ApplicationPasswordPanelMapper.toggleChecked(on, other),
                    )
                }
            }
            val off = ApplicationPasswordPanelMapper.withToggle(on, toggle, false)
            assertFalse(ApplicationPasswordPanelMapper.toggleChecked(off, toggle))
        }
    }

    @Test
    fun viewModel_publishesState() {
        val vm = ApplicationPasswordPanelViewModel()
        val state = ApplicationPasswordPanelState(passwordCreated = true, initSmbAccount = true)
        vm.publish(state)
        assertEquals(state, vm.uiState.value)
    }
}
