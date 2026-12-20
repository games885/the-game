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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameCatalog
import com.example.data.ItemType
import com.example.data.LoadoutTab
import com.example.data.OwnerConfig
import com.example.data.PlayerProfile
import com.example.data.SkinDef
import com.example.ui.components.CoinBadge
import com.example.ui.components.EmberMistOverlay
import com.example.ui.components.SkinPortrait
import com.example.ui.theme.BloodCrimson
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
fun LoadoutScreen(
    profile: PlayerProfile,
    ownerConfig: OwnerConfig,
    selectedTab: LoadoutTab,
    onSelectTab: (LoadoutTab) -> Unit,
    onBuyItem: (ItemType) -> Unit,
    onEquipQuickItem: (String) -> Unit,
    onBuyOrEquipSkin: (SkinDef) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DreadVoid)
    ) {
        EmberMistOverlay(emberCount = 12, tint = BrassGold.copy(alpha = 0.6f))
        Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("ARMORY & SKINS", style = MaterialTheme.typography.headlineLarge, color = BoneWhite)
                Text("Gear up, customize survivor, spend coins", style = MaterialTheme.typography.bodyMedium, color = FogAsh)
            }
            CoinBadge(coins = profile.coins)
        }

        // Tabs
        val tabs = LoadoutTab.entries
        TabRow(
            selectedTabIndex = selectedTab.ordinal,
            containerColor = DreadSurface,
            contentColor = BrassGold,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab.ordinal]),
                    color = BrassGold
                )
            }
        ) {
            tabs.forEach { tab ->
                val label = when (tab) {
                    LoadoutTab.INVENTORY -> "INVENTORY"
                    LoadoutTab.SHOP -> "SHOP"
                    LoadoutTab.SKINS -> "SKINS"
                }
                Tab(
                    selected = selectedTab == tab,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.testTag("loadout_tab_${tab.name.lowercase()}"),
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selectedTab == tab) BrassGold else FogAsh
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            LoadoutTab.INVENTORY -> InventoryTab(
                profile = profile,
                onEquipQuickItem = onEquipQuickItem,
                onGoToShop = { onSelectTab(LoadoutTab.SHOP) }
            )
            LoadoutTab.SHOP -> ShopTab(
                profile = profile,
                onBuyItem = onBuyItem
            )
            LoadoutTab.SKINS -> SkinsTab(
                profile = profile,
                ownerUnlocked = ownerConfig.isUnlocked,
                onBuyOrEquipSkin = onBuyOrEquipSkin
            )
        }
        }
    }
}

