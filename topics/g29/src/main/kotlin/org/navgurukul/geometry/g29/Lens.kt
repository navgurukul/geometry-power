package org.navgurukul.geometry.g29

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes

// Way 3. A watchmaker's bench: slide a wire against a wheel until the eye is content, then look through the lens. Later: turn the wire about one spot until its nearest spot is that spot.

private enum class E { SLIDE, SAY, LENS, FINE, THREE, TILT, FOOT, OUT, TURN, STRIPS }
/** The spoke of the wheel on the bench, in millimetres. */
private const val MM = 5.0

@Composable
internal fun LensWay(stage: Stage) { var ask by remember { mutableStateOf(false) }
    if (ask) { val q = remember { when { stage.depth <= 1 -> Make.meets(stage.rng, stage.world, true, true, true); stage.depth == 2 -> Make.meets(stage.rng, stage.world, false, true, true); stage.depth == 3 -> Make.square(stage.rng, Task.Part.CHORD, false, stage.world); else -> Make.proof(stage.rng, Chase.Kind.ARC_SPOKE) } }; AskView(stage, q) { stage.done(Keep.lens(stage.depth)) } } else Bench(stage) { ask = true } }

/** How many times the lens enlarges, so that both beads (or the gap) can be seen and fill it well. [mm] is one millimetre on the bench, [room] half the lens, both in pixels. */
internal fun power(d: Double, r: Double, mm: Float, room: Float): Double { val half = Wire.inside(d, r) / 2; val want = if (d < r) room * 0.85 / (max(half, 0.02) * mm) else room * 0.30 / (max(d - r, 0.02) * mm); return listOf(20.0, 10.0, 5.0, 2.0).firstOrNull { it <= want } ?: 1.0 }

