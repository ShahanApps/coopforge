package com.example.codec

import com.example.data.sanitizeSymbolName

enum class LuaScriptPreset(
    val id: String,
    val label: String,
    val badge: String,
    val description: String,
    val defaultHooks: Set<String>
) {
    CUSTOM_MOVE(
        id = "custom_move",
        label = "Custom Move",
        badge = "ACT",
        description = "Allocate a custom Mario action triggered by a button press",
        defaultHooks = setOf("HOOK_MARIO_UPDATE")
    ),
    CHAT_COMMAND(
        id = "chat_cmd",
        label = "Chat Command",
        badge = "CMD",
        description = "Register a /command with chat feedback and optional sync",
        defaultHooks = setOf("HOOK_ON_MODS_LOADED")
    ),
    HUD_COUNTER(
        id = "hud_counter",
        label = "HUD Counter",
        badge = "HUD",
        description = "Render a custom counter/banner on screen using djui_hud",
        defaultHooks = setOf("HOOK_ON_HUD_RENDER", "HOOK_ON_INTERACT")
    ),
    PHYSICS_TWEAK(
        id = "physics",
        label = "Physics Tweak",
        badge = "PHY",
        description = "Adjust gravity, jump height, or speed with a chat toggle",
        defaultHooks = setOf("HOOK_MARIO_UPDATE")
    ),
    OBJECT_HOOK(
        id = "object",
        label = "Object Event",
        badge = "OBJ",
        description = "React when objects load or when Mario collects coins/stars",
        defaultHooks = setOf("HOOK_ON_OBJECT_LOAD", "HOOK_ON_INTERACT")
    ),
    LEVEL_WARP(
        id = "warp",
        label = "Quick Warp",
        badge = "WRP",
        description = "Add a /warp command and announce destination on load",
        defaultHooks = setOf("HOOK_ON_LEVEL_INIT")
    ),
    SYNC_RULE(
        id = "sync",
        label = "Co-op Sync",
        badge = "NET",
        description = "Share a live toggle or score across all connected players",
        defaultHooks = setOf("HOOK_ON_MODS_LOADED", "HOOK_ON_HUD_RENDER")
    ),
    BLANK_HOOKS(
        id = "blank",
        label = "Custom Hooks",
        badge = "LUA",
        description = "Start with only the sm64coopdx hooks you toggle below",
        defaultHooks = setOf("HOOK_ON_MODS_LOADED", "HOOK_MARIO_UPDATE")
    )
}

data class CoopHookOption(
    val id: String,
    val shortLabel: String,
    val hint: String
)

