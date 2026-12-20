package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.HorrorAudioEngine
import com.example.audio.MicVoiceMonitor
import com.example.data.AppScreen
import com.example.data.ChatChannel
import com.example.data.CloudFriendship
import com.example.data.CloudMultiplayerRepository
import com.example.data.CloudOwnerGrant
import com.example.data.CloudRoomInvite
import com.example.data.DreadHavenDatabase
import com.example.data.FriendItem
import com.example.data.GameCatalog
import com.example.data.GamePhase
import com.example.data.GameRepository
import com.example.data.ItemType
import com.example.data.LevelDef
import com.example.data.LiveGameState
import com.example.data.LiveMultiplayerRoom
import com.example.data.LoadoutTab
import com.example.data.MatchRecordEntity
import com.example.data.MatchResult
import com.example.data.MonsterArchetype
import com.example.data.OwnerConfig
import com.example.data.PlayRole
import com.example.data.PlayerProfile
import com.example.data.RoomPlayerState
import com.example.data.SkinDef
import com.example.data.SquadMember
import com.example.data.UiChatMessage
import com.example.data.UserAccount
import com.example.data.signOutFromFirebase
import com.example.game.GameSimulation
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

class MainViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val db = DreadHavenDatabase.getInstance(application)
    private val repository = GameRepository(db)
    val cloudRepo = CloudMultiplayerRepository(application)
    val audioEngine = HorrorAudioEngine()
    val micMonitor = MicVoiceMonitor(application)

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _selectedLoadoutTab = MutableStateFlow(LoadoutTab.INVENTORY)
    val selectedLoadoutTab: StateFlow<LoadoutTab> = _selectedLoadoutTab.asStateFlow()

    private val _selectedLevelId = MutableStateFlow(GameCatalog.levels.first().id)
    val selectedLevelId: StateFlow<String> = _selectedLevelId.asStateFlow()

    private val _roomCode = MutableStateFlow(generateRoomCode())
    val roomCode: StateFlow<String> = _roomCode.asStateFlow()

    private val _squadBotsEnabled = MutableStateFlow(true)
    val squadBotsEnabled: StateFlow<Boolean> = _squadBotsEnabled.asStateFlow()

    private val _localPlayerReady = MutableStateFlow(true)
    val localPlayerReady: StateFlow<Boolean> = _localPlayerReady.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _ownerAnnouncement = MutableStateFlow<String?>(null)
    val ownerAnnouncement: StateFlow<String?> = _ownerAnnouncement.asStateFlow()

    // Cloud Real-Time State
    private val _cloudFriendCode = MutableStateFlow("")
    private val _cloudHasOwnerGrant = MutableStateFlow(false)
    private val _cloudOwnerGrants = MutableStateFlow<List<CloudOwnerGrant>>(emptyList())
    private val _cloudFriendships = MutableStateFlow<List<CloudFriendship>>(emptyList())
    private val _incomingInvites = MutableStateFlow<List<CloudRoomInvite>>(emptyList())
    val incomingInvites: StateFlow<List<CloudRoomInvite>> = _incomingInvites.asStateFlow()

    private val _activeRoom = MutableStateFlow<LiveMultiplayerRoom?>(null)
    val activeRoom: StateFlow<LiveMultiplayerRoom?> = _activeRoom.asStateFlow()

    private var cloudListenersJob: Job? = null
    private var roomListenerJob: Job? = null
    private var ownerGrantsListenerJob: Job? = null
    private var syncThrottleAccum = 0f

    val registeredAccounts: StateFlow<List<UserAccount>> = _cloudOwnerGrants.combine(
        _cloudFriendships
    ) { grants, friendships ->
        val grantSet = grants.map { it.targetUid }.toSet()
        val myUid = cloudRepo.currentUid() ?: ""
        val seen = mutableSetOf<String>()
        val result = mutableListOf<UserAccount>()
        friendships.forEach { f ->
            val otherUid = if (f.requesterUid == myUid) f.recipientUid else f.requesterUid
            val otherName = if (f.requesterUid == myUid) f.recipientName else f.requesterName
            val otherCode = if (f.requesterUid == myUid) f.recipientCode else f.requesterCode
            val otherSkin = if (f.requesterUid == myUid) f.recipientSkinId else f.requesterSkinId
            if (otherUid.isNotBlank() && seen.add(otherUid)) {
                result.add(
                    UserAccount(
                        email = otherCode,
                        displayName = otherName,
                        friendCode = otherCode,
                        isRootOwner = false,
                        hasOwnerAccess = grantSet.contains(otherUid),
                        skinId = otherSkin
                    )
                )
            }
        }
        grants.forEach { g ->
            if (seen.add(g.targetUid)) {
                result.add(
                    UserAccount(
                        email = g.friendCode,
                        displayName = g.displayName,
                        friendCode = g.friendCode,
                        isRootOwner = false,
                        hasOwnerAccess = true
                    )
                )
            }
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val profile: StateFlow<PlayerProfile> = combine(
        repository.profileFlow,
        _cloudFriendCode
    ) { p, code ->
        if (code.isNotBlank()) p.copy(friendCode = code) else p
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfile())

    val friends: StateFlow<List<FriendItem>> = combine(
        _cloudFriendships,
        _cloudOwnerGrants
    ) { list, grants ->
        val myUid = cloudRepo.currentUid() ?: ""
        val grantedUids = grants.map { it.targetUid }.toSet()
        list.mapIndexed { idx, f ->
            val isOutgoing = f.requesterUid == myUid
            val otherUid = if (isOutgoing) f.recipientUid else f.requesterUid
            val otherName = if (isOutgoing) f.recipientName else f.requesterName
            val otherCode = if (isOutgoing) f.recipientCode else f.requesterCode
            val otherSkin = if (isOutgoing) f.recipientSkinId else f.requesterSkinId
            FriendItem(
                id = (f.id.hashCode().toLong() and 0x7FFFFFFFL) + idx,
                ownerEmail = myUid,
                friendEmail = otherCode,
                friendName = otherName,
                friendCode = otherCode,
                skinId = otherSkin,
                status = f.status,
                presence = if (f.status == "ACCEPTED") "ONLINE" else "OFFLINE",
                hasOwnerAccess = grantedUids.contains(otherUid),
                uid = otherUid,
                cloudDocId = f.id,
                incomingRequest = !isOutgoing && f.status == "PENDING"
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ownerConfig: StateFlow<OwnerConfig> = combine(
        repository.ownerFlow,
        _cloudHasOwnerGrant,
        _cloudOwnerGrants
    ) { local, cloudGrant, grants ->
        val isRoot = cloudRepo.isRootOwner()
        val unlocked = isRoot || cloudGrant
        local.copy(
            isUnlocked = unlocked,
            isRootOwner = isRoot,
            grantedOwnerEmails = grants.map { "${it.displayName} (${it.friendCode})" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OwnerConfig())

    val chatMessages: StateFlow<List<UiChatMessage>> = combine(
        repository.chatFlow,
        _activeRoom
    ) { localMsgs, room ->
        if (room != null && room.recentMessages.isNotEmpty()) {
            room.recentMessages.mapIndexed { i, m ->
                UiChatMessage(
                    id = i.toLong() + 1000L,
                    senderName = m.senderName,
                    text = m.text,
                    channel = runCatching { ChatChannel.valueOf(m.channel) }.getOrDefault(ChatChannel.SQUAD),
                    timestampLabel = m.timestampLabel,
                    isOwner = m.ownerBadge,
                    isBot = false
                )
            }
        } else {
            localMsgs
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val matchHistory: StateFlow<List<MatchRecordEntity>> = repository.historyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Live gameplay
    private var simulation: GameSimulation? = null
    private var gameLoopJob: Job? = null
    private var matchResultRecorded = false
    private var activeRole: PlayRole = PlayRole.SURVIVOR

    private val _liveGameState = MutableStateFlow<LiveGameState?>(null)
    val liveGameState: StateFlow<LiveGameState?> = _liveGameState.asStateFlow()

    private val _lastMatchResult = MutableStateFlow<MatchResult?>(null)
    val lastMatchResult: StateFlow<MatchResult?> = _lastMatchResult.asStateFlow()

    @Volatile private var inputMoveX = 0f
    @Volatile private var inputMoveY = 0f
    @Volatile private var inputAimAngle: Float? = null
    @Volatile private var inputSprint = false

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.profileFlow.collect { p ->
                audioEngine.setEnabled(p.soundEnabled)
            }
        }
        viewModelScope.launch {
            if (Firebase.auth.currentUser != null) {
                onAuthenticatedUserReady()
            }
        }
    }

    fun onAuthenticatedUserReady() {
        val user = Firebase.auth.currentUser ?: return
        val email = user.email ?: "${user.uid}@dreadhaven.app"
        val displayName = user.displayName?.take(20) ?: email.substringBefore("@").take(18)
        val isRoot = cloudRepo.isRootOwner()

        viewModelScope.launch {
            repository.activateGoogleSession(email, displayName, isRoot)
            delay(150)
            val p = profile.value
            val syncRes = cloudRepo.syncUserProfileAndFriendCode(
                displayName = p.displayName.ifBlank { displayName },
                skinId = p.equippedSkinId,
                coins = p.coins,
                quickItemId = p.quickItemId,
                unlockedLevels = p.unlockedLevelIds,
                ownedSkins = p.ownedSkinIds,
                inventory = p.inventory,
                totalEscapes = p.totalEscapes,
                totalMatches = p.totalMatches,
                totalKillsAsMonster = p.totalKillsAsMonster,
                totalCoinsEarned = p.totalCoinsEarned,
                presence = "ONLINE"
            )
            syncRes.onSuccess { code ->
                _cloudFriendCode.value = code
                repository.activateGoogleSession(email, displayName, isRoot, code)
            }.onFailure {
                emitToast("Cloud sync warning: ${it.localizedMessage ?: "retrying"}")
            }
            startCloudListeners()
            if (_activeRoom.value == null) {
                hostOnlineRoom(_roomCode.value, silent = true)
            }
        }
    }

    private fun startCloudListeners() {
        cloudListenersJob?.cancel()
        if (cloudRepo.currentUid().isNullOrBlank()) return
        cloudListenersJob = viewModelScope.launch {
            launch {
                cloudRepo.observeMyOwnerGrant().collect { hasGrant ->
                    _cloudHasOwnerGrant.value = hasGrant
                    if (hasGrant || cloudRepo.isRootOwner()) {
                        startOwnerGrantsListener()
                    } else {
                        ownerGrantsListenerJob?.cancel()
                        _cloudOwnerGrants.value = emptyList()
                    }
                }
            }
            launch {
                cloudRepo.observeFriendships().collect { list ->
                    _cloudFriendships.value = list
                }
            }
            launch {
                cloudRepo.observeIncomingInvites().collect { invites ->
                    _incomingInvites.value = invites
                }
            }
        }
    }

    private fun startOwnerGrantsListener() {
        ownerGrantsListenerJob?.cancel()
        ownerGrantsListenerJob = viewModelScope.launch {
            cloudRepo.observeAllOwnerGrants().collect { grants ->
                _cloudOwnerGrants.value = grants
            }
        }
    }

    private fun stopCloudListeners() {
        cloudListenersJob?.cancel()
        roomListenerJob?.cancel()
        ownerGrantsListenerJob?.cancel()
        cloudListenersJob = null
        roomListenerJob = null
        ownerGrantsListenerJob = null
    }

    fun signOut(credentialManager: CredentialManager) {
        stopGameLoop()
        micMonitor.stop()
        val activeCode = _activeRoom.value?.roomCode
        val p = profile.value
        _liveGameState.value = null
        _currentScreen.value = AppScreen.HOME
        signOutFromFirebase(
            credentialManager = credentialManager,
            scope = viewModelScope,
            beforeSignOut = {
                stopCloudListeners()
                if (!activeCode.isNullOrBlank()) {
                    cloudRepo.leaveRoom(activeCode)
                }
                if (p.friendCode.isNotBlank()) {
                    cloudRepo.updatePresence(p.friendCode, p.displayName, p.equippedSkinId, "OFFLINE")
                }
                repository.signOut()
            },
            onComplete = {
                _activeRoom.value = null
                _cloudFriendships.value = emptyList()
                _incomingInvites.value = emptyList()
                _cloudOwnerGrants.value = emptyList()
                _cloudHasOwnerGrant.value = false
                emitToast("Signed out safely.")
            }
        )
    }

    // --- Navigation ---

    fun navigate(screen: AppScreen) {
        if (_currentScreen.value == AppScreen.GAME && screen != AppScreen.GAME) {
            stopGameLoop()
            val p = profile.value
            viewModelScope.launch {
                cloudRepo.updatePresence(p.friendCode, p.displayName, p.equippedSkinId, "ONLINE")
            }
        }
        _currentScreen.value = screen
    }

    fun openLoadout(tab: LoadoutTab) {
        _selectedLoadoutTab.value = tab
        _currentScreen.value = AppScreen.LOADOUT
    }

    fun selectLoadoutTab(tab: LoadoutTab) { _selectedLoadoutTab.value = tab }

    fun selectLevel(levelId: String) {
        _selectedLevelId.value = levelId
        val room = _activeRoom.value
        if (room != null && room.hostUid == cloudRepo.currentUid()) {
            viewModelScope.launch {
                cloudRepo.updateRoomHostSettings(room.roomCode, levelId = levelId)
            }
        }
    }

    // --- Online Multiplayer Rooms ---

    fun hostOnlineRoom(customCode: String = generateRoomCode(), silent: Boolean = false) {
        val code = customCode.trim().uppercase().ifBlank { generateRoomCode() }
        val p = profile.value
        val previousCode = _activeRoom.value?.roomCode
        viewModelScope.launch {
            if (!previousCode.isNullOrBlank() && previousCode != code) {
                cloudRepo.leaveRoom(previousCode)
            }
            val res = cloudRepo.createOrHostRoom(code, _selectedLevelId.value, p.displayName, p.equippedSkinId)
            res.onSuccess { createdCode ->
                _roomCode.value = createdCode
                attachRoomListener(createdCode)
                if (!silent) emitToast("Online room $createdCode live! Share code with friends.")
            }.onFailure {
                if (!silent) emitToast(it.localizedMessage ?: "Failed to create room")
            }
        }
    }

    fun joinOnlineRoom(roomCodeInput: String) {
        val code = roomCodeInput.trim().uppercase()
        if (code.length < 4) {
            emitToast("Enter a valid room code (4-12 chars)")
            return
        }
        val p = profile.value
        val previousCode = _activeRoom.value?.roomCode
        viewModelScope.launch {
            if (!previousCode.isNullOrBlank() && previousCode != code) {
                cloudRepo.leaveRoom(previousCode)
            }
            val res = cloudRepo.joinRoomByCode(code, p.displayName, p.equippedSkinId)
            res.onSuccess { room ->
                _roomCode.value = room.roomCode
                _selectedLevelId.value = room.levelId
                attachRoomListener(room.roomCode)
                _currentScreen.value = AppScreen.LOBBY
                emitToast("Joined room ${room.roomCode} (${room.memberUids.size} players)!")
                cloudRepo.sendRoomChatMessage(room.roomCode, "COMMS", "${p.displayName} joined the squad.", false, "SYSTEM")
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not join room $code")
            }
        }
    }

    private fun attachRoomListener(code: String) {
        roomListenerJob?.cancel()
        roomListenerJob = viewModelScope.launch {
            cloudRepo.observeRoom(code).collect { room ->
                _activeRoom.value = room
                if (room != null) {
                    if (room.ownerBroadcast.isNotBlank() && room.ownerBroadcast != _ownerAnnouncement.value) {
                        _ownerAnnouncement.value = room.ownerBroadcast
                    }
                    // Inject real remote players into active game simulation!
                    val sim = simulation
                    val myUid = cloudRepo.currentUid()
                    if (sim != null && myUid != null && _currentScreen.value == AppScreen.GAME) {
                        val remotes = room.players.values.filter { it.uid != myUid }
                        val monsterArch = MonsterArchetype.entries.find { it.id == room.monsterArchetypeId }
                            ?: sim.state.level.monster
                        sim.syncRemotePlayers(remotes, monsterArch)
                        _liveGameState.value = sim.state
                    }
                    // If host launched the room and we're in lobby, auto-join match!
                    if (room.status == "IN_GAME" && _currentScreen.value == AppScreen.LOBBY && room.hostUid != myUid) {
                        val assignedMonster = room.monsterUid == myUid
                        val arch = MonsterArchetype.entries.find { it.id == room.monsterArchetypeId }
                        launchMatch(
                            levelId = room.levelId,
                            role = if (assignedMonster) PlayRole.MONSTER else PlayRole.SURVIVOR,
                            monsterOverride = arch
                        )
                    }
                }
            }
        }
    }

    fun acceptRoomInvite(invite: CloudRoomInvite) {
        viewModelScope.launch {
            cloudRepo.respondToInvite(invite.id, true)
            joinOnlineRoom(invite.roomCode)
        }
    }

    fun declineRoomInvite(invite: CloudRoomInvite) {
        viewModelScope.launch {
            cloudRepo.respondToInvite(invite.id, false)
        }
    }

    fun regenerateRoomCode() {
        hostOnlineRoom(generateRoomCode(), silent = false)
    }

    fun toggleSquadBots(enabled: Boolean) { _squadBotsEnabled.value = enabled }

    fun toggleLocalReady() {
        val next = !_localPlayerReady.value
        _localPlayerReady.value = next
        val room = _activeRoom.value ?: return
        val myUid = cloudRepo.currentUid() ?: return
        val cur = room.players[myUid] ?: RoomPlayerState(
            uid = myUid,
            displayName = profile.value.displayName,
            skinId = profile.value.equippedSkinId
        )
        viewModelScope.launch {
            cloudRepo.updateMyRoomState(room.roomCode, cur.copy(ready = next, speaking = micMonitor.isSpeaking.value))
        }
    }

    fun getSquadMembers(): List<SquadMember> {
        val myUid = cloudRepo.currentUid() ?: "local"
        val p = profile.value
        val speaking = micMonitor.isSpeaking.value
        val room = _activeRoom.value
        val list = mutableListOf<SquadMember>()
        if (room != null && room.players.isNotEmpty()) {
            room.players.values.sortedByDescending { it.uid == myUid }.forEach { rp ->
                val isMe = rp.uid == myUid
                val roleLabel = buildString {
                    if (rp.uid == room.hostUid) append("HOST • ")
                    if (rp.uid == room.monsterUid || rp.role == "MONSTER") append("MONSTER")
                    else append("SURVIVOR")
                }
                list.add(
                    SquadMember(
                        id = rp.uid,
                        name = if (isMe) "${rp.displayName} (YOU)" else rp.displayName,
                        role = roleLabel,
                        skinId = rp.skinId,
                        isLocalPlayer = isMe,
                        isReady = if (isMe) _localPlayerReady.value else rp.ready,
                        isSpeaking = if (isMe) speaking else rp.speaking
                    )
                )
            }
        } else {
            list.add(
                SquadMember(
                    id = myUid,
                    name = p.displayName,
                    role = if (ownerConfig.value.isUnlocked) "OWNER • HOST" else "HOST",
                    skinId = p.equippedSkinId,
                    isLocalPlayer = true,
                    isReady = _localPlayerReady.value,
                    isSpeaking = speaking
                )
            )
        }
        if (_squadBotsEnabled.value && list.size < 3) {
            list.add(SquadMember("bot_vex", "VEX [AI]", "RECON BOT", "hazmat", false, true))
            if (list.size < 3) {
                list.add(SquadMember("bot_mara", "MARA [AI]", "MEDIC BOT", "night_warden", false, true))
            }
        }
        return list
    }

    // --- Real-Time Cloud Friends List ---

    fun addFriendByCode(codeInput: String) {
        val p = profile.value
        viewModelScope.launch {
            val res = cloudRepo.sendFriendRequestByCode(
                targetCodeInput = codeInput,
                myDisplayName = p.displayName,
                myFriendCode = p.friendCode,
                mySkinId = p.equippedSkinId
            )
            res.onSuccess { emitToast(it) }
                .onFailure { emitToast(it.localizedMessage ?: "Couldn't send friend request") }
        }
    }

    fun acceptFriend(cloudDocId: String) {
        viewModelScope.launch {
            cloudRepo.acceptFriendRequest(cloudDocId)
                .onSuccess { emitToast("Friend added! You can now invite them to rooms.") }
                .onFailure { emitToast(it.localizedMessage ?: "Accept failed") }
        }
    }

    fun removeFriend(cloudDocId: String) {
        viewModelScope.launch {
            cloudRepo.removeFriendship(cloudDocId)
                .onSuccess { emitToast("Removed from friends list.") }
                .onFailure { emitToast(it.localizedMessage ?: "Remove failed") }
        }
    }

    fun inviteFriendToSquad(friend: FriendItem) {
        if (friend.uid.isBlank()) {
            emitToast("Friend needs to be online with Google Sign-In.")
            return
        }
        val level = GameCatalog.levelById(_selectedLevelId.value)
        val p = profile.value
        val code = _activeRoom.value?.roomCode ?: _roomCode.value
        viewModelScope.launch {
            if (_activeRoom.value == null) {
                cloudRepo.createOrHostRoom(code, _selectedLevelId.value, p.displayName, p.equippedSkinId)
                attachRoomListener(code)
            }
            cloudRepo.sendRoomInvite(friend.uid, p.displayName, code, level.id, level.name)
                .onSuccess { emitToast("Live invite sent to ${friend.friendName} for room $code!") }
                .onFailure { emitToast(it.localizedMessage ?: "Invite failed") }
        }
    }

    // --- Real-Time Cloud Owner Delegation ---

    fun grantOwnerToCodeOrFriend(codeOrUid: String, displayName: String = "", friendCode: String = "") {
        viewModelScope.launch {
            val res = if (friendCode.isNotBlank() && codeOrUid.length > 16) {
                cloudRepo.grantOwnerDirect(codeOrUid, displayName, friendCode)
            } else {
                cloudRepo.grantOwnerByFriendCode(codeOrUid)
            }
            res.onSuccess { emitToast(it) }
                .onFailure { emitToast(it.localizedMessage ?: "Could not grant Owner access") }
        }
    }

    fun revokeOwnerFromCodeOrUid(codeOrUid: String) {
        val target = _cloudOwnerGrants.value.find {
            it.targetUid == codeOrUid || it.friendCode.equals(codeOrUid, ignoreCase = true)
        }?.targetUid ?: codeOrUid
        viewModelScope.launch {
            cloudRepo.revokeOwnerGrant(target)
                .onSuccess { emitToast("Revoked Owner Panel access.") }
                .onFailure { emitToast(it.localizedMessage ?: "Could not revoke access") }
        }
    }

    // --- Profile & Economy ---

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            repository.updateDisplayName(name)
            syncCurrentProfileToCloud()
            emitToast("Callsign updated.")
        }
    }

    fun toggleSound(enabled: Boolean) {
        viewModelScope.launch { repository.toggleSound(enabled) }
    }

    fun onMicPermissionGranted() {
        if (micMonitor.hasPermission()) {
            micMonitor.start()
            emitToast("Microphone live — voice draws monsters!")
        } else {
            emitToast("Mic permission required for voice chat.")
        }
    }

    fun stopMic() { micMonitor.stop() }

    fun buyItem(item: ItemType) {
        viewModelScope.launch {
            repository.buyItem(item)
                .onSuccess {
                    audioEngine.playPickupChime()
                    syncCurrentProfileToCloud()
                    emitToast("Purchased ${item.title}")
                }
                .onFailure { emitToast(it.message ?: "Purchase failed") }
        }
    }

    fun equipQuickItem(itemId: String) {
        viewModelScope.launch {
            repository.equipQuickItem(itemId)
            syncCurrentProfileToCloud()
            emitToast("Bound to in-game quick slot.")
        }
    }

    fun buyOrEquipSkin(skin: SkinDef) {
        viewModelScope.launch {
            repository.buyOrEquipSkin(skin, ownerConfig.value.isUnlocked)
                .onSuccess {
                    syncCurrentProfileToCloud()
                    emitToast(it)
                }
                .onFailure { emitToast(it.message ?: "Skin unavailable") }
        }
    }

    fun unlockLevel(level: LevelDef) {
        viewModelScope.launch {
            repository.unlockLevel(level)
                .onSuccess {
                    audioEngine.playPickupChime()
                    syncCurrentProfileToCloud()
                    emitToast("${level.name} unlocked!")
                }
                .onFailure { emitToast(it.message ?: "Need more coins") }
        }
    }

    fun sendChat(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val p = profile.value
        val isOwner = ownerConfig.value.isUnlocked
        val room = _activeRoom.value
        viewModelScope.launch {
            if (room != null) {
                cloudRepo.sendRoomChatMessage(room.roomCode, p.displayName, clean, isOwner, "SQUAD")
            } else {
                repository.sendChatMessage(p.displayName, clean, ChatChannel.SQUAD, isOwner = isOwner)
            }
        }
    }

    private fun syncCurrentProfileToCloud() {
        val p = profile.value
        viewModelScope.launch {
            cloudRepo.syncUserProfileAndFriendCode(
                displayName = p.displayName,
                skinId = p.equippedSkinId,
                coins = p.coins,
                quickItemId = p.quickItemId,
                unlockedLevels = p.unlockedLevelIds,
                ownedSkins = p.ownedSkinIds,
                inventory = p.inventory,
                totalEscapes = p.totalEscapes,
                totalMatches = p.totalMatches,
                totalKillsAsMonster = p.totalKillsAsMonster,
                totalCoinsEarned = p.totalCoinsEarned,
                presence = if (_currentScreen.value == AppScreen.GAME) "IN SECTOR" else "ONLINE"
            )
        }
    }

    // --- Owner Controls ---

    fun unlockOwner(email: String, pin: String) {
        if (cloudRepo.isRootOwner() || _cloudHasOwnerGrant.value) {
            emitToast("Owner Panel is automatically unlocked for your verified Google account!")
        } else {
            emitToast("Ask an Owner to grant access to your Friend Code: ${profile.value.friendCode}")
        }
    }

    fun lockOwner() {
        viewModelScope.launch {
            repository.lockOwnerPanel()
            emitToast("Local Owner toggles reset.")
        }
    }

    fun ownerGrantCoins(amount: Int) {
        viewModelScope.launch {
            repository.ownerGrantCoins(amount)
            syncCurrentProfileToCloud()
            emitToast("Owner granted +$amount coins")
        }
    }

    fun ownerSetCoins(amount: Int) {
        viewModelScope.launch {
            repository.ownerSetCoins(amount)
            syncCurrentProfileToCloud()
            emitToast("Coin balance set to $amount")
        }
    }

    fun ownerUnlockEverything() {
        viewModelScope.launch {
            repository.ownerUnlockEverything()
            syncCurrentProfileToCloud()
            emitToast("All maps, skins, and max gear unlocked!")
        }
    }

    fun ownerSelectPlayableMonster(monsterId: String) {
        viewModelScope.launch {
            repository.updateOwnerConfig { it.copy(playableMonsterId = monsterId) }
            _activeRoom.value?.let { room ->
                cloudRepo.updateRoomHostSettings(room.roomCode, monsterArchetypeId = monsterId)
            }
        }
    }

    fun ownerToggleGodMode(enabled: Boolean) { viewModelScope.launch { repository.updateOwnerConfig { it.copy(godMode = enabled) } } }
    fun ownerToggleInfiniteStamina(enabled: Boolean) { viewModelScope.launch { repository.updateOwnerConfig { it.copy(infiniteStamina = enabled) } } }
    fun ownerToggleInfiniteBattery(enabled: Boolean) { viewModelScope.launch { repository.updateOwnerConfig { it.copy(infiniteBattery = enabled) } } }
    fun ownerToggleFullbright(enabled: Boolean) { viewModelScope.launch { repository.updateOwnerConfig { it.copy(fullbrightVision = enabled) } } }
    fun ownerToggleFreezeMonsters(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateOwnerConfig { it.copy(monstersFrozen = enabled) }
            _activeRoom.value?.let { cloudRepo.updateRoomHostSettings(it.roomCode, monstersFrozen = enabled) }
        }
    }
    fun ownerToggleEnrageMonsters(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateOwnerConfig { it.copy(monstersEnraged = enabled) }
            _activeRoom.value?.let { cloudRepo.updateRoomHostSettings(it.roomCode, monstersEnraged = enabled) }
        }
    }
    fun ownerSetMonsterSpeed(mult: Float) {
        viewModelScope.launch {
            repository.updateOwnerConfig { it.copy(monsterSpeedMultiplier = mult.coerceIn(0.4f, 2.5f)) }
            _activeRoom.value?.let { cloudRepo.updateRoomHostSettings(it.roomCode, monsterSpeedMult = mult) }
        }
    }
    fun ownerSetCoinMultiplier(mult: Float) { viewModelScope.launch { repository.updateOwnerConfig { it.copy(coinMultiplier = mult.coerceIn(1.0f, 10.0f)) } } }
    fun ownerSetExtraMonsters(count: Int) { viewModelScope.launch { repository.updateOwnerConfig { it.copy(extraMonsterCount = count.coerceIn(0, 3)) } } }

    fun ownerSpawnMonsterLive() {
        val sim = simulation ?: return
        sim.spawnOwnerMonster()
        _liveGameState.value = sim.state
        emitToast("Owner spawned another entity!")
    }

    fun ownerBroadcast(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        _ownerAnnouncement.value = clean
        viewModelScope.launch {
            val room = _activeRoom.value
            if (room != null) {
                cloudRepo.updateRoomHostSettings(room.roomCode, ownerBroadcast = clean)
                cloudRepo.sendRoomChatMessage(room.roomCode, "OWNER", clean, true, "OWNER")
            } else {
                repository.sendChatMessage("OWNER", clean, ChatChannel.OWNER, isOwner = true)
            }
            emitToast("Broadcast sent to live room!")
        }
    }

    fun dismissAnnouncement() { _ownerAnnouncement.value = null }

    fun ownerResetProgress() {
        viewModelScope.launch {
            repository.ownerResetProgress()
            syncCurrentProfileToCloud()
            emitToast("Progress reset.")
        }
    }

    // --- Live Dual-Role Gameplay ---

    fun launchMatch(
        levelId: String = _selectedLevelId.value,
        role: PlayRole = PlayRole.SURVIVOR,
        monsterOverride: MonsterArchetype? = null
    ) {
        val level = GameCatalog.levelById(levelId)
        val p = profile.value
        val owner = ownerConfig.value
        val effectiveRole = if (role == PlayRole.MONSTER && owner.isUnlocked) PlayRole.MONSTER else PlayRole.SURVIVOR
        val chosenMonster = monsterOverride
            ?: MonsterArchetype.entries.find { it.id == owner.playableMonsterId }
            ?: level.monster

        _selectedLevelId.value = levelId
        activeRole = effectiveRole
        matchResultRecorded = false
        _lastMatchResult.value = null
        inputMoveX = 0f; inputMoveY = 0f; inputAimAngle = null; inputSprint = false
        syncThrottleAccum = 0f

        val sim = GameSimulation(
            level = level,
            playerSkin = GameCatalog.skinById(p.equippedSkinId),
            role = effectiveRole,
            controlledMonster = chosenMonster,
            includeSquadBots = _squadBotsEnabled.value,
            initialExtraMonsters = if (effectiveRole == PlayRole.MONSTER) 0 else owner.extraMonsterCount,
            onEventChat = { sender, text, isBot ->
                viewModelScope.launch {
                    val room = _activeRoom.value
                    if (room != null && !isBot) {
                        cloudRepo.sendRoomChatMessage(room.roomCode, sender, text, false, "SYSTEM")
                    } else {
                        repository.sendChatMessage(sender, text, ChatChannel.SQUAD, isBot = isBot)
                    }
                }
            },
            onPickupSound = { audioEngine.playPickupChime(); vibrateShort(35) },
            onFlareSound = { audioEngine.playFlareBlast(); vibrateShort(45) },
            onJumpscareSound = { audioEngine.playJumpscareSting(); vibrateShort(140) },
            onExitUnlockedSound = { audioEngine.playExitUnlockedHorn(); vibrateShort(75) },
            onWorldPickupGranted = { itemId ->
                viewModelScope.launch { repository.addItemToInventory(itemId, 1) }
            }
        )
        simulation = sim
        _liveGameState.value = sim.state
        _currentScreen.value = AppScreen.GAME

        // Update room status if host
        viewModelScope.launch {
            cloudRepo.updatePresence(p.friendCode, p.displayName, p.equippedSkinId, "IN SECTOR")
            val room = _activeRoom.value
            if (room != null && room.hostUid == cloudRepo.currentUid()) {
                cloudRepo.updateRoomHostSettings(
                    room.roomCode,
                    levelId = levelId,
                    status = "IN_GAME",
                    monsterUid = if (effectiveRole == PlayRole.MONSTER) cloudRepo.currentUid() else "",
                    monsterArchetypeId = chosenMonster.id
                )
            }
        }
        startGameLoop()
    }

    fun switchRoleLive() {
        val current = _liveGameState.value ?: return
        val nextRole = if (current.role == PlayRole.MONSTER) PlayRole.SURVIVOR else PlayRole.MONSTER
        launchMatch(current.level.id, nextRole, current.controlledMonster)
        emitToast(if (nextRole == PlayRole.MONSTER) "You are now ${current.controlledMonster.displayName}!" else "Switched back to Survivor!")
    }

    fun retryLastMatch() {
        val gs = _liveGameState.value ?: return
        launchMatch(gs.level.id, activeRole, gs.controlledMonster)
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        audioEngine.startHeartbeatLoop()
        gameLoopJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            while (isActive) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0.008f, 0.05f)
                lastTimeNs = nowNs

                val sim = simulation
                if (sim != null) {
                    val micLvl = micMonitor.level.value
                    val speaking = micMonitor.isSpeaking.value
                    sim.step(
                        dtRaw = dt,
                        moveX = inputMoveX,
                        moveY = inputMoveY,
                        aimAngleOverride = inputAimAngle,
                        wantsSprint = inputSprint,
                        micLevel = micLvl,
                        isSpeaking = speaking,
                        owner = ownerConfig.value
                    )
                    val s = sim.state
                    _liveGameState.value = s
                    val danger = if (s.phase == GamePhase.PLAYING) {
                        (1f - (s.nearestMonsterDist / 420f)).coerceIn(0f, 1f)
                    } else 0f
                    audioEngine.updateDangerIntensity(danger)

                    // Push throttled position sync (~5 Hz) to live Firestore multiplayer room
                    val activeCode = _activeRoom.value?.roomCode
                    val myUid = cloudRepo.currentUid()
                    if (!activeCode.isNullOrBlank() && myUid != null && s.phase == GamePhase.PLAYING) {
                        syncThrottleAccum += dt
                        if (syncThrottleAccum >= 0.22f) {
                            syncThrottleAccum = 0f
                            val pState = RoomPlayerState(
                                uid = myUid,
                                displayName = profile.value.displayName,
                                skinId = profile.value.equippedSkinId,
                                role = if (s.role == PlayRole.MONSTER) "MONSTER" else "SURVIVOR",
                                ready = true,
                                x = s.playerX,
                                y = s.playerY,
                                angle = s.playerAngle,
                                hp = s.playerHp,
                                flashlightOn = s.flashlightOn,
                                speaking = speaking,
                                eliminated = s.playerHp <= 0f
                            )
                            launch { cloudRepo.updateMyRoomState(activeCode, pState) }
                        }
                    }

                    if ((s.phase == GamePhase.VICTORY || s.phase == GamePhase.DEFEATED) && !matchResultRecorded) {
                        matchResultRecorded = true
                        val escaped = s.phase == GamePhase.VICTORY
                        val escapeBonus = if (escaped) (s.level.rewardCoins * ownerConfig.value.coinMultiplier).toInt() else 0
                        val res = MatchResult(
                            escaped = escaped,
                            playedAsMonster = s.role == PlayRole.MONSTER,
                            levelName = s.level.name,
                            sectorCode = s.level.sectorCode,
                            objectivesFound = s.objectivesCollected,
                            objectivesTotal = s.level.objectiveCount,
                            survivalSeconds = s.survivalTimeSec.toInt(),
                            coinsCollected = s.coinsCollectedInMatch,
                            escapeBonus = escapeBonus,
                            totalCoinsAwarded = s.coinsCollectedInMatch + escapeBonus,
                            revivedBots = s.revivedCount,
                            survivorsEliminated = s.survivorsEliminated
                        )
                        _lastMatchResult.value = res
                        repository.recordMatchResult(res)
                        syncCurrentProfileToCloud()
                        if (res.escaped) audioEngine.playExitUnlockedHorn()
                    }
                }
                delay(16L)
            }
        }
    }

    private fun stopGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = null
        audioEngine.stopHeartbeatLoop()
    }

    fun updateMoveInput(dx: Float, dy: Float) {
        inputMoveX = dx.coerceIn(-1f, 1f)
        inputMoveY = dy.coerceIn(-1f, 1f)
    }

    fun updateAimAngle(angle: Float?) { inputAimAngle = angle }
    fun setSprinting(sprinting: Boolean) { inputSprint = sprinting }

    fun toggleFlashlight() {
        simulation?.toggleFlashlight()
        simulation?.let { _liveGameState.value = it.state }
    }

    fun triggerContextAction() {
        simulation?.triggerContextAction(ownerConfig.value)
        simulation?.let { _liveGameState.value = it.state }
    }

    fun triggerMonsterLunge() {
        simulation?.triggerMonsterLunge(ownerConfig.value)
        simulation?.let { _liveGameState.value = it.state }
    }

    fun triggerMonsterRoar() {
        simulation?.triggerMonsterRoar()
        simulation?.let { _liveGameState.value = it.state }
    }

    fun triggerMonsterStalk() {
        simulation?.triggerMonsterStalk()
        simulation?.let { _liveGameState.value = it.state }
    }

    fun togglePause() {
        val sim = simulation ?: return
        sim.setPaused(sim.state.phase != GamePhase.PAUSED)
        _liveGameState.value = sim.state
    }

    fun useQuickItemInGame(itemId: String) {
        val item = ItemType.entries.find { it.id == itemId } ?: return
        viewModelScope.launch {
            val consumed = repository.consumeItem(itemId)
            if (consumed) {
                simulation?.useInventoryItem(item)
                simulation?.let { _liveGameState.value = it.state }
                syncCurrentProfileToCloud()
                emitToast("Used ${item.title}")
            } else {
                emitToast("Out of stock — buy more in Armory!")
            }
        }
    }

    private fun vibrateShort(ms: Long) {
        if (!profile.value.hapticsEnabled) return
        val ctx = getApplication<Application>()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(ms)
                }
            }
        }
    }

    private fun emitToast(msg: String) { _toastMessage.tryEmit(msg) }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return "DH" + (1..4).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    override fun onCleared() {
        stopGameLoop()
        stopCloudListeners()
        micMonitor.stop()
        super.onCleared()
    }
}
