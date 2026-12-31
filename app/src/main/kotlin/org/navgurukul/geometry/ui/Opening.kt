package org.navgurukul.geometry.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.navgurukul.geometry.Beat
import org.navgurukul.geometry.Brain
import org.navgurukul.geometry.Groups
import org.navgurukul.geometry.Halves
import org.navgurukul.geometry.Keys
import org.navgurukul.geometry.Why
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.geo.traits
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Hand
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.EllaSays
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Nib
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.SOFT
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.arrows
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.hatch
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.geo.ticks
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** The first five minutes: play, not a tour. Each screen has one thing to do, says little, and quietly teaches the phone something true about this person. */
@Composable
internal fun Opening(brain: Brain) = key(brain.beat) { when (brain.beat) {
    Beat.KEYS -> TurnTheKeys(brain); Beat.GROUPS -> TwoGroups(brain); Beat.HALVES -> CutInHalf(brain); Beat.LIKES -> YourWorld(brain); Beat.THERE -> There(brain); Beat.WHY -> WhyHere(brain); Beat.BEFORE -> Before(brain) } }

/** The same quiet way past every screen, always in this corner. Before any word has been said it is only an arrow. */
@Composable
private fun Skip(brain: Brain, words: Boolean = true, onClick: () -> Unit = brain::onward) = Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), Arrangement.End) {
    Press(onClick, Modifier.size(if (words) 68.dp else 48.dp, 48.dp).semantics { contentDescription = "Skip" }, color = if (words) Ella.white else Ella.white.copy(alpha = 0.14f), shape = RoundedCornerShape(24.dp), border = if (words) Ella.hairline else null) {
        if (words) T("Skip", sans(15.sp, Soft, FontWeight.SemiBold)) else Canvas(Modifier.size(18.dp)) { val w = size.width; drawPath(Path().apply { moveTo(w * 0.35f, w * 0.15f); lineTo(w * 0.7f, w * 0.5f); lineTo(w * 0.35f, w * 0.85f) }, Ella.white, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } } }

/** Ella's line on top, one thing to do in the middle, the way on at the bottom. */
@Composable
private fun Screen(brain: Brain, say: String, mood: EllaMood = EllaMood.HAPPY, hop: Any? = null, skip: () -> Unit = brain::onward, scrolls: Boolean = false, pad: @Composable ColumnScope.() -> Unit = {}, content: @Composable BoxScope.() -> Unit) = Column(Modifier.fillMaxSize()) {
    Skip(brain, onClick = skip)
    // Room for two lines at all times, so what lies below never jumps when the words change.
    EllaSays(say, Modifier.padding(horizontal = 16.dp).heightIn(min = (30 + 40 * LocalDensity.current.fontScale).dp), mood, 64.dp, hop)
    Box(Modifier.weight(1f).fillMaxWidth().then(if (scrolls) Modifier.fades().verticalScroll(rememberScrollState()) else Modifier).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = if (scrolls) 22.dp else 12.dp), content = content)
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp), Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) }

/** A place on a drawing that a screen reader (and a test) can find and press, while fingers go through to the drawing itself. */
@Composable
private fun Told(says: String, at: Offset, size: Dp = 56.dp, act: String = "Move", onTap: () -> Unit) =
    Box(Modifier.offset { val h = size.toPx() / 2; IntOffset((at.x - h).roundToInt(), (at.y - h).roundToInt()) }.size(size).semantics { contentDescription = says; role = Role.Button; onClick(act) { onTap(); true } })

// ---- One: three keys ----

internal val DOOR = Color(0xFF6B2FA8)
private val DEEP = Color(0xFF2A1442)

/** A key lying along x, its middle at 0, 100 long. The teeth hang on one side only, so only one way round fits. Each has another head and other teeth. */
private fun keyShape(n: Int, u: Float): Path { fun box(x: Float, y: Float, w: Float, h: Float) = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(x * u, y * u, (x + w) * u, (y + h) * u, CornerRadius(1.6f * u))) }
    fun ring(x: Float, r: Float) = Path().apply { addOval(Rect(Offset(x * u, 0f), r * u)) }
    fun poly(x: Float, r: Float, k: Int, from: Double) = Path().apply { for (i in 0 until k) { val a = Math.toRadians(from + 360.0 * i / k); val p = Offset((x + r * cos(a).toFloat()) * u, r * sin(a).toFloat() * u); if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; close() }
    var p = when (n) { 0 -> ring(-31f, 19f); 1 -> poly(-29f, 24f, 3, 180.0); else -> poly(-31f, 21f, 6, 30.0) }
    fun add(o: Path) { p = Path().apply { op(p, o, PathOperation.Union) } }
    add(box(-16f, -5f, 66f, 10f))
    when (n) { 0 -> { add(box(26f, 0f, 8f, 17f)); add(box(39f, 0f, 11f, 22f)) } 1 -> { add(box(18f, 0f, 8f, 22f)); add(box(30f, 0f, 7f, 14f)); add(box(41f, 0f, 9f, 19f)) } else -> { add(box(22f, 0f, 14f, 15f)); add(box(42f, 0f, 8f, 24f)) } }
    val hole = when (n) { 0 -> ring(-32f, 7.5f); 1 -> ring(-34f, 6f); else -> ring(-32f, 8f) }
    return Path().apply { op(p, hole, PathOperation.Difference) } }

