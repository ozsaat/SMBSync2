@file:Suppress("ktlint:standard:package-name")

package com.sentaroh.android.SMBSync2

/**
 * phase34: the pure decision core of the per-task conflict policy
 * ("Conflict policy for pre-existing destination files").
 *
 * MISSION_V3 (phase34-frictionless-sync) required the ladder as a
 * testable PURE function BEFORE any engine wiring: every rule below
 * is over plain values (collides?, tracked?, sizes, attempted
 * suffixes) and is pinned red-first by SyncConflictPolicyResolverTest.
 * The engine adapters (Local/SMB/SAF/ZIP) feed probes in and apply
 * the returned decision — no ladder logic lives outside this object.
 *
 * Domain (pinned vocabulary, also used by SyncTaskItem + the editor):
 * - OVERWRITE_IF_MASTER_NEWER: current 3.3.0 semantics, byte-identical
 *   for tasks without an explicit policy (absence-of-field default).
 * - ASK: foreground manual syncs block through the sendConfirmRequest
 *   engine machinery (the wait()/AIDL handshake exists; the
 *   SMBSYNC2_CONFIRM_REQUEST_CONFLICT_FILE dialog ARM — the
 *   ActivityMain dispatch branch for it — is dead-commented today and
 *   is (re)built by the phase34 wiring step); SCHEDULED/background
 *   runs fall back to KEEP_BOTH_LADDER (never block a headless run).
 * - KEEP_BOTH_LADDER: size-equal collision -> skip (assume same
 *   content); sizes differ -> try " (n)" names before the extension,
 *   one retry past the first ("photo (1).jpg", then "photo (2).jpg"),
 *   then skip. A destination name already tracked by the task's
 *   FileLastModifiedTime bookkeeping is NEVER a conflict — that is
 *   the "previously synced by this task" signal, and it also makes
 *   previously-kept " (n)" slots reusable so a renamed placement is
 *   stable across later syncs (no churn).
 *
 * phase34-review (test/docs-lens B1): the WIRED gate consults
 * tracked-ness ONCE, above every policy arm
 * (SyncThread.resolveConflictPlacement pre-arm guard) — a tracked
 * destination proceeds under ALL policies including ASK, matching
 * this kdoc, the firstCollision oracle, the help ×6 and the dialog
 * title. Bookkeeping-truth scoping (docs-lens B2): FLMT records
 * exist only where modification times are non-functional, so on
 * internal/SMB/ZIP targets a previously-copied file may still be
 * untracked — the shipped help states this honestly.
 *
 * REVIEW-TIME DECISION (MISSION_V3): the size-skip test is
 * SIZE-ONLY, per the owner's spec — no mtime-agreement tightening.
 * Reviewers may propose the tightening; the landed default stays
 * size-only unless the owner opts in.
 */
object SyncConflictPolicyResolver {
    /** Wire values persisted in the task text column + serial field. */
    const val CONFLICT_POLICY_VALUE_OVERWRITE = "OW"
    const val CONFLICT_POLICY_VALUE_ASK = "ASK"
    const val CONFLICT_POLICY_VALUE_KEEP_BOTH = "KB"

    /** Renaming stops after this many " (n)" attempts per item. */
    const val MAX_RETRY = 2

    /**
     * Default bulk-collision safeguard: at most this many conflicts are
     * resolved per folder before the remainder auto-skips. Expert
     * setting (GlobalParameters pref), never mass-duplicate a tree on
     * a mispointed first sync.
     */
    const val BULK_COLLISION_LIMIT_DEFAULT = 25

    enum class Policy {
        OVERWRITE_IF_MASTER_NEWER,
        ASK,
        KEEP_BOTH_LADDER,
    }

    /** Result of adjudicating the stored task policy for one run. */
    enum class Effective {
        /** Proceed exactly as 3.3.0 did (no ladder, no ask). */
        OVERWRITE_NORMAL,

        /** Block through sendConfirmRequest (foreground only). */
        ASK_USER,

        /** Automated ladder (also the scheduled-run fallback for ASK). */
        KEEP_BOTH_LADDER,
    }

    /** Decision for the FIRST collision probe (original file name). */
    enum class FirstCollision {
        /** Destination is ours (tracked): normal overwrite semantics. */
        OVERWRITE_NORMAL,

