package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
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
import kotlin.math.abs

private const val MB64_GRID_CELLS = 10
private const val MB64_CELL_SIZE = 300f
private const val MB64_HALF_WORLD = (MB64_GRID_CELLS * MB64_CELL_SIZE) * 0.5f // 1500f

private data class Mb64ObjTile(
    val label: String,
    val modelId: String,
    val behavior: String,
    val tint: Color
)

private val MB64_OBJECT_PALETTE = listOf(
    Mb64ObjTile("Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", Color(0xFFFACC15)),
    Mb64ObjTile("Red", "MODEL_RED_COIN", "bhvRedCoin", StudioRuby),
    Mb64ObjTile("Blue", "MODEL_BLUE_COIN", "bhvBlueCoin", Color(0xFF38BDF8)),
    Mb64ObjTile("Star", "MODEL_STAR", "bhvStar", StudioAmber),
    Mb64ObjTile("Goomba", "MODEL_GOOMBA", "bhvGoomba", Color(0xFFB45309)),
    Mb64ObjTile("Bob-omb", "MODEL_BLACK_BOBOMB", "bhvBobomb", Color(0xFF94A3B8)),
    Mb64ObjTile("Boo", "MODEL_BOO", "bhvBoo", Color(0xFFE2E8F0)),
    Mb64ObjTile("Thwomp", "MODEL_THWOMP", "bhvThwomp", Color(0xFF64748B)),
    Mb64ObjTile("Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", StudioCyan),
    Mb64ObjTile("1-Up", "MODEL_1UP", "bhv1Up", StudioEmerald),
    Mb64ObjTile("Heart", "MODEL_HEART", "bhvRecoveryHeart", Color(0xFFF472B6)),
    Mb64ObjTile("Sign", "MODEL_WOODEN_SIGNPOST", "bhvMessagePanel", Color(0xFFD97706))
)

