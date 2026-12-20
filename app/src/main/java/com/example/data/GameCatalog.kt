package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.R

object GameCatalog {

    const val OWNER_EMAIL = "jankovicadzintra@gmail.com"

    val skins: List<SkinDef> = listOf(
        SkinDef(
            id = "drifter",
            name = "Drifter",
            title = "Civilian Survivor",
            rarity = SkinRarity.COMMON,
            price = 0,
            suitPrimary = Color(0xFF4A5362),
            suitSecondary = Color(0xFF282E38),
            visorColor = Color(0xFFE8C988),
            beamTint = Color(0xFFFFE4A8),
            maskStyle = "hood"
        ),
        SkinDef(
            id = "hazmat",
            name = "Hazmat Mk-IV",
            title = "Containment Crew",
            rarity = SkinRarity.RARE,
            price = 250,
            suitPrimary = Color(0xFFC89B2B),
            suitSecondary = Color(0xFF3E351A),
            visorColor = Color(0xFF53C5C8),
            beamTint = Color(0xFFFFF0C2),
            maskStyle = "hazmat"
        ),
        SkinDef(
            id = "night_warden",
            name = "Night Warden",
            title = "Recon Specialist",
            rarity = SkinRarity.RARE,
            price = 450,
            suitPrimary = Color(0xFF1F2735),
            suitSecondary = Color(0xFF0E131B),
            visorColor = Color(0xFF4FD1C5),
            beamTint = Color(0xFFA9F5EC),
            maskStyle = "nvg"
        ),
        SkinDef(
            id = "plague_doctor",
            name = "Plague Doctor",
            title = "Ashen Apothecary",
            rarity = SkinRarity.EPIC,
            price = 700,
            suitPrimary = Color(0xFF5B1B22),
            suitSecondary = Color(0xFF1E1718),
            visorColor = Color(0xFFD4A14B),
            beamTint = Color(0xFFFFC599),
            maskStyle = "plague"
        ),
        SkinDef(
            id = "spectral",
            name = "Spectral Operative",
            title = "Zero-Hour Ghost",
            rarity = SkinRarity.LEGENDARY,
            price = 1100,
            suitPrimary = Color(0xFFDCE4EC),
            suitSecondary = Color(0xFF4D5C6E),
            visorColor = Color(0xFFE63946),
            beamTint = Color(0xFFD5F3FF),
            maskStyle = "phantom"
        ),
        SkinDef(
            id = "abyss_sovereign",
            name = "Abyss Sovereign",
            title = "Dread Haven Owner",
            rarity = SkinRarity.MYTHIC,
            price = 2000,
            ownerExclusive = true,
            suitPrimary = Color(0xFF1B1226),
            suitSecondary = Color(0xFFD4A14B),
            visorColor = Color(0xFFFF4D5A),
            beamTint = Color(0xFFFFC2C8),
            maskStyle = "crown"
        )
    )

    fun skinById(id: String): SkinDef = skins.find { it.id == id } ?: skins.first()

    val shopItems: List<ItemType> = ItemType.entries

    val quickChatCallouts: List<String> = listOf(
        "I hear footsteps nearby!",
        "Monster spotted — RUN!",
        "Found an objective item.",
        "Hide in a locker!",
        "Need a flare or medkit!",
        "Exit is open, head out!"
    )

    val levels: List<LevelDef> = listOf(
        buildAsylum(),
        buildCatacombs(),
        buildForest(),
        buildBunker()
    )

    fun levelById(id: String): LevelDef = levels.find { it.id == id } ?: levels.first()

    private fun outerWalls(w: Float, h: Float, t: Float = 36f): List<WallRect> = listOf(
        WallRect(0f, 0f, w, t),
        WallRect(0f, h - t, w, t),
        WallRect(0f, 0f, t, h),
        WallRect(w - t, 0f, t, h)
    )

