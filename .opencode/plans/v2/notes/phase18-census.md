# phase18 — Stage B (SAF cluster) call-site heat census (derived at stage time, 2026-12-05)

Derived per the MISSION_V2 standing rule with the phase17 instruments:
(1) app call-site grep census over `SMBSync2/src/main/java`;
(2) javap disassembly of every REMAINING aar classes.jar entry for
incoming references into the 4 stripped FQCNs; (3) javap -c bytecode
verification of every CFR-recovered control-flow in the port set
(the decompile's try/catch reconstructions are provably lossy in
three methods — see "bytecode-verified quirks").

Port set (4 top-level FQCNs, 14 class files incl. nested):
`SafFile`(+`$SafFileListInfo`), `SafManager`, `LocalMountPoint`
(+`$LocalMountPointListItem`),
`com.sentaroh.android.Utilities.Preference.DirectorySelectPreference`
(+`$1..$5$1`, `$MySavedState`(+`$1`) — 9 files).

POST-LANDING MEMBER-DIFF RESULT (the "member-diff javap -p: 14/14
class files" line promised by the "see commit 2" note in the
survivor section — fulfilled at this port's landing; wording CORRECTED
by the independent phase18 review, which diffed javap -v on both
sides): ALL 14 entries are DESCRIPTOR-IDENTICAL, nest included —
including $1 and $5, whose synthetic-ctor descriptors are byte-for-byte
equal old/new ($1: (Lcom/...DirectorySelectPreference;Landroid/widget/
EditText;)V; $5: (...;Landroid/content/Context;)V; capture fields
val$filename/val$context/this$0 and their putfields present both
sides; each class instantiated only at its own single creation site
inside its compilation unit). The javap -p HEADER on $1/$5 renders
differently old/new — but that is a display artifact, not a descriptor
delta: javac-17 (--release 8) emits a `Signature: ()V` ATTRIBUTE on
these synthetic ctors, and javap brief prints that attribute's text in
the header line instead of the descriptor-derived parameter list. The
two real binary deltas on $1/$5 are that Signature attribute plus the
class-file major version (51 in the aar's Java-7-era bytecode, 52 from
the port's jvmTarget 1.8) — both invisible to dex linking, zero
linkage surface (anonymous classes have no external referencers).
METHOD LESSON for the phase19+ member-diff waves: judge descriptor
equality from `javap -v` `descriptor:` lines, never from the javap -p
header signature text.

## App call-site heat (grep census, *.java + *.kt)

| Class                  | files | sites | hottest members (app) |
|------------------------|-------|-------|-----------------------|
| SafManager             | 20    | ~260  | getSdcardRootPath 97, getUsbRootPath 47, createSdcardItem 19, loadSafFile 13, getSdcardRootSafFile 10, getLastErrorMessage 9, createUsbItem 9, static getUuidFromUri 8+1, isRootTreeUri 4, getUsbRootSafFile 4, createSdcardDirectory 4, setUsbUuidList 3, findSdcardItem 3, setDebugEnabled 2, isUsbUuid 2, isUsbMounted 2, isSdcardMounted 2, hasExternalSdcardPath 2, createUsbFile/createSdcardFile 2+2, ctor 1, addUsbUuid/addSdcardUuid/findUsbItem/createUsbDirectory/getUsbUuidList 1 each |
| SafFile (typed locals) | 7     | ~110  | getUri 29, delete 20, length 18, lastModified 15, moveTo 7, exists 7, getLastErrorMessage 5, renameTo 4, getName 3, deleteIfExists 1 (var census via `SafFile x` declarations; `sf.mkdirs/connect/close` hits are JcifsFile locals shadow-named `sf`, excluded) |
| LocalMountPoint        | 3     | 7     | static getUuidFromUri-overlap none; isMountPointCanWrite 2, getLocalMountpointList2 2, isExternalStorageAvailable 1, getExternalStorageDir 1, convertFilePathToMountpointFormat 1; ctor 0 |
| DirectorySelectPreference | 2  | 4     | subclassed once (CustomDirectorySelectPreference extends it; inflated from settings_frag_sync.xml:29); SystemInfo.getSdcardSafFile echoes |
| LocalMountPointListItem | 0     | 0     | ZERO app call sites (aar-internal consumer only: CommonLogFileListDialogFragment$31) |

Commented-out-only references excluded from the census (grep-verified):
`SafUtil.*`, `getSafFileBySdcardPath`, `getSdcardSafFile` (SyncThreadCopyFile.java:71/209).

## Survivor-aar incoming references (javap -c census; 8 external survivor class files)

Constant-pool sweep of all 203 survivor entries found references
into the 4 FQCNs from exactly 6 SURVIVOR classes (their nested
listener classes included):

```
CommonFileSelector (+$15$1, $19$1):
    new SafManager(Context, boolean)                    2 ctor sites
    SafManager.getSdcardRootPath:()String               4
    SafManager.getUsbRootPath:()String                  4
    SafManager.getSdcardRootSafFile:()SafFile           3
    SafManager.getUsbRootSafFile:()SafFile              2
    SafManager.createSdcardItem:(String,Z)SafFile       2
    SafManager.createUsbItem:(String,Z)SafFile           1
    SafManager.getLastErrorMessage:()String             2
    field mSafFileMgr:SafManager                        (3 access$2000 synthetics)
FileSelectDialogFragment (+$14$1, $16$1):
    new SafManager(Context, boolean)                    1
    SafManager.getSdcardRootPath/getUsbRootPath          2+1
    SafManager.getSdcardRootSafFile                      1
    SafManager.getLastErrorMessage                       1
    SafFile.exists:()Z                                   2
    LocalMountPoint.getLocalMountPointList:(Context)ArrayList   1
    LocalMountPoint.convertFilePathToMountpointFormat:(Context;String)String[] 2
CommonLogFileListDialogFragment (+$31):
    post-landing javap re-verification (this commit) CORRECTS the
    pre-landing census: $31 references ONLY
    LocalMountPoint.convertFilePathToMountpointFormat:(Context;String)String[]
    (2 sites, incl. the outer fragment) and constructs
    java/io/File + CommonDialog + $31$1 — it does NOT construct
    LocalMountPointListItem nor read its fields; the earlier note
    over-attributed it. NO survivor class references
    LocalMountPointListItem at all (constant-pool sweep over all 189
    post-strip entries: zero). The item type's only consumers are
    in-repo source (LocalMountPoint.getLocalMountPointListWithLink) and
    app code.
DirectorySelectPreference nest ($1..$5$1, $MySavedState, $MySavedState$1):
    references confined to its own nest (access$ synthetics regenerate
    on port-compile); ZERO references from any other survivor class.
SafFile/SafManager/LocalMountPoint themselves: the ported set cross-
references itself (SafManager→SafFile/LocalMountPoint, SafFile→SafFile)
— intra-cluster, satisfied by the same commit.
```

ZERO UNSATISFIED references is therefore achievable descriptor-exact for
Stage B EXTERNALLY (the 6 survivor classes' invocations are all public
members whose descriptors the ports must reproduce verbatim); the
intra-cluster and nest-internal references regenerate from the ported
sources. Every survivor-referenced member is provided by the ports
(member-diff javap -p: 14/14 class files, nest included — see commit 2).

## Support-parent census (the "extend ANDROIDX parents" rule)

javap constant-pool sweep, all 14 class files: ZERO `android/support`
references. Parents/classes:
- SafFile, SafManager, LocalMountPoint: `java.lang.Object` (no parent).
- SafFile$SafFileListInfo: package-private nest member of SafFile.
- LocalMountPoint$LocalMountPointListItem: public static nest member.
- DirectorySelectPreference extends **`android.preference.DialogPreference`**
  (FRAMEWORK `android.preference`, NOT support-v14/preference-support)
  — per the phase18 standing rule the framework parent is KEPT AS-IS
  until phase32; nothing to substitute. Its aar-internal collaborators
  (TreeFilelist{Adapter,Item}, Widget.CustomSpinnerAdapter,
  Dialog.CommonDialog, com.sentaroh.android.Utilities.R) all remain
  aar-resident (phases 19–22) and are resolvable from app-source at
  dex time — same mechanism phase17's ThemeUtil→aar-R precedent proved.

## Serial-form / binary-compat notes (javap -v sweep)

- NO class in the port set implements Serializable or carries an
  explicit serialVersionUID (grep of javap -v output: zero
  `serialVersionUID` entries; zero java/io/Serializable interfaces).
  `LocalMountPoint` and its `LocalMountPointListItem` do NOT serialise
  into user data (post-landing constant-pool sweep over all 189
  survivors: LocalMountPointListItem has ZERO aar consumers; its only
  producers/consumers are in-repo source —
  LocalMountPoint.getLocalMountPointListWithLink — and app code).
- DirectorySelectPreference$MySavedState extends
  android.preference.Preference$BaseSavedState (Parcelable, framework
  AbsSavedState chain) — its Parcel wire format (byte[] via Java
  serialization of the ArrayList<TreeFilelistItem>, two ints) is
  ephemeral view-state only (never persisted to disk), so the
  wire-shape rides the phase22 TreeFilelistItem port; nothing to pin
  in phase18 beyond descriptor parity.
- Public-field surfaces kept verbatim: SafFile$SafFileListInfo
  (7 public fields), LocalMountPointListItem (3 public fields,
  INCLUDING the misspelled `isSynbolicLink` — a public nested-class
  descriptor-parity surface the port must not reshape; the PRE-LANDING
  draft of this census attributed its consumption to
  CommonLogFileListDialogFragment$31, which the post-landing javap
  sweep DISPROVED — zero survivor references; the pin is kept for
  descriptor parity with the pre-strip binary and the in-repo
  producer, not for a surviving consumer; do not fix the misspelling),
  MySavedState (3 public fields + CREATOR).

## Bytecode-verified quirks (CFR-reconstruction deltas, ported faithfully)

The CFR decompile is control-flow-LIGHTWEIGHT in three places; the
javap -c exception tables are ground truth and the port follows them:

1. `SafFile.deleteIfExists()` (public, no-arg): acquires a
   ContentProviderClient, delegates to the private overload, and
   **discards the result** — the method ALWAYS returns false (the
   `delete_success` local is never assigned outside the private
   overload's frame; bytecode `pop` at offset 29, then `iload_2
   ireturn` of its own iconst_0). Preserved quirk — the app's only
   call site (SyncThreadArchiveFile) treats it as a
   best-effort-ignore. Private overload: query exists → close cursor
   → Bundle.call("android:deleteDocument") → true.
2. `SafFile.renameTo(String)`: invokes DocumentsContract.renameDocument,
   stores the returned Uri into a local and **ignores it** — returns
   true on no-exception regardless of the new-document Uri (bytecode:
   `astore_2; iconst_1; ireturn`). CFR misrepresented an unused
   `result`; javap confirms the discard.
3. `SafFile.queryForString/queryForLong`: the happy path closes the
   cursor BEFORE returning the value; both the no-row default return
   and the Exception path ALSO close it (single monolithic try with
   Exception-handler + any-rethrow handler). Ported as try/catch/finally
   reproducing: value-of-default on no-row; putErrorMessage + default
   on Exception; cursor always closed exactly once per path.
4. `DirectorySelectPreference.initViewWidget` writable-mountpoint
   probe: `createNewFile()` result discarded (pop), gate is
   `lf.exists()` afterwards; delete happens in finally AFTER the
   conditional add — order: add-then-delete (bytecode 254..278), CFR
   had reshuffled it.
5. `DirectorySelectPreference$MySavedState(Parcel)`: calls
   `source.readByteArray(null)` (aconst_null buffer!) — a latent
   upstream bug (framework Parcel.readByteArray writes into the
   caller-supplied buffer; null buffer → runtime "bad array lengths"
   on restore of a non-empty list). Ported VERBATIM per minimal-diff
   doctrine: it is a view-state code path, never executed on the
   app's current UI flow (no dialog-state restore reached MySavedState
   with a non-null list in the upstream lifetime); flagged in the
   port's KDoc, fix deliberately deferred to phase32's
   androidx-preference migration where the saved-state machinery is
   rewritten wholesale.
6. `SafManager.putInfoMessage` routes to `Logger.debug`, NOT
   `Logger.info` (bytecode: invokevirtual Logger.debug) — CFR showed
   the same; pinned so the log-file funnel semantics survive.
7. `SafManager` API-30 loaders use hidden-API StorageManager
   reflection (`getVolumeList`/`isRemovable`/`getUserLabel`) —
   preserved verbatim (the phase25 R8 keep rules must cover these
   reflection sites; noted for that phase).
8. `LocalMountPoint.getLocalMountpointList2` excludes mount points
   whose /storage/<id> matches `....-....` (regex on 4-4 uuid ids)
   — the UUID-volume exclusion predates SAF; kept.

## Device gates (stage-honest)

- DocumentsProvider surface (SafFile ops, SafManager volume
  discovery, DirectorySelectPreference dialog) is DEVICE-gated:
  T1 smoke (install+launch+pidof alive) + T3 row for physical
  SD/USB SAF behaviour: UNVERIFIED without hardware — emulator has
  no removable volume; printed, never silently green.
- JVM-pinnable pure helpers (oracles land BEFORE the port, red-first
  against deliberate mutations): `SafManager.getUuidFromUri`,
  `SafManager.getFileNameFromPath`, `LocalMountPoint.getUsbStorageDir`,
  `LocalMountPoint.isMountPointCanWrite`,
  `LocalMountPoint.isMountPointAvailable("/sdcard")` fast path
  (Context unused-by-logic on that branch — the NotifyEvent
  precedent), constant pins. Host-filesystem assumptions
  (no /storage/usbdisk, no readable /sdcard on JVM hosts) are
  documented in-file.
