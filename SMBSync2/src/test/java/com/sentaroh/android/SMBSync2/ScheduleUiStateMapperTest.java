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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.sentaroh.smbsync2.ui.main.ScheduleLabels;
import com.sentaroh.smbsync2.ui.main.ScheduleOnboardingState;
import com.sentaroh.smbsync2.ui.main.ScheduleRowState;
import com.sentaroh.smbsync2.ui.main.ScheduleRowTextProvider;
import com.sentaroh.smbsync2.ui.main.ScheduleStatusTone;
import com.sentaroh.smbsync2.ui.main.ScheduleUiState;
import com.sentaroh.smbsync2.ui.main.ScheduleUiStateMapper;
import com.sentaroh.smbsync2.ui.main.ScheduleViewModel;
import com.sentaroh.smbsync2.ui.main.SelectionAction;
import com.sentaroh.smbsync2.ui.main.SelectionBarState;
import com.sentaroh.smbsync2.ui.main.SelectionActionEntry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/**
 * phase38 oracle for the schedule-tab Compose mapper: the pure formatting
 * rules extracted from AdapterScheduleList.getView must stay byte-identical
 * for all schedule types, month-day "99" (last day), day-of-week masks,
 * sync-profile label and error/select-mode sync-button visibility.
 */
public class ScheduleUiStateMapperTest {
    private static ScheduleLabels labels() {
        return new ScheduleLabels(
                "Every hour", "Every day", "Every month", "Day of week", "Interval",
                "Minute", "Last day",
                Arrays.asList("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"),
                "Execute all auto sync tasks", "Sync task(s) %s", "Execute the schedule (%s)",
                "No schedule", "Scheduler disabled",
                "Enable", "Disable", "Copy", "Rename", "Delete", "Select all", "Deselect all", "Close",
                "Enabled", "Disabled", "Error", "Next run", "Run now", "%1$d task(s)",
                "No schedules", "Add schedule", "Edit schedule", "Select schedule",
                "How schedules work", "Schedule body.", "Schedule note", "Help");
    }

    private static ScheduleItem item(String name) {
        ScheduleItem si = new ScheduleItem();
        si.scheduleName = name;
        return si;
    }

    @Test
    public void timeInfo_everyHour() {
        ScheduleItem si = item("h");
        si.scheduleType = ScheduleItem.SCHEDULER_SCHEDULE_TYPE_EVERY_HOURS;
        si.scheduleMinutes = "30";
        assertEquals("Every hour 30 Minute", ScheduleUiStateMapper.formatTimeInfo(si, labels()));
    }

    @Test
    public void timeInfo_everyDay() {
        ScheduleItem si = item("d");
        si.scheduleType = ScheduleItem.SCHEDULER_SCHEDULE_TYPE_EVERY_DAY;
        si.scheduleHours = "09";
        si.scheduleMinutes = "05";
        assertEquals("Every day 09:05", ScheduleUiStateMapper.formatTimeInfo(si, labels()));
    }

    @Test
    public void timeInfo_everyMonth_lastDaySentinel() {
        ScheduleItem si = item("m");
        si.scheduleType = ScheduleItem.SCHEDULER_SCHEDULE_TYPE_EVERY_MONTH;
        si.scheduleDay = "99";
        si.scheduleHours = "23";
        si.scheduleMinutes = "59";
        assertEquals("Every month Last day 23:59", ScheduleUiStateMapper.formatTimeInfo(si, labels()));
    }

    @Test
    public void timeInfo_everyMonth_explicitDay() {
        ScheduleItem si = item("m2");
        si.scheduleType = ScheduleItem.SCHEDULER_SCHEDULE_TYPE_EVERY_MONTH;
        si.scheduleDay = "15";
        si.scheduleHours = "01";
        si.scheduleMinutes = "02";
        assertEquals("Every month 15 01:02", ScheduleUiStateMapper.formatTimeInfo(si, labels()));
    }

    @Test
    public void timeInfo_dayOfWeek_maskSelection() {
        ScheduleItem si = item("w");
        si.scheduleType = ScheduleItem.SCHEDULER_SCHEDULE_TYPE_DAY_OF_THE_WEEK;
        si.scheduleDayOfTheWeek = "1000001";
        si.scheduleHours = "07";
        si.scheduleMinutes = "30";
        assertEquals("Day of week Sun,Sat 07:30", ScheduleUiStateMapper.formatTimeInfo(si, labels()));
    }

