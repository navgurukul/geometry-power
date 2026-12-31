package org.navgurukul.geometry.g36

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.geo.ticks
import org.navgurukul.geometry.kit.quoted
import org.navgurukul.geometry.kit.sans

// The rooms of this topic. All keep one habit: a claim is printed on paper, and a verdict is a rubber stamp that comes down on it.

internal class Ground(val top: Color, val low: Color, val ink: Color, val glow: Color, val go: Color, val goInk: Color, val card: Color, val cardInk: Color, val on: Color, val edge: Color) { val brush = Brush.verticalGradient(listOf(top, low)) }
internal object Rooms {
    /** A desk covered in claret leather, for rubbings. */
    val desk = Ground(Color(0xFF6B1F2A), Color(0xFF3E0F1A), Color(0xFFFFF1DC), Color(0xFFFFC94A), Color(0xFFF2B632), Color(0xFF3A1114), Color(0xFFFFF6E3), Color(0xFF3A1A1C), Color(0xFFFFDC86), Color(0xFFB98A62))
    /** A mint wall with an enamel sign. */
    val wall = Ground(Color(0xFFCDEBD9), Color(0xFF9FD4BB), Color(0xFF123A2F), Color(0xFFB3231F), Color(0xFFC8302A), Color.White, Color(0xFFFFFDF5), Color(0xFF123A2F), Color(0xFFFFE08A), Color(0xFF5E9C85))
    /** The blue bunk of a sleeper coach. */
    val coach = Ground(Color(0xFF9CCBE6), Color(0xFF5E9CC4), Color(0xFF0D2B44), Color(0xFF8A1547), Color(0xFF0D3B66), Color.White, Color(0xFFFFFBEF), Color(0xFF14304A), Color(0xFFFFD98A), Color(0xFF3F7BA3))
    /** A white marble table in a tea shop. */
    val marble = Ground(Color(0xFFF1EDEA), Color(0xFFDCD5D2), Color(0xFF2B2430), Color(0xFF6A2BA0), Color(0xFF5B2A86), Color.White, Color.White, Color(0xFF2B2430), Color(0xFFFFE2A8), Color(0xFFA79CA8))
    /** Inside a dark hall with one round window. */
    val hall = Ground(Color(0xFF23202B), Color(0xFF0E0C13), Color(0xFFF3EEFF), Color(0xFFFFCF5C), Color(0xFFFFCF5C), Color(0xFF241A05), Color(0xFF383245), Color(0xFFF3EEFF), Color(0xFF6A5A2A), Color(0xFF7D748F))
    /** Green baize in a reading room. */
    val baize = Ground(Color(0xFF3F6B4F), Color(0xFF274A37), Color(0xFFFBF6E4), Color(0xFFFFD773), Color(0xFFFBF0CF), Color(0xFF23402F), Color(0xFFFBF6E4), Color(0xFF23352B), Color(0xFFFFE29A), Color(0xFF7FA58B))
    /** A rooftop just after the sun has gone. */
    val roof = Ground(Color(0xFF3A1B4A), Color(0xFFB0476A), Color(0xFFFFF0E2), Color(0xFFFFD071), Color(0xFFFFD071), Color(0xFF3B1430), Color(0xFF54285C), Color(0xFFFFF0E2), Color(0xFF8A4470), Color(0xFF9C6A97))
    /** Plain paper with claret ink. */
    val paper = Ground(Color(0xFFFBF3E3), Color(0xFFF1E2C8), Color(0xFF3A1A1C), Color(0xFFA01B34), Color(0xFF8E1B30), Color.White, Color(0xFFFFFDF7), Color(0xFF3A1A1C), Color(0xFFFFDC8C), Color(0xFFC7A987))
}
internal val LocalGround = compositionLocalOf { Rooms.desk }
internal val GOLD = Color(0xFFE0A21A); internal val WAX = Color(0xFF2B2326); internal val WIDE_INK = Color(0xFFD0432F); internal val TICK = Color(0xFF1F6FB2); internal val CREAM = Color(0xFFFFF6E3)

