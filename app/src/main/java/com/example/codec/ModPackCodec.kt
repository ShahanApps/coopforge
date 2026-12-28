package com.example.codec

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.example.audio.VoiceSynthEngine
import com.example.data.ActorDocument
import com.example.data.LevelDocument
import com.example.data.MAX_MOD_PART_BYTES
import com.example.data.ModFile
import com.example.data.ModFileKind
import com.example.data.ModPackDocument
import com.example.data.ModSplitPart
import com.example.data.ProjectType
import com.example.data.StudioJson
import com.example.data.StudioProject
import com.example.data.StudioTemplates
import com.example.data.newId
import com.example.data.sanitizeSymbolName
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class ModTemplateKind(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String
) {
    CHARACTER_MOD(
        id = "character_mod",
        title = "Character Mod",
        subtitle = "Starter [CS] hero, palette, voice table & Lua hooks",
        badge = "[CS]"
    ),
    LEVEL_PACK(
        id = "level_pack",
        title = "Level Pack",
        subtitle = "Custom stage with coins, warp & level_register()",
        badge = "LVL"
    ),
    GAMEPLAY_SCRIPT(
        id = "gameplay_script",
        title = "Moveset & Script",
        subtitle = "Custom dash action, chat command & HUD counter",
        badge = "LUA"
    ),
    BLANK_MOD(
        id = "blank",
        title = "Blank Full Mod",
        subtitle = "Minimal main.lua ready for scripts, models & levels",
        badge = "MOD"
    )
}

data class ModExportArtifact(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray,
    val partIndex: Int = 1,
    val totalParts: Int = 1
)

data class ModExportPlan(
    val totalBytes: Long,
    val maxPartBytes: Long,
    val requiresSplit: Boolean,
    val parts: List<ModSplitPart>
)

data class LuaBalanceResult(
    val isBalanced: Boolean,
    val functions: Int,
    val blocks: Int,
    val ends: Int,
    val parenDelta: Int,
    val message: String
)

object ModPackCodec {
    private const val MAX_IMPORT_ENTRIES = 180
    private const val MAX_SINGLE_ENTRY_BYTES = 2 * 1024 * 1024L
    private const val MAX_TOTAL_IMPORT_BYTES = 12 * 1024 * 1024L

    fun formatBytes(bytes: Long): String = when {
        bytes >= 1024L * 1024L -> "${"%.2f".format(bytes / (1024.0 * 1024.0))} MB"
        bytes >= 1024L -> "${"%.1f".format(bytes / 1024.0)} KB"
        else -> "$bytes B"
    }

    fun checkLuaBalance(code: String): LuaBalanceResult {
        val stripped = code
            .replace(Regex("--\\[\\[[\\s\\S]*?\\]\\]"), " ")
            .replace(Regex("--.*"), " ")
            .replace(Regex("\"(\\\\.|[^\"\\\\])*\""), "\"\"")
            .replace(Regex("'(\\\\.|[^'\\\\])*'"), "''")

        val fnCount = Regex("\\bfunction\\b").findAll(stripped).count()
        val ifCount = Regex("\\bif\\b").findAll(stripped).count()
        val forCount = Regex("\\bfor\\b").findAll(stripped).count()
        val whileCount = Regex("\\bwhile\\b").findAll(stripped).count()
        val doCount = Regex("\\bdo\\b").findAll(stripped).count()
        // for/while already contain 'do', avoid double-counting them
        val standaloneDo = (doCount - forCount - whileCount).coerceAtLeast(0)
        val totalBlocks = fnCount + ifCount + forCount + whileCount + standaloneDo
        val endCount = Regex("\\bend\\b").findAll(stripped).count()
        val parenDelta = stripped.count { it == '(' } - stripped.count { it == ')' }
        val balanced = totalBlocks == endCount && parenDelta == 0
        val msg = when {
            parenDelta != 0 -> "Unmatched parentheses (delta $parenDelta)"
            totalBlocks != endCount -> "Blocks ($totalBlocks) vs 'end' ($endCount)"
            else -> "Syntax looks balanced ($fnCount fn · $endCount end)"
        }
        return LuaBalanceResult(balanced, fnCount, totalBlocks, endCount, parenDelta, msg)
    }

