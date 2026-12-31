package org.navgurukul.geometry.g33

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Blade
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.learn.World
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class LogicTest {
    private var r = Random(33)
    private fun any(b: Body): Blade { val n = V3(r.nextDouble() * 2 - 1, r.nextDouble() * 2 - 1, r.nextDouble() * 2 - 1); return Blade(b.solid.middle + V3(r.nextDouble() - 0.5, r.nextDouble() - 0.5, r.nextDouble() - 0.5) * (1.6 * b.solid.reach), n) }
    private fun six(f: Form3) = Body.SIX.first { it.form == f }

    /** The big idea itself: a side for every face touched, and never two from one flat face. */
    @Test fun oneFaceOneSide() { for (b in Body.SIX + Body(Form3.BOX, 6.0, 4.0, 5.0) + Body(Form3.BAR, 3.0, 5.0)) repeat(700) { val c = Cut(b, any(b)); if (c.empty) return@repeat
        if (!b.form.round) { val s = c.sides.map { it.skin }; assertEquals("$b", s.size, s.toSet().size)
            // Faces with corners on both sides of the blade are exactly those that give a side.
            val far = b.solid.faces.indices.filter { f -> b.solid.points(f).map { c.blade.side(it) }.let { d -> d.min() < -1e-4 && d.max() > 1e-4 } }.map { b.solid.skins[it] }.toSet(); if (b.solid.corners.all { abs(c.blade.side(it)) > 1e-3 }) assertEquals("$b", far, c.skins) }
        // Each side's middle really lies on its face, and flat faces give straight sides.
        for (s in c.sides) if (s.straight) { val p = c.blade.lift(s.middle); val f = b.solid.skins.indexOf(s.skin); if (b.solid.skins.count { it == s.skin } == 1) assertTrue(abs((p - b.solid.corners[b.solid.faces[f][0]]) dot b.solid.normal(f)) < 1e-6) } } }

    /** What each solid can give, tried with many random cuts and with cuts through corners and along edges: nothing outside the table, and all of it. */
    @Test fun theTableOfFaces() { for (b in Body.SIX) { val can = Gives.of(b); val seen = HashMap<Sort, Int>(); val e = b.solid
        fun look(bl: Blade) { val c = Cut(b, bl); if (c.empty || c.sides.any { it.ps.zipWithNext { p, q -> p far q }.sum() < 0.05 * b.w }) return; if (c.sort != Sort.NONE) seen.merge(c.sort, 1, Int::plus) }
        repeat(6000) { look(any(b)) }
        for (k in 0..24) for (a in 0 until 24) for (lean in listOf(0.0, 20.0, 35.264, 45.0, 54.736, 70.0, 90.0)) { val l = lean * PI / 180; val t = a * PI / 12; look(Blade(V3(0.0, 0.0, b.high * k / 24), V3(sin(l) * cos(t), sin(l) * sin(t), cos(l)))); if (lean == 90.0) { val n = V3(cos(t), sin(t), 0.0); look(Blade(n * (b.w * (k - 12) / 24.0), n)) } }
        println("GIVES ${b.form}: ${seen.toSortedMap()}")
        for ((s, n) in seen) assertTrue("${b.form} gave $s $n times, but the table says never", s in can); for (s in can) assertTrue("${b.form} never gave $s", s in seen)
        // What the table calls slanted never came from a level or upright blade.
        for (k in 1..23) for (a in 0 until 72) { val t = a * PI / 36; val n = V3(cos(t), sin(t), 0.0); for (bl in listOf(Blade.level(b.high * k / 24), Blade(n * (b.w * (k - 12) / 24.0), n))) { val s = Cut(b, bl).sort; if (s != Sort.NONE) assertTrue("${b.form} $s without a slant", !Gives.slanted(b, s) || s == Sort.ARCH) } } }
        for (b in Body.SIX) for (s in Sort.entries) if (s !in Gives.of(b) && s != Sort.NONE) assertTrue(Gives.whyNot(b, s).length > 20) }

    @Test fun aRegularSixAndNeverAFive() { val cube = six(Form3.CUBE); val e = Edge(cube.solid.corners, 45.0, cube.solid.middle)
        // In at the top quarter mark, out at the far bottom one, seen along an upright edge.
        val top = e.marks.first { it.across == 25 && it.up == 100 }; val low = e.marks.first { it.across == 75 && it.up == 0 }; val c = Cut(cube, e.blade(top.at, low.at)); assertEquals(6, c.straight); assertEquals(6, c.skins.size); val l = c.sides.map { it.ps[0] far it.ps[1] }; assertTrue("$l", l.max() - l.min() < 1e-6)
        // Five sides: always two pairs that run the same way, so never the even one.
        var five = 0; repeat(20000) { val k = Cut(cube, any(cube)); if (k.straight == 5) { five++; val d = k.sides.map { (it.ps[1] - it.ps[0]).dir % 180 }; val pairs = d.indices.sumOf { i -> (0 until i).count { j -> abs(d[i] - d[j]).let { minOf(it, 180 - it) } < 1e-6 } }; assertEquals(2, pairs) } }; assertTrue(five > 300) }

    @Test fun threeSidedCutsOfACubeHaveOnlySharpCorners() { repeat(5000) { val s = Shave(0.05 + r.nextDouble() * 5, 0.05 + r.nextDouble() * 5, 0.05 + r.nextDouble() * 5); assertTrue(s.biggest < 90); assertEquals(180.0, s.atA + s.atB + s.atC, 1e-6); assertEquals(s.ab2 + s.ca2 - s.bc2, 2 * s.a * s.a, 1e-9) }
        val cube = six(Form3.CUBE); repeat(4000) { val c = Cut(cube, any(cube)); if (c.straight == 3) { val p = c.sides.map { it.ps[0] }; assertTrue((0..2).all { org.navgurukul.geometry.core.geo.angle(p[(it + 2) % 3], p[it], p[(it + 1) % 3]) < 90 }) } } }

    @Test fun wiresSettle() { val b = six(Form3.CUBE); val e = Edge(b.solid.corners, 0.0, b.solid.middle); assertEquals(16, e.marks.size)
        val (p, q) = e.settle(P(-4.0, 0.1), P(4.0, -0.1), 0.4)!!; assertEquals(p.y, q.y, 1e-9); assertEquals(1.0, abs(e.blade(p, q).n.z), 1e-9)
        assertNull(e.settle(P(-4.0, 4.0), P(4.0, 4.0), 0.4)); assertNull(e.settle(P(-4.0, 2.4), P(4.0, 2.5), 0.4)?.takeIf { (a, c) -> Cut(b, e.blade(a, c)).empty })
        repeat(3000) { val a = P(r.nextDouble() * 12 - 6, r.nextDouble() * 12 - 6); val c = P(r.nextDouble() * 12 - 6, r.nextDouble() * 12 - 6); val w = e.settle(a, c, 0.4) ?: return@repeat; val bl = e.blade(w.first, w.second); assertTrue(bl.n.z >= -1e-9); assertEquals(0.0, bl.n dot e.seat.toward, 1e-9); for (x in listOf(w.first, w.second)) assertEquals(0.0, bl.side(e.place(x)), 1e-9) } }

    @Test fun rigsCarry() { repeat(400) { val a = Rig.turn(V3(r.nextDouble() - 0.5, r.nextDouble() - 0.5, r.nextDouble() - 0.5), r.nextDouble() * 360, V3(1.0, 2.0, 3.0)); val v = V3(r.nextDouble(), r.nextDouble(), r.nextDouble()); assertTrue(a.back(a.at(v)).near(v, 1e-9)); assertTrue(a.at(V3(1.0, 2.0, 3.0)).near(V3(1.0, 2.0, 3.0), 1e-9))
        val whole = a.part(1.0); assertTrue(whole.at(v).near(a.at(v), 1e-6)); assertTrue(a.part(0.0).at(v).near(v, 1e-9)); val b = Rig.shift(V3(1.0, 0.0, 0.0)); assertTrue(a.then(b).at(v).near(b.at(a.at(v)), 1e-9)) } }

    // ------------------------------------------------ drawings

    private fun shaky(ps: List<P>, size: Double, closed: Boolean = true): List<P> { val q = if (closed) ps + ps[0] else ps; val out = ArrayList<P>(); for ((a, b) in q.zipWithNext()) { val n = maxOf(2, ((a far b) / size * 40).toInt()); for (i in 0 until n) out += a + (b - a) * (i / n.toDouble()) + P(r.nextGauss() * 0.004 * size, r.nextGauss() * 0.004 * size) }; out += q.last(); return out }
    private fun Random.nextGauss(): Double { var s = 0.0; repeat(12) { s += nextDouble() }; return s - 6 }
    @Test fun drawingsAreReadBySides() { fun rate(name: String, make: () -> List<P>, ok: (Sketched) -> Boolean) { var good = 0; repeat(60) { val s = Sketched.of(listOf(shaky(make(), 200.0))); if (s != null && ok(s)) good++ }; println("DRAWN $name $good of 60"); assertTrue("$name: $good of 60", good >= 55) }
        for (n in 3..6) rate("$n sides", { regular(n, P(150, 100), 90.0, r.nextDouble() * 360) }) { it.straight == n && it.curves == 0 }
        rate("circle", { regular(60, P(150, 100), 80.0) }) { it.straight == 0 && it.curves == 1 && it.sort == Sort.CIRCLE }
        for (k in listOf(0.5, 0.62)) rate("oval $k", { regular(60, P.O, 100.0).map { P(it.x, it.y * k) }.map { org.navgurukul.geometry.core.geo.spin(it, P.O, 30.0) } }) { it.straight == 0 && it.curves == 1 && it.sort == Sort.OVAL }
        rate("arch", { listOf(P(-80, 0), P(80, 0)) + List(30) { P.polar(1.0, 180.0 * it / 29).let { q -> P(q.x * 80, q.y * 120) } }.drop(1).dropLast(1) }) { it.straight == 1 && it.curves == 1 }
        rate("two and two", { List(16) { P.polar(1.0, -60 + 120.0 * it / 15) }.map { P(it.x * 100, it.y * 60) } + List(16) { P.polar(1.0, 120 + 120.0 * it / 15) }.map { P(it.x * 100, it.y * 60) } }) { it.curves > 0 || it.straight >= 4 }
        rate("leaning box", { listOf(P(0, 0), P(100, 0), P(150, 80), P(50, 80)) }) { it.sort == Sort.FOUR }
        rate("square", { listOf(P(0, 0), P(100, 5), P(98, 104), P(-3, 100)) }) { it.sort == Sort.SQUARE } }
    /** Drawn as large as [c] would be on the paper, by a hand that shakes. */
    private fun hand(c: Cut, slip: Double = 1.0): List<List<P>> { val k = 180 / hypot(c.face.maxOf { it.x } - c.face.minOf { it.x }, c.face.maxOf { it.y } - c.face.minOf { it.y }); val f = c.face.map { it * k }; val from = r.nextInt(f.size); return listOf(shaky((f.drop(from) + f.take(from)).map { P(it.x * slip, it.y) }, 180.0)) }
    /** What the solids really open, drawn by hand, is taken as right for that cut: every sort of face, and also when it is drawn a little too wide or too narrow. */
    @Test fun trueDrawingsAreAccepted() { val n = java.util.TreeMap<Sort, IntArray>(); for (seed in listOf(33, 34, 35, 36, 37, 38)) { r = Random(seed); val cuts = java.util.TreeMap<Sort, MutableList<Cut>>(); repeat(1500) { val c = (Make.one(Make.SHAPE, r, World()).task as Task.Shape).cut; cuts.getOrPut(c.sort) { ArrayList() } += c }
            for ((sort, all) in cuts) for (it in 0 until 120) { val c = all[it % all.size]; val s = Sketched.of(hand(c, if (sort == Sort.CIRCLE || it % 3 > 0) 1.0 else if (it % 2 == 0) 1.15 else 0.87)); val a = n.getOrPut(sort) { IntArray(2) }; a[0]++; if (s != null && s.fits(c)) a[1]++ else println("MISS $seed $sort ${"%.2f".format(Cut.stretch(c.face))} read ${s?.sum} long ${s?.long} lean ${s?.lean} sides ${c.sides.map { x -> "%.1f".format(x.ps.zipWithNext { u, v -> u far v }.sum()) }}") } }
        r = Random(33); println("ACCEPTED ${n.map { "${it.key} ${it.value[1]} of ${it.value[0]}" }}"); assertEquals(10, n.size); for ((s, a) in n) assertTrue("$s ${a[1]} of ${a[0]}", a[1] >= 0.98 * a[0]) }
    /** A hurried finger: sides that bow, corners a little off and rounded, ends that do not quite meet. */
    private fun hurried(face: List<P>, corners: List<Int>): List<List<P>> { val k = 180 / hypot(face.maxOf { it.x } - face.minOf { it.x }, face.maxOf { it.y } - face.minOf { it.y }); val n = face.size; val nudge = corners.associateWith { P(r.nextGauss() * 1.8, r.nextGauss() * 1.8) }
        val q = ArrayList<P>(); val cs = corners.ifEmpty { listOf(0) }; for ((c, a) in cs.withIndex()) { val b = if (c + 1 < cs.size) cs[c + 1] else cs[0] + n; val side = (a..b).map { face[it % n] * k }; val long = side.zipWithNext { u, v -> u far v }.sum(); val bow = r.nextGauss() * 0.012 * long; val m = maxOf(6, (long / 4).toInt()); val na = nudge[a % n] ?: P.O; val nb = nudge[b % n] ?: P.O; val across = (side.last() - side.first()).let { if (it.len < 1) P.O else it.left.unit }
            for (i in 0 until m) { val s = i / m.toDouble(); var go = s * long; var j = 0; while (j < side.size - 2 && go > (side[j] far side[j + 1])) { go -= side[j] far side[j + 1]; j++ }; val on = side[j] + (side[j + 1] - side[j]) * (go / (side[j] far side[j + 1]).coerceAtLeast(1e-9)).coerceIn(0.0, 1.0); q += on + na * (1 - s) + nb * s + across * (4 * s * (1 - s) * bow) + P(r.nextGauss() * 0.35, r.nextGauss() * 0.35) } }
        val soft = q.indices.map { i -> (q[(i + q.size - 1) % q.size] + q[i] * 2.0 + q[(i + 1) % q.size]) * 0.25 }; val from = r.nextInt(q.size); val turned = soft.drop(from) + soft.take(from); val gap = r.nextInt(-2, 3); return listOf(if (gap < 0) turned.dropLast(-gap) else turned + turned.take(gap)) }
    @Test fun hurriedDrawingsAreAccepted() { val n = java.util.TreeMap<Sort, IntArray>(); for (seed in listOf(51, 52, 53)) { r = Random(seed); val cuts = java.util.TreeMap<Sort, MutableList<Cut>>(); repeat(1500) { val c = (Make.one(Make.SHAPE, r, World()).task as Task.Shape).cut; cuts.getOrPut(c.sort) { ArrayList() } += c }
            for ((sort, all) in cuts) for (it in 0 until 150) { val c = all[it % all.size]; val corners = if (c.curves == 0) c.face.indices.toList() else c.sides.filter { s -> s.straight }.flatMap { s -> listOf(s.ps.first(), s.ps.last()).map { p -> c.face.indices.minByOrNull { i -> c.face[i] far p }!! } }.distinct().sorted(); val s = Sketched.of(hurried(c.face, corners)); val a = n.getOrPut(sort) { IntArray(2) }; a[0]++; if (s != null && s.fits(c)) a[1]++ else println("MISS hurried $seed $sort ${"%.2f".format(Cut.stretch(c.face))} read ${s?.sum} long ${s?.long} lean ${s?.lean} sides ${c.sides.map { x -> "%.1f".format(x.ps.zipWithNext { u, v -> u far v }.sum()) }}") } }
        r = Random(33); println("ACCEPTED hurried ${n.map { "${it.key} ${it.value[1]} of ${it.value[0]}" }}"); for ((s, a) in n) assertTrue("$s ${a[1]} of ${a[0]}", a[1] >= 0.95 * a[0]) }
    /** Another shape is never taken for the face, however kindly a line is read. */
    @Test fun falseDrawingsAreNotAccepted() { var n = 0; val bad = HashMap<String, Int>(); val squares = setOf(Sort.SQUARE, Sort.LONG)
        for (seed in listOf(33, 44, 55)) { r = Random(seed); repeat(700) { val c = (Make.one(Make.SHAPE, r, World()).task as Task.Shape).cut; for (s in Page.SORTS + Sort.FOUR) { if (s == c.sort || s in squares && c.sort in squares) continue; val ps = Outlines.plain(s); val k = 180 / hypot(ps.maxOf { it.x } - ps.minOf { it.x }, ps.maxOf { it.y } - ps.minOf { it.y }); val turn = r.nextDouble() * 360
            val d = Sketched.of(listOf(shaky(ps.map { org.navgurukul.geometry.core.geo.spin(it * k, P.O, turn) }, 180.0))) ?: continue; n++; if (d.fits(c)) bad.merge("$s for ${c.sort}", 1, Int::plus) } } }
        r = Random(33); println("FALSE $bad of $n"); assertTrue("$bad of $n", bad.values.sum() <= n / 400) }
    /** Picking the right outline is right, and picking another one is not. */
    @Test fun pickedOutlinesAreRead() { repeat(500) { val q = Make.one(Make.SHAPE, r, World()); val t = q.task as Task.Shape; val four = Outlines.four(t.cut, t.body.form, t.view, r); assertEquals(four.map { it.sort }.toString(), 4, four.map { it.sort }.toSet().size); for (o in four) assertEquals("${o.sort} for ${t.cut.sort}", o.sort == t.cut.sort, o.read.fits(t.cut)) } }

    // ------------------------------------------------ problems

    @Test fun problemsAreTrue() { val seen = HashMap<String, Int>(); repeat(4000) { i -> val q = if (i % 2 == 0) Make.one(Make.FAMILIES.random(r), r, World()) else Make.near(r, r.nextDouble(), World()); seen.merge(q.family, 1, Int::plus); assertTrue(q.say.isNotBlank() && q.why.isNotBlank() && q.nudges.size == 3); assertTrue(q.say, q.say.length < 125)
        assertTrue(q.bugAnswers.values.none { it == q.answer })
        when (val t = q.task) { is Task.Shape -> { assertEquals(t.cut.sort.word, q.answer); assertTrue(t.cut.sort != Sort.NONE) }
            is Task.Count -> { assertEquals(t.cut.straight.toString(), q.answer); assertEquals(0, t.cut.curves); assertTrue("${t.cut.straight}", t.cut.straight in 3..8); assertTrue(t.cut.sides.all { (it.ps[0] far it.ps[1]) > 0.59 }) }
            is Task.Width -> { val w = Cut(t.body, Blade.level(t.z)).face.let { f -> f.maxOf { it.x } - f.minOf { it.x } }; assertEquals("${t.body} ${t.z}", w, q.answer.toDouble(), 0.02 * w); if (Bug.SAME in q.bugAnswers) assertEquals(t.body.w, q.bugAnswers.getValue(Bug.SAME).toDouble(), 1e-9) }
            is Task.CanIt -> assertEquals(if (t.sort in Gives.of(t.body)) "yes" else "never", q.answer)
            is Task.Whose -> assertTrue(t.hidden.word in q.answer.split(","))
            is Task.Spin -> { val s = t.flag.solid; val wide = s.corners.maxOf { hypot(it.x, it.y) } * 2; if (t.ask == Task.What.WIDE) assertEquals(wide, q.answer.toDouble(), 1e-9); if (t.ask == Task.What.HOLE) assertEquals(s.corners.minOf { hypot(it.x, it.y) } * 2, q.answer.toDouble(), 1e-9); if (t.ask == Task.What.WHICH) assertEquals(when (q.answer) { "a can with a hole" -> "pipe"; "a full can" -> "cylinder"; else -> "cone" }, s.name) } } }
        println("FAMILIES $seen"); assertEquals(Make.FAMILIES.toSet(), seen.keys) }
    /** Which solids fit a glow, by cutting solids of many sizes. */
    @Test fun whoFitsIsTrue() { val sizes = Body.SIX.flatMap { b -> listOf(3.0, 4.0, 5.0, 6.0, 8.0).flatMap { w -> if (b.form == Form3.BALL || b.form == Form3.CUBE) listOf(Body(b.form, w)) else listOf(w, 1.5 * w, 1.6 * w).map { Body(b.form, w, it) } + if (b.form == Form3.WEDGE) listOf(Body(b.form, w, w * 2 / 3)) else emptyList() } }
        for (h in Body.SIX) for (g in listOf(Task.Glow.LEVEL, Task.Glow.UPRIGHT, Task.Glow.BOTH)) { val t = Make.whose(h.form, g).task as Task.Whose
            val can = sizes.filter { b -> val low = (1..7).any { Cut(b, Blade.level(b.high * it / 8)).sort == t.sort }; val up = (if (g == Task.Glow.BOTH) t.upright!! else t.sort).let { want -> (0 until 24).any { a -> val n = V3(cos(a * PI / 12), sin(a * PI / 12), 0.0); val c = Cut(b, Blade(V3.O, n)); val s = c.sort; if (b.form == Form3.CUBE && s == Sort.LONG) Cut.stretch(c.face) > 2.2 && want == Sort.LONG else s == want } }
                when (g) { Task.Glow.LEVEL -> low; Task.Glow.UPRIGHT -> up; else -> low && up } }.map { it.form }.toSet()
            assertEquals("${h.form} $g", Make.fits(t).toSet(), can) }
        // With sizes free: tried by cutting short and tall ones of every kind. Only a cube has six sides to give, and only a can two straight and two curved.
        for (s in Page.SORTS + Sort.FOUR + Sort.TWO) { val can = Body.SIX.map { it.form }.filter { f -> (if (f == Form3.CUBE || f == Form3.BALL) listOf(Body(f, 5.0)) else listOf(Body(f, 5.0, 8.0), Body(f, 5.0, 5.0), Body(f, 7.0, 4.0))).any { b -> Make.way(b, s) != null || (1..1500).any { Cut(b, any(b)).sort == s } } }; assertEquals("$s", can, Make.anySize(s)) }
        assertEquals(listOf(Form3.CUBE), Make.anySize(Sort.SIX)); assertEquals(listOf(Form3.CAN), Make.anySize(Sort.TWO))
        // The long rectangle that glows is 8 by 5: longer than any upright cut through the middle of a cube, which is at most root two.
        assertTrue(8.0 / 5 > sqrt(2.0) + 0.1)
        // One level and one upright cut tell all six apart.
        assertEquals(6, Body.SIX.map { Make.whose(it.form, Task.Glow.BOTH).answer }.toSet().size) }
    /** What is said about a wrong pick is so: a cube cut upright is never taller than wide, and the rest never open that shape through their middle. */
    @Test fun whatIsSaidOfAWrongPick() { val cube = six(Form3.CUBE); for (a in 0 until 72) { val f = Cut(cube, Blade(V3.O, V3(cos(a * PI / 36), sin(a * PI / 36), 0.0))).face; val tall = f.maxOf { cube.solid.middle.z * 0 + it.y } - f.minOf { it.y }; val wide = f.maxOf { it.x } - f.minOf { it.x }; assertTrue(minOf(tall, wide) > 4.999 && maxOf(tall, wide) < 7.08) }
        for (h in Body.SIX) for (g in listOf(Task.Glow.UPRIGHT, Task.Glow.BOTH)) { val t = Make.whose(h.form, g).task as Task.Whose; val s = t.upright ?: t.sort; for (f in Body.SIX.map { it.form } - Make.fits(t).toSet()) if (g == Task.Glow.UPRIGHT) { val say = notUpright(f, s); assertTrue(say, say.length < 60 && (f != Form3.CUBE || s != Sort.LONG || "taller" in say)) } }
        for (a in Body.SIX) for (b in Body.SIX) assertTrue(whyThis(a.form, b.form), whyThis(a.form, b.form).count { it == '.' } <= 2 && whyThis(a.form, b.form).length < 95) }
    /** A cone is called tall or flat by its whole width, which is twice the flag's. */
    @Test fun conesByTheirWholeWidth() { assertEquals("a flat cone", Make.sweeps(Flag.tri(4.0, 5.0))); assertEquals("a tall cone", Make.sweeps(Flag.tri(2.0, 5.0))); val seen = HashSet<String>()
        repeat(200) { val f = Make.plainCone(r); val name = Make.sweeps(f); seen += name; assertTrue("${f.across} by ${f.tall}", if (name == "a flat cone") f.across >= 1.6 * f.tall else f.tall > 1.1 * f.across) }; assertEquals(2, seen.size) }
    /** The reason given for a face names what was really cut. */
    @Test fun reasonsNameTheRightSolid() { for (b in listOf(six(Form3.CONE), six(Form3.CAN))) { val q = Make.shape(b, Make.upright(b), View3(20.0, 20.0)); assertTrue(q.why, b.form.word in q.why && (if (b.form == Form3.CONE) "can " else "cone") !in q.why) }
        repeat(600) { val q = Make.one(Make.SHAPE, r, World()); val t = q.task as Task.Shape; val c = t.cut; if (c.curves == 0) assertTrue(q.why, "curve" !in q.why); if (c.curves > 0) assertTrue(q.why, "curve" in q.why); if (c.straight == 4 && c.sort != Sort.FOUR) assertTrue(q.why, "not square" !in q.why) } }
    /** A slice nobody could tell from the plate's is right, whatever the eye is thought to be worth. */
    @Test fun slicesThatLookTheSame() { assertTrue(same(Veg.OKRA, 10.0, 0.0)); assertTrue(same(Veg.LOTUS, 84.0, 90.0)); assertTrue(same(Veg.CARROT, 60.0, 57.0)); assertTrue(!same(Veg.CARROT, 45.0, 57.0)); assertTrue(!same(Veg.OKRA, 30.0, 0.0)); assertTrue(!same(Veg.LOTUS, 60.0, 90.0)); assertTrue(!same(Veg.CARROT, 0.0, 57.0)) }
    @Test fun typedLengths() { val q = Make.width(Body(Form3.CONE, 6.0, 8.0), 4.0, true); assertEquals("3", q.answer); assertEquals("3" to true, Make.read(q, "3")); assertEquals("3" to true, Make.read(q, "6/2")); assertEquals("6" to false, Make.read(q, "6")); assertNull(Make.read(q, "3+")); assertEquals("6", q.bugAnswers[Bug.SAME]) }

    // ------------------------------------------------ box, flags, pots

    @Test fun roundTheBox() { repeat(2000) { val l = Lap(1.0 + r.nextInt(7), 1.0 + r.nextInt(7), 1.0 + r.nextInt(7)); val want = when { l.d > 8 + 1e-9 -> 5; l.d < -1e-9 -> 5; l.d == 8.0 || l.d == 0.0 -> 4; else -> 4 }; assertEquals("${l.heights}", want, l.cut.straight)
        if (want == 4 && l.d in 0.0..8.0) { val f = l.cut.sides.map { it.ps[1] - it.ps[0] }; assertTrue((f[0] + f[2]).len < 1e-6 && (f[1] + f[3]).len < 1e-6) } }
        assertEquals(6.0, Lap(5.0, 3.0, 4.0).d, 0.0); assertEquals(9.0, Lap(7.0, 3.0, 5.0).d, 0.0); assertEquals(5, Lap(7.0, 3.0, 5.0).cut.straight); assertEquals(6, Lap(4.0, 10.0, 4.0).cut.straight) }
    @Test fun flagsAndPots() { assertEquals(6.0, Flag.rect(3.0, 5.0).across, 0.0); assertEquals(8.0, Flag.rect(3.0, 5.0, 1.0).across, 0.0); assertEquals(2.0, Flag.rect(3.0, 5.0, 1.0).hole, 0.0); assertEquals("cone", Flag.tri(3.0, 4.0).solid.name)
        repeat(300) { val pot = Make.pot(r); val line = pot.ps.filter { it.x > 0 }.sortedBy { it.y }; val real = listOf(P(0.0, 0.0)) + pot.ps.drop(1).dropLast(1) + P(0.0, pot.tall); val f = PotFit(pot, real); assertTrue("${pot.ps}", f.good(0.4)); val twice = PotFit(pot, real.map { P(it.x * 2, it.y) }); assertTrue(!twice.good(0.4) && twice.doubled && !f.doubled); assertTrue(line.isNotEmpty()); assertTrue(!PotFit(pot, real.map { P(it.x + if (it.x > 0) 1.4 else 0.0, it.y) }).good(0.4)) } }

    // ------------------------------------------------ what the scenes say

    /** The two pieces of a cube whose cut has five sides, and the bar whose cut has seven. */
    @Test fun piecesAndSevens() { val cube = six(Form3.CUBE); val (a, b) = cube.solid.split(FIVED.blade); assertEquals(5, FIVED.straight); assertEquals(listOf(6, 7), listOf(a!!.faceCount, b!!.faceCount).sorted()); assertEquals(2, alikePairs(FIVED.sides.map { it.ps[0] }).size)
        // Whatever five-sided cut: five faces are shared, one is whole, and each piece has the new face too.
        var n = 0; repeat(6000) { val c = Cut(cube, any(cube)); if (c.straight == 5 && c.sides.all { (it.ps[0] far it.ps[1]) > 0.05 }) { n++; val (x, y) = cube.solid.split(c.blade); assertEquals(listOf(6, 7), listOf(x!!.faceCount, y!!.faceCount).sorted()) } }; assertTrue(n > 60)
        val bar = Slip.BAR.body; assertEquals(8, bar.solid.faceCount); assertEquals(7, Cut(bar, SEVENTH).straight); repeat(8000) { assertTrue(Cut(cube, any(cube)).straight <= 6) }
        // The even five has no two sides that run the same way.
        assertEquals(0, alikePairs(regular(5, P.O, 3.0)).size) }
    @Test fun everyShapeInTheTableHasABlade() { for (b in Body.SIX) for (s in Gives.of(b)) { val bl = Make.way(b, s); assertNotNull("${b.form} $s", bl); assertEquals("${b.form}", s, Cut(b, bl!!).sort) }; assertEquals(6, Cut(Body(Form3.BOX, 6.0, 4.5, 5.0), Make.way(Body(Form3.BOX, 6.0, 4.5, 5.0), Sort.SIX)!!).straight) }
    /** The edge of the light: the wall really cuts the cone there, and it is never a V. */
    @Test fun lightOnTheWall() { val off = 0.2; val steep = 1.1; for (i in -50..50) { val x = i / 50.0; val z = WallLine.edge(x, off, steep) + off * steep; assertEquals("on the cone", z / steep, hypot(off, x), 1e-9) }
        // Nearest the lamp it is level: a V would climb at once.
        assertTrue(WallLine.edge(0.01, off, steep) / 0.01 < 0.05)
        fun line(k: String, lamp: Double) = (0..60).map { val u = it / 60.0; P(u * 400, WallLine.shape(k, u - lamp) * 400) }
            var n = 0
        repeat(400) { val lamp = 0.42 + r.nextDouble() * 0.16; val a = r.nextDouble() * 0.12; val b = 0.88 + r.nextDouble() * 0.12; for (k in listOf(WallLine.CURVE, WallLine.V, WallLine.FLAT, WallLine.HILL)) { val hand = line(k, lamp).filter { it.x / 400 in a..b }.map { it + P(r.nextGauss() * 1.6, r.nextGauss() * 1.6) }; val got = WallLine.read(hand, lamp * 400, 400.0); if (got == k) n++; if (k == WallLine.CURVE) assertTrue("a true curve is never called a V or flat: $got", got != WallLine.V && got != WallLine.FLAT); if (k == WallLine.V) assertTrue("a V is never taken as the curve: $got", got != WallLine.CURVE) } }
        println("WALL $n of 1600"); assertTrue(n > 1500)
        // Other honest drawings of the truth: a deep bowl, a shallow one, half an oval.
        for (f in listOf<(Double) -> Double>({ it * it * 2.4 }, { it * it * 0.9 }, { 0.5 - sqrt(maxOf(0.0, 0.25 - it * it)) }, { WallLine.edge(it, 0.35, 1.4) })) assertEquals(WallLine.CURVE, WallLine.read((0..60).map { val u = 0.04 + it * 0.92 / 60; P(u * 400, f(u - 0.5) * 400) }, 200.0, 400.0))
        assertNull(WallLine.read(listOf(P(100, 10), P(120, 30), P(140, 10)), 200.0, 400.0)) }
    @Test fun pilesOfTheSameCircle() { for (h in Heap.entries) { val w = (0..20).map { h.wide(it / 20.0) }; assertEquals(h.word, h == Heap.POINTED, w.max() - w.min() > 1e-9); assertTrue(w.min() > 0) }; assertTrue((0..20).any { abs(Heap.LEANING.slid(it / 20.0)) > 0.1 }) }

    // ------------------------------------------------ the game

    @Test fun pagesHaveOneSharing() { val n = (3..6).associateWith { Page.all(it).size }; println("PAGES $n, sized ${Page.sized(4).size} and ${Page.sized(5).size}, alike ${Page.alike(5).size}"); assertTrue(n.values.all { it > 0 })
        for (step in 0..6) repeat(150) { val p = Page.make(r, step); assertEquals(1, p.ways.size); assertEquals(p.potatoes.size, p.orders.size); assertTrue(p.hope(p.potatoes.indices.toList(), p.orders.indices.toList())); val w = p.ways[0]; assertTrue(p.potatoes.indices.all { Page.can(p.potatoes[it], p.orders[w[it]]) }); assertTrue("some usual shape must mislead", p.greedy() > 0) }
        // The page worked out in the design.
        val page = Page(listOf(Form3.CUBE, Form3.TENT, Form3.CONE, Form3.CAN, Form3.BALL).map(::six), listOf(Sort.CIRCLE, Sort.OVAL, Sort.TRIANGLE, Sort.SQUARE, Sort.SIX).map { Order(it) }); assertEquals(listOf(listOf(4, 3, 2, 1, 0)), page.ways) }
    /** Every order of every page can really be cut with a wire between two marks, with the block turned in steps of 15 degrees. */
    @Test fun everyOrderCanBeCut() { val need = HashSet<Pair<Body, Order>>(); for (p in (3..6).flatMap { Page.all(it) } + Page.sized(4) + Page.sized(5) + Page.alike(5)) p.potatoes.forEachIndexed { i, b -> need += b to p.orders[p.ways[0][i]] }; println("NEED ${need.size}")
        for ((b, o) in need) assertNotNull("$b $o", cutFor(b, o)) }
}
/** Two marks and a turn that serve an order. */
internal fun cutFor(b: Body, o: Order): Triple<Double, Mark, Mark>? { for (t in listOf(0.0, 45.0, 30.0, 15.0, 60.0, 90.0)) { val e = Edge(b.solid.corners, t, b.solid.middle); for (p in e.marks) for (q in e.marks) if (p !== q) { val (u, v) = e.settle(p.at, q.at, 0.01) ?: continue; val c = Cut(b, e.blade(u, v)); if (!c.empty && Page.meets(c, o)) return Triple(t, p, q) } }; return null }
