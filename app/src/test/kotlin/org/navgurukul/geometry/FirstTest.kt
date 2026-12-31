package org.navgurukul.geometry

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.navgurukul.geometry.core.Json
import org.navgurukul.geometry.core.fleet.Event
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.convex
import org.navgurukul.geometry.core.learn.*
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.ui.closing
import org.navgurukul.geometry.ui.joined
import org.navgurukul.geometry.ui.star
import org.navgurukul.geometry.ui.truth
import java.io.File
import java.util.TimeZone
import kotlin.math.abs
import kotlin.random.Random

/** The play of the first minutes, and what is kept and shared, with no screens. */
class FirstTest {
    @get:Rule val files = TemporaryFolder()
    private val hour = 3_600_000L
    private fun brain(dir: File = files.newFolder(), seed: Int = 1, clock: () -> Long) = Brain(listOf(Dummy("g01"), Dummy("g02"), Dummy("g06", listOf("g01")), Dummy("g07", listOf("g06"))), Store(dir) { null }, Random(seed), clock)
    private fun short(s: String) = s.split(Regex("(?<=[.?!])\\s+")).size <= 2

    // ---- keys ----

    @Test fun eachKeyTurnsFurtherThanTheLast() { for (s in 1..300) { val t = Keys.turns(Random(s)).map(::abs); assertTrue("$t", t[0] < t[1] && t[1] < t[2] && t[0] > 30 && t[2] < 175) }
        for ((d, want) in listOf(0.0 to 0.0, 350.0 to -10.0, -350.0 to 10.0, 725.0 to 5.0)) assertEquals(want, Keys.off(d), 1e-9) }
    @Test fun aPathKnowsThinkingFromTurning() { val p = Keys.Path(100.0, 0); assertNull(p.shortWay); var t = 2000L; repeat(20) { p.turned(-5.0, t); t += 50 }; assertEquals(true, p.shortWay); assertTrue("${p.thought(t)}", p.thought(t) in 1900..2200)
        val q = Keys.Path(-60.0, 0); q.turned(-20.0, 500); assertEquals("the long way round", false, q.shortWay) }
    @Test fun turningIsLearntFromHowMuchLongerAFarTurnTakes() { val turns = listOf(45.0, 105.0, 160.0); val l = Learner.fresh()
        val quick = Keys.learn(l, turns, listOf(1500, 1700, 1900), listOf(true, true, true)).turning; val slow = Keys.learn(l, turns, listOf(1500, 7000, 12_000), listOf(true, false, true)).turning
        assertTrue("${quick.rate} ${slow.rate}", slow.rate > quick.rate + 0.3); assertFalse("three keys are not enough to say anything to them", slow.note() != null)
        assertEquals("someone who reads slowly is not a slow turner", quick.rate, Keys.learn(l, turns, listOf(9500, 9700, 9900), listOf(true, true, true)).turning.rate, 0.05); assertEquals(l, Keys.learn(l, turns, listOf(3000), listOf(true))) }

    // ---- groups ----

    @Test fun noTwoRulesMakeTheSameGroups() { val seen = HashMap<List<Boolean>, Groups.Rule>()
        for (r in Groups.Rule.entries) { println("    SAY $r ${r.splits.map { if (it) 1 else 0 }}"); assertTrue("$r splits nothing", true in r.splits && false in r.splits)
            for (s in listOf(r.splits, r.splits.map { !it })) { assertNull("$r and ${seen[s]} look the same", seen[s]); seen[s] = r } } }
    @Test fun everyRuleIsRecognisedAndNoGroupingIsWrong() {
        for (r in Groups.Rule.entries) for (s in listOf(r.splits, r.splits.map { !it })) { val g = Groups.read(s); assertEquals(r, g.rule); assertTrue(g.exact && r.say in g.says()); assertTrue("again" in g.says(r)) }
        val all = (1..62).map { n -> List(6) { n shr it and 1 == 1 } }; val kinds = all.map { val g = Groups.read(it); val s = g.says(); assertTrue(s, short(s) && listOf("wrong", "not right", "mistake").none { w -> w in s.lowercase() }); assertEquals(1.0, g.own + g.rules.sumOf { r -> r.second }, 1e-9)
            when { g.rule != null && g.exact -> "named"; g.rule != null -> "nearly"; "Only you know" in s -> "two"; else -> "own" } }.groupingBy { it }.eachCount()
        println("    SAY of all 62 ways to make two groups: $kinds"); assertEquals(18, kinds["named"]) }
    @Test fun propertiesDeepenAndLooksDoNot() { val l = Learner.fresh(); val c = Course(listOf(TopicInfo("g06", "", "", emptyList(), emptyList(), emptyList()))); fun deep(vararg r: Groups.Rule) = Groups.learn(l, r.toList()).depth(c, "g06").chances.drop(1).sum()
        assertTrue(deep(Groups.Rule.SIDES) > deep()); assertEquals("one look says nothing about depth", deep(), deep(Groups.Rule.SIZE), 1e-9); assertTrue(deep(Groups.Rule.SIZE, Groups.Rule.THIN) < deep()); assertTrue(deep(Groups.Rule.TURNED, Groups.Rule.PARALLEL) > deep())
        val minds = Groups.learn(l, listOf(Groups.Rule.TURNED)); assertTrue(minds.sight.load(Look.only("tilt"), "g06", l.params) > l.sight.load(Look.only("tilt"), "g06", l.params)); assertTrue("too little to say aloud", minds.notes().isEmpty()) }

