package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudFriendCodeCard(
    @DocumentId val code: String = "",
    val userId: String = "",
    val displayName: String = "Survivor",
    val friendCode: String = "",
    val skinId: String = "drifter",
    val presence: String = "ONLINE",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudOwnerGrant(
    @DocumentId val id: String = "",
    val targetUid: String = "",
    val displayName: String = "Survivor",
    val friendCode: String = "",
    val grantedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudFriendship(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val requesterUid: String = "",
    val recipientUid: String = "",
    val requesterName: String = "",
    val requesterCode: String = "",
    val requesterSkinId: String = "drifter",
    val recipientName: String = "",
    val recipientCode: String = "",
    val recipientSkinId: String = "drifter",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudRoomInvite(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "Survivor",
    val recipientUid: String = "",
    val roomCode: String = "",
    val levelId: String = "sector_1",
    val levelName: String = "Blackwood Asylum",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class RoomPlayerState(
    val uid: String = "",
    val displayName: String = "Survivor",
    val skinId: String = "drifter",
    val role: String = "SURVIVOR", // SURVIVOR | MONSTER
    val ready: Boolean = false,
    val x: Float = 160f,
    val y: Float = 160f,
    val angle: Float = 0f,
    val hp: Float = 100f,
    val flashlightOn: Boolean = true,
    val speaking: Boolean = false,
    val eliminated: Boolean = false
)

data class RoomChatEntry(
    val id: String = "",
    val senderUid: String = "",
    val senderName: String = "Survivor",
    val text: String = "",
    val channel: String = "SQUAD",
    val ownerBadge: Boolean = false,
    val timestampLabel: String = "Now"
)

data class LiveMultiplayerRoom(
    val roomCode: String = "",
    val hostUid: String = "",
    val levelId: String = "sector_1",
    val status: String = "LOBBY", // LOBBY | IN_GAME | ENDED
    val memberUids: List<String> = emptyList(),
    val players: Map<String, RoomPlayerState> = emptyMap(),
    val recentMessages: List<RoomChatEntry> = emptyList(),
    val monsterUid: String = "",
    val monsterArchetypeId: String = "hollow_nurse",
    val ownerBroadcast: String = "",
    val monsterSpeedMult: Float = 1.0f,
    val monstersFrozen: Boolean = false,
    val monstersEnraged: Boolean = false
)

fun parseRoomPlayerMap(uid: String, raw: Any?): RoomPlayerState? {
    val map = raw as? Map<*, *> ?: return null
    return RoomPlayerState(
        uid = uid,
        displayName = (map["displayName"] as? String)?.take(32) ?: "Survivor",
        skinId = (map["skinId"] as? String) ?: "drifter",
        role = (map["role"] as? String) ?: "SURVIVOR",
        ready = (map["ready"] as? Boolean) ?: false,
        x = (map["x"] as? Number)?.toFloat() ?: 160f,
        y = (map["y"] as? Number)?.toFloat() ?: 160f,
        angle = (map["angle"] as? Number)?.toFloat() ?: 0f,
        hp = (map["hp"] as? Number)?.toFloat() ?: 100f,
        flashlightOn = (map["flashlightOn"] as? Boolean) ?: true,
        speaking = (map["speaking"] as? Boolean) ?: false,
        eliminated = (map["eliminated"] as? Boolean) ?: false
    )
}

fun RoomPlayerState.toFirestoreMap(): Map<String, Any> = mapOf(
    "displayName" to displayName.take(32).ifBlank { "Survivor" },
    "skinId" to skinId.take(40).ifBlank { "drifter" },
    "role" to if (role == "MONSTER") "MONSTER" else "SURVIVOR",
    "ready" to ready,
    "x" to x.toDouble(),
    "y" to y.toDouble(),
    "angle" to angle.toDouble(),
    "hp" to hp.toDouble(),
    "flashlightOn" to flashlightOn,
    "speaking" to speaking,
    "eliminated" to eliminated
)

fun parseRoomChatEntry(raw: Any?): RoomChatEntry? {
    val map = raw as? Map<*, *> ?: return null
    return RoomChatEntry(
        id = (map["id"] as? String) ?: "",
        senderUid = (map["senderUid"] as? String) ?: "",
        senderName = (map["senderName"] as? String) ?: "Survivor",
        text = (map["text"] as? String) ?: "",
        channel = (map["channel"] as? String) ?: "SQUAD",
        ownerBadge = (map["ownerBadge"] as? Boolean) ?: false,
        timestampLabel = (map["timestampLabel"] as? String) ?: "Now"
    )
}

fun RoomChatEntry.toFirestoreMap(): Map<String, Any> = mapOf(
    "id" to id,
    "senderUid" to senderUid,
    "senderName" to senderName.take(32),
    "text" to text.take(180),
    "channel" to channel,
    "ownerBadge" to ownerBadge,
    "timestampLabel" to timestampLabel
)