        /** sizes equal: skip, logged SKIPPED_CONFLICT_SIZE. */
        SKIP_SIZE_MATCH,

        /** sizes differ: start trying " (n)" candidates. */
        TRY_CANDIDATE,
    }

    /** Decision for one " (n)" candidate probe (attempt 1..MAX_RETRY). */
    enum class Candidate {
        /** Name is free or is our tracked slot: place under it. */
        PLACE,

        /** Candidate occupied by an untracked same-size item: skip. */
        SKIP_SIZE_MATCH,

        /** Occupied, untracked, sizes differ: try the next " (n)". */
        TRY_NEXT,

        /** Last retry collided: skip, logged SKIPPED_CONFLICT_RETRY_EXHAUSTED. */
        SKIP_RETRY_EXHAUSTED,
    }

    /**
     * Map the STORED policy value to this run's behaviour. Unknown or
     * empty values (pre-phase34 task lists carry no column) degrade to
     * OVERWRITE_NORMAL — the absence-of-field default.
     */
    @JvmStatic
    fun adjudicate(
        storedPolicyValue: String,
        manualForeground: Boolean,
    ): Effective =
        when (storedPolicyValue) {
            CONFLICT_POLICY_VALUE_OVERWRITE -> {
                Effective.OVERWRITE_NORMAL
            }

            CONFLICT_POLICY_VALUE_ASK -> {
                if (manualForeground) Effective.ASK_USER else Effective.KEEP_BOTH_LADDER
            }

            CONFLICT_POLICY_VALUE_KEEP_BOTH -> {
                Effective.KEEP_BOTH_LADDER
            }

            else -> {
                Effective.OVERWRITE_NORMAL
            }
        }

    /**
     * Bulk safeguard: `conflictsResolvedInFolder` counts conflicts this
     * folder has already resolved (renames AND size-skips); once the
     * count reaches `limit`, every further collision in the folder
     * auto-skips (cap is inclusive: with the default 25, the 26th
     * conflict is the first auto-skipped). Limit 0 DISABLES the
     * safeguard (expert setting); negative limits are defensive and
     * also disable.
     */
    @JvmStatic
    fun bulkAutoSkip(
        conflictsResolvedInFolder: Int,
        limit: Int,
    ): Boolean = limit > 0 && conflictsResolvedInFolder >= limit

    /**
     * Fold one resolved conflict into the per-folder bulk-guard count
     * (phase34d). The engine keys the counter on the last DESTINATION
     * FOLDER seen — the recursive walkers visit a folder's files
     * contiguously, so a folder change resets the count to 1. PURE so
     * the reset cadence is JVM-oracleable: a never-resetting counter
     * would silently convert the safeguard into a per-task global cap
     * (phase34c-review test lens).
     *
     * The CALLER writes the new folder key back to stwa (the current
     * folder is passed in so this stays a pure function).
     */
    @JvmStatic
    fun nextBulkGuardCount(
        currentFolder: String?,
        currentCount: Int,
        destinationFolder: String,
    ): Int = if (destinationFolder != currentFolder) 1 else currentCount + 1

    /**
     * Decide the original-name collision (engine calls this only when
     * the destination exists AND a copy/move would overwrite it).
     *
     * tracked == item present in the task's FileLastModifiedTime
     * bookkeeping (curr+new lists) — i.e. previously synced by this
     * task (or a previously-kept " (n)" slot).
     */
    @JvmStatic
    fun decideFirstCollision(
        tracked: Boolean,
        masterSize: Long,
        destSize: Long,
    ): FirstCollision =
        when {
            tracked -> FirstCollision.OVERWRITE_NORMAL
            masterSize == destSize -> FirstCollision.SKIP_SIZE_MATCH
            else -> FirstCollision.TRY_CANDIDATE
        }

    /**
     * Decide one " (n)" candidate. `attempt` is 1-based (1 = " (1)",
     * 2 = " (2)"); the engine probes candidates in order and stops at
     * MAX_RETRY.
     */
    @JvmStatic
    fun decideCandidate(
        attempt: Int,
        candidateCollides: Boolean,
        candidateTracked: Boolean,
        masterSize: Long,
        candidateSize: Long,
    ): Candidate =
        when {
            !candidateCollides || candidateTracked -> Candidate.PLACE
            masterSize == candidateSize -> Candidate.SKIP_SIZE_MATCH
            attempt >= MAX_RETRY -> Candidate.SKIP_RETRY_EXHAUSTED
            else -> Candidate.TRY_NEXT
        }

