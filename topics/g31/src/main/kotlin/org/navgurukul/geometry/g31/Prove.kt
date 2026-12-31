package org.navgurukul.geometry.g31

import org.navgurukul.geometry.core.geo.centroid
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.gap
import org.navgurukul.geometry.core.geo.inside
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.side
import kotlin.math.abs
import kotlin.math.sqrt

// Three tasks nobody has practised here: dosas on a hot plate, three endless roads, and a field's fence. No hints.

internal object Proofs { const val DOSAS = "dosas"; const val ROADS = "roads"; const val FENCE = "fence"; /** The dosas lean on Pythagoras, so they wait for g22. */ fun of(stage: Stage) = (listOf(ROADS, FENCE) + if (stage.knows("g22")) listOf(DOSAS, DOSAS) else emptyList()).random(stage.rng)
    fun roads(answer: String = "4") = Q("widest-round", 0.75, answer, mapOf(Bug.SIDE to "1"), Task.Pieces(emptyList()), 3, 0.05)
        fun fence() = Q("three-fair", 0.70, "90°", emptyMap(), Task.Pieces(emptyList()), 3, 0.1)
        fun dosas() = Q("how-many", 0.75, "straight, 5 cm", emptyMap(), Task.Pieces(emptyList()), 3, 0.03)
    /** The four places that are equally far from three straight, endless roads: inside, and beyond each side. */
    fun four(ps: List<P>): List<Circle> { val i = inside(ps[0], ps[1], ps[2]); fun out(k: Int): Circle { val b = ps[(k + 1) % 3]; val c = ps[(k + 2) % 3]; val p = beyond(ps[k], b, c); return Circle(p, gap(p, b, c)) }; return listOf(i) + (0..2).map(::out) }
    /** The place in front of corner [a], beyond the side bc: on a's halving line and on the outer halving line at b. */
    private fun beyond(a: P, b: P, c: P): P { val outer = halving(c, b, b + (b - a)); return meet(a, halving(b, a, c), b, outer)!! } }

@Composable internal fun Proof(stage: Stage) { val which = remember { Proofs.of(stage) }; LaunchedEffect(Unit) { stage.asked() }; when (which) { Proofs.DOSAS -> Dosas(stage); Proofs.ROADS -> EndlessRoads(stage); else -> OnTheFence(stage) } }

/** Every place equally far from three endless roads. Flags stay exactly where they are put. */
@Composable private fun EndlessRoads(stage: Stage) { val base = remember { listOf(P(0, 0), P(10, 0), P(5.0 + stage.rng.nextDouble(-0.7, 0.7), 8.6 + stage.rng.nextDouble(-0.5, 0.5))) }; val v = remember { posed(stage, base) }; val ps = remember { base.map(v.f) }; val four = remember { Proofs.four(ps) }; val span = remember { spanOf(four.map { it.c } + ps, 2.2) }; var flags by remember { mutableStateOf(listOf<P>()) }; var given by remember { mutableStateOf<String?>(null) }; val run = rememberRun(given, stage.still, 1500); val sound = LocalSounds.current; val open = given == null
    fun put(p: P) { val i = flags.indices.minByOrNull { flags[it] far p }; flags = if (i != null && (flags[i] far p) < 1.6) flags - flags[i] else if (flags.size < 6) flags + p else flags; sound.pop() }
    fun commit() { val hit = four.count { c -> flags.any { (it far c.c) < 1.7 } }; val more = flags.count { f -> four.none { (it.c far f) < 1.7 } }; val g = if (more == 0) "$hit" else "$hit, and $more elsewhere"; given = g; stage.answered(Proofs.roads(), g, guess = 0.05, look = v.look, stage = 3); if (g == "4") sound.good() else sound.thud() }
    val got = given; Place(Airs.map, if (open) "Three endless roads. Mark 'every' place equally far from them all." else "'Four': one inside, and one beyond each side.", if (open) "Tap a flag again to take it away." else if (got == "4") "You had them all." else if (got == "1") "There are more, across the 'other' roads." else "A ring round each touches all three roads.", back = { country() }, pad = { if (open) { Note(if (flags.size == 1) "1 flag" else "${flags.size} flags"); Go("That is all", flags.isNotEmpty()) { commit() } } else Go("Go on") { stage.done() } }) {
        Plane(span, "prove", "Three straight roads that cross each other", open, pad = 12, onDown = { open }, onUp = { p, tapped -> if (tapped) put(p) }, spots = { plot -> if (open) { four.forEachIndexed { i, c -> QuietSpot(if (i == 0) "Inside" else "Beyond side $i", plot.at(c.c)) { put(c.c) } }; ps.forEachIndexed { i, p -> val q = span.keep(p + (p - centroid(ps)).unit * 3.0); QuietSpot("Beyond crossing ${i + 1}", plot.at(q)) { put(q) }; val e = mid(p, ps[(i + 1) % 3]); QuietSpot("On road ${i + 1}", plot.at(e)) { put(e) } } } }) { plot -> for (i in 0..2) { val a = ps[i]; val u = (ps[(i + 1) % 3] - a).unit * 60.0; road(plot, a - u, a + u) }; if (!open) for (c in four) { ring(plot, Circle(c.c, c.r * run.value), RED2, 3.dp, RED2.copy(alpha = 0.14f)); if (run.value >= 1f) for (i in 0..2) side(plot, c.c, foot(c.c, ps[i], ps[(i + 1) % 3]), Airs.map.ink, 2.dp) }; for (f in flags) pin(plot.at(f)) } } }
