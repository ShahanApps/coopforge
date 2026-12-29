package com.example.codec

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.example.data.ActorDocument
import com.example.data.GeoNode
import com.example.data.GeoNodeType
import com.example.data.LevelDocument
import com.example.data.LevelObject
import com.example.data.MeshShape
import com.example.data.ProjectType
import com.example.data.StudioJson
import com.example.data.StudioProject
import com.example.data.StudioTemplates
import com.example.data.SurfaceType
import com.example.data.TerrainPlatform
import com.example.data.WarpNode
import com.example.data.newId
import com.example.data.sanitizeSymbolName
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream

data class ScannedLevelCandidate(
    val folderName: String,
    val fileCount: Int,
    val project: StudioProject
)

object Sm64Importer {
    fun importFromBytes(fileName: String, bytes: ByteArray): Result<StudioProject> = runCatching {
        val baseName = fileName.substringBeforeLast('.').ifBlank { "Imported Asset" }
        val lower = fileName.lowercase()

        // 1. Check ZIP / DynOS .bin archive (PK header)
        if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
            return@runCatching importFromZip(baseName, bytes)
        }

        // 2. Check lossless CoopForge trailer (.lvl CFGL / .bin CFGA), raw or Deflate-9 compressed
        if (bytes.size >= 16) {
            val tail = String(bytes, bytes.size - 4, 4, Charsets.US_ASCII)
            if (tail == Sm64Codecs.MAGIC_LEVEL || tail == Sm64Codecs.MAGIC_ACTOR) {
                val len = ByteBuffer.wrap(bytes, bytes.size - 8, 4).order(ByteOrder.BIG_ENDIAN).int
                val payloadStart = bytes.size - 8 - len
                if (len > 2 && payloadStart >= 0) {
                    val flagsOffset = payloadStart - 9
                    val isCompressed = flagsOffset >= 0 &&
                        (bytes[flagsOffset].toInt() and Sm64Codecs.FLAG_COMPRESSED_FOOTER) != 0
                    val rawPayload = bytes.copyOfRange(payloadStart, payloadStart + len)
                    val jsonBytes = if (isCompressed) Sm64Codecs.inflateDecompress(rawPayload) else rawPayload
                    val jsonText = jsonBytes.toString(Charsets.UTF_8)
                    val decoded = StudioJson.decodeProject(jsonText)
                    return@runCatching decoded.copy(
                        id = com.example.data.newId(),
                        name = "$baseName (Imported)",
                        updatedAt = System.currentTimeMillis()
                    )
                }
            }
        }

        // 3. Check raw JSON project
        if (lower.endsWith(".json") || (bytes.isNotEmpty() && bytes[0].toInt().toChar() == '{')) {
            val decoded = StudioJson.decodeProject(String(bytes, Charsets.UTF_8))
            return@runCatching decoded.copy(
                id = com.example.data.newId(),
                updatedAt = System.currentTimeMillis()
            )
        }

        // 4. Parse SM64 C / Lua source text
        if (lower.endsWith(".c") || lower.endsWith(".h") || lower.endsWith(".lua") || lower.endsWith(".txt")) {
            return@runCatching importFromText(baseName, String(bytes, Charsets.UTF_8))
        }

        // 5. Fallback: inspect raw .lvl binary level script commands
        if (lower.endsWith(".lvl")) {
            return@runCatching parseRawLevelScript(baseName, bytes)
        }

