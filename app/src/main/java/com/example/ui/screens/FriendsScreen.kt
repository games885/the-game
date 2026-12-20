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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CloudRoomInvite
import com.example.data.FriendItem
import com.example.data.GameCatalog
import com.example.data.OwnerConfig
import com.example.data.PlayerProfile
import com.example.ui.components.EmberMistOverlay
import com.example.ui.components.HorrorSectionHeader
import com.example.ui.components.OfflineModeBanner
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
import com.example.ui.theme.OwnerPurpleContainer
import com.example.ui.theme.SpectralTeal
import com.example.ui.theme.ToxicGreen

@Composable
fun FriendsScreen(
    profile: PlayerProfile,
    ownerConfig: OwnerConfig,
    friends: List<FriendItem>,
    incomingInvites: List<CloudRoomInvite>,
    onAddFriend: (String) -> Unit,
    onAcceptFriend: (FriendItem) -> Unit,
    onRemoveFriend: (FriendItem) -> Unit,
    onInviteToSquad: (FriendItem) -> Unit,
    onAcceptRoomInvite: (CloudRoomInvite) -> Unit,
    onDeclineRoomInvite: (CloudRoomInvite) -> Unit,
    onGrantOwner: (FriendItem) -> Unit,
    onRevokeOwner: (FriendItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var addQuery by remember { mutableStateOf("") }
    val pending = friends.filter { it.status == "PENDING" }
    val accepted = friends.filter { it.status == "ACCEPTED" }

    Box(modifier = modifier.fillMaxSize().background(DreadVoid)) {
        EmberMistOverlay(emberCount = 14, tint = SpectralTeal.copy(alpha = 0.7f))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text("FRIENDS & INVITES", style = MaterialTheme.typography.headlineLarge, color = BoneWhite)
                    Text("Synced live across devices via Friend Codes", style = MaterialTheme.typography.bodyMedium, color = FogAsh)
                }
            }

            // Your Friend Code Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DreadSurface.copy(alpha = 0.94f),
                    border = BorderStroke(
                        1.5.dp,
                        Brush.horizontalGradient(listOf(SpectralTeal.copy(alpha = 0.8f), BrassGold.copy(alpha = 0.7f)))
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("SHARE YOUR FRIEND CODE", style = MaterialTheme.typography.labelSmall, color = FogAsh)
                            Text(
                                text = profile.friendCode,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = SpectralTeal
                            )
                            Text(profile.displayName, style = MaterialTheme.typography.labelSmall, color = BrassGold)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DreadSurfaceElevated,
                            border = BorderStroke(1.dp, DreadBorder)
                        ) {
                            Text(
                                text = "${accepted.size} ONLINE",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ToxicGreen,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Real-Time Incoming Room Invites
            if (incomingInvites.isNotEmpty()) {
                item {
                    HorrorSectionHeader(label = "Live Room Invites (${incomingInvites.size})", accent = BloodCrimsonBright)
                }
                items(incomingInvites, key = { "inv_${it.id}" }) { inv ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF210A10),
                        border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(BloodCrimsonBright, BrassGold))),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${inv.senderName} invited you!", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BoneWhite)
                                Text("Room ${inv.roomCode} • ${inv.levelName}", style = MaterialTheme.typography.labelSmall, color = BrassGold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { onAcceptRoomInvite(inv) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SpectralTeal),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("JOIN", color = DreadVoid, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                }
                                IconButton(
                                    onClick = { onDeclineRoomInvite(inv) },
                                    modifier = Modifier.background(DreadSurfaceElevated, CircleShape)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Decline invite", tint = FogAsh)
                                }
                            }
                        }
                    }
                }
            }

            // Add Friend by Friend Code
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DreadSurface,
                    border = BorderStroke(1.dp, DreadBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorrorSectionHeader(label = "Add Friend by Code", accent = BrassGold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = addQuery,
                                onValueChange = { addQuery = it.uppercase().take(16) },
                                singleLine = true,
                                placeholder = { Text("Enter Friend Code (e.g. DH-8421)", color = FogAsh) },
                                modifier = Modifier.weight(1f).testTag("friend_add_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrassGold,
                                    unfocusedBorderColor = DreadBorder,
                                    focusedTextColor = BoneWhite,
                                    unfocusedTextColor = BoneWhite
                                )
                            )
                            Button(
                                onClick = {
                                    if (addQuery.isNotBlank()) {
                                        onAddFriend(addQuery)
                                        addQuery = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BrassGold),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(52.dp).testTag("friend_add_btn")
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = "Send friend request", tint = DreadVoid)
                            }
                        }
                    }
                }
            }

            item {
                OfflineModeBanner()
            }

            if (pending.isNotEmpty()) {
                item {
                    HorrorSectionHeader(label = "Friend Requests (${pending.size})", accent = BrassGold)
                }
                items(pending, key = { "p_${it.cloudDocId}" }) { friend ->
                    FriendCard(
                        friend = friend,
                        ownerUnlocked = ownerConfig.isUnlocked,
                        onAccept = if (friend.incomingRequest) { { onAcceptFriend(friend) } } else null,
                        onRemove = { onRemoveFriend(friend) },
                        onInvite = {},
                        onGrantOwner = { onGrantOwner(friend) },
                        onRevokeOwner = { onRevokeOwner(friend) }
                    )
                }
            }

            item {
                HorrorSectionHeader(label = "Friends Roster (${accepted.size})", accent = SpectralTeal)
            }
            if (accepted.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DreadSurface,
                        border = BorderStroke(1.dp, DreadBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Share your code (${profile.friendCode}) with friends, or enter their DH-Code above to send a real-time friend request!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FogAsh,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(accepted, key = { "a_${it.cloudDocId}" }) { friend ->
                    FriendCard(
                        friend = friend,
                        ownerUnlocked = ownerConfig.isUnlocked,
                        onAccept = null,
                        onRemove = { onRemoveFriend(friend) },
                        onInvite = { onInviteToSquad(friend) },
                        onGrantOwner = { onGrantOwner(friend) },
                        onRevokeOwner = { onRevokeOwner(friend) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FriendCard(
    friend: FriendItem,
    ownerUnlocked: Boolean,
    onAccept: (() -> Unit)?,
    onRemove: () -> Unit,
    onInvite: () -> Unit,
    onGrantOwner: () -> Unit,
    onRevokeOwner: () -> Unit
) {
    val skin = GameCatalog.skinById(friend.skinId)
    val presenceColor = when {
        friend.status == "PENDING" -> BrassGold
        friend.presence == "ONLINE" -> ToxicGreen
        else -> FogAsh
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DreadSurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (friend.hasOwnerAccess) {
                Brush.linearGradient(listOf(OwnerPurple, DreadBorder))
            } else {
                Brush.linearGradient(listOf(presenceColor.copy(alpha = 0.45f), DreadBorder))
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box {
                    SkinPortrait(
                        skin = skin,
                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(presenceColor)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(friend.friendName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BoneWhite)
                        if (friend.hasOwnerAccess) {
                            Surface(shape = RoundedCornerShape(6.dp), color = OwnerPurpleContainer) {
                                Text("OWNER", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OwnerPurple, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                    Text(
                        text = "${friend.friendCode} • ${if (friend.status == "PENDING") (if (friend.incomingRequest) "INCOMING REQUEST" else "PENDING SENT") else friend.presence}",
                        style = MaterialTheme.typography.labelSmall,
                        color = presenceColor
                    )
                }
                IconButton(onClick = onRemove, modifier = Modifier.testTag("remove_friend_${friend.friendCode}")) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove friend", tint = BloodCrimsonBright)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onAccept != null) {
                    Button(
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = ToxicGreen),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = DreadVoid, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ACCEPT", color = DreadVoid, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                } else if (friend.status == "ACCEPTED") {
                    OutlinedButton(
                        onClick = onInvite,
                        border = BorderStroke(1.dp, SpectralTeal.copy(alpha = 0.7f)),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = SpectralTeal, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("INVITE", color = SpectralTeal, style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (ownerUnlocked && friend.status == "ACCEPTED") {
                    if (friend.hasOwnerAccess) {
                        OutlinedButton(
                            onClick = onRevokeOwner,
                            border = BorderStroke(1.dp, BloodCrimson.copy(alpha = 0.7f)),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = BloodCrimsonBright, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("REVOKE OWNER", color = BloodCrimsonBright, style = MaterialTheme.typography.labelSmall)
                        }
                    } else {
                        Button(
                            onClick = onGrantOwner,
                            colors = ButtonDefaults.buttonColors(containerColor = OwnerPurple),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = DreadVoid, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("GIVE OWNER", color = DreadVoid, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }
}
