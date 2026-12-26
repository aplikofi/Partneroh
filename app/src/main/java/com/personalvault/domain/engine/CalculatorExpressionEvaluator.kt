package com.personalvault.domain.engine

/**
 * Result of parsing and evaluating a basic arithmetic expression entered via
 * the transaction calculator keypad or account initial-balance field.
 */
sealed interface MathEvaluationResult {
    data class Success(val value: Double) : MathEvaluationResult
    data object DivisionByZero : MathEvaluationResult
    data object InvalidExpression : MathEvaluationResult
}

/**
 * Pure Kotlin recursive-descent arithmetic evaluator supporting +, -, *, /, ×, ÷,
 * unary signs, trailing incomplete operators, and explicit division-by-zero /
 * multiple-decimal rejection.
 */
object CalculatorExpressionEvaluator {

    private val operators = charArrayOf('+', '-', '*', '/')

    fun evaluate(raw: String): MathEvaluationResult {
        var cleaned = raw
            .replace('×', '*')
            .replace('÷', '/')
            .filterNot { it.isWhitespace() }

        if (cleaned.isEmpty()) return MathEvaluationResult.Success(0.0)

        while (cleaned.isNotEmpty() && cleaned.last() in operators) {
            cleaned = cleaned.dropLast(1)
        }
        if (cleaned.isEmpty()) return MathEvaluationResult.Success(0.0)

        return try {
            val parser = Parser(cleaned)
            val result = parser.parse()
            if (result != null && result.isFinite()) {
                MathEvaluationResult.Success(result)
            } else {
                MathEvaluationResult.InvalidExpression
            }
        } catch (_: DivisionByZeroException) {
            MathEvaluationResult.DivisionByZero
        } catch (_: IllegalArgumentException) {
            MathEvaluationResult.InvalidExpression
        }
    }

    private class DivisionByZeroException : RuntimeException()

    private class Parser(private val expr: String) {
        private var idx = 0

        fun parse(): Double? {
            val value = parseAddSub()
            return if (idx == expr.length) value else null
        }

        private fun parseAddSub(): Double {
            var value = parseMulDiv()
            while (idx < expr.length) {
                value = when (expr[idx]) {
                    '+' -> {
                        idx++
                        value + parseMulDiv()
                    }
                    '-' -> {
                        idx++
                        value - parseMulDiv()
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parseMulDiv(): Double {
            var value = parseUnary()
            while (idx < expr.length) {
                value = when (expr[idx]) {
                    '*' -> {
                        idx++
                        value * parseUnary()
                    }
                    '/' -> {
                        idx++
                        val divisor = parseUnary()
                        if (divisor == 0.0) throw DivisionByZeroException()
                        value / divisor
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parseUnary(): Double {
            if (idx < expr.length && (expr[idx] == '+' || expr[idx] == '-')) {
                val sign = if (expr[idx] == '-') -1.0 else 1.0
                idx++
                return sign * parseUnary()
            }
            val start = idx
            var dotCount = 0
            var digitCount = 0
            while (idx < expr.length && (expr[idx].isDigit() || expr[idx] == '.')) {
                if (expr[idx] == '.') {
                    dotCount++
                    if (dotCount > 1) throw IllegalArgumentException("Multiple decimals")
                } else {
                    digitCount++
                }
                idx++
            }
            if (start == idx || digitCount == 0) {
                throw IllegalArgumentException("Unexpected token")
            }
            return expr.substring(start, idx).toDoubleOrNull()
                ?: throw IllegalArgumentException("Invalid number")
        }
    }
}

