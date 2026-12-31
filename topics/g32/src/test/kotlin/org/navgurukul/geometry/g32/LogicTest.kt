package org.navgurukul.geometry.g32

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.Solid
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.centroid3
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.random.Random

/** Everything the screens say is checked here by trying it all, or thousands of random cases. */
class LogicTest {
    private val cube = Shell(Solid.cube(1)); private val tray = Shell(Solid.cube(1), gone = setOf(1))

    // ------------------------------------------------ cutting a box open

    @Test fun everyFlatPieceOfACubeTakesSevenCuts() { val keys = HashSet<String>(); var flat = 0; var fewer = 0
        for (m in 0 until (1 shl 12)) { val cut = (0 until 12).filter { m shr it and 1 == 1 }.toSet(); val one = cube.pieces(cut).size == 1; val free = cube.ring(cut).isEmpty()
            assertEquals("cut $cut", one && free, cube.liesFlat(cut))
            if (cube.liesFlat(cut)) { flat++; assertEquals(7, cut.size); assertEquals("cuts reach every corner", 8, cube.reached(cut).size); assertEquals("cuts hang together", 1, cube.cutGroups(cut)); val c = cube.cells(cut); assertTrue("$c", Shapes.closes(c)); keys += Shapes.key(c) } else if (cut.size < 7) fewer++ }
        assertEquals("cuts that leave a mat", 384, flat); assertEquals(11, keys.size); assertEquals(7, cube.needs); assertEquals(4, tray.needs); assertTrue(fewer > 0) }
    @Test fun whatTheWhyWaySays() { // cuts that touch all eight corners, drop nothing and hang together are exactly the mats; the fewest cuts that touch all corners is four, and those leave a ring
        for (m in 0 until (1 shl 12)) { val cut = (0 until 12).filter { m shr it and 1 == 1 }.toSet(); if (cut.isEmpty()) continue; val loop = cube.pieces(cut).size > 1; assertEquals(cube.liesFlat(cut), !loop && cube.reached(cut).size == 8 && cube.cutGroups(cut) == 1)
            if (cube.reached(cut).size == 8) assertTrue(cut.size >= 4); if (!loop && cube.reached(cut).size == 8 && cube.cutGroups(cut) > 1) assertTrue("separate cuts leave a ring", cube.ring(cut).isNotEmpty())
            // without loops, each group of cuts reaches one corner more than it has cuts
            if (!loop) assertEquals(cube.reached(cut).size, cut.size + cube.cutGroups(cut)) } }
    @Test fun otherBoxesToo() { val r = Random(1); for (n in 3..8) for (prism in listOf(true, false)) { val b = Body(prism, n, false); val s = Shell(b.solid); assertEquals(b.count(What.CUTS), s.needs); assertEquals(b.count(What.CORNERS) + b.count(What.FACES) - 2, b.count(What.EDGES)); assertEquals(if (prism) n + 2 else n + 1, b.count(What.FACES)); assertEquals(if (prism) 3 * n else 2 * n, b.count(What.EDGES)); assertEquals(if (prism) 2 * n else n + 1, b.count(What.CORNERS))
            repeat(20) { val c = s.anyCuts(r); assertTrue(s.liesFlat(c)); assertEquals(s.needs, c.size); val flat = s.posed(s.hang(c, 0)) { 1.0 }; assertTrue("flat on the table", flat.all { f -> f.all { abs(it.z) < 1e-6 } }) } }
        for (m in 0 until 256) { val cut = (0 until 8).filter { m shr it and 1 == 1 }.map { tray.joints[it] }.toSet(); if (tray.liesFlat(cut)) assertEquals(4, cut.size) } }
    @Test fun looseLidsSwingAndNothingElse() { val top = cube.along[1].toSet(); assertTrue(cube.loose(top.take(2).toSet(), 0).isEmpty()); val three = top.take(3).toSet(); assertEquals(setOf(top.last()), cube.loose(three, 0)); val r = Random(2)
        repeat(300) { val c = cube.anyCuts(r); assertEquals("all folds swing on a mat", cube.folds(c).toSet(), cube.loose(c, 0)); val open = cube.posed(cube.hang(c, 0)) { 0.0 }; for (f in 0..5) for ((i, p) in open[f].withIndex()) assertTrue(p.near(cube.solid.corners[cube.solid.faces[f][i]])) } }

