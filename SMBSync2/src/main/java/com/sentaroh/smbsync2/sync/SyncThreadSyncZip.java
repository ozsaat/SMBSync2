package com.sentaroh.smbsync2.sync;

import com.sentaroh.android.SMBSync2.CommonUtilities;
import com.sentaroh.android.SMBSync2.Constants;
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

import com.sentaroh.smbsync2.sync.SyncThread.SyncThreadWorkArea;
import com.sentaroh.android.Utilities.BufferedZipFile;
import com.sentaroh.android.Utilities.SafFile;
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
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

import static com.sentaroh.android.SMBSync2.Constants.APP_SPECIFIC_DIRECTORY;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_REQUEST_COPY;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_REQUEST_DELETE_FILE;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_REQUEST_MOVE;
import static com.sentaroh.android.SMBSync2.Constants.SYNC_IO_AREA_SIZE;

public class SyncThreadSyncZip {

    static private ZipFile setZipEnvironment(SyncThreadWorkArea stwa, SyncTaskItem sti,
                                             String from_path, String dest_path, ZipParameters zp) {
        File lf = new File(dest_path);
        stwa.zipFileNameEncoding = ZipUtil.DEFAULT_ZIP_FILENAME_ENCODING;
        if (lf.exists()) {
//			stwa.zipFileNameEncoding=ZipUtil.getFileNameEncoding(dest_path);
            stwa.zipFileList = ZipUtil.buildZipFileList(dest_path, ZipUtil.DEFAULT_ZIP_FILENAME_ENCODING);
            if (stwa.zipFileList.size() == 0) {
                lf.delete();
            }
        } else {
            stwa.zipFileList = new ArrayList<ZipFileListItem>();
        }

        ZipFile zf = null;
        String zip_password = null;
        try {
            zf = new ZipFile(dest_path);
            zf.setCharset(java.nio.charset.Charset.forName(ZipUtil.DEFAULT_ZIP_FILENAME_ENCODING));
//			stwa.zipFileNameEncoding=ZipUtil.getFileNameEncoding(dest_path);
            if (from_path.startsWith(stwa.gp.internalRootDirectory)) zp.setDefaultFolderPath(stwa.gp.internalRootDirectory);
            else zp.setDefaultFolderPath(stwa.gp.safMgr.getSdcardRootPath());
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

        } catch (RuntimeException e) {
            // 1.x: setFileNameCharset threw checked ZipException here
            // (unsupported charset); 2.x surfaces IllegalArgumentException
            // from setCharset — same degradation path, unchecked now.
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "",
                    CommonUtilities.getExecutedMethodName() + " master=" + from_path + ", target=" + dest_path);
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "", e.getMessage());
            SyncThread.printStackTraceElement(stwa, e.getStackTrace());
            stwa.gp.syncThreadCtrl.setThreadMessage(e.getMessage());
        }
        return zf;
    }

    private static boolean copyZipFileToWorkDirectory(SyncThreadWorkArea stwa, String from_dir, String file_path) {
        stwa.util.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered, from=" + from_dir + file_path);
        File in = new File(from_dir + file_path);
        if (!in.exists()) return true;//No iput file

        File out = new File(stwa.zipWorkFileName);
        stwa.zipFileCopyBackRequired = false;
        try {
            FileInputStream fis = new FileInputStream(in);
            FileOutputStream fos = new FileOutputStream(out);
            byte[] buff = new byte[SYNC_IO_AREA_SIZE];
            int rc = fis.read(buff);
            long read_byte=0, tot_byte=in.length();
            while (rc > 0) {
                if (!stwa.gp.syncThreadCtrl.isEnabled()) break;
                fos.write(buff, 0, rc);
                read_byte+=rc;
                SyncThread.showProgressMsg(stwa, stwa.currentSTI.getSyncTaskName(),
                        String.format(stwa.context.getString(R.string.msgs_mirror_file_zip_copy_to_work),(read_byte*100/tot_byte)));
                rc = fis.read(buff);
            }
            fis.close();
            fos.flush();
            fos.close();
            if (!stwa.gp.syncThreadCtrl.isEnabled()) out.delete();
            stwa.zipFileCopyBackRequired = false;
            return true;
        } catch (FileNotFoundException e) {
            SyncThread.showMsg(stwa, true, stwa.currentSTI.getSyncTaskName(), "I", "", "",
                    CommonUtilities.getExecutedMethodName() + " from=" + from_dir + file_path);
            SyncThread.showMsg(stwa, true, stwa.currentSTI.getSyncTaskName(), "I", "", "", e.getMessage());
            SyncThread.printStackTraceElement(stwa, e.getStackTrace());
            stwa.gp.syncThreadCtrl.setThreadMessage(e.getMessage());
            return false;
        } catch (IOException e) {
            SyncThread.showMsg(stwa, true, stwa.currentSTI.getSyncTaskName(), "I", "", "",
                    CommonUtilities.getExecutedMethodName() + " from=" + from_dir + file_path);
            SyncThread.showMsg(stwa, true, stwa.currentSTI.getSyncTaskName(), "I", "", "", e.getMessage());
            SyncThread.printStackTraceElement(stwa, e.getStackTrace());
            stwa.gp.syncThreadCtrl.setThreadMessage(e.getMessage());
            return false;
        }
    }

    private static boolean copyZipFileToDestination(SyncThreadWorkArea stwa, String to_dir, String file_path) {
        boolean result=false;
        if (Build.VERSION.SDK_INT<=29) {
            if (Build.VERSION.SDK_INT>=24) result=copyZipFileToDestinationMoveMode(stwa, to_dir, file_path);
            else result=copyZipFileToDestinationCopyMode(stwa, to_dir, file_path);
        } else {
            File work_file=new File(stwa.zipWorkFileName);
            File dest_file=new File(to_dir+file_path);
            result=work_file.renameTo(dest_file);
        }
        return result;
    }

    private static boolean copyZipFileToDestinationCopyMode(SyncThreadWorkArea stwa, String to_dir, String file_path) {
        stwa.util.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered, to=" + to_dir + file_path);
        boolean result=false;
        File in = new File(stwa.zipWorkFileName);
        if ((stwa.totalCopyCount > 0 || stwa.totalDeleteCount > 0) || stwa.zipFileCopyBackRequired) {
            SafFile out = stwa.gp.safMgr.createSdcardItem(to_dir + file_path + ".tmp", false);
            SafFile dest = stwa.gp.safMgr.createSdcardItem(to_dir + file_path, false);
            String dest_file_name = file_path.lastIndexOf("/") >= 0 ? file_path.substring(file_path.lastIndexOf("/") + 1) : file_path;
            try {
                long tot_byte=in.length();
                FileInputStream fis = new FileInputStream(in);
                OutputStream fos = stwa.context.getContentResolver().openOutputStream(out.getUri());
                byte[] buff = new byte[SYNC_IO_AREA_SIZE];
                int rc = fis.read(buff);
                long read_byte=0;
                while (rc > 0) {
                    if (!stwa.gp.syncThreadCtrl.isEnabled()) break;
                    read_byte+=rc;
                    fos.write(buff, 0, rc);
                    rc = fis.read(buff);
                    SyncThread.showProgressMsg(stwa, stwa.currentSTI.getSyncTaskName(),
                            String.format(stwa.context.getString(R.string.msgs_mirror_file_zip_copy_back_from_work),(read_byte*100/tot_byte)));
                }
                fis.close();
                fos.flush();
                fos.close();
                if (stwa.gp.syncThreadCtrl.isEnabled()) {
                    dest.delete();
                    out.renameTo(dest_file_name);
                } else {
                    out.delete();
                }
                stwa.util.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " copy was completed");
                result=true;
            } catch (FileNotFoundException e) {
                SyncThread.showMsg(stwa, true, stwa.currentSTI.getSyncTaskName(), "I", "", "",
                        CommonUtilities.getExecutedMethodName() + " to=" + to_dir + file_path);
                SyncThread.showMsg(stwa, true, stwa.currentSTI.getSyncTaskName(), "I", "", "", e.getMessage());
                SyncThread.printStackTraceElement(stwa, e.getStackTrace());
                stwa.gp.syncThreadCtrl.setThreadMessage(e.getMessage());
            } catch (IOException e) {
                SyncThread.showMsg(stwa, true, stwa.currentSTI.getSyncTaskName(), "I", "", "",
                        CommonUtilities.getExecutedMethodName() + " to=" + to_dir + file_path);
                SyncThread.showMsg(stwa, true, stwa.currentSTI.getSyncTaskName(), "I", "", "", e.getMessage());
                SyncThread.printStackTraceElement(stwa, e.getStackTrace());
                stwa.gp.syncThreadCtrl.setThreadMessage(e.getMessage());
            }
        } else {
            stwa.util.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " copy was ignored, because file was not modififed.");
            result=true;
        }
        in.delete();
        return result;
    }

    private static boolean copyZipFileToDestinationMoveMode(SyncThreadWorkArea stwa, String to_dir, String file_path) {
        stwa.util.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered, to=" + to_dir + file_path);
        boolean result=false;
        File in = new File(stwa.zipWorkFileName);
        if ((stwa.totalCopyCount > 0 || stwa.totalDeleteCount > 0) || stwa.zipFileCopyBackRequired) {
            SafFile out  = stwa.gp.safMgr.createSdcardItem(stwa.zipWorkFileName, false);
            SafFile dest = stwa.gp.safMgr.createSdcardItem(to_dir + file_path, false);
            if (dest.exists()) dest.delete();
            boolean mv=out.moveTo(dest);
            if (!mv) {
                String emsg="SafFile moveTo() error\n"+out.getLastErrorMessage();
                SyncThread.showMsg(stwa, true, stwa.currentSTI.getSyncTaskName(), "I", "", "",
                        CommonUtilities.getExecutedMethodName() + " to=" + to_dir + file_path);
                SyncThread.showMsg(stwa, true, stwa.currentSTI.getSyncTaskName(), "I", "", "", emsg);
                stwa.gp.syncThreadCtrl.setThreadMessage(emsg);
            } else {
                result=true;
            }
        } else {
            stwa.util.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " copy was ignored, because file was not modififed.");
            result=true;
        }
        in.delete();
        return result;
    }

    static public int syncMirrorInternalToInternalZip(SyncThreadWorkArea stwa, SyncTaskItem sti, String from_path, String dest_file) {
        int sync_result = SyncTaskItem.SYNC_STATUS_ERROR;
        ZipParameters zp = new ZipParameters();
        ZipFile zf = null;
        if (sti.isTargetZipUseExternalSdcard()) {
            File lf=new File(stwa.gp.safMgr.getSdcardRootPath()+"/"+dest_file);
            File df=new File(lf.getParent());
            if (Build.VERSION.SDK_INT<=29) {
                if (!df.exists()) {
                    SafFile sf=stwa.gp.safMgr.createSdcardDirectory(df.getPath());
                }
            } else {
                if (!df.exists()) df.mkdirs();
            }
        } else {
            File lf=new File(stwa.gp.internalRootDirectory+"/"+dest_file);
            File df=new File(lf.getParent());
            if (!df.exists()) {
                df.mkdirs();
            }
        }
        if (sti.isTargetZipUseExternalSdcard()) {
            File lf=new File(stwa.gp.safMgr.getSdcardRootPath()+"/"+APP_SPECIFIC_DIRECTORY+"/cache");
            lf.mkdirs();
            stwa.zipWorkFileName=stwa.gp.safMgr.getSdcardRootPath()+"/"+APP_SPECIFIC_DIRECTORY+"/cache"+dest_file;
            if (Build.VERSION.SDK_INT<=29) {
                if (!copyZipFileToWorkDirectory(stwa, stwa.gp.safMgr.getSdcardRootPath(), dest_file)) return SyncTaskItem.SYNC_STATUS_ERROR;
                zf = setZipEnvironment(stwa, sti, from_path, stwa.zipWorkFileName, zp);
            } else {
                zf = setZipEnvironment(stwa, sti, from_path, stwa.gp.safMgr.getSdcardRootPath() + dest_file, zp);
            }
        } else {
            zf = setZipEnvironment(stwa, sti, from_path, stwa.gp.internalRootDirectory + dest_file, zp);
        }
        if (stwa.gp.syncThreadCtrl.isEnabled() && zf != null) {
            File mf = new File(from_path);
            sync_result = moveCopyInternalToInternalZip(stwa, sti, false, from_path, from_path, mf, zf, zp);
            if (sync_result == SyncTaskItem.SYNC_STATUS_SUCCESS) {
                sync_result = syncDeleteInternalToInternalZip(stwa, sti, from_path, zf, zp);
                if (sync_result == SyncTaskItem.SYNC_STATUS_SUCCESS) {
                    if (sti.isTargetZipUseExternalSdcard()) {
                        if (Build.VERSION.SDK_INT<=29) {
                            if (!copyZipFileToDestination(stwa, stwa.gp.safMgr.getSdcardRootPath(), dest_file)) return SyncTaskItem.SYNC_STATUS_ERROR;
                        }
                    }
                }
            }

        }
        return sync_result;
    }

    static private boolean isSplitArchiveFile(SyncThreadWorkArea stwa, SyncTaskItem sti, ZipFile zf) {
        try {
            if (zf.isSplitArchive()) {
                return true;
            }
        } catch (ZipException e) {
            e.printStackTrace();
        }
        return false;
    }

    static public int syncCopyInternalToInternalZip(SyncThreadWorkArea stwa, SyncTaskItem sti, String from_path, String dest_file) {
        int sync_result = SyncTaskItem.SYNC_STATUS_ERROR;
        ZipParameters zp = new ZipParameters();
        ZipFile zf = null;
        if (sti.isTargetZipUseExternalSdcard()) {
            File lf=new File(stwa.gp.safMgr.getSdcardRootPath()+"/"+dest_file);
            File df=new File(lf.getParent());
            if (!df.exists()) {
                if (Build.VERSION.SDK_INT<=29) {
                    SafFile sf=stwa.gp.safMgr.createSdcardDirectory(df.getPath());
                } else {
                    if (!df.exists()) df.mkdirs();
                }
            }
        } else {
            File lf=new File(stwa.gp.internalRootDirectory+"/"+dest_file);
            File df=new File(lf.getParent());
            if (!df.exists()) {
                df.mkdirs();
            }
        }

        if (sti.isTargetZipUseExternalSdcard()) {
            File lf=new File(stwa.gp.safMgr.getSdcardRootPath()+"/"+APP_SPECIFIC_DIRECTORY+"/cache");
            lf.mkdirs();
            stwa.zipWorkFileName=stwa.gp.safMgr.getSdcardRootPath()+"/"+APP_SPECIFIC_DIRECTORY+"/cache/zip_work_file.zip";
            if (Build.VERSION.SDK_INT<=29) {
                if (!copyZipFileToWorkDirectory(stwa, stwa.gp.safMgr.getSdcardRootPath(), dest_file)) return SyncTaskItem.SYNC_STATUS_ERROR;
                zf = setZipEnvironment(stwa, sti, from_path, stwa.zipWorkFileName, zp);
            } else {
                zf = setZipEnvironment(stwa, sti, from_path, stwa.gp.safMgr.getSdcardRootPath() + dest_file, zp);
            }
        } else {
            zf = setZipEnvironment(stwa, sti, from_path, stwa.gp.internalRootDirectory + dest_file, zp);
        }

        if (isSplitArchiveFile(stwa, sti, zf)) {
            SyncThread.showMsg(stwa, false, sti.getSyncTaskName(), "I", from_path, zf.getFile().getName(),
                    "", stwa.context.getString(R.string.msgs_mirror_file_zip_split_archive_can_not_be_used));
            return SyncTaskItem.SYNC_STATUS_ERROR;
        }

        if (stwa.gp.syncThreadCtrl.isEnabled() && zf != null) {
            File mf = new File(from_path);
            sync_result = moveCopyInternalToInternalZip(stwa, sti, false, from_path, from_path, mf, zf, zp);
            if (sync_result == SyncTaskItem.SYNC_STATUS_SUCCESS) {
                if (sti.isTargetZipUseExternalSdcard() && Build.VERSION.SDK_INT<=29) {
                    if (!copyZipFileToDestination(stwa, stwa.gp.safMgr.getSdcardRootPath(), dest_file)) return SyncTaskItem.SYNC_STATUS_ERROR;
                }
            }
        }
        return sync_result;
    }

    static public int syncMoveInternalToInternalZip(SyncThreadWorkArea stwa, SyncTaskItem sti,
                                                    String from_path, String dest_file) {
        int sync_result = SyncTaskItem.SYNC_STATUS_ERROR;
        ZipParameters zp = new ZipParameters();
        ZipFile zf = null;
        if (sti.isTargetZipUseExternalSdcard()) {
            File lf=new File(stwa.gp.safMgr.getSdcardRootPath()+"/"+dest_file);
            File df=new File(lf.getParent());
            if (Build.VERSION.SDK_INT<=29) {
                if (!df.exists()) {
                    SafFile sf=stwa.gp.safMgr.createSdcardDirectory(df.getPath());
                }
            } else {
                if (!df.exists()) df.mkdirs();
            }
        } else {
            File lf=new File(stwa.gp.internalRootDirectory+"/"+dest_file);
            File df=new File(lf.getParent());
            if (!df.exists()) {
                df.mkdirs();
            }
        }

        if (sti.isTargetZipUseExternalSdcard()) {
            File lf=new File(stwa.gp.safMgr.getSdcardRootPath()+"/"+APP_SPECIFIC_DIRECTORY+"/cache");
            lf.mkdirs();
            stwa.zipWorkFileName=stwa.gp.safMgr.getSdcardRootPath()+"/"+APP_SPECIFIC_DIRECTORY+"/cache/zip_work_file.zip";
            if (Build.VERSION.SDK_INT<=29) {
                if (!copyZipFileToWorkDirectory(stwa, stwa.gp.safMgr.getSdcardRootPath(), dest_file)) return SyncTaskItem.SYNC_STATUS_ERROR;
                zf = setZipEnvironment(stwa, sti, from_path, stwa.zipWorkFileName, zp);
            } else {
                zf = setZipEnvironment(stwa, sti, from_path, stwa.gp.safMgr.getSdcardRootPath() + dest_file, zp);
            }
        } else {
            zf = setZipEnvironment(stwa, sti, from_path, stwa.gp.internalRootDirectory + dest_file, zp);
        }
        if (stwa.gp.syncThreadCtrl.isEnabled() && zf != null) {
            File mf = new File(from_path);
            sync_result = moveCopyInternalToInternalZip(stwa, sti, true, from_path, from_path, mf, zf, zp);
            if (sync_result == SyncTaskItem.SYNC_STATUS_SUCCESS) {
                if (sti.isTargetZipUseExternalSdcard() && Build.VERSION.SDK_INT<=29) {
                    if (!copyZipFileToDestination(stwa, stwa.gp.safMgr.getSdcardRootPath(), dest_file)) return SyncTaskItem.SYNC_STATUS_ERROR;
                }
            }
        }
        return sync_result;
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

    static private boolean createDirectoryToZip(SyncThreadWorkArea stwa, SyncTaskItem sti, String to_dir, ZipFile zf, ZipParameters zp) {
        boolean result = false;
        if (!sti.isSyncTestMode()) {
            File mf = new File(to_dir);
            if (zp.getDefaultFolderPath().equals(to_dir)) {
                stwa.util.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " directory not created, Directory=" + to_dir +
                        ", Base=" + zp.getDefaultFolderPath());
            } else {
                try {
                    FileHeader fh = null;
                    boolean error = false;
                    String zip_dir_name = to_dir.replace(zp.getDefaultFolderPath() + "/", "");
                    try {
                        fh = zf.getFileHeader(zip_dir_name + "/");
                    } catch (ZipException e) {
						e.printStackTrace();
                        error = true;
                    }

                    if (!error) {
                        if (fh == null) {
                            zf.addFile(mf, zp);
                            stwa.zipFileCopyBackRequired = true;
                            stwa.util.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " directory created, dir=" + to_dir);
                        } else {
                            stwa.util.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " directory was already exist, dir=" + to_dir);
                        }
                    } else {
                        zf.getFile().delete();
                        zf.addFile(mf, zp);
                        stwa.util.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " directory created, dir=" + to_dir);
                    }
                    result=true;
                } catch (ZipException e) {
                    SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "",
                            CommonUtilities.getExecutedMethodName() + " directory=" + to_dir + ", Zip=" + zf.getFile().getPath());
                    SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "", e.getMessage());
                    SyncThread.printStackTraceElement(stwa, e.getStackTrace());
                    stwa.gp.syncThreadCtrl.setThreadMessage(e.getMessage());
                    result=false;
                }
            }
        } else {
            result = true;
        }
        return result;
    }

    static private int moveCopyInternalToInternalZip(SyncThreadWorkArea stwa, SyncTaskItem sti, boolean move_file,
                                                     String from_base, String from_path, File mf, ZipFile zf, ZipParameters zp) {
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
                            File[] children = mf.listFiles();
                            if (children != null) {
                                for (File element : children) {
                                    if (sync_result == SyncTaskItem.SYNC_STATUS_SUCCESS) {
                                        if (!element.getName().equals(".android_secure")) {
                                            if (element.isFile()) {
                                                sync_result = moveCopyInternalToInternalZip(stwa, sti, move_file, from_base, from_path + "/" + element.getName(),
                                                        element, zf, zp);
                                            } else {
                                                if (sti.isSyncOptionSyncSubDirectory()) {
                                                    sync_result = moveCopyInternalToInternalZip(stwa, sti, move_file, from_base, from_path + "/" + element.getName(),
                                                            element, zf, zp);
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
                                stwa.util.addDebugMsg(1, "I", "Directory was null, dir=" + mf.getPath());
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
                        boolean tf_exists = false;
                        try {
                            FileHeader fh = zf.getFileHeader(t_from_path.substring(1));
                            tf_exists = fh == null ? false : true;
                        } catch (ZipException e) {
							e.printStackTrace();
                        }
                        // phase34d: LIVE collision probe in the ZIP ENTRY
                        // namespace (= from_path relative to the internal
                        // root — the same key isFileChanged/zipFileList
                        // address; the stock tf_exists probe above keys a
                        // different, upstream-vintage namespace and is
                        // deliberately left as-is).
                        String conflict_entry = from_path.replace(stwa.gp.internalRootDirectory + "/", "");
                        boolean conflict_exists = false;
                        long conflict_length = 0L, conflict_lastmod = 0L;
                        try {
                            FileHeader cfh = zf.getFileHeader(conflict_entry);
                            if (cfh != null) {
                                conflict_exists = true;
                                conflict_length = cfh.getUncompressedSize();
                                conflict_lastmod = ZipUtil.dosToJavaTme((int) cfh.getLastModifiedTime());
                            }
                        } catch (ZipException e) {
                            e.printStackTrace();
                        }
                        if (tf_exists && !sti.isSyncOverrideCopyMoveFile()) {
                            //Ignore override the file
                            if (move_file)
                                stwa.util.addLogMsg("W", from_path, stwa.context.getString(R.string.msgs_mirror_ignore_override_move_file));
                            else
                                stwa.util.addLogMsg("W", from_path, stwa.context.getString(R.string.msgs_mirror_ignore_override_copy_file));
                        } else {
                            if (move_file) {
                                if (SyncThread.sendConfirmRequest(stwa, sti, SMBSYNC2_CONFIRM_REQUEST_MOVE, t_from_path)) {
                                    if (isFileChanged(stwa, sti, from_path.replace(stwa.gp.internalRootDirectory + "/", ""), mf, stwa.ALL_COPY)) {
                                        // phase34d: conflict gate (MOVE variant, ZIP target) —
                                        // dest paths are ZIP ENTRY paths (the conflict_entry
                                        // namespace above); the adapter probes zf live and
                                        // keys the task's FLMT bookkeeping by entry name.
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
                                        sync_result = copyFileInternalToInternalZip(stwa, sti, from_path.replace("/" + mf.getName(), ""),
                                                mf, t_from_path, conflict_dest_name, zf, zp);
                                        if (sync_result == SyncTaskItem.SYNC_STATUS_SUCCESS) {
                                            if (!conflict_renamed_entry.equals("")) {
                                                // phase34d: KEPT-BOTH seeding (ZIP) — FLMT keyed on
                                                // the zip ENTRY name; addLastModifiedItem records it
                                                // referenced so it survives the save of THIS run.
                                                // Quiet-run caveat (inherited FLMT lifecycle, same
                                                // for the SMB/SAF arms): loaded entries are
                                                // unreferenced and the next save prunes keys whose
                                                // File.exists() is false — a run that neither
                                                // re-probes nor re-seeds the slot loses it, and a
                                                // LATER master change can then fork " (2)". The
                                                // device ledger witnesses the primary back-to-back
                                                // no-churn arc; recorded in the 34d commit body.
                                                // phase34-review (R1): the MIRROR-sweep kept-both
                                                // guard consumes this SAME seed as its tracked-
                                                // ness evidence — after a pruning save the sweep
                                                // would delete the kept slot while its master
                                                // lives. Every guard HIT re-references the entry
                                                // in place (SyncThread.keptBothSlotBaseName →
                                                // FileLastModifiedTime.referenceLastModifiedItem),
                                                // so a visited slot never decays; see that kdoc
                                                // for the honest residual (a SAVING copy-mode run
                                                // between two quiet ones can still prune an
                                                // unvisited slot).
                                                SyncThread.addLastModifiedItem(stwa, stwa.currLastModifiedList, stwa.newLastModifiedList,
                                                        conflict_renamed_entry,
                                                        zipEntryLastModified(zf, conflict_renamed_entry, mf.lastModified()), mf.lastModified());
                                                stwa.localFileLastModListModified = true;
                                            }
                                            stwa.totalCopyCount++;
                                            SyncThread.deleteInternalStorageItem(stwa, false, sti, from_path);
                                            SyncThread.showMsg(stwa, false, sti.getSyncTaskName(), "I", from_path, mf.getName(),
                                                    "", stwa.msgs_mirror_task_file_moved);
                                        }
                                    } else {
                                        SyncThread.deleteInternalStorageItem(stwa, false, sti, from_path);
                                        SyncThread.showMsg(stwa, false, sti.getSyncTaskName(), "I", from_path, mf.getName(),
                                                "", stwa.msgs_mirror_task_file_moved);
                                    }
                                } else {
                                    stwa.totalIgnoreCount++;
                                    SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", t_from_path, mf.getName(),
                                            "", stwa.context.getString(R.string.msgs_mirror_confirm_move_cancel));
                                }
                            } else {
                                if (isFileChanged(stwa, sti, from_path.replace(stwa.gp.internalRootDirectory + "/", ""), mf, stwa.ALL_COPY)) {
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
                                        sync_result = copyFileInternalToInternalZip(stwa, sti, from_path.replace("/" + mf.getName(), ""),
                                                mf, t_from_path, conflict_dest_name, zf, zp);
                                        if (sync_result == SyncTaskItem.SYNC_STATUS_SUCCESS) {
                                            String tmsg = tf_exists && conflict_dest_name.equals(mf.getName()) ? stwa.msgs_mirror_task_file_replaced : stwa.msgs_mirror_task_file_copied;
                                            SyncThread.showMsg(stwa, false, sti.getSyncTaskName(), "I", from_path, mf.getName(), "", tmsg);
                                            if (!conflict_renamed_entry.equals("")) {
                                                // phase34d: KEPT-BOTH seeding (ZIP) — see the
                                                // MOVE variant for the seed + quiet-run caveat.
                                                SyncThread.addLastModifiedItem(stwa, stwa.currLastModifiedList, stwa.newLastModifiedList,
                                                        conflict_renamed_entry,
                                                        zipEntryLastModified(zf, conflict_renamed_entry, mf.lastModified()), mf.lastModified());
                                                stwa.localFileLastModListModified = true;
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
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "",
                    CommonUtilities.getExecutedMethodName() + " From=" + from_path);
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "", e.getMessage());
            SyncThread.printStackTraceElement(stwa, e.getStackTrace());
            stwa.gp.syncThreadCtrl.setThreadMessage(e.getMessage());
            return SyncTaskItem.SYNC_STATUS_ERROR;
        }

        return sync_result;
    }

    static final private int syncDeleteInternalToInternalZip(SyncThreadWorkArea stwa, SyncTaskItem sti, String from_path,
                                                             ZipFile zf, ZipParameters zp) {
        int sync_result = 0;
        if (stwa.gp.settingDebugLevel >= 2)
            stwa.util.addDebugMsg(2, "I", CommonUtilities.getExecutedMethodName() + " master=", from_path, ", target=", zf.getFile().getPath());
        try {
            String root_dir = from_path.replace(stwa.gp.internalRootDirectory + "/", "");
            ArrayList<FileHeader> remove_list = new ArrayList<FileHeader>();
            for (ZipFileListItem zfli : stwa.zipFileList) {
                String zf_name = zfli.getPath().replace(root_dir + "/", "");//zf_name: relative file/dir path (without storage/master/ part)
                String master_path = "";
                if (root_dir.equals("")) master_path = from_path + "/" + zfli.getPath();//master_path = file/dir complete path in master (storage/master_dir/file-dir-path)
                else master_path = from_path + "/" + zfli.getPath().replace(root_dir + "/", "");
                if (!zf_name.equals(root_dir) && !zf_name.equals(root_dir + "/")) {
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
                            if (dfh.getFileName().equals(zfli.getPath() + del)) {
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
            }
        } catch (ZipException e) {
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "",
                    CommonUtilities.getExecutedMethodName() + " master=" + from_path + ", target=" + zf.getFile().getPath());
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "", e.getMessage());
            SyncThread.printStackTraceElement(stwa, e.getStackTrace());
            stwa.gp.syncThreadCtrl.setThreadMessage(e.getMessage());
            return SyncTaskItem.SYNC_STATUS_ERROR;
        } catch (Exception e) {
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "",
                    CommonUtilities.getExecutedMethodName() + " master=" + from_path + ", target=" + zf.getFile().getPath());
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "", e.getMessage());
            SyncThread.printStackTraceElement(stwa, e.getStackTrace());
            stwa.gp.syncThreadCtrl.setThreadMessage(e.getMessage());
            return SyncTaskItem.SYNC_STATUS_ERROR;
        }
        return sync_result;
    }

    static private int copyFileInternalToInternalZip(SyncThreadWorkArea stwa,
                                                     SyncTaskItem sti, String from_dir, File mf, String to_dirx, String dest_path, ZipFile zf, ZipParameters zp) throws IOException {
        int sync_result=0;
        String to_dir = from_dir.replace(stwa.gp.internalRootDirectory + "/", "");
        long read_begin_time = System.currentTimeMillis();
        long file_read_bytes = mf.length();
        if (sti.isSyncTestMode()) return SyncTaskItem.SYNC_STATUS_SUCCESS;
//		ZipModel zipModel=null;
//        FileInputStream is = new FileInputStream(mf);
//        BufferedInputStream ifs = new BufferedInputStream(is, IO_AREA_SIZE);
        try {
            String to_name = to_dir + "/" + dest_path;

            ZipParameters n_zp = new ZipParameters(zp); // 2.x copy ctor replaces 1.x clone()
            n_zp.setFileNameInZip(to_name);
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

            int rx=zf.getProgressMonitor().getState().ordinal();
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

            if (zf.getProgressMonitor().getResult()==ProgressMonitor.Result.ERROR) {//Check ZIP result
                Throwable e=zf.getProgressMonitor().getException();
                SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "",
                        CommonUtilities.getExecutedMethodName() + " master=" + from_dir + ", target=" + to_dir);
                SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "", e.getMessage());
                SyncThread.printStackTraceElement(stwa, e.getStackTrace());
                stwa.gp.syncThreadCtrl.setThreadMessage(e.getMessage());
                return SyncTaskItem.SYNC_STATUS_ERROR;
            }
            if (stwa.gp.syncThreadCtrl.isEnabled()) {
                long file_read_time = System.currentTimeMillis() - read_begin_time;
                if (stwa.gp.settingDebugLevel >= 1)
                    stwa.util.addDebugMsg(1, "I", to_dir + "/" + dest_path + " " + file_read_bytes + " bytes transfered in ",
                            file_read_time + " mili seconds at " +
                                    SyncThread.calTransferRate(file_read_bytes, file_read_time));
                stwa.totalTransferByte += file_read_bytes;
                stwa.totalTransferTime += file_read_time;
            } else {
                return SyncTaskItem.SYNC_STATUS_CANCEL;
            }
        } catch (ZipException e) {
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "",
                    CommonUtilities.getExecutedMethodName() + " master=" + from_dir + ", target=" + to_dir);
            SyncThread.showMsg(stwa, true, sti.getSyncTaskName(), "I", "", "", e.getMessage());
            SyncThread.printStackTraceElement(stwa, e.getStackTrace());
            stwa.gp.syncThreadCtrl.setThreadMessage(e.getMessage());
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
            public boolean exists(String path) throws Exception {
                FileHeader fh = zf.getFileHeader(zipEntryName(path));
                return fh != null;
            }

            @Override
            public long length(String path) throws Exception {
                FileHeader fh = zf.getFileHeader(zipEntryName(path));
                return fh == null ? 0L : fh.getUncompressedSize();
            }

            @Override
            public boolean isTracked(String path) {
                return SyncThread.isLocalFileLastModifiedFileItemExists(stwa, sti,
                        stwa.currLastModifiedList, stwa.newLastModifiedList, zipEntryName(path));
            }
        };
    }

    /** Last-modified of a FRESH zip entry (post-placement stat for the
     *  KEPT-BOTH FLMT seed); falls back to the master mtime when the
     *  probe fails — the seed's purpose is tracked-ness by path. */
    static private long zipEntryLastModified(ZipFile zf, String entry, long fallback) {
        try {
            FileHeader fh = zf.getFileHeader(entry);
            if (fh != null) return ZipUtil.dosToJavaTme((int) fh.getLastModifiedTime());
        } catch (ZipException e) {
            e.printStackTrace();
        }
        return fallback;
    }

}
