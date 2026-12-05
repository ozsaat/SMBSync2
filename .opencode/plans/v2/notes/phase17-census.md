# phase17 — Stage A′ call-site heat census (derived at stage time, 2026-12-05)

Derived per the MISSION_V2 standing rule ("per-class call-site heat is
derived at stage time (javap/grep census, committed into the step's notes)")
with two instruments:

1. **App call-site heat** — grep census over
   `SMBSync2/src/main/java` (*.java/*.kt, all files, count of call
   expressions + files carrying an import/references):
   sources: `grep -rho "<Class>.<member>(" … | sort | uniq -c` + ctor census.

2. **Survivor-aar incoming-reference census** — javap disassembly of every
   REMAINING classes.jar entry (nested classes included), grepped for
   references into the 13 stripped FQCNs. This is the stage-A′ edge
   inventory: the surviving aar classes (porting in phases 18–22) call
   INTO the stripped classes at ~230 bytecode sites, so the strip is only
   legal as a same-FQCN source swap whose descriptors satisfy every one
   of these references (the phase06 ICCE lesson forbids any parallel
   package; the survivors relink onto the in-repo classes at dex time).
   The "zero references to stripped FQCNs in surviving bytecode" edge rule
   is therefore UNACHIEVABLE for Stage A′ as literally stated — it
   postulates consumers strip before producers. The honoured invariant is
   re-interpreted as ZERO UNSATISFIED references: every member the
   surviving aar code invokes on these 13 FQCNs is provided
   descriptor-exact by the ported source classes (verified: each port
   compiles against the same declarations the aar bytecode references —
   same FQCN, same member names, same descriptors; build failure or
   VerifyError is impossible because the shapes are pinned identical).
   Stage-H (phase24) drains the residual references to zero when the last
   aar class dies. This deviation is recorded here and in the commit
   message per the honest-failure doctrine.

## App call-site heat (per class)

| Class            | files | static call sites | ctor sites | hottest members (app) |
|------------------|-------|-------------------|-----------|-----------------------|
| NotifyEvent      | 21    | 19 (all NotifyEventListener) | 149 | setListener/notifyToListener dominate via dialog fragments |
| ThreadCtrl       | 4     | —                 | 9         | state-token shared by engine + service |
| CallBackListener | 1     | —                 | 3         | EditSyncTaskList adapter callbacks |
| StringUtil       | 10    | 40                | —         | convDateTimeTo_YearMonthDayHourMinSec (26), _HourMin (10), SecMili (3), getHexString (1) |
| MiscUtil         | 7     | 34                | —         | convertRegExp (17), getStackTraceString (16), (hexString 1: commented-out only) |
| Base64Compat     | 3     | 18                | —         | decode (9), encodeToString (9) — all NO_WRAP |
| SystemInfo       | 2     | 2                 | —         | getApplVersionName (1), listSystemInfo (1) |
| ZipFileListItem  | 2     | (accessors inline)| —         | SyncThread/SyncThreadSyncZip list items |
| CommonGlobalParms| 2     | —                 | —         | extended by GlobalParameters (log plumbing) |
| ThemeUtil        | 6     | 5                 | —         | isLightThemeUsed (4), getThemeColorList (1) |
| ThemeColorList   | 6     | field reads       | —         | title/text colour fields |
| SerializeUtil    | 0     | 0                 | —         | ZERO call sites anywhere (app AND surviving aar bytecode — binary-verified); ported only to complete the plan's 13-leaf set; its wire format matters if phase19+ ports adopt it |
| EncryptUtil      | 3     | 35                | —         | decrypt (11), initDecryptEnv (12), encrypt (9), initEncryptEnv (1), makeSHA1Hash (2 in ApplicationPasswordUtil) |

## Survivor-aar incoming references (javap census; 230 instruction sites total)

Complete per-member count (every invoke/field site across all 203
survivor class files; post-landing re-measurement, phase17-review):

```
NotifyEvent.notifyToListener:(Z[Ljava/lang/Object;)V           24 sites
NotifyEvent.setListener:(NotifyEvent$NotifyEventListener)V     19 sites
NotifyEvent.<init>:(Context)V                                  19 sites (12 classes)
ThemeUtil.getThemeColorList:(Context)ThemeColorList            12
CommonGlobalParms.getLogFileName                                12
ThemeColorList.title_background_color (field)                  12
ThemeColorList.title_text_color (field)                        11
ZipFileListItem.getParentDirectory                              9
ThemeUtil.getAppTheme                                           9
ThemeUtil.isLightThemeUsed (Activity overload / Context overload) 8+2
StringUtil.convDateTimeTo_YearMonthDayHourMinSecMili             8
CommonGlobalParms.isLogEnabled                                   8
ThemeColorList.text_color_disabled (field)                      8
CommonGlobalParms.getLogDirName                                 7
CommonGlobalParms.getApplicationTag                              7
CommonGlobalParms.getDebugLevel                                  5
StringUtil.getDumpFormatHexString                                4
MiscUtil.convertFileSize                                         4
CommonGlobalParms.getLogIntentSend                               4
ThemeColorList.text_color_warning (field)                       4
ThemeColorList.text_color_error (field)                         4
ZipFileListItem.getFileName                                      3
CommonGlobalParms.isLogcatEnabled                                3
ZipFileListItem.<init>:(...)V                                    2
ThreadCtrl.<init> / .isEnabled                                   2+2
CommonGlobalParms.getLogIntent{Rotate,Reset,Flush,Delete,Close}  2 each
ZipFileListItem.isUtf8Encoding/isDirectory                      1+1
ThreadCtrl.setDisabled                                          1
StringUtil.getHexString / .convDateTimeTo_YearMonthDayHourMinSec 1+1
CommonGlobalParms.getLogMaxFileCount/getLogLimitSize/getLogFileProviderAuth 1 each
SerializeUtil: ZERO references from surviving aar code (leaf, app-unused too — 
               ported to complete the pure-leaf set the plan names)
EncryptUtil/Base64Compat/SystemInfo/CallBackListener: ZERO incoming references
               from surviving aar classes (app-only consumers)
```

NOTE MiscUtil.convertFileSize: 4 aar-internal callers (CommonFileSelector,
FileSelectDialogFragment, CommonLogUtil, DirectorySelectPreference).
The `getStackTraceString` member has aar-internal ZERO callers and 16 app
callers — ported members are strictly a superset of both censuses.

## Support-free verification (javap constant-pool sweep, all 18 class files)

Zero `android/support` references in any of the 13 top-level + 5 nested
classes (NotifyEvent$NotifyEventListener, EncryptUtil$CipherParms,
Base64Compat$Coder/$Encoder/$Decoder) — Stage A′ leaves are confirmed
support-parent-free; no androidx parent substitution applies to any of
them (the "extend ANDROIDX parents" rule is vacuously satisfied — none
of the 13 extend any support/androidx parent).

## Serial-form notes (binary-compat discipline)

- None of the 13 carry an explicit serialVersionUID in bytecode
  (javap -v sweep found none) — ZipFileListItem is the only Serializable
  (Externalizable impl: serialVersionUID derives from the class shape;
  the port reproduces the shape byte-for-byte: same fields, same
  external write/read order). ZipFileListItem instances do NOT cross
  process boundaries or persist to disk (in-memory zip listing only —
  SyncThread.java:182 field dies with the worker), so svUID drift risk
  is nil; shape parity is pinned by oracle regardless.
- EncryptUtil serialises NOTHING; its CipherParms is a plain holder —
  binary-compat is instead the key-derivation/output-format freeze,
  proven by committed fixtures.
- CommonGlobalParms is not Serializable either; GlobalParameters extends
  it (field-compatible port keeps all fields + accessors descriptor-exact).

## Fixture provenance (EncryptUtil v9)

Fixtures under `SMBSync2/src/test/resources/fixtures/encryptutil-v9/`
are generated by `scripts/gen-encryptutil-v9-fixtures.sh` driving a
one-off harness against the at-generation-time aar bytecode (pre-strip), with BC
explicitly registered (the JVM tests must do the same; on-device the
platform registers BC itself). Passwords are synthetic; no user data.
Contents: one v9 ciphertext per plaintext-family (ascii, latin1, CJK
UTF-8, long-string, with-specials) plus a truncated sample (cut 7 bytes
off a fresh long encryption); the wrong-key / wrong-IV negatives are
NOT separate files — they are derived by the TESTS from the committed
positives (deterministic bytes: a CipherParms from a different password
or a mixed key/IV pair), so no flake is possible — and a SHA-1 vector
file. The generator's writer-of-record is the PRE-STRIP aar bytecode:
since the phase17 strip (commit 2) the noslf4j aar no longer defines
EncryptUtil, so the script now reads the PRISTINE
`Utilities-1.0.19.aar` (its EncryptUtil/Base64Compat are byte-identical
to the pre-strip noslf4j copies and slf4j-free) — re-running emits
DIFFERENT ciphertext bytes (time prefix, by design); regeneration is a
reviewed re-commit decision, mirroring the lint-baseline discipline.
phase26 re-uses the committed fixtures as-is for the v9→v10 drill.
