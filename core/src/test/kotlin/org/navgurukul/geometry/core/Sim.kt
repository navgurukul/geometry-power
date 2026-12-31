package org.navgurukul.geometry.core

import org.navgurukul.geometry.core.fleet.Event
import org.navgurukul.geometry.core.learn.*
import java.io.File
import kotlin.math.exp
import kotlin.math.ln
import kotlin.random.Random

/** Made-up learners who differ in what helps them, what fools their eye, how deep they think and how they turn things. They show the algorithms do their job; they say nothing about real people. */
object Sim {
    private val ways = listOf(
        Approach("touch", "", setOf(Trait.HANDS, Trait.DISCOVER), depth = 1..2), Approach("watch", "", setOf(Trait.SEE, Trait.GUIDED), depth = 1..3), Approach("tale", "", setOf(Trait.STORY), depth = 1..2),
        Approach("bet", "", setOf(Trait.PREDICT, Trait.PLAY), depth = 2..3), Approach("compare", "", setOf(Trait.COMPARE, Trait.EXPLAIN), depth = 3..4), Approach("make", "", setOf(Trait.MAKE, Trait.DISCOVER), depth = 2..4))
    private fun load(ways: List<Approach>, prove: (String) -> Int): Course {
        @Suppress("UNCHECKED_CAST") val ts = Json.read(File(System.getProperty("topics")).readText()) as List<Map<String, Any?>>
        return Course(ts.map { t -> TopicInfo(t.s("id"), t.s("title"), t.s("world"), t.l("prereqs").map { it.toString() }, ways, listOf("flip", "drop"), prove = prove(t.s("world"))) })
    }
    val course: Course by lazy { load(ways) { if (it == "Reason") 4 else 3 } }
    /** The same topics for an app that knows nothing of depth. */
    private val flat: Course by lazy { load(ways.map { it.copy(depth = 1..4) }) { 1 } }
    val done = java.util.concurrent.ConcurrentHashMap<String, Int>()
    enum class Way { PERSONAL, RANDOM_APPROACH, IN_ORDER, KNOWS_ALL }
    /** Which of the geometry beliefs are switched on. */
    enum class Use(val looks: Boolean, val depth: Boolean, val turns: Boolean) { ALL(true, true, true), NONE(false, false, false), LOOKS(true, false, false), DEPTH(false, true, false) }

