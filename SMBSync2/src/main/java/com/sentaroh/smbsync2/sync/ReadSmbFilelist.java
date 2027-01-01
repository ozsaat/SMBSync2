package com.sentaroh.smbsync2.sync;

import com.sentaroh.android.SMBSync2.CommonUtilities;
import com.sentaroh.android.SMBSync2.GlobalParameters;
import com.sentaroh.android.SMBSync2.R;
import com.sentaroh.android.SMBSync2.RemoteAuthInfo;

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

import android.content.Context;

import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.Utilities.ThreadCtrl;
import com.sentaroh.android.Utilities.TreeFilelist.TreeFilelistItem;
import com.sentaroh.jcifs.JcifsAuth;
import com.sentaroh.jcifs.JcifsException;
import com.sentaroh.jcifs.JcifsFile;

import java.lang.Thread.UncaughtExceptionHandler;
import java.net.MalformedURLException;
import java.util.ArrayList;

import jcifs.smb.SmbFile;
import jcifs.smb.SmbException;

public class ReadSmbFilelist implements Runnable {
    private ThreadCtrl getFLCtrl = null;
    private GlobalParameters mGp=null;

    private ArrayList<TreeFilelistItem> remoteFileList;
    private String remoteUrl, remoteDir, remoteHostName, remoteHostAddr, remoteHostshare, remoteHostPort;

    private NotifyEvent notifyEvent;

    private boolean readDirOnly = false;
    private boolean readSubDirCnt = true;

    private CommonUtilities mUtil = null;

//    private String mHostName = "", mHostAddr = "", mHostPort = "";

    private Context mContext = null;

    private RemoteAuthInfo mRemoteAuthInfo=null;

    private int mSmbLevel =JcifsAuth.JCIFS_FILE_SMB1;

    public ReadSmbFilelist(Context c, ThreadCtrl ac, String host_name, String host_addr, String share, String host_port,
                           String rd,
                           ArrayList<TreeFilelistItem> fl, RemoteAuthInfo rauth,
                           NotifyEvent ne, boolean dironly, boolean dc, GlobalParameters gp) {
        mContext = c;
        mUtil = new CommonUtilities(mContext, "FileList", gp, null);
        remoteFileList = fl;
        remoteHostAddr=host_addr;
        remoteHostName=host_name;
        remoteHostshare=share;
        remoteHostPort=host_port;
        remoteDir = rd;
        getFLCtrl = ac; //new ThreadCtrl();
        notifyEvent = ne;
        mGp=gp;

        mRemoteAuthInfo=rauth;

        readDirOnly = dironly;
        readSubDirCnt = dc;

        mSmbLevel = Integer.parseInt(rauth.smb_smb_protocol);

        mUtil.addDebugMsg(1, "I", "ReadSmbFilelist Hostname=" + remoteHostName + ", Hostaddr="+remoteHostAddr+", HostShare="+remoteHostshare+", Port="+remoteHostPort,
                ", Dir=" +remoteDir+", user="+DiagnosticPrivacy.user(rauth.smb_user_name)+", smb_proto="+mSmbLevel);

    }

