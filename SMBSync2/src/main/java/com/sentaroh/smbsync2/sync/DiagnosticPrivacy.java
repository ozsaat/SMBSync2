package com.sentaroh.smbsync2.sync;

import com.sentaroh.android.SMBSync2.SyncTaskItem;
import com.sentaroh.jcifs.JcifsException;
import jcifs.smb.SmbException;
import net.lingala.zip4j.exception.ZipException;

/** Format diagnostics from structured fields. Library messages, causes and wire
 * dumps can contain credentials even when the explicit user field is masked. */
public final class DiagnosticPrivacy {
    private DiagnosticPrivacy() {}

    public static String user(String name) {
        return name == null || name.isEmpty() ? name : "????????";
    }

    // Preserve the existing localized protocol suggestion without echoing its input.
    public static final String PROTOCOL_MISMATCH = "This client is not compatible with the server";

    static String transferFailure(SyncTaskItem task, Exception error) {
        if (error instanceof JcifsException || SyncTaskItem.SYNC_FOLDER_TYPE_SMB.equals(task.getMasterFolderType())
                || SyncTaskItem.SYNC_FOLDER_TYPE_SMB.equals(task.getTargetFolderType())) {
            return failure(error);
        }
        // Local-only transfers retain provider and short-copy details.
        return error.getMessage() == null ? failure(error) : error.getMessage();
    }

    public static String failure(Throwable error) {
        StringBuilder out = new StringBuilder();
        // Bound the walk even for cyclic exception chains.
        for (int depth = 0; error != null && depth < 8; depth++, error = error.getCause()) {
            if (depth > 0) out.append(" / ");
            out.append(error.getClass().getSimpleName());
            if (error instanceof JcifsException || error instanceof SmbException) {
                int status = error instanceof JcifsException ? ((JcifsException) error).getNtStatus()
                        : ((SmbException) error).getNtStatus();
                out.append(" NT Status 0x").append(Integer.toHexString(status));
                if (status != 0 && status != -1) out.append(' ').append(SmbException.getMessageByCode(status));
            } else if (error instanceof ZipException) {
                out.append(' ').append(((ZipException) error).getType());
            }
            if (error.getMessage() != null && error.getMessage().contains(PROTOCOL_MISMATCH))
                out.append(' ').append(PROTOCOL_MISMATCH);
        }
        return out.toString();
    }
}
