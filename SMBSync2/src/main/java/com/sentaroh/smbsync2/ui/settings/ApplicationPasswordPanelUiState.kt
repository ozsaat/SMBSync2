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

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PasswordPanelToggle {
    AUTH_TIMEOUT,
    APP_STARTUP,
    EDIT_TASK,
    EXPORT_TASK,
    INIT_SMB_ACCOUNT,
}

data class ApplicationPasswordPanelState(
    val passwordCreated: Boolean = false,
    val useAuthTimeout: Boolean = true,
    val useAppStartup: Boolean = false,
    val useEditTask: Boolean = false,
    val useExportTask: Boolean = false,
    val initSmbAccount: Boolean = false,
)

class ApplicationPasswordPanelViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ApplicationPasswordPanelState())
    val uiState: StateFlow<ApplicationPasswordPanelState> = _uiState.asStateFlow()

    fun publish(state: ApplicationPasswordPanelState) {
        _uiState.value = state
    }
}

/**
 * phase44 pure mapper for the Compose application-password panel. Mirrors
 * the legacy panel's Created/Not-created status text and its enable gates:
 * Create is offered only while no password exists; Change, Remove and all
 * five protection toggles are enabled only once a password exists.
 */
object ApplicationPasswordPanelMapper {
    @JvmStatic
    fun buildState(
        passwordHash: String,
        useAuthTimeout: Boolean,
        useAppStartup: Boolean,
        useEditTask: Boolean,
        useExportTask: Boolean,
        initSmbAccount: Boolean,
    ): ApplicationPasswordPanelState =
        ApplicationPasswordPanelState(
            passwordCreated = passwordHash != "",
            useAuthTimeout = useAuthTimeout,
            useAppStartup = useAppStartup,
            useEditTask = useEditTask,
            useExportTask = useExportTask,
            initSmbAccount = initSmbAccount,
        )

    @JvmStatic
    fun statusText(
        created: Boolean,
        createdLabel: String,
        notCreatedLabel: String,
    ): String = if (created) createdLabel else notCreatedLabel

    @JvmStatic
    fun canCreate(state: ApplicationPasswordPanelState): Boolean = !state.passwordCreated

    @JvmStatic
    fun canModify(state: ApplicationPasswordPanelState): Boolean = state.passwordCreated

    @JvmStatic
    fun toggleEnabled(
        state: ApplicationPasswordPanelState,
        toggle: PasswordPanelToggle,
    ): Boolean = state.passwordCreated

    @JvmStatic
    fun toggleChecked(
        state: ApplicationPasswordPanelState,
        toggle: PasswordPanelToggle,
    ): Boolean =
        when (toggle) {
            PasswordPanelToggle.AUTH_TIMEOUT -> state.useAuthTimeout
            PasswordPanelToggle.APP_STARTUP -> state.useAppStartup
            PasswordPanelToggle.EDIT_TASK -> state.useEditTask
            PasswordPanelToggle.EXPORT_TASK -> state.useExportTask
            PasswordPanelToggle.INIT_SMB_ACCOUNT -> state.initSmbAccount
        }

    @JvmStatic
    fun withToggle(
        state: ApplicationPasswordPanelState,
        toggle: PasswordPanelToggle,
        checked: Boolean,
    ): ApplicationPasswordPanelState =
        when (toggle) {
            PasswordPanelToggle.AUTH_TIMEOUT -> state.copy(useAuthTimeout = checked)
            PasswordPanelToggle.APP_STARTUP -> state.copy(useAppStartup = checked)
            PasswordPanelToggle.EDIT_TASK -> state.copy(useEditTask = checked)
            PasswordPanelToggle.EXPORT_TASK -> state.copy(useExportTask = checked)
            PasswordPanelToggle.INIT_SMB_ACCOUNT -> state.copy(initSmbAccount = checked)
        }
}
