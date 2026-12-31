package org.navgurukul.geometry.g08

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A lead-lined window at night, lit from behind. */
internal object Lead { val night = Brush.verticalGradient(listOf(Color(0xFF1B2233), Color(0xFF2C2438))); val nightFlat = Color(0xFF242338); val line = Color(0xFF0E131C); val shine = Color(0xFF5D6B80); val panes = listOf(Tint.AMBER, Tint.BLUE, Tint.ROSE, Tint.GREEN, Tint.VIOLET) }

/** The smallest triangles and other panes between the lead lines, for colouring: each is one tint. */
internal fun cells(w: Win): List<String> = when (w.kind) { "leaning" -> listOf("ABD", "ADC"); "ladder" -> listOf("ABD", "AEC", "EDC"); "bow" -> listOf("AOC", "BOD"); "bow-cut" -> listOf("AOC", "BOF", "FOD"); else -> listOf("BOC", "DBO", "ECO", "ADOE") }

/**
 * Where the numbers of the corners [ks] go: along the middle of each, as near its point as it fits between the lines ([Win.roomy] keeps that much room). Two that
 * would lie on each other move along their own corners, never past the next line. All that the window can come to show is placed at once, the tightest first, so no
 * number moves when another is found.
 */
internal fun numbersIn(w: Win, ks: Collection<String>, u: Float, at: (Char) -> Offset): Map<String, Offset> { class Way(val k: String) { val c = at(k[1]); val x = at(k[0]) - c; val y = at(k[2]) - c; val a = x.getDistance(); val b = y.getDistance(); val m = (x / a + y / b).let { it / it.getDistance() }; val half = w.size(k) * PI / 360
        val best = (15 / sin(half)).toFloat() * u + 7 * u; val most = maxOf(best, (2 * a * b * cos(half) / (a + b)).toFloat() - 9 * u); val least = minOf(best, 25 * u) }
    val put = HashMap<String, Offset>(); val sure = (w.given + w.route.map { it.first }).filter { !w.split(it) }
    for (q in sure.map(::Way).sortedBy { it.most - it.least } + ks.filter { it !in sure }.map(::Way)) { val far = (0..14).asSequence().flatMap { sequenceOf(q.best + it * 4 * u, q.best - it * 4 * u) }.filter { it in q.least..q.most }.map { q.c + q.m * it }
        put[q.k] = far.firstOrNull { p -> put.values.none { meets(it, p, u) } } ?: far.maxBy { p -> put.values.minOf { (it - p).getDistance() } } }
    return put.filterKeys { it in ks } }
