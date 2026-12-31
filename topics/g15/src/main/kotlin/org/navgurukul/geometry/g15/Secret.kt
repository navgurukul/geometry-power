package org.navgurukul.geometry.g15

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.kit.Awake
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.axes
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.grid
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes

// "One question is enough": Ella keeps a mirror secret. The learner sends an address, she sends back its twin. No picture, until the mirror is named.

private class Term(val say: String, val of: (P) -> Double)
/** Pieces to build the rule from. The first two are the true ones. */
private fun terms(way: Address.Way, k: Int): List<Term> { val a = Term("a") { it.x }; val b = Term("b") { it.y }; val na = Term("−a") { -it.x }; val nb = Term("−b") { -it.y }; val two = num(2.0 * k); val one = num(k.toDouble())
    return when (way) { Address.Way.RISING -> listOf(b, a, na, nb); Address.Way.FALLING -> listOf(nb, na, a, b)
        Address.Way.UP -> listOf(Term("$two − a") { 2.0 * k - it.x }, b, a, na, Term("$one − a") { k - it.x }, Term("$two − b") { 2.0 * k - it.y })
        Address.Way.ACROSS -> listOf(a, Term("$two − b") { 2.0 * k - it.y }, b, nb, Term("$one − b") { k - it.y }, Term("$two − a") { 2.0 * k - it.x }) } }
private enum class Mail { ASK, NAME, FIX, FOUND, RULE, KEPT }
private class Round(val way: Address.Way, val k: Int, val letters: Int) { val g = way.glass(k) }

