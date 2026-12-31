package org.navgurukul.geometry.g36

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.reads
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

// The signature. A brass plate lies under paper. Every spot on it is the third corner of one triangle, and every triangle has its spot.
// Wax shows gold where a claim is right about that triangle, and dark cross-hatching where it is wrong.

private const val CATCH = 0.0108 // thin lines catch the tip within 3 dp

@Stable internal class SheetState(val turn: Double, val seed: Int) {
    var tip by mutableStateOf<P?>(null); var tick by mutableIntStateOf(0); private set
    var fit by mutableStateOf(false); private set
    var broken by mutableStateOf<P?>(null); private set
    /** How much of the part a claim speaks about has been rubbed, and of the part it does not. */
    var inside by mutableFloatStateOf(0f); private set
    var outside by mutableFloatStateOf(0f); private set
    /** At how many places, well apart, the wax has tried a triangle that the claim speaks about. */
    var tried by mutableIntStateOf(0); private set
    private val places = ArrayList<P>()
    val pins = ArrayList<P>(); var perBase = 280f
    private var image: ImageBitmap? = null; private var canvas: Canvas? = null; private var n = 0; private var plot: Plot? = null; private var dp = 2f
    private var rubbed = BooleanArray(0); private var print = ByteArray(0); private var many = IntArray(2); private var done = IntArray(2); private var claim: Claim? = null
    private var threads: List<Lens.Thread> = emptyList(); private var knots: List<Pair<P, Case>> = emptyList(); private var shown = BooleanArray(0); private val dark = Path(); private val bright = Path(); private val pale = Path()
    private val pen = Paint().apply { isAntiAlias = true }
    fun world(p: P) = spin(p, P.O, turn)
    fun back(p: P) = spin(p, P.O, -turn)
    /** The sheet's outline as it lies. */
    val edge: List<P> = Lens.hill(null).map { spin(it, P.O, turn) }

