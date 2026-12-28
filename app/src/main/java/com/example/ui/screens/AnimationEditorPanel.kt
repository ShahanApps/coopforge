package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ActorDocument
import com.example.data.AnimFlags
import com.example.data.AnimationClip
import com.example.data.InterpMode
import com.example.data.Keyframe
import com.example.data.MotionPreset
import com.example.data.formatN64HexAngle
import com.example.render.AnimationEvaluator
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun AnimationEditorPanel(
    actor: ActorDocument,
    activeClip: AnimationClip?,
    selectedNodeId: String?,
    currentFrame: Float,
    isPlaying: Boolean,
    playbackSpeed: Float,
    showOnionSkin: Boolean,
    hasCopiedPose: Boolean,
    onSelectClip: (String) -> Unit,
    onAddPresetClip: (MotionPreset) -> Unit,
    onSelectNode: (String?) -> Unit,
    onScrub: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onToggleOnion: () -> Unit,
    onSetKeyframe: (String, Keyframe) -> Unit,
    onDeleteKeyframe: (String, Int) -> Unit,
    onCopyPose: (Keyframe) -> Unit,
    onPastePose: (String, Int) -> Unit,
    onMirrorPose: (String, Keyframe) -> Unit,
    onUpdateClip: ((AnimationClip) -> AnimationClip) -> Unit
) {
    val activeNode = actor.geoNodes.firstOrNull { it.id == selectedNodeId } ?: actor.geoNodes.firstOrNull()
    val frameInt = currentFrame.toInt()
    val sampledPose = if (activeClip != null && activeNode != null) {
        AnimationEvaluator.sampleTrack(
            activeClip.tracks[activeNode.id].orEmpty().sortedBy { it.frame },
            currentFrame,
            activeClip.interpolation
        )
    } else null
    val currentKey = Keyframe(
        frame = frameInt,
        rx = sampledPose?.rx ?: 0f,
        ry = sampledPose?.ry ?: 0f,
        rz = sampledPose?.rz ?: 0f,
        tx = sampledPose?.tx ?: 0f,
        ty = sampledPose?.ty ?: 0f,
        tz = sampledPose?.tz ?: 0f
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Clip selector + Quick Motion Presets
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Model Animations",
                    style = MaterialTheme.typography.titleSmall,
                    color = StudioAmber
                )
                Text(
                    "${actor.geoNodes.size} model bones · ${actor.animations.size} clip(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTextSecondary
                )
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                items(actor.animations, key = { it.id }) { clip ->
                    FilterChip(
                        selected = clip.id == activeClip?.id,
                        onClick = { onSelectClip(clip.id) },
                        label = { Text(clip.name) }
                    )
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(MotionPreset.entries) { preset ->
                    FilterChip(
                        selected = false,
                        onClick = { onAddPresetClip(preset) },
                        label = { Text("+ ${preset.label}") },
                        modifier = Modifier.testTag("anim_preset_${preset.name.lowercase()}")
                    )
                }
            }
        }

        if (activeClip == null) {
            item {
                StudioCardPanel {
                    Text("No model animation clip yet", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                    Text("Tap a preset above to keyframe this model's bones.", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                    Button(onClick = { onAddPresetClip(MotionPreset.IDLE) }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Create Idle Clip")
                    }
                }
            }
        } else {
            // Playback bar + timeline scrubber
            item {
                StudioCardPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onScrub((currentFrame - 1f).coerceAtLeast(0f)) }) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous frame", tint = StudioTextPrimary)
                            }
                            IconButton(
                                onClick = onTogglePlay,
                                modifier = Modifier
                                    .background(StudioAmber, RoundedCornerShape(10.dp))
                                    .testTag("anim_play_toggle")
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color(0xFF281400)
                                )
                            }
                            IconButton(onClick = { onScrub((currentFrame + 1f).coerceAtMost(activeClip.loopEnd.toFloat())) }) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next frame", tint = StudioTextPrimary)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "F$frameInt/${activeClip.loopEnd}",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioAmber
                            )
                            IconButton(onClick = onToggleOnion, modifier = Modifier.testTag("anim_onion_toggle")) {
                                Icon(
                                    Icons.Rounded.Layers,
                                    contentDescription = "Toggle onion skin",
                                    tint = if (showOnionSkin) StudioCyan else StudioTextSecondary
                                )
                            }
                        }
                    }

                    // Keyframe diamond timeline canvas
                    val trackKeys = activeNode?.let { activeClip.tracks[it.id].orEmpty() }.orEmpty()
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioObsidian)
                            .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                            .pointerInput(activeClip.loopEnd) {
                                detectTapGestures { offset ->
                                    val ratio = (offset.x / size.width).coerceIn(0f, 1f)
                                    onScrub(ratio * activeClip.loopEnd)
                                }
                            }
                    ) {
                        val maxF = activeClip.loopEnd.coerceAtLeast(1).toFloat()
                        for (f in 0..activeClip.loopEnd step 4) {
                            val x = (f / maxF) * size.width
                            drawLine(StudioBorder, Offset(x, 0f), Offset(x, size.height), 1f)
                        }
                        trackKeys.forEach { k ->
                            val x = (k.frame / maxF) * size.width
                            val cy = size.height * 0.5f
                            val d = 8f
                            val path = Path().apply {
                                moveTo(x, cy - d); lineTo(x + d, cy); lineTo(x, cy + d); lineTo(x - d, cy); close()
                            }
                            drawPath(path, StudioAmber)
                        }
                        val cx = (currentFrame / maxF) * size.width
                        drawLine(StudioCyan, Offset(cx, 0f), Offset(cx, size.height), 2.5f)
                    }

                    Slider(
                        value = currentFrame.coerceIn(0f, activeClip.loopEnd.toFloat()),
                        onValueChange = onScrub,
                        valueRange = 0f..activeClip.loopEnd.toFloat().coerceAtLeast(1f),
                        colors = SliderDefaults.colors(thumbColor = StudioAmber, activeTrackColor = StudioAmber)
                    )

                    // Playback speed & loop flags
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.5f, 1f, 2f).forEach { spd ->
                            FilterChip(
                                selected = playbackSpeed == spd,
                                onClick = { onSpeedChange(spd) },
                                label = { Text("${spd}x") }
                            )
                        }
                        val noLoop = (activeClip.flags and AnimFlags.NOLOOP) != 0
                        FilterChip(
                            selected = noLoop,
                            onClick = {
                                onUpdateClip { it.copy(flags = it.flags xor AnimFlags.NOLOOP) }
                            },
                            label = { Text("No Loop") }
                        )
                        FilterChip(
                            selected = activeClip.interpolation == InterpMode.SMOOTH,
                            onClick = {
                                onUpdateClip {
                                    it.copy(interpolation = if (it.interpolation == InterpMode.SMOOTH) InterpMode.LINEAR else InterpMode.SMOOTH)
                                }
                            },
                            label = { Text(activeClip.interpolation.label) }
                        )
                    }
                }
            }

            // Bone selector & keyframe transform controls
            item {
                Text("Bone Track", style = MaterialTheme.typography.titleSmall, color = StudioTextSecondary)
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(actor.geoNodes, key = { it.id }) { bone ->
                        FilterChip(
                            selected = bone.id == activeNode?.id,
                            onClick = { onSelectNode(bone.id) },
                            label = { Text(bone.name) }
                        )
                    }
                }
            }

            if (activeNode != null) {
                item {
                    StudioCardPanel {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${activeNode.name} @ F$frameInt", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                            Row {
                                IconButton(onClick = { onCopyPose(currentKey) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy pose", tint = StudioTextSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onPastePose(activeNode.id, frameInt) }, enabled = hasCopiedPose) {
                                    Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste pose", tint = if (hasCopiedPose) StudioCyan else StudioBorder, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onMirrorPose(activeNode.id, currentKey) }) {
                                    Icon(Icons.Rounded.Flip, contentDescription = "Mirror pose", tint = StudioAmber, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteKeyframe(activeNode.id, frameInt) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete keyframe", tint = StudioRuby, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        PrecisionSlider(
                            "Rotate X (Pitch)", currentKey.rx, -180f..180f,
                            "${currentKey.rx.toInt()}° (${formatN64HexAngle(currentKey.rx)})", StudioRuby
                        ) { onSetKeyframe(activeNode.id, currentKey.copy(rx = it)) }

                        PrecisionSlider(
                            "Rotate Y (Yaw)", currentKey.ry, -180f..180f,
                            "${currentKey.ry.toInt()}° (${formatN64HexAngle(currentKey.ry)})", StudioEmerald
                        ) { onSetKeyframe(activeNode.id, currentKey.copy(ry = it)) }

                        PrecisionSlider(
                            "Rotate Z (Roll)", currentKey.rz, -180f..180f,
                            "${currentKey.rz.toInt()}° (${formatN64HexAngle(currentKey.rz)})", StudioCyan
                        ) { onSetKeyframe(activeNode.id, currentKey.copy(rz = it)) }

                        PrecisionSlider(
                            "Root Offset Y", currentKey.ty, -50f..80f,
                            "${currentKey.ty.toInt()}", StudioAmber
                        ) { onSetKeyframe(activeNode.id, currentKey.copy(ty = it)) }

                        Button(
                            onClick = { onSetKeyframe(activeNode.id, currentKey) },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                            modifier = Modifier.fillMaxWidth().testTag("anim_set_keyframe_button")
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Set Keyframe at Frame $frameInt")
                        }
                    }
                }
            }
        }
    }
}
