#!/usr/bin/env bash
# bootstrap-lint-baseline.sh — regenerate the committed lint baseline
# (scripts/lint-baseline.xml) under the CURRENT lint engine.
#
# phase04 protocol (AGP 8 native baseline): the module wires
#   lint { baseline = new File(rootProject.projectDir, 'scripts/lint-baseline.xml') }
# When that file does NOT exist, lintDebug CREATES it holding the full
# current inventory and fails the build ("Aborting build since new
# baseline file was created"). That creator-mode run IS the inventory
# pass — never copy the (baseline-filtered) results XML over the pin
# file: it would destroy every matched entry.
#
# Byran doctrine: growing the baseline is a reviewed decision, never a
# silent slip — this script refuses growth unless --force is passed and
# the growth is documented in the committing change's message.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

# shellcheck source=scripts/env.sh
. scripts/env.sh

FORCE=0
[ "${1:-}" = "--force" ] && FORCE=1

mkdir -p .verify
BASELINE="scripts/lint-baseline.xml"
WIRING="$(grep -n "baseline = new File(rootProject" SMBSync2/build.gradle || true)"
if [ -z "$WIRING" ]; then
    echo "ERROR: lint { baseline = ... } wiring not found in SMBSync2/build.gradle."
    echo "       Restore the rootProject-anchored wiring before regenerating."
    exit 1
fi

restore_previous() {
    if [ -f .verify/lint-baseline.previous.xml ]; then
        mv .verify/lint-baseline.previous.xml "$BASELINE"
        echo "restored the previous committed baseline."
    fi
}

_old=0
[ -f "$BASELINE" ] && _old="$(grep -c '</issue>' "$BASELINE" || true)"

# Detach the committed baseline so AGP creator-mode writes the fresh
# inventory at the wired (rootProject-anchored, cwd-immune) path.
[ -f "$BASELINE" ] && mv "$BASELINE" .verify/lint-baseline.previous.xml

echo "running lintDebug — AGP creator-mode will write the fresh full inventory..."
set +e
bash ./gradlew --no-daemon lintDebug >.verify/lint-baseline-bootstrap.log 2>&1
_rc=$?
set -e

if [ ! -f "$BASELINE" ]; then
    echo "ERROR: AGP did not create the baseline at the wired path (rc=$_rc) — read .verify/lint-baseline-bootstrap.log"
    restore_previous
    exit 1
fi
if ! grep -q "Created baseline file" .verify/lint-baseline-bootstrap.log; then
    echo "UNEXPECTED: lint run did not go through creator-mode (rc=$_rc) — the file at $BASELINE may be a filtered report, not an inventory."
    echo "            Refusing to trust it. Read .verify/lint-baseline-bootstrap.log"
    rm -f "$BASELINE"
    restore_previous
    exit 1
fi

_new="$(grep -c '</issue>' "$BASELINE" || true)"
echo "baseline issue count: $_new (previous: $_old)"

if [ "$_new" -eq 0 ]; then
    echo "REFUSING: a zero-issue baseline for this codebase means the inventory pass is broken."
    rm -f "$BASELINE"
    restore_previous
    exit 1
fi

if [ "$_new" -gt "$_old" ] && [ "$FORCE" = 0 ]; then
    echo "REFUSING: new count $_new > committed baseline count $_old."
    echo "Growing the baseline is a reviewed decision: fix the findings,"
    echo "or re-run with --force and document the growth in the commit."
    mv "$BASELINE" .verify/lint-baseline.proposed.xml
    echo "fresh inventory parked at .verify/lint-baseline.proposed.xml for inspection."
    restore_previous
    exit 1
fi

cp "$BASELINE" .verify/lint-baseline.xml
echo "wrote scripts/lint-baseline.xml (committed) + .verify/lint-baseline.xml (working copy)"
echo "NOTE: the native baseline is wired in SMBSync2/build.gradle (phase04, rootProject-anchored)."
echo "      With abortOnError at its default, lintDebug FAILS on any new Error-severity finding;"
echo "      scripts/verify.sh additionally asserts zero error-rank survivors in the report."
