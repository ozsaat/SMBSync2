package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;

/**
 * Phase23 Stage G oracles — ZipUtil behaviour freeze (pre-port the
 * implementation under test is the Utilities-1.0.19-noslf4j.aar's
 * ZipUtil bytecode linked against the embedded zip4j-1.3.2-mod-01.jar;
 * post-port it is the in-repo source on zip4j 2.11.6 — these pins must
 * hold across BOTH worlds, that is the port's compatibility contract).
 *
 * Pure-JVM only: Context/ThreadCtrl/ProgressBarDialogFragment
 * parameters are null (bytecode-verified null-safe in the write path);
 * android.jar supplies android.* stubs when compiling the in-repo
 * variants; ZipFileListItem.dump() touches android.util.Log.v — DO NOT
 * call dump() here (Log is not mocked on JVM).
 *
 * Red-first: every pin observed failing against a mutated shadow
 * (phase22 discipline) before the port landed — evidence in
 * .verify/phase23/red-first/.
 */
public class ZipUtilOracleTest {

    private static final String FIXTURE_DIR = "fixtures/zip4j-v1";

    private static File fixture(String name) throws Exception {
        // unit-test CWD is the module dir; resources live under
        // src/test/resources — resolve relative for gradle + IDE both.
        File f = new File("src/test/resources/" + FIXTURE_DIR + "/" + name);
        if (!f.exists()) f = new File(FIXTURE_DIR + "/" + name);
        assertTrue("fixture missing: " + name + " (cwd=" + new File(".").getAbsolutePath() + ")",
                f.exists());
        return f;
    }

    // ---------------------------------------------------------------
    // DEFAULT_ZIP_FILENAME_ENCODING pin — the sync thread stamps the
    // work-area encoding from this constant (SyncThreadSyncZip:62/76).
    // ---------------------------------------------------------------
    @Test
    public void defaultZipFilenameEncodingIsUtf8() {
        assertEquals("UTF-8", ZipUtil.DEFAULT_ZIP_FILENAME_ENCODING);
    }

    // ---------------------------------------------------------------
    // dos-time edges — ZipUtil's own conversion pair is PUBLIC API used
    // by buildZipFileList consumers; pins must survive the port.
    // ---------------------------------------------------------------
    @Test
    public void javaToDosTimePre1980FloorsToThe1980Constant() {
        assertEquals(0x210000L, ZipUtil.javaToDosTime(0L));
        assertEquals(0x210000L, ZipUtil.javaToDosTime(-1L));
    }

    @Test
    public void javaToDosTimeEncodesKnownInstant() {
        // 2020-01-01T00:00:00.000 UTC = 1577836800000L
        long dos = ZipUtil.javaToDosTime(1577836800000L);
        // year-1980<<25 | (mon+1)<<21 | day<<16 | hrs<<11 | min<<5 | sec>>1
        // 2020 -> 40<<25 | 1<<21 | 1<<16 | 0 | 0 | 0
        assertEquals((40L << 25) | (1L << 21) | (1L << 16), dos);
    }

    @Test
    public void dosToJavaTimeRoundTripsThroughDosSpaceWithTwoSecondGranularity() {
        long epoch = 1577836800000L; // :00.000 — even second, truncation-free
        long dos = ZipUtil.javaToDosTime(epoch);
        long back = ZipUtil.dosToJavaTme((int) dos);
        assertEquals(epoch, back);
    }

    @Test
    public void dosToJavaTimeHalvesTheDosSecondWordOnDecode() {
        // :30 seconds => dos sec-word 15 => decode MUST double it (2*15).
        // This pin is the red-first partner of the sec-granularity
        // mutation: a decode that forgets the 2x factor yields :15.
        long epoch = 1577836830000L; // 2020-01-01T00:00:30Z
        long dos = ZipUtil.javaToDosTime(epoch);
        assertEquals(15, dos & 0x1F);
        long back = ZipUtil.dosToJavaTme((int) dos);
        assertEquals(1577836830000L, back);
    }

    @Test
    public void dosToJavaTimeOddSecondsTruncateToEven() {
        long epoch = 1577836801000L; // :01.000
        long dos = ZipUtil.javaToDosTime(epoch);
        long back = ZipUtil.dosToJavaTme((int) dos);
        assertEquals(1577836800000L, back); // secs = 2*(dos&0x1f) — always even
    }

    @Test
    public void dosToJavaTimeDecodesKnownDosWord() {
        // 0x210000 (the pre-1980 floor) -> 1980-01-01 00:00:00 local
        long back = ZipUtil.dosToJavaTme((int) 0x210000L);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        sdf.setTimeZone(TimeZone.getDefault());
        assertEquals("1980-01-01 00:00:00", sdf.format(new Date(back)));
    }

