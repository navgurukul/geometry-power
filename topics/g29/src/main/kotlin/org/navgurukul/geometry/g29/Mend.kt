package org.navgurukul.geometry.g29

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

// The experience that breaks each wrong rule. Every one lets the rule meet the thing itself, and then asks once more where the rule would show.

@Composable
internal fun Mend(stage: Stage, bug: String) { var ask by remember { mutableStateOf(false) }
    if (ask) { val q = remember { Make.forBug(stage.rng, bug, stage.world) }; AskView(stage, q) { stage.done(Keep.mend(bug)) }; return }
    val on = { ask = true }; when (bug) { Bug.OUT -> Flashes(stage, on); Bug.BEND -> Cuts(stage, on); Bug.OTHER -> Mirror(stage, on); Bug.ANY -> Ant(stage, on); Bug.NEAR -> Closer(stage, on); Bug.LONG -> Swung(stage, on); Bug.MIDDLE -> Balloon(stage, on); else -> Shrink(stage, on) } }

/** "It flies out." A camera flashes evenly while the umbrella turns: the pictures of the drop show the way it is going. */
@Composable
private fun Flashes(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val still = stage.still; val t0 = remember { Throw(stage.rng.nextInt(24) * 15.0, if (stage.rng.nextBoolean()) 1 else -1) }; val gap = 17.0
    var shots by remember { mutableIntStateOf(0) }; var arrow by remember { mutableDoubleStateOf(t0.a) }; var set by remember { mutableStateOf(false) }; var gone by remember { mutableStateOf(false) }; var held by remember { mutableStateOf(false) }; val run by rememberRun(true.takeIf { gone }, still, 1300); val time by rememberFrames(!still, awake) { }
    val ready = shots >= 4; val off = abs(swing(arrow, t0.dir)); val words = when { !ready -> if (shots == 0) "The yard is dark. 'Flash' the camera while the umbrella spins ${sign(t0.way)}." else "Each flash shows the drop once. 'Flash' again."; !set -> "At the last flash it lets go. 'Turn' the arrow the way the drop was 'going'."; !gone -> "Now let it go, and keep flashing."; run < 1f -> "…"; off <= 20 -> "Your arrow was right. Flash by flash it goes 'on', never outwards."; else -> "It goes on along its 'trail', not along your arrow. Never outwards." }
    Place(words, { Dark() }, light = true, high = 134, pad = { if (!ready) Go("Flash") { shots++; sound.pop() } else if (!gone) { Reach { Pick("", says = "Turn the arrow anticlockwise", icon = spinIcon(1)) { arrow = norm(arrow + 15); set = true }; Pick("", says = "Turn the arrow clockwise", icon = spinIcon(-1)) { arrow = norm(arrow - 15); set = true } }; Go("Let go", set) { gone = true } } else Go("Go on", run >= 1f) { onDone() } }) {
        val size = constraints.box(); val c = Offset(size.width / 2, size.height / 2); val u = min(size.width, size.height) / 2 / 2.75f; val v = View(c, u); val d = k.d; val tip = v.at(t0.tip); val len = 0.95f * u
        Canvas(Modifier.fillMaxSize().testTag("flashes").wakes(awake).semantics { contentDescription = "A dark yard. ${min(shots, 4)} pictures of the drop on the rim, the last at ${nice(t0.a)} degrees. The arrow points to ${nice(arrow)} degrees" }.fingerFor(ready to gone, onDown = { q -> held = ready && !gone && near(q, tip, 150 * d); held }, onMove = { q, _ -> if (!near(q, tip, 12 * d)) { arrow = tip.dirTo(q); set = true } }, onUp = { _, _ -> held = false })) {
            val t = time; val lit = shots > 0; drawCircle(Color.White.copy(alpha = if (lit) 0.06f else 0.025f), 2.3f * u, c); umbrella(k, c, u, t0.a, fade = if (lit) 0.55f else 0.2f, gold = false)
            for (i in 0 until min(shots, 4)) { val a = t0.a - t0.way * gap * (3 - i); val at = c.toward(a, u); rod(k, c, at, Hue.rib.copy(alpha = 0.25f + 0.2f * i), 2.6f); drawCircle(Color.White.copy(alpha = 0.25f), 12 * d, at); drop(k, at, 6.5f) }
            val step = gap * PI / 180; if (gone) { val n = (Touch.FLIGHT / step).toInt(); for (i in 1..n) if (i <= run * n) drop(k, v.at(t0.at(i * step)), 6f) }
            if (ready) { val e = tip.toward(arrow, len); val c2 = if (gone) Color.White.copy(alpha = 0.5f) else Color.White; rod(k, tip, e, c2, 4f); arrowHead(k, e, arrow, c2, 13f, 4f); if (!gone) knob(k, tip.toward(arrow, len * 0.62f), held, t, still || awake.asleep); drop(k, tip, 7.5f) } } } }

