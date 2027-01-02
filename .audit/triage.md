# .audit/triage.md — scanner findings triage

Audit run: 2026-11-29, `make audit` on branch phase01-hygiene.
Doctrine: every finding is triaged as **fixed / accepted-with-rationale /
config-tuned**; missing scanners are coverage gaps, never a clean bill.
Raw evidence (gitleaks-report.json, osv-*.log) stays untracked; THIS file
is the durable record and feeds roadmap Phase 2's dependency decisions.

## Scanner coverage

| Scanner          | State                                    | Consequence |
| ---------------- | ---------------------------------------- | ----------- |
| gitleaks 8.24.3   | ran (working tree scan; each run logs its own commit count, e.g. 1170 on 2026-11-29 evening — `git rev-list --all --count` = 1283 incl. refs/tags) | 1 finding → triaged below |
| osv-scanner       | NOT INSTALLED                           | gap; compensated by direct OSV API queries (api.osv.dev) per library — results recorded below; scripted re-check when installed |
| dependency-check  | NOT INSTALLED                           | gap; jar-level CVE mapping below uses OSV data instead |

Keystore/signing sweep (hard-stop check): `git log --all --diff-filter=A --
"*.jks" "*.keystore"` → empty; `git ls-files` → no keystore tracked; nothing
to rotate. Full-history gitleaks run agrees (single FP, below).

## Gitleaks finding GL-1 — KeyStoreUtil.java:33

- RuleID `generic-api-key`, commit 21dcc7e4: matched the JCA
  cipher-transformation constant assigned to
  `CIPHER_TRANSFORMATION_BELOW_API27` (an RSA padding-mode identifier —
  deliberately not quoted here so this record itself stays
  scan-clean).
- **Triage: accepted (false positive), with rationale.** The flagged
  "secret" is a standard JCA cipher-transformation constant string, not a
  credential. The file genuinely generates credentials (random passwords
  encrypted via AndroidKeyStore RSA — see generateRandomPassword callers)
  but embeds none.
- Disposition: when audit graduates to a Phase-4 gate, wire gitleaks with
  `--config scripts/gitleaks.toml` carrying an explicit fingerprint
  allowlist entry for this one finding (never a blanket rule-disable).

## Binary-wall CVE sweep (OSV API, queried 2026-11-29)

| Library (in libs/) | OSV result vs pinned version | Applicability to SMBSync2 | Triage |
| ----------------- | --------------------------- | ------------------------- | ------ |
| bcprov-jdk15on 1.58 | 8 vulns: CVE-2018-1000613 (XMSS/MT deserialization), CVE-2018-1000180 (RSA keygen), CVE-2020-15522 (ECDSA timing), CVE-2020-26939 (ECDSA error oracle), CVE-2023-33201 (LDAP/X.500 DN injection), CVE-2023-33202 (ASN.1 DoS), CVE-2024-29857 (cert parsing CPU DoS), CVE-2024-30171 (Marvin RSA timing) | App code NEVER imports bouncycastle. Sole consumer = the four jcifs-ng forks, and only their ASN.1/SPNEGO/PAC parsing classes (NegTokenInit/Targ, KerberosToken, ASN1Util, Smb2SigningDigest…). Reachable surface = parsing SMB-server-influenced tokens. The ECDSA/RSA-keygen/Marvin CVEs are not on this path; the ASN.1/DN-injection family plausibly is (malicious SMB server on the LAN) | accepted-with-rationale: LAN-scoped attacker, auth usually required, no RCE path identified; replacement scheduled (Phase 2: bcprov-jdk18on ≥ 1.85 — verified 1.85/1.87 OSV-clean; latest 1.87. NOT 1.80: it is itself in-range for 5 advisories incl. CVE-2026-13506 lazy-ASN.1 nesting DoS, the same family this row retires) |
| metadata-extractor 2.11.0 | 2 vulns: CVE-2022-24613 (uncontrolled recursion/exceptions in MP4 parsing), CVE-2022-24614 (unbounded allocation) | HIGH applicability: SyncThreadArchiveFile.java:2590 runs `ImageMetadataReader.readMetadata(fis)` on synced/remote files — attacker-controlled content on the share → crash/DoS in the sync thread | accepted-with-rationale: crash-only, no RCE identified; upgrade to 2.19.0 in Phase 2 |
| zip4j 1.3.2 (nested inside Utilities-1.0.19.aar/libs/, NOT in top-level libs/) | 3 vulns: CVE-2018-1002202 (path traversal in extraction), CVE-2022-24615 (uncaught exception DoS), CVE-2023-22899 (origin validation) | MEDIUM-HIGH: used by Utilities' BufferedZipFile2 (archive sync feature) — archive extraction over synced content; path traversal is the significant one (extraction writes could escape target dir — unprovable without Utilities source). NOTE: nested jar is `zip4j-1.3.2-mod-01.jar`, a patched suffix build — CVE mapping assumes the mod did not touch affected paths (unverifiable, no source) | accepted-with-rationale — and the strongest argument for sourcing/reimplementing Utilities aar (Phase 2 decision). Cannot patch in place: no source, unpublished artifact |
| jcifs-ng 2.1.0/2.1.1/2.1.3/2.1.4 (re-rooted forks) | 0 CVEs mapped by OSV for eu.agno3.jcifs:jcifs-ng 2.1.4 | Protocol-era weaknesses (NTLMv1 tolerance etc.) are not CVE-mapped; risk profile = unmaintained code, not mapped CVEs | accepted-with-rationale: consolidation to ONE library is Phase 2 (see recommendation) |
| jcifs 1.3.17 (patched, SMB1-only) | 0 CVEs mapped (pre-CVE-era artifact) | SMB1-only stack; SMB1 is deprecated/insecure by design (relay/downgrade family) | accepted-with-rationale: kept solely for ancient-NAS compat; candidate for retirement in Phase 2 if the modern stack covers SMB1 servers (successor jcifs lineage retains SMB1 client support) |
| MarkDownJ 0.4 | 0 vulns | renders bundled help MD (our own assets) only | frozen-OK |
| juniversalchardet 1.0.3 (inside aar) | 0 vulns | charset detection of filenames | frozen-OK |
| WrapperForSlf4j 1.0.2 | n/a (not a registry artifact) | 4-class stub REPLACING org.slf4j (Logger/LoggerFactory/LoggerOption/LoggerWriter) → routes slf4j logging to Android logcat; no real-slf4j CVE applies | frozen-OK; TRIPWIRE: it owns the org.slf4j namespace on the classpath — any future dependency pulling real slf4j-api collides (duplicate classes). Must be resolved alongside the SMB-library replacement (jcifs forks declare slf4j-api) |
| Utilities-1.0.19.aar | see zip4j above | trusted-source-only black box; bundles 4 nested jars; support-era binary keeping jetifier on in Phase 2's AndroidX step (executed: phase03-androidx) | accepted-with-rationale; source-or-reimplement decision recorded for Phase 2 |

