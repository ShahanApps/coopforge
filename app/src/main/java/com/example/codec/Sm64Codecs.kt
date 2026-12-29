package com.example.codec

import com.example.audio.VoiceSynthEngine
import com.example.data.ActorDocument
import com.example.data.AnimationClip
import com.example.data.AnimFlags
import com.example.data.LevelDocument
import com.example.data.MovesetAction
import com.example.data.ProjectType
import com.example.data.StudioJson
import com.example.data.StudioProject
import com.example.data.buildMovesetLua
import com.example.data.degreesToN64S16
import com.example.data.formatN64HexAngle
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.Deflater
import java.util.zip.Inflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class PackStats(
    val rawBytes: Int,
    val compactBytes: Int,
    val savedPercent: Int,
    val sharedMeshes: Int,
    val dedupedTextures: Int,
    val sharedAnimWords: Int,
    val dedupedLevelVerts: Int
)

object Sm64Codecs {
    const val MAGIC_LEVEL = "CFGL"
    const val MAGIC_ACTOR = "CFGA"
    const val FLAG_BIG_ENDIAN = 0x01
    const val FLAG_COMPRESSED_FOOTER = 0x02

    fun deflateCompress(bytes: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(bytes)
        deflater.finish()
        val out = ByteArrayOutputStream(bytes.size / 2 + 32)
        val buffer = ByteArray(4096)
        while (!deflater.finished()) {
            val count = deflater.deflate(buffer)
            if (count > 0) out.write(buffer, 0, count)
        }
        deflater.end()
        return out.toByteArray()
    }

    fun inflateDecompress(bytes: ByteArray): ByteArray {
        val inflater = Inflater()
        inflater.setInput(bytes)
        val out = ByteArrayOutputStream(bytes.size * 3 + 64)
        val buffer = ByteArray(4096)
        while (!inflater.finished()) {
            val count = inflater.inflate(buffer)
            if (count == 0 && (inflater.needsInput() || inflater.needsDictionary())) break
            if (count > 0) out.write(buffer, 0, count)
        }
        inflater.end()
        return out.toByteArray()
    }

    private fun stripEmbeddedVoicePayloads(project: StudioProject): StudioProject {
        val actor = project.actor ?: return project
        val strippedSlots = actor.voicePack.slots.map { slot ->
            if (slot.enabled && slot.customAudioBase64 != null) slot.copy(customAudioBase64 = null) else slot
        }
        return project.copy(actor = actor.copy(voicePack = actor.voicePack.copy(slots = strippedSlots)))
    }

    fun encodeLevelBinary(
        project: StudioProject,
        bigEndian: Boolean = true,
        compactHd: Boolean = true
    ): ByteArray {
        val level = project.level ?: LevelDocument()
        val order = if (bigEndian) ByteOrder.BIG_ENDIAN else ByteOrder.LITTLE_ENDIAN
        val scriptOut = ByteArrayOutputStream()

        fun writeCmd(bytes: ByteArray) = scriptOut.write(bytes)
        fun buf(size: Int) = ByteBuffer.allocate(size).order(order)

        // 0x17 AREA (length 8)
        writeCmd(buf(8).put(0x17).put(0x08).put(level.areaId.toByte()).put(0x00).putInt(0x07000000).array())
        // 0x1F MARIO (length 8)
        writeCmd(buf(8).put(0x1F).put(0x08).put(0x01).put(0x00).putInt(0x00000001).array())

        // 0x24 OBJECT (length 24)
        level.objects.forEachIndexed { idx, obj ->
            writeCmd(
                buf(24)
                    .put(0x24).put(0x18).put(obj.actMask.toByte()).put((idx and 0xFF).toByte())
                    .putShort(obj.x.toInt().toShort())
                    .putShort(obj.y.toInt().toShort())
                    .putShort(obj.z.toInt().toShort())
                    .putShort(obj.rx.toInt().toShort())
                    .putShort(obj.ry.toInt().toShort())
                    .putShort(obj.rz.toInt().toShort())
                    .putInt(obj.bhvParams.toInt())
                    .putInt(0x13000000 + (idx * 0x20))
                    .array()
            )
        }

        // 0x26 WARP_NODE (length 8)
        level.warps.forEach { w ->
            writeCmd(
                buf(8)
                    .put(0x26).put(0x08)
                    .put((w.id and 0xFF).toByte())
                    .put(0x01)
                    .put((w.destArea and 0xFF).toByte())
                    .put((w.destNode and 0xFF).toByte())
                    .putShort(if (w.checkpoint) 0x80 else 0x00)
                    .array()
            )
        }

        // 0x2E TERRAIN (length 8)
        writeCmd(buf(8).put(0x2E).put(0x08).putShort(0).putInt(0x07001000).array())
        // 0x02 END_LEVEL (length 4)
        writeCmd(buf(4).put(0x02).put(0x04).putShort(0).array())

        // Collision platforms summary block
        val colBuf = buf(4 + level.platforms.size * 16)
        colBuf.putInt(level.platforms.size)
        level.platforms.forEach { p ->
            colBuf.putShort(p.x.toInt().toShort())
            colBuf.putShort(p.y.toInt().toShort())
            colBuf.putShort(p.z.toInt().toShort())
            colBuf.putShort(p.width.toInt().toShort())
            colBuf.putShort(p.height.toInt().toShort())
            colBuf.putShort(p.depth.toInt().toShort())
            colBuf.putInt(p.surface.ordinal)
        }

        val rawFooter = StudioJson.encodeProject(project).toByteArray(Charsets.UTF_8)
        val compressedFooter = if (compactHd) deflateCompress(rawFooter) else rawFooter
        val useCompressed = compactHd && compressedFooter.size < rawFooter.size
        val footerBytes = if (useCompressed) compressedFooter else rawFooter
        val flags = (if (bigEndian) FLAG_BIG_ENDIAN else 0) or (if (useCompressed) FLAG_COMPRESSED_FOOTER else 0)

        val out = ByteArrayOutputStream()
        val dos = DataOutputStream(out)
        val scriptBytes = scriptOut.toByteArray()
        val colBytes = colBuf.array()

        dos.write(scriptBytes)
        dos.write(colBytes)
        // Lossless CoopForge trailer (Deflate-9 compressed when compactHd is on)
        dos.write(MAGIC_LEVEL.toByteArray(Charsets.US_ASCII))
        dos.write(flags)
        dos.writeInt(scriptBytes.size)
        dos.writeInt(colBytes.size)
        dos.write(footerBytes)
        dos.writeInt(footerBytes.size)
        dos.write(MAGIC_LEVEL.toByteArray(Charsets.US_ASCII))
        dos.flush()
        return out.toByteArray()
    }

