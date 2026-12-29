package com.example.codec

import android.content.Context
import android.net.Uri
import com.example.data.ModFileKind
import com.example.data.ModPackDocument
import com.example.data.ProjectType
import com.example.data.StudioProject
import com.example.data.sanitizeSymbolName
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.json.JSONArray
import org.json.JSONObject

enum class PortDirection(val label: String) {
    ROM_TO_COOPDX("ROM → CoopDX"),
    COOPDX_TO_Z64("CoopDX → .z64")
}

enum class ModSourceKind(val label: String) {
    ACTIVE_MOD_MAKER("Active Mod"),
    SAVED_PROJECT("Saved Project"),
    EXTERNAL_ZIP("ZIP Archive"),
    EXTERNAL_FOLDER("Mod Folder")
}

enum class TargetRomSizeMb(val mb: Int, val bytes: Long, val label: String) {
    MB_16(16, 16L * 1024L * 1024L, "16 MB"),
    MB_24(24, 24L * 1024L * 1024L, "24 MB"),
    MB_32(32, 32L * 1024L * 1024L, "32 MB")
}

data class Sm64CourseSlot(val courseId: Int, val label: String)

val SM64_COURSE_SLOTS = listOf(
    Sm64CourseSlot(9, "BOB (Bob-omb Battlefield)"),
    Sm64CourseSlot(24, "WF (Whomp's Fortress)"),
    Sm64CourseSlot(12, "JRB (Jolly Roger Bay)"),
    Sm64CourseSlot(5, "CCM (Cool, Cool Mountain)"),
    Sm64CourseSlot(4, "BBH (Big Boo's Haunt)"),
    Sm64CourseSlot(7, "HMC (Hazy Maze Cave)"),
    Sm64CourseSlot(22, "LLL (Lethal Lava Land)"),
    Sm64CourseSlot(8, "SSL (Shifting Sand Land)"),
    Sm64CourseSlot(16, "CASTLE (Castle Grounds)"),
    Sm64CourseSlot(6, "CASTLE_INSIDE (Hub)")
)

data class VerifiedBaseRom(
    val uri: Uri,
    val fileName: String,
    val reportedSizeBytes: Long,
    val romFormat: String,
    val internalTitle: String,
    val gameCode: String,
    val region: String,
    val crc1Hex: String,
    val crc2Hex: String,
    val isValidSm64: Boolean,
    val validationMessage: String
)

data class LuaCompatibilityFinding(
    val category: String,
    val detail: String,
    val nativeInjected: Boolean
)

data class CoopModSourceSummary(
    val project: StudioProject,
    val sourceKind: ModSourceKind,
    val sourceLabel: String,
    val displayName: String,
    val description: String,
    val luaFileCount: Int,
    val cFileCount: Int,
    val assetFileCount: Int,
    val levelCount: Int,
    val actorCount: Int,
    val detectedLevelRegistrations: List<String>,
    val detectedActions: List<String>,
    val detectedHooks: List<String>,
    val detectedChatCommands: List<String>,
    val findings: List<LuaCompatibilityFinding>
)

data class CoopToZ64Options(
    val targetSize: TargetRomSizeMb = TargetRomSizeMb.MB_16,
    val customHeaderTitle: String = "",
    val targetCourseId: Int = 9,
    val injectLevelsAndCollision: Boolean = true,
    val injectObjectsAndWarps: Boolean = true,
    val injectActorsAndGeo: Boolean = true,
    val applyCustomHeaderTitle: Boolean = true,
    val recalculateCic6102Crc: Boolean = true
)

data class BankEntryManifest(
    val label: String,
    val kind: String,
    val offsetHex: String,
    val sizeBytes: Long
)

data class CoopToZ64BuildResult(
    val outputCacheFilePath: String,
    val outputFileName: String,
    val reportFileName: String,
    val finalSizeBytes: Long,
    val sourceFormatNormalizedFrom: String,
    val patchedTitle: String,
    val oldCrc1Hex: String,
    val oldCrc2Hex: String,
    val newCrc1Hex: String,
    val newCrc2Hex: String,
    val crcRecalculated: Boolean,
    val bankDirectoryOffsetHex: String,
    val manifestEntries: List<BankEntryManifest>,
    val injectedItems: List<String>,
    val luaOnlyWarnings: List<String>,
    val reportText: String
)

