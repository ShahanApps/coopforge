package com.example.ai

import android.content.Context
import android.util.Log
import com.example.codec.Sm64CoopDxLuaDocs
import com.example.data.AnimationClip
import com.example.data.GeoNode
import com.example.data.Keyframe
import com.example.data.LevelObject
import com.example.data.SurfaceType
import com.example.data.TerrainPlatform
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiModdingRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class GeneratedLevelPatch(
    val summary: String,
    val platforms: List<TerrainPlatform>,
    val objects: List<LevelObject>
)

data class GeneratedAnimPatch(
    val summary: String,
    val clipName: String,
    val loopEnd: Int,
    val keyframesByBoneName: Map<String, List<Keyframe>>
)

data class GeneratedTexturePatch(
    val summary: String,
    val textureName: String,
    val scriptCode: String
)

data class GeneratedMovesetPatch(
    val summary: String,
    val moveName: String,
    val actionId: String,
    val triggerButton: String,
    val forwardVel: Float,
    val upwardVel: Float,
    val soundRef: String,
    val luaCode: String
)

data class GeneratedLuaScriptPatch(
    val fileName: String,
    val summary: String,
    val luaCode: String
)

class GeminiModdingRepository(private val appContext: Context? = null) {
    private fun resolveFirebaseAi() = if (appContext != null) {
        val app = ensureFirebaseInitialized(appContext)
            ?: throw IllegalStateException(
                "Firebase configuration is missing from this APK build (google-services.json resources not found). " +
                    "Rebuild and reinstall the updated APK from AI Studio to use Gemini."
            )
        configureAppCheck(appContext, null)
        Firebase.ai(app = app)
    } else {
        Firebase.ai
    }
    private val systemText = content {
        text(
            "You are an expert sm64coopdx modding engineer. Keep responses concise, accurate, " +
                "and focused on Super Mario 64 level scripts, geo layouts, skeletal animations, " +
                "Character Select ([CS]) Lua APIs (_G.charSelect.character_add, VOICETABLE), " +
                "N64 Fast64 conventions, and the official sm64coopdx Lua API below.\n" +
                Sm64CoopDxLuaDocs.GEMINI_SYSTEM_REFERENCE
        )
    }

