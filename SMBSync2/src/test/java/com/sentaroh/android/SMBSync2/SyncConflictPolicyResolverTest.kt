@file:Suppress("ktlint:standard:package-name")

package com.sentaroh.android.SMBSync2

import com.sentaroh.smbsync2.sync.FileLastModifiedTime
import com.sentaroh.smbsync2.sync.SyncConflictPolicyResolver
import com.sentaroh.smbsync2.sync.SyncThreadSyncZip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

// phase34d: zipEntryName is a pure seam pinned here (widened to public in
// phase36 when the engine cluster moved to com.sentaroh.smbsync2.sync).

/**
 * phase34 oracle for the conflict-policy ladder, written and observed
 * RED-FIRST (against deliberately mutated resolver variants) BEFORE
 * the engine adapters wire onto it (MISSION_V3: oracle-first, pure
 * logic over (collides?, sizeA, sizeB, bookkeeping-hit, attempted
 * suffixes)).
 *
 * Mutation replays performed (union of BOTH rounds; each observed red
 * before restoring the landed resolver; restore diff-verified):
 * Round 1 (authoring-debug round — the oracle caught 3 wrong test
 * expectations, which is teeth, not noise):
 * - zero-limit bulkAutoSkip was ENABLED at 0 (limit>=0) -> zero-disables row red
 * - a row conflated adjudicate-level and ladder-level decisions -> red
 * - a malformed string assert -> red
 * Round 2 (mutant red-first evidence, 7 mutants):
 * - ask-always-blocks: ASK mapped straight to AskUser regardless of
 *   foreground -> manualAsk_fallsBackInBackground red
 * - tracked-is-conflict: tracked made a conflict -> tracked row red
 * - no-size-skip: size-equal skip removed -> size rows red
 * - no-exhaust-guard: attempt >= MAX_RETRY guard removed ->
 *   retryExhausted red
 * - suffix-at-end: suffix appended at the end ->
 *   extension rows red
 * - candidate-size-skip-removed: candidate size-equal skip removed ->
 *   candidate_collidingSameSizeSkips red
 * - tracked-slot-not-reusable: candidateTracked ignored ->
 *   candidate_trackedSlotPlaces red
 * - bulk-off-by-one: >= replaced by > -> threshold row red
 */
class SyncConflictPolicyResolverTest {
    @Test
    fun policy_valuesWireStringsAreStable() {
        assertEquals("OW", SyncConflictPolicyResolver.CONFLICT_POLICY_VALUE_OVERWRITE)
        assertEquals("ASK", SyncConflictPolicyResolver.CONFLICT_POLICY_VALUE_ASK)
        assertEquals("KB", SyncConflictPolicyResolver.CONFLICT_POLICY_VALUE_KEEP_BOTH)
    }

    @Test
    fun adjudicate_defaultTaskIsByteIdenticalSemantics() {
        // Absence-of-field (pre-phase34 task lists) and unknown values
        // degrade to plain overwrite — the regression-class guarantee.
        assertEquals(
            SyncConflictPolicyResolver.Effective.OVERWRITE_NORMAL,
            SyncConflictPolicyResolver.adjudicate("", true),
        )
        assertEquals(
            SyncConflictPolicyResolver.Effective.OVERWRITE_NORMAL,
            SyncConflictPolicyResolver.adjudicate("OW", false),
        )
        assertEquals(
            SyncConflictPolicyResolver.Effective.OVERWRITE_NORMAL,
            SyncConflictPolicyResolver.adjudicate("OW", true),
        )
        // Defensive: garbage never invents behaviour
        assertEquals(
            SyncConflictPolicyResolver.Effective.OVERWRITE_NORMAL,
            SyncConflictPolicyResolver.adjudicate("garbage", true),
        )
    }

    @Test
    fun adjudicate_caseVariantsNeverMatch() {
        // Wire values are exact-match; a near-miss imports text (e.g.
        // hand-edited profile) must degrade to OVERWRITE_NORMAL — the
        // least-destructive direction — never silently mint ladder
        // behaviour from an unrecognised value.
        for (nearMiss in listOf("ask", "Ask", "ow", "kb", " OW ", "OW\n")) {
            assertEquals(
                "near-miss <$nearMiss> must degrade to overwrite",
                SyncConflictPolicyResolver.Effective.OVERWRITE_NORMAL,
                SyncConflictPolicyResolver.adjudicate(nearMiss, true),
            )
        }
    }

