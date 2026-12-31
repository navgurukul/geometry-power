package org.navgurukul.geometry.core.fleet

import org.navgurukul.geometry.core.learn.Depth
import org.navgurukul.geometry.core.learn.Learner
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Params
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.core.learn.Sight
import org.navgurukul.geometry.core.learn.Skill
import org.navgurukul.geometry.core.learn.Taste
import org.navgurukul.geometry.core.learn.Turning
import org.navgurukul.geometry.core.learn.sigmoid
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Turns many learners' anonymous logs into better starting numbers for every phone. Runs on a laptop or a server, never
 * on a learner's phone. Small samples barely move a number (each estimate is pulled back to its present value), every
 * change is capped, and nothing is published unless it predicts answers it has not seen better than today's numbers.
 *
 * Every part is judged on all answers: people are dealt into [FOLDS] groups, the part is worked out without one group and tried on that group, for each group in turn.
 * The numbers handed out are then worked out from everybody. As the five tries share most of their people, the error of a gain is a little larger than it says; the bars allow for that.
 */
object Trainer {
    data class Report(val params: Params?, val events: Int, val before: Double, val after: Double, val notes: List<String>)

    const val ENOUGH = 500
    private const val STEP = 0.5
    /** Nothing seen fewer times than this is used at all, and no gain is believed from fewer people. */
    private const val CROWD = 20
    private const val FOLDS = 5

