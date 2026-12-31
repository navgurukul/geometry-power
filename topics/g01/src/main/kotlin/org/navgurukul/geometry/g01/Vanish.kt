package org.navgurukul.geometry.g01

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.lineBar
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sign
import kotlin.math.sin

/** The signature: walk a friend until her pole is gone. Then see from above why, follow the line for ever, and try to move it. Whoever has hidden her before draws her way instead: see [Sneak]. */
@Composable
internal fun Vanish(stage: Stage) { val who = rememberPal(stage); var beat by remember { mutableIntStateOf(0) }; val deg = remember { lower(slant(stage.pose(), stage.rng), 30.0) }
    val last = remember { Make.fromEye(stage.rng) }; val again = stage.depth >= 2; var clean by remember { mutableStateOf(true) }
    when (beat) {
        0 -> if (again) Sneak(stage, who, deg) { clean = it; beat = 1 } else Hide(stage, who, deg) { beat = 1 }
        1 -> if (again) Follow(stage, who, deg) { beat = 2 } else Far(stage, who, deg) { beat = 2 }
        2 -> Hold(stage, deg) { beat = 3 }
        else -> AskOnIt(stage, last, "Keep this", Told.EYE) { stage.done(Keepsake(if (!again) "Three poles 'in a row' look like one. The row runs on for ever: a 'line'." else "Through two 'points' goes one 'line', and only one. It never ends.", lineBar("AB"), if (again && clean) "You drew a walk that kept C hidden behind A." else if (again) "Each time C left the row, you saw it." else "You hid C behind A. A, C, B are in a row.")) } } }

/** Where things are on the screen while standing on the plain: as large as fits, with room for a map below. */
internal class Stand(size: Size, dp: Float, font: Float) { private val top = (100 * maxOf(1f, 0.55f + 0.5f * font)) * dp; val k = min(size.width / 12f, min(33 * dp, (size.height - 246 * dp - top) / 8.4f).coerceAtLeast(24 * dp)); val horizon = top + k * 4.57f; val vista = Vista(size.width, size.height, horizon, k); val feet = horizon + k * 3.45f
    val map = Rect(16 * dp, feet + 14 * dp, size.width - 16 * dp, min(feet + 14 * dp + 290 * dp, size.height - 84 * dp)) }

/**
 * The red pole stands in front, the blue one straight behind it, unseen. She carries the yellow one: [x] metres beside the row, [z] metres ahead.
 * What hides it is only where things are; nothing is switched off.
 */
@androidx.compose.runtime.Stable
internal class Walk(start: Double, var z: Double, private val move: Glide) { private var base = 0.0; var x by mutableDoubleStateOf(start); var steps by mutableFloatStateOf(0f); private var last = 0; private var size = 0.8 * z / Sees.C
    val gone get() = Sees.hidden(x, z)
    fun by(m: Double, most: Double) { move.set(0f); val n = (x + m).coerceIn(-most, most - 0.72 * z / Sees.C * (if (z > Sees.B) 0.3 else 1.0)); steps += (abs(n - x) / z * 14).toFloat(); x = n }
    private var held = 0f
    /** Follows a finger that moved [dx] pixels. Once her pole is hidden she stays there until the finger has gone [grip] pixels on, so that nobody slips past the place. */
    fun pull(dx: Float, grip: Float, metres: Double, most: Double) { if (gone) { held += dx; if (abs(held) < grip) return; val d = held; held = 0f; by(d * metres, most) } else { held = 0f; val was = x; by(dx * metres, most); if (was * x < 0) x = 0.0 } }
    fun settle(then: () -> Unit) { base = x; move.set(1f); move.to(0f, 260, then) }
    /** Where she is while she settles exactly into the row. */
    val now get() = if (move.busy) base * move.at else x
    fun home() { x = 0.0 }
    /** A step by button: each turn back makes the steps half as long, so she always gets there. */
    fun step(way: Int, most: Double) { if (last != 0 && way != last) size = max(0.05, size / 2); last = way; by(way * size, most) } }

