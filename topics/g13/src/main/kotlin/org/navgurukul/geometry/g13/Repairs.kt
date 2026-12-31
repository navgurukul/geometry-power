package org.navgurukul.geometry.g13

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GripKeys
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

// One small scene for each wrong rule: the finger does what the rule forgets. Then one question that would catch the rule again.

@Composable
internal fun Mend(stage: Stage, bug: String) { var ask by remember { mutableStateOf(false) }; val on = { ask = true }
    if (ask) { val q = remember { Make.catching(bug, Make.familyFor(bug), stage.rng, stage.level(), stage.world) }; AskView(stage, q) { stage.done(when (bug) { Bug.GROWS, Bug.SWAP -> Keep.home(q.sum); Bug.NEAT -> Keep.post(q.sum); Bug.EQUAL -> Keep.sides((q as? EqualSides)?.kept ?: q.sum); else -> Keep.cuts(q.sum) }) }; return }
    when (bug) { Bug.GROWS -> SameDisc(stage, on); Bug.MIDDLE -> MoveTheDot(stage, on); Bug.CUTS -> CountThePieces(stage, on); Bug.ALWAYS -> PullAFence(stage, on); Bug.SWAP -> LayTheWedge(stage, on); Bug.EQUAL -> LeanTheRing(stage, on); Bug.DENT -> PourTheSand(stage, on); else -> NeatAndCrooked(stage, on) } }

/** Outside turns do not grow: four corners and eight, squeezed by one slider to the same disc. */
@Composable
private fun SameDisc(stage: Stage, next: () -> Unit) { val a = remember { stage.sit(stout(4, stage.rng), 180.0, 180.0) }; val b = remember { stage.sit(stout(8, stage.rng), 180.0, 180.0) }; val ga = remember { Growth(a, 4) }; val gb = remember { Growth(b, 8) }; val ta = remember { wholeTurns(a) }; val tb = remember { wholeTurns(b) }; var bet by remember { mutableStateOf("") }; var shut by remember { mutableStateOf(false) }; val pinch = rememberPinch(stage.still) { shut = true }; val awake = rememberAwake(); val time = rememberFrames(!stage.still, awake); val k = pinch.k(); val flat = k < 0.03f
    val say = when { bet.isEmpty() -> "Once round each island. Which one 'turns' the boat more?"; flat -> "Two discs, just the 'same'. More corners, but smaller turns."; shut -> "Eight small turns or four big ones: both make '360°'."; else -> "Squeeze 'both' islands to a dot. Which foam makes the bigger disc?" }
    Deck(say, Ground.SEA, backdrop = { waves(time.value, density) }, pad = { if (bet.isEmpty()) Bar { Tab("4 corners") { bet = "4" }; Tab("8 corners") { bet = "8" }; Tab("The same") { bet = "same" } } else { Squeeze(k, pinch.end, pinch.set); Go("Go on", shut, next) } }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val d = LocalDensity.current.density; val tall = h > w * 1.1f; val s = (if (tall) min(h / 2, w) else min(w / 2, h)) / 322f; val o = if (tall) listOf(Offset(w / 2, h * 0.25f), Offset(w / 2, h * 0.75f)) else listOf(Offset(w * 0.26f, h / 2), Offset(w * 0.74f, h / 2)); val set = rememberGeo(); val whole = View(Offset(w / 2, h / 2), P.O, d)
            Canvas(Modifier.fillMaxSize().testTag("sea").wakes(awake).then(if (bet.isNotEmpty()) Modifier.pinches(pinch, whole) else Modifier).semantics { contentDescription = if (flat) "Two discs of foam, both 360 degrees" else "An island with 4 corners and an island with 8" }) { val u = density
                for ((i, ps) in listOf(a, b).withIndex()) { squeezed(ps, if (i == 0) ta else tb, if (i == 0) ga else gb, k, View(o[i], P.O, s), s, null); if (flat) stamp(set, "360°", o[i], u, size = 17f); stamp(set, if (i == 0) "4 corners" else "8 corners", o[i] + Offset(0f, (if (flat) 64 else 146) * s), u, size = 15f) } } } } }

