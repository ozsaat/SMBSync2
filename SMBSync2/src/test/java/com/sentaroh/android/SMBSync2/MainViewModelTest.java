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

package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.sentaroh.smbsync2.ui.main.CabSelectionState;
import com.sentaroh.smbsync2.ui.main.MainUiState;
import com.sentaroh.smbsync2.ui.main.MainViewModel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/**
 * phase37 oracle for MainViewModel: tab state, CAB selection
 * snapshots and the message console feed are exposed as StateFlow
 * state and update incrementally.
 */
public class MainViewModelTest {
    @Test
    public void initialState_isEmpty() {
        MainViewModel vm = new MainViewModel();
        MainUiState s = vm.getUiState().getValue();
        assertNull(s.getCurrentTab());
        assertFalse(s.getTaskCab().getActive());
        assertEquals(0, s.getTaskCab().getSelectedCount());
        assertEquals(0, s.getTaskCab().getTotalCount());
        assertFalse(s.getScheduleCab().getActive());
        assertEquals(0, s.getScheduleCab().getSelectedCount());
        assertEquals(0, s.getScheduleCab().getTotalCount());
        assertFalse(s.getHistoryCab().getActive());
        assertEquals(0, s.getHistoryCab().getSelectedCount());
        assertEquals(0, s.getHistoryCab().getTotalCount());
        assertEquals(0, s.getMessages().size());
        assertFalse(s.getMessageScrollPinned());
    }

    @Test
    public void selectTab_updatesState() {
        MainViewModel vm = new MainViewModel();
        vm.selectTab("History");
        assertEquals("History", vm.getUiState().getValue().getCurrentTab());
    }

    @Test
    public void cabSelections_updateIndependently() {
        MainViewModel vm = new MainViewModel();
        vm.updateTaskCabSelection(true, 2, 5);
        CabSelectionState task = vm.getUiState().getValue().getTaskCab();
        assertTrue(task.getActive());
        assertEquals(2, task.getSelectedCount());
        assertEquals(5, task.getTotalCount());

        vm.updateScheduleCabSelection(true, 1, 3);
        assertEquals(1, vm.getUiState().getValue().getScheduleCab().getSelectedCount());
        assertEquals(3, vm.getUiState().getValue().getScheduleCab().getTotalCount());

        vm.updateHistoryCabSelection(true, 4, 9);
        assertEquals(4, vm.getUiState().getValue().getHistoryCab().getSelectedCount());
        assertEquals(9, vm.getUiState().getValue().getHistoryCab().getTotalCount());
        assertEquals(2, vm.getUiState().getValue().getTaskCab().getSelectedCount());
    }

    @Test
    public void publishMessages_copiesDefensively() {
        MainViewModel vm = new MainViewModel();
        SyncMessageItem item = new SyncMessageItem("I", "2026-01-01", "10:00", "t", "m", "", "");
        List<SyncMessageItem> source = new ArrayList<>(Arrays.asList(item));
        vm.publishMessages(source);
        source.clear();
        assertEquals(1, vm.getUiState().getValue().getMessages().size());
        assertSame(item, vm.getUiState().getValue().getMessages().get(0));
    }

    @Test
    public void messageScrollPinned_updatesState() {
        MainViewModel vm = new MainViewModel();
        vm.setMessageScrollPinned(true);
        assertTrue(vm.getUiState().getValue().getMessageScrollPinned());
        vm.setMessageScrollPinned(false);
        assertFalse(vm.getUiState().getValue().getMessageScrollPinned());
    }
}
