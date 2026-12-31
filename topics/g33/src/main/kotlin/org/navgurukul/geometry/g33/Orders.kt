package org.navgurukul.geometry.g33

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Blade
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Scene3
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.min
import kotlin.random.Random

/** Five faces of a cube always hold two facing pairs, and facing faces leave sides that run the same way. */
internal fun alikePairs(ps: List<P>): List<Pair<Int, Int>> = ps.indices.flatMap { i -> (i + 1 until ps.size).map { i to it } }.filter { (i, j) -> val u = (ps[(i + 1) % ps.size] - ps[i]).unit; val v = (ps[(j + 1) % ps.size] - ps[j]).unit; abs(u cross v) < 0.02 }

/** What comes in at the desk. */
internal enum class Slip(val body: Body, val what: String, val yes: Boolean, val ps: List<P>) {
    SIX(Body(Form3.CUBE, 5.0), "six equal sides", true, Outlines.plain(Sort.SIX)), SEVEN(Body(Form3.CUBE, 5.0), "seven sides", false, org.navgurukul.geometry.core.geo.regular(7, P.O, 1.1, 90.0)),
    FIVE(Body(Form3.CUBE, 5.0), "five equal sides, equal corners", false, Outlines.plain(Sort.FIVE)), CORNER(Body(Form3.CUBE, 5.0), "a triangle with a square corner", false, listOf(P(-1.0, -0.8), P(1.1, -0.8), P(-1.0, 0.9))),
    BAR(Body(Form3.BAR, 3.0, 5.0), "seven sides", true, org.navgurukul.geometry.core.geo.regular(7, P.O, 1.1, 90.0)) }

/** The order desk of the soap maker: some orders she must refuse, and she has to say why. */
@Composable internal fun OrdersWay(stage: Stage) { val slips = remember { if (stage.depth <= 3) listOf(Slip.SIX, Slip.SEVEN, Slip.FIVE) else listOf(Slip.CORNER, Slip.BAR) }; var nth by remember { mutableIntStateOf(0) }; var took by remember { mutableStateOf<Boolean?>(null) }; val slip = slips[nth]; val who = remember { stage.scene(Life.SHOP, Life.ART).who }
    fun next() { if (nth + 1 == slips.size) stage.done(Keep.orders(stage.depth)) else { nth++; took = null; stage.asked() } }
    val last = nth + 1 == slips.size; val t = took
    if (t == null) Desk(stage, slip, nth, who) { yes -> took = yes; stage.answered(Plain(Make.CAN, if (slip.yes) 0.50 else 0.60, if (slip.yes) "yes" else "never", if (slip == Slip.SIX) mapOf(Bug.LEVEL to "never") else emptyMap()), if (yes) "yes" else "never", guess = 0.5, stage = stage.depth) }
    else when (slip) { Slip.SIX -> MakeSix(stage, t, last) { next() }; Slip.SEVEN, Slip.BAR -> Tally(stage, slip, t, last) { next() }; Slip.FIVE -> RunAlike(stage, t, last) { next() }; Slip.CORNER -> NearSquare(stage, t, last) { next() } } }

