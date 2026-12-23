package com.calcfloat

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class Operator(val symbol: String) {
    ADD("+"),
    SUBTRACT("−"),
    MULTIPLY("×"),
    DIVIDE("÷")
}

@Immutable
data class HistoryItem(
    val expression: String,
    val result: String
)

@Immutable
data class CalcState(
    val display: String = "0",
    val expression: String = "",
    val accumulator: BigDecimal? = null,
    val pending: Operator? = null,
    val replaceDisplay: Boolean = true,
    val justEvaluated: Boolean = false,
    val error: Boolean = false,
    val history: List<HistoryItem> = emptyList()
)

object CalculatorEngine {

    private val mathContext = MathContext(24, RoundingMode.HALF_UP)
    private const val MAX_INPUT_DIGITS = 15
    private const val MAX_HISTORY_ITEMS = 100

    fun digit(state: CalcState, digit: Char): CalcState {
        if (!digit.isDigit()) return state
        if (state.error) {
            return CalcState(
                display = digit.toString(),
                replaceDisplay = false,
                history = state.history
            )
        }
        val base = if (state.replaceDisplay) "0" else state.display
        if (base.count { it.isDigit() } >= MAX_INPUT_DIGITS) return state
        val next = when {
            base == "0" -> digit.toString()
            base == "-0" -> "-$digit"
            else -> base + digit
        }
        return state.copy(
            display = next,
            replaceDisplay = false,
            justEvaluated = false
        )
    }

    fun decimal(state: CalcState): CalcState {
        if (state.error) {
            return CalcState(
                display = "0.",
                replaceDisplay = false,
                history = state.history
            )
        }
        if (state.replaceDisplay) {
            return state.copy(display = "0.", replaceDisplay = false, justEvaluated = false)
        }
        if (state.display.contains('.')) return state
        return state.copy(
            display = state.display + ".",
            replaceDisplay = false,
            justEvaluated = false
        )
    }

    fun operator(
        state: CalcState,
        operator: Operator,
        language: AppLanguage = AppLanguage.PT
    ): CalcState {
        if (state.error) return state
        val strings = AppLocalization.strings(language)
        val current = parse(state.display)
        val formattedCurrent = format(current)
        var accumulator = state.accumulator
        var display = state.display
        var updatedHistory = state.history

        if (state.pending != null && !state.replaceDisplay) {
            val left = accumulator ?: BigDecimal.ZERO
            val result = calculate(left, current, state.pending)
                ?: return errorState(strings.divisionByZero, strings.errorLabel, state.history)
            val formattedResult = format(result)
            updatedHistory = appendToken(updatedHistory, "${state.pending.symbol} $formattedCurrent", formattedCurrent)
            accumulator = result
            display = formattedResult
        } else if (state.pending == null || accumulator == null) {
            updatedHistory = appendToken(updatedHistory, formattedCurrent, formattedCurrent)
            accumulator = current
            display = formattedCurrent
        }

        val safeAccumulator = accumulator ?: current
        return state.copy(
            display = display,
            expression = "${format(safeAccumulator)} ${operator.symbol}",
            accumulator = safeAccumulator,
            pending = operator,
            replaceDisplay = true,
            justEvaluated = false,
            history = updatedHistory
        )
    }

    fun equals(
        state: CalcState,
        language: AppLanguage = AppLanguage.PT
    ): CalcState {
        if (state.error) return state
        val strings = AppLocalization.strings(language)
        val current = parse(state.display)
        val formattedCurrent = format(current)
        val operator = state.pending
        if (operator == null) {
            val nextHistory = if (state.history.isEmpty() && current.signum() != 0) {
                appendToken(state.history, formattedCurrent, formattedCurrent)
            } else {
                state.history
            }
            return state.copy(
                display = formattedCurrent,
                expression = "$formattedCurrent =",
                accumulator = current,
                replaceDisplay = true,
                justEvaluated = true,
                history = nextHistory
            )
        }

        val accumulator = state.accumulator ?: BigDecimal.ZERO
        val result = calculate(accumulator, current, operator)
            ?: return errorState(strings.divisionByZero, strings.errorLabel, state.history)
        val formattedResult = format(result)
        val exprText = "${format(accumulator)} ${operator.symbol} $formattedCurrent"
        val nextHistory = appendToken(
            state.history,
            "${operator.symbol} $formattedCurrent",
            formattedCurrent
        )
        return state.copy(
            display = formattedResult,
            expression = "$exprText =",
            accumulator = result,
            pending = null,
            replaceDisplay = true,
            justEvaluated = true,
            history = nextHistory
        )
    }

    fun percent(state: CalcState): CalcState {
        if (state.error) return state
        val current = parse(state.display)
        val accumulator = state.accumulator
        val operator = state.pending
        val result = try {
            if (
                accumulator != null &&
                operator != null &&
                (operator == Operator.ADD || operator == Operator.SUBTRACT) &&
                !state.replaceDisplay
            ) {
                accumulator.multiply(current, mathContext).divide(BigDecimal(100), mathContext)
            } else {
                current.divide(BigDecimal(100), mathContext)
            }
        } catch (_: ArithmeticException) {
            return errorState("", "Erro", state.history)
        }
        val formatted = format(result)
        return state.copy(
            display = formatted,
            expression = if (operator == null) "$formatted%" else state.expression,
            replaceDisplay = operator == null,
            justEvaluated = operator == null
        )
    }

