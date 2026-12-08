#!/usr/bin/env bash
# deps-gate.sh — resolved-dependency-graph gate (phase10).
#
# The Maven-ise moved jcifs + metadata-extractor out of libs/ and thus
# OUT OF REACH of the fingerprints gate (which now watches only the 4
# remaining files() pins). Until phase24's gate repurposing, THIS gate is
# the mechanical control over the Maven-resolved classpath. It was born
# from the review finding that metadata-extractor's POM quietly pulled
# com.adobe.xmp:xmpcore:6.1.11 into the dex — a behaviour delta no other
# gate saw. Never trust prose verification again.
#
# Asserts on :SMBSync2:dependencies --configuration debugRuntimeClasspath:
#   (a) ZERO artifact nodes for excluded groups: org.slf4j (in-repo stub
#       is the single provider), com.adobe.xmp (undisclosed-dex-
#       contributor finding; re-adding it is a product decision, not a
#       transitive accident). org.bouncycastle left this list at phase24:
#       bcprov moved from the files() _strip pin to the explicit
#       org.bouncycastle:bcprov-jdk18on:1.87 Maven pin — the forbidden
#       rule existed to stop the jcifs POM from double-shipping bcprov
#       next to the files() pin, and the pin's deletion inverted the
#       threat: a MISSING bcprov node is now the failure mode (the
#       v9 credential path + jcifs SMB1/NTLM need it). Duplicate-control
#       remains via the jcifs-side exclude (single node, single version).
#   (b) androidx.core resolves >= 1.13.0 (phase12's
#       ContextCompat.registerReceiver RECEIVER_NOT_EXPORTED floor; the
#       explicit pin declares intent, this asserts the RESOLUTION).
#   (c) GROUP allowlist ratchet: every third-party group appearing in
#       the runtime graph must be listed in
#       scripts/dep-groups-allowlist.txt (committed; a new group is a
#       reviewed addition in the same commit — mirrors the strings
#       orphan-allowlist pattern).
#
# Exit codes: 0 = green; 1 = findings (report in .verify/deps-gate.log).
# The gate NEVER edits the build. Pure assertions.

set -uo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$REPO_ROOT"

OUT="${VERIFY_OUT:-.verify}"
mkdir -p "$OUT"
REPORT="$OUT/deps-gate.log"
GRADLE=(bash ./gradlew --no-daemon -q)

ALLOWLIST="scripts/dep-groups-allowlist.txt"

# Forbidden artifact groups (the plan-mandated excludes + the review find).
# phase24: org.bouncycastle REMOVED from this list — it is now the deliberate
# Maven node (see header); org.slf4j + com.adobe.xmp stay forbidden.
FORBIDDEN_GROUPS="^org\\.slf4j ^com\\.adobe\\.xmp"

# Minimal required version of androidx.core in the resolved graph.
CORE_FLOOR=1.13.0

# phase24: bcprov must be PRESENT (the v9 credential read path and jcifs
# SMB1/NTLM MD4 depend on it) and must be the exact pinned version — a
# resolution drift (e.g. a transitive 1.78.1 winning) changes the crypto
# surface silently.
BCPROV_REQUIRED=org.bouncycastle:bcprov-jdk18on:1.87

if ! "${GRADLE[@]}" :SMBSync2:dependencies --configuration debugRuntimeClasspath >"$OUT/deps-graph.txt" 2>&1; then
    echo "DEPS GATE: FAIL — could not resolve the runtime classpath graph (read .verify/deps-graph.txt)"
    exit 1
fi

