#!/usr/bin/env bash
# gen-encryptutil-v9-fixtures.sh — phase17 one-off EncryptUtil v9 fixture
# generator.
#
# Produces the committed ciphertext fixtures under
# SMBSync2/src/test/resources/fixtures/encryptutil-v9/ by driving the
# PRE-PORT com.sentaroh.android.Utilities.EncryptUtil bytecode from the
# PRISTINE Utilities-1.0.19.aar (the writer of record). The tests read
# these committed bytes with the NEW in-repo port — self-round-trip is a
# tautology for a time-seeded format (encrypt prepends MD5(currentTime
# Millis)), so old-format compatibility is proven ONLY by these
# aar-produced bytes.
#
# WRITER-OF-RECORD NOTE (phase17 swap): the ported EncryptUtil was
# STRIPPED from Utilities-1.0.19-noslf4j.aar when it became in-repo
# source (commit f1d442c1), so the harness reads the PRISTINE aar
# instead — its EncryptUtil/Base64Compat are byte-identical to the
# pre-strip noslf4j copies (verified slf4j-free, and the committed
# fixtures decrypt under both byte-for-byte). Do not re-point this at
# the noslf4j aar: EncryptUtil no longer lives there.
#
# Generation is deterministic in content (fixtures record the plaintext
# alongside the ciphertext; the ciphertext itself embeds a time-prefix
# by design — that is the format under test, and the harness SEEDS a
# known plaintext list, not a clock).
#
# The negative set is EXPRESSED BY THE TESTS against the committed
# positives (deterministic bytes, so no flake): wrong-key (CipherParms
# from a different password ⇒ decrypt returns null — the aar swallows
# BadPaddingException silently), wrong-IV (correct key, IV derived from
# a different seed ⇒ CBC corrupts only block 1; PKCS5 survives, so
# decrypt returns garbage-prefix + intact tail — pinned by suffix
# assertion), and truncated (non-block-multiple ⇒ IllegalBlockSize ⇒
# null). The manifest carries both passwords.
#
# JVM note: PBEWITHSHAAND256BITAES-CBC-BC needs a registered BC
# provider; on device the platform registers it — here we add
# org.bouncycastle.jce.provider.BouncyCastleProvider explicitly from
# the in-repo bcprov-jdk18on-1.87_strip.jar pin.
#
# Fixture families: ascii, latin1(CP1252-representable accents), cjk
# (UTF-8 multi-byte), long (multi-block), with-specials (separator and
# escapable chars); empty is NOT included (the format still prefixes
# the 8-hex timestamp — encrypt("") is exercised by the oracle live).
#
# Re-run: `. scripts/env.sh && bash scripts/gen-encryptutil-v9-fixtures.sh`
# (content-deterministic, NOT byte-identical: output ciphertext embeds
# timestamps, so re-running CHANGES the committed bytes; only re-run
# with a documented reason and
# re-commit, mirroring the lint-baseline regeneration discipline.)
#
# phase24 STATUS: ARCHIVED-EVIDENCE GENERATOR — do NOT re-run. The
# pristine Utilities-1.0.19.aar (writer of record) and the
# bcprov-jdk18on-1.87_strip.jar this harness classpathed were DELETED
# from libs/ at the phase24 jetifier exit; the [ -f ] guards below now
# fail fast by design. The committed fixtures are the sole v9
# old-format evidence. Reviving a re-run requires an aar-era checkout
# (git show <pre-phase24-sha>:SMBSync2/libs/…) and a documented reason.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

# pinned JDK (same discipline as every other tool)
JAVA="${SMBSYNC_JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")}"

# writer-of-record: the PRISTINE aar (pre-strip bytecode — see header)
AAR="SMBSync2/libs/Utilities-1.0.19.aar"
BCJAR="SMBSync2/libs/bcprov-jdk18on-1.87_strip.jar"
OUTDIR="SMBSync2/src/test/resources/fixtures/encryptutil-v9"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

[ -f "$AAR" ] || { echo "ERROR: $AAR missing" >&2; exit 1; }
[ -f "$BCJAR" ] || { echo "ERROR: $BCJAR missing" >&2; exit 1; }

python3 - "$AAR" "$WORK/classes.jar" <<'PY'
import sys, zipfile
open(sys.argv[2],'wb').write(zipfile.ZipFile(sys.argv[1]).read('classes.jar'))
PY

mkdir -p "$WORK/src/com/sentaroh/tools" "$WORK/classes" "$OUTDIR"

cat > "$WORK/src/com/sentaroh/tools/GenEncryptFixtures.java" <<'EOF'
package com.sentaroh.tools;

