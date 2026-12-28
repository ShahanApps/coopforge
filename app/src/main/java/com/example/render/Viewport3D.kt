package com.example.render

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ActorDocument
import com.example.data.AnimationClip
import com.example.data.DrawLayer
import com.example.data.GeoNode
import com.example.data.LevelDocument
import com.example.data.MeshShape
import com.example.data.NoSmoothZone
import com.example.input.LocalGamepadState
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioSlate
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class V3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V3) = V3(x - o.x, y - o.y, z - o.z)
    fun cross(o: V3) = V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun dot(o: V3) = x * o.x + y * o.y + z * o.z
    fun normalized(): V3 {
        val l = kotlin.math.sqrt(x * x + y * y + z * z)
        return if (l > 1e-5f) V3(x / l, y / l, z / l) else V3(0f, 1f, 0f)
    }
}

private data class Projected(val x: Float, val y: Float, val z: Float)

private class OrbitCam(
    val yawDeg: Float,
    val pitchDeg: Float,
    val distance: Float,
    val target: V3,
    val width: Float,
    val height: Float
) {
    private val yaw = yawDeg * PI.toFloat() / 180f
    private val pitch = pitchDeg * PI.toFloat() / 180f
    private val cosY = cos(yaw)
    private val sinY = sin(yaw)
    private val cosP = cos(pitch)
    private val sinP = sin(pitch)
    private val focal = minOf(width, height) * 0.92f

    fun project(p: V3): Projected? {
        val dx = p.x - target.x
        val dy = p.y - target.y
        val dz = p.z - target.z
        val x1 = dx * cosY - dz * sinY
        val z1 = dx * sinY + dz * cosY
        val y2 = dy * cosP - z1 * sinP
        val z2 = dy * sinP + z1 * cosP + distance
        if (z2 < 20f) return null
        val scale = focal / z2
        return Projected(width * 0.5f + x1 * scale, height * 0.54f - y2 * scale, z2)
    }
}

private class RenderFace(
    val pts: List<Offset>,
    val depth: Float,
    val fill: Color,
    val stroke: Color,
    val strokeWidth: Float = 1f
)

private val LIGHT_DIR = V3(0.45f, 0.8f, 0.35f).normalized()

private fun rotateEuler(v: V3, rxDeg: Float, ryDeg: Float, rzDeg: Float): V3 {
    val rx = rxDeg * PI.toFloat() / 180f
    val ry = ryDeg * PI.toFloat() / 180f
    val rz = rzDeg * PI.toFloat() / 180f
    // X
    val cx = cos(rx); val sx = sin(rx)
    val y1 = v.y * cx - v.z * sx
    val z1 = v.y * sx + v.z * cx
    // Y
    val cy = cos(ry); val sy = sin(ry)
    val x2 = v.x * cy + z1 * sy
    val z2 = -v.x * sy + z1 * cy
    // Z
    val cz = cos(rz); val sz = sin(rz)
    val x3 = x2 * cz - y1 * sz
    val y3 = x2 * sz + y1 * cz
    return V3(x3, y3, z2)
}

private fun boxFaces(center: V3, sx: Float, sy: Float, sz: Float): List<List<V3>> {
    val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
    val v = arrayOf(
        V3(center.x - hx, center.y - hy, center.z - hz),
        V3(center.x + hx, center.y - hy, center.z - hz),
        V3(center.x + hx, center.y + hy, center.z - hz),
        V3(center.x - hx, center.y + hy, center.z - hz),
        V3(center.x - hx, center.y - hy, center.z + hz),
        V3(center.x + hx, center.y - hy, center.z + hz),
        V3(center.x + hx, center.y + hy, center.z + hz),
        V3(center.x - hx, center.y + hy, center.z + hz)
    )
    return listOf(
        listOf(v[4], v[5], v[6], v[7]), // front
        listOf(v[1], v[0], v[3], v[2]), // back
        listOf(v[0], v[4], v[7], v[3]), // left
        listOf(v[5], v[1], v[2], v[6]), // right
        listOf(v[3], v[7], v[6], v[2]), // top
        listOf(v[0], v[1], v[5], v[4])  // bottom
    )
}