        // 6. Fallback: create editable actor skeleton noting raw binary size
        StudioProject(
            name = baseName,
            symbolName = sanitizeSymbolName(baseName, "imported_actor"),
            type = ProjectType.ACTOR,
            notes = "Imported raw binary (${bytes.size} bytes). Edit nodes & export cleanly.",
            actor = ActorDocument(geoNodes = StudioTemplates.buildHumanoidRig())
        )
    }

    private fun importFromZip(baseName: String, bytes: ByteArray): StudioProject {
        var foundJson: String? = null
        val cFiles = StringBuilder()
        val soundEntries = HashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val n = entry.name.lowercase()
                if (!entry.isDirectory) {
                    if (n.endsWith("coopforge_project.json") || n.endsWith(".json")) {
                        foundJson = zis.readBytes().toString(Charsets.UTF_8)
                    } else if (n.startsWith("sound/") && (n.endsWith(".wav") || n.endsWith(".ogg"))) {
                        soundEntries[n] = zis.readBytes()
                    } else if (n.endsWith(".c") || n.endsWith(".lua")) {
                        cFiles.appendLine(zis.readBytes().toString(Charsets.UTF_8))
                    }
                }
                entry = zis.nextEntry
            }
        }
        if (foundJson != null) {
            val decoded = StudioJson.decodeProject(foundJson!!)
            // Re-hydrate stripped voice clips from sound/ inside compact ZIPs
            val hydratedActor = decoded.actor?.let { actor ->
                val slots = actor.voicePack.slots.map { slot ->
                    if (slot.customAudioBase64 == null && slot.customFileName != null) {
                        val key = "sound/${decoded.symbolName}_${slot.exportFileName}".lowercase()
                        val audio = soundEntries[key]
                        if (audio != null) {
                            slot.copy(customAudioBase64 = android.util.Base64.encodeToString(audio, android.util.Base64.NO_WRAP))
                        } else slot
                    } else slot
                }
                actor.copy(voicePack = actor.voicePack.copy(slots = slots))
            }
            return decoded.copy(
                id = com.example.data.newId(),
                name = "$baseName (Imported)",
                actor = hydratedActor ?: decoded.actor,
                updatedAt = System.currentTimeMillis()
            )
        }
        if (cFiles.isNotEmpty()) {
            return importFromText(baseName, cFiles.toString())
        }
        return StudioProject(
            name = "$baseName (DynOS Pack)",
            symbolName = sanitizeSymbolName(baseName, "dynos_pack"),
            type = ProjectType.ACTOR,
            notes = "Imported DynOS .bin archive (${bytes.size} bytes).",
            actor = ActorDocument(geoNodes = StudioTemplates.buildHumanoidRig())
        )
    }

    fun importFromCSource(name: String, code: String): Result<StudioProject> = runCatching {
        require(code.isNotBlank()) { "C source code is empty." }
        importFromText(name.ifBlank { "Imported C Asset" }, code)
    }

    private fun importFromText(baseName: String, text: String): StudioProject {
        val sym = sanitizeSymbolName(baseName, "imported_mod")

        // Parse C Textures first (RGBA16 or CI4/CI8 with TLUT) so they can attach to any imported actor
        val parsedTextures = parseCTextures(text)

        // Parse Vtx vertex buffers to infer real bounding box sizes & colors for Geo nodes
        val vtxStats = parseCVtxStats(text)

        // Parse SM64 struct Animation C arrays (values + indices + header)
        val parsedAnims = parseCAnimations(text)

        // Detect Level Script OBJECT / MACRO_OBJECT / WARP_NODE / COL_VERTEX / COL_TRI macros
        val objectRegex = Regex("""OBJECT(?:_WITH_ACTS)?\(\s*([A-Z0-9_]+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(0x[0-9A-Fa-f]+|\d+)\s*,\s*([a-zA-Z0-9_]+)[^)]*\)""")
        val macroRegex = Regex("""MACRO_OBJECT(?:_WITH_BEH_PARAM)?\(\s*([a-zA-Z0-9_]+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)[^)]*\)""")
        val warpRegex = Regex("""WARP_NODE\(\s*(0x[0-9A-Fa-f]+|\d+)\s*,\s*([A-Z0-9_]+)\s*,\s*(\d+)\s*,\s*(0x[0-9A-Fa-f]+|\d+)\s*,\s*([A-Z0-9_]+)\s*\)""")
        val objMatches = objectRegex.findAll(text).toList()
        val macroMatches = macroRegex.findAll(text).toList()
        val hasLevelMarkers = objMatches.isNotEmpty() || macroMatches.isNotEmpty() ||
            text.contains("INIT_LEVEL") || text.contains("COL_VERTEX(") ||
            text.contains("COL_INIT(") || text.contains("LevelScript")
        if (hasLevelMarkers) {
            val objs = objMatches.mapIndexed { i, m ->
                val pStr = m.groupValues[8]
                val pVal = if (pStr.startsWith("0x", true)) pStr.drop(2).toLongOrNull(16) ?: 0L else pStr.toLongOrNull() ?: 0L
                LevelObject(
                    name = m.groupValues[9].removePrefix("bhv").ifBlank { "Obj $i" },
                    modelId = m.groupValues[1],
                    x = m.groupValues[2].toFloatOrNull() ?: 0f,
                    y = m.groupValues[3].toFloatOrNull() ?: 0f,
                    z = m.groupValues[4].toFloatOrNull() ?: 0f,
                    rx = m.groupValues[5].toFloatOrNull() ?: 0f,
                    ry = m.groupValues[6].toFloatOrNull() ?: 0f,
                    rz = m.groupValues[7].toFloatOrNull() ?: 0f,
                    bhvParams = pVal,
                    behavior = m.groupValues[9]
                )
            } + macroMatches.mapIndexed { idx, m ->
                val preset = m.groupValues[1]
                val (modelId, bhv) = mapMacroPreset(preset)
                LevelObject(
                    name = preset.removePrefix("macro_").replace('_', ' ').take(18).ifBlank { "Macro $idx" },
                    modelId = modelId,
                    behavior = bhv,
                    x = m.groupValues[3].toFloatOrNull() ?: 0f,
                    y = m.groupValues[4].toFloatOrNull() ?: 0f,
                    z = m.groupValues[5].toFloatOrNull() ?: 0f,
                    ry = m.groupValues[2].toFloatOrNull() ?: 0f
                )
            }
            val warps = warpRegex.findAll(text).map { m ->
                val idRaw = m.groupValues[1]
                val dnRaw = m.groupValues[4]
                WarpNode(
                    id = if (idRaw.startsWith("0x", true)) idRaw.drop(2).toIntOrNull(16) ?: 10 else idRaw.toIntOrNull() ?: 10,
                    destLevel = m.groupValues[2],
                    destArea = m.groupValues[3].toIntOrNull() ?: 1,
                    destNode = if (dnRaw.startsWith("0x", true)) dnRaw.drop(2).toIntOrNull(16) ?: 10 else dnRaw.toIntOrNull() ?: 10,
                    checkpoint = m.groupValues[5] == "WARP_CHECKPOINT"
                )
            }.toList()

            val platforms = parseCCollisionPlatforms(text)
            val spawnMatch = Regex("""MARIO_POS\(\s*(\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*\)""").find(text)
            val spawnVec = if (spawnMatch != null) {
                com.example.data.Vec3Data(
                    spawnMatch.groupValues[3].toFloatOrNull() ?: 0f,
                    spawnMatch.groupValues[4].toFloatOrNull() ?: 140f,
                    spawnMatch.groupValues[5].toFloatOrNull() ?: 0f
                )
            } else com.example.data.Vec3Data(0f, 140f, 0f)
            val musicMatch = Regex("""SET_BACKGROUND_MUSIC\(\s*[^,]+,\s*([A-Z0-9_]+)\s*\)""").find(text)
            val skyMatch = Regex("""TERRAIN_TYPE\(\s*([A-Z0-9_]+)\s*\)""").find(text)
            val skyboxId = when (skyMatch?.groupValues?.get(1)) {
                "TERRAIN_SNOW" -> "BACKGROUND_SNOW_MOUNTAINS"
                "TERRAIN_SAND" -> "BACKGROUND_DESERT"
                "TERRAIN_SPOOKY" -> "BACKGROUND_HAUNTED"
                "TERRAIN_WATER" -> "BACKGROUND_ABOVE_CLOUDS"
                else -> "BACKGROUND_OCEAN_SKY"
            }

            return StudioProject(
                name = baseName,
                symbolName = sym,
                type = ProjectType.LEVEL,
                notes = "C source base: ${platforms.size} platform(s), ${objs.size} object(s), ${warps.size} warp(s).",
                level = LevelDocument(
                    levelId = "LEVEL_${sym.uppercase()}",
                    areaId = spawnMatch?.groupValues?.get(1)?.toIntOrNull() ?: 1,
                    musicSeq = musicMatch?.groupValues?.get(1) ?: "SEQ_LEVEL_GRASS",
                    skyboxId = skyboxId,
                    marioSpawn = spawnVec,
                    marioYaw = spawnMatch?.groupValues?.get(2)?.toFloatOrNull() ?: 0f,
                    platforms = platforms.ifEmpty {
                        listOf(TerrainPlatform(name = "Base Floor", width = 1000f, height = 80f, depth = 1000f))
                    },
                    objects = objs.take(180),
                    warps = warps.ifEmpty { listOf(WarpNode()) }
                )
            )
        }

        // Detect Geo Layout macros / Vtx / Animations / Textures / Character Select Lua
        val geoPartRegex = Regex("""GEO_(ANIMATED_PART|TRANSLATE_ROTATE)\(\s*([A-Z_]+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*([a-zA-Z0-9_]+)\s*\)""")
        val geoDlRegex = Regex("""GEO_DISPLAY_LIST\(\s*([A-Z_]+)\s*,\s*([a-zA-Z0-9_]+)\s*\)""")
        val geoMatches = geoPartRegex.findAll(text).toList()
        val dlMatches = geoDlRegex.findAll(text).toList()
        val isCs = text.contains("character_add")
        val hasActorMarkers = geoMatches.isNotEmpty() || dlMatches.isNotEmpty() ||
            vtxStats.isNotEmpty() || parsedAnims.isNotEmpty() || parsedTextures.isNotEmpty() || isCs ||
            text.contains("GeoLayout")

        if (hasActorMarkers) {
            val nodes = mutableListOf(
                GeoNode(id = "imp_root", parentId = null, name = "root", type = GeoNodeType.SHADOW, meshShape = MeshShape.NONE)
            )
            geoMatches.forEachIndexed { idx, m ->
                val meshSym = m.groupValues[6]
                val statKey = meshSym.removeSuffix("_mesh").removeSuffix("_dl").lowercase()
                val matchedStat = vtxStats.entries.firstOrNull { statKey.contains(it.key) || it.key.contains(statKey) }?.value
                nodes += GeoNode(
                    id = "imp_node_$idx",
                    parentId = if (idx == 0) "imp_root" else "imp_node_0",
                    name = meshSym.removeSuffix("_mesh").takeLast(18).ifBlank { "part_$idx" },
                    type = if (m.groupValues[1] == "TRANSLATE_ROTATE") GeoNodeType.TRANSLATE_ROTATE else GeoNodeType.ANIMATED_PART,
                    offsetX = m.groupValues[3].toFloatOrNull() ?: 0f,
                    offsetY = m.groupValues[4].toFloatOrNull() ?: 0f,
                    offsetZ = m.groupValues[5].toFloatOrNull() ?: 0f,
                    sizeX = matchedStat?.sizeX ?: 28f,
                    sizeY = matchedStat?.sizeY ?: 28f,
                    sizeZ = matchedStat?.sizeZ ?: 28f,
                    meshShape = if (meshSym == "NULL") MeshShape.NONE else MeshShape.CUBE,
                    colorArgb = matchedStat?.colorArgb ?: if (idx % 2 == 0) 0xFF38BDF8L else 0xFFF59E0BL
                )
            }
            if (geoMatches.isEmpty() && dlMatches.isNotEmpty()) {
                dlMatches.forEachIndexed { idx, m ->
                    val meshSym = m.groupValues[2]
                    val statKey = meshSym.removeSuffix("_mesh").removeSuffix("_dl").lowercase()
                    val matchedStat = vtxStats.entries.firstOrNull { statKey.contains(it.key) || it.key.contains(statKey) }?.value
                    nodes += GeoNode(
                        id = "imp_dl_$idx",
                        parentId = "imp_root",
                        name = meshSym.removeSuffix("_mesh").takeLast(18).ifBlank { "dl_$idx" },
                        type = GeoNodeType.DISPLAY_LIST,
                        sizeX = matchedStat?.sizeX ?: 28f,
                        sizeY = matchedStat?.sizeY ?: 28f,
                        sizeZ = matchedStat?.sizeZ ?: 28f,
                        offsetY = idx * 14f,
                        meshShape = MeshShape.CUBE,
                        colorArgb = matchedStat?.colorArgb ?: 0xFF38BDF8L
                    )
                }
            }
            val finalNodes = if (nodes.size > 1) nodes else StudioTemplates.buildHumanoidRig()
            val mappedAnims = parsedAnims.map { rawAnim ->
                val tracks = mutableMapOf<String, List<com.example.data.Keyframe>>()
                rawAnim.tracksByIndex.forEach { (nodeIdx, kfs) ->
                    val target = finalNodes.getOrNull(nodeIdx) ?: return@forEach
                    tracks[target.id] = kfs
                }
                com.example.data.AnimationClip(
                    name = rawAnim.name,
                    flags = rawAnim.flags,
                    animYTransDivisor = rawAnim.yTransDivisor,
                    startFrame = rawAnim.startFrame,
                    loopStart = rawAnim.loopStart,
                    loopEnd = rawAnim.loopEnd,
                    tracks = tracks
                )
            }
            val parsedMoves = parseMovesetLua(text)
            val summary = buildList {
                if (geoMatches.isNotEmpty() || dlMatches.isNotEmpty()) add("${finalNodes.size} node(s)")
                if (vtxStats.isNotEmpty()) add("${vtxStats.size} Vtx mesh(es)")
                if (mappedAnims.isNotEmpty()) add("${mappedAnims.size} anim(s)")
                if (parsedTextures.isNotEmpty()) add("${parsedTextures.size} texture(s)")
                if (parsedMoves.isNotEmpty()) add("${parsedMoves.size} move(s)")
            }.joinToString(", ").ifBlank { "default rig" }

            return StudioProject(
                name = "$baseName (Imported)",
                symbolName = sym,
                type = when {
                    isCs -> ProjectType.CHAR_SELECT
                    mappedAnims.isNotEmpty() && geoMatches.isEmpty() -> ProjectType.ANIMATION
                    else -> ProjectType.ACTOR
                },
                notes = "Parsed C/Lua source: $summary.",
                actor = ActorDocument(
                    geoNodes = finalNodes,
                    animations = mappedAnims,
                    activeAnimId = mappedAnims.firstOrNull()?.id,
                    textures = parsedTextures,
                    movesets = parsedMoves
                )
            )
        }

        return StudioProject(
            name = "$baseName (Imported)",
            symbolName = sym,
            type = ProjectType.ACTOR,
            notes = "Imported source snippet (${text.length} chars).",
            actor = ActorDocument(geoNodes = StudioTemplates.buildHumanoidRig())
        )
    }

    private data class VtxMeshStat(val sizeX: Float, val sizeY: Float, val sizeZ: Float, val colorArgb: Long)

    private fun parseCVtxStats(text: String): Map<String, VtxMeshStat> {
        val result = LinkedHashMap<String, VtxMeshStat>()
        val blockRegex = Regex("""Vtx\s+([a-zA-Z0-9_]+)\s*\[\s*\]\s*=\s*\{([^;]+)\};""", setOf(RegexOption.DOT_MATCHES_ALL))
        val vertRegex = Regex("""\{\s*\{\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*\}\s*,\s*-?\d+\s*,\s*\{\s*-?\d+\s*,\s*-?\d+\s*\}\s*,\s*\{\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*\}\s*\}""")
        blockRegex.findAll(text).forEach { m ->
            val name = m.groupValues[1].removeSuffix("_vtx").lowercase()
            val body = m.groupValues[2]
            val verts = vertRegex.findAll(body).toList()
            if (verts.isEmpty()) return@forEach
            val xs = verts.map { it.groupValues[1].toInt() }
            val ys = verts.map { it.groupValues[2].toInt() }
            val zs = verts.map { it.groupValues[3].toInt() }
            val avgR = verts.map { it.groupValues[4].toInt() }.average().toInt().coerceIn(0, 255)
            val avgG = verts.map { it.groupValues[5].toInt() }.average().toInt().coerceIn(0, 255)
            val avgB = verts.map { it.groupValues[6].toInt() }.average().toInt().coerceIn(0, 255)
            val color = (0xFFL shl 24) or (avgR.toLong() shl 16) or (avgG.toLong() shl 8) or avgB.toLong()
            result[name] = VtxMeshStat(
                sizeX = (xs.max() - xs.min()).coerceAtLeast(12).toFloat(),
                sizeY = (ys.max() - ys.min()).coerceAtLeast(12).toFloat(),
                sizeZ = (zs.max() - zs.min()).coerceAtLeast(12).toFloat(),
                colorArgb = color
            )
        }
        return result
    }

    private fun parseCCollisionPlatforms(text: String): List<TerrainPlatform> {
        val vertRegex = Regex("""COL_VERTEX\(\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*\)""")
        val verts = vertRegex.findAll(text).map {
            Triple(it.groupValues[1].toFloat(), it.groupValues[2].toFloat(), it.groupValues[3].toFloat())
        }.toList()
        if (verts.isEmpty()) return emptyList()

        val surfRegex = Regex("""COL_TRI_INIT\(\s*(SURFACE_[A-Z0-9_]+)\s*,\s*(\d+)\s*\)""")
        val triRegex = Regex("""COL_TRI\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*\)""")
        val platforms = mutableListOf<TerrainPlatform>()
        var currentSurf = com.example.data.SurfaceType.DEFAULT
        var triBuffer = mutableListOf<Triple<Int, Int, Int>>()

        fun flushBuffer() {
            if (triBuffer.isEmpty()) return
            // Group pairs of coplanar triangles into TerrainPlatforms
            triBuffer.chunked(2).forEachIndexed { idx, pair ->
                val pts = pair.flatMap { listOf(it.first, it.second, it.third) }.distinct().mapNotNull { verts.getOrNull(it) }
                if (pts.isNotEmpty()) {
                    val minX = pts.minOf { it.first }; val maxX = pts.maxOf { it.first }
                    val minZ = pts.minOf { it.third }; val maxZ = pts.maxOf { it.third }
                    val avgY = pts.map { it.second }.average().toFloat()
                    platforms += TerrainPlatform(
                        name = "Col ${platforms.size + 1}",
                        x = (minX + maxX) * 0.5f,
                        y = avgY,
                        z = (minZ + maxZ) * 0.5f,
                        width = (maxX - minX).coerceAtLeast(120f),
                        height = 60f,
                        depth = (maxZ - minZ).coerceAtLeast(120f),
                        surface = currentSurf,
                        colorArgb = currentSurf.defaultColor
                    )
                }
            }
            triBuffer.clear()
        }

        text.lineSequence().forEach { line ->
            surfRegex.find(line)?.let { m ->
                flushBuffer()
                val sName = m.groupValues[1]
                currentSurf = com.example.data.SurfaceType.entries.firstOrNull { it.sm64Constant == sName }
                    ?: com.example.data.SurfaceType.DEFAULT
            }
            triRegex.find(line)?.let { m ->
                triBuffer += Triple(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
            }
        }
        flushBuffer()
        return platforms
    }

    private data class RawParsedAnim(
        val name: String,
        val flags: Int,
        val yTransDivisor: Int,
        val startFrame: Int,
        val loopStart: Int,
        val loopEnd: Int,
        val tracksByIndex: Map<Int, List<com.example.data.Keyframe>>
    )

    private fun parseCAnimations(text: String): List<RawParsedAnim> {
        val valArrays = HashMap<String, List<Int>>()
        val idxArrays = HashMap<String, List<Int>>()
        val s16Regex = Regex("""s16\s+([a-zA-Z0-9_]+)\s*\[\s*\]\s*=\s*\{([^;]+)\};""", setOf(RegexOption.DOT_MATCHES_ALL))
        val u16Regex = Regex("""u16\s+([a-zA-Z0-9_]+)\s*\[\s*\]\s*=\s*\{([^;]+)\};""", setOf(RegexOption.DOT_MATCHES_ALL))
        val numToken = Regex("""0x[0-9A-Fa-f]+|-?\d+""")

        fun parseNums(body: String): List<Int> = numToken.findAll(body).map { m ->
            val s = m.value
            if (s.startsWith("0x", true)) s.drop(2).toIntOrNull(16)?.toShort()?.toInt() ?: 0
            else s.toIntOrNull() ?: 0
        }.toList()

        s16Regex.findAll(text).forEach { m -> valArrays[m.groupValues[1]] = parseNums(m.groupValues[2]) }
        u16Regex.findAll(text).forEach { m -> idxArrays[m.groupValues[1]] = parseNums(m.groupValues[2]).map { it and 0xFFFF } }

        val structRegex = Regex("""struct\s+Animation\s+([a-zA-Z0-9_]+)\s*=\s*\{([^}]+)\};""", setOf(RegexOption.DOT_MATCHES_ALL))
        return structRegex.findAll(text).mapNotNull { m ->
            val name = m.groupValues[1].take(24)
            val fields = m.groupValues[2].split(',').map { it.substringBefore("//").trim() }.filter { it.isNotEmpty() }
            if (fields.size < 8) return@mapNotNull null
            val flagStr = fields[0]
            var flags = 0
            if (flagStr.contains("NOLOOP")) flags = flags or com.example.data.AnimFlags.NOLOOP
            if (flagStr.contains("BACKWARD")) flags = flags or com.example.data.AnimFlags.BACKWARD
            if (flagStr.contains("HOR_TRANS")) flags = flags or com.example.data.AnimFlags.HOR_TRANS
            if (flagStr.contains("VERT_TRANS")) flags = flags or com.example.data.AnimFlags.VERT_TRANS
            val yDiv = fields[1].toIntOrNull() ?: 100
            val startF = fields[2].toIntOrNull() ?: 0
            val loopS = fields[3].toIntOrNull() ?: 0
            val loopE = (fields[4].toIntOrNull() ?: 30).coerceAtLeast(1)
            val vals = valArrays[fields[6]].orEmpty()
            val idxs = idxArrays[fields[7]].orEmpty()

            val tracks = LinkedHashMap<Int, List<com.example.data.Keyframe>>()
            var nodeIdx = 0
            var cursor = 0
            while (cursor + 5 < idxs.size && vals.isNotEmpty()) {
                val lenX = idxs[cursor].coerceAtLeast(1); val offX = idxs[cursor + 1]
                val lenY = idxs[cursor + 2].coerceAtLeast(1); val offY = idxs[cursor + 3]
                val lenZ = idxs[cursor + 4].coerceAtLeast(1); val offZ = idxs[cursor + 5]
                val count = maxOf(lenX, lenY, lenZ).coerceAtMost(24)
                val kfs = (0 until count).map { i ->
                    val rx = vals.getOrElse((offX + i.coerceAtMost(lenX - 1)).coerceAtLeast(0)) { 0 } * 360f / 65536f
                    val ry = vals.getOrElse((offY + i.coerceAtMost(lenY - 1)).coerceAtLeast(0)) { 0 } * 360f / 65536f
                    val rz = vals.getOrElse((offZ + i.coerceAtMost(lenZ - 1)).coerceAtLeast(0)) { 0 } * 360f / 65536f
                    val frame = if (count == 1) 0 else (i * loopE / (count - 1))
                    com.example.data.Keyframe(frame = frame, rx = rx, ry = ry, rz = rz)
                }
                if (kfs.any { it.rx != 0f || it.ry != 0f || it.rz != 0f }) {
                    tracks[nodeIdx] = kfs
                }
                nodeIdx++
                cursor += 6
            }
            RawParsedAnim(sanitizeSymbolName(name, "anim_imported"), flags, yDiv, startF, loopS, loopE, tracks)
        }.toList()
    }

    private fun parseCTextures(text: String): List<com.example.data.TextureAsset> {
        val result = mutableListOf<com.example.data.TextureAsset>()
        val numToken = Regex("""0x[0-9A-Fa-f]+""")
        val texRegex = Regex("""Texture\s+([a-zA-Z0-9_]+)\s*\[\s*\]\s*=\s*\{([^;]+)\};""", setOf(RegexOption.DOT_MATCHES_ALL))
        val tluts = HashMap<String, List<Int>>()
        val arrays = LinkedHashMap<String, List<Int>>()

        texRegex.findAll(text).forEach { m ->
            val name = m.groupValues[1]
            val words = numToken.findAll(m.groupValues[2]).mapNotNull { it.value.drop(2).toIntOrNull(16) }.toList()
            if (name.endsWith("_tlut", ignoreCase = true)) {
                tluts[name.removeSuffix("_tlut").lowercase()] = words
            } else if (words.isNotEmpty()) {
                arrays[name] = words
            }
        }

        fun rgba16ToHex(w: Int): String {
            if ((w and 1) == 0 && w == 0) return "00000000"
            val r = (((w shr 11) and 0x1F) * 255 / 31).coerceIn(0, 255)
            val g = (((w shr 6) and 0x1F) * 255 / 31).coerceIn(0, 255)
            val b = (((w shr 1) and 0x1F) * 255 / 31).coerceIn(0, 255)
            return "%02X%02X%02X".format(r, g, b)
        }

        arrays.forEach { (rawName, data) ->
            val lower = rawName.lowercase()
            val (pixels, fmt) = when {
                lower.endsWith("_ci4") -> {
                    val base = lower.removeSuffix("_ci4")
                    val pal = tluts[base].orEmpty()
                    if (pal.isEmpty()) return@forEach
                    val expanded = data.flatMap { b ->
                        listOf(pal.getOrElse((b shr 4) and 0xF) { 0 }, pal.getOrElse(b and 0xF) { 0 })
                    }.map(::rgba16ToHex)
                    expanded to "CI4"
                }
                lower.endsWith("_ci8") -> {
                    val base = lower.removeSuffix("_ci8")
                    val pal = tluts[base].orEmpty()
                    if (pal.isEmpty()) return@forEach
                    val expanded = data.map { idx -> rgba16ToHex(pal.getOrElse(idx and 0xFF) { 0 }) }
                    expanded to "CI8"
                }
                else -> data.map(::rgba16ToHex) to "RGBA16"
            }
            val side = when (pixels.size) {
                256 -> 16
                1024 -> 32
                4096 -> 64
                else -> 16
            }
            val padded = if (pixels.size >= side * side) pixels.take(side * side)
            else pixels + List(side * side - pixels.size) { "0F172A" }
            val cleanName = rawName
                .removeSuffix("_rgba16").removeSuffix("_ci4").removeSuffix("_ci8")
                .take(20)
            result += com.example.data.TextureAsset(
                name = sanitizeSymbolName(cleanName, "tex_${result.size}"),
                width = side,
                height = side,
                format = fmt,
                pixelsHex = padded
            )
        }
        return result
    }

    private fun parseMovesetLua(text: String): List<com.example.data.MovesetAction> {
        val actRegex = Regex("""(ACT_[A-Z0-9_]+)\s*=\s*allocate_mario_action""")
        val matches = actRegex.findAll(text).toList()
        if (matches.isEmpty()) return emptyList()
        val btn = Regex("""(Y_BUTTON|X_BUTTON|B_BUTTON|Z_TRIG|L_TRIG|A_BUTTON)""").find(text)?.value ?: "Y_BUTTON"
        val snd = Regex("""(CHAR_SOUND_[A-Z0-9_]+)""").find(text)?.value ?: "CHAR_SOUND_HOOHOO"
        val fVel = Regex("""forwardVel\s*=\s*(-?\d+(?:\.\d+)?)""").find(text)?.groupValues?.get(1)?.toFloatOrNull() ?: 48f
        val yVel = Regex("""vel\.y\s*=\s*(-?\d+(?:\.\d+)?)""").find(text)?.groupValues?.get(1)?.toFloatOrNull() ?: 16f
        return matches.map { m ->
            val actId = m.groupValues[1]
            com.example.data.MovesetAction(
                name = actId.removePrefix("ACT_").replace('_', ' ').lowercase()
                    .replaceFirstChar { it.uppercase() }.take(20),
                actionId = actId,
                triggerButton = btn,
                forwardVel = fVel,
                upwardVel = yVel,
                soundRef = snd,
                luaCode = text.trim()
            )
        }
    }

    private fun parseRawLevelScript(baseName: String, bytes: ByteArray): StudioProject {
        val objects = mutableListOf<LevelObject>()
        var offset = 0
        while (offset + 2 <= bytes.size && objects.size < 64) {
            val cmd = bytes[offset].toInt() and 0xFF
            val len = bytes[offset + 1].toInt() and 0xFF
            if (len < 4 || offset + len > bytes.size) break
            if (cmd == 0x24 && len >= 16) {
                val b = ByteBuffer.wrap(bytes, offset, len).order(ByteOrder.BIG_ENDIAN)
                objects += LevelObject(
                    name = "Obj ${objects.size + 1}",
                    modelId = "MODEL_YELLOW_COIN",
                    behavior = "bhvYellowCoin",
                    x = b.getShort(4).toFloat(),
                    y = b.getShort(6).toFloat(),
                    z = b.getShort(8).toFloat(),
                    rx = b.getShort(10).toFloat(),
                    ry = b.getShort(12).toFloat(),
                    rz = b.getShort(14).toFloat()
                )
            }
            if (cmd == 0x02) break
            offset += len
        }
        return StudioProject(
            name = "$baseName (Imported)",
            symbolName = sanitizeSymbolName(baseName, "imported_level"),
            type = ProjectType.LEVEL,
            notes = "Decoded ${objects.size} raw SM64 level commands (${bytes.size} bytes).",
            level = LevelDocument(
                platforms = listOf(TerrainPlatform(name = "Base Platform", width = 800f, height = 80f, depth = 800f)),
                objects = objects,
                warps = listOf(WarpNode())
            )
        )
    }

    private fun mapMacroPreset(preset: String): Pair<String, String> {
        val p = preset.lowercase()
        return when {
            "red_coin" in p -> "MODEL_RED_COIN" to "bhvRedCoin"
            "blue_coin" in p -> "MODEL_BLUE_COIN" to "bhvBlueCoin"
            "coin" in p -> "MODEL_YELLOW_COIN" to "bhvYellowCoin"
            "star" in p -> "MODEL_STAR" to "bhvStar"
            "goomba" in p -> "MODEL_GOOMBA" to "bhvGoomba"
            "koopa" in p -> "MODEL_KOOPA_WITH_SHELL" to "bhvKoopa"
            "bobomb_buddy" in p -> "MODEL_BOBOMB_BUDDY" to "bhvBobombBuddy"
            "bobomb" in p -> "MODEL_BLACK_BOBOMB" to "bhvBobomb"
            "boo" in p -> "MODEL_BOO" to "bhvBoo"
            "thwomp" in p -> "MODEL_THWOMP" to "bhvThwomp"
            "box" in p -> "MODEL_EXCLAMATION_BOX" to "bhvExclamationBox"
            "1up" in p -> "MODEL_1UP" to "bhv1Up"
            "heart" in p -> "MODEL_HEART" to "bhvRecoveryHeart"
            "sign" in p -> "MODEL_WOODEN_SIGNPOST" to "bhvMessagePanel"
            else -> "MODEL_YELLOW_COIN" to "bhvYellowCoin"
        }
    }

    /**
     * Scans a root Document Tree folder containing separate subfolders per level's C sources
     * (e.g. my_levels/bob/{script.c,leveldata.c,areas/1/collision.inc.c}, my_levels/wf/...).
     * Uses zero-permission SAF DocumentsContract.
     */
    fun scanLevelGroupFolder(context: Context, treeUri: Uri): Result<List<ScannedLevelCandidate>> = runCatching {
        val resolver = context.contentResolver
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootChildrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)

        data class DocChild(val id: String, val name: String, val isDir: Boolean)

        fun listChildren(parentDocId: String): List<DocChild> {
            val childUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val cols = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            val out = mutableListOf<DocChild>()
            resolver.query(childUri, cols, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0) ?: continue
                    val name = c.getString(1) ?: "item"
                    val mime = c.getString(2) ?: ""
                    out += DocChild(id, name, mime == DocumentsContract.Document.MIME_TYPE_DIR)
                }
            }
            return out
        }

        fun collectCSourceFiles(docId: String, depth: Int, acc: MutableList<Pair<String, String>>, charBudget: IntArray) {
            if (depth > 4 || acc.size >= 80 || charBudget[0] <= 0) return
            listChildren(docId).forEach { child ->
                if (child.isDir) {
                    collectCSourceFiles(child.id, depth + 1, acc, charBudget)
                } else {
                    val lower = child.name.lowercase()
                    if (lower.endsWith(".c") || lower.endsWith(".h")) {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, child.id)
                        val text = runCatching {
                            resolver.openInputStream(docUri)?.use { input ->
                                input.bufferedReader(Charsets.UTF_8).readText()
                            }
                        }.getOrNull()
                        if (!text.isNullOrBlank()) {
                            val slice = text.take(charBudget[0])
                            acc += child.name to slice
                            charBudget[0] -= slice.length
                        }
                    }
                }
            }
        }

        fun buildCandidate(folderName: String, folderId: String): ScannedLevelCandidate? {
            val collected = mutableListOf<Pair<String, String>>()
            val budget = intArrayOf(600_000)
            collectCSourceFiles(folderId, 0, collected, budget)
            if (collected.isEmpty()) return null
            val combined = collected.joinToString("\n") { (fname, body) -> "// FILE: $fname\n$body" }
            val parsed = importFromText(folderName, combined)
            val sym = sanitizeSymbolName(folderName, "level_base")
            val asLevel = if (parsed.level != null) {
                parsed.copy(
                    id = newId(),
                    name = folderName,
                    symbolName = sym,
                    type = ProjectType.LEVEL,
                    level = parsed.level.copy(levelId = "LEVEL_${sym.uppercase()}")
                )
            } else {
                // Ensure folder with geo/vtx C files still becomes a valid base LevelDocument
                val platforms = parseCCollisionPlatforms(combined).ifEmpty {
                    listOf(
                        TerrainPlatform(
                            name = "$folderName Base",
                            width = 1200f,
                            height = 80f,
                            depth = 1200f,
                            surface = SurfaceType.GRASS,
                            colorArgb = SurfaceType.GRASS.defaultColor
                        )
                    )
                }
                StudioProject(
                    id = newId(),
                    name = folderName,
                    symbolName = sym,
                    type = ProjectType.LEVEL,
                    notes = "Imported C source folder '$folderName' (${collected.size} file(s)).",
                    level = LevelDocument(
                        levelId = "LEVEL_${sym.uppercase()}",
                        platforms = platforms,
                        warps = listOf(WarpNode())
                    )
                )
            }
            return ScannedLevelCandidate(
                folderName = folderName,
                fileCount = collected.size,
                project = asLevel
            )
        }

        val topChildren = listChildren(rootDocId)
        val topDirs = topChildren.filter { it.isDir && !it.name.startsWith(".") }
        val candidates = mutableListOf<ScannedLevelCandidate>()

        // If user picked a parent folder containing a single `levels/` folder, unwrap `levels/`
        val effectiveDirs = if (topDirs.size == 1 && topDirs.first().name.equals("levels", ignoreCase = true) &&
            topChildren.none { !it.isDir && it.name.lowercase().endsWith(".c") }
        ) {
            listChildren(topDirs.first().id).filter { it.isDir && !it.name.startsWith(".") }
        } else {
            topDirs
        }

        effectiveDirs.sortedBy { it.name.lowercase() }.take(40).forEach { dir ->
            buildCandidate(dir.name, dir.id)?.let { candidates += it }
        }

        // If no level subfolders contained C files, check if the picked folder itself is a single level C folder
        if (candidates.isEmpty()) {
            val fallbackName = rootDocId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Custom Level" }
            buildCandidate(fallbackName, rootDocId)?.let { candidates += it }
        }

        require(candidates.isNotEmpty()) {
            "No level folders with .c or .h files found in the selected directory."
        }
        candidates
    }
}
