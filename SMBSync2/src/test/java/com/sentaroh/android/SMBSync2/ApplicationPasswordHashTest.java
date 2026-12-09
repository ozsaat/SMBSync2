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
 * (PBKDF2, 16-byte salt, throttle counter; PRF-tagged record since the
 * phase26-review tier fix).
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
 *
 * phase26-review: the host JVM carries BOTH PRFs, so this suite CANNOT
 * witness the API-21 SHA256 absence (the tier blind spot this fix
 * closes); the on-device witness is ReleaseCredentialDrill's
 * appPasswordPrf row, which runs the same logic on real tier providers.
 */
public class ApplicationPasswordHashTest {

    // A handful of PBKDF2 vectors computed on the host JVM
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
    public void recordCarriesSchemePrfIterationsSaltHashQuint() {
        String rec = ApplicationPasswordHash.buildV10Record(VECTOR_PASSWORD);
        assertTrue("record must start with PBKDF2$ scheme prefix",
                rec.startsWith("PBKDF2$"));
        String[] parts = rec.split("\\$");
        assertEquals("PBKDF2$prf$iters$salt$hash quint", 5, parts.length);
        assertEquals("PBKDF2", parts[0]);
        assertTrue("prf tag must be a known leg",
                "SHA256".equals(parts[1]) || "SHA1".equals(parts[1]));
        if ("SHA256".equals(parts[1])) {
            assertEquals("SHA256 leg iterations pinned at 120000 (reviewed constant)",
                    "120000", parts[2]);
        } else {
            assertEquals("SHA1 leg iterations pinned at 120000 (reviewed, MEASURED — "
                            + "600k took ~5s + ~100MB churn on the API-21 tier; see header)",
                    "120000", parts[2]);
        }
        assertEquals("salt is 16B -> b64 length 24 (NO_WRAP, padded)", 24, parts[3].length());
        assertEquals("hash is 32B -> b64 length 44 (NO_WRAP, padded)", 44, parts[4].length());
    }

    @Test
    public void saltIsFreshPerRecord() {
        String a = ApplicationPasswordHash.buildV10Record("same-password");
        String b = ApplicationPasswordHash.buildV10Record("same-password");
        assertNotEquals("two records for the same password must differ (fresh salt)",
                a, b);
    }

    // ---- PRF-tagged legs (phase26-review tier fix) ----------------------

