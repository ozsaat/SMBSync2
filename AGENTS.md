# AGENTS.md — standing rules for coding agents and contributors

SMBSync2 is an Android SMB file-sync app, Java, inherited from upstream at
v2.55 and now maintained independently in this fork, modernised in phases.
Programme 1 is COMPLETE (`phase07-tests`); programme 2
(`.opencode/plans/v2/MISSION_V2.md`) is COMPLETE (3.3.0/294); programme
3's phase34 is COMPLETE (3.4.0/295, `phase34g-release`), phase35
(Compose floor) is COMPLETE (`phase35-toolchain`) and phase36
(Kotlinisation + package structure, first wave) is COMPLETE
(`phase36-kotlin`) and phase37 (ViewModels + StateFlow + GP surgery +
gateway) is COMPLETE (`phase37-mvvm`). The governing
plan for programme 3 (frictionless sync-conflict, Kotlinisation +
package restructure, MVVM, Jetpack Compose, UI refresh, 4.0.0 cut) is
`.opencode/plans/v3/MISSION_V3.md`; the v2 plan + RESEARCH_DOSSIER are
the historical record — where they disagree with MISSION_V3 on forward
work, MISSION_V3 wins.

PROGRAMME-3 STANDING DOCTRINE: (1) SERIALISATION-FQCN FREEZE — persisted
Serializable classes (schedule queues, history/message items) keep their
packages until a step lands read-old deserialisation shims + oracles;
(2) FEATURE-BEFORE-ARCHITECTURE — SATISFIED (the phase34 policy landed in
the Java engine first, additive-only); (3) COMPOSE-AFTER-MVVM — no
Compose screen before its ViewModel exists.

PLAN-READING DISCIPLINE (token budget): MISSION_V3 is 15KB — a full read
is acceptable ONCE per session when the work crosses phases; for any
single phase, `python3 scripts/plan-section.py <phaseNN>` extracts just
that section (default plan v3; pass the v2 path for historical
sections). MISSION_V2 (55KB) and the plan tomes are NEVER read whole —
extract the section you need. Before engine-feature, Kotlin,
package-rename, ViewModel or Compose work, read (or extract) the
relevant MISSION_V3 section first.

HISTORICAL RECORD: phase-by-phase / review-by-review narration (what
landed when, superseded dispositions, retrospective lessons) lives in
`.opencode/AGENTS-HISTORY.md` — grep it when a surface's history
matters; it is NOT loaded per turn. AGENTS.md carries only live rules.

Standing rule: when a landed gate invalidates a claim in this file,
update the AGENTS.md text in the same commit.

## Verify, never trust descriptions

- A green build log is not success: the APK must exist at
  `release/SMBSync2_debug.apk`, lint must have produced its XML. Assert
  artifacts, not exit codes alone (scripts/verify.sh does exactly this).
- Never weaken a gate to get green. Fix the finding or triage it in
  writing (`.audit/triage.md` for scanners; commit-message rationale for
  lint-baseline growth). `--allow-no-tests` is a LOCAL escape hatch
  only — CI must never pass it again.

## Environment pins (the frozen toolchain)

- The toolchain is pinned: **JDK 17 · Gradle 8.10.2 · AGP 8.7.3 ·
  KGP 2.3.20 · compileSdk 35 · targetSdk 33**. Source `scripts/env.sh`
  before ANY gradle/adb/sdkmanager command — an uncontrolled JAVA_HOME
  (e.g. the machine default 21) breaks reproducibility. Kotlin
  verification tooling: ktlint-cli 1.8.0 (sha256-pinned inside
  `scripts/verify.sh run_ktlint`, fetched on demand).
- `scripts/doctor.sh` (`make check`) verifies environment + repo hygiene;
  run it at session start.
- `local.properties` is intentionally absent — SDK location flows through
  `ANDROID_HOME` (default `~/Android/Sdk`). Never commit one.
- The lift matrix lives in the roadmap skill; toolchain moves happen only
  along it, one pinned step at a time, `make verify` green between steps.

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
  payload on every subsequent turn).
- SESSION PHASING: a phase session passing ~150 turns resumes as a NEW
  session with a short handoff summary — marathon sessions are the
  measured dominant token sink, and NEVER re-run a gate battery whose
  green result is already in context (`.verify/` logs persist; quote
  them instead).
- Freeze-before-modernise: no feature work interleaved with toolchain
  phases.

## Standing technical rules

- **Binary wall is DOWN** (phase24 jetifier exit; history in
  AGENTS-HISTORY): `SMBSync2/libs/` holds ONE binary —
  `MarkDownJ_0.4.jar`; the `libs` fingerprints gate
  (`scripts/lib-fingerprints.txt`) is an emptiness/allowlist assertion
  that pins its sha256 and FAILS on any non-allowlisted binary
  re-introduced; the `deps` gate (scripts/deps-gate.sh +
  dep-groups-allowlist.txt) is the primary mechanical control (bcprov
  PRESENCE at pinned 1.87 asserted; jcifs's slf4j/bcprov + metax's
  xmpcore excludes stay mandatory). Treat the classpath as fragile.
  `abc_ic_ab_back_material` is a PRIVATE appcompat 1.7.1 symbol relied
  on deliberately — a future appcompat lift must re-check it or vendor
  the vector.
