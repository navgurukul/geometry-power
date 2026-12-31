package org.navgurukul.geometry.core.geo

import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.geo.Exact.Typed.*
import org.navgurukul.geometry.core.math.Rat
import kotlin.random.Random

/** Odd typing, odd figures and odd claims: the ways a topic builder or a learner could make this package say something untrue. */
class HardCasesTest {
    private fun ps(vararg v: Number) = v.toList().chunked(2).map { (x, y) -> P(x, y) }
    private val m = Figure().free("A", 0, 0).free("B", 6, 0).free("C", 2, 5).mid("M", "AB").face("ABC")
    /** Recipes made of the steps that [randomProblem] leaves out. */
    private fun recipe(r: Random): Figure { while (true) try { var f = Figure().free("A", r.nextInt(9), r.nextInt(9)).free("B", r.nextInt(9), r.nextInt(9)).free("C", r.nextInt(9), r.nextInt(9)).face("ABC"); if (f.room() < 0.7) continue; val names = "DEFGHJ".map { "$it" }; var k = 0
        repeat(r.nextInt(1, 4)) { step -> val x = names[k]; val (a, b, c) = f.points.shuffled(r); val deg = listOf(30.0, 40.0, 60.0, 90.0, 120.0, -50.0, -90.0, 25.0).random(r); val l = "l$step"
            f = when (r.nextInt(13)) { 0 -> f.at(x, a, b, f.size * 0.6, deg).join(a + x, a + b, b + x); 1 -> f.copy(x, a, b, a + c, deg).join(a + x, a + b, a + c, b + x); 2 -> f.copy(x, a, b, a + b, deg).join(a + x, a + b, b + x); 3 -> f.spin(x, b, a, deg).join(a + x, a + b, b + x); 4 -> f.grow(x, b, a, listOf(0.5, 2.0, 1.5, 3.0).random(r)).join(a + x, c + x, a + b)
                5 -> f.ray(l, a, b, deg).meet(x, l, b + c).join(a + x, b + c, a + b, c + a); 6 -> f.ray(l, a, b, b + c + a, back = r.nextBoolean()).meet(x, l, b + c).join(a + x, b + c, a + b, c + a); 7 -> f.inside("i$l", x, "ABC").join(x + "A", x + "B", x + "C"); 8 -> f.square(l, a, b + c).meet(x, l, b + c).join(a + x, b + c); 9 -> f.square(l, a, b + c).on(x, l, 0.6).join(a + x, b + c, x + b)
                10 -> { val y = names[++k]; f.circle("k$l", a, f.size * 0.3).touch(x, b, "k$l", 0).touch(y, b, "k$l", 1).join(b + x, a + x, a + y, b + y, x + y, a + b) }; 11 -> f.flip(x, a, b + c).join(b + x, c + x, a + b, a + c, b + c); else -> f.around("k$l", x, "ABC").join(x + "A", x + "B", x + "C") }; k++ }
        if (f.room() > 0.3) return f } catch (_: IllegalArgumentException) { } }
    private fun claim(f: Figure, r: Random): Fact? { val p = f.points; fun n(k: Int) = p.shuffled(r).take(k).joinToString("")
        return Fact.read(when (r.nextInt(12)) { 0 -> "${n(2)} = ${n(2)}"; 1 -> "∠${n(3)} = ∠${n(3)}"; 2 -> "∠${n(3)} = ${listOf(30, 60, 90, 45, 180).random(r)}"; 3 -> "${n(2)} ∥ ${n(2)}"; 4 -> "${n(2)} ⟂ ${n(2)}"; 5 -> "${n(3)} ≅ ${n(3)}"; 6 -> "${n(3)} ~ ${n(3)}"; 7 -> n(3).toList().joinToString("-"); 8 -> n(3).let { "${it[0]} mid ${it.drop(1)}" }; 9 -> if (p.size > 3) "?: ${n(4)}" else "∠ABC + ∠BCA + ∠CAB = 180"; 10 -> "area ${n(3)} = area ${n(3)}"; else -> "∠${n(3)} = 2∠${n(3)}" }) }

