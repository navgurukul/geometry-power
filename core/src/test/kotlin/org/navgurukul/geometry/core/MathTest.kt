package org.navgurukul.geometry.core

import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.math.*
import kotlin.random.Random

class MathTest {
    private fun e(s: String) = Expr.parse(s)
    private fun q(s: String) = Equation.parse(s)

    @Test fun readsWhatPeopleType() {
        assertTrue(same(e("2(x-1)"), e("2x − 2"))); assertTrue(same(e("x²−9"), e("(x-3)(x+3)")))
        assertFalse(same(e("(a+b)^2"), e("a^2+b^2"))); assertFalse(same(e("3x+2"), e("5x")))
        assertTrue(same(e("(x^2-1)/(x-1)"), e("x+1"))); assertTrue(same(e("√50"), e("5√2"))); assertTrue(same(e("|x|"), e("√(x^2)")))
        assertEquals(Rat.of(-9), e("-3^2").exact()); assertEquals(Rat.of(9), e("(-3)^2").exact()); assertEquals(Rat.of(1, 8), e("2^-3").exact())
        assertEquals(14.r, e("2+3×4").exact()); assertEquals(3.0, e("log(2,8)").eval()!!, 1e-9); assertNull(e("1/(x-2)").eval(mapOf("x" to 2.0)))
        assertNull(Expr.parseOrNull("3 + ")); assertNull(Expr.parseOrNull("(x+1")); assertNull(Expr.parseOrNull("99999999999999999999"))
    }
    @Test fun whatItShowsItCanRead() {
        val r = Random(5)
        fun make(d: Int): Expr = when (if (d == 0) r.nextInt(2) else r.nextInt(7)) { 0 -> num(r.nextInt(1, 9)); 1 -> Expr.Var("x"); 2 -> Expr.Add(listOf(make(d - 1), make(d - 1))); 3 -> Expr.Mul(listOf(make(d - 1), make(d - 1)))
            4 -> Expr.Neg(make(d - 1)); 5 -> Expr.Div(make(d - 1), num(r.nextInt(1, 6))); else -> Expr.Pow(make(d - 1), num(r.nextInt(2, 4))) }
        repeat(4000) { val a = make(3); val t = a.show(); val b = Expr.parseOrNull(t); assertNotNull("can't read $t", b)
            for (x in listOf(2.3, -1.7)) { val u = a.eval(mapOf("x" to x)); val v = b!!.eval(mapOf("x" to x)); if (u != null && v != null && Math.abs(u) < 1e12) assertEquals(t, u, v, 1e-6 * (1 + Math.abs(u))) } }
    }
    @Test fun solves() {
        assertEquals(Solutions.Some(listOf(3.r), listOf(3.0)), q("2x+4=10").solve()); assertEquals(Solutions.None, q("x+1=x+2").solve()); assertEquals(Solutions.All, q("2(x+1)=2x+2").solve())
        assertEquals(listOf(2.r, 3.r), (q("x^2-5x+6=0").solve() as Solutions.Some).exact); assertNull((q("x^2=2").solve() as Solutions.Some).exact)
        assertTrue(q("-2x<6").sameAs(q("x>-3"))); assertFalse(q("-2x<6").sameAs(q("x<-3")))
    }
    @Test fun followsAnyRightRouteAndNamesWrongRules() {
        fun bug(a: String, b: String) = (Steps.check(q(a), b) as StepVerdict.Broken).bug
        assertEquals(StepVerdict.Good(false), Steps.check(q("2x+4=10"), "2x=6")); assertEquals(StepVerdict.Good(true), Steps.check(q("2x+4=10"), "x=3")); assertEquals(StepVerdict.Good(false), Steps.check(q("2x+4=10"), "x+2=5"))
        assertEquals(StepVerdict.TrueButNoCloser, Steps.check(q("2x+4=10"), "2x+5=11"))
        assertEquals("moved-without-changing-sign", bug("2x+4=10", "2x=14")); assertEquals("divided-one-term-only", bug("2x+4=10", "x+4=5")); assertEquals("subtracted-the-multiplier", bug("3x=12", "x=9"))
        assertEquals("joined-unlike-terms", bug("2x+4=10", "6x=10")); assertEquals("multiplied-first-term-only", bug("3(x+2)=12", "3x+2=12")); assertEquals("minus-reached-first-term-only", bug("8-(x-2)=4", "8-x-2=4"))
        assertTrue(Steps.check(q("2x=4"), "x = = 2") is StepVerdict.Unreadable)
    }
    /** Every wrong rule must be caught as wrong, on any numbers: the app may never praise a false line. */
    @Test fun neverPraisesAFalseLine() {
        val r = Random(9)
        repeat(3000) {
            val a = r.nextInt(2, 9); val b = r.nextInt(-9, 10); val c = r.nextInt(-5, 6); val d = r.nextInt(-20, 21)
            val eq = Equation(Expr.parse("$a*x+($b)"), Expr.parse("($c)*x+($d)"))
            for ((n, line) in Steps.buggyLines(eq, "x")) { val v = Steps.check(eq, line); if (line.solve() != eq.solve()) assertTrue("$n ${eq.show()} → ${line.show()}", v is StepVerdict.Broken) }
        }
    }

    @Test fun bracketsStayWhereTheyWereWritten() {
        for (t in listOf("5 + (−2)", "5 − (−2)", "x + (y + 2)", "(x + 2) + 3", "3(x + 2) + (−4)")) assertEquals(t, Expr.parse(t).show())
        assertEquals("5 − 2", Expr.parse("5 − 2").show())
        for (t in listOf("−2x", "−2x + 3", "−(−4)", "3 × (−2)", "−x²", "−3(x + 1)", "5 − 2x")) assertEquals(t, Expr.parse(t).show())
        assertEquals(Expr.parse("−2x × (−3)").show(), 6.0, Expr.parse("−2x × (−3)").eval(mapOf("x" to 1.0))!!, 1e-9)
    }
}
