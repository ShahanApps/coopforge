package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.data.ActorDocument
import com.example.data.MovesetAction
import com.example.data.StudioProject
import com.example.data.buildMovesetLua
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

private val TRIGGER_BUTTONS = listOf("Y_BUTTON", "X_BUTTON", "B_BUTTON", "Z_TRIG", "L_TRIG", "A_BUTTON")
private val MOVE_SOUNDS = listOf(
    "CHAR_SOUND_HOOHOO",
    "CHAR_SOUND_YAHOO",
    "CHAR_SOUND_PUNCH_HOO",
    "CHAR_SOUND_PUNCH_YAH",
    "CHAR_SOUND_WAH2",
    "CHAR_SOUND_OKEY_DOKEY"
)

private data class MovePreset(
    val name: String,
    val actionId: String,
    val button: String,
    val fVel: Float,
    val yVel: Float,
    val sound: String
)

private val MOVE_PRESETS = listOf(
    MovePreset("Air Dash", "ACT_CUSTOM_DASH", "Y_BUTTON", 56f, 12f, "CHAR_SOUND_HOOHOO"),
    MovePreset("Super Jump", "ACT_SUPER_JUMP", "X_BUTTON", 16f, 64f, "CHAR_SOUND_YAHOO"),
    MovePreset("Ground Slam", "ACT_GROUND_SLAM", "Z_TRIG", 4f, -68f, "CHAR_SOUND_PUNCH_HOO"),
    MovePreset("Float Hover", "ACT_FLOAT_HOVER", "L_TRIG", 28f, 6f, "CHAR_SOUND_WAH2")
)

@Composable
fun MovesetMakerPanel(
    project: StudioProject,
    geminiEnabled: Boolean,
    onAddMoveset: (MovesetAction) -> Unit,
    onUpdateMoveset: (MovesetAction) -> Unit,
    onDeleteMoveset: (String) -> Unit,
    onAskGeminiMoveset: () -> Unit
) {
    val actor = project.actor ?: ActorDocument()
    var selectedId by remember(project.id, actor.movesets.size) {
        mutableStateOf(actor.movesets.firstOrNull()?.id)
    }
    val active = actor.movesets.firstOrNull { it.id == selectedId } ?: actor.movesets.firstOrNull()
    var codeDraft by remember(active?.id) {
        mutableStateOf(active?.luaCode?.ifBlank { buildMovesetLua(project.symbolName, active) }.orEmpty())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Moveset (${actor.movesets.size})", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (geminiEnabled) {
                        OutlinedButton(
                            onClick = onAskGeminiMoveset,
                            modifier = Modifier.testTag("moveset_ask_gemini_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Gemini", color = StudioAmber)
                        }
                    }
                    Button(
                        onClick = {
                            val mv = MovesetAction(
                                name = "Air Dash",
                                actionId = "ACT_CUSTOM_DASH_${actor.movesets.size + 1}",
                                animRef = actor.animations.firstOrNull()?.name.orEmpty()
                            )
                            val withLua = mv.copy(luaCode = buildMovesetLua(project.symbolName, mv))
                            onAddMoveset(withLua)
                            selectedId = withLua.id
                            codeDraft = withLua.luaCode
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                        modifier = Modifier.testTag("add_moveset_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }
        }

        // Quick Move Presets
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(MOVE_PRESETS) { p ->
                    OutlinedButton(
                        onClick = {
                            val mv = MovesetAction(
                                name = p.name,
                                actionId = p.actionId,
                                triggerButton = p.button,
                                forwardVel = p.fVel,
                                upwardVel = p.yVel,
                                animRef = actor.animations.firstOrNull()?.name.orEmpty(),
                                soundRef = p.sound
                            )
                            val withLua = mv.copy(luaCode = buildMovesetLua(project.symbolName, mv))
                            onAddMoveset(withLua)
                            selectedId = withLua.id
                            codeDraft = withLua.luaCode
                        }
                    ) {
                        Text("+ ${p.name}", maxLines = 1)
                    }
                }
            }
        }

        if (actor.movesets.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(actor.movesets, key = { it.id }) { mv ->
                        FilterChip(
                            selected = mv.id == active?.id,
                            onClick = {
                                selectedId = mv.id
                                codeDraft = mv.luaCode.ifBlank { buildMovesetLua(project.symbolName, mv) }
                            },
                            label = { Text("${mv.name} [${mv.triggerButton.substringBefore('_')}]") }
                        )
                    }
                }
            }
        }

        if (active == null) {
            item {
                StudioCardPanel {
                    Text("No custom moves yet", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                    Text(
                        "Tap a preset above, code your own sm64coopdx Lua action (allocate_mario_action + hook_event), or ask Gemini to script a move for your character. Test every move live in the Preview tab!",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                }
            }
        } else {
            item {
                StudioCardPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Action Properties", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                        IconButton(onClick = { onDeleteMoveset(active.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete move", tint = StudioRuby)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = active.name,
                            onValueChange = { onUpdateMoveset(active.copy(name = it)) },
                            label = { Text("Move Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = active.actionId,
                            onValueChange = { onUpdateMoveset(active.copy(actionId = it.uppercase())) },
                            label = { Text("Action ID") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text("Trigger Button", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TRIGGER_BUTTONS) { btn ->
                            FilterChip(
                                selected = active.triggerButton == btn,
                                onClick = { onUpdateMoveset(active.copy(triggerButton = btn)) },
                                label = { Text(btn.substringBefore('_')) }
                            )
                        }
                    }
                    PrecisionSlider("Forward Vel", active.forwardVel, 0f..100f, "${active.forwardVel.toInt()}", StudioCyan) {
                        onUpdateMoveset(active.copy(forwardVel = it))
                    }
                    PrecisionSlider("Upward Vel", active.upwardVel, -80f..80f, "${active.upwardVel.toInt()}", StudioEmerald) {
                        onUpdateMoveset(active.copy(upwardVel = it))
                    }
                    if (actor.animations.isNotEmpty()) {
                        Text("Linked Animation", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(actor.animations, key = { it.id }) { clip ->
                                FilterChip(
                                    selected = active.animRef == clip.name,
                                    onClick = { onUpdateMoveset(active.copy(animRef = clip.name)) },
                                    label = { Text(clip.name) }
                                )
                            }
                        }
                    }
                    Text("Voice SFX", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MOVE_SOUNDS) { s ->
                            FilterChip(
                                selected = active.soundRef == s,
                                onClick = { onUpdateMoveset(active.copy(soundRef = s)) },
                                label = { Text(s.removePrefix("CHAR_SOUND_")) }
                            )
                        }
                    }
                }
            }

            item {
                StudioCardPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("moveset.lua Script", style = MaterialTheme.typography.titleSmall, color = StudioEmerald)
                        OutlinedButton(
                            onClick = {
                                val regen = buildMovesetLua(project.symbolName, active)
                                codeDraft = regen
                                onUpdateMoveset(active.copy(luaCode = regen))
                            }
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sync Lua")
                        }
                    }
                    OutlinedTextField(
                        value = codeDraft,
                        onValueChange = {
                            codeDraft = it
                            onUpdateMoveset(active.copy(luaCode = it))
                        },
                        textStyle = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        minLines = 7,
                        maxLines = 14,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioObsidian, RoundedCornerShape(10.dp))
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                            .testTag("moveset_lua_input")
                    )
                    if (geminiEnabled) {
                        Button(
                            onClick = onAskGeminiMoveset,
                            colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate Move with Gemini")
                        }
                    }
                }
            }
        }
    }
}
