package com.shadowvault.feature.calculator

import java.math.BigDecimal
import java.math.MathContext

/** + - × ÷ % ve işlem önceliği destekleyen küçük özyinelemeli ayrıştırıcı. Hatada null döner. */
object CalculatorEngine {
    fun evaluate(expr: String): String? = try {
        val v = Parser(expr.replace('×', '*').replace('÷', '/')).parse()
        if (v.compareTo(BigDecimal.ZERO) == 0) "0" else v.round(MathContext(12)).stripTrailingZeros().toPlainString()
    } catch (e: Exception) { null }

    private class Parser(val s: String) {
        var i = 0
        fun parse(): BigDecimal { val v = expr(); if (i != s.length) error("syntax"); return v }

        fun expr(): BigDecimal {
            var v = term()
            while (i < s.length && (s[i] == '+' || s[i] == '-')) {
                val op = s[i++]; val r = term()
                v = if (op == '+') v.add(r) else v.subtract(r)
            }
            return v
        }

        fun term(): BigDecimal {
            var v = factor()
            while (i < s.length && (s[i] == '*' || s[i] == '/')) {
                val op = s[i++]; val r = factor()
                v = if (op == '*') v.multiply(r) else v.divide(r, MathContext.DECIMAL64)
            }
            return v
        }

        fun factor(): BigDecimal {
            if (i < s.length && s[i] == '-') { i++; return factor().negate() }
            val st = i
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            if (st == i) error("number")
            var v = BigDecimal(s.substring(st, i))
            if (i < s.length && s[i] == '%') { i++; v = v.divide(BigDecimal(100)) }
            return v
        }
    }
}
