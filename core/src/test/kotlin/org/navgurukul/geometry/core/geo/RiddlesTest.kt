package org.navgurukul.geometry.core.geo

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class RiddlesTest {
    private fun sound(r: Riddle, steps: Int, rules: Set<Reason>) { val s = "$r in ${r.figure}"; assertEquals(s, steps, r.steps); assertEquals(s, steps, r.route.steps.count { !it.reason.small }); assertEquals(s, r.goal, r.route.steps.last().fact); assertTrue(s, r.goal.holds(r.figure, 1e-6)); assertTrue(s, r.route.steps.all { it.reason.small || it.reason in rules })
        for (g in r.given) { assertTrue(s, g.holds(r.figure, 1e-6)); assertFalse("$g is wasted in $s", Reasoner(r.given - g, r.figure, rules).follows(r.goal)) }; assertFalse(s, r.goal in r.given); assertTrue(s, r.figure.room() > 0.4)
        // Each step stands on what came before it, and the judge agrees with every one.
        val shown = ArrayList<Fact>(); for (t in r.route.steps) { for (f in t.from) assertTrue("$f comes out of nowhere in $s", f in shown || f in r.given || f is InRow || f is OnCircle || f.parts().let { it.size == 2 && it[0] == it[1] } || f in r.figure.facts()); shown += t.fact } }

    @Test fun everyDepth() { val rng = Random(3); val kinds = HashSet<String>(); val told = HashMap<Int, Riddle>(); val t0 = System.nanoTime(); var n = 0; var most = 0L; val times = ArrayList<Long>()
        for (steps in 1..6) { var none = 0; repeat(if (steps < 5) 150 else 40) { val a = System.nanoTime(); val r = Riddles.make(rng, steps); val b = (System.nanoTime() - a) / 1000000; if (steps < 5) times += b; if (b > most) most = b; if (r == null) none++ else { n++; kinds += r.kind; told[steps] = r; sound(r, steps, Reason.all) } }; println("$steps steps: $none of ${if (steps < 5) 150 else 40} throws gave none"); if (steps < 5) assertTrue("depth $steps", none <= 3) else assertTrue("depth $steps", none < 30) }
        println("$n riddles, middle time ${times.sorted()[times.size / 2]} ms, slowest $most ms, from $kinds"); told.values.forEach { println(it) }; assertEquals(Riddles.kinds, kinds); assertTrue(times.sorted()[times.size / 2] < 50) }
    @Test fun everyFigure() { val rng = Random(5); val bad = ArrayList<String>(); for (k in Riddles.kinds) { val r = (1..4).firstNotNullOfOrNull { Riddles.make(rng, it, from = listOf(k)) }; if (r == null) bad += k else println("$k: ${r.goal} from ${r.given}") }; assertEquals("nothing to prove here", emptyList<String>(), bad) }
    @Test fun onlyTheAllowedReasons() { val rng = Random(9); val rules = setOf(Reason.SSS, Reason.SAS, Reason.ASA, Reason.AAS, Reason.MATCHING); var n = 0; repeat(12) { Riddles.make(rng, 2, rules)?.let { n++; sound(it, 2, rules) } }; assertTrue("only $n", n > 8); assertNull(Riddles.make(rng, 0)); assertNull(Riddles.make(rng, 2, from = listOf("none"))) }
    @Test fun sameSeedSameRiddle() { assertEquals(Riddles.make(Random(4), 2).toString(), Riddles.make(Random(4), 2).toString()) }
}
