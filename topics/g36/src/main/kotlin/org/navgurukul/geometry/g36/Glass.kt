package org.navgurukul.geometry.g36

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.sans

// Way in 5. A round window in a dark hall. Every two dots on its rim are joined by a strip of lead, and the panes light one by one: 1, 2, 4, 8, 16 … 31.

private val JEWELS = listOf(Color(0xFFE2434B), Color(0xFF2E7FD6), Color(0xFFF2B632), Color(0xFF2FA866), Color(0xFF9A4FD0), Color(0xFFF07F2E), Color(0xFF28B4C4), Color(0xFFE66BA6))

/** The window as it stands with dots at [angles]; panes lit up to [lit]. A tap on the rim gives its direction in degrees. */
@Composable private fun Window(angles: List<Double>, lit: Float, enabled: Boolean, newest: Boolean, modifier: Modifier, onRim: (Double) -> Unit) = BoxWithConstraints(modifier) { val d = LocalDensity.current; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val r = minOf(w, h) / 2 - with(d) { 24.dp.toPx() }; val c = Offset(w / 2, h / 2); fun at(p: P) = c + Offset((p.x * r).toFloat(), (-p.y * r).toFloat())
    val panes = remember(angles, w, h) { Glass.pieces(angles).sortedByDescending(::area).map { ps -> Triple(Path().apply { ps.forEachIndexed { i, p -> val o = at(p); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }, at(centroid(ps)), area(ps)) } }; val tints = remember(panes) { val out = IntArray(panes.size); for (i in panes.indices) { val near = (0 until i).sortedBy { (panes[it].second - panes[i].second).getDistance() }.take(4).map { out[it] }; out[i] = JEWELS.indices.map { (it + i * 3) % JEWELS.size }.firstOrNull { it !in near } ?: (i % JEWELS.size) }; out }
    val shine = remember(w, h) { Brush.radialGradient(listOf(Color(0x66FFFFFF), Color(0x00FFFFFF)), c - Offset(r * 0.3f, r * 0.35f), r * 1.1f) }; val halo = remember(w, h) { Brush.radialGradient(listOf(Color(0x55FFD98A), Color(0x00FFD98A)), c, r * 1.5f) }
    Canvas(Modifier.fillMaxSize().testTag("window").semantics { contentDescription = "A round window with ${angles.size} dots and ${panes.size} panes" }.finger({ enabled }, onUp = { o, tapped -> val v = o - c; if (tapped && v.getDistance() > r * 0.5f) onRim(P(v.x, -v.y).dir) })) {
        drawCircle(halo, r * 1.5f, c); drawCircle(Color(0xFF4A4454), r + 15.dp.toPx(), c); drawCircle(Color(0xFF5E576B), r + 15.dp.toPx(), c, style = Stroke(2.dp.toPx())); for (i in 0 until 24) { val a = P.polar(1.0, i * 15.0 + 7); drawLine(Color(0xFF2B2734), c + Offset((a.x * (r + 7.dp.toPx())).toFloat(), (-a.y * (r + 7.dp.toPx())).toFloat()), c + Offset((a.x * (r + 15.dp.toPx())).toFloat(), (-a.y * (r + 15.dp.toPx())).toFloat()), 1.5.dp.toPx()) }
        drawCircle(Color(0xFF1B1822), r, c)
        for ((i, p) in panes.withIndex()) { val k = (lit - i).coerceIn(0f, 1f); drawPath(p.first, if (k > 0f) JEWELS[tints[i]].copy(alpha = 0.18f + 0.76f * k) else Color(0xFF2B2734)); if (k > 0f && k < 1f) drawPath(p.first, Color.White.copy(alpha = 0.7f * (1 - k))) }
        drawCircle(shine, r, c); val lead = Color(0xFF0C0A10); val m = angles.size
        for (i in 0 until m) for (j in i + 1 until m) { val fresh = newest && j == m - 1; drawLine(lead, at(P.polar(1.0, angles[i])), at(P.polar(1.0, angles[j])), 4.dp.toPx(), StrokeCap.Round); if (fresh) drawLine(Color(0xFFFFE9B0), at(P.polar(1.0, angles[i])), at(P.polar(1.0, angles[j])), 1.4.dp.toPx(), StrokeCap.Round) }
        drawCircle(lead, r, c, style = Stroke(6.dp.toPx()))
        for ((i, t) in angles.withIndex()) { val o = at(P.polar(1.0, t)); drawCircle(lead, 11.dp.toPx(), o); drawCircle(if (i == m - 1) Color(0xFFFFCF5C) else Color(0xFFD9D2E6), 8.dp.toPx(), o) } }
    if (enabled) for (i in 0 until 24) QuietSpot("Rim ${i * 15}°", at(P.polar(1.0, i * 15.0)), 40.dp) { onRim(i * 15.0) } }

/** Dots and what came of them, side by side, filled in as they happen. */
@Composable private fun Tally(top: String, low: String, cells: List<Pair<String, String>>, mark: Int = -1) { val g = LocalGround.current; Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Column(Modifier.width(56.dp)) { T(top, sans(14.sp, g.ink.copy(alpha = 0.85f), FontWeight.SemiBold)); T(low, sans(14.sp, g.glow, FontWeight.Bold)) }
    for ((i, c) in cells.withIndex()) Column(Modifier.width(38.dp).background(if (i == mark) Color(0xFFB3202C) else g.card, RoundedCornerShape(7.dp)).border(1.dp, g.edge, RoundedCornerShape(7.dp)).padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) { T(c.first, sans(14.sp, g.ink.copy(alpha = 0.85f), FontWeight.SemiBold, TextAlign.Center)); T(c.second, display(17.sp, if (i == mark) Color.White else g.glow)) } } }