    fun ready(p: Plot, w: Int, h: Int, density: Float) { if (image != null && image!!.width == w && image!!.height == h) return; plot = p; dp = density; perBase = p.scale / density; image = ImageBitmap(w, h).also { canvas = Canvas(it) }; val was = n; n = ceil(perBase / 3.0).toInt(); if (was != n) rubbed = BooleanArray(n * n); claim?.let { val c = it; val was = tried; val seen = places.toList(); val bad = broken; val ok = fit; claim = null; show(c); places += seen; tried = was; if (broken == null) broken = bad; fit = fit || ok } }
    /** Prints another claim: what was rubbed stays rubbed, and shows how those same triangles fare now. */
    fun show(c: Claim) { if (claim == c) return; claim = c; if (n == 0) return; print = ByteArray(n * n); many = IntArray(2); done = IntArray(2)
        val by = List(6) { k -> c.of(Sort(Sides.DIFF, Widest.entries[k / 2], k % 2 == 1)).ordinal.toByte() }
        for (j in 0 until n) for (i in 0 until n) { val u = (i + 0.5) / n; val v = (j + 0.5) / n; val a = u * u + v * v; val b = (1 - u) * (1 - u) + v * v; print[j * n + i] = if (a > 1 || b > 1) -1 else { val over = 1 - a - b; val k = (if (over > 0) 4 else 0) + (if (minOf(a, b) < 0.25) 1 else 0); by[k] }.also { if (it >= 0) many[if (it == OUT) 1 else 0]++ } }
        threads = Lens.threads(c); knots = Lens.knots(c); shown = BooleanArray(threads.size + knots.size); dark.reset(); bright.reset(); pale.reset(); fit = false; broken = null; places.clear(); tried = 0; wipe()
        for (k in rubbed.indices) if (rubbed[k]) paint(k)
        for (i in threads.indices) if (rubbedAt((threads[i].a + threads[i].b) / 2.0)) thread(i); for (i in knots.indices) if (rubbedAt(knots[i].first)) knot(i); count(); tick++ }
    /** Clean paper. */
    fun fresh() { rubbed = BooleanArray(rubbed.size); tip = null; val c = claim; claim = null; if (c != null) show(c) }
    private fun rubbedAt(p: P): Boolean { val i = (p.x * n).toInt().coerceIn(0, n - 1); val j = (p.y * n - 0.3).toInt().coerceIn(0, n - 1); return rubbed[j * n + i] }
    private fun wipe() { val w = image ?: return; canvas?.nativeClear(w) }
    private fun count() { inside = done[0] / maxOf(1, many[0]).toFloat(); outside = done[1] / maxOf(1, many[1]).toFloat() }
    private fun paint(k: Int) { val c = canvas ?: return; val what = print[k]; if (what < 0) return; val u = (k % n + 0.5) / n; val v = (k / n + 0.5) / n; val o = plot!!.at(world(P(u, v))); val s = 3f * dp; val h = ((k * 7919 + seed) % 97) / 97f; val g = ((k * 104729 + seed) % 89) / 89f; val at = o + Offset((h - 0.5f) * s * 0.35f, (g - 0.5f) * s * 0.35f)
        done[if (what == OUT) 1 else 0]++
        when (what) { FITS -> { fit = true; pen.color = if (h < 0.4f) Color(0xFFE8B53A) else if (h < 0.8f) Color(0xFFD99A17) else Color(0xFFF4CE6B); pen.alpha = 0.62f + 0.34f * g; c.drawCircle(at, s * (0.62f + 0.14f * h), pen) }
            BREAKS -> { pen.color = WAX; pen.alpha = 0.20f + 0.16f * g; c.drawCircle(at, s * 0.72f, pen); pen.alpha = 0.92f; pen.strokeWidth = s * 0.22f; val r = s * 0.5f; c.drawLine(o + Offset(-r, -r), o + Offset(r, r), pen); c.drawLine(o + Offset(-r, r), o + Offset(r, -r), pen) }
            else -> if (k % n % 2 == 0 && k / n % 2 == 0) { pen.color = Color(0xFF8C7A70); pen.alpha = 0.75f; c.drawCircle(o, s * 0.26f, pen) } } }
    private fun thread(i: Int) { if (shown[i]) return; shown[i] = true; val t = threads[i]; val a = plot!!.at(world(t.a)); val b = plot!!.at(world(t.b)); val p = if (t.case == Case.BREAKS) dark else if (t.case == Case.FITS) bright else pale; p.moveTo(a.x, a.y); p.lineTo(b.x, b.y); if (t.case == Case.FITS) fit = true }
    private fun knot(i: Int) { val j = threads.size + i; if (shown[j]) return; shown[j] = true; val (p, c) = knots[i]; val o = plot!!.at(world(p)); (if (c == Case.BREAKS) dark else if (c == Case.FITS) bright else pale).addOval(Rect(o, 1.4f * dp)); if (c == Case.FITS) fit = true }
    /** Rubs from where the wax is to [to]. Gives the case of the triangle it ends on. */
    fun rub(to: P): Case { val from = tip ?: to; val far = from far to; val steps = ceil(far * perBase / 7).toInt().coerceIn(1, 60); for (s in 1..steps) dab(mix(from, to, s / steps.toDouble())); tip = to; return look(to) }
    /** Puts the wax down somewhere else, without a mark on the way. */
    fun put(to: P): Case { dab(to); tip = to; return look(to) }
    private fun look(to: P): Case { val c = claim!!.of(Lens.sort(to)); if (c != Case.OUT && places.none { it far to < 0.12 }) { places += to; tried++ }; if (c == Case.BREAKS && broken == null) broken = to; count(); tick++; return c }
    private fun dab(p: P) { if (n == 0) return; val r = 13.0 / perBase; val k = (r * n + 2).toInt(); val ci = (p.x * n).toInt(); val cj = (p.y * n).toInt()
        for (j in (cj - k).coerceAtLeast(0)..(cj + k).coerceAtMost(n - 1)) for (i in (ci - k).coerceAtLeast(0)..(ci + k).coerceAtMost(n - 1)) { val at = j * n + i; if (rubbed[at] || print[at] < 0) continue; val d = kotlin.math.hypot((i + 0.5) / n - p.x, (j + 0.5) / n - p.y); if (d < r * (0.86 + ((at * 31) % 17) / 60.0)) { rubbed[at] = true; paint(at) } }
        for (i in threads.indices) if (!shown[i] && (threads[i].a far p) < r) { thread(i); if (threads[i].case == Case.BREAKS && broken == null) broken = threads[i].a }
        for (i in knots.indices) if (!shown[threads.size + i] && (knots[i].first far p) < r) knot(i) }
    /** Rubs everywhere [where] says, at once: for a sheet that was rubbed in an earlier step. */
    fun fill(where: (P) -> Boolean) { for (k in rubbed.indices) if (!rubbed[k] && print[k] >= 0 && where(P((k % n + 0.5) / n, (k / n + 0.5) / n))) { rubbed[k] = true; paint(k) }; for (i in threads.indices) if (where((threads[i].a + threads[i].b) / 2.0)) thread(i); for (i in knots.indices) if (where(knots[i].first)) knot(i); count(); tick++ }
    fun draw(d: DrawScope) = with(d) { tick; image?.let { drawImage(it) }; val w = 2.dp.toPx(); drawPath(bright, Color(0xFFD99A17), style = Stroke(w * 1.3f)); drawPath(pale, Color(0xFF8C7A70), style = Stroke(w * 0.6f)); drawPath(dark, WAX, style = Stroke(w, cap = StrokeCap.Round)) }
    private companion object { val FITS = Case.FITS.ordinal.toByte(); val BREAKS = Case.BREAKS.ordinal.toByte(); val OUT = Case.OUT.ordinal.toByte() } }
private val rubber = Paint().apply { blendMode = androidx.compose.ui.graphics.BlendMode.Clear }
private fun Canvas.nativeClear(i: ImageBitmap) = drawRect(0f, 0f, i.width.toFloat(), i.height.toFloat(), rubber)

/** How this learner's sheet lies on the desk. */
internal fun sheetFor(stage: Stage): SheetState { val f = stage.pose().posing(listOf(Lens.A, Lens.B, P(0.42, 0.62)), stage.rng); val d = f(Lens.B) - f(Lens.A); return SheetState(d.dir, stage.rng.nextInt(1000)) }

private fun big(n: Int) = "%,d".format(java.util.Locale.US, n)
private val TAPE = Color(0xFFF7D21E)
/**
 * The sheet and the wax. A finger drags the stick, whose tip stands above it; a tap puts it down. [tape] from 0 to 1 runs a tape round what the 'if' lets in, [dust] from 0 to 1 throws [thrown] on it.
 * [emboss] from 0 to 1 brings up the outline of the plate. [ghost] draws something else on the paper: then no wax is out.
 */
