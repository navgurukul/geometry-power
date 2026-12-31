package org.navgurukul.geometry.g06

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.EllaSays
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Stage

/** What came out of the last list of words. */
private class Drew(val words: Set<String>, val way: Way?, val edge: Edge, val verdict: String?, /** Whether this short list had not been found before. */ val fresh: Boolean)

/** Ella draws the strangest thing that still obeys. Stop her with words, then with as few as will do. */
@Composable internal fun FewestWords(stage: Stage) { val rng = stage.rng; val on = remember { mutableStateListOf<String>() }; var drew by remember { mutableStateOf<Drew?>(null) }; var turn by remember { mutableIntStateOf(0) }; val pen = remember { Animatable(1f) }; val lists = remember { mutableStateListOf<Set<String>>() }; val sound = LocalSounds.current; var check by remember { mutableStateOf(false) }; val deep = stage.depth > 3; var opened by remember { mutableStateOf(!deep) }; var tries by remember { mutableIntStateOf(0) }; var hint by remember { mutableStateOf<Pair<String, Boolean>?>(null) }; val shut = remember { mutableStateListOf<String>() }
    // Someone who comes back starts from the other end: the list is full, and works. What can never go?
    if (!opened) { WhichStays(stage) { found -> lists += found; on += MustStay.FULL; if (found.size > 1) check = true; opened = true }; return }
    if (check) { val p = remember { WordTest(WORD_TESTS.filter { it.size == 3 && it !in SHORTEST || it.size == 2 }.random(rng)) }; Question(stage, p, "Keep this") { stage.done(Keepsake("A good list of words lets in 'every' triangle and nothing else. Then drop the spare ones.", lists.firstOrNull()?.joinToString(" + ") ?: "closed + straight + 3 sides", if (shut.isEmpty()) "Take one word away, and strangers get in." else if (shut.size == 1) "The word '${shut[0]}' shuts real triangles out." else "The words '${shut[0]}' and '${shut[1]}' shut real triangles out.")) }; return }
    LaunchedEffect(turn) { if (turn > 0) { if (stage.still) pen.snapTo(1f) else { pen.snapTo(0f); pen.animateTo(1f, tween(1500, easing = LinearEasing)) }; if (drew?.edge?.isTriangle == true) sound.good() else sound.pop() } }
    val d = drew; val busy = pen.value < 1f; val short = d != null && d.words in SHORTEST; val now = on.toSet(); val stale = d != null && d.words != now
    fun draw() { val w = now; val v = if (w.isEmpty()) LETS_IN else verdict(w); val sneak = sneaks(w).isNotEmpty(); val way = oddest(w, rng, d?.way)
        val e = if (sneak) way.draw(w, rng) else if (v == WORKS) Makes.one(rng, null, stage.pose()).sized(200.0) else WordTest(w).counter(rng)
        drew = Drew(w, way, e, if (sneak) LETS_IN else v, w in SHORTEST && w !in lists); turn++; tries++; hint = null; if (w in SHORTEST && w !in lists) { lists += w; tries = 0 }; if (drew?.verdict == KEEPS_OUT) for (x in listOf(MATCH, LEVEL)) if (x in w && x !in shut) shut += x }
    val say = when { hint != null -> hint!!.let { (w, give) -> if (give) "Give her '$w', then let her draw." else "Take '$w' away, then let her draw." }
        d == null && deep -> if (lists.isEmpty()) "Take words away until 'nothing' is spare. Then let her draw." else "That is one short list. Now find 'another'."; d == null -> "Give Ella words, so that she draws a triangle and 'only' a triangle."; busy -> "She does 'exactly' what you say…"; stale -> "Now let her draw again."
        d.verdict == LETS_IN -> if (d.words.isEmpty()) "No words, so she drew anything at all." else "It obeys ${when (d.words.size) { 1 -> "your word"; 2 -> "both words"; else -> "all ${d.words.size} words" }}, and it is 'no' triangle. What would stop it?"
        d.verdict == KEEPS_OUT -> "Only triangles now. But this 'real' one is shut out: which word does that?"
        !short -> "Every triangle, nothing else! But something is 'spare': what could go?"
        lists.size == 1 -> if (deep) "Nothing spare. 'Three' short lists work: can you do it another way?" else "Nothing spare: take one away and strangers get in."
        !d.fresh -> if (lists.size == SHORTEST.size) "You have all 'three' short lists now." else "You have that list already. There is 'one' more."
        else -> if (CLOSED in d.words) "Another short list, and 'nothing' else gets by." else "Another short list! An open path with 3 sides has only '2' corners." }
    val enough = lists.size >= if (deep) 2 else 1
    Table(say, pad = {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (row in WORDS.chunked(3)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (w in row) Word(w, if (w in on) Lit.ON else Lit.OFF, Modifier.weight(1f), spare = true) { if (!busy) { hint = null; if (!on.remove(w)) on += w } } } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { if (enough && !stale && !busy) QuietButton("Test me", { check = true }) else if (!enough && tries > 3 && !busy && hint == null && nudge(now) != null) QuietButton("Help me", { hint = nudge(now) }); MainButton("Draw", { draw() }, enabled = !busy && (d == null || stale) && (d != null || on.isNotEmpty())) } }) {
        InkSheet(d?.edge, Modifier.fillMaxWidth().tall(248), pen.value)
        if (lists.isNotEmpty()) EllaSays("Short lists so far: " + lists.joinToString("; ") { it.joinToString(", ") } + ".", Modifier.fillMaxWidth(), EllaMood.PROUD)
        else if (d == null) EllaSays("I draw one line, and it never crosses itself.", Modifier.fillMaxWidth(), EllaMood.CURIOUS) } }

