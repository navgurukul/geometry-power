package org.navgurukul.geometry.g36

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.latest
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sqrt

// A cloth with dots, seven across and six up. Tap corners, or pull one to another dot. Lengths and square corners write themselves.

private val VIEW = Span(P(0, 0), P(ACROSS - 1, UPWARDS - 1))
/** "5", "4.1"; the longest side is written "2 × 1.4" when it is exactly twice the shortest, because then it is not 'more than twice'. */
internal fun lengthOf(sq: Double, least: Double): String { fun one(v: Double) = sqrt(v).let { r -> if (abs(r - round(r)) < 1e-9) "${round(r).toInt()}" else "${round(r * 10) / 10}" }
    return if (abs(sq - 4 * least) < 1e-9 && abs(sqrt(sq) - round(sqrt(sq))) > 1e-9) "2 × ${one(least)}" else one(sq) }
internal fun proper(ps: List<P>, corners: Int) = ps.size == corners && ps.toSet().size == corners && (if (corners == 3) !flat(ps) else sound(ps))

@Composable internal fun DotCloth(at: List<P>, corners: Int, modifier: Modifier, step: Any? = Unit, enabled: Boolean = true, /** Corners that may not move. */ fixed: Set<P> = emptySet(), measures: Boolean = true, ink: Color, thread: Color, paper: Color = Color.White, lift: Boolean = corners == 3, tag: String = "cloth", ground: DrawScope.(Plot) -> Unit = {}, onChange: (List<P>) -> Unit) = BoxWithConstraints(modifier) { val d = LocalDensity.current; val w = constraints.maxWidth; val h = constraints.maxHeight
    val plot = remember(w, h) { Plot.fit(VIEW, Size(w.toFloat(), h.toFloat()), with(d) { 24.dp.toPx() }) }; val names = rememberNames(); var held by remember(step) { mutableIntStateOf(-1) }; var pull by remember(step) { mutableStateOf<Offset?>(null) }; val say = latest(onChange); val now = latest(at)
    fun dotAt(o: Offset): P? = plot.back(o).let { P(round(it.x), round(it.y)) }.takeIf { it in DOTS && (plot.at(it) - o).getDistance() < plot.px(0.5) * 1.1f }
    fun tap(q: P) { val ps = now.f; if (q in ps) { if (q !in fixed && lift) say.f(ps - q) } else if (ps.size < corners) say.f(ps + q) else { val free = ps.filter { it !in fixed }; if (free.isEmpty()) return; val near = free.minBy { it far q }; say.f(ps.map { if (it == near) q else it }) } }
    Canvas(Modifier.fillMaxSize().testTag(tag).semantics { contentDescription = "A cloth with dots, 7 across and 6 up. " + (if (at.isEmpty()) "Nothing drawn yet" else if (proper(at, corners)) told(at) else "${at.size} corners: ${at.joinToString("; ") { "${it.x.toInt() + 1}, ${it.y.toInt() + 1}" }}") }
        .fingerFor(step to enabled, { o -> if (!enabled) false else { held = now.f.indexOfFirst { it !in fixed && (plot.at(it) - o).getDistance() < 22 * d.density }; pull = null; true } }, { o, _ -> if (held >= 0) { pull = o; dotAt(o)?.let { q -> val ps = now.f; if (held in ps.indices && q !in ps) say.f(ps.mapIndexed { i, p -> if (i == held) q else p }) } } },
            { o, tapped -> if (tapped && enabled) dotAt(o)?.let(::tap); held = -1; pull = null })) {
        val p = Plot(plot.rect, plot.bounds); ground(p); val r = 2.6.dp.toPx(); for (q in DOTS) drawCircle(ink.copy(alpha = 0.75f), r, p.at(q))
        if (proper(at, corners)) { val s = corners(at); for (i in at.indices) if (abs(s[i] - 90) < 1e-6) corner(p, at[(i + corners - 1) % corners], at[i], at[(i + 1) % corners], thread) else if (corners == 3 && s[i] > 90) corner(p, at[(i + 2) % 3], at[i], at[(i + 1) % 3], WIDE_INK); shape(p, at, thread, thread.copy(alpha = 0.16f), 3.dp) }
        else for (i in 1 until at.size + (if (at.size == corners) 1 else 0)) drawLine(thread, p.at(at[i - 1]), p.at(at[i % at.size]), 3.dp.toPx())
        for ((i, q) in at.withIndex()) { val o = p.at(q); if (i == held) drawCircle(thread.copy(alpha = 0.25f), 20.dp.toPx(), o); if (q in fixed) drawCircle(thread, 5.dp.toPx(), o) else { drawCircle(Color(0x44000000), 9.dp.toPx(), o + Offset(0f, 2.dp.toPx())); drawCircle(thread, 9.dp.toPx(), o); drawCircle(Color.White, 4.dp.toPx(), o) }; p.ink.dot(o, 9.dp.toPx()) }
        if (measures && proper(at, corners)) { val sq = at.indices.map { i -> (at[(i + 1) % corners] - at[i]).let { v -> v dot v } }; val least = sq.min(); val tags = ArrayList<Tag>(); for (i in at.indices) tags += onSide(lengthOf(sq[i], if (corners == 3) least else -1.0), at[i], at[(i + 1) % corners], away = at[(i + 2) % corners], color = ink, size = 16f, key = "s$i"); names(p, names, tags, paper) } }
    for (q in DOTS) QuietSpot("dot ${q.x.toInt() + 1}, ${q.y.toInt() + 1}", plot.at(q), 44.dp, enabled) { tap(q) } }