    fun encodeActorBinary(
        project: StudioProject,
        bigEndian: Boolean = true,
        compactHd: Boolean = true
    ): ByteArray {
        val actor = project.actor ?: ActorDocument()
        val order = if (bigEndian) ByteOrder.BIG_ENDIAN else ByteOrder.LITTLE_ENDIAN
        val geoOut = ByteArrayOutputStream()
        fun buf(size: Int) = ByteBuffer.allocate(size).order(order)

        geoOut.write(buf(4).put(0x0B).put(0).putShort(0).array())
        geoOut.write(buf(4).put(0x04).put(0).putShort(0).array())

        actor.geoNodes.forEach { node ->
            val opcode: Byte = when (node.type.name) {
                "ANIMATED_PART" -> 0x13
                "DISPLAY_LIST" -> 0x15
                "TRANSLATE_ROTATE" -> 0x10
                "SWITCH_CASE" -> 0x0E
                "BILLBOARD" -> 0x11
                "SHADOW" -> 0x16
                "SCALE" -> 0x1D
                else -> 0x0B
            }
            geoOut.write(
                buf(16)
                    .put(opcode)
                    .put(node.drawLayer.id.toByte())
                    .putShort(node.offsetX.toInt().toShort())
                    .putShort(node.offsetY.toInt().toShort())
                    .putShort(node.offsetZ.toInt().toShort())
                    .putShort((node.sizeX * node.scale).toInt().toShort())
                    .putShort((node.sizeY * node.scale).toInt().toShort())
                    .putShort((node.sizeZ * node.scale).toInt().toShort())
                    .putShort((node.colorArgb and 0xFFFF).toShort())
                    .array()
            )
        }
        geoOut.write(buf(4).put(0x05).put(0).putShort(0).array())
        geoOut.write(buf(4).put(0x01).put(0).putShort(0).array())

        // Encode SM64 Animation struct blocks with optional Render96-style value pooling
        val animOut = ByteArrayOutputStream()
        animOut.write(buf(4).putInt(actor.animations.size).array())
        actor.animations.forEach { clip ->
            val values = mutableListOf<Short>()
            val indices = mutableListOf<Int>()
            val valuePool = HashMap<List<Short>, Int>()

            fun internSequence(seq: List<Short>): Pair<Int, Int> {
                if (!compactHd) {
                    val start = values.size
                    values.addAll(seq)
                    return start to seq.size
                }
                val collapsed = if (seq.all { it == seq.first() }) listOf(seq.first()) else seq
                val existing = valuePool[collapsed]
                if (existing != null) return existing to collapsed.size
                val start = values.size
                values.addAll(collapsed)
                valuePool[collapsed] = start
                return start to collapsed.size
            }

            actor.geoNodes.forEach { node ->
                val track = clip.tracks[node.id].orEmpty().sortedBy { it.frame }
                if (track.isEmpty()) {
                    val (zeroIdx, zeroLen) = internSequence(listOf(0))
                    repeat(3) { indices += zeroIdx; indices += zeroLen }
                } else {
                    val (rxStart, rxLen) = internSequence(track.map { degreesToN64S16(it.rx).toShort() })
                    val (ryStart, ryLen) = internSequence(track.map { degreesToN64S16(it.ry).toShort() })
                    val (rzStart, rzLen) = internSequence(track.map { degreesToN64S16(it.rz).toShort() })
                    indices += rxStart; indices += rxLen
                    indices += ryStart; indices += ryLen
                    indices += rzStart; indices += rzLen
                }
            }
            animOut.write(
                buf(20)
                    .putShort(clip.flags.toShort())
                    .putShort(clip.animYTransDivisor.toShort())
                    .putShort(clip.startFrame.toShort())
                    .putShort(clip.loopStart.toShort())
                    .putShort(clip.loopEnd.toShort())
                    .putShort(actor.geoNodes.size.toShort())
                    .putInt(values.size)
                    .putInt(indices.size)
                    .array()
            )
            val valBuf = buf(values.size * 2)
            values.forEach { valBuf.putShort(it) }
            animOut.write(valBuf.array())
            val idxBuf = buf(indices.size * 2)
            indices.forEach { idxBuf.putShort(it.toShort()) }
            animOut.write(idxBuf.array())
        }

        val rawFooter = StudioJson.encodeProject(project).toByteArray(Charsets.UTF_8)
        val compressedFooter = if (compactHd) deflateCompress(rawFooter) else rawFooter
        val useCompressed = compactHd && compressedFooter.size < rawFooter.size
        val footerBytes = if (useCompressed) compressedFooter else rawFooter
        val flags = (if (bigEndian) FLAG_BIG_ENDIAN else 0) or (if (useCompressed) FLAG_COMPRESSED_FOOTER else 0)

        val out = ByteArrayOutputStream()
        val dos = DataOutputStream(out)
        val geoBytes = geoOut.toByteArray()
        val animBytes = animOut.toByteArray()

        dos.write(geoBytes)
        dos.write(animBytes)
        dos.write(MAGIC_ACTOR.toByteArray(Charsets.US_ASCII))
        dos.write(flags)
        dos.writeInt(geoBytes.size)
        dos.writeInt(animBytes.size)
        dos.write(footerBytes)
        dos.writeInt(footerBytes.size)
        dos.write(MAGIC_ACTOR.toByteArray(Charsets.US_ASCII))
        dos.flush()
        return out.toByteArray()
    }