    @Test fun matsShownInAnswersNeverLieOnThemselves() { val shells = (3..8).flatMap { n -> listOf(Shell(Body(true, n, false).solid), Shell(Body(false, n, false).solid), Shell(Body(true, n, true).solid), Shell(Body(false, n, true).solid)) } + (3..6).map { Shell(Body(true, it, false).solid, setOf(1)) }
        for (s in shells) { val c = s.star(); assertTrue(s.liesFlat(c)); assertEquals(s.needs, c.size); assertEquals(s.faces.size - 1, s.joints.size - c.size); val flat = s.posed(s.hang(c, 0)) { 1.0 }; val r = Random(12)
            fun inside(p: V3, f: List<V3>): Boolean { val side = f.indices.map { i -> val a = f[i]; val b = f[(i + 1) % f.size]; (b.x - a.x) * (p.y - a.y) - (b.y - a.y) * (p.x - a.x) }; return side.all { it > 1e-7 } || side.all { it < -1e-7 } }
            for (f in s.faces) repeat(60) { val w = List(flat[f].size) { r.nextDouble() }; val q = flat[f].zip(w).map { (v, k) -> v * k }.reduce(V3::plus) / w.sum(); for (g in s.faces) if (g != f) assertFalse("${s.solid.faces.size} faces: $f lies on $g", inside(q, flat[g])) } }
        for (n in 3..6) assertEquals("a tray with $n walls", n, Shell(Body(true, n, false).solid, setOf(1)).needs) }
    @Test fun brokenBoxesHaveOneFaultEach() { val r = Random(13); for (f in Shell.Fault.entries) repeat(150) { val c = cube.broken(f, r); assertEquals(setOf(f), cube.faults(c)); assertFalse(cube.liesFlat(c)); when (f) { Shell.Fault.CORNER -> { assertEquals(6, c.size); assertEquals(7, cube.reached(c).size); assertEquals(1, cube.cutGroups(c)) }; Shell.Fault.APART -> { assertEquals(6, c.size); assertEquals(8, cube.reached(c).size); assertEquals(2, cube.cutGroups(c)); assertTrue(cube.ring(c).isNotEmpty()) }; Shell.Fault.LOOP -> { assertEquals(8, c.size); assertEquals(8, cube.reached(c).size); assertEquals(2, cube.pieces(c).size) } } }
        for (m in 0 until (1 shl 12)) { val cut = (0 until 12).filter { m shr it and 1 == 1 }.toSet(); assertEquals(cube.liesFlat(cut), cube.faults(cut).isEmpty()) } }
    @Test fun noCornerHidesAnotherWhenTheyAreCounted() { val r = Random(14); for (n in 3..8) for (prism in listOf(true, false)) for (down in listOf(true, false)) repeat(6) { val b = Body(prism, n, down); val t = b.clear(r.nextDouble() * 360, 26.0); val v = sight(t, 26.0, centroid3(b.points), androidx.compose.ui.geometry.Offset.Zero, 100f); val o = b.points.map(v::at); for (i in o.indices) for (j in 0 until i) assertTrue("$prism $n $down", (o[i] - o[j]).getDistance() > 5) } }

    // ------------------------------------------------ mats

