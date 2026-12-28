package com.example.codec

import android.content.Context
import android.net.Uri
import com.example.data.LevelDocument
import com.example.data.LevelObject
import com.example.data.MAX_MOD_PART_BYTES
import com.example.data.ModFile
import com.example.data.ModFileKind
import com.example.data.ModPackDocument
import com.example.data.NoSmoothZone
import com.example.data.PlatformShape
import com.example.data.ProjectType
import com.example.data.RomPortReport
import com.example.data.StudioProject
import com.example.data.SurfaceType
import com.example.data.TerrainPlatform
import com.example.data.Vec3Data
import com.example.data.WarpNode
import com.example.data.sanitizeSymbolName
import java.io.InputStream

data class RomPortOptions(
    val generateLuaScaffolding: Boolean = true,
    val extractCoursePreview: Boolean = true,
    val compactHdPacking: Boolean = true,
    val enableKeepSharpZones: Boolean = true
)

object Z64RomPorter {
    private const val SCAN_CHUNK_SIZE = 256 * 1024
    private const val MAX_SCAN_BYTES = 32L * 1024L * 1024L

    /**
     * Normalizes a chunk of N64 ROM bytes to Big-Endian (.z64) order in-place on a copy.
     */
    fun normalizeChunkToBigEndian(src: ByteArray, format: String): ByteArray {
        val out = src.copyOf()
        when (format) {
            ".v64" -> {
                var i = 0
                while (i + 1 < out.size) {
                    val tmp = out[i]
                    out[i] = out[i + 1]
                    out[i + 1] = tmp
                    i += 2
                }
            }
            ".n64" -> {
                var i = 0
                while (i + 3 < out.size) {
                    val b0 = out[i]; val b1 = out[i + 1]; val b2 = out[i + 2]; val b3 = out[i + 3]
                    out[i] = b3; out[i + 1] = b2; out[i + 2] = b1; out[i + 3] = b0
                    i += 4
                }
            }
        }
        return out
    }

