package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.codec.AssetUpscaler
import com.example.codec.Sm64Codecs
import com.example.data.LevelDocument
import com.example.data.LevelObject
import com.example.data.NoSmoothZone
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
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioSlate
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import kotlin.math.abs

private const val MB64_GRID_CELLS = 10
private const val MB64_CELL_SIZE = 300f
private const val MB64_HALF_WORLD = (MB64_GRID_CELLS * MB64_CELL_SIZE) * 0.5f // 1500f

private val MB64_OBJECT_PALETTE = listOf(
    Triple("Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin"),
    Triple("Red Coin", "MODEL_RED_COIN", "bhvRedCoin"),
    Triple("Star", "MODEL_STAR", "bhvStar"),
    Triple("Goomba", "MODEL_GOOMBA", "bhvGoomba"),
    Triple("Bob-omb", "MODEL_BLACK_BOBOMB", "bhvBobomb"),
    Triple("Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox"),
    Triple("1-Up", "MODEL_1UP", "bhv1Up"),
    Triple("Thwomp", "MODEL_THWOMP", "bhvThwomp")
)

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
    onAddNoSmoothZone: (NoSmoothZone) -> Unit,
    onUpdateNoSmoothZone: (NoSmoothZone) -> Unit,
    onDeleteNoSmoothZone: (String) -> Unit,
    onOpenVanillaImport: () -> Unit,
    onOpenUpscale: () -> Unit,
    onUpdateLevel: ((LevelDocument) -> LevelDocument) -> Unit,
    modifier: Modifier = Modifier
) {
    val level = project.level ?: LevelDocument()
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Builder", "Objects", "Terrain", "Sharp Zones", "Warps", "Script")
    val activeSharpCount = level.noSmoothZones.count { it.enabled }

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

    val quickActionStrip: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioSlate)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onOpenVanillaImport,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("level_import_vanilla_button")
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Vanilla", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onOpenUpscale,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                    modifier = Modifier.testTag("level_open_upscale_button")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Upscale", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (level.upscaleFactor > 1) {
                    Surface(
                        color = StudioEmerald.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            "${level.upscaleFactor}× HD",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioEmerald,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (activeSharpCount > 0) {
                    Surface(
                        color = StudioAmber.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            "$activeSharpCount sharp",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioAmber,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }

    val inspector: @Composable (Modifier) -> Unit = { m ->
        Column(modifier = m) {
            quickActionStrip()
            ScrollableTabRow(
                selectedTabIndex = activeTab,
                edgePadding = 8.dp,
                containerColor = StudioSlate,
                contentColor = StudioCyan
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("level_tab_${label.lowercase().replace(' ', '_')}")
                    )
                }
            }
            when (activeTab) {
                0 -> MarioBuilder64Tab(
                    level = level,
                    onAddPlatform = onAddPlatform,
                    onDeletePlatform = onDeletePlatform,
                    onAddObject = onAddObject,
                    onDeleteObject = onDeleteObject,
                    onAddNoSmoothZone = onAddNoSmoothZone,
                    onSelectPlatform = onSelectPlatform,
                    onSelectObject = onSelectObject,
                    onOpenUpscale = onOpenUpscale
                )
                1 -> LevelObjectsTab(level, selectedObjectId, onSelectObject, onAddObject, onUpdateObject, onDeleteObject)
                2 -> LevelTerrainTab(
                    level = level,
                    selectedId = selectedPlatformId,
                    onSelect = onSelectPlatform,
                    onAdd = onAddPlatform,
                    onUpdate = onUpdatePlatform,
                    onDelete = onDeletePlatform,
                    onProtectPlatform = { p ->
                        onAddNoSmoothZone(
                            NoSmoothZone(
                                name = "${p.name} Sharp",
                                minX = p.x - p.width * 0.5f - 20f,
                                minY = p.y - p.height - 20f,
                                minZ = p.z - p.depth * 0.5f - 20f,
                                maxX = p.x + p.width * 0.5f + 20f,
                                maxY = p.y + 40f,
                                maxZ = p.z + p.depth * 0.5f + 20f
                            )
                        )
                        activeTab = 3
                    }
                )
                3 -> LevelNoSmoothZonesTab(
                    level = level,
                    selectedPlatformId = selectedPlatformId,
                    onAdd = onAddNoSmoothZone,
                    onUpdate = onUpdateNoSmoothZone,
                    onDelete = onDeleteNoSmoothZone,
                    onOpenUpscale = onOpenUpscale
                )
                4 -> LevelWarpsTab(level, onAddWarp, onDeleteWarp)
                else -> LevelScriptTab(project, level, onUpdateLevel)
            }
        }
    }

    if (isExpanded) {
        Row(
            modifier = modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            viewport(Modifier.weight(1.05f).fillMaxSize())
            inspector(
                Modifier
                    .weight(1.1f)
                    .fillMaxSize()
                    .background(StudioSlate, RoundedCornerShape(16.dp))
                    .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
            )
        }
    } else {
        Column(modifier = modifier.fillMaxSize()) {
            viewport(Modifier.fillMaxWidth().height(235.dp).padding(horizontal = 12.dp, vertical = 6.dp))
            inspector(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun MarioBuilder64Tab(
    level: LevelDocument,
    onAddPlatform: (TerrainPlatform) -> Unit,
    onDeletePlatform: (String) -> Unit,
    onAddObject: (LevelObject) -> Unit,
    onDeleteObject: (String) -> Unit,
    onAddNoSmoothZone: (NoSmoothZone) -> Unit,
    onSelectPlatform: (String?) -> Unit,
    onSelectObject: (String?) -> Unit,
    onOpenUpscale: () -> Unit
) {
    // 0 = Block, 1 = Object, 2 = Erase, 3 = No-Smooth Range
    var toolMode by remember { mutableIntStateOf(0) }
    var activeLayerY by remember { mutableFloatStateOf(0f) }
    var activeSurface by remember { mutableStateOf(SurfaceType.GRASS) }
    var activeObjIdx by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.GridOn, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                    Text("MB64 Tile Builder", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                }
                // Layer elevation stepper
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { activeLayerY = (activeLayerY - 120f).coerceAtLeast(-240f) },
                        modifier = Modifier.testTag("mb64_layer_down")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Lower layer", tint = StudioCyan, modifier = Modifier.size(18.dp))
                    }
                    Surface(
                        color = StudioCard,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Layers, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(14.dp))
                            Text("Y=${activeLayerY.toInt()}", style = MaterialTheme.typography.labelMedium, color = StudioEmerald)
                        }
                    }
                    IconButton(
                        onClick = { activeLayerY = (activeLayerY + 120f).coerceAtMost(720f) },
                        modifier = Modifier.testTag("mb64_layer_up")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Raise layer", tint = StudioCyan, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Tool mode strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = toolMode == 0,
                        onClick = { toolMode = 0 },
                        label = { Text("Block") },
                        modifier = Modifier.testTag("mb64_tool_block")
                    )
                }
                item {
                    FilterChip(
                        selected = toolMode == 1,
                        onClick = { toolMode = 1 },
                        label = { Text("Object") },
                        modifier = Modifier.testTag("mb64_tool_object")
                    )
                }
                item {
                    FilterChip(
                        selected = toolMode == 2,
                        onClick = { toolMode = 2 },
                        label = { Text("Erase") },
                        modifier = Modifier.testTag("mb64_tool_erase")
                    )
                }
                item {
                    FilterChip(
                        selected = toolMode == 3,
                        onClick = { toolMode = 3 },
                        leadingIcon = { Icon(Icons.Rounded.Shield, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(15.dp)) },
                        label = { Text("Don't Smoothen") },
                        modifier = Modifier.testTag("mb64_tool_nosmooth")
                    )
                }
            }
        }

        // Context palette strip (blocks or objects)
        if (toolMode == 0) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SurfaceType.entries) { surf ->
                        FilterChip(
                            selected = activeSurface == surf,
                            onClick = { activeSurface = surf },
                            label = { Text(surf.label) }
                        )
                    }
                }
            }
        } else if (toolMode == 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(MB64_OBJECT_PALETTE) { idx, (label, _, _) ->
                        FilterChip(
                            selected = activeObjIdx == idx,
                            onClick = { activeObjIdx = idx },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // Interactive Top-Down Snap Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioObsidian)
                        .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                        .pointerInput(level, toolMode, activeLayerY, activeSurface, activeObjIdx) {
                            detectTapGestures { offset ->
                                val cellPx = size.width.toFloat() / MB64_GRID_CELLS
                                val gx = (offset.x / cellPx).toInt().coerceIn(0, MB64_GRID_CELLS - 1)
                                val gz = (offset.y / cellPx).toInt().coerceIn(0, MB64_GRID_CELLS - 1)
                                val worldX = -MB64_HALF_WORLD + (gx + 0.5f) * MB64_CELL_SIZE
                                val worldZ = -MB64_HALF_WORLD + (gz + 0.5f) * MB64_CELL_SIZE

                                when (toolMode) {
                                    0 -> {
                                        val existing = level.platforms.firstOrNull {
                                            abs(it.x - worldX) < MB64_CELL_SIZE * 0.45f &&
                                                abs(it.z - worldZ) < MB64_CELL_SIZE * 0.45f &&
                                                abs(it.y - activeLayerY) < 60f
                                        }
                                        if (existing != null) {
                                            onSelectPlatform(existing.id)
                                        } else {
                                            onAddPlatform(
                                                TerrainPlatform(
                                                    name = "${activeSurface.label} ${gx},${gz}",
                                                    x = worldX,
                                                    y = activeLayerY,
                                                    z = worldZ,
                                                    width = MB64_CELL_SIZE,
                                                    height = 80f,
                                                    depth = MB64_CELL_SIZE,
                                                    surface = activeSurface,
                                                    colorArgb = activeSurface.defaultColor
                                                )
                                            )
                                        }
                                    }
                                    1 -> {
                                        val (label, modelId, bhv) = MB64_OBJECT_PALETTE[activeObjIdx]
                                        onAddObject(
                                            LevelObject(
                                                name = "$label ${level.objects.size + 1}",
                                                modelId = modelId,
                                                behavior = bhv,
                                                x = worldX,
                                                y = activeLayerY + 75f,
                                                z = worldZ
                                            )
                                        )
                                    }
                                    2 -> {
                                        val objHit = level.objects.firstOrNull {
                                            abs(it.x - worldX) < MB64_CELL_SIZE * 0.5f &&
                                                abs(it.z - worldZ) < MB64_CELL_SIZE * 0.5f
                                        }
                                        if (objHit != null) {
                                            onDeleteObject(objHit.id)
                                        } else {
                                            val platHit = level.platforms.lastOrNull {
                                                worldX in (it.x - it.width * 0.5f)..(it.x + it.width * 0.5f) &&
                                                    worldZ in (it.z - it.depth * 0.5f)..(it.z + it.depth * 0.5f)
                                            }
                                            if (platHit != null) onDeletePlatform(platHit.id)
                                        }
                                    }
                                    3 -> {
                                        onAddNoSmoothZone(
                                            NoSmoothZone(
                                                name = "Keep-Sharp ${level.noSmoothZones.size + 1}",
                                                minX = worldX - MB64_CELL_SIZE,
                                                minY = activeLayerY - 120f,
                                                minZ = worldZ - MB64_CELL_SIZE,
                                                maxX = worldX + MB64_CELL_SIZE,
                                                maxY = activeLayerY + 260f,
                                                maxZ = worldZ + MB64_CELL_SIZE,
                                                enabled = true,
                                                protectTexture = true,
                                                protectGeometry = true
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        .testTag("mb64_grid_canvas")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cellPx = size.width / MB64_GRID_CELLS
                        fun toGridX(wx: Float) = ((wx + MB64_HALF_WORLD) / (MB64_HALF_WORLD * 2f)) * size.width
                        fun toGridZ(wz: Float) = ((wz + MB64_HALF_WORLD) / (MB64_HALF_WORLD * 2f)) * size.height

                        // Subtle grid lines
                        for (i in 0..MB64_GRID_CELLS) {
                            val p = i * cellPx
                            drawLine(StudioBorder.copy(alpha = 0.3f), Offset(p, 0f), Offset(p, size.height), 1f)
                            drawLine(StudioBorder.copy(alpha = 0.3f), Offset(0f, p), Offset(size.width, p), 1f)
                        }

                        // Draw platforms sorted low-to-high
                        level.platforms.sortedBy { it.y }.forEach { plat ->
                            val left = toGridX(plat.x - plat.width * 0.5f)
                            val top = toGridZ(plat.z - plat.depth * 0.5f)
                            val right = toGridX(plat.x + plat.width * 0.5f)
                            val bottom = toGridZ(plat.z + plat.depth * 0.5f)
                            val isActiveLayer = abs(plat.y - activeLayerY) < 60f
                            val col = Color(plat.colorArgb)
                            drawRect(
                                color = col.copy(alpha = if (isActiveLayer) 0.85f else 0.42f),
                                topLeft = Offset(left, top),
                                size = Size((right - left).coerceAtLeast(4f), (bottom - top).coerceAtLeast(4f))
                            )
                            drawRect(
                                color = when {
                                    plat.smoothed -> StudioEmerald
                                    isActiveLayer -> Color.White.copy(alpha = 0.7f)
                                    else -> Color.Black.copy(alpha = 0.35f)
                                },
                                topLeft = Offset(left, top),
                                size = Size((right - left).coerceAtLeast(4f), (bottom - top).coerceAtLeast(4f)),
                                style = Stroke(width = if (isActiveLayer) 1.8f else 1f)
                            )
                        }

                        // Draw enabled "Don't Smoothen" zones as amber dashed boxes
                        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f)
                        level.noSmoothZones.filter { it.enabled }.forEach { z ->
                            val left = toGridX(minOf(z.minX, z.maxX))
                            val top = toGridZ(minOf(z.minZ, z.maxZ))
                            val right = toGridX(maxOf(z.minX, z.maxX))
                            val bottom = toGridZ(maxOf(z.minZ, z.maxZ))
                            drawRect(
                                color = StudioAmber.copy(alpha = 0.16f),
                                topLeft = Offset(left, top),
                                size = Size((right - left).coerceAtLeast(6f), (bottom - top).coerceAtLeast(6f))
                            )
                            drawRect(
                                color = StudioAmber,
                                topLeft = Offset(left, top),
                                size = Size((right - left).coerceAtLeast(6f), (bottom - top).coerceAtLeast(6f)),
                                style = Stroke(width = 2f, pathEffect = dash)
                            )
                        }

                        // Draw Mario spawn dot
                        drawCircle(
                            StudioEmerald,
                            radius = 6f,
                            center = Offset(toGridX(level.marioSpawn.x), toGridZ(level.marioSpawn.z))
                        )
                        drawCircle(
                            Color.White,
                            radius = 2.5f,
                            center = Offset(toGridX(level.marioSpawn.x), toGridZ(level.marioSpawn.z))
                        )

                        // Draw objects
                        level.objects.forEach { obj ->
                            val col = when {
                                obj.modelId.contains("STAR") -> StudioAmber
                                obj.modelId.contains("COIN") -> Color(0xFFFACC15)
                                obj.modelId.contains("GOOMBA") || obj.modelId.contains("BOBOMB") || obj.modelId.contains("THWOMP") -> StudioRuby
                                else -> StudioCyan
                            }
                            drawCircle(
                                col,
                                radius = 4.5f,
                                center = Offset(toGridX(obj.x), toGridZ(obj.z))
                            )
                        }
                    }
                }

                // Compact legend & shortcut column
                Column(
                    modifier = Modifier.width(114.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        when (toolMode) {
                            0 -> "Tap grid to snap a 300×300 ${activeSurface.label} block at Y=${activeLayerY.toInt()}."
                            1 -> "Tap grid to drop ${MB64_OBJECT_PALETTE[activeObjIdx].first} above Y=${activeLayerY.toInt()}."
                            2 -> "Tap grid to erase top object or block."
                            else -> "Tap grid to stamp a 2×2 Don't Smoothen zone."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextSecondary
                    )
                    Text("Green = Spawn/Smoothed", style = MaterialTheme.typography.labelSmall, color = StudioEmerald)
                    Text("Amber = Keep-Sharp", style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                    Text("${level.platforms.size} blocks · ${level.objects.size} objs", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                    OutlinedButton(
                        onClick = onOpenUpscale,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Upscale", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelNoSmoothZonesTab(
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
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                        Text("Don't Smoothen (${level.noSmoothZones.size})", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                    }
                    Button(
                        onClick = {
                            val z = NoSmoothZone(name = "Sharp Zone ${level.noSmoothZones.size + 1}")
                            onAdd(z)
                            selectedZoneId = z.id
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                        modifier = Modifier.testTag("add_nosmooth_zone_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Zone")
                    }
                }
                Text(
                    "Any platform or texture overlapping an enabled range stays crisp when Stage 2 edge smoothing runs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            modifier = Modifier.testTag("wrap_selected_platform_button")
                        ) {
                            Text("Wrap '${selPlat.name}'", maxLines = 1)
                        }
                    }
                    OutlinedButton(onClick = onOpenUpscale) {
                        Text("Preview Upscale", maxLines = 1)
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
                            label = { Text(if (z.enabled) z.name else "${z.name} (off)") }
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
                        Text(selected.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = StudioAmber)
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
                        label = { Text("Range Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = selected.protectGeometry,
                            onClick = { onUpdate(selected.copy(protectGeometry = !selected.protectGeometry)) },
                            label = { Text("Keep Geometry Sharp") }
                        )
                        FilterChip(
                            selected = selected.protectTexture,
                            onClick = { onUpdate(selected.copy(protectTexture = !selected.protectTexture)) },
                            label = { Text("Keep Texture Sharp") }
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
    onDelete: (String) -> Unit,
    onProtectPlatform: (TerrainPlatform) -> Unit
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
            val isProtected = AssetUpscaler.isPlatformProtectedFromSmooth(selected, level.noSmoothZones)
            item {
                StudioCardPanel {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(selected.name, style = MaterialTheme.typography.titleSmall, color = StudioEmerald)
                            if (isProtected) {
                                Text("Protected by Don't Smoothen zone", style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                            } else if (selected.smoothed) {
                                Text("Stage 2 edge-smoothed", style = MaterialTheme.typography.labelSmall, color = StudioEmerald)
                            }
                        }
                        Row {
                            IconButton(onClick = { onProtectPlatform(selected) }) {
                                Icon(Icons.Rounded.Shield, contentDescription = "Protect from smoothing", tint = StudioAmber)
                            }
                            IconButton(onClick = { onDelete(selected.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete platform", tint = StudioRuby)
                            }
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