@Composable
fun LevelEditorScreen(
    project: StudioProject,
    selectedObjectId: String?,
    selectedPlatformId: String?,
    showGrid: Boolean,
    showAxes: Boolean,
    isExpanded: Boolean,
    skillLevel: EditorSkillLevel = EditorSkillLevel.BEGINNER,
    onChangeSkillLevel: (EditorSkillLevel) -> Unit = {},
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
    modifier: Modifier = Modifier
) {
    val level = project.level ?: LevelDocument()

    if (skillLevel == EditorSkillLevel.ADVANCED) {
        AdvancedBlenderLevelWorkspace(
            project = project,
            level = level,
            selectedObjectId = selectedObjectId,
            selectedPlatformId = selectedPlatformId,
            showGrid = showGrid,
            showAxes = showAxes,
            isExpanded = isExpanded,
            onSelectObject = onSelectObject,
            onSelectPlatform = onSelectPlatform,
            onAddObject = onAddObject,
            onUpdateObject = onUpdateObject,
            onDeleteObject = onDeleteObject,
            onAddPlatform = onAddPlatform,
            onUpdatePlatform = onUpdatePlatform,
            onDeletePlatform = onDeletePlatform,
            onAddWarp = onAddWarp,
            onDeleteWarp = onDeleteWarp,
            onAddNoSmoothZone = onAddNoSmoothZone,
            onUpdateNoSmoothZone = onUpdateNoSmoothZone,
            onDeleteNoSmoothZone = onDeleteNoSmoothZone,
            onOpenLevelFolderImport = onOpenLevelFolderImport,
            onOpenUpscale = onOpenUpscale,
            onUpdateLevel = onUpdateLevel,
            onSwitchToBeginner = { onChangeSkillLevel(EditorSkillLevel.BEGINNER) },
            modifier = modifier
        )
        return
    }

    // MB64 tool modes: 0=Block, 1=Obj, 2=Erase, 3=Sharp, 4=Edit
    var toolMode by remember { mutableIntStateOf(0) }
    var activeSurface by remember { mutableStateOf(SurfaceType.GRASS) }
    var activeShape by remember { mutableStateOf(PlatformShape.BOX) }
    var activeObjIdx by remember { mutableIntStateOf(0) }

    // 3D floating placement cursor snapped to MB64 300-unit grid
    var cursorX by remember(level.levelId) { mutableFloatStateOf(0f) }
    var cursorY by remember(level.levelId) { mutableFloatStateOf(0f) }
    var cursorZ by remember(level.levelId) { mutableFloatStateOf(0f) }
    var tapStampsDirectly by remember { mutableStateOf(true) }

    // Collapsible floating right drawer (0=Grid, 1=Edit, 2=Sharp, 3=Warps, 4=C)
    var drawerOpen by remember(isExpanded) { mutableStateOf(isExpanded) }
    var drawerTab by remember { mutableIntStateOf(0) }

    // Camera commands routed cleanly from the floating MB64 top bar
    var resetCamTick by remember { mutableIntStateOf(0) }
    var zoomCounter by remember { mutableIntStateOf(0) }
    var zoomCommand by remember { mutableStateOf<Pair<Int, Float>?>(null) }

    val activeSharpCount = level.noSmoothZones.count { it.enabled }
    val selPlat = level.platforms.firstOrNull { it.id == selectedPlatformId }
    val selObj = level.objects.firstOrNull { it.id == selectedObjectId }

    val cursorColor = when (toolMode) {
        2 -> StudioRuby
        3 -> StudioAmber
        4 -> StudioEmerald
        else -> StudioCyan
    }

    val stampBlockAt: (Float, Float, Float) -> Unit = { x, y, z ->
        val block = TerrainPlatform(
            name = "${activeSurface.label} ${activeShape.label}",
            x = x,
            y = y,
            z = z,
            width = MB64_CELL_SIZE,
            height = 80f,
            depth = MB64_CELL_SIZE,
            surface = activeSurface,
            colorArgb = activeSurface.defaultColor,
            shape = activeShape
        )
        onAddPlatform(block)
        onSelectObject(null)
        onSelectPlatform(block.id)
    }

    val stampObjectAt: (Float, Float, Float) -> Unit = { x, y, z ->
        val tile = MB64_OBJECT_PALETTE[activeObjIdx]
        val newObj = LevelObject(
            name = "${tile.label} ${level.objects.size + 1}",
            modelId = tile.modelId,
            behavior = tile.behavior,
            x = x,
            y = y + 75f,
            z = z
        )
        onAddObject(newObj)
        onSelectPlatform(null)
        onSelectObject(newObj.id)
    }

    val eraseAt: (Float, Float) -> Unit = { x, z ->
        val objHit = level.objects.firstOrNull {
            abs(it.x - x) < MB64_CELL_SIZE * 0.55f && abs(it.z - z) < MB64_CELL_SIZE * 0.55f
        }
        if (objHit != null) {
            onDeleteObject(objHit.id)
        } else {
            val platHit = level.platforms.lastOrNull {
                x in (it.x - it.width * 0.5f)..(it.x + it.width * 0.5f) &&
                    z in (it.z - it.depth * 0.5f)..(it.z + it.depth * 0.5f)
            }
            if (platHit != null) onDeletePlatform(platHit.id)
        }
    }

    val stampSharpAt: (Float, Float, Float) -> Unit = { x, y, z ->
        onAddNoSmoothZone(
            NoSmoothZone(
                name = "Sharp ${level.noSmoothZones.size + 1}",
                minX = x - MB64_CELL_SIZE,
                minY = y - 120f,
                minZ = z - MB64_CELL_SIZE,
                maxX = x + MB64_CELL_SIZE,
                maxY = y + 260f,
                maxZ = z + MB64_CELL_SIZE,
                enabled = true,
                protectTexture = true,
                protectGeometry = true
            )
        )
    }

    val wrapPlatform: (TerrainPlatform) -> Unit = { p ->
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

    val applyPrimaryAction: () -> Unit = {
        when (toolMode) {
            0 -> stampBlockAt(cursorX, cursorY, cursorZ)
            1 -> stampObjectAt(cursorX, cursorY, cursorZ)
            2 -> eraseAt(cursorX, cursorZ)
            3 -> stampSharpAt(cursorX, cursorY, cursorZ)
            4 -> {
                drawerOpen = true
                drawerTab = 1
            }
        }
    }

    // Full-bleed live 3D Canvas with floating Mario Builder 64 HUD chrome
    Box(modifier = modifier.fillMaxSize().background(StudioObsidian)) {
        LevelViewport3D(
            level = level,
            selectedObjectId = selectedObjectId,
            selectedPlatformId = selectedPlatformId,
            showGrid = showGrid,
            showAxes = showAxes,
            onSelectObject = { objId ->
                onSelectObject(objId)
                if (objId != null && toolMode == 4) {
                    drawerOpen = true
                    drawerTab = 1
                }
            },
            cursorCenter = V3(cursorX, cursorY, cursorZ),
            cursorSize = if (toolMode == 3) V3(MB64_CELL_SIZE * 2f, 220f, MB64_CELL_SIZE * 2f) else V3(MB64_CELL_SIZE, 80f, MB64_CELL_SIZE),
            cursorColor = cursorColor,
            showOverlayHud = false,
            resetCamTick = resetCamTick,
            zoomCommand = zoomCommand,
            modifier = Modifier.fillMaxSize()
        )

        // ==================== TOP FLOATING HUD BAR ====================
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = StudioSlate.copy(alpha = 0.88f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.border(1.dp, StudioBorder.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        level.levelId.removePrefix("LEVEL_"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = StudioCyan,
                        maxLines = 1
                    )
                    Text(
                        "${level.platforms.size}B·${level.objects.size}O",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextSecondary,
                        maxLines = 1
                    )
                    if (activeSharpCount > 0) {
                        Surface(color = StudioAmber.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                "${activeSharpCount}S",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = StudioAmber,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (level.upscaleFactor > 1) {
                        Surface(color = StudioEmerald.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                "${level.upscaleFactor}×",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = StudioEmerald,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    // Camera Zoom & Reset right inside the top bar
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

            Surface(
                color = StudioSlate.copy(alpha = 0.88f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.border(1.dp, StudioBorder.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = StudioCyan.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(1.dp, StudioCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .clickable { onChangeSkillLevel(EditorSkillLevel.ADVANCED) }
                            .testTag("level_skill_mode_toggle")
                    ) {
                        Row(
                            modifier = Modifier.height(48.dp).padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                EditorSkillLevel.BEGINNER.badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = StudioCyan,
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        color = StudioCard,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(1.dp, StudioCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenLevelFolderImport)
                            .testTag("level_import_folder_button")
                    ) {
                        Row(
                            modifier = Modifier.height(48.dp).padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Import Level Pack Folder", tint = StudioCyan, modifier = Modifier.size(16.dp))
                            if (isExpanded) Text("Levels", style = MaterialTheme.typography.labelMedium, color = StudioTextPrimary, maxLines = 1)
                        }
                    }
                    val activeUpscaleStyle = UpscaleStyle.fromId(level.upscaleStyleId)
                    Surface(
                        color = StudioAmber,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clickable(onClick = onOpenUpscale)
                            .testTag("level_open_upscale_button")
                    ) {
                        Row(
                            modifier = Modifier.height(48.dp).padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = "Upscale Level", tint = Color(0xFF281400), modifier = Modifier.size(16.dp))
                            if (isExpanded) Text(
                                if (activeUpscaleStyle == UpscaleStyle.STANDARD) "Upscale" else activeUpscaleStyle.badge,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF281400),
                                maxLines = 1
                            )
                        }
                    }
                    IconButton(
                        onClick = { drawerOpen = !drawerOpen },
                        modifier = Modifier.testTag("mb64_toggle_drawer")
                    ) {
                        Icon(
                            if (drawerOpen) Icons.Rounded.ChevronRight else Icons.Rounded.Dashboard,
                            contentDescription = if (drawerOpen) "Hide side panel" else "Show side panel",
                            tint = if (drawerOpen) StudioEmerald else StudioTextPrimary
                        )
                    }
                }
            }
        }

        // ==================== LEFT VERTICAL MB64 TOOL RAIL ====================
        Surface(
            color = StudioSlate.copy(alpha = 0.88f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp)
                .border(1.dp, StudioBorder.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Mb64RailTool(Icons.Rounded.ViewInAr, "Block", toolMode == 0, StudioCyan, "mb64_tool_block") { toolMode = 0 }
                Mb64RailTool(Icons.Rounded.Star, "Obj", toolMode == 1, StudioAmber, "mb64_tool_object") { toolMode = 1 }
                Mb64RailTool(Icons.Rounded.DeleteOutline, "Erase", toolMode == 2, StudioRuby, "mb64_tool_erase") { toolMode = 2 }
                Mb64RailTool(Icons.Rounded.Shield, "Sharp", toolMode == 3, Color(0xFFF59E0B), "mb64_tool_nosmooth") { toolMode = 3 }
                Mb64RailTool(Icons.Rounded.Tune, "Edit", toolMode == 4, StudioEmerald, "mb64_tool_edit") {
                    toolMode = 4
                    drawerOpen = true
                    drawerTab = 1
                }
            }
        }

        // ==================== RIGHT COLLAPSIBLE MINI-DRAWER ====================
        if (drawerOpen) {
            val drawerMod = if (isExpanded) {
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 64.dp, bottom = 74.dp, end = 8.dp)
                    .width(248.dp)
                    .fillMaxHeight()
            } else {
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 66.dp, end = 8.dp, bottom = 76.dp)
                    .fillMaxWidth()
                    .height(250.dp)
            }

            Surface(
                color = StudioSlate.copy(alpha = 0.92f),
                shape = RoundedCornerShape(16.dp),
                modifier = drawerMod.border(1.dp, StudioBorder.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Compact pill tab bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioObsidian.copy(alpha = 0.65f))
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val tabs = listOf("Grid", "Edit", "Sharp", "Warps", "C")
                        tabs.forEachIndexed { idx, label ->
                            val sel = drawerTab == idx
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) StudioCyan.copy(alpha = 0.22f) else Color.Transparent)
                                    .border(
                                        1.dp,
                                        if (sel) StudioCyan else Color.Transparent,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { drawerTab = idx }
                                    .testTag("level_tab_${label.lowercase()}")
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (sel) StudioCyan else StudioTextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (drawerTab) {
                            0 -> Mb64GridDrawerTab(
                                level = level,
                                cursorX = cursorX,
                                cursorY = cursorY,
                                cursorZ = cursorZ,
                                cursorColor = cursorColor,
                                tapStampsDirectly = tapStampsDirectly,
                                onToggleTapMode = { tapStampsDirectly = !tapStampsDirectly },
                                onMoveCursor = { nx, ny, nz ->
                                    cursorX = nx.coerceIn(-MB64_HALF_WORLD + 150f, MB64_HALF_WORLD - 150f)
                                    cursorY = ny.coerceIn(-240f, 840f)
                                    cursorZ = nz.coerceIn(-MB64_HALF_WORLD + 150f, MB64_HALF_WORLD - 150f)
                                },
                                onGridTap = { wx, wz ->
                                    cursorX = wx
                                    cursorZ = wz
                                    if (tapStampsDirectly) {
                                        when (toolMode) {
                                            0 -> stampBlockAt(wx, cursorY, wz)
                                            1 -> stampObjectAt(wx, cursorY, wz)
                                            2 -> eraseAt(wx, wz)
                                            3 -> stampSharpAt(wx, cursorY, wz)
                                            4 -> {
                                                val p = level.platforms.lastOrNull {
                                                    wx in (it.x - it.width * 0.5f)..(it.x + it.width * 0.5f) &&
                                                        wz in (it.z - it.depth * 0.5f)..(it.z + it.depth * 0.5f)
                                                }
                                                onSelectObject(null)
                                                onSelectPlatform(p?.id)
                                                drawerTab = 1
                                            }
                                        }
                                    }
                                }
                            )
                            1 -> Mb64EditDrawerTab(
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
                                    wrapPlatform(p)
                                    drawerTab = 2
                                }
                            )
                            2 -> Mb64SharpDrawerTab(
                                level = level,
                                selectedPlatformId = selectedPlatformId,
                                onAdd = onAddNoSmoothZone,
                                onUpdate = onUpdateNoSmoothZone,
                                onDelete = onDeleteNoSmoothZone,
                                onOpenUpscale = onOpenUpscale
                            )
                            3 -> Mb64WarpsDrawerTab(level, onAddWarp, onDeleteWarp)
                            else -> Mb64ScriptDrawerTab(project, level, onUpdateLevel)
                        }
                    }
                }
            }
        }

        // ==================== BOTTOM FLOATING MB64 HOTBAR DOCK ====================
        Surface(
            color = StudioSlate.copy(alpha = 0.90f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                .border(1.5.dp, cursorColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Palette strip tailored to the active MB64 tool
                LazyRow(
                    modifier = Modifier.weight(1f, fill = false),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (toolMode) {
                        0 -> {
                            items(SurfaceType.entries) { surf ->
                                val sel = activeSurface == surf
                                Mb64SwatchTile(
                                    label = surf.label,
                                    swatch = Color(surf.defaultColor),
                                    selected = sel,
                                    onClick = { activeSurface = surf }
                                )
                            }
                            item {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(34.dp)
                                        .background(StudioBorder)
                                        .padding(horizontal = 2.dp)
                                )
                            }
                            items(PlatformShape.entries) { sh ->
                                val sel = activeShape == sh
                                Mb64ShapeChip(
                                    label = sh.label,
                                    selected = sel,
                                    onClick = { activeShape = sh }
                                )
                            }
                        }
                        1 -> {
                            itemsIndexed(MB64_OBJECT_PALETTE) { idx, tile ->
                                Mb64SwatchTile(
                                    label = tile.label,
                                    swatch = tile.tint,
                                    selected = activeObjIdx == idx,
                                    isCircle = true,
                                    onClick = { activeObjIdx = idx }
                                )
                            }
                        }
                        2 -> {
                            item {
                                Text(
                                    "Cursor (${cursorX.toInt()}, ${cursorY.toInt()}, ${cursorZ.toInt()}) — removes top object or block",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioRuby,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                            }
                        }
                        3 -> {
                            if (selPlat != null) {
                                item {
                                    Mb64ShapeChip(
                                        label = "Wrap Sel.",
                                        selected = true,
                                        accent = StudioAmber,
                                        onClick = { wrapPlatform(selPlat) }
                                    )
                                }
                            }
                            items(level.noSmoothZones, key = { it.id }) { z ->
                                Mb64ShapeChip(
                                    label = if (z.enabled) z.name else "${z.name} (off)",
                                    selected = z.enabled,
                                    accent = StudioAmber,
                                    onClick = { onUpdateNoSmoothZone(z.copy(enabled = !z.enabled)) }
                                )
                            }
                        }
                        else -> {
                            item {
                                Text(
                                    selObj?.let { "Selected: ${it.name}" }
                                        ?: selPlat?.let { "Selected: ${it.name} (${it.shape.label})" }
                                        ?: "Tap a block or object in Grid/Edit to tweak",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioEmerald,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                            }
                            if (selPlat != null) {
                                item {
                                    Mb64ShapeChip("Protect", true, StudioAmber) { wrapPlatform(selPlat) }
                                }
                                item {
                                    Mb64ShapeChip("Delete", false, StudioRuby) { onDeletePlatform(selPlat.id) }
                                }
                            } else if (selObj != null) {
                                item {
                                    Mb64ShapeChip("Delete", false, StudioRuby) { onDeleteObject(selObj.id) }
                                }
                            }
                        }
                    }
                }

                // Primary chunky MB64 Stamp / Action button
                val (ctaLabel, ctaBg, ctaFg) = when (toolMode) {
                    0 -> Triple("PLACE", StudioAmber, Color(0xFF281400))
                    1 -> Triple("DROP", StudioAmber, Color(0xFF281400))
                    2 -> Triple("ERASE", StudioRuby, Color.White)
                    3 -> Triple("STAMP 2×2", StudioAmber, Color(0xFF281400))
                    else -> Triple("EDIT", StudioEmerald, Color(0xFF022419))
                }
                Button(
                    onClick = applyPrimaryAction,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ctaBg, contentColor = ctaFg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("mb64_primary_action_button")
                ) {
                    Text(ctaLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Mb64RailTool(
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
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else StudioObsidian.copy(alpha = 0.55f))
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else StudioBorder.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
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
private fun Mb64SwatchTile(
    label: String,
    swatch: Color,
    selected: Boolean,
    isCircle: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .height(48.dp)
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) swatch.copy(alpha = 0.22f) else StudioObsidian.copy(alpha = 0.72f))
            .border(if (selected) 2.dp else 1.dp, if (selected) swatch else StudioBorder.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(if (isCircle) CircleShape else RoundedCornerShape(4.dp))
                .background(swatch)
                .border(1.dp, Color.White.copy(alpha = 0.5f), if (isCircle) CircleShape else RoundedCornerShape(4.dp))
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) StudioTextPrimary else StudioTextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun Mb64ShapeChip(
    label: String,
    selected: Boolean,
    accent: Color = StudioCyan,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(48.dp)
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else StudioObsidian.copy(alpha = 0.72f))
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else StudioBorder.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) accent else StudioTextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun Mb64GridDrawerTab(
    level: LevelDocument,
    cursorX: Float,
    cursorY: Float,
    cursorZ: Float,
    cursorColor: Color,
    tapStampsDirectly: Boolean,
    onToggleTapMode: () -> Unit,
    onMoveCursor: (Float, Float, Float) -> Unit,
    onGridTap: (Float, Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Y-Layer Elevator Stepper
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onMoveCursor(cursorX, cursorY - 120f, cursorZ) },
                modifier = Modifier.testTag("mb64_layer_down")
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Lower layer", tint = StudioCyan)
            }
            Surface(
                color = StudioCard,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.border(1.dp, StudioEmerald.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(14.dp))
                    Text("Y=${cursorY.toInt()}", style = MaterialTheme.typography.labelMedium, color = StudioEmerald)
                }
            }
            IconButton(
                onClick = { onMoveCursor(cursorX, cursorY + 120f, cursorZ) },
                modifier = Modifier.testTag("mb64_layer_up")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Raise layer", tint = StudioCyan)
            }
        }

        // Interactive 2D Top-Down Snap Minimap
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(StudioObsidian)
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .pointerInput(onGridTap) {
                    detectTapGestures { offset ->
                        val cellPx = size.width.toFloat() / MB64_GRID_CELLS
                        val gx = (offset.x / cellPx).toInt().coerceIn(0, MB64_GRID_CELLS - 1)
                        val gz = (offset.y / cellPx).toInt().coerceIn(0, MB64_GRID_CELLS - 1)
                        val wx = -MB64_HALF_WORLD + (gx + 0.5f) * MB64_CELL_SIZE
                        val wz = -MB64_HALF_WORLD + (gz + 0.5f) * MB64_CELL_SIZE
                        onGridTap(wx, wz)
                    }
                }
                .testTag("mb64_grid_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellPx = size.width / MB64_GRID_CELLS
                fun gx(wx: Float) = ((wx + MB64_HALF_WORLD) / (MB64_HALF_WORLD * 2f)) * size.width
                fun gz(wz: Float) = ((wz + MB64_HALF_WORLD) / (MB64_HALF_WORLD * 2f)) * size.height

                for (i in 0..MB64_GRID_CELLS) {
                    val p = i * cellPx
                    drawLine(StudioBorder.copy(alpha = 0.25f), Offset(p, 0f), Offset(p, size.height), 1f)
                    drawLine(StudioBorder.copy(alpha = 0.25f), Offset(0f, p), Offset(size.width, p), 1f)
                }

                level.platforms.sortedBy { it.y }.forEach { p ->
                    val l = gx(p.x - p.width * 0.5f)
                    val t = gz(p.z - p.depth * 0.5f)
                    val r = gx(p.x + p.width * 0.5f)
                    val b = gz(p.z + p.depth * 0.5f)
                    val w = (r - l).coerceAtLeast(4f)
                    val h = (b - t).coerceAtLeast(4f)
                    val onLayer = abs(p.y - cursorY) < 80f
                    val fill = Color(p.colorArgb).copy(alpha = if (onLayer) 0.9f else 0.45f)
                    val stroke = if (p.smoothed) StudioEmerald else if (onLayer) Color.White.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.3f)

                    when (p.shape) {
                        PlatformShape.CYLINDER -> {
                            drawOval(fill, Offset(l, t), Size(w, h))
                            drawOval(stroke, Offset(l, t), Size(w, h), style = Stroke(1.3f))
                        }
                        PlatformShape.PYRAMID -> {
                            val dPath = Path().apply {
                                moveTo((l + r) * 0.5f, t)
                                lineTo(r, (t + b) * 0.5f)
                                lineTo((l + r) * 0.5f, b)
                                lineTo(l, (t + b) * 0.5f)
                                close()
                            }
                            drawPath(dPath, fill)
                            drawPath(dPath, stroke, style = Stroke(1.3f))
                        }
                        else -> {
                            drawRect(fill, Offset(l, t), Size(w, h))
                            drawRect(stroke, Offset(l, t), Size(w, h), style = Stroke(if (onLayer) 1.5f else 0.9f))
                        }
                    }
                }

                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
                level.noSmoothZones.filter { it.enabled }.forEach { z ->
                    val l = gx(minOf(z.minX, z.maxX)); val t = gz(minOf(z.minZ, z.maxZ))
                    val r = gx(maxOf(z.minX, z.maxX)); val b = gz(maxOf(z.minZ, z.maxZ))
                    drawRect(StudioAmber.copy(alpha = 0.14f), Offset(l, t), Size((r - l).coerceAtLeast(5f), (b - t).coerceAtLeast(5f)))
                    drawRect(StudioAmber, Offset(l, t), Size((r - l).coerceAtLeast(5f), (b - t).coerceAtLeast(5f)), style = Stroke(1.6f, pathEffect = dash))
                }

                // Mario Spawn dot
                val sx = gx(level.marioSpawn.x); val sz = gz(level.marioSpawn.z)
                drawCircle(StudioEmerald, 5f, Offset(sx, sz))
                drawCircle(Color.White, 2f, Offset(sx, sz))

                // Objects
                level.objects.forEach { o ->
                    val col = when {
                        o.modelId.contains("STAR") -> StudioAmber
                        o.modelId.contains("COIN") -> Color(0xFFFACC15)
                        o.modelId.contains("GOOMBA") || o.modelId.contains("BOBOMB") || o.modelId.contains("THWOMP") -> StudioRuby
                        else -> StudioCyan
                    }
                    drawCircle(col, 3.6f, Offset(gx(o.x), gz(o.z)))
                }

                // Glowing 3D Cursor indicator
                val cl = gx(cursorX - MB64_CELL_SIZE * 0.5f)
                val ct = gz(cursorZ - MB64_CELL_SIZE * 0.5f)
                drawRect(cursorColor.copy(alpha = 0.28f), Offset(cl, ct), Size(cellPx, cellPx))
                drawRect(cursorColor, Offset(cl, ct), Size(cellPx, cellPx), style = Stroke(2.2f))
            }
        }

        // D-Pad Nudge + Tap behavior toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onMoveCursor(cursorX - MB64_CELL_SIZE, cursorY, cursorZ) }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Nudge west", tint = StudioCyan, modifier = Modifier.size(18.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = { onMoveCursor(cursorX, cursorY, cursorZ - MB64_CELL_SIZE) }) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Nudge north", tint = StudioCyan, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onMoveCursor(cursorX, cursorY, cursorZ + MB64_CELL_SIZE) }) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Nudge south", tint = StudioCyan, modifier = Modifier.size(18.dp))
                }
            }
            IconButton(onClick = { onMoveCursor(cursorX + MB64_CELL_SIZE, cursorY, cursorZ) }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Nudge east", tint = StudioCyan, modifier = Modifier.size(18.dp))
            }
        }

        Surface(
            color = if (tapStampsDirectly) StudioAmber.copy(alpha = 0.16f) else StudioCard,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, if (tapStampsDirectly) StudioAmber else StudioBorder, RoundedCornerShape(8.dp))
                .clickable(onClick = onToggleTapMode)
        ) {
            Text(
                if (tapStampsDirectly) "Grid Tap: Stamp Immediately" else "Grid Tap: Move Cursor Only",
                style = MaterialTheme.typography.labelSmall,
                color = if (tapStampsDirectly) StudioAmber else StudioTextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
            )
        }
        Text(
            "Cursor: (${cursorX.toInt()}, ${cursorY.toInt()}, ${cursorZ.toInt()})",
            style = MaterialTheme.typography.labelSmall,
            color = StudioTextSecondary
        )
    }
}