@Composable
private fun Bench(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val still = stage.still; val depth = stage.depth
    val steps = remember { when { depth <= 1 -> listOf(E.SLIDE, E.LENS, E.FINE, E.THREE); depth == 2 -> listOf(E.SAY, E.LENS, E.FINE, E.THREE); depth == 3 -> listOf(E.FOOT, E.OUT, E.TURN); else -> listOf(E.TILT, E.FOOT, E.STRIPS) } }
    var nth by remember { mutableIntStateOf(0) }; val step = steps[nth]; val look = remember { stage.pose() }
    val turn = remember { (if (look.tilt < 0.2) 0.0 else (8 + stage.rng.nextInt(20)) * (if (stage.rng.nextBoolean()) 1 else -1).toDouble()) + if (look.upsideDown > 0.5) 180 else 0 }; val side = remember { if (stage.rng.nextBoolean()) 1 else -1 }
    var off by remember { mutableDoubleStateOf(if (depth == 2) 4.9 else 7.4) }; var moved by remember { mutableStateOf(false) }; var held by remember { mutableStateOf(false) }; var eye by remember { mutableDoubleStateOf(0.0) }; var said by remember { mutableIntStateOf(-1) }
    var found by remember { mutableStateOf(setOf<Int>()) }; var note by remember { mutableStateOf<String?>(null) }
    // The wire through T: [lean] degrees from square; [foot]: where the thread hangs, millimetres along the wire from T.
    val slant = remember { side * (17.0 + stage.rng.nextInt(9)) }; var lean by remember { mutableDoubleStateOf(if (depth >= 4) 0.0 else slant) }; var foot by remember { mutableDoubleStateOf(0.0) }; var hung by remember { mutableStateOf(false) }; var out by remember { mutableStateOf(false) }; var strips by remember { mutableStateOf(listOf<Int>()) }
    val best = Wire.foot(lean, MM); val short = MM * cos(lean * PI / 180); val order = remember { (0..3).shuffled(stage.rng).let { if (it == listOf(0, 1, 2, 3)) listOf(2, 0, 3, 1) else it } }
    val zoom by rememberRun(nth.takeIf { step == E.LENS || step == E.FINE }, still || step == E.FINE, 900); val time by rememberFrames(!still, awake) { }
    val n = Wire.meets(off, MM, 0.004); val gap = nice(abs(off - MM), 2)
    val ended = when (step) { E.SLIDE -> moved; E.SAY -> said >= 0; E.LENS -> zoom >= 1f; E.FINE -> n == 1; E.THREE -> found.size == 3; E.TILT -> abs(lean) >= TILTED; E.FOOT -> hung; E.OUT -> out; E.TURN -> abs(lean) < 0.01; E.STRIPS -> strips.size == 4 }
    fun set(v: Double) { off = v; if (step == E.THREE) { val m = Wire.meets(v, MM, 0.004); if (m !in found) { found = found + m; if (found.size == 3) sound.good() else sound.pop() } } }
    fun next() { note = null; if (step == E.SLIDE) { eye = off; stage.estimated(Sense.LENGTH, off, MM) }; if (nth == steps.lastIndex) onDone() else { nth++; if (steps[nth] == E.THREE) found = setOf(1) } }
    fun hang(f: Double) { val over = (foot - best) * (f - best) < 0; foot = f; if (step == E.FOOT && !hung && (over || abs(f - best) < 0.12)) { foot = best; hung = true; buzz(); sound.good() } }
    fun swing(l: Double) { val v = if (abs(l) < 1.2 || lean * l < 0) 0.0 else l.coerceIn(-40.0, 40.0); if (v == 0.0 && lean != 0.0) { buzz(); sound.good() }; lean = v; foot = Wire.foot(v, MM) }
    fun tilt(l: Double) { val was = abs(lean) >= TILTED; lean = l.coerceIn(-26.0, 26.0); if (!was && abs(lean) >= TILTED) { buzz(); sound.good() } }
    val beads = when { off > MM -> "A gap: it 'misses'"; off < MM -> "'Two' beads: it cuts"; else -> "'One' bead: it touches" }
    val words = note ?: when (step) {
        E.SLIDE -> if (!moved) "Slide the p'wire' up to the wheel until it 'just touches'." else "Happy with it? Then put the 'lens' on it."
        E.SAY -> "The p'wire' passes 4.9 mm from the middle. What does it do?"
        E.LENS -> if (!ended) "Closer…" else if (step == E.LENS && depth == 2) (if (said == 2) "Yes, it 'cuts': 'two' beads, ${nice(Wire.inside(off, MM))} mm apart." else "Look: 'two' beads, ${nice(Wire.inside(off, MM))} mm apart. So it 'cuts'.") else if (n == 1) "One bead. Your eye and the lens agree!" else if (off < MM) "'Two' beads! The wire goes in, $gap mm too deep." else if (off - MM <= 0.25) "A 'gap' of $gap mm. Your eye was close, but it does not touch." else "A 'gap' of $gap mm. The wire does not touch yet."
        E.FINE -> if (!ended) "Turn the fine screw until there is only 'one' bead." else "'One' bead. Now it touches, and nothing goes in."
        E.THREE -> if (found.size < 3) (if (found.size == 1) "The r'thread' is the 'shortest' way. Move the wire: what else can it do?" else "$beads. One more way is 'missing'.") else "'Shorter' than a spoke cuts, 'longer' misses. Just as long 'touches'."
        E.TILT -> if (lean == 0.0) "This wire just touches at T. 'Turn' it a little about T: what happens?" else if (!ended) "A 'second' bead! Turn it a bit more." else "Even the smallest slant 'cuts' the wheel. Why is that?"
        E.FOOT -> if (!hung) (if (depth >= 4) "'Slide' the r'thread' from T to the wire's 'nearest' spot." else "This wire is 'slanted' at T. Slide the r'thread' to its 'nearest' spot.") else "${nice(short)} mm: 'nearer' than T, less than a r'spoke'. So this spot is 'inside'."
        E.OUT -> if (!out) "In at T, and inside here. Where does the wire come 'out'? 'Tap' the place." else "So it 'cuts'. A slanting wire through T can never just touch."
        E.TURN -> if (!ended) "'Turn' the wire about T until its nearest spot is T 'itself'." else "Only now does it just touch: q'square' to the r'spoke'."
        E.STRIPS -> if (!ended) "Why must a touching line be q'square'? 'Tap' the strips in order." else "No slant works. So a line that just touches is q'square' to the spoke." }
    Place(words, { Leather() }, light = true, high = if (step == E.STRIPS) 330 else 134, pad = { when (step) {
        E.SLIDE -> { Reach { Pick("−", says = "Push the wire in a little") { set(max(4.3, off - (if (off > 5.6) 0.5 else 0.1))); moved = off < 6.0 }; Pick("+", says = "Pull the wire out a little") { set(min(7.4, off + 0.1)); moved = off < 6.0 } }; Go("Take the lens", ended) { next() } }
        E.SAY -> { Reach { for ((m, w) in listOf(0 to "Misses", 1 to "Touches", 2 to "Cuts")) Pick(w, on = said == m, icon = beadIcon(m)) { said = m; sound.pop() } }; Go("Take the lens", ended) { next() } }
        E.LENS -> Go("Go on", ended) { if (n == 1) { nth++ }; next() }
        E.FINE -> { if (!ended) Reach { Pick("−0.02 mm", says = "Screw in by 0.02 millimetres") { set(Math.round((off - 0.02) * 50) / 50.0); if (off == MM) { buzz(); sound.good() } }; Pick("+0.02 mm", says = "Screw out by 0.02 millimetres") { set(Math.round((off + 0.02) * 50) / 50.0); if (off == MM) { buzz(); sound.good() } } }; Go("Go on", ended) { next() } }
        E.THREE -> { if (!ended) Reach { Pick("−0.4 mm", says = "Push the wire in by 0.4 millimetres") { set(max(3.4, Math.round((off - 0.4) * 10) / 10.0)) }; Pick("+0.4 mm", says = "Pull the wire out by 0.4 millimetres") { set(min(7.0, Math.round((off + 0.4) * 10) / 10.0)) } } else Reach { for (s in listOf("4.6: cuts", "5: touches", "5.4: misses")) Sum(s, 16, true) }; Go("Go on", ended) { next() } }
        E.TILT -> { if (!ended) Reach { Pick("", says = "Turn the wire a little, anticlockwise", icon = spinIcon(1)) { tilt(lean + 5) }; Pick("", says = "Turn the wire a little, clockwise", icon = spinIcon(-1)) { tilt(lean - 5) } } else Reach { Sum("2 beads", 19, true) }; Go("Go on", ended) { next() } }
        E.FOOT -> { val w = (90 + lean + turn) * PI / 180; val flat = abs(cos(w)) > abs(sin(w)); val by = if (if (flat) cos(w) < 0 else sin(w) > 0) 0.3 else -0.3
            if (!hung) Reach { Pick(if (flat) "←" else "↑", says = "Slide the thread ${if (flat) "left" else "up"}") { hang(foot + by) }; Pick(if (flat) "→" else "↓", says = "Slide the thread ${if (flat) "right" else "down"}") { hang(foot - by) } } else Reach { Sum("${nice(short)} < 5", 19, true) }; Go("Go on", ended) { next() } }
        E.OUT -> Go("Go on", ended) { next() }
        E.TURN -> { if (!ended) Reach { Pick("", says = "Turn the wire a little, anticlockwise", icon = spinIcon(1)) { swing(lean + 5) }; Pick("", says = "Turn the wire a little, clockwise", icon = spinIcon(-1)) { swing(lean - 5) } } else Reach { Sum("OT ⟂ wire", 20, true) }; Go("Go on", ended) { next() } }
        E.STRIPS -> { for (i in order) { val at = strips.indexOf(i); Strip(STRIPS[i], if (at < 0) null else at + 1) { if (i == strips.size) { strips = strips + i; note = null; if (strips.size == 4) sound.good() else sound.pop() } else if (at < 0) { sound.thud(); note = when (strips.size) { 0 -> "Begin with what someone might 'say': the wire touches at T, at a slant."; 1 -> "First: which spot is 'nearest' to O, if not T?"; 2 -> "What does 'nearest' tell you about the two lengths?"; else -> "Now what does that mean for the wire?" } } } }; Go("Go on", ended) { next() } } } }) {
        val size = constraints.box(); val d = k.d; val slanted = step >= E.TILT
        val v = remember(size, slanted) { if (slanted) View(Offset(size.width / 2, size.height / 2) + Offset.Zero, min(size.width, size.height) / 2 / 7.2f, turn, P(1.4, 0.0)) else View(Offset(size.width / 2, size.height / 2), min(size.width, size.height) / 2 / 8.1f, turn, P(1.9, 0.0)) }
        // The wheel's middle is at (0, 0); the wire stands upright at x = off, or runs through T = (5, 0).
        val o = v.at(P.O); val tt = v.at(P(MM, 0.0)); fun along(f: Double) = P(MM, 0.0) + P.polar(f, 90 + lean)
        val grip = if (slanted) v.at(along(-side * 6.4)) else v.at(P(off, -4.2 * side)); val other = along(2 * best)
        Canvas(Modifier.fillMaxSize().testTag("bench").wakes(awake).semantics { contentDescription = when (step) { E.SLIDE -> "A wheel with a spoke of 5 millimetres, and a wire beside it"; E.SAY -> "A wheel with a spoke of 5 millimetres. The wire is 4.9 millimetres from its middle; a cloth hides the place"; E.LENS, E.FINE -> if (zoom < 1f) "The lens comes closer" else "Through the lens: ${if (n == 0) "a gap" else if (n == 1) "one bead" else "two beads"}. The wire is ${nice(off, 2)} millimetres from the middle"; E.THREE -> "The thread from the middle to the wire is ${nice(off, 2)} millimetres. The spoke is 5"; E.FOOT -> "The thread is ${nice(MM.let { along(foot).len }, 2)} millimetres long. The spoke to T is 5"; else -> "A wire through T on the wheel, ${nice(abs(lean))} degrees from square" } }
            .fingerFor(step, onDown = { q -> when (step) { E.SLIDE, E.THREE -> { held = (step == E.SLIDE || !ended) && abs(v.back(q).x - off) * v.u < 60 * d; held }; E.FINE -> { held = !ended; held }; E.FOOT -> { held = !hung && near(q, v.at(along(foot)), 60 * d); held }; E.TURN, E.TILT -> { held = (!ended || step == E.TILT) && (near(q, grip, 60 * d) || near(q, v.at(along(side * 6.4)), 60 * d)); held }; E.OUT -> !out; else -> false } },
                onMove = { q, by -> when (step) { E.SLIDE -> { val w = P.polar(1.0, turn); set((off + (by.x * w.x - by.y * w.y) / v.u).coerceIn(4.3, 7.4)); moved = off < 6.0 }; E.THREE -> { val w = P.polar(1.0, turn); val x = (off + (by.x * w.x - by.y * w.y) / v.u).coerceIn(3.4, 7.0); set(x) }
                    E.FINE -> { val w = P.polar(1.0, turn); val x = off + (by.x * w.x - by.y * w.y) / v.u / 30; if (off != MM) { val hit = (off - MM) * (x - MM) <= 0 || abs(x - MM) < 0.006; set(if (hit) MM else x.coerceIn(4.0, 6.2)); if (hit) { buzz(); sound.good() } } }
                    E.FOOT -> hang(((v.back(q) - P(MM, 0.0)) dot P.polar(1.0, 90 + lean)).coerceIn(-6.0, 6.0)); E.TURN, E.TILT -> { val a = (v.back(q) - P(MM, 0.0)).dir; val x = norm(a - 90).let { if (it > 90 && it <= 270) it - 180 else if (it > 270) it - 360 else it }; if (step == E.TILT) tilt(x) else if (lean != 0.0) swing(x) }; else -> Unit } },
                onUp = { q, _ -> held = false; if (step == E.OUT && !out) { if (near(q, v.at(other), 40 * d)) { out = true; note = null; sound.good() } else { sound.thud(); note = if (near(q, tt, 40 * d)) "That is T, where it goes 'in'. Follow the wire past the nearest spot." else "Follow the wire on through the wheel, to the 'other' side of the rim." } } })) {
            val t = time; val quiet = still || awake.asleep
            wheel(k, v, slanted); val lens = step == E.LENS || step == E.FINE
            if (!slanted) { val a = v.at(P(off, -7.6)); val b = v.at(P(off, 7.6)); if (step == E.SAY) { cloth(k, v); rod(k, o, v.at(P(3.2, 0.0)), Hue.path, 2.6f, true); tag(k, "4.9 mm", v.at(P(1.9, 0.0)) + Offset(0f, 17 * d), Hue.pathDark, 16f); val s = v.at(P.polar(MM, 128.0)); rod(k, o, s, Hue.rib, 4f); tag(k, "5 mm", mix(o, s, 0.55f), Hue.ribDark, 16f) }
                wire(k, a, b, step != E.SAY); if (step == E.SAY) { cloth(k, v) }
                if (step == E.THREE) { val s = v.at(P.polar(MM, 128.0)); rod(k, o, s, Hue.rib, 4f); tag(k, "5", mix(o, s, 0.55f), Hue.ribDark, 16f); val f = v.at(P(off, 0.0)); rod(k, o, f, Color.White, 5f); rod(k, o, f, Color(0xFFE05A1C), 3f); drawCircle(Color(0xFFE05A1C), 5 * d, f); corner(k, f, turn + 90, 90.0, Hue.squareLight, 17f, wash = 0.35f); tag(k, nice(off, 2), mix(o, f, 0.5f) + Offset(0f, 18 * d), Color(0xFF9A3506), 17f)
                    val h = Wire.inside(off, MM) / 2; if (n == 2) for (y in listOf(-h, h)) bead(k, v.at(P(off, y))) else if (n == 1) bead(k, f) }
                if (step == E.SLIDE || step == E.THREE && !ended) knob(k, grip, held, t, quiet, Hue.path)
                if (lens) loupe(k, v, off, zoom, size) }
            else { val a = v.at(along(-9.0)); val b = v.at(along(9.0)); rod(k, o, tt, Hue.rib, 4.4f); wire(k, a, b, true); val f = v.at(along(foot)); 
                if (step != E.TILT && step != E.STRIPS) { rod(k, o, f, Color.White, 5f); rod(k, o, f, Color(0xFFE05A1C), 3f); if (hung || step == E.TURN) corner(k, f, f.dirTo(o).let { it - (if (norm(f.dirTo(a) - it) < 180) 0.0 else 90.0) }, 90.0, Hue.squareLight, 17f, wash = 0.35f); if (step == E.FOOT && !hung) knob(k, f, held, t, quiet, Color(0xFFE05A1C)) else drawCircle(Color(0xFFE05A1C), 6 * d, f); if (abs(foot) > 0.3) tag(k, nice(along(foot).len, if (hung) 1 else 2), mix(o, f, 0.5f) + (f - tt) * (18 * d / max(1f, (f - tt).getDistance())), Color(0xFF9A3506), 17f) }
                if (step == E.STRIPS) { val m = v.at(along(best)); if (strips.size > 1) { rod(k, o, m, Color(0xFFE05A1C), 3f); drawCircle(Color(0xFFE05A1C), 5 * d, m); tag(k, "N", m + (m - o) * (20 * d / max(1f, (m - o).getDistance())), Color(0xFF9A3506), 16f) } }
                tag(k, "5", mix(o, tt, 0.5f) - (if (abs(foot) > 0.3) (f - tt) * (17 * d / max(1f, (f - tt).getDistance())) else Offset(0f, 17 * d)), Hue.ribDark, 16f); bead(k, tt); if (out || (step == E.TURN || step == E.TILT) && abs(lean) > 0.01 || step == E.FOOT && depth >= 4 || step == E.STRIPS && strips.size > 3) bead(k, v.at(other))
                tag(k, "T", tt + (tt - o) * (24 * d / max(1f, (tt - o).getDistance())), Hue.ink, 16f); tag(k, "O", o - (tt - o) * (19 * d / max(1f, (tt - o).getDistance())), Hue.ink, 15f); if (step == E.TURN && !ended || step == E.TILT && (!ended || held)) knob(k, grip, held, t, quiet, Hue.path) } }
        if (step == E.OUT && !out) QuietSpot("The far place where the wire meets the rim", v.at(other)) { out = true; note = null; sound.good() } } }