    @Test
    public void dosTimeMinuteGranularitySurvivesWriteReadCycle() throws Exception {
        // an arbitrary minute-aligned instant, any timezone
        long epoch = 1609459200000L; // 2021-01-01T00:00:00Z
        long dos = ZipUtil.javaToDosTime(epoch);
        long back = ZipUtil.dosToJavaTme((int) dos);
        // minute/sec fields truncate-free only when sec is even; :00 is even
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        sdf.setTimeZone(TimeZone.getDefault());
        assertEquals(sdf.format(new Date(epoch)), sdf.format(new Date(back)));
    }

    // ---------------------------------------------------------------
    // isZipFile / buildZipFileList — listing shape over COMMITTED
    // old-writer fixtures (the ported code must list the aar-era bytes).
    // ---------------------------------------------------------------
    @Test
    public void isZipFileAcceptsOldWriterStdFixture() throws Exception {
        assertTrue(ZipUtil.isZipFile(fixture("old-std.zip").getPath()));
    }

    @Test
    public void isZipFileRejectsNonZip() throws Exception {
        assertTrue(!ZipUtil.isZipFile(fixture("manifest.txt").getPath()));
    }

    @Test
    public void buildZipFileListListsOldWriterStdFixture() throws Exception {
        ArrayList<ZipFileListItem> list =
                ZipUtil.buildZipFileList(fixture("old-std.zip").getPath(),
                        ZipUtil.DEFAULT_ZIP_FILENAME_ENCODING);
        assertNotNull(list);
        assertEquals(3, list.size());
        // sorted by (parentDir, name) ignoring case — flat names, parent ""
        assertEquals("big.txt", list.get(0).getFileName());
        assertEquals("cjk.txt", list.get(1).getFileName());
        assertEquals("tiny.txt", list.get(2).getFileName());
        // payload content pins (round-trips through the 1.x writer)
        assertEquals(18000L, find(list, "big.txt").getFileLength());
        assertEquals(4L, find(list, "tiny.txt").getFileLength());
        assertEquals(33L, find(list, "cjk.txt").getFileLength());
        // STORE rule: NOT applied by createZipFile (that rule lives in
        // BufferedZipFile.addItemInternal only — live-aar-verified:
        // tiny.txt goes DEFLATE through this writer)
        assertEquals(8, find(list, "tiny.txt").getCompressionMethod());
        assertEquals(8, find(list, "big.txt").getCompressionMethod());
    }

    @Test
    public void buildZipFileListCreatesSyntheticParentDirectories() throws Exception {
        // old-dirs.zip was written with the payload dir as source: the
        // entry set is exactly ['src/'] (createZipFile does NOT recurse
        // into children — the app enumerates children itself). The
        // synthetic-parent machinery derives parents from entry paths;
        // a flat 'src/' yields one dir item with empty parent.
        ArrayList<ZipFileListItem> list =
                ZipUtil.buildZipFileList(fixture("old-dirs.zip").getPath(),
                        ZipUtil.DEFAULT_ZIP_FILENAME_ENCODING);
        assertNotNull(list);
        assertEquals(1, list.size());
        assertTrue(list.get(0).isDirectory());
        assertEquals("src", list.get(0).getFileName());
        assertEquals("", list.get(0).getParentDirectory());
    }

    @Test
    public void buildZipFileListSurvivesDosTimeEdgeEntry() throws Exception {
        // pre-1980 mtime => dos floor 0x210000 — must not throw, must list
        ArrayList<ZipFileListItem> list =
                ZipUtil.buildZipFileList(fixture("old-dostime-edge.zip").getPath(),
                        ZipUtil.DEFAULT_ZIP_FILENAME_ENCODING);
        assertNotNull(list);
        assertEquals(1, list.size());
        assertEquals("pre-1980.txt", list.get(0).getFileName());
        // javaToDosTime(0) floors to 0x210000 == 1980-01-01T00:00:00Z
        assertEquals(315532800000L, list.get(0).getLastModifiedTime());
    }

    @Test
    public void buildZipFileListMarksEncryptedEntries() throws Exception {
        ArrayList<ZipFileListItem> list =
                ZipUtil.buildZipFileList(fixture("old-aes128.zip").getPath(),
                        ZipUtil.DEFAULT_ZIP_FILENAME_ENCODING);
        assertNotNull(list);
        assertEquals(2, list.size());
        for (ZipFileListItem item : list) assertTrue(item.isEncrypted());
    }