/** "It keeps bending." Cut the coiled hose anywhere: the jet always leaves straight, however long it ran round before. */
@Composable
private fun Cuts(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val still = stage.still; val way = remember { if (stage.rng.nextBoolean()) 1 else -1 }; val from = remember { stage.rng.nextInt(12) * 30.0 }; var cuts by remember { mutableStateOf(listOf<Double>()) }; val run by rememberRun(cuts.size.takeIf { it > 0 }, still, 900)
    fun cut(a: Double) { if (cuts.size < 3 && cuts.none { abs(swing(it, a)) < 25 }) { cuts = cuts + norm(a); sound.pop() } }
    val words = when { cuts.isEmpty() -> "Water runs round in this hose, ${sign(way)}. 'Cut' it anywhere on the ring."; run < 1f -> "…"; cuts.size == 1 -> "'Straight' out, not on round. 'Cut' somewhere else, too."; cuts.size == 2 -> "Straight again. 'One more' cut."; else -> "The water never 'remembers' the bend. Only the hose bent it." }
    Place(words, { Lawn() }, high = 134, pad = { if (cuts.size < 3) Pick("Cut it for me") { var a = from + 40; while (cuts.any { abs(swing(it, a)) < 25 }) a += 95; cut(a) }; Go("Go on", cuts.size >= 3 && run >= 1f) { onDone() } }) {
        val size = constraints.box(); val c = Offset(size.width / 2, size.height / 2); val u = min(size.width, size.height) / 2 / 2.6f; val v = View(c, u); val d = k.d
        Canvas(Modifier.fillMaxSize().testTag("hose").semantics { contentDescription = "A coiled hose from above. Water runs ${if (way > 0) "anticlockwise" else "clockwise"}. ${cuts.size} cuts so far" }.fingerFor(cuts.size, onDown = { q -> cuts.size < 3 && (q - c).getDistance().let { it > 0.5f * u && it < 1.7f * u } }, onUp = { q, _ -> cut(c.dirTo(q)) })) {
            for (r in listOf(0.62f, 0.78f, 1f)) { drawCircle(Color(0xFF2F4A1C).copy(alpha = 0.3f), u * r, c + Offset(2 * d, 4 * d), style = k.flat(13f)); drawCircle(Color(0xFFE9A21B), u * r, c, style = k.flat(12f)); drawCircle(Color(0xFFFFD06A), u * r, c, style = k.flat(3f)) }; around(k, c, u * 0.38f, 20.0, way, Hue.pathDark, 250.0)
            for ((i, a) in cuts.withIndex()) { val t = Throw(a, way); val g = if (i == cuts.lastIndex) run else 1f; val tip = v.at(t.tip); val e = v.at(t.at(2.3 * g)); if (i == 0) pencil(k, List(12) { v.at(t.bent(it * 2.3 / 11)) }, 0.55f); rod(k, tip, e, Color.White.copy(alpha = 0.7f), 10f); rod(k, tip, e, Hue.path, 6.4f); drawLine(Hue.iron, c.toward(a, u - 11 * d), c.toward(a, u + 11 * d), 4 * d); if (g >= 1f) splash(k, e, 0.7f) } } } }

