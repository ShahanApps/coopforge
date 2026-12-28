package com.example.codec

/**
 * Curated API reference compiled from the official coop-deluxe/sm64coopdx Lua docs:
 * - docs/lua/lua.md
 * - docs/lua/guides/hooks.md
 * - docs/lua/constants.md
 * - docs/lua/globals.md
 * - docs/lua/functions.md
 */
object Sm64CoopDxLuaDocs {
    data class HookSpec(
        val id: String,
        val shortLabel: String,
        val signature: String,
        val params: String,
        val returnNote: String?,
        val description: String
    )

    val HOOK_SPECS: List<HookSpec> = listOf(
        HookSpec(
            id = "HOOK_ON_MODS_LOADED",
            shortLabel = "MODS_LOADED",
            signature = "function()",
            params = "",
            returnNote = null,
            description = "Called once after all mods finish loading"
        ),
        HookSpec(
            id = "HOOK_UPDATE",
            shortLabel = "UPDATE",
            signature = "function()",
            params = "",
            returnNote = null,
            description = "Called once per global frame"
        ),
        HookSpec(
            id = "HOOK_MARIO_UPDATE",
            shortLabel = "MARIO_UPDATE",
            signature = "function(m)",
            params = "m",
            returnNote = null,
            description = "Called once per player, per frame at end of Mario update"
        ),
        HookSpec(
            id = "HOOK_BEFORE_MARIO_UPDATE",
            shortLabel = "BEFORE_MARIO",
            signature = "function(m)",
            params = "m",
            returnNote = null,
            description = "Called before Mario physics and controller input processing"
        ),
        HookSpec(
            id = "HOOK_ON_HUD_RENDER",
            shortLabel = "HUD_RENDER",
            signature = "function()",
            params = "",
            returnNote = null,
            description = "Called each frame for djui_hud_* 2D rendering"
        ),
        HookSpec(
            id = "HOOK_ON_LEVEL_INIT",
            shortLabel = "LEVEL_INIT",
            signature = "function(type, levelNum, areaIdx, nodeId, arg)",
            params = "type, levelNum, areaIdx, nodeId, arg",
            returnNote = null,
            description = "Called when a level or area finishes initializing"
        ),
        HookSpec(
            id = "HOOK_ON_WARP",
            shortLabel = "ON_WARP",
            signature = "function(type, levelNum, areaIdx, nodeId, arg)",
            params = "type, levelNum, areaIdx, nodeId, arg",
            returnNote = null,
            description = "Called when the local player warps"
        ),
        HookSpec(
            id = "HOOK_ON_OBJECT_LOAD",
            shortLabel = "OBJECT_LOAD",
            signature = "function(o)",
            params = "o",
            returnNote = null,
            description = "Called whenever an object spawns into the level"
        ),
        HookSpec(
            id = "HOOK_ON_INTERACT",
            shortLabel = "INTERACT",
            signature = "function(m, o, interactType, interactValue)",
            params = "m, o, interactType, interactValue",
            returnNote = null,
            description = "Called after Mario interacts with an object"
        ),
        HookSpec(
            id = "HOOK_ALLOW_INTERACT",
            shortLabel = "ALLOW_INTERACT",
            signature = "function(m, o, interactType)",
            params = "m, o, interactType",
            returnNote = "Return true to allow interaction, false to block it",
            description = "Called before Mario interacts with an object"
        ),
        HookSpec(
            id = "HOOK_ON_SET_MARIO_ACTION",
            shortLabel = "SET_ACTION",
            signature = "function(m)",
            params = "m",
            returnNote = null,
            description = "Called whenever a player's Mario action changes"
        ),
        HookSpec(
            id = "HOOK_ON_CHAT_MESSAGE",
            shortLabel = "CHAT_MSG",
            signature = "function(m, message)",
            params = "m, message",
            returnNote = "Return false to suppress the chat message, true to allow it",
            description = "Called when any player sends a chat message"
        ),
        HookSpec(
            id = "HOOK_ON_PLAYER_CONNECTED",
            shortLabel = "PLAYER_JOIN",
            signature = "function(m)",
            params = "m",
            returnNote = null,
            description = "Called when a player joins the lobby"
        ),
        HookSpec(
            id = "HOOK_ON_PLAYER_DISCONNECTED",
            shortLabel = "PLAYER_LEAVE",
            signature = "function(m)",
            params = "m",
            returnNote = null,
            description = "Called when a player leaves the lobby"
        ),
        HookSpec(
            id = "HOOK_ALLOW_PVP_ATTACK",
            shortLabel = "ALLOW_PVP",
            signature = "function(attacker, victim, interaction)",
            params = "attacker, victim, interaction",
            returnNote = "Return true to allow PvP attack, false to cancel it",
            description = "Called when one player attacks another"
        ),
        HookSpec(
            id = "HOOK_ON_PACKET_RECEIVE",
            shortLabel = "PACKET_RECV",
            signature = "function(dataTable)",
            params = "dataTable",
            returnNote = null,
            description = "Called when a custom table arrives from network_send()"
        )
    )

    private val hookMap: Map<String, HookSpec> = HOOK_SPECS.associateBy { it.id }

    fun findHook(id: String): HookSpec? = hookMap[id]

    fun buildHookSignatureHint(hookIds: Collection<String>): String =
        hookIds.mapNotNull { id ->
            hookMap[id]?.let { spec ->
                val ret = spec.returnNote?.let { " ($it)" }.orEmpty()
                "${spec.id}: ${spec.signature}$ret"
            }
        }.joinToString("; ")

