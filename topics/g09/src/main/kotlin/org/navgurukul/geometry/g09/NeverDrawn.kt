package org.navgurukul.geometry.g09

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

// "One of these was never drawn." Four pinned sketches with numbers, none to size. One of them cannot exist, and it has to try to build itself.

private val KRAFT = Brush.verticalGradient(listOf(Color(0xFFD9B98C), Color(0xFFC29C69)))

/** A pencil line that wavers a little. */
private fun DrawScope.pencil(a: Offset, b: Offset, u: Float, seed: Int, color: Color = Color(0xFF3B4A5A)) { val r = Random(seed); val n = upper(a, b); val p = shape { moveTo(a.x, a.y); val m = mix(a, b, 0.33f) + n * ((r.nextFloat() - 0.5f) * 5 * u); val k = mix(a, b, 0.66f) + n * ((r.nextFloat() - 0.5f) * 5 * u); cubicTo(m.x, m.y, k.x, k.y, b.x, b.y) }; drawPath(p, color, style = Stroke(2.6f * u, cap = StrokeCap.Round)) }
/** A sketch on a card: any old triangle with the numbers of [s]. */
private fun DrawScope.sketched(set: GeoSetter, s: Sketched, seed: Int, u: Float) { val r = Random(seed); val shape = if (s.cut != null) listOf(P(2.2, 0.0), P(0.0, 0.0), P(0.9, 1.35)) else triangle(1.0 + 0.2 * r.nextDouble(), 1.0 + 0.2 * r.nextDouble(), 1.2); val deg = if (s.cut != null) r.nextInt(-12, 13).toDouble() else r.nextInt(0, 360).toDouble(); val ps = shape.map { spin(it, P.O, deg) }; val p = plotIn(ps, Rect(Offset.Zero, size), (if (s.corners != null) 25 else 27) * u); val o = ps.map(p::at); val mid = (o[0] + o[1] + o[2]) / 3f
    for (i in 0..2) pencil(o[(i + 1) % 3], o[(i + 2) % 3], u, seed + i); for (i in 0..2) { val a = o[(i + 1) % 3]; val b = o[(i + 2) % 3]; val away = upper(a, b).let { n -> val v = (a + b) / 2f - mid; if (n.x * v.x + n.y * v.y < 0) -n else n }; /** A wide number beside an upright line stands further off. */ val out = away * ((13 + 6 * abs(away.x)) * u); if (i == 2 && s.cut != null) { val c = mix(b, a, 0f).let { mix(o[0], o[1], 0.45f) }; pencil(o[2], c, u, seed + 7, Color(0xFF8C98A5)); stamp(set, "${s.cut.first}", (o[0] + c) / 2f + out, u, ground = Color.Transparent); stamp(set, "${s.cut.second}", (c + o[1]) / 2f + out, u, ground = Color.Transparent) } else stamp(set, "${s.sides[i]}", (a + b) / 2f + out, u, ground = Color.Transparent) }
    s.corners?.let { c -> for (i in 0..2) { arcAt(o, i, u, Color(0x3315857D), 15f); stamp(set, "${c[i]}°", o[i] + inward(o, i) * (27 * u), u, Hue.tealDeep, Color.Transparent, 12.5f) } } }
private fun DrawScope.tack(u: Float) { drawCircle(Color.Black.copy(alpha = 0.2f), 5 * u, Offset(size.width / 2 + 1.5f * u, 8 * u)); drawCircle(Hue.tomatoDeep, 5 * u, Offset(size.width / 2, 6 * u)); drawCircle(Color(0xFFFF9C84), 1.8f * u, Offset(size.width / 2 - 1.4f * u, 4.6f * u)) }
private fun Sketched.spoken() = "Sketch: sides " + (cut?.let { "${sides[0]}, ${sides[1]} and a base of ${it.first} and ${it.second}" } ?: sides.joinToString(", ")) + (corners?.let { c -> ". " + (0..2).joinToString(", ") { "${sides[it]} faces ${c[it]} degrees" } } ?: "")

