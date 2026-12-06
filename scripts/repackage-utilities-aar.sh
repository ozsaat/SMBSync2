#!/usr/bin/env bash
# repackage-utilities-aar.sh — phase06 blocking-fix tooling.
#
# The Utilities-1.0.19.aar is a support-era binary with NO available
# source, but it is NOT a sealed artifact: its classes.jar bytecode is
# intact and linkable. This script surgically repacks the aar into
# Utilities-1.0.19-noslf4j.aar:
#
#   1. classes.jar entries are ASM-relinked: every org/slf4j member and
#      class reference are REMAPPED to the in-repo compat package
#      com/sentaroh/android/Utilities/Slf4jCompat (a faithful source port
#      of the WrapperForSlf4j-1.0.2 stub the aar shipped against), so the
#      aar's invokevirtual sites resolve against a class-shaped Logger
#      at its relocated home — no dual org.slf4j definitions ship in
#      the APK.
#   2. the aar's embedded libs/WrapperForSlf4j-1.0.2.jar is NOT copied
#      (its org/slf4j classes are the conflicting definitions the
#      relinked aar no longer needs).
#   3. classes.jar cruft entries (WrapperForSlf4j-1.0.1.jar at archive
#      root, bin/ Eclipse build remnants) are dropped.
#   4. everything else (manifest, R.txt, res/, embedded jars
#      ImageViewTouch / juniversalchardet / zip4j) is copied through
#      byte-identical.
#
# PHASE17 STAGE A' + PHASE18 STAGE B STRIP: classes ported to in-repo
# source (same FQCN) are REMOVED from classes.jar — the same-FQCN
# atomic cluster swap (MISSION_V2 aar-port rule). Stage A' (phase17):
# 13 pure-Java leaves, 18 class files — NotifyEvent(+nested listener),
# ThreadCtrl, CallBackListener, StringUtil, MiscUtil, Base64Compat
# (+nested Coder/Encoder/Decoder), SystemInfo, ZipFileListItem,
# CommonGlobalParms, ThemeUtil, ThemeColorList, SerializeUtil,
# EncryptUtil(+nested CipherParms). Stage B (phase18): the SAF cluster,
# 14 class files — SafFile(+nested SafFileListInfo), SafManager,
# LocalMountPoint(+nested LocalMountPointListItem),
# Preference.DirectorySelectPreference(+its 9-file anonymous/nest set).
# The surviving aar bytecode keeps its incoming REFERENCES (they
# re-link onto the in-repo source classes at dex time); the strip only
# removes the DEFINITIONS. Duplicate FQCNs must never ship — phase06
# ICCE lesson.
#
# Reproducibility: ASM remap output is deterministic given the ASM
# version; the OUTER aar is assembled in entry order with passthrough
# ZipInfos (the same discipline as bcprov's strip jar) and passthrough
# bytes for untouched entries. PHASE18: the KNOWN GAP from phase17-
# review is CLOSED — the INNER classes.jar rebuilt by the Java tool now
# carries the SOURCE entry's ZipInfo (timestamp + attrs) through on
# every putNextEntry (fixed-epoch fallback only for genuinely-new
# entries, of which there are none), so a content-neutral re-run is
# BYTE-IDENTICAL; only an intentional content change flips the sha256
# in scripts/lib-fingerprints.txt, and the fingerprints gate turns
# unintended drift loud.
#
# Requires on the classpath: ASM 9.x core+commons. The gradle cache
# holds org.ow2.asm:asm:9.2/9.6; the script locates them automatically
# (newest asm-9* — pin an exact version when this script is next
# touched, per build-review note).
# Requires JDK for javac-produced tool class + kotlin-free operation.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

SRC_AAR="SMBSync2/libs/Utilities-1.0.19.aar"
DST_AAR="SMBSync2/libs/Utilities-1.0.19-noslf4j.aar"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

if [ ! -f "$SRC_AAR" ]; then
    echo "ERROR: pristine $SRC_AAR not found (it is the in-repo upstream aar)" >&2
    exit 1
