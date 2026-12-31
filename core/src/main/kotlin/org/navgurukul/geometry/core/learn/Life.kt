package org.navgurukul.geometry.core.learn

import kotlin.math.roundToInt
import kotlin.random.Random

/** Parts of life that geometry can be about. [words] are matched on the phone against what a learner types; nothing is sent anywhere. */
enum class Life(val label: String, val words: String) {
    COOKING("Cooking and food", "cook cooking kitchen bake baking food recipe chef eat meal rice bread tea coffee cake tiffin restaurant spice"),
    SPORT("Sport", "sport cricket football soccer run running gym kabaddi hockey tennis badminton basketball swim swimming cycling match team player exercise yoga fitness volleyball"),
    MONEY("Money and work", "money save saving salary job work business earn loan bank budget rent wage office pay invest"),
    SHOP("Running a shop", "shop store sell selling customer market price stall buy stock trade vendor"),
    MUSIC("Music and dance", "music song sing singing guitar drum tabla piano dance dancing band beat rap dj"),
    FARM("Farming and gardens", "farm farming field crop garden plant plants cow goat village harvest seed water tractor chickens"),
    GAMES("Games", "game games gaming play chess cards puzzle level score console video ludo"),
    TRAVEL("Travel", "travel trip bus train drive driving road journey flight auto taxi walk bike map tour"),
    BUILD("Building and making", "build building carpenter wood house tailor sew sewing stitch craft tile paint repair mechanic electric wire tools"),
    PHONE("Phones and the internet", "phone mobile data recharge internet video videos youtube instagram app reel battery social followers coding code computer program"),
    NATURE("Animals and nature", "animal animals dog cat bird tree forest river sea mountain rain weather nature fish pet"),
    SCIENCE("Science and space", "science space star stars planet rocket physics chemistry experiment lab moon doctor medicine nurse health"),
    ART("Art and film", "art draw drawing film films movie movies cinema photo photography design fashion colour write writing story books read reading"),
}

/** The shape of a real thing. What [Thing.w], [Thing.h] and [Thing.d] measure is said for each. */
enum class Form {
    /** Something long: w is its length. */ LINE,
    /** Something that opens: w is how far, in degrees. */ CORNER,
    /** w across. */ CIRCLE,
    /** w long, h wide. */ RECTANGLE,
    /** w each side. */ SQUARE,
    /** w along the bottom, h tall. */ TRIANGLE,
    /** A right-angled wedge or slope: w along the ground, h up. */ RAMP,
    /** w across, h long. */ KITE,
    /** Six equal sides: w across the flats. */ HEXAGON,
    /** w long, h tall, d deep. */ BOX,
    /** w across, h long or tall. */ CYLINDER,
    /** w across, h tall. */ CONE,
    /** w across. */ BALL
}

/** Something real with a shape: "a plate", 18 to 30 cm across. Sizes are whole numbers of [unit] and true to life. [rough]: it only looks like its form, as a samosa (puffed) or a road sign (rounded) looks like a triangle. */
data class Thing(val name: String, val form: Form, val unit: String, val w: IntRange, val h: IntRange = 0..0, val d: IntRange = 0..0, val rough: Boolean = false) {
    /** The same, with sizes picked. Big ones are big all round; slopes keep their real steepness. */
    fun sized(rng: Random): Thing { val u = rng.nextDouble()
        fun at(r: IntRange) = (r.first + (u + if (form == Form.RAMP || r === w) 0.0 else (rng.nextDouble() - 0.5) * 0.5).coerceIn(0.0, 1.0) * (r.last - r.first)).roundToInt().let { it..it }
        return copy(w = at(w), h = at(h), d = at(d)) }
    /** Without "a" or "the". */
    val bare get() = name.substringAfter(' ')
}

/** Real-feeling nouns and number ranges for a part of life, so a sentence can be about it without sounding wrong. [shapes] are things from that part of life to draw and measure. */
data class Scene(val life: Life, val who: String, val thing: String, val things: String, val group: String, val groups: String, val place: String, val verb: String,
                 val money: String, val count: IntRange, val price: IntRange, val shapes: List<Thing> = emptyList()) {
    /** Whether [who] is drawn as a girl, for a topic that draws the friend or needs "her" or "his". */
    val girl get() = who in World.GIRLS
    /** Something here truly of this form, or one that only looks so when [rough]; null when this part of life has none. World.thing always finds one. */
    fun shape(form: Form, rng: Random, rough: Boolean = false): Thing? = shapes.filter { it.form == form && it.rough == rough }.randomOrNull(rng)?.sized(rng)
}

