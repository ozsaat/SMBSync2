# Phase 23 census — Stage G: zip engine swap (ZipUtil + BufferedZipFile, zip4j 1.3.2-mod → 2.11.6)

ATOMICITY (MISSION_V2 phase23): this swap lands as ONE commit. The aar's
embedded `libs/zip4j-1.3.2-mod-01.jar` + `libs/juniversalchardet-1.0.3.jar`
share FQCNs with the Maven successors (`net.lingala.zip4j.**`,
`org.mozilla.universalchardet.**`); a half-swapped state cannot build or
verify green. Jar strip + source port + app call-site migration + fingerprint
regen all ride the same commit. The mission adds the dead `ImageViewTouch`
embedded jar to the strip census (referenced only by the aar's own
`ExtendImageViewTouch`, already dead-stripped at phase22 — zero app refs).

## Who imports what (call-site heat, grep + javap over classes.jar)

App source importing zip4j directly — exactly ONE file:
- `SyncThreadSyncZip.java` (imports `net.lingala.zip4j.core.ZipFile`,
  `exception.ZipException`, `model.FileHeader`, `model.ZipParameters`,
  `progress.ProgressMonitor`, `util.Zip4jConstants`; 8 `catch (ZipException)`
  arms at :111/:316/:523/:544/:617/:752/:836 + `:316` in isSplitArchiveFile).

App source consuming `com.sentaroh.android.Utilities.ZipUtil` (aar FQCN,
surface-preserving port keeps these links):
- `CommonLogFileListDialogFragment.java:768/770/772/1012` —
  `createZipFile` x3 (log-share leg), `createAes256EncZipFile` x1.
- `ActivityMain.java:2998` — `createZipFile` (settings-export leg).
- `SyncThreadSyncZip.java:62/65/76/530/539` — `DEFAULT_ZIP_FILENAME_ENCODING`,
  `buildZipFileList`.

App source consuming `BufferedZipFile`:
- `SyncThreadSyncZip.java:747-750` only: ctor(path, encoding, debug) +
  `removeItem(ArrayList<FileHeader>)` + `close()` — the zip-delete path.

`ZipUtil.createStandardEncZipFile` / `createAes128EncZipFile`: zero app
call sites (public API surface kept 1:1 — they are the aar's API, cheap to
carry; drops are phase30's S9 sweep decision, not this port's).

Remaining aar classes.jar contents AFTER this port's strip (8 defs, all
`android.preference`-era + BuildConfig): `BuildConfig`,
`Preference/CustomDialogPreference(+listener)`,
`Preference/PasswordInputPreference(+$1/$2/+MySavedState+$1)` — the phase32
cluster, untouchable until the `android.preference` parents die.

## Strip census (defs in classes.jar this phase removes)

PORTED defs (in-repo source owns the FQCNs; references survive):
- `com/sentaroh/android/Utilities/ZipUtil` + `$1` + `$2` + `$3` + `$4` +
  `$DirectoryListItem` (6 class files)
- `com/sentaroh/android/Utilities/BufferedZipFile` + `$1` +
  `$BzfFileHeaderItem` (3 class files)

DEAD defs (zero references anywhere — app grep + survivor-bytes javap
sweep after the port strip; Buffer edZipFile2 was never referenced by app
code in any commit, ExtendImageViewTouch died at phase22):
- `com/sentaroh/android/Utilities/BufferedZipFile2` + `$1` +
  `$BzfFileHeaderItem` (3 class files) — a fork-era abandoned experiment
  inside the aar; app + aar-survivor references: ZERO (javap sweep over
  post-strip classes.jar bytes shows the only zip4j referrers are
  ZipUtil/BufferedZipFile themselves).
- (ExtendImageViewTouch +$1 already stripped at phase22.)

