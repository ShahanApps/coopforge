package com.example

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.ProjectType
import com.example.ui.ExportFormat
import com.example.ui.StudioDestination
import com.example.ui.StudioViewModel
import com.example.ui.screens.ActorEditorScreen
import com.example.ui.screens.ApkGuideDialog
import com.example.ui.screens.ExportDialog
import com.example.ui.screens.GeminiAssistantDialog
import com.example.ui.screens.HubScreen
import com.example.ui.screens.ImportCSourceDialog
import com.example.ui.screens.LevelEditorScreen
import com.example.ui.screens.NewProjectDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StarterGuideScreen
import com.example.ui.screens.UpscaleLevelDialog
import com.example.ui.screens.VanillaLevelsDialog
import com.example.ui.theme.CoopForgeTheme
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSlate
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            CoopForgeTheme {
                CoopForgeApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoopForgeApp(viewModel: StudioViewModel = viewModel()) {
    val context = LocalContext.current
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val activeFilter by viewModel.activeFilter.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val selectedObjectId by viewModel.selectedObjectId.collectAsStateWithLifecycle()
    val selectedPlatformId by viewModel.selectedPlatformId.collectAsStateWithLifecycle()
    val selectedNodeId by viewModel.selectedNodeId.collectAsStateWithLifecycle()
    val copiedPose by viewModel.copiedPose.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val currentFrame by viewModel.currentFrame.collectAsStateWithLifecycle()
    val playbackSpeed by viewModel.playbackSpeed.collectAsStateWithLifecycle()
    val showOnionSkin by viewModel.showOnionSkin.collectAsStateWithLifecycle()
    val showNewDialog by viewModel.showNewDialog.collectAsStateWithLifecycle()
    val exportTarget by viewModel.exportTarget.collectAsStateWithLifecycle()
    val showApkGuide by viewModel.showApkGuide.collectAsStateWithLifecycle()
    val showGeminiSheet by viewModel.showGeminiSheet.collectAsStateWithLifecycle()
    val preferredGeminiMode by viewModel.preferredGeminiMode.collectAsStateWithLifecycle()
    val showImportCDialog by viewModel.showImportCDialog.collectAsStateWithLifecycle()
    val showVanillaDialog by viewModel.showVanillaDialog.collectAsStateWithLifecycle()
    val showUpscaleDialog by viewModel.showUpscaleDialog.collectAsStateWithLifecycle()
    val geminiState by viewModel.geminiState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val pendingExport by viewModel.pendingExport.collectAsStateWithLifecycle()
    val pendingVoiceSlot by viewModel.pendingVoiceImportSlot.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    // SAF Import launcher (projects: .lvl, .bin, .c, .lua, .json, .zip)
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDisplayName(context, uri) ?: "imported_file.bin"
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null) {
                viewModel.importFileBytes(fileName, bytes)
            }
        }
    }

    // SAF Voice Audio Import launcher (.wav / .ogg)
    val voiceImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val slot = pendingVoiceSlot
        if (uri != null && slot != null) {
            val fileName = resolveDisplayName(context, uri) ?: "voice.wav"
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null) {
                viewModel.importVoiceAudioBytes(slot, fileName, bytes)
            }
        }
        viewModel.clearVoiceImportSlot()
    }

    // SAF Export launcher
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        val payload = pendingExport
        if (uri != null && payload != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(payload.bytes) }
                true
            }.getOrDefault(false)
            viewModel.reportExportResult(ok, payload.fileName, payload.bytes.size)
        } else {
            viewModel.clearPendingExport()
        }
    }

    LaunchedEffect(pendingExport) {
        pendingExport?.let { exportLauncher.launch(it.fileName) }
    }

    LaunchedEffect(pendingVoiceSlot) {
        if (pendingVoiceSlot != null) {
            voiceImportLauncher.launch(arrayOf("audio/*"))
        }
    }

    if (destination != StudioDestination.HUB) {
        BackHandler { viewModel.setDestination(StudioDestination.HUB) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioObsidian)
    ) {
        val isHorizontal = maxWidth >= 560.dp || maxWidth > maxHeight

        val railColors = NavigationRailItemDefaults.colors(
            selectedIconColor = StudioCyan,
            selectedTextColor = StudioCyan,
            indicatorColor = StudioCyanContainer,
            unselectedIconColor = StudioTextSecondary,
            unselectedTextColor = StudioTextSecondary
        )
        val barColors = NavigationBarItemDefaults.colors(
            selectedIconColor = StudioCyan,
            selectedTextColor = StudioCyan,
            indicatorColor = StudioCyanContainer
        )
        val onEditorTabClick: () -> Unit = {
            if (activeProject != null) {
                viewModel.setDestination(StudioDestination.EDITOR)
            } else if (projects.isNotEmpty()) {
                viewModel.openProject(projects.first())
            } else {
                viewModel.setShowNewDialog(true)
            }
        }

        Row(modifier = Modifier.fillMaxSize()) {
            if (isHorizontal) {
                NavigationRail(
                    containerColor = StudioSlate,
                    contentColor = StudioCyan,
                    modifier = Modifier
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
                        )
                        .width(68.dp)
                ) {
                    Spacer(Modifier.weight(1f))
                    NavigationRailItem(
                        selected = destination == StudioDestination.HUB,
                        onClick = { viewModel.setDestination(StudioDestination.HUB) },
                        icon = { Icon(Icons.Rounded.Home, contentDescription = "Projects") },
                        label = { Text("Projects", maxLines = 1) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_hub")
                    )
                    NavigationRailItem(
                        selected = destination == StudioDestination.EDITOR,
                        onClick = onEditorTabClick,
                        icon = { Icon(Icons.Rounded.ViewInAr, contentDescription = "Studio Editor") },
                        label = { Text("Editor", maxLines = 1) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_editor")
                    )
                    NavigationRailItem(
                        selected = destination == StudioDestination.GUIDE,
                        onClick = { viewModel.setDestination(StudioDestination.GUIDE) },
                        icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = "Starter Guide") },
                        label = { Text("Guide", maxLines = 1) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_guide")
                    )
                    NavigationRailItem(
                        selected = destination == StudioDestination.SETTINGS,
                        onClick = { viewModel.setDestination(StudioDestination.SETTINGS) },
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                        label = { Text("Settings", maxLines = 1) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_settings")
                    )
                    Spacer(Modifier.weight(1f))
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f).fillMaxSize(),
                containerColor = StudioObsidian,
                contentWindowInsets = if (isHorizontal) {
                    WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical)
                } else {
                    WindowInsets.safeDrawing
                },
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (destination == StudioDestination.EDITOR && activeProject != null) {
                        val p = activeProject!!
                        TopAppBar(
                            expandedHeight = if (isHorizontal) 48.dp else 64.dp,
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = StudioSlate,
                                titleContentColor = StudioTextPrimary
                            ),
                            navigationIcon = {
                                IconButton(
                                    onClick = { viewModel.setDestination(StudioDestination.HUB) },
                                    modifier = Modifier.testTag("editor_back_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Hub", tint = StudioTextPrimary)
                                }
                            },
                            title = {
                                Text(
                                    p.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = if (isHorizontal) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge
                                )
                            },
                            actions = {
                                IconButton(onClick = { viewModel.undo() }) {
                                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = StudioTextSecondary, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { viewModel.redo() }) {
                                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", tint = StudioTextSecondary, modifier = Modifier.size(20.dp))
                                }
                                if (settings.geminiEnabled) {
                                    IconButton(
                                        onClick = { viewModel.setShowGeminiSheet(true) },
                                        modifier = Modifier.testTag("editor_gemini_button")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Gemini Assistant", tint = StudioAmber)
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.setExportTarget(p) },
                                    modifier = Modifier.testTag("editor_export_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = "Export Project", tint = StudioCyan)
                                }
                            }
                        )
                    }
                },
                floatingActionButton = {
                    if (settings.geminiEnabled && destination == StudioDestination.EDITOR && !isHorizontal) {
                        FloatingActionButton(
                            onClick = { viewModel.setShowGeminiSheet(true) },
                            containerColor = StudioAmber,
                            contentColor = Color(0xFF281400),
                            modifier = Modifier.testTag("editor_gemini_fab")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Gemini Modding Assistant")
                        }
                    }
                },
                bottomBar = {
                    if (!isHorizontal) {
                        NavigationBar(
                            containerColor = StudioSlate,
                            contentColor = StudioCyan,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NavigationBarItem(
                                selected = destination == StudioDestination.HUB,
                                onClick = { viewModel.setDestination(StudioDestination.HUB) },
                                icon = { Icon(Icons.Rounded.Home, contentDescription = "Projects") },
                                label = { Text("Projects") },
                                colors = barColors,
                                modifier = Modifier.testTag("nav_hub")
                            )
                            NavigationBarItem(
                                selected = destination == StudioDestination.EDITOR,
                                onClick = onEditorTabClick,
                                icon = { Icon(Icons.Rounded.ViewInAr, contentDescription = "Studio Editor") },
                                label = { Text("Editor") },
                                colors = barColors,
                                modifier = Modifier.testTag("nav_editor")
                            )
                            NavigationBarItem(
                                selected = destination == StudioDestination.GUIDE,
                                onClick = { viewModel.setDestination(StudioDestination.GUIDE) },
                                icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = "Starter Guide") },
                                label = { Text("Guide") },
                                colors = barColors,
                                modifier = Modifier.testTag("nav_guide")
                            )
                            NavigationBarItem(
                                selected = destination == StudioDestination.SETTINGS,
                                onClick = { viewModel.setDestination(StudioDestination.SETTINGS) },
                                icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                                label = { Text("Settings") },
                                colors = barColors,
                                modifier = Modifier.testTag("nav_settings")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    when (destination) {
                        StudioDestination.HUB -> HubScreen(
                            projects = projects,
                            activeFilter = activeFilter,
                            geminiEnabled = settings.geminiEnabled,
                            isHorizontal = isHorizontal,
                            onFilterChange = viewModel::setFilter,
                            onNewProject = { viewModel.setShowNewDialog(true) },
                            onImportFile = { importLauncher.launch(arrayOf("*/*")) },
                            onPasteCSource = { viewModel.setShowImportCDialog(true) },
                            onImportVanilla = { viewModel.setShowVanillaDialog(true) },
                            onExportProject = { viewModel.setExportTarget(it) },
                            onOpenProject = viewModel::openProject,
                            onDuplicateProject = viewModel::duplicateProject,
                            onDeleteProject = viewModel::deleteProject,
                            onOpenApkGuide = { viewModel.setShowApkGuide(true) },
                            onOpenSettings = { viewModel.setDestination(StudioDestination.SETTINGS) },
                            onOpenGemini = { viewModel.openGeminiForMode(null) }
                        )
                        StudioDestination.EDITOR -> {
                            val proj = activeProject
                            if (proj == null) {
                                viewModel.setDestination(StudioDestination.HUB)
                            } else if (proj.type == ProjectType.LEVEL) {
                                LevelEditorScreen(
                                    project = proj,
                                    selectedObjectId = selectedObjectId,
                                    selectedPlatformId = selectedPlatformId,
                                    showGrid = settings.showViewportGrid,
                                    showAxes = settings.showViewportAxes,
                                    isExpanded = isHorizontal,
                                    onSelectObject = viewModel::selectObject,
                                    onSelectPlatform = viewModel::selectPlatform,
                                    onAddObject = viewModel::addLevelObject,
                                    onUpdateObject = viewModel::updateLevelObject,
                                    onDeleteObject = viewModel::deleteLevelObject,
                                    onAddPlatform = viewModel::addPlatform,
                                    onUpdatePlatform = viewModel::updatePlatform,
                                    onDeletePlatform = viewModel::deletePlatform,
                                    onAddWarp = viewModel::addWarp,
                                    onDeleteWarp = viewModel::deleteWarp,
                                    onAddNoSmoothZone = viewModel::addNoSmoothZone,
                                    onUpdateNoSmoothZone = viewModel::updateNoSmoothZone,
                                    onDeleteNoSmoothZone = viewModel::deleteNoSmoothZone,
                                    onOpenVanillaImport = { viewModel.setShowVanillaDialog(true) },
                                    onOpenUpscale = { viewModel.setShowUpscaleDialog(true) },
                                    onUpdateLevel = viewModel::updateLevel
                                )
                            } else {
                                ActorEditorScreen(
                                    project = proj,
                                    selectedNodeId = selectedNodeId,
                                    currentFrame = currentFrame,
                                    isPlaying = isPlaying,
                                    playbackSpeed = playbackSpeed,
                                    showOnionSkin = showOnionSkin,
                                    hasCopiedPose = copiedPose != null,
                                    showGrid = settings.showViewportGrid,
                                    showAxes = settings.showViewportAxes,
                                    isExpanded = isHorizontal,
                                    onSelectNode = viewModel::selectNode,
                                    onAddNode = viewModel::addGeoNode,
                                    onUpdateNode = viewModel::updateGeoNode,
                                    onDeleteNode = viewModel::deleteGeoNode,
                                    onSelectClip = viewModel::selectAnimationClip,
                                    onAddPresetClip = viewModel::addAnimationClip,
                                    onScrub = viewModel::scrubTo,
                                    onTogglePlay = viewModel::togglePlayback,
                                    onSpeedChange = viewModel::setPlaybackSpeed,
                                    onToggleOnion = viewModel::toggleOnionSkin,
                                    onSetKeyframe = viewModel::setKeyframeForSelected,
                                    onDeleteKeyframe = viewModel::deleteKeyframe,
                                    onCopyPose = viewModel::copyPose,
                                    onPastePose = viewModel::pastePose,
                                    onMirrorPose = viewModel::mirrorPose,
                                    onUpdateClip = viewModel::updateActiveClip,
                                    onApplyVoicePreset = viewModel::applyVoicePreset,
                                    onUpdateVoiceSlot = viewModel::updateVoiceSlot,
                                    onPreviewVoice = viewModel::previewVoice,
                                    onImportVoiceAudio = viewModel::requestVoiceImport,
                                    onUpdateCharSelect = viewModel::updateCharSelect,
                                    onExportCsMod = {
                                        viewModel.prepareExport(
                                            proj,
                                            ExportFormat.CHAR_SELECT_MOD,
                                            settings.defaultBigEndian,
                                            includeVoices = true,
                                            compactHd = settings.compactHdPack
                                        )
                                    },
                                    geminiEnabled = settings.geminiEnabled,
                                    onAddTexture = viewModel::addTexture,
                                    onUpdateTexture = viewModel::updateTexture,
                                    onDeleteTexture = viewModel::deleteTexture,
                                    onRunTextureScript = viewModel::runTextureScript,
                                    onAskGeminiTexture = { viewModel.openGeminiForMode("Texture DSL") },
                                    onAddMoveset = viewModel::addMoveset,
                                    onUpdateMoveset = viewModel::updateMoveset,
                                    onDeleteMoveset = viewModel::deleteMoveset,
                                    onAskGeminiMoveset = { viewModel.openGeminiForMode("Moveset Lua") }
                                )
                            }
                        }
                        StudioDestination.GUIDE -> StarterGuideScreen(
                            geminiEnabled = settings.geminiEnabled,
                            hasActiveProject = activeProject != null,
                            isHorizontal = isHorizontal,
                            onCreateProject = { viewModel.setShowNewDialog(true) },
                            onOpenEditor = onEditorTabClick,
                            onOpenSettings = { viewModel.setDestination(StudioDestination.SETTINGS) },
                            onOpenApkGuide = { viewModel.setShowApkGuide(true) }
                        )
                        StudioDestination.SETTINGS -> SettingsScreen(
                            settings = settings,
                            isHorizontal = isHorizontal,
                            onSetGeminiEnabled = viewModel::setGeminiEnabled,
                            onSetBigEndian = viewModel::setDefaultBigEndian,
                            onSetDynosZip = viewModel::setDefaultDynosZip,
                            onSetCompactHdPack = viewModel::setCompactHdPack,
                            onSetShowGrid = viewModel::setShowGrid,
                            onSetShowAxes = viewModel::setShowAxes,
                            onOpenApkGuide = { viewModel.setShowApkGuide(true) }
                        )
                    }
                }
            }
        }

        if (showNewDialog) {
            NewProjectDialog(
                isHorizontal = isHorizontal,
                onDismiss = { viewModel.setShowNewDialog(false) },
                onCreate = viewModel::createProject
            )
        }

        if (showImportCDialog) {
            ImportCSourceDialog(
                isHorizontal = isHorizontal,
                onDismiss = { viewModel.setShowImportCDialog(false) },
                onImportC = viewModel::importCSourceCode
            )
        }

        if (showVanillaDialog) {
            VanillaLevelsDialog(
                isHorizontal = isHorizontal,
                onDismiss = { viewModel.setShowVanillaDialog(false) },
                onImportPreset = viewModel::importVanillaLevel
            )
        }

        if (showUpscaleDialog) {
            activeProject?.level?.let { lvl ->
                UpscaleLevelDialog(
                    level = lvl,
                    selectedPlatformId = selectedPlatformId,
                    isHorizontal = isHorizontal,
                    onDismiss = { viewModel.setShowUpscaleDialog(false) },
                    onAddNoSmoothZone = viewModel::addNoSmoothZone,
                    onUpdateNoSmoothZone = viewModel::updateNoSmoothZone,
                    onDeleteNoSmoothZone = viewModel::deleteNoSmoothZone,
                    onRunUpscale = viewModel::runLevelUpscale
                )
            }
        }

        exportTarget?.let { target ->
            ExportDialog(
                project = target,
                defaultBigEndian = settings.defaultBigEndian,
                defaultDynosZip = settings.defaultDynosZip,
                defaultCompactHd = settings.compactHdPack,
                isHorizontal = isHorizontal,
                onDismiss = { viewModel.setExportTarget(null) },
                onExport = { fmt, be, voices, compactHd -> viewModel.prepareExport(target, fmt, be, voices, compactHd) }
            )
        }

        if (showApkGuide) {
            ApkGuideDialog(
                isHorizontal = isHorizontal,
                onDismiss = { viewModel.setShowApkGuide(false) }
            )
        }

        if (showGeminiSheet && settings.geminiEnabled) {
            GeminiAssistantDialog(
                activeProject = activeProject,
                state = geminiState,
                initialMode = preferredGeminiMode,
                isHorizontal = isHorizontal,
                onDismiss = { viewModel.setShowGeminiSheet(false) },
                onAskChat = viewModel::askGeminiChat,
                onGenerateLevel = viewModel::generateLevelWithGemini,
                onGenerateAnim = viewModel::generateAnimWithGemini,
                onGenerateTexture = viewModel::generateTextureWithGemini,
                onGenerateMoveset = viewModel::generateMovesetWithGemini,
                onApplyLevel = viewModel::applyLevelPatch,
                onApplyAnim = viewModel::applyAnimPatch,
                onApplyTexture = viewModel::applyTexturePatch,
                onApplyMoveset = viewModel::applyMovesetPatch
            )
        }
    }
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
}
