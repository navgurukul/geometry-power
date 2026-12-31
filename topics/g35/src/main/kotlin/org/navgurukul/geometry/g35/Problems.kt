package org.navgurukul.geometry.g35

import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.random.Random

/** What a thing looks like in our pictures. */
internal enum class Form35 { ELEPHANT, BALL, BLOCK, CAT, BUS, LEAF, KITE, FIELD, ROUND, HEART, FLAG }
/** Something from the learner's world that can be made bigger in the same shape. [box]: made of flat square corners, which people trust more. [say]: "A clay elephant takes {n} of clay." */
internal class Stuff(val life: Life, val bare: String, val form: Form35, val box: Boolean, val how: String, val say: String, val what: String, val unit: String) {
    fun sentence(n: Rat) = say.replace("# $unit", "${big(n)} ${unitFor(unit, n)}")
    val one get() = say.substringBefore(' ') + " " + bare }

internal object Things {
    val SOLID = listOf(
        Stuff(Life.NATURE, "clay elephant", Form35.ELEPHANT, false, "tall", "A solid clay elephant takes '# kg' of clay.", "clay", "kg"),
        Stuff(Life.ART, "stone cat", Form35.CAT, false, "tall", "A stone cat takes '# kg' of stone.", "stone", "kg"),
        Stuff(Life.COOKING, "block of paneer", Form35.BLOCK, true, "wide", "A block of paneer weighs '# kg'.", "paneer", "kg"),
        Stuff(Life.SHOP, "round melon", Form35.BALL, false, "wide", "A round melon weighs '# kg'.", "melon", "kg"),
        Stuff(Life.FARM, "bale of hay", Form35.BLOCK, true, "wide", "A bale of hay weighs '# kg'.", "hay", "kg"),
        Stuff(Life.SPORT, "solid rubber ball", Form35.BALL, false, "wide", "A solid rubber ball weighs '# kg'.", "rubber", "kg"),
        Stuff(Life.GAMES, "wooden dice", Form35.BLOCK, true, "wide", "A big wooden dice weighs '# kg'.", "wood", "kg"),
        Stuff(Life.BUILD, "block of stone", Form35.BLOCK, true, "tall", "A block of stone weighs '# kg'.", "stone", "kg"),
        Stuff(Life.TRAVEL, "solid wooden bus", Form35.BUS, false, "long", "A solid wooden bus weighs '# kg'.", "wood", "kg"),
        Stuff(Life.PHONE, "battery", Form35.BLOCK, true, "long", "A battery weighs '# kg'.", "battery", "kg"),
        Stuff(Life.SCIENCE, "iron ball", Form35.BALL, false, "wide", "A solid iron ball weighs '# kg'.", "iron", "kg"),
        Stuff(Life.MONEY, "brass elephant", Form35.ELEPHANT, false, "tall", "A solid brass elephant weighs '# kg'.", "brass", "kg"),
        Stuff(Life.MUSIC, "stone cat", Form35.CAT, false, "tall", "A stone cat on the stage weighs '# kg'.", "stone", "kg"))
    val FLAT = listOf(
        Stuff(Life.NATURE, "leaf", Form35.LEAF, false, "long", "A cut-out leaf takes '# sheets' of green paper.", "paper", "sheets"),
        Stuff(Life.ART, "heart", Form35.HEART, false, "wide", "A heart on a wall takes '# tubes' of paint.", "paint", "tubes"),
        Stuff(Life.COOKING, "round pizza", Form35.ROUND, false, "wide", "A round pizza takes '# spoons' of cheese on top.", "cheese", "spoons"),
        Stuff(Life.SHOP, "heart sign", Form35.HEART, false, "tall", "A heart-shaped shop sign takes '# tins' of paint.", "paint", "tins"),
        Stuff(Life.FARM, "square field", Form35.FIELD, true, "wide", "A square field takes '# kg' of seed.", "seed", "kg"),
        Stuff(Life.SPORT, "team flag", Form35.FLAG, false, "long", "A pointed team flag takes '# pots' of dye.", "dye", "pots"),
        Stuff(Life.GAMES, "kite", Form35.KITE, false, "wide", "A kite takes '# sheets' of thin paper.", "paper", "sheets"),
        Stuff(Life.BUILD, "square floor", Form35.FIELD, true, "wide", "A square floor takes '# boxes' of tiles.", "tiles", "boxes"),
        Stuff(Life.TRAVEL, "round road sign", Form35.ROUND, false, "wide", "A round road sign takes '# rolls' of shiny tape.", "tape", "rolls"),
        Stuff(Life.PHONE, "square picture", Form35.FIELD, true, "wide", "A square picture takes '# ml' of ink to print.", "ink", "ml"),
        Stuff(Life.SCIENCE, "round dish", Form35.ROUND, false, "wide", "The bottom of a round dish takes '# drops' of dye.", "dye", "drops"),
        Stuff(Life.MONEY, "square sticker", Form35.FIELD, true, "wide", "A square sticker for a shop window takes '# g' of ink.", "ink", "g"),
        Stuff(Life.MUSIC, "round stage", Form35.ROUND, false, "wide", "A round stage takes '# rolls' of carpet.", "carpet", "rolls"))
}
/** A thing with a length, a cover and a filling. */
internal class Trio(val life: Life, val bare: String, val form: Form35, val how: String, val line: Pair<String, String>, val cover: Pair<String, String>, val fill: Pair<String, String>) {
    companion object { val ALL = listOf(
        Trio(Life.NATURE, "clay elephant", Form35.ELEPHANT, "tall", "garland" to "m", "gold paper" to "sheets", "clay" to "bags"),
        Trio(Life.SHOP, "clay elephant", Form35.ELEPHANT, "tall", "ribbon" to "m", "paint" to "tins", "clay" to "kg"),
        Trio(Life.COOKING, "square cake", Form35.BLOCK, "wide", "ribbon" to "m", "icing" to "cups", "flour" to "bowls"),
        Trio(Life.FARM, "water tank", Form35.BLOCK, "tall", "ladder" to "m", "paint" to "litres", "water" to "drums"),
        Trio(Life.BUILD, "water tank", Form35.BLOCK, "tall", "ladder" to "m", "paint" to "litres", "water" to "drums"),
        Trio(Life.ART, "stone cat", Form35.CAT, "tall", "ribbon" to "m", "varnish" to "tins", "stone" to "kg"),
        Trio(Life.TRAVEL, "wooden bus", Form35.BUS, "long", "chrome strip" to "m", "paint" to "tins", "wood" to "kg"),
        Trio(Life.SCIENCE, "iron ball", Form35.BALL, "wide", "rubber belt" to "m", "paint" to "tins", "iron" to "kg")) } }