    /** Always is checked against pictures the verdict never saw, Never by looking for a picture where the claim holds. */
    @Test fun verdictsStandUp() { val r = Random(5); var always = 0; var never = 0; var slips = 0
        repeat(130) { n -> val f = recipe(r); val s = Random(n); val other = f.shake(s)
            // Half the claims hold in some other picture of the same recipe: most of those are Always, and the rest are the lucky pictures that could fool it.
            val c = (if (n % 2 == 0) claim(f, r) else generateSequence { claim(f, r) ?: "AB = AB".f() }.take(80).firstOrNull { it.holds(other) && it != "AB = AB".f() }) ?: return@repeat
            when (val v = f.verdict(c, r)) { is Verdict.Always -> { always++; repeat(30) { val g = f.shake(s); assertTrue("Always, but not $c in $g", c.holds(g, 1e-5)) } }; is Verdict.Sometimes -> { assertTrue(c.holds(v.yes)); assertFalse(c.holds(v.no)) }
                is Verdict.Never -> { never++; assertFalse(c.holds(v.no)); if ((0 until 6).any { val g = f.shake(s); c.holds(g) || g.fit(listOf(c))?.let { it.room() > 0.5 && c.holds(it) } == true }) slips++ } } }
        println("SIM verdicts: Always $always, all sound; Never $never, of which $slips can hold after all"); assertTrue(always > 25); assertTrue("$slips of $never", slips <= 0.015 * never) }
    @Test fun whatIsNotEvenAClaimIsNeverAlways() { val r = Random(1); for (f in listOf("?: A M B C".f(), "?: A C M B".f(), Parallel("AA", "BC"), SameAngle("AAB", "ABC"), Claim("no", "no number", emptyList()) { Double.NaN })) assertTrue("$f", m.verdict(f, r) is Verdict.Never)
        assertTrue(m.verdict("A-M-B".f(), r) is Verdict.Always); assertTrue(m.verdict("AM = 1/2AB".f(), r) is Verdict.Always); assertTrue(m.verdict("CM ⟂ AB".f(), r) is Verdict.Sometimes)
        // A huge circle passes close to everything, which does not put everything on it.
        val flat = pic("ABCD", 0, 0, 6, 0, 3, 1e-7, 2, 5); assertFalse("?: A B C D".f().holds(flat, 1e-3)); val c = Circle(P(1, 2), 3.0); repeat(500) { val on = List(4) { c.at(r.nextDouble(360.0)) }; val g = Figure.of("ABCD", *on.toTypedArray()); if (g.room() > 0.2) { assertTrue("?: A B C D".f().holds(g)); assertFalse("?: A B C D".f().holds(g.drag("D", c.c + (on[3] - c.c) * 1.05), 1e-3)) } } }