/** The window. [known] corners show their number, [ask] shows a question mark; [lit] is the one triangle in use, and the rest goes pale. */
internal fun DrawScope.leaded(w: Win, at: Map<Char, P>, v: View, u: Float, set: GeoSetter, known: Set<String>, ask: String?, lit: String? = null, glow: Set<String> = emptySet()) { fun p(c: Char) = v.at(at.getValue(c))
    val dim = lit != null
    cells(w).forEachIndexed { i, c -> val path = pathOf(c.map(::p)); val t = Lead.panes[i % 5]; val b = path.getBounds(); drawPath(path, Brush.radialGradient(listOf(t.light, t.glass, t.glass), b.center, maxOf(b.width, b.height) * 0.7f), alpha = if (dim) 0.26f else 0.92f)
        clipPath(path) { for (k in 0..5) { val x = b.left + b.width * k / 5f; drawLine(Color.White.copy(alpha = if (dim) 0.05f else 0.13f), Offset(x, b.top), Offset(x + 26 * u, b.bottom), 3 * u) } } }
    if (lit != null) { val path = pathOf(lit.map(::p)); drawPath(path, Color(0xFFFFF0C4), alpha = 0.92f) }
    for (r in w.rows) { val a = p(r.first()); val b = p(r.last()); val d = (b - a) / (b - a).getDistance() * (3f * u); drawLine(Lead.line, a - d, b + d, 7 * u, StrokeCap.Round); drawLine(Lead.shine.copy(alpha = 0.7f), a - d, b + d, 1.5f * u, StrokeCap.Round) }
    if (lit != null) drawPath(pathOf(lit.map(::p)), Hue.sun, style = Stroke(5 * u, join = StrokeJoin.Round)); for (c in at.keys) { drawCircle(Lead.line, 5.5f * u, p(c)); drawCircle(Lead.shine, 2.4f * u, p(c)) }
    /** Just inside corner [k], or outside it: what lies there decides whether dark or light writing can be read. */
    fun spot(k: String, off: Double = 22.0): P { val c = at.getValue(k[1]); return c + ((at.getValue(k[0]) - c).unit + (at.getValue(k[2]) - c).unit).unit * (off * u / v.u) }
    fun inkOn(k: String, off: Double = 22.0): Color { val q = spot(k, off); val onLit = lit != null && within(q, lit.map { at.getValue(it) }); return if (onLit || !dim && cells(w).any { c -> within(q, c.map { at.getValue(it) }) }) Hue.ink else Color(0xFFF7F3EC) }
    for (k in known + listOfNotNull(ask)) { val c = p(k[1]); val a = (at.getValue(k[0]) - at.getValue(k[1])).dir; val b = (at.getValue(k[2]) - at.getValue(k[1])).dir; val from = if (norm(b - a) < 180) a else b; val wide = min(norm(b - a), norm(a - b)); if (k in glow) drawPath(wedge(c, from, wide, 44 * u), Hue.sun.copy(alpha = 0.62f))
        // A corner with another line running through it gets an arc from arm to arm and its number outside, so that it is not read as one of its parts.
        if (w.split(k)) { val r = 17 * u; val pale = lit != null && within(spot(k), lit.map { at.getValue(it) }); drawArc(if (pale) Color(0xFFFFF0C4) else Lead.line, -from.toFloat(), -wide.toFloat(), false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(4.4f * u)); drawArc(if (pale) Hue.ink else Color.White, -from.toFloat(), -wide.toFloat(), false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(2 * u)); val q = k !in known; val ink = inkOn(k, -21.0); stamp(set, if (q) "?" else "${w.size(k)}°", v.at(spot(k, -21.0)), u, if (!q) ink else if (ink == Hue.ink) Hue.ruby else Hue.sun, Color.Transparent, size = if (q) 25f else 18f) } }
    // Every number, and the question mark, has a pale ground of its own, so it can be read on lit glass, on pale glass and at the edge of the night.
    val spots = numbersIn(w, (known + listOfNotNull(ask)).filter { !w.split(it) }, u, ::p)
    for ((k, q) in spots) if (k in known) stamp(set, "${w.size(k)}°", q, u, Hue.ink, Color(0xE6FFF6DF), size = 15f) else stamp(set, "?", q, u, Hue.ruby, Color(0xFFFFF6DF), size = 22f) }

/** Depth 3: watch one, finish one, do one alone. Depth 4: a window with no numbers; choose which two corners to measure, work it out from them, then do a harder one alone. */
@Composable
internal fun TraceWay(stage: Stage) { var round by remember { mutableIntStateOf(0) }; val deep = stage.depth >= 4; var chosen by remember { mutableStateOf<List<String>>(emptyList()) }; val sat = remember { arrayOfNulls<Fig>(1) }
    val wins = remember { val hard = listOf("two-cuts", "ladder", "bow-cut").random(stage.rng); if (deep) { val w = Win.make(stage.rng, listOf("leaning", "bow").random(stage.rng)); listOf(w, w, Win.make(stage.rng, hard)) } else listOf("leaning", "bow", hard).map { Win.make(stage.rng, it) } }
    androidx.compose.runtime.key(round) { if (deep && round == 0) Measure(stage, wins[0], remember { sitWindow(stage, wins[0]).also { sat[0] = it } }) { chosen = it; round = 1 } else TraceOne(stage, wins[round], round, from = if (deep && round == 1) chosen else wins[round].given, sat = if (deep && round == 1) sat[0] else null) { if (round < 2) round++ else stage.done(Keep.trace(Chase(wins[2], false).sum)) } } }

