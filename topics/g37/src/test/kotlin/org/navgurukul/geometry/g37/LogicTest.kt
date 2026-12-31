package org.navgurukul.geometry.g37

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.Reasoner
import org.navgurukul.geometry.core.learn.Look
import kotlin.math.abs
import kotlin.random.Random

/** Everything the screens say is so is checked here against pictures, against the app's own reasoner, and by trying every case. */
class LogicTest {
    private val look = Look(tilt = 0.4)
    private fun Model.told(xs: Collection<Int>) = xs.joinToString(", ") { facts[it].say() }

    // ---- what carries what
    @Test fun a_everythingIsTrueInTheEvenFigure() { val r = Random(1); for (m in Model.ALL) for (ps in listOf(m.base) + List(60) { m.other(r) }) { val b = m.measure(ps); for (i in m.facts.indices) assertTrue("${m.id}: ${m.facts[i].say()} is off by ${b.off[i]}", b.off[i] < Model.NEAR) } }
    /** A sound rule never fails in any picture we have: all that is true in a broken figure is closed under every rule. */
    @Test fun b_noSoundRuleFailsInAnyPicture() { var n = 0; for (m in Model.ALL) for (b in m.bends) for (r in m.rules) if (r.br.holds && (r.mask within b.holds)) { n++; assertTrue("${m.id}: ${r.br} takes ${m.told(r.legs)} to ${m.facts[r.out].say()}, off by ${b.off[r.out]}", b.off[r.out] < 0.02) }; assertTrue("only $n", n > 100) }
    /** The even figure, built so that the reasoner knows which points lie on one line. */
    private fun lined(m: Model): Figure { fun at(c: Char) = m.base[m.points.indexOf(c)]
        val inner = m.rows.map { it[1] }.toSet(); val f = m.points.filter { it !in inner }.fold(Figure()) { f, c -> f.free("$c", at(c)) }
        return (if (m.rows.size == 2 && inner.size == 1) f.meet("${inner.first()}", m.rows[0].filter { it !in inner }, m.rows[1].filter { it !in inner }) else m.rows.fold(f) { g, r -> g.on("${r[1]}", "${r[0]}${r[2]}", (at(r[0]) far at(r[1])) / (at(r[0]) far at(r[2]))) }).join(*(m.sides + m.rows.map { "${it[0]}${it[2]}" }).toTypedArray()) }
    /** The app's own reasoner finds the same. It does not know a few small steps, which the picture test above covers. */
    @Test fun c_theReasonerAgrees() { var n = 0; for (m in Model.ALL) { val fig = lined(m); for (r in m.rules) { val legs = r.legs.map { m.facts[it] }; if (!r.br.holds) { if (m.bend(r.mask, r.out) != null) assertFalse("${m.id}: the reasoner takes ${m.told(r.legs)} to ${m.facts[r.out].say()}", Reasoner(legs, fig).follows(m.facts[r.out])); continue }
        if (r.br in setOf(Br.TOPS, Br.HALVES, Br.STRAIGHT)) continue; assertTrue("${m.id}: ${r.br} from ${m.told(r.legs)} to ${m.facts[r.out].say()}", Reasoner(legs, fig).follows(m.facts[r.out])); n++ } }; assertTrue(n > 200) }
    /** Some things follow that our few brackets cannot show (a line that halves a corner AND the far side). Those are neither "certain" nor "not certain" here, and are never asked. */
    @Test fun c2_whatIsCalledUncertainIsReallySo() { val r = Random(2); var beyond = 0; for (m in Model.ALL) { val fig = lined(m); repeat(60) { val from = m.stones.shuffled(r).take(1 + r.nextInt(3)); val by = Reasoner(from.map { m.facts[it] }, fig); for (g in m.stones - from.toSet()) if (by.follows(m.facts[g])) { assertNull("${m.id}: a picture breaks ${m.facts[g].say()} from ${m.told(from)}, which follows", m.bend(maskOf(from), g)); if (!m.stands(maskOf(from), g)) { beyond++; assertFalse(m.known(maskOf(from), g)) } } else assertFalse("${m.id}: ${m.facts[g].say()} from ${m.told(from)}", m.stands(maskOf(from), g) && m.prove(maskOf(from), g)!!.none { it.br in setOf(Br.TOPS, Br.HALVES, Br.STRAIGHT) }) } }; assertTrue(beyond > 0) }
    /** AAA and SSA carry nothing: for each, some figure has the legs and not the match. */
    @Test fun d_twoBracketsHoldNothing() { for (br in listOf(Br.AAA, Br.SSA)) { val known = Model.ALL.flatMap { m -> m.rules.filter { it.br == br && it.out == m.twins && !m.stands(it.mask, it.out) }.map { m to it } }; assertTrue("$br", known.isNotEmpty()); assertTrue("$br has no figure to show", known.count { (m, r) -> m.bend(r.mask, r.out) != null } > known.size / 2) } }
    @Test fun e_shortestProofsReallyStand() { val r = Random(3); repeat(4000) { val m = Model.ALL.random(r); val from = m.stones.shuffled(r).take(1 + r.nextInt(4)); val goal = m.stones.random(r); val p = m.prove(maskOf(from), goal); assertEquals(m.stands(maskOf(from), goal), p != null); if (p != null) { var have = maskOf(from) or m.seenMask; for (s in p) { assertTrue(s.br.holds && (s.mask within have)); have = have or bit(s.out) }; assertTrue(goal in have) } else m.bend(maskOf(from), goal)?.let { b -> assertTrue(from.all { b.off[it] < Model.NEAR } && b.off[goal] > Model.CLEAR) } } }

