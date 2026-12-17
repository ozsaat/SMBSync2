# AGENTS.md — standing rules for coding agents and contributors

SMBSync2 is an Android SMB file-sync app, Java, inherited from upstream at
v2.55 and now maintained independently in this fork. The project is being
modernised in phases. Programme 1 (phases 00–07: harness, hygiene,
Gradle 8.10.2/AGP 8.7.3/JDK 17, AndroidX, compileSdk 34, binary-wall
demolition, first test suite) is COMPLETE on `phase07-tests`.

**The governing plan for modernisation programme 2 (Kotlin, architecture,
Utilities-aar port, targetSdk 30/31/33, UX, Material 3, security) was
`.opencode/plans/v2/MISSION_V2.md`.** Programme 2 is COMPLETE (release
cut 3.3.0/294, phase33f-release @ 4fdef716). **Programme 3's phase34
(the frictionless sync-conflict feature) is COMPLETE — released as
3.4.0/295, phase34g-release.** The governing plan for programme 3
(frictionless sync-conflict feature, Kotlinisation completion +
package restructure, MVVM, Jetpack Compose, UI refresh, 4.0.0 cut) is
`.opencode/plans/v3/MISSION_V3.md`.** The v2 plan +
RESEARCH_DOSSIER remain the historical record and evidence base; where
they disagree with MISSION_V3 on forward work, MISSION_V3 wins.
NEW standing doctrine from programme 3: (1) SERIALISATION-FQCN FREEZE —
persisted Serializable classes (schedule queues, history/message items)
keep their packages until a step lands read-old deserialisation shims
+ oracles; (2) FEATURE-BEFORE-ARCHITECTURE — SATISFIED: the phase34
sync-conflict policy landed in the current Java engine first,
additive-only, before any toolchain/architecture step; (3)
COMPOSE-AFTER-MVVM — no Compose
screen before its ViewModel exists.

PLAN-READING DISCIPLINE (token budget): MISSION_V3 is 15KB — a full read
is acceptable ONCE per session when the work crosses phases; for any
single phase, `python3 scripts/plan-section.py <phaseNN>` extracts just
that section (default plan v3; pass the v2 path for historical
sections). MISSION_V2 (55KB) and the plan tomes are NEVER read whole —
extract the section you need. Before engine-feature, Kotlin,
package-rename, ViewModel or Compose work, read (or extract) the
relevant MISSION_V3 section first.

Standing rule: when a landed gate invalidates a claim in this file (e.g.
the phase09 strings gate retiring "nothing catches locale drift except
docs-reviewer" below), update the AGENTS.md text in the same commit.

## Verify, never trust descriptions

- A green build log is not success: the APK must exist at
  `release/SMBSync2_debug.apk`, lint must have produced its XML. Assert
  artifacts, not exit codes alone (scripts/verify.sh does exactly this).
- Zero test suites existed until phase07; the first suite has landed
  (see Testing posture). `--allow-no-tests` remains a LOCAL conscious
  downgrade escape hatch only — CI must never pass it again.
- Never weaken a gate to get green. Fix the finding or triage it in
  writing (`.audit/triage.md` for scanners; commit-message rationale for
  lint-baseline growth).

## Environment pins (the frozen toolchain)

- The toolchain is pinned: **JDK 17 · Gradle 8.10.2 · AGP 8.7.3 ·
  KGP 2.3.20 · compileSdk 34 · targetSdk 33** (lifted from the upstream-frozen
  JDK 8 / 6.7.1 / 4.2 via phase02's 11/7.6/7.4.2; the Kotlin floor is
  phase13; the SDK floor is phases 27/28/29: 29→30→31→33). Source `scripts/env.sh`
  before ANY gradle/adb/sdkmanager command — an uncontrolled JAVA_HOME
  (e.g. the machine default 21) breaks the pinned-build reproducibility.
  Kotlin verification tooling: ktlint-cli 1.8.0 (sha256-pinned inside
  `scripts/verify.sh run_ktlint`, fetched on demand).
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
  test-reviewer, docs-reviewer) → fix findings → then commit. The
  review prompt hands each reviewer a WRITTEN DIFF file
  (`git diff <base>...HEAD > /tmp/opencode/phaseNN-review.diff`) plus
  the extracted plan section — reviewers never re-read the plan or
  re-derive the diff (one fan-out ≈ 4 cold contexts; without the
  handoff each re-reads the same 55KB plan before seeing the diff).
  Diffs over ~40KB are handed as DOMAIN SLICES + the `--stat` file
  list, and each reviewer reads its diff ONCE (re-reads re-pay the
  payload on every subsequent turn — measured reviews re-read the
  same diff 12-28x).
- SESSION PHASING: a phase session passing ~150 turns resumes as a NEW
  session with a short handoff summary — marathon sessions are the
  measured dominant token sink, and NEVER re-run a gate battery whose
  green result is already in context (`.verify/` logs persist; quote
  them instead — measured: the same commands re-run thousands of times
  within single sessions).
- Freeze-before-modernise: no feature work interleaved with toolchain
  phases.

