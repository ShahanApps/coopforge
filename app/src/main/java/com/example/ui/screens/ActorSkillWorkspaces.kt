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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SportsMartialArts
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActorDocument
import com.example.data.AnimationClip
import com.example.data.CharSelectConfig
import com.example.data.DrawLayer
import com.example.data.EditorSkillLevel
import com.example.data.GeoNode
import com.example.data.GeoNodeType
import com.example.data.Keyframe
import com.example.data.MeshShape
import com.example.data.MotionPreset
import com.example.data.MovesetAction
import com.example.data.ProjectType
import com.example.data.StudioProject
import com.example.data.TextureAsset
import com.example.data.VoicePreset
import com.example.data.VoiceSlot
import com.example.render.ActorViewport3D
import com.example.render.AnimationEvaluator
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

private val ACTOR_MB64_COLORS = listOf(
    0xFF38BDF8L, 0xFFF59E0BL, 0xFFF43F5EL, 0xFF34D399L,
    0xFF1D4ED8L, 0xFFFDBA74L, 0xFFA78BFAL, 0xFFF8FAFCL
)

private enum class BlenderActorTransform(val shortLabel: String, val title: String) {
    SELECT("Sel", "Select"),
    GRAB("G", "Offset"),
    ROTATE("R", "Pose"),
    SCALE("S", "Size")
}

