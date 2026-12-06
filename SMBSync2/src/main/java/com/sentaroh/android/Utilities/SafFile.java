package com.sentaroh.android.Utilities;

import java.io.FileNotFoundException;
import java.util.ArrayList;

import android.annotation.TargetApi;
import android.content.ContentProviderClient;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.RemoteException;
import android.provider.DocumentsContract;
import android.text.TextUtils;

import com.sentaroh.android.Utilities.Slf4jCompat.Logger;
import com.sentaroh.android.Utilities.Slf4jCompat.LoggerFactory;

/**
 * Source port of the Utilities-1.0.19 aar's SafFile (phase18 Stage B SAF
 * cluster): the DocumentsProvider-backed facade over tree-grant SAF Uris
 * (physical SD/USB volumes). Recovered from the pre-strip aar bytecode
 * (CFR + javap -c exception tables; census at
 * .opencode/plans/v2/notes/phase18-census.md).
 *
 * Upstream quirks FROZEN verbatim (bytecode-verified, do not "fix"):
 * - deleteIfExists() delegates to the private ContentProviderClient
 *   overload and DISCARDS its result — the public no-arg method ALWAYS
 *   returns false (bytecode pop + iconst_0 ireturn). SyncThreadArchiveFile
 *   treats it as best-effort-ignore.
 * - renameTo(String) ignores the new-document Uri DocumentsContract
 *   returns — true on no-exception regardless (astore + iconst_1 ireturn).
 * - moveTo(to_file) mutates mUri to the move result and renames only when
 *   names differ (delete-after-exists dance); the inner rename failure
 *   path logs debug only when the destination no longer exists.
 * - The DocumentsContract METHOD_/EXTRA_/PATH_/PARAM_ constant table is
 *   private here exactly as in the aar; column/projection literals stay
 *   raw strings exactly as the bytecode references them. SafFileTest pins
 *   every constant value so the port cannot drift.
 *
 * The operative DocumentsProvider surface (every frame call) is
 * DEVICE-gated: T1 smoke + the T3-UNVERIFIED row for physical SD/USB
 * volume behaviour (no JVM oracle can drive a ContentProviderClient).
 */
public class SafFile {
    private Context mContext = null;
    private Uri mUri = null;
    private String mPath = "";
    private String mDocName = null;
    private SafFile mParentFile = null;
    private ArrayList<String> msg_array = new ArrayList<String>();
    private static Logger slf4jLog = LoggerFactory.getLogger(SafFile.class);
    private String mLastErrorMessage = "";

    private static final String METHOD_CREATE_DOCUMENT = "android:createDocument";
    private static final String METHOD_RENAME_DOCUMENT = "android:renameDocument";
    private static final String METHOD_DELETE_DOCUMENT = "android:deleteDocument";
    private static final String METHOD_COPY_DOCUMENT = "android:copyDocument";
    private static final String METHOD_MOVE_DOCUMENT = "android:moveDocument";
    private static final String METHOD_IS_CHILD_DOCUMENT = "android:isChildDocument";
    private static final String METHOD_REMOVE_DOCUMENT = "android:removeDocument";
    private static final String METHOD_UPLOAD_DOCUMENT = "android:uploadDocument";
    private static final String METHOD_COMPRESS_DOCUMENT = "android:compressDocument";
    private static final String METHOD_UNCOMPRESS_DOCUMENT = "android:uncompressDocument";

    private static final String EXTRA_PARENT_URI = "parentUri";
    private static final String EXTRA_URI = "uri";
    private static final String EXTRA_UPLOAD_URI = "upload_uri";
    private static final String EXTRA_THUMBNAIL_SIZE = "thumbnail_size";
    private static final String EXTRA_DOCUMENT_TO = "document_to";
    private static final String EXTRA_DELETE_AFTER = "delete_after";
    private static final String EXTRA_DOCUMENTS_COMPRESS = "documents_compress";
    private static final String EXTRA_DOCUMENTS_UNCOMPRESS = "documents_uncompress";
    private static final String EXTRA_TARGET_URI = "android.content.extra.TARGET_URI";

    private static final String PATH_ROOT = "root";
    private static final String PATH_RECENT = "recent";
    private static final String PATH_DOCUMENT = "document";
    private static final String PATH_CHILDREN = "children";
    private static final String PATH_SEARCH = "search";
    private static final String PATH_TREE = "tree";