    fun toggleSign(state: CalcState): CalcState {
        if (state.error) return CalcState(history = state.history)
        val display = state.display
        val toggled = when {
            display.startsWith("-") -> display.removePrefix("-")
            display == "0" || display == "0." -> display
            else -> "-$display"
        }
        return state.copy(display = toggled, justEvaluated = false)
    }

    fun backspace(state: CalcState): CalcState {
        if (state.error) return CalcState(history = state.history)
        if (state.replaceDisplay) {
            return state.copy(
                display = "0",
                expression = "",
                replaceDisplay = true,
                justEvaluated = false
            )
        }
        val dropped = state.display.dropLast(1)
        val next = when (dropped) {
            "", "-", "-0" -> "0"
            else -> dropped
        }
        return state.copy(display = next, justEvaluated = false)
    }

    fun formatCopyText(state: CalcState, language: AppLanguage = AppLanguage.PT): String {
        if (state.history.isEmpty()) return state.display
        val strings = AppLocalization.strings(language)
        val current = parse(state.display)
        val formattedCurrent = format(current)

        val sequence = buildString {
            state.history.forEachIndexed { index, item ->
                if (index > 0) append(' ')
                append(item.expression)
            }
            if (state.pending != null && !state.replaceDisplay) {
                append(' ')
                append(state.pending.symbol)
                append(' ')
                append(formattedCurrent)
            }
        }

        val totalText = if (state.pending != null && !state.replaceDisplay) {
            val left = state.accumulator ?: BigDecimal.ZERO
            val computed = calculate(left, current, state.pending)
            if (computed != null) format(computed) else strings.errorLabel
        } else if (state.pending != null && state.accumulator != null) {
            format(state.accumulator)
        } else {
            state.display
        }

        return "$sequence = $totalText"
    }

    fun clear(state: CalcState): CalcState = CalcState(history = state.history)

    fun clearHistory(state: CalcState): CalcState = state.copy(history = emptyList())

    fun applyHistoryResult(state: CalcState, resultValue: String): CalcState {
        val parsed = parse(resultValue)
        val formatted = format(parsed)
        return if (state.pending != null && !state.error) {
            state.copy(
                display = formatted,
                replaceDisplay = false,
                justEvaluated = false
            )
        } else {
            CalcState(
                display = formatted,
                accumulator = parsed,
                replaceDisplay = true,
                justEvaluated = true,
                history = state.history
            )
        }
    }

    private fun appendToken(
        current: List<HistoryItem>,
        tokenText: String,
        numericValue: String
    ): List<HistoryItem> {
        val trimmed = if (current.size >= MAX_HISTORY_ITEMS) {
            current.drop(current.size - MAX_HISTORY_ITEMS + 1)
        } else {
            current
        }
        return trimmed + HistoryItem(expression = tokenText, result = numericValue)
    }

    private fun calculate(
        left: BigDecimal,
        right: BigDecimal,
        operator: Operator
    ): BigDecimal? = try {
        when (operator) {
            Operator.ADD -> left.add(right, mathContext)
            Operator.SUBTRACT -> left.subtract(right, mathContext)
            Operator.MULTIPLY -> left.multiply(right, mathContext)
            Operator.DIVIDE -> {
                if (right.signum() == 0) null
                else left.divide(right, mathContext)
            }
        }
    } catch (_: ArithmeticException) {
        null
    }

    private fun parse(display: String): BigDecimal {
        val cleaned = when {
            display.isBlank() -> "0"
            display == "-" || display == "-." -> "0"
            display.endsWith(".") -> display.dropLast(1)
            else -> display
        }.replace("−", "-")
        return try {
            BigDecimal(cleaned)
        } catch (_: NumberFormatException) {
            BigDecimal.ZERO
        }
    }

    private fun format(value: BigDecimal): String {
        val normalized = value
            .round(MathContext(16, RoundingMode.HALF_UP))
            .stripTrailingZeros()
        if (normalized.signum() == 0) return "0"
        val estimatedIntegerDigits = normalized.precision().toLong() - normalized.scale().toLong()
        if (estimatedIntegerDigits > 18L || normalized.scale() > 18 || normalized.scale() < -18) {
            return normalized.toString().replace("E", "e")
        }
        val plain = if (normalized.scale() < 0) {
            normalized.setScale(0).toPlainString()
        } else {
            normalized.toPlainString()
        }
        if (plain == "-0") return "0"
        return if (plain.length > 18) {
            normalized.toString().replace("E", "e")
        } else {
            plain
        }
    }

    private fun errorState(
        message: String,
        errorLabel: String,
        history: List<HistoryItem>
    ): CalcState = CalcState(
        display = errorLabel,
        expression = message,
        replaceDisplay = true,
        error = true,
        history = history
    )
}
