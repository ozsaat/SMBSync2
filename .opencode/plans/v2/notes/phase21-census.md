# Phase 21 census — Utilities-aar LogUtil cluster port (Stage E)

Branch `phase21-util-log`. Census instrument: `/tmp/opencode/p21b/clsdiff.py`
(raw .class parser — byte-exact UTF8, ldc/invoke multisets per method, member
surface; validated: 47/47 parse, self-`cmp` divergence-free, String-ldc counts
cross-checked equal to javap on CommonLogWriter 46/46 and reconciled per method).
Scratch corpus: `/tmp/opencode/p21b/old-cls/...` (47 extracted aar classes),
per-class JSON dumps in `/tmp/opencode/p21b/dumps/`.

## Port set (frozen)

47 class defs under `com.sentaroh.android.Utilities.LogUtil.*`, all 47 confirmed
present in the current aar and ZERO survivor references remain anywhere else in
the aar (grep over extracted `*.class`: 0 hits; a first grep run returning "1"
was the `classes.jar` container itself — binary match artifact, re-run with
`--include='*.class'`).

| class | fld | mth | notable |
|---|---|---|---|
| CommonLogConstants | 1 | 1 | `LOG_FILE_BUFFER_SIZE = 1048576` (int, ConstantValue) |
| CommonLogFileListItem | 8 | 1 | plain DTO |
| CommonLogUtil | 3 | 25 | + `$1` comparator |
| CommonLogWriter | 15 | 19 | + `$1` Thread, `$2` Comparator |
| CommonLogFileListAdapter | 6 | 15 | + `$1`, `$ViewHolder` |
| CommonLogFileListDialogFragment | 20 | 73 | + 36 inners ($1..$33, $24$1, $31$1, SaveViewContents) |

Anonymous-class census of the outer dialog fragment: every `$N` implements
exactly 1 interface (listener-shaped), except `$31` extends Thread. Method-count
shapes: 2-method = single-callback listener; 3–4 methods = TextWatcher/notify
multi-callback shapes.

## Frozen constants (byte-exact from ldc multisets — port must reproduce verbatim)

CommonLogWriter:
- `setLogId`: TWO paddings — `(li + "                 ")` **17 spaces** then
  `.substring(0, 16) + " "` with a **1-space** ldc. (Byte-confirmed: len=17 and
  len=1 UTF8 entries; CFR's 17-space rendering vindicated, javap display
  misleading.)
- rotate SDF pattern: `yyyy-MM-dd_HH-mm-ss-SSS`
- trailing-space family (DO NOT trim): `"I "`, `"M I "`, `"D I "`,
  `"Logfile was rotated "`, `"Logfile was deleted "`, `", debug="`,
  `", logEnabled="`, `", log_enabled="`, `"initialized dir="`,
  `"re-initialized dir="`, `", HWM="`,
  `"CommonLogWriter Thread was ended by idle timer. TID="`,
  `"CommonLogWriter Wait error. error="`, `"LogReceiver"`, `"CommonLogWriter"`.
- idle timers (ldc2_w longs): 1000, 30000 ms.
- openLogFile: int 1048576 (buffer size; = LOG_FILE_BUFFER_SIZE usage).
- putLogMsg/Accessors see fld list below.

CommonLogUtil:
- separator family: `" "` ×many, `"M "`, `"D "` — trailing space again.
- buildLogCatMsg: joins varargs then `msg + " " + ident` (1-space ldc twice:
  `" "` separators) — see dump JSON for exact per-method multisets.

