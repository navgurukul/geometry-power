package org.navgurukul.geometry.core.geo

import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.core.math.gcd
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sqrt

/**
 * A number kept exactly: a sum of pieces, each a fraction × √n × πᵏ, such as 3 + 2√5 or 25π/4. There is one tidy form for each value
 * (no square left inside a root, no empty pieces), so equal values are always equal objects, however they were made or typed.
 * It is a [Number], so 3, 4.5 and √2 can be mixed: `Exact.root(2) * 3 + 1`. Throws ArithmeticException when a result has no tidy form.
 */
class Exact private constructor(private val parts: Map<Piece, Rat>) : Number(), Comparable<Exact> {
    /** √[root] × π^[pi], where [root] has no square inside. */
    private data class Piece(val root: Long, val pi: Int)

    val isZero get() = parts.isEmpty()
    val sign get() = if (isZero) 0 else if (toDouble() < 0) -1 else 1
    /** The plain fraction this is, or null when a root or π is left. */
    val rational: Rat? get() = if (isZero) Rat.ZERO else if (parts.size == 1) parts[ONE_PIECE] else null
    val hasPi get() = parts.keys.any { it.pi != 0 }

    operator fun plus(o: Number): Exact { val m = HashMap(parts); for ((q, v) in of(o).parts) m[q] = (m[q] ?: Rat.ZERO) + v; return tidy(m) }
    operator fun unaryMinus() = Exact(parts.mapValues { -it.value })
    operator fun minus(o: Number) = this + (-of(o))
    operator fun times(o: Number): Exact { val m = HashMap<Piece, Rat>()
        for ((a, u) in parts) for ((b, v) in of(o).parts) { val g = gcd(a.root, b.root); val q = Piece(Math.multiplyExact(a.root / g, b.root / g), a.pi + b.pi); m[q] = (m[q] ?: Rat.ZERO) + u * v * Rat.of(g) }
        return tidy(m) }
    /** By one piece (÷ 2√3), or by a sum of roots (÷ (1 + √5)). A sum with π in it has no tidy form below the line. */
    operator fun div(o: Number): Exact {
        var low = of(o); val k = low.parts.keys.firstOrNull()?.pi ?: throw ArithmeticException("divide by zero")
        if (low.parts.keys.any { it.pi != k }) throw ArithmeticException("no tidy form")
        var top = shift(-k); low = low.shift(-k)
        // Clear one prime at a time from the roots below: (a + b√p)(a − b√p) has no √p.
        if (low.parts.size == 1) { val up = Exact(mapOf(Piece(low.parts.keys.first().root, 0) to Rat.ONE)); top *= up; low *= up }
        while (true) { val p = prime(low.parts.keys.firstOrNull { it.root > 1 }?.root ?: break)
            val twin = Exact(low.parts.mapValues { (q, v) -> if (q.root % p == 0L) -v else v }); top *= twin; low *= twin }
        val r = low.parts.values.single(); return Exact(top.parts.mapValues { it.value / r }) }
    fun pow(e: Int): Exact { var r = ONE; repeat(abs(e)) { r *= this }; return if (e < 0) ONE / r else r }
    /** Its square root where that has a tidy form: √(9π²) = 3π, √(3 + 2√2) = 1 + √2. Null otherwise. */
    fun root(): Exact? {
        if (isZero) return ZERO
        val k = parts.keys.first().pi; if (toDouble() < 0 || k % 2 != 0 || parts.size > 2 || parts.keys.any { it.pi != k }) return null
        val a = parts[Piece(1, k)] ?: return null; if (parts.size == 1) return root(a).shift(k / 2)
        val (q, b) = parts.entries.first { it.key.root != 1L }; val t = root((a * a - b * b * Rat.of(q.root)).also { if (it.sign < 0) return null }).rational ?: return null
        val x = root((a + t) / Rat.of(2)); val y = root((a - t) / Rat.of(2)); return (if (b.sign > 0) x + y else x - y).shift(k / 2) }
    private fun shift(k: Int) = if (k == 0) this else Exact(parts.mapKeys { Piece(it.key.root, it.key.pi + k) })

