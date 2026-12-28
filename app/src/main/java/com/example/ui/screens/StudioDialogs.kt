package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.GeneratedAnimPatch
import com.example.ai.GeneratedLevelPatch
import com.example.ai.GeneratedLuaScriptPatch
import com.example.ai.GeneratedMovesetPatch
import com.example.ai.GeneratedTexturePatch
import com.example.codec.Sm64Codecs
import com.example.codec.TextureScriptEngine
import com.example.data.ProjectType
import com.example.data.StarterTemplate
import com.example.data.StudioProject
import com.example.data.TextureAsset
import com.example.data.sanitizeSymbolName
import com.example.ui.ExportFormat
import com.example.ui.GeminiUiState
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioSlate
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun NewProjectDialog(
    isHorizontal: Boolean = true,
    onDismiss: () -> Unit,
    onCreate: (name: String, symbol: String, template: StarterTemplate) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf(StarterTemplate.FLOATING_ARENA) }
    val previewSym = remember(name, selectedTemplate) {
        sanitizeSymbolName(name.ifBlank { selectedTemplate.title })
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        if (isHorizontal) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .heightIn(max = 350.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(StudioSlate)
                    .border(1.dp, StudioBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left column: Title + Name input + Actions
                Column(
                    modifier = Modifier.weight(0.45f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Create New Project", style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary)
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioTextSecondary)
                            }
                        }
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Project Name") },
                            placeholder = { Text("e.g. Sky Citadel") },
                            supportingText = { Text("C symbol: $previewSym", style = MaterialTheme.typography.labelSmall, color = StudioCyan) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("new_project_name_input")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onCreate(name.ifBlank { selectedTemplate.title }, previewSym, selectedTemplate) },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                            modifier = Modifier.testTag("confirm_create_project_button")
                        ) {
                            Text("Create Asset")
                        }
                    }
                }
                // Right column: Scrollable Blueprint Picker
                Column(
                    modifier = Modifier.weight(0.55f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Choose Blueprint", style = MaterialTheme.typography.titleSmall, color = StudioTextSecondary)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        items(StarterTemplate.entries) { tpl ->
                            TemplateChoiceRow(
                                tpl = tpl,
                                selected = tpl == selectedTemplate,
                                onClick = { selectedTemplate = tpl }
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(StudioSlate)
                    .border(1.dp, StudioBorder, RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Create New Project", style = MaterialTheme.typography.headlineSmall, color = StudioTextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioTextSecondary)
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Project Name") },
                    placeholder = { Text("e.g. Sky Citadel") },
                    supportingText = { Text("C symbol: $previewSym", style = MaterialTheme.typography.labelSmall, color = StudioCyan) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_project_name_input")
                )
                Text("Choose Blueprint", style = MaterialTheme.typography.titleSmall, color = StudioTextSecondary)
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 270.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(StarterTemplate.entries) { tpl ->
                        TemplateChoiceRow(
                            tpl = tpl,
                            selected = tpl == selectedTemplate,
                            onClick = { selectedTemplate = tpl }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onCreate(name.ifBlank { selectedTemplate.title }, previewSym, selectedTemplate) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                        modifier = Modifier.testTag("confirm_create_project_button")
                    ) {
                        Text("Create Asset")
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateChoiceRow(
    tpl: StarterTemplate,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) StudioCard else StudioObsidian)
            .border(1.5.dp, if (selected) tpl.type.accentColor() else StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("template_${tpl.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TypeBadge(tpl.type)
        Column(modifier = Modifier.weight(1f)) {
            Text(tpl.title, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
        }
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = tpl.type.accentColor(), modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun ExportDialog(
    project: StudioProject,
    defaultBigEndian: Boolean,
    defaultDynosZip: Boolean,
    defaultCompactHd: Boolean = true,
    isHorizontal: Boolean = true,
    onDismiss: () -> Unit,
    onExport: (ExportFormat, Boolean, Boolean, Boolean) -> Unit
) {
    val formats = remember(project.type) {
        when (project.type) {
            ProjectType.LEVEL -> listOf(
                ExportFormat.LEVEL_BINARY,
                ExportFormat.DYNOS_BIN_ZIP,
                ExportFormat.C_SOURCE_ZIP,
                ExportFormat.PROJECT_JSON
            )
            ProjectType.CHAR_SELECT -> listOf(
                ExportFormat.CHAR_SELECT_MOD,
                ExportFormat.ACTOR_BINARY,
                ExportFormat.DYNOS_BIN_ZIP,
                ExportFormat.C_SOURCE_ZIP,
                ExportFormat.PROJECT_JSON
            )
            ProjectType.VOICE_PACK -> listOf(
                ExportFormat.C_SOURCE_ZIP,
                ExportFormat.CHAR_SELECT_MOD,
                ExportFormat.PROJECT_JSON
            )
            ProjectType.MOD_PACK, ProjectType.ROM_PORT -> listOf(
                ExportFormat.C_SOURCE_ZIP,
                ExportFormat.PROJECT_JSON
            )
            else -> listOf(
                if (defaultDynosZip) ExportFormat.DYNOS_BIN_ZIP else ExportFormat.ACTOR_BINARY,
                if (defaultDynosZip) ExportFormat.ACTOR_BINARY else ExportFormat.DYNOS_BIN_ZIP,
                ExportFormat.C_SOURCE_ZIP,
                ExportFormat.CHAR_SELECT_MOD,
                ExportFormat.PROJECT_JSON
            )
        }
    }
    var selectedFormat by remember(formats) { mutableStateOf(formats.first()) }
    var bigEndian by remember { mutableStateOf(defaultBigEndian) }
    var includeVoices by remember { mutableStateOf(project.actor != null) }
    var compactHd by remember { mutableStateOf(defaultCompactHd) }
    var showPreview by remember { mutableStateOf(isHorizontal) }

    val packStats = remember(project, bigEndian, includeVoices) {
        Sm64Codecs.computePackStats(project, bigEndian, includeVoices)
    }

    val previewText = remember(project, selectedFormat, bigEndian, compactHd, showPreview) {
        if (!showPreview) "" else when (selectedFormat) {
            ExportFormat.LEVEL_BINARY -> Sm64Codecs.formatHexDump(Sm64Codecs.encodeLevelBinary(project, bigEndian, compactHd))
            ExportFormat.ACTOR_BINARY -> Sm64Codecs.formatHexDump(Sm64Codecs.encodeActorBinary(project, bigEndian, compactHd))
            ExportFormat.CHAR_SELECT_MOD -> Sm64Codecs.generateCharSelectMainLua(project).take(1600)
            ExportFormat.PROJECT_JSON -> com.example.data.StudioJson.encodeProject(project).take(1600)
            else -> Sm64Codecs.generateSourceFiles(project, compactHd).entries.firstOrNull()?.let { "${it.key}\n\n${it.value.take(1400)}" }.orEmpty()
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        if (isHorizontal) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .heightIn(max = 365.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(StudioSlate)
                    .border(1.dp, StudioBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left: Format options, toggles, Save action
                Column(
                    modifier = Modifier.weight(0.47f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Export ${project.name}", style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary, maxLines = 1)
                                Text("Choose sm64coopdx output format", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioTextSecondary)
                            }
                        }
                        formats.forEach { fmt ->
                            val isSel = fmt == selectedFormat
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) StudioCard else StudioObsidian)
                                    .border(1.5.dp, if (isSel) StudioCyan else StudioBorder, RoundedCornerShape(10.dp))
                                    .clickable { selectedFormat = fmt }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                                    .testTag("export_format_${fmt.name.lowercase()}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(fmt.label, style = MaterialTheme.typography.titleSmall, color = if (isSel) StudioCyan else StudioTextPrimary)
                                Text(".${fmt.extension}", style = MaterialTheme.typography.labelMedium, color = StudioAmber)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Compact HD Pack (Render96)", style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
                                Text(
                                    "${"%.1f".format(packStats.rawBytes / 1024.0)} KB → ${"%.1f".format(packStats.compactBytes / 1024.0)} KB (${packStats.savedPercent}% smaller)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioEmerald
                                )
                            }
                            Switch(checked = compactHd, onCheckedChange = { compactHd = it }, modifier = Modifier.testTag("export_compact_hd_toggle"))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Big-Endian (N64)", style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
                            Switch(checked = bigEndian, onCheckedChange = { bigEndian = it })
                        }
                        if (project.actor != null && selectedFormat != ExportFormat.ACTOR_BINARY && selectedFormat != ExportFormat.PROJECT_JSON) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Include Voice Clips (.wav)", style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
                                Switch(checked = includeVoices, onCheckedChange = { includeVoices = it })
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onExport(selectedFormat, bigEndian, includeVoices, compactHd) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_export_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save ${selectedFormat.label}", maxLines = 1)
                    }
                }

                // Right: Live Hex / Code Inspector
                Column(
                    modifier = Modifier.weight(0.53f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(18.dp))
                            Text("Live Output Preview", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                        }
                        Text(".${selectedFormat.extension}", style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(StudioObsidian, RoundedCornerShape(12.dp))
                            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = previewText.ifBlank { "Select a format to preview its output." },
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioEmerald
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(StudioSlate)
                    .border(1.dp, StudioBorder, RoundedCornerShape(22.dp))
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Export ${project.name}", style = MaterialTheme.typography.headlineSmall, color = StudioTextPrimary)
                        Text("Choose sm64coopdx output format", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioTextSecondary)
                    }
                }
                formats.forEach { fmt ->
                    val isSel = fmt == selectedFormat
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) StudioCard else StudioObsidian)
                            .border(1.5.dp, if (isSel) StudioCyan else StudioBorder, RoundedCornerShape(12.dp))
                            .clickable { selectedFormat = fmt }
                            .padding(12.dp)
                            .testTag("export_format_${fmt.name.lowercase()}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(fmt.label, style = MaterialTheme.typography.titleSmall, color = if (isSel) StudioCyan else StudioTextPrimary)
                        Text(".${fmt.extension}", style = MaterialTheme.typography.labelMedium, color = StudioAmber)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Compact HD Pack (Render96)", style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
                        Text(
                            "${"%.1f".format(packStats.rawBytes / 1024.0)} KB → ${"%.1f".format(packStats.compactBytes / 1024.0)} KB (${packStats.savedPercent}% smaller)",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioEmerald
                        )
                    }
                    Switch(checked = compactHd, onCheckedChange = { compactHd = it }, modifier = Modifier.testTag("export_compact_hd_toggle"))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Big-Endian Byte Order (N64)", style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
                    Switch(checked = bigEndian, onCheckedChange = { bigEndian = it })
                }
                if (project.actor != null && selectedFormat != ExportFormat.ACTOR_BINARY && selectedFormat != ExportFormat.PROJECT_JSON) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Include Voice Clips (.wav)", style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
                        Switch(checked = includeVoices, onCheckedChange = { includeVoices = it })
                    }
                }
                TextButton(onClick = { showPreview = !showPreview }, modifier = Modifier.testTag("export_toggle_preview")) {
                    Text(if (showPreview) "Hide Hex / Code Preview" else "Inspect Hex / Code Preview", color = StudioAmber)
                }
                if (showPreview) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioEmerald,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioObsidian, RoundedCornerShape(10.dp))
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    )
                }
                Button(
                    onClick = { onExport(selectedFormat, bigEndian, includeVoices, compactHd) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_export_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save ${selectedFormat.label}")
                }
            }
        }
    }
}