@Composable
private fun TurnTheKeys(brain: Brain) {
    val still = LocalStill.current; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val scope = rememberCoroutineScope()
    val turns = remember { Keys.turns(brain.rng) }; val holes = remember { Keys.holes(brain.rng) }
    var off by remember { mutableFloatStateOf(turns[0].toFloat()) }; val arrive = remember { Animatable(if (still) 1f else 0f) }; val door = remember { Animatable(0f) }
    var n by remember { mutableIntStateOf(0) }; var fits by remember { mutableIntStateOf(0) }; var held by remember { mutableStateOf(false) }; var touched by remember { mutableStateOf(false) }; val near = with(LocalDensity.current) { 14.dp.toPx() }
    val trail = remember { ArrayList<Triple<Number, Number, Number>>() }; var wait by remember { mutableFloatStateOf(2.5f) }; val awake = rememberAwake(15f)
    val thought = remember { ArrayList<Long>() }; val short = remember { ArrayList<Boolean>() }; val path = remember { arrayOf(Keys.Path(turns[0], System.currentTimeMillis())) }
    LaunchedEffect(Unit) { if (!still) arrive.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }

    fun home() { fits = n + 1; thought += path[0].thought(System.currentTimeMillis()); short += path[0].shortWay ?: true; sounds.thud(); sounds.note(listOf(392.0, 493.9, 587.3)[n], 320, 0.22f); buzz()
        scope.launch { val end = (off / 360).roundToInt() * 360f; if (still) off = end else animate(off, end, animationSpec = spring(stiffness = Spring.StiffnessMedium)) { v, _ -> off = v }; delay(if (still) 200 else 750)
            if (n < 2) { n++; held = false; path[0] = Keys.Path(turns[n], System.currentTimeMillis()); off = turns[n].toFloat(); if (!still) { arrive.snapTo(0f); arrive.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) } }
            else { if (still) door.snapTo(1f) else door.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) } } }
    /** [by] degrees anticlockwise. */
    fun turn(by: Float, near: Double = Keys.CATCH) { if (fits > n) return; touched = true; path[0].turned(by.toDouble(), System.currentTimeMillis()); off += by; if (abs(Keys.off(off.toDouble())) <= near) home() }

    if (door.value > 0f) Hello(brain, turns, thought, short)
    if (door.value < 1f) Box(Modifier.fillMaxSize().graphicsLayer { transformOrigin = TransformOrigin(0f, 0.5f); rotationY = -88f * door.value; cameraDistance = 18f }) {
        val ghost = rememberFrames(on = !still && !touched, awake = awake)
        /** A finger that let go lost or stuck, with far to go, is shown the turn again. One that was getting there is left alone. */
        fun nudge(wide: Float) { if (fits > n || abs(Keys.off(off.toDouble())) < 25) return; val h = Hand.read(trail, wide.toDouble()); if (h.chance(Drag.AIMING) < 0.5) { wait = ghost.value + 0.8f; touched = false; awake.stir() } }
        var wide by remember { mutableFloatStateOf(320f) }
        val bolts = List(3) { animateFloatAsState(if (fits > it) 1f else 0f, tween(420, easing = FastOutSlowInEasing), label = "bolt") }
        val shapes = remember { HashMap<Pair<Int, Float>, Path>() }; var middle by remember { mutableStateOf(Offset.Zero) }
        val away = Keys.off(off.toDouble()).roundToInt()
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "A key lying over its keyhole, turned ${abs(away)}° ${if (away > 0) "too far left" else "too far right"}"
            customActions = listOf(CustomAccessibilityAction("Turn left") { turn(15f, 9.0); true }, CustomAccessibilityAction("Turn right") { turn(-15f, 9.0); true }) }
            .finger(onDown = { p -> held = fits <= n; trail.clear(); trail += Triple(System.currentTimeMillis(), p.x, p.y); held }, onMove = { at, by -> trail += Triple(System.currentTimeMillis(), at.x, at.y); val a = at - by - middle; val b = at - middle
                if (held && min(a.getDistance(), b.getDistance()) > near) turn(-Keys.off(Math.toDegrees((atan2(b.y, b.x) - atan2(a.y, a.x)).toDouble())).toFloat()) },
                onUp = { at, tapped -> held = false; if (!tapped) nudge(wide); if (tapped && fits <= n) { // The tip of the key swings to where the finger pointed.
                    val to = at - middle; val want = -Math.toDegrees(atan2(to.y, to.x).toDouble()) - holes[n]; val by = Keys.off(want - off); val close = abs(Keys.off(want)) < 14; val goal = (off + by).toFloat(); touched = true
                    scope.launch { if (!still) animate(off, goal, animationSpec = tween(260, easing = FastOutSlowInEasing)) { v, _ -> if (!held) off = v } else off = goal; path[0].turned(by, System.currentTimeMillis()); if (close && fits <= n) home() } } })) {
            val c = Offset(size.width / 2, size.height * 0.47f); middle = c; wide = size.width; val r = min(size.width * 0.41f, size.height * 0.3f); val u = r * 1.56f / 100
            wood(c, r, bolts.map { it.value })
            drawCircle(Color.Black.copy(alpha = 0.18f), r + 6.dp.toPx(), c + Offset(0f, 5.dp.toPx())); drawCircle(Color(0xFFF4ECFC), r + 6.dp.toPx(), c); drawCircle(Color(0xFFE0CFF3), r - 4.dp.toPx(), c, style = Stroke(2.dp.toPx()))
            for (a in 0..3) { val s = c + Offset(cos(0.785f + a * 1.571f), sin(0.785f + a * 1.571f)) * (r * 0.93f); drawCircle(Color(0xFFC9AEE8), 3.5.dp.toPx(), s) }
            val shape = shapes.getOrPut(n to u) { keyShape(n, u) }; val hole = holes[n].toFloat()
            withTransform({ translate(c.x, c.y); rotate(-hole, Offset.Zero) }) { drawPath(shape, DEEP, style = Stroke(5.dp.toPx(), join = StrokeJoin.Round)); drawPath(shape, DEEP) }
            val lift = if (fits > n) 0f else 1f; val grow = 1f + 0.35f * (1 - arrive.value)
            fun key(shift: Offset, paint: DrawScope.() -> Unit) = withTransform({ translate(c.x + shift.x, c.y + shift.y); rotate(-(hole + off), Offset.Zero); scale(grow, grow, Offset.Zero) }) { paint() }
            if (lift > 0) key(Offset(3.dp.toPx(), 7.dp.toPx())) { drawPath(shape, DEEP.copy(alpha = 0.22f * arrive.value)) }
            key(Offset.Zero) { drawPath(shape, Ella.sun.copy(alpha = arrive.value)); drawPath(shape, Color(0xFFC98600).copy(alpha = arrive.value), style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
                drawLine(Color.White.copy(alpha = 0.55f * arrive.value), Offset(-10 * u, -1.8f * u), Offset(44 * u, -1.8f * u), 2.dp.toPx(), StrokeCap.Round) }
            // A ghost of a finger shows the turn, once someone has waited.
            val t = ghost.value - wait; if (!touched && t > 0 && t < 11) { val k = (t % 2.6f) / 2f; if (k < 1f) { val a = Math.toRadians((hole + off * (1 - FastOutSlowInEasing.transform(k) * 0.9f)).toDouble()); val p = c + Offset(cos(a).toFloat(), -sin(a).toFloat()) * (44 * u)
                val fade = min(1f, min(k, 1 - k) * 6); drawCircle(Ella.pink.copy(alpha = 0.25f * fade), 25.dp.toPx(), p); drawCircle(Color.White.copy(alpha = 0.92f * fade), 17.dp.toPx(), p); drawCircle(Ella.pink.copy(alpha = fade), 17.dp.toPx(), p, style = Stroke(2.5.dp.toPx())) } }
        }
        Skip(brain, words = false) { if (thought.isNotEmpty()) brain.turnedKeys(turns, thought, short); brain.onward() }
    }
}
/** The door: a fan window over the lock that grows lighter, and below it three bolts. Each key draws one back out of the wall. [out] = 1 once it is back. */
private fun DrawScope.wood(c: Offset, r: Float, out: List<Float>) { drawRect(DOOR); val d = density; val m = 22 * d; val gap = r + 30 * d; val pale = Color.White.copy(alpha = 0.07f); val dark = Color.Black.copy(alpha = 0.13f)
    val top = m * 2.6f; val sill = c.y - gap; val fan = min(sill - top, size.width * 0.36f)
    if (fan > 34 * d) { val o = Offset(c.x, sill); val lit = out.sum() / 3; val box = Offset(o.x - fan, o.y - fan); val all = Size(fan * 2, fan * 2)
        for (k in 0..4) drawArc(Ella.sun.copy(alpha = 0.16f + 0.7f * (out.getOrElse(k / 2) { 0f } * 0.4f + lit * 0.6f)), 180f + 36 * k + 1.6f, 32.8f, true, box, all)
        drawCircle(DOOR, fan * 0.3f, o); drawArc(Color(0xFF4C1D80), 180f, 180f, false, box, all, style = Stroke(5 * d)); drawLine(Color(0xFF4C1D80), Offset(o.x - fan - 8 * d, o.y), Offset(o.x + fan + 8 * d, o.y), 6 * d, StrokeCap.Round) }
    val low = Rect(m, c.y + gap, size.width - m, size.height - m); if (low.height < 40 * d) return
    drawRoundRect(dark, low.topLeft, low.size, CornerRadius(18 * d)); drawRoundRect(pale, low.topLeft + Offset(0f, 4 * d), low.size, CornerRadius(18 * d), style = Stroke(3 * d))
    val gapY = min(50 * d, low.height / 3.2f); val h = gapY * 0.42f; val steel = Color(0xFFD9C4F0); val plate = Color(0xFF4C1D80)
    for (i in 0..2) { val y = low.center.y + (i - 1) * gapY; val x = size.width * 0.5f - 46 * d * out[i]
        drawRoundRect(plate, Offset(size.width - 16 * d, y - h * 0.85f), Size(30 * d, h * 1.7f), CornerRadius(5 * d)); drawRoundRect(Color.Black.copy(alpha = 0.35f), Offset(size.width - 9 * d, y - h / 2), Size(30 * d, h), CornerRadius(3 * d))
        drawRoundRect(Color.Black.copy(alpha = 0.2f), Offset(x, y - h / 2 + 3 * d), Size(size.width * 0.5f + 4 * d, h), CornerRadius(h / 2)); drawRoundRect(steel, Offset(x, y - h / 2), Size(size.width * 0.5f + 4 * d, h), CornerRadius(h / 2))
        drawLine(Color.White.copy(alpha = 0.6f), Offset(x + h / 2, y - h * 0.22f), Offset(x + size.width * 0.5f - h / 2, y - h * 0.22f), 1.5f * d, StrokeCap.Round); drawCircle(Color(0xFFB08FD6), h * 0.72f, Offset(x + h, y)); drawCircle(steel, h * 0.45f, Offset(x + h, y))
        for (q in listOf(0.64f, 0.82f)) drawRoundRect(plate, Offset(size.width * q, y - h * 0.8f), Size(12 * d, h * 1.6f), CornerRadius(3 * d)) } }

