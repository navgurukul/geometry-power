package org.navgurukul.geometry.g38

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.roundToInt

// "One brick pulled out": the learner's own proof of 180°, as a wall. On a ball one of its bottom bricks is not there.

/** A claim in the proof. It lies from [x0] to [x1] across the wall and from course [y0] to [y1], and it stands on [on]. */
internal enum class Brick(val says: String, val x0: Float, val x1: Float, val y0: Int, val y1: Int, val warm: Long, vararg val on: Int) {
    APART("Through the top, one line never meets the base", 0f, 0.52f, 0, 1, 0xFFC8553D), HALF("Half a turn is 180°", 0.52f, 1f, 0, 2, 0xFFB5482F), ALTERNATE("Alternate corners are equal", 0f, 0.52f, 1, 2, 0xFFD46A4C, 0), TOTAL("Three corners total 180°", 0.02f, 0.66f, 2, 3, 0xFFE08A5B, 2, 1), OPPOSITE("Opposite corners are equal", 0.67f, 1f, 2, 3, 0xFFCB6147, 1);
    companion object { /** Everything that comes down when [b] is taken away. */ fun falls(b: Brick): Set<Brick> { val out = linkedSetOf(b); var more = true; while (more) more = out.addAll(entries.filter { e -> e.on.any { entries[it] in out } }); return out } } }

@Composable internal fun OneBrick(stage: Stage) = if (stage.depth <= 3) Pulled(stage) else Under(stage)

/** The wall. [out]: how far the loose brick has been drawn out, 0 to 1. [fall]: how far the others have come down. */
@Composable private fun BoxWithConstraintsScope.Wall(chosen: Set<Brick>, out: Float, fall: Float, loose: Brick?, step: Any?, /** The brick that is said to be missing: a dashed edge. */ gone: Brick? = null, onTap: ((Brick) -> Unit)?, onPull: (Float) -> Unit) { val w = maxWidth - 32.dp; val h = min(((maxHeight.value - 40) / 3), 112f).dp; val top = (maxHeight - h * 3) / 2; val dens = LocalDensity.current; val wide = with(dens) { w.toPx() }; val down = Brick.falls(Brick.APART) - Brick.APART
    Canvas(Modifier.fillMaxSize()) { val y = (top + h * 3).toPx(); drawRect(Color(0xFF8FA86B), Offset(0f, y), Size(size.width, size.height - y)); drawRect(Color(0xFF6F8A4E), Offset(0f, y), Size(size.width, 5.dp.toPx())) }
    for (b in Brick.entries) { val bw = w * (b.x1 - b.x0) - 4.dp; val bh = h * (b.y1 - b.y0) - 4.dp; val pulled = b == Brick.APART; if (pulled && out >= 0.99f) continue; val drop = if (b in down && loose != null) with(dens) { h.toPx() } * part(fall, if (b == Brick.TOTAL) 0.12f else 0f, if (b == Brick.TOTAL) 1f else 0.8f) else 0f; val lean = if (loose != null) part(fall, 0.1f, 1f) * (if (b == Brick.TOTAL) -7f else if (b == Brick.ALTERNATE) 4f else 0f) else 0f
        val box = Modifier.offset(16.dp + w * b.x0 + 2.dp, top + h * (3 - b.y1) + 2.dp).size(bw, bh).graphicsLayer { translationY = drop; rotationZ = lean; if (pulled) translationX = -out * wide * 0.62f }
        Box(box.drawBehind { brick(Color(b.warm), b in chosen, falls = gone != null, missing = b == gone) }.let { m -> if (onTap != null) m.tappable("Brick: ${b.says}${if (b in chosen) ", chosen" else ""}") { onTap(b) } else if (b == loose) m.testTag("loose brick").semantics { contentDescription = "The loose brick: ${b.says}" }.fingerFor(step, { true }, { _, by -> onPull(-by.x / (wide * 0.42f)) }) else m }.padding(horizontal = 9.dp, vertical = 4.dp), Alignment.Center) { Geo(b.says, style = sans(if (b == Brick.OPPOSITE) 14.sp else 16.sp, Color.White, FontWeight.Bold, TextAlign.Center)) } } }
