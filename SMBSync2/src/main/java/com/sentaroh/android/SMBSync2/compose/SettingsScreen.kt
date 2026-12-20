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

package com.sentaroh.android.SMBSync2.compose

import android.app.Activity
import android.content.Context
import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.Constants
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.compose.components.emptyState
import com.sentaroh.android.SMBSync2.compose.components.sectionHeader
import com.sentaroh.android.SMBSync2.compose.components.smbsync2Card
import com.sentaroh.android.SMBSync2.compose.components.smbsync2ListItem
import com.sentaroh.android.SMBSync2.compose.components.smbsync2SettingsGroupCard
import com.sentaroh.smbsync2.ui.settings.SettingsCategory
import com.sentaroh.smbsync2.ui.settings.SettingsCategoryState
import com.sentaroh.smbsync2.ui.settings.SettingsEntry
import com.sentaroh.smbsync2.ui.settings.SettingsEssential
import com.sentaroh.smbsync2.ui.settings.SettingsEssentialState
import com.sentaroh.smbsync2.ui.settings.SettingsRowPresentation
import com.sentaroh.smbsync2.ui.settings.SettingsRowState
import com.sentaroh.smbsync2.ui.settings.SettingsSearchCandidate
import com.sentaroh.smbsync2.ui.settings.SettingsSearchMatcher
import com.sentaroh.smbsync2.ui.settings.SettingsUiState
import com.sentaroh.smbsync2.ui.settings.SettingsUiStateMapper
import com.sentaroh.smbsync2.ui.settings.SettingsViewModel
import kotlinx.coroutines.launch
import java.io.File

interface SettingsScreenListener {
    fun onCheckboxChanged(
        entry: SettingsEntry,
        checked: Boolean,
    )

    fun onValueSelected(
        entry: SettingsEntry,
        value: String,
    )

    fun onEditValueConfirmed(
        entry: SettingsEntry,
        value: String,
    )

    fun onDirectorySelected(value: String)

    fun onEntryClicked(entry: SettingsEntry)
}

object SettingsHost {
    @JvmStatic
    fun createView(
        activity: Activity,
        screenThemeValue: String,
        dynamicColor: Boolean,
        viewModel: SettingsViewModel,
        listener: SettingsScreenListener,
    ): ComposeView {
        val composeView = ComposeView(activity)
        composeView.setContent {
            val state by viewModel.uiState.collectAsState()
            smbsync2ComposeTheme(
                usedTheme = Smbsync2ThemeSetting.discriminator(screenThemeValue),
                dynamicColor = dynamicColor,
            ) {
                settingsScreen(state = state, listener = listener)
            }
        }
        return composeView
    }
}

@StringRes
private fun categoryTitleRes(category: SettingsCategory): Int =
    when (category) {
        SettingsCategory.SYNC -> R.string.settings_sync_title
        SettingsCategory.NOTIFICATION -> R.string.settings_notification_group_title
        SettingsCategory.APPEARANCE -> R.string.settings_appearance_title
        SettingsCategory.SECURITY -> R.string.settings_security_title
        SettingsCategory.LOGGING -> R.string.settings_log_title
        SettingsCategory.ADVANCED -> R.string.settings_advanced_section_title
        SettingsCategory.SMB_ADVANCED -> R.string.settings_smb_advanced_fold_title
    }

@StringRes
private fun essentialTitleRes(essential: SettingsEssential): Int =
    when (essential) {
        SettingsEssential.APPEARANCE -> R.string.settings_appearance_title
        SettingsEssential.LANGUAGE -> R.string.settings_screen_theme_language_title
        SettingsEssential.NOTIFICATIONS -> R.string.settings_essentials_notifications_title
        SettingsEssential.BACKGROUND_RELIABILITY -> R.string.settings_essentials_background_title
        SettingsEssential.SECURITY -> R.string.settings_security_application_password_title
        SettingsEssential.CONFLICT_SAFETY -> R.string.settings_essentials_conflict_title
    }

