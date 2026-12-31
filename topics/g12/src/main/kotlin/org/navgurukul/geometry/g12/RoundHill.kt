package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Arrows
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.abs

/** The country round a hill: A and B are 100 steps apart, and one step is [each] metres. */
internal class Country(val each: Double, val marsh: Boolean) { val a = P.O; val b = P(100, 0); val hill = Hill(P(50, 2), 33.0, 20.0); 
    fun sees(c: P, q: P) = hill.clear(c, q)
    fun both(c: P) = sees(c, a) && sees(c, b)
    /** The tape between the half-way pegs must lie on flat ground too. */
    fun open(c: P) = both(c) && hill.clear(mid(c, a), mid(c, b) + P(0.0, 0.5)) && mid(c, a).y < hill.at.y - hill.ry - 3.5
    fun metres(steps: Double) = steps * each
    /** Someone on foot keeps to the near side and out of the hill. */
    fun walk(p: P): P { var q = P(p.x.coerceIn(-4.0, 104.0), p.y.coerceIn(LOW, -8.0)); val up = Hill(hill.at, hill.rx + 5, hill.ry + 5); if (up.holds(q)) { val d = P((q.x - up.at.x) / up.rx, (q.y - up.at.y) / up.ry); val l = d.len.coerceAtLeast(1e-6); q = up.at + P(d.x / l * up.rx, d.y / l * up.ry) }; return P(q.x, minOf(q.y, -8.0)) }
    companion object { const val LOW = -128.0 } }

/**
 * The map with C on it. [pegs]: which half-way pegs stand, by their place along CA and CB (0 at C). [laid] from 0 to 1 carries two copies of the tape down onto AB.
 */
