package com.example

import com.example.core.AngleUnit
import com.example.core.EvalResult
import com.example.core.MathEngine
import com.example.core.PrecisionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MathEngineTest {

    private fun evalOk(
        expr: String,
        angle: AngleUnit = AngleUnit.DEG,
        precision: PrecisionMode = PrecisionMode.AUTO,
        grouping: Boolean = true
    ): EvalResult.Success {
        val result = MathEngine.evaluate(expr, angle, precision, grouping)
        assertTrue("Expected success for '$expr' but got $result", result is EvalResult.Success)
        return result as EvalResult.Success
    }

    private fun evalErr(expr: String, expectedMsg: String, angle: AngleUnit = AngleUnit.DEG) {
        val result = MathEngine.evaluate(expr, angle)
        assertTrue("Expected error for '$expr' but got $result", result is EvalResult.Error)
        assertEquals(expectedMsg, (result as EvalResult.Error).message)
    }

    @Test
    fun precedenceAndUnaryPowers() {
        assertEquals(14.0, evalOk("2+3×4").value, 1e-9)
        assertEquals(0.125, evalOk("2^-3").value, 1e-9)
        assertEquals(0.125, evalOk("2^−3").value, 1e-9)
        assertEquals(-4.0, evalOk("−2^2").value, 1e-9)
        assertEquals(-4.0, evalOk("-2^2").value, 1e-9)
        assertEquals(4.0, evalOk("(−2)^2").value, 1e-9)
        assertEquals(512.0, evalOk("2^3^2").value, 1e-9) // right-associative
    }

    @Test
    fun implicitMultiplication() {
        assertEquals(14.0, evalOk("2(3+4)").value, 1e-9)
        assertEquals(45.0, evalOk("(2+3)(4+5)").value, 1e-9)
        assertEquals(2 * kotlin.math.PI, evalOk("2π").value, 1e-9)
        assertEquals(1.0, evalOk("2sin(30)").value, 1e-9)
        assertEquals(0.5, evalOk("sin(30)cos(0)").value, 1e-9)
    }

    @Test
    fun contextAwarePercentage() {
        assertEquals(110.0, evalOk("100+10%").value, 1e-9)
        assertEquals(80.0, evalOk("100−20%").value, 1e-9)
        assertEquals(61.6, evalOk("7×8+10%").value, 1e-9)
        assertEquals(165.0, evalOk("(100+50)+10%").value, 1e-9)
        assertEquals(30.0, evalOk("200×15%").value, 1e-9)
        assertEquals(0.5, evalOk("50%").value, 1e-9)
        assertEquals(100.2, evalOk("100+10%×2").value, 1e-9)
    }

    @Test
    fun exactDegTrigSnaps() {
        assertEquals(0.0, evalOk("sin(0)").value, 0.0)
        assertEquals(0.0, evalOk("sin(180)").value, 0.0)
        assertEquals(0.0, evalOk("sin(360)").value, 0.0)
        assertEquals(0.0, evalOk("cos(90)").value, 0.0)
        assertEquals(0.0, evalOk("cos(270)").value, 0.0)
        assertEquals(0.0, evalOk("tan(0)").value, 0.0)
        assertEquals(1.0, evalOk("tan(45)").value, 0.0)
        assertEquals(-1.0, evalOk("tan(135)").value, 0.0)
        evalErr("tan(90)", MathEngine.ERR_UNDEFINED)
        evalErr("tan(270)", MathEngine.ERR_UNDEFINED)
    }

    @Test
    fun scientificFunctionsAndDomains() {
        assertEquals(30.0, evalOk("sin⁻¹(0.5)").value, 1e-9)
        assertEquals(60.0, evalOk("cos⁻¹(0.5)").value, 1e-9)
        assertEquals(45.0, evalOk("tan⁻¹(1)").value, 1e-9)
        assertEquals(2.0, evalOk("log(100)").value, 1e-9)
        assertEquals(1.0, evalOk("ln(e)").value, 1e-9)
        assertEquals(3.0, evalOk("√(9)").value, 1e-9)
        assertEquals(3.0, evalOk("∛(27)").value, 1e-9)
        assertEquals(120.0, evalOk("5!").value, 1e-9)
        assertEquals(1.0, evalOk("0!").value, 1e-9)
        assertEquals(125.0, evalOk("5³").value, 1e-9)
        assertEquals(0.5, evalOk(".5").value, 1e-9)
        assertEquals(120000.0, evalOk("1.2E+5").value, 1e-9)
        assertEquals(0.0003, evalOk("3E-4").value, 1e-12)

        evalErr("", MathEngine.ERR_EMPTY)
        evalErr("5÷0", MathEngine.ERR_DIVIDE_BY_ZERO)
        evalErr("sin⁻¹(2)", MathEngine.ERR_INVALID_DOMAIN)
        evalErr("cos⁻¹(-1.5)", MathEngine.ERR_INVALID_DOMAIN)
        evalErr("log(0)", MathEngine.ERR_INVALID_DOMAIN)
        evalErr("ln(-5)", MathEngine.ERR_INVALID_DOMAIN)
        evalErr("√(-4)", MathEngine.ERR_INVALID_DOMAIN)
        evalErr("(-3)!", MathEngine.ERR_INVALID_DOMAIN)
        evalErr("2.5!", MathEngine.ERR_INVALID_DOMAIN)
        evalErr("171!", MathEngine.ERR_OVERFLOW)
        evalErr("2++", MathEngine.ERR_SYNTAX)
    }

    @Test
    fun floatCleanupAndFormatting() {
        assertEquals("0.3", evalOk("0.1+0.2").formatted)
        assertEquals("1,234.5", evalOk("1234.5", grouping = true).formatted)
        assertEquals("1234.5", evalOk("1234.5", grouping = false).formatted)
        assertEquals("3.14", evalOk("π", precision = PrecisionMode.FIXED_2).formatted)
        assertEquals("3.1416", evalOk("π", precision = PrecisionMode.FIXED_4).formatted)
        assertTrue(evalOk("10^13").formatted.contains("×10^13"))
        assertTrue(evalOk("10^−10").formatted.contains("×10^-10"))
    }

    @Test
    fun livePreviewAndBalancing() {
        assertNull(MathEngine.computeLivePreview("", AngleUnit.DEG, PrecisionMode.AUTO, true))
        assertNull(MathEngine.computeLivePreview("42", AngleUnit.DEG, PrecisionMode.AUTO, true))
        assertEquals("7", MathEngine.computeLivePreview("3+4", AngleUnit.DEG, PrecisionMode.AUTO, true))
        assertEquals("0.5", MathEngine.computeLivePreview("sin(30", AngleUnit.DEG, PrecisionMode.AUTO, true))
        assertEquals("sin(30)", MathEngine.balanceParentheses("sin(30"))
    }

    @Test
    fun inputEditingHelpers() {
        // Backspace deletes full function token
        assertEquals("2+" to false, MathEngine.backspace("2+sin⁻¹(", false))
        assertEquals("" to false, MathEngine.backspace("sin(", false))
        assertEquals("" to false, MathEngine.backspace("42", true))

        // Leading zero prevention
        assertEquals("5" to false, MathEngine.appendDigit("0", "5", false))
        assertEquals("5+7" to false, MathEngine.appendDigit("5+0", "7", false))

        // Decimal guard
        assertEquals("0." to false, MathEngine.appendDecimal("", false))
        assertEquals("12.3" to false, MathEngine.appendDecimal("12.3", false))
        assertEquals("5+0." to false, MathEngine.appendDecimal("5+", false))

        // Consecutive operators & unary minus after ×, ÷, ^
        assertEquals("2^−" to false, MathEngine.appendOperator("2^", "−", false, null))
        assertEquals("5×" to false, MathEngine.appendOperator("5+", "×", false, null))
        assertEquals("−" to false, MathEngine.appendOperator("", "−", false, null))

        // Sign toggle
        assertEquals("−5" to false, MathEngine.toggleSign("5", false, null))
        assertEquals("5" to false, MathEngine.toggleSign("−5", false, null))
        assertEquals("10+(−5)" to false, MathEngine.toggleSign("10+5", false, null))
        assertEquals("10+5" to false, MathEngine.toggleSign("10+(−5)", false, null))
    }
}
