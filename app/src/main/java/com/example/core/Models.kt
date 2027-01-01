package com.example.core

enum class AngleUnit(val label: String) {
    DEG("DEG"),
    RAD("RAD");

    fun toggle(): AngleUnit = if (this == DEG) RAD else DEG
}

enum class PrecisionMode(val label: String, val fixedDecimals: Int?) {
    AUTO("Auto", null),
    FIXED_2("2", 2),
    FIXED_4("4", 4),
    FIXED_6("6", 6),
    FIXED_8("8", 8)
}

enum class AtmosphereTheme(val id: String, val label: String, val isLight: Boolean) {
    MIDNIGHT("midnight", "Midnight", false),
    OBSIDIAN("obsidian", "Obsidian", false),
    FROST("frost", "Frost", true),
    BRONZE("bronze", "Bronze", false);

    companion object {
        fun fromId(id: String?): AtmosphereTheme =
            entries.firstOrNull { it.id == id } ?: MIDNIGHT
    }
}

enum class MainTab {
    CALCULATOR,
    CONVERTER
}

enum class ConverterSubTab(val label: String) {
    UNITS("Units"),
    DISCOUNT("Discount"),
    TIP_SPLIT("Tip & Split")
}

data class HistoryEntry(
    val id: String,
    val expression: String,
    val result: String,
    val numericValue: Double,
    val angleUnit: AngleUnit,
    val timestampMillis: Long
)

data class UserPreferences(
    val theme: AtmosphereTheme = AtmosphereTheme.MIDNIGHT,
    val soundEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val thousandsGrouping: Boolean = true,
    val precision: PrecisionMode = PrecisionMode.AUTO,
    val customWallpaperPath: String? = null
)

sealed class EvalResult {
    data class Success(val value: Double, val formatted: String) : EvalResult()
    data class Error(val message: String) : EvalResult()
}