    override fun toDouble() = toDouble(Math.PI)
    /** Worked out with another value for π, as people do with 3.14 or 22/7. */
    fun toDouble(pi: Double) = parts.entries.sumOf { (q, v) -> v.toDouble() * sqrt(q.root.toDouble()) * pi.pow(q.pi) }
    override fun toFloat() = toDouble().toFloat()
    override fun toLong() = toDouble().toLong()
    override fun toInt() = toDouble().toInt()
    override fun toShort() = toInt().toShort()
    override fun toByte() = toInt().toByte()
    override fun equals(other: Any?) = other is Exact && parts == other.parts
    override fun hashCode() = parts.hashCode()
    override fun compareTo(other: Exact) = if (this == other) 0 else toDouble().compareTo(other.toDouble())
    fun same(o: Number) = this == of(o)
    /** Rounded for reading aloud beside "about": 28.27, 7.1, 12. */
    fun about(places: Int = 2): String { val m = 10.0.pow(places); val v = (abs(toDouble()) * m).roundToLong(); val f = (v % m.toLong()).toString().padStart(places, '0').trimEnd('0')
        return (if (toDouble() < 0 && v > 0) "−" else "") + v / m.toLong() + if (f.isEmpty()) "" else ".$f" }

    /** "5√2", "3√3/2", "25 − 25π/4", "(√6 − √2)/4", "10/π", "2π√3". Whatever this shows, [parse] reads back. */
    fun show(): String {
        if (isZero) return "0"
        val (up, down) = parts.entries.sortedWith(compareBy({ it.key.pi }, { it.key.root })).partition { it.value.sign > 0 }; val all = up + down
        val d = all[0].value.d; val joint = all.size > 1 && d > 1 && all.all { it.value.d == d && it.key.pi >= 0 }
        fun one(q: Piece, v: Rat): String { val n = abs(v.n); val low = (if (v.d > 1 && !joint) "${v.d}" else "") + pis(-q.pi)
            val top = pis(q.pi) + if (q.root > 1) "√${q.root}" else ""
            return (if (n != 1L || top.isEmpty()) "$n" else "") + top + if (low.isEmpty()) "" else if (v.d > 1 && !joint && q.pi < 0) "/($low)" else "/$low" }
        val text = all.mapIndexed { i, (q, v) -> (if (v.sign < 0) (if (i == 0) "−" else " − ") else if (i == 0) "" else " + ") + one(q, v) }.joinToString("")
        return if (joint) "($text)/$d" else text }
    override fun toString() = show()

    /** How a typed answer stands beside this true value. */
    enum class Typed { SAME, ROUNDED, OFF, UNREAD }
    /**
     * SAME when any sensible reading of [text] is exactly this value. ROUNDED when it is this value written as a rounded (or cut off) decimal with
     * at least [figures] figures, also when π was taken as 3.14 or 22/7. A value that is easy to write in full, like 4.5, is never "rounded".
     */
    fun judge(text: String, figures: Int = 2): Typed {
        val got = readings(text); if (got.isEmpty()) return Typed.UNREAD; if (this in got) return Typed.SAME
        if (rational.let { it != null && 100 % it.d == 0L }) return Typed.OFF
        val plain = clean(text)?.takeIf { PLAIN.matches(it) }?.trimStart('-')?.let { if ('.' in it) it.trimEnd('0') else it }
        val step = if (plain == null || plain.filter { it != '.' }.trimStart('0').length < figures) 0.0 else 10.0.pow(-plain.substringAfter('.', "").length)
        for (pi in if (hasPi) listOf(Math.PI, 3.14, 22.0 / 7, 3.142, 3.1416) else listOf(Math.PI)) { val t = toDouble(pi); for (g in got) { val x = g.toDouble(); val off = abs(x - t)
            // Rounded to the nearest, or cut off. 26 is neither for 25.06.
            if (off <= 1e-9 * abs(t) || step > 0 && (off <= step / 2 + 1e-9 || off < step && abs(x) < abs(t) && x * t > 0)) return Typed.ROUNDED } }
        return Typed.OFF }

