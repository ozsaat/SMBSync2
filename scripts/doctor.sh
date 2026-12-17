#!/usr/bin/env bash
# doctor.sh — environment + repo health prober. Truthful, non-blocking:
# reports GO/BLOCKER/WARN per check and always exits 0 (so agents can run
# it freely and act on the findings). Byran lesson: never fake a green —
# a doctor that silently swallows missing tools produces confidently
# wrong "it builds" claims later.

# shellcheck source=scripts/env.sh
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/env.sh" || {
    echo "BLOCKER: scripts/env.sh failed to load — fix JAVA_HOME/ANDROID_HOME."
    exit 0
}

say() { printf '%s\n' "$*"; }

JAVA_OK=0
SDK_OK=0

if command -v java >/dev/null 2>&1; then
    _v="$(java -version 2>&1 | head -1)"
    _pin_major="$(grep -oE '_smbsync_expected_major=[0-9]+' "$(dirname "${BASH_SOURCE[0]}")/env.sh" | head -1 | cut -d= -f2)"
    if [ -z "${_pin_major}" ]; then
        say "BLOCKER java: could not read the JDK pin from scripts/env.sh — fix env.sh before building"
        _pin_major="unreadable"
    fi
    if printf '%s' "$_v" | grep -qE "\"${_pin_major}\.|\"1\.${_pin_major}\."; then
        say "GO     java: $(command -v java) ($_v)"
        JAVA_OK=1
    else
        say "BLOCKER java: expected JDK ${_pin_major} (env.sh pin), got '$_v'"
    fi
else
    say "BLOCKER java: not found on PATH after env.sh"
fi

# --- Android SDK ------------------------------------------------------------
if [ -d "${ANDROID_HOME}" ]; then
    say "GO     ANDROID_HOME=${ANDROID_HOME}"
    SDK_OK=1
else
    say "BLOCKER ANDROID_HOME: directory not found"
fi

_plat="$(ls -d "${ANDROID_HOME}"/platforms/android-* 2>/dev/null | sed 's#.*/##' | sort -V | tr '\n' ' ')"
if [ -n "$_plat" ]; then
    if printf '%s' "$_plat" | grep -qw android-35; then
        say "GO     platforms: $_plat"
    else
        say "BLOCKER platforms: android-35 (current compileSdk, phase35) missing — have: $_plat"
        say "       Fix: ${ANDROID_HOME}/cmdline-tools/latest/bin/sdkmanager 'platforms;android-35'"
    fi
else
    say "BLOCKER platforms: none found under \$ANDROID_HOME"
fi

_bt="$(ls "${ANDROID_HOME}"/build-tools 2>/dev/null | sort -V | tr '\n' ' ')"
if [ -n "$_bt" ]; then
    if printf '%s' "$_bt" | grep -qw 30.0.3; then
        say "GO     build-tools: $_bt"
    else
        # phase04 dropped the buildToolsVersion pin from build.gradle —
        # AGP 8 uses its own default; 30.0.3 remains installed for any
        # legacy need but is no longer load-bearing. Warn, don't block.
        say "WARN   build-tools: 30.0.3 not present (have: $_bt) — no longer pinned since phase04; AGP 8 uses its default"
    fi
else
    say "BLOCKER build-tools: none found under \$ANDROID_HOME"
fi

# --- adb / device -----------------------------------------------------------
if [ -x "${ANDROID_HOME}/platform-tools/adb" ]; then
    say "GO     adb: ${ANDROID_HOME}/platform-tools/adb"
    _dev="$("${ANDROID_HOME}/platform-tools/adb" devices 2>/dev/null | awk 'NR>1 && $2=="device"{print $1}' | tr '\n' ' ')"
    if [ -n "$_dev" ]; then
        say "GO     device: $_dev"
    else
        say "WARN   device: no adb device attached — device-dependent gates (install/smoke) will report UNVERIFIED"
    fi
else
    say "WARN   adb: not found in \$ANDROID_HOME/platform-tools — device-dependent gates unavailable"