/** Four words that work. Take one away and Ella draws without it: three of them can go, and one can not. [onEnd] hears the short lists found on the way. */
@Composable private fun WhichStays(stage: Stage, onEnd: (List<Set<String>>) -> Unit) { val rng = stage.rng; val p = remember { MustStay() }; val gone = remember { mutableStateListOf<String>() }; var drew by remember { mutableStateOf<Edge?>(null) }; val pen = remember { Animatable(1f) }; var turn by remember { mutableIntStateOf(0) }; val sound = LocalSounds.current; var last by remember { mutableStateOf<String?>(null) }; val busy = pen.value < 1f; val found = p.answer in gone
    LaunchedEffect(Unit) { stage.asked() }; LaunchedEffect(turn) { if (turn > 0) { if (stage.still) pen.snapTo(1f) else { pen.snapTo(0f); pen.animateTo(1f, tween(1500, easing = LinearEasing)) }; if (last == p.answer) sound.good() else sound.pop() } }
    fun without(w: String) { if (busy || found || w == last) return; if (gone.isEmpty()) stage.answered(p, w, guess = 0.25, stage = 3); last = w; if (w !in gone) gone += w; val left = MustStay.FULL - w; drew = if (sneaks(left).isNotEmpty()) oddest(left, rng).draw(left, rng) else Makes.one(rng, null, stage.pose()).sized(200.0); turn++ }
    Table(when { last == null -> "Only triangles come from these four words. Which can 'never' go?"; busy -> "She draws without '$last'…"; found -> "Without '$last' this gets in. So '$last' can 'never' go!"; else -> "Without '$last' it is a triangle every time. So '$last' can go." },
        pad = { if (found && !busy) MainButton("Find a short list", { onEnd(gone.map { MustStay.FULL - it }.filter { it in SHORTEST }) }) else Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (row in MustStay.FULL.toList().chunked(2)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (w in row) Word(w, if (w == last) Lit.OFF else Lit.ON, Modifier.weight(1f), spare = true) { without(w) } } } }) {
        InkSheet(drew, Modifier.fillMaxWidth().tall(290), pen.value); if (drew == null) EllaSays("Tap a word, and I will draw without it.", Modifier.fillMaxWidth(), EllaMood.CURIOUS) } }
