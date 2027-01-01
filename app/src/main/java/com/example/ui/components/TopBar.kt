package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.MainTab
import com.example.ui.glass.GlassVariant
import com.example.ui.glass.liquidGlass
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun VitroTopBar(
    activeTab: MainTab,
    isWideLayout: Boolean,
    isMediumLayout: Boolean,
    rootSizePx: IntSize,
    onSelectTab: (MainTab) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val horizontalPad = when {
        isWideLayout -> 40.dp
        isMediumLayout -> 24.dp
        else -> 16.dp
    }
    val sideSlotWidth = if (isWideLayout) 112.dp else 48.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(
                start = horizontalPad,
                end = horizontalPad,
                top = 12.dp,
                bottom = 8.dp
            )
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left slot: Clock circle on phone, quiet "Vitro" wordmark on wide tablet
        Box(
            modifier = Modifier.width(sideSlotWidth),
            contentAlignment = Alignment.CenterStart
        ) {
            if (isWideLayout) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = palette.textPrimary
                )
            } else {
                val historyDesc = stringResource(R.string.cd_open_history)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 24.dp, color = palette.accent),
                            onClick = onOpenHistory
                        )
                        .semantics { contentDescription = historyDesc }
                        .testTag("history_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .liquidGlass(
                                shape = CircleShape,
                                variant = GlassVariant.STRONG_BAR,
                                cornerRadiusDp = 20.dp,
                                rootSizePx = rootSizePx
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Center slot: borderless pill tablist (Calculator / Converter)
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (isWideLayout) 12.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopNavPill(
                label = stringResource(R.string.tab_calculator),
                selected = activeTab == MainTab.CALCULATOR,
                rootSizePx = rootSizePx,
                testTag = "tab_calculator",
                onClick = { onSelectTab(MainTab.CALCULATOR) }
            )
            TopNavPill(
                label = stringResource(R.string.tab_converter),
                selected = activeTab == MainTab.CONVERTER,
                rootSizePx = rootSizePx,
                testTag = "tab_converter",
                onClick = { onSelectTab(MainTab.CONVERTER) }
            )
        }

        // Right slot: rounded-12dp three-dot menu button
        Box(
            modifier = Modifier.width(sideSlotWidth),
            contentAlignment = Alignment.CenterEnd
        ) {
            val settingsDesc = stringResource(R.string.cd_open_settings)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = 24.dp, color = palette.accent),
                        onClick = onOpenSettings
                    )
                    .semantics { contentDescription = settingsDesc }
                    .testTag("settings_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TopNavPill(
    label: String,
    selected: Boolean,
    rootSizePx: IntSize,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val textColor by animateColorAsState(
        targetValue = if (selected) palette.textPrimary else palette.textSecondary,
        animationSpec = tween(180),
        label = "nav_pill_text"
    )
    val pillShape = RoundedCornerShape(50)

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .let { mod ->
                if (selected) {
                    mod.liquidGlass(
                        shape = pillShape,
                        variant = GlassVariant.ACTIVE_PILL,
                        cornerRadiusDp = 24.dp,
                        rootSizePx = rootSizePx
                    )
                } else mod
            }
            .clip(pillShape)
            .clickable(
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.accent.copy(alpha = 0.2f)),
                onClick = onClick
            )
            .heightIn(min = 38.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 15.sp,
            color = textColor,
            maxLines = 1
        )
    }
}
