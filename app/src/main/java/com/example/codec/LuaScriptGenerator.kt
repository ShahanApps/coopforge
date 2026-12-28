package com.example.codec

import com.example.data.sanitizeSymbolName

enum class LuaScriptPreset(
    val id: String,
    val label: String,
    val badge: String,
    val category: String,
    val incompatibleTag: String?,
    val pausable: Boolean,
    val description: String,
    val defaultHooks: Set<String>
) {
    CUSTOM_MOVE(
        id = "custom_move",
        label = "Custom Move",
        badge = "ACT",
        category = "moveset",
        incompatibleTag = "moveset",
        pausable = true,
        description = "Allocate a custom Mario action with mario_set_forward_vel & AIR_STEP_CHECK_LEDGE_GRAB",
        defaultHooks = setOf("HOOK_MARIO_UPDATE")
    ),
    CHAT_COMMAND(
        id = "chat_cmd",
        label = "Chat Command",
        badge = "CMD",
        category = "enhancement",
        incompatibleTag = null,
        pausable = true,
        description = "Register a /command with boolean return value and optional sync",
        defaultHooks = setOf("HOOK_ON_MODS_LOADED")
    ),
    HUD_COUNTER(
        id = "hud_counter",
        label = "HUD Counter",
        badge = "HUD",
        category = "enhancement",
        incompatibleTag = null,
        pausable = true,
        description = "Render a custom counter with djui_hud_set_resolution(RESOLUTION_N64)",
        defaultHooks = setOf("HOOK_ON_HUD_RENDER", "HOOK_ON_INTERACT")
    ),
    MOD_MENU_STORAGE(
        id = "mod_menu",
        label = "Mod Menu + Save",
        badge = "CFG",
        category = "enhancement",
        incompatibleTag = null,
        pausable = true,
        description = "Add mod menu checkbox/button persisted via mod_storage_save_bool",
        defaultHooks = setOf("HOOK_ON_MODS_LOADED")
    ),
    PHYSICS_TWEAK(
        id = "physics",
        label = "Physics Tweak",
        badge = "PHY",
        category = "moveset",
        incompatibleTag = null,
        pausable = true,
        description = "Modify gravity/fall speed safely for the local player with chat toggle",
        defaultHooks = setOf("HOOK_MARIO_UPDATE")
    ),
    OBJECT_HOOK(
        id = "object",
        label = "Object Event",
        badge = "OBJ",
        category = "enhancement",
        incompatibleTag = null,
        pausable = true,
        description = "Handle object spawn and HOOK_ON_INTERACT(m, o, interactType, interactValue)",
        defaultHooks = setOf("HOOK_ON_OBJECT_LOAD", "HOOK_ON_INTERACT")
    ),
    CUSTOM_BEHAVIOR(
        id = "behavior",
        label = "Custom Behavior",
        badge = "BHV",
        category = "enhancement",
        incompatibleTag = null,
        pausable = true,
        description = "Register a new object behavior with hook_behavior(nil, OBJ_LIST_DEFAULT, ...)",
        defaultHooks = setOf("HOOK_ON_MODS_LOADED")
    ),
    LEVEL_WARP(
        id = "warp",
        label = "Quick Warp",
        badge = "WRP",
        category = "enhancement",
        incompatibleTag = null,
        pausable = true,
        description = "Add a /warp command and react to HOOK_ON_LEVEL_INIT(type, levelNum, areaIdx, nodeId, arg)",
        defaultHooks = setOf("HOOK_ON_LEVEL_INIT")
    ),
    SYNC_RULE(
        id = "sync",
        label = "Co-op Sync",
        badge = "NET",
        category = "gamemode",
        incompatibleTag = "gamemode",
        pausable = false,
        description = "Use gGlobalSyncTable, gPlayerSyncTable, network_is_server & hook_on_sync_table_change",
        defaultHooks = setOf("HOOK_ON_PLAYER_CONNECTED", "HOOK_ON_HUD_RENDER")
    ),
    PACKET_EVENT(
        id = "packet",
        label = "Net Packet",
        badge = "PKT",
        category = "gamemode",
        incompatibleTag = null,
        pausable = true,
        description = "Send & receive custom tables via network_send and HOOK_ON_PACKET_RECEIVE",
        defaultHooks = setOf("HOOK_ON_PACKET_RECEIVE")
    ),
    BLANK_HOOKS(
        id = "blank",
        label = "Custom Hooks",
        badge = "LUA",
        category = "enhancement",
        incompatibleTag = null,
        pausable = true,
        description = "Scaffold exact official hook signatures for the hooks you toggle below",
        defaultHooks = setOf("HOOK_ON_MODS_LOADED", "HOOK_MARIO_UPDATE")
    )
}

