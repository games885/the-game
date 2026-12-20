package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ChatChannel
import com.example.data.GameCatalog
import com.example.data.OwnerConfig
import com.example.data.PlayerProfile
import com.example.data.SquadMember
import com.example.data.UiChatMessage
import com.example.ui.components.EmberMistOverlay
import com.example.ui.components.HorrorSectionHeader
import com.example.ui.components.OfflineModeBanner
import com.example.ui.components.SkinPortrait
import com.example.ui.components.VoiceVuMeter
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.BloodCrimsonBright
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrassGold
import com.example.ui.theme.DreadBorder
import com.example.ui.theme.DreadSurface
import com.example.ui.theme.DreadSurfaceElevated
import com.example.ui.theme.DreadVoid
import com.example.ui.theme.FogAsh
import com.example.ui.theme.OwnerPurple
import com.example.ui.theme.SpectralTeal
import com.example.ui.theme.ToxicGreen

@Composable
fun LobbyScreen(
    profile: PlayerProfile,
    ownerConfig: OwnerConfig,
    selectedLevelId: String,
    roomCode: String,
    squadMembers: List<SquadMember>,
    squadBotsEnabled: Boolean,
    micLevel: Float,
    micListening: Boolean,
    micSpeaking: Boolean,
    micError: String?,
    hasMicPermission: Boolean,
    chatMessages: List<UiChatMessage>,
    onRegenerateRoomCode: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onToggleSquadBots: (Boolean) -> Unit,
    onToggleReady: () -> Unit,
    onMicPermissionGranted: () -> Unit,
    onStopMic: () -> Unit,
    onSendChat: (String) -> Unit,
    onUpdateCallsign: (String) -> Unit,
    onDeploy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val level = GameCatalog.levelById(selectedLevelId)
    var chatDraft by remember { mutableStateOf("") }
    var joinCodeDraft by remember { mutableStateOf("") }
    var nameDraft by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var editingName by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onMicPermissionGranted()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DreadVoid)
    ) {
        EmberMistOverlay(emberCount = 12, tint = SpectralTeal.copy(alpha = 0.65f))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("SQUAD LOBBY", style = MaterialTheme.typography.headlineLarge, color = BoneWhite)
                    Text(
                        text = "${level.sectorCode} • ${level.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BrassGold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DreadSurfaceElevated,
                    border = BorderStroke(1.dp, SpectralTeal.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("ROOM", style = MaterialTheme.typography.labelSmall, color = FogAsh)
                            Text(roomCode, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SpectralTeal)
                        }
                        IconButton(
                            onClick = onRegenerateRoomCode,
                            modifier = Modifier.testTag("regen_room_code_btn")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "New room code", tint = SpectralTeal, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item {
            OfflineModeBanner()
        }

        // Join an existing Friend's Online Room by Code
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DreadSurface,
                border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(SpectralTeal.copy(alpha = 0.65f), DreadBorder))),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = joinCodeDraft,
                        onValueChange = { joinCodeDraft = it.uppercase().take(12) },
                        singleLine = true,
                        placeholder = { Text("Join room code (e.g. DH7K2X)", color = FogAsh) },
                        modifier = Modifier.weight(1f).testTag("join_room_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SpectralTeal,
                            unfocusedBorderColor = DreadBorder,
                            focusedTextColor = BoneWhite,
                            unfocusedTextColor = BoneWhite
                        )
                    )
                    Button(
                        onClick = {
                            if (joinCodeDraft.isNotBlank()) {
                                onJoinRoom(joinCodeDraft)
                                joinCodeDraft = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SpectralTeal),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(52.dp).testTag("join_room_btn")
                    ) {
                        Text("JOIN", color = DreadVoid, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // Callsign Editor & AI Squad toggle
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DreadSurface,
                border = BorderStroke(1.dp, DreadBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (editingName) {
                            OutlinedTextField(
                                value = nameDraft,
                                onValueChange = { nameDraft = it.take(18) },
                                singleLine = true,
                                label = { Text("Survivor Callsign") },
                                modifier = Modifier.weight(1f).testTag("callsign_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrassGold,
                                    unfocusedBorderColor = DreadBorder,
                                    focusedTextColor = BoneWhite,
                                    unfocusedTextColor = BoneWhite
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onUpdateCallsign(nameDraft)
                                    editingName = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BrassGold),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("SAVE", color = DreadVoid)
                            }
                        } else {
                            Column {
                                Text("YOUR CALLSIGN", style = MaterialTheme.typography.labelSmall, color = FogAsh)
                                Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = BoneWhite)
                            }
                            OutlinedButton(
                                onClick = { editingName = true },
                                border = BorderStroke(1.dp, DreadBorder),
                                modifier = Modifier.height(48.dp).testTag("edit_callsign_btn")
                            ) {
                                Text("RENAME", color = BoneWhite, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Co-op AI Squadmates", style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                            Text("Include VEX [AI] & MARA [AI] in local squad", style = MaterialTheme.typography.labelSmall, color = FogAsh)
                        }
                        Switch(
                            checked = squadBotsEnabled,
                            onCheckedChange = onToggleSquadBots,
                            colors = SwitchDefaults.colors(checkedTrackColor = SpectralTeal),
                            modifier = Modifier.testTag("toggle_ai_squad")
                        )
                    }
                }
            }
        }

        // Squad Slots
        item {
            HorrorSectionHeader(label = "Squad Roster (${squadMembers.size}/3)", accent = SpectralTeal)
        }
        items(squadMembers, key = { it.id }) { member ->
            val skin = GameCatalog.skinById(member.skinId)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DreadSurfaceElevated,
                border = BorderStroke(
                    1.dp,
                    when {
                        member.isSpeaking -> SpectralTeal
                        member.isLocalPlayer && ownerConfig.isUnlocked -> OwnerPurple
                        else -> DreadBorder
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkinPortrait(
                        skin = skin,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BoneWhite)
                        Text("${member.role} • ${skin.name}", style = MaterialTheme.typography.labelSmall, color = FogAsh)
                    }
                    if (member.isLocalPlayer) {
                        OutlinedButton(
                            onClick = onToggleReady,
                            border = BorderStroke(1.dp, if (member.isReady) ToxicGreen else BrassGold),
                            modifier = Modifier.height(48.dp).testTag("toggle_ready_btn")
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (member.isReady) ToxicGreen else FogAsh,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (member.isReady) "READY" else "WAIT",
                                color = if (member.isReady) ToxicGreen else BrassGold,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    } else {
                        Text("READY", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ToxicGreen)
                    }
                }
            }
        }

        // Real Microphone Voice Chat Comms Card
        item {
            HorrorSectionHeader(label = "Voice Chat Comms", accent = BloodCrimsonBright)
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DreadSurface,
                border = BorderStroke(
                    1.dp,
                    if (micListening) {
                        Brush.linearGradient(listOf(SpectralTeal, OwnerPurple.copy(alpha = 0.6f)))
                    } else {
                        Brush.linearGradient(listOf(DreadBorder, DreadBorder))
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (micListening) "MICROPHONE LIVE" else "VOICE COMMS MUTED",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (micListening) SpectralTeal else BoneWhite
                            )
                            Text(
                                text = "Speaking loudly in-game draws monsters to your position!",
                                style = MaterialTheme.typography.labelSmall,
                                color = FogAsh
                            )
                        }
                        Button(
                            onClick = {
                                if (micListening) {
                                    onStopMic()
                                } else if (hasMicPermission) {
                                    onMicPermissionGranted()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (micListening) BloodCrimson else SpectralTeal
                            ),
                            modifier = Modifier.height(48.dp).testTag("lobby_mic_toggle")
                        ) {
                            Icon(
                                imageVector = if (micListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = if (micListening) "Mute mic" else "Enable mic",
                                tint = if (micListening) BoneWhite else DreadVoid
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (micListening) "MUTE" else "ENABLE",
                                color = if (micListening) BoneWhite else DreadVoid,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    VoiceVuMeter(
                        level = micLevel,
                        isSpeaking = micSpeaking,
                        isActive = micListening,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (micError != null) {
                        Text(micError, style = MaterialTheme.typography.labelSmall, color = BloodCrimsonBright)
                    }
                }
            }
        }

        // Live Squad Text Chat
        item {
            HorrorSectionHeader(label = "Squad Text Chat", accent = BrassGold)
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DreadSurface,
                border = BorderStroke(1.dp, DreadBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 110.dp, max = 210.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val recent = chatMessages.takeLast(6)
                        if (recent.isEmpty()) {
                            Text("No messages yet. Say hello to your squad!", style = MaterialTheme.typography.bodyMedium, color = FogAsh)
                        } else {
                            recent.forEach { msg ->
                                ChatBubbleLine(msg)
                            }
                        }
                    }

                    // Quick horror callouts
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GameCatalog.quickChatCallouts) { callout ->
                            OutlinedButton(
                                onClick = { onSendChat(callout) },
                                border = BorderStroke(1.dp, DreadBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(callout, style = MaterialTheme.typography.labelSmall, color = FogAsh)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = chatDraft,
                            onValueChange = { chatDraft = it.take(160) },
                            singleLine = true,
                            placeholder = { Text("Message squad...", color = FogAsh) },
                            modifier = Modifier.weight(1f).testTag("lobby_chat_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrassGold,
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
                                .background(BrassGold, RoundedCornerShape(10.dp))
                                .size(48.dp)
                                .testTag("lobby_chat_send")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send chat", tint = DreadVoid)
                        }
                    }
                }
            }
        }

        // Deploy CTA
        item {
            Button(
                onClick = onDeploy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("deploy_squad_btn")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "DEPLOY INTO ${level.name.uppercase()}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
        }
    }
}

@Composable
fun ChatBubbleLine(msg: UiChatMessage) {
    val senderColor = when {
        msg.channel == ChatChannel.OWNER || msg.isOwner -> OwnerPurple
        msg.channel == ChatChannel.SYSTEM -> BrassGold
        msg.isBot -> SpectralTeal
        else -> BoneWhite
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "[${msg.timestampLabel}]",
            style = MaterialTheme.typography.labelSmall,
            color = FogAsh.copy(alpha = 0.7f)
        )
        Text(
            text = "${msg.senderName}:",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = senderColor
        )
        Text(
            text = msg.text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (msg.channel == ChatChannel.OWNER) OwnerPurple else BoneWhite,
            modifier = Modifier.weight(1f)
        )
    }
}
