# Phase 22 red-first evidence — widget + stray cluster oracles

Oracle doctrine (MISSION_V2 test posture): every behaviour-freeze oracle
observed RED against a deliberate mutation BEFORE the port landed, with
retained artifacts. Raw evidence: `.verify/phase22/red-first/` (gitignored
by design; this tracked copy documents the run). The XMLs in that dir are
the gradle-produced JUnit results of the MUTATED run — the mutants were
placed in the TEST source set as same-FQCN sources
(`SMBSync2/src/test/java/com/sentaroh/android/Utilities[/TreeFilelist, /ContextMenu]/…`),
which javac orders ahead of the aar on the unit-test classpath (the
phase18 technique, reused exactly), then removed (worktree clean of them
— `git status` shows only the oracle + census additions).

## Baseline (GREEN on the live aar, before any mutation)

35 tests across 4 new classes:
- TreeFilelistItemTest 10/10 green
- ShellCommandUtilTest 6/6 (2 su-probes skipped via Assume on this host,
  which HAS /usr/bin/su — the no-root branch is only pinnable on hosts
  without an `su`; honestly disclosed, not silently green)
- CustomContextMenuSurfaceTest 9/9 green
- WidgetStrayClusterShapeTest 10/10 green

Live-oracle corrections found during baselining (the suite earning its
keep BEFORE any port): the aar counts differ from the census prose —
NonWordwrap twins carry 7 declared fields (6 instance + static slf4j
log), ContentProviderUtil carries 1 (its static log), the adapter has
NO isSubDirLoaded/setSubDirLoaded (item-side only), NonWordwrapButton
extends Button DIRECTLY (not TextView). Census corrected in the same
change; these were my census-prose errors, not aar surprises.

## Mutant set (4 shadow sources + 1 dependency copy)

| mutant | mutation | targeted tests | observed |
|---|---|---|---|
| TreeFilelistItem (test-set shadow) | setChecked(true) no longer clears triState; compareTo tie-break sign flipped | setCheckedTrueClearsTriStateTheAarWay, comparableBreaksPathTiesOnFileNameIgnoringCase | 2/10 RED exactly (XML retained) |
| ShellCommandUtil (test-set shadow) | trailing "\n" suffixing dropped in executeShellCommand accumulation | executeShellCommandCapturesStdoutWithTrailingNewline, …JoinsMultiLineStdoutVerbatim, …CapturesStderrToo | 3/6 RED (2 Assume-skips stay skipped; emptyOutput pin NOT red — it passes under the mutant too: empty-string output is insensitive to the suffix; honestly reported as never-red) |
| NsdSmbNameResolution (test-set shadow) | SMB_SERVICE_TYPE "_smb._tcp." → "_smb._tcp" (trailing dot dropped) | nsdServiceTypeIsTheFullyQualifiedSmbType | RED |
| CustomContextMenu (test-set shadow, with verbatim CustomContextMenuItem dependency copy) | addMenuItem(int,int) overload removed | menuBuilderHasTheSixAddMenuItemOverloads | RED |

Gradle red run: 9 failures across the 4 suites (TEST-*.xml in
.verify/phase22/red-first/) — 7 TARGETED (2+3+1+1 per the table) + 2
COLLATERAL from the coarse-shadow nature of two mutants: the NSD and
CustomContextMenu test-set shadows were hand-stubbed minimum sources
(only the pin-relevant members), so unrelated surface pins
(nsdListenerNestKeepsTheFrozenDiscoveryShape — NoSuchFieldException:
discoveryListener; menuBuilderCtorTakesResourcesAndSupportFragmentManager
— NoSuchMethodException on the stub's ctor) also went red. Post-landing
test-review correction: those 2 reds prove the SHADOWING mechanism (the
test classpath picked the mutant over the aar), not the specific
constant/overload pins; the targeted reds the table names are the
mutations' own pins. Notes amended; retained XMLs unchanged.

## Never-red pins (honestly reported)

- ShellCommandUtilTest.executeShellCommandEmptyOutputIsEmptyString:
  mutation-insensitive (empty output has no newline to drop).
- All ShellCommandUtilTest su-branch tests: host-gated (Assume), so
  never-red on THIS host; red pinnable only on su-less hosts.
- Shape-test pins that assert SURFACE (ctors/methods present): they go
  red if the port drops/renames members (the CustomContextMenu overload
  mutant proved the mechanism), but surface tests cannot catch
  behavioural drift inside method bodies — that is what the member-diff
  (ldc/invoke multisets) covers, plus device smoke.

## Post-port obligation

After the port lands, the same 35 tests must stay green against the
in-repo source classes (the aar defs stripped); the member-diff
(notes/phase22-clsdiff run) must show zero divergence modulo the
recorded equivalence families.
