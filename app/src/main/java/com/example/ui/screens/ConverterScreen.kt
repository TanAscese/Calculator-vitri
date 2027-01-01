package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.ConverterSubTab
import com.example.core.Converters
import com.example.core.UnitCategory
import com.example.core.UnitDef
import com.example.ui.VitroUiState
import com.example.ui.VitroViewModel
import com.example.ui.components.GlassKeyButton
import com.example.ui.components.GlassToggleSwitch
import com.example.ui.glass.GlassVariant
import com.example.ui.glass.liquidGlass
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun ConverterScreen(
    state: VitroUiState,
    viewModel: VitroViewModel,
    isWideLayout: Boolean,
    rootSizePx: IntSize,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val panelMaxWidth = if (isWideLayout) 672.dp else 576.dp
    val panelPadding = if (isWideLayout) 24.dp else 20.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = panelMaxWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .liquidGlass(
                    shape = RoundedCornerShape(28.dp),
                    variant = GlassVariant.PANEL,
                    cornerRadiusDp = 28.dp,
                    rootSizePx = rootSizePx
                )
                .padding(panelPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top 3-tab segmented switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = RoundedCornerShape(12.dp),
                        variant = GlassVariant.SOFT_WELL,
                        cornerRadiusDp = 12.dp,
                        elevationDp = 0.dp,
                        rootSizePx = rootSizePx
                    )
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ConverterSubTab.entries.forEach { tab ->
                    val selected = state.converterSubTab == tab
                    val shape = RoundedCornerShape(9.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 38.dp)
                            .let { mod ->
                                if (selected) {
                                    mod.liquidGlass(
                                        shape = shape,
                                        variant = GlassVariant.ACTIVE_PILL,
                                        cornerRadiusDp = 9.dp,
                                        elevationDp = 4.dp,
                                        rootSizePx = rootSizePx
                                    )
                                } else mod
                            }
                            .clip(shape)
                            .clickable { viewModel.selectConverterSubTab(tab) }
                            .testTag("converter_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (selected) palette.textPrimary else palette.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = state.converterSubTab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "converter_subtab_content"
            ) { subTab ->
                when (subTab) {
                    ConverterSubTab.UNITS -> UnitsConverterSection(state, viewModel, rootSizePx)
                    ConverterSubTab.DISCOUNT -> DiscountConverterSection(state, viewModel, rootSizePx)
                    ConverterSubTab.TIP_SPLIT -> TipSplitConverterSection(state, viewModel, rootSizePx)
                }
            }
        }
    }
}

