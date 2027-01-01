package com.example

import com.example.core.Converters
import com.example.core.UnitCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConvertersTest {

    @Test
    fun lengthConversion() {
        val inches = Converters.convertUnit(UnitCategory.LENGTH, 100.0, "cm", "in")
        assertEquals(39.37007874, inches, 1e-6)
        val meters = Converters.convertUnit(UnitCategory.LENGTH, 1.0, "km", "m")
        assertEquals(1000.0, meters, 1e-9)
    }

    @Test
    fun massConversion() {
        val lbs = Converters.convertUnit(UnitCategory.MASS, 1.0, "kg", "lb")
        assertEquals(2.204622622, lbs, 1e-6)
    }

    @Test
    fun temperatureConversion() {
        assertEquals(212.0, Converters.convertUnit(UnitCategory.TEMP, 100.0, "°C", "°F"), 1e-6)
        assertEquals(0.0, Converters.convertUnit(UnitCategory.TEMP, 32.0, "°F", "°C"), 1e-6)
        assertEquals(273.15, Converters.convertUnit(UnitCategory.TEMP, 0.0, "°C", "K"), 1e-6)
        assertEquals(0.0, Converters.convertUnit(UnitCategory.TEMP, 273.15, "K", "°C"), 1e-6)
    }

    @Test
    fun dataAreaVolumeSpeedTimeConversions() {
        assertEquals(1000.0, Converters.convertUnit(UnitCategory.DATA, 1.0, "GB", "MB"), 1e-6)
        assertEquals(1024.0, Converters.convertUnit(UnitCategory.DATA, 1.0, "GiB", "MiB"), 1e-6)
        assertEquals(60.0, Converters.convertUnit(UnitCategory.TIME, 1.0, "h", "min"), 1e-6)
        assertEquals(10.76391042, Converters.convertUnit(UnitCategory.AREA, 1.0, "m²", "ft²"), 1e-5)
        assertEquals(1.0, Converters.convertUnit(UnitCategory.VOLUME, 3.785411784, "L", "gal"), 1e-6)
        assertEquals(62.13711922, Converters.convertUnit(UnitCategory.SPEED, 100.0, "km/h", "mph"), 1e-5)
    }

    @Test
    fun converterFormatting() {
        assertEquals("1,000", Converters.formatConverterValue(1000.0, true))
        assertEquals("1000", Converters.formatConverterValue(1000.0, false))
        assertTrue(Converters.formatConverterValue(2e12).contains("×10^12"))
        assertTrue(Converters.formatConverterValue(3e-9).contains("×10^-9"))
    }

    @Test
    fun discountCalculation() {
        val d = Converters.calculateDiscount(price = 120.0, discountPercent = 20.0, taxPercent = 10.0)
        assertEquals(24.0, d.savings, 1e-9)
        assertEquals(96.0, d.subtotal, 1e-9)
        assertEquals(9.6, d.taxAmount, 1e-9)
        assertEquals(105.6, d.finalTotal, 1e-9)
    }

    @Test
    fun tipSplitCalculation() {
        val standard = Converters.calculateTipSplit(
            billSubtotal = 86.0,
            tipPercent = 15.0,
            people = 2,
            roundUp = false
        )
        assertEquals(12.90, standard.tipAmount, 1e-9)
        assertEquals(98.90, standard.baseTotal, 1e-9)
        assertEquals(49.45, standard.perPerson, 1e-9)
        assertEquals(98.90, standard.totalBill, 1e-9)
        assertEquals(0.0, standard.roundedUpExtra, 1e-9)

        val rounded = Converters.calculateTipSplit(
            billSubtotal = 86.0,
            tipPercent = 15.0,
            people = 2,
            roundUp = true
        )
        assertEquals(50.0, rounded.perPerson, 1e-9)
        assertEquals(100.0, rounded.totalBill, 1e-9)
        assertEquals(1.10, rounded.roundedUpExtra, 1e-9)
        assertEquals(7.0, rounded.tipPerPerson, 1e-9)
    }
}
