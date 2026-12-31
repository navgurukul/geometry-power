package org.navgurukul.geometry.g02

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Sight

class LogicTest {
    // ---- names

    @Test fun everyTurnHasOneName() {
        for (t in 1..360) { val n = nameOf(t)!!; val want = when { t < 90 -> Name.ACUTE; t == 90 -> Name.RIGHT; t < 180 -> Name.OBTUSE; t == 180 -> Name.STRAIGHT; t < 360 -> Name.REFLEX; else -> Name.FULL }; assertEquals("$t", want, n); assertEquals("the way round does not matter", n, nameOf(-t)) }
        assertNull(nameOf(0)); assertNull(nameOf(361))
    }
    /** The painted ring says: reflex takes half, acute and obtuse a quarter each, right and straight one place each. */
    @Test fun theRingIsAQuarterAQuarterAndHalf() { val n = (0 until 72).groupingBy(::nameOfCell).eachCount(); assertEquals(mapOf(Name.ACUTE to 18, Name.OBTUSE to 18, Name.REFLEX to 36), n)
        for (i in 0 until 72) for (d in 1..9) assertEquals("one colour for the whole cell $i", nameOfCell(i), nameOf(5 * i + d * 0.5)) }

    // ---- the first probe of the brief, worked by hand

    @Test fun theProbeSplitsTheWrongRules() { val p = MostTurn(Make.PROBE); assertTrue(Make.ok(Make.PROBE)); assertEquals("A", p.answer); assertEquals(mapOf(Bug.ARM to "B", Bug.ARC to "D", Bug.GAP to "C"), p.bugAnswers) }
    @Test fun theSecondProbe() { val p = NameIt(Corner(230, 90, 26, 200.0)); assertEquals("reflex", p.answer); assertEquals("obtuse", p.bugAnswers[Bug.SHORT]); assertEquals("acute", p.bugAnswers[Bug.LEVEL]) }
    @Test fun wrongRulesOfTheTable() {
        assertEquals("obtuse", NameIt(Corner(70, 90, 26, 60.0)).bugAnswers[Bug.LEVEL]); assertEquals("acute", NameIt(Corner(70, 90, 26, 60.0)).answer)
        assertEquals(NOT_RIGHT, NameIt(Corner(90, 90, 26, 30.0), true).bugAnswers[Bug.SQUARE]); assertEquals("right", NameIt(Corner(90, 90, 26, 30.0), true).answer); assertEquals("right", NameIt(Corner(90, 90, 26, 180.0), true).bugAnswers[Bug.SQUARE])
        assertEquals(NO_ANGLE, NameIt(Corner(180, 90, 26, 30.0)).bugAnswers[Bug.NONE])
        assertEquals("right, turned left", "left, a right angle", Film(450).bugAnswers[Bug.WRAPS]); assertEquals("left, a full turn and a right angle", Film(450).answer); assertEquals("right, a reflex angle", Film(-270).answer); assertEquals("right, a right angle", Film(-270).bugAnswers[Bug.SHORT])
        assertEquals("3", TurnsAdd(0, listOf(9, 6), true).bugAnswers[Bug.WRAPS])
    }

    // ---- problems

