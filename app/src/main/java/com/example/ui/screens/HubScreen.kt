package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ProjectType
import com.example.data.StudioProject
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRuby
import com.example.ui.theme.StudioSlate
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun HubScreen(
    projects: List<StudioProject>,
    activeFilter: ProjectType?,
    geminiEnabled: Boolean,
    isHorizontal: Boolean = true,
    onFilterChange: (ProjectType?) -> Unit,
    onNewProject: () -> Unit,
    onImportFile: () -> Unit,
    onPasteCSource: () -> Unit,
    onImportLevelFolder: () -> Unit,
    onExportProject: (StudioProject) -> Unit,
    onOpenProject: (StudioProject) -> Unit,
    onDuplicateProject: (StudioProject) -> Unit,
    onDeleteProject: (StudioProject) -> Unit,
    onOpenApkGuide: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGemini: () -> Unit,
    onOpenModMaker: () -> Unit = {},
    onOpenScriptGenerator: () -> Unit = {},
    onOpenRomPorter: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val filtered = remember(projects, activeFilter) {
        if (activeFilter == null) projects else projects.filter { it.type == activeFilter }
    }

    if (isHorizontal) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left control dock: Hero banner + prominent New / Import / Export controls
            Column(
                modifier = Modifier
                    .weight(0.41f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HubHeroBanner(
                    aspectRatio = 16f / 9f,
                    geminiEnabled = geminiEnabled,
                    compact = true,
                    onOpenGemini = onOpenGemini,
                    onOpenApkGuide = onOpenApkGuide,
                    onOpenSettings = onOpenSettings
                )
                Button(
                    onClick = onNewProject,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioCyan,
                        contentColor = Color(0xFF031A29)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("hub_new_project_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Project", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onImportFile,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                        border = BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hub_import_button")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Import", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { projects.firstOrNull()?.let(onExportProject) },
                        enabled = projects.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                        border = BorderStroke(
                            1.dp,
                            if (projects.isNotEmpty()) StudioCyan.copy(alpha = 0.55f) else StudioBorder.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hub_export_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Export", maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPasteCSource,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                        border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hub_paste_c_button")
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("C Source", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onImportLevelFolder,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                        border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hub_import_levels_folder_button")
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Level Pack", maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenModMaker,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                        border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("hub_modmaker_button")
                    ) {
                        Text("Mod Maker", maxLines = 1, color = StudioCyan)
                    }
                    OutlinedButton(
                        onClick = onOpenRomPorter,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                        border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("hub_romporter_button")
                    ) {
                        Text(".z64 Port", maxLines = 1, color = StudioAmber)
                    }
                }
                OutlinedButton(
                    onClick = onOpenScriptGenerator,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("hub_script_gen_button")
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Lua Script Generator", maxLines = 1, color = StudioCyan)
                }
            }

            // Right workspace browser: Heading + filter chips + adaptive 2-column project grid
            Column(
                modifier = Modifier
                    .weight(0.59f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Workspace Projects",
                        style = MaterialTheme.typography.titleLarge,
                        color = StudioTextPrimary
                    )
                    Text(
                        text = "${filtered.size} saved",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioTextSecondary
                    )
                }
                HubFilterRow(
                    projects = projects,
                    activeFilter = activeFilter,
                    onFilterChange = onFilterChange
                )
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 205.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            HubEmptyState(
                                hasProjects = projects.isNotEmpty(),
                                onNewProject = onNewProject
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { project ->
                            ProjectGridCard(
                                project = project,
                                onOpen = { onOpenProject(project) },
                                onExport = { onExportProject(project) },
                                onDuplicate = { onDuplicateProject(project) },
                                onDelete = { onDeleteProject(project) }
                            )
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                HubHeroBanner(
                    aspectRatio = 16f / 7.8f,
                    geminiEnabled = geminiEnabled,
                    compact = false,
                    onOpenGemini = onOpenGemini,
                    onOpenApkGuide = onOpenApkGuide,
                    onOpenSettings = onOpenSettings
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onNewProject,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioCyan,
                            contentColor = Color(0xFF031A29)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(54.dp)
                            .testTag("hub_new_project_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Project", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onImportFile,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                        border = BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("hub_import_button")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { projects.firstOrNull()?.let(onExportProject) },
                        enabled = projects.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                        border = BorderStroke(
                            1.dp,
                            if (projects.isNotEmpty()) StudioCyan.copy(alpha = 0.55f) else StudioBorder.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("hub_export_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export", maxLines = 1)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPasteCSource,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                        border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hub_paste_c_button")
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import C", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onImportLevelFolder,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                        border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hub_import_levels_folder_button")
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Level Pack", maxLines = 1)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenModMaker,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                        border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("hub_modmaker_button")
                    ) {
                        Text("Mod Maker", maxLines = 1, color = StudioCyan)
                    }
                    OutlinedButton(
                        onClick = onOpenRomPorter,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                        border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("hub_romporter_button")
                    ) {
                        Text(".z64 Port", maxLines = 1, color = StudioAmber)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenScriptGenerator,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextPrimary),
                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("hub_script_gen_button")
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Lua Script Generator", maxLines = 1, color = StudioCyan)
                }
            }
            item {
                HubFilterRow(
                    projects = projects,
                    activeFilter = activeFilter,
                    onFilterChange = onFilterChange
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Workspace Projects",
                        style = MaterialTheme.typography.titleLarge,
                        color = StudioTextPrimary
                    )
                    Text(
                        text = "${filtered.size} saved",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioTextSecondary
                    )
                }
            }
            if (filtered.isEmpty()) {
                item {
                    HubEmptyState(
                        hasProjects = projects.isNotEmpty(),
                        onNewProject = onNewProject
                    )
                }
            } else {
                items(filtered, key = { it.id }) { project ->
                    ProjectListCard(
                        project = project,
                        onOpen = { onOpenProject(project) },
                        onExport = { onExportProject(project) },
                        onDuplicate = { onDuplicateProject(project) },
                        onDelete = { onDeleteProject(project) }
                    )
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun HubHeroBanner(
    aspectRatio: Float,
    geminiEnabled: Boolean,
    compact: Boolean,
    onOpenGemini: () -> Unit,
    onOpenApkGuide: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_studio_hero_1798402277812)
    } else {
        null
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
    ) {
        AsyncImage(
            model = R.drawable.img_studio_hero_1798402277812,
            contentDescription = "CoopForge 3D modding studio artwork",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            StudioObsidian.copy(alpha = 0.92f),
                            StudioObsidian.copy(alpha = 0.62f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (compact) 12.dp else 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = StudioCyanContainer.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.border(1.dp, StudioCyan.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = if (compact) "SM64COOPDX" else "SM64COOPDX STUDIO",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioCyan,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Row {
                    if (geminiEnabled) {
                        IconButton(
                            onClick = onOpenGemini,
                            modifier = Modifier.testTag("hub_gemini_button")
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = "Open Gemini Assistant",
                                tint = StudioAmber,
                                modifier = Modifier.size(if (compact) 20.dp else 24.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenApkGuide,
                        modifier = Modifier.testTag("hub_apk_guide_button")
                    ) {
                        Icon(
                            Icons.Rounded.RocketLaunch,
                            contentDescription = "APK Build Workflow Guide",
                            tint = StudioCyan,
                            modifier = Modifier.size(if (compact) 20.dp else 24.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("hub_settings_button")
                    ) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = "Studio Settings",
                            tint = StudioTextPrimary,
                            modifier = Modifier.size(if (compact) 20.dp else 24.dp)
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "CoopForge",
                    style = if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall,
                    color = StudioTextPrimary
                )
                Text(
                    text = "Levels (.lvl) · Actors (.bin) · Anims · Voices · [CS]",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HubFilterRow(
    projects: List<StudioProject>,
    activeFilter: ProjectType?,
    onFilterChange: (ProjectType?) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilterChip(
                selected = activeFilter == null,
                onClick = { onFilterChange(null) },
                label = { Text("All (${projects.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = StudioCyanContainer,
                    selectedLabelColor = StudioCyan
                ),
                modifier = Modifier.testTag("filter_all")
            )
        }
        items(ProjectType.entries) { type ->
            val count = projects.count { it.type == type }
            FilterChip(
                selected = activeFilter == type,
                onClick = { onFilterChange(if (activeFilter == type) null else type) },
                label = { Text("${type.displayLabel} ($count)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = type.containerColor(),
                    selectedLabelColor = type.accentColor()
                ),
                modifier = Modifier.testTag("filter_${type.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun HubEmptyState(
    hasProjects: Boolean,
    onNewProject: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioSlate, RoundedCornerShape(18.dp))
            .border(1.dp, StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .padding(horizontal = 24.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            Icons.Rounded.FolderOpen,
            contentDescription = null,
            tint = StudioCyan.copy(alpha = 0.75f),
            modifier = Modifier.size(38.dp)
        )
        Text(
            text = if (!hasProjects) "No projects yet" else "No matching projects",
            style = MaterialTheme.typography.titleMedium,
            color = StudioTextPrimary
        )
        Text(
            text = "Start a new .lvl level, .bin actor, animation, voice pack, or [CS] Character Select mod — or import an existing file.",
            style = MaterialTheme.typography.bodySmall,
            color = StudioTextSecondary
        )
        Spacer(Modifier.height(2.dp))
        Button(
            onClick = onNewProject,
            colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color(0xFF031A29)),
            modifier = Modifier.testTag("empty_new_project_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Create First Asset")
        }
    }
}

@Composable
private fun projectSummary(project: StudioProject): String = remember(project) {
    when (project.type) {
        ProjectType.LEVEL -> {
            val l = project.level
            "${l?.platforms?.size ?: 0} plats · ${l?.objects?.size ?: 0} objs · ${l?.warps?.size ?: 0} warps"
        }
        ProjectType.ACTOR, ProjectType.ANIMATION -> {
            val a = project.actor
            "${a?.geoNodes?.size ?: 0} bones · ${a?.animations?.size ?: 0} anims"
        }
        ProjectType.VOICE_PACK -> {
            val enabled = project.actor?.voicePack?.slots?.count { it.enabled } ?: 0
            "$enabled slots · ${project.actor?.voicePack?.presetName ?: "Custom"}"
        }
        ProjectType.CHAR_SELECT -> {
            val a = project.actor
            val cs = a?.charSelect
            "${cs?.baseChar?.label ?: "Mario"} · ${a?.animations?.size ?: 0} anims · ${a?.voicePack?.slots?.count { it.enabled } ?: 0} SFX"
        }
        ProjectType.MOD_PACK -> {
            val m = project.modPack
            "${m?.files?.size ?: 0} files · ${if (project.actor != null) "Model" else "Scripts"}"
        }
        ProjectType.ROM_PORT -> {
            val r = project.modPack?.romPortReport
            val parts = r?.splitParts?.size ?: 1
            "${r?.region ?: "ROM"} · $parts part(s)"
        }
    }
}

@Composable
private fun ProjectGridCard(
    project: StudioProject,
    onOpen: () -> Unit,
    onExport: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val summary = projectSummary(project)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(StudioCard)
            .border(1.dp, StudioBorder.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .padding(start = 12.dp, top = 8.dp, bottom = 10.dp, end = 4.dp)
            .testTag("project_card_${project.symbolName}"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TypeBadge(project.type)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExport, modifier = Modifier.testTag("card_export_${project.symbolName}")) {
                    Icon(Icons.Rounded.Download, contentDescription = "Export ${project.name}", tint = StudioCyan, modifier = Modifier.size(18.dp))
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More actions", tint = StudioTextSecondary, modifier = Modifier.size(18.dp))
                    }
                    ProjectOverflowMenu(
                        expanded = menuExpanded,
                        onDismiss = { menuExpanded = false },
                        onExport = onExport,
                        onDuplicate = onDuplicate,
                        onDelete = onDelete
                    )
                }
            }
        }
        Text(
            text = project.name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = StudioTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = "${project.symbolName}${project.type.extensionHint}",
            style = MaterialTheme.typography.labelSmall,
            color = StudioTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = StudioTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = "Updated ${formatRelativeTime(project.updatedAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = StudioCyan.copy(alpha = 0.75f),
            maxLines = 1
        )
    }
}

@Composable
private fun ProjectListCard(
    project: StudioProject,
    onOpen: () -> Unit,
    onExport: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val summary = projectSummary(project)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(StudioCard)
            .border(1.dp, StudioBorder.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp)
            .testTag("project_card_${project.symbolName}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TypeBadge(project.type)
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = StudioTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${project.symbolName}${project.type.extensionHint}  ·  $summary",
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Updated ${formatRelativeTime(project.updatedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = StudioCyan.copy(alpha = 0.75f)
            )
        }
        IconButton(onClick = onExport, modifier = Modifier.testTag("card_export_${project.symbolName}")) {
            Icon(Icons.Rounded.Download, contentDescription = "Export ${project.name}", tint = StudioCyan, modifier = Modifier.size(20.dp))
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More actions", tint = StudioTextSecondary)
            }
            ProjectOverflowMenu(
                expanded = menuExpanded,
                onDismiss = { menuExpanded = false },
                onExport = onExport,
                onDuplicate = onDuplicate,
                onDelete = onDelete
            )
        }
    }
}

@Composable
private fun ProjectOverflowMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onExport: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = StudioElevated
    ) {
        DropdownMenuItem(
            text = { Text("Export") },
            leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null, tint = StudioCyan) },
            onClick = { onDismiss(); onExport() }
        )
        DropdownMenuItem(
            text = { Text("Duplicate") },
            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = StudioTextPrimary) },
            onClick = { onDismiss(); onDuplicate() }
        )
        DropdownMenuItem(
            text = { Text("Delete", color = StudioRuby) },
            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StudioRuby) },
            onClick = { onDismiss(); onDelete() }
        )
    }
}
