package org.navgurukul.geometry.g35

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.min

private enum class High { BET, GROW, SAVE, STANDS, COULD, ALONE, WORDS }

/** How far the legs have given way under [load] bags a tile, when the clay holds 3. */
internal fun sagging(load: Double) = ((load - 3) * 0.95).coerceIn(0.0, 1.0)

/** For those who ask how far this goes: how tall can one stand, what thicker legs do, and where they stop helping. */
@Composable internal fun StandWay(stage: Stage) { val light = Light.WALL; val potter = rememberPotter(4.0, stage.still, turn = 30.0); val bench = rememberBench(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val dp = dp(1)
    var step by remember { mutableStateOf(High.BET) }; var typed by remember { mutableStateOf("") }; var bet by remember { mutableStateOf("") }; var been by remember { mutableStateOf(1.0) }; var held by remember { mutableStateOf(false) }; var raw by remember { mutableStateOf(1.0) }; var thought by remember { mutableStateOf<Boolean?>(null) }; var told by remember { mutableStateOf<Boolean?>(null) }
    val quest = remember { Make.without(Bug.STRONG, stage.rng, stage.world) }; LaunchedEffect(Unit) { stage.asked() }
    fun onto(s: High) { step = s; typed = ""; stage.asked() }
    if (step == High.WORDS) { WordsOnly(stage, quest, light) { stage.done(Keepsake("Same shape, k times as tall: each tile carries 'k times' as much. Thicker legs help, until the legs alone are too heavy.", "k³ ÷ k² = k", "Wet clay holds 3 bags a tile, so it stands up to 3 times as tall")) }; return }
    val k = potter.up.v; val w = potter.legs.v; val load = Grow.load(k, w); val sag = sagging(load)
    fun grow(v: Double) { val was = Grow.load(potter.up.v, potter.legs.v); for (x in Potter.Way.entries) potter.of(x).set(v); if (was <= 3.0 && Grow.load(v, 1.0) > 3.0) { sounds.thud(); buzz() }; if (v > been) been = v }
    fun thicken(v: Double) { potter.legs.set(v.coerceIn(1.0, 1.9)); if (Grow.load(4.0, potter.legs.v) <= 3 && was(load)) sounds.good() }
    val sum = if (step == High.SAVE || step == High.STANDS) "${soft(load)} bags a tile" else "${soft(k * k * k)} ÷ ${soft(k * k)} = ${soft(load)} a tile"
    val say = when (step) {
        High.BET -> "Wet clay holds '3 bags' a tile. How many times as tall can one stand?"
        High.GROW -> if (k > 3.02) "${soft(k)} bags on each tile: over 3, so its 'legs give way'." else if (been < 1.02) "Pull its 'back'. This time all three ways go together." else if (been < 3.3) "Its clay grows three ways, its feet only two. Go on, 'taller'." else if (bet == "3") "'3 times', just as you said. Any taller and it sags." else "It stood up to '3 times' as tall, not $bet. Any taller and it sags."
        High.SAVE -> if (w < 1.02) "64 bags on 16 tiles: '4 each'. Pull its 'legs' thicker, until it stands." else "Thicker legs press on more tiles. A little 'more'."
        High.STANDS -> "Legs '${soft(w)} times' as thick again, and it stands: under 3 bags a tile."
        High.COULD -> if (thought == null) "Could thick enough legs save one '15 times' as tall?" else "Take the legs alone. 1 bag in 5 is leg: how many of its '15 bags' a tile?"
        else -> "${if (told == true) "However thick, the legs alone press '3' a tile" else "15 ÷ 5 = '3' a tile for the legs alone, however thick"}. There is no room for a body${if (thought == false) ", as you said" else ""}." }
    Place(say, light, high = if (step == High.BET || step == High.COULD) 224 else 128, pad = { when (step) {
        High.BET -> { Line(typed, light, after = "times as tall"); Keys(typed, { typed = it }, light, 4); Go("Let us see", light, isRight(typed, 3.r) != null) { bet = asWritten(typed); val ok = isRight(typed, 3.r) == true; stage.answered(Plain("will-it-stand", 0.60, "3"), if (ok) "3" else bet, ok, guess = 0.4 /* a 3 stands in the question */, stage = 3); onto(High.GROW) } }
        High.GROW -> { Steps("×${soft(k)}", light, "Smaller", "Taller", k > 1, k < 4, { grow((Math.round(k * 2) - 1) / 2.0) }) { grow((Math.round(k * 2) + 1) / 2.0) }; Go("Save the ×4", light, been >= 3.45 && !held) { for (x in Potter.Way.entries) potter.of(x).go(4.0, 500); onto(High.SAVE) } }
        High.SAVE -> Steps("legs ×${soft(w)}", light, "Thinner", "Thicker", w > 1, w < 1.75, { thicken(w - 0.25) }) { thicken(w + 0.25); if (Grow.load(4.0, w + 0.25) <= 3) onto(High.STANDS) }
        High.STANDS -> Go("What about ×15?", light) { onto(High.COULD) }
        High.COULD -> if (thought == null) Reach { Pick("Yes, if thick enough", light) { thought = true; stage.asked() }; Pick("No, never", light) { thought = false; stage.asked() } } else { Line(typed, light, after = "of the 15 are leg"); Keys(typed, { typed = it }, light, 5); Go("Check", light, isRight(typed, 3.r) != null) { val ok = isRight(typed, 3.r) == true; told = ok; stage.answered(Plain("will-it-stand", 0.75, "3"), if (ok) "3" else asWritten(typed), ok, stage = 4); if (ok) sounds.good(); onto(High.ALONE) } }
        else -> Go("Now without a picture", light) { onto(High.WORDS) } } }) { area ->
        val g = remember(area, dp) { Ground(area, 4.0, dp, bench = if (area.height > 300 * dp) 0.17f else 0.13f) }; val one = remember(area, dp) { Ground(area, 1.0, dp, bench = 0.30f) }; fun see() = g.look(g.bigAt, potter)
        fun leg(): Offset { val v = see(); return v.at((0.17 + 0.105 * potter.legs.v) * potter.up.v, -0.135 * potter.up.v, 0.26 * potter.up.v) + Offset(16 * dp, 0f) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A clay elephant ${soft(k)} times as tall as the small one beside it${if (sag > 0) ", sagging" else ""}"; shown = Seen(step.name, potter.pull, load) }.fingerFor(step, { o -> val v = see(); val at = if (step == High.GROW) Knobs.at(Potter.Way.UP, v, Pull.all(potter.up.v).copy(sag = sagging(Grow.load(potter.up.v, potter.legs.v))), dp) else if (step == High.SAVE) leg() else null
            if (at != null && (at - o).getDistance() < 40 * dp) { held = true; raw = if (step == High.GROW) potter.up.v else potter.legs.v; true } else { potter.walking = true; potter.turn.set(potter.turn.v); true } },
            { _, by -> if (!held) potter.turn.set((potter.turn.v - by.x / dp * 0.5).coerceIn(-80.0, 80.0)) else if (step == High.GROW) { raw = (raw + Knobs.pulled(Potter.Way.UP, see(), by)).coerceIn(1.0, 4.1); val v = magnet(raw.coerceAtMost(4.0)); if (v != potter.up.v) grow(v) } else { raw = (raw + by.x / (130 * dp)).coerceIn(1.0, 1.9); potter.legs.set(raw) } },
            { _, _ -> if (held && step == High.GROW) grow(Math.round(potter.up.v * 2) / 2.0); if (held && step == High.SAVE && Grow.load(4.0, potter.legs.v) <= 3.0) { sounds.good(); onto(High.STANDS) }; held = false; potter.walking = false })) {
            with(bench) { if (step == High.BET) { // The small one, close up, and what its clay can hold.
                    val o = Offset(size.width * 0.33f, one.floor); room(one.floor, light, top = one.floor - 1.2f * one.u); stands(Look3(potter.turn.v, potter.lift, o, one.u), Pull(), 1.0, dressed = true); val s = min(34 * dp, one.u * 0.24f)
                    for ((x, n) in listOf(0.33f to 1, 0.76f to 3)) { val y = size.height - 16 * dp; drawRect(Color(0xFFFFD166), Offset(size.width * x - s * 0.8f, y), Size(s * 1.6f, 7 * dp)); for (i in 0 until n) brush.bag(this@Canvas, Look3(-24.0, 14.0, Offset(size.width * x, y - 3 * dp - i * s * 0.80f), s * 0.80f), -0.5f, -0.5f, 0f) }
                    geo(set, "puts 1", Offset(size.width * 0.33f + s * 2.2f, size.height - 26 * dp), display(18.sp, light.ink)); geo(set, "holds 3", Offset(size.width * 0.76f, size.height - 34 * dp - 2.9f * s), display(18.sp, light.hot)); return@with }
                if (step == High.COULD || step == High.ALONE) { // Too big for the workshop: only what holds it up is seen, or only that is left.
                    val v = min(size.width * 0.86f, (size.height - 30 * dp) / 0.70f); val f = size.height * 0.90f; room(f, light, top = 0f); val s = Look3(potter.turn.v, potter.lift, Offset(size.width * 0.53f, f), v); wheel(s, v * 0.62f, false)
                    brush.beast(this@Canvas, Figures.ELEPHANT, s, Pull(), only = { Figures.ELEPHANT.parts[it].leg }); if (thought == null) brush.beast(this@Canvas, Figures.ELEPHANT, s, Pull()) else brush.beast(this@Canvas, Figures.ELEPHANT, s, Pull(), alpha = 0.16f, only = { !Figures.ELEPHANT.parts[it].leg }); if (f - v * 0.84f > 36 * dp) geo(set, "×15", Offset(size.width * 0.12f, 22 * dp), display(26.sp, light.hot)); return@with }
                room(g.floor, light, top = g.floor - 4.3f * g.u); stands(g.look(g.small, potter), Pull(), 1.0, dressed = true); stands(see(), Pull(k, k, k, w, sag), k, dressed = step == High.STANDS || step == High.GROW && sag == 0.0 && k > 1) }
            if (step == High.GROW) knob(Knobs.at(Potter.Way.UP, see(), Pull.all(k).copy(sag = sag), dp), Offset(0f, 1f), held); if (step == High.SAVE) knob(leg(), Offset(1f, 0f), held)
            if (step == High.GROW || step == High.SAVE || step == High.STANDS) geo(set, sum, Offset(size.width / 2, (g.floor + size.height) / 2 + 4 * dp), display(22.sp, if (load > 3.001) light.hot else light.ink)) }
        if (step == High.GROW) Knob("knob up", "Pull its back up", Knobs.at(Potter.Way.UP, see(), Pull.all(k).copy(sag = sag), dp)) { grow(if (k < 4) (Math.round(k * 2) + 1) / 2.0 else 1.0) }
        if (step == High.SAVE) Knob("knob legs", "Pull its legs thicker", leg()) { thicken(w + 0.25); if (Grow.load(4.0, potter.legs.v) <= 3) onto(High.STANDS) } } }
private fun was(load: Double) = load > 3
