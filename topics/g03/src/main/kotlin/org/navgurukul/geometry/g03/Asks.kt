package org.navgurukul.geometry.g03

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

// ------------------------------------------------------------------------------------------------ a tool that lies loose

/** A tool that can be moved and turned. [at] is where its hole is, in units from the corner's point (y down); [turn] is where its first zero points. */
internal class Loose(at: Offset, turn: Double, val c: Corner, val r: Double = 126.0) {
    var at by mutableStateOf(at); var turn by mutableDoubleStateOf(turn)
    /** For those who tap: which part was picked up, the hole or the edge. */
    var part by mutableStateOf<String?>(null)
    val foot get() = EDGE_DEEP * r
    /** The middle of the plastic edge, as seen from the hole. */
    fun edge() = ray(turn - 90) * foot
    val onPoint get() = at.getDistance() < 0.6f
    val edgeOnPoint get() = (at + edge()).getDistance() < 0.6f
    /** The hole or the edge catches the point when it is close; both catch equally well, so catching says nothing about which is right. */
    fun move(raw: Offset) { at = if (raw.getDistance() < 6f) Offset.Zero else if ((raw + edge()).getDistance() < 6f) -edge() else raw }
    /** A zero line catches an arm. */
    fun turnTo(raw: Double) { val kept = edgeOnPoint; turn = norm(if (apart(raw, c.from) < 2.5) c.from else if (apart(raw + 180, c.end) < 2.5) c.end - 180 else raw); if (kept) at = -edge() }
    fun step(d: Double) { val goals = listOf(norm(c.from), norm(c.end - 180)); val to = turn + d; val near = goals.firstOrNull { g -> apart(turn, g) > 0.3 && apart(turn, g) < abs(d) && stepFrom(turn, g) * d > 0 }; val kept = edgeOnPoint; turn = norm(near ?: to); if (kept) at = -edge() }
    fun put(part: String) { at = if (part == "hole") Offset.Zero else -edge() }
    companion object { /** It lies back from the way it opens, so that all of it, bead and all, is on the screen; and it is turned off both arms. */
        fun start(c: Corner, seed: Int): Loose { val turn = norm(c.from + (if (seed % 3 == 0) 24 else -27)); return Loose(ray(turn - 90) * 58.0 + ray(turn) * (if (seed % 2 == 0) -26.0 else 24.0), turn, c) } }
}
/** The corner with a loose tool. Pull the tool by its body, turn it by the bead. Or tap its hole or its edge, then the corner's point. */
@Composable
internal fun LooseScene(l: Loose, on: Boolean = true, skin: Skin = Skin.GLASS, tag: String = "loose", front: DrawScope.(View, Pen) -> Unit = { _, _ -> }) { var held by remember { mutableIntStateOf(0) }; var raw by remember { mutableStateOf(Offset.Zero) }; var spin by remember { mutableDoubleStateOf(0.0) }; val c = l.c; val buzz = rememberBuzz(); val bead = l.r + 19
    fun View.hole() = this.c + l.at * u
    fun View.bead() = hole() + ray(l.turn + 90) * (bead * u)
    Scene(when { l.onPoint -> "The tool's hole is on the corner's point."; l.edgeOnPoint -> "The tool's edge is on the corner's point."; else -> "A corner, and a tool that lies loose." } + if (l.onPoint && norm(c.from - l.turn) <= 180.5 && norm(c.end - l.turn) <= 180.5) " The arms cross ${norm(c.from - l.turn).roundToInt()} and ${norm(c.end - l.turn).roundToInt()} on the outer row." else "", tag = tag, span = 340f, tall = 332f, onDown = { v, at -> val r = (at - v.hole()).getDistance() / v.u; held = if (!on) 0 else if ((at - v.bead()).getDistance() < 30 * v.u) 2 else if (r < l.r + 6 && apart(dirOf(at - v.hole()), l.turn + 90) < 104 || r < 24) 1 else if ((at - v.c).getDistance() < 28 * v.u) 3 else 0; raw = l.at; spin = l.turn; held != 0 },
        onMove = { v, at, by -> if (held == 1) { raw += by / v.u; val was = l.onPoint || l.edgeOnPoint; l.move(raw); if (!was && (l.onPoint || l.edgeOnPoint)) buzz() } else if (held == 2) { spin += stepFrom(dirOf(at - by - v.hole()), dirOf(at - v.hole())); l.turnTo(spin) } },
        onUp = { v, at, tap -> if (tap && on) { val hole = v.hole(); val edge = hole + l.edge() * v.u; val p = l.part; if (p != null && (at - v.c).getDistance() < 28 * v.u) { l.put(p); l.part = null; buzz() } else if ((at - hole).getDistance() < 34 * v.u) l.part = if ((at - hole).getDistance() <= (at - edge).getDistance()) "hole" else "edge" } },
        over = { v -> if (on) { QuietSpot("The hole in the middle of the tool", v.hole()) { l.part = "hole" }; QuietSpot("The edge of the tool", v.hole() + l.edge() * v.u) { l.part = "edge" }; QuietSpot("The corner's point", v.c) { l.part?.let { l.put(it); l.part = null } }
            Box(Modifier.align(Alignment.TopStart).padding(start = SIDE)) { TurnKey(1, "Turn the tool anticlockwise") { l.step(5.0) } }; Box(Modifier.align(Alignment.TopEnd).padding(end = SIDE)) { TurnKey(-1, "Turn the tool clockwise") { l.step(-5.0) } } } }) { v, pen ->
        val h = v.hole(); if (!l.onPoint) corner(v, c); tool(v, pen, l.turn, h, l.r, skin = skin, strip = true)
        // The plastic is clear: the corner shows through it, thin enough to leave the numbers their place. Short arms are run on with a ruler, so that they reach the marks.
        longer(v, c, l.r + 14); if (l.onPoint) over(v, c, l.r) else corner(v, c, Hue.ink.copy(alpha = 0.72f), 2.2f)
        if (on) grip(v.on(h), l.turn + 90, bead)
        l.part?.let { p -> drawCircle(Hue.you, 15 * v.u, if (p == "hole") h else h + l.edge() * v.u, style = Stroke(2.6f * v.u, pathEffect = dashed(4 * v.u, 3 * v.u))); drawCircle(Hue.you, 17 * v.u, v.c, style = Stroke(2 * v.u)) }
        front(v, pen) } }

