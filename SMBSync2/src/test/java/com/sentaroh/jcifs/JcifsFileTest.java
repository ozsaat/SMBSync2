package com.sentaroh.jcifs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.lang.reflect.Field;

import jcifs.CIFSContext;
import jcifs.smb.SmbFile;

import org.junit.Test;

/**
 * phase14 behaviour-freeze oracle for JcifsFile — written and observed
 * RED-FIRST (against a deliberately mutated copy of the class) BEFORE the
 * phase15 Kotlin conversion of the jcifs facade.
 *
 * Scope: the JVM-pure surface only. Everything the wrapper can exercise
 * without touching the network — URL-derived getters (name/path/unc/
 * share/parent/canonical), the five level predicates, ctor guards,
 * the renameTo null-guard, and the historical SMB1 close() no-op
 * dispatch (the single most conversion-sensitive behaviour: an innocent
 * Kotlin `if (smbLevel == SMB1) return` reorder, or dropping the
 * asymmetry because codelibs close() is idempotent, silently changes
 * wire behaviour; the class header pins WHY it exists).
 *
 * Methods that negotiate with a server (exists/list/getInputStream/...)
 * are NOT pinned here — they are not hermetic on the JVM.
 *
 * Oracles never follow the code they pin: additions-only evidence.
 */
public class JcifsFileTest {

    private static JcifsAuth auth(int level) {
        return new JcifsAuth(level, "DOM", "user", "pw");
    }

    // ---- level predicates: level is derived from the AUTH, not the URL --

    @Test
    public void levelPredicates_dispatchOnAuthSmbLevel() throws Exception {
        JcifsFile f1 = new JcifsFile("smb://h/s/", auth(1));
        assertTrue(f1.isSmb1File());
        assertFalse(f1.isSmb201File());
        assertFalse(f1.isSmb211File());
        assertFalse(f1.isSmb212File());
        assertFalse(f1.isSmb214File());

        JcifsFile f201 = new JcifsFile("smb://h/s/", auth(2));
        assertFalse(f201.isSmb1File());
        assertTrue(f201.isSmb201File());

        JcifsFile f211 = new JcifsFile("smb://h/s/", auth(3));
        assertTrue(f211.isSmb211File());

        JcifsFile f212 = new JcifsFile("smb://h/s/", auth(4));
        assertTrue(f212.isSmb212File());

        JcifsFile f214 = new JcifsFile("smb://h/s/", auth(5));
        assertTrue(f214.isSmb214File());
    }

    // ---- ctor guards ------------------------------------------------------

    @Test
    public void ctor_nullAuthThrowsJcifsExceptionWithSentinelMessage() {
        try {
            new JcifsFile("smb://h/s/", null);
            fail("null auth must throw");
        } catch (JcifsException e) {
            assertEquals("JcifsAuth is null.", e.getMessage());
            assertEquals(-1, e.getNtStatus());
        } catch (Exception e) {
            fail("wrong exception type: " + e);
        }
    }

    @Test
    public void ctor_malformedUrlThrowsMalformedURLExceptionNotJcifsException()
            throws JcifsException {
        // codelibs SmbFile(String, CIFSContext) declares ONLY
        // MalformedURLException: errors surface at first use, not in the
        // ctor (unlike the jcifsng forks). Pinned so a conversion does not
        // "helpfully" wrap ctor URL failures into JcifsException.
        // ("notaurl" fails the URL grammar; "http://x" is a VALID URL to
        // java.net.URL — SmbFile only rejects smb:// URIs lacking one.)
        try {
            new JcifsFile("notaurl", auth(5));
            fail("malformed URL must throw");
        } catch (java.net.MalformedURLException e) {
            assertNotNull(e.getMessage());
        }
    }

    @Test
    public void ctor_lazyUrlsConstructWithoutThrowing() throws Exception {
        // the URL grammar accepts these; failure is deferred to first use
        assertNotNull(new JcifsFile("smb://", auth(5)));
        assertNotNull(new JcifsFile("smb:///share/", auth(5)));
    }

    @Test
    public void ctor_urlGrammarRejectsBadAuthority() throws Exception {
        try {
            new JcifsFile("smb://[", auth(5));
            fail("invalid authority must throw");
        } catch (java.net.MalformedURLException e) {
            assertNotNull(e.getMessage());
        }
    }

    // ---- URL-derived getters ---------------------------------------------

    @Test
    public void urlGetters_fileInNestedDir() throws Exception {
        JcifsFile f = new JcifsFile("smb://192.168.1.50/share/dir/file.txt", auth(5));
        assertEquals("file.txt", f.getName());
        assertEquals("smb://192.168.1.50/share/dir/file.txt", f.getPath());
        assertEquals("\\dir\\file.txt", f.getUncPath());
        assertEquals("share", f.getShare());
        assertEquals("smb://192.168.1.50/share/dir/", f.getParent());
        assertEquals("smb://192.168.1.50/share/dir/file.txt", f.getCanonicalPath());
    }

