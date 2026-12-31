package org.navgurukul.geometry.g15

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.random.Random
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes

// "The shortest walk to water": slide the place on the bank, flip the garden over the river, and say why nothing can be shorter.

private enum class Bank { WALK, FOUND, FLIP, SWAP, ORDER, NEW, TOLD }
internal val REASONS = listOf("A flip keeps every 'length'.", "So the way to the 'twin' is just as long.", "To the twin, 'straight' is shortest.", "So that line crosses the bank at the best place.")
internal const val DECOY = "The 'middle' is fair to both, so it is best."

/** House, river and garden as they lie on the page. */
internal class Fields(val room: DarkRoom, stage: Stage) { private val swap = stage.rng.nextBoolean(); private fun s(p: P): P { return if (swap) P(-p.x, p.y) else p }; private val m = lean(listOf(s(room.torch), s(room.keys)), P(1, 0), stage.pose(), stage.rng, 12.0); fun at(p: P): P { return m(s(p)) }; private val o = at(P.O); private val e = at(P(1, 0)) - o
    fun along(p: P) = (p - o) dot e; val glass = Glass(o, e); val house = at(room.torch); val garden = at(room.keys); val twin = glass.twin(garden); val front = if (glass.off(house) > 0) 1 else -1; val walk = Walk(room.p, room.q, room.l); val look get() = Look.of(listOf(o, at(P(room.l, 0.0))), closed = false)
    val level get() = abs(e.x) >= abs(e.y); val ahead get() = if (level) e.x > 0 else e.y > 0; val all = listOf(house, garden, twin, at(P(-1, 0)), at(P(room.l + 1, 0.0)), at(P(0.0, -1.2)), at(P(0.0, room.p + 0.6))) }

