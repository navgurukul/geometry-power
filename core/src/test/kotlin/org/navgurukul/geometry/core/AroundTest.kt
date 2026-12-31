package org.navgurukul.geometry.core

import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.learn.*
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import kotlin.random.Random

/** How long someone will stay and whether the phone is being shaken, tried on made-up people and made-up buses. */
class AroundTest {
    /** Someone with a habit of their own for each part of the day. */
    private class Habit(seed: Int) { val r = Random(seed); private val at = List(4) { ln(2.5) + r.nextDouble() * ln(10.0) }; private val wide = 0.25 + 0.35 * r.nextDouble()
        private val hours = listOf(8, 13, 18, 22)
        fun stay(part: Int) = exp(at[part] + wide * Taste.gauss(r)); fun hour(part: Int) = hours[part] + r.nextInt(-1, 2) }

    @Test fun learnsHowLongEachPartOfTheDayIs() {
        var off = 0.0; var plain = 0.0; var inside = 0; var n = 0; val halves = IntArray(2)
        for (s in 1..150) { val h = Habit(s); var a = Around(); repeat(50) { val p = h.r.nextInt(4); a = a.after(h.hour(p), h.stay(p)) }
            val any = a.sittings.map { ln(it.minutes) }.average()
            repeat(12) { val p = h.r.nextInt(4); val t = h.stay(p); val g = a.stay(h.hour(p) + 0.5); off += Math.abs(ln(t / g.usual)); plain += Math.abs(ln(t) - any); n++
                if (t in g.sure(0.8)..g.sure(0.2)) inside++; if (t > g.usual) halves[0]++ else halves[1]++ } }
        println("SIM staying: off by a factor of %.2f (one number for the whole day: %.2f); %d%% inside the range that should hold 60%%".format(exp(off / n), exp(plain / n), 100 * inside / n))
        assertTrue(off < 0.8 * plain); assertTrue("${inside.toDouble() / n}", inside.toDouble() / n in 0.55..0.80); assertTrue(halves.all { it > 0.4 * n })
    }
    @Test fun knowsLittleAtFirstAndSaysSo() { val g = Around().stay(9.0); assertTrue(g.usual in 5.0..12.0); assertTrue("spread ${g.sure(0.8)} ${g.sure(0.2)}", g.sure(0.2) / g.sure(0.8) > 3); assertNull(Around().note(9.0))
        val a = (1..6).fold(Around()) { x, _ -> x.after(21, 4.0) }; assertTrue(a.note(21.0)!!.contains("'4 minutes'") || a.note(21.0)!!.contains("'5 minutes'")); assertNull("nothing is known about mornings", a.note(8.0)); assertNull(a.forget(21.0).note(21.0))
        assertTrue("just past midnight is near eleven", a.after(23, 4.0).stay(0.2).usual < 7) }
    @Test fun timeAlreadySpentCounts() { val a = (1..20).fold(Around()) { x, i -> x.after(9, 9.0 + i % 3) }; assertTrue(a.stay(9.0).room(5.0) > 0.7); assertTrue("eight of ten minutes are gone", a.stay(9.0, 8.0).room(5.0) < 0.45)
        for (gone in listOf(0.0, 3.0, 60.0, 5000.0, -4.0)) { val g = a.stay(9.0, gone); var was = 1.0; for (m in listOf(0.0, 1.0, 4.0, 30.0, 1e6)) { val p = g.room(m); assertTrue("$gone $m $p", p in 0.0..was); was = p }; assertTrue(g.usual.isFinite()) } }
    @Test fun oddTimesAndFiles() { var a = Around(); for (m in listOf(Double.NaN, -3.0, 0.05, Double.POSITIVE_INFINITY)) a = a.after(5, m); assertTrue(a.sittings.isEmpty()); a = a.after(25, 9999.0); assertEquals(Sitting(1, 120.0), a.sittings.single())
        repeat(200) { a = a.after(it, 3.0) }; assertEquals(80, a.sittings.size); assertEquals(a, Around.read(a.json())); assertNull(Around.read("{\"v\":1")); assertEquals(1, Around.read("{\"s\":[[3,4],[1],null,[\"x\",2],[-1,5]]}")!!.sittings.size) }

    // ---- shaking ----

