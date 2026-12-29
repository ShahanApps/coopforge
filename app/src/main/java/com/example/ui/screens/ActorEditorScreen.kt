package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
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
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioSlate
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

private val NODE_COLORS = listOf(
    0xFF38BDF8L, 0xFFF59E0BL, 0xFFF43F5EL, 0xFF34D399L,
    0xFF1D4ED8L, 0xFFFDBA74L, 0xFFA78BFAL, 0xFFF8FAFCL
)

@Composable
fun ActorEditorScreen(
    project: StudioProject,
    selectedNodeId: String?,
    currentFrame: Float,
    isPlaying: Boolean,
    playbackSpeed: Float,
    showOnionSkin: Boolean,
    hasCopiedPose: Boolean,
    showGrid: Boolean,
    showAxes: Boolean,
    isExpanded: Boolean,
    skillLevel: EditorSkillLevel = EditorSkillLevel.BEGINNER,
    onChangeSkillLevel: (EditorSkillLevel) -> Unit = {},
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
    modifier: Modifier = Modifier
) {
    val actor = project.actor ?: ActorDocument()
    val activeClip = actor.animations.firstOrNull { it.id == actor.activeAnimId } ?: actor.animations.firstOrNull()

    if (skillLevel == EditorSkillLevel.BEGINNER) {
        BeginnerMb64ActorWorkspace(
            project = project,
            actor = actor,
            activeClip = activeClip,
            selectedNodeId = selectedNodeId,
            currentFrame = currentFrame,
            isPlaying = isPlaying,
            playbackSpeed = playbackSpeed,
            showOnionSkin = showOnionSkin,
            hasCopiedPose = hasCopiedPose,
            showGrid = showGrid,
            showAxes = showAxes,
            isExpanded = isExpanded,
            onSelectNode = onSelectNode,
            onAddNode = onAddNode,
            onUpdateNode = onUpdateNode,
            onDeleteNode = onDeleteNode,
            onSelectClip = onSelectClip,
            onAddPresetClip = onAddPresetClip,
            onScrub = onScrub,
            onTogglePlay = onTogglePlay,
            onSpeedChange = onSpeedChange,
            onToggleOnion = onToggleOnion,
            onSetKeyframe = onSetKeyframe,
            onDeleteKeyframe = onDeleteKeyframe,
            onCopyPose = onCopyPose,
            onPastePose = onPastePose,
            onMirrorPose = onMirrorPose,
            onUpdateClip = onUpdateClip,
            onApplyVoicePreset = onApplyVoicePreset,
            onUpdateVoiceSlot = onUpdateVoiceSlot,
            onPreviewVoice = onPreviewVoice,
            onImportVoiceAudio = onImportVoiceAudio,
            onUpdateCharSelect = onUpdateCharSelect,
            onExportCsMod = onExportCsMod,
            geminiEnabled = geminiEnabled,
            onAddTexture = onAddTexture,
            onUpdateTexture = onUpdateTexture,
            onDeleteTexture = onDeleteTexture,
            onRunTextureScript = onRunTextureScript,
            onAskGeminiTexture = onAskGeminiTexture,
            onAddMoveset = onAddMoveset,
            onUpdateMoveset = onUpdateMoveset,
            onDeleteMoveset = onDeleteMoveset,
            onAskGeminiMoveset = onAskGeminiMoveset,
            onSwitchToAdvanced = { onChangeSkillLevel(EditorSkillLevel.ADVANCED) },
            modifier = modifier
        )
        return
    }

    if (skillLevel == EditorSkillLevel.ADVANCED) {
        AdvancedBlenderActorWorkspace(
            project = project,
            actor = actor,
            activeClip = activeClip,
            selectedNodeId = selectedNodeId,
            currentFrame = currentFrame,
            isPlaying = isPlaying,
            playbackSpeed = playbackSpeed,
            showOnionSkin = showOnionSkin,
            hasCopiedPose = hasCopiedPose,
            showGrid = showGrid,
            showAxes = showAxes,
            isExpanded = isExpanded,
            onSelectNode = onSelectNode,
            onAddNode = onAddNode,
            onUpdateNode = onUpdateNode,
            onDeleteNode = onDeleteNode,
            onSelectClip = onSelectClip,
            onAddPresetClip = onAddPresetClip,
            onScrub = onScrub,
            onTogglePlay = onTogglePlay,
            onSpeedChange = onSpeedChange,
            onToggleOnion = onToggleOnion,
            onSetKeyframe = onSetKeyframe,
            onDeleteKeyframe = onDeleteKeyframe,
            onCopyPose = onCopyPose,
            onPastePose = onPastePose,
            onMirrorPose = onMirrorPose,
            onUpdateClip = onUpdateClip,
            onApplyVoicePreset = onApplyVoicePreset,
            onUpdateVoiceSlot = onUpdateVoiceSlot,
            onPreviewVoice = onPreviewVoice,
            onImportVoiceAudio = onImportVoiceAudio,
            onUpdateCharSelect = onUpdateCharSelect,
            onExportCsMod = onExportCsMod,
            geminiEnabled = geminiEnabled,
            onAddTexture = onAddTexture,
            onUpdateTexture = onUpdateTexture,
            onDeleteTexture = onDeleteTexture,
            onRunTextureScript = onRunTextureScript,
            onAskGeminiTexture = onAskGeminiTexture,
            onAddMoveset = onAddMoveset,
            onUpdateMoveset = onUpdateMoveset,
            onDeleteMoveset = onDeleteMoveset,
            onAskGeminiMoveset = onAskGeminiMoveset,
            onSwitchToBeginner = { onChangeSkillLevel(EditorSkillLevel.BEGINNER) },
            modifier = modifier
        )
        return
    }

    val initialTab = when (project.type) {
        ProjectType.ANIMATION -> 1
        ProjectType.VOICE_PACK -> 3
        ProjectType.CHAR_SELECT -> 5
        else -> 0
    }
    var activeTab by remember(project.id) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Geo", "Animate", "Textures", "Voices", "Moveset", "[CS] Mod", "Preview")

    val tabBar: @Composable () -> Unit = {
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
                    modifier = Modifier.testTag("actor_tab_${idx}")
                )
            }
        }
    }

    val viewport: @Composable (Modifier) -> Unit = { m ->
        ActorViewport3D(
            actor = actor,
            activeClip = activeClip,
            currentFrame = currentFrame,
            selectedNodeId = selectedNodeId,
            showOnionSkin = showOnionSkin,
            showGrid = showGrid,
            showAxes = showAxes,
            onSelectNode = onSelectNode,
            modifier = m
        )
    }

    val inspector: @Composable (Modifier) -> Unit = { m ->
        Column(modifier = m) {
            tabBar()
            when (activeTab) {
                0 -> GeoTreeTab(actor, selectedNodeId, onSelectNode, onAddNode, onUpdateNode, onDeleteNode)
                1 -> AnimationEditorPanel(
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

    if (activeTab == 6) {
        Column(modifier = modifier.fillMaxSize()) {
            tabBar()
            ModPreviewPanel(
                project = project,
                showGrid = showGrid,
                showAxes = showAxes,
                onPreviewVoice = onPreviewVoice,
                onExportMod = onExportCsMod,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
    } else if (isExpanded) {
        Row(
            modifier = modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            viewport(Modifier.weight(0.92f).fillMaxSize())
            inspector(Modifier.weight(1.28f).fillMaxSize().background(StudioSlate, RoundedCornerShape(16.dp)).border(1.dp, StudioBorder, RoundedCornerShape(16.dp)))
        }
    } else {
        Column(modifier = modifier.fillMaxSize()) {
            if (activeTab == 0 || activeTab == 1) {
                viewport(Modifier.fillMaxWidth().height(235.dp).padding(horizontal = 12.dp, vertical = 8.dp))
            }
            inspector(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun GeoTreeTab(
    actor: ActorDocument,
    selectedNodeId: String?,
    onSelect: (String?) -> Unit,
    onAdd: (GeoNode) -> Unit,
    onUpdate: (GeoNode) -> Unit,
    onDelete: (String) -> Unit
) {
    val selected = actor.geoNodes.firstOrNull { it.id == selectedNodeId }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Geo Nodes (${actor.geoNodes.size})", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                Button(
                    onClick = {
                        onAdd(
                            GeoNode(
                                parentId = selectedNodeId ?: actor.geoNodes.firstOrNull()?.id,
                                name = "part_${actor.geoNodes.size}",
                                offsetY = 24f,
                                meshShape = MeshShape.CUBE,
                                sizeX = 20f,
                                sizeY = 20f,
                                sizeZ = 20f,
                                colorArgb = 0xFF38BDF8L
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                    modifier = Modifier.testTag("add_geo_node_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Node")
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(actor.geoNodes, key = { it.id }) { node ->
                    FilterChip(
                        selected = node.id == selectedNodeId,
                        onClick = { onSelect(node.id) },
                        label = { Text(node.name) }
                    )
                }
            }
        }
        if (selected != null) {
            item {
                StudioCardPanel {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${selected.name} (${selected.type.label})", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                        if (selected.parentId != null) {
                            IconButton(onClick = { onDelete(selected.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete node", tint = StudioRuby)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = selected.name,
                        onValueChange = { onUpdate(selected.copy(name = it)) },
                        label = { Text("Node Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Node Type", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GeoNodeType.entries) { t ->
                            FilterChip(
                                selected = selected.type == t,
                                onClick = { onUpdate(selected.copy(type = t)) },
                                label = { Text(t.label) }
                            )
                        }
                    }
                    Text("Mesh Primitive", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MeshShape.entries) { sh ->
                            FilterChip(
                                selected = selected.meshShape == sh,
                                onClick = { onUpdate(selected.copy(meshShape = sh)) },
                                label = { Text(sh.label) }
                            )
                        }
                    }
                    Text("Drawing Layer", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(DrawLayer.entries) { layer ->
                            FilterChip(
                                selected = selected.drawLayer == layer,
                                onClick = { onUpdate(selected.copy(drawLayer = layer)) },
                                label = { Text(layer.label) }
                            )
                        }
                    }
                    Text("Material Tint", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(NODE_COLORS) { col ->
                            val isSel = selected.colorArgb == col
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUpdate(selected.copy(colorArgb = col)) },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(col))
                                        .border(if (isSel) 2.5.dp else 1.dp, if (isSel) StudioAmber else StudioBorder, CircleShape)
                                )
                            }
                        }
                    }
                    PrecisionSlider("Offset X", selected.offsetX, -60f..60f, "${selected.offsetX.toInt()}", StudioRuby) { onUpdate(selected.copy(offsetX = it)) }
                    PrecisionSlider("Offset Y", selected.offsetY, -60f..90f, "${selected.offsetY.toInt()}", StudioEmerald) { onUpdate(selected.copy(offsetY = it)) }
                    PrecisionSlider("Offset Z", selected.offsetZ, -60f..60f, "${selected.offsetZ.toInt()}", StudioCyan) { onUpdate(selected.copy(offsetZ = it)) }
                    PrecisionSlider("Scale", selected.scale, 0.3f..2.5f, "%.2fx".format(selected.scale), StudioAmber) { onUpdate(selected.copy(scale = it)) }
                }
            }
        }
    }
}
