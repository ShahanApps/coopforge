package com.example.codec

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.TextureAsset
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Lightweight, safe DSL evaluator for procedural pixel textures (16x16 / 32x32)
 * so modders can either paint pixels visually, code textures directly, or have
 * Gemini generate texture scripts. Also encodes real PNGs and SM64 RGBA16 C arrays.
 */
object TextureScriptEngine {

    const val DEFAULT_SCRIPT = """# CoopForge Texture DSL (16x16 default)
# Commands:
#   fill #HEX
#   rect x y w h #HEX
#   circle cx cy r #HEX
#   pixel x y #HEX
#   line x0 y0 x1 y1 #HEX
#   checker size #HEX1 #HEX2
#   vgrad #TOP #BOTTOM
#   hgrad #LEFT #RIGHT
fill #EF4444
circle 8 8 6 #F8FAFC
rect 6 5 1 6 #0F172A
rect 9 5 1 6 #0F172A
line 6 5 8 8 #0F172A
line 9 5 8 8 #0F172A
"""

    fun defaultHexGrid(size: Int, colorHex: String = "0F172A"): List<String> =
        List(size * size) { cleanHex(colorHex) }

    fun cleanHex(raw: String, fallback: String = "38BDF8"): String {
        val cleaned = raw.trim().removePrefix("#").uppercase()
        return when {
            cleaned.length == 6 && cleaned.all { it in '0'..'9' || it in 'A'..'F' } -> cleaned
            cleaned.length == 8 && cleaned.all { it in '0'..'9' || it in 'A'..'F' } -> cleaned
            cleaned.length == 3 && cleaned.all { it in '0'..'9' || it in 'A'..'F' } ->
                "${cleaned[0]}${cleaned[0]}${cleaned[1]}${cleaned[1]}${cleaned[2]}${cleaned[2]}"
            else -> fallback
        }
    }

    fun hexToArgb(hex: String): Int {
        val c = cleanHex(hex, "000000")
        return if (c.length == 8) {
            c.toLong(16).toInt()
        } else {
            (0xFF000000L or c.toLong(16)).toInt()
        }
    }

    fun isTransparent(hex: String): Boolean {
        val c = hex.trim().removePrefix("#").uppercase()
        return c == "00000000" || c == "NONE" || c == "TRANSPARENT" || (c.length == 8 && c.startsWith("00"))
    }

    data class ScriptResult(
        val pixels: List<String>,
        val commandsRun: Int,
        val warnings: List<String>
    )

