package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.codec.AssetUpscaler
import com.example.codec.TextureScriptEngine
import com.example.data.ActorDocument
import com.example.data.DEFAULT_TEXTURE_SCRIPT
import com.example.data.StudioProject
import com.example.data.TextureAsset
import com.example.data.TextureNoSmoothRect
import com.example.data.defaultEmblemPixels
import com.example.data.sanitizeSymbolName
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

private val TEX_SWATCHES = listOf(
    "EF4444", "F97316", "FACC15", "22C55E",
    "0EA5E9", "38BDF8", "1D4ED8", "8B5CF6",
    "EC4899", "F8FAFC", "94A3B8", "0F172A",
    "78350F", "FDBA74", "00000000"
)

@Composable
fun TextureMakerPanel(
    project: StudioProject,
    geminiEnabled: Boolean,
    onAddTexture: (TextureAsset) -> Unit,
    onUpdateTexture: (TextureAsset) -> Unit,
    onDeleteTexture: (String) -> Unit,
    onRunScript: (String, String) -> Unit,
    onAskGeminiTexture: () -> Unit
) {
    val actor = project.actor ?: ActorDocument()
    var selectedTexId by remember(project.id, actor.textures.size) {
        mutableStateOf(actor.textures.firstOrNull()?.id)
    }
    val active = actor.textures.firstOrNull { it.id == selectedTexId } ?: actor.textures.firstOrNull()
    var mode by remember { mutableIntStateOf(0) } // 0 = Paint, 1 = Code DSL, 2 = C RGBA16
    var brushColor by remember { mutableStateOf("38BDF8") }
    var mirrorX by remember { mutableStateOf(true) }
    var scriptDraft by remember(active?.id) { mutableStateOf(active?.scriptCode ?: DEFAULT_TEXTURE_SCRIPT) }
    var statusMsg by remember(active?.id) { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Textures (${actor.textures.size})", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (geminiEnabled) {
                        OutlinedButton(
                            onClick = onAskGeminiTexture,
                            modifier = Modifier.testTag("texture_ask_gemini_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Gemini", color = StudioAmber)
                        }
                    }
                    Button(
                        onClick = {
                            val tex = TextureAsset(
                                name = "tex_${actor.textures.size + 1}",
                                width = 16,
                                height = 16,
                                pixelsHex = defaultEmblemPixels(),
                                scriptCode = DEFAULT_TEXTURE_SCRIPT
                            )
                            onAddTexture(tex)
                            selectedTexId = tex.id
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                        modifier = Modifier.testTag("add_texture_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }
        }

        if (actor.textures.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(actor.textures, key = { it.id }) { tex ->
                        FilterChip(
                            selected = tex.id == active?.id,
                            onClick = {
                                selectedTexId = tex.id
                                scriptDraft = tex.scriptCode
                            },
                            label = { Text("${tex.name} (${tex.width}×${tex.height})") }
                        )
                    }
                }
            }
        }

        if (active == null) {
            item {
                StudioCardPanel {
                    Text("No textures yet", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                    Text(
                        "Create a 16×16 emblem or cap texture by painting pixels directly, coding with the Texture DSL, or asking Gemini to generate one. Exported as real PNG + RGBA16 C arrays.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        leadingIcon = { Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Paint") },
                        modifier = Modifier.testTag("texture_mode_paint")
                    )
                    FilterChip(
                        selected = mode == 1,
                        onClick = { mode = 1; scriptDraft = active.scriptCode },
                        leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Code DSL") },
                        modifier = Modifier.testTag("texture_mode_code")
                    )
                    FilterChip(
                        selected = mode == 2,
                        onClick = { mode = 2 },
                        label = { Text("C RGBA16") },
                        modifier = Modifier.testTag("texture_mode_c")
                    )
                }
            }

            item {
                StudioCardPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = active.name,
                            onValueChange = { onUpdateTexture(active.copy(name = sanitizeSymbolName(it, "tex"))) },
                            label = { Text("Texture Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = { onDeleteTexture(active.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete texture", tint = StudioRuby)
                        }
                    }

                    when (mode) {
                        0 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                // Interactive Pixel Grid
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(StudioObsidian)
                                        .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                                        .pointerInput(active.id, active.pixelsHex, brushColor, mirrorX) {
                                            detectTapGestures { offset ->
                                                val cellW = size.width.toFloat() / active.width
                                                val cellH = size.height.toFloat() / active.height
                                                val gx = (offset.x / cellW).toInt().coerceIn(0, active.width - 1)
                                                val gy = (offset.y / cellH).toInt().coerceIn(0, active.height - 1)
                                                val mutable = active.pixelsHex.toMutableList()
                                                while (mutable.size < active.width * active.height) mutable.add("0F172A")
                                                mutable[gy * active.width + gx] = brushColor
                                                if (mirrorX) {
                                                    val mx = (active.width - 1) - gx
                                                    mutable[gy * active.width + mx] = brushColor
                                                }
                                                onUpdateTexture(active.copy(pixelsHex = mutable))
                                            }
                                        }
                                        .testTag("texture_pixel_canvas")
                                ) {
                                    TexturePixelCanvas(texture = active, showGrid = true, modifier = Modifier.fillMaxSize())
                                }
                                // Live mini preview + tools
                                Column(
                                    modifier = Modifier.width(104.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("Preview", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.dp, StudioCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    ) {
                                        TexturePixelCanvas(texture = active, showGrid = false, modifier = Modifier.fillMaxSize())
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Mirror", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                                        Switch(checked = mirrorX, onCheckedChange = { mirrorX = it })
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val filled = List(active.width * active.height) { brushColor }
                                            onUpdateTexture(active.copy(pixelsHex = filled))
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.FormatColorFill, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Fill")
                                    }
                                    val hasSharp = active.noSmoothRects.any { it.enabled }
                                    OutlinedButton(
                                        onClick = {
                                            val nextRects = if (hasSharp) {
                                                emptyList()
                                            } else {
                                                val margin = (active.width / 4).coerceAtLeast(1)
                                                listOf(
                                                    TextureNoSmoothRect(
                                                        x = margin,
                                                        y = margin,
                                                        width = (active.width - margin * 2).coerceAtLeast(2),
                                                        height = (active.height - margin * 2).coerceAtLeast(2),
                                                        label = "Center Emblem",
                                                        enabled = true
                                                    )
                                                )
                                            }
                                            onUpdateTexture(active.copy(noSmoothRects = nextRects))
                                            statusMsg = if (nextRects.isEmpty()) "Cleared Keep-Sharp zone" else "Center Keep-Sharp zone ON"
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("texture_keep_sharp_button")
                                    ) {
                                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text(if (hasSharp) "Sharp ON" else "Sharp", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Button(
                                        onClick = {
                                            val res = AssetUpscaler.upscaleTexture(active, scaleFactor = 2, enhanceStrength = 0.7f, smoothStrength = 0.6f)
                                            onUpdateTexture(res.texture)
                                            statusMsg = "Upscaled ${res.texture.width}×${res.texture.height} (${res.format}) · ${res.smoothedPixels} smoothed · ${res.protectedPixels} kept sharp"
                                        },
                                        enabled = active.width < 64 && active.height < 64,
                                        colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = Color(0xFF281400)),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("texture_upscale_button")
                                    ) {
                                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("Upscale", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            statusMsg?.let {
                                Text(it, style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                            }
                            Text("Tap a swatch (last = transparent)", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(TEX_SWATCHES) { hex ->
                                    val isSel = hex.equals(brushColor, ignoreCase = true)
                                    val isClear = TextureScriptEngine.isTransparent(hex)
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { brushColor = hex },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (isClear) Color.Transparent else parseHexColor(hex))
                                                .border(
                                                    width = if (isSel) 2.5.dp else 1.dp,
                                                    color = if (isSel) StudioCyan else StudioBorder,
                                                    shape = CircleShape
                                                )
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "Commands: fill #HEX · rect x y w h #HEX · circle cx cy r #HEX · line x0 y0 x1 y1 #HEX · pixel x y #HEX · checker s #C1 #C2 · vgrad #T #B",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioTextSecondary
                                    )
                                    OutlinedTextField(
                                        value = scriptDraft,
                                        onValueChange = { scriptDraft = it },
                                        label = { Text("Texture DSL Script") },
                                        textStyle = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                        minLines = 5,
                                        maxLines = 9,
                                        modifier = Modifier.fillMaxWidth().testTag("texture_dsl_input")
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                val res = TextureScriptEngine.evaluateScript(scriptDraft, active.width, active.height, active.pixelsHex)
                                                onRunScript(active.id, scriptDraft)
                                                statusMsg = if (res.warnings.isEmpty()) {
                                                    "Ran ${res.commandsRun} command(s)"
                                                } else {
                                                    res.warnings.first()
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = Color(0xFF022419)),
                                            modifier = Modifier.testTag("texture_run_script_button")
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Run Code")
                                        }
                                        if (geminiEnabled) {
                                            OutlinedButton(onClick = onAskGeminiTexture) {
                                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Ask Gemini", color = StudioAmber)
                                            }
                                        }
                                    }
                                    statusMsg?.let {
                                        Text(it, style = MaterialTheme.typography.labelSmall, color = StudioEmerald)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, StudioCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                ) {
                                    TexturePixelCanvas(texture = active, showGrid = false, modifier = Modifier.fillMaxSize())
                                }
                            }
                        }

                        else -> {
                            val optFormat = remember(active) { TextureScriptEngine.selectOptimalN64Format(active) }
                            val rawBytes = active.width * active.height * 2
                            val compactBytes = remember(active) { TextureScriptEngine.estimateTextureCBytes(active, compactMode = true) }
                            val savedPct = if (rawBytes > 0) (((rawBytes - compactBytes) * 100f) / rawBytes).toInt().coerceAtLeast(0) else 0
                            val cCode = remember(project.symbolName, active) {
                                TextureScriptEngine.generateOptimizedTextureC(project.symbolName, active, compactMode = true)
                            }
                            Text(
                                text = "Compact HD ($optFormat): ${compactBytes} B vs ${rawBytes} B RGBA16 ($savedPct% smaller)",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioAmber
                            )
                            Text(
                                text = cCode,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = StudioEmerald,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(StudioObsidian, RoundedCornerShape(10.dp))
                                    .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TexturePixelCanvas(
    texture: TextureAsset,
    showGrid: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cellW = size.width / texture.width.coerceAtLeast(1)
        val cellH = size.height / texture.height.coerceAtLeast(1)
        for (y in 0 until texture.height) {
            for (x in 0 until texture.width) {
                val hex = texture.pixelsHex.getOrNull(y * texture.width + x) ?: "0F172A"
                val isClear = TextureScriptEngine.isTransparent(hex)
                val bgColor = if (isClear) {
                    if ((x + y) % 2 == 0) Color(0xFF1E293B) else Color(0xFF0F172A)
                } else {
                    Color(TextureScriptEngine.hexToArgb(hex))
                }
                drawRect(
                    color = bgColor,
                    topLeft = Offset(x * cellW, y * cellH),
                    size = Size(cellW + 0.5f, cellH + 0.5f)
                )
                if (showGrid) {
                    drawRect(
                        color = Color.White.copy(alpha = 0.08f),
                        topLeft = Offset(x * cellW, y * cellH),
                        size = Size(cellW, cellH),
                        style = Stroke(width = 0.8f)
                    )
                }
            }
        }
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
        texture.noSmoothRects.filter { it.enabled }.forEach { r ->
            drawRect(
                color = StudioAmber,
                topLeft = Offset(r.x * cellW, r.y * cellH),
                size = Size(r.width * cellW, r.height * cellH),
                style = Stroke(width = 2.2f, pathEffect = dash)
            )
        }
    }
}
