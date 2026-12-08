package com.sentaroh.android.Utilities;

import com.sentaroh.android.Utilities.Dialog.ProgressBarDialogFragment;
import com.sentaroh.android.Utilities.Slf4jCompat.Logger;
import com.sentaroh.android.Utilities.Slf4jCompat.LoggerFactory;

import net.lingala.zip4j.io.outputstream.ZipOutputStream;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.CompressionLevel;
import net.lingala.zip4j.model.enums.CompressionMethod;
import net.lingala.zip4j.model.enums.EncryptionMethod;
import net.lingala.zip4j.util.FileUtils;

import org.mozilla.universalchardet.UniversalDetector;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.IllegalCharsetNameException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.exception.ZipException;
import net.lingala.zip4j.model.FileHeader;

/**
 * Stage G port (phase23): the Utilities-1.0.19 aar's ZipUtil, moved to
 * in-repo source on the zip4j 2.11.6 engine (the aar's embedded
 * zip4j-1.3.2-mod-01.jar + juniversalchardet-1.0.3.jar are stripped in
 * the same atomic commit — same-FQCN cluster swap, MISSION_V2
 * phase23). Public surface preserved 1:1 (member descriptors
 * byte-compatible for every app call site); internal engine calls moved
 * onto the 2.x API.
 *
 * Behaviour-freeze evidence: ZipUtilOracleTest + Zip4jSwapFixtureTest
 * (red-first vs mutants, retained in .verify/phase23/red-first/).
 * Load-bearing behavioural pins held across the swap:
 * - DEFAULT_ZIP_FILENAME_ENCODING == "UTF-8".
 * - detectFileNameEncoding feeds Cp850-encoded name bytes to
 *   juniversalchardet and returns its verdict verbatim (null for
 *   unclassifiable input — callers fall back to the default). The
 *   writer never sets the UTF-8 GPF bit for non-UTF8 charsets, so the
 *   Shift_JIS-user-archive shape stays detectable (fixture-pinned).
 * - buildZipFileList: entry walk + parent synthesis + sort order
 *   (parent-dir ignore-case, then name ignore-case) — fixture-pinned.
 * - dos-time conversion pair: the 1.x contract (2-second granularity,
 *   pre-1980 floor 0x210000) — oracle-pinned on both edges.
 * - createEncZipFile family: writes DEFLATE level-7 (per-factory
 *   variants: none/STD/AES128/AES256), names derived from
 *   defaultFolderPath, directories stored unencrypted, 2 MiB buffered
 *   copy loop with ThreadCtrl cancellation + ProgressBarDialogFragment
 *   progress — the write path drives zip4j's streamed writer against
 *   a plain FileOutputStream (bit-3 data-descriptor layout, exactly the
 *   1.x streamed shape, both readable by java.util.zip and the retired
 *   1.x reader — cross-tool pins in Zip4jSwapFixtureTest).
 */
public class ZipUtil {
    public static final String DEFAULT_ZIP_FILENAME_ENCODING = "UTF-8";
    private static Logger slf4jLog = LoggerFactory.getLogger(ZipUtil.class);

