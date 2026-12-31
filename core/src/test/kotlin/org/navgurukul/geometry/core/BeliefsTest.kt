package org.navgurukul.geometry.core

import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Each belief about how someone sees and thinks: is the hidden truth found, and is nobody accused of what is not so? */
class BeliefsTest {
    private fun match(a: List<Double>, b: List<Double>): Double { val x = a.average(); val y = b.average(); return a.indices.sumOf { (a[it] - x) * (b[it] - y) } / sqrt(a.sumOf { (it - x) * (it - x) } * b.sumOf { (it - y) * (it - y) }) }
    /** Someone who knows topics to different levels, answering about figures in any look. The app must untangle the two. */
    private fun watched(fool: DoubleArray, seed: Int, n: Int): Learner { val r = Random(seed); var l = Learner.fresh(); val ts = Sim.course.topics.take(8).map { it.id }; val know = ts.associateWith { 0.5 + Taste.gauss(r) }
        repeat(n) { val t = ts.random(r); val d = l.difficulty(Sim.course, t, 0.0); val look = if (r.nextBoolean()) l.sight.next(r) else Sim.anyLook(r); val p = sigmoid(know.getValue(t) - (d * 5 - 2.5) - Taste.dot(look.all, fool)); l = l.after(Evidence(t, "f", d, r.nextDouble() < p, 6000, look = look), Sim.course, 0.0) }; return l }

    @Test fun findsTheLooksThatFool() { val n = 150; val r = Random(5)
        val people = (1..n).map { DoubleArray(Sight.SIZE) { 0.2 + 0.4 * r.nextDouble() }.also { f -> f[it % Sight.SIZE] = 2.2 } }
        val ls = people.mapIndexed { i, f -> watched(f, i, 300) }
        val m = match(people.flatMap { it.toList() }, ls.flatMap { it.sight.mean.toList() }); val named = ls.count { it.sight.worst() != null }; val right = ls.withIndex().count { (i, l) -> l.sight.worst() == Look.NAMES[(i + 1) % Sight.SIZE] }
        val calm = (1..n).count { watched(DoubleArray(Sight.SIZE) { 0.25 }, 1000 + it, 300).sight.worst() != null }
        println("SIM looks: match with the truth r = %.2f after 300 answers; named the look that fools in $right of $n, a wrong one in ${named - right}; named one for $calm of $n people fooled by none".format(m))
        assertTrue("r $m", m > 0.6); assertTrue(right > 0.4 * n); assertTrue(named - right < 0.06 * n); assertTrue(calm < 0.05 * n); assertNull(Sight.fresh().worst()); assertNull(Sight.fresh().note())
    }
    /** What someone knows must not be marked down because figures were drawn turned. */
    @Test fun aHardLookIsNotBlamedOnTheTopic() { val fool = DoubleArray(Sight.SIZE).also { it[0] = 2.5 }; var fair = 0.0; var unfair = 0.0
        for (s in 1..80) { val r = Random(s); var a = Learner.fresh(); var b = Learner.fresh()
            repeat(80) { val look = Look(tilt = if (r.nextBoolean()) 1.0 else 0.1); val ok = r.nextDouble() < sigmoid(1.5 - Taste.dot(look.all, fool)); val e = Evidence("g06", "f", 0.5, ok, 6000, look = look); a = a.after(e, Sim.course, 0.0); b = b.after(e.copy(look = null), Sim.course, 0.0) }
            fair += abs(a.skill("g06").ability - 1.5) / 80; unfair += abs(b.skill("g06").ability - 1.5) / 80 }
        println("SIM looks: error in what the app thinks they know %.2f, without allowing for looks %.2f".format(fair, unfair)); assertTrue(fair < 0.75 * unfair)
    }
    @Test fun nextLooksStretchButDoNotSwamp() { val r = Random(6); val shares = ArrayList<Double>(); val full = ArrayList<Double>()
        for (s in 1..60) { val fool = DoubleArray(Sight.SIZE) { 0.05 }.also { it[0] = 2.5 }; val l = watched(fool, s, 200)
            repeat(40) { val k = l.sight.next(r); shares += 1 - sigmoid(Sight.KNOWN - Taste.dot(k.all, fool)) / sigmoid(Sight.KNOWN); val o = l.sight.next(r, only = "thin"); full += o.thin; assertTrue(k.all.all { it in 0.0..1.0 }); assertTrue(k != Look.PLAIN) } }
        println("SIM looks: the next pose costs %.0f%% of right answers on average; a look that does not fool comes at %.2f of full".format(shares.average() * 100, full.average()))
        assertTrue(shares.average() in 0.05..0.28); assertTrue(full.average() > 0.6)
        val new = Sight.fresh(); val soft = (1..300).map { new.fooled(new.next(r, 0.0)) }.average(); val bold = (1..300).map { new.fooled(new.next(r, 1.0)) }.average(); assertTrue("$soft $bold", bold > soft + 0.08)
    }