/** "Right angle, wrong way round." The rib that serves one spin is the mirror picture of the rib that serves the other. */
@Composable
private fun Mirror(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val still = stage.still; val way = remember { if (stage.rng.nextBoolean()) 1 else -1 }; val f = remember { stage.rng.nextInt(12) * 30.0 }; val bad = Touch.rib(f, 2.0, -way); val good = Touch.rib(f, 2.0, way); val x = P.polar(2.0, f)
    var rib by remember { mutableDoubleStateOf(bad) }; var tries by remember { mutableIntStateOf(0) }; var gone by remember { mutableStateOf(false) }; val run by rememberRun(tries.takeIf { gone }, still, 1000); val time by rememberFrames(!still, awake) { }; val right = abs(swing(rib, good)) < 1; val now = Throw(rib, way)
    fun turn(a: Double) { if (gone) return; rib = norm(Math.round(a / 15) * 15.0); sound.pop() }
    val words = when { !gone && tries == 0 -> "It spins ${sign(way)}. Someone chose this r'rib' to wet Meena. 'Let go' and see."; gone && run < 1f -> "…"; gone && right -> "Splash! The two ribs are 'mirror pictures': one for each way round."; gone && tries == 1 -> "It is square to the rib, but flies 'away' from her. That rib is for ${sign(-way)}."; gone -> "It ran p'past' her. Which place is the 'mirror picture' of the first?"; else -> "The dashed line runs to Meena. 'Turn' the rib to its 'mirror' side." }
    Place(words, { Stones() }, high = 134, pad = { if (gone && right && run >= 1f) Go("Go on") { onDone() } else if (gone) Go("Turn the rib", run >= 1f) { gone = false } else { if (tries > 0) Reach { Pick("", says = "Turn the rib anticlockwise", icon = spinIcon(1)) { turn(rib + 15) }; Pick("", says = "Turn the rib clockwise", icon = spinIcon(-1)) { turn(rib - 15) } }; Go("Let go", tries == 0 || abs(swing(rib, bad)) > 1) { tries++; gone = true } } }) {
        val size = constraints.box(); val c = Offset(size.width / 2, size.height / 2); val u = min(size.width, size.height) / 2 / 2.62f; val v = View(c, u); val d = k.d; val canTurn = tries > 0 && !gone
        Canvas(Modifier.fillMaxSize().testTag("mirror").wakes(awake).semantics { contentDescription = "An umbrella that spins ${if (way > 0) "anticlockwise" else "clockwise"}. Meena stands at ${nice(f)} degrees. The rib is at ${nice(rib)} degrees" }.fingerFor(canTurn, onDown = { q -> canTurn && (q - c).getDistance() < 1.7f * u }, onMove = { q, _ -> turn(c.dirTo(q)) })) {
            val t = time; if (tries > 0) { rod(k, c.toward(f + 180, 1.5f * u), v.at(x), Color.White, 4f); rod(k, c.toward(f + 180, 1.5f * u), v.at(x), Hue.ink, 2f, true); val b = Throw(bad, way); if (!(gone && tries == 1)) wet(k, v.at(b.tip), v.at(b.at(Touch.FLIGHT)), 0.3f) }
            val far = if (right) Touch.reach(2.0) else Touch.FLIGHT; if (gone) wet(k, v.at(now.tip), v.at(now.at(far * run)), 1f, if (run >= 1f) 0.8f else 0f); person(k, v.at(x), 14 * d, Who.MEENA, f + 180, if (gone && right && run >= 1f) 1f else 0f); umbrella(k, c, u, rib); if (tries > 0 && abs(swing(rib, bad)) > 1) rod(k, c, c.toward(bad, u), Color.White.copy(alpha = 0.75f), 3f, true)
            around(k, c, u * 0.55f, rib + way * 24, way, Color.White); if (canTurn) knob(k, c.toward(rib, 1.5f * u), false, t, still || awake.asleep); if (gone && run >= 1f) corner(k, v.at(now.tip), joint(now), 90.0, Hue.square, 22f) else if (!gone) drop(k, v.at(now.tip), 8f) } } }