    private fun many(n: Int, make: (Random) -> Ask2, check: (Ask2) -> Unit) { val r = Random(7); repeat(n) { val p = make(r); assertTrue("${p.difficulty}", p.difficulty in 0.0..1.0); assertTrue(p.answer.isNotBlank()); assertTrue(Bug.ALL.containsAll(p.bugAnswers.keys)); check(p) } }
    @Test fun mostTurnHasOneWinnerAndEachWrongRuleOnePick() = many(4000, { Make.mostTurn(it) }) { p -> p as MostTurn; val ts = p.corners.map { it.t }
        assertEquals(1, ts.count { it == ts.max() }); assertTrue(p.ahead >= 15); assertEquals(letter(ts.indexOf(ts.max())), p.answer)
        // Tips and arcs measured from the drawing itself.
        val gaps = p.corners.map { c -> c.ps[0] far c.ps[2] }; assertEquals(letter(gaps.indexOf(gaps.max())), p.bugAnswers[Bug.GAP]); val arcs = p.corners.map { c -> c.r * c.t * PI / 180 }; assertEquals(letter(arcs.indexOf(arcs.max())), p.bugAnswers[Bug.ARC])
        for (c in p.corners) { assertTrue(c.a >= 24 && c.a <= 92 && c.r <= 0.8 * c.a + 1); assertEquals("drawn as said", c.t.toDouble(), angle(c.ps[0], c.ps[1], c.ps[2]), 1e-6) } }
    @Test fun sameTurnHasOneMatch() = many(4000, { Make.sameTurn(it) }) { p -> p as SameTurn; assertEquals(4, p.options.size); assertEquals(1, p.options.count { it.t == p.model.t }); assertEquals(p.model.t, p.options[p.answer[0] - 'A'].t); assertTrue(p.closest >= 15); assertTrue(p.twin >= 0 && p.options[p.twin].a == p.model.a); assertTrue("the match does not have the model's arms", p.options[p.best].a != p.model.a); assertTrue(p.options.all { it.t in 15..345 && it.a >= 24 }) }
    @Test fun namesStayClearOfTheEdges() = many(4000, { Make.nameIt(it) }) { p -> p as NameIt; for (e in listOf(90, 180, 360)) assertTrue("${p.c.t} lies close to $e", p.c.t == e || abs(p.c.t - e) >= 15); if (!p.square) assertEquals(nameOf(p.c.t)!!.word, p.answer) else assertEquals(if (p.c.t == 90) "right" else NOT_RIGHT, p.answer) }
    @Test fun stopThereLandsWhereTurningLands() = many(3000, { Make.stopThere(it) }) { p -> p as StopThere; var at = p.s; repeat(p.eighths) { at = (at + 45 * p.way).mod(360) }; assertEquals("$at", p.answer); assertEquals(p.answer, p.read(p.t.toDouble(), 5.0)); if (p.posts) assertEquals(0, at % 45)
        // How far the line must turn, the arrow's way, to stand where a wrong rule would leave it.
        p.bugAnswers.values.filter { apart(it.toDouble(), p.end.toDouble()) > 5 }.forEach { val u = norm(p.way * (it.toDouble() - p.s)); assertEquals("a wrong rule is recognised", it, p.read(u, 5.0)) }
        for (u in 0..360) { val said = p.read(u.toDouble(), 5.0); assertEquals("$u for ${p.t}", abs(u - p.t) <= 5, said == p.answer); assertFalse("a miss is never the answer", p.miss(u.toDouble(), 5.0) == p.answer) } }
    /** Both end near the start line, but one hardly turned and the other went all the way round. */
    @Test fun aNudgeIsNoFullTurn() { val p = StopThere(30, 8, 1, false); assertEquals("30", p.answer); assertFalse(p.read(4.0, 5.0) == p.answer); assertEquals(p.answer, p.read(357.0, 5.0)); assertFalse("the place of three right angles is not enough for one", StopThere(0, 2, 1, true).read(450.0, 5.0) == "90") }
    /** A full turn has no other side, so 'no angle' can only come from someone who sees no corner in it. */
    @Test fun noAngleMeansNoCorner() { val r = Random(3); repeat(4000) { val p = Make.nameIt(r, false); if (p.c.t == 180 || p.c.t == 360) assertEquals("$p", Bug.NONE, p.slip(NO_ANGLE)) else assertNull("$p", p.slip(NO_ANGLE)); if (p.c.t !in 181..359) assertNull(p.bugAnswers[Bug.SHORT]) } }
    /** From level, the way the arc goes: worked out by walking degree by degree from the level line until the second line is met. */
    @Test fun fromLevelGoesTheWayOfTheArc() { val r = Random(4); repeat(2000) { val p = Make.nameIt(r, false); val end = (p.c.s + p.c.way * p.c.t).mod(360.0).roundToInt() % 360; var k = 0; while ((k * p.c.way).mod(360) != end) k++; assertEquals("$p", if (k == 0) null else nameOf(k)!!.word, p.bugAnswers[Bug.LEVEL])
        val q = Called(nameOf(maxOf(k, 1))!!, p.c.s, p.c.t.toDouble().coerceAtMost(359.0), p.c.way); if (k > 0 && p.c.t < 360 && q.given != q.answer) assertEquals("$q", q.given, q.bugAnswers[Bug.LEVEL]) } }
    /** What the screen says for so many eighths, read back as right angles. */
    @Test fun eighthsAreSaidRight() { val said = mapOf(1 to "half a right angle", 2 to "a right angle", 3 to "one and a half right angles", 4 to "half a turn", 5 to "two and a half right angles", 6 to "three right angles", 7 to "three and a half right angles", 8 to "a full turn"); val size = mapOf("half a right angle" to 45, "a right angle" to 90, "one and a half right angles" to 135, "half a turn" to 180, "two and a half right angles" to 225, "three right angles" to 270, "three and a half right angles" to 315, "a full turn" to 360)
        for (k in 1..8) { assertEquals(said[k], sayEighths(k)); assertEquals(k * 45, size[sayEighths(k)]) } }
    /** A picture that turns about its middle must stay on its card, whichever way it lies. */
    @Test fun aTurnedCornerStaysOnItsCard() { val r = Random(5); repeat(2000) { val c = Make.mostTurn(r).corners[0]; val (m, big) = c.round(); for (o in listOf(androidx.compose.ui.geometry.Offset.Zero, ray(c.s) * c.a, ray(c.end) * c.a) + (0..12).map { ray(c.s + c.way * c.t * it / 12.0) * c.r }) assertTrue("$c: ${(o - m).getDistance()} of $big", (o - m).getDistance() <= big + 0.6f) } }
    @Test fun turnsAddWalksRoundTheDial() = many(4000, { Make.turnsAdd(it) }) { p -> p as TurnsAdd; var at = p.from; for (k in p.turns) repeat(abs(k)) { at = (at + if (k > 0) 1 else -1).mod(12) }; assertTrue(p.turns.all { abs(it) in 1..11 } && p.turns.size in 2..4)
        if (p.total) { assertEquals("${p.turns.sumOf { abs(it) }}", p.answer); assertTrue("a ribbon that unwinds cannot be read", p.turns.all { it > 0 }); assertTrue("fits on the ribbon", p.sum <= 48) } else assertEquals("post $at", p.answer) }
    @Test fun nearListensToTheDifficulty() { val r = Random(3); for (want in listOf(0.1, 0.4, 0.7, 0.95)) { val got = List(400) { Make.near(r, want).difficulty }.average(); assertTrue("asked $want, got $got", abs(got - want) < 0.2) } }
    @Test fun theLastQuestionOfARepairCatchesItsRule() { val r = Random(5); for (b in Bug.ALL) repeat(300) { val p = Make.check(b, r); assertTrue("$b is not caught by $p", p.bugAnswers[b] != null && p.bugAnswers[b] != p.answer); assertEquals(b, p.slip(p.bugAnswers.getValue(b))) } }

