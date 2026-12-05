package com.sentaroh.android.Utilities;

import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;

/**
 * Clean-room port of the Utilities-1.0.19 aar's EncryptUtil
 * (bytecode-recovered semantics, phase17 Stage A' leaf): the v9
 * profile/credential encryption — PBEWithSHAAnd256BitAES-CBC-BC with
 * the fixed KEY_PREFIX salt, 1024 iterations, 256-bit key, IV=MD5(key
 * material), AES/CBC/PKCS5, payload hex(MD5(nowMillis))[0..8)+
 * plaintext (decrypt strips exactly 8 chars).
 *
 * BEHAVIOUR-NEUTRAL BY CONSTRUCTION: the crypto weakness (fixed salt,
 * MD5-IV, 1024-iter PBE) is deliberate freeze — it is load-bearing in
 * every exported v9 profile and the credential store. The AES-GCM
 * redesign is phase26, which must keep THIS read path alive for old
 * data (the committed fixtures under src/test/resources/fixtures/
 * encryptutil-v9/ are the old-writer evidence its migration drill
 * re-uses).
 *
 * Upstream quirks preserved byte-for-byte (frozen by
 * EncryptUtilFixtureTest): the BadPaddingException catch block is
 * EMPTY — wrong keys return null silently, and SyncTaskUtil's decrypt
 * ladder treats that null as "try the old password prefix". The
 * generate* catch blocks printStackTrace (visible in logcat as they
 * always were).
 */
public class EncryptUtil {
    private static final byte[] KEY_PREFIX = new byte[]{-47, 66, 32, -127, -102, -51, 79, -69, 57, 85, -91, -42, 74, -116};
    private static final String ALGORITM = "AES/CBC/PKCS5Padding";

    public EncryptUtil() {
    }

    public static final String makeSHA1Hash(String input) throws NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance("SHA1");
        md.reset();
        byte[] buffer = input.getBytes();
        md.update(buffer);
        byte[] digest = md.digest();
        String hexStr = "";
        for (int i = 0; i < digest.length; ++i) {
            hexStr = hexStr + Integer.toString((digest[i] & 0xFF) + 256, 16).substring(1);
        }
        return hexStr;
    }

    public static CipherParms initEncryptEnv(String passwd) {
        CipherParms ep = new CipherParms();
        ep.iv = EncryptUtil.generateInitializationVector(passwd);
        ep.key = EncryptUtil.generateKey(passwd);
        return ep;
    }

    public static CipherParms initDecryptEnv(String passwd) {
        CipherParms ep = new CipherParms();
        ep.iv = EncryptUtil.generateInitializationVector(passwd);
        ep.key = EncryptUtil.generateKey(passwd);
        return ep;
    }

    private static IvParameterSpec generateInitializationVector(String seed) {
        IvParameterSpec iv = null;
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            md.reset();
            byte[] buffer = seed.getBytes();
            md.update(buffer);
            byte[] digest = md.digest();
            iv = new IvParameterSpec(digest);
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
        }
        return iv;
    }

    private static SecretKey generateKey(String passWordStr) {
        SecretKey secretKey = null;
        if (passWordStr != null) {
            try {
                char[] password = passWordStr.toCharArray();
                PBEKeySpec keySpec = new PBEKeySpec(password, KEY_PREFIX, 1024, 256);
                SecretKeyFactory factory = SecretKeyFactory.getInstance("PBEWITHSHAAND256BITAES-CBC-BC");
                secretKey = factory.generateSecret(keySpec);
            } catch (NoSuchAlgorithmException e) {
                e.printStackTrace();
            } catch (InvalidKeySpecException e) {
                e.printStackTrace();
            }
        }
        return secretKey;
    }

    public static byte[] encrypt(String inStr, CipherParms ep) {
        byte[] encrypted = null;
        if (inStr != null && ep != null) {
            try {
                MessageDigest md = MessageDigest.getInstance("MD5");
                md.reset();
                String time = Long.toString(System.currentTimeMillis());
                byte[] buffer = time.getBytes();
                md.update(buffer);
                byte[] digest = md.digest();
                String md_str = StringUtil.getHexString(digest, 0, 16).substring(0, 8) + inStr;
                Cipher cipher = Cipher.getInstance(ALGORITM);
                cipher.init(Cipher.ENCRYPT_MODE, (Key) ep.key, ep.iv);
                encrypted = cipher.doFinal(md_str.getBytes());
            } catch (IllegalBlockSizeException e) {
                e.printStackTrace();
            } catch (BadPaddingException e) {
                e.printStackTrace();
            } catch (NoSuchAlgorithmException e) {
                e.printStackTrace();
            } catch (NoSuchPaddingException e) {
                e.printStackTrace();
            } catch (InvalidKeyException e) {
                e.printStackTrace();
            } catch (InvalidAlgorithmParameterException e) {
                e.printStackTrace();
            }
        }
        return encrypted;
    }

    public static String decrypt(byte[] encrypted_array, CipherParms ep) {
        String decrypted_data = null;
        if (encrypted_array != null && ep != null) {
            try {
                Cipher cipher = Cipher.getInstance(ALGORITM);
                cipher.init(Cipher.DECRYPT_MODE, (Key) ep.key, ep.iv);
                byte[] decrypted_array = cipher.doFinal(encrypted_array);
                if (decrypted_array != null) {
                    decrypted_data = new String(decrypted_array).substring(8);
                }
            } catch (IllegalBlockSizeException e) {
                e.printStackTrace();
            } catch (BadPaddingException e) {
                // upstream swallows wrong-key attempts SILENTLY — the
                // profile decrypt ladder relies on the null return to
                // fall back to the old password prefix. Do not log.
            } catch (NoSuchAlgorithmException e) {
                e.printStackTrace();
            } catch (NoSuchPaddingException e) {
                e.printStackTrace();
            } catch (InvalidKeyException e) {
                e.printStackTrace();
            } catch (InvalidAlgorithmParameterException e) {
                e.printStackTrace();
            }
        }
        return decrypted_data;
    }

    public static class CipherParms {
        public IvParameterSpec iv = null;
        public SecretKey key = null;
    }
}