    @Test
    public void buildZipFileListOnMissingFileReturnsEmpty() throws Exception {
        ArrayList<ZipFileListItem> list =
                ZipUtil.buildZipFileList(new File(fixture("old-std.zip").getPath())
                                .getParent() + "/definitely-missing.zip",
                        ZipUtil.DEFAULT_ZIP_FILENAME_ENCODING);
        assertNotNull(list);
        assertEquals(0, list.size());
    }

    // ---------------------------------------------------------------
    // detectFileNameEncoding — the Shift_JIS fixture (names WITHOUT the
    // UTF-8 GPF bit, encoded Shift_JIS — the "user archive from a
    // Japanese tool" shape the feature exists for).
    // ---------------------------------------------------------------
    @Test
    public void detectFileNameEncodingReturnsShiftJisForShiftJisNamedZip() throws Exception {
        String enc = ZipUtil.detectFileNameEncoding(fixture("old-sjis-names.zip").getPath());
        assertEquals("SHIFT_JIS", enc);
    }

    @Test
    public void detectFileNameEncodingReturnsNullForAsciiNamesSansUtf8Flag() throws Exception {
        // live-aar truth: the 1.x writer did NOT set the UTF-8 GPF bit on
        // these names (pure-ASCII names, Cp850 decode) — the detector
        // sees pure ASCII and 1.0.3 juniversalchardet returns null →
        // detectFileNameEncoding returns null (callers then fall back to
        // DEFAULT_ZIP_FILENAME_ENCODING). The PORT must reproduce this
        // exactly: pure-ASCII unflagged names → null (NOT "US-ASCII",
        // NOT "UTF-8").
        String enc = ZipUtil.detectFileNameEncoding(fixture("old-std.zip").getPath());
        assertNull(enc);
    }

    @Test
    public void detectFileNameEncodingSwallowsGarbageAndReturnsNull() throws Exception {
        assertNull(ZipUtil.detectFileNameEncoding(fixture("manifest.txt").getPath()));
    }

    // ---------------------------------------------------------------
    // createZipFile — write->read round-trip against the CURRENT
    // implementation (whichever world the suite runs in), plus the
    // small-file STORE rule and the child-dir recursion shape.
    // ---------------------------------------------------------------
    @Test
    public void createZipFileRoundTripsPayload() throws Exception {
        File dir = createTempDir("ziputil-rt");
        File src = new File(dir, "src");
        assertTrue(src.mkdirs());
        File hello = new File(src, "hello.txt");
        writeUtf8(hello, "hello zip util round trip\n");
        assertTrue(hello.setLastModified(1577836800000L));
        File out = new File(dir, "out.zip");
        assertTrue(ZipUtil.createZipFile(null, null, null,
                out.getPath(), src.getPath(), hello.getPath()));
        assertTrue(out.length() > 0);
        // read back with java.util.zip — the cross-tool claim
        List<String> names = juzNames(out);
        assertEquals(1, names.size());
        assertEquals("hello.txt", names.get(0));
        assertEquals("hello zip util round trip\n", juzText(out, "hello.txt"));
    }

    @Test
    public void createAes256ZipFileIsReadableBackWithPassword() throws Exception {
        File dir = createTempDir("ziputil-aes256");
        File src = new File(dir, "src");
        assertTrue(src.mkdirs());
        File doc = new File(src, "doc.txt");
        writeUtf8(doc, "aes-256 write-read cycle payload");
        assertTrue(doc.setLastModified(1577836800000L));
        File out = new File(dir, "out.zip");
        assertTrue(ZipUtil.createAes256EncZipFile(null, null, null,
                out.getPath(), src.getPath(), "oracle-aes-pw", doc.getPath()));
        // read back via the current-world reader surface (aar 1.x or port 2.x)
        readBackWithZip4j(out, "doc.txt", "aes-256 write-read cycle payload",
                "oracle-aes-pw");
    }

    @Test
    public void createAes128ZipFileIsReadableBackWithPassword() throws Exception {
        File dir = createTempDir("ziputil-aes128");
        File src = new File(dir, "src");
        assertTrue(src.mkdirs());
        File doc = new File(src, "doc.txt");
        writeUtf8(doc, "aes-128 write-read cycle payload");
        assertTrue(doc.setLastModified(1577836800000L));
        File out = new File(dir, "out.zip");
        assertTrue(ZipUtil.createAes128EncZipFile(null, null, null,
                out.getPath(), src.getPath(), "oracle-aes-pw", doc.getPath()));
        readBackWithZip4j(out, "doc.txt", "aes-128 write-read cycle payload",
                "oracle-aes-pw");
    }