/** No number is written. Tapping a corner measures it, and only two may be measured: do they settle the '?'. The corner that would make it easy is painted over. */
@Composable
private fun Measure(stage: Stage, w: Win, fig: Fig, next: (List<String>) -> Unit) { val picked = remember { mutableStateListOf<String>() }; var misses by remember { mutableIntStateOf(0) }; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val veil = remember { w.veiled }; val free = remember { w.keys.filter { it != w.goal && it != veil } }
    val two = picked.size == 2; val enough = two && w.enough(picked)
    fun tap(k: String) { if (enough) return; if (k in picked) { picked -= k; sounds.note(440.0, 90) } else if (picked.size < 2) { picked += k; buzz(); if (picked.size == 2) { if (w.enough(picked)) sounds.good() else { misses++; sounds.thud() } } else sounds.note(660.0) } }
    val say = when { enough -> "These two are 'enough'. Now work out the '?'."; two -> if (misses > 1) "Not enough yet. Which corner would 'tell' you the painted one?" else "With these two, the '?' could still be many sizes."; picked.size == 1 -> "That one is ${deg(w.size(picked[0]))}. Which 'second' corner will settle the '?'"; else -> "No numbers yet. 'Tap' two corners that will give you the '?'." }
    Floor(say, Lead.night, light = true, high = ONE, pad = { if (enough) Go("Work it out") { next(picked.toList()) } else if (two) Tab("Take both back") { picked.clear() } }) {
        val d = LocalDensity.current.density; val box = Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val v = remember(box) { View.fit(fig.ps, box, 38 * d, 60 * d) }; fun p(c: Char) = v.at(fig.pts.getValue(c))
        /** Where a corner is touched: inside it, or outside when a line runs through it. */
        fun spot(k: String): Offset { val c = p(k[1]); val a = p(k[0]) - c; val b = p(k[2]) - c; val m = a / a.getDistance() + b / b.getDistance(); return if (m.getDistance() < 0.01f) c else c + m / m.getDistance() * (if (w.split(k)) -22 * d else seat(w.size(k).toDouble(), 13 * d, 26 * d, 52 * d)) }
        Canvas(Modifier.fillMaxSize().testTag("measure").semantics { contentDescription = "A window of lead lines. " + picked.joinToString("") { "Corner ${it.toList().joinToString(" ")} is ${w.size(it)} degrees. " } + "Wanted: corner ${w.goal.toList().joinToString(" ")}. Corner ${veil.toList().joinToString(" ")} is painted over." }.finger(
            onDown = { true }, onUp = { at, _ -> free.minByOrNull { (spot(it) - at).getDistance() }?.takeIf { (spot(it) - at).getDistance() < 34 * d }?.let(::tap) })) { val u = d; leaded(w, fig.pts, v, u, set, picked.toSet(), w.goal, glow = picked.toSet())
            val c = p(veil[1]); val a = (fig.pts.getValue(veil[0]) - fig.pts.getValue(veil[1])).dir; val b = (fig.pts.getValue(veil[2]) - fig.pts.getValue(veil[1])).dir; val from = if (norm(b - a) < 180) a else b; val wide = min(norm(b - a), norm(a - b)); val blot = RIMS[1].shard(c, from, wide, 40 * u); drawPath(blot, Color(0xFF5A3D2B)); drawPath(blot, Color(0xFFCFA98B), style = Stroke(1.6f * u)); drawCircle(Lead.line, 5.5f * u, c); drawCircle(Lead.shine, 2.4f * u, c)
            if (!enough) for (k in free) if (k !in picked && picked.size < 2) { val q = spot(k); drawCircle(Color.White.copy(alpha = 0.85f), 10 * u, q); drawCircle(Hue.ink, 10 * u, q, style = Stroke(1.6f * u)); drawCircle(Hue.ink, 2.6f * u, q) } }
        if (!enough) for (k in free) QuietSpot("Corner ${k.toList().joinToString(" ")}", spot(k), 36.dp) { tap(k) } } }

