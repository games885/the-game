package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.GameCatalog
import com.example.data.MonsterArchetype
import com.example.data.OwnerConfig
import com.example.data.PlayerProfile
import com.example.data.UserAccount
import com.example.ui.components.CoinBadge
import com.example.ui.components.EmberMistOverlay
import com.example.ui.components.HorrorSectionHeader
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
import com.example.ui.theme.OwnerPurpleContainer
import com.example.ui.theme.SpectralTeal

@Composable
fun OwnerPanelScreen(
    profile: PlayerProfile,
    ownerConfig: OwnerConfig,
    selectedLevelId: String,
    registeredAccounts: List<UserAccount>,
    onUnlock: (email: String, pin: String) -> Unit,
    onLock: () -> Unit,
    onSignOut: () -> Unit,
    onGrantCoins: (Int) -> Unit,
    onSetCoins: (Int) -> Unit,
    onUnlockEverything: () -> Unit,
    onSelectPlayableMonster: (String) -> Unit,
    onPlayAsMonster: (MonsterArchetype) -> Unit,
    onGrantOwnerTo: (String) -> Unit,
    onRevokeOwnerFrom: (String) -> Unit,
    onToggleGodMode: (Boolean) -> Unit,
    onToggleInfiniteStamina: (Boolean) -> Unit,
    onToggleInfiniteBattery: (Boolean) -> Unit,
    onToggleFullbright: (Boolean) -> Unit,
    onToggleFreezeMonsters: (Boolean) -> Unit,
    onToggleEnrageMonsters: (Boolean) -> Unit,
    onSetMonsterSpeed: (Float) -> Unit,
    onSetCoinMultiplier: (Float) -> Unit,
    onSetExtraMonsters: (Int) -> Unit,
    onBroadcast: (String) -> Unit,
    onResetProgress: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!ownerConfig.isUnlocked) {
        OwnerGateView(
            prefillEmail = profile.email,
            hasPasscodeSet = ownerConfig.hasPasscodeSet,
            onUnlock = onUnlock,
            modifier = modifier
        )
        return
    }

    var customCoins by remember { mutableStateOf("5000") }
    var grantEmailInput by remember { mutableStateOf("") }
    var broadcastDraft by remember { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf(false) }

    val selectedMonster = MonsterArchetype.entries.find { it.id == ownerConfig.playableMonsterId }
        ?: MonsterArchetype.HOLLOW_NURSE
    val selectedLevel = GameCatalog.levelById(selectedLevelId)

    Box(modifier = modifier.fillMaxSize().background(DreadVoid)) {
        EmberMistOverlay(emberCount = 22, tint = OwnerPurple)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Dramatic Crown Header
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = OwnerPurpleContainer.copy(alpha = 0.92f),
                    border = BorderStroke(
                        1.5.dp,
                        Brush.horizontalGradient(listOf(OwnerPurple, BloodCrimsonBright, BrassGold))
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = OwnerPurple, modifier = Modifier.size(30.dp))
                                Column {
                                    Text("OWNER COMMAND", style = MaterialTheme.typography.headlineMedium, color = BoneWhite)
                                    Text(
                                        text = if (ownerConfig.isRootOwner) "ROOT OWNER • ${profile.email}" else "DELEGATED OWNER • ${profile.email}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OwnerPurple
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onLock,
                                border = BorderStroke(1.dp, OwnerPurple),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("owner_lock_btn")
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = OwnerPurple, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("LOCK PANEL", color = OwnerPurple, style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                border = BorderStroke(1.dp, BloodCrimsonBright.copy(alpha = 0.7f)),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("owner_logout_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = BloodCrimsonBright, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("LOG OUT", color = BloodCrimsonBright, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // PLAY AS MONSTER MODE (Featured!)
            item {
                HorrorSectionHeader(label = "Become The Monster", accent = BloodCrimsonBright)
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1A090D),
                    border = BorderStroke(
                        1.5.dp,
                        Brush.horizontalGradient(listOf(BloodCrimsonBright, OwnerPurple))
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Take direct control of any monster inside ${selectedLevel.name}. Hunt down AI survivors with LUNGE STRIKE, BLOOD ROAR reveal pulse, and STALK PHASE!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FogAsh
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(MonsterArchetype.entries, key = { it.id }) { m ->
                                val isPicked = m.id == selectedMonster.id
                                Surface(
                                    onClick = { onSelectPlayableMonster(m.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isPicked) BloodCrimson.copy(alpha = 0.35f) else DreadSurfaceElevated,
                                    border = BorderStroke(if (isPicked) 2.dp else 1.dp, if (isPicked) m.eyeColor else DreadBorder),
                                    modifier = Modifier.width(150.dp).testTag("pick_monster_${m.id}")
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.Pets, contentDescription = null, tint = m.eyeColor, modifier = Modifier.size(16.dp))
                                            Text(m.title, style = MaterialTheme.typography.labelSmall, color = m.eyeColor)
                                        }
                                        Text(m.displayName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BoneWhite, maxLines = 1)
                                        Text("SPD ${m.chaseSpeed.toInt()}", style = MaterialTheme.typography.labelSmall, color = FogAsh)
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { onPlayAsMonster(selectedMonster) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("launch_as_monster_btn")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "PLAY AS ${selectedMonster.displayName.uppercase()}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // GIVE OWNER PANEL TO OTHERS
            item {
                HorrorSectionHeader(label = "Give Owner Panel To Others", accent = OwnerPurple)
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DreadSurface,
                    border = BorderStroke(1.dp, OwnerPurple.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Grant full Owner Panel access (including Play as Monster & coins) to any friend by Friend Code (e.g. DH-8421).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FogAsh
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = grantEmailInput,
                                onValueChange = { grantEmailInput = it.uppercase().take(16) },
                                singleLine = true,
                                placeholder = { Text("Friend Code (e.g. DH-8421)", color = FogAsh) },
                                modifier = Modifier.weight(1f).testTag("owner_grant_email_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = OwnerPurple,
                                    unfocusedBorderColor = DreadBorder,
                                    focusedTextColor = BoneWhite,
                                    unfocusedTextColor = BoneWhite
                                )
                            )
                            Button(
                                onClick = {
                                    if (grantEmailInput.isNotBlank()) {
                                        onGrantOwnerTo(grantEmailInput)
                                        grantEmailInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = OwnerPurple),
                                modifier = Modifier.height(52.dp).testTag("owner_grant_email_btn")
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = "Grant owner")
                            }
                        }

                        // Delegated Owner Emails List
                        if (ownerConfig.grantedOwnerEmails.isNotEmpty()) {
                            Text("GRANTED OWNERS", style = MaterialTheme.typography.labelSmall, color = OwnerPurple)
                            ownerConfig.grantedOwnerEmails.forEach { grantedEmail ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(OwnerPurpleContainer.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(grantedEmail, style = MaterialTheme.typography.bodyMedium, color = BoneWhite)
                                    OutlinedButton(
                                        onClick = { onRevokeOwnerFrom(grantedEmail) },
                                        border = BorderStroke(1.dp, BloodCrimsonBright.copy(alpha = 0.6f)),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("REVOKE", color = BloodCrimsonBright, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        // Registered Accounts quick grant/revoke
                        val otherAccounts = registeredAccounts.filter { !it.isRootOwner }
                        if (otherAccounts.isNotEmpty()) {
                            Text("FRIENDS & DELEGATED OWNERS", style = MaterialTheme.typography.labelSmall, color = BrassGold)
                            otherAccounts.forEach { acc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DreadSurfaceElevated, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(acc.displayName, style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                                        Text(acc.email, style = MaterialTheme.typography.labelSmall, color = FogAsh)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (acc.hasOwnerAccess) onRevokeOwnerFrom(acc.email)
                                            else onGrantOwnerTo(acc.email)
                                        },
                                        border = BorderStroke(1.dp, if (acc.hasOwnerAccess) BloodCrimsonBright else OwnerPurple),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(
                                            text = if (acc.hasOwnerAccess) "REVOKE" else "GIVE OWNER",
                                            color = if (acc.hasOwnerAccess) BloodCrimsonBright else OwnerPurple,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Economy & Unlocks
            item {
                HorrorSectionHeader(label = "Economy & Unlocks", accent = BrassGold)
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DreadSurface,
                    border = BorderStroke(1.dp, DreadBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Balance", style = MaterialTheme.typography.titleMedium, color = FogAsh)
                            CoinBadge(coins = profile.coins)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(500, 2500, 10000).forEach { amt ->
                                Button(
                                    onClick = { onGrantCoins(amt) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("grant_coins_$amt")
                                ) {
                                    Text("+$amt", color = DreadVoid, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customCoins,
                                onValueChange = { customCoins = it.filter { ch -> ch.isDigit() }.take(7) },
                                singleLine = true,
                                label = { Text("Set Exact Coins") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrassGold,
                                    unfocusedBorderColor = DreadBorder,
                                    focusedTextColor = BoneWhite,
                                    unfocusedTextColor = BoneWhite
                                )
                            )
                            Button(
                                onClick = { onSetCoins(customCoins.toIntOrNull() ?: 0) },
                                colors = ButtonDefaults.buttonColors(containerColor = SpectralTeal),
                                modifier = Modifier.height(48.dp).testTag("set_coins_btn")
                            ) {
                                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = DreadVoid, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("SET", color = DreadVoid)
                            }
                        }
                        Button(
                            onClick = onUnlockEverything,
                            colors = ButtonDefaults.buttonColors(containerColor = OwnerPurple),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("owner_unlock_all_btn")
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("UNLOCK ALL MAPS, SKINS & +10 GEAR", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Live Gameplay Cheats
            item {
                HorrorSectionHeader(label = "Gameplay Overrides", accent = SpectralTeal)
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DreadSurface,
                    border = BorderStroke(1.dp, DreadBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OwnerToggleRow("God Mode", "Immune to all monster damage", ownerConfig.godMode, onToggleGodMode)
                        OwnerToggleRow("Infinite Stamina", "Sprint forever without exhaustion", ownerConfig.infiniteStamina, onToggleInfiniteStamina)
                        OwnerToggleRow("Infinite Battery", "Flashlight never drains", ownerConfig.infiniteBattery, onToggleInfiniteBattery)
                        OwnerToggleRow("Fullbright Vision", "Remove darkness fog across entire map", ownerConfig.fullbrightVision, onToggleFullbright)
                        OwnerToggleRow("Freeze Monsters", "Stop all monster movement & attacks", ownerConfig.monstersFrozen, onToggleFreezeMonsters)
                        OwnerToggleRow("Enrage Monsters", "Monsters hunt relentlessly", ownerConfig.monstersEnraged, onToggleEnrageMonsters)

                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Monster Speed: ${"%.1f".format(ownerConfig.monsterSpeedMultiplier)}x", style = MaterialTheme.typography.labelMedium, color = BloodCrimsonBright)
                        Slider(value = ownerConfig.monsterSpeedMultiplier, onValueChange = onSetMonsterSpeed, valueRange = 0.4f..2.2f, colors = SliderDefaults.colors(thumbColor = BloodCrimsonBright, activeTrackColor = BloodCrimson))
                        Text("Coin Multiplier: ${"%.1f".format(ownerConfig.coinMultiplier)}x", style = MaterialTheme.typography.labelMedium, color = BrassGold)
                        Slider(value = ownerConfig.coinMultiplier, onValueChange = onSetCoinMultiplier, valueRange = 1.0f..10.0f, colors = SliderDefaults.colors(thumbColor = BrassGold, activeTrackColor = BrassGold))
                        Text("Extra Monsters: ${ownerConfig.extraMonsterCount}", style = MaterialTheme.typography.labelMedium, color = OwnerPurple)
                        Slider(value = ownerConfig.extraMonsterCount.toFloat(), onValueChange = { onSetExtraMonsters(it.toInt()) }, valueRange = 0f..3f, steps = 2, colors = SliderDefaults.colors(thumbColor = OwnerPurple, activeTrackColor = OwnerPurple))
                    }
                }
            }

            // Broadcast Announcement
            item {
                HorrorSectionHeader(label = "Broadcast Announcement", accent = OwnerPurple)
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DreadSurface,
                    border = BorderStroke(1.dp, DreadBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = broadcastDraft,
                            onValueChange = { broadcastDraft = it.take(120) },
                            placeholder = { Text("Server-wide message to Haven & Squad chat...", color = FogAsh) },
                            modifier = Modifier.fillMaxWidth().testTag("owner_broadcast_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = OwnerPurple,
                                unfocusedBorderColor = DreadBorder,
                                focusedTextColor = BoneWhite,
                                unfocusedTextColor = BoneWhite
                            )
                        )
                        Button(
                            onClick = {
                                if (broadcastDraft.isNotBlank()) {
                                    onBroadcast(broadcastDraft)
                                    broadcastDraft = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OwnerPurple),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("owner_broadcast_btn")
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("SEND BROADCAST")
                        }
                    }
                }
            }

            // Reset danger zone
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DreadSurfaceElevated,
                    border = BorderStroke(1.dp, BloodCrimson.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Danger Zone", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BloodCrimsonBright)
                        Text("Reset this account's coins, skins, match history, and inventory.", style = MaterialTheme.typography.bodyMedium, color = FogAsh)
                        OutlinedButton(
                            onClick = {
                                if (confirmReset) {
                                    onResetProgress()
                                    confirmReset = false
                                } else confirmReset = true
                            },
                            border = BorderStroke(1.dp, BloodCrimson),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("owner_reset_btn")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = BloodCrimsonBright)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (confirmReset) "TAP AGAIN TO CONFIRM WIPE" else "RESET ACCOUNT PROGRESS", color = BloodCrimsonBright)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerGateView(
    prefillEmail: String,
    hasPasscodeSet: Boolean,
    onUnlock: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var email by remember(prefillEmail) { mutableStateOf(prefillEmail) }
    var pin by remember { mutableStateOf("") }

    Box(modifier = modifier.fillMaxSize().background(DreadVoid)) {
        EmberMistOverlay(emberCount = 18, tint = OwnerPurple)
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.Shield, contentDescription = "Owner verification", tint = OwnerPurple, modifier = Modifier.size(68.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text("OWNER ACCESS ONLY", style = MaterialTheme.typography.headlineLarge, color = BoneWhite)
            Text(
                text = "Root Owner (jankovicadzintra@gmail.com) is auto-verified via Google Sign-In. Other players can share their DH-Code to receive delegated Owner access.",
                style = MaterialTheme.typography.bodyMedium,
                color = FogAsh
            )
            Spacer(modifier = Modifier.height(22.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Authorized Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth().testTag("owner_email_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OwnerPurple,
                    unfocusedBorderColor = DreadBorder,
                    focusedTextColor = BoneWhite,
                    unfocusedTextColor = BoneWhite
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it.take(12) },
                label = { Text(if (hasPasscodeSet) "Owner Passcode" else "Create Owner Passcode") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth().testTag("owner_pin_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OwnerPurple,
                    unfocusedBorderColor = DreadBorder,
                    focusedTextColor = BoneWhite,
                    unfocusedTextColor = BoneWhite
                )
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = { onUnlock(email, pin) },
                colors = ButtonDefaults.buttonColors(containerColor = OwnerPurple),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("owner_unlock_submit")
            ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (hasPasscodeSet) "UNLOCK OWNER PANEL" else "SET PASSCODE & UNLOCK")
            }
        }
    }
}

@Composable
private fun OwnerToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = BoneWhite)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = FogAsh)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = SwitchDefaults.colors(checkedTrackColor = OwnerPurple))
    }
}