    /** Putting a corner into another look keeps its turn, its arms and its arc. */
    @Test fun posingNeverChangesATurn() { val r = Random(9); val eye = Sight.fresh(); repeat(3000) { val c = Make.nameIt(r).c; val q = c.sat(eye.next(r, r.nextDouble()), r); assertEquals(c, q.copy(s = c.s)); val a = (q.ps[2] - q.ps[1]).dir; assertEquals("still turns ${c.t}", 0.0, apart(a, q.s + q.way * q.t), 1e-6) } }
    @Test fun aNamedStopIsJudgedByTheTurnNotTheSpot() { val r = Random(2); repeat(5000) { val s = r.nextDouble() * 360; val t = 1 + r.nextDouble() * 358; val p = Called(Name.entries.random(r), s, t); assertEquals(nameOf(t)!!.word, p.given); p.bugAnswers.values.forEach { assertTrue(it != p.answer) } } }
    @Test fun lapsAreSaidRight() { assertEquals("In all it made one 'full turn' and 'a right angle'.", laps(15)); assertEquals("In all it made 'an obtuse angle'.", laps(5)); assertEquals("In all it made two 'full turns'.", laps(24)); for (k in 1..48) assertTrue(laps(k).length > 20) }

    /** The dance and its words say the same, whichever comes first; and a dance that misses the notes is never called right. */
    @Test fun notesAndFilmsAgree() { val r = Random(31); for (t in -690..690) if (t % 360 != 0) assertEquals("$t", Film(t).answer, captionOf(t)); assertEquals(NO_ANGLE, captionOf(0)); assertEquals("left, a full turn", captionOf(360)); assertEquals("right, a full turn", captionOf(-360))
        repeat(200) { val n = Notes.make(r); assertTrue(n.name !in listOf(Name.STRAIGHT, Name.FULL)); assertTrue(n.difficulty in 0.0..1.0); for (t in -690..690 step 15) { val p = n.copy(made = t); val right = t != 0 && (t > 0) == n.left && abs(t) / 360 == n.rounds && nameOf(abs(t) % 360) == n.name; assertEquals("$n made $t", right, p.given == p.answer); assertTrue(p.bugAnswers.values.none { it == p.answer }); assertTrue(Bug.ALL.containsAll(p.bugAnswers.keys))
            // The short side is only blamed on someone who left just that name on the other side.
            p.bugAnswers[Bug.SHORT]?.let { assertEquals(p.given, it); assertEquals(n.name, nameOf(360 - abs(t) % 360)) } } } }
    /** Both paths are equally long, measured along the ring, and the other wrong rules have an answer of their own. */
    @Test fun equalPathsAreEqual() { val near = EqualPaths.near(EDGE.toDouble(), NEAR.toDouble()); assertEquals(EDGE * EqualPaths.FAR, NEAR * near, 1e-9); assertTrue(near > EqualPaths.FAR * 2); assertEquals("reached by taps", 0.0, near % 15, 1e-9); val p = EqualPaths("Asha", "Ravi"); assertEquals("Asha", p.answer); assertEquals(setOf(Bug.ARM, Bug.GAP, Bug.ARC), p.bugAnswers.keys); assertTrue(p.bugAnswers.values.none { it == p.answer }) }

