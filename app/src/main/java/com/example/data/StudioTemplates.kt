package com.example.data

enum class StarterTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val type: ProjectType
) {
    FLOATING_ARENA("arena", "Floating Sky Arena", "3 platforms, coins, goomba & star", ProjectType.LEVEL),
    BASIC_ROOM("room", "Basic Courtyard", "Flat stone arena with warp & box", ProjectType.LEVEL),
    BLANK_LEVEL("blank_lvl", "Blank Level", "Single starter platform & spawn", ProjectType.LEVEL),
    HUMANOID_RIG("humanoid", "Humanoid Character Model", "7-bone model rig + Idle & Walk anims", ProjectType.ACTOR),
    SPINNING_BLOCK("block", "Floating Item Model", "Simple prism model + Spin anim", ProjectType.ACTOR),
    BLANK_ANIM("anim_walk", "Animated Model Rig", "Character model pre-loaded with Walk anim", ProjectType.ANIMATION),
    VOICE_STARTER("voice_hero", "Character Voice Pack", "18 SM64 CHAR_SOUND_* synth slots", ProjectType.VOICE_PACK),
    CS_MOD_HERO("cs_hero", "[CS] Hero Mod Starter", "Full Character Select model + anims + voice", ProjectType.CHAR_SELECT)
}

enum class MotionPreset(val label: String) {
    IDLE("Idle Breathe"),
    WALK("Walk Cycle"),
    JUMP("Jump Arc"),
    WAVE("Wave Hello"),
    SPIN("360 Spin")
}

enum class VoicePreset(val label: String, val pitchMult: Float, val wave: SynthWaveform, val vibDepth: Float) {
    BRIGHT("Mario Bright", 1.0f, SynthWaveform.TRIANGLE, 18f),
    BRUTE("Deep Brute", 0.56f, SynthWaveform.SAW, 12f),
    TINY("Tiny Toad", 1.55f, SynthWaveform.SINE, 26f),
    ROBOT("Robot Synth", 0.9f, SynthWaveform.SQUARE, 4f),
    GHOST("Ghostly Echo", 1.15f, SynthWaveform.SINE, 42f)
}

