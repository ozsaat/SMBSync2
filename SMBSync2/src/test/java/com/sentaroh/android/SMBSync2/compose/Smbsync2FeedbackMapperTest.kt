@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT
HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF
CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR
THE USE OR OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.android.SMBSync2.compose

import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.compose.components.Smbsync2BannerTone
import com.sentaroh.android.SMBSync2.compose.components.smbsync2BannerIconRes
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * phase50 oracle for the shared feedback banner tone -> icon table.
 * Colour roles stay Compose-theme-bound; the semantic tone mapping is
 * pure and pinned here.
 */
class Smbsync2FeedbackMapperTest {
    @Test
    fun bannerToneMapsToSemanticIcon() {
        assertEquals(R.drawable.ms_info, smbsync2BannerIconRes(Smbsync2BannerTone.INFO))
        assertEquals(R.drawable.ms_warning, smbsync2BannerIconRes(Smbsync2BannerTone.WARNING))
        assertEquals(R.drawable.ms_error, smbsync2BannerIconRes(Smbsync2BannerTone.ERROR))
    }
}