@Composable internal fun BoxScope.SheetView(s: SheetState, claim: Claim?, modifier: Modifier, step: Any? = Unit, rub: Boolean = true, tape: Float = 0f, taped: Prop? = null, dust: Float = 0f, thrown: List<P> = emptyList(), emboss: Float = 1f, beat: Boolean = false, onRub: (Case) -> Unit = {}, over: DrawScope.(Plot) -> Unit = {}) = BoxWithConstraints(modifier.align(Alignment.Center)) {
    val d = LocalDensity.current; val w = constraints.maxWidth; val h = constraints.maxHeight; val plot = remember(w, h, s) { Plot.fit(Span.of(s.edge), Size(w.toFloat(), h.toFloat()), with(d) { 21.dp.toPx() }) }
    remember(plot, claim) { s.ready(plot, w, h, d.density); if (claim != null) s.show(claim); 0 }
    val heard = latest(onRub); val buzz = rememberBuzz(); var was by remember { mutableStateOf<Case?>(null) }; val awake = rememberAwake(); val t = rememberFrames(beat, awake)
    fun touch(at: Offset, tapped: Boolean) { val raw = s.back(plot.back(if (tapped) at else at - Offset(with(d) { 6.dp.toPx() }, with(d) { 36.dp.toPx() }))); if (!Lens.holds(raw, 34.0 / s.perBase)) return; val p = Lens.snap(Lens.keep(raw), CATCH); val c = if (tapped || s.tip == null || (s.tip!! far p) * s.perBase > 90) s.put(p) else s.rub(p); if (c != was) buzz(); was = c; heard.f(c) }
    val edge = remember(plot) { Path().apply { s.edge.forEachIndexed { i, p -> val o = plot.at(p); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() } }
    val band = remember(plot, taped) { Lens.hill(taped).map { plot.at(s.world(it)) } }; val whole = remember(band) { Path().apply { band.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() } }; val marks = remember(d) { PathEffect.dashPathEffect(floatArrayOf(1.5f * d.density, 6.5f * d.density)) }
    val dustAt = remember(plot, thrown) { thrown.map { plot.at(s.world(it)) }.chunked(40) }
    Canvas(Modifier.fillMaxSize().testTag("sheet").semantics { contentDescription = s.tip.let { p -> if (p == null || claim == null) "A sheet of paper. Every spot on it is one triangle" else "The wax is on a triangle: ${Lens.sort(p).words}" + when (claim.of(Lens.sort(p))) { Case.FITS -> ". Gold: the claim fits it"; Case.BREAKS -> ". Dark: it breaks the claim"; Case.OUT -> ". The claim never spoke about it" } } }
        .wakes(awake).fingerFor(step, { rub }, { at, _ -> if (rub) touch(at, false) }, { at, tapped -> if (rub && tapped) touch(at, true) })) {
        paper(); val p = Plot(plot.rect, plot.bounds)
        if (emboss > 0f) { drawPath(edge, Color(0x14A06A2A).copy(alpha = 0.10f * emboss)); drawPath(edge, Color.White.copy(alpha = 0.9f * emboss), style = Stroke(5.dp.toPx(), join = StrokeJoin.Round)); drawPath(edge, Color(0xFFB99B7B).copy(alpha = 0.75f * emboss), style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round)) }
        if (dust > 0f) { val all = dustAt.size; for (i in 0 until (all * dust).toInt()) drawPoints(dustAt[i], PointMode.Points, Color(0xFFD08F10), 3.4.dp.toPx(), StrokeCap.Round) }
        s.draw(this)
        if (tape > 0f) { if (tape >= 1f) { drawPath(whole, Color(0x55000000), style = Stroke(9.dp.toPx(), join = StrokeJoin.Round)); drawPath(whole, TAPE, style = Stroke(7.dp.toPx(), join = StrokeJoin.Round)); drawPath(whole, WAX, style = Stroke(3.dp.toPx(), pathEffect = marks)) } else { val k = (band.size * tape).toInt(); for (i in 0 until k) drawLine(TAPE, band[i], band[(i + 1) % band.size], 7.dp.toPx(), StrokeCap.Round); if (k in band.indices) { drawCircle(Color(0xFFB23A1E), 9.dp.toPx(), band[k]); drawCircle(TAPE, 4.dp.toPx(), band[k]) } } }
        for (q in s.pins) pin(p.at(s.world(q)))
        over(p); val tip = s.tip
        if (rub && tip != null) { val ps = listOf(Lens.A, Lens.B, tip).map(s::world); sorted(p, ps, Color(0xFF241A1D), Color(0x2EFFFFFF), 2.75.dp); crayon(p.at(ps[2]), claim?.of(Lens.sort(tip))) }
        else if (rub) crayon(p.at(s.world(P(0.36, 0.30))) + Offset(0f, 5.dp.toPx() * sin(t.value * 3)), null) } }

/** Thick cream paper with a soft shadow, held by two brass corners. */
private fun DrawScope.paper() { val r = CornerRadius(5.dp.toPx()); val m = 5.dp.toPx(); val s = Size(size.width - 2 * m, size.height - 2 * m); drawRoundRect(Color(0x55000000), Offset(m + 2.dp.toPx(), m + 4.dp.toPx()), s, r); drawRoundRect(Color(0xFFFBF1DC), Offset(m, m), s, r); drawRoundRect(Color(0x22A06A2A), Offset(m + 4.dp.toPx(), m + 4.dp.toPx()), Size(s.width - 8.dp.toPx(), s.height - 8.dp.toPx()), r, Stroke(1.dp.toPx())) }
internal fun DrawScope.pin(o: Offset) { val u = density; drawCircle(Color(0x44000000), 5 * u, o + Offset(1.5f * u, 2.5f * u)); drawCircle(Color(0xFFB3202C), 5 * u, o); drawCircle(Color(0xFFFF9A8F), 1.7f * u, o - Offset(1.6f * u, 1.6f * u)) }
/** A stick of wax, its point at [at], leaning back under the finger. The point takes the colour it has just made. */
internal fun DrawScope.crayon(at: Offset, on: Case?) { val u = density; rotate(-14f, at) { drawLine(Color(0x33000000), at + Offset(5 * u, 14 * u), at + Offset(8 * u, 74 * u), 15 * u, StrokeCap.Round)
    cone.rewind(); cone.moveTo(at.x, at.y); cone.lineTo(at.x - 7.5f * u, at.y + 15 * u); cone.lineTo(at.x + 7.5f * u, at.y + 15 * u); cone.close(); drawPath(cone, when (on) { Case.BREAKS -> WAX; Case.OUT -> Color(0xFF8C7A70); else -> Color(0xFFD99A17) })
    drawRoundRect(Color(0xFFE8B53A), at + Offset(-7.5f * u, 14 * u), Size(15 * u, 56 * u), CornerRadius(2 * u)); drawRect(Color(0xFF7A2230), at + Offset(-7.5f * u, 24 * u), Size(15 * u, 34 * u)); drawRect(Color(0x44FFFFFF), at + Offset(-4.5f * u, 15 * u), Size(2.6f * u, 54 * u)); for (y in listOf(27f, 54f)) drawLine(Color(0xFFF7D98B), at + Offset(-7.5f * u, y * u), at + Offset(7.5f * u, y * u), 1.2f * u) } }
