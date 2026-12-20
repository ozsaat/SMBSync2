/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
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

import com.sentaroh.smbsync2.ui.main.MessageConsoleLabels;
import com.sentaroh.smbsync2.ui.main.MessageConsoleUiState;
import com.sentaroh.smbsync2.ui.main.MessageConsoleUiStateMapper;
import com.sentaroh.smbsync2.ui.main.MessageConsoleViewModel;
import com.sentaroh.smbsync2.ui.main.MessageFilter;
import com.sentaroh.smbsync2.ui.main.MessageFilterChipState;
import com.sentaroh.smbsync2.ui.main.MessageRowState;
import com.sentaroh.smbsync2.ui.main.MessageTone;
import com.sentaroh.smbsync2.ui.main.SelectionAction;
import com.sentaroh.smbsync2.ui.main.SelectionActionEntry;
import com.sentaroh.smbsync2.ui.main.SelectionBarState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/**
 * phase39a oracle for the message-console Compose mapper: the pure
 * formatting rules extracted from AdapterSyncMessage.getView must
 * preserve the visible composition for category/message/type tone,
 * field text, null handling and the action-bar visibility/labels.
 */
public class MessageConsoleUiStateMapperTest {
    private static MessageConsoleLabels labels() {
        return new MessageConsoleLabels(
                "Sync task started.", "Sync task ended successfully.", "Sync task cancelled.",
                "[File deleted]", "[Folder deleted]", "[File overwritten]",
                "[Move cancelled]", "[Copy cancelled]", "[Delete cancelled]",
                "[Archive cancelled]", "[Skipped]",
                "Disable auto-scroll", "Enable auto-scroll", "Clear message", "Close",
                "Message actions",
                "All", "Errors", "Info",
                "No messages", "Sync activity and notifications will appear here.",
                "No matching messages", "Try another filter to see more messages.",
                "Auto-scroll paused");
    }

    private static SyncMessageItem item(String cat, String msg, String type) {
        return new SyncMessageItem(cat, "2026/12/19", "12:34:56", "title",
                msg, "/path/file", type);
    }

    @Test
    public void headerTone_categoryAndMessageSuffix() {
        MessageConsoleLabels l = labels();
        assertEquals(MessageTone.WARNING,
                MessageConsoleUiStateMapper.formatHeaderTone(item("W", "warn", ""), l));
        assertEquals(MessageTone.ERROR,
                MessageConsoleUiStateMapper.formatHeaderTone(item("E", "err", ""), l));
        assertEquals(MessageTone.NORMAL,
                MessageConsoleUiStateMapper.formatHeaderTone(item("I", "plain", ""), l));
        assertEquals(MessageTone.SYNC_STARTED,
                MessageConsoleUiStateMapper.formatHeaderTone(
                        item("I", "prefix Sync task started.", ""), l));
        assertEquals(MessageTone.SYNC_SUCCESS,
                MessageConsoleUiStateMapper.formatHeaderTone(
                        item("I", "prefix Sync task ended successfully.", ""), l));
        assertEquals(MessageTone.SYNC_CANCEL,
                MessageConsoleUiStateMapper.formatHeaderTone(
                        item("I", "prefix Sync task cancelled.", ""), l));
    }

    @Test
    public void typeTone_typeOverridesAndCategoryFallback() {
        MessageConsoleLabels l = labels();
        assertEquals(MessageTone.FILE_DELETE,
                MessageConsoleUiStateMapper.formatTypeTone(item("I", "", "[File deleted]"), l));
        assertEquals(MessageTone.FILE_DELETE,
                MessageConsoleUiStateMapper.formatTypeTone(item("I", "", "[Folder deleted]"), l));
        assertEquals(MessageTone.FILE_REPLACE,
                MessageConsoleUiStateMapper.formatTypeTone(item("I", "", "[File overwritten]"), l));
        assertEquals(MessageTone.SYNC_CANCEL,
                MessageConsoleUiStateMapper.formatTypeTone(item("I", "", "[Move cancelled]"), l));
        assertEquals(MessageTone.SYNC_CANCEL,
                MessageConsoleUiStateMapper.formatTypeTone(item("I", "", "[Copy cancelled]"), l));
        assertEquals(MessageTone.SYNC_CANCEL,
                MessageConsoleUiStateMapper.formatTypeTone(item("I", "", "[Delete cancelled]"), l));
        assertEquals(MessageTone.SYNC_CANCEL,
                MessageConsoleUiStateMapper.formatTypeTone(item("I", "", "[Archive cancelled]"), l));
        assertEquals(MessageTone.SYNC_CANCEL,
                MessageConsoleUiStateMapper.formatTypeTone(item("I", "", "[Skipped]"), l));
        assertEquals(MessageTone.WARNING,
                MessageConsoleUiStateMapper.formatTypeTone(item("W", "", "other"), l));
        assertEquals(MessageTone.ERROR,
                MessageConsoleUiStateMapper.formatTypeTone(item("E", "", "other"), l));
        assertEquals(MessageTone.NORMAL,
                MessageConsoleUiStateMapper.formatTypeTone(item("I", "", "other"), l));
        assertEquals(MessageTone.NORMAL,
                MessageConsoleUiStateMapper.formatTypeTone(
                        item("I", "Sync task started.", ""), l));
    }

