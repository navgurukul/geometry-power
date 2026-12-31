package org.navgurukul.geometry.core

import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.fleet.Event
import org.navgurukul.geometry.core.fleet.Trainer
import org.navgurukul.geometry.core.learn.*
import java.io.File
import kotlin.math.exp
import kotlin.math.ln
import kotlin.random.Random

class EngineTest {
    @Test fun namesTheRightWrongRule() {
        val p = Sim.Person(3); p.bugs.clear(); p.bugs += "g01.flip"; p.know["g01"] = 2.0; var l = Learner.fresh()
        repeat(4) { l = l.after(p.tryIt("g01", 0.3, 0.0, false), Sim.course, 0.0) }
        assertTrue("flip ${l.bugs}", l.bug("g01", "flip") > 0.8); assertTrue(l.bug("g01", "drop") < 0.4)
    }
    @Test fun logsHoldNothingPersonal() {
        val out = ArrayList<Event>(); val w = World().hear("I love cricket and my sister Anjali"); assertEquals(Life.SPORT, w.weights.maxBy { it.value }.key)
        val l = Learner.fresh().copy(world = w)
        l.after(Evidence("g01", "main", 0.4, false, 4000, 0, "-77", "3", mapOf("flip" to "-77")), Sim.course, 20444.37) { out += it }
        val s = out.joinToString { it.line() }; listOf("Anjali", "cricket", "-77", "20444").forEach { assertFalse(it, it in s) }
    }
    @Test fun savesAndReadsBack() {
        val l = Sim.live(Sim.Person(8), Sim.Way.PERSONAL, 12); val back = Learner.read(l.json())!!
        assertEquals(l.json(), back.json()); assertNull(Learner.read("{\"v\":1")); assertNull(Learner.read("{}")); assertNull(Params.read("[1]")); assertEquals(2.0, Params.read("{\"version\":3,\"difficulty\":{\"g01\":99}}")!!.difficulty["g01"]!!, 0.0)
    }
    @Test fun choosingIsFastEnoughForAnOldPhone() {
        val l = Sim.live(Sim.Person(2), Sim.Way.PERSONAL, 40); val d = Director(Sim.course, Random(1)); repeat(30) { d.next(l, Session(), 41.0) }
        val t = System.nanoTime(); repeat(50) { d.next(l, Session(), 41.0) }; val ms = (System.nanoTime() - t) / 5e7; println("SIM choosing the next moment: %.2f ms on this laptop".format(ms)); assertTrue(ms < 20)
    }
    @Test fun quickWrongTapsProveNothing() {
        var l = Learner.fresh(); repeat(6) { l = l.after(Evidence("g01", "main", 0.3, true, 9000), Sim.course, 0.0) }; val a = l.skill("g01")
        repeat(5) { l = l.after(Evidence("g01", "main", 0.3, false, 500), Sim.course, 0.0) }; assertEquals(a, l.skill("g01")); assertEquals(Flow.GUESSING, l.mood.flow)
        assertTrue(l.after(Evidence("g01", "main", 0.3, false, 9000), Sim.course, 0.0).skill("g01").ability < a.ability)
    }
}
