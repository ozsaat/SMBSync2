package org.slf4j;

/**
 * SLF4J LoggerFactory facade (phase06). Returns loggers bound to the
 * in-repo Android adapter (Slf4jLoggerImpl) that routes library logging
 * into the app's log channel via the legacy LoggerWriter hook the app
 * installs (GlobalParameters.JcifsNgLogWriter), preserving the upstream
 * behaviour where jcifs/jcifs-ng logs landed in the SMBSync2 log file.
 */
public class LoggerFactory {

    public static Logger getLogger(Class<?> clazz) {
        return Slf4jLoggerImpl.get(clazz);
    }

    public static Logger getLogger(String name) {
        return Slf4jLoggerImpl.get(name);
    }
}