## Obsolescence grading → Phase-2 (Step 6) replacement recommendation

- **jcifs constellation (5 jars + JcifsFile facade): REPLACE, with
  recommendation: `org.codelibs:jcifs` 2.1.39** (a maintained
  same-lineage release; repo1 latest is 3.0.4, 2.1.40 also exists —
  version source of truth is repo1 maven-metadata.xml, the
  search.maven.org index lags). Evidence:
  - codelibs/jcifs is the maintained continuation of the SAME jcifs-ng
    lineage/API (jcifs.config.*, CIFSContext, SmbFile surface; verified:
    all 472 classes of our newest fork jcifsng214/ are present in
    codelibs 2.1.39 with identical subpackage structure — a strict
    superset, 725 classes) → smallest-delta port: the four re-rooted
    forks + SMB1-era jcifs 1.3.17 all retire, and SMB1 client support is
    RETAINED by the lineage (a full jcifs.smb1.* tree ships in 2.1.39),
    covering the 1.3.17 compat argument.
  - Alternative considered: `com.hierynomus:smbj` 0.14.0 (0.15.0 is
    repo1-latest) — active, clean SMB2/3-only design — rejected as
    primary: different API model (session/tree/disk-share objects, no
    SmbFile file-API) → full facade rewrite across 6 app files + higher
    wire-regression risk, and it drops SMB1 outright.
  - PRECONDITION/risk: the JcifsFile facade itself ships ONLY as the
    sourceless binary `libs/JcifsFile-1.0.9.jar` (com.sentaroh.jcifs.*
    — 3 classes, no sources artifact known; app code never imports
    jcifsng* directly, all multiplexing lives inside the opaque jar).
    Acquiring/rebuilding the facade is a Step-6 precondition and port-
    effort risk — same provenance treatment as the Utilities aar.
  - Either way: SMB wire behaviour CANNOT be verified by build/unit
    gates — on-device verification against a real share is REQUIRED
    before trusting the swap.
- **bcprov-jdk15on 1.58 → org.bouncycastle:bcprov-jdk18on ≥ 1.85**
  (jdk18on flavor is required on the JDK8+ Android runtime; verified
  OSV-clean at 1.85 and 1.87 (repo1 latest); drops the reachable
  ASN.1/DN-injection CVE family. Targeting ≥1.85 is mandatory — 1.80
  still carries 5 advisories incl. the ASN.1 nesting DoS).
- **metadata-extractor 2.11.0 → 2.19.0+** (2.19.0 verified to close
  CVE-2022-24613/-24614; repo1 latest is 2.22.0 — either closes the
  exposure on synced-file parsing).
- **Utilities aar**: no registry source; keep pinned + jetified until a
  source-or-reimplement decision; the zip4j CVEs make reimplementing
  just the archive path attractive if Phase 2 effort allows.
- slf4j namespace: with the jcifs swap, the org.slf4j stub either stays
  (codelibs declares slf4j-api — resolve to the stub or replace the
  stub with slf4j-android) — decide in the same Phase-2 step, the
  duplicate-class risk must not survive it.

## Coverage gaps carried forward

0. **Closed in phase71.** Phase27 narrowed the upstream roots. After
   phase51 retired outbound sharing, the consumer inventory found no
   remaining use. Phase71 removed the provider, paths and authority
   wiring. The merged debug and release manifests retain only private
   AndroidX Startup without URI grants.

   **Original observation**

   Manifest FileProvider (res/xml/file_provider_paths.xml) grants
   external-path "." and root-path /storage/ — the whole external-storage
   tree is grantable per-URI. Pre-existing upstream posture; gated by
   exported=false + explicit grant intent semantics. Revisit when the
   storage-era rework (roadmap Phase 3, targetSdk 30) touches the local
   side of sync pairs.
1. osv-scanner + dependency-check: install and re-run before Phase 2's
   dependency work — this file's OSV-API results are the interim basis.
2. Utilities-1.0.19.aar nested libs are OUTSIDE the libs fingerprint
   gate's top-level scope (gate pins libs/* only; the aar's libs/ ride
   along unhashed). Fingerprints of the aar as a whole DO pin it
   (4038fe19…), so drift is caught at aar granularity — noted as a
   known blind spot at finer granularity.
3. gitleaks FP allowlist wiring deferred to Phase 4 gate graduation.

## Phase 6 (phase06-libs) execution record — 2026-11-30

The binary wall came down per the recommendation above. What shipped:

1. **jcifs constellation → org.codelibs:jcifs 2.1.39 (single jar).**
   The four re-rooted jcifs-ng forks (2.1.0/2.1.1/2.1.3/2.1.4) and the
   patched SMB1-era jcifs 1.3.17 all retired. Wire-behaviour preservation
   evidence (recovered from the JcifsFile-1.0.9 jar's bytecode, the only
   authoritative source):
   - Per-level dialect pins, byte-for-byte from the old binary: SMB1 →
     min/max = SMB1; SMB201 and SMB211 → SMB210; SMB212 → SMB202/SMB300;
     SMB214 → SMB202/SMB311. `jcifs.smb.client.ipcSigningEnforced` set
     on every constructor that takes it. codelibs 2.1.39 retains
     DialectVersion.SMB1 + the full jcifs.smb1.* tree, so the SMB1
     compat argument survives consolidation.
   - One behavioural delta is inherent to the consolidation and ACCEPTED:
     dialect choice is now ONE negotiated dialect per task, where the old
     binary could theoretically fall back across re-rooted fork chains.
     The app's level pinning (users pick a level per task) always
     collapsed to one fork anyway, so observed behaviour is preserved
     for every level except hypothetical cross-fork fallbacks the UI
     never offered.
2. **JcifsFile-1.0.9 facade → clean-room SOURCE.** The precondition risk
   materialised: no source artifact exists, so the facade was rebuilt as
   plain Java in `SMBSync2/src/main/java/com/sentaroh/jcifs/` (public
   surface verified identical via javap diff of the old binary; the
   per-fork SmbFile multiplexing collapses to one SmbFile handle behind
    the same method set; `analyzeNtStatusCode` message format recovered
    exactly from bytecode — it renders user-facing logon-error text). The JcifsFile-1.0.9.jar and WrapperForSlf4j-1.0.2.jar
    binaries are deleted from libs/; the facade is now reviewable source
    code, which is a security-posture improvement over the old opaque jar.
    Surface caveat (docs-reviewer finding): the per-level getters
    (getSmb1Auth/getSmb201Auth/.../getSmb1File/.../getSmb212File) were
    NOT ported — only getSmb214Auth/getSmb214File survive. Zero callers
    existed in app or aar bytecode (grep-verified); the record originally
    said "surface identical", which was an overclaim. Consumer-relevant
    surface is identical.
    Inherited quirks preserved deliberately: `close()` is a no-op for
    SMB1 level (historical parity), ctor no longer declares SmbException
    (codelibs signature — errors surface at first use), `renameTo` null
    target raises `JcifsException("Null SMB file specified.")` — the
    old binary's per-level messages ("Null SMB1 file specified." etc.)
    were collapsed to one string (accepted delta; not user-visible:
    the string never reaches UI text, only debug logs).
 3. **slf4j tripwire — CLOSED by relocation, after the initial
    resolution was REFUTED by the four-agent review.** History, kept
    honest: the first pass deleted the top-level
    libs/WrapperForSlf4j-1.0.2.jar and recorded the duplicate-class
    risk as retired. That claim was FALSE — the Utilities-1.0.19.aar
    EMBEDS its own copy of the stub (aar libs/WrapperForSlf4j-1.0.2.jar),
    AGP dexes aar-nested libs onto the classpath, and multidex order made
    the aar's class-shaped `org.slf4j.Logger` shadow the in-repo
    interface: a shipped, launch-path IncompatibleClassChangeError
    (773 invoke-interface sites in the APK, 99% on the jcifs + app
    logging path; the aar's own 34 sites were invokevirtual compiled
    against the stub class — no resolution order can satisfy both
    sides). Build/lint/duplicate-class gates are structurally blind to
    aar-nested jars; the finding came from dexdump of the built APK.
    THE FIX (reviewer-guided, now in place):
    a. `scripts/repackage-utilities-aar.sh` repacks the pristine aar →
       `libs/Utilities-1.0.19-noslf4j.aar`: embedded stub dropped,
       classes.jar's 23 slf4j-referencing classes ASM-relinked
       (asm-commons Remapper) from org/slf4j to
       com/sentaroh/android/Utilities/Slf4jCompat, plus 4 dead cruft
       entries dropped (WrapperForSlf4j-1.0.1.jar, bin/* Eclipse
       remnants that previously leaked into the APK root as raw
       resources). All other entries byte-identical.
    b. The compat classes are IN-REPO SOURCE (clean-room port of the
       stub's bytecode-recovered semantics — same '[Info ]'-style tags,
       same convDateTime format, same LoggerOption statics) at
       SMBSync2/src/main/java/com/sentaroh/android/Utilities/Slf4jCompat/.
       They share org.slf4j.LoggerOption/LoggerWriter with the in-repo
       interface impl, so the app's single setWriter/setLogOption knob
       gates aar log lines exactly as before.
    c. Dex-level verification of the FIXED apk: org/slf4j defined in
       exactly ONE dex (classes6: Logger interface, LoggerFactory,
       LoggerOption, LoggerWriter, Slf4jLoggerImpl); Slf4jCompat in
       classes8; zero invoke-virtual against Lorg/slf4j/Logger;
       zero org/slf4j definitions or references in the aar's dex.
       Tooling note: the compat Logger keeps the stub's
       <init>(Class, LoggerOption) signature so the aar's pre-compiled
       invokespecial resolves unmodified.
    Tripwire status after the fix: the in-repo package is the ONLY
    org.slf4j on the classpath (aar carries none; jcifs is jarred
    bytecode linking against the interface; no pom resolution in the
    files() scheme). The lesson recorded for future steps: an aar's
    NESTED libs/*.jar are real classpath contributors — every dex
    contributor must be scanned for namespace ownership, not only the
    newly-added dependency. The fingerprint gate pins BOTH aars
    (pristine for provenance, noslf4j as the shipped artifact).
 4. **bcprov-jdk15on 1.58 → bcprov-jdk18on 1.87 _strip variant.**
    RETIRES the accepted-with-rationale row above's CVE family (8 CVEs
    incl. the reachable ASN.1/DN-injection class). Provenance of the
    strip: upstream jar downloaded from repo1.maven.org, sha256
    `12d2d3dd82a9ec15e92ec7c7943ee64f6097c6dc12c07e984f1693b77565b9aa`;
    shipped jar is that jar minus 235 `META-INF/versions/**` entries
    (the multi-release overlays, class majors 53–69), all 5764 retained
    classes byte-identical (verified by re-extract comparison), shipped
    sha256
    `8ad3d6c95a4bf6d98c02252ecf0b7cd4c72ceb92e5f23b77ac56cf612ca2da60`.
    Why stripping is correct, not a workaround: Android never loads
    MRJAR overlays (no versioned-directory support in ART), and D8
    drops versioned classes above minSdk 21, so the overlays were dead
    bytes in every APK ever shipped; jetifier (still required for the
    support-era Utilities aar, mandated for phase03/phase06) crashes on
    them ("Unsupported class file major version 67", the released-jar
    vs bytecode-support mismatch AGP documents in issuetracker
    184622491). AGP's `android.jetifier.ignorelist` matches Maven
    coordinates only — it cannot exempt a files()-pinned jar — so
    shipping only the strip variant was the correct clean route.
    Exact rebuild recipe (bit-for-bit, build-reviewer-verified — this
    exact incantation reproduces 8ad3d6c9…; variations of it do NOT):
    ```python
    import zipfile
    zin = zipfile.ZipFile('bcprov-jdk18on-1.87.jar')   # upstream sha 12d2d3dd…
    with zipfile.ZipFile('bcprov-jdk18on-1.87_strip.jar', 'w') as zout:
        for item in zin.infolist():
            if item.filename.startswith('META-INF/versions/'):
                continue                                # 235 entries dropped
            zout.writestr(item, zin.read(item.filename)) # passthrough ZipInfo:
                                                          # original order, dates,
                                                          # attrs, deflate level
    ```
    (The load-bearing detail is `writestr(item, …)` — passthrough of the
    ORIGINAL ZipInfo objects; recreating ZipInfos from scratch yields a
    different sha256 for the same class content.) The strip jar retains
    the upstream MANIFEST `Multi-Release: true` header and BC's stale
    signature files (.SF/.RSA over the reduced entry set) — inert on
    Android (ART ignores inner-jar signatures; APK signing governs) and
    deliberate: preserving them keeps the byte diff to upstream strictly
    entry-set-only.
 5. **metadata-extractor 2.11.0 → 2.19.0** — closes CVE-2022-24613/-24614
    (the archive/image metadata parse of synced, attacker-influenced
    files in SyncThreadArchiveFile).
 6. **Utilities-1.0.19.aar: repacked (noslf4j variant ships), jetifier
    stays ON.** The pristine aar stays in libs/ as the regeneration
    source. The shipped `Utilities-1.0.19-noslf4j.aar`'s 221 classes
    (21 of them
    bytecode-referencing android/support) keep needing the jetifier
    transform; its zip4j CVE row stays an accepted-with-rationale item
    until the source-or-reimplement decision (now a smaller seam: the
    SMB facade is source, the archive path remains the last opaque
    binary).

### Phase 6 reviewer findings resolved beyond the blockers

- **SMBv1 "(SMBv1)" settings no-op — INHERITED UPSTREAM BEHAVIOUR,
  bytecode-proven, recorded (docs-reviewer; verified in fix pass).**
  The claim that phase06 severed the plumbing is wrong in the other
  direction: the settings were ALREADY no-ops for SMB1 sessions before
  this step. Proof chain: the app writes the settings as System
  properties (GlobalParameters:837-843); old jcifs-1.3.17's
  `Config.getProperty` reads ONLY `Config.prp`, which static-init
  fills from an optional `jcifs.properties` FILE (never System
  properties) — so SMB1 sessions under the old backend ignored the
  settings too. The SMB1-level JcifsAuth call sites (SyncThread:584/597,
  ReadSmbFilelist, SyncTaskUtil) are UPSTREAM code paths passing no
  properties bag in BOTH worlds. The settings' settings-screen strings
  and the restart prompt therefore over-promise upstream, not a
  phase06 regression. `disablePlainTextPasswords`: codelibs'
  PropertyConfiguration defaults it to `true` where old jcifs-1.3.17
  defaulted `false` — for SMB1 sessions only, and since the setting
  never reached the old backend either, the ONLY effective-default
  change is old-default-false → new-default-true, a security-positive
  shift for SMB1 plaintext-auth scenarios. Recorded as
  accepted-with-rationale; revisit with the storage-era/settings
  rework (roadmap Phase 3) if user complaints surface. responseTimeout
  remains plumbed for SMB2+ levels via SyncThread's prop_new (586/600)
  as upstream wrote it.
- **JA/RU help assets name the deleted fork jars** (line ~11-14 of
  SMBSync2_Help_JA/RU_folder_smb.md: jcifs-ng-2.1.0/2.1.1/"2.1.2"/2.1.4
  — the 2.1.2 citation never existed even upstream). CONSCIOUSLY
  DEFERRED to a help-assets pass: md files are GENERATED from xlsm
  (see assets/!!!Do not edit md file.txt) — hand-editing creates
  translation drift against the generator; the correct fix is in the
  source spreadsheet, and help accuracy here is cosmetic (protocol
  labels, not jar names, drive user choices). Deferral recorded here,
  not silent.
- Changelog assets (SMBSync2_Change_*) untouched per fork convention
  (release-time logs) — the backend consolidation gets a changelog
  entry at the next release cut.

### Phase 6 residual risks (blocking for any SMB-behaviour trust)

- **On-device verification against a real SMB share is REQUIRED and
  NOT DONE** — build/lint/unit gates are blind to SMB wire regressions
  (the prompt's flag; consciously unpaid here: no device attached this
  session). Until a smoke test against a real share (or containerised
  Samba) passes, treat this swap as build-verified only. The
  device-gate FAIL/UNVERIFIED in this step's verify output is the
  honest marker.
- jcifs-2.1.39.pom declares transitive deps the flat-file scheme
  doesn't resolve (bouncycastle, slf4j, org.codelibs:separator?) — none
  pull binaries into the APK beyond what libs/ pins manually; note the
  pom never sees classpath resolution in a files() scheme.
- The in-repo org.slf4j package compiles the app's logging driving
  (setWriter etc.); any future real-slf4j binding dependency re-opens
  the namespace question. CAVEAT (build-reviewer): the legacy
  setWriter/setAppendTime/setLogOption methods sit ON the org.slf4j
  Logger INTERFACE (app code calls them on Logger-typed fields), so
  swapping in a stock slf4j-api would break compilation — a future
  real-slf4j migration must move the app's driving to the impl-side
  wrapper first. That migration is NOT planned for any current roadmap
  phase; the in-repo interface is the deliberate single provider.
- Phase 6 dropped the JcifsFile surface to getSmb214Auth()/getSmb214File()
  plus the isSmbXXXFile() predicates; the aar's 21 calls resolve against
  the compat port (verified at dex level). The per-level SmbFile getters
  the old binary carried were uncalled everywhere and are NOT coming back.

## Phase 8 (phase08-signing) execution record — 2026-12-02

### Release-signing decision (env-var-driven, UNSIGNED-when-absent)

- `SMBSync2/build.gradle` gains a `signingConfigs.release` driven ONLY by
  the four env vars SMBSYNC2_KEYSTORE / SMBSYNC2_KEYSTORE_PASSWORD /
  SMBSYNC2_KEY_ALIAS / SMBSYNC2_KEY_PASSWORD. ANY missing (or blank
  keystore path/alias) ⇒ release builds carry NO signing config ⇒
  `assembleRelease` yields an UNSIGNED apk. There is deliberately NO
  debug-cert fallback: the motivation for this step was Play Protect
  blocking debug-cert installs, and an accidental debug-signed release
  would brick update-in-place for every existing user.
- v1+v2+v3 signing explicitly enabled (not left to AGP heuristics):
  minSdk 21 means API 21-23 devices install ONLY via v1 JAR signing;
  AGP retains it while minSdk < 24 — the verify release layer asserts it
  stays that way.
- `.gitignore` now blocks *.jks/*.keystore/*.pk8/*.pem/*.key/*.p12/*.pfx/
  *.bks (the PKCS12 spellings matter: keytool defaults to that store type
  on JDK 9+); doctor.sh blocks (BLOCKER row) on any tracked file matching
  those extensions, and — because doctor is advisory-only by design —
  verify.sh's libs gate FAILS the battery outright on tracked signing
  material (a committed key is an irreversible git-history event). The
  history add-sweep was RE-RUN in phase08 with the widened eight-extension
  pattern — clean: no signing material in any commit, ever.
- Fixture disambiguation (recorded for phases 17/26): the crypto-oracle
  phases will want *.pem/*.key test fixtures in-repo; the ignore+gate
  trap above is deliberate — such an addition needs a conscious negation
  entry here and in .gitignore in the SAME commit, never a silent
  pattern loosening.

### Keystore-generation guidance (recorded per plan; losability)

- Generate OFFLINE-ish and store OUTSIDE the repo:
  `keytool -genkeypair -v -keystore <path>.jks -alias smbsync2 -keyalg RSA
  -keysize 2048 -validity 9125 -storepass:file <sp-file> -keypass:file
  <kp-file> -dname "CN=..."` (validity ≥ 9125 days ≈ 25 years, RSA ≥ 2048).
  Prefer `:file` password args or an interactive prompt over inline
  `-storepass <pw>` (inline puts the secret in shell history and `ps`);
  `chmod 600` the keystore file. NOTE: with the JDK 17 keytool default
  (PKCS12) a distinct key password is IGNORED — the key is stored under
  the STORE password; use the store password as SMBSYNC2_KEY_PASSWORD.
  Point SMBSYNC2_KEYSTORE at the file and export the other three vars
  before `make verify`. The verify release layer additionally REFUSES a
  keystore path that resolves inside the repo.
- **Losing this key bricks update-in-place PERMANENTLY** (no Play key
  rotation exists for personal-sideload lineage; users must uninstall
  + reinstall, losing credential stores tied to the key — Android
  KeyStore-backed material is unrecoverable across key changes). Keep
  at least TWO offline backups (different physical media), never in
  cloud-synced folders, never in this repo. Passwords themselves belong
  in a password manager.
- The four env vars are SECRET-BEARING: never echo their values into
  build logs, .verify/ output, or commit messages. verify.sh logs the
  apksigner DNs/cert digests (public artifacts of the APK), never env
  values; assembleRelease gradle output goes to .verify/release-build.log
  unchecked for accidental secret echo — reviewed: AGP does not print
  store/key passwords, and no script reads the env values beyond the
  gradle process itself.
- Manual `./gradlew assembleRelease` + the gradle daemon: gradle.properties
  enables the daemon; a long-lived daemon process predating an env export
  will NOT see the new signing env vars and will silently produce an
  UNSIGNED artifact. The verify gate is insulated (--no-daemon); for
  manual signing runs, run `./gradlew --stop` first or use --no-daemon.

### The aapt2-badging pin (anti-ride-along gate)

- verify.sh build gate now asserts, via `aapt2 dump badging` on the
  BUILT apk, targetSdk=29 and minSdk=21 exactly. These two constants
  are the phase08 pins, deliberately re-pinned ONLY inside phases 27/28/
  29 (the SDK ladder) and NOWHERE ELSE. Any step that bumps SDK levels
  as a passenger fails the build gate — that failure is the gate
  working, not noise.
- aapt2 is resolved from the NEWEST installed build-tools dir and its
  provenance is logged in .verify/badging.txt. The badging key spelling
  varies by build-tools vintage (≤34 prints `sdkVersion:'21'`, ≥35
  prints `minSdkVersion:'21'`) — the gate accepts BOTH spellings and
  fails closed on an unparseable line (empty value ⇒ FAIL, never a
  false pass).
- Changelog deferral (S5): the release-signing change is intentionally
  NOT in SMBSync2_Change_*.md — signing alters the artifact lineage,
  not the app's user-visible behaviour, and the changelog moves at
  release cuts (phase06 convention). The 3.0.0 cut (phase27) records
  two things: the fork-signed lineage (first signed release), and a
  warning that users coming from a DIFFERENT signature lineage must
  uninstall+reinstall (update-in-place only survives within one lineage).


## Phase 9 (phase09-strings) execution record — 2026-12-03

### The S0 strings gate (scripts/strings-gate.sh)

- Enforces, across EN + 5 translated locales: (a) name-set parity
  (missing AND extra names fail — EN is the name canon), (b) per-string
  placeholder-multiset parity (%n$X normalised to positional index; %%
  skipped; %s vs %d type letters compared), (c) every .md/.png-shaped
  value resolves in assets/, (d) the orphan allowlist ratchet
  (scripts/strings-orphan-allowlist.txt — new orphan fails, name leaving
  the set must be removed, same commit both ways).
- PARSER LESSON (reviewer-found, fixed pre-commit): the first draft
  parsed with a text regex whose closer `</(?:string|array)>` never
  matched the corpus's `</string-array >` (trailing space) — each array
  lazily swallowed the NEXT array + a sibling <string>, leaving 22
  settings names/locale invisible to every check and misattributing
  drift diagnostics. ElementTree replaced the regex; the visible name
  count went 986→1008 and red-first re-proved on the previously-blind
  zone (settings_log_level_summary placeholder mutation now FAILs with
  the correct name). ET also removes the quadratic-scan ReDoS the
  reviewer measured (~69s per crafted 200KB value).
- Wiring: verify.sh gate order is format·lint·libs·strings·build·test·
  device·release; strings runs in static AND full layers; smart-layer
  detection maps res edits to full via the `SMBSync2/src/main` prefix.
  Integrated mode writes .verify/strings-gate.log (first draft had a
  `'0'`-is-truthy bug that never wrote the report file — fixed by
  passing int). doctor.sh now BLOCKs on missing python3 (the gate and
  the release-layer metadata locator depend on it; CI runners ship it).

### Live bug fixes (all 5 classes, same commit set)

1. About→Change pointer in fr/ru/zh targeted nonexistent
   SMBSync2_Change_{FR,RU,ZH}.md (empty About tab) — repointed to
   SMBSync2_Change_EN.md, matching IT's shipped pattern. RATIONALE
   (MISSION_V2 mandates recording it): only EN/JA changelogs exist;
   English text beats a blank tab; localised changelogs are a
   release-cut backlog item (S5), not a repair.
2. fr SD/USB screenshot pointers at nonexistent *_FR.png — repointed to
   the _EN.png assets (IT/RU/ZH pattern; JA keeps _JA). EN-mandatory
   regeneration is owed at the targetSdk-30 step (S4).
3. msgs_mirror_confirm_archive_date_time_from_file_confirm: EN had
   LOST both %s (ActivityMain.java:5453 formats date_time + file path —
   extra args were silently dropped, so EN/fr/it/ru/zh users saw no
   date/filename). JA was the only correct locale; the fix brought the
   other 5 in line with JA + the call site, with per-locale grammar
   (Fichier=/Файл=/文件=/File=). Sweep of the remaining drift: 3 JA
   filter strings gained their missing %s (call sites format 1 arg:
   SyncTaskUtil.java:3218/3227/3541/3780/3790/3932, SyncTaskEditor.java
   :5767); msgs_schedule_sync_enabled_schedule_invalid_schedule_error
   JA normalised %1$s→%s (call-site-equivalent, cosmetic).
4. msgs_help_sync_task_picture_file/_title pointed at
   SMBSync2_Help_EN_task_picture.md which never existed; grep proved
   ZERO call sites — removed from all 6 locales (delete, not
   asset-restore).
5. Orphan allowlist seeded 83 − 2 (the picture pair deleted per item 4)
   = 81; the gate proves 81==81.

### S9 changelog-bullet DRAFT (ships at the 3.0.0 cut, phase27 — S5)

- EN (SMBSync2_Change_EN.md): "Fixed the confirmation message when EXIF
  date/time is missing to show the substituted file date and file name;
  repaired the About 'Change Log' tab in French/Russian/Chinese
  (previously blank) and the SD/USB setup screenshots in French."
- JA (SMBSync2_Change_JA.md): "EXIF撮影日時が取得できなかった場合の確認メッセージに代替日時とファイル名を表示するよう修正しました。フランス語/ロシア語/中国語で変更履歴タブが空白になる問題と、フランス語のSD/USB設定ガイド画像を修正しました。"

### Known limits of the gate (deliberate, documented in the script)

- Placeholder parity is a MULTIST — bare-%s ORDER swaps are invisible
  (legit positional reordering must stay possible).
- A lone unescaped '%' + prose letter is not counted (runtime
  Formatter-crash audit is future work; corpus sweep found the prose
  percent instances all on display-only strings).
- EN is the canon: EN-side drift is caught only when a locale or call
  site disagrees (the :597 case was exactly this).

## Phase 10 (phase10-classpath) execution record — 2026-12-03

### Commit 1 — AndroidX refresh (no SDK moves)

- appcompat 1.2.0→1.7.1, core pinned explicitly 1.13.0 (appcompat-1.7.1
  transitive; phases 12/29 call ContextCompat APIs — the phase12
  RECEIVER_NOT_EXPORTED reliance is the recorded rationale),
  fragment 1.2.5→1.8.9, material 1.2.1→1.13.0, recyclerview 1.1.0→1.3.2,
  viewpager stays 1.0.0. compileSdk STAYS 34; recyclerview 1.4.0 demands
  compileSdk 35 (deferred); the late-2026 appcompat 1.8+/material 1.14+/
  fragment 1.9+ line demands minSdk 23 — blocked at 21 (Backlog).
- New error-rank lint finding from the appcompat-1.7.1 engine
  (MissingSuperCall: ActivityMain.java onRequestPermissionsResult must
  call super) — FIXED, not baselined. PRECISION (test-reviewer): the
  super chain is not a bare no-op — FragmentActivity does fragment
  state bookkeeping (noteStateNotSaved) and androidx.activity's
  ComponentActivity dispatches through ActivityResultRegistry before
  reaching the empty platform method. For THIS app it is behaviour-
  neutral: zero registerForActivityResult usages exist, so the registry
  dispatch always misses. Residual risk, recorded: the callback path is
  exercised by neither smoke nor tests (the API-35 emulator has
  WRITE_EXTERNAL_STORAGE pre-granted, so requestPermissions never
  fires); verified by static analysis only; risk concentrated on API
  23-28 first-run permission grants.
- Remaining findings warning-rank only:
  UseSwitchCompatOrMaterialCode/Xml, GradleDependency nag rows,
  UseCompatLoadingForDrawables, SimpleDateFormat — baseline NOT
  regenerated; harvest at the next reviewed re-derivation. COUNT
  ERRATUM: commit ff39490a's message says "11 informational/warning";
  the surviving post-swap evidence (.verify/lint-count.txt) reads 12
  (10 Warning + 2 Information incl. the LintBaseline/LintBaselineFixed
  bookkeeping rows). No error-rank either way; recorded for the durable
  ledger.

### Commit 2 — Maven-ise the bit-identical jars

- jcifs-2.1.39.jar → org.codelibs:jcifs:2.1.39 with MANDATORY excludes
  of org.slf4j:slf4j-api + org.bouncycastle:bcprov-jdk18on (both collide
  with in-repo pins; the in-repo real-package org.slf4j stub is the
  permanent decision — slf4j-android would lose the log-file funnel).
  Verified: dependencies graph shows ZERO slf4j/bcprov transitives;
  dex contains jcifs classes.
- metadata-extractor-2.19.0.jar → com.drewnoakes:metadata-extractor:
  2.19.0 with a NEW exclude of com.adobe.xmp:xmpcore (see the review
  record below). Bit-identity proven pre-swap: both jars sha256-EQUAL
  to their Central twins (f189719f.../e51bb454... recorded in the
  commit).
- scripts/lib-fingerprints.txt regenerated in the same commit (jar
  lines drop: 6→4 pins — noslf4j aar, pristine aar, bcprov strip,
  MarkDownJ). The verify libs gate stayed green through the swap.
- MarkDownJ_0.4.jar STAYS a files() pin this programme: the
  org.markdownj:markdownj Central artifact is POM-only (no jar
  published — note: the markdownj-core cousins at other coordinates
  DO publish jars; the pin rationale is specific to the GA we use); a
  commonmark-java swap is a product/docs-reviewed Backlog decision
  (docs lens + 6-locale visual QA of help rendering) — phase33-or-
  Backlog.

### Commit 2 review record — the xmpcore finding (all four lenses)

- The Maven-ise initially shipped with metax's POM transitive
  com.adobe.xmp:xmpcore:6.1.11 (compile scope): 59 new
  com/adobe/internal/xmp/* classes would have dexed into the APK, an
  undisclosed parse-surface + dex change the "bit-identical/zero
  behaviour delta" framing didn't cover. security + build + test lenses
  converged on it independently.
- DECISION: EXCLUDED. The files() scheme never shipped xmpcore
  (upstream's xmpcore jar line is commented out at build.gradle since
  v2.55), so keeping the classpath exactly at phase09 parity is the
  minimal-diff mandate of this phase. Consequence, recorded as BACKLOG:
  metax's XmpReader path raises NoClassDefFoundError for XMP-carrying
  JPEGs, and the engine's catch clauses intercept Exception, not
  Error — the NCDFE propagates. That is upstream-v2.55 behaviour,
  unchanged by phase10. ACCEPTING xmpcore (mooting the latent crash) is
  a separate product decision: revisit with a device-verified archive
  pass on a real XMP JPEG (Backlog; deps gate + allowlist entry would
  encode it if taken).
- Mechanical control added same-commit: scripts/deps-gate.sh (new
  verify `deps` gate, static+full layers) asserts (a) ZERO artifact
  nodes for org.slf4j / org.bouncycastle / com.adobe.xmp in the
  resolved runtime graph, (b) androidx.core resolves >= 1.13.0 (the
  phase12 ContextCompat.registerReceiver floor), (c) third-party
  group allowlist ratchet (scripts/dep-groups-allowlist.txt — new
  groups are reviewed same-commit additions). Red-first proven: allow-
  list removal FAILs, floor bump FAILs, and the forbidden-group check
  fired organically on xmpcore pre-exclusion.
- KNOWN GAP (recorded, owned): `make audit`'s osv-scanner/dependency-
  check sweep SMBSync2/libs only — post-swap, jcifs/metax CVE scanning
  is blind until the audit battery learns to scan the resolved Gradle
  graph (near-phase step; versions are unchanged from the phase06-
  triaged pins, so no NEW CVE exposure is believed to exist).
- Shipped-manifest delta disclosed (security lens): the AndroidX
  refresh adds InitializationProvider (exported=false),
  ProfileInstallReceiver (exported=true, signature-level DUMP-guarded),
  and an app-defined DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION —
  standard AndroidX boilerplate; ProfileInstallReceiver joins phase11's
  exported-component inventory.
- Screenshots (6 help PNGs) not visually re-QA'd against material
  1.13.0 styling; regen owed at the S4 milestones (plan-conformant
  deferral).
- Merged-manifest ProviderSigningContract: the release layer's
  apksigner assertions ran green in phase08's configured run; commit 2
  did not re-run the signed path (release SKIP rows in both phase10
  batteries' evidence are the labelled downgrade).

## Phase 13 (phase13-kotlin) execution record — 2026-12-04

### D8 Kotlin-metadata rewrite warnings (build-reviewer finding, ACCEPTED)

Observation: every clean build since the KGP 2.3.20 floor floods the
log with `WARNING: D8: Unexpected error during rewriting of Kotlin
metadata` — reviewer-measured ~947 distinct warned classes (spanning
the whole kotlin.* stdlib) on a clean checkout; incremental builds
warn only for the classes the step touched (2 here: JcifsException +
its Companion). Pre-phase13 build at 8f4d4a29: 0 such warnings. An A/B
with KGP 2.2.20 produced ~932 — the cause is the AGP-8.7.3-bundled
D8's inability to rewrite Kotlin 2.x `@Metadata` annotations, NOT
anything specific to 2.3.20.

Assessment: BENIGN TODAY. Nothing in this app reads Kotlin metadata at
runtime — no kotlin-reflect anywhere (deps gate graph), all callers of
the single converted class are Java (metadata is for Kotlin tooling:
IDEs, kotlinx-serialization, compilers); D8 leaves the stale
annotation bytes in place and ships on. The signal risk is log noise
burying real warnings in .verify/build.log (mitigated by reading the
build gate's exit + artifact assertions, which are the gate's contract
anyway).

Revisit triggers (either closes it):
- phase25 (R8/minify): re-check whether minified builds behave under
  stale metadata; if anything breaks, this record is the root cause.
- Any AGP lift past a D8 that understands Kotlin 2.x metadata (expected
  in the AGP line newer than 8.7.3; then the warnings vanish and this
  record is moot).
- First kotlin-reflect/kotlinx dependency introduction (none planned
  this programme — M2M conversions are plain classes).

Not a CVE vector (no runtime consumer); not surfaced to users.

### APK size delta (disclosure, build-reviewer finding)

The floor dexes kotlin-stdlib 2.3.20 + org.jetbrains:annotations 13.0
into the APK: clean A/B builds measured 13,469,366 → 13,625,218 bytes
(+156,852, +1.2%). Deliberate payload of the Kotlin floor (plan
phase13); the stdlib was ALREADY on the runtime classpath graph via
androidx transitives (material/appcompat POMs), the floor pins its
resolution to 2.3.20 and (after phase15/16 conversions) starts
replacing Java code.

## Phase 24 (phase24-jetifier-exit) execution record — 2026-12-08

### Binary-wall retirement (the phase06 records above are now history)

- **Utilities-1.0.19.aar + Utilities-1.0.19-noslf4j.aar DELETED** from
  libs/ (and with them `scripts/repackage-utilities-aar.sh`, retired).
  Phases 17-23 ported every class the app consumes to in-repo source
  under the same FQCNs; the two aar-survivor preference classes the
  phase20 census deferred to phase32 (framework
  `android.preference.DialogPreference` parents, ZERO app call sites
  — `Preference/PasswordInputPreference`, `Preference/
  CustomDialogPreference`, the aar's `BuildConfig`) ship dead bytecode
  today and die with the aar by the census disposition; phase32's
  settings rewrite revives them as androidx preferences if it needs
  them. The phase06 ICCE-era slf4j-collision concern (record 2) is
  structurally gone: no embedded WrapperForSlf4j jar exists anymore,
  the in-repo Slf4jCompat port remains the org.slf4j provider.
- **bcprov-jdk18on-1.87_strip.jar → vanilla
  org.bouncycastle:bcprov-jdk18on:1.87 (Maven).** The strip existed
  ONLY for the jetifier MRJAR crash (record 4 above); with
  `android.enableJetifier=false` the JetifyTransform no longer runs
  and the vanilla jar resolves. Same CVE posture as the strip: the
  5764 retained classes were byte-identical to upstream then and are
  the same bytes now — REPROVED AT PHASE24: every one of the strip
  jar's 5764 classes is byte-identical inside the resolved vanilla
  jar (verified class-by-class, evidence
  `.verify/phase24/bcprov-byte-proof.txt`); the vanilla jar's extras
  are exactly the 235 META-INF/versions entries the strip deleted
  (160 classes), all excluded from the APK by the
  `packaging.resources.excludes` added in the same commit (the
  javares path collision "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
  made the exclude mandatory, not just tidy). Upstream sha
  12d2d3dd… re-confirmed on the Gradle-cache artifact.
- **`scripts/lib-fingerprints.txt` repurposed**: now an
  EMPTINESS/ALLOWLIST pin holding only MarkDownJ_0.4.jar (Central
  artifact POM-only; commonmark swap remains a phase33/Backlog
  decision). The verify libs gate now ALSO asserts the allowlist
  (any non-allowlisted name in the fingerprints FAILS even after a
  fingerprint regen) — the gate guards against silent binary
  re-introduction instead of binary drift within a populated wall.
- Edge sweep (compile-level) riding the same commit because the aar's
  R.txt/res were load-bearing until now: `@drawable/
  abc_ic_ab_back_mtrl_am_alpha` (the only support-era res FILE the
  aar shipped; referenced by both log_file_list_dlg.xml layouts —
  phase19-census recorded the swap obligation, phase21's edge sweep
  missed it) is exfiltrated to app res byte-identically under the
  same name; the 15 ported Utilities classes' R imports repoint from
  the dead `com.sentaroh.android.Utilities.R` to the app R
  (`com.sentaroh.android.SMBSync2.R` — same merged-table ids;
  nonTransitiveRClass stays false this phase); the 3
  `password_input_dlg_{icon,title,title_view}` id symbols (aar-R.txt
  -only, read by the zero-call-site PasswordInputDialogFragment port)
  are declared in `values/utilities_aar_exit_ids.xml` to keep the
  dead path compiling (sweep candidate at phase32 with the class).
  jetifier's `.transforms` cache is invalidate-on-flag-change — the
  first clean build re-runs the graph without the transform (verified
  in this phase's build gate).