    fun generateSourceFiles(project: StudioProject, compactHd: Boolean = true): Map<String, String> = when (project.type) {
        ProjectType.LEVEL -> generateLevelC(project, compactHd)
        ProjectType.ACTOR, ProjectType.ANIMATION -> generateActorC(project, compactHd) + buildOptionalActorExtras(project, compactHd)
        ProjectType.VOICE_PACK -> mapOf(
            "voice_table.lua" to generateVoiceTableLua(project),
            "README.txt" to "Drop sound/*.wav next to main.lua and register with Character Select."
        )
        ProjectType.CHAR_SELECT -> generateActorC(project, compactHd) + buildOptionalActorExtras(project, compactHd) + mapOf(
            "main.lua" to generateCharSelectMainLua(project),
            "textures/README_icon.txt" to "Add a 32x32 or 64x64 RGBA PNG named ${project.actor?.charSelect?.iconFileName ?: "${project.symbolName}_icon.png"} here."
        )
        ProjectType.MOD_PACK, ProjectType.ROM_PORT -> ModPackCodec.collectTextEntries(project, compactHd)
    }

    private fun buildOptionalActorExtras(project: StudioProject, compactHd: Boolean): Map<String, String> {
        val actor = project.actor ?: return emptyMap()
        val extras = mutableMapOf<String, String>()
        if (actor.textures.isNotEmpty()) {
            extras["actors/${project.symbolName}/textures.inc.c"] = generateTexturesC(project, compactHd)
        }
        if (actor.movesets.isNotEmpty()) {
            extras["moveset.lua"] = generateMovesetLua(project)
        }
        return extras
    }

    fun generateTexturesC(project: StudioProject, compactHd: Boolean = true): String {
        val sym = project.symbolName
        val textures = project.actor?.textures.orEmpty()
        val seenHashes = HashMap<String, String>()
        return buildString {
            appendLine("// Generated by CoopForge Texture Maker for sm64coopdx (${if (compactHd) "Compact HD CI4/CI8 + dedup" else "Uncompressed RGBA16"})")
            textures.forEach { tex ->
                val hash = if (compactHd) TextureScriptEngine.textureContentHash(tex) else ""
                val existingName = if (compactHd) seenHashes[hash] else null
                if (existingName != null) {
                    appendLine("// Alias: ${tex.name} reuses identical texture data from $existingName")
                    appendLine("#define ${sym}_${tex.name}_data ${sym}_${existingName}_data")
                } else {
                    if (compactHd) seenHashes[hash] = tex.name
                    appendLine(TextureScriptEngine.generateOptimizedTextureC(sym, tex, compactHd))
                }
            }
        }
    }

    fun generateMovesetLua(project: StudioProject): String {
        val sym = project.symbolName
        val moves = project.actor?.movesets.orEmpty()
        return buildString {
            appendLine("-- Custom Moveset for ${project.name} (sm64coopdx)")
            appendLine("-- Generated by CoopForge Moveset Maker")
            appendLine()
            moves.forEach { mv ->
                val code = mv.luaCode.ifBlank { buildMovesetLua(sym, mv) }
                appendLine(code.trimEnd())
                appendLine()
            }
        }
    }

    data class ModCheckItem(
        val label: String,
        val detail: String,
        val passed: Boolean,
        val severity: String // "OK", "WARN", "ERROR"
    )

    fun validateMod(project: StudioProject): List<ModCheckItem> {
        val checks = mutableListOf<ModCheckItem>()
        if (project.actor != null) {
            val actor = project.actor
            val cs = actor.charSelect
            checks += ModCheckItem(
                label = "Geo Skeleton",
                detail = "${actor.geoNodes.size} bones defined",
                passed = actor.geoNodes.isNotEmpty(),
                severity = if (actor.geoNodes.isNotEmpty()) "OK" else "ERROR"
            )
            checks += ModCheckItem(
                label = "Animations",
                detail = "${actor.animations.size} clip(s) ready",
                passed = actor.animations.isNotEmpty(),
                severity = if (actor.animations.isNotEmpty()) "OK" else "WARN"
            )
            val enabledVoices = actor.voicePack.slots.count { it.enabled }
            checks += ModCheckItem(
                label = "Voice Slots",
                detail = "$enabledVoices CHAR_SOUND_* entries enabled",
                passed = enabledVoices > 0,
                severity = if (enabledVoices > 0) "OK" else "WARN"
            )
            checks += ModCheckItem(
                label = "Custom Textures",
                detail = if (actor.textures.isEmpty()) "None yet (optional)" else "${actor.textures.size} PNG + indexed CI4/CI8 texture(s)",
                passed = actor.textures.isNotEmpty(),
                severity = if (actor.textures.isNotEmpty()) "OK" else "WARN"
            )
            val movesLua = generateMovesetLua(project)
            val funcCount = Regex("\\bfunction\\b").findAll(movesLua).count()
            val ifCount = Regex("\\bif\\b").findAll(movesLua).count()
            val endCount = Regex("\\bend\\b").findAll(movesLua).count()
            val balanced = actor.movesets.isEmpty() || (endCount >= funcCount)
            checks += ModCheckItem(
                label = "Moveset Lua Syntax",
                detail = if (actor.movesets.isEmpty()) "No custom movesets yet" else "${actor.movesets.size} move(s) · $funcCount fn / $ifCount if / $endCount end",
                passed = balanced,
                severity = if (balanced) "OK" else "ERROR"
            )
            val validHex = listOf(cs.palette.cap, cs.palette.shirt, cs.palette.pants, cs.palette.gloves, cs.palette.shoes, cs.palette.hair, cs.palette.skin)
                .all { it.trim().removePrefix("#").matches(Regex("^[0-9A-Fa-f]{6}$")) }
            checks += ModCheckItem(
                label = "[CS] Palette Hex",
                detail = if (validHex) "All 7 slots valid RGB hex" else "One or more hex codes invalid",
                passed = validHex,
                severity = if (validHex) "OK" else "ERROR"
            )
        } else if (project.level != null) {
            val l = project.level
            checks += ModCheckItem("Terrain Platforms", "${l.platforms.size} collision platform(s)", l.platforms.isNotEmpty(), if (l.platforms.isNotEmpty()) "OK" else "ERROR")
            checks += ModCheckItem("Placed Objects", "${l.objects.size} SM64 object(s)", l.objects.isNotEmpty(), if (l.objects.isNotEmpty()) "OK" else "WARN")
            checks += ModCheckItem("Warps", "${l.warps.size} warp node(s)", l.warps.isNotEmpty(), if (l.warps.isNotEmpty()) "OK" else "WARN")
        }
        return checks
    }

