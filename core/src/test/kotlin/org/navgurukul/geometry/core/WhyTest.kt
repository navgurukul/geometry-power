package org.navgurukul.geometry.core

import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.learn.*
import kotlin.random.Random

/** What the app gives as its reason must be true of this learner, and easy to read. */
class WhyTest {
    @Test fun everyReasonIsTrueAndShort() {
        val c = Sim.course; val said = HashMap<String, Int>()
        for (p in 1..60) for (days in listOf(0, 1, 3, 9, 20)) { val l = if (days == 0) Placement.begin(c, listOf(-0.4, 0.2, 0.9)[p % 3]).into(Learner.fresh(), 0.0) else Sim.live(Sim.Person(p), Sim.Way.PERSONAL, days, p)
            val last = l.skills.values.maxOfOrNull { if (it.last.isNaN()) 0.0 else it.last } ?: 0.0
            for (later in listOf(0.01, 0.6, 4.0)) for (s in listOf(Session(), Session(9.0, failed = c.topics.associate { it.id to 2 }))) { val now = last + later
                for (m in Director(c, Random(p)).options(l, s, now).map { it.moment } + Director(c, Random(p)).table(l, s, now)) { val k = l.skill(m.topic); val w = m.why; said.merge(w.replace(Regex("'.*'"), "'…'"), 1, Int::plus)
                    assertTrue(w, w.split(Regex("(?<=[.?!])\\s+(?=[A-Z])")).size <= 2 && w.length < 95)
                    if ("some days" in w) assertTrue("$w ${now - k.last} $k", now - k.last >= 2 && k.right + k.kept > 0)
                    if ("everything you need" in w) assertTrue("$w ${m.topic}", c[m.topic].prereqs.isNotEmpty() && c[m.topic].prereqs.all { l.skill(it).tries > 0 })
                    if ("good place to start" in w) assertTrue(c[m.topic].prereqs.isEmpty())
                    if ("both" in w) assertTrue(m is Moment.Mix && listOf(m.topic, m.other).all { l.firm(it, now, Learner.READY) > 0.7 })
                    if ("still working on" in w) assertTrue("$w ${m.topic}", c[m.topic].prereqs.isNotEmpty() && c[m.topic].prereqs.any { l.firm(it, now, Learner.SOLID) < 0.75 })
                    if ("have fooled your eye" in w) assertNotNull(l.sight.worst()) } } }
        println("SIM reasons: " + said.entries.sortedByDescending { it.value }.joinToString(" / ") { "${it.value}x ${it.key}" }); assertTrue("${said.keys}", said.size >= 9)
    }
}