    public static String detectFileNameEncoding(String zip_path) {
        String result;
        String encoding = "";
        result = null;
        UniversalDetector detector = new UniversalDetector(null);
        try {
            // 1.x: core.ZipFile with NO charset decoded unflagged names
            // through Cp850 (HeaderReader -> Zip4jUtil.decodeFileName);
            // flagged names took the UTF-8 branch and short-circuited the
            // detector loop. 2.x defaults unflagged names to Cp437 — a
            // different Latin page — so the detect path pins Cp850 to
            // keep the aar's byte pipeline identical. (Only unflagged
            // names ever reach the detector; every UTF-8-flagged archive
            // breaks the loop before this charset matters.)
            ZipFile zf = new ZipFile(zip_path);
            zf.setCharset(Charset.forName("Cp850"));
            List<FileHeader> fhl = zf.getFileHeaders();
            if (fhl.size() <= 0) return result;
            StringBuilder enc_det = new StringBuilder(0x800000);
            boolean fileNameUTF8Encoded = false;
            for (FileHeader fh : fhl) {
                if (fh.isFileNameUTF8Encoded()) {
                    fileNameUTF8Encoded = true;
                    break;
                }
                enc_det.append(fh.getFileName());
                if (enc_det.length() < 262144) continue;
                break;
            }
            if (!fileNameUTF8Encoded) {
                while (enc_det.length() < 0x100000) {
                    enc_det.append(enc_det.toString());
                }
                byte[] det_buff = enc_det.toString().getBytes("Cp850");
                detector.handleData(det_buff, 0, det_buff.length);
                detector.dataEnd();
                encoding = detector.getDetectedCharset();
                detector.reset();
                if (encoding == null) return result;
                // 1.0.3's prober suite returned null for pure-ASCII
                // input (no ASCII prober); 2.5.2 grew one and names it
                // "US-ASCII". The aar's callers received null here and
                // fell back to DEFAULT_ZIP_FILENAME_ENCODING — that
                // contract is frozen; neutralise the newer verdict.
                if ("US-ASCII".equals(encoding)) {
                    return null;
                }
                try {
                    if (!Charset.isSupported(encoding)) {
                        return null;
                    }
                    result = encoding;
                } catch (IllegalCharsetNameException e) {
                    result = null;
                }
                return result;
            }
            result = DEFAULT_ZIP_FILENAME_ENCODING;
        } catch (ZipException e) {
            slf4jLog.debug("detectFileNameEncoding", e);
            result = null;
        } catch (Exception e) {
            slf4jLog.debug("detectFileNameEncoding", e);
            result = null;
        }
        slf4jLog.trace("detectFileNameEncoding result=" + result);
        return result;
    }

    private static int findDirectoryList(ArrayList<DirectoryListItem> dir_list, String entry, String parent) {
        int idx = Collections.binarySearch(dir_list, new DirectoryListItem(entry, parent, false), new Comparator<DirectoryListItem>() {
            @Override
            public int compare(DirectoryListItem lhs, DirectoryListItem rhs) {
                String l_key = lhs.parent + lhs.name;
                String r_key = rhs.parent + rhs.name;
                return l_key.compareToIgnoreCase(r_key);
            }
        });
        return idx;
    }

    private static void addDirectory(StringBuilder sb, ArrayList<DirectoryListItem> dir_list, ArrayList<ZipFileListItem> zfl, String path, boolean isUtf8Enc) {
        String p_dir = "";
        String dir_name = "";
        String[] dir_array = path.split("/");
        if (dir_array.length == 1) {
            int idx = ZipUtil.findDirectoryList(dir_list, dir_array[0], "");
            if (idx < 0) {
                dir_list.add(new DirectoryListItem(dir_array[0], "", true));
                ZipUtil.sortDirectoryList(dir_list);
            }
        } else {
            sb.setLength(0);
            for (int i = 0; i < dir_array.length - 1; ++i) {
                if (i == 0) {
                    sb.append(dir_array[i]);
                    continue;
                }
                sb.append("/").append(dir_array[i]);
            }
            dir_name = dir_array[dir_array.length - 1];
            p_dir = sb.toString();
            int idx = ZipUtil.findDirectoryList(dir_list, dir_name, p_dir);
            if (idx < 0) {
                dir_list.add(new DirectoryListItem(dir_name, p_dir, true));
                ZipUtil.sortDirectoryList(dir_list);
                ZipUtil.addDirectory(sb, dir_list, zfl, p_dir, isUtf8Enc);
            }
        }
    }

    public static boolean isZipFile(String zip_path) {
        boolean result = false;
        try {
            ZipFile zf = new ZipFile(new File(zip_path));
            List<FileHeader> fhl = zf.getFileHeaders();
            result = true;
        } catch (Exception exception) {
            // empty catch block (aar behaviour preserved)
        }
        return result;
    }

    private static void sortDirectoryList(ArrayList<DirectoryListItem> dir_list) {
        Collections.sort(dir_list, new Comparator<DirectoryListItem>() {
            @Override
            public int compare(DirectoryListItem lhs, DirectoryListItem rhs) {
                String l_key = lhs.parent + lhs.name;
                String r_key = rhs.parent + rhs.name;
                return l_key.compareToIgnoreCase(r_key);
            }
        });
    }

