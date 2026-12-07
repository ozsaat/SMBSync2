# phase20 — Stage D (dialog cluster) census (derived at stage time, 2026-12-06)

Derived per the MISSION_V2 standing rule with the phase17/18 instruments:
(1) app call-site grep census over `SMBSync2/src/main/java` (.java + .kt,
commented-out-only references excluded and separately listed);
(2) javap -c constant-pool sweep over all 189 REMAINING aar classes.jar
entries for incoming references into the strip candidates;
(3) javap -p/-c member surface recovery of every ported class (CFR 0.152
decompile of the pinned pristine aar — verified byte-identical classes to
the noslf4j twin, 189/189 — as the drafting base, reconciled against
javap exception tables where CFR reshuffles control flow).

Port set (9 top-level FQCNs, 81 class files incl. nested/anonymous):
`CommonDialog` (+$1,$2), `MessageDialogFragment` (+$1..$3),
`MessageDialogAppFragment` (+$1..$3), `ProgressBarDialogFragment`
(+$1..$4), `ProgressSpinDialogFragment` (+$1..$3),
`PasswordInputDialogFragment` (+$1..$5), `FileSelectDialogFragment`
(+$1..$17 + $10$1/$14$1/$14$1$1/$16$1 + $SavedViewContentsValue),
`CommonFileSelector` (+$1..$20 + $7$1/$9$1/$10$1/$11$1/$12$1/$15$1/$15$1$1
/$17$1/$19$1 + $SavedViewContentsValue), `DialogBackKeyListener`.

## Boundary decision: CommonFileSelector IS ported in phase20

The step brief's phase20 list does not name `CommonFileSelector` and asked
for a census-driven decision. Facts (javap + grep):

- It is NOT an inner edge of `FileSelectDialogFragment` (zero bytecode
  references between them in either direction — independent siblings that
  duplicate the tree-list logic).
- The brief's "app-referenced by SyncTaskUtil" is STALE: every
  `CommonFileSelector` reference in `SyncTaskUtil.java:190-213` is
  commented-out legacy code; ZERO live app call sites exist.
- Its ONLY live consumer is `CommonDialog` itself (the 8 `fileSelector*`
  facade methods at 6 SyncTaskEditor + 2 SyncTaskUtil sites), which IS in
  the phase20 list. Stripping `CommonDialog` while leaving
  `CommonFileSelector` in the aar keeps the aar satisfied (aar-internal
  edge), so the zero-unsatisfied-refs invariant does NOT by itself force
  the port.
- HOWEVER: post-phase19, `CommonFileSelector` is the LAST dialog consumer
  of app-space `common_file_selector_dlg.*` resources whose ownership the
  phase24 jetifier exit needs accounted; more decisively, half the dialog
  cluster (MessageDialog/ProgressBar/ProgressSpin) would strip fine but
  `CommonDialog.fileSelector*` facade would keep the aar's
  support-Fragment Manager path alive for the exact surface phase20
  exists to own. MISSION_V2 phase20 says "dialog cluster" and the
  CommonDialog surface INCLUDES the file-selector facade it fronts.
  Porting the sibling that implements that facade is the natural cluster
  boundary (dossier §5 stage boundaries: cluster partitions must respect
  internal edges; CommonDialog→CommonFileSelector is an intra-cluster
  edge of the DIALOG package).
Decision: PORT within phase20. Cost is bounded (1,219 LOC decompile,
single consumer), and it retires the last support-DialogFragment user
in the Dialog package, keeping stage E (log cluster) free of Dialog
edges (its survivor refs are only CommonDialog/MessageDialog/
ProgressBarDialog, all source by then).

## Boundary decision: Preference/{PasswordInputPreference, CustomDialogPreference} STAY in the aar

- Both extend FRAMEWORK `android.preference.DialogPreference` — the
  phase18 standing rule keeps framework-preference parents as-is until
  phase32; neither is a `Dialog.*` FQCN (different package, different
  stage contract).