    fun sanitizeRelativePath(raw: String): String? {
        val normalized = raw.replace('\\', '/').trim().trimStart('/')
        if (normalized.isEmpty()) return null
        val segments = normalized.split('/').filter { it.isNotEmpty() }
        if (segments.any { it == ".." || it == "." || it.contains('\u0000') }) return null
        val joined = segments.joinToString("/")
        val check = runCatching {
            val base = File("/virtual_mod_root").canonicalFile
            val target = File(base, joined).canonicalFile
            target.path.startsWith(base.path + File.separator)
        }.getOrDefault(false)
        return if (check) joined else null
    }

    fun inferKind(path: String): ModFileKind {
        val lower = path.lowercase()
        return when {
            lower.endsWith(".lua") -> ModFileKind.LUA
            lower.endsWith(".c") || lower.endsWith(".cpp") -> ModFileKind.C
            lower.endsWith(".h") || lower.endsWith(".hpp") -> ModFileKind.HEADER
            lower.endsWith(".txt") || lower.endsWith(".md") || lower.endsWith(".json") -> ModFileKind.TEXT
            else -> ModFileKind.ASSET
        }
    }

    fun buildModTemplate(name: String, template: ModTemplateKind): StudioProject {
        val cleanName = name.trim().ifBlank { template.title }
        val sym = sanitizeSymbolName(cleanName, "custom_mod")
        val symUpper = sym.uppercase()

        val files = mutableListOf<ModFile>()
        var attachedLevel: LevelDocument? = null
        var attachedActor: ActorDocument? = null
        val levelList = mutableListOf<LevelDocument>()
        val levelNames = mutableListOf<String>()
        val actorList = mutableListOf<ActorDocument>()
        val actorNames = mutableListOf<String>()

        when (template) {
            ModTemplateKind.CHARACTER_MOD -> {
                val baseActor = StudioTemplates.buildProject(
                    name = cleanName,
                    symbolInput = sym,
                    template = com.example.data.StarterTemplate.CS_MOD_HERO
                ).actor ?: ActorDocument(geoNodes = StudioTemplates.buildHumanoidRig())
                attachedActor = baseActor
                actorList += baseActor
                actorNames += cleanName
                val mainLua = """-- name: [CS] $cleanName
-- description: Beginner character mod built with CoopForge Mod Maker.
-- deluxe: true

local E_MODEL_$symUpper = smlua_model_util_get_id("${sym}_geo")

hook_event(HOOK_ON_MODS_LOADED, function()
    if _G.charSelectExists then
        _G.charSelect.character_add(
            "$cleanName",
            {"Built in CoopForge", "Ready for sm64coopdx!"},
            "Modder",
            { r = 56, g = 189, b = 248 },
            E_MODEL_$symUpper,
            CT_MARIO,
            nil
        )
    else
        djui_popup_create("Character Select is optional; model loaded!", 2)
    end
end)
"""
                files += ModFile(path = "main.lua", kind = ModFileKind.LUA, content = mainLua, byteSize = mainLua.toByteArray().size.toLong())
            }
            ModTemplateKind.LEVEL_PACK -> {
                val baseLevel = StudioTemplates.buildProject(
                    name = cleanName,
                    symbolInput = sym,
                    template = com.example.data.StarterTemplate.FLOATING_ARENA
                ).level ?: LevelDocument()
                attachedLevel = baseLevel
                levelList += baseLevel
                levelNames += cleanName
                val mainLua = """-- name: $cleanName
-- description: Custom level pack built with CoopForge Mod Maker.
-- deluxe: true

local LEVEL_$symUpper = level_register('level_${sym}_entry', COURSE_NONE, '$cleanName', '$sym', 28000, 0x28, 0x28, 0x28)

hook_event(HOOK_ON_LEVEL_INIT, function()
    djui_chat_message_create("Loaded $cleanName! Use /warp_$sym to visit.")
end)

hook_chat_command("warp_$sym", "Warp to $cleanName", function()
    warp_to_level(LEVEL_$symUpper, 1, 0)
    return true
end)
"""
                files += ModFile(path = "main.lua", kind = ModFileKind.LUA, content = mainLua, byteSize = mainLua.toByteArray().size.toLong())
                files += ModFile(
                    path = "helpers/spawner.lua",
                    kind = ModFileKind.LUA,
                    content = "-- Helper hooks for $cleanName\nhook_event(HOOK_ON_OBJECT_LOAD, function(o)\n    -- Customize objects here\nend)\n",
                    byteSize = 110L
                )
            }
            ModTemplateKind.GAMEPLAY_SCRIPT -> {
                val baseLevel = StudioTemplates.buildProject(
                    name = "$cleanName Test Stage",
                    symbolInput = "${sym}_test",
                    template = com.example.data.StarterTemplate.FLOATING_ARENA
                ).level ?: LevelDocument()
                attachedLevel = baseLevel
                val mainLua = """-- name: $cleanName
-- description: Custom moveset & gameplay script built in CoopForge.
-- category: moveset
-- incompatible: moveset

local ACT_${symUpper}_DASH = allocate_mario_action(ACT_GROUP_AIRBORNE | ACT_FLAG_AIR)

local function act_${sym}_dash(m)
    if m.actionTimer == 0 then
        mario_set_forward_vel(m, 52.0)
        m.vel.y = 18.0
        set_mario_animation(m, MARIO_ANIM_FORWARD_FLIP)
        play_character_sound(m, CHAR_SOUND_HOOHOO)
    end
    common_air_action_step(m, ACT_FREEFALL_LAND, MARIO_ANIM_GENERAL_FALL, AIR_STEP_CHECK_LEDGE_GRAB)
    m.actionTimer = m.actionTimer + 1
    if m.actionTimer > 16 then
        return set_mario_action(m, ACT_FREEFALL, 0)
    end
    return 0
end

hook_mario_action(ACT_${symUpper}_DASH, act_${sym}_dash)

hook_event(HOOK_MARIO_UPDATE, function(m)
    if m.playerIndex ~= 0 then return end
    if (m.controller.buttonPressed & X_BUTTON) ~= 0 and m.action ~= ACT_${symUpper}_DASH then
        set_mario_action(m, ACT_${symUpper}_DASH, 0)
    end
end)

hook_chat_command("$sym", "Show $cleanName info", function(msg)
    djui_chat_message_create("$cleanName active! Press X to dash.")
    return true
end)
"""
                files += ModFile(path = "main.lua", kind = ModFileKind.LUA, content = mainLua, byteSize = mainLua.toByteArray().size.toLong())
            }
            ModTemplateKind.BLANK_MOD -> {
                val baseLevel = StudioTemplates.buildProject(
                    name = "Test Sandbox",
                    symbolInput = "${sym}_box",
                    template = com.example.data.StarterTemplate.FLOATING_ARENA
                ).level ?: LevelDocument()
                attachedLevel = baseLevel
                val mainLua = """-- name: $cleanName
-- description: Custom sm64coopdx mod created in CoopForge.
-- deluxe: true

hook_event(HOOK_ON_MODS_LOADED, function()
    djui_chat_message_create("$cleanName loaded!")
end)
"""
                files += ModFile(path = "main.lua", kind = ModFileKind.LUA, content = mainLua, byteSize = mainLua.toByteArray().size.toLong())
            }
        }

        val pack = ModPackDocument(
            displayName = cleanName,
            description = template.subtitle,
            author = "Modder",
            version = "1.0.0",
            deluxeOnly = true,
            templateId = template.id,
            files = files,
            attachedLevels = levelList,
            attachedActors = actorList,
            attachedLevelNames = levelNames,
            attachedActorNames = actorNames
        )
        return StudioProject(
            name = cleanName,
            symbolName = sym,
            type = ProjectType.MOD_PACK,
            notes = "Created from ${template.title} template.",
            level = attachedLevel,
            actor = attachedActor,
            modPack = pack
        )
    }