- **Compose floor (phase35)**: compileSdk 35 (targetSdk STAYS 33; JDK/
  Gradle/AGP/KGP pins UNCHANGED — AGP 8.7.3 ceiling honoured). Pins:
  Compose BOM 2025.11.00 (ui/foundation/runtime 1.9.4, material3 1.4.0
  — the LAST line honouring minSdk 21 with minCompileSdk<=35; the 2026
  BOMs map to Compose 1.10+ = minSdk 23, activity 1.11+ needs
  compileSdk 36), activity-compose 1.10.1, viewmodel-compose 2.8.7.
  LINT-CRASH CLASS (recorded): intermediate pin sets crashed
  lintAnalyzeDebug at THIRD-PARTY detector load
  (IncompatibleClassChangeError against AGP 8.7.3's bundled lint
  kernel: compose-ui runtime lint.jar / lifecycle 2.9.4's
  NonNullableMutableLiveDataDetector via the ui-tooling ->
  activity-compose route — K2 analysis API). The FINAL pin set loads
  the registry clean and NO lint IDs are disabled beyond the
  pre-existing MissingTranslation PLUS exactly FOUR third-party
  detector IDs that crash ANALYSIS when visiting ANY Kotlin file —
  FrequentlyChangingValue + RememberInComposition (compose-runtime
  1.9.4), NullSafeMutableLiveData (the registry id of
  lifecycle-livedata-core 2.9.4's NonNullableMutableLiveDataDetector;
  in-graph via activity-compose 1.10.1 -> viewmodel-savedstate 2.9.4),
  and phase36's fourth: AutoboxingStateCreation (compose-runtime 1.9.4,
  ICCE KaFunctionCall interface mismatch, surfaced once the Kotlin
  conversion grew the visit set — registry id derived from the crash
  message itself).
  Derived from the observed crash stacks, not guessed — an interim
  broad guessed list was removed; it minted 38 UnknownIssueId
  warnings (also: the livedata DETECTOR class name is NOT its issue
  id; disabling a guessed id leaves the detector live AND mints
  UnknownIssueId noise). Never disable guessed IDs — change the PIN
  or derive from the real stack. The resolved graph still carries
  lifecycle 2.9.4 nodes (activity-compose 1.10.1's POM declares them
  directly) — resolution order with the ui-tooling-free graph keeps
  the registry loadable; a future bump re-testing this crash rides
  the AGP lift-matrix step. Theme bridge (RECORDED
  DECISION): AppUsedTheme 0 -> darkColorScheme background/surface
  0xFF303030; 2 (Black) -> darkColorScheme 0xFF000000 (pure black = the
  MainBlack style overrides); 1 -> lightColorScheme 0xFFC0C0C0;
  error <- text_color_error (0xFFFF0000 in every ThemeColorList
  table, ThemeUtil); other roles ride M3 BASELINE palettes because the
  XML themes themselves only override a handful of roles on baseline M3
  parents (phase33a) — mirror that inheritance. Dynamic color: pref ON
  + API 31+ -> dynamicDark/dynamicLightColorScheme (Black re-forces
  background/surface black after .copy — verified on-device), else
  static (counterpart of DynamicColors.applyToActivityIfAvailable's
  tiering). Bridge lives in
  `SMBSync2/src/main/java/com/sentaroh/android/SMBSync2/compose/
  Smbsync2ComposeTheme.kt`; the STATIC half is the pure
  `smbsync2StaticColorScheme(usedTheme)` pinned by
  `Smbsync2ComposeThemeTest` (src/test, pure-JVM oracle — update the
  test if the mapping ever changes). phase38g DECISION: the phase35
  Compose-floor demo (About dialog's mGp.debuggable-gated row,
  ComposeFloorDemoHost, composeFloorDemoScreen and its debug @Preview)
  is DELETED now that real Compose screens exist; the release APK is
  no longer retaining a demo. Host note kept: a ComposeView needs a
  ComponentDialog (plain android.app.Dialog windows have NO
  ViewTreeLifecycleOwner and crash onAttach); phase38 hosts Compose in
  activities or returns ComponentDialog from dialog hosts. @Preview
  wrappers, if added later, live in src/debug (ui-tooling-preview is
  debugImplementation; main sources cannot import it or release
  compilation breaks); verify.sh's format/ktlint/layer nets and the
  strings-gate R.string/Compose-literal scans cover src/debug when it
  exists (src/main+src/debug; src/test/androidTest stay OUT by
  design). Device drill witness (emulator-5554,
  phase35): all 4 states render — Standard bg ~(48,48,48) + M3 dark
  surfaces, Light silver 0xFFC0C0C0 + M3 light surfaces, Black pure
  (0,0,0), Dynamic (pref ON, API 35) shows wallpaper-shifted accent
  (178,197,255) vs static (208,188,255) with 1280 differing px in the
  title zone; the demo dialog survived all four (process alive).