private val cone = Path()

/** For those who would rather tap: small steps, and a jump along the row to where the colour changes. */
@Composable internal fun SheetHands(s: SheetState, claim: Claim, onRub: (Case) -> Unit = {}, none: () -> Unit = {}) = Reach { val heard = latest(onRub)
    Nudge("Wax") { by -> val p = s.tip ?: P(0.36, 0.3); val to = Lens.snap(Lens.keep(p + s.back(by) * (6.0 / s.perBase)), CATCH * 0.5).let { q -> if (q far p < 1e-6) Lens.keep(p + s.back(by) * (12.0 / s.perBase)) else q }; heard.f(s.rub(to)) }
    Pick("Next edge") { val p = s.tip ?: P(0.36, 0.3); val to = Lens.nextEdge(claim, p); if (to == null) none() else heard.f(if (abs(to.y - p.y) < 0.02) s.rub(to) else s.put(to)) } }

/** The claim on top, the sheet under it, as big as fits. */
@Composable internal fun Desk(paper: @Composable BoxScope.() -> Unit, sheet: @Composable BoxScope.() -> Unit) = Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.fillMaxWidth().padding(bottom = 8.dp)) { paper() }; Box(Modifier.weight(1f).fillMaxWidth()) { sheet() } }
/** The parrot who makes the claims sits beside the paper they are printed on. */
@Composable internal fun Loud(claim: Claim, crack: Float = 0f, stamp: Verdict? = null, talk: Boolean = true, plain: Boolean = stamp != null) = androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { val awake = rememberAwake(4f); val t = rememberFrames(talk && crack <= 0f && !org.navgurukul.geometry.kit.LocalStill.current, awake)
    Canvas(Modifier.padding(end = 6.dp).size(43.dp, 64.dp)) { parrot(Offset.Zero, if (talk && !awake.asleep) abs(sin(t.value * 9f)) else 0f, part(crack, 0.1f, 0.5f), 0.82f) }; ClaimPaper(claim, Modifier.weight(1f), crack = crack, stamp = stamp, plain = plain) }

// ---- Land a triangle of your own

/** Paper to draw one triangle on: one stroke round, or three taps. */
@Composable internal fun ThreeCorners(modifier: Modifier, tag: String, says: String, step: Any?, enabled: Boolean, ink: Color, onOdd: (Int) -> Unit, onMade: (List<P>) -> Unit, draw: DrawScope.(Plot) -> Unit = {}) = BoxWithConstraints(modifier) { val d = LocalDensity.current; val box = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val plot = remember(box) { Plot(Rect(Offset.Zero, box), Span(P.O, P(box.width / d.density, box.height / d.density))) }
    val now = remember { ArrayList<Offset>() }; val live = remember { Path() }; var tick by remember { mutableIntStateOf(0) }; var taps by remember(step) { mutableStateOf(listOf<P>()) }; val made = latest(onMade); val odd = latest(onOdd)
    Canvas(Modifier.fillMaxSize().testTag(tag).semantics { contentDescription = says }.fingerFor(step, onDown = { if (!enabled) return@fingerFor false; now.clear(); live.reset(); now += it; live.moveTo(it.x, it.y); tick++; true }, onMove = { at, _ -> if ((at - now.last()).getDistance() > 2f) { live.lineTo(at.x, at.y); now += at; tick++ } },
        onUp = { at, tapped -> if (!enabled) return@fingerFor; live.reset(); tick++
            if (tapped) { val p = plot.back(at); val q = taps + p; if (q.size == 3) { taps = emptyList(); if (area(q) > 90 && sortable(q)) made.f(q) else odd.f(0) } else taps = q }
            else { val ps = now.map(plot::back); val seen = reads(listOf(ps)).filterIsInstance<Drawn.Poly>().filter { it.closed }; val best = seen.firstOrNull { it.ps.size == 3 && it.sure > 0.2 }; val other = seen.firstOrNull(); if (best != null && area(best.ps) > 200 && sortable(best.ps)) made.f(best.ps) else odd.f(other?.ps?.size ?: 0) } })) {
        tick; draw(plot); drawPath(live, ink, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)); taps.forEachIndexed { i, p -> val o = plot.at(p); if (i > 0) drawLine(ink, plot.at(taps[i - 1]), o, 4.dp.toPx(), StrokeCap.Round); drawCircle(ink, 7.dp.toPx(), o); drawCircle(CREAM, 3.dp.toPx(), o) } } }
/** Not so thin that no eye could tell it from a line. */
private fun sortable(ps: List<P>) = simple(ps) && laid(ps).y > 0.03