    companion object {
        private val ONE_PIECE = Piece(1, 0)
        val ZERO = Exact(emptyMap())
        val ONE = of(Rat.ONE)
        val PI = Exact(mapOf(Piece(1, 1) to Rat.ONE))
        private fun tidy(m: Map<Piece, Rat>) = Exact(m.filterValues { !it.isZero })
        fun of(r: Rat) = if (r.isZero) ZERO else Exact(mapOf(ONE_PIECE to r))
        /** Whole numbers stay as they are; a decimal becomes the simple fraction it is, or is kept to six places. */
        fun of(n: Number): Exact = when (n) { is Exact -> n; is Double, is Float -> of(rat(n.toDouble()) ?: Rat.of((n.toDouble() * 1e6).roundToLong(), 1_000_000)); else -> of(Rat.of(n.toLong())) }
        /** The simple fraction (bottom at most [most]) that [x] is, give or take rounding in the last places; null when there is none. */
        fun rat(x: Double, most: Long = 1000): Rat? { if (!x.isFinite() || abs(x) > 1e12) return null
            var r = x; var p0 = 0L; var q0 = 1L; var p = 1L; var q = 0L // next step of the continued fraction
            repeat(24) { val a = floor(r).toLong(); val p2 = a * p + p0; val q2 = a * q + q0; p0 = p; q0 = q; p = p2; q = q2
                if (q > most) return null
                if (abs(x - p.toDouble() / q) <= 1e-11 * maxOf(1.0, abs(x))) return Rat.of(p, q); r = 1 / (r - a) }
            return null }
        /** √r: `root(50.r)` is 5√2. */
        fun root(r: Rat): Exact { if (r.sign < 0) throw ArithmeticException("root of a negative"); if (r.isZero) return ZERO
            // Take primes out one by one; once p³ > n, what is left is a prime, two different primes, or a square.
            var n = Math.multiplyExact(r.n, r.d); var out = 1L; var inside = 1L; var p = 2L
            while (p * p * p <= n) { while (n % (p * p) == 0L) { n /= p * p; out *= p }; if (n % p == 0L) { n /= p; inside *= p }; p++ }
            val s = sqrt(n.toDouble()).roundToLong(); if (s * s == n) out *= s else inside *= n
            return Exact(mapOf(Piece(inside, 0) to Rat.of(out, r.d))) }
        fun root(n: Number): Exact = of(n).root() ?: throw ArithmeticException("no tidy root")

        private val SINES = listOf(ZERO, (root(6) - root(2)) / 4, ONE / 2, root(2) / 2, root(3) / 2, (root(6) + root(2)) / 4, ONE)
        /** sin, cos and tan for any multiple of 15°, else null. tan 90° is null too. */
        fun sin(deg: Int): Exact? { val d = Math.floorMod(deg, 360); return if (d % 15 != 0) null else if (d > 180) -SINES[minOf(d - 180, 360 - d) / 15] else SINES[minOf(d, 180 - d) / 15] }
        fun cos(deg: Int) = sin(deg + 90)
        fun tan(deg: Int): Exact? { val c = cos(deg) ?: return null; return if (c.isZero) null else sin(deg)!! / c }

        /**
         * Reads what people type: 5√2, √50, 25/2, 4.5, 9pi, 3 + 2√5, 2 1/2, 3½, (1+√5)/2, sqrt(8), 5 root 2, 10/√2, π², 10 tan 60°, 1,250, AB = 5√2 cm, 40°.
         * Null when it is not a number. A unit is dropped: when the unit matters, look at it with [unit].
         */
        fun parse(text: String): Exact? = readings(text).firstOrNull()
        /** Every sensible reading, the usual one first: 1/2√3 is (1/2)√3 to some people and 1/(2√3) to others. */
        fun readings(text: String): List<Exact> { val s = clean(text) ?: return emptyList()
            return listOf(false, true).mapNotNull { tight -> try { Reader(s, tight).whole() } catch (_: ArithmeticException) { null } catch (_: IllegalArgumentException) { null } }.distinct() }
        /** The unit typed after a number, always in its short form however it was typed: "cm", "cm²" (also for "sq cm" and "square centimetres"), "m³", "°", "units", "units²"; or null. */
        fun unit(text: String): String? { val u = UNIT.find(plainer(text))?.takeIf { it.range.first > 0 }?.value?.replace(Regex("[\\s()^.]"), "") ?: return null
            val up = if (Regex("2|sq(?!uare)|(?<!^)squared?$|^square(?!s?$)").containsMatchIn(u)) "²" else if (Regex("3|^cu(?!be)|cubic|cubed").containsMatchIn(u)) "³" else ""
            val bare = u.replace(Regex("[23]|squared|cubed|cubic|square(?!s?$)|(?<!^)square$|sq(?!uare)|^cu(?!be)"), "")
            return (SHORT.firstOrNull { it.first.matches(bare) }?.second ?: bare) + up }
        private val SHORT = listOf("°|deg|degrees?" to "°", "mms?|mill.*" to "mm", "cms?|cent.*" to "cm", "kms?|kilo.*" to "km", "m|met.*" to "m", "in|inch.*" to "in", "ft|foot|feet" to "ft", "units?" to "units", "squares?" to "squares", "cubes?" to "cubes", "steps?" to "steps", "l|lit.*" to "l").map { Regex(it.first) to it.second }

        private const val UP = "⁰¹²³⁴⁵⁶⁷⁸⁹⁻"
        private const val HALVES = "½⅓⅔¼¾⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞"
        private val PARTS = listOf(1 to 2, 1 to 3, 2 to 3, 1 to 4, 3 to 4, 1 to 5, 2 to 5, 3 to 5, 4 to 5, 1 to 6, 5 to 6, 1 to 8, 3 to 8, 5 to 8, 7 to 8)
        private val UNIT = Regex("(?<![a-z])\\s*(?:(?:sq\\.?|square|cu\\.?|cubic)\\s*)?(?:°|degrees?|deg|mm|cms?|km|kms|m|centimet(?:re|er)s?|millimet(?:re|er)s?|kilomet(?:re|er)s?|met(?:re|er)s?|inch(?:es)?|in|feet|foot|ft|units?|squares?|cubes?|steps?|lit(?:re|er)s?|ml|l|times)\\.?\\s*(?:squared?|cubed?|sq\\.?|\\^\\([23]\\)|\\^[23]|[23])?$")

        /** Lower case, one sign for each idea, no units, no "x =" in front. */
        private fun plainer(text: String): String { val s = StringBuilder()
            for (c in text.trim()) s.append(when (c) { '−', '–', '—', '‐', '‑', '‒', '﹣', '－' -> '-'; '×', '·', '⋅', '∙', '•', '✕', '∗' -> '*'; '÷', '∕', '⁄', ':' -> '/'; '＋' -> '+'; 'Π', 'ϖ', '∏', 'ℼ' -> 'π'; 'º', '˚' -> '°'; '≃', '≅', '~', '∼' -> '≈'
                '\u00a0', '\u2009', '\u202f' -> ' '; '[', '{' -> '('; ']', '}' -> ')'; else -> if (c.isDigit()) '0' + c.digitToInt() else c.lowercaseChar() })
            var t = RAISED.replace(s.toString().replace("\uD835\uDF0B", "π").replace("**", "^")) { m -> "^(" + m.value.map { if (it == '⁻') "-" else "${UP.indexOf(it)}" }.joinToString("") + ")" }
            for ((from, to) in WORDS) t = t.replace(from, to); return t.trim() }
        private val RAISED = Regex("[$UP]+")
        private val WORDS = listOf(Regex("(?:the )?(?:square root(?: of)?|sq\\.? ?rt|sqrt|root(?: of)?)") to "√", Regex("pie?") to "π", Regex("(?<=[\\dπ)])\\s*squared") to "^(2)", Regex("(?<=[\\dπ)])\\s*cubed") to "^(3)")
        private fun clean(text: String): String? {
            // "AB = 5√2 ≈ 7.07": leave out the name in front, keep the first value given.
            val sides = plainer(text).split('=', '≈').map { it.trim() }.filter { it.isNotEmpty() }; if (sides.isEmpty() || text.count { it == ':' } > 1) return null
            var s = if (sides.size > 1 && NAME.matches(sides[0])) sides[1] else sides[0]
            for (r in ABOUT) s = s.replace(r, ""); s = s.trimEnd('.', ',', ';', '!').replace(UNIT, "").removePrefix("*").trim()
            return THOUSANDS.replace(s) { it.value.replace(",", "") }.replace(TIMES, "*").ifEmpty { null } }
        private val ABOUT = listOf(Regex("^(?:about|approx(?:imately|\\.)?|nearly|roughly|around)\\s+"), Regex("\\s*\\(?approx(?:imately|\\.)?\\)?$"), Regex("(?<=\\d)(?:\\.\\.+|…)$"))
        private val THOUSANDS = Regex("(?<![\\d.,])\\d{1,3}(?:,\\d{2,3})*,\\d{3}(?![\\d,])")
        private val TIMES = Regex("(?<=[\\dπ).])\\s*(?:x|times)\\s*(?=[-\\dπ(√.])")
        private val PLAIN = Regex("-?\\d*\\.?\\d*")
        private val NUMBER = Regex("(\\d*)(?:\\.(\\d*))?")
        private val PART = Regex("\\s+(\\d{1,6})\\s*/\\s*(\\d{1,6})(?![\\d.])")
        private val NAME = Regex("(?=.*[a-z∠△])[a-z∠△'′₀-₉ ]{1,24}(?:\\([a-z]+\\))?")

        /** The smallest prime inside [n]. */
        private fun prime(n: Long): Long { var p = 2L; while (p * p <= n) { if (n % p == 0L) return p; if (++p > 1_000_000) throw ArithmeticException("too big") }; return n }
        private fun pis(k: Int) = if (k < 1) "" else "π" + if (k == 1) "" else k.toString().map { UP[it - '0'] }.joinToString("")
    }