    @Test
    public void timeInfo_dayOfWeek_allMidweekdays() {
        ScheduleItem si = item("w2");
        si.scheduleType = ScheduleItem.SCHEDULER_SCHEDULE_TYPE_DAY_OF_THE_WEEK;
        si.scheduleDayOfTheWeek = "0111110";
        si.scheduleHours = "08";
        si.scheduleMinutes = "15";
        assertEquals("Day of week Mon,Tue,Wed,Thu,Fri 08:15", ScheduleUiStateMapper.formatTimeInfo(si, labels()));
    }

    @Test
    public void timeInfo_dayOfWeek_allSelectedAndEdgeMasks() {
        ScheduleItem all = item("wa");
        all.scheduleType = ScheduleItem.SCHEDULER_SCHEDULE_TYPE_DAY_OF_THE_WEEK;
        all.scheduleDayOfTheWeek = "1111111";
        all.scheduleHours = "00";
        all.scheduleMinutes = "00";
        assertEquals(
                "Day of week Sun,Mon,Tue,Wed,Thu,Fri,Sat 00:00",
                ScheduleUiStateMapper.formatTimeInfo(all, labels()));
        ScheduleItem none = item("wn");
        none.scheduleType = ScheduleItem.SCHEDULER_SCHEDULE_TYPE_DAY_OF_THE_WEEK;
        none.scheduleDayOfTheWeek = "0000000";
        none.scheduleHours = "07";
        none.scheduleMinutes = "30";
        assertEquals("Day of week  07:30", ScheduleUiStateMapper.formatTimeInfo(none, labels()));
        ScheduleItem shortMask = item("ws");
        shortMask.scheduleType = ScheduleItem.SCHEDULER_SCHEDULE_TYPE_DAY_OF_THE_WEEK;
        shortMask.scheduleDayOfTheWeek = "1";
        shortMask.scheduleHours = "12";
        shortMask.scheduleMinutes = "00";
        assertEquals("Day of week Sun 12:00", ScheduleUiStateMapper.formatTimeInfo(shortMask, labels()));
    }

    @Test
    public void timeInfo_unknownScheduleType_rendersEmpty() {
        ScheduleItem si = item("u");
        si.scheduleType = "unknown";
        assertEquals("", ScheduleUiStateMapper.formatTimeInfo(si, labels()));
    }

    @Test
    public void timeInfo_interval() {
        ScheduleItem si = item("i");
        si.scheduleType = ScheduleItem.SCHEDULER_SCHEDULE_TYPE_INTERVAL;
        si.scheduleMinutes = "45";
        assertEquals("Interval 45 Minute", ScheduleUiStateMapper.formatTimeInfo(si, labels()));
    }

    @Test
    public void syncProfile_autoAndSelected() {
        ScheduleItem auto = item("auto");
        auto.syncAutoSyncTask = true;
        assertEquals("Execute all auto sync tasks", ScheduleUiStateMapper.formatSyncProfile(auto, labels()));
        ScheduleItem sel = item("sel");
        sel.syncAutoSyncTask = false;
        sel.syncTaskList = "task1,task2";
        assertEquals("Sync task(s) task1,task2", ScheduleUiStateMapper.formatSyncProfile(sel, labels()));
    }

    @Test
    public void rows_errorHidesSyncButton_andSelectModeHidesSyncButton() {
        ScheduleItem good = item("good");
        good.scheduleEnabled = true;
        ScheduleItem bad = item("bad");
        ArrayList<ScheduleItem> list = new ArrayList<>(Arrays.asList(good, bad));
        ScheduleRowTextProvider provider = new ScheduleRowTextProvider() {
            @Override
            public String nextInfo(ScheduleItem item) {
                return "next " + item.scheduleName;
            }

            @Override
            public String error(ScheduleItem item) {
                return item.scheduleName.equals("bad") ? "broken" : "";
            }
        };
        List<ScheduleRowState> rows = ScheduleUiStateMapper.buildRows(list, true, false, labels(), provider);
        assertEquals(2, rows.size());
        assertEquals(0, rows.get(0).getIndex());
        assertEquals(1, rows.get(1).getIndex());
        assertTrue(rows.get(0).getSyncButtonVisible());
        assertFalse(rows.get(1).getSyncButtonVisible());
        assertEquals("broken", rows.get(1).getErrorText());
        assertEquals("Execute the schedule (good)", rows.get(0).getSyncHint());
        assertEquals("next good", rows.get(0).getNextInfo());
        assertTrue(rows.get(0).getTimeInfo().endsWith(" Execute all auto sync tasks"));
        assertTrue(rows.get(0).getEnabled());
        assertEquals("good", rows.get(0).getName());
        assertTrue(rows.get(0).getSchedulerEnabled());

        good.isChecked = false;
        bad.isChecked = true;
        List<ScheduleRowState> select = ScheduleUiStateMapper.buildRows(list, false, true, labels(), provider);
        assertFalse(select.get(0).getSyncButtonVisible());
        assertTrue(select.get(0).getSelectMode());
        assertFalse(select.get(0).getSchedulerEnabled());
        assertFalse(select.get(0).getChecked());
        assertTrue(select.get(1).getChecked());
    }

