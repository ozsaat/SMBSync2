package com.sentaroh.smbsync2.sync;

import com.sentaroh.android.SMBSync2.CommonUtilities;
import com.sentaroh.android.SMBSync2.R;
import com.sentaroh.android.SMBSync2.SyncTaskItem;

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.

*/

import android.os.Build;
import android.os.SystemClock;

import com.sentaroh.jcifs.JcifsException;

import com.sentaroh.smbsync2.sync.SyncThread.SyncThreadWorkArea;
import com.sentaroh.android.Utilities.BufferedZipFile;
import com.sentaroh.android.Utilities.StringUtil;
import com.sentaroh.android.Utilities.ZipFileListItem;
import com.sentaroh.android.Utilities.ZipUtil;

import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.exception.ZipException;
import net.lingala.zip4j.model.FileHeader;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.AesKeyStrength;
import net.lingala.zip4j.model.enums.CompressionLevel;
import net.lingala.zip4j.model.enums.CompressionMethod;
import net.lingala.zip4j.model.enums.EncryptionMethod;
import net.lingala.zip4j.progress.ProgressMonitor;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static com.sentaroh.android.SMBSync2.Constants.APP_SPECIFIC_DIRECTORY;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_REQUEST_COPY;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_REQUEST_DELETE_FILE;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_REQUEST_MOVE;

public class SyncThreadSyncZip {

    private static void configure(SyncThreadWorkArea stwa, SyncTaskItem sti, String from, ZipFile zf, ZipParameters zp) {
        String zip_password = null;
        zp.setDefaultFolderPath(sti.getMasterLocalMountPoint());
        zp.setRootFolderNameInZip("");

        if (sti.getTargetZipCompressionLevel().equals(SyncTaskItem.ZIP_OPTION_COMP_LEVEL_FASTEST))
            zp.setCompressionLevel(CompressionLevel.FASTEST);
        else if (sti.getTargetZipCompressionLevel().equals(SyncTaskItem.ZIP_OPTION_COMP_LEVEL_FAST))
            zp.setCompressionLevel(CompressionLevel.FAST);
        else if (sti.getTargetZipCompressionLevel().equals(SyncTaskItem.ZIP_OPTION_COMP_LEVEL_NORMAL))
            zp.setCompressionLevel(CompressionLevel.NORMAL);
        else if (sti.getTargetZipCompressionLevel().equals(SyncTaskItem.ZIP_OPTION_COMP_LEVEL_MAXIMUM))
            zp.setCompressionLevel(CompressionLevel.MAXIMUM);
        else if (sti.getTargetZipCompressionLevel().equals(SyncTaskItem.ZIP_OPTION_COMP_LEVEL_ULTRA))
            zp.setCompressionLevel(CompressionLevel.ULTRA);

        zp.setCompressionMethod(CompressionMethod.DEFLATE);

        if (sti.getTargetZipEncryptMethod().equals(SyncTaskItem.ZIP_OPTION_ENCRYPT_STANDARD)) {
            zp.setEncryptionMethod(EncryptionMethod.ZIP_STANDARD);
            zp.setEncryptFiles(true);
            zip_password = sti.getTargetZipPassword();
        } else if (sti.getTargetZipEncryptMethod().equals(SyncTaskItem.ZIP_OPTION_ENCRYPT_AES128)) {
            zp.setEncryptionMethod(EncryptionMethod.AES);
            zp.setAesKeyStrength(AesKeyStrength.KEY_STRENGTH_128);
            zp.setEncryptFiles(true);
            zip_password = sti.getTargetZipPassword();
        } else if (sti.getTargetZipEncryptMethod().equals(SyncTaskItem.ZIP_OPTION_ENCRYPT_AES256)) {
            zp.setEncryptionMethod(EncryptionMethod.AES);
            zp.setAesKeyStrength(AesKeyStrength.KEY_STRENGTH_256);
            zp.setEncryptFiles(true);
            zip_password = sti.getTargetZipPassword();
        }
        if (zip_password != null) {
            // 2.x: password lives on the ZipFile (1.x carried it in
            // ZipParameters); addFile picks it up from there.
            zf.setPassword(zip_password.toCharArray());
        }

    }

    public static int syncMirrorInternalToInternalZip(SyncThreadWorkArea work, SyncTaskItem task, String from, String path) {
        return syncZip(work, task, from, path, false, true);
    }

    public static int syncCopyInternalToInternalZip(SyncThreadWorkArea work, SyncTaskItem task, String from, String path) {
        return syncZip(work, task, from, path, false, false);
    }

    public static int syncMoveInternalToInternalZip(SyncThreadWorkArea work, SyncTaskItem task, String from, String path) {
        return syncZip(work, task, from, path, true, false);
    }

