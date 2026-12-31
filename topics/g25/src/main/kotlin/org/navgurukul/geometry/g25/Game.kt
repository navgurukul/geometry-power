package org.navgurukul.geometry.g25

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// The wheel that sows. One push along the bed: every wet spot must get a seed, and no seed may fall on dust.

@Composable
internal fun Sowing(stage: Stage) { var level by remember { mutableIntStateOf((stage.level() * 4).toInt().coerceIn(1, 4)) }; var nth by remember { mutableIntStateOf(0) }; var sown by remember { mutableIntStateOf(0) }; var last by remember { mutableStateOf<Bed?>(null) }
    fun keep() = last?.let { Keepsake("Where a rolling wheel's pattern starts again is one turn: π widths.", "C = πd", "A bed that starts again at ${nice(it.truth.width * PI, 0)} cm took a wheel ${nice(it.truth.width)} cm across.") }
    if (level == Beds.LAST) Maker(stage, onDone = { stage.done(keep()) }) else key(nth) { val bed = remember { Beds.make(stage.rng, level) }
        Field(stage, bed, level, onNext = { won -> if (won) { sown++; last = bed; level = (level + 1).coerceAtMost(Beds.LAST) }; nth++ }, onStop = { won -> if (won) last = bed; stage.done(keep()) }) } }

/** Where the bed and the large wheel lie. On a short phone the sky gives way, so that the holes stay a finger apart. */
private class Lie(size: Size, d: Float) { val ground = (size.height - 324 * d).coerceIn(62 * d, max(62 * d, min(size.height * 0.30f, 150 * d))); val r = min((size.height - ground - 66 * d) / 2 - 7 * d, 122 * d).coerceAtLeast(60 * d); val c = Offset(size.width / 2, size.height - r - 6 * d); val hole = r - RIM * d
    // Hole 0 touches the ground first, then 1, 2, …: they are numbered against the way it turns.
    fun at(i: Int) = c.toward(-90.0 + i * 30, hole)
    fun near(p: Offset, d: Float) = if ((p - c).getDistance().let { it < r + 14 * d && it > r * 0.45f }) (0..11).minBy { (at(it) - p).getDistance() } else null }
private const val RIM = 17f

/** What a first push was, in the form that answers are kept in. */
internal fun heardAs(b: Bed, s: Setup): String = if (b.sown(s)) b.truth.write() else listOf(Bug.THREE, Bug.TWICE, Bug.SPOKE).firstNotNullOfOrNull { r -> Beds.byRule(b, r)?.takeIf { abs(it.width - s.width) <= (if (b.rack.isEmpty()) 1.0 else 0.0) + 1e-9 && it.pegs == s.pegs } }?.write() ?: s.write()

