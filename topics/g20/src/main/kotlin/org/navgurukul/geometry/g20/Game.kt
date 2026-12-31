package org.navgurukul.geometry.g20

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.sin
import kotlin.random.Random

// Crust and Crumb. A flat loaf, crisp at the rim and soft inside, is cut so that everybody gets exactly the crust and the squares they asked for.

internal val LINEN = Brush.verticalGradient(listOf(Color(0xFFFBEFE6), Color(0xFFF3DCCB), Color(0xFFE6BFA6)))
private val RIND = Color(0xFF9A4F17); private val CRUMB = Color(0xFFFBE3AE); private val PORE = Color(0xFFEBC77C); private val SCORE = Color(0xFFD9A95A)
private val TINT = listOf(Color(0xFFA9CDE8), Color(0xFFF4B6C2), Color(0xFFC2DE9B)); private val NAMEINK = listOf(Color(0xFF1F4E79), Color(0xFF97283F), Color(0xFF2C6E1D))

/** A chequered cloth under the bread. */
internal fun DrawScope.cloth(u: Float) { val s = 46 * u; var x = 0f; while (x < size.width) { drawRect(Color(0xFFCF6B57).copy(alpha = 0.10f), Offset(x, 0f), Size(s / 2, size.height)); x += s }; var y = 0f; while (y < size.height) { drawRect(Color(0xFFCF6B57).copy(alpha = 0.10f), Offset(0f, y), Size(size.width, s / 2)); y += s } }
/** What the loaf looks like, made once for its place. */
internal class Bread(val v: V, val tin: Tin) { val shape = pathOf(Loop.corners(tin.ring).map { v.at(it) }); val pores = Path(); val lines = Path()
    init { val r = Random(11); for (c in tin.cells) repeat(4) { val p = v.at(c.x + 0.12 + 0.76 * r.nextDouble(), c.y + 0.12 + 0.76 * r.nextDouble()); val s = v.u * (0.025f + 0.045f * r.nextFloat()); pores.addOval(Rect(p.x - s * 1.4f, p.y - s, p.x + s * 1.4f, p.y + s)) }
        for (c in tin.cells) for (d in 0..1) if (c.to(d) in tin.cells) { val k = c.rod(d); val a = v.at(k.a); val b = v.at(k.b); lines.moveTo(a.x, a.y); lines.lineTo(b.x, b.y) } } }
internal fun DrawScope.loaf(b: Bread, v: V, u: Float) { translate(3 * u, 8 * u) { drawPath(b.shape, Color.Black.copy(alpha = 0.20f)); drawPath(b.shape, Color.Black.copy(alpha = 0.20f), style = Stroke(v.u * 0.24f, join = StrokeJoin.Round)) }; drawPath(b.shape, RIND, style = Stroke(v.u * 0.26f, join = StrokeJoin.Round)); drawPath(b.shape, CRUMB); drawPath(b.pores, PORE); drawPath(b.lines, SCORE, style = Stroke(1.5f * u)); drawPath(b.shape, Color(0xFFD98A3A), style = Stroke(v.u * 0.09f, join = StrokeJoin.Round)) }

