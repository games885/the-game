package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GamePhase
import com.example.data.ItemType
import com.example.data.LiveGameState
import com.example.data.MatchResult
import com.example.data.OwnerConfig
import com.example.data.PlayRole
import com.example.data.PlayerProfile
import com.example.data.UiChatMessage
import com.example.game.GameCanvas
import com.example.ui.components.VoiceVuMeter
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.BloodCrimsonBright
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrassGold
import com.example.ui.theme.DreadBorder
import com.example.ui.theme.DreadSurface
import com.example.ui.theme.DreadVoid
import com.example.ui.theme.FogAsh
import com.example.ui.theme.OwnerPurple
import com.example.ui.theme.SpectralTeal
import com.example.ui.theme.ToxicGreen
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun GameScreen(
    gameState: LiveGameState,
    profile: PlayerProfile,
    ownerConfig: OwnerConfig,
    lastResult: MatchResult?,
    micListening: Boolean,
    hasMicPermission: Boolean,
    chatMessages: List<UiChatMessage>,
    onMoveInput: (Float, Float) -> Unit,
    onAimAngle: (Float?) -> Unit,
    onSprintChange: (Boolean) -> Unit,
    onToggleFlashlight: () -> Unit,
    onTriggerAction: () -> Unit,
    onUseQuickItem: (String) -> Unit,
    onTogglePause: () -> Unit,
    onRetry: () -> Unit,
    onExitToHaven: () -> Unit,
    onMicEnable: () -> Unit,
    onMicDisable: () -> Unit,
    onSendChat: (String) -> Unit,
    onOwnerSpawnMonster: () -> Unit,
    onOwnerToggleFullbright: (Boolean) -> Unit,
    onOwnerSwitchRole: () -> Unit,
    onMonsterLunge: () -> Unit,
    onMonsterRoar: () -> Unit,
    onMonsterStalk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMonsterMode = gameState.role == PlayRole.MONSTER
    var showChatOverlay by remember { mutableStateOf(false) }
    var chatDraft by remember { mutableStateOf("") }
    var sprintActive by remember { mutableStateOf(false) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onMicEnable()
    }

    val quickItemType = ItemType.entries.find { it.id == profile.quickItemId } ?: ItemType.FLARE
    val quickItemQty = profile.inventory[quickItemType.id] ?: 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DreadVoid)
    ) {
        // Full-bleed live horror game canvas
        GameCanvas(
            gameState = gameState,
            ownerConfig = ownerConfig,
            modifier = Modifier.fillMaxSize()
        )

        // Right-side invisible touch drag area to aim flashlight freely
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 180.dp, top = 90.dp, bottom = 180.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = { onAimAngle(null) },
                        onDragCancel = { onAimAngle(null) },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (hypot(dragAmount.x, dragAmount.y) > 1.5f) {
                                onAimAngle(atan2(dragAmount.y, dragAmount.x))
                            }
                        }
                    )
                }
        )

        // Top HUD safe-area overlay
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status Bars Card (Survivor HP/STM/BAT or Monster Predator HUD)
                if (isMonsterMode) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1A080C).copy(alpha = 0.86f),
                        border = BorderStroke(
                            1.dp,
                            Brush.linearGradient(listOf(BloodCrimsonBright, OwnerPurple))
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .width(176.dp)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = gameState.controlledMonster.displayName.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                                color = BloodCrimsonBright,
                                maxLines = 1
                            )
                            Text(
                                text = "HUNTED ${gameState.survivorsEliminated}/${gameState.bots.size}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = BoneWhite
                            )
                            if (gameState.stalkTimer > 0f) {
                                Text(
                                    text = "STALK PHASE ${gameState.stalkTimer.toInt() + 1}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OwnerPurple
                                )
                            } else if (gameState.roarRevealTimer > 0f) {
                                Text(
                                    text = "PREY REVEALED ${gameState.roarRevealTimer.toInt() + 1}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SpectralTeal
                                )
                            } else {
                                Text(
                                    text = "PREDATOR NIGHT VISION",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FogAsh
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DreadVoid.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, DreadBorder.copy(alpha = 0.85f))
                    ) {
                        Column(
                            modifier = Modifier
                                .width(168.dp)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HudBar("HP", gameState.playerHp / 100f, if (ownerConfig.godMode) OwnerPurple else BloodCrimsonBright)
                            HudBar("STM", gameState.stamina / 100f, SpectralTeal)
                            HudBar("BAT", gameState.battery / 100f, BrassGold)
                        }
                    }
                }

                // Objective & Coins Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DreadVoid.copy(alpha = 0.82f),
                    border = BorderStroke(
                        1.dp,
                        when {
                            isMonsterMode -> BloodCrimsonBright.copy(alpha = 0.75f)
                            gameState.exitUnlocked -> SpectralTeal
                            else -> BrassGold.copy(alpha = 0.6f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = when {
                                isMonsterMode -> "${(gameState.bots.size - gameState.survivorsEliminated).coerceAtLeast(0)} PREY LEFT"
                                gameState.exitUnlocked -> "ESCAPE!"
                                else -> "${gameState.objectivesCollected}/${gameState.level.objectiveCount} ${gameState.level.objectiveLabel.uppercase()}"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                isMonsterMode -> BloodCrimsonBright
                                gameState.exitUnlocked -> SpectralTeal
                                else -> BrassGold
                            }
                        )
                        Text(
                            text = "+${gameState.coinsCollectedInMatch} COINS • ${gameState.survivalTimeSec.toInt()}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = BoneWhite
                        )
                    }
                }

                // Top-Right Utility Controls (Chat + Pause)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showChatOverlay = !showChatOverlay },
                        modifier = Modifier
                            .background(DreadVoid.copy(alpha = 0.78f), CircleShape)
                            .testTag("game_chat_toggle")
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = "Toggle chat", tint = SpectralTeal)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier
                            .background(DreadVoid.copy(alpha = 0.78f), CircleShape)
                            .testTag("game_pause_btn")
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Pause game", tint = BoneWhite)
                    }
                }
            }

            // Owner Quick-Action Strip while playing
            if (ownerConfig.isUnlocked) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = onOwnerSwitchRole,
                        shape = RoundedCornerShape(10.dp),
                        color = if (isMonsterMode) Color(0xFF340C14).copy(alpha = 0.92f) else Color(0xFF241338).copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, if (isMonsterMode) BloodCrimsonBright else OwnerPurple),
                        modifier = Modifier.testTag("owner_switch_role_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Switch role", tint = if (isMonsterMode) BloodCrimsonBright else OwnerPurple, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isMonsterMode) "BE SURVIVOR" else "BE MONSTER",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isMonsterMode) BloodCrimsonBright else OwnerPurple
                            )
                        }
                    }
                    if (!isMonsterMode) {
                        Surface(
                            onClick = onOwnerSpawnMonster,
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF241338).copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, OwnerPurple)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Pets, contentDescription = "Spawn monster", tint = OwnerPurple, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("SPAWN", style = MaterialTheme.typography.labelSmall, color = OwnerPurple)
                            }
                        }
                    }
                    Surface(
                        onClick = { onOwnerToggleFullbright(!ownerConfig.fullbrightVision) },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF241338).copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, if (ownerConfig.fullbrightVision) SpectralTeal else OwnerPurple)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Visibility, contentDescription = "Toggle vision", tint = SpectralTeal, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (ownerConfig.fullbrightVision) "NVG ON" else "NVG OFF", style = MaterialTheme.typography.labelSmall, color = SpectralTeal)
                        }
                    }
                }
            }

            // Event / Hit Banner Toast
            AnimatedVisibility(visible = gameState.hitBanner != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = DreadVoid.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = gameState.hitBanner.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = BoneWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Slide-over live Match Chat Drawer
        if (showChatOverlay) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DreadVoid.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, DreadBorder),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 86.dp, end = 12.dp)
                    .width(275.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SQUAD COMMS", style = MaterialTheme.typography.labelMedium, color = SpectralTeal)
                        IconButton(onClick = { showChatOverlay = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close chat", tint = FogAsh, modifier = Modifier.size(18.dp))
                        }
                    }
                    chatMessages.takeLast(4).forEach { msg ->
                        ChatBubbleLine(msg)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = chatDraft,
                            onValueChange = { chatDraft = it.take(120) },
                            singleLine = true,
                            placeholder = { Text("Say...", color = FogAsh) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SpectralTeal,
                                unfocusedBorderColor = DreadBorder,
                                focusedTextColor = BoneWhite,
                                unfocusedTextColor = BoneWhite
                            )
                        )
                        IconButton(
                            onClick = {
                                if (chatDraft.isNotBlank()) {
                                    onSendChat(chatDraft)
                                    chatDraft = ""
                                }
                            },
                            modifier = Modifier
                                .background(SpectralTeal, RoundedCornerShape(8.dp))
                                .size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = DreadVoid)
                        }
                    }
                }
            }
        }

        // Bottom Touch Controls Overlay
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Left: Virtual Movement Joystick + Mic VU Indicator
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (micListening) onMicDisable()
                            else if (hasMicPermission) onMicEnable()
                            else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        modifier = Modifier
                            .background(if (micListening) SpectralTeal.copy(alpha = 0.25f) else DreadVoid.copy(alpha = 0.72f), CircleShape)
                            .testTag("game_mic_btn")
                    ) {
                        Icon(
                            imageVector = if (micListening) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = "Voice chat mic",
                            tint = if (micListening) SpectralTeal else FogAsh
                        )
                    }
                    VoiceVuMeter(
                        level = gameState.micLevel,
                        isSpeaking = gameState.isSpeaking,
                        isActive = micListening,
                        modifier = Modifier.width(74.dp)
                    )
                }

                VirtualJoystick(
                    onMove = onMoveInput,
                    modifier = Modifier.size(126.dp)
                )
            }

            // Center Context Prompt Button (Survivor only: Pickup / Hide / Revive / Escape)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!isMonsterMode && gameState.nearbyPrompt != null) {
                    Button(
                        onClick = onTriggerAction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when (gameState.nearbyActionType) {
                                "exit" -> SpectralTeal
                                "revive" -> ToxicGreen
                                "hide", "unhide" -> BrassGold
                                else -> BrassGold
                            }
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.height(48.dp).testTag("game_action_btn")
                    ) {
                        Icon(Icons.Rounded.Handyman, contentDescription = null, tint = DreadVoid, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = gameState.nearbyPrompt,
                            color = DreadVoid,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            // Right: Action Cluster (Monster Abilities OR Survivor Quick Item / Flashlight / Sprint)
            if (isMonsterMode) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PredatorAbilityButton(
                            label = "ROAR",
                            cooldown = gameState.roarCooldown,
                            icon = Icons.Rounded.Radar,
                            accent = SpectralTeal,
                            activeGlow = gameState.roarRevealTimer > 0f,
                            testTag = "monster_roar_btn",
                            onClick = onMonsterRoar
                        )
                        PredatorAbilityButton(
                            label = "STALK",
                            cooldown = gameState.stalkCooldown,
                            icon = Icons.Rounded.VisibilityOff,
                            accent = OwnerPurple,
                            activeGlow = gameState.stalkTimer > 0f,
                            testTag = "monster_stalk_btn",
                            onClick = onMonsterStalk
                        )
                    }
                    // Primary Crimson LUNGE button
                    val lungeReady = gameState.lungeCooldown <= 0.05f
                    Surface(
                        onClick = onMonsterLunge,
                        shape = RoundedCornerShape(28.dp),
                        color = if (lungeReady) BloodCrimson.copy(alpha = 0.94f) else DreadVoid.copy(alpha = 0.8f),
                        border = BorderStroke(
                            2.dp,
                            if (lungeReady) BloodCrimsonBright else DreadBorder
                        ),
                        modifier = Modifier
                            .height(58.dp)
                            .width(136.dp)
                            .testTag("monster_lunge_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Whatshot,
                                contentDescription = "Lunge attack",
                                tint = if (lungeReady) BoneWhite else FogAsh,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (lungeReady) "LUNGE" else "${gameState.lungeCooldown.toInt() + 1}s",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                                color = if (lungeReady) BoneWhite else FogAsh
                            )
                        }
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Quick Item slot
                    Surface(
                        onClick = { onUseQuickItem(quickItemType.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = DreadVoid.copy(alpha = 0.82f),
                        border = BorderStroke(1.5.dp, if (quickItemQty > 0) itemAccent(quickItemType) else DreadBorder),
                        modifier = Modifier.testTag("game_quick_item_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = itemIcon(quickItemType),
                                contentDescription = "Use ${quickItemType.title}",
                                tint = if (quickItemQty > 0) itemAccent(quickItemType) else FogAsh,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "x$quickItemQty",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = BoneWhite
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Flashlight Toggle
                        Surface(
                            onClick = onToggleFlashlight,
                            shape = CircleShape,
                            color = if (gameState.flashlightOn) BrassGold.copy(alpha = 0.25f) else DreadVoid.copy(alpha = 0.8f),
                            border = BorderStroke(1.5.dp, if (gameState.flashlightOn) BrassGold else DreadBorder),
                            modifier = Modifier.size(54.dp).testTag("game_flashlight_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.FlashlightOn,
                                    contentDescription = "Toggle flashlight",
                                    tint = if (gameState.flashlightOn) BrassGold else FogAsh,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        // Sprint Toggle
                        Surface(
                            onClick = {
                                sprintActive = !sprintActive
                                onSprintChange(sprintActive)
                            },
                            shape = CircleShape,
                            color = if (sprintActive) SpectralTeal.copy(alpha = 0.28f) else DreadVoid.copy(alpha = 0.8f),
                            border = BorderStroke(1.5.dp, if (sprintActive) SpectralTeal else DreadBorder),
                            modifier = Modifier.size(54.dp).testTag("game_sprint_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.DirectionsRun,
                                    contentDescription = "Toggle sprint",
                                    tint = if (sprintActive) SpectralTeal else FogAsh,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pause Overlay
        if (gameState.phase == GamePhase.PAUSED) {
            OverlayModalCard(
                title = "PAUSED",
                subtitle = "${gameState.level.sectorCode} • ${gameState.level.name}",
                accent = BrassGold,
                primaryLabel = "RESUME",
                onPrimary = onTogglePause,
                secondaryLabel = "RETURN TO HAVEN",
                onSecondary = onExitToHaven
            )
        }

        // Victory / Game Over Results Overlay
        if (gameState.phase == GamePhase.VICTORY || gameState.phase == GamePhase.DEFEATED) {
            val escaped = gameState.phase == GamePhase.VICTORY
            val monsterWin = lastResult?.playedAsMonster == true
            val accent = when {
                monsterWin -> BloodCrimsonBright
                escaped -> SpectralTeal
                else -> BloodCrimson
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = DreadSurface,
                    border = BorderStroke(
                        2.dp,
                        Brush.linearGradient(listOf(accent, if (monsterWin) OwnerPurple else accent.copy(alpha = 0.5f)))
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = when {
                                monsterWin && escaped -> "HUNT COMPLETE"
                                monsterWin -> "PREY ESCAPED"
                                escaped -> "ESCAPED ALIVE"
                                else -> "CONSUMED"
                            },
                            style = MaterialTheme.typography.displayMedium,
                            color = accent
                        )
                        Text(
                            text = if (monsterWin) {
                                "${gameState.controlledMonster.displayName} • ${gameState.level.name}"
                            } else {
                                "${gameState.level.sectorCode} • ${gameState.level.name}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = FogAsh
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        lastResult?.let { res ->
                            if (res.playedAsMonster) {
                                ResultLine("Survivors Killed", "${res.survivorsEliminated}/${gameState.bots.size}", BloodCrimsonBright)
                                ResultLine("Hunt Duration", "${res.survivalSeconds}s")
                                ResultLine("Hunt Bonus", "+${res.escapeBonus}")
                                ResultLine("Total Earned", "+${res.totalCoinsAwarded} COINS", BrassGold)
                            } else {
                                ResultLine("Objectives", "${res.objectivesFound}/${res.objectivesTotal}")
                                ResultLine("Survival Time", "${res.survivalSeconds}s")
                                ResultLine("Coins Scavenged", "+${res.coinsCollected}")
                                if (res.escapeBonus > 0) ResultLine("Escape Bonus", "+${res.escapeBonus}")
                                ResultLine("Total Earned", "+${res.totalCoinsAwarded} COINS", BrassGold)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("result_retry_btn")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (monsterWin) "HUNT AGAIN" else "PLAY AGAIN")
                        }
                        OutlinedButton(
                            onClick = onExitToHaven,
                            border = BorderStroke(1.dp, DreadBorder),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_exit_btn")
                        ) {
                            Text("RETURN TO HAVEN", color = BoneWhite)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudBar(label: String, progress: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = FogAsh, modifier = Modifier.width(26.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = color,
            trackColor = Color(0xFF1F2430),
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadius = 115f

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val dist = hypot(raw.x, raw.y)
                        val clamped = if (dist > maxRadius) {
                            Offset(raw.x / dist * maxRadius, raw.y / dist * maxRadius)
                        } else raw
                        knobOffset = clamped
                        onMove(clamped.x / maxRadius, clamped.y / maxRadius)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = minOf(size.width, size.height) * 0.44f
            drawCircle(color = DreadVoid.copy(alpha = 0.55f), radius = r, center = c)
            drawCircle(color = BoneWhite.copy(alpha = 0.25f), radius = r, center = c, style = Stroke(width = 2.5f))
            val knobPos = c + Offset(
                (knobOffset.x / maxRadius) * (r * 0.62f),
                (knobOffset.y / maxRadius) * (r * 0.62f)
            )
            drawCircle(color = BrassGold.copy(alpha = 0.72f), radius = r * 0.36f, center = knobPos)
            drawCircle(color = BoneWhite.copy(alpha = 0.9f), radius = r * 0.16f, center = knobPos)
        }
    }
}

@Composable
private fun OverlayModalCard(
    title: String,
    subtitle: String,
    accent: Color,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = DreadSurface,
            border = BorderStroke(1.5.dp, accent),
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(title, style = MaterialTheme.typography.headlineLarge, color = accent)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = FogAsh)
                Button(
                    onClick = onPrimary,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(primaryLabel, color = DreadVoid, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onSecondary,
                    border = BorderStroke(1.dp, DreadBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(secondaryLabel, color = BoneWhite, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ResultLine(label: String, value: String, color: Color = BoneWhite) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = FogAsh)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
    }
}

@Composable
private fun PredatorAbilityButton(
    label: String,
    cooldown: Float,
    icon: ImageVector,
    accent: Color,
    activeGlow: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val ready = cooldown <= 0.05f
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = when {
            activeGlow -> accent.copy(alpha = 0.36f)
            ready -> DreadVoid.copy(alpha = 0.88f)
            else -> DreadVoid.copy(alpha = 0.65f)
        },
        border = BorderStroke(if (activeGlow || ready) 1.5.dp else 1.dp, if (ready || activeGlow) accent else DreadBorder),
        modifier = Modifier
            .size(width = 64.dp, height = 58.dp)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (ready || activeGlow) accent else FogAsh,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (ready) label else "${cooldown.toInt() + 1}s",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (ready || activeGlow) BoneWhite else FogAsh
            )
        }
    }
}
