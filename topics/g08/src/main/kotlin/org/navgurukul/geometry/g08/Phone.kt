package org.navgurukul.geometry.g08

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Tilt
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// Three turns of the phone. A pane hangs still in the room; an arrow is stuck to the phone. Turn once in each corner, and the phone is upside down: half a turn, whatever the pane.

/** A pointer that lies along one side of a pane, turns through a corner, slides to the next, and so on, always the same way round. [from]: how far it had turned before. */
internal class Turner(val ps: List<P>, val from: Double) { val order = listOf(1, 2, 0); private val sizes = order.map { ps.inside(it) }; var leg by mutableIntStateOf(0); private set; var slide by mutableFloatStateOf(1f); private set; val done get() = leg == 3
    /** Where this corner's turn ends, counted from the very start. */
    val goal get() = from + sizes.take(min(leg + 1, 3)).sum(); val start get() = from + sizes.take(leg).sum()
    val pin: P get() { val now = ps[order[min(leg, 2)]]; return if (leg == 0 || done) now else mix(ps[order[leg - 1]], now, ease(slide).toDouble()) }
    /** Heard that the pointer has turned this far; true when it lies on the next side. */
    fun hear(turned: Double): Boolean { if (done || slide < 1f || turned < goal - 2) return false; leg++; slide = if (done) 1f else 0f; return true }
    fun step(dt: Float, still: Boolean) { if (slide < 1f) slide = if (still) 1f else min(1f, slide + dt / 0.75f) } }

private val SKY = Brush.verticalGradient(listOf(Color(0xFFBFE0F2), Color(0xFFFDF1DC)))

/** A pane as it hangs from its third corner: the middle of its weight comes to rest straight below the thread. So it is seldom level. */
internal fun hung(a: Int, b: Int, longest: Double = 200.0): List<P> { val ps = triangle(a, b, longest); val by = 270 - (centroid(ps) - ps[2]).dir; return ps.map { spin(it, ps[2], by) } }
/** Panes to turn round first, by their two lower corners. Then long thin ones: hung by the blunt corner they are wide, hung by a sharp one they are tall. */
internal val FAT = listOf(45 to 75, 75 to 50, 50 to 70, 65 to 70); internal val LOW = listOf(35 to 20, 20 to 38, 28 to 32); internal val TALL = listOf(125 to 30, 35 to 118, 80 to 76, 40 to 115)
private const val FLAG = 60
/** Three sizes for the corner that [a] and [b] leave: the true one, what the two make together, and one that only looks likely. */
internal fun hidden(a: Int, b: Int): List<Int> { val c = 180 - a - b; return listOf(c, a + b, listOf(c + 20, c - 20, c + 30).first { it != a + b && it in 20..160 }).distinct().sorted() }
/** How far from the middle of a [w] by [h] screen its edge is, straight down in the room, when the phone is turned by [turned]. */
internal fun edge(w: Float, h: Float, turned: Double): Float { val a = turned * PI / 180; return min(w / 2 / abs(sin(a)).coerceAtLeast(1e-3), h / 2 / abs(cos(a)).coerceAtLeast(1e-3)).toFloat() }

/**
 * Depth 1 bets where the arrow ends, depth 2 how far it turns in all. Depth 3 hides two corners: only the third is told, and a dashed arrow is set first where two corners will bring it;
 * on the thin pane the hidden corner is named before anything turns.
 */
