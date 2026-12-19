#!/usr/bin/env bash
# verify.sh — the single DoD ("definition of done") engine for SMBSync2.
# Ported from the Byran harness doctrine: verify against artifacts, never
# weaken a gate to get green, a silently-skipped check is a failure.
#
# Runs the applicable gates, prints one PASS/FAIL line per gate, saves logs
# under .verify/, exits non-zero on failure.
#
# Gates:
#   format   whitespace sanity (placeholder until a formatter is adopted)
#   lint     gradle lintDebug vs the committed regression baseline
#            (scripts/lint-baseline.xml, bootstrapped once, then committed)
#   build    ./gradlew assembleDebug — the sacred gate, PLUS the aapt2
#            badging pin: the built APK must report targetSdk/minSdk as
#            pinned below (anti-ride-along: SDK changes are their own
#            phase, never a passenger on an unrelated step)
#   libs     EMPTINESS/ALLOWLIST gate (phase24 repurposing): libs/ may
#            hold ONLY the allowlisted binaries (today: MarkDownJ_0.4.jar
#            — its Central artifact is POM-only), and sha256 must match
#            scripts/lib-fingerprints.txt. The gate guards against silent
#            binary re-introduction now the aar era is over.
#   deps     resolved runtime classpath graph (phase10): zero slf4j/
#            adobe.xmp nodes, bcprov PRESENT at the pinned 1.87 (phase24),
#            androidx.core floor, group allowlist ratchet
#            (scripts/deps-gate.sh — post-phase24 ALL binary deps live
#            in the resolved graph, so this is the PRIMARY binary gate)
#   strings  S0 locale-parity gate (phase09): name parity + placeholder
#            parity vs EN across all 6 locales, asset-pointer resolution,
#            orphan-name allowlist ratchet, Compose literal-string check
#            (scripts/strings-gate.sh)
#   ktlint   Kotlin style delta-ratchet (phase13): ktlint-cli runs ONLY
#            on .kt files ADDED/TOUCHED by this change set — new Kotlin
#            code is born style-clean; pre-existing Java is untouched
#            (whole-tree ktlint + detekt are Backlog at the 3.0 cut).
#            Tool is fetched on demand into .verify/tools/ (sha256-pinned
#            supply-chain guard); a fetch/checksum failure FAILS the
#            gate — style verification never silently passes.
#   test     ./gradlew testDebugUnitTest — results XML counted from the
#            artifact, never trusted from exit codes
#   device   adb install + launch smoke — only with a connected device;
#            without one it reports FAIL(skip) — never silently green
#   release  signing layer (phase08) + R8 rows (phase25): when the
#            SMBSYNC2_KEYSTORE/SMBSYNC2_KEYSTORE_PASSWORD/
#            SMBSYNC2_KEY_ALIAS/SMBSYNC2_KEY_PASSWORD env vars are
#            configured, assembleRelease (MINIFIED since phase25:
#            minifyEnabled+shrinkResources, release-only) + apksigner
#            verify asserting v1 AND v2 AND v3 schemes present (minSdk
#            21: API 21-23 devices install ONLY via v1 JAR signing —
#            AGP keeps v1 while minSdk < 24; the gate guards it) and
#            signer cert != Android Debug; when not configured, a
#            clearly-labelled SKIP line (recorded downgrade, never
#            silent). phase25 extensions: mapping.txt + dex-census
#            (EncryptUtil + BC $Mappings registry survived R8;
#            obfuscation evidenced) + minified-APK device smoke +
#            connectedReleaseAndroidTest drills (committed v9 fixture
#            decrypt on device, shipped-provider MD4, local-to-local
#            sync — R8 breakage hides from unit gates). phase26
#            extensions: the credential-drill inventory grew the
#            migration-matrix rows (v9->v10 migration + safety copy,
#            per-tier marker-routed wrap/unwrap + stranding check,
#            cross-engine version-prefix routing — ReleaseCredential-
#            Drill, runs as the APP uid on every tier device).
#            phase26-review added the app-password PRF tier row
#            (PBKDF2WithHmacSHA256 absent on API 21-25 Conscrypt —
#            the store adapts per tier; the row witnesses it on
#            real tier providers).
#            Signing env values are never echoed into logs or .verify/.
#
# Usage:
#   scripts/verify.sh                 smart mode (gates chosen by changes)
#   scripts/verify.sh --layer build   fixed: build | static | full
#   scripts/verify.sh --keep-going   run all applicable gates, report all
#   scripts/verify.sh --allow-no-tests
#   scripts/verify.sh --allow-no-device  (CI use; local runs keep the gate real)
#
# Exit codes: 0 = green; 1 = any gate failed; 2 = usage.

set -uo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$REPO_ROOT"

OUT="${VERIFY_OUT:-.verify}"
mkdir -p "$OUT"

# shellcheck source=scripts/env.sh
. "$REPO_ROOT/scripts/env.sh" || { echo "FAIL env: could not load scripts/env.sh"; exit 1; }

GRADLE=(bash ./gradlew --no-daemon)
FINGERPRINTS="scripts/lib-fingerprints.txt"

# phase08 pins, asserted against the BUILT APK (aapt2 badging — the
# anti-ride-along gate). Deliberately re-pinned inside phases 27/28/29,
# and NOWHERE ELSE. Editing these values anywhere else is a gate
# weakening that must fail review.
PINNED_TARGET_SDK=33
PINNED_MIN_SDK=21

LAYER=""
KEEP_GOING=0
ALLOW_NO_TESTS=0
while [ $# -gt 0 ]; do
    case "$1" in
        --layer)         LAYER="${2:?--layer needs a value: build|static|full}"; shift 2 ;;
        --layer=*)       LAYER="${1#--layer=}"; shift ;;
        --keep-going)    KEEP_GOING=1; shift ;;
        --allow-no-tests) ALLOW_NO_TESTS=1; shift ;;
        --allow-no-device) ALLOW_NO_DEVICE=1; shift ;;
        -h|--help)       sed -n '2,66p' "$0"; exit 0 ;;
        *) echo "unknown arg: $1 (try --help)" >&2; exit 2 ;;
    esac
done

case "${LAYER:-}" in ""|build|static|full) ;; *) echo "bad layer '$LAYER'" >&2; exit 2 ;; esac

FAILED=0
SKIPPED=0

record() { # record PASS|FAIL|SKIP gate detail
    # SKIP is a clearly-labelled downgrade row: it never sets FAILED (a
    # missing release layer is not a defect — CI runs without signing
    # secrets), but it prints loudly so absence is never mistaken for
    # verification (phase08 contract: "recorded downgrade, never silent"),
    # and the summary discloses the count.
    [ "$1" = PASS ] || [ "$1" = SKIP ] || FAILED=1
    [ "$1" = SKIP ] && SKIPPED=$((SKIPPED+1))
    printf '%-9s %-8s %s\n' "$1" "$2" "$3"
}

