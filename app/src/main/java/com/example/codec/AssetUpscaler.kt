package com.example.codec

import android.graphics.Color
import com.example.data.LevelDocument
import com.example.data.NoSmoothZone
import com.example.data.PlatformShape
import com.example.data.SurfaceType
import com.example.data.TerrainPlatform
import com.example.data.TextureAsset
import com.example.data.TextureNoSmoothRect
import com.example.data.UpscaleStyle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class TextureUpscaleResult(
    val texture: TextureAsset,
    val enhancedPixels: Int,
    val smoothedPixels: Int,
    val protectedPixels: Int,
    val format: String
)

data class LevelUpscalePreview(
    val totalPlatforms: Int,
    val willSmoothPlatforms: Int,
    val protectedPlatforms: Int,
    val activeZoneCount: Int,
    val protectedZoneNames: List<String>
)

data class LevelUpscaleResult(
    val level: LevelDocument,
    val enhancedSurfaces: Int,
    val smoothedPlatforms: Int,
    val protectedPlatforms: Int,
    val addedTrimCount: Int,
    val style: UpscaleStyle,
    val protectedZoneNames: List<String>
)

/**
 * Deterministic 2-stage asset upscaler:
 * Stage 1: Enhance textures (scale up + contrast/clarity sharpening).
 * Stage 2: Smooth rough edges (EPX/corner blend on textures; step/corner bevel smoothing on levels),
 *          strictly skipping any geometry or texture pixels inside enabled "Don't Smoothen" ranges.
 */
object AssetUpscaler {

    fun platformOverlapsZone(platform: TerrainPlatform, zone: NoSmoothZone): Boolean {
        if (!zone.enabled) return false
        val pMinX = platform.x - platform.width * 0.5f
        val pMaxX = platform.x + platform.width * 0.5f
        val pMinY = platform.y - platform.height
        val pMaxY = platform.y
        val pMinZ = platform.z - platform.depth * 0.5f
        val pMaxZ = platform.z + platform.depth * 0.5f

        val zMinX = min(zone.minX, zone.maxX)
        val zMaxX = max(zone.minX, zone.maxX)
        val zMinY = min(zone.minY, zone.maxY)
        val zMaxY = max(zone.minY, zone.maxY)
        val zMinZ = min(zone.minZ, zone.maxZ)
        val zMaxZ = max(zone.minZ, zone.maxZ)

        val overlapX = pMinX <= zMaxX && pMaxX >= zMinX
        val overlapY = pMinY <= zMaxY && pMaxY >= zMinY
        val overlapZ = pMinZ <= zMaxZ && pMaxZ >= zMinZ
        return overlapX && overlapY && overlapZ
    }

    fun isPlatformProtectedFromSmooth(platform: TerrainPlatform, zones: List<NoSmoothZone>): Boolean =
        zones.any { it.enabled && it.protectGeometry && platformOverlapsZone(platform, it) }

    fun previewLevelUpscale(level: LevelDocument): LevelUpscalePreview {
        val activeZones = level.noSmoothZones.filter { it.enabled && it.protectGeometry }
        val protectedCount = level.platforms.count { p -> activeZones.any { platformOverlapsZone(p, it) } }
        return LevelUpscalePreview(
            totalPlatforms = level.platforms.size,
            willSmoothPlatforms = (level.platforms.size - protectedCount).coerceAtLeast(0),
            protectedPlatforms = protectedCount,
            activeZoneCount = level.noSmoothZones.count { it.enabled },
            protectedZoneNames = level.noSmoothZones.filter { it.enabled }.map { it.name }
        )
    }

