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
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.around
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.read
import kotlin.random.Random

// Way 5. Paint drops on white paper. How many rings go through one, through two, through three, through four? The learner makes them.

private enum class Drip { ONE, TWO, THREE, ROW, FOUR }
private val PAINT = listOf(Color(0xFFE5402F), Color(0xFF1667C4), Color(0xFF138A5B), Color(0xFFD9820A), Color(0xFF8A3FC0), Color(0xFFC92C7C), Color(0xFF0D8FA6))

@Composable
internal fun DotsWay(stage: Stage) { var ask by remember { mutableStateOf(false) }
    if (ask) { val q = remember { Make.of(stage.rng, Make.MANY, stage.world, if (stage.depth <= 1) 0.2 else 0.45, if (stage.depth >= 2) Bug.THREE else null) }
        AskView(stage, q) { stage.done(Keepsake(if (stage.depth <= 1) "Through one dot, or two, go rings without end. Their centres for two dots stand in a row." else "Three dots not in a row fix one ring. In a row they have none." + if (stage.depth >= 3) " A fourth dot must lie on the ring of the other three." else "", if (stage.depth >= 3) "A, B, C not in a row → one circle" else "", if (stage.depth <= 1) "Many rings through one paint drop, and more through two." else if (stage.depth == 2) "Three paint drops took one ring; pushed into a row, none." else "Three paint drops took one ring. The fourth had to be moved onto it.")) } }
    else Paper(stage) { ask = true } }

/** How the paper is set for a step: the drops, about 2 across. */
private fun drops(step: Drip, turn: Double, rng: Random): List<P> = when (step) { Drip.ONE -> listOf(P(0.05, 0.08)); Drip.TWO -> listOf(P.polar(0.52, turn), P.polar(0.52, turn + 180)); Drip.THREE -> listOf(P.polar(0.78, turn), P.polar(0.78, turn + 104), P.polar(0.78, turn + 222)).map { it + P(0.04, -0.06) }
    Drip.ROW -> listOf(P.polar(0.86, turn), P.polar(0.44, turn + 78), P.polar(0.86, turn + 180)); Drip.FOUR -> listOf(P.polar(0.72, turn), P.polar(0.72, turn + 86), P.polar(0.72, turn + 190), P.polar(0.32, turn + 275 + rng.nextInt(20))) }