/** A question of this topic. [text] can stand alone, without a picture. [stage]: how deep it goes, 1 looks to 4 proof. */
internal sealed class Quest : Problem { abstract val text: String; abstract val stage: Int; abstract val picture: Boolean
    /** What is asked, without what the picture or the slate already shows: it makes room for a hint. */
    abstract val brief: String
    /** Each helps a little more. None holds the answer. */
    abstract val hints: List<String> }
private fun bugs(answer: String, vararg said: Pair<String, String?>): Map<String, String> = said.filter { (_, s) -> s != null && s != answer }.associate { (b, s) -> b to s!! }
private fun sizeUp(k: Rat) = (if (k == ONE_AND_HALF) 0.15 else 0.0) + (if (k < 1.r) 0.20 else 0.0)

internal class HowMuchClay(val thing: Stuff, val m: Int, val k: Rat, override val picture: Boolean) : Quest() {
    override val family = "how-much-clay"; override val stage = 2
    override val difficulty = 0.15 + sizeUp(k) + (if (m != 1) 0.10 else 0.0) + (if (!picture) 0.10 else 0.0)
    val truth = m.r * Grow.fill(k); override val answer = num(truth)
    override val bugAnswers = bugs(answer, *listOf(Bug.DOUBLE, Bug.SQUARE, Bug.COUNT, Bug.BOXES).map { it to Grow.fillBy(it, k, thing.box)?.let { v -> num(m.r * v) } }.toTypedArray())
    override val text = "${thing.sentence(m.r)} How many ${thing.unit} is one '${asMuch(k, thing.how)}', in the same shape?"
    override val brief = "How many ${thing.unit} is one '${asMuch(k, thing.how)}'?"
    override val hints = listOf("Is it a line, a cover or a 'filling'?", "Which ways does it ${if (k < 1.r) "shrink" else "grow"}: up, long, wide?", "Do 'one way' at a time, each on all there is so far.")
}

