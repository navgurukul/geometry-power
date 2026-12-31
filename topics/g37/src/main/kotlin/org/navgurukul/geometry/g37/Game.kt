package org.navgurukul.geometry.g37

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

// One Goes Tonight. The lamp has to stand all night, and one stone will be borrowed. A claim with only one way to stand is a claim that falls.

/** One night as a question: which stones last? Any choice that lasts is right. */
internal class Lend(override val cast: Cast, val night: Night, val level: Int) : Q("may-go", 0.34 + 0.09 * level, 3, if (level == 1) night.spare.size / 3.0 else night.wins.size.toDouble() / night.choices.size) { override val words get() = false; val one = level == 1
    fun say(xs: Collection<Int>) = xs.sorted().joinToString("; ") { cast.said[it] }
    fun right(xs: Collection<Int>) = if (one) xs.single() in night.spare else xs.toSet() in night.wins
    override val answer = if (one) say(listOf(night.spare.first())) else say(night.wins.first()); override val bugAnswers = emptyMap<String, String>() }

private const val NIGHTS = 4
private val DAWN = Air(Color(0xFFFFE3B8), Color(0xFF9CC3E6), Color(0xFF2B2430), Color(0xFFA0181F))
private enum class Hour { SET, NIGHT, FALLEN, MORNING }

@Composable internal fun OneGoes(stage: Stage) { var level by remember { mutableIntStateOf(1 + (stage.level() * 5.99).toInt().coerceIn(0, 5)) }; var no by remember { mutableIntStateOf(1) }; var lately by remember { mutableStateOf("") }; val met = remember { HashSet<String>() }; var keep by remember { mutableStateOf<Keepsake?>(null) }; var making by remember { mutableStateOf(false) }
    val home = { stage.done(keep ?: Keepsake("With only one way to stand, a claim falls when one stone goes. Look for a second way.", "1 way < 2 ways", "Some of my lamps fell at night.")) }
    if (making) MakeNight(stage, home) else key(no) { Evening(stage, level, lately, met, no) { falls, k, id, make -> lately = id; if (k != null) keep = k; level = (if (falls == 0) level + 1 else if (falls > 1) level - 1 else level).coerceIn(1, 6); if (make) making = true else if (no < NIGHTS) no++ else home() } } }

