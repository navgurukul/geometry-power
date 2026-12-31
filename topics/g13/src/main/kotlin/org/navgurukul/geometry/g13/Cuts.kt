package org.navgurukul.geometry.g13

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.min
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz

// One peanut slab, cut in two ways. Dev's pieces have tips round the middle that were never corners of the slab: exactly the extra 360°.

@Composable
internal fun ChikkiWay(stage: Stage) { var beat by remember { mutableIntStateOf(0) }; val d = stage.depth; var mine by remember { mutableStateOf("6 sides, 4 pieces: 4 × 180° = 720°") }
    when (beat) { 0 -> if (d >= 4) UnderTheCloth(stage) { mine = it; beat = 1 } else AshaAndDev(stage) { beat = 1 }; 1 -> CutFromASide(stage) { beat = 2 }
        else -> { val q = remember { Make.catching(if (stage.suspects(Bug.CUTS) > stage.suspects(Bug.MIDDLE) || stage.rng.nextBoolean()) Bug.CUTS else Bug.MIDDLE, Fam.INSIDE, stage.rng, if (d >= 3) maxOf(0.4, stage.level()) else stage.level(), stage.world) }; AskView(stage, q) { stage.done(Keep.cuts(mine)) } } } }

private fun DrawScope.shares(o: List<Offset>, tris: List<List<Offset>>, g: Float, u: Float, set: GeoSetter, seed: Int, alpha: Float = 1f, size: Float = 14f, label: Boolean = true) { val c = o.reduce(Offset::plus) / o.size.toFloat()
    if (g <= 0.01f) { chikki(pathOf(o), seed, u, 3f, alpha); return }
    // All pieces first, then their numbers, so that no piece lies on a number.
    for (pass in 0..1) for ((i, t) in tris.withIndex()) { val m = (t[0] + t[1] + t[2]) / 3f; val d = (m - c).let { if (it.getDistance() < 1f) Offset.Zero else it / it.getDistance() } * (7 * u * g); if (pass == 0) chikki(pathOf(t.map { it + d }), seed + i, u, 3f, alpha) else if (label) stamp(set, "180°", m + d, u, size = size, alpha = alpha * part(g, 0.5f, 1f)) } }

