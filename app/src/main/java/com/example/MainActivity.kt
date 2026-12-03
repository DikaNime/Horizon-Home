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

    private var activeMotionKey: Int? = null
    private var lastRepeatAt = 0L
    private var lastHardwareDpadAt = 0L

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

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Track physical DPAD key events so Hat axis doesn't double-fire on controllers that emit both
        val isSynthetic = event.flags and KeyEvent.FLAG_SOFT_KEYBOARD != 0
        if (!isSynthetic && isDpadKey(event.keyCode)) {
            lastHardwareDpadAt = SystemClock.uptimeMillis()
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        val isController = (ev.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (ev.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD

        if (isController && ev.action == MotionEvent.ACTION_MOVE) {
            val now = SystemClock.uptimeMillis()
            val hatX = ev.getAxisValue(MotionEvent.AXIS_HAT_X)
            val hatY = ev.getAxisValue(MotionEvent.AXIS_HAT_Y)
            val stickX = ev.getAxisValue(MotionEvent.AXIS_X)
            val stickY = ev.getAxisValue(MotionEvent.AXIS_Y)

            // Prefer D-Pad Hat if actively pressed, otherwise Left Analog Stick
            val hasHat = abs(hatX) >= 0.55f || abs(hatY) >= 0.55f
            val x = if (hasHat) hatX else stickX
            val y = if (hasHat) hatY else stickY

            // Ignore Hat motion briefly if controller already emitted a physical DPAD key event
            if (hasHat && now - lastHardwareDpadAt < 65L) {
                return true
            }

            val nextKey = when {
                abs(x) >= abs(y) && x >= 0.58f -> KeyEvent.KEYCODE_DPAD_RIGHT
                abs(x) >= abs(y) && x <= -0.58f -> KeyEvent.KEYCODE_DPAD_LEFT
                abs(y) > abs(x) && y >= 0.58f -> KeyEvent.KEYCODE_DPAD_DOWN
                abs(y) > abs(x) && y <= -0.58f -> KeyEvent.KEYCODE_DPAD_UP
                abs(x) < 0.25f && abs(y) < 0.25f -> null
                else -> activeMotionKey
            }

            if (nextKey != null) {
                val prevKey = activeMotionKey
                if (prevKey != nextKey) {
                    if (prevKey != null) {
                        sendSyntheticKey(KeyEvent.ACTION_UP, prevKey, ev.deviceId, now)
                    }
                    activeMotionKey = nextKey
                    lastRepeatAt = now
                    sendSyntheticKey(KeyEvent.ACTION_DOWN, nextKey, ev.deviceId, now)
                } else if (now - lastRepeatAt >= 200L) {
                    lastRepeatAt = now
                    sendSyntheticKey(KeyEvent.ACTION_UP, nextKey, ev.deviceId, now)
                    sendSyntheticKey(KeyEvent.ACTION_DOWN, nextKey, ev.deviceId, now)
                }
                return true
            } else {
                val prevKey = activeMotionKey
                if (prevKey != null) {
                    activeMotionKey = null
                    sendSyntheticKey(KeyEvent.ACTION_UP, prevKey, ev.deviceId, now)
                }
            }
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    private fun sendSyntheticKey(action: Int, keyCode: Int, deviceId: Int, time: Long) {
        val keyEvent = KeyEvent(
            time,
            time,
            action,
            keyCode,
            0,
            0,
            deviceId,
            0,
            KeyEvent.FLAG_SOFT_KEYBOARD,
            InputDevice.SOURCE_GAMEPAD
        )
        super.dispatchKeyEvent(keyEvent)
    }

    private fun isDpadKey(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
            keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
            keyCode == KeyEvent.KEYCODE_DPAD_UP ||
            keyCode == KeyEvent.KEYCODE_DPAD_DOWN
}
