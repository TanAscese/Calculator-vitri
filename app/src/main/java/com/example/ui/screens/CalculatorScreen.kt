package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.MathEngine
import com.example.ui.VitroUiState
import com.example.ui.VitroViewModel
import com.example.ui.components.GlassKeyButton
import com.example.ui.components.OperatorGlyph
import com.example.ui.components.ScientificExpandVectorIcon
import com.example.ui.glass.GlassVariant
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun CalculatorScreen(
    state: VitroUiState,
    viewModel: VitroViewModel,
    isWideLayout: Boolean,
    rootSizePx: IntSize,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    val keyHeight by animateDpAsState(
        targetValue = when {
            state.scientificExpanded && isWideLayout -> 54.dp
            state.scientificExpanded -> 48.dp
            isWideLayout -> 68.dp
            else -> 62.dp
        },
        animationSpec = tween(220),
        label = "keypad_key_height"
    )
    val gridGap by animateDpAsState(
        targetValue = when {
            state.scientificExpanded && isWideLayout -> 10.dp
            state.scientificExpanded -> 8.dp
            isWideLayout -> 14.dp
            else -> 12.dp
        },
        animationSpec = tween(220),
        label = "keypad_grid_gap"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(
                start = if (isWideLayout) 0.dp else 16.dp,
                end = if (isWideLayout) 0.dp else 16.dp,
                top = 4.dp,
                bottom = 12.dp
            )
    ) {
        // Open Display Zone (no box/card around display!)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(
                    start = 4.dp,
                    end = 4.dp,
                    top = 8.dp,
                    bottom = if (isWideLayout) 24.dp else 16.dp
                ),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End
        ) {
            // 1. Floating Recent History Tape (up to 3 most recent, oldest top -> newest bottom)
            val recentTape = state.history.take(3).reversed()
            if (recentTape.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    recentTape.forEachIndexed { idx, entry ->
                        val opacity = when (recentTape.size) {
                            1 -> 0.70f
                            2 -> if (idx == 0) 0.50f else 0.75f
                            else -> when (idx) {
                                0 -> 0.35f
                                1 -> 0.50f
                                else -> 0.75f
                            }
                        }
                        Text(
                            text = "${entry.expression} = ${entry.result}",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = if (isWideLayout) 16.sp else 15.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier
                                .alpha(opacity)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true, color = palette.accent.copy(alpha = 0.2f)),
                                    onClick = { viewModel.recallHistoryValue(entry) }
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (!isWideLayout) {
                        Text(
                            text = stringResource(R.string.history_view_full),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            color = palette.textSecondary.copy(alpha = 0.60f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { viewModel.setHistorySheetVisible(true) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("view_full_history_link")
                        )
                    }
                }
            }

            // 2. Meta & Copy Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 24.dp)
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val mem = state.memory
                    if (mem != null) {
                        val formattedMem = MathEngine.formatNumber(
                            mem,
                            state.preferences.precision,
                            state.preferences.thousandsGrouping
                        )
                        Text(
                            text = "M $formattedMem",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = palette.accentText,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier.testTag("memory_badge")
                        )
                    }
                    if (state.justEvaluated && state.errorMessage == null) {
                        Text(
                            text = stringResource(R.string.meta_result),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = palette.textSecondary.copy(alpha = 0.70f)
                        )
                    }
                }

                if (state.expression.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                onClick = {
                                    clipboard.setText(AnnotatedString(viewModel.textToCopy()))
                                    viewModel.markCopied()
                                }
                            )
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("copy_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (state.copiedActive) Icons.Filled.Check else Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_value),
                            tint = if (state.copiedActive) palette.accentText else palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(
                                if (state.copiedActive) R.string.meta_copied else R.string.meta_copy
                            ),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = if (state.copiedActive) palette.accentText else palette.textSecondary
                        )
                    }
                }
            }

            // 3. Active Expression Display (horizontally scrollable, auto-scrolls right)
            val displayStr = state.expression.ifEmpty { "0" }
            val fontSizeSp = when {
                displayStr.length <= 12 -> if (isWideLayout) 69.sp else 46.sp
                displayStr.length <= 18 -> if (isWideLayout) 53.sp else 36.sp
                else -> if (isWideLayout) 42.sp else 28.sp
            }
            val exprScroll = rememberScrollState()
            LaunchedEffect(displayStr) {
                exprScroll.scrollTo(exprScroll.maxValue)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(exprScroll),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = displayStr,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = fontSizeSp,
                    lineHeight = fontSizeSp * 1.08f,
                    letterSpacing = fontSizeSp * -0.02f,
                    color = palette.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.End,
                    style = TextStyle(
                        fontFeatureSettings = "tnum",
                        shadow = if (palette.displayTextShadow.alpha > 0f) {
                            Shadow(
                                color = palette.displayTextShadow,
                                offset = Offset(0f, 4f),
                                blurRadius = 18f
                            )
                        } else null
                    ),
                    modifier = Modifier.testTag("expression_display")
                )
            }

            // 4. Live Preview / Error Row
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 30.dp)
                    .padding(top = 6.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (state.errorMessage != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("error_display")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = stringResource(R.string.cd_error_icon),
                            tint = palette.errorText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = state.errorMessage,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = palette.errorText
                        )
                    }
                } else if (!state.livePreview.isNullOrEmpty()) {
                    Text(
                        text = "= ${state.livePreview}",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 24.sp,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.testTag("live_preview")
                    )
                }
            }
        }

        // Fading Hairline Divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .padding(bottom = 12.dp)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.5f to palette.divider,
                            1.0f to Color.Transparent
                        )
                    )
                )
        )

        // Memory + Scientific Deck (AnimatedVisibility when expanded)
        AnimatedVisibility(
            visible = state.scientificExpanded,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MemoryAndEulerRow(
                    memoryEnabled = state.memory != null,
                    rootSizePx = rootSizePx,
                    onMC = viewModel::onMemoryClear,
                    onMR = viewModel::onMemoryRecall,
                    onMPlus = viewModel::onMemoryAdd,
                    onMMinus = viewModel::onMemorySubtract,
                    onEuler = { viewModel.onConstant("e") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                ScientificDeck(
                    secondMode = state.secondMode,
                    angleUnitLabel = state.angleUnit.label,
                    isWideLayout = isWideLayout,
                    rootSizePx = rootSizePx,
                    onToggleSecond = viewModel::toggleSecondMode,
                    onToggleAngle = viewModel::toggleAngleUnit,
                    onFunc = viewModel::onFunction,
                    onParen = viewModel::onParen,
                    onPostfix = viewModel::onPostfix,
                    onOperator = viewModel::onOperator,
                    onConstant = viewModel::onConstant,
                    onToggleSign = viewModel::onToggleSign
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Primary 4×5 Keypad
        PrimaryKeypad(
            scientificExpanded = state.scientificExpanded,
            keyHeight = keyHeight,
            gridGap = gridGap,
            flashedKeyId = state.flashedKeyId,
            rootSizePx = rootSizePx,
            viewModel = viewModel
        )
    }
}

@Composable
private fun MemoryAndEulerRow(
    memoryEnabled: Boolean,
    rootSizePx: IntSize,
    onMC: () -> Unit,
    onMR: () -> Unit,
    onMPlus: () -> Unit,
    onMMinus: () -> Unit,
    onEuler: () -> Unit
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val items = listOf(
            Triple("MC", memoryEnabled, onMC),
            Triple("MR", memoryEnabled, onMR),
            Triple("M+", true, onMPlus),
            Triple("M−", true, onMMinus),
            Triple("e", true, onEuler)
        )
        items.forEach { (label, enabled, action) ->
            GlassKeyButton(
                onClick = action,
                variant = GlassVariant.SOFT_WELL,
                cornerRadiusDp = 12.dp,
                enabled = enabled,
                rootSizePx = rootSizePx,
                testTag = "mem_${label.lowercase()}",
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
            ) {
                Text(
                    text = label,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = if (label == "e") palette.accentText else palette.textPrimary
                )
            }
        }
    }
}

@Composable
private fun ScientificDeck(
    secondMode: Boolean,
    angleUnitLabel: String,
    isWideLayout: Boolean,
    rootSizePx: IntSize,
    onToggleSecond: () -> Unit,
    onToggleAngle: () -> Unit,
    onFunc: (String) -> Unit,
    onParen: (String) -> Unit,
    onPostfix: (String) -> Unit,
    onOperator: (String) -> Unit,
    onConstant: (String) -> Unit,
    onToggleSign: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val btnHeight = if (isWideLayout) 44.dp else 40.dp
    val fontSize = if (isWideLayout) 14.sp else 13.sp

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SciKey(
                label = "2nd",
                active = secondMode,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_2nd",
                modifier = Modifier.weight(1f),
                onClick = onToggleSecond
            )
            SciKey(
                label = angleUnitLabel,
                active = false,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_angle",
                textColor = palette.accentText,
                modifier = Modifier.weight(1f),
                onClick = onToggleAngle
            )
            SciKey(
                label = if (secondMode) "sin⁻¹" else "sin",
                active = false,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_sin",
                modifier = Modifier.weight(1f),
                onClick = { onFunc(if (secondMode) "sin⁻¹(" else "sin(") }
            )
            SciKey(
                label = if (secondMode) "cos⁻¹" else "cos",
                active = false,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_cos",
                modifier = Modifier.weight(1f),
                onClick = { onFunc(if (secondMode) "cos⁻¹(" else "cos(") }
            )
            SciKey(
                label = if (secondMode) "tan⁻¹" else "tan",
                active = false,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_tan",
                modifier = Modifier.weight(1f),
                onClick = { onFunc(if (secondMode) "tan⁻¹(" else "tan(") }
            )
        }
        // Row 2
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SciKey(
                label = if (secondMode) "10ˣ" else "log",
                active = false,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_log",
                modifier = Modifier.weight(1f),
                onClick = { if (secondMode) onFunc("10^(") else onFunc("log(") }
            )
            SciKey(
                label = if (secondMode) "eˣ" else "ln",
                active = false,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_ln",
                modifier = Modifier.weight(1f),
                onClick = { if (secondMode) onFunc("e^(") else onFunc("ln(") }
            )
            SciKey(
                label = "(",
                active = false,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_lparen",
                modifier = Modifier.weight(1f),
                onClick = { onParen("(") }
            )
            SciKey(
                label = ")",
                active = false,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_rparen",
                modifier = Modifier.weight(1f),
                onClick = { onParen(")") }
            )
            SciKey(
                label = if (secondMode) "∛" else "√",
                active = false,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_root",
                modifier = Modifier.weight(1f),
                onClick = { onFunc(if (secondMode) "∛(" else "√(") }
            )
        }
        // Row 3
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SciKey(
                label = if (secondMode) "x³" else "x²",
                active = false,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_pow2",
                modifier = Modifier.weight(1f),
                onClick = { onPostfix(if (secondMode) "³" else "²") }
            )
            SciKey(
                label = "xʸ",
                active = false,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_powy",
                modifier = Modifier.weight(1f),
                onClick = { onOperator("^") }
            )
            SciKey(
                label = "x!",
                active = false,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_fact",
                modifier = Modifier.weight(1f),
                onClick = { onPostfix("!") }
            )
            SciKey(
                label = "π",
                active = false,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_pi",
                modifier = Modifier.weight(1f),
                onClick = { onConstant("π") }
            )
            SciKey(
                label = "+/−",
                active = false,
                fontSize = fontSize,
                height = btnHeight,
                rootSizePx = rootSizePx,
                testTag = "sci_sign",
                modifier = Modifier.weight(1f),
                onClick = onToggleSign
            )
        }
    }
}

