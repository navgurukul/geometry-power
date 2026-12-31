package org.navgurukul.geometry.g31

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.meetPieces
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.geo.ticks
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.round

// Way in 1. You only ask who is nearer, and a straight line comes up out of the grass.

@Composable internal fun WhoseCatch(stage: Stage) = when (stage.depth) { 1 -> FirstBump(stage); 2 -> ThirdRunner(stage); 3 -> PullMeena(stage); else -> NoOther(stage) }

/** Rows of ten high balls, for those who would rather tap than rub: each row crosses the border once. */
private val ROWS = listOf(14.0, -14.0, 28.0, -28.0, 0.0, 21.0, -21.0, 7.0, -7.0, 35.0, -35.0)
internal fun Ground.row(t: Turf, k: Int) { val u = (t.d - t.a).unit; for (i in 0 until 10) blades!!.rub(t.centre + t.out * ROWS[k % ROWS.size] + u * (i * 8.0 - 36), 5.0); tick++ }

@Composable private fun FirstBump(stage: Stage) { val t = remember { Turf(stage) }; val homes = remember { listOf(t.a, t.d) }; val g = rememberGround(true, stage.still); var step by remember { mutableIntStateOf(0) }; val run = rememberRun(g.shot, stage.still, 1400); val sound = LocalSounds.current; val buzz = rememberBuzz(); var rows by remember { mutableIntStateOf(0) }; val awake = rememberAwake(); val pull = remember { Pull() }; val there = run.value >= 1f
    val s = g.shot; val drawn = rememberRun(if (step == 4) 1 else null, stage.still, 1200)
    LaunchedEffect(s, there) { if (s != null && there) { if (s.bump) sound.good() else sound.thud(); buzz(); if (s.bump && step == 0) { g.stars = g.stars + s.at; step = 1 } else if (s.bump && step == 3) { if (g.stars.none { it far s.at < 1 }) g.stars = g.stars + s.at; if (g.stars.size >= 3) { g.shot = null; step = 4 } } } }
    fun bare(sign: Int) = g.blades!!.along(t.a, t.d, 5.0 * sign, 34.0 * sign) < 0.45 // from the middle of AD out along the border
    fun rubbed() { g.tick++; if (step == 2 && !bare(1) && !bare(-1)) { sound.good(); step = 3; g.shot = null; g.ball = g.stars.first() } }
    fun ride(p: P) { val q = settle(p, t.a, t.d); g.shot = null; g.ball = if ((q far p) < 6) t.rail(p) else p.within(38.0) }
    if (step == 5) { Question(stage, remember { Make.of(stage.rng, "tick-all", stage.world, 0.25) }) { stage.done(Keepsake("Places equally far from two points make one straight line. It cuts the gap in half, square-on.", "PA = PD", "Asha and Dev bumped at ${g.stars.size} places, and every one was on the line.")) }; return }
    val b = g.ball; val far = if (step >= 3 && b != null) homes.map { it far b } else if (s != null && there) s.far else null; val fresh = b != null && g.stars.none { it far b < 9 } && settle(b, t.a, t.d).near(b, 1e-6)
    Place(Airs.dusk, when (step) { 0 -> if (s == null || !there) "Both run 'equally fast' for the ball. Tap where they would 'bump'." else "'${Turf.NAMES[s.first]}' gets there first. Tap nearer to the one who was 'late'."
        1 -> "Bump! They ran just as far. Is that the 'only' place?"; 2 -> "Rub the grass. Each blade takes the pattern of whoever is 'nearer'."; 3 -> if (g.stars.size == 1) "A border! Slide the ball along it. Where 'else' do they bump?" else "Another! Find one 'far' from both stars."
        else -> "Every place 'equally far' from both lies on one straight line." }, when (step) { 0 -> if (s == null) "Asha has stripes, Dev has dots." else ""; 2 -> if (!bare(1) && bare(-1) || bare(1) && !bare(-1)) "And on the 'other' side of them?" else "Rub right across, and beyond."; 4 -> "Its name: the 'perpendicular bisector'."; else -> "" }, high = 172,
        pad = { if (step in listOf(0, 3)) Distances(far, on = true); when (step) { 1 -> Reach { Pick("Only there") { step = 2 }; Pick("There are more") { step = 2 } }; 2 -> Reach { Pick("Ten balls") { g.row(t, rows); rows++; awake.stir(); rubbed() } }
            3 -> Reach { Nudge("Ball") { v -> val u = t.out * if ((v dot t.out) + (v dot (t.d - t.a).unit) * 0.01 >= 0) 1.0 else -1.0; ride(t.rail((g.ball ?: s?.at ?: t.centre) + u * 6.0)) }; Go("Drop it here", fresh) { val q = g.ball ?: return@Go; g.ball = null; g.shot = Shot(q, q, homes, true, 1) } }
            4 -> Go("Now you") { step = 5 } } }) {
        Pitch(g, homes, step, stage.still, run, awake, fair = if (step == 4) listOf(fairLine(t.a, t.d).let { Triple(it.first, it.second, drawn.value) }) else emptyList(), ways = step == 3,
            onDown = { p -> when (step) { 0 -> s == null || there; 2 -> { g.blades!!.rub(p, 5.0); rubbed(); true }; 3 -> { if (s != null && there) { g.shot = null; g.ball = s.at }; g.ball?.let { if (pull.take(p, it, 11.0)) g.held = true }; true }; else -> false } },
            onMove = { p, _ -> when (step) { 2 -> { g.blades!!.rub(p, 5.0); rubbed() }; 3 -> if (pull.on) ride(p + pull.off) } },
            onUp = { p, tapped -> if (step == 0) { if (tapped) g.shot = shoot(stage, p.within(41.0), homes, (s?.n ?: 0) + 1) } else if (step == 3) { g.held = false; if (tapped && !pull.on) ride(t.rail(p)) else g.ball?.let { ride(t.rail(it)) }; pull.on = false } },
            spots = { plot -> if (step == 0) for ((n, q) in listOf("Beside Dev" to t.d + (t.a - t.d).unit * 8.0, "Halfway" to t.centre, "Halfway, further out" to t.centre + t.out * 18.0)) QuietSpot(n, plot.at(q)) { if (s == null || there) g.shot = shoot(stage, q, homes, (s?.n ?: 0) + 1) } }) { plot ->
            if (step == 4 && drawn.value > 0.6f) { side(plot, t.a, t.d, CREAM, 2.5.dp, dash = true); ticks(plot, t.a, t.centre, 1, GOLD); ticks(plot, t.centre, t.d, 1, GOLD); corner(plot, t.d, t.centre, t.centre + t.out * 30.0, GOLD, fill = false) } } } }

