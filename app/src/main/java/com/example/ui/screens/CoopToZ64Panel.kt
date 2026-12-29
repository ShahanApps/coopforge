package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.codec.CoopModSourceSummary
import com.example.codec.CoopToZ64BuildResult
import com.example.codec.CoopToZ64Options
import com.example.codec.ModPackCodec
import com.example.codec.ModSourceKind
import com.example.codec.SM64_COURSE_SLOTS
import com.example.codec.TargetRomSizeMb
import com.example.codec.VerifiedBaseRom
import com.example.data.StudioProject
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun CoopToZ64Panel(
    activeMod: StudioProject?,
    savedProjects: List<StudioProject>,
    selectedSource: CoopModSourceSummary?,
    baseRom: VerifiedBaseRom?,
    options: CoopToZ64Options,
    isModLoading: Boolean,
    isBaseRomVerifying: Boolean,
    isBuilding: Boolean,
    buildProgress: Float,
    buildStatusText: String,
    errorMessage: String?,
    buildResult: CoopToZ64BuildResult?,
    isHorizontal: Boolean,
    onSelectProjectSource: (StudioProject, ModSourceKind, String) -> Unit,
    onPickModZip: () -> Unit,
    onPickModFolder: () -> Unit,
    onPickBaseRom: () -> Unit,
    onUpdateOptions: (CoopToZ64Options) -> Unit,
    onBuildRom: () -> Unit,
    onExportBundle: () -> Unit,
    onExportReportOnly: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canBuild = baseRom?.isValidSm64 == true && selectedSource != null && !isBuilding && !isBaseRomVerifying && !isModLoading

    val leftPane: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Mod Source Selection Card
            StudioCardPanel {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Extension, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(22.dp))
                    Column {
                        Text("1. CoopDX Mod Source", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                        Text("Pick Active Mod Maker, saved project, ZIP, or folder", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                    }
                }

                if (activeMod != null) {
                    val isActiveSelected = selectedSource?.sourceKind == ModSourceKind.ACTIVE_MOD_MAKER &&
                        selectedSource.project.id == activeMod.id
                    OutlinedButton(
                        onClick = { onSelectProjectSource(activeMod, ModSourceKind.ACTIVE_MOD_MAKER, "Active Mod Maker") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("coop2z64_source_active_chip")
                    ) {
                        Icon(
                            if (isActiveSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Extension,
                            contentDescription = null,
                            tint = if (isActiveSelected) StudioEmerald else StudioCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Use Active Mod: ${activeMod.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onPickModZip,
                        enabled = !isModLoading,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("coop2z64_pick_zip_button")
                    ) {
                        Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Mod ZIP", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onPickModFolder,
                        enabled = !isModLoading,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("coop2z64_pick_folder_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Mod Folder", maxLines = 1)
                    }
                }

                if (savedProjects.isNotEmpty()) {
                    Text("Saved CoopForge Projects:", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        savedProjects.take(12).forEach { proj ->
                            val selected = selectedSource?.sourceKind == ModSourceKind.SAVED_PROJECT &&
                                selectedSource.project.id == proj.id
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectProjectSource(proj, ModSourceKind.SAVED_PROJECT, "Saved Project (${proj.type.displayLabel})") },
                                label = { Text(proj.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StudioCyanContainer,
                                    selectedLabelColor = StudioCyan
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                if (isModLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = StudioCyan)
                }
            }

            // 2. User-Supplied Base SM64 ROM Card
            StudioCardPanel {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(22.dp))
                    Column {
                        Text("2. Your Base SM64 ROM (Required)", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                        Text("Nintendo binaries are never bundled in CoopForge", style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                    }
                }

                Button(
                    onClick = onPickBaseRom,
                    enabled = !isBaseRomVerifying && !isBuilding,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (baseRom?.isValidSm64 == true) StudioEmerald else StudioAmber,
                        contentColor = if (baseRom?.isValidSm64 == true) Color(0xFF022419) else Color(0xFF281400)
                    ),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("coop2z64_pick_base_rom_button")
                ) {
                    if (isBaseRomVerifying) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF281400))
                        Spacer(Modifier.width(8.dp))
                        Text("Verifying SM64 Header...")
                    } else {
                        Icon(
                            if (baseRom?.isValidSm64 == true) Icons.Rounded.CheckCircle else Icons.Rounded.FileUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (baseRom == null) "Select Own SM64 .z64 / .v64 / .n64"
                            else if (baseRom.isValidSm64) "Verified: ${baseRom.fileName}"
                            else "Replace Invalid ROM",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                baseRom?.let { rom ->
                    val badgeColor = if (rom.isValidSm64) StudioEmerald else StudioRuby
                    Surface(
                        color = badgeColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    if (rom.isValidSm64) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    if (rom.isValidSm64) "${rom.internalTitle} (${rom.gameCode})" else "Verification Failed",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = badgeColor
                                )
                            }
                            Text(rom.validationMessage, style = MaterialTheme.typography.labelSmall, color = StudioTextPrimary)
                            Text(
                                "${rom.romFormat.uppercase()} · ${rom.region} · ${ModPackCodec.formatBytes(rom.reportedSizeBytes)} · CRC ${rom.crc1Hex}/${rom.crc2Hex}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = StudioTextSecondary
                            )
                        }
                    }
                }

                errorMessage?.let { err ->
                    Surface(
                        color = StudioRuby.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, StudioRuby.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    ) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = StudioRuby, modifier = Modifier.padding(10.dp))
                    }
                }
            }

            // 3. Patching & Output Options Card
            StudioCardPanel {
                Text("3. .z64 Patch Options", style = MaterialTheme.typography.titleMedium, color = StudioCyan)

                Text("Target Extended ROM Size", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TargetRomSizeMb.entries.forEach { sz ->
                        FilterChip(
                            selected = options.targetSize == sz,
                            onClick = { onUpdateOptions(options.copy(targetSize = sz)) },
                            label = { Text(sz.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioCyanContainer,
                                selectedLabelColor = StudioCyan
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = options.customHeaderTitle,
                    onValueChange = { next -> onUpdateOptions(options.copy(customHeaderTitle = next.take(20))) },
                    label = { Text("N64 Header Title (${options.customHeaderTitle.length}/20)") },
                    singleLine = true,
                    enabled = options.applyCustomHeaderTitle,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StudioCyan,
                        unfocusedBorderColor = StudioBorder,
                        focusedLabelColor = StudioCyan,
                        focusedTextColor = StudioTextPrimary,
                        unfocusedTextColor = StudioTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("coop2z64_header_title_input")
                )

                Text("Target Course Slot Metadata", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SM64_COURSE_SLOTS.forEach { slot ->
                        FilterChip(
                            selected = options.targetCourseId == slot.courseId,
                            onClick = { onUpdateOptions(options.copy(targetCourseId = slot.courseId)) },
                            label = { Text(slot.label.substringBefore(" (")) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioCyanContainer,
                                selectedLabelColor = StudioCyan
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                CoopToggleRow("Inject Levels & Collision", "Writes Big-Endian SM64 script & collision bank.", options.injectLevelsAndCollision) {
                    onUpdateOptions(options.copy(injectLevelsAndCollision = it))
                }
                CoopToggleRow("Inject Objects & Warps", "Includes 0x24 OBJECT & 0x26 WARP_NODE commands.", options.injectObjectsAndWarps) {
                    onUpdateOptions(options.copy(injectObjectsAndWarps = it))
                }
                CoopToggleRow("Inject Actors & GeoLayout", "Packs GeoLayout opcodes & animation tables.", options.injectActorsAndGeo) {
                    onUpdateOptions(options.copy(injectActorsAndGeo = it))
                }
                CoopToggleRow("Patch Header Title", "Updates 20-byte internal title at 0x20..0x33.", options.applyCustomHeaderTitle) {
                    onUpdateOptions(options.copy(applyCustomHeaderTitle = it))
                }
                CoopToggleRow("Recalculate CIC-6102 CRC", "Updates CRC1/CRC2 over 0x001000..0x101000.", options.recalculateCic6102Crc) {
                    onUpdateOptions(options.copy(recalculateCic6102Crc = it))
                }

                Button(
                    onClick = onBuildRom,
                    enabled = canBuild,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("coop2z64_build_button")
                ) {
                    if (isBuilding) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF031A29))
                        Spacer(Modifier.width(8.dp))
                        Text("Building .z64 ROM...")
                    } else {
                        Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (buildResult == null) "Build Patched .z64 ROM" else "Rebuild Patched .z64 ROM")
                    }
                }

                if (isBuilding) {
                    LinearProgressIndicator(
                        progress = { buildProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = StudioCyan
                    )
                    Text(buildStatusText, style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                }
            }
        }
    }

    val rightPane: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (buildResult != null) {
                StudioCardPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Patched .z64 Ready", style = MaterialTheme.typography.titleLarge, color = StudioEmerald)
                            Text(
                                "${buildResult.outputFileName} · ${ModPackCodec.formatBytes(buildResult.finalSizeBytes)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = StudioTextSecondary
                            )
                        }
                        Surface(color = StudioEmerald.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                if (buildResult.crcRecalculated) "CRC FIXED" else "CRC KEPT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = StudioEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoopStatChip("Normalized", "${buildResult.sourceFormatNormalizedFrom.uppercase()}→Z64", StudioCyan, Modifier.weight(1f))
                        CoopStatChip("Bank @", buildResult.bankDirectoryOffsetHex, StudioAmber, Modifier.weight(1f))
                        CoopStatChip("Blocks", "${buildResult.manifestEntries.size}", StudioEmerald, Modifier.weight(1f))
                    }

                    Text(
                        "Title: '${buildResult.patchedTitle}'\nCRC1: ${buildResult.oldCrc1Hex} → ${buildResult.newCrc1Hex}\nCRC2: ${buildResult.oldCrc2Hex} → ${buildResult.newCrc2Hex}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = StudioTextPrimary
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onExportBundle,
                            colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = Color(0xFF022419)),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("coop2z64_export_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export .z64 + Report", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onExportReportOnly,
                            modifier = Modifier.height(48.dp).testTag("coop2z64_export_report_button")
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Report", maxLines = 1)
                        }
                    }

                    Text("CFZX Extended Bank Manifest", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                    buildResult.manifestEntries.forEach { e ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(StudioObsidian, RoundedCornerShape(8.dp))
                                .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "[${e.kind}] ${e.label}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = StudioTextPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${e.offsetHex} · ${ModPackCodec.formatBytes(e.sizeBytes)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = StudioAmber
                            )
                        }
                    }
                }
            }

            if (selectedSource == null) {
                StudioCardPanel {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(24.dp))
                        Text("CoopDX Mod → .z64 ROM Builder", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                    }
                    Text(
                        "Supply any CoopDX mod (Active Mod Maker, saved CoopForge project, ZIP archive, or folder) plus your own Super Mario 64 base ROM. CoopForge verifies the SM64 header, normalizes .v64/.n64 byte order to Big-Endian .z64, appends your encoded levels/collision/actors safely above the vanilla 8 MB region, updates the CIC-6102 checksums, and outputs a full conversion report.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                    Surface(
                        color = StudioAmber.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, StudioAmber.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    ) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                            Text(
                                "Legal & Compatibility Notice: Base SM64 engine binaries are never included. Static courses, collision, objects, warps, and geo layouts inject cleanly into the extended bank, while dynamic CoopDX Lua APIs (networking, DJUI menus, runtime hooks) are logged transparently in conversion_report.txt.",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextPrimary
                            )
                        }
                    }
                }
            } else {
                StudioCardPanel {
                    Text(selectedSource.displayName, style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary)
                    Text("${selectedSource.sourceKind.label} · ${selectedSource.sourceLabel}", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                    Text(selectedSource.description, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoopStatChip("Lua", "${selectedSource.luaFileCount}", StudioCyan, Modifier.weight(1f))
                        CoopStatChip("Levels", "${selectedSource.levelCount}", StudioEmerald, Modifier.weight(1f))
                        CoopStatChip("Actors", "${selectedSource.actorCount}", StudioAmber, Modifier.weight(1f))
                        CoopStatChip("Assets", "${selectedSource.assetFileCount}", StudioCyan, Modifier.weight(1f))
                    }
                }

                val nativeFindings = selectedSource.findings.filter { it.nativeInjected }
                val luaOnlyFindings = selectedSource.findings.filter { !it.nativeInjected }

                StudioCardPanel {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(18.dp))
                        Text("Natively Embedded Into ROM", style = MaterialTheme.typography.titleSmall, color = StudioEmerald)
                    }
                    if (nativeFindings.isEmpty()) {
                        Text(
                            "No attached geometry/level data yet — metadata and source reference snapshot will still be embedded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextSecondary
                        )
                    } else {
                        nativeFindings.forEach { f ->
                            Text("• ${f.category}: ${f.detail}", style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
                        }
                    }
                }

                StudioCardPanel {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                        Text("CoopDX Lua-Only Warnings", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                    }
                    if (luaOnlyFindings.isEmpty()) {
                        Text(
                            "No CoopDX-exclusive runtime Lua hooks detected in this source.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextSecondary
                        )
                    } else {
                        luaOnlyFindings.forEach { f ->
                            Text("• ${f.category}: ${f.detail}", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                        }
                    }
                }
            }
        }
    }

    if (isHorizontal) {
        Row(
            modifier = modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            leftPane(Modifier.weight(0.46f).fillMaxHeight())
            rightPane(Modifier.weight(0.54f).fillMaxHeight())
        }
    } else {
        Column(
            modifier = modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            leftPane(Modifier.fillMaxWidth())
            rightPane(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun CoopToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = StudioTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun CoopStatChip(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(StudioObsidian, RoundedCornerShape(10.dp))
            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary, maxLines = 1)
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
