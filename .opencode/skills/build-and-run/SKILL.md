---
name: build-and-run
description: Build SMBSync2 on the frozen JDK 8 / Gradle 6.7.1 / AGP 4.2 toolchain — env.sh pinning, assembleDebug, adb install/launch, logcat, and the doctor. Use when starting work, building or installing the APK, running the app on a device/emulator, or diagnosing "Gradle wont start / Unsupported class file major version / SDK location not found".
---

# Build and run the app

## The one rule: source scripts/env.sh first

The project is frozen at Gradle 6.7.1 + AGP 4.2 + compileSdk 29, and that
combination **dies on any modern JDK** (Gradle 6.7.1 caps at JDK 15; the
machine default is 21 — symptom: "Unsupported class file major version 61"
or the wrapper refusing to start). Never invoke gradle with an
uncontrolled `JAVA_HOME`.

```bash
. scripts/env.sh        # pins JAVA_HOME to JDK 8, sets ANDROID_HOME
bash scripts/doctor.sh  # verifies the environment + repo hygiene
./gradlew assembleDebug # now safe
```

Baseline verified on this machine: `assembleDebug` = BUILD SUCCESSFUL
(~1m12s), APK at `release/SMBSync2_debug.apk` (a legacy gradle copy task
lands it there; the parallel `debug_apk/` copy destination is commented
out in SMBSync2/build.gradle — `debug_apk/SMBSync2_debug.apk` was an
upstream relic, untracked since phase01, kept on disk gitignored).

## Environment facts (this machine)

| Fact                  | Value                                                            |
| --------------------- | ---------------------------------------------------------------- |
| JDK pin               | `/usr/lib/jvm/java-8-openjdk-amd64` (override: `SMBSYNC_JAVA_HOME`) |
| ANDROID_HOME          | `~/Android/Sdk` (platforms 29–36, build-tools 30.0.3+, platform-tools present) |
| local.properties      | absent — SDK located via `ANDROID_HOME`; never commit one          |
| gradle wrapper dist   | 6.7.1 now cached under `~/.gradle/wrapper/dists` (first run downloaded it) |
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
| `Unsupported class file major version 61/65`                  | modern JDK on PATH — you skipped `scripts/env.sh`                  |
| `SDK location not found`                                      | `ANDROID_HOME` unset — env.sh sets `~/Android/Sdk`                 |
| `Permission denied: ./gradlew`                                | exec bit lost in clone — doctor fixes (`git update-index --chmod=+x`) |
| `build-tools;30.0.3` missing                                   | `sdkmanager "build-tools;30.0.3"` (or gradle auto-installs on first build) |
| Clean checkout needs android-29                               | platforms auto-installed during the first build (licenses pre-accepted) |
| MissingTranslation lint noise                                  | lintOptions disables it upstream — leave until the lint baseline step |

## Storage-permission eras (targetSdk 29 → context for UI work)

- App targets SDK 29: scoped-storage transition era. `WRITE_EXTERNAL_STORAGE`
  is still grantable and legacy storage paths are usable via
  `requestLegacyExternalStorage`-adjacent behaviours — SMBSync2's file
  browsing relies on it.
- Any targetSdk lift to 30+ (roadmap Phase 3) ends that world:
  `MANAGE_EXTERNAL_STORAGE` (Play-policy constrained) or SAF/DocumentProvider
  rework becomes mandatory for the local side of sync pairs. See the
  modernise-roadmap skill before touching the manifest.