    @Test fun reasonsSoundlyFromEveryStep() { val r = Random(7); var facts = 0; var forms = 0
        repeat(80) { val f = recipe(r); val q = Reasoner(f.facts(), f); val all = q.all().map { it.first }; facts += all.size; val more = f.rows() + f.rings()
            val gs = List(3) { f.shake(r, sameOrder = true) } + q.figure.loose().let { l -> List(2) { l.shake(r, q.given + more, sameOrder = true) } }
            for (g in listOf(q.figure) + gs.filter { g -> (q.given + more).all { it.holds(g, 1e-7) } && f.sameLayout(g) && g.room() > 0.05 }) for (x in all) assertTrue("$x is off by ${x.off(g)} in $g, from ${q.given}", x.holds(g, 1e-4))
            for (x in all.shuffled(r).take(5)) { assertFalse("$x", q.check(x) is Judged.False); for (y in others(x)) { forms++; assertEquals(x, y); assertEquals(x.hashCode(), y.hashCode()); assertTrue("$y, though $x", q.follows(y)); assertFalse("$y", q.check(y) is Judged.False) } } }
        println("SIM reasoner: $facts facts from other steps, $forms rewordings") }
    private fun others(x: Fact): List<Fact> = when (x) { is SameLength -> listOf(SumIs(listOf(x.x), listOf(x.y)), Ratio(x.y, x.x, Rat.ONE), SameLength(x.y, Side(x.x.b, x.x.a)), Ratio(x.x, x.y, x.y, x.y)); is SameAngle -> listOf(SumIs(listOf(x.x), listOf(x.y)), Ratio(x.x, x.y, Rat.ONE)); is AngleIs -> listOf(SumIs(listOf(x.x), emptyList(), x.deg), SumIs(listOf(x.x, x.x), emptyList(), x.deg.toDouble() * 2)); is LengthIs -> listOf(SumIs(listOf(x.x), emptyList(), x.len))
        is Ratio -> if (x.c == null && x.k.n < 6 && x.k.d < 6) listOf(Ratio(x.b, x.a, Rat.ONE / x.k), SumIs(List(x.k.d.toInt()) { x.a }, List(x.k.n.toInt()) { x.b })) else emptyList(); is Parallel -> listOf(Parallel(x.y, x.x)); is SquareOn -> listOf(SquareOn(x.y, x.x)); else -> emptyList() }
    /** In a figure pressed flat every corner is 0, so true things seem to fail there. Such a picture must never be held up against a learner. */
    @Test fun aSquashedFigureProvesNothing() { val f = Figure().free("A", 1, 6).free("B", 0, 0).free("C", 7, 1).face("ABC").ray("l", "A", "B", "BCA").meet("D", "l", "BC").join("AD", "BC"); val given = f.facts(); val r = Reasoner(given, f); val true_ = "AB/BD = BC/AB".f(); assertTrue(r.follows(true_)); val few = Reasoner(given, f, setOf(Reason.SAME))
        for (s in 1..12) { assertNull(few.counterexample(true_, Random(s))); r.counterexample("AD = AC".f(), Random(s))?.let { assertTrue(it.room() >= 0.1) } } }
    @Test fun factsAreTrueWhereverItIsPulled() { val r = Random(6); repeat(400) { val f = recipe(r); for (g in listOf(f, f.shake(r), f.turned(33.0), f.drag("A", P(r.nextDouble(9.0), r.nextDouble(9.0))))) if (g.room() > 0.01) for (x in g.facts()) assertTrue("$x off ${x.off(g)} in $g", x.holds(g, 1e-6)) } }
    @Test fun aBadDragLeavesTheFigureWhole() { val nan = Double.NaN; val q = Figure().free("A", 0, 0).free("B", 0, 0).on("X", "AB", 0.5).circle("k", "A", 2.0).on("Y", "k", 30.0)
        for (to in listOf(P(nan, 1.0), P(1.0, nan), P(1e300, 1.0), P(Double.POSITIVE_INFINITY, 0.0), P(0, 0))) { for (n in m.points) assertEquals(m.points, m.drag(n, to).points); for (n in q.points) assertEquals(q.points, q.drag(n, to).points) }; assertEquals(m.points, m.drag("Z", P(1, 1)).points) }

