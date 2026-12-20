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
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.sentaroh.smbsync2.ui.main.HistoryLabels;
import com.sentaroh.smbsync2.ui.main.HistoryRowState;
import com.sentaroh.smbsync2.ui.main.HistorySectionState;
import com.sentaroh.smbsync2.ui.main.HistoryTone;
import com.sentaroh.smbsync2.ui.main.HistoryUiState;
import com.sentaroh.smbsync2.ui.main.HistoryUiStateMapper;
import com.sentaroh.smbsync2.ui.main.HistoryViewModel;
import com.sentaroh.smbsync2.ui.main.SelectionAction;
import com.sentaroh.smbsync2.ui.main.SelectionActionEntry;
import com.sentaroh.smbsync2.ui.main.SelectionBarState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/**
 * phase38c oracle for the history-tab Compose mapper: the pure formatting
 * rules extracted from AdapterSyncHistory.getView must preserve the
 * visible composition for status text/tone, mode label/tone, counts,
 * elapsed/transfer text, error tone and select-mode/checked propagation.
 */
public class HistoryUiStateMapperTest {
    private static HistoryLabels labels() {
        return new HistoryLabels(
                "Succeeded", "Error", "Canceled", "Warning",
                "Normal", "Test",
                "Copied:", "Deleted:", "Ignored:", "Retry:",
                "Mode:", "Elapsed time:", "Average transfer rate:",
                "Share", "Copy to clipboard", "Delete history item",
                "Select all", "Deselect all", "Close",
                "No history yet", "Completed sync results will appear here.",
                "Today", "Yesterday", "Unknown date");
    }

    private static SyncHistoryItem item(String name) {
        SyncHistoryItem h = new SyncHistoryItem();
        h.sync_prof = name;
        h.sync_date = "2026/12/19";
        h.sync_time = "12:34:56";
        h.sync_elapsed_time = "12.5";
        h.sync_transfer_speed = "1.5 MB/s";
        h.sync_req = "Manual";
        h.sync_status = SyncHistoryItem.SYNC_STATUS_SUCCESS;
        h.sync_test_mode = false;
        h.sync_result_no_of_copied = 5;
        h.sync_result_no_of_deleted = 2;
        h.sync_result_no_of_ignored = 3;
        h.sync_result_no_of_retry = 1;
        h.sync_error_text = "";
        return h;
    }

    @Test
    public void status_allFourPlusUnknownTextAndTone() {
        SyncHistoryItem h = item("p");
        h.sync_status = SyncHistoryItem.SYNC_STATUS_SUCCESS;
        assertEquals("Succeeded", HistoryUiStateMapper.formatStatusText(h, labels()));
        assertEquals(HistoryTone.NORMAL, HistoryUiStateMapper.formatStatusTone(h));

        h.sync_status = SyncHistoryItem.SYNC_STATUS_ERROR;
        assertEquals("Error", HistoryUiStateMapper.formatStatusText(h, labels()));
        assertEquals(HistoryTone.ERROR, HistoryUiStateMapper.formatStatusTone(h));

        h.sync_status = SyncHistoryItem.SYNC_STATUS_CANCEL;
        assertEquals("Canceled", HistoryUiStateMapper.formatStatusText(h, labels()));
        assertEquals(HistoryTone.WARNING, HistoryUiStateMapper.formatStatusTone(h));

        h.sync_status = SyncHistoryItem.SYNC_STATUS_WARNING;
        assertEquals("Warning", HistoryUiStateMapper.formatStatusText(h, labels()));
        assertEquals(HistoryTone.WARNING, HistoryUiStateMapper.formatStatusTone(h));

        h.sync_status = 99;
        assertEquals("", HistoryUiStateMapper.formatStatusText(h, labels()));
        assertEquals(HistoryTone.NORMAL, HistoryUiStateMapper.formatStatusTone(h));
    }

    @Test
    public void errorTone_errorAndWarningOnly() {
        SyncHistoryItem h = item("p");
        h.sync_status = SyncHistoryItem.SYNC_STATUS_ERROR;
        assertEquals(HistoryTone.ERROR, HistoryUiStateMapper.formatErrorTone(h));
        h.sync_status = SyncHistoryItem.SYNC_STATUS_WARNING;
        assertEquals(HistoryTone.WARNING, HistoryUiStateMapper.formatErrorTone(h));
        h.sync_status = SyncHistoryItem.SYNC_STATUS_SUCCESS;
        assertEquals(HistoryTone.NORMAL, HistoryUiStateMapper.formatErrorTone(h));
        h.sync_status = SyncHistoryItem.SYNC_STATUS_CANCEL;
        assertEquals(HistoryTone.NORMAL, HistoryUiStateMapper.formatErrorTone(h));
    }

