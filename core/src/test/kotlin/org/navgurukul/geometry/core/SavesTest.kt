package org.navgurukul.geometry.core

import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.*
import kotlin.random.Random

/** Old, cut and damaged saves, and evidence that is no number: whatever happens, a learner keeps everything that is still whole. */
class SavesTest {
    private val c = Sim.course; private val l = Sim.live(Sim.Person(8), Sim.Way.PERSONAL, 14).let { x -> Sense.entries.fold(x) { a, s -> a.estimated("g01", s, 42.0, 40.0) } }; private val o = Json.obj(l.json())
    private val junk = listOf(null, true, "x", 3.0, emptyList<Any>(), listOf(1.0), listOf(null, null, null), List(9) { null }, emptyMap<String, Any>(), mapOf("a" to null), mapOf("m" to List(7) { null }, "u" to List(7) { 0.0 }, "c" to List(7) { List(7) { 0.0 } }))
    /** Everything the app asks of a learner, and every number it gets back must be one. */
    private fun works(x: Learner, why: String) { val r = Random(1); var y = x
        y = y.copy(met = setOf("g06")); repeat(6) { i -> val look = y.sight.next(r); y = y.after(Evidence("g06", "f", 0.4, i % 2 == 0, 5000, look = look, stage = 2, turned = 90.0), c, 1.0); y = y.estimated("g06", Sense.ANGLE, 50.0, 45.0) }
        for (n in listOf(y.difficulty(c, "g06", 2.0), y.chance(c, "g06", "f", 0.5, 2.0), y.gauge(Sense.ANGLE).slack(45.0), y.turning.cost(90.0), y.sight.load(Look(tilt = 1.0)), y.depth(c, "g06").bite(3.0))) assertTrue("$why gives $n", n.isFinite())
        assertTrue(why, Director(c, r).options(y, Session(), 2.0).isNotEmpty()); assertNotNull(why, Learner.read(y.json())) }

    @Test fun anyPartMayBeMissingOrBroken() { works(l, "whole"); var n = 0
        for (k in o.keys - "skills") for (v in junk + "gone") { val s = Json.write(if (v == "gone") o - k else o + (k to v)); val x = Learner.read(s); assertNotNull("$k = $v", x); if (k !in setOf("v")) works(x!!, "$k = $v"); if (k != "skills") assertEquals("$k = $v", l.skills, x!!.skills); if (k != "bugs") assertEquals(l.bugs, x!!.bugs); if (k != "depth") assertEquals(l.depths, x!!.depths); if (k != "eye") assertEquals(l.gauges, x!!.gauges); n++ }
        println("SIM saves: $n damaged saves opened") }
    @Test fun oneBrokenEntryCostsOnlyItself() { val id = l.skills.keys.first(); val sk = Json.obj(l.json()).m("skills"); val x = Learner.read(Json.write(o + ("skills" to sk + (id to listOf(1, null)))))!!; assertEquals(l.skills - id, x.skills); val d = o.m("depth"); val k = d.keys.first(); assertEquals(l.depths - k, Learner.read(Json.write(o + ("depth" to d + (k to List(9) { null }))))!!.depths)
        val r = Random(2)
        fun spoil(v: Any?): Any? = when { r.nextInt(400) == 0 -> junk.random(r); v is Map<*, *> -> v.mapValues { spoil(it.value) }; v is List<*> -> v.map(::spoil); else -> v }
        repeat(150) { val s = Json.write(o.mapValues { if (it.key == "skills") it.value else spoil(it.value) }); works(Learner.read(s) ?: throw AssertionError(s.take(300)), "spoiled $it") } }
    @Test fun aFileCutShortIsNoSave() { val s = l.json(); val r = Random(3); repeat(300) { assertNull(Learner.read(s.take(r.nextInt(s.length)))) }; for (t in listOf("", "null", "[]", "{}", "5", "\"x\"", "\u0000")) assertNull(t, Learner.read(t)) }
    /** Every answer must still count when the phone's clock jumps, forward by years or back again. */
    @Test fun aClockThatJumps() { val day = l.skills.values.maxOf { if (it.last.isNaN()) 0.0 else it.last }; val e = Evidence("g06", "f", 0.4, true, 5000, look = Look(tilt = 0.5), turned = 45.0); var x = l; val logged = ArrayList<org.navgurukul.geometry.core.fleet.Event>()
        for (now in listOf(day + 1, day - 5, day + 4000, 0.0, -3.0, day + 1)) for (ms in listOf(5000L, -90_000L, 0L, Long.MAX_VALUE)) { x = x.after(e.copy(ms = ms), c, now) { logged += it }; assertTrue(x.skills.values.none { it.last > now }); assertTrue(x.credits.none { it.day > now }); assertTrue(x.chance(c, "g06", "f", 0.5, now).isFinite()) }
        assertTrue(logged.all { it.f.values.all { v -> v.isFinite() } }); works(x, "after jumps") }
    @Test fun noNumberSpoilsNothing() { val nan = Double.NaN; val e = Evidence("g06", "f", 0.4, true, 5000, stage = 2); var x = l
        for (bad in listOf(e.copy(look = Look(tilt = nan)), e.copy(look = Look.of(listOf(P(nan, nan), P(1, 1), P(2, 0)))), e.copy(turned = nan), e.copy(turned = Double.POSITIVE_INFINITY), e.copy(difficulty = nan), e.copy(guess = nan), e.copy(sure = nan))) for (ok in listOf(true, false)) x = x.after(bad.copy(correct = ok), c, 1.0)
        for (s in Sense.entries) for ((said, truth) in listOf(nan to 40.0, 40.0 to nan, Double.POSITIVE_INFINITY to 1.0)) x = x.estimated("g06", s, said, truth); assertEquals(l.gauges, x.gauges); works(x, "after bad evidence"); assertFalse("NaN" in x.toString().replace(Regex("last=NaN|pace=NaN"), "")); assertTrue(Look.of(emptyList()).all.all { it.isFinite() }) }
}