private fun shapeLocalFaces(shape: MeshShape, sx: Float, sy: Float, sz: Float): List<List<V3>> {
    val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
    return when (shape) {
        MeshShape.NONE -> emptyList()
        MeshShape.CUBE -> boxFaces(V3(0f, 0f, 0f), sx, sy, sz)
        MeshShape.PLANE -> listOf(
            listOf(V3(-hx, 0f, -hz), V3(hx, 0f, -hz), V3(hx, 0f, hz), V3(-hx, 0f, hz))
        )
        MeshShape.PYRAMID -> {
            val top = V3(0f, hy, 0f)
            val b0 = V3(-hx, -hy, -hz); val b1 = V3(hx, -hy, -hz)
            val b2 = V3(hx, -hy, hz); val b3 = V3(-hx, -hy, hz)
            listOf(
                listOf(b3, b2, top), listOf(b2, b1, top),
                listOf(b1, b0, top), listOf(b0, b3, top),
                listOf(b0, b1, b2, b3)
            )
        }
        MeshShape.CYLINDER -> {
            val segs = 8
            val faces = mutableListOf<List<V3>>()
            val topRing = List(segs) { i ->
                val a = (i.toFloat() / segs) * 2f * PI.toFloat()
                V3(cos(a) * hx, hy, sin(a) * hz)
            }
            val botRing = List(segs) { i ->
                val a = (i.toFloat() / segs) * 2f * PI.toFloat()
                V3(cos(a) * hx, -hy, sin(a) * hz)
            }
            for (i in 0 until segs) {
                val n = (i + 1) % segs
                faces += listOf(botRing[i], botRing[n], topRing[n], topRing[i])
            }
            faces += topRing
            faces += botRing.reversed()
            faces
        }
        MeshShape.SPHERE -> {
            // Clean low-poly diamond/octahedral approximation ideal for N64 studio preview
            val t = V3(0f, hy, 0f); val b = V3(0f, -hy, 0f)
            val ring = List(6) { i ->
                val a = (i.toFloat() / 6f) * 2f * PI.toFloat()
                V3(cos(a) * hx, 0f, sin(a) * hz)
            }
            val out = mutableListOf<List<V3>>()
            for (i in 0 until 6) {
                val n = (i + 1) % 6
                out += listOf(ring[i], ring[n], t)
                out += listOf(ring[n], ring[i], b)
            }
            out
        }
    }
}

private fun shadeColor(base: Color, normal: V3, alphaOverride: Float = 1f): Color {
    val diff = (normal.dot(LIGHT_DIR) * 0.5f + 0.5f).coerceIn(0.32f, 1.0f)
    return Color(
        red = (base.red * diff).coerceIn(0f, 1f),
        green = (base.green * diff).coerceIn(0f, 1f),
        blue = (base.blue * diff).coerceIn(0f, 1f),
        alpha = base.alpha * alphaOverride
    )
}

