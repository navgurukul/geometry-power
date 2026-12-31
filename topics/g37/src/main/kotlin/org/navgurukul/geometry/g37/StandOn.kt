package org.navgurukul.geometry.g37

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Dot
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Part
import org.navgurukul.geometry.core.geo.SameAngle
import org.navgurukul.geometry.core.geo.SameLength
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.display
import androidx.compose.ui.unit.sp

// What is it standing on? Stones, planks, brackets and one sack of sand.

internal const val RULE = "A claim is certain when everything under it is certain, all the way down to what is given."
/** The whole argument in signs, for the Rule Book. */
internal fun signs(c: Cast, from: Collection<Int>, proof: List<Rule>) = (if (proof.isEmpty()) c.list(from) else c.list((from + (if (proof.any { c.model.seen in it.legs }) listOf(c.model.seen) else emptyList())).distinct()) + proof.joinToString("") { " ⇒ ${c.said[it.out]} (${it.br.code})" })

@Composable internal fun StandOn(stage: Stage) { var at by remember { mutableIntStateOf(0) }; var kept by remember { mutableStateOf<Keepsake?>(null) }
    val beats = remember { when { stage.depth <= 2 -> listOf("first"); stage.depth == 3 -> listOf("free", "loop"); else -> listOf("loop", "spare") } }
    val end: (Keepsake?) -> Unit = { k -> if (k != null) kept = k; if (at < beats.lastIndex) at++ else stage.done(kept) }
    key(at) { when (beats[at]) { "first" -> FirstSet(stage, end); "free" -> FreeSet(stage, end); "loop" -> LoopSet(stage, end); else -> SpareSet(stage, end = end) } } }

/** Two lengths of the figure laid side by side, growing and shrinking with it. */
@Composable internal fun TwoBars(cast: Cast, fact: Int, ps: List<P>, air: Air, most: Double) { val f = cast.facts[fact] as SameLength; val fig = cast.fig(ps); val a = f.x.size(fig); val b = f.y.size(fig); val set = rememberGeo()
    Canvas(Modifier.fillMaxWidth().height(46.dp).semantics { contentDescription = if (kotlin.math.abs(a - b) / maxOf(a, b) < 0.01) "${f.x} and ${f.y} are equally long" else "${if (a > b) f.x else f.y} is longer than ${if (a > b) f.y else f.x}" }) { val d = 1.dp.toPx(); val room = size.width - 70 * d
        for ((i, x) in listOf(f.x.say() to a, f.y.say() to b).withIndex()) { val y = 3 * d + i * 22 * d; write(set, x.first, Offset(24 * d, y + 9 * d), 40 * d, 16f, air.ink); drawRoundRect(if (i == 0) Hue.gold else Hue.wood, Offset(50 * d, y + 2 * d), Size((room * x.second / most).toFloat(), 14 * d), CornerRadius(4 * d)); drawRoundRect(air.ink.copy(alpha = 0.7f), Offset(50 * d, y + 2 * d), Size((room * x.second / most).toFloat(), 14 * d), CornerRadius(4 * d), style = androidx.compose.ui.graphics.drawscope.Stroke(1.4f * d)) } } }

