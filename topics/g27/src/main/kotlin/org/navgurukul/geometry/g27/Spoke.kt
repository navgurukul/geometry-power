package org.navgurukul.geometry.g27

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.Judged
import org.navgurukul.geometry.core.geo.Reason
import org.navgurukul.geometry.core.geo.Reasoner

// Way 6. A builder's blueprint: why must the knot lie square-on from the centre? Two spokes, two triangles, one fold.

/** What follows about the five sides, worked out by the reasoner without the rule that is to be explained. */
internal object Spokes {
    val SIDES = listOf("OA", "OB", "OM", "AM", "MB"); private val rules = Reason.all - Reason.CHORD - Reason.CHORD_BACK - Reason.HALVING_LINE - Reason.HALVING_LINE_BACK
    private fun base() = Figure().free("O", 0, 0).free("A", P.polar(6.0, 142.0)).circle("k", "O", "A").on("B", "k", 38.0).join("AB", "OA", "OB")
    /** Given that M is the middle of the thread. */ val middle by lazy { base().mid("M", "AB").join("OM").let { Reasoner(it.facts(), it, rules) } }
    /** Given that OM is square-on to the thread. */ val square by lazy { base().foot("M", "O", "AB").join("OM").let { Reasoner(it.facts(), it, rules) } }
    fun fact(a: String, b: String) = Fact.read("$a = $b")!!
    fun table(back: Boolean): Map<Set<String>, Judged> { val r = if (back) square else middle; return SIDES.flatMap { a -> SIDES.filter { it > a }.map { b -> setOf(a, b) to r.check(fact(a, b)) } }.toMap() }
    val forward by lazy { table(false) }; val backward by lazy { table(true) }
}
private enum class Why { PICK, PARTS, FOLD, CORNER, ANY }
private const val HALF = 52.0; private const val RAD = 6.0

@Composable
internal fun SpokesWay(stage: Stage) { var ask by remember { mutableStateOf(false) }; val back = stage.depth >= 4
    if (ask) { val q = remember { if (stage.knows("g22")) Make.of(stage.rng, Make.FULL, stage.world, stage.level().coerceIn(0.5, 0.75), Bug.WHOLE) else Make.of(stage.rng, Make.HALVES, stage.world, 0.3, if (back) Bug.SQUARE else Bug.ANY) }
        AskView(stage, q) { stage.done(Keepsake(if (back) "A line from the centre that is square-on to a chord cuts it in half. Any line from the centre does so only when the chord runs through the centre." else "Two spokes to the ends of a chord make two equal triangles. So the line from the centre to its middle is square-on.", if (back) "OM ⟂ AB → AM = MB" else "AM = MB → OM ⟂ AB", if (back) "OA = OB, OM shared, both corners 90°: the triangles are the same." else "OA = OB, AM = MB, OM shared: the corners at M are equal, so 90° each.")) } }
    else Blue(stage, back) { ask = true } }

