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

import com.sentaroh.android.Utilities.EncryptUtilV10;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.MGF1ParameterSpec;
import java.util.Calendar;
import java.util.Map;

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


    private static final KeyMaterialPersistence MATERIAL = new KeyMaterialPersistence();

    public static String getGeneratedPasswordOldVersion(Context context, String alias) throws Exception {
        return password(context, alias, false);
    }

    public static String getGeneratedPasswordNewVersion(Context context, String alias) throws Exception {
        return password(context, alias, Build.VERSION.SDK_INT >= 28);
    }

    private static String password(Context context, String alias, boolean modern) throws Exception {
        return new String(MATERIAL.get(new AndroidStore(context, alias), false, modern), StandardCharsets.UTF_8);
    }

    public static byte[] getGeneratedKeyMaterialV10(Context context, String alias) throws Exception {
        return MATERIAL.get(new AndroidStore(context, alias), true, Build.VERSION.SDK_INT >= 28);
    }

    static byte[] existingMaterial(Context context, String alias, boolean v10) throws Exception {
        return MATERIAL.get(new AndroidStore(context, alias), v10, Build.VERSION.SDK_INT >= 28, false);
    }

    static boolean persistenceFailed() {
        return MATERIAL.isUncertain();
    }

    static void recreateAfterConfirmation(Context context, String alias) throws Exception {
        MATERIAL.recreate(new AndroidStore(context, alias), Build.VERSION.SDK_INT >= 28);
    }

    private static final class AndroidStore implements KeyMaterialPersistence.Backend {
        private final Context context;
        private final String alias;
        private final SharedPreferences prefs;
        private KeyStore keyStore;

        AndroidStore(Context context, String alias) {
            this.context = context;
            this.alias = alias;
            prefs = PreferenceManager.getDefaultSharedPreferences(context);
        }

        @Override public String read(String key) {
            return prefs.getString(key, null);
        }

        @Override public boolean commit(Map<String, String> changes) {
            SharedPreferences.Editor editor = prefs.edit();
            for (Map.Entry<String, String> entry : changes.entrySet()) {
                editor.putString(entry.getKey(), entry.getValue());
            }
            return editor.commit();
        }

        @Override public boolean protects(boolean v10) {
            File root = context.getFilesDir();
            if (root == null) throw new IllegalStateException("Profile directory unavailable");
            if (v10) return new File(root, Constants.SMBSYNC2_PROFILE_FILE_NAME_V10).exists();
            return new File(root, Constants.SMBSYNC2_PROFILE_FILE_NAME_V9).exists()
                    || new File(root, Constants.SMBSYNC2_PROFILE_FILE_NAME_V8).exists()
                    || new File(root, Constants.SMBSYNC2_PROFILE_FILE_NAME_V7).exists()
                    || !ApplicationPasswordUtil.getApplicationPasswordHashValue(prefs).isEmpty();
        }

        @Override public boolean hasAlias() throws Exception {
            keyStore = KeyStore.getInstance(PROVIDER);
            keyStore.load(null);
            return keyStore.containsAlias(alias);
        }

        @Override public void createAlias(boolean oaep) throws Exception {
            KeyPairGenerator generator = KeyPairGenerator.getInstance(ALGORITHM, PROVIDER);
            if (oaep && Build.VERSION.SDK_INT >= 28) {
                generator.initialize(createKeyGenParameterSpecAboveApi28(context, alias));
            } else {
                generator.initialize(createKeyPairGeneratorSpecBelowApi27(context, alias));
            }
            generator.generateKeyPair();
        }

        @Override public byte[] generate(boolean v10) {
            if (v10) return EncryptUtilV10.generateKeyMaterial();
            return generateRandomPassword(32, true, true, true, true).getBytes(StandardCharsets.UTF_8);
        }

        @Override public byte[] wrap(byte[] plain, boolean oaep) throws Exception {
            return cipher(Cipher.ENCRYPT_MODE, keyStore.getCertificate(alias).getPublicKey(), oaep).doFinal(plain);
        }

        @Override public byte[] unwrap(byte[] wrapped, boolean oaep) throws Exception {
            return cipher(Cipher.DECRYPT_MODE, keyStore.getKey(alias, null), oaep).doFinal(wrapped);
        }

        private Cipher cipher(int mode, Key key, boolean oaep) throws Exception {
            Cipher cipher = Cipher.getInstance(oaep ? CIPHER_TRANSFORMATION_ABOVE_API28
                    : CIPHER_TRANSFORMATION_BELOW_API27);
            if (oaep) {
                // phase26: specify the same digest pair on both paths. Provider defaults differ.
                cipher.init(mode, key, new OAEPParameterSpec("SHA-256", "MGF1",
                        MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT));
            } else {
                cipher.init(mode, key);
            }
            return cipher;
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
