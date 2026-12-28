package com.example.input

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

enum class GamepadAction(val badge: String, val description: String) {
    CONFIRM("A", "Play/Pause anim or open action"),
    BACK("B", "Back to Hub or close dialog"),
    PRIMARY_ALT("X", "Upscale (Level) / Onion Skin (Model)"),
    SECONDARY_ALT("Y", "Vanilla Levels / Reset Camera"),
    LEFT_BUMPER("LB", "Undo / Previous screen"),
    RIGHT_BUMPER("RB", "Redo / Next screen"),
    START("START", "Export active project"),
    SELECT("SELECT", "Open Starter Guide"),
    RESET_CAM("R3", "Reset 3D Viewport camera"),
    DPAD_LEFT("←", "Prev animation frame"),
    DPAD_RIGHT("→", "Next animation frame"),
    DPAD_UP("↑", "Layer up / Scroll up"),
    DPAD_DOWN("↓", "Layer down / Scroll down")
}

data class GamepadState(
    val isConnected: Boolean = false,
    val deviceName: String? = null,
    val leftX: Float = 0f,
    val leftY: Float = 0f,
    val rightX: Float = 0f,
    val rightY: Float = 0f,
    val leftTrigger: Float = 0f,
    val rightTrigger: Float = 0f,
    val lastButtonLabel: String? = null,
    val resetCameraTick: Int = 0,
    val pressedKeyCodes: Set<Int> = emptySet(),
    val lastRawKeyCode: Int? = null
)

val LocalGamepadState = staticCompositionLocalOf<StateFlow<GamepadState>> {
    MutableStateFlow(GamepadState())
}

/**
 * Hardware controller / gamepad manager using native Android InputManager,
 * KeyEvent, and MotionEvent APIs. Zero permissions required.
 */
class GamepadController(context: Context) : InputManager.InputDeviceListener {
    private val inputManager = context.getSystemService(InputManager::class.java)

    private val _state = MutableStateFlow(GamepadState())
    val state: StateFlow<GamepadState> = _state.asStateFlow()

    private val _actions = MutableSharedFlow<GamepadAction>(extraBufferCapacity = 16)
    val actions: SharedFlow<GamepadAction> = _actions.asSharedFlow()

    private var hatX = 0f
    private var hatY = 0f
    private var rawKeyCaptureCallback: ((Int) -> Unit)? = null
    var suppressGlobalShortcuts: Boolean = false

    fun setRawKeyCapture(callback: ((Int) -> Unit)?) {
        rawKeyCaptureCallback = callback
    }

    fun start() {
        refreshConnectedDevice()
        inputManager?.registerInputDeviceListener(this, null)
    }

    fun stop() {
        inputManager?.unregisterInputDeviceListener(this)
    }

    override fun onInputDeviceAdded(deviceId: Int) = refreshConnectedDevice()
    override fun onInputDeviceRemoved(deviceId: Int) = refreshConnectedDevice()
    override fun onInputDeviceChanged(deviceId: Int) = refreshConnectedDevice()

    fun refreshConnectedDevice() {
        val ids = inputManager?.inputDeviceIds ?: InputDevice.getDeviceIds()
        var found: InputDevice? = null
        for (id in ids) {
            val dev = InputDevice.getDevice(id) ?: continue
            if (isGamepadDevice(dev)) {
                found = dev
                break
            }
        }
        _state.value = _state.value.copy(
            isConnected = found != null,
            deviceName = found?.name
        )
    }