// ------------------------------------------------------------------------------------------------ an arm that is drawn

/** The arm that is given, and one that follows the finger. [aim] is the direction it was drawn in, null before that. */
@Composable
internal fun SwingScene(q: DrawIt, aim: Double?, on: Boolean, onAim: (Double) -> Unit, front: DrawScope.(View, Pen) -> Unit = { _, _ -> }) { val c = q.c
    Scene("One arm of a corner. ${if (q.eye) "Draw the other from its point." else "A tool lies on it."}", fit = if (q.eye) null else half(q.tool.turn).and(q.arm, 160.0, 14f).wider(12f), onDown = { v, at -> if (on && v.far(at) > 18) { onAim(v.deg(at)); true } else false }, onMove = { v, at, _ -> if (on && v.far(at) > 18) onAim(v.deg(at)) }) { v, pen ->
        if (!q.eye) tool(v, pen, q.tool.turn, strip = true, alpha = 0.95f)
        fun line(deg: Double, len: Double, color: Color) = if (q.eye || norm(deg - q.tool.turn + 0.5) > 181) arm(v, deg, len, color) else sight(v, deg, len, on = color)
        line(q.arm, 150.0, Hue.ink); if (aim != null) { val len = min(146.0, v.free(aim)); line(aim, len, Hue.you); if (on) drawCircle(Hue.you, 8 * v.u, v.at(aim, len)) } else { for (k in 0..2) drawCircle(Hue.you.copy(alpha = 0.7f - 0.2f * k), 3 * v.u, v.at(q.arm + 90 * q.way, 18.0 + 12 * k)) }
        drawCircle(Hue.ink, 5.2f * v.u, v.c); front(v, pen) } }

// ------------------------------------------------------------------------------------------------ one question of any family

