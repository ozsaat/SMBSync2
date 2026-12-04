#!/usr/bin/env bash
# env.sh — the single source of truth for the SMBSync2 build environment.
#
# Source it before ANY gradle / adb / sdkmanager command:
#     . scripts/env.sh
#
# Why this exists: the toolchain moves phase by phase (see the
# modernise-roadmap skill); currently pinned at Gradle 8.10.2 +
# AGP 8.7.3 + KGP 2.3.20 (the Kotlin floor, phase13) + compileSdk 34 +
# JDK 17, and the ktlint delta-ratchet in scripts/verify.sh runs on
# this same pinned JDK. An uncontrolled JAVA_HOME breaks
# reproducibility (AGP 8 requires JDK 17; a newer JDK may work today and
# break tomorrow). Never run gradle with an uncontrolled JAVA_HOME —
# source this script instead. When the toolchain is lifted, update the
# pin here FIRST.
#
# Resolution order for JAVA_HOME:
#   1. $SMBSYNC_JAVA_HOME (explicit override — always wins)
#   2. /usr/lib/jvm/java-17-openjdk-amd64 (phase04+ pin; verified on this host)
#   3. best-effort discovery of the DEFAULT JVM via jrunscript
# ANDROID_HOME defaults to ~/Android/Sdk when unset (verified location on
# this host). local.properties is intentionally absent; the SDK path is
# carried by ANDROID_HOME, never committed to the repo.

set -uo pipefail

_smbsync_expected_major=17

_smbsync_pin_error() {
    echo "ERROR: no usable JDK ${_smbsync_expected_major} found for the pinned toolchain." >&2
    echo "  Install one (apt install openjdk-${_smbsync_expected_major}-jdk) or point SMBSYNC_JAVA_HOME" >&2
    echo "  at an existing JDK ${_smbsync_expected_major} installation." >&2
}

_smbsync_check_major() { # check_major <java-home> — silent success if major matches pin
    [ -x "$1/bin/java" ] || return 1
    "$1/bin/java" -version 2>&1 | head -1 | grep -qE "\"${_smbsync_expected_major}\.|\"1\.${_smbsync_expected_major}\."
}

if [ -n "${SMBSYNC_JAVA_HOME:-}" ]; then
    # Explicit override: it must actually be the pinned JDK — fail LOUDLY
    # on a wrong-version override instead of silently falling back (an
    # override that doesn't win is a contract violation).
    if _smbsync_check_major "${SMBSYNC_JAVA_HOME}"; then
        export JAVA_HOME="${SMBSYNC_JAVA_HOME}"
    else
        echo "ERROR: SMBSYNC_JAVA_HOME='${SMBSYNC_JAVA_HOME}' is not a JDK ${_smbsync_expected_major}." >&2
        _smbsync_pin_error
        return 1 2>/dev/null || exit 1
    fi
elif [ -d /usr/lib/jvm/java-17-openjdk-amd64 ] && _smbsync_check_major /usr/lib/jvm/java-17-openjdk-amd64; then
    export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
elif command -v jrunscript >/dev/null 2>&1; then
    _found="$(jrunscript -e 'java.lang.System.out.println(java.lang.System.getProperty("java.home"));' 2>/dev/null || true)"
    if [ -n "${_found}" ] && _smbsync_check_major "${_found%/jre}"; then
        export JAVA_HOME="${_found%/jre}"
    else
        _smbsync_pin_error
        return 1 2>/dev/null || exit 1
    fi
    unset _found
else
    _smbsync_pin_error
    return 1 2>/dev/null || exit 1
fi

if [ -n "${JAVA_HOME:-}" ] && [ -x "${JAVA_HOME}/bin/java" ]; then
    export PATH="${JAVA_HOME}/bin:${PATH}"
else
    _smbsync_pin_error
    # Works both when sourced and when executed.
    return 1 2>/dev/null || exit 1
fi

if [ -z "${ANDROID_HOME:-}" ]; then
    if [ -d "${HOME}/Android/Sdk" ]; then
        export ANDROID_HOME="${HOME}/Android/Sdk"
    fi
fi
if [ -z "${ANDROID_HOME:-}" ]; then
    echo "WARNING: ANDROID_HOME is unset and ${HOME}/Android/Sdk not found." >&2
    echo "         Set ANDROID_HOME or gradle will not locate the SDK." >&2
    return 1 2>/dev/null || exit 1
fi
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME}}"

# Marker so callers (scripts, agents) can assert the env was actually loaded.
export SMBSYNC_ENV_LOADED=1