/** Words on top, the scene in the middle, and what the thumb needs below. [high] keeps room for the fullest set of buttons, so the scene stays where it is while they change. */
@Composable
internal fun Place(g: Ground, say: String, under: String = "", high: Int = 120, back: DrawScope.() -> Unit = {}, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) { val font = LocalDensity.current.fontScale
    CompositionLocalProvider(LocalGround provides g) { Box(Modifier.fillMaxSize().background(g.brush)) { Canvas(Modifier.fillMaxSize()) { back() }
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 9.dp, bottom = 3.dp).heightIn(min = (76 * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                Say(say, style = sans(18.sp, g.ink, FontWeight.SemiBold), glow = g.glow); if (under.isNotEmpty()) Say(under, style = sans(16.sp, g.ink.copy(alpha = 0.88f)), glow = g.glow) }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), content = scene)
            Column(Modifier.fillMaxWidth().heightIn(min = high.dp).padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } } } }

private val BLOCK = RoundedCornerShape(9.dp)
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Reach(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), itemVerticalAlignment = Alignment.CenterVertically) { content() }
/** The one main thing to do: a printing block. While it waits it is an outline, and the words above say what for. */
@Composable internal fun Go(text: String, enabled: Boolean = true, onClick: () -> Unit) { val g = LocalGround.current; val line = if (enabled) g.goInk.copy(alpha = 0.35f) else Color.Transparent
    Press(onClick, Modifier.heightIn(min = 52.dp), color = if (enabled) g.go else if (g === Rooms.roof) Color(0xFF4F2A58) else g.ink.copy(alpha = 0.08f), shape = BLOCK, border = if (enabled) g.go else g.ink.copy(alpha = 0.38f), borderWidth = 1.5.dp, enabled = enabled) {
        T(text, display(20.sp, if (enabled) g.goInk else g.ink.copy(alpha = 0.74f)), Modifier.padding(4.dp).border(1.dp, line, RoundedCornerShape(6.dp)).padding(horizontal = 22.dp, vertical = 7.dp)) } }
/** A quieter choice. */
@Composable internal fun Pick(text: String, on: Boolean = false, enabled: Boolean = true, says: String? = null, modifier: Modifier = Modifier, onClick: () -> Unit) { val g = LocalGround.current
    Press(onClick, modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).let { m -> if (says == null) m else m.semantics { contentDescription = says } }, color = if (on) g.on else if (enabled) g.card else g.card.copy(alpha = 0.35f), shape = BLOCK, border = if (on) g.glow else g.edge, borderWidth = if (on) 2.5.dp else 1.dp, enabled = enabled) {
        Geo(remember(text, g) { quoted(text, g.cardInk) }, Modifier.padding(horizontal = 12.dp, vertical = 10.dp), sans(17.sp, if (enabled) g.cardInk else g.ink, FontWeight.SemiBold, TextAlign.Center)) } }
/** Four ways to nudge something, for those who would rather tap than drag. */
@Composable internal fun Nudge(what: String, onStep: (P) -> Unit) { for ((s, n, p) in WAYS) Pick(s, says = "$what $n") { onStep(p) } }
private val WAYS = listOf(Triple("←", "left", P(-1, 0)), Triple("↑", "up", P(0, 1)), Triple("↓", "down", P(0, -1)), Triple("→", "right", P(1, 0)))

/** Always is a full disc, sometimes half of one, never an empty ring. */
internal fun DrawScope.seal(v: Verdict, c: Offset, r: Float, color: Color) { if (v == Verdict.ALWAYS) drawCircle(color, r, c); if (v == Verdict.SOMETIMES) drawArc(color, 90f, 180f, true, c - Offset(r, r), Size(r * 2, r * 2)); drawCircle(color, r, c, style = Stroke(r * 0.26f)) }
internal val STAMP_INK = mapOf(Verdict.ALWAYS to Color(0xFF8A5A00), Verdict.SOMETIMES to Color(0xFF7A2E8E), Verdict.NEVER to Color(0xFFB3202C))
/** The three stamps. [on] is the one last used. */
@Composable internal fun Stamps(on: Verdict? = null, enabled: Boolean = true, whose: String = "", /** Whether these may lie upside down, on a table that turns: then only their names are spoken. */ turning: Boolean = false, onStamp: (Verdict) -> Unit) { val g = LocalGround.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (v in Verdict.entries) { val ink = if (g.card.red > 0.6f) STAMP_INK.getValue(v) else g.cardInk
        val name = if (whose.isEmpty()) v.say else "$whose ${v.say}"
        Box(if (turning) Modifier.weight(1f).clearAndSetSemantics { contentDescription = name; role = Role.Button; if (enabled) onClick { onStamp(v); true } } else Modifier.weight(1f)) { Press({ onStamp(v) }, Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics { contentDescription = name }, color = if (on == v) g.on else if (enabled) g.card else g.card.copy(alpha = 0.55f), shape = BLOCK, border = if (on == v) g.glow else g.edge, borderWidth = if (on == v) 2.5.dp else 1.dp, enabled = enabled) {
            Column(Modifier.padding(4.dp).border(1.dp, ink.copy(alpha = 0.3f), RoundedCornerShape(6.dp)).fillMaxWidth().padding(vertical = 5.dp), Arrangement.spacedBy(1.dp), Alignment.CenterHorizontally) { Canvas(Modifier.size(15.dp)) { seal(v, center, 6.dp.toPx(), ink) }; T(v.say, sans((16f * minOf(1f, 1.12f / LocalDensity.current.fontScale)).sp, ink, FontWeight.Bold, TextAlign.Center)) } } } } } }