/** The question in words. At depth 1 it is about how wide something looks, from depth 3 it speaks in letters. */
internal fun words(q: Ask3, depth: Int, real: Real? = null): String = when (q) {
    is SayIt -> if (real != null) real.ask + (if (depth <= 1) " Slide along the strip." else " Say it in degrees.") else if (depth >= 3) "No tool. About how big is ∠AOB?" else if (depth == 2) "No tool this time. How many degrees?" else "How wide is this corner? Slide along the strip."
    is ReadTool -> if (q.bare) "This tool has no numbers, only a mark every '15°'. How wide is the corner?" else if (depth >= 3) "Read ∠AOB off the tool." else "How wide is the corner?"
    is LayTool -> if (depth >= 3) "Lay the tool on ∠AOB and measure it." else "Pull the tool onto the corner, and turn it. How wide is the corner?"
    is GapRead -> if (q.second != null) "The broken tool is laid down 'twice', side by side. How wide is the whole corner?" else if (depth >= 3) "The tool lies crooked. ∠AOB = ?" else "The tool lies crooked. How wide is the corner?"
    is DrawIt -> if (q.eye) "Draw a corner of '${q.c.t}°' by eye. Pull the second arm out of the point." else "Draw a corner of '${q.c.t}°'. Pull the second arm out of the point."
    is ShareCorner -> if (!q.drawn) (if (q.missing == null) "How far is the gate open now?" else "How big was the 'other' push?") else if (q.missing == null) "How wide are they 'together'?" else "The whole corner is '${q.whole}°'. How wide is the part with no number?"
    is Overlap -> if (!q.drawn) (if (q.askWhole) "How wide is everything they see?" else "How wide is the part that 'both' see?") else if (q.askWhole) "Two corners lie partly over each other. How wide is the 'whole'?" else "Two corners lie partly over each other. How wide is the part they 'share'?"
    is TwoTools -> "The small fan says '${q.c.t}°'. What will a fan say that is ${if (q.k == 2.0) "twice" else "one and a half times"} as long?"
    is PieceDraw -> "Draw a corner of '${q.truth}°' with the broken tool."
    is Layers -> "A page corner is folded into '${q.n}' equal layers. How wide is it now?"
}
private val COUNT = listOf("One", "Two", "Three", "Four")
/** "40°, 30° and 20°" */
private fun listed(xs: List<Int>) = if (xs.size == 1) "${xs[0]}°" else xs.dropLast(1).joinToString(", ") { "$it°" } + " and ${xs.last()}°"
/** The same without a picture: something that really turns, or two cameras on one pole. Only what is known; the question stands below. */
internal fun story(q: Ask3): String = when (q) {
    is ShareCorner -> if (q.missing == null) "A gate opens ${q.parts[0]}°, then " + q.parts.drop(1).joinToString(", then ") { "$it° more" } + "." else "${COUNT[q.parts.size - 1]} pushes opened a gate ${q.whole}°. ${COUNT[q.shown.size - 1]} of them ${if (q.shown.size == 1) "was" else "were"} ${listed(q.shown)}."
    is Overlap -> "One camera on a pole sees ${q.a}°, another sees ${q.b}°. " + if (q.askWhole) "${q.shared}° in the middle is seen by both." else "Together they cover ${q.w}°."
    else -> "" }