    @Test fun shapesOfSix() { assertEquals(35, Shapes.all.size); assertEquals(11, Shapes.mats.size); assertEquals(35, Shapes.all.map { Shapes.key(it) }.toSet().size); val r = Random(3)
        for (s in Shapes.all) { val turned = Shapes.any(listOf(s), r); assertEquals(Shapes.key(s), Shapes.key(turned)); assertEquals(Shapes.closes(s), Shapes.closes(turned)); assertEquals("clashes tell", Shapes.closes(s), Shapes.clashes(s).isEmpty()) }
        assertTrue(Shapes.closes(Shapes.CROSS)); assertTrue(Shapes.closes(Shapes.STAIRS)); assertFalse(Shapes.closes(Shapes.ONE_SIDED)); assertFalse(Shapes.closes(Shapes.BRICK)); assertEquals(2, Shapes.row(Shapes.STAIRS)); assertEquals(4, Shapes.row(Shapes.ONE_SIDED))
        println("mats without a row of four: ${Shapes.mats.count { Shapes.row(it) < 4 }}; shapes with a block of four or five in a row that close: ${Shapes.mats.count { Shapes.block(it) || Shapes.row(it) > 4 }}"); assertEquals(0, Shapes.mats.count { Shapes.block(it) || Shapes.row(it) > 4 }); assertEquals(6, Shapes.mats.count { Shapes.row(it) == 4 }) }
    @Test fun everyMatPinchesShut() { var near = 0; var all = 0; var ties = 0; val steps = HashMap<Int, Int>(); val r = Random(4)
        for (s in Shapes.mats) for (i in 0 until 8) { val m = Mat(Shapes.turned(s, i % 4, i > 3).shuffled(r)); assertEquals(14, m.outer.size); assertEquals(14, m.outer.toSet().size); var rim = m.rim(); var pairs = 0
            while (rim.sides.isNotEmpty()) { assertTrue("a pinch is always ready", rim.ready.isNotEmpty()); val k = rim.ready.random(r); val a = rim.sides[k]; val b = rim.sides[(k + 1) % rim.sides.size]; assertEquals("the two sides at a corner of three panels meet", b, m.meets[a]); assertTrue(rim.knots.all { it.panels <= 3 }); assertEquals(k, rim.between(a, b)); rim = rim.pinch(k); pairs++ }
            assertEquals(7, pairs); if (i == 0) for (o in m.outer) { all++; steps.merge(m.step[o], 1, Int::plus); val n = m.nearest(o); if (n == null) ties++ else if (n == m.meets[o]) { near++; assertEquals(1, m.step[o]) } }
            for (p in 0..5) { assertEquals(p, m.facing(m.facing(p))); assertTrue((0..3).none { m.meets[p * 4 + it] / 4 == m.facing(p) }) } }
        println("nearest side is right for $near of $all, no single nearest for $ties, steps $steps"); assertEquals(154, all); assertTrue(steps.keys.max() <= 5) }
    @Test fun foldingTwoPanelsTogetherBringsTheirSidesTogether() { for (s in Shapes.mats) { val m = Mat(s); for (o in m.outer) { val t = m.meets[o]; val h = m.between(o / 4, t / 4); val up = m.bent { if (it in h) 1.0 else 0.0 }; val a = up[o / 4][o % 4]; val b = up[o / 4][(o % 4 + 1) % 4]; val c = up[t / 4][t % 4]; val d = up[t / 4][(t % 4 + 1) % 4]; assertTrue("$s $o $t", a.near(d) && b.near(c)) } } }

    @Test fun aBoxThatStaysOpen() { for (s in Shapes.all) { val m = Mat(s); assertEquals("$s", Shapes.block(s), m.torn.isNotEmpty()); if (!Shapes.closes(s)) { val at = Solid.roll(s); assertTrue("some place stays empty", at.values.toSet().size < 6); assertTrue("two want one place", Shapes.clashes(s).isNotEmpty()) }
            // what is drawn torn really comes apart, and what is drawn as a fold does not
            val shut = m.bent { 1.0 }; for (p in s.indices) for (k in 0..3) { val i = p * 4 + k; if (i in m.outer) continue; val (x, y) = s[p]; val q = s.indexOf(when (k) { 0 -> x to y - 1; 1 -> x + 1 to y; 2 -> x to y + 1; else -> x - 1 to y }); val o = (k + 2) % 4; val apart = !(shut[p][k].near(shut[q][(o + 1) % 4]) && shut[p][(k + 1) % 4].near(shut[q][o])); assertEquals("$s side $i", i in m.torn, apart) } } }
    /** Wherever two sides meet, there is a place from which both panels are seen. */
    @Test fun whereToStandToSeeTwoSidesMeet() { for (s in Shapes.mats) for (i in 0..7) { val m = Mat(Lanterns.settled(Shapes.turned(s, i % 4, i > 3))); val f = Folder(m, 10.0, 80.0, true); val shut = m.bent { 1.0 }; val mid = centroid3(shut.flatten()); for (o in m.outer) { val (t, l) = f.before(o, m.meets[o]); val v = sight(t, l, mid, androidx.compose.ui.geometry.Offset.Zero, 1f); for (p in listOf(o / 4, m.meets[o] / 4)) assertTrue("$s side $o from $t, $l", ((centroid3(shut[p]) - mid).unit dot v.toward) > 0.3) }
            for (p in 0..5) { val (t, l) = f.facing(p); val v = sight(t, l, mid, androidx.compose.ui.geometry.Offset.Zero, 1f); val d = (centroid3(shut[p]) - mid).unit; assertTrue(d.z < -0.5 || (d dot v.toward) > 0.5) } } }