@Composable private fun ThirdRunner(stage: Stage) { val t = remember { Turf(stage) }; val m = remember { t.meena(40.0) }; val g = rememberGround(true, stage.still); var step by remember { mutableIntStateOf(0) }; val run = rememberRun(g.shot, stage.still, 1400); val sound = LocalSounds.current; val buzz = rememberBuzz(); var rows by remember { mutableIntStateOf(0) }; val awake = rememberAwake(); val pull = remember { Pull() }; val there = run.value >= 1f; val s = g.shot; var lost by remember { mutableStateOf(false) }
    val homes = remember(step >= 2) { if (step >= 2) listOf(t.a, t.d, m) else listOf(t.a, t.d) }; val goal = remember { spot(t.a, t.d, m)!! }; val ringed = rememberRun(if (step == 4) 1 else null, stage.still, 900); val lines = rememberRun(if (step == 4) 1 else null, stage.still, 900)
    LaunchedEffect(Unit) { g.stars = listOf(t.centre) }
    LaunchedEffect(s, there) { if (s != null && there) { val new = s.bump && (step > 0 || (s.at far t.centre) >= 9); if (new) sound.good() else sound.thud(); buzz(); if (new && step == 0) { g.stars = g.stars + s.at; step = 1 } else if (new && step == 3) { g.stars = listOf(s.at); step = 4 } } }
    fun covered(): Double { val b = g.blades!!; var hit = 0; for (i in 0 until 24) if (b.rubbed(goal + P.polar(if (i % 2 == 0) 5.0 else 10.0, i * 15.0))) hit++; return hit / 24.0 }
    fun rubbed() { g.tick++; val b = g.blades!!; if (step == 1 && b.along(t.a, t.d, 5.0, 34.0) >= 0.4 && b.along(t.a, t.d, -5.0, -34.0) >= 0.4) { sound.good(); step = 2; g.shot = null; g.stars = emptyList(); b.none() } else if (step == 2 && covered() >= 0.66) { sound.good(); step = 3; g.ball = t.centre - t.out * 12.0 } }
    fun ride(p: P) { g.shot = null; g.ball = if ((goal far p) < 2.6) goal else p.within(41.0) }
    if (step == 5) { Question(stage, remember { Make.of(stage.rng, "three-fair", stage.world, 0.45) }) { stage.done(Keepsake("Fair to two is a line. Fair to three is one spot, where two such lines cross.", "PA = PD = PM", "25 m from Asha, from Dev and from Meena. The spot is called the circumcentre.")) }; return }
    val b = g.ball; val far = if (step >= 3 && b != null) homes.map { it far b } else if (s != null && there) s.far else null; val why = if (step == 3 && s != null && there && !s.bump) late(s.far) else null
    Place(Airs.dusk, when (step) { 0 -> if (s == null || !there) "They bump at the star, 20 m each. Tap 'another' place where they bump." else if (s.bump) "That is the star again. Tap one 'far' from it." else "'${Turf.NAMES[s.first]}' was nearer. Tap closer to the one who was 'late'."
        1 -> "There are more. Rub the grass: each blade shows who is 'nearer'."; 2 -> "Meena comes too. Rub again: where do all 'three' patterns meet?"; 3 -> why?.first ?: "Put the ball where 'all three' bump."; else -> "One ring touches all three. Its middle is the 'circumcentre'." },
        when (step) { 0 -> if (s == null) "Both run equally fast, in straight lines." else ""; 2 -> "Meena wears waves."; 3 -> why?.second ?: if (lost && far != null && b?.near(goal, 1e-6) == false) late(far).second else ""; 4 -> "Two fair lines, and only 'one' crossing."; else -> "" }, high = 172,
        pad = { if (step in listOf(0, 3, 4)) Distances(if (step == 4) homes.map { it far goal } else far, on = true); when (step) { 1, 2 -> Reach { Pick("Ten balls") { g.row(t, rows); rows++; awake.stir(); rubbed() } }
            3 -> Reach { Nudge("Ball") { v -> ride((g.ball ?: s?.at ?: t.centre) + v * 5.0) }; Go("Drop it here", b != null) { val q = g.ball ?: return@Go; g.ball = null; g.shot = Shot(q, q, homes, q.near(goal, 1e-6), 1) } }; 4 -> Go("Now you") { step = 5 } } }) {
        Pitch(g, homes, step, stage.still, run, awake, fair = if (step == 4) listOf(fairLine(t.a, t.d), fairLine(t.d, m)).map { Triple(it.first, it.second, lines.value) } else emptyList(), ways = step == 3, ring = if (step == 4) Circle(goal, goal far m) else null, ringed = ringed.value,
            onDown = { p -> when (step) { 0 -> s == null || there; 1, 2 -> { g.blades!!.rub(p, 5.0); rubbed(); true }; 3 -> { if (s != null && there) { g.shot = null; g.ball = s.at }; g.ball?.let { if (pull.take(p, it, 11.0)) g.held = true }; true }; else -> false } },
            onMove = { p, _ -> when (step) { 1, 2 -> { g.blades!!.rub(p, 5.0); rubbed() }; 3 -> if (pull.on) ride(pull.to(p)) } },
            onUp = { p, tapped -> if (step == 0) { if (tapped) g.shot = shoot(stage, p.within(41.0), homes, (s?.n ?: 0) + 1) } else if (step == 3) { g.held = false; if (tapped && !pull.on) ride(p) else if (pull.on && !tapped) lost = pull.lost(stage, 2 * Turf.H); pull.on = false } },
            spots = { plot -> if (step == 0) for ((n, q) in listOf("Beside Dev" to t.d + (t.a - t.d).unit * 8.0, "Halfway, further out" to t.centre + t.out * 18.0)) QuietSpot(n, plot.at(q)) { if (s == null || there) g.shot = shoot(stage, q, homes, (s?.n ?: 0) + 1) } else if (step == 3) QuietSpot("Where the three patterns meet", plot.at(goal)) { ride(goal) } }) } }

