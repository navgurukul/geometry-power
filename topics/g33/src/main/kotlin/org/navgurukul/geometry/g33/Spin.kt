package org.navgurukul.geometry.g33

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Scene3
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** What an outline sweeps round the stick, ready to draw: hollows and all, for its pieces are painted from the back to the front. */
internal class Lathe(ps: List<P>) { val ps = if (signedArea(ps) < 0) ps.reversed() else ps; private val m = ps.size
    private val real = this.ps.indices.map { i -> val a = this.ps[i]; val b = this.ps[(i + 1) % m]; a.x > 1e-9 || b.x > 1e-9 }
    private val n2 = this.ps.indices.map { i -> val d = this.ps[(i + 1) % m] - this.ps[i]; val l = d.len.coerceAtLeast(1e-9); P(d.y / l, -d.x / l) }
    /** Whether the outline really turns at a corner: only there a rim is drawn. */
    private val turns = this.ps.indices.map { i -> val a = n2[(i + m - 1) % m]; val b = n2[i]; a.x * b.x + a.y * b.y < 0.93 }
    private val x = FloatArray(m * N); private val y = FloatArray(m * N); private val front = BooleanArray(m * N); private val near = DoubleArray(m * N); private val order = (0 until m * N).filter { real[it / N] }.toTypedArray(); private val path = Path(); private val fill = Paint().apply { isAntiAlias = false }
    private val cs = DoubleArray(N) { cos(it * 2 * PI / N) }; private val sn = DoubleArray(N) { sin(it * 2 * PI / N) }; private val cm = DoubleArray(N) { cos((it + 0.5) * 2 * PI / N) }; private val sm = DoubleArray(N) { sin((it + 0.5) * 2 * PI / N) }
    fun draw(d: DrawScope, v: Scene3, c: Color, ink: Color, see: Float, w: Float) = with(d) { val px = 1.dp.toPx()
        for (i in 0 until m) for (j in 0 until N) { val o = v.at(V3(ps[i].x * cs[j], ps[i].x * sn[j], ps[i].y)); x[i * N + j] = o.x; y[i * N + j] = o.y }
        for (i in 0 until m) for (j in 0 until N) { val k = i * N + j; val n = V3(n2[i].x * cm[j], n2[i].x * sm[j], n2[i].y); front[k] = (n dot v.toward) > 1e-6; val a = ps[i]; val b = ps[(i + 1) % m]; val r = (a.x + b.x) / 2; near[k] = v.near(V3(r * cm[j], r * sm[j], (a.y + b.y) / 2)) }
        order.sortWith { p, q -> near[p].compareTo(near[q]) }
        for (k in order) { if (!front[k]) continue; val i = k / N; val j = k % N; val i1 = (i + 1) % m; val j1 = (j + 1) % N; val a = i * N + j; val b = i1 * N + j; val e = i1 * N + j1; val f = i * N + j1
            path.rewind(); path.moveTo(x[a], y[a]); path.lineTo(x[b], y[b]); path.lineTo(x[e], y[e]); path.lineTo(x[f], y[f]); path.close(); val n = V3(n2[i].x * cm[j], n2[i].x * sm[j], n2[i].y); fill.color = shaded(c, lit(v, n)).let { it.copy(alpha = it.alpha * see) }; drawContext.canvas.drawPath(path, fill)
            fun line(p: Int, q: Int) = drawLine(ink, Offset(x[p], y[p]), Offset(x[q], y[q]), w * px, StrokeCap.Round)
            // Rims where the outline turns, and the sides where the skin goes out of sight.
            if (ps[i].x > 1e-9 && turns[i]) line(a, f); if (ps[i1].x > 1e-9 && turns[i1]) line(b, e); if (!front[i * N + (j + 1) % N]) line(f, e); if (!front[i * N + (j + N - 1) % N]) line(a, b) } }
    private companion object { const val N = 40 } }