object StudioTemplates {
    fun buildProject(
        name: String,
        symbolInput: String,
        template: StarterTemplate
    ): StudioProject {
        val sym = sanitizeSymbolName(symbolInput.ifBlank { name }, template.type.name.lowercase())
        return when (template) {
            StarterTemplate.FLOATING_ARENA -> StudioProject(
                name = name.ifBlank { "Sky Arena" },
                symbolName = sym,
                type = ProjectType.LEVEL,
                notes = "Floating sky islands with star summit",
                level = LevelDocument(
                    levelId = "LEVEL_${sym.uppercase()}",
                    platforms = listOf(
                        TerrainPlatform(name = "Main Island", x = 0f, y = 0f, z = 0f, width = 760f, height = 90f, depth = 760f, surface = SurfaceType.GRASS, colorArgb = 0xFF22C55E),
                        TerrainPlatform(name = "Bridge Step", x = 0f, y = 160f, z = -540f, width = 340f, height = 60f, depth = 300f, surface = SurfaceType.DEFAULT, colorArgb = 0xFF64748B),
                        TerrainPlatform(name = "Star Summit", x = 0f, y = 320f, z = -1020f, width = 520f, height = 80f, depth = 520f, surface = SurfaceType.SLIPPERY, colorArgb = 0xFF38BDF8)
                    ),
                    objects = listOf(
                        LevelObject(name = "Coin 1", modelId = "MODEL_YELLOW_COIN", behavior = "bhvYellowCoin", x = -180f, y = 110f, z = -120f),
                        LevelObject(name = "Coin 2", modelId = "MODEL_YELLOW_COIN", behavior = "bhvYellowCoin", x = 180f, y = 110f, z = -120f),
                        LevelObject(name = "Coin 3", modelId = "MODEL_YELLOW_COIN", behavior = "bhvYellowCoin", x = 0f, y = 260f, z = -540f),
                        LevelObject(name = "Goomba Guard", modelId = "MODEL_GOOMBA", behavior = "bhvGoomba", x = 120f, y = 60f, z = 140f),
                        LevelObject(name = "Power Star", modelId = "MODEL_STAR", behavior = "bhvStar", x = 0f, y = 440f, z = -1020f)
                    ),
                    warps = listOf(
                        WarpNode(id = 0x0A, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x1F, checkpoint = false),
                        WarpNode(id = 0xF0, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x20, checkpoint = true)
                    )
                )
            )
            StarterTemplate.BASIC_ROOM -> StudioProject(
                name = name.ifBlank { "Stone Courtyard" },
                symbolName = sym,
                type = ProjectType.LEVEL,
                notes = "Simple walled combat room",
                level = LevelDocument(
                    levelId = "LEVEL_${sym.uppercase()}",
                    musicSeq = "SEQ_LEVEL_INSIDE_CASTLE",
                    skyboxId = "BACKGROUND_FLAMING_SKY",
                    platforms = listOf(
                        TerrainPlatform(name = "Floor", x = 0f, y = 0f, z = 0f, width = 900f, height = 80f, depth = 900f, surface = SurfaceType.DEFAULT, colorArgb = 0xFF64748B),
                        TerrainPlatform(name = "Lava Pool", x = 0f, y = -35f, z = -580f, width = 520f, height = 40f, depth = 260f, surface = SurfaceType.BURNING, colorArgb = 0xFFF97316)
                    ),
                    objects = listOf(
                        LevelObject(name = "Item Box", modelId = "MODEL_EXCLAMATION_BOX", behavior = "bhvExclamationBox", x = -220f, y = 140f, z = 0f),
                        LevelObject(name = "Signpost", modelId = "MODEL_WOODEN_SIGNPOST", behavior = "bhvMessagePanel", x = 220f, y = 50f, z = 180f)
                    ),
                    warps = listOf(WarpNode(id = 0x0A, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x0A))
                )
            )
            StarterTemplate.BLANK_LEVEL -> StudioProject(
                name = name.ifBlank { "New Level" },
                symbolName = sym,
                type = ProjectType.LEVEL,
                level = LevelDocument(
                    levelId = "LEVEL_${sym.uppercase()}",
                    platforms = listOf(
                        TerrainPlatform(name = "Origin Floor", x = 0f, y = 0f, z = 0f, width = 600f, height = 70f, depth = 600f, surface = SurfaceType.DEFAULT)
                    ),
                    warps = listOf(WarpNode(id = 0x0A, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x0A))
                )
            )
            StarterTemplate.HUMANOID_RIG, StarterTemplate.CS_MOD_HERO -> {
                val rig = buildHumanoidRig()
                val idle = buildMotionClip(rig, MotionPreset.IDLE, "anim_idle")
                val walk = buildMotionClip(rig, MotionPreset.WALK, "anim_walk")
                val isCs = template == StarterTemplate.CS_MOD_HERO
                StudioProject(
                    name = name.ifBlank { if (isCs) "Cobalt Hero" else "Custom Fighter" },
                    symbolName = sym,
                    type = template.type,
                    notes = if (isCs) "Ready for sm64coopdx Character Select" else "Articulated 7-bone actor rig",
                    actor = ActorDocument(
                        geoNodes = rig,
                        animations = listOf(idle, walk),
                        activeAnimId = idle.id,
                        voicePack = applyVoicePreset(VoicePackDocument(), VoicePreset.BRIGHT),
                        charSelect = CharSelectConfig(
                            modDisplayName = name.ifBlank { "Cobalt Hero" },
                            modelGeoSymbol = "${sym}_geo",
                            iconFileName = "${sym}_icon.png"
                        )
                    )
                )
            }
            StarterTemplate.SPINNING_BLOCK -> {
                val rootId = "node_root"
                val meshId = "node_core"
                val nodes = listOf(
                    GeoNode(id = rootId, parentId = null, name = "root", type = GeoNodeType.SHADOW, meshShape = MeshShape.NONE, shadowRadius = 55),
                    GeoNode(id = meshId, parentId = rootId, name = "crystal_core", type = GeoNodeType.ANIMATED_PART, meshShape = MeshShape.PYRAMID, offsetY = 48f, sizeX = 56f, sizeY = 74f, sizeZ = 56f, colorArgb = 0xFFF59E0B)
                )
                val spin = buildMotionClip(nodes, MotionPreset.SPIN, "anim_spin")
                StudioProject(
                    name = name.ifBlank { "Spinning Prism" },
                    symbolName = sym,
                    type = ProjectType.ACTOR,
                    actor = ActorDocument(
                        geoNodes = nodes,
                        animations = listOf(spin),
                        activeAnimId = spin.id
                    )
                )
            }
            StarterTemplate.BLANK_ANIM -> {
                val rig = buildHumanoidRig()
                val walk = buildMotionClip(rig, MotionPreset.WALK, "anim_${sym}")
                StudioProject(
                    name = name.ifBlank { "Walk Animation" },
                    symbolName = sym,
                    type = ProjectType.ANIMATION,
                    actor = ActorDocument(
                        geoNodes = rig,
                        animations = listOf(walk),
                        activeAnimId = walk.id
                    )
                )
            }
            StarterTemplate.VOICE_STARTER -> StudioProject(
                name = name.ifBlank { "Hero Voices" },
                symbolName = sym,
                type = ProjectType.VOICE_PACK,
                notes = "SM64 CHAR_SOUND_* voice synth pack",
                actor = ActorDocument(
                    geoNodes = buildHumanoidRig(),
                    animations = emptyList(),
                    voicePack = applyVoicePreset(VoicePackDocument(), VoicePreset.BRIGHT),
                    charSelect = CharSelectConfig(
                        modDisplayName = name.ifBlank { "Hero Voices" },
                        modelGeoSymbol = "${sym}_geo",
                        iconFileName = "${sym}_icon.png"
                    )
                )
            )
        }
    }

