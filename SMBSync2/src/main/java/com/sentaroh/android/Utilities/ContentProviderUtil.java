package com.sentaroh.android.Utilities;

import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.sentaroh.android.Utilities.Slf4jCompat.Logger;
import com.sentaroh.android.Utilities.Slf4jCompat.LoggerFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Source port of the Utilities-1.0.19 aar's ContentProviderUtil
 * (phase22 Stage F stray cluster). Recovered from the pre-strip aar
 * bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase22-census.md). No app call site
 * today; the FQCN ports now so the aar can die at phase24.
 *
 * Upstream quirks FROZEN verbatim (do NOT "fix"):
 * - the final debug line dereferences tlf BEFORE the null check —
 *   an unrecognized content:// URI that matches none of the scheme
 *   branches leaves tlf null and takes the latent NPE. Shipped
 *   behaviour kept; a guard would change observable behaviour;
 * - getIdFromUri mixes lastIndexOf(':') with indexOf(':') in one
 *   expression — for a path segment containing two colons the two
 *   disagree (off-by-one strip). Frozen;
 * - clearCacheFile deletes every cache entry then mkdirs the same
 *   path (idempotent delete-all contract);
 * - 0x100000 (1 MiB) copy buffer;
 * - empty catch blocks throughout (parse/query failures collapse
 *   to the -1/default path).
 *
 * Provider behaviour is DEVICE-gated (real Media/Downloads
 * providers): the JVM pins are the census ldc constants + this
 * class's static surface.
 */
public class ContentProviderUtil {
    private static Logger slf4jLog = LoggerFactory.getLogger(ContentProviderUtil.class);

    // NewApi: verbatim upstream; Range: getColumnIndex may answer -1 —
    // the aar shipped both latents; no guards introduced (they would
    // change shipped behaviour; phase18 documented-suppression
    // precedent)
    @SuppressLint({"NewApi", "Range"})
    public static String getFilePath(Context c, String cache_dir, Uri content_uri) {
        Cursor cursor;
        if (content_uri == null) {
            return null;
        }
        String[] column = new String[]{"_id", "_data", "_display_name"};
        String cd = cache_dir;
        File tlf = null;
        slf4jLog.debug("getFilePath Uri=" + content_uri.toString());
        if ("file".equals(content_uri.getScheme())) {
            tlf = new File(content_uri.getPath());
        } else if (content_uri.toString().startsWith("content://media/external/")) {
            ContentResolver resolver = c.getContentResolver();
            Cursor cursor2 = resolver.query(content_uri, column, null, null, null);
            if (cursor2.moveToFirst()) {
                String path = cursor2.getString(cursor2.getColumnIndex("_data"));
                tlf = new File(path);
            }
            cursor2.close();
        } else if (content_uri.toString().startsWith("content://com.android.providers.downloads.documents")) {
            String id = ContentProviderUtil.getIdFromUri(content_uri);
            long uri_id = -1L;
            try {
                uri_id = Long.valueOf(id);
            } catch (Exception exception) {
                // empty catch block — frozen upstream shape
            }
            if (uri_id == -1L) {
                return null;
            }
            Uri contentUri = ContentUris.withAppendedId(Uri.parse("content://downloads/public_downloads"), uri_id);
            String sel = "_id=?";
            Cursor cursor3 = c.getContentResolver().query(contentUri, column, sel, new String[]{id}, null);
            int columnIndex = cursor3.getColumnIndex(column[1]);
            if (cursor3.moveToFirst()) {
                String path = cursor3.getString(columnIndex);
                tlf = new File(path);
            }
            cursor3.close();
        } else if (content_uri.toString().startsWith("content://downloads/all_downloads")) {
            String id = ContentProviderUtil.getIdFromUri(content_uri);
            long uri_id = -1L;
            try {
                uri_id = Long.valueOf(id);
            } catch (Exception exception) {
                // empty catch block — frozen upstream shape
            }
            if (uri_id == -1L) {
                return null;
            }
            Uri contentUri = ContentUris.withAppendedId(Uri.parse("content://downloads/all_downloads"), Long.valueOf(id));
            String sel = "_id=?";
            Cursor cursor4 = c.getContentResolver().query(contentUri, column, sel, new String[]{id}, null);
            int columnIndex = cursor4.getColumnIndex(column[1]);
            if (cursor4.moveToFirst()) {
                try {
                    String path = cursor4.getString(columnIndex);
                    tlf = new File(path);
                } catch (Exception path) {
                    // empty catch block — frozen upstream shape
                }
            }
            cursor4.close();
        } else if (content_uri.toString().startsWith("content://")
                && (cursor = c.getContentResolver().query(content_uri, column, null, null, null)) != null) {
            if (cursor.moveToFirst()) {
                String t_file_name = cursor.getString(cursor.getColumnIndex("_display_name"));
                String t_file_path = null;
                try {
                    t_file_path = cursor.getString(cursor.getColumnIndex("_data"));
                } catch (Exception contentUri2) {
                    // empty catch block — frozen upstream shape
                }
                if (t_file_path != null && !t_file_path.equals("")) {
                    tlf = new File(t_file_path);
                } else {
                    ContentProviderUtil.clearCacheFile(cd);
                    String file_name = t_file_name == null ? "attachedFile" : t_file_name;
                    tlf = new File(cd + file_name);
                    try {
                        InputStream is = c.getContentResolver().openInputStream(content_uri);
                        FileOutputStream fos = new FileOutputStream(tlf);
                        byte[] buff = new byte[0x100000];
                        int rc = is.read(buff);
                        while (rc > 0) {
                            fos.write(buff, 0, rc);
                            rc = is.read(buff);
                        }
                        fos.flush();
                        fos.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }
            cursor.close();
        }
        slf4jLog.debug("getFilePath Path=" + tlf.getAbsolutePath());
        return tlf == null ? null : tlf.getAbsolutePath();
    }

    private static String getIdFromUri(Uri uri) {
        String f_path = uri.getPath();
        String f_name = f_path.substring(f_path.lastIndexOf("/") + 1);
        String id = "";
        id = f_name.lastIndexOf(":") >= 0 ? f_name.substring(0, f_name.indexOf(":") - 1) : f_name;
        return id;
    }

    private static void clearCacheFile(String cd) {
        File df = new File(cd);
        File[] cf_list = df.listFiles();
        if (cf_list != null && cf_list.length > 0) {
            for (File ch_file : cf_list) {
                ch_file.delete();
            }
        }
        File dlf = new File(cd);
        dlf.mkdirs();
    }
}