    fun generateLevelC(project: StudioProject, compactHd: Boolean = true): Map<String, String> {
        val sym = project.symbolName
        val lvl = project.level ?: LevelDocument()

        val scriptC = buildString {
            appendLine("#include <ultra64.h>")
            appendLine("#include \"sm64.h\"")
            appendLine("#include \"level_commands.h\"")
            appendLine("#include \"levels/$sym/header.h\"")
            appendLine()
            appendLine("const LevelScript level_${sym}_entry[] = {")
            appendLine("    INIT_LEVEL(),")
            appendLine("    AREA(${lvl.areaId}, ${sym}_area_${lvl.areaId}_geo),")
            appendLine("        MARIO(MODEL_MARIO, 0x00000001, bhvMario),")
            lvl.objects.forEach { o ->
                val params = "0x" + (o.bhvParams and 0xFFFFFFFFL).toString(16).uppercase().padStart(8, '0')
                appendLine("        OBJECT(${o.modelId}, ${o.x.toInt()}, ${o.y.toInt()}, ${o.z.toInt()}, ${o.rx.toInt()}, ${o.ry.toInt()}, ${o.rz.toInt()}, $params, ${o.behavior}),")
            }
            lvl.warps.forEach { w ->
                val idHex = "0x" + w.id.toString(16).uppercase().padStart(2, '0')
                val destHex = "0x" + w.destNode.toString(16).uppercase().padStart(2, '0')
                val flag = if (w.checkpoint) "WARP_CHECKPOINT" else "WARP_NO_CHECKPOINT"
                appendLine("        WARP_NODE($idHex, ${w.destLevel}, ${w.destArea}, $destHex, $flag),")
            }
            appendLine("        TERRAIN(${sym}_area_${lvl.areaId}_collision),")
            appendLine("        SET_BACKGROUND_MUSIC(0x00, ${lvl.musicSeq}),")
            appendLine("    END_AREA(),")
            appendLine("    MARIO_POS(${lvl.areaId}, ${lvl.marioYaw.toInt()}, ${lvl.marioSpawn.x.toInt()}, ${lvl.marioSpawn.y.toInt()}, ${lvl.marioSpawn.z.toInt()}),")
            appendLine("    EXIT(),")
            appendLine("};")
        }

        val colC = buildString {
            appendLine("// Generated by CoopForge for sm64coopdx (${if (compactHd) "Deduplicated vertices & surface batches" else "Raw triangles"})")
            if (lvl.upscaleFactor > 1 || lvl.upscaleStyleId != com.example.data.UpscaleStyle.STANDARD.id) {
                val style = com.example.data.UpscaleStyle.fromId(lvl.upscaleStyleId)
                val sharpCount = lvl.noSmoothZones.count { it.enabled }
                val smoothedCount = lvl.platforms.count { it.smoothed }
                appendLine("// Upscale Style: ${style.label} (${lvl.upscaleFactor}x) | Enhance=${(lvl.textureEnhanceStrength * 100).toInt()}% | Smooth=${(lvl.edgeSmoothStrength * 100).toInt()}% ($smoothedCount smoothed, $sharpCount keep-sharp zone(s))")
                lvl.noSmoothZones.filter { it.enabled }.forEach { z ->
                    appendLine("// NO_SMOOTH_ZONE \"${z.name}\" X[${z.minX.toInt()}..${z.maxX.toInt()}] Y[${z.minY.toInt()}..${z.maxY.toInt()}] Z[${z.minZ.toInt()}..${z.maxZ.toInt()}] tex=${z.protectTexture} geom=${z.protectGeometry}")
                }
            }
            appendLine("const Collision ${sym}_area_${lvl.areaId}_collision[] = {")
            appendLine("    COL_INIT(),")
            if (compactHd) {
                val vertMap = LinkedHashMap<Triple<Int, Int, Int>, Int>()
                fun getOrAddVert(x: Int, y: Int, z: Int): Int {
                    val key = Triple(x, y, z)
                    return vertMap.getOrPut(key) { vertMap.size }
                }
                val trisBySurface = LinkedHashMap<String, MutableList<Pair<Triple<Int, Int, Int>, Triple<Int, Int, Int>>>>()
                lvl.platforms.forEach { p ->
                    val hx = (p.width * 0.5f).toInt()
                    val hz = (p.depth * 0.5f).toInt()
                    val y = p.y.toInt()
                    val v0 = getOrAddVert(p.x.toInt() - hx, y, p.z.toInt() - hz)
                    val v1 = getOrAddVert(p.x.toInt() + hx, y, p.z.toInt() - hz)
                    val v2 = getOrAddVert(p.x.toInt() + hx, y, p.z.toInt() + hz)
                    val v3 = getOrAddVert(p.x.toInt() - hx, y, p.z.toInt() + hz)
                    trisBySurface.getOrPut(p.surface.sm64Constant) { mutableListOf() } +=
                        Triple(v0, v2, v1) to Triple(v0, v3, v2)
                }
                appendLine("    COL_VERTEX_INIT(${vertMap.size}),")
                vertMap.keys.forEach { (x, y, z) -> appendLine("    COL_VERTEX($x, $y, $z),") }
                trisBySurface.forEach { (surf, pairs) ->
                    appendLine("    COL_TRI_INIT($surf, ${pairs.size * 2}),")
                    pairs.forEach { (t1, t2) ->
                        appendLine("    COL_TRI(${t1.first}, ${t1.second}, ${t1.third}),")
                        appendLine("    COL_TRI(${t2.first}, ${t2.second}, ${t2.third}),")
                    }
                }
            } else {
                appendLine("    COL_VERTEX_INIT(${lvl.platforms.size * 4}),")
                lvl.platforms.forEach { p ->
                    val hx = (p.width * 0.5f).toInt()
                    val hz = (p.depth * 0.5f).toInt()
                    val y = p.y.toInt()
                    appendLine("    COL_VERTEX(${p.x.toInt() - hx}, $y, ${p.z.toInt() - hz}),")
                    appendLine("    COL_VERTEX(${p.x.toInt() + hx}, $y, ${p.z.toInt() - hz}),")
                    appendLine("    COL_VERTEX(${p.x.toInt() + hx}, $y, ${p.z.toInt() + hz}),")
                    appendLine("    COL_VERTEX(${p.x.toInt() - hx}, $y, ${p.z.toInt() + hz}),")
                }
                lvl.platforms.forEachIndexed { idx, p ->
                    val base = idx * 4
                    appendLine("    COL_TRI_INIT(${p.surface.sm64Constant}, 2),")
                    appendLine("    COL_TRI($base, ${base + 2}, ${base + 1}),")
                    appendLine("    COL_TRI($base, ${base + 3}, ${base + 2}),")
                }
            }
            appendLine("    COL_TRI_STOP(),")
            appendLine("    COL_END(),")
            appendLine("};")
        }

        val r96Style = com.example.data.UpscaleStyle.fromId(lvl.upscaleStyleId)
        val mainLua = buildString {
            appendLine("-- name: ${project.name}")
            appendLine("-- description: Custom level generated with CoopForge (${r96Style.label})")
            appendLine("local LEVEL_${sym.uppercase()} = level_register('level_${sym}_entry', COURSE_NONE, '${project.name}', '$sym', 28000, 0x28, 0x28, 0x28)")
            appendLine("hook_event(HOOK_ON_LEVEL_INIT, function()")
            if (r96Style != com.example.data.UpscaleStyle.STANDARD) {
                val r = ((lvl.ambientColorArgb shr 16) and 0xFF)
                val g = ((lvl.ambientColorArgb shr 8) and 0xFF)
                val b = (lvl.ambientColorArgb and 0xFF)
                appendLine("    -- ${r96Style.label}: SGI diorama lighting & ambient tint")
                appendLine("    set_lighting_color(0, $r) set_lighting_color(1, $g) set_lighting_color(2, $b)")
            } else {
                appendLine("    -- Warp via /warp or custom hook to LEVEL_${sym.uppercase()}")
            }
            appendLine("end)")
        }

        return mapOf(
            "levels/$sym/script.c" to scriptC,
            "levels/$sym/areas/${lvl.areaId}/collision.inc.c" to colC,
            "main.lua" to mainLua
        )
    }