/** The mark a stamp leaves: it comes down, a little crooked. */
@Composable internal fun Imprint(v: Verdict, modifier: Modifier = Modifier) { val k by rememberRun(v, LocalStill.current, 260); val ink = STAMP_INK.getValue(v)
    Row(modifier.graphicsLayer { val s = 1f + (1 - k) * 1.1f; scaleX = s; scaleY = s; rotationZ = -4f; alpha = (0.25f + k).coerceAtMost(1f) }.background(CREAM.copy(alpha = 0.86f), RoundedCornerShape(6.dp)).border(2.dp, ink, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp).semantics(mergeDescendants = true) { contentDescription = "Stamped ${v.say}" },
        Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Canvas(Modifier.size(12.dp)) { seal(v, center, 5.dp.toPx(), ink) }; T(v.say.uppercase(), sans((14f * minOf(1f, 1.05f / LocalDensity.current.fontScale)).sp, ink, FontWeight.Bold)) } }

/** Runs from 0 to 1 whenever [key] changes to something; stays at 0 while it is null. With less movement it is there at once. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int): State<Float> { val a = remember(key) { Animatable(if (key != null && still) 1f else 0f) }
    LaunchedEffect(key, still) { if (key != null && !still) a.animateTo(1f, tween(ms, easing = LinearEasing)) }; return a.asState() }
internal fun part(t: Float, from: Float, to: Float) = ((t - from) / (to - from)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
internal fun mix(a: P, b: P, t: Double) = a + (b - a) * t

// ---- The claim, printed

/** "Every triangle has a wide corner" becomes "Some triangles have a wide corner". */
internal fun someOf(p: Prop) = p.every.replace("Every triangle has", "Some triangles have").replace("Every triangle is", "Some triangles are").replace("No triangle has a", "Some triangles have no").replace("No triangle is", "Some triangles are not")

/**
 * A claim on a strip of paper. With an 'if' it is two tiles that can trade places ([swap] 0 to 1). Without one, its first word is a tile that can crack ([crack] 0 to 1).
 * [ifOn], [thenOn]: tints a tile while its half holds (null: not said yet). [stamp] lies over the paper's corner.
 */
@Composable internal fun ClaimPaper(claim: Claim, modifier: Modifier = Modifier, swap: Float = 0f, crack: Float = 0f, ifOn: Boolean? = null, thenOn: Boolean? = null, stamp: Verdict? = null, /** Said of one triangle, as a verdict needs it: "A triangle has …". */ plain: Boolean = stamp != null, onIf: (() -> Unit)? = null) = Box(modifier) {
    if (claim.p == null) Row(Modifier.fillMaxWidth().background(CREAM, RoundedCornerShape(7.dp)).border(1.dp, Color(0x443A1A1C), RoundedCornerShape(7.dp)).heightIn(min = 54.dp).padding(horizontal = 9.dp, vertical = 5.dp).semantics(mergeDescendants = true) { contentDescription = if (plain) claim.plain() else if (crack > 0.5f) "The claim is broken. Now it says: ${someOf(claim.q)}" else claim.say() }, Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
        val told = if (plain) claim.plain() else claim.say(); val first = told.substringBefore(' '); val rest = told.substringAfter(' '); val some = someOf(claim.q)
        CrackTile(first, some.substringBefore(' '), if (plain) 0f else crack); T(if (crack > 0.5f && !plain) some.substringAfter(' ') else rest, sans(17.sp, WAX, FontWeight.SemiBold)) }
    else BoxWithConstraints(Modifier.fillMaxWidth()) { val far = with(LocalDensity.current) { (maxWidth / 2 + 4.dp).toPx() }; Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(8.dp)) {
        // Turned round: each half moves across, and the words 'if' and 'then' stay where they are.
        val r = claim.reverse
        Half("if", claim.iff, r.then, swap, far * swap, -1f, ifOn, onIf, Modifier.weight(1f).fillMaxHeight()); Half("then", claim.then, r.iff, swap, -far * swap, 1f, thenOn, null, Modifier.weight(1f).fillMaxHeight()) } }
    // On two tiles it lands beside the small word 'then', where nothing is printed.
    if (stamp != null) Imprint(stamp, if (claim.p == null) Modifier.align(Alignment.BottomEnd).offset(x = (-4).dp, y = 15.dp) else Modifier.align(Alignment.TopEnd).offset(x = 5.dp, y = (-5).dp)) }