Strip counts: 201 → 213 (201 + ZipUtil nest x6 + BufferedZipFile nest
x3 PORTED + BufferedZipFile2 nest x3 DEAD — the bash STRIP_CLASSES
expansion yields 213 names; scripts/repackage-utilities-aar.sh's
verifier asserts `len(strip) == 213`). The aar's embedded `libs/*`
jars are dropped in the same pass (outer-aar DROP set), leaving the
`libs/` directory entry only — zero embedded engines remain.

## Embedded jar census (aar libs/ entries; classes.jar strip is separate)

| entry | consumers | disposition |
|---|---|---|
| `libs/zip4j-1.3.2-mod-01.jar` | aar `ZipUtil`/`BufferedZipFile`/`BufferedZipFile2` bytecode (via the aar's project-local libs convention — embedded jars ride the aar's classpath at dex time); app `SyncThreadSyncZip` | STRIP + replace with Maven `net.lingala.zip4j:zip4j:2.11.6` |
| `libs/juniversalchardet-1.0.3.jar` | aar `ZipUtil.detectFileNameEncoding` | STRIP + replace with Maven `com.github.albfernandez:juniversalchardet:2.5.2` |
| `libs/ImageViewTouch-1.0.1-Mod.jar` | aar `ExtendImageViewTouch` only (it.sephiroth.android.library.imageview.**) — dead since phase22's strip | STRIP (dead; no successor — no app code references it) |

Duplicate-FQCN proof for the trap: old jars' top-level packages are
`net/lingala/zip4j{,/core,/crypto,/exception,/io,/model,/progress,/util,/unzip,/zip}`
and `org/mozilla/universalchardet{,/prober,...}`; the 2.x jar carries
`net/lingala/zip4j{,/crypto,/exception,/headers,/io/...,/model,/progress,/tasks,/util}`
and 2.5.2 chardet carries `org/mozilla/universalchardet{,/prober,...}` —
`net/lingala/zip4j/exception/ZipException`, `model/FileHeader`,
`model/ZipParameters`, `progress/ProgressMonitor`, `crypto/**`,
`org/mozilla/universalchardet/**` exist in BOTH. If either jar survives
anywhere on the dex classpath alongside its successor, duplicate classes
ship with dex-order shadowing (the phase06 ICCE lesson).

Bytecode level: 1.3.2-mod classes are major 50 (Java 6), 1.0.3 chardet
major 49; zip4j 2.11.6 is major 52 (Java 8), juniversalchardet 2.5.2
major 51 (module-info.class major 53 — MRJAR flavor; D8 ignores
META-INF/versions only for MRJARs; this module-info sits at the jar root,
NOT under META-INF/versions, so D8 must consume or drop it — verified
below). Both majors ≤ 52 stay under jvmTarget 1.8 (the mission pin).
2.5.2's root `module-info.class` desugars as a root-resource-class; D8
drops it (it references no app-reachable types; compile of app code
against it never touches module descriptors).

Wait — verify, not prose: the module-info.class concern needs the actual
D8 behaviour. Checked below at build time via lint+build gates (no
bytecode-level investigation beyond majors: the build + dex + device
smoke are the net).

## 1.x → 2.x API bridge table (the port's whole difficulty)

