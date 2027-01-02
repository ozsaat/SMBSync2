package com.sentaroh.android.SMBSync2;

import com.sentaroh.smbsync2.ui.main.TasksViewModel;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;

import static org.junit.Assert.*;

public class TaskUndoTest implements TaskUndo.Store {
    private final ArrayList<SyncTaskItem> tasks = new ArrayList<>();
    private final ArrayList<ScheduleItem> schedules = new ArrayList<>();
    private final TasksViewModel model = new TasksViewModel();
    private final TaskUndo undo = new TaskUndo();
    private final ArrayList<ArrayList<String>> profileWrites = new ArrayList<>();
    private int references;
    private boolean failProfile, failReferences;
    private String saved;

    private SyncTaskItem task(String name, boolean selected) {
        SyncTaskItem item = new SyncTaskItem();
        item.setSyncTaskName(name);
        item.setSyncTaskPosition(tasks.size());
        item.setChecked(selected);
        tasks.add(item);
        return item;
    }

    private ScheduleItem schedule(String name, String names) {
        ScheduleItem item = new ScheduleItem();
        item.scheduleName = name;
        item.syncAutoSyncTask = false;
        item.syncTaskList = names;
        schedules.add(item);
        return item;
    }

    public boolean saveTasks(ArrayList<SyncTaskItem> ordered) {
        ArrayList<String> names = new ArrayList<>();
        for (SyncTaskItem item : ordered) names.add(item.getSyncTaskName());
        profileWrites.add(names);
        return !failProfile;
    }

    public boolean saveReferences(Map<ScheduleItem, String> changes) {
        references++;
        ScheduleItem first = schedules.get(0);
        saved = changes.containsKey(first) ? changes.get(first) : first.syncTaskList;
        return !failReferences;
    }

    @Test public void taskOnlyChangesSaveOrderedProfilesWithoutWritingSchedules() {
        task("C", false);
        task("A", true);
        task("B", false);
        assertEquals(TaskUndo.Result.SAVED, undo.delete(tasks, schedules, this));
        assertEquals(TaskUndo.Result.SAVED, undo.restore(tasks, schedules, this));
        assertEquals(Arrays.asList(Arrays.asList("C", "B"), Arrays.asList("C", "A", "B")), profileWrites);
        assertEquals(0, references);
    }

    @Test public void ambiguousScheduleNamesCannotClaimReferences() {
        task("A", true);
        ScheduleItem original = schedule("Daily", "A");
        assertEquals(TaskUndo.Result.SAVED, undo.delete(tasks, schedules, this));
        ScheduleItem duplicate = schedule("daily", "");
        assertEquals(TaskUndo.Result.SAVED, undo.restore(tasks, schedules, this));
        assertEquals("", original.syncTaskList);
        assertEquals("", duplicate.syncTaskList);
        assertEquals(1, references);
    }

    @Test public void secondDeleteReplacesFirstAndLateDismissCannotClearIt() {
        task("A", true);
        SyncTaskItem b = task("B", false);
        ScheduleItem s = schedule("daily", "A,B");
        assertEquals(TaskUndo.Result.SAVED, undo.delete(tasks, schedules, this));
        int aId = model.offerUndo(undo, "", "", 10, 100);
        b.setChecked(true);
        TaskUndo second = new TaskUndo();
        assertEquals(TaskUndo.Result.SAVED, second.delete(tasks, schedules, this));
        int bId = model.offerUndo(second, "", "", 20, 100);
        model.clearSnackbar(aId);
        assertNull(model.takeUndo(aId, 25));
        assertEquals("", s.syncTaskList);
        assertEquals(TaskUndo.Result.SAVED, model.takeUndo(bId, 30).restore(tasks, schedules, this));
        assertSame(b, tasks.get(0));
        assertEquals("B", saved);
        assertNull(model.takeUndo(bId, 31));
        assertNull(model.getSnackbar().getValue());
    }

    @Test public void executionAndIndependentEditsSurvive() {
        SyncTaskItem b = task("B", false);
        SyncTaskItem a = task("A", true);
        task("AA", false);
        ScheduleItem run = schedule("run", "B,A,AA");
        ScheduleItem edited = schedule("edit", "A,B");
        ScheduleItem auto = schedule("auto", "A");
        ScheduleItem replaced = schedule("old", "A");
        ScheduleItem renamed = schedule("rename", "A");
        undo.delete(tasks, schedules, this);
        assertEquals("B,AA", saved);
        run.scheduleLastExecTime = 123456;
        run.scheduleHours = "04";
        edited.syncTaskList = "AA";
        auto.syncAutoSyncTask = true;
        schedules.remove(replaced);
        ScheduleItem fresh = schedule("old", "");
        renamed.scheduleName = "new";
        ScheduleItem added = schedule("extra", "B");
        tasks.remove(b);
        tasks.add(b);
        b.setChecked(true);
        assertEquals(TaskUndo.Result.SAVED, undo.restore(tasks, schedules, this));
        assertEquals("B,A,AA", saved);
        assertEquals(123456, run.scheduleLastExecTime);
        assertEquals("04", run.scheduleHours);
        assertEquals("AA", edited.syncTaskList);
        assertEquals("", auto.syncTaskList);
        assertEquals("", fresh.syncTaskList);
        assertEquals("", renamed.syncTaskList);
        assertSame(added, schedules.get(schedules.size() - 1));
        assertSame(a, tasks.get(1));
        assertFalse(a.isChecked());
        assertSame(b, tasks.get(2));
        assertTrue(b.isChecked());
        assertEquals(2, b.getSyncTaskPosition());
    }