    /**
     * Compose the FULL destination path of a " (n)" candidate
     * (phase34d, pure on purpose — the composition has two slip-prone
     * corners: a trailing-slash parent (ZIP roots use "/") must never
     * double the separator, and an EMPTY parent must never produce a
     * leading slash — both oracle-pinned by
     * SyncConflictPolicyResolverTest).
     *
     * The ZIP adapter treats a LEADING slash as the root-folder marker
     * and normalises it away for zip entry lookups; filesystem parents
     * are absolute directory paths and never end in "/" (empty parents
     * never occur at current call sites — the row guards the contract
     * for future ones).
     */
    @JvmStatic
    fun candidatePath(
        destinationFolder: String,
        candidateName: String,
    ): String =
        when {
            destinationFolder.isEmpty() -> candidateName
            destinationFolder.endsWith("/") -> destinationFolder + candidateName
            else -> "$destinationFolder/$candidateName"
        }

    /**
     * Map an ASK-dialog button reply (the SMBSYNC2_CONFIRM_RESP_* ints
     * the generic confirm machinery returns for the CONFLICT_FILE type)
     * to the engine's proceed decision:
     * - YES/YESALL -> overwrite proceeds (sticky via stwa.confirmConflictResult)
     * - NO/NOALL   -> skip this item (sticky likewise)
     * - CANCEL     -> treated as NO here; the TASK-ABORT is enforced
     *   separately by sendConflictConfirmRequest's CANCEL handling,
     *   which sets syncThreadCtrl.setDisabled() AFTER this maps
     *   (the same code+order as the stock delete/copy/move legs —
     *   result is already computed, so ordering is inert; pinned to
     *   keep the comment honest).
     *
     * PURE on purpose: the AIDL + dialog halves are device-gated
     * (34f); this mapping is JVM-oracled red-first.
     */
    @JvmStatic
    fun askResponseProceeds(confirmResponse: Int): Boolean = confirmResponse > 0

    /**
     * Parse the expert settings row's bulk-collision limit (phase34):
     * empty or non-numeric input degrades to the resolver default (an
     * expert row must never brick a sync run), negative input clamps
     * to 0 (= safeguard disabled, matching bulkAutoSkip's documented
     * defensive semantics). BOTH consumers — GlobalParameters'
     * prefs read and the SettingsFragment row summary — delegate
     * here so the shown value and the engine value can never diverge.
     */
    @JvmStatic
    fun parseBulkLimit(rawStoredValue: String?): Int {
        val parsed =
            try {
                // phase34-review (security-lens N5): trim — the raw
                // settings-row text can carry surrounding whitespace
                // (" 25 " must read as 25, not garbage)
                rawStoredValue?.trim()?.toInt() ?: BULK_COLLISION_LIMIT_DEFAULT
            } catch (e: NumberFormatException) {
                BULK_COLLISION_LIMIT_DEFAULT
            }
        return if (parsed < 0) 0 else parsed
    }

    /**
     * " (n)" goes before the extension of the ORIGINAL name (never of
     * an already-suffixed candidate — the engine always passes the
     * master's own name). Dot-files keep their leading dot.
     *
     * ENGINE ADAPTER CONTRACT (phase34 wiring must honour both):
     * 1. the input is the BARE last path segment of the master file —
     *    never a directory-carrying path (the ZIP listing layer flows
     *    full entry paths; extract the final segment before calling);
     * 2. a candidate name is up to 4 bytes longer than the master
     *    (" (n)"), so the adapter MUST re-validate the candidate with
     *    the task's existing isValidFileNameLength before PLACE — a
     *    master at the 237/255-byte ceiling would otherwise produce an
     *    over-limit name and a raw storage error instead of the
     *    designed graceful skip.
     */
    @JvmStatic
    fun candidateName(
        originalName: String,
        attempt: Int,
    ): String {
        require(attempt >= 1) { "attempt must be >= 1, got $attempt" }
        val suffix = " ($attempt)"
        val lastDot = originalName.lastIndexOf('.')
        return if (lastDot > 0) {
            originalName.substring(0, lastDot) + suffix + originalName.substring(lastDot)
        } else {
            originalName + suffix
        }
    }

