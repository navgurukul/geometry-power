package org.navgurukul.geometry.core

import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.learn.*

class PersonalSimTest {
    private fun score(way: Sim.Way, n: Int, use: Sim.Use = Sim.Use.ALL, other: Boolean = false, days: Int = 45) = (1..n).toList().parallelStream().mapToDouble { val p = Sim.Person(it, other = other); Sim.live(p, way, days, it, use = use); Sim.exam(p, days + 14.0) }.toArray()
    /** Gain for the same people taught two ways, and how many standard errors it is above nothing. */
    private fun gain(a: DoubleArray, b: DoubleArray): Pair<Double, Double> { val d = a.indices.map { a[it] - b[it] }; val m = d.average(); return m to m / Math.sqrt(d.sumOf { (it - m) * (it - m) } / d.size / d.size) }

    @Test fun personalBeatsRandomAndFixedOrder() {
        val n = 100; val a = score(Sim.Way.PERSONAL, n); val b = score(Sim.Way.RANDOM_APPROACH, n); val c = score(Sim.Way.IN_ORDER, n, Sim.Use.NONE); val best = score(Sim.Way.KNOWS_ALL, n)
        println("SIM exam after 45 days + 14 away: personal %.3f, same director with random approach %.3f, fixed order %.3f, if it knew what helps each learner %.3f".format(a.average(), b.average(), c.average(), best.average()))
        assertTrue("approach choice helps", a.average() > b.average()); assertTrue("director helps", a.average() > c.average() + 0.02)
    }
    /** The same people, the same days, with the geometry beliefs switched on and off: later answers with no help, in any look and at any depth. */
    @Test fun seeingAndDepthHelpLaterAnswers() {
        for (other in listOf(false, true)) { val n = 60; val none = score(Sim.Way.PERSONAL, n, Sim.Use.NONE, other); val said = StringBuilder("SIM ${if (other) "people built on another model" else "people as modelled"}: beliefs off %.3f".format(none.average()))
            for (u in listOf(Sim.Use.LOOKS, Sim.Use.DEPTH, Sim.Use.ALL)) { val x = score(Sim.Way.PERSONAL, n, u, other); val (g, z) = gain(x, none); said.append(", $u %.3f (%.1f se)".format(x.average(), z))
                assertTrue("$u, other model $other: gain $g, $z se", g > 0.01 && z > 2.5) }
            println(said) }
    }
    @Test fun findsWhatHelpsEachLearner() {
        val hits = (1..60).toList().parallelStream().mapToDouble { s -> val p = Sim.Person(s); val l = Sim.live(p, Sim.Way.PERSONAL, 60, s); val m = l.taste.mean()
            val x = p.likes; val y = DoubleArray(x.size) { m[1 + it] }; val mx = x.average(); val my = y.average()
            x.indices.sumOf { (x[it] - mx) * (y[it] - my) } / Math.sqrt(x.sumOf { (it - mx) * (it - mx) } * y.sumOf { (it - my) * (it - my) }).coerceAtLeast(1e-9) }.average().asDouble
        println("SIM match between what truly helps a learner and what the app believes: r = %.2f".format(hits)); assertTrue(hits > 0.1)
    }
}
