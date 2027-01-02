package com.sentaroh.android.SMBSync2;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static com.sentaroh.android.SMBSync2.Constants.SYNC_TASK_LIST_SEPARATOR;

/** One in-memory deletion. Never retain a host, a store, or a saved-state copy of a task. */
public final class TaskUndo {
    interface Store {
        boolean saveReferences(Map<ScheduleItem, String> changes);
        boolean saveTasks(ArrayList<SyncTaskItem> ordered);
    }

    enum Result { EMPTY, SAVED, PARTIAL, CONFLICT, FAILED, UNCERTAIN }

    private static final class Deleted {
        final SyncTaskItem task;
        final String name;
        final int index;

        Deleted(SyncTaskItem task, int index) {
            this.task = task;
            name = task.getSyncTaskName();
            this.index = index;
        }
    }

    private static final class References {
        ScheduleItem owner;
        final String name;
        final String before;
        final String after;

        References(ScheduleItem item, String after) {
            owner = item;
            name = item.scheduleName;
            before = item.syncTaskList;
            this.after = after;
        }

        ScheduleItem match(List<ScheduleItem> schedules) {
            ScheduleItem found = null;
            for (ScheduleItem item : schedules) {
                if (!name.equalsIgnoreCase(item.scheduleName)) continue;
                if (found != null || !name.equals(item.scheduleName) || item.syncAutoSyncTask
                        || !after.equals(item.syncTaskList)) return null;
                found = item;
            }
            return found;
        }
    }

    private final ArrayList<Deleted> deleted = new ArrayList<>();
    private final ArrayList<References> references = new ArrayList<>();

    int size() {
        return deleted.size();
    }

    // Only the host's configuration reload can transfer identity. A same-name
    // replacement in the live adapter is never evidence of continuity.
    void rebindSchedules(List<ScheduleItem> old, List<ScheduleItem> loaded) {
        for (References ref : references) {
            if (ref.owner == null) continue;
            ref.owner = ref.match(old) == ref.owner ? ref.match(loaded) : null;
        }
    }

    Result delete(ArrayList<SyncTaskItem> tasks, List<ScheduleItem> schedules, Store store) {
        ArrayList<SyncTaskItem> ordered = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (int i = 0; i < tasks.size(); i++) {
            SyncTaskItem task = tasks.get(i);
            if (task.isChecked()) {
                deleted.add(new Deleted(task, i));
                names.add(task.getSyncTaskName());
            } else ordered.add(task);
        }
        if (deleted.isEmpty()) return Result.EMPTY;
        Map<ScheduleItem, String> changes = new IdentityHashMap<>();
        for (ScheduleItem item : schedules) {
            if (item.syncAutoSyncTask || item.syncTaskList.isEmpty()) continue;
            String after = excluding(item.syncTaskList, names);
            if (after.equals(item.syncTaskList)) continue;
            references.add(new References(item, after));
            changes.put(item, after);
        }
        Result result = publish(tasks, ordered, changes, store);
        if (result == Result.SAVED) {
            for (Deleted d : deleted) d.task.setChecked(false);
        }
        return result;
    }

    Result restore(ArrayList<SyncTaskItem> tasks, List<ScheduleItem> schedules, Store store) {
        ArrayList<SyncTaskItem> ordered = new ArrayList<>(tasks);
        Set<String> occupied = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (SyncTaskItem task : tasks) occupied.add(task.getSyncTaskName());
        Set<String> conflicts = new HashSet<>();
        for (Deleted d : deleted) {
            if (!d.name.equals(d.task.getSyncTaskName()) || !occupied.add(d.name)) {
                conflicts.add(d.name);
                continue;
            }
            ordered.add(Math.min(d.index, ordered.size()), d.task);
        }
        if (ordered.size() == tasks.size()) return Result.CONFLICT;
        Map<ScheduleItem, String> changes = new IdentityHashMap<>();
        for (References ref : references) {
            if (ref.owner == null || ref.match(schedules) != ref.owner) continue;
            String restored = excluding(ref.before, conflicts);
            if (!restored.equals(ref.after)) changes.put(ref.owner, restored);
        }
        Result result = publish(tasks, ordered, changes, store);
        return result == Result.SAVED && !conflicts.isEmpty() ? Result.PARTIAL : result;
    }

    private static String excluding(String refs, Set<String> names) {
        StringBuilder result = new StringBuilder();
        boolean first = true;
        for (String name : refs.split(SYNC_TASK_LIST_SEPARATOR, -1)) {
            if (names.contains(name)) continue;
            if (!first) result.append(SYNC_TASK_LIST_SEPARATOR);
            result.append(name);
            first = false;
        }
        return result.toString();
    }

    private static Result publish(ArrayList<SyncTaskItem> tasks, ArrayList<SyncTaskItem> ordered,
                                  Map<ScheduleItem, String> changes, Store store) {
        // A failed preference commit may already have changed its memory cache.
        // Compensate either failure from the untouched live references.
        if ((!changes.isEmpty() && !store.saveReferences(changes)) || !store.saveTasks(ordered)) {
            if (!changes.isEmpty()) {
                changes.clear();
                if (!store.saveReferences(changes)) return Result.UNCERTAIN;
            }
            return Result.FAILED;
        }
        tasks.clear();
        tasks.addAll(ordered);
        for (int i = 0; i < tasks.size(); i++) tasks.get(i).setSyncTaskPosition(i);
        for (Map.Entry<ScheduleItem, String> change : changes.entrySet()) {
            change.getKey().syncTaskList = change.getValue();
        }
        return Result.SAVED;
    }
}