    @Test fun readsFactsAsPeopleWriteThem() {
        for ((t, s) in listOf("∠ABC ≅ ∠DEF" to "∠ABC = ∠DEF", "AB ≅ CD" to "AB = CD", "180 = ∠ABC + ∠CBD" to "∠ABC + ∠CBD = 180°", "5 = AB" to "AB = 5", "∠ABC = 180 − ∠CBD" to "∠ABC + ∠CBD = 180°", "∠ABC = 180 - ∠CBD" to "∠ABC + ∠CBD = 180°", "AB - CD = 3" to "AB = CD + 3", "∠ABC + 180 = ∠DEF" to "∠DEF = ∠ABC + 180°", "∠ACB = 1/2∠AOB" to "∠ACB is half of ∠AOB", "∠ACB = ½ ∠AOB" to "∠ACB is half of ∠AOB", "2 × ∠ACB = ∠AOB" to "∠ACB is half of ∠AOB", "AB : CD = 1 : 2" to "AB is half of CD", "1/2 = AB/CD" to "AB is half of CD", "1/2AB = CD" to "AB is twice CD", "AB = (1+√5)/2" to "AB = (1 + √5)/2", "AB = 5 cm" to "AB = 5", "∠ABC = 40 degrees" to "∠ABC = 40°", "AB + BC = CD + DA" to "AB + BC = CD + DA", "∠A1BC′ = 40°" to "∠A1BC′ = 40°"))
            assertEquals(t, s, Fact.read(t)?.say())
        for (t in listOf("", "=", "∥", "?: A B", "O:", "O", "?:", "O: O A", "area ABC = 12", "area AB = area CD", "AA = BC", "∠AAB = 40", "A-A-B", "M mid AA", "A mid AB", "ABA ≅ DEF", "AABB parallelogram", "AB = ", "AB + = 5", "AB = CD = EF", "AB × 2 = CD", "AB = 5 CD x", "∠ABC = AB", "AB = ∠ABC", "AB/CD = 0", "AB/CD = 1/0", "AB/CD = −1/2", "AB/∠ABC = 1/2", "0AB = CD", "∠ABC ≅ DEF", "AB/ = 2", "ab = cd", "A- mid ", "9AB = 99CD + 1")) assertNull("$t read as ${Fact.read(t)}", Fact.read(t))
        val r = Random(3); val bits = listOf("A", "B", "C", "AB", "CD", "∠", "∠ABC", "=", " ", "+", "-", "−", "/", ":", "∥", "⟂", "≅", "~", "mid", " mid ", "1", "180", "½", "√2", "area ", "?", "O", " touches ", " parallelogram", "×", "(", ")", ".", "°"); val f = "ABCDO".foldIndexed(Figure()) { i, g, c -> g.free("$c", i * 1.7, i * i % 5) }
        repeat(60_000) { val t = (0..r.nextInt(7)).joinToString("") { bits.random(r) }; Fact.read(t)?.let { x -> if (x.points().all { it in f }) x.off(f); x.spoken(); assertEquals(x.hashCode(), Fact.read(t).hashCode()) } } }
    /** What a fact says of itself, read again, is the same fact. */
    @Test fun readsItsOwnWriting() { val r = Random(4); val names = "ABCDEF".map { "$it" }; var n = 0
        fun n(k: Int) = names.shuffled(r).take(k).joinToString("")
        repeat(6000) { val x = Fact.read(when (r.nextInt(6)) { 0 -> "${n(2)} = ${n(2)}"; 1 -> "∠${n(3)} = ∠${n(3)}"; 2 -> "∠${n(3)} = ${r.nextInt(1, 180)}"; 3 -> "${n(2)} = ${r.nextInt(1, 9)}√${r.nextInt(2, 9)}"; 4 -> "∠${n(3)} + ∠${n(3)} = ∠${n(3)} + ${r.nextInt(-90, 90)}".replace("+ -", "− "); else -> "${n(2)} + ${n(2)} = ${n(2)} + ${n(2)}" }) ?: return@repeat; n++; if (x !is Ratio && "×" !in x.say()) assertEquals(x, Fact.read(x.say())) }; assertTrue(n > 5000) }
    @Test fun oneFactHasOneKey() { val a = Side("AB"); val b = Side("CD"); val r2 = Rat.of(2)
        assertEquals(1, setOf(SameLength("AB", "CD"), SameLength("DC", "BA"), SumIs(listOf(a), listOf(b)), SumIs(listOf(a, a), listOf(b, b)), Ratio(b, a, Rat.ONE), Ratio(a, b, a, a)).size); assertEquals(1, setOf(Ratio(a, b, r2), Ratio(b, a, Rat.of(1, 2)), SumIs(listOf(a), listOf(b, b)), "AB = 2CD".f(), "CD = 1/2AB".f()).size); assertEquals(1, setOf(AngleIs("ABC", 90), SumIs("CBA", to = 90), SumIs("ABC", "ABC", to = 180), "90 = ∠ABC".f()).size)
        assertNotEquals(Ratio(a, b, r2), Ratio(b, a, r2)); assertNotEquals(SameLength("AB", "CD"), SumIs(listOf(a), listOf(b), 1)); assertNotEquals(LengthIs("AB", 90), AngleIs("ABC", 90)); assertNotEquals(SumIs(listOf(a, b), emptyList(), 5), SumIs(listOf(a), listOf(b), 5)); assertEquals(SumIs(listOf(a, b), emptyList(), 5), SumIs(listOf(b, a, a, b), emptyList(), 10)) }