- **Locale parity**: 6 locales (en/fr/it/ja/ru/zh). English strings live
  in `values/en_string_resource.xml` (`values/strings.xml` is an empty
  placeholder); each translated locale is
  `values-<lc>/<lc>_string_resource.xml`. Help assets, privacy/
  description md follow the same 6-locale pattern. Anything user-visible
  added for EN must reach all locales (or be consciously deferred with
  rationale) — the S0 strings gate (`scripts/strings-gate.sh`, in
  `make verify`) enforces name parity, placeholder parity, asset-pointer
  resolution and the orphan allowlist ratchet (upstream disabled
  MissingTranslation lint, so that gate is the net).
- **Help/changelog assets ship in the APK**: `SMBSync2/src/main/assets/`
  is user-facing documentation, not developer docs — treat edits there
  as product changes.
- **Manifest fragility**: most components carry explicit
  `android:exported`; don't refactor the manifest casually. The shortcut
  activities stay `exported="true"` BY DECISION (legacy INSTALL_SHORTCUT
  protocol needs launcher-uid startActivity) — do not "fix" them without
  re-opening that decision. ActivitySettings and SyncService are explicitly
  private. The exported ActivityIntentHandler accepts only START_SYNC
  (absent extras = automatic, otherwise only a String SyncProfile) and
  AUTO_SYNC (no extras). Missed-schedule taps use its private
  ScheduleReplay activity. SyncService validates both routes again.
- **Storage-era code paths**: targetSdk 33 today; any storage/alarm/FGS
  code touched must remain era-consistent (no API calls requiring >33,
  nothing >31 in the storage paths). targetSdk changes ride their own
  phase, never a compileSdk change.
- **Numbered copies (phase68)**: V1 records are shared path and timestamp
  pairs. ZIP keys are relative entry names without an archive ID. A quiet
  save, unavailable volume or failed probe cannot prove removal. Keep
  unknown records without probing SMB during saves. Fail publication
  visibly if more than 100,000 unreferenced records are unverifiable.
  Reuse an occupied numbered slot only on an exact key and destination
  timestamp match. A mirror also requires the base master to spare a
  recorded slot. Apply staged ZIP changes only after publication.
- **Sync confirmation (phase66)**: keep the Java monitor in
  `ConfirmHandshake`. Publish after registration, invoke AIDL outside
  the monitor and reply with the displayed prompt ID. Restore only the
  live snapshot after rotation, resume or callback replacement. A lost
  callback cancels a pending question. Manual prompts survive backgrounding
  while bound. Unattended ASK still uses Keep Both. Never turn a missing
  reply into approval or add a timeout. Preserve per-run sticky choices
  and the shared file/directory delete choice.
- **Local SMB (phase65)**: use `LocalNetworkAddressGuard` for selection
  and probes, then `LocalSmb` for handles. Only an unknown name gets
  local name fallback. All returned answers must be local. Keep the
  selected numeric address, IPv6 scope and explicit port through each
  operation. Keep share enumeration and discovery on `ShareContext`
  because jcifs rebuilds the IPC pipe URL without the custom port.
  Reject URL overrides and leave DFS referrals disabled
  because jcifs has no app approval hook for the next server. Preserve
  separate discovery dialect ranges and the effective auth settings in
  `JcifsAuthTest`. Do not copy system properties into auth contexts.
- **Private diagnostics (phase64)**: mask SMB account fields regardless
  of editor preferences. App diagnostics must omit SMB and ZIP exception
  payloads and SMB packet dumps from Logcat, logs, Messages and
  notifications. The frozen JcifsAuth context setup still prints a
  CIFSException on configuration failure. Keep this separate from
  authentication and listing failures. Use
  `DiagnosticPrivacy` for status codes and error categories. Server,
  share and file names are still operational data and can identify users.
- **Credential wrapping (phase59)**: keep legacy, app-password and v10
  initialization under the single process-wide `KeyMaterialPersistence`
  lock. A failed preference commit can still change the in-memory value.
  Do not use uncertain material until a process restart. Preserve v9 reads
  after a v10-only failure. Check the tier marker before creating an OAEP
  alias and obtain both durable keys before internal writes or autosave
  retention. Never infer first use from an invalid blob or a missing
  preference beside an encrypted profile.
- **Internal task lists (phase60)** use checked, same-directory stages.
  Publish the first v9 copy without replacement before publishing v10.
  Select by newest modification time, with v10 winning ties. A failed or
  unsupported load blocks sync and automatic saves. Never substitute an
  older list silently. Explicit import recovery preserves the previous
  v10 privately. Historical formats have no record count or trailer, so
  clean truncation at a record boundary can look like a valid shorter
  list, including a real delete-all.
- **Import and storage boundaries (phase62)**: read external backups
  through bounded `ProfileInput`, including the password probe. Validate
  the entire preview before publishing tasks or exportable settings.
  Keep disconnected mounts visible for review. Check current volumes,
  tree IDs, expanded endpoints and listed children again in the engine.
  A leading slash in a task directory is relative to its volume. Never
  fall back to another volume or restore arbitrary preference keys.
