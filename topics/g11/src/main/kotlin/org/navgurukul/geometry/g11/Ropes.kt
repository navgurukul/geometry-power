package org.navgurukul.geometry.g11

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietSpot

import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.tall
import org.navgurukul.geometry.kit.wakes

/** A school field: short grass, two thick ropes, white tiles with shapes in lime. */
private object Field { val grass = Color(0xFFA9CF6B); val dark = Color(0xFF96BF58); val blade = Color(0xFF7FA945); val ink = Color(0xFF1E3310); val glow = Color(0xFF7A1631); val red = Color(0xFFD02B3F); val redLight = Color(0xFFFFB0B0); val redDark = Color(0xFF7C1020); val blue = Color(0xFF2756C9); val blueLight = Color(0xFFB4CBFF); val blueDark = Color(0xFF12307C); val green = Color(0xFF6A3FA0); val greenLight = Color(0xFFD9C2F5); val greenDark = Color(0xFF3B1E63); val tile = Color(0xFFFFFDF4); val tileEdge = Color(0xFFD5CDB4); val main = Color(0xFFB3223A) }
private class Rope(val vow: Vow, val kind: Kind, val dye: Color, val light: Color, val dark: Color)
private val RED = Rope(Vow.BOX, Kind.RECTANGLE, Field.red, Field.redLight, Field.redDark); private val BLUE = Rope(Vow.EVEN, Kind.RHOMBUS, Field.blue, Field.blueLight, Field.blueDark); private val ALLROPE = Rope(Vow.BOTH_PARALLEL, Kind.PARALLELOGRAM, Field.green, Field.greenLight, Field.greenDark)

/** A twisted rope along a path, with its shadow on the grass. */
private fun DrawScope.rope(p: Path, r: Rope, taut: Float = 0f) { val w = 9.dp.toPx(); translate(1f, 4.dp.toPx()) { drawPath(p, Color.Black.copy(alpha = 0.16f), style = Stroke(w)) }; drawPath(p, r.dark, style = Stroke(w)); drawPath(p, r.dye, style = Stroke(w * 0.78f)); drawPath(p, r.light.copy(alpha = 0.75f), style = Stroke(w * 0.62f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.30f, w * 0.75f), taut * w))) }
private fun DrawScope.knot(o: Offset, r: Rope, held: Float, hint: Float) { if (hint >= 0f) drawCircle(Color.White.copy(alpha = 0.45f), (22 + 5 * hint + 6 * held).dp.toPx(), o); for (s in listOf(-1f, 1f)) { val e = o + Offset(s * 17.dp.toPx(), 9.dp.toPx()); drawLine(r.dark, o, e, 9.dp.toPx(), StrokeCap.Round); drawLine(r.dye, o, e, 6.5.dp.toPx(), StrokeCap.Round); drawCircle(r.light, 3.dp.toPx(), e) }; drawCircle(r.dark, 11.dp.toPx(), o); drawCircle(r.dye, 9.dp.toPx(), o); drawCircle(r.light, 3.dp.toPx(), o - Offset(3.dp.toPx(), 3.dp.toPx())) }

/** One tile: a shape and what it keeps. */
internal class Tile(val q: List<P>, val kind: Kind) { val bits = vows(q, 1e-7); private val far = q.maxOf { it.len }; val fit = q.map { it / far } }
internal fun DrawScope.tile(c: Offset, s: Float, t: Tile, lift: Float = 0f, edge: Color? = null, show: Set<Mark> = if (s > 60.dp.toPx()) BIG else LITTLE) { val a = c - Offset(s / 2, s / 2) - Offset(0f, lift * 6.dp.toPx()); val r = CornerRadius(s * 0.16f); drawRoundRect(Color.Black.copy(alpha = 0.20f), a + Offset(0f, (3 + 7 * lift).dp.toPx()), Size(s, s), r); drawRoundRect(Field.tileEdge, a, Size(s, s), r); drawRoundRect(Field.tile, a + Offset(1.5f, 1.5f), Size(s - 3, s - 5), r); if (edge != null) drawRoundRect(edge, a, Size(s, s), r, style = Stroke(3.dp.toPx()))
    val plot = Plot(Rect(a.x + s * 0.09f, a.y + s * 0.07f, a.x + s * 0.91f, a.y + s * 0.89f), Span(P(-1.0, -1.0), P(1.0, 1.0))); val ps = t.fit.map(plot::at); drawPath(outline(ps), Color(0xFFFFC94D).copy(alpha = 0.75f)); marks(plot, t.fit, t.bits, show, nook = if (s > 60.dp.toPx()) 8.dp else 5.5.dp, fine = s <= 60.dp.toPx()); drawPath(outline(ps), Wood.thread, style = Stroke(2.4.dp.toPx(), join = StrokeJoin.Round)) }