object CoopToZ64Porter {
    private const val STREAM_BUFFER_SIZE = 64 * 1024
    private const val MIN_SM64_ROM_BYTES = 8L * 1024L * 1024L
    private const val MAX_ROM_LIMIT_BYTES = 64L * 1024L * 1024L
    private const val ONE_MB = 1024L * 1024L
    private const val CIC_6102_SEED = 0xF8CA4DDBu
    private const val CHECKSUM_START = 0x001000L
    private const val CHECKSUM_LENGTH = 0x00100000L // 1 MB
    private const val EXT_BANK_MAGIC = "CFZX"
    private const val CACHE_DIR_NAME = "coop_to_z64_exports"

    private val KNOWN_SM64_TITLES = listOf("SUPER MARIO 64", "SUPERMARIO64", "SM64")

    fun verifyBaseRomFromUri(
        context: Context,
        uri: Uri,
        fileName: String,
        reportedSizeBytes: Long
    ): Result<VerifiedBaseRom> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val headerRaw = ByteArray(0x40)
            val read = readFully(stream, headerRaw)
            if (read < 0x40) {
                return@runCatching VerifiedBaseRom(
                    uri = uri,
                    fileName = fileName,
                    reportedSizeBytes = read.toLong(),
                    romFormat = "UNKNOWN",
                    internalTitle = "",
                    gameCode = "",
                    region = "Unknown",
                    crc1Hex = "00000000",
                    crc2Hex = "00000000",
                    isValidSm64 = false,
                    validationMessage = "File is too small ($read bytes) to be a Super Mario 64 N64 ROM."
                )
            }

            val format = detectRomFormat(headerRaw)
            if (format == null) {
                return@runCatching VerifiedBaseRom(
                    uri = uri,
                    fileName = fileName,
                    reportedSizeBytes = reportedSizeBytes,
                    romFormat = "UNKNOWN",
                    internalTitle = "",
                    gameCode = "",
                    region = "Unknown",
                    crc1Hex = "00000000",
                    crc2Hex = "00000000",
                    isValidSm64 = false,
                    validationMessage = "Unrecognized N64 magic bytes. Select a valid .z64, .v64, or .n64 Super Mario 64 ROM."
                )
            }

            val header = Z64RomPorter.normalizeChunkToBigEndian(headerRaw, format)
            val crc1 = readU32Hex(header, 0x10)
            val crc2 = readU32Hex(header, 0x14)
            val title = String(header, 0x20, 20, Charsets.US_ASCII)
                .replace(Regex("[^\\x20-\\x7E]"), "")
                .trim()
            val gameCode = String(header, 0x3B, 4, Charsets.US_ASCII)
                .replace(Regex("[^A-Za-z0-9]"), "")
                .uppercase()
            val region = when (gameCode.lastOrNull()) {
                'E' -> "USA (NTSC)"
                'J' -> "Japan (NTSC)"
                'P' -> "Europe (PAL)"
                'I' -> "iQue (China)"
                else -> "Custom / Region-Free"
            }

            // If SAF didn't report exact file size, count up to 8 MB threshold without buffering whole file.
            var verifiedSize = reportedSizeBytes
            if (verifiedSize <= 0L) {
                val skipBuf = ByteArray(STREAM_BUFFER_SIZE)
                var total = read.toLong()
                while (total < MIN_SM64_ROM_BYTES + 1L) {
                    val n = stream.read(skipBuf)
                    if (n <= 0) break
                    total += n.toLong()
                }
                verifiedSize = total
            }

            val sizeOk = verifiedSize >= MIN_SM64_ROM_BYTES
            val titleUpper = title.uppercase()
            val matchesSm64Title = KNOWN_SM64_TITLES.any { titleUpper.contains(it) }
            val matchesSm64Code = gameCode.startsWith("NSM")
            val isValid = sizeOk && (matchesSm64Title || matchesSm64Code)

            val reason = when {
                !sizeOk -> "ROM is only ${ModPackCodec.formatBytes(verifiedSize)}. A valid base SM64 ROM must be at least 8 MB."
                !matchesSm64Title && !matchesSm64Code ->
                    "Header title '$title' (code '$gameCode') does not match Super Mario 64 (expected 'SUPER MARIO 64' or NSM*)."
                format != ".z64" ->
                    "Verified Super Mario 64 ($region). Byte order $format will be auto-normalized to Big-Endian .z64."
                else ->
                    "Verified Big-Endian Super Mario 64 ($region) base ROM."
            }