- **External backups (phase63)**: keep the export password local to the
  operation. Check close, publication, final bytes and import preview
  before reporting success. Use the matching SAF tree for removable
  storage through API 29. Only verified autosaves can trim older
  generated backups to 50. Report incomplete cleanup separately.
- **History result logs (phase55)**: treat history column 15 as untrusted.
  Use `ResultLogFiles` at open and deletion time, including retention and
  maintenance. Only regular files with generated names directly under
  the active management directory's `result_log` qualify. The phase27
  completion marker also covers custom directories and cannot establish
  ownership of an old path. Keep unavailable logs' history rows readable.
- **Per-app language**: API 33+ reads/writes the system per-app locale
  store DIRECTLY via `android.app.LocaleManager` at Application
  attachBaseContext (`Smbsync2Application`) — appcompat 1.7.1's
  `AppCompatDelegate.get/setApplicationLocales` silently no-ops at
  Application time. PRECEDENCE: the OS store is render truth; the legacy
  `settings_screen_theme_language` pref is the settings-screen
  persistence and the one-shot migration source (marker key,
  `GlobalParameters.syncAppLocalesFromLegacyPref`); an OS-level clear is
  honoured and normalised back into the pref; settings import propagates
  the imported language to the store AND normalises the pref. Stored
  value domain is BCP-47 CODES ("en".."it"; "0"=system default) —
  `LanguagePreferenceCodec` is the S2 read-old/write-new shim; exports
  keep the legacy numeric index for pre-phase29 import compat. A new
  locale MUST grow the codec table, the test literal, the test's
  per-file expectations AND all 6 res values arrays +
  res/xml/locales_config.xml together — pinned mechanically by
  `LanguagePreferenceCodecResParityTest`. DOWNGRADE SHARP EDGE: a
  pre-phase29 binary reading a normalised code pref crashes at every
  activity start — recovery = wipe app data or re-import from a
  legacy-index export. POST_NOTIFICATIONS is runtime on 33+: requested
  ONCE at first cold start (persisted marker) + on schedule-enable;
  denial is survivable (syncs/schedules run silently). Notification
  channels are CREATE-IF-ABSENT.
- **Vector/icon work**: lint validates VectorDrawable path SYNTAX, not
  ink PLACEMENT — an icon/vector change must ship a rendered-ink device
  witness or a `MsVectorGeometryTest`-class geometry oracle. Menu/AB
  action icons must carry `appv7:iconTint="?attr/colorControlNormal"`
  (or equivalent) so untinted white vectors stay visible on light
  action-bar surfaces.
- **Java style**: spaces not tabs (the format gate checks). Don't delete
  comments explaining vintage quirks without recording the quirk
  somewhere durable.
- **Kotlin style** (since phase13): `.kt` sources live under
  `src/main/java` (no separate kotlin dir — layer detection + gates key
  on that path); the format tabs-ratchet and ktlint delta-ratchet gate
  cover them — new/touched Kotlin must be ktlint-clean, findings are
  fixed, never baselined; conversions follow the oracle-first doctrine
  (MISSION_V2 test posture), one trivial class proves the pipeline per
  wave.
- **Package structure (phase36, first wave)**: the sync engine cluster
  lives in `com.sentaroh.smbsync2.sync` (lowercase root — the plan's
  proposal: SyncThread*, FileLastModifiedTime, ReadSmbFilelist,
  SyncConflictPolicyResolver). Serialised/Serializable DTOs and their
  enclosing classes STAY in `com.sentaroh.android.SMBSync2` (FQCN freeze):
  SyncTaskItem, SyncMessageItem, ScheduleItem, FileLastModifiedTimeEntry,
  SyncTaskEditor (carries SyncFolderEditValue), ImportOldProfileList
  (carries ProfileListItem) — svUID-pinned by
  `SerializableBoundaryInventoryTest` (FQCN + svUID literals; UNCHANGED);
  ActivityMain stays in the root package (not Serializable — only its
  commented-out ActivityDataHolder was); SyncHistoryItem, SyncRequestItem
  and RemoteAuthInfo stay put and are asserted NON-Serializable by the
  same test. `com.sentaroh.jcifs` stays FROZEN (its JcifsException svUID
  is pinned too). `.sync.adapters` is deferred; `.data`, `.ui.main` and
  `.notification` landed in phase37
  (`com.sentaroh.smbsync2.data.SettingsRepository` +
  `SharedPreferencesSettingsRepository`; `ui.main.MainViewModel`;
  `notification.NotificationHolder`); any future rename needs a read-old
  shim + oracle.
  `SyncThreadSyncZip.zipEntryName` is PUBLIC since phase36 (widened for
  the root-package test oracle).
