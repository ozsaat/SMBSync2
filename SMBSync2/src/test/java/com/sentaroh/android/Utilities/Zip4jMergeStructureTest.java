package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * phase23-review structural oracle set — the merge byte-shape pins the
 * swap-fixture suite could not see because tolerant readers (zip4j,
 * java.util.zip) scan backwards and forgive junk between the last entry
 * and the real central directory.
 *
 * Red-first: all three pins are RED against the landed phase23 port
 * (observed 2026-12-08, .verify/phase23-review/red-first/) and GREEN
 * after the merge-arithmetic repairs:
 *  - the .addwrk sidecar's own CD+EOCD must NOT be swept inline
 *    (the aar's 1.x sidecar carried no central directory at all:
 *    flush()+close(), no finish());
 *  - a zip64-format primary must keep USABLE structural offsets after
 *    removal (2.x finalizeZipFileWithoutValidations reads the zip64
 *    EOCD record's offset — the classic-EOCD field alone is not
 *    authoritative in the 2.x engine);
 *  - createZipFile entries must carry the SOURCE FILE's mtime
 *    (1.x CipherOutputStream stamped source mtimes; leaving
 *    lastModifiedFileTime unset lets 2.x stamp NOW — drift).
 */
public class Zip4jMergeStructureTest {

    private static final int SIG_LFH = 0x04034b50;
    private static final int SIG_CD = 0x02014b50;
    private static final int SIG_EOCD = 0x06054b50;

    // ------------------------------------------------------------------
    // (1) add-merge must not embed the sidecar's CD/EOCD inline
    // ------------------------------------------------------------------

    @Test
    public void addMergeDoesNotEmbedSidecarCentralDirectory() throws Exception {
        File dir = tempDir("bzf-mrg");
        File src = new File(dir, "src");
        assertTrue(src.mkdirs());
        File first = new File(src, "first.txt");
        write(first, "first payload abcdefghij");
        assertTrue(first.setLastModified(1577836800000L));
        File zip = new File(dir, "work.zip");
        assertTrue(ZipUtil.createZipFile(null, null, null,
                zip.getPath(), src.getPath(), first.getPath()));

        File second = new File(src, "second.txt");
        write(second, "second payload xyzzy second payload xyzzy");
        assertTrue(second.setLastModified(1577836800000L));

        Class<?> bzf = Class.forName("com.sentaroh.android.Utilities.BufferedZipFile");
        Class<?> zpCls = Class.forName("net.lingala.zip4j.model.ZipParameters");
        Object zp = zpCls.getDeclaredConstructor().newInstance();
        zpCls.getMethod("setDefaultFolderPath", String.class).invoke(zp, src.getPath());
        zpCls.getMethod("setRootFolderNameInZip", String.class).invoke(zp, "");
        Class<?> cmCls = Class.forName("net.lingala.zip4j.model.enums.CompressionMethod");
        @SuppressWarnings({"unchecked", "rawtypes"})
        Object deflate = Enum.valueOf((Class<? extends Enum>) (Class<? extends Enum<?>>) cmCls.asSubclass(Enum.class), "DEFLATE");
        zpCls.getMethod("setCompressionMethod", cmCls).invoke(zp, deflate);
        Object inst = bzf.getConstructor(String.class, String.class, boolean.class)
                .newInstance(zip.getPath(), "UTF-8", Boolean.FALSE);
        bzf.getMethod("addItem", File.class, zpCls).invoke(inst, second, zp);
        bzf.getMethod("close").invoke(inst);

        byte[] all = readAll(zip);
        // entries: first.txt + second.txt => exactly 2 CD records, 1 EOCD
        assertEquals("merged archive must carry exactly one central directory",
                2, countSig(all, SIG_CD));
        assertEquals("merged archive must carry exactly one EOCD",
                1, countSig(all, SIG_EOCD));
        // and it must still read back
        assertEquals("first payload abcdefghij", juzText(zip, "first.txt"));
        assertEquals("second payload xyzzy second payload xyzzy", juzText(zip, "second.txt"));
    }

    // ------------------------------------------------------------------
    // (2) zip64-format primary: removal must keep usable offsets
    // ------------------------------------------------------------------