    public static ArrayList<ZipFileListItem> buildZipFileList(String zip_path, String encoding) {
        ArrayList<ZipFileListItem> tfl = new ArrayList<ZipFileListItem>();
        try {
            ZipFile zf = new ZipFile(new File(zip_path));
            zf.setCharset(Charset.forName(encoding));
            List<FileHeader> fhl = zf.getFileHeaders();
            if (fhl.size() > 0) {
                for (FileHeader fh : fhl) {
                    String tfp = fh.getFileName();
                    String t_path = "";
                    String t_name = "";
                    String w_path = "";
                    if (fh.isDirectory()) {
                        w_path = tfp.endsWith("/") ? tfp.substring(0, tfp.length() - 1) : tfp;
                        t_name = w_path.lastIndexOf("/") >= 0 ? w_path.substring(w_path.lastIndexOf("/") + 1) : w_path;
                        t_path = w_path.substring(0, w_path.length() - t_name.length());
                        if (t_path.endsWith("/")) {
                            t_path = t_path.substring(0, t_path.length() - 1);
                        }
                    } else {
                        w_path = tfp;
                        t_name = w_path.lastIndexOf("/") >= 0 ? w_path.substring(w_path.lastIndexOf("/") + 1) : w_path;
                        t_path = w_path.substring(0, w_path.length() - t_name.length());
                        if (t_path.endsWith("/")) {
                            t_path = t_path.substring(0, t_path.length() - 1);
                        }
                    }
                    // 2.x stores extended DOS time (millis in high 32
                    // bits); the aar contract delivers the RAW 32-bit DOS
                    // word to dosToJavaTme — mask, matching 1.x
                    // getLastModFileTime() (int) exactly.
                    ZipFileListItem tfli = new ZipFileListItem(t_name, t_path, fh.isDirectory(), fh.isEncrypted(),
                            fh.getUncompressedSize(), ZipUtil.dosToJavaTme((int) fh.getLastModifiedTime()),
                            fh.getCompressedSize(), fh.getCompressionMethod().getCode(), fh.isFileNameUTF8Encoded());
                    tfl.add(tfli);
                }
                Collections.sort(tfl, new Comparator<ZipFileListItem>() {
                    @Override
                    public int compare(ZipFileListItem lhs, ZipFileListItem rhs) {
                        return lhs.getParentDirectory().compareToIgnoreCase(rhs.getParentDirectory());
                    }
                });
                ArrayList<DirectoryListItem> dir_list = new ArrayList<DirectoryListItem>();
                for (ZipFileListItem zfli : tfl) {
                    if (!zfli.isDirectory()) continue;
                    DirectoryListItem dli = new DirectoryListItem();
                    dli.name = zfli.getFileName();
                    dli.parent = zfli.getParentDirectory();
                    dir_list.add(dli);
                }
                ZipUtil.sortDirectoryList(dir_list);
                ArrayList<String> pdir_name_list = new ArrayList<String>();
                ArrayList<Boolean> pdir_utf8_list = new ArrayList<Boolean>();
                String prev_parent = "";
                for (ZipFileListItem zfli : tfl) {
                    if (prev_parent.equalsIgnoreCase(zfli.getParentDirectory()) || zfli.getParentDirectory().equals(""))
                        continue;
                    prev_parent = zfli.getParentDirectory();
                    pdir_name_list.add(zfli.getParentDirectory());
                    pdir_utf8_list.add(zfli.isUtf8Encoding());
                }
                StringBuilder sb = new StringBuilder(1024);
                for (int i = 0; i < pdir_name_list.size(); ++i) {
                    ZipUtil.addDirectory(sb, dir_list, tfl, pdir_name_list.get(i), pdir_utf8_list.get(i));
                }
                for (DirectoryListItem dli : dir_list) {
                    if (!dli.added_directory) continue;
                    ZipFileListItem zfli = new ZipFileListItem(dli.name, dli.parent, true, false, 0L, 0L, 0L, 0, false);
                    tfl.add(zfli);
                }
                Collections.sort(tfl, new Comparator<ZipFileListItem>() {
                    @Override
                    public int compare(ZipFileListItem lhs, ZipFileListItem rhs) {
                        String r_key = rhs.getParentDirectory();
                        String l_key = lhs.getParentDirectory();
                        if (l_key.equalsIgnoreCase(r_key)) {
                            return lhs.getFileName().compareToIgnoreCase(rhs.getFileName());
                        }
                        return l_key.compareToIgnoreCase(r_key);
                    }
                });
            }
        } catch (ZipException e) {
            slf4jLog.debug("buildZipFileList", e);
        } catch (Exception e) {
            slf4jLog.debug("buildZipFileList", e);
        }
        return tfl;
    }

