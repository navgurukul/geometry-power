package org.navgurukul.geometry.core.geo

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

internal fun String.f() = Fact.read(this) ?: error("cannot read $this")

class FactTest {
    private val fig = Figure().free("A", 0, 0).free("B", 6, 0).free("C", 0, 8).free("D", 6, 8).mid("M", "BC").face("ABDC")

    @Test fun theSameFactWrittenTwoWaysIsEqual() {
        for ((a, b) in listOf("∠ABC = ∠DEF" to "∠FED = ∠CBA", "AB = CD" to "DC = BA", "∠ABC = 40" to "∠CBA = 40°", "AB ∥ CD" to "DC // BA", "AB ⟂ CD" to "CD ⟂ BA", "A-B-C" to "C-B-A", "M mid AB" to "M mid BA",
            "ABC ≅ DEF" to "EFD ≅ BCA", "ABC ~ DEF" to "CBA ~ FED", "∠ABC + ∠BCA + ∠CAB = 180" to "∠CAB + ∠CBA + ∠ACB = 180", "∠ACD = ∠CAB + ∠ABC" to "∠CBA + ∠BAC = ∠DCA", "O: A B C" to "O: C A B",
            "AB/CD = EF/GH" to "GH/EF = CD/AB", "AB/CD = EF/GH" to "AB/EF = CD/GH", "AB/CD = 1/2" to "CD/AB = 2/1", "∠AOB = 2∠ACB" to "2∠BCA = ∠BOA", "ABCD parallelogram" to "CBAD parallelogram", "area ABC = area DEF" to "area FED = area CAB")) {
            assertEquals("$a and $b", a.f(), b.f()); assertEquals(a.f().hashCode(), b.f().hashCode()) }
        for ((a, b) in listOf("∠ABC = ∠DEF" to "∠ACB = ∠DEF", "A-B-C" to "B-A-C", "ABC ≅ DEF" to "ABC ≅ DFE", "AB/CD = 1/2" to "AB/CD = 2/1", "AB = CD" to "AB ∥ CD", "ABCD parallelogram" to "ABDC parallelogram", "∠ABC = 40" to "∠ABC = 41")) assertNotEquals(a.f(), b.f())
        assertNull(Fact.read("hello")); assertNull(Fact.read("AB = ")); assertNull(Fact.read("AB = ∠ABC")); assertNull(Fact.read("ABC ≅ DE"))
    }

    @Test fun trueFactsHoldAndFalseOnesDoNot() {
        for (t in listOf("AB = CD", "BC = AD", "AB = 6", "BC = 10", "∠BAC = 90", "∠ABC = ∠DCB", "AB ∥ CD", "AB ⟂ AC", "B-M-C", "M mid BC", "ABC ≅ DCB", "ABC ~ DCB", "M: A B C D", "?: A B C D", "∠ABC + ∠ACB = 90", "AB/AC = 3/4", "BC/BM = 2/1",
            "ABDC parallelogram", "area ABM = area ACM", "AB/CD = AC/BD", "MA = MB", "∠AMC = 2∠ABC", "AB + AC = 14")) assertTrue(t, t.f().holds(fig))
        for (t in listOf("AB = AC", "∠BAC = 89", "AB ∥ BC", "AB ⟂ BC", "B-C-M", "M mid AB", "ABC ≅ CDB", "A: B C", "?: A B M C", "∠ABC + ∠ACB = 91", "AB/AC = 4/3", "ABCD parallelogram", "area ABC = area ABM")) assertFalse(t, t.f().holds(fig))
        assertTrue("AB = 6.05".f().holds(fig, 0.01)); assertFalse("AB = 6.05".f().holds(fig, 0.005)); assertTrue("∠BAC = 90.4".f().holds(fig, 0.01))
        assertFalse("nothing makes sense when points meet", "∠ABC = 90".f().holds(fig.drag("A", P(6, 0))))
    }

    @Test fun plainWords() {
        assertEquals("∠ABC = 40°", "∠ABC = 40".f().say()); assertEquals("AB = 5√2", "AB = 5√2".f().say()); assertEquals("∠ABC + ∠BCA + ∠CAB = 180°", SumIs("ABC", "BCA", "CAB", to = 180).say())
        assertEquals("∠ACD = ∠BAC + ∠ABC", "∠ACD = ∠BAC + ∠ABC".f().say()); assertEquals("2 × ∠ACB + ∠AOB = 360°", "2∠ACB + ∠AOB = 360".f().say())
        assertEquals("MN is half of BC", Ratio("MN", "BC", 1, 2).say()); assertEquals("AB : CD = 2 : 3", Ratio("AB", "CD", 2, 3).say()); assertEquals("B is on the line between A and C", "A-B-C".f().say())
        assertEquals("angle A B C equals 40 degrees", "∠ABC = 40".f().spoken()); assertEquals("triangle A B C is exactly the same as triangle D E F", "ABC ≅ DEF".f().spoken()); assertEquals("A B is parallel to C D", "AB ∥ CD".f().spoken())
        assertEquals(listOf("5", "2.5", "5√2", "1/3", "3.33", "−2", "√3"), listOf(5.0, 2.5, 7.0710678118654755, 1 / 3.0, 3.333, -2, 1.7320508075688772).map { neat(it) })
        assertEquals(listOf("A1", "B′", "C"), letters("A1B′C")); assertEquals(setOf("A", "B", "C"), "∠ABC = 40".f().points())
    }

    /** Moving, turning, growing or mirroring a figure changes no fact about shape. */
    @Test fun factsSurviveMoves() { val rng = Random(5); val ts = listOf("AB = CD", "∠BAC = 90", "AB ∥ CD", "ABC ≅ DCB", "M mid BC", "M: A B C D", "AB/AC = 3/4", "∠AMC = 2∠ABC", "∠ABC + ∠ACB = 90", "ABDC parallelogram", "B-M-C").map { it.f() }
        repeat(2000) { val by = rng.nextDouble() * 360; val k = 0.1 + rng.nextDouble() * 9; val to = P(rng.nextDouble() * 50, rng.nextDouble() * 50); val m = rng.nextBoolean()
            val g = Figure.of("ABCDM", *"ABCDM".map { c -> spin(fig["$c"].let { if (m) P(-it.x, it.y) else it } * k, P.O, by) + to }.toTypedArray()); for (t in ts) assertTrue("$t", t.holds(g)); assertFalse("AB = AC".f().holds(g)) } }

    /** Every fact is 0 off when true and grows smoothly from it, which is what lets a figure be nudged until a fact holds. */
    @Test fun figuresCanBeNudgedUntilAnyFactHolds() { val rng = Random(7); val base = Figure.of("ABCDEF", P(0, 0), P(5, 1), P(2, 5), P(8, 0), P(12, 2), P(9, 5)).join("AB", "DE")
        for (t in listOf("AB = CD", "∠ABC = ∠DEF", "∠ABC = 90", "AB = 7", "AB ∥ CD", "AB ⟂ EF", "A-B-D", "C mid AE", "A: B C D", "?: A B C D", "ABC ≅ DEF", "ABC ≅ FED", "ABC ~ EFD", "∠ABC + ∠DEF = 180", "AB/CD = EF/BC", "AB = 2CF", "AB touches E", "ABCD parallelogram", "area ABC = area DEF")) {
            val f = t.f(); val done = (0 until 30).count { base.shake(rng).fit(listOf(f))?.let { g -> f.holds(g, 1e-8) } == true }; assertTrue("$t only $done of 30", done >= 20) } }
}