    private static int syncZip(SyncThreadWorkArea w, SyncTaskItem task, String from, String path,
                               boolean move, boolean mirror) {
        if (!w.gp.syncThreadCtrl.isEnabled()) return SyncTaskItem.SYNC_STATUS_CANCEL;
        boolean external = task.isTargetZipUseExternalSdcard();
        boolean saf = external && Build.VERSION.SDK_INT <= 29;
        boolean copyBack = saf && Build.VERSION.SDK_INT < 24;
        File root = new File(external ? w.gp.safMgr.getSdcardRootPath() : w.gp.internalRootDirectory);
        File target = new File(root, StorageBoundary.relative(path, false));
        StorageBoundary.pair(from, target.getPath());
        File parent = target.getParentFile();
        boolean simulate = task.isSyncTestMode();
        try {
            if (!target.getCanonicalPath().startsWith(root.getCanonicalPath() + "/")
                    || !target.getCanonicalFile().equals(new File(parent.getCanonicalFile(), target.getName())))
                throw new IOException(path);
            if (!simulate && !saf && !parent.isDirectory() && !parent.mkdirs()) throw new IOException(path);
            // Direct MOVE works beside the destination so a failed add cannot damage the old ZIP.
            // API 21 does not guarantee a writable app-specific cache on removable storage.
            File scratch = !saf ? parent : copyBack ? w.context.getCacheDir() : new File(root, APP_SPECIFIC_DIRECTORY + "/cache");
            StorageBoundary.path(scratch.getPath());
            if (!simulate && !scratch.isDirectory() && !scratch.mkdirs()) throw new IOException(scratch.getPath());
            try (ZipMoveCommit batch = !simulate && (move || saf)
                    ? new ZipMoveCommit(target, scratch, w.gp.syncThreadCtrl::isEnabled) : null) {
                if (batch != null) {
                    TransferCommit.Source existing = saf && target.exists()
                            ? SyncThreadCopyFile.archiveSaf(w, target, SyncThread.findSafFile(w, target.getPath()))
                            : SyncThreadCopyFile.local(w, target, false);
                    batch.prepare(existing, progress(w, task, R.string.msgs_mirror_file_zip_copy_to_work));
                }
                File archive = batch == null ? target : batch.work;
                ZipParameters params = new ZipParameters();
                w.zipFileNameEncoding = ZipUtil.DEFAULT_ZIP_FILENAME_ENCODING;
                w.zipFileCopyBackRequired = false;
                try (ZipFile zip = new ZipFile(archive)) {
                    zip.setCharset(java.nio.charset.Charset.forName(w.zipFileNameEncoding));
                    configure(w, task, from, zip, params);
                    if (archive.exists() && zip.isSplitArchive()) {
                        SyncThread.showMsg(w, false, task.getSyncTaskName(), "I", from, target.getName(), "",
                                w.context.getString(R.string.msgs_mirror_file_zip_split_archive_can_not_be_used));
                        return SyncTaskItem.SYNC_STATUS_ERROR;
                    }
                    w.zipFileList = archive.exists()
                            ? ZipUtil.buildZipFileList(archive.getPath(), w.zipFileNameEncoding) : new ArrayList<>();
                    int result = moveCopyInternalToInternalZip(w, task, move, from, from, new File(from), zip, params, batch, target);
                    if (result == SyncTaskItem.SYNC_STATUS_SUCCESS && mirror)
                        result = syncDeleteInternalToInternalZip(w, task, from, zip, params, batch);
                    if (result != SyncTaskItem.SYNC_STATUS_SUCCESS) return result;
                }
                if (batch != null) {
                    if (w.zipFileCopyBackRequired) batch.modified();
                    char[] password = params.isEncryptFiles() ? task.getTargetZipPassword().toCharArray() : null;
                    batch.finish(password, verify -> {
                        TransferCommit.Progress report = progress(w, task, R.string.msgs_mirror_file_zip_copy_back_from_work);
                        if (saf) {
                            SyncThreadCopyFile.SafFiles files = new SyncThreadCopyFile(w, task,
                                    SyncThreadCopyFile.Target.EXTERNAL, target.getPath()).new SafFiles();
                            batch.publish(files, copyBack, files::moveCached, report, verify);
                        } else {
                            TransferCommit.LocalFiles files = new TransferCommit.LocalFiles(parent);
                            batch.publish(files, false, file -> {
                                if (!file.renameTo(files.file(file.getName()))) throw new IOException(file.getPath());
                            }, report, verify);
                        }
                    });
                }
                return w.gp.syncThreadCtrl.isEnabled() ? SyncTaskItem.SYNC_STATUS_SUCCESS : SyncTaskItem.SYNC_STATUS_CANCEL;
            }
        } catch (IOException | JcifsException | RuntimeException failure) {
            if (!w.gp.syncThreadCtrl.isEnabled()) return SyncTaskItem.SYNC_STATUS_CANCEL;
            String message = w.context.getString(R.string.msgs_mirror_task_file_failed) + " " + DiagnosticPrivacy.failure(failure);
            w.gp.syncThreadCtrl.setThreadMessage(message);
            SyncThread.showMsg(w, true, task.getSyncTaskName(), "E", path, target.getName(), message);
            SyncThread.printStackTraceElement(w, failure.getStackTrace());
            return SyncTaskItem.SYNC_STATUS_ERROR;
        }
    }

    private static TransferCommit.Progress progress(SyncThreadWorkArea w, SyncTaskItem task, int text) {
        return (bytes, size) -> {
            if (size > 0) SyncThread.showProgressMsg(w, task.getSyncTaskName(),
                    w.context.getString(text, bytes * 100 / size));
        };
    }

