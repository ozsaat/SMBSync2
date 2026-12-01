package org.slf4j;

/**
 * SLF4J 1.7.x Logger interface (the subset codelibs jcifs 2.1.39 calls —
 * verified by extracting every org/slf4j/Logger method reference from the
 * jar's bytecode: String-only, String+Throwable, String+single-arg,
 * String+two-arg, String+varargs forms of trace/debug/info/warn/error and
 * the isEnabled predicates; no Marker overloads are referenced). The
 * signatures here ARE the real slf4j-api 1.7.36 shapes, so any library
 * compiled against real SLF4J links against them at runtime.
 *
 * Downstream of the old binary stub (WrapperForSlf4j-1.0.2, a 4-class
 * non-varargs replacement for jcifs-ng era): this in-repo package REPLACES
 * that stub (phase06). The stub's legacy helpers setAppendTime/setWriter/
 * setLogOption are declared directly on THIS interface below — a
 * deliberate extension only this repo's own provider honours (external
 * libraries compiled against real slf4j never reference them). App call
 * sites (GlobalParameters) reach them on Logger-typed handles; the
 * implementation lives in Slf4jLoggerImpl.
 */
public interface Logger {

    String getName();

    boolean isTraceEnabled();

    void trace(String msg);

    void trace(String format, Object arg);

    void trace(String format, Object arg1, Object arg2);

    void trace(String format, Object... arguments);

    void trace(String msg, Throwable t);

    boolean isDebugEnabled();

    void debug(String msg);

    void debug(String format, Object arg);

    void debug(String format, Object arg1, Object arg2);

    void debug(String format, Object... arguments);

    void debug(String msg, Throwable t);

    boolean isInfoEnabled();

    void info(String msg);

    void info(String format, Object arg);

    void info(String format, Object arg1, Object arg2);

    void info(String format, Object... arguments);

    void info(String msg, Throwable t);

    boolean isWarnEnabled();

    void warn(String msg);

    void warn(String format, Object arg);

    void warn(String format, Object arg1, Object arg2);

    void warn(String format, Object... arguments);

    void warn(String msg, Throwable t);

    boolean isErrorEnabled();

    void error(String msg);

    void error(String format, Object arg);

    void error(String format, Object arg1, Object arg2);

    void error(String format, Object... arguments);

    void error(String msg, Throwable t);

    // --- SMBSync2 legacy stub surface (WrapperForSlf4j-1.0.2 carried    // these as CLASS methods; the app calls them on Logger-typed handles
    // — GlobalParameters.setWriter/setAppendTime/setLogOption). This
    // in-repo package is the classpath's ONLY slf4j, so extending the
    // interface is safe: external libraries (codelibs jcifs) never
    // reference these names, verified by bytecode extraction.

    void setWriter(LoggerWriter lw);

    void setAppendTime(boolean appendTime);

    void setLogOption(boolean debug, boolean error, boolean info, boolean trace, boolean warn);
}
