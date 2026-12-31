package org.navgurukul.geometry.g33

import org.navgurukul.geometry.kit.Keepsake

/** What goes into the Rule Book. The example is always something that was just done. */
internal object Keep {
    fun colours(depth: Int, most: Int) = when (depth) { 1 -> Keepsake("A straight cut leaves one side on each flat face it crosses.", "$most colours, $most sides", "I cut a cube of soap so that the new face had $most sides.")
        2 -> Keepsake("A straight cut opens a 'cross-section'. Each flat face it crosses gives one side, never two.", "sides = faces crossed", "A cube has six faces, so I got six sides, and seven can never be.")
        else -> Keepsake("Each flat face gives one straight side. A round skin gives a curve.", "cube: 6 at most", "I cut a cube into a face with six equal sides, and a can into one straight side and one curve.") }
    fun glass(depth: Int, seen: List<Form3>) = when (depth) { 1 -> Keepsake("Pile up enough slices and the solid stands there again.", "slices, one above the other", "In the dark I pushed a pane of glass through ${seen.joinToString(" and ") { it.a }}.")
        2 -> Keepsake("One 'level' and one 'upright' cut through the middle can tell these six solids apart. One alone often can't.", "level + upright", "Looks in the dark showed ${seen.joinToString(", then ") { it.a }}.")
        else -> if (Form3.CAN in seen) Keepsake("Some slices fit many solids. Two straight sides and two curves need two flat ends and a round skin.", "2 straight, 2 curves: only the can of these six", "I leaned the glass until the slice met both ends of a can.")
            else Keepsake("Some slices fit many solids. A slice with six sides needs six faces.", "6 sides: only the cube of these six", "I leaned the glass until the slice had six sides.") }
    fun knife(depth: Int) = if (depth == 1) Keepsake("Straight across, a carrot gives circles. On a slant it gives ovals.", "more slant, longer oval", "I found the knife's way from the slices. Tonight: slice a carrot both ways, with a grown-up.")
        else Keepsake("On a slant the oval is as long as the knife's way across. Its width stays the same.", "10 cm pipe at 45°: 10 by 14.1 cm", "I turned the knife until the ovals were twice as long as wide.")
    fun pencil(depth: Int) = when (depth) { 1 -> Keepsake("Spin a flat shape about a stick and it sweeps a solid, twice as wide as the shape reaches.", "3 cm out, 6 cm across", "A flag held 1 cm off the pencil left a hole in the middle.")
        2 -> Keepsake("The solid reaches as far as the flag on both sides of the stick. A gap leaves a hole.", "across = 2 × how far out", "One paper triangle, 3 by 4 cm: its 4 cm side pointing out swept a cone 8 cm wide.")
        else -> Keepsake("To sweep a pot, draw only half its outline. Spinning brings the other half.", "pot 8 cm wide: flag 4 cm out", "I drew the flags for two pots and swept them.") }
    fun round(depth: Int) = if (depth <= 2) Keepsake("Follow a flat cut round a box, wall by wall, until you are home. Facing walls get lines that run alike.", "5, 3, 4, then 6", "7, 3, 5 needs 9 on a box 8 cm tall, so the cut goes through the lid: five sides.")
        else Keepsake("Count the walls, the lid and the floor: each one the cut meets gives a side.", "4 walls + lid + floor = 6", "I slid beads on a clear box until the cut had only three sides.")
    fun orders(depth: Int) = if (depth <= 3) Keepsake("A cube has six faces, and each leaves one side at most. So seven sides can never be cut.", "sides ≤ faces", "Six equal sides: sent. Seven sides, and five all equal: refused, with the reason.")
        else Keepsake("No cut of a cube gives a triangle with a square corner. It comes near, but never there.", "always less than 90°", "I refused that triangle, and took seven sides from a bar with eight faces.")
    fun game(n: Int, orders: List<Order>) = Keepsake("Give each solid the job that no other can do. Then every order gets its cut.", "$n potatoes, $n cuts", "I printed ${orders.joinToString(", ") { it.say }}.")
    fun mend(bug: String) = when (bug) { Bug.KNOWN -> Keepsake("The cut decides the shape, not the name of the solid.", "cone: level, circle; through the tip, triangle", "I cut one cone two ways and got two shapes.")
        Bug.SEAT -> Keepsake("Look at a new face straight on before you name it.", "seen on a slant, a square leans", "I lifted my eye above half a cube, and the leaning box was a square.")
        Bug.FRONT -> Keepsake("Follow a cut right round. The sides behind and below count too.", "go round till you are home", "I turned a cube and tapped five sides of one cut.")
        Bug.ROUND -> Keepsake("A can cut on a slant opens an oval: as wide as the can, but longer.", "level: circle; slant: oval", "I leaned a blade in a can, and its circle grew into an oval.")
        Bug.LEVEL -> Keepsake("A cut may go on any slant, not only level or upright.", "a corner off a cube: 3 sides", "I pulled a slanting wire and took a corner off a cube.")
        Bug.SAME -> Keepsake("The higher a level cut in a cone, the narrower it is.", "half-way up, half as wide", "I slid a wire up a cone and saw each cut shrink.")
        Bug.FLAG -> Keepsake("A spinning flag passes on both sides of its stick.", "4 cm out, 8 cm across", "After half a turn the flag stood on the other side.")
        else -> Keepsake("Where no paper passes, the solid is empty.", "a gap leaves a hole", "I dropped a seed beside the pencil, and it fell right through.") }
    fun lamp() = Keepsake("A flat wall beside a cone of light shows one smooth curve, never a V.", "lowest near the lamp", "Try it tonight with a lamp that is open at the top, near a wall.")
    fun cheese() = Keepsake("Each piece has a part of every face the cut crossed, and the new face too.", "5 + 1 = 6, and 5 + 1 + 1 = 7", "A waxed cube, cut so that five red edges show: pieces with 6 and 7 faces.")
    fun gate() = Keepsake("What turns about a pin sweeps both sides of it. The gap beside the pin becomes a hole.", "2 × (10 + 90) = 200 cm", "A gate 90 cm wide, 10 cm from its pin: 200 cm across, with a hole of 20 cm.")
    fun piles() = Keepsake("The same circle at every level can still lean or bend.", "same slices, other shapes", "A straight, a leaning and a wavy pile are all made of equal circles.")
}
