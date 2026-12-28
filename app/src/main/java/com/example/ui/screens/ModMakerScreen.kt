package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.codec.ModPackCodec
import com.example.codec.ModTemplateKind
import com.example.data.MAX_MOD_PART_BYTES
import com.example.data.ModFile
import com.example.data.ModFileKind
import com.example.data.ModPackDocument
import com.example.data.StudioProject
import com.example.data.newId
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
fun ModMakerScreen(
    activeMod: StudioProject?,
    savedMods: List<StudioProject>,
    geminiEnabled: Boolean,
    isHorizontal: Boolean,
    onCreateFromTemplate: (String, ModTemplateKind) -> Unit,
    onSelectMod: (StudioProject) -> Unit,
    onImportZip: () -> Unit,
    onImportFolder: () -> Unit,
    onUpdateModPack: (ModPackDocument) -> Unit,
    onAttachStarterLevel: () -> Unit,
    onAttachStarterActor: () -> Unit,
    onOpenLevelEditor: () -> Unit,
    onOpenActorEditor: () -> Unit,
    onOpenPreview: () -> Unit,
    onAskGeminiScript: () -> Unit,
    onExportBundle: (bundleOuterZip: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Scripts", "Models", "Levels", "Export")
    var showNewFileDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Action Bar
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
                Icon(Icons.Rounded.Extension, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(26.dp))
                Column {
                    Text(
                        activeMod?.modPack?.displayName ?: activeMod?.name ?: "Mod Maker",
                        style = MaterialTheme.typography.titleLarge,
                        color = StudioTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (activeMod != null) "${activeMod.modPack?.files?.size ?: 0} file(s) · Build, edit, preview & export sm64coopdx mods"
                        else "Create from beginner templates or import an entire mod folder / ZIP",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onImportZip,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("modmaker_import_zip_button")
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ZIP", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onImportFolder,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("modmaker_import_folder_button")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Folder", maxLines = 1)
                }
                if (activeMod != null) {
                    Button(
                        onClick = onOpenPreview,
                        colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = Color(0xFF022419)),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("modmaker_preview_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Preview", maxLines = 1)
                    }
                }
            }
        }

        if (activeMod == null) {
            ModMakerWelcome(
                savedMods = savedMods,
                isHorizontal = isHorizontal,
                onCreateFromTemplate = onCreateFromTemplate,
                onSelectMod = onSelectMod,
                onImportZip = onImportZip,
                onImportFolder = onImportFolder
            )
            return@Column
        }

        val pack = activeMod.modPack ?: ModPackDocument(displayName = activeMod.name)

        // Tab Strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tabs.size) { idx ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(tabs[idx]) },
                    modifier = Modifier.testTag("modmaker_tab_${tabs[idx].lowercase()}")
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> ModOverviewTab(
                    project = activeMod,
                    pack = pack,
                    isHorizontal = isHorizontal,
                    onCreateFromTemplate = onCreateFromTemplate,
                    onUpdateModPack = onUpdateModPack
                )
                1 -> ModScriptsTab(
                    pack = pack,
                    geminiEnabled = geminiEnabled,
                    isHorizontal = isHorizontal,
                    onAddFileClick = { showNewFileDialog = true },
                    onAskGeminiScript = onAskGeminiScript,
                    onUpdateModPack = onUpdateModPack
                )
                2 -> ModModelsTab(
                    project = activeMod,
                    onAttachStarterActor = onAttachStarterActor,
                    onOpenActorEditor = onOpenActorEditor
                )
                3 -> ModLevelsTab(
                    project = activeMod,
                    onAttachStarterLevel = onAttachStarterLevel,
                    onOpenLevelEditor = onOpenLevelEditor
                )
                4 -> ModExportTab(
                    project = activeMod,
                    onExportBundle = onExportBundle
                )
            }
        }
    }

    if (showNewFileDialog && activeMod != null) {
        var pathText by remember { mutableStateOf("helpers/new_script.lua") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = StudioSlate,
            title = { Text("Add Mod File", color = StudioTextPrimary) },
            text = {
                OutlinedTextField(
                    value = pathText,
                    onValueChange = { pathText = it },
                    label = { Text("Relative path") },
                    placeholder = { Text("e.g. scripts/custom_hud.lua") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("modmaker_new_file_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val safe = ModPackCodec.sanitizeRelativePath(pathText) ?: "custom.lua"
                        val kind = ModPackCodec.inferKind(safe)
                        val starter = when (kind) {
                            ModFileKind.LUA -> "-- $safe\nhook_event(HOOK_ON_LEVEL_INIT, function()\n    djui_chat_message_create(\"$safe loaded\")\nend)\n"
                            else -> "// $safe\n"
                        }
                        val pack = activeMod.modPack ?: ModPackDocument(displayName = activeMod.name)
                        val next = pack.copy(
                            files = pack.files + ModFile(
                                id = newId(),
                                path = safe,
                                kind = kind,
                                content = starter,
                                byteSize = starter.toByteArray().size.toLong()
                            )
                        )
                        onUpdateModPack(next)
                        showNewFileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29))
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ModMakerWelcome(
    savedMods: List<StudioProject>,
    isHorizontal: Boolean,
    onCreateFromTemplate: (String, ModTemplateKind) -> Unit,
    onSelectMod: (StudioProject) -> Unit,
    onImportZip: () -> Unit,
    onImportFolder: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StudioCardPanel {
            Text("Start a Beginner Mod Template", style = MaterialTheme.typography.titleMedium, color = StudioCyan)
            Text(
                "Pick a starter below — CoopForge wires up main.lua, hooks, and sample assets automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextSecondary
            )
            if (isHorizontal) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModTemplateKind.entries.forEach { tpl ->
                        TemplateTileCard(
                            tpl = tpl,
                            modifier = Modifier.weight(1f),
                            onClick = { onCreateFromTemplate(tpl.title, tpl) }
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModTemplateKind.entries.forEach { tpl ->
                        TemplateTileCard(
                            tpl = tpl,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onCreateFromTemplate(tpl.title, tpl) }
                        )
                    }
                }
            }
        }

        if (savedMods.isNotEmpty()) {
            StudioCardPanel {
                Text("Resume Saved Mods", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                savedMods.forEach { mod ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioObsidian)
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                            .clickable { onSelectMod(mod) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mod.name, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                            Text(mod.notes.ifBlank { "${mod.modPack?.files?.size ?: 0} files" }, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary, maxLines = 1)
                        }
                        TypeBadge(mod.type)
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onImportZip,
                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.6f)),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = StudioAmber)
                Spacer(Modifier.width(6.dp))
                Text("Import Mod ZIP")
            }
            OutlinedButton(
                onClick = onImportFolder,
                border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.6f)),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = StudioCyan)
                Spacer(Modifier.width(6.dp))
                Text("Import Mod Folder")
            }
        }
    }
}

