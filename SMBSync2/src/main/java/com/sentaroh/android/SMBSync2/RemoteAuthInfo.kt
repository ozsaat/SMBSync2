@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.
*/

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
