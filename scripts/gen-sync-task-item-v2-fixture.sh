#!/usr/bin/env bash
# gen-sync-task-item-v2-fixture.sh — phase34b v2 serial fixture
# generator (provenance guard for the phase34-review SF3 finding).
#
# Regenerates
# SMBSync2/src/test/resources/fixtures/sync-task-item-v2-conflict-policy.ser
# — the 105-field SyncTaskItem stream carrying syncOptionConflictPolicy
# (KB). The committed fixture was written by the PRE-34B-MERGE class
# (104-field v1 + the new field, svUID 1L unchanged); the oracle
# SyncTaskItemFixtureTest.conflictPolicy_roundTripsThroughV2Fixture
# pins byte-identity of re-serialisation against the committed bytes, so
# the "written by the 34b-era class" claim stays reproducible from
# IN-REPO material — not just from the 34b commit body (house
# precedent: gen-encryptutil-v9-fixtures.sh, gen-logwriter-fixtures.sh,
# gen-zip4j-fixtures.sh).
#
# Method: embedded Java harness (GenV2Fixture.java below) compiled
# against the app's classes + run on the pinned JDK. The population
# mirrors the v1 fixture exactly (synthetic credentials — "u"/"p"/"zp",
# host 192.168.1.50, share "share") so the byte delta vs v1 IS the new
# field.
#
# Byte-determinism: Java serialisation of the same field values is
# deterministic (no timestamps inside the stream) — a regenerated file
# must be BIT-IDENTICAL to the committed one; the generator FAILS if
# not (that would mean the class's serial form drifted, which is
# exactly what the svUID/serial-form oracles guard).
#
# Usage: . scripts/env.sh && bash scripts/gen-sync-task-item-v2-fixture.sh [--check]
#   --check  : regenerate to a temp file and assert byte-identity with
#              the committed fixture, never overwrite (CI-safe).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
FIXTURE="$ROOT/SMBSync2/src/test/resources/fixtures/sync-task-item-v2-conflict-policy.ser"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

cat > "$WORK/GenV2Fixture.java" <<'EOF'
import com.sentaroh.android.SMBSync2.SyncTaskItem;
import java.io.*;

public class GenV2Fixture {
    public static void main(String[] args) throws Exception {
        // Mirror the v1 fixture's population so the byte delta vs v1
        // is EXACTLY the new field — policy set to KB (non-default, so
        // the value byte witnesses the wire).
        SyncTaskItem sti = new SyncTaskItem("photo", true, true);
        sti.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_SYNC);
        sti.setSyncTaskGroup("family");
        sti.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SMB);
        sti.setMasterDirectoryName("/pic");
        sti.setMasterSmbAddr("192.168.1.50");
        sti.setMasterSmbShareName("share");
        sti.setMasterSmbUserName("u");
        sti.setMasterSmbPassword("p");
        sti.setMasterSmbDomain("dom");
        sti.setMasterSmbPort("1445");
        sti.setMasterRemovableStorageID("ABCD-1234");
        sti.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_ZIP);
        sti.setTargetDirectoryName("//nas/photo");
        sti.setTargetZipOutputFileName("backup.zip");
        sti.setTargetZipCompressionLevel(SyncTaskItem.ZIP_OPTION_COMP_LEVEL_MAXIMUM);
        sti.setTargetZipCompressionMethod(SyncTaskItem.ZIP_OPTION_COMP_METHOD_STORE);
        sti.setTargetZipEncryptMethod(SyncTaskItem.ZIP_OPTION_ENCRYPT_AES256);
        sti.setTargetZipPassword("zp");
        sti.setTargetZipUseExternalSdcard(true);
        sti.setSyncTaskRunning(true);
        sti.setSyncOptionRetryCount("5");
        sti.setSyncOptionDifferentFileAllowableTime(10);
        sti.setSyncOptionWifiStatusOption(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_OFF);
        sti.setArchiveRenameFileTemplate("IMG_%DATE%");
        sti.setArchiveRetentionPeriod(2);
        sti.setSyncOptionOffsetOfDst(90);
        sti.setSyncTaskPosition(7);
        sti.setLastSyncTime("2026/12/03 09:08:07");
        sti.setLastSyncResult(SyncTaskItem.SYNC_STATUS_WARNING);
        sti.getFileFilter().add("*.jpg");
        sti.getFileFilter().add("*.mp4");
        sti.getDirFilter().add("2019");
        sti.getSyncOptionWifiConnectedAccessPointWhiteList().add("ap");
        sti.getSyncOptionWifiConnectedAddressWhiteList().add("192.168.1.0/24");
        sti.setSyncOptionConflictPolicy(SyncTaskItem.SYNC_OPTION_CONFLICT_POLICY_KEEP_BOTH);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(bos);
        oos.writeObject(sti);
        oos.flush();
        oos.close();
        try (FileOutputStream fos = new FileOutputStream(args[0])) {
            fos.write(bos.toByteArray());
        }
        System.out.println("v2 fixture written: " + bos.size() + " bytes");
    }
}
EOF

