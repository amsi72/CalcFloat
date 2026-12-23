package com.calcfloat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    @Test
    fun basicAdditionAndHistory() {
        var state = CalcState()
        state = CalculatorEngine.digit(state, '1')
        state = CalculatorEngine.digit(state, '2')
        state = CalculatorEngine.operator(state, Operator.ADD)
        state = CalculatorEngine.digit(state, '8')
        state = CalculatorEngine.equals(state)

        assertEquals("20", state.display)
        assertFalse(state.error)
        assertEquals(2, state.history.size)
        assertEquals("12 + 8 = 20", CalculatorEngine.formatCopyText(state))
    }

    @Test
    fun divisionByZeroEntersErrorStateAndRecoversOnDigit() {
        var state = CalcState()
        state = CalculatorEngine.digit(state, '9')
        state = CalculatorEngine.operator(state, Operator.DIVIDE)
        state = CalculatorEngine.digit(state, '0')
        state = CalculatorEngine.equals(state, AppLanguage.PT)

        assertTrue(state.error)
        assertEquals("Erro", state.display)

        val recovered = CalculatorEngine.digit(state, '5')
        assertFalse(recovered.error)
        assertEquals("5", recovered.display)
    }

    @Test
    fun percentWithAdditionComputesPercentageOfAccumulator() {
        var state = CalcState()
        state = CalculatorEngine.digit(state, '2')
        state = CalculatorEngine.digit(state, '0')
        state = CalculatorEngine.digit(state, '0')
        state = CalculatorEngine.operator(state, Operator.ADD)
        state = CalculatorEngine.digit(state, '1')
        state = CalculatorEngine.digit(state, '0')
        state = CalculatorEngine.percent(state)
        state = CalculatorEngine.equals(state)

        assertEquals("220", state.display)
    }

    @Test
    fun hugeNumberFormattingUsesScientificNotationSafely() {
        var state = CalcState()
        repeat(15) {
            state = CalculatorEngine.digit(state, '9')
        }
        repeat(6) {
            state = CalculatorEngine.operator(state, Operator.MULTIPLY)
            repeat(15) {
                state = CalculatorEngine.digit(state, '9')
            }
            state = CalculatorEngine.equals(state)
        }
        assertFalse(state.error)
        assertTrue(state.display.contains('e'))
    }

    @Test
    fun toggleSignAndBackspaceHandleEdgeCases() {
        var state = CalcState()
        state = CalculatorEngine.digit(state, '4')
        state = CalculatorEngine.toggleSign(state)
        assertEquals("-4", state.display)

        state = CalculatorEngine.backspace(state)
        assertEquals("0", state.display)
    }
}
