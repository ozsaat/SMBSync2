#!/usr/bin/env bash
# gen-logwriter-fixtures.sh — phase21 one-off CommonLogWriter fixture
# generator.
#
# Produces the committed log-file fixtures under
# SMBSync2/src/test/resources/fixtures/logwriter-v1/ by driving the
# PRE-PORT com.sentaroh.android.Utilities.LogUtil.CommonLogWriter
# bytecode. Writer of record: the CURRENT Utilities-1.0.19-noslf4j.aar
# — the LogUtil cluster is still IN this aar on phase21's pre-port tree
# (unlike the EncryptUtil case, which was already stripped at phase17
# and forced the pristine aar); strip happens in this phase's swap
# commit. Do not re-run after the strip: the post-port source writer
# becomes the implementation under test and the committed bytes are the
# aar-era evidence.
#
# Method: CommonLogWriter is fully static with private fields, but its
# public writeLog(Context, String[]) drives the entire action dispatch
# synchronously (SEND/FLUSH/RESET/ROTATE/DELETE/CLOSE). Log.v is
# invoked only in debug_level>0 branches, so the harness runs with
# cgp debugLevel=0 and logcat disabled — no android.util.Log (not
# mocked on JVM) is ever reached. Context is passed around, never
# dereferenced (null-safe in this path).
#
# Determinism: every fixture line embeds a FIXED timestamp string in the
# message payload supplied by the harness itself ("M I <fixed-ts> <id>"
# mirrors what CommonLogUtil.addLogMsg would build; addLogMsg needs a
# Context-bearing instance — bypassed by calling writeLog directly).
# PrintWriter.println uses platform line.separator (\n on both Linux
# JVM and Android), so bytes are deterministic modulo charset (UTF-8
# pinned via -Dfile.encoding).
#
# Fixture families:
# - send-basic.txt:      3 SENDs -> 3 lines, current log file
# - rotate-split.txt:    SENDs + ROTATE (rename to _SDF name) + SEND after
#                        reopen; final current log holds the tail line
# - delete-current.txt:  SEND + DELETE (closes writer, deletes current)
# - reset.txt:           SEND + RESET (close+reopen; append-only content)
# - sequence dir listing snapshot (<family>-listing.txt): the _20 names
#                        present after rotate, proving the filter shape
#
# Re-run: `. scripts/env.sh && bash scripts/gen-logwriter-fixtures.sh`
# (content-deterministic for send-basic/delete/reset; rotate names embed
# wall-clock SDF — only re-run with a documented reason + re-commit,
# mirroring the gen-encryptutil discipline.)
#
# phase24 STATUS: ARCHIVED-EVIDENCE GENERATOR — do NOT re-run. The
# Utilities-1.0.19-noslf4j.aar (writer of record) and the
# bcprov-jdk18on-1.87_strip.jar this harness classpathed were DELETED
# from libs/ at the phase24 jetifier exit; the [ -f ] guards below now
# fail fast by design. The committed fixtures are the sole
# aar-era-writer evidence. Reviving a re-run requires an aar-era
# checkout (git show <pre-phase24-sha>:SMBSync2/libs/…) and a
# documented reason.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

# pinned JDK (same discipline as every other tool)
JAVA="${SMBSYNC_JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")}"

AAR="SMBSync2/libs/Utilities-1.0.19-noslf4j.aar"
BCJAR="SMBSync2/libs/bcprov-jdk18on-1.87_strip.jar"
OUTDIR="SMBSync2/src/test/resources/fixtures/logwriter-v1"
APPCLASSES="SMBSync2/build/intermediates/javac/debug/compileDebugJavaWithJavac/classes"
ANDROIDJAR="${ANDROID_HOME:-$HOME/Android/Sdk}/platforms/android-34/android.jar"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

[ -f "$AAR" ] || { echo "ERROR: $AAR missing" >&2; exit 1; }
[ -d "$APPCLASSES" ] || { echo "ERROR: $APPCLASSES missing (run assembleDebug first)" >&2; exit 1; }
[ -f "$ANDROIDJAR" ] || { echo "ERROR: android.jar missing at $ANDROIDJAR" >&2; exit 1; }