@Composable internal fun OneBucket(stage: Stage) { val t = Hue.land; val rng = stage.rng; val deep = stage.depth.coerceIn(3, 4); val farm = deep == 4; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val breath = rememberBreath(stage.still, awake)
    val one = remember { stage.asked(); Fields((if (farm) listOf(DarkRoom(8.0, 2.0, 10.0), DarkRoom(6.0, 2.0, 8.0), DarkRoom(9.0, 3.0, 8.0)) else listOf(DarkRoom(5.0, 1.0, 6.0), DarkRoom(6.0, 2.0, 8.0), DarkRoom(4.0, 1.0, 10.0))).random(rng), stage) }; val two = remember { Fields(DarkRoom.ALL.filter { it.l <= 10 && it.p + it.q <= 9 && !(it.p == one.room.p && it.q == one.room.q && it.l == one.room.l) }.random(rng), stage) }
    var beat by remember { mutableStateOf(Bank.WALK) }; val f = if (beat < Bank.NEW) one else two; val w = f.walk; var x by remember { mutableDoubleStateOf(one.room.l - one.room.spot.coerceAtMost(one.room.l - 1)) }; var moved by remember { mutableStateOf(false) }; var ghost by remember { mutableStateOf<P?>(null) }; var held by remember { mutableStateOf(false) }; var slip by remember { mutableStateOf(P.O) }; var straight by remember { mutableStateOf(false) }; var hit by remember { mutableStateOf(false) }; var typed by remember { mutableStateOf("") }
    val swing = rememberEase(0.0, stage.still); val cards = remember { (if (farm) REASONS + DECOY else REASONS).shuffled(rng) }; val chain = remember { mutableStateListOf<String>() }; var odd by remember { mutableStateOf<String?>(null) }
    fun long(v: Double) = if (farm) "${(v * 100).roundToInt()} m" else "${String.format(java.util.Locale.ROOT, "%.1f", v * 10)} m"
    fun slide(to: Double) { val v = to.coerceIn(0.0, w.l); x = v; moved = true; if (beat == Bank.SWAP && !straight && abs(v - w.best) < 0.13 * w.l / 6 + 0.05) { x = w.best; straight = true; buzz(); sounds.good() } }
    fun judge(q: Fields, deepNow: Int): Boolean { val r = q.room; val b = Bounce(r, tiles = false, turned = true); val near = stage.slack(Sense.LENGTH, r.spot).coerceIn(0.35, 0.8).coerceAtMost(abs(r.spot - r.middle) * 0.45); stage.estimated(Sense.LENGTH, x, r.spot); val ok = abs(x - r.spot) <= near || long(q.walk.total(x)) == long(q.walk.least); stage.answered(b, if (ok) b.answer else if (abs(x - r.middle) <= near) num(r.middle) else if (abs(x - r.l) < 0.3) num(r.l) else num(x).let { if (it == b.answer) "about $it" else it }, ok, look = q.look, stage = deepNow); if (ok) x = r.spot; return ok }
    /** The keys go from one half step to the next, so they always meet the best place, wherever a finger left the bucket. */
    fun hop(way: Int) = slide(if (way > 0) (floor(x * 2 + 1e-6) + 1) / 2 else (ceil(x * 2 - 1e-6) - 1) / 2)
    fun drop(p: P) { if (p.near(f.twin, 1.0)) { ghost = f.twin; beat = Bank.SWAP; straight = false; x = if (abs(w.best - w.middle) > 0.8) w.middle else 0.0; buzz(); sounds.pop(); awake.stir(); swing.go(1.0, 1100) } else ghost = p }
    fun say(c: String) { if (Chain.may(REASONS.indexOf(c), chain.map { REASONS.indexOf(it) })) { chain += c; odd = null; sounds.note(392.0 * 1.19.pow(chain.size)) } else { odd = c; sounds.thud() } }
    val (task, under) = when (beat) {
        Bank.WALK -> (if (farm) "One 'pump', two pipes. Where does it need the least pipe?" else "Fetch water for the garden. Where is the walk 'shortest'?") to (if (!moved) "Slide the ${if (farm) "pump" else "bucket"} along the bank." else "")
        Bank.FOUND -> (if (hit) "${long(w.least)}: nothing beats it." else "${long(w.total(x))}. There is a shorter one.") to (if (hit) "But how can you be 'sure'?" else "A 'flip' will find it.")
        Bank.FLIP -> "Pull the ${if (farm) "glowing field" else "garden"} over the water, to its 'twin'." to (if (ghost != null && !held) "'Square' to the bank, and just as far behind." else "")
        Bank.SWAP -> if (straight) "Straight to the 'twin': ${long(w.least)}. Folded back, it is the shortest ${if (farm) "pipe" else "walk"}." to "" else "${if (farm) "Field" else "Garden"} or 'twin': equally far. Make the way to the twin 'straight'." to ""
        Bank.ORDER -> (if (chain.size == REASONS.size) "Now it is not a guess: it 'must' be so." else if (odd == DECOY) "Is the 'middle' best? You saw a shorter one." else if (odd != null) "That one starts with 'So'. What must be said before it?" else "Why can nothing beat it? Build the reasons 'in order'.") to ""
        Bank.NEW -> (if (farm) "Along the canal, how far from the ${long(w.p)} field does the 'pump' go?" else "A new house and garden. 'Aim' first, then set the bucket down.") to (if (farm) "Along it, the fields are ${long(w.l)} apart." else "")
        Bank.TOLD -> (if (hit) (if (farm) "${long(w.best)}: the canal is shared ${num(w.p)} to ${num(w.q)}." else "${long(w.least)}, 'straight' to the twin: nothing is shorter.") else if (abs(x - w.middle) < 0.4) "The middle costs ${long(w.total(w.middle))}. Straight to the 'twin': ${long(w.least)}." else "Straight to the 'twin' would be ${long(w.least)}. This is ${long(w.total(x))}.") to "" }
    val showSum = beat == Bank.WALK || beat == Bank.FOUND || beat == Bank.SWAP || beat == Bank.TOLD
    Place(t, task, under, low = if (beat == Bank.ORDER) 60 else 122, pad = {
        @Composable fun slides(on: Boolean = true) = Line(8) { val s = if (f.ahead) 1 else -1; val what = if (farm) "Pump" else "Bucket"; if (f.level) Key(t, "$what left", Icon.LEFT, on) { hop(-s) } else Key(t, "$what down", Icon.DOWN, on) { hop(-s) }
            if (showSum) Plate(t, (if (farm) "pipe " else "walk ") + long(w.total(x))); if (f.level) Key(t, "$what right", Icon.RIGHT, on) { hop(s) } else Key(t, "$what up", Icon.UP, on) { hop(s) } }
        when (beat) { Bank.WALK -> { slides(); Go(t, "This is the shortest", moved && !held) { hit = judge(one, deep); beat = Bank.FOUND; if (hit) sounds.good() else sounds.pop() } }
            Bank.FOUND -> Go(t, if (hit) "Find out why" else "Show me the flip") { beat = Bank.FLIP; stage.asked() }
            Bank.FLIP -> Nudges(t, "Twin") { d -> drop((ghost ?: (f.glass.foot(f.garden) - f.glass.n * (f.front * (w.q + 1.6)) + f.glass.run.unit * 1.6)) + d * 0.5) }
            Bank.SWAP -> { slides(!straight); Go(t, "Next", straight) { beat = Bank.ORDER; stage.asked() } }
            Bank.ORDER -> Go(t, "Next", chain.size == REASONS.size) { beat = Bank.NEW; x = two.walk.l / 2; moved = false; swing.set(0.0); ghost = null; stage.asked() }
            Bank.NEW -> if (farm) { Line { Typed(t, typed, "m"); Go(t, "Put it there", typed.isNotEmpty()) { val v = (typed.toDoubleOrNull() ?: 0.0) / 100; val b = Bounce(two.room, false, true); hit = abs(v - two.room.spot) < 1e-6; stage.answered(b, num(v), hit, look = two.look, stage = 4); x = v.coerceIn(0.0, two.walk.l); beat = Bank.TOLD; if (hit) sounds.good() else sounds.pop(); swing.go(1.0, 900) } }; MathKeys(typed, { typed = it }, keys = DIGITS, max = 4) }
                else { slides(); Go(t, "Here", moved && !held) { hit = judge(two, 3); beat = Bank.TOLD; if (hit) sounds.good() else sounds.pop(); swing.go(1.0, 900) } }
            Bank.TOLD -> Go(t, "Keep this") { stage.done(Keepsake("Flip one end over the mirror. The shortest bent way becomes a 'straight' one.", "A to P to B = A to P to B′", "Best place ${long(one.walk.best)} along: ${long(one.walk.least)}, not ${long(one.walk.total(one.walk.middle))} through the middle.")) } } }) { s ->
        if (beat == Bank.ORDER) Reasons(t, cards, chain, odd, ::say) else { val d = LocalDensity.current.density; val plot = remember(f, s) { Plot.fit(f.all, s, 26 * d) }; val art = remember(f, s, d) { LandArt(f.glass, f.front, plot, s, d) }; val names = rememberNames(); val at = f.at(P(x, 0.0)); val flipped = beat > Bank.FLIP && beat < Bank.NEW || beat == Bank.TOLD
            Scene("Fields from above with a ${if (farm) "canal and two fields" else "house, a river and a garden"}", Seen(beat.name, plot::at, f, x), Modifier.strokes(beat, onDown = { o -> val p = plot.back(o); when (beat) { Bank.WALK, Bank.SWAP, Bank.NEW -> { held = !(beat == Bank.SWAP && straight) && !(beat == Bank.NEW && farm) && abs(f.glass.off(p)) * plot.scale < 42 * d; if (held) slide(f.along(p)); held }; Bank.FLIP -> { val from = ghost?.takeIf { (plot.at(it) - o).getDistance() < 44 * d } ?: f.garden.takeIf { (plot.at(it) - o).getDistance() < 48 * d }; held = from != null; if (from != null) { slip = from - p; ghost = from }; held }; else -> false } },
                onMove = { o, _ -> val p = plot.back(o); if (beat == Bank.FLIP) ghost = p + slip else slide(f.along(p)) }, onUp = { _, _ -> held = false; if (beat == Bank.FLIP) ghost?.let { if (f.glass.off(it) * f.front > -0.3) ghost = null else drop(it) } }).wakes(awake)) { plot.ink.clear(); art.draw(this); val tags = ArrayList<Tag>(); val big = 46 * d
                val path = Color(0xFF99330F); val blue = Color(0xFF0B5E86)
                if (beat != Bank.NEW || !farm) { side(plot, f.house, at, path, 4.dp); if (farm) side(plot, at, f.garden, path, 4.dp) else side(plot, at, f.garden, path, 4.dp, dash = beat == Bank.SWAP || beat == Bank.TOLD) }
                if (flipped) { val b = Move.flip(f.glass.at, f.glass.to).part(f.garden, swing.v); side(plot, at, b, blue, 3.5.dp, dash = !straight); if (straight || beat == Bank.TOLD) { side(plot, f.house, f.twin, blue.copy(alpha = 0.55f), if (beat == Bank.TOLD) 2.5.dp else 7.dp); val y = f.at(P(w.best, 0.0)); dot(plot, y, if (straight || hit) Hue.goodDeep else blue, 7.dp) }; side(plot, f.garden, f.twin, t.ink.copy(alpha = 0.35f), 1.5.dp, dash = true) }
                if (beat == Bank.SWAP) { val l = long(hypot(w.l - x, w.q)); if (!straight && hypot(w.l - x, w.q) * plot.scale > 40 * d) { tags += onSide(l, at, f.garden, color = path, size = 18f, key = "a"); tags += onSide(l, at, f.twin, color = blue, size = 18f, key = "b") } }
                ghost?.let { if (!flipped) { thread(plot, f.glass, f.garden, it, t); put(Things.plants, plot.at(it), big, 0.0, false, Hue.twinDeep, 0.8f) } }
                if (flipped) put(Things.plants, plot.at(f.twin), big, 0.0, false, Hue.twinDeep, 0.9f); if (flipped) plot.ink.dot(plot.at(f.twin), big / 2); if (beat == Bank.FLIP && ghost == null) halo(plot.at(f.garden), 26 * d, Color.White, breath.value)
                put(Things.plants, plot.at(f.garden), big); plot.ink.dot(plot.at(f.garden), big / 2); if (farm) put(Things.plants, plot.at(f.house), big * 1.2f) else put(Things.house, plot.at(f.house), big * 1.15f); plot.ink.dot(plot.at(f.house), big / 2)
                if (beat != Bank.NEW || !farm) { val c = plot.at(at); if (!moved || held) halo(c, 22 * d, Color.White, if (held) 1f else breath.value); if (farm) pump(c) else put(Things.walker, c, 34 * d); plot.ink.dot(c, 15 * d) }
                if (farm && (beat == Bank.WALK || beat == Bank.NEW)) { val a = f.at(P.O); val b = f.at(P(w.l, 0.0)); side(plot, f.house, a, t.ink.copy(alpha = 0.6f), 1.5.dp, dash = true); side(plot, f.garden, b, t.ink.copy(alpha = 0.6f), 1.5.dp, dash = true); tags += onSide(long(w.p), f.house, a, color = t.ink, size = 16f); tags += onSide(long(w.q), f.garden, b, color = t.ink, size = 16f) }
                if (farm && beat == Bank.WALK && moved || beat == Bank.TOLD && farm) tags += near(long(x), at, (f.glass.n * -f.front.toDouble()).dir, path, 18f)
                names(plot, names, tags, Color(0xFFDCE8B4)) } } } }