    // ---- the questions
    @Test fun f_questionsSayWhatIsSo() { val r = Random(5); val met = HashMap<String, Int>(); repeat(2500) { k -> val q = Make.near(r, k / 2500.0); met.merge(q.family, 1, Int::plus); val m = q.cast.model; assertTrue(q.answer.isNotBlank()); assertTrue("${q.family}: a bug says the truth", q.bugAnswers.values.none { it == q.answer || it.isBlank() }); assertTrue(q.bugAnswers.keys.all { it in Bug.ALL }); assertTrue("${q.guess}", q.guess in 0.0..0.5)
        when (q) { is Certain -> { for (f in q.facts) if (f !in q.right) assertNotNull(m.bend(maskOf(q.given), f)); assertTrue(q.given.all { it in q.right }); assertEquals(5, q.facts.toSet().size) }
            is Legs -> { assertTrue(q.right(q.rule.br, q.rule.legs)); assertTrue(q.brackets.any { it.holds }); for (br in q.brackets) for (l in pick(q.facts, br.needs.size)) if (q.right(br, l)) assertTrue("${m.id}: ${br.code} ${m.told(l)}", m.stands(maskOf(l), q.plank)) }
            is Painted -> { val bad = q.bad; if (bad == null) assertTrue(q.lines.all { m.stands(maskOf(q.given), it.fact) }) else { assertTrue(q.lines.take(bad - 1).all { m.stands(maskOf(q.given), it.fact) }); val l = q.lines[bad - 1]; assertTrue(l.how == How.LOOKS && !m.stands(maskOf(q.given), l.fact) || l.how == How.STEP && (!l.br!!.holds || TURNED[l.br] != null || q.top in l.legs)) }; assertEquals(q.spoil == Spoil.NONE, bad == null) }
            is Build -> { val steps = ArrayList<Line>(); val at = ArrayList(q.given); while (q.top !in at) { val c = q.cards.first { it.fact !in at && it.works(m, q.given, at) }; steps += c; at += c.fact }; assertTrue(q.right(steps)); assertFalse("the top alone", q.right(listOf(steps.last())) && q.proof.size > 1); assertTrue("cards that hold nothing", q.cards.any { c -> !c.works(m, q.given, m.facts.indices.filter { m.stands(maskOf(q.given), it) }) || q.proof.none { it.out == c.fact } || q.top in c.legs }); for (l in steps) if (l.how == How.STEP) assertTrue(l.br in Make.reasons(q, l, r)) }
            is Spare -> { for (s in q.stones) assertEquals(s in q.spare, m.stands(maskOf(q.stones - s), q.top)); assertTrue(m.stands(maskOf(q.stones), q.top)); for (s in q.stones - q.spare.toSet()) assertNotNull(m.bend(maskOf(q.stones - s), q.top)) }
            is Anew -> { for ((i, c) in q.cards.withIndex()) { val b = m.measure(c.ps); assertTrue(c.marks.all { b.off[it] < Model.NEAR }); if (i in q.right) assertTrue("figure ${i + 1} should have it", b.off[q.top] < Model.NEAR) else assertNotNull(m.bend(maskOf(c.marks), q.top)) }; assertTrue(q.right.isNotEmpty() && q.right.size < 4) }
            else -> error("never made here") } }; assertEquals(setOf("what-stands", "which-legs", "find-paint", "build-up", "may-go", "new-one"), met.keys); assertTrue("$met", met.values.all { it > 60 }) }
    /** Of the three reasons to choose from at least one holds the line and at least one does not, so choosing means something. Any that holds is taken as right. */
    @Test fun g_oneReasonHoldsForABareLine() { val r = Random(6); var n = 0; repeat(300) { val q = Make.build(r, look, 2, bare = true) ?: return@repeat; val all = q.cast.model.facts.indices.filter { q.cast.model.stands(maskOf(q.given), it) }; for (c in q.cards) if (c.how == How.STEP) { val rs = Make.reasons(q, c, r); assertEquals(3, rs.toSet().size); val ok = rs.count { Line(c.fact, How.STEP, it).works(q.cast.model, q.given, all) }; assertTrue("${q.cast.said[c.fact]}: $rs", ok in 1..2); n++ } }; assertTrue(n > 200) }
    private fun <T> orders(xs: List<T>): List<List<T>> = if (xs.size < 2) listOf(xs) else xs.flatMap { x -> orders(xs - x).map { listOf(x) + it } }
    /** The same stones are the same answer, in whatever order they were tapped, and each is shown in a socket that takes it. */
    @Test fun g2_theOrderOfTheLegsDoesNotMatter() { val r = Random(14); var square = 0; repeat(400) { val q = Make.legs(r, look) ?: return@repeat; val m = q.cast.model; for (br in q.brackets) for (l in pick(q.facts, br.needs.size)) { val all = orders(l).map { q.right(br, it) }; assertEquals("${m.id}: ${br.code} ${m.told(l)}", 1, all.toSet().size); if (all[0]) for (o in orders(l)) { val s = q.seats(br, o); assertEquals(l.toSet(), s.toSet()); s.forEachIndexed { i, f -> assertNotNull("${br.code}: ${m.facts[f!!].say()} in ${br.needs[i]}", m.goes(f, br.needs[i])) }; if (m.id == "tent" && br != Br.RHS && m.id("AD ⟂ BC") in l) square++ } } }; assertTrue("no square-on line as a corner: $square", square > 0) }
    @Test fun h_everyWrongIdeaHasItsQuestion() { val r = Random(7); for (b in Bug.ALL) repeat(40) { val q = Make.forBug(r, { look }, b); assertTrue("$b", b in q.bugAnswers); assertTrue(q.bugAnswers[b] != q.answer) } }

