package com.example.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.data.BotEntity
import com.example.data.GameCatalog
import com.example.data.LiveGameState
import com.example.data.MonsterAiState
import com.example.data.MonsterArchetype
import com.example.data.MonsterEntity
import com.example.data.OwnerConfig
import com.example.data.PlayRole
import com.example.data.WorldPickup
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Upgraded AAA-styled 2.5D survival horror Canvas renderer with raycast flashlight cones,
 * animated monster rigs, blood-tinted Predator Night Vision when Playing as Monster,
 * shockwave pulse rings, strobe bunker lights, and jumpscare silhouettes.
 */
@Composable
fun GameCanvas(
    gameState: LiveGameState,
    ownerConfig: OwnerConfig,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val cw = size.width
        val ch = size.height
        val level = gameState.level
        val isMonsterRole = gameState.role == PlayRole.MONSTER

        val camX = gameState.playerX - cw / 2f
        val camY = gameState.playerY - ch / 2f

        drawRect(color = if (isMonsterRole) Color(0xFF0E0406) else Color(0xFF050608))

        // Floor tiles
        val tileStep = 80f
        val startTileX = ((camX / tileStep).toInt() - 1).coerceAtLeast(0)
        val endTileX = (((camX + cw) / tileStep).toInt() + 1).coerceAtMost((level.mapWidth / tileStep).toInt())
        val startTileY = ((camY / tileStep).toInt() - 1).coerceAtLeast(0)
        val endTileY = (((camY + ch) / tileStep).toInt() + 1).coerceAtMost((level.mapHeight / tileStep).toInt())

        for (tx in startTileX..endTileX) {
            for (ty in startTileY..endTileY) {
                val sx = tx * tileStep - camX
                val sy = ty * tileStep - camY
                val alt = (tx + ty) % 2 == 0
                val baseColor = if (alt) level.floorColor else level.floorAccentColor
                drawRect(
                    color = if (isMonsterRole) Color(
                        red = (baseColor.red + 0.08f).coerceAtMost(1f),
                        green = baseColor.green * 0.65f,
                        blue = baseColor.blue * 0.65f
                    ) else baseColor,
                    topLeft = Offset(sx, sy),
                    size = Size(tileStep + 1f, tileStep + 1f)
                )
                drawRect(
                    color = Color.Black.copy(alpha = 0.25f),
                    topLeft = Offset(sx, sy),
                    size = Size(tileStep, tileStep),
                    style = Stroke(width = 1.2f)
                )
            }
        }

        // Grime / dried blood atmosphere patches
        for (i in 0 until 26) {
            val wx = ((i * 293 + 97) % level.mapWidth.toInt()).toFloat()
            val wy = ((i * 419 + 131) % level.mapHeight.toInt()).toFloat()
            val sx = wx - camX
            val sy = wy - camY
            if (sx in -40f..(cw + 40f) && sy in -40f..(ch + 40f)) {
                drawCircle(
                    color = Color(0xFF3E0E14).copy(alpha = 0.28f),
                    radius = 12f + (i % 5) * 6f,
                    center = Offset(sx, sy)
                )
            }
        }

        // Exit Gate
        val ex = level.exitPoint.x - camX
        val ey = level.exitPoint.y - camY
        val exitPulse = 0.5f + 0.5f * sin(gameState.elapsedSec * 4.5f)
        val exitColor = if (gameState.exitUnlocked) Color(0xFF4FD1C5) else Color(0xFFC81E2B)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(exitColor.copy(alpha = if (gameState.exitUnlocked) 0.55f else 0.22f), Color.Transparent),
                center = Offset(ex, ey),
                radius = 74f + exitPulse * 14f
            ),
            radius = 74f + exitPulse * 14f,
            center = Offset(ex, ey)
        )
        drawRoundRect(
            color = exitColor.copy(alpha = 0.85f),
            topLeft = Offset(ex - 26f, ey - 26f),
            size = Size(52f, 52f),
            cornerRadius = CornerRadius(8f),
            style = Stroke(width = 3.5f)
        )

        // Lockers
        level.lockers.forEach { locker ->
            val lx = locker.x - camX
            val ly = locker.y - camY
            if (lx in -60f..(cw + 60f) && ly in -60f..(ch + 60f)) {
                drawRoundRect(color = Color(0xFF2E3740), topLeft = Offset(lx - 18f, ly - 20f), size = Size(36f, 40f), cornerRadius = CornerRadius(5f))
                drawRoundRect(
                    color = if (gameState.hidingLockerId == locker.id) Color(0xFF4FD1C5) else Color(0xFF5D6A77),
                    topLeft = Offset(lx - 18f, ly - 20f),
                    size = Size(36f, 40f),
                    cornerRadius = CornerRadius(5f),
                    style = Stroke(width = 2.2f)
                )
            }
        }

        // Pickups
        gameState.pickups.forEach { p ->
            if (!p.collected) drawPickup(p, camX, camY, gameState.elapsedSec)
        }

        // Active flares & decoys
        gameState.flares.forEach { f ->
            val fx = f.x - camX
            val fy = f.y - camY
            val pulse = 0.85f + 0.15f * sin(gameState.elapsedSec * 24f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF6B6B).copy(alpha = 0.85f), Color(0xFFC81E2B).copy(alpha = 0.3f), Color.Transparent),
                    center = Offset(fx, fy),
                    radius = 185f * pulse
                ),
                radius = 185f * pulse,
                center = Offset(fx, fy)
            )
            drawCircle(color = Color.White, radius = 6f, center = Offset(fx, fy))
        }

        gameState.decoys.forEach { d ->
            val dx = d.x - camX
            val dy = d.y - camY
            val wave = (gameState.elapsedSec * 140f) % 120f
            drawCircle(color = Color(0xFF4FD1C5).copy(alpha = 1f - (wave / 120f)), radius = 16f + wave, center = Offset(dx, dy), style = Stroke(width = 2.5f))
            drawRect(color = Color(0xFF4FD1C5), topLeft = Offset(dx - 8f, dy - 8f), size = Size(16f, 16f))
        }

        // Bot flashlight cones
        gameState.bots.forEach { bot ->
            if (!bot.isDowned && !bot.isEliminated && bot.flashlightOn) {
                drawFlashlightCone(
                    originX = bot.x - camX,
                    originY = bot.y - camY,
                    worldX = bot.x,
                    worldY = bot.y,
                    angle = bot.angle,
                    range = 250f,
                    halfSpread = 0.40f,
                    tint = Color(0xFFFFE5B4).copy(alpha = if (isMonsterRole) 0.42f else 0.24f),
                    level = level
                )
            }
        }

        // Player flashlight cone (survivor role only)
        val flicker = if (gameState.battery < 22f || gameState.nearestMonsterDist < 190f) {
            if (sin(gameState.elapsedSec * 37f) > 0.72f) 0.25f else 1f
        } else 1f
        if (!isMonsterRole && gameState.flashlightOn && !gameState.isHiding) {
            drawFlashlightCone(
                originX = gameState.playerX - camX,
                originY = gameState.playerY - camY,
                worldX = gameState.playerX,
                worldY = gameState.playerY,
                angle = gameState.playerAngle,
                range = 400f,
                halfSpread = 0.50f,
                tint = gameState.playerSkin.beamTint.copy(alpha = 0.38f * flicker),
                level = level
            )
        }

        // Shockwave pulses (lunge, roar, pickup, flare, EMF)
        gameState.pulses.forEach { p ->
            drawCircle(
                color = p.color.copy(alpha = p.alpha),
                radius = p.radius,
                center = Offset(p.x - camX, p.y - camY),
                style = Stroke(width = 4f * p.alpha + 1f)
            )
        }

        // Bots (prey in Monster mode, squadmates in Survivor mode)
        gameState.bots.forEach { bot ->
            if (!bot.isEliminated) drawBot(bot, camX, camY, isPrey = isMonsterRole)
        }

        // AI Monsters (survivor mode only)
        gameState.monsters.forEach { m ->
            val dist = hypot(m.x - gameState.playerX, m.y - gameState.playerY)
            val visibleAlpha = when {
                ownerConfig.fullbrightVision -> 1f
                gameState.emfTimer > 0f -> 0.95f
                m.state == MonsterAiState.STUNNED -> 1f
                dist < 130f -> 1f
                dist < 380f -> (1f - (dist - 130f) / 300f).coerceIn(0.25f, 1f)
                else -> 0.32f
            }
            drawMonster(m.archetype, m.x - camX, m.y - camY, m.angle, m.animPhase, m.state == MonsterAiState.CHASE, m.state == MonsterAiState.STUNNED, visibleAlpha)
        }

        // Local Player (either custom-skinned Survivor OR controlled Monster!)
        val px = gameState.playerX - camX
        val py = gameState.playerY - camY
        if (isMonsterRole) {
            val alpha = if (gameState.stalkTimer > 0f) 0.58f else 1f
            drawMonster(
                archetype = gameState.controlledMonster,
                mx = px,
                my = py,
                angle = gameState.playerAngle,
                animPhase = gameState.elapsedSec * 9f,
                isChase = true,
                isStunned = false,
                alpha = alpha
            )
        } else if (!gameState.isHiding) {
            if (gameState.isSpeaking) {
                val rippleR = 26f + gameState.micLevel * 120f + (gameState.elapsedSec * 60f) % 45f
                drawCircle(color = Color(0xFF4FD1C5).copy(alpha = 0.45f), radius = rippleR, center = Offset(px, py), style = Stroke(width = 2.5f))
            }
            drawCircle(color = Color.Black.copy(alpha = 0.5f), radius = 19f, center = Offset(px + 2f, py + 4f))
            rotate(degrees = Math.toDegrees(gameState.playerAngle.toDouble()).toFloat(), pivot = Offset(px, py)) {
                drawRoundRect(color = gameState.playerSkin.suitPrimary, topLeft = Offset(px - 14f, py - 16f), size = Size(28f, 32f), cornerRadius = CornerRadius(10f))
                drawRoundRect(color = gameState.playerSkin.suitSecondary, topLeft = Offset(px - 10f, py - 11f), size = Size(16f, 22f), cornerRadius = CornerRadius(6f))
                drawCircle(color = gameState.playerSkin.suitPrimary, radius = 10f, center = Offset(px + 3f, py))
                drawArc(color = gameState.playerSkin.visorColor, startAngle = -48f, sweepAngle = 96f, useCenter = true, topLeft = Offset(px - 5f, py - 8f), size = Size(16f, 16f))
                drawRoundRect(color = Color(0xFFD4A14B), topLeft = Offset(px + 10f, py + 6f), size = Size(11f, 5f), cornerRadius = CornerRadius(2f))
            }
        } else {
            drawCircle(color = Color(0xFF4FD1C5).copy(alpha = 0.5f), radius = 24f, center = Offset(px, py), style = Stroke(width = 2f))
        }

        // Walls
        level.walls.forEach { wall ->
            val wx = wall.x - camX
            val wy = wall.y - camY
            if (wx + wall.w >= -20f && wx <= cw + 20f && wy + wall.h >= -20f && wy <= ch + 20f) {
                drawRect(color = Color.Black.copy(alpha = 0.55f), topLeft = Offset(wx + 6f, wy + 8f), size = Size(wall.w, wall.h))
                drawRect(color = level.wallColor, topLeft = Offset(wx, wy), size = Size(wall.w, wall.h))
                drawRect(
                    color = if (isMonsterRole) Color(0xFF3E1920) else level.wallTopColor,
                    topLeft = Offset(wx + 3f, wy + 3f),
                    size = Size((wall.w - 6f).coerceAtLeast(1f), (wall.h - 6f).coerceAtLeast(1f))
                )
            }
        }

        // Sector 04 strobe
        if (level.id == "sector_4") {
            val strobe = (0.5f + 0.5f * sin(gameState.elapsedSec * 3.8f)) * 0.16f
            drawRect(color = Color(0xFFC81E2B).copy(alpha = strobe))
        }

        // Darkness OR Blood Predator Night Vision
        if (!isMonsterRole && !ownerConfig.fullbrightVision) {
            val darkAlpha = level.ambientDarkness
            val innerR = if (gameState.flashlightOn && !gameState.isHiding) 185f else 92f
            val outerR = maxOf(cw, ch) * 0.68f
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.32f to level.ambientFogColor.copy(alpha = darkAlpha * 0.25f),
                        0.68f to Color(0xFF050608).copy(alpha = darkAlpha * 0.88f),
                        1.0f to Color(0xFF020305).copy(alpha = 0.96f)
                    ),
                    center = Offset(px, py),
                    radius = outerR.coerceAtLeast(innerR + 40f)
                )
            )
        } else if (isMonsterRole) {
            // Subtle crimson predator vignette edge
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF4A0810).copy(alpha = 0.08f),
                        0.65f to Color(0xFF280408).copy(alpha = 0.25f),
                        1.0f to Color(0xFF140103).copy(alpha = 0.65f)
                    ),
                    center = Offset(px, py),
                    radius = maxOf(cw, ch) * 0.72f
                )
            )
        }

        // Blood Roar thermal reveal rings on surviving prey (Monster Mode)
        if (isMonsterRole && gameState.roarRevealTimer > 0f) {
            gameState.bots.filter { !it.isEliminated }.forEach { prey ->
                val bx = prey.x - camX
                val by = prey.y - camY
                val pulseR = 24f + ((gameState.elapsedSec * 52f) % 42f)
                drawCircle(color = Color(0xFFE63946).copy(alpha = 0.9f), radius = pulseR, center = Offset(bx, by), style = Stroke(width = 3f))
                drawCircle(color = Color(0xFFFFE599), radius = 7f, center = Offset(bx, by))
                drawGuideArrow(px, py, bx, by, Color(0xFFE63946))
            }
        }

        // EMF thermal reveal rings (Survivor Mode)
        if (!isMonsterRole && gameState.emfTimer > 0f) {
            gameState.monsters.forEach { m ->
                val mx = m.x - camX
                val my = m.y - camY
                val pulseR = 26f + ((gameState.elapsedSec * 55f) % 45f)
                drawCircle(color = Color(0xFF4FD1C5).copy(alpha = 0.85f), radius = pulseR, center = Offset(mx, my), style = Stroke(width = 3f))
                drawCircle(color = Color(0xFFE63946), radius = 8f, center = Offset(mx, my))
            }
        }

        // Directional arrow
        if (!isMonsterRole) {
            if (gameState.exitUnlocked) {
                drawGuideArrow(px, py, level.exitPoint.x - camX, level.exitPoint.y - camY, Color(0xFF4FD1C5))
            } else {
                val nearestObj = gameState.pickups.filter { !it.collected && it.kind == "objective" }
                    .minByOrNull { hypot(it.x - gameState.playerX, it.y - gameState.playerY) }
                if (nearestObj != null) drawGuideArrow(px, py, nearestObj.x - camX, nearestObj.y - camY, Color(0xFFD4A14B))
            }
        } else {
            val nearestPrey = gameState.bots.filter { !it.isEliminated }
                .minByOrNull { hypot(it.x - gameState.playerX, it.y - gameState.playerY) }
            if (nearestPrey != null) drawGuideArrow(px, py, nearestPrey.x - camX, nearestPrey.y - camY, Color(0xFFFF4D5A))
        }

        // Heartbeat / Damage vignette
        val danger = if (isMonsterRole) 0f else ((360f - gameState.nearestMonsterDist) / 300f).coerceIn(0f, 1f)
        if (danger > 0.05f || gameState.damageFlash > 0.02f) {
            val pulse = 0.65f + 0.35f * sin(gameState.elapsedSec * (5f + danger * 10f))
            val alpha = (danger * 0.42f * pulse + gameState.damageFlash * 0.55f).coerceIn(0f, 0.85f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFFC81E2B).copy(alpha = alpha)),
                    center = Offset(cw / 2f, ch / 2f),
                    radius = maxOf(cw, ch) * 0.6f
                )
            )
        }

        // Jumpscare flashing eyes
        if (gameState.jumpscareTimer > 0f) {
            val jsAlpha = (gameState.jumpscareTimer / 0.42f).coerceIn(0f, 1f)
            drawRect(color = Color(0xFF1A0205).copy(alpha = jsAlpha * 0.82f))
            val cx = cw / 2f
            val cy = ch / 2f
            drawCircle(color = gameState.level.monster.eyeColor.copy(alpha = jsAlpha), radius = 34f, center = Offset(cx - 70f, cy - 20f))
            drawCircle(color = gameState.level.monster.eyeColor.copy(alpha = jsAlpha), radius = 34f, center = Offset(cx + 70f, cy - 20f))
            drawCircle(color = Color.Black.copy(alpha = jsAlpha), radius = 14f, center = Offset(cx - 70f, cy - 20f))
            drawCircle(color = Color.Black.copy(alpha = jsAlpha), radius = 14f, center = Offset(cx + 70f, cy - 20f))
        }
    }
}