    // ------------------------------------------------ lanterns

    @Test fun countsOfSheets() { val long = Shapes.mats.filter { Shapes.row(it) == 4 }.map { Mat(it) }; val n = { ms: List<Mat>, k: List<Int> -> ms.sumOf { m -> k.sumOf { Lanterns.loops(m, it).size } } }
        assertEquals(138, n(long, listOf(3, 4))); assertEquals(144, n(long, listOf(5))); assertEquals(96, n(long, listOf(6))); val every = Shapes.mats.map { Mat(it) }; var deep = 0
        for (m in every) for (l in Lanterns.loops(m, 6)) { val s = Sheet(m, Lanterns.line(m, l), List(6) { 0 }); assertTrue(s.wins(s.spun)); if (Lanterns.deep(s)) deep++ }; println("sheets that need a second pinch: $deep of ${n(every, listOf(6))}"); assertEquals(112, deep) }
    @Test fun theSheetOfTheBrief() { // . A . . / B C D E / F . . .
        val m = Mat(listOf(1 to 2, 0 to 1, 1 to 1, 2 to 1, 3 to 1, 0 to 0)); val (b, r, t, l) = listOf(0, 1, 2, 3); val win = mapOf(0 to (t to r), 1 to (b to l), 2 to (r to b), 3 to (t to l), 4 to (t to r), 5 to (t to r)); val s = Sheet(m, win, List(6) { 0 }); assertTrue(s.wins(s.spun))
        assertEquals("4 of 4,096 win", 4, s.ways().count { s.wins(it) }); assertEquals(4 * 4 + t, m.meets[0 * 4 + t]); assertEquals(1 * 4 + l, m.meets[4 * 4 + r])
        val trap = Sheet(m, mapOf(0 to (t to r), 1 to (r to b), 2 to (b to l), 3 to (t to r), 4 to (t to l), 5 to (t to r)), List(6) { 0 }); val run = trap.run(trap.spun); assertTrue(run.closed); assertEquals(3, run.steps.size); assertFalse(trap.wins(trap.spun)) }
    @Test fun lanternsCanAlwaysBeLit() { val r = Random(5); for (level in 1..4) { var wins = 0; var ways = 0; repeat(60) { val s = Lanterns.make(level, r); assertFalse("it does not start lit", s.wins(s.spun)); assertTrue(s.wins(List(6) { 0 })); assertEquals(if (level == 1) s.line.size else if (level == 2) 5 else 6, s.line.size); for (w in s.ways()) { ways++; if (s.wins(w)) wins++ }; val run = s.run(s.spun); assertTrue(run.steps.size in 1..6); if (level == 4) assertTrue(Lanterns.deep(s)) }; println("level $level: a random turning wins ${100.0 * wins / ways}%"); assertTrue(100.0 * wins / ways < 5) } }
    @Test fun oneTooMany() { val r = Random(6); val seen = HashSet<String>(); repeat(200) { val c = Lanterns.seven(r); assertEquals(listOf(6), Lanterns.tears(c)); seen += Shapes.norm(c).toString().let { _ -> Shapes.key(c) } }; println("seven squares with one right tear, met: ${seen.size}"); assertTrue(seen.size in 10..40) }
    @Test fun aHurriedFriend() { val r = Random(7); var lit = 0; repeat(60) { val s = Lanterns.make(4, r); if (s.wins(Lanterns.hurried(s, r))) lit++ }; println("a friend in a hurry lights $lit of 60"); assertTrue(lit <= 40)
        val by = Shapes.mats.map { Mat(it) }.groupBy { it.rim().ready.size }.toSortedMap().mapValues { (_, ms) -> ms.flatMap { m -> Lanterns.loops(m, 6).map { l -> Sheet(m, Lanterns.line(m, l), List(6) { 0 }).let { s -> s.guess(s.touching + s.first).let { (fit, win) -> win.toDouble() / fit } } } }.average() }
        println("inner corners, and how often matching there is enough: $by"); assertEquals("fewer corners of three are harder", by.values.toList(), by.values.sorted()); assertEquals(setOf(2, 3, 4), by.keys) }

