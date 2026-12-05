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

import java.io.Externalizable
import java.io.IOException
import java.io.ObjectInput
import java.io.ObjectOutput

/**
 * phase16: converted Java → Kotlin. Pins (FileLastModifiedTimeTest +
 * FileLastModifiedTimeEntryFixtureTest + SerializableBoundaryInventoryTest):
 * - the Externalizable wire (UTF path + long + long, serialVersionUID 1L)
 *   — byte-identical against the committed pre-conversion fixture. NOTE:
 *   an Externalizable stream carries NO field names (descriptor = name +
 *   svUID + flags + zero fields), so the fixture witnesses the wire
 *   bytes, not the field names — the names are kept verbatim but rely on
 *   accessor-shape compilation (FileLastModifiedTime's codec calls
 *   them), not on the serial fixture, to stay pinned;
 * - the ctor KEEPS all-required parameters: giving them defaults would
 *   make KGP emit a synthetic PUBLIC no-arg constructor and silently
 *   change Java deserialisation of this class from
 *   InvalidClassException("no valid constructor") into a read-success —
 *   a wire-behaviour change pinned red-first by the fixture test
 *   (probed: a package-private no-arg ctor does NOT rescue the read;
 *   only a public one flips the behaviour);
 * - stays Externalizable WITHOUT Cloneable (boundary-inventory pin);
 * - accessor method names/shapes unchanged (FileLastModifiedTime's
 *   tab-column codec calls them);
 * - NO data class: no equals minting.
 *
 * ktlint suppression (reviewed, load-bearing):
 * - property-naming: the private snake_case field names (file_path,
 *   local_last_modified_time, remote_last_modified_time) are kept
 *   verbatim from the Java class — they are the class's data identity,
 *   and Kotlin private properties emit no accessors, so the bytecode
 *   fields stay identical. Makes c35640b8's "recorded in the class
 *   KDoc" claim true in-tree.
 */
@Suppress("ktlint:standard:property-naming")
class FileLastModifiedTimeEntry(
    fp: String,
    l_lm: Long,
    r_lm: Long,
    ref: Boolean,
) : Externalizable {
    private var file_path: String = fp
    private var local_last_modified_time: Long = l_lm
    private var remote_last_modified_time: Long = r_lm
    private var referenced: Boolean = ref

    fun isReferenced(): Boolean = referenced

    fun setReferenced(p: Boolean) {
        referenced = p
    }

    fun getFilePath(): String = file_path

    fun getLocalFileLastModified(): Long = local_last_modified_time

    fun getRemoteFileLastModified(): Long = remote_last_modified_time

    fun setFilePath(p: String) {
        file_path = p
    }

    fun setLocalFileLastModified(p: Long) {
        local_last_modified_time = p
    }

    fun setRemoteFileLastModified(p: Long) {
        remote_last_modified_time = p
    }

    @Throws(IOException::class, ClassNotFoundException::class)
    override fun readExternal(input: ObjectInput) {
        file_path = input.readUTF()
        local_last_modified_time = input.readLong()
        remote_last_modified_time = input.readLong()
    }

    @Throws(IOException::class)
    override fun writeExternal(output: ObjectOutput) {
        output.writeUTF(file_path)
        output.writeLong(local_last_modified_time)
        output.writeLong(remote_last_modified_time)
    }

    companion object {
        private const val serialVersionUID: Long = 1L
    }
}