/** Cuts from the middle: the dot where they meet can be moved. On a side one piece goes flat, at a corner another, and the extra tips go with them. */
@Composable
private fun MoveTheDot(stage: Stage, next: () -> Unit) { val n = 6; val ps = remember { stage.sit(stout(n, stage.rng), 236.0, 236.0) }; val home = remember { heart(ps) }; var dot by remember { mutableStateOf(home) }; var goal by remember { mutableStateOf<P?>(null) }; var seen by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake()
    val corner = ps.indices.firstOrNull { ps[it] far dot < 1e-6 }; val side = if (corner != null) null else ps.indices.firstOrNull { gapToPiece(dot, ps[it], ps[(it + 1) % n]) < 1e-6 }
    fun near(p: P): P { ps.minBy { it far p }.let { if (it far p < 24) return it }; val i = ps.indices.minBy { gapToPiece(p, ps[it], ps[(it + 1) % n]) }; val a = ps[i]; val b = ps[(i + 1) % n]; if (holds(ps, p) && gapToPiece(p, a, b) > 13) return p; val t = (((p - a) dot (b - a)) / ((b - a) dot (b - a))).coerceIn(0.0, 1.0); return a + (b - a) * t }
    fun put(p: P) { val was = dot; dot = near(p); if (dot != was && dot in ps) { buzz(); sounds.good(); seen = true } }
    rememberFrames(true, awake) { dt -> goal?.let { g -> awake.stir(); val l = g - dot; if (stage.still || l.len < 6) { dot = g; goal = null; if (g in ps) { buzz(); sounds.good(); seen = true } } else dot += l * min(1.0, dt * 7.0) } }
    fun send(p: P) { goal = p; awake.stir() }
    val say = when { corner != null -> "At a corner: 'four' pieces, and nothing to take off."; side != null -> "On a side: 'five' pieces. The striped tips make only 180° now."; seen -> "In the middle: 'six' pieces, but the striped tips are extra."; else -> "The striped tips are 'no' corners. Drag the dot to a real one." }
    val sum = if (corner != null) "4 × 180° = 720°" else if (side != null) "5 × 180° − 180° = 720°" else "6 × 180° − 360° = 720°"
    Deck(say, Ground.SHOP, pad = { Sum(sum); Go("Go on", seen, next) }) { BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val v = View.fit(ps, Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), 34 * d, 1.25f * d); val set = rememberGeo()
        Canvas(Modifier.fillMaxSize().testTag("tile").wakes(awake).semantics { contentDescription = "A six-sided tile, cut from a dot " + if (corner != null) "at a corner into 4 pieces" else if (side != null) "on a side into 5 pieces" else "in the middle into 6 pieces" }.finger(onDown = { o -> goal = null; if (near(o, v.at(dot), 40 * d)) { put(v.back(o)); true } else true }, onMove = { o, _ -> put(v.back(o)) }, onUp = { o, tapped -> if (tapped) send(near(v.back(o))) })) { val u = density; val c = v.at(dot)
            for (pass in 0..1) for (i in 0 until n) { val a = ps[i]; val b = ps[(i + 1) % n]; if (abs((a - dot) cross (b - dot)) < 300) continue; if (pass == 0) { glazed(listOf(v.at(a), v.at(b), c), i, u); continue }; val la = b far dot; val lb = a far dot; val lc = a far b; val e = v.at((a * la + b * lb + dot * lc) / (la + lb + lc)); val wide = abs((a - dot) cross (b - dot)) / (la + lb + lc); stamp(set, "180°", if (wide > 17) e else v.at(mid(a, b)) + ray((b - a).dir - 90) * (17 * u), u, size = 14f) }
            if (corner == null) { val r = 30 * u; if (side != null) empty(c, (ps[(side + 1) % n] - ps[side]).dir, 180.0, r, u) else empty(c, 0.0, 359.8, r, u) }
            drawCircle(Color(0x44000000), 12 * u, c + Offset(0f, 2 * u)); drawCircle(Color.White, 11 * u, c); drawCircle(Hue.coral, 8 * u, c); if (!seen && goal == null) { val to = v.at(ps.minBy { -(it far home) }); val l = (to - c) / (to - c).getDistance(); arrowTo(c + l * (36 * u), c + l * (66 * u), u, Hue.coral, 3f) } }
        for (i in 0 until n) QuietSpot("Dot to corner ${i + 1}", v.at(ps[i])) { send(ps[i]) }; for (i in 0 until n) QuietSpot("Dot to side ${i + 1}", v.at(mid(ps[i], ps[(i + 1) % n]))) { send(mid(ps[i], ps[(i + 1) % n])) }; QuietSpot("Dot to the middle", v.at(home)) { send(home) } } } }