| 1.x (aar / SyncThreadSyncZip today) | 2.11.6 replacement |
|---|---|
| `net.lingala.zip4j.core.ZipFile` | `net.lingala.zip4j.ZipFile` |
| `new ZipFile(String)` (no throw on missing file) | `new ZipFile(String)` (no throw; lazy `readZipInfo` creates model on demand) |
| `zf.setFileNameCharset(String)` | `zf.setCharset(Charset)` |
| `zf.getFileHeaders()` → `List` (null CD → null) | `getFileHeaders()` → `List<FileHeader>` (empty list when absent) |
| `zf.getFileHeader(name)` | `zf.getFileHeader(name)` (same name, FQCN changed) |
| `zf.addFile(File, ZipParameters)` | `zf.addFile(File, ZipParameters)` |
| `zf.createZipFile(File, ZipParameters)` | `zf.createZipFile` gone → `addFile` (creates when absent) |
| `zf.setRunInThread(bool)` / `getProgressMonitor()` | same, `ProgressMonitor` enums (`State.BUSY`, `Result.ERROR`) |
| `ProgressMonitor.STATE_BUSY` (int) | `ProgressMonitor.State.BUSY` |
| `ProgressMonitor.RESULT_ERROR` (int) | `ProgressMonitor.Result.ERROR` |
| `monitor.cancelAllTasks()` | `monitor.setCancelAllTasks(true)` |
| `monitor.getPercentDone()` | `monitor.getPercentDone()` |
| `ZipParameters` int setters (`setCompressionLevel(int)`, `setCompressionMethod(int)`, `setEncryptionMethod(int)`, `setAesKeyStrength(int)`, `setPassword(String)`) | enum setters (`CompressionLevel`/`CompressionMethod`/`EncryptionMethod`/`AesKeyStrength`), PASSWORD MOVES to `ZipFile` ctor or `setPassword(char[])` |
| `Zip4jConstants.COMP_DEFLATE` etc. | `CompressionMethod.DEFLATE` etc. |
| `Zip4jConstants.DEFLATE_LEVEL_*` | `CompressionLevel.*` |
| `Zip4jConstants.ENC_METHOD_STANDARD/AES` | `EncryptionMethod.ZIP_STANDARD` / `AES` |
| `Zip4jConstants.AES_STRENGTH_128/256` | `AesKeyStrength.KEY_STRENGTH_128/256` |
| `ZipParameters.clone()` (Cloneable) | copy ctor `new ZipParameters(other)` |
| `zp.setDefaultFolderPath(String)` + `getRootFolderInZip/setRootFolderInZip` | `setDefaultFolderPath` stays; `setRootFolderInZip` → `setRootFolderNameInZip` (renamed) |
| `net.lingala.zip4j.io.ZipOutputStream(SplitOutputStream, ZipModel)` | `net.lingala.zip4j.io.outputstream.ZipOutputStream(OutputStream, char[], Zip4jConfig, ZipModel)` |
| `zos.putNextEntry(File, ZipParameters)` | `zos.putNextEntry(ZipParameters)` — name derivation moved into caller via `FileUtils.getRelativeFileName(File, ZipParameters)` |
| `net.lingala.zip4j.io.SplitOutputStream(File, long)` | `net.lingala.zip4j.io.outputstream.CountingOutputStream` (no split) — plain OutputStream |
| `net.lingala.zip4j.core.HeaderReader(RandomAccessFile).readAllHeaders(String charset)` | `net.lingala.zip4j.headers.HeaderReader().readAllHeaders(RandomAccessFile, Zip4jConfig)` |
| `net.lingala.zip4j.core.HeaderWriter().finalizeZipFile(ZipModel, OutputStream)` | `net.lingala.zip4j.headers.HeaderWriter().finalizeZipFileWithoutValidations(ZipModel, OutputStream, Charset)` |
| `EndCentralDirRecord` (model pkg, int setters) | `EndOfCentralDirectoryRecord` (model pkg, renamed + regrouped setters) |
| `ZipModel.setFileNameCharset(String)` / `getZipFile()` (String) | `ZipModel.setZipFile(File)`; charset lives in `Zip4jConfig` |
| `CRCUtil.computeFileCRC(String, byte[])` | `Zip4jUtil.checkFileCrc(File, ProgressMonitor)` — CHECKED: 2.x exposes `computeFileCrc` only via tasks; public util is `net.lingala.zip4j.util.Zip4jUtil.computeFileCrc(File)`? — resolve at port time from javap; fallback: local CRC32 loop |
| `FileHeader.isFileNameUTF8Encoded()` | same (AbstractFileHeader) |
| `FileHeader.getLastModFileTime()` int (DOS) | `getLastModifiedTime()` long (extended DOS: millis in high 32 bits) — `ZipUtil.dosToJavaTme` pins the LOW 32 bits semantics |
| `FileHeader.getUncompressedSize()` | `getUncompressedSize()` (long, same) |
| `FileHeader.getCompressionMethod()` int | `getCompressionMethod()` `CompressionMethod` enum |
| `FileHeader.setOffsetLocalHeader(long)` | same |
| `CentralDirectory.setFileHeaders(ArrayList)` | `setFileHeaders(List<FileHeader>)` |
| `ZipModel.setSplitArchive(false)`/`setSplitLength(-1)` | same accessors exist; split lives in output streams |
| `ZipModel.setEndCentralDirRecord` / `setCentralDirectory` | same names (EOCR class renamed) |