            VerifiedBaseRom(
                uri = uri,
                fileName = fileName,
                reportedSizeBytes = verifiedSize,
                romFormat = format,
                internalTitle = title.ifBlank { "UNKNOWN" },
                gameCode = gameCode.ifBlank { "----" },
                region = region,
                crc1Hex = crc1,
                crc2Hex = crc2,
                isValidSm64 = isValid,
                validationMessage = reason
            )
        } ?: error("Unable to open selected base ROM stream.")
    }

    fun inspectModSource(
        project: StudioProject,
        sourceKind: ModSourceKind,
        sourceLabel: String
    ): CoopModSourceSummary {
        val pack = project.modPack ?: ModPackDocument(displayName = project.name)
        val displayName = pack.displayName.ifBlank { project.name }
        val description = pack.description.ifBlank { project.notes.ifBlank { "CoopDX mod source" } }
        val luaFiles = pack.files.filter { it.kind == ModFileKind.LUA }
        val cFiles = pack.files.filter { it.kind == ModFileKind.C || it.kind == ModFileKind.HEADER }
        val assetFiles = pack.files.filter { it.kind == ModFileKind.ASSET }

        val levelList = buildList {
            project.level?.let { add(it) }
            pack.attachedLevels.forEach { lvl -> if (none { it.levelId == lvl.levelId }) add(lvl) }
        }
        val actorList = buildList {
            project.actor?.let { add(it) }
            pack.attachedActors.forEach { add(it) }
        }

        val combinedLua = luaFiles.joinToString("\n") { it.content }
        val detectedLevelRegs = Regex("level_register\\s*\\([^)]*\\)")
            .findAll(combinedLua)
            .map { it.value.take(72) }
            .distinct()
            .toList()
        val detectedActions = Regex("\\bACT_[A-Z0-9_]{3,}\\b")
            .findAll(combinedLua)
            .map { it.value }
            .distinct()
            .take(12)
            .toList()
        val detectedHooks = Regex("hook_event\\s*\\(\\s*([A-Z0-9_]+)")
            .findAll(combinedLua)
            .map { it.groupValues[1] }
            .distinct()
            .toList()
        val detectedChatCmds = Regex("hook_chat_command\\s*\\(\\s*['\"]([^'\"]+)['\"]")
            .findAll(combinedLua)
            .map { "/${it.groupValues[1]}" }
            .distinct()
            .toList()

        val hasDjui = combinedLua.contains("djui_", ignoreCase = true)
        val hasSyncTable = combinedLua.contains("gPlayerSyncTable") ||
            combinedLua.contains("gGlobalSyncTable") ||
            combinedLua.contains("network_send")
        val hasCharSelect = combinedLua.contains("charSelect", ignoreCase = true) || project.type == ProjectType.CHAR_SELECT
        val hasCustomModelGet = combinedLua.contains("smlua_model_util_get_id")
        val hasLevelValues = combinedLua.contains("gLevelValues")
        val hasBehaviorHook = combinedLua.contains("hook_behavior")

        val findings = buildList {
            if (levelList.isNotEmpty()) {
                val totalPlats = levelList.sumOf { it.platforms.size }
                val totalObjs = levelList.sumOf { it.objects.size }
                val totalWarps = levelList.sumOf { it.warps.size }
                add(
                    LuaCompatibilityFinding(
                        category = "Levels & Collision",
                        detail = "${levelList.size} level(s) · $totalPlats collision platform(s), $totalObjs object(s), $totalWarps warp(s) encoded as N64 Big-Endian bank.",
                        nativeInjected = true
                    )
                )
            }
            if (actorList.isNotEmpty()) {
                val totalNodes = actorList.sumOf { it.geoNodes.size }
                val totalAnims = actorList.sumOf { it.animations.size }
                add(
                    LuaCompatibilityFinding(
                        category = "Actors & GeoLayout",
                        detail = "${actorList.size} actor(s) · $totalNodes geo node(s), $totalAnims animation clip(s) encoded into extended bank.",
                        nativeInjected = true
                    )
                )
            }
            if (cFiles.isNotEmpty()) {
                add(
                    LuaCompatibilityFinding(
                        category = "C Source & Headers",
                        detail = "${cFiles.size} C/header file(s) archived inside the CFZX reference segment.",
                        nativeInjected = true
                    )
                )
            }
            if (hasLevelValues) {
                add(
                    LuaCompatibilityFinding(
                        category = "gLevelValues Overrides",
                        detail = "Static level constant metadata captured in conversion report for SM64 decomp / ROM integration.",
                        nativeInjected = true
                    )
                )
            }
            if (detectedLevelRegs.isNotEmpty()) {
                add(
                    LuaCompatibilityFinding(
                        category = "level_register() Calls",
                        detail = "${detectedLevelRegs.size} Lua level registration(s) mapped to report metadata; dynamic course IDs require ASM/C hook on vanilla ROM.",
                        nativeInjected = false
                    )
                )
            }
            if (detectedHooks.isNotEmpty()) {
                add(
                    LuaCompatibilityFinding(
                        category = "Runtime Lua Hooks",
                        detail = "${detectedHooks.size} hook_event() callback(s) (${detectedHooks.take(4).joinToString()}) cannot run natively on N64 MIPS without rewriting in C/ASM.",
                        nativeInjected = false
                    )
                )
            }
            if (hasBehaviorHook || detectedActions.isNotEmpty()) {
                add(
                    LuaCompatibilityFinding(
                        category = "Custom Actions / Behaviors",
                        detail = "Custom Mario actions (${detectedActions.size}) / hook_behavior() need C/MIPS port for standalone .z64 execution.",
                        nativeInjected = false
                    )
                )
            }
            if (hasDjui || detectedChatCmds.isNotEmpty()) {
                add(
                    LuaCompatibilityFinding(
                        category = "DJUI & Chat Commands",
                        detail = "CoopDX UI/chat APIs (${detectedChatCmds.take(3).joinToString().ifBlank { "djui_*" }}) are CoopDX-only and skipped from N64 runtime.",
                        nativeInjected = false
                    )
                )
            }
            if (hasSyncTable) {
                add(
                    LuaCompatibilityFinding(
                        category = "Multiplayer Sync Tables",
                        detail = "gPlayerSyncTable / gGlobalSyncTable / network_send are unsupported on single-player N64 hardware.",
                        nativeInjected = false
                    )
                )
            }
            if (hasCharSelect || hasCustomModelGet) {
                add(
                    LuaCompatibilityFinding(
                        category = "Character Select / Dynamic Models",
                        detail = "Character Select menus & smlua_model_util_get_id() require CoopDX; geo payload is embedded for ROM tooling.",
                        nativeInjected = false
                    )
                )
            }
        }

        return CoopModSourceSummary(
            project = project,
            sourceKind = sourceKind,
            sourceLabel = sourceLabel,
            displayName = displayName,
            description = description,
            luaFileCount = luaFiles.size,
            cFileCount = cFiles.size,
            assetFileCount = assetFiles.size,
            levelCount = levelList.size,
            actorCount = actorList.size,
            detectedLevelRegistrations = detectedLevelRegs,
            detectedActions = detectedActions,
            detectedHooks = detectedHooks,
            detectedChatCommands = detectedChatCmds,
            findings = findings
        )
    }

    fun buildPatchedZ64(
        context: Context,
        baseRom: VerifiedBaseRom,
        source: CoopModSourceSummary,
        options: CoopToZ64Options,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): Result<CoopToZ64BuildResult> = runCatching {
        if (!baseRom.isValidSm64) {
            error("Base ROM failed Super Mario 64 verification: ${baseRom.validationMessage}")
        }

        onProgress(0.08f, "Preparing temporary .z64 workspace...")
        val cacheDir = File(context.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
        // Clean older cached builds so device cache stays small
        cacheDir.listFiles()?.filter { it.isFile && it.extension.equals("z64", ignoreCase = true) }?.forEach {
            runCatching { it.delete() }
        }

        val sym = sanitizeSymbolName(source.displayName, "coop_port")
        val outFileName = "${sym}_ported.z64"
        val reportFileName = "${sym}_conversion_report.txt"
        val tempFile = File(cacheDir, outFileName)

        // 1. Stream base ROM & auto-normalize byte order to Big-Endian (.z64)
        onProgress(0.18f, "Normalizing ${baseRom.romFormat} → Big-Endian .z64...")
        var baseBytesWritten = 0L
        context.contentResolver.openInputStream(baseRom.uri)?.use { input ->
            tempFile.outputStream().buffered(STREAM_BUFFER_SIZE).use { output ->
                val chunkBuf = ByteArray(STREAM_BUFFER_SIZE)
                var leftover = ByteArray(0)
                while (true) {
                    val read = input.read(chunkBuf)
                    if (read <= 0) break
                    val combined = if (leftover.isEmpty()) {
                        chunkBuf.copyOf(read)
                    } else {
                        leftover + chunkBuf.copyOf(read)
                    }
                    val alignedLen = (combined.size / 4) * 4
                    if (alignedLen > 0) {
                        val slice = if (alignedLen == combined.size) combined else combined.copyOf(alignedLen)
                        val normalized = Z64RomPorter.normalizeChunkToBigEndian(slice, baseRom.romFormat)
                        output.write(normalized)
                        baseBytesWritten += normalized.size.toLong()
                    }
                    leftover = if (alignedLen < combined.size) combined.copyOfRange(alignedLen, combined.size) else ByteArray(0)
                }
                if (leftover.isNotEmpty()) {
                    val padded = leftover.copyOf(((leftover.size + 3) / 4) * 4)
                    val normalized = Z64RomPorter.normalizeChunkToBigEndian(padded, baseRom.romFormat)
                    output.write(normalized)
                    baseBytesWritten += normalized.size.toLong()
                }
            }
        } ?: error("Failed to read user-supplied base ROM stream.")

        if (baseBytesWritten < MIN_SM64_ROM_BYTES) {
            tempFile.delete()
            error("Streamed base ROM was smaller than 8 MB (${ModPackCodec.formatBytes(baseBytesWritten)}).")
        }

        // 2. Encode mod payloads for extended bank injection
        onProgress(0.45f, "Encoding SM64 levels, collision & actors...")
        val bankBlocks = mutableListOf<Triple<String, String, ByteArray>>() // label, kind, bytes
        val injectedItems = mutableListOf<String>()
        val project = source.project
        val pack = project.modPack ?: ModPackDocument(displayName = source.displayName)
        val levelList = buildList {
            project.level?.let { add(it) }
            pack.attachedLevels.forEach { lvl -> if (none { it.levelId == lvl.levelId }) add(lvl) }
        }
        val actorList = buildList {
            project.actor?.let { add(it) }
            pack.attachedActors.forEach { add(it) }
        }

        val targetCourse = SM64_COURSE_SLOTS.firstOrNull { it.courseId == options.targetCourseId } ?: SM64_COURSE_SLOTS.first()
        val metadataJson = JSONObject().apply {
            put("format", EXT_BANK_MAGIC)
            put("version", 1)
            put("modName", source.displayName)
            put("symbol", sym)
            put("description", source.description)
            put("targetCourseId", targetCourse.courseId)
            put("targetCourseLabel", targetCourse.label)
            put("baseRomTitle", baseRom.internalTitle)
            put("baseRomGameCode", baseRom.gameCode)
            put("injectLevelsAndCollision", options.injectLevelsAndCollision)
            put("injectObjectsAndWarps", options.injectObjectsAndWarps)
            put("injectActorsAndGeo", options.injectActorsAndGeo)
            put("detectedHooks", JSONArray(source.detectedHooks))
            put("detectedActions", JSONArray(source.detectedActions))
            put("detectedChatCommands", JSONArray(source.detectedChatCommands))
        }.toString(2).toByteArray(Charsets.UTF_8)
        bankBlocks += Triple("mod_metadata.json", "META", metadataJson)
        injectedItems += "Extended bank metadata manifest (course slot: ${targetCourse.label})"

        if (options.injectLevelsAndCollision && levelList.isNotEmpty()) {
            levelList.forEachIndexed { idx, rawLvl ->
                val adjusted = if (options.injectObjectsAndWarps) rawLvl else rawLvl.copy(objects = emptyList(), warps = emptyList())
                val lvlProj = project.copy(
                    name = if (idx == 0) source.displayName else "${source.displayName}_lvl_${idx + 1}",
                    symbolName = if (idx == 0) sym else "${sym}_lvl_${idx + 1}",
                    type = ProjectType.LEVEL,
                    level = adjusted
                )
                val bin = Sm64Codecs.encodeLevelBinary(lvlProj, bigEndian = true, compactHd = true)
                bankBlocks += Triple("${lvlProj.symbolName}.lvl", "LEVL", bin)
                val objPart = if (options.injectObjectsAndWarps) ", ${adjusted.objects.size} objects, ${adjusted.warps.size} warps" else " (objects/warps stripped)"
                injectedItems += "Level '${adjusted.levelId}': ${adjusted.platforms.size} collision platforms$objPart"
            }
        }

        if (options.injectActorsAndGeo && actorList.isNotEmpty()) {
            actorList.forEachIndexed { idx, actor ->
                val actProj = project.copy(
                    name = if (idx == 0) source.displayName else "${source.displayName}_act_${idx + 1}",
                    symbolName = if (idx == 0) sym else "${sym}_act_${idx + 1}",
                    type = ProjectType.ACTOR,
                    actor = actor
                )
                val bin = Sm64Codecs.encodeActorBinary(actProj, bigEndian = true, compactHd = true)
                bankBlocks += Triple("${actProj.symbolName}_geo.bin", "ACTR", bin)
                injectedItems += "Actor '${actProj.symbolName}': ${actor.geoNodes.size} geo nodes, ${actor.animations.size} animations"
            }
        }

        val textEntries = ModPackCodec.collectTextEntries(project, compactHd = true)
        if (textEntries.isNotEmpty()) {
            val archiveOut = ByteArrayOutputStream()
            textEntries.forEach { (path, content) ->
                archiveOut.write("-- FILE: $path\n".toByteArray(Charsets.UTF_8))
                archiveOut.write(content.toByteArray(Charsets.UTF_8))
                archiveOut.write("\n".toByteArray(Charsets.UTF_8))
            }
            val compressedRef = Sm64Codecs.deflateCompress(archiveOut.toByteArray())
            bankBlocks += Triple("source_reference.zlib", "SRCR", compressedRef)
            injectedItems += "Compressed reference snapshot of ${textEntries.size} Lua/C source file(s)"
        }

        // 3. Calculate extended ROM alignment & bank directory layout
        onProgress(0.65f, "Injecting extended bank above vanilla 8 MB...")
        val bankStart = maxOf(MIN_SM64_ROM_BYTES, alignUp(baseBytesWritten, ONE_MB))
        val directoryHeaderSize = 16 + (bankBlocks.size * 32)
        val payloadTotal = bankBlocks.sumOf { alignUp(it.third.size.toLong(), 16L) }
        val neededEnd = bankStart + alignUp(directoryHeaderSize.toLong(), 16L) + payloadTotal
        val targetSizeBytes = maxOf(options.targetSize.bytes, alignUp(neededEnd, ONE_MB))
            .coerceAtMost(MAX_ROM_LIMIT_BYTES)

        if (neededEnd > MAX_ROM_LIMIT_BYTES) {
            tempFile.delete()
            error("Mod payload exceeds N64 maximum 64 MB ROM capacity.")
        }

        val manifestEntries = mutableListOf<BankEntryManifest>()
        val patchedTitleRaw = (options.customHeaderTitle.ifBlank { source.displayName })
            .replace(Regex("[^\\x20-\\x7E]"), "")
            .trim()
            .take(20)
            .uppercase()
            .ifBlank { baseRom.internalTitle.take(20).ifBlank { "COOPFORGE SM64" } }
        val patchedTitleBytes = patchedTitleRaw.padEnd(20, ' ').toByteArray(Charsets.US_ASCII)

        var oldCrc1 = baseRom.crc1Hex
        var oldCrc2 = baseRom.crc2Hex
        var newCrc1 = oldCrc1
        var newCrc2 = oldCrc2

        RandomAccessFile(tempFile, "rw").use { raf ->
            // Read actual pre-patch CRC from normalized file
            val crcBytes = ByteArray(8)
            raf.seek(0x10)
            raf.readFully(crcBytes)
            oldCrc1 = readU32Hex(crcBytes, 0)
            oldCrc2 = readU32Hex(crcBytes, 4)

            // Extend ROM with 0xFF filler up to aligned target size
            if (raf.length() < targetSizeBytes) {
                raf.seek(raf.length())
                val padBuf = ByteArray(STREAM_BUFFER_SIZE) { 0xFF.toByte() }
                var rem = targetSizeBytes - raf.length()
                while (rem > 0L) {
                    val step = minOf(padBuf.size.toLong(), rem).toInt()
                    raf.write(padBuf, 0, step)
                    rem -= step.toLong()
                }
            }

            // Write CFZX bank directory & aligned payloads strictly above vanilla 8 MB
            var cursor = bankStart + alignUp(directoryHeaderSize.toLong(), 16L)
            val dirBuf = ByteBuffer.allocate(directoryHeaderSize).order(ByteOrder.BIG_ENDIAN)
            dirBuf.put(EXT_BANK_MAGIC.toByteArray(Charsets.US_ASCII))
            dirBuf.putInt(1) // schema version
            dirBuf.putInt(bankBlocks.size)
            dirBuf.putInt(targetCourse.courseId)

            bankBlocks.forEach { (label, kind, data) ->
                raf.seek(cursor)
                raf.write(data)
                val paddedLen = alignUp(data.size.toLong(), 16L)
                val offHex = "0x" + cursor.toString(16).uppercase().padStart(8, '0')
                manifestEntries += BankEntryManifest(label, kind, offHex, data.size.toLong())

                dirBuf.put(kind.padEnd(4, '_').take(4).toByteArray(Charsets.US_ASCII))
                dirBuf.putInt(cursor.toInt())
                dirBuf.putInt(data.size)
                val shortLabel = label.take(20).padEnd(20, '\u0000').toByteArray(Charsets.US_ASCII)
                dirBuf.put(shortLabel)
                cursor += paddedLen
            }

            raf.seek(bankStart)
            raf.write(dirBuf.array())

            // Update 20-byte N64 internal header title at 0x20..0x33
            if (options.applyCustomHeaderTitle) {
                raf.seek(0x20)
                raf.write(patchedTitleBytes)
                injectedItems += "Patched N64 header title at 0x20: '$patchedTitleRaw'"
            }

            // 4. Recalculate authentic N64 CIC-6102 checksum (0x001000..0x101000)
            if (options.recalculateCic6102Crc) {
                onProgress(0.84f, "Recalculating N64 CIC-6102 CRC1 / CRC2...")
                val (crc1, crc2) = computeCic6102Crc(raf)
                newCrc1 = crc1.toString(16).uppercase().padStart(8, '0')
                newCrc2 = crc2.toString(16).uppercase().padStart(8, '0')
                val outCrc = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN)
                    .putInt(crc1.toInt())
                    .putInt(crc2.toInt())
                    .array()
                raf.seek(0x10)
                raf.write(outCrc)
            } else {
                newCrc1 = oldCrc1
                newCrc2 = oldCrc2
            }
        }

        val bankOffsetHex = "0x" + bankStart.toString(16).uppercase().padStart(8, '0')
        val luaOnlyWarnings = source.findings.filter { !it.nativeInjected }.map { "${it.category}: ${it.detail}" }

        val reportText = buildConversionReport(
            baseRom = baseRom,
            source = source,
            options = options,
            outFileName = outFileName,
            finalSizeBytes = targetSizeBytes,
            patchedTitle = if (options.applyCustomHeaderTitle) patchedTitleRaw else baseRom.internalTitle,
            oldCrc1 = oldCrc1,
            oldCrc2 = oldCrc2,
            newCrc1 = newCrc1,
            newCrc2 = newCrc2,
            bankOffsetHex = bankOffsetHex,
            manifestEntries = manifestEntries,
            injectedItems = injectedItems,
            luaOnlyWarnings = luaOnlyWarnings
        )

        onProgress(1f, "Ready to export .z64 + conversion report!")
        CoopToZ64BuildResult(
            outputCacheFilePath = tempFile.absolutePath,
            outputFileName = outFileName,
            reportFileName = reportFileName,
            finalSizeBytes = targetSizeBytes,
            sourceFormatNormalizedFrom = baseRom.romFormat,
            patchedTitle = if (options.applyCustomHeaderTitle) patchedTitleRaw else baseRom.internalTitle,
            oldCrc1Hex = oldCrc1,
            oldCrc2Hex = oldCrc2,
            newCrc1Hex = newCrc1,
            newCrc2Hex = newCrc2,
            crcRecalculated = options.recalculateCic6102Crc,
            bankDirectoryOffsetHex = bankOffsetHex,
            manifestEntries = manifestEntries,
            injectedItems = injectedItems,
            luaOnlyWarnings = luaOnlyWarnings,
            reportText = reportText
        )
    }

    private fun buildConversionReport(
        baseRom: VerifiedBaseRom,
        source: CoopModSourceSummary,
        options: CoopToZ64Options,
        outFileName: String,
        finalSizeBytes: Long,
        patchedTitle: String,
        oldCrc1: String,
        oldCrc2: String,
        newCrc1: String,
        newCrc2: String,
        bankOffsetHex: String,
        manifestEntries: List<BankEntryManifest>,
        injectedItems: List<String>,
        luaOnlyWarnings: List<String>
    ): String = buildString {
        appendLine("==========================================================")
        appendLine("   CoopForge: CoopDX Mod -> .z64 ROM Conversion Report")
        appendLine("==========================================================")
        appendLine()
        appendLine("Output ROM: $outFileName (${ModPackCodec.formatBytes(finalSizeBytes)})")
        appendLine("Source Mod: ${source.displayName} (${source.sourceKind.label})")
        appendLine("Source Origin: ${source.sourceLabel}")
        appendLine("Patched Header Title (0x20..0x33): $patchedTitle")
        appendLine("Target Course Slot: ${SM64_COURSE_SLOTS.firstOrNull { it.courseId == options.targetCourseId }?.label ?: options.targetCourseId}")
        appendLine()
        appendLine("--- User-Supplied Base SM64 ROM ---")
        appendLine("File: ${baseRom.fileName} (${ModPackCodec.formatBytes(baseRom.reportedSizeBytes)})")
        appendLine("Internal Title: ${baseRom.internalTitle} | Game Code: ${baseRom.gameCode}")
        appendLine("Region: ${baseRom.region}")
        appendLine("Byte Order: ${baseRom.romFormat} -> Big-Endian (.z64)")
        appendLine("Original CRC1 / CRC2: $oldCrc1 / $oldCrc2")
        appendLine("Updated  CRC1 / CRC2: $newCrc1 / $newCrc2  (${if (options.recalculateCic6102Crc) "CIC-6102 recalculated over 0x001000..0x101000" else "Unchanged"})")
        appendLine()
        appendLine("--- Extended ROM Bank Layout (CFZX v1 @ $bankOffsetHex) ---")
        appendLine("Vanilla SM64 engine/bootcode (0x00000000..0x007FFFFF) was left untouched.")
        manifestEntries.forEach { e ->
            appendLine("  [${e.kind}] ${e.offsetHex}  (${ModPackCodec.formatBytes(e.sizeBytes)})  ${e.label}")
        }
        appendLine()
        appendLine("--- Natively Injected Into ROM ---")
        if (injectedItems.isEmpty()) {
            appendLine("  (None)")
        } else {
            injectedItems.forEach { appendLine("  + $it") }
        }
        appendLine()
        appendLine("--- CoopDX Lua-Only Features Requiring Manual C/ASM Port ---")
        if (luaOnlyWarnings.isEmpty()) {
            appendLine("  (No unsupported CoopDX runtime Lua APIs detected.)")
        } else {
            luaOnlyWarnings.forEach { appendLine("  ! $it") }
        }
        if (source.detectedLevelRegistrations.isNotEmpty()) {
            appendLine()
            appendLine("Detected level_register() entries:")
            source.detectedLevelRegistrations.forEach { appendLine("  - $it") }
        }
        if (source.detectedActions.isNotEmpty()) {
            appendLine()
            appendLine("Detected custom ACT_* constants:")
            appendLine("  ${source.detectedActions.joinToString(", ")}")
        }
        if (source.detectedHooks.isNotEmpty()) {
            appendLine()
            appendLine("Detected hook_event() hooks:")
            appendLine("  ${source.detectedHooks.joinToString(", ")}")
        }
        appendLine()
        appendLine("Note: This tool requires a legally obtained user-owned Super Mario 64")
        appendLine("base ROM and never bundles copyrighted Nintendo code or assets.")
    }

    /**
     * Exact N64 CIC-6102 (NUS-CIC-6102) boot checksum calculation over 0x001000..0x101000.
     */
    fun computeCic6102Crc(raf: RandomAccessFile): Pair<UInt, UInt> {
        var t1 = CIC_6102_SEED
        var t2 = CIC_6102_SEED
        var t3 = CIC_6102_SEED
        var t4 = CIC_6102_SEED
        var t5 = CIC_6102_SEED
        var t6 = CIC_6102_SEED

        raf.seek(CHECKSUM_START)
        val buf = ByteArray(STREAM_BUFFER_SIZE)
        var remaining = CHECKSUM_LENGTH
        while (remaining > 0L) {
            val want = minOf(buf.size.toLong(), remaining).toInt()
            var got = 0
            while (got < want) {
                val n = raf.read(buf, got, want - got)
                if (n <= 0) break
                got += n
            }
            if (got <= 0) break
            var off = 0
            while (off + 3 < got) {
                val d = (((buf[off].toInt() and 0xFF) shl 24) or
                    ((buf[off + 1].toInt() and 0xFF) shl 16) or
                    ((buf[off + 2].toInt() and 0xFF) shl 8) or
                    (buf[off + 3].toInt() and 0xFF)).toUInt()
                if ((t6 + d) < t6) t4 += 1u
                t6 += d
                t3 = t3 xor d
                val r = rol(d, (d and 0x1Fu).toInt())
                t5 += r
                t2 = if (t2 > d) (t2 xor r) else (t2 xor (t6 xor d))
                t1 += t5 xor d
                off += 4
            }
            remaining -= got.toLong()
        }
        val crc1 = t6 xor t4 xor t3
        val crc2 = t5 xor t2 xor t1
        return crc1 to crc2
    }

    private fun rol(value: UInt, bits: Int): UInt {
        val s = bits and 31
        return if (s == 0) value else (value shl s) or (value shr (32 - s))
    }

    private fun alignUp(value: Long, alignment: Long): Long {
        val rem = value % alignment
        return if (rem == 0L) value else value + (alignment - rem)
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