/** Three cuts, four pieces. */
@Composable
private fun CountThePieces(stage: Stage, next: () -> Unit) { val n = 6; val ps = remember { stage.sit(stout(n, stage.rng), 240.0, 240.0) }; val cuts = remember { mutableStateListOf<Int>() }; var bet by remember { mutableIntStateOf(0) }; var drag by remember { mutableStateOf<P?>(null) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val done = cuts.size == 3; val apart by rememberRun(cuts.size, stage.still, 450, cuts.isNotEmpty())
    fun cut(i: Int) { if (bet == 0 || i !in 2..n - 2 || i in cuts) return; cuts += i; buzz(); sounds.pop() }
    val pieces = cuts.size + 1; val say = when { bet == 0 -> "Three cuts from the dot. How many 'pieces' will that make?"; cuts.isEmpty() -> "Now cut. Swipe from the dot to a 'ringed' corner, or tap it."; cuts.size == 1 -> "One cut, and there are already 'two' pieces."; !done -> "Two cuts, 'three' pieces."; else -> "Three cuts, 'four' pieces. The first cut made two." }
    Deck(say, Ground.MARBLE, pad = { if (bet == 0) Bar { for (b in listOf(3, 4, 6)) Tab("$b pieces") { bet = b } } else { Sum(if (done) "4 pieces × 180° = 720°" else "${cuts.size} cuts, $pieces ${if (pieces == 1) "piece" else "pieces"}".replace("1 cuts", "1 cut").replace("0 cuts, ", "")); if (done) Go("Go on", onClick = next) } }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val v = View.fit(ps, Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), 44 * d, 1.2f * d); val set = rememberGeo(); fun hit(o: Offset) = ps.indices.minBy { (v.at(ps[it]) - o).getDistance() }.takeIf { near(v.at(ps[it]), o, 40 * d) }
            Canvas(Modifier.fillMaxSize().testTag("slab").semantics { contentDescription = "A slab with 6 sides, in $pieces pieces" }.finger(onDown = { o -> if (bet > 0 && !done) drag = v.back(o); bet > 0 && !done }, onMove = { o, _ -> drag = v.back(o) }, onUp = { o, _ -> drag = null; hit(o)?.let(::cut) })) { val u = density; val o = ps.map(v::at); val m = o.reduce(Offset::plus) / 6f; val stops = listOf(1) + cuts.sorted() + listOf(n - 1)
                for (pass in 0..1) for ((i, ab) in stops.zipWithNext().withIndex()) { val part = listOf(o[0]) + (ab.first..ab.second).map { o[it] }; val q = part.reduce(Offset::plus) / part.size.toFloat(); val by = if (cuts.isEmpty()) Offset.Zero else (q - m) * (0.10f + 0.14f * (cuts.size - 1 + apart) / 3); if (pass == 0) chikki(pathOf(part.map { it + by }), 3 + i, u, 3f) else if (cuts.isNotEmpty()) stamp(set, "${i + 1}", q + by, u, size = 19f) }
                if (bet > 0) for (i in 2..n - 2) if (i !in cuts) { drawCircle(Color.White, 9 * u, o[i]); drawCircle(Hue.coral, 9 * u, o[i], style = Stroke(2.4f * u)) }
                drag?.let { p -> val e = hit(v.at(p))?.let { o[it] } ?: v.at(p); drawLine(Color.White, o[0], e, 5 * u, StrokeCap.Round); drawLine(Hue.coral, o[0], e, 2.4f * u, StrokeCap.Round, dashes(u)) }
                drawCircle(Color.White, 9 * u, o[0]); drawCircle(Color(0xFF3A2016), 6 * u, o[0]) }
            if (bet > 0) for (i in 2..n - 2) if (i !in cuts) QuietSpot("Cut to corner ${i + 1}", v.at(ps[i])) { cut(i) } } } }

