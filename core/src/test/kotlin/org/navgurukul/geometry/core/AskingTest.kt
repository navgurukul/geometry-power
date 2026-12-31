package org.navgurukul.geometry.core

import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.learn.Find
import org.navgurukul.geometry.core.learn.RateCard

class AskingTest {
    @Test fun rateCardWaitsAndGivesUp() {
        assertFalse(RateCard(opens = 5, finished = 1).show); assertTrue(RateCard(3, 2).show); assertFalse(RateCard(9, 9, rated = true).show)
        val once = RateCard(3, 2).later(); assertFalse(once.show); assertTrue(once.copy(opens = 9).show); assertFalse(once.copy(opens = 9).later().copy(opens = 99).show)
    }
    @Test fun findsTopicsFromPlainWords() {
        val t = mapOf("round" to "The same distance all round circle radius diameter wheel", "corners" to "Three corners of a triangle angle sum outside corner", "volume" to "How much fits inside box can cone volume")
        assertEquals("round", Find.topics("circles confuse me", t).first()); assertEquals("round", Find.topics("raduis", t).first()); assertEquals("corners", Find.topics("how do i find an angle in a triangle", t).first())
        assertEquals("volume", Find.topics("volum", t).first()); assertTrue(Find.topics("zebra", t).isEmpty()); assertTrue(Find.topics("", t).isEmpty())
    }
}