    /**
     * Stage 1: Enhance texture colors & clarity (contrast boost + unsharp mask).
     * Stage 2: Smooth rough jagged corners (EPX + neighbor anti-alias), skipping keep-sharp rects.
     */
    fun upscaleTexture(
        texture: TextureAsset,
        scaleFactor: Int = 2,
        enhanceStrength: Float = 0.65f,
        smoothStrength: Float = 0.55f
    ): TextureUpscaleResult {
        val clampedScale = scaleFactor.coerceIn(1, 4)
        val srcW = texture.width.coerceIn(1, 64)
        val srcH = texture.height.coerceIn(1, 64)
        val dstW = (srcW * clampedScale).coerceIn(srcW, 64)
        val dstH = (srcH * clampedScale).coerceIn(srcH, 64)
        val effScaleX = dstW.toFloat() / srcW.toFloat()
        val effScaleY = dstH.toFloat() / srcH.toFloat()

        val srcPixels = List(srcW * srcH) { idx ->
            texture.pixelsHex.getOrNull(idx) ?: "0F172A"
        }

        // Nearest-neighbor resize to target HD grid
        val stage0 = MutableList(dstW * dstH) { idx ->
            val dx = idx % dstW
            val dy = idx / dstW
            val sx = (dx / effScaleX).toInt().coerceIn(0, srcW - 1)
            val sy = (dy / effScaleY).toInt().coerceIn(0, srcH - 1)
            srcPixels[sy * srcW + sx]
        }

        // Stage 1: Texture Enhancement (contrast + unsharp mask clarity)
        var enhancedCount = 0
        val enhanceAmt = enhanceStrength.coerceIn(0f, 1f)
        val stage1 = MutableList(dstW * dstH) { idx ->
            val hex = stage0[idx]
            if (TextureScriptEngine.isTransparent(hex) || enhanceAmt <= 0.01f) {
                hex
            } else {
                val x = idx % dstW
                val y = idx / dstW
                val c = TextureScriptEngine.hexToArgb(hex)
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)

                var nr = 0; var ng = 0; var nb = 0; var nCount = 0
                val neighbors = arrayOf(x - 1 to y, x + 1 to y, x to y - 1, x to y + 1)
                for ((nx, ny) in neighbors) {
                    if (nx in 0 until dstW && ny in 0 until dstH) {
                        val nh = stage0[ny * dstW + nx]
                        if (!TextureScriptEngine.isTransparent(nh)) {
                            val nc = TextureScriptEngine.hexToArgb(nh)
                            nr += Color.red(nc); ng += Color.green(nc); nb += Color.blue(nc)
                            nCount++
                        }
                    }
                }
                val avgR = if (nCount > 0) nr.toFloat() / nCount else r.toFloat()
                val avgG = if (nCount > 0) ng.toFloat() / nCount else g.toFloat()
                val avgB = if (nCount > 0) nb.toFloat() / nCount else b.toFloat()

                // Slight contrast expansion around mid-gray + unsharp clarity boost
                val contrast = 1f + enhanceAmt * 0.22f
                val sharp = enhanceAmt * 0.35f
                val outR = (((r - 128f) * contrast + 128f) + (r - avgR) * sharp).roundToInt().coerceIn(0, 255)
                val outG = (((g - 128f) * contrast + 128f) + (g - avgG) * sharp).roundToInt().coerceIn(0, 255)
                val outB = (((b - 128f) * contrast + 128f) + (b - avgB) * sharp).roundToInt().coerceIn(0, 255)
                if (outR != r || outG != g || outB != b) enhancedCount++
                "%02X%02X%02X".format(outR, outG, outB)
            }
        }

        // Scaled "Don't Smoothen" pixel rects
        val activeRects = texture.noSmoothRects.filter { it.enabled }.map { r ->
            val rx0 = (r.x * effScaleX).toInt()
            val ry0 = (r.y * effScaleY).toInt()
            val rx1 = ((r.x + r.width) * effScaleX).toInt()
            val ry1 = ((r.y + r.height) * effScaleY).toInt()
            intArrayOf(rx0, ry0, rx1, ry1)
        }
        fun isProtectedPx(x: Int, y: Int): Boolean =
            activeRects.any { x in it[0] until it[2] && y in it[1] until it[3] }

