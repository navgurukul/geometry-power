package org.navgurukul.geometry.core

/** A tiny JSON reader and writer: maps, lists, strings, numbers (Double), booleans and null. No library needed. */
object Json {
    fun write(v: Any?): String = StringBuilder().also { put(it, v) }.toString()

    private fun put(b: StringBuilder, v: Any?) {
        when (v) {
            null -> b.append("null")
            is String -> text(b, v)
            is Boolean -> b.append(v)
            is Double -> b.append(if (!v.isFinite()) "null" else if (v == Math.rint(v) && Math.abs(v) < 1e15) v.toLong().toString() else v.toString())
            is Number -> b.append(v)
            is Map<*, *> -> { b.append('{'); v.entries.forEachIndexed { i, (k, x) -> if (i > 0) b.append(','); text(b, k.toString()); b.append(':'); put(b, x) }; b.append('}') }
            is Iterable<*> -> { b.append('['); v.forEachIndexed { i, x -> if (i > 0) b.append(','); put(b, x) }; b.append(']') }
            is DoubleArray -> put(b, v.asList())
            else -> text(b, v.toString())
        }
    }
    private fun text(b: StringBuilder, s: String) {
        b.append('"')
        for (c in s) when {
            c == '"' || c == '\\' -> b.append('\\').append(c)
            c < ' ' -> b.append("\\u%04x".format(c.code))
            else -> b.append(c)
        }
        b.append('"')
    }

    /** Throws [IllegalArgumentException] on anything that isn't JSON. */
    fun read(s: String): Any? { val r = Reader(s); val v = r.value(); r.ws(); require(r.i == s.length) { "extra text at ${r.i}" }; return v }
    @Suppress("UNCHECKED_CAST") fun obj(s: String) = read(s) as? Map<String, Any?> ?: throw IllegalArgumentException("not an object")

    private class Reader(val s: String) {
        var i = 0
        fun ws() { while (i < s.length && s[i] <= ' ') i++ }
        fun need(c: Char) { ws(); require(i < s.length && s[i] == c) { "expected $c at $i" }; i++ }
        fun at(c: Char): Boolean { ws(); return i < s.length && s[i] == c }
        fun value(): Any? {
            ws(); require(i < s.length) { "ends early" }
            return when (s[i]) {
                '{' -> { i++; val m = LinkedHashMap<String, Any?>(); if (at('}')) { i++; return m }
                    while (true) { ws(); val k = str(); need(':'); m[k] = value(); if (at(',')) i++ else { need('}'); return m } }; @Suppress("UNREACHABLE_CODE") m }
                '[' -> { i++; val l = ArrayList<Any?>(); if (at(']')) { i++; return l }
                    while (true) { l += value(); if (at(',')) i++ else { need(']'); return l } }; @Suppress("UNREACHABLE_CODE") l }
                '"' -> str()
                't' -> word("true", true); 'f' -> word("false", false); 'n' -> word("null", null)
                else -> { val from = i; while (i < s.length && s[i] in "+-.eE0123456789") i++
                    requireNotNull(s.substring(from, i).toDoubleOrNull()) { "not a value at $from" } }
            }
        }
        fun word(w: String, v: Any?): Any? { require(s.startsWith(w, i)) { "not a value at $i" }; i += w.length; return v }
        fun str(): String {
            need('"'); val b = StringBuilder()
            while (true) { require(i < s.length) { "text never ends" }
                when (val c = s[i++]) { '"' -> return b.toString()
                    '\\' -> when (val e = s[i++]) { 'n' -> b.append('\n'); 't' -> b.append('\t'); 'r' -> b.append('\r'); 'b' -> b.append('\b'); 'f' -> b.append('\u000c')
                        'u' -> { b.append(s.substring(i, i + 4).toInt(16).toChar()); i += 4 } else -> b.append(e) }
                    else -> b.append(c) } }
        }
    }
}
fun Map<String, Any?>.d(k: String, or: Double = 0.0) = (this[k] as? Number)?.toDouble() ?: or
fun Map<String, Any?>.n(k: String, or: Int = 0) = (this[k] as? Number)?.toInt() ?: or
fun Map<String, Any?>.s(k: String, or: String = "") = this[k] as? String ?: or
@Suppress("UNCHECKED_CAST") fun Map<String, Any?>.m(k: String) = this[k] as? Map<String, Any?> ?: emptyMap()
fun Map<String, Any?>.l(k: String) = this[k] as? List<Any?> ?: emptyList()
