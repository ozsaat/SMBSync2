package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;

import java.lang.reflect.Field;

import org.junit.Test;

/**
 * phase18 Stage-B oracle for the JVM-pinnable slice of SafFile
 * (com.sentaroh.android.Utilities.SafFile — an aar-binary class
 * until phase18 ported it to source). Written RED-FIRST against a
 * classpath-shadowing mutant (transcript in the phase18 commit-1
 * message), BEFORE the port lands, per the oracle-first doctrine.
 *
 * Scope honesty: SafFile's operative surface is DocumentsProvider
 * (Context/Uri/Cursor) — device-gated (T1 smoke + T3-UNVERIFIED row
 * for physical SD/USB), and the mockable android.jar makes every
 * frame call throw, so no JVM oracle can drive the file ops. What
 * IS frozen here:
 * 1. the SafFileListInfo public field surface (descriptor pin —
 *    the class is package-private but same-package tests may
 *    construct it; listFiles()/list() fill exactly these fields);
 * 2. the DocumentsContract constant table — every METHOD_* call
 *    string, EXTRA_* bundle key, PATH_* and PARAM_* constant the
 *    port must carry (read via reflection; values recovered from
 *    the aar constant pool by javap, recorded in
 *    phase18-census.md, asserted value-exact here against the live
 *    aar so the port lands against a pinned table).
 */
public class SafFileTest {

    // ---- SafFileListInfo: the listFiles()/list() data shape -------------

    @Test
    public void safFileListInfo_publicFieldSurfaceIsExact() {
        // package-private class, package-private ctor — same-package
        // access pins the 7 public fields listFiles()/list() populate.
        SafFile.SafFileListInfo info = new SafFile.SafFileListInfo();
        info.doc_id = "doc-42";
        info.doc_name = "archive.zip";
        info.doc_type = "application/zip";
        info.can_read = true;
        info.can_write = false;
        info.doc_last_modified = 1700000000000L;
        info.doc_length = 12345L;
        assertEquals("doc-42", info.doc_id);
        assertEquals("archive.zip", info.doc_name);
        assertEquals("application/zip", info.doc_type);
        assertEquals(true, info.can_read);
        assertEquals(false, info.can_write);
        assertEquals(1700000000000L, info.doc_last_modified);
        assertEquals(12345L, info.doc_length);
    }

    @Test
    public void safFileListInfo_reflectionConfirmsExactFieldNameSet() throws Exception {
        // Descriptor pin: the survivor bytecode and the port must expose
        // EXACTLY these seven public instance fields, no more, no less.
        Class<?> cls = Class.forName(
                "com.sentaroh.android.Utilities.SafFile$SafFileListInfo");
        java.util.Set<String> expect = new java.util.TreeSet<>(java.util.Arrays.asList(
                "doc_id", "doc_name", "doc_type",
                "can_read", "can_write",
                "doc_last_modified", "doc_length"));
        java.util.Set<String> got = new java.util.TreeSet<>();
        for (Field f : cls.getFields()) {
            got.add(f.getName());
        }
        assertEquals(expect, got);
    }

    // ---- DocumentsContract constant table (provider-call wire shape) ----

    private static String constOf(Class<?> c, String name) throws Exception {
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return (String) f.get(null);
    }

    @Test
    public void methodConstants_areExactProviderCallStrings() throws Exception {
        assertEquals("android:createDocument", constOf(SafFile.class, "METHOD_CREATE_DOCUMENT"));
        assertEquals("android:renameDocument", constOf(SafFile.class, "METHOD_RENAME_DOCUMENT"));
        assertEquals("android:deleteDocument", constOf(SafFile.class, "METHOD_DELETE_DOCUMENT"));
        assertEquals("android:copyDocument", constOf(SafFile.class, "METHOD_COPY_DOCUMENT"));
        assertEquals("android:moveDocument", constOf(SafFile.class, "METHOD_MOVE_DOCUMENT"));
        assertEquals("android:isChildDocument", constOf(SafFile.class, "METHOD_IS_CHILD_DOCUMENT"));
        assertEquals("android:removeDocument", constOf(SafFile.class, "METHOD_REMOVE_DOCUMENT"));
        assertEquals("android:uploadDocument", constOf(SafFile.class, "METHOD_UPLOAD_DOCUMENT"));
        assertEquals("android:compressDocument", constOf(SafFile.class, "METHOD_COMPRESS_DOCUMENT"));
        assertEquals("android:uncompressDocument", constOf(SafFile.class, "METHOD_UNCOMPRESS_DOCUMENT"));
    }

    @Test
    public void extraConstants_areExactBundleKeys() throws Exception {
        assertEquals("parentUri", constOf(SafFile.class, "EXTRA_PARENT_URI"));
        assertEquals("uri", constOf(SafFile.class, "EXTRA_URI"));
        assertEquals("upload_uri", constOf(SafFile.class, "EXTRA_UPLOAD_URI"));
        assertEquals("thumbnail_size", constOf(SafFile.class, "EXTRA_THUMBNAIL_SIZE"));
        assertEquals("document_to", constOf(SafFile.class, "EXTRA_DOCUMENT_TO"));
        assertEquals("delete_after", constOf(SafFile.class, "EXTRA_DELETE_AFTER"));
        assertEquals("documents_compress", constOf(SafFile.class, "EXTRA_DOCUMENTS_COMPRESS"));
        assertEquals("documents_uncompress", constOf(SafFile.class, "EXTRA_DOCUMENTS_UNCOMPRESS"));
        assertEquals("android.content.extra.TARGET_URI", constOf(SafFile.class, "EXTRA_TARGET_URI"));
    }

    @Test
    public void pathAndParamConstants_areExactDocumentsPathSegments() throws Exception {
        assertEquals("root", constOf(SafFile.class, "PATH_ROOT"));
        assertEquals("recent", constOf(SafFile.class, "PATH_RECENT"));
        assertEquals("document", constOf(SafFile.class, "PATH_DOCUMENT"));
        assertEquals("children", constOf(SafFile.class, "PATH_CHILDREN"));
        assertEquals("search", constOf(SafFile.class, "PATH_SEARCH"));
        assertEquals("tree", constOf(SafFile.class, "PATH_TREE"));
        assertEquals("query", constOf(SafFile.class, "PARAM_QUERY"));
        assertEquals("manage", constOf(SafFile.class, "PARAM_MANAGE"));
    }
}
