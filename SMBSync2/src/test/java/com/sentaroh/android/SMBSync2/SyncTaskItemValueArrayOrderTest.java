package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

/**
 * phase16-review: additions-only array-order oracle (test-reviewer SHOULD-FIX).
 *
 * The phase14/16 nets pin the individual constants and the *ByIndex helper
 * semantics, but NOTHING pinned the ELEMENT ORDER of the public static
 * @JvmField value arrays — a reordered arrayOf(...) in a conversion (or any
 * later edit) would pass every existing test while silently mismatching
 * spinner list-position to saved wire value. These tables were written
 * against the PRE-conversion Java declarations (git ced524f6
 * SyncTaskItem.java:58/78/145/197/216/231/533/548/567), i.e. oracles-first
 * doctrine: the net exists before the next wave can regress it.
 *
 * Red-first: swapping any two elements in a table row here fails the row
 * (assertArrayEquals is order-sensitive), e.g. the verified-red mutation
 * swapping SIZE list elements GT and LT.
 */
public class SyncTaskItemValueArrayOrderTest {

    @Test
    public void taskTypeList_orderMatchesUpstreamJava() {
        assertArrayEquals(
                new String[]{"M", "C", "X", "S", "A"},
                SyncTaskItem.SYNC_TASK_TYPE_LIST);
    }

    @Test
    public void twoWayOptionList_orderMatchesUpstreamJava() {
        assertArrayEquals(
                new String[]{"0", "1", "2", "3"},
                SyncTaskItem.SYNC_TASK_TWO_WAY_OPTION_LIST);
    }

    @Test
    public void folderTypeList_orderMatchesUpstreamJava() {
        // INT, EXT, USB, ZIP, SMB — SMB deliberately last (upstream layout
        // places the ZIP row above SMB in the editor spinner)
        assertArrayEquals(
                new String[]{"INT", "EXT", "USB", "ZIP", "SMB"},
                SyncTaskItem.SYNC_FOLDER_TYPE_LIST);
    }

    @Test
    public void smbProtocolList_orderMatchesUpstreamJava() {
        // String.valueOf(JcifsAuth.JCIFS_FILE_SMBx) — dialect ordinal order
        assertArrayEquals(
                new String[]{
                        String.valueOf(com.sentaroh.jcifs.JcifsAuth.JCIFS_FILE_SMB1),
                        String.valueOf(com.sentaroh.jcifs.JcifsAuth.JCIFS_FILE_SMB201),
                        String.valueOf(com.sentaroh.jcifs.JcifsAuth.JCIFS_FILE_SMB211),
                        String.valueOf(com.sentaroh.jcifs.JcifsAuth.JCIFS_FILE_SMB212),
                        String.valueOf(com.sentaroh.jcifs.JcifsAuth.JCIFS_FILE_SMB214),
                },
                SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_LIST);
    }

    @Test
    public void zipCompLevelList_orderMatchesUpstreamJava() {
        assertArrayEquals(
                new String[]{"FASTEST", "FAST", "NORMAL", "MAXIMUM", "ULTRA"},
                SyncTaskItem.ZIP_OPTION_COMP_LEVEL_LIST);
    }

    @Test
    public void zipCompMethodList_orderMatchesUpstreamJava() {
        // the METGOD typo list stays verbatim (spinners bind positions)
        assertArrayEquals(
                new String[]{"STORE", "DEFLATE"},
                SyncTaskItem.ZIP_OPTION_COMP_METGOD_LIST);
    }

    @Test
    public void zipEncryptList_orderMatchesUpstreamJava() {
        assertArrayEquals(
                new String[]{"NONE", "STANDARD", "AES128", "AES256"},
                SyncTaskItem.ZIP_OPTION_ENCRYPT_LIST);
    }

    @Test
    public void networkRetryCountList_orderMatchesUpstreamJava() {
        assertArrayEquals(
                new String[]{"3"},
                SyncTaskItem.NETWORK_ERROR_RETRY_COUNT_LIST);
    }

