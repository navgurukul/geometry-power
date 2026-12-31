package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.min

// Four Corners Only: sew a bead on every flower, when each new bead must be the fourth corner of a parallelogram with three already there.

private val GROUND = Brush.verticalGradient(listOf(Color(0xFFF2A48D), Color(0xFFE0816F)))
private val FIRST = Color(0xFF2456C7); private val NEW = Color(0xFFE5304F)

/** What is on the cloth now. [sewn] of the stitches are done, [t] tells how far the next one is. [loose]: a bead without partners. [stock]: how many beads there were to begin with; those not laid yet wait below the cloth. */
private class Shown(val cloth: Cloth, val laid: List<Int>, val stitches: List<Stitch> = emptyList(), val sewn: Int = 0, val t: Float = 0f, val loose: Int? = null, val pale: Long = 0L, val stock: Int = 0)

@Composable
private fun BoxWithConstraintsScope.ClothTable(s: Shown, tap: ((Int) -> Unit)?) { val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val top = WIDE - 1.0; val plot = remember(w, h, s.stock > 0) { plotIn(Rect(0f, 0f, w, h - if (s.stock > 0) 40 * u else 0f), listOf(P.O, P(top, top)), 30 * u, 62 * u) }; Backdrop(plot) { cloth(plot, WIDE, u) }
    fun name(b: Int): String { return "${across(b)} across ${up(b)} up" }
    Canvas(Modifier.fillMaxSize().testTag("cloth").semantics { contentDescription = "Cloth with 6 by 6 spots. Beads: ${s.cloth.beads.joinToString { name(it) }}." + (if (s.cloth.marks.isEmpty()) "" else " Flowers: ${s.cloth.marks.joinToString { name(it) }}.") + (if (s.cloth.knots.isEmpty()) "" else " Knots: ${s.cloth.knots.joinToString { name(it) }}.") + (if (s.stock > 0) " ${s.stock - s.laid.size} beads left." else "") }) { fun at(b: Int): Offset { return plot.at(place(b)) }; val r = min(15 * u, plot.scale * 0.29f)
        if (s.stock > 0) { val y = plot.at(P.O).y + 46 * u; val gap = 34 * u; for (i in 0 until s.stock) { val o = Offset(size.width / 2 + (i - (s.stock - 1) / 2f) * gap, y); if (i < s.stock - s.laid.size) bead(o, r * 0.86f, NEW) else drawCircle(Hue.ink.copy(alpha = 0.45f), r * 0.80f, o, style = Stroke(1.8f * u, pathEffect = dashes(u * 0.6f))) } }
        for (b in s.pale.spots()) { val big = b in s.cloth.marks; drawCircle(Hue.leaf.copy(alpha = 0.38f), if (big) r * 1.75f else r * 0.75f, at(b)); drawCircle(Hue.leaf, if (big) r * 1.75f else r * 0.75f, at(b), style = Stroke(1.6f * u)) }; for (b in s.cloth.knots) knot(at(b), u); for (b in s.cloth.marks) flower(at(b), r * 1.18f, u)
        for ((i, st) in s.stitches.withIndex()) { if (i > s.sewn) break; val live = i == s.sewn; if (live && s.t <= 0f) break; val (a, q, e) = listOf(st.from, st.q, st.r).map(::place); val m = mid(q, e); val g = if (live) part(s.t, 0.25f, 0.85f) else 1f; val now = spin(a, m, 180.0 * g); val on = if (live) part(s.t, 0f, 0.2f) else 0.35f
            val o = listOf(a, q, place(st.at), e).map(plot::at); if (live || i == s.sewn - 1) { shape(o, Hue.marigold.copy(alpha = 0.30f * g)); shape(o, Hue.leaf.copy(alpha = 0.8f * g), Stroke(2.6f * u, join = StrokeJoin.Round)); drawLine(FIRST.copy(alpha = on), o[1], o[3], 2.6f * u, StrokeCap.Round); drawLine(NEW.copy(alpha = on), o[0], plot.at(now), 2.6f * u, StrokeCap.Round); drawCircle(Hue.cream, 5 * u, plot.at(m)); drawCircle(Hue.ink, 5 * u, plot.at(m), style = Stroke(2 * u)) }; if (live && g < 1f) bead(plot.at(now), r, NEW) }
        val lying = s.stitches.take(s.sewn).map { it.at }.toSet(); for (b in s.cloth.beads) bead(at(b), r, FIRST); for (b in lying) bead(at(b), r, NEW)
        s.loose?.let { b -> val best = near(s.cloth.beads + s.stitches.map { it.at }, b); if (best != null) { val (a, q, e) = listOf(best.from, best.q, best.r).map(::at); val m = (q + e) / 2f; drawLine(FIRST.copy(alpha = 0.7f), q, e, 2.4f * u, StrokeCap.Round); drawLine(Hue.bad, a, m, 3 * u, StrokeCap.Round); drawLine(Hue.bad, m, at(b), 3 * u, StrokeCap.Round, dashes(u)); drawCircle(Hue.cream, 5 * u, m); drawCircle(Hue.ink, 5 * u, m, style = Stroke(2 * u)); val p1 = place(best.from) far mid(place(best.q), place(best.r)); val p2 = place(b) far mid(place(best.q), place(best.r)); stamp(set, tidy(p1), (a + m) / 2f, u, Hue.bad, 13f); stamp(set, tidy(p2), (m + at(b)) / 2f, u, Hue.bad, 13f) } }
        for ((i, b) in s.laid.withIndex()) if (b !in lying) { val o = at(b); drawCircle(Color.White.copy(alpha = 0.86f), r, o); drawCircle(if (b == s.loose) Hue.bad else NEW, r, o, style = Stroke(2.6f * u)); val t = set.set("${i + 1}", org.navgurukul.geometry.kit.display(androidx.compose.ui.unit.TextUnit(16f, androidx.compose.ui.unit.TextUnitType.Sp), NEW)); t.draw(this, o - Offset(t.w / 2, t.h / 2)) } }
    if (tap != null) for (b in 0 until WIDE * WIDE) if (b !in s.cloth.beads && b !in s.cloth.knots) Spot((if (b in s.cloth.marks) "Flower" else "Spot") + " ${name(b)}" + if (b in s.laid) ", bead ${s.laid.indexOf(b) + 1}" else "", plot.at(place(b)), min(56f, plot.scale / u).dp) { tap(b) } }