@Composable
private fun AshaAndDev(stage: Stage, next: () -> Unit) { val n = 6; val ps = remember { stage.sit(stout(n, stage.rng), 200.0, 200.0) }; val h = remember { heart(ps) }; val tips = remember { wholes(List(n) { half((ps[(it + 1) % n] - h).dir - (ps[it] - h).dir).let { a -> if (a < 0) a + 360 else a } }, 360) }
    var asha by remember { mutableStateOf(false) }; var dev by remember { mutableStateOf(false) }; var who by remember { mutableStateOf("") }; val off = remember { mutableStateListOf<Int>() }; var own by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz()
    val ka by rememberRun("a", stage.still, 700, asha); val kd by rememberRun("d", stage.still, 700, dev); val z by rememberRun("z", stage.still, 700, who.isNotEmpty()); val all = off.size == n; val gone by rememberRun("g", stage.still, 900, all)
    fun tip(i: Int) { if (who.isEmpty() || i in off) return; own = false; off += i; buzz(); sounds.note(330.0 * Math.pow(2.0, off.size / 6.0), 180) }
    fun cut(a: Boolean) { if (a && !asha) { asha = true; sounds.thud() } else if (!a && !dev) { dev = true; sounds.thud() } }
    val say = when { all -> "They make '360°'. Without them, Dev has 720° too."; own -> "That tip is part of the slab's 'own' corner. Look further in."; who.isNotEmpty() && off.isEmpty() -> if (who == "Dev") "Let's see. On Dev's, tap the tips that were 'never' corners." else "Asha's tips all lie at corners. On Dev's, tap those that do 'not'."; who.isNotEmpty() -> "Yes, that one was no corner. Find 'all' of them."
        asha && dev -> "One slab, two totals! Who counted something 'extra'?"; asha || dev -> "Now tap the 'other' slab."; else -> "The same slab, twice. Tap each one to 'cut' it." }
    val sum = when { all -> "6 × 180° − 360° = 720°"; off.isNotEmpty() -> added(off.map { tips[it] }); else -> "" }
    Deck(say, Ground.MARBLE, pad = { if (sum.isNotEmpty()) Sum(sum); if (asha && dev && who.isEmpty()) Bar { Tab("Asha", wide = 110.dp) { who = "Asha" }; Tab("Dev", wide = 110.dp) { who = "Dev" } } else if (all) Go("Go on", onClick = next) }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val hh = constraints.maxHeight.toFloat(); val set = rememberGeo(); val tall = hh > w * 1.15f; val room = if (tall) min(hh / 2 - 58 * d, w - 60 * d) else min(w / 2 - 20 * d, hh - 70 * d); val k0 = (room / 200f).coerceIn(0.4f * d, 1.1f * d); val k1 = min((w - 50 * d) / 200f, (hh - 112 * d) / 200f).coerceAtMost(1.5f * d)
            val ca = if (tall) Offset(w / 2, hh * 0.25f - 10 * d) else Offset(w * 0.26f, hh / 2 - 14 * d); val cd = if (tall) Offset(w / 2, hh * 0.75f - 12 * d) else Offset(w * 0.74f, hh / 2 - 14 * d); val va = View(ca, P.O, k0); val vd = View(mix(cd, Offset(w / 2, hh / 2 - 34 * d), z), P.O, k0 + (k1 - k0) * z)
            Canvas(Modifier.fillMaxSize().testTag("slabs").semantics { contentDescription = if (who.isEmpty()) "Two slabs of peanut chikki with six sides" else "Dev's slab, cut from the middle into six pieces. ${off.size} middle tips are taken off" }
                .finger(onDown = { true }, onUp = { o, tapped -> if (tapped) { if (who.isEmpty()) cut((o - ca).getDistance() < (o - cd).getDistance()) else { val c = vd.at(h); if (near(o, c, 58 * d)) { val a = (vd.back(o) - h).dir; tip((0 until n).first { i -> val f = (ps[i] - h).dir; var by = half((ps[(i + 1) % n] - h).dir - f); if (by < 0) by += 360; var x = half(a - f); if (x < 0) x += 360; x <= by }) } else if (ps.any { near(vd.at(it), o, 40 * d) }) own = true } } })) { val u = density
                val a = 1 - z; val o = ps.map(vd::at); val c = vd.at(h); val ts = List(n) { listOf(o[it], o[(it + 1) % n], c) }
                if (a > 0.02f) { val oa = ps.map(va::at); shares(oa, pieces(ps).map { t -> t.map { oa[it] } }, ka, u, set, 11, a, 13f); val low = if (tall) ca + Offset(0f, room / 2 + 18 * u) else Offset(ca.x, ca.y + room / 2 + 24 * u); stamp(set, if (ka > 0.6f) "Asha: 4 × 180° = 720°" else "Asha", low, u, size = if (tall) 17f else 14f, alpha = a); stamp(set, if (kd > 0.6f) "Dev: 6 × 180° = 1080°" else "Dev", if (tall) cd + Offset(0f, room / 2 + 18 * u) else Offset(cd.x, cd.y + room / 2 + 24 * u), u, size = if (tall) 17f else 14f, alpha = a) }
                shares(o, ts, kd * (1 - 0.6f * z), u, set, 11, 1f, 13f, z < 0.5f)
                if (z > 0.6f) { val g = part(z, 0.6f, 1f); for (i in 0 until n) for (j in 0..2) { val tip = listOf(ps[i], ps[(i + 1) % n], h); val t = tip[j]; val from = (tip[(j + 1) % 3] - t).dir; var by = half((tip[(j + 2) % 3] - t).dir - from); if (by < 0) by += 360; val r = (if (j == 2) 40 else 26) * u
                        if (j == 2 && i in off) { if (!all) empty(c, from, by, r, u) } else { val p = wedge(vd.at(t), from, by, r); drawPath(p, Color.White.copy(alpha = 0.62f * g)); drawPath(p, Ground.MARBLE.ink.copy(alpha = 0.75f * g), style = Stroke(1.3f * u, join = StrokeJoin.Round)) } } }
                if (all) { val k = ease(gone); val r = 40 * u; drawCircle(Color(0xFFF1E0DC), r * min(1f, k * 3), c); drawCircle(Color(0xFF7A3E10), r, c, style = Stroke(1.4f * u, pathEffect = dashes(u, 4f, 4f))); val e = mix(c, Offset(c.x, min(size.height - 46 * u, o.maxOf { it.y } + 62 * u)), k); for (i in 0 until n) { val f = (ps[i] - h).dir; var by = half((ps[(i + 1) % n] - h).dir - f); if (by < 0) by += 360; empty(e, f, by, r, u) }; stamp(set, "360°", e, u, Hue.coral, size = 17f, alpha = k) } }
            if (who.isEmpty()) { if (!asha) QuietSpot("Cut Asha's slab from a corner", ca, 90.dp) { cut(true) }; if (!dev) QuietSpot("Cut Dev's slab from the middle", cd, 90.dp) { cut(false) } }
            else if (!all) { for (i in 0 until n) if (i !in off) QuietSpot("Tip ${i + 1} at the middle", vd.at(h) + ray((mid(ps[i], ps[(i + 1) % n]) - h).dir) * (24 * d)) { tip(i) }; for (i in 0 until n) QuietSpot("Tip at corner ${i + 1}", vd.at(ps[i])) { own = true } } } } }

