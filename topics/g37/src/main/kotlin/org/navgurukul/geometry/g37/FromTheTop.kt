package org.navgurukul.geometry.g37

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Parallel
import org.navgurukul.geometry.core.geo.SameAngle
import org.navgurukul.geometry.core.geo.SameLength
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.rememberNames

// What would settle it? The wish hangs under the roof. Under it hang what would give it, and what would give that, until every rope ends in a stone.

/** What to look for, said as a wish. */
internal val Br.wish get() = when (this) { Br.PARTS -> "two matching triangles"; Br.ALT -> "parallel lines"; Br.ALT_BACK -> "equal corners between them"; Br.ISO -> "two equal sides"; Br.ISO_BACK -> "two equal corners"; Br.SAME, Br.SAME_CORNER -> "both equal a third"; Br.LESS -> "take equals away"; Br.MORE -> "add equals"; Br.HALVES -> "halves of equals"; Br.SQUARE -> "a line square on it"; Br.STRAIGHT -> "equal corners on a line"; Br.THIRD -> "the other two corners"; Br.TOPS -> "two even triangles"; else -> plain }

/** One plank of the mobile. */
@Stable internal class Knot(val fact: Int, val up: Knot?) { var rule by mutableStateOf<Rule?>(null); var kids by mutableStateOf(emptyList<Knot>()); val level: Int = (up?.level ?: -1) + 1
    fun all(): List<Knot> = listOf(this) + kids.flatMap { it.all() }; fun above(): List<Int> = generateSequence(up) { it.up }.map { it.fact }.toList() }
@Stable internal class Mobile(val cast: Cast, val given: List<Int>, val top: Int, val rows: Int = 4) { val m = cast.model; val root = Knot(top, null); private val from = maskOf(given)
    fun ground(k: Knot) = k.fact in given || k.fact == m.seen
    /** A wish that comes back to itself. */ fun loops(k: Knot) = k.fact in k.above()
    /** Hangs with nothing under it, and is no stone. */ fun open(): Knot? = root.all().firstOrNull { it.kids.isEmpty() && !ground(it) }
    fun hang(k: Knot, r: Rule) { k.rule = r; k.kids = r.legs.map { Knot(it, k) } }
    fun cut(k: Knot) { k.rule = null; k.kids = emptyList() }
    val done get() = open() == null
    /** Up to [n] ways to get this one, a good one always among them if there is any. */
    fun ways(k: Knot, n: Int = 3): List<Rule> { val rs = m.rules.filter { it.out == k.fact && it.br.holds && it.br != Br.THIRD && it.br != Br.TOPS }; fun cost(r: Rule) = r.legs.sumOf { l -> if (l in k.above() || l == k.fact) 50 else m.prove(from, l, but = maskOf(k.above() + k.fact))?.size?.times(3) ?: 40 } + r.br.ordinal * 0.01
        val best = rs.groupBy { it.br }.map { (_, x) -> x.minBy(::cost) }.sortedBy(::cost); return best.take(n).sortedBy { it.br.ordinal } }
    /** The best way, or null when nothing given reaches this one without going round. */
    fun best(k: Knot): Rule? = m.prove(from, k.fact, but = maskOf(k.above()))?.lastOrNull() }

@Composable internal fun FromTheTop(stage: Stage) { val deep = stage.depth; val acts = remember { if (deep <= 3) listOf("watch", "gap", "all") else listOf("gap", "all", "all") }; var at by remember { mutableIntStateOf(0) }; var kept by remember { mutableStateOf<Keepsake?>(null) }
    val end: (Keepsake?) -> Unit = { k -> if (k != null) kept = k; if (at < acts.lastIndex) at++ else stage.done(kept) }
    key(at) { when (acts[at]) { "watch" -> Watch(stage, end); "gap" -> Hoist(stage, remember { gap(stage, deep) }, "gap", end); else -> Hoist(stage, remember { task(stage, if (deep <= 3) 2 else 3, if (deep <= 3) listOf(Model.TENT, Model.POSTS, Model.WINGS) else if (at == 1) listOf(Model.LEAN) else listOf(Model.EVEN, Model.BOW)) }, "all$at", end) } } }
