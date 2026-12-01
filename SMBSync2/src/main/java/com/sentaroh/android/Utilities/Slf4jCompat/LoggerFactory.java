package com.sentaroh.android.Utilities.Slf4jCompat;

/**
 * Clean-room port of the WrapperForSlf4j-1.0.2 stub's LoggerFactory,
 * living at its relocated package (see Logger in this package) so the
 * repacked Utilities-1.0.19-noslf4j.aar links here instead of the APK
 * carrying the stub's own org/slf4j definitions. Matches the stub's
 * new-instance-per-call behaviour the aar's call sites were compiled
 * against.
 */
public class LoggerFactory {

    public static Logger getLogger(Class<?> clazz) {
        return new Logger(clazz, null);
    }
}
