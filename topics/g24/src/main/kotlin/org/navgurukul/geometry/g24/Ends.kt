package org.navgurukul.geometry.g24

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// Way in 5, "Same pole, other end": stand in one sharp corner of a triangle on the floor, then walk to the other. The names walk with you.

@Composable
internal fun EndsWay(stage: Stage) = if (stage.depth <= 2) StandIn(stage) else Partner(stage)

/** A courtyard floor of baked clay tiles, seen from above. */
internal fun DrawScope.tiles() { val s = dp(54f); var y = dp(8f); var row = 0; while (y < size.height + s) { drawLine(Color(0x2E3A1206), Offset(0f, y), Offset(size.width, y), dp(1.6f)); var x = if (row % 2 == 0) 0f else -s / 2; while (x < size.width) { drawLine(Color(0x2E3A1206), Offset(x, y - s), Offset(x, y), dp(1.6f)); x += s }; y += s; row++ }
    // Rice-flour patterns in the two near corners of the floor.
    for (c in listOf(Offset(0f, size.height), Offset(size.width, size.height))) { for (k in listOf(26f, 34f, 88f, 96f)) drawCircle(KOLAM, dp(k), c, style = Stroke(dp(1.6f))); for (i in 0 until 12) { val u = Offset(cos(i * PI / 6).toFloat(), sin(i * PI / 6).toFloat()); drawCircle(KOLAM, dp(20f), c + u * dp(61f), style = Stroke(dp(1.8f))); drawCircle(KOLAM, dp(3.4f), c + u * dp(61f)); drawCircle(KOLAM, dp(3f), c + turned(u, 15.0) * dp(108f)) } } }
private val KOLAM = Color(0x30FFF5E9)
/** Someone seen from above, under a round cane hat, looking towards [to]. */
internal fun DrawScope.hat(o: Offset, to: Offset, pulse: Float = 0f, r: Float = 17f) { val u = (to - o).let { if (it.getDistance() < 1f) Offset(1f, 0f) else it / it.getDistance() }; val n = Offset(-u.y, u.x); drawCircle(Color(0x33000000), dp(r + 3f), o + Offset(dp(3f), dp(4f))); if (pulse > 0) drawCircle(Color(0xFFFFE08A).copy(alpha = 0.35f), dp(r + 7f + 3f * pulse), o); for (s in listOf(-1f, 1f)) drawCircle(Color(0xFF5B2B12), dp(5f), o + u * dp(r * 0.8f) + n * (s * dp(7f))); drawCircle(Hue.caneDark, dp(r), o); drawCircle(Hue.cane, dp(r - 1.8f), o); for (i in 0 until 12) { val a = i * PI / 6; drawLine(Hue.caneDark.copy(alpha = 0.55f), o, o + Offset(cos(a).toFloat(), sin(a).toFloat()) * dp(r - 2f), dp(1f)) }; for (k in listOf(0.38f, 0.72f)) drawCircle(Hue.caneDark.copy(alpha = 0.55f), dp(r * k), o, style = Stroke(dp(1f))); drawCircle(Hue.red, dp(3.6f), o) }
private val CHALK = Color(0xFFFFF5E9)