    /**
     * [who] tells which lines came from one phone (`who[i]` for `events[i]`, such as the number of the file it was in): the log itself holds no id. Answers of one person hang together,
     * so a person is never on both sides of a test, and a gain counts as sure by how much it differs from person to person. Without [who] every line counts as a person of its own,
     * and gains look surer than they are.
     */
    fun train(now: Params, events: List<Event>, who: List<Int> = events.indices.toList()): Report {
        val tries = events.filter { it.kind == "try" }
        if (tries.size < ENOUGH) return Report(null, events.size, 0.0, 0.0, listOf("Only ${tries.size} answers; needs $ENOUGH."))
        val notes = ArrayList<String>(); val seat = HashMap<Int, Int>(); val from = java.util.IdentityHashMap<Event, Int>(events.size * 2); events.forEachIndexed { i, e -> from[e] = seat.getOrPut(who[i]) { seat.size } }
        fun person(e: Event) = from.getValue(e)
        /** All but the people of group [k], or everybody when [k] is [FOLDS]. */
        fun but(es: List<Event>, k: Int) = if (k == FOLDS) es else es.filter { person(it) % FOLDS != k }
        fun only(es: List<Event>, k: Int) = es.filter { person(it) % FOLDS == k }
        /** Something worked out without each group in turn, and last from everybody. */
        fun <T> each(work: (Int) -> T): List<T> = (0..FOLDS).toList().parallelStream().map(work).toList()
        val old = Tuned(now, now.difficulty, now.memory)

        fun basics(fit: List<Event>): Tuned {
            // 1. How long things are remembered, from answers after a gap.
            val memory = HashMap(now.memory)
            fit.filter { it.v("gap") >= 1 && it.v("S") > 0 && it.v("h") == 0.0 }.groupBy { it.topic }.filter { it.value.size >= CROWD }.forEach { (t, es) ->
                val was = now.memory[t] ?: 1.0
                val best = (0..24).map { 0.4 * (2.5 / 0.4).pow(it / 24.0) }.minBy { m -> es.sumOf { loss(it, now, 0.0, m / was) } + 8 * ln(m / was).pow(2) }
                memory[t] = best.coerceIn(was / 1.5, was * 1.5).coerceIn(0.4, 2.5)
            }
            // 2. How hard each topic and problem family really is: shrunken logistic fit, topic first and then family.
            val hard = HashMap(now.difficulty)
            // While the app is still unsure of a learner, a surprise says more about the topic; later it says more about the learner.
            fun shift(es: List<Event>, prior: Double, at: (Event) -> Double): Double { var b = 0.0; val asked = es.map { Asked(it, now, mem(it, now, memory)) }
                repeat(12) { var g = -b * prior; var h = prior; for ((i, e) in es.withIndex()) { val p = asked[i].chance(at(e) + b); val k = (p - e.v("g")).coerceAtLeast(0.0) / (1 - e.v("g")).coerceAtLeast(0.05); var w = (k * (1 - k) * (1 - e.v("g"))); val s = w / (p * (1 - p)).coerceAtLeast(1e-3); w *= (e.v("v") / 1.4).pow(2); g += -(e.v("ok") - p) * s * (e.v("v") / 1.4).pow(2); h += w * s }; b += g / h }
                return b.coerceIn(-STEP, STEP) }
            val clean = fit.filter { it.v("h") == 0.0 }
            val topicShift = clean.groupBy { it.topic }.filter { it.value.size >= CROWD }.mapValues { (_, es) -> shift(es, 12.0) { 0.0 } }
            topicShift.forEach { (t, b) -> hard[t] = ((hard[t] ?: 0.0) + b).coerceIn(-2.0, 2.0) }
            clean.groupBy { it.topic + "." + it.t["fam"] }.filter { it.value.size >= CROWD }.forEach { (k, es) -> hard[k] = ((hard[k] ?: 0.0) + shift(es, 20.0) { topicShift[it.topic] ?: 0.0 }).coerceIn(-2.0, 2.0) }

            // Only differences between topics (and between families in a topic) can be told apart from learners' ability. A
            // shift shared by all would just change everyone's pace, so it is taken out.
            fun centre(keys: List<String>) { if (keys.isNotEmpty()) { val m = keys.sumOf { hard.getValue(it) } / keys.size; keys.forEach { hard[it] = (hard.getValue(it) - m).coerceIn(-2.0, 2.0) } } }
            centre(hard.keys.filter { '.' !in it }); hard.keys.filter { '.' in it }.groupBy { it.substringBefore('.') }.values.forEach { centre(it) }
            return Tuned(now, hard, memory) }

        // 3. How common each wrong rule is: of the times it could have shown, how often it did.
        val bugs = HashMap(now.bugs); val could = HashMap<String, Int>(); val did = HashMap<String, Int>()
        for (e in tries) { e.t["could"]?.split(' ')?.forEach { could.merge("${e.topic}.$it", 1, Int::plus) }; e.t["bug"]?.let { did.merge("${e.topic}.$it", 1, Int::plus) } }
        could.filter { it.value >= CROWD }.forEach { (b, n) -> val was = now.bugPrior(b); bugs[b] = (((did[b] ?: 0) + was * 40) / (n + 40.0)).coerceIn(0.02, 0.6) }

        // 4. Which ways of teaching work in which topic, from later unaided answers. Dividing by the chance of the choice
        //    undoes the app's own habit of showing favourites.
        val approach = HashMap(now.approach)
        val lost = events.filter { it.kind == "unjudged" }.groupingBy { it.topic to it.t["way"] }.eachCount()
        fun lostIn(t: String) = lost.entries.sumOf { if (it.key.first == t) it.value else 0 }
        events.filter { it.kind == "worked" }.groupBy { it.topic }.forEach { (topic, all) ->
            // How far answers moved per unit of what each question could show, so easy and hard questions count fairly.
            fun tells(e: Event) = (4 * e.v("p0") * (1 - e.v("p0"))).coerceAtLeast(0.05)
            fun effect(es: List<Event>, w: (Event) -> Double) = es.sumOf { w(it) * tells(it) * it.v("gain") } / es.sumOf { w(it) * tells(it) * tells(it) }
            val mean = effect(all) { 1.0 }
            all.groupBy { it.t["way"] }.filter { it.value.size >= CROWD }.forEach { (way, es) ->
                val ws = es.map { tells(it).pow(2) / it.v("chance").coerceAtLeast(0.1) }; val m = effect(es) { 1 / it.v("chance").coerceAtLeast(0.1) }
                val eff = ws.sum().pow(2) / ws.sumOf { it * it }
                // Compare how often its later check never came with the usual rate for the topic: people leaving is a result too.
                val gone = lost[topic to way] ?: 0; val usual = lostIn(topic).toDouble() / (all.size + lostIn(topic))
                val drop = (gone.toDouble() / (es.size + gone) - usual) * 0.5
                val k = "$topic|$way"; val was = now.approach[k] ?: 0.0
                approach[k] = (was + (((m - mean - drop) * eff + was * 25) / (eff + 25) - was).coerceIn(-0.15, 0.15)).coerceIn(-0.4, 0.4)
            }
        }
        // 5. How much each prerequisite matters: the drop in success when it is shaky.
        val links = HashMap(now.links)
        tries.filter { it.t["pre"] != null }.groupBy { it.topic + "<" + it.t["pre"] }.forEach { (k, es) ->
            val (weak, firm) = es.partition { it.v("under") < Learner.READY }
            if (weak.size >= CROWD && firm.size >= CROWD) { val gap = firm.sumOf { it.v("ok") - own(it, now) } / firm.size - weak.sumOf { it.v("ok") - own(it, now) } / weak.size
                val n = minOf(weak.size, firm.size); val was = links[k] ?: 0.7; links[k] = ((was * 60 + (0.35 + gap * 2).coerceIn(0.1, 1.0) * n) / (n + 60)).coerceIn(0.1, 1.0) }
        }

        // Each part is judged by itself on people it has not seen, on top of the parts already accepted, so noise in one cannot ride along with a gain in another.
        val clean = tries.filter { it.v("h") == 0.0 }; val topics = clean.map { it.topic }.toSet(); var best = List(FOLDS + 1) { old }
        // [free] lets both sides move all answers up or down together first. People learn faster than the app dares believe, so answers run a little
        // better than expected everywhere; that must not be read as "looks cost nothing".
        fun asked(t: Tuned): (Event) -> (Double) -> Double = { e -> val a = Asked(e, t.p, t.mem(e, now)); val by = t.shift(e, now); { x -> a.chance(by + x) } }
        fun level(t: Tuned, es: List<Event>) = fit(es, 1.0, { DoubleArray(0) }, { 1.0 }, all = true, chance = asked(t))[0]
        fun lossIn(t: Tuned, e: Event, c: Double = 0.0) = loss(e, t.p, t.shift(e, now) + c, t.mem(e, now))
        /** [make] works the part out from some people's answers, on top of what was accepted from those same people. */
        fun better(name: String, es: List<Event>, sure: Double, free: Boolean = false, make: (List<Event>, Tuned) -> Tuned): Boolean { if (es.size < CROWD) return false; val gains = arrayOfNulls<List<Pair<Int, Double>>>(FOLDS); val sums = DoubleArray(FOLDS)
            val next = each { k -> val mine = but(es, k); val was = best[k]; val t = if (mine.size < CROWD) was else make(mine, was); val a = if (free && t !== was) level(was, mine) else 0.0; val b = if (free && t !== was) level(t, mine) else 0.0
                // What a look or a missing stage costs was hidden in how hard topics seemed. Give it its own number and it must come out of there, or it counts twice.
                val full = if (!free || t === was) t else t.copy(hard = t.hard + topics.associateWith { ((t.hard[it] ?: 0.0) + (b - a).coerceIn(-STEP, STEP)).coerceIn(-2.0, 2.0) })
                if (k < FOLDS) { gains[k] = only(es, k).map { person(it) to lossIn(was, it, a) - lossIn(t, it, b) }; sums[k] = only(tries, k).sumOf { lossIn(was, it) - lossIn(full, it) } }; full }
            // Whatever a part gains by itself, all answers together must not come out worse.
            val gain = gains.flatMap { it!! }; val won = clear(gain, sure) && sums.sum() >= 0; if (won) best = next; notes += "$name: ${said(gain)}, ${if (won) "kept" else "no clear gain"}."; return won }
        val main = better("Difficulty and memory", tries, 2.0) { es, _ -> basics(es) }

        // 6. Which looks fool people: for everyone, then how much more in one topic. Early answers count most, because later
        //    the phone has learned the person and little is left to see.
        fun seen(e: Event) = Look.NAMES.map { e.v(it) }.toDoubleArray()
        // Answers that a wrong rule explains say nothing about looks, depth or turning.
        val open = clean.filter { "bug" !in it.t }; val drawn = open.filter { it.v("lc") != 0.0 }; val start = Sight.fresh(now).mean
        fun fitLooks(es: List<Event>, t: Tuned, prior: Double) = fit(es, prior, { seen(it) }, { e -> (e.v("ld") / (0.6 * seen(e).sumOf { it * it }).coerceAtLeast(0.02)).coerceIn(0.0, 1.0) }, chance = asked(t))
        if (drawn.size >= CROWD * 6 && better("Looks", drawn, 2.5, free = true) { es, t -> val all = fitLooks(es, t, 20.0); t.copy(p = t.p.copy(looks = t.p.looks + Look.NAMES.indices.associate { Look.NAMES[it] to (start[it] + all[it].coerceIn(-STEP, STEP)).coerceIn(-0.5, 3.0) })) })
            better("Looks in each topic", drawn, 2.5, free = true) { some, t ->
                val here = some.groupBy { it.topic }.filter { it.value.size >= CROWD * 5 }.flatMap { (topic, es) -> val d = fitLooks(es, t, 30.0); Look.NAMES.indices.filter { i -> es.count { it.v(Look.NAMES[i]) > 0 } >= CROWD }.map { "$topic.${Look.NAMES[it]}" to ((now.looks["$topic.${Look.NAMES[it]}"] ?: 0.0) + d[it].coerceIn(-STEP, STEP)).coerceIn(-1.0, 2.0) } }
                if (here.isEmpty()) t else t.copy(p = t.p.copy(looks = t.p.looks + here)) }
        // 7. The depth each problem family really needs, at most one stage from what its author said. A family can also be plain hard:
        //    then deep thinkers find it hard too, and that goes into its difficulty instead.
        better("Depth of families", open.filter { it.v("need") > 0 }, 2.5, free = true) { some, t -> val stage = HashMap(t.p.stage); val harder = HashMap(t.hard)
            some.groupBy { it.topic }.forEach { (_, es) -> val fams = es.groupBy { it.topic + "." + it.t["fam"] }.filter { it.value.size >= CROWD * 2 }.keys.toList(); if (fams.isEmpty()) return@forEach
                val (d, se) = fitted(es, 15.0, { e -> val k = now.need(e.topic, e.t["fam"] ?: "", e.v("need").toInt()); val z = depths(e); val at = fams.indexOf(e.topic + "." + e.t["fam"])
                    // What one more stage of depth would cost this learner: those already deep enough lose nothing.
                    DoubleArray(fams.size * 2) { i -> if (i == at) Depth.BITE * z.indices.sumOf { s -> z[s] * (k + 0.5 - (s + 1)).coerceIn(0.0, 1.0) } else if (i == at + fams.size && at >= 0) 1.0 else 0.0 } }, { 1.0 }, asked(t))
                fams.forEachIndexed { i, f -> if (abs(d[i]) < 1.5 * se[i]) return@forEachIndexed   // leave alone what isn't clear, or its noise drowns the families that are
                    val e = es.first { it.topic + "." + it.t["fam"] == f }; stage[f] = (now.need(e.topic, e.t["fam"] ?: "", e.v("need").toInt()) + d[i].coerceIn(-1.0, 1.0)).coerceIn(1.0, 4.0); harder[f] = ((harder[f] ?: 0.0) + d[i + fams.size].coerceIn(-STEP, STEP)).coerceIn(-2.0, 2.0) } }
            if (stage == t.p.stage) t else t.copy(p = t.p.copy(stage = stage), hard = harder) }
        // 8. What turning costs, in mistakes and in time.
        val turned = open.filter { it.v("deg") > 0 }; val slip = now.turning["slip"] ?: Turning().slip
        if (turned.size >= CROWD * 4) better("Mistakes from turning", turned, 2.5, free = true) { es, t -> val d = fit(es, 20.0, { doubleArrayOf(it.v("deg") / 100) }, { e -> (e.v("td") / (0.2 * (e.v("deg") / 100).pow(2))).coerceIn(0.0, 1.0) }, chance = asked(t))[0]
            t.copy(p = t.p.copy(turning = t.p.turning + ("slip" to (slip + d.coerceIn(-0.3, 0.3)).coerceIn(0.0, 2.0)))) }
        var p = best.last().p
        /** The same test for numbers that do not touch the chance of a right answer: [make] works them out, [off] says how badly they fit one line. Null when they gain nothing sure. */
        fun <T> tried(name: String, es: List<Event>, was: T, make: (List<Event>) -> T, off: (Event, T) -> Double): T? { val ways = each { make(but(es, it)) }
            val gain = (0 until FOLDS).flatMap { k -> only(es, k).map { person(it) to off(it, was) - off(it, ways[k]) } }; val won = clear(gain, 2.5); notes += "$name: ${if (won) "kept" else "no clear gain"}."; return ways.last().takeIf { won } }
        // The first answers of many people say how a new person starts out; nobody gives more than a few of them.
        val spun = events.filter { it.kind == "turn" && it.v("n") < 8 }
        if (spun.size >= CROWD * 4) { val was = Turning.fresh(now); fun say(e: Event, b: Double, r: Double) = b + r * e.v("deg") / 100
            fun w(e: Event) = 1 / (0.35 * say(e, was.base, was.rate)).pow(2)
            tried("Time to turn", spun, was.base to was.rate, { es -> var b = was.base; var r = was.rate
                repeat(3) { val x = Array(2) { DoubleArray(2) }; val y = DoubleArray(2); x[0][0] = 40 * 0.1; x[1][1] = 40 * 0.2; y[0] = x[0][0] * was.base; y[1] = x[1][1] * was.rate
                    for (e in es) { val f = doubleArrayOf(1.0, e.v("deg") / 100); val s = say(e, b, r); val t = s + (e.v("sec") - s).coerceIn(-0.9 * s, 0.9 * s); for (i in 0..1) { y[i] += w(e) * f[i] * t; for (j in 0..1) x[i][j] += w(e) * f[i] * f[j] } }
                    val v = Taste.solve(Taste.chol(x), y); b = v[0].coerceIn(was.base / 1.5, was.base * 1.5); r = v[1].coerceIn(was.rate / 1.5, was.rate * 1.5) }
                b to r }) { e, (b, r) -> w(e) * minOf(abs(e.v("sec") - say(e, b, r)), 2 * say(e, was.base, was.rate)).pow(2) }?.let { (b, r) -> p = p.copy(turning = p.turning + mapOf("base" to b, "rate" to r)) } }
        // 9. The usual eye: how a new person's guesses lean, and how far a settled person's guesses spread.
        for (s in Sense.entries) { val es = events.filter { it.kind == "eye" && it.t["sense"] == s.name }; val new = es.filter { it.v("n") < 3 }; val was = now.eye[s.name] ?: 0.0
            if (new.size >= CROWD * 3) tried("Eye for ${s.word}", new, was, { some -> (was + some.sumOf { (it.v("miss") - was).coerceIn(-0.6, 0.6) } / (some.size + 30)).coerceIn(-0.4, 0.4) }) { e, b -> (e.v("miss") - b).coerceIn(-0.6, 0.6).pow(2) }?.let { p = p.copy(eye = p.eye + (s.name to it)) }
            val settled = es.filter { it.v("n") >= 8 }; val wide = now.eye["${s.name}.spread"] ?: s.start
            if (settled.size >= CROWD * 7) { fun off(e: Event) = (e.v("miss") - e.v("b")).coerceIn(-3 * wide, 3 * wide)
                tried("Spread of ${s.word}", settled, wide, { some -> sqrt((some.sumOf { off(it).pow(2) } + 60 * wide * wide) / (some.size + 60)).coerceIn(0.03, 0.8) }) { e, v -> ln(v) + off(e).pow(2) / (2 * v * v) }?.let { p = p.copy(eye = p.eye + ("${s.name}.spread" to it)) } } }

        val before = tries.sumOf { lossIn(old, it) } / tries.size; val after = tries.sumOf { lossIn(best[person(it) % FOLDS], it) } / tries.size
        notes += "${tries.size} answers of ${seat.size} ${if (who.size == seat.size) "lines" else "people"}, each foretold without its own group: surprise %.4f → %.4f".format(before, after)
        val done = best.last(); if ((done === old && p == now) || after > before) return Report(null, events.size, before, after, notes + "No clear gain. Keep today's numbers.")
        // Wrong rules, ways of teaching and links have no held-out test of their own: they go out only with a main part that passed.
        val next = p.copy(version = now.version + 1, difficulty = done.hard.mapValues { it.value + 0.0 }, memory = done.memory, bugs = if (main) bugs else now.bugs, approach = if (main) approach else now.approach, links = if (main) links else now.links)
        return Report(next, events.size, before, after, notes + "Better by more than chance. Safe to publish.")
    }

