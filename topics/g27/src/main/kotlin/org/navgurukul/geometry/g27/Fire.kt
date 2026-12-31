package org.navgurukul.geometry.g27

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.Dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.rememberBuzz

// The Fire in the Middle: a field seen from the air. A few metres of trench, threads from stone to stone, a set square, and one pit.

private enum class Scene27 { DIG, EARTH, FIRE, BURY, HUNT }

@Composable
internal fun FireGame(stage: Stage) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake()
    var level by remember { mutableIntStateOf(stage.level().let { if (it < 0.35) 1 else if (it < 0.7) 2 else 3 }) }; var ground by remember { mutableStateOf(Fields.make(level, stage.rng)) }; var dig by remember { mutableStateOf(Dig(ground, stage.rng)) }; var tick by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(Scene27.DIG) }; var sel by remember { mutableIntStateOf(-1) }; var beam by remember { mutableIntStateOf(-1) }; var plan by remember { mutableStateOf<Plan?>(null) }; var pit by remember { mutableStateOf<P?>(null) }; var from by remember { mutableStateOf<P?>(null) }; var to by remember { mutableStateOf<P?>(null) }; var grab by remember { mutableIntStateOf(-1) }
    var ring by remember { mutableStateOf<Circle?>(null) }; var test by remember { mutableStateOf(false) }; var found by remember { mutableStateOf<Found?>(null) }; var told by remember { mutableStateOf(false) }; var note by remember { mutableStateOf("") }; var won by remember { mutableStateOf<String?>(null) }; var mine by remember { mutableStateOf(Circle(P(8.0, 9.0), 5.0)) }; var hunt by remember { mutableStateOf<Hunt?>(null) }
    val t by rememberFrames(!stage.still, awake); val blaze by rememberRun(if (phase == Scene27.FIRE) dig else null, stage.still, 1400); val huntRun = rememberRun(hunt, stage.still, 4200); val huntOver by remember(huntRun) { derivedStateOf { huntRun.value >= 1f } }

    fun clear() { sel = -1; beam = -1; plan = null; pit = null; ring = null; test = false; note = "" }
    fun open(l: Int, same: Boolean = false) { level = l; if (!same) { ground = Fields.make(l, stage.rng); told = false }; dig = Dig(ground, stage.rng); clear(); found = null; phase = Scene27.DIG; tick++; stage.asked() }
    fun tie(i: Int, j: Int) { if (dig.tie(i, j)) { beam = dig.beams.lastIndex; sound.note(330.0, 240, 0.2f); note = "" } else note = if (dig.beams.size >= 3) "Three threads are enough. Untie one first." else ""; sel = -1; pit = null; ring = null; test = false; tick++ }
    fun set(i: Int, at: Double) { val was = dig.beams[i].halved; dig.set(i, at); if (dig.beams[i].halved && !was) buzz(); beam = i; pit = null; ring = null; test = false; tick++ }
    fun draw(a: P, b: P) { plan = dig.plan(a, b); sel = -1; beam = -1; pit = null; note = "" }
    fun trench() { val p = plan ?: return; if (!p.good) { sound.thud(); return }; val s = dig.dig(p); plan = null; note = if (s == null) "Only earth. No wall there." else "The wall! Stone '${s.name}'."; if (s == null) sound.thud() else sound.good(); tick++ }
    fun place(p: P) { val near = dig.patches().filter { (it.at far p) < 1.3 }.minByOrNull { it.at far p }; pit = near?.at ?: p; sel = -1; plan = null; ring = null; test = false; note = ""; tick++ }
    fun patch() = pit?.let { p -> dig.patches().minByOrNull { it.at far p }?.takeIf { it.at far p < 0.6 } }
    fun sink() { val p = pit ?: return; val c = dig.covered(p) ?: return; val f = dig.pit(p) ?: return; found = f; ring = dig.ring(c); if (!told) { told = true; stage.answered(Make.scene(Make.PIN, 0.30 + 0.08 * level, "fire", mapOf(Bug.SQUARE to "off-middle")), when (f) { Found.FIRE -> "fire"; Found.OFF_MIDDLE -> "off-middle"; Found.OTHER -> "other-house"; Found.EARTH -> "earth" }, guess = 0.02, stage = 2) }
        if (f == Found.FIRE) { sound.good(); phase = Scene27.FIRE; won = "${nice(2 * ground.house.r)} m wide" + if (ground.metres > 0) ", found with ${nice(ground.metres - dig.left)} m of trench." else ", found from its stones." } else { sound.thud(); phase = Scene27.EARTH }; tick++ }
    fun leave() = stage.done(Keepsake("Tie a thread between two places on a ring. From halfway, square-on, the line runs through the centre. Two such lines cross there.", "", won?.let { "A round house $it" } ?: ""))
    fun missed(): List<Stone> = ring?.let { o -> dig.stones.filter { abs((it.at far o.c) - o.r) > 0.4 } } ?: emptyList()

    tick; val ps = dig.patches(); val halved = dig.beams.count { it.halved }; val best = ps.minByOrNull { it.reach }; val stuck = ground.metres > 0 && dig.left < 2.5 && plan == null && (Fields.best(dig.stones.map { it.at })?.reach ?: 9.0) > Dirt.PIT
    val words = when (phase) {
        Scene27.FIRE -> "The 'fire'! The house was '${nice(2 * ground.house.r)} m' wide, and its fire burned right in the 'middle'."
        Scene27.EARTH -> when (found) { Found.OFF_MIDDLE -> "Only earth. A set square does not stand 'halfway', so its line misses the 'centre'."; Found.OTHER -> "Only earth. This ring leaves out ${named(missed())}: the stones are not from 'one' house."; else -> "Only earth. A ring from here misses ${named(missed()).ifEmpty { "the wall" }}." }
        Scene27.BURY -> "Your turn. Bury a round 'house' for Ella: move it, and choose its size."
        Scene27.HUNT -> if (!huntOver) "Ella digs…" else "Ella found the 'fire' with '${nice(hunt!!.metres)} m' of trench: two trenches, two threads."
        else -> when { stuck -> (if (note.startsWith("Only")) "Only earth. " else "") + if (dig.stones.size < 3) "Too little 'trench' is left to find the middle. Try the field again?" else "Little trench is left, and these stones lie too 'close' together. Try the field again?"; note.isNotEmpty() -> note; plan != null -> plan!!.let { if (it.tree != null) "Too near a tree. Its roots need 1 m." else if (it.outside) "That leaves the field." else if (it.tooLong) "That needs '${nice(it.long)} m'. You have ${nice(it.left)} m." else "A trench of '${nice(it.long)} m'. It stops where it meets the wall." }
            pit != null && patch() == null -> "Dig only where two 'beams' cross."; pit != null && dig.covered(pit!!) == null -> "The beams cross too flatly. The patch is '${nice(2 * patch()!!.reach)} m' long, the pit 1 m."; pit != null -> if (level == 5 && !test) "The pit covers the whole patch. Try its 'ring' first: does it take four stones?" else if (level == 5) "Its ring takes '${listOf("no", "one", "two", "three", "four", "five")[dig.stones.size - missed().size]}' stones" + (if (missed().isEmpty()) "" else " and leaves out ${named(missed())}") + ". Dig there?" else "The pit covers the 'whole' patch. Dig?"
            sel >= 0 -> "From stone ${dig.stones[sel].name}: tap another 'stone' for a thread" + if (dig.left > 1) ", or the ground for a 'trench'." else "."
            dig.stones.size == 1 -> "A round house, its 'fire' in the middle. Pull a 'trench' from its one wall stone."
            dig.beams.isEmpty() -> if (level == 5) "Two houses, one over the other. 'Four' of the stones are from one ring: where was its fire?" else if (level == 1) "A round house, its 'fire' in the middle. Pull a 'thread' from stone to stone." else "Two wall stones or more: pull a 'thread' from one to another."
            halved < dig.beams.size -> "Slide the set square. It reads both 'parts' of the thread."
            ps.isEmpty() -> "Stones may have slipped, so the line is a 'beam'. One line can't say 'where'."; best!!.reach > Dirt.PIT -> "The beams cross in a patch '${nice(2 * best.reach)} m' long: too long for one pit. Other stones may do better."; else -> "Two beams 'cross'. Put the pit there." } }
    Place(words, { Meadow() }, light = true, high = 134, pad = { when (phase) {
        Scene27.FIRE -> Reach { Go(if (level < 5) "Next field" else "Bury one for Ella") { if (level < 5) open(level + 1) else { phase = Scene27.BURY; clear() } }; Pick("Enough for now", onClick = ::leave) }
        Scene27.EARTH -> Reach { Go("Dig on") { phase = Scene27.DIG; pit = null; ring = null; found = null }; Pick("Enough for now", onClick = ::leave) }
        Scene27.BURY -> { Reach { Pick("Smaller") { mine = Circle(mine.c, max(4.0, mine.r - 0.5)) }; Pick("Bigger") { val r = min(6.5, mine.r + 0.5); mine = Circle(inside(mine.c, r), r) }; Pick("Move it", says = "Move the house") { mine = Circle(inside(P(stage.rng.nextDouble(5.0, 15.0), stage.rng.nextDouble(5.0, 15.0)), mine.r), mine.r) } }; Go("Bury it") { hunt = Hunt(mine, stage.rng); phase = Scene27.HUNT } }
        Scene27.HUNT -> if (huntOver) Reach { Go("Bury another") { hunt = null; phase = Scene27.BURY }; Pick("Another field") { hunt = null; open(5) }; Pick("Enough for now", onClick = ::leave) }
        else -> when { plan != null -> { val p = plan!!; val u = (p.to - p.from); fun bend(deg: Double, k1: Double) = draw(p.from, p.from + P.polar(max(0.5, u.len + k1), u.dir + deg))
                Reach { Pick("↺", says = "Turn the trench left") { bend(8.0, 0.0) }; Pick("↻", says = "Turn the trench right") { bend(-8.0, 0.0) }; Pick("Shorter") { bend(0.0, -1.0) }; Pick("Longer") { bend(0.0, 1.0) } }; Reach { Go("Dig ${nice(p.long)} m", p.good) { trench() }; Pick("No") { plan = null } } }
            pit != null -> Reach { Go("Dig the pit", dig.covered(pit!!) != null) { sink() }; if (level == 5 && patch() != null) Pick("Try its ring", on = test) { test = !test; ring = if (test) dig.ring(patch()!!) else null }; Pick("No") { pit = null; ring = null; test = false } }
            else -> { if (beam in dig.beams.indices) Reach { Pick("←", says = "Slide the set square back") { set(beam, dig.step(beam, -1)) }; Pick("→", says = "Slide the set square on") { set(beam, dig.step(beam, 1)) }; if (dig.left > 1) Pick("Dig along it") { val b = dig.beams[beam]; val away = if ((b.dir dot (b.at - ground.smudge)) > 0) b.dir else -b.dir; draw(b.at, b.at + away * min(5.0, dig.left)) }; Pick("Untie") { dig.untie(beam); beam = -1; tick++ } }
                Reach { if (ground.metres > 0) Sum("trench left: '${nice(dig.left)} m'", 16); if (ground.metres > 0 && dig.trenches.isNotEmpty()) { if (stuck) Go("This field again") { open(level, true) } else Pick("Start again") { open(level, true) } } } } } } }) {
        val size = constraints.box(); val d = k.d; val u = (min(size.width, size.height) - 8 * d) / 20f; val v = V(Offset(size.width / 2 - 10 * u, size.height / 2 + 10 * u), u); val live = phase == Scene27.DIG
        fun stone(q: Offset) = dig.stones.indices.minByOrNull { (v.at(dig.stones[it].at) - q).getDistance() }?.takeIf { near(v.at(dig.stones[it].at), q, 27 * d) } ?: -1
        fun wall(q: Offset): P? = dig.trenches.map { tr -> org.navgurukul.geometry.core.geo.along(tr.a, tr.b, (((v.back(q) - tr.a) dot (tr.b - tr.a)) / ((tr.b - tr.a) dot (tr.b - tr.a))).coerceIn(0.0, 1.0)) }.minByOrNull { it far v.back(q) }?.takeIf { near(v.at(it), q, 16 * d) }
        val about = "A field from above: ${if (dig.stones.size == 1) "1 stone" else "${dig.stones.size} stones"}, ${if (dig.beams.size == 1) "1 thread" else "${dig.beams.size} threads"}" + dig.beams.joinToString("") { b -> ". A set square at ${nice(b.parts.first)} and ${nice(b.parts.second)} m" }
        Field27(k, ground, v)
        Canvas(Modifier.fillMaxSize().testTag("field").wakes(awake).semantics { contentDescription = about }.fingerFor(phase, onDown = { q -> grab = -1; from = null; to = null; when (phase) { Scene27.BURY -> true; Scene27.DIG -> { val b = dig.beams.indices.minByOrNull { (v.at(dig.beams[it].at) - q).getDistance() }?.takeIf { near(v.at(dig.beams[it].at), q, 30 * d) }; val s = stone(q); if (b != null && (s < 0 || (v.at(dig.beams[b].at) - q).getDistance() < (v.at(dig.stones[s].at) - q).getDistance())) { grab = b; beam = b } else if (s >= 0) from = dig.stones[s].at else if (dig.left > 0.5) from = wall(q); true }; else -> false } },
            onMove = { q, by -> val p = v.back(q); if (phase == Scene27.BURY) mine = Circle(inside(mine.c + P(by.x / u.toDouble(), -by.y / u.toDouble()), mine.r), mine.r) else if (grab in dig.beams.indices) { val b = dig.beams[grab]; val s = ((p - b.a) dot (b.b - b.a)) / (b.long * b.long); set(grab, if (abs(s - 0.5) * b.long * u < 5 * d) 0.5 else s) } else if (from != null) { to = p; if (dig.left > 0.5 && stone(q) < 0) plan = dig.plan(from!!, p) else plan = null } },
            onUp = { q, tapped -> if (phase == Scene27.DIG) { val s = stone(q); if (tapped) { plan = null; when { grab >= 0 -> Unit; s >= 0 && sel >= 0 && s != sel -> tie(sel, s); s >= 0 -> { sel = if (sel == s) -1 else s; pit = null; note = "" }; sel >= 0 && dig.left > 0.5 -> draw(dig.stones[sel].at, v.back(q)); else -> place(v.back(q)) } } else if (from != null && to != null) { val a = dig.stones.indexOfFirst { it.at == from }; if (s >= 0 && a >= 0 && s != a) { plan = null; tie(a, s) } else if (dig.left > 0.5) draw(from!!, v.back(q)) else plan = null } }; grab = -1; from = null; to = null })) {
            val hunted = huntRun.value; tick; for (tr in dig.trenches) dug(k, v, tr.a, tr.b, 1f); if (phase == Scene27.BURY || phase == Scene27.HUNT) { house(k, v, mine, if (phase == Scene27.BURY) 1f else max(1 - part(hunted, 0f, 0.10f), part(hunted, 0.86f, 1f)), 0f, t); hunt?.let { h -> dug(k, v, h.a, h.b, part(hunted, 0f, 0.25f)); dug(k, v, h.a, h.c, part(hunted, 0.25f, 0.5f)); for ((i, e) in listOf(h.b, h.c).withIndex()) { val q = part(hunted, 0.55f + i * 0.12f, 0.67f + i * 0.12f); if (q > 0) { beam(k, v, Beam.halfway(h.a, e), q); drawLine(Hue.threadLit, v.at(h.a), mix(v.at(h.a), v.at(e), q), 2.6f * d) } }; for (p in listOf(h.a, h.b, h.c)) rock(k, v.at(p), null); if (hunted > 0.85f) { hole(k, v, h.patch.at); fire(k, v.at(h.patch.at), part(hunted, 0.85f, 1f), t) } }; return@Canvas }
            if (phase == Scene27.FIRE) house(k, v, ground.house, blaze, blaze, t)
            for ((i, b) in dig.beams.withIndex()) if (live || phase == Scene27.EARTH) beam(k, v, b, if (i == beam) 1f else 0.8f); for (b in dig.beams) drawLine(Hue.threadLit, v.at(b.a), v.at(b.b), 2.8f * d, StrokeCap.Round)
            if (live) for (p in ps) { val q = k.path.lay(v, p.corners); drawPath(q, Hue.gold.copy(alpha = 0.75f)); drawPath(q, if (p.reach <= Dirt.PIT) Hue.chalk else Hue.threadLight, style = k.pen(1.6f)) }
            ring?.let { o -> if (phase != Scene27.FIRE) { drawCircle(Hue.rimLight, v.px(o.r), v.at(o.c), style = k.dashed(2.6f)); for (s in missed()) drawCircle(Hue.threadLight, 16 * d, v.at(s.at), style = k.pen(2.4f)) } }
            for ((i, b) in dig.beams.withIndex()) if (live) { square27(k, v, b, i == beam); if (i == beam) { val (a, c) = b.parts; parts(k, v.at(b.a), v.at(b.at), v.at(b.b), nice(a), nice(c), v.at(b.at) + (v.at(b.at) - v.at(P(10, 10))), b.halved, 13f) } }
            plan?.let { p -> val good = p.good; drawLine(if (good) Hue.chalk else Hue.threadLight, v.at(p.from), v.at(p.to), 9 * d, StrokeCap.Round, alpha = 0.35f); drawLine(if (good) Hue.chalk else Hue.threadLight, v.at(p.from), v.at(p.to), 2.4f * d, StrokeCap.Round, k.dash); tag(k, "${nice(p.long)} m", v.at(p.to) - Offset(0f, 26 * d), if (good) Hue.ink else Hue.thread, 15f) }; if (plan == null) from?.let { a -> to?.let { b -> drawLine(Hue.threadLit, v.at(a), v.at(b), 2.8f * d, StrokeCap.Round) } }
            for ((i, s) in dig.stones.withIndex()) { if (i == sel) drawCircle(Hue.go.copy(alpha = 0.45f), 19 * d, v.at(s.at)); rock(k, v.at(s.at), s.name) }; if (dig.stones.size == 1 && live && plan == null && sel < 0) drawCircle(Hue.chalk.copy(alpha = 0.35f + 0.35f * sin(t * 3)), 19 * d, v.at(dig.stones[0].at), style = k.pen(2.4f))
            pit?.let { hole(k, v, it); if (phase == Scene27.DIG) { drawCircle(if (dig.covered(it) != null) Hue.gold else Hue.threadLight, v.px(Dirt.PIT) + 3 * d, v.at(it), style = k.pen(2.4f)) } }; if (phase == Scene27.FIRE) fire(k, v.at(pit ?: ground.house.c), blaze, t)
            // The patch is small, so a glass shows it larger, in the corner farthest from it.
            if (live) (patch() ?: best)?.let { p -> val r = 44 * d; val at = v.at(p.at).let { c -> Offset(if (c.x < size.width / 2) size.width - r - 8 * d else r + 8 * d, if (c.y < size.height / 2) size.height - r - 8 * d else r + 8 * d) }; loupe(k, at, r, p, pit) } }
        if (live) { for ((i, s) in dig.stones.withIndex()) QuietSpot("Stone ${s.name}", v.at(s.at)) { if (sel >= 0 && sel != i) tie(sel, i) else { sel = if (sel == i) -1 else i; pit = null; note = "" } }; for ((i, p) in ps.withIndex()) QuietSpot("Beams crossing ${i + 1}", v.at(p.at)) { place(p.at) }
            if (sel >= 0 && dig.left > 0.5) for (i in 0 until 8) { val e = dig.stones[sel].at + P.polar(min(9.0, dig.left), 45.0 * i); if (e.x in 0.5..19.5 && e.y in 0.5..19.5) QuietSpot("Trench ${WINDS[i]}", v.at(e)) { draw(dig.stones[sel].at, e) } } }
        if (phase == Scene27.HUNT) Ella(Modifier.offset(Dp(6f), Dp(6f)).size(Dp(64f)), if (!huntOver) EllaMood.THINKING else EllaMood.PROUD) } }
