package com.example.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

/**
 * Pure Kotlin zero-eval tokenizer, shunting-yard parser, evaluator, formatter,
 * and expression editing helper for Vitro.
 */
object MathEngine {

    const val ERR_EMPTY = "Empty"
    const val ERR_SYNTAX = "Syntax error"
    const val ERR_DIVIDE_BY_ZERO = "Divide by zero"
    const val ERR_INVALID_DOMAIN = "Invalid domain"
    const val ERR_UNDEFINED = "Undefined"
    const val ERR_OVERFLOW = "Overflow"

    private class EvalException(override val message: String) : RuntimeException(message)

    private sealed class Token {
        data class NumberLit(val value: Double) : Token()
        data class Const(val symbol: String, val value: Double) : Token()
        data class Func(val name: String) : Token()
        data class BinaryOp(val op: String) : Token()
        data class UnaryOp(val op: String) : Token() // "u-" or "u+"
        data class PostfixOp(val op: String) : Token() // "!" or "%"
        data object LParen : Token()
        data object RParen : Token()
    }

    private fun Token.isValueEnd(): Boolean =
        this is Token.NumberLit || this is Token.Const || this is Token.RParen || this is Token.PostfixOp

    private fun Token.isValueStart(): Boolean =
        this is Token.NumberLit || this is Token.Const || this is Token.LParen || this is Token.Func

    private val functionAliases = mapOf(
        "sin" to "sin",
        "cos" to "cos",
        "tan" to "tan",
        "asin" to "asin",
        "arcsin" to "asin",
        "acos" to "acos",
        "arccos" to "acos",
        "atan" to "atan",
        "arctan" to "atan",
        "sinh" to "sinh",
        "cosh" to "cosh",
        "tanh" to "tanh",
        "log" to "log",
        "ln" to "ln",
        "sqrt" to "sqrt",
        "cbrt" to "cbrt",
        "abs" to "abs"
    )

    private val backspaceFunctionPrefixes = listOf(
        "sin⁻¹(", "cos⁻¹(", "tan⁻¹(",
        "arcsin(", "arccos(", "arctan(",
        "sinh(", "cosh(", "tanh(",
        "sqrt(", "cbrt(", "abs(",
        "sin(", "cos(", "tan(",
        "log(", "ln(", "√(", "∛("
    )

