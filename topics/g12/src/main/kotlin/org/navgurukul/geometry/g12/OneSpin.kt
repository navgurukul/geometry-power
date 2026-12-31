package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.Judged
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Reason
import org.navgurukul.geometry.core.geo.Reasoner
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs

/** Two pieces, one spin: a paper triangle and its copy make a parallelogram; cut across its middles, one triangle does the same. Someone who comes back finds the copy already spun, and must say where the pin was. */
@Composable
internal fun OneSpinWay(stage: Stage) { var step by remember { mutableIntStateOf(if (stage.depth >= 3) 4 else 0) }; val shape = remember { listOf(listOf(P(0, 0), P(7, 0), P(9.4, 5.2)), listOf(P(0, 0), P(6, 0), P(8.6, 6)), listOf(P(0, 0), P(8, 0), P(6.8, 5.6))).random(stage.rng) }
    when (step) { 0 -> SpinAndMatch(stage, stage.pose().pose(shape, stage.rng), Table.MAT, pair = true, need = 3, halves = false, fade = stage.depth <= 2, open = "A pin at the 'middle' of one side. Spin the copy half a turn.") { step = 1 }; 1 -> CutTip(stage) { step = if (stage.depth >= 4) 2 else 3 }; 2 -> Tiles(stage) { step = 3 }; 4 -> FindPin(stage, shape) { step = if (stage.depth >= 4) 1 else 0 }
        else -> { val q = remember { if (stage.depth >= 3) Make.part(stage.rng, true) else Make.other(stage.rng, stage.level() > 0.3) }; AskView(stage, q) { stage.done(Keep.fits("Two equal triangles, one spun half a turn about the middle of a shared side.")) } } } }