    public static long javaToDosTime(long time) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(time);
        int year = cal.get(1);
        if (year < 1980) {
            return 0x210000L;
        }
        return year - 1980 << 25 | cal.get(2) + 1 << 21 | cal.get(5) << 16 | cal.get(11) << 11 | cal.get(12) << 5 | cal.get(13) >> 1;
    }

    public static long dosToJavaTme(int dosTime) {
        int sec = 2 * (dosTime & 0x1F);
        int min = dosTime >> 5 & 0x3F;
        int hrs = dosTime >> 11 & 0x1F;
        int day = dosTime >> 16 & 0x1F;
        int mon = (dosTime >> 21 & 0xF) - 1;
        int year = (dosTime >> 25 & 0x7F) + 0x7BC;   // 0x7BC == 1980 (aar const kept)
        Calendar cal = Calendar.getInstance();
        cal.set(year, mon, day, hrs, min, sec);
        cal.set(14, 0);
        return cal.getTime().getTime();
    }

    public static boolean createZipFile(android.content.Context c, ThreadCtrl tc, ProgressBarDialogFragment pbdf, String output_file_path, String default_root_folder, String... input_file_path) {
        return ZipUtil.createEncZipFile(c, tc, pbdf, output_file_path, "", -1, -1, 7, default_root_folder, input_file_path);
    }

    public static boolean createStandardEncZipFile(android.content.Context c, ThreadCtrl tc, ProgressBarDialogFragment pbdf, String output_file_path, String default_root_folder, String pswd, String... input_file_path) {
        return ZipUtil.createEncZipFile(c, tc, pbdf, output_file_path, pswd, 0, -1, 7, default_root_folder, input_file_path);
    }

    public static boolean createAes128EncZipFile(android.content.Context c, ThreadCtrl tc, ProgressBarDialogFragment pbdf, String output_file_path, String default_root_folder, String pswd, String... input_file_path) {
        return ZipUtil.createEncZipFile(c, tc, pbdf, output_file_path, pswd, 99, 1, 7, default_root_folder, input_file_path);
    }

    public static boolean createAes256EncZipFile(android.content.Context c, ThreadCtrl tc, ProgressBarDialogFragment pbdf, String output_file_path, String default_root_folder, String pswd, String... input_file_path) {
        return ZipUtil.createEncZipFile(c, tc, pbdf, output_file_path, pswd, 99, 3, 7, default_root_folder, input_file_path);
    }

    public static boolean createEncZipFile(android.content.Context c, ThreadCtrl tc, ProgressBarDialogFragment pbdf, String output_file_path, String pswd, int enc_method, int aes_strength, int comp_level, String default_root_folder, String... input_file_path) {
        FileInputStream is = null;
        ZipOutputStream zos = null;
        try {
            // 2.x streamed writer against a plain FileOutputStream: the
            // write path emits bit-3 data-descriptor entries (the 1.x
            // streamed shape) — read-back covered by BOTH java.util.zip
            // and the retired 1.x reader (Zip4jSwapFixtureTest).
            // Password is STREAM-carried in 2.x (parameters-carried in
            // 1.x); the aar built ONE ZipOutputStream for the whole batch,
            // so all entries in one call share the password — identical
            // contract with the 2.x ctor.
            zos = new ZipOutputStream((OutputStream) new FileOutputStream(output_file_path),
                    enc_method != -1 ? pswd.toCharArray() : null);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
        try {
            long total_size = 0L;
            for (int i = 0; i < input_file_path.length; ++i) {
                File lf = new File(input_file_path[i]);
                total_size += lf.length();
            }
            long process_size = 0L;
            byte[] readBuff = new byte[0x200000];
            for (int i = 0; i < input_file_path.length; ++i) {
                File file = new File(input_file_path[i]);
                ZipParameters zp = new ZipParameters();
                zp.setDefaultFolderPath(default_root_folder);
                zp.setRootFolderNameInZip("");
                zp.setCompressionMethod(CompressionMethod.DEFLATE);
                zp.setCompressionLevel(compLevel(comp_level));
                if (enc_method != -1) {
                    zp.setEncryptFiles(true);
                    zp.setEncryptionMethod(enc_method == 0 ? EncryptionMethod.ZIP_STANDARD : EncryptionMethod.AES);
                    if (enc_method == 99) {
                        zp.setAesKeyStrength(aes_strength == 1 ?
                                net.lingala.zip4j.model.enums.AesKeyStrength.KEY_STRENGTH_128 :
                                net.lingala.zip4j.model.enums.AesKeyStrength.KEY_STRENGTH_256);
                    }
                }
                // 1.x derive-name-if-absent behaviour: default flow had
                // no explicit name, CipherOutputStream derived it from
                // defaultFolderPath via getRelativeFileName. 2.x streams
                // REQUIRE fileNameInZip — derive identically here.
                zp.setFileNameInZip(FileUtils.getRelativeFileName(file, zp));
                // 1.x entry timestamp: CipherOutputStream stamped each
                // entry with the SOURCE FILE's lastModified (DosTime via
                // Zip4jUtil.getLastModifiedFileTime). 2.x streams default
                // the field to 0 and stamp NOW when unset — pin the aar's
                // source-mtime behaviour explicitly.
                zp.setLastModifiedFileTime(file.lastModified());
                zos.putNextEntry(zp);
                if (file.isDirectory()) {
                    zos.closeEntry();
                    continue;
                }
                if (pbdf != null) {
                    pbdf.updateMsgText(input_file_path[i]);
                }
                is = new FileInputStream(file);
                int read_length = -1;
                while ((read_length = is.read(readBuff)) != -1 && (tc == null || tc.isEnabled())) {
                    zos.write(readBuff, 0, read_length);
                    process_size += (long) read_length;
                    if (pbdf == null) continue;
                    int progress = (int) (process_size * 100L / total_size);
                    pbdf.updateProgress(progress);
                }
                zos.closeEntry();
                is.close();
            }
            zos.close(); // 2.x: close() finalizes entries + writes CD/EOCD (no finish())
        } catch (net.lingala.zip4j.exception.ZipException e) {
            slf4jLog.debug("createEncZipFile", e);
            return false;
        } catch (IOException e) {
            // NB 2.x ZipException extends IOException — the ZipException
            // arm MUST precede this one (compile-enforced).
            slf4jLog.debug("createEncZipFile", e);
            return false;
        }
        return true;
    }

    private static CompressionLevel compLevel(int level) {
        switch (level) {
            case 0: return CompressionLevel.NO_COMPRESSION;
            case 1: return CompressionLevel.FASTEST;
            case 2: return CompressionLevel.FASTER;
            case 3: return CompressionLevel.FAST;
            case 4: return CompressionLevel.MEDIUM_FAST;
            case 5: return CompressionLevel.NORMAL;
            case 7: return CompressionLevel.MAXIMUM;
            case 8: return CompressionLevel.PRE_ULTRA;
            case 9: return CompressionLevel.ULTRA;
            default: return CompressionLevel.NORMAL;
        }
    }

    private static class DirectoryListItem {
        public String name = "";
        public String parent = "";
        public boolean added_directory = false;

        DirectoryListItem() {
        }

        DirectoryListItem(String entry, String parent, boolean added) {
            this.name = entry;
            this.parent = parent;
            this.added_directory = added;
        }
    }
}
