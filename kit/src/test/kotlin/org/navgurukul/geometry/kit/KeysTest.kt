package org.navgurukul.geometry.kit

import org.junit.Assert.assertEquals
import org.junit.Test

class KeysTest {
    private fun line(keys: String, max: Int = 12) = keys.fold("") { v, k -> typed(v, k.toString(), max) }
    @Test fun aLoneZeroGivesWayToADigit() {
        for ((keys, want) in listOf("07" to "7", "000" to "0", "0301" to "301", "0.05" to "0.05", "100" to "100", "x+03" to "x+3", "1.00" to "1.00", "−05" to "−5", "0x" to "0x", "20" to "20", "3/02" to "3/2")) assertEquals(keys, want, line(keys))
    }
    @Test fun nothingGrowsPastTheEnd() { assertEquals("1234", line("123456", 4)); assertEquals("5", typed("0", "5", 1)) }
    @Test fun quoteMarksHideAndApostrophesStay() {
        for ((said, shown) in listOf("Say 'x' now" to "Say x now", "Choose 'can't tell' here" to "Choose can't tell here", "It's Noor's 'true cloth'." to "It's Noor's true cloth.", "'a' and 'b'" to "a and b")) assertEquals(shown, quoted(said).text)
    }
}