@Composable
internal fun PhoneWay(stage: Stage) { val numbers = stage.depth >= 2; val hides = stage.depth >= 3; val first = remember { FAT.random(stage.rng).let { (a, b) -> hung(a, b) } }; var pane by remember { mutableIntStateOf(0) }; var bet by remember { mutableStateOf<String?>(null) }; var bet2 by remember { mutableStateOf<String?>(null) }; var last by remember { mutableStateOf(false) }
    val awake = rememberAwake(); val tilt = rememberTilt(awake); var hold by remember { mutableStateOf(false) }; val unwrap = remember { Unwrap() }; var base by remember { mutableDoubleStateOf(0.0) }; var hand by remember { mutableDoubleStateOf(0.0) }; var dial by remember { mutableDoubleStateOf(0.0) }; var turns by remember { mutableStateOf(Turner(first, 0.0)) }; val sounds = LocalSounds.current; val buzz = rememberBuzz()
    var aim by remember { mutableDoubleStateOf(FLAG.toDouble()) }; var aimed by remember { mutableStateOf(false) }; val flag = Math.round(aim / 5).toInt() * 5; val flagging = hides && bet == null
    val n = whole(turns.ps)
    if (last) { val q = remember { if (hides) Make.share(stage.rng, stage.rng.nextInt(1, 3), words = false) else Make.third(stage.rng, five = stage.depth == 1) }; AskView(stage, q) { stage.done(Keep.turn(n[1], n[2], n[0])) }; return }
    val on = bet != null && (pane == 0 || bet2 != null); fun turned() = if (hold) hand else dial
    rememberFrames(awake = awake) { dt -> turns.step(dt, stage.still); if (on && turns.hear(turned())) { sounds.note(listOf(784.0, 988.0, 1175.0)[(turns.leg - 1) % 3], 260, 0.25f); buzz() } }
    LaunchedEffect(dial, pane, hold) { awake.stir() }
    // The sensor speaks only when the phone moves, so nothing is redrawn while it is held still.
    LaunchedEffect(hold) { if (hold) snapshotFlow { tilt.value?.turn }.collect { now -> if (now != null) { hand = unwrap.hear(now) - base; awake.stir() } } }
    fun begin(b: String) { val now = tilt.value?.turn; bet = b; if (now != null && !stage.moving) { unwrap.hear(now); base = unwrap.total; hand = 0.0; hold = true } }
    fun aimBy(x: Double) { aim = (aim + x).coerceIn(5.0, 180.0); aimed = true }
    val flat by remember { derivedStateOf { hold && tilt.value?.turn == null } }; val astray by remember { derivedStateOf { hold && !turns.done && hand < turns.start - 25 } }
    val seen = min(turns.leg, 3); val two = n[1] + n[2]
    // The corner nobody has been told: on the first pane the two that turn first, on the thin one its widest. Each is told once the arrow has turned through it.
    val wide = n.indices.maxBy { n[it] }; fun told(i: Int) = numbers && (!hides || turns.order.indexOf(i) < seen || (if (pane == 0) i == 0 else i != wide))
    val others = n.filterIndexed { i, _ -> i != wide }
    val say = when { flagging -> "Where will it point after 'two' corners? Set the dashed arrow."; bet == null -> if (numbers) "It turns right in 'each' corner. How far will that be in all?" else "It turns right in 'each' corner. Where will it point at the end?"
        pane == 0 && turns.done -> if (hides) "$two° and the last ${n[0]}° make 'half a turn'." else if (hold) "'Upside down'! Three corners made 'half a turn'." else (if (bet == "Left" || bet == "180°") "As you said! " else "") + "It points the 'other way': half a turn."
        pane == 1 && bet2 == null -> if (hides) "Two corners are ${others[0]}° and ${others[1]}°. How big is the 'hidden' one?" else "Now a long thin pane. Will it turn 'more', 'less', or the same?"
        pane == 1 && turns.done -> if (hides) (if (bet2 == deg(n[wide])) "As you said, '${n[wide]}°'" else "It is '${n[wide]}°'") + ": the three make half a turn." else (if (bet2 == "Same") "The 'same', as you said" else "Exactly the 'same'") + ": half a turn more."
        flat -> "Hold the phone 'up', like a mirror. Then turn it."; astray -> "That is left. Turn it 'right', as a clock's hands go."
        turns.slide < 1f -> "It slides along the side to the next corner."; turns.leg == 0 -> "Turn it right until the arrow lies on the 'next side'."; turns.leg == 1 -> "Again, the 'same way': through this corner too."
        hides && pane == 0 -> if (flag == two) "Just where you said: '$two°'. Now the last corner." else "Two corners made '$two°', not $flag°. Now the last one."; else -> "One corner left. Turn on, the same way." }
    val sum = if (!numbers || seen < 2 || bet == null) "" else turns.order.take(seen).joinToString(" + ") { deg(n[it]) } + " = " + deg(turns.order.take(seen).sumOf { n[it] })
    fun goOn() { if (pane == 0) { pane = 1; turns = Turner((if (hold) LOW else TALL).random(stage.rng).let { (a, b) -> hung(a, b, 220.0) }, 180.0); dial = 180.0 } else last = true }
    val pad: @Composable () -> Unit = { when { flagging -> { Bar { Tab("−20°", says = "Dashed arrow back 20 degrees") { aimBy(-20.0) }; Tab("−5°", says = "Dashed arrow back 5 degrees") { aimBy(-5.0) }; Tab("+5°", says = "Dashed arrow on 5 degrees") { aimBy(5.0) }; Tab("+20°", says = "Dashed arrow on 20 degrees") { aimBy(20.0) } }; Go("That way", aimed) { begin("flag") } }
        bet == null -> Bar { for (b in if (numbers) listOf("90°", "180°", "360°") else listOf("Right", "Up", "Left")) Tab(b, wide = 84.dp) { begin(b) } }
        pane == 1 && bet2 == null -> Bar { for (b in if (hides) hidden(others[0], others[1]).map(::deg) else listOf("More", "Less", "Same")) Tab(b, wide = 84.dp) { bet2 = b } }
        turns.done -> Go("Go on") { goOn() }; !hold -> Tab("Turn it for me") { dial = min(dial + 20, turns.goal) }; else -> {} } }
    val picture = "A pane hanging in a window. Its corners are " + (if (numbers && n.indices.all { told(it) }) "${n[0]}, ${n[1]} and ${n[2]} degrees" else n.indices.joinToString(", ") { if (!numbers) "${"ABC"[it]}" else if (told(it)) "${n[it]} degrees" else "one not told" }) + ". The arrow has turned through $seen of them." + if (hides && pane == 0) " The dashed arrow is set at $flag degrees." else ""
    val mark = if (hides && pane == 0 && !turns.done) flag else null
    // In the hand: everything that belongs to the room is turned back by as much as the phone is turned, so it hangs still and can be read whichever way up the phone is.
    // Only what lies in the circle round the middle can always be seen. The buttons of the room keep just inside the lower edge, wherever that is.
    if (hold) BoxWithConstraints(Modifier.fillMaxSize().background(SKY).wakes(awake), Alignment.Center) { val d = LocalDensity.current.density; val side = minOf(maxWidth, maxHeight); val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val free = on && !turns.done
        Box(Modifier.size(side).graphicsLayer { rotationZ = -(turned()).toFloat() }) { val set = rememberGeo()
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = picture }) { val s = size.width; val u = min(density, s / 360); hanging(turns, View.fit(turns.ps, Rect(s * 0.17f, s * (if (fontScale > 1.15f) 0.49f else 0.44f), s * 0.83f, s * 0.75f), 0f, u * 1.3f), u, set, turned(), n, { told(it) }, numbers, mark, phone = false); if (sum.isNotEmpty()) stamp(set, sum, Offset(s / 2, s * 0.90f), density, ground = Color.White.copy(alpha = 0.75f), size = 17f) }
            Column(Modifier.fillMaxWidth().padding(top = side * 0.09f, start = side * 0.18f, end = side * 0.18f), horizontalAlignment = Alignment.CenterHorizontally) { Say(say, style = sans(17.sp, Hue.ink, FontWeight.SemiBold, TextAlign.Center), glow = Hue.ruby) } }
        if (!free) Box(Modifier.fillMaxWidth().graphicsLayer { val a = turned(); val far = (edge(w, h, a) - 46 * d).coerceIn(150 * d, side.toPx() / 2 + 40 * d); val down = ray(-90 + a); rotationZ = -a.toFloat(); translationX = down.x * far; translationY = down.y * far }, Alignment.Center) { pad() }
        else Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)) { Tab("Use a finger") { dial = turned().coerceIn(turns.start, turns.goal); hold = false } } }
    else Floor(say, SKY, high = if (numbers) TWO else ONE, pad = { if (sum.isNotEmpty()) Sum(sum); pad() }) { val d = LocalDensity.current.density; val set = rememberGeo(); val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(w, h, turns) { View.fit(turns.ps, Rect(76 * d, 60 * d, w - 76 * d, h - 82 * d), 0f, d * 1.9f) }; val grab = remember { doubleArrayOf(0.0) }; val held = remember { booleanArrayOf(false) }
        fun at(p: Offset) = (p - v.at(turns.pin)).let { atan2(it.y, it.x) * 180 / PI }
        Canvas(Modifier.fillMaxSize().testTag("dial").wakes(awake).semantics { contentDescription = picture }.finger(onDown = { p -> held[0] = flagging || on && !turns.done; grab[0] = at(p); held[0] }, onMove = { p, _ -> val now = at(p); val by = norm(now - grab[0] + 180) - 180; grab[0] = now; if (flagging) { if ((p - v.at(turns.pin)).getDistance() > 16 * d) aimBy(by) } else if (held[0] && turns.slide == 1f && !turns.done && (p - v.at(turns.pin)).getDistance() > 16 * d) dial = (dial + by).coerceIn(turns.start, turns.goal) })) { hanging(turns, v, d, set, turned(), n, { told(it) }, numbers, mark, phone = true) }
        if (on && !turns.done) QuietSpot("The arrow", v.at(turns.pin)) { dial = min(dial + 20, turns.goal) } } }