/** What somebody asked for, and after serving what lies on the plate: crust as one straight line, squares as squares. */
@Composable
private fun Card(name: String, i: Int, want: Want, has: Want?, k: Float, on: Boolean, modifier: Modifier) { val set = rememberGeo(); val font = LocalDensity.current.fontScale
    val says = "$name asked for ${want.crust} crusts and ${want.squares} squares." + if (has != null) " On the plate: ${has.crust} crusts and ${has.squares} squares." else ""
    Canvas(modifier.semantics { contentDescription = says }) { val u = density; val w = size.width; val h = size.height; drawRoundRect(Color.Black.copy(alpha = 0.12f), Offset(1 * u, 3 * u), Size(w - 2 * u, h - 4 * u), CornerRadius(12 * u)); drawRoundRect(Color.White, Offset(0f, 0f), Size(w, h - 4 * u), CornerRadius(12 * u)); drawRoundRect(TINT[i], Offset(0f, 0f), Size(w, 25 * u * font), CornerRadius(12 * u)); drawRect(TINT[i], Offset(0f, 12 * u), Size(w, 25 * u * font - 12 * u)); geo(set, name, Offset(w / 2, 13 * u * font), display(15.sp, NAMEINK[i]))
        val top = 25 * u * font; val left = (h - 5 * u - top) / 2; val words = 11 * u * font; val room = w - 16 * u; val one = minOf(8 * u, room / maxOf(10, want.crust, want.squares, has?.crust ?: 0, has?.squares ?: 0)); val b = one * 0.62f
        // The order, and right under it what came: as long as each other when it is right.
        fun part(k0: Int, word: String, n: Int, got: Int?, ink: Color) { val y = top + k0 * left; val says0 = "$word $n"; val free = w - 14 * u - if (got == null) 0f else set.set("$got", display(16.sp, ink)).w.coerceAtLeast(14 * u) + 8 * u; val full = set.set(says0, display(14.sp, ink)).w; val size = 14f * (free / full).coerceIn(0.6f, 1f); val t = set.set(says0, display(size.sp, ink)); geo(set, says0, Offset(8 * u + t.w / 2, y + words), display(size.sp, ink)); val y1 = y + words * 2 + 1.5f * u
            fun bar(y: Float, m: Int, c: Color) { for (j in 0 until m) if (k0 == 0) drawLine(c, Offset(8 * u + j * one + 0.5f * u, y), Offset(8 * u + (j + 1) * one - 0.5f * u, y), 4 * u) else drawRect(c, Offset(8 * u + j * one, y - b / 2), Size(one - 1 * u, minOf(one - 1 * u, 5 * u))) }
            bar(y1, n, ink.copy(alpha = 0.85f)); if (got != null) { bar(y1 + 6.5f * u, (got * k).toInt(), Hue.fresh); if (k >= 1f) { val right = got == n; geo(set, if (right) "✓" else "$got", Offset(w - 7 * u - set.set(if (right) "✓" else "$got", display(16.sp, ink)).w / 2, y + words), display(16.sp, if (right) Hue.inside else Hue.edge)) } } }
        part(0, "crust", want.crust, has?.crust, RIND); part(1, "squares", want.squares, has?.squares, Color(0xFF8A5A12))
        if (on) drawRoundRect(Hue.edge, Offset(1 * u, 1 * u), Size(w - 2 * u, h - 6 * u), CornerRadius(12 * u), style = Stroke(3 * u)) } }

@Composable
internal fun Crumbs(stage: Stage) { var level by remember { mutableIntStateOf((1 + stage.level() * 4.4).toInt().coerceIn(1, Baker.LAST)) }; var round by remember { mutableIntStateOf(0) }; var written by remember { mutableStateOf<Order?>(null) }; var writing by remember { mutableStateOf(false) }; var mine by remember { mutableStateOf(listOf(Want(8, 9), Want(6, 12))) }
    val order = remember(level, round, written) { written ?: Baker.make(stage.rng, level) }
    if (writing) Writing(mine) { mine = it.wants.take(2); written = it; writing = false; round++ } else key(order) { Loaf(stage, order, written != null, onNext = { won -> written = null; if (won) level = (level + 1).coerceAtMost(Baker.LAST); round++ }, onWrite = { writing = true }, onEnough = { stage.done(Keep.game) }) } }

