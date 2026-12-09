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
package com.sentaroh.android.SMBSync2;

import android.content.SharedPreferences;

import com.sentaroh.android.Utilities.Base64Compat;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * phase26 app-password hash store (MISSION_V2 phase26: "App-password
 * hash: salted SHA-256 (or PBKDF2) + real throttle counter, migrated
 * in the same pass").
 *
 * Chosen: PBKDF2-HMAC-SHA256, 16-byte SecureRandom salt, 120k
 * iterations, 32-byte derived key. Record format (SharedPreferences):
 *
 *   PBKDF2$<prf-tag>$<iterations>$<Base64(salt)>$<Base64(hash)>
 *
 * The PRF TAG makes the record self-describing (phase26-review tier
 * fix): PBKDF2WithHmacSHA256 is ABSENT on API 21-25 Conscrypt (probed
 * live on the API-21 emulator: NoSuchAlgorithmException; added around
 * API 26), so a SHA256-only store silently degraded those tiers to the
 * legacy SHA1 record with NO throttle. buildV10Record() now probes the
 * platform for the strongest available PRF and tags the record with
 * the one it used; verify() derives with exactly the tagged PRF:
 *   - SHA256 (preferred): PBKDF2WithHmacSHA256, 120k iterations
 *   - SHA1 (fallback, API 21-25 tiers): PBKDF2WithHmacSHA1, 120k
 *     iterations. Reviewed constants: EQUAL iteration counts (not
 *     GPU-cost parity — SHA1 cracks ~2.5-3x faster, so parity would
 *     ask ~300k+), because the derivation runs SYNCHRONOUSLY on the
 *     UI thread inside the auth dialog's click handler, and the tier
 *     in question is the slowest the app supports: MEASURED on the
 *     API-21 emulator, one 600k-SHA1 derivation took ~5s and churned
 *     ~100MB (ANR + OOM risk on a 2014-era device), while 120k takes
 *     ~0.95s — the same UX budget as the SHA256 leg. Salted 120k
 *     PBKDF2-SHA1 behind a real throttle is still a strict
 *     improvement over the tier's previous state (unsalted SHA1
 *     under the keystore wrap, cosmetic 1s delay, no throttle).
 *     Raising the count wants an async/progress derivation first;
 *     retiring the SHA1 leg wants a minSdk raise.
 * Throttle: a persisted failure counter + persisted lockout-until
 * epoch-ms. Policy: after MAX_FAILED_ATTEMPTS consecutive failures the
 * account locks for LOCKOUT_MILLIS (doubling per re-lock, capped);
 * a SUCCESS resets both. This replaces the legacy 1-second button
 * re-enable (cosmetic, not a throttle) with a real rate limit that
 * survives process death (the plan's "real throttle counter").
 *
 * LEGACY MIGRATION (same-pass, in-application): the legacy store was
 * SHA1(password) ENCRYPTED under the keystore-wrapped v9 password
 * (verifiable only with AndroidKeyStore access). This class does NOT
 * touch the legacy record; ApplicationPasswordUtil migrates on the
 * first SUCCESSFUL legacy authentication (the only moment the plaintext
 * password is known): verify-legacy -> on success, write the PBKDF2
 * record. Subsequent authentications use PBKDF2 exclusively. The
 * legacy record is kept (downgrade safety — mirrors the v9 blob
 * decision), but never preferred.
 *
 * Pure-JVM testability: Base64Compat (not android.util.Base64) is the
 * record codec — it is itself JVM-differentially pinned (phase17
 * Base64CompatTest), so this class runs whole under plain JUnit.
 */
public class ApplicationPasswordHash {

    static final private String PREF_KEY_V10 = "settings_application_password_pbkdf2_v10";
    static final private String PREF_KEY_THROTTLE_COUNT = "settings_application_password_throttle_count";
    static final private String PREF_KEY_THROTTLE_LOCKED_UNTIL = "settings_application_password_throttle_locked_until";

    static final private String SCHEME_PREFIX = "PBKDF2$";
    // phase26-review: PRF-tagged record — SHA256 when the platform has
    // it (API 26+ probed), else the SHA1 leg for the API 21-25 tiers.
    static final private String PRF_TAG_SHA256 = "SHA256";
    static final private String PRF_TAG_SHA1 = "SHA1";
    // Equal iteration counts (reviewed, MEASURED — see the header's
    // SHA1-leg rationale: 600k measured ~5s + ~100MB churn on the
    // API-21 tier; ANR/OOM territory for a UI-thread click handler).
    static final private int ITERATIONS_SHA256 = 120_000;
    static final private int ITERATIONS_SHA1 = 120_000;
    static final private int SALT_BYTES = 16;
    static final private int HASH_BYTES = 32;
    static final private int MAX_FAILED_ATTEMPTS = 5;
    static final private long BASE_LOCKOUT_MILLIS = 30_000L;
    static final private long MAX_LOCKOUT_MILLIS = 15 * 60_000L;

    // ---- record management --------------------------------------------------

    /** True when a v10 (PBKDF2) app-password record exists. */
    static public boolean isV10RecordExists(SharedPreferences prefs) {
        String record = prefs.getString(PREF_KEY_V10, "");
        return record != null && record.startsWith(SCHEME_PREFIX);
    }

    /**
     * Strongest PBKDF2 PRF this platform offers (phase26-review tier
     * fix). PBKDF2WithHmacSHA256 is ABSENT on API 21-25 Conscrypt —
     * probed live on the API-21 emulator — so the store must adapt per
     * tier instead of silently failing to build a record there.
     */
    static private String strongestAvailablePrfTag() {
        try {
            javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return PRF_TAG_SHA256;
        } catch (Exception e) {
            return PRF_TAG_SHA1;
        }
    }

    /** Iteration count for a PRF tag (reviewed constants, see header). */
    static private int iterationsForPrfTag(String prf_tag) {
        return PRF_TAG_SHA1.equals(prf_tag) ? ITERATIONS_SHA1 : ITERATIONS_SHA256;
    }

    /**
     * Build a fresh PBKDF2 record for the given password (null on KDF
     * failure). The PRF leg is chosen for the CURRENT platform and
     * tagged INTO the record so verification replays the exact KDF.
     * Cross-tier honesty: a SHA1-tagged record verifies anywhere (the
     * machinery is universal), but a SHA256-tagged record CANNOT
     * verify on API 21-25 (machinery absent — fails closed as
     * MISMATCH). In practice the record never crosses tiers: it lives
     * in device-local SharedPreferences (allowBackup=false; the
     * settings-export list does not carry it), and a 21-25 device
     * never builds a SHA256-tagged record in the first place.
     */
    static public String buildV10Record(String password) {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        String prf_tag = strongestAvailablePrfTag();
        byte[] hash;
        try {
            hash = pbkdf2(password, salt, prf_tag, iterationsForPrfTag(prf_tag));
        } catch (GeneralSecurityException e) {
            return null;
        }
        return SCHEME_PREFIX + prf_tag + "$" + iterationsForPrfTag(prf_tag) + "$"
                + b64Encode(salt) + "$" + b64Encode(hash);
    }

    /** Persist the v10 record (called after successful auth or creation). */
    static public void saveV10Record(SharedPreferences prefs, String record) {
        prefs.edit().putString(PREF_KEY_V10, record).commit();
    }

    /** Clear the v10 record + throttle state (password removal). */
    static public void clearV10Record(SharedPreferences prefs) {
        prefs.edit().remove(PREF_KEY_V10)
                .putInt(PREF_KEY_THROTTLE_COUNT, 0)
                .putLong(PREF_KEY_THROTTLE_LOCKED_UNTIL, 0L)
                .commit();
    }

    /**
     * Reset the throttle on SUCCESS (public: called by the create/
     * change flows as well — a fresh password clears old failure
     * state) and by verifyV10 internally.
     */
    static public void resetThrottleForSuccess(SharedPreferences prefs) {
        resetThrottle(prefs);
    }

    static public String getV10Record(SharedPreferences prefs) {
        String record = prefs.getString(PREF_KEY_V10, "");
        if (record != null && record.startsWith(SCHEME_PREFIX)) return record;
        return "";
    }

    // ---- verification + throttle --------------------------------------------

    /**
     * Verify a candidate password against the v10 record. Applies the
     * throttle BEFORE the hash computation (locked accounts burn no
     * CPU on guesses), and mutates the throttle counters as required.
     *
     * @return VERIFY_LOCKED when throttled (candidate NOT compared),
     *         VERIFY_OK / VERIFY_MISMATCH otherwise.
     */
    static public int verifyV10(SharedPreferences prefs, String candidate) {
        String record = getV10Record(prefs);
        if (record.equals("")) return VerifyResult.VERIFY_MISMATCH;
        long now = System.currentTimeMillis();
        long lockedUntil = prefs.getLong(PREF_KEY_THROTTLE_LOCKED_UNTIL, 0L);
        if (now < lockedUntil) {
            return VerifyResult.VERIFY_LOCKED;
        }
        boolean matches = verifyAgainstRecord(candidate, record);
        if (matches) {
            resetThrottle(prefs);
            return VerifyResult.VERIFY_OK;
        } else {
            registerFailure(prefs, now);
            return VerifyResult.VERIFY_MISMATCH;
        }
    }

    /** Throttle state inspection (UI hint before prompting). */
    static public long getLockoutRemainingMillis(SharedPreferences prefs) {
        long lockedUntil = prefs.getLong(PREF_KEY_THROTTLE_LOCKED_UNTIL, 0L);
        long rem = lockedUntil - System.currentTimeMillis();
        return rem > 0 ? rem : 0L;
    }

    static public int getFailedAttemptCount(SharedPreferences prefs) {
        return prefs.getInt(PREF_KEY_THROTTLE_COUNT, 0);
    }

    // ---- internals ------------------------------------------------------------

    static boolean verifyAgainstRecord(String candidate, String record) {
        try {
            String[] parts = record.split("\\$");
            // PBKDF2$prf$iters$salt$hash — the TAG selects the KDF leg
            // (phase26-review tier fix; see header). Untagged
            // three-field records (the interim SHA256-only shape from
            // the phase26 landing) still verify on the SHA256 leg:
            // such records can only exist on tiers that HAVE the
            // SHA256 PRF (they were never buildable on 21-25).
            String prf_tag;
            int iters_idx;
            if (parts.length == 5 && parts[0].equals("PBKDF2")) {
                prf_tag = parts[1];
                iters_idx = 2;
                if (!PRF_TAG_SHA256.equals(prf_tag) && !PRF_TAG_SHA1.equals(prf_tag)) return false;
            } else if (parts.length == 4 && parts[0].equals("PBKDF2")) {
                prf_tag = PRF_TAG_SHA256;
                iters_idx = 1;
            } else {
                return false;
            }
            int iterations = Integer.parseInt(parts[iters_idx]);
            byte[] salt = b64Decode(parts[iters_idx + 1]);
            byte[] expected = b64Decode(parts[iters_idx + 2]);
            byte[] actual = pbkdf2(candidate, salt, prf_tag, iterations);
            return MessageDigest.isEqual(expected, actual);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    /** SHA256 leg (host-vector pinned, phase26 oracle). */
    static byte[] pbkdf2(String password, byte[] salt, int iterations) throws GeneralSecurityException {
        return pbkdf2(password, salt, PRF_TAG_SHA256, iterations);
    }

    /** Tag-routed KDF: both legs exist on every supported tier. */
    static byte[] pbkdf2(String password, byte[] salt, String prf_tag, int iterations) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(), salt, iterations, HASH_BYTES * 8);
        String algorithm = PRF_TAG_SHA1.equals(prf_tag)
                ? "PBKDF2WithHmacSHA1" : "PBKDF2WithHmacSHA256";
        SecretKeyFactory factory = SecretKeyFactory.getInstance(algorithm);
        return factory.generateSecret(spec).getEncoded();
    }

    static private void registerFailure(SharedPreferences prefs, long now) {
        int count = prefs.getInt(PREF_KEY_THROTTLE_COUNT, 0) + 1;
        SharedPreferences.Editor ed = prefs.edit();
        if (count >= MAX_FAILED_ATTEMPTS) {
            // doubling lockout per consecutive re-lock, capped
            long lockout = BASE_LOCKOUT_MILLIS;
            int relocks = count / MAX_FAILED_ATTEMPTS - 1;
            for (int i = 0; i < relocks; i++) {
                lockout *= 2;
                if (lockout >= MAX_LOCKOUT_MILLIS) { lockout = MAX_LOCKOUT_MILLIS; break; }
            }
            ed.putLong(PREF_KEY_THROTTLE_LOCKED_UNTIL, now + lockout);
            // keep counting upward: the NEXT lockout doubles again
        }
        ed.putInt(PREF_KEY_THROTTLE_COUNT, count);
        ed.commit();
    }

    static private void resetThrottle(SharedPreferences prefs) {
        prefs.edit().putInt(PREF_KEY_THROTTLE_COUNT, 0)
                .putLong(PREF_KEY_THROTTLE_LOCKED_UNTIL, 0L)
                .commit();
    }

    /** Base64Compat (JVM-safe, phase17-pinned) isolated here (NO_WRAP both ways). */
    static private String b64Encode(byte[] b) {
        return Base64Compat.encodeToString(b, Base64Compat.NO_WRAP);
    }

    static private byte[] b64Decode(String s) {
        return Base64Compat.decode(s, Base64Compat.NO_WRAP);
    }

    static public class VerifyResult {
        static public final int VERIFY_OK = 0;
        static public final int VERIFY_MISMATCH = 1;
        static public final int VERIFY_LOCKED = 2;
    }
}