/** The floor with its triangle and whoever stands on it. [at]: 0 at the marked corner, 1 at the other sharp one, −1 nowhere. [names]: which sides are named; [numbers]: what is written beside them instead. */
@Composable
private fun Floor(stage: Stage, beat: String, area: Size, b: Bare, at: Double, says: String, names: Set<Role> = emptySet(), numbers: Map<Role, String> = emptyMap(), lit: Set<Role> = emptySet(), degrees: Pair<String, String> = "" to "", tapCorner: ((Int) -> Unit)? = null, tapSide: ((Role) -> Unit)? = null, onWalk: ((Double) -> Unit)? = null, onRest: () -> Unit = {}) {
    val den = LocalDensity.current.density; val set = rememberGeo(); val path = remember { Path() }; val l = remember(area, b) { Laid(b, area, 82 * den, 42 * den, 82 * den, 42 * den) }; val awake = rememberAwake(); val time by rememberFrames(!stage.still && (onWalk != null || tapCorner != null), awake); val walk = Offset(l.pts[2].x - l.pts[0].x, l.pts[2].y - l.pts[0].y); val far = walk.getDistance()
    /** 0 to 1 along the long side, as a finger at [o] means it. */
    fun along(o: Offset) = ((((o - l.pts[0]).x * walk.x + (o - l.pts[0]).y * walk.y) / (far * far)).toDouble()).coerceIn(0.0, 1.0)
    fun other(r: Role) = if (at > 0.5) r.other else r
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = says; shows(Seen(beat, { p -> l.pts[0] + walk * p.x }, at, l)) }.wakes(awake).fingerFor(beat, { o -> if (onWalk != null) { onWalk(along(o)); true } else tapCorner != null || tapSide != null }, { o, _ -> onWalk?.invoke(along(o)) }, { o, tapped -> if (onWalk != null) onRest() else if (tapped) { val c = (0..2).minBy { (l.pts[it] - o).getDistance() }; val near = (l.pts[c] - o).getDistance() < 34 * den; if (tapCorner != null) { if (near) tapCorner(c) } else l.side(o, 34 * den)?.let { tapSide?.invoke(it) } } })) {
        val pulse = if (stage.still || awake.asleep) 0.5f else 0.5f + 0.5f * sin(time * 3f); tiles(); path.again(3, true) { l.pts[it] }; drawPath(path, Color(0x33FFF5E9)); for (r in Role.entries) { val (p, q) = l.ends(r); if (r in lit) drawLine(Color(0x66FFE08A), p, q, dp(19f), StrokeCap.Round); drawLine(if (other(r) in names || r in lit) Hue.of(other(r), true) else CHALK, p, q, dp(if (r in lit) 7f else 4.6f), StrokeCap.Round) }; squareMark(path, l.pts[1], l.pts[0], l.pts[2], CHALK, 17f)
        if (at > -0.5 && at < 0.02 || degrees.first.isNotEmpty()) corner(path, l.pts[0], l.pts[1], l.pts[2], 34f, Color(0xFFFFE08A)); if (at > 0.98 || degrees.second.isNotEmpty()) corner(path, l.pts[2], l.pts[1], l.pts[0], 34f, Color(0xFFFFE08A))
        if (tapCorner != null) for (i in listOf(0, 2)) drawCircle(Color(0xFFFFE08A).copy(alpha = 0.25f + 0.2f * pulse), dp(20f + 4f * pulse), l.pts[i])
        // While you walk the two names slide past each other, along the two short sides and round the square corner.
        val v = smooth(((at - 0.3) / 0.4)).coerceIn(0.0, 1.0); for (r in Role.entries) if (r in names) { val from = l.beside(r, dp(30f)); if (r == Role.HYP || at <= 0.3) beside(set, l, if (at > 0.7) r.other else r, r.word, Hue.of(r, false)) else if (at >= 0.7) beside(set, l, r.other, r.word, Hue.of(r, false)) else { val to = l.beside(r.other, dp(30f)); val round = l.pts[1] + (l.pts[1] - l.middle) * 0.18; val o = if (v < 0.5) lerpO(from, round, v * 2) else lerpO(round, to, v * 2 - 1); label(set, r.word, o + (if (r == Role.OPP) Offset(0f, -dp(15f)) else Offset(0f, dp(15f))), Hue.of(r, false), Color.White) } }
        for ((r, w) in numbers) if (other(r) in names) { val n = l.out(r); val o = l.mid(r) + n * (dp(20f) + abs(n.x) * dp(other(r).word.length * 16 * 0.29f)); label(set, w, o + Offset(0f, if (o.y < l.middle.y - dp(4f)) -dp(28f) else dp(28f)), Hue.of(other(r), false), Color.White, 18) } else beside(set, l, r, w, if (r in lit) Hue.of(other(r), false) else Color(0xFF3A1206), off = 22f)
        if (degrees.first.isNotEmpty()) label(set, degrees.first, inside(l.pts[0], l.pts[1], l.pts[2], 54f), size = 15); if (degrees.second.isNotEmpty()) label(set, degrees.second, inside(l.pts[2], l.pts[1], l.pts[0], 54f), size = 15)
        if (at > -0.5) { val o = l.pts[0] + walk * at; hat(o, if (at > 0.02 && at < 0.98) o + walk else l.pts[1], if (onWalk != null) pulse.coerceAtLeast(0.01f) else 0f) } }
    if (tapCorner != null) for ((i, w) in listOf("The first sharp corner", "The square corner", "The other sharp corner").withIndex()) QuietSpot(w, l.pts[i]) { tapCorner(i) }
    if (tapSide != null) for ((r, w) in listOf(Role.ADJ to "Side between the marked and the square corner", Role.OPP to "Side across from the marked corner", Role.HYP to "Side across from the square corner")) QuietSpot(w, l.mid(r)) { tapSide(r) }
    if (onWalk != null) QuietSpot("The one in the cane hat", l.pts[0] + walk * at.coerceAtLeast(0.0)) {} }
