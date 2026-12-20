package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.ActiveFlare
import com.example.data.BotEntity
import com.example.data.DecoyBeacon
import com.example.data.GamePhase
import com.example.data.ItemType
import com.example.data.LevelDef
import com.example.data.LiveGameState
import com.example.data.MonsterAiState
import com.example.data.MonsterArchetype
import com.example.data.MonsterEntity
import com.example.data.OwnerConfig
import com.example.data.PlayRole
import com.example.data.ShockwavePulse
import com.example.data.SkinDef
import com.example.data.WorldPickup
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Dual-role real-time survival horror simulation engine.
 * Supports both SURVIVOR mode and Owner-exclusive PLAY AS MONSTER predator mode
 * with Lunge Strike, Blood Roar reveal pulse, and Stalk Phase stealth speed burst.
 */
class GameSimulation(
    private val level: LevelDef,
    private val playerSkin: SkinDef,
    private val role: PlayRole,
    private val controlledMonster: MonsterArchetype,
    private val includeSquadBots: Boolean,
    private val initialExtraMonsters: Int,
    private val onEventChat: (sender: String, text: String, isBot: Boolean) -> Unit,
    private val onPickupSound: () -> Unit,
    private val onFlareSound: () -> Unit,
    private val onJumpscareSound: () -> Unit,
    private val onExitUnlockedSound: () -> Unit,
    private val onWorldPickupGranted: (itemId: String) -> Unit
) {
    private val playerRadius = if (role == PlayRole.MONSTER) 22f else 17f
    private val monsterRadius = 21f
    private var hitCooldown = 0f
    private var objectiveAlertCooldown = 0f

    var state: LiveGameState = createInitialState()
        private set

    private fun createInitialState(): LiveGameState {
        val pickups = buildList {
            level.objectiveSpots.take(level.objectiveCount).forEachIndexed { idx, p ->
                add(WorldPickup("obj_$idx", p.x, p.y, "objective"))
            }
            level.coinSpots.forEachIndexed { idx, p ->
                add(WorldPickup("coin_$idx", p.x, p.y, "coin"))
            }
            val kinds = listOf("battery", "medkit", "flare", "battery")
            level.pickupSpots.forEachIndexed { idx, p ->
                add(WorldPickup("pk_$idx", p.x, p.y, kinds[idx % kinds.size]))
            }
        }

        val monsters = if (role == PlayRole.MONSTER) {
            emptyList()
        } else {
            buildList {
                level.monsterSpawns.forEachIndexed { idx, sp ->
                    add(
                        MonsterEntity(
                            id = "m_$idx",
                            archetype = level.monster,
                            x = sp.x,
                            y = sp.y,
                            angle = Math.PI.toFloat(),
                            patrolTargetX = level.mapWidth * 0.6f,
                            patrolTargetY = level.mapHeight * 0.5f
                        )
                    )
                }
                repeat(initialExtraMonsters.coerceIn(0, 3)) { i ->
                    val sp = level.monsterSpawns[i % level.monsterSpawns.size]
                    add(
                        MonsterEntity(
                            id = "m_extra_$i",
                            archetype = MonsterArchetype.entries[(level.index + i) % MonsterArchetype.entries.size],
                            x = sp.x + (if (i % 2 == 0) 60f else -60f),
                            y = sp.y + 40f,
                            angle = 0f,
                            patrolTargetX = level.mapWidth * 0.45f,
                            patrolTargetY = level.mapHeight * 0.35f
                        )
                    )
                }
            }
        }

        val bots = if (role == PlayRole.MONSTER) {
            // 3 survivors trying to escape the player-monster!
            listOf(
                BotEntity(
                    id = "prey_vex",
                    name = "VEX",
                    skinId = "hazmat",
                    x = level.playerSpawn.x + 20f,
                    y = level.playerSpawn.y - 50f,
                    angle = 0f,
                    targetX = level.objectiveSpots.firstOrNull()?.x ?: (level.mapWidth * 0.5f),
                    targetY = level.objectiveSpots.firstOrNull()?.y ?: (level.mapHeight * 0.5f),
                    chatCooldown = 5f
                ),
                BotEntity(
                    id = "prey_mara",
                    name = "MARA",
                    skinId = "night_warden",
                    x = level.playerSpawn.x + 20f,
                    y = level.playerSpawn.y + 50f,
                    angle = 0f,
                    targetX = level.objectiveSpots.getOrNull(1)?.x ?: (level.mapWidth * 0.6f),
                    targetY = level.objectiveSpots.getOrNull(1)?.y ?: (level.mapHeight * 0.4f),
                    chatCooldown = 9f
                ),
                BotEntity(
                    id = "prey_kane",
                    name = "KANE",
                    skinId = "plague_doctor",
                    x = level.playerSpawn.x + 80f,
                    y = level.playerSpawn.y,
                    angle = 0f,
                    targetX = level.objectiveSpots.getOrNull(2)?.x ?: (level.mapWidth * 0.4f),
                    targetY = level.objectiveSpots.getOrNull(2)?.y ?: (level.mapHeight * 0.7f),
                    chatCooldown = 13f
                )
            )
        } else if (includeSquadBots) {
            listOf(
                BotEntity(
                    id = "bot_vex",
                    name = "VEX [AI]",
                    skinId = "hazmat",
                    x = level.playerSpawn.x + 36f,
                    y = level.playerSpawn.y - 44f,
                    angle = 0f,
                    targetX = level.objectiveSpots.firstOrNull()?.x ?: (level.mapWidth * 0.4f),
                    targetY = level.objectiveSpots.firstOrNull()?.y ?: (level.mapHeight * 0.3f),
                    chatCooldown = 7f
                ),
                BotEntity(
                    id = "bot_mara",
                    name = "MARA [AI]",
                    skinId = "night_warden",
                    x = level.playerSpawn.x + 36f,
                    y = level.playerSpawn.y + 44f,
                    angle = 0f,
                    targetX = level.objectiveSpots.getOrNull(1)?.x ?: (level.mapWidth * 0.5f),
                    targetY = level.objectiveSpots.getOrNull(1)?.y ?: (level.mapHeight * 0.7f),
                    chatCooldown = 14f
                )
            )
        } else emptyList()

        val spawn = if (role == PlayRole.MONSTER) level.monsterSpawns.first() else level.playerSpawn

        return LiveGameState(
            level = level,
            role = role,
            controlledMonster = controlledMonster,
            phase = GamePhase.PLAYING,
            playerX = spawn.x,
            playerY = spawn.y,
            playerAngle = if (role == PlayRole.MONSTER) Math.PI.toFloat() else 0f,
            playerSkin = playerSkin,
            monsters = monsters,
            bots = bots,
            pickups = pickups,
            roarRevealTimer = if (role == PlayRole.MONSTER) 5.0f else 0f
        )
    }

    fun setPaused(paused: Boolean) {
        if (state.phase == GamePhase.VICTORY || state.phase == GamePhase.DEFEATED) return
        state = state.copy(phase = if (paused) GamePhase.PAUSED else GamePhase.PLAYING)
    }

    fun toggleFlashlight() {
        if (role == PlayRole.MONSTER) return
        if (state.battery <= 0.5f) {
            state = state.copy(flashlightOn = false, hitBanner = "Flashlight battery empty!")
            return
        }
        state = state.copy(flashlightOn = !state.flashlightOn)
    }

    fun spawnOwnerMonster() {
        val sp = level.objectiveSpots.random()
        val arch = MonsterArchetype.entries.random()
        val newMonster = MonsterEntity(
            id = "m_owner_${System.currentTimeMillis() % 100000}",
            archetype = arch,
            x = sp.x,
            y = sp.y,
            angle = 0f,
            patrolTargetX = state.playerX,
            patrolTargetY = state.playerY,
            state = MonsterAiState.INVESTIGATE,
            investigateX = state.playerX,
            investigateY = state.playerY
        )
        state = state.copy(
            monsters = state.monsters + newMonster,
            pulses = state.pulses + ShockwavePulse(sp.x, sp.y, 10f, 160f, Color(0xFF9B5DE5), 0.9f),
            hitBanner = "Owner spawned ${arch.displayName}!"
        )
        onEventChat("OWNER", "Spawned ${arch.displayName} into ${level.sectorCode}.", false)
    }

    // --- Play as Monster Predator Abilities ---

    fun triggerMonsterLunge(owner: OwnerConfig) {
        if (state.role != PlayRole.MONSTER || state.phase != GamePhase.PLAYING) return
        if (state.lungeCooldown > 0f) return
        val dashDist = 115f
        val moved = moveCircleWithWalls(
            state.playerX,
            state.playerY,
            cos(state.playerAngle) * dashDist,
            sin(state.playerAngle) * dashDist,
            playerRadius
        )
        var eliminated = state.survivorsEliminated
        var coins = state.coinsCollectedInMatch
        var banner = "LUNGE STRIKE!"
        var hitAny = false

        val updatedBots = state.bots.map { bot ->
            if (bot.isEliminated) return@map bot
            val d = hypot(bot.x - moved.first, bot.y - moved.second)
            if (d < 92f) {
                hitAny = true
                val newHp = (bot.hp - 60f).coerceAtLeast(0f)
                if (newHp <= 0f) {
                    eliminated++
                    val reward = (120f * owner.coinMultiplier).toInt()
                    coins += reward
                    banner = "HUNTED ${bot.name}! (+$reward coins)"
                    onEventChat(bot.name, "NOOO! ${controlledMonster.displayName} got me!", true)
                    bot.copy(hp = 0f, isDowned = true, isEliminated = true)
                } else {
                    banner = "SLASHED ${bot.name}! (${newHp.toInt()} HP left)"
                    bot.copy(hp = newHp)
                }
            } else bot
        }

        if (hitAny) onJumpscareSound() else onFlareSound()

        val newPhase = if (eliminated >= state.bots.size && state.bots.isNotEmpty()) {
            onExitUnlockedSound()
            GamePhase.VICTORY
        } else state.phase

        state = state.copy(
            playerX = moved.first,
            playerY = moved.second,
            bots = updatedBots,
            survivorsEliminated = eliminated,
            coinsCollectedInMatch = coins,
            lungeCooldown = 2.0f,
            damageFlash = if (hitAny) 0.55f else 0.15f,
            pulses = state.pulses + ShockwavePulse(moved.first, moved.second, 12f, 125f, Color(0xFFE63946), 0.9f),
            phase = newPhase,
            hitBanner = banner
        )
    }

    fun triggerMonsterRoar() {
        if (state.role != PlayRole.MONSTER || state.phase != GamePhase.PLAYING) return
        if (state.roarCooldown > 0f) return
        onJumpscareSound()
        state = state.copy(
            roarCooldown = 8.0f,
            roarRevealTimer = 6.5f,
            pulses = state.pulses + ShockwavePulse(state.playerX, state.playerY, 20f, 360f, controlledMonster.eyeColor, 0.95f),
            hitBanner = "BLOOD ROAR — All survivors revealed (6.5s)!"
        )
        onEventChat("COMMS", "A terrifying roar echoed across ${level.sectorCode}!", false)
    }

    fun triggerMonsterStalk() {
        if (state.role != PlayRole.MONSTER || state.phase != GamePhase.PLAYING) return
        if (state.stalkCooldown > 0f) return
        onPickupSound()
        state = state.copy(
            stalkTimer = 5.0f,
            stalkCooldown = 10.0f,
            pulses = state.pulses + ShockwavePulse(state.playerX, state.playerY, 10f, 110f, Color(0xFF9B5DE5), 0.85f),
            hitBanner = "STALK PHASE — Phantom speed active (5s)!"
        )
    }

    fun useInventoryItem(item: ItemType): Boolean {
        if (state.phase != GamePhase.PLAYING || state.role == PlayRole.MONSTER) return false
        return when (item) {
            ItemType.BATTERY -> {
                state = state.copy(battery = (state.battery + 55f).coerceAtMost(100f), flashlightOn = true, hitBanner = "+55% Flashlight Charge")
                onPickupSound()
                true
            }
            ItemType.MEDKIT -> {
                state = state.copy(playerHp = (state.playerHp + 55f).coerceAtMost(100f), hitBanner = "+55 HP Restored")
                onPickupSound()
                true
            }
            ItemType.FLARE -> {
                val fx = state.playerX + cos(state.playerAngle) * 44f
                val fy = state.playerY + sin(state.playerAngle) * 44f
                val stunnedMonsters = state.monsters.map { m ->
                    val d = hypot(m.x - state.playerX, m.y - state.playerY)
                    if (d < 380f) m.copy(state = MonsterAiState.STUNNED, stunTimer = 5.2f) else m
                }
                state = state.copy(
                    flares = state.flares + ActiveFlare(fx, fy, 6.0f),
                    monsters = stunnedMonsters,
                    pulses = state.pulses + ShockwavePulse(fx, fy, 15f, 220f, Color(0xFFFF6B6B), 0.95f),
                    hitBanner = "Flare deployed! Nearby horrors blinded."
                )
                onFlareSound()
                onEventChat("COMMS", "Magnesium flare ignited — monsters stunned!", false)
                true
            }
            ItemType.ADRENALINE -> {
                state = state.copy(speedBoostTimer = 8.0f, stamina = 100f, hitBanner = "Adrenaline surge active (8s)")
                onPickupSound()
                true
            }
            ItemType.EMF_TRACKER -> {
                state = state.copy(
                    emfTimer = 12.0f,
                    pulses = state.pulses + ShockwavePulse(state.playerX, state.playerY, 15f, 340f, Color(0xFF4FD1C5), 0.9f),
                    hitBanner = "EMF Thermal Radar active (12s)"
                )
                onPickupSound()
                true
            }
            ItemType.DECOY_RADIO -> {
                val dx = state.playerX + cos(state.playerAngle) * 60f
                val dy = state.playerY + sin(state.playerAngle) * 60f
                state = state.copy(decoys = state.decoys + DecoyBeacon(dx, dy, 10.0f), hitBanner = "Decoy radio luring monsters!")
                onPickupSound()
                true
            }
        }
    }

    fun triggerContextAction(owner: OwnerConfig) {
        if (state.phase != GamePhase.PLAYING) return
        if (state.role == PlayRole.MONSTER) {
            triggerMonsterLunge(owner)
            return
        }
        when (state.nearbyActionType) {
            "unhide" -> state = state.copy(isHiding = false, hidingLockerId = null)
            "hide" -> state = state.copy(
                isHiding = true,
                hidingLockerId = state.nearbyTargetId,
                flashlightOn = false,
                hitBanner = "Hidden inside locker. Hold your breath..."
            )
            "pickup" -> {
                val id = state.nearbyTargetId ?: return
                collectPickup(id, owner)
            }
            "revive" -> {
                val botId = state.nearbyTargetId ?: return
                val updatedBots = state.bots.map {
                    if (it.id == botId && it.isDowned) it.copy(isDowned = false, hp = 80f) else it
                }
                val bonus = (50f * owner.coinMultiplier).toInt()
                state = state.copy(
                    bots = updatedBots,
                    revivedCount = state.revivedCount + 1,
                    coinsCollectedInMatch = state.coinsCollectedInMatch + bonus,
                    pulses = state.pulses + ShockwavePulse(state.playerX, state.playerY, 10f, 110f, Color(0xFF4CAF50), 0.85f),
                    hitBanner = "Squadmate revived! (+$bonus coins)"
                )
                onPickupSound()
                onEventChat("MARA [AI]", "Thanks! I owe you one.", true)
            }
            "exit" -> {
                if (state.exitUnlocked) {
                    state = state.copy(phase = GamePhase.VICTORY)
                    onExitUnlockedSound()
                }
            }
        }
    }

    private fun collectPickup(pickupId: String, owner: OwnerConfig) {
        val target = state.pickups.find { it.id == pickupId && !it.collected } ?: return
        val updated = state.pickups.map { if (it.id == pickupId) it.copy(collected = true) else it }
        var objCount = state.objectivesCollected
        var unlocked = state.exitUnlocked
        var coins = state.coinsCollectedInMatch
        var banner: String? = null
        var pulseColor = Color(0xFFD4A14B)

        when (target.kind) {
            "objective" -> {
                objCount++
                val bonus = (40f * owner.coinMultiplier).toInt()
                coins += bonus
                banner = "${level.objectiveLabel}: $objCount/${level.objectiveCount} (+$bonus)"
                onPickupSound()
                if (objCount >= level.objectiveCount && !unlocked) {
                    unlocked = true
                    banner = "EXIT GATE UNLOCKED! RUN TO EXTRACTION!"
                    pulseColor = Color(0xFF4FD1C5)
                    onExitUnlockedSound()
                    onEventChat("COMMS", "All objectives secured. Exit gate is open!", false)
                }
            }
            "coin" -> {
                val bonus = (25f * owner.coinMultiplier).toInt()
                coins += bonus
                banner = "+$bonus Coins collected"
                onPickupSound()
            }
            "battery" -> {
                state = state.copy(battery = (state.battery + 45f).coerceAtMost(100f))
                onWorldPickupGranted("battery")
                pulseColor = Color(0xFF4FD1C5)
                banner = "Battery Cell scavenged (+45%)"
                onPickupSound()
            }
            "medkit" -> {
                onWorldPickupGranted("medkit")
                pulseColor = Color(0xFF4CAF50)
                banner = "Medkit added to Inventory"
                onPickupSound()
            }
            "flare" -> {
                onWorldPickupGranted("flare")
                pulseColor = Color(0xFFE63946)
                banner = "Flare added to Inventory"
                onPickupSound()
            }
        }

        state = state.copy(
            pickups = updated,
            objectivesCollected = objCount,
            exitUnlocked = unlocked,
            coinsCollectedInMatch = coins,
            pulses = state.pulses + ShockwavePulse(target.x, target.y, 8f, 95f, pulseColor, 0.85f),
            hitBanner = banner
        )
    }

    fun step(
        dtRaw: Float,
        moveX: Float,
        moveY: Float,
        aimAngleOverride: Float?,
        wantsSprint: Boolean,
        micLevel: Float,
        isSpeaking: Boolean,
        owner: OwnerConfig
    ) {
        if (state.phase != GamePhase.PLAYING) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        hitCooldown = (hitCooldown - dt).coerceAtLeast(0f)
        objectiveAlertCooldown = (objectiveAlertCooldown - dt).coerceAtLeast(0f)

        // Animate active shockwave pulses
        val updatedPulses = state.pulses.mapNotNull { p ->
            val nr = p.radius + dt * 260f
            if (nr >= p.maxRadius) null
            else p.copy(radius = nr, alpha = (1f - (nr / p.maxRadius)).coerceIn(0f, 1f))
        }

        if (state.role == PlayRole.MONSTER) {
            stepAsMonster(dt, moveX, moveY, aimAngleOverride, wantsSprint, owner, updatedPulses, micLevel, isSpeaking)
            return
        }

        // Standard SURVIVOR step
        var px = state.playerX
        var py = state.playerY
        var pAngle = state.playerAngle
        var stamina = state.stamina
        var battery = state.battery
        var flashlight = state.flashlightOn
        val boostTimer = (state.speedBoostTimer - dt).coerceAtLeast(0f)
        val emfTimer = (state.emfTimer - dt).coerceAtLeast(0f)
        val damageFlash = (state.damageFlash - dt * 1.8f).coerceAtLeast(0f)
        val jumpscareTimer = (state.jumpscareTimer - dt).coerceAtLeast(0f)

        val moveMag = hypot(moveX, moveY).coerceAtMost(1f)
        val actuallySprinting = !state.isHiding && wantsSprint && moveMag > 0.15f && (stamina > 4f || owner.infiniteStamina || boostTimer > 0f)

        if (!state.isHiding && moveMag > 0.08f) {
            val baseSpeed = 148f
            val boostMult = if (boostTimer > 0f) 1.35f else 1f
            val sprintMult = if (actuallySprinting) 1.52f else 1f
            val speed = baseSpeed * sprintMult * boostMult
            val nx = (moveX / maxOf(moveMag, 0.001f)) * moveMag
            val ny = (moveY / maxOf(moveMag, 0.001f)) * moveMag
            val moved = moveCircleWithWalls(px, py, nx * speed * dt, ny * speed * dt, playerRadius)
            px = moved.first
            py = moved.second
            if (aimAngleOverride == null) {
                val targetAngle = atan2(ny, nx)
                pAngle = lerpAngle(pAngle, targetAngle, (dt * 12f).coerceAtMost(1f))
            }
        }
        if (aimAngleOverride != null) {
            pAngle = lerpAngle(pAngle, aimAngleOverride, (dt * 16f).coerceAtMost(1f))
        }

        if (!owner.infiniteStamina && boostTimer <= 0f) {
            stamina = if (actuallySprinting) (stamina - dt * 26f).coerceAtLeast(0f) else (stamina + dt * 16f).coerceAtMost(100f)
        } else stamina = 100f

        if (flashlight && !owner.infiniteBattery) {
            battery = (battery - dt * 1.65f).coerceAtLeast(0f)
            if (battery <= 0.1f) flashlight = false
        } else if (owner.infiniteBattery) battery = 100f

        val activeFlares = state.flares.mapNotNull {
            val r = it.remainingSec - dt
            if (r > 0f) it.copy(remainingSec = r) else null
        }
        val activeDecoys = state.decoys.mapNotNull {
            val r = it.remainingSec - dt
            if (r > 0f) it.copy(remainingSec = r) else null
        }

        val autoCollectTarget = state.pickups.firstOrNull { !it.collected && it.kind == "coin" && hypot(it.x - px, it.y - py) < 34f }
        if (autoCollectTarget != null) collectPickup(autoCollectTarget.id, owner)

        val updatedBots = updateBotsSurvivorMode(state.bots, state.monsters, dt)

        val playerNoiseRadius = when {
            isSpeaking -> 180f + (micLevel * 560f)
            actuallySprinting -> 260f
            moveMag > 0.2f -> 95f
            else -> 0f
        }

        var hp = state.playerHp
        var newDamageFlash = damageFlash
        var newJumpscare = jumpscareTimer
        var nearestDist = 9999f
        var hitBanner = state.hitBanner
        var phase = state.phase

        val updatedMonsters = state.monsters.map { m ->
            if (owner.monstersFrozen) {
                val d = hypot(m.x - px, m.y - py)
                if (d < nearestDist) nearestDist = d
                return@map m
            }
            if (m.stunTimer > 0f) {
                val d = hypot(m.x - px, m.y - py)
                if (d < nearestDist) nearestDist = d
                return@map m.copy(stunTimer = (m.stunTimer - dt).coerceAtLeast(0f), state = if (m.stunTimer - dt > 0f) MonsterAiState.STUNNED else MonsterAiState.PATROL)
            }
            val blindedByFlare = activeFlares.any { hypot(it.x - m.x, it.y - m.y) < 210f }
            if (blindedByFlare) {
                val d = hypot(m.x - px, m.y - py)
                if (d < nearestDist) nearestDist = d
                return@map m.copy(state = MonsterAiState.STUNNED, stunTimer = 2.0f)
            }

            val distToPlayer = hypot(px - m.x, py - m.y)
            if (distToPlayer < nearestDist) nearestDist = distToPlayer

            val canSeePlayer = !state.isHiding &&
                distToPlayer < m.archetype.detectionRange * (if (flashlight) 1.25f else 0.78f) * (if (owner.monstersEnraged) 1.6f else 1f) &&
                hasLineOfSight(m.x, m.y, px, py)

            val hearsPlayer = !state.isHiding && playerNoiseRadius > 0f && distToPlayer < playerNoiseRadius * m.archetype.voiceSensitivity
            val activeDecoy = activeDecoys.minByOrNull { hypot(it.x - m.x, it.y - m.y) }
            val luredByDecoy = activeDecoy != null && hypot(activeDecoy.x - m.x, activeDecoy.y - m.y) < 520f

            var aiState = m.state
            var targetX = m.patrolTargetX
            var targetY = m.patrolTargetY
            var invX = m.investigateX
            var invY = m.investigateY
            var alert = (m.alertTimer - dt).coerceAtLeast(0f)

            when {
                luredByDecoy && activeDecoy != null -> {
                    aiState = MonsterAiState.INVESTIGATE
                    invX = activeDecoy.x; invY = activeDecoy.y; targetX = invX; targetY = invY
                }
                canSeePlayer || (owner.monstersEnraged && !state.isHiding) -> {
                    if (aiState != MonsterAiState.CHASE && objectiveAlertCooldown <= 0f) {
                        objectiveAlertCooldown = 12f
                        if (includeSquadBots) onEventChat("VEX [AI]", "Eyes on ${m.archetype.displayName}! Break line of sight!", true)
                    }
                    aiState = MonsterAiState.CHASE
                    invX = px; invY = py; targetX = px; targetY = py; alert = 4.5f
                }
                hearsPlayer -> {
                    aiState = MonsterAiState.INVESTIGATE
                    invX = px; invY = py; targetX = px; targetY = py; alert = 3.2f
                }
                alert > 0f -> {
                    aiState = MonsterAiState.INVESTIGATE; targetX = invX; targetY = invY
                }
                else -> {
                    aiState = MonsterAiState.PATROL
                    if (hypot(m.patrolTargetX - m.x, m.patrolTargetY - m.y) < 48f) {
                        val nextPt = (level.objectiveSpots + level.coinSpots).random()
                        targetX = nextPt.x; targetY = nextPt.y
                    }
                }
            }

            val baseSpd = if (aiState == MonsterAiState.CHASE || owner.monstersEnraged) m.archetype.chaseSpeed * level.difficulty.multiplier else m.archetype.baseSpeed * level.difficulty.multiplier
            val spd = baseSpd * owner.monsterSpeedMultiplier * (if (owner.monstersEnraged) 1.25f else 1f)
            val dx = targetX - m.x
            val dy = targetY - m.y
            val dist = hypot(dx, dy).coerceAtLeast(0.001f)
            val moved = moveCircleWithWalls(m.x, m.y, (dx / dist) * spd * dt, (dy / dist) * spd * dt, monsterRadius)
            val newAngle = lerpAngle(m.angle, atan2(dy, dx), (dt * 7f).coerceAtMost(1f))

            if (!state.isHiding && hitCooldown <= 0f && hypot(moved.first - px, moved.second - py) < (playerRadius + monsterRadius + 6f)) {
                if (!owner.godMode) {
                    val dmg = when (level.difficulty) {
                        com.example.data.Difficulty.EASY -> 28f
                        com.example.data.Difficulty.MEDIUM -> 34f
                        com.example.data.Difficulty.HARD -> 40f
                        com.example.data.Difficulty.NIGHTMARE -> 48f
                    }
                    hp = (hp - dmg).coerceAtLeast(0f)
                    newDamageFlash = 1.0f; newJumpscare = 0.42f; hitCooldown = 2.0f
                    hitBanner = "${m.archetype.displayName} struck you!"
                    onJumpscareSound()
                    if (hp <= 0f) phase = GamePhase.DEFEATED
                } else {
                    hitCooldown = 1.2f
                    hitBanner = "GOD MODE absorbed attack!"
                }
            }

            m.copy(
                x = moved.first, y = moved.second, angle = newAngle,
                state = aiState, patrolTargetX = targetX, patrolTargetY = targetY,
                investigateX = invX, investigateY = invY, alertTimer = alert,
                animPhase = m.animPhase + dt * (if (aiState == MonsterAiState.CHASE) 11f else 5f)
            )
        }

        val promptInfo = computeNearbyPrompt(px, py, state.isHiding, state.exitUnlocked, updatedBots)
        if (state.exitUnlocked && hypot(level.exitPoint.x - px, level.exitPoint.y - py) < 46f) {
            phase = GamePhase.VICTORY
            onExitUnlockedSound()
        }

        state = state.copy(
            phase = phase, playerX = px, playerY = py, playerAngle = pAngle,
            playerHp = hp, stamina = stamina, battery = battery, flashlightOn = flashlight,
            isSprinting = actuallySprinting, speedBoostTimer = boostTimer, emfTimer = emfTimer,
            damageFlash = newDamageFlash, jumpscareTimer = newJumpscare,
            survivalTimeSec = state.survivalTimeSec + dt, elapsedSec = state.elapsedSec + dt,
            nearestMonsterDist = nearestDist,
            nearbyPrompt = promptInfo?.first, nearbyActionType = promptInfo?.second, nearbyTargetId = promptInfo?.third,
            monsters = updatedMonsters, bots = updatedBots,
            flares = activeFlares, decoys = activeDecoys, pulses = updatedPulses,
            micLevel = micLevel, isSpeaking = isSpeaking,
            hitBanner = if (state.elapsedSec % 4.2f < dt) null else hitBanner
        )
    }

    private fun stepAsMonster(
        dt: Float,
        moveX: Float,
        moveY: Float,
        aimAngleOverride: Float?,
        wantsSprint: Boolean,
        owner: OwnerConfig,
        pulses: List<ShockwavePulse>,
        micLevel: Float,
        isSpeaking: Boolean
    ) {
        var px = state.playerX
        var py = state.playerY
        var pAngle = state.playerAngle
        val lungeCd = (state.lungeCooldown - dt).coerceAtLeast(0f)
        val roarCd = (state.roarCooldown - dt).coerceAtLeast(0f)
        val roarReveal = (state.roarRevealTimer - dt).coerceAtLeast(0f)
        val stalkTimer = (state.stalkTimer - dt).coerceAtLeast(0f)
        val stalkCd = (state.stalkCooldown - dt).coerceAtLeast(0f)
        val damageFlash = (state.damageFlash - dt * 1.8f).coerceAtLeast(0f)

        val moveMag = hypot(moveX, moveY).coerceAtMost(1f)
        if (moveMag > 0.08f) {
            val stalkMult = if (stalkTimer > 0f) 1.42f else 1f
            val sprintMult = if (wantsSprint) 1.25f else 1f
            val speed = controlledMonster.chaseSpeed * 0.92f * stalkMult * sprintMult * owner.monsterSpeedMultiplier
            val nx = (moveX / maxOf(moveMag, 0.001f)) * moveMag
            val ny = (moveY / maxOf(moveMag, 0.001f)) * moveMag
            val moved = moveCircleWithWalls(px, py, nx * speed * dt, ny * speed * dt, playerRadius)
            px = moved.first; py = moved.second
            if (aimAngleOverride == null) {
                pAngle = lerpAngle(pAngle, atan2(ny, nx), (dt * 14f).coerceAtMost(1f))
            }
        }
        if (aimAngleOverride != null) pAngle = lerpAngle(pAngle, aimAngleOverride, (dt * 16f).coerceAtMost(1f))

        // Prey AI survivors try to flee from player-monster or gather keys!
        var eliminated = state.survivorsEliminated
        var coins = state.coinsCollectedInMatch
        var banner = state.hitBanner
        var newPulses = pulses

        val updatedBots = state.bots.map { bot ->
            if (bot.isEliminated) return@map bot
            val distToMe = hypot(px - bot.x, py - bot.y)
            var tx = bot.targetX
            var ty = bot.targetY
            var chatCd = bot.chatCooldown - dt

            if (distToMe < 300f) {
                // Panic & run away!
                tx = bot.x + (bot.x - px) * 1.5f
                ty = bot.y + (bot.y - py) * 1.5f
                if (chatCd <= 0f) {
                    chatCd = 9f
                    onEventChat(bot.name, "IT'S RIGHT HERE! RUN!!", true)
                }
            } else if (hypot(tx - bot.x, ty - bot.y) < 42f) {
                val spots = level.objectiveSpots + level.coinSpots
                val next = spots.random()
                tx = next.x; ty = next.y
            }

            val spd = if (distToMe < 300f) 136f else 98f
            val dx = tx - bot.x
            val dy = ty - bot.y
            val dist = hypot(dx, dy).coerceAtLeast(0.001f)
            val moved = moveCircleWithWalls(bot.x, bot.y, (dx / dist) * spd * dt, (dy / dist) * spd * dt, 15f)
            val ang = lerpAngle(bot.angle, atan2(dy, dx), (dt * 9f).coerceAtMost(1f))

            // Passive bite damage when right on top of survivor
            var hp = bot.hp
            var isElim = false
            if (distToMe < 44f && hitCooldown <= 0f) {
                hitCooldown = 0.85f
                hp = (hp - 36f).coerceAtLeast(0f)
                onJumpscareSound()
                newPulses = newPulses + ShockwavePulse(moved.first, moved.second, 8f, 90f, Color(0xFFE63946), 0.9f)
                if (hp <= 0f) {
                    isElim = true
                    eliminated++
                    val reward = (120f * owner.coinMultiplier).toInt()
                    coins += reward
                    banner = "ELIMINATED ${bot.name}! (+$reward coins)"
                    onEventChat(bot.name, "Down! ${controlledMonster.displayName} caught me!", true)
                } else {
                    banner = "MAULED ${bot.name}! (${hp.toInt()} HP)"
                }
            }

            bot.copy(
                x = moved.first, y = moved.second, angle = ang,
                hp = hp, isDowned = isElim, isEliminated = isElim,
                targetX = tx, targetY = ty, chatCooldown = chatCd
            )
        }

        val nearestPrey = updatedBots.filter { !it.isEliminated }.minByOrNull { hypot(it.x - px, it.y - py) }
        val nearestDist = nearestPrey?.let { hypot(it.x - px, it.y - py) } ?: 9999f

        val phase = if (eliminated >= updatedBots.size && updatedBots.isNotEmpty()) {
            onExitUnlockedSound()
            GamePhase.VICTORY
        } else state.phase

        state = state.copy(
            phase = phase, playerX = px, playerY = py, playerAngle = pAngle,
            lungeCooldown = lungeCd, roarCooldown = roarCd, roarRevealTimer = roarReveal,
            stalkTimer = stalkTimer, stalkCooldown = stalkCd, damageFlash = damageFlash,
            survivorsEliminated = eliminated, coinsCollectedInMatch = coins,
            survivalTimeSec = state.survivalTimeSec + dt, elapsedSec = state.elapsedSec + dt,
            nearestMonsterDist = nearestDist,
            nearbyPrompt = if (nearestDist < 95f) "LUNGE STRIKE" else null,
            nearbyActionType = if (nearestDist < 95f) "lunge" else null,
            bots = updatedBots, pulses = newPulses,
            micLevel = micLevel, isSpeaking = isSpeaking,
            hitBanner = if (state.elapsedSec % 3.8f < dt) null else banner
        )
    }

    private fun updateBotsSurvivorMode(bots: List<BotEntity>, monsters: List<MonsterEntity>, dt: Float): List<BotEntity> {
        return bots.map { bot ->
            if (bot.id.startsWith("net_")) return@map bot
            if (bot.isDowned) return@map bot
            val nearestM = monsters.minByOrNull { hypot(it.x - bot.x, it.y - bot.y) }
            val mDist = nearestM?.let { hypot(it.x - bot.x, it.y - bot.y) } ?: 9999f
            var tx = bot.targetX
            var ty = bot.targetY
            var chatCd = bot.chatCooldown - dt

            if (nearestM != null && mDist < 220f) {
                tx = bot.x + (bot.x - nearestM.x)
                ty = bot.y + (bot.y - nearestM.y)
            } else if (hypot(tx - bot.x, ty - bot.y) < 42f) {
                val spots = level.objectiveSpots + level.coinSpots + listOf(level.exitPoint)
                val next = spots.random()
                tx = next.x; ty = next.y
            }

            if (chatCd <= 0f) {
                chatCd = Random.nextFloat() * 14f + 12f
                val msg = when {
                    mDist < 240f -> "It's right behind me! Hide!"
                    state.exitUnlocked -> "Heading toward the exit gate!"
                    state.isSpeaking -> "Copy that, checking the side corridor."
                    else -> listOf(
                        "Checking north wing for supplies.",
                        "Battery's holding up. Keep sweeping your beam.",
                        "Found a locker if things go south.",
                        "Stay sharp — listen for footsteps."
                    ).random()
                }
                onEventChat(bot.name, msg, true)
            }

            val spd = if (mDist < 220f) 118f else 84f
            val dx = tx - bot.x
            val dy = ty - bot.y
            val dist = hypot(dx, dy).coerceAtLeast(0.001f)
            val moved = moveCircleWithWalls(bot.x, bot.y, (dx / dist) * spd * dt, (dy / dist) * spd * dt, 15f)
            val newAngle = lerpAngle(bot.angle, atan2(dy, dx), (dt * 7f).coerceAtMost(1f))

            var hp = bot.hp
            var downed = bot.isDowned
            if (nearestM != null && mDist < 34f && nearestM.stunTimer <= 0f) {
                hp = (hp - dt * 28f).coerceAtLeast(0f)
                if (hp <= 0f) {
                    downed = true
                    onEventChat(bot.name, "I'm down! Revive me!", true)
                }
            }

            bot.copy(x = moved.first, y = moved.second, angle = newAngle, hp = hp, isDowned = downed, targetX = tx, targetY = ty, chatCooldown = chatCd)
        }
    }

    private fun computeNearbyPrompt(px: Float, py: Float, isHiding: Boolean, exitUnlocked: Boolean, bots: List<BotEntity>): Triple<String, String, String>? {
        if (isHiding) return Triple("EXIT LOCKER", "unhide", "self")
        val downedBot = bots.firstOrNull { it.isDowned && hypot(it.x - px, it.y - py) < 58f }
        if (downedBot != null) return Triple("REVIVE ${downedBot.name}", "revive", downedBot.id)
        val pickup = state.pickups.firstOrNull { !it.collected && hypot(it.x - px, it.y - py) < 58f }
        if (pickup != null) {
            val label = when (pickup.kind) {
                "objective" -> "GRAB ${level.objectiveLabel.uppercase().dropLastWhile { it == 'S' }}"
                "battery" -> "TAKE BATTERY"
                "medkit" -> "TAKE MEDKIT"
                "flare" -> "TAKE FLARE"
                else -> "GRAB COIN"
            }
            return Triple(label, "pickup", pickup.id)
        }
        if (exitUnlocked && hypot(level.exitPoint.x - px, level.exitPoint.y - py) < 88f) return Triple("ESCAPE SECTOR", "exit", "exit")
        val locker = level.lockers.firstOrNull { hypot(it.x - px, it.y - py) < 58f }
        if (locker != null) return Triple("HIDE IN LOCKER", "hide", locker.id)
        return null
    }

    private fun moveCircleWithWalls(x: Float, y: Float, dx: Float, dy: Float, radius: Float): Pair<Float, Float> {
        var nx = (x + dx).coerceIn(radius + 36f, level.mapWidth - radius - 36f)
        var ny = y
        if (collidesAnyWall(nx, ny, radius)) nx = x
        val testY = (ny + dy).coerceIn(radius + 36f, level.mapHeight - radius - 36f)
        if (!collidesAnyWall(nx, testY, radius)) ny = testY
        return nx to ny
    }

    private fun collidesAnyWall(cx: Float, cy: Float, r: Float): Boolean {
        return level.walls.any { wall ->
            val closestX = cx.coerceIn(wall.x, wall.x + wall.w)
            val closestY = cy.coerceIn(wall.y, wall.y + wall.h)
            val dx = cx - closestX
            val dy = cy - closestY
            (dx * dx + dy * dy) < (r * r)
        }
    }

    fun hasLineOfSight(x1: Float, y1: Float, x2: Float, y2: Float): Boolean {
        val steps = 14
        for (i in 1 until steps) {
            val t = i.toFloat() / steps
            if (pointInAnyWall(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t)) return false
        }
        return true
    }

    private fun pointInAnyWall(px: Float, py: Float): Boolean =
        level.walls.any { px >= it.x && px <= it.x + it.w && py >= it.y && py <= it.y + it.h }

    fun syncRemotePlayers(remotePlayers: List<com.example.data.RoomPlayerState>, monsterArchetype: MonsterArchetype) {
        val remoteSurvivors = remotePlayers
            .filter { it.role != "MONSTER" }
            .map { p ->
                BotEntity(
                    id = "net_${p.uid}",
                    name = p.displayName,
                    skinId = p.skinId,
                    x = p.x,
                    y = p.y,
                    angle = p.angle,
                    hp = p.hp,
                    isDowned = p.hp <= 0f,
                    isEliminated = p.eliminated,
                    flashlightOn = p.flashlightOn
                )
            }
        val remoteMonsters = remotePlayers
            .filter { it.role == "MONSTER" }
            .map { p ->
                MonsterEntity(
                    id = "net_m_${p.uid}",
                    archetype = monsterArchetype,
                    x = p.x,
                    y = p.y,
                    angle = p.angle,
                    state = MonsterAiState.CHASE,
                    animPhase = state.elapsedSec * 4f
                )
            }
        val localBots = state.bots.filterNot { it.id.startsWith("net_") }
        val localMonsters = state.monsters.filterNot { it.id.startsWith("net_m_") }
        state = state.copy(
            bots = if (remoteSurvivors.isNotEmpty()) remoteSurvivors else localBots,
            monsters = if (remoteMonsters.isNotEmpty()) localMonsters + remoteMonsters else localMonsters
        )
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        var diff = ((b - a + Math.PI) % (2 * Math.PI) - Math.PI).toFloat()
        if (diff < -Math.PI) diff += (2 * Math.PI).toFloat()
        return a + diff * t
    }
}