private val WINDS = listOf("east", "north-east", "north", "north-west", "west", "south-west", "south", "south-east")
private fun named(s: List<Stone>) = if (s.isEmpty()) "" else (if (s.size == 1) "stone " else "stones ") + Make.listed(s.map { "'${it.name}'" })
private fun inside(c: P, r: Double) = P(c.x.coerceIn(r + 1, 19 - r), c.y.coerceIn(r + 1, 19 - r))

// ---------------------------------------------------------------- the field from above

@Composable private fun Meadow() { val b = remember { Brush.verticalGradient(listOf(Color(0xFF31461F), Color(0xFF263818), Color(0xFF1B2A11))) }; Plain(b) }
/** Ploughed land, the dark smudge and the trees: what does not change while someone digs. */
@Composable private fun Field27(k: Kit27, g: Ground, v: V) { val land = remember(v.u) { Brush.linearGradient(listOf(Color(0xFF9DAF55), Color(0xFF869A44), Color(0xFF768B3B)), v.at(P(0, 20)), v.at(P(20, 0))) }
    Canvas(Modifier.fillMaxSize().graphicsLayer()) { val a = v.at(P(0, 20)); val s = Size(v.px(20.0), v.px(20.0)); drawRoundRect(land, a, s, CornerRadius(10 * k.d)); for (i in 1 until 40) { val y = i * 0.5; val p = k.path; p.rewind(); for (j in 0..20) { val q = v.at(P(j.toDouble(), y + 0.10 * sin(j * 0.55 + i * 0.12))); if (j == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y) }; drawPath(p, if (i % 2 == 0) Color(0x18243300) else Color(0x16FFF3B0), style = k.flat(2.6f)) }
        val c = v.at(g.smudge); for (i in 0 until 7) { drawCircle(Color(0xFF3D3013).copy(alpha = 0.055f), v.px(2.6 - i * 0.3), c + Offset(v.px(0.25 * sin(i * 1.9)), v.px(0.2 * cos(i * 2.3)))) }
        for ((i, p) in g.trees.withIndex()) { val o = v.at(p); drawCircle(Color(0x44000000), v.px(1.02), o + Offset(3 * k.d, 5 * k.d)); for (j in 0 until 7) drawCircle(if (j % 2 == 0) Color(0xFF2F5A24) else Color(0xFF3B6E2C), v.px(0.44), o.toward(j * 51.4 + i * 20, v.px(0.55))); drawCircle(Color(0xFF4C8437), v.px(0.5), o - Offset(2 * k.d, 3 * k.d)) }
        for (m in listOf(5, 10, 15)) { drawLine(Color.White.copy(alpha = 0.5f), v.at(P(m.toDouble(), 0.0)), v.at(P(m.toDouble(), 0.35)), 1.4f * k.d); drawLine(Color.White.copy(alpha = 0.5f), v.at(P(0.0, m.toDouble())), v.at(P(0.35, m.toDouble())), 1.4f * k.d) }; val b = v.at(P(7.5, 0.65)); drawLine(Color.White, b, b + Offset(v.px(5.0), 0f), 2 * k.d); tag(k, "5 m", b + Offset(v.px(2.5), -9 * k.d), Color.White, 12f, card = Color.Transparent) } }
