package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.codec.ModPackCodec
import com.example.data.CoopDxBindableAction
import com.example.data.CoopDxControlsConfig
import com.example.data.LevelDocument
import com.example.data.PlatformShape
import com.example.data.StudioProject
import com.example.data.TerrainPlatform
import com.example.input.GamepadController
import com.example.input.LocalGamepadState
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioSlate
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private data class SandboxLogEntry(
    val id: Int,
    val tag: String,
    val message: String,
    val color: Color
)

private data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    fun cross(o: Vec3) = Vec3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
    fun normalized(): Vec3 {
        val l = sqrt(x * x + y * y + z * z)
        return if (l > 1e-5f) Vec3(x / l, y / l, z / l) else Vec3(0f, 1f, 0f)
    }
}

private data class ProjPt(val x: Float, val y: Float, val z: Float)

private class SandboxCam(
    yawDeg: Float,
    pitchDeg: Float,
    val distance: Float,
    val target: Vec3,
    val width: Float,
    val height: Float
) {
    private val yaw = yawDeg * PI.toFloat() / 180f
    private val pitch = pitchDeg * PI.toFloat() / 180f
    private val cosY = cos(yaw); private val sinY = sin(yaw)
    private val cosP = cos(pitch); private val sinP = sin(pitch)
    private val focal = minOf(width, height) * 0.96f

    fun project(p: Vec3): ProjPt? {
        val dx = p.x - target.x
        val dy = p.y - target.y
        val dz = p.z - target.z
        val x1 = dx * cosY - dz * sinY
        val z1 = dx * sinY + dz * cosY
        val y2 = dy * cosP - z1 * sinP
        val z2 = dy * sinP + z1 * cosP + distance
        if (z2 < 24f) return null
        val s = focal / z2
        return ProjPt(width * 0.5f + x1 * s, height * 0.56f - y2 * s, z2)
    }
}

private val SUN_DIR = Vec3(0.42f, 0.84f, 0.34f).normalized()