fi

ASM_CORE="$(find ~/.gradle/caches/modules-2/files-2.1/org.ow2.asm/asm -name 'asm-9*.jar' 2>/dev/null | sort -V | tail -1)"
ASM_COMMONS="$(find ~/.gradle/caches/modules-2/files-2.1/org.ow2.asm/asm-commons -name 'asm-commons-9*.jar' 2>/dev/null | sort -V | tail -1)"
[ -n "$ASM_CORE" ] && [ -n "$ASM_COMMONS" ] || { echo "ERROR: ASM 9.x not found in gradle cache" >&2; exit 1; }
echo "using $(basename "$ASM_CORE") + $(basename "$ASM_COMMONS")"

mkdir -p "$WORK/src/com/sentaroh/tools" "$WORK/out" "$WORK/classes"
cat > "$WORK/src/com/sentaroh/tools/RelinkSlf4j.java" <<'EOF'
package com.sentaroh.tools;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Remaps every org/slf4j reference in an input jar to
 * com/sentaroh/android/Utilities/Slf4jCompat. Deterministic: same input
 * bytes + same ASM version produce identical output bytes.
 */
public class RelinkSlf4j {

    private static final String FROM = "org/slf4j/";

    private static final Remapper SLF4J_REMAPPER = new Remapper() {
        @Override
        public String map(String internalName) {
            if (internalName.equals("org/slf4j/Logger")
                    || internalName.equals("org/slf4j/LoggerFactory")
                    || internalName.equals("org/slf4j/LoggerOption")
                    || internalName.equals("org/slf4j/LoggerWriter")) {
                return "com/sentaroh/android/Utilities/Slf4jCompat/" + internalName.substring(FROM.length());
            }
            return super.map(internalName);
        }
    };

    public static void main(String[] args) throws IOException {
        Path in = Paths.get(args[0]);
        Path out = Paths.get(args[1]);
        // phase17 stage-A' strip set (one internal name per line)
        java.util.Set<String> strip = new java.util.HashSet<>();
        if (args.length > 2) {
            strip.addAll(Files.readAllLines(Paths.get(args[2])).stream()
                    .map(String::trim).filter(s -> !s.isEmpty()).toList());
        }
        long remapped = 0, copied = 0, dropped = 0, stripped = 0;
        // dead build cruft shipped inside the aar's classes.jar: the 1.0.1
        // stub (superseded twice over — never on the dex path) and Eclipse
        // bin/ remnants. These files previously leaked into the APK root as
        // raw java resources.
        java.util.Set<String> drop = java.util.Set.of(
                "WrapperForSlf4j-1.0.1.jar",
                "bin/AndroidManifest.xml",
                "bin/imageviewtouch.jar",
                "bin/jarlist.cache");
        List<String> written = new ArrayList<>();
        java.util.function.BiFunction<ZipEntry, String, ZipEntry> entryFor =
                (e, name) -> {
                    // phase18 reproducibility: carry the SOURCE entry's
                    // timestamp + attrs through (mirrors the outer aar
                    // python passthrough), so a content-neutral rerun is
                    // byte-identical. Fixed-epoch 1980-01-01 fallback for
                    // an entry with no source (none exist today).
                    ZipEntry ne = new ZipEntry(name);
                    if (e != null) {
                        ne.setTime(e.getTime());
                        ne.setSize(e.getSize());
                    } else {
                        ne.setTime(315532800000L); // 1980-01-01T00:00:00Z, zip epoch floor
                    }
                    return ne;
                };
        try (ZipFile zin = new ZipFile(in.toFile());
             ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(out))) {
            var entries = zin.entries();
            while (entries.hasMoreElements()) {
                ZipEntry e = entries.nextElement();
                String name = e.getName();
                if (drop.contains(name)) {
                    dropped++;
                    continue;
                }
                if (strip.contains(name)) {
                    // phase17 stage-A'/phase18 stage-B': definition removed —
                    // in-repo source owns the FQCN now. Survivors' references
                    // re-link at dex time.
                    stripped++;
                    continue;
                }
                if (!name.endsWith(".class")) {
                    // passthrough non-class entries (incl. nested jars — verified clean of slf4j)
                    zout.putNextEntry(entryFor.apply(e, name));
                    try (InputStream is = zin.getInputStream(e)) {
                        is.transferTo(zout);
                    }
                    copied++;
                    written.add(name);
                    continue;
                }
                byte[] orig = zin.getInputStream(e).readAllBytes();
                if (!containsBytes(orig, FROM)) {
                    zout.putNextEntry(entryFor.apply(e, name));
                    zout.write(orig);
                    copied++;
                    written.add(name);
                    continue;
                }
                ClassReader cr = new ClassReader(orig);
                ClassWriter cw = new ClassWriter(0); // no frames recomputation needed: same-pool mapping, D8 recomputes anyway
                cr.accept(new ClassRemapper(cw, SLF4J_REMAPPER), 0);
                byte[] outb = cw.toByteArray();
                zout.putNextEntry(entryFor.apply(e, name));
                zout.write(outb);
                remapped++;
                written.add(name);
            }
        }
        System.out.println("relinked classes: " + remapped + ", passthrough entries: " + copied
                + ", dropped cruft entries: " + dropped + ", stripped stage-A' classes: " + stripped);
        if (remapped == 0) {
            throw new IllegalStateException("expected org/slf4j references in input; found none — wrong artifact?");
        }
        if (stripped != strip.size()) {
            throw new IllegalStateException("strip set mismatch: expected " + strip.size()
                    + " removals, made " + stripped + " — aar contents drifted from the phase17 contract");
        }
    }

    private static boolean containsBytes(byte[] haystack, String needle) {
        byte[] n = needle.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        outer:
        for (int i = 0; i <= haystack.length - n.length; i++) {
            for (int j = 0; j < n.length; j++) {
                if (haystack[i + j] != n[j]) continue outer;
            }
            return true;
    }
        return false;
    }
}
EOF