python3 - "$AAR" "$WORK/classes.jar" <<'PY'
import sys, zipfile
open(sys.argv[2],'wb').write(zipfile.ZipFile(sys.argv[1]).read('classes.jar'))
PY

# PROVENANCE GUARD (phase21-review, build/test lens): the committed
# fixtures' writer of record is the PRE-STRIP aar bytecode. Since the
# phase21 strip the LogUtil classes are gone from the aar — a re-run
# would silently resolve CommonLogWriter from $APPCLASSES (the in-repo
# port), turning the old-writer->new-reader evidence into a
# self-round-trip tautology. Fail loudly instead.
python3 - "$WORK/classes.jar" <<'PY'
import sys, zipfile
names = zipfile.ZipFile(sys.argv[1]).namelist()
need = 'com/sentaroh/android/Utilities/LogUtil/CommonLogWriter.class'
if need not in names:
    sys.stderr.write("ERROR: %s absent from the aar classes.jar — the "
        "LogUtil cluster has been stripped, so a re-run can no longer "
        "produce aar-era fixtures (the in-repo port would be the "
        "writer). Regenerating fixtures would erase the committed "
        "old-writer evidence. Refusing.\n" % need)
    sys.exit(1)
print("provenance OK: CommonLogWriter resolves from the aar classes.jar")
PY

mkdir -p "$WORK/src/com/sentaroh/tools" "$WORK/classes" "$OUTDIR"

cat > "$WORK/src/com/sentaroh/tools/GenLogWriterFixtures.java" <<'EOF'
package com.sentaroh.tools;