/** From paint, to a second stone, to a bracket with legs that reach the floor. */
@Composable private fun FirstSet(stage: Stage, end: (Keepsake?) -> Unit) { val sounds = LocalSounds.current; val cast = remember { Cast.of(Model.KITE, stage.pose(), stage.rng, plain = true) }; val m = cast.model
    val corner = remember { m.id("∠BAC = ∠DAC") }; val side = remember { m.id("AB = AD") }; val top = remember { m.id("CB = CD") }; val rig = remember { Rig(cast, listOf(corner), top).also { it.under = Under.PAINT } }
    var step by remember { mutableStateOf("bet") }; var bet by remember { mutableStateOf(false) }; val drop = rememberRun(stage.still); val lean = rememberRun(stage.still); val flash = rememberRun(stage.still)
    val broken = remember { cast.at(m.bend(bit(corner), top)!!.ps) }; val a = cast.even[0]; val c = cast.even[2]; val sideOf = remember { if ((c - a) cross (cast.even[1] - a) > 0) 1.0 else -1.0 }; var pulled by remember { mutableStateOf(0.0) }
    val kites = remember { List(40) { cast.at(m.other(stage.rng)) } }
    fun pull(g: Char, to: P) { val l = (c - a).len; val mirror = { p: P -> Pull.twin(a, c, p) }; val b = when (g) { 'B' -> to; 'D' -> mirror(to); else -> { val u = (c - a).unit; val k = (pulled / (0.6 * l)).toInt(); a + u * (l * listOf(0.62, 0.3, 0.8)[k % 3]) + u.left * (sideOf * l * listOf(0.24, 0.42, 0.33)[k % 3]) } }.let { Pull.keep(a, c, it, sideOf) }; pulled += (b - rig.ps[1]).len.coerceAtLeast(if (g == '!') 0.6 * l else 0.0); rig.ps = listOf(a, b, c, mirror(b)) }
    /** Before anything was taught: does the plank follow from the one stone? */ val first = remember { Certain(cast, listOf(corner), listOf(corner, top), like = Bug.LOOKS) }; LaunchedEffect(Unit) { stage.asked() }
    fun fall() { stage.answered(first, first.say(if (bet) first.facts else first.given), !bet, guess = 0.5, look = first.look, stage = 2); drop.go(1500) { lean.go(1000) { step = "fallen" } } }
    val say = when (step) { "bet" -> "One stone is given, and the plank 'CB = CD' stands on it. Will it hold the sack?"; "falling" -> if (bet) "You say it will hold." else "You say it will fall."
        "fallen" -> "The leg was only 'paint'. The stone is still true, yet CB and CD are not equal."; "pull" -> if (pulled < 0.01) "Now 'AB = AD' is given too. Pull B or D: can you make CB and CD differ?" else if (pulled < 0.55 * (c - a).len) "Keep pulling. Can CB and CD ever differ?" else "They stay equal, wherever you pull. But why?"
        "legs" -> when { rig.note.isNotEmpty() -> rig.note; rig.br == null -> "Show first that the two triangles match. Choose a 'bracket': it says what it needs."; rig.full && rig.under == Under.NOTHING -> "The two triangles match. Pull a post from them up to 'CB = CD'."; rig.under == Under.TWINS -> "It all reaches the floor. Drop the sack."; rig.legs.all { it == null } -> "Pull a post up from a stone into a socket that fits."
            rig.br == Br.SAS && m.seen !in rig.floor && rig.legs.count { it != null } == 2 -> "One side is missing. Tap a side in the picture that is in 'both' triangles."; rig.br != Br.SAS && floorDone(rig) -> "${if (rig.br == Br.SSS) "The third side would be CB = CD itself" else "A second corner is not given"}. Try another bracket."; m.seen in rig.floor -> "AC is in both, so it is a stone too. Fill every socket."; else -> "Good. Fill the other sockets." }
        "held" -> "It holds. These two stones carry 'CB = CD'."; else -> "Forty other kites on the same two stones, and it held in each. You knew before you looked: that is 'certain'." }
    Place(say, Air.STUDIO, high = 126, pad = { when (step) {
        "bet" -> Reach { Soft("It will hold", Air.STUDIO) { bet = true; step = "falling"; fall() }; Soft("It will fall", Air.STUDIO) { bet = false; step = "falling"; fall() } }
        "fallen" -> { TwoBars(cast, top, broken, Air.STUDIO, 9.5); Go("Lay another stone") { rig.under = Under.NOTHING; rig.lay(listOf(corner, side)); lean.set(0f); drop.set(0f); step = "pull"; sounds.thud() } }
        "pull" -> { TwoBars(cast, top, rig.ps, Air.STUDIO, 9.5); Go("Find out why", enabled = pulled > 0.55 * (c - a).len) { rig.ps = cast.even; step = "legs" } }
        "legs" -> { if (rig.under != Under.TWINS) Reach { for (b in listOf(Br.SAS, Br.SSS, Br.ASA)) Soft(b.plain, Air.STUDIO, rig.br == b, says = "Bracket ${b.plain}", size = 15) { if (rig.br != b) rig.mount(b) } } else Go("Drop the sack") { drop.go(1600) { step = "held" } } }
        "held" -> { Strip(rig.line + ", so CB = CD", Air.STUDIO, size = 15); Go("Try other kites") { step = "forty"; flash.go(4200, even = true) { sounds.good() } } }
        "forty" -> { Strip(rig.line + ", so CB = CD", Air.STUDIO, size = 15); Go("Go on", enabled = !flash.busy) { end(Keepsake(RULE, signs(cast, listOf(side, corner), m.prove(maskOf(listOf(side, corner)), top)!!), "Two stones, one bracket: CB = CD in every such kite.")) } } } }) { val size = constraints.box()
        val i by remember { derivedStateOf { (flash.v * 39).toInt() } }; LaunchedEffect(i, step) { if (step == "forty") rig.ps = kites[i] }
        SetScene(size, rig, step, drop, live = step == "legs" || step == "pull", storeys = if (step in listOf("bet", "falling", "fallen", "pull")) 1 else 2, share = if (step in listOf("bet", "falling", "fallen", "pull")) 0.56f else 0.4f, lean = lean, to = if (step == "falling" || step == "fallen") broken else null, grips = if (step == "pull") "BD" else "", onPull = ::pull, marks = rig.stones,
            tapWall = if (step == "legs") { p: Part -> if (cast.facts[m.seen].parts().any { it == p }) { if (m.seen !in rig.raised) { rig.raised = listOf(m.seen); rig.note = ""; sounds.pop() } } else rig.note = "${p.say()} is a side of only one triangle." } else null, more = if (step == "forty") kites else if (step == "pull") Pull.reach(a, c, sideOf) else emptyList(), onLeg = { }) } }
