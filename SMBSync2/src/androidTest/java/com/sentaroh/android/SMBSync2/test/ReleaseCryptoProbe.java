package com.sentaroh.android.SMBSync2.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.platform.app.InstrumentationRegistry;

import com.sentaroh.android.Utilities.EncryptUtil;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

import jcifs.util.Crypto;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

/**
 * phase25 on-device release-layer instrumentation: the MINIFIED-APK
 * crypto rows of MISSION_V2 phase25 ("the minified build decrypts a v9
 * ciphertext fixture on device — proves the BC registry survived R8").
 *
 * Runs ONLY in the signing-env-conditioned release layer of
 * scripts/verify.sh, against the INSTALLED SIGNED MINIFIED release APK
 * (testBuildType "release"). R8 breakage hides from unit gates — these
 * tests execute the surviving on-device bytecode of the exact shipped
 * artifact; a JVM unit test would never see a shrunk-away registry.
 *
 * Fixture provenance: the SAME committed bytes the JVM oracle
 * (EncryptUtilFixtureTest, phase17) reads — the .bin ciphertexts under
 * src/test/resources/fixtures/encryptutil-v9/ were produced by the
 * PRE-PORT Utilities-1.0.19 aar bytecode (writer of record; generator
 * scripts/gen-encryptutil-v9-fixtures.sh, archived at phase24). They are
 * wired into androidTest resources verbatim (single committed byte
 * source, no on-device regeneration), so this suite decrypts committed
 * old-writer ciphertext INSIDE the installed app process — the honest
 * old-format proof the plan demands (self-round-trip is a tautology and
 * is never used here).
 *
 * Row inventory:
 *  - committedV9Fixtures_decryptOnDevice: every family (ascii/latin1/
 *    cjk/long/with-specials) decrypts to its manifest plaintext through
 *    the platform-registered providers inside the minified app.
 *  - wrongKey_returnsNullSilently: the swallowed-BadPadding contract
 *    the profile decrypt ladder depends on.
 *  - jcifsUtilCrypto_getMd4_throughShippedProvider: the EXACT
 *    SMB1/NTLM path (jcifs.util.Crypto -> new BouncyCastleProvider() ->
 *    provider-scoped MessageDigest.getInstance("MD4", provider)) that
 *    the phase25 red-first build proved -keepnames strands (R8 shrinks
 *    the string-loaded $Mappings registry classes). MD4 vector pinned
 *    against the shipped pair (bcprov-jdk18on:1.87 + jcifs:2.1.39) on
 *    the host JVM; on-device it proves the SHIPPED provider's registry
 *    survived (the Android platform does NOT provide MD4).
 *  - bouncyCastleProviderClasses_loadByFqn: defensive pin that the
 *    shipped provider class resolves under its exact FQCN.
 */
@RunWith(JUnit4.class)
public class ReleaseCryptoProbe {

    private static final String PASSWORD = "fixture-password-v9";
    private static final String WRONG_PASSWORD = "NOT-the-fixture-password";
    /** Host-pinned MD4("smbsync2-phase25-md4-probe") via the shipped pair. */
    private static final String MD4_VECTOR_HEX = "493ab59b3e742b61b47912a0be0b5b33";

    private static Map<String, String> loadManifest() throws Exception {
        Map<String, String> out = new LinkedHashMap<>();
        InputStream in = ReleaseCryptoProbe.class.getResourceAsStream(
                "/fixtures/encryptutil-v9/manifest.txt");
        assertNotNull("fixture manifest missing from androidTest resources", in);
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                int sp = line.indexOf(' ');
                out.put(line.substring(0, sp), line.substring(sp + 1));
            }
        }
        return out;
    }

    private static byte[] fixture(String name) throws Exception {
        InputStream in = ReleaseCryptoProbe.class.getResourceAsStream(
                "/fixtures/encryptutil-v9/" + name + ".bin");
        assertNotNull("fixture " + name + " missing from androidTest resources", in);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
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

    private static Context ctx() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    @Test
    public void committedV9Fixtures_decryptOnDevice() throws Exception {
        // Instrumentation sanity row: we really are inside the installed
        // release app (the release layer installs + drives THIS package).
        assertEquals("com.sentaroh.android.SMBSync2", ctx().getPackageName());
        Map<String, String> manifest = loadManifest();
        assertEquals("manifest must carry the 5 fixture families", 5, manifest.size());
        for (Map.Entry<String, String> e : manifest.entrySet()) {
            byte[] ct = fixture(e.getKey());
            EncryptUtil.CipherParms cp = EncryptUtil.initDecryptEnv(PASSWORD);
            String dec = EncryptUtil.decrypt(ct, cp);
            assertNotNull("fixture " + e.getKey() + " failed to decrypt on device", dec);
            assertEquals("family " + e.getKey() + " plaintext mismatch on device",
                    e.getValue(), hex(dec.getBytes(StandardCharsets.UTF_8)));
        }
    }

    @Test
    public void wrongKey_returnsNullSilently() throws Exception {
        for (Map.Entry<String, String> e : loadManifest().entrySet()) {
            EncryptUtil.CipherParms cp = EncryptUtil.initDecryptEnv(WRONG_PASSWORD);
            assertNull(e.getKey(), EncryptUtil.decrypt(fixture(e.getKey()), cp));
        }
    }

    @Test
    public void jcifsUtilCrypto_getMd4_throughShippedProvider() throws Exception {
        // The SMB1/NTLM logon hash path. Platform MD4 is ABSENT on
        // Android (probe-proven on API 35), so this passing means the
        // SHIPPED bcprov's reflective registry survived R8 intact —
        // the exact breakage -keepnames provably permits.
        MessageDigest md4 = Crypto.getMD4();
        assertNotNull(md4);
        assertEquals("jcifs.util.Crypto MD4 must come from the shipped provider",
                "org.bouncycastle.jce.provider.BouncyCastleProvider",
                Crypto.getProvider().getClass().getName());
        byte[] d = md4.digest("smbsync2-phase25-md4-probe".getBytes(StandardCharsets.UTF_8));
        assertEquals(MD4_VECTOR_HEX, hex(d));
    }

    @Test
    public void bouncyCastleProviderClasses_loadByFqn() throws Exception {
        // Registry-service classes the provider loads by STRING-BUILT
        // FQCN at registration time (invisible to R8 reachability) —
        // pin the two families the shipped-provider paths need: AES
        // (defensive: the v9 PBE ladder's cipher family, also served by
        // the platform's repackaged BC) and MD4 digest (the HARD
        // shipped-BC dependence: SMB1/NTLM, which the row above drills
        // functionally).
        Class.forName("org.bouncycastle.jce.provider.BouncyCastleProvider");
        Class.forName("org.bouncycastle.jcajce.provider.symmetric.AES$Mappings");
        Class.forName("org.bouncycastle.jcajce.provider.digest.MD4$Mappings");
    }
}
