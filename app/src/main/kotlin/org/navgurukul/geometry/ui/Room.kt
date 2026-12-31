package org.navgurukul.geometry.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.Brain
import org.navgurukul.geometry.Place
import org.navgurukul.geometry.Why
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Moment
import org.navgurukul.geometry.core.learn.Note
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.EllaSays
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Sheet
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Nib
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import kotlin.math.cos
import kotlin.math.sin

// The room the learner comes back to: one doorway, two windows, and a shelf of things that are theirs. Not a menu, and nothing in it counts anything.

/** A doorway: straight sides and a round top. */
internal val Arch: Shape = GenericShape { s, _ -> val r = minOf(s.height * 0.3f, s.width / 2); moveTo(0f, s.height); lineTo(0f, r); arcTo(Rect(0f, 0f, s.width, 2 * r), 180f, 180f, false); lineTo(s.width, s.height); close() }
private val Gable: Shape = GenericShape { s, _ -> val r = s.height * 0.17f; moveTo(0f, s.height); lineTo(0f, r); lineTo(s.width / 2, 0f); lineTo(s.width, r); lineTo(s.width, s.height); close() }
internal val Eight: Shape = GenericShape { s, _ -> val c = minOf(s.width, s.height) * 0.17f; moveTo(c, 0f); lineTo(s.width - c, 0f); lineTo(s.width, c); lineTo(s.width, s.height - c); lineTo(s.width - c, s.height); lineTo(c, s.height); lineTo(0f, s.height - c); lineTo(0f, c); close() }

private val WALL = Color(0xFFFFFFFF); private val WOOD = Color(0xFFD9B48A); private val GRAIN = Color(0xFFB98B5C)

/** What an opening says: a question or an invitation, never a topic name. [at] is which of the three it is, so two never say the same. */
private fun invite(brain: Brain, m: Moment, at: Int) = when (m) {
    is Moment.Teach -> if (m.again) m.pick.approach.title else brain[m.topic].hook
    is Moment.Recall -> if (m.look != null) "Will your eye be fooled this time?" else listOf("Is this still in your head?", "Remember this one?", "Could you still do this?")[at]
    is Moment.Mix -> listOf("Two ideas, taking turns", "First one idea, then the other", "Two ideas, mixed up")[at]
    is Moment.Repair -> listOf("Something odd to show you", "Look twice at this one", "What is going on here?")[at]
    is Moment.Play -> listOf("Play with this one", "Want a game?", "Come and play")[at]
    is Moment.Prove -> listOf("This one, on your own", "A new kind of puzzle", "New puzzle, old idea")[at]
}

@Composable
internal fun Table(brain: Brain, phone: Phone) {
    val doors = brain.doors
    BoxWithConstraints(Modifier.fillMaxSize().drawBehind { val y = size.height - 118.dp.toPx(); drawRect(Color(0xFFE3EED2), Offset(0f, y), Size(size.width, size.height - y)); drawRect(Color.White, Offset(0f, y - 5.dp.toPx()), Size(size.width, 5.dp.toPx())) }) { val tall = maxHeight
        // The least height that holds everything. Above it, whatever is left goes to the pictures; below it, the wall scrolls.
        val asks = doors.mapIndexed { i, m -> invite(brain, m, i).length }; val letters = LocalDensity.current.fontScale; fun lines(n: Int, each: Float) = kotlin.math.ceil(n * letters / each)
        val first = 24 + 26 * letters * lines(asks.firstOrNull() ?: 0, 24f); val rest = if (doors.size < 2) 0f else 18 + 21 * letters * maxOf(2f, lines(asks.drop(1).max(), 15f))
        val need = 46 + 66 * letters + first + 150 + (if (rest > 0) rest + 96 else 0f) + (if (brain.shelf.rate.show) 104 + 48 * letters else 0f) + 84 + 18 * letters
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).height(maxOf(tall, need.dp)), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.weight(1f).widthIn(max = WIDEST).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp), Arrangement.spacedBy(12.dp)) {
                EllaSays(brain.word ?: doors.firstOrNull()?.why ?: "This room is still being built. Come back soon.", size = 60.dp)
                if (doors.isNotEmpty()) Opening(brain, doors[0], 0, Modifier.weight(0.58f, fill = false).heightIn(max = 400.dp).fillMaxWidth(), Arch)
                if (doors.size > 1) Row(Modifier.weight(0.42f, fill = false).heightIn(max = 260.dp).fillMaxWidth(), Arrangement.spacedBy(14.dp)) { doors.drop(1).forEachIndexed { i, m -> Opening(brain, m, i + 1, Modifier.weight(1f), if (i == 0) Gable else Eight) } }
                if (brain.shelf.rate.show) Pinned(brain, phone)
            }
            Ledge(brain)
        } }
}

