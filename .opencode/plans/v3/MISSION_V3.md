# MISSION: SMBSync2 modernisation v3 — frictionless sync · Kotlin · MVVM · Compose · UI refresh

You are working in `~/Dev/Dev/SMBSync2` — repo root `~/Dev/SMBSync2` (fork of
Sentaroh's SMBSync2, Android SMB file-sync app). Programmes 1 (toolchain
lift) and 2 (phases 00-v2..33: targetSdk 33 ladder, settings migration,
Material 3 re-skin, release cut 3.3.0/294) are COMPLETE — see
`.opencode/plans/v2/MISSION_V2.md` (HISTORICAL RECORD for programme 2)
and `AGENTS.md`. This is the self-contained, resumable plan for the THIRD
programme. Re-run this prompt whenever a session runs out of context; a
fresh session loses nothing.

**Supersession note:** v2's `phase34 — architecture modernisation`
(consciously deferred at programme-2 close) is ABSORBED and REDEFINED
here. From programme 3 on, `phaseNN` refers to THIS document. The
human-owner asked for: (1) a friction-minimising sync-conflict feature,
(2) Kotlinisation + MVVM + Jetpack Compose + package-structure update,
(3) a UI refresh (judgement delegated; the 3.3.0 M3 reskin addressed
paint, but structure/navigation remains 2018-vintage dialog-and-list).

## Read before doing anything

1. `AGENTS.md` — binding standing rules, environment pins, quirks.
2. `.opencode/plans/v2/MISSION_V2.md` — doctrine (oracle-first,
   freeze-before-modernise, era rules) still applies VERBATIM to this
   programme unless superseded below. Its evidence base:
   `.opencode/plans/v2/RESEARCH_DOSSIER.md`.
3. `.opencode/skills/` (verify-change, build-and-run) + the four
   reviewer lenses in `.opencode/agents/` — fan out per step.

## Verified engine facts (grounded 2026-12-14; trust, re-derive on drift)

- The confirm-and-block machinery EXISTS: `SyncThread.sendConfirmRequest`
  (SyncThread.java:2388) releases the wake lock, posts a notification and
  `wait()`s on `syncThreadConfirm` until AIDL `aidlConfirmResponse()`
  answers — with YESALL/NOALL per-type sticky accelerators
  (`confirmCopyResult`, `confirmDeleteResult`, `confirmMoveResult`).
  Types today: COPY, MOVE, DELETE_FILE, DELETE_DIR.
- "Previously synced by this task" is already tracked: per-task
  `FileLastModifiedTime` lists (`curr_last_modified_list`) are the
  bookkeeping of what this task placed/touched in the destination.
  A dest item absent from that list = "previously unsynced" — the
  trigger condition for the new feature needs NO new bookkeeping.
- Timestamp comparison today is lastModified ±
  `syncDifferentFileAllowableTime` (+ DST-offset tolerance); file SIZE
  already flows through the copy paths (`file_size` param,
  `FileLastModifiedTimeEntry` carries size). Adapters: LocalFile,
  `SafFile` (SAF), `JcifsFile` (SMB), ZIP — the conflict ladder must be
  implemented consistently for all four storage families.
- Overwrite today = delete-destination-then-temp-move
  (`deleteSafIfExists`, SyncThreadCopyFile.java:910).
- House hazard: several persisted DTOs use Java serialisation with
  COMPUTED svUID pins (`ScheduleItem`, `SyncRequestItem`,
  `SyncHistoryItem`, `SyncMessageItem` — suite oracles pin them).
  Package renames CHANGE FQCNs and BREAK deserialisation of stored
  blobs. Frozen-key discipline (S2) applies to FQCNs of serialised types.

## Doctrine carried from v2 (verbatim)

Oracle-first conversions; freeze-before-modernise (features interleave
with modernisation steps only at branch boundaries); one phase per
branch cut from the previous tip; `. scripts/env.sh` before any
gradle/adb command; `make verify` gates; four-lens review before each
commit; never weaken a gate; era rule — no targetSdk move without its
own phase; Kotlin for NEW code; `.kt` under `src/main/java`.