    fun buildHumanoidRig(): List<GeoNode> = listOf(
        GeoNode(id = "bone_root", parentId = null, name = "root", type = GeoNodeType.SHADOW, meshShape = MeshShape.NONE, shadowRadius = 70),
        GeoNode(id = "bone_torso", parentId = "bone_root", name = "torso", type = GeoNodeType.ANIMATED_PART, offsetY = 58f, meshShape = MeshShape.CUBE, sizeX = 36f, sizeY = 44f, sizeZ = 24f, colorArgb = 0xFF38BDF8),
        GeoNode(id = "bone_head", parentId = "bone_torso", name = "head", type = GeoNodeType.ANIMATED_PART, offsetY = 38f, meshShape = MeshShape.SPHERE, sizeX = 32f, sizeY = 32f, sizeZ = 32f, colorArgb = 0xFFFDBA74),
        GeoNode(id = "bone_cap", parentId = "bone_head", name = "cap", type = GeoNodeType.DISPLAY_LIST, offsetY = 14f, meshShape = MeshShape.CYLINDER, sizeX = 34f, sizeY = 12f, sizeZ = 38f, colorArgb = 0xFFF43F5E),
        GeoNode(id = "bone_arm_l", parentId = "bone_torso", name = "left_arm", type = GeoNodeType.ANIMATED_PART, offsetX = -26f, offsetY = 14f, meshShape = MeshShape.CUBE, sizeX = 14f, sizeY = 38f, sizeZ = 14f, colorArgb = 0xFFEF4444),
        GeoNode(id = "bone_arm_r", parentId = "bone_torso", name = "right_arm", type = GeoNodeType.ANIMATED_PART, offsetX = 26f, offsetY = 14f, meshShape = MeshShape.CUBE, sizeX = 14f, sizeY = 38f, sizeZ = 14f, colorArgb = 0xFFEF4444),
        GeoNode(id = "bone_leg_l", parentId = "bone_torso", name = "left_leg", type = GeoNodeType.ANIMATED_PART, offsetX = -11f, offsetY = -36f, meshShape = MeshShape.CUBE, sizeX = 15f, sizeY = 36f, sizeZ = 16f, colorArgb = 0xFF1D4ED8),
        GeoNode(id = "bone_leg_r", parentId = "bone_torso", name = "right_leg", type = GeoNodeType.ANIMATED_PART, offsetX = 11f, offsetY = -36f, meshShape = MeshShape.CUBE, sizeX = 15f, sizeY = 36f, sizeZ = 16f, colorArgb = 0xFF1D4ED8)
    )