    @Test fun findsHowDeepSomeoneThinks() { val got = IntArray(4); var exact = 0; var near = 0; val n = 400; val rows = ArrayList<Pair<Double, Double>>()
        for (s in 1..n) { val r = Random(s); val deep = 1 + s % 4; val know = 1.0 + Taste.gauss(r); var l = Learner.fresh()
            repeat(50) { val need = 1 + r.nextInt(4); val d = r.nextDouble() * 0.6; l = l.after(Evidence("g11", "f$need", d, r.nextDouble() < sigmoid(know - (d * 5 - 2.5) - 1.5 * maxOf(0, need - deep)), 6000, stage = need), Sim.course, 0.0) }
            val at = l.depth(Sim.course, "g11").at; if (at == deep) exact++; if (abs(at - deep) <= 1) near++; got[at - 1]++; rows += deep.toDouble() to at.toDouble() }
        val m = match(rows.map { it.first }, rows.map { it.second }); println("SIM depth: after 50 answers exactly right for ${exact * 100 / n}%%, within one stage for ${near * 100 / n}%%, r = %.2f".format(m))
        assertTrue("$exact ${got.toList()}", exact > 0.5 * n); assertTrue("$near", near > 0.92 * n); assertTrue(m > 0.7)
    }
    @Test fun depthLeansOnNeighbours() { val c = Sim.course; var l = Learner.fresh(); assertEquals(2, l.depth(c, "g12").at)
        fun many(ok: (Int) -> Boolean) { var x = Learner.fresh(); for (t in listOf("g08", "g11")) repeat(30) { val need = 1 + it % 4; x = x.after(Evidence(t, "f", 0.4, ok(need), 6000, stage = need), c, 0.0) }; l = x }
        many { true }; val high = l.depth(c, "g12"); many { it == 1 }; val low = l.depth(c, "g12"); assertTrue("$high", high.sureAtLeast(3) > 0.55); assertTrue("$low", low.at == 1)
        // Its own evidence wins in the end.
        repeat(40) { val need = 1 + it % 4; l = l.after(Evidence("g12", "f", 0.4, true, 6000, stage = need), c, 0.0) }; assertTrue("${l.depth(c, "g12")}", l.depth(c, "g12").at >= 3)
        for (d in listOf(high, low, l.depth(c, "g30"))) { assertEquals(1.0, d.chances.sum(), 1e-6); assertTrue(d.sureAtLeast(1) > 0.999 && d.sureAtLeast(2) >= d.sureAtLeast(3)) }
    }

