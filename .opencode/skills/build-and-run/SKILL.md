---
name: build-and-run
description: Build SMBSync2 on the phase-pinned JDK 17 / Gradle 8.10.2 / AGP 8.7.3 / KGP 2.3.20 toolchain — env.sh pinning, assembleDebug, adb install/launch, logcat, and the doctor. Use when starting work, building or installing the APK, running the app on a device/emulator, or diagnosing "Gradle wont start / Unsupported class file major version / SDK location not found".
---

# Build and run the app

## The one rule: source scripts/env.sh first

The toolchain is phase-pinned (modernise-roadmap; the phase13 Kotlin
floor per .opencode/plans/v2/MISSION_V2.md): Gradle 8.10.2 +
AGP 8.7.3 + compileSdk 34 + JDK 17 (lifted to the modern floor in
phase04 via phase02's 11/7.6/7.4.2), plus KGP 2.3.20 with
`jvmTarget 1.8` — and the ktlint delta-ratchet in scripts/verify.sh
(ktlint-cli 1.8.0, sha256-pinned) runs on this same pinned JDK. The JDK
pin is about REPRODUCIBILITY, not survival: AGP 8 requires 17, and
Gradle's supported window moves — an uncontrolled JAVA_HOME is how
builds break subtly. Never invoke gradle with an uncontrolled
`JAVA_HOME`.

```bash
. scripts/env.sh        # pins JAVA_HOME to JDK 17, sets ANDROID_HOME
bash scripts/doctor.sh  # verifies the environment + repo hygiene
./gradlew assembleDebug # now safe
```

Baseline verified on this machine: `assembleDebug` = BUILD SUCCESSFUL
(JDK 17 toolchain, ~1m), APK at `release/SMBSync2_debug.apk` (a legacy
gradle copy task — copyDebugApk1, registered at project level and wired
via packageDebug.finalizedBy since phase02's AGP-7 DSL lock fix — lands
it there).

## Environment facts (this machine)

| Fact                  | Value                                                            |
| --------------------- | ---------------------------------------------------------------- |
| JDK pin               | `/usr/lib/jvm/java-17-openjdk-amd64` (override: `SMBSYNC_JAVA_HOME`) |
| ANDROID_HOME          | `~/Android/Sdk` (platforms 29–36, build-tools 30.0.3+, platform-tools present) |
| local.properties      | absent — SDK located via `ANDROID_HOME`; never commit one          |
| gradle wrapper dist   | 8.10.2 cached under `~/.gradle/wrapper/dists` (sha-pinned, first run downloaded it) |
| Exec bit gotcha       | the clone shipped `gradlew` mode 644 — doctor restores it           |

## Install and launch on a device/emulator

```bash
adb install -r release/SMBSync2_debug.apk
adb shell monkey -p com.sentaroh.android.SMBSync2 -c android.intent.category.LAUNCHER 1
adb logcat -d | grep -i smbsync            # post-mortem
```

The verify **device gate** automates install + launch + process-alive
(`make verify ARGS="--layer full"` with a device attached reports it).

## Common failure modes

| Symptom                                                       | Cause / fix                                                        |
| ------------------------------------------------------------- | ------------------------------------------------------------------ |
| wrapper/AGP refusal or subtle build breaks                   | uncontrolled `JAVA_HOME` ≠ pin — you skipped `scripts/env.sh`      |
| `SDK location not found`                                      | `ANDROID_HOME` unset — env.sh sets `~/Android/Sdk`                 |
| `Permission denied: ./gradlew`                                | exec bit lost in clone — doctor fixes (`git update-index --chmod=+x`) |
| `build-tools;30.0.3` missing                                   | `sdkmanager "build-tools;30.0.3"` (or gradle auto-installs on first build) |
| Clean checkout needs android-29                               | platforms auto-installed during the first build (licenses pre-accepted) |
| MissingTranslation lint noise                                  | the `lint {}` block disables it upstream — tracked as conscious debt |

## Storage-permission eras (targetSdk 29 → context for UI work)

- App targets SDK 29: scoped-storage transition era. `WRITE_EXTERNAL_STORAGE`
  is still grantable and legacy storage paths are usable via
  `requestLegacyExternalStorage`-adjacent behaviours — SMBSync2's file
  browsing relies on it.
- Any targetSdk lift to 30+ (roadmap Phase 3) ends that world:
  `MANAGE_EXTERNAL_STORAGE` (Play-policy constrained) or SAF/DocumentProvider
  rework becomes mandatory for the local side of sync pairs. See the
  modernise-roadmap skill before touching the manifest.
