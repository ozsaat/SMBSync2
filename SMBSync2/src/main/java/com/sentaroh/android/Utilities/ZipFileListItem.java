package com.sentaroh.android.Utilities;

import java.io.Externalizable;
import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectOutput;
import java.io.Serializable;

/**
 * Clean-room port of the Utilities-1.0.19 aar's ZipFileListItem
 * (bytecode-recovered semantics, phase17 Stage A' leaf): the zip tree
 * listing item carried on the SyncThread work area (worker memory only
 * — never persisted, never crosses processes; the computed
 * serialVersionUID moves freely with the shape-identical source).
 *
 * Externalizable wire order frozen by oracle (ZipFileListItemTest):
 * fileName, parentDir, isDirectory, isEncrypted, isUtf8Encoding,
 * uncompLength, lastModTime, zipFileType, compLength, compMethod.
 */
public class ZipFileListItem
        implements Serializable,
        Externalizable {

    private String file_name = "";
    private String parent_directory = "";
    private boolean isDirectory = false;
    private boolean isEncrypted = false;
    private boolean isUtf8Encoding = false;
    private long file_uncomp_length = 0L;
    private long file_comp_length = 0L;
    private long file_last_mod_time = 0L;
    public static final String ZIP_TYPE_GZ = "gz";
    public static final String ZIP_TYPE_ZIP = "zip";
    public static final String ZIP_TYPE_TGZ = "tgz";
    private String zip_file_type = "zip";
    private int zipCompMethod = 0;

    public String getZipFileType() {
        return this.zip_file_type;
    }

    public void setZipFileType(String p) {
        this.zip_file_type = p;
    }

    public void setCompressionMethod(int p) {
        this.zipCompMethod = p;
    }

    public int getCompressionMethod() {
        return this.zipCompMethod;
    }

    public ZipFileListItem() {
    }

    public ZipFileListItem(String file_name, String parent_dir, boolean isDir, boolean is_enc,
                           long file_length, long last_mod_time, long comp_size,
                           int zip_comp_method, boolean utf8_encoding) {
        this.file_name = file_name;
        this.isDirectory = isDir;
        this.isEncrypted = is_enc;
        this.parent_directory = parent_dir;
        this.file_uncomp_length = file_length;
        this.file_last_mod_time = last_mod_time;
        this.isUtf8Encoding = utf8_encoding;
        this.file_comp_length = comp_size;
        this.zipCompMethod = zip_comp_method;
    }

    public void dump() {
        android.util.Log.v("ZipFileListItem", "File name=" + this.file_name
                + ", Parent=" + this.parent_directory
                + ", isDirectory=" + this.isDirectory
                + ", length=" + this.file_uncomp_length
                + ", lastModified=" + StringUtil.convDateTimeTo_YearMonthDayHourMinSecMili(this.file_last_mod_time)
                + ", UTF8=" + this.isUtf8Encoding);
    }

    public String getFileName() {
        return this.file_name;
    }

    public String getParentDirectory() {
        return this.parent_directory;
    }

    public String getPath() {
        if (this.parent_directory.equals("")) {
            return this.file_name;
        }
        return this.parent_directory + "/" + this.file_name;
    }

    public long getFileLength() {
        return this.file_uncomp_length;
    }

    public long getLastModifiedTime() {
        return this.file_last_mod_time;
    }

    public long getCompressedFileLength() {
        return this.file_comp_length;
    }

    public boolean isDirectory() {
        return this.isDirectory;
    }

    public boolean isEncrypted() {
        return this.isEncrypted;
    }

    public boolean isUtf8Encoding() {
        return this.isUtf8Encoding;
    }

    @Override
    public void readExternal(ObjectInput input) throws IOException, ClassNotFoundException {
        this.file_name = input.readUTF();
        this.parent_directory = input.readUTF();
        this.isDirectory = input.readBoolean();
        this.isEncrypted = input.readBoolean();
        this.isUtf8Encoding = input.readBoolean();
        this.file_uncomp_length = input.readLong();
        this.file_last_mod_time = input.readLong();
        this.zip_file_type = input.readUTF();
        this.file_comp_length = input.readLong();
        this.zipCompMethod = input.readInt();
    }

    @Override
    public void writeExternal(ObjectOutput output) throws IOException {
        output.writeUTF(this.file_name);
        output.writeUTF(this.parent_directory);
        output.writeBoolean(this.isDirectory);
        output.writeBoolean(this.isEncrypted);
        output.writeBoolean(this.isUtf8Encoding);
        output.writeLong(this.file_uncomp_length);
        output.writeLong(this.file_last_mod_time);
        output.writeUTF(this.zip_file_type);
        output.writeLong(this.file_comp_length);
        output.writeInt(this.zipCompMethod);
    }
}
