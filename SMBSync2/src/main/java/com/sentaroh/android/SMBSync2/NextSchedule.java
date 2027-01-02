package com.sentaroh.android.SMBSync2;

import static com.sentaroh.android.SMBSync2.Constants.SYNC_TASK_LIST_SEPARATOR;
import static com.sentaroh.android.SMBSync2.ScheduleItem.*;
import static java.util.Calendar.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.TreeSet;

/** One clock reading for the alarm, its comma-separated payload and the schedule display. */
final class NextSchedule {
    static final long NONE = -1;
    private static final long MINUTE_MS = 60000L;
    final long time;
    final String names;
    final boolean hasErrors;
    private final Map<String, Long> times;

    private final Set<String> excess;

    private NextSchedule(long time, String names, boolean hasErrors, Map<String, Long> times, Set<String> excess) {
        this.time = time;
        this.names = names;
        this.hasErrors = hasErrors;
        this.times = times;
        this.excess = excess;
    }

    boolean exceedsLimit(String name) {
        return excess.contains(name);
    }

    // A pending inexact alarm can outlive the process and its requested minute.
    // Reconstruct that minute only when the registered instant still matches.
    static NextSchedule pending(List<ScheduleItem> items, long registered, TimeZone zone) {
        if (registered <= 0) return null;
        NextSchedule result = select(items, registered - 1, zone);
        return result.time == registered ? result : null;
    }

    long timeFor(String name) {
        Long value = times.get(name);
        return value == null ? NONE : value;
    }

    static NextSchedule select(List<ScheduleItem> items, long now, TimeZone zone) {
        // Delivery resolves schedules by name. An ambiguous or split name could run a different job.
        Set<String> seen = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        Set<String> duplicates = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (ScheduleItem item : items) {
            if (!seen.add(item.scheduleName)) duplicates.add(item.scheduleName);
        }
        Map<String, Long> times = new HashMap<>();
        List<String> first = new ArrayList<>();
        long earliest = NONE;
        boolean errors = false;
        for (ScheduleItem item : items) {
            if (!item.scheduleEnabled) continue;
            String name = item.scheduleName;
            long candidate = time(item, now, zone);
            if (candidate == NONE || duplicates.contains(name) || !TriggerParser.validName(name)) {
                errors = true;
                continue;
            }
            times.put(name, candidate);
            if (earliest == NONE || candidate < earliest) {
                earliest = candidate;
                first.clear();
            }
            if (candidate == earliest) first.add(name);
        }
        Collections.sort(first);
        // The service rejects an entire oversized payload. Mark excess rows
        // explicitly, leaving their anchors untouched and their schedules editable.
        Set<String> excess = new HashSet<>();
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < first.size(); i++) {
            String name = first.get(i);
            if (i >= TriggerParser.MAX_NAMES) {
                excess.add(name);
                times.remove(name);
                errors = true;
                continue;
            }
            if (names.length() > 0) names.append(SYNC_TASK_LIST_SEPARATOR);
            names.append(name);
        }
        return new NextSchedule(earliest, names.toString(), errors, times, excess);
    }

    static int number(String value) {
        if (value == null || value.isEmpty()) return -1;
        int n = 0;
        for (int i = 0; i < value.length(); i++) {
            int digit = value.charAt(i) - '0';
            if (digit < 0 || digit > 9) return -1;
            n = n * 10 + digit;
            if (n > 1440) return -1; // largest accepted field, including imported intervals
        }
        return n;
    }

    static boolean validWeek(String mask) {
        return mask != null && mask.matches("[01]{7}") && mask.contains("1");
    }

    static long time(ScheduleItem item, long now, TimeZone zone) {
        int minute = number(item.scheduleMinutes);
        if (SCHEDULER_SCHEDULE_TYPE_INTERVAL.equals(item.scheduleType)) {
            // Keep overdue instants for AlarmManager catch-up. Previewing a reset must not commit it.
            long anchor = item.scheduleLastExecTime == 0 ? now : item.scheduleLastExecTime;
            if (minute < 1 || anchor < 0) return NONE;
            long start = anchor - anchor % MINUTE_MS;
            long delay = minute * MINUTE_MS;
            return start > Long.MAX_VALUE - delay ? NONE : start + delay;
        }

        boolean hourly = SCHEDULER_SCHEDULE_TYPE_EVERY_HOURS.equals(item.scheduleType);
        boolean weekly = SCHEDULER_SCHEDULE_TYPE_DAY_OF_THE_WEEK.equals(item.scheduleType);
        boolean monthly = SCHEDULER_SCHEDULE_TYPE_EVERY_MONTH.equals(item.scheduleType);
        if (!hourly && !weekly && !monthly && !SCHEDULER_SCHEDULE_TYPE_EVERY_DAY.equals(item.scheduleType)) return NONE;
        int hour = number(item.scheduleHours);
        int day = number(item.scheduleDay);
        if (minute < 0 || minute > 59 || (!hourly && (hour < 0 || hour > 23))) return NONE;
        if (weekly && !validWeek(item.scheduleDayOfTheWeek)) return NONE;
        if (monthly && day != 99 && (day < 1 || day > 31)) return NONE;

        // UTC here is just a civil-calendar cursor. Advance its fields without ever
        // normalizing a nonexistent wall time or clamping a 31st to the next month.
        GregorianCalendar wall = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        wall.setTimeInMillis(now + zone.getOffset(now));
        wall.set(MILLISECOND, 0);
        wall.set(SECOND, 0);
        wall.set(MINUTE, minute);
        if (!hourly) wall.set(HOUR_OF_DAY, hour);
        if (monthly) wall.set(DAY_OF_MONTH, 1);
        int field = hourly ? HOUR_OF_DAY : monthly ? MONTH : DAY_OF_MONTH;
        // Allow a skipped date, two weekly cycles or a year of candidate months.
        int limit = hourly ? 48 : monthly ? 12 : 15;
        for (int i = 0; i < limit; i++) {
            if (i > 0) {
                if (monthly) wall.set(DAY_OF_MONTH, 1);
                wall.add(field, 1);
            }
            if (monthly) {
                int last = wall.getActualMaximum(DAY_OF_MONTH);
                if (day != 99 && day > last) continue;
                wall.set(DAY_OF_MONTH, day == 99 ? last : day);
            }
            if (weekly && item.scheduleDayOfTheWeek.charAt(wall.get(DAY_OF_WEEK) - SUNDAY) != '1') continue;
            long instant = firstOccurrence(wall.getTimeInMillis(), zone);
            if (instant != NONE && instant > now) return instant;
        }
        return NONE;
    }

    // Probe offsets on both sides of a possible transition. Round-trip validation
    // rejects gaps. Resolve overlaps BEFORE comparing to now, so re-arming between
    // the two occurrences cannot select the second one. Works on API 21.
    private static long firstOccurrence(long wall, TimeZone zone) {
        long day = 24 * 60 * MINUTE_MS;
        int before = zone.getOffset(wall - day);
        int after = zone.getOffset(wall + day);
        long first = wall - Math.max(before, after);
        if (first + zone.getOffset(first) == wall) return first;
        long second = wall - Math.min(before, after);
        return second + zone.getOffset(second) == wall ? second : NONE;
    }
}