    @Test
    public void taskCount_formatAutoAndSelected() {
        ScheduleItem auto = item("auto");
        auto.syncAutoSyncTask = true;
        assertEquals("", ScheduleUiStateMapper.formatTaskCount(auto, labels()));
        ScheduleItem selected = item("selected");
        selected.syncAutoSyncTask = false;
        selected.syncTaskList = "t1,t2";
        assertEquals("2 task(s)", ScheduleUiStateMapper.formatTaskCount(selected, labels()));
        ScheduleItem empty = item("empty");
        empty.syncAutoSyncTask = false;
        empty.syncTaskList = "";
        assertEquals("0 task(s)", ScheduleUiStateMapper.formatTaskCount(empty, labels()));
        ScheduleItem blankSegments = item("blank");
        blankSegments.syncAutoSyncTask = false;
        blankSegments.syncTaskList = "t1, ,t2";
        assertEquals("2 task(s)", ScheduleUiStateMapper.formatTaskCount(blankSegments, labels()));
    }

    @Test
    public void rows_statusLabelTaskCountAndEnabledFirstOrdering() {
        ScheduleItem paused = item("paused");
        paused.scheduleEnabled = false;
        paused.syncAutoSyncTask = false;
        paused.syncTaskList = "t1,t2";
        ScheduleItem active = item("active");
        active.scheduleEnabled = true;
        active.syncAutoSyncTask = true;
        ScheduleItem broken = item("broken");
        broken.scheduleEnabled = true;
        broken.syncAutoSyncTask = false;
        broken.syncTaskList = "t3";
        ArrayList<ScheduleItem> list = new ArrayList<>(Arrays.asList(paused, active, broken));
        ScheduleRowTextProvider provider = new ScheduleRowTextProvider() {
            @Override
            public String nextInfo(ScheduleItem item) {
                return "next " + item.scheduleName;
            }

            @Override
            public String error(ScheduleItem item) {
                return item.scheduleName.equals("broken") ? "broken msg" : "";
            }
        };
        List<ScheduleRowState> rows = ScheduleUiStateMapper.buildRows(list, true, false, labels(), provider);
        assertEquals(3, rows.size());
        assertEquals(1, rows.get(0).getIndex());
        assertEquals("active", rows.get(0).getName());
        assertEquals("Enabled", rows.get(0).getStatusLabel());
        assertEquals(ScheduleStatusTone.ACTIVE, rows.get(0).getStatusTone());
        assertEquals("", rows.get(0).getTaskCountText());
        assertEquals("Every day 00:00", rows.get(0).getRecurrenceText());
        assertEquals("Execute all auto sync tasks", rows.get(0).getTaskSummaryText());

        assertEquals(2, rows.get(1).getIndex());
        assertEquals("broken", rows.get(1).getName());
        assertEquals("Error", rows.get(1).getStatusLabel());
        assertEquals(ScheduleStatusTone.ERROR, rows.get(1).getStatusTone());
        assertEquals("broken msg", rows.get(1).getErrorText());
        assertEquals("1 task(s)", rows.get(1).getTaskCountText());
        assertEquals("Sync task(s) t3", rows.get(1).getTaskSummaryText());

        assertEquals(0, rows.get(2).getIndex());
        assertEquals("paused", rows.get(2).getName());
        assertEquals("Disabled", rows.get(2).getStatusLabel());
        assertEquals(ScheduleStatusTone.PAUSED, rows.get(2).getStatusTone());
        assertEquals("2 task(s)", rows.get(2).getTaskCountText());
        assertFalse(rows.get(2).getEnabled());
    }