    @Test fun neatNumbers() { for ((v, s) in listOf<Pair<Number, String>>(1e7 to "10000000", 12345678.9 to "12345678.9", 7.000001 to "7", -0.0 to "0", -0.001 to "0", -2.5 to "−2.5", 0.1 + 0.2 to "0.3", 1 / 3.0 to "1/3", Math.sqrt(50.0) to "5√2", 40 to "40", 28.2743 to "28.27", -1e-9 to "0", 99.999 to "100")) assertEquals(s, neat(v)); assertEquals("NaN", neat(Double.NaN)) }
    @Test fun oneUnitHoweverItIsTyped() {
        for ((u, ts) in mapOf("cm²" to listOf("25 cm²", "25cm2", "25 cm^2", "25 sq cm", "25 sq. cm.", "25 square cm", "25 square centimetres", "25 cm sq", "25 cm squared", "25 Sq Cm", "9π cm²"), "cm³" to listOf("8 cm³", "8 cm^3", "8 cu cm", "8 cubic cm", "8 cubic centimeters", "8 cm cubed"), "°" to listOf("40°", "40 °", "40 degrees", "40 deg", "40 degree"), "cm" to listOf("5 cm", "5√2cm", "5 cms", "5 centimetres", "5 cm."), "m" to listOf("5 m", "5 metres", "5 meter"), "m²" to listOf("5 m2", "5 sq m", "5 square metres"), "km" to listOf("3 km", "3 kms"), "mm" to listOf("3 mm", "3 millimetres"), "units" to listOf("5 units", "1 unit"), "units²" to listOf("5 square units", "5 sq units", "5 units²"), "squares" to listOf("12 squares"), "cubes" to listOf("12 cubes")))
            for (t in ts) { assertEquals(t, u, Exact.unit(t)); assertNotNull(t, Exact.parse(t)) }
        for (t in listOf("5", "5√2", "9π", "", "cm", "tan 45", "5 + 3")) assertNull(t, Exact.unit(t)) }
    @Test fun oddTyping() { val r3 = Exact.root(3); val x = { t: String -> Exact.parse(t) }
        for (t in listOf("10 sin(60°)", "10sin(60 °)", "10 Sin 60", "10*sin(60)", "10 × sin 60°", "5√3", "5 √ 3", "5*sqrt(3)", "√75", "√ 75", "15/√3", "(10√3)÷(2)", "10·√3/2", "5√3 cm", "5√3 =", "x = 5√3", "5√3.", "5√३")) { assertEquals(t, r3 * 5, x(t)); assertEquals(t, SAME, (r3 * 5).judge(t)) }
        for (t in listOf("1,5", "1 000", "5-", "7.2 or 7.3", "60o", "two", "5 5", "√", "∠ABC")) { assertNull(t, x(t)); assertEquals("never wrong, only unread: $t", UNREAD, Exact.of(5).judge(t)) } }

    @Test fun kindsOfOddOutlines() { val nan = Double.NaN; for (q in listOf(emptyList(), ps(1, 1), listOf(P(nan, 1.0), P(0, 0), P(1, 1)), listOf(P(0, 0), P(1, 1), P(Double.POSITIVE_INFINITY, 1.0)), ps(0, 0, 4, 0, 4, 4, 4, 0.5, 4, 6, 0, 4), ps(0, 0, 4, 0, 2, 2, 4, 4, 0, 4, 2, 2))) assertTrue("$q ${kinds(q)}", kinds(q).isEmpty())
        for (q in listOf(ps(0, 0, 2, 0, 2, 2, 0, 2, 0, 0), ps(0, 0, 0, 0, 2, 0, 2, 2, 0, 2), ps(1e8, 1e8, 1e8 + 2, 1e8, 1e8 + 2, 1e8 + 2, 1e8, 1e8 + 2))) assertEquals(Kind.SQUARE.names, kinds(q))
        val r = Random(8); repeat(5000) { val k = Kind.entries.random(r); val q = make(k, r); val o = P(r.nextDouble(-1e6, 1e6), r.nextDouble(-1e6, 1e6)); assertEquals(kinds(q), kinds(q.map { it + o })); val d = r.nextDouble(360.0)
            // on whole pixels, and with one more point on a side
            assertTrue("$k", k in kinds(q.map { spin(it * 40.0, P.O, d) }.map { P(Math.rint(it.x), Math.rint(it.y)) }, 0.03)); if (k != Kind.REGULAR) { val i = r.nextInt(q.size); assertEquals(kinds(q), kinds(q.toMutableList().also { it.add(i + 1, along(q[i], q[(i + 1) % q.size], r.nextDouble(0.02, 0.98))) }.map { spin(it, P(3, 3), d) })) }
            val w = q.map { it + P.polar(r.nextDouble(0.25), r.nextDouble(360.0)) }; for (s in listOf(0.01, 0.05, 0.1)) kinds(w, s).let { has -> assertTrue(has.all { has.containsAll(it.names) }) } } }
}
