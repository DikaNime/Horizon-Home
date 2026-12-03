package com.example

import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.HorizonHomeScreen
import com.example.ui.LauncherViewModel
import com.example.ui.theme.HorizonHomeTheme
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    private var lastAnalogAxisX = 0
    private var lastAnalogAxisY = 0
    private var lastAnalogRepeatAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            HorizonHomeTheme {
                val launcherViewModel: LauncherViewModel = viewModel()
                HorizonHomeScreen(viewModel = launcherViewModel)
            }
        }
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        val isController = (ev.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (ev.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD

        if (isController && ev.action == MotionEvent.ACTION_MOVE) {
            val rawX = ev.getAxisValue(MotionEvent.AXIS_X)
            val rawY = ev.getAxisValue(MotionEvent.AXIS_Y)

            val dirX = when {
                rawX >= 0.6f -> 1
                rawX <= -0.6f -> -1
                abs(rawX) < 0.3f -> 0
                else -> lastAnalogAxisX
            }
            val dirY = when {
                rawY >= 0.6f -> 1
                rawY <= -0.6f -> -1
                abs(rawY) < 0.3f -> 0
                else -> lastAnalogAxisY
            }

            if (dirX != 0 || dirY != 0) {
                val now = SystemClock.uptimeMillis()
                val directionChanged = dirX != lastAnalogAxisX || dirY != lastAnalogAxisY
                if (directionChanged || now - lastAnalogRepeatAt >= 185L) {
                    lastAnalogAxisX = dirX
                    lastAnalogAxisY = dirY
                    lastAnalogRepeatAt = now

                    val keyCode = when {
                        abs(rawX) >= abs(rawY) && dirX > 0 -> KeyEvent.KEYCODE_DPAD_RIGHT
                        abs(rawX) >= abs(rawY) && dirX < 0 -> KeyEvent.KEYCODE_DPAD_LEFT
                        dirY > 0 -> KeyEvent.KEYCODE_DPAD_DOWN
                        else -> KeyEvent.KEYCODE_DPAD_UP
                    }
                    val downEvent = KeyEvent(
                        now, now, KeyEvent.ACTION_DOWN, keyCode,
                        0, 0, ev.deviceId, 0, 0, InputDevice.SOURCE_GAMEPAD
                    )
                    val upEvent = KeyEvent(
                        now, now, KeyEvent.ACTION_UP, keyCode,
                        0, 0, ev.deviceId, 0, 0, InputDevice.SOURCE_GAMEPAD
                    )
                    dispatchKeyEvent(downEvent)
                    dispatchKeyEvent(upEvent)
                }
                return true
            } else {
                lastAnalogAxisX = 0
                lastAnalogAxisY = 0
            }
        }
        return super.dispatchGenericMotionEvent(ev)
    }
}
