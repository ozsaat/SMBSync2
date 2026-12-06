package com.sentaroh.android.Utilities;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Environment;

/**
 * Source port of the Utilities-1.0.19 aar's LocalMountPoint (phase18
 * Stage B SAF cluster): legacy filesystem-path mount-point enumeration
 * and probes (used by the app for local-side mount discovery, path
 * rewriting, and writability checks). Recovered from the pre-strip aar
 * bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase18-census.md).
 *
 * Upstream quirks FROZEN verbatim (bytecode-verified):
 * - getLocalMountpointList2 excludes mount points whose /storage/<id>
 *   matches the 4-4 uuid regex "....-...." — the UUID-volume exclusion
 *   predates SAF (census quirk 8).
 * - isExternal2MountPioint is MISSPELLED public API (sic) — a
 *   load-bearing surface; do not rename.
 * - LocalMountPointListItem.isSynbolicLink is likewise a misspelled
 *   public field kept for descriptor parity with the pre-strip binary
 *   (its producer is the in-repo getLocalMountPointListWithLink;
 *   post-strip javap sweep: zero surviving-aar consumers).
 * - The sentinel is "/usb_unknown" here vs SafManager's
 *   "/unknown_usb" — two DIFFERENT frozen constants from the same
 *   upstream; descriptor parity pins both; do not unify.
 * - The "/sdcard"-prefixed branch of isMountPointAvailable never touches
 *   Context (JVM-null-safe — the NotifyEvent keep-param-unused
 *   precedent, pinned by LocalMountPointTest).
 */
@SuppressLint("SdCardPath")
public class LocalMountPoint {
    public static final String UNKNOWN_USB_DIRECTORY = "/usb_unknown";

    public static String[] convertFilePathToMountpointFormat(Context c, String fp) {
        ArrayList<String> ml = getLocalMountPointList(c);
        String ldir = "/";
        String lfile = "";
        String lurl = getExternalStorageDir();
        for (int i = 0; i < ml.size(); i++) {
            if (fp.startsWith(ml.get(i))) {
                lurl = ml.get(i);
                break;
            }
        }
        File lf = new File(fp);
        if (lf.isDirectory()) {
            ldir = fp.replace(lurl, "");
        } else if (fp.lastIndexOf("/") >= 0) {
            lfile = fp.substring(fp.lastIndexOf("/") + 1);
            ldir = fp.replace(lurl, "").replace("/" + lfile, "");
        } else {
            lfile = fp;
        }
        return new String[]{lurl, ldir, lfile};
    }

    public static String getUsbStorageDir() {
        String usb = UNKNOWN_USB_DIRECTORY;
        if (isMountPointReadable("/storage/usbdisk")) {
            usb = "/storage/usbdisk";
        } else if (isMountPointReadable("/Removable/USBdisk1/Drive1")) {
            usb = "/Removable/USBdisk1/Drive1";
        } else if (isMountPointReadable("/Removable/USBdisk2/Drive1")) {
            usb = "/Removable/USBdisk2/Drive1";
        } else if (isMountPointReadable("/storage/emulated/UsbDriveA")) {
            usb = "/storage/emulated/UsbDriveA";
        } else if (isMountPointReadable("/storage/emulated/UsbDriveB")) {
            usb = "/storage/emulated/UsbDriveB";
        }
        return usb;
    }

    private static boolean isMountPointReadable(String mp) {
        File lf = new File(mp);
        boolean result = false;
        result = lf.exists() && lf.canRead();
        return result;
    }

    public static String getExternalStorageDir() {
        String ext_dir = Environment.getExternalStorageDirectory().toString();
        if (ext_dir != null) {
            return ext_dir;
        }
        return "/";
    }

    public static boolean isExternalStorageAvailable() {
        String status = Environment.getExternalStorageState();
        return status.equals("mounted");
    }

    public static boolean isExternal2MountPioint(String fp) {
        boolean result = false;
        String env = System.getenv("EXTERNAL_STORAGE2");
        result = env != null ? fp.startsWith(env) : false;
        return result;
    }

    public static boolean isExternalMountPoint(Context c, String fp) {
        boolean result = false;
        if (isExternalStorageAvailable()) {
            ArrayList<String> ml = getLocalMountPointList(c);
            for (int i = 0; i < ml.size(); i++) {
                if (fp.startsWith(ml.get(i)) || isExternal2MountPioint(fp)) {
                    result = true;
                    break;
                }
            }
        } else {
            result = false;
        }
        return result;
    }