    // ---------------------------------------------------------------
    // helpers
    // ---------------------------------------------------------------
    private static ZipFileListItem find(ArrayList<ZipFileListItem> list, String name) {
        for (ZipFileListItem i : list) {
            if (name.equals(i.getFileName())) return i;
        }
        throw new AssertionError("no entry named " + name);
    }

    private static File createTempDir(String prefix) throws Exception {
        File base = new File(System.getProperty("java.io.tmpdir"),
                prefix + "-" + System.nanoTime());
        assertTrue(base.mkdirs());
        return base;
    }

    private static void writeUtf8(File f, String content) throws Exception {
        java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
        fos.write(content.getBytes(StandardCharsets.UTF_8));
        fos.flush();
        fos.close();
    }

    private static List<String> juzNames(File zip) throws Exception {
        List<String> names = new ArrayList<String>();
        java.util.zip.ZipFile zf = new java.util.zip.ZipFile(zip);
        java.util.Enumeration<? extends java.util.zip.ZipEntry> en = zf.entries();
        while (en.hasMoreElements()) names.add(en.nextElement().getName());
        zf.close();
        return names;
    }

    private static String juzText(File zip, String entry) throws Exception {
        java.util.zip.ZipFile zf = new java.util.zip.ZipFile(zip);
        InputStream is = zf.getInputStream(zf.getEntry(entry));
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int rc;
        while ((rc = is.read(buf)) > 0) bos.write(buf, 0, rc);
        is.close();
        zf.close();
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    /**
     * Read-back through the CURRENT world's resident zip4j surface
     * (whichever era the suite runs in): pre-port that is
     * net.lingala.zip4j.core.ZipFile (aar/1.3.2-mod on the unit-test
     * classpath via the aar's jars/libs extraction); post-port it is
     * net.lingala.zip4j.ZipFile (2.11.6 from Maven). Reflection keeps
     * the suite compilable + green in BOTH eras — the same pins then
     * constitute the pre-port baseline and the post-port proof.
     */
    private static void readBackWithZip4j(File zip, String entry, String expected, String password)
            throws Exception {
        assertEquals(expected, currentWorldExtract(zip, entry, password));
    }

    private static String currentWorldExtract(File zip, String entry, String password) throws Exception {
        Class<?> fhCls;
        Object zis;
        Class<?> zfCls;
        Object zf;
        Method getInputStream;
        if (resident2x()) {
            zfCls = Class.forName("net.lingala.zip4j.ZipFile");
            zf = (password == null)
                    ? zfCls.getConstructor(java.io.File.class).newInstance(zip)
                    : zfCls.getConstructor(java.io.File.class, char[].class)
                        .newInstance(zip, password.toCharArray());
            fhCls = Class.forName("net.lingala.zip4j.model.FileHeader");
            Object fh = zfCls.getMethod("getFileHeader", String.class).invoke(zf, entry);
            if (fh == null) throw new AssertionError("2.x reader: entry not found " + entry);
            getInputStream = zfCls.getMethod("getInputStream", fhCls);
            zis = getInputStream.invoke(zf, fh); // java.io.InputStream
        } else {
            zfCls = Class.forName("net.lingala.zip4j.core.ZipFile");
            zf = zfCls.getConstructor(String.class).newInstance(zip.getPath());
            if (password != null) zfCls.getMethod("setPassword", String.class).invoke(zf, password);
            fhCls = Class.forName("net.lingala.zip4j.model.FileHeader");
            Object fh = zfCls.getMethod("getFileHeader", String.class).invoke(zf, entry);
            if (fh == null) throw new AssertionError("1.x reader: entry not found " + entry);
            getInputStream = zfCls.getMethod("getInputStream", fhCls);
            zis = getInputStream.invoke(zf, fh); // net.lingala.zip4j.io.ZipInputStream
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int rc;
        while ((rc = readInputStream(zis, buf)) > 0) bos.write(buf, 0, rc);
        closeQuietly(zis);
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    private static boolean resident2x() {
        try {
            Class.forName("net.lingala.zip4j.ZipFile");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private static int readInputStream(Object stream, byte[] buf) throws Exception {
        // both io.ZipInputStream (1.x) and java.io.InputStream expose
        // read(byte[]) — reflective invoke on the declared method.
        return (Integer) stream.getClass().getMethod("read", byte[].class).invoke(stream, buf);
    }

    private static void closeQuietly(Object stream) throws Exception {
        try {
            stream.getClass().getMethod("close").invoke(stream);
        } catch (Exception ignore) {
            // io.ZipInputStream.close throws on some paths; content is
            // already consumed — the read-back is the assertion target
        }
    }
}
