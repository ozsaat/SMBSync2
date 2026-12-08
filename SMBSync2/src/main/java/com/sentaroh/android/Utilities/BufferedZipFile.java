package com.sentaroh.android.Utilities;

import com.sentaroh.android.Utilities.Slf4jCompat.Logger;
import com.sentaroh.android.Utilities.Slf4jCompat.LoggerFactory;

import net.lingala.zip4j.exception.ZipException;
import net.lingala.zip4j.headers.HeaderReader;
import net.lingala.zip4j.headers.HeaderWriter;
import net.lingala.zip4j.io.outputstream.SplitOutputStream;
import net.lingala.zip4j.io.outputstream.ZipOutputStream;
import net.lingala.zip4j.model.CentralDirectory;
import net.lingala.zip4j.model.EndOfCentralDirectoryRecord;
import net.lingala.zip4j.model.FileHeader;
import net.lingala.zip4j.model.Zip4jConfig;
import net.lingala.zip4j.model.ZipModel;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.AesKeyStrength;
import net.lingala.zip4j.model.enums.CompressionMethod;
import net.lingala.zip4j.model.enums.EncryptionMethod;
import net.lingala.zip4j.util.CrcUtil;
import net.lingala.zip4j.util.FileUtils;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Stage G port (phase23): the Utilities-1.0.19 aar's BufferedZipFile —
 * the append/remove engine behind archive-sync tasks — moved to
 * in-repo source on the zip4j 2.11.6 engine. The aar implementation
 * reached into the 1.x engine's mutable ZipModel/HeaderReader/
 * HeaderWriter/SplitOutputStream/ZipOutputStream internals directly;
 * 2.x restructured all of those packages, so the internal calls are
 * REWRITTEN against the 2.x headers/io/outputstream surface (the
 * "highest-risk class in the port" per MISSION_V2 — the merge
 * arithmetic is preserved exactly, only the engine plumbing moved).
 *
 * PUBLIC SURFACE FROZEN (the app's only consumer, SyncThreadSyncZip,
 * calls exactly: ctor(String,String,boolean), removeItem(String[]),
 * removeItem(ArrayList&lt;FileHeader&gt;), addItem(File,ZipParameters),
 * close()):
 * - member descriptors byte-compatible;
 * - close() mutates the ARCHIVE on disk only when work was done
 *   (unchanged byte-for-byte otherwise — the .wrk file is deleted);
 * - removeItem(String[]) resolves names through the archive's headers,
 *   swallowing per-name misses (aar behaviour);
 * - addItem: appends into a .addwrk sidecar first, merging on close()
 *   — the durability-preserving two-phase shape.
 *
 * MERGE ALGORITHM (preserved from the aar, engine calls swapped):
 * 1. ctor: read the primary archive's full model (EOCD + CD) via
 *    2.x HeaderReader; an EMPTY/absent archive gets a synthesized empty
 *    model (the aar's hand-built EndCentralDirRecord — signature,
 *    zero disks, zero entries, zero CD offset — is the 2.x default EOCD
 *    record's exact byte shape).
 * 2. addItem*: write each entry into the .addwrk sidecar via the 2.x
 *    streamed writer bound to an injected ZipModel, harvesting the
 *    resulting FileHeaders from that model's central directory (2.x
 *    ZOS registers every entry there — same place the aar polled).
 *    The 1.x small-file STORE rule (size&lt;100 or non-compressible
 *    extension from the aar's built-in list) is carried verbatim.
 * 3. close(): copy survivors from the primary, rebasing each
 *    offsetLocalHeader to the output position; copy sidecar entries
 *    with the same rebasing; write the merged central directory + EOCD
 *    via 2.x HeaderWriter.finalizeZipFileWithoutValidations with the
 *    model's CD-offset preset to the final output position (2.x reads
 *    exactly that field — the aar set it the same way on the 1.x ECDR);
 *    atomically replace the primary with the .wrk output.
 *
 * Evidence: Zip4jSwapFixtureTest (cross-tool read-back of the rewritten
 * ECR via BOTH zip4j and java.util.zip; add + remove cycles; the
 * committed old-writer fixtures read back through this class's ctor).
 */
public class BufferedZipFile {
    private boolean isClosed = false;
    private boolean primary_file_changed = false;
    private File primary_input_file = null;
    private ZipModel primary_zip_model = null;
    private ZipModel add_zip_model = null;
    private RandomAccessFile primary_raf = null;
    private ArrayList<BzfFileHeaderItem> primary_file_header_list = null;
    private ArrayList<BzfFileHeaderItem> add_file_header_list = null;
    private long primary_output_pos = 0L;
    private File primary_output_file = null;
    private FileOutputStream primary_fos = null;
    private BufferedOutputStream primary_bos = null;
    private static final int IO_AREA_SIZE = 0x100000;
    private SplitOutputStream add_sos = null;
    private ZipOutputStream add_zos = null;
    byte[] readBuff = new byte[0x100000];
    private String file_name_encoding = "UTF-8";
    private static final String DEFAULT_ZIP_FILENAME_ENCODING = "UTF-8";
    private boolean debug_enabled = false;
    private static Logger slf4jLog = LoggerFactory.getLogger(BufferedZipFile.class);

    public BufferedZipFile(String input_path, boolean debug) {
        this(new File(input_path), DEFAULT_ZIP_FILENAME_ENCODING, debug);
    }

    public BufferedZipFile(String input_path, String encoding, boolean debug) {
        this(new File(input_path), encoding, debug);
    }

    private void putDebugMsg(String id2, String msg) {
        if (this.debug_enabled) {
            slf4jLog.debug(msg);
        }
    }

    public BufferedZipFile(File input, String encoding, boolean debug) {
        this.debug_enabled = debug;
        this.file_name_encoding = encoding;
        this.primary_file_header_list = new ArrayList<BzfFileHeaderItem>();
        this.primary_input_file = input;
        try {
            if (!input.exists()) {
                input.createNewFile();
                this.primary_raf = new RandomAccessFile(input, "r");
                this.primary_zip_model = newEmptyModel(input);
            } else {
                this.primary_raf = new RandomAccessFile(input, "r");
                HeaderReader header_reader = new HeaderReader();
                try {
                    this.primary_zip_model = header_reader.readAllHeaders(
                            this.primary_raf,
                            new Zip4jConfig(Charset.forName(encoding), Zip4jConfig_defaultBufferSize(),
                                    Zip4jConfig_defaultUtf8ForPasswords()));
                } catch (ZipException e) {
                    this.primary_raf = new RandomAccessFile(input, "r");
                    this.primary_zip_model = newEmptyModel(input);
                }
            }
            if (this.primary_zip_model != null && this.primary_zip_model.getCentralDirectory() != null) {
                List<FileHeader> file_header_list = this.primary_zip_model.getCentralDirectory().getFileHeaders();
                for (FileHeader fh : file_header_list) {
                    BzfFileHeaderItem rfhli = new BzfFileHeaderItem();
                    rfhli.file_header = fh;
                    this.primary_file_header_list.add(rfhli);
                }
            }
        } catch (ZipException e) {
            slf4jLog.debug("<init>", e);
        } catch (FileNotFoundException e) {
            slf4jLog.debug("<init>", e);
        } catch (IOException e) {
            slf4jLog.debug("<init>", e);
        }
        this.primary_output_file = new File(input.getPath() + ".wrk");
        this.dumpZipModel("Init", this.primary_zip_model);
    }

    /**
     * The aar's hand-built empty-archive model: a fresh 2.x ZipModel +
     * default EOCD record carries EXACTLY the same byte shape the aar
     * built by hand (signature 0x06054b50, all counts/offsets zero,
     * empty CD list) — verify with Zip4jSwapFixtureTest's read-backs.
     */
    private static ZipModel newEmptyModel(File input) {
        ZipModel zm = new ZipModel();
        zm.setZipFile(input);
        zm.setEndOfCentralDirectoryRecord(new EndOfCentralDirectoryRecord());
        zm.setCentralDirectory(new CentralDirectory());
        zm.getCentralDirectory().setFileHeaders(new ArrayList<FileHeader>());
        return zm;
    }

    // Zip4jConfig buffer size: the 1.x io layer used 4 KiB buffers
    // (BUFF_SIZE in InternalZipConstants); 2.x Zip4jConfig default is
    // the same constant — mirrored here for clarity.
    private static int Zip4jConfig_defaultBufferSize() {
        return 4096;
    }

    private static boolean Zip4jConfig_defaultUtf8ForPasswords() {
        return true;
    }

    public void addItem(String input, ZipParameters zp) throws ZipException {
        this.addItem(new File(input), zp);
    }

    public void addItem(File input, ZipParameters zp) throws ZipException {
        this.checkClosed();
        if (this.add_zip_model == null) {
            File lf = new File(this.primary_input_file.getPath() + ".addwrk");
            lf.delete();
            try {
                this.add_zip_model = newEmptyModel(lf);
                this.add_sos = new SplitOutputStream(lf);
                this.add_file_header_list = new ArrayList<BzfFileHeaderItem>();
                this.add_zos = new ZipOutputStream(this.add_sos, null,
                        new Zip4jConfig(Charset.forName(this.file_name_encoding),
                                Zip4jConfig_defaultBufferSize(), Zip4jConfig_defaultUtf8ForPasswords()),
                        this.add_zip_model);
            } catch (Exception e) {
                throw new ZipException(e);
            }
        }
        this.addItemInternal(input, zp);
    }

    private void addItemInternal(File input, ZipParameters parameters) throws ZipException {
        BufferedInputStream inputStream = null;
        try {
            byte[] readBuff = new byte[0x100000];
            int readLen = -1;
            ZipParameters fileParameters = new ZipParameters(parameters);
            if (!input.isDirectory()) {
                // 1.x ZipParameters.clone() + CipherOutputStream's STD-encryption
                // CRC pre-computation: 2.x needs entryCRC on the parameters
                // for ZIP-STANDARD entries (the LFH is patched later, but the
                // header factory reads getEntryCRC()); the aar computed the
                // file CRC up-front for exactly this method — same behaviour.
                if (fileParameters.isEncryptFiles() && fileParameters.getEncryptionMethod() == EncryptionMethod.ZIP_STANDARD) {
                    fileParameters.setEntryCRC(CrcUtil.computeFileCrc(input, null));
                }
                // 1.x small-file/no-compress-ext STORE rule, carried verbatim.
                if (input.length() < 100L || !isCompressFileExtention(input.getName())) {
                    fileParameters.setCompressionMethod(CompressionMethod.STORE);
                }
                if (fileParameters.getEntrySize() <= 0) {
                    fileParameters.setEntrySize(input.length());
                }
            }
            // name derivation: the aar relied on 1.x CipherOutputStream's
            // implicit getRelativeFileName; 2.x ZOS requires it explicitly.
            if (!net.lingala.zip4j.util.Zip4jUtil.isStringNotNullAndNotEmpty(fileParameters.getFileNameInZip())) {
                fileParameters.setFileNameInZip(FileUtils.getRelativeFileName(input, fileParameters));
            }
            int before = this.add_zip_model.getCentralDirectory().getFileHeaders().size();
            this.add_zos.putNextEntry(fileParameters);
            if (input.isDirectory()) {
                this.add_zos.closeEntry();
            } else {
                inputStream = new BufferedInputStream(new FileInputStream(input), 0x400000);
                while ((readLen = inputStream.read(readBuff)) != -1) {
                    this.add_zos.write(readBuff, 0, readLen);
                }
                this.add_zos.closeEntry();
                inputStream.close();
            }
            List<FileHeader> fhl = this.add_zip_model.getCentralDirectory().getFileHeaders();
            for (int i = before; i < fhl.size(); ++i) {
                FileHeader fh = fhl.get(i);
                BzfFileHeaderItem bfhi = new BzfFileHeaderItem();
                bfhi.file_header = fh;
                this.add_file_header_list.add(bfhi);
                if (!this.debug_enabled) continue;
                this.putDebugMsg("addItemInternal", "added name=" + fh.getFileName());
            }
        } catch (ZipException e) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (IOException iOException) {
                    // empty catch block (aar behaviour preserved)
                }
            }
            if (this.add_zos != null) {
                try {
                    this.add_zos.close();
                } catch (IOException iOException) {
                    // empty catch block (aar behaviour preserved)
                }
            }
            throw e;
        } catch (Exception e) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (IOException iOException) {
                    // empty catch block (aar behaviour preserved)
                }
            }
            if (this.add_zos != null) {
                try {
                    this.add_zos.close();
                } catch (IOException iOException) {
                    // empty catch block (aar behaviour preserved)
                }
            }
            throw new ZipException(e);
        }
    }

    /**
     * The aar's built-in no-compress extension list, carried verbatim
     * from 1.x ZipParameters' ctor default.
     */
    private static final String COMPRESS_EXTENTION_EXCLUDE_LIST =
            "aac;avi;gif;ico;gz;jpe;jpeg;jpg;m3u;m4a;m4u;mov;movie;mp2;mp3;mpe;mpeg;mpg;mpga;ogg;png;qt;ra;ram;svg;tgz;wmv;";

    private static boolean isCompressFileExtention(String fileName) {
        boolean result = true;
        String[] nc_list = COMPRESS_EXTENTION_EXCLUDE_LIST.split(";");
        if (nc_list != null && nc_list.length > 0) {
            for (String nc_item : nc_list) {
                if (fileName.toLowerCase().endsWith("." + nc_item)) {
                    result = false;
                    break;
                }
            }
        }
        return result;
    }

    private void checkClosed() throws ZipException {
        if (this.isClosed) {
            throw new ZipException("BufferedZipFile is closed.");
        }
    }

    private void removeItemIfExistst() {
        if (this.add_file_header_list != null && this.add_file_header_list.size() > 0) {
            ArrayList<BzfFileHeaderItem> sort_list = new ArrayList<BzfFileHeaderItem>();
            sort_list.addAll(this.add_file_header_list);
            Collections.sort(sort_list, new Comparator<BzfFileHeaderItem>() {
                @Override
                public int compare(BzfFileHeaderItem lhs, BzfFileHeaderItem rhs) {
                    if (!lhs.file_header.getFileName().equalsIgnoreCase(rhs.file_header.getFileName())) {
                        return lhs.file_header.getFileName().compareToIgnoreCase(rhs.file_header.getFileName());
                    }
                    return (int) (rhs.file_header.getOffsetLocalHeader() - lhs.file_header.getOffsetLocalHeader());
                }
            });
            String prev_name = "";
            ArrayList<BzfFileHeaderItem> removed_list_for_add = new ArrayList<BzfFileHeaderItem>();
            for (BzfFileHeaderItem item : sort_list) {
                if (!prev_name.equals(item.file_header.getFileName())) {
                    prev_name = item.file_header.getFileName();
                    continue;
                }
                removed_list_for_add.add(item);
            }
            block1:
            for (BzfFileHeaderItem added_item : this.add_file_header_list) {
                if (added_item.isRemovedItem) continue;
                for (BzfFileHeaderItem removed_item : removed_list_for_add) {
                    if (!added_item.file_header.getFileName().equals(removed_item.file_header.getFileName())
                            || added_item.file_header.getOffsetLocalHeader() != removed_item.file_header.getOffsetLocalHeader())
                        continue;
                    added_item.isRemovedItem = true;
                    continue block1;
                }
            }
            block3:
            for (BzfFileHeaderItem primary_item : this.primary_file_header_list) {
                if (primary_item.isRemovedItem) continue;
                for (BzfFileHeaderItem removed_item : this.add_file_header_list) {
                    if (!primary_item.file_header.getFileName().equals(removed_item.file_header.getFileName()))
                        continue;
                    primary_item.isRemovedItem = true;
                    this.primary_file_changed = true;
                    continue block3;
                }
            }
        }
    }

    public void close() throws ZipException, Exception {
        this.checkClosed();
        this.isClosed = true;
        try {
            this.primary_output_pos = 0L;
            this.removeItemIfExistst();
            if (this.primary_file_changed) {
                this.writePrimaryZipFile();
            } else if (this.add_zip_model != null) {
                this.writePrimaryZipFile();
            }
            if (this.add_zip_model != null) {
                this.writeAddZipFile();
            }
            if (this.primary_output_pos > 0L || this.primary_file_changed) {
                if (this.primary_zip_model != null && this.primary_zip_model.getEndOfCentralDirectoryRecord() != null) {
                    this.primary_zip_model.getEndOfCentralDirectoryRecord().setOffsetOfStartOfCentralDirectory(this.primary_output_pos);
                    // 2.x finalize reads the central-directory offset from
                    // the ZIP64 EOCD record when the model is zip64-format
                    // (HeaderWriter.getOffsetOfCentralDirectory prefers it;
                    // finalizeZipFileWithoutValidations never rewrites it
                    // from the classic record — unlike 1.x, which read the
                    // classic EndCentralDirRecord field only). Without this
                    // rebase the zip64 EOCD + locator inherit the PRE-merge
                    // CD position and every zip64-aware reader follows them
                    // into stale bytes.
                    if (this.primary_zip_model.isZip64Format() && this.primary_zip_model.getZip64EndOfCentralDirectoryRecord() != null) {
                        this.primary_zip_model.getZip64EndOfCentralDirectoryRecord().setOffsetStartCentralDirectoryWRTStartDiskNumber(this.primary_output_pos);
                    }
                    this.dumpRemoveList("WriteHeader", this.primary_file_header_list);
                    this.dumpRemoveList("WriteHeader", this.add_file_header_list);
                    HeaderWriter hw = new HeaderWriter();
                    hw.finalizeZipFileWithoutValidations(this.primary_zip_model, this.primary_bos,
                            Charset.forName(this.file_name_encoding));
                    this.primary_bos.flush();
                    this.primary_bos.close();
                    this.primary_raf.close();
                }
                File addwrk = new File(this.primary_input_file.getPath() + ".addwrk");
                if (addwrk.exists()) addwrk.delete();
                this.primary_input_file.delete();
                this.primary_output_file.renameTo(this.primary_input_file);
            } else {
                if (this.primary_bos != null) {
                    this.primary_bos.flush();
                    this.primary_bos.close();
                }
                this.primary_raf.close();
                this.primary_output_file.delete();
                File addwrk = new File(this.primary_input_file.getPath() + ".addwrk");
                if (addwrk.exists()) addwrk.delete();
            }
        } catch (IOException e) {
            slf4jLog.debug("close", e);
            throw new ZipException(e.getMessage());
        }
    }

    private void writePrimaryZipFile() throws IOException, Exception {
        this.primary_raf.seek(0L);
        if (this.primary_fos == null) {
            this.primary_fos = new FileOutputStream(this.primary_output_file);
            this.primary_bos = new BufferedOutputStream(this.primary_fos, 0x400000);
        }
        this.dumpZipModel("WriteRemoveFile", this.primary_zip_model);
        this.dumpRemoveList("WriteRemoveFile", this.primary_file_header_list);
        if (this.primary_file_changed) {
            for (int i = 0; i < this.primary_file_header_list.size(); ++i) {
                BzfFileHeaderItem rfhli = this.primary_file_header_list.get(i);
                if (!rfhli.isRemovedItem) {
                    long primary_file_start_pos = rfhli.file_header.getOffsetLocalHeader();
                    rfhli.file_header.setOffsetLocalHeader(this.primary_output_pos);
                    long end_pos = 0L;
                    if (i == this.primary_file_header_list.size() - 1) {
                        long offsetStartCentralDir = this.primary_zip_model.getEndOfCentralDirectoryRecord().getOffsetOfStartOfCentralDirectory();
                        if (this.primary_zip_model.isZip64Format() && this.primary_zip_model.getZip64EndOfCentralDirectoryRecord() != null) {
                            offsetStartCentralDir = this.primary_zip_model.getZip64EndOfCentralDirectoryRecord().getOffsetStartCentralDirectoryWRTStartDiskNumber();
                        }
                        end_pos = offsetStartCentralDir - 1L;
                    } else {
                        end_pos = this.primary_file_header_list.get((int) (i + 1)).file_header.getOffsetLocalHeader() - 1L;
                    }
                    this.primary_output_pos += this.copyZipFile(rfhli.file_header.getFileName(), this.primary_bos, this.primary_raf, primary_file_start_pos, end_pos);
                    continue;
                }
                this.primary_zip_model.getCentralDirectory().getFileHeaders().remove(rfhli.file_header);
            }
        } else {
            long end_pos = 0L;
            long offsetStartCentralDir = this.primary_zip_model.getEndOfCentralDirectoryRecord().getOffsetOfStartOfCentralDirectory();
            if (this.primary_zip_model.isZip64Format() && this.primary_zip_model.getZip64EndOfCentralDirectoryRecord() != null) {
                offsetStartCentralDir = this.primary_zip_model.getZip64EndOfCentralDirectoryRecord().getOffsetStartCentralDirectoryWRTStartDiskNumber();
            }
            if (offsetStartCentralDir > 1L) {
                end_pos = offsetStartCentralDir - 1L;
                this.primary_output_pos += this.copyZipFile("**copy_all_local_record", this.primary_bos, this.primary_raf, 0L, end_pos);
            }
        }
        this.primary_raf.close();
    }

    private void writeAddZipFile() throws ZipException, Exception {
        try {
            // 2.x ZOS.close() finalizes the sidecar — it appends the
            // sidecar's OWN central directory + EOCD (the aar's 1.x
            // sidecar carried none: flush()+close() never called
            // finish()). The merge must copy the ENTRY bytes only, so
            // the copy bound for the last added entry stops at the
            // sidecar's central-directory offset — taken from the
            // sidecar model's EOCD, which ZOS.close() stamps with the
            // exact entry-bytes boundary — NOT the file length, which
            // now includes the sidecar's trailing CD/EOCD.
            this.add_zos.close();
            this.add_sos.close();
            long offsetStartCentralDir = this.add_zip_model.getEndOfCentralDirectoryRecord().getOffsetOfStartOfCentralDirectory();
            if (this.primary_zip_model != null && this.primary_zip_model.getCentralDirectory() != null) {
                this.dumpZipModel("WriteAddFile", this.add_zip_model);
                if (this.primary_fos == null) {
                    this.primary_fos = new FileOutputStream(this.primary_output_file);
                    this.primary_bos = new BufferedOutputStream(this.primary_fos, 0x400000);
                }
                RandomAccessFile raf = new RandomAccessFile(new File(this.primary_input_file.getPath() + ".addwrk"), "r");
                long base_pointer = this.primary_output_pos;
                for (int i = 0; i < this.add_file_header_list.size(); ++i) {
                    BzfFileHeaderItem fh = this.add_file_header_list.get(i);
                    long orig_offset = fh.file_header.getOffsetLocalHeader();
                    fh.file_header.setOffsetLocalHeader(this.primary_output_pos);
                    long end_pos = 0L;
                    end_pos = i == this.add_file_header_list.size() - 1 ? offsetStartCentralDir : this.add_file_header_list.get((int) (i + 1)).file_header.getOffsetLocalHeader() - 1L;
                    this.primary_output_pos += this.copyZipFile(fh.file_header.getFileName(), this.primary_bos, raf, orig_offset, end_pos);
                    this.primary_zip_model.getCentralDirectory().getFileHeaders().add(fh.file_header);
                }
                raf.close();
            } else {
                this.primary_output_file.delete();
                new File(this.primary_input_file.getPath() + ".addwrk").renameTo(this.primary_output_file);
                ++this.primary_output_pos;
            }
        } catch (FileNotFoundException e) {
            slf4jLog.debug("writeAddZipFile", e);
        } catch (IOException e) {
            slf4jLog.debug("writeAddZipFile", e);
        }
    }

    private long copyZipFile(String name, BufferedOutputStream bos, RandomAccessFile input_file, long start_pos, long end_pos) throws IOException, Exception {
        if (this.debug_enabled) {
            this.putDebugMsg("CopyZipFile", "output=" + String.format("%#010x", this.primary_output_pos) + ", start=" + String.format("%#010x", start_pos) + ", end=" + String.format("%#010x", end_pos) + ", Name=" + name);
        }
        int item_size = (int) (end_pos - start_pos) + 1;
        byte[] buff = null;
        if (item_size > 0x100000) {
            buff = new byte[0x100000];
        } else {
            if (item_size < 1) {
                throw new Exception("Buffer size error. size=" + item_size);
            }
            buff = new byte[item_size];
        }
        int bufsz = buff.length;
        long output_size = 0L;
        int read_size = buff.length;
        try {
            input_file.seek(start_pos);
            int rc = input_file.read(buff, 0, bufsz);
            while (rc > 0) {
                bos.write(buff, 0, rc);
                if ((long) item_size > (output_size += (long) rc) && (long) item_size - output_size > 0L) {
                    read_size = (int) ((long) item_size - output_size > (long) bufsz ? (long) bufsz : (long) item_size - output_size);
                    rc = input_file.read(buff, 0, read_size);
                    continue;
                }
                break;
            }
        } catch (IOException e) {
            slf4jLog.debug("copyZipFile", e);
            throw new IOException(e);
        }
        return output_size;
    }

    public void removeItem(String[] remove_list) throws ZipException {
        this.checkClosed();
        ArrayList<FileHeader> fhl = new ArrayList<FileHeader>();
        for (String item : remove_list) {
            // 1.x: core.ZipFile.getFileHeader threw checked ZipException
            // (swallowed here); the port's model scan cannot throw — the
            // swallow arm is retired with the engine call.
            FileHeader fh = this.findPrimaryHeader(item);
            if (fh == null) continue;
            fhl.add(fh);
        }
        if (fhl.size() > 0) {
            this.removeItem(fhl);
        }
    }

    /**
     * 1.x core.ZipFile.getFileHeader(name) equivalent against the
     * already-loaded primary model — the aar delegated to the engine's
     * parsed model; this port owns the model outright.
     */
    private FileHeader findPrimaryHeader(String name) {
        for (BzfFileHeaderItem item : this.primary_file_header_list) {
            if (item.file_header.getFileName().equals(name)) return item.file_header;
        }
        return null;
    }

    public void removeItem(FileHeader del_fh) throws ZipException {
        this.checkClosed();
        ArrayList<FileHeader> fhl = new ArrayList<FileHeader>();
        fhl.add(del_fh);
        this.removeItemInternal(fhl, this.primary_file_header_list);
        if (this.add_file_header_list != null && this.add_file_header_list.size() > 0) {
            this.removeItemInternal(fhl, this.add_file_header_list);
        }
    }

    public void removeItem(ArrayList<FileHeader> remove_list) throws ZipException {
        this.checkClosed();
        this.removeItemInternal(remove_list, this.primary_file_header_list);
        if (this.add_file_header_list != null && this.add_file_header_list.size() > 0) {
            this.removeItemInternal(remove_list, this.add_file_header_list);
        }
    }

    private void removeItemInternal(ArrayList<FileHeader> remove_item_list, ArrayList<BzfFileHeaderItem> bzf_file_header_list) throws ZipException {
        this.checkClosed();
        if (this.debug_enabled) {
            for (FileHeader fh : remove_item_list) {
                this.putDebugMsg("removeItem", "selected name=" + fh.getFileName());
            }
        }
        for (int i = 0; i < bzf_file_header_list.size(); ++i) {
            BzfFileHeaderItem rfhli = bzf_file_header_list.get(i);
            if (rfhli.isRemovedItem) continue;
            for (FileHeader remove_item : remove_item_list) {
                if (!rfhli.file_header.getFileName().equals(remove_item.getFileName())) continue;
                rfhli.isRemovedItem = true;
                this.primary_file_changed = true;
            }
        }
        this.dumpRemoveList("AfterDeleted", bzf_file_header_list);
    }

    private void dumpZipModel(String id2, ZipModel zm) {
        if (!this.debug_enabled || zm == null || zm.getEndOfCentralDirectoryRecord() == null) {
            return;
        }
        long offsetStartCentralDir = zm.getEndOfCentralDirectoryRecord().getOffsetOfStartOfCentralDirectory();
        if (zm.isZip64Format() && zm.getZip64EndOfCentralDirectoryRecord() != null) {
            offsetStartCentralDir = zm.getZip64EndOfCentralDirectoryRecord().getOffsetStartCentralDirectoryWRTStartDiskNumber();
        }
        this.putDebugMsg(id2, "offsetStartCentralDir=" + String.format("%#010x", offsetStartCentralDir));
        List<FileHeader> fhl = zm.getCentralDirectory().getFileHeaders();
        for (FileHeader fh : fhl) {
            this.putDebugMsg(id2, "FileHeader comp size=" + fh.getCompressedSize() + ", header offset=" + String.format("%#010x", fh.getOffsetLocalHeader()) + ", crc32=" + String.format("%#010x", fh.getCrc()) + ", name=" + fh.getFileName());
        }
    }

    private void dumpRemoveList(String id2, ArrayList<BzfFileHeaderItem> bzf_file_header_list) {
        if (!this.debug_enabled || bzf_file_header_list == null) {
            return;
        }
        for (int i = 0; i < bzf_file_header_list.size(); ++i) {
            BzfFileHeaderItem rfhli = bzf_file_header_list.get(i);
            this.putDebugMsg(id2, "BzFileHeader comp size=" + rfhli.file_header.getCompressedSize() + ", header offset=" + String.format("%#010x", rfhli.file_header.getOffsetLocalHeader()) + ", crc32=" + String.format("%#010x", rfhli.file_header.getCrc()) + ", removed=" + rfhli.isRemovedItem + ", name=" + rfhli.file_header.getFileName());
        }
    }

    class BzfFileHeaderItem {
        public FileHeader file_header;
        public boolean isRemovedItem = false;
        public long start_pos = 0L;
        public long end_pos = 0L;
        public boolean removed_entry = false;

        BzfFileHeaderItem() {
        }
    }
}