# --- smart layer detection ----------------------------------------------------
BASE_BRANCH="${VERIFY_BASE:-2.55}"
merge_base="origin/${BASE_BRANCH}"
git rev-parse --verify --quiet "$merge_base" >/dev/null 2>&1 || merge_base="$BASE_BRANCH"
# phase13-review BLOCKING fix (test-lens finding): an unresolvable merge
# base must FAIL CLOSED, never silently empty the delta set. Before this
# guard, a shallow checkout with neither origin/2.55 nor 2.55 (the CI PR
# case — actions/checkout@v4 defaults to fetch-depth 1) or an uncontrolled
# local base made changed_files_for() return [] via swallowed git-diff
# errors, minting vacuous PASS rows for the format/ktlint delta ratchets
# ("no Kotlin sources in the change set") and pushing smart detection to
# the build layer. That is precisely the silent-skip doctrine violation
# this battery exists to prevent. Local runs and CI (once it sets
# VERIFY_BASE per the same-commit ci.yml change) both resolve the base;
# if NEITHER spelling exists, STOP LOUDLY and demand one.
if ! git rev-parse --verify --quiet "$merge_base" >/dev/null 2>&1; then
    printf 'VERIFY: FAILED — merge base %s unresolvable (%s or %s not found).\n' \
        "$BASE_BRANCH" "origin/${BASE_BRANCH}" "$BASE_BRANCH" >&2
    printf '        The delta-ratchet gates (format, ktlint) diff against this\n' >&2
    printf '        base; an empty base would mint false PASS rows. Fix: fetch the\n' >&2
    printf '        branch (git fetch origin %s) or set VERIFY_BASE to a resolvable\n' >&2
    printf '        ref (CI sets it explicitly since phase13).\n' "$BASE_BRANCH" >&2
    exit 1
fi

changed_files_for() { # union of committed, staged, unstaged, untracked changes
    { git diff --name-only "$merge_base"...HEAD 2>/dev/null
      git diff --name-only --cached 2>/dev/null
      git diff --name-only 2>/dev/null
      git ls-files --others --exclude-standard 2>/dev/null; } | sort -u
}

detect_layer() {
    local changed
    changed="$(changed_files_for)"
    # phase25: androidTest joins main/test in the full-layer net — the
    # release-layer drills are compiled against the app and an
    # androidTest-only change can break the build (they are not covered
    # by the unit gate's compilation pass).
    # phase35: src/debug joins the net — the Compose-floor demo's
    # @Preview wrapper lives there; debug-only code compiles into the
    # artifact the device gate installs, so it owes the same build+style
    # coverage as main.
    if echo "$changed" | grep -qE 'SMBSync2/src/(main|test|androidTest|debug)|SMBSync2/src/main/assets|SMBSync2/build.gradle|^build.gradle$|^settings.gradle$|^gradle\.properties$|^gradlew(\.bat)?$|^gradle/'; then
        echo full
    elif [ -n "$changed" ]; then
        echo static
    else
        echo build
    fi
}

if [ -z "$LAYER" ]; then
    LAYER="$(detect_layer)"
    printf 'smart layer detection: %s (base %s)\n' "$LAYER" "$merge_base"
fi

want() { # want <gate>
    case "$LAYER" in
        build)  [ "$1" = build ] ;;
        static) case "$1" in format|lint|libs|deps|strings|ktlint) return 0 ;; esac; return 1 ;;
        full)   return 0 ;;
    esac
}

# --- gates --------------------------------------------------------------------

run_format() {
    # Delta ratchet, not a whole-tree rule: the inherited codebase has
    # MIXED indentation (24 files use tabs legitimately). A whole-tree
    # tabs ban would demand mass churn; the honest gate is "no NEW tabs
    # in lines this change set ADDED". A touched file with only vintage
    # tabs (e.g. commented-out code) therefore stays green — what counts
    # is what the diff introduces. When a formatter is adopted
    # (roadmap Phase 2) this gate is replaced by it.
    # phase13: the net widened .java → .java|.kt — Kotlin files live under
    # src/main/java by decision (verify.sh layer detection + this gate
    # key on that path), and a .kt escaping the format net would be a
    # silent-skip doctrine violation (dossier: ".kt silently escapes").
    # phase35: src/debug joins the net (the @Preview wrapper lives there).
    local changed_files tabs
    changed_files="$(changed_files_for \
                      | grep -E '^SMBSync2/src/(main|test|androidTest|debug)/java/.*\.(java|kt)$' || true)"
    [ -n "$changed_files" ] || { record PASS format "no Java/Kotlin sources touched"; return 0; }
    local file offenders="" added
    while IFS= read -r file; do
        if git ls-files --error-unmatch "$file" >/dev/null 2>&1; then
            # Tracked: added lines across committed, staged, unstaged states.
            added="$({ git diff "$merge_base"...HEAD -- "$file" 2>/dev/null
                       git diff --cached -- "$file" 2>/dev/null
                       git diff -- "$file" 2>/dev/null; } \
                     | grep -E '^\+' | grep -vE '^\+\+\+' || true)"
        else
            # Untracked new file: every line is an added line.
            added="$(cat -- "$file" 2>/dev/null || true)"
        fi
        if printf '%s' "$added" | grep -qP '\t'; then
            offenders="${offenders}${file}
"
        fi
    done < <(printf '%s\n' "$changed_files")
    tabs="${offenders%"${offenders##*[![:space:]]}"}"
    if [ -n "$tabs" ]; then
        printf '%s\n' "$tabs" >"$OUT/format.log"
        record FAIL format "tab-indentation INTRODUCED in added lines (project convention is spaces; see .verify/format.log)"
    else
        : >"$OUT/format.log" # truncate stale evidence from earlier failed runs
        record PASS format "no tabs introduced in added lines ($(printf '%s\n' "$changed_files" | wc -l) changed files checked)"
    fi
}

run_lint() {
    if ! want lint; then return 0; fi
    # Independent of gradle's verdict: the committed baseline must EXIST —
    # a PR deleting the wiring or the file must never sail through on the
    # "lint green" alone (AGP creator-mode would silently WRITE one).
    if [ ! -s scripts/lint-baseline.xml ]; then
        record FAIL lint "committed baseline missing/empty (scripts/lint-baseline.xml) — run scripts/bootstrap-lint-baseline.sh and commit it"
        return 0
    fi
    if "${GRADLE[@]}" lintDebug >"$OUT/lint.log" 2>&1; then
        local res="SMBSync2/build/reports/lint-results-debug.xml"
        if [ ! -f "$res" ]; then
            record FAIL lint "lintDebug succeeded but no results XML at $res — treat as not verified"
            return 0
        fi
        # phase04 gate, belt and braces: gradle's native baseline fails
        # lintDebug on new error-severity findings (abortOnError at its
        # default), AND the gate itself asserts zero error-rank survivors
        # in the report — the results XML only contains issues the
        # baseline does NOT pin, so any Error/Fatal there is a finding
        # the ratchet owes an answer for. Counts are recorded for trend.
        local cur errs
        cur="$(grep -c '</issue>' "$res" 2>/dev/null || true)"
        [ -n "$cur" ] || cur=0
        printf 'issues: %s (post-baseline-filter)\n' "$cur" >"$OUT/lint-count.txt"
        errs="$(grep -B1 'severity="Error"\|severity="Fatal"' "$res" 2>/dev/null | grep -c 'severity=' || true)"
        [ -n "$errs" ] || errs=0
        if [ "$errs" -ne 0 ]; then
            record FAIL lint "$errs error-rank findings NOT covered by the committed baseline — fix them (regeneration is a reviewed decision)"
        else
            record PASS lint "lintDebug green: native baseline holds, zero error-rank survivors ($cur informational/warning entries recorded in post-filter report)"
        fi
    else
        if grep -qiE 'Aborting build since new baseline file was created|Created baseline file' "$OUT/lint.log"; then
            record FAIL lint "lintDebug ran in creator-mode — the committed baseline went missing mid-flight; investigate (scripts/bootstrap-lint-baseline.sh owns regeneration)"
        else
            record FAIL lint "lintDebug failed — new error-severity findings beyond the committed baseline, or lint infra failure — read .verify/lint.log"
        fi
    fi
}

