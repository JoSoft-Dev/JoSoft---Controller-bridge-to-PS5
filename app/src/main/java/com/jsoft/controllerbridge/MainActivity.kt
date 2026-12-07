package com.jsoft.controllerbridge

import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.jsoft.controllerbridge.ui.MainScreen
import com.jsoft.controllerbridge.ui.MainViewModel
import com.jsoft.controllerbridge.ui.theme.JsoftTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { JsoftTheme { MainScreen(viewModel) } }
    }

    // Intercept before the view hierarchy so gamepad buttons never move Compose focus.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        viewModel.inputManager.onKeyEvent(event) || super.dispatchKeyEvent(event)

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean =
        viewModel.inputManager.onMotionEvent(event) || super.dispatchGenericMotionEvent(event)

    override fun onPause() {
        super.onPause()
        viewModel.releaseAllInputs()
    }
}