    // ---- the lens

    /** One option is the corner itself, one is what a lens that doubles turns would give, and an eye can tell all three apart. */
    @Test fun aLensPageHasOneRightCorner() { val r = Random(17); for (how in Make.Glass.entries) for (gap in listOf(3.0, 12.0, 20.0, 24.0)) repeat(300) { val k = Make.under(how, r); val p = Make.glass(k, how, gap, r); val ts = p.options.map { it.t }
        assertEquals(3, ts.toSet().size); assertEquals(1, ts.count { it == k.t }); assertEquals(letter(ts.indexOf(k.t)), p.answer); assertTrue("$ts", ts.all { it in 15..165 && it != 90 }); assertTrue("$how $gap: $ts", ts.indices.all { i -> ts.indices.all { j -> i == j || abs(ts[i] - ts[j]) >= 20 } })
        val fool = p.options[p.fooled].t; assertTrue(fool != k.t); val third = ts.first { it != k.t && it != fool }; assertTrue("$third is too easy to leave out beside ${k.t}", abs(third - k.t) <= gap + 30); if (how == Make.Glass.FRONT) assertEquals("twice as wide", 2 * k.t, fool) else assertEquals("half as wide", k.t, 2 * fool); assertEquals(mapOf(Bug.ARM to letter(p.fooled)), p.bugAnswers) } }
    /** Beside the point, the glass (it shows what lies within 36 of its middle) catches a good piece of both lines and leaves the point and the arc's place out. */
    @Test fun aLensBesideThePointShowsOnlyLines() { val r = Random(18); val sees = 36.0; assertTrue(SIDE > sees + 10); repeat(200) { val k = Make.under(Make.Glass.BESIDE, r); val off = SIDE * sin(k.t * PI / 360); assertTrue("${k.t}", off < sees); assertTrue("a piece long enough to see its direction", 2 * kotlin.math.sqrt(sees * sees - off * off) >= 36) } }