/** A field with four corners. Each fence that is pulled out brings a whole new plot of 180°. */
@Composable
private fun PullAFence(stage: Stage, next: () -> Unit) { var ps by remember { mutableStateOf(stage.sit(stout(4, stage.rng), 200.0, 200.0)) }; val plots = remember { mutableStateListOf<List<P>>() }; var held by remember { mutableIntStateOf(-1) }; var pull by remember { mutableStateOf<P?>(null) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val n = ps.size; val start = remember { ps }
    fun with(i: Int, p: P): List<P>? { val a = ps[i]; val b = ps[(i + 1) % n]; if (gapToPiece(p, a, b) < 16 || ((b - a) cross (p - a)) > 0 || p.len > 158) return null; val now = ps.toMutableList().also { it.add(i + 1, p) }; return now.takeIf { simple(it) && open(it, 20.0) } }
    fun add(i: Int, p: P): Boolean { val now = with(i, p) ?: return false; plots += listOf(ps[i], p, ps[(i + 1) % n]); ps = now; buzz(); sounds.note(262.0 * Math.pow(2.0, plots.size / 4.0), 300); return true }
    fun auto(i: Int) { if (n >= 6) return; val a = ps[i]; val b = ps[(i + 1) % n]; val out = P.polar(1.0, (b - a).dir - 90); for (r in listOf(50.0, 42.0, 34.0, 26.0, 18.0)) if (add(i, mid(a, b) + out * r)) return; sounds.thud() }
    val say = when (n) { 4 -> "Four corners make 360°. Now pull one fence 'out', to a new corner."; 5 -> "A whole new plot came in, and with it '180°'. Pull out one more."; else -> "Each new corner brings '180°'. Only 'four' corners make 360°." }
    Deck(say, Ground.TURF, pad = { Sum("360°" + " + 180°".repeat(n - 4) + if (n > 4) " = ${insideTotal(n)}°" else ""); Go("Go on", n >= 6, next) }) { BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = View(Offset(w / 2, h / 2), P.O, min(min(w, h) / 316f, 1.25f * d)); val set = rememberGeo()
        Canvas(Modifier.fillMaxSize().testTag("field").semantics { contentDescription = "A field with $n corners. They make ${insideTotal(n)} degrees" }.finger(onDown = { o -> val p = v.back(o); val i = ps.indices.minBy { gapToPiece(p, ps[it], ps[(it + 1) % n]) }; held = if (n < 6 && gapToPiece(p, ps[i], ps[(i + 1) % n]) * v.u < 36 * d) i else -1; held >= 0 }, onMove = { o, _ -> pull = v.back(o) },
            onUp = { _, tapped -> if (held >= 0) { if (tapped) auto(held) else pull?.let { if (!add(held, it)) sounds.thud() } }; held = -1; pull = null })) { val u = density; skinned(start, Skin.FIELD, v, u, null)
            for ((i, t) in plots.withIndex()) { val o = t.map(v::at); val p = pathOf(o); drawPath(p, if (i % 2 == 0) Color(0xFFF2C84B) else Color(0xFFE39A5B)); clipPath(p) { val b = p.getBounds(); var y = b.top; while (y < b.bottom) { drawLine(Color(0xFF9A6A1E).copy(alpha = 0.45f), Offset(b.left, y), Offset(b.right, y + b.width * 0.25f), 2 * u); y += 11 * u } }; drawPath(p, Color(0xFF7A5A2C), style = Stroke(4 * u, join = StrokeJoin.Round)) }
            val q = pull; if (held >= 0 && q != null) { val a = ps[held]; val b = ps[(held + 1) % n]; val ok = with(held, q) != null; drawPath(pathOf(listOf(a, q, b).map(v::at)), (if (ok) Hue.gold else Color.White).copy(alpha = 0.55f)); drawPath(pathOf(listOf(a, q, b).map(v::at), false), Color(0xFF7A5A2C), style = Stroke(4 * u, join = StrokeJoin.Round, pathEffect = if (ok) null else dashes(u))) }
            ps.forEach { drawCircle(Color(0xFF5B3F18), 5.5f * u, v.at(it)); drawCircle(Color(0xFFE7C48A), 2.6f * u, v.at(it)) }; if (n < 6 && held < 0) for (i in ps.indices) { val a = ps[i]; val b = ps[(i + 1) % n]; val m = v.at(mid(a, b)); val out = ray((b - a).dir - 90); arrowTo(m + out * (5 * u), m + out * (25 * u), u, Color(0xFFA40E5B), 2.6f) }
            stamp(set, "360°", v.at(heart(start)), u, size = 18f); for (t in plots) stamp(set, "180°", v.at(t.reduce(P::plus) / 3.0), u, size = 14f) }
        if (n < 6) for (i in ps.indices) QuietSpot("Pull out fence ${i + 1}", v.at(mid(ps[i], ps[(i + 1) % n]))) { auto(i) } } } }

