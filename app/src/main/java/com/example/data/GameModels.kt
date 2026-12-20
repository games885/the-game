package com.example.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color

enum class AppScreen {
    HOME,
    LEVELS,
    FRIENDS,
    LOBBY,
    LOADOUT,
    OWNER,
    GAME
}

enum class LoadoutTab {
    INVENTORY,
    SHOP,
    SKINS
}

enum class PlayRole {
    SURVIVOR,
    MONSTER
}

enum class Difficulty(val label: String, val multiplier: Float, val colorHex: Long) {
    EASY("LOW DREAD", 0.85f, 0xFF4CAF50),
    MEDIUM("HIGH DREAD", 1.05f, 0xFFD4A14B),
    HARD("EXTREME", 1.25f, 0xFFE67E22),
    NIGHTMARE("NIGHTMARE", 1.45f, 0xFFE63946)
}

enum class SkinRarity(val label: String, val accentHex: Long) {
    COMMON("STANDARD", 0xFF8B95A5),
    RARE("TACTICAL", 0xFF4FD1C5),
    EPIC("CURSED", 0xFFD4A14B),
    LEGENDARY("PHANTOM", 0xFFE63946),
    MYTHIC("OWNER RELIC", 0xFF9B5DE5)
}

enum class ItemType(
    val id: String,
    val title: String,
    val description: String,
    val price: Int,
    val effectLabel: String
) {
    BATTERY(
        id = "battery",
        title = "Battery Cell",
        description = "High-voltage lithium cell that restores 55% flashlight charge instantly.",
        price = 45,
        effectLabel = "+55% BEAM"
    ),
    MEDKIT(
        id = "medkit",
        title = "Field Medkit",
        description = "Sterile trauma bandages and clotting foam. Restores 55 HP.",
        price = 80,
        effectLabel = "+55 HP"
    ),
    FLARE(
        id = "flare",
        title = "Magnesium Flare",
        description = "Blinding crimson flash that stuns nearby monsters for 5 seconds.",
        price = 100,
        effectLabel = "5S STUN"
    ),
    ADRENALINE(
        id = "adrenaline",
        title = "Adrenaline Shot",
        description = "Military stimulant granting 8s of infinite stamina and +35% speed.",
        price = 90,
        effectLabel = "8S SURGE"
    ),
    EMF_TRACKER(
        id = "emf_tracker",
        title = "EMF Tracker",
        description = "Reveals every monster's thermal pulse through walls for 12 seconds.",
        price = 120,
        effectLabel = "12S RADAR"
    ),
    DECOY_RADIO(
        id = "decoy_radio",
        title = "Decoy Radio",
        description = "Drops a crackling static beacon that lures sound-hunting monsters away.",
        price = 75,
        effectLabel = "LURE 10S"
    )
}

data class SkinDef(
    val id: String,
    val name: String,
    val title: String,
    val rarity: SkinRarity,
    val price: Int,
    val ownerExclusive: Boolean = false,
    val suitPrimary: Color,
    val suitSecondary: Color,
    val visorColor: Color,
    val beamTint: Color,
    val maskStyle: String
)

enum class MonsterArchetype(
    val id: String,
    val displayName: String,
    val title: String,
    val description: String,
    val weakness: String,
    val baseSpeed: Float,
    val chaseSpeed: Float,
    val detectionRange: Float,
    val voiceSensitivity: Float,
    val primaryColor: Color,
    val eyeColor: Color
) {
    HOLLOW_NURSE(
        id = "hollow_nurse",
        displayName = "The Hollow Nurse",
        title = "WARD STALKER",
        description = "Gaunt, silent, and unblinking. Stares down corridors and lunges if exposed to your beam for too long.",
        weakness = "Magnesium Flares & Lockers",
        baseSpeed = 88f,
        chaseSpeed = 152f,
        detectionRange = 280f,
        voiceSensitivity = 0.7f,
        primaryColor = Color(0xFFB5B9BF),
        eyeColor = Color(0xFFE63946)
    ),
    MARROW_CRAWLER(
        id = "marrow_crawler",
        displayName = "The Marrow Crawler",
        title = "ACOUSTIC HUNTER",
        description = "Nearly blind subterranean predator with an exposed bony spine. Hunts footsteps and microphone voice spikes.",
        weakness = "Stay Silent & Decoy Radios",
        baseSpeed = 98f,
        chaseSpeed = 172f,
        detectionRange = 210f,
        voiceSensitivity = 1.6f,
        primaryColor = Color(0xFFC8BCA8),
        eyeColor = Color(0xFFF0C674)
    ),
    PALE_WENDIGO(
        id = "pale_wendigo",
        displayName = "The Pale Wendigo",
        title = "APEX PREDATOR",
        description = "Towering antlered horror stalking misty timberlines. Relentlessly pursues open clearings at terrifying speed.",
        weakness = "Dense Trees & Adrenaline",
        baseSpeed = 104f,
        chaseSpeed = 180f,
        detectionRange = 330f,
        voiceSensitivity = 1.1f,
        primaryColor = Color(0xFF7D858E),
        eyeColor = Color(0xFF4FD1C5)
    ),
    EXPERIMENT_09(
        id = "experiment_09",
        displayName = "Experiment 09",
        title = "BIO-ABYSSAL",
        description = "Unstable containment breach combining thermal sight with frantic berserk charges under strobe light.",
        weakness = "Strobe Corners & Flares",
        baseSpeed = 112f,
        chaseSpeed = 192f,
        detectionRange = 350f,
        voiceSensitivity = 1.35f,
        primaryColor = Color(0xFF9C2E38),
        eyeColor = Color(0xFFFF4D5A)
    )
}

