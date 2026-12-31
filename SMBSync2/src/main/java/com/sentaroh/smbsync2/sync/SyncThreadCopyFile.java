package com.sentaroh.smbsync2.sync;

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

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;

import com.sentaroh.android.Utilities.SafFile;
import com.sentaroh.jcifs.JcifsException;
import com.sentaroh.jcifs.JcifsFile;
import com.sentaroh.smbsync2.sync.SyncThread.SyncThreadWorkArea;
import com.sentaroh.smbsync2.sync.TransferCommit.Source;
import com.sentaroh.smbsync2.sync.TransferCommit.Stamp;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import jcifs.SmbConstants;
import jcifs.smb.SmbException;

import static com.sentaroh.android.SMBSync2.Constants.APP_SPECIFIC_DIRECTORY;
import static com.sentaroh.android.SMBSync2.Constants.SYNC_IO_AREA_SIZE;

/** Storage bindings for ordinary file and archive tasks. Conflict selection stays with the caller. */
final class SyncThreadCopyFile {
    enum Target { INTERNAL, EXTERNAL, SMB }

    static Source local(SyncThreadWorkArea work, File file, boolean external) {
        return local(work, file, external, !external);
    }

    static Source local(SyncThreadWorkArea work, File file, boolean external, boolean scanOnDelete) {
        return new Source() {
            @Override public Stamp stat() throws IOException {
                if (!file.isFile()) throw new IOException(file.getPath());
                return new Stamp(file.length(), file.lastModified());
            }

            @Override public void remove() throws IOException {
                if (external) {
                    SafFile doc = SyncThread.findSafFile(work, file.getPath());
                    if (doc == null || !matches(work, doc.getUri(), file) || !doc.isFile() ||
                            !DocumentsContract.deleteDocument(work.context.getContentResolver(), doc.getUri()))
                        throw new IOException(file.getPath());
                } else {
                    if (!file.delete()) throw new IOException(file.getPath());
                    if (scanOnDelete) SyncThread.scanMediaFile(work, file.getPath());
                }
            }

            @Override public InputStream open() throws IOException {
                if (external && !file.getPath().startsWith(volume(work, file) + "/Android/data/")) {
                    // MediaStore can lag the mounted volume. Never create a missing source.
                    SafFile doc = SyncThread.findSafFile(work, file.getPath());
                    if (doc != null && !matches(work, doc.getUri(), file)) throw new IOException(file.getPath());
                    if (doc != null && doc.isFile()) {
                        if (doc.length() == file.length())
                            return work.context.getContentResolver().openInputStream(doc.getUri());
                        work.util.addLogMsg("W", work.context.getString(R.string.msgs_mirror_file_sdcard_info_not_reflect_media_store));
                    }
                }
                return new FileInputStream(file);
            }
        };
    }

    // On removable media the mounted File can still report zero bytes after
    // a provider write. Bind archive stat, EXIF, copy and delete to one document.
    static Source archiveSaf(SyncThreadWorkArea work, File file, SafFile doc) throws IOException {
        if (doc == null || !matches(work, doc.getUri(), file)) throw new IOException(file.getPath());
        ContentResolver resolver = work.context.getContentResolver();
        Uri uri = doc.getUri();
        return new Source() {
            @Override public Stamp stat() throws IOException {
                return documentStamp(resolver, uri);
            }

            @Override public InputStream open() throws IOException {
                return resolver.openInputStream(uri);
            }

            @Override public void remove() throws IOException {
                if (!DocumentsContract.deleteDocument(resolver, uri)) throw new IOException(file.getPath());
            }
        };
    }

    private static Stamp documentStamp(ContentResolver resolver, Uri uri) throws IOException {
        // SafFile.length() returns zero on query failure. Never mistake that for
        // a verified empty file, or a directory for a removable original.
        String[] columns = {Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED, Document.COLUMN_MIME_TYPE};
        try (Cursor row = resolver.query(uri, columns, null, null, null)) {
            if (row == null || !row.moveToFirst() || row.isNull(0) || row.isNull(1) || row.isNull(2)
                    || row.getLong(0) < 0 || Document.MIME_TYPE_DIR.equals(row.getString(2)))
                throw new IOException(Document.COLUMN_SIZE);
            return new Stamp(row.getLong(0), row.getLong(1));
        }
    }

