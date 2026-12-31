package com.sentaroh.android.SMBSync2;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;

import com.sentaroh.android.Utilities.SafFile;
import com.sentaroh.android.Utilities.SafManager;
import com.sentaroh.smbsync2.sync.StorageBoundary;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.UUID;

/** Removable volumes through Android 10 need the original tree grant for every mutation. */
final class ExternalProfileFiles extends AutosaveRotation.Files {
    private final ContentResolver resolver;
    private final Uri parent;

    static AutosaveRotation.Files directory(Context context, GlobalParameters gp, File dir, boolean create) throws IOException {
        if (context == null) return new AutosaveRotation.Files(); // JVM preview
        String path = dir.getPath();
        SafManager manager = gp.safMgr;
        AutosaveRotation.Volume volume = AutosaveRotation.volume(path, gp.internalRootDirectory,
                manager.getSdcardRootPath(), manager.getUsbRootPath(), Build.VERSION.SDK_INT);
        if (volume == AutosaveRotation.Volume.FILE || volume == AutosaveRotation.Volume.MISSING) {
            AutosaveRotation.Files files = new AutosaveRotation.Files();
            if (volume == AutosaveRotation.Volume.MISSING) {
                File root = privateRoot(context, dir);
                if (root == null && create) throw new IOException();
                if (root != null) {
                    // Android aliases the primary user's private directory. Resolve
                    // only the trusted app root, never a symlink below it.
                    File canonicalRoot = root.getCanonicalFile();
                    files = new AutosaveRotation.Files() {
                        @Override boolean canonical(File file) throws IOException {
                            String suffix = file.getPath().substring(root.getPath().length());
                            return file.getCanonicalFile().equals(new File(canonicalRoot.getPath() + suffix));
                        }
                    };
                }
            }
            if (create && (!dir.isAbsolute() || !files.canonical(dir)
                    || (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()))) throw new IOException();
            return files;
        }

        boolean sd = volume == AutosaveRotation.Volume.SD;
        SafFile tree = sd ? manager.getSdcardRootSafFile() : manager.getUsbRootSafFile();
        StorageBoundary.safRoot(tree, sd ? manager.getSdcardUuid() : manager.getUsbUuid());
        // SafManager also checks each child ID against its parent and the exact volume.
        SafFile folder;
        if (create) folder = sd ? manager.createSdcardDirectory(path) : manager.createUsbDirectory(path);
        else folder = sd ? manager.findSdcardItem(path) : manager.findUsbItem(path);
        if (folder == null || !folder.isDirectory()) throw new IOException();
        return new ExternalProfileFiles(context.getContentResolver(), folder.getUri());
    }

    private static File privateRoot(Context context, File dir) {
        for (File root : new File[]{context.getFilesDir(), context.getCacheDir()}) {
            if (dir.equals(root) || dir.getPath().startsWith(root.getPath() + "/")) return root;
        }
        return null;
    }

    private ExternalProfileFiles(ContentResolver resolver, Uri parent) {
        this.resolver = resolver;
        this.parent = parent;
    }

    private Uri child(File file) {
        String id = DocumentsContract.getDocumentId(parent);
        return DocumentsContract.buildDocumentUriUsingTree(parent,
                id + (id.endsWith(":") ? "" : "/") + file.getName());
    }

    // Android 10 scoped storage can grant the tree while hiding File metadata.
    // Use document IDs throughout. A provider failure is never an empty folder.
    @Override File[] list(File dir) throws IOException {
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(parent, DocumentsContract.getDocumentId(parent));
        ArrayList<File> files = new ArrayList<>();
        try (Cursor rows = resolver.query(children, new String[]{Document.COLUMN_DOCUMENT_ID,
                Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
            if (rows == null) throw new IOException();
            while (rows.moveToNext()) {
                String name = rows.getString(1);
                File file = new File(dir, name);
                if (!dir.equals(file.getParentFile()) || !file.getName().equals(name) || name.equals(".")
                        || name.equals("..") || !DocumentsContract.getDocumentId(child(file)).equals(rows.getString(0)))
                    throw new IOException();
                files.add(file);
            }
        }
        return files.toArray(new File[0]);
    }

    @Override boolean exists(File file) throws IOException {
        for (File item : list(file.getParentFile())) if (item.equals(file)) return true;
        return false;
    }

    @Override boolean regular(File file) throws IOException {
        Uri uri = child(file);
        try (Cursor row = resolver.query(uri, new String[]{Document.COLUMN_DOCUMENT_ID, Document.COLUMN_MIME_TYPE},
                null, null, null)) {
            if (row == null || !row.moveToFirst() || !DocumentsContract.getDocumentId(uri).equals(row.getString(0))
                    || row.isNull(1)) throw new IOException();
            return !Document.MIME_TYPE_DIR.equals(row.getString(1));
        }
    }

    static ProfileInput input(Context context, GlobalParameters gp, File file) throws IOException {
        AutosaveRotation.Files files = directory(context, gp, file.getParentFile(), false);
        if (!files.regular(file)) throw new java.io.FileNotFoundException();
        InputStream stream = files.read(file);
        if (stream == null) throw new IOException();
        return new ProfileInput(stream);
    }

    static boolean present(Context context, GlobalParameters gp, File file) {
        try {
            return directory(context, gp, file.getParentFile(), false).exists(file);
        } catch (IOException | RuntimeException failure) {
            return false; // No overwrite authority. Publication still requires an exclusive name.
        }
    }

    @Override File stage(File dir) throws IOException {
        File stage = new File(dir, ".smbsync2-" + UUID.randomUUID() + ".tmp");
        Uri created = DocumentsContract.createDocument(resolver, parent, "application/octet-stream", stage.getName());
        if (created == null) throw new IOException();
        if (!child(stage).equals(created)) throw new AutosaveRotation.CleanupFailure();
        return stage;
    }

    @Override OutputStream open(File file) throws IOException {
        return resolver.openOutputStream(child(file), "wt");
    }

    @Override InputStream read(File file) throws IOException {
        return resolver.openInputStream(child(file));
    }

    @Override void move(File from, File to) throws IOException {
        if (exists(to)) throw new IOException();
        Uri moved = DocumentsContract.renameDocument(resolver, child(from), to.getName());
        if (moved == null) throw new IOException();
        // A provider may silently add a suffix. Never delete an unexpected ID.
        if (!child(to).equals(moved)) throw new AutosaveRotation.CleanupFailure();
    }

    @Override boolean delete(File file) throws IOException {
        return DocumentsContract.deleteDocument(resolver, child(file));
    }
}
