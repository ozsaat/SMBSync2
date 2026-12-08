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
#   4. everything else (manifest, R.txt, res/) is copied through
#      byte-identical. PHASE23 Stage G: the embedded libs/ jars
#      (zip4j / juniversalchardet / ImageViewTouch) are DROPPED, not
#      copied — the zip engine moved to Maven pins and the dead image
#      viewer lost its only consumer at phase22.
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
# Stage D (phase20): the Dialog cluster, 81 class files. Stage E
# (phase21): the LogUtil cluster, 47 class files — CommonLogConstants,
# CommonLogFileListItem, CommonLogUtil(+comparator), CommonLogWriter
# (+thread+comparator), CommonLogFileListAdapter(+listener+ViewHolder),
# CommonLogFileListDialogFragment(+33 anonymous, 2 nested-listener
# pairs, SaveViewContents). Stage G (phase23): the zip cluster —
# ZipUtil(+nest), BufferedZipFile(+nest) ported; BufferedZipFile2(+nest)
# dead-stripped; the embedded zip4j/juniversalchardet/ImageViewTouch
# jars dropped from the aar's libs/ (their Maven successors live in
# the module's build.gradle).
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
# carries the SOURCE entry timestamp + size through on
# every putNextEntry (fixed-epoch fallback only for genuinely-new
# entries, of which there are none), so a content-neutral re-run is
# BYTE-IDENTICAL; only an intentional content change flips the sha256
# in scripts/lib-fingerprints.txt, and the fingerprints gate turns
# unintended drift loud.
#
# Requires on the classpath: ASM core+commons. PHASE18 REVIEW PIN:
# ASM 9.6 exactly (the version that manufactured the committed aar —
# a different ASM can emit different remapped bytes for the 21 remapped
# entries and silently flip the sha; the fingerprints gate catches it
# loudly, the pin prevents the churn). The script verifies BOTH jar
# sha256s against the pinned digests and refuses to run on drift.
# Requires JDK 16+ for the embedded tool (Stream.toList/Set.of/var).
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