    private fun buildAsylum(): LevelDef {
        val w = 1600f
        val h = 1100f
        val walls = outerWalls(w, h) + listOf(
            // Central ward wings with wide doorways
            WallRect(340f, 180f, 36f, 260f),
            WallRect(340f, 620f, 36f, 280f),
            WallRect(340f, 440f, 220f, 36f),
            // North patient cells
            WallRect(680f, 36f, 36f, 240f),
            WallRect(1020f, 36f, 36f, 240f),
            WallRect(720f, 240f, 140f, 36f),
            // Central reception island
            WallRect(680f, 460f, 280f, 180f),
            // South morgue dividers
            WallRect(680f, 800f, 36f, 264f),
            WallRect(1040f, 760f, 36f, 304f),
            WallRect(720f, 800f, 150f, 36f),
            // East wing corridor blocks
            WallRect(1210f, 260f, 36f, 300f),
            WallRect(1210f, 720f, 36f, 220f),
            WallRect(1246f, 524f, 160f, 36f)
        )
        return LevelDef(
            id = "sector_1",
            index = 1,
            sectorCode = "SEC-01",
            name = "Blackwood Asylum",
            subtitle = "Abandoned Psychiatric Ward",
            difficulty = Difficulty.EASY,
            monster = MonsterArchetype.HOLLOW_NURSE,
            unlockCost = 0,
            rewardCoins = 180,
            objectiveLabel = "Brass Keys",
            objectiveCount = 3,
            mapWidth = w,
            mapHeight = h,
            imageRes = R.drawable.img_map_asylum,
            floorColor = Color(0xFF1A2024),
            floorAccentColor = Color(0xFF232B30),
            wallColor = Color(0xFF0E1317),
            wallTopColor = Color(0xFF29343B),
            ambientFogColor = Color(0xFF121A1F),
            ambientDarkness = 0.86f,
            playerSpawn = SpawnPoint(170f, 550f),
            exitPoint = SpawnPoint(1470f, 550f),
            monsterSpawns = listOf(SpawnPoint(1120f, 340f)),
            walls = walls,
            objectiveSpots = listOf(
                SpawnPoint(510f, 170f),
                SpawnPoint(880f, 950f),
                SpawnPoint(1410f, 190f)
            ),
            coinSpots = listOf(
                SpawnPoint(180f, 200f),
                SpawnPoint(500f, 890f),
                SpawnPoint(860f, 140f),
                SpawnPoint(1130f, 620f),
                SpawnPoint(1430f, 910f)
            ),
            pickupSpots = listOf(
                SpawnPoint(200f, 920f),
                SpawnPoint(850f, 350f),
                SpawnPoint(1380f, 400f)
            ),
            lockers = listOf(
                LockerSpot("asylum_l1", 110f, 380f),
                LockerSpot("asylum_l2", 620f, 690f),
                LockerSpot("asylum_l3", 1140f, 150f),
                LockerSpot("asylum_l4", 1150f, 950f)
            )
        )
    }