/** Everything on the floor that fits is up, and a socket is still empty. */
private fun floorDone(r: Rig): Boolean = r.br != null && r.legs.withIndex().filter { it.value == null }.let { empty -> empty.isNotEmpty() && r.floor.none { f -> f !in r.legs && empty.any { r.cast.model.goes(f, r.br!!.needs[it.index]) != null } } } && r.cast.model.seen in r.floor

/** No steps to follow: two stones, four brackets, and the top is yours to hold up. */
@Composable private fun FreeSet(stage: Stage, end: (Keepsake?) -> Unit) { val sounds = LocalSounds.current; val cast = remember { Cast.of(Model.BOW, stage.pose(), stage.rng) }; val m = cast.model; val given = remember { listOf(m.id("AM = DM"), m.id("BM = CM")) }; val top = remember { m.id("AB = CD") }
    val rig = remember { Rig(cast, given, top) }; val drop = rememberRun(stage.still); var held by remember { mutableStateOf(false) }; val x = cast.rows[0][1]; val goal = cast.said[top]
    val say = when { held -> "It holds. '$goal' is certain, and nobody measured it."; rig.note.isNotEmpty() -> rig.note; rig.under == Under.TWINS -> if (rig.joint?.br?.holds == true) "Everything reaches the floor. Drop the sack." else "Will this bracket hold? Drop the sack."; rig.full -> "Now pull a post from the matching triangles up to '$goal'."
        rig.br == null -> "Two stones are given. Hold up '$goal' with them: first choose a 'bracket'."; m.seen !in rig.floor -> "Pull posts up from the stones. Something at the crossing helps too: tap it."; else -> "Fill every socket, or try another bracket." }
    Place(say, Air.STUDIO, high = 126, pad = { if (held) { Strip(rig.line + ", so $goal", Air.STUDIO, size = 15); Go("Go on") { end(Keepsake(RULE, signs(cast, given, m.prove(maskOf(given), top)!!), "I built what holds up $goal.")) } }
        else if (rig.under == Under.TWINS) Go("Drop the sack", enabled = !drop.busy) { drop.go(1600) { if (rig.fate == Fate.HOLDS) { held = true; sounds.good() } else { rig.under = Under.NOTHING; rig.mount(null); drop.set(0f); rig.note = "That bracket slid off: these pieces do not fix a triangle." } } }
        else Reach { for (b in listOf(Br.SAS, Br.SSS, Br.ASA, Br.AAS)) Soft(b.plain, Air.STUDIO, rig.br == b, says = "Bracket ${b.plain}", size = 14) { if (rig.br != b) rig.mount(b) } } }) {
        SetScene(constraints.box(), rig, if (held) "held" else "build", drop, live = !held && !drop.busy, marks = given, tapWall = if (held) null else { p: Part -> if (p is Dot) { if (m.seen !in rig.raised) { rig.raised = listOf(m.seen); rig.note = "Two straight lines cross at $x, so ${cast.said[m.seen]}. Anyone can see that."; sounds.pop() } } else rig.note = "${p.say()} is a side of only one triangle." }) } }