# phase18-review: pinned ASM (was "newest asm-9*", unpinned)
ASM_PIN_VERSION="9.6"
ASM_CORE_SHA256="3c6fac2424db3d4a853b669f4e3d1d9c3c552235e19a319673f887083c2303a1"
ASM_COMMONS_SHA256="7aefd0d5c0901701c69f7513feda765fb6be33af2ce7aa17c5781fc87657c511"
ASM_CORE="$(find ~/.gradle/caches/modules-2/files-2.1/org.ow2.asm/asm/${ASM_PIN_VERSION} -name "asm-${ASM_PIN_VERSION}.jar" 2>/dev/null | sort -V | tail -1)"
ASM_COMMONS="$(find ~/.gradle/caches/modules-2/files-2.1/org.ow2.asm/asm-commons/${ASM_PIN_VERSION} -name "asm-commons-${ASM_PIN_VERSION}.jar" 2>/dev/null | sort -V | tail -1)"
[ -n "$ASM_CORE" ] && [ -n "$ASM_COMMONS" ] || { echo "ERROR: pinned ASM ${ASM_PIN_VERSION} not found in gradle cache" >&2; exit 1; }
core_actual="$(sha256sum "$ASM_CORE" | cut -d' ' -f1)"
commons_actual="$(sha256sum "$ASM_COMMONS" | cut -d' ' -f1)"
[ "$core_actual" == "$ASM_CORE_SHA256" ] || { echo "ERROR: asm-${ASM_PIN_VERSION} sha256 mismatch (got $core_actual)" >&2; exit 1; }
[ "$commons_actual" == "$ASM_COMMONS_SHA256" ] || { echo "ERROR: asm-commons-${ASM_PIN_VERSION} sha256 mismatch (got $commons_actual)" >&2; exit 1; }
echo "using pinned $(basename "$ASM_CORE") + $(basename "$ASM_COMMONS") (sha256-verified)"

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
        // stage-A'+B strip set (one internal name per line; written to
        // strip-set.txt and consumed by BOTH the relink tool and the
        // python verifier — single-sourced)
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
                    // timestamp + size through (mirrors the outer aar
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
                + ", dropped cruft entries: " + dropped + ", stripped stage-A'+B classes: " + stripped);
        // phase23: with the zip cluster in the strip set, the ONLY
        // slf4j-referencing classes the aar ever carried are all
        // stripped — the survivor set (BuildConfig + the android.preference
        // cluster) references no slf4j. The relink pass then legitimately
        // remaps zero classes; the remap>=1 guard would false-fail. The
        // pass-through assertion below (references must be ZERO in the
        // OUTPUT) is the real invariant; the verifier asserts it too.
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
# phase20 Stage D strip set — the 9 dialog-cluster FQCNs (81 class
# files incl. anonymous/nest members) joins the same mechanism.
# phase21 Stage E strip set — the 6 log-cluster FQCNs (47 class files
# incl. the dialog's 33 anonymous + 2 nested-listener pairs) joins the
# same mechanism. phase22 Stage F strip set — the widget + stray
# cluster joins too: 33 PORTED defs (Widget live nine: CustomSpinnerAdapter,
# CustomTextView(+Filter), CustomViewPager(+$1+MyScroller),
# CustomViewPagerAdapter, NonWordwrapButton, NonWordwrapTextView;
# TreeFilelist seven; ContextButton three; ContextMenu nine; strays
# five: NsdSmbNameResolution(+$1+$1$1), ShellCommandUtil,
# ContentProviderUtil) + 8 DEAD defs stripped-without-port
# (OverScrollEffectViewPager nest x5, CustomTabContentView,
# ExtendImageViewTouch(+$1) — zero-reference corpses, census
# .opencode/plans/v2/notes/phase22-census.md).
# phase23 Stage G strip set — the zip cluster: 9 PORTED defs
# (ZipUtil(+$1..$4+$DirectoryListItem), BufferedZipFile(+$1+
# $BzfFileHeaderItem) — in-repo source on the zip4j 2.11.6 engine)
# + 3 DEAD defs stripped-without-port (BufferedZipFile2(+$1+
# $BzfFileHeaderItem) — zero-reference corpse, never referenced by app
# code in any commit, census .opencode/plans/v2/notes/phase23-census.md)
# + the embedded libs/ jars DROP (zip4j-1.3.2-mod-01.jar,
# juniversalchardet-1.0.3.jar — replaced by Maven pins in the same
# atomic commit; ImageViewTouch-1.0.1-Mod.jar — dead since phase22's
# ExtendImageViewTouch strip, no successor).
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
com/sentaroh/android/Utilities/Preference/DirectorySelectPreference\$MySavedState\$1.class
com/sentaroh/android/Utilities/Dialog/CommonDialog.class
com/sentaroh/android/Utilities/Dialog/CommonDialog\$1.class
com/sentaroh/android/Utilities/Dialog/CommonDialog\$2.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$1.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$2.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$3.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$4.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$5.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$6.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$7.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$7\$1.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$8.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$9.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$9\$1.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$10.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$10\$1.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$11.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$11\$1.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$12.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$12\$1.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$13.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$14.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$15.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$15\$1.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$15\$1\$1.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$16.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$17.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$17\$1.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$18.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$19.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$19\$1.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$20.class
com/sentaroh/android/Utilities/Dialog/CommonFileSelector\$SavedViewContentsValue.class
com/sentaroh/android/Utilities/Dialog/DialogBackKeyListener.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$1.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$2.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$3.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$4.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$5.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$6.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$7.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$8.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$9.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$10.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$10\$1.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$11.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$12.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$13.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$14.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$14\$1.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$14\$1\$1.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$15.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$16.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$16\$1.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$17.class
com/sentaroh/android/Utilities/Dialog/FileSelectDialogFragment\$SavedViewContentsValue.class
com/sentaroh/android/Utilities/Dialog/MessageDialogAppFragment.class
com/sentaroh/android/Utilities/Dialog/MessageDialogAppFragment\$1.class
com/sentaroh/android/Utilities/Dialog/MessageDialogAppFragment\$2.class
com/sentaroh/android/Utilities/Dialog/MessageDialogAppFragment\$3.class
com/sentaroh/android/Utilities/Dialog/MessageDialogFragment.class
com/sentaroh/android/Utilities/Dialog/MessageDialogFragment\$1.class
com/sentaroh/android/Utilities/Dialog/MessageDialogFragment\$2.class
com/sentaroh/android/Utilities/Dialog/MessageDialogFragment\$3.class
com/sentaroh/android/Utilities/Dialog/PasswordInputDialogFragment.class
com/sentaroh/android/Utilities/Dialog/PasswordInputDialogFragment\$1.class
com/sentaroh/android/Utilities/Dialog/PasswordInputDialogFragment\$2.class
com/sentaroh/android/Utilities/Dialog/PasswordInputDialogFragment\$3.class
com/sentaroh/android/Utilities/Dialog/PasswordInputDialogFragment\$4.class
com/sentaroh/android/Utilities/Dialog/PasswordInputDialogFragment\$5.class
com/sentaroh/android/Utilities/Dialog/ProgressBarDialogFragment.class
com/sentaroh/android/Utilities/Dialog/ProgressBarDialogFragment\$1.class
com/sentaroh/android/Utilities/Dialog/ProgressBarDialogFragment\$2.class
com/sentaroh/android/Utilities/Dialog/ProgressBarDialogFragment\$3.class
com/sentaroh/android/Utilities/Dialog/ProgressBarDialogFragment\$4.class
com/sentaroh/android/Utilities/Dialog/ProgressSpinDialogFragment.class
com/sentaroh/android/Utilities/Dialog/ProgressSpinDialogFragment\$1.class
com/sentaroh/android/Utilities/Dialog/ProgressSpinDialogFragment\$2.class
com/sentaroh/android/Utilities/Dialog/ProgressSpinDialogFragment\$3.class
com/sentaroh/android/Utilities/LogUtil/CommonLogConstants.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListItem.class
com/sentaroh/android/Utilities/LogUtil/CommonLogUtil.class
com/sentaroh/android/Utilities/LogUtil/CommonLogUtil\$1.class
com/sentaroh/android/Utilities/LogUtil/CommonLogWriter.class
com/sentaroh/android/Utilities/LogUtil/CommonLogWriter\$1.class
com/sentaroh/android/Utilities/LogUtil/CommonLogWriter\$2.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListAdapter.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListAdapter\$1.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListAdapter\$ViewHolder.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$1.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$2.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$3.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$4.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$5.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$6.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$7.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$8.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$9.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$10.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$11.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$12.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$13.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$14.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$15.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$16.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$17.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$18.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$19.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$20.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$21.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$22.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$23.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$24.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$24\$1.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$25.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$26.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$27.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$28.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$29.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$30.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$31.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$31\$1.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$32.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$33.class
com/sentaroh/android/Utilities/LogUtil/CommonLogFileListDialogFragment\$SaveViewContents.class
com/sentaroh/android/Utilities/Widget/CustomSpinnerAdapter.class
com/sentaroh/android/Utilities/Widget/CustomTextView.class
com/sentaroh/android/Utilities/Widget/CustomTextViewFilter.class
com/sentaroh/android/Utilities/Widget/CustomViewPager.class
com/sentaroh/android/Utilities/Widget/CustomViewPager\$1.class
com/sentaroh/android/Utilities/Widget/CustomViewPager\$MyScroller.class
com/sentaroh/android/Utilities/Widget/CustomViewPagerAdapter.class
com/sentaroh/android/Utilities/Widget/NonWordwrapButton.class
com/sentaroh/android/Utilities/Widget/NonWordwrapTextView.class
com/sentaroh/android/Utilities/Widget/OverScrollEffectViewPager.class
com/sentaroh/android/Utilities/Widget/OverScrollEffectViewPager\$1.class
com/sentaroh/android/Utilities/Widget/OverScrollEffectViewPager\$MyOnPageChangeListener.class
com/sentaroh/android/Utilities/Widget/OverScrollEffectViewPager\$OverscrollEffect.class
com/sentaroh/android/Utilities/Widget/OverScrollEffectViewPager\$OverscrollEffect\$1.class
com/sentaroh/android/Utilities/Widget/CustomTabContentView.class
com/sentaroh/android/Utilities/Widget/ExtendImageViewTouch.class
com/sentaroh/android/Utilities/Widget/ExtendImageViewTouch\$1.class
com/sentaroh/android/Utilities/TreeFilelist/TreeFilelistItem.class
com/sentaroh/android/Utilities/TreeFilelist/TreeFilelistAdapter.class
com/sentaroh/android/Utilities/TreeFilelist/TreeFilelistAdapter\$1.class
com/sentaroh/android/Utilities/TreeFilelist/TreeFilelistAdapter\$2.class
com/sentaroh/android/Utilities/TreeFilelist/TreeFilelistAdapter\$3.class
com/sentaroh/android/Utilities/TreeFilelist/TreeFilelistAdapter\$4.class
com/sentaroh/android/Utilities/TreeFilelist/TreeFilelistAdapter\$ViewHolder.class
com/sentaroh/android/Utilities/ContextButton/ContextButtonUtil.class
com/sentaroh/android/Utilities/ContextButton/ContextButtonUtil\$1.class
com/sentaroh/android/Utilities/ContextButton/ContextButtonUtil\$2.class
com/sentaroh/android/Utilities/ContextMenu/CustomContextMenu.class
com/sentaroh/android/Utilities/ContextMenu/CustomContextMenuAdapter.class
com/sentaroh/android/Utilities/ContextMenu/CustomContextMenuAdapter\$ViewHolder.class
com/sentaroh/android/Utilities/ContextMenu/CustomContextMenuFragment.class
com/sentaroh/android/Utilities/ContextMenu/CustomContextMenuFragment\$1.class
com/sentaroh/android/Utilities/ContextMenu/CustomContextMenuFragment\$2.class
com/sentaroh/android/Utilities/ContextMenu/CustomContextMenuItem.class
com/sentaroh/android/Utilities/ContextMenu/CustomContextMenuItem\$CustomContextMenuOnClickListener.class
com/sentaroh/android/Utilities/ContextMenu/CustomContextMenuItem\$CustomContextMenuOnCleanupListener.class
com/sentaroh/android/Utilities/NsdSmbNameResolution.class
com/sentaroh/android/Utilities/NsdSmbNameResolution\$1.class
com/sentaroh/android/Utilities/NsdSmbNameResolution\$1\$1.class
com/sentaroh/android/Utilities/ShellCommandUtil.class
com/sentaroh/android/Utilities/ContentProviderUtil.class
com/sentaroh/android/Utilities/ZipUtil.class
com/sentaroh/android/Utilities/ZipUtil\$1.class
com/sentaroh/android/Utilities/ZipUtil\$2.class
com/sentaroh/android/Utilities/ZipUtil\$3.class
com/sentaroh/android/Utilities/ZipUtil\$4.class
com/sentaroh/android/Utilities/ZipUtil\$DirectoryListItem.class
com/sentaroh/android/Utilities/BufferedZipFile.class
com/sentaroh/android/Utilities/BufferedZipFile\$1.class
com/sentaroh/android/Utilities/BufferedZipFile\$BzfFileHeaderItem.class
com/sentaroh/android/Utilities/BufferedZipFile2.class
com/sentaroh/android/Utilities/BufferedZipFile2\$1.class
com/sentaroh/android/Utilities/BufferedZipFile2\$BzfFileHeaderItem.class"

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

