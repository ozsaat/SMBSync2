#!/usr/bin/env bash
# env.sh — the single source of truth for the SMBSync2 build environment.
#
# Source it before ANY gradle / adb / sdkmanager command:
#     . scripts/env.sh
#
# Why this exists: the project is frozen at Gradle 6.7.1 + AGP 4.2.0 +
# compileSdk 29, and that toolchain REQUIRES an old JDK. Gradle 6.7.1
# supports at most JDK 15; AGP 4.2 practically wants JDK 8. The default
# java on this machine is JDK 21, on which the current wrapper refuses to
# start. Never run gradle with an uncontrolled JAVA_HOME — source this
# script instead. When the toolchain is lifted (Gradle 8/AGP 8), update
# the pin here FIRST (see the modernize-roadmap skill, Phase 1).
#
# Resolution order for JAVA_HOME:
#   1. $SMBSYNC_JAVA_HOME (explicit override — always wins)
#   2. /usr/lib/jvm/java-8-openjdk-amd64 (verified present on this host)
#   3. best-effort discovery of the DEFAULT JVM via jrunscript
# ANDROID_HOME defaults to ~/Android/Sdk when unset (verified location on
# this host). local.properties is intentionally absent; the SDK path is
# carried by ANDROID_HOME, never committed to the repo.

set -uo pipefail

_smbsync_require_java8() {
    # Gradle 6.7.1 cannot run on the JDKs shipping with current distros.
    echo "ERROR: no usable JDK 8 found for the frozen toolchain." >&2
    echo "  Install one (apt install openjdk-8-jdk) or point SMBSYNC_JAVA_HOME" >&2
    echo "  at an existing JDK 8/11 installation." >&2
}

if [ -n "${SMBSYNC_JAVA_HOME:-}" ] && [ -d "${SMBSYNC_JAVA_HOME}" ]; then
    export JAVA_HOME="${SMBSYNC_JAVA_HOME}"
elif [ -d /usr/lib/jvm/java-8-openjdk-amd64 ]; then
    export JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64
elif command -v jrunscript >/dev/null 2>&1; then
    _found="$(jrunscript -e 'java.lang.System.out.println(java.lang.System.getProperty("java.home"));' 2>/dev/null || true)"
    if [ -n "${_found}" ] && [ -d "${_found}" ] \
       && "${_found}/bin/java" -version 2>&1 | head -1 | grep -qE '"1\.8\.0_|"8\.|OpenJDK Runtime Environment \(build 1\.8'; then
        export JAVA_HOME="${_found}"
    else
        _smbsync_require_java8
        return 1 2>/dev/null || exit 1
    fi
    unset _found
fi

if [ -n "${JAVA_HOME:-}" ] && [ -x "${JAVA_HOME}/bin/java" ]; then
    export PATH="${JAVA_HOME}/bin:${PATH}"
else
    _smbsync_require_java8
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