run_libs() {
    if ! want libs; then return 0; fi
    # phase08 hard gate (doctor's BLOCKER row is advisory by design —
    # doctor always exits 0): a TRACKED keystore must fail the battery
    # itself. A committed signing key is an irreversible git-history
    # event; no softer failure mode is acceptable.
    local ks_tracked
    ks_tracked="$(git ls-files 2>/dev/null | grep -iE '\.(jks|keystore|pk8|pem|key|p12|pfx|bks)$' || true)"
    if [ -n "$ks_tracked" ]; then
        printf '%s\n' "$ks_tracked" >"$OUT/keystore-tracked.log"
        record FAIL libs "signing material is git-tracked (see .verify/keystore-tracked.log) — REMOVE FROM HISTORY (guidance: .audit/triage.md phase08 record)"
        return 0
    fi
    if [ ! -f "$FINGERPRINTS" ]; then
        record FAIL libs "missing $FINGERPRINTS — run scripts/update-lib-fingerprints.sh and commit it"
        return 0
    fi
    # phase24: the fingerprints gate is repurposed as an EMPTINESS/
    # ALLOWLIST assertion. The staged aar port (phases 17-23) is complete:
    # every binary that had a Maven successor moved to the resolved graph
    # (jcifs/metax phase10, zip4j/chardet phase23, bcprov THIS phase), the
    # Utilities aar is deleted, and libs/ holds only binaries with NO
    # usable Central artifact. The pin below is the exhaustive allowlist:
    # a name APPEARING here is a reviewed gate-maintenance decision with
    # rationale in the committing message; a name VANISHING from libs/
    # merely ratchets the pin down (edit it in the same commit). The gate
    # exists to catch silent binary re-introduction: a new jar in libs/
    # fails HERE even if scripts/update-lib-fingerprints.sh was re-run
    # (previously a regen in the same commit would have made ANY jar
    # legal — post-phase24 that convenience IS the vulnerability).
    #   MarkDownJ_0.4.jar — org.markdownj:markdownj Central artifact is
    #   POM-only; the commonmark-java swap is a phase33-or-Backlog
    #   decision (MISSION_V2 phase10/phase24 contract).
    local -a LIBS_ALLOWLIST=("MarkDownJ_0.4.jar")
    local allowed_regex
    allowed_regex="$(printf '|%s' "${LIBS_ALLOWLIST[@]}")"
    allowed_regex="${allowed_regex#|}"
    # Exact-membership check (NOT an ERE over names — a future allowlist
    # entry carrying regex metacharacters must not silently widen the
    # match): every line's name field must be a literal member of the
    # allowlist. Fingerprints lines are "<sha>  <name>" (LC_ALL=C
    # sha256sum + the shared sed contract).
    local libs_bad=0 libs_name
    while IFS= read -r libs_name; do
        [ -n "$libs_name" ] || continue
        local ok=0 n
        for n in "${LIBS_ALLOWLIST[@]}"; do
            [ "$libs_name" = "$n" ] && { ok=1; break; }
        done
        [ "$ok" = 1 ] || { libs_bad=1; break; }
    done < <(sed -E 's/^[0-9a-f]{64}  //' "$FINGERPRINTS" | grep -vE '^$' || true)
    if [ "$libs_bad" = 1 ]; then
        record FAIL libs "lib-fingerprints.txt names binaries OUTSIDE the phase24 allowlist (${allowed_regex//|/, }) — a new libs/ pin is a reviewed decision: keep the gate, justify in the commit, widen THIS pin deliberately (read the unmatched lines in .verify/libs.diff)"
        LC_ALL=C sha256sum SMBSync2/libs/* 2>/dev/null | sed 's#  .*/#  #' | sort >"$OUT/libs-current.txt" || true
        diff -u "$FINGERPRINTS" "$OUT/libs-current.txt" >"$OUT/libs.diff" || true
        return 0
    fi
    if LC_ALL=C sha256sum SMBSync2/libs/* 2>/dev/null | sed 's#  .*/#  #' | sort >"$OUT/libs-current.txt" \
       && diff -u "$FINGERPRINTS" "$OUT/libs-current.txt" >"$OUT/libs.diff"; then
        record PASS libs "libs/ holds ONLY the allowlisted binary(ies) (${allowed_regex//|/, }); fingerprints match; no signing material tracked (emptiness/allowlist posture since phase24 — silent binary re-introduction fails here)"
    else
        record FAIL libs "libs/*.jar fingerprint drift — read .verify/libs.diff (intentional change? update fingerprints in the SAME commit; the allowlist pin above must still hold)"
    fi
}

run_deps() {
    # phase10: the Maven-ised coords (org.codelibs:jcifs,
    # com.drewnoakes:metadata-extractor) live outside libs/, so the
    # fingerprints gate no longer covers them. Born from the review find
    # that metax's POM quietly pulled com.adobe.xmp into the dex.
    # Asserts: zero slf4j/adobe.xmp nodes, REQUIRED bcprov at the pinned
    # 1.87 (single node — phase24 jetifier-exit pin; its absence/
    # duplication/version drift fails), androidx.core floor 1.13.0
    # (phase12 reliance), third-party group allowlist ratchet
    # (scripts/dep-groups-allowlist.txt).
    if ! want deps; then return 0; fi
    if bash scripts/deps-gate.sh >"$OUT/deps-gate.stdout" 2>&1; then
        record PASS deps "resolved runtime graph green — forbidden groups absent, core >= 1.13.0, groups allowlisted (see .verify/deps-gate.log)"
    else
        record FAIL deps "resolved dependency graph FAILED — read .verify/deps-gate.log"
    fi
}

run_strings() {
    if ! want strings; then return 0; fi
    # phase09 S0 gate — upstream disabled MissingTranslation lint, so
    # this gate is the ONLY net catching locale drift. Report + verdict
    # land in .verify/strings-gate.log (the gate writes it in integrated
    # mode; --report-only prints to stdout only).
    if bash scripts/strings-gate.sh >"$OUT/strings-gate.stdout" 2>&1; then
        record PASS strings "S0 locale parity green — see .verify/strings-gate.log"
    else
        record FAIL strings "S0 locale parity FAILED — read .verify/strings-gate.log + .verify/strings-gate.stdout"
    fi
}