/** "Any line at the rim is square to the spoke." Walk along the line: it goes into the pond and comes out again. */
@Composable
private fun Ant(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val still = stage.still; val turn = remember { stage.pose().let { l -> stage.rng.nextInt(4) * 90.0 + (if (l.tilt < 0.2) 0.0 else 10.0 + stage.rng.nextInt(60)) } }; val way = remember { if (stage.rng.nextBoolean()) 1 else -1 }
    var lean by remember { mutableDoubleStateOf(40.0) }; var walk by remember { mutableDoubleStateOf(-0.8) }; var step by remember { mutableIntStateOf(0) }; var held by remember { mutableStateOf(false) }; val time by rememberFrames(!still, awake) { }; val inside = 2 * sin(lean * PI / 180); val t0 = Throw(0.0, way); val dir = t0.dir + way * lean
    fun go(x: Double) { if (step != 0) return; walk = x.coerceIn(-0.8, inside + 0.45); if (walk >= inside + 0.18) { step = 1; buzz(); sound.good() } }
    fun swingTo(x: Double) { if (step != 2) return; lean = x.coerceIn(0.0, 60.0).let { if (it < 2.5) 0.0 else it }; walk = 2 * sin(lean * PI / 180) + 0.2; if (lean == 0.0) { step = 3; buzz(); sound.good() } }
    val words = when (step) { 0 -> if (walk < 0.02) "An ant walks this p'line'. 'Lead' it on, past T." else "Splash: it is 'in' the pond. Lead it 'on'."; 1 -> "It came out at Q, so the line went 'in'. Is the corner at T 'square'?"; 2 -> "No: only ${nice(90 - lean)}°. 'Swing' the line about T until the ant stays 'dry'."; else -> "Dry! The line just 'touches', and only now the corner is q'square'." }
    Place(words, { Lawn() }, high = 134, pad = { when (step) { 0 -> Pick("Lead it on") { go(walk + 0.42) }; 1 -> Go("Lay the paper on it") { step = 2; sound.pop() }; 2 -> Pick("Swing it out by 10°") { swingTo(lean - 10) }; else -> { Reach { Sum("OT ⟂ line", 19, true) }; Go("Go on") { onDone() } } } }) {
        val size = constraints.box(); val d = k.d; val v = remember(size) { View(Offset(size.width / 2, size.height / 2), min(size.width, size.height) / 2 / 1.62f, turn, P(0.18, 0.12 * way)) }; val o = v.at(P.O); val tt = v.at(t0.tip); fun on(s: Double) = v.at(t0.tip + P.polar(s, dir))
        val grip = on(1.15)
        Canvas(Modifier.fillMaxSize().testTag("pond").wakes(awake).semantics { contentDescription = "A round pond with middle O. A line goes through T on its rim, ${nice(90 - lean)} degrees from the spoke" }.fingerFor(step, onDown = { q -> held = step == 0 && near(q, on(walk), 60 * d) || step == 2 && (near(q, grip, 70 * d) || near(q, on(walk), 60 * d)); held }, onMove = { q, _ -> val p = v.back(q) - t0.tip; if (step == 0) go(p dot P.polar(1.0, dir)) else swingTo(swing(t0.dir, p.dir) * way) }, onUp = { _, _ -> held = false })) {
            val t = time; val quiet = still || awake.asleep; drawCircle(Color(0xFFDCC78F), v.u + 6 * d, o); drawCircle(Color(0xFF55AFC6), v.u, o); drawCircle(Color.White.copy(alpha = 0.3f), v.u * 0.6f, o, style = k.flat(1.4f)); drawCircle(Color.White.copy(alpha = 0.3f), v.u * 0.8f, o, style = k.flat(1.4f)); val a = on(-1.0); val b = on(2.3); rod(k, a, b, Color.White, 6.4f); rod(k, a, b, Hue.path, 3.6f)
            if (inside > 0.01 && step > 0) rod(k, tt, on(inside), Hue.cut, 5f); rod(k, o, tt, Hue.rib, 4.4f); if (step >= 2) { if (step == 3) corner(k, tt, joint(Throw(turn, way)), 90.0, Hue.square, 30f) else { paper(k, tt, joint(Throw(turn, way)), 62f, alpha = 0.7f); between(k, tt, o, b, Hue.cut, 40f, "${nice(90 - lean)}°", wash = 0.35f) } }
            drawCircle(Color.White, 7 * d, tt); drawCircle(Hue.ink, 5 * d, tt); tag(k, "T", tt + (tt - o) * (22 * d / v.u), Hue.ink, 16f); tag(k, "O", o - (tt - o) * (18 * d / v.u), Hue.ink, 15f); if (step in 1..2 && inside > 0.12) { val q = on(inside); drawCircle(Color.White, 7 * d, q); drawCircle(Hue.cut, 5 * d, q); tag(k, "Q", q + (q - o) * (24 * d / v.u), Hue.cut, 16f) }
            if (step == 2) knob(k, grip, held, t, quiet, Hue.path); ant(k, on(walk), v.turn + dir, walk > 0 && walk < inside); if (step == 0) drawCircle(Hue.cloth.copy(alpha = 0.3f + 0.4f * pulse(t, quiet)), 20 * d, on(walk), style = k.flat(2.4f)) } } }
private fun DrawScope.ant(k: Kit29, at: Offset, dir: Double, wet: Boolean) { val d = k.d; val c = Color(0xFF5A1E10); if (wet) drawCircle(Color.White.copy(alpha = 0.5f), 15 * d, at, style = k.flat(2f)); for (i in -1..1) for (s in listOf(-1, 1)) drawLine(c, at.toward(dir, i * 3.4f * d), at.toward(dir, i * 5f * d).toward(dir + 90 * s, 9 * d), 1.6f * d, StrokeCap.Round); drawCircle(c, 4.6f * d, at.toward(dir + 180, 7 * d)); drawCircle(c, 3.2f * d, at); drawCircle(c, 3.7f * d, at.toward(dir, 6 * d)) }