/** The pane on its thread, the half ring that fills with the three corners, and the arrow, turned [turned] degrees to the right since the start. At first it lies along the pane's lower side. */
private fun DrawScope.hanging(w: Turner, v: View, u: Float, set: GeoSetter, turned: Double, n: List<Int>, told: (Int) -> Boolean, numbers: Boolean, flag: Int?, phone: Boolean) { val ps = w.ps; val top = v.at(ps[2]); val lies = (ps[1] - ps[0]).dir
    if (phone) { drawRect(Hue.cord.copy(alpha = 0.55f), Offset.Zero, Size(size.width, 13 * u)); drawRect(Hue.cord, Offset(0f, 11 * u), Size(size.width, 3 * u)); drawLine(Hue.cord, Offset(top.x, 12 * u), top, 2 * u) } else { drawLine(Hue.cord, Offset(top.x, top.y - 15 * u), top, 2 * u); drawCircle(Hue.cord, 3 * u, Offset(top.x, top.y - 15 * u)) }; drawCircle(Hue.cord, 3.5f * u, top, style = Stroke(2 * u))
    pane(ps, v, u, corners = Tint.ABC); val pin = v.at(w.pin); val r = (if (phone) 46 else 36) * u; var from = w.from; for (k in 0..2) { val i = w.order[k]; val a = ps.inside(i); val got = (turned - from).coerceIn(0.0, a); if (got > 0.2 && k <= w.leg) { val s = lies - from; drawPath(wedge(pin, s, -got, r), Tint.ABC[i].glass.copy(alpha = 0.92f)); drawArc(Tint.ABC[i].deep, -s.toFloat(), got.toFloat(), true, pin - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(1.4f * u)) }; from += a }
    if (w.from <= turned) drawLine(Hue.ink.copy(alpha = 0.4f), pin - ray(lies - w.from) * (54 * u), pin + ray(lies - w.from) * (54 * u), 1.4f * u)
    if (phone) rotate(turned.toFloat(), pin) { val w1 = 74 * u; val h1 = 138 * u; val o = Offset(pin.x - w1 / 2, pin.y - h1 / 2); drawRoundRect(Color.White.copy(alpha = 0.12f), o, Size(w1, h1), CornerRadius(12 * u)); drawRoundRect(Hue.lead, o, Size(w1, h1), CornerRadius(12 * u), style = Stroke(3 * u)); drawCircle(Hue.lead, 3 * u, Offset(pin.x, o.y + 9 * u)); drawLine(Hue.lead, Offset(pin.x - 11 * u, o.y + h1 - 8 * u), Offset(pin.x + 11 * u, o.y + h1 - 8 * u), 3 * u) }
    // Where someone says two corners will bring it.
    if (flag != null) { val a = lies - w.from; val far = (if (phone) 74 else 60) * u; val to = ray(a - flag); drawArc(Hue.leaf, -a.toFloat(), flag.toFloat(), false, pin - Offset(far, far), Size(2 * far, 2 * far), style = Stroke(1.6f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4 * u, 4 * u)))); pencil(pin, pin + to * (far + 10 * u), u, Hue.leaf, 3.4f); arrowTo(pin + to * (far + 8 * u), pin + to * (far + 24 * u), u * 1.2f, Hue.leaf, 3.4f); val tag = pin + ray(a - flag / 2.0) * (far + 4 * u); stamp(set, deg(flag), Offset(tag.x.coerceIn(24 * u, size.width - 24 * u), tag.y), u, Hue.leaf, size = 15f) }
    val l = (if (phone) 60 else 48) * u; val way = ray(lies - turned); drawLine(Color.White, pin - way * l, pin + way * (l - 6 * u), 9 * u); arrowTo(pin - way * l, pin + way * (l + 8 * u), u * 1.35f, Hue.ruby, 4f)
    if (numbers) for (i in 0..2) { val a = ps.inside(i); val mid = ray((ps[(i + 1) % 3] - ps[i]).dir + a / 2); stamp(set, if (told(i)) deg(n[i]) else "?", v.at(ps[i]) + if (near(v.at(ps[i]), pin, 40 * u)) mid * seat(a, 16 * u, 42 * u, 66 * u) else mid * (-24 * u), u, if (told(i)) Hue.ink else Hue.ruby, size = 15f) }
    tip(pin, u) }
