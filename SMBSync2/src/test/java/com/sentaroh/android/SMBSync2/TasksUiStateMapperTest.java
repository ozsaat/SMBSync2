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

package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.sentaroh.android.Utilities.SafManager;
import com.sentaroh.smbsync2.ui.main.TaskFolderDisplay;
import com.sentaroh.smbsync2.ui.main.TaskFolderRoots;
import com.sentaroh.smbsync2.ui.main.TaskRowState;
import com.sentaroh.smbsync2.ui.main.TaskRowTextProvider;
import com.sentaroh.smbsync2.ui.main.TaskStatusDisplay;
import com.sentaroh.smbsync2.ui.main.TaskStatusTone;
import com.sentaroh.smbsync2.ui.main.TasksLabels;
import com.sentaroh.smbsync2.ui.main.TasksOnboardingState;
import com.sentaroh.smbsync2.ui.main.ListScrollController;
import com.sentaroh.smbsync2.ui.main.ListScrollRequest;
import com.sentaroh.smbsync2.ui.main.TasksUiState;
import com.sentaroh.smbsync2.ui.main.TasksUiStateMapper;
import com.sentaroh.smbsync2.ui.main.SelectionAction;
import com.sentaroh.smbsync2.ui.main.SelectionActionEntry;
import com.sentaroh.smbsync2.ui.main.SelectionBarState;
import com.sentaroh.smbsync2.ui.main.TasksSnackbar;
import com.sentaroh.smbsync2.ui.main.TasksSummary;
import com.sentaroh.smbsync2.ui.main.TasksViewModel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/**
 * phase38b oracle for the tasks-tab Compose mapper: the pure formatting
 * rules extracted from AdapterSyncTask.getView must stay byte-identical
 * for active labels, sync types, status text, master/target path+icon
 * resolution (all storage families, unknown-roots disabling), name/wifi
 * error precedence and select-mode sync-button visibility.
 */
public class TasksUiStateMapperTest {
    private static TasksLabels labels() {
        return new TasksLabels(
                "AUTO", "MANUAL", "TEST",
                "Running", "Success", "Error", "Cancel", "Warning",
                "MIRR", "COPY", "MOVE", "SYNC", "ARCH",
                "Unsupported", "Start sync task (%s)",
                "Use the menu to create a new sync task.",
                "Set auto", "Set manual", "Copy task", "Rename task", "Delete task",
                "Move up", "Move down", "Select all tasks", "Deselect all tasks",
                "Close", "Undo", "%s task(s) deleted",
                "Idle", "No task", "Create sync task", "Sync", "Edit Sync Task", "Select task",
                "Last sync :", "Tasks",
                "Get started", "Sync files.", "1. One\n2. Two\n3. Three", "Storage note", "Help");
    }

    private static TaskFolderRoots roots(String sdcard, String usb) {
        return new TaskFolderRoots(sdcard, usb);
    }

    private static TaskFolderRoots knownRoots() {
        return roots("/storage/0000-0000", "/storage/1111-2222");
    }

    private static SyncTaskItem item(String name) {
        SyncTaskItem sti = new SyncTaskItem();
        sti.setSyncTaskName(name);
        return sti;
    }

    private static TaskRowTextProvider noError() {
        return new TaskRowTextProvider() {
            @Override
            public String nameError(SyncTaskItem item) {
                return "";
            }
        };
    }

    @Test
    public void message_priorityEmptyListThenNone() {
        assertEquals(
                "Use the menu to create a new sync task.",
                TasksUiStateMapper.buildMessage(0, labels()));
        assertNull(TasksUiStateMapper.buildMessage(1, labels()));
    }

    @Test
    public void onboarding_onlyWhenTaskListEmptyAndStepsSplit() {
        TasksOnboardingState onboarding = TasksUiStateMapper.buildOnboarding(0, labels());
        assertTrue(onboarding != null);
        assertEquals("Get started", onboarding.getTitle());
        assertEquals("Sync files.", onboarding.getBody());
        assertEquals(Arrays.asList("1. One", "2. Two", "3. Three"), onboarding.getSteps());
        assertEquals("Storage note", onboarding.getPermissionNote());
        assertEquals("Help", onboarding.getHelpLabel());
        assertNull(TasksUiStateMapper.buildOnboarding(1, labels()));
    }