run_ktlint() {
    # phase13: ktlint delta-ratchet. Java-only house until now; new .kt
    # files must be born style-clean. Scoped to .kt files ADDED or
    # TOUCHED by this change set only (no mass churn over vintage Java).
    # Whole-tree ktlint + detekt-with-baseline are Backlog items; the
    # 3.0 cut graduates ktlint to full-tree.
    # No .baseline argument EVER: a style finding in NEW Kotlin code is
    # a finding to fix, not to pin. Fail-closed: missing/failed tooling
    # FAILS the gate — style verification never silently passes.
    # phase34a-review fix (build-lens finding): the net is widened to
    # the SAME 4-source-set scope as the format gate (main+test+
    # androidTest+debug .kt). Until phase34a the regex covered src/main
    # only, and the repo's first test-tree .kt (the resolver oracle)
    # walked through the style gate unaudited — the delta ratchet's whole
    # purpose (new Kotlin is born clean) silently skipped test Kotlin.
    # phase35: src/debug joins for the same reason (the @Preview wrapper).
    if ! want ktlint; then return 0; fi
    local kt_files
    kt_files="$(changed_files_for | grep -E '^SMBSync2/src/(main|test|androidTest|debug)/java/.*\.kt$' || true)"
    # (the per-path readability + empty-set guards live below, after the
    # tool acquisition, so the PASS row prints only after the file list
    # is validated element-by-element)
    # Tool acquisition is fail-closed and supply-chain-pinned: ktlint-cli
    # fat jar fetched on demand into .verify/tools/ (gitignored, cached
    # across runs); sha256 checked against the pin BELOW, never trusted
    # from the wire. A pre-placed jar at the pinned path still undergoes
    # the checksum check (unchanged file ⇒ same digest, near-zero cost).
    local ver="1.8.0"
    local jar_sha="369ad2b789f95a011f807e1fcb690ccef80bd7cd014fd139e73ae82dcc0baeab"
    local jar_url="https://repo1.maven.org/maven2/com/pinterest/ktlint/ktlint-cli/${ver}/ktlint-cli-${ver}-all.jar"
    local tools_dir="${OUT}/tools"
    local jar="${tools_dir}/ktlint-cli-${ver}-all.jar"
    mkdir -p "$tools_dir"
    if [ ! -f "$jar" ] || ! printf '%s  %s\n' "$jar_sha" "$jar" | sha256sum -c - >/dev/null 2>&1; then
        rm -f "$jar"
        if ! curl -fsSL -o "${jar}.part" "$jar_url" >"$OUT/ktlint-fetch.log" 2>&1; then
            rm -f "${jar}.part"
            record FAIL ktlint "ktlint-cli ${ver} download failed — read $OUT/ktlint-fetch.log (offline? the tool is sha256-pinned and cached under $tools_dir)"
            return 0
        fi
        if ! printf '%s  %s\n' "$jar_sha" "${jar}.part" | sha256sum -c - >"$OUT/ktlint-fetch.log" 2>&1; then
            rm -f "${jar}.part"
            record FAIL ktlint "ktlint-cli ${ver} sha256 MISMATCH — supply-chain guard tripped, read $OUT/ktlint-fetch.log"
            return 0
        fi
        mv -f "${jar}.part" "$jar"
        printf 'ktlint-cli %s fetched (sha256 verified against the in-script pin)\n' "$ver" >>"$OUT/ktlint-fetch.log"
    fi
    # phase13-review fix (security-lens finding): the file list flows into
    # ktlint's argv — it must be an ARRAY (one element per path, quoted),
    # never an unquoted string expansion. Word-splitting would let a
    # space-carrying path split in two, and a token-shaped hostile path
    # (e.g. "--baseline=...") would be parsed as a FLAG — empirically,
    # that flips a real finding to a silent exit-0 (suppressed PASS).
    # Git-derived paths can never mint flags once each is a discrete
    # quoted argv element. Existence is also asserted per path: ktlint
    # exits 0 on unreadable inputs, which would otherwise mint a PASS
    # row for files never linted (false assurance).
    local -a kt_args=()
    local p
    while IFS= read -r p; do
        [ -n "$p" ] || continue
        # phase38g: a deleted .kt file still appears in the change-set
        # name list; it has no content to lint, so skip it (not a
        # silent skip of a live file — a present-but-unreadable path
        # below still fails closed).
        if [ ! -e "$p" ]; then
            continue
        fi
        if [ ! -r "$p" ]; then
            printf 'ktlint target not readable: %s\n' "$p" >>"$OUT/ktlint.log"
            record FAIL ktlint "change-set .kt path exists in the diff but not readable on disk ($p) — investigate (deleted in-worktree? rename?)"
            return 0
        fi
        kt_args+=("$p")
    done < <(printf '%s\n' "$kt_files")
    [ "${#kt_args[@]}" -gt 0 ] || { record PASS ktlint "no Kotlin sources in the change set"; return 0; }
    if "${JAVA_HOME}/bin/java" -jar "$jar" --reporter=plain --relative --log-level=none \
            "${kt_args[@]}" >"$OUT/ktlint.log" 2>&1; then
        record PASS ktlint "ktlint ${ver} green on $(printf '%s\n' "$kt_files" | wc -l) changed .kt file(s) (delta ratchet; see .verify/ktlint.log)"
    else
        record FAIL ktlint "ktlint findings — read .verify/ktlint.log (delta ratchet: fix the finding, never pin a baseline for NEW Kotlin)"
    fi
}