/** Two planks that hold up each other. */
@Composable private fun LoopSet(stage: Stage, end: (Keepsake?) -> Unit) { val sounds = LocalSounds.current; val cast = remember { Cast.of(Model.KITE, stage.pose(), stage.rng, plain = stage.depth < 4) }; val m = cast.model; val given = remember { m.id("AB = AD") }; val top = remember { m.id("CB = CD") }; val goal = cast.said[top]
    val rig = remember { Rig(cast, listOf(given), top).also { it.raised = listOf(m.seen); it.mount(Br.SSS, listOf(given, m.seen, null)) } }; val drop = rememberRun(stage.still); val lean = rememberRun(stage.still); var sunk by remember { mutableStateOf(false) }; val to = remember { cast.at(m.bend(bit(given), top)!!.ps) }; val loop = top in rig.legs
    val say = when { sunk -> "Both sank. Each plank waited for the 'other' one, and neither reached the floor."; rig.note.isNotEmpty() -> rig.note; rig.under == Under.TWINS && loop -> "Every socket is full, and it looks solid. Drop the sack."; loop -> "Now the triangles match. Pull a post from them up to '$goal'."; else -> "One socket still wants a side. Pull a post to it from the plank '$goal'." }
    Place(say, Air.STUDIO, high = 126, pad = { if (sunk) { Strip("$goal, so the triangles match, so $goal", Air.STUDIO, size = 15); Go("Go on") { end(Keepsake("Never use the ending to show the ending. Every leg must reach what is given.", "$goal ⇒ ${cast.said[m.twins]} ⇒ $goal", "Two planks that held each other sank together.")) } } else Go("Drop the sack", enabled = rig.under == Under.TWINS && loop && !drop.busy) { drop.go(1700) { lean.go(900) { sunk = true } } } }) {
        SetScene(constraints.box(), rig, if (sunk) "sunk" else "loop", drop, live = !sunk && !drop.busy && drop.v == 0f, loops = !loop, marks = listOf(given), lean = lean, to = to) } }

/** One stone must be given away. The rest may find another way. */
@Composable internal fun SpareSet(stage: Stage, model: Model = Model.KITE, given: List<String> = listOf("AB = AD", "CB = CD", "∠BAC = ∠DAC"), goes: String = "∠ABC = ∠ADC", end: (Keepsake?) -> Unit) { val sounds = LocalSounds.current; val cast = remember { Cast.of(model, stage.pose(), stage.rng) }; val m = cast.model; val stones = remember { given.map { m.id(it) } }; val top = remember { m.id(goes) }; val goal = cast.said[top]
    val q = remember { Spare(cast, stones, top, false) }; val first = remember { m.prove(maskOf(stones), top)!! }; val rig = remember { Rig(cast, stones, top).also { it.raised = listOf(m.seen); it.mount(Br.SSS, listOf(stones[0], stones[1], m.seen)); it.under = Under.TWINS } }
    var out by remember { mutableStateOf<Int?>(null) }; var tried by remember { mutableStateOf(emptySet<Int>()) }; val drop = rememberRun(stage.still); val lean = rememberRun(stage.still); var fell by remember { mutableStateOf(false) }; var to by remember { mutableStateOf<List<P>?>(null) }
    LaunchedEffect(Unit) { stage.asked() }
    fun take(f: Int) { if (out != null || f == m.seen) return; if (tried.isEmpty()) stage.answered(q, q.say(listOf(f)), f in q.spare, guess = 2 / 3.0, look = q.look, stage = 3); val left = stones - f; out = f; tried = tried + f; rig.lay(left); val p = m.prove(maskOf(left), top); sounds.pop()
        if (p != null) { val r = p.first { it.out == m.twins }; rig.mount(r.br, r.legs); fell = false; drop.go(1500) { sounds.good() } } else { to = cast.at(m.bend(maskOf(left), top)!!.ps); fell = true; drop.go(1500) { lean.go(800) } } }
    fun back() { rig.lay(stones); rig.mount(Br.SSS, listOf(stones[0], stones[1], m.seen)); rig.under = Under.TWINS; out = null; fell = false; drop.set(0f); lean.set(0f); to = null }
    val o = out; val all = tried.size == 3 && o == null
    val say = when { o != null && (drop.busy || lean.busy) -> "'${cast.said[o]}' is gone."; o != null && !fell -> "Without '${cast.said[o]}' it still stands, on another bracket: ${rig.br!!.plain}."; o != null -> "Without '${cast.said[o]}' it falls: the picture can now lean."; all -> "${cast.both(q.spare)}: either one could go. The other then carries the top."; tried.isEmpty() -> "The crew needs one stone back. Tap a stone that '$goal' can live without."; else -> "And another stone? Tap one you have not tried." }
    Place(say, Air.STUDIO, high = 126, pad = { if (o != null) { if (!fell) Strip(rig.line, Air.STUDIO, size = 15); Go("Put it back", enabled = !drop.busy && !lean.busy) { back() } } else if (all) Go("Go on") { end(Keepsake(RULE + " Often there is a second way.", signs(cast, listOf(stones[0], stones[1]), first), "I took stones away and saw which ones $goal needs.")) } }) {
        SetScene(constraints.box(), rig, "spare$out", drop, live = o == null, tapStone = if (all) null else ::take, marks = rig.stones, lean = lean, to = to) } }
