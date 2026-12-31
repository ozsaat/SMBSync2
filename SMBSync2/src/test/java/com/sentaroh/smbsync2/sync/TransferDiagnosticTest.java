package com.sentaroh.smbsync2.sync;

import static org.junit.Assert.*;

import com.sentaroh.android.SMBSync2.SyncTaskItem;
import com.sentaroh.jcifs.JcifsException;
import java.io.IOException;
import org.junit.Test;

public class TransferDiagnosticTest {
    @Test public void eitherRemoteEndpointProtectsWrappedIoErrors() {
        SyncTaskItem task = new SyncTaskItem();
        assertEquals("100/120", DiagnosticPrivacy.transferFailure(task, new IOException("100/120")));
        assertEquals("IOException", DiagnosticPrivacy.transferFailure(task, new IOException()));
        JcifsException cause = new JcifsException("SyntheticUser64");
        assertFalse(DiagnosticPrivacy.transferFailure(task, cause).contains("SyntheticUser64"));
        IOException error = new IOException("SyntheticPass64", cause);
        task.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SMB);
        assertEquals(DiagnosticPrivacy.failure(error), DiagnosticPrivacy.transferFailure(task, error));
        task.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL);
        task.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SMB);
        assertEquals(DiagnosticPrivacy.failure(error), DiagnosticPrivacy.transferFailure(task, error));
    }
}
