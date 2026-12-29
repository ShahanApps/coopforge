package com.example

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.KeyEvent
import android.view.MotionEvent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Memory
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ai.configureAppCheck
import com.example.data.ProjectType
import com.example.input.GamepadAction
import com.example.input.GamepadController
import com.example.input.LocalGamepadState
import com.example.ui.ExportFormat
import com.example.ui.StudioDestination
import com.example.ui.StudioViewModel
import com.example.ui.screens.ActorEditorScreen
import com.example.ui.screens.ApkGuideDialog
import com.example.ui.screens.CoopDxPreviewScreen
import com.example.ui.screens.ExportDialog
import com.example.ui.screens.GeminiAssistantDialog
import com.example.ui.screens.HubScreen
import com.example.ui.screens.ImportCSourceDialog
import com.example.ui.screens.LevelEditorScreen
import com.example.ui.screens.LevelGroupImportDialog
import com.example.ui.screens.ModMakerScreen
import com.example.ui.screens.NewProjectDialog
import com.example.ui.screens.RomPorterScreen
import com.example.ui.screens.ScriptGeneratorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StarterGuideScreen
import com.example.ui.screens.UpscaleLevelDialog
import com.example.ui.theme.CoopForgeTheme
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSlate
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

class MainActivity : ComponentActivity() {
    private lateinit var gamepadController: GamepadController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        gamepadController = GamepadController(this)
        gamepadController.start()

        enableEdgeToEdge()