CommonLogFileListDialogFragment:
- `APPLICATION_TAG = "LogFileManagement"` (ConstantValue; acc static final)
- `MAIL_TO = "gm.developer.fhoshino@gmail.com"`
- int consts: 131073 (0x20001 = TYPE_CLASS_TEXT |
  TYPE_TEXT_FLAG_MULTI_LINE — EditText.setInputType,
  getProblemDescription), 262144 (createTempLogFile copy-buffer
  byte[] size), 268435456 = 0x10000000 (Intent.setFlags
  FLAG_ACTIVITY_NEW_TASK at 4 sites (sendPasswordMail,
  sendLogFileToDeveloper, showLogFile, the $31 thread's zip-send) —
  post-landing review correction: NOT a window flag; the census
  guessed "window flag" and never resolved it — the port sites +
  zero-divergence ldc pins settle the semantics).
- raw `\n` ldc literals in createTempLogFile (file-path separator
  lines) and confirmDeleteLogFile (delete_list `sep`).

CommonLogConstants:
- `LOG_FILE_BUFFER_SIZE` int 1048576 — the only member.

## Interfaces / supers (reparent table)

- outer dialog fragment: `android/support/v4/app/DialogFragment` → port to
  `androidx.fragment.app.DialogFragment` (expected sole structural rewrite;
  `cmp` normalizes `android/support/v4/ → androidx/`).
- `$31` extends `java/lang/Thread`; all other `$N` implement 1 interface each
  (resolved by name when porting from CFR).

## Static-init facts (javap-confirmed earlier, carried in dumps)

CommonLogWriter `<clinit>`: ArrayBlockingQueue(5000), debug_level=1,
log_enabled=true, threadCtrl=new ThreadCtrl(). Notify threshold
`mLogMessageQueue.size() > 500` lives in CommonLogWriter.ENQUEUE
(:74), NOT in CommonLogUtil (phase21-review correction: original
census mis-attributed it to buildPrintLogMsg — javap of the old-aar
CommonLogUtil shows no 500 constant; all its sipush are 512
StringBuilder capacities). Writer thread
"CommonLogWriter" @ MIN_PRIORITY (1), `setLogId("LogReceiver")` on
empty id.

## Call-site heat (app source, grep)

- ActivityMain: flushLog ×9 (@517/1658/1663/1942/2208/2220/2317/5241/5246),
  closeLog @2241, LogFileListDialogFragment.newInstance @1943–44,
  getLogFilePath @2324/2327.
- SyncService: closeLog @242.
- app subclasses `Log/LogUtil.java` (extends CommonLogUtil),
  `Log/LogFileListDialogFragment.java` (extends CommonLogFileListDialogFragment)
  keep same FQCN imports; `Log/LogConstants.java` broadcast actions are built
  from the WRONG-class-name APPLICATION_TAG "LogFileManagement" — audit its
  coupling to CommonLogConstants after port (they do NOT collide: the app class
  defines its own constants).
\@tags trivia: CommonLogUtil, CommonLogWriter etc. import
`com.sentaroh.android.Utilities.R` — transitive-R symbol presence already
verified against R.txt (all present).

## Quirks frozen (from javap/CFR + dumps)

- NEW (live-oracle discovery): buildPrintLogMsg(String id, String cat,
  String... msg) — the explicit-id overload — uses the id RAW (no
  setLogId padding). Callers pass pre-padded 17-char ids; the overload
  appends verbatim. The instance-id overload (cat, msg...) uses
  mLogIdent (padded). Bytecode-verified: aload_1 straight to append.
- NEW (live-oracle discovery): createLogFileList does NOT filter
  directories — `startsWith` filter only; `File.listFiles()` returns
  dirs, `length()` on a dir is FS-dependent (4096 typical), and the
  item enters the list+sort. Consequence: houseKeepLogFile may attempt
  `File.delete()` on a matching DIRECTORY (succeeds only if empty).
  Port must keep this verbatim.
- NEW: the adapter's raw 15 javap entries = 1 ctor + 14 declared
  methods, and the 14 INCLUDE the javac BRIDGE
  `getItem(I)Ljava/lang/Object;` (covariant override) plus both
  `access$` synthetics — getDeclaredMethods does NOT hide bridges
  (phase21-review probe: the original "bridges hidden in the test
  runtime" rationale was wrong; the 14 pin and the raw 15 clsdiff
  count are both correct, the ctor is the 15th entry).
- NEW: SaveViewContents is PACKAGE-PRIVATE, NON-STATIC (carries
  this$0), 2 fields (log_enabled + this$0), single ctor taking the
  outer instance — CFR renders it misleadingly plain.

- createLogFileList filter: keep only files `startsWith(logFileName)` AND
  `startsWith(logFileName+"_20")` — current log file excluded from rotation
  candidates; empty-list branch appends one blank CommonLogFileListItem.
- houseKeepLogFile: `while (size - (maxFileCount+1) > 0) delete oldest` — the
  classic off-by-one survived.
- CommonLogUtil$1 comparator descending by long subtraction (arg1 − arg0);
  CommonLogWriter$2 ascending (arg0 − arg1).
- writeLog init branch calls `Log.v` UNGATED (needs debugLevel=0 in JVM tests
  to stay quiet; on device Log util is stubbed by androidx test? NO — real
  android.util.Log requires runtime; unit tests set cgp debugLevel=0 and rely
  on R-typed but JVM-safe paths, context null tolerated in writeLog(null,…)).
- sendLogFileToDeveloper: double createZipFile quirk (temp zip, then encrypted
  zip) — $31 Thread shapes; CommonDialog/showCommonDialog/getSupportFragmentManager
  references are androidx (post-phase20 sources).
- rotate name: log_dir+logFileName+"_"+SDF(now)+".txt".
- default log_limit_size = Integer.MIN_VALUE ⇒ `rotateLogFileConditional`
  (logFile.length() >= limit) fires on EVERY putLogMsg until the app sets a
  real limit — the app always does; tests/harness set 1 GiB. Quirk frozen.
- ROTATE-after-CLOSE takes the `printWriter==null` branch (bare rename, NO
  reopen); the full rotate (flush/close/rename/OPEN/housekeep) needs an open
  writer. Reset-before-rotate in tests/harness.
- LogFileListDialogFragment bundle keys: theme_id/retainInstance/
  showSaveButton/title/msgtext/enableMsg/subject (paired put/get tests land
  with port commit per phase20 precedent).
- LogFileListDialogFragment newInstance signatures ×2 overloads (boolean first,
  String first) — from census method list.

## Oracle plan (red-first)

1. Constants pins via reflection — acc=26 (0x1a) fields are
   private|static|final: readable only via setAccessible, same route as the
   existing DialogClusterConstantsTest.
2. setLogId padding/truncation oracle (17-space pad, substring(0,16)+" ").
3. createLogFileList filter+order oracle on temp dirs (File.setLastModified).
4. buildLogCatMsg/buildPrintLogMsg shape tests ("M "/"D " prefixes, spaces).
5. Round-trip fixture generated NOW with aar writer (debugLevel=0,
   deterministic "M I <fixed-ts> <id>msg" lines), committed; post-port source
   writer must reproduce byte-identical file + old-writer→new-reader pin.
6. Rotate naming device/time-seeded → pinned via list-filter oracle + ldc
   multiset; disclose honestly in census.
7. Mutant red-first: test-source FQCN shadowing on test classpath (proven
   phase18 technique), XML + transcript retained under
   `.verify/phase21/red-first/` + tracked copy in notes/.

## Boundary (repot reference)

`grep -rl 'com/sentaroh/android/Utilities/LogUtil'` over current-aar classes
(`--include='*.class'`) → **0 survivors**; classes.jar container match was an
artifact. Strip list goes 113 → 160 in scripts/repackage-utilities-aar.sh
(STRIP_CLASSES block line ~245).

Strip list (OLD aar inner names, 47 entries) = the `ls` of
`/tmp/opencode/p21b/old-cls/com/sentaroh/android/Utilities/LogUtil/` above,
mapped to `com/sentaroh/android/Utilities/LogUtil/<name>`.

## Census instrument notes

clsdiff.py quirk fixes recorded (session evidence): stray `pos += 2`
misreading access_flags; describe_ref NAT double-deref; bipush=2B;
istore family 0x36–0x3a = 2B; dload/lload 0x16/0x18 present; fconst/dconst
0x0b–0x0f present; ldc CONSTANT_Class; 0xbe arraylength=1B (mistaken 3B
branch); tableswitch/lookupswitch/wide special-cased. All fixed; 47/47 parse.