/** What the app knows about a learner's world: their words, and weights that shift with what holds their attention. */
data class World(val weights: Map<Life, Double> = emptyMap(), val loves: String = "", val goal: String = "", val money: String = "") {
    fun weight(l: Life) = weights[l] ?: 0.5
    /** 0 when we know nothing, near 1 when one part of life clearly matters. */
    val clear: Double get() { val all = Life.entries.map { weight(it) }; return ((all.max() / all.sum()) * Life.entries.size / 5).coerceIn(0.0, 1.0) }

    /** Reads interests from a learner's own sentence, on the phone. */
    fun hear(text: String): World {
        val said = text.lowercase().split(Regex("[^\\p{L}]+")).filter { it.length > 2 }
        val w = weights.toMutableMap()
        for (l in Life.entries) { val known = l.words.split(' ').toSet(); val hits = said.count { it in known || it.removeSuffix("s") in known }; if (hits > 0) w[l] = weight(l) + 2.5 * hits }
        return copy(weights = w, loves = if (text.isBlank()) loves else text.trim().take(120))
    }
    fun like(l: Life, by: Double) = copy(weights = weights + (l to (weight(l) + by).coerceIn(0.1, 30.0)))

    /** Mostly what they care about, with some surprise so their world can grow. */
    fun pick(rng: Random, allowed: Collection<Life> = Life.entries, lately: Life? = null): Life {
        val ls = allowed.ifEmpty { Life.entries }.toList()
        val ws = ls.map { (weight(it) + 0.15) * if (it == lately && ls.size > 1) 0.4 else 1.0 }
        var r = rng.nextDouble() * ws.sum()
        for (i in ls.indices) { r -= ws[i]; if (r <= 0) return ls[i] }
        return ls.last()
    }

    /** A real thing of this form with its sizes picked: from what they care about when something there has the form, else from elsewhere. [rough]: one that only looks so, where there is one. */
    fun thing(form: Form, rng: Random, rough: Boolean = false): Thing { val fit = SHAPES.mapValues { (_, ts) -> ts.filter { it.form == form && it.rough == rough } }.filterValues { it.isNotEmpty() }
        return if (fit.isEmpty()) thing(form, rng) else fit.getValue(pick(rng, fit.keys)).random(rng).sized(rng) }

