# Phase 23 red-first evidence — zip-cluster oracles

Oracle doctrine (MISSION_V2 test posture): every behaviour-freeze oracle
observed RED against a deliberate mutation BEFORE the port landed, with
retained artifacts. Raw evidence: `.verify/phase23/red-first/` (gitignored
by design; this tracked copy documents the run). The mutant was placed in
the TEST source set as a same-FQCN source
(`SMBSync2/src/test/java/com/sentaroh/android/Utilities/ZipUtil.java`),
which javac orders ahead of the aar on the unit-test classpath (the
phase18/phase22 technique, reused exactly), then deleted (worktree clean
of it — `git status` shows only the port + oracle additions).

## Baseline (GREEN on the live aar + embedded 1.3.2-mod, before any mutation)

37 tests across 2 new classes (21 ZipUtilOracleTest + 16
Zip4jSwapFixtureTest — the per-class split in the census initially
misstated as 19+18; corrected against the retained XMLs). The suite earned its keep BEFORE any porting:
live-aar truth corrections (expectation errors found while baselining,
all against the AAR's actual behaviour, not aar surprises):
- createZipFile DEFLATEs even tiny files (the <100-byte STORE rule is
  BufferedZipFile.addItemInternal-only, NOT in the streamed writer).
- old-dirs.zip's entry set is exactly ['src/'] (createZipFile does not
  recurse; the app enumerates children itself).
- detectFileNameEncoding on the pure-ASCII old-std.zip returns NULL
  (1.0.3 chardet has no ASCII prober; 2.5.2 grew one — see the census
  pin-7 for the port's deliberate neutralisation).
- 1.x wrong-password reflection surfaces InvocationTargetException; the
  pins assert the ROOT CAUSE FQCN (net.lingala.zip4j.exception.
  ZipException) — the type the sync thread's catch arms name.
- The aar's 1.x writer did NOT set the UTF-8 GPF bit on names (bit-3
  data-descriptor layout) — cross-tool read-back is the requirement,
  byte-identity of old-vs-new writers is not achievable nor required.

## Mutant set (1 shadow source, 5 mutations)

| mutation | mutation detail | targeted tests | observed |
|---|---|---|---|
| M1 | DEFAULT_ZIP_FILENAME_ENCODING "UTF-8" → "utf-8" | defaultZipFilenameEncodingIsUtf8, defaultEncodingConstantIsUtf8 | 2 RED (ComparisonFailure UTF-8 vs utf-8) |
| M2 | dosToJavaTme drops the 2× second factor | dosToJavaTimeRoundTrips…, dosToJavaTimeOddSeconds…, dosToJavaTimeHalvesTheDosSecondWordOnDecode | RED (the strengthened :30 pin catches what :00 pins cannot) |
| M3 | detect feed reversed before Cp850 encode | detectFileNameEncodingReturnsShiftJis…, detectFileNameEncodingOnShiftJis… | 2 RED (SHIFT_JIS → null) |
| M4 | all create* writers return false | writer/round-trip pins incl. every cross-tool + old-reader direction | 11 RED (3 in ZipUtilOracleTest: createZipFile/createAes128/createAes256 round-trips + 8 in Zip4jSwapFixtureTest: std/aes128/aes256 write-read, both BufferedZipFile add/remove cycles, all three currentWorld→old-reader pins) |
| M5 | javaToDosTime sec-word drift `(sec>>2)+1` | javaToDosTimeEncodesKnownInstant + round-trip pair | RED |
| (collateral) | shadow's simplified listing (sort dropped) | buildZipFileList… listing-order pins | RED (distinct from targeted; the aar's two-stage sort is pinned) |

Mutant run (both classes): **37 tests, 21 RED** — retained in
`.verify/phase23/red-first/TEST-com.sentaroh.android.Utilities.{ZipUtilOracleTest,Zip4jSwapFixtureTest}.xml`
plus the mutant source itself (`mutant-ZipUtil.java`).

Baseline restored after mutant deletion: 37/37 GREEN, full repo suite
335/335 GREEN on the OLD world; after the atomic swap (same session,
same branch): **335/335 GREEN on the NEW world** (zip4j 2.11.6 +
juniversalchardet 2.5.2, aar stripped, ports live).

## Never-red pins (honestly reported)

- Zip4jSwapFixtureTest.oldWriter* fixture-CONSTANT pins (fixture sha256
  etc.): the mutant cannot alter committed bytes — these pins verify
  the FIXTURES, not the code; their red channel is the
  fixture-regeneration path, deliberately not exercised (fixtures are
  frozen old-writer evidence).
- juzNames/juzText read-back helpers: exercised only through writer
  paths (M4 covers them transitively).
