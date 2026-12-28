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
    surf: SurfaceType = SurfaceType.DEFAULT
) = TerrainPlatform(
    name = name, x = x, y = y, z = z, width = w, height = h, depth = d,
    surface = surf, colorArgb = surf.defaultColor
)

private fun obj(
    name: String,
    modelId: String,
    bhv: String,
    x: Float,
    y: Float,
    z: Float,
    params: Long = 0L
) = LevelObject(name = name, modelId = modelId, behavior = bhv, x = x, y = y, z = z, bhvParams = params)

private fun sharp(
    name: String,
    minX: Float,
    minY: Float,
    minZ: Float,
    maxX: Float,
    maxY: Float,
    maxZ: Float
) = NoSmoothZone(
    name = name, minX = minX, minY = minY, minZ = minZ,
    maxX = maxX, maxY = maxY, maxZ = maxZ,
    enabled = true, protectTexture = true, protectGeometry = true
)

private fun levelDoc(
    levelId: String,
    music: String,
    sky: String,
    ambient: Long,
    spawn: Vec3Data = Vec3Data(0f, 140f, 900f),
    platforms: List<TerrainPlatform>,
    objects: List<LevelObject>,
    warps: List<WarpNode> = listOf(WarpNode(id = 0x0A, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x0A)),
    zones: List<NoSmoothZone> = emptyList()
) = LevelDocument(
    levelId = levelId, areaId = 1, musicSeq = music, skyboxId = sky,
    ambientColorArgb = ambient, marioSpawn = spawn,
    platforms = platforms, objects = objects, warps = warps, noSmoothZones = zones
)