    @SuppressLint("SdCardPath")
    public static boolean isMountPointAvailable(Context c, String fp) {
        boolean result = false;
        if (fp.startsWith("/sdcard")) {
            File lf = new File("/sdcard");
            if (lf.canRead()) {
                result = true;
            }
        } else {
            ArrayList<String> ml = getLocalMountPointList(c);
            for (int i = 0; i < ml.size(); i++) {
                String t_path = fp.replace(ml.get(i), "");
                if (t_path.length() == 0) {
                    result = true;
                    continue;
                }
                if (t_path.equals(fp) || !t_path.startsWith("/")) continue;
                result = true;
            }
        }
        return result;
    }

    public static boolean isAppSpecificDirectory(Context c, String lmp, String dir) {
        String fp = "";
        if (dir.equals("")) {
            fp = lmp;
        } else {
            fp = lmp + "/" + dir;
        }
        return isAppSpecificDirectory(c, fp);
    }

    public static boolean isAppSpecificDirectory(Context c, String fp) {
        boolean result = false;
        ArrayList<String> ml = getLocalMountPointList(c);
        for (int i = 0; i < ml.size(); i++) {
            if (ml.get(i).contains("/Android/data")) {
                if (fp.startsWith(ml.get(i))) {
                    result = true;
                } else if (fp.equals(ml.get(i))) {
                    result = true;
                }
            } else {
                String nfp = ml.get(i) + "/Android/data";
                if (fp.startsWith(nfp)) {
                    result = true;
                } else if (fp.equals(nfp)) {
                    result = true;
                }
            }
            if (result) break;
        }
        return result;
    }

    public static boolean isMountPointCanWrite(String mp) {
        boolean result = false;
        File lf = new File(mp + "/isLocalMountPointWritable_temp.tmp");
        if (lf.exists()) {
            lf.delete();
        }
        try {
            result = lf.createNewFile();
            lf.delete();
        } catch (IOException e) {
        }
        return result;
    }

    public static ArrayList<String> getLocalMountpointList2(Context c) {
        ArrayList<String> ml = getLocalMountPointList(c);
        ArrayList<String> new_ml = new ArrayList<String>();
        for (int i = 0; i < ml.size(); i++) {
            if (ml.get(i).indexOf("/Android/data") >= 0 || ml.get(i).equals("/sdcard") ||
                    ml.get(i).equals("/mnt/sdcard") || ml.get(i).equals("/mnt/user") ||
                    ml.get(i).equals("/mnt/media_rw") || ml.get(i).equals("/mnt/sdcard2") ||
                    ml.get(i).equals("/storage/emulated/legacy")) continue;
            boolean exclude = false;
            String sd_id = ml.get(i).replace("/storage/", "");
            if (ml.get(i).startsWith("/storage/") && sd_id.matches("....-....")) {
                exclude = true;
            }
            if (exclude) continue;
            boolean dup = false;
            for (int j = 0; j < new_ml.size(); j++) {
                if (new_ml.get(j).equals(ml.get(i))) {
                    dup = true;
                    break;
                }
            }
            if (dup) continue;
            new_ml.add(ml.get(i));
        }
        return new_ml;
    }

