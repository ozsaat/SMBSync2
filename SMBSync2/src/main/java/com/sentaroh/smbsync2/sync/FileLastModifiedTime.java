package com.sentaroh.smbsync2.sync;

import com.sentaroh.android.SMBSync2.FileLastModifiedTimeEntry;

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

import com.sentaroh.android.Utilities.NotifyEvent;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.Collections;
import java.util.Comparator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_LOCAL_FILE_LAST_MODIFIED_NAME_V1;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_LOCAL_FILE_LAST_MODIFIED_WAS_FORCE_LASTEST;

public class FileLastModifiedTime {

//    FileLastModifiedTime(GlobalParameters gp, Context c, AdapterSyncTask pa, CommonUtilities ut, CommonDialog cd) {
//    };


//    final public static boolean isLastModifiedWasUsedX(GlobalParameters gp, AdapterSyncTask profile_adapter) {
//        boolean usable = false;
//        for (int i = 0; i < profile_adapter.getCount(); i++) {
//            SyncTaskItem syncprof_item = profile_adapter.getItem(i);
//            if (syncprof_item.getTargetFolderType().equals(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL)) {
//                String lmp = gp.internalRootDirectory;
//                if (!syncprof_item.getTargetDirectoryName().equals(""))
//                    lmp += "/" + syncprof_item.getTargetDirectoryName();
////                Log.v("","lmp="+lmp);
//                if (!lmp.equals("/") && !lmp.equals("")) {
//                    if (!isSetLastModifiedFunctional(lmp) ||
//                            syncprof_item.isSyncDetectLastModifiedBySmbsync()) {
//                        usable = true;
//                        break;
//                    }
//                }
//            }
//        }
//        return usable;
//    }
//
//    final public static FileLastModifiedTimeEntry getLastModifiedLisItemByFilePath(
//            ArrayList<FileLastModifiedTimeEntry> curr_last_modified_list,
//            ArrayList<FileLastModifiedTimeEntry> new_last_modified_list,
//            String fp) {
//        FileLastModifiedTimeEntry lmli = null;
//        int idx = Collections.binarySearch(curr_last_modified_list,
//                new FileLastModifiedTimeEntry(fp, 0, 0, false),
//                new Comparator<FileLastModifiedTimeEntry>() {
//                    @Override
//                    public int compare(FileLastModifiedTimeEntry ci,
//                                       FileLastModifiedTimeEntry ni) {
//                        return ci.getFilePath().compareToIgnoreCase(ni.getFilePath());
//                    }
//                });
//        if (idx >= 0) {
//            lmli = curr_last_modified_list.get(idx);
//            return lmli;
//        }
//
//        for (FileLastModifiedTimeEntry item : new_last_modified_list) {
//            if (item.getFilePath().equals(fp)) {
//                return item;
//            }
//        }
//        return null;
//    }

    // Keep the V1 sort order and ordinary timestamp comparison semantics.
    // Case-sensitive stores can have multiple exact keys in one equal range.
    // Never substitute a case neighbour for a numbered slot.
    private static int indexOf(ArrayList<FileLastModifiedTimeEntry> current, String path) {
        int index = Collections.binarySearch(current, new FileLastModifiedTimeEntry(path, 0, 0, false),
                (left, right) -> left.getFilePath().compareToIgnoreCase(right.getFilePath()));
        if (index < 0 || current.get(index).getFilePath().equals(path)) return index;
        for (int i = index - 1; i >= 0 && path.equalsIgnoreCase(current.get(i).getFilePath()); i--)
            if (path.equals(current.get(i).getFilePath())) return i;
        for (int i = index + 1; i < current.size() && path.equalsIgnoreCase(current.get(i).getFilePath()); i++)
            if (path.equals(current.get(i).getFilePath())) return i;
        return SyncConflictPolicyResolver.candidateBaseName(path.substring(path.lastIndexOf('/') + 1)) == null
                ? index : -1;
    }

