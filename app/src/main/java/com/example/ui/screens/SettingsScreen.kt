package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.StudioSettings
import com.example.input.GamepadState
import com.example.input.LocalGamepadState
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    isHorizontal: Boolean = true,
    onSetGeminiEnabled: (Boolean) -> Unit,
    onSetBigEndian: (Boolean) -> Unit,
    onSetDynosZip: (Boolean) -> Unit,
    onSetCompactHdPack: (Boolean) -> Unit,
    onSetShowGrid: (Boolean) -> Unit,
    onSetShowAxes: (Boolean) -> Unit,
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
                "When turned on, adds a sparkle button to draft SM64 level layouts, bone keyframe animations, Texture DSL scripts, Moveset Lua actions, and answer modding questions.",
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextSecondary
            )
        }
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
                Text("Configure optional AI, hardware controllers, binary defaults, and viewport overlays.", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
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
                    gamepadCard()
                    geminiCard()
                    apkCard()
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    exportCard()
                    viewportCard()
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
                    Text("Configure optional AI, hardware controllers, binary defaults, and viewport overlays.", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                }
            }
            item { gamepadCard() }
            item { geminiCard() }
            item { exportCard() }
            item { viewportCard() }
            item { apkCard() }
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
            "Sticks: Orbit 3D · LT/RT: Zoom · R3: Reset cam · A: Play/Pause · B: Back · X: Upscale / Onion · Y: Vanilla Levels · LB/RB: Undo/Redo or Tab · D-Pad L/R: Scrub frame · START: Export · SELECT: Guide",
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
