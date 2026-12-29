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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.codec.AssetUpscaler
import com.example.codec.ScannedLevelCandidate
import com.example.data.LevelDocument
import com.example.data.NoSmoothZone
import com.example.data.StudioProject
import com.example.data.UpscaleStyle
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
fun LevelGroupImportDialog(
    candidates: List<ScannedLevelCandidate>,
    isScanning: Boolean,
    errorMessage: String?,
    isHorizontal: Boolean = true,
    onDismiss: () -> Unit,
    onPickFolder: () -> Unit,
    onImportSelected: (List<StudioProject>) -> Unit,
    onOpenCSourceImport: (() -> Unit)? = null
) {
    var selectedFolders by remember(candidates) {
        mutableStateOf(candidates.map { it.folderName }.toSet())
    }

    LaunchedEffect(candidates) {
        selectedFolders = candidates.map { it.folderName }.toSet()
    }

    val chosenProjects = remember(candidates, selectedFolders) {
        candidates.filter { it.folderName in selectedFolders }.map { it.project }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(if (isHorizontal) 0.90f else 0.95f)
                .heightIn(max = if (isHorizontal) 380.dp else 640.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(StudioSlate)
                .border(1.dp, StudioCyan.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = StudioCyan)
                    Column {
                        Text(
                            "Import Level Group (C-Source Folders)",
                            style = MaterialTheme.typography.titleLarge,
                            color = StudioTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Pick a folder with subfolders per level (e.g. levels/bob/*.c, levels/wf/*.c)",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioTextSecondary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPickFolder,
                    enabled = !isScanning,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                    modifier = Modifier.height(48.dp).testTag("pick_level_group_folder_button")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (candidates.isEmpty()) "Choose Level Pack Folder" else "Change Folder", maxLines = 1)
                }
                if (candidates.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            selectedFolders = if (selectedFolders.size == candidates.size) {
                                emptySet()
                            } else {
                                candidates.map { it.folderName }.toSet()
                            }
                        },
                        modifier = Modifier.height(48.dp).testTag("level_group_toggle_all_button")
                    ) {
                        Text(if (selectedFolders.size == candidates.size) "Clear" else "Select All", maxLines = 1)
                    }
                }
                if (onOpenCSourceImport != null) {
                    OutlinedButton(
                        onClick = onOpenCSourceImport,
                        modifier = Modifier.height(48.dp).testTag("level_group_paste_c_button")
                    ) {
                        Text("Paste Single C", maxLines = 1)
                    }
                }
            }

            if (isScanning) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(StudioObsidian, RoundedCornerShape(14.dp))
                        .border(1.dp, StudioBorder, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = StudioCyan, modifier = Modifier.size(32.dp))
                        Text("Scanning subfolders for SM64 level C/H sources...", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                    }
                }
            } else if (errorMessage != null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(StudioRuby.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                        .border(1.dp, StudioRuby.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = StudioRuby)
                }
            } else if (candidates.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(StudioObsidian, RoundedCornerShape(14.dp))
                        .border(1.dp, StudioBorder.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = StudioCyan.copy(alpha = 0.75f), modifier = Modifier.size(34.dp))
                        Text("No folder scanned yet", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                        Text(
                            "Choose a root folder containing separate level folders (script.c, leveldata.c, collision.inc.c) to batch-import them as base levels.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextSecondary
                        )
                    }
                }
            } else if (isHorizontal) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(candidates, key = { it.folderName }) { cand ->
                        val isSel = cand.folderName in selectedFolders
                        ScannedLevelCard(
                            candidate = cand,
                            selected = isSel,
                            onToggle = {
                                selectedFolders = if (isSel) selectedFolders - cand.folderName else selectedFolders + cand.folderName
                            }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(candidates, key = { it.folderName }) { cand ->
                        val isSel = cand.folderName in selectedFolders
                        ScannedLevelCard(
                            candidate = cand,
                            selected = isSel,
                            onToggle = {
                                selectedFolders = if (isSel) selectedFolders - cand.folderName else selectedFolders + cand.folderName
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (candidates.isNotEmpty()) "${chosenProjects.size} of ${candidates.size} folder(s) selected"
                    else "Imports C level geometry, collision, objects & warps",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = { onImportSelected(chosenProjects) },
                        enabled = chosenProjects.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = Color(0xFF022419)),
                        modifier = Modifier.height(48.dp).testTag("confirm_import_level_group_button")
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import ${chosenProjects.size} Level(s)")
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannedLevelCard(
    candidate: ScannedLevelCandidate,
    selected: Boolean,
    onToggle: () -> Unit
) {
    val lvl = candidate.project.level
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) StudioCard else StudioObsidian)
            .border(1.5.dp, if (selected) StudioCyan else StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("scanned_level_${candidate.folderName}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            if (selected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
            contentDescription = if (selected) "Selected" else "Not selected",
            tint = if (selected) StudioCyan else StudioTextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                candidate.folderName,
                style = MaterialTheme.typography.titleSmall,
                color = StudioTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${candidate.fileCount} .c/.h · ${lvl?.platforms?.size ?: 0} plats · ${lvl?.objects?.size ?: 0} objs · ${lvl?.warps?.size ?: 0} warps",
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun UpscaleLevelDialog(
    level: LevelDocument,
    selectedPlatformId: String?,
    isHorizontal: Boolean = true,
    onDismiss: () -> Unit,
    onAddNoSmoothZone: (NoSmoothZone) -> Unit,
    onUpdateNoSmoothZone: (NoSmoothZone) -> Unit,
    onDeleteNoSmoothZone: (String) -> Unit,
    onRunUpscale: (scaleFactor: Int, enhanceStrength: Float, smoothStrength: Float, style: UpscaleStyle, addMidPolyTrim: Boolean) -> Unit
) {
    var scaleFactor by remember { mutableIntStateOf(level.upscaleFactor.coerceIn(2, 4)) }
    var enhanceStrength by remember { mutableFloatStateOf(level.textureEnhanceStrength.takeIf { it > 0f } ?: 0.78f) }
    var smoothStrength by remember { mutableFloatStateOf(level.edgeSmoothStrength.takeIf { it > 0f } ?: 0.65f) }
    var selectedStyle by remember {
        mutableStateOf(
            UpscaleStyle.fromId(level.upscaleStyleId).let { cur ->
                if (cur == UpscaleStyle.STANDARD) UpscaleStyle.RENDER96_FIRST_LEVELS else cur
            }
        )
    }
    var addMidPolyTrim by remember { mutableStateOf(selectedStyle != UpscaleStyle.STANDARD) }

    val preview = remember(level) { AssetUpscaler.previewLevelUpscale(level) }
    val selPlat = level.platforms.firstOrNull { it.id == selectedPlatformId }

    val settingsPane: @Composable (Modifier) -> Unit = { m ->
        Column(
            modifier = m.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = StudioAmber)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Render96-Style & 2-Stage Upscaler", style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary)
                    Text("1996 SGI promo diorama palettes, Yosi Update Cap styles & rough-edge smoothing", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                }
            }

            Text("Upscale Preset", style = MaterialTheme.typography.labelMedium, color = StudioCyan)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(UpscaleStyle.entries) { style ->
                    val isSel = selectedStyle == style
                    val accent = if (style.ambientArgb != 0L) Color(style.ambientArgb) else StudioCyan
                    FilterChip(
                        selected = isSel,
                        onClick = {
                            selectedStyle = style
                            addMidPolyTrim = style != UpscaleStyle.STANDARD
                        },
                        label = { Text(style.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = accent
                        ),
                        modifier = Modifier.testTag("upscale_style_${style.id}")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioObsidian, RoundedCornerShape(10.dp))
                    .border(
                        1.dp,
                        (if (selectedStyle.ambientArgb != 0L) Color(selectedStyle.ambientArgb) else StudioBorder).copy(alpha = 0.6f),
                        RoundedCornerShape(10.dp)
                    )
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (selectedStyle.ambientArgb != 0L) Color(selectedStyle.ambientArgb) else StudioCyan)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(selectedStyle.badge, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StudioAmber)
                    Text(selectedStyle.summary, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Scale", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                listOf(2, 4).forEach { s ->
                    FilterChip(
                        selected = scaleFactor == s,
                        onClick = { scaleFactor = s },
                        label = { Text("${s}× HD") },
                        modifier = Modifier.testTag("upscale_scale_${s}x")
                    )
                }
            }

            if (selectedStyle != UpscaleStyle.STANDARD) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioObsidian, RoundedCornerShape(10.dp))
                        .border(1.dp, StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mid-Poly SGI Bevel Trim", style = MaterialTheme.typography.labelMedium, color = StudioTextPrimary)
                        Text("Adds stepped Render96 pedestal rims beneath large platforms", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                    }
                    Switch(
                        checked = addMidPolyTrim,
                        onCheckedChange = { addMidPolyTrim = it },
                        modifier = Modifier.testTag("upscale_midpoly_trim_switch")
                    )
                }
            }

            PrecisionSlider(
                label = "Stage 1 · Texture / SGI Grade",
                value = enhanceStrength,
                range = 0f..1f,
                readout = "${(enhanceStrength * 100).toInt()}%",
                accent = StudioCyan
            ) { enhanceStrength = it }
            PrecisionSlider(
                label = "Stage 2 · Smooth Edges",
                value = smoothStrength,
                range = 0f..1f,
                readout = "${(smoothStrength * 100).toInt()}%",
                accent = StudioEmerald
            ) { smoothStrength = it }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioObsidian, RoundedCornerShape(12.dp))
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Pre-Upscale Summary", style = MaterialTheme.typography.labelMedium, color = StudioCyan)
                    Text(
                        "${preview.totalPlatforms} platforms · ${preview.willSmoothPlatforms} will smooth · ${preview.protectedPlatforms} kept sharp",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextPrimary
                    )
                    Text(
                        "${preview.activeZoneCount} active Don't Smoothen range(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioAmber
                    )
                }
            }
        }
    }

    val zonesPane: @Composable (Modifier) -> Unit = { m ->
        Column(modifier = m, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                    Text("Don't Smoothen Ranges", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                }
                OutlinedButton(
                    onClick = {
                        if (selPlat != null) {
                            onAddNoSmoothZone(
                                NoSmoothZone(
                                    name = "${selPlat.name} Sharp",
                                    minX = selPlat.x - selPlat.width * 0.5f - 20f,
                                    minY = selPlat.y - selPlat.height - 20f,
                                    minZ = selPlat.z - selPlat.depth * 0.5f - 20f,
                                    maxX = selPlat.x + selPlat.width * 0.5f + 20f,
                                    maxY = selPlat.y + 40f,
                                    maxZ = selPlat.z + selPlat.depth * 0.5f + 20f
                                )
                            )
                        } else {
                            onAddNoSmoothZone(NoSmoothZone(name = "Sharp Range ${level.noSmoothZones.size + 1}"))
                        }
                    },
                    modifier = Modifier.testTag("upscale_quick_add_zone_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (selPlat != null) "Protect Sel." else "Add Range", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
            }
            if (level.noSmoothZones.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioObsidian, RoundedCornerShape(10.dp))
                        .border(1.dp, StudioBorder.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        "No Don't Smoothen ranges yet — Stage 2 will smooth all platforms. Tap Add Range or set ranges inside the Sharp Zones drawer tab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(level.noSmoothZones, key = { it.id }) { z ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(StudioObsidian, RoundedCornerShape(10.dp))
                                .border(1.dp, if (z.enabled) StudioAmber.copy(alpha = 0.55f) else StudioBorder.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(z.name, style = MaterialTheme.typography.labelMedium, color = if (z.enabled) StudioTextPrimary else StudioTextSecondary, maxLines = 1)
                                Text(
                                    "X[${z.minX.toInt()}..${z.maxX.toInt()}] Z[${z.minZ.toInt()}..${z.maxZ.toInt()}]",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTextSecondary
                                )
                            }
                            Switch(checked = z.enabled, onCheckedChange = { onUpdateNoSmoothZone(z.copy(enabled = it)) })
                            IconButton(onClick = { onDeleteNoSmoothZone(z.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete range", tint = StudioRuby, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(if (isHorizontal) 0.92f else 0.95f)
                .heightIn(max = if (isHorizontal) 380.dp else 640.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(StudioSlate)
                .border(1.dp, StudioAmber.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isHorizontal) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    settingsPane(Modifier.weight(0.54f).fillMaxHeight())
                    zonesPane(Modifier.weight(0.46f).fillMaxHeight())
                }
            } else {
                settingsPane(Modifier.weight(1f).fillMaxWidth())
                zonesPane(Modifier.heightIn(max = 220.dp).fillMaxWidth())
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onRunUpscale(scaleFactor, enhanceStrength, smoothStrength, selectedStyle, addMidPolyTrim) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                    modifier = Modifier.height(48.dp).testTag("confirm_upscale_level_button")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (selectedStyle == UpscaleStyle.STANDARD) "Run 2-Stage Upscale" else "Apply ${selectedStyle.badge}")
                }
            }
        }
    }
}