    @Test
    fun manualAsk_blocksInForeground() {
        assertEquals(
            SyncConflictPolicyResolver.Effective.ASK_USER,
            SyncConflictPolicyResolver.adjudicate(
                SyncConflictPolicyResolver.CONFLICT_POLICY_VALUE_ASK,
                true,
            ),
        )
    }

    @Test
    fun manualAsk_fallsBackInBackground() {
        assertEquals(
            SyncConflictPolicyResolver.Effective.KEEP_BOTH_LADDER,
            SyncConflictPolicyResolver.adjudicate(
                SyncConflictPolicyResolver.CONFLICT_POLICY_VALUE_ASK,
                false,
            ),
        )
    }

    @Test
    fun keepBoth_alwaysLadder() {
        assertEquals(
            SyncConflictPolicyResolver.Effective.KEEP_BOTH_LADDER,
            SyncConflictPolicyResolver.adjudicate(
                SyncConflictPolicyResolver.CONFLICT_POLICY_VALUE_KEEP_BOTH,
                true,
            ),
        )
        assertEquals(
            SyncConflictPolicyResolver.Effective.KEEP_BOTH_LADDER,
            SyncConflictPolicyResolver.adjudicate(
                SyncConflictPolicyResolver.CONFLICT_POLICY_VALUE_KEEP_BOTH,
                false,
            ),
        )
    }

    @Test
    fun ladderDecisions_applyOnlyToLadderPolicies() {
        // Wiring invariant (engine-side, re-asserted at the adapter
        // step): an effective-OVERWRITE run never calls the ladder
        // decision functions. What a PURE row CAN pin here is the
        // level separation itself: the ladder's vocabulary exists
        // independently of adjudication, and adjudicating OW to
        // OVERWRITE_NORMAL is the seam the engine gates on.
        assertEquals(
            SyncConflictPolicyResolver.Effective.OVERWRITE_NORMAL,
            SyncConflictPolicyResolver.adjudicate(
                SyncConflictPolicyResolver.CONFLICT_POLICY_VALUE_OVERWRITE,
                true,
            ),
        )
    }