    static Source remote(SyncThreadWorkArea work, JcifsFile file) {
        return remote(work, file, null);
    }

    static Source remote(SyncThreadWorkArea work, JcifsFile file, Stamp archiveStamp) {
        return new Source() {
            @Override public Stamp stat() throws IOException, JcifsException {
                // A directory listing's cached size and time cannot detect an in-flight change.
                JcifsFile fresh = new JcifsFile(file.getPath(), work.masterAuth);
                if (!fresh.exists() || !fresh.isFile()) throw new IOException(file.getName());
                return new Stamp(fresh.length(), fresh.getLastModified());
            }

            @Override public void remove() throws IOException, JcifsException {
                JcifsFile fresh = new JcifsFile(file.getPath(), work.masterAuth);
                if (!fresh.exists() || !fresh.isFile()) throw new IOException(file.getName());
                // This handle was opened after finishMove checked the source.
                // Check its own metadata too before issuing the SMB delete.
                if (archiveStamp != null) {
                    Stamp current = new Stamp(fresh.length(), fresh.getLastModified());
                    archiveStamp.verify(current, current.size);
                    if (!work.gp.syncThreadCtrl.isEnabled()) throw new IOException(file.getName());
                }
                fresh.delete();
            }

            @Override public InputStream open() throws JcifsException {
                return file.getInputStream();
            }
        };
    }

    private static String volume(SyncThreadWorkArea work, File file) {
        String sd = work.gp.safMgr.getSdcardRootPath();
        return file.getPath().startsWith(sd + "/") || file.getPath().equals(sd)
                ? sd : work.gp.safMgr.getUsbRootPath();
    }

    // Independently bind transfer reads and mutations to the exact
    // tree-relative document, including when the API 21 mount is an alias.
    static boolean matchesDocument(String root, String path, String rootId, String id) {
        if (path.equals(root)) return id.equals(rootId);
        return path.startsWith(root + "/") && id.equals(rootId + path.substring(root.length() + 1));
    }

    private static boolean matches(SyncThreadWorkArea work, Uri uri, File file) {
        if (uri == null) return false;
        String root = volume(work, file);
        SafFile tree = root.equals(work.gp.safMgr.getSdcardRootPath())
                ? work.gp.safMgr.getSdcardRootSafFile() : work.gp.safMgr.getUsbRootSafFile();
        return tree != null && tree.getUri().getAuthority().equals(uri.getAuthority())
                && DocumentsContract.getTreeDocumentId(tree.getUri()).equals(DocumentsContract.getTreeDocumentId(uri))
                && matchesDocument(root, file.getPath(), DocumentsContract.getDocumentId(tree.getUri()),
                        DocumentsContract.getDocumentId(uri));
    }

    private final SyncThreadWorkArea work;
    private final SyncTaskItem task;
    private final Target target;
    private final String path, parent, name;
    private final boolean direct;
    private boolean directStarted;

    SyncThreadCopyFile(SyncThreadWorkArea work, SyncTaskItem task, Target target, String path) {
        this.work = work;
        this.task = task;
        this.target = target;
        StorageBoundary.path(path);
        this.path = path;
        parent = path.substring(0, path.lastIndexOf('/'));
        name = path.substring(path.lastIndexOf('/') + 1);
        direct = target == Target.SMB && task.isSyncOptionDoNotUseRenameWhenSmbFileWrite();
    }