@StringRes
private fun rowTitleRes(entry: SettingsEntry): Int =
    when (entry) {
        SettingsEntry.ERROR_OPTION -> {
            R.string.settings_error_option_title
        }

        SettingsEntry.WIFI_LOCK -> {
            R.string.settings_wifi_lock_title
        }

        SettingsEntry.SYNC_HISTORY_LOG -> {
            R.string.settings_sync_history_log_title
        }

        SettingsEntry.FORCE_SCREEN_ON_WHILE_SYNC -> {
            R.string.settings_force_screen_on_while_sync_title
        }

        SettingsEntry.NO_COMPRESS_FILE_TYPE -> {
            R.string.settings_no_compress_file_type_title
        }

        SettingsEntry.MGT_DIR -> {
            R.string.settings_mgt_dir_title
        }

        SettingsEntry.ENABLE_USB_UUID_LIST -> {
            R.string.settings_enable_usb_uuid_list_title
        }

        SettingsEntry.EXIT_CLEAN -> {
            R.string.settings_exit_clean_title
        }

        SettingsEntry.CONFLICT_BULK_COLLISION_LIMIT -> {
            R.string.settings_conflict_bulk_collision_limit_title
        }

        SettingsEntry.SYNC_MESSAGE_USE_STANDARD_TEXT_VIEW -> {
            R.string.settings_sync_message_use_standard_text_view_title
        }

        SettingsEntry.SCREEN_THEME -> {
            R.string.settings_screen_theme_title
        }

        SettingsEntry.USE_DYNAMIC_COLOR -> {
            R.string.settings_use_dynamic_color_title
        }

        SettingsEntry.SCREEN_THEME_LANGUAGE -> {
            R.string.settings_screen_theme_language_title
        }

        SettingsEntry.SCREEN_THEME_WEEK_NUMBER -> {
            R.string.settings_screen_theme_week_number_title
        }

        SettingsEntry.DISPLAY_FONT_SCALE_FACTOR -> {
            R.string.settings_display_font_scale_factor_title
        }

        SettingsEntry.DEVICE_ORIENTATION_PORTRAIT -> {
            R.string.settings_device_orientation_portrait_title
        }

        SettingsEntry.DEVICE_ORIENTATION_LANDSCAPE_TABLET -> {
            R.string.settings_device_orientation_landscape_tablet_title
        }

        SettingsEntry.DIM_SCREEN_ON_WHILE_SYNC -> {
            R.string.settings_dim_screen_on_while_sync_title
        }

        SettingsEntry.SUPPRESS_WARNING_APP_SPECIFIC_DIR -> {
            R.string.settings_suppress_warning_app_specific_dir_title
        }

        SettingsEntry.NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED -> {
            R.string.settings_notification_message_when_sync_ended_title
        }

        SettingsEntry.PLAYBACK_RINGTONE_WHEN_SYNC_ENDED -> {
            R.string.settings_playback_ringtone_when_sync_ended_title
        }

        SettingsEntry.VIBRATE_WHEN_SYNC_ENDED -> {
            R.string.settings_vibrate_when_sync_ended_title
        }

        SettingsEntry.SMB_ADVANCED_FOLD -> {
            R.string.settings_smb_advanced_fold_title
        }

        SettingsEntry.SMB_SET_DEFAULT_VALUE -> {
            R.string.settings_smb_set_default_value_text
        }

        SettingsEntry.SMB_LM_COMPATIBILITY -> {
            R.string.settings_smb_lm_compatibility_title
        }

        SettingsEntry.SMB_USE_EXTENDED_SECURITY -> {
            R.string.settings_smb_use_extended_security_title
        }

        SettingsEntry.SMB_DISABLE_PLAIN_TEXT_PASSWORDS -> {
            R.string.settings_smb_disable_plain_text_passwords_title
        }

        SettingsEntry.SMB_CLIENT_RESPONSE_TIMEOUT -> {
            R.string.settings_smb_client_response_timeout_title
        }

        SettingsEntry.LOG_OPTION -> {
            R.string.settings_log_option_title
        }

        SettingsEntry.PUT_LOGCAT_OPTION -> {
            R.string.settings_put_logcat_option_title
        }

        SettingsEntry.LOG_LEVEL -> {
            R.string.settings_log_level_title
        }

        SettingsEntry.LOG_FILE_MAX_COUNT -> {
            R.string.settings_log_file_max_count_title
        }

        SettingsEntry.SECURITY_APPLICATION_PASSWORD -> {
            R.string.settings_security_application_password_setting_title
        }
    }