    @Test
    fun candidateName_attemptLowerBoundIsEnforced() {
        // Fail-fast contract: attempt < 1 throws (a silently-accepted
        // attempt=0 would mint "photo (0).jpg").
        assertThrows(IllegalArgumentException::class.java) {
            SyncConflictPolicyResolver.candidateName("photo.jpg", 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            SyncConflictPolicyResolver.candidateName("photo.jpg", -1)
        }
        assertEquals("photo (1).jpg", SyncConflictPolicyResolver.candidateName("photo.jpg", 1))
    }

    @Test
    fun firstCollision_trackedIsNeverAConflict() {
        // Bookkeeping hit = previously synced by this task: the
        // destination is ours; 3.3.0 semantics resume.
        assertEquals(
            SyncConflictPolicyResolver.FirstCollision.OVERWRITE_NORMAL,
            SyncConflictPolicyResolver.decideFirstCollision(true, 10, 10),
        )
        assertEquals(
            SyncConflictPolicyResolver.FirstCollision.OVERWRITE_NORMAL,
            SyncConflictPolicyResolver.decideFirstCollision(true, 10, 20),
        )
        assertEquals(
            SyncConflictPolicyResolver.FirstCollision.OVERWRITE_NORMAL,
            SyncConflictPolicyResolver.decideFirstCollision(true, 100, 1),
        )
    }

    @Test
    fun firstCollision_untrackedEqualSizesSkips() {
        assertEquals(
            SyncConflictPolicyResolver.FirstCollision.SKIP_SIZE_MATCH,
            SyncConflictPolicyResolver.decideFirstCollision(false, 4096, 4096),
        )
        assertEquals(
            SyncConflictPolicyResolver.FirstCollision.SKIP_SIZE_MATCH,
            SyncConflictPolicyResolver.decideFirstCollision(false, 0, 0),
        )
    }

    @Test
    fun firstCollision_untrackedDifferentSizesEntersLadder() {
        assertEquals(
            SyncConflictPolicyResolver.FirstCollision.TRY_CANDIDATE,
            SyncConflictPolicyResolver.decideFirstCollision(false, 4096, 8192),
        )
        assertEquals(
            SyncConflictPolicyResolver.FirstCollision.TRY_CANDIDATE,
            SyncConflictPolicyResolver.decideFirstCollision(false, 8192, 4096),
        )
    }

    @Test
    fun candidate_freeSlotPlaces() {
        assertEquals(
            SyncConflictPolicyResolver.Candidate.PLACE,
            SyncConflictPolicyResolver.decideCandidate(1, false, false, 10, 0),
        )
        assertEquals(
            SyncConflictPolicyResolver.Candidate.PLACE,
            SyncConflictPolicyResolver.decideCandidate(2, false, false, 10, 0),
        )
    }

    @Test
    fun candidate_trackedSlotPlaces() {
        // Our own previously-kept " (n)" slot is reusable: no churn.
        assertEquals(
            SyncConflictPolicyResolver.Candidate.PLACE,
            SyncConflictPolicyResolver.decideCandidate(1, true, true, 10, 10),
        )
        assertEquals(
            SyncConflictPolicyResolver.Candidate.PLACE,
            SyncConflictPolicyResolver.decideCandidate(2, true, true, 10, 99),
        )
    }

    @Test
    fun candidate_collidingSameSizeSkips() {
        assertEquals(
            SyncConflictPolicyResolver.Candidate.SKIP_SIZE_MATCH,
            SyncConflictPolicyResolver.decideCandidate(1, true, false, 10, 10),
        )
        assertEquals(
            SyncConflictPolicyResolver.Candidate.SKIP_SIZE_MATCH,
            SyncConflictPolicyResolver.decideCandidate(2, true, false, 100, 100),
        )
    }

    @Test
    fun candidate_firstAttemptCollisionTriesNext() {
        assertEquals(
            SyncConflictPolicyResolver.Candidate.TRY_NEXT,
            SyncConflictPolicyResolver.decideCandidate(1, true, false, 10, 20),
        )
    }

    @Test
    fun candidate_lastRetryCollisionIsExhausted() {
        // Attempt 2 is the final retry ("retry ONCE more"): still
        // colliding -> skip, logged SKIPPED_CONFLICT_RETRY_EXHAUSTED.
        assertEquals(
            SyncConflictPolicyResolver.Candidate.TRY_NEXT,
            SyncConflictPolicyResolver.decideCandidate(1, true, false, 10, 20),
        )
        assertEquals(
            SyncConflictPolicyResolver.Candidate.SKIP_RETRY_EXHAUSTED,
            SyncConflictPolicyResolver.decideCandidate(2, true, false, 10, 20),
        )
        assertEquals(2, SyncConflictPolicyResolver.MAX_RETRY)
    }

    @Test
    fun candidateName_insertsSuffixBeforeExtension() {
        assertEquals(
            "photo (1).jpg",
            SyncConflictPolicyResolver.candidateName("photo.jpg", 1),
        )
        assertEquals(
            "photo (2).jpg",
            SyncConflictPolicyResolver.candidateName("photo.jpg", 2),
        )
    }

    @Test
    fun candidateName_handlesNoExtension() {
        assertEquals(
            "README (1)",
            SyncConflictPolicyResolver.candidateName("README", 1),
        )
    }

    @Test
    fun candidateName_keepsLeadingDotAsPartOfName() {
        // ".gitignore": the dot is a leading marker, not a separator
        assertEquals(
            ".gitignore (1)",
            SyncConflictPolicyResolver.candidateName(".gitignore", 1),
        )
        // "a.b.c.jpg": only the LAST dot splits
        assertEquals(
            "a.b.c (1).jpg",
            SyncConflictPolicyResolver.candidateName("a.b.c.jpg", 1),
        )
        // Trailing dot ("photo."): lastDot is at position >0 only for
        // name-internal dots — here the suffix lands BEFORE the
        // trailing dot ("photo (1)."). Defined behaviour, pinned.
        assertEquals(
            "photo (1).",
            SyncConflictPolicyResolver.candidateName("photo.", 1),
        )
    }

    @Test
    fun bulkSafeguard_limitOneTripsOnFirstConflict() {
        // Expert setting allows limit 1: the FIRST resolution happens
        // (before any count), the SECOND is auto-skipped.
        assertEquals(false, SyncConflictPolicyResolver.bulkAutoSkip(0, 1))
        assertEquals(true, SyncConflictPolicyResolver.bulkAutoSkip(1, 1))
    }

    @Test
    fun bulkSafeguard_defaultLimitAndThreshold() {
        assertEquals(25, SyncConflictPolicyResolver.BULK_COLLISION_LIMIT_DEFAULT)
        // Below the limit: resolve normally
        assertEquals(
            false,
            SyncConflictPolicyResolver.bulkAutoSkip(24, 25),
        )
        // At the limit: the NEXT conflict (count reached) auto-skips
        assertEquals(true, SyncConflictPolicyResolver.bulkAutoSkip(25, 25))
        assertEquals(true, SyncConflictPolicyResolver.bulkAutoSkip(26, 25))
        // Zero disables the safeguard (expert setting)
        assertEquals(false, SyncConflictPolicyResolver.bulkAutoSkip(999, 0))
        // Negative limits are defensive: no skip
        assertEquals(false, SyncConflictPolicyResolver.bulkAutoSkip(999, -1))
    }

    @Test
    fun ladder_scenario_noFreeSlotUntilSecondRetry() {
        // End-to-end decision sequence for one item, untracked, sizes
        // differ, first candidate occupied by another untracked item
        // of a DIFFERENT size -> second candidate places.
        val first = SyncConflictPolicyResolver.decideFirstCollision(false, 100, 50)
        assertEquals(SyncConflictPolicyResolver.FirstCollision.TRY_CANDIDATE, first)
        assertEquals(
            SyncConflictPolicyResolver.Candidate.TRY_NEXT,
            SyncConflictPolicyResolver.decideCandidate(1, true, false, 100, 33),
        )
        assertEquals(
            SyncConflictPolicyResolver.Candidate.PLACE,
            SyncConflictPolicyResolver.decideCandidate(2, false, false, 100, 0),
        )
        assertEquals(
            "doc (2).pdf",
            SyncConflictPolicyResolver.candidateName("doc.pdf", 2),
        )
    }

    @Test
    fun askResponse_mapsConfirmRepliesOntoProceedDecision() {
        // phase34c: the ASK dialog rides the GENERIC confirm machinery —
        // YES/YESALL proceed (overwrite), NO/NOALL skip. CANCEL maps to
        // "don't proceed" here while the task-abort is enforced
        // separately by sendConflictConfirmRequest's CANCEL handling
        // (device-gated, 34f). Constants mirrored by value on purpose:
        // this oracle must hold even if the AIDL int reply codes move.
        assertEquals(true, SyncConflictPolicyResolver.askResponseProceeds(1)) // YES
        assertEquals(true, SyncConflictPolicyResolver.askResponseProceeds(2)) // YESALL
        assertEquals(false, SyncConflictPolicyResolver.askResponseProceeds(-1)) // NO
        assertEquals(false, SyncConflictPolicyResolver.askResponseProceeds(-2)) // NOALL
        assertEquals(false, SyncConflictPolicyResolver.askResponseProceeds(-10)) // CANCEL
        // 0 = ThreadCtrl's extra-data initial state (initThreadCtrl
        // clears it; a missed notify reads 0) — must never proceed.
        assertEquals(false, SyncConflictPolicyResolver.askResponseProceeds(0))
    }

    @Test
    fun confirmReplyConstants_signConventionPinnedByValue() {
        // phase34c-review (test lens): askResponseProceeds is the sole
        // VALUE-SENSITIVE (> 0) consumer of the reply ints — every
        // other consumer compares by SYMBOL, so a Constants value/sign
        // drift would silently invert the YES button while the
        // by-value row above stays green. Mirror the constants by
        // VALUE here (the ProfileLineCodecRouterTest seam proves
        // javac inlines these cleanly into the JVM suite) so a drift
        // flips BOTH this row and the mapping row.
        assertEquals(1, Constants.SMBSYNC2_CONFIRM_RESP_YES)
        assertEquals(2, Constants.SMBSYNC2_CONFIRM_RESP_YESALL)
        assertEquals(-1, Constants.SMBSYNC2_CONFIRM_RESP_NO)
        assertEquals(-2, Constants.SMBSYNC2_CONFIRM_RESP_NOALL)
        assertEquals(-10, Constants.SMBSYNC2_CONFIRM_RESP_CANCEL)
    }

    @Test
    fun syncRequestConstants_foregroundDetectionVocabularyPinnedByValue() {
        // phase34c-review (test lens): initSyncParms derives the
        // adjudicate() manualForeground argument from the request-ID
        // string vocabulary — producer (SyncService) and consumer
        // compare by symbol, value drift is silent and would change
        // WHICH requests engage the ASK dialog.
        assertEquals("ACTIVITY", Constants.SMBSYNC2_SYNC_REQUEST_ACTIVITY)
        assertEquals("EXTERNAL", Constants.SMBSYNC2_SYNC_REQUEST_EXTERNAL)
        assertEquals("SHORTCUT", Constants.SMBSYNC2_SYNC_REQUEST_SHORTCUT)
        assertEquals("SCHEDULE", Constants.SMBSYNC2_SYNC_REQUEST_SCHEDULE)
    }

    @Test
    fun parseBulkLimit_degradesExpertRowGarbageWithoutBrickingSync() {
        // phase34c-review (test lens): the expert settings row's
        // parse+clamp lives HERE (pure) so GlobalParameters (engine
        // read) and the SettingsFragment summary delegate to one
        // function — display and engine can never diverge. Empty and
        // non-numeric degrade to the default 25 (an expert row must
        // never brick a sync); negative clamps to 0 (= safeguard
        // disabled, bulkAutoSkip's documented semantics).
        assertEquals(25, SyncConflictPolicyResolver.parseBulkLimit(""))
        assertEquals(25, SyncConflictPolicyResolver.parseBulkLimit("abc"))
        // phase34-review (N5): surrounding whitespace TRIMS (the settings
        // row's raw text), it does not silently degrade to the default
        assertEquals(25, SyncConflictPolicyResolver.parseBulkLimit(" 25 "))
        assertEquals(7, SyncConflictPolicyResolver.parseBulkLimit(" 7"))
        assertEquals(25, SyncConflictPolicyResolver.parseBulkLimit(null))
        assertEquals(0, SyncConflictPolicyResolver.parseBulkLimit("-5"))
        assertEquals(0, SyncConflictPolicyResolver.parseBulkLimit("0"))
        assertEquals(1, SyncConflictPolicyResolver.parseBulkLimit("1"))
        assertEquals(9999, SyncConflictPolicyResolver.parseBulkLimit("9999"))
    }

    @Test
    fun nextBulkGuardCount_resetsOnFolderChangeAndIncrementsWithinFolder() {
        // phase34d: the per-folder bulk-guard fold. The walkers visit a
        // folder's files contiguously, so a folder KEY change must
        // reset the count to 1 (fresh folder's first resolved conflict)
        // — a never-resetting counter would silently convert the
        // safeguard into a per-task global cap (34c-review test lens).
        assertEquals(1, SyncConflictPolicyResolver.nextBulkGuardCount(null, 0, "/dst/a"))
        assertEquals(2, SyncConflictPolicyResolver.nextBulkGuardCount("/dst/a", 1, "/dst/a"))
        assertEquals(3, SyncConflictPolicyResolver.nextBulkGuardCount("/dst/a", 2, "/dst/a"))
        // Same NAME, different folder key: reset, not increment
        assertEquals(1, SyncConflictPolicyResolver.nextBulkGuardCount("/dst/a", 24, "/dst/b"))
        // Returning to a folder does NOT resurrect its old count (the
        // key remembers only the LAST folder): still a fresh count of 1
        assertEquals(1, SyncConflictPolicyResolver.nextBulkGuardCount("/dst/b", 1, "/dst/a"))
    }

    @Test
    fun nextBulkGuardCount_folderCadenceFeedsTheInclusiveCapExactly() {
        // End-to-end cadence tie-in with bulkAutoSkip (cap inclusive at
        // the default 25): the 25 resolutions of one folder increment
        // 1..25, and the auto-skip first fires when the GATE reads 25
        // for the 26th collision — the skip happens at the gate, so the
        // 26th collision never folds into the count.
        var folder = "/dst/a"
        var count = 0
        for (resolved in 1..25) {
            count = SyncConflictPolicyResolver.nextBulkGuardCount(folder, count, "/dst/a")
            assertEquals(resolved, count)
            folder = "/dst/a"
        }
        assertEquals(false, SyncConflictPolicyResolver.bulkAutoSkip(24, 25))
        assertEquals(true, SyncConflictPolicyResolver.bulkAutoSkip(count, 25))
    }

    @Test
    fun candidatePath_composesParentAndNameWithoutSeparatorSlips() {
        // phase34d-review (test lens): the candidate-path composition is
        // pure and oracle-pinned HERE because its two corners are the
        // classic slip points — a trailing-slash parent (ZIP roots use
        // "/" so candidates land at "/name", one separator only) and
        // ordinary absolute parents (filesystem folders).
        assertEquals(
            "/photo (1).jpg",
            SyncConflictPolicyResolver.candidatePath("/", "photo (1).jpg"),
        )
        assertEquals(
            "/dst/a/photo (2).jpg",
            SyncConflictPolicyResolver.candidatePath("/dst/a", "photo (2).jpg"),
        )
        // phase34-review (SF1): the kdoc's second promise — an EMPTY
        // parent must never mint a leading slash. Unreachable via the
        // current call sites (all four families pass absolute parents
        // or the ZIP "/"); the row pins the CONTRACT for future ones
        // (the 34a-era impl violated it with "" + "/" + name).
        assertEquals(
            "photo (1).jpg",
            SyncConflictPolicyResolver.candidatePath("", "photo (1).jpg"),
        )
    }

    @Test
    fun candidateName_emptyMasterNameIsDefinedNotPinnedBeyondShape() {
        // phase34-review (test-lens N1): the mandate's empty-name
        // corner — candidateName("",1) composes " (1)" (lastDot == -1
        // is not > 0, so the else arm appends). Unreachable via the
        // engine (bare names come from File/JcifsFile listings, never
        // empty); pinned so the shape is at least HONEST.
        assertEquals(" (1)", SyncConflictPolicyResolver.candidateName("", 1))
    }

    @Test
    fun candidateBaseName_inverseOfCandidateNameRoundTrips() {
        // phase34-review (F3): the MIRROR-sweep kept-both recognition.
        // Round-trip: candidateName(base, n) inverts via candidateBaseName
        // for every shape candidateName composes.
        for (base in listOf("photo.jpg", "README", ".gitignore", "a.b.c.jpg", "photo.")) {
            for (attempt in 1..SyncConflictPolicyResolver.MAX_RETRY) {
                val composed = SyncConflictPolicyResolver.candidateName(base, attempt)
                assertEquals(
                    "round-trip failed for $base attempt $attempt",
                    base,
                    SyncConflictPolicyResolver.candidateBaseName(composed),
                )
            }
        }
        // phase34-review (test-lens 2.4): a MULTI-DOT-EXTENSION base —
        // the forward image is "photo.tar (1).gz" (suffix before the
        // LAST dot); the neighbouring browser convention "photo
        // (1).tar.gz" is OUT of the ladder's image but parses
        // leniently (spare-only, protective direction, kdoc-disclosed).
        for (attempt in 1..SyncConflictPolicyResolver.MAX_RETRY) {
            assertEquals(
                "photo.tar.gz",
                SyncConflictPolicyResolver.candidateBaseName(
                    SyncConflictPolicyResolver.candidateName("photo.tar.gz", attempt),
                ),
            )
        }
        assertEquals("photo.tar.gz", SyncConflictPolicyResolver.candidateBaseName("photo (1).tar.gz"))
        // phase34-review (test-lens 2.1/2.2): kdoc-promised corners now
        // pinned — " (01)" parses leniently to attempt 1 (protective
        // spare), " (0)" is below the lower bound (never ours).
        assertEquals("photo.jpg", SyncConflictPolicyResolver.candidateBaseName("photo (01).jpg"))
        assertNull(SyncConflictPolicyResolver.candidateBaseName("photo (0).jpg"))
        // phase34-review (test-lens 2.3/2.5): anchor-selection corners
        // — the LAST " (" anchors the parse, the close paren belongs
        // to the anchor, and unclosed/empty-digit shapes reject.
        assertEquals("doc (v2).txt", SyncConflictPolicyResolver.candidateBaseName("doc (v2) (1).txt"))
        assertEquals("a)b.c", SyncConflictPolicyResolver.candidateBaseName("a)b (1).c"))
        assertNull(SyncConflictPolicyResolver.candidateBaseName("photo (1"))
        assertNull(SyncConflictPolicyResolver.candidateBaseName("photo ().jpg"))
        // Non-candidate names return null (the sweep deletes them
        // normally):
        assertNull(SyncConflictPolicyResolver.candidateBaseName("photo.jpg"))
        assertNull(SyncConflictPolicyResolver.candidateBaseName("photo (25).jpg")) // attempt > MAX_RETRY — not ours
        assertNull(SyncConflictPolicyResolver.candidateBaseName("photo (a).jpg")) // non-digit attempt
        assertNull(SyncConflictPolicyResolver.candidateBaseName("photo (1)extra.jpg")) // suffix not before the extension
        assertNull(SyncConflictPolicyResolver.candidateBaseName(" (1).jpg")) // empty base — engine-unreachable, rejected defensively
    }

    @Test
    fun keptBothSlotPolicyGate_requiresAllThreeConjuncts() {
        // phase34-review (test-lens 3.2): the KEPT-BOTH MIRROR-SWEEP
        // GATE is LOAD-BEARING (dropping a conjunct silently changes
        // what a MIRROR delete sweep removes) and lives at the pure
        // seam so every conjunct has a red-first row. The engine
        // wrapper (SyncThread.keptBothSlotBaseName) only supplies
        // stwa-bound inputs over this gate.
        // POLICY conjunct: an OVERWRITE_NORMAL run must see null —
        // sparing tracked " (n)"-shaped extras under OW would defeat
        // ordinary mirror deletes silently and forever.
        assertNull(
            SyncConflictPolicyResolver.keptBothSlotPolicyGate(
                SyncConflictPolicyResolver.Effective.OVERWRITE_NORMAL,
                "photo (1).jpg",
                true,
            ),
        )
        assertNull(
            SyncConflictPolicyResolver.keptBothSlotPolicyGate(
                SyncConflictPolicyResolver.Effective.ASK_USER,
                "photo (1).jpg",
                true,
            ),
        )
        // PARSE conjunct: a non-candidate name is not a slot even
        // under the ladder AND tracked.
        assertNull(
            SyncConflictPolicyResolver.keptBothSlotPolicyGate(
                SyncConflictPolicyResolver.Effective.KEEP_BOTH_LADDER,
                "photo.jpg",
                true,
            ),
        )
        // TRACKED conjunct: a coincidentally-named foreign " (n)" file
        // is never the task's slot.
        assertNull(
            SyncConflictPolicyResolver.keptBothSlotPolicyGate(
                SyncConflictPolicyResolver.Effective.KEEP_BOTH_LADDER,
                "photo (1).jpg",
                false,
            ),
        )
        // All three conjuncts hold => the base name (the master
        // counterpart the sweep probes at the call site).
        assertEquals(
            "photo.jpg",
            SyncConflictPolicyResolver.keptBothSlotPolicyGate(
                SyncConflictPolicyResolver.Effective.KEEP_BOTH_LADDER,
                "photo (1).jpg",
                true,
            ),
        )
    }

    @Test
    fun zipEntryName_stripsOnlyTheRootMarkerSlash() {
        // phase34d-review (test lens): the ZIP adapter's normalisation —
        // a LEADING slash is the resolver's root-folder marker and gets
        // stripped for zip entry lookups; inner separators and non-root
        // names pass through untouched. Wrong-way stripping (every
        // slash, or a suffix strip) would fork the FLMT seed keys from
        // the probe keys and silently re-conflict kept-both slots.
        assertEquals("photo (1).jpg", SyncThreadSyncZip.zipEntryName("/photo (1).jpg"))
        assertEquals(
            "Master/sub/photo (1).jpg",
            SyncThreadSyncZip.zipEntryName("Master/sub/photo (1).jpg"),
        )
        assertEquals("a/b.jpg", SyncThreadSyncZip.zipEntryName("a/b.jpg"))
    }

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun quietSavePreservesNumberedSlotsAcrossStores() {
        val local = folder.newFolder("primary")
        val slot = "photo (2).jpg"
        val keys =
            listOf(
                "DCIM/$slot",
                "smb://192.168.0.2:1445/share/DCIM/$slot",
                "/storage/ABCD-1234/DCIM/$slot",
                File(local, slot).path,
            )
        File(local, slot).writeText("kept")
        val current = arrayListOf<FileLastModifiedTimeEntry>()
        val pending = arrayListOf<FileLastModifiedTimeEntry>()

        fun roundTrip() {
            assertTrue(FileLastModifiedTime.saveLastModifiedList(folder.root.path, current, pending, local.path))
            FileLastModifiedTime.loadLastModifiedList(folder.root.path, current, pending, null)
        }
        val resolver = SyncConflictPolicyResolver
        val ladder = SyncConflictPolicyResolver.Effective.KEEP_BOTH_LADDER

        fun tracked(key: String) = FileLastModifiedTime.isFileItemExists(current, pending, key) != null
        for (key in keys) {
            assertEquals(SyncConflictPolicyResolver.FirstCollision.TRY_CANDIDATE, resolver.decideFirstCollision(false, 4, 1))
            assertEquals(SyncConflictPolicyResolver.Candidate.TRY_NEXT, resolver.decideCandidate(1, true, false, 4, 2))
            assertEquals(SyncConflictPolicyResolver.Candidate.PLACE, resolver.decideCandidate(2, false, false, 4, 0))
            FileLastModifiedTime.addLastModifiedItem(current, pending, key, 100, 200)
        }
        roundTrip()
        assertEquals(keys.size, current.size)
        assertTrue(current.none { it.isReferenced() })
        // A different item forces a save without touching any of the four previous slots.
        FileLastModifiedTime.addLastModifiedItem(current, pending, "other (1).txt", 101, 201)
        roundTrip()
        assertEquals(keys.size + 1, current.size)
        for (key in keys) {
            val foreign = key.replace("(2)", "(1)")
            assertNull(resolver.keptBothSlotPolicyGate(ladder, "photo (1).jpg", tracked(foreign)))
            assertEquals(SyncConflictPolicyResolver.Candidate.TRY_NEXT, resolver.decideCandidate(1, true, tracked(foreign), 8, 2))
            val unchanged = FileLastModifiedTime.matchesSlot(current, pending, key, 100)
            val replaced = FileLastModifiedTime.matchesSlot(current, pending, key, 500)
            assertEquals(SyncConflictPolicyResolver.Candidate.PLACE, resolver.decideCandidate(2, true, unchanged, 8, 4))
            assertEquals(SyncConflictPolicyResolver.Candidate.SKIP_RETRY_EXHAUSTED, resolver.decideCandidate(2, true, replaced, 8, 4))
            FileLastModifiedTime.addLastModifiedItem(current, pending, key, 300, 400)
        }
        roundTrip()
        assertEquals(keys.size + 1, current.size)
        for (key in keys) {
            val item = FileLastModifiedTime.isFileItemExists(current, pending, key)
            assertEquals(300L, item.getLocalFileLastModified())
            assertEquals(400L, item.getRemoteFileLastModified())
            assertEquals("photo.jpg", resolver.keptBothSlotPolicyGate(ladder, slot, tracked(key)))
            // Once the master is gone, a completed mirror delete retires this exact record.
            assertTrue(FileLastModifiedTime.deleteLastModifiedItem(current, pending, key))
        }
        roundTrip()
        for (key in keys) assertNull(resolver.keptBothSlotPolicyGate(ladder, slot, tracked(key)))
        assertTrue(tracked("other (1).txt"))
    }

    @Test
    fun failedPublicationKeepsThePreviousListAndAnUnrelatedTempFile() {
        val current = arrayListOf<FileLastModifiedTimeEntry>()
        val pending = arrayListOf(FileLastModifiedTimeEntry("old (1)", 1, 2, true))
        val root = folder.root
        assertTrue(FileLastModifiedTime.saveLastModifiedList(root.path, current, pending))
        val data = File(root, "lflm/${Constants.SMBSYNC2_LOCAL_FILE_LAST_MODIFIED_NAME_V1}")
        val bytes = data.readBytes()
        val sibling = File(data.path + ".tmp")
        sibling.writeText("unrelated")
        pending.add(FileLastModifiedTimeEntry("new (1)", 3, 4, true))
        // Force a failed rename after the stage has been written and closed.
        assertFalse(
            FileLastModifiedTime.saveLastModifiedList(root.path, current, pending, null) { stage, target ->
                assertTrue(stage.length() > 0)
                assertEquals(target.parentFile, stage.parentFile)
                assertTrue(target.readBytes().contentEquals(bytes))
                false
            },
        )
        assertTrue(data.readBytes().contentEquals(bytes))
        assertEquals("unrelated", sibling.readText())
        assertEquals(2, data.parentFile!!.list()!!.size)
        assertTrue(FileLastModifiedTime.saveLastModifiedList(root.path, current, pending))
        FileLastModifiedTime.loadLastModifiedList(root.path, current, pending, null)
        assertEquals(listOf("new (1)", "old (1)"), current.map { it.getFilePath() })
    }

    @Test
    fun numberedReplacementNeedsAnExactRecordAndTheRecordedDestinationTime() {
        val key = "Pictures/a (1).jpg"
        val current = arrayListOf(FileLastModifiedTimeEntry(key, 300, 400, false))
        val pending = arrayListOf<FileLastModifiedTimeEntry>()
        assertTrue(FileLastModifiedTime.matchesSlot(current, pending, key, 300))
        assertFalse(FileLastModifiedTime.matchesSlot(current, pending, key.uppercase(), 300))
        assertFalse(FileLastModifiedTime.matchesSlot(current, pending, key, 500))
        assertFalse(FileLastModifiedTime.matchesSlot(current, pending, "other/a (1).jpg", 300))
    }
}