/** A pencil that can be rubbed between the hands, with a paper flag stuck to it. */
@Stable
internal class Pencil(val flag: Flag, private val still: Boolean) { val lathe = Lathe(flag.ps); var at by mutableDoubleStateOf(-18.0); private set
    /** Degrees a second. */ private var speed by mutableDoubleStateOf(0.0)
    /** How far round it has been, up to once. */ var swept by mutableDoubleStateOf(0.0); private set
    var lift by mutableDoubleStateOf(LOW); private set; private var liftTo by mutableDoubleStateOf(LOW)
    val whole get() = swept >= 360; val moving get() = speed != 0.0 || lift != liftTo; val top get() = liftTo > 50
    fun rub(by: Double) { turn(by); speed = if (still) 0.0 else (speed * 0.7 + by * 22).coerceIn(-1500.0, 1500.0) }
    fun twirl() { if (still) { swept = 360.0; return }; speed = 950.0 }
    private fun turn(by: Double) { at += by; swept = min(360.0, swept + abs(by)) }
    fun fromTop(on: Boolean) { liftTo = if (on) 74.0 else LOW; if (still) lift = liftTo }
    fun pass(dt: Float) { if (speed != 0.0) { turn(speed * dt); speed *= exp(-dt * 1.15); if (abs(speed) < 24) speed = 0.0 }; if (lift != liftTo) { val d = liftTo - lift; lift = if (abs(d) < 0.3) liftTo else lift + d * (1 - exp(-dt * 7.0)) } }
    companion object { const val LOW = 15.0 } }

private val PAPER = Color(0xFFFFFBF0); private val SWEPT = Color(0xFF6A5AE0); internal val DESKINK = Color(0xFF35090F)
/** The stick: a yellow pencil standing on its point's far end. */
private fun DrawScope.stick(v: Scene3, tall: Double, px: Float, path: Path, half: Int = 0) { val a = v.at(V3(0.0, 0.0, -0.9)); val b = v.at(V3(0.0, 0.0, tall + 1.5)); val w = 6 * px; val body = b.y + (a.y - b.y) * 0.13f; val seen = (a.y - b.y) > 24 * px
    if (seen) { drawRect(Color(0xFFFFC72E), Offset(a.x - w, body), Size(w * 0.7f, a.y - body)); drawRect(Color(0xFFFFDD75), Offset(a.x - w * 0.3f, body), Size(w * 0.6f, a.y - body)); drawRect(Color(0xFFDE9A12), Offset(a.x + w * 0.3f, body), Size(w * 0.7f, a.y - body)); path.rewind(); path.moveTo(a.x - w, body); path.lineTo(a.x, b.y); path.lineTo(a.x + w, body); path.close(); drawPath(path, Color(0xFFF2D2A2)); path.rewind(); path.moveTo(a.x - w * 0.33f, b.y + (body - b.y) * 0.33f); path.lineTo(a.x, b.y); path.lineTo(a.x + w * 0.33f, b.y + (body - b.y) * 0.33f); path.close(); drawPath(path, DESKINK); drawOval(Color(0xFFE06A7C), Offset(a.x - w, a.y - w * 0.4f), Size(2 * w, w * 0.8f)) }
    else { drawCircle(Color(0xFFFFC72E), w * 1.05f, b); drawCircle(Color(0xFFF2D2A2), w * 0.7f, b); drawCircle(DESKINK, w * 0.28f, b) } }
/** The flag at one moment. */
private fun DrawScope.paperFlag(v: Scene3, f: Flag, deg: Double, path: Path, px: Float, a: Float, lines: Boolean) { val c = cos(deg * PI / 180); val s = sin(deg * PI / 180); fun at(p: P) = v.at(V3(p.x * c, p.x * s, p.y))
    path.shape(f.ps.map(::at)); drawPath(path, (if (lines) PAPER else SWEPT).copy(alpha = a)); if (!lines) return
    val x0 = f.gap; val x1 = f.across / 2; var x = Math.ceil(x0 + 0.01); while (x < x1 - 0.01) { val ys = f.ps.indices.mapNotNull { i -> val p = f.ps[i]; val q = f.ps[(i + 1) % f.ps.size]; if ((p.x - x) * (q.x - x) >= 0) null else p.y + (q.y - p.y) * (x - p.x) / (q.x - p.x) }.sorted(); if (ys.size >= 2) drawLine(Color(0x553D7FD6), at(P(x, ys.first())), at(P(x, ys.last())), px); x += 1.0 }
    drawPath(path, DESKINK.copy(alpha = a), style = Stroke(2.6f * px, join = StrokeJoin.Round))
    // Two threads hold a flag that does not touch the pencil.
    if (f.gap > 0) for (y in listOf(0.2, 0.8)) drawLine(DESKINK.copy(alpha = 0.7f * a), at(P(0.0, f.tall * y)), at(P(f.gap, f.tall * y)), 1.6f * px) }