/** Two stones and a top that is [steps] steps up through the matching triangles. */
private fun task(stage: Stage, steps: Int, ms: List<Model>): Mobile { val rng = stage.rng; repeat(3000) { val m = ms.random(rng); val top = m.stones.random(rng); val given = (m.stones - top).shuffled(rng).take(2); val p = m.prove(maskOf(given), top); if (p != null && p.size == steps && p.any { it.out == m.twins } && given.all { g -> p.any { g in it.legs } }) return Mobile(Cast.of(m, stage.pose(), rng), given, top, steps + 1) }
    val m = Model.KITE; return Mobile(Cast.of(m, stage.pose(), rng), listOf("AB = AD", "CB = CD").map { m.id(it) }, m.id("∠ABC = ∠ADC"), 3) }
private fun gap(stage: Stage, deep: Int) = task(stage, if (deep <= 3) 2 else 3, if (deep <= 3) listOf(Model.KITE) else listOf(Model.BOW)).also { mob -> mob.best(mob.root)!!.let { mob.hang(mob.root, it) }; if (deep > 3) mob.root.kids.firstOrNull { !mob.ground(it) }?.let { k -> mob.best(k)?.let { mob.hang(k, it) } } }

/** Ella looks for a way down and says what goes through her head, a miss included. */
@Composable private fun Watch(stage: Stage, end: (Keepsake?) -> Unit) { val m = Model.BOW; val sounds = LocalSounds.current; val mob = remember { Mobile(Cast.of(m, stage.pose(), stage.rng, plain = true), listOf(m.id("AM = DM"), m.id("BM = CM")), m.id("AB ∥ CD")) }; var step by remember { mutableIntStateOf(0) }; val c = mob.cast; val corner = remember { m.id("∠BAM = ∠CDM") }
    val says = listOf("I want 'AB ∥ CD'. I do not start from my two stones: I ask what would give me 'parallel'.", "Equal corners between the lines would do. Then what would give me equal corners?", "Two matching triangles would! So: what would make these two match?", "Three sides: two are given, but nobody told me 'AB = CD'. That rope ends in the air, so I cut it.", "Side, corner, side: anyone can see the corner at the crossing. Now every rope ends in a stone!")
    fun next() { step++; sounds.pop(); when (step) { 1 -> mob.hang(mob.root, m.rule(mob.top, Br.ALT_BACK, listOf(corner))!!); 2 -> mob.hang(mob.root.kids[0], m.rule(corner, Br.PARTS, listOf(m.twins))!!)
        3 -> mob.hang(mob.root.kids[0].kids[0], m.rules.first { it.out == m.twins && it.br == Br.SSS }); 4 -> { val k = mob.root.kids[0].kids[0]; mob.cut(k); mob.hang(k, m.rules.first { it.out == m.twins && it.br == Br.SAS && it.legs.toSet() == (mob.given + m.seen).toSet() }); sounds.good() }; 5 -> end(null) } }
    Place(says[minOf(step, 4)], Air.BRIDGE, high = 74, pad = { Go(when (step) { 3 -> "Cut that rope"; 4 -> "My turn"; else -> "What next?" }) { next() } }) { Rigging(constraints.box(), mob, "watch$step", null, if (step == 4) EllaMood.PROUD else if (step == 3) EllaMood.CURIOUS else EllaMood.THINKING) {} } }

