package org.navgurukul.geometry.g26

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.min

// What share is it? A sewing room. A worked note about one slice of a round cloth: its lace is the arc, its cloth the cover. The notes that follow have more and more gaps.

private val ROOM = down(Color(0xFF5E2B4E), Color(0xFF4A2142), Color(0xFF351731)); private val NOTE = Color(0xFFFFF8E7)
/** What stands in one place of a note. */
internal enum class Slot { PART, LACE, ARC, CLOTH, SLICE, RING }
/** One note about a slice ([a] degrees of a round of reach [r]), or about a ring when [hole] is above 0. [gaps]: what the learner writes. */
internal class Note(val r: Int, val a: Int, val hole: Int, val gaps: List<Slot>) { val part = Exact.of(Rat.of(a, 360))
    fun value(s: Slot): Exact = when (s) { Slot.PART -> part; Slot.LACE -> pi(2 * r); Slot.ARC -> if (hole > 0) pi(hole * hole) else pi(a * 2 * r, 360); Slot.CLOTH -> pi(r * r); Slot.SLICE -> pi(a * r * r, 360); Slot.RING -> pi(r * r - hole * hole) }
    fun shown(s: Slot): String = if (s == Slot.PART) share(a).let { "${it.first}/${it.second}" } else value(s).show()
    fun question(s: Slot): Q { val t = value(s); val rest = 360 - a; val bugs = when (s) { Slot.PART -> mapOf(Bug.OTHER to share(rest).let { "${it.first}/${it.second}" }); Slot.ARC -> if (hole > 0) mapOf(Bug.RIM to pi(2 * hole).show()) else mapOf(Bug.SWAP to pi(a * r * r, 360).show(), Bug.OTHER to pi(rest * 2 * r, 360).show()); Slot.SLICE -> mapOf(Bug.SWAP to pi(a * 2 * r, 360).show(), Bug.OTHER to pi(rest * r * r, 360).show()); Slot.LACE -> mapOf(Bug.SWAP to pi(r * r).show()); Slot.CLOTH -> mapOf(Bug.RIM to pi(2 * r).show()); Slot.RING -> mapOf(Bug.RING to pi((r - hole) * (r - hole)).show(), Bug.DOUBLE to pi(r * (r - hole)).show()) }
        val family = when (s) { Slot.PART, Slot.SLICE -> Make.SLICE; Slot.LACE -> Make.EDGE; Slot.ARC -> if (hole > 0) Make.ROUND else Make.EDGE; Slot.CLOTH -> Make.ROUND; Slot.RING -> Make.RING }
        return Q(family, if (a > 180 || hole > 0) 0.4 else 0.3, shown(s), bugs.filterValues { it != shown(s) }, if (hole > 0) Task.Ring(r, hole, 0.0, false) else Task.Slice(r, a, if (s == Slot.ARC) Task.Ask.ARC else Task.Ask.COVER), "", if (s == Slot.PART) "" else if (s == Slot.LACE || s == Slot.ARC && hole == 0) "cm" else "cm²", emptyList(), 2) } }
/** The notes of one sitting. After the first they are dealt afresh, all with whole numbers of π and no number twice in one note, from a plain share (1/9) to shares that must be cut down (72/360) and slices past half a turn. */
internal object Notes { val first = Note(6, 60, 0, emptyList())
    private fun some(gaps: List<Slot>, vararg ra: Pair<Int, Int>) = ra.map { (r, a) -> Note(r, a, 0, gaps) }
    val ones = some(listOf(Slot.SLICE), 9 to 40, 10 to 36, 8 to 45, 12 to 30); val twos = some(listOf(Slot.ARC, Slot.SLICE), 12 to 45, 9 to 120, 10 to 90, 18 to 60)
    val threes = some(listOf(Slot.PART, Slot.ARC, Slot.SLICE), 8 to 135, 10 to 108, 15 to 72, 10 to 144); val bigs = some(listOf(Slot.PART, Slot.ARC, Slot.SLICE), 6 to 240, 8 to 270, 9 to 240, 5 to 288)
    val rings = listOf(7 to 3, 8 to 5, 9 to 4, 10 to 7).map { (r, hole) -> Note(r, 60, hole, listOf(Slot.CLOTH, Slot.ARC, Slot.RING)) }; val ALL = listOf(first) + ones + twos + threes + bigs + rings
    fun deal(rng: kotlin.random.Random, deep: Boolean) = if (deep) listOf(first, twos.random(rng), bigs.random(rng), rings.random(rng)) else listOf(first, ones.random(rng), twos.random(rng), threes.random(rng)) }