/** 45° is the turn outside an eight-sided tile, not the corner inside it. */
@Composable
private fun LayTheWedge(stage: Stage, next: () -> Unit) { val ps = remember { regular(8, r = 100.0, from = stage.rng.nextDouble() * 45 + 67) }; val at = remember { ps.indices.maxBy { ps[it].y + 0.3 * ps[it].x } }; var place by remember { mutableStateOf("") }; var seen by remember { mutableStateOf(false) }; var drag by remember { mutableStateOf<Offset?>(null) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val d0 = (ps[at] - ps[(at + 7) % 8]).dir; val inside = (ps[(at + 1) % 8] - ps[at]).dir
    fun lay(p: String) { place = p; buzz(); if (p == "out") { seen = true; sounds.good() } else sounds.thud() }
    val say = when (place) { "in" -> "It fills only a 'third' of the corner inside. Now lay it 'outside'."; "out" -> "It fits: 45° is the 'turn'. Inside, the rest of 180° is left."; else -> "360° ÷ 8 = 45°: is that the corner 'inside'? Lay the wedge there." }
    Deck(say, Ground.SHOP, pad = { if (seen) Sum("180° − 45° = 135°"); Bar { Tab("Inside", on = place == "in", wide = 104.dp) { lay("in") }; Tab("Outside", on = place == "out", wide = 104.dp) { lay("out") } }; if (seen) Go("Go on", onClick = next) }) { BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = View(Offset(w / 2, h / 2 + 10 * d), P.O, min(1.1f * d, (h - 60 * d) / 260f)); val set = rememberGeo(); val r = 74 * v.u; val rest = Offset(w * 0.07f, h - 14 * d)
        fun tip() = drag?.let { it - ray(22.5) * (r * 0.55f) } ?: when (place) { "" -> rest; else -> v.at(ps[at]) }
        Canvas(Modifier.fillMaxSize().testTag("wedge").semantics { contentDescription = "A tile with 8 equal sides, and a wedge of 45 degrees" + if (place == "in") ", laid inside one corner" else if (place == "out") ", laid outside one corner" else "" }.finger(onDown = { o -> val t = tip() + ray(if (place == "in") inside + 22.5 else if (place == "out") d0 + 22.5 else 22.5) * (r * 0.55f); if (near(o, t, 52 * d)) { drag = o; true } else false }, onMove = { o, _ -> drag = o },
            onUp = { o, tapped -> drag = null; if (!tapped) { if (holds(ps, v.back(o))) lay("in") else if (near(o, v.at(ps[at]), 120 * d)) lay("out") else place = "" } })) { val u = density; glazed(ps.map(v::at), 0, u, 3f); val c = v.at(ps[at]); drawLine(Hue.ink, c, c + ray(d0) * (r * 1.15f), 2.2f * u, StrokeCap.Round, dashes(u)); val inR = 30 * u; if (place != "in") { drawPath(wedge(c, inside, 135.0, inR), Color.White.copy(alpha = 0.85f)); drawPath(wedge(c, inside, 135.0, inR), Hue.ink, style = Stroke(1.4f * u)); stamp(set, if (seen) "135°" else "?", c + ray(inside + 67.5) * (inR + 10 * u), u, if (seen) Hue.ink else Hue.coral, size = 18f) }
            val from = if (drag != null || place == "") 0.0 else if (place == "in") inside else d0; val t = tip(); if (place == "in" && drag == null) { empty(c, inside + 45, 90.0, r, u) }; val p = wedge(t, from, 45.0, r); translate(1.5f * u, 4 * u) { drawPath(p, Color(0x33000000)) }; drawPath(p, Brush.radialGradient(listOf(Color(0xFFFFE08A), Hue.gold), t, r)); drawPath(p, Color(0xFF8A5A00), style = Stroke(2 * u, join = StrokeJoin.Round)); write(set, "45°", t + ray(from + 22.5) * (r * 0.62f), Hue.ink, 18f) } } } }