@Composable
fun CoopDxPreviewScreen(
    project: StudioProject,
    controls: CoopDxControlsConfig,
    isHorizontal: Boolean,
    gamepadController: GamepadController?,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val level = remember(project) {
        project.level ?: project.modPack?.attachedLevels?.firstOrNull() ?: LevelDocument(
            platforms = listOf(
                TerrainPlatform(name = "Sandbox Deck", x = 0f, y = 0f, z = 0f, width = 1000f, height = 80f, depth = 1000f)
            )
        )
    }
    val customMove = remember(project) { project.actor?.movesets?.firstOrNull() }
    val palette = remember(project) { project.actor?.charSelect?.palette }
    val shirtColor = remember(palette) { palette?.shirt?.let { parseHexColor(it, StudioRuby) } ?: Color(0xFFEF4444) }
    val pantsColor = remember(palette) { palette?.pants?.let { parseHexColor(it, StudioCyan) } ?: Color(0xFF2563EB) }
    val capColor = remember(palette) { palette?.cap?.let { parseHexColor(it, StudioRuby) } ?: Color(0xFFEF4444) }

    val gamepadState by LocalGamepadState.current.collectAsStateWithLifecycle()

    // Suppress global studio shortcuts while preview sandbox is active
    DisposableEffect(gamepadController) {
        gamepadController?.suppressGlobalShortcuts = true
        onDispose { gamepadController?.suppressGlobalShortcuts = false }
    }

    var playerX by remember(project.id) { mutableFloatStateOf(level.marioSpawn.x) }
    var playerY by remember(project.id) { mutableFloatStateOf(level.marioSpawn.y) }
    var playerZ by remember(project.id) { mutableFloatStateOf(level.marioSpawn.z) }
    var velX by remember(project.id) { mutableFloatStateOf(0f) }
    var velY by remember(project.id) { mutableFloatStateOf(0f) }
    var velZ by remember(project.id) { mutableFloatStateOf(0f) }
    var facingYaw by remember(project.id) { mutableFloatStateOf(level.marioYaw) }
    var isGrounded by remember(project.id) { mutableStateOf(false) }
    var isCrouching by remember(project.id) { mutableStateOf(false) }
    var isGroundPounding by remember(project.id) { mutableStateOf(false) }
    var actionLabel by remember(project.id) { mutableStateOf("ACT_IDLE") }
    var actionTimer by remember(project.id) { mutableIntStateOf(0) }

    var camYaw by remember(project.id) { mutableFloatStateOf(20f) }
    var camPitch by remember(project.id) { mutableFloatStateOf(22f) }
    var camDistance by remember(project.id) { mutableFloatStateOf(1280f) }
    var worldTick by remember { mutableFloatStateOf(0f) }

    var collectedIds by remember(project.id) { mutableStateOf(emptySet<String>()) }
    var coinCount by remember(project.id) { mutableIntStateOf(0) }
    var starCount by remember(project.id) { mutableIntStateOf(0) }
    var showLog by remember { mutableStateOf(isHorizontal) }

    // Virtual touch pad state
    var touchStickX by remember { mutableFloatStateOf(0f) }
    var touchStickY by remember { mutableFloatStateOf(0f) }
    var touchJumpReq by remember { mutableStateOf(false) }
    var touchAttackReq by remember { mutableStateOf(false) }
    var touchCrouchHeld by remember { mutableStateOf(false) }
    var touchCustomReq by remember { mutableStateOf(false) }
    var touchCamLeft by remember { mutableStateOf(false) }
    var touchCamRight by remember { mutableStateOf(false) }

    // Edge-detection for physical gamepad buttons
    var prevKeys by remember { mutableStateOf(emptySet<Int>()) }

    var nextLogId by remember { mutableIntStateOf(1) }
    val logs = remember(project.id) { mutableStateListOf<SandboxLogEntry>() }
    val logListState = rememberLazyListState()

    fun pushLog(tag: String, msg: String, color: Color) {
        if (logs.size >= 80) logs.removeAt(0)
        logs += SandboxLogEntry(nextLogId++, tag, msg, color)
    }

    fun resetSandbox() {
        playerX = level.marioSpawn.x
        playerY = level.marioSpawn.y
        playerZ = level.marioSpawn.z
        velX = 0f; velY = 0f; velZ = 0f
        isGroundPounding = false
        actionLabel = "ACT_IDLE"
        collectedIds = emptySet()
        coinCount = 0
        starCount = 0
        pushLog("RESET", "Respawned at (${playerX.toInt()}, ${playerY.toInt()}, ${playerZ.toInt()})", StudioCyan)
    }

    LaunchedEffect(project.id) {
        logs.clear()
        val modName = project.modPack?.displayName ?: project.name
        pushLog("INIT", "Loaded '$modName' (${level.platforms.size} plats, ${level.objects.size} objs)", StudioEmerald)
        val plan = ModPackCodec.computeExportPlan(project)
        if (plan.requiresSplit) {
            pushLog("PART", "35 MB split active: ${plan.parts.size} linked mods verified (_G.${project.symbolName.uppercase()}_PARTS)", StudioAmber)
        } else {
            pushLog("PART", "Single mod package (${ModPackCodec.formatBytes(plan.totalBytes)} ≤ 35 MB)", StudioCyan)
        }
        project.modPack?.files?.firstOrNull { it.path == "main.lua" }?.let {
            pushLog("HOOK", "HOOK_ON_LEVEL_INIT -> main.lua ready", StudioEmerald)
        }
        project.modPack?.romPortReport?.let { r ->
            pushLog("ROM", "${r.internalTitle} (${r.region} · ${r.mio0BlockCount} MIO0 blocks)", StudioAmber)
        }
    }

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            logListState.animateScrollToItem(logs.lastIndex)
        }
    }

    // Physics & input loop (~60Hz)
    LaunchedEffect(project.id, controls) {
        while (true) {
            worldTick += 0.045f
            val curKeys = gamepadState.pressedKeyCodes
            val newlyPressed = curKeys - prevKeys
            prevKeys = curKeys

            val jumpPressed = touchJumpReq || (controls.jumpKey in newlyPressed)
            val attackPressed = touchAttackReq || (controls.attackKey in newlyPressed)
            val crouchHeld = touchCrouchHeld || (controls.crouchKey in curKeys)
            val crouchPressed = (controls.crouchKey in newlyPressed)
            val customPressed = touchCustomReq || (controls.customMoveKey in newlyPressed)
            val resetPressed = (controls.pauseKey in newlyPressed)
            val camL = touchCamLeft || (controls.camLeftKey in curKeys)
            val camR = touchCamRight || (controls.camRightKey in curKeys)

            touchJumpReq = false
            touchAttackReq = false
            touchCustomReq = false

            if (resetPressed) resetSandbox()

            // Camera rotation from bound C-buttons + right stick
            val sens = controls.cameraSensitivity
            if (camL) camYaw -= 2.4f * sens
            if (camR) camYaw += 2.4f * sens
            if (abs(gamepadState.rightX) > 0.05f) camYaw += gamepadState.rightX * 2.8f * sens
            if (abs(gamepadState.rightY) > 0.05f) {
                val inv = if (controls.invertCameraY) -1f else 1f
                camPitch = (camPitch + gamepadState.rightY * 1.8f * sens * inv).coerceIn(-5f, 65f)
            }

            // Movement vector from touch stick or physical left stick
            val rawX = if (abs(touchStickX) > abs(gamepadState.leftX)) touchStickX else gamepadState.leftX
            val rawY = if (abs(touchStickY) > abs(gamepadState.leftY)) touchStickY else gamepadState.leftY
            val moveMag = sqrt(rawX * rawX + rawY * rawY).coerceAtMost(1f)
            val yawRad = camYaw * PI.toFloat() / 180f

            val forwardX = sin(yawRad)
            val forwardZ = -cos(yawRad)
            val rightX = cos(yawRad)
            val rightZ = sin(yawRad)

            isCrouching = crouchHeld && isGrounded
            val maxSpeed = when {
                isCrouching -> 4f
                moveMag > 0.1f -> 15.5f * moveMag
                else -> 0f
            }

            if (moveMag > 0.08f && !isGroundPounding) {
                val dirX = (rightX * rawX - forwardX * rawY)
                val dirZ = (rightZ * rawX - forwardZ * rawY)
                val len = sqrt(dirX * dirX + dirZ * dirZ).coerceAtLeast(0.001f)
                val nx = dirX / len
                val nz = dirZ / len
                velX = velX * 0.72f + (nx * maxSpeed) * 0.28f
                velZ = velZ * 0.72f + (nz * maxSpeed) * 0.28f
                facingYaw = atan2(nx, nz) * 180f / PI.toFloat()
            } else if (isGrounded) {
                velX *= 0.78f
                velZ *= 0.78f
            } else {
                velX *= 0.96f
                velZ *= 0.96f
            }

            if (jumpPressed && isGrounded) {
                velY = if (isCrouching) 32f else 24.5f
                isGrounded = false
                isGroundPounding = false
                actionLabel = if (isCrouching) "ACT_BACKFLIP" else "ACT_JUMP"
                actionTimer = 14
                pushLog("ACT", "$actionLabel (vel.y=${velY.toInt()})", StudioCyan)
            }

            if (attackPressed && actionTimer < 4) {
                val fx = sin(facingYaw * PI.toFloat() / 180f)
                val fz = cos(facingYaw * PI.toFloat() / 180f)
                velX += fx * 18f
                velZ += fz * 18f
                if (!isGrounded) {
                    velY = maxOf(velY, 8f)
                    actionLabel = "ACT_DIVE"
                } else {
                    actionLabel = "ACT_PUNCHING"
                }
                actionTimer = 14
                pushLog("ACT", "$actionLabel triggered", StudioAmber)
            }

            if (crouchPressed && !isGrounded && !isGroundPounding) {
                isGroundPounding = true
                velX = 0f; velZ = 0f; velY = -30f
                actionLabel = "ACT_GROUND_POUND"
                actionTimer = 20
                pushLog("ACT", "ACT_GROUND_POUND!", StudioRuby)
            }

            if (customPressed) {
                val fx = sin(facingYaw * PI.toFloat() / 180f)
                val fz = cos(facingYaw * PI.toFloat() / 180f)
                val fwd = (customMove?.forwardVel ?: 48f) * 0.42f
                val up = (customMove?.upwardVel ?: 18f) * 0.85f
                velX = fx * fwd
                velZ = fz * fwd
                velY = up
                isGrounded = false
                isGroundPounding = false
                val actName = customMove?.actionId ?: "ACT_CUSTOM_DASH"
                actionLabel = actName
                actionTimer = 20
                pushLog("LUA", "HOOK_MARIO_UPDATE -> $actName (fwd=${fwd.toInt()}, y=${up.toInt()})", StudioEmerald)
            }

            // Gravity
            velY = (velY - 1.35f).coerceAtLeast(-38f)

            val prevY = playerY
            playerX += velX
            playerY += velY
            playerZ += velZ

            // Ground / Ramp collision across all platforms
            var landedOn: TerrainPlatform? = null
            var bestGroundY = -99999f
            for (p in level.platforms) {
                val hx = p.width * 0.5f + 26f
                val hz = p.depth * 0.5f + 26f
                if (playerX in (p.x - hx)..(p.x + hx) && playerZ in (p.z - hz)..(p.z + hz)) {
                    val surfY = samplePlatformTopY(p, playerX, playerZ)
                    if (prevY >= surfY - 40f && playerY <= surfY && velY <= 0f && surfY > bestGroundY) {
                        bestGroundY = surfY
                        landedOn = p
                    }
                }
            }

            if (landedOn != null) {
                playerY = bestGroundY
                velY = 0f
                val wasAir = !isGrounded
                isGrounded = true
                if (wasAir && isGroundPounding) {
                    pushLog("EVENT", "Ground-pound impact on ${landedOn.name}", StudioAmber)
                }
                isGroundPounding = false
            } else {
                isGrounded = false
            }

            if (playerY < -900f) {
                pushLog("WARN", "Fell into void — respawning", StudioRuby)
                resetSandbox()
            }

            if (actionTimer > 0) {
                actionTimer--
            } else {
                actionLabel = when {
                    !isGrounded -> "ACT_FREEFALL"
                    isCrouching -> "ACT_CROUCHING"
                    sqrt(velX * velX + velZ * velZ) > 1.8f -> "ACT_WALKING"
                    else -> "ACT_IDLE"
                }
            }

            // Object pickups (coins / stars)
            level.objects.forEach { obj ->
                if (obj.id !in collectedIds) {
                    val d = sqrt((playerX - obj.x) * (playerX - obj.x) + (playerY + 45f - obj.y) * (playerY + 45f - obj.y) + (playerZ - obj.z) * (playerZ - obj.z))
                    if (d < 115f) {
                        if (obj.modelId.contains("STAR", ignoreCase = true)) {
                            collectedIds = collectedIds + obj.id
                            starCount++
                            pushLog("STAR", "Collected ${obj.name}! (total=$starCount)", StudioAmber)
                        } else if (obj.modelId.contains("COIN", ignoreCase = true)) {
                            collectedIds = collectedIds + obj.id
                            coinCount++
                            pushLog("COIN", "Picked up ${obj.name} (+1 -> $coinCount)", StudioEmerald)
                        }
                    }
                }
            }

            delay(16L)
        }
    }

    val skyTop = remember(level.skyboxId) {
        when {
            level.skyboxId.contains("FLAME", true) || level.skyboxId.contains("LAVA", true) -> Color(0xFF451A14)
            level.skyboxId.contains("SPOOKY", true) -> Color(0xFF1E1630)
            level.skyboxId.contains("DESERT", true) -> Color(0xFF6B4C24)
            else -> Color(0xFF0E2944)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(skyTop, StudioObsidian)))
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // 3D Playable Canvas
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(controls.invertCameraY, controls.cameraSensitivity) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                camYaw += dragAmount.x * 0.28f * controls.cameraSensitivity
                                val inv = if (controls.invertCameraY) -1f else 1f
                                camPitch = (camPitch + dragAmount.y * 0.22f * controls.cameraSensitivity * inv).coerceIn(-5f, 65f)
                            }
                        }
                ) {
                    val target = Vec3(playerX, playerY + 80f, playerZ)
                    val cam = SandboxCam(camYaw, camPitch, camDistance, target, size.width, size.height)

                    // Ground horizon grid
                    val gCol = StudioBorder.copy(alpha = 0.22f)
                    for (g in -2400..2400 step 400) {
                        val a = cam.project(Vec3(g.toFloat(), -20f, -2400f))
                        val b = cam.project(Vec3(g.toFloat(), -20f, 2400f))
                        if (a != null && b != null) drawLine(gCol, Offset(a.x, a.y), Offset(b.x, b.y), 1f)
                        val c = cam.project(Vec3(-2400f, -20f, g.toFloat()))
                        val d = cam.project(Vec3(2400f, -20f, g.toFloat()))
                        if (c != null && d != null) drawLine(gCol, Offset(c.x, c.y), Offset(d.x, d.y), 1f)
                    }

                    // Draw platforms sorted back-to-front
                    data class Poly(val pts: List<Offset>, val depth: Float, val fill: Color, val stroke: Color)
                    val polys = mutableListOf<Poly>()

                    level.platforms.forEach { p ->
                        val baseColor = Color(p.colorArgb)
                        val faces = buildPlatformFaces(p)
                        faces.forEach { face ->
                            val projected = face.mapNotNull { cam.project(it) }
                            if (projected.size == face.size) {
                                val e1 = face[1] - face[0]
                                val e2 = face[2] - face[0]
                                val n = e1.cross(e2).normalized()
                                val light = (0.48f + 0.52f * abs(n.dot(SUN_DIR))).coerceIn(0.35f, 1.0f)
                                val shaded = Color(baseColor.red * light, baseColor.green * light, baseColor.blue * light, 1f)
                                val avgZ = projected.map { it.z }.average().toFloat()
                                polys += Poly(projected.map { Offset(it.x, it.y) }, avgZ, shaded, Color.Black.copy(alpha = 0.25f))
                            }
                        }
                    }

                    // Draw Mario-style character rig
                    val bob = if (isGrounded && sqrt(velX * velX + velZ * velZ) > 2f) sin(worldTick * 7f) * 6f else 0f
                    val bodyScaleY = if (isCrouching) 0.65f else 1f
                    val rigParts = listOf(
                        Triple(Vec3(playerX, playerY + 26f * bodyScaleY, playerZ), Vec3(46f, 44f * bodyScaleY, 34f), pantsColor),
                        Triple(Vec3(playerX, playerY + (62f + bob) * bodyScaleY, playerZ), Vec3(48f, 38f * bodyScaleY, 34f), shirtColor),
                        Triple(Vec3(playerX, playerY + (96f + bob) * bodyScaleY, playerZ), Vec3(38f, 36f, 38f), Color(0xFFFDBA74)),
                        Triple(Vec3(playerX, playerY + (116f + bob) * bodyScaleY, playerZ), Vec3(44f, 16f, 46f), capColor)
                    )
                    rigParts.forEach { (center, dims, col) ->
                        val fList = makeBoxFaces(center, dims.x, dims.y, dims.z)
                        fList.forEach { f ->
                            val pr = f.mapNotNull { cam.project(it) }
                            if (pr.size == 4) {
                                val avgZ = pr.map { it.z }.average().toFloat() - 10f
                                polys += Poly(pr.map { Offset(it.x, it.y) }, avgZ, col, Color.White.copy(alpha = 0.16f))
                            }
                        }
                    }

                    polys.sortedByDescending { it.depth }.forEach { poly ->
                        val path = Path().apply {
                            moveTo(poly.pts[0].x, poly.pts[0].y)
                            for (i in 1 until poly.pts.size) lineTo(poly.pts[i].x, poly.pts[i].y)
                            close()
                        }
                        drawPath(path, poly.fill)
                        drawPath(path, poly.stroke, style = Stroke(1f))
                    }

                    // Shadow under player
                    cam.project(Vec3(playerX, maxOf(playerY - 1f, 0f), playerZ))?.let { sp ->
                        val sr = (26f * (950f / sp.z)).coerceIn(8f, 36f)
                        drawOval(Color.Black.copy(alpha = 0.35f), Offset(sp.x - sr, sp.y - sr * 0.45f), androidx.compose.ui.geometry.Size(sr * 2f, sr * 0.9f))
                    }

                    // Draw collectible objects
                    level.objects.forEach { obj ->
                        if (obj.id !in collectedIds) {
                            val hover = sin(worldTick * 3.5f + obj.x * 0.01f) * 14f
                            val p = cam.project(Vec3(obj.x, obj.y + hover, obj.z)) ?: return@forEach
                            val rad = (26f * (1000f / p.z)).coerceIn(6f, 24f)
                            val col = when {
                                obj.modelId.contains("STAR", true) -> StudioAmber
                                obj.modelId.contains("RED", true) -> StudioRuby
                                obj.modelId.contains("BLUE", true) -> StudioCyan
                                else -> Color(0xFFFACC15)
                            }
                            drawCircle(col, rad, Offset(p.x, p.y))
                            drawCircle(Color.White.copy(alpha = 0.7f), rad * 0.35f, Offset(p.x - rad * 0.25f, p.y - rad * 0.25f))
                        }
                    }
                }

                // Top floating HUD bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = StudioSlate.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 10.dp)) {
                                IconButton(onClick = onExit, modifier = Modifier.testTag("preview_exit_button")) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit Preview", tint = StudioTextPrimary)
                                }
                                Column {
                                    Text(project.name, style = MaterialTheme.typography.labelLarge, color = StudioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(actionLabel, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = StudioEmerald)
                                }
                            }
                        }
                        HudCounterChip(label = "COINS", value = "$coinCount", accent = Color(0xFFFACC15))
                        HudCounterChip(label = "STARS", value = "$starCount", accent = StudioAmber)
                        if (gamepadState.isConnected) {
                            Surface(color = StudioEmerald.copy(alpha = 0.18f), shape = RoundedCornerShape(8.dp)) {
                                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Gamepad, contentDescription = "Gamepad active", tint = StudioEmerald, modifier = Modifier.size(14.dp))
                                    Text("GP", style = MaterialTheme.typography.labelSmall, color = StudioEmerald)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = StudioSlate.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                        ) {
                            IconButton(onClick = { resetSandbox() }, modifier = Modifier.testTag("preview_reset_button")) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset player", tint = StudioCyan)
                            }
                        }
                        Surface(
                            color = if (showLog) StudioCyan.copy(alpha = 0.25f) else StudioSlate.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.border(1.dp, if (showLog) StudioCyan else StudioBorder, RoundedCornerShape(10.dp))
                        ) {
                            IconButton(onClick = { showLog = !showLog }, modifier = Modifier.testTag("preview_toggle_log_button")) {
                                Icon(Icons.Rounded.Terminal, contentDescription = "Toggle script log", tint = if (showLog) StudioCyan else StudioTextSecondary)
                            }
                        }
                    }
                }

                // On-screen configurable CoopDX N64 Touch Pad
                if (controls.touchPadEnabled) {
                    val padScale = controls.touchPadScale
                    val padAlpha = controls.touchPadOpacity
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .alpha(padAlpha),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // Left Virtual Analog Stick
                        VirtualStick(
                            diameterDp = (98f * padScale),
                            onMove = { x, y -> touchStickX = x; touchStickY = y }
                        )

                        // Right CoopDX Buttons (C-L/R, A, B, Z, X)
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PadHoldButton("C◀", StudioAmber, 48f * padScale, onPressChange = { touchCamLeft = it })
                                PadHoldButton("C▶", StudioAmber, 48f * padScale, onPressChange = { touchCamRight = it })
                                PadTapButton("X", StudioVioletColor, 48f * padScale, onTap = { touchCustomReq = true })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PadHoldButton("Z", StudioBorder, 50f * padScale, onPressChange = { touchCrouchHeld = it })
                                PadTapButton("B", StudioEmerald, 54f * padScale, onTap = { touchAttackReq = true })
                                PadTapButton("A", StudioCyan, 60f * padScale, onTap = { touchJumpReq = true })
                            }
                        }
                    }
                }
            }

            // Collapsible Right Script & Hook Log
            AnimatedVisibility(visible = showLog) {
                Column(
                    modifier = Modifier
                        .width(if (isHorizontal) 256.dp else 210.dp)
                        .fillMaxHeight()
                        .background(StudioSlate)
                        .border(1.dp, StudioBorder)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(16.dp))
                            Text("Script & Hook Log", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                        }
                        IconButton(onClick = { showLog = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close log", tint = StudioTextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        color = StudioObsidian,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                    ) {
                        Text(
                            "POS (${playerX.toInt()}, ${playerY.toInt()}, ${playerZ.toInt()}) · ${if (isGrounded) "GND" else "AIR"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = StudioCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                    LazyColumn(
                        state = logListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(StudioObsidian, RoundedCornerShape(10.dp))
                            .border(1.dp, StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(logs, key = { it.id }) { entry ->
                            Text(
                                text = "[${entry.tag}] ${entry.message}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = entry.color
                            )
                        }
                    }
                    Text(
                        "Controls follow Settings → CoopDX Preview Controls",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextSecondary
                    )
                }
            }
        }
    }
}