NEW doctrine for this programme:
- **Serialisation-FQCN freeze**: any class implementing `Serializable`
  that is persisted (schedule queues, history items) KEEPS its package
  unless the step also lands a read-old deserialisation shim + oracle.
  Mechanical renames elsewhere are fine; the frozen list is enumerated
  by the existing svUID/oracle tests — grow that inventory, never shrink.
- **Feature-before-architecture**: the sync-conflict feature (phase34)
  lands FIRST, in the current Java engine architecture, additive-only.
  It must NOT depend on any toolchain/architecture step.
- **Compose-after-MVVM**: no Compose screen lands before its ViewModel +
  state holder exist; every screen swap is a gated sub-step.

## The phases (priority order — execute strictly in order)

### phase34-frictionless-sync — the human-owner feature (`phase34-frictionless`)

Highest priority: user value now, risk contained to the engine's copy
paths, zero dependency on modernisation steps.

New PER-TASK sync option, "Conflict policy for pre-existing destination
files" (`syncOptionConflictPolicy`), enum values:
- `OVERWRITE_IF_MASTER_NEWER` (current default semantics — unchanged)
- `ASK` (foreground manual syncs only): on collision with a previously
  unsynced dest item, block via the EXISTING `sendConfirmRequest`
  machinery (add a `SMBSYNC2_CONFIRM_REQUEST_CONFLICT` type; reuse
  YESALL/NOALL accelerators). Options offered: Overwrite / Don't copy /
  Overwrite all / Skip all.
- `KEEP_BOTH_LADDER` (the automated friction-minimiser; fallback for
  scheduled/background runs when the task says ASK, notification-only):
  1. Collision (dest name exists, item absent from the task's
     last-modified bookkeeping):
     2. sizes equal → SKIP the item (logged as SKIPPED_CONFLICT_SIZE);
     3. sizes differ → rename the INCOMING item with a " (n)" suffix
        before the extension ("photo (1).jpg"), retry ONCE more
        (" (2)") if that name also collides; if the second retry also
        collides → SKIP the item (logged SKIPPED_CONFLICT_RETRY_EXHAUSTED);
     4. Bulk-collision safeguard: if a single folder accumulates > N
        collisions (default 25, hidden in expert settings; NO new
        locales beyond the one string ×6), stop renaming, auto-skip the
        remainder, and roll the whole batch into the end-of-sync alert —
        never mass-duplicate a tree on a mispointed first sync.
- **End-of-sync alert** (all policies): if any items were
  SKIPPED_CONFLICT_*, the completion notification gains a
  "N files skipped due to name conflicts — tap to review" style + the
  message console/history gets the detailed rows. POST_NOTIFICATIONS-
  denial survivable (silent, rows still logged) — phase29 doctrine.
- REVIEW-TIME DECISION (record in commit body): size-only skip vs
  size+mtime agreement. Owner's spec is size-only; the tightening (skip
  only when size AND mtime within the task's existing allowable-time,
  else KEEP-BOTH) is recommended; default to the owner's spec unless the
  owner opts into the tightening in review.
- Engine oracles FIRST (pure logic): the ladder as a testable pure
  function over (collides?, sizeA, sizeB, bookkeeping-hit, attempted-
  suffixes) — red-first mutations, then wire the four adapters to it.
- Legacy serial-form compat: the new option field on `SyncTaskItem` must
  serialise BOTH directions (old binaries ignore it via the existing
  unknown-field skip; the value array + serial-form oracles grow).
- DoD: oracles green; device walkthrough on emulator-5554 covering all
  three policies × local/SMB destinations incl. a >threshold bulk case;
  scheduled-run fallback leg (background KEEP-BOTH_LADDER + alert);
  6-locale strings; help topic for the new option (S3: it's a sync-
  behaviour change users must discover); changelog EN+JA; versionCode
  295 / versionName 3.4.0 (user-visible feature). Full verify ×2 sizes.

