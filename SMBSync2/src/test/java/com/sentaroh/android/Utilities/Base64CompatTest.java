package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.nio.charset.StandardCharsets;

import org.junit.Test;

/**
 * phase14 Stage-A prep oracle for Base64Compat (com.sentaroh.android.
 * Utilities — today inside the Utilities-1.0.19-noslf4j.aar binary;
 * phase17 ports it to source). Written RED-FIRST against a
 * classpath-shadowing mutant.
 *
 * Why this matters: EVERY credential-bearing codec in the app flows
 * through this class with the NO_WRAP flag (SyncTaskUtil's profile
 * encrypt/decrypt, ImportOldProfileList, ApplicationPasswordUtil) — the v9
 * profile format embeds these encodings in persisted files. A phase17/26
 * port that subtly changes flag semantics corrupts every stored profile.
 *
 * The differential rows vs java.util.Base64 encode the compatibility
 * contract: where Android's util differs from the JDK's is exactly where
 * a naive "just use java.util.Base64" port would break user data.
 */
public class Base64CompatTest {

    private static final byte[] DEADBEEF = {
            (byte) 0xDE, (byte) 0xAD, (byte) 0xBE, (byte) 0xEF};

    // ---- encode ------------------------------------------------------------

    @Test
    public void encode_noWrap_matchesJdkBasicEncoderExactly() {
        // NO_WRAP output == java.util.Base64 basic encoder output: the
        // compatibility contract for every persisted credential encoding
        assertEquals(java.util.Base64.getEncoder().encodeToString(DEADBEEF),
                Base64Compat.encodeToString(DEADBEEF, Base64Compat.NO_WRAP));
        assertEquals("3q2+7w==",
                Base64Compat.encodeToString(DEADBEEF, Base64Compat.NO_WRAP));
        assertEquals("EjRWeA==",
                Base64Compat.encodeToString(new byte[]{0x12, 0x34, 0x56, 0x78},
                        Base64Compat.NO_WRAP));
        // the three remainder lengths exercise the alphabet's = padding
        assertEquals("/w==",
                Base64Compat.encodeToString(new byte[]{(byte) 0xFF}, Base64Compat.NO_WRAP));
        assertEquals("//4=",
                Base64Compat.encodeToString(new byte[]{(byte) 0xFF, (byte) 0xFE},
                        Base64Compat.NO_WRAP));
        assertEquals("", Base64Compat.encodeToString(new byte[0], Base64Compat.NO_WRAP));
    }

    @Test
    public void encode_defaultWrapsAt76Chars_whereJdkDoesNot() {
        // differential vs the JDK: DEFAULT (flag 0) wraps at 76 columns and
        // appends a trailing newline — the JDK basic encoder never wraps.
        // 60 bytes → 80 base64 chars → 76-char line + 4-char line + "\n"
        byte[] sixty = new byte[60];
        java.util.Arrays.fill(sixty, (byte) 'z');
        String big = Base64Compat.encodeToString(sixty, Base64Compat.DEFAULT);
        String[] lines = big.split("\n", -1);
        assertEquals("60 bytes → wrapped body + trailing newline",
                3, lines.length);
        assertEquals(76, lines[0].length());
        assertEquals(4, lines[1].length());
        assertEquals("", lines[2]); // trailing newline → empty last element
        assertEquals("JDK never wraps — the differential witness",
                java.util.Base64.getEncoder().encodeToString(sixty).indexOf('\n'),
                -1);
    }

    @Test
    public void encode_crlfAndNoPaddingBehaviour() {
        byte[] eighty = new byte[80];
        java.util.Arrays.fill(eighty, (byte) 'z');
        String crlf = Base64Compat.encodeToString(eighty, Base64Compat.CRLF);
        assertEquals("line separators must be CRLF, trailing CRLF present",
                "\r\n", crlf.substring(crlf.length() - 2));
        // NO_PADDING drops the '=' fill (adds a newline: DEFAULT-ish output)
        assertEquals("3q2+7w\n",
                Base64Compat.encodeToString(DEADBEEF, Base64Compat.NO_PADDING));
    }

