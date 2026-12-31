package org.navgurukul.geometry.g20

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz

// A question about a mat on the verandah floor: a strong hem all round, light straw inside. After the answer an ant walks the hem, or rows fill the straw.

internal val STONE = Brush.verticalGradient(listOf(Color(0xFFEFF5F2), Color(0xFFDCE8E3), Color(0xFFC9D9D3)))
internal val STRAW = Color(0xFFF1EBC2); internal val STRAW2 = Color(0xFFDCD08C)

/** Short straws lying anyhow in a mat, made once. They never line up into squares, so nobody counts them. */
internal class Straw(v: V, x0: Double, y0: Double, x1: Double, y1: Double) { val path = Path(); init { val r = Random(5); val a = v.u * v.u * (x1 - x0) * (y1 - y0); val n = (a / (v.u * v.u) * 9).toInt().coerceIn(40, 420); val s = (v.u * 0.13f).coerceIn(6f, 16f); repeat(n) { val c = v.at(x0 + r.nextDouble() * (x1 - x0), y0 + r.nextDouble() * (y1 - y0)); val t = r.nextDouble() * 3.14; val e = Offset(cos(t).toFloat(), sin(t).toFloat()) * s; path.moveTo(c.x - e.x, c.y - e.y); path.lineTo(c.x + e.x, c.y + e.y) } } }
internal fun DrawScope.straw(shape: Path, s: Straw, u: Float, hem: Float = 6 * u) { drawContext.canvas.save(); drawContext.canvas.translate(2 * u, 5 * u); drawPath(shape, Color.Black.copy(alpha = 0.13f)); drawContext.canvas.restore(); drawPath(shape, STRAW); clipPath(shape) { drawPath(s.path, STRAW2, style = Stroke(1.6f * u, cap = StrokeCap.Round)) }; if (hem > 0) drawPath(shape, Hue.edge, style = Stroke(hem, join = StrokeJoin.Miter)) }
/** The floor: big stones, two joints only, set aslant so that they are no ruler. */
internal fun DrawScope.stones(u: Float) { val c = Color(0xFFAFC4BC).copy(alpha = 0.5f); drawLine(c, Offset(-10f, size.height * 0.30f), Offset(size.width, size.height * 0.22f), 2 * u); drawLine(c, Offset(-10f, size.height * 0.86f), Offset(size.width, size.height * 0.78f), 2 * u); drawLine(c, Offset(size.width * 0.70f, 0f), Offset(size.width * 0.74f, size.height * 0.25f), 2 * u); drawLine(c, Offset(size.width * 0.22f, size.height * 0.28f), Offset(size.width * 0.29f, size.height * 0.84f), 2 * u) }
internal fun DrawScope.ant(c: Offset, deg: Float, s: Float) = rotate(deg, c) { val k = Color(0xFF3A1D12); for (i in -1..1) { val x = c.x + i * s * 0.35f; drawLine(k, Offset(x, c.y), Offset(x + i * s * 0.3f, c.y - s * 0.8f), s * 0.12f, StrokeCap.Round); drawLine(k, Offset(x, c.y), Offset(x + i * s * 0.3f, c.y + s * 0.8f), s * 0.12f, StrokeCap.Round) }
    drawOval(k, c + Offset(-s * 1.25f, -s * 0.40f), Size(s, s * 0.8f)); drawCircle(k, s * 0.27f, c); drawCircle(k, s * 0.36f, c + Offset(s * 0.62f, 0f)); drawLine(k, c + Offset(s * 0.8f, -s * 0.1f), c + Offset(s * 1.35f, -s * 0.5f), s * 0.09f); drawLine(k, c + Offset(s * 0.8f, s * 0.1f), c + Offset(s * 1.35f, s * 0.5f), s * 0.09f) }

/** A number beside the middle of a side, outside a shape whose corners go round with the inside on the left. */
internal fun DrawScope.beside(set: GeoSetter, v: V, a: P, b: P, text: String, u: Float, far: Float = 21f, color: Color = Hue.edge, gap: Float = 5f) { val p = v.at(a); val q = v.at(b); val e = (q - p) / (q - p).getDistance().coerceAtLeast(1f); val b = set.set(text, display(16.sp, color))
    // A wide label stands further off from an upright side than from a level one, so that it never lies on it.
    val clear = kotlin.math.abs(e.y) * (b.w / 2 + 6 * u) + kotlin.math.abs(e.x) * maxOf(b.h / 2 + 3.5f * u, 10 * u) + gap * u; label(set, text, (p + q) / 2f + Offset(-e.y, e.x) * (if (far < 0) -maxOf(-far * u, clear) else maxOf(far * u, clear)), u, color, size = 16f) }