    private static final String PARAM_QUERY = "query";
    private static final String PARAM_MANAGE = "manage";

    static class SafFileListInfo {
        public String doc_id = null;
        public String doc_name = null;
        public String doc_type = null;
        public boolean can_read = false;
        public boolean can_write = false;
        public long doc_last_modified = 0;
        public long doc_length = 0;
    }

    private void putDebugMessage(String msg) {
        slf4jLog.debug(msg);
    }

    private void putInfoMessage(String msg) {
        slf4jLog.info(msg);
    }

    private void putErrorMessage(String msg) {
        mLastErrorMessage = msg;
        slf4jLog.error(msg);
    }

    public String getLastErrorMessage() {
        String em = mLastErrorMessage;
        mLastErrorMessage = "";
        return em;
    }

    public SafFile(Context context, Uri uri) {
        mContext = context;
        mUri = uri;
        mDocName = queryForString(mContext, mUri, "_display_name", null);
        mPath = "/" + uri.getPath().substring(uri.getPath().lastIndexOf(":") + 1);
    }

    public SafFile(Context context, Uri uri, String name) {
        mContext = context;
        mUri = uri;
        mDocName = name;
        mPath = "/" + uri.getPath().substring(uri.getPath().lastIndexOf(":") + 1);
    }

    public void setParentFile(SafFile parent) {
        mParentFile = parent;
    }

    public SafFile getParentFile() {
        return mParentFile;
    }

    public String getPath() {
        return mPath;
    }

    public static SafFile fromTreeUri(Context context, Uri treeUri) {
        return new SafFile(context, prepareTreeUri(treeUri));
    }

    public static Uri prepareTreeUri(Uri treeUri) {
        return DocumentsContract.buildDocumentUriUsingTree(treeUri,
                DocumentsContract.getTreeDocumentId(treeUri));
    }

    @Override
    public String toString() {
        String result = "Name=" + mDocName + ", Uri=" + mUri.toString();
        if (mParentFile != null) {
            result = result + ", ParentUri=" + mParentFile.getUri().toString();
        }
        return result;
    }

    public SafFile createFile(String mimeType, String displayName) {
        long b_time = System.currentTimeMillis();
        Uri result = null;
        try {
            result = DocumentsContract.createDocument(mContext.getContentResolver(),
                    mUri, mimeType, displayName);
        } catch (Exception e) {
            StackTraceElement[] st = e.getStackTrace();
            String stm = "";
            for (int i = 0; i < st.length; i++) {
                stm = stm + "\n at " + st[i].getClassName() + "." + st[i].getMethodName() +
                        "(" + st[i].getFileName() + ":" + st[i].getLineNumber() + ")";
            }
            putErrorMessage("SafFile#createFile Failed to create file, Error=" + e.getMessage() + stm);
        }
        SafFile saf = null;
        if (result != null) {
            saf = new SafFile(mContext, result);
        }
        if (slf4jLog.isDebugEnabled()) {
            slf4jLog.debug("createFile elapsed=" + (System.currentTimeMillis() - b_time));
        }
        return saf;
    }

    public SafFile createFile(ContentProviderClient cpc, String mimeType, String displayName) {
        long b_time = System.currentTimeMillis();
        Uri result = null;
        try {
            result = createDocument(cpc, mUri, mimeType, displayName);
        } catch (Exception e) {
            StackTraceElement[] st = e.getStackTrace();
            String stm = "";
            for (int i = 0; i < st.length; i++) {
                stm = stm + "\n at " + st[i].getClassName() + "." + st[i].getMethodName() +
                        "(" + st[i].getFileName() + ":" + st[i].getLineNumber() + ")";
            }
            putErrorMessage("SafFile#createFile Failed to create file, Error=" + e.getMessage() + stm);
        }
        SafFile saf = null;
        if (result != null) {
            saf = new SafFile(mContext, result);
        }
        if (slf4jLog.isDebugEnabled()) {
            slf4jLog.debug("createFile elapsed=" + (System.currentTimeMillis() - b_time));
        }
        return saf;
    }