    @Test
    public void encode_urlSafeSwitchesAlphabet() {
        String urlSafe = Base64Compat.encodeToString(
                new byte[]{(byte) 0xFF, (byte) 0xFE},
                Base64Compat.URL_SAFE | Base64Compat.NO_WRAP);
        assertEquals("__4=", urlSafe);
        // vs the standard alphabet:
        assertEquals("//4=",
                Base64Compat.encodeToString(new byte[]{(byte) 0xFF, (byte) 0xFE},
                        Base64Compat.NO_WRAP));
    }

    // ---- decode ------------------------------------------------------------

    @Test
    public void decode_roundTripsNoWrapAndDefault() {
        assertArrayEquals(DEADBEEF,
                Base64Compat.decode("3q2+7w==", Base64Compat.NO_WRAP));
        assertArrayEquals(DEADBEEF,
                Base64Compat.decode("3q2+7w==\n", Base64Compat.DEFAULT));
    }

    @Test
    public void decode_toleratesTrailingNewlineUnderNoWrap_whereJdkThrows() {
        // differential pin: the aar's decoder skips whitespace even in
        // NO_WRAP mode; the JDK basic decoder rejects it. Profiles saved
        // by older app versions embed trailing newlines — this tolerance
        // is load-bearing.
        assertArrayEquals(DEADBEEF,
                Base64Compat.decode("3q2+7w==\n", Base64Compat.NO_WRAP));
        boolean jdkThrew = false;
        try {
            java.util.Base64.getDecoder().decode("3q2+7w==\n");
        } catch (IllegalArgumentException e) {
            jdkThrew = true;
        }
        assertEquals("JDK decoder must reject (witness of the differential)",
                true, jdkThrew);
    }

    @Test
    public void decode_urlSafeAlphabet() {
        // '__8=' under URL_SAFE decodes to 0xFF 0xFF (__,_ = 63,63; 8 = 60)
        assertArrayEquals(new byte[]{(byte) 0xFF, (byte) 0xFF},
                Base64Compat.decode("__8=", Base64Compat.URL_SAFE));
        // and the URL encoder round-trips its own output
        byte[] fe = {(byte) 0xFF, (byte) 0xFE};
        assertArrayEquals(fe, Base64Compat.decode(
                Base64Compat.encodeToString(fe, Base64Compat.URL_SAFE | Base64Compat.NO_WRAP),
                Base64Compat.URL_SAFE));
    }

    @Test
    public void decode_byteArrayOverloads_behaveLikeStringOnes() {
        byte[] encoded = "3q2+7w==".getBytes(StandardCharsets.US_ASCII);
        assertArrayEquals(DEADBEEF, Base64Compat.decode(encoded, Base64Compat.NO_WRAP));
        assertArrayEquals(DEADBEEF,
                Base64Compat.decode(encoded, 0, encoded.length, Base64Compat.NO_WRAP));
    }

    @Test
    public void encode_byteArrayOverloads_behaveLikeStringOnes() {
        assertArrayEquals(
                Base64Compat.encodeToString(DEADBEEF, Base64Compat.NO_WRAP)
                        .getBytes(StandardCharsets.US_ASCII),
                Base64Compat.encode(DEADBEEF, Base64Compat.NO_WRAP));
    }

    @Test
    public void flagConstantValues_areAndroidUtilCompatible() {
        // the flags mirror android.util.Base64's bit values: callers pass
        // these ints positionally (also into aar methods), so they are wire
        assertEquals(0, Base64Compat.DEFAULT);
        assertEquals(1, Base64Compat.NO_PADDING);
        assertEquals(2, Base64Compat.NO_WRAP);
        assertEquals(4, Base64Compat.CRLF);
        assertEquals(8, Base64Compat.URL_SAFE);
        assertEquals(16, Base64Compat.NO_CLOSE);
    }
}