private fun DrawScope.drawGroundGrid(cam: OrbitCam, extent: Float, step: Float, showAxes: Boolean) {
    var i = -extent
    while (i <= extent) {
        val major = (i.toInt() == 0)
        val col = if (major) StudioBorder.copy(alpha = 0.7f) else StudioBorder.copy(alpha = 0.28f)
        val a1 = cam.project(V3(i, 0f, -extent))
        val b1 = cam.project(V3(i, 0f, extent))
        if (a1 != null && b1 != null) drawLine(col, Offset(a1.x, a1.y), Offset(b1.x, b1.y), if (major) 1.5f else 1f)
        val a2 = cam.project(V3(-extent, 0f, i))
        val b2 = cam.project(V3(extent, 0f, i))
        if (a2 != null && b2 != null) drawLine(col, Offset(a2.x, a2.y), Offset(b2.x, b2.y), if (major) 1.5f else 1f)
        i += step
    }
    if (showAxes) {
        val o = cam.project(V3(0f, 0f, 0f))
        val xEnd = cam.project(V3(step * 2.2f, 0f, 0f))
        val yEnd = cam.project(V3(0f, step * 2.2f, 0f))
        val zEnd = cam.project(V3(0f, 0f, step * 2.2f))
        if (o != null && xEnd != null) drawLine(StudioRuby, Offset(o.x, o.y), Offset(xEnd.x, xEnd.y), 2.5f, cap = StrokeCap.Round)
        if (o != null && yEnd != null) drawLine(StudioEmerald, Offset(o.x, o.y), Offset(yEnd.x, yEnd.y), 2.5f, cap = StrokeCap.Round)
        if (o != null && zEnd != null) drawLine(StudioCyan, Offset(o.x, o.y), Offset(zEnd.x, zEnd.y), 2.5f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawFaces(faces: List<RenderFace>) {
    faces.sortedByDescending { it.depth }.forEach { f ->
        if (f.pts.size < 3) return@forEach
        val path = Path().apply {
            moveTo(f.pts[0].x, f.pts[0].y)
            for (k in 1 until f.pts.size) lineTo(f.pts[k].x, f.pts[k].y)
            close()
        }
        drawPath(path, f.fill)
        drawPath(path, f.stroke, style = Stroke(width = f.strokeWidth))
    }
}

@Composable
fun LevelViewport3D(
    level: LevelDocument,
    selectedObjectId: String?,
    selectedPlatformId: String?,
    showGrid: Boolean,
    showAxes: Boolean,
    onSelectObject: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var yaw by remember { mutableFloatStateOf(32f) }
    var pitch by remember { mutableFloatStateOf(26f) }
    var distance by remember { mutableFloatStateOf(2100f) }
    var hitPoints by remember { mutableStateOf<List<Pair<String, Offset>>>(emptyList()) }
    val gpFlow = LocalGamepadState.current
    val gp by gpFlow.collectAsState()

    LaunchedEffect(gp.resetCameraTick) {
        if (gp.resetCameraTick > 0) {
            yaw = 32f; pitch = 26f; distance = 2100f
        }
    }
    LaunchedEffect(gp.isConnected) {
        if (!gp.isConnected) return@LaunchedEffect
        while (true) {
            val s = gpFlow.value
            val ox = if (abs(s.rightX) > 0.01f) s.rightX else s.leftX
            val oy = if (abs(s.rightY) > 0.01f) s.rightY else s.leftY
            if (abs(ox) > 0.01f || abs(oy) > 0.01f) {
                yaw += ox * 2.8f
                pitch = (pitch + oy * 2.1f).coerceIn(-10f, 82f)
            }
            if (s.rightTrigger > 0.05f) distance = (distance - s.rightTrigger * 48f).coerceAtLeast(650f)
            if (s.leftTrigger > 0.05f) distance = (distance + s.leftTrigger * 48f).coerceAtMost(4800f)
            delay(16L)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0F1A), StudioObsidian, Color(0xFF090B10))
                )
            )
            .border(1.dp, StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("level_3d_viewport")
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        yaw += dragAmount.x * 0.42f
                        pitch = (pitch + dragAmount.y * 0.35f).coerceIn(-10f, 82f)
                    }
                }
                .pointerInput(hitPoints) {
                    detectTapGestures { tap ->
                        val nearest = hitPoints
                            .map { it.first to hypot(tap.x - it.second.x, tap.y - it.second.y) }
                            .filter { it.second < 44f }
                            .minByOrNull { it.second }
                        onSelectObject(nearest?.first)
                    }
                }
        ) {
            val cam = OrbitCam(yaw, pitch, distance, V3(0f, 120f, -320f), size.width, size.height)
            if (showGrid) drawGroundGrid(cam, 1600f, 400f, showAxes)

            val faces = mutableListOf<RenderFace>()
            level.platforms.forEach { p ->
                val isSel = p.id == selectedPlatformId
                val base = Color(p.colorArgb)
                val stroke = when {
                    isSel -> StudioCyan
                    p.smoothed -> StudioEmerald.copy(alpha = 0.72f)
                    else -> Color.Black.copy(alpha = 0.38f)
                }
                boxFaces(V3(p.x, p.y - p.height * 0.5f, p.z), p.width, p.height, p.depth).forEach { verts ->
                    val proj = verts.mapNotNull { cam.project(it) }
                    if (proj.size == verts.size) {
                        val n = (verts[1] - verts[0]).cross(verts[2] - verts[0]).normalized()
                        faces += RenderFace(
                            pts = proj.map { Offset(it.x, it.y) },
                            depth = proj.map { it.z }.average().toFloat(),
                            fill = shadeColor(base, n, 0.92f),
                            stroke = stroke,
                            strokeWidth = if (isSel) 2.2f else if (p.smoothed) 1.4f else 1f
                        )
                    }
                }
            }
            drawFaces(faces)

            // Draw enabled "Don't Smoothen" (Keep-Sharp) wireframe ranges
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
            level.noSmoothZones.filter { it.enabled }.forEach { zone ->
                drawKeepSharpBox(cam, zone, dashEffect)
            }

            // Draw Mario Spawn beacon
            cam.project(V3(level.marioSpawn.x, level.marioSpawn.y, level.marioSpawn.z))?.let { sp ->
                drawCircle(StudioEmerald.copy(alpha = 0.28f), 20f, Offset(sp.x, sp.y))
                drawCircle(StudioEmerald, 8f, Offset(sp.x, sp.y))
            }

            // Draw Objects and capture hit-test screen coordinates
            val newHits = mutableListOf<Pair<String, Offset>>()
            level.objects.forEach { obj ->
                val p = cam.project(V3(obj.x, obj.y, obj.z)) ?: return@forEach
                val isSel = obj.id == selectedObjectId
                val color = when {
                    obj.modelId.contains("STAR") -> StudioAmber
                    obj.modelId.contains("COIN") -> Color(0xFFFACC15)
                    obj.modelId.contains("GOOMBA") || obj.modelId.contains("BOBOMB") -> StudioRuby
                    obj.modelId.contains("BOX") -> StudioCyan
                    else -> Color(0xFFA78BFA)
                }
                val r = if (isSel) 15f else 10f
                if (isSel) {
                    drawCircle(StudioCyan.copy(alpha = 0.28f), 25f, Offset(p.x, p.y))
                    drawCircle(StudioCyan, 19f, Offset(p.x, p.y), style = Stroke(2.2f))
                }
                drawCircle(color, r, Offset(p.x, p.y))
                drawCircle(Color.White.copy(alpha = 0.65f), r * 0.35f, Offset(p.x - r * 0.28f, p.y - r * 0.28f))
                newHits += obj.id to Offset(p.x, p.y)
            }
            if (newHits != hitPoints) hitPoints = newHits
        }

        ViewportOverlayHud(
            badge = "ORBIT ${yaw.toInt()}° / ${pitch.toInt()}°",
            onZoomIn = { distance = (distance * 0.8f).coerceAtLeast(650f) },
            onZoomOut = { distance = (distance * 1.25f).coerceAtMost(4800f) },
            onReset = { yaw = 32f; pitch = 26f; distance = 2100f }
        )
    }
}