/** The reasons already said stand above, joined like links; the others wait below. */
@Composable private fun Reasons(t: Tone, cards: List<String>, chain: List<String>, odd: String?, onSay: (String) -> Unit) = Column(Modifier.fillMaxSize().testTag("scene").semantics { shows(Seen("ORDER", { Offset.Zero }, chain.size)) }.padding(horizontal = 14.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(7.dp, Alignment.CenterVertically)) {
    for ((i, c) in chain.withIndex()) Row(Modifier.fillMaxWidth().background(Color(0xFFFFFFFF), RoundedCornerShape(14.dp)).border(2.dp, Hue.goodDeep, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 9.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Geo("${i + 1}", style = display(22.sp, Hue.goodDeep)); Say(c, style = sans(16.sp, Color(0xFF26330F), FontWeight.SemiBold), glow = t.glow) }
    if (chain.size < REASONS.size) { if (chain.isNotEmpty()) Spacer(Modifier.height(6.dp)); for (c in cards) if (c !in chain) Press({ onSay(c) }, Modifier.fillMaxWidth().heightIn(min = 50.dp), color = if (c == odd) Color(0xFFFFE3D6) else Color(0xFFF6FAE6), shape = RoundedCornerShape(14.dp), border = Color(0x3326330F)) { Say(c, Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), sans(16.sp, Color(0xFF26330F), FontWeight.SemiBold), t.glow) } } }

/** A little pump house. */
private fun DrawScope.pump(c: Offset) { val d = density; drawRoundRect(Color(0xFF2B4A57), c - Offset(13 * d, 13 * d), Size(26 * d, 26 * d), CornerRadius(6 * d)); drawCircle(Color(0xFF8FD6E8), 8 * d, c); drawCircle(Color(0xFF2B4A57), 3 * d, c) }

/** Ploughed fields and a river, made once. */
private class LandArt(g: Glass, front: Int, plot: Plot, s: Size, private val d: Float) { private val far = plot.steps(s.maxDimension) + 6; private val water = band(plot, g, -front, 0.0, 0.55); private val glint = List(7) { i -> val r = Random(i + 2); val a = plot.at(g.on(g.along(plot.bounds.mid) + (i - 3) * far / 7) - g.n * (front * (0.15 + 0.25 * r.nextDouble()))); a to plot.at(plot.back(a) + g.run.unit * 0.9) }
    private val rows = Path().apply { val c = g.along(plot.bounds.mid); var k = 0.7; while (k < 14) { for (w in listOf(1, -1)) { val o = if (w == 1) k else k + 0.55; val a = plot.at(g.on(c - far) + g.n * (front * w * o)); val b = plot.at(g.on(c + far) + g.n * (front * w * o)); moveTo(a.x, a.y); lineTo(b.x, b.y) }; k += 0.62 } }; private val pen = Stroke(5 * d)
    private fun band(plot: Plot, g: Glass, way: Int, a: Double, b: Double): Path { val c = g.along(plot.bounds.mid); val u = g.run.unit * far; val o = g.on(c); val n = g.n * way.toDouble(); return Path().apply { listOf(o - u + n * a, o + u + n * a, o + u + n * b, o - u + n * b).map(plot::at).forEachIndexed { i, q -> if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; close() } }
    fun draw(s: DrawScope) = with(s) { drawPath(rows, Color(0x1F5B7A12), style = pen); drawPath(water, Color(0xFF6FB7D4)); for ((a, b) in glint) drawLine(Color(0x99FFFFFF), a, b, 1.6f * d, StrokeCap.Round) } }
