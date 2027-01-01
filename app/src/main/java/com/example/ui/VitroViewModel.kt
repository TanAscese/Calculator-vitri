package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.FeedbackKind
import com.example.audio.FeedbackManager
import com.example.core.AngleUnit
import com.example.core.AtmosphereTheme
import com.example.core.ConverterSubTab
import com.example.core.Converters
import com.example.core.DiscountBreakdown
import com.example.core.EvalResult
import com.example.core.HistoryEntry
import com.example.core.MainTab
import com.example.core.MathEngine
import com.example.core.PrecisionMode
import com.example.core.TipSplitBreakdown
import com.example.core.UnitCategory
import com.example.core.UserPreferences
import com.example.data.PreferencesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class VitroUiState(
    val activeTab: MainTab = MainTab.CALCULATOR,
    val converterSubTab: ConverterSubTab = ConverterSubTab.UNITS,
    val expression: String = "",
    val lastResultRaw: String? = null,
    val livePreview: String? = null,
    val errorMessage: String? = null,
    val justEvaluated: Boolean = false,
    val memory: Double? = null,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val scientificExpanded: Boolean = false,
    val secondMode: Boolean = false,
    val history: List<HistoryEntry> = emptyList(),
    val historyQuery: String = "",
    val showHistorySheet: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val copiedActive: Boolean = false,
    val flashedKeyId: String? = null,
    val preferences: UserPreferences = UserPreferences(),
    // Units Converter State
    val unitCategory: UnitCategory = UnitCategory.LENGTH,
    val fromUnit: String = UnitCategory.LENGTH.defaultFrom,
    val toUnit: String = UnitCategory.LENGTH.defaultTo,
    val unitInput: String = "100",
    // Discount State
    val discountPriceInput: String = "120",
    val discountPercent: Float = 20f,
    val discountTaxInput: String = "0",
    // Tip & Split State
    val tipBillInput: String = "86",
    val tipPercent: Int = 15,
    val tipPeople: Int = 2,
    val tipRoundUp: Boolean = false
) {
    val convertedUnitValue: Double
        get() = Converters.convertUnit(
            category = unitCategory,
            value = unitInput.replace(",", "").toDoubleOrNull() ?: 0.0,
            fromSymbol = fromUnit,
            toSymbol = toUnit
        )

    val unitRate: Double
        get() = Converters.convertUnit(
            category = unitCategory,
            value = 1.0,
            fromSymbol = fromUnit,
            toSymbol = toUnit
        )

    val discountBreakdown: DiscountBreakdown
        get() = Converters.calculateDiscount(
            price = discountPriceInput.replace(",", "").toDoubleOrNull() ?: 0.0,
            discountPercent = discountPercent.toDouble(),
            taxPercent = discountTaxInput.replace(",", "").toDoubleOrNull() ?: 0.0
        )

    val tipSplitBreakdown: TipSplitBreakdown
        get() = Converters.calculateTipSplit(
            billSubtotal = tipBillInput.replace(",", "").toDoubleOrNull() ?: 0.0,
            tipPercent = tipPercent.toDouble(),
            people = tipPeople,
            roundUp = tipRoundUp
        )

    val filteredHistory: List<HistoryEntry>
        get() {
            val q = historyQuery.trim()
            if (q.isEmpty()) return history
            return history.filter {
                it.expression.contains(q, ignoreCase = true) ||
                    it.result.contains(q, ignoreCase = true)
            }
        }
}

class VitroViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = PreferencesRepository(application.applicationContext)
    private val feedback = FeedbackManager(application.applicationContext)

    private val _uiState = MutableStateFlow(VitroUiState())
    val uiState: StateFlow<VitroUiState> = _uiState.asStateFlow()

    private var copyResetJob: Job? = null
    private var flashJob: Job? = null

    init {
        viewModelScope.launch {
            repo.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    val next = state.copy(preferences = prefs)
                    next.copy(livePreview = computePreview(next))
                }
            }
        }
        viewModelScope.launch {
            repo.historyFlow.collect { history ->
                _uiState.update { it.copy(history = history) }
            }
        }
        viewModelScope.launch {
            repo.memoryFlow.collect { mem ->
                _uiState.update { it.copy(memory = mem) }
            }
        }
        viewModelScope.launch {
            repo.angleUnitFlow.collect { unit ->
                _uiState.update { state ->
                    val next = state.copy(angleUnit = unit)
                    next.copy(livePreview = computePreview(next))
                }
            }
        }
        viewModelScope.launch {
            repo.scientificExpandedFlow.collect { expanded ->
                _uiState.update { it.copy(scientificExpanded = expanded) }
            }
        }
    }

    private fun triggerFeedback(kind: FeedbackKind) {
        val prefs = _uiState.value.preferences
        feedback.trigger(kind, prefs.hapticsEnabled, prefs.soundEnabled)
    }

    fun flashKey(keyId: String) {
        flashJob?.cancel()
        _uiState.update { it.copy(flashedKeyId = keyId) }
        flashJob = viewModelScope.launch {
            delay(130L)
            _uiState.update { if (it.flashedKeyId == keyId) it.copy(flashedKeyId = null) else it }
        }
    }

    private fun computePreview(state: VitroUiState): String? {
        if (state.justEvaluated || state.errorMessage != null) return null
        return MathEngine.computeLivePreview(
            expression = state.expression,
            angleUnit = state.angleUnit,
            precision = state.preferences.precision,
            grouping = state.preferences.thousandsGrouping
        )
    }

    private fun updateExpression(expr: String, justEvaluated: Boolean, lastResultRaw: String? = _uiState.value.lastResultRaw) {
        _uiState.update { state ->
            val next = state.copy(
                expression = expr,
                justEvaluated = justEvaluated,
                lastResultRaw = if (justEvaluated) lastResultRaw else null,
                errorMessage = null
            )
            next.copy(livePreview = computePreview(next))
        }
    }

    // --- Navigation & Dialogs ---

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectConverterSubTab(subTab: ConverterSubTab) {
        _uiState.update { it.copy(converterSubTab = subTab) }
    }

    fun setHistorySheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showHistorySheet = visible) }
    }

    fun setSettingsDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = visible) }
    }

    fun updateHistoryQuery(query: String) {
        _uiState.update { it.copy(historyQuery = query) }
    }

    // --- Calculator Actions ---

    fun onDigit(digit: String) {
        triggerFeedback(FeedbackKind.DIGIT)
        val s = _uiState.value
        val (expr, evaluated) = MathEngine.appendDigit(s.expression, digit, s.justEvaluated)
        updateExpression(expr, evaluated)
    }

    fun onDecimal() {
        triggerFeedback(FeedbackKind.DIGIT)
        val s = _uiState.value
        val (expr, evaluated) = MathEngine.appendDecimal(s.expression, s.justEvaluated)
        updateExpression(expr, evaluated)
    }

    fun onOperator(op: String) {
        triggerFeedback(FeedbackKind.OPERATOR)
        val s = _uiState.value
        val (expr, evaluated) = MathEngine.appendOperator(
            expr = s.expression,
            op = op,
            justEvaluated = s.justEvaluated,
            lastResultRaw = s.lastResultRaw
        )
        updateExpression(expr, evaluated)
    }

    fun onPercent() {
        triggerFeedback(FeedbackKind.OPERATOR)
        val s = _uiState.value
        val (expr, evaluated) = MathEngine.appendPostfix(s.expression, "%", s.justEvaluated, s.lastResultRaw)
        updateExpression(expr, evaluated)
    }

    fun onPostfix(postfix: String) {
        triggerFeedback(FeedbackKind.SCIENTIFIC)
        val s = _uiState.value
        val (expr, evaluated) = MathEngine.appendPostfix(s.expression, postfix, s.justEvaluated, s.lastResultRaw)
        updateExpression(expr, evaluated)
    }

    fun onConstant(constant: String) {
        triggerFeedback(FeedbackKind.SCIENTIFIC)
        val s = _uiState.value
        val (expr, evaluated) = MathEngine.appendConstant(s.expression, constant, s.justEvaluated)
        updateExpression(expr, evaluated)
    }

    fun onFunction(prefix: String) {
        triggerFeedback(FeedbackKind.SCIENTIFIC)
        val s = _uiState.value
        val (expr, evaluated) = MathEngine.appendFunction(s.expression, prefix, s.justEvaluated)
        updateExpression(expr, evaluated)
    }

    fun onParen(paren: String) {
        triggerFeedback(FeedbackKind.SCIENTIFIC)
        val s = _uiState.value
        val expr = if (s.justEvaluated && paren == "(") "(" else s.expression + paren
        updateExpression(expr, false)
    }

    fun onToggleSign() {
        triggerFeedback(FeedbackKind.SCIENTIFIC)
        val s = _uiState.value
        val (expr, evaluated) = MathEngine.toggleSign(s.expression, s.justEvaluated, s.lastResultRaw)
        updateExpression(expr, evaluated)
    }

    fun onClear() {
        triggerFeedback(FeedbackKind.CLEAR)
        _uiState.update {
            it.copy(
                expression = "",
                lastResultRaw = null,
                livePreview = null,
                errorMessage = null,
                justEvaluated = false
            )
        }
    }

    fun onBackspace() {
        triggerFeedback(FeedbackKind.CLEAR)
        val s = _uiState.value
        val (expr, evaluated) = MathEngine.backspace(s.expression, s.justEvaluated)
        updateExpression(expr, evaluated)
    }

    fun onEquals() {
        triggerFeedback(FeedbackKind.EQUALS)
        val s = _uiState.value
        val exprRaw = s.expression.trim()
        if (exprRaw.isEmpty()) return

        val balanced = MathEngine.balanceParentheses(exprRaw)
        when (
            val result = MathEngine.evaluate(
                expression = balanced,
                angleUnit = s.angleUnit,
                precision = s.preferences.precision,
                grouping = s.preferences.thousandsGrouping
            )
        ) {
            is EvalResult.Success -> {
                val rawNumeric = MathEngine.formatRawNumeric(result.value)
                val entry = HistoryEntry(
                    id = UUID.randomUUID().toString(),
                    expression = balanced,
                    result = result.formatted,
                    numericValue = result.value,
                    angleUnit = s.angleUnit,
                    timestampMillis = System.currentTimeMillis()
                )
                val existing = s.history
                val isDuplicateTop = existing.firstOrNull()?.let {
                    it.expression == entry.expression && it.result == entry.result
                } ?: false
                val updatedHistory = if (isDuplicateTop) {
                    existing
                } else {
                    (listOf(entry) + existing).take(PreferencesRepository.MAX_HISTORY_ENTRIES)
                }

                _uiState.update {
                    it.copy(
                        expression = result.formatted,
                        lastResultRaw = rawNumeric,
                        livePreview = null,
                        errorMessage = null,
                        justEvaluated = true,
                        history = updatedHistory
                    )
                }
                if (!isDuplicateTop) {
                    viewModelScope.launch { repo.setHistory(updatedHistory) }
                }
            }

            is EvalResult.Error -> {
                if (result.message != MathEngine.ERR_EMPTY) {
                    _uiState.update {
                        it.copy(
                            livePreview = null,
                            errorMessage = result.message,
                            justEvaluated = false
                        )
                    }
                }
            }
        }
    }

    fun toggleScientific() {
        triggerFeedback(FeedbackKind.SCIENTIFIC)
        val next = !_uiState.value.scientificExpanded
        _uiState.update { it.copy(scientificExpanded = next) }
        viewModelScope.launch { repo.setScientificExpanded(next) }
    }

    fun toggleSecondMode() {
        triggerFeedback(FeedbackKind.SCIENTIFIC)
        _uiState.update { it.copy(secondMode = !it.secondMode) }
    }

    fun toggleAngleUnit() {
        triggerFeedback(FeedbackKind.SCIENTIFIC)
        val next = _uiState.value.angleUnit.toggle()
        _uiState.update { state ->
            val updated = state.copy(angleUnit = next)
            updated.copy(livePreview = computePreview(updated))
        }
        viewModelScope.launch { repo.setAngleUnit(next) }
    }

    // --- Memory ---

    private fun currentNumericValue(): Double? {
        val s = _uiState.value
        val candidate = if (s.expression.isBlank()) return null else MathEngine.balanceParentheses(s.expression)
        return when (val r = MathEngine.evaluate(candidate, s.angleUnit)) {
            is EvalResult.Success -> r.value
            is EvalResult.Error -> null
        }
    }

    fun onMemoryClear() {
        triggerFeedback(FeedbackKind.CLEAR)
        _uiState.update { it.copy(memory = null) }
        viewModelScope.launch { repo.setMemory(null) }
    }

    fun onMemoryRecall() {
        val mem = _uiState.value.memory ?: return
        triggerFeedback(FeedbackKind.SCIENTIFIC)
        val formatted = MathEngine.formatNumber(
            mem,
            _uiState.value.preferences.precision,
            _uiState.value.preferences.thousandsGrouping
        )
        val raw = MathEngine.formatRawNumeric(mem)
        val s = _uiState.value
        if (s.expression.isEmpty() || s.justEvaluated) {
            updateExpression(formatted, justEvaluated = true, lastResultRaw = raw)
        } else {
            val rawForInsert = raw.replace('-', '−')
            updateExpression(s.expression + rawForInsert, justEvaluated = false)
        }
    }

    fun onMemoryAdd() {
        val v = currentNumericValue() ?: return
        triggerFeedback(FeedbackKind.SCIENTIFIC)
        val next = MathEngine.cleanFloat((_uiState.value.memory ?: 0.0) + v)
        _uiState.update { it.copy(memory = next) }
        viewModelScope.launch { repo.setMemory(next) }
    }

    fun onMemorySubtract() {
        val v = currentNumericValue() ?: return
        triggerFeedback(FeedbackKind.SCIENTIFIC)
        val next = MathEngine.cleanFloat((_uiState.value.memory ?: 0.0) - v)
        _uiState.update { it.copy(memory = next) }
        viewModelScope.launch { repo.setMemory(next) }
    }

    // --- Copy Feedback ---

    fun markCopied() {
        copyResetJob?.cancel()
        _uiState.update { it.copy(copiedActive = true) }
        copyResetJob = viewModelScope.launch {
            delay(1500L)
            _uiState.update { it.copy(copiedActive = false) }
        }
    }

    fun textToCopy(): String {
        val s = _uiState.value
        return if (s.justEvaluated && s.errorMessage == null) s.expression else s.expression.ifEmpty { "0" }
    }

    // --- History Actions ---

    fun recallHistoryValue(entry: HistoryEntry) {
        triggerFeedback(FeedbackKind.DIGIT)
        val raw = MathEngine.formatRawNumeric(entry.numericValue)
        val formatted = MathEngine.formatNumber(
            entry.numericValue,
            _uiState.value.preferences.precision,
            _uiState.value.preferences.thousandsGrouping
        )
        _uiState.update {
            it.copy(
                expression = formatted,
                lastResultRaw = raw,
                livePreview = null,
                errorMessage = null,
                justEvaluated = true,
                showHistorySheet = false,
                activeTab = MainTab.CALCULATOR
            )
        }
    }

    fun recallHistoryExpression(entry: HistoryEntry) {
        triggerFeedback(FeedbackKind.DIGIT)
        _uiState.update {
            val next = it.copy(
                expression = entry.expression,
                lastResultRaw = null,
                errorMessage = null,
                justEvaluated = false,
                showHistorySheet = false,
                activeTab = MainTab.CALCULATOR
            )
            next.copy(livePreview = computePreview(next))
        }
    }

    fun deleteHistoryEntry(id: String) {
        triggerFeedback(FeedbackKind.CLEAR)
        val updated = _uiState.value.history.filterNot { it.id == id }
        _uiState.update { it.copy(history = updated) }
        viewModelScope.launch { repo.setHistory(updated) }
    }

    fun clearAllHistory() {
        triggerFeedback(FeedbackKind.CLEAR)
        _uiState.update { it.copy(history = emptyList(), historyQuery = "") }
        viewModelScope.launch { repo.setHistory(emptyList()) }
    }

    // --- Converter Actions ---

    fun selectUnitCategory(category: UnitCategory) {
        triggerFeedback(FeedbackKind.DIGIT)
        _uiState.update {
            it.copy(
                unitCategory = category,
                fromUnit = category.defaultFrom,
                toUnit = category.defaultTo
            )
        }
    }

    fun selectFromUnit(symbol: String) {
        _uiState.update { it.copy(fromUnit = symbol) }
    }

    fun selectToUnit(symbol: String) {
        _uiState.update { it.copy(toUnit = symbol) }
    }

    fun swapUnits() {
        triggerFeedback(FeedbackKind.OPERATOR)
        _uiState.update { it.copy(fromUnit = it.toUnit, toUnit = it.fromUnit) }
    }

    fun updateUnitInput(value: String) {
        val sanitized = value.filter { it.isDigit() || it == '.' || it == '-' }
        _uiState.update { it.copy(unitInput = sanitized) }
    }

    fun updateDiscountPrice(value: String) {
        val sanitized = value.filter { it.isDigit() || it == '.' }
        _uiState.update { it.copy(discountPriceInput = sanitized) }
    }

    fun updateDiscountPercent(percent: Float) {
        _uiState.update { it.copy(discountPercent = percent.coerceIn(0f, 90f)) }
    }

    fun updateDiscountTax(value: String) {
        val sanitized = value.filter { it.isDigit() || it == '.' }
        val num = sanitized.toDoubleOrNull()
        val clamped = if (num != null && num > 50.0) "50" else sanitized
        _uiState.update { it.copy(discountTaxInput = clamped) }
    }

    fun updateTipBill(value: String) {
        val sanitized = value.filter { it.isDigit() || it == '.' }
        _uiState.update { it.copy(tipBillInput = sanitized) }
    }

    fun updateTipPercent(percent: Int) {
        triggerFeedback(FeedbackKind.DIGIT)
        _uiState.update { it.copy(tipPercent = percent.coerceIn(0, 100)) }
    }

    fun stepTipPeople(delta: Int) {
        triggerFeedback(FeedbackKind.DIGIT)
        _uiState.update { it.copy(tipPeople = (it.tipPeople + delta).coerceIn(1, 99)) }
    }

    fun toggleTipRoundUp() {
        triggerFeedback(FeedbackKind.DIGIT)
        _uiState.update { it.copy(tipRoundUp = !it.tipRoundUp) }
    }

    fun sendToCalculator(value: Double) {
        triggerFeedback(FeedbackKind.EQUALS)
        val raw = MathEngine.formatRawNumeric(value)
        val formatted = MathEngine.formatNumber(
            value,
            _uiState.value.preferences.precision,
            _uiState.value.preferences.thousandsGrouping
        )
        _uiState.update {
            it.copy(
                expression = formatted,
                lastResultRaw = raw,
                livePreview = null,
                errorMessage = null,
                justEvaluated = true,
                activeTab = MainTab.CALCULATOR
            )
        }
    }

    // --- Settings / Preferences ---

    fun setTheme(theme: AtmosphereTheme) {
        triggerFeedback(FeedbackKind.DIGIT)
        viewModelScope.launch { repo.setTheme(theme) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setSoundEnabled(enabled) }
        if (enabled) feedback.trigger(FeedbackKind.DIGIT, hapticsEnabled = false, soundEnabled = true)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setHapticsEnabled(enabled) }
        if (enabled) feedback.trigger(FeedbackKind.DIGIT, hapticsEnabled = true, soundEnabled = false)
    }

    fun setThousandsGrouping(enabled: Boolean) {
        triggerFeedback(FeedbackKind.DIGIT)
        viewModelScope.launch { repo.setThousandsGrouping(enabled) }
    }

    fun setPrecision(mode: PrecisionMode) {
        triggerFeedback(FeedbackKind.DIGIT)
        viewModelScope.launch { repo.setPrecision(mode) }
    }

    fun setCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            repo.saveCustomWallpaper(uri)
        }
    }

    fun resetWallpaper() {
        triggerFeedback(FeedbackKind.CLEAR)
        viewModelScope.launch {
            repo.resetWallpaper()
        }
    }
}
