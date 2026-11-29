#!/usr/bin/env bash
# audit.sh — the dependency/security scanner battery for SMBSync2.
# Ported from the Byran audit posture: non-blocking BASELINE by default
# (report + triage file), never blanket-disable a tool; a tool FAILURE is
# reported as a tool-failure (never mistaken for a clean bill of health);
# accepted findings carry a written rationale in .audit/triage.md.
#
# Scanners (best-effort availability — missing ones are reported, not skipped):
#   gitleaks      secrets in the tree (keystores, passwords in git history)
#   osv-scanner   CVEs in the binary libs (jar-level), if installed
#   dependency-check  OWASP scan of libs/*.jar, if installed
#
# Evidence lands in .audit/ (gitignored). Exit 0 always — triage is human/
# agent work (use `make audit` and read the output; strict mode can come
# later as roadmap Phase 4 once the baseline is triaged).

set -uo pipefail
REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$REPO_ROOT"
mkdir -p .audit

echo "== SMBSync2 audit battery =="
MISSING=0
_findings=0

if command -v gitleaks >/dev/null 2>&1; then
    # Fresh report under a scratch dir, moved into place on success: a
    # leftover root-owned/unwritable report path must fail LOUDLY, not
    # poison the next run (bite taken from phase01's root-owned
    # report.json incident). Keep the .json extension — gitleaks infers
    # the report format from it.
    rm -rf .audit/gitleaks-scratch
    mkdir -p .audit/gitleaks-scratch
    gitleaks git -v --redact -r .audit/gitleaks-scratch/gitleaks-report.json . >.audit/gitleaks.log 2>&1
    rc=$?
    if [ "$rc" = 0 ]; then
        mv -f .audit/gitleaks-scratch/gitleaks-report.json .audit/gitleaks-report.json
        echo "gitleaks: clean"
    elif [ "$rc" = 1 ] && [ -f .audit/gitleaks-scratch/gitleaks-report.json ] \
         && ! grep -qE ' (FTL|ERR) ' .audit/gitleaks.log; then
        mv -f .audit/gitleaks-scratch/gitleaks-report.json .audit/gitleaks-report.json
        echo "gitleaks: FINDINGS — .audit/gitleaks-report.json (triage to fixed | accepted-with-rationale in .audit/triage.md)"
        _findings=1
    else
        # gitleaks exits 1 both for findings AND for fatal errors (bad
        # report path, config, unknown format, ...) — an FTL/ERR in the
        # log or a missing report is a tool failure, never a findings
        # claim (and never a clean bill).
        echo "gitleaks: TOOL FAILURE (rc=$rc) — not a clean bill; read .audit/gitleaks.log"
        _findings=1
    fi
    rm -rf .audit/gitleaks-scratch
else
    echo "gitleaks: NOT INSTALLED (brew/apt/golang install) — noted as gap"
    MISSING=1
fi

if command -v osv-scanner >/dev/null 2>&1; then
    osv-scanner -r SMBSync2/libs >.audit/osv-scanner.log 2>&1
    rc=$?
    if [ "$rc" = 0 ]; then
        echo "osv-scanner: clean or no mapped CVEs"
    elif [ "$rc" = 1 ]; then
        echo "osv-scanner: FINDINGS — .audit/osv-scanner.log (5-year-old jcifs/bouncycastle jars are the expected hot-spot; triage in .audit/triage.md)"
        _findings=1
    else
        echo "osv-scanner: TOOL FAILURE (rc=$rc) — not a clean bill; read .audit/osv-scanner.log"
        _findings=1
    fi
else
    echo "osv-scanner: NOT INSTALLED (go install github.com/google/osv-scanner/v2/cmd/osv-scanner@latest) — noted as gap"
    MISSING=1
fi

if command -v dependency-check >/dev/null 2>&1; then
    if dependency-check --scan SMBSync2/libs --out .audit/dependency-check --format HTML \
        --noupdate >.audit/dependency-check.log 2>&1; then
        echo "dependency-check: see .audit/dependency-check"
    else
        echo "dependency-check: ran with findings/failures — .audit/dependency-check"
        _findings=1
    fi
else
    echo "dependency-check: NOT INSTALLED (OWASP dependency-check, needs NVD API key for good data) — noted as gap"
    MISSING=1
fi

echo
if [ "$_findings" = 1 ]; then
    echo "AUDIT: findings present — triage EVERY finding (fixed / accepted-with-rationale / config-tuned); never blanket-disable. Record in .audit/triage.md."
fi
if [ "$MISSING" = 1 ]; then
    echo "AUDIT: some scanners missing — treat coverage as incomplete, not clean."
fi
exit 0