        // Stage 2: Smooth rough edges (EPX/diagonal-aware edge anti-alias), skipping keep-sharp rects
        var smoothedCount = 0
        var protectedCount = 0
        val smoothAmt = smoothStrength.coerceIn(0f, 1f)
        val stage2 = MutableList(dstW * dstH) { idx ->
            val x = idx % dstW
            val y = idx / dstW
            val hex = stage1[idx]
            if (isProtectedPx(x, y)) {
                protectedCount++
                hex
            } else if (TextureScriptEngine.isTransparent(hex) || smoothAmt <= 0.01f) {
                hex
            } else {
                val c = TextureScriptEngine.hexToArgb(hex)
                val r = Color.red(c); val g = Color.green(c); val b = Color.blue(c)

                fun sample(px: Int, py: Int): Int? {
                    if (px !in 0 until dstW || py !in 0 until dstH) return null
                    val nh = stage1[py * dstW + px]
                    return if (TextureScriptEngine.isTransparent(nh)) null else TextureScriptEngine.hexToArgb(nh)
                }

                val up = sample(x, y - 1)
                val dn = sample(x, y + 1)
                val lt = sample(x - 1, y)
                val rt = sample(x + 1, y)

                // Detect diagonal stair-step corner (EPX style)
                val matchColor: Int? = when {
                    up != null && lt != null && colorDist(up, lt) < 38 && colorDist(c, up) > 22 && up != dn && lt != rt -> up
                    up != null && rt != null && colorDist(up, rt) < 38 && colorDist(c, up) > 22 && up != dn && rt != lt -> up
                    dn != null && lt != null && colorDist(dn, lt) < 38 && colorDist(c, dn) > 22 && dn != up && lt != rt -> dn
                    dn != null && rt != null && colorDist(dn, rt) < 38 && colorDist(c, dn) > 22 && dn != up && rt != lt -> dn
                    else -> null
                }

                if (matchColor != null) {
                    val blend = (smoothAmt * 0.65f).coerceIn(0f, 0.72f)
                    val outR = (r + (Color.red(matchColor) - r) * blend).roundToInt().coerceIn(0, 255)
                    val outG = (g + (Color.green(matchColor) - g) * blend).roundToInt().coerceIn(0, 255)
                    val outB = (b + (Color.blue(matchColor) - b) * blend).roundToInt().coerceIn(0, 255)
                    smoothedCount++
                    "%02X%02X%02X".format(outR, outG, outB)
                } else {
                    hex
                }
            }
        }

        val scaledRects = texture.noSmoothRects.map { r ->
            TextureNoSmoothRect(
                id = r.id,
                x = (r.x * effScaleX).roundToInt().coerceIn(0, dstW - 1),
                y = (r.y * effScaleY).roundToInt().coerceIn(0, dstH - 1),
                width = (r.width * effScaleX).roundToInt().coerceIn(1, dstW),
                height = (r.height * effScaleY).roundToInt().coerceIn(1, dstH),
                label = r.label,
                enabled = r.enabled
            )
        }