/** "Near enough is touching." A slider brings the eye closer: one spot becomes two beads. */
@Composable
private fun Closer(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val still = stage.still; val turn = remember { if (stage.pose().tilt < 0.2) 0.0 else stage.rng.nextInt(12) * 30.0 + 12 }; var z by remember { mutableDoubleStateOf(1.0) }; var beads by remember { mutableStateOf(setOf<Int>()) }; var held by remember { mutableStateOf(false) }; val time by rememberFrames(!still, awake) { }; val seen = z >= 3.4; val done = beads.size == 2
    fun zoom(x: Double) { val was = z >= 3.4; z = x.coerceIn(1.0, 5.0); if (!was && z >= 3.4) sound.pop() }; fun tap(i: Int) { if (i !in beads) { beads = beads + i; if (beads.size == 2) sound.good() else sound.pop() } }
    val words = when { z < 1.6 -> "From here the p'wire' seems to touch. Come 'closer' and look."; !seen -> "Hm. That is a long 'spot' for just touching. 'Closer'."; beads.isEmpty() -> "The wire goes in at one place and out at 'another'. 'Tap' both."; !done -> "And the 'other' one?"; else -> "Two places, ${nice(Wire.inside(4.9, 5.0))} cm apart! Only 0.1 cm too deep, and still it 'cuts'." }
    Place(words, { Floor() }, high = 134, pad = { if (!done) Reach { Pick("Farther", enabled = z > 1.0) { zoom(z - 1.3) }; Pick("Closer", enabled = z < 5.0) { zoom(z + 1.3) } } else Reach { Sum("4.9 < 5: it cuts", 18, true) }; Go("Go on", done) { onDone() } }) {
        val size = constraints.box(); val d = k.d; val u = (min(size.width, size.height) / 2 / 6.6f * z).toFloat(); val f = ((z - 1) / 2.4).coerceIn(0.0, 1.0); val v = View(Offset(size.width / 2, size.height / 2 - 14 * d), u, turn, P(4.95 * f, 0.0)); val h = Wire.inside(4.9, 5.0) / 2; val bar = size.height - 22 * d; val x0 = 34 * d; val x1 = size.width - 34 * d; val knob = Offset(x0 + (x1 - x0) * ((z - 1) / 4).toFloat(), bar); val veil = remember(size) { androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0x00EBDCC4), Color(0xFFEBDCC4)), size.height - 130 * d, size.height - 40 * d) }
        Canvas(Modifier.fillMaxSize().testTag("closer").wakes(awake).semantics { contentDescription = "A ring with a spoke of 5 centimetres and a wire 4.9 centimetres from its middle, ${nice(z)} times as large" }.fingerFor(done, onDown = { q -> held = abs(q.y - bar) < 34 * d; held }, onMove = { q, _ -> zoom(1 + 4.0 * (q.x - x0) / (x1 - x0)) }, onUp = { _, _ -> held = false })) {
            val t = time; val o = v.at(P.O); val r = v.px(5.0); val hair = (1.4f + z.toFloat() * 0.9f); drawCircle(Color.Black.copy(alpha = 0.14f), r, o + Offset(2 * d, 6 * d)); drawCircle(Color(0xFFDCE5EB), r, o); drawCircle(Color(0xFFF3F7F9), r * 0.9f, o); drawCircle(Hue.ink, r, o, style = k.flat(hair)); rod(k, v.at(P(4.9, -9.0)), v.at(P(4.9, 9.0)), Hue.path, hair); spoke(k, o, v.at(P.polar(5.0, 150.0)), 4f); if (z < 2) { tag(k, "5 cm", v.at(P.polar(2.6, 150.0)), Hue.ribDark, 16f); rod(k, o, v.at(P(4.9, 0.0)), Hue.pathDark, 2.2f, true); tag(k, "4.9 cm", v.at(P(2.5, 0.0)) + Offset(0f, 18 * d), Hue.pathDark, 16f) }
            if (f > 0) drawRect(veil, Offset(0f, size.height - 130 * d), Size(size.width, 131 * d), alpha = f.toFloat())
            if (seen) for ((i, y) in listOf(-h, h).withIndex()) { val p = v.at(P(4.9, y)); if (i in beads) { drawCircle(Color.White, 10 * d, p); drawCircle(Hue.cut, 7.5f * d, p) } else drawCircle(Hue.cut.copy(alpha = 0.3f + 0.4f * pulse(t, still || awake.asleep)), 17 * d, p, style = k.flat(2.6f)) }; if (done) { rod(k, v.at(P(4.9, -h)), v.at(P(4.9, h)), Hue.cut, 5f); for (y in listOf(-h, h)) { drawCircle(Color.White, 10 * d, v.at(P(4.9, y))); drawCircle(Hue.cut, 7.5f * d, v.at(P(4.9, y))) }; tag(k, "${nice(2 * h)} cm", v.at(P(4.0, 0.0)), Hue.cut, 17f) }
            if (!done) { rod(k, Offset(x0, bar), Offset(x1, bar), Color(0xFF8A7A62), 5f); knob(k, knob, held, t, still || awake.asleep) } }
        if (seen && !done) for ((i, y) in listOf(-h, h).withIndex()) Spot(if (i == 0) "One place where the wire meets the ring" else "The other place where the wire meets the ring", v.at(P(4.9, y)), 52.dp) { tap(i) } } }

