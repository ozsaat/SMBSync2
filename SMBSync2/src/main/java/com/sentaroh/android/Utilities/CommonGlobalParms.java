package com.sentaroh.android.Utilities;

import java.io.PrintWriter;

/**
 * Clean-room port of the Utilities-1.0.19 aar's CommonGlobalParms
 * (bytecode-recovered semantics, phase17 Stage A' leaf): the log
 * plumbing base class GlobalParameters extends. Same FQCN, same
 * accessors, same defaults (frozen by CommonGlobalParmsTest):
 * debug 0, log/logcat ON, limit Integer.MIN_VALUE, max files 10,
 * intents RESET/DELETE/FLUSH/ROTATE/SEND/CLOSE. setLogDirName keeps
 * the upstream single-trailing-slash trim.
 */
public class CommonGlobalParms {
    private int debug_level = 0;
    private boolean log_enabled = true;
    private boolean logcat_enabled = true;
    private String log_dir_name = "";
    private String log_file_name = "";
    public PrintWriter logWriter = null;
    private int log_limit_size = Integer.MIN_VALUE;
    private int log_max_file_count = 10;
    private String log_auth_id = "";
    private String appl_tag = "";
    private String log_reset = "RESET";
    private String log_delete = "DELETE";
    private String log_flush = "FLUSH";
    private String log_rotate = "ROTATE";
    private String log_send = "SEND";
    private String log_close = "CLOSE";

    public void setDebugLevel(int level) {
        this.debug_level = level;
    }

    public int getDebugLevel() {
        return this.debug_level;
    }

    public void setLogLimitSize(int size) {
        this.log_limit_size = size;
    }

    public int getLogLimitSize() {
        return this.log_limit_size;
    }

    public void setLogMaxFileCount(int size) {
        this.log_max_file_count = size;
    }

    public int getLogMaxFileCount() {
        return this.log_max_file_count;
    }

    public void setLogEnabled(boolean p) {
        this.log_enabled = p;
    }

    public boolean isLogEnabled() {
        return this.log_enabled;
    }

    public void setLogcatEnabled(boolean p) {
        this.logcat_enabled = p;
    }

    public boolean isLogcatEnabled() {
        return this.logcat_enabled;
    }

    public void setLogDirName(String p) {
        this.log_dir_name = p.endsWith("/") ? p.substring(0, p.length() - 1) : p;
    }

    public String getLogDirName() {
        return this.log_dir_name;
    }

    public void setLogFileName(String p) {
        this.log_file_name = p;
    }

    public String getLogFileName() {
        return this.log_file_name;
    }

    public void setLogFileProviderAuth(String auth_id) {
        this.log_auth_id = auth_id;
    }

    public String getLogFileProviderAuth() {
        return this.log_auth_id;
    }

    public void setApplicationTag(String p) {
        this.appl_tag = p;
    }

    public String getApplicationTag() {
        return this.appl_tag;
    }

    public String getLogIntentReset() {
        return this.log_reset;
    }

    public String getLogIntentDelete() {
        return this.log_delete;
    }

    public String getLogIntentSend() {
        return this.log_send;
    }

    public String getLogIntentFlush() {
        return this.log_flush;
    }

    public String getLogIntentRotate() {
        return this.log_rotate;
    }

    public String getLogIntentClose() {
        return this.log_close;
    }
}