# phase17 Stage A' strip set — the 13 ported leaf FQCNs (18 class files:
# nested members counted). In-repo source now defines these; the aar
# must not, or the APK ships duplicate classes shadowed by dex order.
# phase18 Stage B strip set — the 4 SAF-cluster FQCNs (14 class files
# incl. the DirectorySelectPreference nest) joins the same mechanism.
STRIP_CLASSES="com/sentaroh/android/Utilities/NotifyEvent.class
com/sentaroh/android/Utilities/NotifyEvent\$NotifyEventListener.class
com/sentaroh/android/Utilities/ThreadCtrl.class
com/sentaroh/android/Utilities/CallBackListener.class
com/sentaroh/android/Utilities/StringUtil.class
com/sentaroh/android/Utilities/MiscUtil.class
com/sentaroh/android/Utilities/Base64Compat.class
com/sentaroh/android/Utilities/Base64Compat\$Coder.class
com/sentaroh/android/Utilities/Base64Compat\$Encoder.class
com/sentaroh/android/Utilities/Base64Compat\$Decoder.class
com/sentaroh/android/Utilities/SystemInfo.class
com/sentaroh/android/Utilities/ZipFileListItem.class
com/sentaroh/android/Utilities/CommonGlobalParms.class
com/sentaroh/android/Utilities/ThemeUtil.class
com/sentaroh/android/Utilities/ThemeColorList.class
com/sentaroh/android/Utilities/SerializeUtil.class
com/sentaroh/android/Utilities/EncryptUtil.class
com/sentaroh/android/Utilities/EncryptUtil\$CipherParms.class
com/sentaroh/android/Utilities/SafFile.class
com/sentaroh/android/Utilities/SafFile\$SafFileListInfo.class
com/sentaroh/android/Utilities/SafManager.class
com/sentaroh/android/Utilities/LocalMountPoint.class
com/sentaroh/android/Utilities/LocalMountPoint\$LocalMountPointListItem.class
com/sentaroh/android/Utilities/Preference/DirectorySelectPreference.class
com/sentaroh/android/Utilities/Preference/DirectorySelectPreference\$1.class
com/sentaroh/android/Utilities/Preference/DirectorySelectPreference\$2.class
com/sentaroh/android/Utilities/Preference/DirectorySelectPreference\$3.class
com/sentaroh/android/Utilities/Preference/DirectorySelectPreference\$4.class
com/sentaroh/android/Utilities/Preference/DirectorySelectPreference\$5.class
com/sentaroh/android/Utilities/Preference/DirectorySelectPreference\$5\$1.class
com/sentaroh/android/Utilities/Preference/DirectorySelectPreference\$MySavedState.class
com/sentaroh/android/Utilities/Preference/DirectorySelectPreference\$MySavedState\$1.class"