    fun generateActorC(project: StudioProject, compactHd: Boolean = true): Map<String, String> {
        val sym = project.symbolName
        val actor = project.actor ?: ActorDocument()
        val files = mutableMapOf<String, String>()

        // Share identical display lists across mirrored limbs/boots (Render96 style)
        val meshSymbolByNodeId = HashMap<String, String>()
        val meshSignatures = LinkedHashMap<String, Pair<String, com.example.data.GeoNode>>()
        actor.geoNodes.filter { it.meshShape.name != "NONE" }.forEach { n ->
            if (!compactHd) {
                val meshName = "${sym}_${n.name}_mesh"
                meshSymbolByNodeId[n.id] = meshName
                meshSignatures[n.id] = meshName to n
            } else {
                val sig = "${n.meshShape.name}|${n.sizeX.toInt()}x${n.sizeY.toInt()}x${n.sizeZ.toInt()}|${n.colorArgb}|${n.drawLayer.id}"
                val existing = meshSignatures[sig]
                if (existing != null) {
                    meshSymbolByNodeId[n.id] = existing.first
                } else {
                    val meshName = "${sym}_${n.name}_mesh"
                    meshSymbolByNodeId[n.id] = meshName
                    meshSignatures[sig] = meshName to n
                }
            }
        }

        val geoC = buildString {
            appendLine("// Generated by CoopForge for sm64coopdx (${if (compactHd) "Shared display lists enabled" else "Per-node meshes"})")
            appendLine("#include \"src/game/envfx_snow.h\"")
            appendLine()
            appendLine("const GeoLayout ${sym}_geo[] = {")
            appendLine("    GEO_NODE_START(),")
            appendLine("    GEO_OPEN_NODE(),")
            actor.geoNodes.forEach { n ->
                val meshRef = if (n.meshShape.name == "NONE") "NULL" else (meshSymbolByNodeId[n.id] ?: "${sym}_${n.name}_mesh")
                val ox = n.offsetX.toInt(); val oy = n.offsetY.toInt(); val oz = n.offsetZ.toInt()
                when (n.type.name) {
                    "SHADOW" -> appendLine("        GEO_SHADOW(SHADOW_CIRCLE_4_VERTS, 0xC8, ${n.shadowRadius}),")
                    "DISPLAY_LIST" -> appendLine("        GEO_DISPLAY_LIST(${n.drawLayer.sm64Constant}, $meshRef),")
                    "SCALE" -> appendLine("        GEO_SCALE(0x00, ${(n.scale * 65536).toInt()}),")
                    "BILLBOARD" -> appendLine("        GEO_BILLBOARD(),")
                    "SWITCH_CASE" -> appendLine("        GEO_SWITCH_CASE(${n.switchParam}, geo_switch_anim_state),")
                    else -> appendLine("        GEO_ANIMATED_PART(${n.drawLayer.sm64Constant}, $ox, $oy, $oz, $meshRef),")
                }
            }
            appendLine("    GEO_CLOSE_NODE(),")
            appendLine("    GEO_END(),")
            appendLine("};")
        }
        files["actors/$sym/geo.inc.c"] = geoC

        val modelC = buildString {
            val saved = actor.geoNodes.count { it.meshShape.name != "NONE" } - meshSignatures.size
            appendLine("// Display lists for $sym (${meshSignatures.size} unique mesh(es)" + (if (saved > 0) ", $saved shared/deduped)" else ")"))
            meshSignatures.values.forEach { (meshName, n) ->
                val r = ((n.colorArgb shr 16) and 0xFF).toInt()
                val g = ((n.colorArgb shr 8) and 0xFF).toInt()
                val b = (n.colorArgb and 0xFF).toInt()
                val a = if (n.drawLayer.id == 5) 140 else 255
                val vtxName = meshName.removeSuffix("_mesh") + "_vtx"
                appendLine("static const Vtx ${vtxName}[] = {")
                val hx = (n.sizeX * 0.5f).toInt(); val hy = (n.sizeY * 0.5f).toInt(); val hz = (n.sizeZ * 0.5f).toInt()
                appendLine("    {{ {-$hx, -$hy, $hz}, 0, {0, 0}, {$r, $g, $b, $a} }},")
                appendLine("    {{ { $hx, -$hy, $hz}, 0, {0, 0}, {$r, $g, $b, $a} }},")
                appendLine("    {{ { $hx,  $hy, $hz}, 0, {0, 0}, {$r, $g, $b, $a} }},")
                appendLine("    {{ {-$hx,  $hy, $hz}, 0, {0, 0}, {$r, $g, $b, $a} }},")
                appendLine("};")
                appendLine("const Gfx ${meshName}[] = {")
                appendLine("    gsSPVertex($vtxName, 4, 0),")
                appendLine("    gsSP2Triangles(0, 1, 2, 0, 0, 2, 3, 0),")
                appendLine("    gsSPEndDisplayList(),")
                appendLine("};")
                appendLine()
            }
        }
        files["actors/$sym/model.inc.c"] = modelC

        actor.animations.forEachIndexed { idx, clip ->
            files["actors/$sym/anims/${clip.name}.inc.c"] = generateAnimC(sym, actor, clip, idx, compactHd)
        }
        if (actor.animations.isNotEmpty()) {
            val tableC = buildString {
                appendLine("const struct Animation *const ${sym}_anims[] = {")
                actor.animations.forEach { appendLine("    &${sym}_${it.name},") }
                appendLine("    NULL,")
                appendLine("};")
            }
            files["actors/$sym/anims/table.inc.c"] = tableC
        }

        return files
    }