@Composable
internal fun BoxWithConstraintsScope.MapScene(land: Country, c: P, onWalk: ((P) -> Unit)?, pegs: List<Double?>, tapeSays: String?, laid: Float = 0f, base: String? = null, sights: Boolean = true, onTap: ((Int, Double) -> Unit)? = null, onHelp: ((Int) -> Unit)? = null, onSlide: ((Double) -> Unit)? = null, ticks: Boolean = true, old: P? = null, turn: Float? = null) { val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); var held by remember { mutableIntStateOf(0) }; var arrows by remember { mutableStateOf(false) }; var grab by remember { mutableStateOf(Offset.Zero) }
    val aside = if (turn == null) 0.0 else c.x / 2 + 6; val plot: Plot = remember(w, h, aside) { plotIn(Rect(0f, 22 * u, w, h), listOf(P(-3, 22), P(103 + aside, Country.LOW)), 24 * u) }; val m = pegs.getOrNull(0)?.let { mix(c, land.a, it) }; val n = pegs.getOrNull(1)?.let { mix(c, land.b, it) }
    fun along(at: Offset, e: P): Double { val f = foot(plot.back(at), c, e); return (((f - c) dot (e - c)) / ((e - c) dot (e - c))).coerceIn(0.05, 0.95) }
    Backdrop(plot) { meadow(u); rise(plot, land.hill, u, land.marsh) }
    Canvas(Modifier.fillMaxSize().testTag("map").semantics { contentDescription = "A map. A and B lie on two sides of a ${if (land.marsh) "marsh" else "hill"}. You stand at C and see ${if (land.both(c)) "both" else if (land.sees(c, land.a)) "only A" else if (land.sees(c, land.b)) "only B" else "neither"}." }.finger(
        onDown = { at -> held = if (onSlide != null && n != null && near(at, plot.at(n), 42 * u)) 2 else if (onWalk != null && near(at, plot.at(c), 44 * u)) 1 else if (onTap != null) 3 else 0; if (held == 1) grab = plot.at(c) - at; held != 0 },
        onMove = { at, _ -> if (held == 1) onWalk?.invoke(land.walk(plot.back(at + grab))) else if (held == 2) onSlide?.invoke(along(at, land.b)) },
        onUp = { at, tapped -> if (held == 3 && onTap != null) { val ga = gapTo(at, plot.at(c), plot.at(land.a)); val gb = gapTo(at, plot.at(c), plot.at(land.b)); val i = if (ga < gb) 0 else 1; if (minOf(ga, gb) < 34 * u) onTap(i, along(at, if (i == 0) land.a else land.b)) } else if (held == 1 && tapped) arrows = !arrows; held = 0 })) { val (oa, ob, oc) = listOf(land.a, land.b, c).map(plot::at); tunnel(oa, ob, u, false); old?.let { val o = plot.at(it); dashed(oa, o, u, Hue.pale.copy(alpha = 0.35f), 1.6f); dashed(ob, o, u, Hue.pale.copy(alpha = 0.35f), 1.6f); drawCircle(Hue.pale.copy(alpha = 0.4f), 6 * u, o) }
        if (!sights) for (o in listOf(oa, ob)) dashed(oc, o, u, Earth.sight, 2.6f)
        if (sights) for ((e, o) in listOf(land.a to oa, land.b to ob)) if (land.sees(c, e)) dashed(oc, o, u, Earth.sight, 2.6f) else { var t = 0.02; while (t < 1 && land.clear(c, mix(c, e, t))) t += 0.01; val x = plot.at(mix(c, e, t)); dashed(oc, x, u, Hue.bad, 2.6f); for (d in listOf(45.0, 135.0)) drawLine(Hue.bad, x - ray(d) * (7 * u), x + ray(d) * (7 * u), 3.4f * u, androidx.compose.ui.graphics.StrokeCap.Round) }
        if (turn != null && m != null && n != null) { val g = 180.0 * ease(turn); val t = listOf(c, m, n).map { plot.at(spin(it, n, g)) }; if (turn >= 1f) { val all = listOf(oa, plot.at(m), t[1], ob); shape(all, LEMON.copy(alpha = 0.35f)); shape(all, Hue.word, androidx.compose.ui.graphics.drawscope.Stroke(2.4f * u)) }; shape(t, LEMON.copy(alpha = 0.80f)); shape(t, Hue.word, androidx.compose.ui.graphics.drawscope.Stroke(3 * u)); tape(plot.at(n), t[1], u) }
        if (m != null && n != null) { val om = plot.at(m); val on = plot.at(n); tape(om, on, u); if (laid > 0) { val half = plot.at(mid(land.a, land.b)); tape(mix(om, oa, laid), mix(on, half, laid), u); tape(mix(om, half, laid), mix(on, ob, laid), u) }; if (tapeSays != null) { val d = (on - om) / (on - om).getDistance().coerceAtLeast(1f); val away = Offset(d.y, -d.x); stamp(set, tapeSays, (om + on) / 2f + away * ((17 + 12 * abs(d.y)) * u), u, Hue.word); if (turn == 1f) stamp(set, tapeSays, on + (on - om) / 2f + away * (17 * u), u, Hue.word) } }
        for ((i, p) in listOf(m, n).withIndex()) if (p != null) { val o = plot.at(p); if (ticks && kotlin.math.abs(pegs[i]!! - 0.5) < 1e-6) { val e = if (i == 0) oa else ob; strokes(oc, o, i + 1, u, if (i == 0) Hue.one else Hue.two); strokes(o, e, i + 1, u, if (i == 0) Hue.one else Hue.two) }; peg(o, u); if (onSlide != null && i == 1) drawCircle(Hue.word, 13 * u, o, style = androidx.compose.ui.graphics.drawscope.Stroke(2.6f * u)); stamp(set, if (i == 0) "M" else "N", o + Offset((if (i == 0) -19 else 19) * u, 0f), u, size = 13f) }
        flag(set, oa, "A", u, Hue.bad); flag(set, ob, "B", u, Hue.cobalt, left = true); if (base != null) stamp(set, base, plot.at(mid(land.a, land.b)) - Offset(0f, 18 * u), u, Hue.two); walker(oc, u, held == 1); stamp(set, "C", oc + Offset(0f, 23 * u), u, size = 14f) }
    if (onWalk != null) { QuietSpot("You, at C", plot.at(c)) { arrows = !arrows }; if (arrows) Arrows("Walk", Modifier.align(if (c.x > 50) Alignment.BottomStart else Alignment.BottomEnd)) { x, y -> onWalk(land.walk(c + P(x * 8.0, y * 8.0))) } }
    if (onHelp != null) for (i in 0..1) if (pegs.getOrNull(i) == null) QuietSpot("Half-way from C to ${"AB"[i]}", plot.at(mid(c, if (i == 0) land.a else land.b))) { onHelp(i) } }
private fun Country.clear(c: P, q: P) = !hill.holds(q) && sees(c, q)

