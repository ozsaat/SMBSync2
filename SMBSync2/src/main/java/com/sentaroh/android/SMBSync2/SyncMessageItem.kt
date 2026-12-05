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

import java.io.Serializable

/**
 * Created by sentaroh on 2018/03/21.
 *
 * phase16: converted Java → Kotlin. Pins (SyncMessageItemTest +
 * SyncMessageItemFixtureTest + SerializableBoundaryInventoryTest):
 * - the PRIVATE field names feed the Java serialisation wire
 *   (serialVersionUID 1L + exactly the 7 msg* names) — they stay
 *   private vars under their exact names (Kotlin private properties
 *   emit no accessors, so the serial fields are byte-identical);
 * - the 7-arg ctor's positional order is the .messages text codec's
 *   wire contract (split("\u0000") columns feed it) — parameter order
 *   preserved;
 * - toString()'s concatenation order (cat date time title PATH body
 *   type) is oracle-pinned;
 * - accessor METHOD names keep their exact shapes
 *   (getCategory/getDate/...) — Java callers bind to these;
 * - NO data class: no equals minting.
 */
class SyncMessageItem(
    cat: String?,
    mdate: String?,
    mtime: String?,
    mtitle: String?,
    msg: String?,
    mpath: String?,
    mtype: String?,
) : Serializable {
    private var msgCat: String? = cat
    private var msgBody: String? = msg
    private var msgDate: String? = mdate
    private var msgTime: String? = mtime
    private var msgTitle: String? = mtitle
    private var msgPath: String? = mpath
    private var msgType: String? = mtype

    fun getCategory(): String? = msgCat

    fun getDate(): String? = msgDate

    fun getTime(): String? = msgTime

    fun getMessage(): String? = msgBody

    fun getTitle(): String? = msgTitle

    fun getPath(): String? = msgPath

    fun getType(): String? = msgType

    override fun toString(): String =
        msgCat + " " + msgDate + " " + msgTime + " " + msgTitle + " " + msgPath + " " + msgBody + " " + msgType

    companion object {
        private const val serialVersionUID: Long = 1L
    }
}
