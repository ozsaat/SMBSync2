package com.sentaroh.android.SMBSync2;

import static com.sentaroh.android.SMBSync2.TriggerParser.parsePublic;
import static com.sentaroh.android.SMBSync2.TriggerParser.parseTimer;
import static java.util.Collections.emptyMap;
import static java.util.Collections.singletonMap;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class TriggerParserTest {
    private static final String START = "com.sentaroh.android.SMBSync2.ACTION_START_SYNC";
    private static final String AUTO = "com.sentaroh.android.SMBSync2.ACTION_AUTO_SYNC";
    private static final String TIMER = "com.sentaroh.android.SMBSync2.ACTION_TIMER_EXPIRED";
    private static final String SCHEDULE = "scheduler_schedule_name_key";

    @Test public void namedTasksPreserveOrderAndSpelling() {
        TriggerParser.Trigger trigger = parsePublic(START, singletonMap("SyncProfile", "旅行,My photos, A "));
        assertEquals(START, trigger.action);
        assertArrayEquals(new String[]{"旅行", "My photos", " A "}, trigger.names);
    }

    @Test public void absentBundleMeansAutomaticWithOriginalAttribution() {
        for (String action : new String[]{START, AUTO}) {
            TriggerParser.Trigger trigger = parsePublic(action, null);
            assertEquals(action, trigger.action);
            assertNull(trigger.names);
        }
    }

    @Test public void presentBundleMustHaveExactlyTheExpectedKey() {
        assertNull(parsePublic(START, emptyMap()));
        assertNull(parsePublic(START, singletonMap("syncProfile", "a")));
        assertNull(parsePublic(AUTO, singletonMap("SyncProfile", "a")));
        assertNull(parsePublic(AUTO, emptyMap()));
        Map<String, Object> mixed = new HashMap<>();
        mixed.put("SyncProfile", "a");
        mixed.put(SCHEDULE, "daily");
        assertNull(parsePublic(START, mixed));
        assertNull(parseTimer(TIMER, mixed));
    }

    @Test public void nullAndNonStringsNeverBecomeAutomatic() {
        for (Object value : new Object[]{null, 1, true, new String[]{"a"}, new StringBuilder("a")}) {
            assertNull(parsePublic(START, singletonMap("SyncProfile", value)));
            assertNull(parseTimer(TIMER, singletonMap(SCHEDULE, value)));
        }
    }

    @Test public void emptyElementsAndDuplicatesRejectTheWholeList() {
        for (String value : new String[]{"", " ", ",a", "a,,b", "a,", "a,  ,b", "a,a", "a,A", "a\nb"}) {
            assertNull(value, parsePublic(START, singletonMap("SyncProfile", value)));
        }
    }

    @Test public void namesAndCountAreBoundedBeforeQueuing() {
        String name = "x".repeat(64);
        assertEquals(name, parsePublic(START, singletonMap("SyncProfile", name)).names[0]);
        assertNull(parsePublic(START, singletonMap("SyncProfile", name + "x")));
        StringBuilder list = new StringBuilder("0");
        for (int i = 1; i < 1000; i++) list.append(',').append(i);
        assertEquals(1000, parsePublic(START, singletonMap("SyncProfile", list.toString())).names.length);
        assertNull(parsePublic(START, singletonMap("SyncProfile", list + ",1000")));
        assertNull(parsePublic(START, singletonMap("SyncProfile", ",".repeat(100000))));
    }

    @Test public void unknownOrInternalActionsNeverPassPublicParser() {
        for (String action : new String[]{null, "", "OTHER", START + " ", TIMER, ScheduleConstants.SCHEDULER_INTENT_SET_TIMER}) {
            assertNull(parsePublic(action, null));
            assertNull(parsePublic(action, singletonMap("SyncProfile", "a")));
            assertNull(parsePublic(action, singletonMap(SCHEDULE, "daily")));
        }
    }

    @Test public void timerNeedsItsOwnActionAndScheduleList() {
        assertNull(parseTimer(START, singletonMap(SCHEDULE, "daily")));
        assertNull(parseTimer(TIMER, null));
        assertNull(parseTimer(TIMER, singletonMap("SyncProfile", "a")));
        assertNull(parseTimer(TIMER, singletonMap(SCHEDULE, "daily,")));
        TriggerParser.Trigger timer = parseTimer(TIMER, singletonMap(SCHEDULE, "daily,night"));
        assertEquals(TIMER, timer.action);
        assertArrayEquals(new String[]{"daily", "night"}, timer.names);
    }
}
