package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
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

private data class GuideStep(
    val number: Int,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val body: String,
    val tips: List<String>,
    val snippet: String? = null,
    val ctaLabel: String? = null
)

private val GUIDE_STEPS = listOf(
    GuideStep(
        number = 1,
        title = "Create or Import a Project",
        subtitle = "Levels, Actors, Voices & [CS] Mods",
        icon = Icons.Rounded.Add,
        accent = StudioCyan,
        body = "Start from the Projects hub. Pick a blueprint (Floating Arena, Custom Character Rig, Voice Pack, or [CS] Character Select Mod) or import an existing .lvl, .bin, .c, .lua, .json, or .zip archive.",
        tips = listOf(
            "Projects autosave locally on-device with Undo/Redo support.",
            "C symbol names are sanitized automatically for sm64coopdx.",
            "Use the filter chips to jump between Levels, Actors, and Mods."
        ),
        ctaLabel = "Create First Project"
    ),
    GuideStep(
        number = 2,
        title = "Shape Levels & 3D Bones",
        subtitle = "Interactive orbit 3D studio",
        icon = Icons.Rounded.Animation,
        accent = StudioEmerald,
        body = "Drag inside the 3D viewport to orbit around your stage or character skeleton. Tap objects or bones to edit transforms, surface types, draw layers, and N64 mesh shapes side-by-side.",
        tips = listOf(
            "Level mode exports .lvl binaries with collision triangles and warps.",
            "Actor mode builds hierarchical GEO_ANIMATED_PART skeletons.",
            "Toggle Ground Grid and XYZ axes anytime in Settings."
        ),
        ctaLabel = "Open Studio Editor"
    ),
    GuideStep(
        number = 3,
        title = "Animate Models & Add Voices",
        subtitle = "Model bone keyframes + CHAR_SOUND_*",
        icon = Icons.Rounded.PlayCircle,
        accent = StudioAmber,
        body = "Open the Animate tab inside any Model/Actor project to scrub keyframes on its bones, toggle onion skinning, copy/mirror poses, and preview looping motions. Then head to Voices to sculpt retro synth SFX or import .wav/.ogg clips.",
        tips = listOf(
            "Built-in presets let you draft Idle, Run, Jump, or Victory model clips fast.",
            "Voice clips export directly into sound/*.wav with VOICETABLE Lua."
        )
    ),
    GuideStep(
        number = 4,
        title = "Textures & Custom Movesets",
        subtitle = "Paint, code Lua/DSL, or ask Gemini",
        icon = Icons.Rounded.Brush,
        accent = StudioCyan,
        body = "Use Textures to paint 16x16 emblems visually OR script them with the Texture DSL (exported as compact PNG + indexed CI4/CI8 C arrays). Use Moveset to configure triggers, velocity, and edit sm64coopdx Lua actions directly.",
        tips = listOf(
            "Enable optional Gemini in Settings to generate Texture DSL, Moveset Lua, Levels, and Animations.",
            "Every move links cleanly to your animations and voice SFX."
        ),
        snippet = "fill #EF4444\ncircle 8 8 6 #F8FAFC\nrect 6 5 1 6 #0F172A\nrect 9 5 1 6 #0F172A",
        ctaLabel = "Open Settings (Gemini)"
    ),
    GuideStep(
        number = 5,
        title = "Test in Mod Preview",
        subtitle = "Sandbox physics, [CS] card & logs",
        icon = Icons.Rounded.Code,
        accent = StudioRuby,
        body = "Switch to the Preview tab inside any character/mod project to test Jump and every custom Moveset button live. Inspect your simulated [CS] Character Select card, Lua syntax checks, and generated hook logs before exporting.",
        tips = listOf(
            "Mod Diagnostics checks bones, animations, voices, textures, hex colors, and balanced Lua 'end' blocks.",
            "Package list shows the exact files inside your exported .zip."
        )
    ),
    GuideStep(
        number = 6,
        title = "Export & Play in sm64coopdx",
        subtitle = "Drop-in mod folder structure",
        icon = Icons.Rounded.Archive,
        accent = StudioEmerald,
        body = "Export a runnable [CS] Mod (.zip), raw .lvl/.bin binary, or DynOS pack. Unzip into your sm64coopdx mods folder, enable Character Select + your mod in-game, and enjoy!",
        tips = listOf(
            "Big-Endian is recommended for N64 binary formats.",
            "Use the included GitHub Actions YAML anytime to rebuild this APK."
        ),
        snippet = "sm64coopdx/mods/cs_your_char/\n├── main.lua\n├── moveset.lua\n├── actors/your_char/{geo,model,textures}.inc.c\n├── textures/*.png\n└── sound/*.wav",
        ctaLabel = "View APK Build Guide"
    )
)