echo "repacking aar (without embedded stub + cruft + retired zip/embedded jars)..."
python3 - "$SRC_AAR" "$DST_AAR" "$WORK/out/classes.jar" "$WORK" <<'PYEOF'
import sys, zipfile, io, os
src_aar, dst_aar, new_cj, work = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
zin = zipfile.ZipFile(src_aar)
DROP = {
    'libs/WrapperForSlf4j-1.0.2.jar',
    'bin/AndroidManifest.xml',
    'bin/imageviewtouch.jar',
    'bin/jarlist.cache',
    # phase23 Stage G: the embedded engine jars are retired in the same
    # atomic commit that swaps the app onto the Maven successors
    # (net.lingala.zip4j:zip4j:2.11.6 + com.github.albfernandez:
    # juniversalchardet:2.5.2). Keeping either would ship duplicate
    # FQCNs (net.lingala.zip4j.**, org.mozilla.universalchardet.**)
    # shadowed by dex order — the phase06 ICCE lesson.
    # ImageViewTouch-1.0.1-Mod.jar is dead: its only consumer
    # (ExtendImageViewTouch) was stripped at phase22.
    'libs/zip4j-1.3.2-mod-01.jar',
    'libs/juniversalchardet-1.0.3.jar',
    'libs/ImageViewTouch-1.0.1-Mod.jar',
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
# phase18 review: single-source the strip set — the verifier reads the
# SAME strip-set.txt the relink tool consumed (written from bash
# STRIP_CLASSES at repack time), eliminating the duplicated hand list
# (a one-sided phase-19 addition silently skipped verification).
python3 - "$DST_AAR" "$WORK/strip-set.txt" <<'PYEOF'
import sys, zipfile, io
z = zipfile.ZipFile(sys.argv[1])
strip = set(l.strip() for l in open(sys.argv[2]) if l.strip())
print('strip set entries:', len(strip))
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
# phase17 stage-A'/phase18 stage-B/phase20 stage-D/phase21
# stage-E FQCN ownership: the ported classes must have NO surviving
# DEFINITION inside the aar (in-repo source owns them; duplicate
# definitions ship the phase06 ICCE trap). The strip list is
# single-sourced from strip-set.txt above.
leftover = [n for n in cj.namelist() if n in strip]
print('stage-A/B/E strip leftovers:', leftover or 'NONE')
assert not leftover, 'stripped FQCNs still defined in aar — duplicate-class ship risk'
assert len(strip) == 213, 'strip-set.txt must carry the 213 A\'+B+D+E+F+G entries (18+14+81+47+41+12: zip cluster = ZipUtil nest x6 + BufferedZipFile nest x3 + dead BufferedZipFile2 nest x3) — drift from the phase17/18/20/21/22/23 contract'
kept = [n for n in z.namelist() if n.startswith('libs/') and n != 'libs/']
print('embedded libs kept:', kept or 'NONE (dir entry only)')
assert not kept, 'phase23: the aar must carry NO embedded libs/ jar entries anymore (zip engine moved to Maven pins)'
# duplicate-FQCN guard for the successor jars: nothing inside the aar
# may define or reference net/lingala or org/mozilla/universalchardet
post_strip_pkgs = [n for n in cj.namelist() if n.endswith('.class')
                   and (n.startswith('net/lingala') or n.startswith('org/mozilla/universalchardet'))]
assert not post_strip_pkgs, 'aar classes.jar still references the retired engine namespaces'
for n in cj.namelist():
    if n.endswith('.class'):
        b = cj.read(n)
        assert b'net/lingala/zip4j' not in b and b'org/mozilla/universalchardet' not in b, \
            'aar class %s still references the retired engine namespaces' % n
print('retired-namespace scan of survivors: CLEAN')
PYEOF

sha256sum "$DST_AAR" | tee -a "$WORK/sha.txt"
sha256sum "$SRC_AAR" | tee -a "$WORK/sha.txt"
echo
echo "REPACK OK: $DST_AAR"