/** The one move that lays a drawn triangle on the sheet, part of the way ([t] from 0 to 1). */
internal fun landing(ps: List<P>, a: P, b: P, t: Double): List<P> { val i = (0..2).maxBy { ps[it] far ps[(it + 1) % 3] }; var u = ps[i]; var v = ps[(i + 1) % 3]; val c = ps[(i + 2) % 3]; if (((v - u) cross (c - u)) < 0) { val x = u; u = v; v = x }
    val from = v - u; val to = b - a; var by = to.dir - from.dir; if (by > 180) by -= 360; if (by < -180) by += 360; val k = exp(ln(to.len / from.len) * t); val m = mix((u + v) / 2.0, (a + b) / 2.0, t); val o = (u + v) / 2.0; return listOf(u, v, c).map { m + spin(it - o, P.O, by * t) * k } }

@Composable internal fun LandAct(stage: Stage, s: SheetState, need: Int, next: () -> Unit) { var got by remember { mutableIntStateOf(0) }; var drawn by remember { mutableStateOf<List<P>?>(null) }; var odd by remember { mutableIntStateOf(-1) }; val k by rememberRun(drawn, stage.still, 1500); val sound = LocalSounds.current; val flat = remember(drawn) { drawn?.let { tidied(it, 0.05, 3.0) } }
    LaunchedEffect(k >= 1f, drawn) { if (k >= 1f && drawn != null) { val p = Lens.snap(Lens.keep(laid(flat!!)), 0.002); s.pins += p; got++; sound.thud() } }; val landed = k >= 1f && drawn != null
    val ask = when { got == 0 -> when (stage.depth) { 1 -> "Draw 'any' triangle: this sheet has a place for it."; 2 -> "Draw a triangle that 'nobody else' would think of."; 3 -> "Can you draw a triangle that has 'no place' on this sheet?"; else -> "Draw the 'strangest' triangle you can: will this sheet hold it?" }; else -> "Now another, 'very' different." }
    Place(Rooms.desk, if (drawn != null && !landed) "It turns, and changes size until its 'longest side' fills the line." else if (landed) (if (got >= need && need > 1) "Another triangle, another 'place': each one has its own." else "The pin marks its third corner: that spot 'is' your triangle.") else ask,
        if (drawn != null) "" else if (odd == 0) "That did not close: go once round, or tap three corners." else if (odd > 0) "That one has $odd corners: go round just three." else "One stroke round, or three taps.", high = 134,
        pad = { if (landed) Go(if (got < need) "Another" else "Pick up the wax") { if (got < need) { drawn = null; odd = -1 } else next() } else Pick("Throw one for me", enabled = drawn == null) { var c: P; do c = P(stage.rng.nextDouble(), stage.rng.nextDouble(0.1, 0.87)) while (!Lens.holds(c)); val a = stage.rng.nextDouble(360.0); drawn = Lens.tri(c).map { P(150, 160) + spin(it - P(0.5, 0.3), P.O, a) * 105.0 } } }) {
        Box(Modifier.fillMaxSize().padding(horizontal = 12.dp)) { SheetView(s, null, Modifier.fillMaxSize(), rub = false, emboss = if (drawn == null && got == 0) 0f else if (got == 0) part(k, 0.55f, 1f) else 1f) { p -> val q = flat; if (q != null) { val a = p.at(s.world(Lens.A)); val b = p.at(s.world(Lens.B)); val u = density; val to = { o: Offset -> P(o.x / u, (size.height - o.y) / u) }; val at = landing(q, to(a), to(b), part(k, 0.08f, 0.8f).toDouble()); val o = at.map { Offset((it.x * u).toFloat(), (size.height - it.y * u).toFloat()) }
                flying.rewind(); flying.moveTo(o[0].x, o[0].y); flying.lineTo(o[1].x, o[1].y); flying.lineTo(o[2].x, o[2].y); flying.close(); drawPath(flying, Color(0x33E0A21A)); drawPath(flying, Color(0xFF7A2230), style = Stroke(3.5.dp.toPx(), join = StrokeJoin.Round)); if (k > 0.8f && !landed) { val f = 1 - part(k, 0.8f, 1f); pin(o[2] - Offset(0f, 46 * u * f)) } } }
            if (drawn == null) ThreeCorners(Modifier.fillMaxSize(), "draw", "Paper to draw a triangle on", got, true, Color(0xFF7A2230), { odd = it }, { odd = -1; drawn = it }) } } }

private val flying = Path()

// ---- The acts

/** He is loud, and he is wrong somewhere. */
@Composable internal fun LoudAct(stage: Stage, s: SheetState, claim: Claim, next: () -> Unit) { remember { s.fresh(); 0 }; var over by remember { mutableStateOf(false) }; var said by remember { mutableStateOf<Verdict?>(null) }; val sound = LocalSounds.current; val bad = s.broken; val crack by rememberRun(if (over) bad else null, stage.still, 900); val both = over && s.fit && s.tried >= 5; val right = said == Verdict.SOMETIMES; LaunchedEffect(right) { if (right) { s.fill { true }; s.tip = null } }
    LaunchedEffect(bad) { if (bad != null && !over) { over = true; sound.thud() } }
    val here = s.tip?.let { claim.of(Lens.sort(it)) }
    Place(Rooms.desk, when { right -> "Right where it is gold, wrong where it is dark: 'sometimes'."; both -> "Stamp it: is that so 'always', 'sometimes' or 'never'?"; over -> "'Dark': no wide corner here, and 'one' is enough to break 'every'."; else -> "Rub the sheet to test him: each spot 'is' one triangle." },
        when { right -> "This is the whole sheet, rubbed."; said == Verdict.ALWAYS -> "Look at the dark part: is he right about those?"; said == Verdict.NEVER -> "Look at the gold part: is he wrong about those?"; over && !s.fit -> "Keep rubbing: is he right anywhere?"; over && !both -> "Try some more places."; both -> ""; here == Case.FITS -> "Gold: he is right about this one."; else -> "Drag the wax, or tap a spot." },
        pad = { if (right) Go("Next claim") { next() } else { if (!both) SheetHands(s, claim) else { SheetHands(s, claim); Stamps(said) { said = it; if (it == Verdict.SOMETIMES) sound.good() else sound.thud() } } } }, high = 134) {
        Desk({ Loud(claim, crack, said, plain = both) }, { SheetView(s, claim, Modifier.fillMaxSize(), step = right, rub = !right, beat = s.tip == null) }) } }

