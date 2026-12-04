package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.TimeZone;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * phase14 Stage-A prep oracle for StringUtil (com.sentaroh.android.Utilities
 * — today inside the Utilities-1.0.19-noslf4j.aar binary; phase17 ports it
 * to source). Written RED-FIRST against a classpath-shadowing mutant.
 *
 * These are behaviour-freeze pins for the exact outputs the phase17 port
 * must reproduce: the five timestamp renderers (consumed throughout the
 * app's log/history/message text), isNumericString, and the hex dumpers.
 *
 * Timezone discipline: the renderers use the JVM default TimeZone, so the
 * tests pin UTC for determinism and RESTORE the original afterwards (the
 * oracles describe format, and this file must never leak TZ state into
 * the other suites).
 */
public class StringUtilTest {

    private TimeZone savedTz;

    @Before
    public void pinUtc() {
        savedTz = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    @After
    public void restoreTz() {
        TimeZone.setDefault(savedTz);
    }

    // ---- timestamp renderers (epoch + a loaded instant, UTC-pinned) ------

    @Test
    public void convDateTime_epochRendersFixedFormats() {
        assertEquals("00:00:00.000", StringUtil.convDateTimeTo_HourMinSecMili(0L));
        assertEquals("1970/01/01 00:00:00.000",
                StringUtil.convDateTimeTo_YearMonthDayHourMinSecMili(0L));
        assertEquals("1970/01/01 00:00:00",
                StringUtil.convDateTimeTo_YearMonthDayHourMinSec(0L));
        assertEquals("1970/01/01 00:00",
                StringUtil.convDateTimeTo_YearMonthDayHourMin(0L));
        assertEquals("01/01 00:00", StringUtil.convDateTimeTo_MonthDayHourMin(0L));
    }

    @Test
    public void convDateTime_loadedInstantRendersExpectedText() {
        long t = 1234567890123L; // 2009-02-13 23:31:30.123 UTC
        assertEquals("23:31:30.123", StringUtil.convDateTimeTo_HourMinSecMili(t));
        assertEquals("2009/02/13 23:31:30.123",
                StringUtil.convDateTimeTo_YearMonthDayHourMinSecMili(t));
        assertEquals("2009/02/13 23:31:30",
                StringUtil.convDateTimeTo_YearMonthDayHourMinSec(t));
        assertEquals("2009/02/13 23:31",
                StringUtil.convDateTimeTo_YearMonthDayHourMin(t));
        assertEquals("02/13 23:31", StringUtil.convDateTimeTo_MonthDayHourMin(t));
    }

    // ---- isNumericString ----------------------------------------------------

    @Test
    public void isNumericString_tableOfBehaviours() {
        assertTrue(StringUtil.isNumericString("123"));
        assertTrue("leading zeros stay numeric", StringUtil.isNumericString("000000"));
        assertTrue("negative parses as numeric (parseInt contract)",
                StringUtil.isNumericString("-1"));
        assertFalse("empty is NOT numeric", StringUtil.isNumericString(""));
        assertFalse("fraction is NOT numeric", StringUtil.isNumericString("12.3"));
        assertFalse("embedded space is NOT numeric", StringUtil.isNumericString(" 12"));
        assertFalse("letters are NOT numeric", StringUtil.isNumericString("12a"));
        assertFalse("null is NOT numeric (no NPE)", StringUtil.isNumericString(null));
    }

    // ---- hex dumpers ----------------------------------------------------------

    @Test
    public void getHexString_isLowerCasePairsNoSeparator() {
        byte[] b = {(byte) 0x00, (byte) 0xAB, (byte) 0xFF};
        assertEquals("00abff", StringUtil.getHexString(b, 0, b.length));
    }

    @Test
    public void getDumpFormatHexString_offsetRowAndAsciiStride() {
        byte[] twenty = new byte[20];
        for (int i = 0; i < 20; i++) twenty[i] = (byte) (0xA0 + i);
        String dump = StringUtil.getDumpFormatHexString(twenty, 0, 20);
        String[] lines = dump.split("\n");
        assertEquals(2, lines.length);
        assertEquals("00000000 a0 a1 a2 a3 a4 a5 a6 a7 a8 a9 aa ab ac ad ae af ",
                lines[0]);
        assertEquals("00000010 b0 b1 b2 b3 ", lines[1]);
        // nonzero offset: address counter follows the offset, content slice
        byte[] ten = new byte[10];
        for (int i = 0; i < 10; i++) ten[i] = (byte) i;
        assertEquals("04 05 06 ",
                StringUtil.getDumpFormatHexString(ten, 4, 3));
    }
}
