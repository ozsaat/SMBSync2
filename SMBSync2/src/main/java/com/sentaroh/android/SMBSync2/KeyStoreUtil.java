/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.

*/
package com.sentaroh.android.SMBSync2;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.preference.PreferenceManager;
import android.security.KeyPairGeneratorSpec;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import com.drew.lang.Charsets;
import com.sentaroh.android.Utilities.SafFile;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigInteger;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.MGF1ParameterSpec;
import java.util.Calendar;

import javax.crypto.Cipher;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.security.auth.x500.X500Principal;

public class KeyStoreUtil {
    final static String PROVIDER = "AndroidKeyStore";
    final static String ALGORITHM = "RSA";
    final static String CIPHER_TRANSFORMATION_BELOW_API27 = "RSA/ECB/PKCS1Padding";
    final static String CIPHER_TRANSFORMATION_ABOVE_API28 = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding";
//    final static boolean LOG_MESSAGE_ENABLED=false;

    private static Logger slf4jLog = LoggerFactory.getLogger(KeyStoreUtil.class);

    final static public String makeSHA1Hash(byte[] input) throws NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance("SHA1");
        md.reset();
        md.update(input);
        byte[] digest = md.digest();

        String hexStr = "";
        for (int i = 0; i < digest.length; i++) {
            hexStr +=  Integer.toString( ( digest[i] & 0xff ) + 0x100, 16).substring( 1 );
        }
        return hexStr;
    }

    final static public String makeSHA1Hash(String input) throws NoSuchAlgorithmException {
        return makeSHA1Hash(input.getBytes());
    }


    static final private String SAVED_KEY_ID="settings_key_store_util_save_key";
    static final private String KEY_PARE_CREATE_VERSION_KEY="settings_key_store_util_key_pare_version";
    static final private String KEY_PARE_CREATE_VERSION_API28="28";

    public static boolean isSavedKeyExists(Context c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        String saved_key=prefs.getString(SAVED_KEY_ID, "");
        if (saved_key.equals("")) return false;
        else return true;
    }

    public static void resetSavedKey(Context c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        prefs.edit().remove(SAVED_KEY_ID).commit();
    }

    public static String getGeneratedPasswordOldVersion(Context context, String alias) throws Exception {
//        Thread.dumpStack();
        slf4jLog.info("getGeneratedPasswordOldVersion entered");
        KeyStore keyStore = null;
        byte[] bytes = null;
        String saved_key="";
        String generated_password="";
        keyStore = KeyStore.getInstance(PROVIDER);
        keyStore.load(null);
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        saved_key=prefs.getString(SAVED_KEY_ID, "");
        if (!keyStore.containsAlias(alias) || saved_key.equals("")) {
            if (!keyStore.containsAlias(alias)) {
                KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance(ALGORITHM, PROVIDER);
                keyPairGenerator.initialize(createKeyPairGeneratorSpecBelowApi27(context, alias));
                keyPairGenerator.generateKeyPair();
            }

            PublicKey publicKey = keyStore.getCertificate(alias).getPublicKey();
//            PrivateKey privateKey = (PrivateKey) keyStore.getKey(alias, null);

            generated_password=generateRandomPassword(32, true, true, true, true);

            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION_BELOW_API27);
            cipher.init(Cipher.ENCRYPT_MODE, publicKey);
            bytes = cipher.doFinal(generated_password.getBytes(Charsets.UTF_8));

            saved_key=Base64.encodeToString(bytes, Base64.NO_WRAP);

            prefs.edit().putString(SAVED_KEY_ID, saved_key).commit();
        } else {
//            PublicKey publicKey = keyStore.getCertificate(alias).getPublicKey();
            PrivateKey privateKey = (PrivateKey) keyStore.getKey(alias, null);

            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION_BELOW_API27);
            cipher.init(Cipher.DECRYPT_MODE, privateKey);
            bytes = Base64.decode(saved_key, Base64.NO_WRAP);

            byte[] b = cipher.doFinal(bytes);
            generated_password=new String(b);
        }
        slf4jLog.info("getGeneratedPasswordOldVersion ended");
        return generated_password;
    }

    public static String getGeneratedPasswordNewVersion(Context context, String alias) throws Exception {
        slf4jLog.info("getGeneratedPasswordNewVersion entered");
//        Thread.dumpStack();
        KeyStore keyStore = null;
        byte[] bytes = null;
        String saved_key="";
        String generated_password="";
        keyStore = KeyStore.getInstance(PROVIDER);
        keyStore.load(null);
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        saved_key=prefs.getString(SAVED_KEY_ID, "");
        OAEPParameterSpec spec = new OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT);
        if (!keyStore.containsAlias(alias) || saved_key.equals("")) {
            if (!keyStore.containsAlias(alias)) {
                KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance(ALGORITHM, PROVIDER);
                if (Build.VERSION.SDK_INT>=28) {
                    prefs.edit().putString(KEY_PARE_CREATE_VERSION_KEY,KEY_PARE_CREATE_VERSION_API28).commit();
                    keyPairGenerator.initialize(createKeyGenParameterSpecAboveApi28(context, alias));
                } else {
                    keyPairGenerator.initialize(createKeyPairGeneratorSpecBelowApi27(context, alias));
                }
                keyPairGenerator.generateKeyPair();
            }

            String key_pare_version=prefs.getString(KEY_PARE_CREATE_VERSION_KEY,"0");
            PublicKey publicKey = keyStore.getCertificate(alias).getPublicKey();

            generated_password=generateRandomPassword(32, true, true, true, true);

            Cipher cipher = null;
            if (Build.VERSION.SDK_INT>=28 && key_pare_version.equals(KEY_PARE_CREATE_VERSION_API28)) {
                cipher = Cipher.getInstance(CIPHER_TRANSFORMATION_ABOVE_API28);
                cipher.init(Cipher.ENCRYPT_MODE, publicKey, spec);
            } else {
                cipher = Cipher.getInstance(CIPHER_TRANSFORMATION_BELOW_API27);
                cipher.init(Cipher.ENCRYPT_MODE, publicKey);
            }

            bytes = cipher.doFinal(generated_password.getBytes(Charsets.UTF_8));

            saved_key=Base64.encodeToString(bytes, Base64.NO_WRAP);

            prefs.edit().putString(SAVED_KEY_ID, saved_key).commit();
        } else {
            String key_pare_version=prefs.getString(KEY_PARE_CREATE_VERSION_KEY,"0");
            PrivateKey privateKey = (PrivateKey) keyStore.getKey(alias, null);

            Cipher cipher = null;
            if (Build.VERSION.SDK_INT>=28 && key_pare_version.equals(KEY_PARE_CREATE_VERSION_API28)) {
                cipher = Cipher.getInstance(CIPHER_TRANSFORMATION_ABOVE_API28);
                cipher.init(Cipher.DECRYPT_MODE, privateKey, spec);
            } else {
                cipher = Cipher.getInstance(CIPHER_TRANSFORMATION_BELOW_API27);
                cipher.init(Cipher.DECRYPT_MODE, privateKey);
            }

            bytes = Base64.decode(saved_key, Base64.NO_WRAP);

            byte[] b = cipher.doFinal(bytes);
            generated_password=new String(b);
        }
        slf4jLog.info("getGeneratedPasswordNewVersion ended");
        return generated_password;
    }

    // -------------------------------------------------------------------------
    // phase26: the v10 credential-store key material (MISSION_V2 phase26
    // "Key re-wrap: existing keystore-wrapped random passwords decrypted
    // once and re-wrapped under a freshly SecureRandom-generated key").
    //
    // Storage model: SharedPreferences key SAVED_KEY_ID_V10 holds a
    // VERSION-TAGGED blob: "10|" + Base64(RSA-wrapped 32-byte AES key
    // material). Routing is by the recognised tag, never by ciphertext
    // sniffing. The v9 SAVED_KEY_ID blob is NEVER deleted here — the
    // v9-format safety copy + the untouched v9 read paths keep a
    // downgrade losing nothing (old binaries silently skip unknown
    // versions; profile_v9.txt keeps decrypting under the v9 blob).
    //
    // AndroidKeyStore tiering (the plan's riskiest axis, probed BEFORE
    // this code landed — see the phase26 commit message for probe
    // transcripts): the re-wrap DECRYPTS with the OLD key in the OLD
    // padding mode selected by the RECORDED KEY_PARE_CREATE_VERSION
    // marker (PKCS1 for pre-28-marked keys even on newer devices), and
    // WRAPS the fresh material with the marker-selected mode of the
    // CURRENT device tier. An unconditional-OAEP rotation would strand
    // every pre-28 device; an unconditional-PKCS1 one wastes the
    // strong-padding tier — the marker routing avoids both traps.
    // -------------------------------------------------------------------------

    static final private String SAVED_KEY_ID_V10 = "settings_key_store_util_save_key_v10";
    static final private String SAVED_KEY_TAG_V10 = "10";
    static final private int V10_KEY_MATERIAL_BYTES = 32;

    /**
     * Obtain the v10 AES-256 key material, transparently creating or
     * migrating it on first use. Migration path ("decrypted once and
     * re-wrapped"): proves the v9 wrapped password still opens with
     * the OLD padding mode chosen by the recorded version marker (the
     * phase17 CleanAccess stranding check), then switches the app's
     * credential store over to fresh SecureRandom AES-256 material
     * WITHOUT deleting the v9 blob (which
     * the v9-format safety copy downgrade drill still needs).
     * Failures THROW (checked Exception) — callers in the reader/save
     * paths catch, log the stack to the debug log, and treat the
     * store as unreadable (credential writes abort; no null key
     * material is ever cached or persisted).
     */
    public static byte[] getGeneratedKeyMaterialV10(Context context, String alias) throws Exception {
        slf4jLog.info("getGeneratedKeyMaterialV10 entered");
        byte[] material = null;
        KeyStore keyStore = KeyStore.getInstance(PROVIDER);
        keyStore.load(null);
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        String tagged = prefs.getString(SAVED_KEY_ID_V10, "");
        if (!tagged.equals("") && tagged.startsWith(SAVED_KEY_TAG_V10 + "|")) {
            material = unwrapV10Material(keyStore, alias, prefs, tagged);
        } else {
            material = rotateOrCreateV10Material(keyStore, context, alias, prefs);
        }
        slf4jLog.info("getGeneratedKeyMaterialV10 ended");
        return material;
    }

    public static boolean isSavedKeyV10Exists(Context c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        String tagged = prefs.getString(SAVED_KEY_ID_V10, "");
        return !tagged.equals("") && tagged.startsWith(SAVED_KEY_TAG_V10 + "|");
    }

    /** Remove ONLY the v10 material (the recovery path — v9 blob survives). */
    public static void resetSavedKeyV10(Context c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        prefs.edit().remove(SAVED_KEY_ID_V10).commit();
    }

    private static byte[] unwrapV10Material(KeyStore keyStore, String alias,
                                             SharedPreferences prefs, String tagged) throws Exception {
        String b64 = tagged.substring(SAVED_KEY_TAG_V10.length() + 1);
        byte[] wrapped = Base64.decode(b64, Base64.NO_WRAP);
        PrivateKey privateKey = (PrivateKey) keyStore.getKey(alias, null);
        Cipher cipher = rsaCipherForStoredBlob(prefs, Cipher.DECRYPT_MODE);
        if (isOaepMode(prefs)) {
            // phase26-review: pass the explicit OAEPParameterSpec on
            // DECRYPT too — the encrypt side passes it, and relying on
            // the provider default for the parameter pair is a
            // latent cross-implementation trap (the untouched v9
            // decrypt path passes the spec explicitly).
            OAEPParameterSpec spec = new OAEPParameterSpec("SHA-256", "MGF1",
                    MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT);
            cipher.init(Cipher.DECRYPT_MODE, privateKey, spec);
        } else {
            cipher.init(Cipher.DECRYPT_MODE, privateKey);
        }
        byte[] material = cipher.doFinal(wrapped);
        if (material == null || material.length != V10_KEY_MATERIAL_BYTES) {
            throw new IllegalStateException("v10 key material has wrong length");
        }
        return material;
    }

    /**
     * Create the v10 material, or migrate it from a v9 store. The
     * migration decrypts the EXISTING v9 wrapped password ONCE under
     * the OLD padding mode (marker-routed) purely as a STRANDING CHECK
     * — proof the alias/key still opens before we commit to the new
     * material — then proceeds with fresh SecureRandom material.
     */
    private static byte[] rotateOrCreateV10Material(KeyStore keyStore, Context context,
                                                    String alias, SharedPreferences prefs) throws Exception {
        ensureKeyPairExists(keyStore, context, alias, prefs);

        // Stranding check + old-data proof: if a v9 blob exists it MUST
        // still decrypt under the OLD padding mode. Failure propagates
        // (null-returning callers abort) — a stranded v9 store must not
        // be papered over by minting unrelated v10 material.
        String saved_key_v9 = prefs.getString(SAVED_KEY_ID, "");
        if (!saved_key_v9.equals("")) {
            decryptLegacySavedPassword(keyStore, alias, prefs, saved_key_v9);
        }

        byte[] material = com.sentaroh.android.Utilities.EncryptUtilV10.generateKeyMaterial();
        PublicKey publicKey = keyStore.getCertificate(alias).getPublicKey();
        Cipher cipher = rsaCipherForStoredBlob(prefs, Cipher.ENCRYPT_MODE);
        if (isOaepMode(prefs)) {
            OAEPParameterSpec spec = new OAEPParameterSpec("SHA-256", "MGF1",
                    MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT);
            cipher.init(Cipher.ENCRYPT_MODE, publicKey, spec);
        } else {
            cipher.init(Cipher.ENCRYPT_MODE, publicKey);
        }
        byte[] wrapped = cipher.doFinal(material);
        String tagged = SAVED_KEY_TAG_V10 + "|" + Base64.encodeToString(wrapped, Base64.NO_WRAP);
        prefs.edit().putString(SAVED_KEY_ID_V10, tagged).commit();
        return material;
    }

    /**
     * Marker-routed RSA cipher for OUR stored blobs (v10 + stranding
     * check): the transformation matches the padding mode the EXISTING
     * alias key was created under — an API28+ device whose key was
     * CREATED pre-28 keeps PKCS1 for that key (the recorded marker says
     * so), keys created on 28+ use OAEP. This is the exact predicate
     * the untouched v9 paths use for THEIR blobs.
     */
    private static Cipher rsaCipherForStoredBlob(SharedPreferences prefs, int opmode) throws Exception {
        if (isOaepMode(prefs)) {
            return Cipher.getInstance(CIPHER_TRANSFORMATION_ABOVE_API28);
        } else {
            return Cipher.getInstance(CIPHER_TRANSFORMATION_BELOW_API27);
        }
    }

    /** True when the CURRENT device + recorded creation marker select OAEP. */
    private static boolean isOaepMode(SharedPreferences prefs) {
        String key_pare_version = prefs.getString(KEY_PARE_CREATE_VERSION_KEY, "0");
        return Build.VERSION.SDK_INT >= 28 && key_pare_version.equals(KEY_PARE_CREATE_VERSION_API28);
    }

    /** The stranding-check decrypt of the v9 blob (OLD padding mode). */
    private static void decryptLegacySavedPassword(KeyStore keyStore, String alias,
                                                    SharedPreferences prefs, String saved_key_v9) throws Exception {
        String key_pare_version = prefs.getString(KEY_PARE_CREATE_VERSION_KEY, "0");
        PrivateKey privateKey = (PrivateKey) keyStore.getKey(alias, null);
        byte[] wrapped = Base64.decode(saved_key_v9, Base64.NO_WRAP);
        Cipher cipher;
        if (Build.VERSION.SDK_INT >= 28 && key_pare_version.equals(KEY_PARE_CREATE_VERSION_API28)) {
            OAEPParameterSpec spec = new OAEPParameterSpec("SHA-256", "MGF1",
                    MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT);
            cipher = Cipher.getInstance(CIPHER_TRANSFORMATION_ABOVE_API28);
            cipher.init(Cipher.DECRYPT_MODE, privateKey, spec);
        } else {
            cipher = Cipher.getInstance(CIPHER_TRANSFORMATION_BELOW_API27);
            cipher.init(Cipher.DECRYPT_MODE, privateKey);
        }
        byte[] opened = cipher.doFinal(wrapped);
        if (opened == null || opened.length == 0) {
            throw new IllegalStateException("legacy saved key failed to open");
        }
    }

    /** Key-pair existence + marker bookkeeping shared by both v10 paths. */
    private static void ensureKeyPairExists(KeyStore keyStore, Context context,
                                            String alias, SharedPreferences prefs) throws Exception {
        if (!keyStore.containsAlias(alias)) {
            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance(ALGORITHM, PROVIDER);
            if (Build.VERSION.SDK_INT >= 28) {
                prefs.edit().putString(KEY_PARE_CREATE_VERSION_KEY, KEY_PARE_CREATE_VERSION_API28).commit();
                keyPairGenerator.initialize(createKeyGenParameterSpecAboveApi28(context, alias));
            } else {
                keyPairGenerator.initialize(createKeyPairGeneratorSpecBelowApi27(context, alias));
            }
            keyPairGenerator.generateKeyPair();
        }
    }

    private static String generateRandomPassword(int max_length, boolean upperCase, boolean lowerCase, boolean numbers, boolean specialCharacters)
    {
        String upperCaseChars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        String lowerCaseChars = "abcdefghijklmnopqrstuvwxyz";
        String numberChars = "0123456789";
        String specialChars = "!@#$%^&*()_-+=<>?/{}~|";
        String allowedChars = "";

        // phase26: Random -> SecureRandom (MISSION_V2 "Random→SecureRandom
        // new-key generation"). The v9 generated_password is 32 chars of
        // mixed-case/digits/specials; SecureRandom keeps the same alphabet
        // and length contract, only the entropy source changes.
        SecureRandom rn = new SecureRandom();
        StringBuilder sb = new StringBuilder(max_length);

        //this will fulfill the requirements of atleast one character of a type.
        if(upperCase) {
            allowedChars += upperCaseChars;
            sb.append(upperCaseChars.charAt(rn.nextInt(upperCaseChars.length()-1)));
        }

        if(lowerCase) {
            allowedChars += lowerCaseChars;
            sb.append(lowerCaseChars.charAt(rn.nextInt(lowerCaseChars.length()-1)));
        }

        if(numbers) {
            allowedChars += numberChars;
            sb.append(numberChars.charAt(rn.nextInt(numberChars.length()-1)));
        }

        if(specialCharacters) {
            allowedChars += specialChars;
            sb.append(specialChars.charAt(rn.nextInt(specialChars.length()-1)));
        }


        //fill the allowed length from different chars now.
        for(int i=sb.length();i < max_length;++i){
            sb.append(allowedChars.charAt(rn.nextInt(allowedChars.length())));
        }

        return  sb.toString();
    }
    private static KeyPairGeneratorSpec createKeyPairGeneratorSpecBelowApi27(Context context, String alias){
//        Thread.dumpStack();
        slf4jLog.info("createKeyPairGeneratorSpecBelowApi27 entered");
        Calendar start = Calendar.getInstance();
        Calendar end = Calendar.getInstance();
        end.add(Calendar.YEAR, 100);

        KeyPairGeneratorSpec kgs=new KeyPairGeneratorSpec.Builder(context)
                .setAlias(alias)
                .setSubject(new X500Principal(String.format("CN=%s", alias)))
                .setSerialNumber(BigInteger.valueOf(1000000))
                .setStartDate(start.getTime())
                .setEndDate(end.getTime())
                .build();
        slf4jLog.info("createKeyPairGeneratorSpecBelowApi27 ended");
        return kgs;
    }

    private static KeyGenParameterSpec createKeyGenParameterSpecAboveApi28(Context context, String alias){
        slf4jLog.info("createKeyGenParameterSpecAboveApi28 entered");
//        Thread.dumpStack();
//        Calendar start = Calendar.getInstance();
//        Calendar end = Calendar.getInstance();
//        end.add(Calendar.YEAR, 100);

        KeyGenParameterSpec kgs=new KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_DECRYPT|KeyProperties.PURPOSE_ENCRYPT)
                .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA512)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_OAEP)
                .build();
        slf4jLog.info("createKeyGenParameterSpecAboveApi28 ended");
        return kgs;
    }

}
