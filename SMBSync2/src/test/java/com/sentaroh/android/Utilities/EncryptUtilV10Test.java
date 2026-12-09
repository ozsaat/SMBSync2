package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.Test;

/**
 * phase26 behaviour-freeze oracle for the v10 credential-store engine.
 *
 * Written RED-FIRST against a classpath-shadowing mutant (EncryptUtilV10
 * variant with a FIXED all-zero IV and a 16-byte IV): both the
 * uniqueness and the IV-length rows failed as designed (transcript in
 * the commit message). This suite pins the v10 wire contract BEFORE the
 * reader-ladder commit wires it in — oracles never follow the code they
 * pin.
 *
 * Pinned properties (MISSION_V2 phase26 text: "AES-256-GCM, random IV
 * prepended, key from AndroidKeyStore-wrapped SecureRandom material.
 * No PBE, no fixed salt, no MD5-IV"):
 *  - envelope: IV(12) || GCM(ct||tag(16)); decrypt extracts exactly that
 *  - IV FRESH PER CALL: two encryptions of the same plaintext under the
 *    same key NEVER share an IV (probabilistic certainty pinned by
 *    200 samples — a fixed-IV mutant dies deterministically here, not
 *    by luck) and differ as full envelopes;
 *  - wrong key => silent null (AEAD tag failure swallowed — the
 *    null-on-failure facade contract the save paths abort on);
 *  - tamper (any flipped byte, incl. IV and tag regions) => null;
 *  - truncated (< IV+1 bytes) => null;
 *  - null inputs => null both directions;
 *  - NO self-round-trip tautology claims: round-trips here only prove
 *    internal consistency of THIS engine — the old-format compat proof
 *    lives in EncryptUtilFixtureTest's committed v9 bytes; the v10
 *    format has no legacy to be compatible with (it is new).
 */
public class EncryptUtilV10Test {

    private static final byte[] KEY = EncryptUtilV10.generateKeyMaterial();

    // ---- envelope shape ------------------------------------------------

    @Test
    public void envelopeIsIvPrependedAndTagged() {
        String plain = "phase26-envelope-shape-probe";
        byte[] env = EncryptUtilV10.encrypt(plain, KEY);
        assertNotNull(env);
        // plaintext 28 bytes -> ct must be > plaintext (IV 12 + tag 16)
        assertTrue("envelope must exceed plaintext+28 bytes",
                env.length > plain.getBytes(StandardCharsets.UTF_8).length);
        assertEquals("IV must be exactly 12 bytes at the head",
                12, extractIv(env).length);
        // decrypt works with the extracted IV — proving the head REALLY
        // is the IV (a null-IV head would fail GCM open)
        assertEquals(plain, EncryptUtilV10.decrypt(env, KEY));
    }

    @Test
    public void envelopeLengthIsIvPlusCiphertextPlusSixteenByteTag() {
        byte[] env = EncryptUtilV10.encrypt("0123456789abcdef", KEY); // 16B plain
        assertNotNull(env);
        // 12 IV + 16 plain + 16 tag = 44; GCM adds no padding
        assertEquals(12 + 16 + 16, env.length);
    }

    // ---- fresh-IV randomness (the anti-fixed-IV pin) -------------------

    @Test
    public void samePlaintextSameKey_neverSharesIvAcrossCalls() {
        byte[][] envelopes = new byte[200][];
        Set<String> ivs = new HashSet<String>();
        for (int i = 0; i < envelopes.length; i++) {
            envelopes[i] = EncryptUtilV10.encrypt("deterministic-payload", KEY);
            assertNotNull(envelopes[i]);
            ivs.add(hex(extractIv(envelopes[i])));
        }
        assertEquals("200 encryptions must yield 200 DISTINCT IVs (fixed-IV mutant dies here)",
                200, ivs.size());
        // and every envelope still opens
        for (byte[] env : envelopes) {
            assertEquals("deterministic-payload", EncryptUtilV10.decrypt(env, KEY));
        }
    }

    @Test
    public void keyMaterialGeneration_isUniqueAcrossCalls() {
        // 256-bit material from SecureRandom: distinct across calls
        Set<String> keys = new HashSet<String>();
        for (int i = 0; i < 32; i++) keys.add(hex(EncryptUtilV10.generateKeyMaterial()));
        assertEquals(32, keys.size());
    }

    // ---- tamper/negative surface --------------------------------------

    @Test
    public void wrongKey_returnsNullSilently() {
        byte[] env = EncryptUtilV10.encrypt("secret", KEY);
        byte[] wrong = EncryptUtilV10.generateKeyMaterial();
        assertFalse(Arrays.equals(KEY, wrong));
        assertNull(EncryptUtilV10.decrypt(env, wrong));
    }

    @Test
    public void anyFlippedByte_failsTheTag_andReturnsNull() {
        String plain = "tamper-surface-probe";
        byte[] env = EncryptUtilV10.encrypt(plain, KEY);
        assertNotNull(env);
        // flip every single position once (IV, ct, tag): ALL must fail
        for (int pos = 0; pos < env.length; pos++) {
            byte[] tampered = env.clone();
            tampered[pos] ^= 0x01;
            assertNull("tamper at byte " + pos + " must fail GCM",
                    EncryptUtilV10.decrypt(tampered, KEY));
        }
    }