@Composable internal fun NeverWay(stage: Stage) { val rng = stage.rng; val walls = remember { val two = listOf(Fault.SHORT, Fault.FLAT).shuffled(rng); if (stage.depth >= 3) listOf(wall(rng, Fault.CROWN, false), wall(rng, two[1], true)) else listOf(wall(rng, two[0], false), wall(rng, Fault.CROWN, false)) }; val kites = remember { Make.kites(rng) }; /** Who comes back meets a side without a number first. */ var at by remember { mutableIntStateOf(if (stage.depth >= 3) -1 else 0) }; val last = remember { Make.mend(rng, stage.world) }
    if (at < 0) NoNumber(stage, kites) { at++ } else if (at < walls.size) key(at) { OneWall(stage, walls[at], at) { at++ } } else AskView(stage, last, "Done") { stage.done(Keep.drawn.copy(example = walls.last().let { it.cards[it.odd] }.takeIf { it.fault != Fault.CROWN }?.let { "${check(it.sides)}: no triangle" } ?: walls.first().let { it.cards[it.odd] }.takeIf { it.fault != Fault.CROWN }?.let { "${check(it.sides)}: no triangle" } ?: Keep.drawn.example)) } }

@Composable private fun OneWall(stage: Stage, q: Wall, round: Int, onDone: () -> Unit) { var open by remember { mutableIntStateOf(-1) }; var told by remember { mutableStateOf(false) }; var why by remember { mutableStateOf<Fault?>(null) }; val sounds = LocalSounds.current; val set = rememberGeo(); LaunchedEffect(Unit) { stage.asked() }
    val card = q.cards.getOrNull(open); val bad = card?.fault != null; val build = card != null && (!bad || why != null); val g by rememberRun(open to build, stage.still, 2200, build); val s = card?.sides?.sorted() ?: listOf(1, 1, 1)
    fun tap(i: Int) { if (!told) { told = true; stage.answered(q, "${i + 1}", guess = 0.25, stage = 3) }; open = i; if (q.cards[i].fault == null) sounds.pop() else sounds.good() }
    val say = if (card == null) (if (q.cards.any { it.cut != null }) "Again 'not to size', and now the fault hides. Which one cannot exist?" else if (q.cards.any { it.corners != null }) "These have corners too, 'not to size'. Which one cannot exist?" else "Sketches, 'not to size'. One of these triangles cannot exist: which?")
        else if (!bad) (if (card.corners != null) "This one is fine. The widest corner faces the 'longest' side." else "This one is fine: ${s[0]} and ${s[1]} together 'beat' ${s[2]}.") else if (why == null) "You think this one was never real. What is 'wrong' with it?"
        else (if (why == card.fault) "Yes. " else "Not that. ") + when (card.fault!!) { Fault.SHORT -> "${s[0]} and ${s[1]} make ${s[0] + s[1]}, so they 'can't reach' across ${s[2]}."; Fault.FLAT -> "${s[0]} and ${s[1]} make 'exactly' ${s[2]}, so it lies flat."; Fault.CROWN -> card.corners!!.let { c -> val w = c.indices.maxBy { c[it] }; "${c[w]}° is the widest corner, but it faces the ${card.sides[w]}, not the '${s[2]}'." } }
    Place(say, KRAFT, high = if (card == null) 0 else pad(1), pad = { if (card == null) return@Place; if (!bad) { Sum(check(card.sides)); Go("Look again") { open = -1 } } else if (why == null) { for (f in Fault.entries) Tab(f.says, wide = 250.dp) { why = f; if (f == card.fault) sounds.good() else sounds.thud() } } else { Sum(if (card.fault == Fault.CROWN) "longest side ↔ widest corner" else check(card.sides)); Go("Go on", onClick = onDone) } }) {
        val tall = maxHeight
        if (card == null) Column(Modifier.fillMaxSize().padding(12.dp), Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) { for (r in 0..1) Row(Modifier.fillMaxWidth().weight(1f, fill = false), Arrangement.spacedBy(12.dp)) { for (c in 0..1) { val i = r * 2 + c; Press({ tap(i) }, Modifier.weight(1f).semantics { contentDescription = q.cards[i].spoken() }, color = Color(0xFFFFFDF7), shape = RoundedCornerShape(6.dp), border = Color(0x22000000)) { Canvas(Modifier.fillMaxWidth().then(Modifier.heightOf(((tall.value - 44) / 2).toInt().coerceIn(120, 216)))) { tack(density); sketched(set, q.cards[i], q.cards[i].sides.hashCode() + i * 31 + round, density) } } } } }
        else Canvas(Modifier.fillMaxSize().padding(14.dp).testTag("card").semantics { contentDescription = card.spoken() }) { val u = density; drawRoundRect(Color.Black.copy(alpha = 0.12f), Offset(2 * u, 4 * u), size, CornerRadius(8 * u)); drawRoundRect(Color(0xFFFFFDF7), Offset.Zero, size, CornerRadius(8 * u)); tack(u); val r = Rect(4 * u, 14 * u, size.width - 4 * u, size.height)
            if (!build) sketched(set, card, card.sides.hashCode() + open * 31 + round, u) else if (card.corners == null) laying(set, Seat(card.sides.map { it.toDouble() }, r, u, 5.0, 26f), g, u) else { val ps = triangle(card.sides).map { spin(it, P.O, 14.0) }; val p = plotIn(ps, r, 52 * u, 30 * u); val o = ps.map(p::at); val b = card.sides.indices.maxBy { card.sides[it] }; val real = wholeCorners(card.sides); val mid = (o[0] + o[1] + o[2]) / 3f; halo(o[(b + 1) % 3], o[(b + 2) % 3], u, wide = 26 * part(g, 0.3f, 0.6f)); for (i in 0..2) arcAt(o, i, u, Color(0x5515857D), 26f); frame(set, o, card.sides.map { "$it" }, u, fill = Color.Transparent); for (i in 0..2) stamp(set, "${real[i]}°", cornerPlace(o, i, real[i], u, 19f, i == b), u, Hue.tealDeep, Color.Transparent, 14f); val v = unit(o[b] - mid); crown(o[b] + v * (8 * u), v, u, part(g, 0f, 0.3f)); if (bad) stamp(set, "as it must be", Offset(size.width / 2, size.height - 18 * u), u, ground = Color(0xFFF3EBDD), size = 14f) } } } }