@Composable
private fun Field(stage: Stage, bed: Bed, level: Int, onNext: (Boolean) -> Unit, onStop: (Boolean) -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val q = remember { Beds.problem(bed, level) }
    var pick by remember { mutableStateOf<Wheel?>(null) }; var width by remember { mutableIntStateOf(50) }; var turned by remember { mutableStateOf(false) }; val pegs = remember { mutableStateListOf<Int>().also { if (!bed.free) it += 0 } }; var push by remember { mutableIntStateOf(0) }; var pushed by remember { mutableStateOf<Setup?>(null) }; val run by rememberRun(push.takeIf { it > 0 }, stage.still, 3600); val rolling = push > 0 && run < 1f; val after = push > 0 && !rolling && pushed != null; var hint by remember { mutableIntStateOf(0) }
    val free = bed.rack.isEmpty(); val w = if (free) (if (turned) width.toDouble() else null) else pick?.width?.toDouble(); val full = pegs.size == bed.pegs; val won = after && bed.sown(pushed!!); val seeds = remember(pushed) { pushed?.let { bed.seeds(it) } ?: emptyList() }
    LaunchedEffect(Unit) { stage.asked() }; LaunchedEffect(after) { if (after) { if (won) sound.good() else sound.thud() } }
    fun change() { if (!rolling) pushed = null }
    fun peg(i: Int) { if (rolling || won || i == 0 && !bed.free) return; change(); if (i in pegs) pegs -= i else if (pegs.size < bed.pegs) { pegs += i; buzz() } else { val out = pegs.lastOrNull { it != 0 || bed.free } ?: return; pegs -= out; pegs += i; buzz() } }
    fun go() { val s = Setup(w!!, pegs.toSet()); if (push == 0) { stage.answered(q, heardAs(bed, s), hints = hint, guess = if (free) 0.0 else 1.0 / Beds.choices(bed).size, stage = 3) }; pushed = s; push++ }
    val misses = seeds.filter { bed.spot(it) == null }; val dry = bed.wet.indices.filter { i -> seeds.none { bed.spot(it) == i } }; val one = misses.firstOrNull()
    val hints = listOf("Where does the pattern of the wet spots 'start again'? That is one 'turn'.", "How many 'widths' go into one 'turn'?", "12 holes share one turn evenly. How far along is each hole?")
    val words = when { rolling -> "Off it rolls…"; won -> if (seeds.size > 5) "Every seed has water! One 'turn' was '${nice(PI * pushed!!.width, 0)} cm'." else "Every seed has water!"
        after -> if (one == null) "No seed on dust, but ${dry.size} wet ${if (dry.size == 1) "spot has" else "spots have"} none." else { val l = bed.late(one); (if (l > 0) "The seed at ${nice(one, 0)} fell '$l cm' too 'far', on dust." else "The seed at ${nice(one, 0)} fell '${-l} cm' too soon, on dust.") + if (misses.size > 1) " ${misses.size - 1} more missed too." else "" }
        hint > 0 -> hints[(hint - 1) % 3]; !full -> "One push must sow every wet spot. Put in ${if (bed.pegs == 1) "a peg" else "${bed.pegs} pegs"}${if (bed.free) "" else ", one is in 0"}."; w == null -> if (free) "The pegs are in. How 'wide' must the wheel be?" else "One push must sow every 'wet' spot. Which 'wheel'?"; else -> "Ready? One push must sow every 'wet' spot." }
    val low = LocalConfiguration.current.screenHeightDp < 660
    Place(words, Grounds.field, high = if (free) 131 else if (low) 162 else 178, pad = {
        if (!free) Rack(k, bed.rack, pick, !rolling && !won, if (low) 34 else 50) { change(); pick = it }
        if (won) Reach { Go("Next bed") { onNext(true) }; Pick("Enough for now") { onStop(true) } } else {
            if (free) Reach { for (s in listOf(-10, -1)) Pick("−${-s}", says = "${-s} centimetres narrower", enabled = !rolling) { change(); width = (width + s).coerceIn(15, 100); turned = true }; for (s in listOf(1, 10)) Pick("+$s", says = "$s centimetres wider", enabled = !rolling) { change(); width = (width + s).coerceIn(15, 100); turned = true } }
            Reach { Go("Push", w != null && full && !rolling && !after) { go() }; if (push >= 1 && !rolling) Pick("Hint") { hint++; pushed = null }; if (push >= 3 && !rolling) Pick("Another bed") { onNext(false) } } } }) {
        val size = constraints.box(); val z = (size.width - 50 * k.d) / bed.long; val x0 = 31 * k.d; val small = ((w ?: 40.0) / 2 * z).toFloat(); val lie = remember(size, k) { Lie(size, k.d) }; val ground = lie.ground; val r = lie.r; val c = lie.c; val hole = lie.hole
        val far = if (push > 0 && pushed != null) bed.long * ease(run) else 0f; val deg = if (pushed != null) far / (PI * pushed!!.width) * 360 else 0.0
        Canvas(Modifier.fillMaxSize().testTag("field").semantics { contentDescription = "A bed ${bed.long} centimetres long. Wet spots at ${bed.wet.joinToString(", ")}. The wheel has pegs in ${pegs.sorted().joinToString(", ").ifEmpty { "no hole" }}" }.fingerFor(push, onDown = { !rolling }, onUp = { p, tapped -> if (tapped) lie.near(p, k.d)?.let { peg(it) } })) {
            hills(k, ground); earth(k, ground); drip(k, bed, x0, z, ground); val n = if (pushed == null) 0 else seeds.count { it <= far + 1e-6 }; for (i in 0 until n) seed(k, Offset(x0 + (seeds[i] * z).toFloat(), ground), bed.spot(seeds[i]) != null, after, ease(part(run, 0.9f, 1f)))
            tape(k, bed, x0, z, ground, if (after) dry else emptyList()); val sc = Offset(x0 + far * z, ground - small); drawLine(Hue.woodDark, sc, sc + Offset(-34 * k.d, -30 * k.d), 3.4f * k.d, StrokeCap.Round); sower(k, sc, small, deg, pegs, false)
            sower(k, c, r, deg, pegs, true); if (deg == 0.0) for (i in 0..11) tag(k, "$i", c.toward(-90.0 + i * 30, hole - 25 * k.d), if (i in pegs) Hue.go else Hue.ink, 13f, Color.Transparent)
            // On a short phone the wheel is small, and these words would hide its numbers. The rack shows the wheel too.
            val name = if (free) (if (turned) "across $width" else "across ?") else pick?.label ?: "which wheel?"; if (free || deg != 0.0 || wide(k, name, 14f) / 2 + 8 * k.d < hole - 25 * k.d) tag(k, name, c, if (pick?.spoke == true) Hue.spoke else Hue.across, 14f) }
        if (!rolling && !won) for (i in 0..11) if (i > 0 || bed.free) QuietSpot("Hole $i" + if (i in pegs) ", with a peg" else "", lie.at(i)) { peg(i) } } }

