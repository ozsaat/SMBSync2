---
name: verify-change
description: Run the definition-of-done gate battery for the current SMBSync2 change set — smart layer detection, build/lint/libs/test gates, PASS/FAIL with logs in .verify/, silent-skip protection. Use after finishing any code change, before committing, or when asked to verify/test/build the work.
---

# Verify a change — the executable DoD

Everything below is `scripts/verify.sh` (`make verify`). Its output is one
PASS/FAIL line per gate; logs and artifacts land in `.verify/` for
read-back. CI runs the same battery via `.github/workflows/ci.yml`.

## How to run it

```bash
make verify                              # smart: gates chosen by what changed
make verify ARGS="--layer build"          # build gate only (format always runs)
make verify ARGS="--layer static"         # format + lint + libs + deps + strings + ktlint (no build)
make verify ARGS="--layer full"           # everything incl. test + device
make verify ARGS="--keep-going"           # run all applicable gates, report all
make verify ARGS="--allow-no-tests"       # conscious downgrade while test debt exists
VERIFY_BASE=<branch> make verify          # change the diff base for smart mode
```

## Smart layer detection

Classifies the change set vs `VERIFY_BASE` (default `origin/2.55` → `2.55`)
as the union of committed diff, staged, uncommitted modifications, and
untracked files: `full` if app sources/resources/test sources/assets/build
files moved; `static` for everything else; `build` when nothing changed
(still proves the baseline). Since phase13 the merge base must RESOLVE —
an unresolvable base aborts the battery (exit 1) rather than diffing an
empty set, so the delta ratchets (format/ktlint) can never mint vacuous
PASS rows; CI exports VERIFY_BASE accordingly (pre-push SHA or 2.55).

## Gate table

| Gate    | Failure means                                             | First response                                                       |
| ------- | --------------------------------------------------------- | -------------------------------------------------------------------- |
| format  | tab-indentation in lines ADDED by the change set              | fix the added lines (`.verify/format.log` lists offenders); vintage tabs in pre-existing lines are grandfathered until formatter adoption |
| lint    | `lintDebug` failed or issue count grew past the pinned baseline | read `.verify/lint.log`; fix the finding, never the config          |
| build   | `assembleDebug` failed, the APK artifact is missing, or aapt2 badging drift (targetSdk/minSdk off the pinned 29/21) | read `.verify/build.log` + `.verify/badging.txt`; SDK bumps are their own phase (re-pinned only in phases 27/28/29) |
| libs    | `SMBSync2/libs/*` fingerprints drifted (4 files() pins)  | intentional? update `scripts/lib-fingerprints.txt` in the SAME commit |
| deps    | resolved runtime graph: a forbidden group (slf4j/bouncycastle/adobe.xmp) appeared, androidx.core dropped below 1.13.0, or an unlisted third-party group entered | read `.verify/deps-gate.log`; exclude the dependency or add the group to `scripts/dep-groups-allowlist.txt` as a reviewed same-commit decision |
| strings | S0 locale drift: a name missing/extra in a locale, placeholder multiset differs, an .md/.png pointer doesn't resolve, or the orphan set diverged from `scripts/strings-orphan-allowlist.txt` | run `bash scripts/strings-gate.sh --report-only`; fix the locale file — never widen the allowlist without rationale in the same commit |
| ktlint   | style findings in a `.kt` file added/touched by the change set (ktlint-cli 1.8.0, delta ratchet — new Kotlin is born clean) | read `.verify/ktlint.log`; fix the finding — never pin a baseline for NEW Kotlin. Merge base unresolvable = hard FAIL (no vacuous PASS; CI sets VERIFY_BASE) |
| test    | zero test suites exist, zero tests ran, or tests failed    | read `.verify/test.log`; a NO-SOURCE run fails unless `--allow-no-tests` (LOCAL conscious downgrade only) |
| device  | no adb device connected (UNVERIFIED)                      | connect a device, or accept the gap explicitly — it is never silently green |
| release | full layer only: `assembleRelease` failed, or apksigner finds a missing v1/v2/v3 scheme or a debug cert — SKIPs (battery stays green) when the four SMBSYNC2_* signing env vars are unset | export the signing env; the SKIP row is a recorded downgrade, never silent |

## Doctrine (ported from the harness school)

- **An attempt may be wrong; it may not ship until it isn't.** Loop until
  the gates pass. Never weaken a gate to get green — fix the finding or
  triage it in writing.
- **Artifacts, not claims.** A green log line is not success: the built APK
  must exist at `release/SMBSync2_debug.apk`; lint must have actually
  produced its results XML. verify.sh asserts the artifacts.
- **Silent skip = failure.** A gate that cannot run (no device, no tests)
  reports UNVERIFIED and fails — that honesty is the whole point. The
  `--allow-no-tests` flag exists as a LOCAL *conscious* downgrade escape
  hatch only; the first suite landed in phase07 and CI no longer passes
  the flag — never re-add it to CI (a NO-SOURCE run must fail there).
  The ONE sanctioned non-failing skip is the release gate's SKIP row
  (signing env unset — CI's permanent posture): it is a labelled
  downgrade row disclosed in the summary, never a green PASS.

## When a change completes

1. `make verify` (smart). Fix everything it flags; re-run all gates, not
   just the failing one.
2. Cross-check the change's own acceptance criteria manually (rendered UI,
   sync behaviour) — the gates prove buildability and hygiene; behaviour
   still needs eyes on device/emulator when touched.
3. For UI/behaviour changes, run the device gate with an emulator attached:
   `make verify ARGS="--layer full"` with a booted emulator counts as the
   smoke test.
