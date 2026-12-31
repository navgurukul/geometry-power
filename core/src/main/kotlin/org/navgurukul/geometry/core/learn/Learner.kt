package org.navgurukul.geometry.core.learn

import org.navgurukul.geometry.core.Json
import org.navgurukul.geometry.core.d
import org.navgurukul.geometry.core.fleet.Event
import org.navgurukul.geometry.core.l
import org.navgurukul.geometry.core.m
import org.navgurukul.geometry.core.n
import org.navgurukul.geometry.core.s
import kotlin.random.Random

/** A way of teaching waiting to be judged by what the learner can do later without help. */
data class Credit(val topic: String, val approach: String, val chance: Double, val x: List<Double>,
    /** What the app believed before the teaching: the yardstick for "better than without it". */
    val before: Double, val spread: Double, val day: Double, val soon: Int = 0)

/** Something the app has noticed about a learner, for them to read and, if it is not so, to take back. [about] names the belief behind it. */
data class Note(val about: String, val words: String)

/** Each [Trait] as something a person does. */
val WAYS = mapOf(Trait.HANDS to "moving things yourself", Trait.SEE to "seeing it as a picture", Trait.STORY to "using a real-life story", Trait.PREDICT to "guessing before you see", Trait.COMPARE to "comparing two ways",
    Trait.GUIDED to "following worked steps", Trait.DISCOVER to "finding the rule yourself", Trait.MAKE to "making your own", Trait.PLAY to "playing a game", Trait.EXPLAIN to "saying why")

/** The topics and how they rest on each other. */
class Course(val topics: List<TopicInfo>) {
    private val byId = topics.associateBy { it.id }
    operator fun get(id: String) = byId.getValue(id)
    fun has(id: String) = id in byId
    fun next(id: String) = topics.filter { id in it.prereqs }
    /** How many later topics rest on this one, directly or not. */
    val reach: Map<String, Int> = topics.associate { t ->
        val seen = HashSet<String>(); val todo = ArrayDeque(listOf(t.id))
        while (todo.isNotEmpty()) next(todo.removeFirst()).forEach { if (seen.add(it.id)) todo += it.id }
        t.id to seen.size
    }
}