@Composable
internal fun ShareWay(stage: Stage) { val deep = stage.depth >= 3; val notes = remember { Notes.deal(stage.rng, deep) }; var at by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current
    if (at >= notes.size) { val q = remember { Make.showing(if (deep) Bug.RING else Bug.OTHER, stage.rng, stage.world) }; AskView(stage, q) { stage.done(Keep.share(deep)) }; return }
    val note = notes[at]; val sat = remember(at) { if (at == 0 || note.hole > 0) Sat(25f, Look.PLAIN, 1f) else stage.sit(note.a) }; val open = remember(at) { mutableStateListOf<Slot>() }; var typed by remember(at) { mutableStateOf("") }; var given by remember(at) { mutableStateOf("") }; var asked by remember(at) { mutableStateOf<Slot?>(null) }; var who by remember(at) { mutableStateOf("") }
    LaunchedEffect(at, open.size) { stage.asked() }
    val gaps = note.gaps.filter { it !in open }; val slot = gaps.firstOrNull(); val compare = at == 0 && deep; val all = listOf(Slot.PART, Slot.LACE, Slot.ARC, Slot.CLOTH, Slot.SLICE); val fresh = asked != null; val (x, y) = share(note.a)
    val swap = remember { stage.rng.nextBoolean() }; val names = listOf("Asha", "Ravi")
    fun write(text: String) { val s = slot ?: return; val q = note.question(s); given = q.heard(text); stage.answered(q, given, hints = if (note.gaps.size < 3) 1 else 0, look = sat.look.takeIf { note.hole == 0 }, stage = 2); if (given == q.answer) sounds.good() else sounds.pop(); asked = s; open += s; typed = "" }
    fun choose(n: String) { val right = if (swap) names[1] else names[0]; who = n; val q = Q(Make.SLICE, 0.35, "1/6", mapOf(Bug.OTHER to "5/6"), Task.Slice(6, 60, Task.Ask.COVER), "", "", emptyList(), 2); stage.answered(q, if (n == right) "1/6" else "5/6", guess = 0.5, stage = 2); if (n == right) sounds.good() else sounds.pop() }
    val q = asked?.let { note.question(it) }; val bug = q?.bug(given)
    val say = when {
        compare -> if (who.isEmpty()) "Two people wrote about the 'rose' slice. Whose note is about the right piece?" else if (who == (if (swap) names[1] else names[0])) "Yes: 60° is '1/6' of a turn. The other note took the 5/6 left behind." else "That note took '5/6', the piece left behind. The rose slice is 60°: '1/6' of a turn."
        at == 0 -> if (open.isEmpty()) "A slice of a round cloth, 'lace' round its rim. Tap each '?' to see how it is found." else when (open.last()) { Slot.PART -> "60 of 360 degrees: '1/6' of a full turn."; Slot.LACE -> "All the 'lace' goes round the rim: 2π × 6."; Slot.ARC -> "The slice has '1/6' of the lace. Its bent edge is called an 'arc'."; Slot.CLOTH -> "The whole 'cloth' covers π × 6 × 6."; else -> "And 1/6 of the 'cloth'. A slice like this is called a 'sector'." }
        fresh && given != q!!.answer -> missed(note, asked!!, bug, given); fresh -> "Yes, '${given}'. " + hit(note, asked!!)
        slot == Slot.PART -> "This slice opens '${note.a}°'. What 'share' of a full turn is that?"; slot == Slot.ARC && note.hole > 0 -> "A round is cut out that 'reaches ${note.hole}'. How much 'cloth' went with it?"; slot == Slot.ARC -> "How much 'lace' runs along this slice?"; slot == Slot.SLICE -> "How much 'cloth' is in this slice?"; slot == Slot.CLOTH -> "Now a ring. How much 'cloth' was the whole round, before the cut?"; else -> "And how much 'cloth' is left in the ring?" }
    val done = if (compare) who.isNotEmpty() else if (at == 0) open.size == all.size else gaps.isEmpty()
    val keys = !compare && at > 0 && !fresh
    Place(say, ROOM, light = true, high = if (at == 0) 76 else 236, pad = { when {
        compare && who.isEmpty() -> Reach { for (n in names) Pick("$n's note") { choose(n) } }
        keys -> Keys(typed, { typed = it }, if (slot == null || slot == Slot.PART) "" else note.question(slot).unit) { write(it) }
        fresh -> { for (l in workings(note, asked!!)) Sum(l); Go("Go on") { if (done) at++ else { asked = null; given = "" } } }
        else -> Go("Go on", done) { at++ } } }) {
        val lit = if (fresh) asked else if (at == 0) open.lastOrNull() else slot
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f).fillMaxWidth()) { ClothScene(note, sat, lit, if (compare && who.isNotEmpty() || bug == Bug.OTHER) Bug.OTHER else null, compare, cut = at == 0 || fresh) }
            if (compare) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for ((i, n) in names.withIndex()) { val right = (i == 0) != swap; val s = if (right) "1/6" else "5/6"; val lace = if (right) "2π" else "10π"; val cloth = if (right) "6π" else "30π"
                Column(Modifier.weight(1f).background(NOTE, RoundedCornerShape(14.dp)).border(if (who == n) 3.dp else 0.dp, if (who == n) Hue.coverLight else NOTE, RoundedCornerShape(14.dp)).clickable(enabled = who.isEmpty()) { choose(n) }.padding(12.dp), Arrangement.spacedBy(3.dp)) { Geo(n, style = display(18.sp, Hue.deep)); for (l in listOf("'$s' of a turn", "'lace': $lace cm", "'cloth': $cloth cm²")) Geo(tinted(l), style = sans(15.sp, Hue.ink, FontWeight.SemiBold)) } } }
            else NoteTable(note, x, y, slot.takeIf { !fresh }, if (at == 0) all.filter { it !in open } else gaps, asked.takeIf { fresh }, at == 0) { if (it !in open) { open += it; sounds.pop() } } } } }

