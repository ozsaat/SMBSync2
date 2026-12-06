package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * phase18 Stage-B oracle for SafManager's PURE STATIC helpers
 * (com.sentaroh.android.Utilities.SafManager — an aar-binary class
 * until phase18 ported it to source). Written RED-FIRST against
 * classpath-shadowing mutants (transcript in the phase18 commit-1
 * message), BEFORE the port lands, per the oracle-first doctrine.
 *
 * These are behaviour-freeze pins for the exact outputs the port must
 * reproduce: the SAF tree-Uri UUID extractor (8 app call sites feed
 * it real ACTION_OPEN_DOCUMENT_TREE result strings) and the
 * path-tail splitter, plus the sentinel/key constants that persist
 * into user data (SharedPreferences uuid keys — renaming either
 * strands every existing install's SAF grants).
 *
 * Frozen quirks (bytecode-verified, see phase18-census.md):
 * - the no-%3A fallback strips THREE chars blind (substring(start,
 *   length-3)) — a raw-colon tree Uri loses its last 3 characters;
 * - substring exceptions are swallowed (empty catch) → "".
 *
 * Context/StorageManager/loader members are DEVICE-gated (T1 smoke +
 * T3-UNVERIFIED row for physical SD/USB) — stage-honest per the
 * census; the DocumentsProvider surface is not JVM-pinnable.
 */
public class SafManagerTest {

    // ---- getUuidFromUri: the %3A decoder (bytecode-verified shape) ------

    @Test
    public void getUuidFromUri_extractsUuidBeforeEncodedColon() {
        // the canonical SAF tree-grant Uri the app builds and persists
        assertEquals("XXXX-YYYY",
                SafManager.getUuidFromUri(
                        "content://com.android.externalstorage.documents/tree/XXXX-YYYY%3A"));
        assertEquals("primary",
                SafManager.getUuidFromUri(
                        "content://com.android.externalstorage.documents/tree/primary%3A"));
    }

    @Test
    public void getUuidFromUri_documentUriUnderATreeExtractsVolumeSegment() {
        // document-level Uri (path segments tree/<uuid>%3A<doc>)
        assertEquals("XXXX-YYYY",
                SafManager.getUuidFromUri(
                        "content://com.android.externalstorage.documents/tree/XXXX-YYYY%3Afolder"));
    }

    @Test
    public void getUuidFromUri_colonlessUriStripsTrailingThreeChars() {
        // no %3A: the fallback lops length-3 after the last '/'
        assertEquals("XXXX-Y",
                SafManager.getUuidFromUri(
                        "content://com.android.externalstorage.documents/tree/XXXX-YYYY"));
        // raw ':' terminator: ALSO no %3A, so the blind 3-char strip
        // eats ':' + 'ry' — frozen upstream behaviour, not a bug to fix
        // in this port (any fix rides phase27's owned-storage rework)
        assertEquals("prima",
                SafManager.getUuidFromUri(
                        "content://com.android.externalstorage.documents/tree/primary:"));
    }

    @Test
    public void getUuidFromUri_degenerateInputsReturnEmptyOrNullGuarded() {
        // "" -> lastIndexOf("%3A")<=0 -> substring(0,-3) throws -> caught
        // by the empty-catch -> "" (swallowed-exception quirk pinned)
        assertEquals("", SafManager.getUuidFromUri(""));
        // length<=3 after '/': substring(0, 0) == ""
        assertEquals("", SafManager.getUuidFromUri("abc"));
        // "a/xyz": substring(2, 2) == ""
        assertEquals("", SafManager.getUuidFromUri("a/xyz"));
    }

    @Test
    public void getUuidFromUri_slashlessUriStripsThreeFromWholeString() {
        // no '/' at all: lastIndexOf('/')==-1 -> substring(0, len-3)
        assertEquals("ab", SafManager.getUuidFromUri("abcde"));
    }

    // ---- getFileNameFromPath (pure splitter, no exceptions) -------------

    @Test
    public void getFileNameFromPath_tailSegmentWins() {
        assertEquals("plainfile", SafManager.getFileNameFromPath("/storage/emulated/0/plainfile"));
        assertEquals("b.zip", SafManager.getFileNameFromPath("/dir/sub/b.zip"));
        assertEquals("b.zip", SafManager.getFileNameFromPath("b.zip"));
    }

    @Test
    public void getFileNameFromPath_trailingSlashTailFollowsSplitSemantics() {
        // "a/b/".split("/") drops the trailing empty segment (java.util
        // regex split semantics) -> tail is "b", NOT ""
        assertEquals("b", SafManager.getFileNameFromPath("a/b/"));
    }

    @Test(expected = ArrayIndexOutOfBoundsException.class)
    public void getFileNameFromPath_bareSlashThrows_theLengthGuardQuirk() {
        // "/".split("/") -> ZERO-length array (both halves empty, all
        // trailing empties removed) and the aar guards st!=null but NOT
        // st.length — so st[st.length-1] is st[-1] =>
        // ArrayIndexOutOfBoundsException. Observed live against the aar
        // (red-baseline run 1). FROZEN: the port must keep the identical
        // null-check-only guard; widening it here would be a behaviour
        // change riding the port (minimal-diff doctrine).
        SafManager.getFileNameFromPath("/");
    }

    // ---- constants persisted into user data / app sentinel checks -------

    @Test
    public void unknownDirectoryConstants_areFrozen() {
        // UNKNOWN_USB_DIRECTORY ("/unknown_usb") is referenced by app code
        // as the "no USB" sentinel; UNKNOWN_SDCARD_DIRECTORY likewise;
        // keep them byte-exact (isSdcardMounted()==false iff root dir
        // equals the sentinel).
        assertEquals("/unknown_usb", SafManager.UNKNOWN_USB_DIRECTORY);
        assertEquals("/sdcard_unknown", SafManager.UNKNOWN_SDCARD_DIRECTORY);
    }

    @Test
    public void uuidPrefKeys_areFrozen() {
        // SharedPreferences keys — persisted user data since upstream;
        // renaming either breaks every existing install's SAF grants.
        assertEquals("removable_tree_uuid_key", SafManager.SDCARD_UUID_KEY);
        assertEquals("usb_tree_uuid_key", SafManager.USB_UUID_KEY);
    }
}