/** The pencil, its flag and all it has swept. */
internal fun DrawScope.spinning(p: Pencil, v: Scene3, path: Path, px: Float, set: GeoSetter, sizes: Boolean = true, solidInk: Color = DESKINK) { val f = p.flag; val back = sin(p.at * PI / 180) > 0
    // A round spot of shade under it.
    val g = v.at(V3(0.0, 0.0, -0.9)); val r = v.plot.px(max(f.across / 2, 1.0)); val k = sin(p.lift * PI / 180).toFloat(); drawOval(Color(0x2235090F), Offset(g.x - r, g.y - r * k), Size(2 * r, 2 * r * k + 2 * px))
    if (p.whole) { val inside = if (f.gap > 0) 0.62f else 0.70f; if (back || p.top) stick(v, f.tall, px, path); p.lathe.draw(this, v, SWEPT, solidInk, inside, 2.4f); if (!p.top && f.gap <= 0) stick(v, f.tall, px, path) else if (f.gap > 0) stick(v, f.tall, px, path) }
    else { if (p.swept > 0) { val from = p.at - p.swept; var d = 0.0; while (d < p.swept) { if (sin((p.at - d) * PI / 180) > 0) paperFlag(v, f, p.at - d, path, px, 0.10f, false); d += 9 }; if (from == p.at) return }
        if (back) paperFlag(v, f, p.at, path, px, 1f, true); stick(v, f.tall, px, path); if (!back) paperFlag(v, f, p.at, path, px, 1f, true)
        var d = 0.0; while (d < p.swept) { if (sin((p.at - d) * PI / 180) <= 0) paperFlag(v, f, p.at - d, path, px, 0.10f, false); d += 9 } }
    if (p.whole) paperFlag(v, f, p.at, path, px, 0.55f, true)
    if (sizes && p.swept == 0.0) { val c = cos(p.at * PI / 180); val s = sin(p.at * PI / 180); val y = -0.05; val a = v.at(V3(f.gap * c, f.gap * s, y)); val b = v.at(V3(f.across / 2 * c, f.across / 2 * s, y)); val st = display(18.sp, DESKINK); val o = Offset(0f, 17 * px); drawLine(DESKINK, a + o * 0.45f, b + o * 0.45f, 2 * px, StrokeCap.Round); geo(set, "${num(f.wide)} cm", (a + b) / 2f + o * 1.35f, st); if (f.gap > 0) { val z = v.at(V3(0.0, 0.0, y)); drawLine(DESKINK, z + o * 0.45f, a + o * 0.45f, 2 * px, StrokeCap.Round, dash(px)); geo(set, num(f.gap), (z + a) / 2f + o * 1.35f, st) }
        val u = v.at(V3(f.across / 2 * c, f.across / 2 * s, f.ps.filter { it.x > f.across / 2 - 1e-9 }.maxOf { it.y } / 2)); if (f.ps.size != 3) { val say = "${num(f.tall)} cm"; val w = set.set(say, st).w; val room = size.width - u.x - 9 * px // big letters shrink before they leave the screen
            val k = (room / w).coerceIn(0.6f, 1f); geo(set, say, Offset(u.x + 5 * px + w * k / 2, u.y), if (k < 1f) display((18 * k).sp, DESKINK) else st) } else geo(set, "${num(f.tall)} cm", v.at(V3(0.0, 0.0, f.tall / 2)) - Offset(30 * px, 0f), st) } }

/** Where the pencil stands and the tape lies. */
internal class DeskLay(val s: Size, val px: Float, f: Flag, tape: Boolean) { val low = if (tape) 74 * px else 4 * px; val k = min(s.width * 0.86f / max(7.2, f.across + 1.4).toFloat(), (s.height - low - 12 * px) / (f.tall + 3.0).toFloat()).coerceAtMost(46 * px); val c = Offset(s.width / 2, (s.height - low) * 0.51f); val tapeY = s.height - 46 * px; val x0 = 24 * px + 22 * px
    fun view(p: Pencil) = sight(0.0, p.lift, V3(0.0, 0.0, p.flag.tall / 2 + 0.2), c, k) }

