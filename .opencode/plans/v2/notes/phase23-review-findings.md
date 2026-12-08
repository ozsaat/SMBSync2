# Phase 23 post-landing review — four-lens findings + fixes (independent fresh-eyes session)

Review scope: tip b74b83e7 (the ONE-commit Stage G swap) + retained evidence
(.verify/phase23/red-first/, spotcheck pngs, test XMLs). Prior review session
died mid-transcript on a bash auto-reject; its probes were re-derived
independently here (transcript treated as evidence, not authority).

## Findings (classified, all verified against artifacts before fixing)

| # | severity | finding | evidence |
|---|----------|---------|----------|
| F1 | should-fix (contract break on an app-unused-but-public path) | `BufferedZipFile` add-merge swept the `.addwrk` sidecar's OWN central directory + EOCD inline into the merged archive (4 CD sigs + 2 EOCDs in a 3-entry merge, probe dump @269/@325). The in-code comment claimed "the sidecar's trailing CD/EOCD is never copied" — false: 2.x `ZipOutputStream.close()` ALWAYS finalizes (zsrc ZipOutputStream.java:133-141), while the aar's 1.x sidecar carried no CD at all (`add_fos.flush(); add_fos.close()` — `finish()` never called; 1.x CipherOutputStream.close only closes the stream). Tolerant readers (zip4j, java.util.zip, 7z) scan backward from EOF and forgave the junk; strict/streaming readers and byte-shape parity did not. | ProbeLayout dump of a merged 3-entry zip; CFR decompiles of both engines |
| F2 | **blocking** | `close()` rebased ONLY the classic EOCD's CD-offset (`setOffsetOfStartOfCentralDirectory(primary_output_pos)`); 2.x `HeaderWriter.getOffsetOfCentralDirectory` PREFERS the zip64 EOCD record's offset when `isZip64Format()` (zsrc HeaderWriter.java:660-668) and `finalizeZipFileWithoutValidations` (unlike 1.x's finalize and unlike 2.x's `finalizeZipFile`) never calls `processHeaderData` to rewrite it. A removal on a zip64-format primary (>65535-entry or >4 GiB archive) therefore wrote its zip64 EOCD + locator with the PRE-merge CD position — the JDK reader follows the chain and dies with `invalid CEN header (bad signature)`. Census pin-2's "2.x getOffsetOfCentralDirectory reads exactly that field → semantics keep" held only for classic archives. BufferedZipFile removal is the app's archive-sync DELETE path. | red-first XML (.verify/phase23-review/red-first/): JDK ZipException on a 65544-entry fixture through ctor+removeItem(ArrayList)+close |
| F3 | should-fix (user-visible drift) | Entry timestamps: the aar's 1.x `CipherOutputStream` stamped every entry with the SOURCE FILE's mtime (CipherOutputStream.java:315 `Zip4jUtil.getLastModifiedFileTime(sourceFile, …)`); the port left `ZipParameters.lastModifiedFileTime` unset, and 2.x's `cloneAndPrepareZipParameters` stamps NOW for unset values (zsrc ZipOutputStream.java:260-262). Affected the `ZipUtil.createEncZipFile` family (log-share + settings-export zips). The sync-task `addFile` path was NOT affected (2.x `AbstractAddFileToZipTask:212` stamps `fileToAdd.lastModified()` itself — verified). | both engines' sources; red-first mtime pin RED (NOW vs 2020-01-01) |
| F4 | should-fix (cosmetic) | `scripts/repackage-utilities-aar.sh:162` formatting jam (`…jarlist.cache");        List<String> written…` one line) introduced by b74b83e7 (pickaxe-confirmed by the prior session). Same-commit cleanup. | git log -S on the jam literal |

Notes (no action): gen-fixture script's no-op `if A else A` expression at
gen-zip4j-fixtures.sh:90 — frozen evidentiary generator, cleaning it would
change a provenance-bearing script for zero behaviour; left as-is.
Atomicity re-verified clean: zero 1.x imports/types under src/ outside
reflective test strings and comments. Fingerprints/aar-bit-identity,
deps-allowlist disclosure, red-first 21/37 counts, fixture manifest shas
(7/7), old-reader jar provenance (ebb445dd…), smoke-note vs retained
artifacts — all re-checked GREEN this session.

## Fixes (this session, branch phase23-zip4j)

- F1: last-added-entry copy bound switched from `addwrk.length()` to the
  sidecar model's `EndOfCentralDirectoryRecord.getOffsetOfStartOfCentralDirectory()`
  — the exact entry-bytes boundary 2.x's ZOS.close() records before writing
  the sidecar CD. Merge arithmetic otherwise untouched (lockstep
  sidecar/output offset derivation preserved).
- F2: `close()` now also rebases
  `Zip64EndOfCentralDirectoryRecord.setOffsetStartCentralDirectoryWRTStartDiskNumber(primary_output_pos)`
  for zip64-format primaries, mirroring the port's own zip64-branch shape.
- F3: `createEncZipFile` stamps `zp.setLastModifiedFileTime(file.lastModified())`
  before `putNextEntry` (per-entry, matching the 1.x per-entry derivation).
- F4: script formatting jam split back into two lines.

## Red-first oracle set (NEW, committed)

`SMBSync2/src/test/java/com/sentaroh/android/Utilities/Zip4jMergeStructureTest.java`
— 3 structural pins the swap-fixture suite could not see because every
reader it uses forgives junk-before-the-CD:

1. `addMergeDoesNotEmbedSidecarCentralDirectory` — signature census over
   the merged bytes: exactly one CD per entry, exactly one EOCD.
2. `removalOnZip64PrimaryKeepsUsableStructuralOffsets` — 65544-entry
   zip64 fixture through the app's exact removal surface
   (ctor+removeItem(ArrayList)+close), then JDK read-back of all
   survivors (fails with `invalid CEN header` pre-fix).
3. `writtenEntriesCarrySourceFileMtime` — entry time == source mtime.

Red-first evidence: all 3 RED against the landed port (retained at
`.verify/phase23-review/red-first/`, gitignored like the phase23 set);
3/3 GREEN after the fixes; full suite 338/338 (2 disclosed su-probe skips);
`make verify` ALL GREEN re-run post-fix (device row: fresh APK install +
launch alive on emulator-5554).

## Census correction (pin-2, phase23-census.md)

The census pin-2 claim "2.x `getOffsetOfCentralDirectory` reads exactly
that field → semantics keep" is TRUE only for non-zip64 models. 2.x prefers
the zip64 EOCD record's offset when `isZip64Format()`, and
`finalizeZipFileWithoutValidations` does not rewrite it (no
`processHeaderData`), so the port owed the zip64 record a rebase it did not
make — fixed here. The 1.x engine never had the divergence (1.x finalize
read the classic `EndCentralDirRecord` field only).
