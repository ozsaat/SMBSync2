package com.sentaroh.android.Utilities;

import java.util.GregorianCalendar;

/**
 * Clean-room port of the Utilities-1.0.19 aar's StringUtil
 * (bytecode-recovered semantics, phase17 Stage A' leaf): the five
 * timestamp renderers consumed throughout the app's log/history/
 * message text (40 app sites + 8 surviving-aar sites), plus
 * isNumericString and the hex dumpers (getHexString also feeds
 * EncryptUtil's v9 time-prefix assembly). Behaviour frozen by the
 * phase14 StringUtilTest oracle (UTC-pinned formats).
 */
public class StringUtil {

    public StringUtil() {
    }

    public static final String convDateTimeTo_HourMinSecMili(long time) {
        GregorianCalendar gcal = new GregorianCalendar();
        gcal.setTimeInMillis(time);
        int hours = gcal.get(GregorianCalendar.HOUR_OF_DAY);
        int minutes = gcal.get(GregorianCalendar.MINUTE);
        int second = gcal.get(GregorianCalendar.SECOND);
        int ms = gcal.get(GregorianCalendar.MILLISECOND);
        String s_hours = String.valueOf(hours);
        String s_minutes = String.valueOf(minutes);
        String s_second = String.valueOf(second);
        String s_ms = String.valueOf(ms);
        StringBuilder sb = new StringBuilder(64);
        if (hours > 9) {
            sb.append(s_hours);
        } else {
            sb.append("0").append(s_hours);
        }
        sb.append(":");
        if (minutes > 9) {
            sb.append(s_minutes);
        } else {
            sb.append("0").append(s_minutes);
        }
        sb.append(":");
        if (second > 9) {
            sb.append(s_second);
        } else {
            sb.append("0").append(s_second);
        }
        sb.append(".");
        if (ms > 99) {
            sb.append(s_ms);
        } else if (ms > 9) {
            sb.append("0").append(s_ms);
        } else {
            sb.append("00").append(s_ms);
        }
        return sb.toString();
    }

    public static final String convDateTimeTo_YearMonthDayHourMinSecMili(long time) {
        GregorianCalendar gcal = new GregorianCalendar();
        gcal.setTimeInMillis(time);
        int yyyy = gcal.get(GregorianCalendar.YEAR);
        int month = gcal.get(GregorianCalendar.MONTH) + 1;
        int day = gcal.get(GregorianCalendar.DAY_OF_MONTH);
        int hours = gcal.get(GregorianCalendar.HOUR_OF_DAY);
        int minutes = gcal.get(GregorianCalendar.MINUTE);
        int second = gcal.get(GregorianCalendar.SECOND);
        int ms = gcal.get(GregorianCalendar.MILLISECOND);
        String s_yyyy = String.valueOf(yyyy);
        String s_month = String.valueOf(month);
        String s_day = String.valueOf(day);
        String s_hours = String.valueOf(hours);
        String s_minutes = String.valueOf(minutes);
        String s_second = String.valueOf(second);
        String s_ms = String.valueOf(ms);
        StringBuilder sb = new StringBuilder(64).append(s_yyyy).append("/");
        if (month > 9) {
            sb.append(s_month);
        } else {
            sb.append("0").append(s_month);
        }
        sb.append("/");
        if (day > 9) {
            sb.append(s_day);
        } else {
            sb.append("0").append(s_day);
        }
        sb.append(" ");
        if (hours > 9) {
            sb.append(s_hours);
        } else {
            sb.append("0").append(s_hours);
        }
        sb.append(":");
        if (minutes > 9) {
            sb.append(s_minutes);
        } else {
            sb.append("0").append(s_minutes);
        }
        sb.append(":");
        if (second > 9) {
            sb.append(s_second);
        } else {
            sb.append("0").append(s_second);
        }
        sb.append(".");
        if (ms > 99) {
            sb.append(s_ms);
        } else if (ms > 9) {
            sb.append("0").append(s_ms);
        } else {
            sb.append("00").append(s_ms);
        }
        return sb.toString();
    }

