# Phase 21 red-first evidence (Stage E — LogUtil cluster oracles)

Retained artifacts: `.verify/phase21/red-first/` (gitignored): 4 mutant-run
XMLs + transcript.txt. This file is the tracked copy of the accounting.

## Method

Classpath-shadowing mutants (phase17/18/19/20 technique): same-FQCN Java
sources dropped into `SMBSync2/src/test/java/com/sentaroh/android/
Utilities/LogUtil/` — the test classpath precedes the aar, so the suite
exercised MUTANT implementations, went red, and the mutants were deleted
immediately after (verified: tree holds only the 4 test classes).

Mutants deployed (scratch copy: /tmp/opencode/p21b/mutants/):
1. `CommonLogConstants` — LOG_FILE_BUFFER_SIZE drifted 0x100000 → 0x80000.
2. `CommonLogUtil` — setLogId 8-space pad + substring(0,15) (no trailing
   space); buildLogCatMsg extra space; explicit-id buildPrintLogMsg PADS
   the raw id; getLogFilePath drops ".txt"; list sort flipped ascending;
   empty-list blank item REMOVED.
3. `CommonLogWriter` — enqueue notify threshold `>=500` ignoring
   force_notify; setLogId 8-space pad; initParms drops the trailing "/"
   from log_dir; ROTATE DELETES the head (no rename); DELETE deletes;
   openLogFile OVERWRITE mode (no append); disabled-RESET branch kept.
4. `CommonLogFileListDialogFragment` — APPLICATION_TAG/MAIL_TO drifted;
   ONE newInstance overload; SaveViewContents made static.
   `CommonLogFileListAdapter` — 7 fields (bogus extra); shape drift.

## Result (JDK-17 gradle run, 2026-12-07)

27 tests / 23 RED across all 4 mutant families:
- LogUtilClusterConstantsTest: 2/4 red (buffer size, APPLICATION_TAG+MAIL_TO)
- CommonLogUtilBehaviourTest: 11/11 red (all pad/shape/filter/list pins)
- CommonLogWriterFixtureTest: 5/7 red (sendBasic/rotateSplit/reset/
  deleteCurrent/sendAfterPrime byte-identity all broke — sendAfterPrime
  was RENAMED resetThenSend_writesSingleLateLineInPrimedDir in the
  phase21 review pass; same test body, mutant-run history predates it)
- CommonLogFileListDialogFragmentShapeTest: 5/5 red (super, overloads,
  showDialog signature, SaveViewContents static-drift, adapter 7-field)

NEVER-RED (4, honestly reported):
1. `LogUtilClusterConstantsTest.commonLogConstants_fieldShapeIsPublicStaticFinalInt`
   — the Constants mutant drifted the VALUE, not the modifier shape; the
   shape pin guards future port edits, not this mutant.
2. `LogUtilClusterConstantsTest.commonLogWriter_staticInitCarriesTheAarStructuralDefaults`
   — the Writer mutant kept the structural statics (queue/HWM/threadCtrl)
   verbatim; scalar-state drift was targeted instead.
3. `CommonLogWriterFixtureTest.resetRotatesAwayWhenLoggingIsDisabled`
   — the mutant's disabled-RESET branch still produced no files; both
   implementations agree on the observable. Device-gated anyway (no
   bare-rename rename happens — nothing to observe on JVM).
4. `CommonLogWriterFixtureTest.deleteWithoutOpenWriter_noThrowAndNoFileTouched`
   — the mutant kept the `printWriter != null` guard on DELETE; the
   closed-writer no-op is common to both.

All 4 remain as regression pins for the PORT (where they will be
exercised against genuinely fresh source).

## Green restoration

Mutants purged; `--tests 'com.sentaroh.android.Utilities.LogUtil.*'`
re-run: 27/27 green against the live aar (the in-repo LogUtil classes
still unresolved — they resolve to the aar bytecode). Full-suite
verification happens in the swap commit's `make verify`.