/** Where all three bump while Meena walks in: on her side, halfway, behind them, and nowhere. */
@Composable private fun PullMeena(stage: Stage) { val t = remember { Turf(stage) }; var m by remember { mutableDoubleStateOf(40.0) }; val g = rememberGround(true, stage.still); var step by remember { mutableIntStateOf(0) }; val run = rememberRun(g.shot, stage.still, 1400); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val pull = remember { Pull() }; val there = run.value >= 1f; val s = g.shot; var misses by remember { mutableIntStateOf(0) }
    val homes = listOf(t.a, t.d, t.meena(m)); val goal = if (m < 0.5) null else spot(homes[0], homes[1], homes[2])
    LaunchedEffect(s, there) { if (s != null && there) { if (s.bump) sound.good() else { sound.thud(); misses++ }; buzz(); if (s.bump && step == 0) { step = 1; g.shot = null; g.blades!!.all(); g.tick++ } } }
    fun walk(to: Double) { val k = to.coerceIn(0.0, 40.0); val was = m; m = if (step == 1 && abs(k - 20) < 1.3) 20.0 else if (step == 3 && k < 2.5) 0.0 else round(k); if (m != was && m == round(m / 5) * 5) buzz() }
    fun lift() { if (step == 1 && m == 20.0 || step == 2 && m in 1.0..14.0 || step == 3 && m == 0.0) { sound.good(); step++ } }
    if (step == 5) { Question(stage, remember { Make.of(stage.rng, "three-fair", stage.world, 0.62) }) { stage.done(Keepsake("The place fair to all three corners can lie inside, on a side or outside. Three in one row have none.", "PA = PD = PM", "You walked Meena in from 40 m to 0, and the spot went from her side, through the middle, to behind.")) }; return }
    val away = goal?.let { t.along(it) }
    Place(Airs.dusk, when (step) { 0 -> if (s == null || !there) "The whole line is fair to Asha and Dev. Tap where 'all three' bump." else "'${Turf.NAMES[s.first]}' gets there first. Tap further along, towards whoever is 'late'."
        1 -> "'Pull Meena' in, until all three bump exactly 'between' the two."; 2 -> "Halfway! Now Meena's corner is 'square'. Pull her closer still."; 3 -> "The place is 'behind' them now, and still fair. Put her in their 'row'."; else -> "In one row there is 'no' such place: the borders never cross." },
        when (step) { 0 -> if (misses > 0) "On the white line, Asha and Dev are even." else ""; in 1..3 -> if (goal != null && (goal far P.O) > 47) "The place is off the ground now." else ""; else -> "If they are not in a row, there is always 'one'." }, high = 172,
        pad = { if (step < 4) Distances(if (step == 0) (if (s != null && there) s.far else null) ?: List(3) { -1.0 } else goal?.let { c -> homes.map { it far c } } ?: List(3) { -1.0 }, on = true)
            if (step == 0) Reach { Pick("Rub it for me") { g.blades!!.all(); g.tick++; awake.stir() } }; if (step in 1..3) Reach { Pick("Meena 5 m in", enabled = m > 0) { walk((m - 5).coerceAtLeast(0.0)); lift() }; Pick("5 m out", enabled = m < 40) { walk(m + 5); lift() } }; if (step == 4) Go("Now you") { step = 5 } }) {
        Pitch(g, homes, step, stage.still, run, awake, fair = if (step == 0) listOf(fairLine(t.a, t.d).let { Triple(it.first, it.second, 1f) }) else emptyList(), ring = if (step in 1..4 && goal != null && goal.len < 90) Circle(goal, goal far t.a) else null,
            onDown = { p -> when (step) { 0 -> s == null || there; in 1..3 -> { if (pull.take(p, homes[2], 11.0)) g.held = true; pull.on }; else -> false } }, onMove = { p, _ -> if (step in 1..3 && pull.on) walk(t.along(p + pull.off)) },
            onUp = { p, tapped -> g.held = false; if (step == 0) { if (tapped) g.shot = shoot(stage, p.within(41.0), homes, (s?.n ?: 0) + 1) } else if (step in 1..3 && pull.on) lift(); pull.on = false },
            spots = { plot -> if (step == 0) for ((n, q) in listOf("Halfway" to t.centre, "Further towards Meena" to t.centre + t.out * 15.0)) QuietSpot(n, plot.at(q)) { if (s == null || there) g.shot = shoot(stage, q, homes, (s?.n ?: 0) + 1) } }) { plot ->
            if (step in 1..3) { arrow(plot, homes[2] - t.out * 4.5, homes[2] - t.out * 10.0, CREAM, 3.dp) }; if (step in 1..4 && goal != null) { val c = plot.at(goal); star(c, 1.25f); plot.ink.dot(c, 12.dp.toPx()) }
            if (step == 2 && away != null && abs(away) < 0.3) corner(plot, t.a, homes[2], t.d, GOLD, fill = false) } } }