@Composable private fun Evening(stage: Stage, level: Int, lately: String, met: HashSet<String>, no: Int, end: (Int, Keepsake?, String, Boolean) -> Unit) { val sounds = LocalSounds.current; val buzz = rememberBuzz(); val d = px(); val names = rememberNames()
    val q = remember { Night.make(stage.rng, level, lately, met).also { met += it.name }.let { Lend(Cast.of(it.model, stage.pose(), stage.rng), it, level) } }; val night = q.night; val cast = q.cast; val m = cast.model; val one = q.one; val top = night.top; val goal = cast.said[top]
    var set by remember { mutableStateOf(if (one) night.stones.map<Int, Int?> { it } else List<Int?>(night.places) { null }) }; var lend by remember { mutableStateOf<Int?>(null) }; var hold by remember { mutableStateOf<Int?>(null) }; var hour by remember { mutableStateOf(Hour.SET) }; var out by remember { mutableStateOf<Int?>(null) }; var log by remember { mutableStateOf(emptyList<Pair<Int, String>>()) }; var falls by remember { mutableIntStateOf(0) }; var shown by remember { mutableStateOf(false) }; var told by remember { mutableStateOf(false) }; var to by remember { mutableStateOf<List<P>?>(null) }; var weak by remember { mutableStateOf<Int?>(null) }
    val sink = rememberRun(stage.still); val props = rememberRun(stage.still); val fall = rememberRun(stage.still); val hop = rememberRun(stage.still); var hopper by remember { mutableStateOf<Pair<Int, Rect>?>(null) }; var drag by remember { mutableStateOf<Pair<Int, Offset>?>(null) }
    LaunchedEffect(Unit) { stage.asked() }
    val chosen = set.filterNotNull(); val ready = if (one) lend != null else chosen.size == night.places; val gone = if (out == null) 0f else if (out == weak) part(sink.v, 0f, 0.5f) else part(sink.v, 0f, 0.2f) - part(sink.v, 0.88f, 1f); val rest = if (out != null && gone > 0.4f) chosen - out!! else chosen
    fun way(left: List<Int>) = m.prove(maskOf(left), top)!!.let { p -> (p.lastOrNull { it.br.twins } ?: p.last()).br.plain }
    fun down() { falls++; sounds.note(200.0); fall.go(900) { sounds.thud(); buzz(); hour = Hour.FALLEN } }
    fun borrow(i: Int, list: List<Int>, all: List<Int>) { if (i == list.size) { out = null; hour = Hour.MORNING; sounds.good(); return }; val f = list[i]; out = f; sounds.pop(); sink.set(0f)
        if (f == weak) sink.go(900, even = true) { log = log + (f to "it falls"); down() } else sink.go(2400, even = true) { log = log + (f to way(all - f)); sounds.note(330.0 + 55 * i); borrow(i + 1, list, all) } }
    fun goodnight(all: List<Int>, away: Int?) { val said = if (one) listOf(away!!) else all; val stood = m.stands(maskOf(all), top); val ok = q.right(said); if (!told) { told = true; stage.answered(q, q.say(said), ok, guess = q.guess, look = q.look, stage = q.stage) }
        hour = Hour.NIGHT; log = emptyList(); hold = null; hopper = null; weak = if (ok) null else if (one) away else if (stood) night.weak(all) else null; to = if (ok) null else cast.at(m.bend(maskOf(if (weak == null) all else all - weak!!), top)!!.ps); props.go(600) { if (!stood) down() else borrow(0, said, all) } }
    fun clear() { hour = Hour.SET; hold = weak; fall.set(0f); props.set(0f); sink.set(0f); out = null; to = null; log = emptyList() }
    fun show() { val all = if (one) chosen else night.wins.first().toList(); set = all; lend = if (one) night.spare.first() else null; shown = true; goodnight(all, lend) }
    fun keepsake() = if (one) Keepsake("A stone can go when the others find another way.", "${cast.list(chosen - lend!!)} ⇒ $goal", "'${cast.said[lend!!]}' was gone, and '$goal' still stood.") else Keepsake("Two ways to stand, and any one stone can go.", "any ${night.places - 1} of: ${cast.list(chosen)} ⇒ $goal", log.joinToString("; ") { (f, w) -> "without ${cast.said[f]}: $w" })
    val now = out; val holding = hour == Hour.NIGHT && now != null && now != weak && sink.v > 0.2f
    val words = when (hour) { Hour.SET -> if (one) (if (lend != null) "'${cast.said[lend!!]}' goes tonight. Would the other two still carry '$goal'?" else "The crew will borrow one stone tonight. Tap one that 'can go' while the lamp stays up.") else if (falls > 0) (if (weak == null) "Those stones never carried '$goal', even all together. What would?" else "What else could carry '$goal' on the night when '${cast.said[weak!!]}' is gone?") else "Tonight one stone will be borrowed, and nobody knows which. Fill ${night.places} places so that '$goal' stands anyway."
        Hour.NIGHT -> if (holding) "Without '${cast.said[now!!]}' it still stands: ${way(chosen - now)}." else if (now != null) "The crew borrows '${cast.said[now]}'." else "Goodnight. The props go away."
        Hour.FALLEN -> if (weak == null) "It fell before anything was borrowed. Look: these stones can all be true, and '$goal' false." else "Without '${cast.said[weak!!]}', all the rest can be true and '$goal' false. Look at the wall."
        Hour.MORNING -> if (one) "Morning, and the lamp still stands. '${cast.said[lend!!]}' could go." else "Morning, and the lamp still stands. Whichever stone went, the others had 'another way'." }
    Place(words, if (hour == Hour.MORNING) DAWN else Air.NIGHT, high = 74, pad = { when (hour) { Hour.SET -> Reach { if (falls > 1) Soft("Show me one", Air.NIGHT) { show() }; Go("Goodnight", enabled = ready) { goodnight(chosen, lend) } }; Hour.FALLEN -> Go("Clear up") { clear() }
        Hour.NIGHT -> if (sink.busy) Soft("Skip ahead", Air.NIGHT) { sink.skip() }
        Hour.MORNING -> { val k = if (shown) null else keepsake(); if (no == NIGHTS && level >= 4) Reach { Soft("Make a night", DAWN) { end(falls, k, m.id, true) }; Go("Go home") { end(falls, k, m.id, false) } } else Go(if (no < NIGHTS) "Next night" else "Go home") { end(falls, k, m.id, false) } } } }) { val size = constraints.box(); val w = size.width; val h = size.height
        val shade = remember { Path() }; val g = remember(size) { Floor(size, d, night.stones.size, night.places, one) }; val f0 = remember { Drawn2(cast, cast.even) }; val bent = to; val plot = remember(size, bent) { Plot.fit(Span.of(cast.even + (bent ?: emptyList())), g.wall.size, 31 * d).let { Plot(it.rect.translate(g.wall.topLeft), it.bounds) } }
        val f = if (bent == null || fall.v == 0f) f0 else remember(bent, fall.v) { Drawn2(cast, cast.even.zip(bent) { a, b -> a + (b - a) * fall.v.toDouble() }) }; val used = remember(rest, top) { if (rest.isEmpty()) emptySet() else m.prove(maskOf(rest), top)?.flatMap { it.legs }?.toSet() ?: emptySet() }
        fun home(s: Int): Rect { val i = set.indexOf(s); return if (i >= 0) g.seats[i] else g.tray[night.stones.indexOf(s)] }
        fun move(s: Int, into: Int?) { if (hour != Hour.SET || one) return; val from = drag?.takeIf { it.first == s }?.let { (_, o) -> Rect(o - Offset(home(s).width / 2, home(s).height / 2), home(s).size) } ?: home(s); val at = set.indexOf(s); val next = set.toMutableList(); if (at >= 0) next[at] = if (into != null) set[into] else null; if (into != null) next[into] = s; set = next; hold = s; hopper = s to from; hop.go(220) { hopper = null }; sounds.pop() }
        fun tap(s: Int) { if (hour != Hour.SET) return; if (one) { lend = if (lend == s) null else s; hold = lend; sounds.pop() } else if (s in chosen) move(s, null) else { val free = set.indexOf(null); if (free >= 0) move(s, free) else hold = s } }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A lamp on a plank that says ${cast.facts[top].spoken()}. " + (if (chosen.isEmpty()) "No stones under it yet." else "Under it: ${chosen.joinToString(", ") { cast.facts[it].spoken() }}.") + (if (log.isEmpty()) "" else " Tonight: " + log.joinToString(", ") { (s, t) -> "without ${cast.facts[s].spoken()}, $t" }); shows(Seen(hour.name, q) { o -> if (o is Int) home(o).center else g.seats["$o".toInt()].center }) }
            .fingerFor(hour to no, onDown = { o -> val s = night.stones.firstOrNull { home(it).inflate(3 * d).contains(o) }; if (hour == Hour.SET && s != null) { hold = s; if (!one) { hopper = null; drag = s to o } }; s != null }, onMove = { o, _ -> drag = drag?.copy(second = o) },
                onUp = { o, tapped -> val s = drag?.first ?: night.stones.firstOrNull { home(it).inflate(3 * d).contains(o) }; if (s != null) { if (tapped || one) { drag = null; tap(s) } else { val seat = g.seats.indices.minBy { (g.seats[it].center - o).getDistance() }.takeIf { o.y < g.floor + 14 * d && o.y > g.plank.top - 40 * d }; if (seat != null && set[seat] != s) move(s, seat) else if (seat == null && s in chosen) move(s, null) else { hopper = s to Rect(o - Offset(home(s).width / 2, home(s).height / 2), home(s).size); hop.go(220) { hopper = null } }; drag = null } } })) { plot.ink.clear()
            stars(size, hour == Hour.MORNING); drawRoundRect(Color(0x55000000), g.wall.topLeft + Offset(3 * d, 5 * d), g.wall.size, CornerRadius(8 * d)); drawRoundRect(Hue.wall, g.wall.topLeft, g.wall.size, CornerRadius(8 * d)); drawRoundRect(Hue.woodDark, g.wall.topLeft, g.wall.size, CornerRadius(8 * d), style = Stroke(4 * d))
            figureOn(plot, names, f, rest, hold?.let { cast.facts[it].parts() } ?: emptyList(), if (fall.v == 1f) cast.facts[top].parts() else emptyList(), hidden = fall.busy, paper = Hue.wall)
            if (hour == Hour.NIGHT && !one) { val n = chosen.size; val t = ((log.size + sink.v * (if (now == null) 0f else 1f)) / n).coerceIn(0f, 1f); drawCircle(Color(0xFFFFF3C9), 9 * d, Offset(mix(24 * d, w - 24 * d, t), g.wall.bottom + 34 * d - 14 * d * sin(PI.toFloat() * t))) }
            // The stage floor, and the two props that stand there by day.
            drawRect(if (hour == Hour.MORNING) Color(0xFFB98556) else Color(0xFF3E2F33), Offset(0f, g.floor), Size(w, 8 * d)); drawRect(Color(0x40FFFFFF), Offset(0f, g.floor), Size(w, 1.5f * d)); val p = props.v; if (p < 1f) for (s in listOf(-1, 1)) { val x = w / 2 + s * (104 * d + p * w * 0.5f); for (k in 0..7) { val a = mix(g.plank.bottom, g.floor, k / 8f); drawLine(if (k % 2 == 0) Hue.red else Color.White, Offset(x, a), Offset(x, mix(g.plank.bottom, g.floor, (k + 1) / 8f)), 5 * d) } }
            val v = fall.v; if (p > 0.4f && v == 0f) for ((i, s) in set.withIndex()) if (s != null && s in used && s in rest) { val b = g.seats[i]; val x = b.center.x.coerceIn(g.plank.left + 14 * d, g.plank.right - 14 * d); post(Offset(b.center.x, b.top + d), Offset(mix(b.center.x, x, 1f), g.plank.bottom), 12f, lit = true) }
            for ((i, b) in g.seats.withIndex()) if (set[i] == null || drag?.first == set[i]) { drawRoundRect(Color(0x26FFFFFF), b.topLeft, b.size, CornerRadius(8 * d)); drawRoundRect(Color(0x8CFFFFFF), b.topLeft, b.size, CornerRadius(8 * d), style = Stroke(1.6f * d, pathEffect = DASH)) }
            for ((i, s) in set.withIndex()) if (s != null && s != drag?.first && s != hopper?.first) { val b = g.seats[i]; if (s == now && gone > 0f) { drawOval(Color(0xFF05080F), Offset(b.left + 4 * d, g.floor - 5 * d), Size(b.width - 8 * d, 12 * d)); clipRect(0f, 0f, w, g.floor + 2 * d) { stone(names.set, b.translate(Offset(0f, gone * (b.height + 12 * d))), cast.said[s], s == m.seen, size = 16f) } } else stone(names.set, b, cast.said[s], s == m.seen, lit = s == hold || s == lend, size = 16f) }
            val fy = v * v * (g.seats[0].top - g.plank.bottom + 5 * d); rotate(7 * v, g.plank.center) { plank(names.set, g.plank.translate(Offset(0f, fy)), goal) }; rotate(74 * v * v, Offset(w / 2 + 30 * d, g.plank.top + fy)) { lamp(shade, Offset(w / 2, g.plank.top + fy), hour != Hour.SET && v < 0.6f, hour == Hour.MORNING) }
            if (hour == Hour.SET && !one) { for (s in night.stones) if (s !in chosen && s != drag?.first && s != hopper?.first) stone(names.set, home(s), cast.said[s], s == m.seen, lit = s == hold, size = 16f) else { val b = g.tray[night.stones.indexOf(s)]; drawRoundRect(Color(0x14FFFFFF), b.topLeft, b.size, CornerRadius(8 * d)) }
                hopper?.let { (s, from) -> val b = home(s); stone(names.set, Rect(mix(from.topLeft, b.topLeft, hop.v), b.size), cast.said[s], s == m.seen, lit = true, size = 16f) }; drag?.let { (s, o) -> val b = home(s); stone(names.set, Rect(o - Offset(b.width / 2, b.height / 2 + 14 * d), b.size), cast.said[s], s == m.seen, lit = true, size = 17f) } }
            if (hour != Hour.SET) { val ink = if (hour == Hour.MORNING) DAWN.ink else Air.NIGHT.ink; val live = if (holding) log + (now!! to way(chosen - now)) else log; for ((i, l) in live.withIndex()) { val y = g.floor + (21 + 23 * i) * d; val fell = l.first == weak; verdict(Offset(20 * d, y), !fell); left(names, "without ${cast.said[l.first]}: ${l.second}", Offset(36 * d, y), w - 46 * d, 15f, ink) } }
            if (one && hour == Hour.SET && lend != null) { val b = g.seats[set.indexOf(lend)]; val c = Offset(b.center.x, g.floor + 34 * d); drawLine(Hue.gold, Offset(c.x, g.floor + 13 * d), c, 4 * d, StrokeCap.Round); drawLine(Hue.gold, c, c + Offset(-7 * d, -8 * d), 4 * d, StrokeCap.Round); drawLine(Hue.gold, c, c + Offset(7 * d, -8 * d), 4 * d, StrokeCap.Round) } }
        if (hour == Hour.SET) for (s in night.stones) QuietSpot("Stone ${cast.said[s]}" + if (one) (if (s == lend) ", goes tonight" else "") else if (s in chosen) ", in place ${set.indexOf(s) + 1}" else "", home(s).center) { tap(s) } } }