    @Test
    public void urlGetters_shareRootDirectory() throws Exception {
        JcifsFile f = new JcifsFile("smb://host/share/", auth(5));
        assertEquals("share/", f.getName());
        assertEquals("smb://host/share/", f.getPath());
        assertEquals("\\", f.getUncPath());
        assertEquals("share", f.getShare());
        assertEquals("smb://host/", f.getParent());
    }

    @Test
    public void urlGetters_serverRootHasNullShare() throws Exception {
        // getShare() at server granularity returns null, not ""
        JcifsFile f = new JcifsFile("smb://host/", auth(5));
        assertNull(f.getShare());
        assertEquals("host/", f.getName());
    }

    @Test
    public void urlGetters_fileDirectlyUnderShareRoot() throws Exception {
        JcifsFile f = new JcifsFile("smb://h/s/f.txt", auth(5));
        assertEquals("\\f.txt", f.getUncPath());
        assertEquals("f.txt", f.getName());
        assertEquals("smb://h/s/", f.getParent());
    }

    @Test
    public void getAuth_returnsTheAuthInstancePassedAtConstruction() throws Exception {
        JcifsAuth a = auth(5);
        JcifsFile f = new JcifsFile("smb://h/s/", a);
        assertSame(a, f.getAuth());
    }

    @Test
    public void urlGetters_surviveClose() throws Exception {
        // URL-derived getters must not depend on connection state
        JcifsFile f = new JcifsFile("smb://192.168.1.50/share/dir/file.txt", auth(5));
        f.close();
        assertEquals("file.txt", f.getName());
        assertEquals("share", f.getShare());
    }

    // ---- close() dispatch: the historical SMB1 no-op ---------------------

    /** Recording subclass of the backing SmbFile; replaces the field via reflection. */
    static class RecordingSmbFile extends SmbFile {
        int closeCalls = 0;
        int renameCalls = 0;
        SmbFile renameArg = null;

        RecordingSmbFile(String url, CIFSContext ctx) throws Exception {
            super(url, ctx);
        }

        @Override
        public synchronized void close() {
            closeCalls++;
        }

        @Override
        public void renameTo(jcifs.SmbResource d) {
            renameCalls++;
            renameArg = (SmbFile) d;
        }
    }

    private static void injectSmbFile(JcifsFile jf, SmbFile sf) throws Exception {
        Field fld = JcifsFile.class.getDeclaredField("mSmbFile");
        fld.setAccessible(true);
        fld.set(jf, sf);
    }

    @Test
    public void close_smb1IsNoOpDispatch_neverReachesBackingFile() throws Exception {
        JcifsAuth a1 = auth(1);
        RecordingSmbFile rec = new RecordingSmbFile("smb://h/s/", a1.getSmb214Auth());
        JcifsFile f = new JcifsFile("smb://h/s/", a1);
        injectSmbFile(f, rec);

        f.close();
        f.close();

        assertEquals("SMB1 close() must stay the historical no-op (0 backing calls)",
                0, rec.closeCalls);
    }

    @Test
    public void close_smb214ReachesBackingFileOnce() throws Exception {
        JcifsAuth a5 = auth(5);
        RecordingSmbFile rec = new RecordingSmbFile("smb://h/s/", a5.getSmb214Auth());
        JcifsFile f = new JcifsFile("smb://h/s/", a5);
        injectSmbFile(f, rec);

        f.close();

        assertEquals(1, rec.closeCalls);
    }

    // ---- renameTo guard ----------------------------------------------------

    @Test
    public void renameTo_nullArgumentThrowsGuardException() throws Exception {
        JcifsFile f = new JcifsFile("smb://h/s/a", auth(5));
        try {
            f.renameTo(null);
            fail("null rename target must throw");
        } catch (JcifsException e) {
            assertEquals("Null SMB file specified.", e.getMessage());
            assertEquals(-1, e.getNtStatus());
        }
    }

    @Test
    public void renameTo_nullBackingFileThrowsGuardException() throws Exception {
        JcifsAuth a5 = auth(5);
        JcifsFile src = new JcifsFile("smb://h/s/a", a5);
        JcifsFile hollow = new JcifsFile("smb://h/s/b", a5);
        Field fld = JcifsFile.class.getDeclaredField("mSmbFile");
        fld.setAccessible(true);
        fld.set(hollow, (SmbFile) null);

        try {
            src.renameTo(hollow);
            fail("null backing SmbFile must throw");
        } catch (JcifsException e) {
            assertEquals("Null SMB file specified.", e.getMessage());
            assertEquals(-1, e.getNtStatus());
        }
    }

    @Test
    public void renameTo_dispatchesToBackingFileOfDestination() throws Exception {
        JcifsAuth a5 = auth(5);
        RecordingSmbFile recSrc = new RecordingSmbFile("smb://h/s/a", a5.getSmb214Auth());
        JcifsFile src = new JcifsFile("smb://h/s/a", a5);
        injectSmbFile(src, recSrc);

        JcifsFile dst = new JcifsFile("smb://h/s/y", a5);
        src.renameTo(dst);

        assertEquals(1, recSrc.renameCalls);
        assertNotNull(recSrc.renameArg);
        assertEquals("y", recSrc.renameArg.getName());
    }
}