/** A door or a window: a living picture in a frame, and its question on the step below. */
@Composable
private fun Opening(brain: Brain, m: Moment, at: Int, modifier: Modifier, shape: Shape) { val big = at == 0; val words = invite(brain, m, at); val edge: Dp = if (big) 8.dp else 6.dp
    Press({ brain.open(m) }, modifier.semantics(mergeDescendants = true) { contentDescription = words.replace("'", "") }, color = Color.Transparent, shape = RectangleShape, border = null) { Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = if (big) 10.dp else 6.dp).drawBehind { val o = shape.createOutline(size, layoutDirection, this); val p = (o as androidx.compose.ui.graphics.Outline.Generic).path; drawPath(p, WALL); drawPath(p, Ella.purpleDark.copy(alpha = 0.35f), style = Stroke(1.5.dp.toPx())) }.padding(start = edge, end = edge, top = edge).clip(shape).background(Ella.lilac)) { key(m) { brain[m.topic].Poster(Modifier.fillMaxSize()) } }
        Box(Modifier.fillMaxWidth().background(WALL, RoundedCornerShape(if (big) 14.dp else 10.dp)).drawBehind { drawRoundRect(Ella.purpleDark.copy(alpha = 0.35f), style = Stroke(1.5.dp.toPx()), cornerRadius = CornerRadius((if (big) 14.dp else 10.dp).toPx())) }.heightIn(min = if (big) 0.dp else 58.dp).padding(horizontal = if (big) 16.dp else 10.dp, vertical = if (big) 11.dp else 8.dp), Alignment.Center) {
            Say(words, Modifier.fillMaxWidth(), if (big) display(if (words.length > 54) 18.sp else 21.sp).copy(lineHeight = if (words.length > 54) 22.sp else 25.sp) else sans(15.sp, weight = FontWeight.SemiBold, align = TextAlign.Center)) } } } }

/** A note pinned to the wall, now and then. */
@Composable
private fun Pinned(brain: Brain, phone: Phone) = Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp).rotate(-1.2f)) {
    Column(Modifier.fillMaxWidth().background(Ella.sunWash, RoundedCornerShape(4.dp)).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) { Say("For a grown-up: is Geometry Power any use? A rating helps others find it.", style = sans(16.sp, weight = FontWeight.SemiBold, align = TextAlign.Center))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { QuietButton("Rate on Play", { brain.rated(); phone.rate() }); QuietButton("Not now", { brain.rateLater() }) } }
    Canvas(Modifier.size(18.dp).align(Alignment.TopCenter)) { drawCircle(Color(0x33000000), size.width * 0.4f, center + Offset(2f, 4f)); drawCircle(Ella.pink, size.width * 0.4f); drawCircle(Color.White.copy(alpha = 0.7f), size.width * 0.12f, center - Offset(size.width * 0.12f, size.width * 0.12f)) } }

/** A shelf along the wall with the learner's own things on it. */
@Composable
private fun Ledge(brain: Brain) = Box(Modifier.fillMaxWidth().padding(top = 14.dp).drawBehind { val y = 52.dp.toPx(); drawRect(WOOD, Offset(0f, y), Size(size.width, size.height - y)); drawRect(GRAIN, Offset(0f, size.height - 4.dp.toPx()), Size(size.width, 4.dp.toPx())) }, Alignment.Center) {
    Row(Modifier.widthIn(max = WIDEST).fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
        Thing("Rule Book", "My Rule Book", { brain.go(Place.Book) }) { notebook() }; Thing("My sky", "Ideas that have stayed with me", { brain.go(Place.Sky) }) { telescope() }
        Thing("Noticed", "What you noticed about me", { brain.go(Place.Noticed) }) { lens() }; Thing("Find", "I came for something", { brain.go(Place.Asking) }) { signpost() } } }