    @SuppressLint("SdCardPath")
    public static ArrayList<String> getLocalMountPointList(Context c) {
        String pkg_name = c.getClass().getPackage().getName();
        String primary_esd = getExternalStorageDir();
        ArrayList<String> ml = new ArrayList<String>();
        addMountPointPrimary(primary_esd, ml);
        File lf = new File("/storage");
        File[] fl_1 = lf.listFiles();
        if (fl_1 != null) {
            for (int i = 0; i < fl_1.length; i++) {
                if (fl_1[i].getName().equals("emulated")) {
                    File tlf = new File("/storage/emulated");
                    File[] tlist = tlf.listFiles();
                    if (tlist == null) continue;
                    for (int j = 0; j < tlist.length; j++) {
                        addMountPointPrimary(tlist[j].getPath(), ml);
                    }
                    continue;
                }
                if (fl_1[i].getName().equals("sdcard0")) {
                    addMountPointPrimary(fl_1[i].getPath(), ml);
                    continue;
                }
                if (fl_1[i].getName().equals("sdcard1")) {
                    addMountPointPrimary(fl_1[i].getPath(), ml);
                    continue;
                }
                if (fl_1[i].getName().equals("remote")) continue;
                if (fl_1[i].getName().equals("uicc0")) {
                    addMountPointPrimary(fl_1[i].getPath(), ml);
                    continue;
                }
                addMountPointPrimaryAndSecondary(fl_1[i].getPath(), ml, pkg_name);
            }
        }
        File lf2 = new File("/mnt");
        fl_1 = lf2.listFiles();
        if (fl_1 != null) {
            for (int i = 0; i < fl_1.length; i++) {
                if (fl_1[i].getPath().equals("/mnt/obb") || fl_1[i].getPath().equals("/mnt/asec")) continue;
                addMountPointPrimary(fl_1[i].getPath(), ml);
            }
        }
        File lf3 = new File("/storage/remote");
        fl_1 = lf3.listFiles();
        if (fl_1 != null) {
            for (int i = 0; i < fl_1.length; i++) {
                addMountPointPrimary(fl_1[i].getPath(), ml);
            }
        }
        addMountPointPrimary("/sdcard", ml);
        addMountPointPrimaryAndSecondary("/Removable/SD", ml, pkg_name);
        addMountPointPrimaryAndSecondary("/Removable/MicroSD", ml, pkg_name);
        addMountPointPrimary("/Removable/USBdisk1/Drive1", ml);
        addMountPointPrimary("/Removable/USBdisk2/Drive1", ml);
        addMountPointPrimary("/mnt/sdcard/usbStorage/sda1", ml);
        addMountPointPrimary("/mnt/sdcard/usbStorage/sdb1", ml);
        addMountPointPrimary("/mnt/sdcard/usbStorage/sdc1", ml);
        addMountPointPrimary("/mnt/sdcard/usbStorage/sdd1", ml);
        addMountPointPrimary(primary_esd + "/usbStorage/sda1", ml);
        addMountPointPrimary(primary_esd + "/usbStorage/sdb1", ml);
        addMountPointPrimary(primary_esd + "/usbStorage/sdc1", ml);
        addMountPointPrimary(primary_esd + "/usbStorage/sdd1", ml);
        String env = System.getenv("EXTERNAL_STORAGE2");
        if (env != null) {
            addMountPointPrimaryAndSecondary(env, ml, pkg_name);
        }
        addMountPointPrimaryAndSecondary("/storage/extSdCard", ml, pkg_name);
        addMountPointPrimaryAndSecondary("/mnt/extSdCard", ml, pkg_name);
        addMountPointPrimaryAndSecondary("/sdcard/external_sd", ml, pkg_name);
        addMountPointPrimaryAndSecondary("/storage/external_SD", ml, pkg_name);
        File[] ext_dirs = c.getExternalFilesDirs(null);
        if (ext_dirs != null) {
            for (int i = 0; i < ext_dirs.length; i++) {
                if (ext_dirs[i] == null || ext_dirs[i].getPath() == null ||
                        ext_dirs[i].getPath().startsWith(primary_esd)) continue;
                boolean found = false;
                for (int j = 0; j < ml.size(); j++) {
                    if (ext_dirs[i].getPath().equals(ml.get(j))) {
                        found = true;
                        break;
                    }
                }
                if (found) continue;
                ml.add(ext_dirs[i].getPath());
            }
        }
        Collections.sort(ml);
        return ml;
    }

    private static void addMountPointPrimaryAndSecondary(String mp, ArrayList<String> ml, String pkg_name) {
        File lf = new File(mp);
        if (lf.canRead()) {
            ml.add(mp);
            ml.add(mp + "/Android/data/" + pkg_name + "/files");
        }
    }

    private static void addMountPointPrimaryAndSecondary(boolean force, String mp, ArrayList<String> ml, String pkg_name) {
        if (force) {
            ml.add(mp);
            ml.add(mp + "/Android/data/" + pkg_name + "/files");
        }
    }

    private static void addMountPointPrimary(String mp, ArrayList<String> ml) {
        File lf = new File(mp);
        if (lf.canRead()) {
            ml.add(mp);
        }
    }

    public static final ArrayList<LocalMountPointListItem> getLocalMountPointListWithLink(Context c) {
        ArrayList<LocalMountPointListItem> list = new ArrayList<LocalMountPointListItem>();
        ArrayList<String> mp_list = getLocalMountPointList(c);
        for (int i = 0; i < mp_list.size(); i++) {
            File lf = null;
            String abs_path = "";
            String can_path = "";
            lf = new File(mp_list.get(i));
            abs_path = lf.getAbsolutePath();
            try {
                can_path = lf.getCanonicalPath();
                LocalMountPointListItem lmpe = new LocalMountPointListItem();
                if (abs_path.equals(can_path)) {
                    lmpe.mount_point_name = abs_path;
                    lmpe.isSynbolicLink = false;
                } else {
                    lmpe.mount_point_name = abs_path;
                    lmpe.link_name = can_path;
                    lmpe.isSynbolicLink = true;
                }
                list.add(lmpe);
                continue;
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return list;
    }

    public static class LocalMountPointListItem {
        public boolean isSynbolicLink = false;
        public String mount_point_name = null;
        public String link_name = null;
    }}