object VanillaLevelPresets {
    val all: List<VanillaLevelPreset> = listOf(
        // ==================== MAIN COURSES (15) ====================
        VanillaLevelPreset("bob", "Bob-omb Battlefield", "C1", VanillaCategory.MAIN, "Meadow, stone bridge, chomp clearing & summit", "LEVEL_BOB", "SEQ_LEVEL_GRASS", "BACKGROUND_OCEAN_SKY", 0xFF22C55E) {
            levelDoc("LEVEL_BOB", "SEQ_LEVEL_GRASS", "BACKGROUND_OCEAN_SKY", 0xFF38BDF8,
                platforms = listOf(
                    plat("Start Meadow", 0f, 0f, 900f, 900f, 100f, 600f, SurfaceType.GRASS),
                    plat("Stone Bridge", 0f, 20f, 300f, 300f, 60f, 600f),
                    plat("Central Field", 0f, 0f, -300f, 900f, 100f, 600f, SurfaceType.GRASS),
                    plat("Chomp Clearing", 600f, 120f, -300f, 600f, 100f, 600f, SurfaceType.SAND),
                    plat("Slope Tier 1", -600f, 120f, -300f, 300f, 100f, 600f, SurfaceType.GRASS),
                    plat("Slope Tier 2", -600f, 240f, -900f, 600f, 120f, 600f, SurfaceType.GRASS),
                    plat("Summit Pad", 0f, 360f, -900f, 600f, 120f, 600f)
                ),
                objects = listOf(
                    obj("Bob-omb Buddy", "MODEL_BOBOMB_BUDDY", "bhvBobombBuddy", 220f, 40f, 820f),
                    obj("Goomba", "MODEL_GOOMBA", "bhvGoomba", -180f, 40f, -220f),
                    obj("Black Bob-omb", "MODEL_BLACK_BOBOMB", "bhvBobomb", 580f, 160f, -300f),
                    obj("Bridge Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", 0f, 80f, 300f),
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", -600f, 300f, -900f),
                    obj("Summit Star", "MODEL_STAR", "bhvStar", 0f, 470f, -900f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0A), WarpNode(0xF0, "LEVEL_CASTLE", 1, 0x32, true)),
                zones = listOf(sharp("Stone Bridge Edges", -200f, -60f, 0f, 200f, 160f, 600f))
            )
        },
        VanillaLevelPreset("wf", "Whomp's Fortress", "C2", VanillaCategory.MAIN, "Drawbridge, stone wall, Thwomp lane & top deck", "LEVEL_WF", "SEQ_LEVEL_GRASS", "BACKGROUND_BELOW_CLOUDS", 0xFF94A3B8) {
            levelDoc("LEVEL_WF", "SEQ_LEVEL_GRASS", "BACKGROUND_BELOW_CLOUDS", 0xFF94A3B8,
                platforms = listOf(
                    plat("Entry Terrace", 0f, 0f, 900f, 600f, 100f, 600f),
                    plat("Drawbridge Slab", 0f, 120f, 300f, 300f, 80f, 600f),
                    plat("Lower Wall", 0f, 120f, -300f, 900f, 120f, 600f),
                    plat("Thwomp Ledge", 600f, 240f, -300f, 300f, 100f, 600f),
                    plat("Grass Balcony", -600f, 240f, -300f, 300f, 100f, 600f, SurfaceType.GRASS),
                    plat("Fortress Top", 0f, 360f, -900f, 600f, 120f, 600f)
                ),
                objects = listOf(
                    obj("Thwomp", "MODEL_THWOMP", "bhvThwomp", 600f, 320f, -300f),
                    obj("Brick Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", -600f, 310f, -300f),
                    obj("Tower Star", "MODEL_STAR", "bhvStar", 0f, 470f, -900f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0B)),
                zones = listOf(sharp("Fortress Steps", -220f, 60f, 0f, 220f, 240f, 600f))
            )
        },
        VanillaLevelPreset("jrb", "Jolly Roger Bay", "C3", VanillaCategory.MAIN, "Shoreline sand, wooden dock, lagoon & sunken ship", "LEVEL_JRB", "SEQ_LEVEL_WATER", "BACKGROUND_ABOVE_CLOUDS", 0xFF0EA5E9) {
            levelDoc("LEVEL_JRB", "SEQ_LEVEL_WATER", "BACKGROUND_ABOVE_CLOUDS", 0xFF0EA5E9,
                platforms = listOf(
                    plat("Shore Sand", 0f, 0f, 900f, 900f, 100f, 600f, SurfaceType.SAND),
                    plat("Wooden Dock", 0f, 40f, 450f, 300f, 60f, 300f),
                    plat("Bay Lagoon", 0f, -80f, -300f, 1200f, 80f, 1200f, SurfaceType.WATER),
                    plat("Sea Pillar", -450f, 120f, -300f, 300f, 160f, 300f),
                    plat("Ship Bow", 300f, 120f, -600f, 600f, 100f, 300f)
                ),
                objects = listOf(
                    obj("Blue Coin", "MODEL_BLUE_COIN", "bhvBlueCoin", 0f, 20f, -150f),
                    obj("Ship Star", "MODEL_STAR", "bhvStar", 300f, 230f, -600f),
                    obj("Signpost", "MODEL_WOODEN_SIGNPOST", "bhvMessagePanel", -220f, 40f, 820f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0C))
            )
        },
        VanillaLevelPreset("ccm", "Cool, Cool Mountain", "C4", VanillaCategory.MAIN, "Cabin ridge, ice bridge, snowbank & void cliff", "LEVEL_CCM", "SEQ_LEVEL_SNOW", "BACKGROUND_SNOW_MOUNTAINS", 0xFF38BDF8) {
            levelDoc("LEVEL_CCM", "SEQ_LEVEL_SNOW", "BACKGROUND_SNOW_MOUNTAINS", 0xFF7DD3FC, Vec3Data(0f, 380f, 900f),
                platforms = listOf(
                    plat("Cabin Ridge", 0f, 240f, 900f, 600f, 120f, 600f, SurfaceType.SLIPPERY),
                    plat("Ice Bridge", 0f, 120f, 300f, 300f, 80f, 600f, SurfaceType.SLIPPERY),
                    plat("Mid Snowbank", 300f, 0f, -300f, 900f, 100f, 600f, SurfaceType.SLIPPERY),
                    plat("Lower Ledge", -300f, -120f, -900f, 600f, 100f, 600f, SurfaceType.SLIPPERY),
                    plat("Void Drop", 600f, -280f, -900f, 600f, 40f, 600f, SurfaceType.DEATH_PLANE)
                ),
                objects = listOf(
                    obj("1-Up", "MODEL_1UP", "bhv1Up", -300f, -40f, -900f),
                    obj("Ice Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", 0f, 180f, 300f),
                    obj("Mountain Star", "MODEL_STAR", "bhvStar", 300f, 120f, -300f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0D)),
                zones = listOf(sharp("Crisp Ice Bridge", -180f, 40f, 0f, 180f, 220f, 600f))
            )
        },
        VanillaLevelPreset("bbh", "Big Boo's Haunt", "C5", VanillaCategory.MAIN, "Haunted mansion lawn, porch, foyer & balcony", "LEVEL_BBH", "SEQ_LEVEL_SPOOKY", "BACKGROUND_HAUNTED", 0xFF8B5CF6) {
            levelDoc("LEVEL_BBH", "SEQ_LEVEL_SPOOKY", "BACKGROUND_HAUNTED", 0xFF6D28D9,
                platforms = listOf(
                    plat("Graveyard Lawn", 0f, 0f, 900f, 900f, 80f, 600f, SurfaceType.GRASS),
                    plat("Front Porch", 0f, 60f, 300f, 600f, 100f, 300f),
                    plat("Mansion Foyer", 0f, 60f, -300f, 900f, 100f, 600f),
                    plat("Upper Balcony", 0f, 240f, -600f, 900f, 80f, 300f),
                    plat("Attic Deck", 0f, 360f, -900f, 600f, 80f, 300f)
                ),
                objects = listOf(
                    obj("Big Boo", "MODEL_BOO", "bhvBoo", 0f, 160f, -300f),
                    obj("Hall Boo", "MODEL_BOO", "bhvBoo", -300f, 320f, -600f),
                    obj("Haunt Star", "MODEL_STAR", "bhvStar", 0f, 470f, -900f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE_COURTYARD", 1, 0x0B)),
                zones = listOf(sharp("Mansion Balcony Rail", -480f, 180f, -780f, 480f, 320f, -420f))
            )
        },
        VanillaLevelPreset("hmc", "Hazy Maze Cave", "C6", VanillaCategory.MAIN, "Cavern hub, toxic mist floor & underground lake", "LEVEL_HMC", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_GREEN_SKY", 0xFF10B981) {
            levelDoc("LEVEL_HMC", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_GREEN_SKY", 0xFF10B981,
                platforms = listOf(
                    plat("Tunnel Start", 0f, 120f, 900f, 600f, 80f, 600f),
                    plat("Rolling Rock Hall", -450f, 120f, 300f, 600f, 80f, 600f),
                    plat("Toxic Mist Floor", 300f, -40f, -300f, 900f, 60f, 900f, SurfaceType.BURNING),
                    plat("Underground Lake", -600f, -80f, -600f, 900f, 80f, 600f, SurfaceType.WATER),
                    plat("Metal Cap Pad", 300f, 80f, -600f, 300f, 100f, 300f)
                ),
                objects = listOf(
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", -450f, 180f, 300f),
                    obj("Green Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", 300f, 150f, -600f),
                    obj("Cave Star", "MODEL_STAR", "bhvStar", -600f, 40f, -600f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 3, 0x0A))
            )
        },
        VanillaLevelPreset("lll", "Lethal Lava Land", "C7", VanillaCategory.MAIN, "Lava sea basin, grate bridge & bully arena", "LEVEL_LLL", "SEQ_LEVEL_HOT", "BACKGROUND_FLAMING_SKY", 0xFFF97316) {
            levelDoc("LEVEL_LLL", "SEQ_LEVEL_HOT", "BACKGROUND_FLAMING_SKY", 0xFFF97316, Vec3Data(0f, 160f, 600f),
                platforms = listOf(
                    plat("Lava Sea", 0f, -40f, 0f, 1800f, 60f, 1800f, SurfaceType.BURNING),
                    plat("Entry Arch Pad", 0f, 40f, 600f, 600f, 80f, 300f),
                    plat("Grate Bridge", 0f, 40f, 150f, 300f, 60f, 600f),
                    plat("Bully Arena", 0f, 80f, -300f, 600f, 100f, 600f),
                    plat("Volcano Step", 600f, 160f, -300f, 300f, 140f, 300f)
                ),
                objects = listOf(
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", 0f, 140f, -300f),
                    obj("Heart", "MODEL_HEART", "bhvRecoveryHeart", 0f, 100f, 450f),
                    obj("Lava Star", "MODEL_STAR", "bhvStar", 600f, 280f, -300f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 3, 0x10)),
                zones = listOf(sharp("Grate Bridge Sharp", -180f, -20f, -150f, 180f, 140f, 450f))
            )
        },
        VanillaLevelPreset("ssl", "Shifting Sand Land", "C8", VanillaCategory.MAIN, "Desert dunes, oasis pool & stepped pyramid", "LEVEL_SSL", "SEQ_LEVEL_HOT", "BACKGROUND_DESERT", 0xFFEAB308) {
            levelDoc("LEVEL_SSL", "SEQ_LEVEL_HOT", "BACKGROUND_DESERT", 0xFFEAB308,
                platforms = listOf(
                    plat("Desert Start", 0f, 0f, 900f, 900f, 100f, 600f, SurfaceType.SAND),
                    plat("Oasis Pool", -600f, -20f, 300f, 600f, 80f, 600f, SurfaceType.WATER),
                    plat("Pyramid Base", 300f, 0f, -300f, 900f, 120f, 900f, SurfaceType.SAND),
                    plat("Pyramid Tier 2", 300f, 120f, -300f, 600f, 120f, 600f),
                    plat("Pyramid Cap", 300f, 240f, -300f, 300f, 120f, 300f)
                ),
                objects = listOf(
                    obj("Goomba", "MODEL_GOOMBA", "bhvGoomba", 150f, 40f, 780f),
                    obj("Pyramid Star", "MODEL_STAR", "bhvStar", 300f, 360f, -300f),
                    obj("Oasis Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", -600f, 60f, 300f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 3, 0x11)),
                zones = listOf(sharp("Pyramid Corners", -150f, 60f, -750f, 750f, 380f, 150f))
            )
        },
        VanillaLevelPreset("ddd", "Dire, Dire Docks", "C9", VanillaCategory.MAIN, "Submerged cavern, whirlpool basin & sub dock", "LEVEL_DDD", "SEQ_LEVEL_WATER", "BACKGROUND_OCEAN_SKY", 0xFF0284C7) {
            levelDoc("LEVEL_DDD", "SEQ_LEVEL_WATER", "BACKGROUND_OCEAN_SKY", 0xFF0284C7,
                platforms = listOf(
                    plat("Dock Entry", 0f, 80f, 900f, 600f, 100f, 600f),
                    plat("Outer Basin", 0f, -120f, 150f, 1200f, 80f, 900f, SurfaceType.WATER),
                    plat("Tunnel Ledge", 0f, 0f, -450f, 300f, 120f, 300f),
                    plat("Submarine Dock", 0f, -60f, -900f, 1200f, 80f, 600f, SurfaceType.WATER),
                    plat("Bowser Catwalk", 0f, 160f, -900f, 900f, 60f, 300f)
                ),
                objects = listOf(
                    obj("Blue Coin", "MODEL_BLUE_COIN", "bhvBlueCoin", 0f, -20f, 150f),
                    obj("Dock Star", "MODEL_STAR", "bhvStar", 0f, 260f, -900f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 3, 0x12)),
                zones = listOf(sharp("Catwalk Poles", -480f, 120f, -1080f, 480f, 240f, -720f))
            )
        },
        VanillaLevelPreset("sl", "Snowman's Land", "C10", VanillaCategory.MAIN, "Frozen pond, giant snowman peak & igloo ledge", "LEVEL_SL", "SEQ_LEVEL_SNOW", "BACKGROUND_SNOW_MOUNTAINS", 0xFF7DD3FC) {
            levelDoc("LEVEL_SL", "SEQ_LEVEL_SNOW", "BACKGROUND_SNOW_MOUNTAINS", 0xFFBAE6FD,
                platforms = listOf(
                    plat("Snow Start", 0f, 0f, 900f, 900f, 80f, 600f, SurfaceType.SLIPPERY),
                    plat("Frozen Pond", 0f, -40f, 150f, 900f, 60f, 900f, SurfaceType.SLIPPERY),
                    plat("Snowman Body", 0f, 160f, -300f, 600f, 160f, 600f, SurfaceType.SLIPPERY),
                    plat("Snowman Hat", 0f, 360f, -300f, 300f, 100f, 300f),
                    plat("Igloo Mound", -600f, 80f, -300f, 600f, 100f, 600f, SurfaceType.SLIPPERY)
                ),
                objects = listOf(
                    obj("Ice Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", 0f, 60f, 150f),
                    obj("Peak Star", "MODEL_STAR", "bhvStar", 0f, 470f, -300f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 2, 0x0A))
            )
        },
        VanillaLevelPreset("wdw", "Wet-Dry World", "C11", VanillaCategory.MAIN, "Adjusting water-level plaza, blocks & downtown", "LEVEL_WDW", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_GREEN_SKY", 0xFF14B8A6) {
            levelDoc("LEVEL_WDW", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_GREEN_SKY", 0xFF14B8A6,
                platforms = listOf(
                    plat("Start Block", 0f, 120f, 900f, 600f, 100f, 600f),
                    plat("Water Plaza", 0f, -20f, 150f, 1200f, 80f, 900f, SurfaceType.WATER),
                    plat("Checker Step", -450f, 120f, 150f, 300f, 120f, 300f),
                    plat("Mid Balcony", 300f, 240f, -150f, 600f, 100f, 600f),
                    plat("Top Roof", 0f, 360f, -750f, 600f, 100f, 600f)
                ),
                objects = listOf(
                    obj("Chuckya", "MODEL_CHUCKYA", "bhvGoomba", 300f, 310f, -150f),
                    obj("Arrow Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", -450f, 190f, 150f),
                    obj("Town Star", "MODEL_STAR", "bhvStar", 0f, 470f, -750f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 2, 0x0B)),
                zones = listOf(sharp("Grid Block Edges", -600f, 60f, 0f, -300f, 220f, 300f))
            )
        },
        VanillaLevelPreset("ttm", "Tall, Tall Mountain", "C12", VanillaCategory.MAIN, "Spiral mountain cliffs, waterfall log & peak", "LEVEL_TTM", "SEQ_LEVEL_GRASS", "BACKGROUND_BELOW_CLOUDS", 0xFF4ADE80) {
            levelDoc("LEVEL_TTM", "SEQ_LEVEL_GRASS", "BACKGROUND_BELOW_CLOUDS", 0xFF4ADE80,
                platforms = listOf(
                    plat("Base Ledge", 0f, 0f, 900f, 900f, 100f, 600f, SurfaceType.GRASS),
                    plat("Mushroom Step", -600f, 80f, 300f, 300f, 80f, 300f, SurfaceType.GRASS),
                    plat("Mid Cliff", 0f, 160f, 0f, 900f, 120f, 600f, SurfaceType.GRASS),
                    plat("Waterfall Log", 600f, 240f, -300f, 300f, 60f, 600f),
                    plat("Summit Peak", 0f, 420f, -600f, 600f, 120f, 600f, SurfaceType.GRASS)
                ),
                objects = listOf(
                    obj("Coin Ring", "MODEL_YELLOW_COIN", "bhvYellowCoin", -600f, 150f, 300f),
                    obj("Peak Star", "MODEL_STAR", "bhvStar", 0f, 540f, -600f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 2, 0x0C)),
                zones = listOf(sharp("Log Bridge Crisp", 430f, 180f, -600f, 770f, 300f, 0f))
            )
        },
        VanillaLevelPreset("thi", "Tiny-Huge Island", "C13", VanillaCategory.MAIN, "Scale-swap beach, hillside pipe & upper plateau", "LEVEL_THI", "SEQ_LEVEL_GRASS", "BACKGROUND_OCEAN_SKY", 0xFF34D399) {
            levelDoc("LEVEL_THI", "SEQ_LEVEL_GRASS", "BACKGROUND_OCEAN_SKY", 0xFF34D399,
                platforms = listOf(
                    plat("Beach Shore", 0f, 0f, 900f, 900f, 80f, 600f, SurfaceType.SAND),
                    plat("Lagoon Strip", -600f, -40f, 300f, 600f, 80f, 900f, SurfaceType.WATER),
                    plat("Hill Grass", 0f, 120f, 0f, 900f, 120f, 600f, SurfaceType.GRASS),
                    plat("Goomba Plateau", 300f, 260f, -600f, 600f, 120f, 600f, SurfaceType.GRASS),
                    plat("Warp Pipe Pad", -300f, 180f, -600f, 300f, 100f, 300f)
                ),
                objects = listOf(
                    obj("Huge Goomba", "MODEL_GOOMBA", "bhvGoomba", 300f, 320f, -600f),
                    obj("Koopa", "MODEL_KOOPA_WITH_SHELL", "bhvKoopa", 0f, 170f, 0f),
                    obj("Island Star", "MODEL_STAR", "bhvStar", -300f, 290f, -600f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 2, 0x0D))
            )
        },
        VanillaLevelPreset("ttc", "Tick Tock Clock", "C14", VanillaCategory.MAIN, "Vertical clockwork cogs & pendulum beam", "LEVEL_TTC", "SEQ_LEVEL_SLIDE", "BACKGROUND_GREEN_SKY", 0xFFF59E0B) {
            levelDoc("LEVEL_TTC", "SEQ_LEVEL_SLIDE", "BACKGROUND_GREEN_SKY", 0xFFF59E0B, Vec3Data(0f, 120f, 300f),
                platforms = listOf(
                    plat("Gear Base", 0f, 0f, 300f, 600f, 80f, 600f),
                    plat("Cog Step 1", 300f, 120f, 0f, 300f, 60f, 300f),
                    plat("Cog Step 2", 0f, 240f, -300f, 300f, 60f, 300f),
                    plat("Pendulum Beam", -300f, 360f, 0f, 300f, 60f, 600f),
                    plat("Clock Hand Top", 0f, 480f, 0f, 300f, 60f, 300f)
                ),
                objects = listOf(
                    obj("Amp", "MODEL_AMP", "bhvGoomba", -300f, 430f, 0f),
                    obj("Clock Star", "MODEL_STAR", "bhvStar", 0f, 590f, 0f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 3, 0x0E)),
                zones = listOf(sharp("Precision Cogs", -460f, 200f, -460f, 460f, 560f, 320f))
            )
        },
        VanillaLevelPreset("rr", "Rainbow Ride", "C15", VanillaCategory.MAIN, "Sky carpets, floating island & cruiser deck", "LEVEL_RR", "SEQ_LEVEL_SLIDE", "BACKGROUND_ABOVE_CLOUDS", 0xFFEC4899) {
            levelDoc("LEVEL_RR", "SEQ_LEVEL_SLIDE", "BACKGROUND_ABOVE_CLOUDS", 0xFFEC4899,
                platforms = listOf(
                    plat("Carpet Start", 0f, 120f, 900f, 600f, 60f, 600f),
                    plat("Floating Arch", 0f, 180f, 150f, 300f, 60f, 300f),
                    plat("Swing Deck", -450f, 240f, -300f, 600f, 80f, 300f),
                    plat("Cloud Cruiser", 450f, 300f, -600f, 600f, 100f, 900f),
                    plat("Big House Pad", 0f, 420f, -1050f, 600f, 80f, 600f)
                ),
                objects = listOf(
                    obj("Rainbow Star", "MODEL_STAR", "bhvStar", 0f, 530f, -1050f),
                    obj("Sky Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", 0f, 240f, 150f),
                    obj("Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", 450f, 370f, -600f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 3, 0x0F)),
                zones = listOf(sharp("Carpet Path Crisp", -180f, 120f, 0f, 180f, 260f, 320f))
            )
        },

        // ==================== CASTLE HUB (4) ====================
        VanillaLevelPreset("grounds", "Castle Grounds", "EXT", VanillaCategory.CASTLE, "Bridge, moat, garden hills & Peach's facade", "LEVEL_CASTLE_GROUNDS", "SEQ_SOUND_PLAYER", "BACKGROUND_OCEAN_SKY", 0xFF38BDF8) {
            levelDoc("LEVEL_CASTLE_GROUNDS", "SEQ_SOUND_PLAYER", "BACKGROUND_OCEAN_SKY", 0xFF38BDF8, Vec3Data(0f, 140f, 1050f),
                platforms = listOf(
                    plat("Spawn Path", 0f, 0f, 1050f, 600f, 80f, 300f, SurfaceType.GRASS),
                    plat("Entry Bridge", 0f, 40f, 600f, 300f, 60f, 600f),
                    plat("Moat Water", 0f, -80f, 300f, 1500f, 60f, 600f, SurfaceType.WATER),
                    plat("Main Front Lawn", 0f, 20f, -300f, 1500f, 100f, 900f, SurfaceType.GRASS),
                    plat("Castle Steps", 0f, 120f, -900f, 600f, 140f, 300f)
                ),
                objects = listOf(
                    obj("Welcome Sign", "MODEL_WOODEN_SIGNPOST", "bhvMessagePanel", -180f, 40f, 980f),
                    obj("1-Up", "MODEL_1UP", "bhv1Up", 600f, 80f, -300f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0A)),
                zones = listOf(sharp("Castle Bridge Edges", -180f, 0f, 280f, 180f, 140f, 920f))
            )
        },
        VanillaLevelPreset("castle", "Peach's Castle Inside", "HUB", VanillaCategory.CASTLE, "Main lobby, checkerboard floor & grand stairs", "LEVEL_CASTLE", "SEQ_LEVEL_INSIDE_CASTLE", "BACKGROUND_OCEAN_SKY", 0xFFC084FC) {
            levelDoc("LEVEL_CASTLE", "SEQ_LEVEL_INSIDE_CASTLE", "BACKGROUND_OCEAN_SKY", 0xFFC084FC, Vec3Data(0f, 120f, 750f),
                platforms = listOf(
                    plat("Grand Lobby", 0f, 0f, 300f, 1200f, 80f, 1200f),
                    plat("West Wing", -750f, 20f, 150f, 300f, 80f, 600f),
                    plat("East Wing", 750f, 20f, 150f, 300f, 80f, 600f),
                    plat("Stair Landing", 0f, 160f, -450f, 900f, 120f, 300f),
                    plat("Upper Mezzanine", 0f, 280f, -900f, 1200f, 100f, 600f)
                ),
                objects = listOf(
                    obj("Star Door Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", 0f, 350f, -900f),
                    obj("Bob-omb Sign", "MODEL_WOODEN_SIGNPOST", "bhvMessagePanel", -420f, 40f, 300f)
                ),
                warps = listOf(
                    WarpNode(0x0A, "LEVEL_CASTLE_GROUNDS", 1, 0x0A),
                    WarpNode(0x0B, "LEVEL_BOB", 1, 0x0A),
                    WarpNode(0x0C, "LEVEL_CASTLE_COURTYARD", 1, 0x0A)
                ),
                zones = listOf(sharp("Checker Floor Crisp", -620f, -60f, -320f, 620f, 80f, 920f))
            )
        },
        VanillaLevelPreset("courtyard", "Castle Courtyard", "HUB", VanillaCategory.CASTLE, "Stone square plaza, Boo fountain & hedges", "LEVEL_CASTLE_COURTYARD", "SEQ_SOUND_PLAYER", "BACKGROUND_OCEAN_SKY", 0xFFA78BFA) {
            levelDoc("LEVEL_CASTLE_COURTYARD", "SEQ_SOUND_PLAYER", "BACKGROUND_OCEAN_SKY", 0xFFA78BFA, Vec3Data(0f, 120f, 600f),
                platforms = listOf(
                    plat("Courtyard Floor", 0f, 0f, 0f, 1200f, 80f, 1200f),
                    plat("Center Fountain", 0f, 80f, 0f, 300f, 100f, 300f, SurfaceType.WATER),
                    plat("West Hedge", -750f, 120f, 0f, 300f, 180f, 900f, SurfaceType.GRASS),
                    plat("East Hedge", 750f, 120f, 0f, 300f, 180f, 900f, SurfaceType.GRASS)
                ),
                objects = listOf(
                    obj("Big Boo", "MODEL_BOO", "bhvBoo", 0f, 160f, -320f),
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", 0f, 150f, 0f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0A), WarpNode(0x0B, "LEVEL_BBH", 1, 0x0A))
            )
        },
        VanillaLevelPreset("ending", "Ending Cake Screen", "END", VanillaCategory.CASTLE, "Victory terrace overlooking Princess Peach's castle", "LEVEL_ENDING", "SEQ_EVENT_CUTSCENE_ENDING", "BACKGROUND_OCEAN_SKY", 0xFFF472B6) {
            levelDoc("LEVEL_ENDING", "SEQ_EVENT_CUTSCENE_ENDING", "BACKGROUND_OCEAN_SKY", 0xFFF472B6, Vec3Data(0f, 100f, 300f),
                platforms = listOf(
                    plat("Lawn Stage", 0f, 0f, 0f, 900f, 80f, 900f, SurfaceType.GRASS),
                    plat("Cake Pedestal", 0f, 60f, -150f, 300f, 80f, 300f)
                ),
                objects = listOf(
                    obj("Victory Star", "MODEL_STAR", "bhvStar", 0f, 180f, -150f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE_GROUNDS", 1, 0x0A))
            )
        },

        // ==================== BOWSER COURSES & ARENAS (6) ====================
        VanillaLevelPreset("bitdw", "Bowser in the Dark World", "B1", VanillaCategory.BOWSER, "Floating dark-world blocks, red coins & pipe", "LEVEL_BITDW", "SEQ_LEVEL_KOOPA_ROAD", "BACKGROUND_GREEN_SKY", 0xFF6366F1) {
            levelDoc("LEVEL_BITDW", "SEQ_LEVEL_KOOPA_ROAD", "BACKGROUND_GREEN_SKY", 0xFF6366F1,
                platforms = listOf(
                    plat("Start Block", 0f, 0f, 900f, 600f, 80f, 600f),
                    plat("Tilting Plank", 0f, 60f, 300f, 300f, 60f, 600f),
                    plat("Crystal Walk", 0f, 140f, -300f, 600f, 80f, 600f),
                    plat("Final Pipe Pad", 0f, 220f, -900f, 600f, 80f, 600f)
                ),
                objects = listOf(
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", 0f, 200f, -300f),
                    obj("Goomba", "MODEL_GOOMBA", "bhvGoomba", -150f, 190f, -300f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_BOWSER_1", 1, 0x0A)),
                zones = listOf(sharp("Plank Edges Sharp", -180f, 20f, 0f, 180f, 140f, 600f))
            )
        },
        VanillaLevelPreset("bowser1", "Bowser 1 Arena", "B1*", VanillaCategory.BOWSER, "Circular dark-world ring with outer bomb posts", "LEVEL_BOWSER_1", "SEQ_LEVEL_BOSS_KOOPA", "BACKGROUND_GREEN_SKY", 0xFF818CF8) {
            levelDoc("LEVEL_BOWSER_1", "SEQ_LEVEL_BOSS_KOOPA", "BACKGROUND_GREEN_SKY", 0xFF818CF8, Vec3Data(0f, 100f, 300f),
                platforms = listOf(
                    plat("Arena Center", 0f, 0f, 0f, 900f, 100f, 900f),
                    plat("Bomb Rim N", 0f, 20f, -600f, 300f, 60f, 300f),
                    plat("Bomb Rim S", 0f, 20f, 600f, 300f, 60f, 300f)
                ),
                objects = listOf(
                    obj("Key Star", "MODEL_STAR", "bhvStar", 0f, 120f, 0f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0A)),
                zones = listOf(sharp("Arena Rim", -460f, -60f, -460f, 460f, 80f, 460f))
            )
        },
        VanillaLevelPreset("bitfs", "Bowser in the Fire Sea", "B2", VanillaCategory.BOWSER, "Lava gauntlets, sinking steel & elevator climb", "LEVEL_BITFS", "SEQ_LEVEL_KOOPA_ROAD", "BACKGROUND_FLAMING_SKY", 0xFFEA580C) {
            levelDoc("LEVEL_BITFS", "SEQ_LEVEL_KOOPA_ROAD", "BACKGROUND_FLAMING_SKY", 0xFFEA580C,
                platforms = listOf(
                    plat("Sea of Lava", 0f, -120f, 0f, 1800f, 60f, 1800f, SurfaceType.BURNING),
                    plat("Entry Ledge", 0f, 0f, 900f, 600f, 80f, 600f),
                    plat("Steel Bridge", 0f, 80f, 300f, 300f, 60f, 600f),
                    plat("Sinking Grill", 0f, 160f, -300f, 600f, 60f, 600f),
                    plat("Elevator Top", 0f, 300f, -900f, 600f, 80f, 600f)
                ),
                objects = listOf(
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", 0f, 220f, -300f),
                    obj("Heart", "MODEL_HEART", "bhvRecoveryHeart", 0f, 140f, 300f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_BOWSER_2", 1, 0x0A)),
                zones = listOf(sharp("Grill Corners", -320f, 110f, -620f, 320f, 240f, 20f))
            )
        },
        VanillaLevelPreset("bowser2", "Bowser 2 Arena", "B2*", VanillaCategory.BOWSER, "Tilting octagonal platform over bubbling lava", "LEVEL_BOWSER_2", "SEQ_LEVEL_BOSS_KOOPA", "BACKGROUND_FLAMING_SKY", 0xFFF97316) {
            levelDoc("LEVEL_BOWSER_2", "SEQ_LEVEL_BOSS_KOOPA", "BACKGROUND_FLAMING_SKY", 0xFFF97316, Vec3Data(0f, 100f, 300f),
                platforms = listOf(
                    plat("Lava Void", 0f, -200f, 0f, 1800f, 60f, 1800f, SurfaceType.BURNING),
                    plat("Tilting Arena", 0f, 0f, 0f, 900f, 100f, 900f)
                ),
                objects = listOf(
                    obj("Basement Key Star", "MODEL_STAR", "bhvStar", 0f, 120f, 0f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 3, 0x0A))
            )
        },
        VanillaLevelPreset("bits", "Bowser in the Sky", "B3", VanillaCategory.BOWSER, "Final sky gauntlet with steep jumps & pipe", "LEVEL_BITS", "SEQ_LEVEL_KOOPA_ROAD", "BACKGROUND_PURPLE_SKY", 0xFF9333EA) {
            levelDoc("LEVEL_BITS", "SEQ_LEVEL_KOOPA_ROAD", "BACKGROUND_PURPLE_SKY", 0xFF9333EA,
                platforms = listOf(
                    plat("Sky Start", 0f, 0f, 900f, 600f, 80f, 600f),
                    plat("Conveyor Span", 0f, 120f, 300f, 300f, 60f, 600f),
                    plat("Spinner Island", 0f, 240f, -300f, 600f, 80f, 600f),
                    plat("Final Steps", 0f, 380f, -900f, 600f, 100f, 600f)
                ),
                objects = listOf(
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", 0f, 300f, -300f),
                    obj("1-Up", "MODEL_1UP", "bhv1Up", 180f, 440f, -900f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_BOWSER_3", 1, 0x0A)),
                zones = listOf(sharp("Final Steps Crisp", -320f, 300f, -1220f, 320f, 480f, -580f))
            )
        },
        VanillaLevelPreset("bowser3", "Bowser 3 Arena", "B3*", VanillaCategory.BOWSER, "Breakaway star ring floating above the sky", "LEVEL_BOWSER_3", "SEQ_LEVEL_BOSS_KOOPA_FINAL", "BACKGROUND_PURPLE_SKY", 0xFFA855F7) {
            levelDoc("LEVEL_BOWSER_3", "SEQ_LEVEL_BOSS_KOOPA_FINAL", "BACKGROUND_PURPLE_SKY", 0xFFA855F7, Vec3Data(0f, 100f, 300f),
                platforms = listOf(
                    plat("Star Core Arena", 0f, 0f, 0f, 900f, 100f, 900f),
                    plat("Outer Shard E", 600f, 0f, 0f, 300f, 80f, 300f),
                    plat("Outer Shard W", -600f, 0f, 0f, 300f, 80f, 300f),
                    plat("Outer Shard N", 0f, 0f, -600f, 300f, 80f, 300f)
                ),
                objects = listOf(
                    obj("Grand Star", "MODEL_STAR", "bhvStar", 0f, 150f, 0f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_ENDING", 1, 0x0A)),
                zones = listOf(sharp("Breakaway Shards", -760f, -80f, -760f, 760f, 80f, 760f))
            )
        },

        // ==================== CAP COURSES (3) ====================
        VanillaLevelPreset("totwc", "Tower of the Wing Cap", "WC", VanillaCategory.CAPS, "Sky tower switch pad surrounded by coin rings", "LEVEL_TOTWC", "SEQ_LEVEL_SLIDE", "BACKGROUND_ABOVE_CLOUDS", 0xFFEF4444) {
            levelDoc("LEVEL_TOTWC", "SEQ_LEVEL_SLIDE", "BACKGROUND_ABOVE_CLOUDS", 0xFFEF4444, Vec3Data(0f, 220f, 0f),
                platforms = listOf(
                    plat("Wing Cap Tower", 0f, 120f, 0f, 600f, 120f, 600f),
                    plat("Cloud East", 750f, 0f, 0f, 300f, 60f, 300f),
                    plat("Cloud West", -750f, 0f, 0f, 300f, 60f, 300f)
                ),
                objects = listOf(
                    obj("Red Coin 1", "MODEL_RED_COIN", "bhvRedCoin", 600f, 240f, 0f),
                    obj("Red Coin 2", "MODEL_RED_COIN", "bhvRedCoin", -600f, 240f, 0f),
                    obj("Wing Cap Star", "MODEL_STAR", "bhvStar", 0f, 240f, 0f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0A))
            )
        },
        VanillaLevelPreset("cotmc", "Cavern of the Metal Cap", "MC", VanillaCategory.CAPS, "Fast river channel, waterfall & green switch", "LEVEL_COTMC", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_GREEN_SKY", 0xFF10B981) {
            levelDoc("LEVEL_COTMC", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_GREEN_SKY", 0xFF10B981,
                platforms = listOf(
                    plat("Cavern River", 0f, -20f, 300f, 600f, 60f, 1200f, SurfaceType.WATER),
                    plat("Switch Island", 0f, 60f, -600f, 600f, 100f, 600f),
                    plat("Waterfall Ledge", 450f, 140f, -300f, 300f, 80f, 300f)
                ),
                objects = listOf(
                    obj("Green Cap Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", 0f, 130f, -600f),
                    obj("Metal Cap Star", "MODEL_STAR", "bhvStar", 0f, 180f, -720f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_HMC", 1, 0x0A))
            )
        },
        VanillaLevelPreset("vcutm", "Vanish Cap Under the Moat", "VC", VanillaCategory.CAPS, "Steep moat chute, seesaws & blue switch pad", "LEVEL_VCUTM", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_OCEAN_SKY", 0xFF3B82F6) {
            levelDoc("LEVEL_VCUTM", "SEQ_LEVEL_UNDERGROUND", "BACKGROUND_OCEAN_SKY", 0xFF3B82F6,
                platforms = listOf(
                    plat("Chute Drop", 0f, 220f, 900f, 600f, 80f, 600f, SurfaceType.SLIPPERY),
                    plat("Seesaw Span", 0f, 100f, 150f, 300f, 60f, 600f),
                    plat("Blue Switch Pad", 0f, 0f, -600f, 600f, 80f, 600f)
                ),
                objects = listOf(
                    obj("Blue Cap Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", 0f, 70f, -600f),
                    obj("Vanish Cap Star", "MODEL_STAR", "bhvStar", 0f, 140f, -680f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE_GROUNDS", 1, 0x0A)),
                zones = listOf(sharp("Seesaw Edges", -180f, 40f, -150f, 180f, 160f, 450f))
            )
        },

        // ==================== SECRET COURSES (4) ====================
        VanillaLevelPreset("pss", "The Princess's Secret Slide", "PSS", VanillaCategory.SECRET, "High-speed royal wooden slide to the finish box", "LEVEL_PSS", "SEQ_LEVEL_SLIDE", "BACKGROUND_OCEAN_SKY", 0xFFFACC15) {
            levelDoc("LEVEL_PSS", "SEQ_LEVEL_SLIDE", "BACKGROUND_OCEAN_SKY", 0xFFFACC15, Vec3Data(0f, 420f, 900f),
                platforms = listOf(
                    plat("Top Entry", 0f, 340f, 900f, 600f, 80f, 600f),
                    plat("Slide Upper", 0f, 220f, 300f, 300f, 60f, 600f, SurfaceType.SLIPPERY),
                    plat("Slide Lower", 300f, 100f, -300f, 300f, 60f, 600f, SurfaceType.SLIPPERY),
                    plat("Finish Room", 300f, 0f, -900f, 600f, 80f, 600f)
                ),
                objects = listOf(
                    obj("Slide Coin", "MODEL_YELLOW_COIN", "bhvYellowCoin", 0f, 280f, 300f),
                    obj("Finish Box", "MODEL_EXCLAMATION_BOX", "bhvExclamationBox", 300f, 70f, -900f),
                    obj("Slide Star", "MODEL_STAR", "bhvStar", 300f, 140f, -960f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0A)),
                zones = listOf(sharp("Slide Rails Crisp", -180f, 160f, -600f, 480f, 320f, 600f))
            )
        },
        VanillaLevelPreset("sa", "The Secret Aquarium", "SA", VanillaCategory.SECRET, "Sunlit flooded chamber with 8 hidden red coins", "LEVEL_SA", "SEQ_LEVEL_WATER", "BACKGROUND_OCEAN_SKY", 0xFF06B6D4) {
            levelDoc("LEVEL_SA", "SEQ_LEVEL_WATER", "BACKGROUND_OCEAN_SKY", 0xFF06B6D4, Vec3Data(0f, 120f, 0f),
                platforms = listOf(
                    plat("Aquarium Tank", 0f, -120f, 0f, 1200f, 80f, 1200f, SurfaceType.WATER),
                    plat("Sand Floor", 0f, -180f, 0f, 1200f, 60f, 1200f, SurfaceType.SAND)
                ),
                objects = listOf(
                    obj("Red Coin N", "MODEL_RED_COIN", "bhvRedCoin", 0f, 40f, -350f),
                    obj("Red Coin S", "MODEL_RED_COIN", "bhvRedCoin", 0f, 40f, 350f),
                    obj("Aquarium Star", "MODEL_STAR", "bhvStar", 0f, 80f, 0f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 1, 0x0A))
            )
        },
        VanillaLevelPreset("wmotr", "Wing Mario Over the Rainbow", "WMOTR", VanillaCategory.SECRET, "Floating cloud islands, cannon & rainbow red coins", "LEVEL_WMOTR", "SEQ_LEVEL_SLIDE", "BACKGROUND_ABOVE_CLOUDS", 0xFFF43F5E) {
            levelDoc("LEVEL_WMOTR", "SEQ_LEVEL_SLIDE", "BACKGROUND_ABOVE_CLOUDS", 0xFFF43F5E, Vec3Data(0f, 160f, 600f),
                platforms = listOf(
                    plat("Main Cloud", 0f, 80f, 600f, 600f, 80f, 600f),
                    plat("Cloud West", -600f, 140f, 0f, 300f, 80f, 300f),
                    plat("Cloud East", 600f, 140f, 0f, 300f, 80f, 300f),
                    plat("Arch Cloud", 0f, 240f, -600f, 600f, 80f, 300f)
                ),
                objects = listOf(
                    obj("Red Coin", "MODEL_RED_COIN", "bhvRedCoin", 0f, 310f, -600f),
                    obj("Wing Star", "MODEL_STAR", "bhvStar", 0f, 220f, 600f)
                ),
                warps = listOf(WarpNode(0x0A, "LEVEL_CASTLE", 2, 0x0A))
            )
        },
        VanillaLevelPreset("castle_basement", "Castle Basement & Moat Hall", "BSM", VanillaCategory.SECRET, "Basement corridor connecting HMC, LLL, SSL & DDD", "LEVEL_CASTLE", "SEQ_LEVEL_INSIDE_CASTLE", "BACKGROUND_OCEAN_SKY", 0xFF64748B) {
            levelDoc("LEVEL_CASTLE", "SEQ_LEVEL_INSIDE_CASTLE", "BACKGROUND_OCEAN_SKY", 0xFF64748B, Vec3Data(0f, 100f, 600f),
                platforms = listOf(
                    plat("Basement Hub", 0f, 0f, 0f, 1200f, 80f, 1200f),
                    plat("Lava Hall", 600f, 0f, -600f, 600f, 80f, 300f),
                    plat("Moat Tunnel", -600f, -40f, -300f, 600f, 80f, 300f, SurfaceType.WATER)
                ),
                objects = listOf(
                    obj("Door Sign", "MODEL_WOODEN_SIGNPOST", "bhvMessagePanel", 0f, 50f, 300f),
                    obj("Toad Star", "MODEL_STAR", "bhvStar", 0f, 100f, -300f)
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
            notes = "Imported from CoopForge SM64 vanilla catalog (${preset.levelId}).",
            level = preset.builder()
        )
    }
}