    private fun generateAnimC(sym: String, actor: ActorDocument, clip: AnimationClip, idx: Int, compactHd: Boolean): String = buildString {
        val values = mutableListOf<String>()
        val indices = mutableListOf<String>()
        val pool = HashMap<List<String>, Int>()

        fun intern(seq: List<String>): Pair<Int, Int> {
            if (!compactHd) {
                val start = values.size
                values.addAll(seq)
                return start to seq.size
            }
            val collapsed = if (seq.all { it == seq.first() }) listOf(seq.first()) else seq
            val existing = pool[collapsed]
            if (existing != null) return existing to collapsed.size
            val start = values.size
            values.addAll(collapsed)
            pool[collapsed] = start
            return start to collapsed.size
        }

        actor.geoNodes.forEach { node ->
            val track = clip.tracks[node.id].orEmpty().sortedBy { it.frame }
            if (track.isEmpty()) {
                val (zStart, zLen) = intern(listOf("0x0000"))
                repeat(3) { indices += "$zLen, $zStart" }
            } else {
                val (rxStart, rxLen) = intern(track.map { formatN64HexAngle(it.rx) })
                val (ryStart, ryLen) = intern(track.map { formatN64HexAngle(it.ry) })
                val (rzStart, rzLen) = intern(track.map { formatN64HexAngle(it.rz) })
                indices += "$rxLen, $rxStart"
                indices += "$ryLen, $ryStart"
                indices += "$rzLen, $rzStart"
            }
        }
        val flagDesc = buildList {
            if (clip.flags and AnimFlags.NOLOOP != 0) add("ANIM_FLAG_NOLOOP")
            if (clip.flags and AnimFlags.BACKWARD != 0) add("ANIM_FLAG_BACKWARD")
            if (clip.flags and AnimFlags.HOR_TRANS != 0) add("ANIM_FLAG_HOR_TRANS")
            if (clip.flags and AnimFlags.VERT_TRANS != 0) add("ANIM_FLAG_VERT_TRANS")
        }.ifEmpty { listOf("0") }.joinToString(" | ")

        appendLine("// Animation #$idx: ${clip.name}${if (compactHd) " (pooled value table)" else ""}")
        appendLine("static const s16 ${sym}_${clip.name}_values[] = {")
        values.chunked(12).forEach { chunk -> appendLine("    ${chunk.joinToString(", ")},") }
        appendLine("};")
        appendLine()
        appendLine("static const u16 ${sym}_${clip.name}_indices[] = {")
        indices.chunked(6).forEach { chunk -> appendLine("    ${chunk.joinToString(", ")},") }
        appendLine("};")
        appendLine()
        appendLine("const struct Animation ${sym}_${clip.name} = {")
        appendLine("    $flagDesc, // flags")
        appendLine("    ${clip.animYTransDivisor}, // animYTransDivisor")
        appendLine("    ${clip.startFrame}, // startFrame")
        appendLine("    ${clip.loopStart}, // loopStart")
        appendLine("    ${clip.loopEnd}, // loopEnd")
        appendLine("    ANIMINDEX_NUMPARTS(${sym}_${clip.name}_indices),")
        appendLine("    ${sym}_${clip.name}_values,")
        appendLine("    ${sym}_${clip.name}_indices,")
        appendLine("    0, // length")
        appendLine("};")
    }

    fun generateVoiceTableLua(project: StudioProject): String {
        val sym = project.symbolName.uppercase()
        val slots = project.actor?.voicePack?.slots.orEmpty().filter { it.enabled }
        return buildString {
            appendLine("local VOICETABLE_${sym} = {")
            slots.forEach { slot ->
                val pad = " ".repeat((30 - slot.soundConst.length).coerceAtLeast(1))
                appendLine("    [${slot.soundConst}]$pad= '${project.symbolName}_${slot.exportFileName}',")
            }
            appendLine("}")
        }
    }

