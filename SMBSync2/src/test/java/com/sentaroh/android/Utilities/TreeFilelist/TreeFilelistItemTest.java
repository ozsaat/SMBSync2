package com.sentaroh.android.Utilities.TreeFilelist;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.Serializable;

import org.junit.Test;

/**
 * phase22 behaviour-freeze oracle for TreeFilelistItem
 * (com.sentaroh.android.Utilities.TreeFilelist — aar-binary
 * until this phase ports it to source). Written RED-FIRST
 * against classpath-shadowing mutants; transcript + XML retained
 * under .verify/phase22/red-first/; tracked copy in the notes.
 *
 * The item is the file-tree DTO serialised into dialog saved-state
 * (FileSelectDialogFragment/CommonFileSelector SavedViewContentsValue
 * carries ArrayList&lt;TreeFilelistItem&gt; + two ints — phase18 census
 * boundary note; this port lands that wire), so the serial form AND
 * serialVersionUID are load-bearing for every in-flight dialog state.
 *
 * Bytecode-recovered facts (census notes/phase22-census.md):
 * - serialVersionUID = 1L (ConstantValue long 1, private static final);
 * - dump() tags "TreeFileListItem" (wrong-case family, frozen verbatim)
 *   — NOT exercised here (Log.v is a stub on the JVM);
 * - setChecked(true) CLEARS triState (quirk frozen);
 * - compareTo: "D"/"F" + path string compare, case-insensitive,
 *   tie-break on fileName case-insensitive, fileName==null ->
 *   IllegalArgumentException;
 * - full-arg ctor param order (fn, cp, d, fl, lm, ic, cr, cw, hd, fp,
 *   lvl); isEncrypted has NO ctor param (always false until a setter
 *   that does not exist — effectively a read-only false in this class);
 * - primordial defaults: isChecked=false, canRead/canWrite from ctor,
 *   childListExpanded=false, listLevel from ctor, hideListItem=false,
 *   subDirLoaded=false, subDirItemCount=0, triState=false,
 *   enableItem=true.
 */
public class TreeFilelistItemTest {

    private static TreeFilelistItem item(String fn, String cap, boolean dir,
            long len, long lm, boolean ic, boolean cr, boolean cw,
            boolean hd, String path, int lvl) {
        return new TreeFilelistItem(fn, cap, dir, len, lm, ic, cr, cw,
                hd, path, lvl);
    }

    // ---- serialVersionUID + Serializable family ----

    @Test
    public void serialVersionIsTheAarPinnedOne() throws Exception {
        assertEquals(1L,
                ObjectStreamClass.lookup(TreeFilelistItem.class)
                        .getSerialVersionUID());
        assertTrue(Serializable.class.isAssignableFrom(
                TreeFilelistItem.class));
        assertTrue(Comparable.class.isAssignableFrom(
                TreeFilelistItem.class));
    }