    /** Candidate numbers. [p] holds looks, depth and turning; [hard] and [memory] are kept apart because the logs show them as shifts from today's. */
    private data class Tuned(val p: Params, val hard: Map<String, Double>, val memory: Map<String, Double>) {
        fun shift(e: Event, now: Params): Double { val fam = e.topic + "." + e.t["fam"]
            fun moved(k: String, start: Double = 0.0) = (p.looks[k] ?: start) - (now.looks[k] ?: start)
            val look = if (e.v("lc") == 0.0) 0.0 else Look.NAMES.indices.sumOf { val n = Look.NAMES[it]; val x = e.v(n); if (x == 0.0) 0.0 else x * (moved(n, START[it]) + moved("${e.topic}.$n")) }
            val turn = if (e.v("deg") == 0.0) 0.0 else e.v("deg") / 100 * ((p.turning["slip"] ?: SLIP) - (now.turning["slip"] ?: SLIP))
            // The logged cost already holds today's start, which the phone keeps in proportion to how unsure it still is.
            val young = if (look == 0.0) 0.0 else (e.v("ld") / (0.6 * Look.NAMES.sumOf { e.v(it).pow(2) }).coerceAtLeast(0.02)).coerceIn(0.0, 1.0)
            return (hard[e.topic] ?: 0.0) - (now.difficulty[e.topic] ?: 0.0) + (hard[fam] ?: 0.0) - (now.difficulty[fam] ?: 0.0) + look * young + turn }
        fun mem(e: Event, now: Params) = (memory[e.topic] ?: 1.0) / (now.memory[e.topic] ?: 1.0)
    }
    private val START = Sight.fresh().mean
    private val SLIP = Turning().slip

