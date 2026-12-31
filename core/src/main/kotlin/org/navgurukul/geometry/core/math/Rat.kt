package org.navgurukul.geometry.core.math

import kotlin.math.abs

/** An exact fraction, always in lowest terms with a positive denominator. Answers are never rounded by accident. */
class Rat private constructor(val n: Long, val d: Long) : Comparable<Rat> {
    operator fun plus(o: Rat) = of(Math.addExact(Math.multiplyExact(n, o.d), Math.multiplyExact(o.n, d)), Math.multiplyExact(d, o.d))
    operator fun minus(o: Rat) = this + (-o)
    operator fun times(o: Rat) = of(Math.multiplyExact(n, o.n), Math.multiplyExact(d, o.d))
    operator fun div(o: Rat): Rat { require(!o.isZero) { "divide by zero" }; return of(Math.multiplyExact(n, o.d), Math.multiplyExact(d, o.n)) }
    operator fun unaryMinus() = Rat(-n, d)
    override fun compareTo(other: Rat) = Math.multiplyExact(n, other.d).compareTo(Math.multiplyExact(other.n, d))
    override fun equals(other: Any?) = other is Rat && n == other.n && d == other.d
    override fun hashCode() = 31 * n.hashCode() + d.hashCode()

    val isZero get() = n == 0L
    val isOne get() = n == 1L && d == 1L
    val isInt get() = d == 1L
    val sign get() = n.compareTo(0L)
    fun abs() = if (n < 0) -this else this
    fun toDouble() = n.toDouble() / d
    fun pow(e: Int): Rat {
        require(e >= 0 || !isZero) { "zero to a negative power" }
        var r = ONE
        repeat(abs(e)) { r = r * this }
        return if (e < 0) ONE / r else r
    }

    /** With a true minus sign, as the app shows it. */
    override fun toString() = (if (n < 0) "−" else "") + abs(n) + (if (d != 1L) "/$d" else "")

    companion object {
        fun of(n: Long, d: Long = 1): Rat {
            require(d != 0L) { "divide by zero" }
            val g = gcd(abs(n), abs(d)).coerceAtLeast(1)
            val s = if (d < 0) -1 else 1
            return Rat(s * n / g, s * d / g)
        }
        fun of(n: Int, d: Int = 1) = of(n.toLong(), d.toLong())
        val ZERO = of(0)
        val ONE = of(1)

        /** Reads "3", "-3/4", "−2.5" or " 1 / 2 "; null if it is none of these. */
        fun parse(text: String): Rat? {
            val s = text.replace("−", "-").replace(" ", "")
            Regex("([+-]?\\d{1,12})(?:/(-?\\d{1,12}))?").matchEntire(s)?.let { m ->
                val den = m.groupValues[2].ifEmpty { "1" }.toLong()
                return if (den == 0L) null else of(m.groupValues[1].toLong(), den)
            }
            Regex("([+-]?)(\\d{0,9})\\.(\\d{1,6})").matchEntire(s)?.let { m ->
                val (sg, whole, frac) = m.destructured
                val den = Math.pow(10.0, frac.length.toDouble()).toLong()
                val v = (whole.ifEmpty { "0" }.toLong()) * den + frac.toLong()
                return of(if (sg == "-") -v else v, den)
            }
            return null
        }
    }
}

fun gcd(a: Long, b: Long): Long { var x = abs(a); var y = abs(b); while (y != 0L) { val t = x % y; x = y; y = t }; return x }
fun gcd(a: Int, b: Int) = gcd(a.toLong(), b.toLong()).toInt()
fun lcm(a: Int, b: Int) = if (a == 0 || b == 0) 0 else abs(a / gcd(a, b) * b)
val Int.r get() = Rat.of(this)
