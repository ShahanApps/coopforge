package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.codec.Sm64Codecs
import com.example.data.ActorDocument
import com.example.data.MovesetAction
import com.example.data.StudioProject
import com.example.data.VoiceSlot
import com.example.render.ActorViewport3D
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
import kotlinx.coroutines.delay

/**
 * Interactive horizontal Mod Preview sandbox:
 * - Left: Live 3D character rig + simulated physics stage + dynamic Moveset trigger buttons.
 * - Right: Simulated [CS] Character Select card (with custom texture icon & palette),
 *   package file tree, syntax/asset validation checks, live hook console, and Export CTA.
 */
@Composable
fun ModPreviewPanel(
    project: StudioProject,
    showGrid: Boolean,
    showAxes: Boolean,
    onPreviewVoice: (VoiceSlot) -> Unit,
    onExportMod: () -> Unit,
    modifier: Modifier = Modifier
) {
    val actor = project.actor ?: ActorDocument()
    val cs = actor.charSelect
    val checks = remember(project) { Sm64Codecs.validateMod(project) }
    val packageFiles = remember(project) {
        val src = Sm64Codecs.generateSourceFiles(project).keys.toList()
        val tex = actor.textures.map { "textures/${it.name}.png" }
        val snd = actor.voicePack.slots.filter { it.enabled }.map { "sound/${project.symbolName}_${it.exportFileName}" }
        (src + tex + snd + "coopforge_project.json").sorted()
    }

    var simX by remember { mutableFloatStateOf(0f) }
    var simY by remember { mutableFloatStateOf(0f) }
    var velX by remember { mutableFloatStateOf(0f) }
    var velY by remember { mutableFloatStateOf(0f) }
    var actionLabel by remember { mutableStateOf("ACT_IDLE") }
    var previewClipId by remember(actor.animations) { mutableStateOf(actor.activeAnimId ?: actor.animations.firstOrNull()?.id) }
    var previewFrame by remember { mutableFloatStateOf(0f) }
    val logLines = remember { mutableStateListOf("HOOK_ON_MODS_LOADED -> ${cs.modDisplayName} ready.") }

    fun pushLog(line: String) {
        logLines.add(0, line)
        if (logLines.size > 16) logLines.removeAt(logLines.lastIndex)
    }

    fun triggerMove(move: MovesetAction) {
        velX = move.forwardVel * 0.45f
        velY = move.upwardVel * 0.35f
        actionLabel = move.actionId
        val matchedClip = actor.animations.firstOrNull { it.name.equals(move.animRef, ignoreCase = true) }
        if (matchedClip != null) {
            previewClipId = matchedClip.id
            previewFrame = 0f
        }
        val matchedVoice = actor.voicePack.slots.firstOrNull { it.soundConst == move.soundRef }
        if (matchedVoice != null) onPreviewVoice(matchedVoice)
        pushLog("HOOK_MARIO_UPDATE -> ${move.actionId} (v=${move.forwardVel.toInt()}, vy=${move.upwardVel.toInt()}) + ${move.soundRef}")
    }

    // Simple 30fps physics + animation tick
    LaunchedEffect(Unit) {
        while (true) {
            simX = (simX + velX * 0.16f).coerceIn(-120f, 120f)
            velX *= 0.88f
            simY += velY * 0.25f
            if (simY > 0f || velY > 0f) {
                velY -= 1.6f
            }
            if (simY <= 0f) {
                simY = 0f
                if (velY < -1f) {
                    velY = 0f
                    if (actionLabel != "ACT_IDLE") {
                        actionLabel = "ACT_IDLE"
                        pushLog("AIR_STEP_LAND -> ACT_IDLE")
                    }
                }
            }
            val clip = actor.animations.firstOrNull { it.id == previewClipId }
            if (clip != null) {
                previewFrame = (previewFrame + 1f) % clip.totalFrames.coerceAtLeast(1)
            }
            delay(33L)
        }
    }

    val activeClip = actor.animations.firstOrNull { it.id == previewClipId }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left: Live Playable Sandbox (3D Rig + Mini 2D Physics Strip + Move Buttons)
        Column(
            modifier = Modifier
                .weight(1.08f)
                .fillMaxHeight()
                .background(StudioSlate, RoundedCornerShape(16.dp))
                .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Mod Sandbox", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = StudioAmber
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                ActorViewport3D(
                    actor = actor,
                    activeClip = activeClip,
                    currentFrame = previewFrame,
                    selectedNodeId = null,
                    showOnionSkin = false,
                    showGrid = showGrid,
                    showAxes = showAxes,
                    onSelectNode = {},
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Mini 2D trajectory strip showing velocity/jump physics in real time
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(listOf(StudioObsidian, Color(0xFF101B2D)))
                    )
                    .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val groundY = size.height - 10f
                    drawRect(
                        color = StudioEmerald.copy(alpha = 0.45f),
                        topLeft = Offset(0f, groundY),
                        size = Size(size.width, 10f)
                    )
                    val px = size.width * 0.5f + (simX / 130f) * (size.width * 0.42f)
                    val py = (groundY - 10f - simY * 0.45f).coerceIn(10f, groundY - 8f)
                    drawCircle(color = Color(cs.uiColorRgb), radius = 8f, center = Offset(px, py))
                    drawCircle(color = Color.White, radius = 3f, center = Offset(px, py - 2f))
                }
                Text(
                    "x=${simX.toInt()}  y=${simY.toInt()}  vy=${velY.toInt()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = StudioTextSecondary,
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                )
            }

            // Interactive Controller Bar (Jump + custom Moveset Triggers)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    Button(
                        onClick = {
                            velY = 18f
                            actionLabel = "ACT_JUMP"
                            actor.voicePack.slots.firstOrNull { it.soundConst == "CHAR_SOUND_YAHOO" }?.let(onPreviewVoice)
                            pushLog("ACT_JUMP -> vy=18 + CHAR_SOUND_YAHOO")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = Color(0xFF022419)),
                        modifier = Modifier.testTag("preview_jump_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("[A] Jump")
                    }
                }
                items(actor.movesets, key = { it.id }) { mv ->
                    Button(
                        onClick = { triggerMove(mv) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                        modifier = Modifier.testTag("preview_move_${mv.actionId}")
                    ) {
                        Text("[${mv.triggerButton.substringBefore('_')}] ${mv.name}", maxLines = 1)
                    }
                }
                item {
                    OutlinedButton(onClick = {
                        simX = 0f; simY = 0f; velX = 0f; velY = 0f; actionLabel = "ACT_IDLE"
                        pushLog("Sandbox reset.")
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset sandbox", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Right: [CS] Character Select Card + Checks + File Tree + Console
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .background(StudioSlate, RoundedCornerShape(16.dp))
                .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
                .padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Simulated [CS] Character Select Menu Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioCard, RoundedCornerShape(12.dp))
                    .border(1.5.dp, Color(cs.uiColorRgb).copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioObsidian)
                        .border(1.dp, Color(cs.uiColorRgb), RoundedCornerShape(10.dp))
                ) {
                    val iconTex = actor.textures.firstOrNull()
                    if (iconTex != null) {
                        TexturePixelCanvas(texture = iconTex, showGrid = false, modifier = Modifier.fillMaxSize())
                    } else {
                        Box(Modifier.fillMaxSize().background(Color(cs.uiColorRgb).copy(alpha = 0.25f)))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        cs.modDisplayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = StudioTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("by ${cs.author} · ${cs.baseChar.label}", style = MaterialTheme.typography.labelSmall, color = Color(cs.uiColorRgb))
                    Text(cs.descriptionLine1, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(cs.palette.cap, cs.palette.shirt, cs.palette.pants, cs.palette.gloves, cs.palette.shoes).forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                            )
                        }
                    }
                }
            }

            // Validation Checks
            StudioCardPanel {
                Text("Mod Diagnostics", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                checks.forEach { chk ->
                    val icon = when (chk.severity) {
                        "OK" -> Icons.Rounded.CheckCircle
                        "WARN" -> Icons.Rounded.WarningAmber
                        else -> Icons.Rounded.ErrorOutline
                    }
                    val tint = when (chk.severity) {
                        "OK" -> StudioEmerald
                        "WARN" -> StudioAmber
                        else -> StudioRuby
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(chk.label, style = MaterialTheme.typography.labelMedium, color = StudioTextPrimary)
                            Text(chk.detail, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                        }
                    }
                }
            }

            // Runtime Hook Console
            StudioCardPanel {
                Text("Hook Console (${logLines.size})", style = MaterialTheme.typography.titleSmall, color = StudioEmerald)
                logLines.take(6).forEach { line ->
                    Text(
                        line,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = StudioTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Render96-style Compact HD Pack Stats
            val packStats = remember(project) { Sm64Codecs.computePackStats(project, bigEndian = true, includeVoices = true) }
            StudioCardPanel {
                Text("Compact HD Size (Render96 Style)", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                Text(
                    "${"%.1f".format(packStats.rawBytes / 1024.0)} KB raw → ${"%.1f".format(packStats.compactBytes / 1024.0)} KB compact (${packStats.savedPercent}% smaller)",
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioEmerald
                )
                val details = buildList {
                    if (packStats.sharedMeshes > 0) add("${packStats.sharedMeshes} shared mesh(es)")
                    if (packStats.dedupedTextures > 0) add("${packStats.dedupedTextures} deduped tex")
                    if (packStats.sharedAnimWords > 0) add("${packStats.sharedAnimWords} pooled anim word(s)")
                    if (packStats.dedupedLevelVerts > 0) add("${packStats.dedupedLevelVerts} shared vert(s)")
                }.ifEmpty { listOf("Deflate-9 + CI4/CI8 indexed textures active") }
                Text(
                    details.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTextSecondary
                )
            }

            // Export Bundle File List
            StudioCardPanel {
                Text("Export Package (${packageFiles.size} files)", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                Text(
                    packageFiles.take(12).joinToString("\n") +
                        if (packageFiles.size > 12) "\n... +${packageFiles.size - 12} more files" else "",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = StudioTextSecondary
                )
            }

            Button(
                onClick = onExportMod,
                colors = ButtonDefaults.buttonColors(containerColor = StudioRuby, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("preview_export_mod_button")
            ) {
                Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export Complete [CS] Mod (.zip)")
            }
        }
    }
}