private fun DrawScope.drawGuideArrow(px: Float, py: Float, tx: Float, ty: Float, color: Color) {
    val d = hypot(tx - px, ty - py)
    if (d < 110f) return
    val angle = atan2(ty - py, tx - px)
    val radius = 58f
    val ax = px + cos(angle) * radius
    val ay = py + sin(angle) * radius
    val p = Path().apply {
        moveTo(ax + cos(angle) * 11f, ay + sin(angle) * 11f)
        lineTo(ax + cos(angle + 2.4f) * 8f, ay + sin(angle + 2.4f) * 8f)
        lineTo(ax + cos(angle - 2.4f) * 8f, ay + sin(angle - 2.4f) * 8f)
        close()
    }
    drawPath(p, color = color.copy(alpha = 0.85f))
}

private fun DrawScope.drawPickup(p: WorldPickup, camX: Float, camY: Float, elapsed: Float) {
    val sx = p.x - camX
    val sy = p.y - camY
    if (sx < -40f || sx > size.width + 40f || sy < -40f || sy > size.height + 40f) return
    val bob = sin(elapsed * 4f + p.x * 0.05f) * 3.5f
    val glow = when (p.kind) {
        "objective" -> Color(0xFFD4A14B)
        "coin" -> Color(0xFFF0C674)
        "battery" -> Color(0xFF4FD1C5)
        "medkit" -> Color(0xFF4CAF50)
        else -> Color(0xFFE63946)
    }
    drawCircle(
        brush = Brush.radialGradient(colors = listOf(glow.copy(alpha = 0.55f), Color.Transparent), center = Offset(sx, sy + bob), radius = if (p.kind == "objective") 36f else 22f),
        radius = if (p.kind == "objective") 36f else 22f,
        center = Offset(sx, sy + bob)
    )
    when (p.kind) {
        "objective" -> {
            drawCircle(color = glow, radius = 11f, center = Offset(sx, sy + bob))
            drawCircle(color = Color.White, radius = 4f, center = Offset(sx - 2f, sy + bob - 2f))
            drawCircle(color = glow, radius = 17f, center = Offset(sx, sy + bob), style = Stroke(width = 2f))
        }
        "coin" -> {
            drawCircle(color = Color(0xFFD4A14B), radius = 8f, center = Offset(sx, sy + bob))
            drawCircle(color = Color(0xFFFFE599), radius = 5f, center = Offset(sx, sy + bob))
        }
        "battery" -> {
            drawRoundRect(color = glow, topLeft = Offset(sx - 7f, sy + bob - 9f), size = Size(14f, 18f), cornerRadius = CornerRadius(3f))
            drawRect(color = Color.White, topLeft = Offset(sx - 3f, sy + bob - 12f), size = Size(6f, 3f))
        }
        "medkit" -> {
            drawRoundRect(color = Color(0xFFECEAE4), topLeft = Offset(sx - 9f, sy + bob - 9f), size = Size(18f, 18f), cornerRadius = CornerRadius(4f))
            drawLine(color = Color(0xFFC81E2B), start = Offset(sx - 5f, sy + bob), end = Offset(sx + 5f, sy + bob), strokeWidth = 3f)
            drawLine(color = Color(0xFFC81E2B), start = Offset(sx, sy + bob - 5f), end = Offset(sx, sy + bob + 5f), strokeWidth = 3f)
        }
        else -> {
            drawRoundRect(color = glow, topLeft = Offset(sx - 4f, sy + bob - 10f), size = Size(8f, 20f), cornerRadius = CornerRadius(3f))
            drawCircle(color = Color.White, radius = 4f, center = Offset(sx, sy + bob - 11f))
        }
    }
}

