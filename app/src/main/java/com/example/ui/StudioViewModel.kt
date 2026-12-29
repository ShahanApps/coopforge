package com.example.ui

import android.app.Application
import android.util.Base64
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiModdingRepository
import com.example.ai.GeneratedAnimPatch
import com.example.ai.GeneratedLevelPatch
import com.example.ai.GeneratedLuaScriptPatch
import com.example.ai.GeneratedMovesetPatch
import com.example.ai.GeneratedTexturePatch
import com.example.audio.VoiceSynthEngine
import com.example.codec.AssetUpscaler
import com.example.codec.CoopModSourceSummary
import com.example.codec.CoopToZ64BuildResult
import com.example.codec.CoopToZ64Options
import com.example.codec.CoopToZ64Porter
import com.example.codec.LuaScriptConfig
import com.example.codec.LuaScriptGenerator
import com.example.codec.ModPackCodec
import com.example.codec.ModSourceKind
import com.example.codec.ModTemplateKind
import com.example.codec.PortDirection
import com.example.codec.RomPortOptions
import com.example.codec.ScannedLevelCandidate
import com.example.codec.Sm64Codecs
import com.example.codec.Sm64Importer
import com.example.codec.TextureScriptEngine
import com.example.codec.VerifiedBaseRom
import com.example.codec.Z64RomPorter
import java.io.File
import com.example.data.ActorDocument
import com.example.data.AnimationClip
import com.example.data.CharSelectConfig
import com.example.data.CoopDxBindableAction
import com.example.data.EditorSkillLevel
import com.example.data.GeoNode
import com.example.data.Keyframe
import com.example.data.LevelDocument
import com.example.data.LevelObject
import com.example.data.ModFile
import com.example.data.ModFileKind
import com.example.data.ModPackDocument
import com.example.data.MotionPreset
import com.example.data.MovesetAction
import com.example.data.NoSmoothZone
import com.example.data.ProjectRepository
import com.example.data.ProjectType
import com.example.data.RomPortReport
import com.example.data.StarterTemplate
import com.example.data.StudioDatabase
import com.example.data.StudioPreferences
import com.example.data.StudioProject
import com.example.data.StudioSettings
import com.example.data.StudioTemplates
import com.example.data.TerrainPlatform
import com.example.data.TextureAsset
import com.example.data.UpscaleStyle
import com.example.data.VoicePreset
import com.example.data.VoiceSlot
import com.example.data.WarpNode
import com.example.data.buildMovesetLua
import com.example.data.newId
import com.example.data.sanitizeSymbolName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "StudioViewModel"

enum class StudioDestination {
    HUB,
    MOD_MAKER,
    SCRIPT_GENERATOR,
    ROM_PORTER,
    EDITOR,
    COOP_PREVIEW,
    GUIDE,
    SETTINGS
}

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    LEVEL_BINARY("Raw .lvl Binary", "lvl", "application/octet-stream"),
    ACTOR_BINARY("Raw .bin Binary", "bin", "application/octet-stream"),
    DYNOS_BIN_ZIP("DynOS Pack (.bin ZIP)", "bin", "application/octet-stream"),
    C_SOURCE_ZIP("C Source + Lua (.zip)", "zip", "application/zip"),
    CHAR_SELECT_MOD("Char Select Mod (.zip)", "zip", "application/zip"),
    PROJECT_JSON("Studio Project (.json)", "json", "application/json")
}

sealed interface GeminiUiState {
    data object Idle : GeminiUiState
    data object Loading : GeminiUiState
    data class Streaming(val text: String) : GeminiUiState
    data class TextSuccess(val text: String) : GeminiUiState
    data class LevelReady(val patch: GeneratedLevelPatch) : GeminiUiState
    data class AnimReady(val patch: GeneratedAnimPatch) : GeminiUiState
    data class TextureReady(val patch: GeneratedTexturePatch) : GeminiUiState
    data class MovesetReady(val patch: GeneratedMovesetPatch) : GeminiUiState
    data class LuaScriptReady(val patch: GeneratedLuaScriptPatch) : GeminiUiState
    data class Error(val message: String) : GeminiUiState
}