/** How far through the hill? Walk to where both flags are seen, peg half-way twice, and the tape between the pegs is half the tunnel, however far back you stand. On a later visit the far flag is lost in fog, and the tape alone must say where it is. */
@Composable
internal fun RoundHillWay(stage: Stage) { val back = stage.depth >= 3; var step by remember { mutableIntStateOf(if (back) 6 else 0) }; val far = remember { listOf(280, 240, 320, 360, 200).random(stage.rng) }; val land = remember { Country(far / 100.0, false) }; var c by remember { mutableStateOf(if (back) P(34.0, -56.0) else P(6.0, -24.0)) }; var pegs by remember { mutableStateOf(if (back) listOf<Double?>(0.5, 0.5) else listOf<Double?>(null, null)) }; val sounds = LocalSounds.current; val metres = far / 2
    var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<Int?>(null) }; var bet by remember { mutableStateOf<String?>(null) }; var from by remember { mutableStateOf(c) }; val run by rememberRun(given, stage.still, 1400); val settle by rememberRun(pegs.all { it != null }, stage.still, 600); val sees = land.open(c); val gone = (from far mid(land.a, land.b)).let { d -> (c far mid(land.a, land.b)) / d }; var nearly by remember { mutableIntStateOf(0) }
    val live = pegs.map { it?.let { t -> t + (0.5 - t) * ease(settle) } }; val answered = given; val all = pegs.all { it != null }; val moved = step >= 3 && (gone >= 1.7 || c.y <= 1.6 * from.y); val tapeAt = if (all && settle >= 1f) "$metres m" else null
    fun put(i: Int, t: Double, mine: Boolean) { if (pegs[i] != null) return; pegs = pegs.toMutableList().also { it[i] = t }; if (mine) { val l = land.metres(c far (if (i == 0) land.a else land.b)); if (stage.estimated(Sense.LENGTH, t * l, l / 2)) nearly++ }; sounds.thud() }
    if (step == 6) { Fog(stage, metres) { step = 3; stage.asked() }; return }
    if (step == 5) { var spun by remember { mutableStateOf(false) }; val go by rememberRun(spun, stage.still, 1500); val there = go >= 1f
        Floor(if (there) "C landed on B: a 'parallelogram'! So two tapes 'always' equal AB." else "Why always half? Spin the triangle at C 'half a turn' about N.", Earth.grass, room = 119.dp, pad = { if (there) { Bar { Slip("MN ∥ AB"); Slip("MN = ½AB") }; Go("Go on") { step = 4 } } else Pick("Half turn") { spun = true; sounds.pop() } }) { MapScene(land, c, null, listOf(0.5, 0.5), "$metres m", sights = false, base = "$far m", turn = go) }; return }
    if (step == 4) { val q = remember { Make.half(stage.rng, if (stage.level() > 0.35) Half.Ask.UNEVEN else Half.Ask.TAPE, stage.world) }; AskView(stage, q) { stage.done(Keep.middles("$metres m between the half-way pegs, so $far m through the hill.")) }; return }
    val say = when (step) { 0 -> if (!sees && land.both(c)) "Both flags! But a tape here would hit the hill. Step 'back' a little." else if (sees) "From here you see 'both' flags. Stand here?" else "A tunnel must join A and B. Walk to where you see 'both' flags."; 1 -> if (all) "Now the pegs are 'exactly' half-way. The tape says '$metres m'." else "By eye, tap both lines: a peg 'half-way' to A, one half-way to B."
        2 -> if (answered == null) "The tape says $metres m. So how long is the 'tunnel' from A to B?" else (if (answered == far) "Yes: '$far m'." else if (answered == metres) "One tape gets only 'half-way'." else "Not $answered m.") + " Two tapes reach exactly from A to B."
        else -> if (bet == null) "Walk back 'twice as far' and peg half-way again. The new tape is…" else if (moved) (if (bet == "same") "The 'same', as you said: A and B 'never moved'." else "Still '$metres m': the lines grew, but A and B 'never moved'.") else "Walk C 'down' the map, far away from the hill." }
    Floor(say, Earth.grass, pad = { when (step) { 0 -> Go("Stand here", sees) { step = 1; from = c }; 1 -> if (all) Go("Go on", settle >= 1f) { step = 2; stage.asked() } else Pick("Peg it for me") { put((0..1).first { pegs[it] == null }, 0.5, false) }
        2 -> if (answered == null) Number(typed, " m", { typed = it }) { n -> given = n; val q = Half(far, Half.Ask.BASE); stage.answered(q, "$n", stage = 3); if (n == far) sounds.good() else sounds.thud() } else { Bar { Slip("MN = ½AB"); Slip("$metres = ½ × $far") }; Go("Walk further back", run >= 1f) { step = 3; from = c; stage.asked() } }
        else -> if (bet == null) Bar { for ((id, t) in listOf("longer" to "Longer", "same" to "The same", "shorter" to "Shorter")) Pick(t, wide = 84.dp) { bet = id; val q = Half(far, Half.Ask.MOVED); stage.answered(q, if (id == "same") q.answer else if (id == "longer") "$far" else "shorter", guess = 0.33, stage = 3) } } else if (moved) Go("Go on") { step = if (back) 5 else 4 } else Pick("Walk back for me") { c = land.walk(mid(land.a, land.b) + (from - mid(land.a, land.b)) * 2.0) } } }) {
        MapScene(land, c, /* Not so far down yet that nobody could walk twice as far. */ if (step == 0) { p -> c = P(p.x, maxOf(p.y, -70.0)) } else if (step == 3 && bet != null) { p -> c = p } else null, if (step == 0) emptyList() else live, tapeAt, laid = if (step == 2 && answered != null) ease(run) else 0f, base = if (answered != null || back) "$far m" else null, onTap = if (step == 1 && !all) { i, t -> put(i, t, true) } else null, onHelp = if (step == 1 && !all) { i -> put(i, 0.5, false) } else null, old = if (step == 3 && bet != null) from else null) } }