@Composable
private fun androidx.compose.foundation.layout.RowScope.Thing(label: String, says: String, onClick: () -> Unit, draw: DrawScope.() -> Unit) = Press(onClick, Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = says }, color = Color.Transparent, shape = RectangleShape, border = null) { Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    Canvas(Modifier.size(52.dp)) { draw() }
    Box(Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 11.dp), Alignment.Center) { T(label, sans(13.5.sp, Color(0xFF4A2F12), FontWeight.Bold, TextAlign.Center)) } } }

private fun DrawScope.of(vararg xy: Float) = Path().apply { for (i in xy.indices step 2) { val x = xy[i] / 52 * size.width; val y = xy[i + 1] / 52 * size.height; if (i == 0) moveTo(x, y) else lineTo(x, y) } }
private fun DrawScope.at(x: Float, y: Float) = Offset(x / 52 * size.width, y / 52 * size.height)
private fun DrawScope.k(v: Float) = v / 52 * size.width
private fun DrawScope.notebook() { drawRoundRect(Ella.purpleDark, at(10f, 8f), Size(k(33f), k(44f)), CornerRadius(k(4f))); drawRoundRect(Ella.purple, at(14f, 8f), Size(k(29f), k(44f)), CornerRadius(k(4f))); drawPath(of(21f, 36f, 37f, 36f, 32f, 20f).apply { close() }, Ella.sun, style = Stroke(k(3f), join = StrokeJoin.Round)); for (i in 0..4) drawCircle(Ella.white, k(1.5f), at(12f, 14f + i * 8)) }
private fun DrawScope.telescope() { for (x in listOf(14f, 26f, 38f)) drawLine(GRAIN, at(26f, 30f), at(x, 52f), k(3f), StrokeCap.Round); drawPath(of(8f, 34f, 11f, 40f, 40f, 24f, 35f, 14f).apply { close() }, Color(0xFF39406F)); drawPath(of(35f, 12f, 41f, 25f, 46f, 22f, 40f, 9.5f).apply { close() }, Ella.sun); drawCircle(Ella.sun, k(1.6f), at(12f, 13f)); drawCircle(Ella.sun, k(1.1f), at(22f, 7f)) }
private fun DrawScope.lens() { drawLine(GRAIN, at(34f, 35f), at(44f, 49f), k(6f), StrokeCap.Round); drawCircle(Ella.blueWash, k(15f), at(23f, 22f)); drawPath(of(16f, 27f, 31f, 26f, 22f, 14f).apply { close() }, Ella.pink, style = Stroke(k(2.6f), join = StrokeJoin.Round)); drawCircle(Color(0xFF39406F), k(15f), at(23f, 22f), style = Stroke(k(4f))) }
private fun DrawScope.signpost() { drawLine(GRAIN, at(26f, 8f), at(26f, 52f), k(4f), StrokeCap.Round); drawPath(of(12f, 12f, 38f, 12f, 45f, 18f, 38f, 24f, 12f, 24f).apply { close() }, Ella.green); drawPath(of(40f, 28f, 16f, 28f, 9f, 34f, 16f, 40f, 40f, 40f).apply { close() }, Ella.orange) }

// ---- The Rule Book ----

/** A rule as it stands in the notebook: found by the learner, in plain words. [faint] when it may have faded in their mind: the paper pales, the words stay easy to read. */
@Composable
internal fun Paper(k: Keepsake, faint: Boolean = false, picture: (@Composable () -> Unit)? = null, more: @Composable ColumnScope.() -> Unit = {}) = Row(Modifier.fillMaxWidth().background(if (faint) Color(0xFFF8F6EE) else Ella.sunWash, RoundedCornerShape(18.dp)).border(1.dp, if (faint) Ella.edge else Color.Transparent, RoundedCornerShape(18.dp)).padding(14.dp), Arrangement.spacedBy(12.dp)) {
    if (picture != null) Box(Modifier.size(62.dp).rotate(-3f).clip(RoundedCornerShape(12.dp)).alpha(if (faint) 0.5f else 1f)) { picture() }
    Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) { Say(k.words, style = sans(18.sp, weight = FontWeight.SemiBold)); if (k.symbols.isNotEmpty()) Geo(k.symbols, style = display(23.sp, Ella.purpleDark).copy(textAlign = TextAlign.Start)); if (k.example.isNotEmpty()) Say(k.example, style = sans(15.sp, Soft)); more() } }

