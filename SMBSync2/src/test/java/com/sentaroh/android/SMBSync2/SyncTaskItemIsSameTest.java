package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;

import org.junit.Test;

/**
 * phase14 behaviour-freeze oracle for SyncTaskItem.isSame() — the ~90
 * comparison differential. Written and observed RED-FIRST (against a
 * deliberately mutated copy) BEFORE any phase16 conversion touches this
 * class.
 *
 * The MISSION_V2-mandated rows:
 * - equal items compare true;
 * - EACH participating field group discriminates (mutation → false);
 * - isChecked mutation → STILL TRUE (the task-list check state must not
 *   participate — SyncTaskEditor change detection relies on it);
 * - the four filter/whitelist ArrayList groups compare by CONCATENATED
 *   CONTENT, so order matters within a list (upstream quirk, pinned) —
 *   and a differing list makes isSame false.
 *
 * A Kotlin data-class conversion is FORBIDDEN here precisely because its
 * auto-generated equals diverges from this table (see JcifsExceptionTest
 * precedent: "NO data class without a per-case equality audit").
 */
public class SyncTaskItemIsSameTest {

    /** One field-family mutation to apply to one side of the pair. */
    interface Mutator {
        void apply(SyncTaskItem sti);
    }


    /** Fully-populated baseline: both items built by the same recipe. */
    private static SyncTaskItem populated() {
        SyncTaskItem sti = new SyncTaskItem("photo", true, false);
        sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_SYNC);
        sti.setSyncTaskGroup("family");
        sti.setChecked(true);
        sti.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SMB);
        sti.setMasterDirectoryName("/pic");
        sti.setMasterSmbAddr("192.168.1.50");
        sti.setMasterSmbShareName("share");
        sti.setMasterSmbUserName("u");
        sti.setMasterSmbPassword("p");
        sti.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL);
        sti.setTargetDirectoryName("/dst");
        sti.setTargetZipCompressionLevel(SyncTaskItem.ZIP_OPTION_COMP_LEVEL_MAXIMUM);
        sti.setTargetZipEncryptMethod(SyncTaskItem.ZIP_OPTION_ENCRYPT_AES256);
        sti.setTargetZipPassword("zp");
        sti.setSyncOptionRetryCount("5");
        sti.setSyncOptionDifferentFileAllowableTime(10);
        sti.setSyncOptionWifiStatusOption(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_OFF);
        sti.getFileFilter().add("*.jpg");
        sti.getDirFilter().add("2019");
        sti.getSyncOptionWifiConnectedAccessPointWhiteList().add("ap");
        sti.getSyncOptionWifiConnectedAddressWhiteList().add("192.168.1.0/24");
        sti.setSyncTestMode(true);
        sti.setArchiveRetentionPeriod(30);
        sti.setArchiveSuffixOption("6");
        sti.setMasterFolderError(2);
        sti.setTargetFolderError(4);
        sti.setSyncTaskWifiOptionError(true);
        sti.setSyncOptionSyncWhenCharging(true);
        sti.setSyncOptionOffsetOfDst(90);
        sti.setSyncTwoWayConflictFileRule(SyncTaskItem.SYNC_TASK_TWO_WAY_OPTION_SKIP_SYNC_FILE);
        sti.setSyncTwoWayKeepConflictFile(true);
        sti.setSyncDifferentFileSizeGreaterThanTagetFile(true);
        sti.setSyncOptionMaxFileNameLength(128);
        sti.setSyncFilterFileSizeType("GT");
        sti.setSyncFilterFileSizeValue("2");
        sti.setSyncFilterFileDateType("NEWER");
        sti.setSyncFilterFileDateValue("3");
        return sti;
    }

    @Test
    public void isSame_equalPopulatedItemsCompareTrue() {
        assertTrue(populated().isSame(populated()));
        // and defaults equal defaults
        assertTrue(new SyncTaskItem().isSame(new SyncTaskItem()));
    }

    @Test
    public void isSame_isCheckedMutationDoesNotBreakEquality() {
        // the MISSION_V2-pinned row: check-state must not participate
        SyncTaskItem a = populated();
        SyncTaskItem b = populated();
        a.setChecked(true);
        b.setChecked(false);
        assertTrue(a.isSame(b));
        assertTrue(b.isSame(a));
    }

    @Test
    public void isSame_runningAndTransientishUiStateDoNotBreakEquality() {
        // syncTaskPosition/syncLastSyncTime/syncLastSyncResult/
        // isSyncTaskNameError/syncTaskIsRunning: none participate
        SyncTaskItem a = populated();
        SyncTaskItem b = populated();
        a.setSyncTaskPosition(9);
        a.setLastSyncTime("2026/12/04 00:00:00");
        a.setLastSyncResult(SyncTaskItem.SYNC_STATUS_ERROR);
        a.setSyncTaskNameError(true);
        a.setSyncTaskRunning(true);
        b.setSyncTaskPosition(0);
        b.setLastSyncTime("");
        b.setLastSyncResult(SyncTaskItem.SYNC_STATUS_SUCCESS);
        b.setSyncTaskNameError(false);
        b.setSyncTaskRunning(false);
        assertTrue("runtime/error state must not participate in isSame",
                a.isSame(b));
    }

    @Test
    public void isSame_everyParticipatingFieldDiscriminates() {
        // one row per accessor family that MUST flip isSame to false.
        // Each mutator receives the PAIR (a=mutated, b=baseline).
        Mutator[] mutators = new Mutator[] {
            sti -> sti.setSyncTaskName("other"),
            sti -> sti.setSyncTaskGroup("other"),
            sti -> sti.setSyncTaskAuto(!sti.isSyncTaskAuto()),
            sti -> sti.setSyncTestMode(!sti.isSyncTestMode()),
            sti -> sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_MOVE),
            sti -> sti.setMasterFolderError(1),
            sti -> sti.setTargetFolderError(1),
            sti -> sti.setSyncTaskWifiOptionError(!sti.getSyncTaskWifiOptionError()),
            sti -> sti.setSyncTwoWayConflictFileRule(SyncTaskItem.SYNC_TASK_TWO_WAY_OPTION_COPY_NEWER),
            sti -> sti.setSyncTwoWayKeepConflictFile(!sti.isSyncTwoWayKeepConflictFile()),
            sti -> sti.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL),
            sti -> sti.setMasterDirectoryName("/other"),
            sti -> sti.setMasterLocalMountPoint("/mnt/x"),
            sti -> sti.setMasterSmbShareName("other"),
            sti -> sti.setMasterSmbAddr("1.2.3.4"),
            sti -> sti.setMasterSmbHostName("hn"),
            sti -> sti.setMasterSmbPort("139"),
            sti -> sti.setMasterSmbUserName("other"),
            sti -> sti.setMasterSmbPassword("other"),
            sti -> sti.setMasterSmbDomain("dom"),
            sti -> sti.setMasterSmbProtocol(SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_SMB1),
            sti -> sti.setMasterSmbIpcSigningEnforced(!sti.isMasterSmbIpcSigningEnforced()),
            sti -> sti.setMasterSmbUseSmb2Negotiation(!sti.isMasterSmbUseSmb2Negotiation()),
            sti -> sti.setMasterRemovableStorageID("uuid"),
            sti -> sti.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_USB),
            sti -> sti.setTargetDirectoryName("/other"),
            sti -> sti.setTargetLocalMountPoint("/mnt/y"),
            sti -> sti.setTargetSmbShareName("other"),
            sti -> sti.setTargetSmbAddr("1.2.3.5"),
            sti -> sti.setTargetSmbHostname("hn2"),
            sti -> sti.setTargetSmbPort("445"),
            sti -> sti.setTargetSmbUserName("other"),
            sti -> sti.setTargetSmbPassword("other"),
            sti -> sti.setTargetSmbDomain("dom"),
            sti -> sti.setTargetSmbProtocol(SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_SMB211),
            sti -> sti.setTargetSmbIpcSigningEnforced(!sti.isTargetSmbIpcSigningEnforced()),
            sti -> sti.setTargetSmbUseSmb2Negotiation(!sti.isTargetSmbUseSmb2Negotiation()),
            sti -> sti.setTargetRemovableStorageID("uuid2"),
            sti -> sti.setTargetZipOutputFileName("out.zip"),
            sti -> sti.setTargetZipCompressionLevel(SyncTaskItem.ZIP_OPTION_COMP_LEVEL_FAST),
            sti -> sti.setTargetZipCompressionMethod(SyncTaskItem.ZIP_OPTION_COMP_METHOD_STORE),
            sti -> sti.setTargetZipEncryptMethod(SyncTaskItem.ZIP_OPTION_ENCRYPT_AES128),
            sti -> sti.setTargetZipPassword("other"),
            sti -> sti.setTargetZipFileNameEncoding("MS932"),
            sti -> sti.setTargetZipUseExternalSdcard(!sti.isTargetZipUseExternalSdcard()),
            sti -> sti.setTargetZipUseUsb(!sti.isTargetZipUseUsb()),
            sti -> sti.setArchiveUseRename(!sti.isArchiveUseRename()),
            sti -> sti.setArchiveRenameFileTemplate("IMG_%DATE%"),
            sti -> sti.setArchiveRetentionPeriod(sti.getArchiveRetentionPeriod() + 1),
            sti -> sti.setArchiveCreateDirectory(!sti.isArchiveCreateDirectory()),
            sti -> sti.setArchiveCreateDirectoryTemplate("%MONTH%"),
            sti -> sti.setArchiveSuffixOption("2"),
            sti -> sti.setArchiveEnabled(!sti.isArchiveEnabled()),
            sti -> sti.setSyncFileTypeAudio(!sti.isSyncFileTypeAudio()),
            sti -> sti.setSyncFileTypeImage(!sti.isSyncFileTypeImage()),
            sti -> sti.setSyncFileTypeVideo(!sti.isSyncFileTypeVideo()),
            sti -> sti.setSyncOptionIgnoreFileSize0ByteFile(!sti.isSyncOptionIgnoreFileSize0ByteFile()),
            sti -> sti.setSyncOptionMaxFileNameLength(sti.getSyncOptionMaxFileNameLength() + 1),
            sti -> sti.setSyncFilterFileSizeValue("9"),
            sti -> sti.setSyncFilterFileSizeType("LT"),
            sti -> sti.setSyncFilterFileSizeUnit("KiB"),
            sti -> sti.setSyncFilterFileDateValue("9"),
            sti -> sti.setSyncFilterFileDateType("OLDER"),
            sti -> sti.setSyncProcessRootDirFile(!sti.isSyncProcessRootDirFile()),
            sti -> sti.setSyncOverrideCopyMoveFile(!sti.isSyncOverrideCopyMoveFile()),
            sti -> sti.setSyncConfirmOverrideOrDelete(!sti.isSyncConfirmOverrideOrDelete()),
            sti -> sti.setSyncDetectLastModidiedBySmbsync(!sti.isSyncDetectLastModifiedBySmbsync()),
            sti -> sti.setSyncDoNotResetFileLastModified(!sti.isSyncDoNotResetFileLastModified()),
            sti -> sti.setSyncDifferentFileSizeGreaterThanTagetFile(!sti.isSyncDifferentFileSizeGreaterThanTagetFile()),
            sti -> sti.setSyncOptionRetryCount("9"),
            sti -> sti.setSyncOptionSyncEmptyDirectory(!sti.isSyncOptionSyncEmptyDirectory()),
            sti -> sti.setTargetUseTakenDateTimeToDirectoryNameKeyword(!sti.isTargetUseTakenDateTimeToDirectoryNameKeyword()),
            sti -> sti.setSyncOptionSyncHiddenFile(!sti.isSyncOptionSyncHiddenFile()),
            sti -> sti.setSyncOptionSyncHiddenDirectory(!sti.isSyncOptionSyncHiddenDirectory()),
            sti -> sti.setSyncOptionSyncSubDirectory(!sti.isSyncOptionSyncSubDirectory()),
            sti -> sti.setSyncOptionUseSmallIoBuffer(!sti.isSyncOptionUseSmallIoBuffer()),
            sti -> sti.setSyncOptionDifferentFileBySize(!sti.isSyncOptionDifferentFileBySize()),
            sti -> sti.setSyncOptionDifferentFileByTime(!sti.isSyncOptionDifferentFileByTime()),
            sti -> sti.setSyncOptionDifferentFileAllowableTime(sti.getSyncOptionDifferentFileAllowableTime() + 1),
            sti -> sti.setSyncOptionDeleteFirstWhenMirror(!sti.isSyncOptionDeleteFirstWhenMirror()),
            sti -> sti.setSyncOptionEnsureTargetIsExactMirror(!sti.isSyncOptionEnsureTargetIsExactMirror()),
            sti -> sti.setSyncOptionConfirmNotExistsExifDate(!sti.isSyncOptionConfirmNotExistsExifDate()),
            sti -> sti.setSyncOptionUseExtendedDirectoryFilter1(!sti.isSyncOptionUseExtendedDirectoryFilter1()),
            sti -> sti.setsyncOptionUseDirectoryFilterV2(!sti.isSyncOptionUseDirectoryFilterV2()),
            sti -> sti.setSyncOptionNeverOverwriteTargetFileIfItIsNewerThanTheMasterFile(!sti.isSyncOptionNeverOverwriteTargetFileIfItIsNewerThanTheMasterFile()),
            sti -> sti.setSyncOptionIgnoreDstDifference(!sti.isSyncOptionIgnoreDstDifference()),
            sti -> sti.setSyncOptionOffsetOfDst(sti.getSyncOptionOffsetOfDst() + 10),
            sti -> sti.setSyncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters(!sti.isSyncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters()),
            sti -> sti.setSyncOptionDoNotUseRenameWhenSmbFileWrite(!sti.isSyncOptionDoNotUseRenameWhenSmbFileWrite()),
            sti -> sti.setSyncOptionWifiStatusOption(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_ANY_AP),
            sti -> sti.setSyncOptionTaskSkipIfConnectAnotherWifiSsid(!sti.isSyncOptionTaskSkipIfConnectAnotherWifiSsid()),
            sti -> sti.setSyncOptionSyncAllowGlobalIpAddress(!sti.isSyncOptionSyncAllowGlobalIpAddress()),
            sti -> sti.setSyncOptionMoveOnlyRemoveMasterDirectoryIfEmpty(!sti.isSyncOptionMoveOnlyRemoveMasterDirectoryIfEmpty()),
            // phase34: policy differences must flag the editor's
            // change-detection (a silently-ignored policy edit would
            // mean a save that claims success without persisting)
            sti -> sti.setSyncOptionConflictPolicy(sti.getSyncOptionConflictPolicy().equals("OW") ? "KB" : "OW"),
            sti -> sti.setSyncOptionSyncWhenCharging(!sti.isSyncOptionSyncWhenCharging()),
        };
        for (Mutator m : mutators) {
            SyncTaskItem a = populated();
            SyncTaskItem b = populated();
            m.apply(b);
            assertFalse("isSame must discriminate (mutator #" +
                    java.util.Arrays.asList(mutators).indexOf(m) + ")",
                    a.isSame(b));
        }
    }

    @Test
    public void isSame_filterListsCompareByConcatenatedContent_orderMatters() {
        // upstream compares the joined string, NOT list equality:
        // [a, b] vs [ab] compares EQUAL (concat equal); [b, a] vs [a, b]
        // compares DIFFERENT (concat differs). Both rows pinned.
        SyncTaskItem a = new SyncTaskItem();
        SyncTaskItem b = new SyncTaskItem();
        a.getFileFilter().add("x");
        a.getFileFilter().add("y");
        b.getFileFilter().add("xy");
        assertTrue("concat-equal lists compare same", a.isSame(b));

        SyncTaskItem c = new SyncTaskItem();
        SyncTaskItem d = new SyncTaskItem();
        c.getFileFilter().add("x");
        c.getFileFilter().add("y");
        d.getFileFilter().add("y");
        d.getFileFilter().add("x");
        assertFalse("concat order participates", c.isSame(d));
    }

    @Test
    public void isSame_emptyVsNonEmptyWhitelistsDiscriminate() {
        SyncTaskItem a = populated();
        SyncTaskItem b = populated();
        b.getSyncOptionWifiConnectedAccessPointWhiteList().add("ap2");
        assertFalse(a.isSame(b));

        SyncTaskItem c = populated();
        SyncTaskItem d = populated();
        d.getSyncOptionWifiConnectedAddressWhiteList().add("10.0.0.0/8");
        assertFalse(c.isSame(d));
    }

    @Test
    public void isSame_dirFilterParticipates() {
        // the fourth list group: a differing dir filter must discriminate
        SyncTaskItem a = populated();
        SyncTaskItem b = populated();
        b.getDirFilter().add("2020");
        assertFalse(a.isSame(b));
        // and empty vs populated
        SyncTaskItem x = new SyncTaskItem();
        SyncTaskItem y = new SyncTaskItem();
        y.getDirFilter().add("zzz");
        assertFalse(x.isSame(y));
    }

    @Test
    public void isSame_nullBaselineDefensivelyTrue_onlyForMatchingDefaults() {
        // isSame never NPEs on a fresh pair even with null group/name?
        // It dereferences THIS fields, so a fresh item vs a named item:
        SyncTaskItem named = populated();
        SyncTaskItem fresh = new SyncTaskItem();
        assertFalse(named.isSame(fresh));
        // symmetric direction on defaults:
        assertTrue(new SyncTaskItem().isSame(new SyncTaskItem()));
    }
}