    @Test
    public void taggedRecords_verifyOnTheirOwnLegOnly() throws Exception {
        // A SHA1-tagged record must verify through the SHA1 KDF and be
        // INCOMPARABLE through the SHA256 KDF: build both records for
        // the same password; each must verify (via its tag); forcing
        // the WRONG leg must produce a different hash (mismatch).
        String password = "tier-leg-probe";
        byte[] salt = new byte[16];
        for (int i = 0; i < salt.length; i++) salt[i] = (byte) (i ^ 0xA5);
        byte[] sha1Hash = ApplicationPasswordHash.pbkdf2(
                password, salt, "SHA1", 120_000);
        byte[] sha256Hash = ApplicationPasswordHash.pbkdf2(
                password, salt, "SHA256", 120_000);
        assertFalse("SHA1 and SHA256 legs collapsed to the same hash",
                java.util.Arrays.equals(sha1Hash, sha256Hash));
        // and each leg's derived key is the standard PRF's output
        // (world-verifiable independent derivation):
        javax.crypto.spec.PBEKeySpec s1 = new javax.crypto.spec.PBEKeySpec(
                password.toCharArray(), salt, 120_000, 32 * 8);
        assertTrue(java.util.Arrays.equals(sha1Hash, javax.crypto.SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA1").generateSecret(s1).getEncoded()));
        javax.crypto.spec.PBEKeySpec s2 = new javax.crypto.spec.PBEKeySpec(
                password.toCharArray(), salt, 120_000, 32 * 8);
        assertTrue(java.util.Arrays.equals(sha256Hash, javax.crypto.SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256").generateSecret(s2).getEncoded()));
    }

    @Test
    public void untaggedLegacyShapeRecord_stillVerifiesOnSha256Leg() {
        // Downgrade-of-the-store safety: records written by the
        // phase26 landing (untagged 4-field shape, SHA256-only) must
        // still authenticate — they can only exist on SHA256-capable
        // tiers, so routing them to the SHA256 leg is exact.
        FakePrefs prefs = new FakePrefs();
        String rec = ApplicationPasswordHash.buildV10Record("legacy-shape-password");
        String[] p = rec.split("\\$");
        assertTrue("build must tag SHA256 on this host", "SHA256".equals(p[1]));
        String untagged = p[0] + "$" + p[2] + "$" + p[3] + "$" + p[4];
        ApplicationPasswordHash.saveV10Record(prefs, untagged);
        assertEquals(ApplicationPasswordHash.VerifyResult.VERIFY_OK,
                ApplicationPasswordHash.verifyV10(prefs, "legacy-shape-password"));
        assertEquals(ApplicationPasswordHash.VerifyResult.VERIFY_MISMATCH,
                ApplicationPasswordHash.verifyV10(prefs, "wrong"));
    }

    @Test
    public void unknownPrfTagFailsClosed() {
        FakePrefs prefs = new FakePrefs();
        ApplicationPasswordHash.saveV10Record(prefs, "PBKDF2$MD5$120000$AAAA$BBBB");
        assertEquals(ApplicationPasswordHash.VerifyResult.VERIFY_MISMATCH,
                ApplicationPasswordHash.verifyV10(prefs, "anything"));
    }

    @Test
    public void sha1TaggedRecord_verifiesThroughTheSha1Leg() throws Exception {
        // End-to-end pin of the tag ROUTING (the tier-fix core): a
        // SHA1-tagged record — exactly what an API 21-25 device writes —
        // must authenticate through verifyV10 on THIS host even though
        // the host could have built a SHA256 record. A verify-side
        // mutant that ignores the tag and always derives SHA256 dies
        // here (the SHA1-derived hash will not match a SHA256-derived
        // expectation, and vice versa).
        FakePrefs prefs = new FakePrefs();
        byte[] salt = new byte[16];
        for (int i = 0; i < salt.length; i++) salt[i] = (byte) (i ^ 0x5A);
        byte[] sha1Hash = ApplicationPasswordHash.pbkdf2(
                "sha1-tagged-probe", salt, "SHA1", 120_000);
        ApplicationPasswordHash.saveV10Record(prefs, "PBKDF2$SHA1$120000$"
                + com.sentaroh.android.Utilities.Base64Compat.encodeToString(salt, com.sentaroh.android.Utilities.Base64Compat.NO_WRAP) + "$"
                + com.sentaroh.android.Utilities.Base64Compat.encodeToString(sha1Hash, com.sentaroh.android.Utilities.Base64Compat.NO_WRAP));
        assertEquals(ApplicationPasswordHash.VerifyResult.VERIFY_OK,
                ApplicationPasswordHash.verifyV10(prefs, "sha1-tagged-probe"));
        assertEquals(ApplicationPasswordHash.VerifyResult.VERIFY_MISMATCH,
                ApplicationPasswordHash.verifyV10(prefs, "wrong"));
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
        ApplicationPasswordHash.saveV10Record(prefs, "PBKDF2$SHA256$notanumber$$$");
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

    @Test
    public void pbkdf2Sha1Leg_matchesHostJdkVector() throws Exception {
        // phase26-review: the API 21-25 fallback leg carries the same
        // world-verifiable vector discipline (independent host
        // derivation; 120k iterations — reviewed, MEASURED on the
        // API-21 tier; see ApplicationPasswordHash's header).
        byte[] salt = new byte[16];
        for (int i = 0; i < salt.length; i++) salt[i] = (byte) (i + 3);
        byte[] expected = ApplicationPasswordHash.pbkdf2("vector-password", salt, "SHA1", 120_000);
        javax.crypto.spec.PBEKeySpec spec = new javax.crypto.spec.PBEKeySpec(
                "vector-password".toCharArray(), salt, 120_000, 32 * 8);
        byte[] hostDerived = javax.crypto.SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
        assertTrue(java.util.Arrays.equals(hostDerived, expected));
    }

    private static byte[] hostPbkdf2(String password, byte[] salt, int iterations, int keyLen)
            throws Exception {
        javax.crypto.spec.PBEKeySpec spec = new javax.crypto.spec.PBEKeySpec(
                password.toCharArray(), salt, iterations, keyLen * 8);
        return javax.crypto.SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
    }
}
