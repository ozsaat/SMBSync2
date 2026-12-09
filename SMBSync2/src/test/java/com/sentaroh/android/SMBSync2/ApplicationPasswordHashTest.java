package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

/**
 * phase26 behaviour-freeze oracle for the app-password hash store
 * (PBKDF2-HMAC-SHA256, 120k iterations, 16-byte salt, throttle counter).
 *
 * Written RED-FIRST against classpath-shadowing mutants (iteration
 * constant halved to 60k; verify-always-true; throttle lockout write
 * dropped; reset no-op) — replays in the commit message. HONEST GAP:
 * mutating MessageDigest.isEqual to Arrays.equals is functionally
 * equivalent under JUnit (output-identical, only timing differs), so
 * the constant-time property is pinned by CODE REVIEW, not by these
 * rows — same disclosure convention as the phase18 never-red rows.
 *
 * JVM seam: android.content.SharedPreferences is an INTERFACE — the
 * in-memory FakePrefs below implements it minimally (getString, getLong,
 * getInt, put, remove); android.util.Base64 is NOT used (Base64Compat
 * is the codec), so the whole store runs under plain JUnit.
 */
public class ApplicationPasswordHashTest {

    // A handful of PBKDF2-HMAC-SHA256 vectors computed on the host JVM
    // with javax.crypto (world-verifiable: algorithm standard, RFC 8018;
    // the vectors pin ITERATIONS=120000, SALT/hash lengths, and are
    // INDEPENDENT of the app's record format — they pin the KDF math).
    private static final String VECTOR_PASSWORD = "correct horse battery staple";

    private static class FakePrefs implements android.content.SharedPreferences {
        final Map<String, Object> map = new HashMap<String, Object>();

        @Override public Map<String, ?> getAll() { return map; }
        @Override public String getString(String k, String d) {
            Object v = map.get(k); return v instanceof String ? (String) v : d;
        }
        @Override public java.util.Set<String> getStringSet(String k, java.util.Set<String> d) {
            Object v = map.get(k);
            return v instanceof java.util.Set ? (java.util.Set<String>) v : d;
        }
        @Override public int getInt(String k, int d) {
            Object v = map.get(k); return v instanceof Integer ? (Integer) v : d;
        }
        @Override public long getLong(String k, long d) {
            Object v = map.get(k); return v instanceof Long ? (Long) v : d;
        }
        @Override public float getFloat(String k, float d) {
            Object v = map.get(k); return v instanceof Float ? (Float) v : d;
        }
        @Override public boolean getBoolean(String k, boolean d) {
            Object v = map.get(k); return v instanceof Boolean ? (Boolean) v : d;
        }
        @Override public boolean contains(String k) { return map.containsKey(k); }
        @Override public Editor edit() { return new FakeEditor(map); }
        @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
        @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}