/** The wheels to choose from, drawn to one scale: with the line across, or with one spoke. */
@Composable
private fun Rack(k: Kit25, rack: List<Wheel>, pick: Wheel?, enabled: Boolean, across: Int, onPick: (Wheel) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) { val most = rack.maxOf { it.width }
    for (w in rack) Press({ onPick(w) }, Modifier.weight(1f).semantics { contentDescription = "Wheel, ${w.label}" }, color = if (w == pick) Color(0xFFFFE0B8) else Hue.cream, shape = RoundedCornerShape(14.dp), border = if (w == pick) Hue.go else Hue.ink.copy(alpha = 0.20f), borderWidth = if (w == pick) 2.dp else 1.dp, enabled = enabled) {
        Column(Modifier.fillMaxWidth().padding(vertical = 5.dp), Arrangement.spacedBy(2.dp), Alignment.CenterHorizontally) { val ink = if (w.spoke) Hue.spoke else Hue.across
            Canvas(Modifier.size(across.dp)) { val r = (across / 2 - 1) * k.d * w.width / most; drawCircle(Color(0xFFF9EBCB), r, center); drawCircle(Color(0xFF6B4A2C), r - 1.2f * k.d, center, style = k.pen(2.4f)); if (w.spoke) { drawLine(ink, center, center.toward(35.0, r - 2 * k.d), 3 * k.d, StrokeCap.Round); drawCircle(Hue.ink, 2 * k.d, center) } else drawLine(ink, center.toward(20.0, r - 2 * k.d), center.toward(200.0, r - 2 * k.d), 3 * k.d, StrokeCap.Round) }
            Geo(remember(w) { AnnotatedString(w.label.replace(" ", "\n")) }, style = display(14.sp, ink).copy(textAlign = TextAlign.Center)) } } }