fi

# --- python3 (phase09 strings gate + phase08 release layer) ------------------
if command -v python3 >/dev/null 2>&1; then
    say "GO     python3: $(python3 -V 2>&1) (strings gate + release layer)"
else
    say "BLOCKER python3: not found — the strings gate and release layer (scripts/strings-gate.sh, verify.sh metadata locator) cannot run without it"
fi

# --- repo hygiene (safe fixes + truthful warnings) -------------------------
if git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
    # gradlew exec bit: the clone materialised it as 644 (Windows-checked-in
    # repo) — silently breaks ./gradlew. Fix it in the index AND on disk.
    if [ -x ./gradlew ]; then
        say "GO     gradlew exec bit"
    else
        chmod +x gradlew 2>/dev/null && git update-index --chmod=+x gradlew 2>/dev/null
        if [ -x ./gradlew ]; then
            say "FIXED  gradlew exec bit was lost (git mode 644) — restored on disk + index (commit it)"
        else
            say "BLOCKER gradlew: not executable and could not fix"
        fi
    fi

    # Phantom .gitignore entries inherited from upstream: source paths that
    # never existed in any commit of this fork's HISTORY (KeyStoreUtil2,
    # SyncTaskXml, TwoWaySync) or files deleted long ago (TwoWaySyncFile,
    # removed in 9fa429da 2019). Either way the entries would silently hide
    # same-named files a future step creates.
    _phantom_count=0
    for f in KeyStoreUtil2 SyncTaskXml TwoWaySync TwoWaySyncFile; do
        if grep -q "^SMBSync2/src/main/java/.*${f}\.java$" .gitignore 2>/dev/null \
           && ! git log --all --oneline -- "*${f}.java" | grep -q .; then
            _phantom_count=$((_phantom_count+1))
        fi
    done
    if [ "$_phantom_count" -gt 0 ]; then
        say "WARN   .gitignore: ${_phantom_count} phantom Java-source ignore entries (never in any commit) — remove consciously in the hygiene step, keep them ignored until then"
    fi

    # Committed binary APK: 8.6 MB inherited from upstream, no value in VCS.
    if git ls-files --error-unmatch debug_apk/SMBSync2_debug.apk >/dev/null 2>&1; then
        say "WARN   debug_apk: $(du -sh debug_apk 2>/dev/null | cut -f1) binary APK is git-tracked (inherited) — schedule removal in the hygiene step"
    fi

    if git ls-files --error-unmatch local.properties >/dev/null 2>&1; then
        say "WARN   local.properties: git-tracked — machine-specific, must be gitignored"
    fi

    # phase08: release keystores/signing material must NEVER be tracked.
    # Losability: the release key IS the update channel (losing it bricks
    # update-in-place permanently) — see .audit/triage.md phase08 record
    # for generation guidance (RSA 2048+, validity >=25y, offline backup).
    _ks_tracked="$(git ls-files 2>/dev/null | grep -iE '\.(jks|keystore|pk8|pem|key|p12|pfx|bks)$' || true)"
    if [ -n "$_ks_tracked" ]; then
        say "BLOCKER keystore: signing material is git-tracked — REMOVE FROM HISTORY (guidance: .audit/triage.md phase08 record):"
        printf '%s\n' "$_ks_tracked" | sed 's/^/         /'
    else
        say "GO     keystore: no signing material git-tracked"
    fi

    if git status --porcelain | grep -q .; then
        say "WARN   worktree: dirty (uncommitted changes present)"
    fi
else
    say "WARN   git: not a work tree — repo hygiene checks skipped"
fi

# --- finish ------------------------------------------------------------------
say ""
if [ "${JAVA_OK}" = 1 ] && [ "${SDK_OK}" = 1 ]; then
    say "DOCTOR: environment OK (build gate not run here — run 'make verify' for the DoD gates)"
else
    say "DOCTOR: environment NOT ready — resolve BLOCKERs above before any gradle work"
fi