@Composable private fun Half(role: String, words: String, turned: String, t: Float, dx: Float, up: Float, on: Boolean?, tap: (() -> Unit)?, modifier: Modifier) { val other = if (role == "if") "then" else "if"
    val body: @Composable () -> Unit = { Column(Modifier.fillMaxWidth().padding(start = 9.dp, end = 6.dp, top = 3.dp, bottom = 5.dp)) { Box(Modifier.heightIn(min = with(LocalDensity.current) { 18.sp.toDp() + 7.dp }), Alignment.CenterStart) { T(if (t > 0.5f) other else role, sans(15.sp, if ((role == "if") == (t <= 0.5f)) Color(0xFF9A5B00) else Color(0xFF1F5E9A), FontWeight.Bold)) }; T(if (t > 0.5f) turned else words, sans(16.sp, WAX, FontWeight.SemiBold)) } }
    val m = modifier.graphicsLayer { translationX = dx; translationY = up * 26.dp.toPx() * kotlin.math.sin(Math.PI.toFloat() * t); rotationZ = up * 5f * kotlin.math.sin(Math.PI.toFloat() * t) }.heightIn(min = 54.dp)
    val color = if (on == true) Color(0xFFFFE39A) else CREAM; val edge = if (on == true) Color(0xFFD08A00) else Color(0x553A1A1C)
    if (tap != null) Press(tap, m.semantics { contentDescription = "Lay the 'if' on the sheet" }, color = color, shape = RoundedCornerShape(7.dp), border = Color(0xFFD08A00), borderWidth = 2.5.dp) { body() } else Box(m.background(color, RoundedCornerShape(7.dp)).border(1.5.dp, edge, RoundedCornerShape(7.dp)).semantics(mergeDescendants = true) {}, Alignment.TopStart) { body() } }

/** A word on a tile. As [k] grows a crack runs down it, the halves fall apart, and the word that is true comes up from under them. */
@Composable private fun CrackTile(word: String, under: String, k: Float) = Box(contentAlignment = Alignment.Center) {
    if (k > 0f) Tile(under, Color(0xFFEBD9FF), Modifier.graphicsLayer { alpha = part(k, 0.4f, 0.9f) })
    if (k <= 0f) Tile(word, Color(0xFFFFE39A), Modifier) else if (k < 1f) for (side in listOf(-1f, 1f)) Tile(word, Color(0xFFFFE39A), Modifier.graphicsLayer { val d = part(k, 0.25f, 1f); translationX = side * d * 16.dp.toPx(); translationY = d * d * 30.dp.toPx(); rotationZ = side * d * 24f; alpha = 1f - part(k, 0.6f, 1f) }.drawWithContent {
        zig.rewind(); val x = size.width; val h = size.height; if (side < 0) zig.moveTo(-9f, -9f) else zig.moveTo(x + 9f, -9f); for (i in 0..6) zig.lineTo(x * (0.5f + (if (i % 2 == 0) 0.07f else -0.07f)), h * i / 6f + (if (i == 0) -9f else if (i == 6) 9f else 0f)); if (side < 0) zig.lineTo(-9f, h + 9f) else zig.lineTo(x + 9f, h + 9f); zig.close()
            clipPath(zig) { this@drawWithContent.drawContent() }; drawPath(zig, WAX, style = Stroke(1.6.dp.toPx())) }) }
