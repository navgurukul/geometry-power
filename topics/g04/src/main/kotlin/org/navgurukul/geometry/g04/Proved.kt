package org.navgurukul.geometry.g04

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.min

private object Wall { val stone = Brush.verticalGradient(listOf(Color(0xFFF3E2BF), Color(0xFFDDBD88))); val ink = Color(0xFF3B2A17); val blue = Color(0xFF1F5E8C); val blueLow = Color(0xFF143F60); val clay = Color(0xFFB4502E); val groove = Color(0xFF7A5C33); val paint = listOf(Color(0xFFE8B23F), Color(0xFF4FA3A0), Color(0xFFD9704A), Color(0xFF7C93C9)) }
private const val LETTERS = "abcd"
/** A tile that says two corners side by side make 180°. It rests on the line whose side they fill. */
internal data class Tile4(val i: Int) { val j get() = (i + 1) % 4; val corners get() = setOf(i, j); val text get() = listOf(i, j).sorted().joinToString(" + ") { "${LETTERS[it]}" }; /** Bending this ray breaks the tile, and bending any other does not. */ fun breaks(ray: Int) = (ray - i).mod(2) == 0 }
/** What two tiles prove together: the two corners left over when the shared one is taken from both. Null when they share none. */
internal fun proves(a: Tile4, b: Tile4): Pair<Int, Int>? = if (a == b) null else (a.corners intersect b.corners).singleOrNull()?.let { s -> ((a.corners - s).single() to (b.corners - s).single()).let { (x, y) -> minOf(x, y) to maxOf(x, y) } }

/** Two proofs that a = c, side by side. They differ in one reason: the one that [holds] leans on two straight lines, the other on what it wants to show. */
internal class Pair4(val over: Int, val holds: Int) { private val one = "a + ${LETTERS[over]} = 180°"; private val two = "${LETTERS[over]} + c = 180°"
    val texts = List(2) { if (it == holds) "$one: one side of a line\n$two: one side of a line\nSo a = c" else "$one: one side of a line\n$two: because a = c\nSo a = c" } }

/**
 * Five hundred crossings were measured, and none of that settles the next one. Two tiles that share a corner settle all of them, and then one line is bent to see what the proof stood on.
 * At depth four it begins with two proofs, one of which goes round in a circle. Then nobody takes the shared corner away for the learner: they say themselves which two corners are left, and the last question wants a reason at every step.
 */
@Composable
internal fun ProvedWay(stage: Stage) { var step by remember { mutableIntStateOf(0) }; var tiles by remember { mutableStateOf(listOf<Tile4>()) }; val m = remember { crossing(listOf(50, 55, 65, 115, 125, 130).random(stage.rng)) }
    when (step) { 0 -> if (stage.depth >= 4) Judge(stage, m) { step = 1 } else Vote(stage) { step = 1 }; 1 -> Build(stage, m) { tiles = it; step = 2 }; 2 -> BendIt(stage, m, tiles) { step = 3 }; else -> AskView(stage, remember { val deep = stage.depth >= 4; val want = if (deep) stage.level().coerceIn(0.8, 0.9) else stage.level().coerceIn(0.6, 0.7); made({ !deep || it.everyStep }) { Make.near(stage.rng, want, stage.world, "reason-chain") } }) { stage.done(keep(m)) } } }

