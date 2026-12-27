package com.example.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.codec.Sm64Codecs
import com.example.data.LevelDocument
import com.example.data.LevelObject
import com.example.data.SM64_BEHAVIOR_PRESETS
import com.example.data.SM64_MODEL_PRESETS
import com.example.data.StudioProject
import com.example.data.SurfaceType
import com.example.data.TerrainPlatform
import com.example.data.WarpNode
import com.example.render.LevelViewport3D
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioSlate
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun LevelEditorScreen(
    project: StudioProject,
    selectedObjectId: String?,
    selectedPlatformId: String?,
    showGrid: Boolean,
    showAxes: Boolean,
    isExpanded: Boolean,
    onSelectObject: (String?) -> Unit,
    onSelectPlatform: (String?) -> Unit,
    onAddObject: (LevelObject) -> Unit,
    onUpdateObject: (LevelObject) -> Unit,
    onDeleteObject: (String) -> Unit,
    onAddPlatform: (TerrainPlatform) -> Unit,
    onUpdatePlatform: (TerrainPlatform) -> Unit,
    onDeletePlatform: (String) -> Unit,
    onAddWarp: (WarpNode) -> Unit,
    onDeleteWarp: (Int) -> Unit,
    onUpdateLevel: ((LevelDocument) -> LevelDocument) -> Unit,
    modifier: Modifier = Modifier
) {
    val level = project.level ?: LevelDocument()
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Objects", "Terrain", "Warps", "Script")

    val viewport: @Composable (Modifier) -> Unit = { m ->
        LevelViewport3D(
            level = level,
            selectedObjectId = selectedObjectId,
            selectedPlatformId = selectedPlatformId,
            showGrid = showGrid,
            showAxes = showAxes,
            onSelectObject = onSelectObject,
            modifier = m
        )
    }

    val inspector: @Composable (Modifier) -> Unit = { m ->
        Column(modifier = m) {
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = StudioSlate,
                contentColor = StudioCyan
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("level_tab_${label.lowercase()}")
                    )
                }
            }
            when (activeTab) {
                0 -> LevelObjectsTab(level, selectedObjectId, onSelectObject, onAddObject, onUpdateObject, onDeleteObject)
                1 -> LevelTerrainTab(level, selectedPlatformId, onSelectPlatform, onAddPlatform, onUpdatePlatform, onDeletePlatform)
                2 -> LevelWarpsTab(level, onAddWarp, onDeleteWarp)
                else -> LevelScriptTab(project, level, onUpdateLevel)
            }
        }
    }

    if (isExpanded) {
        Row(
            modifier = modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            viewport(Modifier.weight(1.15f).fillMaxSize())
            inspector(Modifier.weight(1f).fillMaxSize().background(StudioSlate, RoundedCornerShape(16.dp)).border(1.dp, StudioBorder, RoundedCornerShape(16.dp)))
        }
    } else {
        Column(modifier = modifier.fillMaxSize()) {
            viewport(Modifier.fillMaxWidth().height(250.dp).padding(horizontal = 12.dp, vertical = 8.dp))
            inspector(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun LevelObjectsTab(
    level: LevelDocument,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    onAdd: (LevelObject) -> Unit,
    onUpdate: (LevelObject) -> Unit,
    onDelete: (String) -> Unit
) {
    val selected = level.objects.firstOrNull { it.id == selectedId }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Placed Objects (${level.objects.size})", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                Button(
                    onClick = {
                        onAdd(
                            LevelObject(
                                name = "Coin ${level.objects.size + 1}",
                                modelId = "MODEL_YELLOW_COIN",
                                behavior = "bhvYellowCoin",
                                x = ((level.objects.size % 3) - 1) * 160f,
                                y = 130f,
                                z = -120f
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                    modifier = Modifier.testTag("add_level_object_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Object")
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(level.objects, key = { it.id }) { obj ->
                    FilterChip(
                        selected = obj.id == selectedId,
                        onClick = { onSelect(obj.id) },
                        label = { Text(obj.name) }
                    )
                }
            }
        }
        if (selected != null) {
            item {
                StudioCardPanel {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Edit: ${selected.name}", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                        IconButton(onClick = { onDelete(selected.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete object", tint = StudioRuby)
                        }
                    }
                    OutlinedTextField(
                        value = selected.name,
                        onValueChange = { onUpdate(selected.copy(name = it)) },
                        label = { Text("Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Model Preset", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SM64_MODEL_PRESETS) { m ->
                            FilterChip(
                                selected = selected.modelId == m,
                                onClick = { onUpdate(selected.copy(modelId = m)) },
                                label = { Text(m.removePrefix("MODEL_")) }
                            )
                        }
                    }
                    Text("Behavior Preset", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SM64_BEHAVIOR_PRESETS) { b ->
                            FilterChip(
                                selected = selected.behavior == b,
                                onClick = { onUpdate(selected.copy(behavior = b)) },
                                label = { Text(b.removePrefix("bhv")) }
                            )
                        }
                    }
                    PrecisionSlider("X", selected.x, -1600f..1600f, "${selected.x.toInt()}", StudioRuby) { onUpdate(selected.copy(x = it)) }
                    PrecisionSlider("Y", selected.y, -200f..1000f, "${selected.y.toInt()}", StudioEmerald) { onUpdate(selected.copy(y = it)) }
                    PrecisionSlider("Z", selected.z, -1600f..1600f, "${selected.z.toInt()}", StudioCyan) { onUpdate(selected.copy(z = it)) }
                    PrecisionSlider("Yaw", selected.ry, -180f..180f, "${selected.ry.toInt()}°", StudioAmber) { onUpdate(selected.copy(ry = it)) }
                }
            }
        }
    }
}

