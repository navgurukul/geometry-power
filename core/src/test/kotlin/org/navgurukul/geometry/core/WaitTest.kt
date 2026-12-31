package org.navgurukul.geometry.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.learn.*
import java.util.stream.IntStream
import kotlin.random.Random

/** Nobody stands before closed doors, and a sitting is not all one kind of thing. */
class WaitTest {
    /** Someone who gets the same share of answers right for ever, however easy they are: the day by which every topic was met, and the longest wait for a new one. */
    private fun same(good: Double, seed: Int, most: Int): Pair<Int, Int> {
        val c = Sim.course; val r = Random(seed); val dir = Director(c, r); var pl = Placement.begin(c, 0.0)
        while (true) { val t = pl.next() ?: break; pl = pl.after(t, r.nextDouble() < 0.3) }
        var l = pl.into(Learner.fresh(), 0.0); val met = HashSet<String>(); var new = 0; var wait = 0
        for (day in 1..most) { var s = Session(); var now = day.toDouble(); val had = met.size
            repeat(12) { val doors = dir.table(l, s, now); val m = doors[if (r.nextInt(4) == 0) r.nextInt(doors.size) else 0]; met += m.topic; if (m is Moment.Teach) l = Director.begun(l, m, c, now); var wrong = 0
                repeat(3) { val ok = r.nextDouble() < good; if (!ok) wrong++; now += 0.001
                    l = l.after(Evidence(m.topic, "s1", l.difficulty(c, m.topic, now), ok, 9000L, 0, if (ok) "R" else "Z${r.nextInt(6)}", "R", mapOf("flip" to "F", "drop" to "D"), 0.0, null, m !is Moment.Teach, Look.PLAIN, l.depth(c, m.topic).at, null), c, now) {} }
                l = Director.looked(l, m); s = Session(s.minutes + Director.minutes(m), s.done + Director.key(m), if (wrong >= 2) s.failed + (m.topic to (s.failed[m.topic] ?: 0) + 1) else s.failed, m) }
            if (met.size > had) new = day; wait = maxOf(wait, day - new); if (met.size == c.topics.size) return day to wait }
        return most + 1 to wait
    }
    @Test fun everyoneKeepsMeetingNewThings() { for (good in listOf(0.6, 0.7, 0.78, 0.9)) {
        val rows = IntStream.rangeClosed(1, 24).parallel().mapToObj { same(good, it, 130) }.toList(); val days = rows.map { it.first }.sorted(); val wait = rows.maxOf { it.second }
        println("SIM right ${(good * 100).toInt()} times in 100 for ever: all ${Sim.course.topics.size} topics met in ${days[12]} days, at most ${days.last()}; longest wait for a new one $wait days")
        assertTrue("$good $days", days.last() <= 130); assertTrue("$good waited $wait days", wait <= 5) } }

    /** What is new for a change says so, and counts from the last new thing. */
    @Test fun theWaitIsCountedAndKept() { val c = Sim.course; var l = Learner.fresh(); val now = 1.0; val pick = Taste.Pick(c["g01"].approaches[0], 1.0, DoubleArray(Taste.SIZE)); assertEquals(0, l.since)
        l = Director.begun(l, Moment.Teach("g01", pick, false, ""), c, now); repeat(5) { l = l.after(Evidence("g01", "s1", 0.4, it % 2 == 0, 9000L), c, now + it * 0.001) {} }; assertEquals(5, l.since); assertEquals(5, Learner.read(l.json())!!.since)
        assertEquals("the same topic again is nothing new", 5, Director.begun(l, Moment.Teach("g01", pick, true, ""), c, now).since); assertEquals(0, Director.begun(l, Moment.Teach("g02", pick, false, ""), c, now).since) }

    /** The app counts what was done in a sitting by these words. The release build renames classes, so no class name may be used as one. */
    @Test fun kindsHaveWordsOfTheirOwn() { val pick = Taste.Pick(Sim.course["g01"].approaches[0], 1.0, DoubleArray(Taste.SIZE))
        val all = listOf(Moment.Teach("g01", pick, false, ""), Moment.Recall("g01", ""), Moment.Mix("g01", "g02", ""), Moment.Prove("g01", ""), Moment.Play("g01", ""), Moment.Repair("g01", "flip", ""))
        assertEquals(listOf("Teach:g01", "Recall:g01", "Mix:g01", "Prove:g01", "Play:g01", "Repair:g01"), all.map(Director::key))
        val root = java.io.File("..").canonicalFile; val main = (listOf("core", "kit", "app") + root.resolve("topics").list()!!.map { "topics/$it" }).map { root.resolve("$it/src/main") }.filter { it.isDirectory }; assertTrue("$main", main.size >= 3)
        assertEquals(emptyList<String>(), main.flatMap { d -> d.walkTopDown().filter { it.extension == "kt" && Regex("simpleName|qualifiedName|javaClass\\.name").containsMatchIn(it.readText()) }.map { it.path } }) }

    /** Someone who knows nearly everything still gets games, challenges and memory, not one mixed task after another. */
    @Test fun aSittingIsNotAllOneKind() { val c = Sim.course; var mixes = 0; var worst = 0
        val rows = IntStream.rangeClosed(1, 40).parallel().mapToObj { p -> val l = Sim.live(Sim.Person(p), Sim.Way.PERSONAL, 150, p); val now = l.skills.values.maxOf { if (it.last.isNaN()) 0.0 else it.last } + 1; val d = Director(c, Random(p)); var s = Session(); val kinds = HashMap<String, Int>()
            repeat(12) { val m = d.next(l, s, now); kinds.merge(m::class.simpleName!!, 1, Int::plus); s = Session(s.minutes + Director.minutes(m), s.done + Director.key(m), last = m) }; kinds }.toList()
        for (k in rows) { mixes += k["Mix"] ?: 0; worst = maxOf(worst, k.values.max()) }; println("SIM a sitting of 12 for people who know nearly everything: ${"%.1f".format(mixes / 40.0)} mixed tasks, at most $worst of one kind"); assertTrue("$mixes", mixes <= 6 * 40); assertTrue("$worst", worst <= 9) }
}