    /** Whether gains, each with the person it came from, are above 0 by more than [sure] standard errors. */
    private fun clear(gain: List<Pair<Int, Double>>, sure: Double) = gain.distinctBy { it.first }.size >= CROWD && mean(gain) > sure * error(gain)
    private fun mean(gain: List<Pair<Int, Double>>) = gain.sumOf { it.second } / gain.size
    /** Standard error of the mean gain when only people, not their answers, are independent. */
    private fun error(gain: List<Pair<Int, Double>>): Double { val m = mean(gain); return sqrt(gain.groupBy { it.first }.values.sumOf { g -> g.sumOf { it.second - m }.pow(2) }) / gain.size }
    private fun said(gain: List<Pair<Int, Double>>) = "gain %.5f ± %.5f".format(mean(gain), error(gain))

    /** Shifts, one for each number in [x], that best explain [es]: a logistic fit pulled back towards no shift by [prior]. One shift shared by all is fitted beside them, and handed back last when [all] is asked for. */
    private fun fit(es: List<Event>, prior: Double, x: (Event) -> DoubleArray, weight: (Event) -> Double, all: Boolean = false, chance: (Event) -> (Double) -> Double) = fitted(es, prior, x, weight, chance).first.let { if (all) it else it.copyOf(it.size - 1) }
    /** The same with a standard error for each. */
    private fun fitted(es: List<Event>, prior: Double, x: (Event) -> DoubleArray, weight: (Event) -> Double, chance: (Event) -> (Double) -> Double): Pair<DoubleArray, DoubleArray> {
        val rows = es.map { e -> val w = weight(e); e to x(e).let { v -> DoubleArray(v.size + 1) { i -> if (i < v.size) v[i] * w else 1.0 } } }; val n = rows[0].second.size; val b = DoubleArray(n); val se = DoubleArray(n); val asked = es.map(chance)
        repeat(5) { val g = DoubleArray(n) { -(if (it < n - 1) prior else 1.0) * b[it] }; val h = Array(n) { i -> DoubleArray(n) { if (it != i) 0.0 else if (i < n - 1) prior else 1.0 } }
            for ((i, row) in rows.withIndex()) { val (e, v) = row; val know = asked[i]; val at = Taste.dot(v, b); val p = know(at); val slope = (know(at - 0.05) - know(at + 0.05)) / 0.1; if (slope < 1e-4) continue
                val push = -(e.v("ok") - p) * slope / (p * (1 - p)); val info = slope * slope / (p * (1 - p))
                for (i in 0 until n) if (v[i] != 0.0) { g[i] += push * v[i]; for (j in 0 until n) h[i][j] += info * v[i] * v[j] } }
            val c = Taste.chol(h); val d = Taste.solve(c, g); for (i in 0 until n) { b[i] += d[i]; if (it == 4) se[i] = sqrt(Taste.solve(c, DoubleArray(n) { j -> if (j == i) 1.0 else 0.0 })[i]) } }
        return b to se
    }
    private fun depths(e: Event) = listOf(e.v("z1"), e.v("z2"), e.v("z3")).let { it + (1 - it.sum()).coerceAtLeast(0.0) }