    @Test
    public void rows_formatAllFields() {
        SyncMessageItem m = new SyncMessageItem("I", "2026/12/19", "12:34:56", "My title",
                "body text", "/a/b", "[File deleted]");
        List<MessageRowState> rows = MessageConsoleUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(m)), labels());
        assertEquals(1, rows.size());
        MessageRowState row = rows.get(0);
        assertEquals(0, row.getIndex());
        assertEquals("2026/12/19", row.getDate());
        assertEquals("12:34:56", row.getTime());
        assertEquals("My title", row.getTitle());
        assertEquals("/a/b", row.getPath());
        assertEquals("[File deleted]", row.getType());
        assertEquals("body text", row.getMessage());
        assertEquals(MessageTone.NORMAL, row.getHeaderTone());
        assertEquals(MessageTone.FILE_DELETE, row.getTypeTone());
    }

    @Test
    public void rows_nullFieldsBecomeEmptyAndIndexIncrements() {
        SyncMessageItem a = new SyncMessageItem(null, null, null, null, null, null, null);
        SyncMessageItem b = new SyncMessageItem("W", "d", "t", "title", "msg", "p", "");
        List<MessageRowState> rows = MessageConsoleUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(a, b)), labels());
        assertEquals(2, rows.size());
        assertEquals(0, rows.get(0).getIndex());
        assertEquals("", rows.get(0).getDate());
        assertEquals("", rows.get(0).getTime());
        assertEquals("", rows.get(0).getTitle());
        assertEquals("", rows.get(0).getPath());
        assertEquals("", rows.get(0).getType());
        assertEquals("", rows.get(0).getMessage());
        assertEquals(MessageTone.NORMAL, rows.get(0).getHeaderTone());
        assertEquals(MessageTone.NORMAL, rows.get(0).getTypeTone());
        assertEquals(1, rows.get(1).getIndex());
        assertEquals(MessageTone.WARNING, rows.get(1).getHeaderTone());
        assertEquals(MessageTone.WARNING, rows.get(1).getTypeTone());
    }

    @Test
    public void actionBar_hiddenWhenNotRequestedOrEmpty() {
        MessageConsoleLabels l = labels();
        assertFalse(MessageConsoleUiStateMapper.buildActionBar(false, false, true, l).getActive());
        assertFalse(MessageConsoleUiStateMapper.buildActionBar(true, false, false, l).getActive());
        assertTrue(MessageConsoleUiStateMapper.buildActionBar(true, false, true, l).getActive());
    }

    @Test
    public void actionBar_actionsAndPinLabelFollowState() {
        MessageConsoleLabels l = labels();
        SelectionBarState unpinned = MessageConsoleUiStateMapper.buildActionBar(true, false, true, l);
        List<SelectionAction> ids = new ArrayList<>();
        for (SelectionActionEntry e : unpinned.getActions()) ids.add(e.getAction());
        assertEquals(Arrays.asList(SelectionAction.PIN, SelectionAction.CLEAR), ids);
        assertEquals("Disable auto-scroll", unpinned.getActions().get(0).getLabel());
        assertEquals("Clear message", unpinned.getActions().get(1).getLabel());
        assertEquals("Close", unpinned.getCloseLabel());
        assertEquals("Message actions", unpinned.getTitle());

        SelectionBarState pinned = MessageConsoleUiStateMapper.buildActionBar(true, true, true, l);
        assertEquals("Enable auto-scroll", pinned.getActions().get(0).getLabel());
        assertEquals("Clear message", pinned.getActions().get(1).getLabel());
    }

    @Test
    public void filters_selectByCategoryAndKeepOriginalIndexes() {
        SyncMessageItem info = item("I", "info", "");
        SyncMessageItem error = item("E", "error", "");
        SyncMessageItem warn = item("W", "warn", "");
        SyncMessageItem nullCat = new SyncMessageItem(null, "d", "t", "title", "null-cat", "p", "");
        SyncMessageItem unknownCat = new SyncMessageItem("D", "d", "t", "title", "unknown-cat", "p", "");
        List<SyncMessageItem> items = new ArrayList<>(Arrays.asList(info, error, warn, nullCat, unknownCat));

        List<MessageRowState> all = MessageConsoleUiStateMapper.buildRows(items, labels(), MessageFilter.ALL);
        assertEquals(5, all.size());
        assertEquals(0, all.get(0).getIndex());
        assertEquals(1, all.get(1).getIndex());
        assertEquals(4, all.get(4).getIndex());

        List<MessageRowState> errors = MessageConsoleUiStateMapper.buildRows(items, labels(), MessageFilter.ERRORS);
        assertEquals(2, errors.size());
        assertEquals(1, errors.get(0).getIndex());
        assertEquals("error", errors.get(0).getMessage());
        assertEquals(2, errors.get(1).getIndex());
        assertEquals("warn", errors.get(1).getMessage());

        List<MessageRowState> infos = MessageConsoleUiStateMapper.buildRows(items, labels(), MessageFilter.INFO);
        assertEquals(1, infos.size());
        assertEquals(0, infos.get(0).getIndex());
        assertEquals("info", infos.get(0).getMessage());

        assertTrue(MessageConsoleUiStateMapper.matchesFilter(warn, MessageFilter.ALL));
        assertTrue(MessageConsoleUiStateMapper.matchesFilter(warn, MessageFilter.ERRORS));
        assertFalse(MessageConsoleUiStateMapper.matchesFilter(warn, MessageFilter.INFO));
        assertFalse(MessageConsoleUiStateMapper.matchesFilter(nullCat, MessageFilter.ERRORS));
        assertFalse(MessageConsoleUiStateMapper.matchesFilter(unknownCat, MessageFilter.INFO));
    }

    @Test
    public void filterChips_labelsAndSelection() {
        MessageConsoleLabels l = labels();
        List<MessageFilterChipState> all = MessageConsoleUiStateMapper.buildFilterChips(MessageFilter.ALL, l);
        assertEquals(3, all.size());
        assertEquals(MessageFilter.ALL, all.get(0).getFilter());
        assertEquals("All", all.get(0).getLabel());
        assertEquals(MessageFilter.ERRORS, all.get(1).getFilter());
        assertEquals("Errors", all.get(1).getLabel());
        assertEquals(MessageFilter.INFO, all.get(2).getFilter());
        assertEquals("Info", all.get(2).getLabel());
        assertTrue(all.get(0).getSelected());
        assertFalse(all.get(1).getSelected());
        assertFalse(all.get(2).getSelected());

        List<MessageFilterChipState> errors = MessageConsoleUiStateMapper.buildFilterChips(MessageFilter.ERRORS, l);
        assertEquals(MessageFilter.ALL, errors.get(0).getFilter());
        assertFalse(errors.get(0).getSelected());
        assertEquals(MessageFilter.ERRORS, errors.get(1).getFilter());
        assertTrue(errors.get(1).getSelected());
        assertEquals(MessageFilter.INFO, errors.get(2).getFilter());
        assertFalse(errors.get(2).getSelected());

        List<MessageFilterChipState> infos = MessageConsoleUiStateMapper.buildFilterChips(MessageFilter.INFO, l);
        assertFalse(infos.get(0).getSelected());
        assertFalse(infos.get(1).getSelected());
        assertTrue(infos.get(2).getSelected());
    }

    @Test
    public void viewModel_publish_exposesState() {
        MessageConsoleViewModel vm = new MessageConsoleViewModel();
        assertTrue(vm.getUiState().getValue().getRows().isEmpty());
        MessageRowState row = MessageConsoleUiStateMapper.buildRows(
                new ArrayList<>(Arrays.asList(item("I", "x", ""))), labels()).get(0);
        MessageConsoleUiState state = new MessageConsoleUiState(
                new ArrayList<>(Arrays.asList(row)), true, new SelectionBarState());
        vm.publish(state);
        assertSame(state, vm.getUiState().getValue());
    }
}
