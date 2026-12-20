package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameCatalog
import com.example.data.LevelDef
import com.example.data.OwnerConfig
import com.example.data.PlayerProfile
import com.example.ui.components.CoinBadge
import com.example.ui.components.EmberMistOverlay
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

@Composable
fun LevelsScreen(
    profile: PlayerProfile,
    ownerConfig: OwnerConfig,
    selectedLevelId: String,
    onSelectLevel: (LevelDef) -> Unit,
    onUnlockLevel: (LevelDef) -> Unit,
    onLaunchLevel: (LevelDef) -> Unit,
    onPlayAsMonster: (LevelDef) -> Unit,
    onOpenLobby: (LevelDef) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DreadVoid)
    ) {
        EmberMistOverlay(emberCount = 14)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SECTORS & MONSTERS",
                            style = MaterialTheme.typography.headlineLarge,
                            color = BoneWhite
                        )
                        Text(
                            text = "4 unique horror maps with deadly AI hunters",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FogAsh
                        )
                    }
                    CoinBadge(coins = profile.coins)
                }
            }

            items(GameCatalog.levels, key = { it.id }) { level ->
                val unlocked = profile.unlockedLevelIds.contains(level.id) || ownerConfig.isUnlocked
                val isSelected = selectedLevelId == level.id
                LevelCard(
                    level = level,
                    unlocked = unlocked,
                    isSelected = isSelected,
                    canPlayAsMonster = ownerConfig.isUnlocked,
                    onSelect = { onSelectLevel(level) },
                    onUnlock = { onUnlockLevel(level) },
                    onPlay = { onLaunchLevel(level) },
                    onPlayAsMonster = { onPlayAsMonster(level) },
                    onLobby = { onOpenLobby(level) }
                )
            }
        }
    }
}

@Composable
private fun LevelCard(
    level: LevelDef,
    unlocked: Boolean,
    isSelected: Boolean,
    canPlayAsMonster: Boolean,
    onSelect: () -> Unit,
    onUnlock: () -> Unit,
    onPlay: () -> Unit,
    onPlayAsMonster: () -> Unit,
    onLobby: () -> Unit
) {
    val diffColor = Color(level.difficulty.colorHex)
    Surface(
        onClick = { if (unlocked) onSelect() },
        shape = RoundedCornerShape(16.dp),
        color = DreadSurface,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            brush = if (isSelected) {
                Brush.linearGradient(listOf(BrassGold, BloodCrimsonBright.copy(alpha = 0.7f)))
            } else {
                Brush.linearGradient(listOf(diffColor.copy(alpha = 0.45f), DreadBorder))
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("level_card_${level.id}")
    ) {
        Column {
            // Photorealistic generated map + monster banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
            ) {
                Image(
                    painter = painterResource(id = level.imageRes),
                    contentDescription = "${level.name} featuring ${level.monster.displayName}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (level.tintOverlay != 0L) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(level.tintOverlay))
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.2f), Color.Black.copy(alpha = 0.85f))
                            )
                        )
                )

                // Top difficulty & sector pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = DreadVoid.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, diffColor.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "${level.sectorCode} • ${level.difficulty.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = diffColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = DreadVoid.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "+${level.rewardCoins} COINS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BrassGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Bottom Title Overlay
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(level.name, style = MaterialTheme.typography.headlineMedium, color = BoneWhite)
                    Text(level.subtitle, style = MaterialTheme.typography.bodyMedium, color = FogAsh)
                }

                if (!unlocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked sector",
                            tint = BrassGold,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            // Monster Dossier & Actions
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = BloodCrimsonBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${level.monster.displayName} • ${level.monster.title}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = BloodCrimsonBright
                    )
                }
                Text(
                    text = level.monster.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FogAsh
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Objective: ${level.objectiveCount} ${level.objectiveLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SpectralTeal
                    )
                    Text(
                        text = "Weakness: ${level.monster.weakness}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassGold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                if (unlocked) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onPlay,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("play_level_${level.id}")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PLAY", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = onLobby,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SpectralTeal.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("lobby_level_${level.id}")
                            ) {
                                Text("SQUAD LOBBY", color = SpectralTeal, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        if (canPlayAsMonster) {
                            OutlinedButton(
                                onClick = onPlayAsMonster,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Brush.linearGradient(listOf(BloodCrimsonBright, OwnerPurple))),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("hunt_as_monster_${level.id}")
                            ) {
                                Icon(Icons.Rounded.Pets, contentDescription = null, tint = BloodCrimsonBright, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("HUNT AS ${level.monster.displayName.uppercase()}", color = BloodCrimsonBright, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = onUnlock,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrassGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("unlock_level_${level.id}")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = DreadVoid)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "UNLOCK FOR ${level.unlockCost} COINS",
                            color = DreadVoid,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