private val EDGE = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(20f, 14f))
/** [on]: it has been chosen; with [falls] an arrow says that it is thought to come down. */
private fun DrawScope.brick(c: Color, on: Boolean, falls: Boolean, missing: Boolean) { val r = CornerRadius(5.dp.toPx()); drawRoundRect(androidx.compose.ui.graphics.lerp(c, Color.Black, 0.45f), Offset(0f, 0f), size, r); drawRoundRect(androidx.compose.ui.graphics.lerp(c, Color.Black, 0.18f), Offset.Zero, Size(size.width - 2.dp.toPx(), size.height - 5.dp.toPx()), r); drawRoundRect(Color.White.copy(alpha = 0.16f), Offset(5.dp.toPx(), 3.dp.toPx()), Size(size.width - 14.dp.toPx(), 2.dp.toPx()), r)
    for (i in 0..13) { val k = (i * 7919 % 101) / 101f; val q = (i * 104729 % 89) / 89f; drawCircle(Color.Black.copy(alpha = 0.10f), (1 + q).dp.toPx(), Offset(size.width * k, size.height * (0.1f + 0.75f * q))) }; if (on) { drawRoundRect(Color(0xFFFFE08A), Offset.Zero, size, r, style = Stroke(4.dp.toPx())); val o = Offset(size.width - 14.dp.toPx(), 14.dp.toPx()); if (falls) { drawCircle(Color(0xFFFFE08A), 11.dp.toPx(), o); val t = Pens.path().apply { moveTo(o.x, o.y - 6.dp.toPx()); lineTo(o.x, o.y + 6.dp.toPx()); moveTo(o.x - 5.dp.toPx(), o.y + 1.dp.toPx()); lineTo(o.x, o.y + 6.dp.toPx()); lineTo(o.x + 5.dp.toPx(), o.y + 1.dp.toPx()) }; drawPath(t, INK, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
    if (missing) { drawRoundRect(Color.Black.copy(alpha = 0.28f), Offset.Zero, size, r); drawRoundRect(Color.White, Offset(2.dp.toPx(), 2.dp.toPx()), Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()), r, style = Stroke(3.dp.toPx(), pathEffect = EDGE)) } }

/** Through the top of a triangle on the moon, a line that should never meet its base. It crosses it twice, however it is turned. */
@Composable private fun TryLine(stage: Stage, say: String, leave: () -> Unit) { val orb = remember { Orb(stage.rng.nextInt()) }; val base = remember { Aim.random(stage.rng) }; var way by remember { mutableDoubleStateOf(38.0) }; var from by remember { mutableDoubleStateOf(38.0) }; var least by remember { mutableDoubleStateOf(38.0) }; var most by remember { mutableDoubleStateOf(38.0) }; var last by remember { mutableDoubleStateOf(0.0) }; val buzz = rememberBuzz(); val set = rememberGeo(); val lean = remember { stage.rng.nextDouble(8.0, 24.0) * if (stage.rng.nextBoolean()) 1 else -1 }; val tried = most - least; val enough = tried >= 55
    fun to(w: Double) { val was = way; way = w; least = minOf(least, w); most = maxOf(most, w); if ((was / 15).roundToInt() != (w / 15).roundToInt()) buzz() }
    /** Which way the finger lies from the top, over the ground: the line turns so that it stays under the finger. */
    fun toward(o: Offset): Double? { val t = top(base, lean); val v = orb.under(o); if (Ball.gap(t, v) < 8) return null; val h = Ball.ahead(t, v) ?: return null; val f = base.to(t); return atan2(h dot f.up, h dot f.right) / RAD }
    Place(Airs.night, if (tried < 1) say else if (!enough) "It crosses the base line, there and 'there'. Turn it more." else "Every line through the top crosses the base line 'twice'.", if (tried < 1) "Turn the golden line about the top." else "", high = 116, back = { stars() }, pad = { if (enough) Go("So one brick is missing") { leave() } else Keys { Cap("Turn it 15° left") { to(way + 15) }; Cap("Turn it 15° right") { to(way - 15) } } }) {
        Globe(orb, "moon", "A triangle on the moon and a line through its top." + if (tried < 1) "" else " The line crosses the base line twice.", 132, onDown = { o -> toward(o)?.let { last = it }; from = way; true }, onMove = { o, _ -> toward(o)?.let { val d = (it - last + 540) % 360 - 180; last = it; to(way + d) } }) { o -> o.aim = base
            val pole = (base.up * cosd(38.0) + base.out * sind(38.0)).let { (it * cosd(lean) + base.right * sind(lean)).unit }; val t = top(base, lean); val east = (pole cross base.out).unit; val foot = (base.out - pole * (base.out dot pole)).unit; val a = Ball.on(foot, east, -46.0); val b = Ball.on(foot, east, 40.0); val frame = Aim.HOME.let { base }.to(t); val h = frame.heading(way)
            with(o) { ball(); row(pole, 0.0, Color.White.copy(alpha = 0.9f), 3.5f); fill(listOf(t, a, b), PAINT.copy(alpha = 0.2f)); between(t, a, PAINT, 4f, wet = true); between(t, b, PAINT, 4f, wet = true); between(a, b, PAINT, 4f, wet = true); road(t, h, 360.0, GOLD, 4.5f, wet = true)
                val x = (pole cross (t cross h)).unit; for (v in listOf(x, -x)) { val f = near(v) > 0; drawCircle(CREAM.copy(alpha = if (f) 1f else 0.45f), 10.dp.toPx(), at(v)); drawCircle(Color(0xFFD81E5B).copy(alpha = if (f) 1f else 0.45f), 7.dp.toPx(), at(v)) }; drawCircle(CREAM, 8.dp.toPx(), at(t)); drawCircle(INK, 5.5.dp.toPx(), at(t)); plate(set, "top", at(t) + Offset(0f, -24.dp.toPx()), 14f); plate(set, "base line", at(Ball.on(foot, east, -4.0)) + Offset(0f, 18.dp.toPx()), 14f) } } } }
private fun top(b: Aim, lean: Double) = b.go(96.0 - lean, 34.0).out

/** Which bricks come down? Then the brick is drawn out by hand. */
@Composable private fun Topple(stage: Stage, leave: () -> Unit) { var picks by remember { mutableStateOf(setOf<Brick>()) }; var step by remember { mutableIntStateOf(0) }; var out by remember { mutableFloatStateOf(0f) }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val fall = rememberRun(if (step == 2) 1 else null, stage.still, 750); val truth = Brick.falls(Brick.APART) - Brick.APART; val over = step == 2 && fall.value >= 1f; val low = picks - truth; val miss = truth - picks
    fun pull(by: Float) { if (step != 1) return; out = (out + by).coerceIn(0f, 1f); if (out > 0.92f) { out = 1f; step = 2; buzz(); sound.thud() } }
    Place(Airs.wall, when (step) { 0 -> "On a ball the brick with the dashed edge is 'missing'. Which will drop?"; 1 -> "Now pull that brick 'out'."; else -> if (!over) "Look out!" else if (low.isEmpty() && miss.isEmpty()) "Just those two, as you said. '180°' stood on that one brick." else if (low.isNotEmpty()) "'${low.first().says}' stayed. It never needed that brick." else "'${miss.first().says}' came down too. It rested on that brick." }, when (step) { 0 -> "Tap every brick that will come down with it."; 1 -> "Pull it to the left."; else -> if (over) "What stays is true on a ball as well." else "" }, high = 74, pad = { when (step) { 0 -> Go("These will drop", picks.isNotEmpty()) { step = 1 }; 1 -> Cap("Pull it out") { pull(1f) }; else -> Go("Go on", over) { leave() } } }) {
        Wall(picks, out, fall.value, if (step > 0) Brick.APART else null, step, Brick.APART, if (step == 0) { b -> if (b != Brick.APART) picks = if (b in picks) picks - b else picks + b } else null) { pull(it) } } }

@Composable private fun Pulled(stage: Stage) { var step by remember { mutableIntStateOf(0) }; when (step) { 0 -> TryLine(stage, "Through the top, can a line 'never' meet the base line? Try it here.") { step = 1 }; 1 -> Topple(stage) { step = 2 }
    else -> Question(stage, remember { Make.of(stage.rng, Make.STANDS, stage.world, stage.level(), if (stage.rng.nextBoolean()) Bug.FALLS else Bug.TOTAL) }) { stage.done(KEEP) } } }
private val KEEP = Keepsake("The 180° of a triangle stands on one rule: through the top, one line never meets the base. On a ball that rule is missing.", "no such line → total ≠ 180°", "Every line through the top crossed the base line twice, so 'alternate corners' and '180°' came down. 'Opposite corners' stayed.")

// ---------------------------------------------------------------- depth 4: say first which brick it is; and a ground where the lines that miss are many

@Composable private fun Under(stage: Stage) { var step by remember { mutableIntStateOf(0) }; var pick by remember { mutableStateOf<Brick?>(null) }; when (step) {
    0 -> Place(Airs.wall, if (pick == Brick.HALF) "Turn half-way round anywhere on a ball: still '180°'. That brick is sound." else "This is your proof of 180°. Which 'bottom' brick is missing on a ball?", if (pick == Brick.HALF) "So it is the other one." else "Tap it.", high = 74, pad = { Go("Let me see it fail", pick != null) { step = 1 } }) { Wall(setOfNotNull(pick), 0f, 0f, null, 0, null, { b -> if (b.y0 == 0) pick = b }) { } }
    1 -> TryLine(stage, "Can any line through the top 'miss' the base line here?") { step = 2 }; 2 -> Topple(stage) { step = 3 }; 3 -> Saddle(stage) { step = 4 }
    else -> Question(stage, remember { val g = if (stage.rng.nextBoolean()) Ground.MOON else Ground.TOWN; Make.stands(Fact.entries.random(stage.rng), g, true) }) { stage.done(Keepsake("How many lines through the top miss the base? None: over 180°. One: 180°. Many: under 180°.", "none, one, many: over, equal, under", "A ball has none, a floor has one, and I pulled a triangle on a ground that has many.")) } } }

/** Ground on which many lines miss, shown on a round map that keeps every corner true (Poincaré's disc). */
internal object Many { private fun mul(a: P, b: P) = P(a.x * b.x - a.y * b.y, a.x * b.y + a.y * b.x); private fun over(a: P, b: P) = mul(a, P(b.x, -b.y)) / (b.x * b.x + b.y * b.y)
    /** The map moved so that [a] lies in the middle. */
    fun seen(z: P, a: P) = over(z - a, P(1.0, 0.0) - mul(P(a.x, -a.y), z)); fun back(z: P, a: P) = seen(z, a * -1.0)
    fun corner(b: P, a: P, c: P): Double { val u = seen(b, a); val v = seen(c, a); return abs(atan2(u cross v, u dot v)) / RAD }
    fun ends(a: P, b: P): Pair<P, P> { val w = seen(b, a).unit; return back(w * -0.99999, a) to back(w * 0.99999, a) }
    fun line(a: P, way: Double): List<P> { val w = P.polar(1.0, way); return (-30..30).map { back(w * (it / 30.0 * 0.9999), a) } }
    fun between(a: P, b: P): List<P> { val w = seen(b, a); return (0..24).map { back(w * (it / 24.0), a) } }
    fun three(r: Double) = listOf(90.0, 210.0, 330.0).map { P.polar(r, it) }
    fun total(r: Double) = three(r).let { t -> (0..2).sumOf { corner(t[(it + 1) % 3], t[it], t[(it + 2) % 3]) } }
    /** Ways through [a] that never meet the line through [b] and [c]. */
    fun missing(a: P, b: P, c: P): List<Double> { val (e, f) = ends(b, c); val u = seen(e, a).dir; var w = (seen(f, a).dir - u + 540) % 360 - 180; val mid = u + w / 2; w = abs(w) / 2; val room = 90 - w; return listOf(-0.7, 0.0, 0.7).map { mid + 90 + it * room } } }

@Composable private fun Saddle(stage: Stage, leave: () -> Unit) { var r by remember { mutableDoubleStateOf(0.22) }; var low by remember { mutableDoubleStateOf(180.0) }; val set = rememberGeo(); val total = Many.total(r); val buzz = rememberBuzz(); val turn = remember { stage.rng.nextDouble(-20.0, 20.0) }; val enough = low < 95; fun to(x: Double) { val n = x.coerceIn(0.12, 0.9); if ((Many.total(n) / 15).toInt() != (Many.total(r) / 15).toInt()) buzz(); r = n; low = minOf(low, Many.total(n)) }
    Place(Airs.sea, if (enough) "'Under' 180°, and less the larger it grows." else if (low < 179 && r > 0.23) "'${num(total, 0)}°'. Pull it larger still." else "Here 'many' lines miss the base. Pull a corner out: what is the total?", if (low >= 179 || r <= 0.23 && !enough) "Lines look bent here, but corners are true." else if (enough) "Where many lines miss, corners shrink." else "", high = 86, pad = { Keys { Note("${num(total, 0)}°", on = enough); if (enough) Go("Go on") { leave() } else Cap("Larger") { to(r + 0.12) } } }) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val big = min(w / 2, h / 2) - with(LocalDensity.current) { 14.dp.toPx() }; val c = Offset(w / 2, h / 2); fun at(p: P) = P.polar(p.len, p.dir + turn).let { Offset(c.x + (it.x * big).toFloat(), c.y - (it.y * big).toFloat()) }
        Canvas(Modifier.fillMaxSize().testTag("saddle").semantics { contentDescription = "A round map of another ground. The triangle's corners total ${num(total, 0)} degrees." }.fingerFor(Unit, { true }, { o, by -> val u = o - c; val l = u.getDistance().coerceAtLeast(1f); to(r + (u.x * by.x + u.y * by.y) / l / big) })) { val t = Many.three(r); fun path(ps: List<P>) = Pens.path().apply { ps.forEachIndexed { i, p -> val o = at(p); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
            drawCircle(Color(0xFFDDF3E8), big, c); drawCircle(Color(0xFF7FC4AE), big, c, style = Stroke(3.dp.toPx())); val (e, f) = Many.ends(t[1], t[2]); drawPath(path(Many.between(e, f)), Color(0xFF0B5F70).copy(alpha = 0.6f), style = Stroke(2.5.dp.toPx())); for (g in Many.missing(t[0], t[1], t[2])) drawPath(path(Many.line(t[0], g)), Color(0xFFD08A00), style = Stroke(2.5.dp.toPx()))
            val all = Pens.path(); for (i in 0..2) Many.between(t[i], t[(i + 1) % 3]).forEachIndexed { k, p -> val o = at(p); if (i == 0 && k == 0) all.moveTo(o.x, o.y) else all.lineTo(o.x, o.y) }; all.close(); drawPath(all, PAINT.copy(alpha = 0.25f)); drawPath(all, PAINT, style = Stroke(4.5.dp.toPx(), join = StrokeJoin.Round)); for (p in t) { drawCircle(INK, 11.dp.toPx(), at(p)); drawCircle(CREAM, 9.dp.toPx(), at(p)); drawCircle(PAINT, 6.dp.toPx(), at(p)) }; if (r < 0.8) for (p in t) plate(set, "${num(total / 3, 0)}°", at(p) + (at(p) - c).let { it / it.getDistance() } * 26.dp.toPx(), 15f) } } }
