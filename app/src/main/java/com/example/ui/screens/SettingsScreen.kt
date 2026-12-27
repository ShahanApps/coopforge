package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.StudioSettings
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    onSetGeminiEnabled: (Boolean) -> Unit,
    onSetBigEndian: (Boolean) -> Unit,
    onSetDynosZip: (Boolean) -> Unit,
    onSetShowGrid: (Boolean) -> Unit,
    onSetShowAxes: (Boolean) -> Unit,
    onOpenApkGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Studio Settings", style = MaterialTheme.typography.headlineSmall, color = StudioTextPrimary)
                Text("Configure optional AI, binary defaults, and viewport overlays.", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
            }
        }

        // Prominent Optional Gemini Toggle Card
        item {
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
                    "When turned on, adds a sparkle button to draft SM64 level layouts, bone keyframe animations, and answer Character Select Lua/C questions.",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTextSecondary
                )
            }
        }

        // Export Defaults
        item {
            StudioCardPanel {
                Text("Export Defaults", style = MaterialTheme.typography.titleMedium, color = StudioCyan)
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

        // Viewport Display
        item {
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

        // APK Build Guide
        item {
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