/** An order on paper. [stamp]: true for sent, false for refused. */
private fun DrawScope.slip(set: GeoSetter, path: Path, r: Rect, s: Slip, px: Float, stamp: Boolean?, t: Float = 1f) { paper(r, px, Color(0xFFFFF6E4)); val small = r.height < 130 * px; drawLine(Color(0x33A05A2C), Offset(r.left + 12 * px, r.top + r.height * 0.13f), Offset(r.right - 12 * px, r.top + r.height * 0.13f), px); drawCircle(Color(0xFF210D2B), (if (small) 3 else 5) * px, Offset(r.center.x, r.top + r.height * 0.065f))
    val plot = plotIn(s.ps, Rect(r.left, r.top + r.height * 0.14f, r.right, r.bottom - (if (small) 0f else 34 * px)), 0.66f); path.shape(s.ps.map(plot::at)); drawPath(path, Color(0xFFFFC861)); drawPath(path, Color(0xFF3A1A08), style = Stroke((if (small) 2.4f else 4f) * px, join = StrokeJoin.Round))
    if (s == Slip.CORNER) { val o = plot.at(s.ps[0]); val q = (if (small) 7 else 16) * px; drawLine(Color(0xFF3A1A08), o + Offset(q, 0f), o + Offset(q, -q), 2 * px); drawLine(Color(0xFF3A1A08), o + Offset(0f, -q), o + Offset(q, -q), 2 * px) }
    if (!small) geo(set, "one cut, from ${s.body.form.a}", Offset(r.center.x, r.bottom - 20 * px), org.navgurukul.geometry.kit.sans(17.sp, Color(0xFF3A1A08), androidx.compose.ui.text.font.FontWeight.SemiBold))
    if (stamp != null && t > 0) { val c = if (stamp) Color(0xFF14804A) else Color(0xFFC21F3A); val m = r.center + Offset(0f, r.height * 0.05f); val k = (if (small) 0.44f else 1f) * (2f - t); rotate(-14f, m) { val w = 118 * px * k; val h = 44 * px * k; drawRoundRect(Color(0xE6FFF6E4), m - Offset(w / 2, h / 2), Size(w, h), androidx.compose.ui.geometry.CornerRadius(9 * px * k)); drawRoundRect(c, m - Offset(w / 2, h / 2), Size(w, h), androidx.compose.ui.geometry.CornerRadius(9 * px * k), style = Stroke(3.4f * px * k)); geo(set, if (stamp) "SENT" else "NEVER", m, display((25 * k).sp, c)) } } }
private fun small(s: Size, px: Float) = Rect(s.width - 98 * px, 4 * px, s.width - 14 * px, 96 * px)

@Composable private fun Desk(stage: Stage, slip: Slip, nth: Int, who: String, onSay: (Boolean) -> Unit) { val light = Light.PLUM; val lean = remember(slip) { stage.rng.nextFloat() * 5 - 2.5f }; val m = remember(slip) { Model(slip.body.solid) }
    val say = when (slip) { Slip.SIX -> "$who orders '${slip.what}', from one cut of a cube. Take it, or refuse?"; Slip.SEVEN -> "Next: 'seven sides', from one cut of a cube. Take it, or refuse?"; Slip.FIVE -> "All five sides equal, all five 'corners' equal. Take it, or refuse?"; Slip.CORNER -> "$who orders a triangle with a 'square corner'. Can one cut of a cube do it?"; Slip.BAR -> "'Seven sides' again, but from a six-sided bar. Take it, or refuse?" }
    Place(say, light, high = 74, pad = { Reach { Pick("Refuse it", light) { onSay(false) }; Pick("Take it", light) { onSay(true) } } }) { val px = dp(1.dp); val set = rememberGeo(); val path = remember { Path() }
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "An order: ${slip.what}, one cut from ${slip.body.form.a}." }) { val y = size.height * 0.80f; drawRect(Color(0xFF35163E), Offset(0f, y), Size(size.width, size.height - y + 200 * px)); drawLine(Color(0x55FFC861), Offset(0f, y), Offset(size.width, y), 2 * px)
            drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0x40FFC861), Color.Transparent), Offset(size.width * 0.42f, size.height * 0.35f), size.width * 0.75f), size.width * 0.75f, Offset(size.width * 0.42f, size.height * 0.35f))
            val w = min(size.width * 0.70f, size.height * 0.62f); val r = Rect(Offset(size.width * 0.42f - w / 2, size.height * 0.05f), Size(w, w * 1.08f)); rotate(lean, r.center) { slip(set, path, r, slip, px, null) }
            val k = min(size.width * 0.17f, size.height * 0.13f) / slip.body.solid.reach.toFloat(); val v = sight(30.0, 20.0, slip.body.solid.middle, Offset(size.width * 0.79f, y - 4 * px), k); val g = v.at(V3.O); drawOval(Color(0x55000000), Offset(g.x - 52 * px, g.y - 13 * px), Size(104 * px, 30 * px)); body(v, m) { Dye.of(it) }; numbers(v, set, m, high = 1.5) { true } } } }

