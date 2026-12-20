# AGENTS-HISTORY.md — historical records moved out of AGENTS.md

Token-budget split: AGENTS.md is loaded into EVERY turn of every session,
so it carries only live standing rules. The phase-by-phase / review-by-review
narration lives here and is still greppable. Read (or grep) this file when
you touch a surface whose history matters.

## Programme status detail

- SMBSync2 is an Android SMB file-sync app, Java, inherited from upstream
  at v2.55 and now maintained independently in this fork.
- Programme 1 (phases 00–07: harness, hygiene, Gradle 8.10.2/AGP 8.7.3/
  JDK 17, AndroidX, compileSdk 34, binary-wall demolition, first test
  suite) is COMPLETE on `phase07-tests`.
- Programme 2 (Kotlin, architecture, Utilities-aar port, targetSdk
  30/31/33, UX, Material 3, security; plan `.opencode/plans/v2/MISSION_V2.md`)
  is COMPLETE (release cut 3.3.0/294, phase33f-release @ 4fdef716).
- Programme 3's phase34 (the frictionless sync-conflict feature) is
  COMPLETE — released as 3.4.0/295, phase34g-release.
- Programme 3's phase35 (Compose floor: compileSdk 35, Compose BOM
  2025.11.00 + material3 + activity-compose 1.10.1 + viewmodel-compose
  2.8.7, theme bridge, debug-only demo) is COMPLETE on
  `phase35-toolchain`. Device-drill witness (emulator-5554, debug
  build, all four theme states, screenshot pixel-probe evidence —
  UI-hierarchy asserted the demo elements each time, process alive
  throughout):
  - Standard: bg ~(48,48,48)=0xFF303030 zone + M3 dark surfaces
    (56,55,59); title ink static-primary (208,188,255).
  - Light: silver chrome (187,186,191) + near-white M3-light card
    surfaces (254,247,255).
  - Black: pure (0,0,0) background/surface exactly per MainBlack
    mapping.
  - Dynamic (pref ON, API 35): wallpaper-shifted accent (178,197,255)
    vs static (208,188,255) — 1280 differing px in the title zone;
    Black's post-.copy black re-force held (bg (0,0,0)).
  - The FIRST walkthrough crashed (plain android.app.Dialog host ->
    ComposeView onAttach IllegalStateException: ViewTreeLifecycleOwner
    not found); fixed by androidx.activity.ComponentDialog — the
  on-device drill biting exactly as designed. Static half of the
  bridge pinned by the pure-JVM Smbsync2ComposeThemeTest (5 cases).
  Interim missteps recorded for posterity: a BROAD guessed lint-disable
  list (26 IDs, 19 of which existed in no registry — 38 UnknownIssueId
  warnings) replaced by the empirically-derived 3-ID set (see the
  AGENTS.md Compose-floor block); the livedata DETECTOR class name
  (NonNullableMutableLiveDataDetector) is NOT its registry issue id
  (NullSafeMutableLiveData).
- The v2 plan + RESEARCH_DOSSIER remain the historical record and
  evidence base; where they disagree with MISSION_V3 on forward work,
  MISSION_V3 wins.

## Standing technical rules — history

### Binary wall (phase history)

- The binary wall is DOWN (phase24 jetifier exit): the support-era
  Utilities-1.0.19 aar pins (pristine + noslf4j) and the
  bcprov-jdk18on-1.87_strip.jar jetifier-MRJAR workaround are DELETED;
  jetifier is off (`android.enableJetifier=false`); every class the app
  consumes from the aar is in-repo source under the same FQCNs (phases
  17–23 staged port).
- `SMBSync2/libs/` holds ONE binary — `MarkDownJ_0.4.jar`
  (`org.markdownj:markdownj` Central artifact is POM-only; the
  commonmark-java swap was considered at phase33 and CONSCIOUSLY DROPPED
  there — it would have invalidated the byte-era verification of the
  ~30 help assets x6 locales and flipped the libs/deps gate posture
  mid-release-cut; it remains a Backlog decision, revisit trigger: any
  future phase owning the help pipeline).
- The fingerprints gate (`scripts/lib-fingerprints.txt`, verify `libs`
  gate) is now an EMPTINESS/ALLOWLIST assertion — the gate itself is
  never deleted: it fails on any non-allowlisted binary re-introduced to
  libs/, even after a fingerprint regen, and pins MarkDownJ's sha256.
  All other binaries live in the resolved Gradle graph — the `deps` gate
  (scripts/deps-gate.sh + dep-groups-allowlist.txt) is the primary
  mechanical control (bcprov PRESENCE at pinned 1.87 is asserted by its
  (a2) check; jcifs's slf4j/bcprov + metax's xmpcore excludes stay
  mandatory); treat the classpath as fragile.
- Jetifier-era residues: `values/utilities_aar_exit_ids.xml` and the
  dead PasswordInputDialogFragment port it served are DELETED (phase32
  sweep, as pinned). The exfiltrated support-era
  `abc_ic_ab_back_mtrl_am_alpha.png` was DELETED at phase30: both
  `log_file_list_dlg.xml` layouts now read appcompat 1.7.1's VECTOR
  `abc_ic_ab_back_material` — a PRIVATE (non-public.txt) appcompat
  symbol, relied on deliberately (works today, lint 8.7.3 silent); a
  future appcompat lift must re-check that symbol or vendor the vector.

### Manifest history (phase11/28/29/32)

- Phase11 IPC hardening raised explicit `android:exported` from 4 to 6:
  SyncReceiver + SystemEventReceiver unexported, ActivityIntentHandler +
  both shortcut activities exported; the FileProvider was already
  unexported. Phase28 (targetSdk 31) closed the ActivityMain residue
  (MAIN/LAUNCHER, now explicit `exported="true"` — target 31 makes the
  attribute a hard build requirement for filter-carrying components).
  ActivityPasswordSettings was DELETED at phase32 — its screen is
  absorbed into the settings tree. The `values/utilities_aar_exit_ids.xml`
  sweep LANDED at phase32 (the dead PasswordInputDialogFragment port
  deleted with its aar-R id symbols).
- Also phase28-added: `SyncJobService` (expedited-JobScheduler fallback
  for refused scheduled-sync FGS starts; unexported, BIND_JOB_SERVICE)
  and the `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` action on
  SystemEventReceiver (system-sent protected action).
- Phase29 added: the app's first Application class (`Smbsync2Application`),
  the `android:localeConfig="@xml/locales_config"` pointer and the
  disabled/unexported `AppLocalesMetadataHolderService` (appcompat's
  per-app-locale backing-store opt-in — the APP declares it, the aar
  manifest carries nothing; verified against appcompat 1.7.1 bytecode).

### Per-app language history (phase29/32)

- 7-of-8 attachBaseContext locale wraps RETIRED (AppCompat activities)
  or era-guarded to <33 (framework components — `setNewLocale` returns
  the context unchanged on 33+); ActivitySettings' legacy shim is
  RETIRED at phase32 (the framework PreferenceActivity became an
  AppCompatActivity + androidx PreferenceFragmentCompat host, so
  AppCompatDelegate overlays it on every tier).
- `locale` was stripped from `android:configChanges` on 3 activity
  declarations (ActivityMain, ActivityPasswordSettings,
  ActivityIntentHandler) — ActivityNotification was DELETED at phase30
  (kill-process UX retirement; the app is now single-process, the
  `:Notify` process and its SyncService fallback path are gone).
- The stored value domain is BCP-47 CODES ("en".."it"; "0"=system
  default) — `LanguagePreferenceCodec` is the S2 read-old/write-new shim;
  exports keep the legacy numeric index for pre-phase29-binary import
  compat. The codec table + growth rule are pinned by
  `LanguagePreferenceCodecTest` and — mechanically, since the
  phase29-review round — by `LanguagePreferenceCodecResParityTest`
  (a new locale MUST grow the codec table, the test literal, the test's
  per-file expectations AND all 6 res values arrays +
  res/xml/locales_config.xml together; the parity oracle reads the
  committed res files and turns a silent growth-rule miss into a red
  build).
- DOWNGRADE SHARP EDGE (no-wipe): once a phase29+ binary has normalised
  the pref to a code, a pre-phase29 binary reading the SURVIVED pref
  crashes at every activity start — the parent tree's
  loadLanguagePreference does `lang_entries[Integer.parseInt(prefValue)]`
  — exactly like the export-index compatibility note; recovery = wipe app
  data or re-import from a legacy-index export.
- Release-era notes:
  - versionCode 295 / versionName 3.4.0 (phase34: sync-conflict feature
    release — per-task "Conflict policy for pre-existing destination
    files" spinner: Overwrite (S2-compatible default, absence default on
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
    topic `SMBSync2_Help_<LC>_sync_conflict_policy.md` x6).
  - phase33 release 3.3.0/294: the Material 3 re-skin release — M3 theme
    parents + dynamic-color opt-in, CustomTabLayout public-API reimpl +
    tab strip restyle, Material Symbols glyphs + adaptive launcher icon,
    About "Open-source notices" section, help sweep + sync-end-cue
    disclosure.
  - phase32 release 3.2.1/293: the androidx.preference settings
    migration — single grouped tree, password panel absorbed, volume row
    retired, credential-echo masking default-on.
  - phase31 release 3.2.0/292: the SyncTaskEditor dialog promoted to a
    real full-screen Fragment — tablet-safe, adjustResize soft input,
    host-window + nested-folder-dialog FLAG_SECURE on the SMB/ZIP
    credential surfaces, layout-land/-large editor twins collapsed.
  - phase30 UX release 3.1.0/291: 3 tabs, CABs, menu collapse, About
    single page, kill-menu removal, screenshot/clipboard hardening.
