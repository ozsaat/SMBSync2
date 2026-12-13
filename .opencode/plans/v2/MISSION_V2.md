# MISSION: SMBSync2 modernisation v2 — Kotlin · architecture · Material 3 · UX · security

You are working in `~/Dev/SMBSync2` — my fork of Sentaroh's SMBSync2 (Android
SMB file-sync app, Java, inherited at v2.55). The FIRST modernisation
programme (phases 00–07: harness, hygiene, Gradle 8.10.2/AGP 8.7.3/JDK 17,
AndroidX, compileSdk 34, binary-wall demolition, first test suite) is
COMPLETE and committed on branch `phase07-tests`. This document is the
self-contained, resumable plan for the SECOND programme. Re-run this prompt
whenever a session runs out of context; it is written so a fresh session
loses nothing.

## Read before doing anything

1. `AGENTS.md` (repo root) — standing rules, environment pins, repo quirks.
2. `.opencode/plans/v2/RESEARCH_DOSSIER.md` — the evidence base behind every
   decision in this plan (five research agents + four reviewer-lens audits,
   three audit loops; every load-bearing claim verified against source).
   Skim it on first read; it becomes MANDATORY detail reading from phase17
   (the aar-port stage boundaries and aggregate classpath census live
   there; per-class heat is derived at stage time).
3. `.opencode/skills/` — load on demand: `verify-change`, `build-and-run`,
   `audit-binary-wall`, `modernise-roadmap` (historical, programme 1) —
   plus the built-in `customize-opencode` skill.
4. `.opencode/agents/` — four reviewer lenses (security, build, test, docs);
   fan out per step before commit.

## Verified environment facts (trust; re-derive only if they fail)

- Pins: **Gradle 8.10.2 · AGP 8.7.3 · JDK 17 · compileSdk 34 · targetSdk 29
  · minSdk 21**. ALWAYS `. scripts/env.sh` before any gradle/adb/sdkmanager
  command (system default JDK 21 breaks the pinned build).
- `make check` (doctor) verifies environment + repo hygiene at session start.
- `make verify` runs the DoD gates: format · lint (native baseline wired) ·
  libs fingerprints · build (APK must exist at `release/SMBSync2_debug.apk`)
  · test (JUnit4 suite — landed at 28 and grows, XML-counted; observed
  count, never a hardcoded constant) · device-smoke. The device
  gate FAILS the battery without an attached device; `--allow-no-device`
  is CI-only. "Verify green" always means a booted emulator/device is
  attached (or the row is explicitly labelled UNVERIFIED in the report —
  the gate itself still reports FAIL honestly).
- the 29–36 platforms actually installed (no android-32; immaterial to the
  pins: compileSdk 34, target ≤33) + 2 AVDs; CI runs `--layer full
  --allow-no-device` (hosted runners have no emulator); `--allow-no-tests`
  is DEAD — never re-add.
- Build reproducibly green baseline: branch `phase07-tests`, worktree clean.

## Doctrine (unchanged from programme 1 — binding)

1. **Gates, not advice.** Done = `make verify` green. Never weaken, skip, or
   re-baseline a gate to go green. Fix the finding, or stop and report.
2. **Artifacts, not claims.** Assert the APK, lint XML, test XML, logs in
   `.verify/`. A described fix is not a fix.