    /**
     * Token-efficient grounding reference injected into Gemini system instructions
     * and Lua script / moveset generation prompts.
     */
    const val GEMINI_SYSTEM_REFERENCE: String = """
OFFICIAL sm64coopdx LUA API REFERENCE (follow strictly; do NOT invent APIs):

1. main.lua metadata headers (top lines):
-- name: <Display Name>
-- description: <Short summary>
-- category: <gamemode|moveset|enhancement|cs>
-- incompatible: <space-separated tags if conflicting, e.g. moveset or gamemode>
-- pausable: <true|false>

2. Core Globals & Networking:
- gMarioStates[0..MAX_PLAYERS-1] (gMarioStates[0] is always the local player).
  Fields: m.playerIndex, m.action, m.actionTimer, m.pos ({x,y,z}), m.vel ({x,y,z}), m.forwardVel, m.health (max 0x880), m.controller.buttonDown, m.controller.buttonPressed.
- gNetworkPlayers[i] (network metadata for player i). Use network_player_set_description(np, value, r, g, b, a).
- gGlobalSyncTable.<field>: shared world/gamemode state synced automatically across clients.
- gPlayerSyncTable[m.playerIndex].<field>: per-player synced state (use this instead of putting player data in gGlobalSyncTable!).
- hook_on_sync_table_change(syncTable, field, tag, function(tag, oldVal, newVal) ... end)
- network_is_server() -> bool
- network_send(reliable, dataTable) and network_send_to(targetPlayerIndex, reliable, dataTable) (handle in HOOK_ON_PACKET_RECEIVE(dataTable)).

3. Exact Hook Signatures (register with hook_event(HOOK_*, fn)):
- HOOK_ON_MODS_LOADED: function()
- HOOK_UPDATE: function()
- HOOK_MARIO_UPDATE: function(m)
- HOOK_BEFORE_MARIO_UPDATE: function(m)
- HOOK_ON_HUD_RENDER: function()
- HOOK_ON_LEVEL_INIT: function(type, levelNum, areaIdx, nodeId, arg)
- HOOK_ON_WARP: function(type, levelNum, areaIdx, nodeId, arg)
- HOOK_ON_OBJECT_LOAD: function(o)
- HOOK_ON_INTERACT: function(m, o, interactType, interactValue)
- HOOK_ALLOW_INTERACT: function(m, o, interactType) -> bool (true allows, false blocks)
- HOOK_ON_SET_MARIO_ACTION: function(m)
- HOOK_ON_CHAT_MESSAGE: function(m, message) -> bool (false hides message, true allows)
- HOOK_ON_PLAYER_CONNECTED: function(m)
- HOOK_ON_PLAYER_DISCONNECTED: function(m)
- HOOK_ALLOW_PVP_ATTACK: function(attacker, victim, interaction) -> bool
- HOOK_ON_PACKET_RECEIVE: function(dataTable)

4. Custom Movesets & Physics:
- local ACT_CUSTOM = allocate_mario_action(ACT_GROUP_AIRBORNE | ACT_FLAG_AIR)
- hook_mario_action(ACT_CUSTOM, function(m) ... return 0 end)
- set_mario_action(m, action, actionArg)
- mario_set_forward_vel(m, speed)
- set_mario_animation(m, animID) (use MARIO_ANIM_*, e.g. MARIO_ANIM_GENERAL_FALL, MARIO_ANIM_FORWARD_FLIP, MARIO_ANIM_SINGLE_JUMP)
- common_air_action_step(m, landAction, anim, stepFlags) -> AirStepResult (e.g. AIR_STEP_CHECK_LEDGE_GRAB, AIR_STEP_LANDED, AIR_STEP_HIT_WALL)
- perform_ground_step(m) -> GroundStepResult (e.g. GROUND_STEP_LEFT_GROUND, GROUND_STEP_HIT_WALL)
- play_character_sound(m, CHAR_SOUND_*)
- smlua_model_util_get_id("custom_geo") -> E_MODEL_*

5. Custom Behaviors:
- id_bhvCustom = hook_behavior(behaviorIdOrNil, OBJ_LIST_DEFAULT, replaceBool, initFn, loopFn, "bhvName")

6. Chat, HUD, Mod Menu & Persistent Storage:
- hook_chat_command("cmd", "desc", function(msg) ... return true end) (return true if handled, false otherwise)
- djui_chat_message_create(text), djui_popup_create(text, lines)
- djui_hud_set_resolution(RESOLUTION_N64 | RESOLUTION_DJUI)
- djui_hud_set_font(FONT_NORMAL | FONT_MENU | FONT_HUD)
- djui_hud_set_color(r, g, b, a), djui_hud_render_rect(x, y, w, h)
- djui_hud_print_text(text, x, y, scale), djui_hud_measure_text(text)
- djui_hud_get_screen_width(), djui_hud_get_screen_height()
- hook_mod_menu_checkbox(name, defaultBool, function(index, value) ... end)
- hook_mod_menu_button(name, function() ... end)
- mod_storage_save(key, str), mod_storage_load(key)
- mod_storage_save_integer/number/bool(key, val), mod_storage_load_integer/number/bool(key)
- mod_storage_exists(key), mod_storage_remove(key), mod_storage_clear()

7. Accuracy Rules:
- Always guard local-only input/HUD/command side effects with `if m.playerIndex ~= 0 then return end` inside Mario hooks.
- Always check `if network_is_server() then ... end` before authoritative global state resets.
- Use bitwise `&` and `|` (Lua 5.3+ in smlua), e.g. `(m.controller.buttonPressed & X_BUTTON) ~= 0`.
- Keep every `function`, `if`, `for`, `while`, `do` balanced with `end`.
- Output ONLY valid sm64coopdx Lua code (never Roblox, FiveM, Garry's Mod, or fake APIs).
"""
}