    int copy(Source source, String original, boolean replace, boolean move, String from) throws IOException {
        if (!work.gp.syncThreadCtrl.isEnabled()) return SyncTaskItem.SYNC_STATUS_CANCEL;
        if (!task.isSyncTestMode()) {
            boolean success = false;
            try {
                int attempts = Math.max(1, work.syncTaskRetryCount);
                Stamp initial = null;
                while (true) {
                    try {
                        if (initial == null) initial = source.stat();
                        success = attempt(source, initial, original, replace, move);
                        if (!success) return SyncTaskItem.SYNC_STATUS_CANCEL;
                        break;
                    } catch (JcifsException e) {
                        // Retry this transfer, never the enclosing MOVE comparison: a direct
                        // write may already have left a same-size but incomplete destination.
                        if (--attempts == 0 || !SyncThread.isRetryRequiredError(e.getNtStatus()))
                            throw new IOException(path, e);
                        if (SyncThreadSyncFile.waitRetryInterval(work) == SyncTaskItem.SYNC_STATUS_CANCEL)
                            return SyncTaskItem.SYNC_STATUS_CANCEL;
                        work.totalRetryCount++;
                    }
                }
            } catch (IOException e) {
                throw new IOException(work.context.getString(R.string.msgs_mirror_task_file_failed)
                        + " " + (e.getMessage() == null ? path : e.getMessage()), e);
            } catch (RuntimeException e) {
                // Providers may throw SecurityException or IllegalStateException on revoked grants.
                throw new IOException(path, e);
            } finally {
                if (!success && directStarted)
                    SyncThread.showMsg(work, true, task.getSyncTaskName(), "W", path, name,
                            work.context.getString(R.string.msgs_mirror_direct_write_incomplete));
            }
        }
        String sourceName = from.substring(from.lastIndexOf('/') + 1);
        if (move) recordDeletion(from, sourceName);
        if (!path.equals(original)) SyncThread.recordKeptBoth(work, task, original, parent, sourceName, path);
        work.totalCopyCount++;
        return SyncTaskItem.SYNC_STATUS_SUCCESS;
    }

    private void recordDeletion(String from, String sourceName) {
        work.totalDeleteCount++;
        SyncThread.showMsg(work, false, task.getSyncTaskName(), "I", from, sourceName,
                "", work.context.getString(R.string.msgs_mirror_task_file_deleted));
    }

    // MOVE also removes an unchanged source. A task may compare by time
    // alone, so "unchanged" is insufficient evidence after a partial write.
    int moveUnchanged(Source source, String from) throws IOException {
        if (!work.gp.syncThreadCtrl.isEnabled()) return SyncTaskItem.SYNC_STATUS_CANCEL;
        if (!task.isSyncTestMode()) {
            try {
                Stamp initial = source.stat();
                long bytes = target == Target.SMB ? new SmbFiles().length(name)
                        : new TransferCommit.LocalFiles(new File(parent)).length(name);
                if (target == Target.EXTERNAL) {
                    SafFile doc = SyncThread.findSafFile(work, path);
                    if (doc == null || !matches(work, doc.getUri(), new File(path)) || !doc.isFile())
                        throw new IOException(path);
                }
                if (initial.size == TransferCommit.UNKNOWN || bytes < 0) throw new IOException(path);
                if (!TransferCommit.finishMove(source, initial, bytes, work.gp.syncThreadCtrl::isEnabled))
                    return SyncTaskItem.SYNC_STATUS_CANCEL;
            } catch (JcifsException | RuntimeException e) {
                throw new IOException(path, e);
            }
        }
        recordDeletion(from, from.substring(from.lastIndexOf('/') + 1));
        return SyncTaskItem.SYNC_STATUS_SUCCESS;
    }

    private TransferCommit.Files destination() throws IOException, JcifsException {
        if (target == Target.SMB) {
            SyncThread.createDirectoryToSmb(work, task, parent, work.targetAuth);
            return new SmbFiles();
        } else if (target == Target.EXTERNAL) {
            return new SafFiles();
        } else {
            // Stage on the destination filesystem, including phase26's API 21 tier
            // where the guessed volume Android/data cache cannot be created.
            File dir = new File(parent);
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException(parent);
            return new TransferCommit.LocalFiles(dir) {
                @Override public void prepare(String leaf, long modified) {
                    if (isArchive() || work.lastModifiedIsFunctional) setTime(file(leaf), modified);
                }
            };
        }
    }

