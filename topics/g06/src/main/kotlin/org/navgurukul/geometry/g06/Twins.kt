package org.navgurukul.geometry.g06

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import kotlin.math.min

private val LIGHT = Color(0xFFF7FBFF)
private val RED = Color(0xFFE4574F); private val BLUE = Color(0xFF2FA7C4)

/** Two sheets of film on a light table. Where both have ink it goes dark; where only one has, its own colour shows. */
@Composable internal fun LightTable(a: Edge, b: Edge, apart: Float, found: Boolean, modifier: Modifier, onDrag: ((Float) -> Unit)?, onTouch: ((Offset, View) -> Unit)?) { var size by remember { mutableStateOf(IntSize(1, 1)) }; var red by remember { mutableStateOf(false) }; val dp = LocalDensity.current.density; val still = LocalStill.current
    // Side by side the films must be small; one on the other they come up close, so the place where they part is easy to see.
    fun view(s: Size, go: Float = 0f) = View(Offset(s.width / 2, s.height / 2), min(1.55f * dp, min(s.width / 185f, s.height / 232f)).let { small -> val big = (min(s.width, s.height) - 84 * dp) / 100; small + (maxOf(big, small) - small) * (1 - (go * 2.5f).coerceIn(0f, 1f)) })
    Box(modifier.onSizeChanged { size = it }) { 
        Canvas(Modifier.fillMaxSize().testTag("films").semantics { contentDescription = if (apart > 0.05f) "Two films, side by side" else "Two films, one on the other" }.finger({ at -> red = at.x < size.width / 2f - 1f; true }, onMove = { _, by -> onDrag?.invoke((if (red) -1 else 1) * by.x / (size.width.coerceAtLeast(1) * 0.26f)) }, onUp = { at, tapped -> if (tapped) onTouch?.invoke(at, view(Size(size.width.toFloat(), size.height.toFloat()))) })) {
            drawRect(Color(0xFF4B4F57)); val m = 8 * dp; drawRect(Brush.radialGradient(listOf(Color.White, LIGHT, Color(0xFFDCE9F3)), center, this.size.maxDimension * 0.7f), Offset(m, m), Size(this.size.width - 2 * m, this.size.height - 2 * m)); val v = view(this.size, apart); val go = apart * this.size.width * 0.52f
            film(a, View(v.c - Offset(go * 0.5f, go * 0.34f), v.k), RED, apart); film(b, View(v.c + Offset(go * 0.5f, go * 0.34f), v.k), BLUE, apart)
            if (found) for (p in b.faults()) drawCircle(Shop.marigold, 24 * dp, v.at(p), style = Stroke(5 * dp)) }
        if (apart < 0.05f && onTouch != null) { val v = view(Size(size.width.toFloat(), size.height.toFloat())); b.faults().forEachIndexed { i, p -> Ear(if (i == 0) "where they part" else "where they part ${i + 1}", v.at(p)) { onTouch(v.at(p), v) } } } } }
private fun DrawScope.film(e: Edge, v: View, c: Color, apart: Float) { val dp = density; val q = e.rail.pts.map { v.at(it) }; val pad = 26 * dp; val r = Rect(q.minOf { it.x } - pad, q.minOf { it.y } - pad, q.maxOf { it.x } + pad, q.maxOf { it.y } + pad); drawRect(c.copy(alpha = 0.05f + 0.05f * apart), r.topLeft, r.size, blendMode = BlendMode.Multiply); drawRect(c.copy(alpha = 0.35f), r.topLeft, r.size, style = Stroke(1 * dp))
    drawPath(e.path(v), c, style = Stroke(8 * dp, join = StrokeJoin.Miter, miter = 5f), blendMode = BlendMode.Multiply) }