private val DASH = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(14f, 10f))

/** Where everything stands on the stage at night. */
private class Floor(size: Size, private val d: Float, stones: Int, places: Int, one: Boolean) { private val w = size.width; private val cols = when { stones <= 4 -> 2; stones <= 6 -> 3; else -> 4 }; private val gap = 7 * d; private val tall = 47 * d; val floor = size.height - (if (one) 58 * d else 112 * d)
    private fun row(n: Int, most: Float, y: Float): List<Rect> { val b = min(most, (w - 16 * d - gap * (n - 1)) / n); return List(n) { i -> Rect(Offset(w / 2 + (i - (n - 1) / 2f) * (b + gap) - b / 2, y), Size(b, tall)) } }
    val seats = row(places, 112 * d, floor - tall - 3 * d); val plank = Rect(Offset(w / 2 - 114 * d, seats[0].top - 32 * d - 34 * d), Size(228 * d, 34 * d)); val wall = Rect(10 * d, 3 * d, w - 10 * d, plank.top - 40 * d)
    val tray = if (one) emptyList() else (0 until stones).chunked(cols).flatMapIndexed { r, xs -> row(cols, 160 * d, floor + 14 * d + r * (tall + 4 * d)).take(xs.size).let { b -> val shift = (cols - xs.size) * (b[0].width + gap) / 2; b.map { it.translate(shift, 0f) } } } }