    // ---- halves ----

    private fun turned(ps: List<P>) = (0 until 360).map { val u = P.polar(1.0, it / 2.0); Halves.cut(ps, -u, u)!!.times }
    @Test fun onlyTheSlantedFourSiderIsHalvedByEveryLineThroughItsMiddle() { for (s in 1..20) { val ps = (0..2).map { Halves.posed(it, Random(s)) }; for (p in ps) { assertTrue(convex(p)); assertEquals(0.0, Halves.middle(p).len, 1e-9) }
            assertEquals(1.0, turned(ps[2]).max(), 1e-9); assertTrue(turned(ps[0]).max() > 1.2); assertTrue(turned(ps[1]).max() > 1.05) } }
    /** A point that halves a triangle whichever way the line runs would have to lie on all three lines from a corner to the middle of the far side. Those meet in one place, and there some lines cut 4 to 5. */
    @Test fun noTriangleCanDoThat() { val r = Random(3); repeat(300) { val t = List(3) { P(r.nextDouble(), r.nextDouble()) }; if (area(t) > 0.01) { val m = Halves.middle(t); assertEquals(1.25, turned(t.map { it - m }).max(), 0.01) } } }
    @Test fun theScaleTellsTheTruth() { val r = Random(4); val said = HashSet<String>()
        repeat(4000) { val ps = Halves.posed(r.nextInt(3), r); val a = P(r.nextDouble(-6.0, 6.0), r.nextDouble(-6.0, 6.0)); val p = Halves.cut(ps, a, a + P.polar(1.0, r.nextDouble(360.0))) ?: return@repeat; assertEquals(area(ps), p.a + p.b, 1e-6); val s = Halves.says(p, false); said += s; assertTrue(s, short(s))
            if (p.times >= 1.02) assertEquals(if (p.a > p.b) "plain" else "striped", Regex("'(\\w+)'").find(s)!!.groupValues[1]); if ("twice" in s) assertTrue(p.times in 1.75..2.5); if (p.lean > 0) assertTrue(p.b > p.a) }
        assertTrue("$said", said.size > 8); assertNull(Halves.cut(Halves.shapes[0], P(-50, 0), P(-50, 9))); assertNull(Halves.cut(Halves.shapes[0], P.O, P.O)) }
    @Test fun cuttingTeachesTheGauge() { var l = Learner.fresh(); val lines = ArrayList<Event>(); val ps = Halves.posed(0, Random(2)); repeat(6) { l = Halves.learn(l, Halves.cut(ps, P(-9, 0.8), P(9, 0.8))!!) { lines += it } }; assertTrue(l.gauge(Sense.AREA).seen == 6); assertTrue(lines.all { it.topic == "start" && it.kind == "eye" }); assertTrue(l.gauge(Sense.AREA).bias != 0.0) }
    @Test fun whatIsSaidIsShort() { for (l in Life.entries) assertTrue(truth(l), short(truth(l))); for (w in Why.entries) assertTrue(w.then, short(w.then + " Have you met geometry before?"))
        val pick = Taste.Pick(Approach("a", "", emptySet()), 1.0, DoubleArray(Taste.SIZE)); for (m in listOf(Moment.Teach("g01", pick, false, ""), Moment.Recall("g01", ""), Moment.Mix("g01", "g02", ""), Moment.Repair("g01", "b", ""), Moment.Play("g01", ""), Moment.Prove("g01", ""))) for (w in listOf(Went(), Went(3, 3, 5, true), Went(1, 0, 1), Went(4, 3, 30), Went(2, 2, 90))) for (k in listOf(true, false)) { val s = closing(m, w, k); assertTrue(s, short(s)); if (w.right == 0) assertFalse("$m $s", "You did that" in s || "still there" in s) }
        assertEquals("After 5 days, it was still there.", closing(Moment.Recall("g01", ""), Went(3, 3, 5), false)) }