/** Of all three-bead ways to spin, the one that lands nearest to [b]. */
private fun near(on: List<Int>, b: Int): Stitch? { var best: Stitch? = null; var low = 1e9; for (p in on) for (q in on) for (r in on) if (q < r && p != q && p != r && !Sewing.inLine(p, q, r)) { val d = (place(q) + place(r) - place(p)) far place(b); if (d in 1e-9..low) { low = d; best = Stitch(b, p, q, r) } }; return best }
private fun DrawScope.knot(o: Offset, u: Float) { for (d in listOf(45.0, 135.0)) drawLine(Hue.woodDark, o - ray(d) * (8 * u), o + ray(d) * (8 * u), 5 * u, StrokeCap.Round); drawCircle(Hue.wood, 5.4f * u, o); drawCircle(Color.White.copy(alpha = 0.35f), 1.6f * u, o - Offset(1.4f * u, 1.6f * u)) }
/** A flower outlined in thread, waiting for its bead. */
private fun DrawScope.flower(o: Offset, r: Float, u: Float) { for (i in 0..5) { val c = o + ray(i * 60.0 + 30) * (r * 0.78f); drawCircle(Hue.marigold.copy(alpha = 0.55f), r * 0.42f, c); drawCircle(Hue.brassDark, r * 0.42f, c, style = Stroke(1.6f * u)) }; drawCircle(Hue.cream, r * 0.62f, o); drawCircle(Hue.brassDark, r * 0.62f, o, style = Stroke(1.6f * u, pathEffect = dashes(u * 0.5f))) }

private enum class Phase { PLAN, SEWING, WON, MISSED, SHOWING, SHOWN }