private fun DrawScope.left(names: org.navgurukul.geometry.kit.geo.Names, text: String, at: Offset, room: Float, size: Float, color: Color) { val b = names.set.set(text, org.navgurukul.geometry.kit.display(size.sp, color)); write(names.set, text, Offset(at.x + min(b.w, room) / 2, at.y), room, size, color) }
private fun DrawScope.stars(size: Size, day: Boolean) { if (!day) for ((x, y) in SKY) drawCircle(Color(0x99FFFFFF), 1.3f.dp.toPx(), Offset(x * size.width, y * size.height)) }
private val SKY = List(26) { i -> ((i * 0.381966f) % 1f) to (0.3f + (i * 0.271f) % 0.7f) }
private val GLOW = listOf(74f to 0.07f, 50f to 0.1f, 32f to 0.16f)
/** A lamp with a shade. It stands with its foot at [at]. */
private fun DrawScope.lamp(s: Path, at: Offset, on: Boolean, day: Boolean) { val d = 1.dp.toPx(); val c = at - Offset(0f, 24 * d); if (on && !day) for ((r, a) in GLOW) drawCircle(Color(0xFFFFD36B).copy(alpha = a), r * d, c)
    drawRoundRect(Hue.iron, at - Offset(11 * d, 4 * d), Size(22 * d, 4 * d), CornerRadius(2 * d)); drawLine(Hue.iron, at, c, 3 * d); drawOval(if (on) Color(0xFFFFF6D0) else Color(0xFF8A8FA0), c - Offset(6 * d, 3 * d), Size(12 * d, 13 * d)); s.rewind(); s.moveTo(c.x - 6 * d, c.y - 11 * d); s.lineTo(c.x + 6 * d, c.y - 11 * d); s.lineTo(c.x + 14 * d, c.y + 3 * d); s.lineTo(c.x - 14 * d, c.y + 3 * d); s.close(); drawPath(s, if (on) Hue.gold else Color(0xFFB98F3C)); drawPath(s, Color(0xFF6B4A10), style = Stroke(1.5f * d)) }