- **GlobalParameters surgery (phase37)**: widget/adapter/listener
  fields are OFF GlobalParameters. Activity-view + shared
  dialog/schedule/notification state lives on `MainUiHolder`
  (`mGp.ui`, root package — Java because it exposes package-private
  `AdapterScheduleList`; ScheduleUtil/SyncThread still write its
  dialog/schedule text/views) and `NotificationHolder` (`mGp.notif`,
  `com.sentaroh.smbsync2.notification`); domain lists (`syncTaskList`,
  `syncScheduleList`, `syncHistoryList`, `syncMessageList`) stay on GP.
  `MainUiHolder.clearActivityReferences()` is called from
  `ActivityMain.onDestroy`. GlobalParameters' own
  settings-load/seed/load paths run through the plain
  `SettingsRepository` seam (private `settingsRepositoryFor(c)` +
  public `mGp.settingsRepository`, lazily filled) —
  SharedPreferences-backed, synchronous commit, keys byte-identical
  (S2 frozen keys; the phase30 IT-typo startup-password shim has
  repository variants); DataStore stays rejected. Remaining
  direct-`PreferenceManager` call sites outside GP init/settings/load
  (GP static helpers, ActivityMain, SyncTaskUtil, ScheduleUtil,
  KeyStoreUtil, ActivitySettings) are the follow-up inventory.
  `SyncService.startSyncThread()` launches the engine via
  `SyncEngineGateway` (`DefaultSyncEngineGateway` replicates the
  `SyncThread(c,gp,ntfy)` + name + MIN_PRIORITY + start contract).
  `ActivityMain` pushes tab/CAB/message-feed state into
  `MainViewModel` (StateFlow; no UI change — the flow is one-way
  publishing until the Compose waves) and the message feed callback is
  `mGp.ui.messageListChangedCallback`.
