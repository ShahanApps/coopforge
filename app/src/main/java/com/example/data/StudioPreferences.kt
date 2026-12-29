package com.example.data

import android.content.Context
import android.view.KeyEvent
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class EditorSkillLevel(
    val id: String,
    val label: String,
    val badge: String,
    val subtitle: String
) {
    BEGINNER(
        id = "beginner",
        label = "Beginner (Mario Builder 64)",
        badge = "MB64",
        subtitle = "Chunky tool rail, color/shape hotbar & 1-tap stamping for models and levels."
    ),
    ADVANCED(
        id = "advanced",
        label = "Advanced (Blender + Fast64)",
        badge = "BLENDER+F64",
        subtitle = "Outliner hierarchy, G/R/S transform gizmos, N-panel & F3D/Geo macros."
    );

    companion object {
        fun fromId(id: String?): EditorSkillLevel =
            entries.firstOrNull { it.id == id } ?: BEGINNER
    }
}

private val Context.studioDataStore by preferencesDataStore(name = "coopforge_prefs")

enum class CoopDxBindableAction(val label: String, val badge: String, val defaultKeyCode: Int) {
    JUMP("Jump (A)", "A", KeyEvent.KEYCODE_BUTTON_A),
    ATTACK("Attack / Dive (B)", "B", KeyEvent.KEYCODE_BUTTON_B),
    CROUCH("Crouch / Pound (Z)", "Z", KeyEvent.KEYCODE_BUTTON_L2),
    PAUSE("Reset / Pause (START)", "START", KeyEvent.KEYCODE_BUTTON_START),
    CAM_LEFT("Camera Left (C◀)", "C◀", KeyEvent.KEYCODE_BUTTON_L1),
    CAM_RIGHT("Camera Right (C▶)", "C▶", KeyEvent.KEYCODE_BUTTON_R1),
    CUSTOM_MOVE("Custom Move (X)", "X", KeyEvent.KEYCODE_BUTTON_X)
}

data class CoopDxControlsConfig(
    val touchPadEnabled: Boolean = true,
    val touchPadScale: Float = 1.0f,
    val touchPadOpacity: Float = 0.82f,
    val invertCameraY: Boolean = false,
    val cameraSensitivity: Float = 1.0f,
    val jumpKey: Int = CoopDxBindableAction.JUMP.defaultKeyCode,
    val attackKey: Int = CoopDxBindableAction.ATTACK.defaultKeyCode,
    val crouchKey: Int = CoopDxBindableAction.CROUCH.defaultKeyCode,
    val pauseKey: Int = CoopDxBindableAction.PAUSE.defaultKeyCode,
    val camLeftKey: Int = CoopDxBindableAction.CAM_LEFT.defaultKeyCode,
    val camRightKey: Int = CoopDxBindableAction.CAM_RIGHT.defaultKeyCode,
    val customMoveKey: Int = CoopDxBindableAction.CUSTOM_MOVE.defaultKeyCode
) {
    fun keyCodeFor(action: CoopDxBindableAction): Int = when (action) {
        CoopDxBindableAction.JUMP -> jumpKey
        CoopDxBindableAction.ATTACK -> attackKey
        CoopDxBindableAction.CROUCH -> crouchKey
        CoopDxBindableAction.PAUSE -> pauseKey
        CoopDxBindableAction.CAM_LEFT -> camLeftKey
        CoopDxBindableAction.CAM_RIGHT -> camRightKey
        CoopDxBindableAction.CUSTOM_MOVE -> customMoveKey
    }
}

fun formatKeyCodeLabel(keyCode: Int): String = when (keyCode) {
    KeyEvent.KEYCODE_BUTTON_A -> "A"
    KeyEvent.KEYCODE_BUTTON_B -> "B"
    KeyEvent.KEYCODE_BUTTON_X -> "X"
    KeyEvent.KEYCODE_BUTTON_Y -> "Y"
    KeyEvent.KEYCODE_BUTTON_L1 -> "L1 / LB"
    KeyEvent.KEYCODE_BUTTON_R1 -> "R1 / RB"
    KeyEvent.KEYCODE_BUTTON_L2 -> "L2 / LT"
    KeyEvent.KEYCODE_BUTTON_R2 -> "R2 / RT"
    KeyEvent.KEYCODE_BUTTON_THUMBL -> "L3"
    KeyEvent.KEYCODE_BUTTON_THUMBR -> "R3"
    KeyEvent.KEYCODE_BUTTON_START -> "START"
    KeyEvent.KEYCODE_BUTTON_SELECT -> "SELECT"
    KeyEvent.KEYCODE_DPAD_UP -> "D-UP"
    KeyEvent.KEYCODE_DPAD_DOWN -> "D-DOWN"
    KeyEvent.KEYCODE_DPAD_LEFT -> "D-LEFT"
    KeyEvent.KEYCODE_DPAD_RIGHT -> "D-RIGHT"
    else -> KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
}

