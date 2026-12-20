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
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.smbsync2.ui.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTokensTest {
    @Test
    fun durationsStayInRestrainedRange() {
        assertEquals(150, Smbsync2Motion.SELECTION_MS)
        assertEquals(200, Smbsync2Motion.STANDARD_MS)
        assertEquals(220, Smbsync2Motion.EXPAND_MS)
        for (duration in listOf(Smbsync2Motion.SELECTION_MS, Smbsync2Motion.STANDARD_MS, Smbsync2Motion.EXPAND_MS)) {
            assertTrue("motion duration $duration must be >= 150ms", duration >= 150)
            assertTrue("motion duration $duration must be <= 250ms", duration <= 250)
        }
    }

    @Test
    fun systemAnimationScaleZeroDisablesMotion() {
        assertFalse(Smbsync2Motion.isEnabled(0f))
        assertFalse(Smbsync2Motion.isEnabled(-1f))
        assertTrue(Smbsync2Motion.isEnabled(0.5f))
        assertTrue(Smbsync2Motion.isEnabled(1f))
    }
}