    @Test fun findsTheBiasOfAnEye() { val r = Random(9); val off = ArrayList<Double>(); val wide = ArrayList<Double>(); var fair = 0; var all = 0; var said = 0; var wrong = 0; var calm = 0; val n = 400
        for (s in 1..n) for (q in Sense.entries) { val b = 0.15 * Taste.gauss(r); val sd = q.start * exp(0.35 * Taste.gauss(r)); var g = Gauge.fresh(q); var still = Gauge.fresh(q)
            fun guess(b: Double, truth: Double) = (b + sd * Taste.gauss(r)).let { if (q == Sense.ANGLE) truth + it * (10 + minOf(truth, 180 - truth)) else truth * exp(it) }
            fun truth() = if (q == Sense.ANGLE) 5 + 170 * r.nextDouble() else 1 + 99 * r.nextDouble()
            repeat(40) { val t = truth(); g = g.after(guess(b, t), t); still = still.after(guess(0.0, t), t) }
            off += abs(g.bias - b); wide += abs(g.spread / sd - 1); repeat(5) { val t = truth(); all++; if (abs(guess(b * 0.5, t) - t) <= g.slack(t)) fair++ }
            g.note()?.let { said++; if (("bigger" in it) != (b > 0)) wrong++ }; if (still.note() != null) calm++ }
        println("SIM eye: after 40 guesses the bias is off by %.3f, the spread by %.0f%%; %.0f%% of honest guesses count as close; told ${said * 100 / (3 * n)}%% of people, $wrong of $said the wrong way round; told $calm of ${3 * n} unbiased people".format(off.average(), wide.average() * 100, 100.0 * fair / all))
        assertTrue(off.average() < 0.035); assertTrue(wide.average() < 0.16); assertTrue(fair > 0.65 * all) /* the rest are honest too, but further off than anyone would call close: see farOffIsNeverClose */; assertTrue(said > 0.4 * 3 * n); assertTrue(wrong <= 0.01 * said); assertTrue(calm < 0.05 * 3 * n)
    }
    /** The model of angles used before: one lean for all of them, and a start that took everyone for a sharp-eyed adult. */
    private class Flat(start: Double = 0.08, var k: Double = 0.5) { var m = 0.0; var a = 3.0; var b = 3 * start * start; val spread get() = sqrt(b / a)
        fun after(x: Double) { val y = m + (x - m).coerceIn(-3.5 * spread - 0.1, 3.5 * spread + 0.1); val k0 = minOf(k, 20.0); val a0 = minOf(a, 12.0); val b0 = b * a0 / a; b = b0 + 0.5 * k0 / (k0 + 1) * (y - m) * (y - m); m = (k0 * m + y) / (k0 + 1); k = k0 + 1; a = a0 + 0.5 } }
    /** People from sharp adults to children with few yardsticks, whose eye has one lean for corners under 90° and another above: not the smooth bend the app believes in. Each guess is foretold before it is seen. */
    @Test fun anglesNeedTwoLeans() { val r = Random(31); val n = 600; val hits = Array(3) { DoubleArray(40) }; val off = Array(3) { DoubleArray(40) }; var told = 0; var wrong = 0; var calm = 0; var most = 0.0
        fun size(t: Double) = 10 + minOf(t, 180 - t)
        repeat(n) { val sd = (0.3 * exp(0.45 * Taste.gauss(r))).coerceIn(0.1, 0.8); val all = 0.08 * Taste.gauss(r); val pull = 0.08 + 0.12 * Taste.gauss(r); val was = Flat(); val wide = Flat(0.25, 2.0); var g = Gauge.fresh(Sense.ANGLE); var still = g
            for (i in 0 until 40) { val t = 10 + 160 * r.nextDouble(); val lean = all + if (t < 90) pull else -pull; val x = (lean + sd * Taste.gauss(r)).coerceIn(-1.5, 1.5)
                for ((j, w) in listOf(was.m to was.spread, wide.m to wide.spread, g.lean(t) to g.spread).withIndex()) { val z = (x - w.first) / w.second; hits[j][i] += (z * z / 2 + Math.log(w.second)) / n; off[j][i] += abs(lean - w.first) * size(t) / n }
                val said = t + x * size(t); was.after(x); wide.after(x); g = g.after(said, t); still = still.after(t + (x - lean) * size(t), t) }
            most = maxOf(most, abs(g.bend)); val word = g.note(); if (word != null) { told++; val small = all + pull; val big = all - pull; fun says(what: String, v: Double) = Regex("$what as (a little )?'(bigger|smaller)'").find(word)?.let { (it.groupValues[2] == "bigger") != (v > 0) } ?: false
                if (says("small angles", small) || says("wide \\w+", big) || says("see angles", all)) wrong++ }
            if (still.note() != null) calm++ }
        fun at(j: Int, over: IntRange) = over.map { hits[j][it] }.average()
        fun deg(j: Int, over: IntRange) = over.map { off[j][it] }.average()
        for ((what, over) in listOf("guesses 1 to 5" to 0..4, "6 to 15" to 5..14, "16 to 40" to 15..39)) println("SIM angles, $what: surprise %.3f → %.3f (one lean, wider start) → %.3f (two leans); the usual miss foretold to within %.1f° → %.1f° → %.1f°".format(at(0, over), at(1, over), at(2, over), deg(0, over), deg(1, over), deg(2, over)))
        println("SIM angles: told $told of $n, $wrong wrongly; told $calm of $n whose eye does not lean")
        for (over in listOf(0..4, 5..14, 15..39)) { assertTrue(at(2, over) < at(0, over)); assertTrue(at(2, over) <= at(1, over) + 0.003); assertTrue(deg(2, over) < deg(0, over)) }
        assertTrue(told > 0.15 * n && wrong <= 0.03 * told); assertTrue(calm < 0.06 * n); assertTrue(most < 1) }
    @Test fun findsTheBendOfAnEye() { val r = Random(32); val off = ArrayList<Double>(); for (bend in listOf(-0.2, 0.0, 0.2)) repeat(200) { var g = Gauge.fresh(Sense.ANGLE); repeat(40) { val t = 10 + 160 * r.nextDouble(); g = g.after(t + (0.05 + bend * cos(Math.toRadians(t)) + 0.12 * Taste.gauss(r)) * (10 + minOf(t, 180 - t)), t) }
            off += abs(g.bend - bend); if (bend != 0.0) assertTrue("$g", (g.bend > 0) == (bend > 0)) }; println("SIM angles: after 40 guesses the bend is off by %.3f".format(off.average())); assertTrue(off.average() < 0.045)
        var g = Gauge.fresh(Sense.ANGLE); repeat(20) { g = g.after(50.0 + it % 3, 40.0).after(120.0 + it % 3, 140.0) }; assertEquals("You often see small angles as 'bigger' than they are, and wide ones as 'smaller'.", g.note()); val sure = g.bend; repeat(200) { g = g.after(90.0 + it % 2, 90.0) }; assertTrue("equal corners say nothing about the bend", g.bend > 0.6 * sure)
        assertNull(g.doubted().note()); assertTrue(g.doubted().bend < g.bend) }
    /** Saves from before eyes could bend hold five numbers for angles. */
    @Test fun oldEyesCanStillBeRead() { val l = Learner.fresh().copy(gauges = Sense.entries.associateWith { Gauge.fresh(it).after(40.0, 35.0) }); assertEquals(l.gauges, Learner.read(l.json())!!.gauges); val o = Json.obj(l.json())
        fun eye(v: List<Number>) = Learner.read(Json.write(o + ("eye" to mapOf("ANGLE" to v))))!!.gauges[Sense.ANGLE]
        val old = eye(listOf(0.1, 9.5, 7.5, 0.06, 9))!!; assertEquals(0.1, old.bias, 1e-12); assertEquals(sqrt(0.06 / 7.5), old.spread, 1e-12); assertEquals(9, old.seen); assertEquals(0.0, old.bend, 0.0); assertTrue(old.after(50.0, 40.0).slack(40.0).isFinite())
        for (bad in listOf(listOf(0.1, 0, 3, 0.1, 2), listOf(0.1, 2, -3, 0.1, 2, 0.1, 0, 3), listOf(0.1, 2, 3))) assertNull(eye(bad)); assertEquals(0.0, eye(listOf(0.1, 2, 3, 0.1, 2, 0.5, 9, 1))!!.bend, 0.0) }
    /** "Good eye" must never be said of a guess that anyone can see is wrong, however unsteady the eye. */
    @Test fun farOffIsNeverClose() { for ((q, most) in listOf(Sense.LENGTH to 0.25, Sense.AREA to 0.30, Sense.VOLUME to 0.351)) { val r = Random(8); var g = Gauge.fresh(q); repeat(60) { assertTrue("$q ${g.slack(100.0)}", g.slack(100.0) in 7.0..100 * most); g = g.after(100 * r.nextDouble(0.3, 3.0), 100.0) } } }
    @Test fun slackIsSensible() { for (q in Sense.entries) { val g = Gauge.fresh(q); assertNull(g.note()); for (t in listOf(1.0, 10.0, 45.0, 90.0, 120.0, 175.0)) { assertTrue(g.slack(t) > 0); assertEquals(2 * g.slack(t), g.gap(t), 1e-9) } }
        // Before their eye is known, only what everyone would call close counts: about 20° at a square corner, 4° at a sharp one.
        val a = Gauge.fresh(Sense.ANGLE); assertEquals(12.0, a.slack(90.0), 1.0); assertTrue(a.slack(10.0) in 2.0..4.0); assertEquals(a.slack(10.0), a.slack(170.0), 1e-9)
        var sharp = a; repeat(40) { sharp = sharp.after(70.0 + it % 2, 70.0) }; assertTrue(sharp.slack(70.0) <= a.slack(70.0)) // a newcomer starts at the cap, so a sharp eye only shows after some 40 good guesses
        repeat(40) { sharp = sharp.after(70.0 + it % 2, 70.0) }; assertTrue(sharp.slack(70.0) < 0.7 * a.slack(70.0)); val slipped = sharp.after(700.0, 70.0); assertTrue("one slip of the finger", slipped.slack(70.0) < 1.5 * a.slack(70.0) && slipped.bias < 0.06)
        assertTrue(Gauge.fresh(Sense.LENGTH).after(0.0, 5.0).slack(5.0).isFinite()); assertTrue(a.after(0.0, 0.0).slack(0.0).isFinite()) }