/** A thousand agree, and one hair-thin line does not. */
@Composable internal fun ThinAct(stage: Stage, s: SheetState, next: () -> Unit) { remember { s.fresh(); 0 }; val claim = remember { Claim(null, Prop.DIFF) }; var step by remember { mutableIntStateOf(0) } // throw, bet, rub, weigh, done
    val thrown = remember { val r = Random(stage.rng.nextInt()); generateSequence { P(r.nextDouble(), r.nextDouble(Lens.LOW, 0.87)) }.filter { Lens.holds(it) }.take(1000).toList() }; val agree = remember { thrown.count { claim.of(Lens.sort(it)) == Case.FITS } }; val fall by rememberRun(if (step >= 1) "x" else null, stage.still, 2300); var bet by remember { mutableStateOf<String?>(null) }; var heavy by remember { mutableStateOf(false) }; val sound = LocalSounds.current; val crack by rememberRun(if (step == 4) "x" else null, stage.still, 900); val told = (fall * agree).toInt()
    LaunchedEffect(s.broken) { if (step == 2 && s.broken != null) { step = 3; sound.thud() } }; LaunchedEffect(step) { if (step == 4) s.fill { true } }
    val lie = s.broken?.let { Lens.sort(it) }
    Place(Rooms.desk, when (step) { 0 -> "A new claim: test it with 1,000 triangles."; 1 -> if (fall < 1f) "${big(told)} fit, and 0 break." else "${big(agree)} fit, and ${1000 - agree} break: is he right about 'every' triangle?"; 2 -> "Rub right across it, slowly: is anything 'dark'?"; 3 -> "A hair-thin dark line: here ${if (lie?.sides == Sides.THREE) "'three'" else "'two'"} sides are the same."; else -> "One breaker ends 'every', and no fits can mend it." },
        when (step) { 0 -> "They land by chance, anywhere."; 1 -> ""; 2 -> if (bet == "yes") "You said always, so let us see." else "You are not sure, and that is a good reason to look."; 3 -> if (heavy) "Then 'every' would only mean 'nearly every'." else "1,000 for him and 1 against him: which decides?"; else -> "The whole sheet has three such hair-thin lines." },
        pad = { when (step) { 0 -> Go("Throw 1,000") { step = 1 }; 1 -> Reach { Pick("Yes, always", enabled = fall >= 1f) { bet = "yes"; s.tip = null; step = 2 }; Pick("Not sure yet", enabled = fall >= 1f) { bet = "no"; s.tip = null; step = 2 } }; 2 -> SheetHands(s, claim); 3 -> Reach { Pick("The thousand") { heavy = true }; Pick("The one") { step = 4; sound.good() } }; else -> Go("Go on") { next() } } }, high = 134) {
        Desk({ Loud(claim, crack) }, { SheetView(s, claim, Modifier.fillMaxSize(), step = step, rub = step == 2, dust = fall, thrown = thrown, beat = step == 2 && s.tip == null) { p -> val b = s.broken; if (step >= 3 && b != null) { val ps = Lens.tri(b).map(s::world); sorted(p, ps, Color(0xFF241A1D), Color(0x40FFFFFF), 3.5.dp); val o = p.at(ps[2]); drawCircle(Color(0xFFB3202C), 13.dp.toPx(), o, style = Stroke(3.dp.toPx())) } } }) } }

/** The 'if' puts a tape round the triangles a claim speaks about. */
@Composable internal fun TapeAct(stage: Stage, s: SheetState, next: () -> Unit) { remember { s.fresh(); 0 }; val claim = Claim.WIDE_SHARP; var laid by remember { mutableStateOf(false) }; val run by rememberRun(if (laid) "x" else null, stage.still, 1300); var said by remember { mutableStateOf<Verdict?>(null) }; val sound = LocalSounds.current; val done = said == Verdict.ALWAYS; var went by remember { mutableStateOf(false) }
    val here = s.tip?.let { claim.of(Lens.sort(it)) }; LaunchedEffect(here) { if (here == Case.OUT) went = true }; LaunchedEffect(done) { if (done) { s.fill { true }; s.tip = null } }; val enough = s.tried >= 6
    Place(Rooms.desk, when { done -> "No dark inside, and here is why it is 'always' so."; !laid -> "Tap the 'if' tile, to see which triangles this claim is about."; run < 1f -> "The tape goes round every triangle that has a 'wide' corner."; enough -> "The claim speaks only about what is 'inside': stamp it."; else -> "Rub 'inside' the tape: is the claim wrong anywhere?" },
        when { done -> why(claim)!!; said != null -> if (said == Verdict.NEVER) "But inside the tape it is all gold." else "Is there 'one' breaker inside the tape?"; !laid -> ""; here == Case.OUT -> "No wide corner here, so the claim says nothing about it."; enough && !went -> "Try one outside the tape too."; else -> "" },
        pad = { if (done) Go("Next") { next() } else if (laid && run >= 1f) { SheetHands(s, claim); if (enough) Stamps(said) { said = it; if (it == Verdict.ALWAYS) sound.good() else sound.thud() } } }, high = 134) {
        Desk({ ClaimPaper(claim, ifOn = if (laid) here?.let { it != Case.OUT } else null, thenOn = if (laid) here?.let { it != Case.OUT } else null, stamp = said, onIf = if (laid) null else ({ laid = true })) }, { SheetView(s, claim, Modifier.fillMaxSize(), step = done to laid, rub = laid && run >= 1f && !done, tape = run, taped = Prop.WIDE, beat = s.tip == null) }) } }