    /** Angles as the kit's Tilt would give them, 20 times a second for [secs] seconds. */
    private fun ride(shake: Shake, secs: Double, r: Random, from: Long, way: (Double) -> Pair<Double, Double>): Boolean { var t = 0.0
        while (t < secs) { val (roll, pitch) = way(t); shake.hear(from + (t * 1000).toLong(), roll + 0.05 * Taste.gauss(r), pitch + 0.05 * Taste.gauss(r)); t += 0.045 + 0.01 * r.nextDouble() }; return shake.moving }
    @Test fun tellsABusFromAHand() {
        val n = 300; val r = Random(5); fun wave(size: Double, hz: Double): (Double) -> Double { val p = r.nextDouble() * 2 * PI; return { size * sin(2 * PI * hz * it + p) } }
        val kinds = linkedMapOf<String, Pair<Boolean, () -> (Double) -> Pair<Double, Double>>>(
            "on a table" to (false to { { _ -> 0.0 to 1.0 } }),
            "in a hand" to (false to { val a = wave(0.12, 8.5); val b = wave(1.5, 0.25); val c = wave(0.15, 9.0); val d = wave(2.0, 0.15); { t -> a(t) + b(t) to 45 + c(t) + d(t) } }),
            "tilted on purpose" to (false to { val b = wave(10 + 15 * r.nextDouble(), 0.2 + 0.25 * r.nextDouble()); val d = wave(8 * r.nextDouble(), 0.3); { t -> b(t) to 35 + d(t) } }),
            "walking" to (true to { val hz = 1.7 + 0.5 * r.nextDouble(); val k = 1.5 + 2.5 * r.nextDouble(); val a = wave(k, hz); val b = wave(k * 0.8, 2 * hz); { t -> a(t) to 50 + b(t) } }),
            "on a bus" to (true to { val ws = List(5) { wave(0.5 + 1.2 * r.nextDouble(), 1.5 + 4 * r.nextDouble()) }; val vs = List(5) { wave(0.5 + 1.2 * r.nextDouble(), 1.5 + 4 * r.nextDouble()) }; { t -> ws.sumOf { it(t) } to 40 + vs.sumOf { it(t) } } }))
        for ((name, k) in kinds) { val right = (1..n).count { ride(Shake(), 5.0, r, 1000, k.second()) == k.first }; println("SIM shaking: $name read right $right of $n times after 5 seconds"); assertTrue("$name $right", right > 0.93 * n) }
    }
    @Test fun oneBumpIsNoBusAndOldNewsFades() { val r = Random(6); val s = Shake(); assertFalse(s.moving)
        assertFalse("a bump", ride(s, 6.0, r, 1000) { t -> (if (t in 2.0..2.4) 6 * sin(40 * t) else 0.0) to 40.0 })
        assertTrue(ride(s, 5.0, r, 20_000) { t -> 3 * sin(12 * t) to 40.0 }); assertTrue(s.chance > 0.75)
        ride(s, 0.2, r, 20_000 + 20 * 60_000L) { 0.0 to 40.0 }; assertFalse("twenty minutes later nobody knows", s.moving)
        s.hear(5, Double.NaN, 3.0); s.hear(-100, 1.0, 3.0); assertTrue(s.chance.isFinite()) }
    /** Lying on its side the phone's pitch jumps about for no reason; the pull itself does not. */
    @Test fun onItsSideIsStillStill() { val r = Random(7); val s = Shake(); for (i in 0..120) { val (a, b) = Shake.angles(-9.8, 0.02 * Taste.gauss(r), 0.02 * Taste.gauss(r)); s.hear(1000L + i * 50, a, b) }; assertFalse(s.moving) }

    // ---- what the Director does with it ----