@Composable
fun ApkGuideDialog(
    isHorizontal: Boolean = true,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = !isHorizontal)
    ) {
        Column(
            modifier = Modifier
                .then(if (isHorizontal) Modifier.widthIn(max = 580.dp).fillMaxWidth(0.8f) else Modifier.fillMaxWidth())
                .clip(RoundedCornerShape(20.dp))
                .background(StudioSlate)
                .border(1.dp, StudioBorder, RoundedCornerShape(20.dp))
                .padding(18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = StudioCyan)
                Text("Build CoopForge APK", style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary)
            }
            Text(
                "A ready-to-run GitHub Actions workflow is included at:\n.github/workflows/android-build.yml",
                style = MaterialTheme.typography.labelMedium,
                color = StudioEmerald
            )
            Text(
                "1. Push this project to GitHub (use AI Studio's GitHub export menu).\n" +
                    "2. Open the Actions tab → 'Build CoopForge APK'.\n" +
                    "3. Run the workflow (or push to main).\n" +
                    "4. Download 'coopforge-debug-apk' from Artifacts and install on your Android device.",
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextSecondary
            )
            Text(
                "Tip: In AI Studio you can also export a ZIP or build APKs directly from the settings menu.",
                style = MaterialTheme.typography.labelSmall,
                color = StudioAmber
            )
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Got It")
            }
        }
    }
}