    fun scene(l: Life, rng: Random): Scene {
        val who = NAMES.random(rng); val m = money.ifEmpty { "₹" }
        fun s(thing: String, things: String, group: String, groups: String, place: String, verb: String, c: IntRange, p: IntRange) = Scene(l, who, thing, things, group, groups, place, verb, m, c, p, SHAPES.getValue(l))
        return when (l) {
            Life.COOKING -> listOf(s("roti", "rotis", "plate", "plates", "the kitchen", "makes", 2..40, 5..60), s("bun", "buns", "tray", "trays", "the bakery", "bakes", 4..48, 10..80), s("egg", "eggs", "box", "boxes", "the kitchen", "uses", 2..30, 6..12))
            Life.SPORT -> listOf(s("run", "runs", "over", "overs", "the ground", "scores", 1..36, 50..500), s("goal", "goals", "match", "matches", "the ground", "scores", 1..12, 50..500), s("lap", "laps", "session", "sessions", "the track", "runs", 2..25, 20..200))
            Life.MONEY -> listOf(s("coin", "coins", "jar", "jars", "home", "saves", 5..90, 1..20), s("hour", "hours", "shift", "shifts", "work", "works", 1..10, 50..400))
            Life.SHOP -> listOf(s("pen", "pens", "packet", "packets", "the shop", "sells", 2..60, 5..50), s("bottle", "bottles", "crate", "crates", "the shop", "sells", 6..48, 10..60))
            Life.MUSIC -> listOf(s("beat", "beats", "bar", "bars", "the studio", "plays", 2..32, 50..500), s("song", "songs", "playlist", "playlists", "the show", "plays", 3..40, 5..30))
            Life.FARM -> listOf(s("seedling", "seedlings", "row", "rows", "the field", "plants", 4..60, 2..30), s("mango", "mangoes", "basket", "baskets", "the orchard", "picks", 5..80, 10..40))
            Life.GAMES -> listOf(s("point", "points", "round", "rounds", "the game", "scores", 5..100, 10..200), s("token", "tokens", "chest", "chests", "the game", "finds", 3..50, 5..50))
            Life.TRAVEL -> listOf(s("kilometre", "kilometres", "hour", "hours", "the road", "travels", 5..90, 2..20), s("stop", "stops", "trip", "trips", "the bus", "passes", 2..24, 5..60))
            Life.BUILD -> listOf(s("tile", "tiles", "row", "rows", "the site", "lays", 4..60, 15..90), s("brick", "bricks", "layer", "layers", "the site", "lays", 6..90, 6..15), s("button", "buttons", "shirt", "shirts", "the workshop", "sews", 4..12, 2..10))
            Life.PHONE -> listOf(s("photo", "photos", "album", "albums", "the phone", "saves", 5..90, 1..20), s("video", "videos", "day", "days", "the channel", "posts", 1..12, 10..300))
            Life.NATURE -> listOf(s("bird", "birds", "tree", "trees", "the forest", "counts", 2..40, 10..100), s("puppy", "puppies", "basket", "baskets", "the shelter", "feeds", 1..12, 20..200))
            Life.SCIENCE -> listOf(s("sample", "samples", "tray", "trays", "the lab", "tests", 2..40, 10..200), s("photo", "photos", "orbit", "orbits", "the satellite", "takes", 3..60, 10..200))
            Life.ART -> listOf(s("sketch", "sketches", "notebook", "notebooks", "the studio", "draws", 2..40, 20..200), s("scene", "scenes", "film", "films", "the set", "shoots", 3..60, 50..500))
        }.random(rng)
    }
    companion object {
        internal val GIRLS = setOf("Asha", "Meera", "Noor", "Lina", "Tara", "Zoya", "Maya")
        val NAMES = listOf("Asha", "Ravi", "Meera", "Sam", "Noor", "Kabir", "Lina", "Tara", "Omar", "Zoya", "Dev", "Maya")
        private fun t(name: String, form: Form, unit: String, w: IntRange, h: IntRange = 0..0, d: IntRange = 0..0) = Thing(name, form, unit, w, h, d)
        /** One that only looks like its form: rounded, bent, open, puffed or ragged. */
        private fun rough(name: String, form: Form, unit: String, w: IntRange, h: IntRange = 0..0, d: IntRange = 0..0) = Thing(name, form, unit, w, h, d, rough = true)
        val SHAPES: Map<Life, List<Thing>> = mapOf(
            Life.COOKING to listOf(t("a plate", Form.CIRCLE, "cm", 18..30), t("a roti", Form.CIRCLE, "cm", 14..22), t("a baking tray", Form.RECTANGLE, "cm", 35..45, 25..34), t("a chopping board", Form.RECTANGLE, "cm", 30..45, 20..28), rough("a slice of toast", Form.SQUARE, "cm", 9..12),
                rough("a samosa", Form.TRIANGLE, "cm", 7..10, 6..9), t("a pair of tongs", Form.CORNER, "°", 5..40), t("a rolling pin", Form.LINE, "cm", 30..45), t("a steel tin", Form.CYLINDER, "cm", 8..15, 10..20), t("a lunch box", Form.BOX, "cm", 16..22, 5..8, 10..15), t("an ice cream cone", Form.CONE, "cm", 5..7, 10..15), t("a laddu", Form.BALL, "cm", 3..5), rough("a wedge of cheese", Form.RAMP, "cm", 10..14, 4..6)),
            Life.SPORT to listOf(t("a cricket pitch", Form.RECTANGLE, "m", 20..20, 3..3), t("a football field", Form.RECTANGLE, "m", 95..110, 50..70), t("a badminton court", Form.RECTANGLE, "m", 13..13, 6..6), t("the centre circle", Form.CIRCLE, "m", 18..18), t("a boxing ring", Form.SQUARE, "m", 5..7), t("a pennant", Form.TRIANGLE, "cm", 20..30, 40..60),
                t("a football", Form.BALL, "cm", 22..22), t("a cricket ball", Form.BALL, "cm", 7..7), rough("a skate ramp", Form.RAMP, "cm", 180..300, 60..120), t("a swimming lane", Form.LINE, "m", 25..50), t("a corner cone", Form.CONE, "cm", 15..25, 30..45), t("a knee bend", Form.CORNER, "°", 60..170), t("a drum of tennis balls", Form.CYLINDER, "cm", 7..8, 20..27)),
            Life.MONEY to listOf(t("a coin", Form.CIRCLE, "mm", 20..27), t("a bank note", Form.RECTANGLE, "mm", 123..166, 63..72), rough("a bank card", Form.RECTANGLE, "mm", 86..86, 54..54), t("a desk", Form.RECTANGLE, "cm", 100..150, 50..75), t("a sticky note", Form.SQUARE, "mm", 76..76), t("a money box", Form.BOX, "cm", 20..30, 8..12, 15..20), t("a roll of coins", Form.CYLINDER, "mm", 25..27, 60..90), t("a laptop lid", Form.CORNER, "°", 70..135), t("a desk sign", Form.TRIANGLE, "cm", 6..10, 8..12)),
            Life.SHOP to listOf(t("a shop front", Form.RECTANGLE, "m", 4..7, 3..3), t("a carton", Form.BOX, "cm", 40..60, 25..40, 30..40), t("a price tag", Form.RECTANGLE, "cm", 6..9, 4..5), t("a floor tile", Form.SQUARE, "cm", 30..60), t("a tin of paint", Form.CYLINDER, "cm", 16..20, 18..24), t("a paper cone of peanuts", Form.CONE, "cm", 6..9, 15..22), t("a lid", Form.CIRCLE, "cm", 6..12), t("a loading ramp", Form.RAMP, "cm", 240..400, 30..50), t("a bunting flag", Form.TRIANGLE, "cm", 15..20, 20..25), t("a pair of scissors", Form.CORNER, "°", 10..70), t("a shelf", Form.LINE, "cm", 90..180)),
            Life.MUSIC to listOf(t("a drum skin", Form.CIRCLE, "cm", 25..56), t("a cymbal", Form.CIRCLE, "cm", 35..50), t("a speaker", Form.BOX, "cm", 20..40, 35..65, 20..35), t("a stage", Form.RECTANGLE, "m", 8..14, 5..7), t("a dance floor", Form.SQUARE, "m", 5..10), rough("a triangle to strike", Form.TRIANGLE, "cm", 15..20, 13..17), t("a guitar string", Form.LINE, "cm", 62..66), t("a dancer's step", Form.CORNER, "°", 30..120), rough("a dholak", Form.CYLINDER, "cm", 20..25, 45..55), rough("a horn", Form.CONE, "cm", 12..30, 40..70)),
            Life.FARM to listOf(t("a field", Form.RECTANGLE, "m", 60..120, 30..58), t("a vegetable bed", Form.RECTANGLE, "m", 4..8, 1..2), t("a pen for goats", Form.SQUARE, "m", 5..12), t("a well", Form.CIRCLE, "m", 2..5), t("a corner plot", Form.TRIANGLE, "m", 20..50, 15..40), t("a water tank", Form.CYLINDER, "cm", 100..160, 110..180), t("a heap of grain", Form.CONE, "cm", 200..400, 80..150), t("a fence rail", Form.LINE, "m", 2..4), t("a cart ramp", Form.RAMP, "cm", 250..400, 50..90), t("a gate", Form.CORNER, "°", 10..120), rough("a watermelon", Form.BALL, "cm", 20..30), t("a hay bale", Form.BOX, "cm", 80..100, 35..45, 40..50)),
            Life.GAMES to listOf(t("a chess board", Form.SQUARE, "cm", 35..50), t("a ludo board", Form.SQUARE, "cm", 25..40), t("a carrom board", Form.SQUARE, "cm", 74..74), rough("a playing card", Form.RECTANGLE, "mm", 88..89, 63..64), t("a counter", Form.CIRCLE, "mm", 20..32), t("a kite", Form.KITE, "cm", 40..70, 55..90), t("a pinball flipper", Form.CORNER, "°", 20..60), t("a party hat", Form.CONE, "cm", 12..18, 18..28), t("a marble", Form.BALL, "mm", 14..25), t("a game box", Form.BOX, "cm", 26..40, 5..8, 20..27), t("a board tile", Form.HEXAGON, "cm", 7..9), rough("a marble run", Form.RAMP, "cm", 40..80, 15..35)),
            Life.TRAVEL to listOf(t("a bus wheel", Form.CIRCLE, "cm", 95..105), t("a bike wheel", Form.CIRCLE, "cm", 60..70), t("a window seat", Form.RECTANGLE, "cm", 90..130, 60..80), rough("a give-way sign", Form.TRIANGLE, "cm", 60..90, 52..78), t("a kerb ramp", Form.RAMP, "cm", 120..200, 10..16), t("a suitcase", Form.BOX, "cm", 35..45, 55..70, 20..28), t("a road", Form.LINE, "km", 2..60), t("a car door", Form.CORNER, "°", 20..70), t("a traffic cone", Form.CONE, "cm", 25..35, 45..75), t("a map square", Form.SQUARE, "cm", 2..5), t("a road roller", Form.CYLINDER, "cm", 110..150, 150..210)),
            Life.BUILD to listOf(t("a tile", Form.SQUARE, "cm", 20..60), t("a door", Form.RECTANGLE, "cm", 200..210, 75..95), t("a brick", Form.BOX, "mm", 190..230, 65..90, 90..110), t("a wheelchair ramp", Form.RAMP, "cm", 360..720, 30..60), t("a ladder", Form.LINE, "m", 3..6), t("a roof end", Form.TRIANGLE, "m", 6..10, 2..4), t("a pipe", Form.CYLINDER, "cm", 5..15, 100..300), t("a step ladder", Form.CORNER, "°", 25..45), t("a table top", Form.CIRCLE, "cm", 90..130), t("a nut", Form.HEXAGON, "mm", 10..24), t("a kite-shaped tile", Form.KITE, "cm", 15..25, 26..40)),
            Life.PHONE to listOf(rough("a phone screen", Form.RECTANGLE, "mm", 140..160, 65..75), t("a phone", Form.BOX, "mm", 145..165, 8..10, 70..77), rough("an app picture", Form.SQUARE, "mm", 9..12), rough("a play button", Form.TRIANGLE, "mm", 10..16, 9..14), t("a camera lens", Form.CIRCLE, "mm", 6..14), t("a phone stand", Form.CORNER, "°", 45..80), t("a charging cable", Form.LINE, "cm", 100..200), t("a phone wedge", Form.RAMP, "cm", 8..12, 5..8), t("a round speaker", Form.CYLINDER, "cm", 7..9, 10..20)),
            Life.NATURE to listOf(rough("a pond", Form.CIRCLE, "m", 6..30), t("a honeycomb cell", Form.HEXAGON, "mm", 5..6), t("a tree trunk", Form.CYLINDER, "cm", 25..60, 300..900), rough("a hill", Form.CONE, "m", 200..600, 60..150), t("a bird's beak", Form.CORNER, "°", 5..50), rough("a pine tree", Form.TRIANGLE, "m", 3..6, 7..15), t("a fish tank", Form.BOX, "cm", 45..90, 30..45, 25..40), t("an orange", Form.BALL, "cm", 6..9), rough("a stingray", Form.KITE, "cm", 50..90, 95..180), t("a python", Form.LINE, "m", 2..5), rough("a hillside", Form.RAMP, "m", 50..120, 10..40), t("a dog run", Form.RECTANGLE, "m", 8..15, 3..6)),
            Life.SCIENCE to listOf(t("a glass dish", Form.CIRCLE, "cm", 9..10), rough("a test tube", Form.CYLINDER, "mm", 12..20, 100..150), t("a rocket nose", Form.CONE, "m", 2..5, 4..10), rough("a crater", Form.CIRCLE, "km", 5..90), t("a solar panel", Form.RECTANGLE, "cm", 165..200, 95..110), t("a mirror tile", Form.HEXAGON, "cm", 130..132), t("a planet model", Form.BALL, "cm", 5..30), t("a pair of compasses", Form.CORNER, "°", 10..90), t("a prism of glass", Form.TRIANGLE, "mm", 25..50, 22..43), t("a test ramp", Form.RAMP, "cm", 60..150, 15..50), t("a chip", Form.SQUARE, "mm", 8..40), t("a light beam", Form.LINE, "m", 2..30)),
            Life.ART to listOf(t("a canvas", Form.RECTANGLE, "cm", 40..90, 30..39), t("a cinema screen", Form.RECTANGLE, "m", 12..20, 6..9), t("a photo", Form.RECTANGLE, "cm", 15..15, 10..10), t("a square frame", Form.SQUARE, "cm", 15..40), t("a rangoli", Form.CIRCLE, "cm", 60..200), t("an easel", Form.CORNER, "°", 15..35), t("a pencil", Form.LINE, "mm", 90..175), rough("a paint tube", Form.CYLINDER, "mm", 20..30, 90..130), t("a spotlight", Form.CONE, "m", 2..4, 4..8), t("a paper kite", Form.KITE, "cm", 30..60, 45..90), t("a bunting flag", Form.TRIANGLE, "cm", 12..20, 15..25), t("a bead", Form.BALL, "mm", 4..12)),
        )
    }
}