@Composable
private fun LevelTerrainTab(
    level: LevelDocument,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    onAdd: (TerrainPlatform) -> Unit,
    onUpdate: (TerrainPlatform) -> Unit,
    onDelete: (String) -> Unit
) {
    val selected = level.platforms.firstOrNull { it.id == selectedId }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Terrain Platforms (${level.platforms.size})", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                Button(
                    onClick = {
                        onAdd(
                            TerrainPlatform(
                                name = "Platform ${level.platforms.size + 1}",
                                y = level.platforms.size * 110f,
                                z = -level.platforms.size * 380f
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = Color(0xFF022419)),
                    modifier = Modifier.testTag("add_platform_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Platform")
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(level.platforms, key = { it.id }) { p ->
                    FilterChip(selected = p.id == selectedId, onClick = { onSelect(p.id) }, label = { Text(p.name) })
                }
            }
        }
        if (selected != null) {
            item {
                StudioCardPanel {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(selected.name, style = MaterialTheme.typography.titleSmall, color = StudioEmerald)
                        IconButton(onClick = { onDelete(selected.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete platform", tint = StudioRuby)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SurfaceType.entries) { surf ->
                            FilterChip(
                                selected = selected.surface == surf,
                                onClick = { onUpdate(selected.copy(surface = surf, colorArgb = surf.defaultColor)) },
                                label = { Text(surf.label) }
                            )
                        }
                    }
                    PrecisionSlider("X", selected.x, -1400f..1400f, "${selected.x.toInt()}", StudioRuby) { onUpdate(selected.copy(x = it)) }
                    PrecisionSlider("Y", selected.y, -300f..800f, "${selected.y.toInt()}", StudioEmerald) { onUpdate(selected.copy(y = it)) }
                    PrecisionSlider("Z", selected.z, -1600f..1400f, "${selected.z.toInt()}", StudioCyan) { onUpdate(selected.copy(z = it)) }
                    PrecisionSlider("Width", selected.width, 160f..1400f, "${selected.width.toInt()}", StudioAmber) { onUpdate(selected.copy(width = it)) }
                    PrecisionSlider("Depth", selected.depth, 160f..1400f, "${selected.depth.toInt()}", StudioAmber) { onUpdate(selected.copy(depth = it)) }
                }
            }
        }
    }
}

@Composable
private fun LevelWarpsTab(
    level: LevelDocument,
    onAdd: (WarpNode) -> Unit,
    onDelete: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Warp Nodes (${level.warps.size})", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                Button(
                    onClick = { onAdd(WarpNode(id = 0x0A + level.warps.size, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x0A)) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                    modifier = Modifier.testTag("add_warp_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Warp")
                }
            }
        }
        itemsIndexed(level.warps) { idx, w ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioCard, RoundedCornerShape(12.dp))
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "WARP_NODE 0x${w.id.toString(16).uppercase().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioAmber
                    )
                    Text(
                        "→ ${w.destLevel} (Area ${w.destArea}, Node 0x${w.destNode.toString(16).uppercase()})",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                }
                IconButton(onClick = { onDelete(idx) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete warp", tint = StudioRuby)
                }
            }
        }
    }
}

@Composable
private fun LevelScriptTab(
    project: StudioProject,
    level: LevelDocument,
    onUpdateLevel: ((LevelDocument) -> LevelDocument) -> Unit
) {
    val scriptPreview = remember(project, level) {
        Sm64Codecs.generateLevelC(project).values.firstOrNull().orEmpty()
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            StudioCardPanel {
                OutlinedTextField(
                    value = level.levelId,
                    onValueChange = { id -> onUpdateLevel { it.copy(levelId = id) } },
                    label = { Text("Level ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = level.musicSeq,
                    onValueChange = { m -> onUpdateLevel { it.copy(musicSeq = m) } },
                    label = { Text("Music Sequence") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PrecisionSlider(
                    "Mario Spawn Y",
                    level.marioSpawn.y,
                    0f..600f,
                    "${level.marioSpawn.y.toInt()}",
                    StudioEmerald
                ) { y -> onUpdateLevel { it.copy(marioSpawn = it.marioSpawn.copy(y = y)) } }
            }
        }
        item {
            StudioCardPanel {
                Text("Generated script.c Preview", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                Text(scriptPreview, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
            }
        }
    }
}