### phase35-toolchain-floor — Compose prerequisites (`phase35-toolchain`)

Small enabler, no UI change, no targetSdk change:
- compileSdk 34→35 (AGP 8.7.3 supports it; verify lint/AGP behaviour,
  ride the documented lift matrix ONE pinned step, verify green between
  sub-steps), AGP/Gradle/KGP bumps ONLY if Compose demands them —
  prefer the minimum step; JDK stays 17.
- Add Compose BOM + `org.jetbrains.kotlin.plugin.compose` (KGP 2.3.20
  bundles it) + material3 + activity-compose + viewmodel-compose, all
  pinned exact versions; deps-gate: new groups must be allowlisted
  (androidx.* builtin rule covers them; assert in the gate run).
- Wire Compose into ONE throwaway `@Preview`-able component (debug-only
  screen behind an existing debug surface) proving toolchain + theme
  bridging — then LEAVE the app UI untouched (that component ships as a
  debug build-only demo or is deleted at phase38; decide at step).
- Theme bridge design decision: map `AppUsedTheme`/ThemeColorList into
  a Compose `MaterialTheme` colour scheme (dynamic-color pref honoured);
  record the mapping in AGENTS.md when it lands.
- DoD: verify ALL GREEN; badging still targetSdk 33/minSdk 21; the
  Compose demo renders on emulator-5554 in all 4 theme states.

### phase36-kotlin-packages — finish Kotlinisation + package structure (`phase36-kotlin`)

Mechanical, oracle-first, wave-sliced (sub-branches welcome):
- Convert remaining Java (`SyncThread*` cluster, `ActivityMain` as a
  LATE wave — it is the biggest UI class and phase38 rewrites it
  anyway: convert only the minimal subset that phase37/38 need, defer
  the rest into the Compose waves as each screen is rewritten; record
  the deferral inventory).
- Package restructure to feature packages (proposal, refine at step):
  `com.sentaroh.smbsync2.sync` (engine), `.sync.adapters` (local/smb/
  saf/zip), `.ui.*` per screen, `.data` (repositories), keeping
  `com.sentaroh.jcifs` FROZEN (deliberate shadow-package, its tests +
  proguard keeps pin it) and serialised-DTO packages FROZEN per the
  serialisation doctrine (or land read-old shims + oracles if a move is
  unavoidable — reviewed decision).
- Manifest/proguard/lint-baseline/test-import fallout is expected:
  regen baseline only via bootstrap script, growth reviewed per house
  rule; proguard `-keep` edits reviewed by security lens.
- DoD: suite green (svUID oracles UNCHANGED prove serial compat);
  device smoke; verify ALL GREEN; changelog "internal" note.

### phase37-mvvm — ViewModels + Flow + GP surgery + gateway (`phase37-mvvm`)

The v2-phase34 ladder, executed for real, Kotlin-first:
1. `SyncEngineGateway` interface between `SyncService.startSyncThread()`
   and the engine (the single seam, SyncService.java ~731-734) — future
   WorkManager/FGS swaps happen behind it, engine untouched.
2. GlobalParameters surgery: peel the widget/adapter/listener fields
   into Activity/Notification-owned holders; `SettingsRepository`
   behind a plain interface (DataStream stays REJECTED — see v2
   Backlog; revisit only if the GP quirk dies here).
3. ViewModels + StateFlow per screen — `MainViewModel` first (tab state,
   CAB selections, message console feed), then per-screen as each
   Compose wave needs them. Coroutines for NEW code only; the engine's
   `wait()`/AIDL handshake is NEVER mechanically converted (redesign
   barrier, v2 doctrine verbatim).
- DoD: oracles/behaviour freeze (suite green, no UI change expected
  beyond incidental); verify ×2 sizes; AGENTS.md GP-quirk text updated
  if the surgery retires a documented quirk.

