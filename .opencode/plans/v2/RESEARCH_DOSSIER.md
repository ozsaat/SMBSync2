# Research dossier — V2 modernisation programme (2026-12-02)

Source: 5 parallel research agents + 4 reviewer-lens audits + first-hand
verification of every load-bearing claim. This dossier is the EVIDENCE BASE for
MISSION_V2.md; it is durable reference, not the executable plan — the plan is
`.opencode/plans/v2/MISSION_V2.md`, which supersedes the original prompt's work
queue (phases 00-07 landed; V2 starts at phase08).

## State at programme start

- branch `phase07-tests` (all 7 phases committed); verify battery green;
  28 JVM-pure JUnit4 tests; lint baseline wired; binary wall down (codelibs
  jcifs 2.1.39, bcprov 1.87 strip, metax 2.19, Utilities aar noslf4j repack).
- Pins: Gradle 8.10.2 · AGP 8.7.3 · JDK 17 · compileSdk 34 · targetSdk 29 ·
  minSdk 21 · jetifier ON (Utilities aar) · nonTransitiveRClass=false.
- Install-block incident: Play Protect "unsafe app" on debug-cert
  v1+v2-only APK. NOT the Android-14 targetSdk<23 floor (target 29 is fine).
  Primary fix: stable-key release signing (+v3). Residual Play Protect
  prompts on self-builds are a fact of life — "Install anyway" is the
  designed escape, never disable Play Protect globally.

## Research themes and headline findings

### 1. UI/UX surface (explore agent)

- 7 manifest activities; ActivityIntentHandler ALSO in CATEGORY_LAUNCHER
  (manifest:121, duplicate drawer icons). About dialog has its own nested
  tab-pager. ActivityNotification exists to ring+vibrate then killProcess
  (ActivityNotification.java:54-64).
- Editors are dialogs: SyncTaskEditor = 6,188-line DialogFragment;
  ScheduleItemEditor/EditSyncTaskList/EditUsbUuidList = raw
  android.app.Dialog factories; SyncTaskUtil = 8,742-line dialog factory.
- ZERO theme definitions in app res — Main/MainLight/MainBlack live inside
  the Utilities aar (parents Base.Theme.AppCompat*). AppUsedTheme custom
  attr + ThemeColorList (11 hardcoded ARGB ints in aar bytecode) consumed
  at 128 app sites. M3 is structurally blocked until aar resources are
  app-owned.
- 15 ListViews / 1 RecyclerView; 71 CheckedTextViews; 35 Spinners; 34 raw
  Dialog constructions; ~150 dialog-spawn sites; 1,276 findViewById; 26
  layout-land/layout-large duplicate files.
- Menu: 20 items, 62 findItem mutations, 3 items dead/hidden. Context
  button strips: 37 slots, long-press-only labels. 4 tabs with heavy
  History/Message overlap. ~35 preference rows on deprecated
  android.preference.PreferenceActivity (isValidFragment unconditional).
- Launcher icon = drawable PNG, no adaptive layer; ~65 glyph designs across
  app+aar; 18 orphaned app drawables.
- Top-10 UX simplifications ranked (menu collapse, kill killProcess dance,
  History/Message merge, contextual actions, editor-as-screen, settings
  regroup, progress consolidation, dead-weight drop, About single page,
  password-activity merge + LAUNCHER dedup).

### 2. Architecture + Kotlin (general agent)

- GlobalParameters (935 LOC) is the shared-state bus: queue, ThreadCtrl,
  AIDL callback stub, wakelocks, AND ~100 widget/adapter references
  (GlobalParameters.java:200-298); extends aar CommonGlobalParms;
  SyncReceiver builds a THIRD instance (SyncReceiver.java:74-77).
  MODE_MULTI_PROCESS deprecated+lying (2-process app: ":Notify").
- SyncThread family = 1 Thread + 4 static-helper classes (~12.3k LOC);
  cancellation via monitor wait/notify on aar ThreadCtrl objects; engine
  recursion into SyncService for queue drain. Coroutines rewrite = engine
  redesign, RECKLESS. Leave threading alone; wrappers only at the
  SyncService seam (startSyncThread = the single seam,
  SyncService.java:731-734).
- No SQLite/Room anywhere. Persistence = 5 bespoke codecs: profile_v9.txt
  (9 versioned formats, line-escaped, AES-encrypted internally),
  history.txt (TSV, 500 cap), .messages (5000 cap), schedules as
  control-char blob in SharedPreferences, lflm index zip. Room/DataStore =
  overkill for a bounded-dataset sync tool; codecs need TESTS, not DB swaps.