/** Level 6: a bed that the learner makes for Ella. It must be sown once by its maker. */
@Composable
private fun Maker(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; var width by remember { mutableIntStateOf(stage.rng.nextInt(18, 26) * 2) }; val pegs = remember { mutableStateListOf(0) }; var tried by remember { mutableStateOf(false) }; var push by remember { mutableIntStateOf(0) }; val run by rememberRun(push.takeIf { it > 0 }, stage.still, 3600); val bed = Beds.lay(width, pegs.toSet(), emptyList(), false); val over = push > 0 && run >= 1f
    LaunchedEffect(over) { if (over) sound.good() }; fun peg(i: Int) { if (push > 0 || i == 0) return; tried = true; if (i in pegs) pegs -= i else { if (pegs.size == 4) pegs.removeAt(3); pegs += i } }
    // Pegs that repeat before the turn is over fit a smaller wheel too, and that is the one that Ella finds.
    val turn = Beds.again(pegs.toSet()); val ella = width * turn / 12.0
    Place(if (over) "Ella: it starts again at ${nice(PI * ella, 0)}, and ÷ π that is '${nice(ella)}'. " + (if (turn == 12) "She found your 'wheel'!" else "That 'smaller' wheel sows it too!") else if (push > 0) "Your own wheel sows it first…" else if (bed == null) "Two wet spots run together there. Move a peg." else "Now 'you' make a bed for Ella. Choose a wheel and its pegs.", Grounds.field, high = 131, pad = {
        if (over) Go("Done for today", onClick = onDone) else { Reach { Pick("−2", says = "2 centimetres narrower", enabled = push == 0) { width = (width - 2).coerceAtLeast(30); tried = true }; Pick("+2", says = "2 centimetres wider", enabled = push == 0) { width = (width + 2).coerceAtMost(60); tried = true } }; Go("Sow it first", tried && bed != null && push == 0) { push++ } } }) {
        val size = constraints.box(); val long = bed?.long ?: (3.25 * PI * width).toInt(); val z = (size.width - 50 * k.d) / long; val x0 = 31 * k.d; val lie = remember(size, k) { Lie(size, k.d) }; val ground = lie.ground; val r = lie.r; val c = lie.c; val hole = lie.hole; val far = if (push > 0) long * ease(run) else 0f; val deg = far / (PI * width) * 360
        Canvas(Modifier.fillMaxSize().testTag("field").semantics { contentDescription = "Your bed. Wet spots at ${bed?.wet?.joinToString(", ") ?: "no good places yet"}" }.fingerFor(push, onDown = { push == 0 }, onUp = { p, tapped -> if (tapped) lie.near(p, k.d)?.let { peg(it) } })) {
            hills(k, ground); earth(k, ground); if (bed != null) { drip(k, bed, x0, z, ground); val xs = bed.seeds(bed.truth); for (x in xs) if (push > 0 && x <= far + 1e-6) seed(k, Offset(x0 + (x * z).toFloat(), ground), true, over, ease(part(run, 0.9f, 1f))); tape(k, bed, x0, z, ground, emptyList()) }
            sower(k, Offset(x0 + far * z, ground - width / 2f * z), width / 2f * z, deg, pegs, false); sower(k, c, r, deg, pegs, true); if (push == 0) for (i in 0..11) tag(k, "$i", c.toward(-90.0 + i * 30, hole - 25 * k.d), if (i in pegs) Hue.go else Hue.ink, 13f, Color.Transparent); tag(k, "across $width", c, Hue.across, 14f) }
        if (push == 0) for (i in 1..11) QuietSpot("Hole $i" + if (i in pegs) ", with a peg" else "", lie.at(i)) { peg(i) } } }

// ---------------------------------------------------------------- the field