- **Compose main tabs (phase38, in progress)**: the Schedule tab is the
  first screen rendered in Compose — `ScheduleTabHost`/`ScheduleTabScreen`
  (ComposeView in `main_schedule_compose_container`) driven by
  `ScheduleViewModel` + `ScheduleUiStateMapper` (pure formatting oracle
  `ScheduleUiStateMapperTest`); `ActivityMain` remains the owner of the
  list and the `AdapterScheduleList` mutation seam, publishing snapshots
  via the adapter's `setStateChangedCallback`. `syncScheduleListView` /
  `syncScheduleMessage` retired from `MainUiHolder`. The Tasks tab is now
  Compose too (phase38b): `TasksTabHost`/`TasksTabScreen` in
  `main_sync_task_compose_container`, driven by `TasksViewModel` +
  `TasksUiStateMapper` (oracle `TasksUiStateMapperTest`), with
  `AdapterSyncTask` as the same mutation-seam pattern; scroll
  save/restore and jump-to-running ride
  `MainUiHolder.tasksScrollController` (`ListScrollController`, the
  shared scroll seam renamed from TasksListScrollController in phase38c);
  `syncTaskListView` / `syncTaskEmptyMessage` and
  `sync_task_item_view.xml` retired; dead string
  `msgs_main_sync_list_array_no_last_sync_time` swept from all 6 locales.
  The History tab is now Compose too (phase38c):
  `HistoryTabHost`/`HistoryTabScreen` in
  `main_history_compose_container` (the message console ListView stays
  for phase39), driven by `HistoryViewModel` + `HistoryUiStateMapper`
  (oracle `HistoryUiStateMapperTest`), with `AdapterSyncHistory` as the
  same mutation-seam pattern; scroll save/restore rides
  `MainUiHolder.historyScrollController` (same `ListScrollController`);
  `syncHistoryListView` / `sync_history_list_item_view.xml` retired.
  The task editor is now Compose too (phase38d):
  `com.sentaroh.smbsync2.ui.editor.SyncTaskEditorUiState.kt` carries
  `SyncTaskEditorLabels`/`SyncTaskEditorFormState`/folder DTOs,
  `SyncTaskEditorUiState`, `SyncTaskEditorViewModel` and the pure
  `SyncTaskEditorUiStateMapper` (type/WiFi mappings, form/task-item
  round trip, normalized option visibility, folder/format helpers;
  oracle `SyncTaskEditorUiStateMapperTest`), and
  `com.sentaroh.android.SMBSync2.compose.SyncTaskEditorScreen.kt`
  (`SyncTaskEditorHost` / `syncTaskEditorScreen`) renders the form in a
  ComposeView inside the existing `SyncTaskEditor` Fragment; the
  Fragment keeps the draft/validation seam, while `ActivityMain` keeps
  the host/FLAG_SECURE/back dispatch. The `edit_sync_task_dlg*.xml`
  layouts retired; two obsolete pre-layout-switch strings were swept
  from all 6 locales. The sync-folder editor is now a Compose
  `ModalBottomSheet` too (phase38e): `SyncFolderEditorUiState.kt`
  (`SyncFolderEditorLabels`/`SyncFolderEditData`/`SyncFolderEditorEnv`/
  `SyncFolderEditorFormState`/`SyncFolderEditorUiState` + pure
  `SyncFolderEditorUiStateMapper`, oracle
  `SyncFolderEditorUiStateMapperTest`) and `SyncFolderEditorSheet.kt`
  rendered from the editor host's ComposeView with
  `ModalBottomSheetProperties(securePolicy = SecureFlagPolicy.SecureOn)`
  (the sheet is its own dialog window, so the flag must be set there,
  not inherited); `SyncTaskEditor` maps `SyncFolderEditValue`
  (svUID-pinned, unchanged) to/from the mutable data class, keeps the
  archive preview/help/validation glue and still runs the nested SMB
  host-scan/share/remote-directory pickers and local/SAF file pickers as
  legacy dialogs. The `edit_sync_folder_dlg*.xml` + keyword layouts and
  old folder-dialog listeners retired; five newly orphaned strings were
  swept from all 6 locales. The common message dialogs and the System
  info dialog are now Compose too (phase38f):
  `com.sentaroh.smbsync2.ui.dialog.MessageDialogUiState.kt` +
  `SystemInfoDialogUiState.kt` carry labels/state and pure mappers
  (oracles `MessageDialogUiStateMapperTest` /
  `SystemInfoDialogUiStateMapperTest`), while
  `compose/MessageDialogScreen.kt` + `SystemInfoDialogScreen.kt` render
  a Material3 alert-dialog surface inside their own `ComponentDialog`
  window (returned by the DialogFragments; created directly by
  `SystemInfoDialogHost`; single window, not a nested `AlertDialog`
  composable). `MessageDialogFragment` / `MessageDialogAppFragment`
  keep their bundle keys, NotifyEvent contract, BUG-19917 workaround
  and `DialogClusterConstantsTest` pins (the app fragment stays a
  framework `android.app.DialogFragment`); `ActivityMain.showSystemInfo`
  uses `SystemInfoDialogHost` + `SystemInfoDialogUiStateMapper`
  (sensitive-clip copy and send logic preserved). `Smbsync2ThemeSetting`
  shares the setting->theme mapping. The `common_dialog*.xml` layouts
  retired; raw-Dialog FLAG_SECURE sites (password/settings/export/etc.)
  remain untouched. phase38g closes the phase38 tail: the three Compose
  tabs render their multi-selection actions in an in-screen
  `SelectionActionBar` (shared `SelectionBarState`/`SelectionAction`
  model in `.ui.main`, pure per-tab `buildSelection` mappers) replacing
  the framework ActionMode CABs; the `cab_schedule`/`cab_sync_task`/
  `cab_history` menu XMLs are retired (the message-console `cab_message`
  stays for phase39). Task delete skips the confirm dialog and shows an
  Undo snackbar in the tasks tab. Phase70 keeps one expiring deletion
  in `TasksViewModel`, in memory only. Restore available task names and
  only the matching schedule owners whose manual task lists still match
  the deletion result. Preserve other edits and last-run timestamps.
  History and Schedule deletes keep their asynchronous confirmations.
  Editor Help icons now carry localized `contentDescription` (`msgs_help`).
  Pull-to-refresh is intentionally NOT added: the tab lists publish
  reactively from in-memory adapters, so a pull gesture would have no
  honest reload source. S0 strings gate grew the Compose literal-string
  check (letter-bearing literals in Text/`text`/`contentDescription`/
  `title`/`label`/etc. sinks fail). The Compose-floor demo is deleted.
  Phase39a moves the message-console pane to Compose too
  (`MessageConsoleScreen`/`MessageConsoleHost` in `main_history.xml`'s
  `main_message_compose_container`, driven by `MessageConsoleViewModel` +
  `MessageConsoleUiStateMapper`, oracle
  `MessageConsoleUiStateMapperTest`): long-press opens the in-screen
  action bar (`SelectionAction.PIN` toggles auto-scroll freezes with the
  phase30 toast/polarity parity, `CLEAR` keeps its confirm dialog and
  closes the bar only after the confirm resolves), the list follows new
  messages to the bottom unless pinned, and `AdapterSyncMessage` /
  `msg_list_item_view.xml` / `cab_message.xml` are retired.
  Phase39b moves the settings tree to Compose too:
  `SettingsScreen`/`SettingsHost` + `SettingsViewModel` +
  pure `SettingsUiStateMapper` in `com.sentaroh.smbsync2.ui.settings`
  (oracle `SettingsUiStateMapperTest`) host the whole root settings list
  and the Advanced SMB sub-screen inside `ActivitySettings`;
  `SettingsFragment`, `settings_frag.xml`, `activity_settings.xml`,
  `DirectorySelectPreferenceCompat` + `directory_select_preference.xml`
  are retired. Frozen keys live in `SettingsKeys` (S2 byte-identical,
  legacy literal carriers kept), summaries/gates/relaunch flows carry
  over 1:1. Phase43 adds the Essentials card, search
  (`SettingsSearchMatcher`) and the labelled Advanced section; phase44
  polishes the surface with grouped `smbsync2SettingsGroupCard` cards,
  Switch toggles, trailing value+chevron affordances
  (`SettingsRowPresentation`; pure `presentationFor`/`supportingText`/
  `categoryAnchors`), M3 `ModalBottomSheet` list choices and the
  Compose `ApplicationPasswordPanelScreen` inside a FLAG_SECURE
  `ComponentDialog` (`ApplicationPasswordPanelUiState`/ViewModel +
  oracle; legacy `preference_application_password_dlg.xml` retired);
  the shell overflow export/import entries carry leading icons and a
  divider before log management. UX refresh beyond the tail items (e.g.
  S4 screenshot regeneration) remains deferred.