@Composable
private fun Title(text: String, under: String = "") = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(2.dp)) { T(text, display(30.sp, Ella.purpleDark).copy(textAlign = TextAlign.Start)); if (under.isNotEmpty()) Say(under, style = sans(16.sp, Soft)) }

/** Growth as things the learner owns, not numbers about them. */
@Composable
internal fun Book(brain: Brain, phone: Phone) {
    BackHandler { brain.go(Place.Table) }; val pages = brain.shelf.pages.reversed().filter { p -> brain.topics.any { it.info.id == p.topic } }
    Column(Modifier.fillMaxSize().drawBehind { val g = 22.dp.toPx(); val c = Ella.blue.copy(alpha = 0.10f); var x = g / 2; while (x < size.width) { drawLine(c, Offset(x, 0f), Offset(x, size.height), 1f); x += g }; var y = g / 2; while (y < size.height) { drawLine(c, Offset(0f, y), Offset(size.width, y), 1f); y += g } }) {
        Page { Column { Leave("Close") { brain.go(Place.Table) }; Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp), Arrangement.spacedBy(14.dp)) {
            Title("My Rule Book", if (pages.isEmpty()) "" else "Rules you found, in plain words.")
            if (pages.isEmpty()) EllaSays("Empty for now. Every rule you 'find' goes in here.")
            pages.forEach { p -> val quiet = brain.quiet(p.topic)
                Paper(p.keep, quiet, { Small(brain[p.topic], 62) }) { Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp)) {
                    QuietButton(if (quiet) "Still true?" else "Try one", { brain.open(Moment.Recall(p.topic, "")) }); QuietButton("Share", { phone.shareRule(p.keep.words.replace("'", ""), p.keep.symbols) }) } } }
        } } } }
}

// ---- The sky ----

internal val NIGHTFALL = Color(0xFF1C1B3A)
/** The parts of geometry, two to a row across the sky, and the first idea of each. */
private val PARTS = listOf("Look" to 1, "Shapes" to 6, "Moves" to 14, "Measure" to 20, "Circles" to 25, "Make" to 30, "Solids" to 32, "Reason" to 36)
/** Each part of geometry has its own corner of the sky, and each idea its own place there for good. They open out from the middle like the seeds of a sunflower, so no two lie close. */
internal fun star(id: String, world: String): Offset { val w = PARTS.indexOfFirst { it.first == world }.coerceAtLeast(0); val k = ((id.filter { it.isDigit() }.toIntOrNull() ?: 0) - PARTS[w].second).mod(8)
    val row = w / 2; val right = w % 2 == 1; val c = Offset(if (right) 0.74f else 0.27f, 0.115f + 0.245f * row + (if (right) 0.03f else 0f)); val a = k * 2.4f + w * 1.1f; val r = kotlin.math.sqrt((k + 0.35f) / 7.35f)
    return Offset(c.x + r * 0.19f * cos(a), c.y + r * 0.088f * sin(a)) }
/** Joins the stars of one part by the shortest lines that leave none out. Such lines never cross. */
internal fun joined(at: List<Offset>): List<Pair<Int, Int>> { if (at.size < 2) return emptyList(); val inn = arrayListOf(0); val out = ArrayList<Pair<Int, Int>>()
    while (inn.size < at.size) { val next = inn.flatMap { a -> (at.indices - inn.toSet()).map { a to it } }.minBy { (a, b) -> (at[a] - at[b]).getDistance() }; out += next; inn += next.second }; return out }

