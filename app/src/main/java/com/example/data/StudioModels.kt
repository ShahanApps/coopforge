package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToInt

enum class ProjectType(
    val displayLabel: String,
    val badgeShort: String,
    val extensionHint: String
) {
    LEVEL("Level", ".lvl", ".lvl"),
    ACTOR("Model / Actor", ".bin", ".bin"),
    ANIMATION("Model Anim", "ANIM", ".bin"),
    VOICE_PACK("Voice Pack", "SFX", ".zip"),
    CHAR_SELECT("Char Select Mod", "[CS]", ".zip"),
    MOD_PACK("Full Mod", "MOD", ".zip"),
    ROM_PORT(".z64 Port", "ROM", ".zip")
}

enum class SurfaceType(val sm64Constant: String, val label: String, val defaultColor: Long) {
    DEFAULT("SURFACE_DEFAULT", "Stone", 0xFF64748B),
    GRASS("SURFACE_DEFAULT", "Grass", 0xFF22C55E),
    SLIPPERY("SURFACE_SLIPPERY", "Ice", 0xFF38BDF8),
    BURNING("SURFACE_BURNING", "Lava", 0xFFF97316),
    WATER("SURFACE_DEFAULT", "Water", 0xFF0EA5E9),
    SAND("SURFACE_DEFAULT", "Sand", 0xFFEAB308),
    DEATH_PLANE("SURFACE_DEATH_PLANE", "Void", 0xFFF43F5E)
}

enum class GeoNodeType(val sm64Macro: String, val label: String) {
    NODE_START("GEO_NODE_START", "Root Start"),
    ANIMATED_PART("GEO_ANIMATED_PART", "Animated Bone"),
    DISPLAY_LIST("GEO_DISPLAY_LIST", "Display Mesh"),
    TRANSLATE_ROTATE("GEO_TRANSLATE_ROTATE", "Translate/Rotate"),
    SWITCH_CASE("GEO_SWITCH_CASE", "Switch Case"),
    BILLBOARD("GEO_BILLBOARD", "Billboard"),
    SHADOW("GEO_SHADOW", "Shadow"),
    SCALE("GEO_SCALE", "Scale")
}

enum class DrawLayer(val id: Int, val sm64Constant: String, val label: String) {
    OPAQUE(1, "LAYER_OPAQUE", "Opaque"),
    OPAQUE_DECAL(2, "LAYER_OPAQUE_DECAL", "Decal"),
    ALPHA(4, "LAYER_ALPHA", "Alpha Cut"),
    TRANSPARENT(5, "LAYER_TRANSPARENT", "Transparent")
}

enum class MeshShape(val label: String) {
    NONE("Empty Pivot"),
    CUBE("Box"),
    CYLINDER("Cylinder"),
    SPHERE("Sphere"),
    PYRAMID("Pyramid"),
    PLANE("Plane")
}

enum class InterpMode(val label: String) {
    LINEAR("Linear"),
    SMOOTH("Ease In/Out")
}

enum class SynthWaveform(val label: String) {
    SINE("Sine"),
    TRIANGLE("Triangle"),
    SQUARE("Square"),
    SAW("Sawtooth"),
    NOISE("Noise")
}

enum class BaseCharType(val luaConst: String, val label: String) {
    MARIO("CT_MARIO", "Mario"),
    LUIGI("CT_LUIGI", "Luigi"),
    TOAD("CT_TOAD", "Toad"),
    WALUIGI("CT_WALUIGI", "Waluigi"),
    WARIO("CT_WARIO", "Wario")
}

object AnimFlags {
    const val LOOP = 0x00
    const val NOLOOP = 0x01
    const val BACKWARD = 0x02
    const val HOR_TRANS = 0x08
    const val VERT_TRANS = 0x10
}

val SM64_MODEL_PRESETS = listOf(
    "MODEL_NONE",
    "MODEL_YELLOW_COIN",
    "MODEL_RED_COIN",
    "MODEL_BLUE_COIN",
    "MODEL_STAR",
    "MODEL_GOOMBA",
    "MODEL_KOOPA_WITH_SHELL",
    "MODEL_BOBOMB_BUDDY",
    "MODEL_BLACK_BOBOMB",
    "MODEL_BOO",
    "MODEL_CHUCKYA",
    "MODEL_AMP",
    "MODEL_THWOMP",
    "MODEL_EXCLAMATION_BOX",
    "MODEL_WOODEN_SIGNPOST",
    "MODEL_HEART",
    "MODEL_1UP"
)

val SM64_BEHAVIOR_PRESETS = listOf(
    "bhvYellowCoin",
    "bhvRedCoin",
    "bhvBlueCoin",
    "bhvStar",
    "bhvGoomba",
    "bhvKoopa",
    "bhvBobombBuddy",
    "bhvBobomb",
    "bhvBoo",
    "bhvThwomp",
    "bhvExclamationBox",
    "bhvMessagePanel",
    "bhvRecoveryHeart",
    "bhv1Up",
    "bhvSpinAirborneWarp",
    "bhvAirborneWarp"
)

val SM64_VOICE_SLOTS = listOf(
    "CHAR_SOUND_YAHOO" to "yahoo",
    "CHAR_SOUND_HOOHOO" to "hoohoo",
    "CHAR_SOUND_YAHOO_WAHA_YIPPEE" to "yippee",
    "CHAR_SOUND_PUNCH_YAH" to "punch_yah",
    "CHAR_SOUND_PUNCH_HOO" to "punch_hoo",
    "CHAR_SOUND_PUNCH_WAH" to "punch_wah",
    "CHAR_SOUND_UH" to "uh",
    "CHAR_SOUND_OOOF" to "oof",
    "CHAR_SOUND_WAH2" to "wah",
    "CHAR_SOUND_ON_FIRE" to "burn",
    "CHAR_SOUND_DYING" to "dying",
    "CHAR_SOUND_DROWNING" to "drowning",
    "CHAR_SOUND_SO_LONGA_BOWSER" to "sologna",
    "CHAR_SOUND_MAMA_MIA" to "mamamia",
    "CHAR_SOUND_OKEY_DOKEY" to "okeydokey",
    "CHAR_SOUND_HERE_WE_GO" to "herewego",
    "CHAR_SOUND_SNORING1" to "snore1",
    "CHAR_SOUND_SNORING2" to "snore2"
)

data class Vec3Data(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f
)

enum class PlatformShape(val label: String) {
    BOX("Block"),
    RAMP_N("Slope N"),
    RAMP_S("Slope S"),
    RAMP_E("Slope E"),
    RAMP_W("Slope W"),
    CYLINDER("Pillar"),
    PYRAMID("Peak")
}

data class TerrainPlatform(
    val id: String = newId(),
    val name: String = "Platform",
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val width: Float = 600f,
    val height: Float = 80f,
    val depth: Float = 600f,
    val surface: SurfaceType = SurfaceType.DEFAULT,
    val colorArgb: Long = SurfaceType.DEFAULT.defaultColor,
    val smoothed: Boolean = false,
    val shape: PlatformShape = PlatformShape.BOX
)

