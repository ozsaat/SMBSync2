package com.sentaroh.android.Utilities.LogUtil;

import android.content.Context;
import android.util.Log;

import com.sentaroh.android.Utilities.CommonGlobalParms;
import com.sentaroh.android.Utilities.MiscUtil;
import com.sentaroh.android.Utilities.StringUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class CommonLogUtil {
    private Context mContext = null;
    private CommonGlobalParms mGp = null;
    private String mLogIdent = "";

    public CommonLogUtil(Context c, String li, CommonGlobalParms gp) {
        this.mContext = c;
        this.setLogId(li);
        this.mGp = gp;
    }

    public final void setLogId(String li) {
        this.mLogIdent = (li + "                 ").substring(0, 16) + " ";
    }

    public final String getLogId() {
        return this.mLogIdent;
    }

    public final void closeLog() {
        CommonLogUtil.closeLog(this.mContext, this.mGp);
    }

    public static final void closeLog(Context c, CommonGlobalParms mGp) {
        CommonLogWriter.enqueue(mGp, c, mGp.getLogIntentClose(), "", true);
    }

    public final void resetLogReceiver() {
        CommonLogUtil.resetLogReceiver(this.mContext, this.mGp);
    }

    public static final void resetLogReceiver(Context c, CommonGlobalParms mGp) {
        CommonLogWriter.enqueue(mGp, c, mGp.getLogIntentReset(), "", true);
    }

    public final void flushLog() {
        CommonLogUtil.flushLog(this.mContext, this.mGp);
    }

    public static final void flushLog(Context c, CommonGlobalParms mGp) {
        CommonLogWriter.enqueue(mGp, c, mGp.getLogIntentFlush(), "", true);
    }

    public final void rotateLogFile() {
        CommonLogUtil.rotateLogFile(this.mContext, this.mGp);
    }

    public static final void rotateLogFile(Context c, CommonGlobalParms mGp) {
        CommonLogWriter.enqueue(mGp, c, mGp.getLogIntentRotate(), "", true);
    }

    public final void deleteLogFile() {
        CommonLogUtil.deleteLogFile(this.mContext, this.mGp);
    }

    public static final void deleteLogFile(Context c, CommonGlobalParms mGp) {
        CommonLogWriter.enqueue(mGp, c, mGp.getLogIntentDelete(), "", true);
    }

    public final void addLogMsg(String cat, String... msg) {
        if (this.mGp.getDebugLevel() > 0 || this.mGp.isLogEnabled() || cat.equals("E")) {
            CommonLogUtil.addLogMsg(this.mGp, this.mContext, this.mLogIdent, cat, msg);
        }
    }

    public final void addDebugMsg(int lvl, String cat, String... msg) {
        if (this.mGp.getDebugLevel() >= lvl) {
            CommonLogUtil.addDebugMsg(this.mGp, this.mContext, this.mLogIdent, lvl, cat, msg);
        }
    }

    public final String buildLogCatMsg(String log_id, String cat, String... msg) {
        StringBuilder log_msg = new StringBuilder(512);
        for (int i = 0; i < msg.length; ++i) {
            log_msg.append(msg[i]);
        }
        return cat + " " + log_id + log_msg.toString();
    }

    public final String buildPrintLogMsg(String cat, String... msg) {
        return this.buildPrintLogMsg(this.mLogIdent, cat, msg);
    }

    public final String buildPrintLogMsg(String log_id, String cat, String... msg) {
        StringBuilder log_msg = new StringBuilder(512);
        for (int i = 0; i < msg.length; ++i) {
            log_msg.append(msg[i]);
        }
        StringBuilder print_msg = new StringBuilder(512);
        print_msg.append("M ").append(cat).append(" ").append(
                StringUtil.convDateTimeTo_YearMonthDayHourMinSecMili(System.currentTimeMillis()))
                .append(" ").append(log_id).append(log_msg.toString());
        return print_msg.toString();
    }

    private static final void addLogMsg(CommonGlobalParms gp, Context context, String log_id, String cat, String... msg) {
        StringBuilder log_msg = new StringBuilder(512);
        for (int i = 0; i < msg.length; ++i) {
            log_msg.append(msg[i]);
        }
        if (gp.isLogEnabled()) {
            StringBuilder print_msg = new StringBuilder(512);
            print_msg.append("M ").append(cat).append(" ").append(
                    StringUtil.convDateTimeTo_YearMonthDayHourMinSecMili(System.currentTimeMillis()))
                    .append(" ").append(log_id).append(log_msg.toString());
            CommonLogWriter.enqueue(gp, context, gp.getLogIntentSend(), print_msg.toString(), false);
        }
        if (gp.isLogcatEnabled()) {
            Log.v(gp.getApplicationTag(), cat + " " + log_id + log_msg.toString());
        }
    }

    private static final void addDebugMsg(CommonGlobalParms gp, Context context, String log_id, int lvl, String cat, String... msg) {
        StringBuilder print_msg = new StringBuilder(512);
        print_msg.append("D ");
        print_msg.append(cat);
        StringBuilder log_msg = new StringBuilder(512);
        for (int i = 0; i < msg.length; ++i) {
            log_msg.append(msg[i]);
        }
        if (gp.isLogEnabled()) {
            print_msg.append(" ").append(
                    StringUtil.convDateTimeTo_YearMonthDayHourMinSecMili(System.currentTimeMillis()))
                    .append(" ").append(log_id).append(log_msg.toString());
            CommonLogWriter.enqueue(gp, context, gp.getLogIntentSend(), print_msg.toString(), false);
        }
        if (gp.isLogcatEnabled()) {
            Log.v(gp.getApplicationTag(), cat + " " + log_id + log_msg.toString());
        }
    }

    public final boolean isLogFileExists() {
        boolean result = false;
        result = CommonLogUtil.isLogFileExists(this.mGp);
        if (this.mGp.getDebugLevel() >= 3) {
            this.addDebugMsg(3, "I", "Log file exists=" + result);
        }
        return result;
    }

    public static final boolean isLogFileExists(CommonGlobalParms cgp) {
        boolean result = false;
        File lf = new File(CommonLogUtil.getLogFilePath(cgp));
        result = lf.exists();
        return result;
    }

    public final String getLogFilePath() {
        return CommonLogUtil.getLogFilePath(this.mGp);
    }

    public static final String getLogFilePath(CommonGlobalParms cgp) {
        return cgp.getLogDirName() + "/" + cgp.getLogFileName() + ".txt";
    }

    public static final ArrayList<CommonLogFileListItem> createLogFileList(CommonGlobalParms gp) {
        ArrayList<CommonLogFileListItem> lfm_fl = new ArrayList<CommonLogFileListItem>();
        File lf = new File(gp.getLogDirName());
        File[] file_list = lf.listFiles();
        if (file_list != null) {
            for (int i = 0; i < file_list.length; ++i) {
                if (!file_list[i].getName().startsWith(gp.getLogFileName())
                        || !file_list[i].getName().startsWith(gp.getLogFileName() + "_20")) continue;
                CommonLogFileListItem t = new CommonLogFileListItem();
                t.log_file_name = file_list[i].getName();
                t.log_file_path = file_list[i].getPath();
                t.log_file_size = MiscUtil.convertFileSize(file_list[i].length());
                t.log_file_last_modified = file_list[i].lastModified();
                String lm_date = StringUtil.convDateTimeTo_YearMonthDayHourMinSec(file_list[i].lastModified());
                t.log_file_last_modified_date = lm_date.substring(0, 10);
                t.log_file_last_modified_time = lm_date.substring(11);
                lfm_fl.add(t);
            }
            Collections.sort(lfm_fl, new Comparator<CommonLogFileListItem>() {

                @Override
                public int compare(CommonLogFileListItem arg0, CommonLogFileListItem arg1) {
                    int result = 0;
                    long comp = arg1.log_file_last_modified - arg0.log_file_last_modified;
                    if (comp == 0L) {
                        result = 0;
                    } else if (comp < 0L) {
                        result = -1;
                    } else if (comp > 0L) {
                        result = 1;
                    }
                    return result;
                }
            });
        }
        if (lfm_fl.size() == 0) {
            CommonLogFileListItem t = new CommonLogFileListItem();
            lfm_fl.add(t);
        }
        return lfm_fl;
    }
}
