package org.navgurukul.geometry.g02

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.min
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz

private const val LENS = 72f
private const val BEAD = 30f

/** The weave of the cloth: small crosses, so the eye can see the cloth itself grow. There are hundreds, so they are laid out once and drawn in one go. */
private class Weave { private val pen = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE6CF9E.toInt(); strokeCap = android.graphics.Paint.Cap.ROUND }; private var lines = FloatArray(0); private var laid: List<Any>? = null
    fun draw(on: DrawScope, v: Offset, u: Float) { val key = listOf(v, u, on.size)
        if (key != laid) { laid = key; val g = 26 * u; val arm = 3 * u; val area = Rect(Offset.Zero, on.size); val all = ArrayList<Float>(); pen.strokeWidth = 1.5f * u
            for (i in -9..9) for (j in -14..14) { val x = v.x + (i + 0.5f) * g; val y = v.y + (j + 0.5f) * g; if (area.contains(Offset(x, y))) all += listOf(x - arm, y, x + arm, y, x, y - arm, x, y + arm) }; lines = all.toFloatArray() }
        on.drawContext.canvas.nativeCanvas.drawLines(lines, pen) } }

/** A corner made of two threads with glass beads, sewn on cloth. Everything on the cloth grows in a lens, so everything is drawn by this. */
private fun DrawScope.sewn(v: Offset, u: Float, k: Corner, arms: Float, weave: Weave, arc: Boolean = true) { weave.draw(this, v, u)
    if (arc) wedge(v, k.r * u, k.s, k.way * k.t.toDouble(), Hue.turn.copy(alpha = 0.45f)); if (arc) turnArc(v, k.r * u, k.s, k.way * k.t.toDouble(), Hue.deep, 3.dp)
    drawLine(ON_LIGHT.start, v, v + ray(k.s) * arms * u, 2.25.dp.toPx(), StrokeCap.Round); drawLine(Hue.ink, v, v + ray(k.end) * arms * u, 4.dp.toPx(), StrokeCap.Round)
    var i = 1; while (i * BEAD < arms) { bead(v + ray(k.s) * (i * BEAD * u), 6.5f * u, Hue.teal); bead(v + ray(k.end) * (i * BEAD * u), 6.5f * u, Hue.rani); i++ } }
private fun DrawScope.bead(c: Offset, r: Float, color: Color) { drawCircle(color, r, c); drawCircle(Color.White.copy(alpha = 0.55f), r * 0.32f, c + Offset(-r * 0.3f, -r * 0.35f)) }

private val RIM = Path(); private val POINT = Path()
/** The lens at [c]: whatever [what] draws, [zoom] times as large about the middle of the glass, inside a brass ring with a handle. */
private fun DrawScope.lens(c: Offset, r: Float, zoom: Float, handle: Boolean = true, over: DrawScope.() -> Unit = {}, what: DrawScope.() -> Unit) {
    if (handle) { val a = c + ray(-52.0) * (r + 4.dp.toPx()); val b = c + ray(-52.0) * (r + 62.dp.toPx()); drawLine(Color(0x33000000), a + Offset(0f, 4.dp.toPx()), b + Offset(0f, 4.dp.toPx()), 15.dp.toPx(), StrokeCap.Round); drawLine(Color(0xFF7A3B1D), a, b, 14.dp.toPx(), StrokeCap.Round); drawLine(Color(0xFFA85A32), a, b, 5.dp.toPx(), StrokeCap.Round) }
    drawCircle(Color(0x2A000000), r + 6.dp.toPx(), c + Offset(0f, 5.dp.toPx())); RIM.rewind(); RIM.addOval(Rect(c, r))
    clipPath(RIM) { drawRect(Color(0xFFFFFBF0)); withTransform({ scale(zoom, zoom, c) }) { what() }; over() }
    drawCircle(Color(0xFFB98524), r + 3.dp.toPx(), c, style = Stroke(7.dp.toPx())); drawCircle(Color(0xFFF1CE74), r + 4.5.dp.toPx(), c, style = Stroke(2.dp.toPx()))
    drawArc(Color.White.copy(alpha = 0.55f), 200f, 46f, false, c - Offset(r, r) * 0.86f, Size(r, r) * 1.72f, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round)) }