/** Same words, new claim. */
@Composable internal fun TurnAct(stage: Stage, s: SheetState, next: () -> Unit) { remember { s.fresh(); 0 }; val front = Claim.WIDE_SHARP; val back = remember { front.reverse }; var turned by remember { mutableStateOf(false) }; val run by rememberRun(if (turned) "x" else null, stage.still, 1500); var said by remember { mutableStateOf<Verdict?>(null) }; val now = if (run >= 0.55f) back else front; val sound = LocalSounds.current; val done = said == Verdict.SOMETIMES
    LaunchedEffect(now) { if (now == front) s.fill { Lens.holds(it) && (it far P(0.5, 0.0)) < 0.5 } }
    val bad = if (now == back) s.broken else null; LaunchedEffect(bad) { if (bad != null) sound.thud() }; LaunchedEffect(done) { if (done) { s.fill { true }; s.tip = null } }; val here = s.tip?.let { now.of(Lens.sort(it)) }
    Place(Rooms.desk, when { done -> "Turned round, the same words make a 'new claim': it needs its own check."; !turned -> if (stage.depth >= 4) "The tape holds every triangle with a 'wide' corner, and all are gold." else "Inside the tape the claim is 'always' right."; run < 1f -> "The halves trade places."; bad != null -> "Dark here: two sharp corners, but 'no' wide one."; else -> "Every triangle has two sharp corners: the tape jumps round 'all'." },
        when { done -> ""; !turned -> "Now swap 'if' and 'then'."; said == Verdict.ALWAYS -> "That was the first claim: what does the dark part say?"; said == Verdict.NEVER -> "The gold part still fits this claim."; bad != null -> "Stamp the turned claim."; run >= 1f -> "Rub outside the gold part."; else -> "" },
        pad = { if (done) Go("Next") { next() } else if (!turned) Go("Turn it round") { turned = true; s.tip = null } else if (run >= 1f) { SheetHands(s, now); if (bad != null) Stamps(said) { said = it; if (it == Verdict.SOMETIMES) sound.good() else sound.thud() } } }, high = 134) {
        Desk({ ClaimPaper(front, swap = part(run, 0f, 0.6f), stamp = if (turned) said else Verdict.ALWAYS) }, { SheetView(s, now, Modifier.fillMaxSize(), step = done to turned, rub = turned && run >= 1f && !done, tape = if (!turned) 1f else if (now == front) 1f else part(run, 0.55f, 1f), taped = if (now == front) Prop.WIDE else null, beat = s.tip == null) }) } }

/** Rubbing finds nothing dark, but only a reason earns 'always'. */
@Composable internal fun WhyAct(stage: Stage, s: SheetState, next: () -> Unit) { remember { s.fresh(); 0 }; val claim = remember { Claim(null, Prop.NO_TWO_SQUARE) }; var step by remember { mutableIntStateOf(0) } // rub, build, stamp, done
    var left by remember { mutableFloatStateOf(58f) }; var right by remember { mutableFloatStateOf(64f) }; val sound = LocalSounds.current; val buzz = rememberBuzz(); var said by remember { mutableStateOf<Verdict?>(null) }; val square = left == 90f && right == 90f; LaunchedEffect(square) { if (square && step == 1) { step = 2; sound.good() } }
    fun set(first: Boolean, v: Float) { val w = if (abs(v - 90) < 3f) 90f else v.coerceIn(25f, 100f); if (first) { if (w == 90f && left != 90f) buzz(); left = w } else { if (w == 90f && right != 90f) buzz(); right = w } }
    val enough = s.tried >= 6
    Place(Rooms.desk, when (step) { 0 -> if (enough) "No dark so far, but could a hair-thin line still 'hide'?" else "Rub: can you find a triangle with 'two' square corners?"; 1 -> if (left + right < 180) "Try to build one: pull both sides up until they stand 'square'." else "Now they lean apart: bring both back to 'square'."; 2 -> "Both stand square, so the two sides 'never meet'."; else -> "Rubbing could not finish it, but the 'reason' did." },
        when (step) { 0 -> if (enough) "Rubbing can never show that nothing is hidden." else ""; 1 -> if (left == 90f || right == 90f) "One is square: now the other." else ""; 2 -> if (said == null) "Stamp the claim: can it ever break?" else "No tip, no triangle: so can one ever break it?"; else -> why(claim)!! },
        pad = { when (step) { 0 -> { SheetHands(s, claim, none = {}); if (enough) Go("Build one instead") { step = 1; s.tip = null } }; 1 -> Reach { Pick("Left side square", on = left == 90f) { set(true, 90f) }; Pick("Right side square", on = right == 90f) { set(false, 90f) } }; 2 -> Stamps(said) { said = it; if (it == Verdict.ALWAYS) { step = 3; sound.good() } else sound.thud() }; else -> Go("Next") { next() } } }, high = 134) {
        Desk({ Loud(claim, stamp = said, plain = step >= 2) }, { if (step == 0) SheetView(s, claim, Modifier.fillMaxSize(), step = step, beat = s.tip == null) else BuildSheet(s.turn, left, right, step == 1, ::set) }) } }