/** The learner hangs the ways. Nothing is wrong to try; a rope that ends in the air is cut. */
@Composable private fun Hoist(stage: Stage, mob: Mobile, beat: String, end: (Keepsake?) -> Unit) { val sounds = LocalSounds.current; val c = mob.cast; val open = mob.open(); var cuts by remember { mutableIntStateOf(0) }; var hung by remember { mutableIntStateOf(0) }; val dead = open != null && open.up != null && (mob.loops(open) || mob.best(open) == null); val goal = c.said[mob.top]; val ways = remember(open) { if (open == null) emptyList() else mob.ways(open) }; var missed by remember(open) { mutableStateOf(false) }
    /** Where the figure has one way only, there is still something else to look for, and nothing here gives it. */
    val third = if (open == null || ways.size != 1) null else when (c.facts[open.fact]) { is SameLength -> "a third equal length" to "Nobody told you of a length that equals both. What else would settle '${c.said[open.fact]}'?"; is SameAngle -> "a third equal corner" to "Nobody told you of a corner that equals both. What else would settle '${c.said[open.fact]}'?"; is Parallel -> "a third line beside both" to "There is no third line beside both. What else would settle '${c.said[open.fact]}'?"; else -> null }
    val say = when { missed -> third!!.second; open == null -> "Every rope ends in a stone. Read it from below, and '$goal' is certain."; mob.loops(open) -> "'${c.said[open.fact]}' again: that is what we wanted above. This rope goes round in a circle."; dead -> "Nothing that is given leads to '${c.said[open.fact]}'. That rope ends in the air."; hung == 0 && beat == "gap" -> "One place is still empty. What would settle '${c.said[open.fact]}'?"; hung == 0 -> "You want '$goal'. What would settle it?"; else -> "Now, what would settle '${c.said[open.fact]}'?" }
    Place(say, Air.BRIDGE, high = 126, pad = { if (open == null) Go("Go on") { end(Keepsake("Start from what you want, and ask what would settle it. Stop when every rope ends in something given or seen.", signs(c, mob.given, c.model.prove(maskOf(mob.given), mob.top)!!), "I worked down from $goal to the stones.")) }
        else if (dead) Go("Cut that rope") { mob.cut(open.up!!); cuts++; sounds.pop() } else Reach { for (r in ways) Soft(r.br.wish, Air.BRIDGE, size = 15) { mob.hang(open, r); hung++; if (mob.done) sounds.good() else sounds.pop() }; if (third != null) Soft(third.first, Air.BRIDGE, enabled = !missed, size = 15) { missed = true; sounds.note(240.0) } } }) {
        Rigging(constraints.box(), mob, "$beat$hung$cuts", if (dead) open else null, if (open == null) EllaMood.PROUD else if (dead) EllaMood.CURIOUS else EllaMood.THINKING) {} } }