/** A sheet of paper on the cloth down to [low], with a round hole where the lens lies. [alpha] fades it away. */
private fun DrawScope.paper(c: Offset, r: Float, low: Float, alpha: Float) { if (alpha <= 0.01f) return; val d = density; val at = Offset(10 * d, 4 * d); val sheet = Size(size.width - 20 * d, low - 4 * d); RIM.rewind(); RIM.addOval(Rect(c, r))
    clipPath(RIM, ClipOp.Difference) { drawRoundRect(Color(0xFF5A4320).copy(alpha = 0.18f * alpha), at + Offset(0f, 4 * d), sheet, CornerRadius(8 * d)); drawRoundRect(Color(0xFFE3CBA0).copy(alpha = alpha), at, sheet, CornerRadius(8 * d))
        for (i in 1..6) { val y = 4 * d + sheet.height * i / 7f; drawLine(Color(0xFFD6BA88).copy(alpha = alpha * 0.7f), Offset(at.x, y), Offset(at.x + sheet.width, y + 5 * d), d) } } }

private enum class See { UNDER, OPEN, BET, CORNER, ALONG, PUSH, SO, WHICH, TOLD }

/**
 * A lens makes lines and gaps bigger. What does it do to a turn? The first time: say it, then look. Someone who comes back sees only what the lens shows and says what lies under it,
 * and later only a piece of each line, and then finds out why.
 */
