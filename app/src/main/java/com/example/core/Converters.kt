package com.example.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToLong

data class UnitDef(
    val symbol: String,
    val label: String,
    val factorToBase: Double
)

enum class UnitCategory(
    val label: String,
    val defaultFrom: String,
    val defaultTo: String,
    val units: List<UnitDef>
) {
    LENGTH(
        label = "Length",
        defaultFrom = "cm",
        defaultTo = "in",
        units = listOf(
            UnitDef("mm", "Millimeter", 0.001),
            UnitDef("cm", "Centimeter", 0.01),
            UnitDef("m", "Meter", 1.0),
            UnitDef("km", "Kilometer", 1000.0),
            UnitDef("in", "Inch", 0.0254),
            UnitDef("ft", "Foot", 0.3048),
            UnitDef("yd", "Yard", 0.9144),
            UnitDef("mi", "Mile", 1609.344),
            UnitDef("nmi", "Nautical mile", 1852.0)
        )
    ),
    MASS(
        label = "Mass",
        defaultFrom = "kg",
        defaultTo = "lb",
        units = listOf(
            UnitDef("mg", "Milligram", 1e-6),
            UnitDef("g", "Gram", 0.001),
            UnitDef("kg", "Kilogram", 1.0),
            UnitDef("t", "Metric ton", 1000.0),
            UnitDef("oz", "Ounce", 0.028349523125),
            UnitDef("lb", "Pound", 0.45359237),
            UnitDef("st", "Stone", 6.35029318)
        )
    ),
    TEMP(
        label = "Temp",
        defaultFrom = "°C",
        defaultTo = "°F",
        units = listOf(
            UnitDef("°C", "Celsius", 1.0),
            UnitDef("°F", "Fahrenheit", 1.0),
            UnitDef("K", "Kelvin", 1.0)
        )
    ),
    AREA(
        label = "Area",
        defaultFrom = "m²",
        defaultTo = "ft²",
        units = listOf(
            UnitDef("mm²", "Square mm", 1e-6),
            UnitDef("cm²", "Square cm", 1e-4),
            UnitDef("m²", "Square meter", 1.0),
            UnitDef("ha", "Hectare", 10000.0),
            UnitDef("km²", "Square km", 1e6),
            UnitDef("in²", "Square inch", 0.00064516),
            UnitDef("ft²", "Square foot", 0.09290304),
            UnitDef("ac", "Acre", 4046.8564224),
            UnitDef("mi²", "Square mile", 2589988.110336)
        )
    ),
    VOLUME(
        label = "Volume",
        defaultFrom = "L",
        defaultTo = "gal",
        units = listOf(
            UnitDef("mL", "Milliliter", 0.001),
            UnitDef("L", "Liter", 1.0),
            UnitDef("m³", "Cubic meter", 1000.0),
            UnitDef("tsp", "US teaspoon", 0.00492892159375),
            UnitDef("tbsp", "US tablespoon", 0.01478676478125),
            UnitDef("fl oz", "US fluid oz", 0.0295735295625),
            UnitDef("cup", "US cup", 0.2365882365),
            UnitDef("pt", "US pint", 0.473176473),
            UnitDef("qt", "US quart", 0.946352946),
            UnitDef("gal", "US gallon", 3.785411784)
        )
    ),
    SPEED(
        label = "Speed",
        defaultFrom = "km/h",
        defaultTo = "mph",
        units = listOf(
            UnitDef("m/s", "Meter/sec", 1.0),
            UnitDef("km/h", "Kilometer/hr", 1.0 / 3.6),
            UnitDef("mph", "Mile/hr", 0.44704),
            UnitDef("kn", "Knot", 0.5144444444444445),
            UnitDef("ft/s", "Foot/sec", 0.3048)
        )
    ),
    DATA(
        label = "Data",
        defaultFrom = "GB",
        defaultTo = "MB",
        units = listOf(
            UnitDef("B", "Byte", 1.0),
            UnitDef("KiB", "Kibibyte", 1024.0),
            UnitDef("MiB", "Mebibyte", 1024.0 * 1024.0),
            UnitDef("GiB", "Gibibyte", 1024.0 * 1024.0 * 1024.0),
            UnitDef("TiB", "Tebibyte", 1024.0 * 1024.0 * 1024.0 * 1024.0),
            UnitDef("KB", "Kilobyte", 1000.0),
            UnitDef("MB", "Megabyte", 1_000_000.0),
            UnitDef("GB", "Gigabyte", 1_000_000_000.0)
        )
    ),
    TIME(
        label = "Time",
        defaultFrom = "h",
        defaultTo = "min",
        units = listOf(
            UnitDef("ms", "Millisecond", 0.001),
            UnitDef("s", "Second", 1.0),
            UnitDef("min", "Minute", 60.0),
            UnitDef("h", "Hour", 3600.0),
            UnitDef("d", "Day", 86400.0),
            UnitDef("wk", "Week", 604800.0),
            UnitDef("yr", "Year", 31536000.0)
        )
    )
}

data class DiscountBreakdown(
    val originalPrice: Double,
    val discountPercent: Double,
    val taxPercent: Double,
    val savings: Double,
    val subtotal: Double,
    val taxAmount: Double,
    val finalTotal: Double
)