@Composable internal fun SecretMirror(stage: Stage) { val t = Hue.post; val rng = stage.rng; val deep = stage.depth.coerceIn(2, 3); val sounds = LocalSounds.current; val awake = rememberAwake()
    val rounds = remember { fun some(vararg k: Int): Int { return k.random(rng) }; stage.asked(); val flat = if (rng.nextBoolean()) Address.Way.UP else Address.Way.ACROSS; val slant = if (rng.nextBoolean()) Address.Way.RISING else Address.Way.FALLING
        if (deep == 2) listOf(Round(flat, some(-2, -1, 1, 2, 3), 4), Round(Address.Way.RISING, some(-2, -1, 1, 2), 1)) else listOf(Round(slant, some(-3, -2, 2, 3), 1), Round(flat, some(-3, -2, 2, 3), 1)) }
    var at by remember { mutableIntStateOf(0) }; val round = rounds[at]; var mail by remember { mutableStateOf(Mail.ASK) }; val sent = remember { mutableStateListOf<P>() }; var x by remember { mutableIntStateOf(0) }; var y by remember { mutableIntStateOf(0) }; var way by remember { mutableStateOf<Address.Way?>(null) }; var k by remember { mutableIntStateOf(0) }; var peek by remember { mutableStateOf(false) }; var tried by remember { mutableStateOf<String?>(null) }; var extra by remember { mutableIntStateOf(0) }
    val back = rememberEase(1.0, stage.still); val moved = sent.filter { it far round.g.twin(it) > 0.1 }; val left = round.letters + extra - sent.size
    val ruleWay = remember { if (deep == 2) Address.Way.RISING to 0 else rounds[1].way to rounds[1].k }; val bits = remember { terms(ruleWay.first, ruleWay.second) }; val shuffled = remember { bits.shuffled(rng) }; val built = remember { mutableStateListOf<Term>() }; var fails by remember { mutableStateOf<P?>(null) }; var first by remember { mutableStateOf(true) }
    fun send() { val p = P(x, y); if (p in sent) return; sent += p; awake.stir(); if (round.g.twin(p) far p < 0.1) extra++; back.set(0.0); back.go(1.0, 900) { sounds.pop() } }
    fun answer() { val w = way ?: return; val g = w.glass(k); val right = g.same(round.g); if (mail == Mail.NAME) { val q = Address(round.way, round.k, moved[0], true); stage.answered(q, g.name(), right, hints = if (peek) 1 else 0, stage = 3) }; if (right) { mail = Mail.FOUND; sounds.good() } else { mail = Mail.FIX; tried = g.name(); sounds.thud() } }
    fun check() { val g = ruleWay.first.glass(ruleWay.second); val all = listOf(P(3, 1), P(-2, 5), P(4, -3), P(-1, -4)); val bad = all.firstOrNull { P(built[0].of(it), built[1].of(it)) far g.twin(it) > 0.1 }; if (first) { first = false; val p = bad ?: all[0]; stage.answered(Address(ruleWay.first, ruleWay.second, p, false), place(P(built[0].of(p), built[1].of(p))), bad == null, guess = 0.08, stage = 3) }; fails = bad; if (bad == null) { mail = Mail.KEPT; sounds.good() } else sounds.thud() }
    val live = way?.glass(k); val p0 = moved.firstOrNull()
    val (task, under) = when (mail) {
        Mail.ASK -> (if (at == 0 && deep == 2) "Ella hides a 'mirror'. Send an address, and she returns its 'twin'." else if (at == 0) "Ella hides a 'mirror'. One address, one answer: can you name it?" else if (deep == 2) "A new mirror. This time you may send only 'one' address." else "Another mirror. Again you may send only 'one' address.") to (if (sent.isNotEmpty() && back.v == 1.0 && sent.last() far round.g.twin(sent.last()) < 0.1) "Unchanged: it is 'on' her mirror. Ask again." else if (sent.isEmpty()) "Turn the wheels." else "")
        Mail.NAME -> "Which mirror swaps them? Think of the place 'halfway'." to "Pick its kind, then its number."
        Mail.FIX -> "$tried would send ${place(p0!!)} to ${place(shown(tried!!, p0))}." to (if (live != null && live.same(round.g)) "There: halfway, and 'square' to the threads." else "Move it 'halfway', square to the thread.")
        Mail.FOUND -> "${round.g.name()} it is: through the place 'halfway', 'square' to the thread." to ""
        Mail.RULE -> ("${if (deep == 2) "Now the mirror is" else "Her mirror is"} ${ruleWay.first.glass(ruleWay.second).name()}. Build her rule for 'every' address.") to (fails?.let { "${place(it)} would go to ${place(P(built[0].of(it), built[1].of(it)))}, not ${place(ruleWay.first.glass(ruleWay.second).twin(it))}." } ?: "'a' is the first number, 'b' the second.")
        Mail.KEPT -> "Now nobody needs to draw it: the rule 'is' the mirror." to "" }
    Place(t, task, under, low = 186, pad = { when (mail) {
        Mail.ASK -> { Line(12) { Wheel(t, "First number", x, -6..6, left > 0) { x = it }; Wheel(t, "Second number", y, -6..6, left > 0) { y = it }; Go(t, "Send", left > 0 && P(x, y) !in sent && back.v == 1.0) { send() } }; Go(t, "I know her mirror", moved.isNotEmpty() && back.v == 1.0) { mail = Mail.NAME; stage.asked() } }
        Mail.NAME, Mail.FIX -> { Line(6) { for ((w, s) in listOf(Address.Way.UP to "x = …", Address.Way.ACROSS to "y = …", Address.Way.RISING to "y = x …", Address.Way.FALLING to "y = −x …")) Card(t, s, picked = way == w, size = 16) { way = w } }
            Line(12) { Wheel(t, "Mirror number", k, -6..6, way != null) { k = it }; Plate(t, live?.name() ?: "?"); Go(t, if (mail == Mail.NAME) "This one" else "There", live != null) { answer() } } }
        Mail.FOUND -> Go(t, "Next") { if (at == 0) { at = 1; mail = Mail.ASK; sent.clear(); extra = 0; way = null; k = 0; x = 0; y = 0; peek = false; back.set(1.0) } else mail = Mail.RULE; stage.asked() }
        Mail.RULE -> { Line { for (b in shuffled) Card(t, b.say, picked = b in built, size = 19) { if (fails != null) { built.clear(); fails = null }; if (b in built) built.remove(b) else if (built.size < 2) built += b } }; Go(t, "Try the rule", built.size == 2 && fails == null) { check() } }
        Mail.KEPT -> Go(t, "Keep it") { stage.done(Keepsake("One pair gives a mirror away: 'halfway', and 'square' to the thread.", "${ruleWay.first.glass(ruleWay.second).name()}: (a, b) → (${bits[0].say}, ${bits[1].say})", "${place(p0 ?: sent.last())} came back as ${place(round.g.twin(p0 ?: sent.last()))}, so the mirror was ${round.g.name()}.")) } } }) { s ->
        if (mail == Mail.ASK || mail == Mail.NAME && !peek) Counter(t, sent.toList(), round.g, back.f, left, mail == Mail.NAME, awake) { peek = true }
        else if (mail == Mail.RULE || mail == Mail.KEPT) Box(Modifier.fillMaxSize().testTag("scene").semantics { shows(Seen(mail.name, { Offset.Zero }, bits)) }, Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) { Slip(t, "(a, b)"); Ella(Modifier.size(120.dp, 64.dp), if (mail == Mail.KEPT) EllaMood.CHEER else if (fails != null) EllaMood.CURIOUS else EllaMood.THINKING); Slip(t, "(${built.getOrNull(0)?.say ?: "  ?  "}, ${built.getOrNull(1)?.say ?: "  ?  "})", hot = mail == Mail.KEPT) } }
        else SecretMap(t, s, moved, round.g, if (mail == Mail.FOUND) round.g else live, mail == Mail.FOUND, if (mail == Mail.NAME) "PEEK" else mail.name, awake) } }
/** Where the mirror of this name sends [p]. */
private fun shown(name: String, p: P): P { for (w in Address.Way.entries) for (k in -6..6) if (w.glass(k).name() == name) return w.glass(k).twin(p); return p }