    // ------------------------------------------------ piles

    @Test fun pilesKeepTheirPhotos() { assertEquals(6, Pile.full(2).leanest().total); assertEquals(15, Pile.full(3).leanest().total); assertEquals(27, Pile.full(3).fullest().total); val r = Random(8)
        repeat(400) { val p = Pile.any(2 + r.nextInt(2), 2 + r.nextInt(2), r, r.nextInt(3) == 0); val few = p.leanest(); val most = p.fullest(); assertTrue(few.looksLike(p)); assertTrue(most.looksLike(p)); assertTrue(few.total <= p.total && p.total <= most.total); for (i in p.spare()) assertTrue(p.with(i % p.w, i / p.w, -1).looksLike(p)); assertTrue(few.spare().isEmpty()); for (i in most.h.indices) if (most.h[i] > 0) assertFalse(most.with(i % p.w, i / p.w, 1).looksLike(p)) }
        // From a full two by two by two every way of taking crates away ends at six.
        fun ends(p: Pile): Set<Int> = p.spare().let { s -> if (s.isEmpty()) setOf(p.total) else s.flatMap { ends(p.with(it % p.w, it / p.w, -1)) }.toSet() }
        assertEquals(setOf(6), ends(Pile.full(2)))
        // From three by three by three one can get stuck too early, so putting back must be possible.
        repeat(300) { var p = Pile.full(3); while (p.spare().isNotEmpty()) { val i = p.spare().random(r); p = p.with(i % 3, i / 3, -1) }; assertTrue("${p.total}", p.total in 15..17) } }

    // ------------------------------------------------ walks

    @Test fun theShortestWalkIsTheShortest() { val r = Random(9); val brick = Brick(19, 9, 9); assertEquals(brick, LAID); assertEquals(listOf("26.2", "29.4", "30.0"), listOf(NEAR, WALL, EDGE)); assertEquals("26.2", cm(brick.shortest.toDouble())); assertEquals("30", cm(brick.faceThenEdge.toDouble())); assertEquals("29.4", cm(brick.line(Brick.Over.WALLS).toDouble())); assertEquals(Brick.Over.FRONT_TOP, brick.best)
        repeat(500) { val b = Make.brick(r, it % 2 == 0); val w = b.solid.shortestWalk(b.a, b.b); assertEquals("$b", w.length, b.shortest.toDouble(), 1e-6); for (o in Brick.Over.entries) { assertEquals(b.line(o).toDouble(), b.via(o, b.tight(o)), 1e-9); for (k in 0..20) assertTrue(b.via(o, k / 20.0) >= b.line(o).toDouble() - 1e-9); assertTrue(b.tight(o) in 0.0..1.0) }
            if (b.to == b.d) { val (x, y, z) = listOf(b.w, b.d, b.h).sorted(); assertEquals(Exact.root((x + y) * (x + y) + z * z), b.shortest) } } }

    /** Three threads to compare by eye: never two that are nearly but not quite alike, and always one that is best. */
    @Test fun threadsThatCanBeCompared() { val r = Random(15); repeat(600) { val b = Make.brick(r, it % 3 == 0); val best = b.shortest.toDouble(); val ways = b.ways(); assertEquals(3, ways.size)
            for (w in ways) { val l = w.length(b).toDouble(); assertTrue("$b", l < best + 1e-9 || l > 1.079 * best); if (w.bent) { val (o, c) = b.lazy; val (x, y) = sheet(b, o); val (i, j) = c.first.toDouble() to c.second.toDouble(); assertEquals("the corner is drawn where the walk turns", l, kotlin.math.hypot(i, j) + kotlin.math.hypot(x - i, y - j), 1e-9); assertEquals(b.h, c.second) } }
            assertTrue(ways.any { w -> !w.bent && b.square(w.over) == b.square(b.best) }); assertEquals("only to a far corner is the edge a way", b.to == b.d, ways.any { it.bent })
            // the last nudge: across + up is the same on every sheet, and the most even one is the shortest
            val at = Brick.Over.entries.associateWith { o -> sheet(b, o) }; assertEquals(1, at.values.map { (x, y) -> x + y }.toSet().size); assertEquals(b.square(b.best), b.square(at.entries.minBy { (_, v) -> abs(v.first - v.second) }.key)) } }