    fun handleKeyDown(event: KeyEvent): Boolean {
        val fromPad = isFromGamepad(event.source)
        val isRemappableKey = fromPad || isKnownGamepadKey(event.keyCode)

        // Interactive button remapping in Settings intercepts next press
        val capture = rawKeyCaptureCallback
        if (capture != null && isRemappableKey && event.repeatCount == 0 && event.keyCode != KeyEvent.KEYCODE_BACK) {
            rawKeyCaptureCallback = null
            _state.value = _state.value.copy(
                isConnected = true,
                deviceName = event.device?.name ?: _state.value.deviceName,
                lastRawKeyCode = event.keyCode,
                lastButtonLabel = com.example.data.formatKeyCodeLabel(event.keyCode)
            )
            capture(event.keyCode)
            return true
        }

        if (isRemappableKey) {
            val cur = _state.value
            val label = com.example.data.formatKeyCodeLabel(event.keyCode)
            _state.value = cur.copy(
                isConnected = true,
                deviceName = event.device?.name ?: cur.deviceName,
                pressedKeyCodes = cur.pressedKeyCodes + event.keyCode,
                lastRawKeyCode = event.keyCode,
                lastButtonLabel = label
            )
        }

        if (suppressGlobalShortcuts && isRemappableKey && event.keyCode != KeyEvent.KEYCODE_BACK) {
            return true
        }

        val action = when (event.keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> GamepadAction.CONFIRM
            KeyEvent.KEYCODE_BUTTON_B -> GamepadAction.BACK
            KeyEvent.KEYCODE_BUTTON_X -> GamepadAction.PRIMARY_ALT
            KeyEvent.KEYCODE_BUTTON_Y -> GamepadAction.SECONDARY_ALT
            KeyEvent.KEYCODE_BUTTON_L1 -> GamepadAction.LEFT_BUMPER
            KeyEvent.KEYCODE_BUTTON_R1 -> GamepadAction.RIGHT_BUMPER
            KeyEvent.KEYCODE_BUTTON_START -> GamepadAction.START
            KeyEvent.KEYCODE_BUTTON_SELECT -> GamepadAction.SELECT
            KeyEvent.KEYCODE_BUTTON_THUMBR -> GamepadAction.RESET_CAM
            KeyEvent.KEYCODE_DPAD_LEFT -> if (fromPad) GamepadAction.DPAD_LEFT else null
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (fromPad) GamepadAction.DPAD_RIGHT else null
            KeyEvent.KEYCODE_DPAD_UP -> if (fromPad) GamepadAction.DPAD_UP else null
            KeyEvent.KEYCODE_DPAD_DOWN -> if (fromPad) GamepadAction.DPAD_DOWN else null
            else -> null
        } ?: return isRemappableKey

        if (event.repeatCount == 0 || action == GamepadAction.DPAD_LEFT || action == GamepadAction.DPAD_RIGHT) {
            val cur = _state.value
            val devName = event.device?.name ?: cur.deviceName
            _state.value = cur.copy(
                isConnected = true,
                deviceName = devName,
                lastButtonLabel = action.badge,
                resetCameraTick = if (action == GamepadAction.RESET_CAM) cur.resetCameraTick + 1 else cur.resetCameraTick
            )
            _actions.tryEmit(action)
        }
        return true
    }

    fun handleKeyUp(event: KeyEvent): Boolean {
        val fromPad = isFromGamepad(event.source)
        val isRemappableKey = fromPad || isKnownGamepadKey(event.keyCode)
        if (isRemappableKey) {
            val cur = _state.value
            _state.value = cur.copy(pressedKeyCodes = cur.pressedKeyCodes - event.keyCode)
            return true
        }
        return false
    }