@Composable
private fun Hello(brain: Brain, turns: List<Double>, thought: List<Long>, short: List<Boolean>) = Box(Modifier.fillMaxSize()) {
    Canvas(Modifier.fillMaxSize()) { drawRect(Ella.bg); val c = Offset(size.width / 2, size.height * 0.36f); for (i in 3 downTo 1) drawCircle(Ella.sun.copy(alpha = 0.09f), size.width * 0.2f * i, c) }
    Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.spacedBy(20.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        org.navgurukul.geometry.kit.Ella(Modifier.size(168.dp, 92.dp), EllaMood.CHEER)
        T("I'm Ella. Come in!", display(32.sp, Ella.purpleDark))
        Say(if (short.size == 3 && short.all { it }) "You turned every key the 'short way'. That is geometry already." else "Three keys, three 'turns'. That is geometry already.", style = sans(19.sp, weight = FontWeight.SemiBold, align = TextAlign.Center))
        MainButton("Go on", { brain.turnedKeys(turns, thought, short); brain.onward() }, Modifier.padding(top = 8.dp)) } }

// ---- Two: two groups ----

private val CALLED = listOf("small triangle, turned", "small level triangle", "long thin triangle", "long rectangle", "small kite, turned", "big diamond, turned")

/** Lays shapes in rows, as they come, within [w]. All in dp, middle points. */
private fun rows(which: List<Int>, w: Float, gap: Float, g: Float): List<Pair<Int, Offset>> { val out = ArrayList<Pair<Int, Offset>>(); var y = 0f; var row = ArrayList<Int>()
    fun box(i: Int) = Groups.shapes[i].map { it * g.toDouble() }.let { Span.of(it) }
    fun wide(r: List<Int>) = r.sumOf { box(it).w }.toFloat() + gap * (r.size - 1)
    fun flush() { if (row.isEmpty()) return; val h = row.maxOf { box(it).h }.toFloat(); var x = (w - wide(row)) / 2; for (i in row) { val b = box(i).w.toFloat(); out += i to Offset(x + b / 2, y + h / 2); x += b + gap }; y += h + gap; row = ArrayList() }
    for (i in which) { if (row.isNotEmpty() && wide(row + i) > w) flush(); row.add(i) }; flush(); return out }