@Composable
private fun TemplateTileCard(tpl: ModTemplateKind, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(StudioObsidian)
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("mod_template_${tpl.id}"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(color = StudioCyanContainer, shape = RoundedCornerShape(6.dp)) {
            Text(tpl.badge, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StudioCyan, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
        }
        Text(tpl.title, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
        Text(tpl.subtitle, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary, maxLines = 2)
    }
}

@Composable
private fun ModOverviewTab(
    project: StudioProject,
    pack: ModPackDocument,
    isHorizontal: Boolean,
    onCreateFromTemplate: (String, ModTemplateKind) -> Unit,
    onUpdateModPack: (ModPackDocument) -> Unit
) {
    val plan = remember(project) { ModPackCodec.computeExportPlan(project) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StudioCardPanel {
            Text("Mod Metadata", style = MaterialTheme.typography.titleMedium, color = StudioCyan)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pack.displayName,
                    onValueChange = { onUpdateModPack(pack.copy(displayName = it)) },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = pack.author,
                    onValueChange = { onUpdateModPack(pack.copy(author = it)) },
                    label = { Text("Author") },
                    singleLine = true,
                    modifier = Modifier.weight(0.7f)
                )
            }
            OutlinedTextField(
                value = pack.description,
                onValueChange = { onUpdateModPack(pack.copy(description = it)) },
                label = { Text("Description (-- description:)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = StudioCard, shape = RoundedCornerShape(8.dp), modifier = Modifier.border(1.dp, StudioBorder, RoundedCornerShape(8.dp))) {
                    Text(
                        "${pack.files.size} file(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = if (plan.requiresSplit) StudioAmber.copy(alpha = 0.16f) else StudioEmerald.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        if (plan.requiresSplit) "Auto-Split: ${plan.parts.size} parts (≤ 35 MB ea)"
                        else "Fits in 1 mod (${ModPackCodec.formatBytes(plan.totalBytes)} ≤ 35 MB)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (plan.requiresSplit) StudioAmber else StudioEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        StudioCardPanel {
            Text("Quick Switch Starter Template", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ModTemplateKind.entries) { tpl ->
                    FilterChip(
                        selected = pack.templateId == tpl.id,
                        onClick = { onCreateFromTemplate(pack.displayName.ifBlank { tpl.title }, tpl) },
                        label = { Text(tpl.title) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModScriptsTab(
    pack: ModPackDocument,
    geminiEnabled: Boolean,
    isHorizontal: Boolean,
    onAddFileClick: () -> Unit,
    onAskGeminiScript: () -> Unit,
    onUpdateModPack: (ModPackDocument) -> Unit
) {
    var selectedFileId by remember(pack.files.size) { mutableStateOf(pack.files.firstOrNull()?.id) }
    val selectedFile = pack.files.firstOrNull { it.id == selectedFileId } ?: pack.files.firstOrNull()
    val balance = remember(selectedFile?.content, selectedFile?.kind) {
        if (selectedFile?.kind == ModFileKind.LUA) ModPackCodec.checkLuaBalance(selectedFile.content) else null
    }

    val fileListPane: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod
                .background(StudioSlate, RoundedCornerShape(12.dp))
                .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Files (${pack.files.size})", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                IconButton(onClick = onAddFileClick, modifier = Modifier.testTag("modmaker_add_file_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add mod file", tint = StudioCyan)
                }
            }
            LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(pack.files, key = { it.id }) { file ->
                    val isSel = file.id == selectedFile?.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSel) StudioCyanContainer else StudioObsidian)
                            .clickable { selectedFileId = file.id }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.path, style = MaterialTheme.typography.labelSmall, color = if (isSel) StudioCyan else StudioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(file.kind.badge, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                        }
                        if (pack.files.size > 1) {
                            IconButton(onClick = {
                                onUpdateModPack(pack.copy(files = pack.files.filterNot { it.id == file.id }))
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete file", tint = StudioRuby, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    val editorPane: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod
                .background(StudioSlate, RoundedCornerShape(12.dp))
                .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Code, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                    Text(selectedFile?.path ?: "No file selected", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (geminiEnabled) {
                    OutlinedButton(onClick = onAskGeminiScript, modifier = Modifier.heightIn(min = 48.dp).testTag("modmaker_gemini_script_button")) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ask Gemini", color = StudioAmber)
                    }
                }
            }

            // Quick Lua Snippet Chips
            if (selectedFile != null && selectedFile.kind == ModFileKind.LUA && !selectedFile.readOnly) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val snippets = listOf(
                        "hook_event" to "\nhook_event(HOOK_ON_LEVEL_INIT, function()\n    \nend)\n",
                        "chat_cmd" to "\nhook_chat_command(\"hi\", \"Say hi\", function()\n    djui_chat_message_create(\"Hello!\")\n    return true\nend)\n",
                        "popup" to "\ndjui_popup_create(\"Notice!\", 3)\n",
                        "mario_action" to "\nlocal ACT_CUSTOM = allocate_mario_action(ACT_GROUP_AIRBORNE | ACT_FLAG_AIR)\n"
                    )
                    items(snippets) { (lbl, code) ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val nextContent = selectedFile.content + code
                                val updated = selectedFile.copy(content = nextContent, byteSize = nextContent.toByteArray().size.toLong())
                                onUpdateModPack(pack.copy(files = pack.files.map { if (it.id == updated.id) updated else it }))
                            },
                            label = { Text("+ $lbl", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            balance?.let { b ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        if (b.isBalanced) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (b.isBalanced) StudioEmerald else StudioAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(b.message, style = MaterialTheme.typography.labelSmall, color = if (b.isBalanced) StudioEmerald else StudioAmber)
                }
            }

            if (selectedFile != null) {
                OutlinedTextField(
                    value = selectedFile.content,
                    onValueChange = { txt ->
                        if (!selectedFile.readOnly) {
                            val updated = selectedFile.copy(content = txt, byteSize = txt.toByteArray().size.toLong())
                            onUpdateModPack(pack.copy(files = pack.files.map { if (it.id == updated.id) updated else it }))
                        }
                    },
                    readOnly = selectedFile.readOnly,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, color = StudioEmerald),
                    modifier = Modifier.fillMaxWidth().weight(1f).testTag("modmaker_script_editor")
                )
            }
        }
    }

    if (isHorizontal) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            fileListPane(Modifier.weight(0.32f).fillMaxHeight())
            editorPane(Modifier.weight(0.68f).fillMaxHeight())
        }
    } else {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            fileListPane(Modifier.fillMaxWidth().heightIn(max = 170.dp))
            editorPane(Modifier.fillMaxWidth().weight(1f))
        }
    }
}

@Composable
private fun ModModelsTab(
    project: StudioProject,
    onAttachStarterActor: () -> Unit,
    onOpenActorEditor: () -> Unit
) {
    StudioCardPanel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = StudioCyan)
            Text("Attached 3D Model / Actor", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
        }
        val actor = project.actor
        if (actor == null) {
            Text("No 3D character rig attached yet. Add a starter humanoid rig to customize bones, animations, voices, and textures.", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
            Button(
                onClick = onAttachStarterActor,
                colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Attach Starter Model Rig")
            }
        } else {
            Text("${actor.geoNodes.size} bones · ${actor.animations.size} anim clip(s) · ${actor.textures.size} texture(s) · ${actor.movesets.size} move(s)", style = MaterialTheme.typography.bodySmall, color = StudioEmerald)
            Button(
                onClick = onOpenActorEditor,
                colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                modifier = Modifier.heightIn(min = 48.dp).testTag("modmaker_open_actor_editor")
            ) {
                Icon(Icons.Rounded.ViewInAr, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Open in Full Model Editor")
            }
        }
    }
}

@Composable
private fun ModLevelsTab(
    project: StudioProject,
    onAttachStarterLevel: () -> Unit,
    onOpenLevelEditor: () -> Unit
) {
    StudioCardPanel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Layers, contentDescription = null, tint = StudioEmerald)
            Text("Attached Level / Preview Stage", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
        }
        val lvl = project.level
        if (lvl == null) {
            Text("No level attached yet. Attach a starter floating stage to edit in the Mario Builder 64 level editor and test in Preview.", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
            Button(
                onClick = onAttachStarterLevel,
                colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = Color(0xFF022419)),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Attach Starter Level")
            }
        } else {
            Text("${lvl.platforms.size} platforms · ${lvl.objects.size} objects · ${lvl.warps.size} warps · ${lvl.noSmoothZones.size} keep-sharp zone(s)", style = MaterialTheme.typography.bodySmall, color = StudioEmerald)
            Button(
                onClick = onOpenLevelEditor,
                colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = Color(0xFF022419)),
                modifier = Modifier.heightIn(min = 48.dp).testTag("modmaker_open_level_editor")
            ) {
                Icon(Icons.Rounded.Layers, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Open in Mario Builder 64 Editor")
            }
        }
    }
}

@Composable
private fun ModExportTab(
    project: StudioProject,
    onExportBundle: (Boolean) -> Unit
) {
    val plan = remember(project) { ModPackCodec.computeExportPlan(project) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StudioCardPanel {
            Text("CoopDX Export & 35 MB Cap Check", style = MaterialTheme.typography.titleMedium, color = StudioCyan)
            Text(
                "Estimated size: ${ModPackCodec.formatBytes(plan.totalBytes)} / ${ModPackCodec.formatBytes(MAX_MOD_PART_BYTES)} per-mod limit.",
                style = MaterialTheme.typography.bodySmall,
                color = if (plan.requiresSplit) StudioAmber else StudioEmerald
            )
            plan.parts.forEach { part ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioObsidian, RoundedCornerShape(8.dp))
                        .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(part.fileName, style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace), color = StudioTextPrimary)
                        Text(part.summary, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                    }
                    Text(ModPackCodec.formatBytes(part.estimatedBytes), style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onExportBundle(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("modmaker_export_bundle_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (plan.requiresSplit) "Export Hosting Bundle ZIP" else "Export Mod ZIP", maxLines = 1)
                }
                if (plan.requiresSplit) {
                    OutlinedButton(
                        onClick = { onExportBundle(false) },
                        modifier = Modifier.height(48.dp).testTag("modmaker_export_parts_button")
                    ) {
                        Text("Save ${plan.parts.size} Parts", maxLines = 1)
                    }
                }
            }
        }
    }
}