    @Test fun findsWhatTurningCosts() { val truth = ArrayList<Double>(); val found = ArrayList<Double>(); val slips = ArrayList<Double>(); val seen = ArrayList<Double>(); var slow = 0; var quick = 0
        for (s in 1..300) { val r = Random(s); val base = 5 * exp(0.3 * Taste.gauss(r)); val rate = 2.0 * exp(0.6 * Taste.gauss(r)); val slip = 0.4 * r.nextInt(4); var t = Turning.fresh()
            fun live(rate: Double, slip: Double): Turning { var x = Turning.fresh(); repeat(80) { val d = r.nextDouble() * 180; x = x.after(d, ((base + rate * d / 100) * 1000 * exp(0.35 * Taste.gauss(r))).toLong(), r.nextDouble() < sigmoid(1.2 - slip * d / 100), 1.2, 0.2) }; return x }
            t = live(rate, slip); truth += rate; found += t.rate; slips += slip; seen += t.slip; if (live(6.0, 0.9).helps) slow++; if (live(1.0, 0.1).helps) quick++ }
        println("SIM turning: time per degree r = %.2f, mistakes per degree r = %.2f after 80 turns; tracing paper offered to $slow of 300 slow turners and $quick of 300 quick ones".format(match(truth, found), match(slips, seen)))
        assertTrue(match(truth, found) > 0.75); assertTrue(match(slips, seen) > 0.5); assertTrue(slow > 270); assertTrue(quick < 15); assertFalse(Turning.fresh().helps)
        assertEquals(Turning.fresh().cost(90.0), Turning.fresh().cost(270.0), 1e-9); assertEquals(0.0, Turning.fresh().load(360.0), 1e-9); assertEquals(3600.0, Turning.fresh().cost(180.0), 1e-9)
    }