data class StudioSettings(
    val geminiEnabled: Boolean = false,
    val defaultBigEndian: Boolean = true,
    val defaultDynosZip: Boolean = true,
    val compactHdPack: Boolean = true,
    val showViewportGrid: Boolean = true,
    val showViewportAxes: Boolean = true,
    val skillLevel: EditorSkillLevel = EditorSkillLevel.BEGINNER,
    val coopDxControls: CoopDxControlsConfig = CoopDxControlsConfig()
)

class StudioPreferences(private val context: Context) {
    private object Keys {
        val GEMINI_ENABLED = booleanPreferencesKey("gemini_enabled")
        val BIG_ENDIAN = booleanPreferencesKey("default_big_endian")
        val DYNOS_ZIP = booleanPreferencesKey("default_dynos_zip")
        val COMPACT_HD_PACK = booleanPreferencesKey("compact_hd_pack")
        val SHOW_GRID = booleanPreferencesKey("show_viewport_grid")
        val SHOW_AXES = booleanPreferencesKey("show_viewport_axes")
        val EDITOR_SKILL_LEVEL = stringPreferencesKey("editor_skill_level")

        val TOUCH_PAD_ENABLED = booleanPreferencesKey("coopdx_touch_pad_enabled")
        val TOUCH_PAD_SCALE = floatPreferencesKey("coopdx_touch_pad_scale")
        val TOUCH_PAD_OPACITY = floatPreferencesKey("coopdx_touch_pad_opacity")
        val INVERT_CAM_Y = booleanPreferencesKey("coopdx_invert_cam_y")
        val CAM_SENSITIVITY = floatPreferencesKey("coopdx_cam_sensitivity")
        val KEY_JUMP = intPreferencesKey("coopdx_key_jump")
        val KEY_ATTACK = intPreferencesKey("coopdx_key_attack")
        val KEY_CROUCH = intPreferencesKey("coopdx_key_crouch")
        val KEY_PAUSE = intPreferencesKey("coopdx_key_pause")
        val KEY_CAM_LEFT = intPreferencesKey("coopdx_key_cam_left")
        val KEY_CAM_RIGHT = intPreferencesKey("coopdx_key_cam_right")
        val KEY_CUSTOM_MOVE = intPreferencesKey("coopdx_key_custom_move")
    }

    val settings: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        val controls = CoopDxControlsConfig(
            touchPadEnabled = prefs[Keys.TOUCH_PAD_ENABLED] ?: true,
            touchPadScale = (prefs[Keys.TOUCH_PAD_SCALE] ?: 1.0f).coerceIn(0.8f, 1.3f),
            touchPadOpacity = (prefs[Keys.TOUCH_PAD_OPACITY] ?: 0.82f).coerceIn(0.4f, 1.0f),
            invertCameraY = prefs[Keys.INVERT_CAM_Y] ?: false,
            cameraSensitivity = (prefs[Keys.CAM_SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 2.0f),
            jumpKey = prefs[Keys.KEY_JUMP] ?: CoopDxBindableAction.JUMP.defaultKeyCode,
            attackKey = prefs[Keys.KEY_ATTACK] ?: CoopDxBindableAction.ATTACK.defaultKeyCode,
            crouchKey = prefs[Keys.KEY_CROUCH] ?: CoopDxBindableAction.CROUCH.defaultKeyCode,
            pauseKey = prefs[Keys.KEY_PAUSE] ?: CoopDxBindableAction.PAUSE.defaultKeyCode,
            camLeftKey = prefs[Keys.KEY_CAM_LEFT] ?: CoopDxBindableAction.CAM_LEFT.defaultKeyCode,
            camRightKey = prefs[Keys.KEY_CAM_RIGHT] ?: CoopDxBindableAction.CAM_RIGHT.defaultKeyCode,
            customMoveKey = prefs[Keys.KEY_CUSTOM_MOVE] ?: CoopDxBindableAction.CUSTOM_MOVE.defaultKeyCode
        )
        StudioSettings(
            geminiEnabled = prefs[Keys.GEMINI_ENABLED] ?: false,
            defaultBigEndian = prefs[Keys.BIG_ENDIAN] ?: true,
            defaultDynosZip = prefs[Keys.DYNOS_ZIP] ?: true,
            compactHdPack = prefs[Keys.COMPACT_HD_PACK] ?: true,
            showViewportGrid = prefs[Keys.SHOW_GRID] ?: true,
            showViewportAxes = prefs[Keys.SHOW_AXES] ?: true,
            skillLevel = EditorSkillLevel.fromId(prefs[Keys.EDITOR_SKILL_LEVEL]),
            coopDxControls = controls
        )
    }