/** Ideas that have stayed, as stars, those of one part of geometry joined into a figure of its own. Only what is lit is drawn: no empty places waiting, and no count. */
@Composable
internal fun Sky(brain: Brain) {
    BackHandler { brain.go(Place.Table) }; val lit = remember { brain.canDo().map { it.info.id } }; var chosen by remember { mutableStateOf<String?>(null) }; val still = LocalStill.current; val t = rememberFrames(on = !still, awake = rememberAwake()); val near = with(LocalDensity.current) { 40.dp.toPx() }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { T("What stays with me", display(24.sp, Color.White)); Press({ brain.go(Place.Table) }, color = Color.White.copy(alpha = 0.12f), shape = RoundedCornerShape(24.dp), border = null) { T("Close", sans(15.sp, Color.White, FontWeight.SemiBold), Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) } }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) { val w = constraints.maxWidth; val h = constraints.maxHeight; val at = remember(w, h) { lit.associateWith { star(it, brain[it].info.world).let { o -> Offset(o.x * w, o.y * h) } } }
            val parts = remember(at) { lit.groupBy { brain[it].info.world }.mapValues { (_, ids) -> ids.map(at::getValue) } }; val lines = remember(at) { parts.values.flatMap { ps -> joined(ps).map { (a, b) -> ps[a] to ps[b] } } }
            Canvas(Modifier.fillMaxSize().finger(onDown = { true }, onUp = { p, _ -> chosen = at.minByOrNull { (it.value - p).getDistance() }?.takeIf { (it.value - p).getDistance() < near }?.key })) {
                for (i in 0..40) drawCircle(Color.White.copy(alpha = 0.10f + 0.05f * (i % 3)), (0.6f + i % 3 * 0.35f).dp.toPx(), Offset((i * 0.7549f % 1) * size.width, (i * 0.5698f % 1) * size.height)) // dust, the same for everyone
                for ((a, b) in lines) drawLine(Ella.sun.copy(alpha = 0.4f), a, b, 1.5.dp.toPx(), StrokeCap.Round)
                for ((id, p) in at) { val glow = if (t.value in 0.01f..12f) 0.85f + 0.15f * sin(t.value * 1.7f + id.hashCode() % 7) else 1f; val big = if (id == chosen) 1.5f else 1f; drawCircle(Ella.sun.copy(alpha = 0.16f * glow), 17.dp.toPx() * big, p); drawCircle(Ella.sun.copy(alpha = 0.28f * glow), 9.dp.toPx() * big, p); drawCircle(Color(0xFFFFF3CF), 4.dp.toPx() * big, p) }
            }
            lit.forEach { id -> Star(brain[id].info.title, at.getValue(id)) { chosen = id } }
            if (lit.isEmpty()) Say("Dark for now. When an idea 'stays' with you, it lights up here.", Modifier.align(Alignment.Center).padding(40.dp), sans(19.sp, Color.White, FontWeight.SemiBold, TextAlign.Center), Ella.sun) }
        val id = chosen; Column(Modifier.fillMaxWidth().heightIn(min = 118.dp).padding(16.dp), Arrangement.spacedBy(10.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            if (id != null) { Say(brain[id].can, style = sans(18.sp, Color.White, FontWeight.SemiBold, TextAlign.Center), glow = Ella.sun); Press({ brain.open(Moment.Recall(id, "")) }, color = Color.White.copy(alpha = 0.14f), shape = RoundedCornerShape(22.dp), border = null) { T("Try it again", sans(16.sp, Color.White, FontWeight.SemiBold), Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) } }
            else if (lit.isNotEmpty()) T("Touch a star.", sans(16.sp, Color.White.copy(alpha = 0.7f), align = TextAlign.Center)) }
    }
}
@Composable private fun Star(says: String, at: Offset, onTap: () -> Unit) { val d = LocalDensity.current; Box(with(d) { Modifier.padding(start = (at.x.toDp() - 24.dp).coerceAtLeast(0.dp), top = (at.y.toDp() - 24.dp).coerceAtLeast(0.dp)) }.size(48.dp).semantics { contentDescription = says; onClick("Look at it") { onTap(); true } }) }
private fun androidx.compose.ui.semantics.SemanticsPropertyReceiver.onClick(label: String, act: () -> Boolean) = with(androidx.compose.ui.semantics.SemanticsActions) { this@onClick[OnClick] = androidx.compose.ui.semantics.AccessibilityAction(label, act) }

// ---- What I noticed ----

