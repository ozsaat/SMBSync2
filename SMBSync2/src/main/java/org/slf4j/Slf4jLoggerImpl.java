package org.slf4j;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * The Android logging adapter behind LoggerFactory (phase06). Emits to
 * android.util.Log under the SMBSync2-JCIFS tag AND to the legacy
 * LoggerWriter sink the app installs (setWriter), so library logging
 * shows up in the in-app SMBSync2 log exactly as it did under the
 * WrapperForSlf4j stub era. Level gates honour the LoggerOption statics
 * the app toggles via setLogOption(...).
 */
class Slf4jLoggerImpl implements Logger {

    private static final ConcurrentMap<String, Logger> CACHE = new ConcurrentHashMap<String, Logger>();

    private final String mName;
    private final boolean smb;

    private Slf4jLoggerImpl(String name) {
        this.mName = name;
        // R8 keeps jcifs.** but can rename the app's resolver.
        smb = name.startsWith("jcifs.") || name.startsWith("com.sentaroh.jcifs.")
                || name.equals(com.sentaroh.jcifs.JcifsUtil.class.getName());
    }

    static Logger get(Class<?> clazz) {
        return get(clazz.getName());
    }

    static Logger get(String name) {
        Logger cached = CACHE.get(name);
        if (cached == null) {
            cached = CACHE.putIfAbsent(name, new Slf4jLoggerImpl(name));
            if (cached == null) {
                cached = CACHE.get(name);
            }
        }
        return cached;
    }

    // legacy knobs reachable from app code through the Logger handle
    // (GlobalParameters calls these on the logger returned by
    // LoggerFactory.getLogger(GlobalParameters.class))

    public void setWriter(LoggerWriter lw) {
        LoggerOption.logWriter = lw;
    }

    public void setAppendTime(boolean v) {
        LoggerOption.appendTime = v;
    }

    public void setLogOption(boolean debug, boolean error, boolean info, boolean trace, boolean warn) {
        LoggerOption.debugEnabled = debug;
        LoggerOption.errorEnabled = error;
        LoggerOption.infoEnabled = info;
        LoggerOption.traceEnabled = trace;
        LoggerOption.warnEnabled = warn;
    }

    String formatLine(char level, String msg, Throwable t) {
        StringBuilder sb = new StringBuilder();
        if (LoggerOption.appendTime) {
            sb.append(new java.text.SimpleDateFormat("HH:mm:ss.SSS").format(new java.util.Date())).append(' ');
        }
        sb.append(level).append('/').append(mName).append(": ");
        // SMB trace payloads can include packet dumps. Neither free text nor
        // Throwable messages are safe for Logcat or the persistent writer.
        if (smb) return sb.append(t == null ? "SMB" : t.getClass().getSimpleName()).toString();
        sb.append(msg);
        if (t != null) {
            sb.append(" <").append(t.getClass().getName());
            if (t.getMessage() != null) {
                sb.append(": ").append(t.getMessage());
            }
            sb.append('>');
        }
        return sb.toString();
    }

    private void emit(char level, String msg, Throwable t) {
        String line = formatLine(level, msg, t);
        android.util.Log.println(android.util.Log.INFO, "SMBSync2-JCIFS", line);
        LoggerWriter lw = LoggerOption.logWriter;
        if (lw != null) {
            lw.write(line);
        }
    }

    private static String fmt(String format, Object arg) {
        return format == null ? "null" : format.replace("{}", String.valueOf(arg));
    }

    private static String fmt(String format, Object arg1, Object arg2) {
        String s = format == null ? "null" : format;
        s = s.replaceFirst("\\{\\}", String.valueOf(arg1));
        return s.replaceFirst("\\{\\}", String.valueOf(arg2));
    }

    private static String fmt(String format, Object... args) {
        String s = format == null ? "null" : format;
        for (Object a : args) {
            int i = s.indexOf("{}");
            if (i < 0) {
                break;
            }
            s = s.substring(0, i) + String.valueOf(a) + s.substring(i + 2);
        }
        return s;
    }

    @Override
    public String getName() {
        return this.mName;
    }

    @Override
    public boolean isTraceEnabled() {
        return !smb && LoggerOption.traceEnabled;
    }