    final public static boolean isCurrentListWasDifferent(
            ArrayList<FileLastModifiedTimeEntry> curr_last_modified_list,
            ArrayList<FileLastModifiedTimeEntry> new_last_modified_list,
            String fp, long l_lm, long r_lm, int timeDifferenceLimit, boolean ignore_dst_time, int dstOffset) {
        boolean result = false;
        if (curr_last_modified_list.size() != 0) {
            int idx = indexOf(curr_last_modified_list, fp);
            if (idx >= 0) {
                long diff_lcl = Math.abs(curr_last_modified_list.get(idx).getLocalFileLastModified() - l_lm);
                long diff_rmt = Math.abs(curr_last_modified_list.get(idx).getRemoteFileLastModified() - r_lm);
                if (diff_lcl > timeDifferenceLimit || diff_rmt > timeDifferenceLimit) {
                    if (ignore_dst_time) {
                        if ((Math.abs((diff_lcl - dstOffset)) > timeDifferenceLimit) || (Math.abs((diff_rmt - dstOffset)) > timeDifferenceLimit))
                            result = true;
                    } else {
                        result=true;
                    }
                }
                curr_last_modified_list.get(idx).setReferenced(true);
            } else {
                result = isAddedListWasDifferent(
                        curr_last_modified_list, new_last_modified_list,
                        fp, l_lm, r_lm, timeDifferenceLimit, ignore_dst_time, dstOffset);
            }
        } else {
//            Log.v("","added fp="+fp);
            result = isAddedListWasDifferent(
                    curr_last_modified_list, new_last_modified_list,
                    fp, l_lm, r_lm, timeDifferenceLimit, ignore_dst_time, dstOffset);
        }
        return result;
    }

    final public static FileLastModifiedTimeEntry isFileItemExists(
            ArrayList<FileLastModifiedTimeEntry> curr_last_modified_list,
            ArrayList<FileLastModifiedTimeEntry> new_last_modified_list,
            String fp) {
        FileLastModifiedTimeEntry result = null;
        if (curr_last_modified_list.size() != 0) {
            int idx = indexOf(curr_last_modified_list, fp);
            if (idx >= 0) {
                result=curr_last_modified_list.get(idx);
            }
        }
        if (result==null) {
            for (FileLastModifiedTimeEntry fli : new_last_modified_list) {
                if (fli.getFilePath().equals(fp)) {
                    result=fli;
                    break;
                }
            }
        }
        return result;
    }

    // V1 sorts case-insensitively. A case neighbour or a replacement
    // at a stale path is not evidence that this numbered copy is ours.
    public static boolean matchesSlot(ArrayList<FileLastModifiedTimeEntry> current,
                                      ArrayList<FileLastModifiedTimeEntry> pending, String path, long modified) {
        FileLastModifiedTimeEntry item = isFileItemExists(current, pending, path);
        return item != null && path.equals(item.getFilePath()) && modified > 0
                && item.getLocalFileLastModified() == modified;
    }

    /** Re-reference in place without changing either timestamp. */
    final public static boolean referenceLastModifiedItem(
            ArrayList<FileLastModifiedTimeEntry> curr_last_modified_list,
            ArrayList<FileLastModifiedTimeEntry> new_last_modified_list,
            String fp) {
        FileLastModifiedTimeEntry item = isFileItemExists(
                curr_last_modified_list, new_last_modified_list, fp);
        if (item == null) return false;
        item.setReferenced(true);
        return true;
    }

    final public static boolean isAddedListWasDifferent(
            ArrayList<FileLastModifiedTimeEntry> curr_last_modified_list,
            ArrayList<FileLastModifiedTimeEntry> new_last_modified_list,
            String fp, long l_lm, long r_lm, int timeDifferenceLimit, boolean ignore_dst_time, int dstOffset) {
        boolean result = false, found = false;
        if (new_last_modified_list.size() == 0) result = true;
        else for (FileLastModifiedTimeEntry fli : new_last_modified_list) {
            if (fli.getFilePath().equals(fp)) {
                found = true;
                long diff_lcl = Math.abs(fli.getLocalFileLastModified() - l_lm);
                long diff_rmt = Math.abs(fli.getRemoteFileLastModified() - r_lm);
                if (diff_lcl > timeDifferenceLimit || diff_rmt > timeDifferenceLimit) {
                    if (ignore_dst_time) {
                        if ((Math.abs((diff_lcl - dstOffset)) > timeDifferenceLimit) || (Math.abs((diff_rmt - dstOffset)) > timeDifferenceLimit))
                            result = true;
                    } else {
                        result=true;
                    }
                }
                break;
            }
        }
        if (!found) addLastModifiedItem(
                curr_last_modified_list, new_last_modified_list, fp, l_lm, r_lm);
//        Log.v("","isAddedListWasDifferent="+result+", added fp="+fp);
        return result;
    }

