package org.navgurukul.geometry.core.geo

import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.geo.Exact.Typed.*
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.core.math.r
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

class ExactTest {
    private fun x(t: String) = Exact.parse(t) ?: throw AssertionError("can't read '$t'")
    private fun close(a: Double, b: Double, by: Double = 1e-9) = abs(a - b) <= by * (1 + abs(a) + abs(b))
    private fun Random.rat(most: Int = 12) = Rat.of(nextInt(-most, most + 1), nextInt(1, 8))
    /** A random sum of pieces and its value worked out apart from the class. */
    private fun Random.sum(pi: Boolean = true): Pair<Exact, Double> { var e = Exact.ZERO; var d = 0.0; repeat(nextInt(1, 4)) { val q = rat(); val n = nextInt(1, 60); val k = if (pi) nextInt(0, 3) else 0; e += Exact.root(n) * Exact.PI.pow(k) * Exact.of(q); d += q.toDouble() * sqrt(n.toDouble()) * Math.pow(PI, k.toDouble()) }; return e to d }

    @Test fun readsEveryWayOfTyping() {
        val five2 = Exact.root(50)
        for (t in listOf("5√2", "√50", " 5 √ 2 ", "5√(2)", "5*√2", "5×√2", "5·√2", "5 x √2", "5sqrt2", "5sqrt(2)", "5 SQRT( 2 )", "5 root 2", "5root2", "5 square root of 2", "√2×5", "10/√2", "10/2√2×2", "√2·5", "√25√2", "√25*√2", "(5√2)", "5(√2", "5√2.", "5√2 cm", "5√2cm", "x = 5√2", "AB=5√2 cm", "=5√2", "5√2 ≈ 7.07", "50^(1/2)", "50^0.5", "2√2+3√2", "√8 + 3√2", "7√2−2√2", "+5√2", "(10√2)/2", "10√2/2", "5·2^(1/2)", "50/(5√2)", "５√２", "√(1+49)", "√(5²+5²)", "√(5^2+5^2)", "5√2 units"))
            assertTrue("$t read as ${Exact.parse(t)}", five2 in Exact.readings(t))
        for ((t, v) in mapOf("25/2" to 12.5, "12.5" to 12.5, "12 1/2" to 12.5, "12½" to 12.5, "12 ½" to 12.5, "1/2" to .5, "½" to .5, ".5" to .5, "0.50" to .5, "5." to 5.0, "−3/4" to -.75, "-0.75" to -.75, "–¾" to -.75, "-2 1/2" to -2.5, "- 7" to -7.0, "1,250" to 1250.0, "1,00,000" to 100000.0, "12,34,567.5" to 1234567.5, "40°" to 40.0, "40 degrees" to 40.0, "40 deg" to 40.0, "25 cm²" to 25.0, "25 sq cm" to 25.0, "25 cm^2" to 25.0, "25cm2" to 25.0, "25 square units" to 25.0,
            "9 m" to 9.0, "9 metres" to 9.0, "8 cubic metres" to 8.0, "3:2" to 1.5, "3÷2" to 1.5, "50%" to .5, "×3" to 3.0, "3 times" to 3.0, "2^3" to 8.0, "2³" to 8.0, "2⁻¹" to .5, "2^-1" to .5, "∠ABC = 40°" to 40.0, "∛27" to 3.0, "8^(1/3)" to 2.0, "0" to 0.0, "007" to 7.0, "about 28" to 28.0, "~28" to 28.0, "3 × 4" to 12.0, "3x4" to 12.0, "2(3+4)" to 14.0, "6/2/3" to 1.0, "3--2" to 5.0, "5 + -2" to 3.0, "1.414..." to 1.414, "10 sin 30°" to 5.0, "10 cos(60)" to 5.0, "sin 30° = 1/2" to .5, "3*tan45" to 3.0, "7.0710678118654755" to 7.0710678118654755, "1/0.5" to 2.0, "r=7" to 7.0, "15 cm." to 15.0, "5 1/2 cm" to 5.5, "7.07 (approx)" to 7.07, "28.3 approx." to 28.3, "5 squared" to 25.0, "2 cubed" to 8.0, "4 cm squared" to 4.0, "(3+2√(4)) m" to 7.0, "-(2-5)" to 3.0))
            assertEquals("'$t'", v, x(t).toDouble(), 1e-12)
        val nine = Exact.PI * 9
        for (t in listOf("9π", "9pi", "9 Pi", "9PI", "9*π", "9 × pi", "π9", "π×9", "3²π", "3^2 π", "π(3)^2", "π3²", "18π/2", "9π cm²", "Area = 9π", "(9π)", "36π/4", "9 π sq. cm", "4.5π × 2", "9𝜋", "9 pie")) assertEquals(t, nine, x(t))
        assertEquals(Exact.of(3) + Exact.root(5) * 2, x("3 + 2√5")); assertEquals(x("3+2√5"), x("2√5+3")); assertEquals(x("(1+√5)/2"), x("1/2 + √5/2")); assertEquals(x("25π/4"), x("6.25π")); assertEquals(x("√3/2"), x("√(3/4)")); assertEquals(x("√3/2"), x("1.5/√3"))
        assertEquals(x("√3 + 1"), x("2/(√3 − 1)")); assertEquals(x("50(√3+1)/2"), x("50/(√3-1)")); assertEquals(x("1+√2"), x("√(3+2√2)")); assertEquals(x("2+√3"), x("tan 75")); assertEquals(x("√3"), x("1/tan30°")); assertEquals(x("√0.5"), x("√2/2")); assertEquals(x("√3"), x("√√9"))
        assertEquals(x("10/π"), x("20/(2π)")); assertEquals(x("π²"), x("π*π")); assertEquals(x("√(9π²)"), x("3π"))
        // Written as people do on one line: both readings are kept.
        assertEquals(listOf(x("3√3/2"), x("√3/2")), Exact.readings("3/2√3")); assertTrue(x("1/(2π)") in Exact.readings("1/2π"))
    }
    @Test fun turnsAwayWhatIsNotANumber() {
        for (t in listOf("", " ", "abc", "x", "5x", "2x+1", "5 6", "3,4", "1,2,3", "1:2:3", "√", "√-4", "5+", "*", "/2", "1/0", "1/(√4-2)", "5)", "()", "3..4", "1.2.3", "--", "π/", "cm", "√(−1)", "2 3/2", "√√2", "1/(1+π)", "9".repeat(40), "2^99", "5 = ", "=", "sin 40", "tan 90", "hello 5", "?", "0^-1", "5√", "\uD83D\uDE00", "2 1/0")) { val e = Exact.parse(t); if (t == "5 = ") assertEquals(Exact.of(5), e) else assertNull("'$t' read as $e", e) }
        assertEquals("cm", Exact.unit("5√2 cm")); assertEquals("cm²", Exact.unit("25 cm^2")); assertEquals("cm²", Exact.unit("25cm²")); assertEquals("°", Exact.unit("40°")); assertNull(Exact.unit("5√2")); assertNull(Exact.unit("9π"))
    }
    @Test fun neverCrashesOnAnyTyping() { val r = Random(1); val bits = listOf("1", "2", "50", ".", "√", "π", "(", ")", "+", "−", "×", "/", " ", "^", "²", "½", "cm", "sin", "x", "=", ",", "%", "°", "root", "pi", "0", "…", "⁻", "s", "t", ":", "≈")
        repeat(60_000) { val t = (0..r.nextInt(8)).joinToString("") { bits.random(r) }; Exact.parse(t); Exact.unit(t); Exact.root(7).judge(t) } }