    @Override
    public void trace(String msg) {
        if (isTraceEnabled()) {
            emit('T', msg, null);
        }
    }

    @Override
    public void trace(String format, Object arg) {
        if (isTraceEnabled()) {
            emit('T', fmt(format, arg), null);
        }
    }

    @Override
    public void trace(String format, Object arg1, Object arg2) {
        if (isTraceEnabled()) {
            emit('T', fmt(format, arg1, arg2), null);
        }
    }

    @Override
    public void trace(String format, Object... arguments) {
        if (isTraceEnabled()) {
            emit('T', fmt(format, arguments), null);
        }
    }

    @Override
    public void trace(String msg, Throwable t) {
        if (isTraceEnabled()) {
            emit('T', msg, t);
        }
    }

    @Override
    public boolean isDebugEnabled() {
        return !smb && LoggerOption.debugEnabled;
    }

    @Override
    public void debug(String msg) {
        if (isDebugEnabled()) {
            emit('D', msg, null);
        }
    }

    @Override
    public void debug(String format, Object arg) {
        if (isDebugEnabled()) {
            emit('D', fmt(format, arg), null);
        }
    }

    @Override
    public void debug(String format, Object arg1, Object arg2) {
        if (isDebugEnabled()) {
            emit('D', fmt(format, arg1, arg2), null);
        }
    }

    @Override
    public void debug(String format, Object... arguments) {
        if (isDebugEnabled()) {
            emit('D', fmt(format, arguments), null);
        }
    }

    @Override
    public void debug(String msg, Throwable t) {
        if (isDebugEnabled()) {
            emit('D', msg, t);
        }
    }

    @Override
    public boolean isInfoEnabled() {
        return LoggerOption.infoEnabled;
    }

    @Override
    public void info(String msg) {
        if (isInfoEnabled()) {
            emit('I', msg, null);
        }
    }

    @Override
    public void info(String format, Object arg) {
        if (isInfoEnabled()) {
            emit('I', fmt(format, arg), null);
        }
    }

    @Override
    public void info(String format, Object arg1, Object arg2) {
        if (isInfoEnabled()) {
            emit('I', fmt(format, arg1, arg2), null);
        }
    }

    @Override
    public void info(String format, Object... arguments) {
        if (isInfoEnabled()) {
            emit('I', fmt(format, arguments), null);
        }
    }

    @Override
    public void info(String msg, Throwable t) {
        if (isInfoEnabled()) {
            emit('I', msg, t);
        }
    }

    @Override
    public boolean isWarnEnabled() {
        return LoggerOption.warnEnabled;
    }

    @Override
    public void warn(String msg) {
        if (isWarnEnabled()) {
            emit('W', msg, null);
        }
    }

    @Override
    public void warn(String format, Object arg) {
        if (isWarnEnabled()) {
            emit('W', fmt(format, arg), null);
        }
    }

    @Override
    public void warn(String format, Object arg1, Object arg2) {
        if (isWarnEnabled()) {
            emit('W', fmt(format, arg1, arg2), null);
        }
    }

    @Override
    public void warn(String format, Object... arguments) {
        if (isWarnEnabled()) {
            emit('W', fmt(format, arguments), null);
        }
    }

    @Override
    public void warn(String msg, Throwable t) {
        if (isWarnEnabled()) {
            emit('W', msg, t);
        }
    }

    @Override
    public boolean isErrorEnabled() {
        return LoggerOption.errorEnabled;
    }

    @Override
    public void error(String msg) {
        if (isErrorEnabled()) {
            emit('E', msg, null);
        }
    }

    @Override
    public void error(String format, Object arg) {
        if (isErrorEnabled()) {
            emit('E', fmt(format, arg), null);
        }
    }

    @Override
    public void error(String format, Object arg1, Object arg2) {
        if (isErrorEnabled()) {
            emit('E', fmt(format, arg1, arg2), null);
        }
    }

    @Override
    public void error(String format, Object... arguments) {
        if (isErrorEnabled()) {
            emit('E', fmt(format, arguments), null);
        }
    }

    @Override
    public void error(String msg, Throwable t) {
        if (isErrorEnabled()) {
            emit('E', msg, t);
        }
    }
}