        val baseAsset = texture.copy(
            width = dstW,
            height = dstH,
            pixelsHex = stage2,
            noSmoothRects = scaledRects
        )
        val optFormat = TextureScriptEngine.selectOptimalN64Format(baseAsset)
        return TextureUpscaleResult(
            texture = baseAsset.copy(format = optFormat),
            enhancedPixels = enhancedCount,
            smoothedPixels = smoothedCount,
            protectedPixels = protectedCount,
            format = optFormat
        )
    }

    /**
     * 2-stage Level Upscaler:
     * Stage 1: Enhance platform surface textures (vividness/contrast metadata + color refinement),
     *          skipping texture enhancement only if desired? No: user requested:
     *          "first enhance textures then smooth out rough edges, to stop unwanted smoothing
     *          for some parts, we'll add an option to set up 'don't smoothen' ranges".
     *          So Stage 1 enhances ALL level surface palettes, and Stage 2 smooths rough geometry
     *          edges ONLY on platforms outside enabled "Don't Smoothen" zones.
     */
    fun upscaleLevel(
        level: LevelDocument,
        scaleFactor: Int = 2,
        enhanceStrength: Float = 0.7f,
        smoothStrength: Float = 0.6f,
        style: UpscaleStyle = UpscaleStyle.STANDARD,
        addMidPolyTrim: Boolean = style != UpscaleStyle.STANDARD
    ): LevelUpscaleResult {
        val enhanceAmt = enhanceStrength.coerceIn(0f, 1f)
        val smoothAmt = smoothStrength.coerceIn(0f, 1f)
        val activeGeomZones = level.noSmoothZones.filter { it.enabled && it.protectGeometry }
        val activeTexZones = level.noSmoothZones.filter { it.enabled && it.protectTexture }

        var smoothedCount = 0
        var protectedCount = 0
        var enhancedSurfaces = 0
        val extraTrimPlatforms = mutableListOf<TerrainPlatform>()
        val existingTrimNames = level.platforms.map { it.name }.toSet()

        val updatedPlatforms = level.platforms.map { p ->
            // Stage 1: Enhance surface color clarity (+ Render96 1996 SGI diorama / Yosi Cap stage grading)
            val texProtected = activeTexZones.any { platformOverlapsZone(p, it) }
            val enhancedColor = if (!texProtected && enhanceAmt > 0.01f) {
                enhancedSurfaces++
                val baseBoosted = enhanceArgb(p.colorArgb, enhanceAmt * if (style == UpscaleStyle.STANDARD) 0.18f else 0.28f)
                if (style == UpscaleStyle.STANDARD) {
                    baseBoosted
                } else {
                    applyRender96SgiGrade(baseBoosted, p.surface, style, enhanceAmt)
                }
            } else {
                p.colorArgb
            }

            // Stage 2: Smooth rough edges unless overlapping an enabled "Don't Smoothen" zone
            val geomProtected = activeGeomZones.any { platformOverlapsZone(p, it) }
            if (geomProtected || smoothAmt <= 0.01f) {
                if (geomProtected) protectedCount++
                p.copy(colorArgb = enhancedColor, smoothed = false)
            } else {
                val neighbor = level.platforms.firstOrNull { other ->
                    other.id != p.id &&
                        !activeGeomZones.any { platformOverlapsZone(other, it) } &&
                        abs(other.x - p.x) <= (other.width + p.width) * 0.55f &&
                        abs(other.z - p.z) <= (other.depth + p.depth) * 0.55f &&
                        abs(other.y - p.y) in 1f..75f
                }
                val newY = if (neighbor != null) {
                    p.y + (neighbor.y - p.y) * (smoothAmt * 0.18f)
                } else {
                    p.y
                }

                // Render96 mid-poly bevel/pedestal trim on large hero platforms (capped for clean poly budget)
                val isTrimCandidate = addMidPolyTrim &&
                    style != UpscaleStyle.STANDARD &&
                    !p.name.startsWith("R96 ") &&
                    p.shape == PlatformShape.BOX &&
                    p.surface != SurfaceType.WATER &&
                    p.surface != SurfaceType.DEATH_PLANE &&
                    p.width >= 300f && p.depth >= 300f &&
                    extraTrimPlatforms.size < 10
                val trimName = "R96 Bevel · ${p.name}"
                if (isTrimCandidate && trimName !in existingTrimNames) {
                    val trimColor = applyRender96TrimTone(enhancedColor, style)
                    extraTrimPlatforms += TerrainPlatform(
                        name = trimName,
                        x = p.x,
                        y = newY - p.height * 0.35f,
                        z = p.z,
                        width = p.width + 44f,
                        height = (p.height * 0.65f).coerceAtLeast(32f),
                        depth = p.depth + 44f,
                        surface = p.surface,
                        colorArgb = trimColor,
                        smoothed = true,
                        shape = PlatformShape.BOX
                    )
                }

                smoothedCount++
                p.copy(
                    y = newY,
                    colorArgb = enhancedColor,
                    smoothed = true
                )
            }
        }

        val finalSkybox = if (style != UpscaleStyle.STANDARD && style.skyboxId.isNotBlank()) {
            style.skyboxId
        } else {
            level.skyboxId
        }
        val finalAmbient = if (style != UpscaleStyle.STANDARD && style.ambientArgb != 0L) {
            style.ambientArgb
        } else {
            level.ambientColorArgb
        }

        val updatedLevel = level.copy(
            skyboxId = finalSkybox,
            ambientColorArgb = finalAmbient,
            platforms = updatedPlatforms + extraTrimPlatforms,
            upscaleFactor = scaleFactor.coerceIn(1, 4),
            textureEnhanceStrength = enhanceAmt,
            edgeSmoothStrength = smoothAmt,
            upscaleStyleId = style.id
        )
        return LevelUpscaleResult(
            level = updatedLevel,
            enhancedSurfaces = enhancedSurfaces,
            smoothedPlatforms = smoothedCount,
            protectedPlatforms = protectedCount,
            addedTrimCount = extraTrimPlatforms.size,
            style = style,
            protectedZoneNames = level.noSmoothZones.filter { it.enabled }.map { it.name }
        )
    }

    private fun applyRender96SgiGrade(
        argb: Long,
        surface: SurfaceType,
        style: UpscaleStyle,
        strength: Float
    ): Long {
        val targetHex: Long = when (style) {
            UpscaleStyle.RENDER96_FIRST_LEVELS -> when (surface) {
                SurfaceType.GRASS -> 0xFF2EB85CL
                SurfaceType.SAND -> 0xFFF0C44DL
                SurfaceType.WATER -> 0xFF0EA5E9L
                SurfaceType.SLIPPERY -> 0xFF7DD3FCL
                SurfaceType.BURNING -> 0xFFFB923CL
                SurfaceType.DEATH_PLANE -> 0xFFEF4444L
                SurfaceType.DEFAULT -> 0xFFA8A29EL
            }
            UpscaleStyle.RENDER96_YOSI_WING_CAP -> when (surface) {
                SurfaceType.GRASS -> 0xFF65A30DL
                SurfaceType.WATER -> 0xFF38BDF8L
                else -> 0xFFF5C451L
            }
            UpscaleStyle.RENDER96_YOSI_METAL_CAP -> when (surface) {
                SurfaceType.WATER -> 0xFF2DD4BFL
                SurfaceType.GRASS -> 0xFF10B981L
                else -> 0xFF64748BL
            }
            UpscaleStyle.RENDER96_YOSI_VANISH_CAP -> when (surface) {
                SurfaceType.WATER -> 0xFF60A5FAL
                SurfaceType.GRASS -> 0xFF34D399L
                else -> 0xFF818CF8L
            }
            UpscaleStyle.STANDARD -> argb
        }
        val mix = (0.34f + strength * 0.34f).coerceIn(0.2f, 0.7f)
        val c1 = argb.toInt()
        val c2 = targetHex.toInt()
        val a = Color.alpha(c1)
        val r = (Color.red(c1) * (1f - mix) + Color.red(c2) * mix).roundToInt().coerceIn(0, 255)
        val g = (Color.green(c1) * (1f - mix) + Color.green(c2) * mix).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(c1) * (1f - mix) + Color.blue(c2) * mix).roundToInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b).toLong() and 0xFFFFFFFFL
    }

    private fun applyRender96TrimTone(argb: Long, style: UpscaleStyle): Long {
        val c = argb.toInt()
        val a = Color.alpha(c)
        val tint = style.ambientArgb.toInt()
        val r = (Color.red(c) * 0.65f + Color.red(tint) * 0.20f).roundToInt().coerceIn(0, 255)
        val g = (Color.green(c) * 0.65f + Color.green(tint) * 0.20f).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(c) * 0.65f + Color.blue(tint) * 0.20f).roundToInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b).toLong() and 0xFFFFFFFFL
    }

    private fun enhanceArgb(argb: Long, boost: Float): Long {
        val c = argb.toInt()
        val a = Color.alpha(c)
        val r = Color.red(c)
        val g = Color.green(c)
        val b = Color.blue(c)
        val avg = (r + g + b) / 3f
        val nr = (avg + (r - avg) * (1f + boost * 1.4f) + boost * 12f).roundToInt().coerceIn(0, 255)
        val ng = (avg + (g - avg) * (1f + boost * 1.4f) + boost * 12f).roundToInt().coerceIn(0, 255)
        val nb = (avg + (b - avg) * (1f + boost * 1.4f) + boost * 12f).roundToInt().coerceIn(0, 255)
        return Color.argb(a, nr, ng, nb).toLong() and 0xFFFFFFFFL
    }

    private fun colorDist(c1: Int, c2: Int): Int {
        return abs(Color.red(c1) - Color.red(c2)) +
            abs(Color.green(c1) - Color.green(c2)) +
            abs(Color.blue(c1) - Color.blue(c2))
    }
}