### phase38-compose-main — Main + editor + dialogs (`phase38-compose-main`)

Screen-by-screen Compose migration begins; each screen = one gated
sub-step (sub-branches welcome). UX refresh rides ALONG (owner
delegated judgement — the refresh is STRUCTURAL, not paint):
- Main tabs (tasks/schedule/history) as Compose lists with modern empty
  states, pull-to-refresh semantics where honest; CABs → Compose
  top-app-bar action flows; undo-snackbar for destructive actions
  (task delete) where the confirm dialog adds friction.
- `SyncTaskEditor` full-screen → Compose form + bottom-sheet dialogs for
  SMB/ZIP credential/folder pickers (FLAG_SECURE pairing preserved —
  the phase31 invariants move with it; update AGENTS.md seams text).
- Common dialogs → Material3 AlertDialog; keep the raw-Dialog
  FLAG_SECURE set where phase30/31 hardening pinned it.
- DoD per screen: device walkthrough ×2 sizes, 6-locale spot (text is
  dynamic in Compose — the S0 gate grows a Compose-string check),
  behaviour freeze (the phase30/31/32 UX parities preserved or
  consciously changed with rationale), help screenshots still valid or
  re-captured (S4), verify green.

### phase39-compose-rest — console, settings, About + polish (`phase39-compose-rest`)

- Message console + history (Compose lists, the pin/polarity + toast
  parity rules from phase30-review move with the rewrite).
- Settings tree: PreferenceFragmentCompat (phase32's just-landed
  androidx.preference tree) → Compose settings (Yes, it retires young —
  ordered LAST deliberately so the tree serves users 3.4→4.0 while the
  risky screens migrate first; S2 key-freeze discipline carries over
  verbatim — same literal preference keys, the codec/readers untouched).
- About single-page + OSS notices (phase33f assets) → Compose.
- Global polish pass: typography ramp, spacing, motion (M3 expressive
  where free), icon consistency audit vs the phase33c MsVector
  geometry oracle (tint discipline on light surfaces).
- DoD: full 6-locale visual pass (the v2-phase33 DoD bar), S4 screenshot
  regeneration ×6 where screens changed, parity gate, verify ×2 sizes.

### phase40-release — 4.0.0 cut (`phase40-release`)

versionCode 296+ / versionName **4.0.0** (major = new architecture).
Release layer exercised if signing env is available (else disclosed
SKIP as always); changelog EN+JA; help + privacy sweep; the S4 ledger
closed (every T3-UNVERIFIED row either captured or honestly labelled);
programme completion report mirroring v2's FINAL-REPORT.md.

## Hard stops (unchanged from v2 + additions)

Any hard-stop ⇒ write
`~/.local/state/smbsync2-driver/notes/phaseNN-worker-halt.md`, leave the
tree committable-or-clean, end with the director receipt. Triggers: gate
cannot go green without weakening; SMB wire behaviour regression
(dialect/timeout prefs still feed jcifs config); credential-store or
import/export migration risk; serialised-blob compat break (new:
schedule/history queue loads must round-trip across the package
renames — svUID oracles are the tripwire); signing material near git;
targetSdk scope creep.

## Per-step procedure (identical to v2)

Cut `phaseNN-<slug>` from the previous tip → minimal change set →
`. scripts/env.sh && make verify` → four-lens fan-out → classify + fix
→ commit `phaseNN: <what>` with gate status/evidence/deferrals →
report. Update `.opencode/plans/v2/RESEARCH_DOSSIER.md` (or a new v3
dossier) only when a step disproves a recorded fact. AGENTS.md
same-commit updates whenever a landed change invalidates its text.

## Completion criteria for programme 3

phase40-release merged: all phases' DoD green or honestly labelled
UNVERIFIED-with-missing-verification-named; 4.0.0 release-cut APK
passing the release layer (or the signing-env SKIP disclosed); parity
gate green; every deferral recorded with a revisit trigger; FINAL-
REPORT-v3.md written.