    /** Reads tidied text. [tight]: what follows a slash without a sign belongs below the line, so 1/2π is 1/(2π). */
    private class Reader(private val s: String, private val tight: Boolean) {
        private var i = 0
        fun whole(): Exact { val v = sum(); skip(); require(i >= s.length); return v }
        private fun skip() { while (i < s.length && s[i] == ' ') i++ }
        private fun peek(): Char { skip(); return if (i < s.length) s[i] else '\u0000' }
        private fun eat(c: Char) = (peek() == c).also { if (it) i++ }
        private fun sum(): Exact { var v = term(); while (true) v = if (eat('+')) v + term() else if (eat('-')) v - term() else return v }
        private fun term(): Exact { var v = signed(); while (true) v = when { eat('*') -> v * signed(); eat('/') -> v / signed().let { var low = it; while (tight && joins()) low *= power(); low }; joins() -> v * power(); else -> return v } }
        /** Something multiplied without a sign: 2√3, 3(1 + √2), 5π. Two numbers side by side are not that. */
        private fun joins() = peek().let { it in "√∛π(sct" || (it.isDigit() && s.take(i).trimEnd().last().let { b -> b == ')' || b == 'π' }) }
        private fun signed(): Exact = if (eat('-')) -signed() else if (eat('+')) signed() else power()
        private fun power(): Exact { var v = atom(true)
            while (true) v = if (eat('^')) raise(v, (if (eat('-')) -atom(false) else atom(false)).rational ?: throw ArithmeticException()) else if (eat('%')) v / 100 else return v }
        private fun raise(v: Exact, e: Rat): Exact { require(abs(e.n) <= 40); return when (e.d) { 1L -> v.pow(e.n.toInt()); 2L -> root(v.pow(e.n.toInt())); 3L -> cube(v.pow(e.n.toInt())); else -> throw ArithmeticException() } }
        private fun cube(v: Exact): Exact { val r = v.rational ?: throw ArithmeticException()
            fun c(n: Long) = Math.cbrt(n.toDouble()).roundToLong().also { if (it * it * it != n) throw ArithmeticException() }
            return of(Rat.of(c(r.n), c(r.d))) }
        private fun atom(mixed: Boolean): Exact { val c = peek(); return when {
            c == '(' -> { i++; val v = sum(); eat('°'); require(eat(')') || i >= s.length); v }
            c == '√' -> { i++; root(atom(false)) }
            c == '∛' -> { i++; cube(atom(false)) }
            c == 'π' -> { i++; PI }
            c in HALVES -> { i++; part(c) }
            c in "sct" -> { val f = s.substring(i, minOf(i + 3, s.length)); i += 3; val v = atom(false).rational; eat('°'); require(v != null && v.isInt && abs(v.n) < 100_000)
                when (f) { "sin" -> sin(v.n.toInt()); "cos" -> cos(v.n.toInt()); "tan" -> tan(v.n.toInt()); else -> null } ?: throw ArithmeticException() }
            else -> number(mixed) } }
        private fun part(c: Char) = PARTS[HALVES.indexOf(c)].let { (n, d) -> of(Rat.of(n, d)) }
        private fun number(mixed: Boolean): Exact {
            val m = NUMBER.matchAt(s, minOf(i, s.length))!!; val (whole, bits) = m.destructured; require(whole.length + bits.length > 0 && whole.length <= 15); i = m.range.last + 1
            val f = bits.take(17 - whole.length); val v = of(Rat.of((whole + f).toLong(), 10.0.pow(f.length).toLong())); if (!mixed || '.' in m.value) return v
            // 2 1/2 and 3½ are one number
            PART.matchAt(s, i)?.let { x -> val n = x.groupValues[1].toLong(); val d = x.groupValues[2].toLong(); require(n < d); i = x.range.last + 1; return v + of(Rat.of(n, d)) }
            if (peek() in HALVES) return v + part(s[i++])
            return v }
    }
}

operator fun Int.times(e: Exact) = e * this
operator fun Int.plus(e: Exact) = e + this
operator fun Int.minus(e: Exact) = -e + this
operator fun Int.div(e: Exact) = Exact.of(this) / e