/** One window. [round] 0 is shown, 1 is begun for the learner, 2 is theirs alone, and is reported. [from]: the corners whose size is written at first. */
@Composable
internal fun TraceOne(stage: Stage, w: Win, round: Int, from: List<String> = w.given, /** How the window already hangs. */ sat: Fig? = null, next: () -> Unit) { val fig = remember { sat ?: sitWindow(stage, w) }; val known = remember { mutableStateListOf<String>().also { it += from } }; var tri by remember { mutableStateOf<String?>(null) }; var pick by remember { mutableStateOf<String?>(null) }; var number by remember { mutableStateOf<Int?>(null) }; var typed by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }; var hints by remember { mutableIntStateOf(0) }; var slips by remember { mutableIntStateOf(0) }; var told by remember { mutableStateOf(false) }; /** The first wrong number written at the '?' itself. */ var missed by remember { mutableStateOf<String?>(null) }; /** Wrong numbers in a row for one corner. */ var again by remember { mutableIntStateOf(0) }
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val done = w.goal in known; var shown by remember { mutableIntStateOf(0) }; var pen by remember { mutableFloatStateOf(if (stage.still) 1f else 0f) }; val path = remember { mutableStateListOf<Char>() }; var finger by remember { mutableStateOf<Offset?>(null) }
    LaunchedEffect(Unit) { stage.asked(); if (round == 1 && from == w.given) { val (k, _) = w.route[0]; known += k; note = "One step is done: ${deg(w.size(k))}. Now 'trace' the triangle that has the '?'." } }
    /** A triangle that holds this corner, best one whose other two are known. */
    fun triFor(k: String) = w.tris.filter { k in w.cornersOf(it) }.maxByOrNull { t -> (w.cornersOf(t) - k).count { it in known } * 10 - w.tris.indexOf(t) }
    fun choose(t: String) { tri = t; val open = w.cornersOf(t).filter { it !in known }; pick = if (open.size == 1) open[0] else null; typed = ""; number = null; sounds.note(660.0); buzz()
        again = 0; note = if (open.isEmpty()) "You know all of this one already. Trace another." else if (open.size == 1) "You know 'two' of its corners. How big is the third?" else if (open.size == 2) "Only one corner is known here. Trace another, or 'tap' a corner." else "No corner is known here. Trace another." }
    fun check(n: Int) { val k = pick ?: return; if (n == w.size(k)) { if (w.ways(k, known.toSet()).isEmpty()) { sounds.note(500.0); note = "True, but nothing written here 'makes' it $n° yet. Find that first."; pick = null; tri = null } else { number = n; note = "'$n°'. What makes it so?" } }
        else { slips++; again++; if (k == w.goal && missed == null) missed = "$n"; sounds.thud(); val t = tri; val two = if (t != null && k in w.cornersOf(t)) (w.cornersOf(t) - k).filter { it in known } else emptyList(); val y = w.ways(k, known.toSet()).keys.firstOrNull(); note = if (again > 1 && y != null) (if (y == Why.ACROSS) "It is just as big as the corner 'across' the crossing." else "Work this out: '${sumOf(w, k to y, known.toSet()).substringBefore(" =")}'.") else if (two.size == 2) { val s = two.sumOf { w.size(it) } + n; "With $n° this triangle would make $s°, ${if (s < 180) "${180 - s}° too little" else "${s - 180}° too much"}." } else "Not $n°. Look along the lines: what lies beside it, or across?"; typed = "" } }
    fun because(y: Why) { val k = pick ?: return; val ways = w.ways(k, known.toSet()); if (y in ways) { known += k; sounds.good(); buzz(); pick = null; number = null; typed = ""; tri = null; note = if (k == w.goal) "" else "'${deg(w.size(k))}': ${y.plain}. Which triangle now?" }
        else if (y in w.ways(k, w.found + w.goal - k)) { sounds.note(500.0); note = "True too, but it needs a corner you have 'not found' yet." }
        else { slips++; sounds.thud(); note = if (y == Why.LOOKS) "Looks can fool you. Which 'rule' gives ${deg(w.size(k))}?" else "${deg(w.size(k))} is right, but why? Here ${ways.keys.first().plain}." } }
    LaunchedEffect(done) { if (done && round == 2 && !told) { told = true; val q = Chase(w, true); stage.answered(q, if (slips == 0) q.answer else missed ?: "after $slips slips", slips == 0, hints = hints, look = looks(fig.look, others = fig.others), stage = 3, turned = 0.0) } }

    val demo = round == 0; val step = w.route.getOrNull(shown); val awake = rememberAwake(); rememberFrames(awake = awake) { dt -> if (demo && step != null && pen < 1f) { pen = min(1f, pen + dt / 1.5f); awake.stir() } }
    val nudges = remember { Make.hints(Chase(w, false)) }
    fun litFor(k: String, y: Why): String? = if (y == Why.TRIANGLE || y == Why.OUTSIDE) w.tris.firstOrNull { x -> if (y == Why.TRIANGLE) k in w.cornersOf(x) && (w.cornersOf(x) - k).all { it in known } else w.ways(k, known.toSet())[y]!!.all { it in w.cornersOf(x) } } else null
    /** Points at the very next step, whatever kind it is. */
    fun help() { val (k, y) = w.shortest(known.toSet(), 4)?.firstOrNull() ?: return; val t = litFor(k, y); if (y == Why.TRIANGLE && t != null) { choose(t); return }; tri = t; pick = k; typed = ""; number = null; again = 0; sounds.note(660.0)
        note = when (y) { Why.OUTSIDE -> if (t != null) "It lies 'outside' the lit triangle: the two far corners together." else "This and the other far corner make the 'outside' one."; Why.STRAIGHT -> "This corner and the one beside it fill a 'straight' line."; Why.ACROSS -> "Look straight 'across' the crossing. That corner is just as big."; else -> "A line cuts a corner in 'two parts'. Together they make the whole." } }
    val say = when { demo && done -> "One triangle at a time, and the last corner gives in: '${deg(w.size(w.goal))}'."; demo && step != null -> if (pen < 1f) "Watch one. The finger 'traces' the triangle in use." else "${step.second.plain.replaceFirstChar { it.uppercase() }}. So this one is '${deg(w.size(step.first))}'."
        done -> if (slips == 0) "Out of a crowd of lines, 'one triangle at a time'." else "There it is: '${deg(w.size(w.goal))}'. One triangle at a time."; note.isNotEmpty() -> note; else -> if (round == 1) "Two corners are told. 'Trace' a triangle, or tap a corner to find." else "This one is yours. 'Trace' a triangle right round, to find the '?'." }
    Floor(say, Lead.night, light = true, high = if (demo) TWO else ONE, pad = {
        if (demo) { if (done) Go("Now finish one", onClick = next) else { if (pen >= 1f && step != null) Sum(sumOf(w, step, known.toSet()), true); Go("Go on", pen >= 1f) { known += step!!.first; shown++; pen = if (stage.still) 1f else 0f } } }
        else if (done) Go(if (round == 1) "Now one alone" else "Go on", onClick = next) else if (number != null) Bar { for (y in Why.entries) Tab(y.chip) { because(y) } }
        else if (pick != null) Degrees(typed, { typed = it }, 180) { check(it) } else Bar { if (tri != null) Tab("Show all") { tri = null; note = "Trace a triangle, right round." }; Tab("Nudge", says = "Give me a nudge") { hints++; tri = null; if (hints < 3) note = nudges[hints - 1] else help() } } }) {
        val d = LocalDensity.current.density; val box = Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val v = remember(box) { View.fit(fig.ps, box, 38 * d, 60 * d) }; fun p(c: Char) = v.at(fig.pts.getValue(c))
        val open = w.keys.filter { it !in known }
        fun visit(at: Offset) { val c = fig.pts.keys.minByOrNull { (p(it) - at).getDistance() } ?: return; if ((p(c) - at).getDistance() < 26 * d && path.lastOrNull() != c) { path += c; buzz(); val set = path.toSet(); val hit = w.tris.filter { x -> x.all { it in set } && set.all { s -> s in x || onEdge(w, x, s) } }.maxByOrNull { it.length }; if (hit != null && path.size > 3 && path.first() == path.last()) { path.clear(); choose(hit) } } }
        fun spot(k: String): Offset { val c = p(k[1]); val a = p(k[0]) - c; val b = p(k[2]) - c; val m = a / a.getDistance() + b / b.getDistance(); return c + (if (m.getDistance() < 0.01f) Offset.Zero else m / m.getDistance() * (32 * d)) }
        fun tapped(at: Offset) { val c = fig.pts.keys.minByOrNull { (p(it) - at).getDistance() }!!; if ((p(c) - at).getDistance() < 22 * d) { if (c !in path) path += c; val set = path.toSet(); w.tris.firstOrNull { x -> x.all { it in set } }?.let { path.clear(); choose(it) } ?: run { if (path.size >= 3) path.clear() } }
            else { path.clear(); open.filter { k -> tri == null || k in w.cornersOf(tri!!) }.minByOrNull { (spot(it) - at).getDistance() }?.takeIf { (spot(it) - at).getDistance() < 34 * d }?.let { k -> pick = k; typed = ""; number = null; again = 0; if (tri == null) triFor(k)?.let { x -> if ((w.cornersOf(x) - k).all { it in known }) tri = x }; note = "How big is the corner marked '?'" } } }
        Canvas(Modifier.fillMaxSize().testTag("window").wakes(awake).semantics { contentDescription = "A window of lead lines. " + known.joinToString(". ") { "Corner ${it.toList().joinToString(" ")} is ${w.size(it)} degrees" } + ". Wanted: corner ${w.goal.toList().joinToString(" ")}." }.finger(
            onDown = { at -> if (demo || done || number != null) return@finger false; finger = at; true }, onMove = { at, _ -> if (finger != null && (at - finger!!).getDistance() > 0) { finger = at; visit(at) } },
            onUp = { at, tap -> finger = null; if (tap) tapped(at) else { val set = path.toSet(); val hit = w.tris.filter { x -> x.all { it in set } && set.all { s -> s in x || onEdge(w, x, s) } }.firstOrNull(); path.clear(); if (hit != null) choose(hit) } })) { val u = d; val lit = if (demo) step?.let { litFor(it.first, it.second) }?.takeIf { pen >= 1f } else tri
            leaded(w, fig.pts, v, u, set, known.toSet() + (if (demo && pen >= 1f && step != null) listOf(step.first) else emptyList()), if (pick != null) pick else if (done || demo && pen >= 1f && step?.first == w.goal) null else w.goal, lit, glow = setOfNotNull(pick))
            if (demo && step != null && pen < 1f) { val x = litFor(step.first, step.second); val round3 = (x ?: step.first).map(::p).let { it + it.first() }; val legs = round3.zipWithNext(); val s = pen * legs.size; for ((i, l) in legs.withIndex()) { val f = (s - i).coerceIn(0f, 1f); if (f > 0) drawLine(Hue.sun, l.first, mix(l.first, l.second, f), 6 * u, StrokeCap.Round) }; val i = min(s.toInt(), legs.size - 1); val at = mix(legs[i].first, legs[i].second, s - i); drawCircle(Color(0x55FFFFFF), 22 * u, at); drawCircle(Color.White, 9 * u, at) }
            if (path.isNotEmpty()) { val q = path.map(::p); for ((a, b) in q.zipWithNext()) drawLine(Hue.sun, a, b, 6 * u, StrokeCap.Round); finger?.let { f -> drawLine(Hue.sun.copy(alpha = 0.7f), q.last(), f, 5 * u, StrokeCap.Round) }; for (c in q) drawCircle(Hue.sun, 9 * u, c) } }
        if (!demo && !done && number == null) { for (c in fig.pts.keys) QuietSpot("Point $c", p(c), 40.dp) { tapped(p(c)) }; for (k in open) QuietSpot("Corner ${k.toList().joinToString(" ")}, unknown", spot(k), 36.dp) { path.clear(); tapped(spot(k)) } } } }