private fun DrawScope.drawBot(bot: BotEntity, camX: Float, camY: Float, isPrey: Boolean) {
    val skin = GameCatalog.skinById(bot.skinId)
    val bx = bot.x - camX
    val by = bot.y - camY
    if (bx < -40f || bx > size.width + 40f || by < -40f || by > size.height + 40f) return

    if (isPrey) {
        // Red heartbeat prey ring
        drawCircle(color = Color(0xFFE63946).copy(alpha = 0.45f), radius = 24f, center = Offset(bx, by), style = Stroke(width = 2f))
    } else if (bot.isDowned) {
        drawCircle(color = Color(0xFFC81E2B).copy(alpha = 0.65f), radius = 22f, center = Offset(bx, by), style = Stroke(width = 3f))
    }

    rotate(degrees = Math.toDegrees(bot.angle.toDouble()).toFloat(), pivot = Offset(bx, by)) {
        drawRoundRect(color = if (bot.isDowned) Color(0xFF6B2A2E) else skin.suitPrimary, topLeft = Offset(bx - 12f, by - 14f), size = Size(24f, 28f), cornerRadius = CornerRadius(8f))
        drawCircle(color = skin.suitPrimary, radius = 9f, center = Offset(bx + 2f, by))
        drawCircle(color = skin.visorColor, radius = 3.5f, center = Offset(bx + 7f, by))
    }

    // HP bar above prey in monster mode
    if (isPrey && bot.hp < 100f) {
        val barW = 32f
        drawRect(color = Color.Black.copy(alpha = 0.7f), topLeft = Offset(bx - barW / 2f, by - 28f), size = Size(barW, 5f))
        drawRect(color = Color(0xFFE63946), topLeft = Offset(bx - barW / 2f, by - 28f), size = Size(barW * (bot.hp / 100f), 5f))
    }
}