/** The other way about: only what the pieces make is known, and the slab itself lies under a cloth. How many sides has it, and what do its own corners make? */
@Composable
private fun UnderTheCloth(stage: Stage, next: (String) -> Unit) { val n = remember { stage.rng.nextInt(7, 9) }; val all = 180 * n; val ps = remember { stage.sit(stout(n, stage.rng), 230.0, 230.0) }; val h = remember { heart(ps) }; var typed by remember { mutableStateOf("") }; var sides by remember { mutableStateOf<Int?>(null) }; var own by remember { mutableStateOf<Int?>(null) }; var misses by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current
    val found = sides == n; val done = own == insideTotal(n); val away by rememberRun("c", stage.still, 900, found); val out by rememberRun("o", stage.still, 900, done)
    fun heard(ok: Boolean) { if (ok) { sounds.good(); misses = 0 } else { sounds.thud(); misses++ }; typed = "" }
    val say = when { done -> "Yes. '360°' lay in the middle, and never was a corner."; found && misses >= 2 -> "The tips in the middle make one full turn. Take off '360°'."; found && own != null -> "The tips in the 'middle' are no corners of the slab. Take them off."; found -> "Yes, $n sides. What do the slab's 'own' corners make?"
        misses >= 2 -> "Each piece makes '180°'. How many of them make $all°?"; sides == null -> "All pieces, cut from the 'middle', make $all°. How many sides?"; sides!! < 3 -> "No slab has fewer than 3 sides. How many has this one?"; else -> "$sides sides give $sides pieces from the middle: '${180 * sides!!}°'." }
    Deck(say, Ground.MARBLE, pad = { if (done) { Sum("$all° − 360° = ${insideTotal(n)}°"); Go("Go on") { next("$n sides, ${n - 2} pieces: ${n - 2} × 180° = ${insideTotal(n)}°") } } else if (found) Typing(typed, "°", { typed = it }) { own = it; heard(it == insideTotal(n)) } else Typing(typed, "sides", { typed = it }, max = 2) { sides = it; heard(it == n) } }) {
        val set = rememberGeo(); Canvas(Modifier.fillMaxSize().testTag("cloth").semantics { contentDescription = if (done) "A slab with $n sides, cut from the middle. The tips in the middle are taken off" else if (found) "A slab with $n sides, cut from the middle into $n pieces" else "A slab under a cloth" }) { val u = density; val v = View.fit(ps, Rect(Offset.Zero, size), 26 * u, 1.3f * u); val o = ps.map(v::at); val c = v.at(h)
            if (found) { shares(o, List(n) { listOf(o[it], o[(it + 1) % n], c) }, 1f, u, set, 21, size = 13f, label = !done); val r = 34 * u; if (done) { empty(c, 0.0, 359.9 * ease(out), r, u); stamp(set, "360°", c, u, Hue.coral, size = 16f, alpha = part(out, 0.5f, 1f)) } }
            if (away < 1f) { val m = min(size.width - 28 * u, size.height - 12 * u); val wide = min(size.width - 28 * u, 330 * u); val top = Rect(size.width / 2 - wide / 2, center.y - min(m, 270 * u) / 2, size.width / 2 + wide / 2, center.y + min(m, 270 * u) / 2); val lift = -ease(away) * (top.bottom + 20 * u); translate(0f, lift) { spread(top, u)
                // What someone said lies on the cloth in chalk: so many sides, so many pieces, so many degrees.
                val s = sides; if (s != null && !found && s in 3..12) { val q = regular(s, from = 90.0).map { top.center + Offset((it.x * top.height * 0.33f).toFloat(), -(it.y * top.height * 0.33f).toFloat()) }; for (e in q) drawLine(Color.White.copy(alpha = 0.8f), top.center, e, 2 * u, StrokeCap.Round, dashes(u)); drawPath(pathOf(q), Color.White, style = Stroke(3 * u, join = StrokeJoin.Round)); stamp(set, "$s × 180° = ${180 * s}°", Offset(top.center.x, top.bottom - 20 * u), u, Hue.coral, size = 17f) } else if (!found) stamp(set, "$all°", top.center, u, size = 26f) } } } } }