    /** A nudge is one short question or order. It names nothing in the figure, so it cannot give the answer away. */
    @Test fun h2_nudgesGiveNothingAway() { val r = Random(15); repeat(300) { k -> val q = Make.near(r, k / 300.0); val ns = nudges(q); assertEquals(3, ns.toSet().size); for (n in ns) { assertFalse(n, Regex("[=∥⟂≅∠△]|[A-Z]{2}").containsMatchIn(n)); assertTrue(n, n.length < 60) } } }
    /** Only a crossing is called M: elsewhere a point on a side would look like its middle. */
    @Test fun h3_onlyACrossingIsCalledM() { val r = Random(16); repeat(200) { val c = Cast.of(Model.WINGS, look, r); assertFalse(c.names, c.names.endsWith("M")) }; assertEquals("ABCDE", Cast.of(Model.WINGS, look, r, plain = true).names) }

    // ---- the game
    /** The board of docs/topics/g37-proof.md: two sticks that cross in the middle. Of 20 choices only one lasts. */
    @Test fun i_theBriefsBoard() { val m = Model.EVEN; val s = listOf("AM = DM", "BM = CM", "AB ∥ CD", "AD = BC", "AM = BM").map { m.id(it) } + m.seen; val n = Night(m, m.id("AB = CD"), s, 3); assertEquals(20, n.choices.size); assertEquals(listOf(s.take(3).toSet()), n.wins); assertTrue(n.fair)
        for ((gone, by) in listOf(s[0] to Br.ASA, s[1] to Br.ASA, s[2] to Br.SAS)) assertNotNull(m.prove(maskOf(s.take(3) - gone), n.top, setOf(by, Br.PARTS, Br.ALT))); for (c in n.choices) if (c.toSet() !in n.wins) { val w = n.weak(c)!!; assertNotNull(m.bend(maskOf(c - w), n.top)) } }
    @Test fun j_everyNightCanBeWonAndEveryFallShown() { val r = Random(8); for (level in 1..6) { var slow = 0L; var last = ""; repeat(80) { val t = System.nanoTime(); val n = Night.make(r, level, last); slow = maxOf(slow, System.nanoTime() - t); last = n.model.id; assertTrue("level $level: $n", Night.shapes(level).any { it.first == n.stones.size && it.second == n.places })
        if (level == 1) { assertTrue(n.spare.size in 1..2); for (s in n.stones - n.spare.toSet()) assertNotNull(n.model.bend(maskOf(n.stones - s), n.top)) } else { assertTrue(n.wins.isNotEmpty()); for (w in n.wins) for (s in w) assertTrue(n.model.stands(maskOf(w - s), n.top)); for (c in n.choices) if (c.toSet() !in n.wins) { val all = maskOf(c); if (!n.model.stands(all, n.top)) assertNotNull(n.model.bend(all, n.top)) else assertNotNull(n.model.bend(maskOf(c - n.weak(c)!!), n.top)) } } }
        println("LEVEL $level: ${Night.all(level).size} boards, slowest ${slow / 1_000_000} ms"); assertTrue("level $level", Night.all(level).size >= if (level == 6) 60 else 39) } }
    /** Someone who plays on and on meets a new board each night, for as long as there are any. */
    @Test fun j2_noNightComesTwice() { val r = Random(17); for (level in 1..6) { val met = HashSet<String>(); var last = ""; repeat(30) { val n = Night.make(r, level, last, met); assertTrue("level $level: $n again", met.add(n.name)); last = n.model.id } } }
    /** Tapping about does not win: at levels 3 and up a random choice lasts at most one time in three, at 4 and up one in five. */
    @Test fun k_guessingFails() { for (level in 3..6) { val all = Night.all(level); val share = all.sumOf { it.wins.size.toDouble() / it.choices.size } / all.size; println("LEVEL $level: a random choice lasts ${(share * 100).toInt()}%"); assertTrue(share <= if (level == 3) 0.31 else 0.2) } }
    @Test fun l_aNightForSomeoneElse() { val r = Random(9); repeat(20) { val h = Hard.make(r); val five = pick(h.open, 5).first { h.ways(it.toSet()).size == 1 }; assertEquals(h.ways(five.toSet()), pick(five, 3).filter { h.model.lasts(it, h.top) }.map { it.toSet() }) } }
    @Test fun m_floorsCanBeJudged() { val c = Cast(Model.KITE, "ABCD") { it }; for (m in listOf(Model.LEAN, Model.BOW, Model.POSTS)) { val ys = Yard.yards(m); assertTrue("${m.id} ${ys.size}", ys.isNotEmpty()) }; val m = c.model; val y = Yard(c, m.id("∠ABC = ∠ADC"), listOf("AB = AD", "CB = CD", "∠BAC = ∠DAC", "∠ACB = ∠ACD").map { m.id(it) }); assertEquals(6, y.floors.size); assertEquals("the brief says four", 4, y.good.size); assertTrue(y.floors.all { m.known(maskOf(it), y.top) })
        for (n in listOf(Model.KITE, Model.LEAN, Model.BOW, Model.POSTS)) for ((top, four) in if (n == Model.KITE) listOf(y.top to y.stones) else Yard.yards(n)) { val z = Yard(Cast(n, n.points) { it }, top, four); for (f in z.floors) { val q = z.ask(f); val stands = q.say(q.facts); assertEquals(f in z.good, q.answer == stands); assertEquals(if (f in z.good) emptyList<String>() else listOf(stands), q.bugAnswers.values.toList()); if (Bug.REASON in q.bugAnswers) assertTrue(n.rules.any { it.out == n.twins && it.br in setOf(Br.SSA, Br.AAA) && (f + n.seen).containsAll(it.legs) }) } } }