private fun DrawScope.drawKeepSharpBox(cam: OrbitCam, zone: NoSmoothZone, dashEffect: PathEffect) {
    val minX = minOf(zone.minX, zone.maxX)
    val maxX = maxOf(zone.minX, zone.maxX)
    val minY = minOf(zone.minY, zone.maxY)
    val maxY = maxOf(zone.minY, zone.maxY)
    val minZ = minOf(zone.minZ, zone.maxZ)
    val maxZ = maxOf(zone.minZ, zone.maxZ)
    val corners = arrayOf(
        V3(minX, minY, minZ), V3(maxX, minY, minZ),
        V3(maxX, maxY, minZ), V3(minX, maxY, minZ),
        V3(minX, minY, maxZ), V3(maxX, minY, maxZ),
        V3(maxX, maxY, maxZ), V3(minX, maxY, maxZ)
    )
    val proj = corners.map { cam.project(it) }
    val edges = arrayOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 0,
        4 to 5, 5 to 6, 6 to 7, 7 to 4,
        0 to 4, 1 to 5, 2 to 6, 3 to 7
    )
    // Faint translucent top cap to highlight protected range clearly
    val top = listOfNotNull(proj[3], proj[7], proj[6], proj[2])
    if (top.size == 4) {
        val capPath = Path().apply {
            moveTo(top[0].x, top[0].y)
            lineTo(top[1].x, top[1].y)
            lineTo(top[2].x, top[2].y)
            lineTo(top[3].x, top[3].y)
            close()
        }
        drawPath(capPath, StudioAmber.copy(alpha = 0.14f))
    }
    edges.forEach { (a, b) ->
        val pa = proj[a]; val pb = proj[b]
        if (pa != null && pb != null) {
            drawLine(
                color = StudioAmber.copy(alpha = 0.9f),
                start = Offset(pa.x, pa.y),
                end = Offset(pb.x, pb.y),
                strokeWidth = 2.0f,
                pathEffect = dashEffect
            )
        }
    }
}