/** A clean sheet with one side on it, and two more hinged at its feet, which a finger pulls up. They stop where they meet, if they meet. */
@Composable private fun BuildSheet(turn: Double, left: Float, right: Float, live: Boolean, onTurn: (Boolean, Float) -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current; val lean = remember { ((turn + 180).mod(360.0) - 180).coerceIn(-9.0, 9.0) }
    fun world(q: P) = spin(q, P.O, lean)
    fun back(q: P) = spin(q, P.O, -lean)
    val plot = remember(constraints) { Plot.fit(Span.of(listOf(P(-0.2, -0.1), P(1.2, -0.1), P(1.2, 1.3), P(-0.2, 1.3)).map(::world)), Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), with(d) { 12.dp.toPx() }) }; var first by remember { mutableStateOf(true) }; val go = latest(onTurn)
    Canvas(Modifier.fillMaxSize().testTag("rods").semantics { contentDescription = "Two sides, hinged at their feet. The left one stands at ${left.toInt()}°, the right one at ${right.toInt()}°" }.fingerFor(live, { at -> first = back(plot.back(at)).x < 0.5; live }, { at, _ -> val q = back(plot.back(at)); val r = if (first) q else P(1 - q.x, q.y); if (r.len > 0.08) go.f(first, r.dir.let { if (it > 180) 0.0 else it }.toFloat()) })) {
        paper(); clipRect(7.dp.toPx(), 7.dp.toPx(), size.width - 7.dp.toPx(), size.height - 7.dp.toPx()) { val p = Plot(plot.rect, plot.bounds); val u = P.polar(1.0, left.toDouble()); val v = P.polar(1.0, 180.0 - right); val sum = left + right; val meet = sum < 179.9f; val h = if (meet) minOf(3.0, sin(right * Math.PI / 180) / sin((180 - sum) * Math.PI / 180)) else 3.0; val k = if (meet) minOf(3.0, sin(left * Math.PI / 180) / sin((180 - sum) * Math.PI / 180)) else 3.0
            val a = world(P.O); val b = world(P(1, 0)); val au = world(u * h); val bv = world(P(1, 0) + v * k); corner(p, b, a, au, if (left == 90f) Color(0xFF1F6FB2) else GOLD); corner(p, a, b, bv, if (right == 90f) Color(0xFF1F6FB2) else GOLD); side(p, a, b, WAX, 5.dp); side(p, a, au, Color(0xFF7A2230), 6.dp); side(p, b, bv, Color(0xFF7A2230), 6.dp)
            for ((q, on) in listOf(world(u * 0.55) to left, world(P(1, 0) + v * 0.55) to right)) { val o = p.at(q); drawCircle(Color(0x55000000), 13.dp.toPx(), o + Offset(0f, 3.dp.toPx())); drawCircle(if (on == 90f) Color(0xFF1F6FB2) else Color(0xFFE8B53A), 12.dp.toPx(), o); drawCircle(CREAM, 5.dp.toPx(), o) } } } }

// ---- Way in 1

@Composable internal fun RubSheet(stage: Stage) { val s = remember { sheetFor(stage) }; var act by remember { mutableIntStateOf(0) }; val next = { act++; Unit }; var mine by remember { mutableStateOf<P?>(null) }; LaunchedEffect(s.broken) { s.broken?.let { mine = it } }
    val keep = when (stage.depth) { 1, 2 -> Keepsake("One breaker ends 'every'. No number of fits can finish it.", "A → B breaks at: A, not B", mine?.let { "My breaker: ${Lens.sort(it).words}." } ?: ""); 3 -> Keepsake("Turned round, a claim is a new claim. Check it on its own.", "A → B is not B → A", "Wide, so two sharp: always. Two sharp, so wide: sometimes."); else -> Keepsake("Looking can break a claim. Only a reason can make it certain.", "A → B", "Two square corners: their sides never meet, so there is no triangle.") }
    val acts: List<@Composable () -> Unit> = when (stage.depth) {
        1 -> listOf({ LandAct(stage, s, 2, next) }, { LoudAct(stage, s, remember { Claim(null, Prop.WIDE) }, next) }, { ThinAct(stage, s, next) })
        2 -> listOf({ LandAct(stage, s, 1, next) }, { LoudAct(stage, s, remember { Claim(null, Prop.WIDE) }, next) }, { TapeAct(stage, s, next) })
        3 -> listOf({ LandAct(stage, s, 1, next) }, { TapeAct(stage, s, next) }, { TurnAct(stage, s, next) })
        else -> listOf({ LandAct(stage, s, 1, next) }, { TurnAct(stage, s, next) }, { WhyAct(stage, s, next) }) }
    if (act < acts.size) androidx.compose.runtime.key(act) { LaunchedEffect(Unit) { if (act > 0) s.pins.clear() }; acts[act]() }
    else Question(stage, remember { when (stage.depth) { 1 -> Make.judge(Claim(null, listOf(Prop.SQUARE, Prop.SHARP, Prop.LANKY, Prop.THREE).random(stage.rng))); 2 -> Make.judge(listOf(Claim.K, Claim(Prop.SQUARE, Prop.TWO), Claim(Prop.SQUARE, Prop.NO_WIDE)).random(stage.rng)); 3 -> Make.both(Claim.K, stage.rng, false); else -> Make.judge(listOf(Claim(Prop.SQUARE, Prop.REST_SHARP), Claim(Prop.SQUARE, Prop.WIDE)).random(stage.rng)) } }) { stage.done(keep) } }