    public static final String convDateTimeTo_YearMonthDayHourMinSec(long time) {
        GregorianCalendar gcal = new GregorianCalendar();
        gcal.setTimeInMillis(time);
        int yyyy = gcal.get(GregorianCalendar.YEAR);
        int month = gcal.get(GregorianCalendar.MONTH) + 1;
        int day = gcal.get(GregorianCalendar.DAY_OF_MONTH);
        int hours = gcal.get(GregorianCalendar.HOUR_OF_DAY);
        int minutes = gcal.get(GregorianCalendar.MINUTE);
        int second = gcal.get(GregorianCalendar.SECOND);
        String s_yyyy = String.valueOf(yyyy);
        String s_month = String.valueOf(month);
        String s_day = String.valueOf(day);
        String s_hours = String.valueOf(hours);
        String s_minutes = String.valueOf(minutes);
        String s_second = String.valueOf(second);
        StringBuilder sb = new StringBuilder(64).append(s_yyyy).append("/");
        if (month > 9) {
            sb.append(s_month);
        } else {
            sb.append("0").append(s_month);
        }
        sb.append("/");
        if (day > 9) {
            sb.append(s_day);
        } else {
            sb.append("0").append(s_day);
        }
        sb.append(" ");
        if (hours > 9) {
            sb.append(s_hours);
        } else {
            sb.append("0").append(s_hours);
        }
        sb.append(":");
        if (minutes > 9) {
            sb.append(s_minutes);
        } else {
            sb.append("0").append(s_minutes);
        }
        sb.append(":");
        if (second > 9) {
            sb.append(s_second);
        } else {
            sb.append("0").append(s_second);
        }
        return sb.toString();
    }

    public static final String convDateTimeTo_YearMonthDayHourMin(long time) {
        GregorianCalendar gcal = new GregorianCalendar();
        gcal.setTimeInMillis(time);
        int yyyy = gcal.get(GregorianCalendar.YEAR);
        int month = gcal.get(GregorianCalendar.MONTH) + 1;
        int day = gcal.get(GregorianCalendar.DAY_OF_MONTH);
        int hours = gcal.get(GregorianCalendar.HOUR_OF_DAY);
        int minutes = gcal.get(GregorianCalendar.MINUTE);
        String s_yyyy = String.valueOf(yyyy);
        String s_month = String.valueOf(month);
        String s_day = String.valueOf(day);
        String s_hours = String.valueOf(hours);
        String s_minutes = String.valueOf(minutes);
        StringBuilder sb = new StringBuilder(64).append(s_yyyy).append("/");
        if (month > 9) {
            sb.append(s_month);
        } else {
            sb.append("0").append(s_month);
        }
        sb.append("/");
        if (day > 9) {
            sb.append(s_day);
        } else {
            sb.append("0").append(s_day);
        }
        sb.append(" ");
        if (hours > 9) {
            sb.append(s_hours);
        } else {
            sb.append("0").append(s_hours);
        }
        sb.append(":");
        if (minutes > 9) {
            sb.append(s_minutes);
        } else {
            sb.append("0").append(s_minutes);
        }
        return sb.toString();
    }

    public static final String convDateTimeTo_MonthDayHourMin(long time) {
        GregorianCalendar gcal = new GregorianCalendar();
        gcal.setTimeInMillis(time);
        int month = gcal.get(GregorianCalendar.MONTH) + 1;
        int day = gcal.get(GregorianCalendar.DAY_OF_MONTH);
        int hours = gcal.get(GregorianCalendar.HOUR_OF_DAY);
        int minutes = gcal.get(GregorianCalendar.MINUTE);
        String s_month = String.valueOf(month);
        String s_day = String.valueOf(day);
        String s_hours = String.valueOf(hours);
        String s_minutes = String.valueOf(minutes);
        StringBuilder sb = new StringBuilder(64);
        if (month > 9) {
            sb.append(s_month);
        } else {
            sb.append("0").append(s_month);
        }
        sb.append("/");
        if (day > 9) {
            sb.append(s_day);
        } else {
            sb.append("0").append(s_day);
        }
        sb.append(" ");
        if (hours > 9) {
            sb.append(s_hours);
        } else {
            sb.append("0").append(s_hours);
        }
        sb.append(":");
        if (minutes > 9) {
            sb.append(s_minutes);
        } else {
            sb.append("0").append(s_minutes);
        }
        return sb.toString();
    }

    public static final boolean isNumericString(String str) {
        boolean result = true;
        try {
            long l = Long.parseLong(str);
        } catch (NumberFormatException nfe) {
            result = false;
        }
        return result;
    }

    public static final String getDumpFormatHexString(byte[] in, int offset, int count) {
        String str = "";
        for (int i = offset; i < offset + count; ++i) {
            if (i % 16 == 0) {
                if (i != 0) {
                    str = str + "\n";
                }
                str = str + String.format("%08x ", i);
                str = str + String.format("%02x ", in[i]);
                continue;
            }
            str = str + String.format("%02x ", in[i]);
        }
        return str;
    }

    public static final String getHexString(byte[] in, int offset, int count) {
        String str = "";
        for (int i = offset; i < offset + count; ++i) {
            str = str + String.format("%02x", in[i]);
        }
        return str;
    }
}