private val RED2 = Airs.map.go

/** You stand halfway along a fence. Where can the third corner be, and how wide is it there? The fence runs more up than across, so that the field fills a tall screen. */
@Composable private fun OnTheFence(stage: Stage) { val base = remember { listOf(P(-10, 0), P(10, 0)) }; val v = remember { val t = (if (stage.rng.nextBoolean()) 1 else -1) * stage.rng.nextDouble(48.0, 80.0); val f = { p: P -> P.polar(p.len, p.dir + t) }; Posed(f, Look.of(base.map(f), closed = false)) }; val a = v.f(base[0]); val b = v.f(base[1]); val you = mid(a, b); val n = remember { (b - a).left.unit }; val u = (b - a).unit; var c by remember { mutableStateOf(you + n * 4.5 + u * 5.0) }; var held by remember { mutableStateOf(false) }; var past by remember { mutableStateOf(listOf<P>()) }; var step by remember { mutableIntStateOf(0) }; var deg by remember { mutableDoubleStateOf(48.0) }; var given by remember { mutableStateOf<String?>(null) }; val pull = remember { Pull() }; val sound = LocalSounds.current; val span = remember { val r = listOf(a, b, you + n * 13.0); spanOf(r, 2.2) }; var note by remember { mutableStateOf("") }; val run = rememberRun(given, stage.still, 1200); var moved by remember { mutableStateOf(false) }
    fun put(p: P) { val h = (p - you) dot n; val w = (p - you) dot u; c = span.keep(you + u * w + n * h.coerceIn(1.0, 14.0)); moved = true; note = "" }
    fun check() { val r = you far c; if (abs(r - 10) <= minOf(1.4, stage.slack(Sense.LENGTH, 10.0))) { val q = you + (c - you).unit * 10.0; if (past.any { it far q < 5 }) { note = "That is close to your first place. Find one further along."; return }; past = past + q; sound.pop(); moved = false; if (past.size == 2) step = 1 else c = you + n * 5.0 - u * (((q - you) dot u).let { if (it >= 0) 6.0 else -6.0 }) } else { sound.thud(); note = if (r < 10) "C is 'nearer' to you than A and B are." else "C is 'further' from you than A and B are." } }
    fun commit() { val near = stage.estimated(Sense.ANGLE, deg, 90.0); val g = if (near) "90°" else "${kotlin.math.round(deg).toInt()}°"; given = g; stage.answered(Proofs.fence(), g, guess = 0.1, look = v.look, stage = 3); if (near) sound.good() else sound.thud() }
    val done = given != null; Place(Airs.fair, if (done) "Always '90°'. If halfway along AB is fair to all three, C is 'square'." else if (step == 1) "Both work. How 'wide' is corner C every time? Open the arms to show." else note.ifEmpty { if (past.isEmpty()) "You stand 'halfway' along a fence. Pull corner C until you are equally far from 'all three' corners." else "Yes, that fits. Find 'another' place for C, well away from it." }, if (done) (if (given == "90°") "You showed it without measuring." else "Look at both of your fields.") else "", pad = { if (done) Go("Go on") { stage.done() } else if (step == 0) { Reach { Nudge("Corner C") { d -> put(c + d * 1.0) }; Go("Here", moved) { check() } } } else Reach { Pick("−", says = "Close the arms a little") { deg = (deg - 6).coerceIn(10.0, 170.0); moved = true }; Pick("+", says = "Open the arms a little") { deg = (deg + 6).coerceIn(10.0, 170.0); moved = true }; Go("This wide", moved) { commit() } } }) {
        val at = you + n * 0.8; val mouth = n.dir
        Plane(span, "prove", if (step == 0) "A field with corners A, B and C. You stand on the fence between A and B." else "Two arms that open", step * 2 + if (done) 1 else 0, pad = 16, onDown = { p -> if (step == 0 && pull.take(p, c, 3.5)) held = true; !done }, onMove = { p, _ -> if (step == 0) { if (pull.on) put(p + pull.off) } else if ((p far at) > 1.5) { val half = abs(org.navgurukul.geometry.core.geo.norm((p - at).dir - mouth).let { if (it > 180) it - 360 else it }); deg = (half * 2).coerceIn(10.0, 170.0); moved = true } }, onUp = { p, tapped -> held = false; if (step == 0 && tapped && !pull.on) put(p); pull.on = false },
            spots = { plot -> if (step == 0) for ((s, w) in listOf("C up on the left" to 128.0, "C up on the right" to 52.0)) QuietSpot(s, plot.at(you + u * (10 * kotlin.math.cos(w * Math.PI / 180)) + n * (10 * kotlin.math.sin(w * Math.PI / 180)))) { put(you + u * (10 * kotlin.math.cos(w * Math.PI / 180)) + n * (10 * kotlin.math.sin(w * Math.PI / 180))) } },
            tags = { if (step == 0) listOf(name("A", a, FAIR, 20f), name("B", b, FAIR, 20f), name("C", c, Airs.fair.glow, 20f), near("you", you, if (n.y < 0) 90.0 else -90.0, FAIR, 17f)) else if (done) listOf(name("A", a, FAIR, 20f), name("B", b, FAIR, 20f)) else emptyList() }) { plot ->
            if (step == 0 || done) { for (q in past) fence(plot, a, b, q, 0.6f); if (step == 0) { fence(plot, a, b, c, 1f); for (e in listOf(a, b, c)) side(plot, you, e, Color.White.copy(alpha = 0.9f), 2.5.dp, dash = true) }; if (done) { ring(plot, Circle(you, 10.0), Airs.fair.glow, 2.5.dp, dash = true); for (q in past) { corner(plot, a, q, b, Airs.fair.glow, fill = false); side(plot, you, q, Color.White, 2.5.dp) } } }
            if (step == 0) dot(plot, c, Airs.fair.glow, grip = !held, ground = Color.White); if (step == 1 && !done) { for (s in listOf(-1, 1)) { val e = at + P.polar(12.0, mouth + s * deg / 2); side(plot, at, e, Color(0xFF7A5230), 9.dp); side(plot, at, e, Color(0xFFD39A5A), 5.dp); dot(plot, e, Airs.fair.glow, 7.dp) }; dot(plot, at, Color(0xFF7A5230), 7.dp) } else if (step == 0 || done) pinned(plot, you) } } }