/** "The touching length is √(D² + r²)." Swing the touching thread down onto the way to the middle: it does not reach. */
@Composable
private fun Swung(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val still = stage.still; val r = 5.0; val dd = 13.0; val len = Touch.reach(dd / r) * r; val turn = remember { stage.rng.nextInt(4) * 90.0 + if (stage.pose().tilt < 0.2) 0.0 else 12.0 + stage.rng.nextInt(50) }; val way = remember { if (stage.rng.nextBoolean()) 1 else -1 }
    val open = 90 - Touch.half(dd / r); var a by remember { mutableDoubleStateOf(open) }; var down by remember { mutableStateOf(false) }; var held by remember { mutableStateOf(false) }; var out by remember { mutableIntStateOf(-1) }; val time by rememberFrames(!still, awake) { }
    fun set(x: Double) { if (down) return; a = x.coerceIn(0.0, open); if (a < 1.2) { a = 0.0; down = true; buzz(); sound.good() } }
    val words = when { out < 0 -> "XT just touches, so T is q'square'. Which side is the 'longest'? 'Tap' it."; !down -> (if (out == 1) "OX, across from the square corner. " else "Is it? Then see: ") + "'Swing' the thread XT down onto OX."; else -> "It ends 'before' O, so XT is shorter. 'Take away' the spoke's square." }
    Place(words, { Page() }, high = 134, pad = { if (out < 0) Reach { for ((i, n) in listOf("XT", "OX", "OT").withIndex()) Pick(n, says = "The side $n") { out = i; if (i == 1) sound.good() else sound.pop() } } else if (!down) Pick("Swing it down") { set(a - open / 3) } else Reach { Sum("√(13² − 5²) = 12", 19, true) }; Go("Go on", down) { onDone() } }) {
        val size = constraints.box(); val d = k.d; val x = P(dd, 0.0); val tt = P.polar(r, Touch.half(dd / r) * way); val v = remember(size) { View.fit(List(24) { P.polar(r, it * 15.0) } + x, size, 36 * d, turn) }; val o = v.at(P.O); val xx = v.at(x); val e = v.at(x + P.polar(len, 180 - a * way)); val t1 = v.at(tt)
        Canvas(Modifier.fillMaxSize().testTag("thread").wakes(awake).semantics { contentDescription = "A ring with middle O and spoke 5. X is 13 from O. The touching thread from X is ${nice(a)} degrees from the way to O" }.fingerFor((out < 0) to down, onDown = { q -> held = out >= 0 && !down && near(q, e, 64 * d); held }, onMove = { q, _ -> set(swing((v.back(q) - x).dir, 180.0) * way) }, onUp = { _, _ -> held = false })) {
            val t = time; drawCircle(Color.White.copy(alpha = 0.6f), v.px(r), o); drawCircle(Hue.ink, v.px(r), o, style = k.flat(3f)); rod(k, o, xx, Hue.ink, 3f); spoke(k, o, t1, 4f); if (a < open) { rod(k, xx, t1, Hue.path.copy(alpha = 0.35f), 2.4f, true); val f = xx.dirTo(t1); bow(xx, v.px(len), f, swing(f, xx.dirTo(e)), Hue.path.copy(alpha = 0.4f), k.dashed(2f)) }; rod(k, xx, e, Hue.path, 4.4f); between(k, t1, o, xx, Hue.square, 24f)
            fun mid(p: Offset, q: Offset, s: String, c: Color, off: Offset) { val m = mix(p, q, 0.5f); val w = q - p; val n = Offset(-w.y, w.x) / w.getDistance(); val g = if ((m + n - off).getDistance() > (m - n - off).getDistance()) 1 else -1; tag(k, s, m + n * (g * 19 * d), c, 16f) }; mid(o, xx, "13", Hue.ink, t1); mid(o, t1, "5", Hue.ribDark, xx); if (down) { val w = (xx - o) / (xx - o).getDistance(); val side = if ((mix(o, xx, 0.6f) - t1).let { it.x * -w.y + it.y * w.x } > 0) -1 else 1; tag(k, "12", mix(o, xx, 0.62f) + Offset(-w.y, w.x) * (side * 19 * d), Hue.pathDark, 17f); rod(k, o, e, Hue.cut, 6f) }
            fun out(p: Offset, s: String, b: Offset) { val w = p - b; tag(k, s, p + w * (18 * d / max(1f, w.getDistance())), Hue.ink, 16f) }; out(t1, "T", mix(o, xx, 0.3f)); out(xx, "X", o); out(o, "O", xx); if (!down && out >= 0) knob(k, e, held, t, still || awake.asleep, Hue.path) else { drawCircle(Color.White, 6 * d, e); drawCircle(Hue.path, 4.5f * d, e) } } } }

