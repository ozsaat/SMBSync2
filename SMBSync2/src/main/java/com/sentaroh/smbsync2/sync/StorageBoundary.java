package com.sentaroh.smbsync2.sync;

import android.content.Context;
import android.os.Build;
import android.provider.DocumentsContract;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;

import com.sentaroh.android.SMBSync2.GlobalParameters;
import com.sentaroh.android.SMBSync2.SyncTaskItem;
import com.sentaroh.android.Utilities.SafFile;
import com.sentaroh.jcifs.JcifsException;
import com.sentaroh.jcifs.JcifsFile;

import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

import static com.sentaroh.android.SMBSync2.SyncTaskItem.*;

/** Pure path checks shared by import and execution. Never infer a grant from a profile. */
public final class StorageBoundary {
    public static final class Invalid extends IllegalArgumentException {}

    private static void check(boolean ok) {
        if (!ok) throw new Invalid();
    }

    private static final Pattern ESCAPE = Pattern.compile("(?i)%(?:2e|2f|5c|00|25|3a|23|3f)");
    private static final Pattern MOUNT = Pattern.compile("/storage/(?:emulated/[0-9]+|[\\w-]+|remote/[\\w-]+)");

    private static void component(String name, boolean smb) {
        check(!name.isEmpty() && !name.equals(".") && !name.equals(".."));
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            check(c != '/' && c != '\\' && c != ':' && !Character.isISOControl(c));
            if (smb) check("?#*<>\"|".indexOf(c) < 0);
        }
        if (smb) check(!name.endsWith(".") && !name.endsWith(" ") && !ESCAPE.matcher(name).find());
    }

    private static String trimSlash(String path) {
        return path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
    }

    // jcifs includes a terminal separator in directory names.
    static void child(String name) {
        check(name != null);
        component(trimSlash(name), true);
    }

    static File[] children(File[] files) {
        if (files != null) for (File file : files) local(file);
        return files;
    }

    static JcifsFile[] children(JcifsFile parent) throws JcifsException {
        JcifsFile[] files = parent.listFiles();
        String prefix = trimSlash(parent.getPath()) + "/";
        if (files != null) for (JcifsFile file : files) {
            checkedChild(prefix, file.getName(), file.getPath());
        }
        return files;
    }

    static void checkedChild(String prefix, String name, String path) {
        child(name);
        // Check the handle itself as well as the name mapped to the other endpoint.
        check((prefix + name).equals(path));
    }

    static String relative(String value, boolean smb) {
        check(!value.contains("//") && value.length() <= 4096);
        String path = trimSlash(value);
        if (path.startsWith("/")) path = path.substring(1);
        if (!path.isEmpty()) for (String part : path.split("/")) component(part, smb);
        return path;
    }

    private static String mount(String value, String primary) {
        if (value.isEmpty()) value = primary;
        check(value != null && value.startsWith("/") && value.length() > 1 && !value.endsWith("/"));
        relative(value, false);
        check(value.equals(primary) || MOUNT.matcher(value).matches());
        return value;
    }

    private static String remote(String host, String address, String port, String share) {
        component(share, true);
        check(!share.contains("%"));
        if (!port.isEmpty()) {
            check(port.matches("[0-9]{1,5}"));
            int n = Integer.parseInt(port);
            check(n > 0 && n <= 65535);
        }
        check(!host.isEmpty() || !address.isEmpty());
        for (String field : new String[]{host, address}) {
            for (int i = 0; i < field.length(); i++) {
                char c = field.charAt(i);
                check(!Character.isISOControl(c) && "/\\@?# ".indexOf(c) < 0);
            }
        }
        return "smb://" + (host.isEmpty() ? address : host) + "/" + share;
    }

    private static String endpoint(SyncTaskItem task, boolean source, String primary) {
        String type = source ? task.getMasterFolderType() : task.getTargetFolderType();
        String dir = source ? task.getMasterDirectoryName() : task.getTargetDirectoryName();
        String id = source ? task.getMasterRemovableStorageID() : task.getTargetRemovableStorageID();
        String root;
        switch (type) {
            case SYNC_FOLDER_TYPE_INTERNAL:
                root = mount(source ? task.getMasterLocalMountPoint() : task.getTargetLocalMountPoint(), primary);
                break;
            case SYNC_FOLDER_TYPE_ZIP:
                check(!source && SYNC_FOLDER_TYPE_INTERNAL.equals(task.getMasterFolderType())
                        && !task.isTargetZipUseUsb() && !SYNC_TASK_TYPE_ARCHIVE.equals(task.getSyncTaskType()));
                dir = task.getTargetZipOutputFileName();
                check(!dir.isEmpty() && !dir.endsWith("/"));
                if (task.isTargetZipUseExternalSdcard()) {
                    if (!id.isEmpty()) component(id, true);
                    root = SYNC_FOLDER_TYPE_SDCARD;
                } else {
                    root = mount(task.getTargetLocalMountPoint(), primary);
                    check(root.equals(primary));
                }
                break;
            case SYNC_FOLDER_TYPE_USB:
            case SYNC_FOLDER_TYPE_SDCARD:
                if (!id.isEmpty()) component(id, true);
                root = type;
                break;
            case SYNC_FOLDER_TYPE_SMB:
                root = source ? remote(task.getMasterSmbHostName(), task.getMasterSmbAddr(),
                        task.getMasterSmbPort(), task.getMasterSmbShareName())
                        : remote(task.getTargetSmbHostName(), task.getTargetSmbAddr(),
                        task.getTargetSmbPort(), task.getTargetSmbShareName());
                break;
            default: throw new Invalid();
        }
        return root + "/" + relative(dir, SYNC_FOLDER_TYPE_SMB.equals(type));
    }

    public static void preview(SyncTaskItem task, String primary) {
        check(!task.getSyncTaskName().trim().isEmpty() && Arrays.asList(SYNC_TASK_TYPE_LIST).contains(task.getSyncTaskType()));
        String source = endpoint(task, true, primary);
        String target = endpoint(task, false, primary);
        separate(source, target);
        if (SYNC_TASK_TYPE_ARCHIVE.equals(task.getSyncTaskType()) && task.isArchiveUseRename()) {
            if (!task.getArchiveRenameFileTemplate().isEmpty()) component(task.getArchiveRenameFileTemplate(), true);
            if (task.isArchiveCreateDirectory()) relative(task.getArchiveCreateDirectoryTemplate(), true);
        }
    }

    // Preview can display a disconnected volume. Execution needs an exact
    // active mount and, on the SAF tier, a grant for this specific volume.
    static void beforeSync(Context context, GlobalParameters gp, SyncTaskItem task) {
        preview(task, gp.internalRootDirectory);
        check(!task.isSyncTaskError());
        for (boolean source : new boolean[]{true, false}) {
            String type = source ? task.getMasterFolderType() : task.getTargetFolderType();
            if (SYNC_FOLDER_TYPE_SMB.equals(type)) continue;
            if (SYNC_FOLDER_TYPE_ZIP.equals(type)) {
                if (!task.isTargetZipUseExternalSdcard()) continue;
                type = SYNC_FOLDER_TYPE_SDCARD;
            }
            if (SYNC_FOLDER_TYPE_INTERNAL.equals(type)) {
                String root = source ? task.getMasterLocalMountPoint() : task.getTargetLocalMountPoint();
                boolean mounted = root.equals(gp.internalRootDirectory);
                if (!mounted) {
                    for (File dir : context.getExternalFilesDirs(null)) {
                        if (dir != null && dir.getPath().startsWith(root + "/Android/data/")) mounted = true;
                    }
                }
                check(mounted);
                local(new File(root));
            } else {
                boolean sd = SYNC_FOLDER_TYPE_SDCARD.equals(type);
                String root = sd ? gp.safMgr.getSdcardRootPath() : gp.safMgr.getUsbRootPath();
                String uuid = sd ? gp.safMgr.getSdcardUuid() : gp.safMgr.getUsbUuid();
                String saved = source ? task.getMasterRemovableStorageID() : task.getTargetRemovableStorageID();
                check(uuid != null && !uuid.isEmpty() && (saved.isEmpty() || saved.equalsIgnoreCase(uuid)));
                component(uuid, true);
                if (Build.VERSION.SDK_INT >= 23) check(root.equals("/storage/" + uuid));
                if (Build.VERSION.SDK_INT <= 29) {
                    SafFile tree = sd ? gp.safMgr.getSdcardRootSafFile() : gp.safMgr.getUsbRootSafFile();
                    check(tree != null);
                    safRoot(tree, uuid);
                }
                local(new File(root));
            }
        }
    }

    public static void management(GlobalParameters gp, String path) {
        check(path.startsWith(gp.internalRootDirectory + "/") || path.equals(gp.settingMgtFileDir));
        check(!path.equals(gp.internalRootDirectory + "/"));
        relative(path, false);
        local(new File(path));
    }

    public static void safRoot(SafFile tree, String uuid) {
        check(tree != null && tree.getUri() != null && uuid != null && !uuid.isEmpty());
        check("com.android.externalstorage.documents".equals(tree.getUri().getAuthority()));
        check((uuid + ":").equals(DocumentsContract.getTreeDocumentId(tree.getUri())));
        check((uuid + ":").equals(DocumentsContract.getDocumentId(tree.getUri())));
    }

    public static String safRelative(String root, String path, String tree, String document, int sdk) {
        check(tree.equals(document) && tree.endsWith(":"));
        component(tree.substring(0, tree.length() - 1), true);
        if (sdk >= 23) check(root.equals("/storage/" + tree.substring(0, tree.length() - 1)));
        if (path.equals(root)) return "";
        check(path.startsWith(root + "/"));
        return relative(path.substring(root.length()), false);
    }

    private static String identity(String path) {
        String key = Normalizer.normalize(trimSlash(path), Normalizer.Form.NFC).toUpperCase(Locale.ROOT);
        if (key.startsWith("SMB://")) {
            int i = key.indexOf('/', 6);
            check(i > 6);
            // An explicit SMB port does not prove a different share.
            String host = key.substring(6, i);
            if (host.startsWith("[")) {
                int end = host.indexOf(']');
                check(end > 1);
                host = host.substring(1, end);
            } else if (host.indexOf(':') == host.lastIndexOf(':')) {
                host = host.replaceFirst(":[0-9]+$", "");
            }
            if (host.contains(":")) {
                int zone = host.indexOf('%');
                if (zone >= 0) host = host.substring(0, zone);
                check(host.matches("[0-9A-F:.]+"));
                try {
                    // Numeric IPv6 only. Preview must never resolve a hostname.
                    host = InetAddress.getByName(host).getHostAddress();
                } catch (UnknownHostException e) {
                    throw new Invalid();
                }
            }
            key = "SMB://" + host + key.substring(i);
        }
        return key + "/";
    }

    private static void separate(String source, String target) {
        String a = identity(source), b = identity(target);
        check(!a.startsWith(b) && !b.startsWith(a));
    }

    private static void local(File path) {
        try {
            check(path.isAbsolute() && path.equals(path.getCanonicalFile()));
            // Canonicalization can leave a dangling link unresolved. Walk
            // the missing suffix before allowing creation through it.
            if (Build.VERSION.SDK_INT >= 21) {
                for (File file = path; file != null && !file.exists(); file = file.getParentFile()) {
                    try {
                        check(!OsConstants.S_ISLNK(Os.lstat(file.getPath()).st_mode));
                    } catch (ErrnoException e) {
                        check(e.errno == OsConstants.ENOENT);
                    }
                }
            }
        } catch (IOException | SecurityException e) {
            throw new Invalid();
        }
    }

    static void path(String path) {
        if (path.startsWith("smb://")) {
            int slash = path.indexOf('/', 6);
            check(slash > 6);
            relative(path.substring(slash), true);
        } else {
            relative(path, false);
            local(new File(path));
        }
    }

    // A missing or unreadable root is never evidence that a mirror is empty.
    static void mirrorSource(SyncThread.SyncThreadWorkArea work, String path) {
        if (path.startsWith("smb://")) {
            try {
                JcifsFile dir = LocalSmb.file(trimSlash(path) + "/", work.masterAuth);
                check(dir.isDirectory() && dir.canRead() && children(dir) != null);
            } catch (IOException | JcifsException e) {
                throw new Invalid();
            }
        } else {
            File dir = new File(path);
            check(dir.isDirectory() && dir.canRead() && children(dir.listFiles()) != null);
        }
    }

    static void pair(String source, String target) {
        path(source);
        path(target);
        separate(source, target);
    }
}