/** A night for someone else: five stones, three places, and the phone tries every choice of three. */
internal class Hard(val model: Model, val top: Int) { val open = model.stones - top + model.seen; private val lasting = pick(open, 3).filter { model.lasts(it, top) }.map { it.toSet() }; fun ways(five: Set<Int>) = lasting.filter { five.containsAll(it) }; val can by lazy { pick(open, 5).any { ways(it.toSet()).size == 1 } }
    companion object { fun make(rng: kotlin.random.Random): Hard { while (true) { val m = listOf(Model.BOW, Model.EVEN, Model.LEAN).random(rng); Hard(m, m.stones.random(rng)).let { if (it.can) return it } } } } }
@Composable private fun MakeNight(stage: Stage, end: () -> Unit) { val sounds = LocalSounds.current; val hard = remember { Hard.make(stage.rng) }; val cast = remember { Cast.of(hard.model, stage.pose(), stage.rng) }; val m = cast.model; var five by remember { mutableStateOf(emptySet<Int>()) }; var hold by remember { mutableStateOf<Int?>(null) }; val hunt = rememberRun(stage.still); val tried = remember(five) { pick(five.toList(), 3) }; val done = hunt.v == 1f && !hunt.busy; val ways = hard.ways(five); val trying = if (hunt.busy) tried[(hunt.v * tried.size).toInt().coerceAtMost(tried.size - 1)] else emptyList()
    Place(if (done) (when (ways.size) { 0 -> "The phone tried all ${tried.size} choices, and none lasts. Nobody could win this night."; 1 -> "The phone tried all ${tried.size} choices. Only this 'one' lasts: a hard night, and a fair one."; else -> "The phone found ${ways.size} ways to last. Which stone would you change, so that only 'one' is left?" }) else if (hunt.busy) "The phone tries every three of them, and takes each stone away in turn." else "Choose 5 stones for someone else's night. They will use 3 of them, and only 'one' choice of 3 should last.", Air.NIGHT, high = 74, pad = { if (done) Reach { Soft("Change it", Air.NIGHT) { hunt.set(0f) }; Go("Go home") { end() } } else Go("Let the phone try", enabled = five.size == 5 && !hunt.busy) { hunt.go(2200, even = true) { if (ways.size == 1) sounds.good() else sounds.pop() } } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { FigureCard(cast, five, Modifier.fillMaxWidth().weight(1f).heightIn(max = 260.dp), glow = listOfNotNull(hold), still = true, ground = Hue.wall); Claim(cast.said[hard.top], false, false, modifier = Modifier.widthIn(min = 230.dp)) {}
            if (done && ways.isNotEmpty()) for (x in ways.take(3)) Strip(cast.list(x), Air.NIGHT, size = 15) else for (r in hard.open.chunked(3)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)) { if (r.size < 3) Spacer(Modifier.weight((3 - r.size) / 2f)); for (s in r) Claim(cast.said[s], s in five, !hunt.busy && !done, Look2.STONE, if (s in trying) true else null, Modifier.weight(1f), size = 14, mark = false) { hold = s; five = if (s in five) five - s else if (five.size < 5) five + s else five }; if (r.size < 3) Spacer(Modifier.weight((3 - r.size) / 2f)) } } } }