/** Five equal sticks, pinned. The corners change, the sides cannot. */
@Composable
private fun LeanTheRing(stage: Stage, next: () -> Unit) { val l = 92.0; val a = P(-l / 2, 0.0); val b = P(l / 2, 0.0); val start = remember { evenRing(l, 108.0)!! }; var ring by remember { mutableStateOf(start) }; val cs = remember(ring) { wholes(corners(ring), 540) }; val moved = remember { mutableStateOf(0.0) }; var keys by remember { mutableStateOf(false) }; val awake = rememberAwake(); val time = rememberFrames(!stage.still, awake)
    fun pull(p: P): Boolean { val now = ring5(a, b, p) ?: return false; val c = corners(now); if (c.any { it !in 32.0..230.0 }) return false; moved.value += now[3] far ring[3]; ring = now; return true }
    val odd = cs.max() - cs.min(); val done = moved.value > 60; val say = when { !done -> "Five equal sticks, pinned at their ends. Drag the 'top' pin."; odd < 6 -> "Here the corners are equal too. But they need not be."; else -> "The sides are still equal. The 'corners' are not!" }
    Deck(say, Ground.OIL, pad = { Sum(added(cs) + " = 540°"); if (keys) GripKeys(P.O, what = "top pin", turn = 0.0, slide = 7.0) { m -> pull(m.apply(ring[3])) }; Go("Go on", done, next) }) { BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val k = min(1.35f * d, min(w / 270f, h / 190f)); val v = View(Offset(w / 2, h / 2 + 72 * k), P.O, k); val set = rememberGeo()
        Canvas(Modifier.fillMaxSize().testTag("ring").wakes(awake).semantics { contentDescription = "Five equal sticks in a ring. Corners " + cs.joinToString(", ") + " degrees" }.finger(onDown = { o -> near(o, v.at(ring[3]), 60 * d) }, onMove = { o, _ -> val p = v.back(o); if (!pull(p)) { for (i in 1..6) if (pull(mix(ring[3], p, 0.5 / i))) break } }, onUp = { _, tapped -> if (tapped) keys = !keys })) { val u = density; val t = time.value
            drawPath(pathOf(ring.map(v::at)), Color.White.copy(alpha = 0.45f)); for (i in ring.indices) cornerMark(ring, i, v, u, set, "${cs[i]}°"); sticks(ring, v, u, true, Color(0xFFE6B565)); val c = v.at(ring[3]); if (!done) for (s in listOf(0.0, 180.0)) arrowTo(c + ray(s) * (22 * u), c + ray(s) * (44 * u + if (stage.still) 0f else 4 * u * sin(t * 4)), u, Hue.coral); drawCircle(Color(0x44000000), 14 * u, c + Offset(0f, 2 * u)); drawCircle(Hue.coral, 13 * u, c); drawCircle(Color.White, 5 * u, c) }
        QuietSpot("Hold the top pin", v.at(ring[3])) { keys = !keys } } } }