    // ---- the hours someone keeps ----

    private fun answer(b: Brain, id: String, right: Boolean) { b.open(Moment.Recall(id, "")); val d = b.place as Place.Doing; val s = b.stage(id, Mode.ASK, true) { b.finished(d, it) }; s.answered(Dummy.P(0.4), if (right) "1" else "2"); s.done(null); b.go(Place.Table) }
    @Test fun nothingAboutTheTimeOfDayIsLogged() { val base = 1_766_000_000_000L
        val logs = listOf(0, 5, 11, 17).map { h -> var t = base / 86_400_000 * 86_400_000 + h * hour; val b = brain { t }; b.halved(Halves.cut(Halves.shapes[0], P(0, 3), P(9, 3))!!); b.beginner(); for (i in 0..30) { answer(b, listOf("g01", "g02", "g06")[i % 3], i % 4 != 0); t += 20_000; if (i % 6 == 5) { b.left(); t += 86_400_000; b.back() } }; b.logToShare().lines().sorted() }
        assertTrue(logs[0].size > 20); for (l in logs) assertEquals(logs[0], l); assertTrue(logs[0].none { "hour" in it || "minute" in it || "time" in it }) }
    @Test fun sittingsAreRememberedApartFromEverythingElse() { val dir = files.newFolder(); var t = 1_766_000_000_000L; val b = brain(dir) { t }; b.beginner()
        repeat(7) { t += 4 * 60_000; b.left(); t += 60_000; b.back(); t += 60_000; b.left(); t += 86_400_000L - 6 * 60_000; b.back() }
        b.left(); b.logToShare(); val a = Store(dir) { null }.around(); assertEquals("a minute away does not make a new sitting", 7, a.sittings.size); assertTrue(a.sittings.all { it.minutes == 6.0 })
        val h = ((t + TimeZone.getDefault().getOffset(t)) % 86_400_000L / hour).toInt(); assertTrue("$h ${a.sittings}", a.sittings.all { abs(it.hour - h).let { d -> minOf(d, 24 - d) } <= 1 })
        val n = b.notes().single { it.about == "hours" }; assertTrue(n.words, "minutes" in n.words); b.notMe(n); assertTrue(b.notes().none { it.about == "hours" }); assertFalse("the copy says nothing of it", "sittings" in b.backup() || "around" in b.backup()); b.erase(); assertFalse(File(dir, "around.json").exists()) }
    @Test fun aShakenPhoneReachesTheStage() { var t = 1_766_000_000_000L; val b = brain { t }; b.beginner(); val s = b.stage("g01", Mode.ASK, true) {}; assertFalse(s.moving); val r = Random(1); for (i in 0..140) b.feel(i * 50L, 3 * Math.sin(i * 0.6) + 0.1 * r.nextDouble(), 45.0); assertTrue(b.moving && s.moving); for (i in 0..200) b.feel(20_000L + i * 50, 0.02 * r.nextDouble(), 45.0); assertFalse(s.moving) }

    // ---- copies and the log ----