@StringRes
private fun staticSummaryRes(entry: SettingsEntry): Int? =
    when (entry) {
        SettingsEntry.ERROR_OPTION -> {
            R.string.settings_error_option_summary_ena
        }

        SettingsEntry.WIFI_LOCK -> {
            R.string.settings_wifi_lock_summary_ena
        }

        SettingsEntry.SYNC_HISTORY_LOG -> {
            R.string.settings_sync_history_log_summary_ena
        }

        SettingsEntry.FORCE_SCREEN_ON_WHILE_SYNC -> {
            R.string.settings_force_screen_on_while_sync_summary_ena
        }

        SettingsEntry.ENABLE_USB_UUID_LIST -> {
            R.string.settings_enable_usb_uuid_list_summary_ena
        }

        SettingsEntry.EXIT_CLEAN -> {
            R.string.settings_exit_clean_summary_ena
        }

        SettingsEntry.SYNC_MESSAGE_USE_STANDARD_TEXT_VIEW -> {
            R.string.settings_sync_message_use_standard_text_view_summary_ena
        }

        SettingsEntry.USE_DYNAMIC_COLOR -> {
            R.string.settings_use_dynamic_color_summary
        }

        SettingsEntry.DEVICE_ORIENTATION_PORTRAIT -> {
            R.string.settings_device_orientation_portrait_summary_ena
        }

        SettingsEntry.DEVICE_ORIENTATION_LANDSCAPE_TABLET -> {
            R.string.settings_device_orientation_landscape_tablet_summary_ena
        }

        SettingsEntry.DIM_SCREEN_ON_WHILE_SYNC -> {
            R.string.settings_dim_screen_on_while_sync_summary_ena
        }

        SettingsEntry.SUPPRESS_WARNING_APP_SPECIFIC_DIR -> {
            R.string.settings_suppress_warning_app_specific_dir_summary_ena
        }

        SettingsEntry.SMB_ADVANCED_FOLD -> {
            R.string.settings_smb_advanced_fold_summary
        }

        SettingsEntry.SMB_USE_EXTENDED_SECURITY -> {
            R.string.settings_smb_use_extended_security_summary_ena
        }

        SettingsEntry.SMB_DISABLE_PLAIN_TEXT_PASSWORDS -> {
            R.string.settings_smb_disable_plain_text_passwords_summary_ena
        }

        SettingsEntry.LOG_OPTION -> {
            R.string.settings_log_option_summary_ena
        }

        SettingsEntry.PUT_LOGCAT_OPTION -> {
            R.string.settings_put_logcat_option_summary_ena
        }

        else -> {
            null
        }
    }

private class SettingsListSpec(
    @StringRes val dialogTitleRes: Int,
    @ArrayRes val entriesRes: Int,
    @ArrayRes val valuesRes: Int,
)