@Composable
private fun UnitsConverterSection(
    state: VitroUiState,
    viewModel: VitroViewModel,
    rootSizePx: IntSize
) {
    val palette = LocalGlassPalette.current
    val grouping = state.preferences.thousandsGrouping
    val categories = UnitCategory.entries

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 4×2 Category Grid displaying all 8 categories simultaneously
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.chunked(4).forEach { rowCats ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowCats.forEach { cat ->
                        val selected = state.unitCategory == cat
                        val shape = RoundedCornerShape(12.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 36.dp)
                                .liquidGlass(
                                    shape = shape,
                                    variant = if (selected) GlassVariant.ACTIVE_PILL else GlassVariant.SOFT_WELL,
                                    cornerRadiusDp = 12.dp,
                                    elevationDp = if (selected) 4.dp else 0.dp,
                                    rootSizePx = rootSizePx
                                )
                                .clip(shape)
                                .clickable { viewModel.selectUnitCategory(cat) }
                                .testTag("cat_${cat.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat.label,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = if (selected) palette.accentText else palette.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Stacked From & To translucent cards bridged by overlapping circular Swap button
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // FROM card
                ConverterUnitCard(
                    headerLabel = stringResource(R.string.converter_from),
                    selectedUnit = state.fromUnit,
                    units = state.unitCategory.units,
                    valueContent = {
                        BasicTextField(
                            value = state.unitInput,
                            onValueChange = viewModel::updateUnitInput,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 28.sp,
                                color = palette.textPrimary,
                                fontFeatureSettings = "tnum"
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unit_input_field")
                        )
                    },
                    onUnitSelected = viewModel::selectFromUnit,
                    rootSizePx = rootSizePx
                )

                // TO card
                val formattedOut = Converters.formatConverterValue(state.convertedUnitValue, grouping)
                ConverterUnitCard(
                    headerLabel = stringResource(R.string.converter_to),
                    selectedUnit = state.toUnit,
                    units = state.unitCategory.units,
                    valueContent = {
                        Text(
                            text = formattedOut,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 28.sp,
                            color = palette.accentText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier.testTag("unit_output_value")
                        )
                    },
                    onUnitSelected = viewModel::selectToUnit,
                    rootSizePx = rootSizePx
                )
            }

            // Overlapping centered circular Swap button
            val swapDesc = stringResource(R.string.cd_swap_units)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(2f)
                    .minimumInteractiveComponentSize()
                    .semantics { contentDescription = swapDesc }
                    .clickable(onClick = viewModel::swapUnits)
                    .testTag("swap_units_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .liquidGlass(
                            shape = CircleShape,
                            variant = GlassVariant.STRONG_BAR,
                            cornerRadiusDp = 20.dp,
                            elevationDp = 8.dp,
                            rootSizePx = rootSizePx
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapVert,
                        contentDescription = null,
                        tint = palette.accentText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Quick preset chips + Use in calc
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("1", "10", "100", "1000").forEach { preset ->
                val selected = state.unitInput == preset
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 36.dp)
                        .liquidGlass(
                            shape = RoundedCornerShape(10.dp),
                            variant = if (selected) GlassVariant.ACTIVE_PILL else GlassVariant.SOFT_WELL,
                            cornerRadiusDp = 10.dp,
                            elevationDp = 0.dp,
                            rootSizePx = rootSizePx
                        )
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.updateUnitInput(preset) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = if (selected) palette.accentText else palette.textSecondary,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            GlassKeyButton(
                onClick = { viewModel.sendToCalculator(state.convertedUnitValue) },
                variant = GlassVariant.ACTIVE_PILL,
                cornerRadiusDp = 12.dp,
                rootSizePx = rootSizePx,
                testTag = "use_in_calc_button",
                modifier = Modifier.heightIn(min = 38.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.converter_use_in_calc),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = palette.accentText
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = palette.accentText,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Footer formula line
        val rateText = Converters.formatConverterValue(state.unitRate, grouping)
        Text(
            text = "1 ${state.fromUnit} = $rateText ${state.toUnit}",
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            color = palette.textSecondary,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun ConverterUnitCard(
    headerLabel: String,
    selectedUnit: String,
    units: List<UnitDef>,
    valueContent: @Composable () -> Unit,
    onUnitSelected: (String) -> Unit,
    rootSizePx: IntSize
) {
    val palette = LocalGlassPalette.current
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(
                shape = RoundedCornerShape(16.dp),
                variant = GlassVariant.SOFT_WELL,
                cornerRadiusDp = 16.dp,
                elevationDp = 0.dp,
                rootSizePx = rootSizePx
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = headerLabel.uppercase(),
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = palette.textSecondary,
                letterSpacing = 0.8.sp
            )

            Box {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.panelFill)
                        .border(1.dp, palette.rimTopLeft, RoundedCornerShape(10.dp))
                        .clickable { expanded = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val label = units.firstOrNull { it.symbol == selectedUnit }?.let {
                        "${it.symbol} · ${it.label}"
                    } ?: selectedUnit
                    Text(
                        text = label,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = palette.textPrimary,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.background(palette.statusBarColor.copy(alpha = 0.96f))
                ) {
                    units.forEach { u ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${u.symbol}  —  ${u.label}",
                                    color = if (u.symbol == selectedUnit) palette.accentText else palette.textPrimary,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 13.sp
                                )
                            },
                            onClick = {
                                onUnitSelected(u.symbol)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }

        valueContent()
    }
}

@Composable
private fun DiscountConverterSection(
    state: VitroUiState,
    viewModel: VitroViewModel,
    rootSizePx: IntSize
) {
    val palette = LocalGlassPalette.current
    val grouping = state.preferences.thousandsGrouping
    val b = state.discountBreakdown

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Original price input
        GlassLabeledInput(
            label = stringResource(R.string.discount_original_price),
            value = state.discountPriceInput,
            onValueChange = viewModel::updateDiscountPrice,
            rootSizePx = rootSizePx,
            testTag = "discount_price_input"
        )

        // Discount slider + chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(
                    shape = RoundedCornerShape(16.dp),
                    variant = GlassVariant.SOFT_WELL,
                    cornerRadiusDp = 16.dp,
                    elevationDp = 0.dp,
                    rootSizePx = rootSizePx
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.discount_label),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = palette.textSecondary
                )
                Text(
                    text = "${state.discountPercent.toInt()}%",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = palette.accentText,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            Slider(
                value = state.discountPercent,
                onValueChange = { viewModel.updateDiscountPercent(it.toInt().toFloat()) },
                valueRange = 0f..90f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.accentText,
                    activeTrackColor = palette.accent,
                    inactiveTrackColor = palette.divider
                ),
                modifier = Modifier.testTag("discount_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(10, 15, 20, 25, 50).forEach { pct ->
                    val selected = state.discountPercent.toInt() == pct
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 36.dp)
                            .liquidGlass(
                                shape = RoundedCornerShape(10.dp),
                                variant = if (selected) GlassVariant.ACTIVE_PILL else GlassVariant.KEY,
                                cornerRadiusDp = 10.dp,
                                elevationDp = 0.dp,
                                rootSizePx = rootSizePx
                            )
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { viewModel.updateDiscountPercent(pct.toFloat()) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$pct%",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = if (selected) palette.accentText else palette.textPrimary
                        )
                    }
                }
            }
        }

        // Sales tax input
        GlassLabeledInput(
            label = stringResource(R.string.discount_tax_label),
            value = state.discountTaxInput,
            onValueChange = viewModel::updateDiscountTax,
            rootSizePx = rootSizePx,
            testTag = "discount_tax_input"
        )

        // Output card (smoked midnight glass)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(
                    shape = RoundedCornerShape(16.dp),
                    variant = GlassVariant.KEY,
                    cornerRadiusDp = 16.dp,
                    elevationDp = 4.dp,
                    rootSizePx = rootSizePx
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.discount_final_price),
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = palette.textSecondary
            )
            Text(
                text = Converters.formatMoney(b.finalTotal, grouping),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 30.sp,
                color = palette.textPrimary,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.testTag("discount_final_value")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.discount_you_save),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    color = palette.textSecondary
                )
                Text(
                    text = "−${Converters.formatMoney(b.savings, grouping)}",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = palette.accentText,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
            if (b.taxAmount > 0.0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.discount_tax_added),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp,
                        color = palette.textSecondary
                    )
                    Text(
                        text = "+${Converters.formatMoney(b.taxAmount, grouping)}",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = palette.textPrimary,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            GlassKeyButton(
                onClick = { viewModel.sendToCalculator(b.finalTotal) },
                variant = GlassVariant.ACTIVE_PILL,
                cornerRadiusDp = 12.dp,
                rootSizePx = rootSizePx,
                testTag = "send_discount_button",
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
            ) {
                Text(
                    text = stringResource(R.string.converter_send_final),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = palette.accentText
                )
            }
        }
    }
}