/** Everything the app believes about one learner. Lives only on the phone; [json] is the saved file. */
data class Learner(
    val skills: Map<String, Skill> = emptyMap(), val bugs: Map<String, Double> = emptyMap(), val taste: Taste, val mood: Mood = Mood(),
    val sureness: Sureness = Sureness(), val world: World = World(), val credits: List<Credit> = emptyList(),
    /** Newest last: "topic|approach" for what was just taught. */
    val lately: List<String> = emptyList(), val met: Set<String> = emptySet(), val placed: Boolean = false, val params: Params = Params(),
    /** Which looks fool them, how deep they think about each topic, how good their eye is, and what turning costs them. */
    val sight: Sight = Sight.fresh(params), val depths: Map<String, Depth> = emptyMap(), val gauges: Map<Sense, Gauge> = emptyMap(), val turning: Turning = Turning.fresh(params),
    /** Logits that looks, depth and turning have been costing them of late, so the next difficulty allows for it. */
    val strain: Double = 0.0,
    /** Answers given since a topic was last new to them. */
    val since: Int = 0,
) {
    fun skill(id: String) = skills[id] ?: Skill()
    /** How sure the app is that a topic is at least this firm, measured against how hard the topic really is. */
    fun firm(id: String, now: Double, level: Double) = skill(id).sureAbove(now, level + (params.difficulty[id] ?: 0.0))
    fun gauge(s: Sense) = gauges[s] ?: Gauge.fresh(s, params)
    /** How deep they think about a topic. With little of its own evidence, a topic leans on what others show, its neighbours most. */
    fun depth(course: Course, id: String): Depth { val own = depths[id] ?: Depth(); if (depths.isEmpty()) return own
        val near = if (course.has(id)) course[id].prereqs + course.next(id).map { it.id } else emptyList()
        return own.leaning(depths.mapNotNull { (t, d) -> if (t == id) null else d to if (t in near) 1.0 else 0.3 }) }
    fun bug(topic: String, bug: String) = bugs["$topic.$bug"] ?: params.bugPrior("$topic.$bug")

    /** What a question asks besides knowing the topic: [cost] in logits, and how unsure the app is of that ([doubt], a variance). */
    internal class Extra(val look: Double, val turn: Double, val bite: Double, val doubt: Double) { val cost get() = look + turn + bite }
    internal fun extra(course: Course, e: Evidence): Extra { val need = e.stage?.let { params.need(e.topic, e.family, it) }; val d = if (need == null) null else depth(course, e.topic)
        return Extra(e.look?.let { sight.load(it, e.topic, params) } ?: 0.0, e.turned?.let(turning::load) ?: 0.0, d?.bite(need!!) ?: 0.0, (e.look?.let(sight::doubt) ?: 0.0) + (e.turned?.let(turning::doubt) ?: 0.0) + (d?.doubt(need!!) ?: 0.0)) }

    /** Chance of getting a problem right now, allowing for shaky ground underneath. [extra] is logits lost to how the figure looks, how deep the question goes and how far things are turned. */
    fun chance(course: Course, topic: String, family: String, d: Double, now: Double, guess: Double = 0.0, extra: Double = 0.0): Double {
        val own = skill(topic).chance(now, params.hard(topic, family, d) + extra, guess)
        if (skill(topic).tries >= 6 || !course.has(topic)) return own
        // With little of its own evidence, a topic leans on the topics it needs.
        val lean = course[topic].prereqs.fold(1.0) { a, p -> a * (1 - params.link(topic, p) * 0.5 * (1 - firm(p, now, READY))) }
        return guess + (own - guess) * lean
    }

    /** The difficulty that gives this learner the chance of success the moment calls for. */
    fun difficulty(course: Course, topic: String, now: Double, stretch: Double = 0.0): Double {
        val aim = (params.targetSuccess - stretch + when (mood.flow) { Flow.STUCK -> 0.10; Flow.BORED -> -0.13; Flow.STRETCHED -> 0.03; else -> 0.0 }).coerceIn(0.5, 0.93)
        var lo = 0.0; var hi = 1.0
        repeat(12) { val mid = (lo + hi) / 2; if (chance(course, topic, "", mid, now, extra = strain) > aim) lo = mid else hi = mid }
        return (lo + hi) / 2
    }

    /** Learns from one answer: ability, memory, wrong rules, mood, sureness, and whether earlier teaching worked. */
    fun after(seen: Evidence, course: Course, now: Double, log: (Event) -> Unit = {}): Learner {
        // When the phone's clock has been put back, what was learnt "tomorrow" was learnt now.
        if (skills.values.any { it.last > now } || credits.any { it.day > now }) return copy(skills = skills.mapValues { (_, s) -> if (s.last > now) s.copy(last = now) else s }, credits = credits.map { if (it.day > now) it.copy(day = now) else it }).after(seen, course, now, log)
        val e = seen.clean { difficulty(course, seen.topic, now) }
        // A wrong tap far quicker than this learner can read a problem says nothing about what they know.
        if (!e.correct && mood.rapid(e)) return copy(mood = mood.after(e))
        val more = extra(course, e); val plain = params.hard(e.topic, e.family, e.difficulty); val hard = plain + more.cost
        val before = skill(e.topic); val expected = chance(course, e.topic, e.family, e.difficulty, now, e.guess, more.cost)
        // Topic, look, depth and turning share the blame for each answer, each by how unsure the app still is about it.
        val next = HashMap(skills); next[e.topic] = before.after(e, hard, now, params.memory[e.topic] ?: 1.0, more.doubt)
        val ease = before.at(now) - hard; val unsure = before.spread + more.doubt
        fun rest(own: Double) = (unsure - own).coerceAtLeast(0.0)
        // Doing a later topic is practice for what it rests on; failing it is only weak news about them.
        if (course.has(e.topic)) for (p in course[e.topic].prereqs) skills[p]?.let { s ->
            val k = params.link(e.topic, p)
            next[p] = if (e.correct && e.hints == 0) s.copy(ability = (s.ability + 0.06 * k).coerceAtMost(5.0), last = if (s.recall(now) > 0.7) now else s.last)
                else if (!e.correct) s.copy(ability = s.ability - 0.04 * k * s.spread) else s
        }
        val newBugs = HashMap(bugs); var hit = ""
        for ((b, says) in e.bugAnswers) { val was = bug(e.topic, b); newBugs["${e.topic}.$b"] = Diagnose.update(was, e, b); if (!e.correct && says == e.given && hit.isEmpty()) hit = b }

        // An answer that a wrong rule explains says nothing about looks, depth or turning.
        val ruled = hit.isNotEmpty() && newBugs.getValue("${e.topic}.$hit") > 0.5
        val sees = if (ruled) sight else sight.after(e, ease + more.look, rest(e.look?.let(sight::doubt) ?: 0.0), params)
        val deep = if (ruled || e.stage == null || e.hints > 0) depths else { val need = params.need(e.topic, e.family, e.stage); val d = depth(course, e.topic)
            depths + (e.topic to (depths[e.topic] ?: Depth()).after(e, ease + more.bite, rest(d.doubt(need)), need)) }
        val turns = if (ruled || e.turned == null || e.hints > 0) turning else turning.after(e.turned, e.ms, e.correct, ease + more.turn, rest(turning.doubt(e.turned)), e.guess)

        var t = taste; val left = ArrayList<Credit>()
        for (c in credits) {
            val gap = now - c.day
            if (c.topic != e.topic || e.hints > 0) { if (gap < 21) left += c else log(Event.unjudged(this, c)); continue }
            val p0 = Skill(c.before, c.spread).chance(0.0, hard, e.guess); val gain = (if (e.correct) 1.0 else 0.0) - p0
            // A question they would surely have got (or missed) anyway says little about the teaching.
            val tells = 4 * p0 * (1 - p0); val x = DoubleArray(c.x.size) { c.x[it] * tells }
            // A later answer without help counts in full. Answers in the same sitting count a little: doing well
            // straight after teaching is weak proof of learning.
            if (gap >= Skill.GAP) { t = t.learn(x, gain, 1.0); log(Event.probe(this, c, gain, p0, gap, e)) }
            else if (c.soon < 3) { t = t.learn(x, gain, if (e.probe) 0.4 else 0.15); left += c.copy(soon = c.soon + 1) }
            else left += c
        }
        log(Event.attempt(this, course, e, expected, hit, now))
        if (e.turned != null && e.correct && e.hints == 0) log(Event.turned(this, e))
        return copy(skills = next, bugs = newBugs, taste = t, credits = left.takeLast(60), mood = mood.after(e), sureness = sureness.after(e), sight = sees, depths = deep, turning = turns, strain = strain + 0.12 * (more.cost - strain), since = since + 1)
    }

    /** Learns from one estimate by eye. */
    fun estimated(topic: String, s: Sense, said: Double, truth: Double, log: (Event) -> Unit = {}): Learner { if (!said.isFinite() || !truth.isFinite()) return this; val g = gauge(s); log(Event.eye(this, topic, g, said, truth)); return copy(gauges = gauges + (s to g.after(said, truth))) }

    /** True things worth telling them about how they see and learn, in plain words. Empty until their own answers have shown it. */
    fun notes(): List<Note> = listOfNotNull(sight.worst()?.let { Note("look.$it", sight.note()!!) }, turning.note()?.let { Note("turn", it) }) + Sense.entries.mapNotNull { s -> gauge(s).note()?.let { Note("eye.${s.name}", it) } } +
        helped().map { Note("way.${it.name}", "What you learn by '${WAYS.getValue(it)}' seems to stay with you for days.") }

    /** Ways of learning whose good shows in this learner's own answers a day or more later, surest first, two at most. What other people's logs suggest does not count. */
    private fun helped(): List<Trait> { if (skills.values.sumOf { it.kept } < 6) return emptyList()
        val new = Taste.fresh(params); val usual = new.mean(); val mine = taste.mean(); val l = Taste.chol(taste.precision)
        return Trait.entries.map { t -> val i = 1 + t.ordinal; val sd = Math.sqrt(Taste.solve(l, DoubleArray(Taste.SIZE) { if (it == i) 1.0 else 0.0 })[i])
            Triple(t, phi(mine[i] / sd), mine[i] - usual[i]) }.filter { (_, sure, moved) -> sure > 0.7 && moved > 0.03 }.sortedByDescending { it.second }.take(2).map { it.first } }

    /** "That's not me": the belief behind a note goes down until the note no longer holds, and the app is less sure, so only fresh answers can bring it back. */
    fun notMe(n: Note): Learner { val (kind, what) = n.about.split('.', limit = 2).let { it[0] to it.getOrElse(1) { "" } }
        return when (kind) {
            "look" -> { var s = sight.taught(what); repeat(12) { if (s.worst() == what) s = s.taught(what) }; copy(sight = s) }
            "turn" -> copy(turning = turning.copy(rate = minOf(turning.rate, 2.5), slip = minOf(turning.slip, 0.4), seen = 0))
            "eye" -> Sense.entries.find { it.name == what }?.let { s -> copy(gauges = gauges + (s to gauge(s).doubted())) } ?: this
            "way" -> Trait.entries.find { it.name == what }?.let { t -> val x = DoubleArray(Taste.SIZE) { if (it == 1 + t.ordinal) 1.0 else 0.0 }; var b = taste; repeat(12) { if (t in copy(taste = b).helped()) b = b.learn(x, -0.05, 4.0) }; copy(taste = b) } ?: this
            else -> this
        } }

    fun json(): String = Json.write(mapOf("v" to 1,
        "skills" to skills.mapValues { (_, s) -> listOf(s.ability, s.spread, s.days, if (s.last.isNaN()) null else s.last, s.tries, s.right, s.kept) },
        "bugs" to bugs, "A" to taste.precision.map { it.asList() }, "b" to taste.pull,
        "mood" to mood.belief, "pace" to if (mood.pace.isNaN()) null else mood.pace, "sway" to mood.sway,
        "sure" to listOf(sureness.said, sureness.was, sureness.count),
        "world" to mapOf("w" to world.weights.mapKeys { it.key.name }, "loves" to world.loves, "goal" to world.goal, "money" to world.money),
        "credits" to credits.map { mapOf("t" to it.topic, "a" to it.approach, "p" to it.chance, "x" to it.x, "e" to it.before, "v" to it.spread, "d" to it.day, "s" to it.soon) },
        "lately" to lately, "met" to met, "placed" to placed,
        "sight" to sight.json(), "depth" to depths.mapValues { it.value.numbers() },
        "eye" to gauges.entries.associate { it.key.name to it.value.numbers() }, "turn" to turning.numbers(), "strain" to strain, "since" to since))

    companion object {
        /** Ability at which a topic is firm enough to build on. */
        const val READY = -0.4
        const val SOLID = 0.9
        fun fresh(p: Params = Params()) = Learner(taste = Taste.fresh(p), params = p)

        /** Reads a saved learner. A damaged or missing part starts fresh and costs only that part. Null means it is no save at all; the caller keeps the older copy. */
        fun read(json: String, p: Params = Params()): Learner? = try {
            val o = Json.obj(json); require(o["skills"] is Map<*, *>); val w = o.m("world"); val new = fresh(p)
            /** Exactly [n] real numbers, or null. */
            fun nums(v: Any?, n: Int) = (v as? List<*>)?.map { (it as? Number)?.toDouble() ?: Double.NaN }?.takeIf { it.size == n && it.all { x -> x.isFinite() } }
            fun <T> part(or: T, f: () -> T?): T = try { f() } catch (_: RuntimeException) { null } ?: or
            val a = o.l("A").map { nums(it, Taste.SIZE)?.toDoubleArray() }; val b = nums(o["b"], Taste.SIZE)?.toDoubleArray()
            Learner(
                o.m("skills").mapNotNull { (k, v) -> val s = (v as? List<*>)?.map { (it as? Number)?.toDouble() }; if (s == null || s.size < 7 || s.withIndex().any { (i, x) -> x == null && i != 3 }) null else k to Skill(s[0]!!, s[1]!!, s[2]!!, s[3] ?: Double.NaN, s[4]!!.toInt(), s[5]!!.toInt(), s[6]!!.toInt()) }.toMap(),
                o.m("bugs").mapNotNull { (k, v) -> (v as? Number)?.let { k to it.toDouble().coerceIn(0.0, 1.0) } }.toMap(), part(new.taste) { if (b != null && a.size == Taste.SIZE && null !in a) Taste(a.map { it!! }.toTypedArray(), b) else null },
                part(new.mood) { nums(o["mood"], new.mood.belief.size)?.let { Mood(it, (o["pace"] as? Number)?.toDouble() ?: Double.NaN, o.d("sway", 0.5)) } },
                nums(o["sure"], 3)?.let { Sureness(it[0], it[1], it[2].toInt()) } ?: new.sureness,
                World(w.m("w").mapNotNull { (k, v) -> Life.entries.find { it.name == k }?.let { l -> (v as? Number)?.let { l to it.toDouble() } } }.toMap(), w.s("loves"), w.s("goal"), w.s("money")),
                @Suppress("UNCHECKED_CAST") o.l("credits").mapNotNull { (it as? Map<String, Any?>)?.let { c -> nums(c["x"], Taste.SIZE)?.let { x -> Credit(c.s("t"), c.s("a"), c.d("p"), x, c.d("e"), c.d("v", 1.0), c.d("d"), c.n("s")) } } },
                o.l("lately").filterIsInstance<String>().filter { it.count { c -> c == '|' } == 1 }, o.l("met").filterIsInstance<String>().toSet(), o["placed"] == true, p,
                // Saves from before these beliefs existed simply start them fresh.
                part(new.sight) { Sight.read(o.m("sight")) },
                o.m("depth").mapNotNull { (k, v) -> nums(v, 9)?.let { k to Depth.of(it) } }.toMap(),
                o.m("eye").mapNotNull { (k, v) -> val s = Sense.entries.find { it.name == k }; val g = nums(v, 8) ?: nums(v, 5); if (s == null || g == null) null else Gauge.of(s, g)?.let { s to it } }.toMap(),
                nums(o["turn"], 9)?.let(Turning::of) ?: new.turning, o.d("strain"), o.n("since").coerceAtLeast(0))
        } catch (_: RuntimeException) { null }
    }
}