    fun generateCharSelectMainLua(project: StudioProject): String {
        val actor = project.actor ?: ActorDocument()
        val cs = actor.charSelect
        val sym = project.symbolName
        val symUpper = sym.uppercase()
        val r = ((cs.uiColorRgb shr 16) and 0xFF).toInt()
        val g = ((cs.uiColorRgb shr 8) and 0xFF).toInt()
        val b = (cs.uiColorRgb and 0xFF).toInt()
        val p = cs.palette

        return buildString {
            appendLine("-- name: [CS] ${cs.modDisplayName}")
            appendLine("-- description: ${cs.descriptionLine1}")
            appendLine("-- deluxe: ${if (cs.deluxeOnly) "true" else "false"}")
            appendLine()
            appendLine("if not _G.charSelectExists then")
            appendLine("    djui_popup_create(\"\\\\#ffffdc\\\\Error:\\nCharacter Select mod is required!\", 4)")
            appendLine("    return")
            appendLine("end")
            appendLine()
            appendLine(generateVoiceTableLua(project).trimEnd())
            appendLine()
            appendLine("local E_MODEL_${symUpper} = smlua_model_util_get_id(\"${cs.modelGeoSymbol}\")")
            if (cs.includeCaps) {
                appendLine("local CAPTABLE_${symUpper} = {")
                appendLine("    normal = smlua_model_util_get_id(\"${sym}_cap_normal_geo\"),")
                appendLine("    wing = smlua_model_util_get_id(\"${sym}_cap_wing_geo\"),")
                appendLine("    metal = smlua_model_util_get_id(\"${sym}_cap_metal_geo\"),")
                appendLine("    metalWing = smlua_model_util_get_id(\"${sym}_cap_metal_wing_geo\"),")
                appendLine("}")
            }
            if (cs.includePalette) {
                appendLine("local PALETTE_${symUpper} = {")
                appendLine("    [PANTS]  = \"${p.pants}\",")
                appendLine("    [SHIRT]  = \"${p.shirt}\",")
                appendLine("    [GLOVES] = \"${p.gloves}\",")
                appendLine("    [SHOES]  = \"${p.shoes}\",")
                appendLine("    [HAIR]   = \"${p.hair}\",")
                appendLine("    [SKIN]   = \"${p.skin}\",")
                appendLine("    [CAP]    = \"${p.cap}\",")
                appendLine("}")
            }
            appendLine()
            appendLine("local CSloaded = false")
            appendLine("local function on_character_select_load()")
            appendLine("    _G.charSelect.character_add(")
            appendLine("        \"${cs.modDisplayName}\",")
            appendLine("        {\"${cs.descriptionLine1}\", \"${cs.descriptionLine2}\"},")
            appendLine("        \"${cs.author}\",")
            appendLine("        {r = $r, g = $g, b = $b},")
            appendLine("        E_MODEL_${symUpper},")
            appendLine("        ${cs.baseChar.luaConst},")
            appendLine("        get_texture_info(\"${cs.iconFileName}\")")
            appendLine("    )")
            if (cs.includeCaps) appendLine("    _G.charSelect.character_add_caps(E_MODEL_${symUpper}, CAPTABLE_${symUpper})")
            appendLine("    _G.charSelect.character_add_voice(E_MODEL_${symUpper}, VOICETABLE_${symUpper})")
            if (cs.includePalette) {
                appendLine("    if _G.charSelect.character_add_palette_preset then")
                appendLine("        _G.charSelect.character_add_palette_preset(E_MODEL_${symUpper}, PALETTE_${symUpper}, \"Default\")")
                appendLine("    end")
            }
            appendLine("    CSloaded = true")
            appendLine("end")
            appendLine()
            appendLine("hook_event(HOOK_CHARACTER_SOUND, function(m, sound)")
            appendLine("    if not CSloaded then return end")
            appendLine("    if _G.charSelect.character_get_voice(m) == VOICETABLE_${symUpper} then")
            appendLine("        return _G.charSelect.voice.sound(m, sound)")
            appendLine("    end")
            appendLine("end)")
            appendLine()
            appendLine("hook_event(HOOK_MARIO_UPDATE, function(m)")
            appendLine("    if not CSloaded then return end")
            appendLine("    if _G.charSelect.character_get_voice(m) == VOICETABLE_${symUpper} then")
            appendLine("        _G.charSelect.voice.snore(m)")
            appendLine("    end")
            appendLine("end)")
            appendLine()
            appendLine("hook_event(HOOK_ON_MODS_LOADED, on_character_select_load)")
        }
    }