/** The line of the note, worked out. */
private fun workings(n: Note, s: Slot): List<String> { val (x, y) = share(n.a); return when (s) { Slot.PART -> listOf("${n.a} ÷ 360 = '$x/$y'"); Slot.ARC -> if (n.hole > 0) listOf("π × ${n.hole} × ${n.hole} = '${n.shown(s)}'") else listOf("whole rim: 2π × ${n.r} = ${n.shown(Slot.LACE)}", "'arc': $x/$y of ${n.shown(Slot.LACE)} = '${n.shown(s)}'"); Slot.SLICE -> listOf("whole: π × ${n.r} × ${n.r} = ${n.shown(Slot.CLOTH)}", "'sector': $x/$y of ${n.shown(Slot.CLOTH)} = '${n.shown(s)}'"); Slot.CLOTH -> listOf("π × ${n.r} × ${n.r} = '${n.shown(s)}'"); Slot.RING -> listOf("${n.shown(Slot.CLOTH)} − ${n.shown(Slot.ARC)} = '${n.shown(s)}'"); Slot.LACE -> emptyList() } }
private fun hit(n: Note, s: Slot) = when (s) { Slot.PART -> "The other shares follow from it."; Slot.ARC -> if (n.hole > 0) "That much is gone." else "The same share of the 'lace'. This is the 'arc'."; Slot.SLICE -> "The same share of the 'cloth': a 'sector'."; Slot.RING -> "The whole, less the 'hole'."; Slot.CLOTH -> "Now for the 'hole'."; Slot.LACE -> "" }
private fun missed(n: Note, s: Slot, bug: String?, given: String): String { val (x, y) = share(n.a); val g = pretty(given); val t = n.shown(s)
    return when { bug == Bug.OTHER -> "'$g' is the pale piece, the one left behind. The rose one has '$t'."; bug == Bug.SWAP -> if (s == Slot.ARC) "'$g' is the 'cloth' in it. Its lace is $x/$y of ${n.shown(Slot.LACE)}: '$t'." else "'$g' is its 'lace'. Its cloth is $x/$y of ${n.shown(Slot.CLOTH)}: '$t'."
        bug == Bug.RIM -> "'$g' would be its 'lace'. Its cloth is reach × reach × π: '$t'."; bug == Bug.RING -> "'$g' is a small round that reaches ${n.r - n.hole}. Take the hole from the whole: '$t'."; bug == Bug.DOUBLE -> "'$g' shares by reach. Take the hole from the whole: '$t'."
        s == Slot.PART -> "You said '$g'. It is ${n.a} of 360 degrees: '$t'."; s == Slot.ARC && n.hole > 0 -> "You said '$g'. The hole took π × ${n.hole} × ${n.hole}: '$t'."; s == Slot.ARC -> "You said '$g'. It is $x/$y of ${n.shown(Slot.LACE)}: '$t'."; s == Slot.SLICE -> "You said '$g'. It is $x/$y of ${n.shown(Slot.CLOTH)}: '$t'."; s == Slot.CLOTH -> "You said '$g'. It was π × ${n.r} × ${n.r}: '$t'."; else -> "You said '$g'. It is ${n.shown(Slot.CLOTH)} less ${n.shown(Slot.ARC)}: '$t'." } }