    private fun buildCatacombs(): LevelDef {
        val w = 1660f
        val h = 1140f
        val walls = outerWalls(w, h) + listOf(
            // Thick crypt pillars & narrow arched vaults
            WallRect(290f, 220f, 190f, 140f),
            WallRect(290f, 760f, 190f, 150f),
            WallRect(650f, 150f, 140f, 280f),
            WallRect(650f, 690f, 140f, 280f),
            WallRect(960f, 360f, 140f, 420f),
            WallRect(1260f, 170f, 140f, 250f),
            WallRect(1260f, 720f, 140f, 250f),
            WallRect(480f, 520f, 110f, 100f)
        )
        return LevelDef(
            id = "sector_2",
            index = 2,
            sectorCode = "SEC-02",
            name = "Ossuary Catacombs",
            subtitle = "Subterranean Bone Vaults",
            difficulty = Difficulty.MEDIUM,
            monster = MonsterArchetype.MARROW_CRAWLER,
            unlockCost = 0,
            rewardCoins = 260,
            objectiveLabel = "Relic Skulls",
            objectiveCount = 4,
            mapWidth = w,
            mapHeight = h,
            imageRes = R.drawable.img_map_catacombs,
            floorColor = Color(0xFF1F1B16),
            floorAccentColor = Color(0xFF2B241D),
            wallColor = Color(0xFF110F0C),
            wallTopColor = Color(0xFF3A3127),
            ambientFogColor = Color(0xFF1B140C),
            ambientDarkness = 0.89f,
            playerSpawn = SpawnPoint(160f, 570f),
            exitPoint = SpawnPoint(1540f, 570f),
            monsterSpawns = listOf(SpawnPoint(1160f, 570f)),
            walls = walls,
            objectiveSpots = listOf(
                SpawnPoint(390f, 115f),
                SpawnPoint(390f, 1020f),
                SpawnPoint(880f, 140f),
                SpawnPoint(1490f, 970f)
            ),
            coinSpots = listOf(
                SpawnPoint(170f, 140f),
                SpawnPoint(560f, 360f),
                SpawnPoint(880f, 990f),
                SpawnPoint(1180f, 200f),
                SpawnPoint(1490f, 170f),
                SpawnPoint(860f, 570f)
            ),
            pickupSpots = listOf(
                SpawnPoint(170f, 980f),
                SpawnPoint(560f, 770f),
                SpawnPoint(1180f, 940f)
            ),
            lockers = listOf(
                LockerSpot("cat_l1", 110f, 430f),
                LockerSpot("cat_l2", 590f, 560f),
                LockerSpot("cat_l3", 860f, 360f),
                LockerSpot("cat_l4", 1200f, 650f)
            )
        )
    }

    private fun buildForest(): LevelDef {
        val w = 1740f
        val h = 1180f
        val walls = outerWalls(w, h) + listOf(
            // Ruined ranger cabin (north-west)
            WallRect(360f, 170f, 260f, 34f),
            WallRect(360f, 170f, 34f, 170f),
            WallRect(586f, 170f, 34f, 170f),
            // Dense pine trunk clusters (line-of-sight blockers)
            WallRect(240f, 560f, 90f, 90f),
            WallRect(520f, 760f, 100f, 100f),
            WallRect(820f, 240f, 95f, 95f),
            WallRect(840f, 540f, 120f, 120f),
            WallRect(820f, 890f, 100f, 100f),
            WallRect(1140f, 310f, 110f, 110f),
            WallRect(1150f, 730f, 105f, 105f),
            WallRect(1420f, 190f, 100f, 100f),
            WallRect(1420f, 890f, 100f, 100f),
            // Old watchtower timber wall
            WallRect(1310f, 520f, 120f, 36f)
        )
        return LevelDef(
            id = "sector_3",
            index = 3,
            sectorCode = "SEC-03",
            name = "Ravenpine Woods",
            subtitle = "Fog-Drowned Timberline",
            difficulty = Difficulty.HARD,
            monster = MonsterArchetype.PALE_WENDIGO,
            unlockCost = 0,
            rewardCoins = 340,
            objectiveLabel = "Fuel Cans",
            objectiveCount = 5,
            mapWidth = w,
            mapHeight = h,
            imageRes = R.drawable.img_map_forest,
            floorColor = Color(0xFF141B19),
            floorAccentColor = Color(0xFF1C2723),
            wallColor = Color(0xFF0A0F0D),
            wallTopColor = Color(0xFF23322B),
            ambientFogColor = Color(0xFF10191A),
            ambientDarkness = 0.87f,
            playerSpawn = SpawnPoint(150f, 980f),
            exitPoint = SpawnPoint(1600f, 590f),
            monsterSpawns = listOf(SpawnPoint(1220f, 590f)),
            walls = walls,
            objectiveSpots = listOf(
                SpawnPoint(490f, 270f),
                SpawnPoint(200f, 210f),
                SpawnPoint(730f, 1020f),
                SpawnPoint(1080f, 140f),
                SpawnPoint(1560f, 1020f)
            ),
            coinSpots = listOf(
                SpawnPoint(390f, 590f),
                SpawnPoint(670f, 450f),
                SpawnPoint(1010f, 700f),
                SpawnPoint(1280f, 160f),
                SpawnPoint(1580f, 160f),
                SpawnPoint(1020f, 1020f)
            ),
            pickupSpots = listOf(
                SpawnPoint(250f, 820f),
                SpawnPoint(990f, 380f),
                SpawnPoint(1320f, 880f)
            ),
            lockers = listOf(
                LockerSpot("for_l1", 120f, 430f),
                LockerSpot("for_l2", 680f, 830f),
                LockerSpot("for_l3", 1040f, 540f),
                LockerSpot("for_l4", 1500f, 420f)
            )
        )
    }