data class PendingExport(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray? = null,
    val cacheFilePath: String? = null,
    val deleteCacheAfterExport: Boolean = false
) {
    val sizeBytes: Long
        get() = bytes?.size?.toLong() ?: cacheFilePath?.let { File(it).length() } ?: 0L
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ProjectRepository(StudioDatabase.getInstance(application).projectDao())
    private val preferences = StudioPreferences(application)
    private val geminiRepo = GeminiModdingRepository(application.applicationContext)

    val projects: StateFlow<List<StudioProject>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<StudioSettings> = preferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioSettings())

    private val _destination = MutableStateFlow(StudioDestination.HUB)
    val destination: StateFlow<StudioDestination> = _destination.asStateFlow()

    private val _activeFilter = MutableStateFlow<ProjectType?>(null)
    val activeFilter: StateFlow<ProjectType?> = _activeFilter.asStateFlow()

    private val _activeProject = MutableStateFlow<StudioProject?>(null)
    val activeProject: StateFlow<StudioProject?> = _activeProject.asStateFlow()

    private val _selectedObjectId = MutableStateFlow<String?>(null)
    val selectedObjectId: StateFlow<String?> = _selectedObjectId.asStateFlow()

    private val _selectedPlatformId = MutableStateFlow<String?>(null)
    val selectedPlatformId: StateFlow<String?> = _selectedPlatformId.asStateFlow()

    private val _selectedNodeId = MutableStateFlow<String?>(null)
    val selectedNodeId: StateFlow<String?> = _selectedNodeId.asStateFlow()

    private val _copiedPose = MutableStateFlow<Keyframe?>(null)
    val copiedPose: StateFlow<Keyframe?> = _copiedPose.asStateFlow()

    // Animation playback
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentFrame = MutableStateFlow(0f)
    val currentFrame: StateFlow<Float> = _currentFrame.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _showOnionSkin = MutableStateFlow(false)
    val showOnionSkin: StateFlow<Boolean> = _showOnionSkin.asStateFlow()

    private val _autoKey = MutableStateFlow(true)
    val autoKey: StateFlow<Boolean> = _autoKey.asStateFlow()

    // Dialogs & sheets
    private val _showNewDialog = MutableStateFlow(false)
    val showNewDialog: StateFlow<Boolean> = _showNewDialog.asStateFlow()

    private val _exportTarget = MutableStateFlow<StudioProject?>(null)
    val exportTarget: StateFlow<StudioProject?> = _exportTarget.asStateFlow()

    private val _showApkGuide = MutableStateFlow(false)
    val showApkGuide: StateFlow<Boolean> = _showApkGuide.asStateFlow()

    private val _showGeminiSheet = MutableStateFlow(false)
    val showGeminiSheet: StateFlow<Boolean> = _showGeminiSheet.asStateFlow()

    private val _preferredGeminiMode = MutableStateFlow<String?>(null)
    val preferredGeminiMode: StateFlow<String?> = _preferredGeminiMode.asStateFlow()

    private val _showImportCDialog = MutableStateFlow(false)
    val showImportCDialog: StateFlow<Boolean> = _showImportCDialog.asStateFlow()

    private val _showLevelGroupDialog = MutableStateFlow(false)
    val showLevelGroupDialog: StateFlow<Boolean> = _showLevelGroupDialog.asStateFlow()

    private val _levelGroupCandidates = MutableStateFlow<List<ScannedLevelCandidate>>(emptyList())
    val levelGroupCandidates: StateFlow<List<ScannedLevelCandidate>> = _levelGroupCandidates.asStateFlow()

    private val _levelGroupScanning = MutableStateFlow(false)
    val levelGroupScanning: StateFlow<Boolean> = _levelGroupScanning.asStateFlow()

    private val _levelGroupError = MutableStateFlow<String?>(null)
    val levelGroupError: StateFlow<String?> = _levelGroupError.asStateFlow()

    private val _showUpscaleDialog = MutableStateFlow(false)
    val showUpscaleDialog: StateFlow<Boolean> = _showUpscaleDialog.asStateFlow()

    private val _geminiState = MutableStateFlow<GeminiUiState>(GeminiUiState.Idle)
    val geminiState: StateFlow<GeminiUiState> = _geminiState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _pendingExport = MutableStateFlow<PendingExport?>(null)
    val pendingExport: StateFlow<PendingExport?> = _pendingExport.asStateFlow()

    private val exportQueue = ArrayDeque<PendingExport>()

    private val _pendingVoiceImportSlot = MutableStateFlow<String?>(null)
    val pendingVoiceImportSlot: StateFlow<String?> = _pendingVoiceImportSlot.asStateFlow()

    // Mod Maker / ROM Porter / CoopDX Preview state
    private val _activeMod = MutableStateFlow<StudioProject?>(null)
    val activeMod: StateFlow<StudioProject?> = _activeMod.asStateFlow()

    private val _romPortReport = MutableStateFlow<RomPortReport?>(null)
    val romPortReport: StateFlow<RomPortReport?> = _romPortReport.asStateFlow()

    private val _romPortOptions = MutableStateFlow(RomPortOptions())
    val romPortOptions: StateFlow<RomPortOptions> = _romPortOptions.asStateFlow()

    private val _romPortScanning = MutableStateFlow(false)
    val romPortScanning: StateFlow<Boolean> = _romPortScanning.asStateFlow()

    private val _romPortError = MutableStateFlow<String?>(null)
    val romPortError: StateFlow<String?> = _romPortError.asStateFlow()

    private val _romBuiltProject = MutableStateFlow<StudioProject?>(null)
    val romBuiltProject: StateFlow<StudioProject?> = _romBuiltProject.asStateFlow()

    // 2-Way Port Direction & CoopDX -> .z64 state
    private val _portDirection = MutableStateFlow(PortDirection.ROM_TO_COOPDX)
    val portDirection: StateFlow<PortDirection> = _portDirection.asStateFlow()

    private val _coopBaseRom = MutableStateFlow<VerifiedBaseRom?>(null)
    val coopBaseRom: StateFlow<VerifiedBaseRom?> = _coopBaseRom.asStateFlow()

    private val _coopBaseRomVerifying = MutableStateFlow(false)
    val coopBaseRomVerifying: StateFlow<Boolean> = _coopBaseRomVerifying.asStateFlow()

    private val _coopModSource = MutableStateFlow<CoopModSourceSummary?>(null)
    val coopModSource: StateFlow<CoopModSourceSummary?> = _coopModSource.asStateFlow()

    private val _coopModLoading = MutableStateFlow(false)
    val coopModLoading: StateFlow<Boolean> = _coopModLoading.asStateFlow()

    private val _coopToZ64Options = MutableStateFlow(CoopToZ64Options())
    val coopToZ64Options: StateFlow<CoopToZ64Options> = _coopToZ64Options.asStateFlow()

    private val _coopToZ64Building = MutableStateFlow(false)
    val coopToZ64Building: StateFlow<Boolean> = _coopToZ64Building.asStateFlow()

    private val _coopToZ64Progress = MutableStateFlow(0f)
    val coopToZ64Progress: StateFlow<Float> = _coopToZ64Progress.asStateFlow()

    private val _coopToZ64StatusText = MutableStateFlow("")
    val coopToZ64StatusText: StateFlow<String> = _coopToZ64StatusText.asStateFlow()

    private val _coopToZ64Error = MutableStateFlow<String?>(null)
    val coopToZ64Error: StateFlow<String?> = _coopToZ64Error.asStateFlow()

    private val _coopToZ64Result = MutableStateFlow<CoopToZ64BuildResult?>(null)
    val coopToZ64Result: StateFlow<CoopToZ64BuildResult?> = _coopToZ64Result.asStateFlow()

    private val _previewProject = MutableStateFlow<StudioProject?>(null)
    val previewProject: StateFlow<StudioProject?> = _previewProject.asStateFlow()
    private var previewReturnDest: StudioDestination = StudioDestination.MOD_MAKER

    // Standalone Script Generator state
    private val _scriptDraftConfig = MutableStateFlow(LuaScriptConfig())
    val scriptDraftConfig: StateFlow<LuaScriptConfig> = _scriptDraftConfig.asStateFlow()

    private val _scriptDraftCode = MutableStateFlow(LuaScriptGenerator.generate(LuaScriptConfig()))
    val scriptDraftCode: StateFlow<String> = _scriptDraftCode.asStateFlow()

    private val _scriptGeminiLoading = MutableStateFlow(false)
    val scriptGeminiLoading: StateFlow<Boolean> = _scriptGeminiLoading.asStateFlow()

    private val _scriptGeminiError = MutableStateFlow<String?>(null)
    val scriptGeminiError: StateFlow<String?> = _scriptGeminiError.asStateFlow()

    private val _scriptGeminiSummary = MutableStateFlow<String?>(null)
    val scriptGeminiSummary: StateFlow<String?> = _scriptGeminiSummary.asStateFlow()

    private val undoStack = ArrayDeque<StudioProject>()
    private val redoStack = ArrayDeque<StudioProject>()
    private var playbackJob: Job? = null
    private var saveJob: Job? = null

    fun setDestination(dest: StudioDestination) {
        if (dest != StudioDestination.EDITOR) stopPlayback()
        _destination.value = dest
    }

    fun setFilter(type: ProjectType?) { _activeFilter.value = type }
    fun setShowNewDialog(show: Boolean) { _showNewDialog.value = show }
    fun setExportTarget(project: StudioProject?) { _exportTarget.value = project }
    fun setShowApkGuide(show: Boolean) { _showApkGuide.value = show }
    fun setShowImportCDialog(show: Boolean) { _showImportCDialog.value = show }
    fun setShowLevelGroupDialog(show: Boolean) {
        _showLevelGroupDialog.value = show
        if (!show) _levelGroupError.value = null
    }
    fun setShowUpscaleDialog(show: Boolean) { _showUpscaleDialog.value = show }
    fun setShowGeminiSheet(show: Boolean) {
        _showGeminiSheet.value = show
        if (!show) {
            _geminiState.value = GeminiUiState.Idle
            _preferredGeminiMode.value = null
        }
    }
    fun openGeminiForMode(mode: String?) {
        _preferredGeminiMode.value = mode
        _showGeminiSheet.value = true
    }
    fun clearSnackbar() { _snackbarMessage.value = null }
    fun showSnackbar(message: String) { _snackbarMessage.value = message }
    fun clearPendingExport() { _pendingExport.value = null }
    fun selectObject(id: String?) { _selectedObjectId.value = id }
    fun selectPlatform(id: String?) { _selectedPlatformId.value = id }
    fun selectNode(id: String?) { _selectedNodeId.value = id }
    fun setPlaybackSpeed(speed: Float) { _playbackSpeed.value = speed }
    fun toggleOnionSkin() { _showOnionSkin.value = !_showOnionSkin.value }
    fun toggleAutoKey() { _autoKey.value = !_autoKey.value }
    fun requestVoiceImport(soundConst: String) { _pendingVoiceImportSlot.value = soundConst }
    fun clearVoiceImportSlot() { _pendingVoiceImportSlot.value = null }

    fun createProject(name: String, symbol: String, template: StarterTemplate) {
        val created = StudioTemplates.buildProject(name, symbol, template)
        viewModelScope.launch {
            repository.save(created)
            openProject(created)
            _showNewDialog.value = false
            _snackbarMessage.value = "Created ${created.name}"
        }
    }

    fun openProject(project: StudioProject) {
        undoStack.clear()
        redoStack.clear()
        stopPlayback()
        _activeProject.value = project
        if (project.type == ProjectType.MOD_PACK || project.type == ProjectType.ROM_PORT) {
            _activeMod.value = project
            _destination.value = StudioDestination.MOD_MAKER
            return
        }
        _selectedObjectId.value = project.level?.objects?.firstOrNull()?.id
        _selectedPlatformId.value = project.level?.platforms?.firstOrNull()?.id
        _selectedNodeId.value = project.actor?.geoNodes?.firstOrNull { it.meshShape.name != "NONE" }?.id
            ?: project.actor?.geoNodes?.firstOrNull()?.id
        _currentFrame.value = 0f
        _destination.value = StudioDestination.EDITOR
    }

    fun duplicateProject(project: StudioProject) {
        val copy = project.copy(
            id = newId(),
            name = "${project.name} Copy",
            symbolName = "${project.symbolName}_copy",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.save(copy)
            _snackbarMessage.value = "Duplicated ${project.name}"
        }
    }

    fun deleteProject(project: StudioProject) {
        viewModelScope.launch {
            repository.delete(project.id)
            if (_activeProject.value?.id == project.id) {
                _activeProject.value = null
                _destination.value = StudioDestination.HUB
            }
            _snackbarMessage.value = "Deleted ${project.name}"
        }
    }

    private fun updateActive(transform: (StudioProject) -> StudioProject) {
        val current = _activeProject.value ?: return
        val next = transform(current).copy(updatedAt = System.currentTimeMillis())
        if (undoStack.size > 30) undoStack.removeFirst()
        undoStack.addLast(current)
        redoStack.clear()
        _activeProject.value = next
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(250)
            repository.save(next)
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        _activeProject.value?.let { redoStack.addLast(it) }
        _activeProject.value = prev
        viewModelScope.launch { repository.save(prev) }
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        _activeProject.value?.let { undoStack.addLast(it) }
        _activeProject.value = next
        viewModelScope.launch { repository.save(next) }
    }

    // ---------- Level mutations ----------
    fun updateLevel(transform: (LevelDocument) -> LevelDocument) {
        updateActive { p -> p.copy(level = transform(p.level ?: LevelDocument())) }
    }

    fun addLevelObject(obj: LevelObject) {
        updateLevel { it.copy(objects = it.objects + obj) }
        _selectedObjectId.value = obj.id
    }

    fun updateLevelObject(obj: LevelObject) {
        updateLevel { l -> l.copy(objects = l.objects.map { if (it.id == obj.id) obj else it }) }
    }

    fun deleteLevelObject(id: String) {
        updateLevel { l -> l.copy(objects = l.objects.filterNot { it.id == id }) }
        if (_selectedObjectId.value == id) _selectedObjectId.value = null
    }

    fun addPlatform(platform: TerrainPlatform) {
        updateLevel { it.copy(platforms = it.platforms + platform) }
        _selectedPlatformId.value = platform.id
    }

    fun updatePlatform(platform: TerrainPlatform) {
        updateLevel { l -> l.copy(platforms = l.platforms.map { if (it.id == platform.id) platform else it }) }
    }

    fun deletePlatform(id: String) {
        updateLevel { l -> l.copy(platforms = l.platforms.filterNot { it.id == id }) }
        if (_selectedPlatformId.value == id) _selectedPlatformId.value = null
    }

    fun addWarp(warp: WarpNode) {
        updateLevel { it.copy(warps = it.warps + warp) }
    }

    fun deleteWarp(index: Int) {
        updateLevel { l -> l.copy(warps = l.warps.filterIndexed { i, _ -> i != index }) }
    }

    fun addNoSmoothZone(zone: NoSmoothZone) {
        updateLevel { l -> l.copy(noSmoothZones = l.noSmoothZones + zone) }
        _snackbarMessage.value = "Added Keep-Sharp zone '${zone.name}'"
    }

    fun updateNoSmoothZone(zone: NoSmoothZone) {
        updateLevel { l -> l.copy(noSmoothZones = l.noSmoothZones.map { if (it.id == zone.id) zone else it }) }
    }

    fun deleteNoSmoothZone(id: String) {
        updateLevel { l -> l.copy(noSmoothZones = l.noSmoothZones.filterNot { it.id == id }) }
    }

    fun scanLevelGroupFolder(treeUri: android.net.Uri) {
        viewModelScope.launch {
            _levelGroupScanning.value = true
            _levelGroupError.value = null
            val res = withContext(Dispatchers.IO) {
                Sm64Importer.scanLevelGroupFolder(getApplication(), treeUri)
            }
            _levelGroupScanning.value = false
            res.onSuccess { list ->
                _levelGroupCandidates.value = list
                _snackbarMessage.value = "Found ${list.size} C-source level folder(s)"
            }.onFailure { err ->
                _levelGroupCandidates.value = emptyList()
                _levelGroupError.value = err.localizedMessage ?: "No level C-source folders found."
            }
        }
    }

    fun importLevelGroup(selectedProjects: List<StudioProject>) {
        if (selectedProjects.isEmpty()) return
        viewModelScope.launch {
            selectedProjects.forEach { repository.save(it) }
            val first = selectedProjects.first()
            openProject(first)
            _showLevelGroupDialog.value = false
            _snackbarMessage.value = "Imported ${selectedProjects.size} base level(s)"
        }
    }

    fun runLevelUpscale(
        scaleFactor: Int,
        enhanceStrength: Float,
        smoothStrength: Float,
        style: UpscaleStyle = UpscaleStyle.STANDARD,
        addMidPolyTrim: Boolean = style != UpscaleStyle.STANDARD
    ) {
        val current = _activeProject.value?.level ?: return
        val res = AssetUpscaler.upscaleLevel(
            level = current,
            scaleFactor = scaleFactor,
            enhanceStrength = enhanceStrength,
            smoothStrength = smoothStrength,
            style = style,
            addMidPolyTrim = addMidPolyTrim
        )
        updateLevel { res.level }
        _showUpscaleDialog.value = false
        val trimMsg = if (res.addedTrimCount > 0) " · +${res.addedTrimCount} SGI bevels" else ""
        _snackbarMessage.value = "${style.badge} ${scaleFactor}× · ${res.enhancedSurfaces} enhanced · ${res.smoothedPlatforms} smoothed · ${res.protectedPlatforms} kept sharp$trimMsg"
    }

    // ---------- Actor & Geo mutations ----------
    fun updateActor(transform: (ActorDocument) -> ActorDocument) {
        updateActive { p -> p.copy(actor = transform(p.actor ?: ActorDocument())) }
    }

    fun addGeoNode(node: GeoNode) {
        updateActor { it.copy(geoNodes = it.geoNodes + node) }
        _selectedNodeId.value = node.id
    }

    fun updateGeoNode(node: GeoNode) {
        updateActor { a -> a.copy(geoNodes = a.geoNodes.map { if (it.id == node.id) node else it }) }
    }

    fun deleteGeoNode(id: String) {
        updateActor { a ->
            val remaining = a.geoNodes.filterNot { it.id == id || it.parentId == id }
            a.copy(geoNodes = remaining)
        }
        if (_selectedNodeId.value == id) _selectedNodeId.value = null
    }

    // ---------- Animation mutations ----------
    fun selectAnimationClip(clipId: String) {
        updateActor { it.copy(activeAnimId = clipId) }
        _currentFrame.value = 0f
    }

    fun addAnimationClip(preset: MotionPreset) {
        val actor = _activeProject.value?.actor ?: return
        val clip = StudioTemplates.buildMotionClip(actor.geoNodes, preset)
        updateActor { it.copy(animations = it.animations + clip, activeAnimId = clip.id) }
        _currentFrame.value = 0f
    }

    fun updateActiveClip(transform: (AnimationClip) -> AnimationClip) {
        updateActor { a ->
            val id = a.activeAnimId ?: a.animations.firstOrNull()?.id ?: return@updateActor a
            a.copy(animations = a.animations.map { if (it.id == id) transform(it) else it })
        }
    }

    fun setKeyframeForSelected(nodeId: String, key: Keyframe) {
        updateActiveClip { clip ->
            val existing = clip.tracks[nodeId].orEmpty().filterNot { it.frame == key.frame }
            val updated = (existing + key).sortedBy { it.frame }
            clip.copy(tracks = clip.tracks + (nodeId to updated))
        }
    }

    fun deleteKeyframe(nodeId: String, frame: Int) {
        updateActiveClip { clip ->
            val updated = clip.tracks[nodeId].orEmpty().filterNot { it.frame == frame }
            clip.copy(tracks = clip.tracks + (nodeId to updated))
        }
    }

    fun copyPose(key: Keyframe) { _copiedPose.value = key }

    fun pastePose(nodeId: String, frame: Int) {
        val p = _copiedPose.value ?: return
        setKeyframeForSelected(nodeId, p.copy(frame = frame))
    }

    fun mirrorPose(nodeId: String, key: Keyframe) {
        setKeyframeForSelected(nodeId, key.copy(ry = -key.ry, rz = -key.rz, tx = -key.tx))
    }

    fun scrubTo(frame: Float) {
        val clip = _activeProject.value?.actor?.let { a -> a.animations.firstOrNull { it.id == a.activeAnimId } ?: a.animations.firstOrNull() }
        val maxF = (clip?.loopEnd ?: 30).toFloat()
        _currentFrame.value = frame.coerceIn(0f, maxF)
    }

    fun togglePlayback() {
        if (_isPlaying.value) {
            stopPlayback()
        } else {
            _isPlaying.value = true
            playbackJob = viewModelScope.launch {
                while (_isPlaying.value) {
                    val clip = _activeProject.value?.actor?.let { a ->
                        a.animations.firstOrNull { it.id == a.activeAnimId } ?: a.animations.firstOrNull()
                    }
                    if (clip == null) {
                        stopPlayback()
                        break
                    }
                    val noLoop = (clip.flags and com.example.data.AnimFlags.NOLOOP) != 0
                    val next = _currentFrame.value + _playbackSpeed.value
                    if (next > clip.loopEnd) {
                        if (noLoop) {
                            _currentFrame.value = clip.loopEnd.toFloat()
                            stopPlayback()
                            break
                        } else {
                            _currentFrame.value = clip.loopStart.toFloat()
                        }
                    } else {
                        _currentFrame.value = next
                    }
                    delay(33L)
                }
            }
        }
    }

    fun stopPlayback() {
        _isPlaying.value = false
        playbackJob?.cancel()
        playbackJob = null
    }

    // ---------- Voices & Char Select ----------
    fun applyVoicePreset(preset: VoicePreset) {
        updateActor { it.copy(voicePack = StudioTemplates.applyVoicePreset(it.voicePack, preset)) }
        _snackbarMessage.value = "Applied ${preset.label} voice preset"
    }

    fun updateVoiceSlot(slot: VoiceSlot) {
        updateActor { a ->
            a.copy(
                voicePack = a.voicePack.copy(
                    slots = a.voicePack.slots.map { if (it.soundConst == slot.soundConst) slot else it }
                )
            )
        }
    }

    fun previewVoice(slot: VoiceSlot) {
        viewModelScope.launch {
            VoiceSynthEngine.playPreview(slot.synth)
        }
    }

    fun importVoiceAudioBytes(soundConst: String, fileName: String, bytes: ByteArray) {
        if (bytes.size > 1_500_000) {
            _snackbarMessage.value = "Audio clip too large (max 1.5 MB per slot)."
            return
        }
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        updateActor { a ->
            a.copy(
                voicePack = a.voicePack.copy(
                    slots = a.voicePack.slots.map {
                        if (it.soundConst == soundConst) it.copy(
                            enabled = true,
                            customFileName = fileName,
                            customAudioBase64 = b64
                        ) else it
                    }
                )
            )
        }
        _snackbarMessage.value = "Attached $fileName to $soundConst"
    }

    fun updateCharSelect(config: CharSelectConfig) {
        updateActor { it.copy(charSelect = config) }
    }

    // ---------- Textures & Movesets ----------
    fun addTexture(texture: TextureAsset) {
        updateActor { it.copy(textures = it.textures + texture) }
        _snackbarMessage.value = "Added texture '${texture.name}'"
    }

    fun updateTexture(texture: TextureAsset) {
        updateActor { a ->
            a.copy(textures = a.textures.map { if (it.id == texture.id) texture else it })
        }
    }

    fun deleteTexture(id: String) {
        updateActor { a -> a.copy(textures = a.textures.filterNot { it.id == id }) }
    }

    fun runTextureScript(id: String, script: String) {
        val current = _activeProject.value?.actor?.textures?.firstOrNull { it.id == id } ?: return
        val res = TextureScriptEngine.evaluateScript(script, current.width, current.height, current.pixelsHex)
        val optFmt = TextureScriptEngine.selectOptimalN64Format(current.copy(pixelsHex = res.pixels))
        updateTexture(current.copy(pixelsHex = res.pixels, scriptCode = script, format = optFmt))
        _snackbarMessage.value = if (res.warnings.isEmpty()) {
            "Ran ${res.commandsRun} texture cmd(s) ($optFmt)"
        } else {
            res.warnings.first()
        }
    }

    fun addMoveset(move: MovesetAction) {
        updateActor { it.copy(movesets = it.movesets + move) }
        _snackbarMessage.value = "Added move '${move.name}'"
    }

    fun updateMoveset(move: MovesetAction) {
        updateActor { a ->
            a.copy(movesets = a.movesets.map { if (it.id == move.id) move else it })
        }
    }

    fun deleteMoveset(id: String) {
        updateActor { a -> a.copy(movesets = a.movesets.filterNot { it.id == id }) }
    }

    // ---------- Import & Export ----------
    fun prepareExport(
        project: StudioProject,
        format: ExportFormat,
        bigEndian: Boolean,
        includeVoices: Boolean,
        compactHd: Boolean = settings.value.compactHdPack
    ) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.Default) {
                when (format) {
                    ExportFormat.LEVEL_BINARY -> Sm64Codecs.encodeLevelBinary(project, bigEndian, compactHd)
                    ExportFormat.ACTOR_BINARY -> Sm64Codecs.encodeActorBinary(project, bigEndian, compactHd)
                    ExportFormat.DYNOS_BIN_ZIP -> Sm64Codecs.encodeBundleZip(project, bigEndian, includeVoices, compactHd)
                    ExportFormat.C_SOURCE_ZIP -> {
                        if (project.type == ProjectType.MOD_PACK || project.type == ProjectType.ROM_PORT) {
                            ModPackCodec.encodeModArtifacts(project, bigEndian, compactHd, bundleAsOuterZip = true).first().bytes
                        } else Sm64Codecs.encodeBundleZip(project, bigEndian, includeVoices, compactHd)
                    }
                    ExportFormat.CHAR_SELECT_MOD -> Sm64Codecs.encodeBundleZip(
                        project.copy(type = ProjectType.CHAR_SELECT),
                        bigEndian,
                        includeVoices = true,
                        compactHd = compactHd
                    )
                    ExportFormat.PROJECT_JSON -> com.example.data.StudioJson.encodeProject(project).toByteArray(Charsets.UTF_8)
                }
            }
            val fileName = when (format) {
                ExportFormat.CHAR_SELECT_MOD -> "cs_${project.symbolName}.zip"
                ExportFormat.DYNOS_BIN_ZIP -> "${project.symbolName}_dynos.bin"
                else -> "${project.symbolName}.${format.extension}"
            }
            _pendingExport.value = PendingExport(fileName, format.mimeType, bytes)
        }
    }

    fun reportExportResult(success: Boolean, fileName: String, byteCount: Long) {
        val finished = _pendingExport.value
        if (finished?.deleteCacheAfterExport == true && finished.cacheFilePath != null) {
            runCatching { File(finished.cacheFilePath).delete() }
        }
        _pendingExport.value = null
        _exportTarget.value = null
        val next = exportQueue.removeFirstOrNull()
        if (success) {
            if (next != null) {
                _snackbarMessage.value = "Saved $fileName — next: ${next.fileName}"
                _pendingExport.value = next
            } else {
                _snackbarMessage.value = "Exported $fileName (${ModPackCodec.formatBytes(byteCount)})"
            }
        } else {
            exportQueue.forEach { queued ->
                if (queued.deleteCacheAfterExport && queued.cacheFilePath != null) {
                    runCatching { File(queued.cacheFilePath).delete() }
                }
            }
            exportQueue.clear()
            _snackbarMessage.value = "Export cancelled or failed."
        }
    }

    fun importFileBytes(fileName: String, bytes: ByteArray) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) { Sm64Importer.importFromBytes(fileName, bytes) }
            result.onSuccess { imported ->
                repository.save(imported)
                openProject(imported)
                _snackbarMessage.value = "Imported ${imported.name} (${bytes.size} bytes)"
            }.onFailure { err ->
                _snackbarMessage.value = "Import failed: ${err.localizedMessage ?: "Unsupported file"}"
            }
        }
    }

    fun importCSourceCode(name: String, code: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) { Sm64Importer.importFromCSource(name, code) }
            result.onSuccess { imported ->
                repository.save(imported)
                openProject(imported)
                _showImportCDialog.value = false
                _snackbarMessage.value = "Imported C source as ${imported.name}"
            }.onFailure { err ->
                _snackbarMessage.value = "C import failed: ${err.localizedMessage ?: "Invalid C code"}"
            }
        }
    }

    // ---------- Settings ----------
    fun setGeminiEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setGeminiEnabled(enabled)
            if (!enabled) _showGeminiSheet.value = false
        }
    }

    fun setDefaultBigEndian(bigEndian: Boolean) {
        viewModelScope.launch { preferences.setDefaultBigEndian(bigEndian) }
    }

    fun setDefaultDynosZip(dynosZip: Boolean) {
        viewModelScope.launch { preferences.setDefaultDynosZip(dynosZip) }
    }

    fun setCompactHdPack(enabled: Boolean) {
        viewModelScope.launch { preferences.setCompactHdPack(enabled) }
    }

    fun setShowGrid(show: Boolean) {
        viewModelScope.launch { preferences.setShowGrid(show) }
    }

    fun setShowAxes(show: Boolean) {
        viewModelScope.launch { preferences.setShowAxes(show) }
    }

    fun setEditorSkillLevel(level: EditorSkillLevel) {
        viewModelScope.launch {
            preferences.setEditorSkillLevel(level)
            _snackbarMessage.value = "Editor mode set to ${level.label}"
        }
    }

    fun setTouchPadEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setTouchPadEnabled(enabled) }
    }

    fun setTouchPadScale(scale: Float) {
        viewModelScope.launch { preferences.setTouchPadScale(scale) }
    }

    fun setTouchPadOpacity(opacity: Float) {
        viewModelScope.launch { preferences.setTouchPadOpacity(opacity) }
    }

    fun setInvertCameraY(invert: Boolean) {
        viewModelScope.launch { preferences.setInvertCameraY(invert) }
    }

    fun setCameraSensitivity(sens: Float) {
        viewModelScope.launch { preferences.setCameraSensitivity(sens) }
    }

    fun setCoopDxBinding(action: CoopDxBindableAction, keyCode: Int) {
        viewModelScope.launch { preferences.setCoopDxBinding(action, keyCode) }
    }

    fun resetCoopDxControls() {
        viewModelScope.launch {
            preferences.resetCoopDxControls()
            _snackbarMessage.value = "Reset CoopDX controls to defaults"
        }
    }

    // ---------- Mod Maker, .z64 ROM Porter & CoopDX Preview ----------
    fun createModFromTemplate(name: String, template: ModTemplateKind) {
        val created = ModPackCodec.buildModTemplate(name, template)
        viewModelScope.launch {
            repository.save(created)
            _activeMod.value = created
            _activeProject.value = created
            _destination.value = StudioDestination.MOD_MAKER
            _snackbarMessage.value = "Created mod '${created.name}'"
        }
    }

    fun selectModProject(project: StudioProject) {
        _activeMod.value = project
        _activeProject.value = project
        _destination.value = StudioDestination.MOD_MAKER
    }

    fun updateModPack(pack: ModPackDocument) {
        val current = _activeMod.value ?: return
        val next = current.copy(
            name = pack.displayName.ifBlank { current.name },
            updatedAt = System.currentTimeMillis(),
            modPack = pack
        )
        _activeMod.value = next
        _activeProject.value = next
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(250)
            repository.save(next)
        }
    }

    fun importModZipBytes(fileName: String, bytes: ByteArray) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) { ModPackCodec.importModZip(fileName, bytes) }
            result.onSuccess { mod ->
                repository.save(mod)
                _activeMod.value = mod
                _activeProject.value = mod
                _destination.value = StudioDestination.MOD_MAKER
                _snackbarMessage.value = "Imported mod '${mod.name}' (${mod.modPack?.files?.size ?: 0} files)"
            }.onFailure { err ->
                _snackbarMessage.value = "Mod ZIP import failed: ${err.localizedMessage ?: "Invalid archive"}"
            }
        }
    }

    fun importModFolderUri(treeUri: android.net.Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                ModPackCodec.importModFolder(getApplication(), treeUri)
            }
            result.onSuccess { mod ->
                repository.save(mod)
                _activeMod.value = mod
                _activeProject.value = mod
                _destination.value = StudioDestination.MOD_MAKER
                _snackbarMessage.value = "Imported folder mod '${mod.name}' (${mod.modPack?.files?.size ?: 0} files)"
            }.onFailure { err ->
                _snackbarMessage.value = "Folder import failed: ${err.localizedMessage ?: "Unreadable folder"}"
            }
        }
    }

    fun attachStarterLevelToActiveMod() {
        val current = _activeMod.value ?: return
        val lvl = StudioTemplates.buildProject(
            name = "${current.name} Stage",
            symbolInput = "${current.symbolName}_stage",
            template = StarterTemplate.FLOATING_ARENA
        ).level ?: return
        val next = current.copy(level = lvl, updatedAt = System.currentTimeMillis())
        _activeMod.value = next
        _activeProject.value = next
        viewModelScope.launch {
            repository.save(next)
            _snackbarMessage.value = "Attached starter level to ${current.name}"
        }
    }

    fun attachStarterActorToActiveMod() {
        val current = _activeMod.value ?: return
        val actor = StudioTemplates.buildProject(
            name = "${current.name} Rig",
            symbolInput = "${current.symbolName}_actor",
            template = StarterTemplate.CS_MOD_HERO
        ).actor ?: return
        val next = current.copy(actor = actor, updatedAt = System.currentTimeMillis())
        _activeMod.value = next
        _activeProject.value = next
        viewModelScope.launch {
            repository.save(next)
            _snackbarMessage.value = "Attached starter model rig to ${current.name}"
        }
    }

    fun openActiveModLevelInEditor() {
        val mod = _activeMod.value ?: return
        val lvl = mod.level ?: return
        _activeProject.value = mod.copy(type = ProjectType.LEVEL, level = lvl)
        _selectedObjectId.value = lvl.objects.firstOrNull()?.id
        _selectedPlatformId.value = lvl.platforms.firstOrNull()?.id
        _destination.value = StudioDestination.EDITOR
    }

    fun openActiveModActorInEditor() {
        val mod = _activeMod.value ?: return
        val actor = mod.actor ?: return
        _activeProject.value = mod.copy(type = ProjectType.ACTOR, actor = actor)
        _selectedNodeId.value = actor.geoNodes.firstOrNull()?.id
        _destination.value = StudioDestination.EDITOR
    }

    fun exportModArtifacts(project: StudioProject, bundleOuterZip: Boolean) {
        viewModelScope.launch {
            val artifacts = withContext(Dispatchers.Default) {
                ModPackCodec.encodeModArtifacts(
                    project = project,
                    bigEndian = settings.value.defaultBigEndian,
                    compactHd = settings.value.compactHdPack,
                    bundleAsOuterZip = bundleOuterZip
                )
            }
            if (artifacts.isEmpty()) {
                _snackbarMessage.value = "Nothing to export."
                return@launch
            }
            exportQueue.clear()
            artifacts.drop(1).forEach {
                exportQueue.addLast(PendingExport(it.fileName, it.mimeType, it.bytes))
            }
            val first = artifacts.first()
            _pendingExport.value = PendingExport(first.fileName, first.mimeType, first.bytes)
        }
    }

    fun updateRomPortOptions(options: RomPortOptions) {
        _romPortOptions.value = options
    }

    fun inspectRomUri(uri: android.net.Uri, fileName: String, sizeBytes: Long) {
        viewModelScope.launch {
            _romPortScanning.value = true
            _romPortError.value = null
            _romBuiltProject.value = null
            val opts = _romPortOptions.value
            val result = withContext(Dispatchers.Default) {
                Z64RomPorter.inspectRomFromUri(getApplication(), uri, fileName, sizeBytes, opts)
            }
            _romPortScanning.value = false
            result.onSuccess { rep ->
                _romPortReport.value = rep
                val splitMsg = if (rep.requiresSplit) " · Auto-split into ${rep.splitParts.size} parts" else ""
                _snackbarMessage.value = "Scanned ${rep.internalTitle}$splitMsg"
            }.onFailure { err ->
                _romPortError.value = err.localizedMessage ?: "Invalid N64 ROM file."
            }
        }
    }

    fun buildRomPortProject() {
        val rep = _romPortReport.value ?: return
        val built = Z64RomPorter.buildPortProject(rep, _romPortOptions.value)
        _romBuiltProject.value = built
        _activeMod.value = built
        viewModelScope.launch {
            repository.save(built)
            _snackbarMessage.value = "Built editable port '${built.name}' (${rep.splitParts.size} part(s))"
        }
    }

    fun openRomPortInModMaker() {
        val built = _romBuiltProject.value ?: return
        _activeMod.value = built
        _activeProject.value = built
        _destination.value = StudioDestination.MOD_MAKER
    }

    // ---------- CoopDX Mod -> .z64 ROM Porter ----------
    fun setPortDirection(direction: PortDirection) {
        _portDirection.value = direction
        if (direction == PortDirection.COOPDX_TO_Z64 && _coopModSource.value == null) {
            _activeMod.value?.let { selectCoopModProject(it, ModSourceKind.ACTIVE_MOD_MAKER, "Active Mod Maker") }
        }
    }

    fun updateCoopToZ64Options(options: CoopToZ64Options) {
        _coopToZ64Options.value = options
    }

    fun selectCoopModProject(project: StudioProject, kind: ModSourceKind, label: String) {
        viewModelScope.launch {
            _coopModLoading.value = true
            _coopToZ64Error.value = null
            _coopToZ64Result.value = null
            val summary = withContext(Dispatchers.Default) {
                CoopToZ64Porter.inspectModSource(project, kind, label)
            }
            _coopModSource.value = summary
            val currentOpts = _coopToZ64Options.value
            if (currentOpts.customHeaderTitle.isBlank()) {
                _coopToZ64Options.value = currentOpts.copy(
                    customHeaderTitle = summary.displayName.uppercase().replace(Regex("[^A-Z0-9 ]"), "").trim().take(20)
                )
            }
            _coopModLoading.value = false
        }
    }

    fun importCoopModZipForZ64(fileName: String, bytes: ByteArray) {
        viewModelScope.launch {
            _coopModLoading.value = true
            _coopToZ64Error.value = null
            _coopToZ64Result.value = null
            val res = withContext(Dispatchers.Default) {
                ModPackCodec.importModZip(fileName, bytes)
            }
            _coopModLoading.value = false
            res.onSuccess { proj ->
                selectCoopModProject(proj, ModSourceKind.EXTERNAL_ZIP, fileName)
                _snackbarMessage.value = "Loaded mod ZIP '$fileName'"
            }.onFailure { err ->
                _coopToZ64Error.value = err.localizedMessage ?: "Could not read CoopDX mod ZIP."
            }
        }
    }

    fun importCoopModFolderForZ64(treeUri: android.net.Uri) {
        viewModelScope.launch {
            _coopModLoading.value = true
            _coopToZ64Error.value = null
            _coopToZ64Result.value = null
            val res = withContext(Dispatchers.Default) {
                ModPackCodec.importModFolder(getApplication(), treeUri)
            }
            _coopModLoading.value = false
            res.onSuccess { proj ->
                selectCoopModProject(proj, ModSourceKind.EXTERNAL_FOLDER, proj.name)
                _snackbarMessage.value = "Loaded mod folder '${proj.name}'"
            }.onFailure { err ->
                _coopToZ64Error.value = err.localizedMessage ?: "Could not read CoopDX mod folder."
            }
        }
    }

    fun verifyBaseSm64RomUri(uri: android.net.Uri, fileName: String, sizeBytes: Long) {
        viewModelScope.launch {
            _coopBaseRomVerifying.value = true
            _coopToZ64Error.value = null
            _coopToZ64Result.value = null
            val res = withContext(Dispatchers.IO) {
                CoopToZ64Porter.verifyBaseRomFromUri(getApplication(), uri, fileName, sizeBytes)
            }
            _coopBaseRomVerifying.value = false
            res.onSuccess { verified ->
                _coopBaseRom.value = verified
                if (verified.isValidSm64) {
                    _snackbarMessage.value = "Verified SM64 base ROM (${verified.romFormat.uppercase()} · ${verified.region})"
                } else {
                    _coopToZ64Error.value = verified.validationMessage
                }
            }.onFailure { err ->
                _coopBaseRom.value = null
                _coopToZ64Error.value = err.localizedMessage ?: "Failed to inspect base SM64 ROM."
            }
        }
    }

    fun buildCoopToZ64Rom() {
        val base = _coopBaseRom.value
        val src = _coopModSource.value
        if (base == null || !base.isValidSm64) {
            _coopToZ64Error.value = "Please select and verify your own Super Mario 64 base ROM first."
            return
        }
        if (src == null) {
            _coopToZ64Error.value = "Please select a CoopDX mod source first."
            return
        }
        viewModelScope.launch {
            _coopToZ64Building.value = true
            _coopToZ64Progress.value = 0.05f
            _coopToZ64StatusText.value = "Starting .z64 build..."
            _coopToZ64Error.value = null
            val opts = _coopToZ64Options.value
            val res = withContext(Dispatchers.IO) {
                CoopToZ64Porter.buildPatchedZ64(
                    context = getApplication(),
                    baseRom = base,
                    source = src,
                    options = opts,
                    onProgress = { pct, status ->
                        _coopToZ64Progress.value = pct
                        _coopToZ64StatusText.value = status
                    }
                )
            }
            _coopToZ64Building.value = false
            res.onSuccess { built ->
                _coopToZ64Result.value = built
                _snackbarMessage.value = "Built ${built.outputFileName} (CRC ${built.newCrc1Hex}/${built.newCrc2Hex})"
            }.onFailure { err ->
                _coopToZ64Error.value = err.localizedMessage ?: "Failed to build patched .z64 ROM."
            }
        }
    }

    fun exportCoopToZ64Bundle() {
        val built = _coopToZ64Result.value ?: return
        val cacheFile = File(built.outputCacheFilePath)
        if (!cacheFile.exists()) {
            _coopToZ64Error.value = "Temporary .z64 file expired; please tap Build Patched .z64 again."
            return
        }
        exportQueue.clear()
        exportQueue.addLast(
            PendingExport(
                fileName = built.reportFileName,
                mimeType = "text/plain",
                bytes = built.reportText.toByteArray(Charsets.UTF_8)
            )
        )
        _pendingExport.value = PendingExport(
            fileName = built.outputFileName,
            mimeType = "application/octet-stream",
            cacheFilePath = built.outputCacheFilePath,
            deleteCacheAfterExport = false // Keep cached copy so user can re-export if needed until next build
        )
    }

    fun exportCoopToZ64ReportOnly() {
        val built = _coopToZ64Result.value ?: return
        exportQueue.clear()
        _pendingExport.value = PendingExport(
            fileName = built.reportFileName,
            mimeType = "text/plain",
            bytes = built.reportText.toByteArray(Charsets.UTF_8)
        )
    }

    fun openPreviewForProject(project: StudioProject, returnTo: StudioDestination) {
        previewReturnDest = returnTo
        _previewProject.value = project
        stopPlayback()
        _destination.value = StudioDestination.COOP_PREVIEW
    }

    fun exitPreview() {
        _destination.value = previewReturnDest
    }

    // ---------- Standalone Script Generator ----------
    fun updateScriptConfig(config: LuaScriptConfig) {
        _scriptDraftConfig.value = config
    }

    fun updateScriptCode(code: String) {
        _scriptDraftCode.value = code
    }

    fun generateOfflineLuaScript(config: LuaScriptConfig) {
        _scriptDraftConfig.value = config
        _scriptDraftCode.value = LuaScriptGenerator.generate(config)
        _scriptGeminiError.value = null
        _scriptGeminiSummary.value = null
    }

    fun generateStandaloneLuaWithGemini(config: LuaScriptConfig) {
        if (!settings.value.geminiEnabled || config.description.isBlank()) return
        val sym = sanitizeSymbolName(config.scriptName, "custom_script")
        val hooksHint = com.example.codec.Sm64CoopDxLuaDocs
            .buildHookSignatureHint(config.selectedHooks)
            .ifBlank { "HOOK_ON_MODS_LOADED: function()" }
        val prompt = buildString {
            append(config.description.trim())
            append("\nPreset: ${config.preset.label} (category: ${config.preset.category}, pausable: ${config.preset.pausable}")
            config.preset.incompatibleTag?.let { append(", incompatible: $it") }
            append("). Script name: ${config.scriptName}.")
            if (config.chatCommand.isNotBlank()) append(" Chat command: /${config.chatCommand}.")
            append(" Trigger button: ${config.triggerButton}.")
            append(" Exact hook signatures to use: $hooksHint.")
            append(" Sync across players: ${config.syncAcrossPlayers} (use gPlayerSyncTable[m.playerIndex] for per-player data, gGlobalSyncTable for shared state).")
        }
        viewModelScope.launch {
            _scriptGeminiLoading.value = true
            _scriptGeminiError.value = null
            _scriptGeminiSummary.value = null
            try {
                val patch = geminiRepo.generateLuaScript(prompt, sym, listOf(config.fileName))
                val resolvedName = LuaScriptGenerator.normalizeFileName(patch.fileName, sym)
                _scriptDraftConfig.value = config.copy(fileName = resolvedName)
                _scriptDraftCode.value = patch.luaCode
                _scriptGeminiSummary.value = patch.summary
            } catch (e: TimeoutCancellationException) {
                _scriptGeminiError.value = "Gemini Lua generation timed out. Try again or use Build Template."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Standalone Gemini Lua gen failed", e)
                _scriptGeminiError.value = e.localizedMessage ?: "Gemini Lua generation failed."
            } finally {
                _scriptGeminiLoading.value = false
            }
        }
    }

    fun exportStandaloneLuaScript(fileName: String, code: String) {
        val safeName = LuaScriptGenerator.normalizeFileName(fileName, "custom_script")
        val bytes = code.toByteArray(Charsets.UTF_8)
        exportQueue.clear()
        _pendingExport.value = PendingExport(safeName, "text/plain", bytes)
    }

    fun sendGeneratedScriptToModMaker(
        fileName: String,
        code: String,
        scriptName: String,
        description: String
    ) {
        val safePath = ModPackCodec.sanitizeRelativePath(
            LuaScriptGenerator.normalizeFileName(fileName, sanitizeSymbolName(scriptName, "custom_script"))
        ) ?: "custom_script.lua"
        val newFile = ModFile(
            path = safePath,
            kind = ModFileKind.LUA,
            content = code,
            byteSize = code.toByteArray(Charsets.UTF_8).size.toLong()
        )
        val existing = _activeMod.value
        val updated = if (existing != null) {
            val pack = existing.modPack ?: ModPackDocument(displayName = existing.name)
            val replaced = pack.files.filterNot { it.path.equals(safePath, ignoreCase = true) } + newFile
            existing.copy(modPack = pack.copy(files = replaced), updatedAt = System.currentTimeMillis())
        } else {
            val base = ModPackCodec.buildModTemplate(scriptName.ifBlank { "Custom Script Mod" }, ModTemplateKind.BLANK_MOD)
            val basePack = base.modPack ?: ModPackDocument(displayName = base.name, description = description)
            base.copy(
                modPack = basePack.copy(
                    description = description.ifBlank { basePack.description },
                    files = basePack.files.filterNot { it.path.equals(safePath, ignoreCase = true) } + newFile
                ),
                updatedAt = System.currentTimeMillis()
            )
        }
        _activeMod.value = updated
        _activeProject.value = updated
        _destination.value = StudioDestination.MOD_MAKER
        viewModelScope.launch {
            repository.save(updated)
            _snackbarMessage.value = "Sent '$safePath' to Mod Maker"
        }
    }

    fun previewStandaloneScript(scriptName: String, fileName: String, code: String) {
        val cleanName = scriptName.trim().ifBlank { "Script Preview" }
        val sym = sanitizeSymbolName(cleanName, "script_preview")
        val safePath = LuaScriptGenerator.normalizeFileName(fileName, sym)
        val arena = StudioTemplates.buildProject(
            name = "$cleanName Sandbox",
            symbolInput = "${sym}_sandbox",
            template = StarterTemplate.FLOATING_ARENA
        ).level
        val tempProject = StudioProject(
            name = cleanName,
            symbolName = sym,
            type = ProjectType.MOD_PACK,
            notes = "Live preview of $safePath",
            level = arena,
            modPack = ModPackDocument(
                displayName = cleanName,
                description = "Standalone script preview",
                files = listOf(
                    ModFile(
                        path = safePath,
                        kind = ModFileKind.LUA,
                        content = code,
                        byteSize = code.toByteArray(Charsets.UTF_8).size.toLong()
                    )
                )
            )
        )
        openPreviewForProject(tempProject, StudioDestination.SCRIPT_GENERATOR)
    }

    // ---------- Optional Gemini Actions ----------
    fun askGeminiChat(prompt: String) {
        if (!settings.value.geminiEnabled || prompt.isBlank()) return
        viewModelScope.launch {
            _geminiState.value = GeminiUiState.Loading
            try {
                val result = geminiRepo.streamAnswer(prompt) { partial ->
                    _geminiState.value = GeminiUiState.Streaming(partial)
                }
                _geminiState.value = if (result.isNotBlank()) {
                    GeminiUiState.TextSuccess(result)
                } else {
                    GeminiUiState.Error("Gemini returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini chat timed out", e)
                _geminiState.value = GeminiUiState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini chat failed", e)
                _geminiState.value = GeminiUiState.Error(e.localizedMessage ?: "Gemini request failed.")
            }
        }
    }

    fun generateLevelWithGemini(prompt: String) {
        if (!settings.value.geminiEnabled || prompt.isBlank()) return
        viewModelScope.launch {
            _geminiState.value = GeminiUiState.Loading
            try {
                val patch = geminiRepo.generateLevelLayout(prompt)
                _geminiState.value = GeminiUiState.LevelReady(patch)
            } catch (e: TimeoutCancellationException) {
                _geminiState.value = GeminiUiState.Error("Level generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini level gen failed", e)
                _geminiState.value = GeminiUiState.Error(e.localizedMessage ?: "Level generation failed.")
            }
        }
    }

    fun generateAnimWithGemini(prompt: String) {
        val bones = _activeProject.value?.actor?.geoNodes ?: return
        if (!settings.value.geminiEnabled || prompt.isBlank()) return
        viewModelScope.launch {
            _geminiState.value = GeminiUiState.Loading
            try {
                val patch = geminiRepo.generateAnimation(prompt, bones)
                _geminiState.value = GeminiUiState.AnimReady(patch)
            } catch (e: TimeoutCancellationException) {
                _geminiState.value = GeminiUiState.Error("Animation generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini anim gen failed", e)
                _geminiState.value = GeminiUiState.Error(e.localizedMessage ?: "Animation generation failed.")
            }
        }
    }

    fun generateTextureWithGemini(prompt: String) {
        if (!settings.value.geminiEnabled || prompt.isBlank()) return
        viewModelScope.launch {
            _geminiState.value = GeminiUiState.Loading
            try {
                val patch = geminiRepo.generateTextureScript(prompt, size = 16)
                _geminiState.value = GeminiUiState.TextureReady(patch)
            } catch (e: TimeoutCancellationException) {
                _geminiState.value = GeminiUiState.Error("Texture generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini texture gen failed", e)
                _geminiState.value = GeminiUiState.Error(e.localizedMessage ?: "Texture generation failed.")
            }
        }
    }

    fun generateMovesetWithGemini(prompt: String) {
        val project = _activeProject.value ?: return
        val animNames = project.actor?.animations?.map { it.name }.orEmpty()
        if (!settings.value.geminiEnabled || prompt.isBlank()) return
        viewModelScope.launch {
            _geminiState.value = GeminiUiState.Loading
            try {
                val patch = geminiRepo.generateMovesetAction(prompt, project.symbolName, animNames)
                _geminiState.value = GeminiUiState.MovesetReady(patch)
            } catch (e: TimeoutCancellationException) {
                _geminiState.value = GeminiUiState.Error("Moveset generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini moveset gen failed", e)
                _geminiState.value = GeminiUiState.Error(e.localizedMessage ?: "Moveset generation failed.")
            }
        }
    }

    fun applyLevelPatch(patch: GeneratedLevelPatch) {
        updateLevel { lvl ->
            lvl.copy(
                platforms = lvl.platforms + patch.platforms,
                objects = lvl.objects + patch.objects
            )
        }
        _showGeminiSheet.value = false
        _geminiState.value = GeminiUiState.Idle
        _snackbarMessage.value = "Applied ${patch.platforms.size} platforms & ${patch.objects.size} objects"
    }

    fun applyAnimPatch(patch: GeneratedAnimPatch) {
        val actor = _activeProject.value?.actor ?: return
        val clip = geminiRepo.patchToClip(patch, actor.geoNodes)
        updateActor { it.copy(animations = it.animations + clip, activeAnimId = clip.id) }
        _currentFrame.value = 0f
        _showGeminiSheet.value = false
        _geminiState.value = GeminiUiState.Idle
        _snackbarMessage.value = "Added model animation '${clip.name}'"
    }

    fun applyTexturePatch(patch: GeneratedTexturePatch) {
        val evaluated = TextureScriptEngine.evaluateScript(patch.scriptCode, 16, 16)
        val draft = TextureAsset(
            name = patch.textureName,
            width = 16,
            height = 16,
            pixelsHex = evaluated.pixels,
            scriptCode = patch.scriptCode
        )
        val optFmt = TextureScriptEngine.selectOptimalN64Format(draft)
        val tex = draft.copy(format = optFmt)
        addTexture(tex)
        _showGeminiSheet.value = false
        _geminiState.value = GeminiUiState.Idle
        _preferredGeminiMode.value = null
    }

    fun applyMovesetPatch(patch: GeneratedMovesetPatch) {
        val project = _activeProject.value ?: return
        val baseAction = MovesetAction(
            name = patch.moveName,
            actionId = patch.actionId,
            triggerButton = patch.triggerButton,
            forwardVel = patch.forwardVel,
            upwardVel = patch.upwardVel,
            soundRef = patch.soundRef,
            luaCode = patch.luaCode
        )
        val finalAction = if (baseAction.luaCode.isBlank()) {
            baseAction.copy(luaCode = buildMovesetLua(project.symbolName, baseAction))
        } else baseAction
        addMoveset(finalAction)
        _showGeminiSheet.value = false
        _geminiState.value = GeminiUiState.Idle
        _preferredGeminiMode.value = null
    }

    fun generateLuaScriptWithGemini(prompt: String) {
        if (!settings.value.geminiEnabled || prompt.isBlank()) return
        val mod = _activeMod.value
        val sym = mod?.symbolName ?: sanitizeSymbolName(_scriptDraftConfig.value.scriptName, "custom_script")
        val existing = mod?.modPack?.files?.map { it.path }.orEmpty()
        viewModelScope.launch {
            _geminiState.value = GeminiUiState.Loading
            try {
                val patch = geminiRepo.generateLuaScript(prompt, sym, existing)
                _geminiState.value = GeminiUiState.LuaScriptReady(patch)
            } catch (e: TimeoutCancellationException) {
                _geminiState.value = GeminiUiState.Error("Lua script generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini Lua script gen failed", e)
                _geminiState.value = GeminiUiState.Error(e.localizedMessage ?: "Lua generation failed.")
            }
        }
    }

    fun applyLuaScriptPatch(patch: GeneratedLuaScriptPatch) {
        val safePath = ModPackCodec.sanitizeRelativePath(patch.fileName) ?: "generated_script.lua"
        val mod = _activeMod.value
        if (mod != null && _destination.value == StudioDestination.MOD_MAKER) {
            val pack = mod.modPack ?: ModPackDocument(displayName = mod.name)
            val newFile = ModFile(
                path = safePath,
                kind = ModFileKind.LUA,
                content = patch.luaCode,
                byteSize = patch.luaCode.toByteArray().size.toLong()
            )
            updateModPack(pack.copy(files = pack.files + newFile))
            _snackbarMessage.value = "Added Lua script '$safePath'"
        } else {
            _scriptDraftConfig.value = _scriptDraftConfig.value.copy(fileName = safePath)
            _scriptDraftCode.value = patch.luaCode
            _scriptGeminiSummary.value = patch.summary
            _scriptGeminiError.value = null
            _destination.value = StudioDestination.SCRIPT_GENERATOR
            _snackbarMessage.value = "Opened '$safePath' in Script Generator"
        }
        _showGeminiSheet.value = false
        _geminiState.value = GeminiUiState.Idle
        _preferredGeminiMode.value = null
    }
}