@Composable
fun ImportCSourceDialog(
    isHorizontal: Boolean = true,
    onDismiss: () -> Unit,
    onImportC: (name: String, code: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(if (isHorizontal) 0.86f else 0.94f)
                .heightIn(max = if (isHorizontal) 360.dp else 560.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(StudioSlate)
                .border(1.dp, StudioAmber.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Code, contentDescription = null, tint = StudioAmber)
                    Column {
                        Text("Import C Source Code", style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary)
                        Text("Paste Fast64/SM64 geo.inc.c, model.inc.c, anims, textures (RGBA16/CI4/CI8), or level script.c", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioTextSecondary)
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Project Name (optional)") },
                placeholder = { Text("e.g. Render96 Mario") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("import_c_name_input")
            )
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text("SM64 C / Lua Source") },
                placeholder = { Text("const GeoLayout custom_geo[] = { ... }\n// or OBJECT(...) / COL_VERTEX(...) / Vtx / Texture *_ci4[] / struct Animation") },
                minLines = if (isHorizontal) 4 else 7,
                maxLines = if (isHorizontal) 6 else 12,
                textStyle = MaterialTheme.typography.labelSmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false).testTag("import_c_code_input")
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onImportC(name.ifBlank { "C Source Import" }, code) },
                    enabled = code.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                    modifier = Modifier.height(48.dp).testTag("confirm_import_c_button")
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Parse & Import")
                }
            }
        }
    }
}