private fun lerpO(a: Offset, b: Offset, t: Double) = a + (b - a) * t.toFloat()

/** What goes with a job: its three lengths in the true figure. */
private class Task(val q: FindSide) { fun text(r: Role) = when (r) { q.job.have -> "${q.s} cm"; q.job.want -> "?"; else -> "" }
val numbers get() = Role.entries.associateWith(::text).filterValues { it.isNotEmpty() } }

// ------------------------------------------------------------------------------------------------ depth 2: names belong to where you stand

@Composable
private fun StandIn(stage: Stage) { val t = Hue.court; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val b1 = remember { Bare.of(stage, 37.0) }; val shared = remember { FindSide(Job(Role.HYP, Role.OPP), 30, 6, Story.BARE) }; val b2 = remember { Bare.of(stage, 37.0) }; val b3 = remember { Bare.of(stage, 30.0) }; val own = remember { Make.only("find-side", stage.rng, stage.world, FindSide(Job(Role.HYP, Role.ADJ), 35, 9, Story.BARE)) { it is FindSide && it.story == Story.BARE && it.job.divides && it.job.trig != Trig.TAN } }
    var beat by remember { mutableStateOf("STAND") }; var at by remember { mutableDoubleStateOf(-1.0) }; val stood = remember { mutableIntStateOf(0) }; var named by remember { mutableStateOf(true) }; var note by remember { mutableStateOf("") }; val picks = remember { mutableStateListOf<Role>() }; var text by remember { mutableStateOf("") }; var said by remember { mutableDoubleStateOf(0.0) }; val q = remember { Told("name-it", 0.35, "cos", mapOf(Bug.SWAP to "sin")) }
    if (beat == "OWN") { AskView(stage, own) { stage.done(Keepsake("Opposite and adjacent depend on the corner you stand in. The hypotenuse never changes.", "sin A = cos(90° − A)", "6 ÷ 10 is sin 37° from one end and cos 53° from the other. 6 ÷ sin 30° = 12.")) }; return }
    // The figure keeps its own corner 0; which one you chose to stand in only moves the hat.
    fun mine(r: Role) = if (stood.intValue == 2) r.other else r
    val here = if (stood.intValue == 2) "53°" else "37°"; val there = if (stood.intValue == 2) "37°" else "53°"; val home = if (stood.intValue == 2) 1.0 else 0.0; val near = if (stood.intValue == 2) "8" else "6"
    fun arrive() { if (kotlin.math.abs(at - (1 - home)) < 0.12) { at = 1 - home; beat = "SWAP"; sounds.good() } }
    val low = shared.job.trig.low
    Place(t, when (beat) { "STAND" -> note.ifEmpty { "Tap a 'sharp' corner of this triangle, and stand in it." }; "ACROSS" -> note.ifEmpty { "Tap the side that runs 'across' from you: you don't touch it." }; "LONG" -> note.ifEmpty { "Now tap the side across from the 'square' corner: it is always the longest." }; "THIRD" -> "The last side runs from you to the square corner: 'adjacent', next to you."; "WALK" -> "Drag the hat to the 'other' sharp corner, and watch the names."; "SWAP" -> "Two names changed places! Only the 'hypotenuse' kept its name."
            "NAME" -> note.ifEmpty { "From your first corner, $near ÷ 10 was 'sin $here'. What is it called from here?" }; "SAME" -> if (named) "'sin $here = cos $there'. One fraction, seen from two ends." else "The $near is 'next to' you here, so it is cos: 'sin $here = cos $there'."
            "ELLA" -> "Ella has the 'hypotenuse', 10 cm. Is the 'opposite' longer or shorter?"; "ELLA2" -> "Shorter: 10 × sin 37° = '6 cm'."; "PICK" -> note.ifEmpty { "Your turn. Tap the side you 'have', then the one you 'want'." }; "SIZE" -> note.ifEmpty { "Opposite and hypotenuse: 'sin'. Is the '?' longer or shorter than 6?" }; "SUM" -> "Longer: each 1 cm of '?' gives only 0.5 cm across. How long is it?"; else -> if (shared.right(said)) "Yes: 6 ÷ 0.5 = '12 cm'. Longer, as you said." else shared.means(said) },
        when (beat) { "END" -> if (shared.right(said)) "" else "6 ÷ sin 30° = 12 cm"; "ELLA2" -> "0.6 cm across for each 1 cm of the long side."; else -> "" }, pads = 74, pad = { when (beat) {
            "THIRD" -> Go(t, "Next") { beat = "WALK"; note = "" }; "SWAP" -> Go(t, "Next") { beat = "NAME"; note = ""; stage.asked() }
            "WALK" -> { val step = if (home == 0.0) 0.125 else -0.125; Key("Walk on", if (home == 0.0) Icon.RIGHT else Icon.LEFT) { at = (at + step).coerceIn(0.0, 1.0); arrive() } }
            "NAME" -> Line { for (g in Trig.entries) Tag("${g.short} $there") { stage.answered(q, g.short, guess = 0.33, look = b1.look, stage = 2); named = g == Trig.COS; if (named) sounds.good() else sounds.thud(); note = ""; beat = "SAME" } }
            "SAME" -> Go(t, "Use it") { beat = "ELLA"; at = 0.0; note = "" }
            "ELLA" -> Line { for (w in listOf("Longer", "Shorter")) Tag(w) { if (w == "Shorter") { beat = "ELLA2"; sounds.good() } else { sounds.thud(); beat = "ELLA2" } } }; "ELLA2" -> Go(t, "My turn") { beat = "PICK"; picks.clear(); at = 0.0; note = "" }
            "SIZE" -> Line { for (w in listOf("Longer", "Shorter")) Tag(w) { if (w == "Longer") { beat = "SUM"; note = ""; stage.asked() } else { sounds.thud(); note = "The '${low.word}' is the longest side of all. So the '?' is ..." } } }
            "SUM" -> SumKeys(t, text, "cm", listOf(30), onText = { text = it }) { said = it; stage.answered(shared, shared.heard(it), shared.right(it), look = b3.look, stage = 3); if (shared.right(it)) sounds.good() else sounds.thud(); beat = "END" }
            "END" -> Go(t, "One alone") { beat = "OWN"; stage.asked() }; else -> {} } }) { area -> val mid = beat in setOf("SWAP", "WALK", "NAME", "SAME"); val job = beat in setOf("ELLA", "ELLA2"); val mine = beat in setOf("PICK", "SIZE", "SUM", "END")
        Floor(stage, beat, area, if (job) b2 else if (mine) b3 else b1, at, if (at < 0) "A triangle with a square corner, marked on a floor" else "Someone in a cane hat stands ${if (at < 0.02) "in one sharp corner" else if (at > 0.98) "in the other sharp corner" else "on the longest side"} of a triangle with a square corner",
            names = if (beat == "THIRD" || mid) Role.entries.toSet() else if (beat == "LONG") setOf(Role.OPP) else if (job) setOf(Role.OPP, Role.HYP) else if (mine && beat != "PICK") setOf(Role.OPP, Role.HYP) else emptySet(),
            numbers = if (beat == "NAME" || beat == "SAME") (if (stood.intValue == 2) mapOf(Role.ADJ to near, Role.HYP to "10") else mapOf(Role.OPP to near, Role.HYP to "10")) else if (job) mapOf(Role.HYP to "10 cm", Role.OPP to if (beat == "ELLA2") "6 cm" else "?") else if (mine) mapOf(Role.OPP to "6 cm", Role.HYP to if (beat == "END") "12 cm" else "?") else emptyMap(), lit = if (beat == "NAME" || beat == "SAME") setOf(mine(Role.OPP), Role.HYP) else picks.toSet().takeIf { mine } ?: emptySet(),
            degrees = if (beat == "NAME" || beat == "SAME" || beat == "SWAP") "37°" to "53°" else if (job) "37°" to "" else if (mine) "30°" to "" else "" to "",
            tapCorner = if (beat == "STAND") { c -> if (c == 1) { note = "That one is the 'square' corner. Stand in a 'sharp' one."; sounds.thud() } else { stood.intValue = c; at = if (c == 2) 1.0 else 0.0; note = ""; beat = "ACROSS"; buzz() } } else null,
            tapSide = when (beat) { "ACROSS" -> { r -> if (mine(r) == Role.OPP) { beat = "LONG"; note = ""; sounds.good() } else { sounds.thud(); note = "That side starts at your feet. Which one do you 'not' touch?" } }; "LONG" -> { r -> if (r == Role.HYP) { beat = "THIRD"; note = ""; sounds.good() } else { sounds.thud(); note = "That one touches the square corner. Tap the side 'across' from it." } }
                "PICK" -> { r -> if (r !in picks) { val want = if (picks.isEmpty()) Role.OPP else Role.HYP; if (r == want) { picks += r; buzz(); note = if (picks.size == 1) "You have the '${r.word}'. Now tap the one you 'want'." else ""; if (picks.size == 2) { beat = "SIZE"; note = "" } } else { sounds.thud(); note = if (r == Role.ADJ) "This side has no number and no '?'. Leave it out." else "That one has the '?'. First tap the side with a 'number'." } } }; else -> null },
            onWalk = if (beat == "WALK") { v -> at = v } else null, onRest = { arrive() }) } }