    final public static void addLastModifiedItem(
            ArrayList<FileLastModifiedTimeEntry> curr_last_modified_list,
            ArrayList<FileLastModifiedTimeEntry> new_last_modified_list,
            String fp, long l_lm, long r_lm) {
        // Reusing an existing slot must refresh its timestamps in place.
        // Otherwise V1's first-occurrence rule resurrects the old stamp.
        FileLastModifiedTimeEntry existing = isFileItemExists(curr_last_modified_list, new_last_modified_list, fp);
        if (existing != null && existing.getFilePath().equals(fp)) {
            existing.setLocalFileLastModified(l_lm);
            existing.setRemoteFileLastModified(r_lm);
            existing.setReferenced(true);
            return;
        }
        if (new_last_modified_list.size() > 1000)
            mergeLastModifiedList(curr_last_modified_list, new_last_modified_list);
        FileLastModifiedTimeEntry fli = new FileLastModifiedTimeEntry
                (fp, l_lm, r_lm, true);
        new_last_modified_list.add(fli);
    }

    final public static boolean deleteLastModifiedItem(
            ArrayList<FileLastModifiedTimeEntry> curr_last_modified_list,
            ArrayList<FileLastModifiedTimeEntry> new_last_modified_list,
            String fp) {
        boolean deleted=false;
        int idx = indexOf(curr_last_modified_list, fp);
        if (idx >= 0 && fp.equals(curr_last_modified_list.get(idx).getFilePath())) {
            curr_last_modified_list.remove(idx);
            deleted=true;
        }
        else for (FileLastModifiedTimeEntry fli : new_last_modified_list) {
            if (fli.getFilePath().equals(fp)) {
                new_last_modified_list.remove(fli);
                deleted=true;
                break;
            }
        }
        return deleted;
    }

    final public static boolean updateLastModifiedList(
            ArrayList<FileLastModifiedTimeEntry> curr_last_modified_list,
            ArrayList<FileLastModifiedTimeEntry> new_last_modified_list,
            String target_path, long l_lm, long r_lm) {
//        long b_time=System.currentTimeMillis();
        boolean result = false;
        int idx = indexOf(curr_last_modified_list, target_path);
//        long et1=System.currentTimeMillis()-b_time;
        if (idx >= 0) {
//            Log.v("","lf="+curr_last_modified_list.get(idx).getLocalFileLastModified()+", cur="+l_lm);
            curr_last_modified_list.get(idx).setLocalFileLastModified(l_lm);
            curr_last_modified_list.get(idx).setRemoteFileLastModified(r_lm);
            curr_last_modified_list.get(idx).setReferenced(true);
            result = true;
        } else for (FileLastModifiedTimeEntry fli : new_last_modified_list) {
//            Log.v("","tu2="+target_path);
            if (fli.getFilePath().equals(target_path)) {
//                Log.v("","tu2="+target_path);
                fli.setLocalFileLastModified(l_lm);
                fli.setRemoteFileLastModified(r_lm);
                result = true;
                break;
            }
        }
//        Log.v("","et1="+et1+", et2="+(System.currentTimeMillis()-b_time));
        return result;

    }

    final public static boolean isSetLastModifiedFunctional(String lmp) {
        boolean result = false;
//        File lf = new File(lmp + "/" + "SMBSyncLastModifiedTest.temp");
//        File dir = new File(lmp + "/");
        File directory = new File(lmp, "Android/data/com.sentaroh.android.SMBSync2/files");
        StorageBoundary.path(directory.getPath());
        try {
            File probe = File.createTempFile("SMBSyncLastModifiedTest", ".temp", directory);
            try {
                result = probe.setLastModified(1000 * 1000);
            } finally {
                probe.delete();
            }
        } catch (IOException ignored) {
            // Read-only or unavailable volume.
        }
        return result;
    }