- **Feedback surfaces (phase50)**: shared `compose/components/Smbsync2Feedback.kt`
  provides `smbsync2DialogCard`/`smbsync2AlertDialog` (single
  ComponentDialog-backed window; `SecureFlagPolicy` supported),
  `smbsync2MessageBanner` and `smbsync2SnackbarHost`. `MessageDialogScreen`
  and the settings edit/directory dialogs render through the shared card;
  `ProgressBarDialogFragment` and `CommonDialog.showProgressSpinIndicator`
  are Compose inside ComponentDialog (`progress_bar_dlg_fragment.xml` /
  `progress_spin_indicator_dlg.xml` retired) while keeping the Bundle-key/
  NotifyEvent/BUG-19917/update descriptors intact. Irreversible confirms
  (schedule/history deletes, clear-all messages, result-log deletion) use
  the "D" danger confirmation; sync-task delete keeps the undo snackbar
  (never both). The POST_NOTIFICATIONS rationale is
  informational with Allow / Not now; the phase29 once-on-cold-start +
  schedule-enable timing and channels are unchanged.

- **Help/onboarding (phase52)**: About is now a Compose dialog
  (`compose/AboutDialogScreen.kt` + `ui/about/AboutUiState.kt` with pure
  `AboutUiStateMapper`, oracle `AboutUiStateMapperTest`) showing version,
  the phase33 documentation links (functions/privacy/changelog/OSS) and
  all bundled Help topics plus the conditional utilities (USB UUID,
  select storage). Documents and Help open the in-app local viewer
  (`compose/LocalDocumentScreen.kt` + `LocalDocumentUiState.kt`,
  MarkdownJ -> Compose-hosted WebView with navigation and network
  loads blocked). Phase71 keeps the document policy before the Markdown
  body, permits inline styling and removes the unused log FileProvider.
  Keep log viewing in-app and exports independent of FileProvider.
  `SyncTaskEditor.showFieldHelp` (editor +
  schedule editor Help) routes through `LocalDocumentHost`, and the
  legacy `about_dialog.xml`/`help_view.xml` layouts are retired. Tasks
  and Schedule empty states show a non-blocking `onboardingCard`
  (next steps, permission rationale, Help action) that clears when the
  first item exists; pure `buildOnboarding` mappers are oracle-tested.
  No external send/share/browser surfaces were reintroduced (phase51
  boundary holds). S4 recapture for About, OSS/local Help viewer and
  Tasks/Schedule onboarding empty states landed at phase53 (ledger in
  `.opencode/AGENTS-HISTORY.md`; help markdown assets carry no UI
  screenshots, so no PNG asset edits were needed).

- **Motion/accessibility QA (phase53)**: restrained Compose motion lives
  in `ui/motion/Smbsync2Motion.kt` (`SELECTION_MS` 150, `STANDARD_MS` 200,
  `EXPAND_MS` 220; pure oracle `MotionTokensTest`) and
  `compose/Smbsync2MotionEffects.kt` (`rememberSmbsync2MotionEnabled`
  observes `Settings.Global.ANIMATOR_DURATION_SCALE`; scale 0 snaps and
  disables smooth scroll). Applied to tab empty/list transitions,
  selection bars, the editor's Advanced section, the folder-editor
  message banner and the message-console pinned pill. Accessibility
  sweep added screen-reader labels to settings/password switches and the
  History checkbox, 48dp touch targets on editor/folder option rows and
  corrected the SMB share-picker icon; `Smbsync2ComposeThemeTest` checks
  semantic status-token contrast on tonal container surfaces for
  Standard/Light/Black. Session 13 evidence: 6-locale visual pass
  (en/fr/it/ja/ru/zh), font scale 1.3/2.0, phone + tablet sizes, all
  themes + dynamic color, reduced-motion navigation and TalkBack primary
  flow traversal (screenshots/evidence in `.verify/walk/phase53/`).

## Contracts that regenerate (never hand-edit)

- `scripts/lib-fingerprints.txt` ← `scripts/update-lib-fingerprints.sh`
  (regenerate on intentional jar change; never hand-edit).
- Lint baseline (`scripts/lint-baseline.xml`) ←
  `scripts/bootstrap-lint-baseline.sh` only (AGP-8 creator-mode
  protocol); growing it is a reviewed decision recorded in the commit
  message. lintDebug FAILS on any new error-rank finding the baseline
  doesn't pin, and verify.sh additionally asserts zero error-rank
  survivors in the post-filter report. Draining the baseline is the
  Phase-4 ratchet.

## Testing posture

- Suites live under `SMBSync2/src/test/java` (pure-JVM seam) and
  `SMBSync2/src/androidTest` (device drills, release layer only — see
  AGENTS-HISTORY for the drill inventory and row semantics).
- `make verify`'s test gate: NO-SOURCE ⇒ FAIL; real suites ⇒
  count-asserted from the XML (failures>0, all-skipped, executed==0 all
  FAIL; individual skips are visible but allowed). The gate counts
  observed executions from the results XML — never a hardcoded constant;
  a suite landed at 28 and grows.
