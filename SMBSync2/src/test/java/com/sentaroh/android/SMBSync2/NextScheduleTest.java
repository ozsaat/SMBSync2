package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.TimeZone;

import org.junit.Test;

public class NextScheduleTest {
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    private static final TimeZone LONDON = TimeZone.getTimeZone("Europe/London");

    private static long at(String utc) {
        return Instant.parse(utc + "Z").toEpochMilli();
    }

    private static ScheduleItem item(String type, String hour, String minute) {
        ScheduleItem s = new ScheduleItem();
        s.scheduleEnabled = true;
        s.scheduleName = type;
        s.scheduleType = type;
        s.scheduleHours = hour;
        s.scheduleMinutes = minute;
        return s;
    }

    private static void monthly(String day, String now, String expected) {
        ScheduleItem s = item("M", "10", "30");
        s.scheduleDay = day;
        assertEquals(at(expected), NextSchedule.time(s, at(now), UTC));
    }

    @Test public void monthEndBelongsToTheCandidateMonth() {
        monthly("99", "2023-02-28T10:31:00", "2023-03-31T10:30:00");
        monthly("99", "2024-01-31T10:30:00", "2024-02-29T10:30:00");
        monthly("99", "2024-02-29T10:30:00", "2024-03-31T10:30:00");
        monthly("99", "2024-04-30T10:30:00", "2024-05-31T10:30:00");
        monthly("99", "2024-12-31T23:59:59", "2025-01-31T10:30:00");
        monthly("99", "2100-02-01T00:00:00", "2100-02-28T10:30:00");
    }

    @Test public void missingFixedDatesSkipTheMonth() {
        monthly("29", "2023-02-01T00:00:00", "2023-03-29T10:30:00");
        monthly("29", "2024-02-01T00:00:00", "2024-02-29T10:30:00");
        monthly("30", "2024-01-31T00:00:00", "2024-03-30T10:30:00");
        monthly("31", "2024-03-31T11:00:00", "2024-05-31T10:30:00");
        monthly("31", "2024-04-01T00:00:00", "2024-05-31T10:30:00");
    }

    @Test public void wallTimesAreStrictlyFutureAndMinuteAligned() {
        monthly("1", "2024-05-01T10:29:59.999", "2024-05-01T10:30:00");
        monthly("01", "2024-05-01T10:30:00", "2024-06-01T10:30:00");
        ScheduleItem hour = item("H", "00", "00");
        long midnight = at("2025-01-01T00:00:00");
        assertEquals(midnight, NextSchedule.time(hour, midnight - 1, UTC));
        assertEquals(midnight + 3600000, NextSchedule.time(hour, midnight, UTC));
        assertEquals(midnight + 86400000, NextSchedule.time(item("D", "00", "00"), midnight + 1, UTC));
    }

    @Test public void dailyAndWeeklyFollowTheLondonClock() {
        ScheduleItem day = item("D", "08", "15");
        ScheduleItem week = item("W", "08", "15");
        week.scheduleDayOfTheWeek = "1000000";
        for (ScheduleItem s : Arrays.asList(day, week)) {
            assertEquals(at("2024-03-31T07:15:00"), NextSchedule.time(s, at("2024-03-30T09:00:00"), LONDON));
            assertEquals(at("2024-10-27T08:15:00"), NextSchedule.time(s, at("2024-10-26T09:00:00"), LONDON));
        }
        assertEquals(at("2024-04-07T07:15:00"), NextSchedule.time(week, at("2024-03-31T07:15:00"), LONDON));
        week.scheduleDayOfTheWeek = "1100001";
        assertEquals(at("2024-04-01T07:15:00"), NextSchedule.time(week, at("2024-03-31T07:15:00"), LONDON));
    }