private val FAIR = Airs.fair.ink
private fun DrawScope.fence(plot: Plot, a: P, b: P, c: P, k: Float) { drawPath(trace(plot, listOf(a, b, c)), Color(0xFF8FC157).copy(alpha = 0.65f * k)); for ((p, q) in listOf(a to b, b to c, c to a)) { side(plot, p, q, Color(0xFF7A5230).copy(alpha = k), 4.dp) } }

// ---------------------------------------------------------------- two dosas

private val TAWA = Air(Color(0xFF3B3A3F), Color(0xFF242328), Color(0xFFFFF4E2), Color(0xFFFFC879), Color(0xFFFFB347), Color(0xFF2B1A08), Color(0xFFFFF4E2), Color(0xFF3A2A1A), Color(0xFFFFE0AE), Color(0xFF8C8073), true)
/** How many centimetres wider the dosa that landed sooner is, all the way round. */
private const val AHEAD = 4.0
private val BATTER = Color(0xFFF6E3BF); private val CRISP = Color(0xFFC98A3D)
/** The edge where two spreading rounds meet, when one is [ahead] cm wider than the other: every place P with PA − PD = [ahead]. Straight when they are even. */
internal fun edgeOf(half: Double, ahead: Double, up: Double): P { val h = ahead / 2; if (abs(h) < 1e-9) return P(0.0, up); val k = sqrt(half * half - h * h); return P(h * sqrt(1 + up * up / (k * k)), up) }
@Composable private fun Dosas(stage: Stage) { val v = remember { posed(stage, listOf(P(-6, 0), P(6, 0)), closed = false) }; val f = v.f; val a = f(P(-6, 0)); val d = f(P(6, 0)); var one by remember { mutableStateOf(P(-2.0, 5.0)) }; var two by remember { mutableStateOf(P(3.0, -4.0)) }; var which by remember { mutableIntStateOf(0) }; var step by remember { mutableIntStateOf(0) } // 0 lay the edge, 1 see it, 2 bend it, 3 see that
    var moved by remember { mutableStateOf(false) }; var ok by remember { mutableStateOf(false) }; var bend by remember { mutableDoubleStateOf(0.0) }; var grab by remember { mutableIntStateOf(0) }; val run = rememberRun(if (step == 1 || step == 3) step else null, stage.still, 2200); val span = remember { spanOf(listOf(a, d), 9.2) }; val sound = LocalSounds.current; val o = f(P.O); val ux = (d - a).unit; val uy = ux.left; fun back(p: P) = P((p - o) dot ux, (p - o) dot uy)
        fun half(x: Double) = kotlin.math.round(x * 2) / 2
    fun put(i: Int, p: P) { val q = P(half(p.x.coerceIn(-6.0, 6.0)), half(p.y.coerceIn(-6.5, 6.5))); if (i == 0) one = q else two = q; which = i; moved = true }; val long = one far two; val lie = Look.of(listOf(a, d), closed = false)
    fun commit() { val m = mid(one, two); val lean = abs(abs((one - two).dir % 180) - 90); val straight = abs(m.x) <= 0.8 && abs(m.y) <= 0.8 && lean <= 9; ok = straight && abs(long - 5) <= 0.6; stage.answered(Proofs.dosas(), if (ok) "straight, 5 cm" else if (straight) "straight, ${num(long)} cm" else "slanting, ${num(long)} cm", guess = 0.03, look = lie, stage = 3); if (ok) sound.good() else sound.thud(); step = 1; moved = false }
    Place(TAWA, when (step) { 0 -> "Two equal drops of batter spread equally fast. Lay the 'edge' where they meet."; 1 -> "Straight, square-on and halfway: '5 cm' long."; 2 -> "Now dosa A landed 'sooner'. Bend the edge the way it will look."; else -> "It bends round 'D', the later one.${if (bend > 0.4) " Yours did too." else ""}" },
        when (step) { 0 -> "Each spreads to 6.5 cm from its middle."; 1 -> "Half of it, squared, is 6.5² − 6² = 6.25."; 3 -> "Every place on it is 4 cm nearer to D."; else -> "" }, pad = { controls(step, which, long, moved, { which = it }, { p -> put(which, (if (which == 0) one else two) + back(o + p) * 0.5) }, { bend = (bend + it).coerceIn(-3.0, 3.0); moved = true }) { when (step) { 0 -> commit(); 1 -> step = 2; 2 -> { step = 3; if (bend > 0.4) sound.good() else sound.thud() }; else -> stage.done() } } }) {
        Plane(span, "prove", "A hot plate with two drops of batter, A and D", step, pad = 6, onDown = { p -> val q = back(p); grab = if ((q far one) <= (q far two)) 0 else 1; step == 0 || step == 2 }, onMove = { p, by -> if (step == 0) put(grab, back(p)) else if (step == 2) { bend = (bend + (by dot ux) * 0.7).coerceIn(-3.0, 3.0); moved = true } }, onUp = { p, tapped -> if (tapped && step == 0) put(which, back(p)) else if (tapped && step == 2) { bend = (back(p).x * 0.5).coerceIn(-3.0, 3.0); moved = true } },
            spots = { plot -> if (step == 0) for ((n, q) in listOf("Drop A" to P(-6, 0), "Drop D" to P(6, 0))) QuietSpot(n, plot.at(f(q))) { put(which, q) } }, tags = { buildList { add(name("A", a, if (step == 0) TAWA.ink else Color(0xFF3A2A1A), 20f)); add(name("D", d, if (step == 0 || step == 2) TAWA.ink else Color(0xFF3A2A1A), 20f)); if (step == 0) add(onSide("12 cm", a, d, color = Color(0xFFFFF4E2))) } }, paper = Color(0xFF2B2A2F)) { plot -> val c = plot.at(o); drawCircle(Color(0xFF17161A), plot.px(15.2), c); drawCircle(Color(0xFF2B2A2F), plot.px(14.8), c); drawCircle(Color.White.copy(alpha = 0.05f), plot.px(11.0), c, style = Stroke(1.dp.toPx())); val k = run.value; val ra = when (step) { 0 -> 1.6; 1 -> 1.6 + 4.9 * k; 2 -> 5.2; else -> 5.2 + 3.6 * k }; val rd = when (step) { 0, 1 -> ra; else -> ra - AHEAD }
            dosa(plot, f, a, ra, ra - rd, left = true); dosa(plot, f, d, rd, ra - rd, left = false); val pen = Color(0xFFFF7A59)
            when (step) { 0 -> { side(plot, a, d, Color(0xFFFFF4E2).copy(alpha = 0.6f), 1.5.dp, dash = true); side(plot, f(one), f(two), pen, 4.dp); for ((i, e) in listOf(one, two).withIndex()) dot(plot, f(e), pen, 7.dp, grip = i == which, ground = Color(0xFFFFF4E2)) }
                1 -> { side(plot, f(one), f(two), pen, 2.5.dp, dash = true); if (k >= 1f) { side(plot, f(P(0.0, -2.5)), f(P(0.0, 2.5)), pen, 5.dp); for (e in listOf(P(0.0, 2.5), P(0.0, -2.5))) for (m in listOf(a, d)) side(plot, m, f(e), Color(0xFF7A4A21), 2.dp, dash = true) } }
                2 -> curve(plot, f, pen, 4.dp.toPx()) { y -> P(bend * 0.25 + bend * y * y / 18, y) }; else -> { if (abs(bend) > 0.05 || k < 1f) curve(plot, f, pen.copy(alpha = 0.4f), 2.5.dp.toPx()) { y -> P(bend * 0.25 + bend * y * y / 18, y) }; if (k >= 1f) { curve(plot, f, pen.copy(alpha = 0.4f), 2.dp.toPx(), 9.0) { y -> edgeOf(6.0, AHEAD, y) }; curve(plot, f, pen, 5.dp.toPx(), 3.0) { y -> edgeOf(6.0, AHEAD, y) } } } }; for ((e, r) in listOf(a to ra, d to rd)) { drawCircle(CRISP, 4.dp.toPx(), plot.at(e)); plot.ink.dot(plot.at(e), if (r < 2) plot.px(r) + 2.dp.toPx() else 5.dp.toPx()) } } } }
