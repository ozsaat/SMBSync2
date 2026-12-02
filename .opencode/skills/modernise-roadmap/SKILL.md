---
name: modernise-roadmap
description: HISTORICAL RECORD (programme 1, complete on phase07-tests) — the executed plan that lifted SMBSync2 from its 2020 toolchain (JDK8/Gradle 6.7.1/AGP 4.2) to Gradle 8/AGP 8/JDK 17/AndroidX/compileSdk 34. Forward modernisation work (Kotlin, targetSdk, Material 3, security) is governed by .opencode/plans/v2/MISSION_V2.md — read that instead.
---

# Modernise roadmap

> **SUPERSEDED for forward work.** Programme 1 (the phases below) is
> complete on `phase07-tests`. All remaining modernisation work (Kotlin
> conversion, architecture, Utilities-aar port/jetifier exit, targetSdk
> 30/31/33, UX simplification, Material 3, security hardening) is governed
> by `.opencode/plans/v2/MISSION_V2.md` — read that instead. This file
> remains as the historical record of programme 1 and its executed
> decisions. Where the two disagree (e.g. this skill's "Kotlin: optional
> and late, never a wholesale rewrite step" is superseded by MISSION_V2's
> oracle-first per-cohort conversion waves, phases 13–16; the SDK-36
> horizon by MISSION_V2's STOP-at-33 posture), MISSION_V2 wins.

Two doctrines govern this (ported from the harness school and proven over
many Byran steps):

1. **Harness before heroics.** The verify battery and lint baseline come
   first; every phase lands through the gates. Never move to the next
   phase with red gates or a weakened one.
2. **Freeze-before-modernise.** Everything below assumes you start from
   the frozen, **building** baseline — proven: `assembleDebug` BUILD
   SUCCESSFUL on JDK 8. Do not interleave modernisation with feature
   work in the same step; freeze first, then modernise, then build
   features on the modern floor.

## Phase 0 — Hygiene (before any toolchain lift) — EXECUTED

(Landed: phase00-harness + phase01-hygiene branches. Items below are
kept as the record of what was done.)

- Removed the committed 8.6 MB binary (`debug_apk/`), the phantom
  `.gitignore` source entries (Upstream-relic source paths never in any
  commit: KeyStoreUtil2/SyncTaskXml/TwoWaySync/TwoWaySyncFile), fixed
  gradlew's exec bit in the index (doctor flags it).
- Take the gitleaks pass over git history; if keystores/passwords
  surface, rotate/purge BEFORE publishing the fork's history anywhere.
- Run `make audit` once: establish the CVE baseline of the binary wall
  (four jcifs-ng versions, bcprov-158, metadata-extractor-2.11.0,
  Utilities aar) and triage in `.audit/triage.md`.
- Commit the lint baseline: `scripts/bootstrap-lint-baseline.sh`, wire
  `lintOptions { baseline ... }` when the toolchain reaches AGP 8
  (Phase 4 owns the wiring; until then verify.sh pins by count).

## Phase 1 — Toolchain lift (build plumbing only, no app changes)

Goal: same app, built by modern tools. Order matters; each step lands via
`make verify` green before the next:

1. Gradle 6.7.1 → 7.x → 8.x (wrapper bump) + AGP 4.2 → 7.4 (the widely
   compatible midpoint) with JDK 11, verify build; then AGP 7.4 → 8.x
   with JDK 17 (see compatibility matrix below).
2. Lifting AGP past 7 requires namespace declarations in build.gradle —
   prepare for the `namespace 'com.sentaroh.android.SMBSync2'` migration.
   AGP 8 removes `android.useAndroidX=false` compat entirely.
3. compileSdk 29 → 33 → 35/36 in stages if convenient (compileSdk does
   NOT change runtime behaviour, only API visibility + lint strictness).
   Keep **targetSdk 29 until Phase 3** — targetSdk drives runtime
   behaviour (scoped storage!) and must not ride along with compileSdk.
   — EXECUTED (phase05-compilesdk): 29 → 34; targetSdk stayed 29;
   baseline re-derived under the 34 engine (1145→1144, the compileSdk
   self-advisory resolved itself). androidx version bumps UNLOCKED by
   compileSdk 34 are CONSCIOUSLY DEFERRED to the dependency phase
   (Step 6/phase06): material/appcompat major jumps shift runtime theme
   resolution (Utilities-aar themes parent Base.Theme.AppCompat) and
   demand the device gate; the 5 GradleDependency advisories for the
   phase03-era pins stay baselined so the deferral stays visible.
4. Replace `debug_apk` copy-task quirk with modern `applicationVariants`
   `outputFileName` or archive naming cleanly.

| Lift step         | Gradle   | JDK  | AGP        | Notes                                    |
| ---------------- | -------- | ---- | ---------- | ---------------------------------------- |
| from (frozen)     | 6.7.1    | 8    | 4.2        | verified baseline                        |
| +1 EXECUTED       | 7.6      | 11   | 7.4        | `namespace` required, AndroidX required; landed as phase02-gradle7 (lint re-baselined 1076→1111: newer engine, frozen code; buildTypes DSL restructured for AGP 7 lock) |
| +2 EXECUTED       | 8.10.2   | 17   | 8.7.3      | modern floor; CI pin moved JDK 11 → 17 in phase04; AGP 8 era-flips restored to legacy semantics explicitly (nonTransitiveRClass/nonFinalResIds=false, buildFeatures buildConfig+aidl); lint baseline wired natively (lint { baseline }, rootProject-anchored) |

## Phase 2 — Dependency/tech-debt phase

- **AndroidX migration** (`androidx.appcompat`, `preference`, `material`,
  `recyclerview` replacements for the support-lib): refactoring via
  Android Studio's tool misses things — compile+lint are the gates.
  — EXECUTED (phase03-androidx): support deps → compileSdk-29-era
  androidx pins (newer androidx demands compileSdk 31+, so Step 5's
  compileSdk lift unlocks version bumps); jetifier retained for the
  sourceless support-era Utilities aar; manifest FileProvider moved to
  androidx.core (meta-data key must stay the legacy
  android.support.FILE_PROVIDER_PATHS — verified in androidx.core
  bytecode).
- **The binary wall**: replace the five-jar jcifs constellation (four
  re-rooted jcifs-ng forks + patched jcifs 1.3.17, muxed by the
  JcifsFile-1.0.9 wrapper) with ONE modern SMB library decision — smbj
  (hierynomus) or a maintained jcifs-ng lineage fork (codelibs/jcifs) —
  decided by the audit evidence (see the audit-binary-wall skill);
  replace bcprov with a current build; metadata-extractor current;
  decide what to do about the unpublished Utilities aar (source it or
  reimplement the used surface).
  — EXECUTED (phase06-libs): codelibs/jcifs 2.1.39 won on audit
  evidence (same-lineage superset, SMB1 retained via jcifs.internal.
  smb1 — the vendored jcifs/smb1 tree is dead code); JcifsFile facade
  rebuilt as clean-room source at com/sentaroh/jcifs (surface recovered
  by javap from the old binary; consumer-relevant methods only);
  bcprov-jdk18on 1.87 ships as a META-INF/versions-stripped variant
  (MRJAR overlays crash AGP's jetifier and are dead bytes on Android;
  exact rebuild recipe in .audit/triage.md); metadata-extractor 2.19.0;
  WrapperForSlf4j stub retired — BUT the Utilities aar embedded its own
  stub copy, shipping dual org.slf4j definitions (reviewers caught the
  launch-path ICCE post-gates; fixed by repacking the aar sans stub with
  its slf4j refs ASM-relocated to an in-repo
  Utilities/Slf4jCompat port; scripts/repackage-utilities-aar.sh).
  lesson recorded: aar-nested libs/*.jar are real dex contributors —
  scan every dex contributor for namespace ownership, not just new
  deps. On-device SMB wire verification still REQUIRED (no device this
  session); treat as build-verified until a real-share smoke passes.
  jetifier stays ON (Utilities aar remains support-era bytecode).
- **Test debt**: land the first unit suite (roadmap Step 7 / the step
  queue's first-suite mandate) on the verified pure-Java seam —
  SyncTaskItem (Serializable round-trip), FileLastModifiedTime /
  FileLastModifiedTimeEntry (list merge/diff + save/load round-trip),
  the DTO cluster (SyncRequestItem, RemoteAuthInfo, SyncHistoryItem,
  SyncMessageItem, ScheduleItem) — zero android imports, no Android
  needed. The SyncThread filter helpers are wave-2: pure logic inside,
  but structurally bound to a Context-carrying inner class, reachable
  only after a small refactor. Remove CI's `--allow-no-tests` in the
  same commit the first suite lands; the test gate then bites for real.
  — EXECUTED (phase07-tests): 28 tests / 4 JUnit4 classes at
  SMBSync2/src/test/java. Landed scope: SyncTaskItem serialisation +
  clone-deep-copy, FileLastModifiedTime merge/diff/save/load (incl. two
  pinned upstream quirks: the >1000 enter-side merge threshold and the
  load-wrapper-discard bug), PLUS the phase06 clean-room seam oracles
  (JcifsUtil.analyzeNtStatusCode/isValidIpAddress recovered-from-binary
  tables incl. deliberate bug-compat pins, JcifsAuth dialect pins
  byte-verified vs old binary, null-auth rejection). 8-production-code
  mutation spot-checks each killed by exactly the targeted test.
  junit:junit:4.13.2 same-commit; `--allow-no-tests` removed from CI
  same-commit; gate counts executions from results XML (28/0-skipped
  enforced); canary negative-control proven red-then-green. Remaining
  DTO-cluster items, SyncThread filter matching, charset, filename
  sort = wave-2 as pre-authorised above (Context-bound inner classes).
- Kotlin conversion: **optional and late** — mechanical conversion of 51
  Java files buys nothing on its own; do it opportunistically per-file
  when a feature demands it. Never a wholesale rewrite step.

## Phase 3 — Runtime behaviour modernisation (the dangerous phase)

targetSdk 29 → 33 → 36 staged, each with manual device verification:

- 29→30: scoped storage. Options: MANAGE_EXTERNAL_STORAGE (policy
  constrained) vs SAF rework of local sync roots. **The decisive
  modernisation work** for a file-sync app.
- 30→31: foreground-service-start restrictions + Bluetooth nothing
  relevant; receiver manifest-export rules (need explicit
  `android:exported` — manifest currently has only 4 explicit exported
  entries, the rest implicit; must be audited).
- 33: notification permission (POST_NOTIFICATIONS runtime grant — sync
  apps live on notifications), photo picker advisory, per-app language.
- 34: foreground service types mandatory (`dataSync` fits, or
  FGS_TYPE_DATA_SYNC... whichever applies, must be declared), media
  permissions split out.
> 2026 note: Android 15/16 tighten FGS further (FGS timeouts for
> dataSync-type services, ~6h limits on some types). SMBSync2's
> SyncService as a long-running foreground sync will eventually need
> WorkManager expedited or user-initiated FGS types when targeting 35+.

## Phase 4 — Security/gates ratchet

- ~~Wire the lint baseline into the AGP 8 build~~ — EXECUTED in phase04:
  `lint { baseline }` (rootProject-anchored), abortOnError at its
  default, baseline regenerated under the 8.7.3 engine (1129→1145,
  engine drift), verify.sh asserts zero error-rank survivors.
  Still owned here: drain the baseline deliberately (graceful ratchet:
  shave issues per step).
- `make audit` graduates from non-blocking to gate (Byran Step 20
  doctrine: baseline first, ratchet at the end).
- Play-integrity / signing config hygiene; keystore rotation if the
>   audit ever surfaces committed keystores.

## Step discipline (unchanged, straight from Byran)

- One branch per phase step (`phaseNN-<slug>`), created from the previous
  step's branch; never commit to the working branch `2.55` directly —
  branch per step.
- After each step: `make verify` green, then an independent review
  (fan out the reviewer agents), fix findings, then commit.
- Verify claims against ARTIFACTS: the built APK, lint XML, green test
  log — never the commit message or the change description.