/** What the scene shows once the answer is in. Never a verdict: what the answer would mean, and what is there. */
internal fun after(q: Ask3, n: Int, ok: Boolean): String { val t = q.truth
    // An answer can be good enough for this learner's eye and still be plainly off. Then nothing calls it close.
    if (q.byEye) return if (q is DrawIt) (if (n == t) "Exactly $t°. What an eye!" else if (ok && close(n, t)) "You drew $n°. That is close to $t°." else "You drew $n°. The fan opens $t°.") else if (n == t) "$t° it is. What an eye!" else if (ok && close(n, t)) "You said $n°, and it is $t°. That is a good eye." else "$n° is the dashed line. The corner stops at $t°."
    if (ok && n != t) return if (q is DrawIt) "You drew $n°. That is as good as $t°." else "You read $n°, and the fan says $t°. That is close enough."
    if (ok) return when (q) { is GapRead -> if (q.second != null) "Two parts side by side add up: $t°." else "Yes: the gap between the two readings is $t°."; is Overlap -> if (q.askWhole) "Yes. The shared part is counted once: $t°." else "Yes: $t° got counted twice."; is TwoTools -> "Yes. Longer slats, but not more of them."; is ReadTool -> if (q.bare) "Yes: ${t / 15} gaps of 15° fill it." else "Yes, $t° fills it."; is DrawIt -> "Yes, that is $t°."; else -> "Yes, $t° fills it." }
    return when (q.slip(n)) {
        Bug.OTHER -> if (q is GapRead) "One number came from each row. On 'one' row the gap is $t°." else if (q is DrawIt) "Your arm is ${if (n == 180 - t) "at" else "near"} $t on the 'other' row. This corner is $n° wide." else if (n == 180 - t) "$n° fills the 'empty' side. The corner itself is $t°." else "About $n° fills the 'empty' side. The corner itself is $t°."
        Bug.TEN -> if (q is DrawIt) "That is $n°. The row starts at '0', so $t° is one slat further." else "The row starts at '0', not at 10. The fan stops at $t°."
        Bug.TENS -> "$n is only the nearest printed number. The small marks say $t°."
        Bug.MARKS -> "That counts the lines. Count the 'gaps' between them: ${t / 15}, so $t°."
        Bug.EDGE -> "The 'hole' belongs on the point, not the plastic edge. Then it says $t°."
        Bug.END -> if (q is GapRead && q.second != null) "Those are only the marks where the parts end. Each part is a 'gap': $t° in all." else "$n° is only where one arm is. The gap between the arms is $t°."
        Bug.BIG -> "A longer fan has longer slats, not more of them. It says $t° too."
        Bug.ADDS -> if (q is ShareCorner) "$n° is wider than the whole corner. The other parts have to come off: $t°." else if (q is Overlap && q.askWhole) "$n° counts the shared part twice. The whole is $t°." else "$n° is everything added up. The part counted twice is $t°."
        else -> if (q is DrawIt) "You drew $n°. The fan opens $t°." else if (q is Overlap) (if (q.askWhole) "Count the shared part 'once'. Then the whole is $t°." else "The part inside 'both' corners is $t°.") else if (q is TwoTools) "The corner did not change, so it still says $t°." else if (q is ShareCorner) (if (q.missing == null) "$n° is the dashed line. Together they reach $t°." else "$n° is the dashed line. The part itself is $t°.") else if (n > 180) "$n° is more than half a turn. The fan stops at $t°." else "$n° is the dashed line. The fan stops at $t°." } }
/** The sum behind the answer, where there is one. */
internal fun sum(q: Ask3): String = when (q) {
    is GapRead -> if (q.second != null) "${q.one.t}° + ${q.second.t}° = ${q.truth}°" else takeAway(q.one.r1, q.one.r2)
    is ShareCorner -> if (q.missing == null) q.parts.joinToString(" + ") { "$it°" } + " = ${q.whole}°" else "${q.whole}° − " + q.shown.joinToString(" − ") { "$it°" } + " = ${q.truth}°"
    is Overlap -> if (q.askWhole) "${q.a}° + ${q.b}° − ${q.shared}° = ${q.w}°" else "${q.a}° + ${q.b}° − ${q.w}° = ${q.shared}°"
    is ReadTool -> if (q.bare) "${q.truth / 15} × 15° = ${q.truth}°" else inSlats(q.truth)
    is TwoTools -> "∠ stays ${q.truth}°"
    else -> inSlats(q.truth) }
private fun nudges(q: Ask3): List<String> = when (q) {
    is SayIt -> listOf("Is it narrower or wider than the corner of a page?", "Picture 'half' a page corner. Is it more, or less?")
    is GapRead -> listOf("What does each arm read, on 'one' row?", "If the tool turned a little, what would stay the same?")
    is Overlap -> listOf("Which slices lie inside both? Are any counted twice?")
    is ShareCorner -> listOf("Can a part be wider than the whole?")
    is LayTool -> listOf("Is the tool's 'hole' on the point?", "Which arm is on zero? Follow the row that starts there.")
    is TwoTools -> listOf("Does the corner change when the fan is longer?")
    else -> listOf("Which arm is on zero? Follow the row that starts there.", "Is the corner narrower or wider than a page corner? Which number agrees?") }

private val PART = listOf(Color(0xFFFFB199), Color(0xFFA9DDD3), Color(0xFFFFD98A), Color(0xFFCDB9F2))

/**
 * One question, no teaching: the learner does it, then a fan shows what is there. Reports exactly one answer. While teaching or mending (not when asked cold) a small key
 * offers a nudge. [posed]: let the app choose how the figure sits. [light]: the ground is dark, so the words are chalk and the figure lies on a sheet of paper.
 */
