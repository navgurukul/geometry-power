package org.navgurukul.geometry.g06

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Stage

/** Where a hole can wait so that no edge shows in it: the clearest place within the finger's reach. */
internal fun clear(e: Edge): P = (-6..6).flatMap { x -> (-4..6).map { P(x * 15.0, it * 15.0) } }.maxBy { p -> minOf(60.0, e.rail.at(e.rail.nearest(p)) far p) }

/** The way in for someone who can already read an edge: something with a corner pointing in, felt all the way round and named before it is seen. */
@Composable internal fun Unseen(stage: Stage, p: CountName, onNext: () -> Unit) { val r = remember { Reading(p.shape, clear(p.shape)) }; val feel = rememberFeel(); val sound = LocalSounds.current; var said by remember { mutableStateOf<String?>(null) }; val home = r.printed.home; val name = article(p.n)
    LaunchedEffect(home) { if (home) stage.asked() }
    val task = when { said == p.answer -> "Yes: ${p.n} straight sides, closed. That is $name, neat or not."
        said == CountName.NO_NAME -> "It has a name. ${p.n} straight sides, closed: $name."
        said != null -> if (said == p.said(p.n - p.inward)) "Corners that point 'in' count too. It has ${p.n}: $name." else "The tape shows ${p.n} sides, so it is $name."
        !r.touched -> "Read all of its edge by touch. Then 'name' it, still unseen."
        !r.on -> "Move about until the hole takes hold of an edge."
        home -> "Home! What is this shape called?"
        r.printed.marks.lastOrNull { it != Mark.BAR } == Mark.INNER -> "Here the edge turned 'inward', and the tape shows it."
        else -> "Keep to the edge, all the way home." }
    fun tell(name: String) { said = name; if (name == p.answer) sound.good(); stage.answered(p, name, guess = 0.25, look = p.shape.look, stage = 2) }
    Table(task, foot = { if (said != null) 0.dp else choiceHigh() * 2 + 10.dp }, pad = { if (said != null) MainButton("Another cloth", onNext) else if (!home) QuietButton("Next bit", { r.next(feel) })
        else for (row in p.choices().chunked(2)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { for (n in row) Choice(n, Modifier.weight(1f)) { tell(n) } } }) {
        // The tape keeps room for eight sides whatever lies there, or its spacing would tell the number.
        Cover(r, said != null, Shop.teal); Tape(r.printed, most = 8); if (said != null) Words(Lit.ON, Lit.ON, Lit.ON, sides = p.n, joined = p.answer) } }