internal class HowMuchCover(val thing: Stuff, val s: Int, val k: Rat, override val picture: Boolean) : Quest() {
    override val family = "how-much-cover"; override val stage = 2
    override val difficulty = 0.15 + sizeUp(k) + (if (!thing.box) 0.10 else 0.0) + (if (!picture) 0.10 else 0.0)
    val truth = s.r * Grow.cover(k); override val answer = num(truth)
    override val bugAnswers = bugs(answer, *listOf(Bug.DOUBLE, Bug.COUNT, Bug.BOXES).map { it to Grow.coverBy(it, k, thing.box)?.let { v -> num(s.r * v) } }.toTypedArray())
    override val text = "${thing.sentence(s.r)} How many ${thing.unit} for one '${asMuch(k, thing.how)}', in the same shape?"
    override val brief = "How many ${thing.unit} for one '${asMuch(k, thing.how)}'?"
    override val hints = listOf("Is it a line, a 'cover' or a filling?", "Which ways can a cover ${if (k < 1.r) "shrink" else "grow"}?", "Do 'one way' at a time, each on all there is so far.")
}

internal class ThreeAtOnce(val set: Trio, val g: Int, val s: Int, val m: Int, val k: Rat, val order: List<Int>, override val picture: Boolean) : Quest() {
    override val family = "three-at-once"; override val stage = 3
    override val difficulty = 0.35 + (if (!k.isInt) 0.20 else 0.0) + (if (!picture) 0.15 else 0.0)
    private val small = listOf(g.r, s.r, m.r)
    fun by(f: (Int) -> Rat) = order.joinToString(", ") { num(small[it] * f(it)) }
    val truths = order.map { small[it] * listOf(Grow.line(k), Grow.cover(k), Grow.fill(k))[it] }
    override val answer = by { listOf(Grow.line(k), Grow.cover(k), Grow.fill(k))[it] }
    /** All three at once: someone who adds the ways writes 2k and 3k, even where one of them happens to be true. */
    private fun wrong(bug: String) = if (bug == Bug.COUNT) { if (k > 1.r) by { k * (it + 1).r } else null } else by { listOf(Grow.lineBy(bug, k), Grow.coverBy(bug, k, false) ?: Grow.cover(k), Grow.fillBy(bug, k, false) ?: Grow.fill(k))[it] }
    override val bugAnswers = bugs(answer, *listOf(Bug.EDGE, Bug.SQUARE, Bug.DOUBLE, Bug.COUNT).map { it to wrong(it) }.toTypedArray())
    val rows = order.map { i -> val (n, u) = listOf(set.line, set.cover, set.fill)[i]; Triple(n, u, small[i]) }
    override val text = "A ${set.bare} takes ${rows.joinToString(", ") { (n, u, v) -> "${num(v)} ${unitFor(u, v)} of $n" }}. What does one '${asMuch(k, set.how)}' take, in the same shape?"
    override val brief = "What does one '${asMuch(k, set.how)}' take?"
    override val hints = listOf("Is each one a line, a cover or a 'filling'?", "Does each ${if (k < 1.r) "shrink" else "grow"} 'one, two or three' ways?")
}
/** 1 sheet, 2 sheets. */
internal fun unitFor(u: String, v: Rat) = if (v != 1.r) u else if (u == "boxes") "box" else if (u in listOf("kg", "g", "ml", "cm", "m")) u else u.removeSuffix("s")

