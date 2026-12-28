package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.codec.AVAILABLE_COOP_HOOKS
import com.example.codec.LUA_TRIGGER_BUTTONS
import com.example.codec.LuaScriptConfig
import com.example.codec.LuaScriptGenerator
import com.example.codec.LuaScriptPreset
import com.example.codec.ModPackCodec
import com.example.codec.STANDALONE_LUA_SNIPPETS
import com.example.data.sanitizeSymbolName
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioSlate
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun ScriptGeneratorScreen(
    config: LuaScriptConfig,
    code: String,
    geminiEnabled: Boolean,
    geminiLoading: Boolean,
    geminiError: String?,
    geminiSummary: String?,
    isHorizontal: Boolean,
    onUpdateConfig: (LuaScriptConfig) -> Unit,
    onUpdateCode: (String) -> Unit,
    onBuildOffline: (LuaScriptConfig) -> Unit,
    onGenerateWithGemini: (LuaScriptConfig) -> Unit,
    onExportLua: (fileName: String, code: String) -> Unit,
    onSendToModMaker: (fileName: String, code: String, scriptName: String, description: String) -> Unit,
    onPreviewScript: (scriptName: String, fileName: String, code: String) -> Unit,
    onOpenSettings: () -> Unit,
    onCopiedNotice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val balance = remember(code) { ModPackCodec.checkLuaBalance(code) }
    val resolvedFileName = remember(config.fileName, config.scriptName) {
        LuaScriptGenerator.normalizeFileName(
            config.fileName,
            sanitizeSymbolName(config.scriptName, "custom_script")
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioObsidian)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Bar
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
                Surface(
                    color = StudioCyanContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, StudioCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        Icons.Rounded.Code,
                        contentDescription = null,
                        tint = StudioCyan,
                        modifier = Modifier.padding(8.dp).size(20.dp)
                    )
                }
                Column {
                    Text(
                        "Lua Script Generator",
                        style = MaterialTheme.typography.titleLarge,
                        color = StudioTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Grounded in official sm64coopdx Lua docs — export .lua, preview, or send to a mod",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!geminiEnabled) {
                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("script_gen_enable_gemini_button")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Enable Gemini", color = StudioAmber)
                }
            }
        }

        // Preset strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LuaScriptPreset.entries, key = { it.id }) { preset ->
                val selected = config.preset == preset
                FilterChip(
                    selected = selected,
                    onClick = {
                        val updated = config.copy(
                            preset = preset,
                            scriptName = if (config.scriptName == config.preset.label || config.scriptName.isBlank()) {
                                preset.label
                            } else {
                                config.scriptName
                            },
                            selectedHooks = preset.defaultHooks
                        )
                        onUpdateConfig(updated)
                        onBuildOffline(updated)
                    },
                    label = { Text("${preset.badge} · ${preset.label}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioCyanContainer,
                        selectedLabelColor = StudioCyan
                    ),
                    modifier = Modifier.testTag("script_preset_${preset.id}")
                )
            }
        }

        if (isHorizontal) {
            Row(
                modifier = Modifier.fillMaxSize().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScriptConfigPane(
                    config = config,
                    geminiEnabled = geminiEnabled,
                    geminiLoading = geminiLoading,
                    geminiError = geminiError,
                    geminiSummary = geminiSummary,
                    onUpdateConfig = onUpdateConfig,
                    onBuildOffline = onBuildOffline,
                    onGenerateWithGemini = onGenerateWithGemini,
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                )
                ScriptOutputPane(
                    fileName = resolvedFileName,
                    code = code,
                    isBalanced = balance.isBalanced,
                    balanceMessage = balance.message,
                    onUpdateCode = onUpdateCode,
                    onCopy = {
                        clipboard.setText(AnnotatedString(code))
                        onCopiedNotice()
                    },
                    onExportLua = { onExportLua(resolvedFileName, code) },
                    onSendToModMaker = {
                        onSendToModMaker(resolvedFileName, code, config.scriptName, config.description)
                    },
                    onPreviewScript = {
                        onPreviewScript(config.scriptName, resolvedFileName, code)
                    },
                    modifier = Modifier.weight(0.55f).fillMaxHeight()
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScriptConfigPane(
                    config = config,
                    geminiEnabled = geminiEnabled,
                    geminiLoading = geminiLoading,
                    geminiError = geminiError,
                    geminiSummary = geminiSummary,
                    onUpdateConfig = onUpdateConfig,
                    onBuildOffline = onBuildOffline,
                    onGenerateWithGemini = onGenerateWithGemini,
                    modifier = Modifier.fillMaxWidth()
                )
                ScriptOutputPane(
                    fileName = resolvedFileName,
                    code = code,
                    isBalanced = balance.isBalanced,
                    balanceMessage = balance.message,
                    onUpdateCode = onUpdateCode,
                    onCopy = {
                        clipboard.setText(AnnotatedString(code))
                        onCopiedNotice()
                    },
                    onExportLua = { onExportLua(resolvedFileName, code) },
                    onSendToModMaker = {
                        onSendToModMaker(resolvedFileName, code, config.scriptName, config.description)
                    },
                    onPreviewScript = {
                        onPreviewScript(config.scriptName, resolvedFileName, code)
                    },
                    compact = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScriptConfigPane(
    config: LuaScriptConfig,
    geminiEnabled: Boolean,
    geminiLoading: Boolean,
    geminiError: String?,
    geminiSummary: String?,
    onUpdateConfig: (LuaScriptConfig) -> Unit,
    onBuildOffline: (LuaScriptConfig) -> Unit,
    onGenerateWithGemini: (LuaScriptConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(StudioSlate, RoundedCornerShape(16.dp))
            .border(1.dp, StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            config.preset.description,
            style = MaterialTheme.typography.bodySmall,
            color = StudioCyan
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = config.scriptName,
                onValueChange = { onUpdateConfig(config.copy(scriptName = it)) },
                label = { Text("Script Name") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("script_name_input")
            )
            OutlinedTextField(
                value = config.fileName,
                onValueChange = { onUpdateConfig(config.copy(fileName = it)) },
                label = { Text("File (.lua)") },
                singleLine = true,
                modifier = Modifier.weight(0.9f).testTag("script_filename_input")
            )
        }

        OutlinedTextField(
            value = config.description,
            onValueChange = { onUpdateConfig(config.copy(description = it)) },
            label = { Text("What should this script do?") },
            placeholder = { Text("e.g. Press X in the air for a fast forward dash") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("script_description_input")
        )

        // Contextual controls per preset
        when (config.preset) {
            LuaScriptPreset.CUSTOM_MOVE -> {
                Text("Trigger Button", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LUA_TRIGGER_BUTTONS.forEach { btn ->
                        FilterChip(
                            selected = config.triggerButton == btn,
                            onClick = { onUpdateConfig(config.copy(triggerButton = btn)) },
                            label = { Text(btn.removeSuffix("_BUTTON").removeSuffix("_TRIG")) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Forward Vel: ${config.forwardVel.toInt()}", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                        Slider(
                            value = config.forwardVel,
                            onValueChange = { onUpdateConfig(config.copy(forwardVel = it)) },
                            valueRange = 15f..100f,
                            colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioCyan)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Upward Vel: ${config.upwardVel.toInt()}", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                        Slider(
                            value = config.upwardVel,
                            onValueChange = { onUpdateConfig(config.copy(upwardVel = it)) },
                            valueRange = -10f..65f,
                            colors = SliderDefaults.colors(thumbColor = StudioAmber, activeTrackColor = StudioAmber)
                        )
                    }
                }
            }
            LuaScriptPreset.PHYSICS_TWEAK -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Gravity Scale: ${"%.2f".format(config.gravityScale)}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextSecondary
                    )
                    Slider(
                        value = config.gravityScale,
                        onValueChange = { onUpdateConfig(config.copy(gravityScale = it)) },
                        valueRange = 0.2f..1.8f,
                        colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioCyan)
                    )
                }
            }
            else -> Unit
        }

        if (config.preset in setOf(
                LuaScriptPreset.CHAT_COMMAND,
                LuaScriptPreset.PHYSICS_TWEAK,
                LuaScriptPreset.LEVEL_WARP,
                LuaScriptPreset.SYNC_RULE,
                LuaScriptPreset.PACKET_EVENT
            )
        ) {
            OutlinedTextField(
                value = config.chatCommand,
                onValueChange = { onUpdateConfig(config.copy(chatCommand = it)) },
                label = { Text("Chat Command (without /)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("script_command_input")
            )
        }

        // Hooks checklist with official callback signatures
        Text("Official sm64coopdx Hooks", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AVAILABLE_COOP_HOOKS.forEach { hook ->
                val checked = hook.id in config.selectedHooks
                FilterChip(
                    selected = checked,
                    onClick = {
                        val next = if (checked) config.selectedHooks - hook.id else config.selectedHooks + hook.id
                        onUpdateConfig(config.copy(selectedHooks = next))
                    },
                    label = { Text(hook.shortLabel, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioCyanContainer,
                        selectedLabelColor = StudioCyan
                    )
                )
            }
        }
        val activeHookSignatures = remember(config.selectedHooks) {
            AVAILABLE_COOP_HOOKS.filter { it.id in config.selectedHooks }.joinToString(" · ") { "${it.shortLabel} ${it.signature}" }
        }
        if (activeHookSignatures.isNotBlank()) {
            Text(
                activeHookSignatures,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = StudioCyan.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Sync across players (gGlobalSyncTable)", style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
            Switch(
                checked = config.syncAcrossPlayers,
                onCheckedChange = { onUpdateConfig(config.copy(syncAcrossPlayers = it)) }
            )
        }

        // Generate buttons
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onBuildOffline(config) },
                colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("script_build_offline_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Build Template", maxLines = 1)
            }
            if (geminiEnabled) {
                Button(
                    onClick = { onGenerateWithGemini(config) },
                    enabled = !geminiLoading && config.description.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("script_generate_gemini_button")
                ) {
                    if (geminiLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color(0xFF281400),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (geminiLoading) "Generating..." else "Ask Gemini", maxLines = 1)
                }
            }
        }

        if (!geminiSummary.isNullOrBlank()) {
            Surface(
                color = StudioEmerald.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Gemini: $geminiSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioEmerald,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
        if (!geminiError.isNullOrBlank()) {
            Surface(
                color = StudioRuby.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    geminiError,
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioRuby,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun ScriptOutputPane(
    fileName: String,
    code: String,
    isBalanced: Boolean,
    balanceMessage: String,
    onUpdateCode: (String) -> Unit,
    onCopy: () -> Unit,
    onExportLua: () -> Unit,
    onSendToModMaker: () -> Unit,
    onPreviewScript: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(StudioCard, RoundedCornerShape(16.dp))
            .border(1.dp, StudioBorder.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Output header + balance check
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                fileName,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold),
                color = StudioCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                color = if (isBalanced) StudioEmerald.copy(alpha = 0.16f) else StudioAmber.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        if (isBalanced) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (isBalanced) StudioEmerald else StudioAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        balanceMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isBalanced) StudioEmerald else StudioAmber,
                        maxLines = 1
                    )
                }
            }
        }

        // Snippet chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(STANDALONE_LUA_SNIPPETS, key = { it.label }) { snippet ->
                FilterChip(
                    selected = false,
                    onClick = { onUpdateCode(code.trimEnd() + "\n" + snippet.code) },
                    label = { Text("+ ${snippet.label}", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // Code editor
        OutlinedTextField(
            value = code,
            onValueChange = onUpdateCode,
            textStyle = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                color = StudioTextPrimary
            ),
            modifier = if (compact) {
                Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 380.dp).testTag("script_code_editor")
            } else {
                Modifier.fillMaxWidth().weight(1f).testTag("script_code_editor")
            }
        )

        // Action Buttons
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onCopy,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioBorder),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("script_copy_button")
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = StudioTextPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Copy", maxLines = 1, color = StudioTextPrimary)
            }
            OutlinedButton(
                onClick = onPreviewScript,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.6f)),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("script_preview_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Preview", maxLines = 1, color = StudioEmerald)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onSendToModMaker,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.6f)),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("script_send_to_mod_button")
            ) {
                Icon(Icons.Rounded.Extension, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Send to Mod", maxLines = 1, color = StudioAmber)
            }
            Button(
                onClick = onExportLua,
                colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("script_export_lua_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Export .lua", maxLines = 1)
            }
        }
    }
}
