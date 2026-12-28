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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.LevelDocument
import com.example.data.NoSmoothZone
import com.example.data.VanillaCategory
import com.example.data.VanillaLevelPreset
import com.example.data.VanillaLevelPresets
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
fun VanillaLevelsDialog(
    isHorizontal: Boolean = true,
    onDismiss: () -> Unit,
    onImportPreset: (VanillaLevelPreset) -> Unit,
    onOpenCSourceImport: (() -> Unit)? = null
) {
    var selected by remember { mutableStateOf(VanillaLevelPresets.all.first()) }
    var activeCategory by remember { mutableStateOf<VanillaCategory?>(null) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(activeCategory, query) {
        VanillaLevelPresets.all.filter { p ->
            val catOk = activeCategory == null || p.category == activeCategory
            val q = query.trim().lowercase()
            val qOk = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.courseCode.lowercase().contains(q) ||
                p.levelId.lowercase().contains(q)
            catOk && qOk
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(if (isHorizontal) 0.92f else 0.95f)
                .heightIn(max = if (isHorizontal) 372.dp else 640.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(StudioSlate)
                .border(1.dp, StudioCyan.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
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
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = StudioCyan)
                    Column {
                        Text("All Vanilla SM64 Levels (${VanillaLevelPresets.all.size})", style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary, maxLines = 1)
                        Text(
                            "Stylized layout reconstructions — paste decomp C for exact ROM meshes",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isHorizontal) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search course...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        singleLine = true,
                        modifier = Modifier.width(200.dp).testTag("vanilla_search_input")
                    )
                    Spacer(Modifier.width(4.dp))
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioTextSecondary)
                }
            }

            if (!isHorizontal) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search course (e.g. Rainbow, C15, Bowser)...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("vanilla_search_input")
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = activeCategory == null,
                        onClick = { activeCategory = null },
                        label = { Text("All (${VanillaLevelPresets.all.size})") },
                        modifier = Modifier.testTag("vanilla_cat_all")
                    )
                }
                items(VanillaCategory.entries) { cat ->
                    FilterChip(
                        selected = activeCategory == cat,
                        onClick = { activeCategory = if (activeCategory == cat) null else cat },
                        label = { Text(cat.label) },
                        modifier = Modifier.testTag("vanilla_cat_${cat.name.lowercase()}")
                    )
                }
            }

            if (isHorizontal) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { preset ->
                        VanillaPresetCard(
                            preset = preset,
                            selected = preset.id == selected.id,
                            onClick = { selected = preset }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(filtered, key = { it.id }) { preset ->
                        VanillaPresetCard(
                            preset = preset,
                            selected = preset.id == selected.id,
                            onClick = { selected = preset }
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
                    "${selected.name} · ${selected.levelId} · ${selected.musicSeq}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenCSourceImport != null) {
                        OutlinedButton(
                            onClick = onOpenCSourceImport,
                            modifier = Modifier.height(48.dp).testTag("vanilla_paste_c_button")
                        ) {
                            Text("Paste C", maxLines = 1)
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = { onImportPreset(selected) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                        modifier = Modifier.height(48.dp).testTag("confirm_import_vanilla_button")
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import Level")
                    }
                }
            }
        }
    }
}

@Composable
private fun VanillaPresetCard(
    preset: VanillaLevelPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(preset.accentArgb)
    val previewDoc = remember(preset.id) { preset.builder() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) StudioCard else StudioObsidian)
            .border(1.5.dp, if (selected) accent else StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("vanilla_preset_${preset.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = accent.copy(alpha = 0.2f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
        ) {
            Text(
                preset.courseCode,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(preset.name, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${previewDoc.platforms.size} blocks · ${previewDoc.objects.size} objs · ${previewDoc.noSmoothZones.size} sharp zone(s)",
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextSecondary,
                maxLines = 1
            )
        }
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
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
    onRunUpscale: (scaleFactor: Int, enhanceStrength: Float, smoothStrength: Float) -> Unit
) {
    var scaleFactor by remember { mutableIntStateOf(2) }
    var enhanceStrength by remember { mutableFloatStateOf(0.75f) }
    var smoothStrength by remember { mutableFloatStateOf(0.6f) }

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
                    Text("2-Stage Level Upscaler", style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary)
                    Text("Stage 1: Enhance textures · Stage 2: Smooth rough edges", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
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
            PrecisionSlider(
                label = "Stage 1 · Enhance",
                value = enhanceStrength,
                range = 0f..1f,
                readout = "${(enhanceStrength * 100).toInt()}%",
                accent = StudioCyan
            ) { enhanceStrength = it }
            PrecisionSlider(
                label = "Stage 2 · Smooth",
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
                        "No Don't Smoothen ranges yet — Stage 2 will smooth all platforms. Tap Add Range or set ranges inside the Sharp Zones / MB64 Builder tab.",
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
                .fillMaxWidth(if (isHorizontal) 0.90f else 0.94f)
                .heightIn(max = if (isHorizontal) 365.dp else 620.dp)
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
                    settingsPane(Modifier.weight(0.5f).fillMaxHeight())
                    zonesPane(Modifier.weight(0.5f).fillMaxHeight())
                }
            } else {
                settingsPane(Modifier.fillMaxWidth())
                zonesPane(Modifier.weight(1f, fill = false).fillMaxWidth())
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onRunUpscale(scaleFactor, enhanceStrength, smoothStrength) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                    modifier = Modifier.height(48.dp).testTag("confirm_upscale_level_button")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Run 2-Stage Upscale")
                }
            }
        }
    }
}
