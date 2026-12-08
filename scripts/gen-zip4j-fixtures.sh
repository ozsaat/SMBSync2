#!/usr/bin/env bash
# gen-zip4j-fixtures.sh — phase23 one-off zip-engine fixture generator.
#
# Produces the committed zip fixtures under
# SMBSync2/src/test/resources/fixtures/zip4j-v1/ by driving the
# PRE-PORT com.sentaroh.android.Utilities.ZipUtil bytecode (the
# Utilities-1.0.19-noslf4j.aar classes.jar) linked against the aar's
# EMBEDDED zip4j-1.3.2-mod-01.jar + juniversalchardet-1.0.3.jar. The
# committed bytes are OLD-WRITER evidence: the 2.11.6-based port must
# read every one of them back (and the new-writer→old-reader direction
# is covered by reading NEW-written zips with java.util.zip + the
# pinned 2.x reader).
#
# PROVENANCE GUARD (phase21 discipline): the generator REFUSES to run
# once the zip cluster is stripped from the aar — a re-run would
# silently resolve ZipUtil from the in-repo port and turn the
# old-writer fixtures into self-round-trip tautologies.
#
# Null-safety: createEncZipFile(Context, ThreadCtrl,
# ProgressBarDialogFragment, ...) only dereferences tc via the
# `tc == null || tc.isEnabled()` short-circuit and pbdf behind explicit
# null checks (bytecode-verified); Context is never dereferenced in the
# write path. The harness passes null,null,null — ZipUtil runs pure.
#
# Determinism notes:
# - deflate payloads depend only on input bytes + level.
# - local-file-header timestamps are emitted as DosTime(now) — NOT
#   deterministic across runs. Fixture assertions in the oracle suite
#   therefore never pin raw bytes; they pin READ-BACK content, names,
#   encodings and (where meaningful) full-file sha256 of entries whose
#   headers are crafted deterministically (see ZIP-ENTRY-TS note below:
#   the harness sets last-modified explicitly through the 1.x
#   setLastModifiedFileTime(Date) parameters API — no wait, the aar's
#   ZipParameters has no such setter; ZipUtil derives DosTime from the
#   SOURCE FILE's lastModified(). The harness therefore touch()es the
#   source files to fixed mtimes before zipping — deterministic.
# - The same touch()-then-zip trick makes every zip byte-stable except
#   AES/standard-encryption salt+verification bytes, which the 1.x
#   writer seeds from Random. Encrypted fixtures are therefore NOT
#   byte-pin candidates; the suite asserts their CONTENT after
#   authenticated extraction (that is the payload that must survive).
#
# Re-run: `. scripts/env.sh && bash scripts/gen-zip4j-fixtures.sh`
# (content-deterministic for the unencrypted fixtures; encrypted
# fixtures vary per-run by salt — re-run only with a documented
# reason + re-commit, mirroring the gen-encryptutil discipline).
#
# phase24 STATUS: ARCHIVED-EVIDENCE GENERATOR — do NOT re-run. The
# Utilities-1.0.19-noslf4j.aar and bcprov-jdk18on-1.87_strip.jar this
# harness drove were DELETED from libs/ at the phase24 jetifier exit
# (the aar is extinct; there is no old-writer binary left to drive).
# The [ -f ] guards below now fail fast by design, preserving the
# provenance discipline: the committed fixtures are the sole
# old-writer evidence. Reviving a re-run requires an aar-era checkout
# (git show <pre-phase24-sha>:SMBSync2/libs/…) and a documented reason.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

JAVA="${SMBSYNC_JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")}"
AAR="SMBSync2/libs/Utilities-1.0.19-noslf4j.aar"
BCJAR="SMBSync2/libs/bcprov-jdk18on-1.87_strip.jar"
OUTDIR="SMBSync2/src/test/resources/fixtures/zip4j-v1"
ANDROIDJAR="${ANDROID_HOME:-$HOME/Android/Sdk}/platforms/android-34/android.jar"
APPCLASSES="SMBSync2/build/intermediates/javac/debug/compileDebugJavaWithJavac/classes"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