internal fun DrawScope.hills(k: Kit25, ground: Float) { val p = k.path; for (j in 0..1) { p.rewind(); p.moveTo(0f, ground); for (i in 0..16) p.lineTo(size.width * i / 16, ground * (0.50f + 0.22f * j) - 10 * k.d * kotlin.math.sin(i * (0.55f + 0.2f * j) + j)); p.lineTo(size.width, ground); p.close(); drawPath(p, if (j == 0) Color(0xFFB9DDB0) else Color(0xFFA5CF94)) }; drawCircle(Color(0xFFFFDE8A), 13 * k.d, Offset(size.width * 0.86f, ground * 0.24f)) }
/** Dry earth from [ground] down. */
internal fun DrawScope.earth(k: Kit25, ground: Float) { val deep = 26 * k.d; drawRect(Color(0xFFC9A06A), Offset(0f, ground), Size(size.width, deep)); drawRect(Color(0xFF9C7040), Offset(0f, ground + deep), Size(size.width, 4 * k.d)); var x = 7 * k.d; var i = 0; while (x < size.width) { drawCircle(Color(0xFFB48851), (1.4f + i % 3 * 0.6f) * k.d, Offset(x, ground + (7 + (i * 7) % 15) * k.d)); x += 13 * k.d; i++ }; drawLine(Color(0xFFE2C08C), Offset(0f, ground), Offset(size.width, ground), 2.4f * k.d) }
/** A wet spot, [half] pixels to each side of its middle. */
internal fun DrawScope.wet(k: Kit25, at: Offset, half: Float) { val h = maxOf(half, 3 * k.d); drawRoundRect(Color(0xFF5B3A1C), Offset(at.x - h, at.y), Size(2 * h, 17 * k.d), androidx.compose.ui.geometry.CornerRadius(h * 0.8f)); drawLine(Color(0xFF7FC4E8), Offset(at.x - h * 0.8f, at.y + 1.2f * k.d), Offset(at.x + h * 0.8f, at.y + 1.2f * k.d), 2.6f * k.d, StrokeCap.Round) }
private fun DrawScope.drip(k: Kit25, bed: Bed, x0: Float, z: Float, ground: Float) { for (w in bed.wet) wet(k, Offset(x0 + w * z, ground), Bed.HALF.toFloat() * z) }
/** The middles of the wet spots in cm, in two rows so that no two touch. */
private fun DrawScope.tape(k: Kit25, bed: Bed, x0: Float, z: Float, ground: Float, dry: List<Int>) { bed.wet.forEachIndexed { i, w -> val x = x0 + w * z; val y = ground + (if (i % 2 == 0) 39 else 58) * k.d; drawLine(Color(0xFF1D5C86).copy(alpha = 0.5f), Offset(x, ground + 18 * k.d), Offset(x, y - 8 * k.d), 1.2f * k.d); tag(k, if (i == 0) "$w cm" else "$w", Offset(x, y), if (i in dry) Color(0xFFB3261E) else Color(0xFF1D5C86), 13f, if (i in dry) Color(0xFFFFE1D6) else Color(0xFFEAF6FD)) } }
/** A seed that fell: green when it lies on a wet spot, grey on dust. [up] 0 to 1: how far it has sprouted. */
internal fun DrawScope.seed(k: Kit25, at: Offset, good: Boolean, over: Boolean, up: Float) { if (good && over && up > 0) { val h = 20 * k.d * up; drawLine(Color(0xFF3F8F3A), at, at - Offset(0f, h), 2.6f * k.d, StrokeCap.Round); val p = k.path; for (s in listOf(-1, 1)) { p.rewind(); p.moveTo(at.x, at.y - h * 0.8f); p.quadraticTo(at.x + s * h * 0.55f, at.y - h * 1.35f, at.x + s * h * 0.62f, at.y - h * 0.72f); p.close(); drawPath(p, Color(0xFF63B84F)) } }
    else if (!good && over) { drawOval(Color(0xFF7C7470), at - Offset(5 * k.d, 5 * k.d), Size(10 * k.d, 7 * k.d)); for (s in listOf(-1, 1)) drawLine(Color(0xFFB3261E), at + Offset(-s * 5 * k.d, -17 * k.d), at + Offset(s * 5 * k.d, -9 * k.d), 2.2f * k.d, StrokeCap.Round) } else drawOval(Color(0xFFF2D07A), at - Offset(4 * k.d, 4 * k.d), Size(8 * k.d, 6 * k.d)) }
/** The sowing wheel. Its pegs stick out a little; hole 0 starts on the ground. */
private fun DrawScope.sower(k: Kit25, c: Offset, r: Float, deg: Double, pegs: List<Int>, big: Boolean) { val w = if (big) 8 * k.d else 2.4f * k.d; drawCircle(if (big) Color(0xFFF9EBCB) else Color(0xFFF9EBCB).copy(alpha = 0.85f), r - w / 2, c); drawCircle(Color(0xFF6B4A2C), r - w / 2, c, style = if (big) k.pen(8f) else k.pen(2.4f)); val hole = r - RIM * k.d
    for (i in 0..11) { val a = -90.0 + i * 30 - deg; val on = i in pegs; if (big) { val p = c.toward(a, hole); if (on) drawLine(Hue.go, c.toward(a, hole), c.toward(a, r + 5 * k.d), 9 * k.d, StrokeCap.Round); drawCircle(if (on) Hue.go else Color(0xFFD9BE8E), 11.5f * k.d, p); drawCircle(if (on) Color(0xFFFFD0A0) else Color(0xFF7B5A36), (if (on) 5f else 8f) * k.d, p) } else if (on) drawCircle(Hue.go, 2.8f * k.d, c.toward(a, r)) }
    if (!big) drawCircle(Color(0xFF6B4A2C), 2 * k.d, c) }