/** What stands on the plain, seen from the eye: the red pole in front, the blue one behind it, and the friend with hers [x] beside the row and [z] ahead. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.plain(v: Vista, x: Double, z: Double, steps: Float, boy: Boolean) { sky(v); val far = z > Sees.B; fun she() { friend(v, x, z, steps, boy); pole(v, x, z, Salt.sun, Salt.sunDark, 2) }
    if (far) she(); pole(v, 0.0, Sees.B, Salt.blue, Salt.blueDark); if (!far) she(); pole(v, 0.0, Sees.A, Salt.red, Salt.redDark) }

/** Standing on the plain. [under] is drawn below the view, over the ground. */
@Composable
private fun Standing(say: String, more: String?, w: Walk, at: Stand, who: Pal, live: Boolean, onHidden: () -> Unit, onMiss: (List<Triple<Number, Number, Number>>) -> Unit, under: @Composable () -> Unit) { val buzz = rememberBuzz(); val sounds = LocalSounds.current; val dp = LocalDensity.current.density; val most = (at.vista.w / 2 - 26 * dp) * at.vista.metres(w.z); var was by remember(w) { mutableStateOf(false) }; val trail = remember(w) { ArrayList<Triple<Number, Number, Number>>() }
    fun look() { if (w.gone && !was) { sounds.thud(); buzz() }; was = w.gone }
    Box(Modifier.fillMaxSize().testTag("plain").semantics { shows(w) }.finger(onDown = { trail.clear(); trail += Triple(System.nanoTime() / 1_000_000, it.x / dp, it.y / dp); live }, onMove = { p, by -> if (live) { w.pull(by.x, 14 * dp, at.vista.metres(w.z), most); look(); trail += Triple(System.nanoTime() / 1_000_000, p.x / dp, p.y / dp) } }, onUp = { _, tapped -> if (live) { if (w.gone) onHidden() else if (!tapped) onMiss(trail.toList()) } })) {
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = if (w.gone) "You see one red pole. Nothing beside it but ${who.name}." else "A red pole. ${who.name} holds a yellow pole ${if (w.x > 0) "to the right" else "to the left"} of it." }) { plain(at.vista, w.now, w.z, w.steps, who.boy) }
        Column(Modifier.fillMaxSize().padding(bottom = 12.dp), Arrangement.SpaceBetween, Alignment.CenterHorizontally) { Words(say); Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { if (live) { Way("${who.name} steps left", 180.0) { w.step(-1, most); look(); if (w.gone) onHidden() }; org.navgurukul.geometry.kit.T(more ?: "", sans(17.sp, Salt.soft, FontWeight.Medium, androidx.compose.ui.text.style.TextAlign.Center), Modifier.weight(1f).padding(horizontal = 6.dp)); Way("${who.name} steps right", 0.0) { w.step(1, most); look(); if (w.gone) onHidden() } } } }
        under() } }

/** The way she walks on the map: from where she stands to every place of [way], in metres from the eye, and how far along it she is. */
private class Trip(val from: P, val way: List<P>) { private val legs = (listOf(from) + way).zipWithNext(); private val sums = legs.runningFold(0.0) { s, (a, b) -> s + (a far b) }; val long = sums.last()
    fun at(s: Double): P { val i = (sums.indexOfLast { it <= s }).coerceIn(0, legs.lastIndex); val (a, b) = legs[i]; val l = a far b; return if (l < 1e-9) b else a + (b - a) * ((s - sums[i]) / l).coerceIn(0.0, 1.0) } }
/** Where someone who was sent to [p] on the map walks: a finger is no finer than [soft] metres, so what is that near the row is on it, and past that every step counts. Never out of the picture, nor so near that she stands on A in the map. */
internal fun onMap(p: P, soft: Double): P { val x = p.x.coerceIn(CLOSE, FAR); val off = (abs(p.y) - soft).coerceAtLeast(0.0).coerceAtMost(x * 0.082) * sign(p.y); return P(x, off) }
internal const val FAR = 62.0; internal const val CLOSE = 17.0

/**
 * The first beat for someone who has hidden her once: her pole hides behind A, and she is to walk far off and stay hidden. The learner draws her way on the map, not seeing yet what comes of it;
 * then she walks it, and the view shows each place where her pole comes out. Only straight on, along the line of sight, does she never.
 */