[ -f "$AAR" ] || { echo "ERROR: $AAR missing" >&2; exit 1; }
[ -f "$BCJAR" ] || { echo "ERROR: $BCJAR missing" >&2; exit 1; }
[ -f "$ANDROIDJAR" ] || { echo "ERROR: android.jar missing at $ANDROIDJAR" >&2; exit 1; }
[ -d "$APPCLASSES" ] || { echo "ERROR: $APPCLASSES missing (run assembleDebug first — provides ProgressBarDialogFragment + Slf4jCompat compiled classes)" >&2; exit 1; }

mkdir -p "$WORK/src/com/sentaroh/tools" "$WORK/classes" "$OUTDIR"

python3 - "$AAR" "$WORK/classes.jar" <<'PY'
import sys, zipfile
open(sys.argv[2],'wb').write(zipfile.ZipFile(sys.argv[1]).read('classes.jar'))
PY

# PROVENANCE GUARD: the zip cluster must still be IN the aar.
python3 - "$WORK/classes.jar" <<'PY'
import sys, zipfile
names = zipfile.ZipFile(sys.argv[1]).namelist()
need = 'com/sentaroh/android/Utilities/ZipUtil.class'
if need not in names:
    sys.stderr.write("ERROR: %s absent from the aar classes.jar — the zip "
        "cluster has been stripped; a re-run would silently use the in-repo "
        "port as the writer. Regenerating would erase the old-writer "
        "evidence. Refusing.\n" % need)
    sys.exit(1)
print("provenance OK: ZipUtil resolves from the aar classes.jar")
PY

# Extract the embedded jars the aar links against (old-writer world).
python3 - "$AAR" "$WORK/zip4j-1.3.2-mod-01.jar" "$WORK/juniversalchardet-1.0.3.jar" <<'PY'
import sys, zipfile
z = zipfile.ZipFile(sys.argv[1])
open(sys.argv[2],'wb').write(z.read('libs/zip4j-1.3.2-mod-01.jar')
    if 'libs/zip4j-1.3.2-mod-01.jar' in z.namelist() else z.read('libs/zip4j-1.3.2-mod-01.jar'))
open(sys.argv[3],'wb').write(z.read('libs/juniversalchardet-1.0.3.jar'))
print("embedded jars extracted")
PY

# (no per-source prerequisites: the harness driver compiles against
# compiled APPCLASSES + android.jar, phase21 discipline)
cat > "$WORK/src/com/sentaroh/tools/GenZip4jFixtures.java" <<'EOF'
package com.sentaroh.tools;

import com.sentaroh.android.Utilities.Slf4jCompat.Logger;
import com.sentaroh.android.Utilities.Slf4jCompat.LoggerFactory;
import com.sentaroh.android.Utilities.ThreadCtrl;
import com.sentaroh.android.Utilities.ZipUtil;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

/**
 * One-off phase23 harness: emits old-writer zip fixtures produced by
 * the pre-port aar ZipUtil bytecode linked against the aar's embedded
 * zip4j-1.3.2-mod-01.jar. Writer of record: the
 * Utilities-1.0.19-noslf4j.aar (zip cluster still inside classes.jar).
 */
public class GenZip4jFixtures {

    // fixed mtimes => deterministic local-file-header DosTime for the
    // unencrypted fixtures (ZipUtil derives DosTime from source-file
    // lastModified via 1.x ZipParameters default flow).
    private static final long FIXED_MTIME_MS = 1577836800000L; // 2020-01-01T00:00:00Z

    private static void touch(File f) throws Exception {
        if (!f.setLastModified(FIXED_MTIME_MS)) throw new IllegalStateException("setLastModified failed on " + f);
    }

    private static File writeFile(File dir, String name, String content) throws Exception {
        Files.createDirectories(dir.getParentFile().toPath());
        try (OutputStream os = new FileOutputStream(dir)) {
            os.write(content.getBytes(StandardCharsets.UTF_8));
        }
        File f = new File(dir.getParentFile(), name);
        touch(f);
        return f;
    }