    @Test public void nonexistentTimesAreSkippedEvenAtMonthEnd() {
        long now = at("2024-03-31T00:59:59");
        ScheduleItem month = item("M", "01", "30");
        month.scheduleDay = "99";
        assertEquals(at("2024-04-30T00:30:00"), NextSchedule.time(month, now, LONDON));
        ScheduleItem week = item("W", "01", "30");
        week.scheduleDayOfTheWeek = "1000000";
        assertEquals(at("2024-04-07T00:30:00"), NextSchedule.time(week, now, LONDON));
        assertEquals(at("2024-04-01T00:30:00"), NextSchedule.time(item("D", "01", "30"), now, LONDON));
        assertEquals(at("2024-03-31T01:30:00"), NextSchedule.time(item("H", "00", "30"), now, LONDON));
    }

    @Test public void onlyFirstOccurrenceOfRepeatedTimeIsEligible() {
        long first = at("2024-10-27T00:30:00");
        ScheduleItem day = item("D", "01", "30");
        assertEquals(first, NextSchedule.time(day, first - 1, LONDON));
        for (long now : new long[]{first, at("2024-10-27T01:05:00")}) {
            assertEquals(at("2024-10-28T01:30:00"), NextSchedule.time(day, now, LONDON));
            assertEquals(at("2024-10-27T02:30:00"), NextSchedule.time(item("H", "00", "30"), now, LONDON));
        }
    }

    @Test public void intervalsKeepElapsedMinutesAndOverdueCatchUpWithoutMutatingTheAnchor() {
        ScheduleItem interval = item("I", "00", "05");
        long start = at("2024-03-31T00:58:27.123");
        long due = at("2024-03-31T01:03:00");
        assertEquals(due, NextSchedule.time(interval, start, LONDON));
        assertEquals(0, interval.scheduleLastExecTime);
        interval.scheduleLastExecTime = start;
        assertEquals(due, NextSchedule.time(interval, due, LONDON));
        assertEquals(due, NextSchedule.time(interval, due + 7200000, LONDON));
        assertEquals(start, interval.scheduleLastExecTime);
        interval.scheduleMinutes = "1440"; // legacy import limit
        assertEquals(at("2024-04-01T00:58:00"), NextSchedule.time(interval, start, LONDON));
        interval.scheduleLastExecTime = Long.MAX_VALUE;
        assertEquals(NextSchedule.NONE, NextSchedule.time(interval, start, UTC));
    }

    @Test public void invalidFieldsNeverTurnIntoAlarms() {
        long now = at("2024-01-01T00:00:00");
        ScheduleItem week = item("W", "10", "20");
        for (String mask : new String[]{"", "1", "0000000", "11111111", "101x000", null}) {
            week.scheduleDayOfTheWeek = mask;
            assertEquals(NextSchedule.NONE, NextSchedule.time(week, now, UTC));
        }
        for (String value : new String[]{"0", "32", "98", "100", "x", "", "-1", "+1", null}) {
            ScheduleItem month = item("M", "00", "00");
            month.scheduleDay = value;
            assertEquals(NextSchedule.NONE, NextSchedule.time(month, now, UTC));
        }
        for (ScheduleItem bad : Arrays.asList(item("D", "24", "00"), item("D", null, "00"),
                item("H", "00", "60"), item("H", "00", "2x"), item("?", "12", "30"),
                item("I", "00", "00"), item("I", "00", "1441"), item("I", "00", "4294967297"))) {
            assertEquals(NextSchedule.NONE, NextSchedule.time(bad, now, UTC));
        }
    }

    @Test public void earliestGroupExcludesInvalidDisabledAndLaterJobs() {
        ScheduleItem off = item("D", "00", "01");
        off.scheduleName = "disabled";
        off.scheduleEnabled = false;
        ScheduleItem bad = item("W", "00", "02");
        bad.scheduleDayOfTheWeek = "1";
        ScheduleItem broken = item("M", "00", "03");
        broken.scheduleDay = "n/a";
        long now = at("2024-04-01T00:00:00");
        NextSchedule result = NextSchedule.select(Arrays.asList(off, bad, broken, item("I", "00", "10"),
                item("H", "00", "05"), item("D", "00", "05")), now, UTC);
        assertEquals(at("2024-04-01T00:05:00"), result.time);
        assertEquals("D,H", result.names);
        assertEquals(result.time, result.timeFor("D"));
        assertEquals(result.time, result.timeFor("H"));
        assertEquals(at("2024-04-01T00:10:00"), result.timeFor("I"));
        assertEquals(NextSchedule.NONE, result.timeFor("W"));
        assertTrue(result.hasErrors);
        assertEquals(NextSchedule.NONE, NextSchedule.select(Arrays.asList(off, bad), now, UTC).time);
    }