private fun listSpec(entry: SettingsEntry): SettingsListSpec? =
    when (entry) {
        SettingsEntry.SCREEN_THEME -> {
            SettingsListSpec(
                R.string.settings_screen_theme_dialog_title,
                R.array.settings_screen_theme_list_entries,
                R.array.settings_screen_theme_list_values,
            )
        }

        SettingsEntry.SCREEN_THEME_LANGUAGE -> {
            SettingsListSpec(
                R.string.settings_screen_theme_language_dialog_title,
                R.array.settings_screen_theme_language_list_entries,
                R.array.settings_screen_theme_language_list_values,
            )
        }

        SettingsEntry.SCREEN_THEME_WEEK_NUMBER -> {
            SettingsListSpec(
                R.string.settings_screen_theme_week_number_dialog_title,
                R.array.settings_screen_theme_week_number_list_entries,
                R.array.settings_screen_theme_week_number_list_values,
            )
        }

        SettingsEntry.DISPLAY_FONT_SCALE_FACTOR -> {
            SettingsListSpec(
                R.string.settings_display_font_scale_factor_dialog_title,
                R.array.settings_display_font_scale_factor_list_entries,
                R.array.settings_display_font_scale_factor_list_values,
            )
        }

        SettingsEntry.NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED -> {
            SettingsListSpec(
                R.string.settings_notification_message_when_sync_ended_dialog_title,
                R.array.settings_notification_message_when_sync_ended_list_entries,
                R.array.settings_notification_message_when_sync_ended_list_values,
            )
        }

        SettingsEntry.PLAYBACK_RINGTONE_WHEN_SYNC_ENDED -> {
            SettingsListSpec(
                R.string.settings_playback_ringtone_when_sync_ended_dialog_title,
                R.array.settings_playback_ringtone_when_sync_ended_list_entries,
                R.array.settings_playback_ringtone_when_sync_ended_list_values,
            )
        }

        SettingsEntry.VIBRATE_WHEN_SYNC_ENDED -> {
            SettingsListSpec(
                R.string.settings_vibrate_when_sync_ended_dialog_title,
                R.array.settings_vibrate_when_sync_ended_list_entries,
                R.array.settings_vibrate_when_sync_ended_list_values,
            )
        }

        SettingsEntry.SMB_LM_COMPATIBILITY -> {
            SettingsListSpec(
                R.string.settings_smb_lm_compatibility_dialog_title,
                R.array.settings_smb_lm_compatibility_list_entries,
                R.array.settings_smb_lm_compatibility_list_values,
            )
        }

        SettingsEntry.SMB_CLIENT_RESPONSE_TIMEOUT -> {
            SettingsListSpec(
                R.string.settings_smb_client_response_timeout_dialog_title,
                R.array.settings_smb_client_response_timeout_list_entries,
                R.array.settings_smb_client_response_timeout_list_values,
            )
        }

        SettingsEntry.LOG_LEVEL -> {
            SettingsListSpec(
                R.string.settings_log_level_dialog_title,
                R.array.settings_log_level_list_entries,
                R.array.settings_log_level_list_values,
            )
        }

        SettingsEntry.LOG_FILE_MAX_COUNT -> {
            SettingsListSpec(
                R.string.settings_log_file_max_count_dialog_title,
                R.array.settings_log_file_max_count_list_entries,
                R.array.settings_log_file_max_count_list_values,
            )
        }

        else -> {
            null
        }
    }