/** Cut a triangle along the line joining two middles, spin the tip round, and the third side is seen to be two such lines long. The triangle lies any way at all. */
@Composable
private fun CutTip(stage: Stage, next: () -> Unit) { val (a, b, c) = remember { stage.lay(listOf(P.O, P(9, 0), listOf(P(3.0, 7.4), P(6.4, 7.0), P(1.6, 6.8)).random(stage.rng))).ps }; val m = mid(a, c); val n = mid(b, c); var cut by remember { mutableFloatStateOf(0f) }; var cutting by remember { mutableStateOf(false) }; val turn = remember { Swing(0.0, -180.0, 180.0, stage.still) }; var landed by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val set = rememberGeo(); val done = cut >= 1f; var grab by remember { mutableIntStateOf(0) }
    LaunchedEffect(turn.lean) { if (!landed && abs(turn.lean) >= 174) { turn.hold(if (turn.lean > 0) 180.0 else -180.0); landed = true; sounds.good() } }
    val say = when { landed -> "A parallelogram! One side is two cuts long, so 'AB' is 'two cuts' too."; done -> "Now spin the 'tip' half a turn about N."; cut > 0f -> "Go on, right to the other 'middle'."; else -> "M and N are the 'middles' of two sides. Cut from M to N." }
    Floor(say, Table.MAT.ground, light = true, room = 119.dp, pad = { if (landed) { Bar { Slip("MN ∥ AB", true); Slip("MN = ½AB", true) }; Go("Go on", onClick = next) } else if (done) Pick("Half turn") { turn.to(-180.0) } else Pick("Cut it for me") { cutting = true } }) {
        val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val plot = remember(w, h) { plotIn(Rect(0f, 0f, w, h), listOf(a, b, c, m + (b - a)), 40 * u, 32 * u) }; val awake = rememberAwake(); val o = plot.at(n)
        rememberFrames(awake = awake) { dt -> turn.step(dt * 3.4f); if (cutting && cut < 1f) { cut = if (stage.still) 1f else minOf(1f, cut + dt * 1.4f); if (cut >= 1f) sounds.pop() } }; LaunchedEffect(turn.goal, cutting) { awake.stir() }
        fun way(p: Offset) = deg(kotlin.math.atan2(-(p.y - o.y).toDouble(), (p.x - o.x).toDouble()))
        Backdrop(w, h) { mat(u) }
        Canvas(Modifier.fillMaxSize().testTag("tip").wakes(awake).semantics { contentDescription = if (landed) "The tip has landed beside the base: a parallelogram, one side two cuts long." else "A paper triangle ABC, with M the middle of CA and N the middle of CB." }.finger(
            onDown = { p -> grab = if (!done && near(p, mix(plot.at(m), o, cut), 40 * u)) 1 else if (done && !landed && (p - o).getDistance() > 12 * u) 2 else 0; if (grab == 2) turn.hold(turn.lean); grab != 0 },
            onMove = { p, by -> if (grab == 1) { val s = plot.at(m); val v = o - s; cut = maxOf(cut, (((p - s).x * v.x + (p - s).y * v.y) / (v.x * v.x + v.y * v.y)).coerceIn(0f, 1f)); if (cut > 0.96f) { cut = 1f; grab = 0; sounds.pop() } } else if (grab == 2 && !landed && (p - o).getDistance() > 10 * u) { val d = norm(way(p) - way(p - by) + 180) - 180; if (abs(d) < 90) turn.hold(turn.lean + d) } }, onUp = { _, _ -> grab = 0 })) {
            val (pa, pb, pm, pn) = listOf(a, b, m, n).map(plot::at); val tip = listOf(m, n, c).map { plot.at(spin(it, n, turn.lean)) }
            if (!done) { cut(listOf(pa, pb, plot.at(c)), CORAL, u); val e = mix(pm, pn, cut); drawLine(Color.White.copy(alpha = 0.9f), pm, pn, 2.4f * u, StrokeCap.Round, dashes(u)); if (cut > 0) drawLine(Hue.ink, pm, e, 4 * u, StrokeCap.Round); scissors(e, pn - pm, u) } else { cut(listOf(pa, pb, pn, pm), CORAL, u); cut(tip, LEMON, u, if (landed) 2f else 7f) }
            if (landed) { val g = pn * 2f - pm; for ((s, e) in listOf(pm to pn, pn to g)) { thread(s, e, u, Hue.word, 4f) }; val half = (pa + pb) / 2f; thread(pa, half, u, Hue.word, 4f); thread(half, pb, u, Hue.word, 4f); strokes(pm, pn, 1, u, Hue.word); strokes(pn, g, 1, u, Hue.word); strokes(pa, half, 1, u, Hue.word); strokes(half, pb, 1, u, Hue.word) }
            strokes(pa, pm, 1, u, Hue.two); if (!done) { strokes(pm, plot.at(c), 1, u, Hue.two); strokes(pn, plot.at(c), 2, u, Hue.leaf) }; if (!landed) strokes(pb, pn, 2, u, Hue.leaf); // Letters stand outside, whichever way the paper lies; M keeps clear of the scissors too.
            val pc = plot.at(c); val heart = if (landed) (pa + pn * 2f - pm) / 2f else (pa + pb + pc) / 3f; fun out(o: Offset): Offset { return (o - heart).let { it / it.getDistance().coerceAtLeast(1f) } }; fun side(s: Offset, e: Offset): Offset { val d = (e - s) / (e - s).getDistance(); val k = Offset(-d.y, d.x); val o = (s + e) / 2f - heart; return if (k.x * o.x + k.y * o.y > 0) k else -k }
            stamp(set, "A", pa + out(pa) * (18 * u), u); stamp(set, "B", pb + out(pb) * (18 * u), u); if (!done) stamp(set, "C", pc + out(pc) * (19 * u), u); val om = side(pa, pc); val up = (pc - pa) / (pc - pa).getDistance(); stamp(set, "M", pm + if (done) om * (19 * u) else (om * 0.5f + up * 0.86f) * (28 * u), u, size = 14f); ringAt(pn, u); stamp(set, "N", pn + (if (landed) side(pm, pn) else side(pb, pc)) * (24 * u), u, size = 14f) }
        if (!done) { QuietSpot("M, where the cut starts", plot.at(m)) { cutting = true }; QuietSpot("N, where the cut ends", plot.at(n)) { cutting = true } }
        if (done && !landed) QuietSpot("The ring at N", o) { turn.to(-180.0) } } }