@Composable
private fun SciKey(
    label: String,
    active: Boolean,
    fontSize: androidx.compose.ui.unit.TextUnit,
    height: Dp,
    rootSizePx: IntSize,
    testTag: String,
    modifier: Modifier = Modifier,
    textColor: Color? = null,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    GlassKeyButton(
        onClick = onClick,
        variant = if (active) GlassVariant.ACTIVE_PILL else GlassVariant.FN_KEY,
        cornerRadiusDp = 18.dp,
        rootSizePx = rootSizePx,
        testTag = testTag,
        modifier = modifier.height(height)
    ) {
        Text(
            text = label,
            fontFamily = OutfitFontFamily,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = fontSize,
            color = textColor ?: if (active) palette.accentText else palette.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun PrimaryKeypad(
    scientificExpanded: Boolean,
    keyHeight: Dp,
    gridGap: Dp,
    flashedKeyId: String?,
    rootSizePx: IntSize,
    viewModel: VitroViewModel
) {
    val palette = LocalGlassPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(tween(220)),
        verticalArrangement = Arrangement.spacedBy(gridGap)
    ) {
        // Row 1: C | Backspace | % | ÷
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gridGap)) {
            GlassKeyButton(
                onClick = viewModel::onClear,
                variant = GlassVariant.FN_KEY,
                externalPressed = flashedKeyId == "C",
                rootSizePx = rootSizePx,
                testTag = "key_clear",
                modifier = Modifier.weight(1f).height(keyHeight)
            ) {
                Text(
                    text = "C",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 24.sp,
                    color = palette.accentText
                )
            }
            GlassKeyButton(
                onClick = viewModel::onBackspace,
                variant = GlassVariant.FN_KEY,
                externalPressed = flashedKeyId == "BACK",
                rootSizePx = rootSizePx,
                contentDescriptionText = stringResource(R.string.cd_backspace),
                testTag = "key_backspace",
                modifier = Modifier.weight(1f).height(keyHeight)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = null,
                    tint = palette.accentText,
                    modifier = Modifier.size(22.dp)
                )
            }
            GlassKeyButton(
                onClick = viewModel::onPercent,
                variant = GlassVariant.FN_KEY,
                externalPressed = flashedKeyId == "%",
                rootSizePx = rootSizePx,
                contentDescriptionText = stringResource(R.string.cd_percent),
                testTag = "key_percent",
                modifier = Modifier.weight(1f).height(keyHeight)
            ) {
                OperatorGlyph(symbol = "%", tint = palette.accentText)
            }
            GlassKeyButton(
                onClick = { viewModel.onOperator("÷") },
                variant = GlassVariant.OP_KEY,
                externalPressed = flashedKeyId == "÷",
                rootSizePx = rootSizePx,
                contentDescriptionText = "Divide",
                testTag = "key_divide",
                modifier = Modifier.weight(1f).height(keyHeight)
            ) {
                OperatorGlyph(symbol = "÷", tint = palette.accentText)
            }
        }

        // Rows 2–4: digits + operators
        val digitRows = listOf(
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+")
        )
        digitRows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gridGap)) {
                row.forEach { key ->
                    val isOp = key == "×" || key == "−" || key == "+"
                    GlassKeyButton(
                        onClick = { if (isOp) viewModel.onOperator(key) else viewModel.onDigit(key) },
                        variant = if (isOp) GlassVariant.OP_KEY else GlassVariant.KEY,
                        externalPressed = flashedKeyId == key,
                        rootSizePx = rootSizePx,
                        contentDescriptionText = key,
                        testTag = "key_$key",
                        modifier = Modifier.weight(1f).height(keyHeight)
                    ) {
                        if (isOp) {
                            OperatorGlyph(symbol = key, tint = palette.accentText)
                        } else {
                            Text(
                                text = key,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 28.sp,
                                color = palette.textPrimary,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }
        }

        // Row 5: Sci Toggle | 0 | . | =
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gridGap)) {
            GlassKeyButton(
                onClick = viewModel::toggleScientific,
                variant = if (scientificExpanded) GlassVariant.ACTIVE_PILL else GlassVariant.FN_KEY,
                rootSizePx = rootSizePx,
                contentDescriptionText = stringResource(R.string.cd_toggle_scientific),
                testTag = "key_sci_toggle",
                modifier = Modifier.weight(1f).height(keyHeight)
            ) {
                AnimatedContent(
                    targetState = scientificExpanded,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                    label = "sci_toggle_icon"
                ) { expanded ->
                    if (expanded) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = palette.accentText,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        ScientificExpandVectorIcon(tint = palette.accentText)
                    }
                }
            }
            GlassKeyButton(
                onClick = { viewModel.onDigit("0") },
                variant = GlassVariant.KEY,
                externalPressed = flashedKeyId == "0",
                rootSizePx = rootSizePx,
                testTag = "key_0",
                modifier = Modifier.weight(1f).height(keyHeight)
            ) {
                Text(
                    text = "0",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 28.sp,
                    color = palette.textPrimary,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
            GlassKeyButton(
                onClick = viewModel::onDecimal,
                variant = GlassVariant.KEY,
                externalPressed = flashedKeyId == ".",
                rootSizePx = rootSizePx,
                testTag = "key_decimal",
                modifier = Modifier.weight(1f).height(keyHeight)
            ) {
                Text(
                    text = ".",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 32.sp,
                    color = palette.textPrimary
                )
            }
            GlassKeyButton(
                onClick = viewModel::onEquals,
                variant = GlassVariant.EQUALS,
                externalPressed = flashedKeyId == "=",
                rootSizePx = rootSizePx,
                contentDescriptionText = "Equals",
                testTag = "key_equals",
                modifier = Modifier.weight(1f).height(keyHeight)
            ) {
                OperatorGlyph(symbol = "=", tint = palette.equalsText)
            }
        }
    }
}
