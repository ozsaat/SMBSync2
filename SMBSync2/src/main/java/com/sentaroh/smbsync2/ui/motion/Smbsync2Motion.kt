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

/**
 * phase53 "Quiet Confidence" motion tokens. Restrained 150-250ms
 * ease-out transitions only; no decorative perpetual animation.
 * System animator duration scale 0 (animations off / reduce motion)
 * disables every optional transition via [isEnabled], while Compose's
 * own withFrameNanos path also honours the platform scale.
 */
object Smbsync2Motion {
    const val SELECTION_MS = 150
    const val STANDARD_MS = 200
    const val EXPAND_MS = 220

    @JvmStatic
    fun isEnabled(animatorDurationScale: Float): Boolean = animatorDurationScale > 0f
}