    @Test
    public void serialRoundTripPreservesEveryPersistedField()
            throws Exception {
        TreeFilelistItem it = item("file.zip", "2020/01/02 03:04,1.2 KB",
                false, 1228L, 1578000000000L, true, true, false, false,
                "/sdcard/f", 2);
        it.setTriState(true);
        it.setChildListExpanded(true);
        it.setSubDirLoaded(true);
        it.setSubDirItemCount(7);
        it.setHideListItem(true);
        it.setEnableItem(false);
        it.setLastModified(42L);

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            oos.writeObject(it);
        }
        Object back;
        try (ObjectInputStream ois = new ObjectInputStream(
                new ByteArrayInputStream(bos.toByteArray()))) {
            back = ois.readObject();
        }
        assertTrue(back instanceof TreeFilelistItem);
        TreeFilelistItem b = (TreeFilelistItem) back;
        assertEquals("file.zip", b.getName());
        assertEquals("2020/01/02 03:04,1.2 KB", b.getCap());
        assertFalse(b.isDir());
        assertEquals(1228L, b.getLength());
        assertEquals(42L, b.getLastModified());
        assertTrue(b.isChecked());
        assertTrue(b.canRead());
        assertFalse(b.canWrite());
        assertFalse(b.isHidden());
        assertEquals("/sdcard/f", b.getPath());
        assertEquals(2, b.getListLevel());
        assertTrue(b.isTriState());
        assertTrue(b.isChildListExpanded());
        assertTrue(b.isSubDirLoaded());
        assertEquals(7, b.getSubDirItemCount());
        assertTrue(b.isHideListItem());
        assertFalse(b.isEnableItem());
        assertFalse(b.isEncrypted());
    }

    // ---- ctor assignment + defaults ----

    @Test
    public void fullArgCtorAssignsInFrozenParamOrder() {
        TreeFilelistItem it = item("d", "cap", true, 5L, 6L, true, false,
                true, false, "/p", 3);
        assertEquals("d", it.getName());
        assertEquals("cap", it.getCap());
        assertTrue(it.isDir());
        assertEquals(5L, it.getLength());
        assertEquals(6L, it.getLastModified());
        assertTrue(it.isChecked());
        assertFalse(it.canRead());
        assertTrue(it.canWrite());
        assertFalse(it.isHidden());
        assertEquals("/p", it.getPath());
        assertEquals(3, it.getListLevel());
    }

    @Test
    public void primordialDefaultsMatchTheAar() {
        TreeFilelistItem it = new TreeFilelistItem("solo");
        assertEquals("solo", it.getName());
        assertNull(it.getCap());
        assertFalse(it.isDir());
        assertEquals(0L, it.getLength());
        assertFalse(it.isChecked());
        assertFalse(it.isChildListExpanded());
        assertEquals(0, it.getListLevel());
        assertFalse(it.isHideListItem());
        assertFalse(it.isSubDirLoaded());
        assertEquals(0, it.getSubDirItemCount());
        assertFalse(it.isTriState());
        assertTrue(it.isEnableItem());
        assertFalse(it.isEncrypted());
        assertNotNull(it);
        // setLastModified round trip
        it.setLastModified(123L);
        assertEquals(123L, it.getLastModified());
    }

    // ---- setChecked / triState quirk ----

    @Test
    public void setCheckedTrueClearsTriStateTheAarWay() {
        TreeFilelistItem it = new TreeFilelistItem("t");
        it.setTriState(true);
        assertTrue(it.isTriState());
        it.setChecked(true);
        assertTrue(it.isChecked());
        // FROZEN QUIRK: checking an item resets the tri-state marker
        assertFalse(it.isTriState());
        // unchecking does NOT restore it either
        it.setTriState(true);
        it.setChecked(false);
        assertFalse(it.isChecked());
        assertTrue("unchecked must leave triState untouched",
                it.isTriState());
    }

    // ---- compareTo (drives the adapter sort + tree order) ----

    @Test
    public void comparableSortsDirectoriesBeforeFilesOnEqualPaths() {
        TreeFilelistItem dir = item("aaa", "", true, 0, 0, false, true,
                true, false, "/root/sub", 0);
        TreeFilelistItem file = item("zzz", "", false, 0, 0, false, true,
                true, false, "/root/sub", 0);
        // "D/root/sub" < "F/root/sub"
        assertTrue(dir.compareTo(file) < 0);
        assertTrue(file.compareTo(dir) > 0);
    }

    @Test
    public void comparableComparesConcatenatedPathsCaseInsensitively() {
        TreeFilelistItem a = item("x", "", false, 0, 0, false, true, true,
                false, "/ROOT/A", 0);
        TreeFilelistItem b = item("x", "", false, 0, 0, false, true, true,
                false, "/root/b", 0);
        // "F/ROOT/A" vs "F/root/b": case-insensitive path compare
        assertTrue(a.compareTo(b) < 0);
        assertTrue(b.compareTo(a) > 0);
    }

    @Test
    public void comparableBreaksPathTiesOnFileNameIgnoringCase() {
        TreeFilelistItem a = item("ALPHA", "", false, 0, 0, false, true,
                true, false, "/root", 0);
        TreeFilelistItem b = item("beta", "", false, 0, 0, false, true,
                true, false, "/root", 0);
        assertTrue(a.compareTo(b) < 0);
        assertTrue(b.compareTo(a) > 0);
        TreeFilelistItem same = item("alpha", "", false, 0, 0, false,
                true, true, false, "/root", 0);
        assertEquals(0, a.compareTo(same));
    }

    @Test
    public void comparableThrowsOnNullOwnFileName() {
        TreeFilelistItem it = item(null, "", false, 0, 0, false, true,
                true, false, "/p", 0);
        TreeFilelistItem other = item("ok", "", false, 0, 0, false, true,
                true, false, "/p", 0);
        try {
            it.compareTo(other);
            fail("IllegalArgumentException expected for null fileName");
        } catch (IllegalArgumentException expected) {
            // frozen aar branch
        }
    }

    // ---- dump is declared (shape only; Log.v stubbed on JVM) ----

    @Test
    public void dumpMethodIsDeclaredWithTheFrozenDescriptor() {
        try {
            TreeFilelistItem.class.getDeclaredMethod("dump", String.class);
        } catch (NoSuchMethodException e) {
            fail("dump(String) missing from the surface");
        }
    }
}