@Composable
private fun Blue(stage: Stage, back: Boolean, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val look = remember { stage.pose() }
    val m = remember { val f = look.posing(listOf(P(-1.0, 0.0), P(1.0, 0.0), P(0.0, 1.0)), stage.rng); (f(P(0, 1)) - f(P.O)).dir }
    var step by remember { mutableStateOf(Why.PICK) }; var lines by remember { mutableStateOf(setOf<String>()) }; var miss by remember { mutableStateOf<String?>(null) }; var pull by remember { mutableStateOf<P?>(null) }
    var first by remember { mutableStateOf<String?>(null) }; var found by remember { mutableStateOf(listOf<String>()) }; var bad by remember { mutableStateOf<Pair<String, String>?>(null) }; var early by remember { mutableStateOf(false) }
    var fold by remember { mutableDoubleStateOf(0.0) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Double?>(null) }; var out by remember { mutableDoubleStateOf(3.6) }; var lean by remember { mutableDoubleStateOf(32.0) }; var seen by remember { mutableDoubleStateOf(0.0) }; var grab by remember { mutableIntStateOf(0) }
    val shake by rememberRun(bad, stage.still, 1500); val t by rememberFrames(!stage.still, awake); val need = if (back) 2 else 3
    LaunchedEffect(Unit) { withContext(Dispatchers.Default) { if (back) Spokes.backward else Spokes.forward } }

    fun pick(l: String) { if (l in lines) return; if (l == "OA" || l == "OB") { lines = lines + l; miss = null; sound.pop(); if (lines.size == 2) step = Why.PARTS } else { miss = l; sound.thud() } }
    fun match(a: String, b: String) { val key = if (a <= b) setOf(a, b) else setOf(b, a); val name = key.sorted().joinToString("="); early = false; bad = null; first = null; if (a == b) { if (a == "OM") { if ("OM" !in found) { found = found + "OM"; sound.pop() } }; if (found.size == need) step = Why.FOLD; return }
        when ((if (back) Spokes.backward else Spokes.forward)[key]) { is Judged.Right -> { if (back && key == setOf("AM", "MB")) early = true else if (name !in found) { found = found + name; sound.pop() } }; is Judged.False -> { bad = a to b; sound.thud() }; else -> early = true }; if (found.size == need) step = Why.FOLD }
    fun tapSide(s: String) { if (step != Why.PARTS) return; if (s == "OM" && first == null) match(s, s) else first.let { f -> if (f == null) { first = s; bad = null; early = false } else if (f == s) first = null else match(f, s) } }
    fun bend(to: Double) { val was = fold; fold = to.coerceIn(0.0, 180.0); if (fold >= 172) { fold = 180.0; if (was < 180) sound.good() } }
    var aim by remember { mutableDoubleStateOf(out) } // where the finger has the thread, before it is caught by the centre
    fun steer(o: Double, l: Double) { aim = o.coerceIn(0.0, 5.2); out = if (aim < 0.22) 0.0 else aim; val before = lean; lean = l.coerceIn(-70.0, 70.0); if (out == 0.0) seen += abs(lean - before) }
    val parts = cut(out, lean); val done27 = out == 0.0 && seen >= 40
    val words = when (step) {
        Why.PICK -> if (miss != null) (if (miss == "OC") "OC ends on the rim, but 'nowhere' near the thread. It tells us nothing about A or B." else "This line does not come from the 'centre'. What do we know about its length?") else if (lines.size == 1) "One 'spoke'. Add the line that goes with it." else if (back) "The line from O is 'square-on'. Add 'two' lines that would show it cuts the thread in half." else "Why is the line from O to the 'middle' M square-on? Add 'two' lines that would show it."
        Why.PARTS -> when { bad != null -> "'${bad!!.first}' and '${bad!!.second}' need not be equal. Watch them while the thread 'moves'."; early -> "That is just what we want to find out. What else 'matches'?"; first != null -> "'$first' is as long as which other side?"; found.isEmpty() -> "Two triangles. Which sides are 'surely' equal? Tap one, then its twin."; else -> "Yes. What else do both triangles have 'alike'?" }
        Why.FOLD -> if (fold < 180) (if (back) "Longest side, a shared side and a 'square' corner: all alike. Fold one triangle over." else "All three sides alike. 'Fold' one triangle over the other.") else if (back) "They cover each other, so B lands on A. The thread is cut in half: 'AM = MB'." else "They cover each other. So the two corners at M are 'equal'."
        Why.CORNER -> if (said == null) "The two equal corners at M make a 'straight' line together. How big is each?" else if (abs(said!! - 90) < 0.5) "'90°' each. So OM stands 'square-on' to the thread, on every circle." else "Two of '${nice(said!!)}°' make ${nice(2 * said!!)}°. A straight line has 180°."
        Why.ANY -> if (done27) "Through the 'centre' itself! Then both parts are 'spokes', whichever way the line points." else if (out == 0.0) "The thread runs through O. Now 'swing' the line." else "A slanted line from O cuts this thread unevenly. Move the 'thread' to where 'every' line from O halves it." }
    Place(words, { Blueprint() }, light = true, high = if (step == Why.CORNER) 186 else 126, pad = { when (step) {
        Why.PICK -> Reach { for (l in listOf("OA", "AC", "OB", "OC", "BC")) Pick(l, on = l in lines, says = "Line $l") { pick(l) } }
        Why.PARTS -> { if (found.isNotEmpty()) Reach { for (f in found) Sum(if (f == "OM") "OM = OM" else f.replace("=", " = "), 17) }; Reach { for (s in Spokes.SIDES) Pick(s, on = s == first, says = "Side $s") { tapSide(s) } } }
        Why.FOLD -> { if (fold < 180) Pick("Fold it") { bend(if (stage.still) 180.0 else fold + 60) }; if (fold >= 180) { Reach { Sum("△OMA ≅ △OMB", 17); if (back) Sum("AM = MB", 17, true) }; Go("Go on") { step = if (back) Why.ANY else Why.CORNER } } }
        Why.CORNER -> if (said != null && abs(said!! - 90) < 0.5) { Reach { Sum("180° ÷ 2 = 90°"); Sum("OM ⟂ AB", on = true) }; Go("Go on", onClick = onDone) } else Keys(typed, { typed = it }, "°") { if (said == null) stage.answered(Make.scene(Make.HALVES, 0.50, "90", stage = 4), nice(it), look = look, stage = 4); said = it; typed = ""; if (abs(it - 90) < 0.5) sound.good() else sound.thud() }
        Why.ANY -> { if (!done27) Reach { Pick("Nearer O") { steer(out - 0.9, lean) }; Pick("Farther") { steer(out + 0.9, lean) }; Pick("Swing it", says = "Swing the line") { steer(out, if (lean > 45) -40.0 else lean + 17) } }; Go("Go on", done27, onDone) } } }) {
        val size = constraints.box(); val d = k.d; val u = min(size.width - 52 * d, size.height - 44 * d) / 12.4f; val v = V(Offset(size.width / 2, size.height / 2), u); val w = if (bad != null) HALF + 17 * sin(shake * 2 * PI) else HALF
        val a = P.polar(RAD, m + w); val b = P.polar(RAD, m - w); val x = P.polar(RAD * cos(w * PI / 180), m); val c = P.polar(RAD, m + 180 - 24); val named = mapOf("O" to P.O, "A" to a, "B" to b, "M" to x, "C" to c); fun side(s: String) = named.getValue(s.take(1)) to named.getValue(s.drop(1))
        fun nearest(q: Offset): String? = Spokes.SIDES.minByOrNull { s -> val (e, f) = side(s); org.navgurukul.geometry.core.geo.gapToPiece(v.back(q), e, f) }?.takeIf { s -> val (e, f) = side(s); org.navgurukul.geometry.core.geo.gapToPiece(v.back(q), e, f) * v.u < 32 * d }
        Canvas(Modifier.fillMaxSize().testTag("plan").wakes(awake).semantics { contentDescription = "A circle with centre O, a thread from A to B and its point M" }.fingerFor(step, onDown = { q -> when (step) { Why.PICK -> { val near = near(q, v.o, 60 * d); if (near) pull = v.back(q); near }; Why.PARTS -> true; Why.FOLD -> fold < 180; Why.ANY -> { val e = v.at(P.polar(RAD, m + lean)).toward(m + lean, 16 * d); grab = if (near(q, e, 56 * d)) 2 else 1; true }; else -> false } },
            onMove = { q, by -> when (step) { Why.PICK -> pull = v.back(q); Why.FOLD -> { val s = P.polar(1.0, m).left; bend(fold + ((by.x / u) * s.x - (by.y / u) * s.y) * 180 / (2 * RAD * sin(HALF * PI / 180))) }; Why.ANY -> if (grab == 2) steer(aim, lean + swing(m + lean, v.back(q).dir).let { if (abs(it) > 60) 0.0 else it }) else { val n = P.polar(1.0, m); steer(aim + (by.x / u) * n.x - (by.y / u) * n.y, lean) }; else -> Unit } },
            onUp = { q, tapped -> if (step == Why.PICK) { pull?.let { p -> listOf("A", "B", "C").minByOrNull { named.getValue(it) far p }?.takeIf { (named.getValue(it) far p) < 2.2 }?.let { pick("O$it") } }; pull = null }; if (tapped && step == Why.PARTS) nearest(q)?.let(::tapSide) })) {
            val white = Color(0xFFF2F8FF); val faint = white.copy(alpha = 0.55f); drawCircle(white.copy(alpha = 0.07f), v.px(RAD), v.o); drawCircle(white, v.px(RAD), v.o, style = k.pen(2.6f))
            if (step == Why.ANY) { val n = P.polar(1.0, m); val h = kotlin.math.sqrt(RAD * RAD - out * out); val e = n * out + n.left * h; val f = n * out - n.left * h; val l = P.polar(RAD, m + lean); val back27 = -l; val cross = if (out == 0.0) P.O else P.polar(out / cos(lean * PI / 180), m + lean); val grip = v.at(l).toward(m + lean, 16 * d); drawLine(faint, v.at(back27), grip, 2.4f * d, StrokeCap.Round); thread(k, v.at(e), v.at(f), Hue.threadLight, 4f); parts(k, v.at(e), v.at(cross), v.at(f), nice(parts.first), nice(parts.second), v.at(cross) - Offset.Zero.toward(m, 40f), abs(parts.first - parts.second) < 0.05); handle(k, grip, m + lean + 90, 0.5f + 0.5f * sin(t * 3)); drawCircle(Hue.chalk, 6 * d, v.at(cross)); home(k, v.o); return@Canvas }
            val two = lines.size == 2; if (two) { val p = k.path.lay(v, listOf(P.O, a, x)); drawPath(p, Color(0x5540D8C8)); val turn = cos(fold * PI / 180); val b2 = x + (b - x) * turn; val q = k.other.lay(v, listOf(P.O, b2, x)); drawPath(q, if (fold > 90) Color(0x88FFC53D) else Color(0x55FFC53D)); if (fold > 0) drawPath(q, Hue.gold, style = k.pen(3f)) }
            drawLine(faint, v.at(P.O), v.at(x), 3 * d, StrokeCap.Round); if (step == Why.PICK) for (l in listOf("OA", "AC", "OB", "OC", "BC")) if (l !in lines) { val (e, f) = side(l); drawLine(if (miss == l) Hue.threadLight else white.copy(alpha = 0.40f), v.at(e), v.at(f), (if (miss == l) 3f else 1.6f) * d, StrokeCap.Round, k.dash) }
            thread(k, v.at(a), v.at(b), Hue.threadLight, 4f); for (l in lines) { val (e, f) = side(l); if (l == "OB" && fold > 0) continue; drawLine(Hue.rimLight, v.at(e), v.at(f), 3.6f * d, StrokeCap.Round) }
            if (back) squareMark(k, v.at(x), m + 180, white, 13f) else if (step == Why.CORNER && said != null && abs(said!! - 90) < 0.5) { squareMark(k, v.at(x), m + 180, Hue.gold, 13f) } else if (step == Why.CORNER || step == Why.FOLD && fold >= 180) { bow(v.at(x), 20 * d, m + 90, 90.0, Hue.gold, k.flat(2.6f)); if (step == Why.CORNER) bow(v.at(x), 20 * d, m + 180, 90.0, Hue.gold, k.flat(2.6f)) }
            if (!back) for (s in listOf("AM", "MB")) tick(k, v, side(s), 1, white); for (f in found) when (f) { "OA=OB" -> for (s in listOf("OA", "OB")) if (fold == 0.0 || s == "OA") tick(k, v, side(s), 2, Hue.rimLight); "OM" -> drawLine(Hue.gold, v.at(P.O), v.at(x), 4.4f * d, StrokeCap.Round) }
            first?.let { val (e, f) = side(it); drawLine(Hue.go, v.at(e), v.at(f), 6 * d, StrokeCap.Round) }; bad?.let { (s, z) -> for (q in listOf(s, z)) { val (e, f) = side(q); drawLine(Hue.go, v.at(e), v.at(f), 5 * d, StrokeCap.Round); tag(k, nice(e far f), mix(v.at(e), v.at(f), 0.5f), size = 14f) } }
            pull?.let { drawLine(Hue.rimLight, v.o, v.at(it), 3 * d, StrokeCap.Round); drawCircle(Hue.rimLight, 7 * d, v.at(it)) }
            for ((n, p) in named) { if (n == "C" && step != Why.PICK) continue; val at = v.at(p); if (n != "O") drawCircle(white, 4 * d, at); val away = when (n) { "O" -> m + 180; "M" -> m + 24; else -> p.dir }; tag(k, n, at.toward(away, (if (n == "M") 22 else 17) * d), if (n == "O") Hue.gold else white, 17f, card = Color.Transparent) }; home(k, v.o, 5f) }
        if (step == Why.PICK) for (l in listOf("A", "B", "C")) QuietSpot("Pull a spoke to $l", v.at(named.getValue(l))) { pick("O$l") } } }