    @Test public void malformedPayloadNamesCannotRedirectOrSuppressOtherJobs() {
        ScheduleItem first = item("D", "00", "01");
        ScheduleItem duplicate = item("D", "00", "05");
        ScheduleItem split = item("H", "00", "02");
        split.scheduleName = "one,two";
        NextSchedule result = NextSchedule.select(Arrays.asList(first, duplicate, split, item("I", "00", "05")),
                at("2024-01-01T00:00:00"), UTC);
        assertEquals("I", result.names);
        assertTrue(result.hasErrors);
    }

    @Test public void oversizedTieKeepsAParseableGroupAndIdentifiesTheExcess() {
        ArrayList<ScheduleItem> items = new ArrayList<>();
        long now = at("2024-01-01T00:00:00");
        for (int i = 1000; i < 2001; i++) {
            ScheduleItem s = item("D", "12", "00");
            s.scheduleName = "sync" + i;
            items.add(s);
        }
        NextSchedule result = NextSchedule.select(items, now, UTC);
        TriggerParser.Trigger payload = TriggerParser.parseTimer(ScheduleConstants.SCHEDULER_INTENT_TIMER_EXPIRED,
                Collections.singletonMap(ScheduleConstants.SCHEDULER_SCHEDULE_NAME_KEY, result.names));
        assertNotNull(payload);
        assertEquals(1000, payload.names.length);
        assertTrue(result.hasErrors);
        assertTrue(result.exceedsLimit("sync2000"));
        assertEquals(NextSchedule.NONE, result.timeFor("sync2000"));
        items.remove(1000);
        result = NextSchedule.select(items, now, UTC);
        assertFalse(result.hasErrors);
        assertFalse(result.exceedsLimit("sync1999"));
        assertEquals(result.time, result.timeFor("sync1999"));
    }

    @Test public void coldDisplayCanReconstructAnOverduePendingWallMinute() {
        ScheduleItem daily = item("D", "10", "15");
        ScheduleItem hourly = item("H", "00", "15");
        long registered = at("2024-05-01T10:15:00");
        NextSchedule pending = NextSchedule.pending(Arrays.asList(daily, hourly), registered, UTC);
        assertEquals(registered, pending.time);
        assertEquals("D,H", pending.names);
        assertNull(NextSchedule.pending(Arrays.asList(daily, hourly), registered - 60000, UTC));
        assertNull(NextSchedule.pending(Arrays.asList(daily), 0, UTC));
    }

    @Test public void twoIntervalsWithIdenticalLondonClockLabelsAreDistinctInstants() {
        ScheduleItem early = item("I", "00", "10");
        early.scheduleName = "early";
        ScheduleItem late = item("I", "00", "70");
        early.scheduleLastExecTime = late.scheduleLastExecTime = at("2024-10-27T00:20:00");
        NextSchedule result = NextSchedule.select(Arrays.asList(late, early), early.scheduleLastExecTime, LONDON);
        assertEquals(at("2024-10-27T00:30:00"), result.time);
        assertEquals("early", result.names);
        assertFalse(result.hasErrors);

        // 01:50 BST precedes 01:10 GMT despite sorting after it as text.
        early.scheduleMinutes = "30";
        late.scheduleMinutes = "50";
        result = NextSchedule.select(Arrays.asList(late, early), early.scheduleLastExecTime, LONDON);
        assertEquals(at("2024-10-27T00:50:00"), result.time);
        assertEquals("early", result.names);
    }
}