    /** Pretend drags of each kind, at any size, speed and place, with a shaky finger. */
    private fun drag(k: Drag, r: Random): List<Triple<Number, Number, Number>> { val out = ArrayList<Triple<Number, Number, Number>>(); var t = 0L; var at = P(60 + 200 * r.nextDouble(), 60 + 200 * r.nextDouble()); val fast = 120 + 260 * r.nextDouble()
        fun put(p: P) { at = p; t += 16; out += Triple(t, (p.x + Taste.gauss(r) * 0.4).toFloat(), (p.y + Taste.gauss(r) * 0.4).toFloat()) }
        fun go(to: P, speed: (Double) -> Double) { val a = at; val n = (a far to); var s = 0.0; while (s < n) { s += speed(s / n) * 0.016; put(a + (to - a) * (s / n).coerceAtMost(1.0)) } }
        fun wait(ms: Int) = repeat(ms / 16) { put(at) }
        when (k) {
            Drag.STILL -> { wait(80 + r.nextInt(700)) }
            Drag.AIMING -> go(at + P.polar(70 + 120 * r.nextDouble(), r.nextDouble() * 360)) { u -> fast * (if (u < 0.6) 1.0 else 1.05 - u) + 12 }
            Drag.TESTING -> { val a = at; val b = a + P.polar(50 + 80 * r.nextDouble(), r.nextDouble() * 360); repeat(2 + r.nextInt(3)) { go(b + P(Taste.gauss(r) * 3, Taste.gauss(r) * 3)) { fast }; go(a + P(Taste.gauss(r) * 3, Taste.gauss(r) * 3)) { fast } } }
            Drag.WANDERING -> { var d = r.nextDouble() * 360; val bend = 2.5 + 2 * r.nextDouble(); var sway = 0.0; repeat(150 + r.nextInt(250)) { sway += Taste.gauss(r) * 0.8 - sway * 0.05; d += sway * bend / 2; if (at.x !in 20.0..300.0 || at.y !in 20.0..300.0) d = (P(160, 160) - at).dir; put(at + P.polar(fast * 0.016, d)) } }
            Drag.STUCK -> repeat(3 + r.nextInt(3)) { wait(700 + r.nextInt(1500)); go(at + P.polar(4 + 14 * r.nextDouble(), r.nextDouble() * 360)) { 40.0 } }
        }
        return out }
    @Test fun readsAHand() { val r = Random(3); val n = 400; var all = 0
        for (k in Drag.entries) { val got = (1..n).map { Hand.read(drag(k, r)).also { h -> assertEquals(1.0, h.chances.sum(), 1e-9) }.most }.groupingBy { it }.eachCount(); println("SIM hand: $k read as $got"); assertTrue("$k $got", (got[k] ?: 0) > 0.75 * n); all += got[k] ?: 0 }
        assertTrue(all > 0.87 * 5 * n); assertEquals(Drag.STILL, Hand.read(emptyList()).most); assertEquals(Drag.STILL, Hand.read(listOf(Triple(0, 3, 4))).most)
    }