private fun tall(ps: List<Pair<Int, Offset>>, g: Float) = ps.maxOfOrNull { (i, o) -> o.y + Span.of(Groups.shapes[i]).h.toFloat() * g / 2 } ?: 0f

@Composable
private fun TwoGroups(brain: Brain) {
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val d = LocalDensity.current.density; val still = LocalStill.current
    /** 0 loose, 1 the left tray, 2 the right one. */
    val tray = remember { mutableStateListOf(0, 0, 0, 0, 0, 0) }; val order = remember { mutableStateListOf(0, 3, 1, 4, 5, 2) }; val seen = remember { mutableStateListOf<Groups.Rule?>() }
    var read by remember { mutableStateOf<Groups.Reading?>(null) }; var held by remember { mutableIntStateOf(-1) }; var at by remember { mutableStateOf(Offset.Zero) }
    val all = tray.none { it == 0 }; val two = all && 1 in tray && 2 in tray
    fun put(i: Int, t: Int) { if (tray[i] != t) { tray[i] = t; order.remove(i); order.add(i); sounds.pop(); buzz() } }
    fun next(i: Int) { if (read == null) put(i, when (tray[i]) { 0 -> 1; 1 -> 2; else -> 1 }) }
    val before = seen.getOrNull(seen.size - 2)
    fun finish() { brain.grouped(seen.filterNotNull().distinct()); brain.onward() }
    val say = read.let { r -> when { r != null -> r.says(before); seen.isEmpty() -> "Make 'two groups'. Any way you like."; seen.last()?.looks == true -> "Now another way. Maybe look at the 'corners', or the 'sides'."; else -> "Same shapes. Is there 'another way'?" } }
    Screen(brain, say, if (read != null) EllaMood.PROUD else EllaMood.CURIOUS, hop = read, skip = ::finish, pad = {
        if (read == null) MainButton("That's my way", { val r = Groups.read(tray.map { it == 1 }); read = r; seen += r.rule; sounds.good() }, enabled = two)
        else if (seen.size < 2) MainButton("Find another way", { read = null; for (i in 0..5) tray[i] = 0; order.clear(); order.addAll(listOf(2, 5, 1, 0, 3, 4)) })
        else Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { if (seen.size < 4) QuietButton("One more way", { read = null; for (i in 0..5) tray[i] = 0 }); MainButton("Go on", ::finish) } }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val w = maxWidth.value; val h = maxHeight.value; val tw = (w - 12) / 2; val g = if (h > 480) 1.22f else 1.05f; val full by animateFloatAsState(if (all) 1f else 0f, if (still) androidx.compose.animation.core.snap() else tween(420, easing = FastOutSlowInEasing), label = "trays"); val th = min(262f, h * 0.55f) + full * h * 0.2f; val ty = (h - th) * (1 - full * 0.5f)
            // Once every shape has its place, all of them grow by the same amount, as far as the fuller tray allows.
            val room = min(262f, h * 0.55f) + h * 0.2f - 24
            val most = remember(all, order.toList(), tray.toList(), w, h) { if (!all) g else generateSequence(2.1f) { it - 0.05f }.first { k -> k <= g || (1..2).all { t -> val ins = rows(order.filter { tray[it] == t }, tw - 18, 14f, k); tall(ins, k) < room && ins.all { (i, o) -> val b = Span.of(Groups.shapes[i]).w.toFloat() * k / 2; o.x - b >= 0 && o.x + b <= tw - 18 } } } }
            val gt by animateFloatAsState(most, if (still) androidx.compose.animation.core.snap() else tween(420, easing = FastOutSlowInEasing), label = "grow"); val big = if (all) maxOf(g, gt) else g
            val spots = HashMap<Int, Offset>(); val loose = rows(order.filter { tray[it] == 0 }, w - 24, 20f, g); val drop = (ty - 12 - tall(loose, g)) / 2; loose.forEach { (i, o) -> spots[i] = o + Offset(12f, drop) }
            for (t in 1..2) { val inside = rows(order.filter { tray[it] == t }, tw - 18, if (all) 14f else 11f, big); val top = ty + (th - tall(inside, big)) / 2; inside.forEach { (i, o) -> spots[i] = o + Offset(9f + (t - 1) * (tw + 12), top) } }
            fun trayAt(p: Offset) = if (p.y < (ty - 8) * d) 0 else if (p.x < w * d / 2) 1 else 2
            val glow = if (held >= 0) trayAt(at) else 0
            val live = (0..5).map { i -> animateOffsetAsState(spots.getValue(i), if (still) androidx.compose.animation.core.snap() else spring(0.8f, Spring.StiffnessMediumLow), label = "shape") }
            Canvas(Modifier.fillMaxSize().finger(onDown = { p -> if (read != null) false else { held = (0..5).minBy { (live[it].value * d - p).getDistance() }.takeIf { (live[it].value * d - p).getDistance() < 52 * d } ?: -1; at = p; held >= 0 } }, onMove = { p, _ -> at = p },
                onUp = { p, tapped -> val i = held; held = -1; if (i >= 0) { if (tapped) next(i) else put(i, trayAt(p)) } })) {
                val k = CornerRadius(26.dp.toPx())
                for (t in 1..2) { val o = Offset((t - 1) * (tw + 12) * d, ty * d); val s = Size(tw * d, th * d); drawRoundRect(if (t == 1) Ella.lilac else Ella.sunWash, o, s, k); drawRoundRect(if (glow == t) Ella.purple else Ella.edge, o, s, k, style = Stroke((if (glow == t) 3f else 1.5f) * d))
                    if (order.none { tray[it] == t }) drawPath(Path().apply { val m = o + Offset(s.width / 2, s.height / 2); moveTo(m.x - 11 * d, m.y - 6 * d); lineTo(m.x, m.y + 6 * d); lineTo(m.x + 11 * d, m.y - 6 * d) }, Ella.ink.copy(alpha = 0.22f), style = Stroke(3.5f * d, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                for (i in order.sortedBy { it == held }) { val c = if (i == held) at - Offset(0f, 14 * d) else live[i].value * d; val ps = Groups.shapes[i]; val plot = Plot(Rect(c, 60 * d * big), Span(P(-60, -60), P(60, 60)))
                    if (i == held) shape(Plot(Rect(c + Offset(3 * d, 8 * d), 60 * d * big), Span(P(-60, -60), P(60, 60))), ps, Color.Transparent, Ella.ink.copy(alpha = 0.14f))
                    shape(plot, ps, Ella.purpleDark, Color(0xFFC79BF0), Nib.line); read?.rule?.let { marks(plot, ps, it) } }
            }
            if (read == null) for (i in 0..5) Told("${CALLED[i]}, ${listOf("not in a group yet", "in the left group", "in the right group")[tray[i]]}", spots.getValue(i) * d) { next(i) } }
    }
}
/** Shows, on one shape, what a rule looks at. */
private fun DrawScope.marks(plot: Plot, ps: List<P>, r: Groups.Rule) { val n = ps.size; fun a(i: Int) = ps[(i + n) % n]
    when (r) {
        Groups.Rule.SIDES -> ps.forEach { dot(plot, it, Ella.pink) }
        Groups.Rule.SQUARE -> traits(ps).squareCorners.forEach { corner(plot, a(it - 1), a(it), a(it + 1), Ella.pink, size = 9.dp) }
        Groups.Rule.ALL_EQUAL, Groups.Rule.SOME_EQUAL -> traits(ps).equalSides.filter { r == Groups.Rule.SOME_EQUAL || it.size == n }.forEachIndexed { k, g -> g.forEach { ticks(plot, a(it), a(it + 1), k + 1) } }
        Groups.Rule.PARALLEL -> traits(ps).parallel.forEachIndexed { k, g -> g.toList().forEach { i -> arrows(plot, a(i), a(i + 1), k + 1, Ella.pink) } }
        Groups.Rule.TURNED -> { val low = ps.minOf { it.y }; val b = Span.of(ps); side(plot, P(b.lo.x - 4, low - 5), P(b.hi.x + 4, low - 5), Ella.pink, Nib.thin) }
        Groups.Rule.THIN, Groups.Rule.SIZE -> { val (p, q) = ps.flatMap { x -> ps.map { x to it } }.maxBy { (x, y) -> x far y }; side(plot, p, q, Ella.pink, Nib.line, dash = true) }
        Groups.Rule.POINTED -> { val c = corners(ps); c.indices.filter { c[it] < 55 }.forEach { corner(plot, a(it - 1), a(it), a(it + 1), Ella.pink, square = false) } }
    } }

// ---- Three: cut it in half ----

private val PLAIN = Color(0xFFB98AE8); private val STRIPED = Color(0xFFFFD983)

@Composable
private fun CutInHalf(brain: Brain) {
    val still = LocalStill.current; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val scope = rememberCoroutineScope()
    var i by remember { mutableIntStateOf(0) }; val ps = remember(i) { Halves.posed(i, brain.rng) }; var parts by remember(i) { mutableStateOf<Halves.Parts?>(null) }; var line by remember(i) { mutableStateOf<Pair<P, P>?>(null) }
    var from by remember(i) { mutableStateOf<P?>(null) }; var to by remember(i) { mutableStateOf<P?>(null) }; var first by remember(i) { mutableStateOf(true) }; val fall = remember(i) { Animatable(0f) }; var landed by remember(i) { mutableStateOf(false) }
    /** The last shape's secret: a line through its middle, turned by the finger. */
    var spun by remember(i) { mutableStateOf(false) }; var deg by remember(i) { mutableFloatStateOf(20f) }; var gone by remember(i) { mutableFloatStateOf(0f) }
    val live = if (spun) Halves.cut(ps, -P.polar(1.0, deg.toDouble()), P.polar(1.0, deg.toDouble())) else null
    val tilt by animateFloatAsState(if (spun) 0f else 12f * kotlin.math.tanh((if (landed) parts?.lean ?: 0.0 else 0.0).toFloat() * 4), if (still) androidx.compose.animation.core.snap() else spring(0.35f, Spring.StiffnessLow), label = "scale")
    fun swipe(a: P, b: P) { val p = Halves.cut(ps, a, b); from = null; to = null; if (p == null) return; line = a to b; parts = p; if (first) { first = false; brain.halved(p) }; sounds.pop(); buzz(); landed = false; scope.launch { fall.snapTo(0f); if (still) fall.snapTo(1f) else { fall.animateTo(1f, tween(650, easing = FastOutSlowInEasing)); sounds.thud() }; landed = true } }
    fun spin(by: Float) { deg += by; gone += abs(by) }
    val found = gone > 100
    val say = when { spun && found -> "'Every' line through this middle cuts it in half. No triangle can do that."; spun -> "This shape has a secret. 'Turn the cut'."; parts != null && !landed -> "Let's ask the scale."; parts != null -> Halves.says(parts!!, Halves.near(brain.learner, parts!!))
        i == 0 -> "Cut this in 'half', with one swipe."; i == 1 -> "Four sides now. Where is 'half'?"; else -> "Last one. Where is 'half' here?" }
    Screen(brain, say, if (found || landed && (parts?.times ?: 9.0) < 1.12) EllaMood.PROUD else EllaMood.CURIOUS, hop = parts to landed, pad = {
        if (spun) MainButton("Go on", brain::onward, enabled = found)
        else if (parts == null) MainButton(if (i < 2) "Next shape" else "Look closer", {}, enabled = false) // Here from the start, so the shape stays where it is when it comes alive.
        else Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { QuietButton("Cut again", { parts = null; line = null }); MainButton(if (i < 2) "Next shape" else "Look closer", { if (i < 2) i++ else { spun = true } }) } }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val top = h * 0.6f
            val plot = remember(ps, w, h) { val r = ps.maxOf { it.len }; Plot(Rect(10 * d, 6 * d, w - 10 * d, top), Span(P(-r, -r), P(r, r))) }
            fun turnBy(at: Offset, by: Offset) { val c = plot.at(P.O); val a = at - by - c; val b = at - c; if (min(a.getDistance(), b.getDistance()) > 16 * d) spin(-Keys.off(Math.toDegrees((atan2(b.y, b.x) - atan2(a.y, a.x)).toDouble())).toFloat()) }
            Canvas(Modifier.fillMaxSize().finger(onDown = { p -> spun || parts == null && p.y < top + 20 * d }, onMove = { at, by -> if (spun) turnBy(at, by) else { if (from == null || to == null) from = plot.back(at - by); to = plot.back(at) } },
                onUp = { at, tapped -> if (spun) { if (tapped) spin(25f) } else if (tapped) { val a = from; if (a != null && to == null) swipe(a, plot.back(at)) else { from = plot.back(at); to = null } } else { val a = from; val b = to; if (a != null && b != null) swipe(a, b) } })) {
                plot.ink.clear(); val pivot = Offset(w / 2, h - 44 * d); val half = min(w * 0.46f, 160 * d); plank(pivot, half, tilt)
                val shown = live ?: parts
                if (shown == null) { shape(plot, ps, Ella.purpleDark, PLAIN); val a = from; val b = to
                    if (a != null && b != null) side(plot, a, b, Ella.pink, Nib.line, dash = true) else if (a != null) dot(plot, a, Ella.pink, grip = true) }
                else if (live != null) { part(plot, live.high, false); part(plot, live.low, true); val u = P.polar(ps.maxOf { it.len }, deg.toDouble()); side(plot, -u, u, Ella.pink); dot(plot, u, Ella.pink, grip = true); dot(plot, -u, Ella.pink, grip = true); dot(plot, P.O, Ella.ink)
                    for (s in 0..1) onPlank(plot, if (s == 0) live.high else live.low, s, pivot, half, 0f, 1f) }
                else { shape(plot, ps, Ella.ink.copy(alpha = 0.35f), null, Nib.thin, dash = true); line?.let { (a, b) -> val e = Halves.shapes[i].size; val u = (b - a).unit; val cross = ps.indices.mapNotNull { k -> org.navgurukul.geometry.core.geo.meet(a, a + u, ps[k], ps[(k + 1) % e])?.takeIf { m -> org.navgurukul.geometry.core.geo.gapToPiece(m, ps[k], ps[(k + 1) % e]) < 1e-6 } }
                        if (cross.size > 1) { val (p, q) = cross.flatMap { x -> cross.map { x to it } }.maxBy { (x, y) -> x far y }; val v = (q - p).unit * 0.7; side(plot, p - v, q + v, Ella.pink) } }
                    for (s in 0..1) onPlank(plot, if (s == 0) shown.high else shown.low, s, pivot, half, tilt, fall.value) }
            }
            // The same without a swipe: a straight cut across, or a small turn.
            if (spun) Told("The cut, turned to ${Math.floorMod(deg.roundToInt(), 180)}°. The scale is level", Offset(w / 2, top / 2), 96.dp, "Turn it") { spin(25f) }
            else if (parts == null) Told(listOf("A slanted triangle", "A four-sider, taller on one side", "A slanted four-sider")[i], Offset(w / 2, top / 2), 96.dp, "Cut it across the middle") { val m = brain.rng.nextDouble(-0.8, 0.8); swipe(P(-30.0, m), P(30.0, m + 3)) }
        }
    }
}
private fun DrawScope.part(plot: Plot, ps: List<P>, striped: Boolean) { shape(plot, ps, Ella.ink, if (striped) STRIPED else PLAIN, Nib.thin); if (striped) hatch(plot, ps, Color(0xFFB97800), 7.dp) }
/** A plank on a wedge: the simplest pair of scales. */
private fun DrawScope.plank(pivot: Offset, half: Float, tilt: Float) { val d = density; drawPath(Path().apply { moveTo(pivot.x, pivot.y + 3 * d); lineTo(pivot.x - 26 * d, pivot.y + 42 * d); lineTo(pivot.x + 26 * d, pivot.y + 42 * d); close() }, Ella.purpleDark, style = androidx.compose.ui.graphics.drawscope.Fill)
    withTransform({ rotate(tilt, pivot) }) { drawLine(Ella.ink, pivot - Offset(half, 0f), pivot + Offset(half, 0f), 7 * d, StrokeCap.Round) }; drawCircle(Ella.white, 3 * d, pivot) }
/** One part on its way ([fall] 0 to 1) from the shape down to its side of the plank. Both keep the same scale, so their sizes can be compared. */
private fun DrawScope.onPlank(plot: Plot, ps: List<P>, s: Int, pivot: Offset, half: Float, tilt: Float, fall: Float) { val b = Span.of(ps); val k = 0.52f; val x = (if (s == 0) -1 else 1) * half * 0.52f; val start = plot.at(b.mid); val rest = pivot + Offset(x, -5 * density - (b.h * plot.scale * k / 2).toFloat() - 1.5f * density)
    val c = start + (rest - start) * fall; val scale = 1f + (k - 1f) * fall; val hw = (b.w / 2 * plot.scale * scale).toFloat().coerceAtLeast(1f); val hh = (b.h / 2 * plot.scale * scale).toFloat().coerceAtLeast(1f)
    withTransform({ rotate(tilt * fall, pivot) }) { part(Plot(Rect(c.x - hw, c.y - hh, c.x + hw, c.y + hh), b), ps, s == 1) } }

// ---- Four: their world ----

@Composable
private fun YourWorld(brain: Brain) {
    val was = remember { Life.entries.filter(brain::likes).toSet() }; val picked = remember { mutableStateListOf<Life>().apply { addAll(was) } }; var said by remember { mutableStateOf(brain.learner.world.loves) }
    fun on() { brain.heardAbout(said, picked.toSet(), was - picked.toSet()); brain.onward() }
    Screen(brain, "What do you like, or spend your days on?", EllaMood.CURIOUS, scrolls = true, pad = { MainButton("That's me", ::on, enabled = picked.isNotEmpty() || said.isNotBlank()) }) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Lives({ it in picked }) { l -> if (!picked.remove(l)) picked += l }
            Typing(said, { said = it }, "Or say it your way") } }
}
/** Every part of life there is, two to a row, both the same height. */
@Composable
internal fun Lives(on: (Life) -> Boolean, onPick: (Life) -> Unit) = Life.entries.chunked(2).forEach { two -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) { two.forEach { l -> Pick(l.label, on(l), Modifier.weight(1f).fillMaxHeight()) { onPick(l) } }; if (two.size == 1) Spacer(Modifier.weight(1f)) } }
/** Something to pick, with a mark as well as a colour when it is picked. */
@Composable
internal fun Pick(text: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) = Press(onClick, modifier.heightIn(min = 50.dp).semantics { contentDescription = if (on) "$text, picked" else text }, color = if (on) Ella.lilac else Ella.white, shape = RoundedCornerShape(18.dp), border = if (on) Ella.purple else Ella.edge, borderWidth = if (on) 2.dp else 1.dp) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { T(text, sans(15.sp, if (on) Ella.purpleDark else Ella.ink, FontWeight.SemiBold), Modifier.weight(1f))
        if (on) Canvas(Modifier.size(15.dp)) { val w = size.width; drawPath(Path().apply { moveTo(w * 0.1f, w * 0.55f); lineTo(w * 0.4f, w * 0.85f); lineTo(w * 0.92f, w * 0.2f) }, Ella.purpleDark, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } } }

/** Geometry that was in their world all along: the thing itself first, then its lines. */
@Composable
private fun There(brain: Brain) {
    val lives = remember { brain.likes() }; var at by remember { mutableIntStateOf(0) }; val life = lives.getOrNull(at) ?: return; val still = LocalStill.current
    val lines = remember(at) { Animatable(if (still) 1f else 0f) }; LaunchedEffect(at) { if (!still) { delay(900); lines.animateTo(1f, tween(1400, easing = FastOutSlowInEasing)) } }
    Screen(brain, "Geometry was there all along.", EllaMood.CHEER, hop = at, pad = { MainButton("Go on", brain::onward) }) {
        Column(Modifier.fillMaxSize(), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
            Canvas(Modifier.weight(1f, fill = false).padding(horizontal = 10.dp).aspectRatio(1f).clip(RoundedCornerShape(30.dp)).semantics { contentDescription = life.label }) { world(life, lines.value) }
            Say(truth(life), style = sans(19.sp, weight = FontWeight.SemiBold, align = TextAlign.Center))
            if (lives.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { lives.forEachIndexed { k, l -> Press({ at = k }, Modifier.size(64.dp).semantics { contentDescription = l.label + if (k == at) ", showing" else "" }, shape = RoundedCornerShape(18.dp), border = if (k == at) Ella.purple else Ella.edge, borderWidth = if (k == at) 3.dp else 1.dp) { Canvas(Modifier.fillMaxSize()) { world(l, 0f) } } } } } }
}

// ---- Five: why, and what they have met ----

@Composable
private fun Choices(options: List<Pair<String, () -> Unit>>, draw: DrawScope.(Int) -> Unit) = Column(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(12.dp)) { options.forEachIndexed { i, (t, go) -> Press(go, Modifier.fillMaxWidth().heightIn(min = 78.dp), shape = RoundedCornerShape(24.dp), border = Ella.edge) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Canvas(Modifier.size(54.dp).clip(RoundedCornerShape(16.dp))) { drawRect(listOf(Ella.lilac, Ella.sunWash, Ella.missWash, Ella.blueWash, Ella.orangeWash)[i]); draw(i) }; T(t, sans(18.sp, weight = FontWeight.SemiBold), Modifier.weight(1f)) } } } }
private fun DrawScope.unit() = Plot(Rect(Offset.Zero, size), Span(P(0, 0), P(100, 100)))
/** One small picture for each reason. */
private fun DrawScope.reason(i: Int) { val p = unit(); when (Why.entries[i]) {
    Why.SEE -> { val a = P(20, 28); val b = P(82, 28); val c = P(58, 78); val f = P(58, 28); shape(p, listOf(a, b, c), Ella.purpleDark, null, Nib.mark); side(p, c, f, Ella.pink, Nib.mark, dash = true); corner(p, b, f, c, Ella.pink, size = 8.dp) }
    Why.SCHOOL -> { shape(p, listOf(P(24, 18), P(76, 18), P(76, 84), P(24, 84)), Ella.purpleDark, Ella.white, Nib.mark); for (k in 0..1) side(p, P(35, 34 + k * 11), P(65, 34 + k * 11), Ella.orange, Nib.thin); shape(p, listOf(P(36, 57), P(64, 57), P(44, 74)), Ella.purpleDark, null, Nib.thin) }
    Why.CHILD -> { val t = listOf(P(0, 0), P(46, 0), P(18, 52)); shape(p, t.map { it + P(12, 22) }, Ella.pink, Color(0x55FF8FB8), Nib.mark); shape(p, t.map { it * 0.5 + P(64, 22) }, Ella.pink, Color(0x55FF8FB8), Nib.mark) }
    Why.PUZZLE -> { val o = P(50, 50); val q = listOf(P(18, 18), P(82, 18), P(82, 82), P(18, 82)); shape(p, listOf(q[0], q[1], o), Color.Transparent, Ella.blue); shape(p, listOf(q[1], q[2], o), Color.Transparent, Ella.sun); shape(p, listOf(q[2], q[3], q[0]), Color.Transparent, Ella.pink); for ((a, b) in listOf(q[0] to q[2], o to q[1])) side(p, a, b, Ella.white, Nib.line) }
    Why.WORK -> { val u = P.polar(1.0, 32.0); val n = u.left; val s = P(14, 22); shape(p, listOf(s, s + u * 80.0, s + u * 80.0 + n * 22.0, s + n * 22.0), Ella.purpleDark, Ella.sun, Nib.mark); for (k in 1..6) side(p, s + n * 22.0 + u * (k * 11.4), s + n * (if (k % 2 == 0) 11.0 else 15.0) + u * (k * 11.4), Ella.purpleDark, Nib.thin) } } }