internal class HowMuchTaller(val clay: Boolean, val k: Rat, val thing: Stuff, override val picture: Boolean) : Quest() {
    override val family = "how-much-taller"; override val stage = 3
    val n = if (clay) Grow.fill(k) else Grow.cover(k)
    override val difficulty = 0.40 + (if (clay) 0.15 else 0.0) + (if (!k.isInt) 0.20 else 0.0) + (if (!picture) 0.10 else 0.0)
    override val answer = num(k); override val bugAnswers = bugs(answer, Bug.BACK to num(n))
    override val text = "One ${thing.bare} ${if (clay) "is '${big(n)} times' as heavy as" else "takes '${big(n)} times' as much ${thing.what} as"} another of the same shape. How many times as '${thing.how}' is it?"
    override val brief = "How many times as '${thing.how}' is it?"
    override val hints = listOf("Try one 'twice' as ${thing.how}: how many times ${if (clay) "as heavy" else "the " + thing.what}?", if (clay) "Which number goes in 'three' times: up, long and wide?" else "Which number goes in 'twice': once each way?")
}

internal class WillItStand(val p: Rat, val h: Int, val k: Rat, val ask: Ask35, override val picture: Boolean) : Quest() { enum class Ask35 { LOAD, TALLEST, LEGS }
    override val family = "will-it-stand"; override val stage = 3
    override val difficulty = 0.40 + (if (ask == Ask35.TALLEST) 0.20 else 0.0) + (if (ask == Ask35.LEGS) 0.40 else 0.0) + (if (!picture) 0.10 else 0.0)
    val truth = when (ask) { Ask35.LOAD -> p * Grow.load(k); Ask35.TALLEST -> h.r / p; Ask35.LEGS -> p * Grow.load(k, 2.r) }
    override val answer = num(truth)
    override val bugAnswers = if (ask == Ask35.TALLEST) emptyMap() else bugs(answer, Bug.STRONG to num(p))
    val bags = if (p == HALF) "half a bag" else if (p == 1.r) "1 bag" else "${num(p)} bags"
    /** All the clay, and the tiles it stands on, when the legs are twice as thick again. The small one puts its [p] bags on 1 tile. */
    val body = p * Grow.fill(k) * (1.r - Grow.LEGS); val leg = p * Grow.fill(k) * Grow.LEGS; val spread = Grow.cover(k) * 4.r
    override val text = when (ask) {
        Ask35.LOAD -> "A small clay elephant puts '$bags' on each tile under its feet. One '${asMuch(k, "tall")}', same shape: how many bags on each tile?"
        Ask35.TALLEST -> "A small clay elephant puts '$bags' on each tile. Its clay can hold '$h bags' a tile. How many times as tall can one stand?"
        Ask35.LEGS -> "A clay elephant, 'a fifth' of it legs, puts '$bags' on each tile. How many for one ${num(k)} times as tall, and then its legs 'twice as thick' again?" }
    override val brief = when (ask) { Ask35.LOAD -> "One '${asMuch(k, "tall")}': how many bags on each tile?"; Ask35.TALLEST -> "How many 'times as tall' can one stand?"; Ask35.LEGS -> "One ${num(k)} times as tall, legs 'twice as thick' again: how many bags on each tile?" }
    override val hints = when (ask) { Ask35.LEGS -> listOf("Take body and legs apart: '4 fifths' and '1 fifth' of ${big(p * Grow.fill(k))} bags.", "Legs twice as thick both ways: how many times the 'tiles'?")
        else -> if (ask == Ask35.TALLEST) listOf("Try one 'twice' as tall: how many bags on each tile?", "How many times the 'load' can each tile take?") else listOf("How many times the 'clay' is it?", "The clay grows three ways: how many do the 'tiles' grow?") }
}