## Standing technical rules

- **The binary wall is DOWN (phase24 jetifier exit)**: the
  support-era Utilities-1.0.19 aar pins (pristine + noslf4j) and the
  bcprov-jdk18on-1.87_strip.jar jetifier-MRJAR workaround are DELETED;
  jetifier is off (`android.enableJetifier=false`); every class the
  app consumes from the aar is in-repo source under the same FQCNs
  (phases 17–23 staged port). `SMBSync2/libs/` holds ONE binary —
  `MarkDownJ_0.4.jar` (`org.markdownj:markdownj` Central artifact is
  POM-only; the commonmark-java swap was considered at phase33 and
  CONSCIOUSLY DROPPED there — it would have invalidated the byte-era
  verification of the ~30 help assets x6 locales and flipped the
  libs/deps gate posture mid-release-cut; it remains a Backlog
  decision, revisit trigger: any future phase owning the help pipeline). The fingerprints
  gate (`scripts/lib-fingerprints.txt`, verify `libs` gate) is now an
  EMPTINESS/ALLOWLIST assertion — the gate itself is never deleted: it
  fails on any non-allowlisted binary re-introduced to libs/, even
  after a fingerprint regen, and pins MarkDownJ's sha256. All other
  binaries live in the resolved Gradle graph — the `deps` gate
  (scripts/deps-gate.sh + dep-groups-allowlist.txt) is the primary
  mechanical control (bcprov PRESENCE at pinned 1.87 is asserted by
  its (a2) check; jcifs's slf4j/bcprov + metax's xmpcore excludes
  stay mandatory); treat the classpath as fragile.
  Jetifier-era residues: `values/utilities_aar_exit_ids.xml` and the
  dead PasswordInputDialogFragment port it served are DELETED
  (phase32 sweep, as pinned). The exfiltrated support-era
  `abc_ic_ab_back_mtrl_am_alpha.png` was DELETED at phase30: both
  `log_file_list_dlg.xml` layouts now read appcompat 1.7.1's VECTOR
  `abc_ic_ab_back_material` — a PRIVATE (non-public.txt) appcompat
  symbol, relied on deliberately (works today, lint 8.7.3 silent); a
  future appcompat lift must re-check that symbol or vendor the vector.
- **Locale parity**: 6 locales (en/fr/it/ja/ru/zh). English strings live in
  `values/en_string_resource.xml` (`values/strings.xml` is an empty
  upstream placeholder carrying no strings); each translated locale is
  `values-<lc>/<lc>_string_resource.xml` (no strings.xml there either). Help
  assets, privacy/description md follow the same 6-locale pattern.
  Anything user-visible added for EN must reach all locales (or be
  consciously deferred with rationale) — the S0 strings gate
  (`scripts/strings-gate.sh`, wired into `make verify` since phase09)
  now enforces name parity, placeholder parity, asset-pointer resolution
  and the orphan allowlist ratchet (upstream disabled the
  MissingTranslation lint, so that gate is the net).
- **Help/changelog assets ship in the APK**: `SMBSync2/src/main/assets/`
  is user-facing documentation, not developer docs — treat edits there
  as product changes.
- **Manifest fragility**: most components now carry explicit
  `android:exported` (phase11 IPC hardening raised the count from 4 to
  6: SyncReceiver + SystemEventReceiver unexported, ActivityIntentHandler
  + both shortcut activities exported; the FileProvider was already
  unexported). Phase28 (targetSdk 31) closed the ActivityMain residue
  (MAIN/LAUNCHER, now explicit `exported="true"` — target 31 makes the
  attribute a hard build requirement for filter-carrying components).
  Remaining debt: the unfiltered activities (ActivitySettings — no
  filter ⇒ exported=false by default, but not yet explicit;
  ActivityPasswordSettings was DELETED at phase32 — its screen is
  absorbed into the settings tree). The
  `values/utilities_aar_exit_ids.xml` sweep LANDED at phase32 (the
  dead PasswordInputDialogFragment port deleted with its aar-R id
  symbols). Also phase28-added:
  `SyncJobService` (expedited-JobScheduler fallback for refused
  scheduled-sync FGS starts; unexported, BIND_JOB_SERVICE) and the
  `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` action on
  SystemEventReceiver (system-sent protected action). phase29 added:
  the app's first Application class (`Smbsync2Application`), the
  `android:localeConfig="@xml/locales_config"` pointer and the
  disabled/unexported `AppLocalesMetadataHolderService` (appcompat's
  per-app-locale backing-store opt-in — the APP declares it, the aar
  manifest carries nothing; verified against appcompat 1.7.1
  bytecode). Don't refactor the
  manifest casually. Note: the shortcut activities stay
  `exported="true"` BY DECISION (legacy INSTALL_SHORTCUT protocol needs
  launcher-uid startActivity; unexported would break legacy-created
  shortcuts) — recorded with the phase11 commit; do not "fix" them
  without re-opening that decision.
