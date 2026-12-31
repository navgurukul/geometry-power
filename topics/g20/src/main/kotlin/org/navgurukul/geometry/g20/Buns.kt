package org.navgurukul.geometry.g20

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.floor

// Twelve buns. Sides that touch stay soft, open sides go brown: what joins is edge no more.

internal val BAKERY = Brush.verticalGradient(listOf(Color(0xFF43222F), Color(0xFF6B3426), Color(0xFF8A4A24)))
private val CRUST = Color(0xFF7A3A0E); private val DOUGH = Color(0xFFF7CF86); private val GOLD = Color(0xFFE79A35); private val STEEL = Color(0xFF39424B)

/** One bun, [s] pixels wide. [open]: its sides that touch nothing (0 right, 1 up, 2 left, 3 down); [raw]: sides nobody has thought about yet. [heat] browns it. */
internal fun DrawScope.bun(c: Offset, s: Float, u: Float, open: List<Int>, heat: Float = 0.5f, raw: Boolean = false, fade: Float = 1f, touch: Boolean = true) { val h = s / 2; val body = lerp(DOUGH, GOLD, 0.35f + 0.65f * heat).copy(alpha = fade)
    drawRoundRect(Color.Black.copy(alpha = 0.25f * fade), c - Offset(h - 2 * u, h - 5 * u), Size(s - 1 * u, s - 1 * u), CornerRadius(s * 0.24f)); drawRoundRect(body, c - Offset(h - 1.5f * u, h - 1.5f * u), Size(s - 3 * u, s - 3 * u), CornerRadius(s * 0.24f))
    if (touch) for (d in 0..3) if (d !in open) { val e = way(d); val m = c + e * h; val n = Offset(-e.y, e.x) * (s * 0.30f); drawLine(Color(0xFFFFF1CF).copy(alpha = fade), m - n, m + n, 7 * u, StrokeCap.Round) }
    drawOval(Color.White.copy(alpha = 0.34f * fade), c - Offset(s * 0.27f, s * 0.30f), Size(s * 0.42f, s * 0.24f))
    if (!raw) for (d in open) { val e = way(d); val m = c + e * (h - 3.4f * u); val n = Offset(-e.y, e.x) * (s * 0.27f); drawLine(lerp(Color(0xFFB9691F), CRUST, heat).copy(alpha = fade), m - n, m + n, 6 * u, StrokeCap.Round) } }
private fun way(d: Int) = when (d) { 0 -> Offset(1f, 0f); 1 -> Offset(0f, -1f); 2 -> Offset(-1f, 0f); else -> Offset(0f, 1f) }
internal fun opens(c: At, all: Set<At>) = (0..3).filter { c.to(it) !in all }

@Composable
internal fun BunWay(stage: Stage) { var at by remember { mutableIntStateOf(0) }; val q = remember { Make.joined(stage.rng, squares = stage.depth >= 3 || stage.rng.nextBoolean(), drawn = true) }; val deep = stage.depth >= 3
    when (at) { 0 -> Buns(stage, most = false, start = if (deep) SLAB else emptySet()) { at = if (deep) 1 else 2 }; 1 -> Buns(stage, most = true) { at = 2 }; else -> AskView(stage, q) { stage.done(Keep.joined) } } }

/** A batch that somebody else has laid: two long rows, with more brown than need be. */
private val SLAB = Loop.box(Tray.WIDE, 2)