@Composable
fun ActorViewport3D(
    actor: ActorDocument,
    activeClip: AnimationClip?,
    currentFrame: Float,
    selectedNodeId: String?,
    showOnionSkin: Boolean,
    showGrid: Boolean,
    showAxes: Boolean,
    onSelectNode: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var yaw by remember { mutableFloatStateOf(24f) }
    var pitch by remember { mutableFloatStateOf(16f) }
    var distance by remember { mutableFloatStateOf(390f) }
    var hitPoints by remember { mutableStateOf<List<Pair<String, Offset>>>(emptyList()) }
    val gpFlow = LocalGamepadState.current
    val gp by gpFlow.collectAsState()

    LaunchedEffect(gp.resetCameraTick) {
        if (gp.resetCameraTick > 0) {
            yaw = 24f; pitch = 16f; distance = 390f
        }
    }
    LaunchedEffect(gp.isConnected) {
        if (!gp.isConnected) return@LaunchedEffect
        while (true) {
            val s = gpFlow.value
            val ox = if (abs(s.rightX) > 0.01f) s.rightX else s.leftX
            val oy = if (abs(s.rightY) > 0.01f) s.rightY else s.leftY
            if (abs(ox) > 0.01f || abs(oy) > 0.01f) {
                yaw += ox * 2.8f
                pitch = (pitch + oy * 2.0f).coerceIn(-25f, 75f)
            }
            if (s.rightTrigger > 0.05f) distance = (distance - s.rightTrigger * 10f).coerceAtLeast(160f)
            if (s.leftTrigger > 0.05f) distance = (distance + s.leftTrigger * 10f).coerceAtMost(900f)
            delay(16L)
        }
    }

    val pose = remember(activeClip, currentFrame) {
        AnimationEvaluator.sampleClip(activeClip, currentFrame)
    }
    val ghostPose = remember(activeClip, currentFrame, showOnionSkin) {
        if (showOnionSkin && activeClip != null) {
            AnimationEvaluator.sampleClip(activeClip, (currentFrame - 4f).coerceAtLeast(activeClip.startFrame.toFloat()))
        } else {
            emptyMap()
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0C1220), StudioObsidian, Color(0xFF0A0D14))
                )
            )
            .border(1.dp, StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("actor_3d_viewport")
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        yaw += dragAmount.x * 0.48f
                        pitch = (pitch + dragAmount.y * 0.35f).coerceIn(-25f, 75f)
                    }
                }
                .pointerInput(hitPoints) {
                    detectTapGestures { tap ->
                        val nearest = hitPoints
                            .map { it.first to hypot(tap.x - it.second.x, tap.y - it.second.y) }
                            .filter { it.second < 42f }
                            .minByOrNull { it.second }
                        onSelectNode(nearest?.first)
                    }
                }
        ) {
            val cam = OrbitCam(yaw, pitch, distance, V3(0f, 62f, 0f), size.width, size.height)
            if (showGrid) drawGroundGrid(cam, 180f, 45f, showAxes)

            if (showOnionSkin && ghostPose.isNotEmpty()) {
                val ghostFaces = collectActorFaces(actor.geoNodes, ghostPose, cam, selectedNodeId = null, alphaMul = 0.2f).first
                drawFaces(ghostFaces)
            }

            val (faces, joints) = collectActorFaces(actor.geoNodes, pose, cam, selectedNodeId, 1f)
            drawFaces(faces)

            val newHits = mutableListOf<Pair<String, Offset>>()
            joints.forEach { (node, pos, parentPos) ->
                if (parentPos != null) {
                    drawLine(StudioCyan.copy(alpha = 0.45f), parentPos, pos, 1.8f)
                }
                val isSel = node.id == selectedNodeId
                if (isSel) {
                    drawCircle(StudioAmber.copy(alpha = 0.3f), 15f, pos)
                    drawCircle(StudioAmber, 7f, pos)
                } else {
                    drawCircle(StudioCyan.copy(alpha = 0.85f), 4f, pos)
                }
                newHits += node.id to pos
            }
            if (newHits != hitPoints) hitPoints = newHits
        }

        ViewportOverlayHud(
            badge = if (activeClip != null) "F${currentFrame.toInt()}/${activeClip.loopEnd}" else "RIG VIEW",
            onZoomIn = { distance = (distance * 0.82f).coerceAtLeast(160f) },
            onZoomOut = { distance = (distance * 1.22f).coerceAtMost(900f) },
            onReset = { yaw = 24f; pitch = 16f; distance = 390f }
        )
    }
}