- **Storage-era code paths**: targetSdk 33 today (29→30 scoped storage at
  phase27, 30→31 alarms+FGS at phase28, 31→33 notifications+per-app
  language at phase29); any storage/alarm/FGS code touched must remain
  era-consistent (their semantics stayed at the 31-era baseline — the
  phase29 lift touched only the notification/language surfaces; no API
  calls requiring >33, nothing >31 in the storage paths). targetSdk
  changes are Phase 3, never ride along.
- **Per-app language (phase29)**: API 33+ reads/writes the system
  per-app locale store DIRECTLY via `android.app.LocaleManager` at
  Application attachBaseContext (`Smbsync2Application` — the app's
  first Application class) and from activity flows — appcompat 1.7.1's
  `AppCompatDelegate.get/setApplicationLocales` is delegate-bound at
  Application time (iterates `sActivityDelegates`; null before the
  first activity) and silently no-ops there. PRECEDENCE: the OS store
  is render truth; the legacy `settings_screen_theme_language` pref is
  the settings-screen persistence (until phase32) and the one-shot
  migration source (marker key, `GlobalParameters.
  syncAppLocalesFromLegacyPref`); an OS-level clear is honoured and
  normalized back into the pref; settings import propagates the
  imported language to the store AND normalises the pref. The stored
  value domain is now BCP-47 CODES ("en".."it"; "0"=system default) —
  `LanguagePreferenceCodec` is the S2 read-old/write-new shim; exports
  keep the legacy numeric index for pre-phase29-binary import compat
  (a pre-phase29 binary doing Integer.parseInt("en") would crash);
  the codec table + growth rule are pinned by
  `LanguagePreferenceCodecTest` and — mechanically, since the
  phase29-review round — by `LanguagePreferenceCodecResParityTest`
  (a new locale MUST grow the codec table, the test literal, the
  test's per-file expectations AND all 6 res values arrays +
  res/xml/locales_config.xml together; the parity oracle reads the
  committed res files and turns a silent growth-rule miss into a
  red build). DOWNGRADE SHARP EDGE (no-wipe): once a phase29+ binary
  has normalised the pref to a code, a pre-phase29 binary reading
  the SURVIVED pref crashes at every activity start — the parent
  tree's loadLanguagePreference does
  `lang_entries[Integer.parseInt(prefValue)]` — exactly like the
  export-index compatibility note below; recovery = wipe app data
  or re-import from a legacy-index export. 7-of-8
  attachBaseContext locale wraps RETIRED (AppCompat activities) or
  era-guarded to <33 (framework components — `setNewLocale` returns
  the context unchanged on 33+); ActivitySettings' legacy shim is
  RETIRED at phase32 (the framework PreferenceActivity became an
  AppCompatActivity + androidx PreferenceFragmentCompat host, so
  AppCompatDelegate overlays it on every tier).
  `locale` was stripped from `android:configChanges` on 3 activity
  declarations (ActivityMain, ActivityPasswordSettings,
  ActivityIntentHandler) — ActivityNotification was DELETED at phase30
  (kill-process UX retirement; the app is now single-process, the
  `:Notify` process and its SyncService fallback path are gone). POST_NOTIFICATIONS is
  runtime on 33+: requested ONCE at first cold start (persisted
  marker) + on schedule-enable; denial is survivable (syncs/schedules
   run silently). Notification channels are CREATE-IF-ABSENT (the
   delete+recreate-every-launch wipe is gone). versionCode 295 /
   versionName 3.4.0 (phase34: the sync-conflict feature release —
   per-task "Conflict policy for pre-existing destination files"
   spinner: Overwrite (the S2-compatible default, absence default on
   import), Confirm each (foreground ASK dialog with Overwrite/Don't
   copy/Overwrite all/Skip all; scheduled/background runs fall back to
   the KB ladder, no dialog), Keep both copies (rename ladder " (1)"
   then " (2)", size-equal first-collision skip, retry-exhausted skip,
   25-per-folder bulk safeguard with folder-change reset, MIRROR
   sweep-protection keeps the kept-both copy); engine = pure
   `SyncConflictPolicyResolver` (Kotlin, oracle-pinned 440-test suite)
   + adapters for internal/external/SMB/ZIP-namespace destinations
   (ZIP probes LIVE entry headers via zf.getFileHeader; EXT probe is
   NON-CREATING via findSafFile/findSdcardItem); run-tail alert
   enrichment on the completion notification + the
   `# of name-conflict skips=…` result-log summary row; persisted on
   text profile column 102 ("PROF 1"-prefix pitfall avoided: "PROF 10"
   checked first everywhere), serial-form field grown, import reader
   guard falls unknown/absent col102 back to Overwrite + W row; help
   topic `SMBSync2_Help_<LC>_sync_conflict_policy.md` x6; the phase33
   release was 3.3.0/294: the Material 3 re-skin release —
   M3 theme parents + dynamic-color opt-in, CustomTabLayout
   public-API reimpl + tab strip restyle, Material Symbols glyphs +
   adaptive launcher icon, About "Open-source notices" section, help
   sweep + sync-end-cue disclosure; the phase32 release was 3.2.1/293:
   the androidx.preference settings migration — single grouped tree,
   password panel absorbed, volume row retired, credential-echo
   masking default-on; the phase31 release
   was 3.2.0/292: the SyncTaskEditor dialog promoted
   to a real full-screen Fragment — tablet-safe, adjustResize soft
   input, host-window + nested-folder-dialog FLAG_SECURE on the SMB/ZIP
   credential surfaces, layout-land/-large editor twins collapsed; the
   phase30 UX release was 3.1.0/291: 3 tabs, CABs, menu collapse, About
   single page, kill-menu removal, screenshot/clipboard hardening). Phase30-review lens notes (recorded dispositions, none
  blocking): the foreground sync-end sound/vibration now reaches the
  user only via the notification (post-notification channels own the
  semantics) — under denied POST_NOTIFICATIONS, disabled notifications
  or a silenced channel the old MediaPlayer leg's cue is gone (the
   phase29 "denial is survivable, syncs run silently" doctrine extends
   to this cue; DISCLOSED AT PHASE33D — one sentence appended to the
   Android-13 notification-permission paragraph in all 6
   `SMBSync2_Help_<LC>_schedule.md`, plus a release-notes bullet in the
   3.3.0 changelog); the
  About "storage selection" button is debug-build-only and hidden on
  API 30+ (release users never see it — the changelog enumeration was
  corrected at phase30-review); the message-console CAB's pin-toggle
  toast fires on CLICK only (strip-era parity — the refresh helper
  must not toast). Deferred surface debt (phase29-review docs
  lens, recorded): (1) the legacy RESTART PROMPT still appears on
  OS-change-with-`locale`-stripped surfaces (bg + relaunch offers
  Restart/Later; "Later" keeps live localisation — the in-app-change
  path live-relocalises without any prompt). Retaining it was
  deliberate; retiring the prompt is a phase32 settings-sweep item
  STILL OPEN at the phase32 migration commit (the prompt logic lives
  in ActivityMain.reloadSettingParms, which the settings migration
  does not touch — see the phase32 commit body for the disposition).
  (2) The IT/ZH settings-language selector's "System default" label
  is FIXED at phase32 (translated first entries in both locales).
