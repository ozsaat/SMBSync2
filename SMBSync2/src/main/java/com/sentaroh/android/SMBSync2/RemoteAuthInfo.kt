@file:Suppress("ktlint:standard:package-name")

package com.sentaroh.android.SMBSync2

/**
 * Plain public-field DTO consumed by direct field access (no getters) at
 * the ReadSmbFilelist / SyncTaskUtil.testSmbAuth call sites.
 *
 * phase15: converted Java → Kotlin. Pins (RemoteAuthInfoTest +
 * SerializableBoundaryInventoryTest):
 * - fields stay PUBLIC FIELDS (@JvmField), not accessor properties —
 *   Java callers assign/read them directly;
 * - NOT Serializable (the :Notify boundary inventory pins its
 *   non-membership);
 * - smb_smb_protocol's constructorless default must stay the STRING
 *   "1" (Integer.parseInt + equals() both consume it downstream);
 * - NO data class: auto-generated equals would silently diverge;
 *   identity semantics preserved (plain class, no equals/hashCode).
 *
 * ktlint suppressions (reviewed, load-bearing):
 * - package-name: the uppercase SMBSync2 package segment is the
 *   inherited Java package — renaming the package is a whole-app
 *   migration, never a wave-1 rider;
 * - property-naming: the six snake_case PUBLIC FIELD names are the
 *   binary-compat surface (Java callers + the oracle access them
 *   directly; renaming mints getters/setters and breaks every
 *   caller silently).
 */
@Suppress("ktlint:standard:property-naming")
class RemoteAuthInfo {
    @JvmField
    var smb_smb_protocol: String = "1"

    @JvmField
    var smb_ipc_signing_enforced: Boolean = false

    @JvmField
    var smb_use_smb2_negotiation: Boolean = false

    @JvmField
    var smb_domain_name: String? = null

    @JvmField
    var smb_user_name: String? = null

    @JvmField
    var smb_user_password: String? = null
}
