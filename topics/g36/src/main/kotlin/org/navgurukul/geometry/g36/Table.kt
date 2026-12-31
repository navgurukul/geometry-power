package org.navgurukul.geometry.g36

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans

// Way in 4. One claim, printed at both ends of a table, the far one turned round. Two plates lie between: what has my 'if', and what has yours.
// A triangle on my plate alone breaks my claim; one on your plate alone breaks yours. So nobody has to agree.

internal enum class Lie(val say: String) { MINE("only on the near plate"), BOTH("where the plates cross"), YOURS("only on the far plate"), OFF("beside the plates") }
/** Where a triangle belongs for "if near, then far". */
internal fun Claim.lie(ps: List<P>): Lie { val s = sortOf(ps, 1e-6); val a = p!!.test(s); val b = q.test(s); return if (a && b) Lie.BOTH else if (a) Lie.MINE else if (b) Lie.YOURS else Lie.OFF }

private val NEAR = Color(0xFFF2A65A); private val FAR = Color(0xFF7A6BD8)
/** The near plate and the far one: round, crossing, in the middle of the table until there are triangles to lay beside them ([dealt]). */
private fun plates(w: Float, h: Float, dealt: Boolean): Pair<Rect, Rect> { val d = minOf(w * 0.76f, h * 0.655f); val x = ((if (dealt) w * 0.79f else w) - d) / 2; return Rect(x, h - d, x + d, h) to Rect(x, 0f, x + d, d) }
private fun inOval(r: Rect, o: Offset) = ((o.x - r.center.x) / (r.width / 2)).let { it * it } + ((o.y - r.center.y) / (r.height / 2)).let { it * it } <= 1f
/** The place for the [i]th triangle that lies there. */
private fun seat(l: Lie, i: Int, w: Float, h: Float, rim: Float): Offset { val d = plates(w, h, true).first.width; val x = if (l == Lie.OFF) w * 0.885f else w * 0.395f + d * listOf(0f, 0.25f, -0.25f, 0.38f)[i % 4]; val y = when (l) { Lie.MINE -> (d + h - rim) / 2; Lie.BOTH -> h * 0.5f; Lie.YOURS -> (h - d + rim) / 2; Lie.OFF -> h * (0.24f + 0.26f * (i % 3)) }; return Offset(x, y) }