- Device/emulator smoke (install + launch + process-alive) is the
  everyday behavioural gate for UI-adjacent changes: run `--layer full`
  with a booted emulator attached, else the device gate reports
  UNVERIFIED.
- Silent-skip protection: no `Assume.` / early-return-on-missing-device
  patterns that green-pass on missing environments — skip = not
  verified. Coverage numbers are never cited as evidence; the suite
  list and its failure behaviour is.
- Codec/route details (phase29 per-app-language codec, phase26 credential
  v10 ladder, S8/S4 ledgers) are in AGENTS-HISTORY.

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
  hosted runners). Downgrades are recorded as labeled PASS/SKIP rows in
  the verify output, never silent; the release layer reports a loud SKIP
  row without signing env vars and is disclosed in the ALL GREEN summary
  line. CI therefore never exercises R8 or the androidTest drills.

## Known repo quirks (do not "fix" silently)

- `gradlew` was checked in mode 644 by upstream (Windows artifact);
  doctor restores the bit — keep it out of "unrelated" diffs.
- `release/` is a gitignored OUTPUT directory the build copies APKs into
  (naming quirk of the inherited build) — do not confuse with sources.
- Full-screen editor host seams (phase31 promotion invariants — do not
  refactor casually): `SyncTaskEditor` is a plain `Fragment` hosted in
  `main_screen.xml`'s `sync_task_editor_container` FrameLayout overlay.
  Since phase38d its form is a ComposeView (`SyncTaskEditorHost` /
  `SyncTaskEditorScreen.kt` / `syncTaskEditorScreen`) driven by
  `SyncTaskEditorViewModel`; the
  Fragment still owns the draft/validation seam and the host still owns
  container/FLAG_SECURE/back dispatch and reload deferral.
  Registration is REFERENCE-GUARDED on the host (`syncTaskEditorOpened`
  no-ops when the slot is held by the same fragment; `syncTaskEditorHidden`
  clears container/FLAG_SECURE/action-bar only for the CURRENT editor —
  a replaced fragment must not steal the successor's slot; no counter
  exists: the reference IS the depth). Back presses route from
  `ActivityMain.onKeyDown` through `onBackPressedByHost()` into the same
  Cancel-button logic; the outer sync-folder editor is a Compose
  ModalBottomSheet hosted from the editor's ComposeView (own dialog
  window, secured via `SecureFlagPolicy.SecureOn`), while nested
  SMB/local file-picker dialogs REMAIN Dialogs with their own windows.
  Phase64 secures the SMB server, share, remote folder, create-folder
  and remote filter pickers individually. Local pickers and ordinary
  message dialogs do not inherit the editor flag. `setRetainInstance(true)` is
  kept deliberately (carries edit state across same-process activity
  recreation), while the `mTerminateRequired` guard self-removes a
  process-death-restored instance. Phase69 rebuilds editor helpers on
  every attach and drops them on detach. Keep task and sheet drafts in
  memory only. `EditorSession` rejects obsolete picker replies. Retained
  draft confirmations may resume on the replacement view. Dispatch Add
  and Copy completion to the current host. Keep the outgoing window
  secure during recreation. `MainUiHolder.retainedUiRebinding` prevents the
  last unbind from triggering clean-exit process death during editor
  or pending task Undo recreation
  and resets when the replacement connects. Defer `setContentView` in
  `reloadScreen` itself, including startup permission/settings refresh
  and ordinary rotation. Replay once on final close via
  `mReloadScreenDeferredByEditor`. Two idempotent re-asserts close the
  config-recreation stranding: `ActivityMain.reapplySyncTaskEditorHostState()`
  at the onCreate tail AND the reloadScreen tail, plus
  `SyncTaskEditor.onStart()` re-asserting `syncTaskEditorOpened(this)`.
- Selection async-confirm race class: an action whose confirm dialog
  resolves asynchronously must NEVER clear the selection eagerly before
  the dialog resolves — the exit clears the flags/checkboxes the
  positive handler still reads. The surviving pattern: the positive
  handler exits the selection itself (History delete leaves its
  selection until the confirm resolves and then calls
  `exitHistoryCab()`; Schedule/Tasks positive handlers re-read live
  state behind the modal). The phase39 message-console ActionMode
  (`cab_message.xml`) keeps the same rule (`mode.finish()` only after
  the confirm resolves). Selection-bar action visibility is computed in
  the pure per-tab `buildSelection` mappers (oracle-tested), mirroring
  the retired CAB visibility rules; ui-disable asymmetry is deliberate
  strip-era parity.
- Inert-since-phase30 pref: `settings_playback_ringtone_volume` — its
  settings ROW is deleted (with its SeekBarPreference widget class +
  strings, swept from all 6 locales), but the KEY-CARRYING string +
  every reader STAY (S2 read-old discipline: GlobalParameters
  default-seed + load, SyncTaskUtil export line, the debug dumps —
  import/export round-trip unaffected).
- Historical quirks (debug_apk blob, phantom .gitignore entries, the
  IT typo-key shim, help-copy sweeps, orphan-drawable ratchets) are
  recorded in AGENTS-HISTORY.md.