@Composable
private fun Loaf(stage: Stage, order: Order, own: Boolean, onNext: (Boolean) -> Unit, onWrite: () -> Unit, onEnough: () -> Unit) {
    val tin = order.tin; var cuts by remember { mutableStateOf(Cuts(tin, order.cuts)) }; var served by remember { mutableStateOf<List<Set<At>>?>(null) }; var servings by remember { mutableIntStateOf(0) }; var gaveUp by remember { mutableStateOf(false) }; var firstRight by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); LaunchedEffect(Unit) { stage.asked() }
    val ps = served; val share = remember(ps) { ps?.let { order.share(it) } }; val won = ps != null && !gaveUp && order.filled(ps); val run by rememberRun(ps, stage.still, 1100); val names = order.names
    fun serve() { val p = cuts.pieces; served = p; servings++; val ok = order.filled(p); if (servings == 1) { firstRight = ok; if (!own) stage.answered(order.asked, order.given(p), stage = 3) }; if (ok) sounds.good() else sounds.thud() }
    fun ends(n: Int, w: String) = "$n $w" + if (n == 1) "" else "s"
    /** What is on the first plate that is not right. Crust first: it is settled by where the cuts meet the rim. */
    fun plate(): Pair<String, String> { val p = ps!!; val s = share!!; val off = order.wants.indices.map { it to tin.want(p[s[it]]) }.filter { (i, h) -> h != order.wants[i] }; val (i, h) = off.firstOrNull { (i, h) -> h.crust != order.wants[i].crust } ?: off.first(); val w = order.wants[i]; val who = if (names[i] == "Kabir") "He" else "She"
        return if (h.crust != w.crust) "${names[i]} got '${ends(h.crust, "crust")}'. $who asked for ${w.crust}." to if (order.given(p) == Order.ONCE) "Each 'corner' square has two crusts on it." else "Where a cut 'meets the rim' sets the crust." else "${names[i]}'s crust is right. But there are '${ends(h.squares, "square")}', and $who asked for ${w.squares}.".replace("and He", "and he").replace("and She", "and she") to "A 'fold' away from the rim moves one square, and no crust." }
    val one = order.cuts == 1; val msg = if (ps != null && !won && !gaveUp) plate() else null
    val say = when { gaveUp -> "Here is one way. See where each cut 'meets the rim', and how it bends."; won -> if (order.rest) "${names[0]} has exactly what he asked for." else "Every plate is right: the 'crust' and the 'squares'."; msg != null -> msg.first
        cuts.now.isNotEmpty() -> "Go on along the lines, to the rim" + (if (cuts.done.isEmpty()) "." else " or to the other cut."); cuts.full -> if (cuts.bends().isEmpty()) "Serve it, or rub the cut out." else "Tap a 'bend' to fold it over. Serve when you are sure."; cuts.done.isNotEmpty() -> "Now the second cut. Start at the rim, or on the first cut."
        order.rest -> "One cut, rim to rim. ${names[0]} wants '${ends(order.wants[0].crust, "crust")}' and '${order.wants[0].squares} squares'."; order.wants.distinct().size == 1 && order.people > 1 -> "Fair shares: 'crust ${order.wants[0].crust}' and 'squares ${order.wants[0].squares}' for everybody."; one -> "One cut, two orders. Match every 'crust' and every 'square'."; else -> "Two cuts, three orders. Match every 'crust' and every 'square'." }
    Ground(say, LINEN, high = 80, under = if (msg != null && (servings > 1 || "corner" in msg.second)) msg.second else "", pad = { Reach {
        if (won || gaveUp) { Pick("Enough") { onEnough() }; if (order.level >= 3 && won) Pick("Write the orders") { onWrite() }; Go("Next loaf") { onNext(won && firstRight || won && servings < 4) } }
        else if (ps != null) { if (servings >= 3 && order.answer.isNotEmpty()) Pick("Show me one") { gaveUp = true; served = (0 until order.pieces).map { k -> order.answer.filterValues { it == k }.keys } }; if (own) { Pick("Enough") { onEnough() }; Pick("Change the orders") { onWrite() } }; Go("Cut again") { served = null } }
        else { Pick("Rub out", enabled = cuts.now.isNotEmpty() || cuts.done.isNotEmpty()) { cuts = cuts.rub(); sounds.pop() }; Go("Serve", cuts.full) { serve() } } } }) {
        val d = LocalDensity.current.density; val font = LocalDensity.current.fontScale; val high = 98f * font.coerceAtLeast(1f)
        Board(order, cuts, ps, share, run, high * d, stage.still) { c, soft -> cuts = c; if (soft) sounds.note(300.0 + 20 * c.now.size, 45, 0.13f) else { sounds.pop(); buzz() } }
        Row(Modifier.fillMaxWidth().height(high.dp).padding(horizontal = 10.dp), Arrangement.spacedBy(6.dp, androidx.compose.ui.Alignment.CenterHorizontally)) { for (i in order.wants.indices) Card(names[i], i, order.wants[i], ps?.let { tin.want(it[share!![i]]) }, run, false, if (order.people == 3) Modifier.weight(1f).height(high.dp) else Modifier.weight(1f, false).fillMaxWidth(if (order.people == 1) 0.4f else 1f).height(high.dp)) } } }