/** Something that need not grow every way. */
internal class Way35(val life: Life, val text: String, val what: String, val up: Boolean, val long: Boolean, val wide: Boolean, val upWord: String = "", val longWord: String = "", val wideWord: String = "", val keeps: String = "") { companion object { val ALL = listOf(
    Way35(Life.BUILD, "a brick wall", "bricks", true, true, false, "high", "long", keeps = "just as thick"), Way35(Life.TRAVEL, "a white line on a road", "paint", false, true, true, longWord = "long", wideWord = "wide", keeps = "just as thick"),
    Way35(Life.COOKING, "a flat bread", "dough", false, true, true, longWord = "long", wideWord = "wide", keeps = "just as thick"), Way35(Life.FARM, "a bale of hay", "hay", true, true, true, "high", "long", "wide"),
    Way35(Life.SHOP, "a rope of the same kind", "weight", false, true, false, longWord = "long", keeps = "just as thick"), Way35(Life.ART, "a block of clay", "clay", true, true, true, "high", "long", "wide"),
    Way35(Life.GAMES, "a kite of the same paper", "weight", false, true, true, longWord = "long", wideWord = "wide", keeps = "the paper just as thick"), Way35(Life.PHONE, "a sheet of glass", "glass", false, true, true, longWord = "long", wideWord = "wide", keeps = "just as thick"),
    Way35(Life.NATURE, "a tank for fish", "water", true, true, true, "high", "long", "wide"), Way35(Life.MONEY, "a gold chain of the same kind", "gold", false, true, false, longWord = "long", keeps = "just as thick"),
    Way35(Life.SPORT, "a mat for the gym", "rubber", false, true, true, longWord = "long", wideWord = "wide", keeps = "just as thick"), Way35(Life.SCIENCE, "a block of ice", "ice", true, true, true, "high", "long", "wide"), Way35(Life.MUSIC, "a wooden stage", "wood", false, true, true, longWord = "long", wideWord = "wide", keeps = "just as thick")) } }

internal class WhichWays(val item: Way35, val up: Int, val long: Int, val wide: Int, override val picture: Boolean) : Quest() {
    override val family = "which-ways"; override val stage = if (listOf(up, long, wide).count { it > 1 } == 1) 2 else 3
    override val difficulty = 0.30 + (if (1 in listOf(up, long, wide)) 0.20 else 0.0) + (if (!picture) 0.15 else 0.0)
    val times = Grow.ways(up, long, wide); override val answer = num(times.r)
    private val grown = listOf(up, long, wide).filter { it > 1 }
    /** Someone who cubes everything needs one number to cube. */
    override val bugAnswers = bugs(answer, Bug.CUBE to grown.toSet().singleOrNull()?.let { num(Grow.fill(it.r)) })
    private val said = listOf(up to item.upWord, long to item.longWord, wide to item.wideWord).filter { (n, w) -> n > 1 && w.isNotEmpty() }.map { (n, w) -> asMuch(n.r, w) }.let { if (it.size < 2) it.joinToString() else it.dropLast(1).joinToString(", ") + " and " + it.last() }
    private val same = listOf(up to item.upWord, long to item.longWord, wide to item.wideWord).filter { (n, w) -> n == 1 && w.isNotEmpty() }.joinToString("") { (_, w) -> ", just as $w" }
    override val text = "Someone makes ${item.text} '$said'$same${if (item.keeps.isEmpty()) "" else ", ${item.keeps}"}. How many times the ${item.what}?"
    override val brief = "How many times the '${item.what}'?"
    /** Way by way, in the words of the question. */
    val ways = listOf(item.upWord to up, item.longWord to long, item.wideWord to wide).filter { it.first.isNotEmpty() } + (if (item.keeps.isEmpty()) emptyList() else listOf("thick" to 1))
    override val hints = listOf(if (1 in listOf(up, long, wide)) "What 'stays' just as it was?" else "Does every way grow by the 'same' number?", "Do 'one way' at a time, each on all there is so far.")
}

