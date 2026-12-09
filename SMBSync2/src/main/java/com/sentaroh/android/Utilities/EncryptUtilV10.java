/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE
OR OTHER DEALINGS IN THE SOFTWARE.

*/
package com.sentaroh.android.Utilities;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * phase26 credential-store v10 engine (MISSION_V2 phase26: "New in-repo
 * crypto (replacing the phase17 ported-but-compatible EncryptUtil
 * algorithms): AES-256-GCM, random IV prepended, key from
 * AndroidKeyStore-wrapped SecureRandom material. No PBE, no fixed salt,
 * no MD5-IV").
 *
 * Wire format (v10 envelope, credential-store internal only — exported
 * profiles keep their own PROF-version envelope):
 *
 *   byte[0..12)  : 96-bit IV, fresh SecureRandom per encrypt() call
 *   byte[12..$)  : AES-256-GCM ciphertext+tag (128-bit tag)
 *
 * What this class deliberately does NOT do:
 *  - no PBE / KDF: the AES key is random 256-bit material, generated
 *    once by KeyStoreUtil's SecureRandom path and re-wrapped there
 *    under the AndroidKeyStore RSA key (the "key from
 *    AndroidKeyStore-wrapped SecureRandom material" contract). This
 *    class only consumes a key already delivered as bytes/SecretKey.
 *  - no fixed salt, no deterministic IV, no time-prefix: replaced the
 *    v9 weaknesses (fixed salt, IV=MD5(key), 8-char MD5(now) prefix).
 *  - null-on-failure facade contract preserved from EncryptUtil:
 *    encrypt()/decrypt() return null on ANY failure — SyncTaskUtil's
 *    save paths abort on null (pinned in EncryptUtilV10Test).
 *
 * The v9 EncryptUtil stays untouched and alive: old data (exported
 * profiles, pre-v10 stores) decrypts through it; only NEW internal
 * writes adopt the v10 envelope (reader ladders route by PROF-version
 * prefix, never by ciphertext sniffing).
 *
 * Pure-JVM testability: nothing here touches Android APIs; the app
 * passes the AndroidKeyStore-unwrapped key bytes in.
 */
public class EncryptUtilV10 {

    static final int IV_LENGTH_BYTES = 12;
    static final int TAG_LENGTH_BITS = 128;
    static final int KEY_LENGTH_BITS = 256;
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String KEY_ALGORITHM = "AES";

    private static final SecureRandom RANDOM = new SecureRandom();

    private EncryptUtilV10() {
    }

    /**
     * Generate fresh 256-bit key material from the process-wide
     * SecureRandom. KeyStoreUtil wraps the returned bytes under the
     * AndroidKeyStore RSA key and persists the wrapped blob; the raw
     * material NEVER reaches storage.
     */
    public static byte[] generateKeyMaterial() {
        byte[] keyMaterial = new byte[KEY_LENGTH_BITS / 8];
        RANDOM.nextBytes(keyMaterial);
        return keyMaterial;
    }

    /**
     * Fresh 96-bit IV. Exposed for tests and for future envelope
     * variants; encrypt() calls it internally.
     */
    static byte[] generateIv() {
        byte[] iv = new byte[IV_LENGTH_BYTES];
        RANDOM.nextBytes(iv);
        return iv;
    }

    /**
     * Encrypt UTF-8 text under AES-256-GCM with a fresh random IV
     * prepended to the output. Returns null on any failure or null
     * input (facade contract).
     */
    public static byte[] encrypt(String inStr, byte[] keyMaterial) {
        byte[] encrypted = null;
        if (inStr != null && keyMaterial != null && keyMaterial.length == KEY_LENGTH_BITS / 8) {
            try {
                byte[] iv = generateIv();
                SecretKey key = new SecretKeySpec(keyMaterial, KEY_ALGORITHM);
                Cipher cipher = Cipher.getInstance(TRANSFORMATION);
                cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
                byte[] ct = cipher.doFinal(stringToUtf8(inStr));
                encrypted = new byte[iv.length + ct.length];
                System.arraycopy(iv, 0, encrypted, 0, iv.length);
                System.arraycopy(ct, 0, encrypted, iv.length, ct.length);
            } catch (GeneralSecurityException e) {
                // null-on-failure facade contract: callers treat null as
                // "abort the save"; v9's printStackTrace habit is NOT
                // kept here — credential material must never reach logs
                encrypted = null;
            }
        }
        return encrypted;
    }

    /**
     * Decrypt an encrypt() envelope: IV from the first 12 bytes,
     * AES-GCM open for the remainder. Returns null on any failure
     * (wrong key, tampered/tag-invalid, truncated, null input) —
     * the same silent-null contract the v9 reader ladder depends on.
     */
    public static String decrypt(byte[] encrypted_array, byte[] keyMaterial) {
        String decrypted = null;
        if (encrypted_array != null && keyMaterial != null
                && keyMaterial.length == KEY_LENGTH_BITS / 8
                && encrypted_array.length > IV_LENGTH_BYTES) {
            try {
                byte[] iv = Arrays.copyOfRange(encrypted_array, 0, IV_LENGTH_BYTES);
                byte[] ct = Arrays.copyOfRange(encrypted_array, IV_LENGTH_BYTES,
                        encrypted_array.length);
                SecretKey key = new SecretKeySpec(keyMaterial, KEY_ALGORITHM);
                Cipher cipher = Cipher.getInstance(TRANSFORMATION);
                cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
                byte[] pt = cipher.doFinal(ct);
                if (pt != null) decrypted = utf8ToString(pt);
            } catch (GeneralSecurityException e) {
                // AEADBadTagException (wrong key/tamper) lands here:
                // silent null, mirroring v9's empty-BadPadding catch
                // that the profile ladder's fallback logic relies on.
                decrypted = null;
            }
        }
        return decrypted;
    }

    /** Convenience overload taking an already-built SecretKey. */
    public static byte[] encrypt(String inStr, SecretKey key) {
        return key == null ? null : encrypt(inStr, key.getEncoded());
    }

    /** Convenience overload taking an already-built SecretKey. */
    public static String decrypt(byte[] encrypted_array, SecretKey key) {
        return key == null ? null : decrypt(encrypted_array, key.getEncoded());
    }

    private static byte[] stringToUtf8(String s) {
        return s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private static String utf8ToString(byte[] b) {
        return new String(b, java.nio.charset.StandardCharsets.UTF_8);
    }
}