@Composable
private fun Sneak(stage: Stage, who: Pal, deg: Double, onNext: (clean: Boolean) -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) { val dp = LocalDensity.current.density; val font = LocalDensity.current.fontScale; val size = with(LocalDensity.current) { Size(maxWidth.toPx(), maxHeight.toPx()) }; val at = remember(size) { Stand(size, dp, font) }; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz()
    val fit = remember(at) { mapFit(at.map, deg, FAR + 2, 34 * dp) }; val soft = 11.0 * dp / fit.k
    // Places on the map: metres ahead of the eye, and metres to the left of the row.
    var spot by remember { mutableStateOf(P(CLOSE, 0.0)) }; var ink by remember { mutableStateOf(listOf<P>()) }; var drawing by remember { mutableStateOf(false) }; val trail = remember { androidx.compose.runtime.mutableStateListOf<P>() }; val go = rememberGlide(); var trip by remember { mutableStateOf<Trip?>(null) }; var walks by remember { mutableIntStateOf(0) }; var slips by remember { mutableIntStateOf(0) }; var kept by remember { mutableStateOf(true) }
    fun hidden(p: P): Boolean { return Sees.hidden(-p.y, p.x) }; val here = trip?.takeIf { go.busy }?.at(go.at.toDouble() * (trip?.long ?: 0.0)) ?: spot; val gone = hidden(here); val done = walks > 0 && !go.busy && gone && here.x >= 50
    fun walk(way: List<P>) { if (go.busy || way.isEmpty()) return; val t = Trip(spot, way); val n = (t.long / 0.8).toInt().coerceIn(2, 160); trip = t; go.set(0f)
        go.to(1f, (700 + t.long * 38).toInt().coerceAtMost(2800)) { val seen = (0..n).map { i -> t.at(t.long * i / n) }; trail += seen; kept = seen.all(::hidden); spot = way.last(); walks++; if (hidden(spot)) { if (spot.x >= 50) sounds.good() else sounds.pop() } else { slips++; sounds.thud(); buzz() } } }
    val her = who.her; val say = when {
        done -> "All the hidden 'points' lie 'in a row' with A. Blue pole B was there too."
        go.busy -> "There ${who.she} goes. Watch for the yellow pole."
        walks == 0 -> "Draw a long walk for ${who.name} that keeps ${her} pole C 'hidden' behind A."
        gone -> "${if (kept) "Still" else "Hidden"} ${if (kept) "'hidden'" else "again"}. Now draw ${her} walk 'further' off."
        else -> "There is ${her} pole! It came out 'beside' A." }
    val view = "A red pole, A. " + if (gone) "${who.name}'s yellow pole is hidden behind it." else "${who.name}'s yellow pole stands ${if (here.y < 0) "to the right of it" else "to the left of it"}."
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = view }) { val v = at.vista; val x = -here.y; plain(v, x, here.x, if (go.busy) go.at * (trip?.long ?: 0.0).toFloat() * 0.35f else 0f, who.boy)
            plate(set, "A", Offset(v.x(-Sees.THICK / 2, Sees.A), v.y(1.27, Sees.A)), 15f, Salt.redDark, off = Offset(-4 * dp, 0f)); if (!gone) plate(set, "C", Offset(v.x(x, here.x), v.y(Sees.TALL, here.x)), 15f, Salt.sunDark, off = Offset(0f, -4 * dp)) }
        Column(Modifier.fillMaxSize().padding(bottom = 12.dp), Arrangement.SpaceBetween, Alignment.CenterHorizontally) { Words(say); if (done) Go("How far does it run?") { onNext(trail.all(::hidden)) } else Box(Modifier.heightIn(min = 54.dp).padding(horizontal = 14.dp), Alignment.Center) { org.navgurukul.geometry.kit.T(if (go.busy) "" else if (slips > 1) "You look past A, along the dashed line." else "Draw from C, or tap a place.", sans(16.sp, Salt.soft, FontWeight.Medium, androidx.compose.ui.text.style.TextAlign.Center)) } }
        Canvas(Modifier.fillMaxSize().testTag("map").semantics { shows(fit); contentDescription = "A map from above: you, the red pole A, and ${who.name} with pole C, ${here.x.roundToInt()} metres from you." }.finger(onDown = { p -> (!go.busy && !done && at.map.inflate(8 * dp).contains(p)).also { if (it) { ink = emptyList(); drawing = true } } }, onMove = { p, _ -> val q = fit.back(p); if (ink.isEmpty() || ink.last() far q > 0.9) ink = ink + q }, onUp = { p, tapped -> drawing = false; val q = fit.back(p); val way = if (tapped) listOf(q) else ink + q; ink = emptyList(); walk(way.map { onMap(it, soft) }) })) {
            val m = at.map; val r = 11 * dp; fun on(p: P): Offset { return fit.at(p) }; sheet(m); clipRect(m.left, m.top, m.right, m.bottom) {
                if (done) thin(on(P(Sees.A, 0.0)), on(P(FAR + 6, 0.0)), Salt.ink, 2.5f * dp); if (slips > 1 || done) thin(on(P(0.8, 0.0)), on(P(Sees.A - 1.0, 0.0)), Salt.soft, 1.6f * dp, true); if (slips > 1 && !done) thin(on(P(Sees.A + 3, 0.0)), on(P(Sees.A + 24, 0.0)), Salt.soft.copy(alpha = 0.5f), 1.6f * dp, true)
                // Where she has been: a gold bead where you could not see her pole, a red ring where you could.
                for (p in trail) if (hidden(p)) drawCircle(Salt.sun, 3.4f * dp, on(p)) else drawCircle(Salt.red, 2.6f * dp, on(p), style = Stroke(1.4f * dp))
                if (go.busy) trip?.let { t -> val n = 40; for (i in 0..(n * go.at).toInt()) { val p = t.at(t.long * i / n); if (hidden(p)) drawCircle(Salt.sun, 3.4f * dp, on(p)) else drawCircle(Salt.red, 2.6f * dp, on(p), style = Stroke(1.4f * dp)) } }
                var a = on(spot); if (drawing) for (q in ink) { val b = on(q); drawLine(Salt.ink.copy(alpha = 0.6f), a, b, 3 * dp, StrokeCap.Round); a = b }
                eye(on(P.O), fit.along, 13 * dp); peg(set, on(P(Sees.A, 0.0)), "A", r, Salt.red); if (done) peg(set, on(P(Sees.B, 0.0)), "B", r, Salt.blue); peg(set, on(here), "C", r, Salt.sun, Salt.ink, ring = if (!gone) Salt.red else null) } }
        if (!go.busy && !done) Here { for ((n, p) in listOf("Straight on from you, 34 metres away" to P(34, 0), "To the right, 34 metres away" to P(34, -7), "Straight on from you, 56 metres away" to P(56, 0), "To the left, 56 metres away" to P(56, 9))) Hush(n, fit.at(p)) { walk(listOf(onMap(p, soft))) } } } }

