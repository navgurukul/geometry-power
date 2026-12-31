package org.navgurukul.geometry.core.fleet

import org.navgurukul.geometry.core.Json
import org.navgurukul.geometry.core.d
import org.navgurukul.geometry.core.learn.Course
import org.navgurukul.geometry.core.learn.Credit
import org.navgurukul.geometry.core.learn.Evidence
import org.navgurukul.geometry.core.learn.Gauge
import org.navgurukul.geometry.core.learn.Learner
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Turning
import org.navgurukul.geometry.core.m
import org.navgurukul.geometry.core.n
import org.navgurukul.geometry.core.s
import kotlin.math.roundToInt

/**
 * One line of the learning log. Each line stands on its own: it carries the rounded beliefs the app held at that moment,
 * so better starting numbers can be worked out from a heap of lines without knowing which came from the same person.
 * There is no id, no clock time, no name, nothing typed, and no answer text.
 */
data class Event(val kind: String, val topic: String, val f: Map<String, Double>, val t: Map<String, String> = emptyMap(), val params: Int = 0) {
    fun line() = Json.write(mapOf("k" to kind, "topic" to topic, "f" to f, "t" to t, "pv" to params))

    companion object {
        private fun r(v: Double, step: Double) = if (v.isFinite()) ((v / step).roundToInt() * step * 1000).roundToInt() / 1000.0 else 0.0
        /** Days apart, in coarse steps. */
        private fun gap(d: Double) = listOf(0.0, 0.6, 1.0, 2.0, 4.0, 7.0, 14.0, 30.0, 60.0).last { d.coerceAtLeast(0.0) >= it }

        fun attempt(l: Learner, c: Course, e: Evidence, expected: Double, bug: String, now: Double): Event {
            val s = l.skill(e.topic); val weak = if (c.has(e.topic)) c[e.topic].prereqs.minByOrNull { l.skill(it).ability } else null
            return Event("try", e.topic, buildMap {
                put("ok", if (e.correct) 1.0 else 0.0); put("d", r(e.difficulty, 0.05)); put("g", r(e.guess, 0.05)); put("h", e.hints.coerceAtMost(3).toDouble())
                put("a", r(s.ability, 0.25)); put("v", r(s.spread, 0.25)); put("S", r(s.days, 0.5)); put("gap", if (s.last.isNaN()) 0.0 else gap(now - s.last))
                put("p", r(expected, 0.02)); put("sec", listOf(0, 3, 6, 12, 25, 50, 100, 200).last { e.ms.coerceAtLeast(0) / 1000 >= it }.toDouble()); put("flow", l.mood.flow.ordinal.toDouble())
                put("chances", e.bugAnswers.count { it.value != e.rightAnswer }.toDouble())
                if (weak != null) put("under", r(l.skill(weak).ability, 0.25))
                // How the figure looked, what the app thought that would cost (logits), and how unsure it was. Plain looks are left out.
                e.look?.let { k -> Look.NAMES.forEachIndexed { i, n -> r(k.all[i], 0.1).takeIf { it > 0 }?.let { put(n, it) } }; put("lc", r(l.sight.load(k, e.topic, l.params), 0.1)); put("ld", r(l.sight.doubt(k), 0.05)) }
                e.stage?.let { put("need", it.toDouble()); l.depth(c, e.topic).chances.take(3).forEachIndexed { i, z -> put("z${i + 1}", r(z, 0.1)) } }
                e.turned?.let { put("deg", r(Turning.short(it) * 100, 30.0)); put("tc", r(l.turning.load(it), 0.1)); put("td", r(l.turning.doubt(it), 0.05)) }
            }, buildMap { put("fam", e.family); if (bug.isNotEmpty()) put("bug", bug); if (weak != null) put("pre", weak); if (e.bugAnswers.isNotEmpty()) put("could", e.bugAnswers.filter { it.value != e.rightAnswer }.keys.sorted().joinToString(" ")) }, l.params.version)
        }
        /** How long a right answer took when a figure had to be turned, and how long the app thought it would. */
        fun turned(l: Learner, e: Evidence) = Event("turn", e.topic, mapOf("deg" to r(Turning.short(e.turned!!) * 100, 15.0), "sec" to r((e.ms / 1000.0).coerceAtMost(120.0), 0.5), "n" to l.turning.seen.coerceAtMost(10).toDouble()), params = l.params.version)
        /** One estimate by eye: how far off, as a share, and how far off the app thought they would be; never what was said. */
        fun eye(l: Learner, topic: String, g: Gauge, said: Double, truth: Double) = Event("eye", topic, mapOf("miss" to r(Gauge.miss(g.sense, said, truth), 0.02), "b" to r(g.lean(truth), 0.02), "n" to g.seen.coerceAtMost(10).toDouble()), mapOf("sense" to g.sense.name), l.params.version)
        fun probe(l: Learner, c: Credit, gain: Double, p0: Double, days: Double, e: Evidence) = Event("worked", c.topic,
            mapOf("gain" to r(gain, 0.05), "p0" to r(p0, 0.05), "chance" to r(c.chance, 0.02).coerceAtLeast(0.02), "gap" to gap(days), "ok" to if (e.correct) 1.0 else 0.0), mapOf("way" to c.approach), l.params.version)

        /** Teaching whose later check never came. Without these, a way of teaching that drives people away would look good. */
        fun unjudged(l: Learner, c: Credit) = Event("unjudged", c.topic, mapOf("chance" to r(c.chance, 0.02).coerceAtLeast(0.02)), mapOf("way" to c.approach), l.params.version)

        fun read(line: String): Event? = try {
            val o = Json.obj(line)
            Event(o.s("k"), o.s("topic"), o.m("f").mapValues { (it.value as Number).toDouble() }, o.m("t").mapValues { it.value.toString() }, o.n("pv")).takeIf { it.kind.isNotEmpty() && it.f.values.all { v -> v.isFinite() } }
        } catch (_: RuntimeException) { null }
    }
    fun v(k: String) = f[k] ?: 0.0
}
