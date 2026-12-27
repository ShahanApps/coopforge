package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.codec.Sm64Codecs
import com.example.data.BaseCharType
import com.example.data.CharPalette
import com.example.data.CharSelectConfig
import com.example.data.StudioProject
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

private val PALETTE_SWATCHES = listOf(
    "EF4444", "F97316", "FACC15", "22C55E",
    "0EA5E9", "38BDF8", "1D4ED8", "8B5CF6",
    "EC4899", "F8FAFC", "94A3B8", "78350F",
    "451A03", "FDBA74", "0F172A"
)

@Composable
fun CharSelectPanel(
    project: StudioProject,
    onUpdateConfig: (CharSelectConfig) -> Unit,
    onExportCsMod: () -> Unit
) {
    val cs = project.actor?.charSelect ?: CharSelectConfig()
    val luaPreview = remember(project) { Sm64Codecs.generateCharSelectMainLua(project) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            StudioCardPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("[CS] Character Select Mod", style = MaterialTheme.typography.titleMedium, color = StudioRuby)
                        Text("Outputs main.lua + actors/ + sound/*.wav", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                    }
                }
                Button(
                    onClick = onExportCsMod,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioRuby, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().testTag("cs_export_mod_zip_button")
                ) {
                    Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export Runnable [CS] Mod (.zip)")
                }
            }
        }

        item {
            StudioCardPanel {
                Text("Mod Metadata", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                OutlinedTextField(
                    value = cs.modDisplayName,
                    onValueChange = { onUpdateConfig(cs.copy(modDisplayName = it)) },
                    label = { Text("Character Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cs.author,
                    onValueChange = { onUpdateConfig(cs.copy(author = it)) },
                    label = { Text("Credits / Author") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cs.descriptionLine1,
                    onValueChange = { onUpdateConfig(cs.copy(descriptionLine1 = it)) },
                    label = { Text("Description Line 1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cs.modelGeoSymbol,
                    onValueChange = { onUpdateConfig(cs.copy(modelGeoSymbol = it)) },
                    label = { Text("Geo Model ID Symbol") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Base Character", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BaseCharType.entries) { base ->
                        FilterChip(
                            selected = cs.baseChar == base,
                            onClick = { onUpdateConfig(cs.copy(baseChar = base)) },
                            label = { Text(base.label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Include Cap Table (CAPTABLE_*)", style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
                    Switch(checked = cs.includeCaps, onCheckedChange = { onUpdateConfig(cs.copy(includeCaps = it)) })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Include Palette Preset", style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
                    Switch(checked = cs.includePalette, onCheckedChange = { onUpdateConfig(cs.copy(includePalette = it)) })
                }
            }
        }

        if (cs.includePalette) {
            item {
                val p = cs.palette
                StudioCardPanel {
                    Text("Palette Preset (PALETTE_*)", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                    PaletteRow("CAP", p.cap) { onUpdateConfig(cs.copy(palette = p.copy(cap = it))) }
                    PaletteRow("SHIRT", p.shirt) { onUpdateConfig(cs.copy(palette = p.copy(shirt = it))) }
                    PaletteRow("PANTS", p.pants) { onUpdateConfig(cs.copy(palette = p.copy(pants = it))) }
                    PaletteRow("GLOVES", p.gloves) { onUpdateConfig(cs.copy(palette = p.copy(gloves = it))) }
                    PaletteRow("SHOES", p.shoes) { onUpdateConfig(cs.copy(palette = p.copy(shoes = it))) }
                    PaletteRow("HAIR", p.hair) { onUpdateConfig(cs.copy(palette = p.copy(hair = it))) }
                    PaletteRow("SKIN", p.skin) { onUpdateConfig(cs.copy(palette = p.copy(skin = it))) }
                }
            }
        }

        item {
            StudioCardPanel {
                Text("Generated main.lua Preview", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                Text(luaPreview, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
            }
        }
    }
}

@Composable
private fun PaletteRow(
    slotName: String,
    currentHex: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(slotName, style = MaterialTheme.typography.labelMedium, color = StudioTextPrimary)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(parseHexColor(currentHex))
                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                )
                Text("#$currentHex", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(PALETTE_SWATCHES) { hex ->
                val isSel = hex.equals(currentHex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(hex) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex))
                            .border(if (isSel) 2.5.dp else 1.dp, if (isSel) StudioCyan else StudioBorder, CircleShape)
                    )
                }
            }
        }
    }
}