/** Six equal sides: it can be done, so make it. */
@Composable private fun MakeSix(stage: Stage, took: Boolean, last: Boolean, onDone: () -> Unit) { val light = Light.PLUM; val s = remember { Soap(Slip.SIX.body, 15.0, stage.still) }; var tries by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val c = s.cut; val met = c != null && Aim.EVEN.met(c); val set = rememberGeo(); val note = remember { Path() }; val stamp = rememberRun(if (met && s.ready) true else null, stage.still, 420)
    val help = remember(tries, s.turn, s.step, s.moving) { if (tries < 1 && took || s.step != Soap.Step.CUT || s.moving) null else Aim.marks(s, Aim.EVEN) }
    LaunchedEffect(c) { if (c != null) s.openUp() }; LaunchedEffect(s.ready) { if (s.ready) { if (met) sounds.good() else sounds.thud() } }
    val say = when { s.ready && met -> "'Six equal sides', from a block of squares. It is sent."; s.ready -> "'${c!!.sum}'" + if (c.straight == 6) ", but not all equal. Try the middle marks." else ". It has to touch 'all six' faces."; c != null -> "Let's see."; s.missed -> s.miss("the soap")
        s.marks -> if (s.first == null) "Tap where the wire goes 'in'." else "Now tap where it comes 'out'."; help != null -> "Pull the wire through the two 'bright marks'."; tries > 0 || !took -> if (took) "Turn an upright 'edge' to you. Cut across it, top to bottom." else "Not so fast. Turn an upright 'edge' to you, then cut across it."; else -> "Taken. Now make it: turn the block, pull the 'wire'." }
    Place(say, light, high = 74, pad = { if (s.ready) { if (met) Go(if (last) "Keep it" else "Next order", light) { onDone() } else Go("Mend it", light) { tries++; s.mend() } } else if (s.step == Soap.Step.CUT) Pick(if (s.marks) "Pull by hand" else "Tap marks instead", light) { s.useMarks(!s.marks) } }) {
        SoapBench(s, light, glow = help.orEmpty(), still = stage.still, set = set) { l, _ -> slip(set, note, small(size, l.px), Slip.SIX, l.px, if (met && s.ready) true else null, stamp.value) } } }

/** A block that can be turned and seen from below, face by face. */
@Stable private class Looked(val body: Body, private val still: Boolean) { val model = Model(body.solid); val got = mutableStateListOf<Int>(); var turn by mutableDoubleStateOf(30.0); private set; var lift by mutableDoubleStateOf(24.0); private set; private var turnTo by mutableStateOf<Double?>(null); private var liftTo by mutableDoubleStateOf(24.0)
    val moving get() = turnTo != null || lift != liftTo; val below get() = liftTo < 0
    fun turnBy(d: Double) { turnTo = null; turn += d }
    fun step(by: Int) { turnTo = (turnTo ?: turn) + by * 60; hop() }
    fun flip() { liftTo = if (below) 24.0 else -32.0; hop() }
    private fun hop() { if (still) { turnTo?.let { turn = it }; turnTo = null; lift = liftTo } }
    fun pass(dt: Float) { turnTo?.let { t -> val d = t - turn; if (abs(d) < 0.3) { turn = t; turnTo = null } else turn += d * (1 - exp(-dt * 9.0)) }; val d = liftTo - lift; lift = if (abs(d) < 0.3) liftTo else lift + d * (1 - exp(-dt * 8.0)) } }

