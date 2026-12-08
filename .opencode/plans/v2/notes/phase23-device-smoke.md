# Phase 23 device smoke — Stage G: zip engine swap (archive-sync on the new writer)

T1 (gate-driven, from `make verify` device row): install + launch + pidof
ALIVE on emulator-5554 (Android 15/API 35 image). The archive-sync smoke
below is the phase-specific behavioural gate for the swapped zip engine:
the app ran a REAL zip-creation sync end-to-end on the ported
ZipUtil/BufferedZipFile over Maven zip4j 2.11.6 + juniversalchardet 2.5.2
(aar embedded 1.3.2-mod-01 stripped, zero zip engines left in the aar).

Honest scope note (same posture as phase22): this session's model cannot
READ image attachments, so the visual pass is evidenced by RETAINED
SCREENSHOTS (.verify/spotcheck/p23-*.png) + uiautomator view-hierarchy
dumps (text-content assertions, retained in /tmp/opencode/p23smoke/) +
the pulled, byte-examined OUTPUT ARTIFACT. The zip bytes are the
machine-checkable channel here — stronger than pixels.

## Task creation (UI-driven, scripted taps + dumped assertions)

Task edited via the app's Edit Sync Task dialog (screenshot:
`.verify/spotcheck/p23-editor-filled.png` — name/folders/options filled):

- Name: `p23smoke-zip`
- Type: internal → internal archive sync, COPY direction
- Source: `/storage/emulated/0/p23src`
- Target: `/storage/emulated/0/p23smoke.zip`
- Encryption: AES-256, password `p23secret`

Source seeded via `adb push`: `alpha.txt`, `bravo.txt`, `charlie.bin`
(65,536 B / 64 KiB). Pre-run screenshot: task list showing `p23smoke-zip`
awaiting sync (`.verify/spotcheck/p23-before-sync.png`).

## Run result

Sync launched from the task row. The message list (dump retained:
/tmp/opencode/p23smoke/ui29.xml) shows:

    2026/12/08 02:15:06 - Succeeded

(an earlier exercise of the same task also rowed `01:52:38 - Succeeded`;
the retained output below is the final 02:15:06 run's artifact.) The task
list row for `p23smoke-zip` reflects the run. Zero FATAL exceptions in
logcat across the session (grep count 0).

## Output artifact + structural facts (pulled from device, examined on host)

`/storage/emulated/0/p23smoke.zip` pulled intact: **66,220 bytes**, 4
entries:

- `p23src/` — directory entry, STORED (not encrypted — dir-entry rule
  preserved through the port)
- `p23src/alpha.txt`, `p23src/bravo.txt`, `p23src/charlie.bin` —
  compression method **99 (AES)**, general-purpose flag **0x801**
  (encrypted + UTF-8 name bit), version-needed **51**, AES extra field
  **0x9901 with AES-256 key strength** — i.e. a genuine WinZip-AES
  payload written by the swapped 2.x engine, shaped exactly as the
  ported ZipUtil produces.

## Proof chain (the MISSION_V2 new-writer→old-reader bar, on a REAL payload)

Two INDEPENDENT readers, both byte-identical to the pushed originals:

1. **7z (host toolchain)**: `7z t` CRC-clean; `7z x` (password) extract
   `cmp`-identical to alpha/bravo/charlie as pushed. Extraction tree
   retained at /tmp/opencode/p23smoke/x7z/.
2. **The retired old reader**: the retired `zip4j-1.3.2-mod-01.jar`
   (the pre-swap engine, extracted from the aar before strip) loaded in
   a CHILD-FIRST URLClassLoader (probe source retained:
   /tmp/opencode/p23smoke/OldReaderProbe.java) read the same
   device-written AES-256 zip, authenticated against `p23secret`, and
   extracted byte-identical — **OLD-READER-OK**. This is the
   new-writer→old-reader direction on the REAL device payload,
   complementing the JVM-suite old-reader fixtures
   (Zip4jSwapFixtureTest): archives written by the new engine remain
   readable by the engine the fleet's old archives were written with.

(The two readers above ARE the evidence bar; a third ad-hoc host-side
script prober was discarded as unreliable and contributes nothing.)

Retained session artifacts (gitignored /tmp, in-repo copies below):
p23smoke-output.zip (66,220 B), OldReaderProbe.java, pushed originals +
reference extracts, x7z/ tree, 30+ view-hierarchy dumps. In-repo tracked
copies: the two p23-*.png screenshots; the oracle suites and committed
fixtures carry the JVM-side proof.

T3 honesty: physical SD/USB SAF storage + real external archive readers
(Windows Explorer, etc.) remain UNVERIFIED without hardware — labelled
rows, same as phase20/22.

Gate rows at commit time: ALL GREEN (verify full layer), device row
alive, **335 tests / 0 failures** (2 disclosed su-probe skips), release
SKIP row documented (no signing env vars, per phase08 protocol).