        setContent {
            CoopForgeTheme {
                CompositionLocalProvider(LocalGamepadState provides gamepadController.state) {
                    CoopForgeApp(gamepadController = gamepadController)
                }
            }
        }
    }

    override fun onDestroy() {
        gamepadController.stop()
        super.onDestroy()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (gamepadController.handleKeyDown(event)) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (gamepadController.handleKeyUp(event)) return true
        return super.onKeyUp(keyCode, event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (gamepadController.handleMotionEvent(event)) return true
        return super.onGenericMotionEvent(event)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoopForgeApp(
    gamepadController: GamepadController? = null,
    viewModel: StudioViewModel = viewModel()
) {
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
    val showLevelGroupDialog by viewModel.showLevelGroupDialog.collectAsStateWithLifecycle()
    val levelGroupCandidates by viewModel.levelGroupCandidates.collectAsStateWithLifecycle()
    val levelGroupScanning by viewModel.levelGroupScanning.collectAsStateWithLifecycle()
    val levelGroupError by viewModel.levelGroupError.collectAsStateWithLifecycle()
    val showUpscaleDialog by viewModel.showUpscaleDialog.collectAsStateWithLifecycle()
    val geminiState by viewModel.geminiState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val pendingExport by viewModel.pendingExport.collectAsStateWithLifecycle()
    val pendingVoiceSlot by viewModel.pendingVoiceImportSlot.collectAsStateWithLifecycle()
    val activeMod by viewModel.activeMod.collectAsStateWithLifecycle()
    val romPortReport by viewModel.romPortReport.collectAsStateWithLifecycle()
    val romPortOptions by viewModel.romPortOptions.collectAsStateWithLifecycle()
    val romPortScanning by viewModel.romPortScanning.collectAsStateWithLifecycle()
    val romPortError by viewModel.romPortError.collectAsStateWithLifecycle()
    val romBuiltProject by viewModel.romBuiltProject.collectAsStateWithLifecycle()
    val portDirection by viewModel.portDirection.collectAsStateWithLifecycle()
    val coopBaseRom by viewModel.coopBaseRom.collectAsStateWithLifecycle()
    val coopBaseRomVerifying by viewModel.coopBaseRomVerifying.collectAsStateWithLifecycle()
    val coopModSource by viewModel.coopModSource.collectAsStateWithLifecycle()
    val coopModLoading by viewModel.coopModLoading.collectAsStateWithLifecycle()
    val coopToZ64Options by viewModel.coopToZ64Options.collectAsStateWithLifecycle()
    val coopToZ64Building by viewModel.coopToZ64Building.collectAsStateWithLifecycle()
    val coopToZ64Progress by viewModel.coopToZ64Progress.collectAsStateWithLifecycle()
    val coopToZ64StatusText by viewModel.coopToZ64StatusText.collectAsStateWithLifecycle()
    val coopToZ64Error by viewModel.coopToZ64Error.collectAsStateWithLifecycle()
    val coopToZ64Result by viewModel.coopToZ64Result.collectAsStateWithLifecycle()
    val previewProject by viewModel.previewProject.collectAsStateWithLifecycle()
    val scriptDraftConfig by viewModel.scriptDraftConfig.collectAsStateWithLifecycle()
    val scriptDraftCode by viewModel.scriptDraftCode.collectAsStateWithLifecycle()
    val scriptGeminiLoading by viewModel.scriptGeminiLoading.collectAsStateWithLifecycle()
    val scriptGeminiError by viewModel.scriptGeminiError.collectAsStateWithLifecycle()
    val scriptGeminiSummary by viewModel.scriptGeminiSummary.collectAsStateWithLifecycle()
    val gamepadState by LocalGamepadState.current.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    LaunchedEffect(gamepadController) {
        gamepadController?.actions?.collect { action ->
            val curProj = viewModel.activeProject.value
            val curDest = viewModel.destination.value
            if (curDest == StudioDestination.COOP_PREVIEW) {
                return@collect
            }
            val anyDialogOpen = viewModel.showNewDialog.value ||
                viewModel.showImportCDialog.value ||
                viewModel.showLevelGroupDialog.value ||
                viewModel.showUpscaleDialog.value ||
                viewModel.showApkGuide.value ||
                viewModel.showGeminiSheet.value ||
                viewModel.exportTarget.value != null

            when (action) {
                GamepadAction.BACK -> {
                    when {
                        viewModel.showUpscaleDialog.value -> viewModel.setShowUpscaleDialog(false)
                        viewModel.showLevelGroupDialog.value -> viewModel.setShowLevelGroupDialog(false)
                        viewModel.showImportCDialog.value -> viewModel.setShowImportCDialog(false)
                        viewModel.showNewDialog.value -> viewModel.setShowNewDialog(false)
                        viewModel.showApkGuide.value -> viewModel.setShowApkGuide(false)
                        viewModel.showGeminiSheet.value -> viewModel.setShowGeminiSheet(false)
                        viewModel.exportTarget.value != null -> viewModel.setExportTarget(null)
                        curDest != StudioDestination.HUB -> viewModel.setDestination(StudioDestination.HUB)
                    }
                }
                GamepadAction.CONFIRM -> {
                    if (anyDialogOpen) return@collect
                    when (curDest) {
                        StudioDestination.EDITOR -> {
                            if (curProj?.type != ProjectType.LEVEL) viewModel.togglePlayback()
                        }
                        StudioDestination.HUB -> {
                            val first = viewModel.projects.value.firstOrNull()
                            if (first != null) viewModel.openProject(first) else viewModel.setShowNewDialog(true)
                        }
                        else -> Unit
                    }
                }
                GamepadAction.PRIMARY_ALT -> {
                    if (curDest == StudioDestination.EDITOR) {
                        if (curProj?.type == ProjectType.LEVEL) viewModel.setShowUpscaleDialog(true)
                        else viewModel.toggleOnionSkin()
                    }
                }
                GamepadAction.SECONDARY_ALT -> {
                    if (curDest == StudioDestination.HUB || curProj?.type == ProjectType.LEVEL) {
                        viewModel.setShowLevelGroupDialog(true)
                    } else {
                        gamepadController.triggerResetCameraFromUi()
                    }
                }
                GamepadAction.LEFT_BUMPER -> {
                    if (curDest == StudioDestination.EDITOR) {
                        viewModel.undo()
                    } else {
                        val order = StudioDestination.entries
                        val prev = order[(order.indexOf(curDest) - 1 + order.size) % order.size]
                        viewModel.setDestination(prev)
                    }
                }
                GamepadAction.RIGHT_BUMPER -> {
                    if (curDest == StudioDestination.EDITOR) {
                        viewModel.redo()
                    } else {
                        val order = StudioDestination.entries
                        val next = order[(order.indexOf(curDest) + 1) % order.size]
                        viewModel.setDestination(next)
                    }
                }
                GamepadAction.START -> {
                    curProj?.let { viewModel.setExportTarget(it) }
                        ?: viewModel.projects.value.firstOrNull()?.let { viewModel.setExportTarget(it) }
                }
                GamepadAction.SELECT -> viewModel.setDestination(StudioDestination.GUIDE)
                GamepadAction.DPAD_LEFT -> {
                    if (curDest == StudioDestination.EDITOR && curProj?.type != ProjectType.LEVEL) {
                        viewModel.scrubTo(viewModel.currentFrame.value - 1f)
                    }
                }
                GamepadAction.DPAD_RIGHT -> {
                    if (curDest == StudioDestination.EDITOR && curProj?.type != ProjectType.LEVEL) {
                        viewModel.scrubTo(viewModel.currentFrame.value + 1f)
                    }
                }
                GamepadAction.RESET_CAM,
                GamepadAction.DPAD_UP,
                GamepadAction.DPAD_DOWN -> Unit
            }
        }
    }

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

    // SAF Export launcher (supports both in-memory bytes and chunked large-ROM cache files)
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        val payload = pendingExport
        if (uri != null && payload != null) {
            scope.launch {
                val writtenBytes = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            val directBytes = payload.bytes
                            val path = payload.cacheFilePath
                            if (directBytes != null) {
                                out.write(directBytes)
                                directBytes.size.toLong()
                            } else if (path != null) {
                                File(path).inputStream().buffered(64 * 1024).use { input ->
                                    val buf = ByteArray(64 * 1024)
                                    var total = 0L
                                    while (true) {
                                        val n = input.read(buf)
                                        if (n <= 0) break
                                        out.write(buf, 0, n)
                                        total += n.toLong()
                                    }
                                    total
                                }
                            } else {
                                -1L
                            }
                        } ?: -1L
                    }.getOrDefault(-1L)
                }
                viewModel.reportExportResult(writtenBytes >= 0L, payload.fileName, writtenBytes.coerceAtLeast(0L))
            }
        } else {
            viewModel.clearPendingExport()
        }
    }

    // SAF Mod ZIP Import launcher
    val modZipImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDisplayName(context, uri) ?: "imported_mod.zip"
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null) viewModel.importModZipBytes(fileName, bytes)
        }
    }

    // SAF Mod Folder Import launcher (zero-permission Document Tree)
    val modFolderImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) viewModel.importModFolderUri(uri)
    }

    // SAF Level Group Folder Import launcher (zero-permission Document Tree of level C subfolders)
    val levelGroupFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) viewModel.scanLevelGroupFolder(uri)
    }

    // SAF .z64 / .v64 / .n64 ROM Picker launcher (ROM -> CoopDX)
    val romPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDisplayName(context, uri) ?: "romhack.z64"
            val sizeBytes = resolveFileSize(context, uri)
            viewModel.inspectRomUri(uri, fileName, sizeBytes)
        }
    }

    // SAF Base SM64 ROM Picker launcher (CoopDX -> .z64)
    val baseSm64RomLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDisplayName(context, uri) ?: "sm64_base.z64"
            val sizeBytes = resolveFileSize(context, uri)
            viewModel.verifyBaseSm64RomUri(uri, fileName, sizeBytes)
        }
    }

    // SAF CoopDX Mod ZIP Picker (CoopDX -> .z64)
    val coopModZipForZ64Launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDisplayName(context, uri) ?: "mod.zip"
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null) viewModel.importCoopModZipForZ64(fileName, bytes)
        }
    }

    // SAF CoopDX Mod Folder Picker (CoopDX -> .z64)
    val coopModFolderForZ64Launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) viewModel.importCoopModFolderForZ64(uri)
    }

    LaunchedEffect(pendingExport) {
        pendingExport?.let { exportLauncher.launch(it.fileName) }
    }

    LaunchedEffect(pendingVoiceSlot) {
        if (pendingVoiceSlot != null) {
            voiceImportLauncher.launch(arrayOf("audio/*"))
        }
    }

    if (destination == StudioDestination.COOP_PREVIEW) {
        BackHandler { viewModel.exitPreview() }
    } else if (destination != StudioDestination.HUB) {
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
            val showChrome = destination != StudioDestination.COOP_PREVIEW
            if (isHorizontal && showChrome) {
                NavigationRail(
                    containerColor = StudioSlate,
                    contentColor = StudioCyan,
                    modifier = Modifier
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
                        )
                        .width(70.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    NavigationRailItem(
                        selected = destination == StudioDestination.HUB,
                        onClick = { viewModel.setDestination(StudioDestination.HUB) },
                        icon = { Icon(Icons.Rounded.Home, contentDescription = "Projects") },
                        label = { Text("Projects", maxLines = 1) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_hub")
                    )
                    NavigationRailItem(
                        selected = destination == StudioDestination.MOD_MAKER,
                        onClick = { viewModel.setDestination(StudioDestination.MOD_MAKER) },
                        icon = { Icon(Icons.Rounded.Extension, contentDescription = "Mod Maker") },
                        label = { Text("Mods", maxLines = 1) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_modmaker")
                    )
                    NavigationRailItem(
                        selected = destination == StudioDestination.SCRIPT_GENERATOR,
                        onClick = { viewModel.setDestination(StudioDestination.SCRIPT_GENERATOR) },
                        icon = { Icon(Icons.Rounded.Code, contentDescription = "Script Generator") },
                        label = { Text("Scripts", maxLines = 1) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_scripts")
                    )
                    NavigationRailItem(
                        selected = destination == StudioDestination.ROM_PORTER,
                        onClick = { viewModel.setDestination(StudioDestination.ROM_PORTER) },
                        icon = { Icon(Icons.Rounded.Memory, contentDescription = ".z64 Port") },
                        label = { Text("Port", maxLines = 1) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_romporter")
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
                                if (gamepadState.isConnected) {
                                    Surface(
                                        color = StudioCyanContainer,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.padding(end = 4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(3.dp),
                                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Gamepad, contentDescription = "Controller connected", tint = StudioCyan, modifier = Modifier.size(14.dp))
                                            Text(
                                                gamepadState.lastButtonLabel ?: "GP",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StudioCyan
                                            )
                                        }
                                    }
                                }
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
                    if (!isHorizontal && showChrome) {
                        NavigationBar(
                            containerColor = StudioSlate,
                            contentColor = StudioCyan,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NavigationBarItem(
                                selected = destination == StudioDestination.HUB,
                                onClick = { viewModel.setDestination(StudioDestination.HUB) },
                                icon = { Icon(Icons.Rounded.Home, contentDescription = "Projects") },
                                label = { Text("Hub") },
                                colors = barColors,
                                modifier = Modifier.testTag("nav_hub")
                            )
                            NavigationBarItem(
                                selected = destination == StudioDestination.MOD_MAKER,
                                onClick = { viewModel.setDestination(StudioDestination.MOD_MAKER) },
                                icon = { Icon(Icons.Rounded.Extension, contentDescription = "Mod Maker") },
                                label = { Text("Mods") },
                                colors = barColors,
                                modifier = Modifier.testTag("nav_modmaker")
                            )
                            NavigationBarItem(
                                selected = destination == StudioDestination.ROM_PORTER,
                                onClick = { viewModel.setDestination(StudioDestination.ROM_PORTER) },
                                icon = { Icon(Icons.Rounded.Memory, contentDescription = ".z64 Port") },
                                label = { Text("Port") },
                                colors = barColors,
                                modifier = Modifier.testTag("nav_romporter")
                            )
                            NavigationBarItem(
                                selected = destination == StudioDestination.EDITOR,
                                onClick = onEditorTabClick,
                                icon = { Icon(Icons.Rounded.ViewInAr, contentDescription = "Studio Editor") },
                                label = { Text("Edit") },
                                colors = barColors,
                                modifier = Modifier.testTag("nav_editor")
                            )
                            NavigationBarItem(
                                selected = destination == StudioDestination.SETTINGS,
                                onClick = { viewModel.setDestination(StudioDestination.SETTINGS) },
                                icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                                label = { Text("Set") },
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
                            onImportLevelFolder = { viewModel.setShowLevelGroupDialog(true) },
                            onExportProject = { viewModel.setExportTarget(it) },
                            onOpenProject = viewModel::openProject,
                            onDuplicateProject = viewModel::duplicateProject,
                            onDeleteProject = viewModel::deleteProject,
                            onOpenApkGuide = { viewModel.setShowApkGuide(true) },
                            onOpenSettings = { viewModel.setDestination(StudioDestination.SETTINGS) },
                            onOpenGemini = { viewModel.openGeminiForMode(null) },
                            onOpenModMaker = { viewModel.setDestination(StudioDestination.MOD_MAKER) },
                            onOpenScriptGenerator = { viewModel.setDestination(StudioDestination.SCRIPT_GENERATOR) },
                            onOpenRomPorter = { viewModel.setDestination(StudioDestination.ROM_PORTER) }
                        )
                        StudioDestination.MOD_MAKER -> ModMakerScreen(
                            activeMod = activeMod,
                            savedMods = projects.filter { it.type == ProjectType.MOD_PACK || it.type == ProjectType.ROM_PORT },
                            geminiEnabled = settings.geminiEnabled,
                            isHorizontal = isHorizontal,
                            onCreateFromTemplate = viewModel::createModFromTemplate,
                            onSelectMod = viewModel::selectModProject,
                            onImportZip = { modZipImportLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                            onImportFolder = { modFolderImportLauncher.launch(null) },
                            onUpdateModPack = viewModel::updateModPack,
                            onAttachStarterLevel = viewModel::attachStarterLevelToActiveMod,
                            onAttachStarterActor = viewModel::attachStarterActorToActiveMod,
                            onOpenLevelEditor = viewModel::openActiveModLevelInEditor,
                            onOpenActorEditor = viewModel::openActiveModActorInEditor,
                            onOpenPreview = {
                                activeMod?.let { viewModel.openPreviewForProject(it, StudioDestination.MOD_MAKER) }
                            },
                            onAskGeminiScript = { viewModel.openGeminiForMode("Lua Script") },
                            onExportBundle = { outer ->
                                activeMod?.let { viewModel.exportModArtifacts(it, outer) }
                            }
                        )
                        StudioDestination.SCRIPT_GENERATOR -> ScriptGeneratorScreen(
                            config = scriptDraftConfig,
                            code = scriptDraftCode,
                            geminiEnabled = settings.geminiEnabled,
                            geminiLoading = scriptGeminiLoading,
                            geminiError = scriptGeminiError,
                            geminiSummary = scriptGeminiSummary,
                            isHorizontal = isHorizontal,
                            onUpdateConfig = viewModel::updateScriptConfig,
                            onUpdateCode = viewModel::updateScriptCode,
                            onBuildOffline = viewModel::generateOfflineLuaScript,
                            onGenerateWithGemini = viewModel::generateStandaloneLuaWithGemini,
                            onExportLua = viewModel::exportStandaloneLuaScript,
                            onSendToModMaker = viewModel::sendGeneratedScriptToModMaker,
                            onPreviewScript = viewModel::previewStandaloneScript,
                            onOpenSettings = { viewModel.setDestination(StudioDestination.SETTINGS) },
                            onCopiedNotice = { viewModel.showSnackbar("Copied Lua script to clipboard") }
                        )
                        StudioDestination.ROM_PORTER -> RomPorterScreen(
                            direction = portDirection,
                            onDirectionChange = viewModel::setPortDirection,
                            report = romPortReport,
                            builtProject = romBuiltProject,
                            options = romPortOptions,
                            isScanning = romPortScanning,
                            errorMessage = romPortError,
                            isHorizontal = isHorizontal,
                            onPickRom = { romPickerLauncher.launch(arrayOf("*/*")) },
                            onUpdateOptions = viewModel::updateRomPortOptions,
                            onBuildPortProject = viewModel::buildRomPortProject,
                            onOpenPreview = {
                                romBuiltProject?.let { viewModel.openPreviewForProject(it, StudioDestination.ROM_PORTER) }
                            },
                            onOpenInModMaker = viewModel::openRomPortInModMaker,
                            onExportZip = { outer ->
                                romBuiltProject?.let { viewModel.exportModArtifacts(it, outer) }
                            },
                            activeMod = activeMod,
                            savedProjects = projects,
                            coopModSource = coopModSource,
                            coopBaseRom = coopBaseRom,
                            coopOptions = coopToZ64Options,
                            coopModLoading = coopModLoading,
                            coopBaseRomVerifying = coopBaseRomVerifying,
                            coopBuilding = coopToZ64Building,
                            coopBuildProgress = coopToZ64Progress,
                            coopBuildStatusText = coopToZ64StatusText,
                            coopErrorMessage = coopToZ64Error,
                            coopBuildResult = coopToZ64Result,
                            onSelectCoopProjectSource = viewModel::selectCoopModProject,
                            onPickCoopModZip = { coopModZipForZ64Launcher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                            onPickCoopModFolder = { coopModFolderForZ64Launcher.launch(null) },
                            onPickBaseSm64Rom = { baseSm64RomLauncher.launch(arrayOf("*/*")) },
                            onUpdateCoopOptions = viewModel::updateCoopToZ64Options,
                            onBuildCoopToZ64 = viewModel::buildCoopToZ64Rom,
                            onExportCoopToZ64Bundle = viewModel::exportCoopToZ64Bundle,
                            onExportCoopToZ64ReportOnly = viewModel::exportCoopToZ64ReportOnly
                        )
                        StudioDestination.COOP_PREVIEW -> {
                            val target = previewProject ?: activeMod ?: activeProject
                            if (target != null) {
                                CoopDxPreviewScreen(
                                    project = target,
                                    controls = settings.coopDxControls,
                                    isHorizontal = isHorizontal,
                                    gamepadController = gamepadController,
                                    onExit = viewModel::exitPreview
                                )
                            } else {
                                viewModel.exitPreview()
                            }
                        }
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
                                    skillLevel = settings.skillLevel,
                                    onChangeSkillLevel = viewModel::setEditorSkillLevel,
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
                                    onOpenLevelFolderImport = { viewModel.setShowLevelGroupDialog(true) },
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
                                    skillLevel = settings.skillLevel,
                                    onChangeSkillLevel = viewModel::setEditorSkillLevel,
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
                            gamepadController = gamepadController,
                            onSetGeminiEnabled = viewModel::setGeminiEnabled,
                            onSetBigEndian = viewModel::setDefaultBigEndian,
                            onSetDynosZip = viewModel::setDefaultDynosZip,
                            onSetCompactHdPack = viewModel::setCompactHdPack,
                            onSetShowGrid = viewModel::setShowGrid,
                            onSetShowAxes = viewModel::setShowAxes,
                            onSetSkillLevel = viewModel::setEditorSkillLevel,
                            onSetTouchPadEnabled = viewModel::setTouchPadEnabled,
                            onSetTouchPadScale = viewModel::setTouchPadScale,
                            onSetTouchPadOpacity = viewModel::setTouchPadOpacity,
                            onSetInvertCameraY = viewModel::setInvertCameraY,
                            onSetCameraSensitivity = viewModel::setCameraSensitivity,
                            onSetCoopDxBinding = viewModel::setCoopDxBinding,
                            onResetCoopDxControls = viewModel::resetCoopDxControls,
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

        if (showLevelGroupDialog) {
            LevelGroupImportDialog(
                candidates = levelGroupCandidates,
                isScanning = levelGroupScanning,
                errorMessage = levelGroupError,
                isHorizontal = isHorizontal,
                onDismiss = { viewModel.setShowLevelGroupDialog(false) },
                onPickFolder = { levelGroupFolderLauncher.launch(null) },
                onImportSelected = viewModel::importLevelGroup,
                onOpenCSourceImport = {
                    viewModel.setShowLevelGroupDialog(false)
                    viewModel.setShowImportCDialog(true)
                }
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
                    onRunUpscale = { scale, enhance, smooth, style, trim ->
                        viewModel.runLevelUpscale(scale, enhance, smooth, style, trim)
                    }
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
                onGenerateLuaScript = viewModel::generateLuaScriptWithGemini,
                onApplyLevel = viewModel::applyLevelPatch,
                onApplyAnim = viewModel::applyAnimPatch,
                onApplyTexture = viewModel::applyTexturePatch,
                onApplyMoveset = viewModel::applyMovesetPatch,
                onApplyLuaScript = viewModel::applyLuaScriptPatch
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

private fun resolveFileSize(context: android.content.Context, uri: Uri): Long {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else 0L
        } ?: 0L
    }.getOrDefault(0L)
}