data class CoopHookOption(
    val id: String,
    val shortLabel: String,
    val signature: String,
    val hint: String
)

val AVAILABLE_COOP_HOOKS: List<CoopHookOption> = Sm64CoopDxLuaDocs.HOOK_SPECS.map {
    CoopHookOption(
        id = it.id,
        shortLabel = it.shortLabel,
        signature = it.signature,
        hint = it.description + (it.returnNote?.let { r -> " — $r" }.orEmpty())
    )
}

val LUA_TRIGGER_BUTTONS: List<String> = listOf(
    "X_BUTTON",
    "Y_BUTTON",
    "L_TRIG",
    "R_TRIG",
    "B_BUTTON"
)

data class LuaSnippet(
    val label: String,
    val code: String
)

val STANDALONE_LUA_SNIPPETS: List<LuaSnippet> = listOf(
    LuaSnippet("Chat msg", "\ndjui_chat_message_create(\"Hello from CoopForge!\")\n"),
    LuaSnippet("Popup", "\ndjui_popup_create(\"Event triggered!\", 2)\n"),
    LuaSnippet("Fwd vel", "\nmario_set_forward_vel(m, 48.0)\n"),
    LuaSnippet("Button check", "\nif (m.controller.buttonPressed & X_BUTTON) ~= 0 then\n    -- action\nend\n"),
    LuaSnippet("Player sync", "\ngPlayerSyncTable[m.playerIndex].active = true\n"),
    LuaSnippet("Sync hook", "\nhook_on_sync_table_change(gGlobalSyncTable, \"score\", \"scoreTag\", function(tag, oldVal, newVal)\n    djui_chat_message_create(\"Score: \" .. tostring(newVal))\nend)\n"),
    LuaSnippet("Mod save", "\nmod_storage_save_bool(\"enabled\", true)\nlocal isEnabled = mod_storage_load_bool(\"enabled\")\n"),
    LuaSnippet("Menu check", "\nhook_mod_menu_checkbox(\"Enable Feature\", true, function(index, value)\n    mod_storage_save_bool(\"enabled\", value)\nend)\n"),
    LuaSnippet("Net send", "\nnetwork_send(true, { sig = \"my_mod_event\", value = 1 })\n"),
    LuaSnippet("Behavior", "\nid_bhvCustom = hook_behavior(nil, OBJ_LIST_DEFAULT, true, function(o)\n    -- init\nend, function(o)\n    -- loop\nend, \"bhvCustom\")\n"),
    LuaSnippet("HUD text", "\ndjui_hud_set_resolution(RESOLUTION_N64)\ndjui_hud_set_font(FONT_NORMAL)\ndjui_hud_print_text(\"CoopForge\", 24, 24, 0.5)\n")
)

data class LuaScriptConfig(
    val preset: LuaScriptPreset = LuaScriptPreset.CUSTOM_MOVE,
    val scriptName: String = "Air Dash Script",
    val fileName: String = "air_dash.lua",
    val description: String = "Press X in the air to perform a quick forward dash.",
    val author: String = "Modder",
    val triggerButton: String = "X_BUTTON",
    val chatCommand: String = "dash",
    val forwardVel: Float = 52f,
    val upwardVel: Float = 18f,
    val gravityScale: Float = 0.65f,
    val selectedHooks: Set<String> = LuaScriptPreset.CUSTOM_MOVE.defaultHooks,
    val syncAcrossPlayers: Boolean = true,
    val deluxeOnly: Boolean = true
)