    private fun buildBunker(): LevelDef {
        val w = 1720f
        val h = 1160f
        val walls = outerWalls(w, h) + listOf(
            // Blast doors & containment chambers
            WallRect(320f, 36f, 36f, 340f),
            WallRect(320f, 580f, 36f, 380f),
            WallRect(560f, 280f, 260f, 36f),
            WallRect(560f, 820f, 260f, 36f),
            WallRect(784f, 316f, 36f, 170f),
            WallRect(784f, 650f, 36f, 170f),
            WallRect(1020f, 160f, 36f, 290f),
            WallRect(1020f, 700f, 36f, 290f),
            WallRect(1280f, 340f, 160f, 160f),
            WallRect(1280f, 680f, 160f, 160f)
        )
        return LevelDef(
            id = "sector_4",
            index = 4,
            sectorCode = "SEC-04",
            name = "Redline Bunker",
            subtitle = "Containment Breach Zone",
            difficulty = Difficulty.NIGHTMARE,
            monster = MonsterArchetype.EXPERIMENT_09,
            unlockCost = 300,
            rewardCoins = 480,
            objectiveLabel = "Data Cores",
            objectiveCount = 4,
            mapWidth = w,
            mapHeight = h,
            imageRes = R.drawable.img_map_asylum,
            tintOverlay = 0x709C121B,
            floorColor = Color(0xFF1A1416),
            floorAccentColor = Color(0xFF281A1E),
            wallColor = Color(0xFF120B0D),
            wallTopColor = Color(0xFF3E1F25),
            ambientFogColor = Color(0xFF26090C),
            ambientDarkness = 0.90f,
            playerSpawn = SpawnPoint(160f, 580f),
            exitPoint = SpawnPoint(1590f, 580f),
            monsterSpawns = listOf(SpawnPoint(1160f, 260f), SpawnPoint(1160f, 900f)),
            walls = walls,
            objectiveSpots = listOf(
                SpawnPoint(170f, 160f),
                SpawnPoint(690f, 570f),
                SpawnPoint(1150f, 140f),
                SpawnPoint(1150f, 1020f)
            ),
            coinSpots = listOf(
                SpawnPoint(170f, 990f),
                SpawnPoint(470f, 160f),
                SpawnPoint(470f, 990f),
                SpawnPoint(910f, 570f),
                SpawnPoint(1560f, 180f),
                SpawnPoint(1560f, 980f)
            ),
            pickupSpots = listOf(
                SpawnPoint(470f, 570f),
                SpawnPoint(910f, 220f),
                SpawnPoint(910f, 940f),
                SpawnPoint(1540f, 400f)
            ),
            lockers = listOf(
                LockerSpot("bunk_l1", 100f, 440f),
                LockerSpot("bunk_l2", 620f, 140f),
                LockerSpot("bunk_l3", 620f, 990f),
                LockerSpot("bunk_l4", 1210f, 570f)
            )
        )
    }
}
