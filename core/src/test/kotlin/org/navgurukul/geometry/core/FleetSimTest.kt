package org.navgurukul.geometry.core

import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.fleet.Event
import org.navgurukul.geometry.core.fleet.Trainer
import org.navgurukul.geometry.core.learn.*
import kotlin.math.abs
import kotlin.random.Random

class FleetSimTest {
    private class Run(val events: List<Event>, val exam: Double, val who: List<Int> = emptyList())
    /** What is true of nearly everyone here, and not what the app starts out believing. */
    private object Crowd {
        private val r = Random(4); val hard = Sim.course.topics.associate { it.id to Taste.gauss(r) * 0.8 }
        // Some ways of teaching suit some topics for nearly everyone. That is what pooled logs can find and one phone cannot.
        val shared = Sim.course.topics.flatMap { t -> t.approaches.map { "${t.id}|${it.id}" to Taste.gauss(r) * 0.5 } }.toMap()
        /** Turned figures fool people here far more than the app expects, crowded ones less. */
        val looks = Sight.fresh().mean.copyOf().also { it[0] += 0.9; it[6] = 0.0 }
        const val EYE = 0.12; const val SLOW = 3.6
        fun person(s: Int) = Sim.Person(s, hard, shared, looks, EYE, emptyMap(), SLOW)
        fun run(from: Int, n: Int, p: Params) = (from until from + n).toList().parallelStream().map { s -> val out = ArrayList<Event>(); val who = person(s); Sim.live(who, Sim.Way.PERSONAL, 30, s, p) { e -> out += Event.read(e.line())!! }; Run(out, Sim.exam(who, 44.0)) }.toList()
            .let { rs -> Run(rs.flatMap { it.events }, rs.map { it.exam }.average(), rs.flatMapIndexed { i, x -> x.events.map { i } }) }
        private val all by lazy { run(1000, 260, Params()) }; val logs get() = all.events; /** Whose line each is. */ val who get() = all.who
    }
    /** How surprised an app that starts from [ps] is by each answer new people give, one list for each set of numbers. All watch the very same answers, so the comparison is fair. Lower means it understands people better. */
    private fun surprise(from: Int, n: Int, vararg ps: Params): List<List<Double>> = (from until from + n).toList().parallelStream().map { s -> val seen = arrayOfNulls<Learner>(ps.size); val off = DoubleArray(ps.size); var k = 0
        Sim.live(Crowd.person(s), Sim.Way.PERSONAL, 30, s, watch = { l, e, _, now -> k++; for ((i, p) in ps.withIndex()) { val me = seen[i] ?: l.copy(params = p, sight = Sight.fresh(p), turning = Turning.fresh(p))
            seen[i] = me.after(e, Sim.course, now) { x -> if (x.kind == "try") off[i] -= x.v("p").coerceIn(0.02, 0.98).let { Math.log(if (e.correct) it else 1 - it) } } } }); off.map { it / k } }.toList().let { rs -> ps.indices.map { i -> rs.map { it[i] } } }