- Phase30-review lens notes (recorded dispositions, none blocking): the
  foreground sync-end sound/vibration now reaches the user only via the
  notification (post-notification channels own the semantics) — under
  denied POST_NOTIFICATIONS, disabled notifications or a silenced channel
  the old MediaPlayer leg's cue is gone; DISCLOSED AT PHASE33D — one
  sentence appended to the Android-13 notification-permission paragraph
  in all 6 `SMBSync2_Help_<LC>_schedule.md`, plus a release-notes bullet
  in the 3.3.0 changelog; the About "storage selection" button is
  debug-build-only and hidden on API 30+ (release users never see it —
  the changelog enumeration was corrected at phase30-review); the
  message-console CAB's pin-toggle toast fires on CLICK only (strip-era
  parity — the refresh helper must not toast).
- Deferred surface debt (phase29-review docs lens, recorded): (1) the
  legacy RESTART PROMPT still appears on OS-change-with-`locale`-stripped
  surfaces (bg + relaunch offers Restart/Later; "Later" keeps live
  localisation — the in-app-change path live-relocalises without any
  prompt). Retaining it was deliberate; retiring the prompt is a
  phase32 settings-sweep item STILL OPEN at the phase32 migration commit
  (the prompt logic lives in ActivityMain.reloadSettingParms, which the
  settings migration does not touch — see the phase32 commit body for the
  disposition). (2) The IT/ZH settings-language selector's "System
  default" label is FIXED at phase32 (translated first entries in both
  locales).
- Vector/icon history (phase33): a scaleY=-1 "port" of every ms_* glyph
  rendered blank on-device while all gates stayed green; the
  `MsVectorGeometryTest`-class geometry oracle is the mechanical net; the
  phase33-review fix for the menu_top/CAB items added
  `appv7:iconTint="?attr/colorControlNormal"`.

## Testing posture — history

### phase07 (first suite)

- First suite LANDED (phase07-tests): 4 JUnit4 classes at
  `SMBSync2/src/test/java` on the pure-Java seam — JcifsUtil/JcifsAuth
  (phase06 clean-room facade oracles, incl. dialect pins byte-verified
  against the old binary), SyncTaskItem serialisation + clone,
  FileLastModifiedTime list merge/diff + save/load round-trip (28 tests).
  junit:junit:4.13.2 testImplementation. The gate counts executions from
  the results XML (the suite landed at 28 and grows; observed count,
  never a hardcoded constant).

### phase14 (wave-2 DTO + facade oracles)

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

### phase18 (Stage-B SAF oracles)

- Stage-B SAF oracles LANDED (phase18-util-saf): behaviour-freeze pins
  for SafManager's pure helpers (getUuidFromUri 3-char-strip + swallow,
  getFileNameFromPath split-guard AIOOBE quirk, persisted uuid-key
  constants), SafFile's DocumentsContract constant table + SafFileListInfo
  7-field surface, LocalMountPoint probes/sentinels (JVM-host-assumption
  documented in-file), + name-constant equivalence pins for the lint-fix
  substitutions. Red-first via classpath-shadowing mutants (24 tests; 20
  targeted failures replayed; 4 honestly reported never-red). The
  DocumentsProvider surface itself is device-gated: T1 smoke + labelled
  T3-UNVERIFIED row for physical SD/USB.

