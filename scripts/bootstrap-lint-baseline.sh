#!/usr/bin/env bash
# bootstrap-lint-baseline.sh — one-shot: run lintDebug on the frozen codebase
# and store the issue inventory as the regression baseline (.verify/ is
# gitignored, so ALSO commit it at scripts/lint-baseline.xml for the team).
#
# Byran doctrine: don't drown in pre-existing lint debt. Bootstrap a TRUE
# inventory once, then every gate run fails only on NEW issues. Growing the
# baseline is a reviewed decision, never a silent slip — enforced here by
# refusing to overwrite with a HIGHER count unless --force is passed and
# the growth is documented in the committing change's message.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

FORCE=0
[ "${1:-}" = "--force" ] && FORCE=1

# shellcheck source=scripts/env.sh
. scripts/env.sh

mkdir -p .verify
echo "running lintDebug to capture the baseline..."
bash ./gradlew --no-daemon lintDebug

res="SMBSync2/build/reports/lint-results-debug.xml"
[ -f "$res" ] || { echo "ERROR: no lint results at $res"; exit 1; }

# Count closing tags so the <issues> root element is excluded (same yardstick
# as verify.sh's lint gate).
_new="$(grep -c '</issue>' "$res")"
echo "baseline issue count: $_new"

if [ -f scripts/lint-baseline.xml ] && [ "$FORCE" = 0 ]; then
    _old="$(grep -c '</issue>' scripts/lint-baseline.xml)"
    if [ "$_new" -gt "$_old" ]; then
        echo "REFUSING: new count $_new > committed baseline count $_old."
        echo "Growing the baseline is a reviewed decision: fix the findings,"
        echo "or re-run with --force and document the growth in the commit."
        exit 1
    fi
fi

cp "$res" scripts/lint-baseline.xml
cp "$res" .verify/lint-baseline.xml
echo "wrote scripts/lint-baseline.xml (committed) + .verify/lint-baseline.xml (working copy)"
echo "NOTE: the phase02+ toolchain (AGP 7.4, Gradle 7.6) can consume baselines natively via lint { baseline file(...) } — wiring that is a roadmap Phase 4 decision; the count-pin in verify.sh stays the gate until then."