/** What the map shows along its row, in metres from the eye. */
private fun mapFit(map: Rect, deg: Double, reach: Double, pad: Float) = Fit.of(listOf(P(0, 0), P(reach, 0)), map, pad, deg, map.width / 40)

/** Beats 1 and 2: she vanishes, and the map says where she is. */
@Composable
private fun Hide(stage: Stage, who: Pal, deg: Double, onNext: () -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) { val dp = LocalDensity.current.density; val font = LocalDensity.current.fontScale; val size = with(LocalDensity.current) { Size(maxWidth.toPx(), maxHeight.toPx()) }; val at = remember(size) { Stand(size, dp, font) }; val set = rememberGeo()
    val glide = rememberGlide(); val w = remember { Walk(if (stage.rng.nextBoolean()) 1.15 else -1.35, Sees.C, glide) }; var hid by remember { mutableStateOf(false) }; var tries by remember { mutableIntStateOf(0) }; var nudge by remember { mutableStateOf(false) }; val paper = rememberGlide(); val draw = rememberGlide(); var guess by remember { mutableStateOf<Offset?>(null) }
    val fit = remember(at) { mapFit(at.map, deg, Sees.B + 4, 40 * dp) }; val home = fit.at(Sees.C, 0.0); val close = guess?.let { g -> val u = fit.along; val r = g - home; val a = fit.at(Sees.A, 0.0); val b = fit.at(Sees.B, 0.0); abs(r.dot(u.left)) < 26 * dp && (g - a).dot(u) > -14 * dp && (g - b).dot(u) < 14 * dp }
    fun hidden() { if (hid) return; hid = true; w.settle { w.home(); paper.to(1f, 500) } }
    fun tap(p: Offset) { if (!hid || guess != null || paper.at < 0.9f || !at.map.inflate(8 * dp).contains(p)) return; guess = p; draw.to(1f, 1100) }
    val say = when { !hid -> "Walk ${who.name} sideways until ${who.her} yellow pole is 'gone'."; guess == null -> "You see only 'one' pole now. Tap the map where ${who.name} is."; close == true -> "Yes, A, C and B are 'in a row'. Blue pole B was hiding there too."; else -> "${who.cap} is at C, 'in a row' with A and B. Blue pole B was hiding there too." }
    Standing(say, if (!hid) (if (nudge) "The red pole must cover ${who.her} pole." else "Drag anywhere.") else null, w, at, who, !hid, ::hidden, { t -> tries++; val h = stage.hand(t); if (tries >= 3 || h.most == Drag.STUCK) nudge = true }) {
        if (hid) { Canvas(Modifier.fillMaxSize().testTag("map").semantics { contentDescription = "A map from above: you, the red pole A and the blue pole B." + if (guess != null) " C is between them, in a row." else "" }.finger(onDown = { guess == null }, onUp = { p, _ -> tap(p) })) { val e = paper.at; if (e <= 0f) return@Canvas; val lift = Offset(0f, (1 - e) * 60 * dp)
                val m = at.map.translate(lift); sheet(m); clipRect(m.left, m.top, m.right, m.bottom) { rowMap(set, fit, lift, draw.at, guess != null, null, guess) } }
            Here { if (guess == null) { val u = fit.along; Hush("Between A and B", home, onTap = { tap(home) }); Hush("Beside A", fit.at(Sees.A, 0.0) + u.left * (52 * dp), onTap = { tap(fit.at(Sees.A, 0.0) + u.left * (52 * dp)) }) } }
            Box(Modifier.fillMaxSize().padding(bottom = 12.dp), Alignment.BottomCenter) { if (guess != null) Go("Send ${who.him} far away", !draw.busy) { onNext() } } } } }