@Composable
private fun Paper(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val deep = stage.depth; val sheet = remember { Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF7F4EC))) }
    val turn = remember { stage.rng.nextDouble(12.0, 78.0) }; var step by remember { mutableStateOf(if (deep >= 3) Drip.THREE else if (deep == 2) Drip.TWO else Drip.ONE) }; var ps by remember { mutableStateOf(drops(step, turn + 17 * step.ordinal, stage.rng)) }
    fun start(s: Drip) = if (s == Drip.TWO) P.polar(0.5, turn + 17 * s.ordinal + 60) else P.polar(0.42, turn + 17 * s.ordinal + 160) // well away from every drop
    var needle by remember { mutableStateOf(start(step)) }; var rings by remember { mutableStateOf(listOf<Circle>()) }; var ink by remember { mutableStateOf(listOf<Offset>()) }; var held by remember { mutableIntStateOf(0) }; var hunt by remember { mutableIntStateOf(0) }; var claims by remember { mutableStateOf(false) } // that there is a second ring through three drops
     var rows by remember { mutableStateOf(deep >= 3) }; var gap by remember { mutableDoubleStateOf(0.0) }; var tried by remember { mutableIntStateOf(0) }; var moved by remember { mutableStateOf(false) }
    val t by rememberFrames(!stage.still, awake); val fresh by rememberRun(rings.size.takeIf { it > 0 }, stage.still, 550)
    val slack = 0.055
    fun ring() = Circle(needle, needle far ps[0])
    fun misses() = ps.drop(1).filter { abs((it far needle) - ring().r) > slack }
    val base = remember(step) { drops(step, turn + 17 * step.ordinal, stage.rng) }; val row = remember(step) { (base.last() - base.first()).unit }
    val fourth = if (step == Drip.FOUR) around(ps[0], ps[1], ps[2]) else null

    fun next(s: Drip) { step = s; ps = drops(s, turn + 17 * s.ordinal, stage.rng); rings = emptyList(); ink = emptyList(); needle = start(s); hunt = 0; claims = false; rows = false; gap = 0.0; tried = 0; moved = false }
    fun keep(o: Circle): Boolean { if (rings.any { (it.c far o.c) < 0.07 }) { sound.thud(); return false }; rings = (rings + o).takeLast(7); sound.pop(); return true }
    fun drawn() { val d = read(listOf(ink.map { P(it.x.toDouble(), -it.y.toDouble()) })); val o = (d as? Drawn.Round)?.takeIf { it.oval < 1.5 || it.oval.isNaN() }?.circle; ink = emptyList(); tried++; if (o != null && o.r > 0.08 && abs((ps[0] far o.c) - o.r) < 0.5 * o.r + 0.12) keep(Rings.settle(o, ps.take(1))) else sound.thud() }
    fun press() { tried++; if (misses().isEmpty()) { val o = when (ps.size) { 2 -> Rings.settle(ring(), ps); 3 -> around(ps[0], ps[1], ps[2])!!; else -> ring() }; if (keep(o)) needle = o.c else if (ps.size == 3) { hunt++; rows = true } } else sound.thud() }
    /** Is there a second ring through the same three? What is said first is the answer; who says yes may go and look for it. */
    fun second(yes: Boolean) { stage.answered(Make.scene(Make.MANY, 0.35, Make.ONE, stage = 3), if (yes) "more than one" else Make.ONE, guess = 0.5, stage = 3); if (yes) { claims = true; moved = false; tried = 0; sound.pop() } else { hunt = 1; rows = true; sound.good() } }
    fun step27(x: Int, y: Int) { moved = true; needle += P(x * 0.06, y * 0.06); needle = P(needle.x.coerceIn(-1.3, 1.3), needle.y.coerceIn(-1.5, 1.5)) }
    fun slide(to: Double) { val full = ((base[1] - base[0]) cross row).let { abs(it) }; val g = to.coerceIn(0.0, full); gap = g; moved = true; val foot = base[0] + row * ((base[1] - base[0]) dot row); val side = (base[1] - foot).unit; val left = if (full - g < 0.02) 0.0 else full - g; ps = listOf(base[0], foot + side * left, base[2]) }
    fun carry(p: P) { val q = P(p.x.coerceIn(-1.1, 1.1), p.y.coerceIn(-1.2, 1.2)); if (ps.take(3).all { (it far q) > 0.2 }) { ps = ps.take(3) + q; moved = true } }
    val straight = step == Drip.ROW && Rings.count(ps) == 0; val found = rings.size
    val takes = tried > 0 && ps.size in 2..3 && misses().isEmpty() // after a miss the words follow the ring, or they would say "it misses" of one that does not
    val words = when (step) {
        Drip.ONE -> when (found) { 0 -> if (tried == 0) "One drop of paint. Draw a 'ring' that runs through it." else "Let the 'ring' close, and let it run through the drop."; 1 -> "One. Is there 'another' ring through this drop?"; 2 -> "And 'another'? Try a big one, or one on the other side."; else -> "There is 'no end' of them. Any place on the paper can be a 'centre'." }
        Drip.TWO -> when (found) { 0 -> if (tried == 0) "Move the 'centre' until the ring takes 'both' drops. Then print it." else if (takes) "Now it takes 'both' drops. Print it." else "It misses one drop. The 'centre' must be 'equally far' from both."; 1 -> "One. Now a 'different' ring through both."; 2 -> "And 'another' one?"; else -> "Their centres stand in one 'row', halfway between the drops. Again there is 'no end' of them." }
        Drip.THREE -> when { found == 0 -> if (takes) "Now it takes 'all three'. Print it." else if (rows && tried > 0) "It misses. The 'centre' must suit all three at once." else if (rows) "Each line holds every 'centre' that suits two drops. Put the centre where it suits 'all three'." else if (tried == 0) "Three drops now. Find a 'centre' that suits all three." else "It misses. Every place on the dashed 'halfway' line suits two of the drops."; hunt == 0 && !claims -> "Got it! Is there a 'second' ring through the same three?"; hunt == 0 -> if (tried == 0) "Then show it. Move the 'centre', and print a second ring." else if (takes) "It takes all three. But is it a 'second' ring? Print it." else "It misses one of them. The 'centre' must suit all three at once."; else -> if (claims) "It is the 'same' ring again. The halfway lines cross only 'once'." else "Yes, always the 'same' one. The halfway lines cross only 'once'." }
        Drip.ROW -> if (straight) "In a 'row' the halfway lines run side by side. 'No' centre, so no ring." else if (gap < 0.05) "Do three drops 'always' have a ring? Push the middle one towards the line of the other two." else "The ring grows and grows. Push it 'right into' the row."
        Drip.FOUR -> if (found > 0) "Yes! Any place on that 'ring' would do, and no other place." else if (!moved) "Four drops, and no ring takes them all. Move the 'last' one until one ring does." else if (tried == 0) "Is it there? Print the 'ring' of all four." else if (tried == 1) "Not yet. The other three fix the 'ring', and the fourth must lie on it." else "Not yet. The halfway lines of the other three show their 'centre'." }
    Place(words, { Plain(sheet) }, high = 126, pad = { when (step) {
        Drip.ONE -> { if (found < 3) Pick("Print one") { val a = turn + found * 137.0 + 20; keep(Circle(ps[0] + P.polar(0.36 + 0.13 * found, a), 0.36 + 0.13 * found)) } else Reach { Pick("Another") { val a = turn + rings.size * 101.0 + stage.rng.nextInt(60); val r = stage.rng.nextDouble(0.2, 0.75); keep(Circle(ps[0] + P.polar(r, a), r)) }; Go("Go on") { next(Drip.TWO) } } }
        Drip.TWO, Drip.THREE -> { val over = if (step == Drip.TWO) found >= 3 else found > 0 && hunt > 0; val asks = step == Drip.THREE && found > 0 && hunt == 0 && !claims; if (!over && !asks) Reach { for ((s, x, y) in ARROWS) Pick(s, says = "Centre " + mapOf("←" to "left", "↑" to "up", "↓" to "down", "→" to "right")[s]) { step27(x, y) } }
            Reach { if (asks) { Pick("No other", says = "There is no other") { second(false) }; Pick("There is one", says = "There is another") { second(true) } } else if (!over) Go("Print this ring", moved) { press() }; if (step == Drip.THREE && found == 0 && tried > 0 && !rows) Pick("Show the lines") { rows = true }; if (claims && hunt == 0 && tried > 0) Pick("There is none") { hunt = 1; rows = true }; if (over) Go("Go on") { if (step == Drip.TWO) (if (deep <= 1) onDone() else next(Drip.THREE)) else next(Drip.ROW) } } }
        Drip.ROW -> { if (!straight) Pick("Push it in") { slide(gap + 0.11) }; Go("Go on", straight) { if (deep >= 3) next(Drip.FOUR) else onDone() } }
        Drip.FOUR -> if (found > 0) Go("Go on", onClick = onDone) else { Reach { for ((s, x, y) in ARROWS) Pick(s, says = "Drop " + mapOf("←" to "left", "↑" to "up", "↓" to "down", "→" to "right")[s]) { carry(ps[3] + P(x * 0.06, y * 0.06)) } }; Go("Print the ring", moved) { val o = fourth!!; val far = ps[3] far o.c; if (tried == 0) stage.estimated(Sense.LENGTH, far * 100, o.r * 100); tried++; val ok = abs(far - o.r) <= max(0.045, min(0.1, stage.slack(Sense.LENGTH, o.r * 100) / 100 * 0.6)); if (ok) { ps = ps.take(3) + (o.c + (ps[3] - o.c).unit * o.r); keep(o); sound.good() } else sound.thud() } } } }) {
        val size = constraints.box(); val d = k.d; val u = min(size.width / 2 - 14 * d, size.height / 2.3f); val v = V(Offset(size.width / 2, size.height / 2), u)
        Canvas(Modifier.fillMaxSize().testTag("paper").wakes(awake).semantics { contentDescription = "Paint on paper: ${if (ps.size == 1) "one drop" else "${ps.size} drops"}, $found rings. Drops at ${ps.joinToString("; ") { nice(it.x * 100, 0) + ", " + nice(it.y * 100, 0) }}. Centre at ${nice(needle.x * 100, 0)}, ${nice(needle.y * 100, 0)}" }.fingerFor(step, onDown = { q -> held = when (step) { Drip.ONE -> { ink = listOf(back(v, q)); 1 }; Drip.TWO, Drip.THREE -> 2; Drip.ROW -> if (near(q, v.at(ps[1]), 60 * d)) 3 else 0; Drip.FOUR -> if (near(q, v.at(ps[3]), 60 * d) && found == 0) 4 else 0 }; if (held == 2) { moved = true; if (!near(q, v.at(needle), 60 * d)) needle = v.back(q) }; held > 0 },
            onMove = { q, by -> when (held) { 1 -> { val p = back(v, q); if ((p - ink.last()).getDistance() > 0.012f) ink = ink + p }; 2 -> needle += P(by.x / v.u.toDouble(), -by.y / v.u.toDouble()); 3 -> { val s = (base[1] - ps[1]).let { if (it.len < 1e-6) (base[0] + row * ((base[1] - base[0]) dot row) - base[1]).unit * -1.0 else it.unit }; slide(gap - ((by.x / v.u) * s.x - (by.y / v.u) * s.y)) }; 4 -> carry(ps[3] + P(by.x / v.u.toDouble(), -by.y / v.u.toDouble())) } },
            onUp = { q, tapped -> if (held == 1) { if (tapped) { ink = emptyList(); val p = v.back(q); if ((p far ps[0]) > 0.12) keep(Circle(p, p far ps[0])) } else drawn() } else if (held == 2 && tapped && !near(q, v.at(needle), 4 * d)) needle = v.back(q); held = 0 })) {
            for (s in SPOTS) drawCircle(PAINT[s.kind % 7].copy(alpha = 0.10f), s.r * 9 * d, Offset(s.x * size.width, s.y * size.height))
            for ((i, o) in rings.withIndex()) { val c = PAINT[i % 7]; val n = if (i == rings.lastIndex) fresh else 1f; if (n >= 1f) { drawCircle(c.copy(alpha = 0.22f), v.px(o.r), v.at(o.c), style = k.pen(8f)); drawCircle(c, v.px(o.r), v.at(o.c), style = k.pen(3.4f)) } else bow(v.at(o.c), v.px(o.r), (ps[0] - o.c).dir, 360.0 * n, c, k.pen(3.4f)); drawCircle(c, 5 * d, v.at(o.c)); drawCircle(Color.White, 1.8f * d, v.at(o.c)) }
            if (step == Drip.TWO && found >= 3 || (step == Drip.THREE || step == Drip.ROW) && (rows || step == Drip.ROW)) for (i in 0 until if (step == Drip.TWO) 1 else 2) { val m = mid(ps[i], ps[i + 1]); val w = (ps[i + 1] - ps[i]).unit.left; drawLine(Hue.ink.copy(alpha = 0.25f), v.at(ps[i]), v.at(ps[i + 1]), 1.6f * d); drawLine(Hue.ink.copy(alpha = 0.75f), v.at(m - w * 3.0), v.at(m + w * 3.0), 2 * d, StrokeCap.Round, k.dash); squareMark(k, v.at(m), w.dir, Hue.ink, 9f, 1.8f) }
            // Help for the fourth drop: where the centre is, and after more tries the ring itself.
            if (fourth != null && found == 0 && tried > 1) { for (i in 0..1) { val m = mid(ps[i], ps[i + 1]); val w = (ps[i + 1] - ps[i]).unit.left; drawLine(Hue.ink.copy(alpha = 0.25f), v.at(ps[i]), v.at(ps[i + 1]), 1.6f * d); drawLine(Hue.ink.copy(alpha = 0.6f), v.at(m - w * 3.0), v.at(m + w * 3.0), 2 * d, StrokeCap.Round, k.dash); squareMark(k, v.at(m), w.dir, Hue.ink, 9f, 1.8f) }; home(k, v.at(fourth.c), 5f); if (tried > 3) drawCircle(PAINT[0].copy(alpha = 0.6f), v.px(fourth.r), v.at(fourth.c), style = k.dashed(2.4f)) }
            if (step == Drip.THREE && !rows && tried > 0 && found == 0) { val m = mid(ps[0], ps[1]); val w = (ps[1] - ps[0]).unit.left; drawLine(Hue.ink.copy(alpha = 0.6f), v.at(m - w * 3.0), v.at(m + w * 3.0), 2 * d, StrokeCap.Round, k.dash) }
            if (step == Drip.ROW) around(ps[0], ps[1], ps[2])?.takeIf { it.r < 400 }?.let { drawCircle(PAINT[0].copy(alpha = 0.2f), v.px(it.r), v.at(it.c), style = k.pen(9f)); drawCircle(PAINT[0], v.px(it.r), v.at(it.c), style = k.pen(3.6f)); if (it.r < 3) drawCircle(PAINT[0], 5 * d, v.at(it.c)) }
            if (ink.size > 1) { val p = k.path; p.rewind(); ink.forEachIndexed { i, q -> val a = Offset(v.o.x + q.x * v.u, v.o.y + q.y * v.u); if (i == 0) p.moveTo(a.x, a.y) else p.lineTo(a.x, a.y) }; drawPath(p, PAINT[found % 7], style = k.pen(4.5f)) }
            val aim = step == Drip.TWO && found < 3 || step == Drip.THREE && hunt == 0; if (aim) { val o = ring(); val bad = misses(); drawCircle(Hue.ink.copy(alpha = 0.55f), v.px(o.r), v.at(o.c), style = k.dashed(2.4f)); for (p in ps) { val hit = p !in bad; if (hit) drawCircle(Hue.go.copy(alpha = 0.55f), 19 * d, v.at(p)) }; val c = v.at(needle); drawLine(Hue.ink.copy(alpha = 0.35f), c, v.at(ps[0]), 1.6f * d); handle(k, c, 90.0, 0.5f + 0.5f * sin(t * 3)) }
            for ((i, p) in ps.withIndex()) drop(k, v.at(p), i, step == Drip.FOUR && i == 3 && found == 0 || step == Drip.ROW && i == 1 && !straight, if (stage.still) 0.6f else 0.5f + 0.5f * sin(t * 3)) } } }
