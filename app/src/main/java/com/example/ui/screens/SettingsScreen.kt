package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CoopDxBindableAction
import com.example.data.CoopDxControlsConfig
import com.example.data.EditorSkillLevel
import com.example.data.StudioSettings
import com.example.data.formatKeyCodeLabel
import com.example.input.GamepadController
import com.example.input.GamepadState
import com.example.input.LocalGamepadState
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    isHorizontal: Boolean = true,
    gamepadController: GamepadController? = null,
    onSetGeminiEnabled: (Boolean) -> Unit,
    onSetBigEndian: (Boolean) -> Unit,
    onSetDynosZip: (Boolean) -> Unit,
    onSetCompactHdPack: (Boolean) -> Unit,
    onSetShowGrid: (Boolean) -> Unit,
    onSetShowAxes: (Boolean) -> Unit,
    onSetSkillLevel: (EditorSkillLevel) -> Unit = {},
    onSetTouchPadEnabled: (Boolean) -> Unit = {},
    onSetTouchPadScale: (Float) -> Unit = {},
    onSetTouchPadOpacity: (Float) -> Unit = {},
    onSetInvertCameraY: (Boolean) -> Unit = {},
    onSetCameraSensitivity: (Float) -> Unit = {},
    onSetCoopDxBinding: (CoopDxBindableAction, Int) -> Unit = { _, _ -> },
    onResetCoopDxControls: () -> Unit = {},
    onOpenApkGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gamepadState by LocalGamepadState.current.collectAsStateWithLifecycle()

    val geminiCard: @Composable () -> Unit = {
        StudioCardPanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(26.dp))
                    Column {
                        Text("Enable Gemini Assistant", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                        Text(
                            if (settings.geminiEnabled) "Active via Firebase AI Logic (no API key needed)" else "Off — studio runs 100% offline with AI hidden",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (settings.geminiEnabled) StudioEmerald else StudioTextSecondary
                        )
                    }
                }
                Switch(
                    checked = settings.geminiEnabled,
                    onCheckedChange = onSetGeminiEnabled,
                    colors = SwitchDefaults.colors(checkedTrackColor = StudioAmber),
                    modifier = Modifier.testTag("settings_gemini_toggle")
                )
            }
            Text(
                "When turned on, adds a sparkle button to draft SM64 level layouts, bone keyframe animations, Texture DSL scripts, Mod Maker Lua scripts, and answer modding questions.",
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextSecondary
            )
        }
    }

    val coopControlsCard: @Composable () -> Unit = {
        CoopDxControlsCard(
            config = settings.coopDxControls,
            gamepadController = gamepadController,
            onSetTouchPadEnabled = onSetTouchPadEnabled,
            onSetTouchPadScale = onSetTouchPadScale,
            onSetTouchPadOpacity = onSetTouchPadOpacity,
            onSetInvertCameraY = onSetInvertCameraY,
            onSetCameraSensitivity = onSetCameraSensitivity,
            onSetBinding = onSetCoopDxBinding,
            onResetDefaults = onResetCoopDxControls
        )
    }

    val skillCard: @Composable () -> Unit = {
        SkillLevelSettingsCard(
            current = settings.skillLevel,
            onSelect = onSetSkillLevel
        )
    }

    val gamepadCard: @Composable () -> Unit = {
        GamepadSettingsCard(state = gamepadState)
    }

    val exportCard: @Composable () -> Unit = {
        StudioCardPanel {
            Text("Export Defaults", style = MaterialTheme.typography.titleMedium, color = StudioCyan)
            SettingToggleRow(
                title = "Compact HD Pack (Render96 Style)",
                subtitle = "Uses CI4/CI8 indexed textures, shared meshes, vertex/anim pooling, dedup & Deflate-9 trailers.",
                checked = settings.compactHdPack,
                tag = "settings_compact_hd_toggle",
                onChange = onSetCompactHdPack
            )
            SettingToggleRow(
                title = "Big-Endian Binary (N64 Standard)",
                subtitle = "Toggle off for little-endian PC binary byte order.",
                checked = settings.defaultBigEndian,
                tag = "settings_endian_toggle",
                onChange = onSetBigEndian
            )
            SettingToggleRow(
                title = "Prefer DynOS Pack (.bin ZIP)",
                subtitle = "Package C source, binary, and audio into a DynOS .bin archive.",
                checked = settings.defaultDynosZip,
                tag = "settings_dynos_toggle",
                onChange = onSetDynosZip
            )
        }
    }

    val viewportCard: @Composable () -> Unit = {
        StudioCardPanel {
            Text("3D Viewport", style = MaterialTheme.typography.titleMedium, color = StudioCyan)
            SettingToggleRow(
                title = "Show Ground Grid",
                subtitle = "Display reference coordinate grid under levels and rigs.",
                checked = settings.showViewportGrid,
                tag = "settings_grid_toggle",
                onChange = onSetShowGrid
            )
            SettingToggleRow(
                title = "Show XYZ Axis Gizmo",
                subtitle = "Color-coded Red (X), Green (Y), Cyan (Z) origin arrows.",
                checked = settings.showViewportAxes,
                tag = "settings_axes_toggle",
                onChange = onSetShowAxes
            )
        }
    }

    val apkCard: @Composable () -> Unit = {
        StudioCardPanel {
            Text("APK Build & GitHub Actions", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
            Text(
                "This project includes .github/workflows/android-build.yml to automatically compile and upload app-debug.apk on push or manual trigger.",
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextSecondary
            )
            Button(
                onClick = onOpenApkGuide,
                colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                modifier = Modifier.fillMaxWidth().testTag("settings_apk_guide_button")
            ) {
                Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("View APK Workflow Guide")
            }
        }
    }

    if (isHorizontal) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text("Studio Settings", style = MaterialTheme.typography.headlineSmall, color = StudioTextPrimary)
                Text("Configure CoopDX preview controls, optional AI, hardware controllers, and export defaults.", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    coopControlsCard()
                    gamepadCard()
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    skillCard()
                    geminiCard()
                    exportCard()
                    viewportCard()
                    apkCard()
                }
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text("Studio Settings", style = MaterialTheme.typography.headlineSmall, color = StudioTextPrimary)
                    Text("Configure skill workflow, CoopDX preview controls, optional AI, and export defaults.", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                }
            }
            item { skillCard() }
            item { coopControlsCard() }
            item { gamepadCard() }
            item { geminiCard() }
            item { exportCard() }
            item { viewportCard() }
            item { apkCard() }
        }
    }
}