    final static private void mergeLastModifiedList(
            ArrayList<FileLastModifiedTimeEntry> curr_last_modified_list,
            ArrayList<FileLastModifiedTimeEntry> new_last_modified_list) {
        curr_last_modified_list.addAll(new_last_modified_list);
        new_last_modified_list.clear();
        Collections.sort(curr_last_modified_list,
            new Comparator<FileLastModifiedTimeEntry>() {
                @Override
                public int compare(FileLastModifiedTimeEntry ci, FileLastModifiedTimeEntry ni) {
                    return ci.getFilePath().compareToIgnoreCase(ni.getFilePath());
                }
            });
    }

    // V1 has no age, task ID or archive ID. Never evict a live mirror guard
    // to make space. Bound the carry-over of unverifiable rows, failing the
    // save visibly with the previous list intact if the budget is exhausted.
    static final int MAX_UNKNOWN = 100_000;

    enum Presence { PRESENT, ABSENT, UNKNOWN }

    // Only the primary tree is known to be File-backed here. A failed stat
    // alone cannot distinguish absence from a lost grant or unmounted volume.
    // Cache one listing because the V1 list is sorted by path.
    public static final class PrimaryFiles {
        private final String root;
        private File parent;
        private Set<String> names;

        public PrimaryFiles(String primary) {
            root = primary == null || primary.isEmpty() ? null : primary + "/";
        }

        Presence presence(String path) {
            if (root == null || !path.startsWith(root)) return Presence.UNKNOWN;
            File file = new File(path);
            try {
                if (file.exists()) return Presence.PRESENT;
                File directory = file.getParentFile();
                if (directory == null || !directory.getCanonicalPath().equals(directory.getPath()))
                    return Presence.UNKNOWN;
                if (!directory.equals(parent)) {
                    String[] listing = directory.list();
                    names = listing == null ? null : new HashSet<>(Arrays.asList(listing));
                    parent = directory;
                }
                if (names != null && !names.contains(file.getName())) return Presence.ABSENT;
            } catch (IOException | SecurityException ignored) {
                // Inaccessible directories are not evidence of removal.
            }
            return Presence.UNKNOWN;
        }

        public boolean absent(String path) {
            return presence(path) == Presence.ABSENT;
        }
    }

    public interface Replace {
        boolean rename(File stage, File target);
    }

    public static boolean saveLastModifiedList(String dir, ArrayList<FileLastModifiedTimeEntry> current,
                                               ArrayList<FileLastModifiedTimeEntry> pending) {
        return saveLastModifiedList(dir, current, pending, null);
    }

    public static boolean saveLastModifiedList(String dir, ArrayList<FileLastModifiedTimeEntry> current,
                                               ArrayList<FileLastModifiedTimeEntry> pending, String primary) {
        return saveLastModifiedList(dir, current, pending, primary, File::renameTo);
    }