@Composable
internal fun LensWay(stage: Stage) {
    val still = stage.still; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val dens = LocalDensity.current
    fun corner(how: Make.Glass) = Make.under(how, stage.rng).sat(stage.pose().copy(small = 0.0), stage.rng)
    fun page(k: Corner, how: Make.Glass) = Make.glass(k, how, stage.gap(Sense.ANGLE, k.t.toDouble()), stage.rng)
    // What the opening page and the last one ask.
    val first = remember { when { stage.depth >= 3 -> Make.Glass.BESIDE; stage.depth == 2 -> Make.Glass.BACK; else -> Make.Glass.FRONT } }; val final = if (stage.depth >= 3) Make.Glass.BACK else Make.Glass.FRONT
    val k = remember { corner(first) }; val under = remember { page(k, first) }; val deep = stage.depth >= 2; val guess = remember { mutableIntStateOf(-1) }
    var see by remember { mutableStateOf(if (deep) See.UNDER else See.BET) }; val bet = remember { mutableStateSetOf<Int>() }
    // Where the middle of the lens is, counted from the corner in dp of the design.
    var at by remember { mutableStateOf<Offset?>(null) }; val rest = remember { arrayOf(Offset(96f, 150f)) }; val hand = remember { arrayOf(Offset.Zero) }; val weave = remember { Weave() }; val slide = rememberGlide(still); var trip by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }; val zoom = rememberGlide(still)
    var held by remember { mutableStateOf(false) }; var broke by remember { mutableStateOf(false) }; val pushed = remember { mutableStateSetOf<Int>() }; val push = rememberGlide(still); var end by remember { mutableIntStateOf(-1) }
    // Until it is moved it lies where the scene has room for it.
    fun where() = trip?.let { (a, b) -> mix(a, b, slide.at) } ?: at ?: rest[0]
    val on = (trip != null || at != null) && where().getDistance() < 3f
    val views = remember { page(if (deep) corner(final) else k, final) }
    val choice = remember { mutableIntStateOf(-1) }; val pick = choice.intValue; val fly = rememberGlide(still); val off = rememberGlide(still)

    fun move(to: Offset) { trip = where() to to; slide.set(0.0); slide.run(650) { at = to; trip = null }; zoom.run(500) }
    fun which() { see = See.WHICH; stage.asked() }
    fun moved() { val where = where(); if (see == See.ALONG && where.getDistance() in 40f..LENS + 90f) { val d = listOf(k.s, k.end).minOf { a -> val r = ray(a); abs(where.x * r.y - where.y * r.x) }; if (d > 9f && d < LENS * 0.8f || where.getDistance() < LENS && d > 6f) broke = true } }
    val line = ray(k.s) * 78f + ray(k.s + if (k.way > 0) -90.0 else 90.0) * 22f; val beside = ray(k.s + k.way * k.t / 2.0) * 66f

    fun ask(p: SameTurn, at: Int) { stage.tell(p, letter(at), look = p.model.look(), turned = 0.0); if (letter(at) == p.answer) sounds.good() else sounds.thud() }
    val knew = guess.intValue == under.best

    val say = when (see) {
        See.UNDER -> if (first == Make.Glass.BACK) "The lens makes a hidden corner 'twice as big'. Which one is it?" else "The lens lies 'beside' a hidden corner, and doubles it. Which one is it?"
        See.OPEN -> if (first == Make.Glass.BACK) (if (knew) "Yes. The lines run straight on under the lens. They do 'not' turn." else "The lines run straight on under the lens. So they did 'not' turn.") else if (knew) "Yes. Each piece points the same way as the 'real' line, the dotted one." else "Each piece points the same way as the 'real' line, the dotted one."
        See.BET -> "This lens makes things twice as big. Tap what will 'grow'."
        See.CORNER -> if (!on) "Lay the lens on the corner." else if (2 in bet) "You said the turn would grow. The lines did 'not' turn." else "The beads moved out. The lines did 'not' turn."
        See.ALONG -> if (!broke) "Now slide it off the corner. Watch the lines at the edge." else "A line jumps at the edge, but it keeps its 'direction'."
        See.PUSH -> if (pushed.size < 2) "Why? Tap each bead in the lens to see where it came from." else "Each bead went straight out from the middle."
        See.SO -> when (end) { -1 -> "So where does the lens put a bead that lies on a line?"; 0 -> "Every bead stays on its own line. So the lines cannot 'turn'."; else -> "Then the thread would leave its line. Look: it does 'not'." }
        See.WHICH -> if (final == Make.Glass.BACK) "Now the lens lies 'on' the point. Which corner is under the paper?" else "Someone looked at this corner through a lens. What did they see?"
        See.TOLD -> if (letter(pick) == views.answer) "Yes. Bigger lines, the 'same turn'." else "The lines would have to 'turn'. A lens cannot do that." }
    Place(say, Hue.linen, pad = {
        when (see) {
            See.UNDER -> Go("This one", guess.intValue >= 0) { ask(under, guess.intValue); see = See.OPEN; off.run(1000) }
            See.OPEN -> Go("Next", !off.busy) { at = Offset.Zero; zoom.set(1.0); see = if (first == Make.Glass.BESIDE) See.PUSH else See.ALONG }
            See.BET -> { Bar { Slip("The lines", 0 in bet) { flip(bet, 0) }; Slip("The gaps", 1 in bet) { flip(bet, 1) }; Slip("The turn", 2 in bet) { flip(bet, 2) } }; Go("Now look", bet.isNotEmpty()) { stage.tell(LensBet(k.t), if (2 in bet) "yes" else "no", look = k.look()); see = See.CORNER } }
            See.CORNER, See.ALONG -> Bar { Slip("Move the lens") { val stops = if (see == See.CORNER) listOf(Offset.Zero) else listOf(line, beside, Offset.Zero); val i = stops.indexOfFirst { (it - where()).getDistance() < 4f }; move(stops[(i + 1) % stops.size]); if (see == See.ALONG) broke = true }
                Go("Next", if (see == See.CORNER) on && !zoom.busy else broke) { if (see == See.CORNER) see = See.ALONG else which() } }
            See.PUSH -> Go("So…", pushed.size == 2) { see = See.SO }
            See.SO -> if (end != 0) Bar(gap = 6.dp) { listOf("On the same line", "Off to one side").forEachIndexed { i, t -> Slip(t, end == i) { end = i; push.set(0.0); push.run(900) } } } else Go("Next") { which() }
            See.WHICH -> Go("This one", pick >= 0) { ask(views, pick); see = See.TOLD; fly.run(900) }
            See.TOLD -> Go("Keep this") { stage.done(Keepsake("A bigger drawing has longer lines and bigger gaps, but the 'same turn'.", "∠A = ∠A′", if (stage.depth >= 3) "In a lens each bead moved straight out along its own line." else "A lens that doubles everything left the two lines where they were.")) } }
    }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = with(dens) { min(w / 360.dp, h / 440.dp).coerceAtMost(1.25f) * density }
        if (see <= See.OPEN) Covered(under, first, guess, see == See.OPEN, off.at, weave, u, W, H)
        else if (see >= See.WHICH && final == Make.Glass.BACK) Covered(views, final, choice, see == See.TOLD, fly.at, weave, u, W, H)
        else if (see < See.WHICH) { val b = k.copy(a = 100).box(); val v = Offset(W / 2, H * 0.44f) - Offset((b[0] + b[2]) / 2, (b[1] + b[3]) / 2) * u; val z = 1 + zoom.at
            fun mine(p: Offset) = (p - v) / u
            // The whole glass stays on the cloth. It starts in the emptiest corner, with room for its handle.
            fun kept(p: Offset): Offset { val m = LENS + 10; return Offset(p.x.coerceIn((m * u - v.x) / u, ((W - m * u) - v.x) / u), p.y.coerceIn((m * u - v.y) / u, ((H - m * u) - v.y) / u)) }
            rest[0] = remember(v, u) { val near = listOf(Offset.Zero) + listOf(k.s, k.end).flatMap { a -> (1..5).map { ray(a) * (it * 30f) } }; listOf(-999f, 999f).flatMap { x -> listOf(-999f, 999f).map { y -> kept(Offset(x, y)).let { if (y > 0) it - Offset(if (x > 0) 14f else 0f, 40f) else it - Offset(if (x > 0) 14f else 0f, 0f) } } }.maxBy { p -> near.minOf { (it - p).getDistance() } } }
            val where = where()
            Canvas(Modifier.fillMaxSize().testTag("cloth").semantics { contentDescription = "A corner sewn with beads. " + if (on) "The lens is on the corner. Its beads are twice as far apart; its lines lie where they were." else "The lens lies beside it." }.finger(
                onDown = { p -> val o = mine(p) - where; when { see == See.PUSH -> { listOf(k.s, k.end).forEachIndexed { i, a -> if ((mine(p) - ray(a) * 2 * BEAD).getDistance() < 28) { pushed += i; sounds.pop(); push.set(0.0); push.run(600) } }; false }
                    see != See.CORNER && see != See.ALONG -> false
                    // The glass or its handle.
                    o.getDistance() < LENS + 12 || (o - ray(-52.0) * (LENS + 36)).getDistance() < 44 -> { at = where; hand[0] = where; trip = null; held = true; if (zoom.at < 1f && !zoom.busy) zoom.run(500); true }; else -> false } },
                onMove = { _, by -> hand[0] += by / u; at = kept(hand[0]); moved() },
                onUp = { _, _ -> held = false; if (where().getDistance() < 22f) { at = Offset.Zero; buzz() } })) {
                sewn(v, u, k, 150f, weave); val c = v + where * u
                lens(c, LENS * u, if (see == See.BET) 1f else z, over = {
                    if (see == See.CORNER && on || see >= See.PUSH) { for (a in listOf(k.s, k.end)) { val p = v + ray(a) * BEAD * u; drawCircle(Hue.ink.copy(alpha = 0.55f), 6.5f * u, p, style = Stroke(1.5.dp.toPx())) } }
                    if (see == See.PUSH || see == See.SO) listOf(k.s, k.end).forEachIndexed { i, a -> if (i in pushed) { val x = v + ray(a) * BEAD * u; val y = v + ray(a) * (2 * BEAD - 13) * u; arrow(x, y, Hue.deep) } }
                    // What "off to one side" would look like.
                    if (see == See.SO && end == 1) { val e = push.at; val a = k.end; val from = v + ray(a) * BEAD * u; val to = v + ray(a + 26) * 2 * BEAD * u; drawLine(Hue.rani.copy(alpha = 0.5f), from, mix(from, to, e), 2.dp.toPx(), StrokeCap.Round); bead(mix(from, to, e), 9f * u, Hue.rani.copy(alpha = 0.45f)) }
                }) { sewn(v, u, k, 150f, weave) }
                if (see == See.ALONG && broke) for (a in listOf(k.s, k.end)) aim(v, c, u, a, z) }
            Here { if (see == See.CORNER && !on) Hush("The glass", v + where * u, 90.dp) { move(Offset.Zero) }; if (see == See.CORNER || see == See.ALONG) Hush("Put the lens on the corner", v, 60.dp) { move(Offset.Zero) }; if (see == See.ALONG) Hush("Put the lens on a line", v + line * u) { move(line); broke = true }
                if (see == See.PUSH) listOf(k.s, k.end).forEachIndexed { i, a -> Hush("Bead ${i + 1} in the lens", v + ray(a) * 2 * BEAD * u) { pushed += i; push.set(0.0); push.run(600) } } }
        } else { val v0 = views.model.centred(Offset(W / 2, H * 0.22f), u * 2); val rr = min(50f * u, (W - 76 * dens.density) / 6)
            fun mid(i: Int) = Offset(W / 2 + (i - 1) * (rr * 2 + 20 * dens.density), H * 0.62f)
            Canvas(Modifier.fillMaxSize().testTag("views").semantics { contentDescription = "A small corner, and three views through a lens."; shows(views) }.finger(onDown = { p -> see == See.WHICH && views.options.indices.any { (p - mid(it)).getDistance() < rr * 1.1f }.also { if (it) choice.intValue = views.options.indices.minBy { i -> (p - mid(i)).getDistance() } } })) {
                corner(v0, views.model, u * 2)
                views.options.forEachIndexed { i, o -> val c = mid(i); val b = o.copy(a = 40, r = 14).box(); val vv = c - Offset((b[0] + b[2]) / 2, (b[1] + b[3]) / 2) * u * 0.8f
                    if (i == pick) drawCircle(Hue.turn, rr + 11.dp.toPx(), c)
                    lens(c, rr, 1f, handle = false, over = { if (see == See.TOLD) { val e = fly.at; val m = views.model; val p = mix(v0, vv, e); for (a in listOf(m.s, m.end)) drawLine(Hue.rani, p, p + ray(a) * mix(m.a * 2f, 120f, e) * u, 3.dp.toPx(), StrokeCap.Round) } }) {
                        wedge(vv, 20 * u, o.s, o.way * o.t.toDouble(), Hue.turn.copy(alpha = 0.45f)); turnArc(vv, 20 * u, o.s, o.way * o.t.toDouble(), Hue.deep, 4.dp)
                        drawLine(ON_LIGHT.start, vv, vv + ray(o.s) * 140 * u, 4.dp.toPx()); drawLine(Hue.ink, vv, vv + ray(o.end) * 140 * u, 7.dp.toPx()) }
                    geo(set, letter(i), c + Offset(0f, rr + 26.dp.toPx()), display(20.sp, Hue.ink)) } }
            Here { views.options.indices.forEach { i -> Hush("View ${letter(i)}", mid(i), 90.dp) { if (see == See.WHICH) choice.intValue = i } } } }
    }
}