/** Which faces can leave a side? Tap them all, and count. */
@Composable private fun Tally(stage: Stage, slip: Slip, took: Boolean, last: Boolean, onDone: () -> Unit) { val light = Light.PLUM; val b = remember { Looked(slip.body, stage.still) }; val all = slip.body.solid.faceCount; val set = rememberGeo(); val path = remember { Path() }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); var cut by remember { mutableStateOf(false) }; val full = b.got.size == all; val stamp = rememberRun(if (full) true else null, stage.still, 420, 250)
    LaunchedEffect(full) { if (full) sounds.good() }; val n = b.got.size
    if (cut) { SevenCut(stage, light, last, onDone); return }
    fun take(i: Int) { if (i !in b.got) { b.got += i; sounds.note(300.0 + 40 * b.got.size); buzz() } }
    val say = if (full) (if (slip.yes) "'Eight' faces, so up to eight sides. Seven can be done." else "'Six' faces, so six sides at most. A seventh has nowhere to come from.") else if (n == 0) (if (took == slip.yes) (if (took) "Taken. " else "Refused. ") + "Now show why: tap every 'face' that could leave a side." else "Are you sure? Tap every 'face' that could leave a side.") else "Each face leaves one side at most. '$n' so far${if (n >= 3) ": look behind and below" else ""}."
    Place(say, light, high = 74, pad = { if (full) Go(if (slip.yes) "Cut it" else if (last) "Keep it" else "Next order", light) { if (slip.yes) cut = true else onDone() } else Pick(if (b.below) "Look from above" else "Look from below", light) { b.flip() } }) { val px = dp(1.dp); val s = constraints.box(); val stir by remember { derivedStateOf { b.moving } }; rememberFrames(on = stir) { b.pass(it) }; val c = Offset(s.width / 2, s.height * 0.43f); val k = min(s.width * 0.40f, s.height * 0.33f) / b.body.solid.reach.toFloat(); fun view() = sight(b.turn, b.lift, b.body.solid.middle, c, k)
        fun faceAt(at: Offset): Int? { b.model.lay(view(), null); return b.model.s.faces.indices.filter { b.model.front[it] }.firstOrNull { i -> val f = b.model.s.faces[i]; var odd = false; for (j in f.indices) { val p = f[j]; val q = f[(j + 1) % f.size]; val x = b.model.xs; val y = b.model.ys; if ((y[p] > at.y) != (y[q] > at.y) && at.x < (x[q] - x[p]) * (at.y - y[p]) / (y[q] - y[p]) + x[p]) odd = !odd }; odd }?.let { b.model.s.skins[it] } }
        Canvas(Modifier.fillMaxSize().testTag("faces").semantics { contentDescription = "${slip.body.form.a.cap()} seen from ${if (b.below) "below" else "above"}. $n of its faces are counted." }.fingerFor(Unit, onDown = { true }, onMove = { _, by -> b.turnBy(-by.x / px * 0.6) }, onUp = { at, tapped -> if (tapped) faceAt(at)?.let(::take) })) { val v = view()
            drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0x38FFC861), Color.Transparent), c, size.width * 0.6f), size.width * 0.6f, c); val g = c + Offset(0f, k * b.body.solid.reach.toFloat() * 1.12f); drawOval(Color(0x44000000), Offset(g.x - 80 * px, g.y - 9 * px), Size(160 * px, 20 * px))
            body(v, b.model) { if (it in b.got) Dye.of(it) else Color(0xFFF1E8F4) }; numbers(v, set, b.model, high = b.body.w * 0.34) { it in b.got }
            // A place for every side that was ordered, one filled by each face.
            val want = 7; val gap = min(42 * px, (size.width - 40 * px) / maxOf(want, all)); val shown = maxOf(want, if (full) all else want); val x0 = size.width / 2 - gap * (shown - 1) / 2; val y = size.height - 34 * px
            for (i in 0 until shown) { val o = Offset(x0 + i * gap, y); val skin = b.got.getOrNull(i); if (skin != null) { drawCircle(Color.White, gap * 0.43f, o); drawCircle(Dye.of(skin), gap * 0.37f, o); geo(set, "${skin + 1}", o, display(18.sp, Color.White)) } else { drawCircle(light.ink.copy(alpha = 0.8f), gap * 0.38f, o, style = Stroke(2 * px, pathEffect = dash(px))); if (full) for (d in listOf(-1f, 1f)) drawLine(Color(0xFFFF8095), o + Offset(-6 * px, -6 * px * d), o + Offset(6 * px, 6 * px * d), 3 * px, StrokeCap.Round) } }
            slip(set, path, small(size, px), slip, px, if (full) slip.yes else null, stamp.value) }
        val y = c.y + k * b.body.solid.reach.toFloat() * 0.98f; Arrow(Offset(34 * px, y), true, light) { b.step(1) }; Arrow(Offset(s.width - 34 * px, y), false, light) { b.step(-1) }
        if (!stir) { val v = view(); val sol = b.body.solid; for (i in sol.faces.indices) if ((b.model.normals[i] dot v.toward) > 0.12 && sol.skins[i] !in b.got) QuietSpot("Count face ${sol.skins[i] + 1}", v.at(sol.middle(i)), 30.dp) { take(sol.skins[i]) } } } }