@Composable
internal fun AskOne(stage: Stage, p: Ask3, go: String, posed: Boolean = true, ground: Brush = Hue.ground, skin: Skin = Skin.GLASS, light: Boolean = false, onDone: (Boolean) -> Unit) {
    val real = remember(p) { if (p is SayIt && posed && stage.rng.nextInt(3) > 0) Real.fits(p.c.t, stage.world, stage.rng) else null }
    val q = remember(p) { if (real != null) SayIt(real.corner((p as SayIt).c.t, stage.pose().tilt * (if (stage.rng.nextBoolean()) 24 else -24))) else if (posed && p.corner != null) p.sat(stage.pose(), stage.rng) else p }
    var said by remember(p) { mutableStateOf<Int?>(null) }; var ok by remember(p) { mutableStateOf(false) }; var typed by remember(p) { mutableStateOf("") }; var open by remember(p) { mutableIntStateOf(0) }; val show = rememberGlide(0.0, p); val slide = rememberGlide(0.0, p)
    var aim by remember(p) { mutableStateOf<Double?>(null) }; val loose = remember(p) { if (q is LayTool) Loose.start(q.c, q.c.t) else null }; val tips = remember(p) { nudges(q) }; val helps = stage.mode == Mode.TEACH || stage.mode == Mode.REPAIR
    LaunchedEffect(p) { stage.asked() }; var asked by remember(p) { mutableStateOf(q) }
    fun commit(n: Int) { if (said != null) return; said = n; val q = if (q is LayTool) q.copy(hole = loose!!.onPoint).also { asked = it } else q; ok = if (q.byEye) stage.estimated(Sense.ANGLE, n.toDouble(), q.truth.toDouble()) else abs(n - q.truth) <= q.within
        stage.answered(q, q.told(n), ok, hints = open, look = q.corner?.look(q.others), stage = q.need, turned = q.turned); show.to(1.0, 1300); if (q is GapRead && q.second != null) slide.to(1.0, 700); if (q is LayTool) loose!!.let { it.at = Offset.Zero; it.turnTo(q.c.from) } }
    val n = said; val c = q.corner; val lettered = stage.depth >= 3 && real == null
    val say = if (n != null) after(asked, n, ok) else if (open > 0) tips[open - 1] else words(q, stage.depth, real)
    val top: (@Composable () -> Unit)? = if (q is SayIt) ({ Strip(if (n == null) typed.toIntOrNull() else n, if (n == null) null else q.truth, onSay = if (n == null) ({ typed = "$it" }) else null) }) else null
    Page(say, ground, light = light, side = if (light) SIDE else 0.dp, top = top, line = if (n != null && q !is SayIt) sum(q) else if (q is SayIt || q is DrawIt) "" else null, pad = {
        if (q is SayIt) Keys { Go(if (n == null) "This wide" else go, n != null || (typed.toIntOrNull() ?: 0) > 0) { if (n == null) typed.toIntOrNull()?.let(::commit) else onDone(ok) } }
        else if (q is DrawIt) Keys { if (n == null) { val size = aim?.let { apart(it, q.arm).roundToInt() } ?: 0; val side = aim?.let { if (stepFrom(q.arm, it) < 0) -1 else 1 } ?: q.way
            Step("−1", "Close by 1 degree", size > 1) { aim = q.arm + side * (size - 1) }; Step("+1", "Open by 1 degree", size < 180) { aim = q.arm + side * (size + 1) }; Step("+10", "Open by 10 degrees", size <= 170) { aim = q.arm + side * (size + 10) }; Go("Like this", size >= 3) { commit(size) } } else Go(go) { onDone(ok) } }
        else if (n == null) NumberPad(typed, { typed = it }, light = light) { commit(it) }
        // The strip and the button take the place of the keys, so the scene keeps its size.
        else { Column(Modifier.fillMaxWidth().heightIn(min = 131.dp), Arrangement.SpaceBetween, Alignment.CenterHorizontally) { Strip(n, q.truth); Keys { Go(go) { onDone(ok) } } } } }) {
        val k = show.v; if (light && !(n == null && c == null)) Box(Modifier.fillMaxSize().background(Hue.cream, RoundedCornerShape(8.dp)))
        /** The answer as a dashed arm. It goes over a tool, so that its word can be read. */
        fun DrawScope.yours(v: View, pen: Pen, from: Double, way: Int = 1, len: Double = 126.0) { if (n != null && abs(n - q.truth) > 1) guessArm(v, pen, from + way * n, len, "you: $n°") }
        /** The fan that shows the truth. */
        fun DrawScope.truth(v: View, pen: Pen, from: Double, way: Int = 1, r: Double = 82.0) { if (n != null) fan(v, pen, from, q.truth * k, way, r = r, numbers = false, pleats = if (k >= 1) 1f else 0f) }
        /** Room for the dashed arm of the answer, once there is one. */
        fun Fit.told(from: Double, way: Int = 1) = if (n == null || abs(n - q.truth) <= 1) this else and(from + way * n, 150.0, 26f)
        when (q) {
            is SayIt -> Scene("${real?.thing ?: "A corner"} that is open", fit = (real?.fit(q.c) ?: reach(q.c.from, q.c.t.toDouble(), 152.0, 22f)).let { f -> if (n == null) f else f.and(q.c.from + n, 150.0, 24f) }) { v, pen -> if (real != null) real(v, real, q.c) else if (n == null) slice(v, q.c.from, q.c.t.toDouble(), 46.0, Hue.slat.copy(alpha = 0.35f)); truth(v, pen, q.c.from, r = 118.0); yours(v, pen, q.c.from); if (n != null) longer(v, q.c, 128.0); if (n != null || real == null) corner(v, q.c); if (lettered) letters(v, pen, q.c) }
            is ReadTool -> { val zero = if (q.leftZero) q.c.end else q.c.from; val way = if (q.leftZero) -1 else 1; Scene(readingSays(q), fit = seen(q.tool.turn, q.c).told(zero, way)) { v, pen -> val long = q.c.copy(a = 152, b = 152); tool(v, pen, q.tool.turn, step = if (q.bare) 15 else 1, skin = skin); truth(v, pen, zero, way); over(v, long); yours(v, pen, zero, way, 138.0); if (lettered) letters(v, pen, q.c.copy(a = 152, b = 152)) } }
            is LayTool -> LooseScene(loose!!, n == null, skin) { v, pen -> truth(v, pen, q.c.from, r = 74.0); if (n != null) over(v, q.c, loose.r); yours(v, pen, q.c.from, len = 134.0); if (lettered) letters(v, pen, q.c.copy(a = maxOf(q.c.a, 146), b = maxOf(q.c.b, 146))) }
            is GapRead -> Scene(gapSays(q), fit = q.tool2.let { two -> if (two == null) seen(q.tool.turn, q.c) else reach(q.c.from, q.c.t.toDouble(), 156.0) + reach(q.tool.turn + 28, 100.0, RIM, 6f) + reach(two.turn + 28, 100.0, RIM, 6f) }.told(q.c.from)) { v, pen -> val long = q.c.copy(a = 152, b = 152); val two = q.tool2
                if (two == null) { tool(v, pen, q.tool.turn, skin = skin); truth(v, pen, q.c.from); over(v, long) }
                else { val m = q.c.from + q.one.t; val then = slide.f > 0.5f; corner(v, long); tool(v, pen, q.tool.turn, lo = PIECE_LO, hi = PIECE_HI, skin = Skin.BRASS, alpha = if (then) 0.16f else 1f); if (then) tool(v, pen, two.turn, lo = PIECE_LO, hi = PIECE_HI, skin = Skin.BRASS)
                    // Only the arm that lies under the piece is drawn over it. The dashed line is where one laying ends and the next begins.
                    truth(v, pen, q.c.from); arm(v, m, RIM - 47, Hue.you, 2.6f, dash = true); arm(v, m, RIM, Hue.you, 1.4f, from = RIM - 47); arm(v, m, 152.0, Hue.you, 2.6f, dash = true, from = RIM + 5); if (then) sight(v, long.end, 152.0) else sight(v, long.from, 152.0); if (n != null) sight(v, long.from, 152.0)
                    if (n != null && k >= 1) { label(pen, "${q.one.t}°", v.at(q.c.from + q.one.t / 2.0, 52.0), 13 * v.u, Hue.ink); label(pen, "${q.second!!.t}°", v.at(m + q.second.t / 2.0, 52.0), 13 * v.u, Hue.ink) } }
                yours(v, pen, q.c.from, len = 138.0); if (lettered) letters(v, pen, q.c.copy(a = 152, b = 152)) }
            is DrawIt -> SwingScene(q, aim, n == null, { aim = it }) { v, pen -> if (n != null) { val mine = aim!!; val side = if (stepFrom(q.arm, mine) < 0) -1 else 1; fan(v, pen, q.arm, q.truth * k, side, r = 82.0, numbers = false, pleats = if (k >= 1) 1f else 0f); if (q.eye) arm(v, q.arm, 150.0) else sight(v, q.arm, 150.0); arm(v, mine, 82.0, Hue.you); label(pen, "you: $n°", v.keep(v.at(mine, 158.0), 34f), 13 * v.u, Hue.you) } }
            is ShareCorner -> if (!q.drawn && n == null) Note(story(q)) else { val b = c ?: Corner(q.whole, (180 - q.whole) / 2.0, 128, 128); Scene("Corners side by side, ${q.parts.mapIndexed { i, x -> if (i == q.missing) "one unknown" else "$x degrees" }.joinToString(", ")}" + (if (q.missing != null) ". The whole is ${q.whole} degrees." else ""), fit = reach(b.from, b.t.toDouble(), 146.0, 18f).told(b.from + q.guessFrom(n ?: 0))) { v, pen -> val off = n != null && abs(n - q.truth) > 1; parts(v, pen, b, q, n != null, if (off) b.from + q.guessFrom(n!!) + n else null); if (off) { val start = b.from + q.guessFrom(n!!); bow(v, start, n.toDouble(), 121.0, Hue.you, 2f, dash = true); guessArm(v, pen, start + n, 126.0, "you: $n°") } } }
            is Overlap -> if (!q.drawn && n == null) Note(story(q)) else { val b = c ?: Corner(q.w, (180 - q.w) / 2.0, 128, 128); Scene("Two corners partly over each other, ${q.a} degrees and ${q.b} degrees. " + (if (q.askWhole) "They share ${q.shared} degrees." else "Together they cover ${q.w} degrees."), fit = reach(b.from, b.t.toDouble(), 146.0, 16f)) { v, pen -> lapped(v, pen, b, q, n != null, k) } }
            is TwoTools -> Scene("A small fan of ${q.c.t} degrees in a corner", fit = reach(q.c.from, q.c.t.toDouble(), 152.0, 18f)) { v, pen -> val small = 132 / q.k; corner(v, q.c); if (n != null) fan(v, pen, q.c.from, q.c.t * k, r = 132.0, numbers = false); fan(v, pen, q.c.from, q.c.t.toDouble(), r = small, numbers = false, alpha = if (n == null) 1f else 0.9f); if (n == null) bow(v, q.c.from, q.c.t.toDouble(), 132.0, Hue.soft, 2f, dash = true); corner(v, q.c); label(pen, "${q.c.t}°", v.at(q.c.from + q.c.t / 2.0, small * 0.62), 14 * v.u, Hue.ink); label(pen, if (n == null) "?" else "${q.c.t}°", v.at(q.c.from + q.c.t / 2.0, 146.0), 15 * v.u, Hue.you) }
            is PieceDraw, is Layers -> Unit // these two live only in their own way in, with a scene of their own
        }
        if (q is GapRead && q.second != null && n == null) Box(Modifier.align(Alignment.TopCenter)) { Slip(if (slide.v < 0.5) "See the second part" else "See the first part") { slide.set(if (slide.v < 0.5) 1.0 else 0.0) } }
        if (helps && n == null && open < tips.size && q !is LayTool) Box(Modifier.align(Alignment.TopEnd).padding(end = SIDE)) { Step("?", "Give me a nudge") { open++ } }
        else if (helps && n == null && open < tips.size) Box(Modifier.align(Alignment.BottomEnd).padding(end = SIDE)) { Step("?", "Give me a nudge") { open++ } } } }