/** The row on a map: the eye, A and B, and she who hides. [far] is how far she went the second time. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.rowMap(set: org.navgurukul.geometry.kit.geo.GeoSetter, fit: Fit, lift: Offset, draw: Float, c: Boolean, far: Double?, guess: Offset?) { val d = density; fun at(s: Double) = fit.at(s, 0.0) + lift
    val r = 11 * d
    if (draw > 0) thin(at(Sees.A), mix(at(Sees.A), at(far ?: Sees.B), draw), Salt.ink, 2.5f * d); thin(at(0.8), at(Sees.A - 1.0), Salt.soft, 1.6f * d, true)
    eye(at(0.0), fit.along, 13 * d); peg(set, at(Sees.A), "A", r, Salt.red); peg(set, at(Sees.B), "B", r, Salt.blue)
    if (guess != null) { val q = guess + lift; drawCircle(Salt.soft, 9 * d, q, style = Stroke(2.4f * d)); drawCircle(Salt.soft, 2 * d, q) }
    if (c) peg(set, at(Sees.C), "C", r * min(1f, 0.4f + draw), Salt.sun, Salt.ink); if (far != null && draw > 0.6f) peg(set, at(far), "C", r, Salt.sun, Salt.ink, ring = Salt.sun) }

/** Beat 3: far beyond B, hidden once more by the same row. Then follow the row itself. */
@Composable
internal fun Far(stage: Stage, who: Pal, deg: Double, follows: Boolean = true, ask: String = "${who.name} went far past B. Hide ${who.her} pole 'again'.", onNext: () -> Unit) { var follow by remember { mutableStateOf(false) }; if (follow) { Follow(stage, who, deg, onNext); return }
    BoxWithConstraints(Modifier.fillMaxSize()) { val dp = LocalDensity.current.density; val font = LocalDensity.current.fontScale; val size = with(LocalDensity.current) { Size(maxWidth.toPx(), maxHeight.toPx()) }; val at = remember(size) { Stand(size, dp, font) }; val set = rememberGeo(); val z = 80.0
        val glide = rememberGlide(); val w = remember { Walk(if (stage.rng.nextBoolean()) 4.6 else -5.0, z, glide) }; var hid by remember { mutableStateOf(false) }; val draw = rememberGlide(); val shrink = rememberGlide(start = 0f)
        androidx.compose.runtime.LaunchedEffect(Unit) { shrink.to(1f, 900) }
        val f0 = remember(at) { mapFit(at.map, deg, Sees.B + 4, 40 * dp) }; val f1 = remember(at) { mapFit(at.map, deg, z + 4, 40 * dp) }; val e = shrink.at; val fit = Fit(f0.c + (f1.c - f0.c) * e.toDouble(), at.map.center, mix(f0.k, f1.k, e), deg)
        fun hidden() { if (hid) return; hid = true; w.settle { w.home(); draw.to(1f, 1200) } }
        Standing(if (!hid) ask else "The 'same' row! It runs on past B.", null, w, at, who, !hid, ::hidden, {}) {
            Canvas(Modifier.fillMaxSize()) { val m = at.map; sheet(m); clipRect(m.left, m.top, m.right, m.bottom) { rowMap(set, fit, Offset.Zero, if (hid) draw.at else 0f, false, if (hid) z else null, null); if (!hid) thin(fit.at(Sees.A, 0.0), fit.at(Sees.B, 0.0), Salt.ink, 2.5f * dp).also { peg(set, fit.at(Sees.A, 0.0), "A", 11 * dp, Salt.red); peg(set, fit.at(Sees.B, 0.0), "B", 11 * dp, Salt.blue) } } }
            Box(Modifier.fillMaxSize().padding(bottom = 12.dp), Alignment.BottomCenter) { if (hid) Go(if (follows) "How far does it run?" else "Next", !draw.busy) { if (follows) follow = true else onNext() } } } } }