- Kotlin adoption: no annotation processors → no kapt; KGP 2.2-2.3 band
  brackets Gradle 8.10.2/AGP 8.7.3 (pin 2.3.20 per build-reviewer);
  jvmTarget 1.8 must match Java 1.8 exactly; format gate regex is
  .java-only → .kt silently escapes (silent-skip doctrine violation).
- First cohorts: com.sentaroh.jcifs facade (under phase07 oracles) BUT
  JcifsFile (290 LOC) is 98% untested — oracles needed pre-J2K. DTO cluster
  second; wave-2 tests first. SyncTaskItem hazards: fullwidth-k field
  `syncTasｋGroup` (U+FF4B, SyncTaskItem.java:43) invisible to current
  serialisation test; isSame() (~90 comparisons) has 0 oracles; data
  classes forbidden without equality audit; serialVersionUID=1L pinned
  SyncTaskItem.java:41. Serializable DTOs cross the :Notify process
  boundary — inventory + pin serialVersionUIDs pre-conversion.
- GP surgery ladder (peel UI refs → SettingsRepository → ViewModels) is
  the MVVM precondition; ViewModel retrofit before surgery = dual state
  ownership. :core:sync Gradle module = only after in-repo decoupling + wave-2
  engine tests.

### 3. Security hardening (general agent + security-reviewer audit)

Findings F1-F17 (High: implicit-exported intent handler; exported receiver
accepting private timer actions; plaintext-credential export opt-out path;
java.util.Random master key; Med: FileProvider universe grant, shortcut
export, unpermissioned broadcasts, deterministic aar EncryptUtil crypto —
fixed salt, IV=MD5(key), 1024-iter PBE, world-readable mgt dir (folded into
phase26 records + phase27 relocation), release unsigned/unminified/no v3,
PendingIntent mutability, registerReceiver flags; Low: SHA1 password hash,
FLAG_SECURE (lands in phase30/31/33 as screens are re-skinned), clipboard,
WebView safe).
Corrections from the security-lens audit:
- F1 nuance: no arbitrary profile injection — task names validated against
  existing list (SyncService.java:360); capability = start existing tasks
  + enumerate names.
- sec01 split: Random→SecureRandom is migration-free; key ROTATION folds
  into sec06's single PROF-9→v10 migration (avoid double credential-store
  migration).
