# Phase 24 device smoke — Stage H: jetifier exit (FULL-layer walkthrough)

T1 (gate-driven, from `make verify` device row): install + launch + pidof
ALIVE on emulator-5554 (Android 15/API 35 image). The walkthrough below is
the aar-exit behavioural gate MISSION_V2 names: "FULL-layer device
walkthrough (every tab, dialog, SD/USB path)". The build exercised is the
FIRST with zero Utilities aar, jetifier off, vanilla Maven bcprov.

Honest scope note (same posture as phase22/23): this session's model
cannot READ image attachments, so the visual pass is evidenced by
RETAINED SCREENSHOTS (.verify/spotcheck/p24-*.png, 9 captures) +
uiautomator view-hierarchy dumps (text-content assertions, retained in
/tmp/opencode/p24smoke/) + PID stability + zero-FATAL logcat across the
entire session (logcat cleared at walkthrough start; the 7 FATALs found
in the pre-clear buffer were all dated 12-06 — a prior session's testing,
none from this build).

## Surfaces exercised, with render/behaviour evidence

Main screen (ported CustomViewPager + CustomTabLayout + tab strip):
- Tasks tab: task rows render (names, COPY/AUTO badges, master/target
  paths, last-result timestamps, context-button strip);
  TAB TAPS navigated Task→Schedule→History→Messages (dumps ui03/04/05).
- Schedule tab: "Press add button..." empty-state + footer render.
- History tab: entries render (07:02:37 row).
- Messages tab: message list renders (NonWordwrapTextView rows,
  timestamps, "Started sync task:...", per-request accept lines).
- Overflow menu (CustomContextMenu cluster): opened twice; all visible
  items render (Show log/Export/Import/Manage log files/DB maintenance/
  Settings/Battery optimization/Kill/About/System info).
- About SMBSync2 dialog (nested tab-pager, MarkDownJ About rendering):
  Functions/Privacy/Change Log tabs ALL tapped and rendered (Privacy
  sections, Change Log "2021-06-17 Ver2.54" content visible).
- Manage Log Files dialog (THE aar-res-sensitive screen: inflates both
  log_file_list_dlg.xml layouts whose ImageButton src is the exfiltrated
  @drawable/abc_ic_ab_back_mtrl_am_alpha; adapter is the R-repointed
  CommonLogFileListAdapter): renders WITHOUT inflation failure; the
  Enable Logging confirm (MessageDialogFragment port) accepted;
  checkbox state flips; SAVE rotated the log for real —
  files/log/SMBSync2_log_2026-12-08_06-52-26-715.txt exists on device
  (run-as ls, CommonLogWriter); the archived-log list row rendered with
  name/date/time/size. Send-to-developer flow walked to the password
  step (dialog renders; email-client leg is hardware/emulator-mail
  dependent — the zip-write leg of this flow is phase23's device-verified
  surface, exercised on the same ZipUtil port, and the JVM fixture suite
  pins it byte-exactly).
- Database maintenance confirm (MessageDialogAppFragment port): renders;
  dismissed.
- Settings (framework PreferenceActivity): full preference list renders
  (Synchronization/Error Handling/Wi-Fi Locking/Sync History/Prevent
  Sleep/Don't-Compress list/Path to Configuration Files/USB UUID List).
- POST_NOTIFICATIONS runtime dialog appeared (first launch post-revoke),
  Allow granted — notification permission flow intact.
- Edit Sync Task dialog (SyncTaskEditor): opens with all fields;
  master-folder tap opened Edit master folder (DirectorySelectPreference
  port — CustomSpinnerAdapter storage spinner): Internal Storage→
  SDCARD selected → "List Directories" opened the SAF file-select tree
  (FileSelectDialogFragment + TreeFilelistAdapter — the phase22-deferred
  tree flow, now exercised on the aar-less build): the emulator's
  virtual SD (/storage/1B0C-2710/) listed entries with mtimes; navigated
  INTO Android/ → data/ (subtree listing works); Select returned the
  chosen dir to the preference UI ("Android" shown); quit-without-saving
  confirm (another ported dialog) rendered and OK'd.
- Real sync: the top-bar Sync ran ALL tasks (messages show
  "Started sync task:p20local,p23zip,p23smoke-zip"); p20local
  COPY → **07:02:37 Succeeded** (result row + history row); the engine,
  notification, and logging pipelines all ran on the aar-less dex.
  (p23zip rows Error — its target dir was deleted between sessions;
  pre-existing condition, unrelated to this change; it errored
  identically before phase23's review commits.)
- Cold stop/relaunch at walkthrough end: alive (fresh PID), still
  zero FATAL.

NOT exercised / T3 honesty (labels, not silence):
- Physical SD/USB SAF (real removable hardware): UNVERIFIED — emulator
  SD is a virtual DocumentsProvider; the physical-card paths remain a
  labelled T3 row, same as phases 18/20/22/23.
- SMB against a real share: not part of this walkthrough (no network
  share on the emulator); the SMB wire path is unchanged by this step
  (jcifs pin + excludes untouched) and stays discharged-at-phase27
  per the plan.
- Email-client handoff for the send-log leg: emulator has no mail app
  configured; the leg's zip-write core is covered as described above.

Gate rows at commit time: ALL GREEN (verify full layer), device row
alive, **338 tests / 0 failures** (2 disclosed su-probe skips), release
SKIP row documented (no signing env, per phase08 protocol).
