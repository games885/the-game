package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class CloudMultiplayerRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")
    }

    fun currentUid(): String? = auth.currentUser?.uid
    fun currentEmail(): String? = auth.currentUser?.email
    fun isEmailVerified(): Boolean = auth.currentUser?.isEmailVerified == true
    fun isRootOwner(): Boolean =
        currentEmail().equals(GameCatalog.OWNER_EMAIL, ignoreCase = true) && isEmailVerified()

    private fun pairId(a: String, b: String): String =
        if (a < b) "${a}_${b}" else "${b}_${a}"

    private fun nowTimeLabel(): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Date())

    private fun generateFriendCodeFromUid(uid: String): String {
        val clean = uid.uppercase(Locale.US).filter { it.isLetterOrDigit() }
        val suffix = (clean.hashCode().let { kotlin.math.abs(it) } % 9000 + 1000).toString()
        return "DH-$suffix"
    }

    // --- 1. Profile & Friend Code Sync ---

    suspend fun syncUserProfileAndFriendCode(
        displayName: String,
        skinId: String,
        coins: Int,
        quickItemId: String,
        unlockedLevels: Set<String>,
        ownedSkins: Set<String>,
        inventory: Map<String, Int>,
        totalEscapes: Int,
        totalMatches: Int,
        totalKillsAsMonster: Int,
        totalCoinsEarned: Int,
        presence: String = "ONLINE"
    ): Result<String> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid)
        val safeName = displayName.trim().ifBlank {
            auth.currentUser?.displayName?.take(24) ?: "Survivor"
        }.take(32)
        val safeCode = generateFriendCodeFromUid(uid)

        return try {
            val snap = docRef.get().await()
            val existingCode = snap.getString("friendCode")?.takeIf { it.length in 4..16 } ?: safeCode
            if (!snap.exists()) {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "friendCode" to existingCode,
                    "coins" to coins.coerceIn(0, 9_999_999),
                    "equippedSkinId" to skinId.take(40),
                    "quickItemId" to quickItemId.take(40),
                    "totalEscapes" to totalEscapes.coerceAtLeast(0),
                    "totalMatches" to totalMatches.coerceAtLeast(0),
                    "totalKillsAsMonster" to totalKillsAsMonster.coerceAtLeast(0),
                    "totalCoinsEarned" to totalCoinsEarned.coerceAtLeast(0),
                    "unlockedLevelIds" to unlockedLevels.take(10),
                    "ownedSkinIds" to ownedSkins.take(20),
                    "inventory" to inventory.entries.take(20).associate { it.key to it.value.coerceAtLeast(0) },
                    "soundEnabled" to true,
                    "hapticsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                auth.currentUser?.email?.take(160)?.let { createPayload["email"] = it }
                docRef.set(createPayload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "coins" to coins.coerceIn(0, 9_999_999),
                        "equippedSkinId" to skinId.take(40),
                        "quickItemId" to quickItemId.take(40),
                        "totalEscapes" to totalEscapes.coerceAtLeast(0),
                        "totalMatches" to totalMatches.coerceAtLeast(0),
                        "totalKillsAsMonster" to totalKillsAsMonster.coerceAtLeast(0),
                        "totalCoinsEarned" to totalCoinsEarned.coerceAtLeast(0),
                        "unlockedLevelIds" to unlockedLevels.take(10),
                        "ownedSkinIds" to ownedSkins.take(20),
                        "inventory" to inventory.entries.take(20).associate { it.key to it.value.coerceAtLeast(0) },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Upsert public non-PII friend code lookup card
            val codeRef = db.collection("friendCodes").document(existingCode)
            val codeSnap = codeRef.get().await()
            if (!codeSnap.exists()) {
                codeRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "friendCode" to existingCode,
                        "skinId" to skinId.take(40),
                        "presence" to if (presence in listOf("ONLINE", "IN SECTOR", "OFFLINE")) presence else "ONLINE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (codeSnap.getString("userId") == uid) {
                codeRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "skinId" to skinId.take(40),
                        "presence" to if (presence in listOf("ONLINE", "IN SECTOR", "OFFLINE")) presence else "ONLINE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(existingCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updatePresence(friendCode: String, displayName: String, skinId: String, presence: String): Result<Unit> {
        val code = friendCode.trim().uppercase(Locale.US)
        if (code.length !in 4..16 || currentUid() == null) return Result.success(Unit)
        val path = "friendCodes/$code"
        return try {
            db.document(path).update(
                mapOf(
                    "displayName" to displayName.take(32).ifBlank { "Survivor" },
                    "skinId" to skinId.take(40).ifBlank { "drifter" },
                    "presence" to if (presence in listOf("ONLINE", "IN SECTOR", "OFFLINE")) presence else "ONLINE",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- 2. Cloud Owner Grants ---

    fun observeMyOwnerGrant(): Flow<Boolean> = flow {
        val uid = currentUid() ?: run {
            emit(false)
            return@flow
        }
        if (isRootOwner()) {
            emit(true)
            return@flow
        }
        val path = "ownerGrants/$uid"
        emitAll(
            db.collection("ownerGrants").document(uid)
                .snapshots()
                .map { snap -> snap.exists() }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    emit(false)
                }
        )
    }

    fun observeAllOwnerGrants(): Flow<List<CloudOwnerGrant>> = flow {
        val uid = currentUid() ?: return@flow
        val path = "ownerGrants"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudOwnerGrant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun grantOwnerByFriendCode(friendCodeInput: String): Result<String> {
        val myUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val clean = friendCodeInput.trim().uppercase(Locale.US)
        if (clean.length !in 4..16) {
            return Result.failure(IllegalArgumentException("Enter a valid friend code (e.g. DH-8421)"))
        }
        return try {
            val card = db.collection("friendCodes").document(clean).get().await()
            if (!card.exists()) {
                return Result.failure(IllegalArgumentException("No player found with code $clean"))
            }
            val targetUid = card.getString("userId")
                ?: return Result.failure(IllegalStateException("Invalid friend code record"))
            val name = card.getString("displayName") ?: "Survivor"
            db.collection("ownerGrants").document(targetUid).set(
                mapOf(
                    "targetUid" to targetUid,
                    "displayName" to name.take(32),
                    "friendCode" to clean,
                    "grantedByUid" to myUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("$name ($clean) now has Owner Panel access!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "ownerGrants")
            Result.failure(e)
        }
    }

    suspend fun grantOwnerDirect(targetUid: String, displayName: String, friendCode: String): Result<String> {
        val myUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "ownerGrants/$targetUid"
        return try {
            db.document(path).set(
                mapOf(
                    "targetUid" to targetUid,
                    "displayName" to displayName.take(32).ifBlank { "Survivor" },
                    "friendCode" to friendCode.take(16).ifBlank { "DH-0000" },
                    "grantedByUid" to myUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("Granted Owner Panel access to $displayName!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeOwnerGrant(targetUid: String): Result<Unit> {
        val path = "ownerGrants/$targetUid"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 3. Real-Time Cloud Friends List ---

    fun observeFriendships(): Flow<List<CloudFriendship>> = flow {
        val uid = currentUid() ?: return@flow
        val path = "friendships"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudFriendship::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun sendFriendRequestByCode(
        targetCodeInput: String,
        myDisplayName: String,
        myFriendCode: String,
        mySkinId: String
    ): Result<String> {
        val myUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanCode = targetCodeInput.trim().uppercase(Locale.US)
        if (!cleanCode.matches(Regex("^[A-Za-z0-9_\\-]{4,16}$"))) {
            return Result.failure(IllegalArgumentException("Enter a friend code like DH-8421"))
        }
        return try {
            val cardSnap = db.collection("friendCodes").document(cleanCode).get().await()
            if (!cardSnap.exists()) {
                return Result.failure(IllegalArgumentException("No player found with code $cleanCode. Make sure they signed in at least once!"))
            }
            val targetUid = cardSnap.getString("userId")
                ?: return Result.failure(IllegalStateException("Invalid friend card"))
            if (targetUid == myUid) {
                return Result.failure(IllegalArgumentException("You can't add yourself."))
            }
            val targetName = (cardSnap.getString("displayName") ?: "Survivor").take(32)
            val targetSkin = (cardSnap.getString("skinId") ?: "drifter").take(40)
            val id = pairId(myUid, targetUid)
            val docRef = db.collection("friendships").document(id)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val st = existing.getString("status")
                return Result.success(if (st == "ACCEPTED") "$targetName is already your friend." else "Friend request already pending with $targetName.")
            }
            docRef.set(
                mapOf(
                    "memberUids" to listOf(myUid, targetUid).sorted(),
                    "requesterUid" to myUid,
                    "recipientUid" to targetUid,
                    "requesterName" to myDisplayName.take(32).ifBlank { "Survivor" },
                    "requesterCode" to myFriendCode.take(16).ifBlank { "DH-0000" },
                    "requesterSkinId" to mySkinId.take(40),
                    "recipientName" to targetName,
                    "recipientCode" to cleanCode,
                    "recipientSkinId" to targetSkin,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("Friend request sent to $targetName!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friendships")
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(friendshipDocId: String): Result<Unit> {
        val path = "friendships/$friendshipDocId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "status" to "ACCEPTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFriendship(friendshipDocId: String): Result<Unit> {
        val path = "friendships/$friendshipDocId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 4. Real-Time Squad Invites ---

    fun observeIncomingInvites(): Flow<List<CloudRoomInvite>> = flow {
        val uid = currentUid() ?: return@flow
        val path = "roomInvites"
        emitAll(
            db.collection(path)
                .whereEqualTo("recipientUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudRoomInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "PENDING" }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun sendRoomInvite(
        recipientUid: String,
        myDisplayName: String,
        roomCode: String,
        levelId: String,
        levelName: String
    ): Result<Unit> {
        val myUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val inviteId = "inv_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "roomInvites/$inviteId"
        return try {
            db.document(path).set(
                mapOf(
                    "senderUid" to myUid,
                    "senderName" to myDisplayName.take(32).ifBlank { "Survivor" },
                    "recipientUid" to recipientUid,
                    "roomCode" to roomCode.trim().uppercase(Locale.US).take(12),
                    "levelId" to levelId.take(32),
                    "levelName" to levelName.take(48),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToInvite(inviteId: String, accepted: Boolean): Result<Unit> {
        val path = "roomInvites/$inviteId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "status" to if (accepted) "ACCEPTED" else "DECLINED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- 5. Real-Time Online Multiplayer Rooms ---

    suspend fun createOrHostRoom(
        roomCodeInput: String,
        levelId: String,
        myDisplayName: String,
        mySkinId: String
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val code = roomCodeInput.trim().uppercase(Locale.US)
        if (!code.matches(Regex("^[A-Z0-9]{4,12}$"))) {
            return Result.failure(IllegalArgumentException("Room code must be 4-12 letters/numbers"))
        }
        val path = "rooms/$code"
        return try {
            val myState = RoomPlayerState(
                uid = uid,
                displayName = myDisplayName.take(32),
                skinId = mySkinId,
                role = "SURVIVOR",
                ready = true
            )
            db.document(path).set(
                mapOf(
                    "roomCode" to code,
                    "hostUid" to uid,
                    "levelId" to levelId.take(32),
                    "status" to "LOBBY",
                    "memberUids" to listOf(uid),
                    "memberStates" to mapOf(uid to myState.toFirestoreMap()),
                    "recentMessages" to listOf(
                        RoomChatEntry(
                            id = UUID.randomUUID().toString().take(8),
                            senderUid = uid,
                            senderName = "COMMS",
                            text = "Online room $code opened. Share the code or invite friends!",
                            channel = "SYSTEM",
                            ownerBadge = false,
                            timestampLabel = nowTimeLabel()
                        ).toFirestoreMap()
                    ),
                    "monsterUid" to "",
                    "monsterArchetypeId" to "hollow_nurse",
                    "ownerBroadcast" to "",
                    "monsterSpeedMult" to 1.0,
                    "monstersFrozen" to false,
                    "monstersEnraged" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(
        roomCodeInput: String,
        myDisplayName: String,
        mySkinId: String
    ): Result<LiveMultiplayerRoom> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val code = roomCodeInput.trim().uppercase(Locale.US)
        if (!code.matches(Regex("^[A-Z0-9]{4,12}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid room code (4-12 letters/numbers)"))
        }
        val docRef = db.collection("rooms").document(code)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Room $code not found."))
            }
            val status = snap.getString("status") ?: "LOBBY"
            if (status == "ENDED") {
                return Result.failure(IllegalStateException("Room $code has already ended."))
            }
            val members = (snap.get("memberUids") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            if (!members.contains(uid)) {
                if (members.size >= 6) {
                    return Result.failure(IllegalStateException("Room $code is full (6/6 players)."))
                }
                val newMembers = members + uid
                val myState = RoomPlayerState(
                    uid = uid,
                    displayName = myDisplayName.take(32),
                    skinId = mySkinId,
                    role = "SURVIVOR",
                    ready = true
                )
                docRef.update(
                    mapOf(
                        "memberUids" to newMembers,
                        "memberStates.$uid" to myState.toFirestoreMap(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val refreshed = docRef.get().await()
            val room = parseRoomSnapshot(refreshed)
                ?: return Result.failure(IllegalStateException("Failed to read room $code"))
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomCode: String): Result<Unit> {
        val uid = currentUid() ?: return Result.success(Unit)
        val code = roomCode.trim().uppercase(Locale.US)
        val docRef = db.collection("rooms").document(code)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val members = (snap.get("memberUids") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            if (members.contains(uid)) {
                val updated = members.filter { it != uid }
                docRef.update(
                    mapOf(
                        "memberUids" to updated,
                        "memberStates.$uid" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeRoom(roomCode: String): Flow<LiveMultiplayerRoom?> = flow {
        val uid = currentUid() ?: return@flow
        val code = roomCode.trim().uppercase(Locale.US)
        if (code.isBlank()) return@flow
        val path = "rooms/$code"
        emitAll(
            db.document(path)
                .snapshots()
                .map { snap -> if (snap.exists()) parseRoomSnapshot(snap) else null }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun updateMyRoomState(roomCode: String, state: RoomPlayerState): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "rooms/${roomCode.trim().uppercase(Locale.US)}"
        return try {
            db.document(path).update(
                mapOf(
                    "memberStates.$uid" to state.toFirestoreMap(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendRoomChatMessage(
        roomCode: String,
        senderName: String,
        text: String,
        isOwner: Boolean,
        channel: String = "SQUAD"
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanText = text.trim().take(180)
        if (cleanText.isBlank()) return Result.success(Unit)
        val docRef = db.collection("rooms").document(roomCode.trim().uppercase(Locale.US))
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.failure(IllegalStateException("Room closed"))
            val rawMsgs = (snap.get("recentMessages") as? List<*>) ?: emptyList<Any>()
            val existing = rawMsgs.mapNotNull { parseRoomChatEntry(it) }
            val next = (existing + RoomChatEntry(
                id = UUID.randomUUID().toString().take(8),
                senderUid = uid,
                senderName = senderName.take(32),
                text = cleanText,
                channel = channel,
                ownerBadge = isOwner,
                timestampLabel = nowTimeLabel()
            )).takeLast(25)
            docRef.update(
                mapOf(
                    "recentMessages" to next.map { it.toFirestoreMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomHostSettings(
        roomCode: String,
        levelId: String? = null,
        status: String? = null,
        monsterUid: String? = null,
        monsterArchetypeId: String? = null,
        ownerBroadcast: String? = null,
        monsterSpeedMult: Float? = null,
        monstersFrozen: Boolean? = null,
        monstersEnraged: Boolean? = null
    ): Result<Unit> {
        val path = "rooms/${roomCode.trim().uppercase(Locale.US)}"
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (levelId != null) updates["levelId"] = levelId.take(32)
        if (status != null) updates["status"] = status
        if (monsterUid != null) updates["monsterUid"] = monsterUid.take(128)
        if (monsterArchetypeId != null) updates["monsterArchetypeId"] = monsterArchetypeId.take(40)
        if (ownerBroadcast != null) updates["ownerBroadcast"] = ownerBroadcast.take(200)
        if (monsterSpeedMult != null) updates["monsterSpeedMult"] = monsterSpeedMult.coerceIn(0.5f, 3.0f).toDouble()
        if (monstersFrozen != null) updates["monstersFrozen"] = monstersFrozen
        if (monstersEnraged != null) updates["monstersEnraged"] = monstersEnraged
        return try {
            requireUserId()
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun parseRoomSnapshot(snap: DocumentSnapshot): LiveMultiplayerRoom? {
        val rawMembers = (snap.get("memberUids") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val rawStates = (snap.get("memberStates") as? Map<*, *>) ?: emptyMap<String, Any>()
        val players = rawStates.entries.mapNotNull { (k, v) ->
            val uid = k as? String ?: return@mapNotNull null
            parseRoomPlayerMap(uid, v)?.let { uid to it }
        }.toMap()
        val rawMsgs = (snap.get("recentMessages") as? List<*>) ?: emptyList<Any>()
        val msgs = rawMsgs.mapNotNull { parseRoomChatEntry(it) }
        return LiveMultiplayerRoom(
            roomCode = snap.getString("roomCode") ?: snap.id,
            hostUid = snap.getString("hostUid") ?: "",
            levelId = snap.getString("levelId") ?: "sector_1",
            status = snap.getString("status") ?: "LOBBY",
            memberUids = rawMembers,
            players = players,
            recentMessages = msgs,
            monsterUid = snap.getString("monsterUid") ?: "",
            monsterArchetypeId = snap.getString("monsterArchetypeId") ?: "hollow_nurse",
            ownerBroadcast = snap.getString("ownerBroadcast") ?: "",
            monsterSpeedMult = (snap.get("monsterSpeedMult") as? Number)?.toFloat() ?: 1.0f,
            monstersFrozen = snap.getBoolean("monstersFrozen") ?: false,
            monstersEnraged = snap.getBoolean("monstersEnraged") ?: false
        )
    }
}