    /**
     * phase34-review (F3): INVERSE of {@link #candidateName} — given a
     * target-side NAME, return the base name whose " (n)" candidate it
     * is, or null when the name is not candidate-shaped. Used by the
     * MIRROR delete sweeps to recognise a kept-both slot: the slot is
     * only spared while its BASE-named master counterpart still exists
     * (when the master is gone the slot is deletable like any other
     * extra target file, so mirror semantics stay intact for ordinary
     * files — a user-deleted master never matches this parse).
     *
     * Inverse-parse rules (pin together with candidateName):
     * - attempt must be 1..MAX_RETRY ("photo (25).jpg" is NOT ours);
     * - the suffix sits before the LAST extension dot exactly as
     *   candidateName composes it ("a.b (1).c" is the candidate of
     *   "a.b.c", and "photo (1)." is the candidate of "photo.");
     * - dot-files: candidateName(".gitignore",1) = ".gitignore (1)"
     *   (lastDot==0 is NOT > 0), so the inverse accepts a leading dot;
     * - a name that IS its own base (no suffix) returns null;
     * - leading-zero digits (" (01)") parse leniently to attempt 1 —
     *   such names never originate from the ladder, and sparing them
     *   in the sweep is the protective direction;
     * - OUT-OF-IMAGE acceptance (disclosed, test-lens 2.4): names the
     *   ladder never composes but browsers/download-dedup do, e.g.
     *   "photo (1).tar.gz" (dot AFTER the suffix — candidateName only
     *   ever composes "photo.tar (1).gz"), also parse. Bounded and
     *   spare-only: recognising such a name can only SPARE a file in
     *   the mirror sweep (all three gate conjuncts still apply), it
     *   never deletes or overwrites anything.
     */
    @JvmStatic
    fun candidateBaseName(name: String): String? {
        val spaceIdx = name.lastIndexOf(" (")
        if (spaceIdx < 0) return null
        val closeIdx = name.indexOf(')', spaceIdx + 2)
        if (closeIdx < 0) return null
        // the attempt digits occupy exactly spaceIdx+2..closeIdx-1
        val digits = name.substring(spaceIdx + 2, closeIdx)
        if (digits.isEmpty() || digits.any { it < '0' || it > '9' }) return null
        val attempt = digits.toIntOrNull() ?: return null
        if (attempt < 1 || attempt > MAX_RETRY) return null
        // the suffix must end the pre-extension stem: "<base> (<n>)<ext>"
        val afterClose = name.substring(closeIdx + 1)
        val ext: String
        if (afterClose.isEmpty()) {
            ext = ""
        } else if (afterClose.startsWith(".")) {
            ext = afterClose
        } else {
            return null
        }
        if (spaceIdx == 0) return null // candidateName("",n) => " (n)" is unreachable via the engine; reject the empty base defensively
        return name.substring(0, spaceIdx) + ext
    }

    /**
     * phase34-review (test-lens 3.2): the KEPT-BOTH MIRROR-SWEEP GATE,
     * extracted as a pure 3-conjunct composition so the load-bearing
     * conjunction is JVM-oracleable (the engine wrapper
     * SyncThread.keptBothSlotBaseName supplies stwa-bound inputs only).
     * Returns the base name iff the run's effective policy is the
     * ladder AND the name parses as our " (n)" candidate AND the path
     * is FLMT-tracked — dropping ANY conjunct must return null:
     * - policy: an OVERWRITE_NORMAL run must keep the STOCK sweep
     *   (sparing tracked " (n)"-shaped extras there would silently
     *   defeat ordinary mirror deletes, forever);
     * - parse: only names the LADDER could have composed are ours;
     * - tracked: only paths this task's bookkeeping recorded (the
     *   34d kept-both seeds — a coincidental foreign "doc (1).txt" is
     *   never tracked).
     */
    @JvmStatic
    fun keptBothSlotPolicyGate(
        effective: Effective,
        targetName: String,
        tracked: Boolean,
    ): String? {
        if (effective != Effective.KEEP_BOTH_LADDER) return null
        val baseName = candidateBaseName(targetName)
        if (baseName == null) return null
        if (!tracked) return null
        return baseName
    }
}