- **Vector/icon work (phase33 lesson)**: lint validates VectorDrawable
  path SYNTAX, not ink PLACEMENT, and the device smoke gate asserts
  process-liveness, not pixels — an icon/vector phase must ship a
  rendered-ink device witness or a `MsVectorGeometryTest`-class
  geometry oracle (phase33c: a scaleY=-1 "port" of every ms_* glyph
  rendered blank on-device while all gates stayed green; the geometry
  oracle is the mechanical net). Menu/AB action icons must carry an
  `appv7:iconTint="?attr/colorControlNormal"` (or equivalent) so the
  untinted white vectors stay visible on MainLight's light action-bar
  surface (the phase33-review fix for the menu_top/CAB items).
- **Java style**: spaces not tabs (the format gate checks), no new
  comments-explaining-vintage-quirk deletions without recording the
  quirk somewhere durable (skill/AGENTS.md).
- **Kotlin style** (since phase13): `.kt` sources live under
  `src/main/java` (no separate kotlin dir — layer detection + gates key
  on that path); the format tabs-ratchet and the ktlint delta-ratchet
  gate cover them — new/touched Kotlin must be ktlint-clean, findings
  are fixed, never baselined; conversions follow the oracle-first
  doctrine (MISSION_V2 test posture), one trivial class proves the
  pipeline per wave.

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

- First suite LANDED (phase07-tests): 4 JUnit4 classes at
  `SMBSync2/src/test/java` on the pure-Java seam — JcifsUtil/
  JcifsAuth (phase06 clean-room facade oracles, incl. dialect pins
  byte-verified against the old binary), SyncTaskItem serialisation +
  clone, FileLastModifiedTime list merge/diff + save/load round-trip
  (28 tests). junit:junit:4.13.2 testImplementation. The gate counts
  executions from the results XML (the suite landed at 28 and grows;
  observed count, never a hardcoded constant).
- Wave-2 DTO + facade oracles LANDED (phase14-oracles): behaviour-freeze
  suite for JcifsFile (URL getters, SMB1-close no-op, renameTo guard),
  RemoteAuthInfo, the DTO cluster (SyncHistoryItem, SyncMessageItem,
  SyncRequestItem queue, ScheduleItem incl. its COMPUTED svUID),
  SyncTaskItem's serial form (U+FF4B fullwidth-k pin) + full isSame
  differential, the :Notify boundary inventory, and phase17 stage-A prep
  oracles (MiscUtil/StringUtil/Base64Compat/ThreadCtrl pinned against
  the live aar). All red-first against mutations. Still deferred from
  wave-2: SyncThread filter matching, charset handling, filename sort —
  Context-bound inner classes reachable after a small refactor.
