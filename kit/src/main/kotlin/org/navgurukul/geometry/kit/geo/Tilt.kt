package org.navgurukul.geometry.kit.geo

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.navgurukul.geometry.kit.Awake
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * How the phone is held, in degrees. Flat on a table is all zeros. [roll] grows as the right edge goes down, [pitch] as the bottom edge goes down (90 is upright, facing you).
 * [turn] is how far it is turned in its own plane like a steering wheel, clockwise above 0, from −180 to 180; null when it lies too flat for that to mean anything.
 */
data class Tilt(val roll: Double, val pitch: Double, val turn: Double? = null) { companion object {
    /** From the pull of the earth along the screen's own sides: x to the right, y to the top, z out of the glass. */
    fun of(x: Double, y: Double, z: Double): Tilt { val g = sqrt(x * x + y * y + z * z).coerceAtLeast(1e-9); val flat = hypot(x, y) / g
        // The sensor points away from the earth: lying flat it reads z = +9.8, and with the right edge down x is below 0.
        return Tilt(asin((-x / g).coerceIn(-1.0, 1.0)) * 180 / PI, atan2(y, z) * 180 / PI, if (flat < 0.35) null else atan2(-x, y) * 180 / PI) } }
    /** How far the phone was moved between the two, in degrees: the most that any of its three changed. */
    internal infix fun from(o: Tilt): Double { val a = turn; val b = o.turn; fun short(d: Double) = abs(((d % 360) + 540) % 360 - 180)
        return maxOf(abs(roll - o.roll), short(pitch - o.pitch), if (a == null || b == null) 0.0 else short(a - b)) } }

/** Tests and previews put a Tilt here to pretend. */
val LocalTilt = compositionLocalOf<Tilt?> { null }

/**
 * How the phone is held right now, smoothed, or null when it has no sensor: so always give a way with the finger too. Asks for no permission, and rests
 * while the app is out of sight. Read the value inside a draw block or a derived state, not in a big composable: it changes many times a second.
 * Pass the scene's [awake] when frames move it: a scene that rests hears no finger while the phone is tilted, so the tilt itself has to wake it.
 */
@Composable
fun rememberTilt(awake: Awake? = null): State<Tilt?> {
    val pretend = LocalTilt.current; val view = LocalView.current; val context = LocalContext.current; val owner = LocalLifecycleOwner.current
    val out = remember { mutableStateOf<Tilt?>(null) }
    if (awake != null) LaunchedEffect(awake) { var was: Tilt? = null; snapshotFlow { out.value }.collect { now -> val o = was; if (now != null && (o == null || now from o >= 3)) { was = now; if (o != null) awake.stir() } } }
    if (pretend != null) { out.value = pretend; return out }
    DisposableEffect(owner, view) {
        val m = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager; val s = m?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: m?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val ear = object : SensorEventListener { private val calm = Calm(if (s?.type == Sensor.TYPE_GRAVITY) 0.06 else 0.16)
            override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit
            override fun onSensorChanged(e: SensorEvent) { val x = e.values[0].toDouble(); val y = e.values[1].toDouble(); val z = e.values[2].toDouble()
                @Suppress("DEPRECATION") val (u, v) = when (view.display?.rotation) { Surface.ROTATION_90 -> -y to x; Surface.ROTATION_180 -> -x to -y; Surface.ROTATION_270 -> y to -x; else -> x to y }
                calm.next(u, v, z, e.timestamp)?.let { out.value = it } } }
        fun rest() { m?.unregisterListener(ear) }
        val watch = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME && s != null) { rest(); m?.registerListener(ear, s, SensorManager.SENSOR_DELAY_GAME) } else if (e == Lifecycle.Event.ON_PAUSE) rest() }
        owner.lifecycle.addObserver(watch); onDispose { owner.lifecycle.removeObserver(watch); rest() } }
    return out
}
/** Smooths the sensor: [lag] seconds to catch up most of the way. Says nothing while the phone is still, so the screen isn't redrawn for noise. */
internal class Calm(private val lag: Double) { private var g: DoubleArray? = null; private var at = 0L; private var told: DoubleArray? = null
    fun next(x: Double, y: Double, z: Double, nanos: Long): Tilt? { if (x.isNaN() || y.isNaN() || z.isNaN()) return null; val now = g; val k = if (now == null) 1.0 else 1 - exp(-((nanos - at) / 1e9).coerceIn(0.0, 0.5) / lag); at = nanos
        val n = if (now == null) doubleArrayOf(x, y, z) else doubleArrayOf(now[0] + (x - now[0]) * k, now[1] + (y - now[1]) * k, now[2] + (z - now[2]) * k); g = n
        val was = told; if (was != null && (0..2).all { abs(was[it] - n[it]) < 0.03 }) return null; told = n; return Tilt.of(n[0], n[1], n[2]) } }
