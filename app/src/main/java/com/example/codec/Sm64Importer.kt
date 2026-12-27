package com.example.codec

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
import com.example.data.TerrainPlatform
import com.example.data.WarpNode
import com.example.data.sanitizeSymbolName
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream

object Sm64Importer {
    fun importFromBytes(fileName: String, bytes: ByteArray): Result<StudioProject> = runCatching {
        val baseName = fileName.substringBeforeLast('.').ifBlank { "Imported Asset" }
        val lower = fileName.lowercase()

        // 1. Check ZIP / DynOS .bin archive (PK header)
        if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
            return@runCatching importFromZip(baseName, bytes)
        }

        // 2. Check lossless CoopForge trailer (.lvl CFGL / .bin CFGA)
        if (bytes.size >= 16) {
            val tail = String(bytes, bytes.size - 4, 4, Charsets.US_ASCII)
            if (tail == Sm64Codecs.MAGIC_LEVEL || tail == Sm64Codecs.MAGIC_ACTOR) {
                val len = ByteBuffer.wrap(bytes, bytes.size - 8, 4).order(ByteOrder.BIG_ENDIAN).int
                val jsonStart = bytes.size - 8 - len
                if (len > 2 && jsonStart >= 0) {
                    val jsonText = String(bytes, jsonStart, len, Charsets.UTF_8)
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
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val n = entry.name.lowercase()
                if (!entry.isDirectory) {
                    if (n.endsWith("coopforge_project.json") || n.endsWith(".json")) {
                        foundJson = zis.readBytes().toString(Charsets.UTF_8)
                    } else if (n.endsWith(".c") || n.endsWith(".lua")) {
                        cFiles.appendLine(zis.readBytes().toString(Charsets.UTF_8))
                    }
                }
                entry = zis.nextEntry
            }
        }
        if (foundJson != null) {
            return StudioJson.decodeProject(foundJson!!).copy(
                id = com.example.data.newId(),
                name = "$baseName (Imported)",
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

    private fun importFromText(baseName: String, text: String): StudioProject {
        val sym = sanitizeSymbolName(baseName, "imported_mod")
        // Detect Level Script OBJECT / WARP_NODE macros
        val objectRegex = Regex("""OBJECT\(\s*([A-Z0-9_]+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(0x[0-9A-Fa-f]+|\d+)\s*,\s*([a-zA-Z0-9_]+)\s*\)""")
        val warpRegex = Regex("""WARP_NODE\(\s*(0x[0-9A-Fa-f]+|\d+)\s*,\s*([A-Z0-9_]+)\s*,\s*(\d+)\s*,\s*(0x[0-9A-Fa-f]+|\d+)\s*,\s*([A-Z0-9_]+)\s*\)""")
        val objMatches = objectRegex.findAll(text).toList()
        if (objMatches.isNotEmpty() || text.contains("INIT_LEVEL")) {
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
            return StudioProject(
                name = "$baseName (Imported)",
                symbolName = sym,
                type = ProjectType.LEVEL,
                notes = "Parsed ${objs.size} objects & ${warps.size} warps from C source.",
                level = LevelDocument(
                    levelId = "LEVEL_${sym.uppercase()}",
                    platforms = listOf(TerrainPlatform(name = "Base Floor", width = 1000f, height = 80f, depth = 1000f)),
                    objects = objs,
                    warps = warps.ifEmpty { listOf(WarpNode()) }
                )
            )
        }

        // Detect Geo Layout GEO_ANIMATED_PART macros
        val geoRegex = Regex("""GEO_ANIMATED_PART\(\s*([A-Z_]+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*([a-zA-Z0-9_]+)\s*\)""")
        val geoMatches = geoRegex.findAll(text).toList()
        if (geoMatches.isNotEmpty() || text.contains("character_add")) {
            val isCs = text.contains("character_add")
            val nodes = mutableListOf(
                GeoNode(id = "imp_root", parentId = null, name = "root", type = GeoNodeType.SHADOW, meshShape = MeshShape.NONE)
            )
            geoMatches.forEachIndexed { idx, m ->
                nodes += GeoNode(
                    id = "imp_node_$idx",
                    parentId = if (idx == 0) "imp_root" else "imp_node_0",
                    name = m.groupValues[5].removeSuffix("_mesh").takeLast(16).ifBlank { "part_$idx" },
                    type = GeoNodeType.ANIMATED_PART,
                    offsetX = m.groupValues[2].toFloatOrNull() ?: 0f,
                    offsetY = m.groupValues[3].toFloatOrNull() ?: 0f,
                    offsetZ = m.groupValues[4].toFloatOrNull() ?: 0f,
                    meshShape = if (m.groupValues[5] == "NULL") MeshShape.NONE else MeshShape.CUBE,
                    colorArgb = if (idx % 2 == 0) 0xFF38BDF8 else 0xFFF59E0B
                )
            }
            return StudioProject(
                name = "$baseName (Imported)",
                symbolName = sym,
                type = if (isCs) ProjectType.CHAR_SELECT else ProjectType.ACTOR,
                notes = if (isCs) "Imported from Character Select Lua script." else "Parsed ${geoMatches.size} geo nodes.",
                actor = ActorDocument(
                    geoNodes = if (nodes.size > 1) nodes else StudioTemplates.buildHumanoidRig()
                )
            )
        }

        return StudioProject(
            name = "$baseName (Imported)",
            symbolName = sym,
            type = ProjectType.ACTOR,
            notes = "Imported text snippet (${text.length} chars).",
            actor = ActorDocument(geoNodes = StudioTemplates.buildHumanoidRig())
        )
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
}