/** One cut of a six-sided bar that touches seven of its eight faces. */
internal val SEVENTH: Blade by lazy { val b = Slip.BAR.body; val r = Random(5); var best: Blade? = null; var most = 0.0; repeat(6000) { val n = V3(r.nextDouble() * 2 - 1, r.nextDouble() * 2 - 1, r.nextDouble()); if (n.len > 0.2) { val bl = Blade(b.solid.middle + V3(r.nextDouble() - 0.5, r.nextDouble() - 0.5, r.nextDouble() - 0.5) * 2.0, n); val c = Cut(b, bl); if (c.straight == 7 && c.curves == 0) { val l = c.sides.minOf { it.ps[0] far it.ps[1] }; if (l > most) { most = l; best = bl } } } }; best!! }
@Composable private fun SevenCut(stage: Stage, light: Light, last: Boolean, onDone: () -> Unit) { val s = remember { Soap(Slip.BAR.body, 40.0, stage.still, fixed = SEVENTH) }; LaunchedEffect(Unit) { s.openUp() }; val set = rememberGeo(); val note = remember { Path() }; val stamp = rememberRun(if (s.ready) true else null, stage.still, 420)
    Place(if (s.ready) "'7 sides': this cut missed only one of the eight faces." else "The wire goes in through one end and out through the other.", light, high = 74, pad = { if (s.ready) Go(if (last) "Keep it" else "Next order", light) { onDone() } }) { SoapBench(s, light, locked = true, still = stage.still, set = set) { l, _ -> slip(set, note, small(size, l.px), Slip.BAR, l.px, if (s.ready) true else null, stamp.value) } } }

/** A five-sided cut that really comes out of a cube. */
internal val FIVED: Cut by lazy { val b = Slip.FIVE.body; val e = Edge(b.solid.corners, 45.0, b.solid.middle); val h = 2.5; Cut(b, e.blade(P(-e.outline.maxOf { it.x }, 1.0), P(e.outline.maxOf { it.x } * 0.45, -h))).let { c -> if (c.straight == 5) c else { val r = Random(3); var k = c; while (k.straight != 5 || !Make.fair(k)) k = Cut(b, Blade(b.solid.middle + V3(r.nextDouble() - 0.5, r.nextDouble() - 0.5, r.nextDouble() - 0.5) * 2.0, V3(r.nextDouble() * 2 - 1, r.nextDouble() * 2 - 1, r.nextDouble() + 0.1))); k } } }