/** Turns round islands with one corner that runs in. */
internal val BAYS = listOf(listOf(-50, 95, 85, 110, 120), listOf(-60, 100, 90, 105, 125), listOf(-40, 90, 95, 100, 115), listOf(-70, 110, 95, 115, 110))
/** Where the shore runs in, the corner of the land is the big one. */
@Composable
private fun PourTheSand(stage: Stage, next: () -> Unit) { val made = remember { stage.sit(isle(5, stage.rng, turns = BAYS.random(stage.rng)), 226.0, 226.0) }; val sizes = remember { listOf(0, 1).shuffled(stage.rng) }; val at = remember { corners(made).let { c -> c.indices.maxBy { c[it] } } }; val truth = wholeCorners(made)[at]; val from = (made[(at + 1) % 5] - made[at]).dir; val growth = remember { Growth(made, 6) }; var bet by remember { mutableIntStateOf(0) }; var fill by remember { mutableDoubleStateOf(0.0) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val time = rememberFrames(!stage.still, awake); val full = fill >= truth - 0.01
    fun to(x: Double) { if (full) return; fill = x.coerceIn(fill, truth.toDouble()).let { if (it > truth - 5) truth.toDouble() else it }; if (full) { buzz(); sounds.good() } }
    val say = when { full -> "$truth° of land. The '${360 - truth}°' lies in the sea."; bet == 0 -> "Here the shore runs 'in'. How big is this corner of the 'land'?"; fill < 1 -> (if (bet == truth) "Let's see. " else "${360 - truth}° is the 'sea' side. ") + "Pour sand on the land, from shore to shore."; else -> "Go on, right through the 'land'." }
    Deck(say, Ground.SEA, backdrop = { waves(time.value, density) }, pad = { if (bet == 0) Bar { for (x in sizes.map { if (it == 0) 360 - truth else truth }) Tab("$x°", wide = 96.dp) { bet = x } } else { Sum(if (full) "360° − ${360 - truth}° = $truth°" else "${fill.roundToInt()}°"); if (full) Go("Go on", onClick = next) else Hold("Pour 10°", "Pour 10 degrees more") { to(fill + 10) } } }) { BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val v = View.fit(made, Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), 46 * d, 1.2f * d); val set = rememberGeo(); val c = v.at(made[at]); val r = 56 * d
        Canvas(Modifier.fillMaxSize().testTag("sea").wakes(awake).semantics { contentDescription = "An island whose shore runs in at one corner. ${fill.roundToInt()} degrees are filled with sand" }.finger(onDown = { bet > 0 && !full }, onMove = { o, _ -> val a = v.back(o) - made[at]; if (a.len > 6) { val x = norm(a.dir - from); if (x - fill in -5.0..70.0) to(x) } })) { val u = density; val t = time.value; island(made, growth, u, at = v::at)
            if (bet > 0 && fill < 1 || full) empty(c, from + truth, 360.0 - truth, r * 0.86f, u); if (full || bet > 0 && fill < 1) stamp(set, "${360 - truth}°", c + ray(from + truth + (360 - truth) / 2.0) * (r * 0.62f), u, Hue.coral, size = 16f)
            sandy(c, from, fill, r, u); if (full) stamp(set, "$truth°", c + ray(from + truth / 2.0) * (r * 0.62f), u, size = 19f) else { val e = c + ray(from + fill) * r; drawLine(Hue.ink, c, e, 3 * u, StrokeCap.Round); if (bet > 0) { drawCircle(Color(0xFF7B3FE4), 12 * u, e); drawCircle(Color.White, 4 * u, e); if (fill < 1) arrowTo(e + ray(from + 90) * (15 * u), e + ray(from + 90) * (38 * u + if (stage.still) 0f else 3 * u * sin(t * 4)), u, Hue.coral) } else stamp(set, "?", c + ray(from + truth / 2.0) * (28 * u), u, Hue.coral, size = 21f, ring = Hue.coral) }; drawCircle(Hue.ink, 4 * u, c) } } } }