    static private ZipFileListItem getZipFileListItem(SyncThreadWorkArea stwa, String fp) {
        ZipFileListItem zfli = null;
        for (ZipFileListItem item : stwa.zipFileList) {
            if (item.getPath().equals(fp)) {
                zfli = item;
                break;
            }
        }
        return zfli;
    }

    static private boolean isFileChanged(SyncThreadWorkArea stwa, SyncTaskItem sti,// stwa: target_zip.
                                         String from_path, File mf, boolean ac) { //from_path and mf: file to be copied to zip (master)
        boolean result = false;
        ZipFileListItem zfli = getZipFileListItem(stwa, from_path);
        if (zfli != null) {
            result = isFileChangedDetailCompare(stwa, sti, from_path,
                    true, zfli.getLastModifiedTime(), zfli.getFileLength(),
                    mf.exists(), mf.lastModified(), mf.length(),
                    ac);
        } else {
            result = true;
        }
        return result;
    }

    static final private boolean isFileChangedDetailCompare(SyncThreadWorkArea stwa, SyncTaskItem sti,
                                                            String lf_path, boolean tf_exists, long tf_time, long tf_length, //stwa: zip, target ZIP
                                                            boolean mf_exists, long mf_time, long mf_length, //from_path and mf: file to be copied to zip (master)
                                                            boolean ac) {
        boolean diff = false;
        boolean orphan_file = false;

        long time_diff = Math.abs((mf_time - tf_time));
        long length_diff = Math.abs((mf_length - tf_length));

        if (ac) { // boolean ALL_COPY
            diff = true;
        } else if (mf_exists != tf_exists) {
            orphan_file = true;
            diff = true;
        } else if (sti.isSyncOptionDifferentFileBySize() && length_diff > 0) {
            if (sti.isSyncDifferentFileSizeGreaterThanTagetFile()) {
                if (mf_length>tf_length) {
                    diff = true;
                }
            } else {
                diff = true;
            }
        } else if (sti.isSyncOptionDifferentFileByTime()) {//Check lastModified(). Compare by size_diff is disabled or length_diff == 0 --> compare same size files by time
            if (time_diff > stwa.syncDifferentFileAllowableTime) {
                if (sti.isSyncOptionIgnoreDstDifference()) {
                    if (Math.abs(time_diff-stwa.offsetOfDaylightSavingTime)<=stwa.syncDifferentFileAllowableTime) { //difference is exactly dst_offset +/- user set tolerance (msec)
                        diff=false;
                    } else {
                        diff=true;
                    }
                } else {
                    diff = true;
                }
            } else { //time_diff is <= syncDifferentFileAllowableTime
                diff = false;
            }
        }  else if (!(sti.isSyncOptionDifferentFileBySize() && length_diff == 0)) { //length_diff == 0 or both compare by time_diff and size_diff are disabled --> if files are same size and compare by size was enabled, they are same, else:
            diff = true; //neither "compare by time" nor "compare by size" are enabled: always overwrite traget, do not update or use SMBSync2 List
        }
        if (stwa.gp.settingDebugLevel >= 3) {
            stwa.util.addDebugMsg(3, "I", "isFileChangedDetailCompare");
            if (mf_exists) stwa.util.addDebugMsg(3, "I", "Master file length=" + mf_length +
                    ", last modified(ms)=" + mf_time +
                    ", date=" + StringUtil.convDateTimeTo_YearMonthDayHourMinSec((mf_time / 1000) * 1000));
            else stwa.util.addDebugMsg(3, "I", "Master file does not exists");
            if (tf_exists) stwa.util.addDebugMsg(3, "I", "Target file length=" + tf_length +
                    ", last modified(ms)=" + tf_time +
                    ", date=" + StringUtil.convDateTimeTo_YearMonthDayHourMinSec((tf_time / 1000) * 1000));
            else stwa.util.addDebugMsg(3, "I", "Target file does not exists");
            stwa.util.addDebugMsg(3, "I", "allcopy=" + ac + ",orphan_file=" + orphan_file +
                    ",time_diff=" + time_diff + ",length_diff=" + length_diff + ", diff=" + diff);
        } else {
            stwa.util.addDebugMsg(1, "I", "isFileChangedDetailCompare(ZIP) fp="+lf_path+ ", orphan_file=" + orphan_file +
                    ", time_diff=" + time_diff + ", length_diff=" + length_diff + ", diff=" + diff+", target_time="+tf_time+", master_time="+mf_time);
        }
        return diff;
    }

    private static void createDirectoryToZip(SyncThreadWorkArea w, SyncTaskItem task, String path,
                                             ZipFile zip, ZipParameters params) throws IOException {
        if (task.isSyncTestMode() || params.getDefaultFolderPath().equals(path)) return;
        String entry = path.substring(params.getDefaultFolderPath().length() + 1) + "/";
        if (zip.getFileHeader(entry) == null) {
            zip.addFile(new File(path), params);
            w.zipFileCopyBackRequired = true;
        }
    }