@Composable private fun Rigging(size: Size, mob: Mobile, beat: String, dead: Knot?, mood: EllaMood, onTap: () -> Unit) { val d = px(); val names = rememberNames(); val c = mob.cast; val dp = 1 / d
    val all = mob.root.all(); val rows = maxOf(mob.rows, all.maxOf { it.level } + 1); val high = 40 * d; val card = Rect(10 * d, 22 * d, size.width * 0.62f, 22 * d + (size.height - 46 * d - rows * high - (rows - 1) * 34 * d).coerceIn(size.height * 0.27f, 230 * d)); val plot = remember(size) { Plot.fit(c.even, card.size, 28 * d).let { Plot(it.rect.translate(card.topLeft), it.bounds) } }; val f = remember { Drawn2(c, c.even) }; val open = mob.open()
    val y0 = card.bottom + 14 * d; val gap = ((size.height - y0 - 16 * d - rows * high) / (rows - 1)).coerceIn(10 * d, 58 * d)
    val at = remember(all, size) { val at = HashMap<Knot, Rect>(); fun lay(k: Knot, x: Float, w: Float) { val h = if (w < 140 * d) high + 6 * d else high; at[k] = Rect(Offset((x - w / 2).coerceIn(5 * d, size.width - w - 5 * d), y0 + k.level * (high + gap)), Size(w, h)); val n = k.kids.size; val c0 = at.getValue(k).center.x; val kw = if (n == 1) (if (k.level == 0) 214 * d else minOf(w + 40 * d, 200 * d)) else minOf(150 * d, (size.width - 12 * d) / n - 6 * d); val mid = c0.coerceIn(minOf(size.width / 2, (n * (kw + 6 * d)) / 2 + 4 * d), maxOf(size.width / 2, size.width - (n * (kw + 6 * d)) / 2 - 4 * d)); k.kids.forEachIndexed { i, q -> lay(q, mid + (i - (n - 1) / 2f) * (kw + 6 * d), kw) } }
        lay(mob.root, size.width / 2, 214 * d); at }
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Hanging from the roof: " + all.joinToString(". ") { k -> c.facts[k.fact].spoken() + if (mob.ground(k)) ", a stone" else if (k.kids.isEmpty()) ", nothing under it yet" else ", held by ${k.rule!!.br.plain}" }; shows(Seen(beat, mob)) }.fingerFor(beat, onDown = { true }, onUp = { _, t -> if (t) onTap() })) {
        // The bridge above, striped yellow.
        drawRect(Color(0xFF3E557F), Offset.Zero, Size(size.width, 13 * d)); clipRect(0f, 0f, size.width, 13 * d) { var x = -20 * d; while (x < size.width) { drawLine(Color(0xFFFFC93C), Offset(x, 16 * d), Offset(x + 14 * d, -3 * d), 8 * d); x += 30 * d } }
        for (x in listOf(card.left + 20 * d, card.right - 20 * d)) drawLine(Color(0xFF3E557F), Offset(x, 13 * d), Offset(x, card.top), 2 * d)
        drawRoundRect(Color(0x33203050), card.topLeft + Offset(2 * d, 5 * d), card.size, CornerRadius(6 * d)); drawRoundRect(Color.White, card.topLeft, card.size, CornerRadius(6 * d)); plot.ink.clear(); figureOn(plot, names, f, mob.given, if (open != null) c.facts[open.fact].parts() else emptyList(), paper = Color.White, fill = Color(0x4A6FA0E0), letters = 17f)
        val r0 = at.getValue(mob.root); drawLine(Color(0xFF5A6E92), Offset(size.width * 0.8f, 13 * d), Offset(minOf(size.width * 0.8f, r0.right - 14 * d), r0.top), 2.4f * d)
        for (k in all) for (kid in k.kids) { val a = at.getValue(k); val b = at.getValue(kid); val cut = kid === dead; val s = Offset(a.center.x + (b.center.x - a.center.x) * 0.55f, a.bottom - 2 * d); drawLine(if (cut) Hue.bad else Color(0xFF5A6E92), s, Offset(b.center.x, b.top + 2 * d), (if (cut) 3.4f else 2.4f) * d); drawCircle(Color(0xFFFFC93C), 4 * d, s); drawCircle(Color(0xFFFFC93C), 4 * d, Offset(b.center.x, b.top + 2 * d)) }
        for (k in all) { val b = at.getValue(k); if (mob.ground(k)) stone(names.set, b, c.said[k.fact], k.fact == c.model.seen, size = 16f) else { plank(names.set, b, c.said[k.fact], lit = k === open, size = 17f); if (k === open) drawRoundRect(if (k === dead) Hue.bad else Color(0xFFE08A00), b.topLeft - Offset(2 * d, 2 * d), Size(b.width + 4 * d, b.height + 4 * d), CornerRadius(6 * d), style = Stroke(3.4f * d))
            if (k === open && k !== dead) { val q = Offset(b.center.x, b.bottom + 15 * d); drawCircle(Color(0xFFE08A00), 11 * d, q); write(names.set, "?", q, 20 * d, 16f, Color.White) }; val r = k.rule; if (r != null && r.br.twins) write(names.set, r.br.code, Offset(b.right - 22 * d, b.top - 8 * d), 40 * d, 13f, Color(0xFF16233C)) } }
        val low = all.filter { it.kids.isEmpty() && mob.ground(it) }; if (open == null) for (k in low) { val b = at.getValue(k); drawLine(Color(0xFF16233C), Offset(b.left + 8 * d, b.bottom + 7 * d), Offset(b.right - 8 * d, b.bottom + 7 * d), 3 * d, StrokeCap.Round) } }
    Ella(Modifier.offset((size.width * 0.66f * dp).dp, ((card.bottom - 52 * d) * dp).dp).size(96.dp, 52.dp), mood) }
