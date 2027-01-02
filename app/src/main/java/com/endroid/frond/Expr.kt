package com.endroid.frond

import kotlin.math.roundToLong

class FrondError(message: String) : Exception(message)

/** A compiled numeric expression. */
fun interface Expr {
    fun eval(data: Map<String, Double>): Double

    companion object {
        val VALUES = setOf(
            "battery", "charging", "hour", "minute", "day", "month", "weekday",
            "year", "yearday", "ram", "ramFree", "storage", "storageFree", "i", "events",
            "daysInMonth", "week", "dayProgress", "yearProgress", "hour12",
        )

        fun parse(source: String): Expr = ExprParser(source).parse()
    }
}

private class ExprParser(private val s: String) {
    private var i = 0
    private var depth = 0

    fun parse(): Expr {
        if (s.length > 200) throw FrondError("expression is longer than 200 characters")
        val e = compare()
        skip()
        if (i < s.length) throw FrondError("unexpected \"${s.substring(i)}\"")
        return e
    }

    private fun skip() {
        while (i < s.length && s[i].isWhitespace()) i++
    }

    private fun take(token: String): Boolean {
        skip()
        if (!s.startsWith(token, i)) return false
        i += token.length
        return true
    }

    private fun compare(): Expr {
        val a = sum()
        // Two-character operators first.
        for (op in listOf("<=", ">=", "==", "!=", "<", ">")) {
            if (!take(op)) continue
            val b = sum()
            return Expr { d ->
                val x = a.eval(d)
                val y = b.eval(d)
                val result = when (op) {
                    "<=" -> x <= y
                    ">=" -> x >= y
                    "==" -> x == y
                    "!=" -> x != y
                    "<" -> x < y
                    else -> x > y
                }
                if (result) 1.0 else 0.0
            }
        }
        return a
    }

    private fun sum(): Expr {
        var a = product()
        while (true) {
            val x = a
            a = when {
                take("+") -> product().let { y -> Expr { x.eval(it) + y.eval(it) } }
                take("-") -> product().let { y -> Expr { x.eval(it) - y.eval(it) } }
                else -> return x
            }
        }
    }

    private fun product(): Expr {
        var a = unary()
        while (true) {
            val x = a
            a = when {
                take("*") -> unary().let { y -> Expr { x.eval(it) * y.eval(it) } }
                take("/") -> unary().let { y -> Expr { x.eval(it).safeDiv(y.eval(it)) } }
                take("%") -> unary().let { y -> Expr { x.eval(it).safeRem(y.eval(it)) } }
                else -> return x
            }
        }
    }

    private fun Double.safeDiv(o: Double) = if (o == 0.0) 0.0 else this / o
    private fun Double.safeRem(o: Double) = if (o == 0.0) 0.0 else this % o

    private fun unary(): Expr {
        if (++depth > 40) throw FrondError("expression is nested too deeply")
        val result = if (take("-")) {
            val e = unary()
            Expr { -e.eval(it) }
        } else {
            primary()
        }
        depth--
        return result
    }

    private fun primary(): Expr {
        if (take("(")) {
            val e = compare()
            expect(")")
            return e
        }
        skip()
        val start = i
        if (i < s.length && (s[i].isDigit() || s[i] == '.')) {
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            val n = s.substring(start, i).toDoubleOrNull()
                ?: throw FrondError("bad number \"${s.substring(start, i)}\"")
            return Expr { n }
        }
        while (i < s.length && s[i].isLetterOrDigit()) i++
        val name = s.substring(start, i)
        return when (name) {
            "" -> throw FrondError("incomplete expression \"$s\"")
            "floor", "ceil", "abs" -> {
                val a = args(1)[0]
                val f: (Double) -> Double = when (name) {
                    "floor" -> { v -> kotlin.math.floor(v) }
                    "ceil" -> { v -> kotlin.math.ceil(v) }
                    else -> { v -> kotlin.math.abs(v) }
                }
                Expr { f(a.eval(it)) }
            }
            "sin", "cos", "sqrt" -> {
                val a = args(1)[0]
                val f: (Double) -> Double = when (name) {
                    // Degrees, like "sweep" and "rotate".
                    "sin" -> { v -> kotlin.math.sin(Math.toRadians(v)) }
                    "cos" -> { v -> kotlin.math.cos(Math.toRadians(v)) }
                    else -> { v -> kotlin.math.sqrt(maxOf(v, 0.0)) }
                }
                Expr { f(a.eval(it)) }
            }
            "clamp" -> {
                val (v, low, high) = args(3)
                Expr { maxOf(low.eval(it), minOf(v.eval(it), high.eval(it))) }
            }
            "if" -> {
                val (c, a, b) = args(3)
                Expr { if (c.eval(it) != 0.0) a.eval(it) else b.eval(it) }
            }
            "round" -> {
                val a = args(1)[0]
                Expr { a.eval(it).roundToLong().toDouble() }
            }
            "min", "max" -> {
                val (a, b) = args(2)
                if (name == "min") {
                    Expr { minOf(a.eval(it), b.eval(it)) }
                } else {
                    Expr { maxOf(a.eval(it), b.eval(it)) }
                }
            }
            in Expr.VALUES -> Expr { it[name] ?: 0.0 }
            else -> throw FrondError("uses unknown value \"$name\"")
        }
    }

    private fun args(count: Int): List<Expr> {
        expect("(")
        val list = List(count) { n ->
            if (n > 0) expect(",")
            compare()
        }
        expect(")")
        return list
    }

    private fun expect(token: String) {
        if (!take(token)) throw FrondError("expected \"$token\" in \"$s\"")
    }
}
