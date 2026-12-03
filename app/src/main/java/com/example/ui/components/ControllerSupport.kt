package com.example.ui.components

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

enum class ShelfActionTile {
    ADD_APP,
    LIBRARY
}

enum class HomeFocusZone {
    TOP_BAR,
    SHELF,
    HERO
}

@Composable
fun rememberIsControllerConnected(): Boolean {
    val context = LocalContext.current
    var connected by remember { mutableStateOf(hasGameController(context)) }

    DisposableEffect(context) {
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) {
                connected = hasGameController(context)
            }

            override fun onInputDeviceRemoved(deviceId: Int) {
                connected = hasGameController(context)
            }

            override fun onInputDeviceChanged(deviceId: Int) {
                connected = hasGameController(context)
            }
        }
        inputManager?.registerInputDeviceListener(listener, null)
        onDispose {
            inputManager?.unregisterInputDeviceListener(listener)
        }
    }

    return connected
}

private fun hasGameController(context: Context): Boolean {
    val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager ?: return false
    return inputManager.inputDeviceIds.any { id ->
        if (id < 0) return@any false
        val device = inputManager.getInputDevice(id) ?: return@any false
        val sources = device.sources
        val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        val isJoystick = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        (isGamepad || isJoystick) && !device.isVirtual
    }
}

@Composable
fun rememberConsoleFocusInteraction(): Pair<MutableInteractionSource, Boolean> {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    return interactionSource to isFocused
}