private fun readingSays(q: ReadTool) = if (q.bare) "A tool without numbers, with a line every 15 degrees. One arm lies on the first line, the other on line ${q.truth / 15 + 1}." else { val on = if (q.leftZero) q.c.from else q.c.end; "A tool on a corner. One arm lies on 0 of the ${if (q.leftZero) "inner" else "outer"} row. The other crosses ${q.tool.first(on).roundToInt()} on the outer row and ${q.tool.second(on).roundToInt()} on the inner row." }
private fun gapSays(q: GapRead) = if (q.second != null) "A broken tool, laid down twice. The first part goes from ${q.one.r1} to ${q.one.r2}, the second from ${q.second.r1} to ${q.second.r2}." else "A tool lies crooked on a corner. The arms cross ${q.one.r1} and ${q.one.r2} on the outer row, ${180 - q.one.r1} and ${180 - q.one.r2} on the inner row."
/** Room for a half-round tool and the arms that come out under it. */
private fun seen(turn: Double, c: Corner) = half(turn).and(c.from, 148.0, 24f).and(c.end, 148.0, 24f)
/** Words on a sheet of paper, for a question with nothing to look at. */
@Composable
internal fun BoxScope.Note(text: String) = Box(Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 20.dp).background(Hue.cream, RoundedCornerShape(6.dp)).padding(horizontal = 20.dp, vertical = 26.dp), Alignment.Center) { Say(text, style = sans(20.sp, Hue.ink, FontWeight.SemiBold, TextAlign.Center), glow = Hue.second) }