@Composable internal fun WorkedFive(stage: Stage) { val deep = stage.depth >= 3; var dots by remember { mutableStateOf(if (deep) listOf(12.0, 84.0, 150.0, 217.0, 290.0).fold(listOf<Double>()) { a, t -> a + Glass.place(t + stage.rng.nextInt(12), a) } else emptyList()) }
    var step by remember { mutableIntStateOf(if (deep) 1 else 0) } // set five, bet, sixth, counted, how many, (reason: count threads, seventh), done
    var typed by remember { mutableStateOf("") }; var bet by remember { mutableIntStateOf(0) }; var many by remember { mutableStateOf<String?>(null) }; val sound = LocalSounds.current; var threads by remember { mutableStateOf("") }; var missed by remember { mutableStateOf(false) }
    val count = remember(dots) { Glass.pieces(dots).size }; val counts = remember { HashMap<Int, Int>() }.also { it[dots.size] = count; if (deep && it.size < 3) for (n in 1..5) it[n] = Glass.pieces(dots.take(n)).size }
    val run by rememberRun(if (dots.isEmpty()) null else dots, stage.still, 300 + count * 95); val lit = run * (count + 0.5f); val whole = run >= 1f; LaunchedEffect(lit.toInt()) { if (dots.isNotEmpty() && lit.toInt() in 1..count) sound.note(260.0 + 14 * lit.toInt(), 120, 0.14f) }
    LaunchedEffect(whole, dots.size) { if (whole && step == 0 && dots.size == 5) step = 1; if (whole && step == 2 && dots.size == 6) { step = 3; sound.thud() } }
    fun rim(t: Double) { if (whole || dots.isEmpty()) dots = dots + Glass.place(t, dots) }
    if (step == 7) { Question(stage, remember { if (deep) Make.judge(listOf(Claim(Prop.THREE, Prop.NO_WIDE), Claim(null, Prop.NOT_LANKY)).random(stage.rng)) else Make.now(stage.rng, stage.world, 5) }) { stage.done(Keepsake("However often it works, the next one may break it. Only a reason makes it certain.", "", "Dots on a rim: 1, 2, 4, 8, 16, then 31.")) }; return }
    val old = remember { stage.scene().who }
    val say = when (step) { 0 -> when { dots.isEmpty() -> "Tap the rim of the window to set a dot."; dots.size == 1 -> "One dot, one pane. Set another: dots are 'joined'."; !whole -> "The new dot is joined to 'every' old one: count the panes."; else -> "${dots.size} dots, $count panes. Set another." }
        1 -> if (deep) "“Each new dot 'doubles' the panes,” says $old." else "1, 2, 4, 8, 16: it 'doubled' every time."; 2 -> if (dots.size == 5) "Your bet: $bet. Set the sixth dot, and count." else "Your bet: $bet. Panes so far: '${lit.toInt().coerceAtMost(count)}'"
        3 -> if (bet == count) "$count, just as you bet. The doubling 'broke' at six." else "$count, not $bet. ${if (bet == 32) "The last pane 'never came'." else "And not 32: the doubling 'broke'."}"; 4 -> if (many == null || many != "No number") "How many times must a pattern work before it is 'certain'?" else "Right: trying again and again never makes it certain. A 'reason' can."
        5 -> if (missed) "It is joined to every dot that is there already: count 'those'." else "Now count the strips. How many 'new' ones does a 7th dot bring?"; else -> "One strip to 'every' old dot. That is a reason, so it never breaks." }
    Place(Rooms.hall, say, if (step == 4 && many != null && many != "No number") "This one worked 5 times, and broke at the 6th." else if (step == 1) "Bet first: how many panes will 'six' dots make?" else "", high = 72,
        pad = { when (step) { 1, 5 -> { MathKeys(if (step == 1) typed else threads, { if (step == 1) typed = it else threads = it }, keys = listOf("1 2 3 4 5", "6 7 8 9 0 del"), max = 3); val v = if (step == 1) typed else threads; Go(if (v.isEmpty()) "Type a number" else if (step == 1) "Bet $v" else "$v new ones", v.toIntOrNull()?.let { it > 0 } == true) { if (step == 1) { bet = v.toInt(); step = 2 } else if (v.toInt() == 6) { step = 6; sound.good() } else { missed = true; threads = ""; sound.thud() } } }
            3 -> Go("So how many is enough?") { step = 4 }; 4 -> if (many == "No number") Go(if (deep) "A pattern with a reason" else "Now you") { step = if (deep) 5 else 7 } else Reach { for (t in listOf("10 times", "1,000 times", "No number")) Pick(t, on = many == t) { many = t; if (t == "No number") sound.good() else sound.thud() } }; 6 -> Go("Now you") { step = 7 }; else -> if (step == 0) Pick("Set one for me", enabled = whole || dots.isEmpty()) { rim(stage.rng.nextDouble(360.0)) } } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.weight(1f).fillMaxWidth()) { Window(dots, if (whole) count.toFloat() else lit, step == 0 && dots.size < 5 || step == 2 && dots.size == 5, !whole, Modifier.fillMaxSize()) { rim(it) } }
            if (step < 5) Tally("dots", "panes", (1..6).map { n -> "$n" to (if (n < dots.size || n == dots.size && whole) "${counts[n] ?: ""}" else if (n == 6 && step >= 1) "?" else "") }, if (step >= 3) 5 else -1) else Tally("dots", "strips", (1..7).map { n -> "$n" to (if (n < 7 || step == 6) "${Glass.threads(n)}" else "?") }.takeLast(6)) } }
}
