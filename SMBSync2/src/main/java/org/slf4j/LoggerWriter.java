package org.slf4j;

/**
 * Legacy sink hook carried over from the replaced WrapperForSlf4j-1.0.2
 * stub. The app subclasses this (GlobalParameters.JcifsNgLogWriter) and
 * pushes the instance into the logging facade; every logger emission
 * lands in write(String), which the app forwards to its in-app log.
 */
public class LoggerWriter {
    public void write(String msg) {
    }
}