@Composable
private fun InventoryTab(
    profile: PlayerProfile,
    onEquipQuickItem: (String) -> Unit,
    onGoToShop: () -> Unit
) {
    val ownedEntries = ItemType.entries.filter { (profile.inventory[it.id] ?: 0) > 0 }
    if (ownedEntries.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Pack is empty", style = MaterialTheme.typography.headlineMedium, color = BoneWhite)
                Text("Visit the Shop to buy batteries, medkits, flares, and trackers with your coins.", style = MaterialTheme.typography.bodyMedium, color = FogAsh)
                Button(
                    onClick = onGoToShop,
                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("OPEN SHOP", color = DreadVoid)
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Tap an item to bind it to your in-game HUD Quick Slot.",
                style = MaterialTheme.typography.bodyMedium,
                color = FogAsh
            )
        }
        items(ownedEntries, key = { it.id }) { item ->
            val qty = profile.inventory[item.id] ?: 0
            val isQuick = profile.quickItemId == item.id
            Surface(
                onClick = { onEquipQuickItem(item.id) },
                shape = RoundedCornerShape(12.dp),
                color = DreadSurface,
                border = BorderStroke(if (isQuick) 2.dp else 1.dp, if (isQuick) SpectralTeal else DreadBorder),
                modifier = Modifier.fillMaxWidth().testTag("inv_item_${item.id}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DreadSurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(itemIcon(item), contentDescription = item.title, tint = itemAccent(item), modifier = Modifier.size(26.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BoneWhite)
                            Surface(shape = RoundedCornerShape(6.dp), color = DreadSurfaceElevated) {
                                Text("x$qty", style = MaterialTheme.typography.labelMedium, color = BrassGold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                        Text(item.description, style = MaterialTheme.typography.bodyMedium, color = FogAsh)
                    }
                    if (isQuick) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Equipped", tint = SpectralTeal)
                    } else {
                        Text("EQUIP", style = MaterialTheme.typography.labelSmall, color = SpectralTeal)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopTab(
    profile: PlayerProfile,
    onBuyItem: (ItemType) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(GameCatalog.shopItems, key = { it.id }) { item ->
            val ownedQty = profile.inventory[item.id] ?: 0
            val canAfford = profile.coins >= item.price
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DreadSurface,
                border = BorderStroke(1.dp, DreadBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DreadSurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(itemIcon(item), contentDescription = item.title, tint = itemAccent(item), modifier = Modifier.size(28.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BoneWhite)
                            Text("• ${item.effectLabel}", style = MaterialTheme.typography.labelSmall, color = itemAccent(item))
                        }
                        Text(item.description, style = MaterialTheme.typography.bodyMedium, color = FogAsh)
                        Text("Owned: $ownedQty", style = MaterialTheme.typography.labelSmall, color = SpectralTeal)
                    }
                    Button(
                        onClick = { onBuyItem(item) },
                        enabled = canAfford,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrassGold,
                            disabledContainerColor = DreadSurfaceElevated
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(48.dp).testTag("buy_item_${item.id}")
                    ) {
                        Text(
                            text = "${item.price}",
                            color = if (canAfford) DreadVoid else FogAsh,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkinsTab(
    profile: PlayerProfile,
    ownerUnlocked: Boolean,
    onBuyOrEquipSkin: (SkinDef) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(GameCatalog.skins, key = { it.id }) { skin ->
            val owned = profile.ownedSkinIds.contains(skin.id)
            val equipped = profile.equippedSkinId == skin.id
            val rarityColor = Color(skin.rarity.accentHex)
            val lockedOwner = skin.ownerExclusive && !owned && !ownerUnlocked

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DreadSurface,
                border = BorderStroke(
                    width = if (equipped) 2.dp else 1.dp,
                    brush = if (equipped) {
                        Brush.linearGradient(listOf(ToxicGreen, SpectralTeal))
                    } else {
                        Brush.linearGradient(listOf(rarityColor.copy(alpha = 0.72f), DreadBorder))
                    }
                ),
                modifier = Modifier.fillMaxWidth().testTag("skin_card_${skin.id}")
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                        SkinPortrait(
                            skin = skin,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = DreadVoid.copy(alpha = 0.85f),
                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                        ) {
                            Text(
                                text = skin.rarity.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = rarityColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (lockedOwner) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Owner exclusive",
                                tint = OwnerPurple,
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(20.dp)
                            )
                        }
                    }

                    Column {
                        Text(skin.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BoneWhite)
                        Text(skin.title, style = MaterialTheme.typography.labelSmall, color = FogAsh)
                    }

                    when {
                        equipped -> OutlinedButton(
                            onClick = {},
                            border = BorderStroke(1.dp, ToxicGreen),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("EQUIPPED", color = ToxicGreen, style = MaterialTheme.typography.labelLarge)
                        }
                        owned -> Button(
                            onClick = { onBuyOrEquipSkin(skin) },
                            colors = ButtonDefaults.buttonColors(containerColor = SpectralTeal),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("equip_skin_${skin.id}")
                        ) {
                            Text("EQUIP", color = DreadVoid, style = MaterialTheme.typography.labelLarge)
                        }
                        lockedOwner -> OutlinedButton(
                            onClick = { onBuyOrEquipSkin(skin) },
                            border = BorderStroke(1.dp, OwnerPurple.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("OWNER ONLY", color = OwnerPurple, style = MaterialTheme.typography.labelMedium)
                        }
                        else -> Button(
                            onClick = { onBuyOrEquipSkin(skin) },
                            enabled = profile.coins >= skin.price,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrassGold,
                                disabledContainerColor = DreadSurfaceElevated
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("buy_skin_${skin.id}")
                        ) {
                            Text(
                                text = "BUY • ${skin.price}",
                                color = if (profile.coins >= skin.price) DreadVoid else FogAsh,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

fun itemIcon(item: ItemType): ImageVector = when (item) {
    ItemType.BATTERY -> Icons.Rounded.BatteryChargingFull
    ItemType.MEDKIT -> Icons.Rounded.MedicalServices
    ItemType.FLARE -> Icons.Rounded.Flare
    ItemType.ADRENALINE -> Icons.Rounded.Bolt
    ItemType.EMF_TRACKER -> Icons.Rounded.Radar
    ItemType.DECOY_RADIO -> Icons.Rounded.Radio
}

fun itemAccent(item: ItemType): Color = when (item) {
    ItemType.BATTERY -> SpectralTeal
    ItemType.MEDKIT -> ToxicGreen
    ItemType.FLARE -> BloodCrimson
    ItemType.ADRENALINE -> BrassGold
    ItemType.EMF_TRACKER -> SpectralTeal
    ItemType.DECOY_RADIO -> BrassGold
}