/** Degrees from the first arm to where a guess of [n] is laid in. A guess for a missing part goes where that part is; one that is wider than the whole goes in at the first arm, so that it can be seen to stick out. */
internal fun ShareCorner.guessFrom(n: Int) = if (missing == null || n > whole) 0 else parts.take(missing).sum()
/** Corners side by side, each with its number, except the one that is asked for. [guess] is where someone's answer ends; the number of the whole keeps out of its way. */
private fun DrawScope.parts(v: View, pen: Pen, c: Corner, q: ShareCorner, told: Boolean, guess: Double? = null) { val mid = c.from + c.t / 2.0; val name = if (guess != null && apart(guess, mid) < 26) mid + (if (stepFrom(mid, guess) > 0) -26 else 26) else mid; var at = c.from
    q.parts.forEachIndexed { i, x -> val hidden = i == q.missing; if (hidden && !told) slice(v, at, x.toDouble(), 112.0, Color(0x14000000)) else slice(v, at, x.toDouble(), 112.0, PART[i % PART.size]); at += x }
    corner(v, c); at = c.from; q.parts.forEachIndexed { i, x -> if (i > 0) arm(v, at, 128.0, w = 3.4f); val hidden = i == q.missing; label(pen, if (hidden && !told) "?" else "$x°", v.at(at + x / 2.0, if (x < 24) 98.0 else 80.0), 15 * v.u, if (hidden) Hue.you else Hue.ink); at += x }
    if (q.missing != null || told) { bow(v, c.from, c.t.toDouble(), 134.0, Hue.second, 2f); label(pen, "${q.whole}°", v.keep(v.at(name, 148.0)), 15 * v.u, Hue.second) } else label(pen, "?", v.keep(v.at(c.from + c.t / 2.0, 146.0)), 15 * v.u, Hue.you) }