    public static boolean saveLastModifiedList(String dir, ArrayList<FileLastModifiedTimeEntry> current,
                                               ArrayList<FileLastModifiedTimeEntry> pending, String primary,
                                               Replace replace) {
        if (!pending.isEmpty()) mergeLastModifiedList(current, pending);
        File directory = new File(dir, "lflm");
        File target = new File(directory, SMBSYNC2_LOCAL_FILE_LAST_MODIFIED_NAME_V1);
        File stage = null;
        try {
            if (!directory.isDirectory() && !directory.mkdirs()) return false;
            stage = File.createTempFile("lflm-", ".tmp", directory);
            ArrayList<FileLastModifiedTimeEntry> retained = new ArrayList<>(current.size());
            PrimaryFiles files = new PrimaryFiles(primary);
            int unknown = 0;
            try (FileOutputStream out = new FileOutputStream(stage);
                 ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(out));
                 BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(zip, "UTF-8"))) {
                zip.putNextEntry(new ZipEntry("list.txt"));
                String last = null;
                for (FileLastModifiedTimeEntry item : current) {
                    String path = item.getFilePath();
                    if (path.equals(last)) continue;
                    last = path;
                    if (!item.isReferenced() && !path.equals(SMBSYNC2_LOCAL_FILE_LAST_MODIFIED_WAS_FORCE_LASTEST)) {
                        Presence presence = files.presence(path);
                        if (presence == Presence.ABSENT) continue;
                        if (presence == Presence.UNKNOWN && ++unknown > MAX_UNKNOWN) return false;
                    }
                    retained.add(item);
                    writer.append(path).append('\t').append(Long.toString(item.getLocalFileLastModified()))
                            .append('\t').append(Long.toString(item.getRemoteFileLastModified())).append('\n');
                }
                writer.flush();
                zip.finish();
                zip.flush();
                out.getFD().sync();
            }
            // Android same-directory rename replaces atomically. Never unlink
            // the old list first, or clean up a predictable sibling name.
            if (!replace.rename(stage, target)) return false;
            stage = null;
            current.clear();
            current.addAll(retained);
            return true;
        } catch (IOException | SecurityException failure) {
            return false;
        } finally {
            if (stage != null) {
                try {
                    stage.delete();
                } catch (SecurityException ignored) {
                    // Publication already failed. Never touch any other path.
                }
            }
        }
    }

    final public static boolean isLastModifiedFileV1Exists(String dir) {
        boolean exists = false;

        File lf = new File(dir + "/lflm/" +
                SMBSYNC2_LOCAL_FILE_LAST_MODIFIED_NAME_V1);
        exists = lf.exists();

        return exists;
    }

    final public static boolean loadLastModifiedList(String dir,
                             ArrayList<FileLastModifiedTimeEntry> curr_last_modified_list,
                             ArrayList<FileLastModifiedTimeEntry> new_last_modified_list, NotifyEvent p_ntfy) {
        boolean list_was_corrupted = false;
        curr_last_modified_list.clear();
        new_last_modified_list.clear();

        File lf1 = new File(dir + "/lflm/" +
                SMBSYNC2_LOCAL_FILE_LAST_MODIFIED_NAME_V1);
        if (lf1.exists()) loadLastModifiedListV1(dir,
                curr_last_modified_list, new_last_modified_list, p_ntfy);


        return list_was_corrupted;
    }

    final public static boolean loadLastModifiedListV1(String dir,
                               ArrayList<FileLastModifiedTimeEntry> curr_last_modified_list,
                               ArrayList<FileLastModifiedTimeEntry> new_last_modified_list, NotifyEvent p_ntfy) {
        curr_last_modified_list.clear();
        new_last_modified_list.clear();
        boolean list_was_corrupted = false;
        try {
//            long b_time=System.currentTimeMillis();
            File lf = new File(dir + "/lflm/" +
                    SMBSYNC2_LOCAL_FILE_LAST_MODIFIED_NAME_V1);
            FileInputStream fis = new FileInputStream(lf);
            BufferedInputStream bis = new BufferedInputStream(fis, 1024 * 1024 * 1);
            ZipInputStream zis = new ZipInputStream(bis);
            zis.getNextEntry();
            InputStreamReader isr = new InputStreamReader(zis, "UTF-8");
            BufferedReader br = new BufferedReader(isr, 1024 * 1024 * 4);
            String line = null;
            String[] l_array = null;
            String last_fp = "";
            while ((line = br.readLine()) != null) {
                l_array = line.split("\t");
                if (l_array != null && l_array.length == 3) {
                    if (!last_fp.equals(l_array[0])) {
                        curr_last_modified_list.add(new FileLastModifiedTimeEntry(
                                l_array[0], Long.valueOf(l_array[1]), Long.valueOf(l_array[2]), false));
                        last_fp = l_array[0];
                    } else {
                        if (p_ntfy != null) p_ntfy.notifyToListener(false, new Object[]{last_fp});
                        list_was_corrupted = true;
                    }
                }
            }
            br.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list_was_corrupted;
    }

}