    /** The truth the app never sees. */
    class Person(seed: Int, val hardness: Map<String, Double> = emptyMap(), val shared: Map<String, Double> = emptyMap(), usual: DoubleArray = DoubleArray(Sight.SIZE) { 0.5 }, eyes: Double = 0.0, val needs: Map<String, Double> = emptyMap(), slow: Double = 2.0,
                 /** True for people built on another model than the app's: a look or a missing stage spoils an answer outright, by chance, instead of making it harder. */ val other: Boolean = false) {
        val r = Random(seed)
        val likes = DoubleArray(Trait.entries.size) { Taste.gauss(r) * 0.45 }
        val know = course.topics.withIndex().associate { (i, t) -> t.id to (if (i < r.nextInt(0, 12)) 1.2 else -2.2) }.toMutableMap()
        val stay = HashMap<String, Double>(); val seen = HashMap<String, Double>(); val bugs = course.topics.filter { r.nextDouble() < 0.35 }.map { it.id + ".flip" }.toMutableSet()
        // Most looks cost a little, and one or two fool this person badly.
        private val own = Random(seed + 900_000)
        val fool = DoubleArray(Sight.SIZE) { (usual[it] + 0.35 * Taste.gauss(own)).coerceAtLeast(0.0) }.also { f -> repeat(1 + own.nextInt(2)) { f[own.nextInt(Sight.SIZE)] += 1.2 + own.nextDouble() } }
        private val thinker = 0.8 + 2.4 * own.nextDouble()
        val deep = course.topics.associate { it.id to (thinker + 0.4 * Taste.gauss(own)).coerceIn(1.0, 4.0) }.toMutableMap()
        val bias = Sense.entries.associateWith { eyes + 0.12 * Taste.gauss(own) }; val spread = Sense.entries.associateWith { it.start * exp(0.35 * Taste.gauss(own)) }; /** Most eyes see corners as nearer to 90° than they are. */ private val pull = 0.08 + 0.1 * Taste.gauss(own)
        val base = 5 * exp(0.3 * Taste.gauss(own)); val rate = slow * exp(0.6 * Taste.gauss(own)); val slip = 0.3 * exp(0.5 * Taste.gauss(own))
        fun level(t: String, now: Double) = know.getValue(t) - (seen[t]?.let { 1.6 * ln(1 + 0.23 * (now - it) / (stay[t] ?: 1.0)) * 0.5 } ?: 0.0)
        fun loss(look: Look, need: Double, turned: Double, t: String) = look.all.indices.sumOf { look.all[it] * fool[it] } + 1.5 * (need - deep.getValue(t).toInt()).coerceAtLeast(0.0) + slip * turned / 100
        fun chance(t: String, hard: Double, now: Double, look: Look, need: Double, turned: Double): Double {
            if (!other) return sigmoid(level(t, now) - hard - loss(look, need, turned, t))
            return look.all.indices.fold(sigmoid(level(t, now) - hard)) { p, i -> p * (1 - (0.3 * fool[i]).coerceAtMost(0.8) * look.all[i]) } * Math.pow(0.5, (need - deep.getValue(t).toInt()).coerceAtLeast(0.0)) * (1 - 0.1 * slip * turned / 100)
        }
        /** Teaching works less well two or more stages above someone, or wholly below them, and pulls them a little deeper. */
        fun teach(t: String, a: Approach, now: Double) {
            val at = deep.getValue(t).toInt(); val span = ways.first { it.id == a.id }.depth; val suits = if (span.first > at + 1) 0.35 else if (span.last < at) 0.75 else 1.0
            val fit = a.traits.sumOf { likes[it.ordinal] } + (shared["$t|${a.id}"] ?: 0.0); val base = course[t].prereqs.minOfOrNull { level(it, now) } ?: 1.0
            know[t] = minOf(3.0, know.getValue(t) + 0.75 * suits * exp(fit) * sigmoid(2 * (base + 0.6))); seen[t] = now; stay[t] = (stay[t] ?: 0.8) * 1.3
            deep[t] = (deep.getValue(t) + if (suits == 1.0 && span.last > at) 0.25 else 0.05).coerceAtMost(4.0)
        }
        /** Work made for one look loosens its hold. */
        fun lookedAt(name: String) { val i = Look.NAMES.indexOf(name); fool[i] *= 0.6 }
        fun tryIt(t: String, d: Double, now: Double, probe: Boolean, look: Look = Look.PLAIN, stage: Int = 1, turned: Double = 0.0, tell: Use = Use.ALL): Evidence {
            val fam = "s$stage"; val p = chance(t, d * 5 - 2.5 + (hardness[t] ?: 0.0), now, look, needs["$t.$fam"] ?: stage.toDouble(), turned); val bug = "$t.flip" in bugs
            val ok = if (bug) r.nextDouble() < 0.1 else r.nextDouble() < p
            val gap = now - (seen[t] ?: now); know[t] = minOf(3.0, know.getValue(t) + 0.06); seen[t] = now; if (ok && gap > 0.5) stay[t] = (stay[t] ?: 0.8) * 1.9
            // Meeting a look and seeing what came of it loosens its hold a little.
            for (i in fool.indices) fool[i] *= 1 - 0.004 * look.all[i]
            return Evidence(t, fam, d, ok, ((base + rate * turned / 100) * 1000 * exp(Taste.gauss(r) * 0.35)).toLong(), 0, if (ok) "R" else if (bug && r.nextDouble() < 0.85) "F" else "Z${r.nextInt(6)}", "R", mapOf("flip" to "F", "drop" to "D"), 0.0, null, probe,
                look.takeIf { tell.looks }, stage.takeIf { tell.depth }, turned.takeIf { tell.turns && it > 0 })
        }
        fun guess(s: Sense, truth: Double): Double { val e = bias.getValue(s) + (if (s == Sense.ANGLE) pull * Math.cos(Math.toRadians(truth)) else 0.0) + spread.getValue(s) * Taste.gauss(own); return if (s == Sense.ANGLE) truth + e * (10 + minOf(truth, 180 - truth)) else truth * exp(e) }
    }
    /** Any look at all: what an app draws when it varies figures without knowing the learner, and what the world shows. */
    fun anyLook(r: Random) = Look.of(DoubleArray(Sight.SIZE) { if (r.nextDouble() < 0.4) r.nextDouble() else 0.0 })