    fun evaluateScript(script: String, width: Int, height: Int, basePixels: List<String>? = null): ScriptResult {
        val total = width * height
        val grid = MutableList(total) { i ->
            basePixels?.getOrNull(i) ?: "0F172A"
        }
        val warnings = mutableListOf<String>()
        var commands = 0

        fun setPx(x: Int, y: Int, hex: String) {
            if (x in 0 until width && y in 0 until height) {
                grid[y * width + x] = hex
            }
        }

        fun lerpHex(h1: String, h2: String, t: Float): String {
            val c1 = hexToArgb(h1)
            val c2 = hexToArgb(h2)
            val clamped = t.coerceIn(0f, 1f)
            val r = (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * clamped).roundToInt().coerceIn(0, 255)
            val g = (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * clamped).roundToInt().coerceIn(0, 255)
            val b = (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * clamped).roundToInt().coerceIn(0, 255)
            return "%02X%02X%02X".format(r, g, b)
        }

        script.lineSequence().forEachIndexed { lineIdx, rawLine ->
            val line = rawLine.substringBefore("# ").substringBefore("//").substringBefore("--").trim()
            if (line.isEmpty() || line.startsWith("#") && !line.drop(1).take(6).all { it.isDigit() || it in 'A'..'F' || it in 'a'..'f' }) {
                return@forEachIndexed
            }
            if (rawLine.trimStart().startsWith("#")) return@forEachIndexed
            val parts = line.split(Regex("[\\s,]+")).filter { it.isNotEmpty() }
            if (parts.isEmpty()) return@forEachIndexed
            val cmd = parts[0].lowercase()
            runCatching {
                when (cmd) {
                    "fill", "clear" -> {
                        val col = cleanHex(parts[1])
                        for (i in 0 until total) grid[i] = col
                        commands++
                    }
                    "pixel", "px", "set" -> {
                        setPx(parts[1].toInt(), parts[2].toInt(), cleanHex(parts[3]))
                        commands++
                    }
                    "rect", "box" -> {
                        val x0 = parts[1].toInt()
                        val y0 = parts[2].toInt()
                        val w = parts[3].toInt()
                        val h = parts[4].toInt()
                        val col = cleanHex(parts[5])
                        for (y in y0 until (y0 + h)) {
                            for (x in x0 until (x0 + w)) setPx(x, y, col)
                        }
                        commands++
                    }
                    "circle", "disc" -> {
                        val cx = parts[1].toFloat()
                        val cy = parts[2].toFloat()
                        val r = parts[3].toFloat()
                        val col = cleanHex(parts[4])
                        for (y in 0 until height) {
                            for (x in 0 until width) {
                                val dx = x + 0.5f - cx
                                val dy = y + 0.5f - cy
                                if (sqrt(dx * dx + dy * dy) <= r) setPx(x, y, col)
                            }
                        }
                        commands++
                    }
                    "line" -> {
                        var x0 = parts[1].toInt()
                        var y0 = parts[2].toInt()
                        val x1 = parts[3].toInt()
                        val y1 = parts[4].toInt()
                        val col = cleanHex(parts[5])
                        val dx = abs(x1 - x0)
                        val dy = -abs(y1 - y0)
                        val sx = if (x0 < x1) 1 else -1
                        val sy = if (y0 < y1) 1 else -1
                        var err = dx + dy
                        var steps = 0
                        while (steps < 256) {
                            setPx(x0, y0, col)
                            if (x0 == x1 && y0 == y1) break
                            val e2 = 2 * err
                            if (e2 >= dy) { err += dy; x0 += sx }
                            if (e2 <= dx) { err += dx; y0 += sy }
                            steps++
                        }
                        commands++
                    }
                    "checker" -> {
                        val step = max(1, parts[1].toInt())
                        val c1 = cleanHex(parts[2])
                        val c2 = cleanHex(parts[3])
                        for (y in 0 until height) {
                            for (x in 0 until width) {
                                val pick = ((x / step) + (y / step)) % 2 == 0
                                setPx(x, y, if (pick) c1 else c2)
                            }
                        }
                        commands++
                    }
                    "vgrad" -> {
                        val c1 = cleanHex(parts[1])
                        val c2 = cleanHex(parts[2])
                        for (y in 0 until height) {
                            val col = lerpHex(c1, c2, y.toFloat() / max(1, height - 1))
                            for (x in 0 until width) setPx(x, y, col)
                        }
                        commands++
                    }
                    "hgrad" -> {
                        val c1 = cleanHex(parts[1])
                        val c2 = cleanHex(parts[2])
                        for (x in 0 until width) {
                            val col = lerpHex(c1, c2, x.toFloat() / max(1, width - 1))
                            for (y in 0 until height) setPx(x, y, col)
                        }
                        commands++
                    }
                    else -> warnings += "Line ${lineIdx + 1}: Unknown command '$cmd'"
                }
            }.onFailure {
                warnings += "Line ${lineIdx + 1}: Could not parse '$line'"
            }
        }
        return ScriptResult(grid, commands, warnings)
    }