fail=0
{
echo "DEPS GATE — $(date)"
echo "--- (a) forbidden groups ---"
# Artifact node lines look like:  "+--- org.slf4j:slf4j-api:1.7.36" or
# "\\--- com.adobe.xmp:xmpcore:6.1.11". Match group prefixes after the
# tree characters.
while IFS= read -r gpat; do
    hits="$(grep -E "^[| +\\\\]*[+\\\\]--- ${gpat}" "$OUT/deps-graph.txt" || true)"
    if [ -n "$hits" ]; then
        echo "FAIL: forbidden group in runtime classpath:"; echo "$hits"
        fail=1
    fi
done <<< "$FORBIDDEN_GROUPS"
if [ "$fail" = 0 ]; then echo "PASS: no org.slf4j / com.adobe.xmp artifact nodes in the resolved runtime graph"; fi

echo "--- (a2) bcprov presence + version pin (phase24) ---"
bcprov_node="$(grep -E "^[| +\\\\]*[+\\\\]--- org\\.bouncycastle:bcprov-jdk18on:" "$OUT/deps-graph.txt" || true)"
bcprov_ver="$(printf '%s\n' "$bcprov_node" | sed -E 's/.*bcprov-jdk18on:([0-9.]+).*/\1/' | sort -u)"
if [ -z "$bcprov_node" ]; then
    echo "FAIL: org.bouncycastle:bcprov-jdk18on MISSING from the runtime graph — the jetifier-exit swap lost the crypto provider (v9 credential read + jcifs SMB1/NTLM need it)"
    fail=1
elif [ "$(printf '%s\n' "$bcprov_node" | wc -l)" -ne 1 ]; then
    echo "FAIL: multiple bcprov nodes in the graph (double-declaration leaked in):"; echo "$bcprov_node"
    fail=1
elif [ "$bcprov_ver" != "1.87" ]; then
    echo "FAIL: bcprov resolves at '$bcprov_ver' (expected 1.87):"; echo "$bcprov_node"
    fail=1
else
    echo "PASS: org.bouncycastle:bcprov-jdk18on resolves at the pinned 1.87 (single node — jcifs-side exclude holds)"
fi

echo "--- (b) androidx.core floor ---"
# The graph shows DECLARED versions with resolution arrows, e.g.
# "+--- androidx.core:core:1.8.0 -> 1.13.0". The RESOLVED winner is the
# last number on the line. Take the highest resolved version across all
# core:core nodes (they all resolve to the same winner, but assert the
# max in case of inconsistent edges).
core_ver="$(grep -E "^[| +\\\\]*[+\\\\]--- androidx\\.core:core:" "$OUT/deps-graph.txt" \
            | sed -E 's/.*androidx\.core:core:([0-9.]+)( -> ([0-9.]+))?.*/\3\n\1/' \
            | grep -E '^[0-9]' | sort -V | tail -1)"
if [ -z "$core_ver" ]; then
    echo "FAIL: androidx.core:core not found in the runtime graph (the explicit pin disappeared?)"
    fail=1
elif [ "$(printf '%s\n%s\n' "$CORE_FLOOR" "$core_ver" | sort -V | tail -1)" = "$core_ver" ]; then
    echo "PASS: androidx.core resolves at $core_ver (>= $CORE_FLOOR)"
else
    echo "FAIL: androidx.core resolves at $core_ver < floor $CORE_FLOOR"
    fail=1
fi

echo "--- (c) third-party group allowlist ---"
if [ ! -f "$ALLOWLIST" ]; then
    echo "FAIL: $ALLOWLIST missing — create it with the current third-party group set"
    fail=1
else
    new_groups=0
    seen_new=""
    while IFS=: read -r group artifact; do
        [ -n "${group:-}" ] || continue
        case "$group" in
            androidx.*|com.google.android.*|com.android.*|org.jetbrains*|org.codelibs|com.drewnoakes) continue ;;
        esac
        if ! grep -qxF "$group" <(grep -vE '^#|^$' "$ALLOWLIST"); then
            case ",$seen_new," in *",$group,"*) continue ;; esac
            seen_new="$seen_new,$group"
            echo "FAIL: unlisted third-party group '$group' (artifact $artifact) — add to $ALLOWLIST in the same commit (reviewed) or exclude it"
            new_groups=$((new_groups+1)); fail=1
        fi
    done < <(grep -oE "^[| +\\\\]*[+\\\\]--- [a-zA-Z0-9._-]+:[a-zA-Z0-9._-]+:" "$OUT/deps-graph.txt" | sed -E 's/^[| +\\\\]*[+\\\\]--- //' | awk -F: '{print $1":"$2}')
    [ "$new_groups" = 0 ] && echo "PASS: every third-party group in the graph is allowlisted ($(grep -cvE '^#|^$' "$ALLOWLIST") entries)"
fi

echo
if [ "$fail" = 0 ]; then
    echo "DEPS GATE: PASS"
else
    echo "DEPS GATE: FAIL — read $REPORT"
fi
exit "$fail"
} 2>&1 | tee "$REPORT" | tail -20