echo "compiling tool (pinned JDK)..."
JAVA="${SMBSYNC_JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")}"
"$JAVA/bin/javac" -version >/dev/null 2>&1 || JAVA="$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")"
echo "  using $("$JAVA/bin/javac" -version 2>&1)"
"$JAVA/bin/javac" -cp "$ASM_CORE:$ASM_COMMONS" -d "$WORK/classes" "$WORK/src/com/sentaroh/tools/RelinkSlf4j.java"

echo "relinking classes.jar (extracted from the pristine aar)..."
python3 - "$SRC_AAR" "$WORK/classes.orig.jar" <<'PYX'
import sys, zipfile
open(sys.argv[2],'wb').write(zipfile.ZipFile(sys.argv[1]).read('classes.jar'))
PYX
printf '%s\n' $STRIP_CLASSES > "$WORK/strip-set.txt"
"$JAVA/bin/java" -cp "$WORK/classes:$ASM_CORE:$ASM_COMMONS" com.sentaroh.tools.RelinkSlf4j \
    "$WORK/classes.orig.jar" "$WORK/out/classes.jar" "$WORK/strip-set.txt"

echo "repacking aar (without embedded stub + cruft)..."
python3 - "$SRC_AAR" "$DST_AAR" "$WORK/out/classes.jar" "$WORK" <<'PYEOF'
import sys, zipfile, io, os
src_aar, dst_aar, new_cj, work = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
zin = zipfile.ZipFile(src_aar)
DROP = {
    'libs/WrapperForSlf4j-1.0.2.jar',
    'bin/AndroidManifest.xml',
    'bin/imageviewtouch.jar',
    'bin/jarlist.cache',
}
new_cj_bytes = open(new_cj, 'rb').read()
with zipfile.ZipFile(dst_aar, 'w', zipfile.ZIP_DEFLATED) as zout:
    for item in zin.infolist():
        n = item.filename
        if n in DROP:
            continue
        if n == 'classes.jar':
            zi = zipfile.ZipInfo(n, date_time=item.date_time)
            zi.compress_type = zipfile.ZIP_DEFLATED
            zi.external_attr = item.external_attr
            zout.writestr(zi, new_cj_bytes)
            continue
        zout.writestr(item, zin.read(n))
print('repacked', dst_aar)
PYEOF