/** Everything the phone believes about the learner, open to them, and theirs to change. */
@Composable
internal fun Noticed(brain: Brain, phone: Phone) {
    BackHandler { brain.go(Place.Table) }; var erase by remember { mutableStateOf(false) }; var said by rememberSaveable { mutableStateOf("") }; val taken = remember { mutableStateListOf<String>() }; val notes = remember { brain.notes() }
    Column(Modifier.fillMaxSize()) { Leave("Close") { brain.go(Place.Table) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp), Arrangement.spacedBy(14.dp)) {
            Title("What I noticed", if (notes.isEmpty()) "" else "You know yourself best. If I'm wrong, tell me.")
            if (notes.isEmpty()) EllaSays("I don't know you well yet. We need a few days together first.", mood = EllaMood.CURIOUS)
            notes.forEach { n -> Observation(n, n.about in taken) { taken += n.about; brain.notMe(n) } }
            Sheet { Head("Your world"); Say("Many of our pictures and stories come from here. Tap to change it.", Modifier.fillMaxWidth(), sans(15.sp, Soft))
                Lives(brain::likes) { l -> brain.like(l, !brain.likes(l)) }
                val told = brain.learner.world.loves; if (told.isNotEmpty() && said.isBlank()) Say("You told me: \u201C$told\u201D", Modifier.fillMaxWidth(), sans(15.sp, Soft))
                Typing(said, { said = it }, "Tell me more about your days"); if (said.isNotBlank()) QuietButton("Remember this", { brain.heardAbout(said, emptySet()); said = "" }) }
            Sheet { Head("Why you're here"); Why.entries.forEach { w -> Pick(w.label, brain.why == w, Modifier.fillMaxWidth()) { brain.came(w) } } }
            Sheet { Head("Only on this phone"); Say("Nothing is sent anywhere. To move to another phone, save a copy and open it there.", Modifier.fillMaxWidth(), sans(15.sp, Soft))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { QuietButton("Save a copy", { phone.saveBackup() }); QuietButton("Open a copy", { phone.openBackup() }) }
                brain.word?.let { EllaSays(it, Modifier.fillMaxWidth().padding(top = 6.dp), size = 52.dp) }
                brain.offered?.let { c -> Column(Modifier.fillMaxWidth().padding(top = 6.dp).background(Ella.sunWash, RoundedCornerShape(18.dp)).padding(14.dp), Arrangement.spacedBy(10.dp)) { Say("Open this copy? It takes the place of everything here now.", Modifier.fillMaxWidth(), sans(16.sp, weight = FontWeight.SemiBold))
                    QuietButton("Open the copy", { brain.accept(c) }, Modifier.fillMaxWidth()); QuietButton("Keep what is here", { brain.decline() }, Modifier.fillMaxWidth()) } } }
            Sheet { Head("Help the app teach better"); Say("It keeps a log of what was hard and which ways of teaching worked. Read it first. Then send it, or don't.", Modifier.fillMaxWidth(), sans(15.sp, Soft)); QuietButton("What the app learned", { brain.go(Place.Log) }) }
            QuietButton(if (brain.shelf.sound) "Sound is on" else "Sound is off", { brain.sound(!brain.shelf.sound) }, Modifier.fillMaxWidth())
            QuietButton("Privacy", { phone.privacy() }, Modifier.fillMaxWidth()); QuietButton("More free apps by NavGurukul", { phone.moreApps() }, Modifier.fillMaxWidth())
            if (!erase) QuietButton("Forget everything about me", { erase = true }, Modifier.fillMaxWidth())
            else Sheet(color = Ella.missWash) { Say("This erases your Rule Book and all I know about you. It can't be brought back.", style = sans(16.sp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { QuietButton("Keep it", { erase = false }); QuietButton("Erase", { brain.erase() }) } }
        } }
}
@Composable private fun Head(text: String) = T(text, sans(17.sp, weight = FontWeight.Bold), Modifier.fillMaxWidth())

/** One thing the app has noticed, with a picture of it and a way to say it is not so. */
@Composable
private fun Observation(n: Note, taken: Boolean, notMe: () -> Unit) = Row(Modifier.fillMaxWidth().background(Ella.white, RoundedCornerShape(24.dp)).padding(14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
    Canvas(Modifier.size(76.dp).clip(RoundedCornerShape(18.dp)).background(Ella.lilac).alpha(if (taken) 0.35f else 1f)) { about(n.about) }
    Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) { if (taken) Say("Good to know. I'll look again with fresh eyes.", style = sans(16.sp, weight = FontWeight.SemiBold)) else { Say(n.words, style = sans(16.sp, weight = FontWeight.SemiBold)); QuietButton("That's not me", notMe) } } }

/** A small drawing of what a note is about, 100 steps each way. */
private fun DrawScope.about(about: String) { val plot = Plot(Rect(Offset.Zero, size), Span(P(0, 0), P(100, 100))); val tri = listOf(P(22, 28), P(78, 28), P(40, 74)); val m = P(48, 46)
    fun draw(ps: List<P>, c: Color = Ella.purpleDark) = shape(plot, ps, c, Color(0xFFCBA6F2), Nib.mark)
    fun turned(ps: List<P>, deg: Double) = ps.map { spin(it, m, deg) }
    when (about.substringBefore('.')) {
        "look" -> when (about.substringAfter('.')) { "tilt" -> draw(turned(tri, 24.0)); "thin" -> draw(listOf(P(10, 40), P(92, 46), P(20, 56))); "upsideDown" -> draw(turned(tri, 180.0).map { it + P(2, 8) }); "noBase" -> draw(listOf(P(50, 14), P(80, 50), P(50, 86), P(20, 50))); "small" -> draw(tri.map { P(50, 50) + (it - m) * 0.36 }); "unmarked" -> draw(tri)
            else -> { for (i in 0..3) side(plot, P(8, 20 + i * 20), P(94, 34 + i * 14), Ella.blue.copy(alpha = 0.6f), Nib.thin); draw(tri) } }
        "turn" -> { val l = listOf(P(12, 30), P(40, 30), P(40, 42), P(24, 42), P(24, 72), P(12, 72)); draw(l); draw(l.map { spin(it, P(26, 51), -115.0) + P(44, 0) }, Ella.pink) }
        "eye" -> when (about.substringAfter('.')) { "ANGLE" -> { val v = P(20, 26); val a = P(86, 26); val b = v + P.polar(64.0, 48.0); corner(plot, a, v, b); side(plot, v, a, Ella.purpleDark); side(plot, v, b, Ella.purpleDark); side(plot, v, v + P.polar(60.0, 34.0), Ella.pink, Nib.thin, dash = true) }
            "LENGTH" -> { side(plot, P(12, 62), P(88, 62), Ella.purpleDark, 5.dp); side(plot, P(12, 40), P(66, 40), Ella.pink, 5.dp); dot(plot, P(12, 62), Ella.purpleDark); dot(plot, P(12, 40), Ella.pink) } else -> { draw(listOf(P(12, 22), P(56, 22), P(56, 66), P(12, 66))); shape(plot, listOf(P(48, 40), P(88, 40), P(88, 80), P(48, 80)), Ella.pink, Color(0x55FF8FB8), Nib.mark) } }
        "way" -> { val h = tri.map { it + P(-4, 6) }; draw(h); dot(plot, h[2], Ella.pink, grip = true) }
        else -> { ring(plot, Circle(P(50, 50), 32.0), Ella.purpleDark, fill = Ella.white); side(plot, P(50, 50), P(50, 72), Ella.purpleDark); side(plot, P(50, 50), P(66, 42), Ella.pink); dot(plot, P(50, 50), Ella.purpleDark) }
    } }

// ---- The log ----

/** The log in plain words first; the file only after that, and only if they say so. */
@Composable
internal fun LogPage(brain: Brain, phone: Phone) {
    BackHandler { brain.go(Place.Noticed) }; val (words, raw) = remember { brain.logInWords() }
    Column(Modifier.fillMaxSize()) { Leave("Back") { brain.go(Place.Noticed) }
        Column(Modifier.weight(1f).fillMaxWidth().fades().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(14.dp)) {
            Title("What the app learned", if (words.isEmpty()) "" else "Some of what is in the log, in mixed order:")
            if (words.isEmpty()) EllaSays("Nothing yet. Come back when we have done a few things together.")
            else { Column(Modifier.fillMaxWidth().background(Ella.white, RoundedCornerShape(24.dp)).padding(16.dp), Arrangement.spacedBy(12.dp)) { words.forEach { w -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Canvas(Modifier.padding(top = 7.dp).size(7.dp)) { drawCircle(Ella.purple) }; Say(w, Modifier.weight(1f), sans(15.sp)) } } }
                Sheet(color = Ella.doneWash) { Head("What is not in it"); Say("Your name, anything you typed, any date, and any time of day. It does say roughly how many days lay between two answers.", Modifier.fillMaxWidth(), sans(15.sp)) }
                Head("A few lines, as they are in the file"); raw.forEach { T(it, sans(12.sp, Soft).copy(fontFamily = FontFamily.Monospace, lineHeight = 16.sp)) } }
            brain.word?.let { EllaSays(it) }; Spacer(Modifier.size(16.dp)) }
        if (words.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) { Say("Under 18? Ask a parent first.", style = sans(15.sp, Soft)); MainButton("Send the file", { phone.shareLog() }) } }
}