/** A checked cloth over something. */
private fun DrawScope.spread(b: Rect, u: Float) { drawRoundRect(Color(0x33000000), b.topLeft + Offset(2 * u, 5 * u), b.size, CornerRadius(16 * u)); drawRoundRect(Color(0xFFB3425A), b.topLeft, b.size, CornerRadius(16 * u)); val s = 30 * u; var x = b.left + s / 2; while (x < b.right - 8 * u) { drawLine(Color(0xFF7E2338).copy(alpha = 0.5f), Offset(x, b.top + 2 * u), Offset(x, b.bottom - 2 * u), 9 * u); x += s }; var y = b.top + s / 2; while (y < b.bottom - 8 * u) { drawLine(Color(0xFF7E2338).copy(alpha = 0.35f), Offset(b.left + 2 * u, y), Offset(b.right - 2 * u, y), 9 * u); y += s }; drawRoundRect(Color(0xFF5E1526), b.topLeft, b.size, CornerRadius(16 * u), style = Stroke(2 * u)) }

private val NUMBER = listOf("no", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve")
internal fun inWords(n: Int) = NUMBER.getOrNull(n) ?: "$n"

/** The learner cuts a bigger slab themselves, from a dot on one side. One piece too many, and the extra tips lie along a straight line. */
@Composable
private fun CutFromASide(stage: Stage, next: () -> Unit) { val n = if (stage.depth >= 4) 9 else 8; val ps = remember { stage.sit(stout(n, stage.rng), 250.0, 250.0).let { q -> val i = q.indices.maxBy { q[it] far q[(it + 1) % n] }; List(n) { q[(it + i + 1) % n] } } }; val dot = remember { mid(ps[n - 1], ps[0]) }
    val cuts = remember { mutableStateListOf<Int>() }; var drag by remember { mutableStateOf<P?>(null) }; var edge by remember { mutableStateOf(false) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Int?>(null) }; var misses by remember { mutableIntStateOf(0) }; var least by remember { mutableStateOf("") }; val sounds = LocalSounds.current; val buzz = rememberBuzz()
    val full = cuts.size == n - 2; val pull by rememberRun("p", stage.still, 900, full); val right = said == 180; val total = 180 * (n - 1)
    // At the end the dot slides along the side to a corner: one piece shrinks to nothing, and the extra 180° with it.
    val slid by rememberRun("own", stage.still, 1100, least == "Nothing")
    fun cut(i: Int) { if (i == 0 || i == n - 1) { edge = true; return }; if (i in cuts) return; edge = false; cuts += i; buzz(); sounds.pop() }
    val say = when { least == "Nothing" -> "Right. From a corner there is 'nothing' to take off."; least.isNotEmpty() -> "At a corner every tip is the slab's 'own'. So how much is extra?"
        right && stage.depth >= 3 -> "From the middle 360° is extra, from a side 180°. From a 'corner'?"; right -> "Yes. At the dot the tips lie along one 'straight' side: half a turn."; misses >= 2 -> "A straight line is a 'half' turn. Half of 360° is '180°'."; said != null -> "The tips lie along one 'straight' side. What does that make?"
        full -> "${inWords(n - 1).replaceFirstChar { it.uppercase() }} pieces make $total°. How much of it is 'not' the slab's own?"; edge -> "That cut runs along the 'edge'. Cut to a corner further away."; cuts.isEmpty() -> "Now 'you' cut, from the dot. Swipe to a corner, or tap it."; else -> "Go on, until 'every' piece has three corners." }
    Deck(say, Ground.MARBLE, pad = { if (full && !right) Typing(typed, "°", { typed = it }) { said = it; if (it == 180) sounds.good() else { sounds.thud(); misses++; typed = "" } } else if (right) { Sum(if (least == "Nothing") "($n − 2) × 180° = ${insideTotal(n)}°" else "${n - 1} × 180° − 180° = ${insideTotal(n)}°"); if (stage.depth >= 3 && least != "Nothing") Bar { for (t in listOf("360°", "180°", "Nothing")) Tab(t) { least = t } } else Go("Go on", onClick = next) } else Sum(if (cuts.size == 0) "1 piece" else "${cuts.size + 1} pieces") }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val v = View.fit(ps, Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), 34 * d, 1.25f * d); val set = rememberGeo()
            fun hit(o: Offset, r: Float) = ps.indices.minBy { (v.at(ps[it]) - o).getDistance() }.takeIf { near(v.at(ps[it]), o, r * d) }
            Canvas(Modifier.fillMaxSize().testTag("slab").semantics { contentDescription = if (least == "Nothing") "A slab with $n sides, cut from one corner into ${n - 2} pieces" else "A slab with $n sides and a dot on one side. ${cuts.size} cuts from the dot" }.finger(onDown = { o -> drag = v.back(o); !full }, onMove = { o, _ -> drag = v.back(o) }, onUp = { o, _ -> drag = null; hit(o, 38f)?.let(::cut) })) { val u = density; val o = ps.map(v::at); val z = slid; val c = mix(v.at(dot), o[0], z)
                val stops = listOf(0) + cuts.sorted() + listOf(n - 1); val m = o.reduce(Offset::plus) / n.toFloat()
                for (pass in 0..1) for ((i, ab) in stops.zipWithNext().withIndex()) { if (i == 0 && z > 0.96f) continue; val (a, b) = ab; val part = listOf(c) + (a..b).map { o[it] }; val q = part.reduce(Offset::plus) / part.size.toFloat(); val by = if (cuts.isEmpty()) Offset.Zero else (q - m) * (0.05f + 0.05f * pull); if (pass == 0) chikki(pathOf(part.map { it + by }), 5 + i, u, 3f) else if (full) stamp(set, "180°", q + by, u, size = 13f, alpha = part(pull, 0.4f, 1f) * if (i == 0) (1 - 2.5f * z).coerceAtLeast(0f) else 1f) }
                for (i in 1 until n - 1) if (i !in cuts) { drawCircle(Color.White.copy(alpha = 0.9f), 7 * u, o[i]); drawCircle(Hue.coral, 7 * u, o[i], style = Stroke(2 * u)) }
                drag?.let { p -> if (!full) { val e = hit(v.at(p), 38f)?.let { o[it] } ?: v.at(p); drawLine(Color.White, c, e, 5 * u, StrokeCap.Round); drawLine(Hue.coral, c, e, 2.4f * u, StrokeCap.Round, dashes(u)); drawCircle(Hue.coral, 5 * u, e) } }
                if (right && least != "Nothing") { val from = (ps[0] - dot).dir; empty(c, from, 180.0, 40 * u, u); stamp(set, "180°", c + ray(from + 90) * (25 * u), u, Hue.coral, size = 16f) }
                drawCircle(Color.White, 9 * u, c); drawCircle(Color(0xFF3A2016), 6 * u, c) }
            if (!full) for (i in 0 until n) if (i !in cuts) QuietSpot("Cut to corner ${i + 1}", v.at(ps[i])) { cut(i) } } } }