    @Test
    public void activeLabel_testModeWinsOverAutoAndManual() {
        SyncTaskItem sti = item("t");
        sti.setSyncTaskAuto(false);
        assertEquals("MANUAL", TasksUiStateMapper.formatActiveLabel(sti, labels()));
        sti.setSyncTaskAuto(true);
        assertEquals("AUTO", TasksUiStateMapper.formatActiveLabel(sti, labels()));
        sti.setSyncTestMode(true);
        assertEquals("TEST", TasksUiStateMapper.formatActiveLabel(sti, labels()));
    }

    @Test
    public void syncType_allFivePlusUnknown() {
        SyncTaskItem sti = item("t");
        sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_MIRROR);
        assertEquals("MIRR", TasksUiStateMapper.formatSyncType(sti, labels()));
        sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_COPY);
        assertEquals("COPY", TasksUiStateMapper.formatSyncType(sti, labels()));
        sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_MOVE);
        assertEquals("MOVE", TasksUiStateMapper.formatSyncType(sti, labels()));
        sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_SYNC);
        assertEquals("SYNC", TasksUiStateMapper.formatSyncType(sti, labels()));
        sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE);
        assertEquals("ARCH", TasksUiStateMapper.formatSyncType(sti, labels()));
        sti.setSyncTaskType("?");
        assertEquals("ERR", TasksUiStateMapper.formatSyncType(sti, labels()));
    }

    @Test
    public void status_runningThenEachResultThenEmpty() {
        SyncTaskItem sti = item("t");
        sti.setSyncTaskRunning(true);
        sti.setLastSyncResult(SyncTaskItem.SYNC_STATUS_ERROR);
        assertEquals("Running", TasksUiStateMapper.formatStatus(sti, labels()));
        sti.setSyncTaskRunning(false);
        sti.setLastSyncResult(SyncTaskItem.SYNC_STATUS_SUCCESS);
        assertEquals("Success", TasksUiStateMapper.formatStatus(sti, labels()));
        sti.setLastSyncResult(SyncTaskItem.SYNC_STATUS_CANCEL);
        assertEquals("Cancel", TasksUiStateMapper.formatStatus(sti, labels()));
        sti.setLastSyncResult(SyncTaskItem.SYNC_STATUS_ERROR);
        assertEquals("Error", TasksUiStateMapper.formatStatus(sti, labels()));
        sti.setLastSyncResult(SyncTaskItem.SYNC_STATUS_WARNING);
        assertEquals("Warning", TasksUiStateMapper.formatStatus(sti, labels()));
        sti.setLastSyncResult(99);
        assertEquals("", TasksUiStateMapper.formatStatus(sti, labels()));
    }

    @Test
    public void masterDisplay_internalWithAndWithoutLeadingSlash() {
        SyncTaskItem sti = item("t");
        sti.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL);
        sti.setMasterLocalMountPoint("/storage/emulated/0");
        sti.setMasterDirectoryName("/sub/dir");
        TaskFolderDisplay d = TasksUiStateMapper.formatMasterDisplay(sti, knownRoots());
        assertEquals("/storage/emulated/0/sub/dir", d.getPath());
        assertEquals(R.drawable.ms_smartphone, d.getIconRes());
        assertFalse(d.getDisabled());

        sti.setMasterDirectoryName("");
        TaskFolderDisplay d2 = TasksUiStateMapper.formatMasterDisplay(sti, knownRoots());
        assertEquals("/storage/emulated/0", d2.getPath());
        assertFalse(d2.getDisabled());
    }

    @Test
    public void masterDisplay_sdcardKnownAndUnknownRoot() {
        SyncTaskItem sti = item("t");
        sti.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD);
        sti.setMasterDirectoryName("/pics");
        TaskFolderDisplay d = TasksUiStateMapper.formatMasterDisplay(sti, knownRoots());
        assertEquals("/storage/0000-0000/pics", d.getPath());
        assertEquals(R.drawable.ms_sd_card, d.getIconRes());
        assertFalse(d.getDisabled());

        TaskFolderDisplay unk = TasksUiStateMapper.formatMasterDisplay(
                sti, roots(SafManager.UNKNOWN_SDCARD_DIRECTORY, "/storage/1111-2222"));
        assertEquals("/sdcard_unknown/pics", unk.getPath());
        assertEquals(R.drawable.ms_block, unk.getIconRes());
        assertTrue(unk.getDisabled());
    }

    @Test
    public void masterDisplay_usbKnownAndUnknownRoot() {
        SyncTaskItem sti = item("t");
        sti.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_USB);
        sti.setMasterDirectoryName("data");
        TaskFolderDisplay d = TasksUiStateMapper.formatMasterDisplay(sti, knownRoots());
        assertEquals("/storage/1111-2222/data", d.getPath());
        assertEquals(R.drawable.ms_usb, d.getIconRes());
        assertFalse(d.getDisabled());

        TaskFolderDisplay unk = TasksUiStateMapper.formatMasterDisplay(
                sti, roots("/storage/0000-0000", SafManager.UNKNOWN_USB_DIRECTORY));
        assertEquals("/unknown_usb/data", unk.getPath());
        assertEquals(R.drawable.ms_block, unk.getIconRes());
        assertTrue(unk.getDisabled());
    }

    @Test
    public void masterDisplay_smbPrefersAddrFallsBackToHostName() {
        SyncTaskItem sti = item("t");
        sti.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SMB);
        sti.setMasterSmbShareName("share");
        sti.setMasterSmbAddr("192.168.1.10");
        sti.setMasterDirectoryName("/dir");
        TaskFolderDisplay d = TasksUiStateMapper.formatMasterDisplay(sti, knownRoots());
        assertEquals("smb://192.168.1.10/share/dir", d.getPath());
        assertEquals(R.drawable.ms_dns, d.getIconRes());
        assertFalse(d.getDisabled());

        sti.setMasterSmbAddr("");
        sti.setMasterSmbHostName("nas.local");
        sti.setMasterDirectoryName("");
        TaskFolderDisplay d2 = TasksUiStateMapper.formatMasterDisplay(sti, knownRoots());
        assertEquals("smb://nas.local/share", d2.getPath());
        assertFalse(d2.getDisabled());
    }

    @Test
    public void masterDisplay_unknownTypeFallsBackToEmptyDns() {
        SyncTaskItem sti = item("t");
        sti.setMasterFolderType("???");
        TaskFolderDisplay d = TasksUiStateMapper.formatMasterDisplay(sti, knownRoots());
        assertEquals("", d.getPath());
        assertEquals(R.drawable.ms_dns, d.getIconRes());
        assertFalse(d.getDisabled());
    }

    @Test
    public void targetDisplay_zipExternalSdcardMissingDisables() {
        SyncTaskItem sti = item("t");
        sti.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_ZIP);
        sti.setTargetLocalMountPoint("/storage/emulated/0");
        sti.setTargetZipOutputFileName("/out.zip");
        TaskFolderDisplay d = TasksUiStateMapper.formatTargetDisplay(sti, knownRoots());
        assertEquals("/storage/emulated/0/out.zip", d.getPath());
        assertEquals(R.drawable.ms_archive, d.getIconRes());
        assertFalse(d.getDisabled());

        sti.setTargetZipUseExternalSdcard(true);
        TaskFolderDisplay unk = TasksUiStateMapper.formatTargetDisplay(
                sti, roots(SafManager.UNKNOWN_SDCARD_DIRECTORY, "/storage/1111-2222"));
        assertEquals("/storage/emulated/0/out.zip", unk.getPath());
        assertEquals(R.drawable.ms_block, unk.getIconRes());
        assertTrue(unk.getDisabled());

        TaskFolderDisplay known = TasksUiStateMapper.formatTargetDisplay(sti, knownRoots());
        assertEquals(R.drawable.ms_archive, known.getIconRes());
        assertFalse(known.getDisabled());
    }

    @Test
    public void targetDisplay_internalSdUsbSmbAndUnknown() {
        SyncTaskItem sti = item("t");
        sti.setTargetLocalMountPoint("/mnt/int");
        sti.setTargetDirectoryName("/x");
        sti.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL);
        assertEquals("/mnt/int/x", TasksUiStateMapper.formatTargetDisplay(sti, knownRoots()).getPath());

        sti.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD);
        TaskFolderDisplay sd = TasksUiStateMapper.formatTargetDisplay(sti, knownRoots());
        assertEquals("/storage/0000-0000/x", sd.getPath());
        assertEquals(R.drawable.ms_sd_card, sd.getIconRes());

        sti.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_USB);
        TaskFolderDisplay usb = TasksUiStateMapper.formatTargetDisplay(sti, knownRoots());
        assertEquals("/storage/1111-2222/x", usb.getPath());
        assertEquals(R.drawable.ms_usb, usb.getIconRes());

        sti.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SMB);
        sti.setTargetSmbAddr("10.0.0.1");
        sti.setTargetSmbHostname("host");
        sti.setTargetSmbShareName("shr");
        sti.setTargetDirectoryName("");
        TaskFolderDisplay smb = TasksUiStateMapper.formatTargetDisplay(sti, knownRoots());
        assertEquals("smb://10.0.0.1/shr", smb.getPath());
        assertEquals(R.drawable.ms_dns, smb.getIconRes());

        sti.setTargetSmbAddr("");
        TaskFolderDisplay smbHost = TasksUiStateMapper.formatTargetDisplay(sti, knownRoots());
        assertEquals("smb://host/shr", smbHost.getPath());
        assertEquals(R.drawable.ms_dns, smbHost.getIconRes());

        sti.setTargetFolderType("???");
        TaskFolderDisplay unk = TasksUiStateMapper.formatTargetDisplay(sti, knownRoots());
        assertEquals("", unk.getPath());
        assertEquals(R.drawable.ms_dns, unk.getIconRes());
    }

    @Test
    public void rows_errorPrecedence_nameThenWifiThenLastSyncThenEmpty() {
        SyncTaskItem nameErr = item("nameerr");
        nameErr.setLastSyncTime("2026/01/01");
        nameErr.setSyncTaskWifiOptionError(true);
        SyncTaskItem wifiErr = item("wifierr");
        wifiErr.setSyncTaskWifiOptionError(true);
        wifiErr.setLastSyncTime("2026/01/01");
        SyncTaskItem last = item("last");
        last.setLastSyncTime("2026/01/01");
        last.setLastSyncResult(SyncTaskItem.SYNC_STATUS_ERROR);
        SyncTaskItem none = item("none");

        TaskRowTextProvider provider = new TaskRowTextProvider() {
            @Override
            public String nameError(SyncTaskItem item) {
                return item.getSyncTaskName().equals("nameerr") ? "bad name" : "";
            }
        };

        List<SyncTaskItem> list = new ArrayList<>(Arrays.asList(nameErr, wifiErr, last, none));
        List<TaskRowState> rows =
                TasksUiStateMapper.buildRows(list, false, labels(), provider, knownRoots());
        assertEquals(4, rows.size());

        assertEquals("bad name", rows.get(0).getResultText());
        assertTrue(rows.get(0).getResultWarning());
        assertFalse(rows.get(0).getSyncButtonVisible());

        assertEquals("Unsupported", rows.get(1).getResultText());
        assertTrue(rows.get(1).getResultWarning());
        assertFalse(rows.get(1).getSyncButtonVisible());

        assertEquals("2026/01/01 - Error", rows.get(2).getResultText());
        assertFalse(rows.get(2).getResultWarning());
        assertTrue(rows.get(2).getSyncButtonVisible());

        assertEquals("", rows.get(3).getResultText());
        assertFalse(rows.get(3).getResultWarning());
        assertTrue(rows.get(3).getSyncButtonVisible());
    }

    @Test
    public void rows_indexAndFieldsAndSelectModeHidesSyncButton() {
        SyncTaskItem first = item("first");
        first.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_MOVE);
        first.setSyncTaskAuto(false);
        first.setSyncTaskRunning(true);
        first.setSyncTestMode(true);
        first.setChecked(true);
        first.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL);
        first.setMasterLocalMountPoint("/mnt/m");
        first.setMasterDirectoryName("/sub");
        first.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_USB);
        first.setTargetDirectoryName("/t");
        SyncTaskItem second = item("second");
        second.setSyncTaskNameError(true);

        List<TaskRowState> rows = TasksUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(first, second)), false, labels(), noError(), knownRoots());
        assertEquals(0, rows.get(0).getIndex());
        assertEquals("  1)", rows.get(0).getSeqText());
        assertEquals("first", rows.get(0).getName());
        assertEquals("TEST", rows.get(0).getActiveLabel());
        assertEquals("MOVE", rows.get(0).getSyncTypeLabel());
        assertTrue(rows.get(0).getRunning());
        assertTrue(rows.get(0).getTestMode());
        assertTrue(rows.get(0).getChecked());
        assertFalse(rows.get(0).getSelectMode());
        assertTrue(rows.get(0).getSyncButtonVisible());
        assertEquals("Start sync task (first)", rows.get(0).getSyncHint());
        assertEquals("/mnt/m/sub", rows.get(0).getMasterPath());
        assertEquals(R.drawable.ms_smartphone, rows.get(0).getMasterIconRes());
        assertEquals("/storage/1111-2222/t", rows.get(0).getTargetPath());
        assertEquals(R.drawable.ms_usb, rows.get(0).getTargetIconRes());
        assertFalse(rows.get(0).getError());

        assertEquals(1, rows.get(1).getIndex());
        assertEquals("  2)", rows.get(1).getSeqText());
        assertTrue(rows.get(1).getError());
        assertFalse(rows.get(1).getSyncButtonVisible());

        List<TaskRowState> select = TasksUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(first, second)), true, labels(), noError(), knownRoots());
        assertTrue(select.get(0).getSelectMode());
        assertTrue(select.get(0).getChecked());
        assertFalse(select.get(0).getSyncButtonVisible());
    }

    @Test
    public void rows_disabledMasterOrTargetHidesSyncButton() {
        TaskFolderRoots unknownSd = roots(SafManager.UNKNOWN_SDCARD_DIRECTORY, "/storage/1111-2222");
        TaskFolderRoots unknownUsb = roots("/storage/0000-0000", SafManager.UNKNOWN_USB_DIRECTORY);

        SyncTaskItem sdMaster = item("sd-master");
        sdMaster.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD);
        assertDisabledNoError(sdMaster, unknownSd);

        SyncTaskItem usbMaster = item("usb-master");
        usbMaster.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_USB);
        assertDisabledNoError(usbMaster, unknownUsb);

        SyncTaskItem sdTarget = item("sd-target");
        sdTarget.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD);
        assertDisabledNoError(sdTarget, unknownSd);

        SyncTaskItem usbTarget = item("usb-target");
        usbTarget.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_USB);
        assertDisabledNoError(usbTarget, unknownUsb);
    }

    private static void assertDisabledNoError(SyncTaskItem sti, TaskFolderRoots roots) {
        List<TaskRowState> rows = TasksUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(sti)), false, labels(), noError(), roots);
        assertFalse(rows.get(0).getSyncButtonVisible());
        assertFalse(rows.get(0).getError());
    }

    @Test
    public void rows_emptyInput_yieldsNoRows() {
        List<TaskRowState> rows = TasksUiStateMapper.buildRows(
                new ArrayList<SyncTaskItem>(), false, labels(), noError(), knownRoots());
        assertTrue(rows.isEmpty());
    }

    @Test
    public void viewModel_publish_exposesState() {
        TasksViewModel vm = new TasksViewModel();
        assertTrue(vm.getUiState().getValue().getRows().isEmpty());
        TasksUiState state = new TasksUiState(
                new ArrayList<TaskRowState>(), "empty", new SelectionBarState(),
                new TasksSummary(2, 1, 1));
        vm.publish(state);
        assertSame(state, vm.getUiState().getValue());
        assertEquals(2, state.getSummary().getTotalCount());
        assertEquals(1, state.getSummary().getAutoCount());
        assertEquals(1, state.getSummary().getRunningCount());
        TasksUiState defaults = new TasksUiState(new ArrayList<TaskRowState>(), null, new SelectionBarState());
        assertEquals(0, defaults.getSummary().getTotalCount());
    }

    @Test
    public void scrollController_requestsAndVisibility() {
        ListScrollController sc = new ListScrollController();
        assertEquals(0, sc.getFirstVisibleIndex());
        assertEquals(0, sc.getFirstVisibleScrollOffset());
        assertEquals(0, sc.getScrollRequest().getValue().getId());

        sc.requestScrollTo(3, 12);
        ListScrollRequest r1 = sc.getScrollRequest().getValue();
        assertEquals(1, r1.getId());
        assertEquals(3, r1.getPosition());
        assertEquals(12, r1.getOffset());
        assertFalse(r1.getSmooth());

        sc.smoothScrollTo(7);
        ListScrollRequest r2 = sc.getScrollRequest().getValue();
        assertEquals(2, r2.getId());
        assertEquals(7, r2.getPosition());
        assertEquals(0, r2.getOffset());
        assertTrue(r2.getSmooth());

        sc.requestScrollTo(-1, 5);
        assertEquals(2, sc.getScrollRequest().getValue().getId());
        sc.smoothScrollTo(-1);
        assertEquals(2, sc.getScrollRequest().getValue().getId());

        sc.updateVisible(4, 33);
        assertEquals(4, sc.getFirstVisibleIndex());
        assertEquals(33, sc.getFirstVisibleScrollOffset());
    }

    @Test
    public void selection_singleSelectionShowsMoveAndCopy() {
        SelectionBarState sel = TasksUiStateMapper.buildSelection(
                true, 1, 3, false, true, false, labels());
        assertTrue(sel.getActive());
        List<SelectionAction> ids = new ArrayList<>();
        for (SelectionActionEntry e : sel.getActions()) ids.add(e.getAction());
        assertEquals(Arrays.asList(
                SelectionAction.ACTIVATE,
                SelectionAction.COPY,
                SelectionAction.RENAME,
                SelectionAction.DELETE,
                SelectionAction.MOVE_UP,
                SelectionAction.MOVE_DOWN,
                SelectionAction.SELECT_ALL,
                SelectionAction.UNSELECT_ALL), ids);
    }

    @Test
    public void selection_testModeHidesActivateAndInactivate() {
        SelectionBarState sel = TasksUiStateMapper.buildSelection(
                true, 2, 4, true, true, true, labels());
        List<SelectionAction> ids = new ArrayList<>();
        for (SelectionActionEntry e : sel.getActions()) ids.add(e.getAction());
        assertFalse(ids.contains(SelectionAction.ACTIVATE));
        assertFalse(ids.contains(SelectionAction.INACTIVATE));
        assertTrue(ids.contains(SelectionAction.DELETE));
    }

    @Test
    public void viewModel_snackbarLifecycle() {
        TasksViewModel vm = new TasksViewModel();
        assertNull(vm.getSnackbar().getValue());
        vm.showSnackbar(new TasksSnackbar(7, "2 task(s) deleted", "Undo"));
        assertEquals(7, vm.getSnackbar().getValue().getId());
        vm.clearSnackbar(8);
        assertEquals(7, vm.getSnackbar().getValue().getId());
        vm.clearSnackbar(7);
        assertNull(vm.getSnackbar().getValue());
    }

    @Test
    public void typeIcon_mapsAllSyncTypes() {
        SyncTaskItem sti = item("t");
        sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_MIRROR);
        assertEquals(R.drawable.ms_sync, TasksUiStateMapper.formatTypeIcon(sti));
        sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_COPY);
        assertEquals(R.drawable.ms_folder, TasksUiStateMapper.formatTypeIcon(sti));
        sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_MOVE);
        assertEquals(R.drawable.ms_arrow_right, TasksUiStateMapper.formatTypeIcon(sti));
        sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_SYNC);
        assertEquals(R.drawable.ms_rotate_right, TasksUiStateMapper.formatTypeIcon(sti));
        sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE);
        assertEquals(R.drawable.ms_archive, TasksUiStateMapper.formatTypeIcon(sti));
        sti.setSyncTaskType("?");
        assertEquals(R.drawable.ms_sync, TasksUiStateMapper.formatTypeIcon(sti));
    }

    @Test
    public void activeTone_testWinsAutoThenManual() {
        SyncTaskItem sti = item("t");
        sti.setSyncTaskAuto(false);
        assertEquals(TaskStatusTone.IDLE, TasksUiStateMapper.formatActiveTone(sti));
        sti.setSyncTaskAuto(true);
        assertEquals(TaskStatusTone.INFO, TasksUiStateMapper.formatActiveTone(sti));
        sti.setSyncTestMode(true);
        assertEquals(TaskStatusTone.WARNING, TasksUiStateMapper.formatActiveTone(sti));
    }

    @Test
    public void statusPill_runningErrorIdleAndResultMapping() {
        SyncTaskItem sti = item("t");
        sti.setLastSyncResult(SyncTaskItem.SYNC_STATUS_SUCCESS);
        TaskStatusDisplay d = TasksUiStateMapper.formatStatusPill(sti, labels(), false);
        assertEquals("Idle", d.getLabel());
        assertEquals(TaskStatusTone.IDLE, d.getTone());

        sti.setLastSyncTime("2026/01/01");
        sti.setLastSyncResult(SyncTaskItem.SYNC_STATUS_SUCCESS);
        d = TasksUiStateMapper.formatStatusPill(sti, labels(), false);
        assertEquals("Success", d.getLabel());
        assertEquals(TaskStatusTone.SUCCESS, d.getTone());

        sti.setLastSyncResult(SyncTaskItem.SYNC_STATUS_CANCEL);
        d = TasksUiStateMapper.formatStatusPill(sti, labels(), false);
        assertEquals("Cancel", d.getLabel());
        assertEquals(TaskStatusTone.IDLE, d.getTone());

        sti.setLastSyncResult(SyncTaskItem.SYNC_STATUS_ERROR);
        d = TasksUiStateMapper.formatStatusPill(sti, labels(), false);
        assertEquals("Error", d.getLabel());
        assertEquals(TaskStatusTone.ERROR, d.getTone());

        sti.setLastSyncResult(SyncTaskItem.SYNC_STATUS_WARNING);
        d = TasksUiStateMapper.formatStatusPill(sti, labels(), false);
        assertEquals("Warning", d.getLabel());
        assertEquals(TaskStatusTone.WARNING, d.getTone());

        sti.setLastSyncResult(99);
        d = TasksUiStateMapper.formatStatusPill(sti, labels(), false);
        assertEquals("Idle", d.getLabel());
        assertEquals(TaskStatusTone.IDLE, d.getTone());

        sti.setLastSyncResult(SyncTaskItem.SYNC_STATUS_SUCCESS);
        d = TasksUiStateMapper.formatStatusPill(sti, labels(), true);
        assertEquals("Error", d.getLabel());
        assertEquals(TaskStatusTone.ERROR, d.getTone());

        sti.setSyncTaskNameError(true);
        d = TasksUiStateMapper.formatStatusPill(sti, labels(), false);
        assertEquals("Error", d.getLabel());
        assertEquals(TaskStatusTone.ERROR, d.getTone());

        sti.setSyncTaskRunning(true);
        d = TasksUiStateMapper.formatStatusPill(sti, labels(), true);
        assertEquals("Running", d.getLabel());
        assertEquals(TaskStatusTone.RUNNING, d.getTone());
    }

    @Test
    public void summary_countsTotalAutoAndRunningExcludingTestMode() {
        SyncTaskItem auto = item("auto");
        auto.setSyncTaskAuto(true);
        SyncTaskItem autoRunning = item("running");
        autoRunning.setSyncTaskAuto(true);
        autoRunning.setSyncTaskRunning(true);
        SyncTaskItem manual = item("manual");
        manual.setSyncTaskAuto(false);
        SyncTaskItem test = item("test");
        test.setSyncTaskAuto(true);
        test.setSyncTestMode(true);
        test.setSyncTaskRunning(true);
        TasksSummary summary = TasksUiStateMapper.buildSummary(
                new ArrayList<>(Arrays.asList(auto, autoRunning, manual, test)));
        assertEquals(4, summary.getTotalCount());
        assertEquals(2, summary.getAutoCount());
        assertEquals(2, summary.getRunningCount());
    }

    @Test
    public void rows_dashboardFields_populatedFromItem() {
        SyncTaskItem sti = item("dash");
        sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE);
        sti.setSyncTaskAuto(true);
        sti.setLastSyncTime("2026/02/03");
        sti.setLastSyncResult(SyncTaskItem.SYNC_STATUS_WARNING);
        List<TaskRowState> rows = TasksUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(sti)), false, labels(), noError(), knownRoots());
        TaskRowState row = rows.get(0);
        assertEquals(R.drawable.ms_archive, row.getTypeIconRes());
        assertEquals("Warning", row.getStatusLabel());
        assertEquals(TaskStatusTone.WARNING, row.getStatusTone());
        assertEquals("2026/02/03", row.getLastSyncText());
        assertEquals(TaskStatusTone.INFO, row.getActiveTone());
    }

    @Test
    public void rows_nameError_marksWarningAndErrorTone() {
        SyncTaskItem sti = item("bad");
        sti.setSyncTaskNameError(true);
        TaskRowTextProvider provider = new TaskRowTextProvider() {
            @Override
            public String nameError(SyncTaskItem item) {
                return "Bad name";
            }
        };
        List<TaskRowState> rows = TasksUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(sti)), false, labels(), provider, knownRoots());
        TaskRowState row = rows.get(0);
        assertTrue(row.getResultWarning());
        assertEquals("Bad name", row.getResultText());
        assertEquals("Error", row.getStatusLabel());
        assertEquals(TaskStatusTone.ERROR, row.getStatusTone());
        assertFalse(row.getSyncButtonVisible());
    }
}