    @Test
    public void allowableTimeList_orderMatchesUpstreamJava() {
        assertArrayEquals(
                new int[]{0, 1, 3, 5, 10},
                SyncTaskItem.SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_LIST);
    }

    @Test
    public void wifiStatusList_orderMatchesUpstreamJava() {
        assertArrayEquals(
                new String[]{"0", "1", "2", "3", "4"},
                SyncTaskItem.SYNC_WIFI_STATUS_WIFI_LIST);
    }

    @Test
    public void syncStatusList_orderMatchesUpstreamJava() {
        assertArrayEquals(
                new int[]{
                        SyncHistoryItem.SYNC_STATUS_SUCCESS,
                        SyncHistoryItem.SYNC_STATUS_CANCEL,
                        SyncHistoryItem.SYNC_STATUS_ERROR,
                        SyncHistoryItem.SYNC_STATUS_WARNING,
                },
                SyncTaskItem.SYNC_STATUS_LIST);
    }

    @Test
    public void pictureArchiveRenameKeywordList_orderMatchesUpstreamJava() {
        // upstream Java list carries only 6 of the 8 keyword constants —
        // YYYYMMDD and HHMMSS are NOT in the list (spinner shows fewer
        // options than the keyword vocabulary); pinned as-is
        assertArrayEquals(
                new String[]{
                        "%DATE%",
                        "%TIME%",
                        "%ORIGINAL-NAME%",
                        "%YEAR%",
                        "%MONTH%",
                        "%DAY%",
                },
                SyncTaskItem.PICTURE_ARCHIVE_RENAME_KEYWORD_LIST);
    }

    @Test
    public void pictureArchiveRetainList_orderMatchesUpstreamJava() {
        assertArrayEquals(
                new int[]{0, 1, 2, 3, 4, 5, 6},
                SyncTaskItem.PICTURE_ARCHIVE_RETAIN_FOR_A_LIST);
    }

    @Test
    public void pictureArchiveSuffixDigitList_orderMatchesUpstreamJava() {
        assertArrayEquals(
                new int[]{0, 2, 3, 4, 5, 6},
                SyncTaskItem.PICTURE_ARCHIVE_SUFFIX_DIGIT_LIST);
    }

    @Test
    public void filterSizeTypeValueArray_orderMatchesUpstreamJava() {
        // NONE, LT, GT — order feeds getSyncFilterFileSizeTypeByIndex
        assertArrayEquals(
                new String[]{"NONE", "LT", "GT"},
                SyncTaskItem.syncFilterFileSizeTypeValueArray);
    }

    @Test
    public void filterSizeUnitValueArray_orderMatchesUpstreamJava() {
        assertArrayEquals(
                new String[]{"BYTE", "KiB", "MiB", "GiB"},
                SyncTaskItem.syncFilterFileSizeUnitValueArray);
    }

    @Test
    public void filterDateTypeValueArray_orderMatchesUpstreamJava() {
        assertArrayEquals(
                new String[]{"NONE", "OLDER", "NEWER", "SYNC_BEGIN_DAY"},
                SyncTaskItem.syncFilterFileDateTypeValueArray);
    }

    @Test
    public void offsetOfDstList_orderMatchesUpstreamJava() {
        assertArrayEquals(
                new int[]{10, 20, 30, 40, 50, 60, 70, 80, 90, 100, 110, 120},
                SyncTaskItem.SYNC_OPTION_OFFSET_OF_DST_LIST);
    }

    @Test
    public void conflictPolicyList_orderMatchesPhase34WireDomain() {
        // phase34: index 0 is the editor-spinner default AND the
        // absence-of-field behaviour ("OW"); ASK/KEEP_BOTH follow. Order
        // is load-bearing (spinner position -> persisted wire value).
        assertArrayEquals(
                new String[]{"OW", "ASK", "KB"},
                SyncTaskItem.SYNC_OPTION_CONFLICT_POLICY_LIST);
    }
}