    @Test
    public void mode_normalAndTest() {
        SyncHistoryItem h = item("p");
        h.sync_test_mode = false;
        assertEquals("Normal", HistoryUiStateMapper.formatModeText(h, labels()));
        assertEquals(HistoryTone.NORMAL, HistoryUiStateMapper.formatModeTone(h));
        h.sync_test_mode = true;
        assertEquals("Test", HistoryUiStateMapper.formatModeText(h, labels()));
        assertEquals(HistoryTone.WARNING, HistoryUiStateMapper.formatModeTone(h));
    }

    @Test
    public void rows_formatAllFields() {
        SyncHistoryItem h = item("Daily backup");
        List<HistoryRowState> rows = HistoryUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(h)), false, labels());
        assertEquals(1, rows.size());
        HistoryRowState row = rows.get(0);
        assertEquals(0, row.getIndex());
        assertFalse(row.getPlaceholder());
        assertEquals("  1)", row.getSeqText());
        assertEquals("2026/12/19", row.getDate());
        assertEquals("12:34:56", row.getTime());
        assertEquals("Daily backup", row.getProfile());
        assertEquals("Manual", row.getRequestor());
        assertEquals("Succeeded", row.getStatusText());
        assertEquals(HistoryTone.NORMAL, row.getStatusTone());
        assertEquals("Copied: 5, Deleted: 2, Ignored: 3, Retry: 1", row.getCountText());
        assertEquals("Mode:", row.getModeLabel());
        assertEquals("Normal", row.getModeText());
        assertEquals(HistoryTone.NORMAL, row.getModeTone());
        assertEquals("Elapsed time: 12.5", row.getElapsedText());
        assertEquals("Average transfer rate: 1.5 MB/s", row.getTransferSpeedText());
        assertEquals("", row.getErrorText());
        assertEquals(HistoryTone.NORMAL, row.getErrorTone());
        assertFalse(row.getSelectMode());
        assertFalse(row.getChecked());
    }

    @Test
    public void rows_testModeAndError() {
        SyncHistoryItem h = item("p");
        h.sync_test_mode = true;
        h.sync_status = SyncHistoryItem.SYNC_STATUS_ERROR;
        h.sync_error_text = "Connection lost";
        h.sync_result_no_of_copied = 0;
        h.sync_result_no_of_deleted = 0;
        h.sync_result_no_of_ignored = 0;
        h.sync_result_no_of_retry = 0;
        HistoryRowState row = HistoryUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(h)), true, labels()).get(0);
        assertEquals("Error", row.getStatusText());
        assertEquals(HistoryTone.ERROR, row.getStatusTone());
        assertEquals("Copied: 0, Deleted: 0, Ignored: 0, Retry: 0", row.getCountText());
        assertEquals("Test", row.getModeText());
        assertEquals(HistoryTone.WARNING, row.getModeTone());
        assertEquals("Connection lost", row.getErrorText());
        assertEquals(HistoryTone.ERROR, row.getErrorTone());
        assertTrue(row.getSelectMode());
        assertFalse(row.getChecked());
    }

    @Test
    public void rows_checkedAndCancelAndWarning() {
        SyncHistoryItem canceled = item("canceled");
        canceled.sync_status = SyncHistoryItem.SYNC_STATUS_CANCEL;
        canceled.isChecked = true;
        SyncHistoryItem warning = item("warning");
        warning.sync_status = SyncHistoryItem.SYNC_STATUS_WARNING;
        warning.sync_error_text = "Partial failure";
        List<HistoryRowState> rows = HistoryUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(canceled, warning)), true, labels());
        assertEquals("  1)", rows.get(0).getSeqText());
        assertEquals("Canceled", rows.get(0).getStatusText());
        assertEquals(HistoryTone.WARNING, rows.get(0).getStatusTone());
        assertEquals(HistoryTone.NORMAL, rows.get(0).getErrorTone());
        assertTrue(rows.get(0).getChecked());
        assertTrue(rows.get(0).getSelectMode());
        assertEquals("  2)", rows.get(1).getSeqText());
        assertEquals("Warning", rows.get(1).getStatusText());
        assertEquals(HistoryTone.WARNING, rows.get(1).getStatusTone());
        assertEquals(HistoryTone.WARNING, rows.get(1).getErrorTone());
        assertFalse(rows.get(1).getChecked());
    }

    @Test
    public void rows_placeholderAndNullFields() {
        SyncHistoryItem placeholder = new SyncHistoryItem();
        placeholder.isChecked = true;
        SyncHistoryItem h = item("p");
        h.sync_date = null;
        h.sync_time = null;
        h.sync_elapsed_time = null;
        h.sync_error_text = null;
        List<HistoryRowState> rows = HistoryUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(placeholder, h)), true, labels());
        assertEquals(0, rows.get(0).getIndex());
        assertTrue(rows.get(0).getPlaceholder());
        assertEquals("", rows.get(0).getSeqText());
        assertEquals("", rows.get(0).getProfile());
        assertFalse(rows.get(0).getSelectMode());
        assertFalse(rows.get(0).getChecked());

        assertEquals(1, rows.get(1).getIndex());
        assertFalse(rows.get(1).getPlaceholder());
        assertEquals("", rows.get(1).getDate());
        assertEquals("", rows.get(1).getTime());
        assertEquals("Elapsed time: null", rows.get(1).getElapsedText());
        assertEquals("", rows.get(1).getErrorText());
    }

    @Test
    public void rows_emptyInput_yieldsNoRows() {
        List<HistoryRowState> rows = HistoryUiStateMapper.buildRows(
                new ArrayList<SyncHistoryItem>(), false, labels());
        assertTrue(rows.isEmpty());
    }

    @Test
    public void sections_groupByDateWithTodayYesterdayAndRawDate() {
        SyncHistoryItem today = item("today-1");
        today.sync_date = "2026/12/20";
        SyncHistoryItem today2 = item("today-2");
        today2.sync_date = "2026/12/20";
        SyncHistoryItem yesterday = item("yesterday");
        yesterday.sync_date = "2026/12/19";
        SyncHistoryItem older = item("older");
        older.sync_date = "2026/12/17";
        SyncHistoryItem unknown = item("unknown");
        unknown.sync_date = null;

        List<HistoryRowState> rows = HistoryUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(today, today2, yesterday, older, unknown)), false, labels());
        List<HistorySectionState> sections = HistoryUiStateMapper.buildSections(
                rows, labels(), "2026/12/20", "2026/12/19");
        assertEquals(4, sections.size());
        assertEquals("2026/12/20", sections.get(0).getKey());
        assertEquals("Today", sections.get(0).getTitle());
        assertEquals(2, sections.get(0).getRows().size());
        assertEquals(0, sections.get(0).getRows().get(0).getIndex());
        assertEquals(1, sections.get(0).getRows().get(1).getIndex());
        assertEquals("2026/12/19", sections.get(1).getKey());
        assertEquals("Yesterday", sections.get(1).getTitle());
        assertEquals("2026/12/17", sections.get(2).getKey());
        assertEquals("2026/12/17", sections.get(2).getTitle());
        assertEquals("unknown", sections.get(3).getKey());
        assertEquals("Unknown date", sections.get(3).getTitle());
    }

    @Test
    public void sections_skipPlaceholders() {
        SyncHistoryItem placeholder = new SyncHistoryItem();
        SyncHistoryItem h = item("p");
        h.sync_date = null;
        List<HistoryRowState> rows = HistoryUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(placeholder, h)), false, labels());
        List<HistorySectionState> sections = HistoryUiStateMapper.buildSections(
                rows, labels(), "2026/12/20", "2026/12/19");
        assertEquals(1, sections.size());
        assertEquals("unknown", sections.get(0).getKey());
        assertEquals(1, sections.get(0).getRows().size());
        assertEquals(1, sections.get(0).getRows().get(0).getIndex());
        assertEquals("Unknown date",
                HistoryUiStateMapper.sectionTitleForDate("", labels(), "2026/12/20", "2026/12/19"));
    }

    @Test
    public void sections_emptyInput_yieldsNoSections() {
        List<HistorySectionState> sections = HistoryUiStateMapper.buildSections(
                new ArrayList<HistoryRowState>(), labels(), "2026/12/20", "2026/12/19");
        assertTrue(sections.isEmpty());
    }

    @Test
    public void viewModel_publish_exposesState() {
        HistoryViewModel vm = new HistoryViewModel();
        assertTrue(vm.getUiState().getValue().getRows().isEmpty());
        HistoryRowState row = HistoryUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(item("p"))), false, labels()).get(0);
        HistoryUiState state = new HistoryUiState(new ArrayList<>(Arrays.asList(row)), new SelectionBarState());
        vm.publish(state);
        assertSame(state, vm.getUiState().getValue());
    }

    @Test
    public void selection_actionsFollowSelectionCount() {
        SelectionBarState none = HistoryUiStateMapper.buildSelection(true, 0, 3, labels());
        assertTrue(none.getActive());
        List<SelectionAction> noneIds = new ArrayList<>();
        for (SelectionActionEntry e : none.getActions()) noneIds.add(e.getAction());
        assertEquals(Arrays.asList(SelectionAction.SELECT_ALL), noneIds);

        SelectionBarState some = HistoryUiStateMapper.buildSelection(true, 1, 3, labels());
        List<SelectionAction> someIds = new ArrayList<>();
        for (SelectionActionEntry e : some.getActions()) someIds.add(e.getAction());
        assertEquals(Arrays.asList(
                SelectionAction.SHARE,
                SelectionAction.COPY,
                SelectionAction.DELETE,
                SelectionAction.SELECT_ALL,
                SelectionAction.UNSELECT_ALL), someIds);
        assertEquals("1/3", some.getTitle());
        assertEquals("Close", some.getCloseLabel());
    }

    @Test
    public void selection_inactiveWhenCheckboxHidden() {
        assertFalse(HistoryUiStateMapper.buildSelection(false, 1, 3, labels()).getActive());
    }
}