/** Distance in words, true to about two figures. */
internal fun metres(m: Double): String = when { m < 995 -> "${(m / 5).roundToInt() * 5} m"; m < 9950 -> "${(m / 100).roundToInt() / 10.0} km".replace(".0", ""); else -> { val k = (m / 1000).roundToLong(); val ten = 10.0.pow(max(0, "$k".length - 2)).toLong(); "${k / ten * ten}".reversed().chunked(3).joinToString(" ").reversed() + " km" } }

/** From above: push the map along the row. It never stops coming. */
@Composable
private fun Follow(stage: Stage, who: Pal, deg: Double, onNext: () -> Unit) { val still = LocalStill.current; val sounds = LocalSounds.current; val crust = rememberCrust(); val noon = remember { androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Land.NOON.top, Land.NOON.low)) }; val set = rememberGeo(); val dp = LocalDensity.current.density; val k = 5.2f * dp; val u = ray(deg)
    // Metres from A along the row, towards B. B is at 30.
    var at by remember { mutableDoubleStateOf(15.0) }; var speed by remember { mutableFloatStateOf(0f) }; var gone by remember { mutableDoubleStateOf(0.0) }; var jumps by remember { mutableIntStateOf(0) }; var flag by remember { mutableStateOf<Double?>(null) }; var flags by remember { mutableIntStateOf(0) }; var ended by remember { mutableStateOf(false) }
    val leap = rememberGlide(); var from by remember { mutableDoubleStateOf(0.0) }; var to by remember { mutableDoubleStateOf(0.0) }; val out = rememberGlide(); val heads = rememberGlide()
    rememberFrames(on = abs(speed) > 0.5f && !leap.busy) { t -> val by = speed * t; at += by; gone += abs(by); speed *= 0.955f.pow(t * 60) }
    fun jump(way: Int) { if (leap.busy) return; speed = 0f; from = at; val past = if (way > 0) at - 30 else -at; to = way * (if (past < 500) 1000.0 else min(1e9, past * 100)) + if (way > 0) 30 else 0; jumps++; leap.set(0f); leap.to(1f, 1100) { at = to; leap.set(0f) } }
    val here = if (leap.busy) { val a = from; val b = to; if (a * b > 0 && abs(a) > 1) a * (b / a).pow(leap.at.toDouble()) else a + (b - a) * leap.at } else at
    fun plant() { if (flag != null && abs((flag ?: 0.0) - at) < 60) flag = null; speed = 0f; flag = at; flags++; out.set(0f); out.to(1f, 1000) { sounds.thud() } }
    val past = if (here > 32) here - 30 else if (here < -2) -here else 0.0; val where = if (past == 0.0) "between A and B" else "${metres(past)} past ${if (here > 0) "B" else "A"}"
    val say = when { ended -> "It has no end, this way or that way. That is a 'line'."; flags > 0 && flag != null && !out.busy && abs(here - flag!!) < 40 -> "${who.name} steps 10 m past your end. From far off, ${who.she} is 'still hidden'."; jumps > 0 || gone > 60 -> "The row keeps coming. Is there a 'last place' on it?"; else -> "Say this land goes on for ever. 'Push' it: does the row end too?" }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().testTag("above").semantics { contentDescription = "The row from above, $where. It goes on." }.finger(onDown = { speed = 0f; !leap.busy && !ended }, onMove = { _, by -> val m = -by.dot(u) / k; at += m; gone += abs(m); speed = speed * 0.6f + m * 60 * 0.4f }, onUp = { _, tapped -> if (tapped || still) speed = 0f else speed = speed.coerceIn(-420f, 420f) })) {
            drawRect(noon); val c = Offset(size.width / 2, size.height * 0.5f); val run = if (leap.busy) sin(leap.at * PI).toFloat() else 0f
            val slide = u * (-(if (leap.busy) (leap.at * 9000 * sign(to - from)) else (here * k) % (crust.w * 1000.0)).toFloat()); with(crust) { lay(slide, alpha = 1 - 0.75f * run) }
            // At speed the ground turns to streaks.
            if (run > 0.02f) for (i in 0 until 26) { val side = (i * 0.6180339f % 1f - 0.5f) * size.maxDimension * 1.2f; val go = ((i * 0.371f + leap.at * 5) % 1f - 0.5f) * size.maxDimension * 1.4f; val p = c + u.left * side + u * go; drawLine(Salt.crack.copy(alpha = 0.9f * run), p, p + u * (120 * dp * run), 2 * dp, StrokeCap.Round) }
            val far = size.maxDimension; val box = Rect(0f, 0f, size.width, size.height).deflate(14 * dp)
            if (heads.at <= 0f) drawLine(Salt.ink, c - u * far, c + u * far, 3.5f * dp) else { val a = c - u * toEdge(c, -u, box); val b = c + u * toEdge(c, u, box); drawLine(Salt.ink, a + u * (8 * dp), b - u * (8 * dp), 3.5f * dp); head(a, -u, Salt.ink, 24 * dp * heads.at); head(b, u, Salt.ink, 24 * dp * heads.at) }
            fun spot(s: Double) = c + u * ((s - here) * k)
            if (!leap.busy) { for ((s, n, col) in listOf(Triple(0.0, "A", Salt.red), Triple(30.0, "B", Salt.blue))) if (abs(s - here) * k < far) peg(set, spot(s), n, 14 * dp, col); for (s in listOf(10.0, 70.0)) if (abs(s - here) * k < far) peg(set, spot(s), "C", 12 * dp, Salt.sun, Salt.ink)
                flag?.let { f -> if (abs(f - here) * k < far) { flag(spot(f)); val way = if (f >= 15) 1 else -1; if (out.at > 0) { val p = spot(f + way * 10 * out.at); if (out.busy) walker(p, u * way.toFloat(), out.at * 4) else { peg(set, p, "C", 12 * dp, Salt.sun, Salt.ink) } } } } } }
        Column(Modifier.fillMaxSize().padding(bottom = 12.dp), Arrangement.SpaceBetween, Alignment.CenterHorizontally) { Box(Modifier.padding(horizontal = 6.dp)) { Words(say) }
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                if (ended) { Sign(Name(Sort.LINE, 'A', 'B')); Go("Can we move it?", !heads.busy) { onNext() } } else {
                    org.navgurukul.geometry.kit.T(if (leap.busy) "..." else where, sans(18.sp, Salt.glow, FontWeight.Bold))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { val ways = listOf(-1, 1).let { if (u.x < 0) it.reversed() else it }; for ((i, w) in ways.withIndex()) { if (i == 1) Tag("Its end is here", enabled = !leap.busy) { plant() }; Way("Go very far past ${if (w > 0) "B" else "A"}", if (w > 0) deg else (deg + 180) % 360, true, !leap.busy) { jump(w) } } }
                    Go("It never ends", jumps > 0 || gone > 90 || flags > 0) { ended = true; speed = 0f; sounds.good(); heads.to(1f, 900) } } } } } }