/**
 * Finds a starting point in a handful of questions instead of a long test. Knowing a later topic is strong news about
 * the ones under it, and not knowing an early one is strong news about the ones above.
 */
class Placement(private val course: Course, val known: Map<String, Double>, val asked: List<String> = emptyList()) {
    /** The topic whose answer would settle the most, or null when enough is known. */
    fun next(): String? {
        if (asked.size >= MOST) return null
        val best = course.topics.filter { it.id !in asked }.maxByOrNull { worth(it.id) } ?: return null
        return best.id.takeIf { asked.size < 3 || worth(it) > 1.1 }
    }
    private fun worth(id: String): Double { val p = known.getValue(id); return -(p * Math.log(p) + (1 - p) * Math.log(1 - p)) * (1 + 0.25 * (under(id).size + over(id).size).coerceAtMost(14)) }
    private fun under(id: String): Set<String> { val out = LinkedHashSet<String>(); fun go(x: String) { course[x].prereqs.forEach { if (out.add(it)) go(it) } }; go(id); return out }
    private fun over(id: String): Set<String> { val out = LinkedHashSet<String>(); fun go(x: String) { course.next(x).forEach { if (out.add(it.id)) go(it.id) } }; go(id); return out }

    fun after(id: String, correct: Boolean, guess: Double = 0.1): Placement {
        val p = known.getValue(id); val slip = 0.1
        val a = if (correct) p * (1 - slip) else p * slip; val b = if (correct) (1 - p) * guess else (1 - p) * (1 - guess)
        val post = (a / (a + b)).coerceIn(0.02, 0.98)
        val m = HashMap(known); m[id] = post
        if (correct) under(id).forEach { m[it] = maxOf(m.getValue(it), (m.getValue(it) + 0.8 * post * (1 - m.getValue(it)))).coerceAtMost(0.98) }
        else over(id).forEach { m[it] = (m.getValue(it) * (0.25 + 0.75 * post)).coerceAtLeast(0.02) }
        return Placement(course, m, asked + id)
    }
    fun into(l: Learner, now: Double) = l.copy(placed = true, skills = l.skills + known.filterKeys { l.skill(it).tries == 0 }.mapValues { (id, p) ->
        Skill(ability = -2.0 + 3.2 * p, spread = if (id in asked) 0.7 else 1.1, days = if (p > 0.7) 6.0 else 0.0, last = if (p > 0.7) now else Double.NaN) })

    companion object {
        const val MOST = 7
        /** [start] is 0 for someone new to geometry, 1 for someone who says they know a lot. */
        fun begin(course: Course, start: Double) = Placement(course, course.topics.mapIndexed { i, t -> t.id to (0.35 + 0.55 * start - 0.55 * i / course.topics.size + 0.25 * (1 - i.toDouble() / course.topics.size)).coerceIn(0.03, 0.95) }.toMap())
    }
}
