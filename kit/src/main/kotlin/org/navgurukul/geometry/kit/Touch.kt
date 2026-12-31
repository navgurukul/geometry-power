package org.navgurukul.geometry.kit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Always the newest version of a function handed to a long-running loop. Compose's rememberUpdatedState keeps the OLD one when it is
 * given ::someLocalFun, because two references to the same function count as equal, and the loop then plays by out-of-date rules.
 */
class Latest<F>(var f: F)
@Composable fun <F> latest(f: F): Latest<F> = remember { Latest(f) }.also { it.f = f }

/**
 * Lets a scene rest: idle motion stops [rest] seconds after the last touch, and starts again at the next one, so a phone left on
 * a table is not drawing for ever. Put Modifier.wakes(awake) on the scene, pass it to [rememberFrames], and call [stir] when
 * something starts moving by itself. Any button or [Spot] of the kit wakes it too, wherever it stands.
 */
class Awake(private val rest: Float = 12f) {
    var asleep by mutableStateOf(false); private set
    private var left = rest
    fun stir() { left = rest; asleep = false }
    internal fun pass(dt: Float) { left -= dt; if (left <= 0f) asleep = true }
}
@Composable fun rememberAwake(rest: Float = 12f): Awake = remember { Awake(rest) }.also { a -> val n = presses; LaunchedEffect(a, n) { a.stir() } }
/** Counts presses of the kit's buttons, so that a sleeping scene hears a button that stands outside it. */
internal var presses by mutableIntStateOf(0)
internal fun heard(go: () -> Unit): () -> Unit = { presses++; go() }
fun Modifier.wakes(a: Awake): Modifier = pointerInput(a) { awaitPointerEventScope { while (true) { awaitPointerEvent(PointerEventPass.Initial); a.stir() } } }

/**
 * Seconds since this opened, ticking once a frame while [on]. Move your scene in [step], which gets the seconds since the
 * last frame; read the time only while drawing. Never move things inside a draw block: frames can be skipped.
 */
@Composable
fun rememberFrames(on: Boolean = true, awake: Awake? = null, step: (Float) -> Unit = {}): State<Float> {
    val t = remember { mutableFloatStateOf(0f) }; val now = latest(step)
    val run = on && awake?.asleep != true
    LaunchedEffect(run) { if (!run) return@LaunchedEffect
        var last = 0L
        while (true) withFrameNanos { n -> val dt = if (last == 0L) 0f else ((n - last) / 1e9f).coerceIn(0f, 0.05f); last = n; awake?.pass(dt); now.f(dt); t.floatValue += dt } }
    return t
}

/**
 * One finger, followed from its first pixel. [onDown] says whether this touch is ours (false lets others have it).
 * [onUp] gets tapped = true when the finger hardly moved. Give the same action a tap way in as well: see [Spot].
 * It ends early, as no tap, when a second finger makes it a `grip` of two around this one.
 * When new words push the scene along under a finger that rests, nothing is told: only the finger's own movement counts, and `by` is that movement.
 * Has the scene several steps? Use [fingerFor].
 */
fun Modifier.finger(onDown: (Offset) -> Boolean, onMove: (at: Offset, by: Offset) -> Unit = { _, _ -> }, onUp: (at: Offset, tapped: Boolean) -> Unit = { _, _ -> }): Modifier = fingerFor(Unit, onDown, onMove, onUp)

/**
 * [finger] for a scene with steps. When [step] changes while a finger is down, that stroke ends there ([onUp], no tap) and what is left of it does nothing,
 * so one long pull cannot do the next step as well.
 */
fun Modifier.fingerFor(step: Any?, onDown: (Offset) -> Boolean, onMove: (at: Offset, by: Offset) -> Unit = { _, _ -> }, onUp: (at: Offset, tapped: Boolean) -> Unit = { _, _ -> }): Modifier = composed {
    val down = latest(onDown); val move = latest(onMove); val up = latest(onUp); val slop = LocalViewConfiguration.current.touchSlop; val now = latest { step }; val place = remember { Place() }
    // Near the sides of the screen Android would take a drag for its own "back".
    systemGestureExclusion().onPlaced { place.at = it }.pointerInput(Unit) { awaitEachGesture {
        val first = awaitFirstDown(); if (!down.f(first.position)) return@awaitEachGesture
        first.consume(); var at = first.position; var far = 0f; var taken = false; var held = true; var was = place.onScreen(at); var stood = place.onScreen(Offset.Zero); var rest: Offset? = null; val began = now.f(); val home = stood; val from = was // measured on the screen: new words may push the scene along under a resting finger
        while (true) { val c = awaitPointerEvent().changes.firstOrNull { it.id == first.id }; held = c?.pressed == true; if (c == null) break
            taken = c.isConsumed || now.f() != began; if (!held || taken) break
            val on = place.onScreen(c.position); far = maxOf(far, (on - from).getDistance())
            // The scene has slid: until the finger itself has clearly moved on from where it was, it is resting.
            val stands = place.onScreen(Offset.Zero); if (stands != stood) { stood = stands; if (rest == null) rest = was }
            val still = rest; if (still != null && (on - still).getDistance() < slop / 3) { c.consume(); continue }
            val by = if (still == null) c.position - at else place.back(on) - place.back(was); rest = null
            if (by != Offset.Zero) { at = c.position; was = on; move.f(at, by); c.consume() } }
        up.f(at, !taken && far < slop)
        onSlip?.let { tell -> val along = (place.onScreen(Offset.Zero) - home).getDistance(); if (along > 0f) tell(along) }
        if (held && now.f() != began) while (true) { // a finger already lifted has nothing left of its stroke: waiting for it would swallow the next touch
            val c = awaitPointerEvent().changes.firstOrNull { it.id == first.id } ?: break; if (!c.pressed) break; c.consume() } } }
}
/** For the bench: hears how many pixels a scene moved on the screen while a finger was on it, because what it aims at then slides away. */
var onSlip: ((Float) -> Unit)? = null
private class Place { var at: LayoutCoordinates? = null; private val here get() = at?.takeIf { it.isAttached }
    fun onScreen(p: Offset) = here?.localToRoot(p) ?: p
    fun back(p: Offset) = here?.let { it.localPositionOf(it.findRootCoordinates(), p) } ?: p }

/** An invisible place to tap over something drawn on a Canvas, centred at [at] pixels, that screen readers and tests can find by [says]. */
@Composable
fun Spot(says: String, at: Offset, size: Dp = 48.dp, enabled: Boolean = true, onTap: () -> Unit) =
    Box(Modifier.offset { val h = size.toPx() / 2; IntOffset((at.x - h).roundToInt(), (at.y - h).roundToInt()) }.size(size).semantics { contentDescription = says }
        .clickable(remember { MutableInteractionSource() }, null, enabled = enabled, onClick = heard(onTap)))

/** A [Spot] that only screen readers and tests can press. Fingers pass through it to whatever lies below, so a drag over a dial or a ring may start on it; what lies below must hear a finger's tap itself. */
@Composable
fun QuietSpot(says: String, at: Offset, size: Dp = 48.dp, enabled: Boolean = true, onTap: () -> Unit) { val go = latest(onTap)
    Box(Modifier.offset { val h = size.toPx() / 2; IntOffset((at.x - h).roundToInt(), (at.y - h).roundToInt()) }.size(size).semantics { contentDescription = says; onClick { heard(go.f)(); true }; if (!enabled) disabled() }) }