@Composable
fun StarterGuideScreen(
    geminiEnabled: Boolean,
    hasActiveProject: Boolean,
    isHorizontal: Boolean = true,
    onCreateProject: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenApkGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember { mutableIntStateOf(0) }
    val step = GUIDE_STEPS[selectedIdx]

    val handleCta: () -> Unit = {
        when (selectedIdx) {
            0 -> onCreateProject()
            1 -> onOpenEditor()
            3 -> onOpenSettings()
            5 -> onOpenApkGuide()
            else -> if (hasActiveProject) onOpenEditor() else onCreateProject()
        }
    }

    val chapterList: @Composable (Modifier) -> Unit = { m ->
        Column(
            modifier = m.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Starter Guide", style = MaterialTheme.typography.headlineSmall, color = StudioTextPrimary)
            Text("6 quick steps to ship a full sm64coopdx mod.", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
            Spacer(Modifier.height(2.dp))
            GUIDE_STEPS.forEachIndexed { idx, s ->
                val isSel = idx == selectedIdx
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSel) StudioCard else StudioSlate)
                        .border(1.5.dp, if (isSel) s.accent else StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .clickable { selectedIdx = idx }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("guide_step_${s.number}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(s.icon, contentDescription = null, tint = s.accent, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${s.number}. ${s.title}", style = MaterialTheme.typography.titleSmall, color = if (isSel) StudioTextPrimary else StudioTextSecondary, maxLines = 1)
                        Text(s.subtitle, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary, maxLines = 1)
                    }
                    if (isSel) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = s.accent, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    val detailPane: @Composable (Modifier) -> Unit = { m ->
        Column(
            modifier = m
                .clip(RoundedCornerShape(18.dp))
                .background(StudioSlate)
                .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(step.icon, contentDescription = null, tint = step.accent, modifier = Modifier.size(28.dp))
                Column {
                    Text("STEP ${step.number} OF ${GUIDE_STEPS.size}", style = MaterialTheme.typography.labelSmall, color = step.accent)
                    Text(step.title, style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary)
                }
            }
            Text(step.body, style = MaterialTheme.typography.bodyMedium, color = StudioTextPrimary)
            StudioCardPanel {
                Text("Key Tips", style = MaterialTheme.typography.titleSmall, color = step.accent)
                step.tips.forEach { tip ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(15.dp).padding(top = 2.dp))
                        Text(tip, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                    }
                }
            }
            step.snippet?.let { code ->
                Text(
                    code,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = StudioEmerald,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioObsidian, RoundedCornerShape(12.dp))
                        .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                )
            }
            if (selectedIdx == 3) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioAmber.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                    Text(
                        if (geminiEnabled) "Gemini Assistant is ON — ready for Texture DSL & Moveset Lua!" else "Gemini Assistant is OFF — toggle it on in Settings anytime.",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioAmber
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selectedIdx > 0) {
                    OutlinedButton(onClick = { selectedIdx-- }) { Text("Prev") }
                }
                if (step.ctaLabel != null) {
                    Button(
                        onClick = handleCta,
                        colors = ButtonDefaults.buttonColors(containerColor = step.accent, contentColor = Color(0xFF031A29)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("guide_cta_button")
                    ) {
                        Icon(
                            if (selectedIdx == 5) Icons.Rounded.RocketLaunch else step.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(step.ctaLabel, maxLines = 1)
                    }
                }
                if (selectedIdx < GUIDE_STEPS.lastIndex) {
                    Button(
                        onClick = { selectedIdx++ },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Next") }
                }
            }
        }
    }

    if (isHorizontal) {
        Row(
            modifier = modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            chapterList(Modifier.weight(0.42f).fillMaxHeight())
            detailPane(Modifier.weight(0.58f).fillMaxHeight())
        }
    } else {
        Column(
            modifier = modifier.fillMaxSize().padding(14.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            detailPane(Modifier.fillMaxWidth())
            chapterList(Modifier.fillMaxWidth())
        }
    }
}