private fun androidx.compose.ui.graphics.drawscope.DrawScope.scissors(o: Offset, way: Offset, u: Float) { val d = way / way.getDistance(); val n = Offset(-d.y, d.x); for (s in listOf(-1f, 1f)) { drawLine(Hue.ink.copy(alpha = 0.35f), o + d * (20 * u) + n * (s * 7f * u) + Offset(0f, 1.6f * u), o - d * (12 * u) - n * (s * 5.5f * u) + Offset(0f, 1.6f * u), 5.4f * u, StrokeCap.Round); drawLine(Color(0xFFE6EBF5), o + d * (20 * u) + n * (s * 7f * u), o - d * (12 * u) - n * (s * 5.5f * u), 4.4f * u, StrokeCap.Round); drawCircle(Hue.bad, 8 * u, o - d * (21 * u) - n * (s * 9.5f * u), style = androidx.compose.ui.graphics.drawscope.Stroke(4.4f * u)) }; drawCircle(Hue.ink, 2.4f * u, o) }

/** The figure, claims and reasons for: opposite sides of a parallelogram are equal. Any true route is taken. */
internal object Argue {
    val fig: Figure = Figure.of("ABCD", P(0, 0), P(7, 0), P(9.6, 4.8), P(2.6, 4.8)).join("AC"); val given = listOf("AB ∥ DC", "AD ∥ BC").map { Fact.read(it)!! }; val goal = Fact.read("AB = CD")!!
    val claims = listOf("∠BAC = ∠DCA", "∠BCA = ∠DAC", "AC = CA", "△ABC ≅ △CDA", "AB = CD"); val traps = listOf("∠BAC = ∠DAC", "AC = BD"); val reasons = listOf(Reason.ALTERNATE to "corners across parallel lines", Reason.SHARED to "it is in both", Reason.ASA to "two corners and a side", Reason.MATCHING to "parts of equal triangles")
    /** What has to be on the table before a claim can be proved. */
    private val NEEDS = mapOf("∠BAC = ∠DCA" to emptyList(), "∠BCA = ∠DAC" to emptyList(), "AC = CA" to emptyList(), "△ABC ≅ △CDA" to listOf("∠BAC = ∠DCA", "∠BCA = ∠DAC"), "AB = CD" to listOf("△ABC ≅ △CDA"))
    fun ready(known: Collection<String>) = claims.filter { it !in known && NEEDS.getValue(it).all(known::contains) }
    /** Four steps to choose from and no more: at most two that can be taken now, others of the proof that come too early, and one that is not so and has not been [refuted]. In the order of [pool]. */
    fun offer(known: Collection<String>, refuted: Collection<String>, pool: List<String>): List<String> { if (claims.last() in known) return emptyList(); val now = ready(known).take(2); val trap = pool.filter { it in traps && it !in refuted }.take(1); val early = listOf(claims.last(), claims[3]).filter { it !in known && it !in now }
        return (now + trap + early.take(4 - now.size - trap.size)).toSet().let { s -> pool.filter { it in s } } }
    enum class Said { YES, EARLY, REASON, NO }
    private val smith by lazy { Reasoner(given, fig) }
    fun judge(claim: String, why: Reason, known: List<String>): Said { if (claim == "AC = CA") return if (why == Reason.SHARED) Said.YES else Said.REASON; val f = Fact.read(claim) ?: return Said.NO; if (!f.holds(fig)) return Said.NO
        return when (smith.check(f, why, given + known.mapNotNull { Fact.read(it) })) { is Judged.Right -> Said.YES; is Judged.TrueNotYet -> Said.EARLY; is Judged.WrongReason -> Said.REASON; is Judged.False -> Said.NO; else -> Said.EARLY } } }