# Locate the compiled app classes (build/ or intermediates) — the
# harness links against the CURRENT tree's SyncTaskItem; the
# byte-identity assertion is what proves the class still matches the
# 34b-era serial form. SyncTaskItem is Kotlin (phase16), so BOTH the
# kotlin-classes dir (the class itself) and the pinned kotlin-stdlib
# jar (kotlin/jvm/internal/Intrinsics — invoked by every constructor)
# are REQUIRED on the compile AND run classpaths: neither app output
# dir ships the stdlib runtime.
CLASSES="$ROOT/SMBSync2/build/intermediates/javac/debug/compileDebugJavaWithJavac/classes"
KOTLIN_CLASSES="$ROOT/SMBSync2/build/tmp/kotlin-classes/debug"
STDLIB_GLOB="$HOME/.gradle/caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib/2.3.20/*/kotlin-stdlib-2.3.20.jar"
STDLIB="$(ls $STDLIB_GLOB 2>/dev/null | head -1)"
if [ -z "$STDLIB" ]; then
    echo "gen-sync-task-item-v2-fixture: pinned kotlin-stdlib 2.3.20 jar not found in the Gradle cache — resolve the dependency once (assembleDebug) and retry" >&2
    exit 2
fi
# Sibling idiom (gen-encryptutil-v9-fixtures.sh): pin the JDK
# explicitly instead of trusting the caller's PATH.
JAVA="${SMBSYNC_JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")}"
CP=""
for d in "$CLASSES" "$KOTLIN_CLASSES"; do
    [ -d "$d" ] && CP="$CP:$d"
done
if [ -z "$CP" ]; then
    echo "gen-sync-task-item-v2-fixture: no compiled classes found — run an app build first" >&2
    exit 2
fi

"$JAVA/bin/javac" -cp "${CP#:}:$STDLIB" -d "$WORK" "$WORK/GenV2Fixture.java"
"$JAVA/bin/java"  -cp "${CP#:}:$STDLIB:$WORK" GenV2Fixture "$WORK/regen.ser"

if [ "${1:-}" = "--check" ]; then
    if cmp -s "$WORK/regen.ser" "$FIXTURE"; then
        echo "gen-sync-task-item-v2-fixture: CHECK PASS (byte-identical to committed fixture)"
    else
        echo "gen-sync-task-item-v2-fixture: CHECK FAIL — regenerated bytes differ from the committed fixture (serial form drift!)" >&2
        exit 1
    fi
else
    if cmp -s "$WORK/regen.ser" "$FIXTURE"; then
        echo "gen-sync-task-item-v2-fixture: regenerated bytes identical to the committed fixture (nothing to do)"
    else
        cp "$WORK/regen.ser" "$FIXTURE"
        echo "gen-sync-task-item-v2-fixture: REGENERATED $FIXTURE (bytes differed — review before committing)"
    fi
fi