    // ---- places in words, and a line let go

    /** Someone who listens hears where the line is, and never its name: that may be the question. */
    @Test fun aPlaceIsToldWithoutItsName() { for (t in 0..690) { val w = whereOf(t.toDouble()); assertEquals(w, whereOf(-t.toDouble())); assertTrue(w, Name.entries.none { it.word in w }); if (t in 1..360) { val n = nameOf(t)!!; val same = (1..360).filter { whereOf(it.toDouble()) == w }.map { nameOf(it)!! }.toSet(); assertEquals("$t is told as $w", setOf(n), same) } } }
    /** Near a border the line lies on the border, but a true answer is left alone, however close. */
    @Test fun aTrueStopIsNeverMovedAway() { for (want in listOf(Name.ACUTE, Name.OBTUSE, Name.REFLEX)) for (i in 1..3599) { val x = i / 10.0; val y = restAt(x, want); if (nameOf(x) == want) assertEquals(x, y, 0.0) else assertTrue("$x to $y", y == x || y in listOf(90.0, 180.0) && abs(x - y) < 4); assertEquals("nothing becomes true by itself", nameOf(x) == want, nameOf(y) == want) } }
    /** A flick runs on a little. A finger that had come to rest before it lifted meant that place. */
    @Test fun onlyAFlickRunsOn() { val was = Spin.clock; try { var now = 0L; Spin.clock = { now }; fun spun(rest: Long): Double { val s = Spin(0.0, kotlinx.coroutines.CoroutineScope(kotlin.coroutines.EmptyCoroutineContext), true); s.hold(); repeat(15) { now += 16; s.by(6.0) }; now += rest; s.settle(5.0); return s.at }; assertTrue(spun(10) > 95); assertEquals(90.0, spun(200), 1e-9) } finally { Spin.clock = was } }

    // ---- films

    /** "She can always go round once more first": every film with these ends, and one more lap, still has these ends. */
    @Test fun everyLapMakesANewFilmWithTheSameEnds() { for (short in listOf(60, 90, 120, 150)) for (way in listOf(1, -1)) { val end = norm(way * short.toDouble()); val films = (-6..6).map { way * short + 360 * it }; assertEquals(films.size, films.toSet().size); films.forEach { assertEquals(end, norm(it.toDouble()), 1e-9); assertNotNull(nameOf(abs(it) % 360)) }
        // The three that can be wound here have three captions.
        val shown = films.filter { abs(it) <= 690 }; assertTrue(shown.size >= 3); assertEquals(shown.size, shown.map { Film(it).answer }.toSet().size) } }

    // ---- the owl

