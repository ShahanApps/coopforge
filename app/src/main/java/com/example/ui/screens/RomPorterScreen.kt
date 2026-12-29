package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.unit.dp
import com.example.codec.CoopModSourceSummary
import com.example.codec.CoopToZ64BuildResult
import com.example.codec.CoopToZ64Options
import com.example.codec.ModPackCodec
import com.example.codec.ModSourceKind
import com.example.codec.PortDirection
import com.example.codec.RomPortOptions
import com.example.codec.VerifiedBaseRom
import com.example.data.MAX_MOD_PART_BYTES
import com.example.data.RomPortReport
import com.example.data.StudioProject
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioSlate
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun RomPorterScreen(
    direction: PortDirection,
    onDirectionChange: (PortDirection) -> Unit,
    report: RomPortReport?,
    builtProject: StudioProject?,
    options: RomPortOptions,
    isScanning: Boolean,
    errorMessage: String?,
    isHorizontal: Boolean,
    onPickRom: () -> Unit,
    onUpdateOptions: (RomPortOptions) -> Unit,
    onBuildPortProject: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenInModMaker: () -> Unit,
    onExportZip: (bundleOuterZip: Boolean) -> Unit,
    // CoopDX -> .z64 props
    activeMod: StudioProject?,
    savedProjects: List<StudioProject>,
    coopModSource: CoopModSourceSummary?,
    coopBaseRom: VerifiedBaseRom?,
    coopOptions: CoopToZ64Options,
    coopModLoading: Boolean,
    coopBaseRomVerifying: Boolean,
    coopBuilding: Boolean,
    coopBuildProgress: Float,
    coopBuildStatusText: String,
    coopErrorMessage: String?,
    coopBuildResult: CoopToZ64BuildResult?,
    onSelectCoopProjectSource: (StudioProject, ModSourceKind, String) -> Unit,
    onPickCoopModZip: () -> Unit,
    onPickCoopModFolder: () -> Unit,
    onPickBaseSm64Rom: () -> Unit,
    onUpdateCoopOptions: (CoopToZ64Options) -> Unit,
    onBuildCoopToZ64: () -> Unit,
    onExportCoopToZ64Bundle: () -> Unit,
    onExportCoopToZ64ReportOnly: () -> Unit,
    modifier: Modifier = Modifier
) {
    val leftPane: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StudioCardPanel {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(26.dp))
                    Column {
                        Text(".z64 ROM-Hack Porter", style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary)
                        Text("Inspect .z64/.v64/.n64 → CoopDX Lua mod (auto-splits > 35 MB)", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                    }
                }
                Button(
                    onClick = onPickRom,
                    enabled = !isScanning,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("romporter_pick_button")
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color(0xFF281400), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Scanning ROM...")
                    } else {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (report == null) "Select .z64 / .v64 / .n64 ROM" else "Pick Different ROM")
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

            StudioCardPanel {
                Text("Porting Options", style = MaterialTheme.typography.titleMedium, color = StudioCyan)
                PorterToggleRow("Generate Lua Scaffolding", "Creates main.lua, chat warp & hook stubs.", options.generateLuaScaffolding) {
                    onUpdateOptions(options.copy(generateLuaScaffolding = it))
                }
                PorterToggleRow("Extract Course Preview", "Builds playable 3D level preview from scan.", options.extractCoursePreview) {
                    onUpdateOptions(options.copy(extractCoursePreview = it))
                }
                PorterToggleRow("Compact HD Packing", "Reduces estimated texture/audio footprint ~32%.", options.compactHdPacking) {
                    onUpdateOptions(options.copy(compactHdPacking = it))
                }
                PorterToggleRow("Keep-Sharp Zones", "Protects crisp edges in generated preview stages.", options.enableKeepSharpZones) {
                    onUpdateOptions(options.copy(enableKeepSharpZones = it))
                }
            }

            if (report != null) {
                StudioCardPanel {
                    Button(
                        onClick = onBuildPortProject,
                        colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("romporter_build_button")
                    ) {
                        Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (builtProject == null) "Build Editable Port Project" else "Rebuild Port Project")
                    }
                    if (builtProject != null) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenPreview,
                                colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = Color(0xFF022419)),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("romporter_preview_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Preview")
                            }
                            OutlinedButton(
                                onClick = onOpenInModMaker,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("romporter_open_modmaker_button")
                            ) {
                                Icon(Icons.Rounded.Extension, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Mod Maker", maxLines = 1)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onExportZip(true) },
                                colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("romporter_export_bundle_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (report.requiresSplit) "Export Bundle ZIP" else "Export CoopDX ZIP", maxLines = 1)
                            }
                            if (report.requiresSplit) {
                                OutlinedButton(
                                    onClick = { onExportZip(false) },
                                    modifier = Modifier.height(48.dp).testTag("romporter_export_parts_button")
                                ) {
                                    Text("${report.splitParts.size} Parts", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val rightPane: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (report == null) {
                StudioCardPanel {
                    Text("No ROM Loaded Yet", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                    Text(
                        "Pick a local .z64, .v64, or .n64 ROM hack. CoopForge inspects its header, normalizes byte order, scans MIO0 blocks and level script commands, flags custom MIPS ASM routines, and automatically plans a multi-part split if the port exceeds 35 MB.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                    Surface(
                        color = StudioAmber.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, StudioAmber.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    ) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                            Text(
                                "35 MB Co-Hosting Guarantee: Any port larger than 35 MB automatically splits into linked sub-mods (<sym>_part1_core.zip, <sym>_part2_assets.zip, …) with runtime Lua dependency checks and a HOSTING_README.txt guide.",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextPrimary
                            )
                        }
                    }
                }
            } else {
                StudioCardPanel {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(report.internalTitle, style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary)
                            Text("${report.sourceFileName} · ${report.region} (${report.gameCode})", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                        }
                        Surface(
                            color = if (report.isExtendedHack) StudioAmber.copy(alpha = 0.2f) else StudioCyan.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                if (report.isExtendedHack) "EXTENDED HACK" else "STANDARD ROM",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (report.isExtendedHack) StudioAmber else StudioCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatMiniCard("Size", ModPackCodec.formatBytes(report.romSizeBytes), StudioCyan, Modifier.weight(1f))
                        StatMiniCard("Format", report.romFormat.uppercase(), StudioAmber, Modifier.weight(1f))
                        StatMiniCard("MIO0", "${report.mio0BlockCount}", StudioEmerald, Modifier.weight(1f))
                        StatMiniCard("Objs", "${report.scannedObjectCount}", StudioCyan, Modifier.weight(1f))
                    }
                    Text(
                        "CRC1: ${report.crc1Hex}  ·  CRC2: ${report.crc2Hex}  ·  WARPs: ${report.scannedWarpCount}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = StudioTextSecondary
                    )
                    if (report.mio0SampleOffsets.isNotEmpty()) {
                        Text(
                            "Sample MIO0 offsets: ${report.mio0SampleOffsets.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = StudioEmerald
                        )
                    }
                }

                // 35 MB Sizing & Split Plan Card
                StudioCardPanel {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Size & 35 MB Split Plan", style = MaterialTheme.typography.titleMedium, color = if (report.requiresSplit) StudioAmber else StudioEmerald)
                        Surface(
                            color = if (report.requiresSplit) StudioAmber.copy(alpha = 0.2f) else StudioEmerald.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                if (report.requiresSplit) "${report.splitParts.size} LINKED PARTS" else "SINGLE MOD",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (report.requiresSplit) StudioAmber else StudioEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        "Estimated CoopDX port size: ${ModPackCodec.formatBytes(report.estimatedTotalBytes)} (cap: ${ModPackCodec.formatBytes(MAX_MOD_PART_BYTES)} per mod)",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                    report.splitParts.forEach { pt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(StudioObsidian, RoundedCornerShape(8.dp))
                                .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pt.fileName, style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace), color = StudioTextPrimary)
                                Text(pt.summary, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                            }
                            Text(ModPackCodec.formatBytes(pt.estimatedBytes), style = MaterialTheme.typography.labelSmall, color = if (report.requiresSplit) StudioAmber else StudioEmerald)
                        }
                    }
                    if (report.requiresSplit) {
                        Text(
                            "All ${report.splitParts.size} parts must be hosted together in sm64coopdx. Each generated main.lua automatically warns the host if any companion part is missing.",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioAmber
                        )
                    }
                }

                // Honest Warnings Card
                StudioCardPanel {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                        Text("Porting Notes & Warnings", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                    }
                    report.asmWarnings.forEach { w ->
                        Text("• $w", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                    }
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // 2-Way Port Direction Header
        Surface(
            color = StudioSlate,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, StudioBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Rounded.SwapHoriz,
                    contentDescription = null,
                    tint = if (direction == PortDirection.COOPDX_TO_Z64) StudioCyan else StudioAmber,
                    modifier = Modifier.size(20.dp)
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    PortDirection.entries.forEachIndexed { idx, dir ->
                        val active = direction == dir
                        SegmentedButton(
                            selected = active,
                            onClick = { onDirectionChange(dir) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = PortDirection.entries.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = if (dir == PortDirection.COOPDX_TO_Z64) StudioCyanContainer else StudioAmber.copy(alpha = 0.22f),
                                activeContentColor = if (dir == PortDirection.COOPDX_TO_Z64) StudioCyan else StudioAmber,
                                inactiveContainerColor = StudioObsidian,
                                inactiveContentColor = StudioTextSecondary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag(
                                if (dir == PortDirection.ROM_TO_COOPDX) "port_dir_rom_to_coop" else "port_dir_coop_to_z64"
                            )
                        ) {
                            Text(dir.label, maxLines = 1, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = direction,
            label = "port_direction_switch",
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { activeDir ->
            if (activeDir == PortDirection.COOPDX_TO_Z64) {
                CoopToZ64Panel(
                    activeMod = activeMod,
                    savedProjects = savedProjects,
                    selectedSource = coopModSource,
                    baseRom = coopBaseRom,
                    options = coopOptions,
                    isModLoading = coopModLoading,
                    isBaseRomVerifying = coopBaseRomVerifying,
                    isBuilding = coopBuilding,
                    buildProgress = coopBuildProgress,
                    buildStatusText = coopBuildStatusText,
                    errorMessage = coopErrorMessage,
                    buildResult = coopBuildResult,
                    isHorizontal = isHorizontal,
                    onSelectProjectSource = onSelectCoopProjectSource,
                    onPickModZip = onPickCoopModZip,
                    onPickModFolder = onPickCoopModFolder,
                    onPickBaseRom = onPickBaseSm64Rom,
                    onUpdateOptions = onUpdateCoopOptions,
                    onBuildRom = onBuildCoopToZ64,
                    onExportBundle = onExportCoopToZ64Bundle,
                    onExportReportOnly = onExportCoopToZ64ReportOnly,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                if (isHorizontal) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        leftPane(Modifier.weight(0.44f).fillMaxHeight())
                        rightPane(Modifier.weight(0.56f).fillMaxHeight())
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        leftPane(Modifier.fillMaxWidth())
                        rightPane(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun PorterToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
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
private fun StatMiniCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(StudioObsidian, RoundedCornerShape(10.dp))
            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = accent)
    }
}