private val ARROWS = listOf(Triple("←", -1, 0), Triple("↑", 0, 1), Triple("↓", 0, -1), Triple("→", 1, 0))
private fun back(v: V, q: Offset) = Offset((q.x - v.o.x) / v.u, (q.y - v.o.y) / v.u)
private class Fleck(val x: Float, val y: Float, val r: Float, val kind: Int)
private val SPOTS = Random(12).let { r -> List(26) { Fleck(r.nextFloat(), r.nextFloat(), 0.2f + r.nextFloat() * r.nextFloat() * 2.4f, r.nextInt(7)) } }
/** A drop of wet paint. */
private fun DrawScope.drop(k: Kit27, at: Offset, i: Int, mine: Boolean, dim: Float) { val c = if (mine) Hue.go else Hue.ink; if (mine) drawCircle(Hue.go.copy(alpha = 0.18f + 0.18f * dim), 25 * k.d, at); drawCircle(Color(0x33000000), 11.5f * k.d, at + Offset(0f, 2 * k.d)); drawCircle(c, 11 * k.d, at); for (j in 0 until 4) drawCircle(c, (1.6f + j % 2) * k.d, at.toward(37.0 * i + 95 * j, (15f + 2 * (j % 3)) * k.d)); if (mine) drawCircle(Hue.ink, 11 * k.d, at, style = k.flat(2f)); drawCircle(Color.White.copy(alpha = 0.6f), 2.6f * k.d, at - Offset(3.4f * k.d, 3.6f * k.d)) }