    fun importModZip(fileName: String, bytes: ByteArray): Result<StudioProject> = runCatching {
        val baseName = fileName.substringBeforeLast('.').ifBlank { "Imported Mod" }
        val sym = sanitizeSymbolName(baseName, "imported_mod")
        val modFiles = mutableListOf<ModFile>()
        var totalRead = 0L
        var count = 0
        var existingProject: StudioProject? = null

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null && count < MAX_IMPORT_ENTRIES && totalRead < MAX_TOTAL_IMPORT_BYTES) {
                if (!entry.isDirectory) {
                    val safePath = sanitizeRelativePath(entry.name)
                    if (safePath != null) {
                        val contentBytes = readBounded(zis, MAX_SINGLE_ENTRY_BYTES)
                        totalRead += contentBytes.size
                        count++
                        val kind = inferKind(safePath)
                        if (safePath.endsWith("coopforge_project.json", ignoreCase = true)) {
                            existingProject = runCatching {
                                StudioJson.decodeProject(contentBytes.toString(Charsets.UTF_8))
                            }.getOrNull()
                        }
                        val text = if (kind != ModFileKind.ASSET) {
                            contentBytes.toString(Charsets.UTF_8)
                        } else {
                            "// Binary asset: $safePath (${formatBytes(contentBytes.size.toLong())})"
                        }
                        modFiles += ModFile(
                            id = newId(),
                            path = safePath,
                            kind = kind,
                            content = text,
                            byteSize = contentBytes.size.toLong(),
                            readOnly = kind == ModFileKind.ASSET
                        )
                    }
                }
                entry = zis.nextEntry
            }
        }

        if (modFiles.isEmpty()) {
            error("ZIP archive contained no readable mod files.")
        }

        val headerMeta = parseLuaHeaderMetadata(modFiles.firstOrNull { it.path.equals("main.lua", ignoreCase = true) }?.content.orEmpty())
        val fallbackLevel = existingProject?.level ?: StudioTemplates.buildProject(
            name = "$baseName Sandbox",
            symbolInput = "${sym}_stage",
            template = com.example.data.StarterTemplate.FLOATING_ARENA
        ).level

        val pack = ModPackDocument(
            displayName = headerMeta.first ?: existingProject?.name ?: baseName,
            description = headerMeta.second ?: "Imported from $fileName (${modFiles.size} file(s)).",
            author = "Imported",
            version = "1.0.0",
            deluxeOnly = headerMeta.third,
            templateId = "imported_zip",
            files = modFiles,
            attachedLevels = existingProject?.level?.let { listOf(it) } ?: emptyList(),
            attachedActors = existingProject?.actor?.let { listOf(it) } ?: emptyList(),
            attachedLevelNames = existingProject?.level?.let { listOf(it.levelId) } ?: emptyList(),
            attachedActorNames = existingProject?.actor?.let { listOf(existingProject?.name ?: sym) } ?: emptyList()
        )
        StudioProject(
            name = pack.displayName,
            symbolName = sanitizeSymbolName(pack.displayName, sym),
            type = ProjectType.MOD_PACK,
            notes = "Imported mod ZIP ($fileName · ${modFiles.size} files).",
            level = fallbackLevel,
            actor = existingProject?.actor,
            modPack = pack
        )
    }

    fun importModFolder(context: Context, treeUri: Uri): Result<StudioProject> = runCatching {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val folderName = rootDocId.substringAfterLast('/').substringAfterLast(':').ifBlank { "Folder Mod" }
        val sym = sanitizeSymbolName(folderName, "folder_mod")
        val files = mutableListOf<ModFile>()
        var totalRead = 0L

        fun walk(parentDocId: String, prefix: String) {
            if (files.size >= MAX_IMPORT_ENTRIES || totalRead >= MAX_TOTAL_IMPORT_BYTES) return
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE
            )
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext() && files.size < MAX_IMPORT_ENTRIES && totalRead < MAX_TOTAL_IMPORT_BYTES) {
                    val docId = cursor.getString(0) ?: continue
                    val displayName = cursor.getString(1) ?: continue
                    val mime = cursor.getString(2) ?: ""
                    val rawSize = cursor.getLong(3)
                    val relRaw = if (prefix.isEmpty()) displayName else "$prefix/$displayName"
                    val safeRel = sanitizeRelativePath(relRaw) ?: continue

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        walk(docId, safeRel)
                    } else {
                        val kind = inferKind(safeRel)
                        if (kind != ModFileKind.ASSET && rawSize <= MAX_SINGLE_ENTRY_BYTES) {
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            val data = runCatching {
                                context.contentResolver.openInputStream(docUri)?.use { readBounded(it, MAX_SINGLE_ENTRY_BYTES) }
                            }.getOrNull() ?: continue
                            totalRead += data.size
                            files += ModFile(
                                path = safeRel,
                                kind = kind,
                                content = data.toString(Charsets.UTF_8),
                                byteSize = data.size.toLong()
                            )
                        } else {
                            files += ModFile(
                                path = safeRel,
                                kind = ModFileKind.ASSET,
                                content = "// Binary asset: $safeRel (${formatBytes(rawSize.coerceAtLeast(0L))})",
                                byteSize = rawSize.coerceAtLeast(0L),
                                readOnly = true
                            )
                        }
                    }
                }
            }
        }

        walk(rootDocId, "")
        if (files.isEmpty()) {
            error("Selected folder had no importable mod files.")
        }

        val headerMeta = parseLuaHeaderMetadata(files.firstOrNull { it.path.equals("main.lua", ignoreCase = true) }?.content.orEmpty())
        val fallbackLevel = StudioTemplates.buildProject(
            name = "$folderName Sandbox",
            symbolInput = "${sym}_stage",
            template = com.example.data.StarterTemplate.FLOATING_ARENA
        ).level

        val pack = ModPackDocument(
            displayName = headerMeta.first ?: folderName,
            description = headerMeta.second ?: "Imported folder mod (${files.size} files).",
            author = "Imported",
            version = "1.0.0",
            deluxeOnly = headerMeta.third,
            templateId = "imported_folder",
            files = files
        )
        StudioProject(
            name = pack.displayName,
            symbolName = sanitizeSymbolName(pack.displayName, sym),
            type = ProjectType.MOD_PACK,
            notes = "Imported from folder '$folderName' (${files.size} files).",
            level = fallbackLevel,
            modPack = pack
        )
    }

    fun collectTextEntries(project: StudioProject, compactHd: Boolean): Map<String, String> {
        val pack = project.modPack ?: ModPackDocument(displayName = project.name)
        val out = LinkedHashMap<String, String>()
        pack.files.filter { !it.readOnly && it.kind != ModFileKind.ASSET }.forEach { f ->
            sanitizeRelativePath(f.path)?.let { safe -> out[safe] = f.content }
        }
        if (project.level != null && out.keys.none { it.startsWith("levels/") }) {
            val lvlProject = project.copy(type = ProjectType.LEVEL)
            out.putAll(Sm64Codecs.generateLevelC(lvlProject, compactHd).filterKeys { it != "main.lua" })
        }
        if (project.actor != null && out.keys.none { it.startsWith("actors/") }) {
            val actProject = project.copy(type = ProjectType.ACTOR)
            out.putAll(Sm64Codecs.generateActorC(actProject, compactHd))
            if (project.actor.textures.isNotEmpty()) {
                out["actors/${project.symbolName}/textures.inc.c"] = Sm64Codecs.generateTexturesC(actProject, compactHd)
            }
            if (project.actor.movesets.isNotEmpty()) {
                out["moveset.lua"] = Sm64Codecs.generateMovesetLua(actProject)
            }
        }
        if (!out.containsKey("main.lua")) {
            out["main.lua"] = buildDefaultMainLua(project)
        }
        return out
    }

    /**
     * Computes deterministic 35 MB multi-part split plan.
     * If a ROM port report already tracks an oversized estimated payload (> 35 MB),
     * it respects that multi-part split plan so the user always sees & exports
     * separate linked companion mods that must be hosted together.
     */
    fun computeExportPlan(
        project: StudioProject,
        compactHd: Boolean = true,
        maxPartBytes: Long = MAX_MOD_PART_BYTES
    ): ModExportPlan {
        val pack = project.modPack
        val report = pack?.romPortReport
        if (report != null && report.splitParts.size > 1) {
            return ModExportPlan(
                totalBytes = report.estimatedTotalBytes,
                maxPartBytes = report.maxPartBytes,
                requiresSplit = true,
                parts = report.splitParts
            )
        }
        val textEntries = collectTextEntries(project, compactHd)
        var measuredBytes = 0L
        textEntries.values.forEach { measuredBytes += it.toByteArray(Charsets.UTF_8).size.toLong() }
        pack?.files?.filter { it.kind == ModFileKind.ASSET }?.forEach { measuredBytes += it.byteSize.coerceAtLeast(0L) }
        val total = maxOf(measuredBytes, report?.estimatedTotalBytes ?: 0L)
        val sym = project.symbolName
        val display = pack?.displayName?.ifBlank { project.name } ?: project.name

        if (total <= maxPartBytes) {
            return ModExportPlan(
                totalBytes = total,
                maxPartBytes = maxPartBytes,
                requiresSplit = false,
                parts = listOf(
                    ModSplitPart(
                        partIndex = 1,
                        totalParts = 1,
                        fileName = "${sym}.zip",
                        modName = display,
                        estimatedBytes = total,
                        summary = "Single self-contained CoopDX mod (≤ 35 MB)",
                        entryPaths = textEntries.keys.toList()
                    )
                )
            )
        }

        val parts = buildSplitPartsFromEntries(sym, display, total, textEntries, maxPartBytes)
        return ModExportPlan(
            totalBytes = total,
            maxPartBytes = maxPartBytes,
            requiresSplit = parts.size > 1,
            parts = parts
        )
    }

    fun buildSplitPartsFromEntries(
        sym: String,
        displayName: String,
        estimatedTotalBytes: Long,
        textEntries: Map<String, String>,
        maxPartBytes: Long = MAX_MOD_PART_BYTES
    ): List<ModSplitPart> {
        val partCount = ((estimatedTotalBytes + maxPartBytes - 1L) / maxPartBytes).toInt().coerceAtLeast(2)
        val keys = textEntries.keys.toList()
        val buckets = List(partCount) { mutableListOf<String>() }
        keys.forEachIndexed { idx, path ->
            val target = if (path == "main.lua" || path.endsWith(".txt")) 0 else (idx % partCount)
            buckets[target] += path
        }
        var remaining = estimatedTotalBytes
        return (0 until partCount).map { i ->
            val chunkBytes = if (i == partCount - 1) remaining.coerceAtLeast(1L) else minOf(maxPartBytes - (512L * 1024L), remaining)
            remaining = (remaining - chunkBytes).coerceAtLeast(0L)
            val suffix = when (i) {
                0 -> "core"
                1 -> "assets"
                2 -> "levels"
                else -> "extra${i - 2}"
            }
            ModSplitPart(
                partIndex = i + 1,
                totalParts = partCount,
                fileName = "${sym}_part${i + 1}_${suffix}.zip",
                modName = "[Part ${i + 1}/$partCount] $displayName",
                estimatedBytes = chunkBytes,
                summary = when (i) {
                    0 -> "Core hooks, main.lua & co-hosting guard"
                    1 -> "Models, textures & audio banks"
                    2 -> "Course scripts & level collision"
                    else -> "Overflow asset bundle"
                },
                entryPaths = buckets[i]
            )
        }
    }

    /**
     * Generates ready-to-save ZIP artifacts.
     * - Single mod (≤ 35 MB): returns 1 artifact (`<sym>.zip`).
     * - Multi-part mod (> 35 MB): returns linked part ZIPs (`<sym>_part1_core.zip`, …)
     *   with injected co-hosting dependency guards and `HOSTING_README.txt`.
     * - If [bundleAsOuterZip] is true when split, wraps all part ZIPs + `HOSTING_README.txt`
     *   into a single `<sym>_hosting_bundle.zip`.
     */
    fun encodeModArtifacts(
        project: StudioProject,
        bigEndian: Boolean = true,
        compactHd: Boolean = true,
        bundleAsOuterZip: Boolean = true
    ): List<ModExportArtifact> {
        val plan = computeExportPlan(project, compactHd)
        val allText = collectTextEntries(project, compactHd)
        val sym = project.symbolName
        val display = project.modPack?.displayName?.ifBlank { project.name } ?: project.name

        if (!plan.requiresSplit) {
            val zipBytes = buildSinglePartZip(
                project = project,
                entries = allText,
                bigEndian = bigEndian,
                compactHd = compactHd,
                part = null,
                allParts = emptyList()
            )
            return listOf(
                ModExportArtifact(
                    fileName = "${sym}.zip",
                    mimeType = "application/zip",
                    bytes = zipBytes,
                    partIndex = 1,
                    totalParts = 1
                )
            )
        }

        val readme = buildHostingReadme(display, sym, plan.parts)
        val partArtifacts = plan.parts.mapIndexed { idx, part ->
            val partEntries = LinkedHashMap<String, String>()
            if (part.entryPaths.isNotEmpty()) {
                part.entryPaths.forEach { p ->
                    allText[p]?.let { partEntries[p] = it }
                }
            } else if (idx == 0) {
                partEntries.putAll(allText)
            }
            // Guarantee every part has a main.lua with the co-hosting dependency guard
            val originalMain = partEntries["main.lua"] ?: if (idx == 0) buildDefaultMainLua(project) else ""
            partEntries["main.lua"] = injectCoHostingGuard(originalMain, sym, display, part, plan.parts)
            partEntries["HOSTING_README.txt"] = readme
            val zipBytes = buildSinglePartZip(
                project = project,
                entries = partEntries,
                bigEndian = bigEndian,
                compactHd = compactHd,
                part = part,
                allParts = plan.parts
            )
            ModExportArtifact(
                fileName = part.fileName,
                mimeType = "application/zip",
                bytes = zipBytes,
                partIndex = part.partIndex,
                totalParts = part.totalParts
            )
        }

        if (!bundleAsOuterZip) return partArtifacts

        val outerOut = ByteArrayOutputStream()
        ZipOutputStream(outerOut).use { outer ->
            outer.setLevel(Deflater.NO_COMPRESSION)
            outer.putNextEntry(ZipEntry("HOSTING_README.txt"))
            outer.write(readme.toByteArray(Charsets.UTF_8))
            outer.closeEntry()
            partArtifacts.forEach { art ->
                outer.putNextEntry(ZipEntry(art.fileName))
                outer.write(art.bytes)
                outer.closeEntry()
            }
        }
        return listOf(
            ModExportArtifact(
                fileName = "${sym}_hosting_bundle_${plan.parts.size}parts.zip",
                mimeType = "application/zip",
                bytes = outerOut.toByteArray(),
                partIndex = 1,
                totalParts = 1
            )
        )
    }

    private fun buildSinglePartZip(
        project: StudioProject,
        entries: Map<String, String>,
        bigEndian: Boolean,
        compactHd: Boolean,
        part: ModSplitPart?,
        allParts: List<ModSplitPart>
    ): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.setLevel(if (compactHd) Deflater.BEST_COMPRESSION else Deflater.DEFAULT_COMPRESSION)
            entries.forEach { (path, content) ->
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            val includeBinaries = part == null || part.partIndex == 1
            if (includeBinaries && project.level != null) {
                zip.putNextEntry(ZipEntry("levels/${project.symbolName}/${project.symbolName}.lvl"))
                zip.write(Sm64Codecs.encodeLevelBinary(project.copy(type = ProjectType.LEVEL), bigEndian, compactHd))
                zip.closeEntry()
            }
            if (includeBinaries && project.actor != null) {
                zip.putNextEntry(ZipEntry("actors/${project.symbolName}/${project.symbolName}_geo.bin"))
                zip.write(Sm64Codecs.encodeActorBinary(project.copy(type = ProjectType.ACTOR), bigEndian, compactHd))
                zip.closeEntry()
                project.actor.voicePack.slots.filter { it.enabled }.forEach { slot ->
                    zip.putNextEntry(ZipEntry("sound/${project.symbolName}_${slot.exportFileName}"))
                    zip.write(VoiceSynthEngine.exportSlotBytes(slot))
                    zip.closeEntry()
                }
            }
            if (part == null || part.partIndex == 1) {
                zip.putNextEntry(ZipEntry("coopforge_project.json"))
                zip.write(StudioJson.encodeProject(project).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            } else {
                zip.putNextEntry(ZipEntry("part_manifest.txt"))
                val txt = "part=${part.partIndex}/${allParts.size}\nparent_mod=${project.symbolName}\nfile=${part.fileName}\n"
                zip.write(txt.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun injectCoHostingGuard(
        baseLua: String,
        sym: String,
        displayName: String,
        part: ModSplitPart,
        allParts: List<ModSplitPart>
    ): String {
        val regName = "${sym.uppercase()}_PARTS"
        val header = """-- name: [Part ${part.partIndex}/${allParts.size}] $displayName
-- description: Requires ALL ${allParts.size} parts hosted together (<= 35 MB each)
-- deluxe: true

_G.$regName = _G.$regName or {}
_G.$regName[${part.partIndex}] = true

hook_event(HOOK_ON_MODS_LOADED, function()
    local missing = {}
    for i = 1, ${allParts.size} do
        if not _G.$regName[i] then
            table.insert(missing, "Part " .. tostring(i))
        end
    end
    if #missing > 0 then
        djui_popup_create("\\#ff6b6b\\$displayName: Missing " .. table.concat(missing, ", ") .. "! Host all ${allParts.size} parts together.", 6)
    end
end)
"""
        val stripped = baseLua.lines().dropWhile { it.startsWith("-- name:") || it.startsWith("-- description:") || it.startsWith("-- deluxe:") }.joinToString("\n")
        return if (stripped.isBlank()) header else "$header\n$stripped\n"
    }

    fun buildHostingReadme(displayName: String, sym: String, parts: List<ModSplitPart>): String = buildString {
        appendLine("====================================================")
        appendLine("  CoopForge Multi-Part sm64coopdx Hosting Guide")
        appendLine("====================================================")
        appendLine()
        appendLine("Mod: $displayName ($sym)")
        appendLine("Split Reason: Total port exceeded the 35 MB per-mod target.")
        appendLine("Parts Required Together: ${parts.size}")
        appendLine()
        appendLine("Parts List:")
        parts.forEach { p ->
            appendLine("  ${p.partIndex}. ${p.fileName}  (~${formatBytes(p.estimatedBytes)})  — ${p.summary}")
        }
        appendLine()
        appendLine("How to Host in sm64coopdx:")
        appendLine("  1. Extract/copy ALL ${parts.size} part ZIPs into your sm64coopdx/mods/ folder.")
        appendLine("  2. Enable EVERY part (${parts.joinToString(", ") { "[Part ${it.partIndex}/${parts.size}]" }}) in the Host Mods menu.")
        appendLine("  3. If any part is missing, the built-in Lua guard alerts the host automatically.")
    }

    private fun buildDefaultMainLua(project: StudioProject): String {
        val display = project.modPack?.displayName?.ifBlank { project.name } ?: project.name
        val desc = project.modPack?.description?.ifBlank { "Created with CoopForge." } ?: "Created with CoopForge."
        return """-- name: $display
-- description: $desc
-- deluxe: true

hook_event(HOOK_ON_MODS_LOADED, function()
    djui_chat_message_create("$display loaded via CoopForge!")
end)
"""
    }

    private fun parseLuaHeaderMetadata(lua: String): Triple<String?, String?, Boolean> {
        var name: String? = null
        var desc: String? = null
        var deluxe = true
        lua.lineSequence().take(12).forEach { raw ->
            val line = raw.trim()
            if (line.startsWith("-- name:")) name = line.removePrefix("-- name:").trim().ifBlank { null }
            if (line.startsWith("-- description:")) desc = line.removePrefix("-- description:").trim().ifBlank { null }
            if (line.startsWith("-- deluxe:")) deluxe = line.removePrefix("-- deluxe:").trim().equals("true", ignoreCase = true)
        }
        return Triple(name, desc, deluxe)
    }

    private fun readBounded(stream: java.io.InputStream, maxBytes: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0L
        while (total < maxBytes) {
            val toRead = minOf(buf.size.toLong(), maxBytes - total).toInt()
            val n = stream.read(buf, 0, toRead)
            if (n <= 0) break
            out.write(buf, 0, n)
            total += n
        }
        return out.toByteArray()
    }
}
