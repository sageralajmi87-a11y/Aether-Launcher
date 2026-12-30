package com.example.data

import java.text.DecimalFormat
import kotlin.math.pow

/**
 * Safe recursive-descent arithmetic evaluator for instant Spotlight Search calculations.
 * Supports +, -, *, ×, /, ÷, %, ^, parentheses, and unary minus/plus.
 */
object MathEvaluator {

    data class MathResult(val expression: String, val formatted: String, val rawValue: Double)

    private val allowedChars = Regex("^[0-9+\\-*/×÷%^().\\s]+$")
    private val hasOperator = Regex("[+\\-*/×÷%^]")

    fun evaluate(input: String): MathResult? {
        val cleaned = input.trim()
        if (cleaned.length < 3) return null
        if (!allowedChars.matches(cleaned)) return null
        if (!hasOperator.containsMatchIn(cleaned)) return null

        val normalized = cleaned
            .replace("×", "*")
            .replace("÷", "/")
            .replace(" ", "")

        return runCatching {
            val parser = Parser(normalized)
            val value = parser.parseExpression()
            if (parser.pos != normalized.length) return null
            if (!value.isFinite()) return null
            val formatted = formatNumber(value)
            MathResult(expression = cleaned, formatted = formatted, rawValue = value)
        }.getOrNull()
    }

    private fun formatNumber(value: Double): String {
        val df = DecimalFormat("#,##0.######")
        return if (value == -0.0) "0" else df.format(value)
    }

    private class Parser(private val str: String) {
        var pos = 0

        private fun peek(): Char? = if (pos < str.length) str[pos] else null

        private fun eat(char: Char): Boolean {
            if (peek() == char) {
                pos++
                return true
            }
            return false
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+') -> x + parseTerm()
                    eat('-') -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (true) {
                x = when {
                    eat('*') -> x * parsePower()
                    eat('/') -> {
                        val divisor = parsePower()
                        if (divisor == 0.0) return Double.NaN
                        x / divisor
                    }
                    eat('%') -> x % parsePower()
                    else -> return x
                }
            }
        }

        private fun parsePower(): Double {
            var x = parseFactor()
            if (eat('^')) {
                x = x.pow(parsePower())
            }
            return x
        }

        private fun parseFactor(): Double {
            if (eat('+')) return parseFactor()
            if (eat('-')) return -parseFactor()

            val startPos = pos
            return if (eat('(')) {
                val x = parseExpression()
                if (!eat(')')) throw IllegalArgumentException("Unmatched parenthesis")
                x
            } else {
                while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
                if (pos == startPos) throw IllegalArgumentException("Expected number")
                str.substring(startPos, pos).toDouble()
            }
        }
    }
}