import com.sentaroh.android.Utilities.Base64Compat;
import com.sentaroh.android.Utilities.EncryptUtil;
import com.sentaroh.android.Utilities.EncryptUtil.CipherParms;

import java.io.IOException;
import java.io.OutputStream;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Security;
import java.util.LinkedHashMap;
import java.util.Map;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

/**
 * One-off phase17 harness: emits v9 ciphertext fixtures produced by the
 * the pre-port aar EncryptUtil bytecode (writer of record — the
 * pristine Utilities-1.0.19.aar since the phase17 strip). Runs ONLY at
 * fixture-generation time;
 * the committed bytes are the evidence.
 */
public class GenEncryptFixtures {

    public static void main(String[] args) throws Exception {
        Security.addProvider(new BouncyCastleProvider());
        Path out = Path.of(args[0]);

        // known plaintexts (synthetic; no user data)
        Map<String, String> cases = new LinkedHashMap<>();
        cases.put("ascii", "The quick brown fox jumps over the lazy dog");
        cases.put("latin1", "caf\u00e9 na\u00efve r\u00e9sum\u00e9");
        cases.put("cjk", "\u540c\u671f\u5316\u30d5\u30a1\u30a4\u30eb\u4e2d\u6587\u6d4b\u8bd5");
        cases.put("long", repeat("SMBSync2-v9-fixture-block.", 32)); // ~700 bytes, multi AES block
        cases.put("with-specials", "line1\ttab|semi;colon 'quote' \"dq\" \\slash/eq=plus+");

        String password = "fixture-password-v9";
        String wrongPassword = "NOT-the-fixture-password";

        CipherParms cp = EncryptUtil.initEncryptEnv(password);

        for (Map.Entry<String, String> e : cases.entrySet()) {
            byte[] ct = EncryptUtil.encrypt(e.getValue(), cp);
            if (ct == null) throw new IllegalStateException("encrypt failed for " + e.getKey());
            writeBytes(out, e.getKey() + ".bin", ct);
        }

        // truncated ciphertext (length not multiple of 16) for robustness pin
        byte[] ctLong = EncryptUtil.encrypt(cases.get("long"), cp);
        byte[] truncated = java.util.Arrays.copyOf(ctLong, ctLong.length - 7);
        writeBytes(out, "truncated.bin", truncated);

        // makeSHA1Hash vectors (the app-password path uses this member)
        Writer w = Files.newBufferedWriter(out.resolve("sha1-vectors.txt"));
        for (String s : new String[]{
                "", "abc", "The quick brown fox jumps over the lazy dog",
                "\u30d1\u30b9\u30ef\u30fc\u30c9"}) {
            w.write(hex(s.getBytes(StandardCharsets.UTF_8)) + " "
                    + EncryptUtil.makeSHA1Hash(s) + "\n");
        }
        w.close();

        // manifest: plaintext hex (UTF-8) + metadata so tests can assert
        // decrypt without duplicating literals
        Writer m = Files.newBufferedWriter(out.resolve("manifest.txt"));
        m.write("# EncryptUtil v9 fixtures — generated by "
                + "scripts/gen-encryptutil-v9-fixtures.sh against the "
                + "pre-port Utilities-1.0.19.aar bytecode (phase17)\n");
        m.write("# password=" + password + "\n");
        m.write("# wrongPassword=" + wrongPassword + "\n");
        for (Map.Entry<String, String> e : cases.entrySet()) {
            m.write(e.getKey() + " " + hex(e.getValue().getBytes(StandardCharsets.UTF_8)) + "\n");
        }
        m.close();
        System.out.println("fixtures written to " + out);
    }

    private static String repeat(String s, int n) {
        StringBuilder sb = new StringBuilder(s.length() * n);
        for (int i = 0; i < n; i++) sb.append(s);
        return sb.toString();
    }

    private static void writeBytes(Path dir, String name, byte[] b) throws IOException {
        Files.write(dir.resolve(name), b);
    }

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
EOF

echo "compiling harness (pinned JDK) against aar bytecode..."
"$JAVA/bin/javac" -cp "$WORK/classes.jar:$BCJAR" -d "$WORK/classes" \
    "$WORK/src/com/sentaroh/tools/GenEncryptFixtures.java"

echo "generating fixtures (aar is the writer of record)..."
"$JAVA/bin/java" -cp "$WORK/classes:$WORK/classes.jar:$BCJAR" \
    com.sentaroh.tools.GenEncryptFixtures "$PWD/$OUTDIR"

echo
sha256sum "$OUTDIR"/* | tee "$WORK/fixture-sha.txt"
echo "FIXTURES OK: $OUTDIR"