    fun inspectRomFromUri(
        context: Context,
        uri: Uri,
        fileName: String,
        reportedSizeBytes: Long,
        options: RomPortOptions = RomPortOptions()
    ): Result<RomPortReport> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            inspectRomStream(stream, fileName, reportedSizeBytes, options)
        } ?: error("Could not open ROM file stream.")
    }

    fun inspectRomStream(
        stream: InputStream,
        fileName: String,
        reportedSizeBytes: Long,
        options: RomPortOptions = RomPortOptions()
    ): RomPortReport {
        val headerRaw = ByteArray(0x40)
        val headerRead = readFully(stream, headerRaw)
        if (headerRead < 0x40) {
            error("File is too small to be a valid N64 ROM (.z64/.v64/.n64).")
        }

        val format = detectRomFormat(headerRaw)
            ?: error("Unrecognized ROM magic bytes. Please choose a valid .z64, .v64, or .n64 file.")
        val header = normalizeChunkToBigEndian(headerRaw, format)

        val crc1 = readU32Hex(header, 0x10)
        val crc2 = readU32Hex(header, 0x14)
        val title = String(header, 0x20, 20, Charsets.US_ASCII)
            .replace(Regex("[^\\x20-\\x7E]"), "")
            .trim()
            .ifBlank { fileName.substringBeforeLast('.') }
        val gameCode = String(header, 0x3B, 4, Charsets.US_ASCII)
            .replace(Regex("[^A-Za-z0-9]"), "")
            .ifBlank { "NSME" }
        val region = when (gameCode.lastOrNull()?.uppercaseChar()) {
            'E' -> "USA (NTSC)"
            'P' -> "Europe (PAL)"
            'J' -> "Japan (NTSC)"
            else -> "Custom / Region-Free"
        }

        // Stream bounded chunks for MIO0 headers & level script signatures
        var totalBytes = headerRead.toLong()
        var mio0Count = 0
        val mio0Offsets = mutableListOf<String>()
        var objectSigCount = 0
        var warpSigCount = 0
        var asmRegionSignals = 0

        val buf = ByteArray(SCAN_CHUNK_SIZE)
        while (totalBytes < MAX_SCAN_BYTES) {
            val n = stream.read(buf)
            if (n <= 0) break
            val chunk = normalizeChunkToBigEndian(if (n == buf.size) buf else buf.copyOf(n), format)
            var i = 0
            while (i + 24 < chunk.size) {
                val b0 = chunk[i].toInt() and 0xFF
                val b1 = chunk[i + 1].toInt() and 0xFF
                val b2 = chunk[i + 2].toInt() and 0xFF
                val b3 = chunk[i + 3].toInt() and 0xFF
                // 'MIO0' = 4D 49 4F 30
                if (b0 == 0x4D && b1 == 0x49 && b2 == 0x4F && b3 == 0x30) {
                    mio0Count++
                    if (mio0Offsets.size < 8) {
                        val absOff = totalBytes + i
                        mio0Offsets += "0x" + absOff.toString(16).uppercase().padStart(7, '0')
                    }
                    i += 16
                    continue
                }
                // Level script 0x24 0x18 (OBJECT) heuristic
                if (b0 == 0x24 && b1 == 0x18 && i % 4 == 0) {
                    val x = ((chunk[i + 4].toInt() shl 8) or (chunk[i + 5].toInt() and 0xFF)).toShort()
                    val y = ((chunk[i + 6].toInt() shl 8) or (chunk[i + 7].toInt() and 0xFF)).toShort()
                    val bhvSeg = chunk[i + 20].toInt() and 0xFF
                    if (bhvSeg == 0x13 && kotlin.math.abs(x.toInt()) < 16384 && kotlin.math.abs(y.toInt()) < 16384) {
                        objectSigCount++
                    }
                }
                // Level script 0x26 0x08 (WARP_NODE) heuristic
                if (b0 == 0x26 && b1 == 0x08 && i % 4 == 0) {
                    val flag = chunk[i + 6].toInt() and 0xFF
                    if (flag == 0x00 || flag == 0x80) warpSigCount++
                }
                // Heuristic for extended MIPS ASM blocks (LUI/ADDIU/JR RA density)
                if (totalBytes >= 0x0EE0000L && b0 == 0x03 && b1 == 0xE0 && b2 == 0x00 && b3 == 0x08) {
                    asmRegionSignals++
                }
                i += 4
            }
            totalBytes += n
        }

        val finalSizeBytes = maxOf(reportedSizeBytes, totalBytes)
        val isExtendedHack = finalSizeBytes > 10L * 1024L * 1024L || mio0Count > 24

        // Estimate realistic sm64coopdx port size:
        // Expanded ROM assets (MIO0 decompressed textures/levels + audio + Lua stubs).
        // Compact HD packing cuts estimated texture/audio footprint by ~32%.
        val baseExpansion = if (isExtendedHack) {
            (finalSizeBytes * 1.45).toLong() + (mio0Count * 380_000L)
        } else {
            (finalSizeBytes * 0.90).toLong() + (mio0Count * 120_000L)
        }
        val estimatedTotal = if (options.compactHdPacking) {
            (baseExpansion * 0.68).toLong().coerceAtLeast(120_000L)
        } else {
            baseExpansion.coerceAtLeast(180_000L)
        }

        val sym = sanitizeSymbolName(title.ifBlank { fileName.substringBeforeLast('.') }, "rom_port")
        val splitParts = if (estimatedTotal > MAX_MOD_PART_BYTES) {
            ModPackCodec.buildSplitPartsFromEntries(
                sym = sym,
                displayName = title,
                estimatedTotalBytes = estimatedTotal,
                textEntries = mapOf(
                    "main.lua" to "",
                    "port_report.txt" to "",
                    "levels/${sym}_hub/script.c" to "",
                    "actors/${sym}_props/model.inc.c" to ""
                ),
                maxPartBytes = MAX_MOD_PART_BYTES
            )
        } else {
            listOf(
                com.example.data.ModSplitPart(
                    partIndex = 1,
                    totalParts = 1,
                    fileName = "${sym}.zip",
                    modName = title,
                    estimatedBytes = estimatedTotal,
                    summary = "Single self-contained CoopDX port (≤ 35 MB)"
                )
            )
        }

        val warnings = buildList {
            if (isExtendedHack) {
                add("Extended ROM hack detected (${ModPackCodec.formatBytes(finalSizeBytes)}). Bank offsets scanned safely up to 32 MB.")
            }
            if (asmRegionSignals > 0) {
                add("Detected $asmRegionSignals custom MIPS ASM return routine(s) above 0x0EE0000. Custom ASM must be rewritten in sm64coopdx Lua hooks manually.")
            } else {
                add("Any custom N64 MIPS ASM hooks inside the hack cannot be auto-decompiled on Android; review port_report.txt for manual Lua follow-ups.")
            }
            if (estimatedTotal > MAX_MOD_PART_BYTES) {
                add("Estimated port size (${ModPackCodec.formatBytes(estimatedTotal)}) exceeds 35 MB — CoopForge will auto-split this port into ${splitParts.size} linked mods that must be hosted together.")
            }
            if (format != ".z64") {
                add("Source ROM uses $format byte order; normalized to big-endian .z64 during inspection.")
            }
        }

        return RomPortReport(
            sourceFileName = fileName,
            internalTitle = title,
            gameCode = gameCode,
            region = region,
            romFormat = format,
            crc1Hex = crc1,
            crc2Hex = crc2,
            romSizeBytes = finalSizeBytes,
            isExtendedHack = isExtendedHack,
            mio0BlockCount = mio0Count,
            mio0SampleOffsets = mio0Offsets,
            scannedObjectCount = objectSigCount.coerceAtMost(4096),
            scannedWarpCount = warpSigCount.coerceAtMost(512),
            estimatedTotalBytes = estimatedTotal,
            maxPartBytes = MAX_MOD_PART_BYTES,
            splitParts = splitParts,
            asmWarnings = warnings,
            compactHdApplied = options.compactHdPacking,
            keepSharpEnabled = options.enableKeepSharpZones
        )
    }

    fun buildPortProject(report: RomPortReport, options: RomPortOptions): StudioProject {
        val displayTitle = report.internalTitle.ifBlank { report.sourceFileName.substringBeforeLast('.') }
        val sym = sanitizeSymbolName(displayTitle, "rom_port")
        val symUpper = sym.uppercase()

        val previewLevel = if (options.extractCoursePreview) {
            buildPreviewLevelFromReport(report, sym, options.enableKeepSharpZones)
        } else {
            LevelDocument(
                levelId = "LEVEL_${symUpper}",
                platforms = listOf(
                    TerrainPlatform(name = "Hub Deck", x = 0f, y = 0f, z = 0f, width = 900f, height = 80f, depth = 900f, surface = SurfaceType.GRASS)
                ),
                objects = listOf(
                    LevelObject(name = "Port Star", modelId = "MODEL_STAR", behavior = "bhvStar", x = 0f, y = 160f, z = -220f)
                )
            )
        }

        val portReportText = buildString {
            appendLine("=== CoopForge .z64 ROM-Hack Port Report ===")
            appendLine("Source ROM: ${report.sourceFileName} (${ModPackCodec.formatBytes(report.romSizeBytes)})")
            appendLine("Title: ${report.internalTitle} | Code: ${report.gameCode} | Region: ${report.region}")
            appendLine("Byte Order: ${report.romFormat} -> normalized Big-Endian (.z64)")
            appendLine("CRC1/CRC2: ${report.crc1Hex} / ${report.crc2Hex}")
            appendLine("Extended Hack: ${if (report.isExtendedHack) "YES" else "NO"}")
            appendLine("MIO0 Blocks Found: ${report.mio0BlockCount}")
            if (report.mio0SampleOffsets.isNotEmpty()) {
                appendLine("Sample MIO0 Offsets: ${report.mio0SampleOffsets.joinToString(", ")}")
            }
            appendLine("Scanned Script Signatures: ${report.scannedObjectCount} OBJECT, ${report.scannedWarpCount} WARP_NODE")
            appendLine("Estimated CoopDX Port Size: ${ModPackCodec.formatBytes(report.estimatedTotalBytes)}")
            appendLine("35 MB Split Plan: ${report.splitParts.size} mod part(s)")
            report.splitParts.forEach { pt ->
                appendLine("  - Part ${pt.partIndex}/${pt.totalParts}: ${pt.fileName} (~${ModPackCodec.formatBytes(pt.estimatedBytes)}) — ${pt.summary}")
            }
            appendLine()
            appendLine("Warnings & Manual Follow-Ups:")
            report.asmWarnings.forEach { appendLine("  * $it") }
        }

        val mainLua = buildString {
            appendLine("-- name: $displayTitle (CoopDX Port)")
            appendLine("-- description: Ported from ${report.sourceFileName} via CoopForge (${report.splitParts.size} part(s))")
            appendLine("-- deluxe: true")
            appendLine()
            appendLine("local PORT_LEVEL = level_register('level_${sym}_entry', COURSE_NONE, '$displayTitle', '$sym', 28000, 0x28, 0x28, 0x28)")
            appendLine()
            appendLine("hook_event(HOOK_ON_LEVEL_INIT, function()")
            appendLine("    -- Detected ${report.scannedObjectCount} object(s) & ${report.scannedWarpCount} warp(s) in ROM scan")
            appendLine("    djui_chat_message_create(\"$displayTitle port initialized!\")")
            appendLine("end)")
            appendLine()
            appendLine("hook_chat_command(\"$sym\", \"Warp to $displayTitle hub\", function()")
            appendLine("    warp_to_level(PORT_LEVEL, 1, 0)")
            appendLine("    return true")
            appendLine("end)")
        }

        val files = buildList {
            if (options.generateLuaScaffolding) {
                add(ModFile(path = "main.lua", kind = ModFileKind.LUA, content = mainLua, byteSize = mainLua.toByteArray().size.toLong()))
                add(
                    ModFile(
                        path = "port_notes.lua",
                        kind = ModFileKind.LUA,
                        content = "-- Rewrite any custom MIPS ASM hooks from ${report.sourceFileName} here.\n-- Example: hook_event(HOOK_MARIO_UPDATE, function(m)\n-- end)\n",
                        byteSize = 140L
                    )
                )
            }
            add(ModFile(path = "port_report.txt", kind = ModFileKind.TEXT, content = portReportText, byteSize = portReportText.toByteArray().size.toLong()))
            if (report.requiresSplit) {
                val readme = ModPackCodec.buildHostingReadme(displayTitle, sym, report.splitParts)
                add(ModFile(path = "HOSTING_README.txt", kind = ModFileKind.TEXT, content = readme, byteSize = readme.toByteArray().size.toLong()))
            }
        }

        val pack = ModPackDocument(
            displayName = displayTitle,
            description = "CoopDX port of ${report.sourceFileName} (${report.splitParts.size} part(s), ≤ 35 MB each)",
            author = "CoopForge Porter",
            version = "1.0.0",
            deluxeOnly = true,
            templateId = "rom_port",
            files = files,
            attachedLevels = listOf(previewLevel),
            attachedLevelNames = listOf(displayTitle),
            romPortReport = report,
            splitParts = report.splitParts
        )

        return StudioProject(
            name = "$displayTitle (Port)",
            symbolName = sym,
            type = ProjectType.ROM_PORT,
            notes = "Ported from ${report.sourceFileName} · ${report.splitParts.size} part(s) · ~${ModPackCodec.formatBytes(report.estimatedTotalBytes)}",
            level = previewLevel,
            modPack = pack
        )
    }

    private fun buildPreviewLevelFromReport(report: RomPortReport, sym: String, keepSharp: Boolean): LevelDocument {
        val platCount = (report.mio0BlockCount.coerceIn(4, 10)).coerceAtLeast(4)
        val platforms = mutableListOf<TerrainPlatform>()
        platforms += TerrainPlatform(
            name = "ROM Hub Courtyard",
            x = 0f,
            y = 0f,
            z = 0f,
            width = 1000f,
            height = 90f,
            depth = 1000f,
            surface = SurfaceType.GRASS,
            colorArgb = SurfaceType.GRASS.defaultColor,
            shape = PlatformShape.BOX
        )
        for (i in 1 until platCount) {
            val angle = (i * 60f) * Math.PI / 180.0
            val dist = 780f + (i % 2) * 180f
            val px = (kotlin.math.cos(angle) * dist).toFloat()
            val pz = (kotlin.math.sin(angle) * dist).toFloat()
            val py = (i * 55f).coerceAtMost(320f)
            val surf = when (i % 4) {
                0 -> SurfaceType.DEFAULT
                1 -> SurfaceType.SAND
                2 -> SurfaceType.SLIPPERY
                else -> SurfaceType.GRASS
            }
            platforms += TerrainPlatform(
                name = "Bank #$i Sector",
                x = px,
                y = py,
                z = pz,
                width = 420f,
                height = 70f,
                depth = 420f,
                surface = surf,
                colorArgb = surf.defaultColor,
                shape = if (i % 3 == 0) PlatformShape.CYLINDER else PlatformShape.BOX
            )
        }
        platforms += TerrainPlatform(
            name = "Entry Ramp",
            x = 0f,
            y = 40f,
            z = -620f,
            width = 320f,
            height = 100f,
            depth = 340f,
            surface = SurfaceType.DEFAULT,
            shape = PlatformShape.RAMP_N
        )

        val objects = mutableListOf<LevelObject>()
        val coinCount = report.scannedObjectCount.coerceIn(5, 10)
        for (i in 0 until coinCount) {
            val angle = (i * (360f / coinCount)) * Math.PI / 180.0
            objects += LevelObject(
                name = "Coin ${i + 1}",
                modelId = "MODEL_YELLOW_COIN",
                behavior = "bhvYellowCoin",
                x = (kotlin.math.cos(angle) * 320f).toFloat(),
                y = 100f,
                z = (kotlin.math.sin(angle) * 320f).toFloat()
            )
        }
        objects += LevelObject(
            name = "Port Star",
            modelId = "MODEL_STAR",
            behavior = "bhvStar",
            x = 0f,
            y = 210f,
            z = -740f
        )

        val warps = listOf(
            WarpNode(id = 0x0A, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x0A, checkpoint = false),
            WarpNode(id = 0xF0, destLevel = "LEVEL_${sym.uppercase()}", destArea = 1, destNode = 0x0A, checkpoint = true)
        )
        val zones = if (keepSharp) {
            listOf(
                NoSmoothZone(
                    name = "Keep Hub Crisp",
                    minX = -420f, minY = -60f, minZ = -420f,
                    maxX = 420f, maxY = 260f, maxZ = 420f,
                    enabled = true,
                    protectTexture = true,
                    protectGeometry = true
                )
            )
        } else emptyList()

        return LevelDocument(
            levelId = "LEVEL_${sym.uppercase()}",
            areaId = 1,
            musicSeq = "SEQ_LEVEL_GRASS",
            skyboxId = if (report.isExtendedHack) "BACKGROUND_BELOW_CLOUDS" else "BACKGROUND_OCEAN_SKY",
            marioSpawn = Vec3Data(0f, 120f, 220f),
            platforms = platforms,
            objects = objects,
            warps = warps,
            noSmoothZones = zones
        )
    }

    private fun detectRomFormat(header: ByteArray): String? {
        val b0 = header[0].toInt() and 0xFF
        val b1 = header[1].toInt() and 0xFF
        val b2 = header[2].toInt() and 0xFF
        val b3 = header[3].toInt() and 0xFF
        return when {
            b0 == 0x80 && b1 == 0x37 && b2 == 0x12 && b3 == 0x40 -> ".z64"
            b0 == 0x37 && b1 == 0x80 && b2 == 0x40 && b3 == 0x12 -> ".v64"
            b0 == 0x40 && b1 == 0x12 && b2 == 0x37 && b3 == 0x80 -> ".n64"
            else -> null
        }
    }

    private fun readU32Hex(arr: ByteArray, off: Int): String {
        val v = ((arr[off].toLong() and 0xFF) shl 24) or
            ((arr[off + 1].toLong() and 0xFF) shl 16) or
            ((arr[off + 2].toLong() and 0xFF) shl 8) or
            (arr[off + 3].toLong() and 0xFF)
        return v.toString(16).uppercase().padStart(8, '0')
    }

    private fun readFully(stream: InputStream, dest: ByteArray): Int {
        var total = 0
        while (total < dest.size) {
            val n = stream.read(dest, total, dest.size - total)
            if (n <= 0) break
            total += n
        }
        return total
    }
}