run_build() {
    if ! want build; then return 0; fi
    if "${GRADLE[@]}" assembleDebug >"$OUT/build.log" 2>&1; then
        # phase25: the androidTest source set (release-layer drills)
        # compiles against the app module; without signing env or a
        # device, NO other gate ever compiles it — an androidTest-only
        # syntax error would be green everywhere but the local release
        # layer. Cheap compile hook, fail-closed (buildTypes release is
        # the variant testBuildType routes to; minify is NOT part of
        # compileReleaseAndroidTestSources).
        if ! "${GRADLE[@]}" :SMBSync2:compileReleaseAndroidTestSources >>"$OUT/build.log" 2>&1; then
            record FAIL build "assembleDebug green but androidTest sources FAILED to compile — read .verify/build.log (release-layer drill suite must stay compilable in every gate run)"
            return 0
        fi
        local apk="release/SMBSync2_debug.apk"
        if [ ! -f "$apk" ]; then
            record FAIL build "assembleDebug green but $apk MISSING — a passing build that produces no artifact is not verified"
            return 0
        fi
        # phase08 aapt2-badging pin — the anti-ride-along gate: the built
        # APK's own manifest must carry the pinned SDK levels. SDK changes
        # are their own phase (re-pinned deliberately in phases 27/28/29,
        # nowhere else); a bump riding any other step fails HERE.
        # NB aapt2's badging key spelling varies by build-tools vintage:
        # ≤34 prints `sdkVersion:'21'`, ≥35 prints `minSdkVersion:'21'` —
        # accept both (fail-closed either way: an unparseable line means
        # an empty value and a FAIL, never a false pass).
        local bt_dir aapt2 badging sdk_line t_sdk m_sdk
        bt_dir="$(ls -d "${ANDROID_HOME}"/build-tools/* 2>/dev/null | sort -V | tail -1)"
        aapt2="${bt_dir}/aapt2"
        if [ ! -x "$aapt2" ]; then
            record FAIL build "aapt2 not found under ${ANDROID_HOME}/build-tools — badging pin cannot run (gate must not silently pass)"
            return 0
        fi
        badging="$("$aapt2" dump badging "$apk" 2>"$OUT/badging.err")" \
            || { record FAIL build "aapt2 dump badging failed on $apk — read .verify/badging.err"; return 0; }
        # tolerate BOTH spellings: old sdkVersion:, new minSdkVersion:
        sdk_line="$(printf '%s\n' "$badging" | grep -E '^(minSdkVersion|sdkVersion|targetSdkVersion)' || true)"
        t_sdk="$(printf '%s\n' "$badging" | grep -E '^targetSdkVersion:' | grep -oE "[0-9]+" | head -1 || true)"
        m_sdk="$(printf '%s\n' "$badging" | grep -E '^(minSdkVersion|sdkVersion):' | grep -oE "[0-9]+" | head -1 || true)"
        printf 'aapt2 from: %s\n%s\n' "$bt_dir" "$sdk_line" >"$OUT/badging.txt"
        if [ "$t_sdk" != "$PINNED_TARGET_SDK" ] || [ "$m_sdk" != "$PINNED_MIN_SDK" ]; then
            record FAIL build "aapt2 badging drift: targetSdk=$t_sdk minSdk=$m_sdk, pinned ${PINNED_TARGET_SDK}/${PINNED_MIN_SDK} — SDK changes are their own phase (see .verify/badging.txt)"
        else
            record PASS build "assembleDebug green, $apk present, badging pin holds (targetSdk $t_sdk / minSdk $m_sdk)"
        fi
    else
        record FAIL build "assembleDebug failed — read .verify/build.log"
    fi
}

run_test() {
    if ! want test; then return 0; fi
    # testDebugUnitTest exists in AGP 4.2 even with no sources: it reports
    # NO-SOURCE for the test TASK ITSELF (other tasks' NO-SOURCE lines are
    # normal noise). Zero suites means "nothing verified" — fail honestly.
    # phase33-review: the persisted results XML is DELETED before the run.
    # The res-reading oracle family (phase29 codec-parity onward, the
    # phase33 theme/vector parity suites) reads src/main/res at execution
    # time, but res edits are NOT task inputs of testDebugUnitTest — a
    # res-only mutation between runs made the task come back UP-TO-DATE
    # and this gate then counted STALE green XML (proven empirically at
    # phase33c red-first replay). With the dir wiped, UP-TO-DATE leaves
    # no XML and the artifact assertion below FAILs loudly — silent-skip
    # protection, not a fake rerun.
    rm -rf "SMBSync2/build/test-results/testDebugUnitTest"
    if "${GRADLE[@]}" testDebugUnitTest >"$OUT/test.log" 2>&1; then
        if grep -qE ':SMBSync2:testDebugUnitTest NO-SOURCE' "$OUT/test.log"; then
            if [ "$ALLOW_NO_TESTS" = 1 ]; then
                record PASS test "NO TEST SOURCES (--allow-no-tests downgrade; a suite exists since phase07 — a NO-SOURCE run now means test sources were DELETED)"
            else
                record FAIL test "NO TEST SOURCES — zero suites verified. Add tests or pass --allow-no-tests consciously"
            fi
        else
            # Artifacts, not exit codes: assert results XML exists and at
            # least one test actually executed. (A suite that compiles but
            # runs zero tests — all-@Ignore, empty sourceSet — would
            # otherwise pass on exit code alone.)
            local results="SMBSync2/build/test-results/testDebugUnitTest"
            local ran failed skipped
            ran="$(grep -hoE 'tests="[0-9]+"' "$results"/*.xml 2>/dev/null \
                   | grep -oE '[0-9]+' | awk '{s+=$1} END {print s+0}')"
            failed="$(grep -hoE '(failures|errors)="[0-9]+"' "$results"/*.xml 2>/dev/null \
                     | grep -oE '[0-9]+' | awk '{s+=$1} END {print s+0}')"
            skipped="$(grep -hoE 'skipped="[0-9]+"' "$results"/*.xml 2>/dev/null \
                      | grep -oE '[0-9]+' | awk '{s+=$1} END {print s+0}')"
            if [ ! -d "$results" ] || [ -z "$(ls -A "$results" 2>/dev/null)" ]; then
                record FAIL test "no test-results XML in $results — tests never ran (silent skip = failure)"
            elif [ "$ran" -eq 0 ]; then
                record FAIL test "0 tests executed (results XML present but empty) — a suite that runs nothing verifies nothing"
            elif [ "$((ran - skipped))" -le 0 ]; then
                record FAIL test "all $ran tests skipped (@Ignore suite) — a suite that runs nothing verifies nothing"
            elif [ "$failed" -ne 0 ]; then
                record FAIL test "$failed test failures/errors — read $OUT/test.log"
            else
                record PASS test "unit tests green ($ran executed, $skipped skipped, 0 failures) — see .verify/test.log"
            fi
        fi
    else
        record FAIL test "testDebugUnitTest failed — read .verify/test.log"
    fi
}