data class WallRect(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
)

data class LockerSpot(
    val id: String,
    val x: Float,
    val y: Float
)

data class SpawnPoint(
    val x: Float,
    val y: Float
)

data class LevelDef(
    val id: String,
    val index: Int,
    val sectorCode: String,
    val name: String,
    val subtitle: String,
    val difficulty: Difficulty,
    val monster: MonsterArchetype,
    val unlockCost: Int,
    val rewardCoins: Int,
    val objectiveLabel: String,
    val objectiveCount: Int,
    val mapWidth: Float,
    val mapHeight: Float,
    @DrawableRes val imageRes: Int,
    val tintOverlay: Long = 0x00000000,
    val floorColor: Color,
    val floorAccentColor: Color,
    val wallColor: Color,
    val wallTopColor: Color,
    val ambientFogColor: Color,
    val ambientDarkness: Float,
    val playerSpawn: SpawnPoint,
    val exitPoint: SpawnPoint,
    val monsterSpawns: List<SpawnPoint>,
    val walls: List<WallRect>,
    val objectiveSpots: List<SpawnPoint>,
    val coinSpots: List<SpawnPoint>,
    val pickupSpots: List<SpawnPoint>,
    val lockers: List<LockerSpot>
)

data class UserAccount(
    val email: String,
    val displayName: String,
    val friendCode: String,
    val isRootOwner: Boolean,
    val hasOwnerAccess: Boolean,
    val skinId: String = "drifter"
)

data class FriendItem(
    val id: Long,
    val ownerEmail: String,
    val friendEmail: String,
    val friendName: String,
    val friendCode: String,
    val skinId: String,
    val status: String, // "ACCEPTED", "PENDING"
    val presence: String, // "ONLINE", "IN SECTOR", "OFFLINE"
    val hasOwnerAccess: Boolean,
    val uid: String = "",
    val cloudDocId: String = "",
    val incomingRequest: Boolean = false
)

data class SquadMember(
    val id: String,
    val name: String,
    val role: String,
    val skinId: String,
    val isLocalPlayer: Boolean,
    val isReady: Boolean,
    val isSpeaking: Boolean = false
)

enum class ChatChannel {
    SQUAD,
    SYSTEM,
    OWNER
}

data class UiChatMessage(
    val id: Long,
    val senderName: String,
    val text: String,
    val channel: ChatChannel,
    val timestampLabel: String,
    val isOwner: Boolean = false,
    val isBot: Boolean = false
)

data class OwnerConfig(
    val isUnlocked: Boolean = false,
    val isRootOwner: Boolean = false,
    val hasPasscodeSet: Boolean = false,
    val godMode: Boolean = false,
    val infiniteStamina: Boolean = false,
    val infiniteBattery: Boolean = false,
    val fullbrightVision: Boolean = false,
    val monstersFrozen: Boolean = false,
    val monstersEnraged: Boolean = false,
    val monsterSpeedMultiplier: Float = 1.0f,
    val coinMultiplier: Float = 1.0f,
    val extraMonsterCount: Int = 0,
    val playableMonsterId: String = MonsterArchetype.HOLLOW_NURSE.id,
    val grantedOwnerEmails: List<String> = emptyList()
)