/** Two corners over each other. Each keeps its own arc, so that the shared part can be seen under both. */
private fun DrawScope.lapped(v: View, pen: Pen, c: Corner, q: Overlap, told: Boolean, k: Double) { val b0 = c.end - q.b
    slice(v, c.from, q.a.toDouble(), 100.0, PART[0].copy(alpha = 0.75f)); slice(v, b0, q.b.toDouble(), 118.0, PART[1].copy(alpha = 0.75f)); if (told) fan(v, pen, b0, q.shared * k, r = 100.0, numbers = false, rivet = false)
    corner(v, c); arm(v, c.from + q.a, 104.0, w = 3f); arm(v, b0, 122.0, w = 3f)
    bow(v, c.from, q.a.toDouble(), 128.0, Hue.slatDeep, 3f); bow(v, b0, q.b.toDouble(), 140.0, Color(0xFF2E9E8F), 3f)
    label(pen, "${q.a}°", v.keep(v.at(c.from + (q.w - q.b) / 2.0, 128.0)), 14 * v.u, Hue.second); label(pen, "${q.b}°", v.keep(v.at(c.end - (q.w - q.a) / 2.0, 140.0)), 14 * v.u, Color(0xFF14695E))
    val mid = b0 + q.shared / 2.0; if (q.askWhole || told) label(pen, "${q.shared}°", v.at(mid, 78.0), 14 * v.u, Hue.ink) else label(pen, "?", v.at(mid, 78.0), 15 * v.u, Hue.you)
    bow(v, c.from, c.t.toDouble(), 44.0, Hue.ink, 2f); label(pen, if (q.askWhole && !told) "?" else "${q.w}°", v.at(c.from + c.t / 2.0, 44.0), 13 * v.u, if (q.askWhole) Hue.you else Hue.ink) }
