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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.codec.AssetUpscaler
import com.example.codec.Sm64Codecs
import com.example.data.LevelDocument
import com.example.data.LevelObject
import com.example.data.NoSmoothZone
import com.example.data.PlatformShape
import com.example.data.SM64_BEHAVIOR_PRESETS
import com.example.data.SM64_MODEL_PRESETS
import com.example.data.StudioProject
import com.example.data.SurfaceType
import com.example.data.TerrainPlatform
import com.example.data.WarpNode
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
internal fun Mb64EditDrawerTab(
    level: LevelDocument,
    selectedPlatformId: String?,
    selectedObjectId: String?,
    onSelectPlatform: (String?) -> Unit,
    onSelectObject: (String?) -> Unit,
    onUpdatePlatform: (TerrainPlatform) -> Unit,
    onDeletePlatform: (String) -> Unit,
    onUpdateObject: (LevelObject) -> Unit,
    onDeleteObject: (String) -> Unit,
    onProtectPlatform: (TerrainPlatform) -> Unit
) {
    val selPlat = level.platforms.firstOrNull { it.id == selectedPlatformId }
    val selObj = level.objects.firstOrNull { it.id == selectedObjectId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (selObj != null) {
            item {
                StudioCardPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            selObj.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = StudioAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onDeleteObject(selObj.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete object", tint = StudioRuby)
                        }
                    }
                    OutlinedTextField(
                        value = selObj.name,
                        onValueChange = { onUpdateObject(selObj.copy(name = it)) },
                        label = { Text("Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Model", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SM64_MODEL_PRESETS) { m ->
                            FilterChip(
                                selected = selObj.modelId == m,
                                onClick = { onUpdateObject(selObj.copy(modelId = m)) },
                                label = { Text(m.removePrefix("MODEL_"), maxLines = 1) }
                            )
                        }
                    }
                    Text("Behavior", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SM64_BEHAVIOR_PRESETS) { b ->
                            FilterChip(
                                selected = selObj.behavior == b,
                                onClick = { onUpdateObject(selObj.copy(behavior = b)) },
                                label = { Text(b.removePrefix("bhv"), maxLines = 1) }
                            )
                        }
                    }
                    PrecisionSlider("X", selObj.x, -1600f..1600f, "${selObj.x.toInt()}", StudioRuby) { onUpdateObject(selObj.copy(x = it)) }
                    PrecisionSlider("Y", selObj.y, -200f..1000f, "${selObj.y.toInt()}", StudioEmerald) { onUpdateObject(selObj.copy(y = it)) }
                    PrecisionSlider("Z", selObj.z, -1600f..1600f, "${selObj.z.toInt()}", StudioCyan) { onUpdateObject(selObj.copy(z = it)) }
                    PrecisionSlider("Yaw", selObj.ry, -180f..180f, "${selObj.ry.toInt()}°", StudioAmber) { onUpdateObject(selObj.copy(ry = it)) }
                }
            }
        } else if (selPlat != null) {
            val isProtected = AssetUpscaler.isPlatformProtectedFromSmooth(selPlat, level.noSmoothZones)
            item {
                StudioCardPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                selPlat.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = StudioEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (isProtected) "Keep-Sharp active" else if (selPlat.smoothed) "Edge-smoothed" else selPlat.shape.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isProtected) StudioAmber else StudioTextSecondary
                            )
                        }
                        Row {
                            IconButton(onClick = { onProtectPlatform(selPlat) }) {
                                Icon(Icons.Rounded.Shield, contentDescription = "Protect from smoothing", tint = StudioAmber)
                            }
                            IconButton(onClick = { onDeletePlatform(selPlat.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete block", tint = StudioRuby)
                            }
                        }
                    }
                    Text("Shape", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PlatformShape.entries) { sh ->
                            FilterChip(
                                selected = selPlat.shape == sh,
                                onClick = { onUpdatePlatform(selPlat.copy(shape = sh)) },
                                label = { Text(sh.label, maxLines = 1) }
                            )
                        }
                    }
                    Text("Surface", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SurfaceType.entries) { surf ->
                            FilterChip(
                                selected = selPlat.surface == surf,
                                onClick = { onUpdatePlatform(selPlat.copy(surface = surf, colorArgb = surf.defaultColor)) },
                                label = { Text(surf.label, maxLines = 1) }
                            )
                        }
                    }
                    PrecisionSlider("X", selPlat.x, -1600f..1600f, "${selPlat.x.toInt()}", StudioRuby) { onUpdatePlatform(selPlat.copy(x = it)) }
                    PrecisionSlider("Y", selPlat.y, -300f..960f, "${selPlat.y.toInt()}", StudioEmerald) { onUpdatePlatform(selPlat.copy(y = it)) }
                    PrecisionSlider("Z", selPlat.z, -1600f..1600f, "${selPlat.z.toInt()}", StudioCyan) { onUpdatePlatform(selPlat.copy(z = it)) }
                    PrecisionSlider("Width", selPlat.width, 80f..2400f, "${selPlat.width.toInt()}", StudioAmber) { onUpdatePlatform(selPlat.copy(width = it)) }
                    PrecisionSlider("Height", selPlat.height, 20f..600f, "${selPlat.height.toInt()}", StudioAmber) { onUpdatePlatform(selPlat.copy(height = it)) }
                    PrecisionSlider("Depth", selPlat.depth, 80f..2400f, "${selPlat.depth.toInt()}", StudioAmber) { onUpdatePlatform(selPlat.copy(depth = it)) }
                }
            }
        } else {
            item {
                Text(
                    "Pick a block or object below (or tap one in the 3D viewport).",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTextSecondary
                )
            }
        }

        item {
            Text("Blocks (${level.platforms.size})", style = MaterialTheme.typography.labelMedium, color = StudioCyan)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(level.platforms, key = { it.id }) { p ->
                    FilterChip(
                        selected = p.id == selectedPlatformId && selectedObjectId == null,
                        onClick = { onSelectObject(null); onSelectPlatform(p.id) },
                        label = { Text(p.name, maxLines = 1) }
                    )
                }
            }
        }
        item {
            Text("Objects (${level.objects.size})", style = MaterialTheme.typography.labelMedium, color = StudioAmber)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(level.objects, key = { it.id }) { o ->
                    FilterChip(
                        selected = o.id == selectedObjectId,
                        onClick = { onSelectPlatform(null); onSelectObject(o.id) },
                        label = { Text(o.name, maxLines = 1) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun Mb64SharpDrawerTab(
    level: LevelDocument,
    selectedPlatformId: String?,
    onAdd: (NoSmoothZone) -> Unit,
    onUpdate: (NoSmoothZone) -> Unit,
    onDelete: (String) -> Unit,
    onOpenUpscale: () -> Unit
) {
    var selectedZoneId by remember(level.noSmoothZones.size) {
        mutableStateOf(level.noSmoothZones.firstOrNull()?.id)
    }
    val selected = level.noSmoothZones.firstOrNull { it.id == selectedZoneId } ?: level.noSmoothZones.firstOrNull()
    val selPlat = level.platforms.firstOrNull { it.id == selectedPlatformId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                        Text("Sharp (${level.noSmoothZones.size})", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                    }
                    Button(
                        onClick = {
                            val z = NoSmoothZone(name = "Sharp ${level.noSmoothZones.size + 1}")
                            onAdd(z)
                            selectedZoneId = z.id
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                        modifier = Modifier.testTag("add_nosmooth_zone_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Add", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (selPlat != null) {
                        OutlinedButton(
                            onClick = {
                                val z = NoSmoothZone(
                                    name = "${selPlat.name} Sharp",
                                    minX = selPlat.x - selPlat.width * 0.5f - 20f,
                                    minY = selPlat.y - selPlat.height - 20f,
                                    minZ = selPlat.z - selPlat.depth * 0.5f - 20f,
                                    maxX = selPlat.x + selPlat.width * 0.5f + 20f,
                                    maxY = selPlat.y + 40f,
                                    maxZ = selPlat.z + selPlat.depth * 0.5f + 20f
                                )
                                onAdd(z)
                                selectedZoneId = z.id
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("wrap_selected_platform_button")
                        ) {
                            Text("Wrap Sel.", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenUpscale,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Preview Upscale", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (level.noSmoothZones.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(level.noSmoothZones, key = { it.id }) { z ->
                        FilterChip(
                            selected = z.id == selected?.id,
                            onClick = { selectedZoneId = z.id },
                            label = { Text(if (z.enabled) z.name else "${z.name} (off)", maxLines = 1) }
                        )
                    }
                }
            }
        }

        if (selected != null) {
            item {
                StudioCardPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            selected.name,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = StudioAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = selected.enabled,
                                onCheckedChange = { onUpdate(selected.copy(enabled = it)) }
                            )
                            IconButton(onClick = { onDelete(selected.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete zone", tint = StudioRuby)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = selected.name,
                        onValueChange = { onUpdate(selected.copy(name = it)) },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selected.protectGeometry,
                            onClick = { onUpdate(selected.copy(protectGeometry = !selected.protectGeometry)) },
                            label = { Text("Geom", maxLines = 1) }
                        )
                        FilterChip(
                            selected = selected.protectTexture,
                            onClick = { onUpdate(selected.copy(protectTexture = !selected.protectTexture)) },
                            label = { Text("Tex", maxLines = 1) }
                        )
                    }
                    PrecisionSlider("Min X", selected.minX, -1800f..1800f, "${selected.minX.toInt()}", StudioRuby) { onUpdate(selected.copy(minX = it)) }
                    PrecisionSlider("Max X", selected.maxX, -1800f..1800f, "${selected.maxX.toInt()}", StudioRuby) { onUpdate(selected.copy(maxX = it)) }
                    PrecisionSlider("Min Y", selected.minY, -400f..900f, "${selected.minY.toInt()}", StudioEmerald) { onUpdate(selected.copy(minY = it)) }
                    PrecisionSlider("Max Y", selected.maxY, -400f..1000f, "${selected.maxY.toInt()}", StudioEmerald) { onUpdate(selected.copy(maxY = it)) }
                    PrecisionSlider("Min Z", selected.minZ, -1800f..1800f, "${selected.minZ.toInt()}", StudioCyan) { onUpdate(selected.copy(minZ = it)) }
                    PrecisionSlider("Max Z", selected.maxZ, -1800f..1800f, "${selected.maxZ.toInt()}", StudioCyan) { onUpdate(selected.copy(maxZ = it)) }
                }
            }
        }
    }
}

@Composable
internal fun Mb64WarpsDrawerTab(
    level: LevelDocument,
    onAdd: (WarpNode) -> Unit,
    onDelete: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Warps (${level.warps.size})", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                Button(
                    onClick = { onAdd(WarpNode(id = 0x0A + level.warps.size, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x0A)) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                    modifier = Modifier.testTag("add_warp_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Add", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        itemsIndexed(level.warps) { idx, w ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioCard, RoundedCornerShape(10.dp))
                    .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "0x${w.id.toString(16).uppercase().padStart(2, '0')} → ${w.destLevel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Area ${w.destArea} · Node 0x${w.destNode.toString(16).uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextSecondary
                    )
                }
                IconButton(onClick = { onDelete(idx) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete warp", tint = StudioRuby, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
internal fun Mb64ScriptDrawerTab(
    project: StudioProject,
    level: LevelDocument,
    onUpdateLevel: ((LevelDocument) -> LevelDocument) -> Unit
) {
    val scriptPreview = remember(project, level) {
        Sm64Codecs.generateLevelC(project).values.firstOrNull().orEmpty()
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    label = { Text("Music Seq") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PrecisionSlider(
                    "Spawn Y",
                    level.marioSpawn.y,
                    0f..700f,
                    "${level.marioSpawn.y.toInt()}",
                    StudioEmerald
                ) { y -> onUpdateLevel { it.copy(marioSpawn = it.marioSpawn.copy(y = y)) } }
            }
        }
        item {
            StudioCardPanel {
                Text("script.c", style = MaterialTheme.typography.labelMedium, color = StudioCyan)
                Text(scriptPreview, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
            }
        }
    }
}
