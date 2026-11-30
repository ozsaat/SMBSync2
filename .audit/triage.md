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

0. Manifest FileProvider (res/xml/file_provider_paths.xml) grants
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