    int archive(Source source, Stamp listed, String from, boolean scanSource) throws IOException {
        long start = System.currentTimeMillis();
        try {
            int attempts = Math.max(1, work.syncTaskRetryCount);
            while (true) {
                try {
                    boolean moved = ArchiveCommit.move(source, listed, destination(), name, direct,
                            task.isSyncOptionUseSmallIoBuffer() ? 16 * 1024 - 1 : 2 * 1024 * 1024,
                            work.gp.syncThreadCtrl::isEnabled,
                            (count, size) -> {
                                if (size > 512 && count < size)
                                    SyncThread.showProgressMsg(work, task.getSyncTaskName(), name + " " +
                                            String.format(work.msgs_mirror_task_file_copying, count * 100 / size));
                            },
                            (bytes, deleted) -> {
                                directStarted = false;
                                work.totalCopyCount++;
                                work.totalTransferByte += bytes;
                                work.totalTransferTime += System.currentTimeMillis() - start;
                                if (deleted) work.totalDeleteCount++;
                                if (target != Target.SMB) scanArchive(path);
                                if (deleted && scanSource) scanArchive(from);
                            });
                    return moved ? SyncTaskItem.SYNC_STATUS_SUCCESS : SyncTaskItem.SYNC_STATUS_CANCEL;
                } catch (JcifsException e) {
                    // Only pre-publication failures can be retried. A direct create
                    // may already have left a partial file at the final name.
                    if (directStarted || --attempts == 0 || !SyncThread.isRetryRequiredError(e.getNtStatus()))
                        throw new IOException(path, e);
                    if (SyncThreadSyncFile.waitRetryInterval(work) == SyncTaskItem.SYNC_STATUS_CANCEL)
                        return SyncTaskItem.SYNC_STATUS_CANCEL;
                    work.totalRetryCount++;
                }
            }
        } catch (ArchiveCommit.Retained e) {
            throw new IOException(work.context.getString(R.string.msgs_mirror_archive_source_retained)
                    + " " + from + " → " + path, e);
        } catch (IOException | RuntimeException e) {
            throw new IOException(work.context.getString(R.string.msgs_mirror_task_file_failed)
                    + " " + from + " → " + path, e);
        } finally {
            if (directStarted)
                SyncThread.showMsg(work, true, task.getSyncTaskName(), "W", path, name,
                        work.context.getString(R.string.msgs_mirror_direct_write_incomplete));
        }
    }

    private void scanArchive(String file) {
        try {
            SyncThread.scanMediaFile(work, file);
        } catch (IllegalStateException e) {
            // Scanner disconnection after isConnected must not mask a retained source.
            work.util.addDebugMsg(1, "W", e.toString());
        }
    }