/** Two triangles sharing side x, sketched wide. Once it is opened, [shade] tells the two apart. */
private fun DrawScope.kite(set: GeoSetter, k: Kite, r: Rect, seed: Int, u: Float, shade: Float = 0f) { val z = Random(seed); val lean = z.nextInt(-9, 10).toDouble(); val ps = listOf(P(0.0, 0.0), P(1.7 + 1.4 * z.nextDouble(), 1.5), P(6.0, 0.0), P(2.9 + 1.4 * z.nextDouble(), -1.5)).map { spin(it, P.O, lean) }; val p = plotIn(ps, r, 25 * u, 46 * u); val o = ps.map(p::at); val mid = (o[0] + o[2]) / 2f
    if (shade > 0f) { drawPath(pathOf(listOf(o[0], o[1], o[2])), Hue.teal.copy(alpha = 0.22f * shade)); drawPath(pathOf(listOf(o[0], o[3], o[2])), Hue.brass.copy(alpha = 0.30f * shade)) }
    for (i in 0..3) pencil(o[i], o[(i + 1) % 4], u, seed + i); pencil(o[0], o[2], u, seed + 9, Hue.tomatoDeep); val says = listOf(k.a, k.b, k.d, k.c); for (i in 0..3) { val m = (o[i] + o[(i + 1) % 4]) / 2f; stamp(set, "${says[i]}", m + unit(m - mid) * (14 * u), u, ground = Color.Transparent) }; stamp(set, "x", mid, u, Hue.tomatoDeep, Color(0xFFFFFDF7), 17f) }
private fun Kite.spoken() = "Sketch: two triangles share side x. One has sides $a and $b, the other $c and $d"