@Composable
fun GeminiAssistantDialog(
    activeProject: StudioProject?,
    state: GeminiUiState,
    initialMode: String? = null,
    isHorizontal: Boolean = true,
    onDismiss: () -> Unit,
    onAskChat: (String) -> Unit,
    onGenerateLevel: (String) -> Unit,
    onGenerateAnim: (String) -> Unit,
    onGenerateTexture: (String) -> Unit,
    onGenerateMoveset: (String) -> Unit,
    onGenerateLuaScript: (String) -> Unit = {},
    onApplyLevel: (GeneratedLevelPatch) -> Unit,
    onApplyAnim: (GeneratedAnimPatch) -> Unit,
    onApplyTexture: (GeneratedTexturePatch) -> Unit,
    onApplyMoveset: (GeneratedMovesetPatch) -> Unit,
    onApplyLuaScript: (GeneratedLuaScriptPatch) -> Unit = {}
) {
    val availableModes = remember(activeProject?.type) {
        buildList {
            if (activeProject?.type == ProjectType.MOD_PACK || activeProject?.type == ProjectType.ROM_PORT) {
                add("Lua Script")
            }
            if (activeProject?.type == ProjectType.LEVEL) add("Level Layout")
            if (activeProject?.actor != null) {
                add("Anim Keys")
                add("Texture DSL")
                add("Moveset Lua")
            }
            if (!contains("Lua Script")) {
                add("Lua Script")
            }
            add("Mod Q&A")
        }
    }
    var modeIdx by remember(availableModes, initialMode) {
        val idx = initialMode?.let { availableModes.indexOf(it) } ?: 0
        mutableIntStateOf(if (idx >= 0) idx else 0)
    }
    var prompt by remember { mutableStateOf("") }
    val currentMode = availableModes.getOrElse(modeIdx) { "Mod Q&A" }

    val responseContent: @Composable () -> Unit = {
        when (state) {
            GeminiUiState.Idle -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioObsidian, RoundedCornerShape(12.dp))
                    .border(1.dp, StudioBorder.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Text(
                    "Ready. Pick a mode and enter a prompt to generate sm64coopdx layouts, animation keyframes, Texture DSL emblems, custom Moveset Lua, or modding answers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextSecondary
                )
            }
            GeminiUiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = StudioAmber, strokeWidth = 2.dp)
                Text("Thinking via Firebase AI Logic...", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
            }
            is GeminiUiState.Streaming -> Text(
                state.text,
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextPrimary,
                modifier = Modifier.fillMaxWidth().background(StudioObsidian, RoundedCornerShape(10.dp)).padding(12.dp)
            )
            is GeminiUiState.TextSuccess -> Text(
                state.text,
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextPrimary,
                modifier = Modifier.fillMaxWidth().background(StudioObsidian, RoundedCornerShape(10.dp)).padding(12.dp)
            )
            is GeminiUiState.LevelReady -> StudioCardPanel {
                Text(state.patch.summary, style = MaterialTheme.typography.titleSmall, color = StudioEmerald)
                Text("${state.patch.platforms.size} platforms · ${state.patch.objects.size} objects ready", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                Button(
                    onClick = { onApplyLevel(state.patch) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = Color(0xFF022419)),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Apply to Level") }
            }
            is GeminiUiState.AnimReady -> StudioCardPanel {
                Text(state.patch.summary, style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                Text("${state.patch.clipName} · ${state.patch.loopEnd} frames · ${state.patch.keyframesByBoneName.size} bones", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                Button(
                    onClick = { onApplyAnim(state.patch) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add Model Animation Clip") }
            }
            is GeminiUiState.TextureReady -> {
                val previewTex = remember(state.patch) {
                    val eval = TextureScriptEngine.evaluateScript(state.patch.scriptCode, 16, 16)
                    TextureAsset(name = state.patch.textureName, width = 16, height = 16, pixelsHex = eval.pixels, scriptCode = state.patch.scriptCode)
                }
                val optFmt = remember(previewTex) { TextureScriptEngine.selectOptimalN64Format(previewTex) }
                StudioCardPanel {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, StudioCyan, RoundedCornerShape(8.dp))
                        ) {
                            TexturePixelCanvas(texture = previewTex, showGrid = false, modifier = Modifier.fillMaxSize())
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(state.patch.textureName, style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                            Text("${state.patch.summary} ($optFmt)", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                        }
                    }
                    Button(
                        onClick = { onApplyTexture(state.patch) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add Texture") }
                }
            }
            is GeminiUiState.MovesetReady -> StudioCardPanel {
                Text(state.patch.moveName, style = MaterialTheme.typography.titleSmall, color = StudioEmerald)
                Text(
                    "${state.patch.actionId} · ${state.patch.triggerButton} · fwd ${state.patch.forwardVel.toInt()} / y ${state.patch.upwardVel.toInt()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextSecondary
                )
                Text(state.patch.summary, style = MaterialTheme.typography.labelSmall, color = StudioTextPrimary)
                Button(
                    onClick = { onApplyMoveset(state.patch) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = Color(0xFF022419)),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add Moveset Action") }
            }
            is GeminiUiState.LuaScriptReady -> StudioCardPanel {
                Text(state.patch.fileName, style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                Text(state.patch.summary, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                Text(
                    state.patch.luaCode.take(260),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                    color = StudioEmerald,
                    modifier = Modifier.fillMaxWidth().background(StudioObsidian, RoundedCornerShape(8.dp)).padding(8.dp)
                )
                Button(
                    onClick = { onApplyLuaScript(state.patch) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (activeProject?.type == ProjectType.MOD_PACK || activeProject?.type == ProjectType.ROM_PORT) {
                            "Add Script to Mod"
                        } else {
                            "Open in Script Generator"
                        }
                    )
                }
            }
            is GeminiUiState.Error -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioRuby.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StudioRuby)
                Text(state.message, style = MaterialTheme.typography.bodySmall, color = StudioRuby)
            }
        }
    }

    val promptLabel = when (currentMode) {
        "Lua Script" -> "Describe the mod script..."
        "Level Layout" -> "Describe your stage..."
        "Anim Keys" -> "Describe the model's motion..."
        "Texture DSL" -> "Describe the 16x16 emblem/texture..."
        "Moveset Lua" -> "Describe the custom move..."
        else -> "Ask about sm64coopdx C / Lua..."
    }
    val promptPlaceholder = when (currentMode) {
        "Lua Script" -> "chat command /lowgrav toggling low gravity"
        "Level Layout" -> "floating lava arena with 4 coins"
        "Anim Keys" -> "victory jump raising both arms"
        "Texture DSL" -> "golden lightning bolt on navy badge"
        "Moveset Lua" -> "fast air dash that boosts forward"
        else -> "How do I add a custom wing cap in CS?"
    }
    val runGenerate: () -> Unit = {
        when (currentMode) {
            "Lua Script" -> onGenerateLuaScript(prompt)
            "Level Layout" -> onGenerateLevel(prompt)
            "Anim Keys" -> onGenerateAnim(prompt)
            "Texture DSL" -> onGenerateTexture(prompt)
            "Moveset Lua" -> onGenerateMoveset(prompt)
            else -> onAskChat(prompt)
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        if (isHorizontal) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .heightIn(max = 355.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(StudioSlate)
                    .border(1.dp, StudioAmber.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier.weight(0.47f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioAmber)
                                Text("Gemini Assistant", style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary)
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioTextSecondary)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(availableModes.size) { i ->
                                FilterChip(
                                    selected = modeIdx == i,
                                    onClick = { modeIdx = i },
                                    label = { Text(availableModes[i]) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            label = { Text(promptLabel) },
                            placeholder = { Text(promptPlaceholder) },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("gemini_prompt_input")
                        )
                    }
                    Button(
                        onClick = runGenerate,
                        enabled = prompt.isNotBlank() && state !is GeminiUiState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gemini_send_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generate with Gemini")
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(0.53f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Assistant Output", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                    responseContent()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(StudioSlate)
                    .border(1.dp, StudioAmber.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioAmber)
                        Text("Gemini Assistant", style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioTextSecondary)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableModes.size) { i ->
                        FilterChip(
                            selected = modeIdx == i,
                            onClick = { modeIdx = i },
                            label = { Text(availableModes[i]) }
                        )
                    }
                }
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text(promptLabel) },
                    placeholder = { Text(promptPlaceholder) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("gemini_prompt_input")
                )
                Button(
                    onClick = runGenerate,
                    enabled = prompt.isNotBlank() && state !is GeminiUiState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                    modifier = Modifier.fillMaxWidth().testTag("gemini_send_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Generate with Gemini")
                }
                responseContent()
            }
        }
    }
}