private val StudioVioletColor = Color(0xFFA78BFA)

@Composable
private fun HudCounterChip(label: String, value: String, accent: Color) {
    Surface(
        color = StudioSlate.copy(alpha = 0.9f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
    ) {
        Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
            Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = accent)
        }
    }
}

@Composable
private fun VirtualStick(diameterDp: Float, onMove: (Float, Float) -> Unit) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val sizeDp = diameterDp.coerceAtLeast(88f).dp
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(StudioSlate.copy(alpha = 0.75f))
            .border(1.5.dp, StudioCyan.copy(alpha = 0.6f), CircleShape)
            .pointerInput(Unit) {
                val maxR = size.width * 0.34f
                detectDragGestures(
                    onDragEnd = { knob = Offset.Zero; onMove(0f, 0f) },
                    onDragCancel = { knob = Offset.Zero; onMove(0f, 0f) },
                    onDrag = { change, drag ->
                        change.consume()
                        val next = knob + drag
                        val dist = sqrt(next.x * next.x + next.y * next.y)
                        val clamped = if (dist > maxR) Offset(next.x / dist * maxR, next.y / dist * maxR) else next
                        knob = clamped
                        onMove((clamped.x / maxR).coerceIn(-1f, 1f), (clamped.y / maxR).coerceIn(-1f, 1f))
                    }
                )
            }
            .testTag("preview_virtual_stick"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            drawCircle(StudioBorder.copy(alpha = 0.5f), size.minDimension * 0.32f, c, style = Stroke(2f))
            drawCircle(StudioCyan, size.minDimension * 0.21f, c + knob)
            drawCircle(Color.White.copy(alpha = 0.25f), size.minDimension * 0.1f, c + knob)
        }
    }
}