data class TipSplitBreakdown(
    val billSubtotal: Double,
    val tipPercent: Double,
    val people: Int,
    val roundUp: Boolean,
    val tipAmount: Double,
    val baseTotal: Double,
    val perPerson: Double,
    val totalBill: Double,
    val roundedUpExtra: Double,
    val tipPerPerson: Double
)

object Converters {

    fun convertUnit(
        category: UnitCategory,
        value: Double,
        fromSymbol: String,
        toSymbol: String
    ): Double {
        if (!value.isFinite()) return 0.0
        if (fromSymbol == toSymbol) return value

        val raw = if (category == UnitCategory.TEMP) {
            val celsius = when (fromSymbol) {
                "°C" -> value
                "°F" -> (value - 32.0) * 5.0 / 9.0
                "K" -> value - 273.15
                else -> value
            }
            when (toSymbol) {
                "°C" -> celsius
                "°F" -> celsius * 9.0 / 5.0 + 32.0
                "K" -> celsius + 273.15
                else -> celsius
            }
        } else {
            val from = category.units.firstOrNull { it.symbol == fromSymbol } ?: return value
            val to = category.units.firstOrNull { it.symbol == toSymbol } ?: return value
            (value * from.factorToBase) / to.factorToBase
        }

        if (raw == 0.0 || abs(raw) < 1e-13) return 0.0
        return try {
            BigDecimal.valueOf(raw)
                .round(MathContext(10, RoundingMode.HALF_UP))
                .toDouble()
        } catch (_: Exception) {
            raw
        }
    }

    fun formatConverterValue(value: Double, grouping: Boolean = true): String {
        if (!value.isFinite()) return "0"
        if (value == 0.0 || abs(value) < 1e-13) return "0"
        val absVal = abs(value)
        if (absVal >= 1e11 || absVal < 1e-7) {
            val sci = "%.6e".format(java.util.Locale.US, value)
            val parts = sci.split('e', 'E')
            val mantissa = parts[0].trimEnd('0').trimEnd('.')
            return "${mantissa}×10^${parts[1].toInt()}"
        }
        val plain = BigDecimal.valueOf(value)
            .round(MathContext(9, RoundingMode.HALF_UP))
            .stripTrailingZeros()
            .toPlainString()
        val normalized = if (plain == "-0") "0" else plain
        return if (grouping) MathEngine.applyThousandsGrouping(normalized) else normalized
    }

    fun roundMoney(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return (value * 100.0).roundToLong() / 100.0
    }

    fun formatMoney(value: Double, grouping: Boolean = true): String {
        val rounded = roundMoney(value)
        val plain = "%.2f".format(java.util.Locale.US, rounded)
        return if (grouping) MathEngine.applyThousandsGrouping(plain) else plain
    }

    fun calculateDiscount(
        price: Double,
        discountPercent: Double,
        taxPercent: Double
    ): DiscountBreakdown {
        val safePrice = if (price.isFinite() && price >= 0.0) price else 0.0
        val safeDiscount = discountPercent.coerceIn(0.0, 90.0)
        val safeTax = taxPercent.coerceIn(0.0, 50.0)

        val savings = roundMoney(safePrice * (safeDiscount / 100.0))
        val subtotal = roundMoney(safePrice - savings)
        val taxAmount = roundMoney(subtotal * (safeTax / 100.0))
        val finalTotal = roundMoney(subtotal + taxAmount)

        return DiscountBreakdown(
            originalPrice = safePrice,
            discountPercent = safeDiscount,
            taxPercent = safeTax,
            savings = savings,
            subtotal = subtotal,
            taxAmount = taxAmount,
            finalTotal = finalTotal
        )
    }

    fun calculateTipSplit(
        billSubtotal: Double,
        tipPercent: Double,
        people: Int,
        roundUp: Boolean
    ): TipSplitBreakdown {
        val safeBill = if (billSubtotal.isFinite() && billSubtotal >= 0.0) billSubtotal else 0.0
        val safeTip = tipPercent.coerceIn(0.0, 100.0)
        val safePeople = people.coerceIn(1, 99)

        val tipAmount = roundMoney(safeBill * (safeTip / 100.0))
        val baseTotal = roundMoney(safeBill + tipAmount)
        val perPerson = if (roundUp) {
            ceil(baseTotal / safePeople.toDouble())
        } else {
            roundMoney(baseTotal / safePeople.toDouble())
        }
        val totalBill = if (roundUp) roundMoney(perPerson * safePeople.toDouble()) else baseTotal
        val roundedUpExtra = roundMoney(totalBill - baseTotal)
        val tipPerPerson = roundMoney((tipAmount + roundedUpExtra) / safePeople.toDouble())

        return TipSplitBreakdown(
            billSubtotal = safeBill,
            tipPercent = safeTip,
            people = safePeople,
            roundUp = roundUp,
            tipAmount = tipAmount,
            baseTotal = baseTotal,
            perPerson = perPerson,
            totalBill = totalBill,
            roundedUpExtra = roundedUpExtra,
            tipPerPerson = tipPerPerson
        )
    }
}