@Composable private fun ColumnScope.controls(step: Int, which: Int, long: Double, moved: Boolean, onWhich: (Int) -> Unit, onStep: (P) -> Unit, onBend: (Double) -> Unit, onGo: () -> Unit) { when (step) { 0 -> { Reach { Pick("End 1", on = which == 0) { onWhich(0) }; Pick("End 2", on = which == 1) { onWhich(1) }; Note("${num(long)} cm") }; Reach { Nudge("End") { onStep(it) }; Go("Lay it", moved) { onGo() } } }; 1 -> Go("One more thing") { onGo() }; 2 -> { Reach { Pick("Bend it round A") { onBend(-1.0) }; Pick("Bend it round D") { onBend(1.0) } }; Go("Like this", moved) { onGo() } }; else -> Go("Go on") { onGo() } } }
private fun DrawScope.curve(plot: Plot, f: (P) -> P, color: Color, w: Float, reach: Double = 5.0, at: (Double) -> P) { val p = Path(); for (i in 0..24) { val o = plot.at(f(at(-reach + 2 * reach * i / 24))); if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }; drawPath(p, color, style = Stroke(w, cap = StrokeCap.Round)) }
/** One dosa, cut off along the edge it shares with the other. */
private fun DrawScope.dosa(plot: Plot, f: (P) -> P, c: P, r: Double, ahead: Double, left: Boolean) { val p = Path(); val far = if (left) -24.0 else 24.0; for (i in 0..20) { val y = -10.0 + i; val o = plot.at(f(edgeOf(6.0, ahead, y))); if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }; for (q in listOf(P(far, 10.0), P(far, -10.0))) { val o = plot.at(f(q)); p.lineTo(o.x, o.y) }; p.close()
    clipPath(p) { val o = plot.at(c); drawCircle(CRISP, plot.px(r), o); drawCircle(BATTER, plot.px((r - 0.28).coerceAtLeast(0.1)), o); var q = r - 0.9; while (q > 0.4) { drawCircle(CRISP.copy(alpha = 0.28f), plot.px(q), o, style = Stroke(1.5.dp.toPx())); q -= 0.8 } } }