    private val levelPatchSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "One-line summary of the generated layout"),
            "platforms" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "x" to Schema.integer(),
                        "y" to Schema.integer(),
                        "z" to Schema.integer(),
                        "width" to Schema.integer(),
                        "height" to Schema.integer(),
                        "depth" to Schema.integer(),
                        "surface" to Schema.enumeration(listOf("DEFAULT", "GRASS", "SLIPPERY", "BURNING", "WATER", "SAND"))
                    )
                )
            ),
            "objects" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "modelId" to Schema.string(),
                        "behavior" to Schema.string(),
                        "x" to Schema.integer(),
                        "y" to Schema.integer(),
                        "z" to Schema.integer()
                    )
                )
            )
        )
    )

    private val animPatchSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(),
            "clipName" to Schema.string(description = "C-safe snake_case name starting with anim_"),
            "loopEnd" to Schema.integer(description = "Frame count between 12 and 90"),
            "tracks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "boneName" to Schema.string(),
                        "keys" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "frame" to Schema.integer(),
                                    "rx" to Schema.double(),
                                    "ry" to Schema.double(),
                                    "rz" to Schema.double(),
                                    "ty" to Schema.double()
                                )
                            )
                        )
                    )
                )
            )
        )
    )

    private fun chatModel(name: String, level: ThinkingLevel): GenerativeModel =
        resolveFirebaseAi().generativeModel(
            modelName = name,
            systemInstruction = systemText,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun jsonModel(name: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        resolveFirebaseAi().generativeModel(
            modelName = name,
            systemInstruction = systemText,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val texturePatchSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "One-line description of the pixel texture"),
            "textureName" to Schema.string(description = "snake_case file name without extension"),
            "scriptCode" to Schema.string(
                description = "CoopForge Texture DSL using ONLY newline-separated commands: fill #HEX, rect x y w h #HEX, circle cx cy r #HEX, pixel x y #HEX, line x0 y0 x1 y1 #HEX, checker size #HEX1 #HEX2, vgrad #TOP #BOTTOM, hgrad #LEFT #RIGHT"
            )
        )
    )

    private val movesetPatchSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "One-line summary of the custom moveset action"),
            "moveName" to Schema.string(description = "Short human-readable move name"),
            "actionId" to Schema.string(description = "UPPER_SNAKE_CASE starting with ACT_"),
            "triggerButton" to Schema.enumeration(listOf("Y_BUTTON", "X_BUTTON", "B_BUTTON", "Z_TRIG", "L_TRIG", "A_BUTTON")),
            "forwardVel" to Schema.double(),
            "upwardVel" to Schema.double(),
            "soundRef" to Schema.enumeration(
                listOf("CHAR_SOUND_HOOHOO", "CHAR_SOUND_YAHOO", "CHAR_SOUND_PUNCH_HOO", "CHAR_SOUND_PUNCH_YAH", "CHAR_SOUND_WAH2", "CHAR_SOUND_OKEY_DOKEY")
            ),
            "luaCode" to Schema.string(
                description = "Complete sm64coopdx Lua script using allocate_mario_action, hook_mario_action, mario_set_forward_vel, set_mario_animation(m, MARIO_ANIM_*), common_air_action_step(..., AIR_STEP_CHECK_LEDGE_GRAB), and hook_event(HOOK_MARIO_UPDATE, ...)"
            )
        )
    )

    private val primaryChat by lazy { chatModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackChat by lazy { chatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val primaryLevel by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, levelPatchSchema) }
    private val fallbackLevel by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, levelPatchSchema) }

    private val primaryAnim by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, animPatchSchema) }
    private val fallbackAnim by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, animPatchSchema) }

    private val primaryTexture by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, texturePatchSchema) }
    private val fallbackTexture by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, texturePatchSchema) }

    private val luaScriptPatchSchema = Schema.obj(
        properties = mapOf(
            "fileName" to Schema.string(description = "Relative Lua file name ending in .lua, e.g. custom_hud.lua"),
            "summary" to Schema.string(description = "One-line summary of what this script does"),
            "luaCode" to Schema.string(description = "Complete sm64coopdx Lua script with balanced end keywords")
        )
    )

    private val primaryMoveset by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, movesetPatchSchema) }
    private val fallbackMoveset by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, movesetPatchSchema) }

    private val primaryLuaScript by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, luaScriptPatchSchema) }
    private val fallbackLuaScript by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, luaScriptPatchSchema) }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamAnswer(prompt: String, onDelta: (String) -> Unit): String =
        runWithFallback(primaryChat, fallbackChat) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val d = chunk.text
                if (!d.isNullOrEmpty()) {
                    sb.append(d)
                    onDelta(sb.toString())
                }
            }
            sb.toString()
        }

    suspend fun generateLevelLayout(description: String): GeneratedLevelPatch {
        val rawJson = runWithFallback(primaryLevel, fallbackLevel) { model ->
            val prompt = "Design a compact SM64 stage matching: \"$description\". " +
                "Keep coordinates between -1200 and 1200, Y between -100 and 800. " +
                "Create 2-5 platforms and 4-10 SM64 objects (e.g. MODEL_YELLOW_COIN/bhvYellowCoin, MODEL_STAR/bhvStar, MODEL_GOOMBA/bhvGoomba, MODEL_EXCLAMATION_BOX/bhvExclamationBox)."
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val o = JSONObject(rawJson)
        val platforms = mutableListOf<TerrainPlatform>()
        o.optJSONArray("platforms")?.let { arr ->
            for (i in 0 until arr.length()) {
                val p = arr.getJSONObject(i)
                val surf = runCatching { SurfaceType.valueOf(p.optString("surface", "DEFAULT")) }
                    .getOrDefault(SurfaceType.DEFAULT)
                platforms += TerrainPlatform(
                    name = p.optString("name", "Platform ${i + 1}"),
                    x = p.optInt("x", 0).toFloat(),
                    y = p.optInt("y", 0).toFloat(),
                    z = p.optInt("z", 0).toFloat(),
                    width = p.optInt("width", 460).coerceIn(160, 1400).toFloat(),
                    height = p.optInt("height", 70).coerceIn(30, 300).toFloat(),
                    depth = p.optInt("depth", 460).coerceIn(160, 1400).toFloat(),
                    surface = surf,
                    colorArgb = surf.defaultColor
                )
            }
        }
        val objs = mutableListOf<LevelObject>()
        o.optJSONArray("objects")?.let { arr ->
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                objs += LevelObject(
                    name = item.optString("name", "Obj ${i + 1}"),
                    modelId = item.optString("modelId", "MODEL_YELLOW_COIN"),
                    behavior = item.optString("behavior", "bhvYellowCoin"),
                    x = item.optInt("x", 0).toFloat(),
                    y = item.optInt("y", 120).toFloat(),
                    z = item.optInt("z", 0).toFloat()
                )
            }
        }
        return GeneratedLevelPatch(
            summary = o.optString("summary", "Generated SM64 layout"),
            platforms = platforms,
            objects = objs
        )
    }

    suspend fun generateAnimation(description: String, bones: List<GeoNode>): GeneratedAnimPatch {
        val boneNames = bones.joinToString(", ") { it.name }
        val rawJson = runWithFallback(primaryAnim, fallbackAnim) { model ->
            val prompt = "Create an SM64 skeletal keyframe animation for: \"$description\". " +
                "Available bone names: [$boneNames]. Angles rx/ry/rz are in degrees (-180..180), ty is vertical offset (-40..80). " +
                "Include 3 to 5 keyframes per active bone ending smoothly at loopEnd."
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val o = JSONObject(rawJson)
        val map = mutableMapOf<String, List<Keyframe>>()
        o.optJSONArray("tracks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val t = arr.getJSONObject(i)
                val bName = t.optString("boneName")
                val keys = mutableListOf<Keyframe>()
                t.optJSONArray("keys")?.let { kArr ->
                    for (j in 0 until kArr.length()) {
                        val k = kArr.getJSONObject(j)
                        keys += Keyframe(
                            frame = k.optInt("frame", 0).coerceIn(0, 120),
                            rx = k.optDouble("rx", 0.0).toFloat(),
                            ry = k.optDouble("ry", 0.0).toFloat(),
                            rz = k.optDouble("rz", 0.0).toFloat(),
                            ty = k.optDouble("ty", 0.0).toFloat()
                        )
                    }
                }
                if (keys.isNotEmpty()) map[bName] = keys.sortedBy { it.frame }
            }
        }
        return GeneratedAnimPatch(
            summary = o.optString("summary", "Generated animation"),
            clipName = o.optString("clipName", "anim_ai_motion"),
            loopEnd = o.optInt("loopEnd", 32).coerceIn(12, 90),
            keyframesByBoneName = map
        )
    }

    fun patchToClip(patch: GeneratedAnimPatch, bones: List<GeoNode>): AnimationClip {
        val tracks = mutableMapOf<String, List<Keyframe>>()
        patch.keyframesByBoneName.forEach { (bName, keys) ->
            val match = bones.firstOrNull { it.name.equals(bName, ignoreCase = true) }
                ?: bones.firstOrNull { it.name.contains(bName, ignoreCase = true) }
            if (match != null) {
                tracks[match.id] = keys.sortedBy { it.frame }
            }
        }
        return AnimationClip(
            name = com.example.data.sanitizeSymbolName(patch.clipName, "anim_ai"),
            loopEnd = patch.loopEnd,
            tracks = tracks
        )
    }

    suspend fun generateTextureScript(description: String, size: Int = 16): GeneratedTexturePatch {
        val rawJson = runWithFallback(primaryTexture, fallbackTexture) { model ->
            val prompt = "Design a crisp ${size}x${size} pixel-art SM64 character emblem/texture for: \"$description\". " +
                "Coordinates range from 0 to ${size - 1}. Output ONLY valid CoopForge Texture DSL commands " +
                "(fill #RRGGBB, rect x y w h #RRGGBB, circle cx cy r #RRGGBB, pixel x y #RRGGBB, line x0 y0 x1 y1 #RRGGBB, " +
                "checker size #C1 #C2, vgrad #TOP #BOT, hgrad #LEFT #RIGHT), one command per line. Use vibrant N64-style contrast."
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val o = JSONObject(rawJson)
        return GeneratedTexturePatch(
            summary = o.optString("summary", "Generated texture script"),
            textureName = com.example.data.sanitizeSymbolName(o.optString("textureName", "custom_tex"), "custom_tex"),
            scriptCode = o.optString("scriptCode", "fill #38BDF8\ncircle 8 8 5 #F8FAFC")
        )
    }

    suspend fun generateMovesetAction(description: String, modSym: String, animNames: List<String>): GeneratedMovesetPatch {
        val animHint = if (animNames.isEmpty()) "none" else animNames.joinToString(", ")
        val rawJson = runWithFallback(primaryMoveset, fallbackMoveset) { model ->
            val prompt = "Write a custom sm64coopdx Lua moveset action for character '$modSym' matching: \"$description\". " +
                "Available animation clip names: [$animHint]. " +
                "Follow official sm64coopdx API strictly: allocate_mario_action(ACT_GROUP_* | ACT_FLAG_*), " +
                "hook_mario_action, mario_set_forward_vel(m, speed), set_mario_animation(m, MARIO_ANIM_*), " +
                "common_air_action_step(m, landAction, MARIO_ANIM_*, AIR_STEP_CHECK_LEDGE_GRAB), " +
                "play_character_sound(m, CHAR_SOUND_*), and hook_event(HOOK_MARIO_UPDATE, function(m) ... end) " +
                "guarded with `if m.playerIndex ~= 0 then return end`. " +
                "Include main.lua headers (-- name:, -- description:, -- category: moveset, -- incompatible: moveset). " +
                "Keep velocities sensible (forwardVel 0..90, upwardVel -80..80) and Lua syntax strictly balanced with 'end'."
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val o = JSONObject(rawJson)
        val rawAct = o.optString("actionId", "ACT_CUSTOM_MOVE").uppercase().replace(Regex("[^A-Z0-9_]+"), "_")
        return GeneratedMovesetPatch(
            summary = o.optString("summary", "Generated moveset action"),
            moveName = o.optString("moveName", "Custom Move"),
            actionId = if (rawAct.startsWith("ACT_")) rawAct else "ACT_$rawAct",
            triggerButton = o.optString("triggerButton", "Y_BUTTON"),
            forwardVel = o.optDouble("forwardVel", 48.0).toFloat().coerceIn(0f, 120f),
            upwardVel = o.optDouble("upwardVel", 16.0).toFloat().coerceIn(-100f, 100f),
            soundRef = o.optString("soundRef", "CHAR_SOUND_HOOHOO"),
            luaCode = o.optString("luaCode", "")
        )
    }

    suspend fun generateLuaScript(description: String, modSym: String, existingFiles: List<String>): GeneratedLuaScriptPatch {
        val fileHint = if (existingFiles.isEmpty()) "none" else existingFiles.take(8).joinToString(", ")
        val rawJson = runWithFallback(primaryLuaScript, fallbackLuaScript) { model ->
            val prompt = "Create a beginner-friendly, doc-accurate sm64coopdx Lua script for mod '$modSym' matching: \"$description\". " +
                "Existing mod files: [$fileHint]. " +
                "Include valid main.lua header tags (-- name:, -- description:, -- category:, optional -- incompatible: / -- pausable:). " +
                "Use ONLY real sm64coopdx APIs from the official reference: exact hook callback params " +
                "(e.g. HOOK_ON_INTERACT(m, o, interactType, interactValue), HOOK_ON_LEVEL_INIT(type, levelNum, areaIdx, nodeId, arg), " +
                "HOOK_ALLOW_INTERACT(m, o, interactType)->bool, HOOK_ON_CHAT_MESSAGE(m, message)->bool), " +
                "gPlayerSyncTable[m.playerIndex] for per-player state, gGlobalSyncTable for shared state, " +
                "mario_set_forward_vel, MARIO_ANIM_*, mod_storage_*, hook_mod_menu_*, network_send/HOOK_ON_PACKET_RECEIVE, " +
                "and djui_hud_set_resolution(RESOLUTION_N64). Ensure every function/if/for/while has a matching 'end'."
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val o = JSONObject(rawJson)
        val rawName = o.optString("fileName", "custom_script.lua").trim().replace('\\', '/').substringAfterLast('/')
        val cleanName = if (rawName.endsWith(".lua")) rawName else "${rawName.substringBeforeLast('.')}.lua"
        return GeneratedLuaScriptPatch(
            fileName = cleanName.ifBlank { "custom_script.lua" },
            summary = o.optString("summary", "Generated sm64coopdx Lua script"),
            luaCode = o.optString("luaCode", "-- Generated script\nhook_event(HOOK_ON_MODS_LOADED, function()\n    djui_chat_message_create(\"Loaded!\")\nend)\n")
        )
    }
}