    // ---- the last questions
    @Test fun n_devGoesInARing() { val r = Random(10); repeat(200) { val l = Loop.make(r); assertTrue(l.m.stands(maskOf(l.q.given), l.top)); assertTrue(l.mended(l.mend!!.legs)); assertFalse("his own ending mends nothing", l.mended(l.used.legs)); assertTrue(l.top in l.used.legs); assertTrue(l.top in l.facts && l.mend.legs.all { it in l.facts }); assertEquals("line ${l.q.bad}", l.q.answer) } }
    @Test fun o_theStoolIsLevelOnlyWithBothMiddles() { val r = Random(11); repeat(300) { val (even, off) = Stool.make(r); for (s in listOf(even, off)) { val (a, b, c, d, m) = s.ps; assertEquals(s.long.toDouble(), a far d, 1e-9); assertEquals(s.short.toDouble(), b far c, 1e-9); assertEquals(s.at, b far m, 1e-9); assertEquals(c.y, d.y, 1e-9); assertEquals("on one line", 0.0, (a - m) cross (d - m), 1e-9); assertEquals(0.0, (b - m) cross (c - m), 1e-9) }; assertEquals(0.0, even.tilt, 1e-9); assertTrue("leans by ${off.tilt}", abs(off.tilt) > 3); val q = Stool.reason(r); assertEquals(3, q.proof.size); assertTrue(q.cards.size > 4) } }
    /** In every triangle with unequal sides one foot lies between the ends and the other past them. */
    @Test fun p_oneFootIsAlwaysOutside() { val r = Random(12); var n = 0; while (n < 10_000) { val ab = 1 + 9 * r.nextDouble(); val ac = 1 + 9 * r.nextDouble(); val bc = 1 + 9 * r.nextDouble(); if (ab + ac <= bc * 1.01 || ab + bc <= ac * 1.01 || ac + bc <= ab * 1.01 || abs(ab - ac) < 0.05) continue; n++; val ae = (ab + ac) / 2; assertTrue(ae < maxOf(ab, ac) && ae > minOf(ab, ac)) }
        repeat(300) { val t = Trick.make(r); assertEquals(5, t.bad); assertEquals("line 5", t.answer); val (a, b, c, o, e) = t.true0(); val f = t.true0()[5]; assertEquals(t.ab.toDouble(), a far b, 1e-9); assertEquals(t.ac.toDouble(), a far c, 1e-9); assertEquals(t.bc.toDouble(), b far c, 1e-9); assertEquals(t.ae, a far e, 1e-9); assertEquals(t.ae, a far f, 1e-9); assertEquals(t.eb, e far b, 1e-9); assertEquals(t.eb, f far c, 1e-9); assertTrue("F is past C", (a far f) > (a far c)); assertEquals(o far b, o far c, 1e-9)
            val s = t.sketch(); assertTrue("the sketch puts both between", (s[0] far s[4]) < t.ab && (s[0] far s[5]) < t.ac && (s[4] - s[0]) dot (s[1] - s[0]) > 0 && (s[5] - s[0]) dot (s[2] - s[0]) > 0) } }

    // ---- words
    @Test fun q_claimsReadBack() { val r = Random(13); repeat(300) { val m = Model.ALL.random(r); val c = Cast.of(m, look, r); for (i in m.facts.indices) { assertEquals(c.facts[i], Fact.read(c.said[i])); assertTrue(c.facts[i].holds(c.fig(), 1e-6)) } } }
    @Test fun r_noPairIsSaidTwice() { for (m in Model.ALL) assertEquals(m.facts.size, m.facts.toSet().size); assertNull(Model.KITE.prove(0L, Model.KITE.id("AB = AD"))) }
}