// ------------------------------------------------------------------------------------------------ depth 3: the partner corner

@Composable
private fun Partner(stage: Stage) { val t = Hue.court; val sounds = LocalSounds.current; val b = remember { Bare.of(stage, 35.0) }; val q = remember { Told("name-it", 0.45, "55", mapOf(Bug.SWAP to "35")) }; var beat by remember { mutableStateOf("OPEN") }; var at by remember { mutableDoubleStateOf(0.0) }; var text by remember { mutableStateOf("") }; var said by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }; val picks = remember { mutableStateListOf<Role>() }; var sum by remember { mutableStateOf("") }; var given by remember { mutableDoubleStateOf(0.0) }
    val job = remember { FindSide(Job(Role.HYP, Role.ADJ), 55, 8, Story.BARE, true) }; val own = remember { Make.only("find-side", stage.rng, stage.world, FindSide(Job(Role.ADJ, Role.OPP), 64, 9, Story.BARE, true)) { it is FindSide && it.story == Story.BARE && it.upper && it.job.divides } }
    LaunchedEffect(Unit) { stage.asked() }
    if (beat == "OWN") { AskView(stage, own) { stage.done(Keepsake("The two sharp corners share 90°. What one calls sine, its partner calls cosine.", "sin A = cos(90° − A)", "sin 35° = cos 55° = 0.57, one fraction from two ends. From 55°, 8 ÷ cos 55° = 13.9.")) }; return }
    fun arrive() { if (at > 0.88) { at = 1.0; beat = "SEE"; sounds.good() } }
    Place(t, when (beat) { "OPEN" -> "'sin 35°' is 0.57. From the 'other' sharp corner, of how many degrees is it the 'cosine'?"; "WALK" -> if (said == "55") "You said 55°. Drag the hat there and see if the names agree." else "You said $said°. Drag the hat to the other corner and look."; "SEE" -> "It is '55°' here, and the same side is now 'adjacent'. So sin 35° = cos 55°."; "WHY" -> "The square corner takes 90° of 180°. 'The rest' is shared: 35 + 55."
            "PICK" -> note.ifEmpty { "Stay at 55°. Tap the side you 'have', then the one you 'want'." }; "SIZE" -> note.ifEmpty { "Adjacent and hypotenuse: 'cos'. Longer or shorter than 8?" }; "SUM" -> "Each 1 cm of the '?' gives 0.57 cm of the 8. How long is it?"; else -> if (job.right(given)) "Yes: 8 ÷ cos 55° = '13.9 cm'." else job.means(given) },
        when (beat) { "END" -> if (job.right(given)) "sin 35° would do as well." else "8 ÷ cos 55° = 13.9 cm"; else -> "" }, pads = 74, pad = { when (beat) {
            "OPEN" -> SumKeys(t, text, "°", emptyList(), onText = { text = it }) { v -> said = dec(v, 1); stage.answered(q, said, look = b.look, stage = 3); beat = "WALK" }
            "WALK" -> Key("Walk on", Icon.RIGHT) { at = (at + 0.125).coerceAtMost(1.0); arrive() }
            "SEE" -> Go(t, "Next") { beat = "WHY" }; "WHY" -> Go(t, "A job from here") { beat = "PICK" }
            "SIZE" -> Line { for (w in listOf("Longer", "Shorter")) Tag(w) { if (w == "Longer") { beat = "SUM"; note = ""; stage.asked() } else { sounds.thud(); note = "The '?' is the hypotenuse: no side is longer. So it is ..." } } }
            "SUM" -> SumKeys(t, sum, "cm", listOf(55), onText = { sum = it }) { given = it; stage.answered(job, job.heard(it), job.right(it), look = b.look, stage = 3); if (job.right(it)) sounds.good() else sounds.thud(); beat = "END" }
            "END" -> Go(t, "One alone") { beat = "OWN"; stage.asked() }; else -> {} } }) { area -> val working = beat in setOf("PICK", "SIZE", "SUM", "END")
        // Seen from the far corner, the side drawn as OPP is the adjacent one.
        Floor(stage, beat, area, b, at, "Someone in a cane hat on a triangle with a square corner" + if (at < 0.02) ", standing at 35°" else if (at > 0.98) ", standing at the other sharp corner" else ", walking along the longest side", names = if (beat == "PICK") emptySet() else if (working) setOf(Role.ADJ, Role.HYP) else Role.entries.toSet(), numbers = if (working) mapOf(Role.OPP to "8 cm", Role.HYP to if (beat == "END") "13.9 cm" else "?") else emptyMap(), lit = if (beat == "OPEN" || beat == "WALK" || beat == "SEE") setOf(Role.OPP, Role.HYP) else if (working) picks.map { if (it == Role.HYP) it else it.other }.toSet() else emptySet(),
            degrees = (if (working) "" else "35°") to if (beat == "OPEN" || beat == "WALK") "" else "55°", tapSide = if (beat == "PICK") { r -> val mine = if (r == Role.HYP) r else r.other; if (mine !in picks) { val want = if (picks.isEmpty()) Role.ADJ else Role.HYP; if (mine == want) { picks += mine; if (picks.size == 2) { beat = "SIZE"; note = "" } else note = "You have the 'adjacent' side. Now tap the one you 'want'." } else { sounds.thud(); note = if (mine == Role.OPP) "This side has no number and no '?'. Leave it out." else "That one has the '?'. First tap the side with a 'number'." } } } else null, onWalk = if (beat == "WALK") { v -> at = v } else null, onRest = { arrive() }) } }