private fun DrawScope.drawMonster(
    archetype: MonsterArchetype,
    mx: Float,
    my: Float,
    angle: Float,
    animPhase: Float,
    isChase: Boolean,
    isStunned: Boolean,
    alpha: Float
) {
    if (mx < -90f || mx > size.width + 90f || my < -90f || my > size.height + 90f) return
    val sway = sin(animPhase) * 6f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf((if (isChase) Color(0xFFC81E2B) else Color(0xFF150A0E)).copy(alpha = (if (isChase) 0.50f else 0.35f) * alpha), Color.Transparent),
            center = Offset(mx, my),
            radius = if (isChase) 72f else 50f
        ),
        radius = if (isChase) 72f else 50f,
        center = Offset(mx, my)
    )

    rotate(degrees = Math.toDegrees(angle.toDouble()).toFloat(), pivot = Offset(mx, my)) {
        when (archetype) {
            MonsterArchetype.HOLLOW_NURSE -> {
                drawLine(color = archetype.primaryColor.copy(alpha = alpha), start = Offset(mx, my - 16f), end = Offset(mx + 26f, my - 12f + sway), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(color = archetype.primaryColor.copy(alpha = alpha), start = Offset(mx, my + 16f), end = Offset(mx + 26f, my + 12f - sway), strokeWidth = 5f, cap = StrokeCap.Round)
                drawOval(color = Color(0xFF282B30).copy(alpha = alpha), topLeft = Offset(mx - 18f, my - 19f), size = Size(32f, 38f))
                drawCircle(color = archetype.primaryColor.copy(alpha = alpha), radius = 12f, center = Offset(mx + 4f, my))
            }
            MonsterArchetype.MARROW_CRAWLER -> {
                drawLine(color = archetype.primaryColor.copy(alpha = alpha), start = Offset(mx + 4f, my - 14f), end = Offset(mx + 22f, my - 24f + sway), strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawLine(color = archetype.primaryColor.copy(alpha = alpha), start = Offset(mx + 4f, my + 14f), end = Offset(mx + 22f, my + 24f - sway), strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawLine(color = archetype.primaryColor.copy(alpha = alpha), start = Offset(mx - 10f, my - 13f), end = Offset(mx - 24f, my - 22f - sway), strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawLine(color = archetype.primaryColor.copy(alpha = alpha), start = Offset(mx - 10f, my + 13f), end = Offset(mx - 24f, my + 22f + sway), strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawOval(color = archetype.primaryColor.copy(alpha = alpha), topLeft = Offset(mx - 22f, my - 12f), size = Size(42f, 24f))
                for (r in -1..2) drawCircle(color = Color(0xFFECEAE4).copy(alpha = alpha), radius = 3.5f, center = Offset(mx - 8f + r * 7f, my))
            }
            MonsterArchetype.PALE_WENDIGO -> {
                drawLine(color = Color(0xFF4B433B).copy(alpha = alpha), start = Offset(mx + 2f, my - 12f), end = Offset(mx - 10f, my - 34f + sway * 0.4f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFF4B433B).copy(alpha = alpha), start = Offset(mx - 4f, my - 23f), end = Offset(mx + 8f, my - 31f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFF4B433B).copy(alpha = alpha), start = Offset(mx + 2f, my + 12f), end = Offset(mx - 10f, my + 34f - sway * 0.4f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFF4B433B).copy(alpha = alpha), start = Offset(mx - 4f, my + 23f), end = Offset(mx + 8f, my + 31f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawOval(color = archetype.primaryColor.copy(alpha = alpha), topLeft = Offset(mx - 14f, my - 22f), size = Size(28f, 44f))
                drawCircle(color = Color(0xFFC5C9CE).copy(alpha = alpha), radius = 11f, center = Offset(mx + 7f, my))
            }
            MonsterArchetype.EXPERIMENT_09 -> {
                for (t in 0..2) {
                    val off = (t - 1) * 14f
                    drawLine(color = Color(0xFF7D1B24).copy(alpha = alpha), start = Offset(mx - 10f, my + off), end = Offset(mx - 30f, my + off * 1.4f + sway * (if (t % 2 == 0) 1f else -1f)), strokeWidth = 5f, cap = StrokeCap.Round)
                }
                drawOval(color = Color(0xFF281216).copy(alpha = alpha), topLeft = Offset(mx - 18f, my - 22f), size = Size(36f, 44f))
                drawCircle(color = Color(0xFFFF4D5A).copy(alpha = alpha), radius = 8f, center = Offset(mx, my))
                drawCircle(color = archetype.primaryColor.copy(alpha = alpha), radius = 11f, center = Offset(mx + 9f, my))
            }
        }
        val eyeColor = if (isStunned) Color(0xFFFFF3B0) else archetype.eyeColor
        drawCircle(color = eyeColor.copy(alpha = alpha), radius = 3.8f, center = Offset(mx + 12f, my - 4.5f))
        drawCircle(color = eyeColor.copy(alpha = alpha), radius = 3.8f, center = Offset(mx + 12f, my + 4.5f))
    }

    if (isStunned) {
        drawCircle(color = Color(0xFFFFE599).copy(alpha = 0.85f), radius = 30f, center = Offset(mx, my), style = Stroke(width = 2.5f))
    }
}

private fun DrawScope.drawFlashlightCone(
    originX: Float,
    originY: Float,
    worldX: Float,
    worldY: Float,
    angle: Float,
    range: Float,
    halfSpread: Float,
    tint: Color,
    level: com.example.data.LevelDef
) {
    val rays = 20
    val path = Path().apply {
        moveTo(originX, originY)
        for (i in 0..rays) {
            val rayAngle = angle - halfSpread + (2f * halfSpread * i / rays)
            val dist = castRay(worldX, worldY, rayAngle, range, level)
            lineTo(originX + cos(rayAngle) * dist, originY + sin(rayAngle) * dist)
        }
        close()
    }
    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(tint.copy(alpha = tint.alpha * 1.4f), tint.copy(alpha = tint.alpha * 0.45f), Color.Transparent),
            center = Offset(originX, originY),
            radius = range
        ),
        blendMode = BlendMode.Screen
    )
}

private fun castRay(x0: Float, y0: Float, angle: Float, maxDist: Float, level: com.example.data.LevelDef): Float {
    val steps = 16
    val dx = cos(angle)
    val dy = sin(angle)
    for (i in 1..steps) {
        val d = maxDist * (i.toFloat() / steps)
        val px = x0 + dx * d
        val py = y0 + dy * d
        if (level.walls.any { px >= it.x && px <= it.x + it.w && py >= it.y && py <= it.y + it.h }) return d
    }
    return maxDist
}