/** A corner on cloth under paper. Only a lens is free, on its point or beside it; three corners below to choose from. When it is [told], the paper goes ([gone] runs from 0 to 1) and the whole corner is seen. */
@Composable
private fun Covered(p: SameTurn, how: Make.Glass, pick: MutableIntState, told: Boolean, gone: Float, weave: Weave, u: Float, W: Float, H: Float) { val set = rememberGeo(); val dens = LocalDensity.current; val d = dens.density
    val k = p.model; val wide = (W - 44 * d) / 3; val high = min(wide * 0.92f, H * 0.3f)
    // The paper reaches down to the cards, the lens lies in its middle, and the lines end where the paper still covers them.
    val low = H - high - 46 * d; val c = Offset(W / 2, low / 2); val r = LENS * u; val v = if (how == Make.Glass.BACK) c else c - ray(k.s + k.way * k.t / 2.0) * SIDE * u; val arms = min(130f, (low / 2 - 12 * d) / u)
    fun mid(i: Int) = Offset(22 * d + wide * (i + 0.5f), H - high / 2 - 34 * d)
    val q = scaleFor(p.options, wide - 26 * d, high - 22 * d, 1.1f * u)
    Canvas(Modifier.fillMaxSize().clipToBounds().testTag("covered").semantics { contentDescription = "Paper with a lens in it, and three corners. " + if (told) "The paper is gone." else if (how == Make.Glass.BACK) "In the lens is a corner, twice as big as it is." else "In the lens is a piece of each line, twice as big as it is."; shows(p) }) {
        sewn(v, u, k, arms, weave); paper(c, r, low, 1 - gone); val real = told && gone > 0.95f && how == Make.Glass.BESIDE
        // The real lines run on under the glass, beside the pieces that it shows.
        lens(c, r, 2f, handle = false, over = { if (real) for (a in listOf(k.s, k.end)) { val x = ray(a); dots(v, v + x * arms * u, Hue.deep, 3.5f * d); arrow(v + x * 44f * u, v + x * 72f * u, Hue.deep); val w = c + (v - c) * 2f; val n = w + x * ((c - w).x * x.x + (c - w).y * x.y); arrow(n - x * 16f * u, n + x * 16f * u, Hue.deep, 5 * d) } }) { sewn(v, u, k, 150f, weave, arc = how == Make.Glass.BACK) }
        p.options.forEachIndexed { i, o -> val m = mid(i); val size = Size(wide - 8 * d, high); val at = m - Offset(size.width / 2, size.height / 2); val on = i == pick.intValue
            drawRoundRect(Color.White, at, size, CornerRadius(12 * d)); drawRoundRect(if (told && i == p.best) Hue.teal else if (on) Hue.deep else Color(0x33000000), at, size, CornerRadius(12 * d), style = Stroke(if (on || told && i == p.best) 3.5f * d else d))
            corner(o.centred(m, q), o, q); geo(set, letter(i), Offset(m.x, m.y + high / 2 + 17 * d), display(20.sp, if (on) Hue.deep else Hue.ink)) } }
    Here { p.options.indices.forEach { i -> Box(Modifier.offset { IntOffset((mid(i).x - wide / 2).toInt(), (mid(i).y - high / 2).toInt()) }.size(with(dens) { wide.toDp() }, with(dens) { (high + 32 * d).toDp() }).clickable(remember { MutableInteractionSource() }, null, enabled = !told) { pick.intValue = i }.semantics { contentDescription = "Corner ${letter(i)}"; selected = i == pick.intValue }) } }
}
/** How far beside the point the lens lies: the point stays outside the glass, and both lines cross it, whichever corner [Make.under] gives. */
internal const val SIDE = 52f
private fun flip(s: MutableSet<Int>, i: Int) { if (!s.remove(i)) s += i }
internal fun DrawScope.arrow(a: Offset, b: Offset, color: Color, w: Float = 3.5.dp.toPx()) { val d = b - a; val l = d.getDistance(); if (l < 1f) return; val n = d / l; val h = 9.dp.toPx(); drawLine(color, a, b - n * h * 0.7f, w, StrokeCap.Round); val q = Offset(-n.y, n.x); val m = b - n * h; drawPath(POINT.apply { rewind(); moveTo(b.x, b.y); lineTo(m.x + q.x * h * 0.6f, m.y + q.y * h * 0.6f); lineTo(m.x - q.x * h * 0.6f, m.y - q.y * h * 0.6f); close() }, color) }
/** Matching small arrows on a line outside the lens and on the same line inside it: they point the same way. */
private fun DrawScope.aim(v: Offset, c: Offset, u: Float, deg: Double, z: Float) { val r = ray(deg); val inside = c + (v - c) * z; val rel = c - inside; val t = rel.x * r.x + rel.y * r.y; val foot = inside + r * t
    if (t > 0 && (foot - c).getDistance() < LENS * 0.8f * u) arrow(foot - r * 16f * u, foot + r * 16f * u, Hue.deep, 5.dp.toPx())
    val o = listOf(135f, 24f).map { v + r * it * u }.firstOrNull { (it - c).getDistance() > (LENS + 24) * u } ?: return; arrow(o - r * 16f * u, o + r * 16f * u, Hue.deep, 5.dp.toPx()) }
