package com.sentaroh.android.Utilities.LogUtil;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import org.junit.Test;

/**
 * phase21 behaviour-freeze oracle for the LogUtil cluster's static
 * constants (com.sentaroh.android.Utilities.LogUtil — aar-binary
 * classes until this phase ports them to source). Written RED-FIRST
 * against classpath-shadowing mutants (transcript + XML retained under
 * .verify/phase21/red-first/; tracked copy in the notes).
 *
 * Bytecode-recovered facts (census: notes/phase21-census.md, evidence
 * /tmp/opencode/p21b/dumps + javap-all.txt):
 * - CommonLogConstants.LOG_FILE_BUFFER_SIZE public static final int =
 *   1048576 (0x100000) — the BufferedWriter size openLogFile passes.
 * - CommonLogWriter static state: ArrayBlockingQueue(5000) capacity,
 *   debug_level=1, log_enabled=true, threadCtrl non-null, log_id=""
 *   until setLogId, queue HWM 0 (primordial <clinit> values pinned in
 *   the census + red-first pass; this JVM-shared suite pins only the
 *   order-independent structural subset).
 * - CommonLogFileListDialogFragment: APPLICATION_TAG is the WRONG-
 *   class-name family constant "LogFileManagement" (frozen verbatim,
 *   likely-dead but ported as-is). phase51 removed the developer
 *   e-mail address constant along with the send-to-developer flow.
 *
 * Access routes: private statics read via setAccessible(true) (the
 * DialogClusterConstantsTest precedent); the dialog constants are
 * private static final Strings — readable but NOT writable, exactly
 * like phase20.
 */
public class LogUtilClusterConstantsTest {

    @Test
    public void commonLogConstants_bufferSizeIsTheAarValue() {
        // public static final — direct read
        assertEquals(1048576, CommonLogConstants.LOG_FILE_BUFFER_SIZE);
    }

    @Test
    public void commonLogConstants_fieldShapeIsPublicStaticFinalInt() throws Exception {
        Field f = CommonLogConstants.class.getDeclaredField("LOG_FILE_BUFFER_SIZE");
        int m = f.getModifiers();
        assertTrue("must stay public", Modifier.isPublic(m));
        assertTrue("must stay static", Modifier.isStatic(m));
        assertTrue("must stay final", Modifier.isFinal(m));
        assertEquals(int.class, f.getType());
    }

    @Test
    public void commonLogWriter_staticInitCarriesTheAarStructuralDefaults()
            throws Exception {
        // force <clinit> on the JVM
        Class<?> w = Class.forName(
                "com.sentaroh.android.Utilities.LogUtil.CommonLogWriter");

        // STRUCTURAL (immutable post-clinit) pins only: JUnit runs all
        // test classes in one JVM and CommonLogWriter is fully static,
        // so scalar state (debug_level etc.) is legitimately MUTATED by
        // the fixture tests' prime/RESET — asserting its primordial
        // 1/""/false values would be order-dependent, not a freeze.
        // The <clinit> values themselves are pinned by the census +
        // the mutant red-first pass (fresh JVM there).

        assertEquals(0, readPrivateStatic(w, "queueHighWaterMark"));
        assertEquals(false, readPrivateStatic(w, "mLogWriterStopped"));
        assertEquals(false, readPrivateStatic(w, "mThreadIsActive"));
        assertEquals(null, readPrivateStatic(w, "logThread"));
        assertEquals(null, readPrivateStatic(w, "printWriter"));

        // queue is the static ArrayBlockingQueue(5000); neither writeLog
        // (direct dispatch) nor enqueue(null-action) touch it, so an
        // EMPTY queue with 5000 free slots holds for any test ordering
        Object q = readPrivateStatic(w, "mLogMessageQueue");
        assertNotNull(q);
        assertTrue("queue must be a java.util.concurrent.ArrayBlockingQueue",
                q instanceof java.util.concurrent.ArrayBlockingQueue);
        assertEquals(5000,
                ((java.util.concurrent.BlockingQueue<?>) q)
                        .remainingCapacity());

        // threadCtrl is a fresh ThreadCtrl from <clinit> (never
        // reassigned by any code path)
        Object tc = readPrivateStatic(w, "threadCtrl");
        assertTrue(tc instanceof com.sentaroh.android.Utilities.ThreadCtrl);
    }

    @Test
    public void commonLogFileListDialogFragment_applicationTagIsTheFrozenWrongName() throws Exception {
        Class<?> d = Class.forName(
                "com.sentaroh.android.Utilities.LogUtil."
                        + "CommonLogFileListDialogFragment");
        // private static final String — read via setAccessible
        Field tag = d.getDeclaredField("APPLICATION_TAG");
        tag.setAccessible(true);
        assertEquals("LogFileManagement", tag.get(null));

        boolean hasMailTo = false;
        for (Field f : d.getDeclaredFields()) {
            if ("MAIL_TO".equals(f.getName())) hasMailTo = true;
        }
        assertTrue("phase51 removed MAIL_TO", !hasMailTo);
    }

    private static Object readPrivateStatic(Class<?> c, String name)
            throws Exception {
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(null);
    }
}