@Composable
private fun SkillLevelSettingsCard(
    current: EditorSkillLevel,
    onSelect: (EditorSkillLevel) -> Unit
) {
    StudioCardPanel {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Tune, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(22.dp))
            Column {
                Text("Editor Skill & UI Mode", style = MaterialTheme.typography.titleMedium, color = StudioAmber)
                Text(
                    "Applies to both Model/Actor and Level Editors",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTextSecondary
                )
            }
        }
        EditorSkillLevel.entries.forEach { level ->
            val selected = current == level
            val accent = if (level == EditorSkillLevel.BEGINNER) StudioCyan else StudioAmber
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) accent.copy(alpha = 0.14f) else StudioObsidian)
                    .border(
                        if (selected) 1.5.dp else 1.dp,
                        if (selected) accent else StudioBorder.copy(alpha = 0.7f),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(level) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("skill_${level.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(level.label, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                        Surface(
                            color = accent.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                level.badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(level.subtitle, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                }
                if (selected) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected mode", tint = accent, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun CoopDxControlsCard(
    config: CoopDxControlsConfig,
    gamepadController: GamepadController?,
    onSetTouchPadEnabled: (Boolean) -> Unit,
    onSetTouchPadScale: (Float) -> Unit,
    onSetTouchPadOpacity: (Float) -> Unit,
    onSetInvertCameraY: (Boolean) -> Unit,
    onSetCameraSensitivity: (Float) -> Unit,
    onSetBinding: (CoopDxBindableAction, Int) -> Unit,
    onResetDefaults: () -> Unit
) {
    var listeningAction by remember { mutableStateOf<CoopDxBindableAction?>(null) }

    DisposableEffect(listeningAction, gamepadController) {
        if (listeningAction != null && gamepadController != null) {
            val target = listeningAction!!
            gamepadController.setRawKeyCapture { keyCode ->
                onSetBinding(target, keyCode)
                listeningAction = null
            }
        } else {
            gamepadController?.setRawKeyCapture(null)
        }
        onDispose {
            gamepadController?.setRawKeyCapture(null)
        }
    }

    StudioCardPanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(24.dp))
                Column {
                    Text("CoopDX Preview Controls", style = MaterialTheme.typography.titleMedium, color = StudioCyan)
                    Text(
                        "Shared by Mod Maker & .z64 Port live preview",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextSecondary
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    listeningAction = null
                    onResetDefaults()
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("settings_coopdx_reset_button")
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset controls", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset", style = MaterialTheme.typography.labelSmall)
            }
        }

        SettingToggleRow(
            title = "On-Screen N64 Touch Pad",
            subtitle = "Show virtual analog stick and A/B/Z/C/X buttons in Preview.",
            checked = config.touchPadEnabled,
            tag = "settings_touch_pad_toggle",
            onChange = onSetTouchPadEnabled
        )

        if (config.touchPadEnabled) {
            PrecisionSlider(
                label = "Touch Pad Scale",
                value = config.touchPadScale,
                range = 0.8f..1.3f,
                readout = "${(config.touchPadScale * 100).toInt()}%",
                accent = StudioCyan,
                onValueChange = onSetTouchPadScale
            )
            PrecisionSlider(
                label = "Touch Pad Opacity",
                value = config.touchPadOpacity,
                range = 0.4f..1.0f,
                readout = "${(config.touchPadOpacity * 100).toInt()}%",
                accent = StudioAmber,
                onValueChange = onSetTouchPadOpacity
            )
        }

        SettingToggleRow(
            title = "Invert Camera Y",
            subtitle = "Flip vertical pitch while orbiting in Preview.",
            checked = config.invertCameraY,
            tag = "settings_invert_cam_y_toggle",
            onChange = onSetInvertCameraY
        )
        PrecisionSlider(
            label = "Camera Sensitivity",
            value = config.cameraSensitivity,
            range = 0.5f..2.0f,
            readout = "${"%.1f".format(config.cameraSensitivity)}×",
            accent = StudioEmerald,
            onValueChange = onSetCameraSensitivity
        )

        Text("Physical Gamepad Bindings", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
        Text(
            if (listeningAction != null) "Press any controller button for ${listeningAction!!.label} (tap row to cancel)."
            else "Tap an action below to rebind it to a physical controller button.",
            style = MaterialTheme.typography.labelSmall,
            color = if (listeningAction != null) StudioAmber else StudioTextSecondary
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CoopDxBindableAction.entries.forEach { action ->
                val isListening = listeningAction == action
                val keyLabel = if (isListening) "Listening..." else formatKeyCodeLabel(config.keyCodeFor(action))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isListening) StudioAmber.copy(alpha = 0.16f) else StudioObsidian)
                        .border(
                            1.dp,
                            if (isListening) StudioAmber else StudioBorder.copy(alpha = 0.7f),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            listeningAction = if (isListening) null else action
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("bind_${action.name.lowercase()}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(action.label, style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
                    Surface(
                        color = if (isListening) StudioAmber else StudioCyanContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            keyLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isListening) Color(0xFF281400) else StudioCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GamepadSettingsCard(state: GamepadState) {
    StudioCardPanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    Icons.Rounded.Gamepad,
                    contentDescription = "Controller status",
                    tint = if (state.isConnected) StudioEmerald else StudioTextSecondary,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text("Controller / Gamepad", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                    Text(
                        if (state.isConnected) state.deviceName ?: "Gamepad connected" else "Connect Xbox, PlayStation, or Bluetooth gamepad",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.isConnected) StudioEmerald else StudioTextSecondary
                    )
                }
            }
            state.lastButtonLabel?.let { lbl ->
                Surface(
                    color = StudioCyan.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.border(1.dp, StudioCyan.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                ) {
                    Text(
                        lbl,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = StudioCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Live stick visualizer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioObsidian, RoundedCornerShape(10.dp))
                .border(1.dp, StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StickDial(label = "L-Stick", x = state.leftX, y = state.leftY, accent = StudioCyan)
            StickDial(label = "R-Stick", x = state.rightX, y = state.rightY, accent = StudioAmber)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("LT ${(state.leftTrigger * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                Text("RT ${(state.rightTrigger * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = StudioAmber)
            }
        }

        Text(
            "In Preview: Left Stick moves · Right Stick orbits · Bound buttons trigger A/B/Z/C/X/START.\nIn Editors: Sticks orbit 3D · LT/RT zoom · A play/pause · B back · LB/RB undo/redo.",
            style = MaterialTheme.typography.labelSmall,
            color = StudioTextSecondary
        )
    }
}

@Composable
private fun StickDial(label: String, x: Float, y: Float, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Canvas(modifier = Modifier.size(44.dp)) {
            val r = size.minDimension * 0.45f
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            drawCircle(StudioBorder, radius = r, center = c, style = Stroke(2f))
            drawLine(StudioBorder.copy(alpha = 0.45f), Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1f)
            drawLine(StudioBorder.copy(alpha = 0.45f), Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1f)
            drawCircle(
                color = accent,
                radius = 5.5f,
                center = Offset(c.x + x.coerceIn(-1f, 1f) * (r - 6f), c.y + y.coerceIn(-1f, 1f) * (r - 6f))
            )
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = StudioTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.testTag(tag))
    }
}