/** The desk: rub the pencil anywhere, and pull the tape below. [tape] null: no tape. [checked] lays the tape across what was swept. */
@Composable
internal fun BoxWithConstraintsScope.PencilDesk(p: Pencil, tape: Int? = null, onTape: ((Int) -> Unit)? = null, rubs: Boolean = true, most: Int = 14, sizes: Boolean = true, light: Light = Light.DESK, over: DrawScope.(DeskLay, Scene3) -> Unit = { _, _ -> }) { val px = dp(1.dp); val s = constraints.box(); val l = remember(p, s, px, tape != null) { DeskLay(s, px, p.flag, tape != null) }; val path = remember { Path() }; val set = rememberGeo(); val awake = rememberAwake(); val buzz = rememberBuzz(); val go by remember(p) { derivedStateOf { p.moving } }
    rememberFrames(on = go) { p.pass(it) }; val unit = min(l.k, (s.width - l.x0 - 40 * px) / most); var pulls by remember { mutableStateOf(false) }
    fun pull(at: Offset) { val n = Math.round((at.x - l.x0) / unit).coerceIn(0, most); if (n != tape) { onTape?.invoke(n); buzz() } }
    Canvas(Modifier.fillMaxSize().testTag("pencil").wakes(awake).semantics { contentDescription = if (p.whole) "The spinning flag has swept a solid." else "A paper flag, ${num(p.flag.wide)} centimetres wide and ${num(p.flag.tall)} tall, ${if (p.flag.gap > 0) "held ${num(p.flag.gap)} centimetres off a pencil" else "stuck to a pencil"}." }
        .fingerFor(rubs, onDown = { at -> pulls = onTape != null && at.y > l.tapeY - 30 * px; if (pulls) pull(at); pulls || rubs }, onMove = { at, by -> if (pulls) pull(at) else p.rub(by.x / px * 1.6) })) {
        val v = l.view(p); spinning(p, v, path, px, set, sizes)
        if (tape != null) measure(set, Offset(l.x0, l.tapeY), tape, unit, px, onTape != null, light); over(l, v) }
    if (tape != null && onTape != null) { androidx.compose.foundation.layout.Box(Modifier.testTag("tape").semantics { contentDescription = "The tape is pulled out to $tape centimetres."; progressBarRangeInfo = ProgressBarRangeInfo(tape.toFloat(), 0f..most.toFloat()); setProgress { onTape(Math.round(it)); true } })
        Arrow(Offset(20 * px, l.tapeY), true, light, "One centimetre less") { onTape(max(0, tape - 1)) }; Arrow(Offset(s.width - 20 * px, l.tapeY), false, light, "One centimetre more") { onTape(min(most, tape + 1)) } } }
/** A tape measure pulled out to [n] centimetres. */
internal fun DrawScope.measure(set: GeoSetter, o: Offset, n: Int, k: Float, px: Float, grip: Boolean, light: Light) { val h = 13 * px; val e = o + Offset(n * k, 0f); drawRoundRect(Color(0x2235090F), o - Offset(0f, h - 4 * px), Size(n * k, 2 * h), CornerRadius(3 * px)); drawRoundRect(Color(0xFFFFE25A), o - Offset(0f, h), Size(n * k, 2 * h), CornerRadius(3 * px)); for (i in 0..n) drawLine(DESKINK, o + Offset(i * k, -h), o + Offset(i * k, if (i % 5 == 0) h * 0.25f else -h * 0.2f), 1.8f * px)
    if (grip) { drawRoundRect(Color(0xFF7C8794), e - Offset(4 * px, 20 * px), Size(12 * px, 40 * px), CornerRadius(5 * px)); drawLine(Color.White, e + Offset(2 * px, -9 * px), e + Offset(2 * px, 9 * px), 2 * px, StrokeCap.Round) }
    geo(set, "$n cm", (if (n * k > 60 * px) o + Offset(n * k / 2, 4 * px) else e + Offset(40 * px, 0f)), display(17.sp, DESKINK)) }
