package org.navgurukul.geometry.g38

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage

// "Which pages can you take?": the learner's own Rule Book, tried on two new grounds.

@Composable internal fun PackRules(stage: Stage) = if (stage.depth <= 2) Packing(stage) else Foretell(stage)

/** What a page may lean on. A ground changes one of them, and takes away the pages that need it. */
internal enum class Lean(val says: String) { FAR("how 'far'"), APART("lines that 'never meet'"), HALF("half a turn is 180°") }

// ---------------------------------------------------------------- depth 2: one page at a time, for the moon

@Composable private fun Packing(stage: Stage) { val pages = remember { (listOf(Fact.NEVER, listOf(Fact.TOTAL, Fact.SIZE, Fact.SQUARES).random(stage.rng)) + listOf(Fact.DETOUR, Fact.EQUAL, Fact.CROSS).shuffled(stage.rng).take(2)).shuffled(stage.rng) }
    var at by remember { mutableIntStateOf(0) }; var packed by remember { mutableStateOf(listOf<Fact>()) }; var left by remember { mutableStateOf(listOf<Fact>()) }; var told by remember { mutableStateOf<Boolean?>(null) }; var cause by remember { mutableStateOf<Lean?>(null) }; val orb = remember { Orb(stage.rng.nextInt()) }; val sound = LocalSounds.current; var ask by remember { mutableStateOf(false) }
    if (ask) { Question(stage, remember { Make.of(stage.rng, Make.STANDS, stage.world, stage.level(), Bug.FALLS) }) { stage.done(Keepsake("Some facts break on new ground, and some stay true. Ask what each one leans on.", "", "On the moon I left ${left.size} pages behind. They lean on lines that never meet.")) }; return }
    if (at == pages.size) { val fell = left; Place(Airs.pack, if (cause == Lean.APART) "'Yes.' On a ball two such lines always meet, so these pages break." else if (cause == null) "These pages 'broke' on the moon. What do they all lean on?" else if (cause == Lean.FAR) "'How far' is measured as before, step by step. What did the two lines do?" else "Half a turn is still '180°' on the moon. What did the two lines do?", if (cause == null) "Think of what you saw the drawings do." else "", pad = { if (cause != Lean.APART) Keys { for (l in Lean.entries) Cap(l.says.replace("'", ""), on = cause == l) { cause = l; if (l == Lean.APART) sound.good() } } else Go("Now you") { ask = true } }) {
            Column(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { for (f in fell) Page(f, 1f); Case(packed.size) } }; return }
    val f = pages[at]; key(at) { val tr = remember { Trying(f, Ground.MOON) }; val torn = rememberRun(if (tr.broke || told == false && !f.moon) 1 else null, stage.still, 420); val done = told != null
        fun say(stands: Boolean) { if (told != null) return; if (!f.moon && !tr.broke) tr.last(); told = stands == f.moon; if (stands == f.moon) sound.good() else sound.thud(); if (f.moon) packed = packed + f else left = left + f }
        Place(Airs.pack, if (!done) if (tr.tries == 0) when (f) { Fact.NEVER -> "Pull the ground 'back'. Is this page still true on the moon?"; Fact.CROSS -> "'Turn' one of the lines. Is this page still true on the moon?"; else -> "Pull a round 'bead'. Is this page still true on the moon?" } else if (tr.broke) "This drawing 'breaks' the page." else "Not broken so far. Pull on, or 'pack' it."
            else if (told == true) f.why(Ground.MOON) else if (f.moon) "This one is 'true' there too. ${f.why(Ground.MOON)}" else "It 'breaks' there. ${f.why(Ground.MOON)}", if (done || tr.tries > 0) "" else "Page ${at + 1} of ${pages.size}.", high = 178, pad = {
            if (tr.tries > 0) Keys { Note(tr.read.left, size = 17); Note(tr.read.right, on = tr.broke, size = 17) }
            if (done) Go(if (at == pages.size - 1) "Close the case" else "Next page") { told = null; at++ } else { Cap("Another drawing") { tr.next(stage.still) }; Keys { Cap("Leave it here", enabled = tr.tries > 0) { say(false) }; Cap("Pack it", enabled = tr.tries > 0 && !tr.broke) { say(true) } } } }) {
            Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp)) { Page(f, torn.value); Window(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 14.dp)) { Ground(tr, stage.still, orb, !done) } } } } }