/** Three pairs. Ella does the first, you finish the second, the third is yours. */
@Composable internal fun OneThingWrong(stage: Stage) { val rng = stage.rng; var round by remember { mutableIntStateOf(0) }
    val faults = remember { val hard = if (stage.suspects(GAP_FINE) > 0.5) listOf(Fault.SOFT, Fault.BENT, Fault.GAP) else listOf(Fault.GAP, Fault.BENT, Fault.SOFT); hard }
    if (round > 2) { val p = remember { WhatBroke(Makes.one(rng, listOf(Fault.SOFT, Fault.GAP, Fault.BENT, null).random(rng), stage.pose())) }; Question(stage, p, "Keep this") { stage.done(Keepsake("Test one word at a time. One that fails is enough.", "closed, straight, 3 sides", "Near twins differ in one word only.")) }; return }
    val base = remember(round) { Makes.one(rng, null, stage.pose().copy(thin = 0.1)) }; val bad = remember(round) { base.spoil(faults[round], rng, 1.0) }; val p = remember(round) { WhatBroke(bad) }
    var apart by remember(round) { mutableFloatStateOf(1f) }; var found by remember(round) { mutableStateOf(false) }; var word by remember(round) { mutableStateOf<String?>(null) }; var slips by remember(round) { mutableIntStateOf(0) }; var helped by remember(round) { mutableStateOf(false) }; var pulled by remember(round) { mutableFloatStateOf(1f) }; var held by remember(round) { mutableStateOf(false) }; val slow = slowly(apart, if (held) 60 else 700); val shown = if (held) apart else slow; val sound = LocalSounds.current; val wait = if (stage.still) 10L else 1100L; val on = apart < 0.05f
    LaunchedEffect(round) { stage.asked(); if (round == 0) { delay(wait); apart = 0f; delay(wait * 3 / 2); found = true; delay(wait); word = p.answer } else if (round == 1) { delay(wait / 2); apart = 0f } }
    // Anywhere along the lines that part is right, not only the middle of them.
    val dp = LocalDensity.current.density
    fun hold(at: Offset, v: View) { if (!on || found || round == 0) return; val p = v.back(at); if (disagree(base, bad, p, 22.0 * dp / v.k)) { found = true; sound.pop(); stage.asked() } else slips++ }
    val say = when { round == 0 -> if (!on || !found) "Watch me. Two films, one on the other: where do they 'part'?" else if (word == null) "There. Only one of them does that." else "The blue one is not '${p.answer}'. One word is enough."
        !on -> "Your turn. Slide them together."; !found && slips > 0 -> "Look for a line with only 'one' colour: all red, or all blue."; !found -> "Touch the place where they 'part'."; word == null -> "Which word does the 'blue' one break there?"; word == p.answer -> "'${cap(word!!)}' it is. The red one keeps all three words."; else -> "'${cap(word!!)}' still holds. Look in the ring: it is not '${p.answer}'." }
    Table(say, foot = { if (round == 0) 0.dp else mainHigh() }, pad = { if (word != null) MainButton(if (round == 0) "I will finish one" else if (round == 1) "Now all of it" else "One alone", { round++ }) else if (round > 0 && !on) QuietButton("Slide them together", { held = false; pulled = 0f; apart = 0f })
        else if (!found && slips > 1) QuietButton("Show me", { found = true; helped = true; sound.pop(); stage.asked() })
        else if (round > 0) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (w in listOf(CLOSED, STRAIGHT, THREE)) Word(w, Lit.OFF, Modifier.weight(1f), onTap = if (!found) null else fun() { word = w; if (w == p.answer) sound.good(); stage.answered(p, w, hints = (if (round == 1) 1 else 0) + if (helped) 1 else 0, guess = 1 / 3.0, look = bad.look, stage = 2) }) } }) {
        LightTable(base, bad, shown, found, Modifier.fillMaxWidth().tall(360), if (round == 2 && !found) { d -> pulled = (pulled + d).coerceIn(0f, 1f); held = true; apart = if (pulled < 0.12f) 0f else pulled } else null, { at, v -> hold(at, v) })
        if (word != null) { Tape(bad.tape()); Words(if (bad.open) Lit.OUT else Lit.ON, if (bad.straight) Lit.ON else Lit.OUT, if (bad.sides == 3) Lit.ON else Lit.OUT, sides = bad.sides) } } }
