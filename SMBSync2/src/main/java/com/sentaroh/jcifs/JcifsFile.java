package com.sentaroh.jcifs;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.MalformedURLException;

import jcifs.smb.SmbException;
import jcifs.smb.SmbFile;

/**
 * Clean-room reimplementation of the former binary-only JcifsFile-1.0.9
 * wrapper (com.sentaroh.jcifs), ported in phase06 to the single
 * org.codelibs:jcifs 2.1.39 backend. Public surface identical to the
 * former binary (verified by javap diff); per-level dispatch collapses to
 * one SmbFile handle. Close() keeps the historical asymmetry: the SMB1
 * backend of the old binary had no close(), and the wrapper made close()
 * a no-op for level 1 — preserved (codelibs SmbFile.close() is idempotent
 * and safe for all levels, but level-1 parity is kept to minimise
 * behavioural delta).
 */
public class JcifsFile {
    private int mSmbLevel = 1;
    private JcifsAuth mAuth = null;
    private SmbFile mSmbFile = null;

    public JcifsFile(String url, JcifsAuth auth) throws MalformedURLException, JcifsException {
        if (auth == null) {
            throw new JcifsException("JcifsAuth is null.");
        }
        this.mSmbLevel = auth.getSmbLevel();
        this.mAuth = auth;
        // codelibs SmbFile(String, CIFSContext) declares only
        // MalformedURLException (errors surface at first use, not in the
        // constructor — unlike the jcifsng forks, which declared
        // SmbException here).
        this.mSmbFile = new SmbFile(url, auth.getSmb214Auth());
    }

    private JcifsFile(SmbFile smbFile, JcifsAuth auth) throws JcifsException {
        this.mSmbLevel = auth.getSmbLevel();
        this.mAuth = auth;
        this.mSmbFile = smbFile;
    }

    public boolean isSmb1File() {
        return this.mSmbLevel == JcifsAuth.JCIFS_FILE_SMB1;
    }

    public boolean isSmb201File() {
        return this.mSmbLevel == JcifsAuth.JCIFS_FILE_SMB201;
    }

    public boolean isSmb211File() {
        return this.mSmbLevel == JcifsAuth.JCIFS_FILE_SMB211;
    }

    public boolean isSmb212File() {
        return this.mSmbLevel == JcifsAuth.JCIFS_FILE_SMB212;
    }

    public boolean isSmb214File() {
        return this.mSmbLevel == JcifsAuth.JCIFS_FILE_SMB214;
    }

    public SmbFile getSmb214File() {
        return this.mSmbFile;
    }

    public boolean exists() throws JcifsException {
        try {
            return this.mSmbFile.exists();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public void delete() throws JcifsException {
        try {
            this.mSmbFile.delete();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public void mkdir() throws JcifsException {
        try {
            this.mSmbFile.mkdir();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public void mkdirs() throws JcifsException {
        try {
            this.mSmbFile.mkdirs();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public int getAttributes() throws JcifsException {
        try {
            return this.mSmbFile.getAttributes();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public InputStream getInputStream() throws JcifsException {
        try {
            return this.mSmbFile.getInputStream();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        } catch (java.io.IOException e) {
            throw new JcifsException(e, -1, e.getCause());
        }
    }

    public OutputStream getOutputStream() throws JcifsException {
        try {
            return this.mSmbFile.getOutputStream();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        } catch (java.io.IOException e) {
            throw new JcifsException(e, -1, e.getCause());
        }
    }

    public void close() throws JcifsException {
        if (this.mSmbLevel == JcifsAuth.JCIFS_FILE_SMB1) {
            return; // historical: the SMB1 backend had no close(); no-op kept
        }
        // codelibs SmbFile.close() declares no checked exception (internal
        // failure handling); the old wrapper swallowed close failures.
        this.mSmbFile.close();
    }

    public void connect() throws JcifsException {
        try {
            this.mSmbFile.connect();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        } catch (java.io.IOException e) {
            throw new JcifsException(e, -1, e.getCause());
        }
    }

    public void createNew() throws JcifsException {
        try {
            this.mSmbFile.createNewFile();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public String getName() {
        return this.mSmbFile.getName();
    }

    public String getPath() {
        return this.mSmbFile.getPath();
    }

    public String getCanonicalPath() {
        return this.mSmbFile.getCanonicalPath();
    }

    public String getShare() {
        return this.mSmbFile.getShare();
    }

    public int getType() throws JcifsException {
        try {
            return this.mSmbFile.getType();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public String getUncPath() {
        return this.mSmbFile.getUncPath();
    }

    public String getParent() {
        return this.mSmbFile.getParent();
    }

    public boolean canRead() throws JcifsException {
        try {
            return this.mSmbFile.canRead();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public boolean canWrite() throws JcifsException {
        try {
            return this.mSmbFile.canWrite();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public boolean isDirectory() throws JcifsException {
        try {
            return this.mSmbFile.isDirectory();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public boolean isFile() throws JcifsException {
        try {
            return this.mSmbFile.isFile();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public boolean isHidden() throws JcifsException {
        try {
            return this.mSmbFile.isHidden();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public long length() throws JcifsException {
        try {
            return this.mSmbFile.length();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public String[] list() throws JcifsException {
        try {
            return this.mSmbFile.list();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public JcifsFile[] listFiles() throws JcifsException {
        try {
            SmbFile[] files = this.mSmbFile.listFiles();
            if (files == null) {
                return null;
            }
            JcifsFile[] result = new JcifsFile[files.length];
            for (int i = 0; i < files.length; i++) {
                result[i] = new JcifsFile(files[i], this.mAuth);
            }
            return result;
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public void renameTo(JcifsFile d) throws JcifsException {
        try {
            if (d == null || d.getSmb214File() == null) {
                throw new JcifsException("Null SMB file specified.");
            }
            this.mSmbFile.renameTo(d.getSmb214File());
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public JcifsAuth getAuth() {
        return this.mAuth;
    }

    public void setLastModified(long lm) throws JcifsException {
        try {
            this.mSmbFile.setLastModified(lm);
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }

    public long getLastModified() throws JcifsException {
        try {
            return this.mSmbFile.lastModified();
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        }
    }
}
