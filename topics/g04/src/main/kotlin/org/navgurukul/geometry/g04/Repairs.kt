package org.navgurukul.geometry.g04

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/** The experience that breaks one wrong rule, and then one fresh question in which that rule would show. */
@Composable
internal fun Mend(stage: Stage, bug: String) { var seen by remember { mutableStateOf(false) }; val q = remember { Make.after(bug, stage.rng, stage.world) }
    if (seen) AskView(stage, q) { stage.done(if (bug == Bug.EVEN) null else keep(q.meet)) } else { val go = { seen = true }; when (bug) { Bug.NEIGHBOUR -> FillSide(stage, false, go); Bug.TOTAL -> FillSide(stage, true, go); Bug.ACROSS -> Together(stage, go); Bug.LINE -> Tray(stage, go); Bug.BENT -> LooseTwin(stage, go); Bug.PICTURE -> DrawTrue(stage, go); Bug.ARMS -> Stretch(stage, go); else -> Middle(stage, go) } } }

/**
 * Lamps that belong to nobody. [round]: three half ropes, and a corner that was given only what is left of 180°; otherwise one side of a straight rope, and a neighbour that was given the same as the first corner.
 * The learner lights lamps until none is left over.
 */
@Composable
private fun FillSide(stage: Stage, round: Boolean, next: () -> Unit) { val m = remember { if (round) made { val a = 10 * stage.rng.nextInt(4, 10); val b = 10 * stage.rng.nextInt(4, 10); Meet(listOf(a, b, 360 - a - b)).takeIf { a != b && a + b in 110..150 } } else crossing(10 * stage.rng.nextInt(3, 8)) }; val c0 = if (round) 2 else 1; val need = m.sizes[c0] / 10; val rule = if (round) (180 - m.sizes[0] - m.sizes[1]) / 10 else m.sizes[0] / 10; var lit by remember { mutableIntStateOf(rule) }; val turn = remember { near10(stage.turnFor(m, 0)) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val awake = rememberAwake(); val t = rememberFrames(!stage.still, awake); var moved by remember { mutableStateOf(false) }; val from = m.rays[c0]
    val whole = if (round) 36 else 18; val now = whole - need + lit; val full = lit == need; val place = if (round) "all the way round" else "this side of the straight rope"
    fun light(n: Int) { val v = n.coerceIn(1, need); if (v == lit) return; lit = v; moved = true; if (v == need) sounds.good() else sounds.note(260.0 + 12 * v, 110, 0.16f); buzz() }
    val say = when { full -> Told(if (round) "No lamp is left over. ${lampWord(need)}: ${deg(need * 10)}." else "This side is full. ${lampWord(need)}, not $rule."); moved -> Told("${lampWord(whole - now)} still belong${if (whole - now == 1) "s" else ""} to nobody."); round -> Told("With ${deg(rule * 10)}, only 18 of the 36 lamps round the post burn.", "Light the rest of the last corner."); else -> Told("If the neighbour had ${lampWord(rule)} too, this side would hold only ${2 * rule}.", "Light lamps until the side is full.") }
    val sum = if (round) "${deg(m.sizes[0])} + ${deg(m.sizes[1])} + ${deg(lit * 10)} = ${deg(now * 10)}" else "${deg(m.sizes[0])} + ${deg(lit * 10)} = ${deg(now * 10)}"
    Shore(say.say, Hue.dusk, Modifier.wakes(awake), more = say.more, foot = 112.dp, pad = { Sum(sum, size = 20f); if (full) Go("Try one", onClick = next) else Bar { Card("One less", on = lit > 1) { light(lit - 1) }; Card("One lamp more") { light(lit + 1) } } }) { w, h ->
        val dens = LocalDensity.current; val lay = with(dens) { Lay(w.toPx(), h.toPx(), density) }; val u = lay.u; val c = lay.c; val l = Lines.of(c, 142 * u, u, m, turn.toDouble()); fun spot(k: Int) = c + ray(turn + 5 + 10 * k) * (120 * u)
        fun under(p: Offset): Int? { val k = (((dirOf(p - c) - turn - from).mod(360.0)) / 10).toInt() + 1; return k.takeIf { it <= need && (p - c).getDistance() > 60 * u } }
        Canvas(Modifier.fillMaxSize().testTag("pond").semantics { shows(l); contentDescription = "A pond. ${lampWord(now)} of $whole burn $place." }.finger({ p -> !full && close(p, c, 160 * u) && under(p)?.also { light(it) } != null }, onMove = { p, _ -> if (lit < need) under(p)?.let { if (abs(it - lit) < 5) light(it) } })) { water(c, lay.rim, u, 0f, t.value); if (!full) wedge(c, 104 * u, l.dir(c0) + lit * 10, (need - lit) * 10.0, Color(0x33FF5D73)); if (!round) arcLine(c, 104 * u, l.dir(0) + 2, 176.0, Hue.gold.copy(alpha = 0.7f), 2.4f * u, true)
            for (k in 0 until 36) { val r = 10 * k + 5; val o = m.rays.indexOfLast { it <= r }; val on = o < c0 || o == c0 && (r - from) / 10 < lit; lamp(lampFor(o, m.n), spot(k), u, if (on || o > c0) (if (o > c0) 0.35f else 1f) else 0f, 1f, sin(t.value * 3 + k)) }
            lines(l, Skin.ROPE); for (i in 0..c0) number(l, i, set, if (i == c0) lampWord(lit) else deg(m.sizes[i]), 20f, Hue.cream, Color(0x8812152F)) } } }

/** Pull until the two corners across make 180° together: they grow and shrink as one, so it happens only when both are square. */
@Composable
private fun Together(stage: Stage, next: () -> Unit) { val awake = rememberAwake(); val a = remember { 10 * stage.rng.nextInt(3, 6) }; val s = rememberRopes(stage.still, remember { near10(stage.rng.nextInt(360).toDouble()) }.let { it }, null); val t = rememberFrames(!stage.still, awake) { s.step(it) }; s.stir = awake::stir; var sel by remember { mutableIntStateOf(1) }; LaunchedEffect(Unit) { s.up.set(s.one.goal + a); s.down.set(s.one.goal + a + 180); s.two = true }; var square by remember { mutableStateOf(false) }; val z = s.sizes; val on = s.two && z.size == 4; val sounds = LocalSounds.current
    LaunchedEffect(z) { if (on && z[0] == 90 && s.notches > 0 && !square) { square = true; sounds.good() } }; val past = square && on && z[0] != 90
    val say = when { past -> Told("Only when both were square. Everywhere else they simply match."); square -> Told("Now they make 180°, because both are square. Pull on, and look again."); s.notches >= 2 -> Told("Both grow, or both shrink. Can you bring them to 180° together?"); else -> Told("Pull an end until these two corners make 180° together.") }
    Shore(say.say, Hue.dusk, Modifier.wakes(awake), more = say.more, foot = 112.dp, pad = { if (on) Sum("${deg(z[0])} + ${deg(z[2])} = ${deg(z[0] + z[2])}"); if (past) Go("Try one", onClick = next) else Bar { Turns(s, sel) {} } }) { w, h -> PondView(w, h, s, stage, t, sel = sel, onSel = { sel = it }, marked = if (on) setOf(0, 2) else emptySet(), says = { if (on && it < z.size) deg(z[it]) else "" }) } }

/** Eighteen places in a row, and three corners that must share them. */
// The far corner is always the wider of the two, so that the false middle one still lies on the ring, where its number can be read.
@Composable
private fun Tray(stage: Stage, next: () -> Unit) { val (a, b) = remember { listOf(5 to 7, 4 to 6, 3 to 6, 3 to 8).random(stage.rng) }; val need = 18 - a - b; val rule = 18 - b; var x by remember { mutableIntStateOf(rule) }; val sounds = LocalSounds.current; val set = rememberGeo(); val over = a + x + b - 18; val fall = remember { Animatable(0f) }
    LaunchedEffect(Unit) { if (stage.still) fall.snapTo(1f) else fall.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    fun set4(v: Int) { val n = v.coerceIn(1, rule); if (n == x) return; x = n; if (a + n + b == 18) sounds.good() else sounds.note(300.0 + 10 * n, 110, 0.16f) }
    val say = when { over == 0 -> Told("All three share the 18, so the middle one has ${lampWord(need)}."); over < 0 -> Told("Now ${-over} of the 18 places ${if (over == -1) "is" else "are"} empty."); x == rule -> Told("The middle corner took all that one neighbour left, so ${lampWord(over)} fall off.", "Take lamps away until all of them fit."); else -> Told("Still ${lampWord(over)} too many for one side.") }
    Shore(say.say, Hue.dusk, more = say.more, lines = 3, foot = 112.dp, pad = { Sum("${deg(a * 10)} + ${deg(x * 10)} + ${deg(b * 10)} = ${deg((a + x + b) * 10)}", size = 20f); if (over == 0) Go("Try one", onClick = next) else Bar { Card("One lamp less", on = x > 1) { set4(x - 1) }; Card("One more", on = x < rule) { set4(x + 1) } } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = fitU(W, H + 60 * d, 158f, d); val c = Offset(W / 2, H / 2 + 34 * u); val R = 124 * u
        // Places lie on the half ring over a straight rope, 10° each. What finds no place drops below the rope, one after another.
        fun place(k: Int): Offset = if (k < 18) c + ray(175.0 - 10 * k) * R else c + Offset((k - 18 - (over - 1) / 2f) * 17 * u, (58 + 6 * sin(k * 2f)) * u)
        fun who(k: Int) = if (k < a) 0 else if (k < a + x) 1 else 2
        Canvas(Modifier.fillMaxSize().testTag("tray").semantics { contentDescription = "18 places on one side of a rope. Corners of $a, $x and $b lamps." }.finger({ p -> over != 0 && p.y < c.y + 20 * u }, onMove = { p, _ -> val k = ((180 - dirOf(p - c)) / 10).roundToInt(); if (dirOf(p - c) < 180) { val n = k - a; if (abs(n - x) <= 3) set4(n) } })) { drawArc(Hue.waterTop, 180f, 180f, true, c - Offset(R + 16 * u, R + 16 * u), Size(2 * R + 32 * u, 2 * R + 32 * u)); val total = a + x + b
            for (k in 0 until 18) drawCircle(Color(0x77FFFFFF), 9.5f * u, place(k), style = Stroke(1.3f * u))
            var at = 180.0; for ((i, v) in listOf(a, x, b).withIndex()) { val end = at - v * 10; if (end > -1) { wedge(c, 100 * u, end, v * 10.0, lampFor(i, 3).color.copy(alpha = 0.2f)); tag(set, deg(v * 10), c + ray(end + v * 5) * (68 * u), 19f) }; if (i < 2 && end > 1) rope(c, c + ray(end) * (R + 12 * u), u); at = end }
            rope(c - Offset(150 * u, 0f), c + Offset(150 * u, 0f), u); post(c, u); for (k in 0 until total) { val p = place(k); val f = if (k >= 18) fall.value else 1f; lamp(lampFor(who(k), 3), if (f < 1f) mix(c + ray(-4.0) * R, p, f) else p, u, if (k >= 18) 0.45f else 1f, 1f, 0f) }
            if (over > 0) word(set, "no place for these", c + Offset(0f, 86 * u), 14f, Hue.cream.copy(alpha = 0.85f), false) } } }

/** The rope is cut at the post. One half moves; its old twin does not. */
@Composable
private fun LooseTwin(stage: Stage, next: () -> Unit) { val awake = rememberAwake(); val a = remember { 10 * stage.rng.nextInt(4, 8) }; val s = rememberRopes(stage.still, remember { near10(stage.rng.nextInt(360).toDouble()) }, null); val t = rememberFrames(!stage.still, awake) { s.step(it) }; s.stir = awake::stir; var sel by remember { mutableIntStateOf(1) }; LaunchedEffect(Unit) { s.up.set(s.one.goal + a); s.down.set(s.one.goal + a + 180); s.cut = true; s.two = true }; val z = s.sizes; val on = s.two && z.size == 4; val apart = on && z[0] != z[2] && s.notches >= 3; var done by remember { mutableStateOf(false) }; LaunchedEffect(apart) { if (apart) done = true }
    val say = when { done && on && z[0] == z[2] -> Told("They match only because the halves stand in line just now."); done -> Told("Two halves are two lines of their own. Corners across need not match."); s.notches > 0 -> Told("One half moved. Did its old twin move too?"); else -> Told("One of these ropes is cut at the post. Pull one of its halves.") }
    Shore(say.say, Hue.dusk, Modifier.wakes(awake), more = say.more, foot = 112.dp, pad = { if (done && on) { Sum("${deg(z[0])} and ${deg(z[2])}"); Go("Try one", onClick = next) } else Bar { Turns(s, sel) {} } }) { w, h -> PondView(w, h, s, stage, t, pulls = if (on) listOf(1, 3) else emptyList(), sel = sel, onSel = { sel = it }, marked = if (on) setOf(0, 2) else emptySet(), says = { if (on && it < z.size) deg(z[it]) else "" }) } }

/** One ray of a figure that a finger can turn or stretch. */
@Composable
private fun PullLine(skin: Skin, what: String, lines: (Offset, Float) -> Lines, grips: List<Int>, onPull: (ray: Int, dir: Double, far: Float) -> Unit, under: DrawScope.(Lines) -> Unit = {}, over: DrawScope.(Lines) -> Unit) = androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val W = constraints.maxWidth.toFloat(); val H = constraints.maxHeight.toFloat(); val u = fitU(W, H, 157f, d); val c = Offset(W / 2, H / 2); val held = remember { intArrayOf(-1) }
    Canvas(Modifier.fillMaxSize().testTag("lines").semantics { shows(lines(c, u)); contentDescription = what }.finger({ p -> val l = lines(c, u); held[0] = grips.filter { close(l.tip(it), p, 40 * d) }.minByOrNull { (l.tip(it) - p).getDistance() } ?: -1; held[0] >= 0 }, onMove = { p, _ -> if (held[0] >= 0) onPull(held[0], dirOf(p - c), (p - c).getDistance() / (134 * u)) })) { val l = lines(c, u); under(l, skin); under(l); lines(l, skin); for (g in grips) grip(l.tip(g), u, true); over(l) } }

/** The picture was not to size. Pull it until the corner is what the number says, and read the neighbour again. */
@Composable
private fun DrawTrue(stage: Stage, next: () -> Unit) { val wide = remember { stage.rng.nextBoolean() }; val a = remember { 5 * (if (wide) stage.rng.nextInt(7, 12) else stage.rng.nextInt(13, 17)) }; val shown = remember { a + listOf(20, 25).random(stage.rng) * if (wide) 1 else -1 }; var x by remember { mutableIntStateOf(shown) }; val turn = remember { stage.turnFor(crossing(shown), 0) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val at = rememberTaut(shown.toDouble(), stage.still); val g = Skin.ROPE.ground; val done = x == a
    fun to(v: Int) { val n = v.coerceIn(20, 160); if (n == x || done) return; x = n; at.to(n.toDouble(), 0.7f, 600f); buzz(); if (n == a) sounds.good() else sounds.note(260.0 + n, 100, 0.15f) }
    val say = when { done -> Told("Drawn true, the neighbour is ${deg(180 - a)}. The first picture showed ${deg(180 - shown)}."); x != shown -> Told("The drawing is changing. Pull until the marked corner really is ${deg(a)}."); else -> Told("This corner says ${deg(a)}, but it is drawn ${if (wide) "wider" else "narrower"}.", "Pull the gold end until it is drawn true.") }
    Shore(say.say, Hue.dusk, more = say.more, foot = 112.dp, pad = { if (done) { Sum(sumLine(180, listOf(a), 180 - a)); Go("Try one", onClick = next) } else Bar { Card("↻ 5°", says = "Turn it back 5°") { to(x - 5) }; Card("↺ 5°", says = "Turn it on 5°") { to(x + 5) } } }) { _, _ ->
        PullLine(Skin.ROPE, "Two ropes cross. The corner that says ${deg(a)} is drawn ${deg(x)} wide.", { c, u -> Lines(c, 134 * u, u, listOf(turn, turn + at.at, turn + 180, turn + 180 + at.at), listOf(0 to 2, 1 to 3)) }, listOf(1), { _, dir, _ -> to((step(turn, dir) / 5).roundToInt() * 5) }) { l -> told(l, 0, g, set, "says ${deg(a)}", 17f); wanted(l, 1, 2, g); number(l, 1, set, "drawn ${deg(180 - x)}", 17f, g.ink, g.patch, least = 78f) }
        if (!done) NotToSize(true) } }

/** Pull a rope longer. The corner does not care. */
@Composable
private fun Stretch(stage: Stage, next: () -> Unit) { val m = remember { crossing(10 * stage.rng.nextInt(4, 8)) }; val turn = remember { near10(stage.turnFor(m, 0)).toDouble() }; val arms = remember { mutableStateListOf(0.55, 0.55, 0.55, 0.55) }; val sounds = LocalSounds.current; val set = rememberGeo(); val g = Skin.ROPE.ground; val long = arms.count { it > 0.85 }; val done = long >= 2; val any = arms.any { it > 0.6 }
    fun to(i: Int, v: Double) { val w = v.coerceIn(0.5, 1.0); if (w > 0.85 && arms[i] <= 0.85) sounds.pop(); arms[i] = w }
    val say = when { done -> Told("Longer ropes, and still ${lampWord(m.sizes[0] / 10)} in each. A corner is only a turn."); any -> Told("The rope grew, but did a lamp join the corner? Stretch another."); else -> Told("Pull the end of a rope outward. Will its corner get bigger?") }
    Shore(say.say, Hue.dusk, more = say.more, foot = 112.dp, pad = { if (done) { Sum("${deg(m.sizes[0])} = ${deg(m.sizes[2])}"); Go("Try one", onClick = next) } else Bar { Card("Stretch a rope for me", size = 16f) { arms.indices.firstOrNull { arms[it] <= 0.85 }?.let { to(it, 1.0) } } } }) { _, _ ->
        PullLine(Skin.ROPE, "Two ropes cross. ${lampWord(m.sizes[0] / 10)} in each of the two marked corners.", { c, u -> Lines.of(c, 134 * u, u, m, turn, arms.toList()) }, listOf(0, 1, 2, 3), { i, _, far -> to(i, far.toDouble()) }) { l -> for (k in 0 until 36) { val r = 10 * k + 5; val o = m.rays.indexOfLast { it <= r }; lamp(lampFor(o, 4), l.c + ray(turn + r) * (56 * l.u), l.u * 0.62f, if (o % 2 == 0) 1f else 0.25f, 1f, 0f) }; for (i in listOf(0, 2)) tag(set, deg(m.sizes[i]), l.c + ray(l.mid(i)) * (90 * l.u), 20f, g.ink, g.patch) } } }

/** Equal shares fit, and so does everything else: the middle rope swings and nothing that was told changes. */
@Composable
private fun Middle(stage: Stage, next: () -> Unit) { val p = remember { listOf(40, 60, 80).random(stage.rng) }; val even = (180 - p) / 2; val turn = remember { near10(stage.rng.nextInt(360).toDouble()).toDouble() }; var x by remember { mutableIntStateOf(even) }; val seen = remember { mutableStateListOf(even) }; val at = rememberTaut(even.toDouble(), stage.still); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val g = Skin.ROPE.ground; val done = seen.size >= 4
    fun to(v: Int) { val n = v.coerceIn(20, 160 - p); if (n == x) return; x = n; at.to(n.toDouble(), 0.6f, 700f); if (n !in seen) seen += n; buzz(); sounds.note(280.0 + n, 110, 0.16f) }
    val say = when { done -> Told("Every one of these fits. One number cannot tell the other two."); seen.size > 1 -> Told("This fits as well: together they still fill the side. Find some more."); else -> Told("${deg(even)} and ${deg(even)} would fit beside ${deg(p)}.", "Swing the middle rope. What else fits?") }
    Shore(say.say, Hue.dusk, lines = 3, more = say.more, foot = 112.dp, pad = { Sum("${deg(p)} + ${deg(x)} + ${deg(180 - p - x)} = 180°", size = 20f); if (done) Go("Try one", onClick = next) else Bar { Card("↻ 10°", says = "Swing it back 10°") { to(x - 10) }; Card("↺ 10°", says = "Swing it on 10°") { to(x + 10) } } }) { _, _ ->
        PullLine(Skin.ROPE, "One side of a straight rope: ${deg(p)}, ${deg(x)} and ${deg(180 - p - x)}.", { c, u -> Lines(c, 134 * u, u, listOf(turn, turn + p, turn + p + at.at, turn + 180), listOf(0 to 3)) }, listOf(2), { _, dir, _ -> to(near10(step(turn + p, dir)).coerceAtLeast(0)) }, under = { l -> for (v in seen) drawLine(Hue.gold.copy(alpha = 0.5f), l.c, l.c + ray(turn + p + v) * (118 * l.u), 2 * l.u) }) { l -> told(l, 0, g, set, deg(p), 21f); for ((i, v) in listOf(1 to x, 2 to 180 - p - x)) number(l, i, set, deg(v), 20f, Hue.gold, g.patch) } } }