/** From this slant on, everyone can see that the wire cuts. */
private const val TILTED = 13.0
internal val STRIPS = listOf("Say a line touches only at T, at a slant.", "Then another spot N is nearest to O.", "So ON is shorter than the spoke OT.", "N is inside. So the line cuts after all!")

@Composable private fun Strip(text: String, nth: Int?, onClick: () -> Unit) = org.navgurukul.geometry.kit.Press(onClick, Modifier.fillMaxWidth().heightIn(min = 50.dp), color = if (nth != null) Hue.squareWash else Color(0xFFFFFBEF), shape = RoundedCornerShape(8.dp), border = if (nth != null) Hue.square else Color(0xFFCBB891), enabled = nth == null) { androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { T(nth?.toString() ?: "·", display(18.sp, if (nth != null) Hue.squareDark else Hue.ink), Modifier.width(16.dp)); T(text, sans(16.sp, Hue.ink, FontWeight.SemiBold), Modifier.weight(1f)) } }

/** A line at a ring with two, one or no beads. */
internal fun beadIcon(n: Int): DrawScope.() -> Unit = { val r = size.minDimension * 0.36f; val c = Offset(size.width / 2, size.height * 0.60f); val y = c.y - r * (if (n == 2) 0.55f else if (n == 1) 1f else 1.32f); val w = size.minDimension * 0.08f; drawCircle(Hue.steel, r, c); drawCircle(Hue.ink, r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.6f)); drawLine(Hue.path, Offset(0f, y), Offset(size.width, y), w, StrokeCap.Round)
    val x = r * 0.835f; for (q in if (n == 2) listOf(-x, x) else if (n == 1) listOf(0f) else emptyList()) { drawCircle(Color.White, w * 1.5f, Offset(c.x + q, y)); drawCircle(Hue.cut, w * 1.05f, Offset(c.x + q, y)) } }

