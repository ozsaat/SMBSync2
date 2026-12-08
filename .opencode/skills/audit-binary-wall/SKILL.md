---
name: audit-binary-wall
description: Pinpoint CVEs in the pre-built jars/aar the app depends on (jcifs, bouncycastle, slf4j, metadata-extractor, Utilities aar) — bash prober with sha256 fingerprints, CVE triage in .audit/, obsolescence grading. Use when investigating suspicious jars in libs/, planning the dependency upgrade, or doing a security review of SMBSync2. NOTE since phase10: jcifs + metadata-extractor are Maven-resolved (not in libs/) — probe them from the Gradle cache or re-download the pinned Central versions; the deps gate (scripts/deps-gate.sh) is their mechanical control.
---

# Audit the binary wall

> **PHASE24 STATUS NOTE (2026-12-08)**: the binary wall is DOWN. The
> Utilities-1.0.19 aar, the bcprov strip jar, and every libs/ pin except
> MarkDownJ_0.4.jar are deleted; the classpath is fully
> Gradle-graph-resolved (deps gate is the mechanical control; libs gate
> is now an emptiness/allowlist assertion). The five-jcifs-fork wall
> described below was already demolished at phase06 (single
> org.codelibs:jcifs:2.1.39); this document is retained as the HISTORICAL
> method guide for auditing era-correct binaries (the probe recipes work
> on the Gradle cache / Maven Central pins) and for post-phase24 CVE
> sweeps of the resolved graph (osv-scanner over the gradle lockfile is
> the successor battery).

SMBSync2's runtime dependency posture is unusual and load-bearing: the
classpath mixes **four overlapping versions of jcifs-ng** (2.1.0-mod-08,
2.1.1-20190202, 2.1.3-20190427, 2.1.4-20200413, plus a patched jcifs
1.3.17 and a JcifsFile-1.0.9 wrapper that multiplexes all five SMB
stacks behind one facade), bouncycastle bcprov-jdk15on-158,
slf4j (wrapped), metadata-extractor-2.11.0, MarkDownJ 0.4, and an
unpublished AAR (Utilities-1.0.19) — none of it in any package registry,
all of it opaque. The versions coexist WITHOUT class shadowing (each
fork is re-rooted into its own package: jcifsng / jcifsng211 /
jcifsng212 / jcifsng214 / jcifs) — the risk is not which class wins a
classloader race, but five divergent SMB implementations to audit and
the negotiation-fallback semantics pinned in a binary wrapper.

This skill runs the ported Byran audit battery and grader against that
wall, with this project's specific hot-spots called out.

## The battery

```bash
make audit                    # scripts/audit.sh — scanner battery, evidence in .audit/
```

Scanners: gitleaks (git-history secrets), osv-scanner (CVEs in
`SMBSync2/libs/*`), dependency-check (OWASP, on the jars). Missing
scanners are reported as gaps, never as clean. Every finding gets triaged
to **fixed / accepted-with-rationale / config-tuned** in
`.audit/triage.md` — no blanket disables.

## Fingerprint discipline

`scripts/lib-fingerprints.txt` pins the sha256 of every jar in libs/
(bootstrap with `scripts/update-lib-fingerprints.sh`). The verify
**libs gate** fails on drift, so a swapped/patched jar cannot slip in
unnoticed. Intentional jar changes update the fingerprints **in the same
commit** as the swap.

## This project's known hot-spots (the triage pre-read)

| Dep            | Status in upstream SMBSync2 practice                                        |
| -------------- | --------------------------------------------------------------------------- |
| jcifs-ng family| Upstream hot-swapped experimental jcifs builds constantly; five parallel SMB implementations to audit; SMB1/2 negotiation bugs live here |
| jcifs-1.3.17_patch | Ancient SMB1-era jcifs kept for compat — modern Android disfavours SMB1 |
| bcprov-jdk15on-158 | 2019-era bouncycastle; known CVEs post-date this build — check CVE-2020-15522 (timing) / CVE-2023-33201..33203 family |
| metadata-extractor 2.11.0 | EOL-ish; media parsing is classic attack surface |
| Utilities-1.0.19.aar | Same-author AAR, unpublished, unauditable without source — treat as trusted-source-only |
| slf4j + WrapperForSlf4j | Shim for Android logging — low risk, verify no class conflicts |

## Obsolescence grading (the modernisation driver)

After the battery, grade each dep: **dead / frozen-OK / replace-in-place /
replace-with-rework**. jcifs-ng upstream died ~2020; the successor to
consider in the roadmap is `jcifs-ng` revival forks (e.g. `codelibs/jcifs`)
or `smbj` (com.hierynomus) — deciding among them belongs to the roadmap's
Phase 2/3 analysis, not to an audit run. The audit's job is: know what's
in the wall, CVE-grade it, and make the replacement decision
evidence-based, not vibes.

## Doctrine (ported)

- Findings are triaged, never ignored and never blanket-disabled.
- A tool outage is reported loudly (a green gate after a scanner outage
  would be a lie) — audit.sh marks missing scanners as gaps.
- `debug_apk/` HELD a committed binary APK (8.6 MB) — untracked in
  phase01 (kept on disk, gitignored); gitleaks should also watch `.jks`
  keystores (upstream's debug keystore location deserves a probe).
