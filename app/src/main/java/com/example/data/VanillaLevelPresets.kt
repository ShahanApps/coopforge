package com.example.data

enum class VanillaCategory(val label: String) {
    MAIN("Main (15)"),
    CASTLE("Castle (4)"),
    BOWSER("Bowser (6)"),
    CAPS("Caps (3)"),
    SECRET("Secret (4)")
}

data class VanillaLevelPreset(
    val id: String,
    val name: String,
    val courseCode: String,
    val category: VanillaCategory,
    val subtitle: String,
    val levelId: String,
    val musicSeq: String,
    val skyboxId: String,
    val accentArgb: Long,
    val builder: () -> LevelDocument
)

private fun plat(
    name: String,
    x: Float,
    y: Float,
    z: Float,
    w: Float,
    h: Float,
    d: Float,
    surf: SurfaceType = SurfaceType.DEFAULT,
    shape: PlatformShape = PlatformShape.BOX,
    colorOverride: Long? = null
) = TerrainPlatform(
    name = name,
    x = x,
    y = y,
    z = z,
    width = w,
    height = h,
    depth = d,
    surface = surf,
    colorArgb = colorOverride ?: surf.defaultColor,
    shape = shape
)

private fun obj(
    name: String,
    modelId: String,
    bhv: String,
    x: Float,
    y: Float,
    z: Float,
    params: Long = 0L
) = LevelObject(
    name = name,
    modelId = modelId,
    behavior = bhv,
    x = x,
    y = y,
    z = z,
    bhvParams = params
)

private fun sharp(
    name: String,
    minX: Float,
    minY: Float,
    minZ: Float,
    maxX: Float,
    maxY: Float,
    maxZ: Float
) = NoSmoothZone(
    name = name,
    minX = minX,
    minY = minY,
    minZ = minZ,
    maxX = maxX,
    maxY = maxY,
    maxZ = maxZ,
    enabled = true,
    protectTexture = true,
    protectGeometry = true
)

private fun levelDoc(
    levelId: String,
    music: String,
    sky: String,
    ambient: Long,
    spawn: Vec3Data = Vec3Data(0f, 120f, 1080f),
    platforms: List<TerrainPlatform>,
    objects: List<LevelObject>,
    warps: List<WarpNode> = listOf(WarpNode(id = 0x0A, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x0A)),
    zones: List<NoSmoothZone> = emptyList()
) = LevelDocument(
    levelId = levelId,
    areaId = 1,
    musicSeq = music,
    skyboxId = sky,
    ambientColorArgb = ambient,
    marioSpawn = spawn,
    platforms = platforms,
    objects = objects,
    warps = warps,
    noSmoothZones = zones
)

/**
 * Stylized, recognizable multi-tier architectural reconstructions of all 32 vanilla SM64 courses.
 * Oriented with +Z at spawn facing -Z north toward each course's iconic landmarks.
 * Exact retail Nintendo ROM meshes are never bundled; users can paste decomp C source for 1:1 geometry.
 */