    @Test fun theCheckedNight() { val places = Night(Night.KNOWN, null).places; assertEquals(listOf(180, 240, 90, 30), places) }
    @Test fun theBriefsNight() { val calls = listOf(6, 8, 5, 3).map { it * 30 }; val n = Night(calls, null); assertEquals(listOf(6, 2, 7, 10).map { it * 30 }, n.places); assertEquals(20 * 30, n.least); assertEquals(listOf(6, 2, -5, -2).map { it * 30 }, n.best); assertEquals(24 * 30, Night.lazy(n.places)); assertEquals(listOf(20, 24, 24, 28), Night.plans(n.places).map { Night.cost(it) / 30 }.sorted().take(4)); assertTrue(Night.good(n.places)) }
    private fun all(n: Int): Sequence<List<Int>> = if (n == 0) sequenceOf(emptyList()) else all(n - 1).flatMap { d -> (1..11).filter { it !in d }.map { d + it } }
    @Test fun howManyNightsAreGood() { val four = all(4).toList(); assertEquals(7920, four.size); assertEquals(386, four.count { ps -> Night.good(ps.map { it * 30 }) }); val five = all(5).toList(); assertEquals(55440, five.size); assertEquals(4545, five.count { ps -> Night.good(ps.map { it * 30 }) }) }
    @Test fun everyNightCanBeQuiet() { val r = Random(4); for (g in 1..6) repeat(400) { val n = Night.make(r, g, 8.0); assertEquals(when (g) { 1 -> 2; 2 -> 3; 3, 6 -> 4; else -> 5 }, n.calls.size); assertTrue("frogs sit on different leaves, and not where the owl starts", n.places.toSet().size == n.places.size && 0 !in n.places)
        assertTrue("a neck for every place", n.places.all { Night.necks(it).isNotEmpty() }); assertTrue(n.best.all { abs(it) <= Night.STOP }); assertEquals(n.places, n.best.map { it.mod(360) })
        if (n.ribbon != null) assertTrue("the ribbon is long enough", n.least <= n.ribbon!!); if (g >= 3) { assertEquals("and no longer than it must be", n.least, n.ribbon); assertTrue("turning the shorter way each time is too loud", Night.lazy(n.places) > n.ribbon!!); assertEquals("one quiet way", 1, Night.plans(n.places).count { Night.cost(it) == n.least }) }
        if (g == 5) assertTrue(n.words.isNotEmpty() && n.words.all { n.calls[it] in listOf(90, 180, 270) }); assertEquals(g < 6, n.posts) } }
    /** Nobody wins by luck: with cards read right and a coin for the way, few nights are quiet; with reflex cards read the short way, none finds the frogs. */
    @Test fun guessingLoses() { val r = Random(6); var coin = 0; val n = 6000; repeat(n) { val x = Night.make(r, 3); val necks = x.places.map { Night.necks(it).random(r) }; if (Night.cost(necks) <= x.ribbon!!) coin++
        // Someone who takes the short side of every reflex card looks at an empty leaf at least once.
        var last = 0; assertTrue("$x", x.calls.any { k -> val p = Call(last, k, true); val at = (last + if (k > 180) 360 - k else k).mod(360); last = p.end; p.read(at.toDouble(), 1.0) != p.answer }) }; assertTrue("a coin wins $coin of $n", coin < n * 0.3) }
    @Test fun aCallReadsLikeAProblem() { val r = Random(8); repeat(3000) { val last = r.nextInt(12) * 30; val k = 30 * (1 + r.nextInt(11)); val p = Call(last, k, true)
        // One leaf at a time from the last frog, or from straight ahead, or only as many as are left of a full turn.
        fun walk(from: Int, leaves: Int): Int { var at = from; repeat(leaves) { at = if (at == 330) 0 else at + 30 }; return at }
        assertEquals("${walk(last, k / 30)}", p.answer); assertEquals(if (last == 0) null else "${walk(0, k / 30)}", p.bugAnswers[Bug.LEVEL]); assertEquals(if (k <= 180) null else "${walk(last, 12 - k / 30)}", p.bugAnswers[Bug.SHORT])
        for (leaf in 0..11) assertEquals(leaf * 30 == p.end, p.read(leaf * 30.0, 1.0) == p.answer) } }

    // ---- proof