/** Why no bump lies off the border, and why the third border has no choice. */
@Composable private fun NoOther(stage: Stage) { val t = remember { Turf(stage) }; val g = rememberGround(false, stage.still); var step by remember { mutableIntStateOf(0) }; var p by remember { mutableStateOf<P?>(null) }; val fold = rememberRun(if (step >= 2) 1 else null, stage.still, 1300); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); var wrong by remember { mutableStateOf("") }; val m = remember { t.meena(26.0) }; var picked by remember { mutableStateOf(listOf<String>()) }
    // Whoever has the shorter way is "near"; the other's run must cross the border.
    val near = p?.let { if ((it far t.a) < (it far t.d)) 0 else 1 } ?: 1; val far = 1 - near; val ends = listOf(t.a, t.d); val names = Turf.NAMES; val letters = listOf("A", "D"); val u = t.out * 200.0
    val x = p?.let { meetPieces(ends[far], it, t.centre - u, t.centre + u) }
    fun drop(q0: P) { val q = q0.within(38.0); val off = q - settle(q, t.a, t.d); val r = if (off.len < 7) settle(q, t.a, t.d) + (if (off.len < 0.5) (t.d - t.a).unit else off.unit) * 7.0 else q; p = if ((r - t.centre).let { abs(it dot t.out) } < 6) r + t.out * 9.0 else r; g.ball = p; step = 1; sound.pop() }
    val goal = remember { spot(t.a, t.d, m)!! }; val homes = if (step >= 4) listOf(t.a, t.d, m) else ends; val third = rememberRun(if (step == 5) 1 else null, stage.still, 1000)
    if (step == 6) { Question(stage, remember { Make.of(stage.rng, "how-many", stage.world, 0.5) }) { stage.done(Keepsake("Off the border, one of the two is always nearer. So the border holds every fair place, and nothing else.", "PA = PD and PD = PM, so PA = PM", "The far one's run crosses the border at X, where XA = XD. From there the straight way is shorter.")) }; return }
    Place(Airs.dusk, when (step) { 0 -> "Could they bump 'off' this border? Drop a ball there and see."; 1 -> "${names[far]}'s run must 'cross' the border. Tap where."; 2 -> if (fold.value < 1f) "X is on the border, so 'XA = XD'. Watch that piece fold over." else "${names[near]} can go straight, or by X. Which way is 'shorter'?"
        3 -> "By X is just as long as ${names[far]}'s run. So ${names[near]}, going straight, is 'nearer'."; 4 -> "P is on two borders. Tap 'two' facts that force the third one through P."; else -> "PA and PM both equal 'PD'. So the third border has 'no choice'." },
        when (step) { 1 -> "Follow the dashed line from ${names[far]}."; 2 -> wrong; 3 -> "Off the border somebody always is."; 4 -> wrong; 5 -> "One spot, fair to all three."; else -> "" }, high = 172,
        pad = { if (step in 1..3 && p != null) Distances(ends.map { it far p!! }); if (step in 2..3) Reach { Note("X${letters[far]} = X${letters[near]}", on = true) }
            when (step) { 0 -> Reach { Pick("Drop one on Dev's side") { drop(t.centre + (t.d - t.a).unit * 12.0 + t.out * 20.0) } }; 2 -> if (fold.value >= 1f) Reach { Pick("Straight") { wrong = ""; sound.good(); step = 3 }; Pick("By X") { wrong = "Pull that way tight, and it gets shorter." } }; 3 -> Go("And with three?") { step = 4; g.ball = goal; wrong = "" }
                4 -> { Reach { for (f in listOf("PA = PD", "AD = DM", "PD = PM", "XA = XD")) Pick(f, on = f in picked) { picked = if (f in picked) picked - f else (picked + f).takeLast(2); wrong = "" } }; Go("These two", picked.size == 2) { if (forces(t.a, t.d, m, goal, picked)) { sound.good(); step = 5; wrong = "" } else wrong = if ("AD = DM" in picked) "AD and DM are not ways to P." else "X is gone. Which facts share a 'letter pair'?" } }; 5 -> { Reach { Note("PA = PD"); Note("PD = PM"); Note("PA = PM", on = true) }; Go("Now you") { step = 6 } } } }) {
        Pitch(g, homes, step, stage.still, null, awake, letters = true, fair = listOfNotNull(fairLine(t.a, t.d).let { Triple(it.first, it.second, 1f) }, fairLine(t.d, m).takeIf { step >= 4 }?.let { Triple(it.first, it.second, 1f) }, fairLine(t.a, m).takeIf { step == 5 }?.let { Triple(it.first, it.second, third.value) }),
            named = { listOfNotNull(if (step in 2..3 && x != null) name("X", x, CREAM, 19f) else null, if (step >= 4) name("P", goal, GOLD, 19f) else null) }, onDown = { step < 2 }, onUp = { q, tapped -> if (tapped && step == 0) drop(q) else if (tapped && step == 1) { if (x != null && (q far x) < 7) { buzz(); step = 2 } else drop(q) } },
            spots = { plot -> if (step == 1 && x != null) QuietSpot("Where ${names[far]}'s run crosses the border", plot.at(x)) { step = 2 } }) { plot -> val q = p
            if (q != null && x != null && step in 1..3) { val k = part(fold.value, 0.15f, 1f).toDouble(); side(plot, ends[far], q, COATS[far], 4.dp, dash = step == 1); if (step >= 2) { val bent = along(ends[far], ends[near], k); side(plot, x, q, COATS[far], 4.dp); side(plot, bent, x, COATS[far], 4.dp); if (k >= 1.0) side(plot, ends[near], q, COATS[near], if (step == 3) 6.dp else 4.dp); drawCircle(CREAM, 6.dp.toPx(), plot.at(x)); drawCircle(COATS[far], 4.dp.toPx(), plot.at(x)); plot.ink.dot(plot.at(x), 6.dp.toPx()) } }
            if (step >= 4) homes.forEachIndexed { i, h -> side(plot, h, goal, COATS[i], 3.5.dp); ticks(plot, h, goal, 1, CREAM) } } } }