    private fun mem(e: Event, now: Params, m: Map<String, Double>) = (m[e.topic] ?: 1.0) / (now.memory[e.topic] ?: 1.0)
    private fun own(e: Event, p: Params) = chance(e, p, 0.0, 1.0)
    /** All that one line says about the chance of a right answer, worked out once, so that many shifts of its difficulty can be tried fast. */
    private class Asked(e: Event, p: Params, memory: Double) { private val g = e.v("g"); private val soft: Double; private val ease: Double
        /** What each depth of thinking costs here, and how likely it is; empty when depth does not matter. */
        private val bites: DoubleArray; private val z: DoubleArray
        init { val s = Skill(e.v("a"), e.v("v").coerceAtLeast(0.1), e.v("S") * memory, if (e.v("S") > 0) 0.0 else Double.NaN); ease = s.at(e.v("gap")) - p.hard(e.topic, e.t["fam"] ?: "", e.v("d")) - e.v("lc") - e.v("tc")
            soft = sqrt(1 + Math.PI * (s.spread + e.v("ld") + e.v("td")) / 8); val need = if (e.v("need") > 0) p.need(e.topic, e.t["fam"] ?: "", e.v("need").toInt()) else 0.0
            if (need <= 1.0) { bites = DoubleArray(0); z = bites } else { val d = depths(e); bites = DoubleArray(d.size) { Depth.BITE * (need - it - 1).coerceAtLeast(0.0) }; z = DoubleArray(d.size) { d[it] / d.sum() } } }
        fun chance(shift: Double): Double { var k = 0.0; if (z.isEmpty()) k = sigmoid((ease - shift) / soft) else for (i in z.indices) k += z[i] * sigmoid((ease - shift - bites[i]) / soft); return (g + (1 - g) * k).coerceIn(0.01, 0.99) } }
    private fun chance(e: Event, p: Params, shift: Double, memory: Double) = Asked(e, p, memory).chance(shift)
    private fun loss(e: Event, p: Params, shift: Double, memory: Double): Double { val c = chance(e, p, shift, memory); return -if (e.v("ok") > 0.5) ln(c) else ln(1 - c) }
}