    @Test public void conflictingNamesNeverGainReferencesOrDuplicates() {
        task("A", true);
        SyncTaskItem b = task("B", true);
        ScheduleItem s = schedule("daily", "A,B");
        undo.delete(tasks, schedules, this);
        SyncTaskItem replacement = task("a", false);
        assertEquals(TaskUndo.Result.PARTIAL, undo.restore(tasks, schedules, this));
        assertEquals(2, tasks.size());
        assertTrue(tasks.contains(replacement));
        assertTrue(tasks.contains(b));
        assertEquals("B", s.syncTaskList);
    }

    @Test public void onlyConflictDoesNotWrite() {
        task("A", true);
        schedule("daily", "A");
        undo.delete(tasks, schedules, this);
        SyncTaskItem replacement = task("A", false);
        assertEquals(TaskUndo.Result.CONFLICT, undo.restore(tasks, schedules, this));
        assertSame(replacement, tasks.get(0));
        assertEquals(1, profileWrites.size());
        assertEquals(1, references);
    }

    @Test public void activityReloadRebindsOnlyUnchangedSurvivingOwners() {
        task("A", true);
        schedule("daily", "A");
        ScheduleItem removed = schedule("removed", "A");
        schedule("edited", "A");
        undo.delete(tasks, schedules, this);
        int id = model.offerUndo(undo, "", "", 0, 100);
        schedules.remove(removed);
        schedule("removed", "");
        ArrayList<ScheduleItem> old = new ArrayList<>(schedules);
        schedules.clear();
        ScheduleItem live = schedule("daily", "");
        live.scheduleLastExecTime = 99;
        ScheduleItem replacement = schedule("removed", "");
        ScheduleItem edited = schedule("edited", "C");
        model.currentUndo(50).rebindSchedules(old, schedules);
        assertNull(new TasksViewModel().takeUndo(id, 51));
        model.takeUndo(id, 52).restore(tasks, schedules, this);
        assertEquals("A", live.syncTaskList);
        assertEquals(99, live.scheduleLastExecTime);
        assertEquals("", replacement.syncTaskList);
        assertEquals("C", edited.syncTaskList);
    }

    @Test public void expiryAndDismissalReleaseUndoWithoutUiCollector() {
        int id = model.offerUndo(undo, "", "", 10, 100);
        assertSame(undo, model.currentUndo(109));
        assertNull(model.takeUndo(id, 110));
        assertNull(model.getSnackbar().getValue());
        id = model.offerUndo(undo, "", "", 120, 100);
        model.clearSnackbar(id);
        assertNull(model.takeUndo(id, 121));
    }

    @Test public void failedDeleteKeepsSelectionAndCompensatesPreferences() {
        SyncTaskItem a = task("A", true);
        ScheduleItem s = schedule("daily", "A");
        failProfile = true;
        assertEquals(TaskUndo.Result.FAILED, undo.delete(tasks, schedules, this));
        assertSame(a, tasks.get(0));
        assertTrue(a.isChecked());
        assertEquals("A", s.syncTaskList);
        assertEquals("A", saved);
        assertEquals(2, references);
    }

    @Test public void failedRestoreIsConsumedAndRollsBackToLatestReferences() {
        task("A", true);
        ScheduleItem s = schedule("daily", "A");
        undo.delete(tasks, schedules, this);
        int id = model.offerUndo(undo, "", "", 0, 100);
        failProfile = true;
        assertEquals(TaskUndo.Result.FAILED, model.takeUndo(id, 1).restore(tasks, schedules, this));
        assertNull(model.takeUndo(id, 2));
        assertEquals("", s.syncTaskList);
        assertEquals("", saved);
        assertTrue(tasks.isEmpty());
    }

    @Test public void failedPreferenceCommitAlsoAttemptsRollbackAndStopsProfileWrite() {
        task("A", true);
        schedule("daily", "A");
        failReferences = true;
        assertEquals(TaskUndo.Result.UNCERTAIN, undo.delete(tasks, schedules, this));
        assertEquals(0, profileWrites.size());
        assertEquals(2, references);
        assertEquals("A", saved);
        assertEquals(1, tasks.size());
    }
}