/** Five sides from a cube: two pairs run alike. In the shape that was ordered none do. */
@Composable private fun RunAlike(stage: Stage, took: Boolean, last: Boolean, onDone: () -> Unit) { val light = Light.PLUM; val cut = FIVED; val ps = remember { cut.sides.map { it.ps[0] } }; val pairs = remember { alikePairs(ps) }; val found = remember { mutableStateListOf<Pair<Int, Int>>() }; var first by remember { mutableStateOf<Int?>(null) }; var miss by remember { mutableStateOf<Pair<Int, Int>?>(null) }; var part by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val even = Slip.FIVE.ps; val end = part == 2; val stamp = rememberRun(if (end) true else null, stage.still, 420, 200); val now = if (part == 0) ps else even
    fun tap(i: Int) { if (part == 0 && found.any { it.first == i || it.second == i } || end) return; val f = first; if (f == null || f == i) { first = if (f == i) null else i; miss = null; buzz(); return }; val p = min(f, i) to maxOf(f, i); first = null; if (part == 0 && p in pairs) { found += p; miss = null; sounds.note(360.0 + 80 * found.size); if (found.size == pairs.size) sounds.good() } else { miss = p; sounds.thud() } }
    val both = found.size == pairs.size
    val say = when { part == 0 && both -> "'Two pairs'. Any five faces of a cube hold two facing pairs."; part == 0 && miss != null -> "Those two 'meet'. Look for two that never would."; part == 0 && found.isNotEmpty() -> "Faces ${cut.sides[found[0].first].skin + 1} and ${cut.sides[found[0].second].skin + 1} face each other. Find the other 'pair'."
        part == 0 -> (if (took) "Here is five from a cube. " else "Show why. This five came from a cube. ") + "Tap two sides that 'run alike'."; end -> "'Never'. Five sides from a cube hold two pairs, and this has none."; miss != null -> "Those two 'meet' as well. Any others?"; else -> "Now the order. Tap two sides that 'run alike', or say there are none." }
    Place(say, light, high = 74, pad = { if (part == 0) { if (both) Go("Go on", light) { part = 1; first = null; miss = null } } else if (end) Go(if (last) "Keep it" else "Next order", light) { onDone() } else Pick("There are none", light) { part = 2; miss = null; sounds.good() } }) { val px = dp(1.dp); val s = constraints.box(); val set = rememberGeo(); val path = remember { Path() }; val r = Rect(16 * px, 6 * px, s.width - 16 * px, s.height - 4 * px); val plot = remember(part > 0, s) { plotIn(now, r, 0.68f) }; val mids = now.indices.map { plot.at((now[it] + now[(it + 1) % now.size]) / 2.0) }
        Canvas(Modifier.fillMaxSize().testTag("sides").semantics { contentDescription = if (part == 0) "A five-sided face cut from a cube. ${found.size} pairs that run alike are found." else "The five-sided shape that was ordered." }.fingerFor(part, onDown = { true }, onUp = { at, tapped -> if (tapped) { val i = now.indices.minBy { j -> val a = plot.at(now[j]); val d = plot.at(now[(j + 1) % now.size]) - a; val t = (((at - a).x * d.x + (at - a).y * d.y) / d.getDistanceSquared()).coerceIn(0f, 1f); (at - a - d * t).getDistance() }; tap(i) } })) {
            paper(r, px, Color(0xFFFFF6E4)); path.shape(now.map(plot::at)); drawPath(path, if (part == 0) Dye.SOAP else Color(0xFFFFDF9E))
            fun side(i: Int, w: Float, c: Color) = drawLine(c, plot.at(now[i]), plot.at(now[(i + 1) % now.size]), w * px, StrokeCap.Round)
            // Pairs are carried on as long lines, so that the eye can run along them.
            fun on(p: Pair<Int, Int>, c: Color) { for (i in listOf(p.first, p.second)) { val a = plot.at(now[i]); val b = plot.at(now[(i + 1) % now.size]); val d = (b - a) / (b - a).getDistance(); drawLine(c, a - d * (400 * px), b + d * (400 * px), 2 * px, pathEffect = dash(px)) } }
            clip(r) { for (p in found) if (part == 0) on(p, Color(0xFF7A2A55)); miss?.let { on(it, Color(0xFFC21F3A)); val a = now[it.first]; val b = now[(it.first + 1) % now.size]; val q = now[it.second]; val e = now[(it.second + 1) % now.size]; val z = org.navgurukul.geometry.core.geo.meet(a, b, q, e); if (z != null) { val o = plot.at(z); drawCircle(Color(0xFFC21F3A), 7 * px, o) } } }
            for (i in now.indices) side(i, if (part == 0) 11f else 7f, Color(0xFF2A1B45)); for (i in now.indices) { val lit = first == i; side(i, if (part == 0) 7.5f else 3f, if (part == 0) Dye.of(cut.sides[i].skin) else Color(0xFFFFC861)); if (lit) { side(i, 15f, Color(0xFF2A1B45)); side(i, 10f, Color.White) } }
            if (part == 0) for (i in now.indices) { val o = mids[i] + (mids[i] - plot.at(now.reduce(P::plus) / now.size.toDouble())).let { it / it.getDistance() } * (22 * px); badge(set, o, "${cut.sides[i].skin + 1}", Dye.of(cut.sides[i].skin), px) }
            if (end) { val m = r.center; val t = stamp.value; if (t > 0) rotate(-12f, m) { val k = 2f - t; val c = Color(0xFFC21F3A); drawRoundRect(Color(0xE6FFF6E4), m - Offset(75 * px * k, 28 * px * k), Size(150 * px * k, 56 * px * k), androidx.compose.ui.geometry.CornerRadius(11 * px)); drawRoundRect(c, m - Offset(75 * px * k, 28 * px * k), Size(150 * px * k, 56 * px * k), androidx.compose.ui.geometry.CornerRadius(11 * px), style = Stroke(4 * px)); geo(set, "NEVER", m, display((32 * k).sp, c)) } } }
        for (i in now.indices) QuietSpot("Side ${i + 1}", mids[i], 44.dp) { tap(i) } } }