object LuaScriptGenerator {
    fun normalizeFileName(raw: String, fallbackSym: String): String {
        val cleaned = raw.trim()
            .replace('\\', '/')
            .substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9_.-]"), "_")
            .trim('_', '.')
        val base = if (cleaned.isBlank()) fallbackSym else cleaned.removeSuffix(".lua")
        return "${base.ifBlank { "custom_script" }}.lua"
    }

    fun generate(config: LuaScriptConfig): String {
        val name = config.scriptName.trim().ifBlank { config.preset.label }
        val sym = sanitizeSymbolName(name, "custom_script")
        val symUpper = sym.uppercase()
        val desc = config.description.trim().ifBlank { config.preset.description }
        val safeCmd = sanitizeSymbolName(config.chatCommand, sym).ifBlank { sym }
        val button = config.triggerButton.ifBlank { "X_BUTTON" }
        val fwd = "%.1f".format(config.forwardVel.coerceIn(10f, 120f))
        val up = "%.1f".format(config.upwardVel.coerceIn(-20f, 80f))
        val grav = "%.2f".format(config.gravityScale.coerceIn(0.15f, 2.0f))

        return buildString {
            // Official sm64coopdx main.lua metadata headers
            appendLine("-- name: $name")
            appendLine("-- description: $desc")
            appendLine("-- category: ${config.preset.category}")
            config.preset.incompatibleTag?.let { appendLine("-- incompatible: $it") }
            if (!config.preset.pausable) appendLine("-- pausable: false")
            appendLine("-- author: ${config.author.trim().ifBlank { "Modder" }}")
            appendLine()

            if (config.syncAcrossPlayers && config.preset in setOf(
                    LuaScriptPreset.PHYSICS_TWEAK,
                    LuaScriptPreset.CHAT_COMMAND,
                    LuaScriptPreset.HUD_COUNTER
                )
            ) {
                appendLine("if network_is_server() and gGlobalSyncTable.${sym}Enabled == nil then")
                appendLine("    gGlobalSyncTable.${sym}Enabled = true")
                appendLine("end")
                appendLine()
            }

            when (config.preset) {
                LuaScriptPreset.CUSTOM_MOVE -> {
                    appendLine("local ACT_${symUpper} = allocate_mario_action(ACT_GROUP_AIRBORNE | ACT_FLAG_AIR)")
                    appendLine()
                    appendLine("local function act_${sym}(m)")
                    appendLine("    if m.actionTimer == 0 then")
                    appendLine("        mario_set_forward_vel(m, $fwd)")
                    appendLine("        m.vel.y = $up")
                    appendLine("        set_mario_animation(m, MARIO_ANIM_FORWARD_FLIP)")
                    appendLine("        play_character_sound(m, CHAR_SOUND_HOOHOO)")
                    appendLine("    end")
                    appendLine("    local stepResult = common_air_action_step(m, ACT_FREEFALL_LAND, MARIO_ANIM_GENERAL_FALL, AIR_STEP_CHECK_LEDGE_GRAB)")
                    appendLine("    if stepResult == AIR_STEP_LANDED or stepResult == AIR_STEP_HIT_WALL then")
                    appendLine("        return 0")
                    appendLine("    end")
                    appendLine("    m.actionTimer = m.actionTimer + 1")
                    appendLine("    if m.actionTimer > 18 then")
                    appendLine("        return set_mario_action(m, ACT_FREEFALL, 0)")
                    appendLine("    end")
                    appendLine("    return 0")
                    appendLine("end")
                    appendLine()
                    appendLine("hook_mario_action(ACT_${symUpper}, act_${sym})")
                    appendLine()
                    appendLine("local function mario_update(m)")
                    appendLine("    if m.playerIndex ~= 0 then return end")
                    appendLine("    if (m.controller.buttonPressed & $button) ~= 0 and m.action ~= ACT_${symUpper} then")
                    appendLine("        set_mario_action(m, ACT_${symUpper}, 0)")
                    appendLine("    end")
                    appendLine("end")
                    appendLine()
                    appendLine("hook_event(HOOK_MARIO_UPDATE, mario_update)")
                }

                LuaScriptPreset.CHAT_COMMAND -> {
                    val stateExpr = if (config.syncAcrossPlayers) "gGlobalSyncTable.${sym}Enabled" else "localEnabled"
                    if (!config.syncAcrossPlayers) {
                        appendLine("local localEnabled = false")
                        appendLine()
                    }
                    appendLine("local function on_${sym}_command(msg)")
                    appendLine("    if msg == \"on\" then")
                    appendLine("        $stateExpr = true")
                    appendLine("    elseif msg == \"off\" then")
                    appendLine("        $stateExpr = false")
                    appendLine("    else")
                    appendLine("        $stateExpr = not $stateExpr")
                    appendLine("    end")
                    appendLine("    local label = $stateExpr and \"ON\" or \"OFF\"")
                    appendLine("    djui_chat_message_create(\"$name is now \" .. label)")
                    appendLine("    return true")
                    appendLine("end")
                    appendLine()
                    appendLine("hook_chat_command(\"$safeCmd\", \"[on|off] Toggle $name\", on_${sym}_command)")
                }

                LuaScriptPreset.HUD_COUNTER -> {
                    appendLine("local localCount = 0")
                    appendLine()
                    appendLine("local function on_interact(m, o, interactType, interactValue)")
                    appendLine("    if m.playerIndex ~= 0 then return end")
                    appendLine("    if interactType == INTERACT_COIN or interactType == INTERACT_STAR_OR_KEY then")
                    appendLine("        localCount = localCount + 1")
                    appendLine("    end")
                    appendLine("end")
                    appendLine()
                    appendLine("local function on_hud_render()")
                    appendLine("    djui_hud_set_resolution(RESOLUTION_N64)")
                    appendLine("    djui_hud_set_font(FONT_NORMAL)")
                    appendLine("    local label = \"$name: \" .. tostring(localCount)")
                    appendLine("    local textW = djui_hud_measure_text(label) * 0.55")
                    appendLine("    djui_hud_set_color(10, 18, 30, 185)")
                    appendLine("    djui_hud_render_rect(10, 10, textW + 14, 20)")
                    appendLine("    djui_hud_set_color(56, 189, 248, 255)")
                    appendLine("    djui_hud_print_text(label, 17, 13, 0.55)")
                    appendLine("end")
                    appendLine()
                    appendLine("hook_event(HOOK_ON_INTERACT, on_interact)")
                    appendLine("hook_event(HOOK_ON_HUD_RENDER, on_hud_render)")
                }

                LuaScriptPreset.MOD_MENU_STORAGE -> {
                    appendLine("local STORAGE_KEY = \"${sym}_enabled\"")
                    appendLine("local isEnabled = true")
                    appendLine("if mod_storage_exists(STORAGE_KEY) then")
                    appendLine("    isEnabled = mod_storage_load_bool(STORAGE_KEY)")
                    appendLine("end")
                    appendLine()
                    appendLine("hook_mod_menu_checkbox(\"Enable $name\", isEnabled, function(index, value)")
                    appendLine("    isEnabled = value")
                    appendLine("    mod_storage_save_bool(STORAGE_KEY, value)")
                    appendLine("    djui_chat_message_create(\"$name: \" .. (value and \"ON\" or \"OFF\"))")
                    appendLine("end)")
                    appendLine()
                    appendLine("hook_mod_menu_button(\"Reset $name Setting\", function()")
                    appendLine("    isEnabled = true")
                    appendLine("    mod_storage_remove(STORAGE_KEY)")
                    appendLine("    djui_popup_create(\"$name reset to default.\", 2)")
                    appendLine("end)")
                }

                LuaScriptPreset.PHYSICS_TWEAK -> {
                    val guardExpr = if (config.syncAcrossPlayers) "gGlobalSyncTable.${sym}Enabled" else "localEnabled"
                    if (!config.syncAcrossPlayers) {
                        appendLine("local localEnabled = true")
                        appendLine()
                    }
                    appendLine("local GRAVITY_SCALE = $grav")
                    appendLine()
                    appendLine("local function mario_update(m)")
                    appendLine("    if m.playerIndex ~= 0 or not $guardExpr then return end")
                    appendLine("    if (m.action & ACT_FLAG_AIR) ~= 0 and m.vel.y < 0 then")
                    appendLine("        m.vel.y = m.vel.y + (4.0 * (1.0 - GRAVITY_SCALE)) * 0.25")
                    appendLine("    end")
                    appendLine("end")
                    appendLine()
                    appendLine("hook_event(HOOK_MARIO_UPDATE, mario_update)")
                    appendLine()
                    appendLine("hook_chat_command(\"$safeCmd\", \"Toggle $name\", function(msg)")
                    appendLine("    $guardExpr = not $guardExpr")
                    appendLine("    djui_chat_message_create(\"$name: \" .. ($guardExpr and \"ON\" or \"OFF\"))")
                    appendLine("    return true")
                    appendLine("end)")
                }

                LuaScriptPreset.OBJECT_HOOK -> {
                    appendLine("local function on_object_load(o)")
                    appendLine("    if o == nil then return end")
                    appendLine("    -- Customize spawned objects here")
                    appendLine("end")
                    appendLine()
                    appendLine("local function on_interact(m, o, interactType, interactValue)")
                    appendLine("    if m.playerIndex ~= 0 then return end")
                    appendLine("    if interactType == INTERACT_COIN then")
                    appendLine("        djui_popup_create(\"$name: Coin collected!\", 1)")
                    appendLine("    elseif interactType == INTERACT_STAR_OR_KEY then")
                    appendLine("        djui_chat_message_create(\"$name: Star collected!\")")
                    appendLine("    end")
                    appendLine("end")
                    appendLine()
                    appendLine("hook_event(HOOK_ON_OBJECT_LOAD, on_object_load)")
                    appendLine("hook_event(HOOK_ON_INTERACT, on_interact)")
                }

                LuaScriptPreset.CUSTOM_BEHAVIOR -> {
                    appendLine("local function bhv_${sym}_init(o)")
                    appendLine("    o.oFlags = OBJ_FLAG_UPDATE_GFX_POS_AND_ANGLE")
                    appendLine("    o.oAction = 0")
                    appendLine("end")
                    appendLine()
                    appendLine("local function bhv_${sym}_loop(o)")
                    appendLine("    o.oFaceAngleYaw = o.oFaceAngleYaw + 0x200")
                    appendLine("end")
                    appendLine()
                    appendLine("id_bhv_${sym} = hook_behavior(nil, OBJ_LIST_DEFAULT, true, bhv_${sym}_init, bhv_${sym}_loop, \"bhv_${sym}\")")
                }

                LuaScriptPreset.LEVEL_WARP -> {
                    appendLine("local TARGET_LEVEL = LEVEL_BOB")
                    appendLine("local TARGET_AREA = 1")
                    appendLine()
                    appendLine("local function on_level_init(type, levelNum, areaIdx, nodeId, arg)")
                    appendLine("    djui_chat_message_create(\"Entered level \" .. tostring(levelNum) .. \" (area \" .. tostring(areaIdx) .. \")\")")
                    appendLine("end")
                    appendLine()
                    appendLine("hook_event(HOOK_ON_LEVEL_INIT, on_level_init)")
                    appendLine()
                    appendLine("hook_chat_command(\"$safeCmd\", \"Warp using $name\", function(msg)")
                    appendLine("    warp_to_level(TARGET_LEVEL, TARGET_AREA, 0)")
                    appendLine("    djui_popup_create(\"Warping via $name...\", 2)")
                    appendLine("    return true")
                    appendLine("end)")
                }

                LuaScriptPreset.SYNC_RULE -> {
                    appendLine("if network_is_server() then")
                    appendLine("    gGlobalSyncTable.${sym}Score = gGlobalSyncTable.${sym}Score or 0")
                    appendLine("end")
                    appendLine()
                    appendLine("hook_on_sync_table_change(gGlobalSyncTable, \"${sym}Score\", \"${sym}_score\", function(tag, oldVal, newVal)")
                    appendLine("    if newVal ~= nil then")
                    appendLine("        djui_chat_message_create(\"$name score: \" .. tostring(newVal))")
                    appendLine("    end")
                    appendLine("end)")
                    appendLine()
                    appendLine("local function on_player_connected(m)")
                    appendLine("    gPlayerSyncTable[m.playerIndex].${sym}Ready = true")
                    appendLine("    local np = gNetworkPlayers[m.playerIndex]")
                    appendLine("    if np ~= nil then")
                    appendLine("        network_player_set_description(np, \"$name\", 56, 189, 248, 255)")
                    appendLine("    end")
                    appendLine("end")
                    appendLine()
                    appendLine("hook_event(HOOK_ON_PLAYER_CONNECTED, on_player_connected)")
                    appendLine()
                    appendLine("hook_chat_command(\"$safeCmd\", \"Increment synced $name score\", function(msg)")
                    appendLine("    gGlobalSyncTable.${sym}Score = (gGlobalSyncTable.${sym}Score or 0) + 1")
                    appendLine("    return true")
                    appendLine("end)")
                }

                LuaScriptPreset.PACKET_EVENT -> {
                    appendLine("local PACKET_SIG = \"${sym}_pkt\"")
                    appendLine()
                    appendLine("local function on_packet_receive(dataTable)")
                    appendLine("    if dataTable ~= nil and dataTable.sig == PACKET_SIG then")
                    appendLine("        djui_chat_message_create(\"$name packet: \" .. tostring(dataTable.msg or \"ok\"))")
                    appendLine("    end")
                    appendLine("end")
                    appendLine()
                    appendLine("hook_event(HOOK_ON_PACKET_RECEIVE, on_packet_receive)")
                    appendLine()
                    appendLine("hook_chat_command(\"$safeCmd\", \"Broadcast a packet to all players\", function(msg)")
                    appendLine("    network_send(true, { sig = PACKET_SIG, msg = msg ~= \"\" and msg or \"ping\" })")
                    appendLine("    djui_chat_message_create(\"Sent $name packet!\")")
                    appendLine("    return true")
                    appendLine("end)")
                }

                LuaScriptPreset.BLANK_HOOKS -> {
                    appendLine("-- Add your custom sm64coopdx logic inside the hooked callbacks below")
                }
            }

            // Emit exact official hook signatures for any additional toggled hooks
            val emittedText = this.toString()
            config.selectedHooks.forEach { hookId ->
                if (!emittedText.contains("hook_event($hookId")) {
                    appendLine()
                    appendLine(defaultHookStub(hookId, name))
                }
            }
        }
    }

    private fun defaultHookStub(hookId: String, name: String): String = when (hookId) {
        "HOOK_ON_MODS_LOADED" -> """hook_event(HOOK_ON_MODS_LOADED, function()
    djui_chat_message_create("$name loaded!")
end)"""
        "HOOK_UPDATE" -> """hook_event(HOOK_UPDATE, function()
    -- Runs once per global frame
end)"""
        "HOOK_MARIO_UPDATE" -> """hook_event(HOOK_MARIO_UPDATE, function(m)
    if m.playerIndex ~= 0 then return end
    -- Runs once per player, per frame at end of Mario update
end)"""
        "HOOK_BEFORE_MARIO_UPDATE" -> """hook_event(HOOK_BEFORE_MARIO_UPDATE, function(m)
    if m.playerIndex ~= 0 then return end
    -- Adjust m.controller inputs before physics
end)"""
        "HOOK_ON_HUD_RENDER" -> """hook_event(HOOK_ON_HUD_RENDER, function()
    djui_hud_set_resolution(RESOLUTION_N64)
    djui_hud_set_font(FONT_NORMAL)
    djui_hud_print_text("$name", 12, 12, 0.5)
end)"""
        "HOOK_ON_LEVEL_INIT" -> """hook_event(HOOK_ON_LEVEL_INIT, function(type, levelNum, areaIdx, nodeId, arg)
    djui_chat_message_create("$name active in level " .. tostring(levelNum))
end)"""
        "HOOK_ON_WARP" -> """hook_event(HOOK_ON_WARP, function(type, levelNum, areaIdx, nodeId, arg)
    -- Local player warped
end)"""
        "HOOK_ON_OBJECT_LOAD" -> """hook_event(HOOK_ON_OBJECT_LOAD, function(o)
    if o == nil then return end
    -- Inspect spawned object
end)"""
        "HOOK_ON_INTERACT" -> """hook_event(HOOK_ON_INTERACT, function(m, o, interactType, interactValue)
    if m.playerIndex ~= 0 then return end
    -- Handle interaction after it occurs
end)"""
        "HOOK_ALLOW_INTERACT" -> """hook_event(HOOK_ALLOW_INTERACT, function(m, o, interactType)
    -- Return true to allow, false to block
    return true
end)"""
        "HOOK_ON_SET_MARIO_ACTION" -> """hook_event(HOOK_ON_SET_MARIO_ACTION, function(m)
    if m.playerIndex ~= 0 then return end
    -- React when Mario's action changes
end)"""
        "HOOK_ON_CHAT_MESSAGE" -> """hook_event(HOOK_ON_CHAT_MESSAGE, function(m, message)
    -- Return false to hide the message, true to allow it
    return true
end)"""
        "HOOK_ON_PLAYER_CONNECTED" -> """hook_event(HOOK_ON_PLAYER_CONNECTED, function(m)
    gPlayerSyncTable[m.playerIndex].joined = true
end)"""
        "HOOK_ON_PLAYER_DISCONNECTED" -> """hook_event(HOOK_ON_PLAYER_DISCONNECTED, function(m)
    -- Clean up per-player data
end)"""
        "HOOK_ALLOW_PVP_ATTACK" -> """hook_event(HOOK_ALLOW_PVP_ATTACK, function(attacker, victim, interaction)
    -- Return true to allow PvP attack, false to block it
    return true
end)"""
        "HOOK_ON_PACKET_RECEIVE" -> """hook_event(HOOK_ON_PACKET_RECEIVE, function(dataTable)
    if dataTable == nil then return end
    -- Handle custom network_send() table
end)"""
        else -> {
            val sig = Sm64CoopDxLuaDocs.findHook(hookId)?.signature ?: "function()"
            """hook_event($hookId, $sig
    -- Custom handler
end)"""
        }
    }
}