    suspend fun setEditorSkillLevel(level: EditorSkillLevel) {
        context.studioDataStore.edit { it[Keys.EDITOR_SKILL_LEVEL] = level.id }
    }

    suspend fun setGeminiEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.GEMINI_ENABLED] = enabled }
    }

    suspend fun setDefaultBigEndian(bigEndian: Boolean) {
        context.studioDataStore.edit { it[Keys.BIG_ENDIAN] = bigEndian }
    }

    suspend fun setDefaultDynosZip(dynosZip: Boolean) {
        context.studioDataStore.edit { it[Keys.DYNOS_ZIP] = dynosZip }
    }

    suspend fun setCompactHdPack(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.COMPACT_HD_PACK] = enabled }
    }

    suspend fun setShowGrid(show: Boolean) {
        context.studioDataStore.edit { it[Keys.SHOW_GRID] = show }
    }

    suspend fun setShowAxes(show: Boolean) {
        context.studioDataStore.edit { it[Keys.SHOW_AXES] = show }
    }

    suspend fun setTouchPadEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.TOUCH_PAD_ENABLED] = enabled }
    }

    suspend fun setTouchPadScale(scale: Float) {
        context.studioDataStore.edit { it[Keys.TOUCH_PAD_SCALE] = scale.coerceIn(0.8f, 1.3f) }
    }

    suspend fun setTouchPadOpacity(opacity: Float) {
        context.studioDataStore.edit { it[Keys.TOUCH_PAD_OPACITY] = opacity.coerceIn(0.4f, 1.0f) }
    }

    suspend fun setInvertCameraY(invert: Boolean) {
        context.studioDataStore.edit { it[Keys.INVERT_CAM_Y] = invert }
    }

    suspend fun setCameraSensitivity(sens: Float) {
        context.studioDataStore.edit { it[Keys.CAM_SENSITIVITY] = sens.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setCoopDxBinding(action: CoopDxBindableAction, keyCode: Int) {
        context.studioDataStore.edit { prefs ->
            when (action) {
                CoopDxBindableAction.JUMP -> prefs[Keys.KEY_JUMP] = keyCode
                CoopDxBindableAction.ATTACK -> prefs[Keys.KEY_ATTACK] = keyCode
                CoopDxBindableAction.CROUCH -> prefs[Keys.KEY_CROUCH] = keyCode
                CoopDxBindableAction.PAUSE -> prefs[Keys.KEY_PAUSE] = keyCode
                CoopDxBindableAction.CAM_LEFT -> prefs[Keys.KEY_CAM_LEFT] = keyCode
                CoopDxBindableAction.CAM_RIGHT -> prefs[Keys.KEY_CAM_RIGHT] = keyCode
                CoopDxBindableAction.CUSTOM_MOVE -> prefs[Keys.KEY_CUSTOM_MOVE] = keyCode
            }
        }
    }

    suspend fun resetCoopDxControls() {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.TOUCH_PAD_ENABLED] = true
            prefs[Keys.TOUCH_PAD_SCALE] = 1.0f
            prefs[Keys.TOUCH_PAD_OPACITY] = 0.82f
            prefs[Keys.INVERT_CAM_Y] = false
            prefs[Keys.CAM_SENSITIVITY] = 1.0f
            prefs[Keys.KEY_JUMP] = CoopDxBindableAction.JUMP.defaultKeyCode
            prefs[Keys.KEY_ATTACK] = CoopDxBindableAction.ATTACK.defaultKeyCode
            prefs[Keys.KEY_CROUCH] = CoopDxBindableAction.CROUCH.defaultKeyCode
            prefs[Keys.KEY_PAUSE] = CoopDxBindableAction.PAUSE.defaultKeyCode
            prefs[Keys.KEY_CAM_LEFT] = CoopDxBindableAction.CAM_LEFT.defaultKeyCode
            prefs[Keys.KEY_CAM_RIGHT] = CoopDxBindableAction.CAM_RIGHT.defaultKeyCode
            prefs[Keys.KEY_CUSTOM_MOVE] = CoopDxBindableAction.CUSTOM_MOVE.defaultKeyCode
        }
    }
}