data class NoSmoothZone(
    val id: String = newId(),
    val name: String = "Keep-Sharp Zone",
    val minX: Float = -350f,
    val minY: Float = -100f,
    val minZ: Float = -350f,
    val maxX: Float = 350f,
    val maxY: Float = 400f,
    val maxZ: Float = 350f,
    val enabled: Boolean = true,
    val protectTexture: Boolean = true,
    val protectGeometry: Boolean = true
)

data class TextureNoSmoothRect(
    val id: String = newId(),
    val x: Int = 4,
    val y: Int = 4,
    val width: Int = 8,
    val height: Int = 8,
    val label: String = "Keep Sharp",
    val enabled: Boolean = true
)

data class LevelObject(
    val id: String = newId(),
    val name: String = "Coin",
    val modelId: String = "MODEL_YELLOW_COIN",
    val behavior: String = "bhvYellowCoin",
    val x: Float = 0f,
    val y: Float = 120f,
    val z: Float = 0f,
    val rx: Float = 0f,
    val ry: Float = 0f,
    val rz: Float = 0f,
    val bhvParams: Long = 0x00000000L,
    val actMask: Int = 0x1F
)

data class WarpNode(
    val id: Int = 0x0A,
    val destLevel: String = "LEVEL_CASTLE",
    val destArea: Int = 1,
    val destNode: Int = 0x0A,
    val checkpoint: Boolean = false
)