@Composable
internal fun BeginnerMb64ActorWorkspace(
    project: StudioProject,
    actor: ActorDocument,
    activeClip: AnimationClip?,
    selectedNodeId: String?,
    currentFrame: Float,
    isPlaying: Boolean,
    playbackSpeed: Float,
    showOnionSkin: Boolean,
    hasCopiedPose: Boolean,
    showGrid: Boolean,
    showAxes: Boolean,
    isExpanded: Boolean,
    onSelectNode: (String?) -> Unit,
    onAddNode: (GeoNode) -> Unit,
    onUpdateNode: (GeoNode) -> Unit,
    onDeleteNode: (String) -> Unit,
    onSelectClip: (String) -> Unit,
    onAddPresetClip: (MotionPreset) -> Unit,
    onScrub: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onToggleOnion: () -> Unit,
    onSetKeyframe: (String, Keyframe) -> Unit,
    onDeleteKeyframe: (String, Int) -> Unit,
    onCopyPose: (Keyframe) -> Unit,
    onPastePose: (String, Int) -> Unit,
    onMirrorPose: (String, Keyframe) -> Unit,
    onUpdateClip: ((AnimationClip) -> AnimationClip) -> Unit,
    onApplyVoicePreset: (VoicePreset) -> Unit,
    onUpdateVoiceSlot: (VoiceSlot) -> Unit,
    onPreviewVoice: (VoiceSlot) -> Unit,
    onImportVoiceAudio: (String) -> Unit,
    onUpdateCharSelect: (CharSelectConfig) -> Unit,
    onExportCsMod: () -> Unit,
    geminiEnabled: Boolean,
    onAddTexture: (TextureAsset) -> Unit,
    onUpdateTexture: (TextureAsset) -> Unit,
    onDeleteTexture: (String) -> Unit,
    onRunTextureScript: (String, String) -> Unit,
    onAskGeminiTexture: () -> Unit,
    onAddMoveset: (MovesetAction) -> Unit,
    onUpdateMoveset: (MovesetAction) -> Unit,
    onDeleteMoveset: (String) -> Unit,
    onAskGeminiMoveset: () -> Unit,
    onSwitchToAdvanced: () -> Unit,
    modifier: Modifier = Modifier
) {
    val initialTool = when (project.type) {
        ProjectType.ANIMATION -> 2
        ProjectType.VOICE_PACK -> 3
        ProjectType.CHAR_SELECT -> 5
        else -> 0
    }
    // 0=Part, 1=Paint, 2=Pose, 3=Voice, 4=Moves, 5=[CS], 6=Test
    var toolMode by remember(project.id) { mutableIntStateOf(initialTool) }
    var activeShape by remember { mutableStateOf(MeshShape.CUBE) }
    var activeColor by remember { mutableStateOf(ACTOR_MB64_COLORS.first()) }
    var drawerOpen by remember(isExpanded) { mutableStateOf(isExpanded) }

    val selectedNode = actor.geoNodes.firstOrNull { it.id == selectedNodeId } ?: actor.geoNodes.firstOrNull()

    if (toolMode == 6) {
        Column(modifier = modifier.fillMaxSize().background(StudioObsidian)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSlate)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("MB64 Live Mod Preview", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                Button(
                    onClick = { toolMode = 0 },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Back to Model")
                }
            }
            ModPreviewPanel(
                project = project,
                showGrid = showGrid,
                showAxes = showAxes,
                onPreviewVoice = onPreviewVoice,
                onExportMod = onExportCsMod,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
        return
    }

    Box(modifier = modifier.fillMaxSize().background(StudioObsidian)) {
        ActorViewport3D(
            actor = actor,
            activeClip = activeClip,
            currentFrame = currentFrame,
            selectedNodeId = selectedNodeId,
            showOnionSkin = showOnionSkin,
            showGrid = showGrid,
            showAxes = showAxes,
            onSelectNode = { id ->
                onSelectNode(id)
                if (id != null && toolMode == 1) {
                    actor.geoNodes.firstOrNull { it.id == id }?.let { node ->
                        onUpdateNode(node.copy(colorArgb = activeColor))
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // ==================== TOP FLOATING MB64 ACTOR BAR ====================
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
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "${actor.geoNodes.size} Parts",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = StudioCyan
                    )
                    Text(
                        selectedNode?.name ?: "No bone selected",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = StudioCyan.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .border(1.dp, StudioCyan.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .clickable(onClick = onSwitchToAdvanced)
                            .testTag("actor_skill_mode_toggle")
                    ) {
                        Text(
                            EditorSkillLevel.BEGINNER.badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = StudioCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Surface(
                color = StudioSlate.copy(alpha = 0.88f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.border(1.dp, StudioBorder.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
            ) {
                IconButton(
                    onClick = { drawerOpen = !drawerOpen },
                    modifier = Modifier.testTag("mb64_actor_toggle_drawer")
                ) {
                    Icon(
                        if (drawerOpen) Icons.Rounded.ChevronRight else Icons.Rounded.Dashboard,
                        contentDescription = if (drawerOpen) "Hide drawer" else "Show drawer",
                        tint = if (drawerOpen) StudioEmerald else StudioTextPrimary
                    )
                }
            }
        }

        // ==================== LEFT MB64 TOOL RAIL ====================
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
                ActorMb64RailTool(Icons.Rounded.ViewInAr, "Part", toolMode == 0, StudioCyan, "mb64_actor_part") { toolMode = 0 }
                ActorMb64RailTool(Icons.Rounded.Palette, "Paint", toolMode == 1, StudioAmber, "mb64_actor_paint") { toolMode = 1 }
                ActorMb64RailTool(Icons.Rounded.Animation, "Pose", toolMode == 2, StudioEmerald, "mb64_actor_pose") { toolMode = 2; drawerOpen = true }
                ActorMb64RailTool(Icons.Rounded.RecordVoiceOver, "Voice", toolMode == 3, StudioCyan, "mb64_actor_voice") { toolMode = 3; drawerOpen = true }
                ActorMb64RailTool(Icons.Rounded.SportsMartialArts, "Moves", toolMode == 4, StudioAmber, "mb64_actor_moves") { toolMode = 4; drawerOpen = true }
                ActorMb64RailTool(Icons.Rounded.Person, "[CS]", toolMode == 5, StudioEmerald, "mb64_actor_cs") { toolMode = 5; drawerOpen = true }
                ActorMb64RailTool(Icons.Rounded.PlayArrow, "Test", toolMode == 6, StudioRuby, "mb64_actor_test") { toolMode = 6 }
            }
        }

        // ==================== COLLAPSIBLE MB64 DRAWER ====================
        if (drawerOpen) {
            val drawerMod = if (isExpanded) {
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 60.dp, bottom = 74.dp, end = 8.dp)
                    .width(276.dp)
                    .fillMaxHeight()
            } else {
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 66.dp, end = 8.dp, bottom = 76.dp)
                    .fillMaxWidth()
                    .height(255.dp)
            }
            Surface(
                color = StudioSlate.copy(alpha = 0.93f),
                shape = RoundedCornerShape(16.dp),
                modifier = drawerMod.border(1.dp, StudioBorder.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            ) {
                when (toolMode) {
                    1 -> TextureMakerPanel(
                        project = project,
                        geminiEnabled = geminiEnabled,
                        onAddTexture = onAddTexture,
                        onUpdateTexture = onUpdateTexture,
                        onDeleteTexture = onDeleteTexture,
                        onRunScript = onRunTextureScript,
                        onAskGeminiTexture = onAskGeminiTexture
                    )
                    2 -> AnimationEditorPanel(
                        actor = actor,
                        activeClip = activeClip,
                        selectedNodeId = selectedNodeId,
                        currentFrame = currentFrame,
                        isPlaying = isPlaying,
                        playbackSpeed = playbackSpeed,
                        showOnionSkin = showOnionSkin,
                        hasCopiedPose = hasCopiedPose,
                        onSelectClip = onSelectClip,
                        onAddPresetClip = onAddPresetClip,
                        onSelectNode = onSelectNode,
                        onScrub = onScrub,
                        onTogglePlay = onTogglePlay,
                        onSpeedChange = onSpeedChange,
                        onToggleOnion = onToggleOnion,
                        onSetKeyframe = onSetKeyframe,
                        onDeleteKeyframe = onDeleteKeyframe,
                        onCopyPose = onCopyPose,
                        onPastePose = onPastePose,
                        onMirrorPose = onMirrorPose,
                        onUpdateClip = onUpdateClip
                    )
                    3 -> VoiceDesignerPanel(
                        project = project,
                        onApplyPreset = onApplyVoicePreset,
                        onUpdateSlot = onUpdateVoiceSlot,
                        onPreviewSlot = onPreviewVoice,
                        onImportAudioForSlot = onImportVoiceAudio
                    )
                    4 -> MovesetMakerPanel(
                        project = project,
                        geminiEnabled = geminiEnabled,
                        onAddMoveset = onAddMoveset,
                        onUpdateMoveset = onUpdateMoveset,
                        onDeleteMoveset = onDeleteMoveset,
                        onAskGeminiMoveset = onAskGeminiMoveset
                    )
                    5 -> CharSelectPanel(
                        project = project,
                        onUpdateConfig = onUpdateCharSelect,
                        onExportCsMod = onExportCsMod
                    )
                    else -> SimpleGeoPartsInspector(
                        actor = actor,
                        selectedNodeId = selectedNodeId,
                        onSelectNode = onSelectNode,
                        onUpdateNode = onUpdateNode,
                        onDeleteNode = onDeleteNode
                    )
                }
            }
        }

        // ==================== BOTTOM MB64 HOTBAR DOCK ====================
        Surface(
            color = StudioSlate.copy(alpha = 0.90f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                .border(1.5.dp, StudioCyan.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f, fill = false),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (toolMode) {
                        0 -> {
                            items(MeshShape.entries.filter { it != MeshShape.NONE }) { shape ->
                                val sel = activeShape == shape
                                ActorMb64Chip(shape.label, sel, StudioCyan) {
                                    activeShape = shape
                                    selectedNode?.let { onUpdateNode(it.copy(meshShape = shape)) }
                                }
                            }
                        }
                        1 -> {
                            items(ACTOR_MB64_COLORS) { col ->
                                val sel = activeColor == col
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) Color(col).copy(alpha = 0.25f) else StudioObsidian)
                                        .border(if (sel) 2.dp else 1.dp, if (sel) Color(col) else StudioBorder, RoundedCornerShape(10.dp))
                                        .clickable {
                                            activeColor = col
                                            selectedNode?.let { onUpdateNode(it.copy(colorArgb = col)) }
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color(col))
                                    )
                                }
                            }
                        }
                        2 -> {
                            items(MotionPreset.entries) { preset ->
                                ActorMb64Chip(preset.label, false, StudioEmerald) { onAddPresetClip(preset) }
                            }
                        }
                        else -> {
                            item {
                                Text(
                                    when (toolMode) {
                                        3 -> "Voice slots (${actor.voicePack.slots.count { it.enabled }} active)"
                                        4 -> "Custom moves (${actor.movesets.size})"
                                        else -> "[CS] ${actor.charSelect.baseChar.label} mod card"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioAmber,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        when (toolMode) {
                            0 -> onAddNode(
                                GeoNode(
                                    parentId = selectedNodeId ?: actor.geoNodes.firstOrNull()?.id,
                                    name = "part_${actor.geoNodes.size}",
                                    offsetY = 22f,
                                    meshShape = activeShape,
                                    sizeX = 20f,
                                    sizeY = 20f,
                                    sizeZ = 20f,
                                    colorArgb = activeColor
                                )
                            )
                            1 -> drawerOpen = !drawerOpen
                            2 -> onTogglePlay()
                            5 -> onExportCsMod()
                            else -> drawerOpen = !drawerOpen
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("mb64_actor_primary_button")
                ) {
                    Text(
                        when (toolMode) {
                            0 -> "+ PART"
                            1 -> "TEXTURES"
                            2 -> if (isPlaying) "PAUSE" else "PLAY"
                            5 -> "EXPORT [CS]"
                            else -> if (drawerOpen) "HIDE" else "EDIT"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun AdvancedBlenderActorWorkspace(
    project: StudioProject,
    actor: ActorDocument,
    activeClip: AnimationClip?,
    selectedNodeId: String?,
    currentFrame: Float,
    isPlaying: Boolean,
    playbackSpeed: Float,
    showOnionSkin: Boolean,
    hasCopiedPose: Boolean,
    showGrid: Boolean,
    showAxes: Boolean,
    isExpanded: Boolean,
    onSelectNode: (String?) -> Unit,
    onAddNode: (GeoNode) -> Unit,
    onUpdateNode: (GeoNode) -> Unit,
    onDeleteNode: (String) -> Unit,
    onSelectClip: (String) -> Unit,
    onAddPresetClip: (MotionPreset) -> Unit,
    onScrub: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onToggleOnion: () -> Unit,
    onSetKeyframe: (String, Keyframe) -> Unit,
    onDeleteKeyframe: (String, Int) -> Unit,
    onCopyPose: (Keyframe) -> Unit,
    onPastePose: (String, Int) -> Unit,
    onMirrorPose: (String, Keyframe) -> Unit,
    onUpdateClip: ((AnimationClip) -> AnimationClip) -> Unit,
    onApplyVoicePreset: (VoicePreset) -> Unit,
    onUpdateVoiceSlot: (VoiceSlot) -> Unit,
    onPreviewVoice: (VoiceSlot) -> Unit,
    onImportVoiceAudio: (String) -> Unit,
    onUpdateCharSelect: (CharSelectConfig) -> Unit,
    onExportCsMod: () -> Unit,
    geminiEnabled: Boolean,
    onAddTexture: (TextureAsset) -> Unit,
    onUpdateTexture: (TextureAsset) -> Unit,
    onDeleteTexture: (String) -> Unit,
    onRunTextureScript: (String, String) -> Unit,
    onAskGeminiTexture: () -> Unit,
    onAddMoveset: (MovesetAction) -> Unit,
    onUpdateMoveset: (MovesetAction) -> Unit,
    onDeleteMoveset: (String) -> Unit,
    onAskGeminiMoveset: () -> Unit,
    onSwitchToBeginner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val initialMode = when (project.type) {
        ProjectType.ANIMATION -> 1
        ProjectType.VOICE_PACK -> 3
        ProjectType.CHAR_SELECT -> 5
        else -> 0
    }
    // 0=Object, 1=Pose, 2=Textures, 3=Voices, 4=Moveset, 5=[CS], 6=Preview
    var modeTab by remember(project.id) { mutableIntStateOf(initialMode) }
    var transformMode by remember { mutableStateOf(BlenderActorTransform.GRAB) }
    var nPanelOpen by remember(isExpanded) { mutableStateOf(true) }

    val selectedNode = actor.geoNodes.firstOrNull { it.id == selectedNodeId } ?: actor.geoNodes.firstOrNull()
    val frameInt = currentFrame.toInt()
    val sampledPose = if (activeClip != null && selectedNode != null) {
        AnimationEvaluator.sampleTrack(
            activeClip.tracks[selectedNode.id].orEmpty().sortedBy { it.frame },
            currentFrame,
            activeClip.interpolation
        )
    } else null

    val nudgeNodeAxis: (Float, Float, Float) -> Unit = { dx, dy, dz ->
        selectedNode?.let { node ->
            when (transformMode) {
                BlenderActorTransform.SELECT, BlenderActorTransform.GRAB -> onUpdateNode(
                    node.copy(
                        offsetX = (node.offsetX + dx * 4f).coerceIn(-80f, 80f),
                        offsetY = (node.offsetY + dy * 4f).coerceIn(-80f, 100f),
                        offsetZ = (node.offsetZ + dz * 4f).coerceIn(-80f, 80f)
                    )
                )
                BlenderActorTransform.ROTATE -> {
                    val base = Keyframe(
                        frame = frameInt,
                        rx = sampledPose?.rx ?: 0f,
                        ry = sampledPose?.ry ?: 0f,
                        rz = sampledPose?.rz ?: 0f,
                        tx = sampledPose?.tx ?: 0f,
                        ty = sampledPose?.ty ?: 0f,
                        tz = sampledPose?.tz ?: 0f
                    )
                    onSetKeyframe(
                        node.id,
                        base.copy(
                            rx = (base.rx + dx * 10f).coerceIn(-180f, 180f),
                            ry = (base.ry + dy * 10f).coerceIn(-180f, 180f),
                            rz = (base.rz + dz * 10f).coerceIn(-180f, 180f)
                        )
                    )
                }
                BlenderActorTransform.SCALE -> onUpdateNode(
                    node.copy(
                        sizeX = (node.sizeX + dx * 3f).coerceIn(4f, 96f),
                        sizeY = (node.sizeY + dy * 3f).coerceIn(4f, 96f),
                        sizeZ = (node.sizeZ + dz * 3f).coerceIn(4f, 96f)
                    )
                )
            }
        }
    }

    // Build flattened indented armature hierarchy for Outliner
    val orderedHierarchy = remember(actor.geoNodes) {
        val byParent = actor.geoNodes.groupBy { it.parentId }
        val result = mutableListOf<Pair<GeoNode, Int>>()
        fun walk(parentId: String?, depth: Int) {
            byParent[parentId].orEmpty().forEach { node ->
                result += node to depth
                if (depth < 6) walk(node.id, depth + 1)
            }
        }
        walk(null, 0)
        // Add any orphans if present
        val seen = result.map { it.first.id }.toSet()
        actor.geoNodes.filter { it.id !in seen }.forEach { result += it to 0 }
        result
    }

    Column(modifier = modifier.fillMaxSize().background(StudioObsidian)) {
        // ==================== BLENDER MODE HEADER BAR ====================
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
            Surface(
                color = StudioAmber.copy(alpha = 0.18f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .border(1.dp, StudioAmber.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onSwitchToBeginner)
                    .testTag("actor_skill_mode_toggle")
            ) {
                Row(
                    modifier = Modifier.height(48.dp).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        EditorSkillLevel.ADVANCED.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = StudioAmber
                    )
                    Text("Switch", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                }
            }

            val tabs = listOf("Object", "Pose", "Textures", "Voices", "Moveset", "[CS]", "Preview")
            tabs.forEachIndexed { idx, lbl ->
                BlenderHeaderChip(
                    label = lbl,
                    selected = modeTab == idx,
                    accent = if (idx == 6) StudioRuby else StudioCyan,
                    tag = "actor_tab_$idx"
                ) { modeTab = idx }
            }

            BlenderActorTransform.entries.forEach { t ->
                BlenderHeaderChip(
                    label = "${t.shortLabel} ${t.title}",
                    selected = transformMode == t,
                    accent = StudioAmber,
                    tag = "blender_actor_gizmo_${t.name.lowercase()}"
                ) { transformMode = t }
            }

            IconButton(onClick = { nPanelOpen = !nPanelOpen }) {
                Icon(
                    Icons.Rounded.Dashboard,
                    contentDescription = if (nPanelOpen) "Hide N-Panel" else "Show N-Panel",
                    tint = if (nPanelOpen) StudioEmerald else StudioTextSecondary
                )
            }
        }

        if (modeTab == 6) {
            ModPreviewPanel(
                project = project,
                showGrid = showGrid,
                showAxes = showAxes,
                onPreviewVoice = onPreviewVoice,
                onExportMod = onExportCsMod,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            return
        }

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
                BlenderToolButton(Icons.Rounded.NearMe, "Sel", transformMode == BlenderActorTransform.SELECT, StudioCyan, "actor_tpanel_sel") {
                    transformMode = BlenderActorTransform.SELECT
                }
                BlenderToolButton(Icons.Rounded.OpenWith, "Grab", transformMode == BlenderActorTransform.GRAB, StudioAmber, "actor_tpanel_grab") {
                    transformMode = BlenderActorTransform.GRAB
                }
                BlenderToolButton(Icons.Rounded.RotateRight, "Pose", transformMode == BlenderActorTransform.ROTATE, StudioEmerald, "actor_tpanel_rot") {
                    transformMode = BlenderActorTransform.ROTATE
                }
                BlenderToolButton(Icons.Rounded.ZoomOutMap, "Size", transformMode == BlenderActorTransform.SCALE, StudioCyan, "actor_tpanel_scale") {
                    transformMode = BlenderActorTransform.SCALE
                }
                BlenderToolButton(Icons.Rounded.BookmarkAdd, "Key(I)", false, StudioAmber, "actor_tpanel_key") {
                    selectedNode?.let { node ->
                        onSetKeyframe(
                            node.id,
                            Keyframe(
                                frame = frameInt,
                                rx = sampledPose?.rx ?: 0f,
                                ry = sampledPose?.ry ?: 0f,
                                rz = sampledPose?.rz ?: 0f
                            )
                        )
                    }
                }
                BlenderToolButton(Icons.Rounded.AddBox, "+Bone", false, StudioEmerald, "add_geo_node_button") {
                    onAddNode(
                        GeoNode(
                            parentId = selectedNodeId ?: actor.geoNodes.firstOrNull()?.id,
                            name = "bone_${actor.geoNodes.size}",
                            offsetY = 24f,
                            meshShape = MeshShape.CUBE,
                            sizeX = 20f,
                            sizeY = 20f,
                            sizeZ = 20f,
                            colorArgb = 0xFF38BDF8L
                        )
                    )
                }
            }

            // Center 3D Viewport + Timeline/Dope Sheet
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    ActorViewport3D(
                        actor = actor,
                        activeClip = activeClip,
                        currentFrame = currentFrame,
                        selectedNodeId = selectedNodeId,
                        showOnionSkin = showOnionSkin,
                        showGrid = showGrid,
                        showAxes = showAxes,
                        onSelectNode = onSelectNode,
                        modifier = Modifier.fillMaxSize().padding(6.dp)
                    )

                    // Floating Axis Nudge Bar
                    Surface(
                        color = StudioSlate.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .border(1.dp, StudioBorder.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "${transformMode.shortLabel}:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = StudioAmber
                            )
                            AxisNudgeBtn("-X", StudioRuby) { nudgeNodeAxis(-1f, 0f, 0f) }
                            AxisNudgeBtn("+X", StudioRuby) { nudgeNodeAxis(1f, 0f, 0f) }
                            AxisNudgeBtn("-Y", StudioEmerald) { nudgeNodeAxis(0f, -1f, 0f) }
                            AxisNudgeBtn("+Y", StudioEmerald) { nudgeNodeAxis(0f, 1f, 0f) }
                            AxisNudgeBtn("-Z", StudioCyan) { nudgeNodeAxis(0f, 0f, -1f) }
                            AxisNudgeBtn("+Z", StudioCyan) { nudgeNodeAxis(0f, 0f, 1f) }
                        }
                    }
                }

                // Blender Dope Sheet / Timeline Strip
                if (activeClip != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioSlate)
                            .border(1.dp, StudioBorder.copy(alpha = 0.65f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(onClick = { onScrub((currentFrame - 1f).coerceAtLeast(0f)) }) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous frame", tint = StudioCyan)
                        }
                        IconButton(onClick = onTogglePlay) {
                            Icon(
                                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = StudioAmber
                            )
                        }
                        IconButton(onClick = { onScrub((currentFrame + 1f).coerceAtMost(activeClip.loopEnd.toFloat())) }) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next frame", tint = StudioCyan)
                        }
                        Text(
                            "F${frameInt}/${activeClip.loopEnd}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = StudioEmerald
                        )
                        Slider(
                            value = currentFrame.coerceIn(0f, activeClip.loopEnd.coerceAtLeast(1).toFloat()),
                            onValueChange = onScrub,
                            valueRange = 0f..activeClip.loopEnd.coerceAtLeast(1).toFloat(),
                            colors = SliderDefaults.colors(thumbColor = StudioAmber, activeTrackColor = StudioCyan),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onToggleOnion) {
                            Icon(
                                Icons.Rounded.Layers,
                                contentDescription = "Toggle Onion Skin",
                                tint = if (showOnionSkin) StudioAmber else StudioTextSecondary
                            )
                        }
                    }
                }
            }

            // Right Split: Armature Outliner + Fast64 Geo / Tool Inspector
            if (nPanelOpen) {
                Column(
                    modifier = Modifier
                        .width(if (isExpanded) 310.dp else 235.dp)
                        .fillMaxHeight()
                        .background(StudioSlate)
                        .border(1.dp, StudioBorder.copy(alpha = 0.7f))
                ) {
                    if (modeTab == 0 || modeTab == 1) {
                        // Top: Armature Outliner
                        Column(
                            modifier = Modifier
                                .weight(0.36f)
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
                                    "Armature Outliner",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = StudioCyan
                                )
                                Text(
                                    "${actor.geoNodes.size} bones",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTextSecondary
                                )
                            }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                items(orderedHierarchy, key = { it.first.id }) { (node, depth) ->
                                    OutlinerItemRow(
                                        badge = if (node.type == GeoNodeType.DISPLAY_LIST) "DL" else "BONE",
                                        title = node.name,
                                        meta = node.drawLayer.sm64Constant.removePrefix("LAYER_"),
                                        accent = if (node.id == selectedNodeId) StudioAmber else StudioCyan,
                                        selected = node.id == selectedNodeId,
                                        indentLevel = depth,
                                        onClick = { onSelectNode(node.id) }
                                    )
                                }
                            }
                        }

                        // Bottom: Fast64 N-Panel or Pose Dope Sheet
                        Column(modifier = Modifier.weight(0.64f).fillMaxWidth()) {
                            selectedNode?.let { node ->
                                Surface(
                                    color = StudioCard,
                                    modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder.copy(alpha = 0.45f))
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                                        Text(
                                            "Fast64 Geo · ${node.type.sm64Macro}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = StudioAmber
                                        )
                                        Text(
                                            "${node.type.sm64Macro}(${node.drawLayer.sm64Constant}, ${node.offsetX.toInt()}, ${node.offsetY.toInt()}, ${node.offsetZ.toInt()}, ${node.name}_mesh)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = StudioTextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                if (modeTab == 0) {
                                    SimpleGeoPartsInspector(
                                        actor = actor,
                                        selectedNodeId = selectedNodeId,
                                        onSelectNode = onSelectNode,
                                        onUpdateNode = onUpdateNode,
                                        onDeleteNode = onDeleteNode
                                    )
                                } else {
                                    AnimationEditorPanel(
                                        actor = actor,
                                        activeClip = activeClip,
                                        selectedNodeId = selectedNodeId,
                                        currentFrame = currentFrame,
                                        isPlaying = isPlaying,
                                        playbackSpeed = playbackSpeed,
                                        showOnionSkin = showOnionSkin,
                                        hasCopiedPose = hasCopiedPose,
                                        onSelectClip = onSelectClip,
                                        onAddPresetClip = onAddPresetClip,
                                        onSelectNode = onSelectNode,
                                        onScrub = onScrub,
                                        onTogglePlay = onTogglePlay,
                                        onSpeedChange = onSpeedChange,
                                        onToggleOnion = onToggleOnion,
                                        onSetKeyframe = onSetKeyframe,
                                        onDeleteKeyframe = onDeleteKeyframe,
                                        onCopyPose = onCopyPose,
                                        onPastePose = onPastePose,
                                        onMirrorPose = onMirrorPose,
                                        onUpdateClip = onUpdateClip
                                    )
                                }
                            }
                        }
                    } else {
                        when (modeTab) {
                            2 -> TextureMakerPanel(
                                project = project,
                                geminiEnabled = geminiEnabled,
                                onAddTexture = onAddTexture,
                                onUpdateTexture = onUpdateTexture,
                                onDeleteTexture = onDeleteTexture,
                                onRunScript = onRunTextureScript,
                                onAskGeminiTexture = onAskGeminiTexture
                            )
                            3 -> VoiceDesignerPanel(
                                project = project,
                                onApplyPreset = onApplyVoicePreset,
                                onUpdateSlot = onUpdateVoiceSlot,
                                onPreviewSlot = onPreviewVoice,
                                onImportAudioForSlot = onImportVoiceAudio
                            )
                            4 -> MovesetMakerPanel(
                                project = project,
                                geminiEnabled = geminiEnabled,
                                onAddMoveset = onAddMoveset,
                                onUpdateMoveset = onUpdateMoveset,
                                onDeleteMoveset = onDeleteMoveset,
                                onAskGeminiMoveset = onAskGeminiMoveset
                            )
                            else -> CharSelectPanel(
                                project = project,
                                onUpdateConfig = onUpdateCharSelect,
                                onExportCsMod = onExportCsMod
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleGeoPartsInspector(
    actor: ActorDocument,
    selectedNodeId: String?,
    onSelectNode: (String?) -> Unit,
    onUpdateNode: (GeoNode) -> Unit,
    onDeleteNode: (String) -> Unit
) {
    val selected = actor.geoNodes.firstOrNull { it.id == selectedNodeId } ?: actor.geoNodes.firstOrNull()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(actor.geoNodes, key = { it.id }) { n ->
                    FilterChip(
                        selected = n.id == selected?.id,
                        onClick = { onSelectNode(n.id) },
                        label = { Text(n.name, maxLines = 1) }
                    )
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
                        Text(selected.name, style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                        if (selected.parentId != null) {
                            IconButton(onClick = { onDeleteNode(selected.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bone", tint = StudioRuby)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = selected.name,
                        onValueChange = { onUpdateNode(selected.copy(name = it)) },
                        label = { Text("Bone Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GeoNodeType.entries) { t ->
                            FilterChip(
                                selected = selected.type == t,
                                onClick = { onUpdateNode(selected.copy(type = t)) },
                                label = { Text(t.label, maxLines = 1) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(DrawLayer.entries) { layer ->
                            FilterChip(
                                selected = selected.drawLayer == layer,
                                onClick = { onUpdateNode(selected.copy(drawLayer = layer)) },
                                label = { Text(layer.label, maxLines = 1) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MeshShape.entries) { sh ->
                            FilterChip(
                                selected = selected.meshShape == sh,
                                onClick = { onUpdateNode(selected.copy(meshShape = sh)) },
                                label = { Text(sh.label, maxLines = 1) }
                            )
                        }
                    }
                    PrecisionSlider("Offset X", selected.offsetX, -60f..60f, "${selected.offsetX.toInt()}", StudioRuby) {
                        onUpdateNode(selected.copy(offsetX = it))
                    }
                    PrecisionSlider("Offset Y", selected.offsetY, -60f..90f, "${selected.offsetY.toInt()}", StudioEmerald) {
                        onUpdateNode(selected.copy(offsetY = it))
                    }
                    PrecisionSlider("Offset Z", selected.offsetZ, -60f..60f, "${selected.offsetZ.toInt()}", StudioCyan) {
                        onUpdateNode(selected.copy(offsetZ = it))
                    }
                    PrecisionSlider("Scale", selected.scale, 0.3f..2.5f, "%.2fx".format(selected.scale), StudioAmber) {
                        onUpdateNode(selected.copy(scale = it))
                    }
                }
            }
        }
    }
}

@Composable
private fun ActorMb64RailTool(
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
private fun ActorMb64Chip(
    label: String,
    selected: Boolean,
    accent: Color,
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