    /**
     * Produces a real ZIP archive (saved either as .zip or DynOS-compatible .bin pack).
     * When [compactHd] is enabled, uses Deflate-9, shared meshes, CI4/CI8 indexed textures,
     * texture hash deduplication, and strips duplicate base64 audio from the bundled manifest
     * (re-hydrated cleanly from sound/ on re-import).
     */
    fun encodeBundleZip(
        project: StudioProject,
        bigEndian: Boolean = true,
        includeVoices: Boolean = true,
        compactHd: Boolean = true
    ): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.setLevel(if (compactHd) Deflater.BEST_COMPRESSION else Deflater.DEFAULT_COMPRESSION)
            val sources = generateSourceFiles(project, compactHd)
            sources.forEach { (path, content) ->
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            if (project.type == ProjectType.LEVEL) {
                zip.putNextEntry(ZipEntry("levels/${project.symbolName}/${project.symbolName}.lvl"))
                zip.write(encodeLevelBinary(project, bigEndian, compactHd))
                zip.closeEntry()
            } else if (project.actor != null && project.type != ProjectType.VOICE_PACK) {
                zip.putNextEntry(ZipEntry("actors/${project.symbolName}/${project.symbolName}_geo.bin"))
                zip.write(encodeActorBinary(project, bigEndian, compactHd))
                zip.closeEntry()
            }
            if (includeVoices && project.actor != null) {
                project.actor.voicePack.slots.filter { it.enabled }.forEach { slot ->
                    val audioBytes = VoiceSynthEngine.exportSlotBytes(slot)
                    zip.putNextEntry(ZipEntry("sound/${project.symbolName}_${slot.exportFileName}"))
                    zip.write(audioBytes)
                    zip.closeEntry()
                }
            }
            // Deduplicate identical textures by content hash (Render96 shared texture pattern)
            val writtenTexHashes = HashMap<String, String>()
            val aliases = mutableListOf<String>()
            project.actor?.textures?.forEach { tex ->
                val hash = if (compactHd) TextureScriptEngine.textureContentHash(tex) else ""
                val existing = if (compactHd) writtenTexHashes[hash] else null
                if (existing != null) {
                    aliases += "${tex.name} -> $existing"
                } else {
                    if (compactHd) writtenTexHashes[hash] = tex.name
                    val pngBytes = runCatching { TextureScriptEngine.encodePngBytes(tex) }.getOrNull()
                    if (pngBytes != null && pngBytes.isNotEmpty()) {
                        zip.putNextEntry(ZipEntry("textures/${tex.name}.png"))
                        zip.write(pngBytes)
                        zip.closeEntry()
                    }
                }
            }
            if (aliases.isNotEmpty()) {
                zip.putNextEntry(ZipEntry("textures/dedup_aliases.txt"))
                zip.write(aliases.joinToString("\n").toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            val manifestProject = if (compactHd && includeVoices) stripEmbeddedVoicePayloads(project) else project
            zip.putNextEntry(ZipEntry("coopforge_project.json"))
            zip.write(StudioJson.encodeProject(manifestProject).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return out.toByteArray()
    }

    /**
     * Computes real size savings & deduplication stats between uncompressed output and
     * Render96-style Compact HD packing.
     */
    fun computePackStats(project: StudioProject, bigEndian: Boolean = true, includeVoices: Boolean = true): PackStats {
        val raw = encodeBundleZip(project, bigEndian, includeVoices, compactHd = false).size
        val compact = encodeBundleZip(project, bigEndian, includeVoices, compactHd = true).size
        val savedPct = if (raw > 0) (((raw - compact) * 100f) / raw).toInt().coerceAtLeast(0) else 0

        var sharedMeshes = 0
        var dedupedTextures = 0
        var sharedAnimWords = 0
        project.actor?.let { actor ->
            val meshNodes = actor.geoNodes.filter { it.meshShape.name != "NONE" }
            val uniqueMeshes = meshNodes.map {
                "${it.meshShape.name}|${it.sizeX.toInt()}x${it.sizeY.toInt()}x${it.sizeZ.toInt()}|${it.colorArgb}|${it.drawLayer.id}"
            }.toSet()
            sharedMeshes = (meshNodes.size - uniqueMeshes.size).coerceAtLeast(0)

            val uniqueTex = actor.textures.map { TextureScriptEngine.textureContentHash(it) }.toSet()
            dedupedTextures = (actor.textures.size - uniqueTex.size).coerceAtLeast(0)

            actor.animations.forEach { clip ->
                val rawWords = actor.geoNodes.sumOf { n ->
                    val t = clip.tracks[n.id].orEmpty()
                    if (t.isEmpty()) 1 else t.size * 3
                }
                val pool = HashSet<List<Int>>()
                var pooledWords = 0
                actor.geoNodes.forEach { n ->
                    val t = clip.tracks[n.id].orEmpty()
                    if (t.isEmpty()) {
                        if (pool.add(listOf(0))) pooledWords += 1
                    } else {
                        listOf(
                            t.map { degreesToN64S16(it.rx) },
                            t.map { degreesToN64S16(it.ry) },
                            t.map { degreesToN64S16(it.rz) }
                        ).forEach { seq ->
                            val c = if (seq.all { it == seq.first() }) listOf(seq.first()) else seq
                            if (pool.add(c)) pooledWords += c.size
                        }
                    }
                }
                sharedAnimWords += (rawWords - pooledWords).coerceAtLeast(0)
            }
        }

        val dedupedVerts = project.level?.let { lvl ->
            val rawVerts = lvl.platforms.size * 4
            val unique = HashSet<Triple<Int, Int, Int>>()
            lvl.platforms.forEach { p ->
                val hx = (p.width * 0.5f).toInt()
                val hz = (p.depth * 0.5f).toInt()
                val y = p.y.toInt()
                unique += Triple(p.x.toInt() - hx, y, p.z.toInt() - hz)
                unique += Triple(p.x.toInt() + hx, y, p.z.toInt() - hz)
                unique += Triple(p.x.toInt() + hx, y, p.z.toInt() + hz)
                unique += Triple(p.x.toInt() - hx, y, p.z.toInt() + hz)
            }
            (rawVerts - unique.size).coerceAtLeast(0)
        } ?: 0

        return PackStats(
            rawBytes = raw,
            compactBytes = compact,
            savedPercent = savedPct,
            sharedMeshes = sharedMeshes,
            dedupedTextures = dedupedTextures,
            sharedAnimWords = sharedAnimWords,
            dedupedLevelVerts = dedupedVerts
        )
    }

    fun formatHexDump(bytes: ByteArray, maxBytes: Int = 256): String {
        val limit = minOf(bytes.size, maxBytes)
        return buildString {
            for (offset in 0 until limit step 16) {
                append(offset.toString(16).uppercase().padStart(4, '0'))
                append("  ")
                val rowEnd = minOf(offset + 16, limit)
                for (i in offset until offset + 16) {
                    if (i < rowEnd) {
                        append((bytes[i].toInt() and 0xFF).toString(16).uppercase().padStart(2, '0'))
                    } else {
                        append("  ")
                    }
                    append(' ')
                }
                append(" ")
                for (i in offset until rowEnd) {
                    val c = bytes[i].toInt() and 0xFF
                    append(if (c in 32..126) c.toChar() else '.')
                }
                appendLine()
            }
            if (bytes.size > limit) {
                appendLine("... (${bytes.size - limit} more bytes)")
            }
        }
    }
}