private val BIG = setOf(Mark.EQUAL, Mark.CORNERS)
private val LITTLE = setOf(Mark.CORNERS)

internal enum class Zone { OUT, RED, BLUE, BOTH }
private enum class Tug { SORT, BOTH, NAMED, WRAP, ASK, END }
/** "Two ropes, eight tiles": each rope wants all tiles that keep its promise. Both pull at the squares, until the ropes cross. */
@Composable internal fun TwoRopes(stage: Stage) { if (stage.depth >= 3) { LostLabels(stage); return }
    val tiles = remember { val r = stage.rng; fun lean() = listOf(20.0, 28.0, -24.0, 35.0).random(r)
        fun box(w: Double, h: Double, t: Double) = listOf(P(-w, -h), P(w, -h), P(w, h), P(-w, h)).map { spin(it, P.O, t) }
        listOf(Tile(box(1.0, 1.0, 0.0), Kind.SQUARE), Tile(listOf(0.0, 12.0).random(r).let { t -> evenSided(90.0).map { spin(it, P.O, t) } }, Kind.SQUARE), Tile(box(1.6, 0.8, if (r.nextBoolean()) 0.0 else 90.0), Kind.RECTANGLE), Tile(box(1.5, 0.9, lean()), Kind.RECTANGLE), Tile(evenSided(62.0), Kind.RHOMBUS), Tile((35.0 + lean()).let { t -> evenSided(70.0).map { spin(it, P.O, t) } }, Kind.RHOMBUS),
            Tile(listOf(P(-1.5, -0.7), P(0.9, -0.7), P(1.5, 0.7), P(-0.9, 0.7)), Kind.PARALLELOGRAM), if (r.nextBoolean()) Tile(listOf(P(0.0, -1.5), P(0.9, 0.5), P(0.0, 1.1), P(-0.9, 0.5)), Kind.KITE) else Tile(listOf(P(-1.4, -0.7), P(1.4, -0.7), P(0.3, 0.7), P(-1.1, 0.7)), Kind.TRAPEZIUM)).shuffled(r) }
    val where = remember { mutableStateListOf<Zone>().apply { repeat(8) { add(Zone.OUT) } } }; val order = remember { mutableStateListOf<Int>() }; var cross by remember { mutableFloatStateOf(0f) }; var at by remember { mutableStateOf(Tug.SORT) }; var word by remember { mutableStateOf("") }; var held by remember { mutableIntStateOf(-1) }; var picked by remember { mutableIntStateOf(-1) }; var finger by remember { mutableStateOf(Offset.Zero) }; var pull by remember { mutableIntStateOf(0) }; var knot by remember { mutableStateOf<Offset?>(null) }; var wrap by remember { mutableFloatStateOf(0f) }; var miss by remember { mutableStateOf(emptySet<Int>()) }; var said by remember { mutableStateOf("") }
    val sound = LocalSounds.current; val buzz = rememberBuzz(); val still = LocalStill.current; val set = rememberGeo(); LaunchedEffect(at) { stage.asked() }
    fun put(i: Int, z: Zone) { val t = tiles[i]; miss = emptySet(); order -= i; if (z == Zone.OUT) { where[i] = z; return }; val broke = (if (z == Zone.RED || z == Zone.BOTH) listOf(RED) else emptyList()) + (if (z == Zone.BLUE || z == Zone.BOTH) listOf(BLUE) else emptyList()); val bad = broke.firstOrNull { !(t.bits keeps it.vow) }
        if (bad != null) { where[i] = Zone.OUT; sound.thud(); word = if (bad === RED) "That one has a corner of ${corners(t.q).map { it.roundToInt() }.first { it != 90 }}°. Red wants 'four square corners'." else "That one has long sides and short ones. Blue wants 'four equal sides'." } else { where[i] = z; order += i; sound.note(440.0, 140, 0.2f); buzz(); word = "" } }
    fun lacks(r: Rope): List<Int> { val z = if (r === RED) Zone.RED else Zone.BLUE; return tiles.indices.filter { tiles[it].bits keeps r.vow && where[it] != z && where[it] != Zone.BOTH } }
    fun check() { val a = lacks(RED); val b = lacks(BLUE); val done = a.isEmpty() && b.isEmpty()
        // Nothing is reported here: until the ropes have crossed, nobody can lay a square in both, whatever they think.
        if (done) { sound.good(); word = ""; at = Tug.BOTH } else { val r = if (b.isNotEmpty()) BLUE else RED; val l = lacks(r); miss = l.toSet(); pull++; sound.thud(); val inOther = l.count { where[it] != Zone.OUT }; val name = if (r === RED) "red" else "blue"; val other = if (r === RED) "blue" else "red"
            word = if (inOther > 0) "The $name rope pulls: it wants the ${if (inOther == 1) "one" else "$inOther"} that the $other rope holds." else "The $name rope still misses ${if (l.size == 1) "one" else "${l.size}"}." } }
    val tugged = remember { Animatable(0f) }; LaunchedEffect(pull) { if (pull > 0 && !still) { tugged.snapTo(1f); tugged.animateTo(0f, tween(1300)) } }
    val clash = tiles.indices.any { tiles[it].kind == Kind.SQUARE && where[it] in setOf(Zone.RED, Zone.BLUE) }; val holds = tiles.indices.filter { Kind.PARALLELOGRAM in tiles[it].kind.names }
    val task = if (word.isNotEmpty()) word else when (at) { Tug.SORT -> if (order.isEmpty()) "Drag into each rope 'all' the tiles that keep its promise." else if (cross == 1f && where.none { it == Zone.BOTH }) "The ropes 'cross'. What can lie where they cross?" else "Give each rope 'all' its tiles."
        Tug.BOTH -> "Now nobody pulls. The squares lie inside 'both' ropes."; Tug.NAMED -> if (said.isEmpty()) "So is a 'square' a 'rectangle'?" else "${if (said == "no") "Look" else "Yes"}: it lies in the 'rectangle' rope, and breaks no promise."
        Tug.WRAP -> if (wrap < 1f) "Pull the third rope round 'all' that have 'both pairs of sides parallel'." else "It goes round both ropes. Every tile in there is a 'parallelogram'."
        else -> if (said.isEmpty()) "Can a tile lie inside the 'rectangle' rope, but outside 'parallelogram'?" else "Never. Four square corners make 'both pairs of sides parallel'." }
    val under = if (word.isNotEmpty() && at == Tug.SORT && miss.isNotEmpty() && clash) "Pull the blue knot: can the ropes share?" else if (word.isEmpty() && at == Tug.SORT && order.isEmpty()) "Or tap a tile, then tap a rope." else ""
    fun yesNo(p: Told, given: String, depth: Int) { stage.answered(p, given, guess = 0.5, stage = depth); said = given; if (given == p.answer) sound.good() else sound.thud() }
    Bay(task, under, Field.grass, Field.ink, Field.glow, pad = { when (at) {
        Tug.SORT -> MainButton("Both have all", { check() }, color = Field.main, enabled = order.isNotEmpty())
        Tug.BOTH -> MainButton("Name the ropes", { at = Tug.NAMED }, color = Field.main)
        Tug.NAMED -> if (said.isEmpty()) Side { Pick("Yes, it is one") { yesNo(Told(Fam.EVERY, 0.35, "yes", mapOf(Bug.EXCLUDE to "no", Bug.LONG to "no")), "yes", 3) }; Pick("No") { yesNo(Told(Fam.EVERY, 0.35, "yes", mapOf(Bug.EXCLUDE to "no", Bug.LONG to "no")), "no", 3) } } else MainButton("One more rope", { said = ""; at = Tug.WRAP }, color = Field.main)
        Tug.WRAP -> if (wrap >= 1f) MainButton("Go on", { at = Tug.ASK }, color = Field.main) else Side { Key("Pull it wider", "pull the third rope wider") { wrap = (wrap + 0.34f).coerceAtMost(1f); if (wrap >= 1f) sound.good() } }
        else -> if (said.isEmpty()) Side { val p = Told(Fam.EVERY, 0.45, "never", mapOf(Bug.LEAN to "it can", Bug.EXCLUDE to "it can")); Pick("Yes, it can") { yesNo(p, "it can", 3) }; Pick("Never") { yesNo(p, "never", 3) } } else MainButton("Keep this", { stage.done(Keepsake("A square lies in the rectangle rope and in the rhombus rope. It keeps both promises, so it has both names.", "", "A rope round everything with both pairs of sides parallel goes round every rectangle and every rhombus.")) }, color = Field.main) } }) {
        BoxWithConstraints(Modifier.tall(384, 1.2f)) { val d = LocalDensity.current; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val u = w / 328f; val tag = 30f * d.density * d.fontScale; val trayS = minOf(74 * u, (h - tag) * 0.215f); val ropeH = h - 2 * trayS - 18 * u - tag; val r = minOf(75 * u, ropeH * 0.47f); val cy = tag + ropeH / 2; val small = minOf(46 * u, r * 0.62f)
            val c1 = Offset(w * 0.245f, cy); fun c2(t: Float) = Offset(w * (0.755f + (0.485f - 0.755f) * t), cy)
            val crossed by animateFloatAsState(cross, if (still) snap() else spring(0.6f, 300f), label = "cross"); val t2 = knot?.let { k -> ((w * 0.755f - (k.x - r * 0.88f)) / (w * 0.27f)).coerceIn(0f, 1f) } ?: crossed; val b = c2(t2); val knotAt = b + Offset(r * 0.88f, r * 0.47f)
            fun slot(i: Int): Offset { val z = where[i]; val n = order.filter { where[it] == z }.indexOf(i); val g = small * 0.56f; val x = cross == 1f; return when (z) { Zone.OUT -> { val row = i / 4; Offset(w * (0.125f + 0.25f * (i % 4)), h - trayS * (1.5f - row) - (1 - row) * 7 * u - 2 * u) }
                Zone.BOTH -> Offset((c1.x + c2(1f).x) / 2, cy + (if (n == 0) -g else g)); Zone.RED -> if (x) Offset(c1.x - r * (if (n < 2) 0.52f else 0.0f), cy + listOf(-g, g, -r * 0.66f, r * 0.66f)[n % 4]) else c1 + Offset(if (n % 2 == 0) -g else g, if (n < 2) -g else g); Zone.BLUE -> if (x) Offset(c2(1f).x + r * (if (n < 2) 0.52f else 0.0f), cy + listOf(-g, g, -r * 0.66f, r * 0.66f)[n % 4]) else c2(0f) + Offset(if (n % 2 == 0) -g else g, if (n < 2) -g else g) } }
            // Later, the loose parallelogram is laid beside the two ropes, for the third one to take in.
            val loose = tiles.indices.first { tiles[it].kind == Kind.PARALLELOGRAM }; val late = at.ordinal >= Tug.WRAP.ordinal; fun home(i: Int) = if (late && i == loose) Offset(w * 0.885f, cy + r * 0.30f) else slot(i)
            val spots = tiles.indices.map { i -> if (i == held) finger else animateOffsetAsState(home(i), if (still) snap() else spring(0.7f, 380f), label = "tile").value }; val sizes = tiles.indices.map { i -> animateFloatAsState(if (i == held) trayS * 1.08f else if (where[i] == Zone.OUT && !(late && i == loose)) trayS else small, if (still) snap() else tween(240), label = "size").value }
            fun zone(o: Offset): Zone { val a = (o - c1).getDistance() < r + 8 * u; val e = (o - c2(cross)).getDistance() < r + 8 * u; return if (a && e && cross == 1f) Zone.BOTH else if (a && ((o - c1).getDistance() <= (o - c2(cross)).getDistance() || !e)) Zone.RED else if (e) Zone.BLUE else Zone.OUT }
            fun setCross(t: Float) { if (t < 0.5f && where.any { it == Zone.BOTH }) return; if ((t >= 0.5f) != (cross == 1f)) { buzz(); sound.pop() }; cross = if (t >= 0.5f) 1f else 0f; word = ""; miss = emptySet() }
            // The third rope: its far corner stays, its knot is pulled up and to the left.
            val far = Offset(w - 6 * u, cy + r + 9 * u); val shut = Offset(w * 0.77f, cy - r * 0.02f); val wide = Offset(6 * u, cy - r - 9 * u); val wrapped by animateFloatAsState(wrap, if (still) snap() else spring(0.75f, 260f), label = "wrap"); val near = shut + (wide - shut) * wrapped; var pulling by remember { mutableStateOf(false) }
            val awake = rememberAwake(); LaunchedEffect(at, clash, pull) { awake.stir() }; val beat = rememberFrames(!still && (at == Tug.WRAP && wrap < 1f || clash && at == Tug.SORT), awake); val wob = tugged.value * sin(tugged.value * 26f)
            Canvas(Modifier.fillMaxSize().wakes(awake).testTag("field").semantics { contentDescription = "A red rope and a blue rope on the grass, and eight tiles" }.finger(
                onDown = { o -> finger = o; if (at == Tug.WRAP && wrap < 1f) { pulling = (o - near).getDistance() < 44 * u; pulling } else if (at != Tug.SORT) false else { val hit = tiles.indices.minBy { (spots[it] - o).getDistance() }.takeIf { (spots[it] - o).getDistance() < maxOf(sizes[it] * 0.62f, 24 * d.density) }
                    if ((knotAt - o).getDistance() < 26 * d.density && (hit == null || (spots[hit] - o).getDistance() > (knotAt - o).getDistance())) knot = knotAt else if (hit != null) { held = hit; finger = spots[hit] }; true } },
                onMove = { o, by -> if (pulling) { val v = wide - shut; val k = (o - shut).let { (it.x * v.x + it.y * v.y) / (v.x * v.x + v.y * v.y) }.coerceIn(0f, 1f); wrap = if (k > 0.93f) 1f.also { sound.good(); buzz(); pulling = false } else k } else if (knot != null) knot = o else if (held >= 0) finger += by },
                onUp = { o, tapped -> if (pulling) { pulling = false; if (wrap < 0.93f && tapped) wrap = (wrap + 0.34f).coerceAtMost(1f) } else if (knot != null) { knot = null; if (tapped) setCross(if (cross == 1f) 0f else 1f) else setCross(t2) } else if (held >= 0) { val i = held; held = -1; if (tapped) { if (picked >= 0 && picked != i && where[i] != Zone.OUT) { put(picked, zone(o)); picked = -1 } else picked = if (picked == i) -1 else i } else { picked = -1; put(i, zone(finger)) } } else if (tapped && picked >= 0) { put(picked, zone(o)); picked = -1 } })) {
                for (i in 0..22) { val g = Offset(size.width * ((i * 0.7549f + 0.03f) % 1f), size.height * ((i * 0.5698f + 0.05f) % 1f)); for (k in -1..1) drawLine(Field.blade.copy(alpha = 0.6f), g, g + Offset(k * 4.dp.toPx(), -8.dp.toPx()), 1.6.dp.toPx(), StrokeCap.Round) }
                val ring1 = RING1.apply { rewind(); addOval(Rect(c1.x - r + (if (pull > 0 && lacks(RED).isNotEmpty()) wob * 3 * u else 0f), cy - r, c1.x + r, cy + r)) }; val ring2 = RING2.apply { rewind(); addOval(Rect(b.x - r - (if (lacks(BLUE).isNotEmpty()) wob * 9 * u else 0f), cy - r, b.x + r, cy + r)) }
                drawPath(ring1, Color.White.copy(alpha = 0.16f)); drawPath(ring2, Color.White.copy(alpha = 0.16f)); if (late) { val g = RING3.apply { rewind(); addRoundRect(RoundRect(Rect(near.x, near.y, far.x, far.y), CornerRadius(minOf(46 * u, (far.x - near.x) * 0.45f)))) }; drawPath(g, Color.White.copy(alpha = 0.12f)); rope(g, ALLROPE) }
                rope(ring1, RED); rope(ring2, BLUE, tugged.value); knot(c1 + Offset(-r * 0.72f, r * 0.70f), RED, 0f, -1f); if (at == Tug.SORT) { val a = (sin(beat.value * 4f) + 1) / 2; knot(knotAt, BLUE, if (knot != null) 1f else 0f, if (clash) a else 0f); if (cross == 0f && knot == null) { val e = knotAt - Offset((30 + 4 * a) * u, 0f); drawPath(outline(listOf(e + Offset(7 * u, -7 * u), e, e + Offset(7 * u, 7 * u)), false), Color.White, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } } else knot(knotAt, BLUE, 0f, -1f); if (late) knot(Offset(near.x + 14 * u, near.y + 12 * u), ALLROPE, if (pulling) 1f else 0f, if (wrap < 1f) (sin(beat.value * 4f) + 1) / 2 else -1f)
                for (i in tiles.indices.sortedBy { if (it == held) 1 else 0 }) { val shake = if (i in miss) Offset(wob * 7 * u, 0f) else Offset.Zero; tile(spots[i] + shake, sizes[i], tiles[i], if (i == held) 1f else 0f, if (i == picked) Field.main else if (i in miss) Color(0xFFE8A100) else null) }
                // What each rope wants, and later the name it earned.
                val named = at.ordinal >= Tug.NAMED.ordinal; fun label(x: Float, t: String, rp: Rope, y: Float = tag * 0.48f, most: Float = w * 0.48f) { val st = sans((if (t.length > 14) 14.5 else 16.5).sp, Color.White, FontWeight.Bold); val m = set.set(t, st); val bw = minOf(most, m.w + 18 * d.density); drawRoundRect(rp.dark, Offset(x - bw / 2, y - tag * 0.42f), Size(bw, tag * 0.84f), CornerRadius(tag * 0.42f)); geo(set, t, Offset(x, y), st) }
                label(w * 0.25f, if (named) RED.kind.say else "4 square corners", RED); label(w * 0.75f, if (named) BLUE.kind.say else "4 equal sides", BLUE); if (named && !late) label((c1.x + c2(1f).x) / 2, "square", ALLROPE.let { Rope(it.vow, Kind.SQUARE, Color(0xFF5B2A6B), it.light, Color(0xFF5B2A6B)) }, cy + r * 0.98f + tag * 0.5f); if (late && wrap >= 1f) label(w / 2, "parallelogram", ALLROPE, far.y + 2 * u)
            }
            if (at == Tug.SORT) { for (i in tiles.indices) QuietSpot("tile ${i + 1}, ${told(tiles[i])}" + (if (i == picked) ", chosen" else "") + when (where[i]) { Zone.OUT -> ""; Zone.RED -> ", in the red rope"; Zone.BLUE -> ", in the blue rope"; else -> ", in both ropes" }, spots[i], with(d) { sizes[i].toDp() }) { picked = if (picked == i) -1 else i }
                if (picked >= 0) { val z = if (cross == 1f) listOf("into the red rope only" to Zone.RED, "into the blue rope only" to Zone.BLUE, "where the ropes cross" to Zone.BOTH, "back on the grass" to Zone.OUT) else listOf("into the red rope" to Zone.RED, "into the blue rope" to Zone.BLUE, "back on the grass" to Zone.OUT); for ((t, o) in z) QuietSpot(t, when (o) { Zone.RED -> c1 - Offset(r * 0.6f, 0f); Zone.BLUE -> c2(cross) + Offset(r * 0.6f, 0f); Zone.BOTH -> (c1 + c2(1f)) / 2f; else -> Offset(w / 2, h - trayS) }) { val i = picked; picked = -1; put(i, o) } }
                QuietSpot(if (cross == 1f) "pull the blue rope away from the red" else "pull the blue rope over the red", knotAt) { setCross(1 - cross) } } } } }
private val RING1 = Path(); private val RING2 = Path(); private val RING3 = Path()

/** What the label of a rope may say, and which tiles keep it. */
internal class Label(val say: String, val kind: Kind, val word: String, val lacks: String) { infix fun has(t: Tile) = kind in t.kind.names
    companion object { val ALL = listOf(Label("two pairs of equal neighbours", Kind.KITE, "equal neighbours", "no equal neighbours"), Label("both pairs of sides parallel", Kind.PARALLELOGRAM, "parallel sides", "no parallel sides"), Label("four equal sides", Kind.RHOMBUS, "4 equal sides", "sides of two lengths"), Label("four square corners", Kind.RECTANGLE, "4 square corners", "corners that are not square")) } }
/** Six tiles that already lie where they belong: which rope wants kites and which parallelograms is read off them. */
internal class Laid(rng: Random) { private fun box(w: Double, h: Double, t: Double) = listOf(P(-w, -h), P(w, -h), P(w, h), P(-w, h)).map { spin(it, P.O, t) }
    private fun kite(low: Double, wide: Double, t: Double) = listOf(P(0.0, -low), P(wide, 0.5), P(0.0, 1.1), P(-wide, 0.5)).map { spin(it, P.O, t) }
    val red = if (rng.nextBoolean()) Label.ALL[0] else Label.ALL[1]; val blue = if (red === Label.ALL[0]) Label.ALL[1] else Label.ALL[0]; val turn = listOf(-20.0, 15.0, 30.0).random(rng); private val lean = if (rng.nextBoolean()) 1 else -1
    val kites = listOf(Tile(kite(1.7, 0.9, turn), Kind.KITE), Tile(kite(1.2, 1.4, turn + 160), Kind.KITE)); val slabs = listOf(Tile(listOf(P(-1.5, -0.7), P(0.9, -0.7), P(1.5, 0.7), P(-0.9, 0.7)).map { P(it.x * lean, it.y) }.let { if (lean < 0) it.reversed() else it }, Kind.PARALLELOGRAM), Tile(box(1.5, 0.8, turn), Kind.RECTANGLE)); val both = Tile(evenSided(66.0).map { spin(it, P.O, 90 + turn) }, Kind.RHOMBUS)
    /** The one that comes last, and lies outside until it is moved. */ val fresh = Tile(evenSided(90.0).map { spin(it, P.O, turn / 2) }, Kind.SQUARE)
    fun zone(t: Tile) = if (red has t) (if (blue has t) Zone.BOTH else Zone.RED) else if (blue has t) Zone.BLUE else Zone.OUT
    val tiles = kites + slabs + both
    /** Whether the tiles alone show that a rope with these in it does not want [l]. */
    fun against(l: Label, inRed: Boolean): Tile? = tiles.filter { zone(it).let { z -> z == Zone.BOTH || z == if (inRed) Zone.RED else Zone.BLUE } }.firstOrNull { !(l has it) } }

private enum class Lost { RED, BLUE, FRESH, NAME, END }
/** For someone who comes back, the other way round: the ropes lie crossed and the tiles lie right, but the labels are gone. What does each rope want? */
@Composable private fun LostLabels(stage: Stage) { val laid = remember { Laid(stage.rng) }; val labels = remember { Label.ALL.shuffled(stage.rng) }; var at by remember { mutableStateOf(Lost.RED) }; var word by remember { mutableStateOf("") }; var tried by remember { mutableStateOf(emptySet<Int>()) }; var bad by remember { mutableStateOf<Tile?>(null) }; var told by remember { mutableStateOf(false) }; var said by remember { mutableStateOf("") }; var home by remember { mutableStateOf(false) }
    val sound = LocalSounds.current; val buzz = rememberBuzz(); val still = LocalStill.current; val set = rememberGeo(); LaunchedEffect(at) { stage.asked() }; val names = remember { listOf(Kind.RHOMBUS, Kind.SQUARE, Kind.RECTANGLE).shuffled(stage.rng) }
    fun on(to: Lost) { at = to; word = ""; tried = emptySet(); bad = null; told = false; said = "" }
    fun first(p: Told, x: String, guess: Double) { if (!told) { told = true; stage.answered(p, x, guess = guess, look = null, stage = 3) } }
    fun label(i: Int) { val red = at == Lost.RED; val want = if (red) laid.red else laid.blue; val l = labels[i]; first(Told(Fam.WORD, 0.45, want.say), l.say, 0.25); if (l === want) { sound.good(); on(if (red) Lost.BLUE else Lost.FRESH) } else { tried = tried + i; bad = laid.against(l, red); word = "Look at the tile with the thick edge: it has ${l.lacks}."; sound.thud() } }
    fun lay(z: Zone) { val p = Told(Fam.BOTH, 0.4, "both ropes", mapOf(Bug.EXCLUDE to "no rope")); first(p, when (z) { Zone.BOTH -> "both ropes"; Zone.RED -> "the red rope only"; Zone.BLUE -> "the blue rope only"; else -> "no rope" }, 0.25)
        if (z == Zone.BOTH) { home = true; sound.good(); buzz(); on(Lost.NAME) } else { sound.thud(); val out = if (z == Zone.RED) laid.blue else laid.red; word = if (z == Zone.OUT) "It keeps both promises, so 'both' ropes want it." else "The other rope wants it too: it has '${out.say}'." } }
    fun name(k: Kind) { val p = Told(Fam.BOTH, 0.55, "rhombus", mapOf(Bug.EVEN to "square")); first(p, k.say, 0.33); if (k == Kind.RHOMBUS) { sound.good(); on(Lost.END) } else { said = k.say; bad = laid.both; word = "Not every one: the tile with the thick edge has no square corner."; sound.thud() } }
    val task = word.ifEmpty { when (at) { Lost.RED -> "The labels are gone. What does the 'red' rope want?"; Lost.BLUE -> "And what does the 'blue' rope want?"; Lost.FRESH -> "A new tile comes. Where does it belong?"; Lost.NAME -> "Which name does 'every' tile in the middle have?"; else -> "A 'kite' with both pairs of sides parallel: that is a 'rhombus'." } }
    val under = if (word.isNotEmpty()) "" else when (at) { Lost.RED -> "Every tile lies where it belongs."; Lost.FRESH -> "Drag it in, or tap a place."; Lost.END -> "Both promises at once: that is the middle."; else -> "" }
    val shake = remember { Animatable(0f) }; LaunchedEffect(bad, tried, said) { if (bad != null && !still) { shake.snapTo(1f); shake.animateTo(0f, tween(1200)) } }
    Bay(task, under, Field.grass, Field.ink, Field.glow, low = 126, pad = { when (at) {
        Lost.RED, Lost.BLUE -> Pairs(labels.map { it.say }, off = tried + (if (at == Lost.BLUE) setOf(labels.indexOf(laid.red)) else emptySet()), ink = Field.ink) { label(it) }
        Lost.FRESH -> Side { Key("In red only", "lay it in the red rope only") { lay(Zone.RED) }; Key("In blue only", "lay it in the blue rope only") { lay(Zone.BLUE) }; Key("In both", "lay it where the ropes cross") { lay(Zone.BOTH) }; Key("In none", "leave it on the grass") { lay(Zone.OUT) } }
        Lost.NAME -> Side { for (k in names) Pick(k.say.replaceFirstChar { it.uppercase() }, on = said == k.say) { name(k) } }
        Lost.END -> MainButton("Keep this", { stage.done(Keepsake("Where two ropes cross, both promises are kept. A kite that is a parallelogram too is a rhombus.", "", "A square lies there as well: it is a kite, a parallelogram and a rhombus.")) }, color = Field.main) } }) {
        BoxWithConstraints(Modifier.tall(330, 1.3f)) { val d = LocalDensity.current; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val u = d.density; val tag = 30 * u * d.fontScale; val tray = minOf(74 * u, h * 0.22f); val r = minOf(w * 0.305f, (h - tray - tag - 26 * u) / 2); val cy = tag + 6 * u + r + maxOf(0f, h - tray - tag - 26 * u - 2 * r) * 0.45f; val c1 = Offset(w / 2 - r * 0.60f, cy); val c2 = Offset(w / 2 + r * 0.60f, cy); val s = r * 0.52f
            val start = Offset(w / 2, h - tray * 0.56f); var held by remember { mutableStateOf(false) }; var finger by remember { mutableStateOf(Offset.Zero) }; val mid = Offset(w / 2, cy); val rest = if (home) mid + Offset(0f, s * 0.58f) else start; val spot = if (held) finger else animateOffsetAsState(rest, if (still) snap() else spring(0.7f, 380f), label = "fresh").value; val big by animateFloatAsState(if (home) s else tray, if (still) snap() else tween(240), label = "size")
            fun places(l: Label) = if (l.kind == Kind.KITE) laid.kites else laid.slabs
            val where = remember(r, w) { places(laid.red).mapIndexed { i, t -> t to c1 + Offset(-r * 0.42f, if (i == 0) -s * 0.58f else s * 0.58f) } + places(laid.blue).mapIndexed { i, t -> t to c2 + Offset(r * 0.42f, if (i == 0) -s * 0.58f else s * 0.58f) } }
            val high by animateFloatAsState(if (home) 1f else 0f, if (still) snap() else tween(300), label = "high"); fun of(t: Tile) = where.firstOrNull { it.first === t }?.second ?: (mid - Offset(0f, s * 0.58f * high))
            fun zone(o: Offset): Zone { val a = (o - c1).getDistance() < r + 4 * u; val b = (o - c2).getDistance() < r + 4 * u; return if (a && b) Zone.BOTH else if (a) Zone.RED else if (b) Zone.BLUE else Zone.OUT }
            Canvas(Modifier.fillMaxSize().testTag("field").semantics { contentDescription = "Two ropes that cross. In the red rope only: ${places(laid.red).joinToString(" and ") { told(it) }}. In the blue rope only: ${places(laid.blue).joinToString(" and ") { told(it) }}. In both: ${told(laid.both)}" + if (at == Lost.FRESH) ". Outside: a new tile, ${told(laid.fresh)}" else "" }.fingerFor(at,
                onDown = { o -> held = at == Lost.FRESH && (o - spot).getDistance() < tray * 0.7f; if (held) finger = spot; at == Lost.FRESH }, onMove = { _, by -> if (held) finger += by }, onUp = { o, tapped -> val was = held; held = false; if (tapped) { val z = zone(o); if (!was && z != Zone.OUT) lay(z) } else if (was) { val z = zone(finger); if (z != Zone.OUT || (finger - start).getDistance() > tray) lay(z) } })) {
                for (i in 0..22) { val g = Offset(size.width * ((i * 0.7549f + 0.03f) % 1f), size.height * ((i * 0.5698f + 0.05f) % 1f)); for (k in -1..1) drawLine(Field.blade.copy(alpha = 0.6f), g, g + Offset(k * 4.dp.toPx(), -8.dp.toPx()), 1.6.dp.toPx(), StrokeCap.Round) }
                val a = RING1.apply { rewind(); addOval(Rect(c1, r)) }; val b = RING2.apply { rewind(); addOval(Rect(c2, r)) }; drawPath(a, Color.White.copy(alpha = if (at == Lost.RED) 0.34f else 0.16f)); drawPath(b, Color.White.copy(alpha = if (at == Lost.BLUE) 0.34f else 0.16f)); rope(a, RED); rope(b, BLUE); knot(c1 + Offset(-r * 0.72f, r * 0.70f), RED, 0f, -1f); knot(c2 + Offset(r * 0.72f, r * 0.70f), BLUE, 0f, -1f)
                for (t in laid.tiles) tile(of(t) + (if (t === bad) Offset(sin(shake.value * 26f) * shake.value * 7 * u, 0f) else Offset.Zero), s, t, 0f, if (t === bad) Color(0xFFE8A100) else null, BIG)
                if (at >= Lost.FRESH) tile(spot, if (held) tray * 1.05f else big, laid.fresh, if (held) 1f else 0f, null, BIG)
                fun sign(x: Float, t: String, rp: Rope) { val st = sans(15.sp, Color.White, FontWeight.Bold); val m = set.set(t, st); val bw = m.w + 18 * u; val at0 = x.coerceIn(bw / 2 + 2, w - bw / 2 - 2); val y = cy - r - 6 * u - tag; drawRoundRect(rp.dark, Offset(at0 - bw / 2, y + tag * 0.06f), Size(bw, tag * 0.84f), CornerRadius(tag * 0.42f)); geo(set, t, Offset(at0, y + tag * 0.48f), st) }
                sign(c1.x - r * 0.35f, if (at > Lost.RED) laid.red.word else "?", RED); sign(c2.x + r * 0.35f, if (at > Lost.BLUE) laid.blue.word else "?", BLUE) } } } }

/** A tile in words, for ears: its promises, not its name. */
private fun told(t: Tile) = listOfNotNull("four square corners".takeIf { t.bits keeps Vow.BOX }, "four equal sides".takeIf { t.bits keeps Vow.EVEN }, "both pairs of sides parallel".takeIf { t.bits keeps Vow.BOTH_PARALLEL && !(t.bits keeps Vow.BOX) && !(t.bits keeps Vow.EVEN) }).joinToString(" and ").ifEmpty { "two pairs of equal neighbours".takeIf { t.kind == Kind.KITE } ?: "one pair of parallel sides" }