@Composable
private fun Vote(stage: Stage, next: () -> Unit) { var said by remember { mutableStateOf<Boolean?>(null) }; val sounds = LocalSounds.current; val set = rememberGeo(); val many = remember { List(29) { stage.rng.nextInt(20, 160) to stage.rng.nextInt(180) } }
    val say = when (said) { null -> Told("Corners across matched 500 times. Does that settle the next one?"); true -> Told("It makes it likely. But nothing yet says the next one must match."); else -> Told("Right. Measuring only tells about what was measured.") }
    Shore(say.say, Wall.stone, light = false, lines = 3, ink = Wall.ink, more = say.more, foot = 56.dp, pad = { if (said == null) Bar { Card("Yes, 500 is enough", size = 16f) { said = true; sounds.pop() }; Card("No", Modifier, size = 16f) { said = false; sounds.pop() } } else Go("Settle them all", light = false, onClick = next) }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "A wall of measured crossings, each with a tick, and one with a question mark" }) { val g = min(W / 5.4f, H / 6.4f); val left = W / 2 - 2 * g; val top = H / 2 - 2.5f * g
            for (k in 0 until 30) { val c = Offset(left + (k % 5) * g, top + (k / 5) * g); if (k == 17) { drawCircle(Wall.clay, g * 0.46f, c); tag(set, "?", c, 26f, Color.White, Color.Transparent) } else { val (a, t) = many[if (k > 17) k - 1 else k]; val r = g * 0.38f; for (x in listOf(t, t + a)) drawLine(Wall.groove, c - ray(x) * r, c + ray(x) * r, 2.2f * d, StrokeCap.Round); tick(c + Offset(g * 0.25f, g * 0.25f), 0.7f * d, Color(0xFF2C7A5B)) } } } } }