    @Override
    public void run() {
        defaultUEH = Thread.currentThread().getUncaughtExceptionHandler();
        Thread.currentThread().setUncaughtExceptionHandler(unCaughtExceptionHandler);

        getFLCtrl.setThreadResultSuccess();
        getFLCtrl.setThreadMessage("");

        mUtil.addDebugMsg(1, "I", "ReadSmbFilelist started, readSubDirCnt=" + readSubDirCnt + ", readDirOnly=" + readDirOnly);

        String host = remoteHostName.isEmpty() ? remoteHostAddr : remoteHostName;
        LocalNetworkAddressGuard.Endpoint endpoint = null;
        try {
            endpoint = remoteHostName.isEmpty()
                    ? LocalNetworkAddressGuard.LAN.reachable(host, remoteHostPort, 139, 445)
                    : LocalNetworkAddressGuard.LAN.select(host, remoteHostPort);
            if (endpoint == null) {
                reject(remoteHostName.isEmpty() ? mContext.getString(R.string.msgs_mirror_remote_addr_not_local, host)
                        : mContext.getString(R.string.msgs_mirror_smb_name_not_found) + host);
            } else {
                remoteUrl = endpoint.url + "/";
                if (remoteDir != null) {
                    remoteUrl += remoteHostshare + (remoteDir.isEmpty() ? "/" : "");
                    readFileList();
                } else readShareList(endpoint);
            }
        } catch (java.net.ConnectException unavailable) {
            reject(remoteHostPort.isEmpty() ? mContext.getString(R.string.msgs_mirror_smb_addr_not_connected, host)
                    : mContext.getString(R.string.msgs_mirror_smb_addr_not_connected_with_port, host, remoteHostPort));
        } catch (StorageBoundary.Invalid invalid) {
            reject(mContext.getString(R.string.msgs_storage_boundary_invalid));
        }

        mUtil.addDebugMsg(1, "I", "ReadSmbFilelist ended.");
//        getFLCtrl.setDisabled();
        notifyEvent.notifyToListener(true, new Object[]{endpoint});
    }

    private void reject(String message) {
        remoteFileList.clear();
        if (getFLCtrl.isEnabled()) {
            getFLCtrl.setThreadResultError();
            getFLCtrl.setThreadMessage(message);
        } else getFLCtrl.setThreadResultCancelled();
    }

    private void readFileList() {
        remoteFileList.clear();
        JcifsAuth auth = LocalSmb.auth(mRemoteAuthInfo, mGp.settingsSmbClientResponseTimeout);
        try {
            JcifsFile remoteFile = LocalSmb.file(remoteUrl + remoteDir, auth);
            JcifsFile[] fl = StorageBoundary.children(remoteFile);

            for (int i = 0; i < fl.length; i++) {
                String fn = fl[i].getName();
                if (fn.endsWith("/")) fn = fn.substring(0, fn.length() - 1);
                if (getFLCtrl.isEnabled()) {
                    int dirct = 0;
                    String fp = fl[i].getPath();
                    if (fp.endsWith("/")) fp = fp.substring(0, fp.lastIndexOf("/"));
                    fp = fp.substring(remoteUrl.length() + 1, fp.length());
                    if (fp.lastIndexOf("/") > 0) {
                        fp = "/" + fp.substring(0, fp.lastIndexOf("/") + 1);
                    } else fp = "/";
//                    Log.v("","name="+fl[i].getPath());
                    try {
                        if (!fn.equals("System Volume Information") && fl[i].canRead()) {
                            if (readSubDirCnt) {
                                JcifsFile tdf = LocalSmb.file(fl[i].getPath(), auth);
                                JcifsFile[] tfl = null;
                                try {
                                    if (fl[i].isDirectory()) {
                                        tfl = StorageBoundary.children(tdf);
                                        if (readDirOnly) {
                                            for (int j = 0; j < tfl.length; j++) {
                                                if (tfl[j].isDirectory()) dirct++;
                                            }
                                        } else {
                                            dirct = tfl.length;
                                        }
                                    }
                                    TreeFilelistItem fi = new TreeFilelistItem(
                                            fn,
                                            "",
                                            fl[i].isDirectory(),
                                            fl[i].length(),
                                            fl[i].getLastModified(),
                                            false,
                                            fl[i].canRead(),
                                            fl[i].canWrite(),
                                            fl[i].isHidden(),
                                            fp, 0);
                                    fi.setSubDirItemCount(dirct);
                                    if (readDirOnly) {
                                        if (fi.isDir()) {
                                            remoteFileList.add(fi);
                                            mUtil.addDebugMsg(2, "I", "filelist added :" + fn + ",isDir=" +
                                                    fl[i].isDirectory() + ", canRead=" + fl[i].canRead() +
                                                    ", canWrite=" + fl[i].canWrite() + ",fp=" + fp + ", dircnt=" + dirct);
                                        } else {
                                            fi.setEnableItem(false);
                                            remoteFileList.add(fi);
                                        }
                                    } else {
                                        remoteFileList.add(fi);
                                        mUtil.addDebugMsg(2, "I", "filelist added :" + fn + ",isDir=" +
                                                fl[i].isDirectory() + ", canRead=" + fl[i].canRead() +
                                                ", canWrite=" + fl[i].canWrite() + ",fp=" + fp + ", dircnt=" + dirct);
                                    }
                                } catch (JcifsException e) {
                                }
                            }
                        } else {
                            mUtil.addDebugMsg(2, "I", "filelist ignored :" + fn + ",isDir=" +
                                    fl[i].isDirectory() + ", canRead=" + fl[i].canRead() +
                                    ", canWrite=" + fl[i].canWrite() + ",fp=" + fp + ", dircnt=" + dirct);
                            mUtil.addDebugMsg(2, "I", "filelist ignored :" + fn);
                        }

                    } catch (JcifsException e) {
                        mUtil.addDebugMsg(1, "E", DiagnosticPrivacy.failure(e));
                    }
                } else {
                    getFLCtrl.setThreadResultCancelled();
                    mUtil.addDebugMsg(1, "W", "File list creation cancelled by main task.");
                    break;
                }
            }

        } catch (JcifsException | MalformedURLException e) {
            listingFailed(e);
        }
    }

