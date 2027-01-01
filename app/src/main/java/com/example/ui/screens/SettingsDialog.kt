package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AtmosphereTheme
import com.example.core.PrecisionMode
import com.example.ui.VitroUiState
import com.example.ui.VitroViewModel
import com.example.ui.components.GlassToggleSwitch
import com.example.ui.glass.GlassVariant
import com.example.ui.glass.liquidGlass
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.paletteFor

@Composable
fun SettingsDialogOverlay(
    state: VitroUiState,
    viewModel: VitroViewModel,
    rootSizePx: IntSize,
    onDismiss: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val prefs = state.preferences

    // Zero-permission Android Photo Picker for custom background wallpaper
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomWallpaper(uri)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.modalScrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 448.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .liquidGlass(
                    shape = RoundedCornerShape(28.dp),
                    variant = GlassVariant.STRONG_BAR,
                    cornerRadiusDp = 28.dp,
                    elevationDp = 24.dp,
                    rootSizePx = rootSizePx
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* consume taps inside modal */ }
                )
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = palette.textPrimary
                )
                val closeDesc = stringResource(R.string.cd_close)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .semantics { contentDescription = closeDesc }
                        .clickable(onClick = onDismiss)
                        .testTag("close_settings_button"),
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

            // Glass atmosphere 2×2 swatch grid
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_atmosphere),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = palette.textSecondary
                )
                AtmosphereTheme.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { theme ->
                            val selected = prefs.theme == theme
                            val swatchPalette = paletteFor(theme)
                            val shape = RoundedCornerShape(16.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .clip(shape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                swatchPalette.swatchPreviewTop,
                                                swatchPalette.swatchPreviewBottom
                                            )
                                        )
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) palette.accent else palette.rimTopLeft,
                                        shape = shape
                                    )
                                    .clickable { viewModel.setTheme(theme) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("theme_swatch_${theme.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = theme.label,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = if (theme.isLight) swatchPalette.textPrimary else Color(0xFFF8FAFC)
                                    )
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(palette.accent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Custom Background Wallpaper (Photo Picker)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_wallpaper),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = palette.textSecondary
                )
                Text(
                    text = stringResource(
                        if (prefs.customWallpaperPath != null) R.string.theme_custom_active
                        else R.string.theme_default_active
                    ),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    color = palette.textSecondary.copy(alpha = 0.78f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 44.dp)
                            .liquidGlass(
                                shape = RoundedCornerShape(12.dp),
                                variant = GlassVariant.ACTIVE_PILL,
                                cornerRadiusDp = 12.dp,
                                elevationDp = 0.dp,
                                rootSizePx = rootSizePx
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("pick_wallpaper_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            tint = palette.accentText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.settings_choose_gallery),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = palette.accentText,
                            maxLines = 1
                        )
                    }

                    if (prefs.customWallpaperPath != null) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 44.dp)
                                .liquidGlass(
                                    shape = RoundedCornerShape(12.dp),
                                    variant = GlassVariant.KEY,
                                    cornerRadiusDp = 12.dp,
                                    elevationDp = 0.dp,
                                    rootSizePx = rootSizePx
                                )
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.resetWallpaper() }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("reset_wallpaper_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = stringResource(R.string.settings_reset_default),
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = palette.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Hairline divider
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.divider))

            // Tactile Feedback Switches
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SettingToggleRow(
                    label = stringResource(R.string.settings_sound),
                    checked = prefs.soundEnabled,
                    onCheckedChange = viewModel::setSoundEnabled,
                    testTag = "toggle_sound"
                )
                SettingToggleRow(
                    label = stringResource(R.string.settings_haptics),
                    checked = prefs.hapticsEnabled,
                    onCheckedChange = viewModel::setHapticsEnabled,
                    testTag = "toggle_haptics"
                )
                SettingToggleRow(
                    label = stringResource(R.string.settings_grouping),
                    checked = prefs.thousandsGrouping,
                    onCheckedChange = viewModel::setThousandsGrouping,
                    testTag = "toggle_grouping"
                )
            }

            // Decimal Precision (5-column selector)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_precision),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = palette.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PrecisionMode.entries.forEach { mode ->
                        val selected = prefs.precision == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 38.dp)
                                .liquidGlass(
                                    shape = RoundedCornerShape(10.dp),
                                    variant = if (selected) GlassVariant.ACTIVE_PILL else GlassVariant.SOFT_WELL,
                                    cornerRadiusDp = 10.dp,
                                    elevationDp = 0.dp,
                                    rootSizePx = rootSizePx
                                )
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.setPrecision(mode) }
                                .testTag("precision_${mode.label.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                fontFamily = OutfitFontFamily,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 13.sp,
                                color = if (selected) palette.accentText else palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        GlassToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            testTag = testTag
        )
    }
}
