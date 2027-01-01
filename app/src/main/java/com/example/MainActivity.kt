package com.example

import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.MainTab
import com.example.ui.VitroApp
import com.example.ui.VitroViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: VitroViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(state.preferences.theme.isLight) {
                if (state.preferences.theme.isLight) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                }
            }
            VitroApp(viewModel = viewModel)
        }
    }

    /**
     * Supports hardware keyboard presses on tablets/ChromeOS/emulators with brief 130ms key flash.
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val state = viewModel.uiState.value
        if (state.activeTab != MainTab.CALCULATOR || state.showSettingsDialog || state.showHistorySheet) {
            return super.onKeyDown(keyCode, event)
        }
        val unicodeChar = event?.unicodeChar ?: 0
        when {
            keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER || unicodeChar == '='.code -> {
                viewModel.flashKey("=")
                viewModel.onEquals()
                return true
            }
            keyCode == KeyEvent.KEYCODE_DEL -> {
                viewModel.flashKey("BACK")
                viewModel.onBackspace()
                return true
            }
            keyCode == KeyEvent.KEYCODE_ESCAPE || keyCode == KeyEvent.KEYCODE_C -> {
                viewModel.flashKey("C")
                viewModel.onClear()
                return true
            }
            unicodeChar in '0'.code..'9'.code -> {
                val d = unicodeChar.toChar().toString()
                viewModel.flashKey(d)
                viewModel.onDigit(d)
                return true
            }
            unicodeChar == '.'.code -> {
                viewModel.flashKey(".")
                viewModel.onDecimal()
                return true
            }
            unicodeChar == '+'.code -> {
                viewModel.flashKey("+")
                viewModel.onOperator("+")
                return true
            }
            unicodeChar == '-'.code -> {
                viewModel.flashKey("−")
                viewModel.onOperator("−")
                return true
            }
            unicodeChar == '*'.code -> {
                viewModel.flashKey("×")
                viewModel.onOperator("×")
                return true
            }
            unicodeChar == '/'.code -> {
                viewModel.flashKey("÷")
                viewModel.onOperator("÷")
                return true
            }
            unicodeChar == '%'.code -> {
                viewModel.flashKey("%")
                viewModel.onPercent()
                return true
            }
            unicodeChar == '^'.code -> {
                viewModel.onOperator("^")
                return true
            }
            unicodeChar == '('.code -> {
                viewModel.onParen("(")
                return true
            }
            unicodeChar == ')'.code -> {
                viewModel.onParen(")")
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}