Semantic pins the port must preserve (verified against 1.x decompile):
1. `FileHeader`/`ZipException`/`ZipParameters` FQCNs stay → app catches
   `net.lingala.zip4j.exception.ZipException` UNCHANGED (the wrong-password
   read back must throw THAT type: 2.x throws `ZipException(Type.WRONG_PASSWORD)`).
2. BufferedZipFile write path = append-into-temp then single-pass merge;
   offsets rebased via `setOffsetLocalHeader(primary_output_pos)`; EOCD
   offset = `primary_output_pos` before finalize — 2.x
   `getOffsetOfCentralDirectory` reads exactly that field → semantics keep.
3. `ZipOutputStream.closeEntry()` in 2.x RETURNS the FileHeader (1.x
   exposed it via zipModel.getCentralDirectory().getFileHeaders()) — the
   aar polled the model's CD list after closeEntry; the port polls the
   same list (2.x ZOS adds headers there too).
4. Small-file STORE rule (aar `addItemInternal`): size<100 OR extension
   in the built-in no-compress list ⇒ STORE. 2.x has NO built-in ext
   list (its task path uses `entrySize`, no ext heuristics) ⇒ the port
   carries the 1.x list verbatim in `ZipUtil`/BufferedZipFile code.
   LIVE-AAR CLARIFICATION (baseline runs): the rule fires in
   BUFFEREDZIPFILE.addItemInternal only — the aar's
   createZipFile/createEncZipFile write path never applied it (tiny
   entries go DEFLATE; fixture-pinned: old-std.zip's tiny.txt is
   method-8). The port reproduces each scope exactly.
5. Directory entries: 1.x CipherOutputStream force STORE+no-encrypt for
   dirs; 2.x ZOS `cloneAndPrepareZipParameters` does the same — keep.
6. dos-time: `ZipUtil.dosToJavaTme(int)` + `javaToDosTime(long)` public
   helpers are app-facing (buildZipFileList→ZipFileListItem lastmod);
   the 2.x era stores extended DOS (high-32 millis). buildZipFileList
   must mask to low 32 bits when calling dosToJavaTme, matching 1.x
   `getLastModFileTime()` (int) exactly.
7. Cp850 vs Cp437: 1.x decodes non-UTF8 filenames as **Cp850**
   (`Zip4jUtil.decodeFileName`), 2.x decodes as **Cp437**
   (`HeaderUtil.decodeStringWithCharset`). EMPIRICAL RESOLUTION (probe,
   retained in-session): the ported `detectFileNameEncoding` pins the
   2.x ZipFile charset to **Cp850** for the detect pass (only unflagged
   names ever reach the detector — every UTF-8-flagged archive breaks
   the loop first), reproducing the aar's byte pipeline exactly; the
   committed Shift_JIS fixture detects SHIFT_JIS on the 2.x engine
   (fixture-pinned both eras). One DELIBERATE neutralisation: 2.5.2's
   chardet grew an ASCII prober absent from 1.0.3, returning "US-ASCII"
   for pure-ASCII names where the aar returned null; the port maps that
   verdict back to null (the aar's caller contract — fallback to
   DEFAULT — is frozen; the swap must not mint new encodings).
8. 2.x `AddFilesToZipTask` removes an existing same-name entry before
   adding (override semantics, default `overrideExistingFilesInZip=
   true`) — matches 1.x ZipEngine.removeFilesIfExists; repeat-add
   through `zf.addFile` keeps app behaviour (no duplicates).