data class PlayerProfile(
    val email: String = "",
    val displayName: String = "Survivor",
    val friendCode: String = "DH-0000",
    val coins: Int = 350,
    val equippedSkinId: String = "drifter",
    val quickItemId: String = "flare",
    val totalEscapes: Int = 0,
    val totalMatches: Int = 0,
    val totalKillsAsMonster: Int = 0,
    val totalCoinsEarned: Int = 350,
    val unlockedLevelIds: Set<String> = setOf("sector_1", "sector_2", "sector_3"),
    val ownedSkinIds: Set<String> = setOf("drifter"),
    val inventory: Map<String, Int> = mapOf(
        "battery" to 2,
        "medkit" to 1,
        "flare" to 1
    ),
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val micEnabled: Boolean = false
)

data class MatchResult(
    val escaped: Boolean,
    val playedAsMonster: Boolean = false,
    val levelName: String,
    val sectorCode: String,
    val objectivesFound: Int,
    val objectivesTotal: Int,
    val survivalSeconds: Int,
    val coinsCollected: Int,
    val escapeBonus: Int,
    val totalCoinsAwarded: Int,
    val revivedBots: Int,
    val survivorsEliminated: Int = 0
)

enum class GamePhase {
    PLAYING,
    PAUSED,
    VICTORY,
    DEFEATED
}

enum class MonsterAiState {
    PATROL,
    INVESTIGATE,
    CHASE,
    STUNNED
}

data class WorldPickup(
    val id: String,
    val x: Float,
    val y: Float,
    val kind: String,
    val collected: Boolean = false
)

data class DecoyBeacon(
    val x: Float,
    val y: Float,
    val remainingSec: Float
)

data class ActiveFlare(
    val x: Float,
    val y: Float,
    val remainingSec: Float
)

data class BotEntity(
    val id: String,
    val name: String,
    val skinId: String,
    val x: Float,
    val y: Float,
    val angle: Float,
    val hp: Float = 100f,
    val isDowned: Boolean = false,
    val isEliminated: Boolean = false,
    val targetX: Float = 0f,
    val targetY: Float = 0f,
    val chatCooldown: Float = 8f,
    val flashlightOn: Boolean = true
)

data class MonsterEntity(
    val id: String,
    val archetype: MonsterArchetype,
    val x: Float,
    val y: Float,
    val angle: Float,
    val state: MonsterAiState = MonsterAiState.PATROL,
    val patrolTargetX: Float = 0f,
    val patrolTargetY: Float = 0f,
    val investigateX: Float = 0f,
    val investigateY: Float = 0f,
    val stunTimer: Float = 0f,
    val alertTimer: Float = 0f,
    val animPhase: Float = 0f
)

data class ShockwavePulse(
    val x: Float,
    val y: Float,
    val radius: Float,
    val maxRadius: Float,
    val color: Color,
    val alpha: Float
)

data class LiveGameState(
    val level: LevelDef,
    val role: PlayRole = PlayRole.SURVIVOR,
    val controlledMonster: MonsterArchetype = level.monster,
    val phase: GamePhase = GamePhase.PLAYING,
    val playerX: Float,
    val playerY: Float,
    val playerAngle: Float = 0f,
    val playerHp: Float = 100f,
    val stamina: Float = 100f,
    val battery: Float = 100f,
    val flashlightOn: Boolean = true,
    val isSprinting: Boolean = false,
    val isHiding: Boolean = false,
    val hidingLockerId: String? = null,
    val speedBoostTimer: Float = 0f,
    val emfTimer: Float = 0f,
    val damageFlash: Float = 0f,
    val jumpscareTimer: Float = 0f,
    val lungeCooldown: Float = 0f,
    val roarCooldown: Float = 0f,
    val roarRevealTimer: Float = 0f,
    val stalkTimer: Float = 0f,
    val stalkCooldown: Float = 0f,
    val survivorsEliminated: Int = 0,
    val objectivesCollected: Int = 0,
    val exitUnlocked: Boolean = false,
    val coinsCollectedInMatch: Int = 0,
    val revivedCount: Int = 0,
    val survivalTimeSec: Float = 0f,
    val nearestMonsterDist: Float = 9999f,
    val nearbyPrompt: String? = null,
    val nearbyActionType: String? = null,
    val nearbyTargetId: String? = null,
    val playerSkin: SkinDef,
    val monsters: List<MonsterEntity>,
    val bots: List<BotEntity>,
    val pickups: List<WorldPickup>,
    val flares: List<ActiveFlare> = emptyList(),
    val decoys: List<DecoyBeacon> = emptyList(),
    val pulses: List<ShockwavePulse> = emptyList(),
    val elapsedSec: Float = 0f,
    val micLevel: Float = 0f,
    val isSpeaking: Boolean = false,
    val hitBanner: String? = null
)