enum class UpscaleStyle(
    val id: String,
    val label: String,
    val badge: String,
    val summary: String,
    val skyboxId: String,
    val ambientArgb: Long
) {
    STANDARD(
        id = "standard",
        label = "Standard 2-Stage",
        badge = "2-STAGE",
        summary = "Balanced texture contrast boost and rough-edge bevel smoothing.",
        skyboxId = "",
        ambientArgb = 0L
    ),
    RENDER96_FIRST_LEVELS(
        id = "r96_first_levels",
        label = "Render96 · First Levels",
        badge = "R96 SGI",
        summary = "Lush 1996 SGI promo diorama greens, warm stone bevels & crisp daylight (BOB/WF/JRB).",
        skyboxId = "BACKGROUND_ABOVE_CLOUDS",
        ambientArgb = 0xFF38BDF8L
    ),
    RENDER96_YOSI_WING_CAP(
        id = "r96_yosi_wing",
        label = "Render96 · Wing Cap (Yosi)",
        badge = "YOSI WC",
        summary = "The Yosi Update teased golden sky tower light, crisp clouds & warm SGI highlights.",
        skyboxId = "BACKGROUND_BELOW_CLOUDS",
        ambientArgb = 0xFFFBBF24L
    ),
    RENDER96_YOSI_METAL_CAP(
        id = "r96_yosi_metal",
        label = "Render96 · Metal Cap (Yosi)",
        badge = "YOSI MC",
        summary = "The Yosi Update metallic cavern speculars, deep slate & emerald mineral bounce.",
        skyboxId = "BACKGROUND_GREEN_SKY",
        ambientArgb = 0xFF34D399L
    ),
    RENDER96_YOSI_VANISH_CAP(
        id = "r96_yosi_vanish",
        label = "Render96 · Vanish Cap (Yosi)",
        badge = "YOSI VC",
        summary = "The Yosi Update crystal moat sapphire glow, prism trims & deep shadow contrast.",
        skyboxId = "BACKGROUND_PURPLE_SKY",
        ambientArgb = 0xFFA78BFAL
    );

    companion object {
        fun fromId(id: String?): UpscaleStyle = entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

data class LevelDocument(
    val levelId: String = "LEVEL_CUSTOM_01",
    val areaId: Int = 1,
    val musicSeq: String = "SEQ_LEVEL_GRASS",
    val skyboxId: String = "BACKGROUND_OCEAN_SKY",
    val ambientColorArgb: Long = 0xFF38BDF8,
    val marioSpawn: Vec3Data = Vec3Data(0f, 140f, 0f),
    val marioYaw: Float = 0f,
    val platforms: List<TerrainPlatform> = emptyList(),
    val objects: List<LevelObject> = emptyList(),
    val warps: List<WarpNode> = emptyList(),
    val noSmoothZones: List<NoSmoothZone> = emptyList(),
    val upscaleFactor: Int = 1,
    val textureEnhanceStrength: Float = 0f,
    val edgeSmoothStrength: Float = 0f,
    val upscaleStyleId: String = UpscaleStyle.STANDARD.id
)

data class GeoNode(
    val id: String = newId(),
    val parentId: String? = null,
    val name: String = "root",
    val type: GeoNodeType = GeoNodeType.ANIMATED_PART,
    val drawLayer: DrawLayer = DrawLayer.OPAQUE,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val offsetZ: Float = 0f,
    val scale: Float = 1f,
    val meshShape: MeshShape = MeshShape.CUBE,
    val sizeX: Float = 28f,
    val sizeY: Float = 28f,
    val sizeZ: Float = 28f,
    val colorArgb: Long = 0xFF38BDF8,
    val switchParam: Int = 0,
    val shadowRadius: Int = 60
)

data class Keyframe(
    val frame: Int = 0,
    val rx: Float = 0f,
    val ry: Float = 0f,
    val rz: Float = 0f,
    val tx: Float = 0f,
    val ty: Float = 0f,
    val tz: Float = 0f
)

data class AnimationClip(
    val id: String = newId(),
    val name: String = "anim_idle",
    val flags: Int = AnimFlags.LOOP,
    val animYTransDivisor: Int = 100,
    val startFrame: Int = 0,
    val loopStart: Int = 0,
    val loopEnd: Int = 30,
    val interpolation: InterpMode = InterpMode.SMOOTH,
    val tracks: Map<String, List<Keyframe>> = emptyMap()
) {
    val totalFrames: Int get() = (loopEnd - startFrame).coerceAtLeast(1)
}

data class VoiceSynthParams(
    val waveform: SynthWaveform = SynthWaveform.TRIANGLE,
    val startFreqHz: Float = 380f,
    val endFreqHz: Float = 620f,
    val durationMs: Int = 260,
    val vibratoHz: Float = 7f,
    val vibratoDepth: Float = 18f,
    val attackMs: Int = 18,
    val decayMs: Int = 90,
    val volume: Float = 0.7f
)

data class VoiceSlot(
    val soundConst: String,
    val shortName: String,
    val enabled: Boolean = true,
    val customFileName: String? = null,
    val customAudioBase64: String? = null,
    val synth: VoiceSynthParams = VoiceSynthParams()
) {
    val isCustomImport: Boolean get() = !customAudioBase64.isNullOrEmpty()
    val exportFileName: String
        get() = customFileName ?: "${shortName}.wav"
}

data class VoicePackDocument(
    val presetName: String = "Bright Hero",
    val slots: List<VoiceSlot> = defaultVoiceSlots()
)

data class CharPalette(
    val pants: String = "1D4ED8",
    val shirt: String = "EF4444",
    val gloves: String = "F8FAFC",
    val shoes: String = "78350F",
    val hair: String = "451A03",
    val skin: String = "FDBA74",
    val cap: String = "EF4444"
)

data class CharSelectConfig(
    val modDisplayName: String = "Custom Hero",
    val descriptionLine1: String = "Custom character built in CoopForge.",
    val descriptionLine2: String = "Includes custom model, anims & voices.",
    val author: String = "Modder",
    val deluxeOnly: Boolean = true,
    val baseChar: BaseCharType = BaseCharType.MARIO,
    val uiColorRgb: Long = 0xFF38BDF8,
    val modelGeoSymbol: String = "custom_hero_geo",
    val includeCaps: Boolean = true,
    val includePalette: Boolean = true,
    val iconFileName: String = "custom_hero_icon.png",
    val palette: CharPalette = CharPalette()
)

data class TextureAsset(
    val id: String = newId(),
    val name: String = "emblem_icon",
    val width: Int = 16,
    val height: Int = 16,
    val format: String = "RGBA16",
    val pixelsHex: List<String> = defaultEmblemPixels(),
    val scriptCode: String = DEFAULT_TEXTURE_SCRIPT,
    val noSmoothRects: List<TextureNoSmoothRect> = emptyList()
)

data class MovesetAction(
    val id: String = newId(),
    val name: String = "Air Dash",
    val actionId: String = "ACT_CUSTOM_DASH",
    val triggerButton: String = "Y_BUTTON",
    val forwardVel: Float = 52f,
    val upwardVel: Float = 18f,
    val animRef: String = "",
    val soundRef: String = "CHAR_SOUND_HOOHOO",
    val luaCode: String = ""
)

data class ActorDocument(
    val geoNodes: List<GeoNode> = emptyList(),
    val animations: List<AnimationClip> = emptyList(),
    val activeAnimId: String? = null,
    val voicePack: VoicePackDocument = VoicePackDocument(),
    val charSelect: CharSelectConfig = CharSelectConfig(),
    val textures: List<TextureAsset> = emptyList(),
    val movesets: List<MovesetAction> = emptyList()
)

const val DEFAULT_TEXTURE_SCRIPT =
    "fill #EF4444\ncircle 8 8 6 #F8FAFC\nrect 6 5 1 6 #0F172A\nrect 9 5 1 6 #0F172A\nline 6 5 8 8 #0F172A\nline 9 5 8 8 #0F172A"

fun defaultEmblemPixels(): List<String> {
    val size = 16
    return List(size * size) { idx ->
        val x = idx % size
        val y = idx / size
        val dx = x + 0.5f - 8f
        val dy = y + 0.5f - 8f
        val dist = kotlin.math.sqrt(dx * dx + dy * dy)
        when {
            dist > 6.2f -> "EF4444"
            (x == 6 || x == 9) && y in 5..10 -> "0F172A"
            (x == 7 || x == 8) && y == 7 -> "0F172A"
            else -> "F8FAFC"
        }
    }
}

fun buildMovesetLua(modSym: String, action: MovesetAction): String {
    val safeFn = sanitizeSymbolName(action.name, "custom_move")
    val btnConst = action.triggerButton.ifBlank { "Y_BUTTON" }
    val actConst = action.actionId.uppercase().replace(Regex("[^A-Z0-9_]+"), "_").ifBlank { "ACT_CUSTOM_MOVE" }
    return """-- Move: ${action.name} ($actConst)
local $actConst = allocate_mario_action(ACT_GROUP_AIRBORNE | ACT_FLAG_AIR)

local function act_${safeFn}(m)
    if m.actionTimer == 0 then
        m.forwardVel = ${"%.1f".format(action.forwardVel)}
        m.vel.y = ${"%.1f".format(action.upwardVel)}
        play_character_sound(m, ${action.soundRef})
    end
    common_air_action_step(m, ACT_FREEFALL_LAND, CHAR_ANIM_GENERAL_FALL, AIR_STEP_NONE)
    m.actionTimer = m.actionTimer + 1
    if m.actionTimer > 18 then
        return set_mario_action(m, ACT_FREEFALL, 0)
    end
    return 0
end

hook_mario_action($actConst, act_${safeFn})

hook_event(HOOK_MARIO_UPDATE, function(m)
    if m.playerIndex ~= 0 then return end
    if (m.controller.buttonPressed & $btnConst) ~= 0 and m.action ~= $actConst then
        -- Scope to ${modSym} when using Character Select
        set_mario_action(m, $actConst, 0)
    end
end)"""
}

const val MAX_MOD_PART_BYTES: Long = 35L * 1024L * 1024L

enum class ModFileKind(val label: String, val badge: String) {
    LUA("Lua Script", "LUA"),
    C("C Source", "C"),
    HEADER("Header", "H"),
    TEXT("Text / Docs", "TXT"),
    ASSET("Asset Note", "BIN")
}

data class ModFile(
    val id: String = newId(),
    val path: String = "main.lua",
    val kind: ModFileKind = ModFileKind.LUA,
    val content: String = "",
    val byteSize: Long = 0L,
    val readOnly: Boolean = false
)

data class ModSplitPart(
    val partIndex: Int,
    val totalParts: Int,
    val fileName: String,
    val modName: String,
    val estimatedBytes: Long,
    val summary: String,
    val entryPaths: List<String> = emptyList()
)

data class RomPortReport(
    val sourceFileName: String = "",
    val internalTitle: String = "",
    val gameCode: String = "",
    val region: String = "Unknown",
    val romFormat: String = ".z64",
    val crc1Hex: String = "00000000",
    val crc2Hex: String = "00000000",
    val romSizeBytes: Long = 0L,
    val isExtendedHack: Boolean = false,
    val mio0BlockCount: Int = 0,
    val mio0SampleOffsets: List<String> = emptyList(),
    val scannedObjectCount: Int = 0,
    val scannedWarpCount: Int = 0,
    val estimatedTotalBytes: Long = 0L,
    val maxPartBytes: Long = MAX_MOD_PART_BYTES,
    val splitParts: List<ModSplitPart> = emptyList(),
    val asmWarnings: List<String> = emptyList(),
    val compactHdApplied: Boolean = true,
    val keepSharpEnabled: Boolean = true
) {
    val requiresSplit: Boolean get() = splitParts.size > 1 || estimatedTotalBytes > maxPartBytes
}

data class ModPackDocument(
    val displayName: String = "Custom CoopDX Mod",
    val description: String = "Built in CoopForge Mod Maker.",
    val author: String = "Modder",
    val version: String = "1.0.0",
    val deluxeOnly: Boolean = true,
    val templateId: String = "blank",
    val files: List<ModFile> = emptyList(),
    val attachedLevels: List<LevelDocument> = emptyList(),
    val attachedActors: List<ActorDocument> = emptyList(),
    val attachedActorNames: List<String> = emptyList(),
    val attachedLevelNames: List<String> = emptyList(),
    val romPortReport: RomPortReport? = null,
    val splitParts: List<ModSplitPart> = emptyList()
)

data class StudioProject(
    val id: String = newId(),
    val name: String,
    val symbolName: String,
    val type: ProjectType,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val notes: String = "",
    val level: LevelDocument? = null,
    val actor: ActorDocument? = null,
    val modPack: ModPackDocument? = null
)

fun newId(): String = UUID.randomUUID().toString()

fun sanitizeSymbolName(raw: String, fallback: String = "custom_asset"): String {
    val cleaned = raw.trim().lowercase()
        .replace(Regex("[^a-z0-9_]+"), "_")
        .trim('_')
    if (cleaned.isEmpty()) return fallback
    return if (cleaned.first().isDigit()) "n_$cleaned" else cleaned
}

fun degreesToN64S16(degrees: Float): Int {
    val normalized = ((degrees % 360f) + 360f) % 360f
    val raw = ((normalized / 360f) * 65536f).roundToInt()
    return raw.toShort().toInt()
}

fun formatN64HexAngle(degrees: Float): String {
    val s16 = degreesToN64S16(degrees) and 0xFFFF
    return "0x" + s16.toString(16).uppercase().padStart(4, '0')
}

fun defaultVoiceSlots(): List<VoiceSlot> = SM64_VOICE_SLOTS.mapIndexed { idx, (soundConst, short) ->
    val params = when (soundConst) {
        "CHAR_SOUND_YAHOO", "CHAR_SOUND_YAHOO_WAHA_YIPPEE" -> VoiceSynthParams(SynthWaveform.TRIANGLE, 340f, 820f, 340, 8f, 22f)
        "CHAR_SOUND_HOOHOO" -> VoiceSynthParams(SynthWaveform.SINE, 420f, 680f, 260, 6f, 15f)
        "CHAR_SOUND_PUNCH_YAH", "CHAR_SOUND_PUNCH_HOO", "CHAR_SOUND_PUNCH_WAH" -> VoiceSynthParams(SynthWaveform.SQUARE, 260f, 520f, 170, 5f, 8f, 8, 60, 0.55f)
        "CHAR_SOUND_OOOF", "CHAR_SOUND_UH" -> VoiceSynthParams(SynthWaveform.SAW, 240f, 120f, 220, 4f, 6f, 10, 100, 0.6f)
        "CHAR_SOUND_ON_FIRE" -> VoiceSynthParams(SynthWaveform.SQUARE, 580f, 920f, 400, 18f, 65f, 10, 120, 0.5f)
        "CHAR_SOUND_DYING", "CHAR_SOUND_DROWNING" -> VoiceSynthParams(SynthWaveform.SAW, 420f, 90f, 580, 9f, 24f, 15, 220, 0.6f)
        "CHAR_SOUND_SNORING1" -> VoiceSynthParams(SynthWaveform.NOISE, 140f, 100f, 420, 3f, 8f, 80, 180, 0.3f)
        "CHAR_SOUND_SNORING2" -> VoiceSynthParams(SynthWaveform.TRIANGLE, 190f, 110f, 440, 3f, 10f, 80, 180, 0.35f)
        "CHAR_SOUND_HERE_WE_GO", "CHAR_SOUND_OKEY_DOKEY" -> VoiceSynthParams(SynthWaveform.TRIANGLE, 360f, 760f, 380, 7f, 18f, 15, 140, 0.65f)
        else -> VoiceSynthParams(SynthWaveform.TRIANGLE, 290f + idx * 12f, 440f + idx * 8f, 240, 6f, 14f)
    }
    VoiceSlot(
        soundConst = soundConst,
        shortName = short,
        enabled = idx < 10 || soundConst == "CHAR_SOUND_OKEY_DOKEY" || soundConst == "CHAR_SOUND_HERE_WE_GO" || soundConst.startsWith("CHAR_SOUND_SNORING"),
        synth = params
    )
}

// ---------- JSON Codec (compact & zero-dependency) ----------

object StudioJson {
    fun encodeProject(project: StudioProject): String = JSONObject().apply {
        put("schemaVersion", 1)
        put("id", project.id)
        put("name", project.name)
        put("symbolName", project.symbolName)
        put("type", project.type.name)
        put("createdAt", project.createdAt)
        put("updatedAt", project.updatedAt)
        put("notes", project.notes)
        project.level?.let { put("level", encodeLevel(it)) }
        project.actor?.let { put("actor", encodeActor(it)) }
        project.modPack?.let { put("modPack", encodeModPack(it)) }
    }.toString(2)

    fun decodeProject(raw: String): StudioProject {
        val o = JSONObject(raw)
        val type = runCatching { ProjectType.valueOf(o.getString("type")) }.getOrDefault(ProjectType.LEVEL)
        return StudioProject(
            id = o.optString("id", newId()),
            name = o.optString("name", "Imported Project"),
            symbolName = sanitizeSymbolName(o.optString("symbolName", o.optString("name", "imported_asset"))),
            type = type,
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            notes = o.optString("notes", ""),
            level = o.optJSONObject("level")?.let { decodeLevel(it) },
            actor = o.optJSONObject("actor")?.let { decodeActor(it) },
            modPack = o.optJSONObject("modPack")?.let { decodeModPack(it) }
        )
    }

    fun encodeLevel(d: LevelDocument): JSONObject = JSONObject().apply {
        put("levelId", d.levelId)
        put("areaId", d.areaId)
        put("musicSeq", d.musicSeq)
        put("skyboxId", d.skyboxId)
        put("ambientColorArgb", d.ambientColorArgb)
        put("marioSpawn", JSONObject().apply {
            put("x", d.marioSpawn.x.toDouble())
            put("y", d.marioSpawn.y.toDouble())
            put("z", d.marioSpawn.z.toDouble())
        })
        put("marioYaw", d.marioYaw.toDouble())
        put("platforms", JSONArray().apply {
            d.platforms.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("x", p.x.toDouble())
                    put("y", p.y.toDouble())
                    put("z", p.z.toDouble())
                    put("width", p.width.toDouble())
                    put("height", p.height.toDouble())
                    put("depth", p.depth.toDouble())
                    put("surface", p.surface.name)
                    put("colorArgb", p.colorArgb)
                    put("smoothed", p.smoothed)
                    put("shape", p.shape.name)
                })
            }
        })
        put("objects", JSONArray().apply {
            d.objects.forEach { obj ->
                put(JSONObject().apply {
                    put("id", obj.id)
                    put("name", obj.name)
                    put("modelId", obj.modelId)
                    put("behavior", obj.behavior)
                    put("x", obj.x.toDouble())
                    put("y", obj.y.toDouble())
                    put("z", obj.z.toDouble())
                    put("rx", obj.rx.toDouble())
                    put("ry", obj.ry.toDouble())
                    put("rz", obj.rz.toDouble())
                    put("bhvParams", obj.bhvParams)
                    put("actMask", obj.actMask)
                })
            }
        })
        put("warps", JSONArray().apply {
            d.warps.forEach { w ->
                put(JSONObject().apply {
                    put("id", w.id)
                    put("destLevel", w.destLevel)
                    put("destArea", w.destArea)
                    put("destNode", w.destNode)
                    put("checkpoint", w.checkpoint)
                })
            }
        })
        put("noSmoothZones", JSONArray().apply {
            d.noSmoothZones.forEach { z ->
                put(JSONObject().apply {
                    put("id", z.id)
                    put("name", z.name)
                    put("minX", z.minX.toDouble())
                    put("minY", z.minY.toDouble())
                    put("minZ", z.minZ.toDouble())
                    put("maxX", z.maxX.toDouble())
                    put("maxY", z.maxY.toDouble())
                    put("maxZ", z.maxZ.toDouble())
                    put("enabled", z.enabled)
                    put("protectTexture", z.protectTexture)
                    put("protectGeometry", z.protectGeometry)
                })
            }
        })
        put("upscaleFactor", d.upscaleFactor)
        put("textureEnhanceStrength", d.textureEnhanceStrength.toDouble())
        put("edgeSmoothStrength", d.edgeSmoothStrength.toDouble())
        put("upscaleStyleId", d.upscaleStyleId)
    }

    fun decodeLevel(o: JSONObject): LevelDocument {
        val sp = o.optJSONObject("marioSpawn")
        val platforms = mutableListOf<TerrainPlatform>()
        o.optJSONArray("platforms")?.let { arr ->
            for (i in 0 until arr.length()) {
                val p = arr.getJSONObject(i)
                val surf = runCatching { SurfaceType.valueOf(p.optString("surface", "DEFAULT")) }
                    .getOrDefault(SurfaceType.DEFAULT)
                val shp = runCatching { PlatformShape.valueOf(p.optString("shape", "BOX")) }
                    .getOrDefault(PlatformShape.BOX)
                platforms += TerrainPlatform(
                    id = p.optString("id", newId()),
                    name = p.optString("name", "Platform"),
                    x = p.optDouble("x", 0.0).toFloat(),
                    y = p.optDouble("y", 0.0).toFloat(),
                    z = p.optDouble("z", 0.0).toFloat(),
                    width = p.optDouble("width", 500.0).toFloat(),
                    height = p.optDouble("height", 80.0).toFloat(),
                    depth = p.optDouble("depth", 500.0).toFloat(),
                    surface = surf,
                    colorArgb = p.optLong("colorArgb", surf.defaultColor),
                    smoothed = p.optBoolean("smoothed", false),
                    shape = shp
                )
            }
        }
        val objects = mutableListOf<LevelObject>()
        o.optJSONArray("objects")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                objects += LevelObject(
                    id = obj.optString("id", newId()),
                    name = obj.optString("name", "Object"),
                    modelId = obj.optString("modelId", "MODEL_YELLOW_COIN"),
                    behavior = obj.optString("behavior", "bhvYellowCoin"),
                    x = obj.optDouble("x", 0.0).toFloat(),
                    y = obj.optDouble("y", 100.0).toFloat(),
                    z = obj.optDouble("z", 0.0).toFloat(),
                    rx = obj.optDouble("rx", 0.0).toFloat(),
                    ry = obj.optDouble("ry", 0.0).toFloat(),
                    rz = obj.optDouble("rz", 0.0).toFloat(),
                    bhvParams = obj.optLong("bhvParams", 0L),
                    actMask = obj.optInt("actMask", 0x1F)
                )
            }
        }
        val warps = mutableListOf<WarpNode>()
        o.optJSONArray("warps")?.let { arr ->
            for (i in 0 until arr.length()) {
                val w = arr.getJSONObject(i)
                warps += WarpNode(
                    id = w.optInt("id", 0x0A),
                    destLevel = w.optString("destLevel", "LEVEL_CASTLE"),
                    destArea = w.optInt("destArea", 1),
                    destNode = w.optInt("destNode", 0x0A),
                    checkpoint = w.optBoolean("checkpoint", false)
                )
            }
        }
        val zones = mutableListOf<NoSmoothZone>()
        o.optJSONArray("noSmoothZones")?.let { arr ->
            for (i in 0 until arr.length()) {
                val z = arr.getJSONObject(i)
                zones += NoSmoothZone(
                    id = z.optString("id", newId()),
                    name = z.optString("name", "Keep-Sharp Zone"),
                    minX = z.optDouble("minX", -300.0).toFloat(),
                    minY = z.optDouble("minY", -100.0).toFloat(),
                    minZ = z.optDouble("minZ", -300.0).toFloat(),
                    maxX = z.optDouble("maxX", 300.0).toFloat(),
                    maxY = z.optDouble("maxY", 400.0).toFloat(),
                    maxZ = z.optDouble("maxZ", 300.0).toFloat(),
                    enabled = z.optBoolean("enabled", true),
                    protectTexture = z.optBoolean("protectTexture", true),
                    protectGeometry = z.optBoolean("protectGeometry", true)
                )
            }
        }
        return LevelDocument(
            levelId = o.optString("levelId", "LEVEL_CUSTOM_01"),
            areaId = o.optInt("areaId", 1),
            musicSeq = o.optString("musicSeq", "SEQ_LEVEL_GRASS"),
            skyboxId = o.optString("skyboxId", "BACKGROUND_OCEAN_SKY"),
            ambientColorArgb = o.optLong("ambientColorArgb", 0xFF38BDF8),
            marioSpawn = Vec3Data(
                sp?.optDouble("x", 0.0)?.toFloat() ?: 0f,
                sp?.optDouble("y", 140.0)?.toFloat() ?: 140f,
                sp?.optDouble("z", 0.0)?.toFloat() ?: 0f
            ),
            marioYaw = o.optDouble("marioYaw", 0.0).toFloat(),
            platforms = platforms,
            objects = objects,
            warps = warps,
            noSmoothZones = zones,
            upscaleFactor = o.optInt("upscaleFactor", 1).coerceIn(1, 4),
            textureEnhanceStrength = o.optDouble("textureEnhanceStrength", 0.0).toFloat(),
            edgeSmoothStrength = o.optDouble("edgeSmoothStrength", 0.0).toFloat(),
            upscaleStyleId = o.optString("upscaleStyleId", UpscaleStyle.STANDARD.id)
        )
    }

    fun encodeActor(d: ActorDocument): JSONObject = JSONObject().apply {
        put("activeAnimId", d.activeAnimId ?: JSONObject.NULL)
        put("geoNodes", JSONArray().apply {
            d.geoNodes.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("parentId", n.parentId ?: JSONObject.NULL)
                    put("name", n.name)
                    put("type", n.type.name)
                    put("drawLayer", n.drawLayer.name)
                    put("offsetX", n.offsetX.toDouble())
                    put("offsetY", n.offsetY.toDouble())
                    put("offsetZ", n.offsetZ.toDouble())
                    put("scale", n.scale.toDouble())
                    put("meshShape", n.meshShape.name)
                    put("sizeX", n.sizeX.toDouble())
                    put("sizeY", n.sizeY.toDouble())
                    put("sizeZ", n.sizeZ.toDouble())
                    put("colorArgb", n.colorArgb)
                    put("switchParam", n.switchParam)
                    put("shadowRadius", n.shadowRadius)
                })
            }
        })
        put("animations", JSONArray().apply {
            d.animations.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("flags", a.flags)
                    put("animYTransDivisor", a.animYTransDivisor)
                    put("startFrame", a.startFrame)
                    put("loopStart", a.loopStart)
                    put("loopEnd", a.loopEnd)
                    put("interpolation", a.interpolation.name)
                    put("tracks", JSONObject().apply {
                        a.tracks.forEach { (nodeId, keys) ->
                            put(nodeId, JSONArray().apply {
                                keys.forEach { k ->
                                    put(JSONObject().apply {
                                        put("frame", k.frame)
                                        put("rx", k.rx.toDouble())
                                        put("ry", k.ry.toDouble())
                                        put("rz", k.rz.toDouble())
                                        put("tx", k.tx.toDouble())
                                        put("ty", k.ty.toDouble())
                                        put("tz", k.tz.toDouble())
                                    })
                                }
                            })
                        }
                    })
                })
            }
        })
        put("voicePack", JSONObject().apply {
            put("presetName", d.voicePack.presetName)
            put("slots", JSONArray().apply {
                d.voicePack.slots.forEach { s ->
                    put(JSONObject().apply {
                        put("soundConst", s.soundConst)
                        put("shortName", s.shortName)
                        put("enabled", s.enabled)
                        if (s.customFileName != null) put("customFileName", s.customFileName)
                        if (s.customAudioBase64 != null) put("customAudioBase64", s.customAudioBase64)
                        put("synth", JSONObject().apply {
                            put("waveform", s.synth.waveform.name)
                            put("startFreqHz", s.synth.startFreqHz.toDouble())
                            put("endFreqHz", s.synth.endFreqHz.toDouble())
                            put("durationMs", s.synth.durationMs)
                            put("vibratoHz", s.synth.vibratoHz.toDouble())
                            put("vibratoDepth", s.synth.vibratoDepth.toDouble())
                            put("attackMs", s.synth.attackMs)
                            put("decayMs", s.synth.decayMs)
                            put("volume", s.synth.volume.toDouble())
                        })
                    })
                }
            })
        })
        put("charSelect", JSONObject().apply {
            val c = d.charSelect
            put("modDisplayName", c.modDisplayName)
            put("descriptionLine1", c.descriptionLine1)
            put("descriptionLine2", c.descriptionLine2)
            put("author", c.author)
            put("deluxeOnly", c.deluxeOnly)
            put("baseChar", c.baseChar.name)
            put("uiColorRgb", c.uiColorRgb)
            put("modelGeoSymbol", c.modelGeoSymbol)
            put("includeCaps", c.includeCaps)
            put("includePalette", c.includePalette)
            put("iconFileName", c.iconFileName)
            put("palette", JSONObject().apply {
                put("pants", c.palette.pants)
                put("shirt", c.palette.shirt)
                put("gloves", c.palette.gloves)
                put("shoes", c.palette.shoes)
                put("hair", c.palette.hair)
                put("skin", c.palette.skin)
                put("cap", c.palette.cap)
            })
        })
        put("textures", JSONArray().apply {
            d.textures.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("width", t.width)
                    put("height", t.height)
                    put("format", t.format)
                    put("scriptCode", t.scriptCode)
                    put("pixelsHex", JSONArray(t.pixelsHex))
                    put("noSmoothRects", JSONArray().apply {
                        t.noSmoothRects.forEach { r ->
                            put(JSONObject().apply {
                                put("id", r.id)
                                put("x", r.x)
                                put("y", r.y)
                                put("width", r.width)
                                put("height", r.height)
                                put("label", r.label)
                                put("enabled", r.enabled)
                            })
                        }
                    })
                })
            }
        })
        put("movesets", JSONArray().apply {
            d.movesets.forEach { mv ->
                put(JSONObject().apply {
                    put("id", mv.id)
                    put("name", mv.name)
                    put("actionId", mv.actionId)
                    put("triggerButton", mv.triggerButton)
                    put("forwardVel", mv.forwardVel.toDouble())
                    put("upwardVel", mv.upwardVel.toDouble())
                    put("animRef", mv.animRef)
                    put("soundRef", mv.soundRef)
                    put("luaCode", mv.luaCode)
                })
            }
        })
    }

    fun decodeActor(o: JSONObject): ActorDocument {
        val nodes = mutableListOf<GeoNode>()
        o.optJSONArray("geoNodes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val n = arr.getJSONObject(i)
                val parent = if (n.isNull("parentId")) null else n.optString("parentId", null)
                nodes += GeoNode(
                    id = n.optString("id", newId()),
                    parentId = parent,
                    name = n.optString("name", "node_$i"),
                    type = runCatching { GeoNodeType.valueOf(n.optString("type")) }.getOrDefault(GeoNodeType.ANIMATED_PART),
                    drawLayer = runCatching { DrawLayer.valueOf(n.optString("drawLayer")) }.getOrDefault(DrawLayer.OPAQUE),
                    offsetX = n.optDouble("offsetX", 0.0).toFloat(),
                    offsetY = n.optDouble("offsetY", 0.0).toFloat(),
                    offsetZ = n.optDouble("offsetZ", 0.0).toFloat(),
                    scale = n.optDouble("scale", 1.0).toFloat(),
                    meshShape = runCatching { MeshShape.valueOf(n.optString("meshShape")) }.getOrDefault(MeshShape.CUBE),
                    sizeX = n.optDouble("sizeX", 28.0).toFloat(),
                    sizeY = n.optDouble("sizeY", 28.0).toFloat(),
                    sizeZ = n.optDouble("sizeZ", 28.0).toFloat(),
                    colorArgb = n.optLong("colorArgb", 0xFF38BDF8),
                    switchParam = n.optInt("switchParam", 0),
                    shadowRadius = n.optInt("shadowRadius", 60)
                )
            }
        }
        val anims = mutableListOf<AnimationClip>()
        o.optJSONArray("animations")?.let { arr ->
            for (i in 0 until arr.length()) {
                val a = arr.getJSONObject(i)
                val tracks = mutableMapOf<String, List<Keyframe>>()
                a.optJSONObject("tracks")?.let { tObj ->
                    val it = tObj.keys()
                    while (it.hasNext()) {
                        val key = it.next()
                        val kArr = tObj.getJSONArray(key)
                        val list = mutableListOf<Keyframe>()
                        for (j in 0 until kArr.length()) {
                            val k = kArr.getJSONObject(j)
                            list += Keyframe(
                                frame = k.optInt("frame", 0),
                                rx = k.optDouble("rx", 0.0).toFloat(),
                                ry = k.optDouble("ry", 0.0).toFloat(),
                                rz = k.optDouble("rz", 0.0).toFloat(),
                                tx = k.optDouble("tx", 0.0).toFloat(),
                                ty = k.optDouble("ty", 0.0).toFloat(),
                                tz = k.optDouble("tz", 0.0).toFloat()
                            )
                        }
                        tracks[key] = list.sortedBy { it.frame }
                    }
                }
                anims += AnimationClip(
                    id = a.optString("id", newId()),
                    name = a.optString("name", "anim_$i"),
                    flags = a.optInt("flags", 0),
                    animYTransDivisor = a.optInt("animYTransDivisor", 100),
                    startFrame = a.optInt("startFrame", 0),
                    loopStart = a.optInt("loopStart", 0),
                    loopEnd = a.optInt("loopEnd", 30),
                    interpolation = runCatching { InterpMode.valueOf(a.optString("interpolation")) }.getOrDefault(InterpMode.SMOOTH),
                    tracks = tracks
                )
            }
        }
        val vpObj = o.optJSONObject("voicePack")
        val slots = if (vpObj != null) {
            val sArr = vpObj.optJSONArray("slots")
            val parsed = mutableListOf<VoiceSlot>()
            if (sArr != null) {
                for (i in 0 until sArr.length()) {
                    val s = sArr.getJSONObject(i)
                    val sy = s.optJSONObject("synth")
                    parsed += VoiceSlot(
                        soundConst = s.optString("soundConst"),
                        shortName = s.optString("shortName", "sfx_$i"),
                        enabled = s.optBoolean("enabled", true),
                        customFileName = if (s.has("customFileName")) s.optString("customFileName") else null,
                        customAudioBase64 = if (s.has("customAudioBase64")) s.optString("customAudioBase64") else null,
                        synth = VoiceSynthParams(
                            waveform = runCatching { SynthWaveform.valueOf(sy?.optString("waveform") ?: "TRIANGLE") }.getOrDefault(SynthWaveform.TRIANGLE),
                            startFreqHz = sy?.optDouble("startFreqHz", 360.0)?.toFloat() ?: 360f,
                            endFreqHz = sy?.optDouble("endFreqHz", 580.0)?.toFloat() ?: 580f,
                            durationMs = sy?.optInt("durationMs", 240) ?: 240,
                            vibratoHz = sy?.optDouble("vibratoHz", 6.0)?.toFloat() ?: 6f,
                            vibratoDepth = sy?.optDouble("vibratoDepth", 14.0)?.toFloat() ?: 14f,
                            attackMs = sy?.optInt("attackMs", 15) ?: 15,
                            decayMs = sy?.optInt("decayMs", 90) ?: 90,
                            volume = sy?.optDouble("volume", 0.65)?.toFloat() ?: 0.65f
                        )
                    )
                }
            }
            if (parsed.isEmpty()) defaultVoiceSlots() else parsed
        } else {
            defaultVoiceSlots()
        }
        val csObj = o.optJSONObject("charSelect")
        val palObj = csObj?.optJSONObject("palette")
        val cs = if (csObj != null) {
            CharSelectConfig(
                modDisplayName = csObj.optString("modDisplayName", "Custom Hero"),
                descriptionLine1 = csObj.optString("descriptionLine1", "Custom character built in CoopForge."),
                descriptionLine2 = csObj.optString("descriptionLine2", "Includes model, anims & voices."),
                author = csObj.optString("author", "Modder"),
                deluxeOnly = csObj.optBoolean("deluxeOnly", true),
                baseChar = runCatching { BaseCharType.valueOf(csObj.optString("baseChar")) }.getOrDefault(BaseCharType.MARIO),
                uiColorRgb = csObj.optLong("uiColorRgb", 0xFF38BDF8),
                modelGeoSymbol = csObj.optString("modelGeoSymbol", "custom_hero_geo"),
                includeCaps = csObj.optBoolean("includeCaps", true),
                includePalette = csObj.optBoolean("includePalette", true),
                iconFileName = csObj.optString("iconFileName", "custom_hero_icon.png"),
                palette = CharPalette(
                    pants = palObj?.optString("pants", "1D4ED8") ?: "1D4ED8",
                    shirt = palObj?.optString("shirt", "EF4444") ?: "EF4444",
                    gloves = palObj?.optString("gloves", "F8FAFC") ?: "F8FAFC",
                    shoes = palObj?.optString("shoes", "78350F") ?: "78350F",
                    hair = palObj?.optString("hair", "451A03") ?: "451A03",
                    skin = palObj?.optString("skin", "FDBA74") ?: "FDBA74",
                    cap = palObj?.optString("cap", "EF4444") ?: "EF4444"
                )
            )
        } else {
            CharSelectConfig()
        }
        val textures = mutableListOf<TextureAsset>()
        o.optJSONArray("textures")?.let { arr ->
            for (i in 0 until arr.length()) {
                val t = arr.getJSONObject(i)
                val pArr = t.optJSONArray("pixelsHex")
                val px = if (pArr != null) {
                    List(pArr.length()) { idx -> pArr.optString(idx, "0F172A") }
                } else {
                    defaultEmblemPixels()
                }
                val rects = mutableListOf<TextureNoSmoothRect>()
                t.optJSONArray("noSmoothRects")?.let { rArr ->
                    for (j in 0 until rArr.length()) {
                        val r = rArr.getJSONObject(j)
                        rects += TextureNoSmoothRect(
                            id = r.optString("id", newId()),
                            x = r.optInt("x", 0),
                            y = r.optInt("y", 0),
                            width = r.optInt("width", 4),
                            height = r.optInt("height", 4),
                            label = r.optString("label", "Keep Sharp"),
                            enabled = r.optBoolean("enabled", true)
                        )
                    }
                }
                textures += TextureAsset(
                    id = t.optString("id", newId()),
                    name = t.optString("name", "tex_$i"),
                    width = t.optInt("width", 16).coerceIn(8, 64),
                    height = t.optInt("height", 16).coerceIn(8, 64),
                    format = t.optString("format", "RGBA16"),
                    pixelsHex = px,
                    scriptCode = t.optString("scriptCode", DEFAULT_TEXTURE_SCRIPT),
                    noSmoothRects = rects
                )
            }
        }
        val movesets = mutableListOf<MovesetAction>()
        o.optJSONArray("movesets")?.let { arr ->
            for (i in 0 until arr.length()) {
                val mv = arr.getJSONObject(i)
                movesets += MovesetAction(
                    id = mv.optString("id", newId()),
                    name = mv.optString("name", "Move ${i + 1}"),
                    actionId = mv.optString("actionId", "ACT_CUSTOM_${i + 1}"),
                    triggerButton = mv.optString("triggerButton", "Y_BUTTON"),
                    forwardVel = mv.optDouble("forwardVel", 48.0).toFloat(),
                    upwardVel = mv.optDouble("upwardVel", 16.0).toFloat(),
                    animRef = mv.optString("animRef", ""),
                    soundRef = mv.optString("soundRef", "CHAR_SOUND_HOOHOO"),
                    luaCode = mv.optString("luaCode", "")
                )
            }
        }
        return ActorDocument(
            geoNodes = nodes,
            animations = anims,
            activeAnimId = if (o.isNull("activeAnimId")) anims.firstOrNull()?.id else o.optString("activeAnimId", anims.firstOrNull()?.id),
            voicePack = VoicePackDocument(vpObj?.optString("presetName", "Bright Hero") ?: "Bright Hero", slots),
            charSelect = cs,
            textures = textures,
            movesets = movesets
        )
    }

    private fun encodeSplitParts(parts: List<ModSplitPart>): JSONArray = JSONArray().apply {
        parts.forEach { pt ->
            put(JSONObject().apply {
                put("partIndex", pt.partIndex)
                put("totalParts", pt.totalParts)
                put("fileName", pt.fileName)
                put("modName", pt.modName)
                put("estimatedBytes", pt.estimatedBytes)
                put("summary", pt.summary)
                put("entryPaths", JSONArray(pt.entryPaths))
            })
        }
    }

    private fun decodeSplitParts(arr: JSONArray?): List<ModSplitPart> {
        if (arr == null) return emptyList()
        val out = mutableListOf<ModSplitPart>()
        for (i in 0 until arr.length()) {
            val pt = arr.getJSONObject(i)
            val entries = mutableListOf<String>()
            pt.optJSONArray("entryPaths")?.let { eArr ->
                for (j in 0 until eArr.length()) entries += eArr.optString(j)
            }
            out += ModSplitPart(
                partIndex = pt.optInt("partIndex", i + 1),
                totalParts = pt.optInt("totalParts", arr.length()),
                fileName = pt.optString("fileName", "mod_part${i + 1}.zip"),
                modName = pt.optString("modName", "Part ${i + 1}"),
                estimatedBytes = pt.optLong("estimatedBytes", 0L),
                summary = pt.optString("summary", ""),
                entryPaths = entries
            )
        }
        return out
    }

    fun encodeModPack(m: ModPackDocument): JSONObject = JSONObject().apply {
        put("displayName", m.displayName)
        put("description", m.description)
        put("author", m.author)
        put("version", m.version)
        put("deluxeOnly", m.deluxeOnly)
        put("templateId", m.templateId)
        put("files", JSONArray().apply {
            m.files.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("path", f.path)
                    put("kind", f.kind.name)
                    put("content", f.content)
                    put("byteSize", f.byteSize)
                    put("readOnly", f.readOnly)
                })
            }
        })
        put("attachedLevels", JSONArray().apply { m.attachedLevels.forEach { put(encodeLevel(it)) } })
        put("attachedActors", JSONArray().apply { m.attachedActors.forEach { put(encodeActor(it)) } })
        put("attachedLevelNames", JSONArray(m.attachedLevelNames))
        put("attachedActorNames", JSONArray(m.attachedActorNames))
        put("splitParts", encodeSplitParts(m.splitParts))
        m.romPortReport?.let { r ->
            put("romPortReport", JSONObject().apply {
                put("sourceFileName", r.sourceFileName)
                put("internalTitle", r.internalTitle)
                put("gameCode", r.gameCode)
                put("region", r.region)
                put("romFormat", r.romFormat)
                put("crc1Hex", r.crc1Hex)
                put("crc2Hex", r.crc2Hex)
                put("romSizeBytes", r.romSizeBytes)
                put("isExtendedHack", r.isExtendedHack)
                put("mio0BlockCount", r.mio0BlockCount)
                put("mio0SampleOffsets", JSONArray(r.mio0SampleOffsets))
                put("scannedObjectCount", r.scannedObjectCount)
                put("scannedWarpCount", r.scannedWarpCount)
                put("estimatedTotalBytes", r.estimatedTotalBytes)
                put("maxPartBytes", r.maxPartBytes)
                put("splitParts", encodeSplitParts(r.splitParts))
                put("asmWarnings", JSONArray(r.asmWarnings))
                put("compactHdApplied", r.compactHdApplied)
                put("keepSharpEnabled", r.keepSharpEnabled)
            })
        }
    }

    fun decodeModPack(o: JSONObject): ModPackDocument {
        val files = mutableListOf<ModFile>()
        o.optJSONArray("files")?.let { arr ->
            for (i in 0 until arr.length()) {
                val f = arr.getJSONObject(i)
                val kind = runCatching { ModFileKind.valueOf(f.optString("kind", "LUA")) }.getOrDefault(ModFileKind.LUA)
                files += ModFile(
                    id = f.optString("id", newId()),
                    path = f.optString("path", "file_$i.lua"),
                    kind = kind,
                    content = f.optString("content", ""),
                    byteSize = f.optLong("byteSize", 0L),
                    readOnly = f.optBoolean("readOnly", false)
                )
            }
        }
        val levels = mutableListOf<LevelDocument>()
        o.optJSONArray("attachedLevels")?.let { arr ->
            for (i in 0 until arr.length()) levels += decodeLevel(arr.getJSONObject(i))
        }
        val actors = mutableListOf<ActorDocument>()
        o.optJSONArray("attachedActors")?.let { arr ->
            for (i in 0 until arr.length()) actors += decodeActor(arr.getJSONObject(i))
        }
        val levelNames = mutableListOf<String>()
        o.optJSONArray("attachedLevelNames")?.let { arr ->
            for (i in 0 until arr.length()) levelNames += arr.optString(i)
        }
        val actorNames = mutableListOf<String>()
        o.optJSONArray("attachedActorNames")?.let { arr ->
            for (i in 0 until arr.length()) actorNames += arr.optString(i)
        }
        val report = o.optJSONObject("romPortReport")?.let { r ->
            val offsets = mutableListOf<String>()
            r.optJSONArray("mio0SampleOffsets")?.let { arr ->
                for (i in 0 until arr.length()) offsets += arr.optString(i)
            }
            val warns = mutableListOf<String>()
            r.optJSONArray("asmWarnings")?.let { arr ->
                for (i in 0 until arr.length()) warns += arr.optString(i)
            }
            RomPortReport(
                sourceFileName = r.optString("sourceFileName", ""),
                internalTitle = r.optString("internalTitle", ""),
                gameCode = r.optString("gameCode", ""),
                region = r.optString("region", "Unknown"),
                romFormat = r.optString("romFormat", ".z64"),
                crc1Hex = r.optString("crc1Hex", "00000000"),
                crc2Hex = r.optString("crc2Hex", "00000000"),
                romSizeBytes = r.optLong("romSizeBytes", 0L),
                isExtendedHack = r.optBoolean("isExtendedHack", false),
                mio0BlockCount = r.optInt("mio0BlockCount", 0),
                mio0SampleOffsets = offsets,
                scannedObjectCount = r.optInt("scannedObjectCount", 0),
                scannedWarpCount = r.optInt("scannedWarpCount", 0),
                estimatedTotalBytes = r.optLong("estimatedTotalBytes", 0L),
                maxPartBytes = r.optLong("maxPartBytes", MAX_MOD_PART_BYTES),
                splitParts = decodeSplitParts(r.optJSONArray("splitParts")),
                asmWarnings = warns,
                compactHdApplied = r.optBoolean("compactHdApplied", true),
                keepSharpEnabled = r.optBoolean("keepSharpEnabled", true)
            )
        }
        return ModPackDocument(
            displayName = o.optString("displayName", "Custom CoopDX Mod"),
            description = o.optString("description", "Built in CoopForge Mod Maker."),
            author = o.optString("author", "Modder"),
            version = o.optString("version", "1.0.0"),
            deluxeOnly = o.optBoolean("deluxeOnly", true),
            templateId = o.optString("templateId", "blank"),
            files = files,
            attachedLevels = levels,
            attachedActors = actors,
            attachedLevelNames = levelNames,
            attachedActorNames = actorNames,
            romPortReport = report,
            splitParts = decodeSplitParts(o.optJSONArray("splitParts"))
        )
    }
}