@Composable
private fun PadTapButton(label: String, accent: Color, sizeVal: Float, onTap: () -> Unit) {
    val d = sizeVal.coerceAtLeast(48f).dp
    Box(
        modifier = Modifier
            .size(d)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.28f))
            .border(1.5.dp, accent, CircleShape)
            .pointerInput(onTap) {
                detectTapGestures(onPress = { onTap() })
            }
            .testTag("preview_btn_${label.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = StudioTextPrimary)
    }
}

@Composable
private fun PadHoldButton(label: String, accent: Color, sizeVal: Float, onPressChange: (Boolean) -> Unit) {
    val d = sizeVal.coerceAtLeast(48f).dp
    Box(
        modifier = Modifier
            .size(d)
            .clip(CircleShape)
            .background(StudioSlate.copy(alpha = 0.85f))
            .border(1.5.dp, accent, CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPressChange(true)
                        try {
                            awaitRelease()
                        } finally {
                            onPressChange(false)
                        }
                    }
                )
            }
            .testTag("preview_btn_${label.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = StudioTextPrimary)
    }
}

private fun samplePlatformTopY(p: TerrainPlatform, px: Float, pz: Float): Float {
    val base = p.y + p.height * 0.5f
    val bottom = p.y - p.height * 0.5f
    return when (p.shape) {
        PlatformShape.RAMP_N -> {
            val t = ((p.z + p.depth * 0.5f) - pz) / p.depth.coerceAtLeast(1f)
            bottom + p.height * t.coerceIn(0f, 1f)
        }
        PlatformShape.RAMP_S -> {
            val t = (pz - (p.z - p.depth * 0.5f)) / p.depth.coerceAtLeast(1f)
            bottom + p.height * t.coerceIn(0f, 1f)
        }
        PlatformShape.RAMP_E -> {
            val t = (px - (p.x - p.width * 0.5f)) / p.width.coerceAtLeast(1f)
            bottom + p.height * t.coerceIn(0f, 1f)
        }
        PlatformShape.RAMP_W -> {
            val t = ((p.x + p.width * 0.5f) - px) / p.width.coerceAtLeast(1f)
            bottom + p.height * t.coerceIn(0f, 1f)
        }
        else -> base
    }
}

