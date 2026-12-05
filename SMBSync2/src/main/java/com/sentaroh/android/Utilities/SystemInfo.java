package com.sentaroh.android.Utilities;

import android.content.ContentResolver;
import android.content.Context;
import android.content.UriPermission;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.provider.Settings;

import com.sentaroh.android.Utilities.LocalMountPoint;
import com.sentaroh.android.Utilities.SafManager;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Clean-room port of the Utilities-1.0.19 aar's SystemInfo
 * (bytecode-recovered semantics, phase17 Stage A' leaf): the About-tab
 * system info dumper. Compiles against the SURVIVING aar classes
 * (SafManager, LocalMountPoint) — they remain aar bytecode until their
 * own stages (phase18+); same-FQCN resolution does the rest.
 *
 * Upstream quirks preserved: the wifi_sleep_policy lookup (removed
 * from Settings.System in newer SDKs — SettingNotFoundException lands
 * in the printStackTrace catch, unchanged behaviour); the SDK_INT<24
 * reflection fallback over StorageManager.getVolumeList; the raw
 * string service names ("power", "storage").
 */
@SuppressWarnings({"deprecation", "JavaReflectionMemberAccess"})
public class SystemInfo {

    public SystemInfo() {
    }

    public static String getApplVersionName(Context c) {
        String vn = "Unknown";
        try {
            String packegeName = c.getPackageName();
            PackageInfo packageInfo = c.getPackageManager().getPackageInfo(packegeName, 128);
            vn = packageInfo.versionName;
        } catch (PackageManager.NameNotFoundException nameNotFoundException) {
        }
        return vn;
    }

    public static String getApplVersionNameCode(Context c) {
        String vn = "Unknown";
        int vc = -1;
        try {
            String packegeName = c.getPackageName();
            PackageInfo packageInfo = c.getPackageManager().getPackageInfo(packegeName, 128);
            vn = packageInfo.versionName;
            vc = packageInfo.versionCode;
        } catch (PackageManager.NameNotFoundException nameNotFoundException) {
        }
        return vn + "(" + vc + ")";
    }

    public static ArrayList<String> listSystemInfo(Context c, SafManager safMgr) {
        ArrayList<String> out = new ArrayList<String>();
        out.add("System information Application=" + SystemInfo.getApplVersionNameCode(c)
                + ", API=" + Build.VERSION.SDK_INT);
        out.add("  Manufacturer=" + Build.MANUFACTURER + ", Model=" + Build.MODEL);
        out.addAll(SystemInfo.listsMountPoint());
        out.add("usbUuidList=" + safMgr.getUsbUuidList());
        out.add("getSdcardRootPath=" + safMgr.getSdcardRootPath());
        out.add("getUsbRootPath=" + safMgr.getUsbRootPath());
        out.add("getExternalStorageDirectory=" + LocalMountPoint.getExternalStorageDir());
        File[] fl = c.getExternalFilesDirs(null);
        out.add("ExternalFilesDirs :");
        if (fl != null) {
            for (File f : fl) {
                if (f == null) continue;
                out.add("  " + f.getPath());
            }
        }
        if (safMgr.getSdcardRootSafFile() != null) {
            out.add("getSdcardSafFile name=" + safMgr.getSdcardRootSafFile().getName());
        }
        out.add("Uri permissions:");
        List<UriPermission> permissions = c.getContentResolver().getPersistedUriPermissions();
        for (UriPermission item : permissions) {
            out.add("   " + SafManager.getUuidFromUri(item.getUri().toString())
                    + ", read=" + item.isReadPermission()
                    + ", write=" + item.isWritePermission());
        }
        out.addAll(SystemInfo.getRemovableStoragePaths(c, true));
        out.add("Storage information end");
        if (Build.VERSION.SDK_INT >= 23) {
            String packageName = c.getPackageName();
            // Context.POWER_SERVICE == "power" (identical lookup string;
            // the aar original passed the raw literal)
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            if (pm.isIgnoringBatteryOptimizations(packageName)) {
                out.add("isIgnoringBatteryOptimizations()=true");
            } else {
                out.add("isIgnoringBatteryOptimizations()=false");
            }
        } else {
            out.add("Battery optimization=false");
        }
        try {
            ContentResolver contentResolver = c.getContentResolver();
            int policy = Settings.System.getInt(contentResolver, "wifi_sleep_policy");
            switch (policy) {
                case 0: {
                    out.add("WIFI_SLEEP_POLICY_DEFAULT");
                    break;
                }
                case 1: {
                    out.add("WIFI_SLEEP_POLICY_NEVER_WHILE_PLUGGED");
                    break;
                }
                case 2: {
                    out.add("WIFI_SLEEP_POLICY_NEVER");
                }
            }
        } catch (Settings.SettingNotFoundException e) {
            e.printStackTrace();
        }
        return out;
    }

    private static ArrayList<String> getRemovableStoragePaths(Context context, boolean debug) {
        ArrayList<String> out = new ArrayList<String>();
        out.add("Storage Manager:");
        try {
            // Context.STORAGE_SERVICE == "storage" (identical lookup
            // string; the aar original passed the raw literal)
            StorageManager sm = (StorageManager) context.getSystemService(Context.STORAGE_SERVICE);
            if (Build.VERSION.SDK_INT >= 24) {
                List<StorageVolume> svl = sm.getStorageVolumes();
                for (StorageVolume item : svl) {
                    out.add("  " + item.getDescription(context)
                            + ", isPrimary=" + item.isPrimary()
                            + ", isRemovable=" + item.isRemovable()
                            + ", uuid=" + item.getUuid());
                }
            } else {
                Object[] volumeList;
                Method getVolumeList = sm.getClass().getDeclaredMethod("getVolumeList", new Class[0]);
                for (Object volume : volumeList = (Object[]) getVolumeList.invoke(sm, new Object[0])) {
                    Method getPath = volume.getClass().getDeclaredMethod("getPath", new Class[0]);
                    Method isPrimary = volume.getClass().getDeclaredMethod("isPrimary", new Class[0]);
                    Method getUuid = volume.getClass().getDeclaredMethod("getUuid", new Class[0]);
                    Method getId = volume.getClass().getDeclaredMethod("getId", new Class[0]);
                    Method toString = volume.getClass().getDeclaredMethod("toString", new Class[0]);
                    String path = (String) getPath.invoke(volume, new Object[0]);
                    out.add("  " + (String) toString.invoke(volume, new Object[0])
                            + ", isPrimary=" + (Boolean) isPrimary.invoke(volume, new Object[0]));
                }
            }
        } catch (ClassCastException e) {
            e.printStackTrace();
        } catch (NoSuchMethodException e) {
            e.printStackTrace();
        } catch (InvocationTargetException e) {
            e.printStackTrace();
        } catch (IllegalAccessException e) {
            e.printStackTrace();
        }
        return out;
    }

    private static ArrayList<String> listsMountPoint() {
        ArrayList<String> out = new ArrayList<String>();
        out.add("/ directory:");
        File[] fl = new File("/").listFiles();
        if (fl != null) {
            for (File item : fl) {
                if (!item.isDirectory()) continue;
                out.add("   /" + item.getName() + ", read=" + item.canRead()
                        + ", write=" + item.canWrite());
            }
        }
        out.add("/mnt directory:");
        fl = new File("/mnt").listFiles();
        if (fl != null) {
            for (File item : fl) {
                if (!item.isDirectory()) continue;
                out.add("   /mnt/" + item.getName() + ", read=" + item.canRead()
                        + ", write=" + item.canWrite());
            }
        }
        out.add("/storage directory:");
        fl = new File("/storage").listFiles();
        if (fl != null) {
            for (File item : fl) {
                if (!item.isDirectory()) continue;
                out.add("   /storage/" + item.getName() + ", read=" + item.canRead()
                        + ", write=" + item.canWrite());
            }
        }
        out.add("/storage/emulated/0 directory:");
        File lf = new File("/storage/emulated/0");
        try {
            if (lf.exists()) {
                out.add("   /storage/emulated/0, read=" + lf.canRead()
                        + ", write=" + lf.canWrite());
            }
        } catch (Exception exception) {
        }
        out.add("/Removable directory:");
        fl = new File("/Removable").listFiles();
        if (fl != null) {
            for (File item : fl) {
                if (!item.isDirectory()) continue;
                out.add("   /Removable/" + item.getName() + ", read=" + item.canRead()
                        + ", write=" + item.canWrite());
            }
        }
        return out;
    }
}
