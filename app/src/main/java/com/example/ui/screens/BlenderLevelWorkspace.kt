package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.EditorSkillLevel
import com.example.data.LevelDocument
import com.example.data.LevelObject
import com.example.data.NoSmoothZone
import com.example.data.PlatformShape
import com.example.data.StudioProject
import com.example.data.SurfaceType
import com.example.data.TerrainPlatform
import com.example.data.UpscaleStyle
import com.example.data.WarpNode
import com.example.render.LevelViewport3D
import com.example.render.V3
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

private enum class BlenderLevelGizmo(val shortLabel: String, val title: String) {
    SELECT("Sel", "Select"),
    GRAB("G", "Move"),
    ROTATE("R", "Rotate"),
    SCALE("S", "Scale")
}

@Composable
internal fun AdvancedBlenderLevelWorkspace(
    project: StudioProject,
    level: LevelDocument,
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
    onOpenLevelFolderImport: () -> Unit,
    onOpenUpscale: () -> Unit,
    onUpdateLevel: ((LevelDocument) -> LevelDocument) -> Unit,
    onSwitchToBeginner: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Properties tabs: 0=Edit/Fast64, 1=Sharp Zones, 2=Warps, 3=Script C
    var propTab by remember { mutableIntStateOf(0) }
    var gizmo by remember { mutableStateOf(BlenderLevelGizmo.GRAB) }
    var snapStep by remember { mutableFloatStateOf(100f) }
    var nPanelOpen by remember(isExpanded) { mutableStateOf(isExpanded) }
    var cursor3DX by remember(level.levelId) { mutableFloatStateOf(0f) }
    var cursor3DY by remember(level.levelId) { mutableFloatStateOf(0f) }
    var cursor3DZ by remember(level.levelId) { mutableFloatStateOf(0f) }
    var resetCamTick by remember { mutableIntStateOf(0) }
    var zoomCounter by remember { mutableIntStateOf(0) }
    var zoomCommand by remember { mutableStateOf<Pair<Int, Float>?>(null) }

    val selPlat = level.platforms.firstOrNull { it.id == selectedPlatformId }
    val selObj = level.objects.firstOrNull { it.id == selectedObjectId }
    val activeStyle = UpscaleStyle.fromId(level.upscaleStyleId)

    val wrapSelectedPlatform: (TerrainPlatform) -> Unit = { p ->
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
    }

    val nudgeAxis: (Float, Float, Float) -> Unit = { dx, dy, dz ->
        val step = snapStep
        when (gizmo) {
            BlenderLevelGizmo.SELECT, BlenderLevelGizmo.GRAB -> {
                when {
                    selObj != null -> onUpdateObject(
                        selObj.copy(
                            x = selObj.x + dx * step,
                            y = selObj.y + dy * step,
                            z = selObj.z + dz * step
                        )
                    )
                    selPlat != null -> onUpdatePlatform(
                        selPlat.copy(
                            x = selPlat.x + dx * step,
                            y = selPlat.y + dy * step,
                            z = selPlat.z + dz * step
                        )
                    )
                    else -> {
                        cursor3DX += dx * step
                        cursor3DY += dy * step
                        cursor3DZ += dz * step
                    }
                }
            }
            BlenderLevelGizmo.ROTATE -> {
                val deg = if (dx != 0f) dx * 15f else if (dy != 0f) dy * 15f else dz * 15f
                if (selObj != null) {
                    onUpdateObject(selObj.copy(ry = (selObj.ry + deg).coerceIn(-180f, 180f)))
                } else if (selPlat != null) {
                    val shapes = PlatformShape.entries
                    val nextIdx = (shapes.indexOf(selPlat.shape) + if (deg >= 0f) 1 else shapes.size - 1) % shapes.size
                    onUpdatePlatform(selPlat.copy(shape = shapes[nextIdx]))
                }
            }
            BlenderLevelGizmo.SCALE -> {
                if (selPlat != null) {
                    onUpdatePlatform(
                        selPlat.copy(
                            width = (selPlat.width + dx * step).coerceIn(80f, 2400f),
                            height = (selPlat.height + dy * (step * 0.4f)).coerceIn(20f, 600f),
                            depth = (selPlat.depth + dz * step).coerceIn(80f, 2400f)
                        )
                    )
                } else if (selObj != null) {
                    onUpdateObject(selObj.copy(y = selObj.y + dy * (step * 0.5f)))
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize().background(StudioObsidian)) {
        // ==================== BLENDER TOP HEADER BAR ====================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioSlate)
                .border(1.dp, StudioBorder.copy(alpha = 0.65f))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Fast64 badge
            Surface(
                color = StudioAmber.copy(alpha = 0.18f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .border(1.dp, StudioAmber.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onSwitchToBeginner)
                    .testTag("level_skill_mode_toggle")
            ) {
                Row(
                    modifier = Modifier.height(48.dp).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        EditorSkillLevel.ADVANCED.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = StudioAmber,
                        maxLines = 1
                    )
                    Text("Switch", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                }
            }

            // Transform mode pills: G / R / S
            BlenderLevelGizmo.entries.forEach { mode ->
                val sel = gizmo == mode
                BlenderHeaderChip(
                    label = "${mode.shortLabel} ${mode.title}",
                    selected = sel,
                    accent = StudioAmber,
                    tag = "blender_gizmo_${mode.name.lowercase()}"
                ) { gizmo = mode }
            }

            // Snap increment toggle
            BlenderHeaderChip(
                label = "Snap ${snapStep.toInt()}u",
                selected = snapStep == 25f,
                accent = StudioCyan,
                tag = "blender_snap_toggle"
            ) { snapStep = if (snapStep == 100f) 25f else 100f }

            // Fast64 N-Panel tab pills
            val tabs = listOf("Fast64", "Sharp", "Warps", "F3D C")
            tabs.forEachIndexed { idx, lbl ->
                BlenderHeaderChip(
                    label = lbl,
                    selected = propTab == idx,
                    accent = StudioEmerald,
                    tag = "blender_level_tab_$idx"
                ) {
                    propTab = idx
                    nPanelOpen = true
                }
            }

            // Batch Level Pack Import
            BlenderHeaderChip(
                label = "Level Pack",
                selected = false,
                accent = StudioCyan,
                icon = Icons.Rounded.FolderOpen,
                tag = "level_import_folder_button"
            ) { onOpenLevelFolderImport() }

            // Render96 Upscaler
            BlenderHeaderChip(
                label = if (activeStyle == UpscaleStyle.STANDARD) "Render96 HD" else activeStyle.badge,
                selected = activeStyle != UpscaleStyle.STANDARD,
                accent = StudioAmber,
                icon = Icons.Rounded.AutoFixHigh,
                tag = "level_open_upscale_button"
            ) { onOpenUpscale() }

            IconButton(
                onClick = { nPanelOpen = !nPanelOpen },
                modifier = Modifier.testTag("blender_toggle_npanel")
            ) {
                Icon(
                    Icons.Rounded.Dashboard,
                    contentDescription = if (nPanelOpen) "Hide Outliner & N-Panel" else "Show Outliner & N-Panel",
                    tint = if (nPanelOpen) StudioEmerald else StudioTextSecondary
                )
            }
        }

        // ==================== WORKSPACE BODY ====================
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Left Vertical Blender T-Panel
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .background(StudioSlate.copy(alpha = 0.92f))
                    .border(1.dp, StudioBorder.copy(alpha = 0.5f))
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BlenderToolButton(Icons.Rounded.NearMe, "Sel", gizmo == BlenderLevelGizmo.SELECT, StudioCyan, "tpanel_select") {
                    gizmo = BlenderLevelGizmo.SELECT
                }
                BlenderToolButton(Icons.Rounded.OpenWith, "Grab", gizmo == BlenderLevelGizmo.GRAB, StudioAmber, "tpanel_grab") {
                    gizmo = BlenderLevelGizmo.GRAB
                }
                BlenderToolButton(Icons.Rounded.RotateRight, "Rot", gizmo == BlenderLevelGizmo.ROTATE, StudioEmerald, "tpanel_rotate") {
                    gizmo = BlenderLevelGizmo.ROTATE
                }
                BlenderToolButton(Icons.Rounded.ZoomOutMap, "Scale", gizmo == BlenderLevelGizmo.SCALE, StudioCyan, "tpanel_scale") {
                    gizmo = BlenderLevelGizmo.SCALE
                }
                BlenderToolButton(Icons.Rounded.AddBox, "+Mesh", false, StudioEmerald, "tpanel_add_mesh") {
                    val p = TerrainPlatform(
                        name = "Mesh ${level.platforms.size + 1}",
                        x = cursor3DX,
                        y = cursor3DY,
                        z = cursor3DZ,
                        width = 400f,
                        height = 80f,
                        depth = 400f,
                        surface = SurfaceType.GRASS,
                        colorArgb = SurfaceType.GRASS.defaultColor
                    )
                    onAddPlatform(p)
                    onSelectObject(null)
                    onSelectPlatform(p.id)
                }
                BlenderToolButton(Icons.Rounded.Shield, "+Sharp", false, StudioAmber, "tpanel_add_sharp") {
                    if (selPlat != null) wrapSelectedPlatform(selPlat)
                    else onAddNoSmoothZone(NoSmoothZone(name = "Sharp ${level.noSmoothZones.size + 1}"))
                    propTab = 1
                    nPanelOpen = true
                }
            }

            // Central 3D Viewport + Active Axis Transform Bar
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                LevelViewport3D(
                    level = level,
                    selectedObjectId = selectedObjectId,
                    selectedPlatformId = selectedPlatformId,
                    showGrid = showGrid,
                    showAxes = showAxes,
                    onSelectObject = onSelectObject,
                    cursorCenter = V3(cursor3DX, cursor3DY, cursor3DZ),
                    cursorSize = V3(220f, 80f, 220f),
                    cursorColor = StudioAmber,
                    showOverlayHud = false,
                    resetCamTick = resetCamTick,
                    zoomCommand = zoomCommand,
                    modifier = Modifier.fillMaxSize()
                )

                // Top-left Blender View Overlay + Top-right Camera Controls
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = StudioSlate.copy(alpha = 0.86f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.border(1.dp, StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    ) {
                        Text(
                            text = selObj?.let { "Active: ${it.name} (${it.modelId.removePrefix("MODEL_")})" }
                                ?: selPlat?.let { "Active: ${it.name} · ${it.width.toInt()}×${it.depth.toInt()}" }
                                ?: "3D Cursor (${cursor3DX.toInt()}, ${cursor3DY.toInt()}, ${cursor3DZ.toInt()})",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        color = StudioSlate.copy(alpha = 0.86f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.border(1.dp, StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { zoomCounter++; zoomCommand = zoomCounter to 1.25f },
                                modifier = Modifier.testTag("viewport_zoom_out")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", tint = StudioCyan, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { zoomCounter++; zoomCommand = zoomCounter to 0.8f },
                                modifier = Modifier.testTag("viewport_zoom_in")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Zoom in", tint = StudioCyan, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { resetCamTick++ },
                                modifier = Modifier.testTag("viewport_reset_cam")
                            ) {
                                Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Reset camera", tint = StudioAmber, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Bottom Axis Transform Nudge Strip
                Surface(
                    color = StudioSlate.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                        .border(1.dp, StudioBorder.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "${gizmo.shortLabel}:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = StudioAmber,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        AxisNudgeBtn("-X", StudioRuby) { nudgeAxis(-1f, 0f, 0f) }
                        AxisNudgeBtn("+X", StudioRuby) { nudgeAxis(1f, 0f, 0f) }
                        AxisNudgeBtn("-Y", StudioEmerald) { nudgeAxis(0f, -1f, 0f) }
                        AxisNudgeBtn("+Y", StudioEmerald) { nudgeAxis(0f, 1f, 0f) }
                        AxisNudgeBtn("-Z", StudioCyan) { nudgeAxis(0f, 0f, -1f) }
                        AxisNudgeBtn("+Z", StudioCyan) { nudgeAxis(0f, 0f, 1f) }
                    }
                }
            }

            // Right Split Outliner + Fast64 N-Panel
            if (nPanelOpen) {
                Column(
                    modifier = Modifier
                        .width(if (isExpanded) 300.dp else 232.dp)
                        .fillMaxHeight()
                        .background(StudioSlate)
                        .border(1.dp, StudioBorder.copy(alpha = 0.7f))
                ) {
                    // Top: Blender Scene Collection Outliner
                    Column(
                        modifier = Modifier
                            .weight(0.38f)
                            .fillMaxWidth()
                            .background(StudioObsidian.copy(alpha = 0.6f))
                            .border(1.dp, StudioBorder.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(StudioCard)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Scene Outliner",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = StudioCyan
                            )
                            Text(
                                "${level.platforms.size}M · ${level.objects.size}O · ${level.warps.size}W",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextSecondary
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(level.platforms, key = { "out_p_${it.id}" }) { p ->
                                val isSel = p.id == selectedPlatformId && selectedObjectId == null
                                OutlinerItemRow(
                                    badge = "COL",
                                    title = p.name,
                                    meta = "${p.surface.label} · ${p.shape.label}",
                                    accent = StudioEmerald,
                                    selected = isSel,
                                    onClick = { onSelectObject(null); onSelectPlatform(p.id); propTab = 0 }
                                )
                            }
                            items(level.objects, key = { "out_o_${it.id}" }) { o ->
                                val isSel = o.id == selectedObjectId
                                OutlinerItemRow(
                                    badge = "OBJ",
                                    title = o.name,
                                    meta = o.behavior.removePrefix("bhv"),
                                    accent = StudioAmber,
                                    selected = isSel,
                                    onClick = { onSelectPlatform(null); onSelectObject(o.id); propTab = 0 }
                                )
                            }
                        }
                    }

                    // Bottom: Fast64 N-Panel / Properties
                    Column(modifier = Modifier.weight(0.62f).fillMaxWidth()) {
                        // Fast64 Macro Header Card
                        Surface(
                            color = StudioCard,
                            modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder.copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Fast64 N-Panel · ${level.levelId}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = StudioAmber,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        activeStyle.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioCyan
                                    )
                                }
                                Text(
                                    text = selObj?.let { "OBJECT(${it.modelId}, ${it.x.toInt()}, ${it.y.toInt()}, ${it.z.toInt()}, 0, ${it.ry.toInt()}, 0, 0x${it.bhvParams.toString(16)}, ${it.behavior})" }
                                        ?: selPlat?.let { "COL_TRI_INIT(${it.surface.sm64Constant}, 2) // ${it.width.toInt()}x${it.depth.toInt()}" }
                                        ?: "SKYBOX: ${level.skyboxId} · MUSIC: ${level.musicSeq}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = StudioTextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (propTab) {
                                0 -> Mb64EditDrawerTab(
                                    level = level,
                                    selectedPlatformId = selectedPlatformId,
                                    selectedObjectId = selectedObjectId,
                                    onSelectPlatform = onSelectPlatform,
                                    onSelectObject = onSelectObject,
                                    onUpdatePlatform = onUpdatePlatform,
                                    onDeletePlatform = onDeletePlatform,
                                    onUpdateObject = onUpdateObject,
                                    onDeleteObject = onDeleteObject,
                                    onProtectPlatform = { p ->
                                        wrapSelectedPlatform(p)
                                        propTab = 1
                                    }
                                )
                                1 -> Mb64SharpDrawerTab(
                                    level = level,
                                    selectedPlatformId = selectedPlatformId,
                                    onAdd = onAddNoSmoothZone,
                                    onUpdate = onUpdateNoSmoothZone,
                                    onDelete = onDeleteNoSmoothZone,
                                    onOpenUpscale = onOpenUpscale
                                )
                                2 -> Mb64WarpsDrawerTab(level, onAddWarp, onDeleteWarp)
                                else -> Mb64ScriptDrawerTab(project, level, onUpdateLevel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BlenderHeaderChip(
    label: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .height(48.dp)
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.2f) else StudioCard)
            .border(1.dp, if (selected) accent else StudioBorder.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(tag)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (selected) accent else StudioTextPrimary, modifier = Modifier.size(16.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) accent else StudioTextPrimary,
            maxLines = 1
        )
    }
}

@Composable
internal fun BlenderToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else StudioObsidian)
            .border(1.dp, if (selected) accent else StudioBorder.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) accent else StudioTextSecondary, modifier = Modifier.size(18.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal),
            color = if (selected) accent else StudioTextSecondary,
            maxLines = 1
        )
    }
}

@Composable
internal fun AxisNudgeBtn(label: String, accent: Color, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(48.dp)
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1
        )
    }
}

@Composable
internal fun OutlinerItemRow(
    badge: String,
    title: String,
    meta: String,
    accent: Color,
    selected: Boolean,
    indentLevel: Int = 0,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (indentLevel * 10).dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent)
            .border(1.dp, if (selected) accent else Color.Transparent, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Surface(color = accent.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
            Text(
                badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal),
            color = if (selected) StudioTextPrimary else StudioTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            meta,
            style = MaterialTheme.typography.labelSmall,
            color = StudioTextSecondary.copy(alpha = 0.8f),
            maxLines = 1
        )
    }
}