@Composable
fun settingsScreen(
    state: SettingsUiState,
    listener: SettingsScreenListener,
) {
    var dialogEntry by remember { mutableStateOf<SettingsEntry?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val searchCandidates =
        remember(state.searchCategories, context) {
            buildSearchCandidates(state.searchCategories, context)
        }
    val searchLabel = stringResource(R.string.settings_search_placeholder)
    val searching = !state.advanced && searchQuery.isNotBlank()
    val categoriesToRender =
        if (searching) {
            state.searchCategories.mapNotNull { category ->
                val matchedRows =
                    category.rows.filter { row ->
                        val candidate =
                            searchCandidates.firstOrNull {
                                it.entry == row.entry && it.category == category.category
                            }
                        candidate != null && SettingsSearchMatcher.matches(searchQuery, candidate)
                    }
                if (matchedRows.isEmpty()) {
                    null
                } else {
                    SettingsCategoryState(category.category, matchedRows)
                }
            }
        } else {
            state.categories
        }
    val categoryAnchors =
        if (state.advanced || searching) {
            emptyMap()
        } else {
            SettingsUiStateMapper.categoryAnchors(
                includeSearch = true,
                includeEssentials = true,
                categories = state.categories.map { it.category },
            )
        }
    val activateEntry: (SettingsEntry) -> Unit = { entry ->
        val row = state.findRow(entry)
        when (SettingsUiStateMapper.presentationFor(entry)) {
            SettingsRowPresentation.CHOICE,
            SettingsRowPresentation.EDIT_VALUE,
            SettingsRowPresentation.DIRECTORY,
            -> {
                dialogEntry = entry
            }

            SettingsRowPresentation.NAVIGATION -> {
                listener.onEntryClicked(entry)
            }

            SettingsRowPresentation.TOGGLE -> {
                if (row != null && row.enabled) {
                    listener.onCheckboxChanged(entry, !row.checked)
                }
            }
        }
    }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().imePadding(),
            state = listState,
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            if (!state.advanced) {
                item(key = "search_field") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        placeholder = {
                            Text(text = searchLabel)
                        },
                        modifier =
                            Modifier
                                .semantics { contentDescription = searchLabel }
                                .fillMaxWidth()
                                .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 8.dp),
                    )
                }
            }
            if (!state.advanced && !searching) {
                item(key = "essentials") {
                    essentialsCard(
                        essentials = state.essentials,
                        onEssentialClick = { essential ->
                            val targetCategory = essential.targetCategory
                            val targetEntry = essential.targetEntry
                            if (targetCategory != null) {
                                val anchor = categoryAnchors[targetCategory]
                                if (anchor != null) {
                                    scope.launch { listState.animateScrollToItem(anchor) }
                                }
                            } else if (targetEntry != null) {
                                activateEntry(targetEntry)
                            }
                        },
                    )
                }
            }
            if (searching && categoriesToRender.isEmpty()) {
                item(key = "search_empty") {
                    emptyState(
                        title = stringResource(R.string.settings_search_no_results),
                        message = "",
                        icon = painterResource(R.drawable.ms_info),
                    )
                }
            }
            for (category in categoriesToRender) {
                item(key = "category_${category.category.name}") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        categoryHeader(category.category)
                        smbsync2SettingsGroupCard(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                        ) {
                            for ((index, row) in category.rows.withIndex()) {
                                settingsRow(
                                    row = row,
                                    listener = listener,
                                    highlighted = searching,
                                    onOpenDialog = { entry -> dialogEntry = entry },
                                )
                                if (index < category.rows.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
    val activeDialog = dialogEntry
    if (activeDialog != null) {
        when (SettingsUiStateMapper.presentationFor(activeDialog)) {
            SettingsRowPresentation.CHOICE -> {
                val row = state.findRow(activeDialog)
                val spec = listSpec(activeDialog)
                if (row != null && spec != null) {
                    listChoiceSheet(
                        row = row,
                        spec = spec,
                        onDismiss = { dialogEntry = null },
                        onSelect = { value ->
                            dialogEntry = null
                            listener.onValueSelected(activeDialog, value)
                        },
                    )
                }
            }

            SettingsRowPresentation.EDIT_VALUE -> {
                val row = state.findRow(activeDialog)
                if (row != null) {
                    editValueDialog(
                        row = row,
                        numeric = activeDialog == SettingsEntry.CONFLICT_BULK_COLLISION_LIMIT,
                        onDismiss = { dialogEntry = null },
                        onConfirm = { value ->
                            dialogEntry = null
                            listener.onEditValueConfirmed(activeDialog, value)
                        },
                    )
                }
            }

            SettingsRowPresentation.DIRECTORY -> {
                val row = state.findRow(activeDialog)
                if (row != null) {
                    directoryPickerDialog(
                        initialValue = row.currentValue,
                        onDismiss = { dialogEntry = null },
                        onConfirm = { value ->
                            dialogEntry = null
                            listener.onDirectorySelected(value)
                        },
                    )
                }
            }

            else -> {
                dialogEntry = null
            }
        }
    }
}

private fun buildSearchCandidates(
    categories: List<SettingsCategoryState>,
    context: Context,
): List<SettingsSearchCandidate> =
    categories.flatMap { category ->
        val categoryLabel = context.getString(categoryTitleRes(category.category))
        category.rows.map { row ->
            val summary =
                row.summary ?: staticSummaryRes(row.entry)?.let { context.getString(it) }.orEmpty()
            SettingsSearchCandidate(
                entry = row.entry,
                category = category.category,
                title = context.getString(rowTitleRes(row.entry)),
                summary = summary,
                categoryLabel = categoryLabel,
            )
        }
    }

@Composable
private fun categoryHeader(category: SettingsCategory) {
    val supporting =
        when (category) {
            SettingsCategory.ADVANCED -> {
                stringResource(R.string.settings_advanced_section_summary)
            }

            SettingsCategory.SMB_ADVANCED -> {
                stringResource(R.string.settings_smb_advanced_fold_summary)
            }

            else -> {
                null
            }
        }
    sectionHeader(
        title = stringResource(categoryTitleRes(category)),
        supportingText = supporting,
        modifier =
            Modifier.padding(
                start = 16.dp,
                top = 20.dp,
                end = 16.dp,
                bottom = 8.dp,
            ),
    )
}

@Composable
private fun essentialsCard(
    essentials: List<SettingsEssentialState>,
    onEssentialClick: (SettingsEssentialState) -> Unit,
) {
    smbsync2Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 4.dp),
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.settings_essentials_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.semantics { heading() },
            )
        }
        for (item in essentials) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable { onEssentialClick(item) }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = stringResource(essentialTitleRes(item.essential)),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.summary.isNotEmpty()) {
                        Text(
                            text = item.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            modifier = Modifier.padding(top = 2.dp),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    painter = painterResource(R.drawable.ms_arrow_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

private fun SettingsUiState.findRow(entry: SettingsEntry): SettingsRowState? =
    searchCategories.flatMap { it.rows }.firstOrNull { it.entry == entry }
        ?: categories.flatMap { it.rows }.firstOrNull { it.entry == entry }

@Composable
private fun settingsRow(
    row: SettingsRowState,
    listener: SettingsScreenListener,
    highlighted: Boolean = false,
    onOpenDialog: (SettingsEntry) -> Unit,
) {
    val presentation = SettingsUiStateMapper.presentationFor(row.entry)
    val summary =
        SettingsUiStateMapper.supportingText(row)
            ?: staticSummaryRes(row.entry)?.let { stringResource(it) }
    val rowAction: () -> Unit =
        when (presentation) {
            SettingsRowPresentation.TOGGLE -> {
                {
                    if (row.enabled) listener.onCheckboxChanged(row.entry, !row.checked)
                }
            }

            SettingsRowPresentation.CHOICE,
            SettingsRowPresentation.EDIT_VALUE,
            SettingsRowPresentation.DIRECTORY,
            -> {
                {
                    if (row.enabled) onOpenDialog(row.entry)
                }
            }

            SettingsRowPresentation.NAVIGATION -> {
                {
                    if (row.enabled) listener.onEntryClicked(row.entry)
                }
            }
        }
    val headlineColor =
        when {
            !row.enabled -> {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            }

            highlighted -> {
                MaterialTheme.colorScheme.primary
            }

            else -> {
                MaterialTheme.colorScheme.onSurface
            }
        }
    val supportingColor =
        if (row.enabled) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        }
    smbsync2ListItem(
        headline = stringResource(rowTitleRes(row.entry)),
        supporting = summary?.takeIf { it.isNotEmpty() },
        onClick = if (row.enabled) rowAction else null,
        enabled = row.enabled,
        headlineColor = headlineColor,
        supportingColor = supportingColor,
        headlineMaxLines = Int.MAX_VALUE,
        supportingMaxLines = Int.MAX_VALUE,
        trailingContent = {
            when (presentation) {
                SettingsRowPresentation.TOGGLE -> {
                    Switch(
                        checked = row.checked,
                        onCheckedChange = { checked ->
                            if (row.enabled) listener.onCheckboxChanged(row.entry, checked)
                        },
                        enabled = row.enabled,
                    )
                }

                SettingsRowPresentation.CHOICE,
                SettingsRowPresentation.EDIT_VALUE,
                SettingsRowPresentation.DIRECTORY,
                -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val trailing = row.trailingValue
                        if (!trailing.isNullOrEmpty()) {
                            Text(
                                text = trailing,
                                style = MaterialTheme.typography.bodyMedium,
                                color = supportingColor,
                                textAlign = TextAlign.End,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 132.dp),
                            )
                        }
                        Icon(
                            painter = painterResource(R.drawable.ms_arrow_right),
                            contentDescription = null,
                            tint = supportingColor,
                        )
                    }
                }

                SettingsRowPresentation.NAVIGATION -> {
                    Icon(
                        painter = painterResource(R.drawable.ms_arrow_right),
                        contentDescription = null,
                        tint = supportingColor,
                    )
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun listChoiceSheet(
    row: SettingsRowState,
    spec: SettingsListSpec,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val entries = remember(spec) { context.resources.getStringArray(spec.entriesRes).toList() }
    val values = remember(spec) { context.resources.getStringArray(spec.valuesRes).toList() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        ) {
            sectionHeader(
                title = stringResource(spec.dialogTitleRes),
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (index in entries.indices) {
                    val label = entries[index]
                    val value = values.getOrElse(index) { "" }
                    val selected = value == row.currentValue
                    val rowColor =
                        if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(rowColor)
                                .selectable(selected = selected, role = Role.RadioButton) { onSelect(value) }
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = null,
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun editValueDialog(
    row: SettingsRowState,
    numeric: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(row.entry, row.currentValue) { mutableStateOf(row.currentValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(rowTitleRes(row.entry))) },
        confirmButton = {
            TextButton(onClick = { onConfirm(value) }) {
                Text(text = stringResource(R.string.msgs_common_dialog_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.msgs_common_dialog_cancel))
            }
        },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                keyboardOptions =
                    if (numeric) {
                        KeyboardOptions(keyboardType = KeyboardType.Number)
                    } else {
                        KeyboardOptions.Default
                    },
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
}

@Composable
private fun directoryPickerDialog(
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val context = LocalContext.current
    val mountPointConfig =
        remember {
            val dirs = context.getExternalFilesDirs(null)
            if (dirs == null) {
                Pair(listOf("/mnt/sdcard"), false)
            } else {
                val result = ArrayList<String>()
                for (item in dirs) {
                    if (item == null) continue
                    val path = item.path.substring(0, item.path.indexOf("/Android/data/"))
                    val probe = File(path, "work_temp.tmp")
                    try {
                        probe.createNewFile()
                        if (probe.exists()) result.add(path)
                    } catch (e: java.io.IOException) {
                        e.printStackTrace()
                    } finally {
                        probe.delete()
                    }
                }
                if (result.isEmpty()) result.add("/mnt/sdcard")
                Pair(result, true)
            }
        }
    val mountPoints = mountPointConfig.first
    val mountEnabled = mountPointConfig.second
    val initialMount = mountPoints.firstOrNull { initialValue.startsWith(it) } ?: mountPoints.first()
    val initialRelative =
        if (initialValue.startsWith(initialMount)) {
            initialValue.removePrefix(initialMount)
        } else {
            initialValue
        }
    var selectedMount by remember { mutableStateOf(initialMount) }
    var pathText by remember { mutableStateOf(initialRelative) }
    var mountMenuExpanded by remember { mutableStateOf(false) }
    val normalizedPath =
        when {
            pathText.isEmpty() -> ""
            pathText.startsWith("/") -> pathText.trimEnd('/')
            else -> "/$pathText".trimEnd('/')
        }
    val dirs =
        remember(selectedMount, normalizedPath) {
            val current = File(selectedMount + normalizedPath)
            current
                .listFiles()
                ?.filter { it.isDirectory && it.canRead() }
                ?.sortedBy { it.name }
                ?: emptyList()
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.settings_mgt_dir_title)) },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedMount + pathText) }) {
                Text(text = stringResource(R.string.msgs_common_dialog_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.msgs_common_dialog_cancel))
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.msgs_file_select_edit_local_mount_point),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TextButton(
                        onClick = { mountMenuExpanded = true },
                        enabled = mountEnabled,
                    ) {
                        Text(text = selectedMount)
                    }
                    DropdownMenu(
                        expanded = mountMenuExpanded,
                        onDismissRequest = { mountMenuExpanded = false },
                    ) {
                        for (mount in mountPoints) {
                            DropdownMenuItem(
                                text = { Text(text = mount) },
                                onClick = {
                                    mountMenuExpanded = false
                                    selectedMount = mount
                                    pathText = "/"
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = pathText,
                    onValueChange = { pathText = it },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (normalizedPath.isNotEmpty()) {
                        val parentPath =
                            normalizedPath.substringBeforeLast('/', missingDelimiterValue = "").ifEmpty { "" }
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { pathText = parentPath.ifEmpty { "/" } }
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.msgs_file_select_edit_parent_directory),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    if (dirs.isEmpty()) {
                        Text(
                            text = stringResource(R.string.msgs_file_select_edit_dir_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                    } else {
                        for (dir in dirs) {
                            val childPath = normalizedPath + "/" + dir.name
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { pathText = childPath }
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = dir.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}