    fun buildMotionClip(nodes: List<GeoNode>, preset: MotionPreset, name: String? = null): AnimationClip {
        val byName = { keyword: String -> nodes.firstOrNull { it.name.contains(keyword, ignoreCase = true) }?.id }
        val torso = byName("torso") ?: nodes.firstOrNull()?.id
        val head = byName("head")
        val armL = byName("left_arm")
        val armR = byName("right_arm")
        val legL = byName("left_leg")
        val legR = byName("right_leg")
        val core = byName("core") ?: nodes.lastOrNull()?.id
        val tracks = mutableMapOf<String, List<Keyframe>>()

        when (preset) {
            MotionPreset.IDLE -> {
                torso?.let {
                    tracks[it] = listOf(
                        Keyframe(0, rx = 0f, ty = 0f),
                        Keyframe(15, rx = 4f, ty = 4f),
                        Keyframe(30, rx = 0f, ty = 0f)
                    )
                }
                head?.let {
                    tracks[it] = listOf(Keyframe(0, rx = -2f), Keyframe(15, rx = 3f), Keyframe(30, rx = -2f))
                }
                armL?.let {
                    tracks[it] = listOf(Keyframe(0, rz = 12f), Keyframe(15, rz = 18f), Keyframe(30, rz = 12f))
                }
                armR?.let {
                    tracks[it] = listOf(Keyframe(0, rz = -12f), Keyframe(15, rz = -18f), Keyframe(30, rz = -12f))
                }
                return AnimationClip(name = name ?: "anim_idle", loopEnd = 30, flags = AnimFlags.LOOP or AnimFlags.VERT_TRANS, tracks = tracks)
            }
            MotionPreset.WALK -> {
                torso?.let {
                    tracks[it] = listOf(
                        Keyframe(0, rx = 6f, ry = -6f, ty = 0f),
                        Keyframe(8, rx = 8f, ry = 0f, ty = 6f),
                        Keyframe(16, rx = 6f, ry = 6f, ty = 0f),
                        Keyframe(24, rx = 8f, ry = 0f, ty = 6f),
                        Keyframe(32, rx = 6f, ry = -6f, ty = 0f)
                    )
                }
                armL?.let {
                    tracks[it] = listOf(Keyframe(0, rx = 38f), Keyframe(16, rx = -38f), Keyframe(32, rx = 38f))
                }
                armR?.let {
                    tracks[it] = listOf(Keyframe(0, rx = -38f), Keyframe(16, rx = 38f), Keyframe(32, rx = -38f))
                }
                legL?.let {
                    tracks[it] = listOf(Keyframe(0, rx = -40f), Keyframe(16, rx = 40f), Keyframe(32, rx = -40f))
                }
                legR?.let {
                    tracks[it] = listOf(Keyframe(0, rx = 40f), Keyframe(16, rx = -40f), Keyframe(32, rx = 40f))
                }
                return AnimationClip(name = name ?: "anim_walk", loopEnd = 32, flags = AnimFlags.LOOP or AnimFlags.VERT_TRANS, tracks = tracks)
            }
            MotionPreset.JUMP -> {
                torso?.let {
                    tracks[it] = listOf(
                        Keyframe(0, rx = 18f, ty = -10f),
                        Keyframe(10, rx = -8f, ty = 46f),
                        Keyframe(20, rx = 10f, ty = 12f),
                        Keyframe(28, rx = 0f, ty = 0f)
                    )
                }
                armL?.let {
                    tracks[it] = listOf(Keyframe(0, rx = 25f), Keyframe(10, rx = -135f, rz = 20f), Keyframe(28, rx = 0f, rz = 8f))
                }
                armR?.let {
                    tracks[it] = listOf(Keyframe(0, rx = 25f), Keyframe(10, rx = -110f, rz = -20f), Keyframe(28, rx = 0f, rz = -8f))
                }
                legL?.let {
                    tracks[it] = listOf(Keyframe(0, rx = -15f), Keyframe(10, rx = -45f), Keyframe(28, rx = 0f))
                }
                legR?.let {
                    tracks[it] = listOf(Keyframe(0, rx = -10f), Keyframe(10, rx = 30f), Keyframe(28, rx = 0f))
                }
                return AnimationClip(name = name ?: "anim_jump", loopEnd = 28, flags = AnimFlags.NOLOOP or AnimFlags.VERT_TRANS, tracks = tracks)
            }
            MotionPreset.WAVE -> {
                armR?.let {
                    tracks[it] = listOf(
                        Keyframe(0, rz = -125f, rx = -10f),
                        Keyframe(8, rz = -155f, rx = -10f),
                        Keyframe(16, rz = -115f, rx = -10f),
                        Keyframe(24, rz = -155f, rx = -10f),
                        Keyframe(32, rz = -125f, rx = -10f)
                    )
                }
                head?.let {
                    tracks[it] = listOf(Keyframe(0, rz = 6f), Keyframe(16, rz = -6f), Keyframe(32, rz = 6f))
                }
                return AnimationClip(name = name ?: "anim_wave", loopEnd = 32, flags = AnimFlags.LOOP, tracks = tracks)
            }
            MotionPreset.SPIN -> {
                core?.let {
                    tracks[it] = listOf(
                        Keyframe(0, ry = 0f, ty = 0f),
                        Keyframe(20, ry = 180f, ty = 14f),
                        Keyframe(40, ry = 360f, ty = 0f)
                    )
                }
                return AnimationClip(name = name ?: "anim_spin", loopEnd = 40, flags = AnimFlags.LOOP or AnimFlags.VERT_TRANS, tracks = tracks)
            }
        }
    }

    fun applyVoicePreset(pack: VoicePackDocument, preset: VoicePreset): VoicePackDocument {
        val base = defaultVoiceSlots()
        return pack.copy(
            presetName = preset.label,
            slots = base.map { slot ->
                if (slot.isCustomImport) slot
                else slot.copy(
                    synth = slot.synth.copy(
                        waveform = if (slot.soundConst == "CHAR_SOUND_SNORING1") SynthWaveform.NOISE else preset.wave,
                        startFreqHz = (slot.synth.startFreqHz * preset.pitchMult).coerceIn(70f, 1800f),
                        endFreqHz = (slot.synth.endFreqHz * preset.pitchMult).coerceIn(60f, 2200f),
                        vibratoDepth = preset.vibDepth
                    )
                )
            }
        )
    }
}