private fun DrawScope.bead(k: Kit29, at: Offset, r: Float = 6.5f) { drawCircle(Color.White, (r + 2) * k.d, at); drawCircle(Hue.cut, r * k.d, at); drawCircle(Color.White.copy(alpha = 0.8f), r * 0.3f * k.d, at - Offset(r * 0.3f * k.d, r * 0.3f * k.d)) }
private fun DrawScope.wire(k: Kit29, a: Offset, b: Offset, strong: Boolean) { rod(k, a + Offset(1.5f * k.d, 4 * k.d), b + Offset(1.5f * k.d, 4 * k.d), Color.Black.copy(alpha = 0.3f), 4f); rod(k, a, b, Color(0xFF9CC8FF).copy(alpha = if (strong) 1f else 0.9f), 3.4f); rod(k, a, b, Hue.path, 1.8f) }
/** A brass wheel with a plain round rim: what counts is its edge. */
private fun DrawScope.wheel(k: Kit29, v: View, plain: Boolean) { val o = v.at(P.O); val r = v.px(MM); val d = k.d; drawCircle(Color.Black.copy(alpha = 0.35f), r, o + Offset(3 * d, 7 * d)); drawCircle(Color(0xFFD9A441), r, o); drawCircle(Color(0xFFF3CE7C), r * 0.985f, o, style = k.flat(2f)); drawCircle(Color(0xFFB9832B), r * 0.84f, o, style = k.flat(1.6f)); drawCircle(Color(0xFFE5B95C), r * 0.80f, o)
    if (!plain) for (i in 0..4) { val a = v.turn + 36 + i * 72; val m = o.toward(a, r * 0.52f); drawCircle(Color(0xFF4A3524), r * 0.155f, m); drawCircle(Color(0xFFB9832B), r * 0.155f, m, style = k.flat(1.6f)) }; drawCircle(Color(0xFF8C5F1C), r * 0.10f, o); drawCircle(Color(0xFFFFF3D6), 3.2f * d, o) }
