package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInput;
import java.io.ObjectInputStream;
import java.io.ObjectOutput;
import java.io.ObjectOutputStream;

import org.junit.Test;

/**
 * phase17 behaviour-freeze oracle for ZipFileListItem (com.sentaroh.
 * android.Utilities — today inside the Utilities-1.0.19-noslf4j.aar
 * binary; phase17 ports it to source). Written RED-FIRST against a
 * classpath-shadowing mutant (scratch ZipFileListItem with swapped
 * external write order — the round-trip pair failed as designed;
 * transcript in the phase17 commit message).
 *
 * Freezes the Externalizable wire order the zip tree listing uses
 * (writeExternal: fileName, parentDir, isDirectory, isEncrypted,
 * isUtf8, uncompLength, lastModTime, zipFileType, compLength,
 * compMethod — recovered from aar bytecode). getPath() has the
 * upstream parent-join quirk that must survive verbatim.
 *
 * Non-goal (recorded): no serialVersionUID is declared in aar
 * bytecode; instances live in worker memory only (SyncThread.java:182
 * field on the work area, never persisted, never crossing processes),
 * so the computed svUID is free to move with shape-identical source.
 */
public class ZipFileListItemTest {

    private static ZipFileListItem roundTrip(ZipFileListItem src) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ObjectOutput oo = new ObjectOutputStream(bos)) {
            src.writeExternal(oo);
        }
        ZipFileListItem copy = new ZipFileListItem();
        try (ObjectInput oi = new ObjectInputStream(new ByteArrayInputStream(bos.toByteArray()))) {
            copy.readExternal(oi);
        }
        return copy;
    }

    @Test
    public void ctorFull_hasExactMemberDefaults() {
        ZipFileListItem z = new ZipFileListItem();
        assertEquals("zip", z.getZipFileType());
        assertEquals(0, z.getCompressionMethod());
    }

    @Test
    public void externalizableForm_preservesAllNineFieldsInWireOrder() throws Exception {
        ZipFileListItem z = new ZipFileListItem(
                "report.pdf", "docs/2026", true, true, 123456L, 1700000000000L,
                9999L, 8, true);
        z.setZipFileType(ZipFileListItem.ZIP_TYPE_GZ);
        ZipFileListItem copy = roundTrip(z);
        assertEquals("report.pdf", copy.getFileName());
        assertEquals("docs/2026", copy.getParentDirectory());
        assertTrue(copy.isDirectory());
        assertTrue(copy.isEncrypted());
        assertTrue(copy.isUtf8Encoding());
        assertEquals(123456L, copy.getFileLength());
        assertEquals(1700000000000L, copy.getLastModifiedTime());
        assertEquals(9999L, copy.getCompressedFileLength());
        assertEquals(8, copy.getCompressionMethod());
        assertEquals("gz", copy.getZipFileType());
    }

    @Test
    public void wireOrder_isFileNameFirst_zipTypeNinth_compMethodTenth() throws Exception {
        // byte-level pin of the exact external write order — phase19+
        // readers depend on it, and a reordered port would silently
        // corrupt every field
        ZipFileListItem z = new ZipFileListItem(
                "n", "p", false, false, 1L, 2L, 3L, 4, false);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ObjectOutput oo = new ObjectOutputStream(bos)) {
            z.writeExternal(oo);
        }
        try (ObjectInputStream oi = new ObjectInputStream(
                new ByteArrayInputStream(bos.toByteArray()))) {
            assertEquals("n", oi.readUTF());
            assertEquals("p", oi.readUTF());
            assertFalse(oi.readBoolean()); // isDirectory
            assertFalse(oi.readBoolean()); // isEncrypted
            assertFalse(oi.readBoolean()); // isUtf8
            assertEquals(1L, oi.readLong());   // uncomp length
            assertEquals(2L, oi.readLong());   // last mod
            assertEquals("zip", oi.readUTF()); // zip type (field default)
            assertEquals(3L, oi.readLong());   // comp length
            assertEquals(4, oi.readInt());     // comp method
        }
    }

    @Test
    public void getPath_joinsParentAndName_upstreamQuirkPreserved() {
        // empty parent => bare name; else parent + "/" + name (no
        // leading-slash normalisation — upstream semantics kept)
        assertEquals("root.bin",
                new ZipFileListItem("root.bin", "", false, false, 0L, 0L, 0L, 0, false)
                        .getPath());
        assertEquals("a/b/c.zip",
                new ZipFileListItem("c.zip", "a/b", false, false, 0L, 0L, 0L, 0, false)
                        .getPath());
    }

    @Test
    public void implementsBoth_serializableAndExternalizable() {
        assertTrue(java.io.Serializable.class.isAssignableFrom(ZipFileListItem.class));
        assertTrue(java.io.Externalizable.class.isAssignableFrom(ZipFileListItem.class));
    }

    @Test
    public void zipTypeConstants_pinTheirWireStrings() {
        assertEquals("gz", ZipFileListItem.ZIP_TYPE_GZ);
        assertEquals("zip", ZipFileListItem.ZIP_TYPE_ZIP);
        assertEquals("tgz", ZipFileListItem.ZIP_TYPE_TGZ);
    }
}
