package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ProjectType
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAmberContainer
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioEmeraldContainer
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioRubyContainer
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVioletContainer

fun ProjectType.accentColor(): Color = when (this) {
    ProjectType.LEVEL -> StudioEmerald
    ProjectType.ACTOR -> StudioCyan
    ProjectType.ANIMATION -> StudioAmber
    ProjectType.VOICE_PACK -> StudioViolet
    ProjectType.CHAR_SELECT -> StudioRuby
    ProjectType.MOD_PACK -> StudioCyan
    ProjectType.ROM_PORT -> StudioAmber
}

fun ProjectType.containerColor(): Color = when (this) {
    ProjectType.LEVEL -> StudioEmeraldContainer
    ProjectType.ACTOR -> StudioCyanContainer
    ProjectType.ANIMATION -> StudioAmberContainer
    ProjectType.VOICE_PACK -> StudioVioletContainer
    ProjectType.CHAR_SELECT -> StudioRubyContainer
    ProjectType.MOD_PACK -> StudioCyanContainer
    ProjectType.ROM_PORT -> StudioAmberContainer
}

@Composable
fun TypeBadge(type: ProjectType, modifier: Modifier = Modifier) {
    Surface(
        color = type.containerColor(),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier.border(1.dp, type.accentColor().copy(alpha = 0.45f), RoundedCornerShape(6.dp))
    ) {
        Text(
            text = type.badgeShort,
            style = MaterialTheme.typography.labelMedium,
            color = type.accentColor(),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun StudioCardPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioCard, RoundedCornerShape(14.dp))
            .border(1.dp, StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        content()
    }
}

@Composable
fun PrecisionSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    readout: String,
    accent: Color = StudioCyan,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
            Text(readout, style = MaterialTheme.typography.labelMedium, color = accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = StudioBorder
            )
        )
    }
}

fun parseHexColor(hex: String, fallback: Color = StudioCyan): Color {
    val clean = hex.trim().removePrefix("#")
    val parsed = clean.toLongOrNull(16) ?: return fallback
    return when (clean.length) {
        6 -> Color((0xFF000000L or parsed))
        8 -> Color(parsed)
        else -> fallback
    }
}

fun formatRelativeTime(timestamp: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestamp) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        else -> "${diffSec / 86400L}d ago"
    }
}