    private static Uri createDocument(ContentProviderClient client, Uri parentDocumentUri,
                                     String mimeType, String displayName) throws RemoteException {
        Bundle in = new Bundle();
        in.putParcelable(EXTRA_URI, parentDocumentUri);
        in.putString("mime_type", mimeType);
        in.putString("_display_name", displayName);
        Bundle out = client.call(METHOD_CREATE_DOCUMENT, null, in);
        return (Uri) out.getParcelable(EXTRA_URI);
    }

    public SafFile createDirectory(String displayName) {
        Uri result = null;
        try {
            result = DocumentsContract.createDocument(mContext.getContentResolver(),
                    mUri, "vnd.android.document/directory", displayName);
        } catch (Exception e) {
            StackTraceElement[] st = e.getStackTrace();
            String stm = "";
            for (int i = 0; i < st.length; i++) {
                stm = stm + "\n at " + st[i].getClassName() + "." + st[i].getMethodName() +
                        "(" + st[i].getFileName() + ":" + st[i].getLineNumber() + ")";
            }
            putErrorMessage("SafFile#createDirectory Failed to create directory, Error=" + e.getMessage() + stm);
        }
        if (result != null) {
            return new SafFile(mContext, result);
        } else {
            return null;
        }
    }

    public Uri getUri() {
        return mUri;
    }

    public String getName() {
        return mDocName;
    }

    public String getType() {
        String rawType = getRawType(mContext, mUri);
        if ("vnd.android.document/directory".equals(rawType)) {
            return null;
        }
        return rawType;
    }

    private String getRawType(Context context, Uri uri) {
        return queryForString(context, uri, "mime_type", null);
    }

    public boolean isDirectory() {
        return "vnd.android.document/directory".equals(getRawType(mContext, mUri));
    }

    public boolean isFile() {
        final String type = getRawType(mContext, mUri);
        return !"vnd.android.document/directory".equals(type) && !TextUtils.isEmpty(type);
    }

    public long lastModified() {
        return queryForLong(mContext, mUri, "last_modified", 0);
    }

    public long length() {
        return queryForLong(mContext, mUri, "_size", 0);
    }

