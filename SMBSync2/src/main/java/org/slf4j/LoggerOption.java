package org.slf4j;

/**
 * Legacy compatibility surface carried over from the replaced
 * WrapperForSlf4j-1.0.2 stub. The upstream SMBSync2 app drives global
 * log behaviour through these knobs (GlobalParameters.loadSettingsParms:
 * setAppendTime(false), setLogOption(...) per debug level; initLogWriters:
 * setWriter(JcifsNgLogWriter)). Keeping them as statics on this class
 * preserves that contract for every logger handed out by LoggerFactory
 * while libraries link against the standard slf4j-api Logger interface.
 */
public class LoggerOption {
    public static LoggerWriter logWriter = null;
    public static boolean debugEnabled = false;
    public static boolean errorEnabled = true;
    public static boolean infoEnabled = true;
    public static boolean traceEnabled = false;
    public static boolean warnEnabled = true;
    public static boolean appendTime = false;
}