/** One cloth, planned and sewn. The first *Sew* (or "It can't be done") is reported; with [again], a miss may be mended. */
@Composable
internal fun SewCloth(stage: Stage, q: Sew, again: Boolean, last: String = "Go on", onEnd: (Boolean) -> Unit) { var laid by remember { mutableStateOf(listOf<Int>()) }; var phase by remember { mutableStateOf(Phase.PLAN) }; var stitches by remember { mutableStateOf(listOf<Stitch>()) }; var loose by remember { mutableStateOf<Int?>(null) }; var told by remember { mutableStateOf(false) }; var hint by remember { mutableIntStateOf(0) }; var full by remember { mutableStateOf(false) }; var cant by remember { mutableStateOf(false) }; var ok by remember { mutableStateOf(false) }; var runs by remember { mutableIntStateOf(0) }
    val sounds = LocalSounds.current; val one = q.k == 1; val most = if (one) 6 else q.cloth.most; val all = remember { Sewing.open(q.cloth.beads, bits(q.cloth.knots)) }; val run by rememberRun(runs, stage.still, 1000 * stitches.size.coerceAtLeast(1)); val sewn = (run * stitches.size + 1e-4f).toInt().coerceAtMost(stitches.size); LaunchedEffect(Unit) { stage.asked() }
    LaunchedEffect(sewn) { if (runs > 0 && sewn > 0) sounds.note(392.0 + 70 * sewn, 200, 0.25f) }; val over = run >= 1f
    LaunchedEffect(over, runs) { if (over && phase == Phase.SEWING) { phase = if (ok) Phase.WON else Phase.MISSED; if (ok) sounds.good() else sounds.thud() } else if (over && phase == Phase.SHOWING) phase = Phase.SHOWN }
    fun report(given: String, right: Boolean) { if (!told) { told = true; stage.answered(q, given, right, hints = hint, stage = 3) } }
    fun sew(ls: List<Int>, to: Phase) { val order = if (one) ls.filter { it in all }.map { d -> Sewing.holds(d, bits(q.cloth.beads))!! } else Sewing.sew(q.cloth, ls).first; stitches = order; loose = null; phase = to; runs++ }
    fun go() { ok = q.right(laid); report(Sew.write(laid), ok); val left = if (one) laid.filter { it !in all } else Sewing.sew(q.cloth, laid).second; sew(laid, Phase.SEWING); loose = left.firstOrNull() }
    fun show() { cant = false; val way = if (one) all.spots() else Sewing.fewest(q.cloth)?.let { Sewing.answers(q.cloth, it).first() } ?: emptyList(); laid = way; sew(way, Phase.SHOWING) }
    fun never() { cant = true; ok = !q.can; report("can't", ok); stitches = emptyList(); if (ok) { sounds.good(); phase = Phase.WON } else { sounds.thud(); phase = Phase.MISSED } }
    val gone = stitches.size
    val say = when (phase) { Phase.PLAN -> if (full) "You have only '$most' beads. Tap one to take it off." else q.say(stage.depth); Phase.SEWING -> "Each bead looks for its 'three'…"
        Phase.WON -> if (cant) "Right! Beads only land on 'green' spots, and a flower is on none." else if (one) "All 'three'! Each bead can spin over the middle of the other two." else "Every flower has its bead, and every bead its 'three' partners."
        Phase.MISSED -> if (cant) "It 'can' be done. Do you want to look, or find it yourself?" else if (loose != null) (if (one) "This one hangs 'loose': its two threads are not equal." else "Bead ${laid.indexOf(loose) + 1} finds 'no' three partners. Its thread hangs loose.") else if (one) "Good, but there are more. 'Any' of the three can spin." else "All of them hold, but a 'flower' is still empty."
        Phase.SHOWING -> "One way. Watch which bead 'spins' over which middle."; Phase.SHOWN -> if (one) "Three spots: each bead spun over the 'middle' of the other two." else "That was one way. Beads 'far apart' make the long throws." }
    Floor(say, GROUND, more = if (phase == Phase.PLAN && hint > 0) q.hints[hint - 1] else "", pad = { when (phase) {
        Phase.PLAN -> Bar { Go("Sew", laid.isNotEmpty()) { go() }; if (q.doubt) Pick("Can't be done", onClick = ::never); if (hint < q.hints.size) Pick("Hint", says = "Give me a hint") { hint++ } }
        Phase.WON -> Go(last) { onEnd(true) }; Phase.MISSED -> Bar { if (again) Go(if (cant) "I'll find it" else "Mend it") { phase = Phase.PLAN; stitches = emptyList(); loose = null; cant = false }; Pick("Show me", onClick = ::show); if (!again) Go(last) { onEnd(false) } }
        Phase.SHOWN -> Go(last) { onEnd(false) }; else -> {} } }) {
        val n = if (phase == Phase.PLAN) 0 else sewn; val t = if (phase == Phase.SEWING || phase == Phase.SHOWING) (run * gone - sewn).coerceIn(0f, 1f) else 0f
        ClothTable(Shown(q.cloth, laid, if (phase == Phase.PLAN) emptyList() else stitches, n, t, if (phase == Phase.MISSED) loose else null, if (cant && phase == Phase.WON) Sewing.green(q.cloth) else 0L, if (one) 0 else most), if (phase == Phase.PLAN) { b -> full = false; if (b in laid) laid = laid - b else if (laid.size < most) { laid = laid + b; sounds.pop() } else full = true } else null) } }