    private boolean attempt(Source source, Stamp initial, String original, boolean replace, boolean move) throws IOException, JcifsException {
        TransferCommit.Files files = destination();
        boolean small = target == Target.SMB && task.isSyncOptionUseSmallIoBuffer();
        long start = System.currentTimeMillis();
        long bytes = TransferCommit.copy(source, initial, files, name, direct, replace,
                small ? 16 * 1024 - 1 : SYNC_IO_AREA_SIZE, work.gp.syncThreadCtrl::isEnabled,
                (count, size) -> {
                    if (size > (small ? 64 * 1024 : 4 * 1024 * 1024) && count < size)
                        SyncThread.showProgressMsg(work, task.getSyncTaskName(), name + " " +
                                String.format(work.msgs_mirror_task_file_copying, count * 100 / size));
                });
        if (bytes == TransferCommit.CANCELLED) return false;
        directStarted = false;
        // No retry of a committed publication on a subsequent metadata error.
        try {
            long modified = target == Target.SMB ? new JcifsFile(path, work.targetAuth).getLastModified()
                    : new File(path).lastModified();
            long sourceTime = initial.modified;
            SafFile published = target == Target.EXTERNAL ? ((SafFiles) files).document(new File(path)) : null;
            if (!work.gp.syncThreadCtrl.isEnabled()) return false;
            if (move && !TransferCommit.finishMove(source, initial, bytes, work.gp.syncThreadCtrl::isEnabled))
                return false;
            if (target == Target.EXTERNAL) {
                work.lastWriteSafFile = published;
                work.lastWriteFile = new File(path);
            }
            if (work.lastModifiedIsFunctional) {
                if (target != Target.SMB)
                    SyncThread.deleteLocalFileLastModifiedEntry(work, work.currLastModifiedList, work.newLastModifiedList, path);
                // phase34: seed the kept slot even on functional targets so the
                // next change updates that slot instead of forking another copy.
                if (!path.equals(original)) {
                    SyncThread.addLastModifiedItem(work, work.currLastModifiedList, work.newLastModifiedList,
                            path, modified, sourceTime);
                    work.localFileLastModListModified = true;
                }
            } else if (!SyncThread.updateLocalFileLastModifiedList(work, work.currLastModifiedList,
                    work.newLastModifiedList, path, modified, sourceTime)) {
                SyncThread.addLastModifiedItem(work, work.currLastModifiedList, work.newLastModifiedList,
                        path, modified, sourceTime);
            }
            if (target != Target.SMB) SyncThread.scanMediaFile(work, path);
            work.totalTransferByte += bytes;
            work.totalTransferTime += System.currentTimeMillis() - start;
            return true;
        } catch (JcifsException e) {
            throw new IOException(path, e);
        }
    }

    // Archive has always attempted to preserve capture-file timestamps,
    // independently of ordinary sync's comparison and timestamp options.
    private boolean isArchive() {
        return SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE.equals(task.getSyncTaskType());
    }

    private void setTime(File file, long modified) {
        if ((isArchive() || !task.isSyncDoNotResetFileLastModified()) && !file.setLastModified(modified)) warnTime();
    }

    private void warnTime() {
        SyncThread.showMsg(work, false, task.getSyncTaskName(), "W", path, name,
                work.context.getString(R.string.msgs_mirror_file_set_last_modified_failed));
    }

    private final class SmbFiles implements TransferCommit.Files {
        private JcifsFile file(String leaf) throws IOException, JcifsException {
            return new JcifsFile(parent + "/" + leaf, work.targetAuth);
        }

        @Override public boolean exists(String leaf) throws IOException, JcifsException {
            JcifsFile f = file(leaf);
            if (!f.exists()) return false;
            if (!f.isFile()) throw new IOException(leaf);
            return true;
        }

        @Override public OutputStream openNew(String leaf) throws IOException, JcifsException {
            // jcifs 2.1.39 createNewFile uses FILE_OPEN_IF on SMB2. Acquire the
            // stream with FILE_CREATE instead, using the same auth and read sharing.
            // O_TRUNC would override O_EXCL in SmbFile.openUnshared.
            try {
                directStarted = direct;
                return file(leaf).getSmb214File().openOutputStream(false,
                        SmbConstants.O_CREAT | SmbConstants.O_EXCL | SmbConstants.O_WRONLY,
                        0, SmbConstants.FILE_SHARE_READ);
            } catch (SmbException e) {
                throw new JcifsException(e, e.getNtStatus(), e.getCause());
            }
        }

        @Override public OutputStream open(String leaf) throws IOException, JcifsException {
            directStarted = direct;
            return file(leaf).getOutputStream();
        }

        @Override public void prepare(String leaf, long modified) throws IOException {
            if (isArchive() || !task.isSyncDoNotResetFileLastModified()) {
                try {
                    file(leaf).setLastModified(modified);
                } catch (JcifsException e) {
                    warnTime();
                }
            }
        }