/** Where a line from the centre, leaning [lean] from square-on, cuts a thread [out] from the centre: the two parts. */
internal fun cut(out: Double, lean: Double): Pair<Double, Double> { val h = kotlin.math.sqrt(RAD * RAD - out * out); val x = out * kotlin.math.tan(lean * PI / 180); return h - x to h + x }
private fun DrawScope.tick(k: Kit27, v: V, s: Pair<P, P>, n: Int, color: Color) { val a = v.at(s.first); val b = v.at(s.second); val u = (b - a) / max(1f, (b - a).getDistance()); val m = mix(a, b, 0.5f); val w = Offset(-u.y, u.x) * (7 * k.d); for (i in 0 until n) { val c = m + u * ((i - (n - 1) / 2f) * 6 * k.d); drawLine(color, c - w, c + w, 2.4f * k.d) } }
@Composable private fun Blueprint() { val k = rememberKit(); val b = remember { Brush.verticalGradient(listOf(Color(0xFF1F5FA6), Color(0xFF164A86), Color(0xFF103A6B))) }; Canvas(STILL) { drawRect(b); val s = 16 * k.d; var i = 0; while (i * s < max(size.width, size.height)) { val c = Color.White.copy(alpha = if (i % 5 == 0) 0.14f else 0.06f); drawLine(c, Offset(i * s, 0f), Offset(i * s, size.height), k.d); drawLine(c, Offset(0f, i * s), Offset(size.width, i * s), k.d); i++ } } }