    public static void main(String[] args) throws Exception {
        File outDir = new File(args[0]);
        File work = new File(args[1]);
        outDir.mkdirs();
        work.mkdirs();
        File payloadDir = new File(work, "payload");
        payloadDir.mkdirs();

        // --- corpus ------------------------------------------------------
        String lorem = "SMBSync2 phase23 old-writer fixture payload. "
                + "The quick brown fox jumps over the lazy dog. ";
        StringBuilder bigBuilder = new StringBuilder();
        for (int i = 0; i < 200; i++) bigBuilder.append(lorem);
        String big = bigBuilder.toString(); // ~19KB, compressible
        String small = "tiny";               // <100 bytes => 1.x STORE rule
        String cjk = "\u540c\u671f\u5316\u30d5\u30a1\u30a4\u30eb\u4e2d\u6587\u6d4b\u8bd5"; // CJK round-trip payload

        File bigFile = writeFile(new File(payloadDir, "src/big.txt"), "big.txt", big);
        File smallFile = writeFile(new File(payloadDir, "src/tiny.txt"), "tiny.txt", small);
        File cjkFile = writeFile(new File(payloadDir, "src/cjk.txt"), "cjk.txt", cjk);

        // --- 1. plain zip (createZipFile -> comp_level 7, no encrypt) ----
        File stdZip = new File(outDir, "old-std.zip");
        deleteIfExists(stdZip);
        boolean ok = ZipUtil.createZipFile(null, null, null,
                stdZip.getPath(), payloadDir.getPath() + "/src", bigFile.getPath(), smallFile.getPath(), cjkFile.getPath());
        if (!ok) throw new IllegalStateException("createZipFile returned false");

        // --- 2. AES-128 ---------------------------------------------------
        File aes128Zip = new File(outDir, "old-aes128.zip");
        deleteIfExists(aes128Zip);
        ok = ZipUtil.createAes128EncZipFile(null, null, null,
                aes128Zip.getPath(), payloadDir.getPath() + "/src", "fixture-aes128-pw", bigFile.getPath(), smallFile.getPath());
        if (!ok) throw new IllegalStateException("createAes128EncZipFile returned false");

        // --- 3. AES-256 ---------------------------------------------------
        File aes256Zip = new File(outDir, "old-aes256.zip");
        deleteIfExists(aes256Zip);
        ok = ZipUtil.createAes256EncZipFile(null, null, null,
                aes256Zip.getPath(), payloadDir.getPath() + "/src", "fixture-aes256-pw", bigFile.getPath(), cjkFile.getPath());
        if (!ok) throw new IllegalStateException("createAes256EncZipFile returned false");

        // --- 4. standard-encryption zip ----------------------------------
        File stdEncZip = new File(outDir, "old-stdenc.zip");
        deleteIfExists(stdEncZip);
        ok = ZipUtil.createStandardEncZipFile(null, null, null,
                stdEncZip.getPath(), payloadDir.getPath() + "/src", "fixture-std-pw", smallFile.getPath());
        if (!ok) throw new IllegalStateException("createStandardEncZipFile returned false");

        // --- 5. Shift_JIS filename zip (detectFileNameEncoding fixture) --
        // The aar's detectFileNameEncoding path decodes NON-utf8-flagged
        // names through Cp850 and feeds the bytes to juniversalchardet.
        // A zip whose entry names are Shift_JIS-encoded WITHOUT the UTF-8
        // GPF bit is the fixture: detection must return "Shift_JIS".
        // Produced with raw java.util.zip: entry name bytes re-encoded
        // through Shift_JIS with the UTF-8 flag deliberately NOT set —
        // this is exactly the "user archive from a Japanese tool" shape.
        File sjisZip = new File(outDir, "old-sjis-names.zip");
        deleteIfExists(sjisZip);
        try (java.util.zip.ZipOutputStream zos =
                     new java.util.zip.ZipOutputStream(new FileOutputStream(sjisZip),
                             java.nio.charset.Charset.forName("Shift_JIS"))) {
            // java.util.zip with an explicit non-UTF8 charset clears the
            // UTF-8 GPF bit and encodes the name with Shift_JIS.
            zos.putNextEntry(new java.util.zip.ZipEntry("\u65e5\u672c\u8a9e\u30d5\u30a1\u30a4\u30eb.txt"));
            zos.write(lorem.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
            zos.putNextEntry(new java.util.zip.ZipEntry("\u65e5\u672c\u8a9e\u30d5\u30a1\u30a4\u30eb2.txt"));
            zos.write(lorem.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }

        // --- 6. dos-time edge payload (edge-case entries) ---------------
        // Pre-1980 mtime => 1.x javaToDosTime returns 0x210000 (1980:0:0
        // day 0). zip4j tolerates; java.util.zip read-back must survive.
        File edgeZip = new File(outDir, "old-dostime-edge.zip");
        deleteIfExists(edgeZip);
        File pre1980 = writeFile(new File(payloadDir, "src/pre-1980.txt"), "pre-1980.txt", "edge");
        if (!pre1980.setLastModified(0L)) throw new IllegalStateException("mtime 0 failed");
        ok = ZipUtil.createZipFile(null, null, null,
                edgeZip.getPath(), payloadDir.getPath() + "/src", pre1980.getPath());
        if (!ok) throw new IllegalStateException("edge createZipFile returned false");

        // --- 7. empty-ish + directory entries ------------------------------
        File dirZip = new File(outDir, "old-dirs.zip");
        deleteIfExists(dirZip);
        File sub = new File(payloadDir, "src/subdir");
        sub.mkdirs();
        File subFile = writeFile(new File(sub, "nested.txt"), "nested.txt", "nested-content");
        ok = ZipUtil.createZipFile(null, null, null,
                dirZip.getPath(), payloadDir.getPath(), new File(payloadDir, "src").getPath());
        if (!ok) throw new IllegalStateException("dirs createZipFile returned false");

        // --- manifest notes (hashes appended by the bash wrapper) --------
        StringBuilder sb = new StringBuilder();
        sb.append("# zip4j-v1 fixtures — generated by scripts/gen-zip4j-fixtures.sh against the\n");
        sb.append("# Utilities-1.0.19-noslf4j.aar ZipUtil + embedded zip4j-1.3.2-mod-01.jar (phase23)\n");
        sb.append("# passwords: old-aes128.zip=fixture-aes128-pw  old-aes256.zip=fixture-aes256-pw\n");
        sb.append("#            old-stdenc.zip=fixture-std-pw\n");
        sb.append("# source mtimes pinned to 2020-01-01T00:00:00Z (pre-1980 edge case pinned to 0)\n");
        sb.append("# salts are Random-seeded (1.x writer): encrypted fixtures are NOT byte-pinned,\n");
        sb.append("# their authenticated read-back content is the assertion target.\n");
        Files.write(new File(outDir, "manifest.txt").toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));

        System.out.println("fixtures written to " + outDir);
        for (File f : outDir.listFiles()) System.out.println("  " + f.getName() + " " + f.length());
    }

    private static void deleteIfExists(File f) {
        if (f.exists() && !f.delete()) throw new IllegalStateException("cannot delete " + f);
    }
}
EOF

# In-repo APPCLASSES supply ProgressBarDialogFragment + Slf4jCompat +
# the phase17 leaves (ZipUtil links against them); android.jar completes
# the compile+runtime classpath (phase21 discipline). The aar
# classes.jar rides FIRST so ZipUtil itself resolves from the aar.
"$JAVA/bin/javac" -encoding UTF-8 \
    -cp "$WORK/classes.jar:$APPCLASSES:$WORK/zip4j-1.3.2-mod-01.jar:$WORK/juniversalchardet-1.0.3.jar:$BCJAR:$ANDROIDJAR" \
    -d "$WORK/classes" \
    "$WORK/src/com/sentaroh/tools/GenZip4jFixtures.java"

echo "running fixture generator (old-writer world: aar + embedded 1.3.2-mod)..."
"$JAVA/bin/java" -Dfile.encoding=UTF-8 \
    -cp "$WORK/classes:$WORK/classes.jar:$APPCLASSES:$WORK/zip4j-1.3.2-mod-01.jar:$WORK/juniversalchardet-1.0.3.jar:$BCJAR:$ANDROIDJAR" \
    com.sentaroh.tools.GenZip4jFixtures "$OUTDIR" "$WORK/payload-root"

# Hashes appended to the manifest (zip files only — the manifest itself
# is excluded, no self-reference).
sha256sum "$OUTDIR"/*.zip | tee -a "$OUTDIR/manifest.txt"
echo
echo "GEN OK: $OUTDIR"
