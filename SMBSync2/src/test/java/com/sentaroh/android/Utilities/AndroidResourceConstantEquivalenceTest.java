package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * phase18 lint-fix equivalence pin (partial): the named constants
 * substituted for the upstream aar's raw int/string literals in the
 * SafFile/SafManager ports, asserted equal where the value is provable
 * on the JVM (compile-time framework constants carried by the unit-test
 * classpath's framework jar).
 *
 * NOT provable here and NOT asserted: android.R.layout.* resource ids —
 * the unit-test framework jar REASSIGNS resource ids sequentially, so
 * the 17367048/17367058 raw ints recovered from the pre-strip aar
 * bytecode were kept VERBATIM in the phase32
 * DirectorySelectPreferenceCompat port with a documented lint
 * suppression instead of a named-constant substitution (resource-table
 * equality requires the real platform android.jar — SDK-tree access is
 * out of bounds for this port). The port itself was retired at phase39b
 * when the Compose settings tree replaced PreferenceFragmentCompat.
 *
 * Verified equivalent (real framework constants):
 * - checkCallingOrSelfUriPermission(mUri, 1|2): the aar passed raw 1/2 —
 *   exactly FLAG_GRANT_READ/WRITE_URI_PERMISSION (asserted below), and
 *   the upstream `!= 0` result check ≡ `!= PackageManager
 *   .PERMISSION_GRANTED` (0 — asserted below).
 * - getSystemService("storage") ≡ Context.STORAGE_SERVICE ("storage"
 *   — asserted below).
 */
public class AndroidResourceConstantEquivalenceTest {

    @Test
    public void grantFlagConstants_matchUpstreamRawInts() {
        assertEquals(1, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        assertEquals(2, android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
    }

    @Test
    public void permissionResultConstants() {
        // the upstream aar checked `!= 0`; PERMISSION_GRANTED is 0, so
        // `!= PERMISSION_GRANTED` is the identical predicate
        assertEquals(0, android.content.pm.PackageManager.PERMISSION_GRANTED);
    }

    @Test
    public void storageServiceConstant_matchesUpstreamRawString() {
        assertEquals("storage", android.content.Context.STORAGE_SERVICE);
    }
}