    @Test fun aCopyFromAlgebraPowerIsTurnedAwayKindly() { val t = 1_766_000_000_000L; val b = brain { t }; b.beginner(); answer(b, "g01", true); val copy = b.backup(); assertTrue("\"geometry-power\"" in copy && "algebra" !in copy); val was = b.learner.json()
        val sister = Json.write(mapOf("algebra-power" to 1, "learner" to Learner.fresh().copy(placed = true).json(), "shelf" to Shelf().json())); assertFalse(b.restore(sister)); assertTrue(b.word!!, "Algebra Power" in b.word!! && short(b.word!!)); assertEquals("nothing changed", was, b.learner.json())
        assertFalse(b.restore(copy.replace("\"geometry-power\":1", "\"geometry-power\":9"))); assertTrue("newer" in b.word!!); for (bad in listOf("", "nonsense", "{}", "[1]", "{\"geometry-power\":1}", copy.dropLast(30))) { assertFalse(b.restore(bad)); assertTrue("can't read" in b.word!!) }
        val fresh = brain { t }; assertTrue(fresh.restore(copy)); assertEquals(was, fresh.learner.json()); assertEquals(Place.Table, fresh.place); assertEquals(copy, fresh.backup()) }
    @Test fun everyLogLineCanBeSaidInPlainWords() { var t = 1_766_000_000_000L; val b = brain { t }; b.halved(Halves.cut(Halves.shapes[1], P(0, 3), P(9, 3))!!); b.beginner()
        for (i in 0..40) { b.ask("g06"); val d = b.place as Place.Doing; val s = b.stage("g06", Mode.TEACH, true) { b.finished(d, it) }; t += 9_000; s.answered(Dummy.P(0.4), if (i % 3 == 0) "2" else "1", look = Look(tilt = 0.8, small = 0.7), stage = 2, turned = 60.0, hints = i % 5 / 4); s.done(null); t += 5 * hour }
        val names = mapOf("g06" to "What makes it a triangle"); val said = b.logToShare().lines().map { Plain.say(it, names::get) { _, w -> "way $w" } }; assertTrue(said.size > 60); assertTrue(said.all { it != null && '{' !in it }); println("    SAY " + said.filterNotNull().distinctBy { it.take(24) }.joinToString("\n    SAY "))
        assertNull(Plain.say("nonsense", { null }, { _, _ -> null })); val (words, raw) = b.logInWords(); assertTrue(words.size in 3..12 && raw.size == 3) }
    @Test fun aDamagedFileFallsBackToTheOneBefore() { val dir = files.newFolder(); val s = Store(dir) { null }; val a = Learner.fresh().copy(placed = true); s.save(a); s.settle(); s.save(a.copy(met = setOf("g01"))); s.settle(); File(dir, "learner.json").writeText("{\"v\":1,\"ski"); assertEquals(emptySet<String>(), Store(dir) { null }.learner()!!.met) }
    /** Whatever single file or part of one is spoilt, what is still whole stays. */
    @Test fun aSpoiltFileNeverTakesTheRestWithIt() { val t = 1_766_000_000_000L; val dir = files.newFolder(); val b = brain(dir) { t }; b.beginner(); b.open(b.doors[0]); b.finished(b.place as Place.Doing, Keepsake("Two points make 'one' line.", "", "")); val pages = b.shelf.pages; val was = b.learner.json(); assertEquals(1, pages.size); b.logToShare() // waits for every save
        fun file(n: String) = File(dir, n)
        fun again() = brain(dir) { t }
        // The phone died between putting the old save aside and moving the new one in.
        file("learner.json").copyTo(file("learner.json.new"), true); file("learner.json").delete(); file("learner.json.old").delete(); assertEquals(was, again().learner.json())
        // Every trace of the learner is unreadable: the Rule Book still says they have been here.
        for (n in listOf("learner.json", "learner.json.new", "learner.json.old")) file(n).writeText(was.take(40)); val m = again(); assertEquals(Place.Table, m.place); assertEquals(pages, m.shelf.pages); assertTrue(m.learner.placed && pages[0].topic in m.learner.met); assertEquals(3, m.doors.size)
        // The Rule Book is unreadable: what they can do is kept.
        val dir2 = files.newFolder(); Store(dir2) { null }.also { it.save(b.learner); it.settle() }; File(dir2, "shelf.json").writeText("{\"pages\":[{\"t\""); assertEquals(b.learner.json(), brain(dir2) { t }.learner.json()); assertEquals(Place.Table, brain(dir2) { t }.place) }
    @Test fun oneBadPageCostsOnlyItself() { val good = Shelf(List(3) { Page("g0${it + 1}", Keepsake("rule $it", "a = b", "")) }, false, RateCard(4, 5, 1, true, 9), 3); assertEquals(good, Shelf.read(good.json()))
        val o = Json.obj(good.json()); @Suppress("UNCHECKED_CAST") val ps = o["pages"] as List<Any?>; for (bad in listOf(null, 3.0, "x", emptyMap<String, Any>(), mapOf("t" to "g09"), mapOf("t" to 4, "w" to true))) assertEquals(good, Shelf.read(Json.write(o + ("pages" to ps + bad))))
        for (bad in listOf(null, 3.0, listOf(1, 2), listOf("a", null, 3, 4, 5))) assertEquals(good.pages, Shelf.read(Json.write(o + ("rate" to bad)))!!.pages); for (none in listOf("", "{}", "[]", "{\"pages\":3}", good.json().dropLast(9))) assertNull(none, Shelf.read(none)) }
    /** The very first files the app wrote, before it knew of looks, depth, turning or how far into the first minutes someone is. */
    @Test fun aSaveFromTheFirstVersionStillOpens() { val dir = files.newFolder(); val t = 1_766_000_000_000L; val day = t / 86_400_000.0 - 3
        File(dir, "learner.json").writeText("{\"v\":1,\"skills\":{\"g01\":[1.1,0.4,6.5,$day,9,8,2],\"g02\":[-0.3,0.8,1.0,$day,3,2,0]},\"bugs\":{\"g01.slip\":0.2},\"world\":{\"w\":{\"MUSIC\":3.5},\"loves\":\"drums\"},\"met\":[\"g01\",\"g02\"],\"placed\":true}")
        File(dir, "shelf.json").writeText("{\"pages\":[{\"t\":\"g01\",\"w\":\"Two points make one line.\",\"s\":\"\",\"e\":\"\"}],\"sound\":false,\"rate\":[3,4,0,0,3]}")
        val b = brain(dir) { t }; assertEquals(Place.Table, b.place); assertEquals(3, b.doors.size); assertEquals(8, b.learner.skill("g01").right); assertEquals(listOf(Life.MUSIC), b.likes()); assertEquals("Two points make one line.", b.shelf.pages.single().keep.words); assertFalse(b.shelf.sound); assertEquals(4, b.shelf.rate.opens); answer(b, "g01", true); assertEquals(9, b.learner.skill("g01").right) }
    @Test fun aCopyNeverSweepsAwayWhatIsHereUnasked() { val t = 1_766_000_000_000L; val old = brain { t }; old.beginner(); answer(old, "g02", true); val copy = old.backup(); val b = brain(seed = 4) { t }; b.beginner(); answer(b, "g01", true); val was = b.backup(); b.go(Place.Noticed)
        assertTrue(b.restore(copy)); assertEquals("asked first", was, b.backup()); assertNotNull(b.offered); assertEquals(Place.Noticed, b.place); b.decline(); assertNull(b.offered); assertEquals(was, b.backup()); b.restore(copy); b.accept(b.offered!!); assertEquals(copy, b.backup()); assertEquals(Place.Table, b.place); assertNull(b.offered)
        val o = Json.obj(copy); val c = brain { t }; assertTrue(c.restore(Json.write(o + ("shelf" to "{\"pages\":[")))); assertTrue(c.word!!, "damaged" in c.word!! && short(c.word!!)); assertEquals(old.learner.json(), c.learner.json()) }
    @Test fun lookingAtTheRuleBookLeavesTheDoorsAlone() { val t = 1_766_000_000_000L; for (s in 1..12) { val b = brain(seed = s) { t }; b.beginner(); for (i in 0..3) answer(b, "g01", true); val doors = b.doors; for (p in listOf(Place.Book, Place.Sky, Place.Noticed, Place.Asking)) { b.go(p); b.go(Place.Table); assertEquals(doors, b.doors) } } }
    /** A good first day is not "it stayed with me". */
    @Test fun aStarNeedsMoreThanAGoodFirstDay() { var t = 1_766_000_000_000L; val b = brain { t }; b.beginner(); repeat(20) { answer(b, "g01", true); t += 60_000 }; assertTrue(b.canDo().isEmpty()); repeat(4) { t += 2 * 86_400_000L; answer(b, "g01", true) }; assertEquals(listOf("g01"), b.canDo().map { it.info.id }) }
    /** Every topic of the plan at its place in the sky: no two so close that a finger can't choose, all in sight, and no two lines crossing. */
    @Test fun theSkyStaysTidy() { val all = Regex("\"id\":\\s*\"(g\\d\\d)\".*?\"world\":\\s*\"([^\"]+)\"", RegexOption.DOT_MATCHES_ALL).findAll(File("../docs/topics.json").readText()).map { it.groupValues[1] to it.groupValues[2] }.toList(); assertEquals(38, all.size)
        val at = all.map { (id, w) -> star(id, w).let { P(it.x * 360.0, it.y * 500.0) } }; for (p in at) assertTrue("$p", p.x in 20.0..340.0 && p.y in 12.0..488.0); for (i in at.indices) for (j in 0 until i) assertTrue("${all[i]} ${all[j]} ${at[i] far at[j]}", at[i] far at[j] > 22)
        fun cross(a: P, b: P, c: P, d: P): Boolean { fun s(p: P, q: P, r: P): Double { return (q - p) cross (r - p) }; return s(a, b, c) * s(a, b, d) < -1e-6 && s(c, d, a) * s(c, d, b) < -1e-6 }
        val r = Random(5); repeat(200) { val lit = all.indices.filter { r.nextDouble() < 0.7 }; val lines = lit.groupBy { all[it].second }.values.flatMap { g -> joined(g.map { androidx.compose.ui.geometry.Offset(at[it].x.toFloat(), at[it].y.toFloat()) }).also { assertEquals(g.size - 1, it.size) }.map { (a, b) -> at[g[a]] to at[g[b]] } }
            for (i in lines.indices) for (j in 0 until i) assertFalse(cross(lines[i].first, lines[i].second, lines[j].first, lines[j].second)) } }
    @Test fun anAppWithNoTopicsStillOpens() { val b = Brain(emptyList(), Store(files.newFolder()) { null }, Random(1)); b.startPlacing(0.5); assertEquals(Place.Table, b.place); assertTrue(b.doors.isEmpty()) }
    @Test fun beginnersMeetFirstThingsFirst() { val t = 1_766_000_000_000L; for (s in 1..20) { val b = brain(seed = s) { t }; b.beginner(); assertTrue(b.learner.placed); assertTrue("${b.doors.map { it.topic }}", b.doors[0].topic in listOf("g01", "g02")) } }
    @Test fun theOpeningPicksUpWhereItStopped() { val dir = files.newFolder(); val t = 1_766_000_000_000L; val b = brain(dir) { t }; assertEquals(Beat.KEYS, b.beat); b.onward(); b.onward(); b.onward(); b.onward(); assertEquals("nothing said, so nothing to show", Beat.WHY, b.beat); b.logToShare(); assertEquals(Beat.WHY, brain(dir) { t }.beat); b.onward(); b.onward(); assertEquals(Place.Table, b.place) }