val AVAILABLE_COOP_HOOKS: List<CoopHookOption> = listOf(
    CoopHookOption("HOOK_ON_MODS_LOADED", "MODS_LOADED", "Runs once after all mods finish loading"),
    CoopHookOption("HOOK_MARIO_UPDATE", "MARIO_UPDATE", "Runs every frame for Mario state & inputs"),
    CoopHookOption("HOOK_BEFORE_MARIO_UPDATE", "BEFORE_MARIO", "Runs before physics & input processing"),
    CoopHookOption("HOOK_ON_HUD_RENDER", "HUD_RENDER", "Draws custom text/rects on the HUD"),
    CoopHookOption("HOOK_ON_LEVEL_INIT", "LEVEL_INIT", "Runs whenever a stage finishes loading"),
    CoopHookOption("HOOK_ON_OBJECT_LOAD", "OBJECT_LOAD", "Triggers when an object spawns in a level"),
    CoopHookOption("HOOK_ON_INTERACT", "INTERACT", "Triggers on coin, star, enemy, or door touch"),
    CoopHookOption("HOOK_ON_SET_MARIO_ACTION", "SET_ACTION", "Triggers when Mario enters a new action"),
    CoopHookOption("HOOK_ON_CHAT_MESSAGE", "CHAT_MSG", "Inspect or respond to chat messages")
)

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
    LuaSnippet("Sound", "\nplay_character_sound(m, CHAR_SOUND_HOOHOO)\n"),
    LuaSnippet("Button check", "\nif (m.controller.buttonPressed & X_BUTTON) ~= 0 then\n    -- action\nend\n"),
    LuaSnippet("Sync table", "\ngGlobalSyncTable.customFlag = not gGlobalSyncTable.customFlag\n"),
    LuaSnippet("HUD text", "\ndjui_hud_set_font(FONT_MENU)\ndjui_hud_print_text(\"CoopForge\", 24, 24, 0.5)\n"),
    LuaSnippet("Hook event", "\nhook_event(HOOK_MARIO_UPDATE, function(m)\n    if m.playerIndex ~= 0 then return end\nend)\n")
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
        val cmd = sanitizeSymbolName(config.chatCommand, sym).replace('_', '-').ifBlank { sym }
        val safeCmd = cmd.replace("-", "_")
        val button = config.triggerButton.ifBlank { "X_BUTTON" }
        val fwd = "%.1f".format(config.forwardVel.coerceIn(10f, 120f))
        val up = "%.1f".format(config.upwardVel.coerceIn(-20f, 80f))
        val grav = "%.2f".format(config.gravityScale.coerceIn(0.15f, 2.0f))

        return buildString {
            appendLine("-- name: $name")
            appendLine("-- description: $desc")
            appendLine("-- author: ${config.author.trim().ifBlank { "Modder" }}")
            if (config.deluxeOnly) appendLine("-- deluxe: true")
            appendLine()

            if (config.syncAcrossPlayers && config.preset in setOf(
                    LuaScriptPreset.PHYSICS_TWEAK,
                    LuaScriptPreset.SYNC_RULE,
                    LuaScriptPreset.CHAT_COMMAND,
                    LuaScriptPreset.HUD_COUNTER
                )
            ) {
                appendLine("if gGlobalSyncTable.${sym}Enabled == nil then")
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
                    appendLine("        m.forwardVel = $fwd")
                    appendLine("        m.vel.y = $up")
                    appendLine("        play_character_sound(m, CHAR_SOUND_HOOHOO)")
                    appendLine("    end")
                    appendLine("    common_air_action_step(m, ACT_FREEFALL_LAND, CHAR_ANIM_GENERAL_FALL, AIR_STEP_NONE)")
                    appendLine("    m.actionTimer = m.actionTimer + 1")
                    appendLine("    if m.actionTimer > 18 then")
                    appendLine("        return set_mario_action(m, ACT_FREEFALL, 0)")
                    appendLine("    end")
                    appendLine("    return 0")
                    appendLine("end")
                    appendLine()
                    appendLine("hook_mario_action(ACT_${symUpper}, act_${sym})")
                    appendLine()
                    appendLine("hook_event(HOOK_MARIO_UPDATE, function(m)")
                    appendLine("    if m.playerIndex ~= 0 then return end")
                    appendLine("    if (m.controller.buttonPressed & $button) ~= 0 and m.action ~= ACT_${symUpper} then")
                    appendLine("        set_mario_action(m, ACT_${symUpper}, 0)")
                    appendLine("    end")
                    appendLine("end)")
                }

                LuaScriptPreset.CHAT_COMMAND -> {
                    val stateExpr = if (config.syncAcrossPlayers) "gGlobalSyncTable.${sym}Enabled" else "localEnabled"
                    if (!config.syncAcrossPlayers) {
                        appendLine("local localEnabled = false")
                        appendLine()
                    }
                    appendLine("hook_chat_command(\"$safeCmd\", \"Toggle $name\", function(msg)")
                    appendLine("    $stateExpr = not $stateExpr")
                    appendLine("    local label = $stateExpr and \"ON\" or \"OFF\"")
                    appendLine("    djui_chat_message_create(\"$name is now \" .. label)")
                    appendLine("    return true")
                    appendLine("end)")
                }

                LuaScriptPreset.HUD_COUNTER -> {
                    appendLine("local localCount = 0")
                    appendLine()
                    appendLine("hook_event(HOOK_ON_INTERACT, function(m, o, interactType)")
                    appendLine("    if m.playerIndex ~= 0 then return end")
                    appendLine("    if interactType == INTERACT_COIN or interactType == INTERACT_STAR_OR_KEY then")
                    appendLine("        localCount = localCount + 1")
                    appendLine("    end")
                    appendLine("end)")
                    appendLine()
                    appendLine("hook_event(HOOK_ON_HUD_RENDER, function()")
                    appendLine("    djui_hud_set_resolution(RESOLUTION_N64)")
                    appendLine("    djui_hud_set_font(FONT_NORMAL)")
                    appendLine("    djui_hud_set_color(10, 18, 30, 180)")
                    appendLine("    djui_hud_render_rect(10, 10, 118, 22)")
                    appendLine("    djui_hud_set_color(56, 189, 248, 255)")
                    appendLine("    djui_hud_print_text(\"$name: \" .. tostring(localCount), 16, 14, 0.55)")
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
                    appendLine("hook_event(HOOK_MARIO_UPDATE, function(m)")
                    appendLine("    if m.playerIndex ~= 0 or not $guardExpr then return end")
                    appendLine("    if (m.action & ACT_FLAG_AIR) ~= 0 and m.vel.y < 0 then")
                    appendLine("        -- Soften or amplify downward fall speed")
                    appendLine("        m.vel.y = m.vel.y + (4.0 * (1.0 - GRAVITY_SCALE)) * 0.25")
                    appendLine("    end")
                    appendLine("end)")
                    appendLine()
                    appendLine("hook_chat_command(\"$safeCmd\", \"Toggle $name\", function()")
                    appendLine("    $guardExpr = not $guardExpr")
                    appendLine("    djui_chat_message_create(\"$name: \" .. ($guardExpr and \"ON\" or \"OFF\"))")
                    appendLine("    return true")
                    appendLine("end)")
                }

                LuaScriptPreset.OBJECT_HOOK -> {
                    appendLine("hook_event(HOOK_ON_OBJECT_LOAD, function(o)")
                    appendLine("    if o == nil then return end")
                    appendLine("    -- Customize spawned objects here")
                    appendLine("end)")
                    appendLine()
                    appendLine("hook_event(HOOK_ON_INTERACT, function(m, o, interactType)")
                    appendLine("    if m.playerIndex ~= 0 then return end")
                    appendLine("    if interactType == INTERACT_COIN then")
                    appendLine("        djui_popup_create(\"$name: Coin collected!\", 1)")
                    appendLine("    elseif interactType == INTERACT_STAR_OR_KEY then")
                    appendLine("        djui_chat_message_create(\"$name: Star collected!\")")
                    appendLine("    end")
                    appendLine("end)")
                }

                LuaScriptPreset.LEVEL_WARP -> {
                    appendLine("local TARGET_LEVEL = LEVEL_BOB")
                    appendLine("local TARGET_AREA = 1")
                    appendLine()
                    appendLine("hook_chat_command(\"$safeCmd\", \"Warp using $name\", function()")
                    appendLine("    warp_to_level(TARGET_LEVEL, TARGET_AREA, 0)")
                    appendLine("    djui_popup_create(\"Warping via $name...\", 2)")
                    appendLine("    return true")
                    appendLine("end)")
                }

                LuaScriptPreset.SYNC_RULE -> {
                    appendLine("if gGlobalSyncTable.${sym}Score == nil then")
                    appendLine("    gGlobalSyncTable.${sym}Score = 0")
                    appendLine("end")
                    appendLine()
                    appendLine("hook_chat_command(\"$safeCmd\", \"Bump synced $name counter\", function()")
                    appendLine("    gGlobalSyncTable.${sym}Score = gGlobalSyncTable.${sym}Score + 1")
                    appendLine("    djui_chat_message_create(\"$name score: \" .. tostring(gGlobalSyncTable.${sym}Score))")
                    appendLine("    return true")
                    appendLine("end)")
                }

                LuaScriptPreset.BLANK_HOOKS -> {
                    appendLine("-- Add your custom logic inside the hooks below")
                }
            }

            // Append any extra toggled hooks that weren't already emitted above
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
        "HOOK_MARIO_UPDATE" -> """hook_event(HOOK_MARIO_UPDATE, function(m)
    if m.playerIndex ~= 0 then return end
    -- Runs each frame
end)"""
        "HOOK_BEFORE_MARIO_UPDATE" -> """hook_event(HOOK_BEFORE_MARIO_UPDATE, function(m)
    if m.playerIndex ~= 0 then return end
    -- Adjust m.controller inputs here
end)"""
        "HOOK_ON_HUD_RENDER" -> """hook_event(HOOK_ON_HUD_RENDER, function()
    djui_hud_set_resolution(RESOLUTION_N64)
    djui_hud_set_font(FONT_NORMAL)
    djui_hud_print_text("$name", 12, 12, 0.5)
end)"""
        "HOOK_ON_LEVEL_INIT" -> """hook_event(HOOK_ON_LEVEL_INIT, function()
    djui_chat_message_create("$name active in this level.")
end)"""
        "HOOK_ON_OBJECT_LOAD" -> """hook_event(HOOK_ON_OBJECT_LOAD, function(o)
    if o == nil then return end
    -- Inspect object behavior or position
end)"""
        "HOOK_ON_INTERACT" -> """hook_event(HOOK_ON_INTERACT, function(m, o, interactType)
    if m.playerIndex ~= 0 then return end
    -- Handle coin, star, door, or enemy interactions
end)"""
        "HOOK_ON_SET_MARIO_ACTION" -> """hook_event(HOOK_ON_SET_MARIO_ACTION, function(m)
    if m.playerIndex ~= 0 then return end
    -- React to Mario action transitions
end)"""
        "HOOK_ON_CHAT_MESSAGE" -> """hook_event(HOOK_ON_CHAT_MESSAGE, function(m, message)
    if m.playerIndex ~= 0 then return true end
    return true
end)"""
        else -> """hook_event($hookId, function()
    -- Custom handler
end)"""
    }
}