/** "The pot touches a bar at its middle." Blow up a balloon in one corner until the third bar stops it. */
@Composable
private fun Balloon(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val still = stage.still; val st = remember { val (x, y, z) = listOf(12, 14, 16).shuffled(stage.rng); Stand((x + y).toDouble(), (y + z).toDouble(), (z + x).toDouble()) }; val turn = remember { stage.pose().lean(stage.rng, st.ps) }
    var x by remember { mutableDoubleStateOf(4.0) }; var held by remember { mutableStateOf(false) }; val time by rememberFrames(!still, awake) { }; val full = abs(x - st.pa) < 0.01; val mid = st.ca / 2; val slope = st.r / st.pa
    fun set(v: Double) { if (full) return; x = v.coerceIn(3.0, st.pa); if (st.pa - x < 0.25) { x = st.pa; buzz(); sound.good() } }
    val words = when { x <= 4.0 -> "A balloon in corner A. It leans on two bars, 'equally far' from A. 'Blow' it up."; !full -> "${nice(x)} and ${nice(x)}: always 'equal' at A. How far can it grow?"; else -> "The third bar stops it at ${nice(st.pa)}. That is 'not' the middle of CA, ${nice(mid)}." }
    Place(words, { Tiles() }, high = 134, pad = { if (!full) Pick("Blow") { set(x + 2) } else Reach { Sum("${nice(st.pa)} + ${nice(st.pc)} = ${nice(st.ca)}", 19, true) }; Go("Go on", full) { onDone() } }) {
        val size = constraints.box(); val d = k.d; val v = remember(size) { View.fit(st.ps, size, 40 * d, turn) }; val r = x * slope; val c = P(x, r); val cc = v.at(c); val rim = v.at(c + (c - st.a).unit * r)
        Canvas(Modifier.fillMaxSize().testTag("balloon").wakes(awake).semantics { contentDescription = "Three bars. The balloon in corner A touches two of them, ${nice(x)} from A" }.fingerFor(full, onDown = { q -> held = !full && (near(q, cc, v.px(r) + 30 * d)); held }, onMove = { _, by -> val u = v.at(P(1.0, slope)) - v.at(P.O); set(x + (by.x * u.x + by.y * u.y) / (u.x * u.x + u.y * u.y)) }, onUp = { _, _ -> held = false })) {
            val t = time; stand(k, v, st); drawCircle(Color(0xFFE8556A).copy(alpha = 0.85f), v.px(r), cc); drawCircle(Color(0xFFA31327), v.px(r), cc, style = k.flat(2.4f)); drawCircle(Color.White.copy(alpha = 0.6f), v.px(r) * 0.14f, cc - Offset(v.px(r) * 0.4f, v.px(r) * 0.4f)); for (b in listOf(st.b, st.c)) { val w = (b - st.a).unit; val p = st.a + w * x; rod(k, v.at(st.a), v.at(p), Hue.square, 5f); drawCircle(Color.White, 7 * d, v.at(p)); drawCircle(Hue.square, 5 * d, v.at(p)); val m = v.at(st.a + w * (x / 2)); val n = m - cc; tag(k, nice(x), m + n * (20 * d / max(1f, n.getDistance())), Hue.squareDark, 16f) }
            if (full) { val p = st.b + (st.c - st.b).unit * st.pb; drawCircle(Color.White, 7 * d, v.at(p)); drawCircle(Hue.square, 5 * d, v.at(p)); val m = v.at((st.a + st.c) / 2.0); val n = (m - v.at(st.o)).let { it / it.getDistance() }; rod(k, m - n * (9 * d), m + n * (9 * d), Hue.cut, 4f); tag(k, "middle", m + n * (24 * d), Hue.cut, 14f) } else knob(k, rim, held, t, still || awake.asleep)
            for (i in 0..2) { val p = v.at(st.ps[i]); val n = (p - v.at(st.o)); tag(k, "${"ABC"[i]}", p + n * (17 * d / n.getDistance()), Hue.ink, 16f) } } } }