import com.sentaroh.android.Utilities.CommonGlobalParms;
import com.sentaroh.android.Utilities.LogUtil.CommonLogWriter;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * One-off phase21 harness: emits log-file fixtures produced by the
 * pre-port aar CommonLogWriter bytecode (writer of record — the
 * Utilities-1.0.19-noslf4j.aar on phase21's pre-port tree). The
 * committed bytes are the evidence; the in-repo port must reproduce
 * them byte-for-byte through the same public writeLog(Context,
 * String[]) surface.
 */
public class GenLogWriterFixtures {

    private static CommonGlobalParms parms(String dir, String name) {
        CommonGlobalParms cgp = new CommonGlobalParms();
        cgp.setDebugLevel(0);          // silence every Log.v branch
        cgp.setLogcatEnabled(false);   // belt+braces
        cgp.setLogEnabled(true);
        cgp.setLogLimitSize(1024 * 1024 * 1024); // 1 GiB: conditional
                                                 // rotate must NOT fire
        cgp.setLogMaxFileCount(10);
        cgp.setLogDirName(dir);
        cgp.setLogFileName(name);
        cgp.setApplicationTag("SMBSync2");
        return cgp;
    }

    // fixed payload lines: "M I <fixed-ts> <16-pad-id><msg>" mirrors the
    // CommonLogUtil.addLogMsg shape (buildPrintLogMsg) with the ts
    // frozen by the harness so bytes are deterministic
    private static final String TS = "2026/12/07 09:15:42.123";
    private static final String ID = "FixtureHarness  ";

    private static String sendLine(String msg) {
        return "M I " + TS + " " + ID + msg;
    }

    private static void drainQueue() throws Exception {
        // writeLog is synchronous; no queue/thread involvement when
        // called directly (enqueue is the async entry). Nothing to do.
    }

    public static void main(String[] args) throws Exception {
        Path out = Path.of(args[0]);
        String root = out.resolve("work").toString();
        new File(root).mkdirs();

        String[][] actions = new String[][]{
            {"send-basic", "SEND", "first line"},
            {"send-basic", "SEND", "second line"},
            {"send-basic", "SEND", "third line"},
            {"rotate-split", "SEND", "pre-rotate line"},
            {"rotate-split", "ROTATE", ""},
            {"rotate-split", "SEND", "post-rotate line"},
            {"delete-current", "SEND", "doomed line"},
            {"delete-current", "DELETE", ""},
            {"delete-current", "SEND", "after-delete line"},
            {"reset", "SEND", "pre-reset line"},
            {"reset", "RESET", ""},
            {"reset", "SEND", "post-reset line"},
        };

        for (String fam : new String[]{"send-basic", "rotate-split",
                "delete-current", "reset"}) {
            CommonGlobalParms cgp = parms(root + "/" + fam, "smbsync2");
            // prime the static mCgp/debug_level/mContext state without
            // touching the queue/thread (action==null branch of enqueue)
            CommonLogWriter.enqueue(cgp, null, null, "", false);
            // RESET re-runs initParms (log_dir is static-carryover from
            // the previous family otherwise — a frozen quirk) and
            // reopens the writer in THIS family's dir. debug 0 => the
            // "re-initialized" line is skipped.
            CommonLogWriter.writeLog(null,
                    new String[]{cgp.getLogIntentReset(), ""});
            for (String[] act : actions) {
                if (!act[0].equals(fam)) continue;
                String action = act[1].intern();
                String ai;
                if (action.equals("SEND")) ai = cgp.getLogIntentSend();
                else if (action.equals("ROTATE")) ai = cgp.getLogIntentRotate();
                else if (action.equals("DELETE")) ai = cgp.getLogIntentDelete();
                else if (action.equals("RESET")) ai = cgp.getLogIntentReset();
                else throw new IllegalStateException(action);
                CommonLogWriter.writeLog(null,
                        new String[]{ai, sendLine(act[2])});
            }
            // close: flush to disk. CLOSE flushes+closes only if the
            // writer is open; DELETE closed then SEND reopened it.
            CommonLogWriter.writeLog(null,
                    new String[]{cgp.getLogIntentClose(), ""});

            // snapshot this family NOW (next family's RESET will move
            // the static log_dir away, but files stay put — still, the
            // per-family snapshot keeps the provenance obvious)
            File dir = new File(root + "/" + fam);
            List<String> listing = new ArrayList<>();
            File[] fs = dir.listFiles();
            if (fs != null) {
                java.util.Arrays.sort(fs);
                for (File f : fs) {
                    if (f.isDirectory() || !f.getName().startsWith("smbsync2")) {
                        continue;
                    }
                    String masked = f.getName()
                            .replaceAll("\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2}-\\d{3}",
                                    "<DATE>");
                    listing.add(masked + " " + f.length());
                }
            }
            Files.write(out.resolve(fam + "-listing.txt"),
                    String.join("\n", listing).getBytes(StandardCharsets.UTF_8));
            for (File f : fs == null ? new File[0] : fs) {
                if (f.isDirectory() || !f.getName().startsWith("smbsync2")) {
                    continue;
                }
                byte[] b = Files.readAllBytes(f.toPath());
                String key;
                if (f.getName().equals("smbsync2.txt")) {
                    key = fam + "-current.txt";
                } else {
                    key = fam + "-rotated-sha.txt";
                }
                if (key.endsWith("-sha.txt")) {
                    Files.write(out.resolve(key),
                            sha256(b).getBytes(StandardCharsets.UTF_8));
                } else {
                    Files.write(out.resolve(key), b);
                }
            }
        }
        System.out.println("fixtures written to " + out);
    }

    private static String sha256(byte[] b) throws Exception {
        java.security.MessageDigest md =
                java.security.MessageDigest.getInstance("SHA-256");
        byte[] h = md.digest(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : h) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
EOF

echo "compiling harness (pinned JDK) against aar + app classes..."
"$JAVA/bin/javac" -encoding UTF-8 \
    -cp "$WORK/classes.jar:$APPCLASSES:$BCJAR:$ANDROIDJAR" -d "$WORK/classes" \
    "$WORK/src/com/sentaroh/tools/GenLogWriterFixtures.java"

echo "generating fixtures (aar is the writer of record)..."
"$JAVA/bin/java" -Dfile.encoding=UTF-8 \
    -cp "$WORK/classes:$WORK/classes.jar:$APPCLASSES:$BCJAR:$ANDROIDJAR" \
    com.sentaroh.tools.GenLogWriterFixtures "$PWD/$OUTDIR"

echo
sha256sum "$OUTDIR"/* | tee "$WORK/fixture-sha.txt"
rm -rf "$OUTDIR/work"
echo "FIXTURES OK: $OUTDIR"