/** An envelope with an address on it. */
@Composable private fun Slip(t: Tone, text: String, hot: Boolean = false, twin: Boolean = false, small: Boolean = false, alpha: Float = 1f) = Box(Modifier.alpha(alpha).background(if (hot) Color(0xFFFFE9B0) else if (twin) Color(0xFFDDF1F6) else Color(0xFFFFFCF4), RoundedCornerShape(6.dp)).border(1.dp, Color(0x40553A08), RoundedCornerShape(6.dp)).padding(horizontal = if (small) 14.dp else 26.dp, vertical = if (small) 5.dp else 12.dp), Alignment.Center) { Geo(text, style = display(if (small) 20.sp else 27.sp, if (twin) t.twin else t.ink)) }

/** The post office: letters out on the left, answers back on the right, and Ella between. */
@Composable private fun Counter(t: Tone, sent: List<P>, g: Glass, back: Float, left: Int, naming: Boolean, awake: Awake, onPeek: () -> Unit) = Column(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { shows(Seen(if (naming) "NAME" else "ASK", { Offset.Zero }, g, sent)) }.padding(horizontal = 16.dp), Arrangement.spacedBy(10.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
    Box(Modifier.fillMaxWidth().height(96.dp).semantics { contentDescription = "Ella behind the counter, with her mirror under a cloth" }, Alignment.BottomCenter) { Canvas(Modifier.fillMaxSize()) { val d = density; val c = size.width / 2 + 92 * d; drawPath(Path().apply { moveTo(c - 40 * d, size.height); quadraticTo(c - 36 * d, 18 * d, c - 4 * d, 14 * d); quadraticTo(c + 34 * d, 20 * d, c + 42 * d, size.height); close() }, Color(0xFFB5432A)); for (i in 0..3) { val x = c - 26 * d + i * 18 * d; drawLine(Color(0x33000000), Offset(x, 40 * d), Offset(x - 4 * d, size.height), 2 * d) }; drawRect(Color(0xFF9A6B3A), Offset(0f, size.height - 7 * d), Size(size.width, 7 * d)) }
        Ella(Modifier.padding(bottom = 7.dp, end = 40.dp).size(116.dp, 62.dp), if (back < 1f) EllaMood.THINKING else if (sent.isEmpty()) EllaMood.CURIOUS else EllaMood.HAPPY) }
    if (sent.isEmpty()) Slip(t, "(  ,  ) → (  ,  )", small = true)
    for ((i, p) in sent.withIndex()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { val here = i == sent.lastIndex && back < 1f; Slip(t, place(p), small = true); Geo("→", style = display(20.sp, t.soft)); Slip(t, if (here && back < 0.6f) "  …  " else place(g.twin(p)), twin = true, small = true, alpha = if (here) 0.35f + 0.65f * back else 1f) }
    if (naming) Card(t, "Let me see the pair", size = 16, onTap = onPeek) else if (sent.isNotEmpty() && left > 0 && back == 1f && sent.last() far g.twin(sent.last()) > 0.1) Say("$left more if you like", style = sans(15.sp, t.soft)) }

/** The squared paper comes out: the pairs with their threads, and a mirror. */
@Composable private fun BoxScope.SecretMap(t: Tone, s: Size, sent: List<P>, g: Glass, mine: Glass?, found: Boolean, beat: String, awake: Awake) { val d = LocalDensity.current.density; val names = rememberNames(); val geo = rememberGeo(); val all = sent + sent.map { g.twin(it) }; val far = max(5.0, all.maxOf { max(abs(it.x), abs(it.y)) }) + 1; val plot = remember(s, far) { Plot.fit(Span(P(-far, -far), P(far, far)), s, 4 * d) }
    Scene("Squared paper with the addresses and their twins", Seen(beat, plot::at, g, sent), Modifier.wakes(awake)) { plot.ink.clear(); drawRect(Color(0xFFFFFCF4)); grid(plot, 1.0, Color(0xFFB9975C)); axes(plot, geo, if (far > 8) 2.0 else 1.0, t.ink.copy(alpha = 0.5f), sans(11.sp, t.ink.copy(alpha = 0.7f)))
        if (mine != null) mirror(plot, mine, 1, dark = false); val tags = ArrayList<Tag>()
        for ((i, p) in sent.withIndex()) { val q = g.twin(p); val m = mid(p, q); side(plot, p, m, t.ink, 2.dp); side(plot, m, q, t.ink, 2.dp, dash = true); if (found) corner(plot, p, m, m + g.run, Hue.goodDeep, fill = false, size = 13.dp); ghostRing(plot.at(m), 7 * d, if (found) Hue.goodDeep else t.glow); dot(plot, p, Hue.warmDeep, 6.dp); dot(plot, q, Hue.twinDeep, 6.dp, open = true); if (i < 2) { tags += name(place(p), p, Hue.warmDeep, 16f, "p$i"); tags += name(place(q), q, Hue.twinDeep, 16f, "q$i") } 
            if (!found && mine != null && beat == "FIX") { val w = mine.twin(p); if (w far q > 0.1) { dot(plot, w, Hue.missDeep, 5.dp); side(plot, p, w, Hue.missDeep.copy(alpha = 0.6f), 1.5.dp, dash = true) } } }
        names(plot, names, tags, Color(0xFFFFFCF4)) } }