    @Test fun twoClocks() { val k = Clocks(12, 4, 14, 1); assertEquals(120, k.turn); assertEquals(Name.OBTUSE, nameOf(k.turn)); assertEquals(29.3, k.tip(14), 0.05); assertEquals(2.1, k.tip(1), 0.05); val r = Random(1); repeat(2000) { val c = Clocks.make(r); assertTrue(c.turn in 30..330 && c.turn !in listOf(90, 180)); assertTrue(c.from in 1..12 && c.to in 1..12); assertEquals(Further.WALL, Further(c).answer) } }
    @Test fun theBoltOfTheBrief() { val b = Bolt(listOf(4, 2, 1)); assertEquals(7, b.sum); assertEquals("left", Bolt.SIDES[b.end]); assertEquals("yes", Story(b, -1).answer); assertEquals("no", Story(b, 1).answer); assertEquals(-1, Story(b, 1).short); for (x in Bolt.ALL.map { Bolt(it) }) { assertTrue("never a whole number of turns", x.end == 1 || x.end == 3); assertTrue(x.sum in 5..12); for (c in listOf(1, -1)) assertEquals("one right angle ends there or it does not", if ((0..3).first { (it - c).mod(4) == 0 } == x.end) "yes" else "no", Story(x, c).answer); assertEquals("yes", Story(x, Story(x, 1).short).answer); assertEquals("post ${x.end * 3}", TurnsAdd(0, x.rights.map { it * 3 }, false).answer) } }

    @Test fun whyACornerIsNotSquare() { for (t in 5..175) { val told = NameIt(Corner(t, 90, 26, 30.0), true).told()
        assertTrue(told, told.startsWith(if (t < 90) "It stops before a square corner" else if (t > 90) "It goes past a square corner" else "A square corner fits it exactly")) } }

    // ---- reading a drawing

    private fun ink(a: P, b: P, r: Random, n: Int = 24) = List(n + 1) { i -> val t = i / n.toDouble(); P(a.x + (b.x - a.x) * t + r.nextDouble(-1.0, 1.0), a.y + (b.y - a.y) * t + r.nextDouble(-1.0, 1.0)) }
    @Test fun cornersAreReadFromAnyHand() { val r = Random(12); var read = 0; val n = 600; repeat(n) { val t = 20 + r.nextInt(131); val s = r.nextDouble() * 2 * PI; val v = P(160.0, 110.0); val a = 50 + r.nextInt(50); val b = 50 + r.nextInt(50); val p = P(v.x + a * cos(s), v.y + a * sin(s)); val q = P(v.x + b * cos(s + t * PI / 180), v.y + b * sin(s + t * PI / 180))
        val strokes = when (it % 4) { 0 -> listOf(ink(p, v, r) + ink(v, q, r)); 1 -> listOf(ink(v, p, r), ink(v, q, r)); 2 -> listOf(ink(p, v, r), ink(q, v, r)); else -> listOf(listOf(p), listOf(v), listOf(q)) }
        cornerIn(strokes)?.let { c -> read++; assertEquals("read as drawn", t.toDouble(), angle(c[0], c[1], c[2]), 7.0) } }; assertTrue("only $read of $n were read", read > n * 0.93)
        assertNull(cornerIn(emptyList())); assertNull(cornerIn(listOf(ink(P(0.0, 0.0), P(100.0, 0.0), r)))); assertNull(cornerIn(listOf(ink(P(0.0, 0.0), P(100.0, 0.0), r), ink(P(0.0, 90.0), P(100.0, 90.0), r)))) }
    @Test fun aDrawingIsJudgedByWhatWasAsked() { assertEquals("acute", Sketched(false, 40.0).given); assertEquals("obtuse", Sketched(false, 100.0).given); val ok = Sketched(true, 250.0, 2.0); assertEquals(ok.answer, ok.given); val short = Sketched(true, 110.0, 2.0); assertFalse(short.given == short.answer); assertEquals(Bug.SHORT, short.slip(short.given)); val long = Sketched(true, 250.0, 1.1); assertFalse(long.given == long.answer) }

}