/** Whether point [c] stands on a side of triangle [t]. */
private fun onEdge(w: Win, t: String, c: Char) = listOf(t[0] to t[1], t[1] to t[2], t[0] to t[2]).any { (a, b) -> w.rows.any { r -> val i = r.indexOf(a); val j = r.indexOf(b); val m = r.indexOf(c); i >= 0 && j >= 0 && m >= 0 && m in minOf(i, j)..maxOf(i, j) } }
/** Whether [q] lies in the pane with corners [ps], which has no dents. */
internal fun within(q: P, ps: List<P>): Boolean { val turns = ps.indices.map { i -> val a = ps[i]; val b = ps[(i + 1) % ps.size]; (b.x - a.x) * (q.y - a.y) - (b.y - a.y) * (q.x - a.x) }; return turns.all { it > 0 } || turns.all { it < 0 } }
/** One step written out. */
internal fun sumOf(w: Win, step: Pair<String, Why>, known: Set<String>): String { val (k, y) = step; val from = w.ways(k, known)[y].orEmpty().map { w.size(it) }; val n = w.size(k); return when (y) { Why.TRIANGLE -> "180° − ${from[0]}° − ${from[1]}° = $n°"; Why.STRAIGHT -> "180° − ${from[0]}° = $n°"; Why.ACROSS -> "${from[0]}° = $n°"
    Why.OUTSIDE, Why.PARTS -> if (from[0] + from[1] == n) "${from[0]}° + ${from[1]}° = $n°" else "${maxOf(from[0], from[1])}° − ${minOf(from[0], from[1])}° = $n°"; Why.LOOKS -> "" } }