    @Test fun oldSavesStillOpen() { val l = Sim.live(Sim.Person(8), Sim.Way.PERSONAL, 12); val o = Json.obj(l.json())
        val old = Json.write(o - setOf("sight", "depth", "eye", "turn", "strain")); val back = Learner.read(old)!!; assertEquals(l.skills, back.skills); assertEquals(l.bugs, back.bugs); assertEquals(0, back.sight.seen); assertTrue(back.depths.isEmpty()); assertEquals(Turning.fresh(), back.turning)
        assertEquals(l.json(), Learner.read(l.json())!!.json())
        // A damaged part costs that part, not the learner.
        val bad = Json.write(o + mapOf("sight" to mapOf("m" to listOf(1, 2)), "depth" to mapOf("g01" to listOf(1.0)), "eye" to mapOf("NOSE" to listOf(1, 2, 3, 4, 5)))); val b = Learner.read(bad)!!; assertEquals(0, b.sight.seen); assertTrue(b.depths.isEmpty() && b.gauges.isEmpty()); assertEquals(l.skills, b.skills)
    }

    @Test fun waysInFitTheDepth() { val r = Random(4); val ways = listOf(Approach("a", "", setOf(Trait.SEE), depth = 1..2), Approach("b", "", setOf(Trait.PLAY), depth = 2..3), Approach("c", "", setOf(Trait.EXPLAIN), depth = 3..4), Approach("d", "", setOf(Trait.MAKE), depth = 4..4)); val t = Taste.fresh(Params()); val now = Taste.Now(0.5, 0.0, 0.0)
        for (deep in 1..4) { val got = (1..400).map { t.choose("g01", ways, now, Params(), emptyMap(), r, deep) }; assertTrue(got.all { it.approach.depth.first <= deep + 1 }); assertTrue(got.all { it.chance in 0.0..1.0 }); if (deep == 4) assertTrue(got.count { it.approach.id == "a" } < 70) }
        assertEquals("d", t.choose("g01", ways.takeLast(1), now, Params(), emptyMap(), r, 1).approach.id)
    }
    @Test fun theDirectorMindsDepthAndLooks() { val c = Sim.course; val bad = java.util.concurrent.atomic.AtomicInteger()
        (1..60).toList().parallelStream().forEach { s -> Sim.live(Sim.Person(s), Sim.Way.PERSONAL, 40, s, watch = { l, _, m, _ -> if (m is Moment.Prove && c[m.topic].prove > 3 && l.depth(c, m.topic).at < 2) bad.incrementAndGet() }) }
        assertEquals("a Prove far above someone", 0, bad.get())
        // Someone turned figures fool, in an app where one topic has a repair made for that.
        val fooled = watched(DoubleArray(Sight.SIZE).also { it[0] = 3.0 }, 1, 160).let { it.copy(met = it.skills.keys) }; assertEquals("tilt", fooled.sight.worst()); assertTrue(fooled.notes().any { "Turned figures" in it.words })
        val plain = Director(c, Random(1)).options(fooled, Session(), 0.0).map { it.moment }; assertTrue(plain.any { it is Moment.Recall && it.look == "tilt" })
        val made = Course(c.topics.map { if (it.id == "g06") it.copy(bugs = it.bugs + "mustSitFlat", looks = mapOf("tilt" to "mustSitFlat")) else it })
        val fix = Director(made, Random(1)).options(fooled, Session(), 0.0).map { it.moment }.filterIsInstance<Moment.Repair>().single { it.look == "tilt" }; assertEquals("g06" to "mustSitFlat", fix.topic to fix.bug)
        val after = Director.looked(fooled, fix); assertTrue(after.sight.load(Look.only("tilt")) < fooled.sight.load(Look.only("tilt"))); assertTrue(after.sight.doubt(Look.only("tilt")) > fooled.sight.doubt(Look.only("tilt")))
        val shallow = Learner.fresh().copy(depths = mapOf("g37" to Depth(listOf(0.97, 0.01, 0.01, 0.01), 30))); assertFalse(Director(c).mayProve(shallow, "g37"))
    }
}