private fun DrawScope.dug(k: Kit27, v: V, a: P, b: P, upTo: Float) { if (upTo <= 0f) return; val s = v.at(a); val e = mix(s, v.at(b), upTo); drawLine(Color(0xFFB59468), s, e, v.px(0.95), StrokeCap.Round); drawLine(Color(0xFF4A3220), s, e, v.px(0.66), StrokeCap.Round); drawLine(Color(0xFF33210F), s + Offset(0f, -k.d), e + Offset(0f, -k.d), v.px(0.34), StrokeCap.Round) }
private fun DrawScope.beam(k: Kit27, v: V, b: Beam, alpha: Float) { val p = k.path; p.rewind(); val n = 14; var first = true; for (s in listOf(1, -1)) for (i in 0..n) { val t = (if (s > 0) i else n - i) * 44.0 / n - 22; val c = b.at + b.dir * t; val w = b.wide(c); val q = v.at(c + (b.b - b.a).unit * (s * w)); if (first) { p.moveTo(q.x, q.y); first = false } else p.lineTo(q.x, q.y) }; p.close()
    val f = k.third; f.rewind(); f.addRect(androidx.compose.ui.geometry.Rect(v.at(P(0, 20)), v.at(P(20, 0)))); clipPath(f) { drawPath(p, (if (b.halved) Color(0xFFFFF0A0) else Color.White).copy(alpha = 0.42f * alpha)); drawLine(Color.White.copy(alpha = 0.9f * alpha), v.at(b.at - b.dir * 22.0), v.at(b.at + b.dir * 22.0), 1.4f * k.d) } }