/** The loaf on its cloth. Cuts follow the finger from dot to dot; a bend turns over at a tap. */
@Composable
private fun BoxWithConstraintsScope.Board(order: Order, cuts: Cuts, served: List<Set<At>>?, share: List<Int>?, run: Float, top: Float, still: Boolean, onCut: (Cuts, soft: Boolean) -> Unit) { val tin = order.tin; val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(w, h, top) { V.fit(V.box(tin.wide, tin.high), Rect(30 * d, top + 24 * d, w - 30 * d, h - 22 * d), most = 56 * d) }; val bread = remember(v) { Bread(v, tin) }; val set = rememberGeo(); val path = remember { Path() }; val on = served == null; val bends = if (on && cuts.full) cuts.bends() else emptyMap(); val starts = if (on) cuts.starts() else emptyList(); val next = if (on) cuts.next() else emptyList()
    val awake = rememberAwake(); val time by rememberFrames(on, awake); val hold = remember { arrayOf<At?>(null) }
    fun near(p: Offset, from: Collection<At>, far: Float = 30f) = from.minByOrNull { (v.at(it) - p).getDistance() }?.takeIf { (v.at(it) - p).getDistance() < far * d }
    /** Follows the finger along the lines, as many steps as it has gone. */
    fun follow(p: Offset) { var c = cuts; var go = c.now.isNotEmpty(); val q = v.back(p); while (go) { val e = c.now.last(); val n = c.next().minByOrNull { it.p far q }; if (n != null && (n.p far q) < 0.62 && (n.p far q) < (e.p far q)) { c = c.step(n); go = c.now.isNotEmpty() } else if (n != null && (n.p far q) < (e.p far q) - 0.5) { c = c.step(n); go = c.now.isNotEmpty() } else go = false }; if (c !== cuts) onCut(c, c.now.isNotEmpty()) }
    val says = "A loaf, ${tin.wide} by ${tin.high} squares" + (if (tin.cells.size < tin.wide * tin.high) ", with a piece gone" else "") + "." + if (cuts.done.isNotEmpty()) " ${cuts.done.size} cut${if (cuts.done.size > 1) "s" else ""} made." else ""
    Canvas(Modifier.fillMaxSize().testTag("board").wakes(awake).semantics { contentDescription = says }.fingerFor(cuts.done.size to on, onDown = { p -> hold[0] = null; if (on) { if (cuts.full) hold[0] = near(p, bends.keys) else if (cuts.now.isEmpty()) near(p, starts)?.let { onCut(cuts.start(it), true) } }; on }, onMove = { p, _ -> if (on && cuts.now.isNotEmpty()) follow(p) },
        onUp = { p, tapped -> val b = hold[0]; hold[0] = null; if (b != null) { val far = bends[b]; if (far != null && (tapped || (p - v.at(far)).getDistance() < (p - v.at(b)).getDistance())) onCut(cuts.fold(b), false) } else if (on && tapped && cuts.now.isNotEmpty()) near(p, next)?.let { onCut(cuts.step(it), true) } })) { val u = d; cloth(u)
        if (served == null) { loaf(bread, v, u); for (c in cuts.done) { path.trace(c.map { v.at(it) }, false); drawPath(path, Color(0xFF6B3410), style = Stroke(5.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(path, Color(0xFFFFFBEF), style = Stroke(2 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
            for (p in starts) { drawCircle(Color.White, 5.4f * u, v.at(p)); drawCircle(Ella.purple, 5.4f * u, v.at(p), style = Stroke(2 * u)) }
            if (cuts.now.isNotEmpty()) { path.trace(cuts.now.map { v.at(it) }, false); drawPath(path, Ella.purple, style = Stroke(5 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)); val pulse = 0.5f + 0.4f * sin(time * 4f); for (q in next) if (cuts.now.size < 2 || q != cuts.now[cuts.now.size - 2]) { drawCircle(Color.White, 6 * u, v.at(q)); drawCircle(Ella.purple.copy(alpha = pulse), 6 * u, v.at(q), style = Stroke(2.4f * u)) }; drawCircle(Ella.purple, 8 * u, v.at(cuts.now.last())) }
            for ((b, far) in bends) { val c = v.at(b); val e = (v.at(far) - c).let { it / it.getDistance() }; grip(c, e, u * 0.85f, Hue.edge) } }
        else { val c = P(tin.wide / 2.0, tin.high / 2.0); val e = ease(run); for ((i, piece) in served.withIndex()) { val who = share!!.indexOf(i); val m = P(piece.sumOf { it.x + 0.5 } / piece.size, piece.sumOf { it.y + 0.5 } / piece.size); val way = v.at(m) - v.at(c); val far = way.getDistance().coerceAtLeast(1f); val by = way / far * (13 * u * e); translate(by.x, by.y) {
            path.rewind(); for (r in Loop.rings(piece)) { val q = Loop.corners(r).map { v.at(it) }; q.forEachIndexed { j, z -> if (j == 0) path.moveTo(z.x, z.y) else path.lineTo(z.x, z.y) }; path.close() }; path.fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd; translate(2 * u, 6 * u) { drawPath(path, Color.Black.copy(alpha = 0.18f)) }; drawPath(path, CRUMB); if (who >= 0) drawPath(path, TINT[who].copy(alpha = 0.62f)); clipPath(path) { drawPath(bread.lines, SCORE.copy(alpha = 0.8f), style = Stroke(1.3f * u)) }; drawPath(path, Color(0xFFB98A4A), style = Stroke(1.6f * u)); path.fillType = androidx.compose.ui.graphics.PathFillType.NonZero
            for (z in piece) for (k in 0..3) if (z.to(k) !in tin.cells) { val r = z.rod(k); drawLine(RIND, v.at(r.a), v.at(r.b), v.u * 0.19f, StrokeCap.Round) }
            // The name sits on a square of the piece, so it is never on somebody else's.
            if (who >= 0) { val s = piece.minBy { it.middle far m }; label(set, order.names[who], v.at(s.middle), u, NAMEINK[who], size = 14f) } } } } }
    if (on) { for (p in starts) QuietSpot("Dot ${p.x} ${p.y}", v.at(p), 40.dp) { onCut(cuts.start(p), true) }; for (p in next) QuietSpot("On to ${p.x} ${p.y}", v.at(p), 40.dp) { onCut(cuts.step(p), true) }; for (b in bends.keys) QuietSpot("Fold the bend at ${b.x} ${b.y}", v.at(b), 40.dp) { onCut(cuts.fold(b), false) } } }

/** Orders for a friend. Two are written; what is left of the loaf is the third. */
@Composable
private fun Writing(start: List<Want>, onReady: (Order) -> Unit) { val tin = Tin.loaf; val names = listOf("Kabir", "Nani", "Mina"); var two by remember { mutableStateOf(start) }; var at by remember { mutableIntStateOf(0) }; var note by remember { mutableStateOf("") }; val sounds = LocalSounds.current; val third = Baker.third(tin, two[0], two[1]); val all = two + (third ?: Want(0, 0))
    fun set(crust: Int, squares: Int) { val w = two[at]; val n = Want((w.crust + crust).coerceIn(0, tin.crust), (w.squares + squares).coerceIn(1, tin.squares)); if (Baker.third(tin, if (at == 0) n else two[0], if (at == 1) n else two[1]) == null) note = "That takes more than the loaf has: '${tin.crust} crusts' and '${tin.squares} squares'." else { two = two.mapIndexed { i, x -> if (i == at) n else x }; note = "" } }
    Ground(note.ifEmpty { "Write orders for a friend, and fill them first. Mina gets what is 'left'." }, LINEN, pad = { Reach { Pick("− crust") { set(-1, 0) }; Pick("+ crust") { set(1, 0) } }; Reach { Pick("− square") { set(0, -1) }; Pick("+ square") { set(0, 1) } }; Go("Bake it") { val bad = Baker.impossible(tin, all); if (bad == null) onReady(Order(tin, all, names, 3, emptyMap())) else { sounds.thud(); note = "${names[bad]}: 'crust ${all[bad].crust}' needs at least ${tin.leastFor(all[bad].crust)} squares. No cut gives ${all[bad].squares}." } } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp), Arrangement.spacedBy(14.dp, androidx.compose.ui.Alignment.CenterVertically), androidx.compose.ui.Alignment.CenterHorizontally) { val high = 98 * LocalDensity.current.fontScale.coerceAtLeast(1f)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (i in 0..2) if (i < 2) Press({ at = i; note = "" }, Modifier.weight(1f).height((high + 8).dp).semantics { contentDescription = "Change ${names[i]}'s order" }, color = Color.Transparent, shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp), border = null) { Card(names[i], i, all[i], null, 1f, i == at, Modifier.fillMaxSize()) } else Box(Modifier.weight(1f).height((high + 8).dp)) { Card(names[i], i, all[i], null, 1f, false, Modifier.fillMaxSize()) } }
            BoxWithConstraints(Modifier.weight(1f, false).fillMaxWidth()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(w, h) { V.fit(V.box(6, 5), Rect(20 * d, 20 * d, w - 20 * d, h - 20 * d), most = 40 * d) }; val b = remember(v) { Bread(v, tin) }; Canvas(Modifier.fillMaxSize().semantics { contentDescription = "The loaf: ${tin.crust} crusts and ${tin.squares} squares in all." }) { loaf(b, v, d) } } } } }