run_device() {
    if ! want device; then return 0; fi
    if [ "${ALLOW_NO_DEVICE:-0}" = 1 ]; then
        record PASS device "consciously downgraded (--allow-no-device; CI has no emulator — local runs should not use it)"
        return 0
    fi
    local adb="${ANDROID_HOME}/platform-tools/adb"
    if [ ! -x "$adb" ]; then
        record FAIL device "no adb — device gate UNVERIFIED (connect a device or run --layer full knowing this)"
        return 0
    fi
    local dev
    dev="$("$adb" devices 2>/dev/null | awk 'NR>1 && $2=="device"{print $1}' | head -1)"
    if [ -z "$dev" ]; then
        record FAIL device "no connected device — UNVERIFIED (install/launch smoke not run)"
        return 0
    fi
    # phase25: survive a prior release-layer run on the same emulator —
    # `install -r` over a differently-SIGNED build dies with
    # INSTALL_FAILED_UPDATE_INCOMPATIBLE (the release layer signs with
    # the release key). Preserving the pre-phase25 semantics on the
    # common path: try in-place install -r FIRST (data-preserving on
    # every device, physical included); uninstall + fresh-install only
    # when the package manager reports the signature clash. The
    # ASSERTIONS below are untouched: install, launch, process-alive.
    # phase27 fix: multiple attached devices made bare `adb` die with
    # "more than one device/emulator" — every invocation now targets the
    # serial detected above ($dev). Gate assertions unchanged.
    if ! "$adb" -s "$dev" install -r release/SMBSync2_debug.apk >"$OUT/device.log" 2>&1; then
        if grep -q "UPDATE_INCOMPATIBLE" "$OUT/device.log"; then
            printf 'signature clash with installed build — uninstalling and reinstalling (app data is reset)\n' >>"$OUT/device.log"
            "$adb" -s "$dev" uninstall com.sentaroh.android.SMBSync2 >>"$OUT/device.log" 2>&1 || true
            if ! "$adb" -s "$dev" install -r release/SMBSync2_debug.apk >>"$OUT/device.log" 2>&1; then
                record FAIL device "reinstall after signature-clash uninstall FAILED — read .verify/device.log"
                return 0
            fi
        else
            record FAIL device "install -r failed for a non-signature reason — read .verify/device.log"
            return 0
        fi
    fi
    if sleep 3 \
       && "$adb" -s "$dev" shell monkey -p com.sentaroh.android.SMBSync2 -c android.intent.category.LAUNCHER 1 >>"$OUT/device.log" 2>&1; then
        sleep 2
        if "$adb" -s "$dev" shell pidof com.sentaroh.android.SMBSync2 >>"$OUT/device.log" 2>&1; then
            record PASS device "installed + launched on $dev (process alive)"
        else
            record FAIL device "launched but process not alive — crash on startup? read .verify/device.log"
        fi
    else
        record FAIL device "install/launch failed — read .verify/device.log"
    fi
}