    fun normalizeExpression(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            when {
                raw.startsWith("sin⁻¹", i) -> { sb.append("asin"); i += 5 }
                raw.startsWith("cos⁻¹", i) -> { sb.append("acos"); i += 5 }
                raw.startsWith("tan⁻¹", i) -> { sb.append("atan"); i += 5 }
                else -> {
                    when (val ch = raw[i]) {
                        '×', '·' -> sb.append('*')
                        '÷' -> sb.append('/')
                        '−', '–', '—' -> sb.append('-')
                        '²' -> sb.append("^2")
                        '³' -> sb.append("^3")
                        '√' -> sb.append("sqrt")
                        '∛' -> sb.append("cbrt")
                        ',' -> { /* strip thousands commas */ }
                        ' ', '\t', '\n', '\r', '\u00A0' -> { /* strip whitespace */ }
                        else -> sb.append(ch)
                    }
                    i++
                }
            }
        }
        return sb.toString()
    }

    private fun tokenize(normalized: String): List<Token> {
        val raw = mutableListOf<Token>()
        var i = 0
        val n = normalized.length
        while (i < n) {
            val ch = normalized[i]
            when {
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var hasDot = false
                    while (i < n && (normalized[i].isDigit() || normalized[i] == '.')) {
                        if (normalized[i] == '.') {
                            if (hasDot) throw EvalException(ERR_SYNTAX)
                            hasDot = true
                        }
                        i++
                    }
                    if (i == start + 1 && normalized[start] == '.') {
                        throw EvalException(ERR_SYNTAX)
                    }
                    // Scientific notation like 1.2E+5 or 3E-4 (uppercase E only; lowercase e is Euler's number!)
                    if (i < n && normalized[i] == 'E') {
                        val expStart = i
                        var j = i + 1
                        if (j < n && (normalized[j] == '+' || normalized[j] == '-')) j++
                        val digitsStart = j
                        while (j < n && normalized[j].isDigit()) j++
                        if (j > digitsStart) {
                            i = j
                        } else {
                            throw EvalException(ERR_SYNTAX)
                        }
                    }
                    val numStr = normalized.substring(start, i)
                    val parsedStr = if (numStr.startsWith(".")) "0$numStr" else numStr
                    val value = parsedStr.toDoubleOrNull() ?: throw EvalException(ERR_SYNTAX)
                    if (!value.isFinite()) throw EvalException(ERR_OVERFLOW)
                    raw.add(Token.NumberLit(value))
                }

                ch == 'π' -> {
                    raw.add(Token.Const("π", PI))
                    i++
                }

                ch == '(' -> {
                    raw.add(Token.LParen)
                    i++
                }

                ch == ')' -> {
                    raw.add(Token.RParen)
                    i++
                }

                ch == '!' -> {
                    raw.add(Token.PostfixOp("!"))
                    i++
                }

                ch == '%' -> {
                    raw.add(Token.PostfixOp("%"))
                    i++
                }

                ch == '+' || ch == '-' || ch == '*' || ch == '/' || ch == '^' -> {
                    val prev = raw.lastOrNull()
                    val isUnary = (ch == '+' || ch == '-') && (
                        prev == null ||
                            prev is Token.LParen ||
                            prev is Token.BinaryOp ||
                            prev is Token.UnaryOp ||
                            prev is Token.Func
                        )
                    if (isUnary) {
                        raw.add(Token.UnaryOp(if (ch == '-') "u-" else "u+"))
                    } else {
                        raw.add(Token.BinaryOp(ch.toString()))
                    }
                    i++
                }

                ch.isLetter() -> {
                    val start = i
                    while (i < n && normalized[i].isLetter()) i++
                    val word = normalized.substring(start, i)
                    // Handle standalone "pi" and "e" as well as attached letters like "esin"
                    when {
                        word.equals("pi", ignoreCase = true) -> raw.add(Token.Const("π", PI))
                        word == "e" -> raw.add(Token.Const("e", kotlin.math.E))
                        functionAliases.containsKey(word.lowercase()) -> {
                            raw.add(Token.Func(functionAliases.getValue(word.lowercase())))
                        }
                        word.startsWith("e") && functionAliases.containsKey(word.substring(1).lowercase()) -> {
                            raw.add(Token.Const("e", kotlin.math.E))
                            raw.add(Token.Func(functionAliases.getValue(word.substring(1).lowercase())))
                        }
                        word.startsWith("pi", ignoreCase = true) && functionAliases.containsKey(word.substring(2).lowercase()) -> {
                            raw.add(Token.Const("π", PI))
                            raw.add(Token.Func(functionAliases.getValue(word.substring(2).lowercase())))
                        }
                        else -> throw EvalException(ERR_SYNTAX)
                    }
                }

                else -> throw EvalException(ERR_SYNTAX)
            }
        }

        // Insert implicit multiplication tokens
        val result = ArrayList<Token>(raw.size + 4)
        for (tok in raw) {
            val prev = result.lastOrNull()
            if (prev != null && prev.isValueEnd() && tok.isValueStart()) {
                result.add(Token.BinaryOp("*"))
            }
            result.add(tok)
        }
        return result
    }

    private fun precedence(op: String): Int = when (op) {
        "+", "-" -> 1
        "*", "/" -> 2
        "u+", "u-" -> 4
        "^" -> 5
        else -> 0
    }

    private fun isRightAssociative(op: String): Boolean = op == "^" || op == "u-" || op == "u+"

    private fun evalBinary(op: String, a: Double, b: Double): Double {
        val out = when (op) {
            "+" -> a + b
            "-" -> a - b
            "*" -> a * b
            "/" -> {
                if (b == 0.0) throw EvalException(ERR_DIVIDE_BY_ZERO)
                a / b
            }
            "^" -> {
                if (a < 0.0 && floor(b) != b) throw EvalException(ERR_INVALID_DOMAIN)
                if (a == 0.0 && b < 0.0) throw EvalException(ERR_DIVIDE_BY_ZERO)
                a.pow(b)
            }
            else -> throw EvalException(ERR_SYNTAX)
        }
        if (!out.isFinite()) throw EvalException(ERR_OVERFLOW)
        return out
    }

    private fun applyFunction(name: String, arg: Double, angleUnit: AngleUnit): Double {
        val out = when (name) {
            "sin" -> {
                if (angleUnit == AngleUnit.DEG) {
                    val mod180 = abs(arg % 180.0)
                    if (mod180 < 1e-13 || abs(mod180 - 180.0) < 1e-13) return 0.0
                    sin(arg * PI / 180.0)
                } else sin(arg)
            }

            "cos" -> {
                if (angleUnit == AngleUnit.DEG) {
                    val norm = ((arg % 180.0) + 180.0) % 180.0
                    if (abs(norm - 90.0) < 1e-13) return 0.0
                    cos(arg * PI / 180.0)
                } else cos(arg)
            }

            "tan" -> {
                if (angleUnit == AngleUnit.DEG) {
                    val norm = ((arg % 180.0) + 180.0) % 180.0
                    if (abs(norm - 90.0) < 1e-13) throw EvalException(ERR_UNDEFINED)
                    if (norm < 1e-13 || abs(norm - 180.0) < 1e-13) return 0.0
                    if (abs(norm - 45.0) < 1e-13) return 1.0
                    if (abs(norm - 135.0) < 1e-13) return -1.0
                    val rad = arg * PI / 180.0
                    val c = cos(rad)
                    if (abs(c) < 1e-14) throw EvalException(ERR_UNDEFINED)
                    tan(rad)
                } else {
                    val c = cos(arg)
                    if (abs(c) < 1e-14) throw EvalException(ERR_UNDEFINED)
                    tan(arg)
                }
            }

            "asin" -> {
                if (arg < -1.0 || arg > 1.0) throw EvalException(ERR_INVALID_DOMAIN)
                val r = asin(arg)
                if (angleUnit == AngleUnit.DEG) r * 180.0 / PI else r
            }

            "acos" -> {
                if (arg < -1.0 || arg > 1.0) throw EvalException(ERR_INVALID_DOMAIN)
                val r = acos(arg)
                if (angleUnit == AngleUnit.DEG) r * 180.0 / PI else r
            }

            "atan" -> {
                val r = atan(arg)
                if (angleUnit == AngleUnit.DEG) r * 180.0 / PI else r
            }

            "sinh" -> sinh(arg)
            "cosh" -> cosh(arg)
            "tanh" -> tanh(arg)

            "log" -> {
                if (arg <= 0.0) throw EvalException(ERR_INVALID_DOMAIN)
                log10(arg)
            }

            "ln" -> {
                if (arg <= 0.0) throw EvalException(ERR_INVALID_DOMAIN)
                ln(arg)
            }

            "sqrt" -> {
                if (arg < 0.0) throw EvalException(ERR_INVALID_DOMAIN)
                sqrt(arg)
            }

            "cbrt" -> cbrt(arg)
            "abs" -> abs(arg)

            else -> throw EvalException(ERR_SYNTAX)
        }
        if (!out.isFinite()) throw EvalException(ERR_OVERFLOW)
        return out
    }

    private fun factorial(x: Double): Double {
        if (x < 0.0 || floor(x) != x || !x.isFinite()) {
            throw EvalException(ERR_INVALID_DOMAIN)
        }
        val n = x.toInt()
        if (n > 170) throw EvalException(ERR_OVERFLOW)
        var acc = 1.0
        for (k in 2..n) {
            acc *= k.toDouble()
            if (!acc.isFinite()) throw EvalException(ERR_OVERFLOW)
        }
        return acc
    }

    private sealed class OpStackEntry {
        data class Op(val name: String) : OpStackEntry()
        data class Func(val name: String) : OpStackEntry()
        data object LParen : OpStackEntry()
    }

    fun evaluate(
        expression: String,
        angleUnit: AngleUnit = AngleUnit.DEG,
        precision: PrecisionMode = PrecisionMode.AUTO,
        grouping: Boolean = true
    ): EvalResult {
        val normalized = normalizeExpression(expression)
        if (normalized.isEmpty()) return EvalResult.Error(ERR_EMPTY)

        return try {
            val tokens = tokenize(normalized)
            val value = evaluateTokens(tokens, angleUnit)
            val cleaned = cleanFloat(value)
            EvalResult.Success(cleaned, formatNumber(cleaned, precision, grouping))
        } catch (e: EvalException) {
            EvalResult.Error(e.message)
        } catch (_: Exception) {
            EvalResult.Error(ERR_SYNTAX)
        }
    }

    private fun evaluateTokens(tokens: List<Token>, angleUnit: AngleUnit): Double {
        val values = ArrayDeque<Double>()
        val ops = ArrayDeque<OpStackEntry>()

        fun applyTopOp() {
            val entry = ops.removeLastOrNull() ?: throw EvalException(ERR_SYNTAX)
            when (entry) {
                is OpStackEntry.Func -> {
                    val v = values.removeLastOrNull() ?: throw EvalException(ERR_SYNTAX)
                    values.addLast(applyFunction(entry.name, v, angleUnit))
                }
                is OpStackEntry.Op -> {
                    if (entry.name == "u-" || entry.name == "u+") {
                        val v = values.removeLastOrNull() ?: throw EvalException(ERR_SYNTAX)
                        values.addLast(if (entry.name == "u-") -v else v)
                    } else {
                        val b = values.removeLastOrNull() ?: throw EvalException(ERR_SYNTAX)
                        val a = values.removeLastOrNull() ?: throw EvalException(ERR_SYNTAX)
                        values.addLast(evalBinary(entry.name, a, b))
                    }
                }
                OpStackEntry.LParen -> throw EvalException(ERR_SYNTAX)
            }
        }

        // Track whether each parenthesis scope has an active '+' or '-' as the latest operator
        // before the current operand, to support context-aware percentages like 100+10% = 110.
        for (i in tokens.indices) {
            when (val tok = tokens[i]) {
                is Token.NumberLit -> values.addLast(tok.value)
                is Token.Const -> values.addLast(tok.value)
                is Token.Func -> ops.addLast(OpStackEntry.Func(tok.name))
                is Token.LParen -> ops.addLast(OpStackEntry.LParen)

                is Token.RParen -> {
                    while (ops.isNotEmpty() && ops.last() != OpStackEntry.LParen) {
                        applyTopOp()
                    }
                    if (ops.isEmpty() || ops.last() != OpStackEntry.LParen) {
                        throw EvalException(ERR_SYNTAX)
                    }
                    ops.removeLast()
                    if (ops.isNotEmpty() && ops.last() is OpStackEntry.Func) {
                        applyTopOp()
                    }
                }

                is Token.UnaryOp -> {
                    // Crucial edge case: push unary operators directly onto the operator stack
                    // without popping preceding binary operators so 2^-3 = 0.125 works properly!
                    ops.addLast(OpStackEntry.Op(tok.op))
                }

                is Token.BinaryOp -> {
                    val p = precedence(tok.op)
                    val rightAssoc = isRightAssociative(tok.op)
                    while (ops.isNotEmpty()) {
                        val top = ops.last()
                        if (top is OpStackEntry.Func) {
                            applyTopOp()
                        } else if (top is OpStackEntry.Op) {
                            val topP = precedence(top.name)
                            if (topP > p || (topP == p && !rightAssoc)) {
                                applyTopOp()
                            } else break
                        } else break
                    }
                    ops.addLast(OpStackEntry.Op(tok.op))
                }

                is Token.PostfixOp -> {
                    if (tok.op == "!") {
                        // Factorial binds tighter than unary minus/binary ops: evaluate top value
                        val v = values.removeLastOrNull() ?: throw EvalException(ERR_SYNTAX)
                        values.addLast(factorial(v))
                    } else if (tok.op == "%") {
                        val v = values.removeLastOrNull() ?: throw EvalException(ERR_SYNTAX)
                        val next = tokens.getOrNull(i + 1)
                        val nextIsHighPrec = next is Token.BinaryOp &&
                            (next.op == "*" || next.op == "/" || next.op == "^")

                        // Check if top of ops stack (in current paren scope) is binary '+' or '-'
                        // and there is a base value available right underneath `v`.
                        val topOp = ops.lastOrNull()
                        val isAddSubContext = !nextIsHighPrec &&
                            topOp is OpStackEntry.Op &&
                            (topOp.name == "+" || topOp.name == "-") &&
                            values.isNotEmpty()

                        if (isAddSubContext) {
                            // Evaluate any preceding higher-precedence ops? Since `+`/`-` is already on top,
                            // its left-hand side base value is already on `values.last()`.
                            // Wait: check if there's an operator of equal precedence before `+`/`-`,
                            // already popped when `+`/`-` was pushed! So `values.last()` is the exact base.
                            val base = values.last()
                            val computed = base * (v / 100.0)
                            if (!computed.isFinite()) throw EvalException(ERR_OVERFLOW)
                            values.addLast(computed)
                        } else {
                            values.addLast(v / 100.0)
                        }
                    }
                }
            }
        }

        while (ops.isNotEmpty()) {
            if (ops.last() == OpStackEntry.LParen) throw EvalException(ERR_SYNTAX)
            applyTopOp()
        }

        if (values.size != 1) throw EvalException(ERR_SYNTAX)
        val out = values.last()
        if (!out.isFinite()) throw EvalException(ERR_OVERFLOW)
        return out
    }

    fun cleanFloat(value: Double): Double {
        if (!value.isFinite()) return value
        if (value == 0.0 || abs(value) < 1e-13) return 0.0
        val rounded = try {
            BigDecimal.valueOf(value)
                .round(MathContext(12, RoundingMode.HALF_UP))
                .toDouble()
        } catch (_: Exception) {
            value
        }
        return if (rounded == 0.0 || abs(rounded) < 1e-13) 0.0 else rounded
    }

    fun formatNumber(
        value: Double,
        precision: PrecisionMode = PrecisionMode.AUTO,
        grouping: Boolean = true
    ): String {
        if (!value.isFinite()) return ERR_OVERFLOW
        val cleaned = cleanFloat(value)
        if (cleaned == 0.0) {
            return if (precision.fixedDecimals != null) {
                "0." + "0".repeat(precision.fixedDecimals)
            } else "0"
        }

        val absVal = abs(cleaned)
        if (absVal >= 1e12 || absVal < 1e-9) {
            return formatScientific(cleaned)
        }

        val fixed = precision.fixedDecimals
        val raw = if (fixed != null) {
            BigDecimal.valueOf(cleaned)
                .setScale(fixed, RoundingMode.HALF_UP)
                .toPlainString()
        } else {
            BigDecimal.valueOf(cleaned)
                .round(MathContext(12, RoundingMode.HALF_UP))
                .setScale(10, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
        }

        val normalizedRaw = if (raw == "-0" || raw.matches(Regex("-0\\.0+"))) {
            raw.removePrefix("-")
        } else raw

        return if (grouping) applyThousandsGrouping(normalizedRaw) else normalizedRaw
    }

    private fun formatScientific(value: Double): String {
        val bd = BigDecimal.valueOf(value).round(MathContext(7, RoundingMode.HALF_UP))
        val sci = "% .6e".format(java.util.Locale.US, bd.toDouble()).trim()
        val parts = sci.split('e', 'E')
        val mantissaRaw = parts[0].trimEnd('0').trimEnd('.')
        val exp = parts[1].toInt()
        return "${mantissaRaw}×10^$exp"
    }

    fun formatRawNumeric(value: Double): String {
        val cleaned = cleanFloat(value)
        if (cleaned == 0.0) return "0"
        return BigDecimal.valueOf(cleaned)
            .round(MathContext(12, RoundingMode.HALF_UP))
            .stripTrailingZeros()
            .toPlainString()
    }

    fun applyThousandsGrouping(plain: String): String {
        val negative = plain.startsWith('-')
        val unsigned = if (negative) plain.substring(1) else plain
        val dotIndex = unsigned.indexOf('.')
        val intPart = if (dotIndex >= 0) unsigned.substring(0, dotIndex) else unsigned
        val fracPart = if (dotIndex >= 0) unsigned.substring(dotIndex) else ""

        val grouped = buildString {
            var count = 0
            for (i in intPart.length - 1 downTo 0) {
                if (count > 0 && count % 3 == 0) append(',')
                append(intPart[i])
                count++
            }
        }.reversed()

        return (if (negative) "-" else "") + grouped + fracPart
    }

    fun balanceParentheses(expression: String): String {
        var open = 0
        for (ch in expression) {
            if (ch == '(') open++
            else if (ch == ')' && open > 0) open--
        }
        return if (open > 0) expression + ")".repeat(open) else expression
    }

    private val bareNumberRegex = Regex("^[−-]?(\\d+(\\.\\d*)?|\\.\\d+)$")

    fun computeLivePreview(
        expression: String,
        angleUnit: AngleUnit,
        precision: PrecisionMode,
        grouping: Boolean
    ): String? {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return null
        if (bareNumberRegex.matches(trimmed.replace(",", ""))) return null
        val balanced = balanceParentheses(trimmed)
        return when (val res = evaluate(balanced, angleUnit, precision, grouping)) {
            is EvalResult.Success -> res.formatted
            is EvalResult.Error -> null
        }
    }

    // --- Input Editing Helpers ---

    private val displayOperators = setOf('+', '−', '×', '÷', '^')

    fun isTrailingNumberComplete(expr: String): Boolean {
        if (expr.isEmpty()) return false
        val last = expr.last()
        return last.isDigit() || last == '.' || last == ')' || last == 'π' || last == 'e' || last == '!' || last == '%' || last == '²' || last == '³'
    }

    fun appendDigit(expr: String, digit: String, justEvaluated: Boolean): Pair<String, Boolean> {
        if (justEvaluated) return digit to false
        if (expr.isEmpty()) return digit to false
        if (expr == "0") return digit to false
        if (expr == "−0") return "−$digit" to false

        // Prevent leading zeros like 5+00
        val trailingNum = extractTrailingNumberSpan(expr)
        if (trailingNum != null) {
            val token = expr.substring(trailingNum.first, trailingNum.second)
            if (token == "0") {
                return (expr.substring(0, trailingNum.first) + digit) to false
            }
        }
        return (expr + digit) to false
    }

    fun appendDecimal(expr: String, justEvaluated: Boolean): Pair<String, Boolean> {
        if (justEvaluated || expr.isEmpty()) return "0." to false
        val last = expr.last()
        if (last in displayOperators || last == '(') return "${expr}0." to false
        val span = extractTrailingNumberSpan(expr)
        if (span != null && expr.substring(span.first, span.second).contains('.')) {
            return expr to false
        }
        if (last == ')' || last == 'π' || last == 'e' || last == '%' || last == '!' || last == '²' || last == '³') {
            return "${expr}×0." to false
        }
        return "$expr." to false
    }

    fun appendOperator(
        expr: String,
        op: String,
        justEvaluated: Boolean,
        lastResultRaw: String?
    ): Pair<String, Boolean> {
        val base = if (justEvaluated && !lastResultRaw.isNullOrEmpty()) {
            lastResultRaw.replace('-', '−')
        } else expr

        if (base.isEmpty()) {
            return (if (op == "−") "−" else "0$op") to false
        }
        val last = base.last()
        if (last == '(') {
            return (if (op == "−") "$base−" else base) to false
        }
        if (last in displayOperators) {
            // Allow unary minus after ×, ÷, or ^
            if (op == "−" && (last == '×' || last == '÷' || last == '^')) {
                return "$base−" to false
            }
            // Replace previous binary operator (and any stacked unary minus after it)
            var trimEnd = base.length
            while (trimEnd > 0 && base[trimEnd - 1] in displayOperators) {
                trimEnd--
            }
            val prefix = base.substring(0, trimEnd)
            return if (prefix.isEmpty()) {
                (if (op == "−") "−" else "0$op") to false
            } else {
                "$prefix$op" to false
            }
        }
        return "$base$op" to false
    }

    fun appendPostfix(
        expr: String,
        postfix: String,
        justEvaluated: Boolean,
        lastResultRaw: String?
    ): Pair<String, Boolean> {
        val base = if (justEvaluated && !lastResultRaw.isNullOrEmpty()) {
            lastResultRaw.replace('-', '−')
        } else expr
        if (base.isEmpty()) return base to false
        val last = base.last()
        if (last in displayOperators || last == '(') return base to false
        return "$base$postfix" to false
    }

    fun appendConstant(expr: String, constant: String, justEvaluated: Boolean): Pair<String, Boolean> {
        if (justEvaluated || expr.isEmpty()) return constant to false
        return "$expr$constant" to false
    }

    fun appendFunction(expr: String, funcPrefix: String, justEvaluated: Boolean): Pair<String, Boolean> {
        if (justEvaluated || expr.isEmpty()) return funcPrefix to false
        return "$expr$funcPrefix" to false
    }

    fun backspace(expr: String, justEvaluated: Boolean): Pair<String, Boolean> {
        if (justEvaluated || expr.isEmpty()) return "" to false
        for (prefix in backspaceFunctionPrefixes) {
            if (expr.endsWith(prefix)) {
                return expr.dropLast(prefix.length) to false
            }
        }
        return expr.dropLast(1) to false
    }

    fun toggleSign(expr: String, justEvaluated: Boolean, lastResultRaw: String?): Pair<String, Boolean> {
        val base = if (justEvaluated && !lastResultRaw.isNullOrEmpty()) {
            lastResultRaw.replace('-', '−')
        } else expr
        if (base.isEmpty() || base == "0") return "−" to false

        // Bare number flip
        if (base.matches(Regex("^−?\\d+(\\.\\d*)?$"))) {
            return (if (base.startsWith("−")) base.substring(1) else "−$base") to false
        }

        // Unwrap trailing (−n)
        val wrappedRegex = Regex("\\(−(\\d+(?:\\.\\d*)?)\\)$")
        val wrappedMatch = wrappedRegex.find(base)
        if (wrappedMatch != null) {
            val replacement = wrappedMatch.groupValues[1]
            return (base.substring(0, wrappedMatch.range.first) + replacement) to false
        }

        // Wrap trailing number after operator or '(' as (−n)
        val span = extractTrailingNumberSpan(base)
        if (span != null && span.first > 0) {
            val before = base[span.first - 1]
            if (before in displayOperators || before == '(') {
                val num = base.substring(span.first, span.second)
                return (base.substring(0, span.first) + "(−$num)") to false
            }
        }

        // Unwrap top-level −(expr)
        if (base.startsWith("−(") && base.endsWith(")")) {
            var depth = 0
            var wrapsAll = true
            for (i in 1 until base.length - 1) {
                if (base[i] == '(') depth++
                else if (base[i] == ')') depth--
                if (depth == 0) { wrapsAll = false; break }
            }
            if (wrapsAll) {
                return base.substring(2, base.length - 1) to false
            }
        }

        return "−($base)" to false
    }

    private fun extractTrailingNumberSpan(expr: String): Pair<Int, Int>? {
        if (expr.isEmpty()) return null
        var i = expr.length - 1
        if (!expr[i].isDigit() && expr[i] != '.') return null
        while (i >= 0 && (expr[i].isDigit() || expr[i] == '.')) i--
        return Pair(i + 1, expr.length)
    }
}