private fun DrawScope.square27(k: Kit27, v: V, b: Beam, on: Boolean) { val o = v.at(b.at); val u = (b.b - b.a).unit; val s = 17.0 * k.d / v.u; val p = k.path.lay(v, listOf(b.at, b.at + u * s, b.at + b.dir * (s * 1.5))); if (on) drawCircle(Hue.go.copy(alpha = 0.35f), 21 * k.d, o); drawPath(p, Color(0xFFF0C063)); drawPath(p, Hue.ink, style = k.pen(1.6f)); drawCircle(if (b.halved) Hue.chalk else Hue.go, 6.5f * k.d, o); drawCircle(Hue.ink, 6.5f * k.d, o, style = k.flat(1.8f)) }
private fun DrawScope.rock(k: Kit27, at: Offset, name: String?) { val p = k.path; p.rewind(); for (i in 0 until 7) { val q = at.toward(i * 51.4 + 12, (if (i % 2 == 0) 9f else 7.4f) * k.d); if (i == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y) }; p.close(); drawPath(p, Color(0x66000000), style = k.pen(5f)); drawPath(p, Color(0xFFE4DED2)); drawPath(p, Color(0xFF5E564A), style = k.pen(1.8f)); if (name != null) tag(k, name, at, Hue.ink, 13f, card = Color.Transparent) }
private fun DrawScope.hole(k: Kit27, v: V, at: P) { val c = v.at(at); val r = v.px(Dirt.PIT); drawCircle(Color(0xFFC3A070), r + 2 * k.d, c); drawCircle(Color(0xFF2A190C), r, c) }
/** The house as it stood: its posts, its wall, and a roof of rays that lets the fire be seen. */
private fun DrawScope.house(k: Kit27, v: V, o: Circle, wall: Float, roof: Float, t: Float) { val c = v.at(o.c); val r = v.px(o.r); drawCircle(Color(0xFFD9B27A).copy(alpha = 0.40f * wall), r, c); if (roof > 0) drawCircle(Color(0xFFFF9A2E).copy(alpha = 0.16f * roof + 0.03f * sin(t * 6)), r * 0.72f, c); bow(c, r, 90.0, 360.0 * wall, Color(0xFF6B4423), k.pen(7f)); bow(c, r, 90.0, 360.0 * wall, Color(0xFFC98B4E), k.pen(3.4f)); val n = 24; for (i in 0 until (n * wall).toInt()) drawCircle(Color(0xFF4A2D14), 3.6f * k.d, c.toward(90 + i * 360.0 / n, r)) }
private fun DrawScope.fire(k: Kit27, at: Offset, up: Float, t: Float) { if (up <= 0f) return; val s = 15 * k.d * up; drawCircle(Color(0xFFFFB84A).copy(alpha = 0.32f), s * 2.1f, at); for (i in 0 until 8) drawCircle(Color(0xFF8D8478), 3 * k.d, at.toward(i * 45.0, s * 0.95f)); for ((j, c) in FLAMES.withIndex()) { val h = s * (1.9f - 0.5f * j) * (1 + 0.10f * sin(t * (7 + 2 * j))); val w = s * (0.62f - 0.16f * j); val p = k.path; p.rewind(); p.moveTo(at.x - w, at.y + s * 0.3f); p.cubicTo(at.x - w * 1.1f, at.y - h * 0.4f, at.x - w * 0.1f, at.y - h * 0.5f, at.x + w * 0.12f * sin(t * 5 + j), at.y - h); p.cubicTo(at.x + w * 0.3f, at.y - h * 0.45f, at.x + w * 1.2f, at.y - h * 0.35f, at.x + w, at.y + s * 0.3f); p.quadraticTo(at.x, at.y + s * 0.62f, at.x - w, at.y + s * 0.3f); p.close(); drawPath(p, c) } }
private val FLAMES = listOf(Color(0xFFE8471C), Color(0xFFFF9A1F), Color(0xFFFFE27A))
private fun DrawScope.loupe(k: Kit27, at: Offset, r: Float, p: Patch, pit: P?) { val z = r / max(0.85, p.reach * 1.25).toFloat(); val v = V(Offset((at.x - p.at.x * z).toFloat(), (at.y + p.at.y * z).toFloat()), z); drawCircle(Color.Black.copy(alpha = 0.35f), r + 3 * k.d, at + Offset(0f, 3 * k.d)); drawCircle(Color(0xFF8FA24C), r, at); val c = k.third; c.rewind(); c.addOval(androidx.compose.ui.geometry.Rect(at, r)); clipPath(c) { pit?.let { drawCircle(Color(0xFF2A190C).copy(alpha = 0.55f), v.px(Dirt.PIT), v.at(it)) }; val q = k.path.lay(v, p.corners); drawPath(q, Hue.gold.copy(alpha = 0.85f)); drawPath(q, Hue.chalk, style = k.pen(2f)); if (pit == null) drawCircle(Hue.ink, v.px(Dirt.PIT), at, style = k.dashed(1.8f)) }; drawCircle(Hue.brassDark, r, at, style = k.flat(5f)); drawCircle(Hue.brass, r, at, style = k.flat(2.6f)) }
