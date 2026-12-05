package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.Security;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.BeforeClass;
import org.junit.Test;

/**
 * phase17 behaviour-freeze oracle for EncryptUtil (com.sentaroh.android
 * .Utilities — an aar-binary class until phase17 ported it to source).
 * Written RED-FIRST against a
 * classpath-shadowing mutant (scratch EncryptUtil with a different PBE
 * iteration count and a 12-hex time prefix; every decrypt/fixture test
 * failed as designed — transcript in the phase17 commit message).
 *
 * WHY FIXTURES, NOT ROUND-TRIP: encrypt() prepends
 * MD5(currentTimeMillis)-derived hex, so a write-then-read test is a
 * tautology that would pass against ANY self-consistent crypto. The
 * committed bytes under fixtures/encryptutil-v9/ were produced by the
 * PRE-PORT aar bytecode (the pristine Utilities-1.0.19.aar writer of
 * record — see scripts/gen-encryptutil-v9-fixtures.sh; generator +
 * fixtures are the evidence). The port must decrypt THESE bytes;
 * phase26 will re-use them to prove the v9→v10 migration keeps the
 * old-format read path alive.
 *
 * Freeze pins (recovered from aar bytecode, javap -c):
 * - key derivation: PBEWithSHAAnd256BitAES-CBC-BC, KEY_PREFIX salt
 *   {-47,66,32,-127,-102,-51,79,-69,57,85,-91,-42,74,-116},
 *   1024 iterations, 256-bit key;
 * - IV: MD5(password) — 16 zero-entropy deterministic bytes;
 * - cipher: AES/CBC/PKCS5Padding;
 * - payload: hex(MD5(nowMillis))[0..8) + plaintext — decrypt strips
 *   exactly 8 chars;
 * - decrypt(null|parms-null) => null; encrypt(null|parms-null) => null;
 * - WRONG KEY: BadPaddingException is swallowed SILENTLY => null
 *   (the BadPadding catch block prints nothing);
 * - WRONG IV (right key): CBC garbles only block 1 — PKCS5 still
 *   validates, so decrypt RETURNS garbage (non-null) whose TAIL after
 *   the 8-char strip still equals the plaintext tail;
 * - TRUNCATED (non-block-multiple): IllegalBlockSizeException => null;
 * - makeSHA1Hash: classic SHA-1 lowercase-hex vector table.
 *
 * The v9 algorithm is deliberately weak (fixed salt, MD5-IV, 1024-iter
 * PBE) — that weakness is phase26's job, NOT this port's. Behaviour
 * neutrality is the phase17 contract, byte for byte.
 */
public class EncryptUtilFixtureTest {

    private static final String PASSWORD = "fixture-password-v9";
    private static final String WRONG_PASSWORD = "NOT-the-fixture-password";

    private static Map<String, String> plaintexts;

    @BeforeClass
    public static void registerBc() {
        // PBEWITHSHAAND256BITAES-CBC-BC resolves through a registered BC
        // provider; the Android platform registers one at boot, the JVM
        // does not — mirror the generator's explicit registration.
        if (Security.getProvider("BC") == null
                && Security.getProvider(BouncyCastleProviderHolder.NAME) == null) {
            BouncyCastleProviderHolder.register();
        }
        plaintexts = loadManifest();
        assertTrue("manifest must carry the 5 fixture families, got " + plaintexts.size(),
                plaintexts.size() == 5);
    }