- H1+H3 (release signing + apksigner gate) promoted to the FRONT of the
  programme (user's motivating pain, zero prerequisites).
- R8 AFTER aar port (keep-rules against soon-deleted bytecode = trap;
  reflection exists at CommonUtilities.java:565, SyncTaskEditor.java:2595).
- Zip password also in plaintext export path (SyncTaskUtil.java:8389
  region) — sec03 covers whole record.
- FileProvider meta-data key must stay android.support.FILE_PROVIDER_PATHS
  (androidx looks up the legacy string).
- sec04 needs androidx.core ≥1.9 for RECEIVER_NOT_EXPORTED — conscious
  bump recorded.
- FLAG_SECURE scope extends to M3-era credential dialogs.
- requestLegacyExternalStorage deletion belongs to the targetSdk-30 step.

### 4. targetSdk ladder (general agent)

- Install-block verdict: Play Protect/auto-blocker class, device-side;
  targetSdk-29 passes the Android-14 floor (23). Ladder groundings:
- 30: MANAGE_EXTERNAL_STORAGE hybrid recommended (personal sideload; engine
  is java.io.File-based with SAF side-channel already for SD/USB).
  requestLegacyExternalStorage dies; temp/cache relocation off Android/data;
  storage abstraction = promote existing SafFile dispatch to LocalFileSync
  interface AFTER the 30 step.
- 31: explicit-export pin on ActivityMain (ActivityIntentHandler landed
  phase11); FLAG_IMMUTABLE on ALL PI sites — LANDED EARLY at phase12
  (targetSdk 29; step-time count 5 live constructors, not this audit's 7 —
  the extra 2 were commented-out code: ShortcutMakeAutoSync.java:67,
  ActivityMain.java:5554); remaining here: SCHEDULE_EXACT_ALARM flow +
  inexact fallback; bg-FGS-start fallback. [Phase12-review erratum,
  scratch-mutation-verified on the phase12 tip: UnspecifiedImmutableFlag is
  Warning-rank while targetSdk<31 (lint 8.7.3 filterIncident demotion), so
  a bare-flag reintroduction passes today's lint gate; it graduates to
  error-rank (Fatal default) only at this phase's targetSdk-31 lift.]
- 33: POST_NOTIFICATIONS flow; RECEIVER_NOT_EXPORTED (landed phase12 for
  the 2 SyncService runtime receivers); channels
  delete+recreate each launch wipes user edits — fix here; per-app language
  via AppCompatDelegate (needs appcompat 1.6+; lands with androidx refresh).
- 34+: dataSync FGS type cheap when forced; 35 = 6h FGS timeout redesign —
  STOP at 33 per roadmap.
- minSdk: no forcing function. Backlog-grade decision (ASK the user about
  the device fleet first — never a rider on any step; MISSION doctrine #4).
  A 21→23/24 raise unlocks the newest AndroidX line (appcompat 1.8+,
  material 1.14+, fragment 1.9+) at the cost of dropping Android 5.x/6.x
  installs.

### 5. Dependencies + jetifier exit (general agent + build-reviewer)

- androidx refresh set (compileSdk 34 stays): appcompat 1.7.1, material
  1.13.0 (M3-capable), fragment 1.8.9, recyclerview 1.3.2 (1.4.0 needs
  compileSdk 35 — defer), viewpager 1.0.0. Late-2026 line (appcompat 1.8+,
  material 1.14+, fragment 1.9+) requires minSdk 23 — blocked at 21.
- Utilities aar used-surface census: 35 imported symbols across ~46 files;
  port cost ~4-6k LOC across 30-35 classes + resource exfiltration. Stages
  A'→H with hard rules: same-FQCN atomic cluster swap via
  repackage-utilities-aar.sh (NOT new packages — that's the phase06 ICCE
  trap); binary-compat discipline (public fields, serialVersionUIDs,
  CipherParms serialised into profiles); aar cluster partition must respect
  internal edges (CommonDialog references support Fragment).
- slf4j: keep in-repo real-package org.slf4j stub; exclude transitive
  slf4j-api + bcprov from codelibs jcifs coordinate. slf4j-android REJECTED
  (loses log-file funnel).
- Maven-ise now: metadata-extractor 2.19.0, codelibs jcifs 2.1.39 (both
  sha256-identical to Central). MarkDownJ = POM-only on Central; keep pin
  or swap commonmark-java 0.33.0 (product change, docs-reviewer).
- zip4j 1.3.2-mod → 2.11.6: ATOMIC with embedded-jar strip + aar zip-cluster
  port (duplicate FQCNs otherwise). Stay on 2.11.x while jvmTarget 1.8.
- Compile options: jvmTarget 1.8 stays (do not lift to 17 casually — re-dex
  blast radius; lift later as deliberate step).

### 6. Test-posture audit (test-reviewer)

- Blocking oracle gaps to fix IN the plan: JcifsFile pre-J2K oracles
  (close() level-1 no-op, renameTo null-guard, URL getters, level
  predicates) + RemoteAuthInfoTest; SyncTaskItem ObjectStreamClass
  field-name pin (incl. U+FF4B) + serialVersionUID + isSame differential
  table; EncryptUtil v9-ciphertext FIXTURES (time-seeded encrypt ⇒
  self-round-trip is a tautology); format gate .kt widening.
- Conversion PRs: additions-only rule on src/test (oracles never edited to
  match new behaviour).
- Utilities port stage-honest gates: A + G = JVM-test-gated; B SAF =
  device-gated + pure-fn oracles; C-F = device-gated. NotifyEvent ctor
  takes Context — port must keep context unused-by-logic for JVM testability.
- Profile v10: dual-reader across THREE ladders (import lines, internal
  decrypt, filename selection — SyncTaskUtil.java:5761-5859); old binaries
  silently skip unknown versions → v9 safety copy or documented lossy
  downgrade; extract pure codec with golden-line fixtures first.
- Device tiers: T1 smoke (always) / T2 scripted adb (SDK-step DoD rows) /
  T3 physical-only → labelled UNVERIFIED. Add aapt2 badging
  targetSdk/minSdk assertion to verify.sh (anti-ride-along).

### 7. Docs/locale audit (docs-reviewer)

- verify.sh has ZERO strings logic; MissingTranslation disabled ⇒ only net
  is reviewer discipline → add strings gate (name parity, placeholder
  parity, asset-pointer resolution, orphan allowlist ratchet) BEFORE first
  UI-touching step.
- LIVE bugs found: Change_FR/RU/ZH.md don't exist (empty About tab in 3
  locales); FR PNG pointers dangling; SMBSync2_Help_EN_task_picture.md
  missing; placeholder drift EN↔JA on 5 strings (one breaks EN
  interpolation — msgs_mirror_confirm_archive_date_time..., en:597);
  83 orphan strings; changelog has no 2.55 entry.
- Preference keys frozen forever (typo'd settings_smb_client_reponse_timeout
  is load-bearing); language entries array parsed by splitting on "(code)"
  parentheses (GlobalParameters.java:804) — rewording breaks locale
  selection; mark key-carrying strings translatable="false".
- aar's 102 translated strings port 1:1 under existing names (translations
  already exist in aar values-* — port is a copy, not translation work).
- S0-S9 docs contract composed (embedded in MISSION_V2).

## Order-of-execution corrections contributed by the audits

(Numbering note: these were written under research-era labels — "P08
androidx" = queue phase10; "P09 kotlin" = phase13; "H1/H3" = phase08.
The authoritative numbering is MISSION_V2.md.)

1. Release signing + apksigner gate → phase08 (front).
2. androidx refresh (phase10) lands BEFORE Kotlin floor (deps then plugins)
   and BEFORE aar port stages (ported classes extend the final androidx
   line). Pin androidx.core explicitly (phases 12/29 consume it).
3. SAF port (Stage B, phase18) MUST precede targetSdk 30 (phase27) — hard
   dependency; SafFile/SafManager are aar bytecode; storage rework
   requires owning them. Explicit-sender retarget sweep rides the receiver
   split (ScheduleUtil.java:596-600 setClass(SyncReceiver.class)).
4. M3 re-skin strictly AFTER aar resources (Stage C, phase19) + dialogs/
   widgets (D/E/F) — theme system lives in the aar; re-skinning doomed
   surfaces = double work. M3 is the most feature-like step: last, per
   freeze doctrine.
5. zip4j swap = one atomic commit (lib + aar strip + app call migration);
   zip4j 2.11.6 is the 2.x terminus on Central (no 3.x published, checked
   2026-12).
6. R8 = AFTER aar exit (phase25, keeps against the final surface) — the
   keep-list includes org.bouncycastle.** with -keepnames (BC reflective
   registry: v9 credential read path + jcifs MD4/SMB1).
   [DISPROVED at phase25, amended in the same change set: red-first
   on-device evidence showed -keepnames is NOT sufficient — it permits
   SHRINKING, and R8 removes the entire string-loaded $Mappings
   registry (usage.txt listed all of them; release dex carried ZERO),
   killing jcifs.util.Crypto's provider-scoped MD4 (SMB1/NTLM) with
   NoSuchAlgorithmException while the v9 PBE path kept working via the
   PLATFORM's repackaged BC (the breakage HIDES). Landed posture:
   FULL -keep org.bouncycastle.** — the conservative direction, in the
   spirit of the plan's "consider -dontobfuscate rather than a broken
   crypto path" clause; the probe rows in the release layer pin both
   symptoms.]
7. Kotlin: pin KGP 2.3.20; kotlin-bom platform dep; .kt under src/main/java
   (the format-gate regex is the binding constraint, verify.sh:118).
8. Strings gate (phase09) + release/apksigner gate (phase08) + aapt2-badging
   gate (phase08, with the release layer) + .kt format widening (phase13) =
   the verify-battery evolutions, each in its named phase.
9. Waves: Kotlin facade/DTO conversions interleave AFTER their oracles land
   (wave-2 DTO oracles need no refactor — land opportunistically).
10. Credential-store work folds into ONE step (phase26): SecureRandom new-key
    generation is trivial and may land earlier as a standalone commit, but
    key ROTATION, export-path hardening, app-password hashing, and the v10
    format are one migration with a v9 safety copy; the AndroidKeyStore
    API-tier matrix (21-22/23-27/28+) is a precondition, not a discovery.
11. UX-surface audit notes for the executor: the "password-activity merge"
    top-10 item is absorbed by phase32 (settings modernisation absorbs
    ActivityPasswordSettings into the androidx-preference flow) — recorded
    here so the top-10 list has no orphaned item.