/** How much geometry someone brings: a dot, a line, a marked triangle, a triangle in its circle. */
private fun DrawScope.known(i: Int) { val p = unit(); when (i) { 0 -> dot(p, P(50, 50), Ella.purpleDark, 5.dp); 1 -> { side(p, P(22, 34), P(78, 66), Ella.purpleDark); dot(p, P(22, 34), Ella.purpleDark); dot(p, P(78, 66), Ella.purpleDark) }
    2 -> { val t = listOf(P(18, 26), P(82, 26), P(50, 80)); shape(p, t, Ella.purpleDark, Color(0x55FF8FB8), Nib.mark); ticks(p, t[1], t[2], 1); ticks(p, t[2], t[0], 1) }
    else -> { val c = P(50, 50); val t = listOf(205.0, 330.0, 88.0).map { c + P.polar(36.0, it) }; drawCircle(Ella.blue, p.px(36.0), p.at(c), style = Stroke(Nib.thin.toPx())); shape(p, t, Ella.purpleDark, null, Nib.mark); for (q in t) side(p, c, q, Ella.pink, 1.5.dp, dash = true) } } }

@Composable
private fun WhyHere(brain: Brain) = Screen(brain, "What brings you here?", EllaMood.CURIOUS, scrolls = true) { Choices(Why.entries.map { w -> w.label to { brain.came(w); brain.onward() } }) { reason(it) } }

@Composable
private fun Before(brain: Brain) = Screen(brain, listOfNotNull(brain.why?.then, "Have you met geometry before?").joinToString(" "), EllaMood.HAPPY, skip = brain::beginner, scrolls = true) {
    Choices(listOf("Never, or I've forgotten it" to brain::beginner, "A little, at school" to { brain.startPlacing(0.2) }, "I'm learning it now" to { brain.startPlacing(0.5) }, "I know a lot already" to { brain.startPlacing(0.9) })) { known(it) } }