    @Test
    public void rows_disabledErrorKeepsErrorStatusInDisabledTail() {
        ScheduleItem pausedError = item("paused-error");
        pausedError.scheduleEnabled = false;
        ScheduleItem active = item("active");
        active.scheduleEnabled = true;
        ArrayList<ScheduleItem> list = new ArrayList<>(Arrays.asList(pausedError, active));
        ScheduleRowTextProvider provider = new ScheduleRowTextProvider() {
            @Override
            public String nextInfo(ScheduleItem item) {
                return "";
            }

            @Override
            public String error(ScheduleItem item) {
                return item.scheduleName.equals("paused-error") ? "paused broken" : "";
            }
        };
        List<ScheduleRowState> rows = ScheduleUiStateMapper.buildRows(list, true, false, labels(), provider);
        assertEquals(2, rows.size());
        assertEquals("active", rows.get(0).getName());
        assertEquals("paused-error", rows.get(1).getName());
        assertEquals("Error", rows.get(1).getStatusLabel());
        assertEquals(ScheduleStatusTone.ERROR, rows.get(1).getStatusTone());
        assertFalse(rows.get(1).getEnabled());
        assertFalse(rows.get(1).getSyncButtonVisible());
    }

    @Test
    public void rows_emptyInput_yieldsNoRows() {
        ScheduleRowTextProvider provider = new ScheduleRowTextProvider() {
            @Override
            public String nextInfo(ScheduleItem item) {
                return "";
            }

            @Override
            public String error(ScheduleItem item) {
                return "";
            }
        };
        List<ScheduleRowState> rows =
                ScheduleUiStateMapper.buildRows(new ArrayList<ScheduleItem>(), true, false, labels(), provider);
        assertTrue(rows.isEmpty());
    }

    @Test
    public void message_priorityEmptyListThenDisabledThenNone() {
        assertEquals("No schedule", ScheduleUiStateMapper.buildMessage(0, false, labels()));
        assertEquals("No schedule", ScheduleUiStateMapper.buildMessage(0, true, labels()));
        assertEquals("Scheduler disabled", ScheduleUiStateMapper.buildMessage(3, false, labels()));
        assertNull(ScheduleUiStateMapper.buildMessage(3, true, labels()));
    }

    @Test
    public void onboarding_onlyWhenScheduleListEmpty() {
        ScheduleOnboardingState onboarding = ScheduleUiStateMapper.buildOnboarding(0, labels());
        assertTrue(onboarding != null);
        assertEquals("How schedules work", onboarding.getTitle());
        assertEquals("Schedule body.", onboarding.getBody());
        assertEquals("Schedule note", onboarding.getPermissionNote());
        assertEquals("Help", onboarding.getHelpLabel());
        assertNull(ScheduleUiStateMapper.buildOnboarding(1, labels()));
    }

    @Test
    public void viewModel_publish_exposesState() {
        ScheduleViewModel vm = new ScheduleViewModel();
        assertTrue(vm.getUiState().getValue().getRows().isEmpty());
        ScheduleUiState state = new ScheduleUiState(new ArrayList<ScheduleRowState>(), "No schedule", false, new SelectionBarState());
        vm.publish(state);
        assertSame(state, vm.getUiState().getValue());
    }

    @Test
    public void selection_inactiveWhenNotSelectModeOrEmpty() {
        assertFalse(ScheduleUiStateMapper.buildSelection(
                false, 1, 2, true, false, labels()).getActive());
        assertFalse(ScheduleUiStateMapper.buildSelection(
                true, 0, 0, false, false, labels()).getActive());
    }

    @Test
    public void selection_singleEnabledShowsExpectedActions() {
        SelectionBarState sel = ScheduleUiStateMapper.buildSelection(
                true, 1, 3, true, false, labels());
        assertTrue(sel.getActive());
        assertEquals("1/3", sel.getTitle());
        assertEquals("Close", sel.getCloseLabel());
        List<SelectionAction> ids = new ArrayList<>();
        for (SelectionActionEntry e : sel.getActions()) ids.add(e.getAction());
        assertEquals(Arrays.asList(
                SelectionAction.INACTIVATE,
                SelectionAction.COPY,
                SelectionAction.RENAME,
                SelectionAction.DELETE,
                SelectionAction.SELECT_ALL,
                SelectionAction.UNSELECT_ALL), ids);
    }

    @Test
    public void selection_multiDisabledAndAllSelectedRules() {
        SelectionBarState sel = ScheduleUiStateMapper.buildSelection(
                true, 2, 2, false, true, labels());
        List<SelectionAction> ids = new ArrayList<>();
        for (SelectionActionEntry e : sel.getActions()) ids.add(e.getAction());
        assertEquals(Arrays.asList(
                SelectionAction.ACTIVATE,
                SelectionAction.DELETE,
                SelectionAction.UNSELECT_ALL), ids);
        assertEquals("Enable", sel.getActions().get(0).getLabel());
    }
}