/** A polishing cloth that hides where wire and wheel come close: the numbers must tell. */
private fun DrawScope.cloth(k: Kit29, v: View) { val a = v.at(P(3.4, -6.2)); val b = v.at(P(6.6, -5.6)); val c = v.at(P(6.4, 6.3)); val e = v.at(P(3.6, 5.7)); val p = k.path; p.rewind(); p.moveTo(a.x, a.y); p.lineTo(b.x, b.y); p.lineTo(c.x, c.y); p.lineTo(e.x, e.y); p.close(); drawPath(p, Color(0xFF7FA79B)); drawPath(p, Color(0xFFB9D4CB), style = k.dashed(2f)); for (i in 1..4) { val f = i / 5f; drawLine(Color(0xFF6C9488), mix(a, e, f), mix(b, c, f), 1.4f * k.d) } }
/** The lens: what lies round the wheel's nearest place to the wire, enlarged truly. [z] runs to 1 as it comes down. */
private fun DrawScope.loupe(k: Kit29, v: View, off: Double, z: Float, size: Size) { val d = k.d; val room = min(size.width, size.height) * 0.40f; val at = mix(v.at(P(MM, 0.0)), Offset(size.width / 2, size.height / 2), easy(z)); val r = room * (0.25f + 0.75f * easy(z)); val pow = 1 + (power(off, MM, v.u, room) - 1) * easy(z); val u = v.u * pow.toFloat()
    // Inside the lens (5, 0) lies in the middle.
    val q = View(at, u, v.turn, P(MM, 0.0)); val p = k.path; p.rewind(); p.addOval(androidx.compose.ui.geometry.Rect(at - Offset(r, r), Size(2 * r, 2 * r))); drawCircle(Color.Black.copy(alpha = 0.35f), r + 9 * d, at + Offset(3 * d, 8 * d)); drawLine(Color(0xFF26211F), at.toward(-52.0, r + 6 * d), at.toward(-52.0, r + 90 * d), 17 * d, StrokeCap.Round)
    drawContext.canvas.save(); drawContext.canvas.clipPath(p); drawCircle(Color(0xFFF2F6FA), r, at)
    // The rim as short chords would lie when enlarged, so its true height is worked out for every step.
    val e = k.other; val span = (r / u * 1.1).coerceAtMost(MM * 0.999); e.rewind(); for (i in 0..40) { val y = span * (i - 20) / 20; val s = q.at(P(MM - (y * y) / (MM + sqrt(max(0.0, MM * MM - y * y))), y)); if (i == 0) e.moveTo(s.x, s.y) else e.lineTo(s.x, s.y) }; val far = r / u * 2.4; val s1 = q.at(P(MM - far, span)); val s2 = q.at(P(MM - far, -span)); e.lineTo(s1.x, s1.y); e.lineTo(s2.x, s2.y); e.close(); drawPath(e, Color(0xFFE7B858)); drawPath(e, Color(0xFF8C5F1C), style = k.pen(2.4f))
    val h = r / u * 1.2; val w0 = q.at(P(off, -h)); val w1 = q.at(P(off, h)); drawLine(Hue.path, w0, w1, 4.5f * d); if (z >= 1f) { val half = Wire.inside(off, MM) / 2; if (off < MM) { val a = q.at(P(off, -half)); val b = q.at(P(off, half)); drawLine(Hue.cut, a, b, 5 * d); bead(k, a, 8f); bead(k, b, 8f) } else if (off == MM) bead(k, at, 9f) else { val a = q.at(P(MM, 0.0)); val b = q.at(P(off, 0.0)); drawLine(Hue.cut, a, b, 3 * d) } }
    drawContext.canvas.restore(); drawCircle(Color(0xFF26211F), r + 4 * d, at, style = k.flat(9f)); drawCircle(Color(0xFFD9A441), r + 8 * d, at, style = k.flat(2f)); if (z >= 1f) { val x = power(off, MM, v.u, room).toInt(); tag(k, "× $x", at.toward(135.0, r + 2 * d), Hue.ink, 16f); tag(k, if (off == MM) "5 mm" else "${nice(off, 2)} mm", at.toward(v.turn, r * 0.56f), Hue.pathDark, 16f) } }

@Composable private fun Leather() = androidx.compose.foundation.layout.Spacer(Modifier.fillMaxSize().drawWithCache { val r = Random(3); val d = density; val n = 160; val xs = FloatArray(n) { r.nextFloat() * size.width }; val ys = FloatArray(n) { r.nextFloat() * size.height }; val glow = androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0xFF5A4334), Color(0xFF2F221B)), Offset(size.width * 0.5f, size.height * 0.42f), size.maxDimension * 0.62f)
    onDrawBehind { drawRect(glow); for (i in 0 until n) drawCircle(Color.Black.copy(alpha = 0.10f), 1.7f * d, Offset(xs[i], ys[i])); drawRoundRect(Color(0xFFC49A63).copy(alpha = 0.55f), Offset(7 * d, 7 * d), Size(size.width - 14 * d, size.height - 14 * d), CornerRadius(16 * d), style = androidx.compose.ui.graphics.drawscope.Stroke(1.4f * d, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8 * d, 6 * d)))) } })