/** The case, with an edge of paper for every page inside. */
@Composable internal fun Case(pages: Int) = Canvas(Modifier.fillMaxWidth().height(110.dp).semantics { contentDescription = "A case with $pages pages in it" }) { case(pages) }
private fun DrawScope.case(pages: Int) { val w = 190.dp.toPx(); val h = 78.dp.toPx(); val o = Offset((size.width - w) / 2, size.height - h - 6.dp.toPx()); val r = CornerRadius(12.dp.toPx()); drawRoundRect(Color(0x33203010), o + Offset(4.dp.toPx(), 6.dp.toPx()), Size(w, h), r); val hw = 54.dp.toPx(); drawRoundRect(Color(0xFF5E3718), Offset(size.width / 2 - hw / 2, o.y - 15.dp.toPx()), Size(hw, 26.dp.toPx()), CornerRadius(9.dp.toPx()), style = Stroke(6.dp.toPx()))
    repeat(pages) { i -> drawRect(Color(0xFFFFFCF0), Offset(o.x + (20 + i * 9).dp.toPx(), o.y - (9 - i * 2).dp.toPx()), Size(w * 0.55f, 16.dp.toPx())); drawRect(Color(0x55203010), Offset(o.x + (20 + i * 9).dp.toPx(), o.y - (9 - i * 2).dp.toPx()), Size(w * 0.55f, 16.dp.toPx()), style = Stroke(1.dp.toPx())) }
    drawRoundRect(Color(0xFFB0713B), o, Size(w, h), r); drawRoundRect(Color(0xFF7A4A24), o, Size(w, h), r, style = Stroke(2.5.dp.toPx())); for (x in listOf(0.2f, 0.8f)) { drawRect(Color(0xFF7A4A24), Offset(o.x + w * x - 7.dp.toPx(), o.y), Size(14.dp.toPx(), h)); drawRect(Color(0xFFFFD27A), Offset(o.x + w * x - 5.dp.toPx(), o.y + h * 0.4f), Size(10.dp.toPx(), 12.dp.toPx())) } }

// ---------------------------------------------------------------- depth 3: say first which will fall, from the one thing that has changed

@Composable private fun Foretell(stage: Stage) { var round by remember { mutableIntStateOf(0) }; var ask by remember { mutableStateOf(false) }; var hits by remember { mutableIntStateOf(0) }; var asked by remember { mutableIntStateOf(0) }
    if (ask) { Question(stage, remember { Make.of(stage.rng, Make.STANDS, stage.world, stage.level()) }) { stage.done(Keepsake("In a street city only 'far' is new, so only pages about how far can break. On a ball, pages break that need lines which never meet.".replace("'", ""), "", "I said beforehand which of $asked pages would break: $hits were right.")) }; return }
    val g = if (round == 0) Ground.TOWN else Ground.MOON; key(round) { val pages = remember { val (fall, stand) = (if (g == Ground.TOWN) Fact.entries else Fact.entries - Fact.ONE).partition { !it.stands(g) }; (fall.shuffled(stage.rng).take(3) + (stand - Fact.FAIR).shuffled(stage.rng).take(if (g == Ground.TOWN) 2 else 2)).shuffled(stage.rng) }
        var picks by remember { mutableStateOf(setOf<Fact>()) }; var sent by remember { mutableStateOf(false) }; val wrong = remember(sent) { if (sent) pages.filter { (it in picks) == it.stands(g) } else emptyList() }; var show by remember { mutableIntStateOf(0) }; val sound = LocalSounds.current; val orb = remember { Orb(stage.rng.nextInt()) }; val lean = remember { tilted(stage).deg }
        // What is shown afterwards: every page that was judged wrongly, or one that fell when all were right.
        val tour = remember(sent) { if (!sent) emptyList() else wrong.ifEmpty { pages.filter { !it.stands(g) }.take(1) } }
        if (!sent || show >= tour.size) Place(Airs.pack, if (!sent) if (g == Ground.TOWN) "In the town only 'far' is new: it goes by street. Which pages break?" else "On the moon no two lines stay 'apart'. Which pages break?" else if (wrong.isEmpty()) "All ${pages.size} right, before you had tried a 'single' one." else if (g == Ground.TOWN) "The pages that broke all 'measure' how far." else "The pages that broke all need lines that 'never meet'.", if (!sent) if (picks.isEmpty()) "Tap each one." else "${picks.size} chosen." else "", high = 66, pad = {
            if (!sent) Go("Try them", picks.isNotEmpty()) { sent = true; show = 0; asked += pages.size; val n = pages.count { (it in picks) != it.stands(g) }; hits += n; if (n == pages.size) sound.good() else sound.thud() } else Go(if (round == 0) "Now for the moon" else "Now you") { if (round == 0) round = 1 else ask = true } }) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 6.dp), Arrangement.spacedBy(9.dp, Alignment.CenterVertically)) { for (f in pages) androidx.compose.foundation.layout.Box(Modifier.let { m -> if (sent) m else m.then(Modifier.tappable("Page: ${f.page}${if (f in picks) ", chosen" else ""}") { picks = if (f in picks) picks - f else picks + f; sound.pop() }) }) { Page(f, if (sent && !f.stands(g)) 1f else 0f, on = !sent && f in picks) } } }
        else { val f = tour[show]; key(show) { val tr = remember { Trying(f, g, lean).also { it.next(stage.still) } }; val torn = rememberRun(if (tr.broke) 1 else null, stage.still, 420)
            Place(Airs.pack, if (f.stands(g)) "This one stays 'true'. ${f.why(g)}" else f.why(g).let { if (tr.broke) it else "This one 'breaks'. Pull the drawing, or ask for another." }, if (wrong.isEmpty()) "You said so." else if (f.stands(g)) "You said it would break." else "You said it would stay true.", high = 178, pad = { Keys { Note(tr.read.left, size = 17); Note(tr.read.right, on = tr.broke, size = 17) }; Cap("Another drawing") { tr.next(stage.still) }; Go("Go on", f.stands(g) || tr.broke) { show++ } }) {
                Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp)) { Page(f, torn.value); Window(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 14.dp)) { Ground(tr, stage.still, orb) } } } } } } }