    private fun isKnownGamepadKey(keyCode: Int): Boolean = when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_A,
        KeyEvent.KEYCODE_BUTTON_B,
        KeyEvent.KEYCODE_BUTTON_X,
        KeyEvent.KEYCODE_BUTTON_Y,
        KeyEvent.KEYCODE_BUTTON_L1,
        KeyEvent.KEYCODE_BUTTON_R1,
        KeyEvent.KEYCODE_BUTTON_L2,
        KeyEvent.KEYCODE_BUTTON_R2,
        KeyEvent.KEYCODE_BUTTON_THUMBL,
        KeyEvent.KEYCODE_BUTTON_THUMBR,
        KeyEvent.KEYCODE_BUTTON_START,
        KeyEvent.KEYCODE_BUTTON_SELECT,
        KeyEvent.KEYCODE_BUTTON_C,
        KeyEvent.KEYCODE_BUTTON_Z -> true
        else -> false
    }

    fun handleMotionEvent(event: MotionEvent): Boolean {
        if (!isFromGamepad(event.source) || event.action != MotionEvent.ACTION_MOVE) {
            return false
        }
        val dev = event.device
        val lx = applyDeadzone(getCenteredAxis(event, dev, MotionEvent.AXIS_X))
        val ly = applyDeadzone(getCenteredAxis(event, dev, MotionEvent.AXIS_Y))

        val rawRx = getCenteredAxis(event, dev, MotionEvent.AXIS_Z)
            .let { if (abs(it) < 0.05f) getCenteredAxis(event, dev, MotionEvent.AXIS_RX) else it }
        val rawRy = getCenteredAxis(event, dev, MotionEvent.AXIS_RZ)
            .let { if (abs(it) < 0.05f) getCenteredAxis(event, dev, MotionEvent.AXIS_RY) else it }
        val rx = applyDeadzone(rawRx)
        val ry = applyDeadzone(rawRy)

        val lt = maxOf(
            event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_BRAKE)
        ).coerceIn(0f, 1f).let { if (it < 0.08f) 0f else it }
        val rt = maxOf(
            event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_GAS)
        ).coerceIn(0f, 1f).let { if (it < 0.08f) 0f else it }

        val newHatX = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_HAT_X), 0.5f)
        val newHatY = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_HAT_Y), 0.5f)
        if (newHatX < -0.5f && hatX >= -0.5f) emitAction(GamepadAction.DPAD_LEFT, dev?.name)
        if (newHatX > 0.5f && hatX <= 0.5f) emitAction(GamepadAction.DPAD_RIGHT, dev?.name)
        if (newHatY < -0.5f && hatY >= -0.5f) emitAction(GamepadAction.DPAD_UP, dev?.name)
        if (newHatY > 0.5f && hatY <= 0.5f) emitAction(GamepadAction.DPAD_DOWN, dev?.name)
        hatX = newHatX
        hatY = newHatY

        _state.value = _state.value.copy(
            isConnected = true,
            deviceName = dev?.name ?: _state.value.deviceName,
            leftX = lx,
            leftY = ly,
            rightX = rx,
            rightY = ry,
            leftTrigger = lt,
            rightTrigger = rt
        )
        return true
    }

    fun triggerResetCameraFromUi() {
        val cur = _state.value
        _state.value = cur.copy(resetCameraTick = cur.resetCameraTick + 1, lastButtonLabel = "Y")
    }

    private fun emitAction(action: GamepadAction, deviceName: String?) {
        _state.value = _state.value.copy(
            isConnected = true,
            deviceName = deviceName ?: _state.value.deviceName,
            lastButtonLabel = action.badge
        )
        _actions.tryEmit(action)
    }

    private fun isGamepadDevice(dev: InputDevice): Boolean {
        val src = dev.sources
        val hasGame = (src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        val hasJoy = (src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        return (hasGame || hasJoy) && !dev.isVirtual
    }

    private fun isFromGamepad(source: Int): Boolean {
        val hasGame = (source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        val hasJoy = (source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        return hasGame || hasJoy
    }

    private fun getCenteredAxis(event: MotionEvent, device: InputDevice?, axis: Int): Float {
        val range = device?.getMotionRange(axis, event.source) ?: return event.getAxisValue(axis)
        val value = event.getAxisValue(axis)
        return if (abs(value) > range.flat) value else 0f
    }

    private fun applyDeadzone(v: Float, deadzone: Float = 0.14f): Float {
        if (abs(v) < deadzone) return 0f
        return ((abs(v) - deadzone) / (1f - deadzone)) * if (v < 0f) -1f else 1f
    }
}