@Composable private fun End(claim: Claim, stamp: Verdict?, whose: String, modifier: Modifier, enabled: Boolean, onStamp: (Verdict) -> Unit) = Column(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { ClaimPaper(claim, if (enabled) Modifier.clearAndSetSemantics { contentDescription = "$whose ${claim.say()}" + if (stamp != null) " Stamped ${stamp.say}." else "" } else Modifier, stamp = stamp); if (enabled) Stamps(stamp, true, whose, true, onStamp) }

/** One round: both ends stamp, then the triangles are laid out and settle it. */
@Composable private fun Meal(stage: Stage, claim: Claim, ask: String, last: Boolean, count: Int, onDone: (Boolean) -> Unit) { val back = remember { claim.reverse }; var mine by remember { mutableStateOf<Verdict?>(null) }; var yours by remember { mutableStateOf<Verdict?>(null) }; var spins by remember { mutableIntStateOf(0) }; val spin by rememberRun(if (spins > 0) spins else null, stage.still, 900); val angle = if (spins == 0) 0f else 180f * (spins - 1 + part(spin, 0f, 1f))
    val tris = remember { val s = Pool.clear.groupBy { claim.lie(Pool.make(it, stage.rng)) }; val pick = LinkedHashSet<Sort>(); var i = 0; while (pick.size < minOf(count, s.values.sumOf { it.size }) && i < 12) { for (l in Lie.entries) s[l]?.shuffled(stage.rng)?.firstOrNull { it !in pick }?.let { if (pick.size < count) pick += it }; i++ }; pick.toList().shuffled(stage.rng).map { posed(stage, Pool.make(it, stage.rng)).ps } }
    var laid by remember { mutableStateOf(listOf<Lie>()) }; var slip by remember { mutableStateOf<Lie?>(null) }; val dealt = mine != null && yours != null; val current = tris.getOrNull(laid.size); val all = current == null; val sound = LocalSounds.current; var pull by remember { mutableStateOf<Offset?>(null) }
    val a = claim.verdict(); val b = back.verdict(); val settle by rememberRun(if (all) "x" else null, stage.still, 700)
    fun put(l: Lie) { val t = current ?: return; val true_ = claim.lie(t); slip = if (l == true_) null else true_; if (slip == null) sound.pop() else sound.thud(); laid = laid + true_ }
    val lone = laid.count { it == Lie.MINE }
    val say = when { all -> if (a == b && a == Verdict.ALWAYS) "Nothing 'can' lie on one plate alone, so 'both' ends say always." else if (a == b) "Each end has a breaker of its 'own', so both say '${a.say}'." else if (lone == 0) "Nothing 'can' lie on the near plate alone: only the far end breaks." else "Nothing 'can' lie on the far plate alone: only the near end breaks."
        dealt -> if (laid.isEmpty()) "Now lay this triangle where it 'belongs'." else if (slip != null) "It belongs ${slip!!.say}." else "Next one. Where does it 'belong'?"
        mine == null && yours == null -> ask; else -> "Now the other end reads it 'turned round'. Turn the table, or hand it over." }
    val seated = if (slip != null && laid.isNotEmpty()) sortOf(tris[laid.size - 1], 1e-6).words.replaceFirstChar { it.uppercase() } + "." else ""
    Place(Rooms.marble, say, if (all) (why(claim) ?: why(back) ?: if (mine != a || yours != b) "The stamps have been put right." else "") else if (dealt) seated.ifEmpty { if (laid.isEmpty()) "Drag it, or tap a button." else "" } else "", high = 72, back = { speckle() },
        pad = { if (all) Go(if (last) "Must both ends agree?" else "Another claim") { onDone(a == b) } else if (!dealt) Pick("Turn the table", enabled = spins == 0 || spin >= 1f) { spins++ } else Reach { for (l in Lie.entries) Pick(when (l) { Lie.MINE -> "Near"; Lie.BOTH -> "Both"; Lie.YOURS -> "Far"; Lie.OFF -> "Neither" }, says = "Lay it ${l.say}") { put(l) } } }) {
        // Once the triangles are out the table comes to rest with the near end near, whoever turned it.
        Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = if (dealt) 0f else angle }.padding(horizontal = 12.dp)) { val ends = !dealt
            Column(Modifier.fillMaxSize()) { End(back, if (all) b else yours, "Far end:", Modifier.zIndex(1f).graphicsLayer { rotationZ = if (dealt) 0f else 180f }, ends) { yours = it }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 5.dp)) { val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val u = androidx.compose.ui.platform.LocalDensity.current.density; val set = rememberGeo(); val home = Offset(w * 0.885f, h * 0.86f)
                fun lieAt(o: Offset): Lie { val (n, f) = plates(w, h, dealt); val x = inOval(n, o); val y = inOval(f, o); return if (x && y) Lie.BOTH else if (x) Lie.MINE else if (y) Lie.YOURS else Lie.OFF }
                Canvas(Modifier.fillMaxSize().testTag("plates").semantics { contentDescription = if (!dealt) "Two plates that cross" else if (current != null) "Two plates that cross. In hand: ${told(current)}" else "All triangles are laid out" }.fingerFor(laid.size, { o -> if (dealt && !all && (o - home).getDistance() < 44 * u) { pull = o; true } else dealt && !all }, { o, _ -> if (pull != null) pull = o },
                    { o, tapped -> val held = pull != null; pull = null; if (tapped && !held || !tapped && held && (o - home).getDistance() > 40 * u) put(lieAt(o)) })) {
                    val (n, f) = plates(w, h, dealt); for ((r, c) in listOf(f to FAR, n to NEAR)) { drawOval(Color(0x26000000), r.topLeft + Offset(0f, 4.dp.toPx()), r.size); drawOval(Color.White.copy(alpha = if (c == FAR) 1f else 0.55f), r.topLeft, r.size); drawOval(c.copy(alpha = 0.26f), r.topLeft, r.size) }
                    for ((r, c) in listOf(f to FAR, n to NEAR)) { drawOval(c, r.topLeft, r.size, style = Stroke(3.dp.toPx())); val i = 7.dp.toPx(); drawOval(c.copy(alpha = 0.4f), r.topLeft + Offset(i, i), Size(r.width - 2 * i, r.height - 2 * i), style = Stroke(1.dp.toPx())) }
                    val seen = HashMap<Lie, Int>(); val small = minOf(52.dp.toPx(), (h - n.width - 38.dp.toPx()) * 0.8f); for ((i, l) in laid.withIndex()) { val k = seen.merge(l, 1, Int::plus)!! - 1; val o = seat(l, k, w, h, 38.dp.toPx()); val bad = l == Lie.MINE || l == Lie.YOURS; if (all && bad) drawCircle(Color(0x33C01F3A), 32.dp.toPx() * settle, o); piece(tris[i], o, small); if (all && bad && settle > 0.5f) { drawCircle(Color(0xFFC01F3A), 9.dp.toPx(), o + Offset(22.dp.toPx(), -20.dp.toPx())); val m = o + Offset(22.dp.toPx(), -20.dp.toPx()); val q = 3.6.dp.toPx(); drawLine(Color.White, m - Offset(q, q), m + Offset(q, q), 2.dp.toPx()); drawLine(Color.White, m + Offset(-q, q), m + Offset(q, -q), 2.dp.toPx()) } }
                    if (dealt) { val style = sans(14.sp, Color(0xFF4A3B9A), FontWeight.Bold, TextAlign.Center); geo(set, claim.q.name36, Offset(f.center.x, 27.dp.toPx()), style); geo(set, claim.p!!.name36, Offset(n.center.x, h - 27.dp.toPx()), sans(14.sp, Color(0xFF8A4A00), FontWeight.Bold, TextAlign.Center)) }
                    if (dealt && current != null) { val o = pull ?: home; drawCircle(Color(0x22000000), 34.dp.toPx(), o + Offset(0f, 5.dp.toPx())); drawCircle(Color.White, 34.dp.toPx(), o); drawCircle(Color(0xFF6A2BA0), 34.dp.toPx(), o, style = Stroke(2.5.dp.toPx())); piece(current, o, 50.dp.toPx()) } }
                if (dealt && !all) for (l in Lie.entries) QuietSpot("Place ${l.say}", seat(l, 0, w, h, 38 * u)) { put(l) } }
            End(claim, if (all) a else mine, "Near end:", Modifier.padding(bottom = if (dealt) 11.dp else 0.dp), ends) { mine = it } } } } }