@Composable private fun NoteTable(n: Note, x: Int, y: Int, now: Slot?, hidden: List<Slot>, fresh: Slot?, tap: Boolean, onTap: (Slot) -> Unit) = Column(Modifier.fillMaxWidth().background(NOTE, RoundedCornerShape(16.dp)).padding(10.dp), Arrangement.spacedBy(6.dp)) {
    @Composable fun cell(s: Slot, m: Modifier, before: String = "") { val hide = s in hidden; val says = mapOf(Slot.PART to "share of a turn", Slot.LACE to "whole lace", Slot.ARC to if (n.hole > 0) "cloth cut out" else "lace of the slice", Slot.CLOTH to "whole cloth", Slot.SLICE to "cloth of the slice", Slot.RING to "cloth of the ring")[s]!!
        Box(m.heightIn(min = if (tap) 48.dp else 34.dp).background(if (s == now || s == fresh) Color(0xFFFFE2A8) else Color.White, RoundedCornerShape(10.dp)).border(if (s == now) 2.dp else 1.dp, if (s == now) Hue.cover else Hue.ink.copy(alpha = 0.15f), RoundedCornerShape(10.dp)).then(if (tap && hide) Modifier.clickable { onTap(s) } else Modifier).semantics(mergeDescendants = true) { contentDescription = if (hide) "$says, not known yet" else "$says ${n.shown(s)}" }, Alignment.Center) { Geo(tinted(if (hide) "$before?" else before + n.shown(s)), style = display(18.sp, if (hide) Hue.deep else Hue.ink)) } }
    @Composable fun head(t: String, m: Modifier) = Box(m, Alignment.Center) { Geo(tinted(t), style = sans(15.sp, Hue.ink, FontWeight.Bold)) }
    if (n.hole > 0) for ((t, s) in listOf("the whole, reach ${n.r}" to Slot.CLOTH, "cut out, reach ${n.hole}" to Slot.ARC, "'the ring'" to Slot.RING)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { head(t, Modifier.weight(1.5f)); cell(s, Modifier.weight(1f), if (s == Slot.ARC) "− " else "") }
    else { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { head("", Modifier.weight(1.1f)); head("'lace', cm", Modifier.weight(1f)); head("'cloth', cm²", Modifier.weight(1f)) }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { head("whole, 360°", Modifier.weight(1.1f)); cell(Slot.LACE, Modifier.weight(1f)); cell(Slot.CLOTH, Modifier.weight(1f)) }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { cell(Slot.PART, Modifier.weight(1.1f), "${n.a}°: "); cell(Slot.ARC, Modifier.weight(1f)); cell(Slot.SLICE, Modifier.weight(1f)) } } }

/** A round embroidered cloth with lace about its rim. What the note speaks of now stands out. */
@Composable
private fun ClothScene(n: Note, sat: Sat, lit: Slot?, other: String?, compare: Boolean, /** The parts of a full turn, which would give the share away while it is asked for. */ cut: Boolean) = BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo()
    Canvas(Modifier.fillMaxSize().testTag("cloth").semantics { contentDescription = if (n.hole > 0) "A round cloth that reaches ${n.r} cm, with a round of ${n.hole} cm cut out of its middle." else "A round cloth that reaches ${n.r} cm. A rose slice opens ${n.a} degrees." }) { val hi = min(w, h) / 2 - 17 * d; val c = Offset(w / 2, h / 2); val lo = hi * n.hole / n.r; val rose = Color(0xFFE98FA3); val pale = Color(0xFFF7E9D8); val a = n.a.toFloat()
        drawCircle(Color(0x44000000), hi + 5 * d, c + Offset(2 * d, 5 * d)); val loops = 48; val lace = lit == Slot.LACE; for (i in 0 until loops) { val g = sat.start + i * 360f / loops; val inside = n.hole == 0 && i * 360f / loops < a; val hot = lace || lit == Slot.ARC && n.hole == 0 && inside; drawCircle(if (hot) Hue.rim else Color.White.copy(alpha = 0.9f), hi * 0.062f, c + way(g + 3.75f) * (hi + 4 * d), style = Stroke((if (hot) 3.4f else 2f) * d)) }
        val whole = lit == Slot.CLOTH; drawCircle(if (n.hole > 0) rose else if (whole) Color(0xFFFFD98F) else pale, hi, c)
        if (n.hole == 0) { pens.a.wedge(c, 0f, hi, sat.start, a); drawPath(pens.a, if (whole) Color(0xFFFFC765) else rose); if (other != null) { pens.b.wedge(c, 0f, hi * 0.97f, sat.start + a, 360 - a); drawPath(pens.b, Hue.deep.copy(alpha = 0.25f)); drawPath(pens.b, Hue.deep, style = Stroke(3 * d, pathEffect = pens.long)) } }
        // Stitches: rings of small petals.
        for ((k, m) in listOf(0.34f to 9, 0.62f to 16, 0.86f to 26)) for (i in 0 until m) { val r = k * hi; if (r < lo + 8 * d) continue; val o = c + way(i * 360f / m + k * 50) * r; val z = way(i * 360f / m + k * 50) * (5.5f * d); val e = Offset(-z.y, z.x) * 0.55f; val col = Color(0xFF9B3D5E).copy(alpha = 0.55f); drawLine(col, o - z, o + z, 1.6f * d, StrokeCap.Round); drawLine(col, o - e, o + e, 1.6f * d, StrokeCap.Round) }
        if (n.hole > 0) { drawCircle(Color(0xFF45203D), lo, c); drawCircle(Color.White, lo, c, style = Stroke(2.4f * d, pathEffect = pens.long)); if (lit == Slot.ARC) { drawCircle(Color(0xFFF7E9D8), lo - 3 * d, c); drawCircle(Hue.cover, lo - 3 * d, c, style = Stroke(3 * d)) }; if (whole) drawCircle(Hue.coverLight, hi, c, style = Stroke(5 * d)) }
        else { drawPath(pens.a, Hue.ink, style = Stroke((if (lit == Slot.SLICE) 4 else 2.4f).toFloat() * d, join = ROUND_PEN)); if (lit == Slot.PART && cut) { val g = gcd(n.a, 360); for (i in 0 until 360 / g) drawLine(Hue.ink.copy(alpha = if (i * g <= n.a) 0.9f else 0.35f), c, c + way(sat.start + i * g) * hi, 1.8f * d) } }
        if (n.hole > 0) { val e = way(30f); val f = way(150f); drawLine(Hue.reach, c, c + e * hi, 3 * d, StrokeCap.Round); drawLine(Hue.reach, c, c + f * lo, 3 * d, StrokeCap.Round); drawCircle(Hue.reach, 4 * d, c); plate(set, "${n.r} cm", c + e * (hi * 0.74f), Hue.reach, d, 15f); plate(set, "${n.hole} cm", c + f * lo * 0.6f + Offset(0f, 12 * d), Hue.reach, d, 15f) }
        else { val e = way(sat.start); drawLine(Hue.reach, c, c + e * hi, 3.4f * d, StrokeCap.Round); plate(set, "${n.r} cm", c + e * (hi * 0.62f) + way(sat.start - 90f) * (13 * d), Hue.reach, d, 15f); plate(set, "${n.a}°", c + way(sat.start + a / 2) * (if (a > 180) 26 * d else min(hi * 0.5f, 24 * d / kotlin.math.sin(a / 2 * PI / 180).toFloat())), Hue.deep, d, 15f) } } }