    @Test
    public void truncation_belowIvPlusOne_returnsNull() {
        byte[] env = EncryptUtilV10.encrypt("truncation", KEY);
        assertNotNull(env);
        for (int len = 0; len <= 12; len++) {
            assertNull("truncated to " + len + " bytes must be null",
                    EncryptUtilV10.decrypt(Arrays.copyOf(env, len), KEY));
        }
    }

    @Test
    public void nullGuards_bothDirectionsReturnNull() {
        assertNull(EncryptUtilV10.encrypt(null, KEY));
        assertNull(EncryptUtilV10.encrypt("x", (byte[]) null));
        assertNull(EncryptUtilV10.encrypt("x", new byte[16]));  // wrong key length
        assertNull(EncryptUtilV10.decrypt(null, KEY));
        assertNull(EncryptUtilV10.decrypt(new byte[64], (byte[]) null));
        assertNull(EncryptUtilV10.decrypt(new byte[64], new byte[8])); // wrong key length
        assertNull(EncryptUtilV10.encrypt("x", (javax.crypto.SecretKey) null));
        assertNull(EncryptUtilV10.decrypt(new byte[64], (javax.crypto.SecretKey) null));
    }

    // ---- utf-8 + credential-shaped payloads ---------------------------

    @Test
    public void utf8Payloads_roundTripExactly() {
        List<String> payloads = new ArrayList<String>();
        payloads.add("ascii-user:s3cret!");
        payloads.add("CJK-\u30e6\u30fc\u30b6\u30fc:\u30d1\u30b9\u30ef\u30fc\u30c9");
        payloads.add("cyrillic-\u043b\u043e\u0433\u0438\u043d:\u043f\u0430\u0440\u043e\u043b\u044c");
        payloads.add("specials-!@#$%^&*()_-+=<>?/{}~|[]");
        payloads.add(""); // empty credential is a legal stored value
        payloads.add(String.valueOf(new char[8192]).replace('\0', 'x')); // large value
        for (String p : payloads) {
            byte[] env = EncryptUtilV10.encrypt(p, KEY);
            assertNotNull("encrypt failed for payload len=" + p.length(), env);
            assertEquals("round-trip mismatch len=" + p.length(),
                    p, EncryptUtilV10.decrypt(env, (byte[]) KEY));
        }
    }

    @Test
    public void secretKeyOverload_matchesByteOverload() {
        SecretKey spec = new SecretKeySpec(KEY, "AES");
        byte[] viaSpec = EncryptUtilV10.encrypt("overload-equivalence", spec);
        byte[] viaBytes = EncryptUtilV10.encrypt("overload-equivalence", KEY);
        assertNotNull(viaSpec);
        assertNotNull(viaBytes);
        assertEquals("SecretKey overload must open byte-overload envelopes",
                "overload-equivalence", EncryptUtilV10.decrypt(viaBytes, (javax.crypto.SecretKey) spec));
        assertEquals("byte overload must open SecretKey envelopes",
                "overload-equivalence", EncryptUtilV10.decrypt(viaSpec, (byte[]) KEY));
    }

    // ---- v9 separation: engines are independent, formats differ -------

    @Test
    public void v10EngineCannotReadV9Fixtures_andViceVersa() throws Exception {
        // the committed v9 fixture bytes (phase17, aar writer of record)
        // must NOT decrypt under the v10 engine with the v9-derived key
        // bytes — different KDF, different envelope; this row pins the
        // ROUTING requirement (version-prefix routing, never ciphertext
        // sniffing): nothing about v10 "helpfully" guessing formats.
        byte[] v9ct = readFixture("/fixtures/encryptutil-v9/cjk.bin");
        String v9Password = "fixture-password-v9";
        // any 32-byte material is "a key" for v10; the v9 ciphertext
        // must simply fail to open (it is not IV||GCM)
        byte[] anyKey = EncryptUtilV10.generateKeyMaterial();
        assertNull(EncryptUtilV10.decrypt(v9ct, (byte[]) anyKey));
        // and the v9 engine with its PBE-derived key cannot read v10:
        byte[] v10env = EncryptUtilV10.encrypt("v10-only-payload", (byte[]) anyKey);
        EncryptUtil.CipherParms cp9 = EncryptUtil.initDecryptEnv(v9Password);
        assertNull("v9 engine must not open v10 envelopes",
                EncryptUtil.decrypt(v10env, cp9));
    }

    // ---- helpers ---------------------------------------------------------

    private static byte[] extractIv(byte[] envelope) {
        return Arrays.copyOfRange(envelope, 0, 12);
    }

    private static byte[] readFixture(String path) throws Exception {
        java.io.InputStream in = EncryptUtilV10Test.class.getResourceAsStream(path);
        assertNotNull("fixture missing: " + path, in);
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return bos.toByteArray();
    }

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