private fun DrawScope.piece(ps: List<P>, o: Offset, size: Float) { val s = Span.of(ps); val p = Plot(Rect(o - Offset(size / 2, size / 2), Size(size, size)), s); sorted(p, ps, Color(0xFF2B2430), Color(0x55FFFFFF), 2.4.dp) }
/** Short names that fit on the rim of a plate. */
internal val Prop.name36 get() = when (this) { Prop.TWO -> "two sides the same"; Prop.THREE -> "three sides the same"; Prop.DIFF -> "sides all different"; Prop.SQUARE -> "a square corner"; Prop.WIDE -> "a wide corner"; Prop.SHARP -> "all corners sharp"; Prop.NO_WIDE -> "no wide corner"; Prop.LANKY -> "lanky"; Prop.NOT_LANKY -> "not lanky"; Prop.NO_SQUARE -> "no square corner"; Prop.REST_SHARP -> "two sharp corners"; Prop.NO_TWO_SQUARE -> "not two square corners"; Prop.TWO_CORNERS -> "two corners the same"; Prop.THREE_CORNERS -> "three corners the same" }
/** Marble with chips of colour in it, strewn evenly. */
private val CHIPS = listOf(Color(0x22A35B3C), Color(0x225B6EA3), Color(0x224E7A5A), Color(0x22000000))
internal fun DrawScope.speckle() { for (i in 0 until 110) { val x = (i * 0.7548777f) % 1f * size.width; val y = (i * 0.5698403f) % 1f * size.height; drawOval(CHIPS[i % 4], Offset(x, y), Size((3 + i % 6).dp.toPx(), (3 + i % 4).dp.toPx())) } }

@Composable internal fun AcrossTable(stage: Stage) { val meals = remember { if (stage.depth <= 2) listOf(Claim(Prop.SQUARE, Prop.NO_WIDE), Claim(Prop.TWO, Prop.TWO_CORNERS)) else listOf(Claim(Prop.TWO, Prop.NO_WIDE), Claim(Prop.SHARP, Prop.NO_WIDE)) }; var round by remember { mutableIntStateOf(0) }; var said by remember { mutableStateOf<String?>(null) }; val sound = LocalSounds.current
    when { round < meals.size -> key(round) { Meal(stage, meals[round], if (round == 0) (if (stage.depth <= 2) "Read your end, and stamp it. The 'far end' has it turned round." else "One claim, two ends. Will the two stamps have to 'match'?") else "A new claim. Stamp both ends.", round == meals.size - 1, 4) { round++ } }
        round == meals.size -> { val right = said == "Sometimes"; Place(Rooms.marble, if (right) "Yes, 'sometimes': turned round, it is a claim of its own." else "Do a claim and its turned-round twin get the 'same' stamp?", if (said == null || right) "" else if (said == "Always") "One of your two tables ended with two different stamps." else "At one of your tables both stamps were the same.", high = 72, back = { speckle() }, pad = { if (right) Go("Now you") { round++ } else Reach { for (t in listOf("Always", "Sometimes", "Never")) Pick(t, on = said == t) { said = t; if (t == "Sometimes") sound.good() else sound.thud() } } }) {
            Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), Arrangement.spacedBy(22.dp, Alignment.CenterVertically)) { for (c in meals) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { ClaimPaper(c, stamp = c.verdict()); ClaimPaper(c.reverse, stamp = c.reverse.verdict()) } } } }
        else -> Question(stage, remember { Make.both(if (stage.depth <= 2) Claim(Prop.WIDE, Prop.REST_SHARP) else listOf(Claim(Prop.THREE, Prop.SHARP), Claim(Prop.TWO_CORNERS, Prop.TWO)).random(stage.rng), stage.rng, false) }) { stage.done(Keepsake("Turned round, 'if A then B' becomes 'if B then A'. That is a new claim, with its own breakers.", "B → A is the reverse of A → B", "“${meals[0].say()}” ${meals[0].verdict().say}. Turned round: ${meals[0].reverse.verdict().say}.")) } } }