- ZERO app call sites (grep over src/main: no Java/Kt source references;
  the only in-repo reference is the phase18 KDoc of
  DirectorySelectPreference listing them as aar-resident exemplars).
- No app res XML inflates them (`settings_frag_sync.xml` inflates only
  `com.sentaroh.android.SMBSync2.CustomDirectorySelectPreference`, a
  phase18-ported subclass).
- ZERO survivor-aar references from outside the Preference package
  (javap sweep over all 101 non-Dialog survivor class files
  post-A/B, equivalently "all 189 pre-strip entries minus the
  81 Dialog + 7 Preference strips").
  `PasswordInputPreference` does NOT reference
  `PasswordInputDialogFragment` (constant-pool verified) — the name
  similarity notwithstanding, they are independent implementations of
  password capture; stripping PasswordInputDialogFragment strands
  nothing.
- Disposition: DEFER to phase32 (settings modernisation, where the
  framework-preference machinery is rewritten wholesale and both classes
  either become androidx preferences or die). The strip leaves them
  intact in the aar; their resources (`password_input_preference.xml`
  layout + `msgs_password_input_preference_*` strings) already moved to
  app res in phase19 and stay consumed from there (transitive-R + merged
  resource table — phase19 precedent, renders correctly in the phase19
  visual walk).
- NOTE: `password_input_dlg.xml` overlay semantics are load-bearing for
  the PasswordInputDialogFragment port: the APP copy wins the merger
  (phase19-census aapt2 proof: app ids `password_input_dlg_view`/
  `password_input_title_view` serve). The port reads `R.id.*` by the SAME
  NAMES the aar bytecode read (`password_input_dlg_icon`, `_title`,
  `_title_view`, `password_input_preference_msg/_new_pswd/_conf_pswd`,
  `common_dialog_btn_*`) — every one of those ids exists in BOTH layout
  copies; the app overlay also carries the extra app-only
  `password_input_dlg_view` container id. Descriptors are id-NAME
  resolved at runtime via the merged table, so the overlay divergence is
  inert for this class.

## App call-site heat (grep census, live sites only)

`CommonDialog` — 508 raw mention sites, 341 member-selection sites
(`CommonDialog.` excl. imports; the "~377" dossier figure is this same
census family: mention sites incl. field-typed member uses):

| file | sites (mentions) | dominant members |
|------|------------|-------------------|
| SyncTaskUtil.java | 201 | setViewEnabled 260 total, setDlgBoxSizeLimit 23, setButtonEnabled 20, setDlgBoxSizeCompactWithInput 7, showPopupMessageAsDown/UpAnchorView 9 |
| SyncTaskEditor.java | 114 | (same static families + fileSelector* facade via mCommonDlg) |
| ActivityMain.java | 78 | + getFragmentManager CommonDialog ctor 1 |
| ScheduleItemEditor.java | 32 | |
| EditUsbUuidList.java | 21 | |
| EditSyncTaskList.java | 20 | |
| ActivityPasswordSettings.java | 20 | (ctor `commonDlg` field) |
| CommonUtilities.java | 8 | getToastShort/Long 1+1, toPixel 3 |
| ApplicationPasswordUtil.java | 5 | |
| AdapterSyncTask.java | 2 | setViewEnabled |
| AdapterScheduleList.java | 2 | setViewEnabled |
| Utilities/Preference/DirectorySelectPreference.java (phase18 port) | 3 | setDlgBoxSizeCompact, setButtonEnabled |
| Log/LogFileListDialogFragment.java | 1 | setDlgBoxSizeLimit |
| ShortcutAutoSync.java, ActivitySettings.java, ActivityIntentHandler.java | (typed-other) | MessageDialogAppFragment/showCommonDialog indirection |

Static-member heat (module-wide): setViewEnabled 280, setDlgBoxSizeLimit
23, setButtonEnabled 20, setDlgBoxSizeCompactWithInput 7,
showPopupMessageAsDownAnchorView 6, toPixel 3, showPopupMessageAsUp
AnchorView 3, setDlgBoxSizeCompact 3, showProgressSpinIndicator 2,
setMenuItemEnabled 1, setDlgBoxSizeHeightMax 1, getToastShort/Long 1+1.
Instance-member heat: showCommonDialog 3 + 3 wrapped in CommonUtilities;
fileSelectorFileOnly 1(+1 commented), FileOnlyWithCreate 1(+1), DirOnly
HideMP 1, DirOnlyWithCreateHideMP 3, FileOnlyWithCreateHideMP 2,
DirOnly 0, DirOnlyWithCreate 0, FileOnlyHideMP 0 — 6 live facade sites
(SyncTaskEditor x4, SyncTaskUtil x2), 2 commented-only (SyncTaskUtil
:190-213 legacy CommonFileSelector block — the stale "app-referenced"
the brief flagged).

Other classes (live sites): `MessageDialogFragment` 5 files (ActivityMain
x2 via showDialog, CommonUtilities x4 via showDialog indirection,
LogFileListDialogFragment, ActivitySettings-adjacent flows);
`MessageDialogAppFragment` 3 (ActivitySettings, ShortcutAutoSync,
ActivityIntentHandler — all FRAMEWORK-FragmentManager hosts);
`ProgressBarDialogFragment` 1 (ActivityMain:2986 newInstance — but 14
aar-survivor references (member-REFERENCE count across the survivor
classes' javap output: ~17 Methodref instructions, 12 unique member
descriptors — ZipUtil updateMsgText/updateProgress +
CommonLogFileListDialogFragment(+nests) newInstance/showDialog/
dismiss)); `ProgressSpinDialogFragment` 0
app (aar-internal only); `PasswordInputDialogFragment` 0 app;
`FileSelectDialogFragment` 0 app (aar-internal only);
`DialogBackKeyListener` 1 (SyncTaskUtil import + constructor use in
password dialogs); `CommonFileSelector` 0 app (commented-only legacy in
SyncTaskUtil; consumed by CommonDialog facade).

Commented-out-only references excluded from the port decision
(grep-verified): SyncTaskUtil.java:190-213 (CommonFileSelector legacy
fileSelector block — kept verbatim as comments, not resurrected).

## Survivor-aar incoming references (javap -c census; 189 entries pre-strip)

References into the 9 strip FQCNs from SURVIVING (not-stripped) aar
classes — all descriptor-exact satisfiable by the ports:

```
ZipUtil:
    ProgressBarDialogFragment.updateMsgText:(Ljava/lang/String;)V
    ProgressBarDialogFragment.updateProgress:(I)V
ContextMenu/CustomContextMenuFragment (+$1):
    CommonDialog.setDlgBoxSizeCompact:(Landroid/app/Dialog;)V
ContextButton/ContextButtonUtil$2:
    CommonDialog.showPopupMessageAsUpAnchorView:(Landroid/app/Activity;
        Landroid/view/View;Ljava/lang/String;I)V
LogUtil/CommonLogFileListDialogFragment (+$11, +$31):
    CommonDialog.setDlgBoxSizeLimit / showCommonDialog
    MessageDialogFragment.newInstance:(Z,L,S,S,)Lcom/...MessageDialogFragment;
    MessageDialogFragment.showDialog:(Landroid/support/v4/app/FragmentManager;
        Landroid/support/v4/app/Fragment;Lcom/...NotifyEvent;)V
    ProgressBarDialogFragment.dismiss:()V
Preference/* :
    PasswordInputPreference + CustomDialogPreference reference NOTHING
    in the strip set (constant-pool verified) — they are orthogonal
    framework-preference implementations, safe to leave aar-resident.
```

Note on `showDialog`'s FragmentManager parameter: the SURVIVOR aar
bytecode carries `android/support/v4/app/FragmentManager` descriptors.
Post-strip this is satisfied via jetifier's per-build bytecode rewrite
(the aar remainder still passes through jetifier until phase24; it
rewrites survivor refs `android/support/v4/app/*` →
`androidx.fragment.app.*` exactly as it rewrites them toward the
ANDROIDX parents the ported sources now define — the phase17/18
precedent inverted: there the SOURCES were jetifier-rewritten toward
aar parents; here the aar SURVIVORS are rewritten toward the sources'
androidx descriptors. Confirm the jetifier task still passes post-strip
(the strip commit's build runs it) — standing rule honoured.)

ZERO references to `DialogBackKeyListener`, `CommonFileSelector`,
`FileSelectDialogFragment`, `ProgressSpinDialogFragment`,
`PasswordInputDialogFragment`, `MessageDialogAppFragment` from ANY
survivor class (constant-pool sweep over all 189 entries): their only
aar-internal consumers are CommonDialog (in-strip) and themselves.

## Parent census (the "extend ANDROIDX parents" rule)

- `MessageDialogFragment`, `ProgressBarDialogFragment`,
  `ProgressSpinDialogFragment`, `PasswordInputDialogFragment`,
  `FileSelectDialogFragment`, `CommonFileSelector`, `CommonDialog`:
  support-era `android.support.v4.app.{DialogFragment, Fragment,
  FragmentManager, FragmentTransaction, FragmentActivity}` → ports use
  `androidx.fragment.app.*` equivalents (the phase18 DirectorySelect
  Preference precedent applied in reverse: SOURCE defines the androidx
  surface; jetifier rewrites the aar remainder to match).
- `MessageDialogAppFragment` extends FRAMEWORK
  `android.app.DialogFragment` (android.app.{DialogFragment, Fragment,
  FragmentManager, FragmentTransaction}) — javap-verified; its 3 app
  hosts are framework-FragmentManager activities
  (ActivitySettings extends PreferenceActivity; ShortcutAutoSync/
  ActivityIntentHandler call getFragmentManager()). The FRAMEWORK
  parent stays AS-IS (same standing rule as android.preference: do not
  strand the class on a parent the aar did not have; reparenting to
  androidx would change which host managers accept it — phase30/32
  territory, not a port rider).
- `DialogBackKeyListener`: plain Object implementing framework
  DialogInterface.OnKeyListener. No fragment machinery.

## Serial-form / binary-compat notes (javap -v sweep)

- NO class in the port set implements Serializable/Parcelable and NONE
  declares serialVersionUID (grep over javap -v: zero `Serial`/`ClassFile
  SerialVersion` entries; the SavedViewContentsValue state holders are
  plain non-serialisable in-memory view-state — the MISSPELLED field
  names `mainDailogListViewPos`/`mainDailogListItems` are field-NAME
  surfaces inside package-private inner classes with zero external
  consumers, kept verbatim per minimal-diff).
- `PasswordInputDialogFragment` min_length semantics: `checkPassword`
  branch table frozen (0 = "both fields non-empty + equal";
  >0 = length>=min then equal-match; the empty-vs-short message split).
- Frame constants (bytecode ldc): `WORKAROUND_FOR_BUG_19917_KEY` Bundle
  key; argument keys "title"/"msgtext"/"type"/"negative"/"button_text_
  ok"/"button_text_cancel" (MessageDialog*), "cacelTitleInit"/
  "cacelTitlePressed" (ProgressBar/Spin — UPSTREAM TYPO, LOAD-BEARING:
  the Bundle keys round-trip inside the same class only, but the typo
  is descriptor-frozen anyway), "min_length" (PasswordInput),
  "lurl"/"ldir"/"lmp"/"filename"/"selectCat"/"enableCreate"/"fileOnly"/
  "directoryOnly"/"includeRoot"/"hideMp"/"singleSelect"/"mpInternal
  Sdcard"/"selectedFilePathWithMountPoint"/"hideHiddenDirsFiles"/
  "includeMp"/"debug" (FileSelect/CommonFileSelector).
- `CommonFileSelector` category constants:
  DIALOG_SELECT_CATEGORY_UNSPECIFIED=0/DIRECTORY=1/FILE=2 (public static
  final int; the 2 commented SyncTaskUtil sites reference FILE and
  DIRECTORY by name).
- `DialogBackKeyListener`: hardcoded 1500ms throttle constant + KEYCODE
  back==4/ACTION_DOWN==0 raw ints (framework constants), toast message
  `R.string.msgs_dlg_hardkey_back_button` (moved to app res phase19).

## Bytecode-verified quirks (CFR-reconstruction deltas, ported faithfully)

1. `ProgressSpinDialogFragment.onCancel`: `super.onCancel(di)` invoked
   TWICE (before the terminate check AND at the tail — bytecode offsets
   2 and 33, CFR shows the same). Idempotent in the framework (second
   call is a no-op for an already-cancelled dialog) — ported verbatim.
2. `ProgressSpinDialogFragment.dismiss()`: pure super delegation (kept
   — it is the member the CommonLogFileListDialogFragment survivor
   references by descriptor).
3. `ProgressSpinDialogFragment.onCreateDialog`: unlike its siblings it
   calls `setShowsDialog(false)` and caches mDialog in a null-check
   (double-invocation guard), sets cancellable AFTER showDialog
   (`showDialog` assigns mDialogCancellable post-commit — a benign race
   the original shipped with; kept).
 4. `ProgressBarDialogFragment.reInitViewWidget`: the cancel-button
    re-enable branch assigns `setEnabled(true)` on BOTH arms (an upstream
    copy-paste bug; byte-frozen — the else arm literally re-enables the
    disabled button on config change. Ported verbatim, KDoc'd; fix is
    phase30 progress-consolidation territory, not a port rider).
    The SAME both-arms pattern exists in the Spin twin's $1 listener
    (javap: 2x setEnabled in ProgressSpinDialogFragment$1) — frozen
    there too, KDoc'd in the port. (Review-pass correction: quirk
    list originally titled this under ProgressBar only.)
    Ditto the dead `if (outState.isEmpty())` workaround body pattern —
    it guards against the support-lib BUG-19917 empty-bundle crash and
    costs nothing; kept (may be revisited in phase30's dialog rewrite).
5. `MessageDialogFragment.onCancel` order: buttons looked up THEN
   performClick, AFTER terminateRequired guard — straightforward.
6. `CommonFileSelector.putDlgMsg`: unlike the FileSelect twin it does
   NOT toggle visibility (both arms setText only; the FileSelect twin
   hides the empty message). Sibling divergence frozen per-class.
7. `FileSelectDialogFragment.onSaveInstanceState` calls
   `saveViewContents()` which touches live views — NPE-guarded upstream
   only by mSavedViewContentsValue allocation; the create-dialog
   dismissal inside saveViewContents is unconditional. Kept verbatim
   (state-save crash surface identical to pre-port).
8. `CommonDialog.showPopupDropDownMessage`: up-direction math
   `-yOffset_base - spacer` (negative dip); `setWindowLayoutMode(-2,-2)`
   raw ints = WRAP_CONTENT; `postDelayed` dismissal on the ANCHOR (not
   the popup); all frozen verbatim.
9. `CommonDialog.setDlgBoxSizeCompact`: nested ternary `w>h ? (w>800 ?
   (w>=1200 ? w/3*2 : 800) : -1) : -1` produces width=-1 for narrow/
   portrait windows (MATCH_PARENT) — frozen.
  10. `CommonDialog.showProgressSpinIndicator` uses theme-agnostic
      framework `Dialog(a, 16973839)` — that raw int IS
      `android.R.style.Theme_DeviceDefault_Dialog_NoTitle`-family
      (`Theme.Dialog` era constant) — kept as raw int with named-constant
      comment. VERIFY status (review-pass close-out): the android.jar
      javap check was NOT executed — compile-time platform-jar access is
      out of bounds for the port session (same posture as the phase18
      AndroidResourceConstantEquivalenceTest: resource-id equality is
      JVM-unprovable, the unit-test framework jar reassigns ids
      sequentially; the named constant stays a DOCUMENTATION COMMENT,
      never a substitution). CONSCIOUSLY OPEN, re-verifiable cheaply
      by anyone with the compile-34 android.jar: `javap -constants`
      the `android.R$style` entry and compare to 16973839.
  11. `CommonDialog.setToastMessageView` colour literals — POST-LANDING
      REVIEW CORRECTION (2026-12-07): the port as committed transcribed
      the dark-theme bg as 0xFFDC1414 and the light-theme bg as
      0xFF669900; the pre-strip aar bytecode loads 0xFFDCDCDC and
      0xFF666666 (ldc -2302756/-10066330 — identical to the class's own
      TOAST_MESSAGE_BG_COLOR(_LIGHT) field constants, which the ECJ build
      had inlined). The corrupted red/green values are NOT shipped
      behaviour; caught by the reviewer's full-package numeric-ldc
      sweep (the only literal divergence in the 81-class port). FIXED by
      rebinding the method to the TOAST_MESSAGE_BG_COLOR(_LIGHT)/
      OPACITY_90 constants (javac re-inlines them to the exact aar
      values). LESSON for phase21+: the census's "reconciled against
      javap" claim covered MEMBERS and control flow, not every ldc —
      future stages must add a constant-pool ldc diff (int/float/String)
      to the member-diff instrument, exactly the tool that caught this.
  12. `FileSelectDialogFragment` multi-select btnOk listener ($12 in the
      aar): the aar shipped a DEAD both-arms `if (li.isDir())` branch
      (both arms add `path+name` identically). The port simplified it
      to one add; the POST-LANDING review restored the verbatim shape
      (semantics unchanged either way — restored for doctrine
      consistency, so the port is once again instruction-faithful).

## Device gates (stage-honest)

- T1 smoke (install+launch+pidof alive) — mandatory.
- VISUAL dialog exercise (drive real app flows on emulator-5554):
  message dialog (E/W/I via Sync/Schedule confirm), progress-bar
  (during sync execution), progress-spin (file-select list loading),
  password-input (Application password settings change flow),
  file-select (SyncTaskEditor directory pickers, internal + create-dir
  path) — screenshots into .verify/spotcheck/.
- T3-UNVERIFIED rows: physical SD/USB mount-point spinner entries +
  SAF create-directory paths inside the file selectors (emulator has no
  removable volume; CommonFileSelector's sdcard/usb guarded branches and
  FileSelect's mp-limit branch are hardware-shaped); printed, never
  silently green.
- JVM-pinnable oracles (land BEFORE the ports, red-first via
  classpath-shadowing mutants, phase17/18 precedent). DELIVERED-AS
  (review-pass amendments, honestly recorded — the mutant replay
  transcript at .verify/phase20/red-first/transcript.md is the
  authoritative account of what was actually red):
  - DialogBackKeyListener throttle-window state machine: planned as
    CONSTANT-table + onKey truth-table via shadowing subclass.
    DELIVERED AS SHAPE-ONLY (signature + OnKeyListener impl + field
    names/types): the ctor needs a live Context for Toast.makeText,
    so no detached instance exists on the JVM; body mutants
    (keycode 5, inverted action, 1500L->1501L) stayed GREEN — the
    1500ms value and the decision body are member-diff +
    device-gated surface, not oracle surface. LESSON for phase21+:
    reflection oracles see shape, not bodies; only plan body pins
    where a Context-free construction exists.
  - CommonFileSelector category constants (0/1/2). DELIVERED
    (genuine value pin via getField().getInt(null); proven red
    against the rename/value mutant).
  - MessageDialog*(Bundle-key surface): getArguments() triggers
    stub-only android.os.Bundle; NOT JVM-pinnable via round-trip →
    the key constants pinned as PAIRED put/get LITERALS in the
    ported source text (bundleKeyLiterals_roundTripInSameFile —
    added in the review pass when the original prose-only
    "delivery" was flagged), the Bundle behaviour is device-gated.
  - FileSelect/CommonFileSelector SavedViewContentsValue field-name
    surfaces (reflection shape pin, package-private — pins the
    misspelled `mainDailog*` names, ports must not "fix" them).
    DELIVERED (proven red against the typo-"fix" mutant).