### phase25 (on-device release drills)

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
  `$Mappings` registry — landed posture is full `-keep org.bouncycastle.**`
  (see proguard-rules.txt + dossier item 6); phase25-review added the
  narrowing hook as a comment on the keep — narrowing is tied to
  retiring the v9 BC read path itself (a legacy-data decision), NOT to
  phase26's v10 (which keeps the v9 read path alive). The build gate
  compiles the androidTest source set every run
  (`compileReleaseAndroidTestSources`) so an androidTest-only syntax
  error cannot hide in non-signing gate runs. The instrumentation
  results are counted across ALL fresh per-device XMLs (failures,
  errors, all-skipped and a drill inventory — currently 8 rows — each
  fail the gate). The BC-keep narrowing decision is recorded in
  proguard-rules.txt (also mirrored at MISSION_V2's phase26 bullet).

### phase29 (per-app language codec)

- Per-app-language value codec LANDED (phase29-sdk33):
  `LanguagePreferenceCodec` + `LanguagePreferenceCodecTest` (8 tests,
  suite 380→388 at landing; the phase29-review round added the 3-test
  `LanguagePreferenceCodecResParityTest` growth oracle, suite → 391)
  pin the S2 read-old/write-new shim for the settings-language
  entryValues migration (stored values are now BCP-47 codes; legacy
  numeric indices "1".."6" are read through the codec; exports keep the
  legacy index so pre-phase29 binaries can still import — a pre-phase29
  binary doing Integer.parseInt("en") would crash). A new locale MUST
  grow the codec table, the test literal AND all 6 res arrays together.
  The Context-bound machinery (`syncAppLocalesFromLegacyPref`,
  `applyLanguagePreference`, the marker/clear/resurrection ladder) stays
  device-gated via the S8 matrix rows (collected green ×6 locales +
  system-default + in-app change + OS-change fg/bg on the API-35
  emulator, attempt-2 rows; POST_NOTIFICATIONS grant/revoke legs green).
  Two phase29-review witness labels close the S8 ledger: the OS-level
  CLEAR leg (Leg A) was collected GREEN on-device on this tree
  (2026-12-12, attempt-1 review session: clear honoured, pref normalised
  to "0", no resurrection, stable across cold starts, process alive), and
  the SETTINGS-IMPORT language-propagation arc is LABELLED
  T3-UNVERIFIED-BY-AUTOMATION: the propagation code path
  (SyncTaskUtil.restoreImportedSettingParms → codec normalise →
  applyLanguagePreference) is committed and oracled at the codec seam,
  but no device-automation transcript of a full import arc was collected
  — attempt 1's UI-automated drive was killed by the session timeout
  mid-arc. The lens explicitly accepted a labelled row over a rushed
  device leg; collect it opportunistically with the next device-bearing
  pass over this surface (phase30/32).

### phase26 (credential store v10) and the phase26 review

- Credential store v10 LANDED (phase26-credstore): the internal task
  list now writes `profile_v10.txt` under AES-256-GCM (EncryptUtilV10:
  fresh 96-bit IV prepended, 256-bit SecureRandom key material RSA-wrapped
  in the AndroidKeyStore under the marker-recorded padding mode —
  KeyStoreUtil's Commit-C machinery; the v9 wrapped blob is NEVER
  deleted). The three reader ladders in SyncTaskUtil route by recognised
  `PROF` version prefix — "PROF 10" is SEVEN chars (every substring(6)
  site went through ProfileLineCodec's stripProfilePayload; every
  startsWith ladder checks VER10 first because "PROF 1" is a prefix of
  "PROF 10"; pinned red-first by ProfileLineCodecRouterTest). A
  v9-format SAFETY COPY (`profile_v9.txt`, whole-line PBE armor) is
  written on the first v10-era internal save and never rewritten or
  deleted — a downgrade loses nothing (old binaries silently skip
  unknown versions; a FAILED first copy is deleted, never left partial).
  Unencrypted exports STRIP SMB usernames/passwords + zip passwords
  (re-entry on import; loud opt-out warning dialog names the
  shared-storage exposure). Import accepts PROF 1–10. The app password is
  salted PBKDF2 with a REAL persisted throttle (ApplicationPasswordHash;
  lazy same-pass migration from the legacy SHA1 record, which stays
  readable for downgrade). The v9 BC-based read path stays ALIVE (old
  exports + the safety copy decrypt) — the full
  `-keep org.bouncycastle.**` is therefore still correct; do not narrow
  it until the v9 read path itself is retired. The androidTest drill
  inventory grew the v10 rows (migration drill + per-tier wrap/unwrap;
  see the release-layer rows in scripts/verify.sh).
- phase26-review TIER FIX (post-landing four-lens review): the landed
  app-password PBKDF2 store was SHA256-only, and
  `PBKDF2WithHmacSHA256` is ABSENT on API 21–25 Conscrypt (probed live on
  the API-21 emulator: NoSuchAlgorithmException) — on those tiers
  buildV10Record silently returned null and the PBKDF2 store + throttle
  NEVER ENGAGED (silent degradation to the legacy SHA1 record; no gate
  could see it — the host JVM has the algorithm, and no drill row touched
  the path). Records are now PRF-TAGGED (`PBKDF2$SHA256$120k$…` on API
  26+, `PBKDF2$SHA1$120k$…` fallback on 21–25 — equal counts, a MEASURED
  decision: 600k-SHA1 took ~5s + ~100MB heap churn per derivation on the
  API-21 tier (ANR/OOM territory on the UI-thread auth path); rationale
  in ApplicationPasswordHash's header) and verified on the tagged leg;
  untagged interim-shaped records still verify on the SHA256 leg (they
  can only exist on SHA256-capable tiers). The new on-device drill row
  `appPasswordPrf_adaptsPerTierAndVerifies` witnesses the adaptation +
  throttle trip on every tier (the host oracle cannot), and
  ApplicationPasswordHash is `-keep`-ed by name for drill reachability
  (proguard-rules.txt). The review also made the internal-store v9/v10
  selection RECENCY-AWARE (newest mtime wins — an existence-only pick
  would resurrect a stale pre-downgrade v10 file after a
  downgrade-edit-reupgrade arc and silently drop the downgrade-era edits;
  pure logic pinned in
  ProfileLineCodecRouterTest.selectInternalProfileFile_rows) with the
  save path closing the safety copy BEFORE the live v10 file so the
  copy's mtime never stamps later; and `unwrapV10Material` now passes the
  explicit OAEPParameterSpec on DECRYPT (mirroring the encrypt side + the
  untouched v9 decrypt path) instead of leaning on provider defaults.

## Known repo quirks — history

- Historical: `debug_apk/` HELD a committed 8.6 MB binary APK from
  upstream — untracked in phase01 (kept on disk, now gitignored). The
  8.6 MB blob remains in git history; purge only under a deliberate
  history-rewrite decision if the fork's history is ever published.
- Historical: `.gitignore` contained phantom/stale Java-source entries
  (KeyStoreUtil2, SyncTaskXml, TwoWaySync never existed in any commit;
  TwoWaySyncFile was deleted in 2019) — a silent-loss trap; removed in
  phase01. doctor.sh's phantom check remains as a regression guard.
- RESOLVED at phase30 (S2 frozen-key matter): the IT locale's typo key
  `settings_security_application_password_use_app_startsu`
  (values-it/it_string_resource.xml) is FIXED in the value (canonical
  `..._startup` key now carried by IT like every other locale), and
  `GlobalParameters.readAppStartupPasswordGatePref`/`write...` implement
  the read-old/write-new dual-key shim (the legacy `..._startsu` value
  migrates across on read; the legacy key is never deleted) — oracle:
  `AppStartupPrefShimTest` (6 tests). No lingering IT gate flip.
- Recorded follow-up (phase31 security lens, PRE-EXISTING, phase32
  surface — RESOLVED at phase32): SMB usernames rendered in UNSECURED
  common-message dialogs ("User=…" in browse/connect error paths when the
  re-init account-mask setting was off — SyncTaskUtil.analyzeNtStatusCode
  consumers). phase32 made the echo MASK-BY-DEFAULT (unconditional at the
  three SyncTaskUtil call sites; ReadSmbFilelist already masked
  unconditionally — the norm). The re-init SETTING's editor semantics
  (credential re-entry prompts) are untouched; only the error-text echo
  flipped. Residual debug-log-surface debt (phase32 docs+test lenses,
  recorded, no action): the FOURTH site (`testSmbLogonDlg`,
  SyncTaskUtil ~1721) still echoes the raw username to addDebugMsg under
  the legacy conditional gate — it feeds ONLY the debug log (never a
  dialog; its dialog path masks at testSmbAuth), pre-existing, deferred
  as a logging-surface decision for a future phase.
- Recorded follow-ups (phase31-review build lens, phase32 touch-owners,
  none blocking): (1) `syncTaskEditorHidden`'s teardown guards test
  `isFinishing()` only — fold in `isChangingConfigurations()` so a
  dying-on-config-change activity cannot replay the deferred reloadScreen
  on itself (bounded waste today: per-instance fields prevent
  cross-talk). (2) `edit_sync_task_dlg.xml`'s `tools:ignore` grew to
  Overdraw,NestedWeights without the in-file rationale comment
  main_screen.xml carries — add the one-liner next layout touch. (3) The
  IME-state question (dialog-era SOFT_INPUT_STATE_ALWAYS_HIDDEN was
  dropped with the dialog window) was device-verified GREEN at
  phase31-review: the promoted editor opens with no view focused and
  mInputShown=false — if a future change introduces an initially-focused
  credential field, revisit. (4) phase31-review docs lens fixed the
  phase30-stale body copy in the 6 `*_edit_sync_task_list.md` help files
  (bottom-strip Add/Delete instructions → overflow-menu Create/CAB
  Delete, per current menu_top/cab_sync_task); the other help files' body
  copy still describes pre-phase30 strips — ASSESSED AT PHASE32 and
  DELIBERATELY DEFERRED (no settings-topic help file exists, and the docs
  lens verified no existing help text contradicts phase32's settings
  rework; the pre-phase30 strip copy + 2018-vintage unreferenced
  screenshots remain a help-sweep item for a future phase that owns help
  assets, e.g. the phase33 visual pass/S4 screenshot regeneration — see
  the phase32 commit body) — CLOSED AT PHASE33D: the strip-copy sweep
  found no surviving strip-era instructional copy in any help md
  (independently grep-verified by the phase33-review docs lens); the S4
  ledger (7 SAF walkthrough PNGs era-scoped as system-picker chrome;
  USB-api30 pointer reuse labelled T3-UNVERIFIED-NEEDS-HARDWARE; JA
  11-series capture-or-deferral + eyeball row) is recorded in the
  phase33d/phase33-review commit bodies. S4 addendum at session
  13/phase53: app-UI refresh recaptures (About, OSS/local Help viewer,
  Tasks/Schedule onboarding) recorded in the phase53 closeout below;
  bundled help md carries no UI screenshot references, so no PNG asset
  edits were required.
- Orphan allowlist ratchet at phase30-review: 102→98 (the 4 consumer-free
  progress-spin-dlg strings swept from all 6 locales — S9 residue from
  item 5 the workers' round missed); JA pin-label polarity fixed to match
  the EN-oriented mapping under the new CAB wiring
  (msgs_msg_cont_label_pinned_active/inactive — JA alone was inverted;
  RU unselect-all mistranslation "Delete all" corrected).
- phase30-review stranding notes (build lens) — RESOLVED at phase31: the
  5 second-order orphan drawables (button_bg_color_selector_pressed/
  unselected, tab_under_line_pressed/selected/unselected) outlived their
  phase30-deleted referencers; the phase31 editor-layout sweep was their
  routed trigger and they are DELETED (zero live references verified).
  The lint baseline's dead-pin population GREW at phase31 (the ~222
  phase30 pins plus new pins matching the 14 deleted layout-land/-large
  editor twins) — harmless (matched findings vanish); regenerate via
  scripts/bootstrap-lint-baseline.sh at a deliberate drain point.

### phase36 (Kotlinisation + package structure, first wave)

- Wave 36a engine package restructure: moved the sync-engine cluster from
  `com.sentaroh.android.SMBSync2` to `com.sentaroh.smbsync2.sync`
  (SyncThread, SyncThreadSyncFile, SyncThreadSyncZip, SyncThreadCopyFile,
  SyncThreadArchiveFile, FileLastModifiedTime, ReadSmbFilelist,
  SyncConflictPolicyResolver.kt) with `git mv` + package/import rewrites.
  No serialised DTO moved — the SerializableBoundaryInventoryTest FQCN/svUID
  oracle is UNCHANGED and green (suite at landing: 447 tests, 2 skipped,
  0 failures — the 445 baseline + 2 review-added codec rows).
  ONE visibility widening: SyncThreadSyncZip.zipEntryName widened
  package-private -> public so the phase34d JVM oracle
  (SyncConflictPolicyResolverTest, root package) keeps pinning it
  (behaviour unchanged; comment updated in both files).
  The lint baseline (scripts/lint-baseline.xml) was regenerated via
  scripts/bootstrap-lint-baseline.sh (creator-mode) because moving the
  8 files changed their baseline location paths AND the committed
  baseline was stale since phase24 — the creator-mode pass therefore
  folded in phase29–35-era warning findings as well: 1441 -> 1339
  entries, net SHRINK (so no --force needed; reviewed as a catch-up,
  not a weakening). Per-ID shifts (e.g. Untranslatable 0->190,
  IconLocation 97->4, RtlHardcoded 201->129, ApplySharedPref 54->67,
  ComposableNaming 0->5, VectorPath 0->6; four stale IDs vanished:
  SmallSp, UnsafeImplicitIntentLaunch, ExpiredTargetSdkVersion,
  IntentFilterExportedReceiver); 0 error-rank entries, and the verify
  gate's zero error-rank survivor assert still holds.
- Wave 36b Kotlin conversion (3 small classes, oracle-first):
  `GlobalWorkArea.java` (36 LOC) -> object + @JvmStatic;
  `LanguagePreferenceCodec.java` (116) -> object + @JvmStatic/@JvmField;
  `ProfileLineCodec.java` (171) -> object + @JvmStatic. Java static call
  surface preserved (all callers compile unchanged, verified with javap);
  null tolerance preserved (`LanguagePreferenceCodec` returns
  "" / SYSTEM_DEFAULT for null; `ProfileLineCodec.convertTo*` return "";
  `profileVersionPrefixOf(null)` returns ""; `stripProfilePayload(null)`
  returns null, pinned by a new ProfileLineCodecRouterTest row;
  `buildDecodedFieldArray` uses Pattern.compile("\t").split(pl) to keep
  Java String.split's trailing-empty-field drop semantics, pinned by a
  new ProfileLineCodecGoldenTest row). Note Kotlin `object` compiles to a
  PUBLIC final class where the Java originals were package-private `final
  class` — an undocumented-until-now widening inherent to Kotlin object;
  harmless (behaviour unchanged). ktlint clean (snake_case params/locals
  renamed camelCase; file-annotation blank line; import ordering).
- Lint crash class grew by ONE empirically-derived ID:
  `AutoboxingStateCreation` (compose-runtime 1.9.4, ICCE KaFunctionCall
  interface mismatch) surfaced when the Kotlin conversion enlarged the
  analysis visit set; registry id derived from the crash message itself
  (Smbsync2ComposeTheme.kt), disabled in SMBSync2/build.gradle per the
  phase35 derive-from-real-stack rule. AGENTS.md updated 3 -> 4 IDs.
- Deferral inventory (remaining Java and packages, recorded per MISSION_V3
  phase36 "defer the rest into the Compose waves as each screen is
  rewritten; record the deferral inventory"):
  - 100 `.java` files remain under src/main/java (~64k LOC). The largest
    overall are SyncTaskUtil.java (9106), SyncTaskEditor.java (6292),
    ActivityMain.java (5843), SyncThread.java (4984), SyncThreadSyncFile.java
    (3648), SyncThreadArchiveFile.java (2846), ImportOldProfileList.java
    (1865), GlobalParameters.java (1474), CommonUtilities.java (1211),
    ScheduleItemEditor.java (1151). In the root package the largest are
    SyncTaskUtil, SyncTaskEditor, ActivityMain, ImportOldProfileList,
    GlobalParameters, CommonUtilities, ScheduleItemEditor. The jcifs
    cluster is FROZEN Kotlin (shadow package) and not touched; the
    Utilities port cluster is Java (~14k LOC) and stays as-is for this
    wave.
  - SERIALISED-DTO / enclosing classes remain in
    `com.sentaroh.android.SMBSync2` (FROZEN): svUID-pinned by
    SerializableBoundaryInventoryTest — SyncTaskItem, SyncMessageItem,
    ScheduleItem, FileLastModifiedTimeEntry, SyncTaskEditor (carries
    SyncFolderEditValue), ImportOldProfileList (carries ProfileListItem);
    asserted NON-Serializable by the same test — SyncHistoryItem,
    SyncRequestItem, RemoteAuthInfo. ActivityMain stays in the root
    package (NOT Serializable; only its commented-out ActivityDataHolder
    was). Frozen in OTHER packages: com.sentaroh.jcifs.JcifsException
    (svUID pinned) and com.sentaroh.android.Utilities.TreeFilelistItem /
    ZipFileListItem. None moved.
  - Package restructure: only `com.sentaroh.smbsync2.sync` (the engine
    cluster above) landed. `.sync.adapters` (local/smb/saf/zip), `.ui.*`
    per screen and `.data` (repositories) are DEFERRED to the MVVM/Compose
    waves (phase37–39) where the screens are rewritten; the serialisation
    freeze governs every future rename (read-old shim + oracle required).
  - ActivityMain is NOT converted (LATE wave per plan; phase38 rewrites it
    in Compose — only the minimal subset phase37/38 need is expected to
    convert, deferring the rest into the Compose waves).
- Verify command used pre-commit: `VERIFY_BASE=phase35-toolchain make
  verify --layer full` (the delta-ratchet base must be the branch parent
  until the commit exists; default 2.55 is the programme-wide base and
  exposes the pre-rename .kt path at HEAD as unreadable — same mechanism
  CI's github.event.before pin handles). Result: ALL GREEN (format/lint/
  libs/deps/strings/ktlint/build/test 447 tests, 2 skipped, 0 failures/
  device emulator-5554; release SKIP no signing env, recorded downgrade).
- Changelog: EN+JA "Internal maintenance" bullet added to the 3.4.0
  section (engine package move + small support classes in Kotlin; no
  sync-behaviour change).

## phase37-mvvm (ViewModels + StateFlow + GP surgery + gateway)

- `SyncEngineGateway` seam added in `com.sentaroh.smbsync2.sync`
  (`DefaultSyncEngineGateway` default impl with injectable
  engineFactory/threadNamer; `SyncService.startSyncThread()` now calls
  `startSyncEngine(mContext, mGp, ntfy)`). Oracle:
  `SyncEngineGatewayTest` pins thread name/priority/start + pass-through.
- GlobalParameters surgery: 79 widget/adapter/listener fields peeled
  into `MainUiHolder` (`mGp.ui`, Java — exposes package-private
  `AdapterScheduleList`) and `NotificationHolder` (`mGp.notif`, Kotlin,
  `@JvmField`). Callers rewritten mechanically to `mGp.ui.*` /
  `mGp.notif.*` / `gp.ui.*` / `stwa.gp.ui.*`. Domain lists stay on GP.
  `ActivityMain.onDestroy` calls `mGp.ui.clearActivityReferences()`.
- Settings seam: `SettingsRepository` (plain interface) +
  `SharedPreferencesSettingsRepository` (commit-synchronous);
  `GlobalParameters` init/settings/load paths routed through it (leftover
  static shim helpers kept SharedPreferences-compatible plus repository
  overloads for `readAppStartupPasswordGatePref`/
  `writeAppStartupPasswordGatePref`/`ApplicationPasswordUtil.getApplicationPasswordHashValue`).
  Oracle: `SettingsRepositoryTest` (fake prefs; pass-through +
  commit count + IT-typo shim through the seam).
- `MainViewModel` (com.sentaroh.smbsync2.ui.main): `MainUiState`
  (currentTab, per-CAB CabSelectionState, messages, messageScrollPinned)
  exposed as StateFlow; `ActivityMain` pushes at the existing listener
  points (tab switch, three CAB refreshers, message feed callback wired
  into `CommonUtilities` message append + `reloadMigratedListsInPlace`,
  toggleMessagePin). No UI change; flow is one-way publishing until the
  Compose waves. Oracle: `MainViewModelTest`.
- Leftover: `.sync.adapters` remains deferred; `MainUiHolder.java`
  stays Java (package-private adapter type); activity-local confirm/
  progress dialog views live on the holder rather than inside
  ActivityMain for now.
- Verify: `VERIFY_BASE=phase36-kotlin make verify --layer full` ALL
  GREEN (457 tests, 2 skipped, 0 failures; emulator-5554 needed ~300MB
  freed by uninstalling stale side-loaded apps before install -r).

## phase38-compose-main (Main + editor + dialogs, in progress)

- Sub-step 38a — Schedule tab in Compose (first real Compose screen):
  - `SMBSync2/build.gradle`: no dependency change (Compose BOM 2025.11.00
    + material3/foundation/runtime already present; `collectAsState` rides
    the existing runtime — lifecycle-runtime-compose stays transitive)
  - `com.sentaroh.smbsync2.ui.main.ScheduleUiState.kt`:
    `ScheduleLabels` (6-locale strings from Context), `ScheduleRowState`,
    `ScheduleUiState`, `ScheduleViewModel` (StateFlow), pure
    `ScheduleUiStateMapper` (time-info/sync-profile formatting + row
    builder). Oracle: `ScheduleUiStateMapperTest` (all 5 schedule types,
    month-day 99, DOW mask, auto/selected profile, error/select-mode
    sync-button visibility).
  - `com.sentaroh.android.SMBSync2.compose.ScheduleTabScreen.kt`:
    `ScheduleTabHost.createView` (ComposeView + phase35 theme bridge +
    collectAsState), `ScheduleTabScreen` (LazyColumn, empty/disabled
    message, row with next-info/time-info/error, Switch/Checkbox,
    sync icon, long-press via combinedClickable), Java-facing
    `ScheduleTabListener` interface (row click/long-click, toggle
    enabled/checked, sync click/long-click).
  - `ActivityMain`: `ScheduleViewModel` + `ScheduleLabels` +
    `ScheduleTabListener` fields; `createTabView` attaches the ComposeView
    into `main_schedule_compose_container`; `publishScheduleTab()` builds
    rows from the live `mGp.syncScheduleList` and publishes via the
    adapter's new `setStateChangedCallback` (every `notifyDataSetChanged`
    refreshes the Compose state — the AdapterScheduleList mutation seam
    stays untouched for ScheduleUtil/SyncTaskUtil); the legacy ListView
    click/long-click listeners removed; `setScheduleTabMessage()` now
    just publishes; `syncScheduleListView` / `syncScheduleMessage`
    removed from `MainUiHolder`; `main_schedule.xml` is now a FrameLayout
    container only.
  - Device witness (emulator-5554): Schedule tab renders the Compose
    empty message ("Use the menu at the top right to create a new
    schedule.") and the disabled-schedule message; process stays alive
    across rotation 0/1 and across size 1080x2400 + 720x1280; empty-state
    text enlarges with system font scale (font scale 1.0 -> 1.3 witness).
  - Review fix-set (4-lens):
    - Select-mode checkbox uses `setScheduleContextButtonMode` (not
      NormalMode) — the legacy `setScheduleContextButtonNormalMode` in
      the checkbox listener would tear down the CAB on every checkbox
      tap; Compose makes the checkbox directly reachable.
    - Sync icon long-press hint is now a Compose TooltipBox anchored to
      the icon itself (legacy anchored to the ImageButton), not a popup
      anchored to the whole container.
    - Message precedence (`itemCount == 0` beats scheduler-disabled) moved
      into pure `ScheduleUiStateMapper.buildMessage` — pinned by test all
      three branches.
    - AdapterScheduleList dead `getView`/ViewHolder/NotifyEvent setters
      and the obsolete `schedule_sync_list_item.xml` layout removed
      (Compose is the only renderer); constructor no longer takes a layout
      id; new `setStateChangedCallback(Runnable)` is the only seam.
    - Test oracle strengthened: `getIndex` identity, `nextInfo`, composed
      `timeInfo`, select-mode `isChecked` true/false, empty input,
      scheduler-disabled flag, all weekday mask positions + all-zero +
      truncated mask, unknown schedule type, `buildMessage`, ViewModel
      publish.
    - ktlint file-suppress narrowed to `package-name` only (functions
      renamed camelCase per ktlint 1.8.0 `function-naming`).
  - DoD rows (phase38 screen DoD):
    - Device walkthrough ×2 sizes: PASS (1080x2400 + 720x1280, rotation
      0/1, process alive; empty + disabled messages rendered).
    - 6-locale spot: N/A at this sub-step (no new user-visible strings;
      all 17 reused keys verified present + placeholder-equal in all 6
      locales by the S0 gate and review).
    - S4 help screenshots: N/A (no schedule-tab row chrome in help
      assets; existing PNGs are permission chrome).
    - S0 Compose-string check: DEFERRED — gate scans `.kt` for R.string
      references (orphan parity) but not Compose literal strings; the
      only literals in Kotlin are the phase35 debug demo (to be deleted
      at the demo decision point), so the literal check lands with that
      deletion rather than exempting the demo now.
    - UX refresh items (CAB -> Compose top-app-bar, pull-to-refresh,
      undo-snackbar for task delete): DEFERRED to the later phase38
      sub-steps per screen-by-screen gating; behaviour frozen this step.
  - Deferred in phase38: Tasks tab, SyncTaskEditor, common dialogs,
    Compose-floor demo deletion decision (@Preview wrappers still in
    src/debug), UX refresh items and the Compose literal-string gate.
- Sub-step 38b — Tasks tab in Compose (second real Compose screen):
  - `com.sentaroh.smbsync2.ui.main.TasksUiState.kt`:
    `TasksLabels`, `TaskFolderRoots`, `TaskFolderDisplay` (internal/
    sdcard/usb/smb/(zip target) path+icon resolution; unknown
    sdcard/usb roots map to block icon + disabled), `TaskRowState`,
    `TasksUiState`, `TasksViewModel` (StateFlow), `TasksScrollRequest`,
    `TasksListScrollController` (monotonic request id; negative position
    ignored; visible-index feedback), `TaskRowTextProvider` (name-error
    seam), pure `TasksUiStateMapper` (`buildMessage`, active label,
    sync type incl. unknown `ERR`, status, master/target display,
    `buildRows` with name-error > wifi-error > lastSync - result >
    empty precedence, error > testMode > running colours, select mode /
    disabled master-or-target hiding the sync button). Oracle:
    `TasksUiStateMapperTest` (17 tests covering all branches + ViewModel
    publish + scroll controller).
  - `com.sentaroh.android.SMBSync2.compose.TasksTabScreen.kt`:
    `TasksTabHost.createView` (ComposeView + phase35 theme bridge +
    collectAsState), `TasksTabScreen` (LazyColumn, empty message, row
    with seq/name/active label/status/sync type/time, master+target
    path+icon rows, Checkbox or sync icon, TooltipBox long-press hint,
    running/testMode/error row backgrounds, LaunchedEffect consuming
    one-shot scroll requests and reporting visible index), Java-facing
    `TasksTabListener`.
  - `AdapterSyncTask`: rewritten as the mutation seam — dead
    `getView`/ViewHolder/`NotifyEvent` handlers and
    `sync_task_item_view.xml` removed; new constructor
    `(Context, ArrayList<SyncTaskItem>)`;
    `setStateChangedCallback(Runnable)` called from overridden
    `notifyDataSetChanged()`.
  - `ActivityMain`: `TasksViewModel`/`TasksLabels`/`TasksTabListener`
    fields; `createSyncTaskAdapter()`, `publishTasksTab()`,
    `createTasksTabListener()`; Compose host attached into
    `main_sync_task_compose_container`; legacy ListView click/long-click
    wiring removed; empty-message updates publish the Compose state;
    save/restore and move actions use `mGp.ui.tasksScrollController`.
    `MainUiHolder`: `syncTaskListView`/`syncTaskEmptyMessage` retired,
    `tasksScrollController` added. `SyncTaskUtil` temp-adapter ctor +
    scroll calls; `SyncTaskEditor` two `setSelection(count-1)` and
    `SyncThread` `setSelection(run_task)` switched to `requestScrollTo`.
  - Dead string `msgs_main_sync_list_array_no_last_sync_time` swept from
    all 6 locale files (strings gate 1132 names / 97 orphans green).
  - Docs: tasks-tab bullet added to EN+JA changelogs under 3.4.0.
  - Review fix-set (4-lens):
    - Legacy 1s debounce restored at the listener seam: `mTasksTabClickLocked`
      (editor open path) and `mTasksTabSyncLocked` (sync start) flags in
      `ActivityMain`, cleared via `mUiHandler.postDelayed(…, 1000)` —
      behaviour parity with the retired ListView click/button handlers.
    - Test oracle strengthened: target SMB hostname fallback (addr empty),
      target SDCARD/USB unknown-root disable (master+target, sdcard+usb),
      row-level master/target path+icon wiring, checked preserved in select
      mode, `smoothScrollTo(-1)` guard.
    - Build-lens note: four stale lint-baseline pins reference the deleted
      `sync_task_item_view.xml` — prune at next baseline bootstrap (lint
      ignores unmatched pins, gate holds).
    - Security-lens note: `TasksListScrollController.nextRequestId` is
      unsynchronised — callers are main-thread/uiHandler only (documented
      contract, latent only).
  - Deferred in phase38: SyncTaskEditor, common dialogs, Compose-floor
    demo deletion decision (@Preview wrappers still in src/debug), UX
    refresh items and the Compose literal-string gate.
- Sub-step 38c — History tab in Compose (third real Compose screen):
  - `com.sentaroh.smbsync2.ui.main.HistoryUiState.kt`:
    `HistoryLabels` (11 existing 6-locale keys), `HistoryTone`
    (`NORMAL`/`WARNING`/`ERROR`), `HistoryRowState`, `HistoryUiState`,
    `HistoryViewModel` (StateFlow), pure `HistoryUiStateMapper`
    (`formatStatusText`/`Tone`, `formatErrorTone`, `formatModeText`/
    `Tone`, `buildRows` with placeholder rows for empty `sync_prof`,
    safe null text handling, composed count/mode/elapsed/transfer
    strings). Oracle: `HistoryUiStateMapperTest` (9 tests covering all
    4 statuses + unknown, error-tone matrix, normal/test mode, full row
    formatting, test-mode error row, cancel/warning + checked/select
    propagation, placeholder/null fields, empty input, ViewModel).
  - `com.sentaroh.android.SMBSync2.compose.HistoryTabScreen.kt`:
    `HistoryTabHost.createView` (ComposeView + phase35 theme bridge +
    collectAsState), `HistoryTabScreen` (LazyColumn, scroll-controller
    request/visible feedback, placeholder filter), `historyRow` (seq,
    date/time/status, profile/requestor, counts, mode/elapsed, transfer
    speed, uncapped error text with warning/error tones, Checkbox in
    select mode else 48dp spacer), Java-facing `HistoryTabListener`.
  - Shared scroll seam rename: `TasksScrollRequest`/
    `TasksListScrollController` → `ListScrollRequest`/`ListScrollController`
    (TasksUiState.kt, TasksTabScreen.kt, MainUiHolder.java,
    TasksUiStateMapperTest.java). `MainUiHolder.historyScrollController`
    added alongside `tasksScrollController`.
  - `AdapterSyncHistory`: rewritten as the mutation seam — dead
    `getView`/ViewHolder/NotifyEvent checkbox handler removed; new
    constructor `(Context, ArrayList<SyncHistoryItem>)`;
    `setStateChangedCallback(Runnable)` called from overridden
    `notifyDataSetChanged()`. `sync_history_list_item_view.xml` retired
    from BOTH `layout/` and `layout-land/` (lint MissingDefaultResource
    caught the land leftover).
  - `ActivityMain`: `HistoryViewModel`/`HistoryLabels`/`HistoryTabListener`
    fields; `createHistoryAdapter()`, `publishHistoryTab()`,
    `createHistoryTabListener()` replacing the ListView item/long-click
    listeners (click lock now ALSO gates long-press and checkbox toggle
    for the 1s log-viewer window; log-viewer ACTION_VIEW path unchanged);
    Compose host attached into `main_history_compose_container`
    (`main_history.xml`; message console ListView remains for phase39);
    save/restore uses `mGp.ui.historyScrollController`; `releaseImageResource()`
    removed; `MainUiHolder.syncHistoryListView` retired.
  - Docs: history-tab bullet added to EN+JA changelogs under 3.4.0;
    AGENTS.md Compose-tab text updated. No new string keys (all 11
    status/mode/count/elapsed/transfer keys reused; strings gate green).
  - Review fix-set (4-lens; security + build CLEAN):
    - Null-safe `sync_error_text`/date/time mapping via `safeText` plus
      oracle coverage (legacy `getView` null-guarded error text).
    - Placeholder rows keep `selectMode = false` (legacy hid checkbox).
    - Error text no longer capped at 4 lines in Compose (legacy TextView
      wrapped fully); comma separator normalised to ", ".
  - DoD rows (phase38 screen DoD):
    - Device walkthrough ×2 sizes: PASS (emulator-5554, 1080x2400 +
      720x1280; History tab rendered Compose rows: succeeded row,
      error row with wrapped SMB error text, counts/mode/elapsed/rate,
      process alive 32591).
    - 6-locale spot: N/A (no new strings; all reused keys green in S0).
    - S4 help screenshots: N/A (no history-row chrome in help assets).
    - S0 Compose-string check: still DEFERRED (demo deletion decision
      pending; no new Kotlin literals except separators).
    - UX refresh items: still DEFERRED (behaviour frozen this sub-step);
      landscape compact-row variant retired with the ListView layout —
      stacked row renders in both orientations (Compose structural
      refresh, same pattern as 38a/38b).
  - Deferred in phase38: SyncTaskEditor, common dialogs, Compose-floor
    demo deletion decision (@Preview wrappers still in src/debug), UX
    refresh items and the Compose literal-string gate.
- Verify: `VERIFY_BASE=phase37-mvvm make verify --layer full` ALL GREEN
  (474 tests, 2 skipped, 0 failures; emulator-5554 device smoke; release
  SKIP no signing env, recorded downgrade).
- Sub-step 38d — Sync task editor form in Compose (fourth real Compose
  screen):
  - `com.sentaroh.smbsync2.ui.editor.SyncTaskEditorUiState.kt`:
    `SyncTaskEditorLabels` (existing 6-locale keys), `SyncTaskEditorFormState`,
    `SyncTaskEditorFolderRoots`/`Display`, `SyncTaskEditorUiState`,
    `SyncTaskEditorViewModel` (StateFlow), and pure
    `SyncTaskEditorUiStateMapper` (sync-type/WiFi mappings including
    legacy SPECIFIC_AP -> private address and debug-gated SYNC; form <->
    task-item round trip; legacy normalization constraints; option
    visibility matrix; folder display/icon resolution; filter/WiFi
    formatting). Oracle: `SyncTaskEditorUiStateMapperTest` in the lower-
    case test package `com.sentaroh.smbsync2.ui.editor` (13 tests:
    mappings, round trip, normalization, invalid legacy fallbacks,
    visibility matrices, folder displays, formatting, ViewModel).
  - `com.sentaroh.android.SMBSync2.compose.SyncTaskEditorScreen.kt`:
    `SyncTaskEditorHost.createView` (ComposeView + phase35 theme bridge
    + collectAsState), `syncTaskEditorScreen`, Java-facing
    `SyncTaskEditorListener`, form/filter/options sections, folder rows,
    dropdowns and check rows.
  - `SyncTaskEditor.java`: rewritten editor controller around
    `mDraftTask`/`mForm`/`SyncTaskEditorViewModel`; `onCreateView` hosts
    the ComposeView via `SyncTaskEditorHost`; `onBackPressedByHost`
    routes Cancel; `handleEditorFormChanged`/`applyEditorForm` preserve
    legacy confirmation/info dialogs and sync `mDraftTask` type before
    normalization; validation (`checkSyncTaskOkButtonEnabled`,
    `checkFilter`, `checkStorageStatus`, `checkMasterTargetCombination`)
    and folder-swap/filter/WiFi listeners retained; old editor view-ID
    methods removed; legacy folder-picker dialogs + helpers retained.
  - Resources: all four `edit_sync_task_dlg*.xml` layouts retired; two
    obsolete pre-layout-switch strings
    (`msgs_profile_edit_sync_folder_dlg_change_wifi_confition_has_private`,
    `msgs_profile_sync_task_dlg_wifi_ap_not_specified`) swept from all
    6 locale files (strings gate 1130 names / 97 orphans green). No new
    string keys.
  - Docs: task-editor Compose bullet added to EN+JA changelogs under
    3.4.0; AGENTS.md Compose-tab + phase31 editor-seam text updated with
    explicit deferral of Compose bottom-sheet folder/credential pickers.
  - Review fix-set (4-lens; security CLEAN; build low notes only):
    - Build notes: stale lint-baseline pins for retired editor layouts
      and deleted strings left for the Phase-4 baseline-drain ratchet
      (lint gate green; no unmatched-pin failure); retry count `"3"`
      confirmed legacy parity (`SyncTaskEditor.java` old save path).
    - Test oracle strengthened after review: full item -> form -> item ->
      form identity, previously unasserted read-side flags, invalid/
      out-of-range legacy fallbacks, detail/ZIP visibility branches,
      folder displays for known SDCARD/USB/internal/SMB/ZIP roots,
      option-label assertions, cleared-filter/base isolation, ViewModel
      initial/replacement state.
    - Docs review: AGENTS.md symbol name corrected to
      `syncTaskEditorScreen` and bottom-sheet picker deferral recorded;
      changelog wording narrowed to the edit form (pickers remain
      legacy). Icon-only Help contentDescription parity deferred with UX
      refresh (legacy layout had tools:ignore ContentDescription).
  - DoD rows (phase38 screen DoD):
    - Device walkthrough ×2 sizes: PASS (emulator-5554, 1080x2400 +
      720x1280; Add Sync task opened the Compose form, scrolled,
      expanded advanced options, opened/cancelled master folder picker;
      process alive 2502).
    - 6-locale spot: PASS (no new strings; two dead strings swept from
      all 6; S0 parity green).
    - S4 help screenshots: N/A (no editor chrome screenshots in help
      assets; help content describes options, unchanged).
    - S0 Compose-string check: still DEFERRED (demo deletion decision
      pending; no new Kotlin literals beyond separators).
    - UX refresh items: still DEFERRED (behaviour frozen this sub-step);
      legacy folder/credential pickers retained for the bottom-sheet
      follow-up.
  - Deferred in phase38: common dialogs, SMB/ZIP folder/credential
    pickers as Compose bottom sheets, Compose-floor demo deletion
    decision (@Preview wrappers still in src/debug), UX refresh items
    and the Compose literal-string gate.
- Verify: `VERIFY_BASE=phase37-mvvm make verify --layer full` ALL GREEN
  (513 tests, 2 skipped, 0 failures; emulator-5554 device smoke; release
  SKIP no signing env, recorded downgrade).
- Sub-step 38e — sync folder editor (SMB/ZIP credentials) as Compose
  bottom sheet:
  - `com.sentaroh.smbsync2.ui.editor.SyncFolderEditorUiState.kt`:
    `SyncFolderEditorLabels`, mutable `SyncFolderEditData` (Java-facing
    round trip from the svUID-pinned `SyncFolderEditValue`),
    `SyncFolderEditorEnv`/`FormState`/`UiState`, and pure
    `SyncFolderEditorUiStateMapper` (form/data round trip per folder
    type, SMB/ZIP validation incl. decrypt-failed messages, archive
    dirty/ok tracking, visibility matrix, keyword/archive sanitizers,
    Java-friendly `with*` helpers). Oracle:
    `SyncFolderEditorUiStateMapperTest` (7 tests in
    `com.sentaroh.smbsync2.ui.editor`).
  - `com.sentaroh.android.SMBSync2.compose.SyncFolderEditorSheet.kt`:
    Material3 `ModalBottomSheet` rendering all folder types (SMB,
    internal mount point, SDCARD/USB, ZIP, keyword insertion, archive
    options/preview, built-in help). Security: the sheet is its OWN
    dialog window, so it sets
    `ModalBottomSheetProperties(securePolicy = SecureFlagPolicy.SecureOn)`
    rather than relying on the editor window's FLAG_SECURE.
  - `SyncTaskEditor.java`: `editSyncFolder` now publishes the sheet state
    through `SyncTaskEditorViewModel.folderEditorState`; callbacks cover
    SMB host scan/share/remote-dir, local dir pickers, SDCARD/USB/ZIP
    pickers, help, warnings, OK/Cancel (incl. unsaved confirm). Old
    folder dialog listeners/view builders/checkers/field-help helpers
    removed; nested pickers remain legacy dialogs.
  - `SyncTaskUtil`: added primitive-args `selectRemoteDirectoryDlg`
    overload (delegates to `createRemoteFileList` +
    `remoteDirectorySelector`); removed obsolete Dialog-based
    scan/share/remote-dir helpers.
  - Resources: `edit_sync_folder_dlg*.xml`, `layout-land`/`layout-large`
    `edit_sync_folder_keyword.xml` and base keyword layout retired; five
    newly orphaned strings (`msgs_main_sync_profile_dlg_sync_folder_type_prompt`,
    `msgs_profile_edit_sync_folder_dlg_show_password`,
    `msgs_profile_edit_sync_folder_dlg_smb_protocol_prompt_title`,
    `msgs_profile_edit_sync_folder_dlg_smb_protocol_system`,
    `msgs_profile_edit_sync_folder_dlg_zip_encrypt_select_msg`) swept
    from all 6 locales (strings gate 1125 names / 97 orphans green).
  - Docs: folder-editor Compose bottom-sheet bullet added to EN+JA
    changelogs under 3.4.0; AGENTS.md Compose-tab + phase31 editor-seam
    text updated (sheet secure policy, retired layouts, remaining
    deferred items).
  - Device witness (emulator-5554): master sheet rendered at 1080x2400
    and 720x1280; target SMB sheet rendered at 1080x2400; process alive.
  - DoD rows: strings gate green; unit tests 520 executed / 2 skipped /
    0 failures; lint green; release remains the recorded SKIP (no signing
    env). S0 Compose-string check and UX refresh remain deferred with
    common dialogs/Compose-floor demo decision.
- Verify: `VERIFY_BASE=phase37-mvvm make verify --layer full` ALL GREEN
  (520 tests, 2 skipped, 0 failures; emulator-5554 device smoke; release
  SKIP no signing env, recorded downgrade).
- Sub-step 38f — common message dialogs + System info dialog in Compose:
  - `com.sentaroh.smbsync2.ui.dialog.MessageDialogUiState.kt`:
    `MessageDialogLabels`/`Tone`/`UiState` and pure
    `MessageDialogUiStateMapper` (type->tone for support/app fragments,
    blank button fallback, negative/showDismiss/cancelResult semantics,
    null title/message normalisation, colour passthrough on support
    builder only). Oracle: `MessageDialogUiStateMapperTest`.
  - `com.sentaroh.smbsync2.ui.dialog.SystemInfoDialogUiState.kt`:
    labels/state + pure `SystemInfoDialogUiStateMapper` (null message
    normalised to empty). Oracle: `SystemInfoDialogUiStateMapperTest`.
  - `compose/MessageDialogScreen.kt` + `SystemInfoDialogScreen.kt`:
    Material3 alert-dialog surface rendered inside each host's own
    `ComponentDialog` window (returned by the DialogFragments; created
    directly by `SystemInfoDialogHost`) — single window, not a nested
    `AlertDialog` composable. `Smbsync2ThemeSetting.discriminator`
    shares the setting->theme mapping (oracle moved to
    `Smbsync2ComposeThemeTest`).
  - `MessageDialogFragment`/`MessageDialogAppFragment`: rewritten to
    host a ComposeView while keeping bundle keys, NotifyEvent contract,
    BUG-19917 workaround and `DialogClusterConstantsTest` pins (the app
    fragment stays a framework `android.app.DialogFragment`);
    support/app type, icon, title-colour, danger, button/back and
    colour semantics preserved.
  - `ActivityMain.showSystemInfo`: now uses `SystemInfoDialogHost` +
    `SystemInfoDialogUiStateMapper`, preserving the API 33
    sensitive-clip copy payload and send-to-developer follow-up.
    Raw-Dialog FLAG_SECURE sites (password/settings/export/etc.) left
    untouched.
  - Resources: all five `common_dialog*.xml` layout variants retired
    (base, v14, large-v4, large-v14); no new user-visible strings
    (strings gate 1125 names / 97 orphans green).
  - Docs: phase38 Compose-tab seam updated in AGENTS.md; EN+JA
    changelogs gain the 3.4.0 common/System-info Compose line.
  - Device witness (emulator-5554): System info and a common
    confirm dialog rendered at 1080x2400 and 720x1280; Cancel/back
    preserved selection without deletion, OK deleted the selected
    history item; process alive; screenshots in `.verify/walk/`.
  - Review fix-set (4-lens; security CLEAN; build CLEAN): docs symbol
    corrected to `SystemInfoDialogUiStateMapper` + host window wording;
    tests strengthened to assert `tone` in both builders, app-wrapper
    null/showDismiss coverage added, theme-discriminator oracle moved to
    `Smbsync2ComposeThemeTest`.
  - DoD rows (phase38 screen DoD): strings gate green; unit tests 532
    executed / 2 skipped / 0 failures; lint/ktlint/format/build/device
    green; release remains the recorded SKIP (no signing env). S0
    Compose-string check and UX refresh remain deferred with the
    Compose-floor demo deletion/decision.
- Verify: `VERIFY_BASE=phase37-mvvm make verify --layer full` ALL GREEN
  (532 tests, 2 skipped, 0 failures; emulator-5554 device smoke; release
  SKIP no signing env, recorded downgrade).

- Sub-step 38g — phase38 tail: UX refresh + demo deletion + S0 Compose
  literal gate:
  - Compose-floor demo DELETED (decision): `ComposeFloorDemoHost.kt`,
    debug `ComposeFloorDemoPreview.kt`, `composeFloorDemoScreen` in
    `Smbsync2ComposeTheme.kt`, the About dialog's debug button + layout
    row and `ActivityMain.showComposeFloorDemo`; `src/debug` is absent
    (empty dirs removed). The phase35 ComponentDialog/ViewTreeLifecycle
    note is preserved in AGENTS.md.
  - S0 strings gate grew the Compose literal-string check: Kotlin
    sources (main+debug) are scanned for letter-bearing literals in
    Compose UI sinks (`Text("...")`, `text`/`contentDescription`/`title`/
    `subtitle`/`label`/`placeholder`/`supportingText = "..."`) after
    stripping comments; punctuation-only separators (", ") stay legal.
    The check passes on the converted tree (it would have flagged the
    deleted demo's literal labels).
  - Selection-mode CABs -> Compose selection bars (Schedule/Tasks/
    History): `com.sentaroh.smbsync2.ui.main.SelectionBarState.kt`
    (`SelectionAction` enum mirroring the retired cab menu ids,
    `SelectionActionEntry`, `SelectionBarState` snapshot) +
    `compose/SelectionActionBar.kt` (localized Close button, `sel/tot`
    title, horizontally scrollable action buttons; delete in error
    colour). Each UiState carries `selection`; pure `buildSelection`
    mappers in Schedule/Tasks/History mappers carry the retired CAB
    visibility rules (oracle tests added). `ActivityMain` no longer
    starts support ActionModes for these three tabs (`m*ActionMode`
    fields/CAB callbacks removed); listeners expose `onSelectionAction`/
    `onSelectionClose`, long-press/selection flows still drive the
    adapters (`setSelectMode`/`setShowCheckBox`), and the action
    handlers (`scheduleAction*`, `taskAction*`, history share/copy/
    delete/select-all) are unchanged. `cab_schedule.xml`/
    `cab_sync_task.xml`/`cab_history.xml` retired; `cab_message.xml`
    stays for phase39's console. History delete still waits for its
    async confirm (no eager exit).
  - Task delete undo snackbar: `TasksTabListener` gains
    `onSnackbarAction`/`onSnackbarDismissed`; `TasksViewModel` carries a
    separate snackbar StateFlow (survives `publish`); `TasksTabScreen`
    hosts a Material3 `SnackbarHost` overlay. `ActivityMain.taskActionDelete`
    now deletes the checked tasks immediately (same task-list/schedule/
    autosave semantics as `SyncTaskUtil.deleteSyncTask`), keeps a
    `TaskDeleteUndo` snapshot (deleted `SyncTaskItem`s + `si.clone()`
    schedule snapshot), and shows "<n> task(s) deleted" / "Undo"; Undo
    restores tasks + schedules and re-persists both lists.
  - Resources: new `msgs_undo`, `msgs_main_tasks_deleted_with_undo`
    and `msgs_help` ×6 locales (real translations); editor Help icons
    (task editor top + conflict policy, folder editor) get localized
    `contentDescription = labels.help` (closing the phase38d deferred
    icon-only-Help accessibility item). Empty tab states are centred.
  - Pull-to-refresh: consciously NOT added — the tab lists are
    reactive snapshots of in-memory adapters; a pull gesture has no
    honest reload source (recorded in AGENTS.md).
  - Gate fix: verify.sh's ktlint delta-ratchet now skips deleted `.kt`
    paths from the change set instead of failing on a non-existent
    path (demo deletion surfaced it); present-but-unreadable still
    fails closed.
  - Docs: AGENTS.md phase35/phase38/selection-race text updated;
    EN+JA changelogs gain the selection-bar/Help-label and task-delete
    Undo lines.
  - Device witness (emulator-5554): all three tabs long-press entry
    shows the Compose selection bar (`Close`, `1/N`, localized action
    labels); Tasks delete showed the `1 task(s) deleted`/`Undo`
    snackbar, Undo restored both tasks; Schedule/History selection
    bars opened and closed via `Close`; process alive (pid 14401).
  - DoD rows (phase38 tail): strings gate green (1128 names / 97
    orphans, Compose literal check green); unit tests 540 executed /
    2 skipped / 0 failures; lint/ktlint/format/build/device green;
    release remains the recorded SKIP (no signing env).
- Verify: `make verify --layer full` (base origin/2.55) ALL GREEN
  (540 tests, 2 skipped, 0 failures; emulator-5554 device smoke;
  release SKIP no signing env, recorded downgrade).

- Sub-step 39a — message console in Compose (rest of phase39 still open):
  - `com.sentaroh.smbsync2.ui.main.MessageConsoleUiState.kt`:
    `MessageConsoleLabels` (15 reused 6-locale keys), `MessageTone`
    (`NORMAL`/`WARNING`/`ERROR`/`SYNC_STARTED`/`SYNC_SUCCESS`/
    `SYNC_CANCEL`/`FILE_DELETE`/`FILE_REPLACE`), `MessageRowState`,
    `MessageConsoleUiState`, `MessageConsoleViewModel` (StateFlow), pure
    `MessageConsoleUiStateMapper` (header tone from category + message
    suffix rules, type tone with W/E fallback + delete/replace/cancel
    overrides, null-safe row fields, action-bar visibility/pin-label).
    Oracle: `MessageConsoleUiStateMapperTest` (7 tests).
  - `com.sentaroh.android.SMBSync2.compose.MessageConsoleScreen.kt`:
    `MessageConsoleHost.createView` (ComposeView + phase35 theme bridge
    + collectAsState), `messageConsoleScreen` (LazyColumn, scroll-controller
    request/visible feedback, auto-follow-to-bottom unless pinned,
    un-pin jump to bottom, selectionActionBar reuse), `messageRow`
    (date/time, title, path, type, message with the legacy color table),
    Java-facing `MessageConsoleListener`.
  - `AdapterSyncMessage`, `msg_list_item_view.xml` and `cab_message.xml`
    retired; `MainUiHolder` loses `syncMessageListAdapter`/
    `syncMessageListView`/`messageListViewMoveToBottomRequired` and gains
    `messageScrollController`; `CommonUtilities.putMsgListArray` just
    appends + invokes the callback; ActivityMain publishes snapshots and
    mail messages to both MainViewModel (phase37 pin) and
    MessageConsoleViewModel; long-press/clear/confirm-race and back/tab
    close rules wired; save/restore uses the message scroll controller.
  - Shared selection bar: `SelectionAction` gains `PIN`/`CLEAR`,
    `SelectionBarState` gains `titleText` (null keeps selected/total),
    SelectionActionBar targets CLEAR with the delete error color and
    hides an empty title.
  - Docs: message-console bullet added to EN+JA changelogs under 3.4.0;
    AGENTS.md Compose text updated. No new string keys (strings gate
    green). Device walkthrough/6-locale/S4 rows pending (phase39 rest).

- Sub-step 39b — settings tree in Compose (rest of phase39 still open):
  - `com.sentaroh.smbsync2.ui.settings.SettingsUiState.kt`:
    `SettingsEntry` (all 31 rows + Advanced SMB + security), `SettingsCategory`,
    `SettingsRowState`/`SettingsCategoryState`/`SettingsUiState`,
    `SettingsViewModel` (StateFlow), `SettingsKeys` (S2 frozen keys incl.
    legacy literal carriers and the timeout typo key), `SettingsValues`
    (pure snapshot + `fromPreferences`), `SettingsLabels`, pure
    `SettingsUiStateMapper` (notification/ringtone/vibrate summaries,
    LM-compatibility extended-security lockout, portrait/tablet
    exclusion, language codec labelling, week-number live summary,
    conflict bulk-limit parse, security composite summary, mgt-dir
    external-storage gate). Oracle: `SettingsUiStateMapperTest` (6 tests).
  - `com.sentaroh.android.SMBSync2.compose.SettingsScreen.kt`:
    `SettingsHost.createView` (ComposeView + theme bridge + collectAsState),
    `settingsScreen` (LazyColumn categories, checkbox/switch/list/edit/
    directory/action rows), list choice dialog, edit dialog, Compose
    directory picker (mountpoint writable probe + directory navigation +
    editable path, persists `mountpoint + path`), Java-facing
    `SettingsScreenListener`.
  - `ActivitySettings` rewritten as the Compose host: advanced SMB
    subscreen state (saved/restored, back returns to root), pref-change
    listener publishing snapshots, theme/language/font relaunch flows,
    SMB restore-defaults, security panel moved from SettingsFragment
    (legacy FLAG_SECURE Dialog retained). `SettingsFragment.kt`,
    `settings_frag.xml`, `activity_settings.xml`,
    `DirectorySelectPreferenceCompat.java`, `directory_select_preference.xml`
    retired; four now-dead XML summary strings swept from all 6 locales.
  - Docs: settings bullet added to EN+JA changelogs under 3.4.0;
    AGENTS.md Compose text updated. Device walkthrough/6-locale/S4 rows
    pending (phase39 rest).

- UI/UX modernisation programme 4 (`.opencode/plans/v4/UI_UX_PLAN.md`),
  sessions 1–4 landed: phase41 design tokens/components, phase42 Compose
  shell, phase43 settings IA (Essentials/search/Advanced), phase44
  settings polish:
  - `SettingsUiState.kt` grows `SettingsRowPresentation` +
    `trailingValue` on `SettingsRowState`; pure mapper gains
    `presentationFor` (TOGGLE/CHOICE/EDIT_VALUE/DIRECTORY/NAVIGATION),
    `supportingText` (dedupe trailing value vs summary) and
    `categoryAnchors` (search+essentials offsets). Oracle coverage added
    for presentation/affordance typing, trailing/supporting text,
    Advanced SMB trailing values and anchors.
  - `SettingsScreen.kt` restyled with grouped settings cards, section
    headers, M3 Switch toggles, trailing value+chevron rows, M3
    `ModalBottomSheet` list choices, restyled edit/directory AlertDialogs,
    imePadding and Advanced SMB header summary; entry wiring/enable gates
    and mapper data are unchanged, while display dedupes the trailing
    value against the summary (conflict-limit row stays summary-only;
    notification/ringtone/vibrate/log-count choices show trailing values).
  - Security panel moved to `ApplicationPasswordPanelScreen.kt` +
    `ApplicationPasswordPanelUiState.kt` (pure mapper oracle, ViewModel,
    ComponentDialog with FLAG_SECURE, inline confirm-remove; create/
    change still ride the existing ApplicationPasswordUtil dialogs and
    validation/crypto). `preference_application_password_dlg.xml`
    retired; `ActivitySettings` manifest gains adjustResize.
  - `MainShellScreen` overflow entries gain leading icons and a divider
    before log management (pure shell state unchanged).
  - Verification phase44: static gates green; unit suites green; device
    walkthrough (Standard/Light/Black + dynamic, French long-locale spot
    check, password create/toggle/remove round-trip, FLAG_SECURE window
    flag + screencap content blank). Changelog/S4 screenshots remain
    deferred to phase52.

- Session 12 / phase52 — Compose About, local Help and onboarding:
  - About moved from the legacy `about_dialog.xml` WebView to
    `compose/AboutDialogScreen.kt` (`AboutDialogHost`, `AboutDialogListener`)
    driven by `ui/about/AboutUiState.kt` (`AboutLabels`, `AboutUiState`,
    pure `AboutUiStateMapper`; oracle `AboutUiStateMapperTest`). It shows
    version/build text, the phase33 Functions/Privacy/Change Log/OSS
    documents, all nine bundled Help topics (task list, task editor,
    schedule, conflict policy, internal/SD/USB/SMB/ZIP folders) and the
    existing utilities with the same USB-UUID/select-storage gates.
  - Local viewing is `compose/LocalDocumentScreen.kt`
    (`LocalDocumentHost` + `LocalDocumentUiState.kt`; oracle
    `LocalDocumentUiStateMapperTest`): MarkdownJ conversion of bundled
    assets, Compose dialog hosting a WebView with JS/file/content access
    off and both `shouldOverrideUrlLoading` overloads returning true
    (links never leave the app). `SyncTaskEditor.showFieldHelp` and the
    schedule editor Help button now route through `LocalDocumentHost`;
    `about_dialog.xml` and `help_view.xml` are retired.
  - Onboarding is `compose/components/OnboardingCard.kt`; Tasks and
    Schedule empty states show concise next steps, permission rationale
    and a Help action. `TasksUiStateMapper.buildOnboarding` /
    `ScheduleUiStateMapper.buildOnboarding` return null once the list has
    an item, so the guidance clears automatically after the first
    task/schedule (unit oracles added). All new labels live in the six
    locale files (`msgs_about_version_format`, `msgs_about_dlg_information_title`,
    `msgs_local_document_load_error`, and the Tasks/Schedule onboarding
    keys).
  - Device witness (emulator-5554): cleared data -> Tasks empty state
    showed the onboarding card + Help; Help rendered bundled Sync Task
    Help in the local WebView; About showed `Version 3.4.0(295)` and the
    Information/Help lists; Open-source notices opened in the local viewer;
    Schedule empty state showed its explainer; creating a sync task and a
    schedule cleared both empty-state onboarding cards and rendered the
    list rows. No browser/chooser launch, process alive.
  - Verify: `make verify` ALL GREEN (full layer; 622 tests executed, 2
    skipped, 0 failures; lint/ktlint/format/strings/build/device green;
    release SKIP no signing env, recorded downgrade).
  - Session 13 screenshot recapture needed (not regenerated here): About
    dialog, OSS/local Help viewer, Tasks onboarding empty state and
    Schedule onboarding empty state. Changelog/release cut intentionally
    left untouched (out of scope).

- Session 13 / phase53 — motion, accessibility and UI QA closeout:
  - Motion: `ui/motion/Smbsync2Motion.kt` defines the restrained tokens
    (`SELECTION_MS` 150, `STANDARD_MS` 200, `EXPAND_MS` 220; pure
    `MotionTokensTest` oracle) and `compose/Smbsync2MotionEffects.kt`
    observes the system animator duration scale, snapping transitions and
    smooth scroll off at scale 0. Applied to tab empty/list crossfades,
    selection action bars, editor Advanced section, folder editor message
    banner and message-console pinned pill. No transition `label` literals
    (Compose strings gate).
  - Accessibility: settings and application-password switches gained
    screen-reader labels; History selection checkbox is labeled; editor
    and folder option rows meet 48dp touch targets; folder editor SMB
    share picker uses the folder icon; start/end padding audit found no
    hard-coded left/right/absolutePadding in Compose sources. Icon audit:
    XML menu assets are retired (action icons are Compose, using labels
    and theme/LocalContentColor tint); the one misleading share-picker
    glyph was corrected.
  - Contrast: `Smbsync2ComposeThemeTest` checks semantic status tokens on
    `surfaceContainerLow`/`surfaceContainer`/`surfaceContainerHigh` for
    Standard/Light/Black themes (the first pass against `surfaceVariant`
    exposed dark-theme error at 4.0931 < 4.5).
  - Device evidence (emulator-5554, API 35, 1080x2400 + 1600x2560 @ 320):
    fresh install, file/notification prompts, Tasks/Schedule onboarding,
    About, OSS viewer, local Help viewer, Standard/Light/Black + dynamic
    color, font scale 1.3/2.0, reduced-motion (animator/transition/window
    scale 0; process alive, tabs navigated) and 6-locale pass
    (en/fr/it/ja/ru/zh); TalkBack enabled for primary-flow sweep, then
    disabled. Screenshots live in `.verify/walk/phase53/`; reduced-motion
    evidence is saved as `reduced_motion_evidence.txt` and the post-fix
    TalkBack settings hierarchy as `talkback_settings.xml` there.
  - S4 ledger addendum (earlier phase33d pointer updated): About,
    OSS/local Help viewer, Tasks/Schedule onboarding empty-state
    recaptures done in the phase53 emulator walk; bundled help markdown
    carries no app-UI screenshot references, so no PNG asset changes were
    needed.
  - Docs: EN/JA changelogs updated under the unreleased section; AGENTS.md
    UI section updated with phase53 motion/accessibility notes.
  - Verify: `make verify` ALL GREEN (full layer; 625 tests executed,
    2 skipped, 0 failures; lint/ktlint/format/strings/build/device green;
    release SKIP no signing env, recorded downgrade). Post-fix TalkBack
    settings hierarchy sweep showed zero unlabeled interactive controls.