object VanillaLevelPresets {
    val all: List<VanillaLevelPreset> = listOf(
        // ==================== MAIN COURSES (15) ====================
        VanillaLevelPreset(
            "bob", "Bob-omb Battlefield", "C1", VanillaCategory.MAIN,
            "Start meadow, gate bridge, Chomp field, spiral mountain & sky island",
            "LEVEL_BOB", "SEQ_LEVEL_GRASS", "BACKGROUND_OCEAN_SKY", 0xFF22C55E
        ) {
            levelDoc(
                "LEVEL_BOB", "SEQ_LEVEL_GRASS", "BACKGROUND_OCEAN_SKY", 0xFF38BDF8,
                spawn = Vec3Data(-380f, 120f, 1180f),
                platforms = listOf(
                    plat("Start Meadow", -220f, 0f, 1120f, 920f, 100f, 640f, SurfaceType.GRASS),
                    plat("Gate Post W", -260f, 180f, 820f, 120f, 180f, 120f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF94A3B8),
                    plat("Gate Post E", 100f, 180f, 820f, 120f, 180f, 120f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF94A3B8),
                    plat("Stone Bridge", -80f, 30f, 480f, 300f, 60f, 640f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFB08968),
                    plat("Bob-omb Field", 0f, 0f, -120f, 1280f, 100f, 680f, SurfaceType.GRASS),
                    plat("Chomp Clearing", 760f, 40f, 200f, 520f, 100f, 620f, SurfaceType.SAND),
                    plat("Chomp Stump", 780f, 100f, 180f, 110f, 60f, 110f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF8D6E63),
                    plat("Teeter Bridge", 560f, 90f, -440f, 260f, 40f, 460f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFB08968),
                    plat("Mountain Base", -360f, 160f, -720f, 860f, 160f, 760f, SurfaceType.GRASS, PlatformShape.BOX, 0xFF4D7C0F),
                    plat("Ramp Tier 1", 200f, 160f, -660f, 320f, 160f, 380f, SurfaceType.DEFAULT, PlatformShape.RAMP_W, 0xFF78716C),
                    plat("Mountain Tier 2", -460f, 320f, -860f, 620f, 160f, 620f, SurfaceType.GRASS, PlatformShape.BOX, 0xFF3F6212),
                    plat("Ramp Tier 2", -460f, 320f, -440f, 240f, 160f, 280f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFF78716C),
                    plat("Summit Ring", -460f, 480f, -880f, 460f, 160f, 460f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF6B7280),
                    plat("Summit Flag Peak", -460f, 580f, -880f, 140f, 100f, 140f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFFDC2626),
                    plat("Floating Island", 840f, 420f, -920f, 440f, 140f, 440f, SurfaceType.GRASS, PlatformShape.CYLINDER, 0xFF16A34A)
                ),
                objects = listOf(
                    obj("Bob-omb Buddy", "MODEL_BOBOMB_BUDDY", "bhvBobombBuddy", 60f, 45f, 1040f),
                    obj("Goomba 1", "MODEL_GOOMBA", "bhvGoomba", -320f, 40f, -60f),
                    obj("Goomba 2", "MODEL_GOOMBA", "bhvGoomba", 140f, 40f, -180f),
                    obj("Black Bob-omb", "MODEL_BLACK_BOBOMB", "bhvBobomb", 760f, 80f, 260f),
                    obj("Bridge Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", -80f, 90f, 480f),
                    obj("Island Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", 840f, 490f, -920f),
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", 840f, 490f, -790f),
                    obj("King Bob-omb Star", "MODEL_STAR", "bhvStar", -460f, 660f, -880f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0A), WarpNode(0xF0, "LEVEL_CASTLE", 1, 0x32, true)),
                zones = listOf(sharp("Stone Bridge & Gate", -320f, -40f, 140f, 180f, 220f, 880f))
            )
        },
        VanillaLevelPreset(
            "wf", "Whomp's Fortress", "C2", VanillaCategory.MAIN,
            "Brick ramp, plank bridge, Thwomp wall, grass balcony & multi-tier tower",
            "LEVEL_WF", "SEQ_LEVEL_GRASS", "BACKGROUND_BELOW_CLOUDS", 0xFF94A3B8
        ) {
            levelDoc(
                "LEVEL_WF", "SEQ_LEVEL_GRASS", "BACKGROUND_BELOW_CLOUDS", 0xFF94A3B8,
                spawn = Vec3Data(0f, 120f, 1140f),
                platforms = listOf(
                    plat("Entry Courtyard", 0f, 0f, 1080f, 760f, 120f, 620f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF94A3B8),
                    plat("Entry Slope", 0f, 140f, 560f, 340f, 140f, 420f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFFCBD5E1),
                    plat("Spinning Plank", 0f, 140f, 180f, 260f, 40f, 360f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFB08968),
                    plat("Main Fortress Deck", 0f, 160f, -340f, 1180f, 220f, 740f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF9CA3AF),
                    plat("Ramp to Upper", -420f, 300f, -240f, 280f, 140f, 380f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFFCBD5E1),
                    plat("Thwomp Alley", 520f, 300f, -400f, 320f, 140f, 620f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF64748B),
                    plat("Piranha Ledge", -640f, 300f, -460f, 360f, 120f, 480f, SurfaceType.GRASS),
                    plat("Whomp Arena", 0f, 340f, -860f, 880f, 180f, 580f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF94A3B8),
                    plat("Central Tower Base", 0f, 620f, -920f, 380f, 280f, 380f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFCBD5E1),
                    plat("Tower Turret", 0f, 760f, -920f, 300f, 140f, 300f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFE2E8F0),
                    plat("Tower Roof", 0f, 860f, -920f, 240f, 100f, 240f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFF991B1B),
                    plat("Floating Island", -860f, 520f, -260f, 380f, 120f, 380f, SurfaceType.GRASS, PlatformShape.CYLINDER),
                    plat("Cannon Slab", 620f, 160f, 540f, 360f, 120f, 360f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF64748B)
                ),
                objects = listOf(
                    obj("Thwomp 1", "MODEL_THWOMP", "bhvThwomp", 520f, 390f, -320f),
                    obj("Thwomp 2", "MODEL_THWOMP", "bhvThwomp", 520f, 390f, -560f),
                    obj("Wing Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", -860f, 590f, -260f),
                    obj("Blue Coin", "MODEL_BLUE_COIN", "bhvBlueCoin", -640f, 360f, -460f),
                    obj("Tower Star", "MODEL_STAR", "bhvStar", 0f, 940f, -920f),
                    obj("Whomp Star", "MODEL_STAR", "bhvStar", 0f, 440f, -860f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0B)),
                zones = listOf(sharp("Fortress Ramp & Plank", -220f, 20f, -20f, 220f, 220f, 760f))
            )
        },
        VanillaLevelPreset(
            "jrb", "Jolly Roger Bay", "C3", VanillaCategory.MAIN,
            "Shoreline cliffs, wooden pier, deep cove, rock pillars & sunken ship",
            "LEVEL_JRB", "SEQ_LEVEL_WATER", "BACKGROUND_ABOVE_CLOUDS", 0xFF0EA5E9
        ) {
            levelDoc(
                "LEVEL_JRB", "SEQ_LEVEL_WATER", "BACKGROUND_ABOVE_CLOUDS", 0xFF0EA5E9,
                spawn = Vec3Data(0f, 140f, 1140f),
                platforms = listOf(
                    plat("Sandy Beach", 0f, 40f, 1080f, 1160f, 120f, 560f, SurfaceType.SAND),
                    plat("Beach Slope", 0f, 40f, 660f, 720f, 120f, 320f, SurfaceType.SAND, PlatformShape.RAMP_S),
                    plat("Wooden Pier", -180f, 90f, 560f, 260f, 40f, 560f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF92400E),
                    plat("Deep Bay Water", 0f, -60f, -140f, 1680f, 80f, 1480f, SurfaceType.WATER),
                    plat("Sand Floor", 0f, -260f, -140f, 1680f, 80f, 1480f, SurfaceType.SAND, PlatformShape.BOX, 0xFFA16207),
                    plat("Sea Pillar W", -580f, 180f, -20f, 220f, 420f, 220f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF64748B),
                    plat("Sea Pillar NW", -420f, 240f, -480f, 240f, 480f, 240f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF475569),
                    plat("Cliff Overhang", 680f, 260f, 420f, 380f, 240f, 760f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF64748B),
                    plat("Ship Hull", 260f, -20f, -520f, 420f, 220f, 780f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF78350F),
                    plat("Ship Bow", 260f, 60f, -920f, 320f, 200f, 280f, SurfaceType.DEFAULT, PlatformShape.RAMP_S, 0xFF92400E),
                    plat("Ship Mast", 260f, 300f, -520f, 70f, 340f, 70f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF713F12),
                    plat("Grotto Island", -620f, 110f, -920f, 480f, 180f, 420f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF475569)
                ),
                objects = listOf(
                    obj("Signpost", "MODEL_WOODEN_SIGNPOST", "bhvMessagePanel", -260f, 80f, 980f),
                    obj("Blue Coin", "MODEL_BLUE_COIN", "bhvBlueCoin", -40f, 0f, -120f),
                    obj("Ship Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", 260f, 60f, -460f),
                    obj("Ship Star", "MODEL_STAR", "bhvStar", 260f, 360f, -520f),
                    obj("Pillar Star", "MODEL_STAR", "bhvStar", -420f, 320f, -480f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0C))
            )
        },
        VanillaLevelPreset(
            "ccm", "Cool, Cool Mountain", "C4", VanillaCategory.MAIN,
            "Cabin peak, steep snow chute, ice bridge, snowman ledge & base cabin",
            "LEVEL_CCM", "SEQ_LEVEL_SNOW", "BACKGROUND_SNOW_MOUNTAINS", 0xFF38BDF8
        ) {
            levelDoc(
                "LEVEL_CCM", "SEQ_LEVEL_SNOW", "BACKGROUND_SNOW_MOUNTAINS", 0xFF7DD3FC,
                spawn = Vec3Data(0f, 660f, 1020f),
                platforms = listOf(
                    plat("Summit Ridge", 0f, 540f, 960f, 720f, 140f, 580f, SurfaceType.SLIPPERY, PlatformShape.BOX, 0xFFE0F2FE),
                    plat("Log Cabin", -220f, 680f, 1020f, 260f, 140f, 260f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF78350F),
                    plat("Cabin Roof", -220f, 770f, 1020f, 300f, 90f, 300f, SurfaceType.SLIPPERY, PlatformShape.PYRAMID, 0xFFBAE6FD),
                    plat("Slide Ramp Upper", 0f, 540f, 460f, 360f, 220f, 440f, SurfaceType.SLIPPERY, PlatformShape.RAMP_S, 0xFF7DD3FC),
                    plat("Ice Bridge", 340f, 320f, 40f, 520f, 60f, 280f, SurfaceType.SLIPPERY, PlatformShape.BOX, 0xFF38BDF8),
                    plat("Mid Snow Shelf", 0f, 320f, -180f, 940f, 160f, 560f, SurfaceType.SLIPPERY, PlatformShape.BOX, 0xFFE0F2FE),
                    plat("Headless Snowman", -460f, 440f, -180f, 200f, 180f, 200f, SurfaceType.SLIPPERY, PlatformShape.CYLINDER, 0xFFF8FAFC),
                    plat("Slide Ramp Lower", -140f, 320f, -640f, 360f, 240f, 480f, SurfaceType.SLIPPERY, PlatformShape.RAMP_S, 0xFF7DD3FC),
                    plat("Base Tundra", 0f, 80f, -980f, 1280f, 140f, 640f, SurfaceType.SLIPPERY, PlatformShape.BOX, 0xFFE0F2FE),
                    plat("Snowman Base", 420f, 200f, -960f, 260f, 140f, 260f, SurfaceType.SLIPPERY, PlatformShape.CYLINDER, 0xFFF8FAFC),
                    plat("Base Cabin", -420f, 180f, -980f, 280f, 120f, 280f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF78350F),
                    plat("Void Chasm", 880f, -240f, -620f, 480f, 40f, 620f, SurfaceType.DEATH_PLANE)
                ),
                objects = listOf(
                    obj("1-Up", "MODEL_1UP", "bhv1Up", 420f, 270f, -960f),
                    obj("Bridge Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", 340f, 380f, 40f),
                    obj("Blue Coin", "MODEL_BLUE_COIN", "bhvBlueCoin", -460f, 510f, -180f),
                    obj("Cabin Star", "MODEL_STAR", "bhvStar", -420f, 280f, -980f),
                    obj("Slide Star", "MODEL_STAR", "bhvStar", 0f, 180f, -980f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0D)),
                zones = listOf(sharp("Crisp Ice Bridge", 80f, 240f, -120f, 600f, 380f, 200f))
            )
        },
        VanillaLevelPreset(
            "bbh", "Big Boo's Haunt", "C5", VanillaCategory.MAIN,
            "Graveyard gates, mansion foyer, side wings, balcony & peaked attic roof",
            "LEVEL_BBH", "SEQ_LEVEL_SPOOKY", "BACKGROUND_HAUNTED", 0xFF8B5CF6
        ) {
            levelDoc(
                "LEVEL_BBH", "SEQ_LEVEL_SPOOKY", "BACKGROUND_HAUNTED", 0xFF6D28D9,
                spawn = Vec3Data(0f, 110f, 1140f),
                platforms = listOf(
                    plat("Graveyard Path", 0f, 0f, 1080f, 1280f, 100f, 560f, SurfaceType.GRASS, PlatformShape.BOX, 0xFF365314),
                    plat("Gate Pillar W", -260f, 220f, 840f, 110f, 220f, 110f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF334155),
                    plat("Gate Pillar E", 260f, 220f, 840f, 110f, 220f, 110f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF334155),
                    plat("Front Porch", 0f, 80f, 520f, 680f, 100f, 360f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF475569),
                    plat("Porch Stairs", 0f, 80f, 760f, 320f, 80f, 180f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFF64748B),
                    plat("Mansion Main Hall", 0f, 80f, -60f, 920f, 140f, 840f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF4B5563),
                    plat("West Shed", -680f, 100f, 160f, 360f, 160f, 440f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF374151),
                    plat("East Gazebo", 680f, 120f, 140f, 360f, 180f, 360f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF374151),
                    plat("Upper Balcony", 0f, 300f, -220f, 980f, 80f, 520f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF52525B),
                    plat("Grand Staircase", 0f, 300f, 120f, 260f, 220f, 280f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFF78350F),
                    plat("Attic Deck", 0f, 500f, -540f, 740f, 140f, 520f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF312E81),
                    plat("Haunted Spire", 0f, 660f, -540f, 440f, 160f, 440f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFF1E1B4B)
                ),
                objects = listOf(
                    obj("Big Boo", "MODEL_BOO", "bhvBoo", 0f, 190f, -60f),
                    obj("Porch Boo", "MODEL_BOO", "bhvBoo", -260f, 160f, 520f),
                    obj("Balcony Boo", "MODEL_BOO", "bhvBoo", 280f, 390f, -220f),
                    obj("Attic Red Coin", "MODEL_RED_COIN", "bhvRedCoin", 0f, 580f, -420f),
                    obj("Haunt Star", "MODEL_STAR", "bhvStar", 0f, 740f, -540f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE_COURTYARD", 1, 0x0B)),
                zones = listOf(sharp("Balcony Railings", -510f, 220f, -490f, 510f, 360f, 60f))
            )
        },
        VanillaLevelPreset(
            "hmc", "Hazy Maze Cave", "C6", VanillaCategory.MAIN,
            "Stone hub, rolling rock ramp, toxic mist pit & Dorrie's underground lake",
            "LEVEL_HMC", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_GREEN_SKY", 0xFF10B981
        ) {
            levelDoc(
                "LEVEL_HMC", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_GREEN_SKY", 0xFF10B981,
                spawn = Vec3Data(0f, 220f, 1020f),
                platforms = listOf(
                    plat("Entry Hub", 0f, 120f, 980f, 760f, 120f, 520f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF57534E),
                    plat("West Ramp", -520f, 120f, 460f, 320f, 140f, 520f, SurfaceType.DEFAULT, PlatformShape.RAMP_S, 0xFF78716C),
                    plat("Rolling Rock Hall", -520f, -20f, -120f, 640f, 100f, 680f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF57534E),
                    plat("Elevator Shaft", 420f, 140f, 360f, 360f, 120f, 360f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF44403C),
                    plat("Toxic Haze Floor", 480f, -120f, -380f, 960f, 60f, 960f, SurfaceType.BURNING, PlatformShape.BOX, 0xFF3F6212),
                    plat("Maze Island 1", 280f, 20f, -220f, 280f, 140f, 280f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF78716C),
                    plat("Maze Island 2", 680f, 80f, -540f, 320f, 180f, 320f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF78716C),
                    plat("Lake Water", -620f, -120f, -820f, 980f, 80f, 780f, SurfaceType.WATER),
                    plat("Metal Cap Door", -620f, 40f, -1120f, 380f, 160f, 240f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF475569),
                    plat("Cave Pillar", -620f, 180f, -720f, 140f, 260f, 140f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF57534E)
                ),
                objects = listOf(
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", -520f, 60f, -120f),
                    obj("Haze Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", 680f, 150f, -540f),
                    obj("Signpost", "MODEL_WOODEN_SIGNPOST", "bhvMessagePanel", -180f, 160f, 940f),
                    obj("Lake Star", "MODEL_STAR", "bhvStar", -620f, 280f, -720f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 3, 0x0A))
            )
        },
        VanillaLevelPreset(
            "lll", "Lethal Lava Land", "C7", VanillaCategory.MAIN,
            "Wide lava sea, sliding puzzle, grate bridge, bully arena & towering volcano",
            "LEVEL_LLL", "SEQ_LEVEL_HOT", "BACKGROUND_FLAMING_SKY", 0xFFF97316
        ) {
            levelDoc(
                "LEVEL_LLL", "SEQ_LEVEL_HOT", "BACKGROUND_FLAMING_SKY", 0xFFF97316,
                spawn = Vec3Data(0f, 160f, 980f),
                platforms = listOf(
                    plat("Lava Sea", 0f, -60f, 0f, 2400f, 60f, 2400f, SurfaceType.BURNING, PlatformShape.BOX, 0xFFEA580C),
                    plat("Entry Arch Pad", 0f, 60f, 940f, 680f, 120f, 440f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF44403C),
                    plat("Bowser Puzzle", -580f, 40f, 380f, 520f, 80f, 520f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF78350F),
                    plat("Roll Log Bridge", 560f, 60f, 460f, 560f, 60f, 220f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF57534E),
                    plat("Grate Bridge", 0f, 60f, 360f, 260f, 40f, 680f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF71717A),
                    plat("Bully Ring", 0f, 100f, -180f, 660f, 140f, 660f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF52525B),
                    plat("Tilting Island", 760f, 100f, -260f, 440f, 100f, 440f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF78716C),
                    plat("Volcano Base", -580f, 180f, -680f, 780f, 240f, 780f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFF292524),
                    plat("Volcano Peak", -580f, 440f, -680f, 360f, 280f, 360f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFF7C2D12),
                    plat("Crater Lip", -580f, 470f, -680f, 180f, 60f, 180f, SurfaceType.BURNING, PlatformShape.CYLINDER, 0xFFF97316),
                    plat("Wing Cap Island", 540f, 200f, -920f, 420f, 140f, 420f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF57534E)
                ),
                objects = listOf(
                    obj("Recovery Heart", "MODEL_HEART", "bhvRecoveryHeart", 0f, 130f, 640f),
                    obj("Red Coin 1", "MODEL_RED_COIN", "bhvRedCoin", -580f, 110f, 380f),
                    obj("Red Coin 2", "MODEL_RED_COIN", "bhvRedCoin", 0f, 170f, -180f),
                    obj("Wing Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", 540f, 270f, -920f),
                    obj("Volcano Star", "MODEL_STAR", "bhvStar", -580f, 560f, -680f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 3, 0x10)),
                zones = listOf(sharp("Grate Bridge Sharp", -160f, 0f, -20f, 160f, 140f, 740f))
            )
        },
        VanillaLevelPreset(
            "ssl", "Shifting Sand Land", "C8", VanillaCategory.MAIN,
            "Desert floor, oasis palm pool, 4 ancient pillars & massive stepped pyramid",
            "LEVEL_SSL", "SEQ_LEVEL_HOT", "BACKGROUND_DESERT", 0xFFEAB308
        ) {
            levelDoc(
                "LEVEL_SSL", "SEQ_LEVEL_HOT", "BACKGROUND_DESERT", 0xFFEAB308,
                spawn = Vec3Data(-540f, 120f, 1080f),
                platforms = listOf(
                    plat("Desert Dunes", 0f, 0f, 120f, 2200f, 100f, 2200f, SurfaceType.SAND, PlatformShape.BOX, 0xFFEAB308),
                    plat("Start Ruins", -540f, 80f, 1040f, 520f, 80f, 440f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFD6D3D1),
                    plat("Oasis Pool", -640f, 12f, 280f, 560f, 40f, 560f, SurfaceType.WATER),
                    plat("Pillar NW", -360f, 280f, -680f, 150f, 280f, 150f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFFDE68A),
                    plat("Pillar NE", 640f, 280f, -680f, 150f, 280f, 150f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFFDE68A),
                    plat("Pillar SW", -360f, 280f, 240f, 150f, 280f, 150f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFFDE68A),
                    plat("Pillar SE", 640f, 280f, 240f, 150f, 280f, 150f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFFDE68A),
                    plat("Pyramid Base", 140f, 140f, -220f, 880f, 140f, 880f, SurfaceType.SAND, PlatformShape.BOX, 0xFFCA8A04),
                    plat("Pyramid Tier 2", 140f, 280f, -220f, 660f, 140f, 660f, SurfaceType.SAND, PlatformShape.BOX, 0xFFD97706),
                    plat("Pyramid Tier 3", 140f, 420f, -220f, 440f, 140f, 440f, SurfaceType.SAND, PlatformShape.BOX, 0xFFB45309),
                    plat("Pyramid Apex", 140f, 620f, -220f, 340f, 200f, 340f, SurfaceType.SAND, PlatformShape.PYRAMID, 0xFFF59E0B),
                    plat("Shrine Wall", 620f, 140f, 860f, 520f, 140f, 280f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFD6D3D1)
                ),
                objects = listOf(
                    obj("Oasis Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", -640f, 70f, 280f),
                    obj("Goomba", "MODEL_GOOMBA", "bhvGoomba", -380f, 50f, 820f),
                    obj("Klepto Star", "MODEL_STAR", "bhvStar", 640f, 340f, -680f),
                    obj("Pyramid Star", "MODEL_STAR", "bhvStar", 140f, 710f, -220f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 3, 0x11)),
                zones = listOf(sharp("Pyramid Corners", -320f, 80f, -720f, 620f, 640f, 260f))
            )
        },
        VanillaLevelPreset(
            "ddd", "Dire, Dire Docks", "C9", VanillaCategory.MAIN,
            "Submerged cavern, whirlpool basin, arch tunnel, Bowser sub dock & catwalk",
            "LEVEL_DDD", "SEQ_LEVEL_WATER", "BACKGROUND_OCEAN_SKY", 0xFF0284C7
        ) {
            levelDoc(
                "LEVEL_DDD", "SEQ_LEVEL_WATER", "BACKGROUND_OCEAN_SKY", 0xFF0284C7,
                spawn = Vec3Data(0f, 160f, 1140f),
                platforms = listOf(
                    plat("Dock Entry", 0f, 80f, 1120f, 740f, 120f, 440f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF475569),
                    plat("Outer Basin", 0f, -80f, 440f, 1460f, 80f, 960f, SurfaceType.WATER),
                    plat("Basin Floor", 0f, -320f, 440f, 1460f, 80f, 960f, SurfaceType.SAND, PlatformShape.BOX, 0xFF0C4A6E),
                    plat("Whirlpool Ring", 0f, -290f, 440f, 420f, 60f, 420f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF1E3A8A),
                    plat("Tunnel Wall W", -420f, 120f, -120f, 340f, 320f, 360f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF334155),
                    plat("Tunnel Wall E", 420f, 120f, -120f, 340f, 320f, 360f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF334155),
                    plat("Submarine Dock", 0f, -80f, -820f, 1520f, 80f, 1020f, SurfaceType.WATER),
                    plat("Dock Floor", 0f, -320f, -820f, 1520f, 80f, 1020f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF1E293B),
                    plat("Bowser Sub Body", 0f, 60f, -820f, 280f, 200f, 780f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF334155),
                    plat("Bowser Sub Tower", 0f, 180f, -720f, 160f, 120f, 220f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF475569),
                    plat("Upper Catwalk", 0f, 260f, -1180f, 1260f, 60f, 280f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF64748B)
                ),
                objects = listOf(
                    obj("Blue Coin", "MODEL_BLUE_COIN", "bhvBlueCoin", 0f, 0f, 440f),
                    obj("Sub Star", "MODEL_STAR", "bhvStar", 0f, 270f, -720f),
                    obj("Catwalk Star", "MODEL_STAR", "bhvStar", 0f, 340f, -1180f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 3, 0x12)),
                zones = listOf(sharp("Catwalk Poles", -650f, 200f, -1340f, 650f, 340f, -1020f))
            )
        },
        VanillaLevelPreset(
            "sl", "Snowman's Land", "C10", VanillaCategory.MAIN,
            "Frozen pond, huge 3-tier snowman, igloo hill, shell ramp & chill plateau",
            "LEVEL_SL", "SEQ_LEVEL_SNOW", "BACKGROUND_SNOW_MOUNTAINS", 0xFF7DD3FC
        ) {
            levelDoc(
                "LEVEL_SL", "SEQ_LEVEL_SNOW", "BACKGROUND_SNOW_MOUNTAINS", 0xFFBAE6FD,
                spawn = Vec3Data(0f, 110f, 1120f),
                platforms = listOf(
                    plat("Snow Rim", 0f, 0f, 1080f, 1180f, 100f, 540f, SurfaceType.SLIPPERY, PlatformShape.BOX, 0xFFF1F5F9),
                    plat("Frozen Pond", 0f, -40f, 360f, 1280f, 60f, 920f, SurfaceType.WATER, PlatformShape.BOX, 0xFF38BDF8),
                    plat("Snowbank W", -780f, 120f, 240f, 440f, 180f, 980f, SurfaceType.SLIPPERY, PlatformShape.BOX, 0xFFE0F2FE),
                    plat("Igloo Dome", -780f, 240f, -20f, 320f, 160f, 320f, SurfaceType.SLIPPERY, PlatformShape.PYRAMID, 0xFFF8FAFC),
                    plat("Snowman Body", 0f, 220f, -440f, 760f, 260f, 760f, SurfaceType.SLIPPERY, PlatformShape.CYLINDER, 0xFFF8FAFC),
                    plat("Snowman Slope", 0f, 220f, 40f, 280f, 240f, 320f, SurfaceType.SLIPPERY, PlatformShape.RAMP_N, 0xFFBAE6FD),
                    plat("Snowman Head", 0f, 460f, -440f, 460f, 240f, 460f, SurfaceType.SLIPPERY, PlatformShape.CYLINDER, 0xFFFFFFFF),
                    plat("Snowman Hat", 0f, 600f, -440f, 260f, 140f, 260f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF1E293B),
                    plat("Ice Maze Block", 760f, 120f, 180f, 460f, 180f, 760f, SurfaceType.SLIPPERY, PlatformShape.BOX, 0xFF7DD3FC),
                    plat("Chill Deck", 760f, 220f, -580f, 460f, 140f, 520f, SurfaceType.SLIPPERY, PlatformShape.BOX, 0xFFE0F2FE)
                ),
                objects = listOf(
                    obj("Ice Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", 0f, 50f, 460f),
                    obj("Igloo 1-Up", "MODEL_1UP", "bhv1Up", -780f, 320f, -20f),
                    obj("Bully Star", "MODEL_STAR", "bhvStar", 760f, 300f, -580f),
                    obj("Snowman Peak Star", "MODEL_STAR", "bhvStar", 0f, 700f, -440f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 2, 0x0A))
            )
        },
        VanillaLevelPreset(
            "wdw", "Wet-Dry World", "C11", VanillaCategory.MAIN,
            "Multi-level flooded plaza, stone pillars, floating platforms & rooftop cage",
            "LEVEL_WDW", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_GREEN_SKY", 0xFF14B8A6
        ) {
            levelDoc(
                "LEVEL_WDW", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_GREEN_SKY", 0xFF14B8A6,
                spawn = Vec3Data(0f, 260f, 980f),
                platforms = listOf(
                    plat("Start Deck", 0f, 180f, 980f, 760f, 120f, 440f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF94A3B8),
                    plat("Water Plaza", 0f, -40f, 0f, 1760f, 80f, 1760f, SurfaceType.WATER),
                    plat("Plaza Floor", 0f, -140f, 0f, 1760f, 80f, 1760f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF475569),
                    plat("Entry Ramp", 0f, 180f, 520f, 300f, 200f, 460f, SurfaceType.DEFAULT, PlatformShape.RAMP_S, 0xFFCBD5E1),
                    plat("Tower NW", -560f, 240f, -560f, 320f, 360f, 320f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF64748B),
                    plat("Tower NE", 560f, 340f, -560f, 320f, 460f, 320f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF64748B),
                    plat("Checker Step", -480f, 120f, 240f, 320f, 240f, 320f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF94A3B8),
                    plat("Arrow Ledge", 460f, 220f, 180f, 440f, 140f, 380f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF94A3B8),
                    plat("Center Island", 0f, 100f, -40f, 460f, 220f, 460f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFCBD5E1),
                    plat("Top Roof", 0f, 440f, -760f, 740f, 120f, 460f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF94A3B8)
                ),
                objects = listOf(
                    obj("Chuckya", "MODEL_CHUCKYA", "bhvGoomba", 460f, 290f, 180f),
                    obj("Arrow Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", -480f, 190f, 240f),
                    obj("Town Star", "MODEL_STAR", "bhvStar", 0f, 520f, -760f),
                    obj("Mid Star", "MODEL_STAR", "bhvStar", 0f, 180f, -40f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 2, 0x0B)),
                zones = listOf(sharp("Checker Block Edges", -660f, -20f, 60f, -300f, 260f, 420f))
            )
        },
        VanillaLevelPreset(
            "ttm", "Tall, Tall Mountain", "C12", VanillaCategory.MAIN,
            "Steep spiral cliff tiers, mushroom caps, waterfall log & cloud summit",
            "LEVEL_TTM", "SEQ_LEVEL_GRASS", "BACKGROUND_BELOW_CLOUDS", 0xFF4ADE80
        ) {
            levelDoc(
                "LEVEL_TTM", "SEQ_LEVEL_GRASS", "BACKGROUND_BELOW_CLOUDS", 0xFF4ADE80,
                spawn = Vec3Data(0f, 110f, 1140f),
                platforms = listOf(
                    plat("Base Ledge", 0f, 0f, 1080f, 920f, 140f, 560f, SurfaceType.GRASS),
                    plat("Mushroom W", -720f, 80f, 460f, 340f, 100f, 340f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFEF4444),
                    plat("Spiral Tier 1", 460f, 160f, 520f, 520f, 160f, 520f, SurfaceType.GRASS),
                    plat("Ramp 1", 280f, 160f, 920f, 320f, 160f, 320f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFF78716C),
                    plat("Waterfall Strip", 680f, 260f, -20f, 260f, 360f, 480f, SurfaceType.WATER),
                    plat("Mountain Core", -40f, 300f, -120f, 860f, 340f, 860f, SurfaceType.GRASS, PlatformShape.CYLINDER, 0xFF4D7C0F),
                    plat("Spiral Tier 2", -480f, 380f, -380f, 460f, 160f, 460f, SurfaceType.GRASS),
                    plat("Log Bridge", 480f, 380f, -520f, 220f, 40f, 560f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF78350F),
                    plat("Upper Slope", -220f, 520f, -720f, 320f, 180f, 380f, SurfaceType.DEFAULT, PlatformShape.RAMP_E, 0xFF78716C),
                    plat("Summit Peak", -40f, 620f, -160f, 520f, 220f, 520f, SurfaceType.GRASS, PlatformShape.CYLINDER, 0xFF22C55E),
                    plat("Ukiki Spire", -40f, 740f, -160f, 220f, 120f, 220f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFF84CC16)
                ),
                objects = listOf(
                    obj("Mushroom Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", -720f, 150f, 460f),
                    obj("Waterfall Star", "MODEL_STAR", "bhvStar", 480f, 460f, -520f),
                    obj("Peak Star", "MODEL_STAR", "bhvStar", -40f, 820f, -160f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 2, 0x0C)),
                zones = listOf(sharp("Log Bridge Crisp", 350f, 320f, -820f, 610f, 440f, -220f))
            )
        },
        VanillaLevelPreset(
            "thi", "Tiny-Huge Island", "C13", VanillaCategory.MAIN,
            "Beach lagoon, wooden plank, sloped green hill, Wiggler cave peak & pipe pad",
            "LEVEL_THI", "SEQ_LEVEL_GRASS", "BACKGROUND_OCEAN_SKY", 0xFF34D399
        ) {
            levelDoc(
                "LEVEL_THI", "SEQ_LEVEL_GRASS", "BACKGROUND_OCEAN_SKY", 0xFF34D399,
                spawn = Vec3Data(0f, 110f, 1080f),
                platforms = listOf(
                    plat("Beach Shore", 0f, 0f, 1020f, 1180f, 100f, 520f, SurfaceType.SAND),
                    plat("Lagoon Cove", -660f, -40f, 280f, 660f, 80f, 960f, SurfaceType.WATER),
                    plat("Plank Dock", -240f, 50f, 540f, 220f, 40f, 460f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF92400E),
                    plat("Island Hill Base", 140f, 160f, 120f, 1020f, 180f, 940f, SurfaceType.GRASS),
                    plat("Hill Ramp", 320f, 160f, 680f, 320f, 160f, 320f, SurfaceType.GRASS, PlatformShape.RAMP_N),
                    plat("Goomba Plateau", 420f, 320f, -380f, 640f, 160f, 620f, SurfaceType.GRASS),
                    plat("Warp Pipe", -360f, 240f, -480f, 160f, 140f, 160f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF15803D),
                    plat("Wiggler Peak", 140f, 480f, -140f, 520f, 180f, 520f, SurfaceType.GRASS, PlatformShape.PYRAMID, 0xFF16A34A),
                    plat("Tiny Island", -680f, 120f, -720f, 460f, 140f, 420f, SurfaceType.GRASS, PlatformShape.CYLINDER)
                ),
                objects = listOf(
                    obj("Huge Goomba", "MODEL_GOOMBA", "bhvGoomba", 420f, 380f, -380f),
                    obj("Koopa", "MODEL_KOOPA_WITH_SHELL", "bhvKoopa", 120f, 220f, 260f),
                    obj("Island Star", "MODEL_STAR", "bhvStar", 140f, 580f, -140f),
                    obj("Pipe Star", "MODEL_STAR", "bhvStar", -680f, 210f, -720f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 2, 0x0D))
            )
        },
        VanillaLevelPreset(
            "ttc", "Tick Tock Clock", "C14", VanillaCategory.MAIN,
            "Tall vertical clock shaft with round gears, hands, pendulum beam & peak",
            "LEVEL_TTC", "SEQ_LEVEL_SLIDE", "BACKGROUND_GREEN_SKY", 0xFFF59E0B
        ) {
            levelDoc(
                "LEVEL_TTC", "SEQ_LEVEL_SLIDE", "BACKGROUND_GREEN_SKY", 0xFFF59E0B,
                spawn = Vec3Data(0f, 110f, 360f),
                platforms = listOf(
                    plat("Clock Floor", 0f, 0f, 0f, 880f, 80f, 880f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFB45309),
                    plat("Lower Gear 1", 340f, 140f, 120f, 280f, 50f, 280f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF59E0B),
                    plat("Lower Hand", 0f, 240f, -240f, 160f, 40f, 520f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF78350F),
                    plat("Gear Step 2", -340f, 360f, 0f, 300f, 50f, 300f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFD97706),
                    plat("Pendulum Beam", -120f, 480f, 260f, 560f, 40f, 180f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF92400E),
                    plat("Conveyor Ledge", 280f, 600f, -120f, 340f, 60f, 340f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF64748B),
                    plat("Upper Hand", 0f, 720f, 0f, 640f, 40f, 140f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFFBBF24),
                    plat("Crown Gear", 0f, 840f, -220f, 360f, 60f, 360f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF59E0B)
                ),
                objects = listOf(
                    obj("Amp", "MODEL_AMP", "bhvGoomba", -120f, 550f, 260f),
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", -340f, 420f, 0f),
                    obj("Clock Star", "MODEL_STAR", "bhvStar", 0f, 930f, -220f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 3, 0x0E)),
                zones = listOf(sharp("Precision Gears", -500f, 120f, -500f, 500f, 900f, 500f))
            )
        },
        VanillaLevelPreset(
            "rr", "Rainbow Ride", "C15", VanillaCategory.MAIN,
            "Flying carpet dock, spinning rings, sky cruiser ship & big house in the clouds",
            "LEVEL_RR", "SEQ_LEVEL_SLIDE", "BACKGROUND_ABOVE_CLOUDS", 0xFFEC4899
        ) {
            levelDoc(
                "LEVEL_RR", "SEQ_LEVEL_SLIDE", "BACKGROUND_ABOVE_CLOUDS", 0xFFEC4899,
                spawn = Vec3Data(0f, 180f, 1020f),
                platforms = listOf(
                    plat("Carpet Dock", 0f, 100f, 980f, 640f, 80f, 480f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFFBCFE8),
                    plat("Magic Carpet 1", 0f, 160f, 420f, 260f, 30f, 260f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFEC4899),
                    plat("Crossroad Hub", 0f, 240f, -40f, 460f, 80f, 460f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFFCE7F3),
                    plat("Swing Deck", -620f, 280f, -280f, 520f, 60f, 300f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFF472B6),
                    plat("Triangle Ramp", -620f, 380f, -720f, 360f, 140f, 380f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFFDB2777),
                    plat("Cruiser Hull", 640f, 300f, -380f, 400f, 160f, 880f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF92400E),
                    plat("Cruiser Mast", 640f, 500f, -380f, 70f, 280f, 70f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF713F12),
                    plat("Big House Deck", 0f, 440f, -960f, 640f, 100f, 560f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFFDE68A),
                    plat("Big House Roof", 0f, 600f, -960f, 580f, 160f, 480f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFFDC2626)
                ),
                objects = listOf(
                    obj("Sky Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", 0f, 220f, 420f),
                    obj("Cruiser Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", 640f, 380f, -680f),
                    obj("Cruiser Star", "MODEL_STAR", "bhvStar", 640f, 640f, -380f),
                    obj("Big House Star", "MODEL_STAR", "bhvStar", 0f, 700f, -960f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 3, 0x0F)),
                zones = listOf(sharp("Carpet & Crossroad", -250f, 120f, -290f, 250f, 320f, 570f))
            )
        },

        // ==================== CASTLE HUB (4) ====================
        VanillaLevelPreset(
            "grounds", "Castle Grounds", "EXT", VanillaCategory.CASTLE,
            "Spawn lane, moat bridge, flanking hills, Peach's Castle keep & twin turrets",
            "LEVEL_CASTLE_GROUNDS", "SEQ_SOUND_PLAYER", "BACKGROUND_OCEAN_SKY", 0xFF38BDF8
        ) {
            levelDoc(
                "LEVEL_CASTLE_GROUNDS", "SEQ_SOUND_PLAYER", "BACKGROUND_OCEAN_SKY", 0xFF38BDF8,
                spawn = Vec3Data(0f, 110f, 1260f),
                platforms = listOf(
                    plat("Spawn Path", 0f, 0f, 1180f, 920f, 100f, 440f, SurfaceType.GRASS),
                    plat("Moat Water", 0f, -60f, 480f, 2100f, 60f, 680f, SurfaceType.WATER),
                    plat("Grand Bridge", 0f, 50f, 560f, 320f, 60f, 780f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFD6D3D1),
                    plat("Castle Lawn", 0f, 40f, -320f, 1880f, 120f, 980f, SurfaceType.GRASS),
                    plat("Hill West", -880f, 180f, -220f, 460f, 180f, 580f, SurfaceType.GRASS, PlatformShape.PYRAMID, 0xFF16A34A),
                    plat("Hill East", 880f, 180f, -220f, 460f, 180f, 580f, SurfaceType.GRASS, PlatformShape.PYRAMID, 0xFF16A34A),
                    plat("Castle Keep", 0f, 400f, -860f, 880f, 360f, 540f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFF5F5F4),
                    plat("Entry Steps", 0f, 140f, -500f, 420f, 100f, 200f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFFE7E5E4),
                    plat("Turret West", -460f, 500f, -860f, 260f, 460f, 260f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF5F5F4),
                    plat("Turret W Roof", -460f, 640f, -860f, 300f, 140f, 300f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFFDC2626),
                    plat("Turret East", 460f, 500f, -860f, 260f, 460f, 260f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF5F5F4),
                    plat("Turret E Roof", 460f, 640f, -860f, 300f, 140f, 300f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFFDC2626),
                    plat("Central Spire", 0f, 700f, -860f, 320f, 300f, 320f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF5F5F4),
                    plat("Spire Roof", 0f, 860f, -860f, 360f, 160f, 360f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFFDC2626)
                ),
                objects = listOf(
                    obj("Welcome Sign", "MODEL_WOODEN_SIGNPOST", "bhvMessagePanel", -180f, 40f, 1080f),
                    obj("1-Up", "MODEL_1UP", "bhv1Up", 720f, 80f, -120f),
                    obj("Castle Star", "MODEL_STAR", "bhvStar", 0f, 940f, -860f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0A)),
                zones = listOf(sharp("Castle Bridge Edges", -180f, -20f, 160f, 180f, 120f, 960f))
            )
        },
        VanillaLevelPreset(
            "castle", "Peach's Castle Inside", "HUB", VanillaCategory.CASTLE,
            "Checkerboard foyer, twin painting wings, curved stairs & upper mezzanine",
            "LEVEL_CASTLE", "SEQ_LEVEL_INSIDE_CASTLE", "BACKGROUND_OCEAN_SKY", 0xFFC084FC
        ) {
            levelDoc(
                "LEVEL_CASTLE", "SEQ_LEVEL_INSIDE_CASTLE", "BACKGROUND_OCEAN_SKY", 0xFFC084FC,
                spawn = Vec3Data(0f, 110f, 880f),
                platforms = listOf(
                    plat("Grand Lobby", 0f, 0f, 300f, 1180f, 80f, 1260f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFE7E5E4),
                    plat("Sun Emblem", 0f, 10f, 260f, 460f, 20f, 460f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFFDE047),
                    plat("West Wing (BOB)", -820f, 40f, 180f, 480f, 120f, 680f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFD6D3D1),
                    plat("East Wing (WF)", 820f, 40f, 180f, 480f, 120f, 680f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFD6D3D1),
                    plat("North Hall", 0f, 20f, -540f, 960f, 100f, 440f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFC4B5FD),
                    plat("Stair West", -320f, 220f, -540f, 240f, 200f, 420f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFFDC2626),
                    plat("Stair East", 320f, 220f, -540f, 240f, 200f, 420f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFFDC2626),
                    plat("Mezzanine Floor", 0f, 240f, -980f, 1160f, 100f, 480f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFE7E5E4),
                    plat("Pillar W", -420f, 380f, 520f, 110f, 380f, 110f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF5F5F4),
                    plat("Pillar E", 420f, 380f, 520f, 110f, 380f, 110f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF5F5F4)
                ),
                objects = listOf(
                    obj("Signpost", "MODEL_WOODEN_SIGNPOST", "bhvMessagePanel", -420f, 40f, 300f),
                    obj("Mezzanine Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", 0f, 310f, -980f),
                    obj("Star Door Star", "MODEL_STAR", "bhvStar", 0f, 330f, -980f)
                ),
                warps = listOf(
                    WarpNode(0x0A, "LEVEL_CASTLE_GROUNDS", 1, 0x0A),
                    WarpNode(0x0B, "LEVEL_BOB", 1, 0x0A),
                    WarpNode(0x0C, "LEVEL_CASTLE_COURTYARD", 1, 0x0A)
                ),
                zones = listOf(sharp("Lobby Sun Tile", -620f, -60f, -320f, 620f, 80f, 920f))
            )
        },
        VanillaLevelPreset(
            "courtyard", "Castle Courtyard", "HUB", VanillaCategory.CASTLE,
            "Square stone yard, central Star fountain, hedges & corner towers",
            "LEVEL_CASTLE_COURTYARD", "SEQ_SOUND_PLAYER", "BACKGROUND_OCEAN_SKY", 0xFFA78BFA
        ) {
            levelDoc(
                "LEVEL_CASTLE_COURTYARD", "SEQ_SOUND_PLAYER", "BACKGROUND_OCEAN_SKY", 0xFFA78BFA,
                spawn = Vec3Data(0f, 110f, 620f),
                platforms = listOf(
                    plat("Courtyard Floor", 0f, 0f, 0f, 1360f, 80f, 1360f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFD6D3D1),
                    plat("Fountain Basin", 0f, 60f, 0f, 420f, 60f, 420f, SurfaceType.WATER, PlatformShape.CYLINDER),
                    plat("Fountain Spire", 0f, 180f, 0f, 120f, 140f, 120f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFFFDE047),
                    plat("West Hedge", -760f, 160f, 0f, 220f, 240f, 1240f, SurfaceType.GRASS, PlatformShape.BOX, 0xFF15803D),
                    plat("East Hedge", 760f, 160f, 0f, 220f, 240f, 1240f, SurfaceType.GRASS, PlatformShape.BOX, 0xFF15803D),
                    plat("North Hedge", 0f, 160f, -760f, 1520f, 240f, 220f, SurfaceType.GRASS, PlatformShape.BOX, 0xFF15803D),
                    plat("Tower NW", -760f, 320f, -760f, 260f, 400f, 260f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF5F5F4),
                    plat("Tower NE", 760f, 320f, -760f, 260f, 400f, 260f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF5F5F4)
                ),
                objects = listOf(
                    obj("Big Boo", "MODEL_BOO", "bhvBoo", 0f, 180f, -380f),
                    obj("Corner Boo", "MODEL_BOO", "bhvBoo", -380f, 120f, -220f),
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", 0f, 240f, 0f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0A), WarpNode(0x0B, "LEVEL_BBH", 1, 0x0A))
            )
        },
        VanillaLevelPreset(
            "ending", "Ending Cake Screen", "END", VanillaCategory.CASTLE,
            "Victory garden terrace, tiered cake pedestal & backdrop spire",
            "LEVEL_ENDING", "SEQ_EVENT_CUTSCENE_ENDING", "BACKGROUND_OCEAN_SKY", 0xFFF472B6
        ) {
            levelDoc(
                "LEVEL_ENDING", "SEQ_EVENT_CUTSCENE_ENDING", "BACKGROUND_OCEAN_SKY", 0xFFF472B6,
                spawn = Vec3Data(0f, 110f, 460f),
                platforms = listOf(
                    plat("Lawn Stage", 0f, 0f, 0f, 1180f, 80f, 1180f, SurfaceType.GRASS),
                    plat("Cake Tier 1", 0f, 80f, -120f, 460f, 80f, 460f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFFBCFE8),
                    plat("Cake Tier 2", 0f, 160f, -120f, 320f, 80f, 320f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF472B6),
                    plat("Backdrop Keep", 0f, 340f, -720f, 640f, 380f, 320f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFF5F5F4),
                    plat("Spire Cap", 0f, 520f, -720f, 340f, 180f, 320f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFFDC2626)
                ),
                objects = listOf(
                    obj("Victory Star", "MODEL_STAR", "bhvStar", 0f, 250f, -120f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE_GROUNDS", 1, 0x0A))
            )
        },

        // ==================== BOWSER COURSES & ARENAS (6) ====================
        VanillaLevelPreset(
            "bitdw", "Bowser in the Dark World", "B1", VanillaCategory.BOWSER,
            "Floating dark-world gauntlet with tilting planks, crystal steps & final pipe",
            "LEVEL_BITDW", "SEQ_LEVEL_KOOPA_ROAD", "BACKGROUND_GREEN_SKY", 0xFF6366F1
        ) {
            levelDoc(
                "LEVEL_BITDW", "SEQ_LEVEL_KOOPA_ROAD", "BACKGROUND_GREEN_SKY", 0xFF6366F1,
                spawn = Vec3Data(0f, 110f, 1160f),
                platforms = listOf(
                    plat("Start Block", 0f, 0f, 1120f, 640f, 100f, 480f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF334155),
                    plat("Slope Bridge", 0f, 100f, 660f, 300f, 100f, 420f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFF475569),
                    plat("Tilting Plank", 0f, 100f, 240f, 260f, 40f, 460f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF6366F1),
                    plat("Crystal Plaza", 0f, 140f, -240f, 680f, 80f, 480f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF312E81),
                    plat("Side Switch E", 560f, 180f, -240f, 280f, 80f, 280f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF4338CA),
                    plat("Seesaw Span", -240f, 220f, -660f, 520f, 40f, 260f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF475569),
                    plat("Pipe Island", 0f, 300f, -1040f, 620f, 120f, 460f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF334155),
                    plat("Bowser Pipe", 0f, 420f, -1120f, 180f, 120f, 180f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF15803D)
                ),
                objects = listOf(
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", 560f, 240f, -240f),
                    obj("Goomba", "MODEL_GOOMBA", "bhvGoomba", -160f, 190f, -240f),
                    obj("Amp", "MODEL_AMP", "bhvGoomba", 0f, 180f, 240f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_BOWSER_1", 1, 0x0A)),
                zones = listOf(sharp("Plank Edges Sharp", -160f, 40f, -20f, 160f, 160f, 500f))
            )
        },
        VanillaLevelPreset(
            "bowser1", "Bowser 1 Arena", "B1*", VanillaCategory.BOWSER,
            "Round dark-world arena ring with 4 corner spike-bomb pillars",
            "LEVEL_BOWSER_1", "SEQ_LEVEL_BOSS_KOOPA", "BACKGROUND_GREEN_SKY", 0xFF818CF8
        ) {
            levelDoc(
                "LEVEL_BOWSER_1", "SEQ_LEVEL_BOSS_KOOPA", "BACKGROUND_GREEN_SKY", 0xFF818CF8,
                spawn = Vec3Data(0f, 110f, 340f),
                platforms = listOf(
                    plat("Arena Ring", 0f, 0f, 0f, 1160f, 120f, 1160f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF312E81),
                    plat("Bomb Post NW", -560f, 60f, -560f, 180f, 120f, 180f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF475569),
                    plat("Bomb Post NE", 560f, 60f, -560f, 180f, 120f, 180f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF475569),
                    plat("Bomb Post SW", -560f, 60f, 560f, 180f, 120f, 180f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF475569),
                    plat("Bomb Post SE", 560f, 60f, 560f, 180f, 120f, 180f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF475569)
                ),
                objects = listOf(
                    obj("Key Star", "MODEL_STAR", "bhvStar", 0f, 140f, 0f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0A)),
                zones = listOf(sharp("Arena Rim", -620f, -80f, -620f, 620f, 120f, 620f))
            )
        },
        VanillaLevelPreset(
            "bitfs", "Bowser in the Fire Sea", "B2", VanillaCategory.BOWSER,
            "Bubbling lava gauntlet, sinking steel grills, pyramid bump & elevator pipe",
            "LEVEL_BITFS", "SEQ_LEVEL_KOOPA_ROAD", "BACKGROUND_FLAMING_SKY", 0xFFEA580C
        ) {
            levelDoc(
                "LEVEL_BITFS", "SEQ_LEVEL_KOOPA_ROAD", "BACKGROUND_FLAMING_SKY", 0xFFEA580C,
                spawn = Vec3Data(0f, 120f, 1140f),
                platforms = listOf(
                    plat("Sea of Lava", 0f, -120f, 0f, 2400f, 60f, 2400f, SurfaceType.BURNING, PlatformShape.BOX, 0xFFDC2626),
                    plat("Entry Ledge", 0f, 20f, 1080f, 660f, 120f, 520f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF44403C),
                    plat("Tilting Ramp", 0f, 140f, 560f, 300f, 120f, 440f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFF57534E),
                    plat("Steel Grill", 0f, 140f, 120f, 560f, 60f, 440f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF71717A),
                    plat("Fire Pyramid", -580f, 180f, -220f, 520f, 240f, 520f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFF292524),
                    plat("Pole Bridge", 520f, 200f, -340f, 260f, 60f, 620f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF57534E),
                    plat("Elevator Top", 0f, 340f, -920f, 660f, 120f, 560f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF44403C),
                    plat("Bowser 2 Pipe", 0f, 460f, -1040f, 180f, 120f, 180f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF15803D)
                ),
                objects = listOf(
                    obj("Heart", "MODEL_HEART", "bhvRecoveryHeart", 0f, 210f, 120f),
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", -580f, 270f, -220f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_BOWSER_2", 1, 0x0A)),
                zones = listOf(sharp("Grill Corners", -300f, 80f, -120f, 300f, 220f, 360f))
            )
        },
        VanillaLevelPreset(
            "bowser2", "Bowser 2 Arena", "B2*", VanillaCategory.BOWSER,
            "Tilting octagonal disc floating above bubbling lava & 4 bomb towers",
            "LEVEL_BOWSER_2", "SEQ_LEVEL_BOSS_KOOPA", "BACKGROUND_FLAMING_SKY", 0xFFF97316
        ) {
            levelDoc(
                "LEVEL_BOWSER_2", "SEQ_LEVEL_BOSS_KOOPA", "BACKGROUND_FLAMING_SKY", 0xFFF97316,
                spawn = Vec3Data(0f, 110f, 340f),
                platforms = listOf(
                    plat("Lava Void", 0f, -220f, 0f, 2400f, 60f, 2400f, SurfaceType.BURNING, PlatformShape.BOX, 0xFFEA580C),
                    plat("Tilting Disc", 0f, 0f, 0f, 1220f, 100f, 1220f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF44403C),
                    plat("Bomb N", 0f, 60f, -680f, 180f, 120f, 180f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF292524),
                    plat("Bomb S", 0f, 60f, 680f, 180f, 120f, 180f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF292524),
                    plat("Bomb E", 680f, 60f, 0f, 180f, 120f, 180f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF292524),
                    plat("Bomb W", -680f, 60f, 0f, 180f, 120f, 180f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF292524)
                ),
                objects = listOf(
                    obj("Basement Key Star", "MODEL_STAR", "bhvStar", 0f, 140f, 0f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 3, 0x0A))
            )
        },
        VanillaLevelPreset(
            "bits", "Bowser in the Sky", "B3", VanillaCategory.BOWSER,
            "Final sky gauntlet with steep pyramid ramp, spinner disc, stairs & pipe",
            "LEVEL_BITS", "SEQ_LEVEL_KOOPA_ROAD", "BACKGROUND_PURPLE_SKY", 0xFF9333EA
        ) {
            levelDoc(
                "LEVEL_BITS", "SEQ_LEVEL_KOOPA_ROAD", "BACKGROUND_PURPLE_SKY", 0xFF9333EA,
                spawn = Vec3Data(0f, 120f, 1180f),
                platforms = listOf(
                    plat("Sky Start", 0f, 0f, 1120f, 660f, 100f, 480f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF581C87),
                    plat("Conveyor Ramp", 0f, 140f, 620f, 280f, 140f, 520f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFF7E22CE),
                    plat("Spinner Disc", 0f, 200f, 120f, 560f, 80f, 560f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF6B21A8),
                    plat("Side Pillar W", -520f, 280f, -260f, 280f, 120f, 280f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF4C1D95),
                    plat("Sky Slope", 0f, 360f, -460f, 320f, 160f, 440f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFFA855F7),
                    plat("Final Steps", 0f, 440f, -920f, 620f, 140f, 560f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF581C87),
                    plat("Final Pipe", 0f, 560f, -1080f, 180f, 120f, 180f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF15803D)
                ),
                objects = listOf(
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", -520f, 360f, -260f),
                    obj("1-Up", "MODEL_1UP", "bhv1Up", 180f, 510f, -920f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_BOWSER_3", 1, 0x0A)),
                zones = listOf(sharp("Final Steps Crisp", -340f, 360f, -1220f, 340f, 560f, -620f))
            )
        },
        VanillaLevelPreset(
            "bowser3", "Bowser 3 Arena", "B3*", VanillaCategory.BOWSER,
            "Star-shaped breakaway sky arena with 5 shard platforms & outer ring",
            "LEVEL_BOWSER_3", "SEQ_LEVEL_BOSS_KOOPA_FINAL", "BACKGROUND_PURPLE_SKY", 0xFFA855F7
        ) {
            levelDoc(
                "LEVEL_BOWSER_3", "SEQ_LEVEL_BOSS_KOOPA_FINAL", "BACKGROUND_PURPLE_SKY", 0xFFA855F7,
                spawn = Vec3Data(0f, 110f, 340f),
                platforms = listOf(
                    plat("Star Core", 0f, 0f, 0f, 1020f, 120f, 1020f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF4C1D95),
                    plat("Shard N", 0f, 0f, -680f, 360f, 100f, 360f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFF7E22CE),
                    plat("Shard E", 680f, 0f, 0f, 360f, 100f, 360f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFF7E22CE),
                    plat("Shard W", -680f, 0f, 0f, 360f, 100f, 360f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFF7E22CE),
                    plat("Shard SE", 480f, 0f, 540f, 320f, 100f, 320f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFF6B21A8),
                    plat("Shard SW", -480f, 0f, 540f, 320f, 100f, 320f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFF6B21A8)
                ),
                objects = listOf(
                    obj("Grand Star", "MODEL_STAR", "bhvStar", 0f, 180f, 0f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_ENDING", 1, 0x0A)),
                zones = listOf(sharp("Breakaway Shards", -880f, -80f, -880f, 880f, 120f, 880f))
            )
        },

        // ==================== CAP COURSES (3) ====================
        VanillaLevelPreset(
            "totwc", "Tower of the Wing Cap", "WC", VanillaCategory.CAPS,
            "Floating circular switch tower ringed by fluffy cloud islands & red coins",
            "LEVEL_TOTWC", "SEQ_LEVEL_SLIDE", "BACKGROUND_ABOVE_CLOUDS", 0xFFEF4444
        ) {
            levelDoc(
                "LEVEL_TOTWC", "SEQ_LEVEL_SLIDE", "BACKGROUND_ABOVE_CLOUDS", 0xFFEF4444,
                spawn = Vec3Data(0f, 220f, 0f),
                platforms = listOf(
                    plat("Switch Tower", 0f, 140f, 0f, 560f, 240f, 560f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFDC2626),
                    plat("Cloud N", 0f, 0f, -780f, 380f, 90f, 380f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF8FAFC),
                    plat("Cloud S", 0f, 0f, 780f, 380f, 90f, 380f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF8FAFC),
                    plat("Cloud E", 780f, 0f, 0f, 380f, 90f, 380f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF8FAFC),
                    plat("Cloud W", -780f, 0f, 0f, 380f, 90f, 380f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF8FAFC)
                ),
                objects = listOf(
                    obj("Red Coin N", "MODEL_RED_COIN", "bhvRedCoin", 0f, 240f, -640f),
                    obj("Red Coin E", "MODEL_RED_COIN", "bhvRedCoin", 640f, 240f, 0f),
                    obj("Red Coin W", "MODEL_RED_COIN", "bhvRedCoin", -640f, 240f, 0f),
                    obj("Wing Cap Star", "MODEL_STAR", "bhvStar", 0f, 260f, 0f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0A))
            )
        },
        VanillaLevelPreset(
            "cotmc", "Cavern of the Metal Cap", "MC", VanillaCategory.CAPS,
            "Fast cavern river channel, waterfall cliff ledges & green switch island",
            "LEVEL_COTMC", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_GREEN_SKY", 0xFF10B981
        ) {
            levelDoc(
                "LEVEL_COTMC", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_GREEN_SKY", 0xFF10B981,
                spawn = Vec3Data(0f, 120f, 880f),
                platforms = listOf(
                    plat("Cavern River", 0f, -20f, 220f, 680f, 80f, 1480f, SurfaceType.WATER),
                    plat("West Cliff", -520f, 140f, 220f, 360f, 220f, 1480f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF44403C),
                    plat("East Cliff", 520f, 140f, 220f, 360f, 220f, 1480f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF44403C),
                    plat("Waterfall Lip", 0f, -120f, -680f, 680f, 120f, 320f, SurfaceType.WATER),
                    plat("Switch Island", 0f, 100f, -880f, 680f, 140f, 520f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF059669)
                ),
                objects = listOf(
                    obj("Green Cap Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", 0f, 170f, -820f),
                    obj("Metal Cap Star", "MODEL_STAR", "bhvStar", 0f, 220f, -960f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_HMC", 1, 0x0A))
            )
        },
        VanillaLevelPreset(
            "vcutm", "Vanish Cap Under the Moat", "VC", VanillaCategory.CAPS,
            "Steep icy slide chute, seesaw span & blue switch sanctuary",
            "LEVEL_VCUTM", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_OCEAN_SKY", 0xFF3B82F6
        ) {
            levelDoc(
                "LEVEL_VCUTM", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_OCEAN_SKY", 0xFF3B82F6,
                spawn = Vec3Data(0f, 380f, 1080f),
                platforms = listOf(
                    plat("Chute Drop", 0f, 320f, 960f, 520f, 100f, 440f, SurfaceType.SLIPPERY, PlatformShape.BOX, 0xFF60A5FA),
                    plat("Slide Ramp", 0f, 320f, 480f, 420f, 200f, 520f, SurfaceType.SLIPPERY, PlatformShape.RAMP_S, 0xFF3B82F6),
                    plat("Seesaw 1", 0f, 120f, -20f, 260f, 40f, 440f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF94A3B8),
                    plat("Seesaw 2", 0f, 60f, -480f, 460f, 40f, 260f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF94A3B8),
                    plat("Blue Switch Pad", 0f, 40f, -920f, 640f, 120f, 560f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFF2563EB)
                ),
                objects = listOf(
                    obj("Blue Cap Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", 0f, 110f, -860f),
                    obj("Vanish Cap Star", "MODEL_STAR", "bhvStar", 0f, 160f, -980f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE_GROUNDS", 1, 0x0A)),
                zones = listOf(sharp("Seesaw Edges", -260f, 0f, -640f, 260f, 160f, 240f))
            )
        },

        // ==================== SECRET COURSES (4) ====================
        VanillaLevelPreset(
            "pss", "The Princess's Secret Slide", "PSS", VanillaCategory.SECRET,
            "High-speed wooden switchback chute leading to the finish box room",
            "LEVEL_PSS", "SEQ_LEVEL_SLIDE", "BACKGROUND_OCEAN_SKY", 0xFFFACC15
        ) {
            levelDoc(
                "LEVEL_PSS", "SEQ_LEVEL_SLIDE", "BACKGROUND_OCEAN_SKY", 0xFFFACC15,
                spawn = Vec3Data(0f, 620f, 1080f),
                platforms = listOf(
                    plat("Start Room", 0f, 540f, 1040f, 620f, 100f, 460f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF92400E),
                    plat("Slide Leg 1", 0f, 540f, 560f, 340f, 160f, 520f, SurfaceType.SLIPPERY, PlatformShape.RAMP_S, 0xFFD97706),
                    plat("Hairpin Turn 1", 180f, 380f, 140f, 580f, 80f, 340f, SurfaceType.SLIPPERY, PlatformShape.BOX, 0xFFB45309),
                    plat("Slide Leg 2", 340f, 380f, -260f, 340f, 180f, 480f, SurfaceType.SLIPPERY, PlatformShape.RAMP_S, 0xFFD97706),
                    plat("Hairpin Turn 2", 160f, 200f, -680f, 580f, 80f, 340f, SurfaceType.SLIPPERY, PlatformShape.BOX, 0xFFB45309),
                    plat("Final Drop", 0f, 200f, -1040f, 340f, 160f, 380f, SurfaceType.SLIPPERY, PlatformShape.RAMP_S, 0xFFF59E0B),
                    plat("Finish Room", 0f, 40f, -1380f, 660f, 100f, 520f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF78350F)
                ),
                objects = listOf(
                    obj("Slide Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", 180f, 440f, 140f),
                    obj("Finish Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", 0f, 110f, -1320f),
                    obj("Slide Star", "MODEL_STAR", "bhvStar", 0f, 160f, -1420f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0A)),
                zones = listOf(sharp("Slide Rails Crisp", -220f, 120f, -1240f, 540f, 560f, 840f))
            )
        },
        VanillaLevelPreset(
            "sa", "The Secret Aquarium", "SA", VanillaCategory.SECRET,
            "Sunlit square flooded tank with stone corner pillars & 8 red coins",
            "LEVEL_SA", "SEQ_LEVEL_WATER", "BACKGROUND_OCEAN_SKY", 0xFF06B6D4
        ) {
            levelDoc(
                "LEVEL_SA", "SEQ_LEVEL_WATER", "BACKGROUND_OCEAN_SKY", 0xFF06B6D4,
                spawn = Vec3Data(0f, 120f, 0f),
                platforms = listOf(
                    plat("Aquarium Water", 0f, 40f, 0f, 1280f, 140f, 1280f, SurfaceType.WATER),
                    plat("Sand Floor", 0f, -180f, 0f, 1280f, 80f, 1280f, SurfaceType.SAND),
                    plat("Tank Pillar NW", -420f, 160f, -420f, 120f, 340f, 120f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFCBD5E1),
                    plat("Tank Pillar NE", 420f, 160f, -420f, 120f, 340f, 120f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFCBD5E1),
                    plat("Tank Pillar SW", -420f, 160f, 420f, 120f, 340f, 120f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFCBD5E1),
                    plat("Tank Pillar SE", 420f, 160f, 420f, 120f, 340f, 120f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFCBD5E1)
                ),
                objects = listOf(
                    obj("Red Coin N", "MODEL_RED_COIN", "bhvRedCoin", 0f, 40f, -380f),
                    obj("Red Coin S", "MODEL_RED_COIN", "bhvRedCoin", 0f, 40f, 380f),
                    obj("Red Coin E", "MODEL_RED_COIN", "bhvRedCoin", 380f, 40f, 0f),
                    obj("Red Coin W", "MODEL_RED_COIN", "bhvRedCoin", -380f, 40f, 0f),
                    obj("Aquarium Star", "MODEL_STAR", "bhvStar", 0f, 90f, 0f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0A))
            )
        },
        VanillaLevelPreset(
            "wmotr", "Wing Mario Over the Rainbow", "WMOTR", VanillaCategory.SECRET,
            "Round cloud islands, cannon pad, rainbow arch & floating star plinth",
            "LEVEL_WMOTR", "SEQ_LEVEL_SLIDE", "BACKGROUND_ABOVE_CLOUDS", 0xFFF43F5E
        ) {
            levelDoc(
                "LEVEL_WMOTR", "SEQ_LEVEL_SLIDE", "BACKGROUND_ABOVE_CLOUDS", 0xFFF43F5E,
                spawn = Vec3Data(0f, 160f, 760f),
                platforms = listOf(
                    plat("Main Cloud", 0f, 80f, 720f, 640f, 100f, 640f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFF8FAFC),
                    plat("Cloud West", -720f, 160f, 40f, 420f, 100f, 420f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFFCE7F3),
                    plat("Cloud East", 720f, 160f, 40f, 420f, 100f, 420f, SurfaceType.DEFAULT, PlatformShape.CYLINDER, 0xFFFCE7F3),
                    plat("Rainbow Arch", 0f, 280f, -680f, 720f, 90f, 340f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFF43F5E),
                    plat("Tower Cloud", 0f, 420f, -680f, 240f, 180f, 240f, SurfaceType.DEFAULT, PlatformShape.PYRAMID, 0xFFFBBF24)
                ),
                objects = listOf(
                    obj("Red Coin W", "MODEL_RED_COIN", "bhvRedCoin", -720f, 230f, 40f),
                    obj("Red Coin E", "MODEL_RED_COIN", "bhvRedCoin", 720f, 230f, 40f),
                    obj("Wing Star", "MODEL_STAR", "bhvStar", 0f, 490f, -680f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 2, 0x0A))
            )
        },
        VanillaLevelPreset(
            "castle_basement", "Castle Basement & Moat Hall", "BSM", VanillaCategory.SECRET,
            "Brick basement hub connecting HMC pool, LLL lava hall, SSL room & moat tunnel",
            "LEVEL_CASTLE", "SEQ_LEVEL_INSIDE_CASTLE", "BACKGROUND_OCEAN_SKY", 0xFF64748B
        ) {
            levelDoc(
                "LEVEL_CASTLE", "SEQ_LEVEL_INSIDE_CASTLE", "BACKGROUND_OCEAN_SKY", 0xFF64748B,
                spawn = Vec3Data(0f, 110f, 620f),
                platforms = listOf(
                    plat("Basement Hub", 0f, 0f, 0f, 1280f, 100f, 1280f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFF94A3B8),
                    plat("HMC Pool", -780f, -40f, -260f, 520f, 80f, 520f, SurfaceType.WATER),
                    plat("Lava Hall", 780f, 20f, -420f, 520f, 100f, 440f, SurfaceType.DEFAULT, PlatformShape.BOX, 0xFFB45309),
                    plat("Moat Tunnel", -640f, -20f, 520f, 540f, 80f, 340f, SurfaceType.WATER),
                    plat("Stairwell Up", 0f, 180f, -680f, 320f, 180f, 420f, SurfaceType.DEFAULT, PlatformShape.RAMP_N, 0xFF64748B)
                ),
                objects = listOf(
                    obj("Door Sign", "MODEL_WOODEN_SIGNPOST", "bhvMessagePanel", 0f, 50f, 320f),
                    obj("Toad Star", "MODEL_STAR", "bhvStar", 0f, 120f, -280f)
                ),
                warps = listOf(
                    WarpNode(0x0A, "LEVEL_HMC", 1, 0x0A),
                    WarpNode(0x0B, "LEVEL_LLL", 1, 0x0A),
                    WarpNode(0x0C, "LEVEL_SSL", 1, 0x0A)
                )
            )
        }
    )

    fun toStudioProject(preset: VanillaLevelPreset): StudioProject {
        val sym = sanitizeSymbolName("vanilla_${preset.id}")
        return StudioProject(
            name = "${preset.name} (Vanilla)",
            symbolName = sym,
            type = ProjectType.LEVEL,
            notes = "Stylized architectural layout reconstruction (${preset.levelId}). Use Paste C Source for exact decomp geometry.",
            level = preset.builder()
        )
    }
}