/** Beat 4: held by one post the line swings; held by two it does not move at all. */
@Composable
private fun Hold(stage: Stage, deg: Double, onNext: () -> Unit) { val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val dp = LocalDensity.current.density
    var off by remember { mutableDoubleStateOf(if (stage.rng.nextBoolean()) 38.0 else -34.0) }; var held by remember { mutableStateOf(false) }; var swung by remember { mutableDoubleStateOf(0.0) }; var pull by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }; var pulls by remember { mutableIntStateOf(0) }; val ring = rememberGlide(); val first = remember { off }
    // A line has no front: turned by half a turn it is the same line, and goes through B again.
    fun low(x: Double) = ((x + 90) % 180 + 180) % 180 - 90
    fun swing(d: Double) { if (held) return; val was = low(off); off += d; val now = low(off); swung += abs(d); if (swung > 6 && (abs(now) < 1.6 || was * now < 0 && abs(was - now) < 40)) { off -= now; held = true; sounds.thud(); buzz(); ring.set(0f); ring.to(1f, 700) } }
    fun tug() { pulls++; sounds.pop(); ring.set(0f); ring.to(1f, 600) }
    val say = when { held && pulls > 0 -> if (stage.depth <= 1) "It will not move. Two posts hold 'one' line." else "It will not move. Through two 'points' goes one line, and 'only one'."; held -> "Now A and B both hold it. 'Pull' it away."; swung > 12 -> "One post cannot hold it still. Make it go through 'B' too."; else -> "Only A holds the line now. 'Swing' it." }
    Place(say, pad = { if (!held) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally)) { Round("Swing it anticlockwise", true) { swing(low(off).let { if (it < 0 && it > -9) -it else 8.0 }) }; Round("Swing it clockwise", false) { swing(low(off).let { if (it > 0 && it < 9) -it else -8.0 }) } } else if (pulls == 0) Tag("Pull it") { tug() } else Go("Next") { onNext() } }) { size -> val box = Rect(0f, 0f, size.width, size.height).deflate(12 * dp)
        val fit = remember(size) { Fit.of(listOf(P(0, 0), P(30, 0)), box, 74 * dp, deg, 6.4f * dp) }; val a = fit.at(0.0, 0.0); val b = fit.at(30.0, 0.0)
        Canvas(Modifier.fillMaxSize().testTag("hold").semantics { shows(off); contentDescription = if (held) "A line through A and B." else "A line through A only. B is beside it." }.finger(onDown = { pull = if (held) it to it else null; true }, onMove = { p, by -> if (!held) { val q = p - by - a; val r = p - a; if (q.getDistance() > 12 * dp && r.getDistance() > 12 * dp) swing(((dir(r) - dir(q) + 540) % 360) - 180) } else pull = pull?.let { it.first to p } }, onUp = { p, _ -> pull?.let { if ((p - it.first).getDistance() > 22 * dp) tug() }; pull = null })) {
            val u = ray(deg + off); val p = a - u * toEdge(a, -u, box); val q = a + u * toEdge(a, u, box); drawLine(Salt.ink, p + u * (8 * dp), q - u * (8 * dp), 4 * dp, StrokeCap.Round); head(p, -u, Salt.ink, 18 * dp); head(q, u, Salt.ink, 18 * dp)
            if (!held && first != off && swung > 1) drawArc(Salt.sun.copy(alpha = 0.35f), (-deg - first).toFloat(), (first - off).toFloat(), true, a - Offset(46 * dp, 46 * dp), Size(92 * dp, 92 * dp))
            // A pull that goes nowhere: the finger leaves, the line stays.
            pull?.let { (s, e) -> val on = a + u * (s - a).dot(u); if ((e - s).getDistance() > 4 * dp) { thin(on, on + (e - s), Salt.red, 3 * dp, true); head(on + (e - s), (e - s).unit(), Salt.red, 12 * dp) } }
            if (held) for (o in listOf(a, b)) { val e = ring.at; if (e < 1f) drawCircle(Salt.sun.copy(alpha = 1 - e), (16 + 26 * e) * dp, o, style = Stroke(4 * dp)) }
            peg(set, a, "A", 15 * dp, Salt.red, ring = Salt.sun); peg(set, b, "B", 15 * dp, Salt.blue, ring = if (held) Salt.sun else null) } } }
/** The direction of a step on the screen, 0 to 360, anticlockwise from the right. */
internal fun dir(o: Offset): Double { val d = kotlin.math.atan2(-o.y, o.x) * 180.0 / PI; return if (d < 0) d + 360 else d }
