#!/usr/bin/env bash
# update-lib-fingerprints.sh — regenerate scripts/lib-fingerprints.txt.
# The verify 'libs' gate diffs live libs against this committed list, so a
# conscious lib change updates this file IN THE SAME COMMIT as the jar
# swap (Byran contract discipline: artifacts regenerate, never hand-edit).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

OUT="scripts/lib-fingerprints.txt"
# LC_ALL=C + sort: byte-order so the gate's comparison is locale-independent
# (verify.sh run_libs sorts the live list identically — keep them in sync).
LC_ALL=C sha256sum SMBSync2/libs/* | sed 's#  SMBSync2/libs/#  #' | sort >"$OUT"
echo "wrote $OUT:"
cat "$OUT"
