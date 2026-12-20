package com.example.ui.screens

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppScreen
import com.example.data.GameCatalog
import com.example.data.LoadoutTab
import com.example.data.MatchRecordEntity
import com.example.data.MonsterArchetype
import com.example.data.OwnerConfig
import com.example.data.PlayerProfile
import com.example.ui.components.CoinBadge
import com.example.ui.components.EmberMistOverlay
import com.example.ui.components.HorrorSectionHeader
import com.example.ui.components.OfflineModeBanner
import com.example.ui.components.OwnerBadge
import com.example.ui.components.ScanlineOverlay
import com.example.ui.components.SkinPortrait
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
fun HomeScreen(
    profile: PlayerProfile,
    ownerConfig: OwnerConfig,
    selectedLevelId: String,
    friendCount: Int,
    matchHistory: List<MatchRecordEntity>,
    ownerAnnouncement: String?,
    onDismissAnnouncement: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayAsMonster: (MonsterArchetype) -> Unit,
    onOpenScreen: (AppScreen) -> Unit,
    onOpenLoadout: (LoadoutTab) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSkin = GameCatalog.skinById(profile.equippedSkinId)
    val selectedLevel = GameCatalog.levelById(selectedLevelId)
    val preferredMonster = MonsterArchetype.entries.find { it.id == ownerConfig.playableMonsterId }
        ?: selectedLevel.monster

    val infiniteTransition = rememberInfiniteTransition(label = "hero_kenburns")
    val heroScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_scale"
    )

    Box(modifier = modifier.fillMaxSize().background(DreadVoid)) {
        EmberMistOverlay(emberCount = 18)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Dramatic Animated Ken Burns Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(312.dp)
                        .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_menu),
                        contentDescription = "Dread Haven gothic manor courtyard in rain and fog",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(heroScale)
                    )
                    ScanlineOverlay()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to DreadVoid.copy(alpha = 0.72f),
                                        0.38f to Color.Transparent,
                                        0.72f to DreadVoid.copy(alpha = 0.82f),
                                        1.0f to DreadVoid
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                                )
                            )
                    )

                    // Top Utility Row (Coins, Owner Badge, Sound, Owner Panel, Log Out)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CoinBadge(
                                coins = profile.coins,
                                onClick = { onOpenLoadout(LoadoutTab.SHOP) }
                            )
                            if (ownerConfig.isUnlocked) {
                                OwnerBadge()
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onToggleSound(!profile.soundEnabled) },
                                modifier = Modifier
                                    .background(DreadVoid.copy(alpha = 0.55f), CircleShape)
                                    .testTag("home_sound_toggle")
                            ) {
                                Icon(
                                    imageVector = if (profile.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    contentDescription = if (profile.soundEnabled) "Mute horror audio" else "Unmute horror audio",
                                    tint = BoneWhite
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { onOpenScreen(AppScreen.OWNER) },
                                modifier = Modifier
                                    .background(
                                        if (ownerConfig.isUnlocked) OwnerPurple.copy(alpha = 0.28f) else DreadVoid.copy(alpha = 0.55f),
                                        CircleShape
                                    )
                                    .testTag("home_owner_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "Owner Control Panel",
                                    tint = if (ownerConfig.isUnlocked) OwnerPurple else FogAsh
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .background(DreadVoid.copy(alpha = 0.55f), CircleShape)
                                    .testTag("home_logout_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Log out",
                                    tint = BloodCrimsonBright
                                )
                            }
                        }
                    }

                    // Bottom Hero Title
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = DreadVoid.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "SECTOR ${selectedLevel.sectorCode} • ${selectedLevel.difficulty.label}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                                color = BrassGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "DREAD HAVEN",
                            style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 5.sp),
                            color = BoneWhite
                        )
                        Text(
                            text = "SURVIVE THE DARK — OR BECOME IT",
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
                            color = BloodCrimsonBright
                        )
                    }
                }
            }

            // Broadcast Announcement Banner from Owner Panel
            if (!ownerAnnouncement.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF241338),
                        border = BorderStroke(1.dp, Brush.linearGradient(listOf(OwnerPurple, BrassGold.copy(alpha = 0.6f)))),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("OWNER BROADCAST", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OwnerPurple)
                                Text(ownerAnnouncement, style = MaterialTheme.typography.bodyMedium, color = BoneWhite)
                            }
                            OutlinedButton(
                                onClick = onDismissAnnouncement,
                                border = BorderStroke(1.dp, OwnerPurple.copy(alpha = 0.5f)),
                                modifier = Modifier.height(48.dp).testTag("dismiss_announcement_btn")
                            ) {
                                Text("OK", color = OwnerPurple, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Primary Deploy Actions
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onPlayNow,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("play_now_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ENTER ${selectedLevel.name.uppercase()}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Owner-Only Quick Launch: PLAY AS MONSTER
                    if (ownerConfig.isUnlocked) {
                        Surface(
                            onClick = { onPlayAsMonster(preferredMonster) },
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF210912),
                            border = BorderStroke(
                                1.5.dp,
                                Brush.linearGradient(listOf(BloodCrimsonBright, OwnerPurple))
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_play_monster_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(BloodCrimson.copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Pets, contentDescription = "Play as monster", tint = BloodCrimsonBright, modifier = Modifier.size(24.dp))
                                    }
                                    Column {
                                        Text(
                                            text = "BECOME THE MONSTER",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                                            color = BloodCrimsonBright
                                        )
                                        Text(
                                            text = "Hunt as ${preferredMonster.displayName} • Owner Mode",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FogAsh
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = OwnerPurple)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenScreen(AppScreen.LOBBY) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SpectralTeal.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("home_squad_lobby_btn")
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = SpectralTeal, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SQUAD", color = SpectralTeal, style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { onOpenScreen(AppScreen.FRIENDS) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, OwnerPurple.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("home_friends_btn")
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = OwnerPurple, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("FRIENDS ($friendCount)", color = OwnerPurple, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = { onOpenScreen(AppScreen.LEVELS) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("home_sectors_btn")
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = null, tint = BrassGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("EXPLORE ALL 4 SECTORS & MONSTERS", color = BrassGold, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Offline Local Notice
            item {
                OfflineModeBanner(modifier = Modifier.padding(horizontal = 16.dp))
            }

            // Active Survivor Loadout + Account Identity Card
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorrorSectionHeader(label = "Operative Dossier", accent = BrassGold)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DreadSurface,
                        border = BorderStroke(
                            1.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color(activeSkin.rarity.accentHex).copy(alpha = 0.7f),
                                    DreadBorder
                                )
                            )
                        ),
                        onClick = { onOpenLoadout(LoadoutTab.SKINS) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_skin_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SkinPortrait(
                                skin = activeSkin,
                                modifier = Modifier
                                    .size(78.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${profile.displayName.uppercase()} • ${profile.friendCode}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SpectralTeal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activeSkin.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = BoneWhite
                                )
                                Text(
                                    text = if (profile.email.isNotBlank()) profile.email else "${activeSkin.rarity.label} • ${activeSkin.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FogAsh,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    StatMini(label = "ESCAPES", value = "${profile.totalEscapes}")
                                    StatMini(label = "KILLS", value = "${profile.totalKillsAsMonster}", valueColor = BloodCrimsonBright)
                                    StatMini(label = "MATCHES", value = "${profile.totalMatches}")
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open Skins",
                                tint = BrassGold
                            )
                        }
                    }
                }
            }

            // Quick Armory Grid
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTile(
                        title = "INVENTORY",
                        subtitle = "${profile.inventory.values.sum()} items",
                        icon = Icons.Rounded.Shield,
                        accent = SpectralTeal,
                        onClick = { onOpenLoadout(LoadoutTab.INVENTORY) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_inventory_tile")
                    )
                    QuickTile(
                        title = "SHOP",
                        subtitle = "Spend coins",
                        icon = Icons.Rounded.Storefront,
                        accent = BrassGold,
                        onClick = { onOpenLoadout(LoadoutTab.SHOP) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_shop_tile")
                    )
                    QuickTile(
                        title = "SKINS",
                        subtitle = "${profile.ownedSkinIds.size}/${GameCatalog.skins.size} owned",
                        icon = Icons.Rounded.Checkroom,
                        accent = BloodCrimsonBright,
                        onClick = { onOpenLoadout(LoadoutTab.SKINS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_skins_tile")
                    )
                }
            }

            // Recent Matches Log
            item {
                HorrorSectionHeader(
                    label = "Field Logs",
                    accent = FogAsh,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            if (matchHistory.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DreadSurface,
                        border = BorderStroke(1.dp, DreadBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "No expeditions recorded yet. Enter Blackwood Asylum to earn coins and survive your first hunt.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FogAsh,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(matchHistory.take(4), key = { it.id }) { rec ->
                    val statusColor = when {
                        rec.playedAsMonster -> BloodCrimsonBright
                        rec.escaped -> ToxicGreen
                        else -> BloodCrimson
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DreadSurfaceElevated,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.42f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (rec.playedAsMonster) "MONSTER HUNT • ${rec.levelName}" else "${rec.sectorCode} • ${rec.levelName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BoneWhite
                                )
                                Text(
                                    text = if (rec.playedAsMonster) {
                                        "Prey eliminated ${rec.objectivesFound}/${rec.objectivesTotal} • ${rec.survivalSec}s"
                                    } else {
                                        "Objectives ${rec.objectivesFound}/${rec.objectivesTotal} • ${rec.survivalSec}s"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FogAsh
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = when {
                                        rec.playedAsMonster && rec.escaped -> "HUNTED"
                                        rec.playedAsMonster -> "ESCAPED PREY"
                                        rec.escaped -> "ESCAPED"
                                        else -> "LOST"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = statusColor
                                )
                                Text(
                                    text = "+${rec.coinsEarned} coins",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMini(label: String, value: String, valueColor: Color = BoneWhite) {
    Column {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = valueColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = FogAsh)
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = DreadSurface,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), DreadBorder))
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 13.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = BoneWhite, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = FogAsh, maxLines = 1)
        }
    }
}