    fun live(p: Person, way: Way, days: Int = 45, seed: Int = 1, params: Params = Params(), use: Use = Use.ALL, watch: (Learner, Evidence, Moment, Double) -> Unit = { _, _, _, _ -> }, log: (Event) -> Unit = {}): Learner {
        val c = if (use.depth) course else flat; val r = Random(seed); val dir = Director(c, r); var l = Learner.fresh(params); var pl = Placement.begin(c, 0.3); val order = c.topics.map { it.id }; val taught = HashMap<String, Int>()
        while (true) { val t = pl.next() ?: break; pl = pl.after(t, p.tryIt(t, 0.5, 0.0, false).correct) }
        l = pl.into(l, 0.0)
        for (day in 0 until days) { if (r.nextDouble() < 0.25) continue
            var s = Session(); var now = day.toDouble()
            repeat(6) {
                var m = if (way == Way.IN_ORDER) { val t = order.firstOrNull { (taught[it] ?: 0) < 5 } ?: order.random(r); taught.merge(t, 1, Int::plus); Moment.Teach(t, l.taste.choose(t, c[t].approaches, Taste.Now(0.5, 0.0, 0.0), l.params, emptyMap(), r), true, "") } else dir.next(l, s, now)
                if (m is Moment.Teach && way != Way.PERSONAL) { val a = if (way == Way.KNOWS_ALL) ways.filter { it.depth.first <= p.deep.getValue(m.topic).toInt() + 1 }.maxBy { w -> w.traits.sumOf { p.likes[it.ordinal] } } else ways.random(r); m = m.copy(pick = Taste.Pick(a, 1.0 / ways.size, Taste.features(a, Taste.Now(0.5, 0.0, 0.0)))) }
                if (m is Moment.Teach) { l = Director.begun(l, m, c, now, log); p.teach(m.topic, m.pick.approach, now) }
                if (m is Moment.Repair) { if (r.nextDouble() < 0.7) p.bugs -= m.topic + "." + m.bug }
                val lean = (m as? Moment.Repair)?.look ?: (m as? Moment.Recall)?.look; if (lean != null) p.lookedAt(lean)
                done.merge(m::class.simpleName!! + if (lean != null) " for a look" else "", 1, Int::plus)
                var wrong = 0
                repeat(3) { k -> now += 0.002; val d = l.difficulty(c, m.topic, now); val look = if (use.looks) l.sight.next(r, 0.5, lean) else anyLook(r)
                    val stage = if (m is Moment.Prove) course[m.topic].prove else if (use.depth) (l.depth(c, m.topic).at + r.nextInt(2)).coerceAtMost(4) else 1 + r.nextInt(4)
                    val e = p.tryIt(m.topic, d, now, m is Moment.Prove || m is Moment.Recall || k == 2, look, stage, if (r.nextDouble() < 0.4) r.nextDouble() * 180 else 0.0, use); if (!e.correct) wrong++; watch(l, e, m, now); l = l.after(e, c, now, log) }
                if (r.nextDouble() < 0.3) { val q = Sense.entries.random(r); val truth = if (q == Sense.ANGLE) 10 + r.nextDouble() * 160 else 2 + r.nextDouble() * 60; l = l.estimated(m.topic, q, p.guess(q, truth), truth, log) }
                l = Director.looked(l, m)
                s = Session(s.minutes + 4, s.done + Director.key(m), if (wrong >= 2) s.failed + (m.topic to (s.failed[m.topic] ?: 0) + 1) else s.failed, m)
            } }
        return l
    }
    /** Average true chance on middling problems in every topic, in any look and at every depth, with no help, two weeks after stopping. */
    fun exam(p: Person, day: Double): Double { val r = Random(77); return course.topics.map { t -> (1..8).map { k -> p.chance(t.id, p.hardness[t.id] ?: 0.0, day, anyLook(r), p.needs["${t.id}.s${1 + k % 4}"] ?: 1.0 + k % 4, r.nextDouble() * 90) }.average() * if ("${t.id}.flip" in p.bugs) 0.15 else 1.0 }.average() }
}