/** Goes round [ring] as far as [k], and gives the place it has reached and the way it faces. */
internal fun DrawScope.trace(v: V, ring: List<P>, k: Float, u: Float, path: Path, color: Color = Hue.fresh, wide: Float = 5f, walker: Boolean = true) { if (k <= 0) return; val w = Walker(ring); val s = w.total * k; val pts = ArrayList<Offset>(); var x = 0.0; for (i in w.legs.indices) { pts += v.at(w.legs[i].first); x += w.lens[i]; if (x > s) break }; val at = v.at(w.at(s)); pts += at; path.trace(pts, false); drawPath(path, color, style = Stroke(wide * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (walker && k < 1f) { val (a, b) = w.legs[w.leg(s)]; ant(at, heading(v.at(a), v.at(b)), 9 * u) } }
/** Rows of [l] squares fill a mat from the top, [half] half metres deep, as far as [k]; each carries the count so far. */
internal fun DrawScope.fill(set: GeoSetter, v: V, l: Int, half: Int, k: Float, u: Float, path: Path, count: Boolean = true) { val w = half / 2.0; val all = (half + 1) / 2; val n = (k * all + 0.001f).toInt(); for (j in 0 until n) { val top = w - j; val low = maxOf(0.0, top - 1); path.trace(listOf(P(0.0, low), P(l.toDouble(), low), P(l.toDouble(), top), P(0.0, top)).map { v.at(it) }); drawPath(path, if (j % 2 == 0) Hue.weedLight else Color(0xFFB2D95A)); drawPath(path, Hue.weedLine, style = Stroke(1.5f * u)); for (i in 1 until l) drawLine(Hue.weedLine, v.at(i.toDouble(), low), v.at(i.toDouble(), top), 1.4f * u) }
    if (count && v.u > 27 * u) for (j in 0 until n) label(set, num(minOf(2 * (j + 1), half) * l), v.at(l - 0.5, maxOf(w - j - 0.5, 0.25)), u, Hue.inside, size = 14f) else if (n > 0) label(set, num(minOf(2 * n, half) * l), v.at(l / 2.0, w / 2), u, Hue.inside, size = 16f) }

/** Something to scribble on when the question has no figure. */
@Composable internal fun BoxWithConstraintsScope.Slate(says: String) { val lines = remember { mutableStateListOf<List<Offset>>() }; var now by remember { mutableStateOf<List<Offset>>(emptyList()) }; val d = LocalDensity.current.density; val set = rememberGeo()
    Canvas(Modifier.fillMaxSize().testTag("slate").semantics { contentDescription = says }.finger(onDown = { now = listOf(it); true }, onMove = { p, _ -> now = now + p }, onUp = { _, tapped -> if (tapped) lines.clear() else lines += now; now = emptyList() })) { val u = d; val r = Rect(16 * u, 8 * u, size.width - 16 * u, size.height - 8 * u); drawRoundRect(Color(0xFF8A5A2B), r.topLeft, r.size, androidx.compose.ui.geometry.CornerRadius(16 * u)); drawRoundRect(Color(0xFF2F4A45), r.topLeft + Offset(8 * u, 8 * u), Size(r.width - 16 * u, r.height - 16 * u), androidx.compose.ui.geometry.CornerRadius(10 * u))
        for (s in lines + listOf(now)) if (s.size > 1) drawPath(pathOf(s, false), Color(0xFFF6F3E6), style = Stroke(3 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)); if (lines.isEmpty() && now.isEmpty()) label(set, "Sketch it here, if you like.", r.center, u, Color(0xFFDDE8DF), Color.Transparent, 17f) else label(set, "Tap to wipe", Offset(r.center.x, r.bottom - 26 * u), u, Color(0xFFDDE8DF), Color.Transparent, 14f) } }

/** A field whose corner is pulled over a page of dots. It only says how long its sides are. */
@Composable
internal fun BoxWithConstraintsScope.Pull(l: Int, w: Int, wide: Int, high: Int, on: Boolean, says: String, field: Color = STRAW, line: Color = Hue.edge, dots: Color = Color(0xFF7E978E), ink: Color = Hue.edge, unit: String = "", rods: Boolean = false, over: DrawScope.(V, Float, GeoSetter) -> Unit = { _, _, _ -> }, onPull: (Int, Int) -> Unit) { val d = LocalDensity.current.density; val pw = constraints.maxWidth.toFloat(); val ph = constraints.maxHeight.toFloat(); val v = remember(pw, ph, wide, high) { V.fit(V.box(wide, high), Rect(48 * d, 14 * d, pw - 24 * d, ph - 36 * d), most = 40 * d) }; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val held = remember { booleanArrayOf(false) }; val grab = remember { arrayOf(P.O) }; val shape = remember { Path() }
    Canvas(Modifier.fillMaxSize().testTag("pull").semantics { contentDescription = "$says $l by $w." }.fingerFor(on, onDown = { p -> held[0] = on && (v.at(l.toDouble(), w.toDouble()) - p).getDistance() < 70 * d; grab[0] = P(l, w) - v.back(p); true }, onMove = { p, _ -> if (held[0]) { val q = v.back(p) + grab[0]; val a = q.x.roundToInt().coerceIn(1, wide); val b = q.y.roundToInt().coerceIn(1, high); if (a != l || b != w) { sounds.note(280.0 + 12 * (a + b), 50, 0.12f); buzz(); onPull(a, b) } } },
        onUp = { p, tapped -> if (on && tapped) { val q = v.back(p); val a = q.x.roundToInt(); val b = q.y.roundToInt(); if (a in 1..wide && b in 1..high && (a != l || b != w)) { sounds.pop(); onPull(a, b) } }; held[0] = false })) { val u = d
        for (i in 0..wide) for (j in 0..high) drawCircle(dots, if (i == 0 || j == 0) 1.9f * u else 1.5f * u, v.at(i.toDouble(), j.toDouble())); shape.trace(V.box(l, w).map { v.at(it) }); drawPath(shape, field.copy(alpha = 0.92f)); over(v, u, set); if (rods) loopRods(V.box(l, w), 2 * (l + w), v, (v.u * 0.26f).coerceIn(4 * u, 8 * u)) else drawPath(shape, line, style = Stroke(5 * u))
        for (i in 0..l) for (j in listOf(0, w)) drawCircle(dots.copy(alpha = 0.9f), 1.5f * u, v.at(i.toDouble(), j.toDouble()))
        val c = v.at(l.toDouble(), w.toDouble()); if (on) grip(c, Offset(0.707f, -0.707f), u, Ella.purple)
        label(set, "$l$unit", v.at(l / 2.0, 0.0) + Offset(0f, 19 * u), u, ink); label(set, "$w$unit", v.at(0.0, w / 2.0) - Offset(25 * u, 0f), u, ink) } }
/** The same pulls, by tapping. */
@Composable internal fun Nudge4(l: Int, w: Int, wide: Int, high: Int, onPull: (Int, Int) -> Unit) { val big = LocalDensity.current.fontScale > 1.15f
    val along: @Composable () -> Unit = { Pick("− long", enabled = l > 1, says = "Shorter") { if (l > 1) onPull(l - 1, w) }; Pick("+ long", enabled = l < wide, says = "Longer") { if (l < wide) onPull(l + 1, w) } }; val up: @Composable () -> Unit = { Pick("− high", enabled = w > 1, says = "Lower") { if (w > 1) onPull(l, w - 1) }; Pick("+ high", enabled = w < high, says = "Higher") { if (w < high) onPull(l, w + 1) } }
    if (big) { Reach(along); Reach(up) } else Reach { along(); up() } }

/** One question, answered once; then the scene shows why. [quiet]: no nudges. */
@Composable
internal fun AskView(stage: Stage, q: Q, quiet: Boolean = false, onDone: (right: Boolean) -> Unit) {
    var given by remember { mutableStateOf<String?>(null) }; var typed by remember { mutableStateOf("") }; var open by remember { mutableIntStateOf(0) }; var look by remember { mutableStateOf<Look?>(null) }; val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }; val run by rememberRun(given, stage.still, 1900); val nudges = remember { if (quiet) emptyList() else Make.nudges(q, stage.depth) }
    var l by remember { mutableIntStateOf(4) }; var w by remember { mutableIntStateOf(3) }; var pulled by remember { mutableStateOf(false) }; val path = remember { Path() }; val drawn = when (q) { is HoldsMore -> q.drawn; is Missing -> q.drawn; is Joined -> q.drawn; else -> true }
    fun answer(a: String) { if (given != null) return; given = a; if (a == q.answer) sounds.good() else sounds.thud(); stage.answered(q, a, hints = open, guess = if (q.choices.isEmpty()) 0.0 else 1.0 / q.choices.size, look = if (drawn) look else null, stage = q.stage, turned = if (drawn && q !is Both) 0.0 else null) }
    val nudge: (@Composable () -> Unit)? = if (nudges.isEmpty() || given != null) null else { { Pick("Hint", enabled = open < nudges.size) { open++ } } }
    val say = given?.let { q.told(it) } ?: q.say(stage.depth)
    Ground(say, STONE, under = if (given == null && open > 0) nudges[open - 1] else "", lines = if (say.length > 78) 3 else 2, pad = { val g = given
        if (g != null) { for (s in q.sum.split("     ")) Sum(s); Go("Go on") { onDone(g == q.answer) } }
        else if (q is Both) { Nudge4(l, w, 14, 11) { a, b -> l = a; w = b; pulled = true }; Reach { Go("Done", pulled) { answer(pair(l, w)) }; nudge?.invoke() } }
        else if (q.typed) Keys(typed, { typed = it }, more = nudge) { answer(it) }
        else Reach { for ((id, t) in q.choices) Pick(t) { answer(id) }; nudge?.invoke() } }) {
        if (q is Both) Pull(if (given != null) q.l else l, if (given != null) q.w else w, 14, 11, given == null, "A field on a page of dots:", unit = " m", over = { v, u, set -> if (given != null) fill(set, v, q.l, 2 * q.w, run, u, path) }) { a, b -> l = a; w = b; pulled = true }
        else if (!drawn && given == null) Slate("A slate to sketch on.")
        else Shown(stage, q, given, run, { look = it }) { answer(it) } } }