/** Two of one shape, or two rounds of one thickness, with prices. */
internal class BetterBuy(val flat: Boolean, val a: Int, val b: Int, val pa: Int, val pb: Int, val money: String, val thing: String) : Quest() {
    override val family = "better-buy"; override val stage = 3; override val picture = true
    val k = rat(b, a); val dear = rat(pb, pa); val times = if (flat) Grow.cover(k) else Grow.fill(k)
    override val difficulty = 0.50 + (if (!k.isInt) 0.15 else 0.0) + (if (flat) 0.15 else 0.0)
    /** What someone would buy who thinks the big one gives [times] as much. Nothing, when both seem worth the same. */
    private fun pick(times: Rat) = if (times == dear) null else if (times > dear) "$b cm" else "$a cm"
    override val answer = pick(times)!!; val bigWins = times > dear
    override val bugAnswers = bugs(answer, Bug.DOUBLE to pick(k), Bug.SQUARE to if (flat) null else pick(k * k), Bug.CUBE to if (flat) pick(k * k * k) else null)
    override val text = "Two $thing${if (flat) ", just as thick" else ", one shape"}: '$a cm' wide for $money$pa, '$b cm' wide for $money$pb. Which gives more for the money?"
    override val brief = "Which gives 'more' for the money${if (flat) ", both just as thick" else ""}?"
    override val hints = listOf("How many times the 'price'?", if (flat) "How many times as much to eat, when the thickness 'stays'?" else "How many times as much inside: up, long 'and' wide?")
}

