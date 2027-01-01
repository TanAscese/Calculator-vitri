package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.HistoryEntry
import com.example.ui.VitroUiState
import com.example.ui.VitroViewModel
import com.example.ui.glass.GlassVariant
import com.example.ui.glass.liquidGlass
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.RoseConfirm
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MobileHistoryBottomSheet(
    state: VitroUiState,
    viewModel: VitroViewModel,
    rootSizePx: IntSize,
    onDismiss: () -> Unit
) {
    val palette = LocalGlassPalette.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.modalScrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        val sheetMaxH = maxHeight * 0.82f
        val sheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 260.dp, max = sheetMaxH)
                .liquidGlass(
                    shape = sheetShape,
                    variant = GlassVariant.STRONG_BAR,
                    cornerRadiusDp = 30.dp,
                    elevationDp = 24.dp,
                    rootSizePx = rootSizePx
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* consume taps inside sheet */ }
                )
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(20.dp)
        ) {
            HistoryContent(
                state = state,
                viewModel = viewModel,
                showCloseButton = true,
                title = stringResource(R.string.history_title),
                rootSizePx = rootSizePx,
                onClose = onDismiss
            )
        }
    }
}

@Composable
fun TabletHistoryRail(
    state: VitroUiState,
    viewModel: VitroViewModel,
    rootSizePx: IntSize,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .liquidGlass(
                shape = RoundedCornerShape(28.dp),
                variant = GlassVariant.PANEL,
                cornerRadiusDp = 28.dp,
                elevationDp = 16.dp,
                rootSizePx = rootSizePx
            )
            .padding(20.dp)
    ) {
        HistoryContent(
            state = state,
            viewModel = viewModel,
            showCloseButton = false,
            title = "${stringResource(R.string.history_title)} ${state.history.size}",
            rootSizePx = rootSizePx,
            onClose = {}
        )
    }
}

@Composable
fun HistoryContent(
    state: VitroUiState,
    viewModel: VitroViewModel,
    showCloseButton: Boolean,
    title: String,
    rootSizePx: IntSize,
    onClose: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var confirmingClear by remember { mutableStateOf(false) }
    val filtered = state.filteredHistory

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = palette.textPrimary
            )
            if (showCloseButton) {
                val closeDesc = stringResource(R.string.cd_close)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .semantics { contentDescription = closeDesc }
                        .clickable(onClick = onClose)
                        .testTag("close_history_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .liquidGlass(
                                shape = RoundedCornerShape(12.dp),
                                variant = GlassVariant.KEY,
                                cornerRadiusDp = 12.dp,
                                elevationDp = 0.dp,
                                rootSizePx = rootSizePx
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Search input + Inline Clear -> Confirm / Cancel
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .liquidGlass(
                        shape = RoundedCornerShape(12.dp),
                        variant = GlassVariant.SOFT_WELL,
                        cornerRadiusDp = 12.dp,
                        elevationDp = 0.dp,
                        rootSizePx = rootSizePx
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (state.historyQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.history_filter_hint),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.sp,
                            color = palette.textSecondary.copy(alpha = 0.65f)
                        )
                    }
                    BasicTextField(
                        value = state.historyQuery,
                        onValueChange = viewModel::updateHistoryQuery,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.sp,
                            color = palette.textPrimary
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input")
                    )
                }
                if (state.historyQuery.isNotEmpty()) {
                    val clearDesc = stringResource(R.string.cd_clear_filter)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .semantics { contentDescription = clearDesc }
                            .clickable { viewModel.updateHistoryQuery("") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (state.history.isNotEmpty()) {
                if (confirmingClear) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(RoseConfirm)
                                .clickable {
                                    viewModel.clearAllHistory()
                                    confirmingClear = false
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("history_confirm_clear"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.history_confirm),
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = androidx.compose.ui.graphics.Color.White
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.softWellFill)
                                .clickable { confirmingClear = false }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.history_cancel),
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = palette.textSecondary
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.softWellFill)
                            .clickable { confirmingClear = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("history_clear_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.history_clear),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        // List or Empty State
        if (state.history.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = palette.textSecondary.copy(alpha = 0.55f),
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = stringResource(R.string.history_empty_title),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = palette.textPrimary
                )
                Text(
                    text = stringResource(R.string.history_empty_subtitle),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.history_no_matches),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = palette.textSecondary
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.activePillFill)
                        .clickable { viewModel.updateHistoryQuery("") }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.history_clear_filter),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = palette.accentText
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                itemsIndexed(filtered, key = { _, item -> item.id }) { index, entry ->
                    HistoryEntryRow(
                        entry = entry,
                        onRecallExpression = { viewModel.recallHistoryExpression(entry) },
                        onRecallResult = { viewModel.recallHistoryValue(entry) },
                        onDelete = { viewModel.deleteHistoryEntry(entry.id) }
                    )
                    if (index < filtered.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(palette.divider)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryEntryRow(
    entry: HistoryEntry,
    onRecallExpression: () -> Unit,
    onRecallResult: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val timeText = remember(entry.timestampMillis) {
        if (entry.timestampMillis <= 0L) ""
        else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(entry.timestampMillis))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (timeText.isNotEmpty()) "$timeText · ${entry.angleUnit.label}" else entry.angleUnit.label,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = palette.textSecondary.copy(alpha = 0.70f)
            )
            Text(
                text = entry.expression,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = palette.accent.copy(alpha = 0.2f)),
                        onClick = onRecallExpression
                    )
                    .padding(vertical = 2.dp)
            )
            Text(
                text = "= ${entry.result}",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = palette.accent.copy(alpha = 0.2f)),
                        onClick = onRecallResult
                    )
                    .padding(vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))
        val deleteDesc = stringResource(R.string.cd_delete_entry)
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .semantics { contentDescription = deleteDesc }
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = palette.textSecondary.copy(alpha = 0.75f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