        @Override public long length(String leaf) throws IOException, JcifsException {
            JcifsFile f = file(leaf);
            if (!f.exists() || !f.isFile()) throw new IOException(leaf);
            return f.length();
        }

        @Override public boolean rename(String from, String to) throws IOException, JcifsException {
            file(from).renameTo(file(to)); // void, throws on refusal
            return true;
        }

        @Override public void remove(String leaf) throws IOException, JcifsException {
            JcifsFile f = file(leaf);
            if (!f.exists() || !f.isFile()) throw new IOException(leaf);
            f.delete();
        }
    }

    final class SafFiles extends TransferCommit.LocalFiles {
        private final ContentResolver resolver = work.context.getContentResolver();
        private final SafFile directory;
        private File cached;

        SafFiles() throws IOException {
            super(new File(parent));
            SyncThread.createDirectoryToExternalStorage(work, task, parent);
            directory = document(dir);
            if (!directory.isDirectory()) throw new IOException(parent);
        }

        private SafFile document(File f) throws IOException {
            SafFile doc = SyncThread.findSafFile(work, f.getPath());
            if (doc == null || !matches(work, doc.getUri(), f)) throw new IOException(f.getPath());
            return doc;
        }

        @Override public void create(String leaf) throws IOException {
            if (exists(leaf)) throw new IOException(leaf);
            if (Build.VERSION.SDK_INT >= 24 && (isArchive() || work.lastModifiedIsFunctional)) {
                // The app-specific cache is writable by File, so it can preserve
                // mtime. Move only the unique staging name, before touching target.
                File cache = new File(volume(work, dir), APP_SPECIFIC_DIRECTORY + "/cache");
                if (!cache.isDirectory() && !cache.mkdirs()) throw new IOException(cache.getPath());
                cached = new File(cache, leaf);
                if (!cached.createNewFile()) throw new IOException(leaf);
            } else {
                Uri created = DocumentsContract.createDocument(resolver, directory.getUri(), "", leaf);
                if (!matches(work, created, file(leaf))) throw new IOException(leaf);
            }
        }

        @Override public OutputStream open(String leaf) throws IOException {
            if (cached != null) return new FileOutputStream(cached);
            return resolver.openOutputStream(document(file(leaf)).getUri());
        }

        @Override public void prepare(String leaf, long modified) throws IOException {
            if (Build.VERSION.SDK_INT >= 24 && cached != null) {
                setTime(cached, modified);
                moveCached(cached);
                cached = null;
            }
        }

        void moveCached(File stage) throws IOException {
            String leaf = stage.getName();
            if (Build.VERSION.SDK_INT < 24 || exists(leaf)) throw new IOException(leaf);
            Uri moved = DocumentsContract.moveDocument(resolver, document(stage).getUri(),
                    document(stage.getParentFile()).getUri(), directory.getUri());
            if (!matches(work, moved, file(leaf))) throw new IOException(leaf);
        }

        @Override public long length(String leaf) throws IOException {
            if (!isArchive() && !SyncTaskItem.SYNC_FOLDER_TYPE_ZIP.equals(task.getTargetFolderType()))
                return super.length(leaf);
            return documentStamp(resolver, document(file(leaf)).getUri()).size;
        }

        @Override public boolean rename(String from, String to) throws IOException {
            // SafFile.moveTo can swallow an inner rename failure. Check the actual
            // returned document URI as providers may disambiguate names.
            Uri renamed = DocumentsContract.renameDocument(resolver, document(file(from)).getUri(), to);
            return matches(work, renamed, file(to)) && exists(to) && !exists(from);
        }

        @Override public void remove(String leaf) throws IOException {
            if (cached != null && cached.getName().equals(leaf)) {
                if (!cached.delete()) throw new IOException(leaf);
            } else if (!DocumentsContract.deleteDocument(resolver, document(file(leaf)).getUri())) {
                throw new IOException(leaf);
            }
        }
    }
}