internal object Make {
    val FAMILIES = listOf("how-much-clay", "how-much-cover", "three-at-once", "how-much-taller", "will-it-stand", "which-ways", "better-buy")
    private fun <T> pick(all: List<T>, life: (T) -> Life, rng: Random, world: World): T { val l = world.pick(rng, all.map(life).toSet()); return all.filter { life(it) == l }.random(rng) }
    private val WHOLES = listOf(2, 3, 4, 5, 10)
    private fun k(rng: Random): Rat = when (rng.nextInt(10)) { in 0..5 -> WHOLES.random(rng).r; 6, 7 -> ONE_AND_HALF; else -> HALF }
    fun of(family: String, rng: Random, world: World): Quest = when (family) {
        "how-much-clay" -> HowMuchClay(pick(Things.SOLID, Stuff::life, rng, world), if (rng.nextInt(3) == 0) 1 else 1 + rng.nextInt(6), k(rng), rng.nextInt(3) > 0)
        "how-much-cover" -> HowMuchCover(pick(Things.FLAT, Stuff::life, rng, world), 1 + rng.nextInt(6), k(rng), rng.nextInt(3) > 0)
        "three-at-once" -> ThreeAtOnce(pick(Trio.ALL, Trio::life, rng, world), 1 + rng.nextInt(6), 1 + rng.nextInt(5), 1 + rng.nextInt(4), when (rng.nextInt(6)) { 0 -> ONE_AND_HALF; 1 -> HALF; else -> WHOLES.random(rng).r }, listOf(0, 1, 2).shuffled(rng), rng.nextBoolean())
        "how-much-taller" -> { val clay = rng.nextBoolean(); HowMuchTaller(clay, listOf(2.r, 3.r, 4.r, 5.r, ONE_AND_HALF).random(rng), pick(if (clay) Things.SOLID else Things.FLAT, Stuff::life, rng, world), rng.nextInt(3) > 0) }
        "will-it-stand" -> { val ask = listOf(WillItStand.Ask35.LOAD, WillItStand.Ask35.LOAD, WillItStand.Ask35.TALLEST, WillItStand.Ask35.LEGS).random(rng); val p = if (ask == WillItStand.Ask35.LEGS) listOf(1.r, 2.r).random(rng) else listOf(HALF, 1.r, 2.r).random(rng)
            val h = when (p) { HALF -> 3 + rng.nextInt(3); 1.r -> 3 + rng.nextInt(10); else -> 2 * (2 + rng.nextInt(5)) }; WillItStand(p, h, if (ask == WillItStand.Ask35.LEGS) listOf(5.r, 10.r).random(rng) else WHOLES.random(rng).r, ask, rng.nextInt(3) > 0) }
        "which-ways" -> { val item = pick(Way35.ALL, Way35::life, rng, world); fun n(grows: Boolean): Int { return if (grows) 1 + rng.nextInt(4) else 1 }; var u = 1; var l = 1; var w = 1; var tries = 0
            // An even growth belongs to the other families; and something must grow.
            while (u == l && l == w && tries++ < 50) { u = n(item.up); l = n(item.long); w = n(item.wide) }; if (u == l && l == w) { l = 2 }
            WhichWays(item, u, l, w, rng.nextInt(3) > 0) }
        else -> buy(rng, world) }
    private fun buy(rng: Random, world: World): Quest { val money = world.money.ifEmpty { "₹" }
        while (true) { val flat = rng.nextInt(3) == 0; val (a, b) = listOf(20 to 30, 10 to 20, 20 to 40, 10 to 15, 12 to 18, 10 to 30, 15 to 30).random(rng); val k = rat(b, a); val dear = listOf(rat(3, 2), 2.r, rat(5, 2), 3.r, 4.r, 5.r, 6.r, 8.r, 10.r, 12.r, 20.r, 30.r).random(rng)
            val times = if (flat) Grow.cover(k) else Grow.fill(k); val pa = listOf(10, 20, 30, 40, 50, 60, 100).random(rng); val pb = dear * pa.r; if (!pb.isInt || dear < k) continue
            val far = times.toDouble() / dear.toDouble(); if (far in 0.86..1.16 || far > 4.5 || far < 0.3) continue
            val name = if (flat) listOf("round parathas", "round chocolates", "round cheeses").random(rng) else listOf("round melons", "balls of cheese", "round cakes of soap", "solid candles").random(rng)
            return BetterBuy(flat, a, b, pa, pb.n.toInt(), money, name) } }
    /** A fresh question near [difficulty], from any family that reaches it. */
    fun near(rng: Random, difficulty: Double, world: World): Quest { val made = FAMILIES.flatMap { f -> List(4) { of(f, rng, world) } }.shuffled(rng); val best = made.minOf { abs(it.difficulty - difficulty) }
        return made.first { abs(it.difficulty - difficulty) <= best + 0.055 } }
    /** One that is like this, in words alone. */
    fun like(family: String, rng: Random, world: World, ok: (Quest) -> Boolean): Quest { var last = of(family, rng, world); repeat(600) { if (!last.picture && ok(last)) return last; last = of(family, rng, world) }; return last }
    /** One in words alone that would show whether [bug] is still there. */
    fun without(bug: String, rng: Random, world: World, most: Double = 0.66): Quest { val fams = when (bug) { Bug.DOUBLE -> listOf("how-much-clay", "how-much-cover"); Bug.COUNT -> listOf("how-much-cover"); Bug.SQUARE -> listOf("how-much-clay"); Bug.EDGE -> listOf("three-at-once"); Bug.BOXES -> listOf("how-much-cover", "how-much-clay"); Bug.BACK -> listOf("how-much-taller"); Bug.STRONG -> listOf("will-it-stand"); else -> listOf("which-ways") }
        repeat(400) { val q = of(fams.random(rng), rng, world); if (bug in q.bugAnswers && q.difficulty <= most && !q.picture) return q }; return of(fams[0], rng, world) }
}
/** Something asked along the way, reported under the family it is nearest to. */
internal class Plain(override val family: String, difficulty: Double, override val answer: String, bugs: Map<String, String?> = emptyMap()) : Problem { override val difficulty = difficulty.coerceIn(0.0, 1.0)
    override val bugAnswers = bugs.filterValues { it != null && it != answer }.mapValues { it.value!! } }