    public boolean canRead() {
        if (mUri.getEncodedPath().endsWith(".android_secure")) {
            return false;
        }
        if (mContext.checkCallingOrSelfUriPermission(mUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return !TextUtils.isEmpty(getRawType(mContext, mUri));
    }

    public boolean canWrite() {
        if (mUri.getEncodedPath().endsWith(".android_secure")) {
            return false;
        }
        if (mContext.checkCallingOrSelfUriPermission(mUri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        String type = getRawType(mContext, mUri);
        int flags = queryForInt(mContext, mUri, "flags", 0);
        if (TextUtils.isEmpty(type)) {
            return false;
        }
        if ((flags & 4) != 0) {
            return true;
        }
        if ("vnd.android.document/directory".equals(type) && (flags & 8) != 0) {
            return true;
        }
        return !TextUtils.isEmpty(type) && (flags & 2) != 0;
    }

    public boolean deleteIfExists() {
        boolean exists = false;
        boolean delete_success = false;
        ContentProviderClient client = null;
        try {
            client = mContext.getContentResolver().acquireContentProviderClient(getUri().getAuthority());
            deleteIfExists(client);
        } finally {
            if (client != null) {
                client.release();
            }
        }
        return delete_success;
    }

    private boolean deleteIfExists(ContentProviderClient client) {
        boolean exists = false;
        boolean delete_success = false;
        Cursor c = null;
        try {
            c = client.query(mUri, new String[] {"document_id"}, null, null, null);
            exists = c.getCount() > 0;
        } catch (Exception e) {
        } finally {
            closeQuietly(c);
        }
        if (exists) {
            try {
                Bundle in = new Bundle();
                in.putParcelable(EXTRA_URI, getUri());
                client.call(METHOD_DELETE_DOCUMENT, null, in);
                delete_success = true;
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        return delete_success;
    }

    public boolean delete() {
        try {
            return DocumentsContract.deleteDocument(mContext.getContentResolver(), mUri);
        } catch (FileNotFoundException e) {
            return false;
        }
    }

    public boolean exists() {
        ContentResolver resolver = mContext.getContentResolver();
        Cursor c = null;
        boolean exists = false;
        try {
            c = resolver.query(mUri, new String[] {"document_id"}, null, null, null);
            exists = c.getCount() > 0;
            return exists;
        } catch (Exception e) {
            boolean rv = false;
            return rv;
        } finally {
            closeQuietly(c);
        }
    }

    public SafFile[] listFiles() {
        ArrayList<SafFileListInfo> result = listDocUris(mContext, mUri);
        SafFile[] resultFiles = new SafFile[result.size()];
        for (int i = 0; i < result.size(); i++) {
            Uri childlen_uri = DocumentsContract.buildDocumentUriUsingTree(mUri, result.get(i).doc_id);
            resultFiles[i] = new SafFile(mContext, childlen_uri, result.get(i).doc_name);
            resultFiles[i].setParentFile(this);
        }
        return resultFiles;
    }

    public String[] list() {
        ArrayList<SafFileListInfo> result = listDocUris(mContext, mUri);
        String[] resultFiles = new String[result.size()];
        for (int i = 0; i < result.size(); i++) {
            resultFiles[i] = getName() + "/" + result.get(i).doc_name;
        }
        return resultFiles;
    }

    public SafFile findFile(ContentProviderClient cpc, String name) {
        long b_time = System.currentTimeMillis();
        final Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                mUri, DocumentsContract.getDocumentId(mUri));
        SafFile result = null;
        Cursor c = null;
        try {
            c = cpc.query(childrenUri, new String[] {"document_id", "_display_name"},
                    "_display_name=?", new String[] {name}, "_display_name ASC");
            while (c.moveToNext()) {
                String doc_name = c.getString(1);
                if (!doc_name.equalsIgnoreCase(name)) continue;
                String doc_id = c.getString(0);
                Uri documentUri = DocumentsContract.buildDocumentUriUsingTree(mUri, doc_id);
                result = new SafFile(mContext, documentUri, doc_name);
                break;
            }
        } catch (Exception e) {
            StackTraceElement[] st = e.getStackTrace();
            String stm = "";
            for (int i = 0; i < st.length; i++) {
                stm = stm + "\n at " + st[i].getClassName() + "." + st[i].getMethodName() +
                        "(" + st[i].getFileName() + ":" + st[i].getLineNumber() + ")";
            }
            putErrorMessage("SafFile#findFile Failed to Query, Error=" + e.getMessage() + stm);
        } finally {
            closeQuietly(c);
        }
        return result;
    }

    private ArrayList<SafFileListInfo> listDocUris(Context context, Uri uri) {
        ContentResolver resolver = context.getContentResolver();
        Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                uri, DocumentsContract.getDocumentId(uri));
        ArrayList<SafFileListInfo> results = new ArrayList<SafFileListInfo>();
        Cursor c = null;
        try {
            c = resolver.query(childrenUri, new String[] {"document_id", "_display_name"},
                    null, null, null);
            while (c.moveToNext()) {
                String documentId = c.getString(0);
                String documentName = c.getString(1);
                SafFileListInfo info = new SafFileListInfo();
                info.doc_name = documentName;
                info.doc_id = documentId;
                results.add(info);
            }
        } catch (Exception e) {
            StackTraceElement[] st = e.getStackTrace();
            String stm = "";
            for (int i = 0; i < st.length; i++) {
                stm = stm + "\n at " + st[i].getClassName() + "." + st[i].getMethodName() +
                        "(" + st[i].getFileName() + ":" + st[i].getLineNumber() + ")";
            }
            putErrorMessage("SafFile#listDocUris Failed to Query, Error=" + e.getMessage() + stm);
        } finally {
            closeQuietly(c);
        }
        return results;
    }

    public boolean renameTo(String displayName) {
        Uri result = null;
        try {
            result = DocumentsContract.renameDocument(mContext.getContentResolver(), mUri, displayName);
            return true;
        } catch (FileNotFoundException e) {
            putErrorMessage("renameTo rename failed, msg=" + e.getMessage());
            return false;
        }
    }

    @TargetApi(24)
    public boolean moveTo(SafFile to_file) {
        // Callers guard with Build.VERSION.SDK_INT>=24 (all 7 app sites,
        // member-diff-verified at port time) — DocumentsContract
        // .moveDocument is API 24+; on older levels the dispatching
        // *SetLastMod path is never entered. The upstream aar carried
        // the same contract without the annotation (library bytecode
        // was lint-invisible); the port makes it explicit.
        Uri move_result = null;
        try {
            if (slf4jLog.isDebugEnabled()) {
                putDebugMessage("moveTo mUri=" + mUri.getPath() + ", to_file=" + to_file.getUri().getPath());
            }
            this.mUri = move_result = DocumentsContract.moveDocument(mContext.getContentResolver(),
                    mUri, getParentFile().getUri(), to_file.getParentFile().getUri());
            if (this.mUri != null) {
                if (slf4jLog.isDebugEnabled()) {
                    putDebugMessage("moveTo result=" + mUri.getPath());
                }
                Uri rename_result = move_result;
                if (!getName().equalsIgnoreCase(to_file.getName())) {
                    if (to_file.exists()) {
                        to_file.delete();
                    }
                    try {
                        rename_result = DocumentsContract.renameDocument(mContext.getContentResolver(),
                                mUri, to_file.getName());
                    } catch (Exception e) {
                        if (!to_file.exists() && slf4jLog.isDebugEnabled()) {
                            putDebugMessage("moveTo rename result=" + rename_result.getPath());
                        }
                    }
                }
                return true;
            } else {
                putErrorMessage("moveTo move failed, to=" + to_file);
                return false;
            }
        } catch (FileNotFoundException e) {
            putErrorMessage("moveTo move failed, msg=" + e.getMessage());
            return false;
        }
    }

    private static void deleteDocument(ContentProviderClient client, Uri documentUri) throws RemoteException {
        Bundle in = new Bundle();
        in.putParcelable(EXTRA_URI, documentUri);
        client.call(METHOD_DELETE_DOCUMENT, null, in);
    }

    private static Uri moveDocument(ContentProviderClient client, Uri sourceDocumentUri,
                                   Uri sourceParentDocumentUri, Uri targetParentDocumentUri) throws RemoteException {
        Bundle in = new Bundle();
        in.putParcelable(EXTRA_URI, sourceDocumentUri);
        in.putParcelable(EXTRA_PARENT_URI, sourceParentDocumentUri);
        in.putParcelable(EXTRA_TARGET_URI, targetParentDocumentUri);
        Bundle out = client.call(METHOD_MOVE_DOCUMENT, null, in);
        return (Uri) out.getParcelable(EXTRA_URI);
    }

    private static Uri renameDocument(ContentProviderClient client, Uri documentUri,
                                     String displayName) throws RemoteException {
        Bundle in = new Bundle();
        in.putParcelable(EXTRA_URI, documentUri);
        in.putString("_display_name", displayName);
        Bundle out = client.call(METHOD_RENAME_DOCUMENT, null, in);
        Uri outUri = (Uri) out.getParcelable(EXTRA_URI);
        if (outUri != null) {
            return outUri;
        } else {
            return documentUri;
        }
    }

    private String queryForString(Context context, Uri self, String column, String defaultValue) {
        final ContentResolver resolver = context.getContentResolver();
        String result;
        Cursor c = null;
        try {
            c = resolver.query(self, new String[] {column}, null, null, null);
            if (c.moveToFirst() && !c.isNull(0)) {
                result = c.getString(0);
            } else {
                result = defaultValue;
            }
        } catch (Exception e) {
            putErrorMessage("SafFile#queryForString Failed to Query, Error=" + e.getMessage());
            result = defaultValue;
        } finally {
            closeQuietly(c);
        }
        return result;
    }

    private int queryForInt(Context context, Uri self, String column, int defaultValue) {
        return (int) queryForLong(context, self, column, defaultValue);
    }

    private long queryForLong(Context context, Uri self, String column, long defaultValue) {
        final ContentResolver resolver = context.getContentResolver();
        long result;
        Cursor c = null;
        try {
            c = resolver.query(self, new String[] {column}, null, null, null);
            if (c.moveToFirst() && !c.isNull(0)) {
                result = c.getLong(0);
            } else {
                result = defaultValue;
            }
        } catch (Exception e) {
            putErrorMessage("SafFile#queryForLong Failed to Query, Error=" + e.getMessage());
            result = defaultValue;
        } finally {
            closeQuietly(c);
        }
        return result;
    }

    private static void closeQuietly(AutoCloseable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (RuntimeException rethrown) {
                throw rethrown;
            } catch (Exception ignored) {
            }
        }
    }
}