/** A side with no number, shared by two triangles. For one sketch no length will do: each triangle says how long x may be, and there the two never agree. */
@Composable private fun NoNumber(stage: Stage, q: Kites, onDone: () -> Unit) { var open by remember { mutableIntStateOf(-1) }; var told by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val set = rememberGeo(); LaunchedEffect(Unit) { stage.asked() }
    val card = q.cards.getOrNull(open); val g by rememberRun(open, stage.still, 2000, card != null)
    fun tap(i: Int) { if (!told) { told = true; stage.answered(q, "${i + 1}", guess = 1 / 3.0, stage = 3) }; open = i; if (q.cards[i].real) sounds.pop() else sounds.good() }
    Place(if (card == null) "Sketches, 'not to size'. In one of them no length fits side 'x': which?" else if (card.real) "This one is fine: x can be anything 'between' ${card.lo} and ${card.hi}." else "One triangle needs x 'below' ${card.hi}, the other 'above' ${card.lo}. Nothing fits both.", KRAFT, high = if (card == null) 0 else pad(1), pad = { if (card == null) return@Place; if (card.real) { Sum("${card.lo} < x < ${card.hi}"); Go("Look again") { open = -1 } } else { Sum("x < ${card.hi} and x > ${card.lo}"); Go("Go on", onClick = onDone) } }) {
        val tall = ((maxHeight.value - 48) / 3).toInt().coerceIn(96, 190)
        if (card == null) Column(Modifier.fillMaxSize().padding(12.dp), Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) { for (i in q.cards.indices) Press({ tap(i) }, Modifier.fillMaxWidth().semantics { contentDescription = q.cards[i].spoken() }, color = Color(0xFFFFFDF7), shape = RoundedCornerShape(6.dp), border = Color(0x22000000)) { Canvas(Modifier.fillMaxWidth().heightOf(tall)) { tack(density); kite(set, q.cards[i], Rect(0f, 4 * density, size.width, size.height), 31 * i + q.cards[i].a, density) } } }
        else Canvas(Modifier.fillMaxSize().padding(14.dp).testTag("kite").semantics { contentDescription = card.spoken() }) { val u = density; drawRoundRect(Color.Black.copy(alpha = 0.12f), Offset(2 * u, 4 * u), size, CornerRadius(8 * u)); drawRoundRect(Color(0xFFFFFDF7), Offset.Zero, size, CornerRadius(8 * u)); tack(u); val top = max(card.a + card.b, card.c + card.d) + 1; val s = Strip(Rect(10 * u, size.height - 46 * u, size.width - 10 * u, size.height - 10 * u), top, u); val lanes = s.r.top - 104 * u; kite(set, card, Rect(0f, 8 * u, size.width, lanes), 31 * open + card.a, u, part(g, 0f, 0.2f))
            // Each triangle says which lengths x may have; only where both agree can x be.
            val both = part(g, 0.75f, 1f); if (both > 0f) { val a = s.x(min(card.lo, card.hi).toDouble()); val b = s.x(max(card.lo, card.hi).toDouble()); val c = if (card.real) Hue.leaf else Hue.tomatoDeep; drawRect(c.copy(alpha = 0.16f * both), Offset(a, lanes), Size(b - a, s.r.top - lanes)); for (x in floatArrayOf(a, b)) drawLine(c.copy(alpha = 0.8f * both), Offset(x, lanes), Offset(x, s.r.top), 1.8f * u, StrokeCap.Butt, dots(4 * u, 4 * u)) }
            for (i in 0..1) { val (lo, hi) = if (i == 0) card.one else card.two; val on = part(g, 0.15f + 0.3f * i, 0.42f + 0.3f * i); if (on <= 0f) continue; val y = lanes + (32 + 46 * i) * u; val c = if (i == 0) Hue.teal else Hue.brassDeep; val a = s.x(lo.toDouble()); val b = mix(a, s.x(hi.toDouble()), on); drawLine(c, Offset(a, y), Offset(b, y), 7 * u, StrokeCap.Butt); for (x in floatArrayOf(a, b)) { drawCircle(c, 6.5f * u, Offset(x, y)); drawCircle(Hue.cream, 3.9f * u, Offset(x, y)) }; if (on >= 1f) stamp(set, if (i == 0) "${card.a}, ${card.b}, x" else "${card.c}, ${card.d}, x", Offset((a + b) / 2, y - 19 * u), u, c, Hue.cream, 14f) }
            strip(s, set, u) } } }