    @Test fun arithmeticAgreesWithDecimals() { val r = Random(2)
        repeat(20_000) { val (a, u) = r.sum(); val (b, v) = r.sum(); assertTrue(close(a.toDouble(), u)); assertTrue(close((a + b).toDouble(), u + v)); assertTrue(close((a - b).toDouble(), u - v)); assertTrue(close((a * b).toDouble(), u * v))
            assertEquals(a, a + b - b); assertEquals(a * b, b * a); assertTrue(a.same(a)); assertEquals(a.compareTo(b), if (a == b) 0 else u.compareTo(v)); assertEquals(a - b, -(b - a)) } }
    @Test fun dividesByRootsAndSumsOfRoots() { val r = Random(3)
        repeat(8_000) { val (a, u) = r.sum(); val (b, v) = r.sum(pi = false); if (!b.isZero) try { val q = a / b; assertTrue("$a ÷ $b = $q", close(q.toDouble() * v, u, 1e-6)); assertEquals(a, q * b) } catch (e: ArithmeticException) { assertTrue("overflow", e.message.orEmpty().contains("overflow")) } }
        assertThrows(ArithmeticException::class.java) { Exact.ONE / 0 }; assertThrows(ArithmeticException::class.java) { Exact.ONE / (Exact.PI + 1) } }
    /** Equal values reached by different routes are the same object in the end; different ones never are. */
    @Test fun sameNeverFailsOnEqualValues() { val r = Random(4)
        repeat(20_000) { val n = r.nextInt(1, 400); val k = r.nextInt(1, 40); assertEquals(Exact.root(n) * k, Exact.root(n * k * k)); assertEquals(Exact.root(n), Exact.root(Rat.of(n.toLong() * k, k.toLong()))); assertEquals(Exact.of(n), Exact.root(n).pow(2)); assertEquals(Exact.root(n), Exact.of(n) / Exact.root(n))
            assertEquals(Exact.root(Rat.of(n, k)), Exact.root(n) / Exact.root(k)); val (a, _) = r.sum(false); val (b, _) = r.sum(false); val (c, _) = r.sum(false); assertEquals((a + b) * c, a * c + b * c); assertEquals((a + b).pow(2), a * a + a * b * 2 + b * b); assertEquals(a == b, abs(a.toDouble() - b.toDouble()) < 1e-10) }
        assertEquals(Exact.of(2), Exact.of(2.0)); assertEquals(Exact.of(Rat.of(1, 3)), Exact.of(1 / 3.0)); assertEquals(Exact.of(Rat.of(27, 10)), Exact.of(2.7f.toString().toDouble())) }
    @Test fun rootsHaveNoSquareLeftInside() { for (n in 1L..5000L) { val t = Exact.root(n).show(); val inside = t.substringAfter('√', "1").toLong(); for (p in 2L..70L) assertTrue(t, inside % (p * p) != 0L); assertTrue(close(Exact.root(n).toDouble(), sqrt(n.toDouble()))) }
        assertEquals("999983", Exact.root(999983L * 999983L).show()); assertEquals("3037000499", Exact.root(3037000499L * 3037000499L).show()); assertEquals(1, Exact.root(9_000_000_000_000_000_001L).show().count { it == '√' }) }
    @Test fun showsAsInABookAndReadsItsOwnWriting() {
        for ((t, s) in listOf("√50" to "5√2", "9pi" to "9π", "1.5√3" to "3√3/2", "25-25/4π" to "25 − 25π/4", "sin 15" to "(√6 − √2)/4", "cos 75" to "(√6 − √2)/4", "10/π" to "10/π", "3√2/(2π)" to "3√2/(2π)", "tan(22+8)" to "√3/3", "π√3*2" to "2π√3", "(1+√5)/2" to "(1 + √5)/2", "−√2/2" to "−√2/2", "4π-16" to "4π − 16", "π²/4" to "π²/4", "0/5" to "0", "-π" to "−π", "√2-1" to "√2 − 1", "−3/4" to "−3/4", "2√5+3" to "3 + 2√5", "π/2" to "π/2")) assertEquals(t, s, if (t.startsWith("tan(")) Exact.tan(30)!!.show() else x(t).show())
        val r = Random(5); repeat(20_000) { val (a, _) = r.sum(); assertEquals(a.show(), a, Exact.parse(a.show())); val b = a / Exact.PI.pow(r.nextInt(0, 4)); assertEquals(b.show(), b, Exact.parse(b.show())) } }
    @Test fun anglesWithTidyValues() { for (d in -720..720) { val v = listOf(Exact.sin(d), Exact.cos(d), Exact.tan(d)); val a = d * PI / 180
            if (d % 15 != 0) assertTrue(v.all { it == null }) else { assertEquals(sin(a), v[0]!!.toDouble(), 1e-12); assertEquals(cos(a), v[1]!!.toDouble(), 1e-12); if (Math.floorMod(d, 180) == 90) assertNull(v[2]) else assertEquals(tan(a), v[2]!!.toDouble(), 1e-9); assertEquals(Exact.ONE, v[0]!!.pow(2) + v[1]!!.pow(2)) } }
        assertEquals("√3/2", Exact.sin(60)!!.show()); assertEquals("2 − √3", Exact.tan(15)!!.show()); assertEquals("0", Exact.cos(90)!!.show()) }
    @Test fun judgesRoundedAnswersFairly() {
        val nine = Exact.PI * 9; for (t in listOf("28.27", "28.3", "28.2", "28", "28.26", "28.274", "28.30", "198/7", "28.29", "28.28 cm²", "3.14*9", "22/7 × 9", "about 28.3")) assertEquals(t, ROUNDED, nine.judge(t)); for (t in listOf("9π", "9 pi")) assertEquals(SAME, nine.judge(t)); for (t in listOf("27", "28.4", "30", "3", "9", "28.5", "8π")) assertEquals(t, OFF, nine.judge(t)); assertEquals(UNREAD, nine.judge("nine"))
        for (t in listOf("7.07", "7.1", "7.071", "7.0710678")) assertEquals(ROUNDED, x("5√2").judge(t)); for (t in listOf("7", "7.2", "7.17", "50", "7.08001")) assertEquals(t, OFF, x("5√2").judge(t)); assertEquals(ROUNDED, x("1/3").judge("0.33")); assertEquals(OFF, x("1/3").judge("0.3")); assertEquals(ROUNDED, x("1/3").judge("0.3", 1))
        for (t in listOf("26", "25.5", "25.1", "25.07", "24")) assertEquals(if (t == "25.1") ROUNDED else OFF, x("2√157").judge(t)); for (t in listOf("25", "25.0", "25.05", "25.06")) assertEquals(t, ROUNDED, x("2√157").judge(t)); for (t in listOf("-7.1", "-7.07")) assertEquals(ROUNDED, (-x("5√2")).judge(t)); for (t in listOf("-7.2", "-7.06", "7.07")) assertEquals(t, OFF, (-x("5√2")).judge(t))
        for (t in listOf("12", "13", "12.4")) assertEquals(OFF, x("12.5").judge(t)); assertEquals(SAME, x("12.5").judge("25/2")); assertEquals(SAME, x("√3/2").judge("3/2√3")); assertEquals(OFF, x("5").judge("5.01")); assertEquals(ROUNDED, Exact.PI.judge("22/7")); assertEquals(ROUNDED, Exact.PI.judge("3.14"))
        val r = Random(6); repeat(5_000) { val (a, v) = r.sum(); if (a.rational == null && abs(v) > 0.2) { assertEquals(SAME, a.judge(a.show())); assertEquals("$a", ROUNDED, a.judge(a.about(2), 1)); assertEquals("$a", OFF, a.judge(Exact.of(Math.round(v * 1.2 * 1000) / 1000.0).show())) } } }
    @Test fun findsSimpleFractions() { val r = Random(7); repeat(20_000) { val q = Rat.of(r.nextInt(-5000, 5000), r.nextInt(1, 1000)); assertEquals(q, Exact.rat(q.toDouble())) }; repeat(2000) { assertNull(Exact.rat(sqrt(r.nextInt(2, 50).let { if (sqrt(it.toDouble()) % 1.0 == 0.0) 2 else it }.toDouble()) * r.nextInt(1, 9))) }
        assertEquals("7.07", Exact.root(50).about()); assertEquals("−7.1", (-Exact.root(50)).about(1)); assertEquals("12", Exact.of(12).about()); assertEquals("0.05", Exact.of(Rat.of(1, 20)).about()); assertEquals(7.r, Exact.of(7).rational); assertEquals("6 + 3√2", (3 * (Exact.root(2) + 2)).show()); assertEquals("2 − √2", (2 - Exact.root(2)).show()) }
}