/** Which of two proofs holds? They read the same but for one reason. */
@Composable
private fun Judge(stage: Stage, m: Meet, next: () -> Unit) { val two = remember { Pair4(if (stage.rng.nextBoolean()) 1 else 3, stage.rng.nextInt(2)) }; var said by remember { mutableStateOf<Int?>(null) }; val sounds = LocalSounds.current; val set = rememberGeo(); val turn = remember { stage.turnFor(m, 0) }
    val say = when (said) { null -> Told("Two proofs that a = c, and only one holds. Which one?"); two.holds -> Told("Yes. The other one uses a = c to show that a = c."); else -> Told("That one uses a = c to show that a = c. So it shows nothing.") }
    Shore(say.say, Wall.stone, Modifier.semantics { shows(two) }, light = false, ink = Wall.ink, foot = 236.dp, pad = { for (i in 0..1) Card(two.texts[i], Modifier.fillMaxWidth(), picked = said == i, on = said == null || i == two.holds, size = 15f) { if (said == null) { said = i; if (i == two.holds) sounds.good() else sounds.thud() } }; Go("Build one yourself", said != null, light = false, onClick = next) }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = fitU(W, H, 128f, d); val l = Lines.of(Offset(W / 2, H / 2), 118 * u, u, m, turn)
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Two straight lines cross. Going round, the corners are a, b, c and d." }) { carved(l, set, if (said != null) setOf(0, 2) else emptySet(), if (said != null) listOf(Tile4(if (two.over == 1) 0 else 3), Tile4(if (two.over == 1) 1 else 2)) else emptyList()) } } }

/** Letters instead of numbers. Two neighbours make a tile that holds; two across make one that has nothing to stand on yet. */
@Composable
private fun Build(stage: Stage, m: Meet, next: (List<Tile4>) -> Unit) { val deep = stage.depth >= 4; val aim = if (deep) 1 to 3 else 0 to 2; val sounds = LocalSounds.current; val set = rememberGeo(); val turn = remember { stage.turnFor(m, 0) }; var on by remember { mutableStateOf<Int?>(null) }; var tiles by remember { mutableStateOf(listOf<Tile4>()) }; var weak by remember { mutableStateOf<String?>(null) }; var missed by remember { mutableStateOf(false) }; var fused by remember { mutableStateOf<Pair<Int, Int>?>(null) }; val fall = remember { Animatable(0f) }; val fuse = remember { Animatable(0f) }
    LaunchedEffect(weak) { if (weak != null) { fall.snapTo(0f); if (stage.still) fall.snapTo(1f) else fall.animateTo(1f, tween(900)) } }; LaunchedEffect(fused) { if (fused != null) { if (stage.still) fuse.snapTo(1f) else fuse.animateTo(1f, tween(800)) } }
    val goal = if (tiles.size == 2) proves(tiles[0], tiles[1]) else null; val shared = goal?.let { (tiles[0].corners intersect tiles[1].corners).single() }
    fun pick(i: Int) { if (fused != null) return; val o = on; if (o == null || o == i) { on = if (o == i) null else i; weak = null; sounds.note(300.0 + 45 * i, 150, 0.2f); return }; on = null
        if (deep && goal != null) { if (setOf(o, i) == setOf(goal.first, goal.second)) { fused = goal; sounds.good() } else { missed = true; sounds.thud() }; return }
        if ((o - i).mod(2) == 0) { weak = listOf(o, i).sorted().joinToString(" = ") { "${LETTERS[it]}" }; sounds.thud(); return }; val t = Tile4(if ((o + 1) % 4 == i) o else i); if (t in tiles) return; if (tiles.size == 2) tiles = tiles.drop(1); tiles = tiles + t; weak = null; sounds.pop() }
    val say = when { fused != null -> (if (fused == (0 to 2)) "a and c" else "b and d").let { Told(if (fused == aim) "So $it are equal, in every crossing there will ever be." else "So the other pair, $it, is equal in every crossing there will ever be.") }; weak != null -> Told(if (weak == "${LETTERS[aim.first]} = ${LETTERS[aim.second]}") "That is what we want to show, so it cannot hold itself up." else "Nobody has shown that yet, so it holds nothing up.", "Tap two that hold for sure."); goal != null && deep -> Told(if (missed) "Rub ${LETTERS[shared!!]} out of both tiles. What is left in each?" else "Take ${LETTERS[shared!!]} away from both. Which two corners must now be equal?"); goal != null -> Told("Both tiles have ${LETTERS[shared!!]}. Take it away from both, and the rest must match."); tiles.size == 2 -> Told("Both hold, but they share no corner. Make a tile that shares one."); on != null -> Told("Corner ${LETTERS[on!!]}, and which other one?"); tiles.size == 1 -> Told("That holds: one side of a line. Make a second one that shares a corner."); else -> Told("Show that ${LETTERS[aim.first]} = ${LETTERS[aim.second]} with no numbers.", "Tap two corners that must make 180°.") }
    Shore(say.say, Wall.stone, light = false, lines = 3, ink = Wall.ink, more = say.more, foot = 56.dp, pad = { if (fused != null) Go("Go on", light = false) { next(tiles) } else if (goal != null && !deep) Go("Take ${LETTERS[shared!!]} away from both", light = false) { fused = goal; sounds.good() } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val shelf = 74 * d; val u = fitU(W, H - shelf, 128f, d); val c = Offset(W / 2, (H - shelf) / 2); val l = Lines.of(c, 118 * u, u, m, turn)
        Canvas(Modifier.fillMaxSize().testTag("wall").semantics { shows(m); contentDescription = "Two straight lines cut in stone. Corners a, b, c and d, going round." }.finger({ close(it, c, 126 * u) }, onUp = { p, tap -> if (tap) l.at(p)?.let(::pick) })) { carved(l, set, setOfNotNull(on) + (fused?.toList() ?: emptyList()), tiles)
            for (i in 0..1) { val r = slot(W, H, d, i, fuse.value); val t = tiles.getOrNull(i); if (t == null) { if (fused == null) drawRoundRect(Wall.groove.copy(alpha = 0.55f), r.topLeft, r.size, CornerRadius(9 * d), style = Stroke(1.6f * d)) } else if (fuse.value < 0.75f) slab(set, r, "${t.text} = 180°", d, 19f) }
            if (fused != null && fuse.value >= 0.75f) { val r = Rect(Offset(W / 2, H - 38 * d), 32 * d).let { Rect(it.center.x - 84 * d, it.top, it.center.x + 84 * d, it.bottom) }; slab(set, r, "${LETTERS[fused!!.first]} = ${LETTERS[fused!!.second]}", d, 28f, Wall.clay) }
            val x = weak; if (x != null && fall.value < 1f) { val k = fall.value; val r = Rect(W / 2 - 60 * d, H - 128 * d + 46 * d * k * k, W / 2 + 60 * d, H - 80 * d + 46 * d * k * k); slab(set, r, x, d, 22f, Wall.clay, crack = k) } }
        Here { for (i in 0..3) QuietSpot("Corner ${LETTERS[i]}" + if (i == on) ", chosen" else "", l.seat(set.box("b", 25f, d), i), 48.dp) { pick(i) } } } }
private fun slot(W: Float, H: Float, d: Float, i: Int, fuse: Float): Rect { val w = 150 * d; val x = W / 2 + (if (i == 0) -1 else 1) * (w / 2 + 6 * d) * (1 - min(fuse / 0.75f, 1f)); return Rect(x - w / 2, H - 64 * d, x + w / 2, H - 12 * d) }
/** A glazed tile. [crack] from 0 to 1 breaks it. */
private fun DrawScope.slab(set: GeoSetter, r: Rect, text: String, d: Float, size: Float, color: Color = Wall.blue, crack: Float = 0f) { val ro = CornerRadius(9 * d); drawRoundRect(Color(0x55000000), r.topLeft + Offset(0f, 3 * d), r.size, ro); drawRoundRect(color, r.topLeft, r.size, ro); drawRoundRect(Color(0x55FFFFFF), r.topLeft + Offset(3 * d, 3 * d), Size(r.width - 6 * d, r.height - 6 * d), CornerRadius(7 * d), style = Stroke(1.3f * d)); tag(set, text, r.center, size, Color(0xFFFFF8E6), Color.Transparent)
    if (crack > 0) { val p = scrap; p.rewind(); val n = 7; for (i in 0..n) { val x = r.left + r.width * (0.56f + 0.06f * (if (i % 2 == 0) 1 else -1)); val y = r.top + r.height * i / n; if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }; drawPath(p, Color(0xFFFFF1D0), style = Stroke((1.5f + 3.5f * min(1f, crack * 2)) * d, join = StrokeJoin.Round)) } }
/** Lines cut into the wall, with a painted mosaic in each corner. */
private fun DrawScope.carved(l: Lines, set: GeoSetter, hot: Set<Int>, tiles: List<Tile4>) { val u = l.u; for (i in 0..3) { val a = l.dir(i); val by = l.open(i); wedge(l.c, 92 * u, a, by, Wall.paint[i].copy(alpha = if (i in hot) 0.75f else 0.38f)); for (r in listOf(38f, 58f, 78f)) arcLine(l.c, r * u, a, by, Color(0x55FFF8E6), 1.6f * u); if (i in hot) arcLine(l.c, 92 * u, a, by, Wall.ink, 3 * u) }
    for ((k, t) in tiles.withIndex()) arcLine(l.c, (100 + 8 * k) * u, l.dir(t.i) + 3, l.open(t.i) + l.open(t.j) - 6, Wall.blue, 4 * u)
    for (i in 0..3) { drawLine(Color(0x88FFF6DD), l.c + Offset(1.5f * u, 2 * u), l.tip(i) + Offset(1.5f * u, 2 * u), 5 * u, StrokeCap.Round); drawLine(Wall.groove, l.c, l.tip(i), 5 * u, StrokeCap.Round); drawLine(Color(0xFF4A3619), l.c, l.tip(i), 2 * u, StrokeCap.Round) }; drawCircle(Color(0xFF4A3619), 5 * u, l.c); for (i in 0..3) number(l, i, set, "${LETTERS[i]}", 25f, Wall.ink, Color(0x99FFF6E0)) }

/** What stands on the wall while an end is bent. */
internal class Wall4(val tiles: List<Tile4>, val lines: Lines, val end: Int)
/** One end is about to be bent. Which tile stood on that line? */
@Composable
private fun BendIt(stage: Stage, m: Meet, tiles: List<Tile4>, next: () -> Unit) { val sounds = LocalSounds.current; val set = rememberGeo(); val turn = remember { stage.turnFor(m, 0) }; val end = remember { stage.rng.nextInt(4) }; var guess by remember { mutableStateOf<Int?>(null) }; val bend = rememberTaut(0.0, stage.still); var bent by remember { mutableStateOf(false) }; val hurt = tiles.indexOfFirst { it.breaks(end) }; val pair = proves(tiles[0], tiles[1])!!
    LaunchedEffect(Unit) { stage.asked() }
    fun say4(i: Int) { if (guess != null) return; guess = i; stage.answered(Small("reason-chain", 0.6, tiles[hurt].text), tiles[i].text, guess = 0.5, look = lookOf(m, turn, listOf(0)), stage = 4); sounds.pop() }
    fun pull(by: Double) { if (guess == null) return; bend.to(by, 0.7f, 500f); if (!bent && kotlin.math.abs(by) >= 12) { bent = true; sounds.thud() } }
    val name = tiles[hurt].text.replace(' ', '\u00A0'); val say = when { guess == null -> Told("The red end is about to be bent. Tap the tile that will crack."); !bent -> Told("Now pull the red end sideways, and watch the tiles."); else -> Told((if (guess == hurt) "Yes: " else "It was the other one: ") + "$name stood on that line.", "So the proof needs both lines straight.") }
    Shore(say.say, Wall.stone, light = false, lines = 3, ink = Wall.ink, more = say.more, foot = 56.dp, pad = { if (bent) Go("Go on", light = false, onClick = next) else if (guess != null) Card("Bend it for me") { pull(26.0) } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val shelf = 74 * d; val u = fitU(W, H - shelf, 128f, d); val c = Offset(W / 2, (H - shelf) / 2); val room = min(24.0, m.sizes.min() - 18.0)
        fun lines() = Lines(c, 118 * u, u, m.rays.mapIndexed { i, r -> r + turn + if (i == end) bend.at.coerceIn(-room, room) else 0.0 }, emptyList())
        val base = Lines.of(c, 118 * u, u, m, turn)
        Canvas(Modifier.fillMaxSize().testTag("wall").semantics { shows(Wall4(tiles, base, end)); contentDescription = "The same crossing. The end between ${LETTERS[(end + 3) % 4]} and ${LETTERS[end]} is red." }.finger({ p -> (0..1).firstOrNull { slot(W, H, d, it, 0f).contains(p) }?.let { say4(it) }; close(p, lines().tip(end), 44 * d) }, onMove = { p, _ -> pull(step(base.dir(end), dirOf(p - c)).coerceIn(-24.0, 24.0)) })) { val l = lines(); carved(l, set, if (bent) pair.toList().toSet() else emptySet(), if (bent) tiles.filterIndexed { i, _ -> i != hurt } else tiles)
            drawLine(Wall.clay, c, l.tip(end), 5 * u, StrokeCap.Round); if (bent) { drawLine(Wall.clay.copy(alpha = 0.45f), c, base.tip(end), 2 * u, StrokeCap.Round) }; drawCircle(Color.White, 12 * u, l.tip(end)); drawCircle(Wall.clay, 9.5f * u, l.tip(end))
            for (i in 0..1) { val r = slot(W, H, d, i, 0f); if (guess == i) drawRoundRect(Hue.gold, r.topLeft - Offset(4 * d, 4 * d), Size(r.width + 8 * d, r.height + 8 * d), CornerRadius(12 * d)); slab(set, r, "${tiles[i].text} = 180°", d, 19f, if (bent && i == hurt) Color(0xFF6F7F8B) else Wall.blue, if (bent && i == hurt) 1f else 0f) } }
        if (guess == null) Here { for (i in 0..1) QuietSpot("Tile ${tiles[i].text} = 180°", slot(W, H, d, i, 0f).center, 52.dp) { say4(i) } } } }