@Composable internal fun SewOnce(stage: Stage, q: Sew, onDone: () -> Unit) = SewCloth(stage, q, again = false) { onDone() }

/** The game: cloths that grow, some of them impossible, and at last a cloth of one's own. */
@Composable
internal fun FourCorners(stage: Stage) { var level by remember { mutableIntStateOf((1 + stage.level() * 5).toInt().coerceIn(1, 5)) }; var round by remember { mutableIntStateOf(0) }; var own by remember { mutableStateOf(false) }; var ask by remember { mutableStateOf(false) }
    if (own) { MakeCloth(stage) { stage.done(Keep.fits("Spin one bead over the middle of two others: that is the fourth corner.")) }; return }
    if (ask) { Rest(level, { ask = false; round++ }, { own = true }, { stage.done(Keep.fits("Spin one bead over the middle of two others: that is the fourth corner.")) }); return }
    key(round) { val q = remember { if (level >= 5) Make.sew(stage.rng, 4, true) else Make.sew(stage.rng, level) }; /* A cloth that was not found makes the next one a little easier. */ SewCloth(stage, q, again = true, last = "Next") { won -> level = (if (won) level + 1 else level - 1).coerceIn(1, 5); if (round % 3 == 2) ask = true else round++ } } }
@Composable
private fun Rest(level: Int, more: () -> Unit, make: () -> Unit, stop: () -> Unit) = Floor("Another cloth, or sew a puzzle of 'your own'?", GROUND, pad = { Go("Another cloth", onClick = more); Bar { Pick("Make my own", onClick = make); Pick("Enough for now", onClick = stop) } }) { val c = remember { Sewing.CHECKED }; ClothTable(Shown(c, emptyList(), listOf(Stitch(spot(1, 2), spot(2, 3), spot(0, 4), spot(3, 1))), 1), null) }

/** Three beads and one or two flowers, wherever the learner likes; the phone looks for the fewest beads that fill them. */
@Composable
internal fun MakeCloth(stage: Stage, onDone: () -> Unit) { var beads by remember { mutableStateOf(listOf<Int>()) }; var marks by remember { mutableStateOf(listOf<Int>()) }; var asked by remember { mutableIntStateOf(0) }; var way by remember { mutableStateOf<List<Int>?>(null) }; var found by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val c = Cloth(beads, emptyList(), marks, 5); val row = beads.size == 3 && Sewing.inLine(beads[0], beads[1], beads[2])
    LaunchedEffect(asked) { if (asked > 0) { way = withContext(Dispatchers.Default) { Sewing.fewest(c)?.let { Sewing.answers(c, it).first() } }; found = true } }
    val stitches = way?.let { Sewing.sew(c, it).first } ?: emptyList(); val run by rememberRun(if (found) asked else 0, stage.still, 1000 * stitches.size.coerceAtLeast(1)); val sewn = (run * stitches.size + 1e-4f).toInt().coerceAtMost(stitches.size)
    val say = when { found && way == null -> if (marks.all { it in Sewing.green(c) }) "'Five' beads are not enough. On green spots, more might do." else "It 'can't' be done: beads only land on green, and a flower is not."; found && way!!.isEmpty() -> "It is full already!"; found -> "The fewest is '${way!!.size}'. Can a friend find ${if (way!!.size == 1) "it" else "them"}?"; row -> "Those three stand in 'one row', and no bead can join them. Move one."; beads.size < 3 -> "Your own cloth. Tap three spots for the first 'beads'."; marks.isEmpty() -> "Now tap one or two spots for 'flowers'."; else -> "How few beads can fill ${if (marks.size > 1) "them" else "it"}? Guess first." }
    Floor(say, GROUND, pad = { if (found) Bar { Go("Finish", onClick = onDone); Pick("New cloth") { beads = emptyList(); marks = emptyList(); way = null; found = false; asked = 0 } } else Bar { Go("Find the fewest", marks.isNotEmpty() && !row) { asked++ }; if (beads.isNotEmpty()) Pick("Clear") { beads = emptyList(); marks = emptyList() } } }) {
        ClothTable(Shown(c, way ?: emptyList(), stitches, sewn, (run * stitches.size - sewn).coerceIn(0f, 1f), pale = if (found && way == null) Sewing.green(c) else 0L), if (found) null else { b -> sounds.pop(); if (beads.size < 3 || row) beads = (if (row) beads.dropLast(1) else beads) + b else if (b in marks) marks = marks - b else if (marks.size < 2) marks = marks + b }) } }