    // ------------------------------------------------ problems

    @Test fun answersAndWrongIdeas() { val r = Random(10); val seen = HashMap<String, Int>(); val bugs = HashSet<String>()
        repeat(6000) { i -> val q = Make.near(r, i / 5999.0, World()); seen.merge(q.family, 1, Int::plus); bugs += q.bugAnswers.filter { it.value != q.answer }.keys; assertTrue(q.say.isNotBlank() && q.why.isNotBlank() && q.nudges.size == 3); assertTrue("a nudge gives the answer away: $q", q.nudges.none { n -> q.answer.length > 1 && q.answer in n })
            for (s in q.nudges + q.looks + q.say) assertEquals("one sentence: $s", 1, Regex("[.?!](?= |$)").findAll(s).count())
            when (val t = q.task) {
                is Task.Cards -> { val right = t.cards.indices.filter { Solid.isNet(t.cards[it]) }; assertEquals(if (t.cards.size == 1) (if (right.isEmpty()) "no" else "yes") else right.joinToString(",") { "${it + 1}" }, q.answer); assertTrue(right.isNotEmpty() || t.cards.size == 1); if (t.cards.size == 4) assertNotEquals(q.answer, q.bugAnswers[Bug.ANY]) }
                is Task.Meets -> { assertEquals(t.mat.meets[t.side], t.side(q.answer)); assertNotEquals("side 0", q.answer); for (s in t.mat.outer) assertEquals(s, t.side(t.name(s))) }
                is Task.Facing -> assertTrue(q.answer != t.name(t.panel))
                is Task.Count -> { if (t.drawn) { val f = t.body.front(t.turn, t.lift).count { it }; assertTrue("a face shows", f in 1 until t.body.solid.faces.size); if (t.what == What.FACES) assertEquals("$f", q.bugAnswers[Bug.SEEN]) } else assertFalse(Bug.SEEN in q.bugAnswers); if (t.what == What.EDGES) assertEquals(2 * q.answer.toInt(), q.bugAnswers.getValue(Bug.TWICE).toInt()) }
                is Task.Photos -> if (t.ask != Task.Shot.SIDE) assertTrue(q.answer.toInt() in t.pile.w * t.pile.d - 1..27)
                is Task.Walk -> { for ((b, a) in q.bugAnswers) assertTrue("$b is longer", Exact.parse(a)!!.toDouble() > Exact.parse(q.answer)!!.toDouble() + 0.01); assertEquals(q.answer to true, Make.read(q, q.answer)); val near = cm(t.brick.shortest.toDouble()); assertTrue("$near for ${q.answer}", Make.read(q, near)!!.second); q.bugAnswers.values.forEach { a -> assertEquals(a to false, Make.read(q, a)) } } } }
        println("families $seen"); assertEquals(Make.FAMILIES.toSet(), seen.keys); assertEquals(Bug.ALL.toSet(), bugs) }
    @Test fun aGoodPlaceToStand() { val r = Random(11); repeat(300) { val b = Body(r.nextBoolean(), 3 + r.nextInt(6), r.nextBoolean()); val (t, l) = Make.eye(b, r); val v = sight(t, l, centroid3(b.points), androidx.compose.ui.geometry.Offset.Zero, 100f); val o = b.points.map(v::at); for (i in o.indices) for (j in 0 until i) assertTrue("$b from $t, $l: two corners in one place", (o[i] - o[j]).getDistance() > 4); assertEquals(0.0, b.points.minOf { it.z }, 1e-9)
        val low = b.points.count { it.z < 1e-9 }; if (!b.prism && b.down) assertEquals("on its tip", 1, low) else assertTrue("lies on a face", low >= 3); val mid = centroid3(b.points); for (f in b.solid.faces) { val p = f.map { b.points[it] }; assertTrue("faces look outwards", (((p[1] - p[0]) cross (p[2] - p[1])) dot (centroid3(p) - mid)) > 0) } } }
}