/** [most]: the other way about, as many brown sides as one slab can have. */
@Composable
internal fun Buns(stage: Stage, most: Boolean, start: Set<At> = emptySet(), onDone: () -> Unit) {
    var buns by remember { mutableStateOf(start) }; var asked by remember { mutableStateOf(if (most) setOf(1, 2, 3) else emptySet()) }; var pending by remember { mutableStateOf<At?>(null) }; var held by remember { mutableStateOf<Offset?>(null) }; var from by remember { mutableStateOf<At?>(null) }; var note by remember { mutableStateOf("") }; var baked by remember { mutableStateOf(false) }
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val brown = Loop.edge(buns); val left = Tray.BUNS - buns.size - (if (held != null) 1 else 0); val run by rememberRun(baked.takeIf { it }, stage.still, 1200); val one = Loop.joined(buns)
    fun put(c: At) { if (buns.size >= Tray.BUNS || c in buns || pending != null || baked) return; val k = Tray.touching(c, buns); note = ""; buns = buns + c; sounds.pop(); buzz(); if (k in 1..3 && k !in asked) { pending = c; stage.asked() } }
    fun lift(c: At) { if (pending != null || baked) return; buns = buns - c; note = ""; sounds.pop() }
    fun bet(said: Int) { val c = pending ?: return; val k = Tray.touching(c, buns - c); asked = asked + k; pending = null; val real = Tray.change(k); val open = "It adds ${4 - k} and hides $k"; if (k == 1) stage.answered(Proof.bun, if (said > 0) "$said more" else if (said == 0) "same" else "${-said} fewer", guess = 0.25, stage = 2)
        note = (if (said == real) "Yes. " else "") + open + (if (real > 0) ". So '$real more' sides are brown." else if (real == 0) ", so the count stays the same." else ". So '2 fewer' sides are brown."); if (said == real) sounds.good() else sounds.thud() }
    val good = if (most) one && brown == Tray.MOST else brown == Tray.FEWEST
    val say = when { pending != null -> "This one touches ${Tray.touching(pending!!, buns - pending!!).let { if (it == 1) "one bun" else "$it buns" }}. How many more 'brown' sides now?"; note.isNotEmpty() -> note
        start.isNotEmpty() && buns == start && !baked -> "This slab has '$brown brown' sides. Move buns: how 'few' can it have?"
        baked -> if (good) (if (most) "'$brown', the crispest slab there is. Each bun touches as few as it can." else "'$brown' brown sides, and it cannot be fewer. The rest went 'inside'.") else if (most && !one) "These buns are not in 'one' slab. Every bun must touch another." else if (most) "'$brown' brown sides. A long, thin slab can have ${Tray.MOST}." else "'$brown' brown sides. Packed into a fat block, 12 buns can have only ${Tray.FEWEST}."
        buns.isEmpty() && !most -> "Sides that touch stay 'soft', the rest go 'brown'. Set the first bun."; most && buns.isEmpty() -> "Now 'crisp': one slab of 12, with as many 'brown' sides as you can."
        buns.size < Tray.BUNS -> if (most) "One slab, as many 'brown' sides as you can." else "Set all 12 buns. As 'few' brown sides as you can!"; else -> "All 12 are set. Move some, or bake them." }
    Ground(say, BAKERY, light = true, high = 125, pad = { if (buns.isNotEmpty()) Sum(if (pending != null) "There were ${Loop.edge(buns - pending!!)} 'brown' sides. Now…" else "${buns.size} ${if (buns.size == 1) "bun" else "buns"}:   $brown 'brown' sides", light = true)
        if (pending != null) Reach { for ((n, t) in listOf(4 to "4 more", 2 to "2 more", 0 to "Same", -2 to "2 fewer")) Pick(t, tight = true) { bet(n) } }
        else if (baked) Reach { if (!good) Pick("Move some") { baked = false; note = "" }; Go("Go on", onClick = onDone) } else Go("Bake", buns.size == Tray.BUNS && buns != start) { baked = true; note = ""; sounds.note(196.0, 500, 0.25f) } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val peel = (h * 0.24f).coerceAtMost(92 * d); val s = minOf((w - 36 * d) / Tray.WIDE, (h - peel - 36 * d) / Tray.HIGH); val x0 = (w - s * Tray.WIDE) / 2; val y0 = 14 * d + (h - peel - 36 * d - s * Tray.HIGH) / 2 + 4 * d; val set = rememberGeo()
        fun middle(c: At) = Offset(x0 + (c.x + 0.5f) * s, y0 + (Tray.HIGH - c.y - 0.5f) * s)
        fun space(p: Offset) = At(floor((p.x - x0) / s).toInt(), Tray.HIGH - 1 - floor((p.y - y0) / s).toInt()).takeIf { it.x in 0 until Tray.WIDE && it.y in 0 until Tray.HIGH }
        val top = h - peel + 4 * d; val each = minOf((w - 40 * d) / 12, 30 * d); fun seat(i: Int) = Offset(w / 2 + (i - (Tray.BUNS - 1) / 2f) * each, top + (peel - 4 * d) / 2)
        Canvas(Modifier.fillMaxSize().testTag("tray").semantics { contentDescription = "A baking tray, ${Tray.WIDE} by ${Tray.HIGH}, with ${buns.size} buns" + if (pending == null && buns.isNotEmpty()) " and $brown brown sides." else "." }.fingerFor(pending to baked, onDown = { p -> from = null; if (pending != null || baked) return@fingerFor true; val c = space(p); if (c != null && c in buns) { from = c } else if (p.y > top - 6 * d && left > 0) held = p; true },
            onMove = { p, _ -> val c = from; if (c != null && held == null && (p - middle(c)).getDistance() > s * 0.55f) { lift(c); held = p } else if (held != null) held = p },
            onUp = { p, tapped -> val was = held; held = null; if (was != null) { val c = space(p - Offset(0f, if (tapped) 0f else 26 * d)) ?: space(p); if (c != null && c !in buns) put(c) else from?.let { if (!tapped) put(it) } } else if (tapped) { val c = space(p); if (c != null) { if (c in buns) lift(c) else put(c) } }; from = null })) { val u = d; val heat = if (baked) 0.4f + 0.6f * ease(run) else 0.4f
            drawRoundRect(Color.Black.copy(alpha = 0.3f), Offset(x0 - 10 * u, y0 - 5 * u), Size(s * Tray.WIDE + 20 * u, s * Tray.HIGH + 20 * u), CornerRadius(16 * u)); drawRoundRect(Color(0xFF8C98A3), Offset(x0 - 10 * u, y0 - 10 * u), Size(s * Tray.WIDE + 20 * u, s * Tray.HIGH + 20 * u), CornerRadius(16 * u)); drawRoundRect(STEEL, Offset(x0 - 5 * u, y0 - 5 * u), Size(s * Tray.WIDE + 10 * u, s * Tray.HIGH + 10 * u), CornerRadius(12 * u))
            if (baked) drawRoundRect(Color(0xFFFF7A1A).copy(alpha = 0.28f * ease(run) * (1.2f - 0.6f * run)), Offset(x0 - 5 * u, y0 - 5 * u), Size(s * Tray.WIDE + 10 * u, s * Tray.HIGH + 10 * u), CornerRadius(12 * u))
            for (y in 0 until Tray.HIGH) for (x in 0 until Tray.WIDE) if (At(x, y) !in buns) drawRoundRect(Color.White.copy(alpha = 0.13f), middle(At(x, y)) - Offset(s / 2 - 4 * u, s / 2 - 4 * u), Size(s - 8 * u, s - 8 * u), CornerRadius(s * 0.2f), style = Stroke(1.6f * u))
            for (c in buns) if (c != pending) bun(middle(c), s, u, opens(c, buns - setOfNotNull(pending)), heat); pending?.let { bun(middle(it), s, u, emptyList(), 0.2f, raw = true, touch = false); drawRoundRect(Color.White, middle(it) - Offset(s / 2 - u, s / 2 - u), Size(s - 2 * u, s - 2 * u), CornerRadius(s * 0.24f), style = Stroke(3 * u)) }
            held?.let { p -> space(p - Offset(0f, 26 * u))?.takeIf { it !in buns }?.let { c -> drawRoundRect(Color.White.copy(alpha = 0.7f), middle(c) - Offset(s / 2 - 3 * u, s / 2 - 3 * u), Size(s - 6 * u, s - 6 * u), CornerRadius(s * 0.2f), style = Stroke(2.4f * u, pathEffect = dash(u))) } }
            drawRoundRect(Color(0xFF9A6230), Offset(14 * u, top), Size(w - 28 * u, peel - 8 * u), CornerRadius(18 * u)); drawRoundRect(Color(0xFFC58A4E), Offset(14 * u, top), Size(w - 28 * u, peel - 12 * u), CornerRadius(18 * u)); for (i in 0 until left) bun(seat(i), each * 0.94f, u * 0.6f, emptyList(), 0.1f, raw = true, touch = false); if (left <= 0 && held == null) label(set, "All 12 are on the tray", Offset(w / 2, top + (peel - 10 * u) / 2), u, Color(0xFF5A3412), Color.Transparent)
            held?.let { bun(it - Offset(0f, 26 * u), s * 1.08f, u, emptyList(), 0.2f, raw = true, touch = false) } }
        if (pending == null && !baked) for (y in 0 until Tray.HIGH) for (x in 0 until Tray.WIDE) { val c = At(x, y); if (c in buns) QuietSpot("Bun ${x + 1} along, ${y + 1} up", middle(c)) { lift(c) } else if (left > 0) QuietSpot("Space ${x + 1} along, ${y + 1} up", middle(c)) { put(c) } } } }

