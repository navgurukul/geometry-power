package org.navgurukul.geometry.kit

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class SoundsTest {
    /** Take the first drum away, and what is left must start exactly the asked time later (or at once, when it comes first). */
    @Test fun theGapBetweenTwoStrikesIsExact() { for (ms in listOf(0.0, 3.0, 11.5, 29.0, 250.0, -29.0)) { val both = Sounds.twoStrikes(ms, 170.0, 230.0); val one = Sounds.twoStrikes(ms, 170.0, 0.0); val rest = both.indices.map { both[it] - one[it] }; val other = Sounds.twoStrikes(ms, 0.0, 230.0)
        fun starts(b: List<Int>) = b.indexOfFirst { abs(it) > 60 } * 1000.0 / Sounds.RATE
        assertEquals(maxOf(ms, 0.0), starts(rest), 0.2); assertEquals(maxOf(-ms, 0.0), starts(both.indices.map { both[it] - other[it] }), 0.2); assertTrue("loud, never cut off at the top", both.maxOf { abs(it.toInt()) } in 8000..31999) } }
    @Test fun silentWhenSoundIsOff() { for (on in listOf(false, true)) { val heard = ArrayList<ShortArray>(); Sounds(on).apply { speaker = { heard += it }; strikes(20.0); note(440.0); thud(); pop(); good() }; assertEquals("two strikes are one piece of sound", if (on) 6 else 0, heard.size) } }
}