@Composable
private fun TipSplitConverterSection(
    state: VitroUiState,
    viewModel: VitroViewModel,
    rootSizePx: IntSize
) {
    val palette = LocalGlassPalette.current
    val grouping = state.preferences.thousandsGrouping
    val b = state.tipSplitBreakdown

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Bill subtotal input
        GlassLabeledInput(
            label = stringResource(R.string.tip_bill_subtotal),
            value = state.tipBillInput,
            onValueChange = viewModel::updateTipBill,
            rootSizePx = rootSizePx,
            testTag = "tip_bill_input"
        )

        // Tip quick chips
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.tip_label),
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0, 10, 15, 18, 20).forEach { pct ->
                    val selected = state.tipPercent == pct
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 40.dp)
                            .liquidGlass(
                                shape = RoundedCornerShape(12.dp),
                                variant = if (selected) GlassVariant.ACTIVE_PILL else GlassVariant.SOFT_WELL,
                                cornerRadiusDp = 12.dp,
                                elevationDp = 0.dp,
                                rootSizePx = rootSizePx
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.updateTipPercent(pct) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$pct%",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = if (selected) palette.accentText else palette.textPrimary
                        )
                    }
                }
            }
        }

        // People stepper + Round up toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(
                    shape = RoundedCornerShape(16.dp),
                    variant = GlassVariant.SOFT_WELL,
                    cornerRadiusDp = 16.dp,
                    elevationDp = 0.dp,
                    rootSizePx = rootSizePx
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.tip_people),
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = palette.textPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassKeyButton(
                    onClick = { viewModel.stepTipPeople(-1) },
                    variant = GlassVariant.KEY,
                    shape = CircleShape,
                    cornerRadiusDp = 20.dp,
                    enabled = state.tipPeople > 1,
                    rootSizePx = rootSizePx,
                    contentDescriptionText = stringResource(R.string.cd_decrement_people),
                    testTag = "people_minus",
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = null,
                        tint = palette.accentText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = state.tipPeople.toString(),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    color = palette.textPrimary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier.testTag("people_count")
                )
                GlassKeyButton(
                    onClick = { viewModel.stepTipPeople(1) },
                    variant = GlassVariant.KEY,
                    shape = CircleShape,
                    cornerRadiusDp = 20.dp,
                    enabled = state.tipPeople < 99,
                    rootSizePx = rootSizePx,
                    contentDescriptionText = stringResource(R.string.cd_increment_people),
                    testTag = "people_plus",
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = palette.accentText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { viewModel.toggleTipRoundUp() }
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.tip_round_up),
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = palette.textPrimary
            )
            GlassToggleSwitch(
                checked = state.tipRoundUp,
                onCheckedChange = { viewModel.toggleTipRoundUp() },
                testTag = "tip_round_up_toggle"
            )
        }

        // Output card (smoked midnight glass)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(
                    shape = RoundedCornerShape(16.dp),
                    variant = GlassVariant.KEY,
                    cornerRadiusDp = 16.dp,
                    elevationDp = 4.dp,
                    rootSizePx = rootSizePx
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.tip_per_person),
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = palette.textSecondary
            )
            Text(
                text = Converters.formatMoney(b.perPerson, grouping),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 30.sp,
                color = palette.accentText,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.testTag("tip_per_person_value")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.tip_total_bill),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    color = palette.textSecondary
                )
                Text(
                    text = Converters.formatMoney(b.totalBill, grouping),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = palette.textPrimary,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.tip_total),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    color = palette.textSecondary
                )
                Text(
                    text = Converters.formatMoney(b.tipAmount + b.roundedUpExtra, grouping),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = palette.textPrimary,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            GlassKeyButton(
                onClick = { viewModel.sendToCalculator(b.perPerson) },
                variant = GlassVariant.ACTIVE_PILL,
                cornerRadiusDp = 12.dp,
                rootSizePx = rootSizePx,
                testTag = "send_tip_button",
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
            ) {
                Text(
                    text = stringResource(R.string.converter_send_share),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = palette.accentText
                )
            }
        }
    }
}

@Composable
private fun GlassLabeledInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    rootSizePx: IntSize,
    testTag: String
) {
    val palette = LocalGlassPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(
                shape = RoundedCornerShape(16.dp),
                variant = GlassVariant.SOFT_WELL,
                cornerRadiusDp = 16.dp,
                elevationDp = 0.dp,
                rootSizePx = rootSizePx
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = palette.textSecondary
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 24.sp,
                    color = palette.textPrimary,
                    fontFeatureSettings = "tnum"
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            )
        }
    }
}