    /** The whole loop: many learners' logs → new starting numbers → do they find what is true here, and help people the trainer never saw? */
    @Test fun numbersFromManyLearnersHelpNewOnes() {
        val rep = Trainer.train(Params(), Crowd.logs, Crowd.who); val p = rep.params!!; println("SIM fleet: ${rep.events} log lines. ${rep.notes.joinToString(" ")}")
        // A few looks fool each person badly on top of what is usual here, so the average person is what to compare with.
        assertTrue("says better and is worse", rep.after < rep.before)
        val start = Sight.fresh().mean; val truth = (1000 until 1260).map { Crowd.person(it).fool }.let { fs -> DoubleArray(Sight.SIZE) { i -> fs.map { it[i] }.average() } }; val got = DoubleArray(Sight.SIZE) { p.looks[Look.NAMES[it]] ?: start[it] }
        println("SIM fleet: looks, start → found (true average): " + Look.NAMES.indices.joinToString { "%s %.2f → %.2f (%.2f)".format(Look.NAMES[it], start[it], got[it], truth[it]) })
        assertTrue("nearer the truth in all", got.indices.sumOf { abs(got[it] - truth[it]) } < 0.75 * start.indices.sumOf { abs(start[it] - truth[it]) }); assertEquals("turned figures moved most", 0, got.indices.maxByOrNull { got[it] - start[it] })
        println("SIM fleet: eye ${p.eye.mapValues { "%.2f".format(it.value) }} (true lean ${Crowd.EYE}), seconds per 100° %.1f (middle person ${Crowd.SLOW}, start 2.0, one step allows 3.0)".format(p.turning["rate"]))
        for (s in Sense.entries) assertEquals(Crowd.EYE, p.eye.getValue(s.name), 0.04); assertTrue(p.turning.getValue("rate") > 2.7)
        val (a, b) = surprise(5000, 80, Params(), p); val old = Crowd.run(5000, 80, Params()).exam; val new = Crowd.run(5000, 80, p).exam
        println("SIM fleet: 80 new learners. Surprise at the same answers %.4f → %.4f, less for ${a.indices.count { b[it] < a[it] }} of 80; exam %.3f → %.3f".format(a.average(), b.average(), old, new))
        assertTrue("understands new learners better", b.average() < a.average()); assertTrue("never teaches worse", new > old - 0.015)
        assertEquals(p, Params.read(p.toJson()))
    }
    /**
     * Whether a problem family needs deeper thinking than its author said. This can only be seen when phones know fairly well how deep people think, as they do here.
     * In the simulated lives above they do not know it well enough, and then this part must (and does) leave the numbers alone.
     */
    @Test fun findsFamiliesMarkedWithTheWrongStage() { val r = Random(8); val truth = mapOf("a" to (2 to 3), "b" to (2 to 2), "c" to (3 to 2), "d" to (1 to 1)); val es = ArrayList<Pair<Event, Int>>()
        repeat(700) { person -> val near = r.nextInt(4); val z = List(4) { if (it == near) 0.7 else 0.1 }; val deep = 1 + if (r.nextDouble() < 0.6) near else r.nextInt(4); val know = 0.5 + 0.7 * Taste.gauss(r); val truly = know + 0.5 * Taste.gauss(r)
            repeat(5) { for ((fam, n) in truth) { val ok = r.nextDouble() < sigmoid(truly - 1.5 * maxOf(0, n.second - deep)); es += Event("try", "g06", mapOf("ok" to if (ok) 1.0 else 0.0, "d" to 0.5, "a" to know, "v" to 0.25, "p" to 0.6, "need" to n.first.toDouble(), "z1" to z[0], "z2" to z[1], "z3" to z[2]), mapOf("fam" to fam)) to person } } }
        val rep = es.shuffled(r).let { all -> Trainer.train(Params(), all.map { it.first }, all.map { it.second }) }; val got = truth.mapValues { (f, n) -> rep.params!!.stage["g06.$f"] ?: n.first.toDouble() }
        println("SIM fleet: stage each family needs, marked → found (true): " + truth.entries.joinToString { (f, n) -> "%d → %.2f (%d)".format(n.first, got[f], n.second) }); for ((f, n) in truth) assertEquals(f, n.second.toDouble(), got.getValue(f), 0.4)
    }
    /** The same logs with every outcome drawn afresh from what the app already believes. Nothing is left to find, so nothing may change. */
    @Test fun noiseIsRefused() { val now = Params(); val turn = Turning.fresh()
        val kept = (1..6).toList().parallelStream().map { s -> val r = Random(s); val es = Crowd.logs.filterIndexed { i, _ -> i % 6 == s % 6 }.map { e -> when (e.kind) {
                "try" -> e.copy(f = e.f + ("ok" to if (r.nextDouble() < e.v("p")) 1.0 else 0.0), t = e.t - "bug")
                "eye" -> e.copy(f = e.f + ("miss" to (if (e.v("n") < 3) 0.0 else e.v("b")) + Sense.valueOf(e.t.getValue("sense")).start * Taste.gauss(r)))
                "turn" -> e.copy(f = e.f + ("sec" to (turn.base + turn.rate * e.v("deg") / 100) * (1 + 0.3 * Taste.gauss(r)).coerceAtLeast(0.1)))
                else -> e } }
            Trainer.train(now, es, Crowd.who.filterIndexed { i, _ -> i % 6 == s % 6 }).let { it.notes.count { n -> "kept" in n } to it } }.toList()
        println("SIM fleet: parts kept from pure noise, six tries of ${kept[0].second.notes.size - 2} parts each: ${kept.map { it.first }}"); assertTrue("${kept.map { it.second.notes }}", kept.sumOf { it.first } <= 2)
    }
    @Test fun tooFewLogsChangeNothing() {
        val out = ArrayList<Event>(); Sim.live(Sim.Person(1), Sim.Way.PERSONAL, 8) { out += it }; assertNull(Trainer.train(Params(), out.take(300)).params)
    }
    /** Only known fields, no answer text, no clock time, nothing that could tell two people apart for good. */
    @Test fun linesHoldNothingPersonal() {
        val f = Look.NAMES + "ok d g h a v S gap p sec flow chances under lc ld need z1 z2 z3 deg tc td gain p0 chance n miss b".split(' '); val t = "fam bug could pre way sense".split(' ')
        for (e in Crowd.logs.take(20000)) { assertTrue("$e", e.f.keys.all { it in f } && e.t.keys.all { it in t }); assertTrue(e.line().length < 420); assertTrue("$e", e.f.values.all { abs(it) < 400 }) }
        assertEquals(setOf("try", "worked", "unjudged", "eye", "turn"), Crowd.logs.map { it.kind }.toSet())
    }
    /** The laptop tool, on files such as people would send: one sent twice, one half broken, one that is not a log at all. */
    @Test fun theLaptopToolReadsSharedFiles() {
        val dir = File("build/shared-logs").apply { deleteRecursively(); mkdirs() }; val out = File(dir, "params.json"); val logs = File(dir, "logs").apply { mkdirs() }
        (1..60).toList().parallelStream().forEach { s -> val lines = ArrayList<String>(); Sim.live(Sim.Person(s + 9000), Sim.Way.PERSONAL, 30, s) { lines += it.line() }; File(logs, "p$s.txt").writeText(lines.joinToString("\n")) }
        val one = File(logs, "p1.txt").readLines(); File(logs, "p1-again.txt").writeText(one.joinToString("\n")); File(logs, "p2.txt").appendText("\n{\"k\":\"try\",\"topic\":\n%%%\n"); File(logs, "holiday.txt").writeText("Not a log.\nAt all.")
        val before = System.out; val said = java.io.ByteArrayOutputStream(); System.setOut(java.io.PrintStream(said)); try { org.navgurukul.geometry.core.fleet.main(arrayOf(out.path, logs.path)) } finally { System.setOut(before) }
        println("SIM tool: " + said.toString().trim().replace("\n", " "))
        assertTrue(said.toString(), "62 files" in said.toString()); assertEquals(out.exists(), "Wrote version" in said.toString()); if (out.exists()) assertTrue(Params.read(out.readText())!!.version > Params().version)
    }
}