    private void listingFailed(Throwable error) {
        String message = DiagnosticPrivacy.failure(error);
        mUtil.addDebugMsg(1, "E", message);
        if (getFLCtrl.isEnabled()) {
            getFLCtrl.setThreadResultError();
            getFLCtrl.setThreadMessage(message);
            getFLCtrl.setDisabled();
        } else {
            getFLCtrl.setThreadResultCancelled();
        }
    }

    private void readShareList(LocalNetworkAddressGuard.Endpoint endpoint) {
        remoteFileList.clear();
        JcifsAuth auth = LocalSmb.auth(mRemoteAuthInfo, mGp.settingsSmbClientResponseTimeout);
        SmbFile[] fl;
        try (SmbFile server = LocalSmb.server(endpoint, auth.getSmb214Auth())) {
            fl = server.listFiles();
            if (fl != null) for (SmbFile share : fl) {
                StorageBoundary.checkedChild(server.getPath(), share.getName(), share.getPath());
            }
        } catch (SmbException | MalformedURLException e) {
            listingFailed(e);
            return;
        }

        if (fl!=null) {
            for (SmbFile item:fl) {
                String fn = item.getName().substring(0,item.getName().length()-1);
                String fp = item.getPath().substring(0,item.getPath().length()-1);
                if (getFLCtrl.isEnabled()) {
                    if (!fn.endsWith("$")) {
                        TreeFilelistItem fi = new TreeFilelistItem(
                                fn,
                                "",
                                true,//fl[i].isDirectory(),
                                0,//fl[i].length(),
                                0,//fl[i].lastModified(),
                                false,
                                true,//fl[i].canRead(),
                                false,//fl[i].canWrite(),
                                false,//fl[i].isHidden(),
                                fp, 0);
                        remoteFileList.add(fi);
                    }

                } else {
                    getFLCtrl.setThreadResultCancelled();
                    mUtil.addDebugMsg(1, "W", "File list creation cancelled by main task.");
                    break;
                }
            }
        } else {
            mUtil.addDebugMsg(1, "W", "Share name can not be found.");
        }
    }

    // Default uncaught exception handler variable
    private UncaughtExceptionHandler defaultUEH;

    // handler listener
    private Thread.UncaughtExceptionHandler unCaughtExceptionHandler =
            new Thread.UncaughtExceptionHandler() {
                @Override
                public void uncaughtException(Thread thread, Throwable ex) {
                    Thread.currentThread().setUncaughtExceptionHandler(defaultUEH);
                    listingFailed(ex);
                    notifyEvent.notifyToListener(true, null);
                    // re-throw critical exception further to the os (important)
//                defaultUEH.uncaughtException(thread, ex);
                }
            };

}