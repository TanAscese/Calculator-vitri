package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.MainTab
import com.example.ui.components.VitroTopBar
import com.example.ui.glass.AtmosphericWallpaperLayer
import com.example.ui.glass.LocalGlassBackdrop
import com.example.ui.glass.rememberGlassBackdrop
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.ConverterScreen
import com.example.ui.screens.MobileHistoryBottomSheet
import com.example.ui.screens.SettingsDialogOverlay
import com.example.ui.screens.TabletHistoryRail
import com.example.ui.theme.VitroTheme

@Composable
fun VitroApp(
    viewModel: VitroViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var rootSizePx by remember { mutableStateOf(IntSize.Zero) }

    VitroTheme(atmosphere = state.preferences.theme) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { rootSizePx = it }
        ) {
            val isWideLayout = maxWidth >= 1024.dp
            val isMediumLayout = maxWidth >= 600.dp && !isWideLayout

            val backdrop = rememberGlassBackdrop(
                theme = state.preferences.theme,
                customWallpaperPath = state.preferences.customWallpaperPath,
                isWideLayout = isWideLayout
            )

            // Predictive / consistent Back handling for modals and secondary tabs
            BackHandler(
                enabled = state.showSettingsDialog || state.showHistorySheet || state.activeTab == MainTab.CONVERTER
            ) {
                when {
                    state.showSettingsDialog -> viewModel.setSettingsDialogVisible(false)
                    state.showHistorySheet -> viewModel.setHistorySheetVisible(false)
                    state.activeTab == MainTab.CONVERTER -> viewModel.selectTab(MainTab.CALCULATOR)
                }
            }

            CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Full-bleed edge-to-edge wallpaper & radial atmosphere canvas
                    AtmosphericWallpaperLayer(backdrop = backdrop)

                    Column(modifier = Modifier.fillMaxSize()) {
                        VitroTopBar(
                            activeTab = state.activeTab,
                            isWideLayout = isWideLayout,
                            isMediumLayout = isMediumLayout,
                            rootSizePx = rootSizePx,
                            onSelectTab = viewModel::selectTab,
                            onOpenHistory = { viewModel.setHistorySheetVisible(true) },
                            onOpenSettings = { viewModel.setSettingsDialogVisible(true) }
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            AnimatedContent(
                                targetState = state.activeTab,
                                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                                label = "main_tab_transition"
                            ) { tab ->
                                when (tab) {
                                    MainTab.CALCULATOR -> {
                                        if (isWideLayout) {
                                            // 12-column adaptive split layout (7 cols calc / 5 cols history rail)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 40.dp),
                                                horizontalArrangement = Arrangement.spacedBy(40.dp),
                                                verticalAlignment = Alignment.Bottom
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(7f)
                                                        .fillMaxHeight(),
                                                    contentAlignment = Alignment.BottomCenter
                                                ) {
                                                    CalculatorScreen(
                                                        state = state,
                                                        viewModel = viewModel,
                                                        isWideLayout = true,
                                                        rootSizePx = rootSizePx,
                                                        modifier = Modifier.widthIn(max = 540.dp)
                                                    )
                                                }
                                                TabletHistoryRail(
                                                    state = state,
                                                    viewModel = viewModel,
                                                    rootSizePx = rootSizePx,
                                                    modifier = Modifier
                                                        .weight(5f)
                                                        .fillMaxHeight()
                                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                                        .padding(top = 8.dp, bottom = 12.dp)
                                                )
                                            }
                                        } else {
                                            CalculatorScreen(
                                                state = state,
                                                viewModel = viewModel,
                                                isWideLayout = false,
                                                rootSizePx = rootSizePx
                                            )
                                        }
                                    }

                                    MainTab.CONVERTER -> {
                                        ConverterScreen(
                                            state = state,
                                            viewModel = viewModel,
                                            isWideLayout = isWideLayout,
                                            rootSizePx = rootSizePx
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Mobile History Bottom Sheet
                    AnimatedVisibility(
                        visible = state.showHistorySheet && !isWideLayout,
                        enter = fadeIn(tween(180)) + slideInVertically(tween(240)) { it / 3 },
                        exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { it / 3 }
                    ) {
                        MobileHistoryBottomSheet(
                            state = state,
                            viewModel = viewModel,
                            rootSizePx = rootSizePx,
                            onDismiss = { viewModel.setHistorySheetVisible(false) }
                        )
                    }

                    // Settings Dialog Overlay
                    AnimatedVisibility(
                        visible = state.showSettingsDialog,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(150))
                    ) {
                        SettingsDialogOverlay(
                            state = state,
                            viewModel = viewModel,
                            rootSizePx = rootSizePx,
                            onDismiss = { viewModel.setSettingsDialogVisible(false) }
                        )
                    }
                }
            }
        }
    }
}