- Stage-B SAF oracles LANDED (phase18-util-saf): behaviour-freeze pins
  for SafManager's pure helpers (getUuidFromUri 3-char-strip + swallow,
  getFileNameFromPath split-guard AIOOBE quirk, persisted uuid-key
  constants), SafFile's DocumentsContract constant table + SafFileListInfo
  7-field surface, LocalMountPoint probes/sentinels (JVM-host-assumption
  documented in-file), + name-constant equivalence pins for the lint-fix
  substitutions. Red-first via classpath-shadowing mutants (24 tests;
  20 targeted failures replayed; 4 honestly reported never-red). The
  DocumentsProvider surface itself is device-gated: T1 smoke + labelled
  T3-UNVERIFIED row for physical SD/USB.
- `make verify`'s test gate: NO-SOURCE ⇒ FAIL; real suites ⇒ count-
  asserted from the XML (failures>0, all-skipped, executed==0 all FAIL;
  individual skips are visible but allowed).
- Device/emulator smoke (install + launch + process-alive) is the
  everyday behavioural gate for UI-adjacent changes: run `--layer full`
  with a booted emulator attached, else the device gate reports
  UNVERIFIED.
- On-device RELEASE drills LANDED (phase25-r8): androidTest suite at
  `SMBSync2/src/androidTest` (3 classes — ReleaseCryptoProbe,
  ReleaseSyncDrill, ReleaseCredentialDrill) runs ONLY in the
  signing-env-conditioned release layer via
  `:SMBSync2:connectedReleaseAndroidTest` against the SIGNED MINIFIED
  release APK (`testBuildType "release"` — the drills execute the
  shipped R8-processed dex, not a debug recompile; the test APK embeds
  only test classes). Rows: committed v9 ciphertext fixtures decrypted
  on device (proves the BC registry survived R8 — the SAME committed
  bytes the phase17 JVM oracle reads, shared via sourceSets), the
  shipped-provider MD4 digest via `jcifs.util.Crypto` (SMB1/NTLM path,
  host-pinned vector; the platform provides NO MD4 — this row is the
  one that went red-first under the plan's original `-keepnames`
  posture), and a local-to-local COPY sync driven through the documented
  external-trigger intent. The release layer also asserts the mapping
  file, the dex census (EncryptUtil + BC `$Mappings` present,
  obfuscation evidenced) and runs a minified-APK install/launch smoke.
  Red-first evidence: `-keepnames` lets R8 SHRINK the string-loaded
  `$Mappings` registry — landed posture is full
  `-keep org.bouncycastle.**` (see proguard-rules.txt + dossier item 6);
  phase25-review added the narrowing hook as a comment on the keep —
  narrowing is tied to retiring the v9 BC read path itself (a legacy-data
  decision), NOT to phase26's v10 (which keeps the v9 read path alive).
  The build gate compiles the androidTest source set every run
  (`compileReleaseAndroidTestSources`) so an androidTest-only syntax
  error cannot hide in non-signing gate runs. The instrumentation
  results are counted across ALL fresh per-device XMLs (failures,
  errors, all-skipped and a drill inventory — currently 8 rows — each
  fail the gate).
  The BC-keep narrowing decision is recorded in proguard-rules.txt (also
  mirrored at MISSION_V2's phase26 bullet).
- Per-app-language value codec LANDED (phase29-sdk33):
  `LanguagePreferenceCodec` + `LanguagePreferenceCodecTest` (8 tests,
  suite 380→388 at landing; the phase29-review round added the
  3-test `LanguagePreferenceCodecResParityTest` growth oracle,
  suite → 391) pin the S2 read-old/write-new shim for the
  settings-language entryValues migration (stored values are now
  BCP-47 codes; legacy numeric indices "1".."6" are read through the
  codec; exports keep the legacy index so pre-phase29 binaries can
  still import — a pre-phase29 binary doing Integer.parseInt("en")
  would crash). A new locale MUST grow the codec table, the test
  literal AND all 6 res arrays together (the upstream
  "add languages without any change in code" property is retired
  until phase32). The Context-bound machinery
  (`syncAppLocalesFromLegacyPref`, `applyLanguagePreference`,
  the marker/clear/resurrection ladder) stays device-gated via the S8
  matrix rows (collected green ×6 locales + system-default + in-app
  change + OS-change fg/bg on the API-35 emulator, attempt-2 rows;
  POST_NOTIFICATIONS grant/revoke legs green). Two phase29-review
  witness labels close the S8 ledger: the OS-level CLEAR leg (Leg A)
  was collected GREEN on-device on this tree (2026-12-12, attempt-1
  review session: clear honoured, pref normalised to "0", no
  resurrection, stable across cold starts, process alive), and the
  SETTINGS-IMPORT language-propagation arc is LABELLED
  T3-UNVERIFIED-BY-AUTOMATION: the propagation code path
  (SyncTaskUtil.restoreImportedSettingParms → codec normalise →
  applyLanguagePreference) is committed and oracled at the codec
  seam, but no device-automation transcript of a full import arc was
  collected — attempt 1's UI-automated drive was killed by the
  session timeout mid-arc. The lens explicitly accepted a labelled
  row over a rushed device leg; collect it opportunistically with the
  next device-bearing pass over this surface (phase30/32).
- Credential store v10 LANDED (phase26-credstore): the internal task
  list now writes `profile_v10.txt` under AES-256-GCM
  (EncryptUtilV10: fresh 96-bit IV prepended, 256-bit SecureRandom key
  material RSA-wrapped in the AndroidKeyStore under the marker-recorded
  padding mode — KeyStoreUtil's Commit-C machinery; the v9 wrapped
  blob is NEVER deleted). The three reader ladders in SyncTaskUtil
  route by recognised `PROF` version prefix — "PROF 10" is SEVEN chars
  (every substring(6) site went through ProfileLineCodec's
  stripProfilePayload; every startsWith ladder checks VER10 first
  because "PROF 1" is a prefix of "PROF 10"; pinned red-first by
  ProfileLineCodecRouterTest). A v9-format SAFETY COPY
  (`profile_v9.txt`, whole-line PBE armor) is written on the first
  v10-era internal save and never rewritten or deleted — a downgrade
  loses nothing (old binaries silently skip unknown versions; a FAILED
  first copy is deleted, never left partial). Unencrypted exports
  STRIP SMB usernames/passwords + zip passwords (re-entry on import;
  loud opt-out warning dialog names the shared-storage exposure).
  Import accepts PROF 1–10. The app password is salted
  PBKDF2 with a REAL persisted throttle (ApplicationPasswordHash;
  lazy same-pass migration from the legacy SHA1 record, which stays
  readable for downgrade). The v9 BC-based read path stays ALIVE (old
  exports + the safety copy decrypt) — the full
  `-keep org.bouncycastle.**` is therefore still correct; do not
  narrow it until the v9 read path itself is retired. The androidTest
  drill inventory grew the v10 rows (migration drill + per-tier
  wrap/unwrap; see the release-layer rows in scripts/verify.sh).
- phase26-review TIER FIX (post-landing four-lens review): the landed
  app-password PBKDF2 store was SHA256-only, and
  `PBKDF2WithHmacSHA256` is ABSENT on API 21–25 Conscrypt (probed live
  on the API-21 emulator: NoSuchAlgorithmException) — on those tiers
  buildV10Record silently returned null and the PBKDF2 store + throttle
  NEVER ENGAGED (silent degradation to the legacy SHA1 record; no gate
  could see it — the host JVM has the algorithm, and no drill row
  touched the path). Records are now PRF-TAGGED
  (`PBKDF2$SHA256$120k$…` on API 26+, `PBKDF2$SHA1$120k$…` fallback on
  21–25 — equal counts, a MEASURED decision: 600k-SHA1 took ~5s +
  ~100MB heap churn per derivation on the API-21 tier (ANR/OOM
  territory on the UI-thread auth path); rationale in
  ApplicationPasswordHash's header) and verified on the tagged leg;
  untagged interim-shaped records still verify on the SHA256 leg (they
  can only exist on SHA256-capable tiers). The new on-device drill row
  `appPasswordPrf_adaptsPerTierAndVerifies` witnesses the adaptation
  + throttle trip on every tier (the host oracle cannot), and
  ApplicationPasswordHash is `-keep`-ed by name for drill reachability
  (proguard-rules.txt). The review also made the internal-store
  v9/v10 selection RECENCY-AWARE (newest mtime wins — an
  existence-only pick would resurrect a stale pre-downgrade v10 file
  after a downgrade-edit-reupgrade arc and silently drop the
  downgrade-era edits; pure logic pinned in
  ProfileLineCodecRouterTest.selectInternalProfileFile_rows) with the
  save path closing the safety copy BEFORE the live v10 file so the
  copy's mtime never stamps later; and `unwrapV10Material` now passes
  the explicit OAEPParameterSpec on DECRYPT (mirroring the encrypt
  side + the untouched v9 decrypt path) instead of leaning on
  provider defaults.

## The agent toolkit (opencode)

- Skills in `.opencode/skills/` load on demand (verify-change,
  build-and-run, audit-binary-wall, modernise-roadmap). NOTE: the skill
  registry is captured when the opencode server starts — skills added
  mid-session are not advertised until next session start; load the file
  directly by path in the meantime.
- Reviewer subagents (`.opencode/agents/`): `security-reviewer`,
  `build-reviewer`, `test-reviewer`, `docs-reviewer` — fan out in
  parallel per step review, before commit. Each reviewer prompt carries
  the written diff file path + the extracted plan section (see the
  branch-discipline bullet above) — never a bare "review the branch".
- `make check` (doctor), `make verify` (DoD gates), `make audit`
  (scanner battery). Evidence: `.verify/` (gitignored); `.audit/` raw
  scans gitignored EXCEPT the durable triage decisions —
  `.audit/triage.md` is tracked in-repo.
- CI (`.github/workflows/ci.yml`) runs doctor + full verify on every PR
  with the phase-pinned JDK; the gate set is never trimmed to go green.
  CI's one conscious downgrade: `--allow-no-device` (no emulator on
  hosted runners; `--allow-no-tests` EXPIRED when the first suite landed
  in phase07 — never re-add it). Downgrades are recorded as labeled
  PASS/SKIP rows in the verify output, never silent; the release layer
  (phase08, extended at phase25 with the R8/dex-census/minified-smoke/
  on-device-drill rows) is the one SKIP case — without signing env vars
  it reports a loud SKIP row, disclosed again in the ALL GREEN summary
  line. CI therefore never exercises R8 or the androidTest drills
  (unsigned `assembleRelease` smoke in CI is a recorded Backlog idea).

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
- RESOLVED at phase30 (S2 frozen-key matter): the IT locale's typo key
  `settings_security_application_password_use_app_startsu`
  (values-it/it_string_resource.xml) is FIXED in the value (canonical
  `..._startup` key now carried by IT like every other locale), and
  `GlobalParameters.readAppStartupPasswordGatePref`/`write...` implement
  the read-old/write-new dual-key shim (the legacy `..._startsu` value
  migrates across on read; the legacy key is never deleted) — oracle:
  `AppStartupPrefShimTest` (6 tests). No lingering IT gate flip.
- Full-screen editor host seams (phase31, promotion invariants — do not
  refactor casually): `SyncTaskEditor` is a plain `Fragment` hosted in
  `main_screen.xml`'s `sync_task_editor_container` FrameLayout overlay.
  Registration is REFERENCE-GUARDED on the host (`syncTaskEditorOpened`
  no-ops when the slot is held by the same fragment; `syncTaskEditorHidden`
  clears container/FLAG_SECURE/action-bar only for the CURRENT editor —
  a replaced fragment must not steal the successor's slot, and no
  counter exists: the reference IS the depth). Back presses are routed
  from `ActivityMain.onKeyDown` through `onBackPressedByHost()` into the
  same Cancel-button logic (nosave-confirm preserved); the nested folder
  editors REMAIN Dialogs with their own window key-listeners +
  FLAG_SECURE. `setRetainInstance(true)` is kept deliberately: it carries
  edit state across a same-process activity recreation (system-locale or
  density change mid-edit — `locale` was stripped from configChanges at
  phase29), while the `mTerminateRequired` guard self-removes a
  process-death-restored instance. `reloadScreen` (setContentView) is
  editor-unsafe: `onConfigurationChanged` defers it while the editor is
  open (`mReloadScreenDeferredByEditor`) and replays it on close — new
  callers of reloadScreen must honour the same guard (the one legacy
  unguarded caller, reloadSettingParms, is unreachable with the editor
  open today; hoist the guard into reloadScreen when phase32 touches
  that flow). CONFIG-RECREATION STRANDING (phase31-review): a retained
  editor restored inside `super.onCreate` registers BEFORE
  `setContentView` inflates the (GONE) container — registration found a
  null container, leaving an invisible editor inside a FLAG_SECURE-black
  window (deterministic, reproduced 4×; pre-dates the fix on the
  baseline too). Two idempotent re-asserts close it:
  `ActivityMain.reapplySyncTaskEditorHostState()` at the onCreate tail
  AND the reloadScreen tail (shows the container + hides the action bar
  for the CURRENT registration; FLAG_SECURE pairing stays owned by
  opened/hidden), plus `SyncTaskEditor.onStart()` re-asserting
  `syncTaskEditorOpened(this)` (with the terminate-guard early-return
  preserved). Device-witnessed post-fix: density-storm mid-edit keeps
  the editor visible + SECURE + back-quiet-exit, edit state retained.
  Related PRE-EXISTING (at least phase30-vintage, NOT phase31): a
  config-driven relaunch races SyncService's exit-clean teardown
  (onDestroy → `killProcess` under `settingExitClean`, default true) —
  the process can self-kill a few seconds after the relaunch with or
  without the editor open (phase30 3.1.0 kills identically; "Exit
   SMBSync2" is the signature in the message log). Legacy
   exit-clean semantics; any retirement is a phase32+ service-flow
   decision, not an editor-surface fix. ASSESSED AT PHASE32 and
   DELIBERATELY DEFERRED (recorded in the phase32 commit body): the
   race lives in SyncService's destroy path + ActivityMain's
   config-relaunch flow, untouched by the settings migration; fixing it
    means redesigning the legacy exit-clean teardown (a service-flow
    change spanning SyncService lifecycle semantics), out of this
    phase's scope by the freeze-before-modernise rule. Re-route: any
    future service/WorkManager phase (the MISSION_V3 arch ladder,
    post-phase34) owns it.
- CAB async-confirm race class (phase30-review, test lens): a CAB action
  whose confirm dialog resolves asynchronously must NEVER call
  `mode.finish()` eagerly before the dialog resolves — onDestroyActionMode
  clears the selection the positive handler still needs (the
  History-delete no-op, device-proven 5→3 by the worker round). The
  surviving pattern: the positive handler snapshots/exits the CAB
  itself (Task delete snapshots indices synchronously; History/Schedule
  positive handlers re-read live selection behind the modal — safe while
  the modal preserves it). The one residual sibling shape: Schedule's
  delete re-reads live `isChecked` behind its confirm — safe today, but
  if a phase32 sweep touches it, snapshot first. CAB ui-disable
  asymmetry is deliberate strip-era parity: Schedule's container was
  hidden during syncs (now: setUiDisabled exits its CAB), Task/History
  strips were only refreshed (now: their CABs stay open, items are
  isUiEnabled-gated).
- Recorded follow-up (phase31 security lens, PRE-EXISTING, phase32
  surface — RESOLVED at phase32): SMB usernames rendered
  in UNSECURED common-message dialogs ("User=…" in browse/connect error
  paths when the re-init account-mask setting was off —
   SyncTaskUtil.analyzeNtStatusCode consumers). phase32 made the echo
   MASK-BY-DEFAULT (unconditional at the three SyncTaskUtil call sites;
   ReadSmbFilelist already masked unconditionally — the norm). The
   re-init SETTING's editor semantics (credential re-entry prompts)
   are untouched; only the error-text echo flipped. Residual
   debug-log-surface debt (phase32 docs+test lenses, recorded, no
   action): the FOURTH site (`testSmbLogonDlg`, SyncTaskUtil ~1721)
   still echoes the raw username to addDebugMsg under the legacy
   conditional gate — it feeds ONLY the debug log (never a dialog;
   its dialog path masks at testSmbAuth), pre-existing, deferred as a
   logging-surface decision for a future phase.
- Recorded follow-ups (phase31-review build lens, phase32 touch-owners,
  none blocking): (1) `syncTaskEditorHidden`'s teardown guards test
  `isFinishing()` only — fold in `isChangingConfigurations()` so a
  dying-on-config-change activity cannot replay the deferred reloadScreen
  on itself (bounded waste today: per-instance fields prevent
  cross-talk). (2) `edit_sync_task_dlg.xml`'s `tools:ignore` grew to
  Overdraw,NestedWeights without the in-file rationale comment
  main_screen.xml carries — add the one-liner next layout touch.
  (3) The IME-state question (dialog-era SOFT_INPUT_STATE_ALWAYS_HIDDEN
  was dropped with the dialog window) was device-verified GREEN at
  phase31-review: the promoted editor opens with no view focused and
  mInputShown=false — if a future change introduces an initially-focused
  credential field, revisit. (4) phase31-review docs lens fixed the
  phase30-stale body copy in the 6 `*_edit_sync_task_list.md` help files
  (bottom-strip Add/Delete instructions → overflow-menu Create/CAB
   Delete, per current menu_top/cab_sync_task); the other help files'
    body copy still describes pre-phase30 strips — ASSESSED AT PHASE32
    and DELIBERATELY DEFERRED (no settings-topic help file exists, and
    the docs lens verified no existing help text contradicts phase32's
    settings rework; the pre-phase30 strip copy + 2018-vintage
    unreferenced screenshots remain a help-sweep item for a future
    phase that owns help assets, e.g. the phase33 visual pass/S4
    screenshot regeneration — see the phase32 commit body) —
    CLOSED AT PHASE33D: the strip-copy sweep found no surviving
    strip-era instructional copy in any help md (independently
    grep-verified by the phase33-review docs lens); the S4 ledger
    (7 SAF walkthrough PNGs era-scoped as system-picker chrome;
    USB-api30 pointer reuse labelled T3-UNVERIFIED-NEEDS-HARDWARE;
    JA 11-series capture-or-deferral + eyeball row) is recorded in
    the phase33d/phase33-review commit bodies.
- Inert-since-phase30 pref: `settings_playback_ringtone_volume` — its
  only semantic consumer (ActivityNotification's MediaPlayer.setVolume)
  was deleted with the kill-process UX; channel-posted notifications
  ignore per-notification volume. RETIRED at phase32: the settings ROW
  is deleted (with its SeekBarPreference widget class + the
  title/summary/disabled strings, swept from all 6 locales), but the
  KEY-CARRYING string + every reader STAY (S2 read-old discipline:
  GlobalParameters default-seed + load, SyncTaskUtil export line, the
  debug dumps — import/export round-trip unaffected).
- Orphan allowlist ratchet at phase30-review: 102→98 (the 4 consumer-free
  progress-spin-dlg strings swept from all 6 locales — S9 residue from
  item 5 the workers' round missed); JA pin-label polarity fixed to
  match the EN-oriented mapping under the new CAB wiring
  (msgs_msg_cont_label_pinned_active/inactive — JA alone was inverted;
  RU unselect-all mistranslation "Delete all" corrected).
- phase30-review stranding notes (build lens) — RESOLVED at phase31:
  the 5 second-order orphan drawables (button_bg_color_selector_pressed/
  unselected, tab_under_line_pressed/selected/unselected) outlived their
  phase30-deleted referencers; the phase31 editor-layout sweep was their
  routed trigger and they are DELETED (zero live references verified).
  The lint baseline's dead-pin population GREW at phase31 (the ~222
  phase30 pins plus new pins matching the 14 deleted layout-land/-large
  editor twins) — harmless (matched findings vanish); regenerate via
  scripts/bootstrap-lint-baseline.sh at a deliberate drain point.