private val zig = Path()
@Composable private fun Tile(word: String, color: Color, modifier: Modifier) = Box(modifier.background(color, RoundedCornerShape(6.dp)).border(1.5.dp, Color(0x993A1A1C), RoundedCornerShape(6.dp)).padding(horizontal = 9.dp, vertical = 6.dp)) { T(word, display(19.sp, WAX)) }

/** The small line that says what 'lanky' means, wherever the word is used. */
internal const val LANKY_IS = "'Lanky': one side is more than twice another."

// ---- Figures

/** A figure turned for this learner's eye. */
internal class Posed(val ps: List<P>, val look: Look)
internal fun posed(stage: Stage, ps: List<P>): Posed { val q = stage.pose().pose(ps, stage.rng); return Posed(q, Look.of(q)) }

/** A triangle with the marks that tell its sort: strokes on equal sides, a square in a square corner, an arc in a wide one. */
internal fun DrawScope.sorted(plot: Plot, ps: List<P>, ink: Color = WAX, fill: Color? = Color(0x33E0A21A), width: Dp = 3.dp, marks: Boolean = true, tick: Color = TICK) { val s = if (marks && ps.size == 3) sortOf(ps, 1e-6) else null
    if (s != null) for (i in 0..2) { val a = ps[(i + 2) % 3]; val b = ps[(i + 1) % 3]; val w = angle(a, ps[i], b); if (s.widest == Widest.SQUARE && kotlin.math.abs(w - 90) < 0.05) corner(plot, a, ps[i], b, ink) else if (w > 90.05) corner(plot, a, ps[i], b, WIDE_INK) }
    shape(plot, ps, ink, fill, width)
    if (s != null && s.sides != Sides.DIFF) { val l = List(3) { ps[it] far ps[(it + 1) % 3] }; for (i in 0..2) if ((0..2).any { it != i && kotlin.math.abs(l[it] - l[i]) < 1e-3 * l[i] }) ticks(plot, ps[i], ps[(i + 1) % 3], 1, tick) } }
/** Words for what [sorted] draws, for those who listen. */
internal fun told(ps: List<P>) = if (ps.size == 3) "A triangle: ${sortOf(ps, 1e-6).words}" else "A shape with ${ps.size} corners"
/** A figure on its own small canvas. */
@Composable internal fun Figure36(ps: List<P>, modifier: Modifier, ink: Color = WAX, fill: Color? = Color(0x33E0A21A), pad: Dp = 9.dp, marks: Boolean = true, says: String = told(ps), tick: Color = TICK) = Canvas(modifier.semantics { contentDescription = says }) { sorted(Plot.fit(ps, size, pad.toPx()), ps, ink, fill, 2.5.dp, marks, tick) }

/** Dark cross-hatching: what the wax does where a claim is broken, and the sign for "breaks" everywhere here. */
internal fun DrawScope.hatched(r: Rect, color: Color = WAX, gap: Dp = 5.dp) { val g = gap.toPx(); val h = r.height; var x = r.left - h; while (x < r.right) { val x0 = maxOf(x, r.left); val x1 = minOf(x + h, r.right); if (x1 > x0) { drawLine(color, Offset(x0, r.bottom - (x0 - x)), Offset(x1, r.bottom - (x1 - x)), 1.2.dp.toPx()); drawLine(color, Offset(x0, r.top + (x0 - x)), Offset(x1, r.top + (x1 - x)), 1.2.dp.toPx()) }; x += g } }