/** "The lean is 90° less half the arc." Pull Q in towards T: the arc shrinks, and the lean shrinks with it. */
@Composable
private fun Shrink(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val still = stage.still; val turn = remember { stage.rng.nextInt(4) * 90.0 + if (stage.pose().tilt < 0.2) 0.0 else 10.0 + stage.rng.nextInt(60) }; val way = remember { if (stage.rng.nextBoolean()) 1 else -1 }
    var arc by remember { mutableDoubleStateOf(80.0) }; var held by remember { mutableStateOf(false) }; var row by remember { mutableStateOf(listOf(80)) }; val time by rememberFrames(!still, awake) { }; val done = row.size >= 4
    fun set(v: Double) { arc = (Math.round(v / 2) * 2.0).coerceIn(10.0, 140.0); val n = arc.roundToInt(); if (!done && n < row.last() && n in listOf(60, 40, 20)) { row = row + n; if (row.size == 4) sound.good() else sound.pop() } else if (!done && n < 60 && row.size == 1) row = row + 60 else if (!done && n < 40 && row.size == 2) row = row + 40 else if (!done && n < 20 && row.size == 3) { row = row + 20; sound.good() } }
    val words = when { row.size == 1 -> "From T to Q it is 80° of rim. 'Pull' Q in towards T. What does the p'lean' do?"; !done -> "The arc shrinks, and the p'lean' shrinks 'too'. Pull it 'further' in."; else -> "Hardly any arc, hardly any p'lean'. What 'grew' is the corner by the r'spoke'." }
    Place(words, { Floor(true) }, high = 160, pad = { Reach { for (n in row) Sum("$n° → ${n / 2}°", 16, done) }; if (!done) Pick("Pull it in") { set(arc - 20) }; Go("Go on", done) { onDone() } }) {
        val size = constraints.box(); val d = k.d; val v = remember(size) { View.fit(List(24) { P.polar(1.0, it * 15.0) } + listOf(P(1.0, 1.5 * way), P(1.0, -0.7 * way)), size, 34 * d, turn) }; val o = v.at(P.O); val tt = v.at(P(1.0, 0.0)); val q = v.at(P.polar(1.0, arc * way)); val e = v.at(P(1.0, 1.5 * way)); val b = v.at(P(1.0, -0.7 * way))
        Canvas(Modifier.fillMaxSize().testTag("shrink").wakes(awake).semantics { contentDescription = "A ring. The arc from T to Q is ${nice(arc)} degrees. The chord leans ${nice(arc / 2)} degrees away from the touching line" }.fingerFor(Unit, onDown = { p -> held = near(p, q, 60 * d); held }, onMove = { p, _ -> set(norm(v.back(p).dir * way).let { if (it > 250) 10.0 else it }) }, onUp = { _, _ -> held = false })) {
            val t = time; disc(k, o, v.u, Stuff.DRUM); bow(o, v.u, turn, way * arc, Hue.rib, k.pen(9f)); rod(k, b, e, Color.White.copy(alpha = 0.75f), 6.6f); rod(k, b, e, Hue.path, 3.6f); spoke(k, o, tt, 3.4f); spoke(k, o, q, 3.4f); rod(k, tt, q, Hue.cut, 3.8f); between(k, o, tt, q, Hue.ribDark, 22f, "${nice(arc)}°"); between(k, tt, o, q, Hue.steel, 34f, "${nice(90 - arc / 2)}°", size = 14f); between(k, tt, e, q, Hue.pathDark, 52f, "${nice(arc / 2)}°", size = 18f, out = if (arc < 30) 28f else 0f)
            knob(k, q, held, t, still || awake.asleep || done, Hue.cut); drawCircle(Color.White, 7 * d, tt); drawCircle(Hue.ink, 5 * d, tt); tag(k, "T", tt + (tt - o) * (22 * d / v.u), Hue.ink, 16f); val w = q - o; val r = w / w.getDistance(); val on = Offset(-r.y, r.x) * (if (r.x * (tt - o).y - r.y * (tt - o).x > 0) -1f else 1f); tag(k, "Q", q + if (arc > 75 || arc < 30) r * (32 * d) else r * (12 * d) + on * (31 * d), Hue.cut, 16f) } } }

@Composable private fun Dark() = androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(Color(0xFF152231)))
@Composable private fun Lawn() = androidx.compose.foundation.layout.Spacer(Modifier.fillMaxSize().drawWithCache { val r = Random(17); val d = density; val at = List(110) { Offset(r.nextFloat() * size.width, r.nextFloat() * size.height) }; onDrawBehind { drawRect(Color(0xFFB9DAA0)); for ((i, o) in at.withIndex()) for (q in -1..1) drawLine(Color(0xFF8FBF72), o, o + Offset(q * 4 * d, (-7 - i % 5) * d), 1.6f * d, StrokeCap.Round) } })
@Composable private fun Tiles() = androidx.compose.foundation.layout.Spacer(Modifier.fillMaxSize().drawWithCache { val d = density; val g = 58 * d; onDrawBehind { drawRect(Color(0xFFF1E3D3)); var x = 0f; while (x < size.width) { drawLine(Color(0xFFDCC8B2), Offset(x, 0f), Offset(x, size.height), 2 * d); x += g }; var y = 0f; while (y < size.height) { drawLine(Color(0xFFDCC8B2), Offset(0f, y), Offset(size.width, y), 2 * d); y += g } } })
