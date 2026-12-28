package com.example.data

data class VanillaLevelPreset(
    val id: String,
    val name: String,
    val courseCode: String,
    val subtitle: String,
    val levelId: String,
    val musicSeq: String,
    val skyboxId: String,
    val accentArgb: Long,
    val builder: () -> LevelDocument
)

object VanillaLevelPresets {
    val all: List<VanillaLevelPreset> = listOf(
        VanillaLevelPreset(
            id = "bob",
            name = "Bob-omb Battlefield",
            courseCode = "C1",
            subtitle = "Main meadow, stone bridge, chain-chomp hill & summit path",
            levelId = "LEVEL_BOB",
            musicSeq = "SEQ_LEVEL_GRASS",
            skyboxId = "BACKGROUND_OCEAN_SKY",
            accentArgb = 0xFF22C55E
        ) {
            LevelDocument(
                levelId = "LEVEL_BOB",
                areaId = 1,
                musicSeq = "SEQ_LEVEL_GRASS",
                skyboxId = "BACKGROUND_OCEAN_SKY",
                ambientColorArgb = 0xFF38BDF8,
                marioSpawn = Vec3Data(0f, 140f, 900f),
                platforms = listOf(
                    TerrainPlatform(name = "Start Meadow", x = 0f, y = 0f, z = 900f, width = 900f, height = 100f, depth = 600f, surface = SurfaceType.GRASS, colorArgb = SurfaceType.GRASS.defaultColor),
                    TerrainPlatform(name = "Stone Bridge", x = 0f, y = 20f, z = 300f, width = 300f, height = 60f, depth = 600f, surface = SurfaceType.DEFAULT, colorArgb = SurfaceType.DEFAULT.defaultColor),
                    TerrainPlatform(name = "Central Field", x = 0f, y = 0f, z = -300f, width = 900f, height = 100f, depth = 600f, surface = SurfaceType.GRASS, colorArgb = SurfaceType.GRASS.defaultColor),
                    TerrainPlatform(name = "Chomp Clearing", x = 600f, y = 120f, z = -300f, width = 600f, height = 100f, depth = 600f, surface = SurfaceType.SAND, colorArgb = SurfaceType.SAND.defaultColor),
                    TerrainPlatform(name = "Slope Tier 1", x = -600f, y = 120f, z = -300f, width = 300f, height = 100f, depth = 600f, surface = SurfaceType.GRASS, colorArgb = SurfaceType.GRASS.defaultColor),
                    TerrainPlatform(name = "Slope Tier 2", x = -600f, y = 240f, z = -900f, width = 600f, height = 120f, depth = 600f, surface = SurfaceType.GRASS, colorArgb = SurfaceType.GRASS.defaultColor),
                    TerrainPlatform(name = "Summit Pad", x = 0f, y = 360f, z = -900f, width = 600f, height = 120f, depth = 600f, surface = SurfaceType.DEFAULT, colorArgb = SurfaceType.DEFAULT.defaultColor)
                ),
                objects = listOf(
                    LevelObject(name = "Bob-omb Buddy", modelId = "MODEL_BOBOMB_BUDDY", behavior = "bhvBobombBuddy", x = 220f, y = 40f, z = 820f),
                    LevelObject(name = "Goomba Guard", modelId = "MODEL_GOOMBA", behavior = "bhvGoomba", x = -180f, y = 40f, z = -220f),
                    LevelObject(name = "Black Bob-omb", modelId = "MODEL_BLACK_BOBOMB", behavior = "bhvBobomb", x = 580f, y = 160f, z = -300f),
                    LevelObject(name = "Bridge Coin 1", modelId = "MODEL_YELLOW_COIN", behavior = "bhvYellowCoin", x = 0f, y = 80f, z = 420f),
                    LevelObject(name = "Bridge Coin 2", modelId = "MODEL_YELLOW_COIN", behavior = "bhvYellowCoin", x = 0f, y = 80f, z = 180f),
                    LevelObject(name = "Red Coin", modelId = "MODEL_RED_COIN", behavior = "bhvRedCoin", x = -600f, y = 300f, z = -900f),
                    LevelObject(name = "Summit Star", modelId = "MODEL_STAR", behavior = "bhvStar", x = 0f, y = 470f, z = -900f, bhvParams = 0x00000000L)
                ),
                warps = listOf(
                    WarpNode(id = 0x0A, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x0A, checkpoint = false),
                    WarpNode(id = 0xF0, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x32, checkpoint = true)
                ),
                noSmoothZones = listOf(
                    NoSmoothZone(name = "Stone Bridge Edges", minX = -200f, minY = -60f, minZ = 0f, maxX = 200f, maxY = 160f, maxZ = 600f, protectTexture = true, protectGeometry = true)
                )
            )
        },
        VanillaLevelPreset(
            id = "wf",
            name = "Whomp's Fortress",
            courseCode = "C2",
            subtitle = "Stepped stone courtyard, Thwomp lane & towering top deck",
            levelId = "LEVEL_WF",
            musicSeq = "SEQ_LEVEL_GRASS",
            skyboxId = "BACKGROUND_BELOW_CLOUDS",
            accentArgb = 0xFF94A3B8
        ) {
            LevelDocument(
                levelId = "LEVEL_WF",
                areaId = 1,
                musicSeq = "SEQ_LEVEL_GRASS",
                skyboxId = "BACKGROUND_BELOW_CLOUDS",
                ambientColorArgb = 0xFF94A3B8,
                marioSpawn = Vec3Data(0f, 140f, 900f),
                platforms = listOf(
                    TerrainPlatform(name = "Entry Terrace", x = 0f, y = 0f, z = 900f, width = 600f, height = 100f, depth = 600f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Drawbridge Slab", x = 0f, y = 120f, z = 300f, width = 300f, height = 80f, depth = 600f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Lower Wall", x = 0f, y = 120f, z = -300f, width = 900f, height = 120f, depth = 600f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Thwomp Ledge", x = 600f, y = 240f, z = -300f, width = 300f, height = 100f, depth = 600f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Grass Balcony", x = -600f, y = 240f, z = -300f, width = 300f, height = 100f, depth = 600f, surface = SurfaceType.GRASS, colorArgb = SurfaceType.GRASS.defaultColor),
                    TerrainPlatform(name = "Fortress Top", x = 0f, y = 360f, z = -900f, width = 600f, height = 120f, depth = 600f, surface = SurfaceType.DEFAULT)
                ),
                objects = listOf(
                    LevelObject(name = "Thwomp", modelId = "MODEL_THWOMP", behavior = "bhvThwomp", x = 600f, y = 320f, z = -300f),
                    LevelObject(name = "Brick Box", modelId = "MODEL_EXCLAMATION_BOX", behavior = "bhvExclamationBox", x = -600f, y = 310f, z = -300f),
                    LevelObject(name = "Tower Star", modelId = "MODEL_STAR", behavior = "bhvStar", x = 0f, y = 470f, z = -900f)
                ),
                warps = listOf(
                    WarpNode(id = 0x0A, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x0B)
                ),
                noSmoothZones = listOf(
                    NoSmoothZone(name = "Fortress Steps", minX = -220f, minY = 60f, minZ = 0f, maxX = 220f, maxY = 240f, maxZ = 600f, protectTexture = true, protectGeometry = true)
                )
            )
        },
        VanillaLevelPreset(
            id = "jrb",
            name = "Jolly Roger Bay",
            courseCode = "C3",
            subtitle = "Sandy cove dock, crystal lagoon & sunken ship deck",
            levelId = "LEVEL_JRB",
            musicSeq = "SEQ_LEVEL_WATER",
            skyboxId = "BACKGROUND_ABOVE_CLOUDS",
            accentArgb = 0xFF0EA5E9
        ) {
            LevelDocument(
                levelId = "LEVEL_JRB",
                areaId = 1,
                musicSeq = "SEQ_LEVEL_WATER",
                skyboxId = "BACKGROUND_ABOVE_CLOUDS",
                ambientColorArgb = 0xFF0EA5E9,
                marioSpawn = Vec3Data(0f, 140f, 900f),
                platforms = listOf(
                    TerrainPlatform(name = "Shore Sand", x = 0f, y = 0f, z = 900f, width = 900f, height = 100f, depth = 600f, surface = SurfaceType.SAND, colorArgb = SurfaceType.SAND.defaultColor),
                    TerrainPlatform(name = "Wooden Dock", x = 0f, y = 40f, z = 450f, width = 300f, height = 60f, depth = 300f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Bay Lagoon", x = 0f, y = -80f, z = -300f, width = 1200f, height = 80f, depth = 1200f, surface = SurfaceType.WATER, colorArgb = SurfaceType.WATER.defaultColor),
                    TerrainPlatform(name = "Sea Pillar", x = -450f, y = 120f, z = -300f, width = 300f, height = 160f, depth = 300f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Ship Bow", x = 300f, y = 120f, z = -600f, width = 600f, height = 100f, depth = 300f, surface = SurfaceType.DEFAULT)
                ),
                objects = listOf(
                    LevelObject(name = "Blue Coin", modelId = "MODEL_BLUE_COIN", behavior = "bhvBlueCoin", x = 0f, y = 20f, z = -150f),
                    LevelObject(name = "Ship Star", modelId = "MODEL_STAR", behavior = "bhvStar", x = 300f, y = 230f, z = -600f),
                    LevelObject(name = "Signpost", modelId = "MODEL_WOODEN_SIGNPOST", behavior = "bhvMessagePanel", x = -220f, y = 40f, z = 820f)
                ),
                warps = listOf(
                    WarpNode(id = 0x0A, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x0C)
                )
            )
        },
        VanillaLevelPreset(
            id = "ccm",
            name = "Cool, Cool Mountain",
            courseCode = "C4",
            subtitle = "Frosty cabin ridge, slippery ice bridge & snow ledge",
            levelId = "LEVEL_CCM",
            musicSeq = "SEQ_LEVEL_SNOW",
            skyboxId = "BACKGROUND_SNOW_MOUNTAINS",
            accentArgb = 0xFF38BDF8
        ) {
            LevelDocument(
                levelId = "LEVEL_CCM",
                areaId = 1,
                musicSeq = "SEQ_LEVEL_SNOW",
                skyboxId = "BACKGROUND_SNOW_MOUNTAINS",
                ambientColorArgb = 0xFF7DD3FC,
                marioSpawn = Vec3Data(0f, 380f, 900f),
                platforms = listOf(
                    TerrainPlatform(name = "Cabin Ridge", x = 0f, y = 240f, z = 900f, width = 600f, height = 120f, depth = 600f, surface = SurfaceType.SLIPPERY, colorArgb = SurfaceType.SLIPPERY.defaultColor),
                    TerrainPlatform(name = "Ice Bridge", x = 0f, y = 120f, z = 300f, width = 300f, height = 80f, depth = 600f, surface = SurfaceType.SLIPPERY, colorArgb = SurfaceType.SLIPPERY.defaultColor),
                    TerrainPlatform(name = "Mid Snowbank", x = 300f, y = 0f, z = -300f, width = 900f, height = 100f, depth = 600f, surface = SurfaceType.SLIPPERY, colorArgb = SurfaceType.SLIPPERY.defaultColor),
                    TerrainPlatform(name = "Lower Ledge", x = -300f, y = -120f, z = -900f, width = 600f, height = 100f, depth = 600f, surface = SurfaceType.SLIPPERY, colorArgb = SurfaceType.SLIPPERY.defaultColor),
                    TerrainPlatform(name = "Void Drop", x = 600f, y = -280f, z = -900f, width = 600f, height = 40f, depth = 600f, surface = SurfaceType.DEATH_PLANE, colorArgb = SurfaceType.DEATH_PLANE.defaultColor)
                ),
                objects = listOf(
                    LevelObject(name = "1-Up Mushroom", modelId = "MODEL_1UP", behavior = "bhv1Up", x = -300f, y = -40f, z = -900f),
                    LevelObject(name = "Ice Coin 1", modelId = "MODEL_YELLOW_COIN", behavior = "bhvYellowCoin", x = 0f, y = 180f, z = 300f),
                    LevelObject(name = "Mountain Star", modelId = "MODEL_STAR", behavior = "bhvStar", x = 300f, y = 120f, z = -300f)
                ),
                warps = listOf(
                    WarpNode(id = 0x0A, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x0D)
                ),
                noSmoothZones = listOf(
                    NoSmoothZone(name = "Crisp Ice Bridge", minX = -180f, minY = 40f, minZ = 0f, maxX = 180f, maxY = 220f, maxZ = 600f, protectTexture = true, protectGeometry = true)
                )
            )
        },
        VanillaLevelPreset(
            id = "lll",
            name = "Lethal Lava Land",
            courseCode = "C7",
            subtitle = "Lava sea basin with crisp volcanic islands & bully pad",
            levelId = "LEVEL_LLL",
            musicSeq = "SEQ_LEVEL_HOT",
            skyboxId = "BACKGROUND_FLAMING_SKY",
            accentArgb = 0xFFF97316
        ) {
            LevelDocument(
                levelId = "LEVEL_LLL",
                areaId = 1,
                musicSeq = "SEQ_LEVEL_HOT",
                skyboxId = "BACKGROUND_FLAMING_SKY",
                ambientColorArgb = 0xFFF97316,
                marioSpawn = Vec3Data(0f, 160f, 600f),
                platforms = listOf(
                    TerrainPlatform(name = "Lava Sea", x = 0f, y = -40f, z = 0f, width = 1800f, height = 60f, depth = 1800f, surface = SurfaceType.BURNING, colorArgb = SurfaceType.BURNING.defaultColor),
                    TerrainPlatform(name = "Entry Arch Pad", x = 0f, y = 40f, z = 600f, width = 600f, height = 80f, depth = 300f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Grate Bridge", x = 0f, y = 40f, z = 150f, width = 300f, height = 60f, depth = 600f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Bully Arena", x = 0f, y = 80f, z = -300f, width = 600f, height = 100f, depth = 600f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Volcano Step", x = 600f, y = 160f, z = -300f, width = 300f, height = 140f, depth = 300f, surface = SurfaceType.DEFAULT)
                ),
                objects = listOf(
                    LevelObject(name = "Red Coin 1", modelId = "MODEL_RED_COIN", behavior = "bhvRedCoin", x = 0f, y = 140f, z = -300f),
                    LevelObject(name = "Recovery Heart", modelId = "MODEL_HEART", behavior = "bhvRecoveryHeart", x = 0f, y = 100f, z = 450f),
                    LevelObject(name = "Lava Star", modelId = "MODEL_STAR", behavior = "bhvStar", x = 600f, y = 280f, z = -300f)
                ),
                warps = listOf(
                    WarpNode(id = 0x0A, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x10)
                ),
                noSmoothZones = listOf(
                    NoSmoothZone(name = "Grate Bridge Sharp", minX = -180f, minY = -20f, minZ = -150f, maxX = 180f, maxY = 140f, maxZ = 450f, protectTexture = true, protectGeometry = true)
                )
            )
        },
        VanillaLevelPreset(
            id = "ssl",
            name = "Shifting Sand Land",
            courseCode = "C8",
            subtitle = "Desert dunes, oasis pool & stepped pyramid plateau",
            levelId = "LEVEL_SSL",
            musicSeq = "SEQ_LEVEL_HOT",
            skyboxId = "BACKGROUND_DESERT",
            accentArgb = 0xFFEAB308
        ) {
            LevelDocument(
                levelId = "LEVEL_SSL",
                areaId = 1,
                musicSeq = "SEQ_LEVEL_HOT",
                skyboxId = "BACKGROUND_DESERT",
                ambientColorArgb = 0xFFEAB308,
                marioSpawn = Vec3Data(0f, 140f, 900f),
                platforms = listOf(
                    TerrainPlatform(name = "Desert Start", x = 0f, y = 0f, z = 900f, width = 900f, height = 100f, depth = 600f, surface = SurfaceType.SAND, colorArgb = SurfaceType.SAND.defaultColor),
                    TerrainPlatform(name = "Oasis Pool", x = -600f, y = -20f, z = 300f, width = 600f, height = 80f, depth = 600f, surface = SurfaceType.WATER, colorArgb = SurfaceType.WATER.defaultColor),
                    TerrainPlatform(name = "Pyramid Base", x = 300f, y = 0f, z = -300f, width = 900f, height = 120f, depth = 900f, surface = SurfaceType.SAND, colorArgb = SurfaceType.SAND.defaultColor),
                    TerrainPlatform(name = "Pyramid Tier 2", x = 300f, y = 120f, z = -300f, width = 600f, height = 120f, depth = 600f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Pyramid Cap", x = 300f, y = 240f, z = -300f, width = 300f, height = 120f, depth = 300f, surface = SurfaceType.DEFAULT)
                ),
                objects = listOf(
                    LevelObject(name = "Goomba", modelId = "MODEL_GOOMBA", behavior = "bhvGoomba", x = 150f, y = 40f, z = 780f),
                    LevelObject(name = "Pyramid Star", modelId = "MODEL_STAR", behavior = "bhvStar", x = 300f, y = 360f, z = -300f),
                    LevelObject(name = "Coin", modelId = "MODEL_YELLOW_COIN", behavior = "bhvYellowCoin", x = -600f, y = 60f, z = 300f)
                ),
                warps = listOf(
                    WarpNode(id = 0x0A, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x11)
                ),
                noSmoothZones = listOf(
                    NoSmoothZone(name = "Pyramid Corners", minX = -150f, minY = 60f, minZ = -750f, maxX = 750f, maxY = 380f, maxZ = 150f, protectTexture = true, protectGeometry = true)
                )
            )
        },
        VanillaLevelPreset(
            id = "courtyard",
            name = "Peach's Courtyard",
            courseCode = "HUB",
            subtitle = "Square stone plaza, Boos' fountain & garden walls",
            levelId = "LEVEL_CASTLE_COURTYARD",
            musicSeq = "SEQ_SOUND_PLAYER",
            skyboxId = "BACKGROUND_OCEAN_SKY",
            accentArgb = 0xFFA78BFA
        ) {
            LevelDocument(
                levelId = "LEVEL_CASTLE_COURTYARD",
                areaId = 1,
                musicSeq = "SEQ_SOUND_PLAYER",
                skyboxId = "BACKGROUND_OCEAN_SKY",
                ambientColorArgb = 0xFFA78BFA,
                marioSpawn = Vec3Data(0f, 120f, 600f),
                platforms = listOf(
                    TerrainPlatform(name = "Courtyard Floor", x = 0f, y = 0f, z = 0f, width = 1200f, height = 80f, depth = 1200f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Center Fountain", x = 0f, y = 80f, z = 0f, width = 300f, height = 100f, depth = 300f, surface = SurfaceType.WATER, colorArgb = SurfaceType.WATER.defaultColor),
                    TerrainPlatform(name = "West Hedge", x = -750f, y = 120f, z = 0f, width = 300f, height = 180f, depth = 900f, surface = SurfaceType.GRASS, colorArgb = SurfaceType.GRASS.defaultColor),
                    TerrainPlatform(name = "East Hedge", x = 750f, y = 120f, z = 0f, width = 300f, height = 180f, depth = 900f, surface = SurfaceType.GRASS, colorArgb = SurfaceType.GRASS.defaultColor)
                ),
                objects = listOf(
                    LevelObject(name = "Big Boo", modelId = "MODEL_BOO", behavior = "bhvBoo", x = 0f, y = 160f, z = -320f),
                    LevelObject(name = "Red Coin", modelId = "MODEL_RED_COIN", behavior = "bhvRedCoin", x = 0f, y = 150f, z = 0f)
                ),
                warps = listOf(
                    WarpNode(id = 0x0A, destLevel = "LEVEL_CASTLE", destArea = 1, destNode = 0x0A),
                    WarpNode(id = 0x0B, destLevel = "LEVEL_BBH", destArea = 1, destNode = 0x0A)
                )
            )
        },
        VanillaLevelPreset(
            id = "ttc",
            name = "Tick Tock Clock",
            courseCode = "C14",
            subtitle = "Vertical clockwork tower with crisp stacked platforms",
            levelId = "LEVEL_TTC",
            musicSeq = "SEQ_LEVEL_SLIDE",
            skyboxId = "BACKGROUND_GREEN_SKY",
            accentArgb = 0xFFF59E0B
        ) {
            LevelDocument(
                levelId = "LEVEL_TTC",
                areaId = 1,
                musicSeq = "SEQ_LEVEL_SLIDE",
                skyboxId = "BACKGROUND_GREEN_SKY",
                ambientColorArgb = 0xFFF59E0B,
                marioSpawn = Vec3Data(0f, 120f, 300f),
                platforms = listOf(
                    TerrainPlatform(name = "Gear Base", x = 0f, y = 0f, z = 300f, width = 600f, height = 80f, depth = 600f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Cog Step 1", x = 300f, y = 120f, z = 0f, width = 300f, height = 60f, depth = 300f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Cog Step 2", x = 0f, y = 240f, z = -300f, width = 300f, height = 60f, depth = 300f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Pendulum Beam", x = -300f, y = 360f, z = 0f, width = 300f, height = 60f, depth = 600f, surface = SurfaceType.DEFAULT),
                    TerrainPlatform(name = "Clock Hand Top", x = 0f, y = 480f, z = 0f, width = 300f, height = 60f, depth = 300f, surface = SurfaceType.DEFAULT)
                ),
                objects = listOf(
                    LevelObject(name = "Amp", modelId = "MODEL_AMP", behavior = "bhvGoomba", x = -300f, y = 430f, z = 0f),
                    LevelObject(name = "Clock Star", modelId = "MODEL_STAR", behavior = "bhvStar", x = 0f, y = 590f, z = 0f)
                ),
                warps = listOf(
                    WarpNode(id = 0x0A, destLevel = "LEVEL_CASTLE", destArea = 3, destNode = 0x0A)
                ),
                noSmoothZones = listOf(
                    NoSmoothZone(name = "Precision Cogs", minX = -460f, minY = 200f, minZ = -460f, maxX = 460f, maxY = 560f, maxZ = 320f, protectTexture = true, protectGeometry = true)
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
            notes = "Imported from CoopForge SM64 vanilla preset (${preset.levelId}).",
            level = preset.builder()
        )
    }
}