/** A bulb on its cap. [lit] from 0 to 1. */
internal fun DrawScope.bulb(at: Offset, lit: Float, big: Float = 1f) { val u = density * big
    if (lit > 0f) { drawCircle(Color(0xFFFFE27A).copy(alpha = 0.22f * lit), 27 * u, at); drawCircle(Color(0xFFFFE27A).copy(alpha = 0.30f * lit), 20 * u, at) }
    drawRoundRect(Color(0xFF6B6F76), at + Offset(-5 * u, 9 * u), Size(10 * u, 9 * u), CornerRadius(2 * u)); for (i in 0..1) drawLine(Color(0xFF3E4147), at + Offset(-5 * u, (12 + 3 * i) * u), at + Offset(5 * u, (11 + 3 * i) * u), 1.2f * u)
    drawCircle(androidx.compose.ui.graphics.lerp(Color(0xFFB9C2C6), Color(0xFFFFD54A), lit), 11.5f * u, at); drawCircle(Color(0xFF3B3F45), 11.5f * u, at, style = Stroke(1.6f * u))
    wire.rewind(); wire.moveTo(at.x - 4 * u, at.y + 8 * u); wire.lineTo(at.x - 4 * u, at.y - 1 * u); wire.lineTo(at.x - 1.4f * u, at.y + 2.5f * u); wire.lineTo(at.x + 1.4f * u, at.y - 1 * u); wire.lineTo(at.x + 4 * u, at.y + 2.5f * u); wire.lineTo(at.x + 4 * u, at.y + 8 * u); drawPath(wire, if (lit > 0.5f) Color(0xFFFFFFFF) else Color(0xFF6B6F76), style = Stroke(1.6f * u, join = StrokeJoin.Round))
    if (lit > 0.5f) for (i in 0..6) { val a = Math.PI * (1.05 + i * 0.15 * 1.0); val d = Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()); drawLine(Color(0xFFE09A00), at + d * (15 * u), at + d * (20 * u), 2 * u, StrokeCap.Round) } }
private val wire = Path()

// ---- The loud parrot

private val BODY = Path().apply { moveTo(26f, 14f); cubicTo(40f, 12f, 46f, 26f, 42f, 40f); cubicTo(40f, 50f, 33f, 56f, 27f, 60f); cubicTo(18f, 54f, 14f, 44f, 15f, 32f); cubicTo(15f, 22f, 18f, 15f, 26f, 14f); close() }
private val WING = Path().apply { moveTo(32f, 26f); cubicTo(44f, 28f, 45f, 44f, 34f, 56f); cubicTo(30f, 48f, 27f, 38f, 32f, 26f); close() }
private val TAIL = Path().apply { moveTo(26f, 56f); lineTo(34f, 54f); lineTo(38f, 76f); lineTo(30f, 74f); close() }
private val BEAK = Path().apply { moveTo(17f, 18f); cubicTo(8f, 16f, 5f, 22f, 7f, 28f); cubicTo(11f, 25f, 14f, 25f, 17f, 26f); close() }
private val JAW = Path().apply { moveTo(17f, 26f); cubicTo(13f, 26f, 10f, 28f, 10f, 31f); cubicTo(14f, 32f, 17f, 30f, 18f, 28f); close() }
/** [open]: how wide the beak is; [puffed]: feathers up, after a claim of his has cracked. Drawn in a box 52 by 78. */
internal fun DrawScope.parrot(at: Offset, open: Float = 0f, puffed: Float = 0f, big: Float = 1f) { val u = density * big; withTransform({ translate(at.x, at.y); scale(u, u, Offset.Zero) }) {
    drawLine(Color(0xFF8A5A2B), Offset(4f, 61f), Offset(50f, 61f), 4f, StrokeCap.Round); drawPath(TAIL, Color(0xFF1C6E8C))
    if (puffed > 0f) for (i in 0..7) { val a = -2.6 + i * 0.62; val o = Offset((28 + 14 * kotlin.math.cos(a)).toFloat(), (34 + 20 * kotlin.math.sin(a)).toFloat()); drawLine(Color(0xFF2F9E44), o, o + Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()) * (9f * puffed), 3f, StrokeCap.Round) }
    drawPath(BODY, Color(0xFF38B24D)); drawPath(WING, Color(0xFF1E8A3C)); for (i in 0..2) drawLine(Color(0xFF146B2C), Offset(33f + i * 2.4f, 36f + i * 3f), Offset(35f + i, 50f - i), 1.2f, StrokeCap.Round)
    drawCircle(Color(0xFFFFE066), 7f, Offset(23f, 21f)); drawCircle(Color.White, 4.2f, Offset(22.5f, 20.5f)); drawCircle(Color(0xFF20161A), 2.3f, Offset(21.8f, 20.5f + 0.6f * puffed))
    rotate(6f * open, Offset(17f, 22f)) { drawPath(BEAK, Color(0xFFE8482F)) }; rotate(-26f * open, Offset(18f, 28f)) { drawPath(JAW, Color(0xFFB53220)) }
    for (x in listOf(24f, 30f)) drawLine(Color(0xFF6B4A2B), Offset(x, 57f), Offset(x, 62f), 3f, StrokeCap.Round) } }

internal fun spanOf(ps: List<P>, by: Double) = Span.of(ps).wider(by)
