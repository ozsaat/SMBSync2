package com.sentaroh.android.SMBSync2;

import com.sentaroh.android.Utilities.Base64Compat;

import java.io.*;
import java.nio.charset.StandardCharsets;

/** External profiles are untrusted, including the password probe and legacy rows. */
final class ProfileInput implements Closeable {
    static final int MAX_LINE = 512 * 1024;
    static final int MAX_CHARS = 8 * 1024 * 1024;
    private final BufferedReader in;
    private int remaining = MAX_CHARS;
    private int records;
    private boolean afterCr;

    ProfileInput(File file) throws IOException {
        this(new FileInputStream(file));
    }

    ProfileInput(InputStream stream) {
        this(new InputStreamReader(stream, StandardCharsets.UTF_8.newDecoder()));
    }

    ProfileInput(Reader reader) {
        in = new BufferedReader(reader);
    }

    String readLine() throws IOException {
        StringBuilder line = new StringBuilder();
        for (;;) {
            int c = in.read();
            if (c < 0 && line.length() == 0) return null;
            if (--remaining < 0) throw new IOException();
            boolean skip = afterCr && c == '\n';
            afterCr = c == '\r';
            if (skip) continue;
            if (c < 0 || c == '\n' || c == '\r') {
                if (++records > 4096) throw new IOException();
                return line.toString();
            }
            if (line.length() == MAX_LINE) throw new IOException();
            line.append((char) c);
        }
    }

    static byte[] base64(String value) {
        if (value.isEmpty()) throw new IllegalArgumentException();
        byte[] bytes = Base64Compat.decode(value, Base64Compat.NO_WRAP);
        if (!value.equals(Base64Compat.encodeToString(bytes, Base64Compat.NO_WRAP)))
            throw new IllegalArgumentException();
        return bytes;
    }

    @Override public void close() throws IOException {
        in.close();
    }
}