run_release() {
    # phase08 release layer. Honours the want() matrix so it runs in the
    # full layer (and never in build/static). Env-configured =>
    # assembleRelease + apksigner assertions; not configured => a
    # clearly-labelled SKIP row (recorded downgrade, never silent — and
    # distinguishable at a glance from a PASS, so absence is never
    # mistaken for verification).
    # phase25: the layer grew the R8 rows — assembleRelease is now the
    # MINIFYING build (minifyEnabled+shrinkResources, release-only), and
    # the layer additionally runs the minified-APK device rows
    # (install/launch smoke + on-device crypto/sync drills) that R8
    # breakage hides from unit gates. Extensions only: the phase08
    # apksigner v1/v2/v3 + cert!=debug assertions are untouched.
    if ! want release; then return 0; fi
    # Readiness predicate mirrors build.gradle EXACTLY: non-blank
    # KEYSTORE and KEY_ALIAS, merely-present (possibly blank) passwords.
    # Any divergence would let gradle sign a release the gate then SKIPs
    # (or vice versa) — the two layers must agree about "ready".
    if [ -z "${SMBSYNC2_KEYSTORE:-}" ] || [ -z "${SMBSYNC2_KEY_ALIAS:-}" ] \
       || [ -z "${SMBSYNC2_KEYSTORE_PASSWORD+x}" ] || [ -z "${SMBSYNC2_KEY_PASSWORD+x}" ]; then
        record SKIP release "signing env not configured (set SMBSYNC2_KEYSTORE/_PASSWORD, SMBSYNC2_KEY_ALIAS/_PASSWORD to enable the release signing layer) — recorded downgrade, not silent"
        return 0
    fi
    # Refuse to even start when the configured keystore file is missing —
    # clearer than a gradle password-prompt hang deep in the build log.
    if [ ! -f "${SMBSYNC2_KEYSTORE}" ]; then
        record FAIL release "SMBSYNC2_KEYSTORE points at a nonexistent file — signing env misconfigured"
        return 0
    fi
    # The keystore must live OUTSIDE the repo: an in-repo keystore is a
    # `git add -A` away from history (and extensionless files slip past
    # .gitignore patterns). Documented posture made mechanical.
    local repo_top ks_real
    repo_top="$(git rev-parse --show-toplevel 2>/dev/null || pwd)"
    ks_real="$(cd "$(dirname "${SMBSYNC2_KEYSTORE}")" && pwd)/$(basename "${SMBSYNC2_KEYSTORE}")"
    case "$ks_real" in
        "$repo_top"|"$repo_top"/*)
            record FAIL release "SMBSYNC2_KEYSTORE resolves INSIDE the repo ($ks_real) — keystores live outside the repo (see .audit/triage.md phase08 record)"
            return 0
            ;;
    esac
    if ! "${GRADLE[@]}" assembleRelease >"$OUT/release-build.log" 2>&1; then
        record FAIL release "assembleRelease failed — read .verify/release-build.log (values of signing env vars are never logged)"
        return 0
    fi
    # Locate the artifact AUTHORITATIVELY via output-metadata.json (gradle
    # refreshes it on every packageRelease; mtime-globbing can pick stale
    # differently-named leftovers after an UP-TO-DATE no-op build).
    local outdir="SMBSync2/build/outputs/apk/release"
    local meta="${outdir}/output-metadata.json"
    local apk=""
    if [ -f "$meta" ]; then
        apk="${outdir}/$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["elements"][0]["outputFile"])' "$meta" 2>/dev/null || true)"
    fi
    if [ -z "$apk" ] || [ ! -f "$apk" ]; then
        record FAIL release "assembleRelease green but output-metadata.json unreadable or its APK missing under $outdir — artifact not verified"
        return 0
    fi
    printf 'artifact: %s\n' "$(basename "$apk")" >"$OUT/release-apksigner.log"
    local bt_dir apksigner out
    bt_dir="$(ls -d "${ANDROID_HOME}"/build-tools/* 2>/dev/null | sort -V | tail -1)"
    apksigner="${bt_dir}/apksigner"
    printf 'apksigner from: %s\n' "$bt_dir" >>"$OUT/release-apksigner.log"
    if [ ! -x "$apksigner" ]; then
        record FAIL release "apksigner not found under ${ANDROID_HOME}/build-tools — release layer cannot run (gate must not silently pass)"
        return 0
    fi
    # Assert: signed at all, v1+v2+v3 present, signer NOT the Android Debug
    # cert. --verbose prints "Verified using vN scheme ...: true/false";
    # --print-certs prints "Signer #N certificate DN: CN=...". The debug-cert
    # DN is the canonical marker. NEVER echo signing env values; only the
    # sanitised apksigner output lands in .verify/.
    out="$("$apksigner" verify --verbose --print-certs "$apk" 2>&1)"
    # Log-append WITHOUT a pipefail-sensitive if: `head` closing the pipe
    # early would turn a good run into a spurious FAIL. The substantive
    # checks below all grep the full in-memory output anyway.
    printf '%s\n' "$out" | head -60 >>"$OUT/release-apksigner.log" || true
    if ! printf '%s\n' "$out" | grep -q '^Verifies$'; then
        record FAIL release "apksigner verify: APK NOT verified as correctly signed — read .verify/release-apksigner.log"
        return 0
    fi
    local s
    for s in v1 v2 v3; do
        if ! printf '%s\n' "$out" | grep -qE "^Verified using ${s} scheme .*: *true"; then
            record FAIL release "apksigner: ${s} scheme signature MISSING (minSdk 21 needs v1 for API 21-23 installs) — read .verify/release-apksigner.log"
            return 0
        fi
    done
    if printf '%s\n' "$out" | grep -q 'CN=Android Debug'; then
        record FAIL release "release APK signed with the ANDROID DEBUG cert — a debug-signed release bricks update-in-place; configure the release keystore"
        return 0
    fi
    record PASS release "assembleRelease + apksigner green: v1+v2+v3 present, non-debug signer cert — see .verify/release-apksigner.log"

    # --- phase25 R8 rows (gate EXTENSIONS; the assertions above are the
    # untouched phase08 set). All rows assert on ARTIFACTS: the mapping
    # file, the dex census inside the built APK, the install/launch
    # state, and the instrumentation results XML. ---
    local mapping="SMBSync2/build/outputs/mapping/release/mapping.txt"
    if [ ! -s "$mapping" ]; then
        record FAIL release "R8 ran but mapping.txt missing/empty at $mapping — minification not evidenced (a release build without its mapping is not a verified minified release)"
        return 0
    fi
    printf 'mapping.txt: %s lines\n' "$(wc -l <"$mapping")" >"$OUT/release-r8.log"
    # Minification evidence: the APK's dex census vs the app class count.
    # dexdump of a multi-dex release takes ~seconds; the witness rows:
    #   (1) EncryptUtil survived WITH its CipherParms inner class (the
    #       fixture decrypt's engine — kept by rule);
    #   (2) the shipped BC registry survived (>=1 $Mappings classes in
    #       dex; a -keepnames-only build ships ZERO and the SMB1/NTLM
    #       MD4 path dies — phase25 red-first evidence);
    #   (3) some obfuscation actually HAPPENED (renamed classes present)
    #       — proves minifyEnabled is truly on, not silently defeated.
    local dexdump="$bt_dir/dexdump"
    local dex_r8=0
    if [ ! -x "$dexdump" ]; then
        record FAIL release "dexdump not found under $bt_dir — dex census cannot run (gate must not silently pass)"
        return 0
    fi
    "$dexdump" "$apk" >"$OUT/release-dexdump.txt" 2>/dev/null
    if grep -q "Class descriptor.*com/sentaroh/android/Utilities/EncryptUtil" "$OUT/release-dexdump.txt" \
       && grep -q "EncryptUtil\$CipherParms" "$OUT/release-dexdump.txt"; then :; else
        record FAIL release "EncryptUtil(+CipherParms) not found in release dex — R8 removed the v9 crypto engine despite keep rules"
        return 0
    fi
    dex_r8="$(grep -cE "Class descriptor.*bouncycastle.*\\\$Mappings" "$OUT/release-dexdump.txt" || true)"
    printf 'bouncycastle $Mappings registry classes in dex: %s\n' "$dex_r8" >>"$OUT/release-r8.log"
    if [ "${dex_r8:-0}" -lt 1 ]; then
        record FAIL release "ZERO bouncycastle \$Mappings registry classes in the release dex — the shipped BC provider's reflective registry was shrunk away (keepnames is not enough; SMB1/NTLM MD4 + provider-scoped queries die) — read .verify/release-r8.log"
        return 0
    fi
    # Obfuscation actually HAPPENED: count mapping CLASS lines (column
    # 0; members are indented) whose mapped name differs from the
    # original (kept classes map identically; renamed ones do not). R8
    # keeps package names by default, so the witness is identity
    # comparison, not short-name matching.
    local renamed=0
    renamed="$(awk '/^[^ ].* -> / {
        orig=$0; sub(/ ->.*/, "", orig);
        mapd=$0; sub(/.* -> /, "", mapd); sub(/:.*/, "", mapd);
        if (orig != mapd) c++
    } END {print c+0}' "$mapping")"
    printf 'obfuscated (renamed) mappings: %s\n' "$renamed" >>"$OUT/release-r8.log"
    if [ "${renamed:-0}" -lt 1 ]; then
        record FAIL release "mapping.txt shows ZERO renamed classes — minifyEnabled is not in effect (this layer exists to gate the MINIFIED release; an unminified pass-through is a configuration regression)"
        return 0
    fi

    # --- minified-APK device rows (the plan: "R8 breakage hides from
    # unit gates"). Without an attached device these rows report FAIL
    # honestly — the release layer is LOCAL-only (CI runs
    # --allow-no-device and skips this layer entirely because it runs it
    # only with signing env configured).
    local adb="${ANDROID_HOME}/platform-tools/adb"
    if [ ! -x "$adb" ]; then
        record FAIL release "no adb — minified-APK device rows UNVERIFIED (R8 smoke + crypto drills not run)"
        return 0
    fi
    local dev
    dev="$("$adb" devices 2>/dev/null | awk 'NR>1 && $2=="device"{print $1}' | head -1)"
    if [ -z "$dev" ]; then
        record FAIL release "no connected device — minified-APK device rows UNVERIFIED (install/launch smoke + crypto/sync drills not run)"
        return 0
    fi
    # Signature continuity: the emulator usually carries the DEBUG-signed
    # build from the everyday device gate; installing the release-signed
    # minified APK over it fails UPDATE_INCOMPATIBLE. Uninstall BOTH
    # packages first (the app + its androidTest sibling), then install.
    # phase27 fix: same multi-device targeting as the device gate —
    # every adb call pinned to the detected serial ($dev).
    "$adb" -s "$dev" uninstall com.sentaroh.android.SMBSync2 >/dev/null 2>&1 || true
    "$adb" -s "$dev" uninstall com.sentaroh.android.SMBSync2.test >/dev/null 2>&1 || true
    if ! "$adb" -s "$dev" install -r "$apk" >"$OUT/release-device.log" 2>&1; then
        record FAIL release "minified release APK FAILED to install on $dev — read .verify/release-device.log"
        return 0
    fi
    "$adb" -s "$dev" shell monkey -p com.sentaroh.android.SMBSync2 -c android.intent.category.LAUNCHER 1 >>"$OUT/release-device.log" 2>&1 || true
    sleep 4
    if ! "$adb" -s "$dev" shell pidof com.sentaroh.android.SMBSync2 >>"$OUT/release-device.log" 2>&1; then
        record FAIL release "minified release APK launched but process NOT alive on $dev — R8-stripped startup path? read .verify/release-device.log (+logcat)"
        return 0
    fi
    printf 'minified APK install+launch smoke green on %s (process alive)\n' "$dev" >>"$OUT/release-device.log"
    record PASS release "minified release smoke on $dev: installed (release cert), launched, process alive (see .verify/release-device.log)"

    # On-device crypto + sync drills: connectedReleaseAndroidTest runs
    # the ReleaseCryptoProbe (committed v9 fixture decrypt + shipped-
    # provider MD4 — the BC-registry-survived proof) and the
    # ReleaseSyncDrill (local-to-local COPY through the real engine +
    # KeyStore-keyed v9 profile write). Assertions below read the
    # results XML (artifacts, not exit codes).
    # phase27 multi-device note: ANDROID_SERIAL pins the instrumentation
    # deployment to the SAME $dev asserted above (connected* otherwise
    # runs on every attached device; the XML counting below already
    # handles per-device files, but a release APK is not installed on
    # the sibling emulators — pinning avoids device-selection flake).
    if ! ANDROID_SERIAL="$dev" "${GRADLE[@]}" :SMBSync2:connectedReleaseAndroidTest >"$OUT/release-instr.log" 2>&1; then
        record FAIL release "connectedReleaseAndroidTest failed on the minified build — read .verify/release-instr.log + SMBSync2/build/outputs/androidTest-results/"
        return 0
    fi
    # Results XML must be FRESH: both find paths carry -newer against
    # the release-build log written moments before the gradle run (a
    # stale-XML fallback with no recency bound could latch a previous
    # run's green — the exact anti-pattern the phase08 artifact lookup
    # documents rejecting for the APK). ALL fresh XMLs are counted and
    # inventories (connectedReleaseAndroidTest writes one per attached
    # device — a future multi-device setup must not let a sibling
    # device's red hide behind head -1; with the current single
    # emulator this is behaviour-identical).
    local result_xmls
    result_xmls="$(find SMBSync2/build/outputs/androidTest-results -name 'TEST-*.xml' -newer "$OUT/release-build.log" 2>/dev/null || true)"
    if [ -z "$result_xmls" ]; then
        record FAIL release "instrumentation green but no FRESH results XML under SMBSync2/build/outputs/androidTest-results/ (newer than .verify/release-build.log) — a previous run's stale XML is not evidence"
        return 0
    fi
    # Counted like the unit gate: failures AND errors both fail, and an
    # all-skipped run verifies nothing.
    local i_tests i_fail i_err i_skip
    i_tests="$(printf '%s\n' "$result_xmls" | while IFS= read -r f; do [ -f "$f" ] && grep -oE 'tests="[0-9]+"' "$f"; done | grep -oE '[0-9]+' | awk '{s+=$1} END {print s+0}')"
    i_fail="$(printf '%s\n' "$result_xmls" | while IFS= read -r f; do [ -f "$f" ] && grep -oE 'failures="[0-9]+"' "$f"; done | grep -oE '[0-9]+' | awk '{s+=$1} END {print s+0}')"
    i_err="$(printf '%s\n' "$result_xmls" | while IFS= read -r f; do [ -f "$f" ] && grep -oE 'errors="[0-9]+"' "$f"; done | grep -oE '[0-9]+' | awk '{s+=$1} END {print s+0}')"
    i_skip="$(printf '%s\n' "$result_xmls" | while IFS= read -r f; do [ -f "$f" ] && grep -oE 'skipped="[0-9]+"' "$f"; done | grep -oE '[0-9]+' | awk '{s+=$1} END {print s+0}')"
    printf 'instrumentation results: %s tests, %s failures, %s errors, %s skipped (%s file(s))\n' "$i_tests" "$i_fail" "$i_err" "$i_skip" "$(printf '%s\n' "$result_xmls" | grep -c .)" >>"$OUT/release-instr.log"
    if [ "$i_tests" -eq 0 ] || [ "$i_fail" -ne 0 ] || [ "$i_err" -ne 0 ]; then
        record FAIL release "on-device release drills: $i_fail failure(s), $i_err error(s) of $i_tests tests (v9 fixture decrypt / shipped-BC MD4 / local-to-local sync) — read .verify/release-instr.log"
        return 0
    fi
    if [ "$((i_tests - i_skip))" -le 0 ]; then
        record FAIL release "all $i_tests instrumentation tests skipped — a suite that runs nothing verifies nothing (mirror of the unit gate's all-skipped rejection)"
        return 0
    fi
    # Inventory: all load-bearing rows must have actually run — a
    # silently-vanished drill (deleted/skipped method) must not ride a
    # 4-of-5 green. MD4 is the shipped-BC proof; v9-decrypt the fixture
    # proof; local-sync the engine proof; the three ReleaseCredentialDrill
    # rows are the phase26 migration-matrix rows (v9->v10 migration +
    # safety copy, per-tier marker-routed wrap/unwrap + stranding check,
    # cross-engine version-prefix routing). Searched across ALL fresh
    # XMLs (per-device) WITHOUT a pipefail-hazardous early exit (see the
    # apksigner log-append note above for the same head-closes-pipe
    # trap): the heredoc-fed loop breaks instead, and no pipe is closed
    # mid-write.
    local drill found_xml
    for drill in localToLocalSync_completesOnMinifiedBuild \
                 committedV9Fixtures_decryptOnDevice \
                 jcifsUtilCrypto_getMd4_throughShippedProvider \
                 v9ProfileUpgrade_migratesToV10KeepingV9SafetyCopy \
                 perTierWrapUnwrap_rotatesUnderMarkerRoutedPadding \
                 crossEngineRouting_versionPrefixOnly \
                 exportImportRoundTrip_bothFormats \
                 appPasswordPrf_adaptsPerTierAndVerifies; do
        found_xml=0
        while IFS= read -r f; do
            if [ -f "$f" ] && grep -q "$drill" "$f"; then found_xml=1; break; fi
        done <<__DRILLS__