    /** Loads manifest.txt: family -> plaintext-hex (UTF-8). */
    private static Map<String, String> loadManifest() {
        Map<String, String> out = new LinkedHashMap<>();
        InputStream in = EncryptUtilFixtureTest.class.getResourceAsStream(
                "/fixtures/encryptutil-v9/manifest.txt");
        assertNotNull("fixture manifest missing from test resources", in);
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                int sp = line.indexOf(' ');
                out.put(line.substring(0, sp), line.substring(sp + 1));
            }
        } catch (IOException e) {
            throw new IllegalStateException("unreadable fixture manifest", e);
        }
        return out;
    }

    private static byte[] fixture(String name) throws IOException {
        InputStream in = EncryptUtilFixtureTest.class.getResourceAsStream(
                "/fixtures/encryptutil-v9/" + name + ".bin");
        assertNotNull("fixture " + name + " missing", in);
        byte[] all = in.readAllBytes();
        in.close();
        return all;
    }

    private static String plainHex(String family) {
        String h = plaintexts.get(family);
        assertNotNull("family " + family + " not in manifest", h);
        return h;
    }

    // ---- committed-fixture decrypt: THE load-bearing compat proof ------

    @Test
    public void committedV9Ciphertexts_decryptToTheRecordedPlaintexts() throws Exception {
        for (Map.Entry<String, String> e : plaintexts.entrySet()) {
            byte[] ct = fixture(e.getKey());
            EncryptUtil.CipherParms cp = EncryptUtil.initDecryptEnv(PASSWORD);
            String dec = EncryptUtil.decrypt(ct, cp);
            assertNotNull("fixture " + e.getKey() + " failed to decrypt", dec);
            assertEquals("family " + e.getKey() + " plaintext mismatch",
                    e.getValue(), hex(dec.getBytes(StandardCharsets.UTF_8)));
        }
    }

    @Test
    public void cipherTextShape_isBlockAlignedAndLongerThanPlaintext() throws IOException {
        for (Map.Entry<String, String> e : plaintexts.entrySet()) {
            byte[] ct = fixture(e.getKey());
            assertEquals("AES/CBC ciphertext must be a whole number of 16-byte blocks",
                    0, ct.length % 16);
            assertTrue("ct (" + ct.length + ") must exceed pt prefix+padding floor",
                    ct.length >= (e.getValue().length() / 2) / 16 * 16 + 16);
        }
    }

    // ---- negatives ------------------------------------------------------

    @Test
    public void wrongKey_decryptReturnsNullSilently() throws Exception {
        // the aar's BadPaddingException catch block is EMPTY: callers get
        // null (SyncTaskUtil's profile ladder treats null as "try the
        // old password prefix" — this exact contract)
        for (String family : plaintexts.keySet()) {
            EncryptUtil.CipherParms cp = EncryptUtil.initDecryptEnv(WRONG_PASSWORD);
            assertNull(family, EncryptUtil.decrypt(fixture(family), cp));
        }
    }

    @Test
    public void wrongIv_rightKey_returnsGarbageWhoseTailMatches() throws Exception {
        // CBC with a wrong IV corrupts ONLY the first 16 bytes; the
        // 8-char time prefix dies inside them, the plaintext tail
        // survives => non-null garbage with intact tail (upstream
        // behaviour — decrypt() cannot tell).
        for (Map.Entry<String, String> e : plaintexts.entrySet()) {
            EncryptUtil.CipherParms ok = EncryptUtil.initDecryptEnv(PASSWORD);
            EncryptUtil.CipherParms wrong = EncryptUtil.initDecryptEnv(WRONG_PASSWORD);
            EncryptUtil.CipherParms mixed = new EncryptUtil.CipherParms();
            mixed.key = ok.key;
            mixed.iv = wrong.iv;
            String dec = EncryptUtil.decrypt(fixture(e.getKey()), mixed);
            assertNotNull("wrong-IV decrypt must return garbage, not null (CBC tail survives)",
                    dec);
            String expectedHex = plainHex(e.getKey());
            String decHex = hex(dec.getBytes(StandardCharsets.UTF_8));
            assertTrue("tail of " + e.getKey() + " must survive a wrong-IV decrypt",
                    expectedHex.endsWith(decHex.substring(decHex.length() - 8)));
            // the OTHER half of the CBC pin: the head IS corrupted — a
            // decrypt that ignored the IV would return the plaintext
            // whole and slip past the tail assertion alone
            assertTrue("head of " + e.getKey() + " must be corrupted by the wrong IV",
                    !decHex.equals(expectedHex));
        }
    }

    @Test
    public void truncatedCiphertext_decryptsToNullViaIllegalBlockSize() throws IOException {
        EncryptUtil.CipherParms cp = EncryptUtil.initDecryptEnv(PASSWORD);
        assertNull(EncryptUtil.decrypt(fixture("truncated"), cp));
    }

    @Test
    public void nullGuards_bothDirectionsReturnNull() throws Exception {
        assertNull(EncryptUtil.encrypt(null, EncryptUtil.initEncryptEnv(PASSWORD)));
        assertNull(EncryptUtil.encrypt("x", null));
        assertNull(EncryptUtil.decrypt(null, EncryptUtil.initDecryptEnv(PASSWORD)));
        assertNull(EncryptUtil.decrypt(new byte[16], null));
    }

    // ---- SHA-1 vector table (app-password hash path) ---------------------

    @Test
    public void makeSha1Hash_matchesKnownVectors() throws Exception {
        // read the committed vector file (generated by the aar) — pairs
        // of (plaintext-hex, sha1-hex); assert BOTH against the live
        // implementation and against the well-known SHA-1 test vectors.
        InputStream in = EncryptUtilFixtureTest.class.getResourceAsStream(
                "/fixtures/encryptutil-v9/sha1-vectors.txt");
        assertNotNull(in);
        Map<String, String> expected = new HashMap<>();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                int sp = line.indexOf(' ');
                expected.put(line.substring(0, sp), line.substring(sp + 1));
            }
        }
        // abc: the canonical RFC-3174 vector — validates against the
        // WORLD, not just the aar
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d",
                EncryptUtil.makeSHA1Hash("abc"));
        for (Map.Entry<String, String> e : expected.entrySet()) {
            String input = new String(parseHex(e.getKey()),
                    StandardCharsets.UTF_8);
            assertEquals(e.getValue(), EncryptUtil.makeSHA1Hash(input));
        }
    }

    // ---- CipherParms surface ---------------------------------------------

    @Test
    public void cipherParms_arePlainPublicHolders() {
        EncryptUtil.CipherParms cp = new EncryptUtil.CipherParms();
        assertNull(cp.iv);
        assertNull(cp.key);
    }


    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    private static byte[] parseHex(String h) {
        byte[] out = new byte[h.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(h.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    // ---- BC provider indirection (keeps bouncycastle imports out of the
    //      production-tested source set; registered lazily above) ---------

    private static final class BouncyCastleProviderHolder {
        static final String NAME = "BC";
        static void register() {
            // only reachable on a JVM without a platform BC provider
            try {
                Class<?> prov = Class.forName("org.bouncycastle.jce.provider.BouncyCastleProvider");
                Security.addProvider((java.security.Provider) prov.getDeclaredConstructor().newInstance());
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(
                        "bcprov (test classpath) must carry the BC provider", e);
            }
        }
    }
}