    static private int moveCopyInternalToInternalZip(SyncThreadWorkArea stwa, SyncTaskItem sti, boolean move_file,
                                                     String from_base, String from_path, File mf, ZipFile zf, ZipParameters zp,
                                                     ZipMoveCommit batch, File target) {
        if (!stwa.gp.syncThreadCtrl.isEnabled()) return SyncTaskItem.SYNC_STATUS_CANCEL;
        if (mf.equals(target) || (batch != null && mf.equals(batch.work.getParentFile())))
            return SyncTaskItem.SYNC_STATUS_SUCCESS;
        if (stwa.gp.settingDebugLevel >= 2)
            stwa.util.addDebugMsg(2, "I", CommonUtilities.getExecutedMethodName() + " entered, from=" + from_path +
                    ", dest=" + zf.getFile().getPath() + ", move=" + move_file);
        int sync_result = 0;
        try {
            String t_from_path = from_path.substring(from_base.length());
            if (mf.exists()) {
                if (mf.isDirectory()) { // Directory copy
                    if (!SyncThread.isHiddenDirectory(stwa, sti, mf) && SyncThread.isDirectoryToBeProcessed(stwa, t_from_path)) {
                        if (mf.canRead()) {
                            if (sti.isSyncOptionSyncEmptyDirectory()) {
                                createDirectoryToZip(stwa, sti, from_path, zf, zp);
                            }
                            File[] children = StorageBoundary.children(mf.listFiles());
                            if (children != null) {
                                for (File element : children) {
                                    if (sync_result == SyncTaskItem.SYNC_STATUS_SUCCESS) {
                                        if (!element.getName().equals(".android_secure")) {
                                            if (element.isFile()) {
                                                sync_result = moveCopyInternalToInternalZip(stwa, sti, move_file, from_base, from_path + "/" + element.getName(),
                                                        element, zf, zp, batch, target);
                                            } else {
                                                if (sti.isSyncOptionSyncSubDirectory()) {
                                                    sync_result = moveCopyInternalToInternalZip(stwa, sti, move_file, from_base, from_path + "/" + element.getName(),
                                                            element, zf, zp, batch, target);
                                                } else {
                                                    if (stwa.gp.settingDebugLevel >= 1)
                                                        stwa.util.addDebugMsg(1, "I", "Sub directory was not sync, dir=" + from_path);
                                                }
                                            }
                                        }
                                    } else {
                                        return sync_result;
                                    }
                                    if (!stwa.gp.syncThreadCtrl.isEnabled()) {
                                        sync_result = SyncTaskItem.SYNC_STATUS_CANCEL;
                                        break;
                                    }
                                }
                            } else {
                                throw new IOException(mf.getPath());
                            }
                        } else {
                            stwa.totalIgnoreCount++;
                            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "W", "", "",
                                    stwa.context.getString(R.string.msgs_mirror_task_directory_ignored_because_can_not_read, from_path + "/" + mf.getName()));
                        }
                    }
                } else { // file copy
                    if (SyncThread.isDirectorySelectedByFileName(stwa, t_from_path) &&
                            !SyncThread.isHiddenFile(stwa, sti, mf) &&
                            SyncThread.isFileSelected(stwa, sti, t_from_path, from_path, mf.length(), mf.lastModified())) {
                        boolean tf_exists = zf.getFileHeader(t_from_path.substring(1)) != null;
                        // phase34d: LIVE collision probe in the ZIP ENTRY
                        // namespace (= from_path relative to the internal
                        // root — the same key isFileChanged/zipFileList
                        // address; the stock tf_exists probe above keys a
                        // different, upstream-vintage namespace and is
                        // deliberately left as-is).
                        String prefix = zp.getDefaultFolderPath() + "/";
                        if (!mf.getPath().startsWith(prefix)) throw new IOException(from_path);
                        String conflict_entry = mf.getPath().substring(prefix.length());
                        FileHeader cfh = zf.getFileHeader(conflict_entry);
                        boolean conflict_exists = cfh != null;
                        long conflict_length = cfh == null ? 0 : cfh.getUncompressedSize();
                        long conflict_lastmod = entryTime(conflict_entry, cfh);
                        if (tf_exists && !sti.isSyncOverrideCopyMoveFile()) {
                            //Ignore override the file
                            if (move_file)
                                stwa.util.addLogMsg("W", from_path, stwa.context.getString(R.string.msgs_mirror_ignore_override_move_file));
                            else
                                stwa.util.addLogMsg("W", from_path, stwa.context.getString(R.string.msgs_mirror_ignore_override_copy_file));
                        } else {
                            if (move_file) {
                                if (SyncThread.sendConfirmRequest(stwa, sti, SMBSYNC2_CONFIRM_REQUEST_MOVE, t_from_path)) {
                                    boolean changed = isFileChanged(stwa, sti, conflict_entry, mf, stwa.ALL_COPY);
                                    String placement = conflict_entry;
                                    if (changed && conflict_exists) {
                                        int sep = conflict_entry.lastIndexOf("/");
                                        SyncThread.ConflictOutcome co = SyncThread.resolveConflictPlacement(stwa, sti,
                                                from_path, mf.getName(), mf.length(), mf.lastModified(),
                                                conflict_entry, sep < 0 ? "/" : conflict_entry.substring(0, sep),
                                                true, conflict_length, conflict_lastmod, newZipAdapter(stwa, sti, zf));
                                        if (!co.proceed) return sync_result;
                                        if (!co.renamedTo.isEmpty()) placement = zipEntryName(co.renamedTo);
                                    }
                                    sync_result = stageMove(stwa, sti, mf, conflict_entry, placement, changed, zf, zp, batch);
                                } else {
                                    stwa.totalIgnoreCount++;
                                    SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", t_from_path, mf.getName(),
                                            "", stwa.context.getString(R.string.msgs_mirror_confirm_move_cancel));
                                }
                            } else {
                                if (isFileChanged(stwa, sti, conflict_entry, mf, stwa.ALL_COPY)) {
                                    // phase34d: conflict gate (COPY variant, ZIP target) — see
                                    // the MOVE variant above for the namespace contract.
                                    String conflict_dest_name = mf.getName();
                                    String conflict_renamed_entry = "";
                                    if (conflict_exists) {
                                        int sep = conflict_entry.lastIndexOf("/");
                                        SyncThread.ConflictOutcome co = SyncThread.resolveConflictPlacement(stwa, sti,
                                                from_path, mf.getName(), mf.length(), mf.lastModified(),
                                                conflict_entry, sep < 0 ? "/" : conflict_entry.substring(0, sep),
                                                conflict_exists, conflict_length, conflict_lastmod,
                                                newZipAdapter(stwa, sti, zf));
                                        if (!co.proceed) return sync_result;
                                        if (!co.renamedTo.equals("")) {
                                            conflict_dest_name = co.renamedTo.substring(co.renamedTo.lastIndexOf("/") + 1);
                                            conflict_renamed_entry = zipEntryName(co.renamedTo);
                                        }
                                    }
                                    if (!tf_exists || SyncThread.sendConfirmRequest(stwa, sti, SMBSYNC2_CONFIRM_REQUEST_COPY, t_from_path)) {
                                        sync_result = copyFileInternalToInternalZip(stwa, sti, mf,
                                                conflict_renamed_entry.isEmpty() ? conflict_entry : conflict_renamed_entry, zf, zp, false);
                                        if (sync_result == SyncTaskItem.SYNC_STATUS_SUCCESS) {
                                            String tmsg = tf_exists && conflict_dest_name.equals(mf.getName()) ? stwa.msgs_mirror_task_file_replaced : stwa.msgs_mirror_task_file_copied;
                                            SyncThread.showMsg(stwa, false, sti.getSyncTaskName(), "I", from_path, mf.getName(), "", tmsg);
                                            if (!sti.isSyncTestMode() && !conflict_renamed_entry.isEmpty()) {
                                                String entry = conflict_renamed_entry;
                                                long sourceTime = mf.lastModified();
                                                long time = entryTime(entry, zf.getFileHeader(entry));
                                                Runnable seed = () -> remember(stwa, entry, time, sourceTime);
                                                if (batch == null) seed.run();
                                                else batch.afterPublication(seed);
                                            }
                                            stwa.totalCopyCount++;
                                        }
                                    } else {
                                        stwa.totalIgnoreCount++;
                                        SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", t_from_path, mf.getName(),
                                                "", stwa.context.getString(R.string.msgs_mirror_confirm_copy_cancel));
                                    }
                                }
                            }
                            if (!stwa.gp.syncThreadCtrl.isEnabled())
                                sync_result = SyncTaskItem.SYNC_STATUS_CANCEL;
                        }
                    }
                }
            } else {
                stwa.gp.syncThreadCtrl.setThreadMessage(stwa.context.getString(R.string.msgs_mirror_task_master_not_found) + " " + from_path);
                SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "E", "", "", stwa.gp.syncThreadCtrl.getThreadMessage());
                return SyncTaskItem.SYNC_STATUS_ERROR;
            }
        } catch (IOException e) {
            if (!stwa.gp.syncThreadCtrl.isEnabled()) return SyncTaskItem.SYNC_STATUS_CANCEL;
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "",
                    CommonUtilities.getExecutedMethodName() + " From=" + from_path);
            String message = DiagnosticPrivacy.failure(e);
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "", message);
            SyncThread.printStackTraceElement(stwa, e.getStackTrace());
            stwa.gp.syncThreadCtrl.setThreadMessage(message);
            return SyncTaskItem.SYNC_STATUS_ERROR;
        }

        return sync_result;
    }

    private static int stageMove(SyncThreadWorkArea w, SyncTaskItem task, File file, String original,
                                 String entry, boolean changed, ZipFile zip, ZipParameters params,
                                 ZipMoveCommit batch) throws IOException {
        long modified = file.lastModified(), bytes = file.length();
        long[] elapsed = {0};
        Runnable copied = () -> {
            w.totalCopyCount++;
            if (!task.isSyncTestMode()) {
                w.totalTransferByte += bytes;
                w.totalTransferTime += elapsed[0];
            }
            if (!original.equals(entry)) {
                SyncThread.reportKeptBoth(w, task, original, file.getName(), entry);
            }
        };
        Runnable moved = () -> {
            w.totalDeleteCount++;
            if (!task.isSyncTestMode()) SyncThread.scanMediaFile(w, file.getPath());
            SyncThread.showMsg(w, false, task.getSyncTaskName(), "I", file.getPath(), file.getName(),
                    "", w.context.getString(R.string.msgs_mirror_task_file_deleted));
            SyncThread.showMsg(w, false, task.getSyncTaskName(), "I", file.getPath(), file.getName(),
                    "", w.msgs_mirror_task_file_moved);
        };
        if (task.isSyncTestMode()) {
            if (changed) copied.run();
            moved.run();
            return SyncTaskItem.SYNC_STATUS_SUCCESS;
        }
        batch.queue(file, entry, changed ? copied : null, moved);
        if (!changed) return SyncTaskItem.SYNC_STATUS_SUCCESS;
        long start = System.currentTimeMillis();
        int result = copyFileInternalToInternalZip(w, task, file, entry, zip, params, true);
        elapsed[0] = System.currentTimeMillis() - start;
        if (result == SyncTaskItem.SYNC_STATUS_SUCCESS && !original.equals(entry)) {
            long time = entryTime(entry, zip.getFileHeader(entry));
            batch.afterPublication(() -> remember(w, entry, time, modified));
        }
        return result;
    }

    // Only the resolver uses a synthetic leading slash for the archive root.
    // A raw ZIP header must never enter the absolute local bookkeeping namespace.
    static String mirrorEntry(String path) {
        if (path.startsWith("/")) throw new StorageBoundary.Invalid();
        return StorageBoundary.relative(path, false);
    }

    static final private int syncDeleteInternalToInternalZip(SyncThreadWorkArea stwa, SyncTaskItem sti, String from_path,
                                                             ZipFile zf, ZipParameters zp, ZipMoveCommit batch) {
        int sync_result = 0;
        if (stwa.gp.settingDebugLevel >= 2)
            stwa.util.addDebugMsg(2, "I", CommonUtilities.getExecutedMethodName() + " master=", from_path, ", target=", zf.getFile().getPath());
        try {
            String root_dir = StorageBoundary.relative(from_path.substring(zp.getDefaultFolderPath().length()), false);
            ArrayList<FileHeader> remove_list = new ArrayList<FileHeader>();
            for (ZipFileListItem zfli : stwa.zipFileList) {
                String entry = mirrorEntry(zfli.getPath());
                if (!root_dir.isEmpty() && !entry.startsWith(root_dir + "/")) continue;
                String zf_name = root_dir.isEmpty() ? entry : entry.substring(root_dir.length() + 1);
                if (!zf_name.isEmpty()) {
                    String master_path = from_path + "/" + zf_name;
                    StorageBoundary.path(master_path);
                    File mf = new File(master_path);

                    boolean remove_zfli = false;
                    boolean is_directory = zfli.isDirectory();
                    if (is_directory && !SyncThread.isHiddenDirectory(stwa, sti, zf_name)) { // Directory Delete
                        if (sti.isSyncOptionEnsureTargetIsExactMirror()) {//delete the target dir if source dir doesn't exist OR if it is excluded by dir filters
                            remove_zfli = !mf.exists() || !SyncThread.isDirectoryToBeProcessed(stwa, zf_name);
                        } else if (SyncThread.isDirectoryToBeProcessed(stwa, zf_name)) {//delete target dir if it is included by dir filter AND it is deleted from source dir
                            remove_zfli = !mf.exists();
                        } //target dir is excluded by filters: never remove target dir (remove_zfli=false), do not waste time checking mf.exists()
                    } else if (!is_directory && !SyncThread.isHiddenFile(stwa, sti, zf_name)) { // file Delete
                        if (sti.isSyncOptionEnsureTargetIsExactMirror()) {//delete target file if source doesn't exist or if the file is excluded/not included by filters
                            remove_zfli = !mf.exists() || !SyncThread.isDirectorySelectedByFileName(stwa, zf_name) || !SyncThread.isFileSelectedByName(stwa, sti, zf_name);
                        } else if (SyncThread.isDirectorySelectedByFileName(stwa, zf_name) && SyncThread.isFileSelectedByName(stwa, sti, zf_name)) {//delete target file if it is included by filters and it doesn't exist on source
                            remove_zfli = !mf.exists();
                        } //file is excluded by filters: never remove target file, do not waste time checking mf.exists()
                        // phase34-review (F3): kept-both slots survive the mirror sweep
                        // (FLMT keys are zip ENTRY names — zfli.getPath() is the
                        // entry key the 34d seeding used; the master counterpart
                        // is a plain local File on the internal master)
                        if (remove_zfli) {
                            String kb_base = SyncThread.keptBothSlotBaseName(stwa, sti, zfli.getPath(), zfli.getFileName());
                            if (kb_base != null && new File(master_path.substring(0, master_path.lastIndexOf("/") + 1) + kb_base).exists()) remove_zfli = false;
                        }
                    }

                    if (remove_zfli) {
                        List<FileHeader> fhl = zf.getFileHeaders();
                        String del = "";
                        if (is_directory) del = "/";
                        for (FileHeader dfh : fhl) {
                            if (dfh.getFileName().equals(entry + del)) {
                                if (SyncThread.sendConfirmRequest(stwa, sti, SMBSYNC2_CONFIRM_REQUEST_DELETE_FILE, dfh.getFileName())) {
                                    remove_list.add(dfh);
//									if (!sti.isSyncTestMode()) zf.removeFile(dfh);
                                    if (is_directory)
                                        SyncThread.showMsg(stwa, false, sti.getSyncTaskName(), "I", zfli.getPath(), zfli.getFileName(),
                                                "", stwa.context.getString(R.string.msgs_mirror_task_dir_deleted));
                                    else
                                        SyncThread.showMsg(stwa, false, sti.getSyncTaskName(), "I", zfli.getPath(), zfli.getFileName(),
                                                "", stwa.context.getString(R.string.msgs_mirror_task_file_deleted));
                                    stwa.totalDeleteCount++;
                                    break;
                                } else {
                                    stwa.totalIgnoreCount++;
                                    SyncThread.showMsg(stwa, false, sti.getSyncTaskName(), "I", zfli.getPath(), zfli.getFileName(),
                                            "", stwa.context.getString(R.string.msgs_mirror_confirm_delete_cancel));
                                }
                            }
                        }
                    }
                }
            }
            if (remove_list.size() > 0 && !sti.isSyncTestMode()) {
                BufferedZipFile bzf = new BufferedZipFile(zf.getFile().getPath(), stwa.zipFileNameEncoding,
                        stwa.gp.settingDebugLevel > 1);
                bzf.removeItem(remove_list);
                bzf.close();
                // BufferedZipFile.close does not check replacement. Reopen once
                // and verify the requested removals before retiring records.
                if (!zf.getFile().isFile()) throw new IOException();
                try (ZipFile check = new ZipFile(zf.getFile())) {
                    check.setCharset(zf.getCharset());
                    java.util.Set<String> remaining = new java.util.HashSet<>();
                    for (FileHeader header : check.getFileHeaders()) remaining.add(header.getFileName());
                    for (FileHeader header : remove_list) {
                        if (remaining.contains(header.getFileName())) throw new IOException();
                    }
                }
                Runnable forget = () -> {
                    for (FileHeader header : remove_list) {
                        String name = header.getFileName();
                        if (!header.isDirectory() && FileLastModifiedTime.matchesSlot(stwa.currLastModifiedList,
                                stwa.newLastModifiedList, name, entryTime(name, header))) {
                            SyncThread.forgetDeletedFile(stwa, name);
                        }
                    }
                };
                if (batch == null) forget.run();
                else batch.afterPublication(forget);
                stwa.zipFileCopyBackRequired = true;
            }
        } catch (ZipException e) {
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "",
                    CommonUtilities.getExecutedMethodName() + " master=" + from_path + ", target=" + zf.getFile().getPath());
            String message = DiagnosticPrivacy.failure(e);
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "", message);
            SyncThread.printStackTraceElement(stwa, e.getStackTrace());
            stwa.gp.syncThreadCtrl.setThreadMessage(message);
            return SyncTaskItem.SYNC_STATUS_ERROR;
        } catch (Exception e) {
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "",
                    CommonUtilities.getExecutedMethodName() + " master=" + from_path + ", target=" + zf.getFile().getPath());
            String message = DiagnosticPrivacy.failure(e);
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "", message);
            SyncThread.printStackTraceElement(stwa, e.getStackTrace());
            stwa.gp.syncThreadCtrl.setThreadMessage(message);
            return SyncTaskItem.SYNC_STATUS_ERROR;
        }
        return sync_result;
    }

    static ZipParameters entryParameters(ZipParameters defaults, String entry) {
        ZipParameters params = new ZipParameters(defaults);
        // Zip4j 2.11 prepends the source directory to fileNameInZip
        // when looking up the entry to replace, but writes the explicit
        // name verbatim. The entry is already relative to the ZIP root.
        params.setDefaultFolderPath(null);
        params.setFileNameInZip(entry);
        return params;
    }

    private static int copyFileInternalToInternalZip(SyncThreadWorkArea stwa, SyncTaskItem sti, File mf,
                                                     String to_name, ZipFile zf, ZipParameters zp, boolean move) {
        int sync_result = SyncTaskItem.SYNC_STATUS_SUCCESS;
        String dest_path = to_name.substring(to_name.lastIndexOf('/') + 1);
        String from_dir = mf.getParent(), to_dir = zf.getFile().getPath();
        long read_begin_time = System.currentTimeMillis();
        long file_read_bytes = mf.length();
        if (sti.isSyncTestMode()) return SyncTaskItem.SYNC_STATUS_SUCCESS;
        try {
            ZipParameters n_zp = entryParameters(zp, to_name);
            if (stwa.gp.settingNoCompressFileType.length() > 0) {
                String[] no_comp_array = stwa.gp.settingNoCompressFileType.split(";");
                if (no_comp_array != null && no_comp_array.length > 0) {
                    for (String no_comp_type : no_comp_array) {
                        if (mf.getName().toLowerCase().endsWith("." + no_comp_type)) {
                            n_zp.setCompressionMethod(CompressionMethod.STORE);
                            break;
                        }
                    }
                }
            }

            zf.setRunInThread(true);
            zf.addFile(mf, n_zp);

            while (zf.getProgressMonitor().getState() == ProgressMonitor.State.BUSY) {
                if (!stwa.gp.syncThreadCtrl.isEnabled()) {
                    zf.getProgressMonitor().setCancelAllTasks(true);
                    while (zf.getProgressMonitor().getState() == ProgressMonitor.State.BUSY) {
                        SystemClock.sleep(100);
                    }
                    break;
                } else {
                    SyncThread.showProgressMsg(stwa, sti.getSyncTaskName(), dest_path + " " +
                            String.format(stwa.msgs_mirror_task_file_copying, zf.getProgressMonitor().getPercentDone()));
                    SystemClock.sleep(100);
                }
            }
            zf.setRunInThread(false);

            if (!stwa.gp.syncThreadCtrl.isEnabled()) return SyncTaskItem.SYNC_STATUS_CANCEL;
            if (zf.getProgressMonitor().getResult() != ProgressMonitor.Result.SUCCESS) {
                Throwable e = zf.getProgressMonitor().getException();
                if (e == null) throw new ZipException(to_name);
                SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "",
                        CommonUtilities.getExecutedMethodName() + " master=" + from_dir + ", target=" + to_dir);
                String message = DiagnosticPrivacy.failure(e);
                SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "", message);
                SyncThread.printStackTraceElement(stwa, e.getStackTrace());
                stwa.gp.syncThreadCtrl.setThreadMessage(message);
                return SyncTaskItem.SYNC_STATUS_ERROR;
            }
            if (stwa.gp.syncThreadCtrl.isEnabled()) {
                long file_read_time = System.currentTimeMillis() - read_begin_time;
                if (stwa.gp.settingDebugLevel >= 1)
                    stwa.util.addDebugMsg(1, "I", to_dir + "/" + dest_path + " " + file_read_bytes + " bytes transfered in ",
                            file_read_time + " mili seconds at " +
                                    SyncThread.calTransferRate(file_read_bytes, file_read_time));
                stwa.zipFileCopyBackRequired = true;
                if (!move) {
                    stwa.totalTransferByte += file_read_bytes;
                    stwa.totalTransferTime += file_read_time;
                }
            } else {
                return SyncTaskItem.SYNC_STATUS_CANCEL;
            }
        } catch (ZipException e) {
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "",
                    CommonUtilities.getExecutedMethodName() + " master=" + from_dir + ", target=" + to_dir);
            String message = DiagnosticPrivacy.failure(e);
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "", message);
            SyncThread.printStackTraceElement(stwa, e.getStackTrace());
            stwa.gp.syncThreadCtrl.setThreadMessage(message);
            return SyncTaskItem.SYNC_STATUS_ERROR;
        }
        // (CloneNotSupportedException arm retired with 1.x ZipParameters.clone();
        //  the 2.x copy ctor cannot throw it)

        return sync_result;
    }

    // phase34d: the ZIP ConflictFileAdapter — probes the LIVE zip via
    // zf.getFileHeader (stwa.zipFileList is stale mid-task: placements
    // added since the task started are invisible to it), tracked-ness
    // via the task's FileLastModifiedTime bookkeeping keyed on the ZIP
    // ENTRY name. Paths arrive in the resolver's candidate namespace
    // (a leading "/" marks a root-level folder, "" never occurs), the
    // one-line normalisation below strips it for entry lookups so the
    // FLMT seed keys and the probe keys can never diverge.

    /** Normalise a resolver candidate path to the zip ENTRY name.
     *  phase36: widened package-private -> public when the engine cluster
     *  moved to com.sentaroh.smbsync2.sync — the phase34d JVM oracle
     *  (SyncConflictPolicyResolverTest) still pins it from the root
     *  package. Surface widening only; behaviour unchanged. */
    public static String zipEntryName(String path) {
        return path.startsWith("/") ? path.substring(1) : path;
    }

    static final public SyncThread.ConflictFileAdapter newZipAdapter(SyncThreadWorkArea stwa, SyncTaskItem sti, ZipFile zf) {
        return new SyncThread.ConflictFileAdapter() {
            @Override
            public TransferCommit.Stamp probe(String path) throws Exception {
                FileHeader fh = zf.getFileHeader(key(path));
                if (fh == null) return null;
                return new TransferCommit.Stamp(fh.getUncompressedSize(), entryTime(key(path), fh));
            }

            @Override
            public String key(String path) { return zipEntryName(path); }
        };
    }

    private static void remember(SyncThreadWorkArea w, String entry, long modified, long sourceTime) {
        SyncThread.addLastModifiedItem(w, w.currLastModifiedList, w.newLastModifiedList, entry, modified, sourceTime);
        w.localFileLastModListModified = true;
    }

    // Only the exact destination header supplies the recorded time.
    // Neither a case neighbour nor the source timestamp can authorize reuse.
    static long entryTime(String entry, FileHeader header) {
        if (header == null || !entry.equals(header.getFileName())) return 0;
        return ZipUtil.dosToJavaTme((int) header.getLastModifiedTime());
    }
}