$result_xmls
__DRILLS__
        if [ "$found_xml" != 1 ]; then
            record FAIL release "drill inventory incomplete in the fresh results XML(s) — '$drill' must have run (v9-decrypt / shipped-BC MD4 / local-sync / phase26 migration-matrix / phase26-review app-password PRF tier row)"
            return 0
        fi
    done
    record PASS release "on-device release drills green on $dev: $i_tests executed, 0 failures (v9 committed-fixture decrypt + shipped-provider MD4 + local-to-local sync + phase26 v9->v10 migration/per-tier wrap/cross-engine routing/app-password PRF tier row all inside the MINIFIED app) — see .verify/release-instr.log"
}

# --- run ----------------------------------------------------------------------
RUN_ORDER=(format lint libs deps strings ktlint build test device release)
# format is cheap; run it always, others respect the layer matrix.
for g in "${RUN_ORDER[@]}"; do
    [ "$g" = format ] || want "$g" || continue
    if [ "$FAILED" = 1 ] && [ "$KEEP_GOING" = 0 ]; then
        printf 'SKIP %-8s (earlier gate failed; use --keep-going to run all)\n' "$g"
        continue
    fi
    "run_$g"
done

echo
if [ "$FAILED" = 0 ]; then
    # A SKIP row never fails the battery (absence of the release layer
    # without signing secrets is CI's configured posture, not a defect)
    # but is disclosed in the summary so a green can't hide it.
    if [ "${SKIPPED:-0}" -gt 0 ]; then
        echo "VERIFY: ALL GREEN (layer: $LAYER) — ${SKIPPED} gate(s) SKIPped, see rows above"
    else
        echo "VERIFY: ALL GREEN (layer: $LAYER)"
    fi
else
    echo "VERIFY: FAILED (layer: $LAYER) — logs in $OUT/"
fi
exit "$FAILED"
