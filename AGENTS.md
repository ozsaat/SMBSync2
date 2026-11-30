# AGENTS.md — standing rules for coding agents and contributors

SMBSync2 is an Android SMB file-sync app, Java, inherited from upstream at
v2.55 and now maintained independently in this fork. The project is being
modernised in phases; the governing plan is
`.opencode/skills/modernise-roadmap/SKILL.md` — read it before any
toolchain or targetSdk work.

## Verify, never trust descriptions

- A green build log is not success: the APK must exist at
  `release/SMBSync2_debug.apk`, lint must have produced its XML. Assert
  artifacts, not exit codes alone (scripts/verify.sh does exactly this).
- Zero test suites exist. "Tests pass" is therefore impossible today — the
  test gate fails honestly (NO TEST SOURCES) until the first suite lands
  (roadmap Phase 2). `--allow-no-tests` is a conscious downgrade, and CI's
  use of it must be removed in the same PR that lands the first suite.
- Never weaken a gate to get green. Fix the finding or triage it in
  writing (`.audit/triage.md` for scanners; commit-message rationale for
  lint-baseline growth).

## Environment pins (the frozen toolchain)

- The toolchain is pinned: **JDK 17 · Gradle 8.10.2 · AGP 8.7.3 ·
  compileSdk 29 · targetSdk 29** (lifted from the upstream-frozen
  JDK 8 / 6.7.1 / 4.2 via phase02's 11/7.6/7.4.2). Source `scripts/env.sh`
  before ANY gradle/adb/sdkmanager command — an uncontrolled JAVA_HOME
  (e.g. the machine default 21) breaks the pinned-build reproducibility.
- `scripts/doctor.sh` (`make check`) verifies environment + repo hygiene;
  run it at session start.
- `local.properties` is intentionally absent — SDK location flows through
  `ANDROID_HOME` (default `~/Android/Sdk`). Never commit one.
- The lift matrix (Gradle 7.6/JDK 11/AGP 7.4 → Gradle 8.10.2/JDK 17/AGP 8.7.3 — executed phase04)
  lives in the roadmap skill; toolchain moves happen only along it, one
  pinned step at a time, `make verify` green between steps.

## Branch + step discipline

- One branch per step (`phaseNN-<slug>`), branched from the previous
  step's branch; never commit directly to `2.55`.
- After each step: `make verify` green → independent multi-agent review
  (fan out `.opencode/agents/`: security-reviewer, build-reviewer,
  test-reviewer, docs-reviewer) → fix findings → then commit.
- Freeze-before-modernise: no feature work interleaved with toolchain
  phases.

## Standing technical rules

- **The binary wall is pinned**: `scripts/lib-fingerprints.txt` holds the
  sha256 of every jar in `SMBSync2/libs/`; the verify libs gate fails on
  drift. Any jar swap updates the fingerprints **in the same commit**
  (`scripts/update-lib-fingerprints.sh`). Four overlapping jcifs-ng
  versions plus a patched jcifs 1.3.17 (and the JcifsFile wrapper that
  multiplexes them) coexist — treat the classpath as fragile;
  consolidation is roadmap Phase 2 with audit evidence first
  (`make audit`).
- **Locale parity**: 6 locales (en/fr/it/ja/ru/zh). English strings live in
  `values/en_string_resource.xml` (`values/strings.xml` is an empty
  upstream placeholder carrying no strings); each translated locale is
  `values-<lc>/<lc>_string_resource.xml` (no strings.xml there either). Help
  assets, privacy/description md follow the same 6-locale pattern.
  Anything user-visible added for EN must reach all locales (or be
  consciously deferred with rationale) — upstream disabled the
  MissingTranslation lint, so nothing else catches drift except the
  docs-reviewer lens.
- **Help/changelog assets ship in the APK**: `SMBSync2/src/main/assets/`
  is user-facing documentation, not developer docs — treat edits there
  as product changes.
- **Manifest fragility**: several activities declare intent filters
  without explicit `android:exported` (only 4 components carry it
  explicitly today); Android 12+ requires explicit exported for
  components with intent filters. Don't refactor the manifest casually —
  it is roadmap Phase 3 work with the security lens on.
- **Storage-era code paths**: targetSdk 29 today; any storage code
  touched must remain era-consistent (no API calls requiring >29
  guarded incorrectly). targetSdk changes are Phase 3, never ride along.
- **Java style**: spaces not tabs (the format gate checks), no new
  comments-explaining-vintage-quirk deletions without recording the
  quirk somewhere durable (skill/AGENTS.md).

## Contracts that regenerate (never hand-edit)

- `scripts/lib-fingerprints.txt` ← `scripts/update-lib-fingerprints.sh`
  (regenerate on intentional jar change; never hand-edit).
- Lint baseline (`scripts/lint-baseline.xml`) ←
  `scripts/bootstrap-lint-baseline.sh` only (AGP-8 creator-mode protocol);
  growing it is a reviewed decision recorded in the commit message.
- `scripts/lint-baseline.xml` is committed evidence of pre-existing debt —
  wired natively since phase04 (lint { baseline } + abortOnError default):
  lintDebug FAILS on any new error-rank finding the baseline doesn't pin,
  and verify.sh additionally asserts zero error-rank survivors in the
  post-filter report. Draining the baseline is the Phase-4 ratchet.

## Testing posture

- Zero suites today. The first suites target the pure-Java seam of the
  sync engine (SyncTaskItem serialisation, FileLastModifiedTime lists,
  filter/path selection logic) — no Robolectric yet. They live at
  `SMBSync2/src/test/java` and need a junit `testImplementation`
  dependency added in the same PR.
- `make verify`'s test gate: NO-SOURCE ⇒ FAIL (no `--allow-no-tests`);
  CI passes `--allow-no-tests` until the first suite lands.
- Device/emulator smoke (install + launch + process-alive) is the only
  behavioural gate for UI-adjacent changes: run `--layer full` with a
  booted emulator attached, else the device gate reports UNVERIFIED.

## The agent toolkit (opencode)

- Skills in `.opencode/skills/` load on demand (verify-change,
  build-and-run, audit-binary-wall, modernise-roadmap). NOTE: the skill
  registry is captured when the opencode server starts — skills added
  mid-session are not advertised until next session start; load the file
  directly by path in the meantime.
- Reviewer subagents (`.opencode/agents/`): `security-reviewer`,
  `build-reviewer`, `test-reviewer`, `docs-reviewer` — fan out in
  parallel per step review, before commit.
- `make check` (doctor), `make verify` (DoD gates), `make audit`
  (scanner battery). Evidence: `.verify/` (gitignored); `.audit/` raw
  scans gitignored EXCEPT the durable triage decisions —
  `.audit/triage.md` is tracked in-repo.
- CI (`.github/workflows/ci.yml`) runs doctor + full verify on every PR
  with the phase-pinned JDK; the gate set is never trimmed to go green.
  CI's two conscious downgrades: `--allow-no-tests` (expires when the
  first suite lands, roadmap Phase 2) and `--allow-no-device` (no
  emulator on hosted runners). Both are recorded as labeled PASS lines
  in the verify output, never silent.

## Known repo quirks (do not "fix" silently)

- Historical: `debug_apk/` HELD a committed 8.6 MB binary APK from
  upstream — untracked in phase01 (kept on disk, now gitignored). The
  8.6 MB blob remains in git history; purge only under a deliberate
  history-rewrite decision if the fork's history is ever published.
- Historical: `.gitignore` contained phantom/stale Java-source entries
  (KeyStoreUtil2, SyncTaskXml, TwoWaySync never existed in any commit;
  TwoWaySyncFile was deleted in 2019) — a silent-loss trap; removed
  in phase01. doctor.sh's phantom check remains as a regression guard.
- `gradlew` was checked in mode 644 by upstream (Windows artifact);
  doctor restores the bit — keep it out of "unrelated" diffs.
- `release/` is a gitignored OUTPUT directory the build copies APKs into
  (naming quirk of the inherited build) — do not confuse with sources.