    @Test
    public void removalOnZip64PrimaryKeepsUsableStructuralOffsets() throws Exception {
        // Build a >65535-entry archive with java.util.zip — CD entry count
        // crosses the zip64 threshold, forcing the zip64 EOCD + locator.
        File dir = tempDir("bzf-z64");
        File zip = new File(dir, "many.zip");
        int entryCount = 65536 + 8;
        java.util.zip.ZipOutputStream zos =
                new java.util.zip.ZipOutputStream(new FileOutputStream(zip));
        byte[] tiny = new byte[0];
        for (int i = 0; i < entryCount; i++) {
            java.util.zip.ZipEntry e = new java.util.zip.ZipEntry("f" + i + ".txt");
            zos.putNextEntry(e);
            zos.write(tiny);
            zos.closeEntry();
        }
        zos.close();
        assertTrue("fixture must actually be zip64 (entry-count crossed)",
                isZip64(zip));

        // Remove ONE entry through the app's only BufferedZipFile surface
        // (ctor + removeItem(ArrayList) + close — the sync-delete path).
        String victim = "f3.txt";
        Class<?> bzf = Class.forName("com.sentaroh.android.Utilities.BufferedZipFile");
        Object inst = bzf.getConstructor(String.class, String.class, boolean.class)
                .newInstance(zip.getPath(), "UTF-8", Boolean.FALSE);
        // resolve the victim FileHeader the way SyncThreadSyncZip does:
        // enumerate zf.getFileHeaders() and match the name
        Class<?> zfCls = Class.forName("net.lingala.zip4j.ZipFile");
        Object zf = zfCls.getConstructor(File.class).newInstance(zip);
        @SuppressWarnings("unchecked")
        List<Object> fhl = (List<Object>) zfCls.getMethod("getFileHeaders").invoke(zf);
        Class<?> fhCls = Class.forName("net.lingala.zip4j.model.FileHeader");
        java.util.List<Object> victims = new java.util.LinkedList<Object>();
        for (Object fh : fhl) {
            String nm = (String) fhCls.getMethod("getFileName").invoke(fh);
            if (victim.equals(nm)) victims.add(fh);
        }
        assertEquals(1, victims.size());
        // the app's surface is removeItem(ArrayList<FileHeader>) — pass an
        // ArrayList so the reflective lookup matches the erased signature
        bzf.getMethod("removeItem", ArrayList.class).invoke(inst, new ArrayList<Object>(victims));
        bzf.getMethod("close").invoke(inst);

        // The merged rewrite must still be a readable archive AND the
        // structural offsets must point at the real central directory:
        // java.util.zip locates the CD via the EOCD/zip64 chain — a
        // stale zip64 offset corrupts the read for EVERY conforming reader.
        java.util.zip.ZipFile check = new java.util.zip.ZipFile(zip);
        int seen = 0;
        java.util.Enumeration<? extends java.util.zip.ZipEntry> en = check.entries();
        List<String> names = new ArrayList<String>();
        while (en.hasMoreElements()) {
            java.util.zip.ZipEntry ze = en.nextElement();
            names.add(ze.getName());
            seen++;
        }
        check.close();
        assertEquals("all survivors must be listed", entryCount - 1, seen);
        assertTrue("victim must be gone", !names.contains(victim));
    }

    private static boolean isZip64(File zip) throws Exception {
        byte[] all = readAll(zip);
        // zip64 EOCD locator signature 0x07064b50
        return indexOfSig(all, 0x07064b50, 0) >= 0;
    }

    // ------------------------------------------------------------------
    // (3) createZipFile stamps entries with the SOURCE file's mtime
    // ------------------------------------------------------------------

    @Test
    public void writtenEntriesCarrySourceFileMtime() throws Exception {
        File dir = tempDir("zutil-mtime");
        File src = new File(dir, "src");
        assertTrue(src.mkdirs());
        File hello = new File(src, "hello.txt");
        write(hello, "mtime pin payload");
        final long pinned = 1577836800000L; // 2020-01-01T00:00:00Z
        assertTrue(hello.setLastModified(pinned));
        File out = new File(dir, "out.zip");
        assertTrue(ZipUtil.createZipFile(null, null, null,
                out.getPath(), src.getPath(), hello.getPath()));
        java.util.zip.ZipFile zf = new java.util.zip.ZipFile(out);
        java.util.zip.ZipEntry e = zf.getEntry("hello.txt");
        assertNotNull(e);
        long ztime = e.getTime();
        zf.close();
        // dos-time quantises to 2 seconds; timezone conversions are
        // identity at :00 — the pin survives exactly.
        assertEquals(pinned, ztime);
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private static File tempDir(String prefix) throws Exception {
        File d = new File(System.getProperty("java.io.tmpdir"),
                prefix + "-" + System.nanoTime());
        assertTrue(d.mkdirs());
        return d;
    }

    private static void write(File f, String s) throws Exception {
        OutputStream os = new FileOutputStream(f);
        os.write(s.getBytes(StandardCharsets.UTF_8));
        os.flush();
        os.close();
    }

    private static String juzText(File zip, String entry) throws Exception {
        java.util.zip.ZipFile zf = new java.util.zip.ZipFile(zip);
        java.io.InputStream is = zf.getInputStream(zf.getEntry(entry));
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int rc;
        while ((rc = is.read(buf)) > 0) bos.write(buf, 0, rc);
        is.close();
        zf.close();
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    private static byte[] readAll(File f) throws Exception {
        RandomAccessFile raf = new RandomAccessFile(f, "r");
        byte[] b = new byte[(int) raf.length()];
        raf.readFully(b);
        raf.close();
        return b;
    }

    private static int countSig(byte[] hay, int sig) {
        int n = 0;
        int pos = 0;
        while (true) {
            int i = indexOfSig(hay, sig, pos);
            if (i < 0) return n;
            n++;
            pos = i + 4;
        }
    }

    private static int indexOfSig(byte[] b, int sig, int from) {
        outer:
        for (int i = from; i <= b.length - 4; i++) {
            for (int j = 0; j < 4; j++) {
                if ((b[i + j] & 0xff) != ((sig >>> (8 * j)) & 0xff)) continue outer;
            }
            return i;
        }
        return -1;
    }
}