private fun makeBoxFaces(c: Vec3, sx: Float, sy: Float, sz: Float): List<List<Vec3>> {
    val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
    val v = arrayOf(
        Vec3(c.x - hx, c.y - hy, c.z - hz),
        Vec3(c.x + hx, c.y - hy, c.z - hz),
        Vec3(c.x + hx, c.y + hy, c.z - hz),
        Vec3(c.x - hx, c.y + hy, c.z - hz),
        Vec3(c.x - hx, c.y - hy, c.z + hz),
        Vec3(c.x + hx, c.y - hy, c.z + hz),
        Vec3(c.x + hx, c.y + hy, c.z + hz),
        Vec3(c.x - hx, c.y + hy, c.z + hz)
    )
    return listOf(
        listOf(v[4], v[5], v[6], v[7]),
        listOf(v[1], v[0], v[3], v[2]),
        listOf(v[0], v[4], v[7], v[3]),
        listOf(v[5], v[1], v[2], v[6]),
        listOf(v[3], v[7], v[6], v[2]),
        listOf(v[0], v[1], v[5], v[4])
    )
}

private fun buildPlatformFaces(p: TerrainPlatform): List<List<Vec3>> {
    val hx = p.width * 0.5f; val hy = p.height * 0.5f; val hz = p.depth * 0.5f
    val cx = p.x; val cy = p.y; val cz = p.z
    return when (p.shape) {
        PlatformShape.PYRAMID -> {
            val apex = Vec3(cx, cy + hy, cz)
            val b0 = Vec3(cx - hx, cy - hy, cz - hz)
            val b1 = Vec3(cx + hx, cy - hy, cz - hz)
            val b2 = Vec3(cx + hx, cy - hy, cz + hz)
            val b3 = Vec3(cx - hx, cy - hy, cz + hz)
            listOf(listOf(b0, b1, apex), listOf(b1, b2, apex), listOf(b2, b3, apex), listOf(b3, b0, apex))
        }
        PlatformShape.RAMP_N -> {
            val fl = Vec3(cx - hx, cy - hy, cz + hz); val fr = Vec3(cx + hx, cy - hy, cz + hz)
            val bl = Vec3(cx - hx, cy - hy, cz - hz); val br = Vec3(cx + hx, cy - hy, cz - hz)
            val tl = Vec3(cx - hx, cy + hy, cz - hz); val tr = Vec3(cx + hx, cy + hy, cz - hz)
            listOf(listOf(fl, fr, tr, tl), listOf(bl, br, tr, tl), listOf(fl, bl, tl), listOf(fr, br, tr))
        }
        PlatformShape.RAMP_S -> {
            val fl = Vec3(cx - hx, cy - hy, cz - hz); val fr = Vec3(cx + hx, cy - hy, cz - hz)
            val bl = Vec3(cx - hx, cy - hy, cz + hz); val br = Vec3(cx + hx, cy - hy, cz + hz)
            val tl = Vec3(cx - hx, cy + hy, cz + hz); val tr = Vec3(cx + hx, cy + hy, cz + hz)
            listOf(listOf(fl, fr, tr, tl), listOf(bl, br, tr, tl), listOf(fl, bl, tl), listOf(fr, br, tr))
        }
        else -> makeBoxFaces(Vec3(cx, cy, cz), p.width, p.height, p.depth)
    }
}