@Composable
internal fun Tiles(stage: Stage, next: () -> Unit) { val known = remember { mutableStateListOf<String>() }; var claim by remember { mutableStateOf<String?>(null) }; var note by remember { mutableStateOf<String?>(null) }; var busy by remember { mutableStateOf(false) }; var refuted by remember { mutableStateOf(setOf<String>()) }; var misses by remember { mutableIntStateOf(0) }; val laid = remember { stage.lay("ABCD".map { Argue.fig["$it"] }).ps }; val pool = remember { (Argue.claims + Argue.traps).shuffled(stage.rng) }; val scope = rememberCoroutineScope(); val sounds = LocalSounds.current; val done = "AB = CD" in known; val set = rememberGeo()
    LaunchedEffect(Unit) { withContext(Dispatchers.Default) { Argue.judge("AB = CD", Reason.MATCHING, emptyList()) } }
    fun lay(r: Reason) { val c = claim ?: return; if (busy) return; busy = true; scope.launch { val s = withContext(Dispatchers.Default) { Argue.judge(c, r, known.toList()) }; busy = false; claim = null; if (s != Argue.Said.YES) misses++; when (s) { Argue.Said.YES -> { known += c; sounds.good(); note = null }; Argue.Said.EARLY -> { sounds.thud(); note = "'$c' is true. But its reason is 'not on the table' yet." }; Argue.Said.REASON -> { sounds.thud(); note = "'$c' is true, but not for 'that' reason." }; Argue.Said.NO -> { sounds.thud(); refuted = refuted + c; note = "'$c' need not be so. Here it 'fails': look." } } } }
    /** Whoever keeps missing is shown one step with its reason, and then goes on alone. */
    fun help() { if (busy) return; busy = true; scope.launch { val (c, t) = withContext(Dispatchers.Default) { val c = Argue.ready(known).first(); c to Argue.reasons.first { Argue.judge(c, it.first, known.toList()) == Argue.Said.YES }.second }; busy = false; known += c; misses = 1; sounds.good(); note = "'$c', because: $t." } }
    val say = when { done -> "Proved. No spin, no paper: only 'reasons'."; claim != null -> "'$claim'. What makes it 'sure'?"; note != null -> note!!; else -> if (known.isEmpty()) "Opposite sides are 'parallel'. To show 'AB = CD', what comes first?" else "Good. To show 'AB = CD', what comes next?" }
    Floor(say, Table.MAT.ground, light = true, pad = { if (known.isNotEmpty()) Bar { for (k in known) Slip(k, true, tight = true) }; if (done) Go("Go on", onClick = next) else if (claim != null) { Bar { for ((r, t) in Argue.reasons) Pick(t, says = "Because: $t") { lay(r) } }; Pick("Another step") { claim = null } } else Bar { for (p in Argue.offer(known, refuted, pool)) Pick(p, tight = LocalDensity.current.fontScale > 1.1f) { claim = p; note = null }; if (misses >= 3) Pick("Show me one") { help() } } }) {
        val u = LocalDensity.current.density; Canvas(Modifier.fillMaxSize().testTag("tiles").semantics { contentDescription = "Parallelogram ABCD cut by the line AC. AB is parallel to DC, and AD to BC." }) { mat(u); val ps = laid; val plot = plotIn(Rect(0f, 0f, size.width, size.height), ps, 36 * u, 40 * u); val o = ps.map(plot::at); cut(listOf(o[0], o[1], o[2]), CORAL, u); cut(listOf(o[0], o[2], o[3]), LEMON, u); fun has(s: String): Boolean { return s in known }
            if (has("∠BAC = ∠DCA")) { sized(set, listOf(o[1], o[0], o[2]), null, Hue.one, u, 34f); sized(set, listOf(o[3], o[2], o[0]), null, Hue.one, u, 34f) }; if (has("∠BCA = ∠DAC")) { sized(set, listOf(o[1], o[2], o[0]), null, Hue.two, u, 28f); sized(set, listOf(o[3], o[0], o[2]), null, Hue.two, u, 28f) }; if (has("AC = CA")) strokes(o[0], o[2], 3, u, Hue.leaf); if (done) { strokes(o[0], o[1], 1, u, Hue.word, 0.4f); strokes(o[2], o[3], 1, u, Hue.word, 0.6f) }
            heads(o[0], o[1], 1, u, Hue.ink, 0.56f); heads(o[3], o[2], 1, u, Hue.ink, 0.56f); heads(o[1], o[2], 2, u, Hue.ink, 0.56f); heads(o[0], o[3], 2, u, Hue.ink, 0.56f); letter(set, plot, ps, u) } } }