    // ---- the way back ----

    @Test fun theBackButtonGoesThroughTheFirstMinutes() { val t = 1_766_000_000_000L; val b = brain { t }; repeat(3) { b.onward() }; assertEquals(Beat.LIKES, b.beat); b.heardAbout("", setOf(Life.MUSIC, Life.SPORT)); b.onward(); assertEquals(Beat.THERE, b.beat); b.onward(); b.earlier(); assertEquals(Beat.THERE, b.beat); b.earlier(); assertEquals(Beat.LIKES, b.beat)
        b.heardAbout("", setOf(Life.MUSIC), setOf(Life.SPORT)); assertEquals("said twice is not said louder", 3.5, b.learner.world.weight(Life.MUSIC), 1e-9); assertEquals(listOf(Life.MUSIC), b.likes()); b.heardAbout("", emptySet(), setOf(Life.MUSIC)); b.onward(); assertEquals(Beat.WHY, b.beat); b.earlier(); assertEquals(Beat.LIKES, b.beat); repeat(5) { b.earlier() }; assertEquals(Beat.KEYS, b.beat) }
    /** Saved on the page that shows their world, and then what they had said was lost. */
    @Test fun aPageWithNothingToShowIsNoDeadEnd() { val dir = files.newFolder(); Store(dir) { null }.also { it.save(Shelf(beat = Beat.THERE.ordinal)); it.settle() }; val b = brain(dir) { 1_766_000_000_000L }; assertEquals(Beat.WHY, b.beat); b.onward(); assertEquals(Beat.BEFORE, b.beat) }
    @Test fun theStartingQuestionsCanBeLeftAtAnyMoment() { val t = 1_766_000_000_000L; val b = brain { t }; val was = b.learner; b.startPlacing(0.5); b.placingAnswer(b.placing!!.next()!!, true); b.unplaced(); assertEquals(Place.Opening, b.place); assertEquals(was, b.learner); b.startPlacing(0.5); b.placingAnswer(b.placing!!.next()!!, true); b.placed(); assertEquals(Place.Table, b.place); assertTrue(b.learner.placed) }
}