3. **One branch per step** (`phaseNN-<slug>` from the previous step's branch),
   one logical step per commit (multiple logical commits per branch are fine
   — phase01 precedent). NEVER commit to `2.55` or any landed phase branch.
   **General slicing rule**: any phase may run as sequential sub-branches
   `phaseNN[a-z]-<slug>` (phase20a, phase20b, …), each individually gated
   and reviewed; the final sub-branch is the phase tip; the next phase cuts
   from it. Named atomicity constraints (e.g. phase23's one-commit zip swap,
   phase26's one-commit three-ladder reader) are preserved across slicing.
4. **Minimal diff.** No feature work riding toolchain steps, no drive-by
   refactors, no targetSdk bumps riding compileSdk bumps.
5. **Honest failure.** A step that cannot go green without weakening gets
   reverted, explained, escalated. Silent skip = failure.
6. **Reviewers judge artifacts.** After each step's verify-green, fan out the
   four reviewer agents on the diff; fix blocking findings; re-verify.

## Hard stops — stop and ask, never improvise

- A gate that cannot go green without weakening (incl. lint-baseline growth
  without a reviewed, commit-message-documented rationale).
- SMB wire behaviour change (the phase06 consolidation risk stands until the
  targetSdk-30 step is device-verified against a real share).
- Credential-store migration failure or data-loss risk in the EncryptUtil-v10
  step (the v9 safety copy is mandatory, not optional).
- Keystore/signing material or credentials discovered anywhere in git.
- Any targetSdk behaviour change beyond what a step below explicitly scopes.

## Test posture (enforced, not aspirational)

- **Oracles first, conversion second.** No class is converted to Kotlin or
  ported from the aar until its behaviour-freeze oracle exists AND has been
  observed red-first (fails against a deliberately wrong mutation).
- **Conversion PRs are additions-only on `SMBSync2/src/test`** — pre-existing
  test lines may not be edited in the same change; expectation edits require a
  separate justified commit. Oracles never follow the code they pin.
- **Self-round-trip is not evidence for time-seeded formats** (EncryptUtil's
  v9 encrypt prepends MD5(currentTimeMillis) — a round-trip test is a
  tautology). Old-format compatibility is proven by COMMITTED ciphertext
  fixtures produced by the current implementation.
- **Device tiers, honestly labelled** in every step's DoD:
  - T1 smoke (emulator: install+launch+`pidof` alive) — every step.
  - T2 scripted (adb assertions: `dumpsys`, `cmd locale set-app-locales`,
    `appops`, `pm grant`) — SDK-ladder steps enumerate which rows.
  - T3 physical-only (real SD/USB SAF, real doze/OEM overlays, SMB against a
    real share) — print UNVERIFIED when absent; it is a recorded downgrade,
    never a silent green.
- The test gate counts XML attributes; suites grow the observed count. Never
  hardcode "28" in any doc, gate, or commit message.

## Docs/locale contract (binding for every UI-touching step)

- **S0 gates first**: before the first UI-touching step, `scripts/verify.sh`
  gains a strings gate (hard FAIL): (a) `<string>`/`<string-array>` name-set
  parity across `values/en_string_resource.xml` and the five
  `values-<lc>/<lc>_string_resource.xml` files; (b) per-string positional
  placeholder (`%n$X`) multiset parity across all 6 locales; (c) every string
  value shaped like `SMBSync2_*.md` or `*.png` must resolve to a real file in
  `SMBSync2/src/main/assets/`. Plus an orphan-name check (warning rank,
  committed allowlist in `scripts/`, ratcheted down by deletions).
  MissingTranslation lint stays disabled — this gate, not lint, is the net.
- **S1 six locales move together**: a name added to EN exists in all 6 locale
  files in the same commit (value may be EN text marked TODO with written
  rationale); a name deleted disappears from all 6 in the same commit.
  Partial-locale merges are forbidden. Defer translations with rationale,
  never presence.
- **S2 keys are frozen**: the 8 hardcoded + 23 `@string`-indirected
  preference keys (including the typo'd `settings_smb_client_reponse_timeout`,
  which is load-bearing) are immutable identifiers. Regroup/restyle freely;
  rename only with a read-old/write-new shim + export-compat note in the same
  step. On first settings touch, mark every key-carrying string
  `translatable="false"`.
- **S3 help text per step, translations per milestone**: a step changing what
  a help topic describes updates `SMBSync2_Help_EN_<topic>.md` in that step;
  the 5 locale siblings are updated or deferred-with-rationale to a named
  milestone (M1 = first user-visible landing / 3.0-alpha; M2 = UX-simplified /
  3.0-beta; M3 = Material re-skin / 3.0). Asset pointers must ALWAYS resolve.
- **S4 screenshots**: no step ships a pointer to a nonexistent asset. The
  SD/USB selection PNGs are regenerated (EN mandatory) at the targetSdk-30
  step and at the first M3 milestone; all locale pointers made honest.
- **S5 changelog + version**: hold `versionName 2.55`/`versionCode 287` until
  the first user-visible behavioural landing (the targetSdk-30 step), which
  bumps to **3.0.0 / 288** and adds entries to `SMBSync2_Change_EN.md` +
  `_JA.md` (the missing 2.55 entry is recorded as known debt, not backfilled).
  Every subsequent user-visible landing bumps versionCode monotonically.
- **S6 privacy = permission truth**: every permission-affecting step updates
  `SMBSync2_Privacy_*.md` in all 6 locales in that step.
- **S7 aar strings port 1:1**: the Utilities aar's ~102 translated strings
  port under their existing names in all 6 locales (translations already
  exist inside the aar). Only collision: `app_name` stays app-owned. One
  family per concept (e.g. app `msgs_log_management_*` vs aar
  `msgs_log_file_list_*` — keep one, sweep the other from all 6).
- **S8 language-migration matrix**: the per-app-language step is done only
  when, for all 6 locales × {system-default, app-pref} × {cold start, in-app
  change, OS per-app change fg/bg}: tabs/menus, editor field-help, About
  WebView, settings headers, service notifications/logs, shortcuts all
  render correctly. Precedence (legacy pref vs per-app locale) is decided
  and documented. The `"(code)"` paren-format entries arrays are preserved
  byte-exactly or parsing migrates to `entryValues` in the same step.
  `locale`-in-`configChanges` removal is listed per activity.
- **S9 deletion hygiene**: every UI-removal step ends with strings swept from
  all 6 locales, layouts/menu XML removed, orphan allowlist updated,
  changelog bullet drafted. Strings consumed by surviving machinery (e.g.
  `msgs_terminate_application`, used by SyncService logging) are NOT
  deleted with their UI.

## Work queue — execute strictly in order

Resume protocol at session start: list phase branches
(`git branch --list 'phase*'`; if git mutations are permission-DENIED in this
session, use `git for-each-ref refs/heads/ --format='%(refname:short)'` or
`ls .git/refs/heads/` instead — NEVER fake progress), then `make check` +
`git log --oneline` against the queue below; continue from the first
incomplete step. Verify artifacts (APK, XML, `.verify/` logs), never commit
messages, when judging what's done.

**Git-restricted sessions**: if `git checkout/branch/commit` are denied
(session permission config), do the work in the worktree UNCOMMITTED, run
the full verify battery, present the diff + gate results, and report the
block — the work is resumable by a later session with git rights. NEVER
mark a step complete without its commit; never weaken or skip gates to
compensate.

### phase00-v2 — supersession housekeeping (`phase00-v2-docs`)

Do this FIRST, on a branch from `phase07-tests`, before phase08. Small but
blocking: this document supersedes the roadmap skill's remaining work queue,
and two constitutions currently disagree (a fresh session reading AGENTS.md
first re-imports superseded doctrine before reaching this queue).

- Commit `.opencode/plans/v2/` (this document + the dossier) to git — the
  perpetual re-run prompt must not be untracked work it itself governs.
- Add a V2 pointer to `AGENTS.md` ("the governing plan for modernisation
  programme 2 is `.opencode/plans/v2/MISSION_V2.md`"), superseding the
  roadmap-skill reference for NEW work; add a standing rule: **when a landed
  gate invalidates an AGENTS.md claim (e.g. the phase09 strings gate
  retiring "nothing catches locale drift except docs-reviewer"), the
  AGENTS.md text is updated in the same commit**.
- Add a supersession note to
  `.opencode/skills/modernise-roadmap/SKILL.md` (its Kotlin "optional and
  late" doctrine is superseded by phases 13-16's oracle-first conversion
  waves; its targetSdk-36 horizon by this queue's STOP-at-33 posture).
- DoD: `make verify` green; docs-reviewer pass on the doc diff.

### phase08 — release signing + apksigner gate (`phase08-signing`)

The motivating pain: Play Protect blocks installs of the debug-cert build.
Fix the signing pipeline FIRST (zero prerequisites, zero behaviour risk).

- Add a `signingConfigs.release` driven ONLY by env vars
  (`SMBSYNC2_KEYSTORE`, `SMBSYNC2_KEYSTORE_PASSWORD`, `SMBSYNC2_KEY_ALIAS`,
  `SMBSYNC2_KEY_PASSWORD`); absent vars ⇒ release stays UNSIGNED (never falls
  back to the debug cert). Keystore files live outside the repo;
  `.gitignore` guards; `doctor.sh` asserts no keystore is ever tracked.
- Keystore generation guidance (RSA 2048+, validity ≥25y, offline backup) is
  recorded in `.audit/triage.md` — losing the key bricks update-in-place.
- Extend `scripts/verify.sh` with a release layer: when signing env is
  configured, `assembleRelease` + `apksigner verify --verbose` asserting
  **v1 AND v2 AND v3 present** (minSdk 21: API 21-23 devices install only
  via v1 JAR signing — one "cleanup" away from silent install-death on the
  app's own floor; AGP keeps v1 while minSdk < 24 — the gate guards it) and
  **signer cert ≠ Android Debug**; when not configured, print a
  clearly-labelled SKIP line (recorded downgrade, never silent). Debug
  builds legitimately keep the debug cert — assert on release artifacts
  only.
- Same release-layer commit: verify.sh gains an **aapt2-badging assertion**
  pinning `targetSdk` and `minSdk` from the built APK (today: 29/21) — the
  anti-ride-along gate enforcing "SDK changes are their own phase, never a
  passenger"; it is re-pinned deliberately inside phases 27/28/29, and
  nowhere else.
- Signing env vars are never echoed into build logs or .verify/ output.
- Do NOT touch minify (R8 is phase25; `proguard-rules.txt` doesn't exist yet).
- DoD: verify green (release layer labelled when skipped); a locally
  release-signed APK passes the apksigner assertions; Play Protect install
  attempt manually noted in the step report (expect improvement; residual
  "unsafe app" prompts on self-builds are a Play Protect heuristic fact —
  "Install anyway" is the designed escape; NEVER recommend disabling Play
  Protect globally; use `adb install` for dev iteration).

### phase09 — strings gate + live locale-bug fixes (`phase09-strings`)

- Implement S0 in `scripts/verify.sh` (name parity, placeholder parity,
  asset-pointer resolution, orphan allowlist warning).
- Fix the five live bug classes found by the audit (in the same commit set):
  1. `values-{fr,ru,zh}` About→Change pointers at `*_string_resource.xml:10`
     reference nonexistent `SMBSync2_Change_{FR,RU,ZH}.md` (empty About tab
     in 3 locales) — repoint to the EN file (IT's pattern) with rationale.
  2. `values-fr:176-189` SD/USB screenshot pointers target nonexistent
     `_FR.png` — repoint to `_EN.png` (matches IT/RU/ZH).
  3. `en_string_resource.xml:597`
     (`msgs_mirror_confirm_archive_date_time_from_file_confirm`,
     formatted="false") lost both `%s` placeholders — EN users get no
     date/filename interpolated (`ActivityMain.java:5453` formats 2 args);
     fix EN to match JA; sweep the other 4 placeholder-drift strings
     (`:789` + 3 more — find via the new gate).
  4. `msgs_help_sync_task_picture_file` points at nonexistent
     `SMBSync2_Help_EN_task_picture.md` — remove the pointer string + its
     call sites or restore the asset (decide from usage).
  5. Seed the orphan allowlist with the 83 known-orphan names (the gate
     proves the count; deletions in later steps ratchet it down).
- DoD: verify green including the new gate (prove it red-first on a scratch
  mutation); no behaviour change beyond the EN message fix + pointer repairs.

### phase10 — classpath modernisation (`phase10-classpath`)

Commit 1 — AndroidX refresh (compileSdk STAYS 34; recyclerview stays 1.3.2 —
1.4.0 demands compileSdk 35; defer; doctor.sh/CI platform pins move only if
compileSdk ever changes — not in this step):
- `androidx.appcompat:appcompat:1.2.0 → 1.7.1`,
  `com.google.android.material:material:1.2.1 → 1.13.0`,
  `androidx.fragment:fragment:1.2.5 → 1.8.9`,
  `androidx.recyclerview:recyclerview:1.1.0 → 1.3.2`,
  `androidx.core:core` → pin explicitly at the transitive version
  (1.13.0) — phases 12/29 rely on it; undeclared-dependency fragility is
  not acceptable,
  viewpager 1.0.0 unchanged.
  Rationale pinned: the late-2026 line (appcompat 1.8+, material 1.14+,
  fragment 1.9+) requires minSdk 23 — blocked at 21 (see dossier); a minSdk
  raise is a separate decision (Backlog), never a rider.
- Expect a lint-baseline re-derivation decision (engine sees new API
  surface) — reviewed regeneration per the phase05 protocol, delta
  documented in the commit message.
- Device smoke mandatory (theme-resolution deltas).

Commit 2 — Maven-ise the bit-identical jars (zero behaviour delta, verified
sha256-equal to their Central twins):
- `libs/jcifs-2.1.39.jar` → `org.codelibs:jcifs:2.1.39` with **mandatory
  excludes** of its POM's `org.slf4j:slf4j-api` and
  `org.bouncycastle:bcprov-jdk18on` (both collide with in-repo pins; the
  in-repo real-package `org.slf4j` stub is the permanent decision —
  slf4j-android would lose the log-file funnel).
- `libs/metadata-extractor-2.19.0.jar` → `com.drewnoakes:metadata-extractor:2.19.0`.
- `scripts/lib-fingerprints.txt` regenerates via
  `scripts/update-lib-fingerprints.sh` IN THE SAME COMMIT (jar lines drop;
  the gate must stay green).
- `MarkDownJ_0.4.jar` stays a files() pin this programme (Central artifact is
  POM-only; rationale recorded in `.audit/triage.md`; a commonmark-java swap
  is a product/docs-reviewed change — Backlog).

### phase11 — IPC surface hardening (`phase11-ipc`)

Decision (made; challenge only with user consent): the documented external
sync-trigger API (`ACTION_START_SYNC` via `ActivityIntentHandler`) is a real
product feature (Tasker/MacroDroid) — KEEP it, explicitly
`android:exported="true"`. Everything unintended closes:

- `ActivityIntentHandler`: add explicit exported; REMOVE the stray
  `CATEGORY_LAUNCHER` (duplicate drawer icons).
- `SyncReceiver` split: a second NON-exported receiver for the private
  scheduler actions (`ACTION_TIMER_EXPIRED`, `ACTION_SET_TIMER*`); the
  system-actions receiver keeps BOOT/TIME/PACKAGE_REPLACED (system senders
  reach unexported receivers — boot keeps working). Retire the static
  `Context`/`GlobalParameters`/`ArrayList` fields in the same commit (do not
  transplant the antipattern into two receivers).
  [LANDED phase11 with the orientation refined: SyncReceiver KEPT the
  private scheduler actions (so in-flight alarm PendingIntents — keyed on
  component+action — and all explicit senders keep resolving unchanged:
  zero missed ticks, zero retargets), and the NEW SystemEventReceiver took
  the system actions. Same closure, better continuity.]
- **Explicit-sender retarget sweep**: grep EVERY `setClass(..., SyncReceiver
  .class)` / explicit-intent sender (at least `ScheduleUtil.java:596-600`
  — plain explicit broadcasts bypass intent filters, so post-split they
  deliver to the public receiver whose handler moved) and retarget them to
  the correct receiver in the same commit.
- Alarm PendingIntent identity: retarget in-flight alarm PIs to the
  surviving receiver class in the same commit (or accept and document one
  missed schedule tick on upgrade — a reviewed softening, recorded in the
  commit message).
- Result/query broadcasts (`SYNC_STARTED/ENDED`, `REPLY_SYNC_TASK` — task-
  name enumeration to any app): pin via `setPackage()` or retire with the
  third-party query flow (decide from help-asset intent docs
  `SMBSync2_Help_EN_*.md` — if a documented consumer exists, keep + gate with
  a signature permission; else close).
- `ShortcutAutoSync`/`ShortcutMakeAutoSync`: **DEVIATION, user-approved
  (phase11, 2026-12-03): stay `exported="true"`.** The plan's original
  "explicit-component shortcut intents survive unexported" premise was
  factually inverted — the LEGACY shortcut protocol activates shortcuts
  via a launcher-uid `startActivity` on the embedded explicit component,
  which unexported blocks (SecurityException); CREATE_SHORTCUT pickers
  likewise require exported resolution. Flipping would break
  legacy-created auto-sync shortcuts; the exposure is low (tap flow shows
  a suppressible confirm dialog). Do not "harden" these back without
  re-opening this decision; revisit only when the shortcut UX is
  redesigned (phase30+).
- DoD: `make verify` green; manifest diff reviewed by security lens;
  no locale-visible changes.

### phase12 — PendingIntent/receiver landmines (`phase12-pintent`)

Mechanical defusing BEFORE the SDK ladder (crashes the moment targetSdk hits
31/34):

- `FLAG_IMMUTABLE` on every `PendingIntent.get*` constructor (enumerate ALL
  live sites — SyncReceiver.java:214/240/253, NotificationUtil.java:69-70/274
  plus any grep finds; audit said 7 constructors, count at step time). All
  are fixed-component: immutable is safe.
  [LANDED phase12: 5 live sites, not 7 — the audit's extra 2 were commented-out
  code (ShortcutMakeAutoSync.java:67, ActivityMain.java:5554), left untouched.
  FLAG_IMMUTABLE is SDK>=23-guarded (minSdk 21) via a small piFlags() helper in
  each touched class; the 2 UnspecifiedImmutableFlag pins for the SyncReceiver
  sites were drained from scripts/lint-baseline.xml in the same commit.]
- `ContextCompat.registerReceiver(..., RECEIVER_NOT_EXPORTED)` for the
  runtime receivers at SyncService.java:118/126 (androidx.core 1.13 arrives
  transitively with the phase10 appcompat bump — the reliance is this
  step's recorded rationale; note the dependency is TRANSITIVE until pinned,
  so phase10 should pin `androidx.core:core` explicitly).
- DoD: verify green + device smoke; zero behaviour change at targetSdk 29.

### phase13 — Kotlin floor (`phase13-kotlin`)

- Root `build.gradle`: `classpath "org.jetbrains.kotlin:kotlin-gradle-plugin:2.3.20"`
  (2.2–2.3 band brackets Gradle 8.10.2 + AGP 8.7.3; pin ONE version).
- Module: `apply plugin: 'org.jetbrains.kotlin.android'`;
  `kotlinOptions { jvmTarget = '1.8' }` (MUST match the Java
  `VERSION_1_8` pins — Gradle 8 validation mode errors on mismatch; do NOT
  lift both to 17 here — that re-dexes the world and widens blast radius).
- `gradle.properties`: `kotlin.code.style=official`.
  Dependencies: explicit `implementation
  platform('org.jetbrains.kotlin:kotlin-bom:2.3.20')` to silence stdlib
  alignment noise from material/appcompat POMs.
- `.gitignore`: add `.kotlin/`.
- **Gate widening in the same commit** (silent-skip doctrine): verify.sh
  format-gate regex `^SMBSync2/src/main/java/.*\.java$` → `\.(java|kt)$`
  (keep `.kt` files under `src/main/java` so layer detection matches);
  ktlint lands as a delta-ratchet (new files only, no mass churn). Detekt is
  deferred to Backlog (needs a reviewed baseline).
- Prove the pipeline by converting exactly ONE trivial pure file:
  `JcifsException` (41 LOC, no Android imports). Nothing else.
- DoD: full verify green incl. the full pre-existing suite unchanged;
  lint-baseline re-derivation decision if Kotlin checks activate;
  device smoke (stdlib dexes in).

### phase14 — wave-2 oracles (TESTS ONLY, no conversion yet) (`phase14-oracles`)

Land the behaviour-freeze evidence everything later depends on. All pure
JVM, no refactor needed for the DTO members (only SyncThread filter helpers
wait on the engine decoupling — Backlog):

- `JcifsFile` (98% untested today — the "facade is covered" claim was
  FALSE): URL-derived getters, SMB1-`close()` no-op dispatch,
  `renameTo` null-guard message, level predicates.
- `RemoteAuthInfo`: defaults/accessor oracle (zero tests exist today).
- DTO cluster: `SyncHistoryItem`, `SyncMessageItem`, `SyncRequestItem`
  (queue capacity/overflow), `ScheduleItem` (serialize-roundtrip clone).
- `SyncTaskItem` (the hazard nucleus): ObjectStreamClass field-name pin
  asserting `"syncTasｋGroup"` (U+FF4B fullwidth-k, SyncTaskItem.java:43)
  survives conversion VERBATIM; `serialVersionUID == 1L` pin; `isSame()`
  differential table (equal → true; each discriminating field group → false;
  `isChecked` mutation → still true).
- `:Notify` process boundary inventory: which Serializables cross via
  Bundle/Intent; pin serialVersionUIDs on each before any conversion touches
  them.
- Stage-A prep oracles may land here too (MiscUtil.convertRegExp filter-
  compile table, StringUtil timestamp formats, Base64Compat differential vs
  java.util.Base64 incl. NO_WRAP, ThreadCtrl state table) — phase15 demands
  them; landing early is fine.
- DoD: every oracle red-first against a mutation; test gate green with the
  grown count; NO production code changes in this step.

### phase15 — Kotlin conversion wave 1: the jcifs facade (`phase15-kt-jcifs`)

- Convert `RemoteAuthInfo` → `JcifsUtil` → `JcifsAuth` → `JcifsFile`
  (JcifsException already proved in phase13). Callers stay Java — Kotlin
  classes are ordinary classes to javac.
- Plain classes only; NO data classes anywhere in this programme without a
  per-case equality audit (auto-generated equals would silently diverge
  from `isSame()`/serialisation semantics).
- DoD: ALL pre-existing tests pass UNCHANGED (additions-only rule on
  src/test); verify green; device smoke.

### phase16 — Kotlin conversion wave 2: DTOs (`phase16-kt-dtos`)

- Convert `ScheduleItem`, `SyncHistoryItem`, `SyncMessageItem`,
  `SyncRequestItem`, `FileLastModifiedTimeEntry`, then `SyncTaskItem` LAST
  (it has the runway: its pins landed in phase14).
- Keep `Serializable` + `Cloneable` contracts exactly; the fullwidth-k
  identifier is preserved byte-for-byte (the ObjectStreamClass pin test
  catches any "cleanup" — do not rename it, ever).
- `SyncRequestItem` keeps its `ArrayBlockingQueue` field.
- [phase15-review standing rule for inherited files:] upstream-authored
  files carry a per-file MIT notice — CONVERSIONS CARRY IT FORWARD (do
  not strip on Java→Kotlin swap; wave-2 DTOs all carry it). Phase06
  clean-room files have none to carry.
- [phase15-review nullability rule:] audit EVERY Kotlin conversion's
  public params against the Java callers' null reachability — a
  non-null param mints an Intrinsics boundary NPE the Java surface
  never had (phase15's analyzeNtStatusCode `un` crash was the case
  study: guest-auth null username, NPE inside catch handlers).
- DoD: oracles unchanged and green; serialisation round-trip against
  pre-conversion fixtures; device smoke. A test-source NO-SOURCE blip at
  any point is a RED to fix — never a flag to pass.

### phase17–24 — the Utilities-aar staged port (jetifier exit)

The 221-class support-era black box (themes, dialogs, widgets, SAF, crypto,
zip) becomes in-repo source, one cluster per step, so jetifier can die and
M3 becomes possible. The aggregate used-surface census, stage boundaries,
and LOC estimates are in the dossier; per-class call-site heat is derived
at stage time (javap/grep census, committed into the step's notes).

**STANDING RULES for every stage below:**
- **Same-FQCN atomic cluster swap**: port the cluster to source under the
  SAME package, strip the classes from the aar via
  `scripts/repackage-utilities-aar.sh`, regenerate
  `scripts/lib-fingerprints.txt` — source-add + aar-strip + fingerprints in
  ONE commit. NEVER introduce parallel packages (the phase06 ICCE lesson:
  duplicate classes shadow by dex order and no build gate sees it).
- **Edge sweep before each strip**: javap-sweep the REMAINING aar bytecode
  for references to stripped FQCNs; zero refs required (stripping a class the
  surviving aar calls = runtime NoClassDefFoundFoundError, not a build
  error). Cluster boundaries in the dossier respect known edges
  (e.g. CommonDialog references support-era Fragment).
- **Binary-compat discipline**: ports keep public field access, method
  descriptors, and pinned `serialVersionUID`s (aar classes serialise into
  user data — EncryptUtil's key-derivation/output format is load-bearing
  in exported profiles).
- **Ported classes extend the ANDROIDX parents** (not the support parents
  jetifier rewrites per-build). `android.preference` parents stay as-is
  until phase32.
- Per-stage test/device gates are named below — honour them exactly; where
  a stage is device-gated, no amount of JVM testing substitutes for T1 smoke
  with a labelled T3-UNVERIFIED row for hardware-dependent behaviour.

#### phase17 — Stage A′: pure-Java leaves (`phase17-util-leaves`)

Port (all javap-verified support-free, most under new oracles from
phase14): `NotifyEvent` (ctor takes Context — keep the param unused-by-logic
so JVM tests can pass null), `ThreadCtrl`, `CallBackListener`, `StringUtil`,
`MiscUtil`, `Base64Compat`, `SystemInfo`, `ZipFileListItem`,
`CommonGlobalParms` (field-compatible; `GlobalParameters` extends it),
`ThemeUtil` + `ThemeColorList` (unlocks M3 prep), `SerializeUtil`.
Plus **EncryptUtil as a v9-compatible clean-room port**: same algorithm
(PBEWITHSHAAND256BITAES-CBC-BC, fixed salt, IV=MD5(key), time-prefix), same
format — proven by **committed v9 ciphertext fixtures** produced by the
current aar implementation (self-round-trip is a tautology — do not count
it as evidence) and a wrong-key/wrong-iv negative set. The AES-GCM redesign
is phase26; this port is behaviour-neutral by construction.
DoD: oracles + fixtures green; verify green; device smoke.

#### phase18 — Stage B: SAF cluster (`phase18-util-saf`)

Port `SafFile`, `SafManager`, `LocalMountPoint`, `DirectorySelectPreference`.
Pure-string helpers get JVM oracles (`getUuidFromUri` etc.); the
DocumentsProvider surface is device-gated (T1 smoke + T3 row for physical
SD/USB: UNVERIFIED without hardware). **This stage is a HARD GATE before
the targetSdk-30 step** — the storage rework requires OWNING SafManager.

#### phase19 — Stage C: resources exfiltration (`phase19-util-res`)

Move into app res: the 3 themes (`Main`/`MainLight`/`MainBlack`), spinner
styles, `common_*`/`context_button_*`/dialog layouts + drawables, and the
aar's ~102 strings in all 6 locales under their EXISTING names (S7).
EXCLUDE the aar's bundled support-era appcompat styles/drawables (`abc_*`,
`Theme_AppCompat*`) — they die with the aar. Locale parity gate (S0) must
be green. Lint-baseline re-derivation expected (UnusedResources reflow).
Device smoke + visual spot-check all 6 locales.

#### phase20 — Stage D: dialog cluster (`phase20-util-dialogs`)

Port `CommonDialog` (the 377-call-site heavyweight — split into 2-3
sequential sub-branches if review demands), `MessageDialog(App)Fragment`,
`ProgressBarDialogFragment`, `ProgressSpinDialogFragment`,
`FileSelectDialogFragment`, password-input machinery, `DialogBackKeyListener`,
writing directly against `androidx.fragment`. Device smoke per sub-step.

#### phase21 — Stage E: log cluster (`phase21-util-log`)

Port `CommonLogUtil/Writer/Adapter/Item` +
`CommonLogFileListDialogFragment`; app subclasses (`Log/LogUtil.java:32`,
`Log/LogFileListDialogFragment.java:44`) reparent to the in-repo classes in
the same commit. Device smoke (log dir round-trip: write, list, view, share).

#### phase22 — Stage F: widgets + strays (`phase22-util-widgets`)

Port `NonWordwrapTextView/Button` (XML-inflated in ~12 layouts + their
-land/-large twins), `CustomViewPager`+Adapter (VIEWPAGER2 DECISION lives
here: adopt `ViewPager2` + `TabLayoutMediator` or stay v1 — decide on
evidence, record it), `CustomSpinnerAdapter` (protected surface for
`AdapterWifiOption`), `CustomTextView`, `TreeFilelist{Item,Adapter}`,
`ContextButtonUtil`, `CustomContextMenu`, plus strays
(`NsdSmbNameResolution`, `ShellCommandUtil`, `ContentProviderUtil`).
Device smoke.

#### phase23 — Stage G: zip engine swap — ATOMIC (`phase23-zip4j`)

ONE commit, or not at all (duplicate-FQCN trap: aar's nested
`zip4j-1.3.2-mod-01.jar` + `juniversalchardet-1.0.3.jar` share packages
with their Maven successors): swap to `net.lingala.zip4j:zip4j:2.11.6`
(exact pin — the maintained 2.x terminus on Central; no 3.x exists) +
`com.github.albfernandez:juniversalchardet:2.5.2` (exact pin), strip the
embedded jars
from the aar, port `ZipUtil`/`BufferedZipFile` (rewrite of its hand-rolled
EndCentralDirRecord internals — highest-risk class in the port), migrate
`SyncThreadSyncZip`'s 1.x call sites (the app WRITES AES-encrypted zips —
java.util.zip is not a substitute), fingerprints regen. Stay on zip4j
2.11.6 (bytecode level) while jvmTarget is 1.8. The strip census also
drops the dead `ImageViewTouch-1.0.1-Mod.jar` (referenced only by the aar's
own ExtendImageViewTouch, which no app code touches).
Evidence bar (JVM, all in-commit): std + AES128 + AES256 write→read
round-trips incl. wrong-password exception TYPE the sync thread catches;
`detectFileNameEncoding` fixture (committed Shift_JIS zip);
`DEFAULT_ZIP_FILENAME_ENCODING=="UTF-8"` pin; dos-time edge oracle;
cross-tool read-back (zip4j AND java.util.zip) of ported ECR output;
old-writer→new-reader AND new-writer→old-reader fixtures (user archives are
the real payload). Device smoke on an archive-sync task.

#### phase24 — Stage H: jetifier exit (`phase24-jetifier-exit`)

Delete both aar pins (`noslf4j` + pristine regen source), flip
`android.enableJetifier` OFF, swap `bcprov-jdk18on-1.87_strip.jar` for
vanilla `org.bouncycastle:bcprov-jdk18on:1.87` from Maven (the strip existed
ONLY for the jetifier MRJAR crash — its cause dies here), repurpose the
fingerprints gate as an emptiness/allowlist assertion (guards against silent
binary re-introduction — keep the gate, never delete it). Optional follow-on
commit (same branch, its own rationale): flip `nonTransitiveRClass=true` +
`nonFinalResIds=true` to AGP-8 defaults.
Zero-aar-names assertion: the strings orphan check confirms no aar-only
resource name remains. FULL-layer device walkthrough (every tab, dialog,
SD/USB path). Lint-baseline re-derivation likely.

### phase25 — R8/release hardening (`phase25-r8`)

NOW keep-rules are written against the final code shape (after the aar port —
doing R8 earlier means authoring keeps for bytecode you're about to delete):

- Create the referenced-but-nonexistent `proguard-rules.txt`;
  `minifyEnabled true` + `shrinkResources` for release. Conservative keeps:
  `BuildConfig` (FileProvider authority reads `APPLICATION_ID`), AIDL
  stubs, all Serializable DTOs crossing the `:Notify` boundary, `org.slf4j.*`
  (jcifs binds via LoggerFactory), **`org.bouncycastle.**` with
  `-keepnames`** (BC's reflective algorithm registry — `PBEWITHSHAAND256
  BITAES-CBC-BC` for the retained v9 credential read path, `jcifs.util.Crypto`'s
  `new BouncyCastleProvider()` for SMB1/NTLM MD4 — breaks under full-mode
  renaming, stranding credential decryption AND SMB1 logons),
  `jcifs.**` v1, reflection sites
  (`CommonUtilities.java:565-574`, `SyncTaskEditor.java:2595-2607` use
  hidden-API `StorageManager.VolumeInfo`), `javax.security.auth.**`.
  [EXECUTED phase25 with one evidence-backed deviation: `-keepnames`
  proved INSUFFICIENT — it permits shrinking, R8 removed BC's entire
  string-loaded `$Mappings` registry (intermediate build 2), and the
  on-device drills failed red-first with `NoSuchAlgorithmException: MD4`
  (SMB1/NTLM) + `ClassNotFoundException: AES$Mappings`; the v9 PBE path
  masked the breakage via the PLATFORM's repackaged BC. Landed FULL
  `-keep org.bouncycastle.**` — the conservative direction this step's
  own posture clauses dictate. See proguard-rules.txt + the dossier's
  amended item 6 for the evidence. The BC-keep narrowing decision is
  recorded in proguard-rules.txt (also mirrored at the phase26 bullet).]
- Complete the release verify layer: assembleRelease + apksigner (v1+v2+v3,
  cert≠debug) + **minified-APK device smoke** (R8 breakage hides from unit
  gates; runs in the signing-env-conditioned release layer, not the
  every-step full layer). DoD row: the minified build **decrypts a v9
  ciphertext fixture on device** (proves the BC registry survived R8).
  Consider `-dontobfuscate` for the first release if the device
  walkthrough finds anything — obfuscation off is a cheaper posture than a
  broken crypto path.
- DoD: signed minified release APK installs + launches + completes a sync on
  device; release layer green in verify.

### phase26 — credential store v10 (`phase26-credstore`)

The single, ONE-STEP credential-store migration (Random→SecureRandom new-key
generation + key rotation + export-encryption hardening + app-password hash
+ AES-GCM format — never touch the credential format twice):

- **AndroidKeyStore tiering is the riskiest axis — the migration matrix
  must cover all three tiers on emulator before any code lands**:
  API 21-22 (pre-`KeyGenParameterSpec`, `KeyPairGeneratorSpec`-era
  behaviour — decide and document the tier's fate), API 23-27 (PKCS1
  wrap path via `KEY_PARE_CREATE_VERSION` routing,
  `KeyStoreUtil.java:156-199`), API 28+ (OAEP). The re-wrap decrypts with
  the OLD key in the OLD padding mode chosen by the recorded version
  marker — a rotation that unconditionally emits OAEP keys strands every
  pre-28 device (alias `SMBSync2`, Constants.java:61; the version marker
  rides SharedPreferences `KEY_PARE_CREATE_VERSION_KEY`).

- New in-repo crypto (replacing the phase17 ported-but-compatible
  EncryptUtil algorithms): AES-256-GCM, random IV prepended, key from
  AndroidKeyStore-wrapped SecureRandom material. No PBE, no fixed salt, no
  MD5-IV. Riding this step (phase25-review hook, recorded in
  proguard-rules.txt on the BC keep): v10 does NOT free the full BC keep —
  the v9 BC-based read path stays alive for old data, so PBE-with-BC
  remains a registry consumer; re-narrow `-keep org.bouncycastle.**` only
  when the v9 read path ITSELF is retired (a deliberate legacy-data-
  extinction decision), re-proven by the release-layer rows (dex census +
  MD4 drill). Do not narrow at phase26.
- Profile format `PROF 9 → PROF 10`: extend ALL THREE reader ladders
  (import lines `SyncTaskUtil.java:5761-5769`, internal decrypt
  `:5840-5859`, filename selection `:5797-5813`) in one commit; route by
  recognisable version prefix, never by ciphertext sniffing; keep the v9
  BC-based read path alive for old data; write a v9-format safety copy
  before migration (old binaries silently skip unknown versions — downgrade
  must lose nothing).
- Key re-wrap: existing keystore-wrapped random passwords decrypted once and
  re-wrapped under a freshly SecureRandom-generated key. Null-on-failure
  facade contract preserved (save paths abort on null — pin it in a test).
- Export hardening (premise corrected by audit): export encryption is
  ALREADY default-true and whole-line (covers SMB username+password AND
  zip password, `SyncTaskUtil.java:8551-8560`); the exposure is the
  user-opt-OUT path (`GlobalParameters.java:578` default; opt-out checkbox
  UI + pref write at `SyncTaskUtil.java:705-751`) writing plaintext to
  shared storage. Close it: unencrypted export becomes an explicit,
  loudly-warned opt-out with destination-awareness (shared storage
  warning); consider stripping credentials from unencrypted exports
  entirely (re-entry on import). Import accepts PROF 1–10.
- App-password hash: salted SHA-256 (or PBKDF2) + real throttle counter,
  migrated in the same pass. [EXECUTED phase26 as PBKDF2-HMAC-SHA256
  120k; phase26-review TIER FIX: PBKDF2WithHmacSHA256 is ABSENT on
  API 21-25 Conscrypt (probed live on the API-21 emulator), so the
  SHA256-only store silently degraded those tiers — records are now
  PRF-TAGGED with a SHA1 120k fallback leg verified on the tagged
  PRF, and the on-device drill row
  appPasswordPrf_adaptsPerTierAndVerifies witnesses the adaptation
  + throttle trip per tier; details in AGENTS.md.]
- Management-dir privacy note (folded here): the world-readable default
  `/storage/emulated/0/SMBSync2` (history/messages/result logs carry paths,
  IPs, hostnames — usernames masked, passwords never logged) relocates to
  app-scoped storage in phase27's storage rework; this step records the
  decision + updates Privacy ×6 (S6) for the export-destination change.
- Precondition oracles: committed v9 fixtures (from phase17) decrypt under
  the dual reader; v9-safety-copy downgrade drill passes; extract the pure
  profile codec (`convertToCodeChar/SpecChar` + field-array builder) with
  golden-line fixtures BEFORE the v10 change.
- DoD: full migration matrix green on emulator (fresh install, upgrade-from-
  v9 with real generated fixture data, export/import both formats,
  **per-tier rows: API 21/22, 23-27, 28+**);
  security-reviewer sign-off explicit on the crypto diff.

### phase27 — targetSdk 30: scoped storage (`phase27-sdk30`)

On OWNED SAF code (phase18 was the hard gate). Hybrid decision (locked):
**MANAGE_EXTERNAL_STORAGE** for the primary volume (personal sideload — Play
policy is irrelevant; a SAF-everywhere rework would cost ~15 file-op sites
across 5 engine classes + binder-per-node perf on bulk two-way sync), SAF
retained for SD/USB (already the architecture).

- Manifest: add `MANAGE_EXTERNAL_STORAGE`; `maxSdkVersion="29"` on the legacy
  READ/WRITE pair; DELETE `requestLegacyExternalStorage` (inert and
  misleading at 30).
- Grant flow: `Environment.isExternalStorageManager()` check →
  `Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` deep-link with
  rationale dialog; keep the ≤29 runtime flow era-guarded.
- Relocate SAF-side temp/cache roots off `Android/data/<pkg>` (visibility
  collapses at 30) to `getExternalFilesDirs()[n]/cache` on the same volume.
- Fold in the management-dir relocation: default mgt dir
  (`GlobalParameters.java:650-652`, `/storage/emulated/0/SMBSync2`) moves
  to app-scoped external storage with a one-time migration of history/
  messages/lflm/result-log files (export/import is the user fallback);
  Privacy ×6 updated. (Personal-sideload MANAGE_EXTERNAL_STORAGE means the
  old world-readable location is no longer the only option — the app-scoped
  dir is invisible to other apps, the log-share FileProvider path survives
  via narrowed roots.)
- Narrow the FileProvider (`file_provider_paths.xml` external-path "." +
  root-path /storage/ today): explicit per-purpose roots; the meta-data key
  STAYS `android.support.FILE_PROVIDER_PATHS` (androidx looks up the legacy
  string — do not "fix" it).
- Docs: Privacy ×6 (S6), help storage topics, SD/USB screenshots (S4).
- Lint-baseline re-derivation decision if the lift activates new checks
  (ScopedStorage et al.) — reviewed regeneration, delta documented.
- **This is the first user-visible behavioural landing: bump to
  versionName 3.0.0 / versionCode 288 + changelog EN/JA (S5).**
- DoD: verify green; T2 scripted rows (appops grant state, FGS start);
  **T3 UNVERIFIED without hardware: internal↔SMB two-way sync incl.
  archive/zip/move tasks, physical SD/USB SAF, reboot persistence** —
  the SMB-wire-regression warning from phase06 is discharged HERE, and the
  step is not "trusted" until a real-share sync is witnessed. A
  containerised Samba on the host network is an acceptable substitute for a
  NAS.

### phase28 — targetSdk 31: alarms + FGS starts (`phase28-sdk31`)

Exported-manifest and PendingIntent work already landed (phases 11–12);
what remains:

- `SCHEDULE_EXACT_ALARM` declaration + in-app rationale flow
  (`ACTION_REQUEST_SCHEDULE_EXACT_ALARM`), with `setAndAllowWhileIdle`
  fallback when exact is denied (Android 14 stopped pre-granting it).
- Background-FGS-start fallback for the alarm→`startForegroundService` path
  (alarm broadcasts get no while-in-use exemption at 31): try/catch already
  swallows the crash today, silently killing scheduled syncs — replace the
  swallow with an expedited-WorkManager enqueue or accept + document, and
  verify the fallback FIRES (T2: `dumpsys alarm` + FGS start under doze).
- Audit `START_STICKY` (sticky-resumed syncs are semantically wrong; consider
  `START_NOT_STICKY` — behaviour change, decide in-step, device-verify).
- DoD: verify green; scheduled sync fires screen-off on emulator (T2);
  boot-restart + shortcut + external-intent syncs pass.

### phase29 — targetSdk 33: notifications + per-app language (`phase29-sdk33`)

- `POST_NOTIFICATIONS` runtime grant folded into first-run AND the
  schedule-enable path; denial is survivable (syncs run, silently) —
  verify both branches.
- Fix the notification-channel delete+recreate-every-launch behaviour
  (wipes user importance settings — NotificationUtil.java:101-138).
- Lint-baseline re-derivation decision if the lift activates new checks
  (POST_NOTIFICATIONS, receiver-flag checks) — reviewed regeneration.
- Per-app language via `AppCompatDelegate.setApplicationLocales` (appcompat
  1.7.1 satisfies the floor): strip `locale` from `android:configChanges`
  on androidx activities (list per activity in the commit), retire the
  per-component `attachBaseContext` wrapping, precedence decision
  documented (S8 matrix is the DoD — 6 locales × system/app-pref ×
  cold-start/in-app-change/OS-change × all surfaces, incl. service-side
  strings and help-md pointers). Framework-preference screens (until
  phase32) keep the legacy shim — documented.
- DoD: verify green; T2 rows: `cmd locale set-app-locales` ×6 + relaunch +
  process-alive; `pm grant/revoke POST_NOTIFICATIONS` + `dumpsys
  notification` both ways.

STOP after 33. targetSdk 34 (dataSync FGS type plumbing) is cheap WHEN
FORCED — Backlog. 35+ (6-hour FGS timeouts) is a redesign conversation, per
roadmap.

### phase30 — UX consolidation (`phase30-ux`)

First UX pass (structural deletions; M3 visual polish comes later — delete
surfaces BEFORE re-skinning them). Every item deletes across all 6 locales
(S1/S9) and updates the changelog draft (S5):

1. Collapse the 20-item overflow menu (`menu_top.xml`): battery-optimization,
   system-info, USB-UUID, DB-maintenance, add-shortcut, select-storage move
   into Settings/About; keep Sync/Schedule/Execute as actions.
2. Retire the kill-process UX: remove `menu_top_kill`; replace
   `ActivityNotification`'s ring+vibrate+`killProcess` dance with
   notification-channel semantics (keep `msgs_terminate_application` — the
   service log still uses it).
3. Merge History + Message tabs (heavy overlap; frees a tab + 19 context
   buttons).
4. Replace long-press-select + bottom context-button strips with the standard
   contextual-action pattern ( biggest discoverability win; largest touch
   surface — may split into 2 sub-branches).
5. Consolidate the 4 progress-feedback mechanisms into one component.
6. About dialog → single scrollable page (kill the nested tab-pager).
7. Drop dead weight: 18 orphaned drawables, dead menu paths, the
   `layout-large` bucket (pre-v13 relic) file-by-file as screens are touched.
- **Credential-surface hygiene rides the re-skins (audit round-3)**:
  FLAG_SECURE on every credential/password dialog as it's touched
  (`ApplicationPasswordUtil` dialogs, `ActivityPasswordSettings`,
  export-password prompts); autofill/IME hints (`autofillHints`,
  `IME_FLAG_NO_PERSONALIZED_LEARNING`) on password fields; the merged
  History view's copy-to-clipboard path (`ActivityMain.java:3856-3863`
  exfiltrates paths/IPs to the global clipboard) gets a sensitivity review.
- DoD: parity gate green; orphan allowlist ratcheted (record the delta);
  device walkthrough of every affected screen.

### phase31 — editor promotion (`phase31-editor`)

The single largest UX item: `SyncTaskEditor` (6,188-line DialogFragment with
nested folder-editor dialogs and land/large triplication) becomes a real
full-screen editor (tablet-safe, modern soft-input handling). Dialog→screen
promotion with the existing fields/flows preserved; `layout-land`/
`layout-large` twins collapse to responsive layouts as touched. Own phase,
no riders. Credential fields (SMB user/password) gain FLAG_SECURE + autofill
hints as they're promoted. (phase30-review security note: phase30's
ride-along already added autofill/IME hints to the editor's password
layouts — `edit_sync_folder_dlg_zip.xml` + SMB twins, all 3 layout
buckets — but FLAG_SECURE was NOT applied to the host dialog; the
editor promotion owns closing that gap, it must not survive the
rewrite.) DoD: full task-creation/editing walkthrough on
emulator + phone + tablet AVDs; 6-locale spot check on editor help pointers.

### phase32 — settings modernisation (`phase32-settings`)

- Migrate from deprecated `android.preference.PreferenceActivity` to
  `androidx.preference` (PreferenceFragmentCompat), PRESERVING every literal
  preference key (S2) — the typo'd `reponse` key is load-bearing; mark
  key-carrying strings `translatable="false"`.
- Regroup: Notifications group (ringtone/vibrate/channel), Advanced SMB
  (dialect/timeouts behind a fold), fold Misc rows into Sync/UI.
- Language selector writes `AppCompatDelegate.setApplicationLocales`
  (successor to the paren-format parsing killed in phase29); entries move
  to `entryValues`.
- Fix the locale-hardcoded tablet multipane widths
  (ActivitySettings.java:150-167) into a sane single threshold.
- DoD: settings round-trip (all values survive migration on upgrade — read-
  old keys verified); parity gate; device walkthrough ×2 screen sizes.

### phase33 — Material 3 re-skin (`phase33-m3`)

Now everything it needs is owned: themes are app-res (phase19), ThemeColorList
is app-source (phase17), dialogs/widgets are app-source (phases 20-22), the
SDK floor is 33, UX is consolidated (phase30).

- Define `Theme.SMBSync2*` (M3 parents, dynamic color support where
  retrofitting the `AppUsedTheme`/ThemeColorList pipe allows; kill the
  hardcoded-ARGB pipe per-screen as it lands).
- Restyle screen-by-screen (sub-branches welcome): MaterialAlertDialog /
  Material components / M3 motion; reimplement `CustomTabLayout`'s tab-width
  and touch-blocking on PUBLIC APIs (current code reaches into
  `getChildAt(0)` internals — verified to break across MDC versions).
- ListView→RecyclerView only where the re-skin demands it (not a blanket
  conversion).
- Icons: Material Symbols for the ~65 glyph designs; adaptive launcher icon
  (mipmap layers; today it's a bare drawable PNG); regenerate EN screenshots
  (S4) + final changelog (S5).
- versionCode/Name per S5 at the release cut; optional commonmark swap lands
  here IF taken (docs-reviewer + 6-locale visual QA of help rendering).
- DoD: full 6-locale visual pass; parity gate; full-layer device walkthrough
  of every screen; this is the **3.0 release cut**.

### phase34 — architecture modernisation (opportunistic, post-3.0) (`phase34-arch`)

Not on the critical path; start when the programme above is green and
committed. Ordered ladder from the dossier (each sub-step gated):

1. `SyncEngineGateway` interface between `SyncService.startSyncThread()` and
   the engine (the single seam, SyncService.java:731-734) — future
   WorkManager/FGS-type swaps happen behind it, engine untouched.
2. GlobalParameters surgery: peel the ~100 widget/adapter/listener fields
   (GlobalParameters.java:200-298) into Activity/Notification-owned holders;
   then a `SettingsRepository` behind a plain interface (keep the
   `attachBaseContext` locale quirk working until phase29 semantics are
   stable).
3. ViewModels + Flow per screen (MainViewModel first), new code Kotlin-first.
4. Engine decoupling for testability: extract filter matching/charset/sort
   helpers taking `Pattern`s + strings (the AGENTS.md wave-2 precondition);
   land the deferred engine oracles; then optionally graduate to a
   `:core:sync` Gradle module ONLY if it's a file-move, not a rewrite.
5. Coroutines for NEW code only; the `wait()`/AIDL-notify engine handshake is
   a redesign, not a refactor — never convert it mechanically.

## Backlog (explicit non-commitments; revisit deliberately, never ride along)

- minSdk 21→24 (or 23): couples to the newest AndroidX line + compileSdk 35
  chain. Decision rule: raise only when the user's device fleet is confirmed
  all-Android-7+ — ASK, don't assume.
- targetSdk 34 dataSync FGS type (when forced by an install-floor ratchet);
  35+ FGS-timeout redesign (conversation).
- Robolectric introduction (decision point: end of aar port); detekt with a
  reviewed baseline (end of Kotlin waves); ktlint graduated to full-tree at
  the 3.0 cut.
- viewpager2 (decided in phase22), MarkDownJ→commonmark-java (decided in
  phase33 or consciously dropped), DataStore (rejected for settings — hostile
  `attachBaseContext` seam; revisit only if GP surgery retires the quirk).
- gitleaks `--config scripts/gitleaks.toml` FP-allowlist wiring when audit
  graduates to a Phase-4 gate; history-purge decision if the fork's git
  history is ever published.
- MAIL_TO / sendPasswordMail (phase21-review, security lens): the log
  cluster's "send log to developer" leg mails the USER-CHOSEN zip
  password + log contents (hostnames/paths) to the UPSTREAM author's
  address (`gm.developer.fhoshino@gmail.com`, frozen verbatim in the
  port + pinned by LogUtilClusterConstantsTest). Decide at the phase24
  freeze-lift (or phase30 UX sweep): repoint at the fork maintainer or
  drop the password-mail leg; the constants oracle forces the change
  to be conscious.
- zip4j 3.x watch-item (no 3.x published on Central as of 2026-12;
  2.11.6 is the 2.x terminus); KGP/baseline lifts; lint-baseline draining
  ratchet (Phase-4).
- unsigned `assembleRelease` smoke in CI (phase25-review row, backing
  AGENTS.md's "recorded Backlog idea"): CI never exercises R8 or the
  release assembly today (the release layer SKIPs without signing env).
  Candidate: an unsigned assembleRelease + mapping.txt existence row,
  signature-free, in ci.yml. Revisit trigger: the 3.0 release cut
  (or any future CI-hardening discussion, if one happens).

## Per-step procedure (follow exactly, every step)

1. `git checkout -b phaseNN-<slug>` from the previous step's branch
   (phase00-v2 branches from `phase07-tests`; every subsequent step cuts
   from the previous step's TIP — the last sub-branch if the phase was
   sliced).
2. Make the minimal change set for THIS step only (respect the standing
   rules embedded in each step's text — they are load-bearing, cited, and
   audited).
3. `. scripts/env.sh && make verify` — fix everything, re-run ALL gates.
4. Fan out the four reviewer agents in parallel with the diff; classify
   findings blocking / should-fix / note; fix blockings; re-verify.
5. Commit: `phaseNN: <what changed>`; body lists gate status + evidence
   paths under `.verify/` + any reviewed decisions (baseline deltas, triage
   entries, deferrals with rationale per S1–S9).
6. Report: what changed, gate results, evidence, triage/deferral decisions,
   what's next. Update `.opencode/plans/v2/RESEARCH_DOSSIER.md` only if a
   step DISPROVED a fact in it (keep the evidence base honest).

## Completion criteria for this programme

`phase33-m3` merged, all steps' DoD rows green or explicitly
labelled-UNVERIFIED-for-hardware with the missing verification named, 3.0
release-cut APK (signed, minified, v3, non-debug cert) passing the release
layer, parity gate green, changelog + privacy + help updated per the
contract — and every backlog deferral recorded with its revisit trigger.