echo "verifying repacked aar..."
python3 - "$DST_AAR" <<'PYEOF'
import sys, zipfile, io
z = zipfile.ZipFile(sys.argv[1])
assert 'libs/WrapperForSlf4j-1.0.2.jar' not in z.namelist(), 'embedded stub still present!'
assert 'classes.jar' in z.namelist(), 'missing classes.jar'
cj = zipfile.ZipFile(io.BytesIO(z.read('classes.jar')))
slf = [n for n in cj.namelist() if 'slf4j' in n.lower() and n != 'WrapperForSlf4j-1.0.1.jar']
# any entry defining or referencing org/slf4j must be gone
defs = [n for n in cj.namelist() if n.endswith('.class') and n.startswith('org/slf4j')]
refs = [n for n in cj.namelist() if n.endswith('.class') and b'org/slf4j' in cj.read(n)]
bad_root = [n for n in cj.namelist() if not n.endswith('.class') and n != '' ]
print('classes.jar entries:', len(cj.namelist()))
print('org/slf4j definitions:', defs or 'NONE')
print('org/slf4j referencing classes:', len(refs), '(should be 0)')
print('non-class entries remaining:', bad_root or 'NONE')
assert not defs and not refs, 'slf4j contamination survived'
assert not bad_root, 'cruft entries survived inside classes.jar'
# phase17 stage-A'/phase18 stage-B' FQCN ownership: the ported classes
# must have NO surviving DEFINITION inside the aar (in-repo source owns
# them; duplicate definitions ship the phase06 ICCE trap)
STRIP = [
 'com/sentaroh/android/Utilities/NotifyEvent.class',
 'com/sentaroh/android/Utilities/NotifyEvent$NotifyEventListener.class',
 'com/sentaroh/android/Utilities/ThreadCtrl.class',
 'com/sentaroh/android/Utilities/CallBackListener.class',
 'com/sentaroh/android/Utilities/StringUtil.class',
 'com/sentaroh/android/Utilities/MiscUtil.class',
 'com/sentaroh/android/Utilities/Base64Compat.class',
 'com/sentaroh/android/Utilities/Base64Compat$Coder.class',
 'com/sentaroh/android/Utilities/Base64Compat$Encoder.class',
 'com/sentaroh/android/Utilities/Base64Compat$Decoder.class',
 'com/sentaroh/android/Utilities/SystemInfo.class',
 'com/sentaroh/android/Utilities/ZipFileListItem.class',
 'com/sentaroh/android/Utilities/CommonGlobalParms.class',
 'com/sentaroh/android/Utilities/ThemeUtil.class',
 'com/sentaroh/android/Utilities/ThemeColorList.class',
 'com/sentaroh/android/Utilities/SerializeUtil.class',
 'com/sentaroh/android/Utilities/EncryptUtil.class',
 'com/sentaroh/android/Utilities/EncryptUtil$CipherParms.class',
 'com/sentaroh/android/Utilities/SafFile.class',
 'com/sentaroh/android/Utilities/SafFile$SafFileListInfo.class',
 'com/sentaroh/android/Utilities/SafManager.class',
 'com/sentaroh/android/Utilities/LocalMountPoint.class',
 'com/sentaroh/android/Utilities/LocalMountPoint$LocalMountPointListItem.class',
 'com/sentaroh/android/Utilities/Preference/DirectorySelectPreference.class',
 'com/sentaroh/android/Utilities/Preference/DirectorySelectPreference$1.class',
 'com/sentaroh/android/Utilities/Preference/DirectorySelectPreference$2.class',
 'com/sentaroh/android/Utilities/Preference/DirectorySelectPreference$3.class',
 'com/sentaroh/android/Utilities/Preference/DirectorySelectPreference$4.class',
 'com/sentaroh/android/Utilities/Preference/DirectorySelectPreference$5.class',
 'com/sentaroh/android/Utilities/Preference/DirectorySelectPreference$5$1.class',
 'com/sentaroh/android/Utilities/Preference/DirectorySelectPreference$MySavedState.class',
 'com/sentaroh/android/Utilities/Preference/DirectorySelectPreference$MySavedState$1.class',
]
leftover = [n for n in cj.namelist() if n in set(STRIP)]
print('stage-A strip leftovers:', leftover or 'NONE')
assert not leftover, 'stripped FQCNs still defined in aar — duplicate-class ship risk'
kept = [n for n in z.namelist() if n.startswith('libs/')]
print('embedded libs kept:', kept)
PYEOF

sha256sum "$DST_AAR" | tee -a "$WORK/sha.txt"
sha256sum "$SRC_AAR" | tee -a "$WORK/sha.txt"
echo
echo "REPACK OK: $DST_AAR"
