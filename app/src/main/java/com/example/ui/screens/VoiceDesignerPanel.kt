package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.VoiceSynthEngine
import com.example.codec.Sm64Codecs
import com.example.data.StudioProject
import com.example.data.SynthWaveform
import com.example.data.VoicePreset
import com.example.data.VoiceSlot
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet

@Composable
fun VoiceDesignerPanel(
    project: StudioProject,
    onApplyPreset: (VoicePreset) -> Unit,
    onUpdateSlot: (VoiceSlot) -> Unit,
    onPreviewSlot: (VoiceSlot) -> Unit,
    onImportAudioForSlot: (String) -> Unit
) {
    val pack = project.actor?.voicePack ?: return
    var selectedConst by remember { mutableStateOf(pack.slots.firstOrNull()?.soundConst.orEmpty()) }
    val selected = pack.slots.firstOrNull { it.soundConst == selectedConst } ?: pack.slots.firstOrNull()
    val luaPreview = remember(project) { Sm64Codecs.generateVoiceTableLua(project) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Voice Style Presets", style = MaterialTheme.typography.titleSmall, color = StudioTextSecondary)
            Spacer(Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VoicePreset.entries) { preset ->
                    FilterChip(
                        selected = pack.presetName == preset.label,
                        onClick = { onApplyPreset(preset) },
                        label = { Text(preset.label) },
                        modifier = Modifier.testTag("voice_preset_${preset.name.lowercase()}")
                    )
                }
            }
        }

        if (selected != null) {
            item {
                val waveformPreview = remember(selected.synth) {
                    VoiceSynthEngine.synthesizePcm16(selected.synth, 4000)
                }
                StudioCardPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(selected.soundConst.removePrefix("CHAR_SOUND_"), style = MaterialTheme.typography.titleMedium, color = StudioViolet)
                            Text(
                                if (selected.isCustomImport) "Custom clip: ${selected.customFileName}" else "Synth → ${selected.exportFileName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextSecondary
                            )
                        }
                        Switch(
                            checked = selected.enabled,
                            onCheckedChange = { onUpdateSlot(selected.copy(enabled = it)) }
                        )
                    }

                    // Waveform Canvas
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioObsidian)
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                    ) {
                        val mid = size.height * 0.5f
                        drawLine(StudioBorder, Offset(0f, mid), Offset(size.width, mid), 1f)
                        if (waveformPreview.isNotEmpty()) {
                            val path = Path()
                            val step = (waveformPreview.size / 140).coerceAtLeast(1)
                            var xIdx = 0
                            var i = 0
                            val count = waveformPreview.size / step
                            while (i < waveformPreview.size) {
                                val x = (xIdx.toFloat() / count.coerceAtLeast(1)) * size.width
                                val y = mid - (waveformPreview[i].toFloat() / Short.MAX_VALUE) * (mid * 0.85f)
                                if (xIdx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                xIdx++
                                i += step
                            }
                            drawPath(path, StudioViolet, style = Stroke(2.2f))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onPreviewSlot(selected) },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioViolet, contentColor = Color(0xFF1E1038)),
                            modifier = Modifier.weight(1f).testTag("voice_play_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Play Voice")
                        }
                        OutlinedButton(
                            onClick = { onImportAudioForSlot(selected.soundConst) },
                            modifier = Modifier.weight(1f).testTag("voice_import_clip_button")
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import Clip", maxLines = 1)
                        }
                    }

                    if (selected.isCustomImport) {
                        OutlinedButton(
                            onClick = { onUpdateSlot(selected.copy(customFileName = null, customAudioBase64 = null)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Revert to Synth Voice")
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SynthWaveform.entries) { wf ->
                                FilterChip(
                                    selected = selected.synth.waveform == wf,
                                    onClick = { onUpdateSlot(selected.copy(synth = selected.synth.copy(waveform = wf))) },
                                    label = { Text(wf.label) }
                                )
                            }
                        }
                        PrecisionSlider(
                            "Start Pitch", selected.synth.startFreqHz, 80f..1400f,
                            "${selected.synth.startFreqHz.toInt()} Hz", StudioViolet
                        ) { onUpdateSlot(selected.copy(synth = selected.synth.copy(startFreqHz = it))) }
                        PrecisionSlider(
                            "End Pitch", selected.synth.endFreqHz, 60f..1600f,
                            "${selected.synth.endFreqHz.toInt()} Hz", StudioCyan
                        ) { onUpdateSlot(selected.copy(synth = selected.synth.copy(endFreqHz = it))) }
                        PrecisionSlider(
                            "Duration", selected.synth.durationMs.toFloat(), 90f..900f,
                            "${selected.synth.durationMs} ms", StudioTextPrimary
                        ) { onUpdateSlot(selected.copy(synth = selected.synth.copy(durationMs = it.toInt()))) }
                        PrecisionSlider(
                            "Vibrato Depth", selected.synth.vibratoDepth, 0f..80f,
                            "±${selected.synth.vibratoDepth.toInt()} Hz", StudioViolet
                        ) { onUpdateSlot(selected.copy(synth = selected.synth.copy(vibratoDepth = it))) }
                    }
                }
            }
        }

        item {
            Text("All CHAR_SOUND_* Slots", style = MaterialTheme.typography.titleSmall, color = StudioTextSecondary)
        }

        items(pack.slots, key = { it.soundConst }) { slot ->
            val isSel = slot.soundConst == selected?.soundConst
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSel) StudioCard else StudioObsidian)
                    .border(1.dp, if (isSel) StudioViolet else StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .clickable { selectedConst = slot.soundConst }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        slot.soundConst.removePrefix("CHAR_SOUND_"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (slot.enabled) StudioTextPrimary else StudioTextSecondary
                    )
                    Text(
                        if (slot.isCustomImport) "Imported: ${slot.customFileName}" else "${slot.synth.waveform.label} · ${slot.synth.durationMs}ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextSecondary
                    )
                }
                IconButton(onClick = { onPreviewSlot(slot) }) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview ${slot.shortName}", tint = StudioViolet)
                }
            }
        }

        item {
            StudioCardPanel {
                Text("Generated VOICETABLE Lua", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                Text(luaPreview, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
            }
        }
    }
}