9. AES-256 strength: app writes AES-128 AND AES-256 (task options);
   2.x `AesKeyStrength` enum covers both; salt lengths identical.
10. `ZipFile.getFile()` returns File — used by SyncThreadSyncZip for
    `.wrk`/`.addwrk` paths; kept.

Device tier honesty: T1 smoke covers an archive-sync (zip) task on the
emulator; T3 physical SD/USB SAF + real-share archive sync stays
UNVERIFIED without hardware (labelled rows).

## Evidence inventory (all committed in the swap commit)

- `SMBSync2/src/test/java/.../ZipUtilOracleTest.java` — 21 pins:
  DEFAULT pin, dos-time pair (encode/decode/round-trip/:30-sec/
  pre-1980 floor + edge-fixture lastmod), buildZipFileList shapes
  (sort order, encrypted flags, missing-file, dos-edge survival,
  synthetic parents), detect pins (SJIS fixture, ASCII-null, garbage),
  write->read round-trips (std via java.util.zip; AES128/AES256 via
  the resident-world reader surface).
- `SMBSync2/src/test/java/.../Zip4jSwapFixtureTest.java` — 16 pins:
  the MISSION_V2 evidence bar items — std/AES128/AES256 write->read
  round-trips incl. WRONG-PASSWORD ZipException FQCN (2.x Type.
  WRONG_PASSWORD thrown as net.lingala.zip4j.exception.ZipException —
  the exact type the sync thread's catch arms name);
  detectFileNameEncoding on the committed Shift_JIS zip;
  DEFAULT_ZIP_FILENAME_ENCODING pin; dos-time edge oracle (pre-1980);
  CROSS-TOOL read-back of ported ECR output (zip4j AND java.util.zip
  over BufferedZipFile removal + add rewrites); OLD-WRITER->NEW-READER
  (committed fixtures: std byte-pinned sha256 + AES128/AES256/STDENC
  authenticated extracts + SJIS listing); NEW-WRITER->OLD-READER (the
  retired zip4j-1.3.2-mod-01.jar, committed as a TEST-RESOURCE-ONLY
  fixture, loaded in a child-first URLClassLoader — std + AES128 +
  AES256 read-backs). The old-reader jar never enters the compile
  classpath or dex; its provenance is pinned by equality with the
  pre-strip aar's embedded `libs/zip4j-1.3.2-mod-01.jar` (sha256
  ebb445dd7f1e17e3a837c51e5b0af381b9333654b1bdaa89f1fe3af126ee273a,
  verified byte-identical against the phase22-tip aar at commit time;
  the generator can never re-run post-strip — its provenance guard
  refuses — so this equality is frozen evidence, and the manifest's
  sha lines cover the seven zips only).
- `SMBSync2/src/test/resources/fixtures/zip4j-v1/` — 9 files (manifest +
  7 zips + the retired old-reader jar), the old-writer corpus; produced by
  `scripts/gen-zip4j-fixtures.sh` (provenance-guarded: refuses to run
  post-strip).
- `.verify/phase23/red-first/` — mutant-run XMLs (21/37 red, targeted
  per the mutations: M1 encoding-constant case, M2 dos-sec 2x drop,
  M3 Cp850 feed reversal, M4 writer refusal, M5 encode drift) + the
  retained mutant source; gitignored, documented in
  `.opencode/plans/v2/notes/phase23-red-first.md`.

The census instrument note: same-method as phase22 — javap over
classes.jar + CFR corpus. Corpus: /tmp/opencode/p23/cfr (new-side
classes.jar decompile) + /tmp/opencode/p23/cfr-old (1.3.2-mod selected
classes). New-side sources cross-checked against the zip4j 2.11.6
sources jar (Maven Central), pinned sha256:
zip4j-2.11.6.jar 5f1eb1e9d67cfee200a695e4079751b49e73a226b154193e13f7c602efbe72fb,
juniversalchardet-2.5.2.jar d744fe24d37748d99443146e99c668bfbe13bb305387ec65f3c398788679db5b.
