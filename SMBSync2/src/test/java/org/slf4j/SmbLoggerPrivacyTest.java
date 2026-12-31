package org.slf4j;

import static org.junit.Assert.*;

import com.sentaroh.android.Utilities.BufferedZipFile;
import com.sentaroh.android.Utilities.ZipUtil;
import com.sentaroh.jcifs.JcifsUtil;
import java.io.IOException;
import org.junit.Test;

public class SmbLoggerPrivacyTest {
    @Test public void wireDumpsAndThrowablesNeverReachEitherSink() {
        String echo = "SyntheticUser64:SyntheticPass64 SyntheticZip64";
        for (String name : new String[]{"jcifs.smb.SmbSessionImpl", "jcifs.smb1.smb1.SmbFile",
                "com.sentaroh.jcifs.JcifsUtil"}) {
            Slf4jLoggerImpl logger = (Slf4jLoggerImpl) LoggerFactory.getLogger(name);
            for (char level : "TDIWE".toCharArray()) {
                String line = logger.formatLine(level, echo, new IOException(echo));
                assertTrue(line, line.endsWith(level + "/" + name + ": IOException"));
                assertFalse(line.contains("Synthetic"));
                assertFalse(logger.formatLine(level, echo, null).contains("Synthetic"));
            }
        }
        Slf4jLoggerImpl local = (Slf4jLoggerImpl) LoggerFactory.getLogger(getClass());
        assertTrue(local.formatLine('I', "local diagnostic", null).endsWith(": local diagnostic"));
    }

    @Test public void resolverUsesClassBasedLogger() {
        Slf4jLoggerImpl logger = (Slf4jLoggerImpl) LoggerFactory.getLogger(JcifsUtil.class);
        String line = logger.formatLine('E', "SyntheticUser64", new IOException("SyntheticPass64"));
        assertFalse(line.contains("Synthetic"));
        assertTrue(line.endsWith("IOException"));
    }

    @Test public void zipHelperLoggerDoesNotForwardRawThrowables() {
        LoggerWriter previous = LoggerOption.logWriter;
        boolean debug = LoggerOption.debugEnabled;
        try {
            StringBuilder output = new StringBuilder();
            LoggerOption.logWriter = new LoggerWriter() {
                @Override public void write(String msg) { output.append(msg); }
            };
            LoggerOption.debugEnabled = true;
            for (Class<?> helper : new Class<?>[]{ZipUtil.class, BufferedZipFile.class}) {
                output.setLength(0);
                com.sentaroh.android.Utilities.Slf4jCompat.LoggerFactory.getLogger(helper)
                        .debug("open", new IOException("SyntheticZip64", new IOException("SyntheticPass64")));
                assertTrue(output.toString().contains("IOException"));
                assertFalse(output.toString().contains("Synthetic"));
            }
        } finally {
            LoggerOption.logWriter = previous;
            LoggerOption.debugEnabled = debug;
        }
    }
}