private inline fun DrawScope.clip(r: Rect, block: DrawScope.() -> Unit) { drawContext.canvas.save(); drawContext.canvas.clipRect(r.left, r.top, r.right, r.bottom); block(); drawContext.canvas.restore() }

/** A corner comes off a cube. How near to a square corner can the cut go? */
@Composable private fun NearSquare(stage: Stage, took: Boolean, last: Boolean, onDone: () -> Unit) { val light = Light.PLUM; val at = remember { mutableStateListOf(3.0, 3.0, 3.0) }; var pick by remember { mutableIntStateOf(0) }; var best by remember { mutableDoubleStateOf(60.0) }; var moves by remember { mutableIntStateOf(0) }; var sure by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val sh = Shave(at[0], at[1], at[2]); val g22 = remember { stage.knows("g22") }; val body = Slip.CORNER.body; val model = remember { Model(body.solid) }; val stamp = rememberRun(if (sure) true else null, stage.still, 420, 200)
    // The corner nearest to us, above on the right: its three edges run left, back and down.
    val tip = V3(-2.5, -2.5, 5.0); val ways = listOf(V3(0.0, 0.0, -1.0), V3(1.0, 0.0, 0.0), V3(0.0, 1.0, 0.0)); fun bead(i: Int) = tip + ways[i] * at[i]
    val angles = listOf(sh.atA, sh.atB, sh.atC)
    fun slide(i: Int, to: Double) { val v = to.coerceIn(1.0, 5.0); if (v == at[i]) return; at[i] = v; moves++; buzz(); best = maxOf(best, Shave(at[0], at[1], at[2]).biggest) }
    val top = angles.indices.maxBy { angles[it] }; val sq = listOf(sh.ab2, sh.bc2, sh.ca2); val opp = listOf(sh.bc2, sh.ca2, sh.ab2)[top]; val near = listOf(listOf(sh.ab2, sh.ca2), listOf(sh.ab2, sh.bc2), listOf(sh.bc2, sh.ca2))[top]
    val say = when { sure && g22 -> "Squares on its sides: ${num(near[0])} + ${num(near[1])} is 'more' than ${num(opp)}. At 90° it is equal."; sure -> "'Never'. At 90° the bead sits on the corner, and nothing comes off."; moves == 0 -> (if (took) "Taken. Then find it: slide" else "Refused. Now test it: slide") + " the 'beads'. How near to 90° can you get?"
        best > 87 -> "'${num(best)}°': so near, and still not 90. Is there a way?"; best > 80 -> "'${num(best)}°' is your nearest. Go on."; else -> "Your nearest is '${num(best)}°'. Which bead helps?" }
    Place(say, light, high = 74, pad = { if (sure) Go(if (last) "Keep it" else "Next order", light) { onDone() } else Reach { Pick("−1", light, says = "Bead nearer") { slide(pick, at[pick] - 1) }; Go("Never", light, enabled = best > 80) { sure = true; sounds.good() }; Pick("+1", light, says = "Bead further") { slide(pick, at[pick] + 1) } } }) { val px = dp(1.dp); val s = constraints.box(); val set = rememberGeo(); val path = remember { Path() }; val k = min(s.width * 0.80f / 7.2f, s.height * 0.62f / 7.4f); val v = remember(s) { sight(-38.0, 32.0, body.solid.middle, Offset(s.width / 2, s.height * 0.58f), k) }; var held by remember { mutableIntStateOf(-1) }
        Canvas(Modifier.fillMaxSize().testTag("corner").semantics { contentDescription = "A corner is cut off a cube, ${num(at[0])}, ${num(at[1])} and ${num(at[2])} centimetres along its edges. The biggest corner of the cut is ${num(sh.biggest)} degrees." }.fingerFor(sure, onDown = { p -> held = if (sure) -1 else (0..2).minBy { (v.at(bead(it)) - p).getDistance() }.takeIf { (v.at(bead(it)) - p).getDistance() < 60 * px } ?: -1; if (held >= 0) pick = held; held >= 0 },
            onMove = { p, _ -> if (held >= 0) { val o = v.at(tip); val d = v.at(tip + ways[held]) - o; slide(held, Math.round(((p - o).x * d.x + (p - o).y * d.y) / d.getDistanceSquared()).toDouble()) } })) {
            val g = v.at(V3.O); drawOval(Color(0x55000000), Offset(g.x - 4.6f * k, g.y - 2.0f * k), Size(9.2f * k, 4.6f * k)); model(v, model, hidden = false, see = 1f) { lerp33(Dye.of(it), 0.45f) }
            // The corner that comes off is drawn as a thin shell; the cut shows through.
            val o = v.at(tip); val b = (0..2).map { v.at(bead(it)) }; path.shape(b); drawPath(path, Dye.SOAP); for ((i, j) in listOf(0 to 1, 1 to 2, 2 to 0)) { drawLine(Dye.INK, b[i], b[j], 8 * px, StrokeCap.Round); drawLine(Dye.LINE, b[i], b[j], 4.6f * px, StrokeCap.Round) }
            for (i in 0..2) drawLine(Color.White.copy(alpha = 0.8f), o, b[i], 2.2f * px, pathEffect = dash(px))
            run { val a = b[top]; val p = b[(top + 1) % 3]; val q = b[(top + 2) % 3]; val r = 24 * px; val u = (p - a) / (p - a).getDistance() * r; val w = (q - a) / (q - a).getDistance() * r; path.shape(listOf(a, a + u * 1.5f, a + w * 1.5f)); drawPath(path, light.go) }
            for (i in 0..2) { val on = i == pick && !sure; drawCircle(Color.White, (if (on) 18 else 15) * px, b[i]); drawCircle(if (on) Color(0xFF9B1D63) else Dye.INK, (if (on) 15f else 12.5f) * px, b[i]); geo(set, num(at[i]), b[i], display(17.sp, Color.White)) }
            // The face itself, looked at straight, with its biggest corner written in.
            val flat = triangle33(sh); val r = Rect(12 * px, size.height * 0.02f, 124 * px, size.height * 0.02f + 104 * px); paper(r, px, Color(0xFFFFF6E4)); val plot = plotIn(flat, Rect(r.left, r.top, r.right, r.bottom - 26 * px), 0.78f); path.shape(flat.map(plot::at)); drawPath(path, Color.White); drawPath(path, Dye.LINE, style = Stroke(2.6f * px, join = StrokeJoin.Round)); val a = plot.at(flat[top]); run { val p = plot.at(flat[(top + 1) % 3]); val q = plot.at(flat[(top + 2) % 3]); val z = 11 * px; path.shape(listOf(a, a + (p - a) / (p - a).getDistance() * z, a + (q - a) / (q - a).getDistance() * z)); drawPath(path, light.go) }; geo(set, "${num(sh.biggest)}°", Offset(r.center.x, r.bottom - 15 * px), display(20.sp, Dye.INK))
            slip(set, path, small(size, px), Slip.CORNER, px, if (sure) false else null, stamp.value) }
        if (!sure) for (i in 0..2) QuietSpot("${listOf("Lower", "Right", "Back")[i]} bead, ${num(at[i])} centimetres from the corner", v.at(bead(i)), 40.dp) { pick = i } } }
private fun lerp33(c: Color, t: Float) = androidx.compose.ui.graphics.lerp(c, Color(0xFF3B1B45), t * 0.4f)
/** The cut-off triangle seen square on: corner on edge a, then b, then c. */
internal fun triangle33(s: Shave): List<P> { val ab = kotlin.math.sqrt(s.ab2); val ca = kotlin.math.sqrt(s.ca2); return listOf(P.O, P(ab, 0.0), P.polar(ca, s.atA)).let { t -> val j = t.indices.maxBy { i -> t[i] far t[(i + 1) % 3] }; val d = t[(j + 1) % 3] - t[j]; val turn = -atan2(d.y, d.x) * 180 / PI; t.map { org.navgurukul.geometry.core.geo.spin(it, t[j], turn) } } }