/** A neat five-sided tile and a crooked four-sided one, laid round their posts in turn. */
@Composable
private fun NeatAndCrooked(stage: Stage, next: () -> Unit) { val cs = remember { ODD.random(stage.rng) }; val q = remember { val t = crooked(cs, stage.rng).turnedBy(stage.rng.nextDouble() * 360); val k = 1.75 / reach(t); t.map { (it - t[0]) * k } }; val odd = remember { roundPost(q) }; val from = remember { stage.rng.nextDouble() * 360 }; var bet by remember { mutableStateOf("") }; var laid by remember { mutableIntStateOf(0) }; val drop by rememberRun(laid, stage.still, 380, laid > 0); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val done = laid >= 7
    fun lay() { if (!done) { laid++; buzz(); if (laid == 7) sounds.good() else sounds.thud() } }; val five = min(3, (laid + 1) / 2); val four = laid - five
    val say = when { bet.isEmpty() -> "One tile is neat, one is crooked. Which one can 'cover' a floor?"; !done -> "Lay them round their posts, one 'after' the other."; else -> "Neat leaves '36°' bare. Crooked fills the post: '360°'." }
    Deck(say, Ground.SHOP, pad = { if (bet.isEmpty()) Bar { Tab("The neat one") { bet = "neat" }; Tab("The crooked one") { bet = "crooked" } } else if (!done) Tab("Lay the next one") { lay() } else { Sum(added(cs) + " = 360°"); Go("Go on", onClick = next) } }) { BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val r = min(h / 4 - 8 * d, w / 2 - 30 * d); val o = listOf(Offset(w / 2, h * 0.25f), Offset(w / 2, h * 0.75f)); val set = rememberGeo()
        Canvas(Modifier.fillMaxSize().testTag("posts").semantics { contentDescription = "Two posts. $five neat five-sided tiles lie round one, $four crooked tiles round the other" }.finger(onDown = { bet.isNotEmpty() && !done }, onUp = { _, tapped -> if (tapped) lay() })) { val u = density; for (i in 0..1) { val c = o[i]; medallion(c, r, u); val v = View(c, P.O, r * 0.62f); val last = if (laid == 0) -1 else if (laid % 2 == 1 && laid <= 5) 0 else 1
                clipPath(Path().apply { addOval(square(c, r)) }) { if (bet.isEmpty()) { val t = (if (i == 0) tile(5, 1.0) else q).let { x -> val m = centroid(x); x.map { it - m } }; glazed(t.map { c + (v.at(it) - c) * 0.95f }, if (i == 0) 2 else 1, u, 2f) }
                    else if (i == 0) for (j in 0 until five) { val up = if (last == 0 && j == five - 1) 1 - drop else 0f; glazed(tile(5, 1.0).turnedBy(from + j * 108).map(v::at), 2 + j, u, 12 * up, 1 - 0.5f * up) } else for (j in 0 until four) { val up = if (last == 1 && j == four - 1) 1 - drop else 0f; glazed(odd[j].map(v::at), j % 2, u, 12 * up, 1 - 0.5f * up) }
                    if (i == 0 && five == 3) empty(c, from + 324, 36.0, r * 0.9f, u) }
                if (bet.isNotEmpty()) { if (i == 0) { for (j in 0 until five) stamp(set, "108°", c + ray(from + j * 108 + 54) * (r * 0.5f), u, size = 14f); if (five == 3) stamp(set, "36°", c + ray(from + 342) * (r * 0.82f), u, Hue.coral, size = 16f) } else for (j in 0 until four) { val t = odd[j]; stamp(set, "${cs[j]}°", c + ray((t[(j + 1) % 4] - t[j]).dir + cs[j] / 2.0) * (r * 0.5f), u, size = 14f) }; post(c, u) } } } } } }