    fun toBitmap(texture: TextureAsset): Bitmap {
        val w = texture.width.coerceIn(1, 64)
        val h = texture.height.coerceIn(1, 64)
        val pixels = IntArray(w * h) { i ->
            val hex = texture.pixelsHex.getOrNull(i) ?: "0F172A"
            if (isTransparent(hex)) Color.TRANSPARENT else hexToArgb(hex)
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    fun encodePngBytes(texture: TextureAsset): ByteArray {
        val bmp = toBitmap(texture)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        bmp.recycle()
        return out.toByteArray()
    }

    fun toRgba16Word(hex: String): Int {
        if (isTransparent(hex)) return 0x0000
        val c = hexToArgb(hex)
        val r5 = (Color.red(c) shr 3) and 0x1F
        val g5 = (Color.green(c) shr 3) and 0x1F
        val b5 = (Color.blue(c) shr 3) and 0x1F
        return (r5 shl 11) or (g5 shl 6) or (b5 shl 1) or 1
    }

    /**
     * Picks the smallest lossless N64 format (CI4 <= 16 colors, CI8 <= 256 colors, else RGBA16),
     * matching the palette-indexed workflow used by compact Render96 CoopDX packs.
     */
    fun selectOptimalN64Format(texture: TextureAsset): String {
        val total = (texture.width * texture.height).coerceAtLeast(1)
        val unique = HashSet<Int>(minOf(total, 300))
        for (i in 0 until total) {
            unique += toRgba16Word(texture.pixelsHex.getOrNull(i) ?: "0F172A")
            if (unique.size > 256) return "RGBA16"
        }
        return when {
            unique.size <= 16 -> "CI4"
            unique.size <= 256 -> "CI8"
            else -> "RGBA16"
        }
    }

    fun estimateTextureCBytes(texture: TextureAsset, compactMode: Boolean): Int {
        val total = (texture.width * texture.height).coerceAtLeast(1)
        val rgba16Bytes = total * 2
        if (!compactMode) return rgba16Bytes
        val unique = (0 until total).mapTo(LinkedHashSet()) {
            toRgba16Word(texture.pixelsHex.getOrNull(it) ?: "0F172A")
        }
        return when {
            unique.size <= 16 -> (total + 1) / 2 + unique.size * 2
            unique.size <= 256 -> total + unique.size * 2
            else -> rgba16Bytes
        }
    }

    fun textureContentHash(texture: TextureAsset): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        md.update("${texture.width}x${texture.height}:".toByteArray(Charsets.UTF_8))
        val total = texture.width * texture.height
        for (i in 0 until total) {
            val w = toRgba16Word(texture.pixelsHex.getOrNull(i) ?: "0F172A")
            md.update(((w shr 8) and 0xFF).toByte())
            md.update((w and 0xFF).toByte())
        }
        return md.digest().take(8).joinToString("") { "%02x".format(it) }
    }

    /**
     * Generates N64 Fast64-compatible RGBA16 (u16) C array source for sm64coopdx.
     */
    fun generateRgba16C(symbolPrefix: String, texture: TextureAsset): String = buildString {
        appendLine("// Texture: ${texture.name} (${texture.width}x${texture.height}, RGBA16)")
        appendLine("ALIGNED8 static const Texture ${symbolPrefix}_${texture.name}_rgba16[] = {")
        val total = texture.width * texture.height
        val words = (0 until total).map { i ->
            val rgba16 = toRgba16Word(texture.pixelsHex.getOrNull(i) ?: "0F172A")
            "0x" + rgba16.toString(16).uppercase().padStart(4, '0')
        }
        words.chunked(8).forEach { row ->
            appendLine("    ${row.joinToString(", ")},")
        }
        appendLine("};")
    }

    /**
     * Generates compact palette-indexed CI4 / CI8 C arrays (with TLUT) when possible,
     * keeping even HD textures dramatically smaller like Render96 CoopDX model packs.
     */
    fun generateOptimizedTextureC(symbolPrefix: String, texture: TextureAsset, compactMode: Boolean): String {
        if (!compactMode) return generateRgba16C(symbolPrefix, texture)
        val total = texture.width * texture.height
        val words = IntArray(total) { i -> toRgba16Word(texture.pixelsHex.getOrNull(i) ?: "0F172A") }
        val palette = LinkedHashMap<Int, Int>()
        words.forEach { w -> if (w !in palette) palette[w] = palette.size }
        if (palette.size > 256) return generateRgba16C(symbolPrefix, texture)

        val isCi4 = palette.size <= 16
        val fmtTag = if (isCi4) "ci4" else "ci8"
        val rawBytes = total * 2
        val packedBytes = if (isCi4) (total + 1) / 2 + palette.size * 2 else total + palette.size * 2
        val savedPct = (((rawBytes - packedBytes) * 100f) / rawBytes.coerceAtLeast(1)).toInt().coerceAtLeast(0)

        return buildString {
            appendLine("// Texture: ${texture.name} (${texture.width}x${texture.height}, ${fmtTag.uppercase()} indexed · ${palette.size} colors · ~${savedPct}% smaller vs RGBA16)")
            appendLine("ALIGNED8 static const Texture ${symbolPrefix}_${texture.name}_tlut[] = {")
            palette.keys.map { "0x" + it.toString(16).uppercase().padStart(4, '0') }
                .chunked(8)
                .forEach { row -> appendLine("    ${row.joinToString(", ")},") }
            appendLine("};")
            appendLine("ALIGNED8 static const Texture ${symbolPrefix}_${texture.name}_${fmtTag}[] = {")
            val packedHex = if (isCi4) {
                buildList {
                    var i = 0
                    while (i < words.size) {
                        val hi = palette[words[i]] ?: 0
                        val lo = if (i + 1 < words.size) palette[words[i + 1]] ?: 0 else 0
                        add("0x" + (((hi shl 4) or lo) and 0xFF).toString(16).uppercase().padStart(2, '0'))
                        i += 2
                    }
                }
            } else {
                words.map { w -> "0x" + ((palette[w] ?: 0) and 0xFF).toString(16).uppercase().padStart(2, '0') }
            }
            packedHex.chunked(12).forEach { row -> appendLine("    ${row.joinToString(", ")},") }
            appendLine("};")
        }
    }
}