    private val course = Course(Sim.course.topics.map { t -> t.copy(approaches = listOf(Approach("long", "", setOf(Trait.HANDS), 8), Approach("mid", "", setOf(Trait.STORY), 5), Approach("short", "", setOf(Trait.SEE), 2))) })
    private fun habit(minutes: Double) = (1..20).fold(Around()) { a, _ -> a.after(9, minutes) }.stay(9.0)
    @Test fun aShortStayGetsSomethingShort() {
        val people = (1..25).map { p -> Sim.live(Sim.Person(p), Sim.Way.PERSONAL, 12, p) }
        fun share(here: Here, what: (Moment) -> Boolean) = people.sumOf { x -> (1..12).count { what(Director(course, Random(it)).next(x, Session(), 12.2, here)) } } / 300.0
        fun quick(m: Moment) = Director.minutes(m) <= 3
        val short = share(Here(habit(2.0)), ::quick); val long = share(Here(habit(30.0)), ::quick); val teach = Here(habit(2.0)); val at = people.flatMap { l -> (1..12).map { Director(course, Random(it)).teach(l, "g06", Session(), 23.0, "", teach).pick.approach.id } }.groupingBy { it }.eachCount()
        println("SIM around: something quick %.0f%% of the time for a two-minute stay, %.0f%% for half an hour; ways in for two minutes $at".format(100 * short, 100 * long))
        assertTrue("$short against $long", short > long + 0.1 && short > 0.75); assertTrue("$at", (at["short"] ?: 0) > 2 * (at["long"] ?: 0)) }
    @Test fun aColdTestWaitsForASteadyHand() { val l = Sim.live(Sim.Person(4), Sim.Way.PERSONAL, 20)
        fun best(here: Here) = Director(course, Random(1)).options(l, Session(), 40.0, here).filter { it.moment is Moment.Prove }.maxOf { it.worth }
        assertEquals(best(Here()) - 0.4, best(Here(moving = true)), 1e-9); assertEquals(3, Director(course, Random(2)).table(l, Session(), 40.0, Here(habit(1.0), true)).map { it.topic }.toSet().size) }

    // ---- "that's not me" ----

    @Test fun whatIsNotMeGoesAwayAndOnlyFreshAnswersBringItBack() {
        val c = Sim.course; val r = Random(8); var l = Learner.fresh()
        fun live(n: Int) = repeat(n) { val look = Look(tilt = if (it % 2 == 0) 1.0 else 0.0, thin = r.nextDouble() * 0.3); l = l.after(Evidence("g06", "f", 0.4, r.nextDouble() > look.tilt * 0.8, 6000, look = look), c, 0.0); l = l.estimated("g06", Sense.ANGLE, 41 + 2 * r.nextDouble(), 50.0) }
        live(80); val said = l.notes(); assertTrue("$said", said.map { it.about }.containsAll(listOf("look.tilt", "eye.ANGLE"))); assertTrue(said.single { it.about == "eye.ANGLE" }.words.contains("'smaller'"))
        val eased = l.gauge(Sense.ANGLE).bias; for (n in said) { val was = l; l = l.notMe(n); assertFalse("$n", n.about in l.notes().map { it.about }); assertEquals("only that belief moves", was.notes().size - 1, l.notes().size) }
        assertTrue(Math.abs(l.gauge(Sense.ANGLE).bias) < Math.abs(eased)); assertNotNull(Learner.read(l.json()))
        live(80); assertTrue("it may be said again when it goes on", l.notes().isNotEmpty())
        val slow = Turning(rate = 6.0, seen = 9); val t = l.copy(turning = slow); val n = t.notes().single { it.about == "turn" }; assertFalse(t.notMe(n).turning.helps); assertEquals(l, l.notMe(Note("nothing.much", ""))) }

    /** Ways that are said to have helped must mostly be ways that really do help that person. */
    @Test fun waysThatHelpedAreTrueMoreOftenThanChance() { val good = java.util.concurrent.atomic.AtomicInteger(); val all = java.util.concurrent.atomic.AtomicInteger(); val people = java.util.concurrent.atomic.AtomicInteger(); val gone = java.util.concurrent.atomic.AtomicInteger()
        (1..120).toList().parallelStream().forEach { s -> val p = Sim.Person(s); val l = Sim.live(p, Sim.Way.PERSONAL, 60, s); val ws = l.notes().filter { it.about.startsWith("way.") }; if (ws.isNotEmpty()) people.incrementAndGet()
            for (w in ws) { all.incrementAndGet(); val t = Trait.valueOf(w.about.substringAfter('.')); if (p.likes[t.ordinal] > 0) good.incrementAndGet(); if (l.notMe(w).notes().none { it == w }) gone.incrementAndGet() } }
        println("SIM ways that helped: said ${all.get()} times to ${people.get()} of 120 people, true ${good.get()} times"); assertTrue(all.get() > 10); assertTrue(good.get() > 0.62 * all.get()); assertEquals(all.get(), gone.get()) }
}
