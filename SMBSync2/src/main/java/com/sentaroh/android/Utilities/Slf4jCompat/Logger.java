package com.sentaroh.android.Utilities.Slf4jCompat;

import org.slf4j.LoggerOption;
import org.slf4j.LoggerWriter;

/**
 * Clean-room port of the WrapperForSlf4j-1.0.2 stub's Logger class
 * (bytecode-recovered semantics: '[Level]' 6-char tags, single-space
 * separators, optional convDateTime prefix, synchronized StringBuilder
 * assembly, routing through the shared LoggerOption statics), living at
 * its RELOCATED package so the repacked Utilities-1.0.19-noslf4j.aar can
 * keep its pre-compiled invokevirtual links against a class-shaped
 * Logger without defining org/slf4j classes in the APK.
 *
 * The app drives logging through ONE knob set (GlobalParameters calls
 * setWriter/setAppendTime/setLogOption on the org.slf4j interface); this
 * class reads the same LoggerOption statics, so the aar's log lines obey
 * the app's log-level settings exactly as they did when the stub owned
 * the namespace.
 */
public class Logger {

    private static final String LINE_SEP = " ";
    private static final String TAG_INFO = "[Info ]";
    private static final String TAG_DEBUG = "[Debug]";
    private static final String TAG_WARN = "[Warn ]";
    private static final String TAG_TRACE = "[Trace]";
    private static final String TAG_ERROR = "[Error]";

    private final String mClassName;
    private final boolean zipHelper;
    private final StringBuilder logBuilder = new StringBuilder(1024);

    public Logger(Class<?> clazz, LoggerOption unused) {
        // the stub took (Class, LoggerOption) and stored getClass().getName();
        // the option object was a singleton whose statics the instance read.
        this.mClassName = clazz.getName();
        zipHelper = clazz == com.sentaroh.android.Utilities.ZipUtil.class
                || clazz == com.sentaroh.android.Utilities.BufferedZipFile.class;
    }

    private synchronized void putLogMsg(Exception e, String... msgs) {
        this.logBuilder.setLength(0);
        if (LoggerOption.appendTime) {
            this.logBuilder.append(convDateTime(System.currentTimeMillis())).append(LINE_SEP);
        }
        for (String msg : msgs) {
            this.logBuilder.append(msg).append(LINE_SEP);
        }
        if (e != null && zipHelper) {
            // Keep the operation and error type, never a ZIP library's raw cause chain.
            this.logBuilder.append(e.getClass().getSimpleName());
        } else if (e != null) {
            java.io.StringWriter sw = new java.io.StringWriter();
            java.io.PrintWriter pw = new java.io.PrintWriter(sw);
            e.printStackTrace(pw);
            this.logBuilder.append("\n").append(sw.toString());
        }
        writeMsg(this.logBuilder.toString());
    }

    private void writeMsg(String msg) {
        LoggerWriter lw = LoggerOption.logWriter;
        if (lw != null) {
            lw.write(msg);
        }
    }

    public void setWriter(LoggerWriter lw) {
        LoggerOption.logWriter = lw;
    }

    public void setAppendTime(boolean appendTime) {
        LoggerOption.appendTime = appendTime;
    }

    public void setLogOption(boolean debug, boolean error, boolean info, boolean trace, boolean warn) {
        LoggerOption.debugEnabled = debug;
        LoggerOption.errorEnabled = error;
        LoggerOption.infoEnabled = info;
        LoggerOption.traceEnabled = trace;
        LoggerOption.warnEnabled = warn;
    }

    public void info(String msg, Exception e) {
        if (isInfoEnabled()) putLogMsg(e, TAG_INFO, this.mClassName, msg);
    }

    public void debug(String msg, Exception e) {
        if (isDebugEnabled()) putLogMsg(e, TAG_DEBUG, this.mClassName, msg);
    }

    public void warn(String msg, Exception e) {
        if (isWarnEnabled()) putLogMsg(e, TAG_WARN, this.mClassName, msg);
    }

    public void trace(String msg, Exception e) {
        if (isTraceEnabled()) putLogMsg(e, TAG_TRACE, this.mClassName, msg);
    }

    public void error(String msg, Exception e) {
        if (isErrorEnabled()) putLogMsg(e, TAG_ERROR, this.mClassName, msg);
    }

    public void info(String msg) {
        info(msg, null);
    }

    public void debug(String msg) {
        debug(msg, null);
    }

    public void warn(String msg) {
        warn(msg, null);
    }

    public void trace(String msg) {
        trace(msg, null);
    }

    public void error(String msg) {
        error(msg, null);
    }

    public boolean isDebugEnabled() {
        return LoggerOption.debugEnabled;
    }

    public boolean isInfoEnabled() {
        return LoggerOption.infoEnabled;
    }

    public boolean isErrorEnabled() {
        return LoggerOption.errorEnabled;
    }

    public boolean isTraceEnabled() {
        return LoggerOption.traceEnabled;
    }

    public boolean isWarnEnabled() {
        return LoggerOption.warnEnabled;
    }

    /**
     * Bytecode-faithful port of the stub's private static convDateTime:
     * 'yyyy/M/d' with zero-padded 2-digit month/day, space, zero-padded
     * 2-digit hh:mm:ss, '.', then millis zero-padded to 3 digits (the
     * stub padded >9 with one '0', <=9 with two — 3-width total).
     */
    private static String convDateTime(long ms) {
        java.util.Calendar cal = new java.util.GregorianCalendar();
        cal.setTimeInMillis(ms);
        int year = cal.get(java.util.Calendar.YEAR);
        int month = cal.get(java.util.Calendar.MONTH) + 1;
        int day = cal.get(java.util.Calendar.DAY_OF_MONTH);
        int hour = cal.get(java.util.Calendar.HOUR_OF_DAY);
        int min = cal.get(java.util.Calendar.MINUTE);
        int sec = cal.get(java.util.Calendar.SECOND);
        int millis = cal.get(java.util.Calendar.MILLISECOND);
        StringBuilder sb = new StringBuilder(64);
        sb.append(year).append('/');
        if (month > 9) sb.append(month); else sb.append('0').append(month);
        sb.append('/');
        if (day > 9) sb.append(day); else sb.append('0').append(day);
        sb.append(' ');
        if (hour > 9) sb.append(hour); else sb.append('0').append(hour);
        sb.append(':');
        if (min > 9) sb.append(min); else sb.append('0').append(min);
        sb.append(':');
        if (sec > 9) sb.append(sec); else sb.append('0').append(sec);
        sb.append('.');
        if (millis > 99) sb.append(millis);
        else if (millis > 9) sb.append('0').append(millis);
        else sb.append("00").append(millis);
        return sb.toString();
    }
}