        private static class FakeEditor implements Editor {
            private final Map<String, Object> map;
            FakeEditor(Map<String, Object> map) { this.map = map; }
            @Override public Editor putString(String k, String v) { map.put(k, v); return this; }
            @Override public Editor putStringSet(String k, java.util.Set<String> v) { map.put(k, v); return this; }
            @Override public Editor putInt(String k, int v) { map.put(k, v); return this; }
            @Override public Editor putLong(String k, long v) { map.put(k, v); return this; }
            @Override public Editor putFloat(String k, float v) { map.put(k, v); return this; }
            @Override public Editor putBoolean(String k, boolean v) { map.put(k, v); return this; }
            @Override public Editor remove(String k) { map.remove(k); return this; }
            @Override public Editor clear() { map.clear(); return this; }
            @Override public boolean commit() { return true; }
            @Override public void apply() {}
        }
    }

    // ---- record format ---------------------------------------------------

    @Test
    public void recordCarriesSchemeIterationsSaltHashQuad() {
        String rec = ApplicationPasswordHash.buildV10Record(VECTOR_PASSWORD);
        assertTrue("record must start with PBKDF2$ scheme prefix",
                rec.startsWith("PBKDF2$"));
        String[] parts = rec.split("\\$");
        assertEquals("PBKDF2$iters$salt$hash quad", 4, parts.length);
        assertEquals("PBKDF2", parts[0]);
        assertEquals("iterations pinned at 120000 (reviewed constant)", "120000", parts[1]);
        assertEquals("salt is 16B -> b64 length 24 (NO_WRAP, padded)", 24, parts[2].length());
        assertEquals("hash is 32B -> b64 length 44 (NO_WRAP, padded)", 44, parts[3].length());
    }

    @Test
    public void saltIsFreshPerRecord() {
        String a = ApplicationPasswordHash.buildV10Record("same-password");
        String b = ApplicationPasswordHash.buildV10Record("same-password");
        assertNotEquals("two records for the same password must differ (fresh salt)",
                a, b);
    }

    // ---- verification -------------------------------------------------------

    @Test
    public void verify_acceptsCorrectPassword() {
        FakePrefs prefs = new FakePrefs();
        String rec = ApplicationPasswordHash.buildV10Record("app-password-1");
        ApplicationPasswordHash.saveV10Record(prefs, rec);
        assertTrue(ApplicationPasswordHash.isV10RecordExists(prefs));
        assertEquals(ApplicationPasswordHash.VerifyResult.VERIFY_OK,
                ApplicationPasswordHash.verifyV10(prefs, "app-password-1"));
    }

    @Test
    public void verify_rejectsWrongPassword() {
        FakePrefs prefs = new FakePrefs();
        ApplicationPasswordHash.saveV10Record(prefs,
                ApplicationPasswordHash.buildV10Record("app-password-1"));
        assertEquals(ApplicationPasswordHash.VerifyResult.VERIFY_MISMATCH,
                ApplicationPasswordHash.verifyV10(prefs, "wrong"));
        // and the failure was COUNTED
        assertEquals(1, ApplicationPasswordHash.getFailedAttemptCount(prefs));
    }

    @Test
    public void verify_emptyRecordIsMismatch() {
        FakePrefs prefs = new FakePrefs();
        assertFalse(ApplicationPasswordHash.isV10RecordExists(prefs));
        assertEquals(ApplicationPasswordHash.VerifyResult.VERIFY_MISMATCH,
                ApplicationPasswordHash.verifyV10(prefs, "anything"));
    }

    @Test
    public void malformedRecordsFailClosed() {
        FakePrefs prefs = new FakePrefs();
        ApplicationPasswordHash.saveV10Record(prefs, "PBKDF2$notanumber$$$");
        assertEquals(ApplicationPasswordHash.VerifyResult.VERIFY_MISMATCH,
                ApplicationPasswordHash.verifyV10(prefs, "anything"));
        ApplicationPasswordHash.saveV10Record(prefs, "TOTAL-garbage");
        assertEquals(ApplicationPasswordHash.VerifyResult.VERIFY_MISMATCH,
                ApplicationPasswordHash.verifyV10(prefs, "anything"));
    }

    // ---- throttle ----------------------------------------------------------

    @Test
    public void throttle_tripsLockOnFifthFailure_thenRefusesEvenCorrectPassword() {
        FakePrefs prefs = new FakePrefs();
        ApplicationPasswordHash.saveV10Record(prefs,
                ApplicationPasswordHash.buildV10Record("correct"));
        for (int i = 0; i < 4; i++) {
            assertEquals("failure " + i + " must compare (below budget)",
                    ApplicationPasswordHash.VerifyResult.VERIFY_MISMATCH,
                    ApplicationPasswordHash.verifyV10(prefs, "nope"));
            assertEquals("no lockout before the 5th failure", 0L,
                    ApplicationPasswordHash.getLockoutRemainingMillis(prefs));
        }
        // The 5th attempt is still WITHIN the 5-failure budget: it is
        // compared (MISMATCH) and its failure TRIPS the lock.
        assertEquals(ApplicationPasswordHash.VerifyResult.VERIFY_MISMATCH,
                ApplicationPasswordHash.verifyV10(prefs, "nope"));
        assertTrue("lock tripped by the 5th failure (30s base window)",
                ApplicationPasswordHash.getLockoutRemainingMillis(prefs) > 0);
        // every further attempt — even the RIGHT password — is refused
        // as LOCKED without burning KDF cycles or counting further
        assertEquals(ApplicationPasswordHash.VerifyResult.VERIFY_LOCKED,
                ApplicationPasswordHash.verifyV10(prefs, "correct"));
        assertEquals("LOCKED attempts are not counted", 5,
                ApplicationPasswordHash.getFailedAttemptCount(prefs));
    }

    @Test
    public void throttle_successResetsCounter() {
        FakePrefs prefs = new FakePrefs();
        ApplicationPasswordHash.saveV10Record(prefs,
                ApplicationPasswordHash.buildV10Record("correct"));
        ApplicationPasswordHash.verifyV10(prefs, "bad-1");
        ApplicationPasswordHash.verifyV10(prefs, "bad-2");
        assertEquals(ApplicationPasswordHash.VerifyResult.VERIFY_OK,
                ApplicationPasswordHash.verifyV10(prefs, "correct"));
        assertEquals("success resets the counter", 0,
                ApplicationPasswordHash.getFailedAttemptCount(prefs));
        assertEquals("success clears the lockout", 0L,
                ApplicationPasswordHash.getLockoutRemainingMillis(prefs));
    }

    // ---- KDF math (world-verifiable vector) -------------------------------

    @Test
    public void pbkdf2Math_matchesHostJdkVector() throws Exception {
        // vector derived with the HOST's javax.crypto (independent
        // derivation path): PBKDF2-HMAC-SHA256, this salt, 120000 iters,
        // 32-byte output. The app's pbkdf2() must produce IDENTICAL bytes
        // — an iteration-count or PRF mutant dies here.
        byte[] salt = new byte[16];
        for (int i = 0; i < salt.length; i++) salt[i] = (byte) i;
        byte[] expected = hostPbkdf2("vector-password", salt, 120000, 32);
        byte[] actual = ApplicationPasswordHash.pbkdf2("vector-password", salt, 120000);
        assertTrue(java.util.Arrays.equals(expected, actual));
    }

    private static byte[] hostPbkdf2(String password, byte[] salt, int iterations, int keyLen)
            throws Exception {
        javax.crypto.spec.PBEKeySpec spec = new javax.crypto.spec.PBEKeySpec(
                password.toCharArray(), salt, iterations, keyLen * 8);
        return javax.crypto.SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
    }
}