private data class JointMarker(val node: GeoNode, val screen: Offset, val parentScreen: Offset?)

private fun collectActorFaces(
    nodes: List<GeoNode>,
    poseMap: Map<String, BonePose>,
    cam: OrbitCam,
    selectedNodeId: String?,
    alphaMul: Float
): Pair<List<RenderFace>, List<JointMarker>> {
    val byId = nodes.associateBy { it.id }
    val worldPos = mutableMapOf<String, V3>()
    val worldRot = mutableMapOf<String, Triple<Float, Float, Float>>()

    fun resolve(node: GeoNode): Pair<V3, Triple<Float, Float, Float>> {
        worldPos[node.id]?.let { p -> return p to worldRot[node.id]!! }
        val pPose = poseMap[node.id] ?: BonePose()
        val localOffset = V3(node.offsetX + pPose.tx, node.offsetY + pPose.ty, node.offsetZ + pPose.tz)
        val parent = node.parentId?.let { byId[it] }
        if (parent == null) {
            val r = Triple(pPose.rx, pPose.ry, pPose.rz)
            worldPos[node.id] = localOffset
            worldRot[node.id] = r
            return localOffset to r
        }
        val (pp, pr) = resolve(parent)
        val rotatedOffset = rotateEuler(localOffset, pr.first, pr.second, pr.third)
        val wp = pp + rotatedOffset
        val wr = Triple(pr.first + pPose.rx, pr.second + pPose.ry, pr.third + pPose.rz)
        worldPos[node.id] = wp
        worldRot[node.id] = wr
        return wp to wr
    }

    val faces = mutableListOf<RenderFace>()
    val markers = mutableListOf<JointMarker>()

    nodes.forEach { node ->
        val (wp, wr) = resolve(node)
        val projCenter = cam.project(wp)
        val parentProj = node.parentId?.let { pid -> worldPos[pid]?.let { cam.project(it) } }
        if (projCenter != null) {
            markers += JointMarker(
                node = node,
                screen = Offset(projCenter.x, projCenter.y),
                parentScreen = parentProj?.let { Offset(it.x, it.y) }
            )
        }
        if (node.meshShape == MeshShape.NONE) return@forEach
        val isSel = node.id == selectedNodeId
        val baseAlpha = if (node.drawLayer == DrawLayer.TRANSPARENT) 0.58f else 0.96f
        val baseColor = Color(node.colorArgb)
        val stroke = if (isSel) StudioAmber else Color.Black.copy(alpha = 0.35f)
        val localFaces = shapeLocalFaces(
            node.meshShape,
            node.sizeX * node.scale,
            node.sizeY * node.scale,
            node.sizeZ * node.scale
        )
        localFaces.forEach { verts ->
            val worldVerts = verts.map { v -> wp + rotateEuler(v, wr.first, wr.second, wr.third) }
            val proj = worldVerts.mapNotNull { cam.project(it) }
            if (proj.size == worldVerts.size && worldVerts.size >= 3) {
                val n = (worldVerts[1] - worldVerts[0]).cross(worldVerts[2] - worldVerts[0]).normalized()
                faces += RenderFace(
                    pts = proj.map { Offset(it.x, it.y) },
                    depth = proj.map { it.z }.average().toFloat(),
                    fill = shadeColor(baseColor, n, baseAlpha * alphaMul),
                    stroke = stroke,
                    strokeWidth = if (isSel) 2.2f else 1f
                )
            }
        }
    }
    return faces to markers
}

@Composable
private fun ViewportOverlayHud(
    badge: String,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onReset: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Surface(
            color = StudioSlate.copy(alpha = 0.85f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .border(1.dp, StudioBorder.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium,
                color = StudioCyan,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(onClick = onZoomIn, modifier = Modifier.testTag("viewport_zoom_in")) {
                Icon(Icons.Rounded.Add, contentDescription = "Zoom in", tint = StudioCyan, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onZoomOut, modifier = Modifier.testTag("viewport_zoom_out")) {
                Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", tint = StudioCyan, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onReset, modifier = Modifier.testTag("viewport_reset_cam")) {
                Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Reset camera", tint = StudioAmber, modifier = Modifier.size(18.dp))
            }
        }
    }
}
