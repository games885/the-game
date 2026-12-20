package com.example.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class GameRepository(private val db: DreadHavenDatabase) {

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val rootOwnerEmail = GameCatalog.OWNER_EMAIL.lowercase(Locale.ROOT)

    val activeSessionEmail: Flow<String?> = db.sessionDao().observeSession().map { it?.activeEmail }

    val registeredAccountsFlow: Flow<List<UserAccount>> = combine(
        db.accountDao().observeAllAccounts(),
        db.ownerGrantDao().observeAll()
    ) { accounts, grants ->
        val grantedSet = grants.map { it.email.lowercase(Locale.ROOT) }.toSet()
        accounts.map { acc ->
            val emailLow = acc.email.lowercase(Locale.ROOT)
            UserAccount(
                email = acc.email,
                displayName = acc.displayName,
                friendCode = acc.friendCode,
                isRootOwner = emailLow == rootOwnerEmail,
                hasOwnerAccess = emailLow == rootOwnerEmail || grantedSet.contains(emailLow)
            )
        }
    }

    val currentAccountFlow: Flow<UserAccount?> = combine(
        activeSessionEmail,
        registeredAccountsFlow
    ) { email, accounts ->
        if (email.isNullOrBlank()) null
        else accounts.find { it.email.equals(email, ignoreCase = true) }
    }

    val profileFlow: Flow<PlayerProfile> = activeSessionEmail.flatMapLatest { email ->
        if (email.isNullOrBlank()) {
            flowOf(PlayerProfile())
        } else {
            combine(
                db.profileDao().observeProfile(email),
                db.inventoryDao().observeInventory(email)
            ) { profileEntity, invList ->
                val e = profileEntity ?: ProfileEntity(email = email)
                val invMap = invList.associate { it.itemId to it.quantity }.filterValues { it > 0 }
                PlayerProfile(
                    email = e.email,
                    displayName = e.displayName,
                    friendCode = e.friendCode,
                    coins = e.coins,
                    equippedSkinId = e.equippedSkinId,
                    quickItemId = e.quickItemId,
                    totalEscapes = e.totalEscapes,
                    totalMatches = e.totalMatches,
                    totalKillsAsMonster = e.totalKillsAsMonster,
                    totalCoinsEarned = e.totalCoinsEarned,
                    unlockedLevelIds = e.unlockedLevelsCsv.split(",").filter { it.isNotBlank() }.toSet(),
                    ownedSkinIds = e.ownedSkinsCsv.split(",").filter { it.isNotBlank() }.toSet().ifEmpty { setOf("drifter") },
                    inventory = invMap,
                    soundEnabled = e.soundEnabled,
                    hapticsEnabled = e.hapticsEnabled,
                    micEnabled = e.micEnabled
                )
            }
        }
    }

    val friendsFlow: Flow<List<FriendItem>> = activeSessionEmail.flatMapLatest { email ->
        if (email.isNullOrBlank()) {
            flowOf(emptyList())
        } else {
            combine(
                db.friendDao().observeFriends(email),
                db.ownerGrantDao().observeAll()
            ) { friends, grants ->
                val grantedSet = grants.map { it.email.lowercase(Locale.ROOT) }.toSet()
                friends.map { f ->
                    val fe = f.friendEmail.lowercase(Locale.ROOT)
                    FriendItem(
                        id = f.id,
                        ownerEmail = f.ownerEmail,
                        friendEmail = f.friendEmail,
                        friendName = f.friendName,
                        friendCode = f.friendCode,
                        skinId = f.skinId,
                        status = f.status,
                        presence = f.presence,
                        hasOwnerAccess = fe == rootOwnerEmail || grantedSet.contains(fe)
                    )
                }
            }
        }
    }

    val ownerFlow: Flow<OwnerConfig> = combine(
        activeSessionEmail,
        db.ownerDao().observeOwner(),
        db.ownerGrantDao().observeAll()
    ) { email, entity, grants ->
        val e = entity ?: OwnerSettingsEntity()
        val emailLow = email?.lowercase(Locale.ROOT) ?: ""
        val isRoot = emailLow == rootOwnerEmail
        val grantedList = grants.map { it.email.lowercase(Locale.ROOT) }
        val hasDelegatedAccess = grantedList.contains(emailLow)
        val unlocked = (isRoot || hasDelegatedAccess) && (e.isUnlocked || hasDelegatedAccess)

        OwnerConfig(
            isUnlocked = unlocked,
            isRootOwner = isRoot,
            hasPasscodeSet = e.passcodeHash.isNotBlank(),
            godMode = e.godMode,
            infiniteStamina = e.infiniteStamina,
            infiniteBattery = e.infiniteBattery,
            fullbrightVision = e.fullbrightVision,
            monstersFrozen = e.monstersFrozen,
            monstersEnraged = e.monstersEnraged,
            monsterSpeedMultiplier = e.monsterSpeedMultiplier,
            coinMultiplier = e.coinMultiplier,
            extraMonsterCount = e.extraMonsterCount,
            playableMonsterId = e.playableMonsterId,
            grantedOwnerEmails = grantedList
        )
    }

    val chatFlow: Flow<List<UiChatMessage>> = db.chatDao().observeRecent().map { list ->
        list.reversed().map { entity ->
            UiChatMessage(
                id = entity.id,
                senderName = entity.senderName,
                text = entity.text,
                channel = runCatching { ChatChannel.valueOf(entity.channel) }.getOrDefault(ChatChannel.SQUAD),
                timestampLabel = timeFormat.format(Date(entity.timestampMs)),
                isOwner = entity.isOwner,
                isBot = entity.isBot
            )
        }
    }

    val historyFlow: Flow<List<MatchRecordEntity>> = activeSessionEmail.flatMapLatest { email ->
        if (email.isNullOrBlank()) flowOf(emptyList())
        else db.matchHistoryDao().observeHistory(email)
    }

    suspend fun ensureSeeded() {
        if (db.ownerDao().getOwner() == null) {
            db.ownerDao().upsert(OwnerSettingsEntity())
        }
        if (db.sessionDao().getSession() == null) {
            db.sessionDao().upsert(SessionEntity(id = 1, activeEmail = null))
        }
    }

    suspend fun seedInitialChatIfEmpty() {
        db.chatDao().insert(
            ChatMessageEntity(
                senderName = "COMMS",
                text = "Squad radio online. Voice mic spikes alert nearby monsters!",
                channel = ChatChannel.SYSTEM.name,
                timestampMs = System.currentTimeMillis()
            )
        )
        db.chatDao().insert(
            ChatMessageEntity(
                senderName = "VEX [AI]",
                text = "Grab a flare from the Armory before entering Blackwood Asylum.",
                channel = ChatChannel.SQUAD.name,
                timestampMs = System.currentTimeMillis(),
                isBot = true
            )
        )
    }

    // --- Authentication: Sign Up / Log In / Log Out ---

    suspend fun activateGoogleSession(email: String, displayName: String, isRootOwner: Boolean, friendCode: String? = null) {
        val cleanEmail = email.trim().lowercase(Locale.ROOT).ifBlank { return }
        val existingAcc = db.accountDao().getAccount(cleanEmail)
        val safeName = displayName.trim().ifBlank { cleanEmail.substringBefore("@").ifBlank { "Survivor" } }.take(24)
        val code = friendCode?.takeIf { it.isNotBlank() }
            ?: existingAcc?.friendCode
            ?: "DH-${(1000 + (kotlin.math.abs(cleanEmail.hashCode()) % 9000))}"
        if (existingAcc == null) {
            db.accountDao().upsert(
                AccountEntity(
                    email = cleanEmail,
                    displayName = safeName,
                    friendCode = code,
                    passwordHash = "",
                    passwordSalt = "",
                    createdAtMs = System.currentTimeMillis()
                )
            )
            initializeNewProfile(cleanEmail, safeName, code)
        } else if (existingAcc.friendCode != code) {
            db.accountDao().upsert(existingAcc.copy(friendCode = code))
            val prof = db.profileDao().getProfile(cleanEmail)
            if (prof != null) db.profileDao().upsert(prof.copy(friendCode = code))
        }
        db.sessionDao().upsert(SessionEntity(id = 1, activeEmail = cleanEmail))
        if (isRootOwner) {
            val owner = db.ownerDao().getOwner() ?: OwnerSettingsEntity()
            db.ownerDao().upsert(owner.copy(isUnlocked = true))
        }
    }

    suspend fun signUp(displayName: String, email: String, password: String): Result<UserAccount> {
        val cleanName = displayName.trim().take(18)
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Callsign must be at least 2 characters."))
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (password.length < 4) return Result.failure(IllegalArgumentException("Password must be at least 4 characters."))
        if (db.accountDao().getAccount(cleanEmail) != null) {
            return Result.failure(IllegalStateException("An account with this email already exists. Switch to Sign In."))
        }

        val salt = generateSalt()
        val hash = sha256(salt + password)
        val friendCode = generateFriendCode(cleanEmail)

        db.accountDao().upsert(
            AccountEntity(
                email = cleanEmail,
                displayName = cleanName,
                passwordHash = hash,
                passwordSalt = salt,
                friendCode = friendCode,
                createdAtMs = System.currentTimeMillis()
            )
        )
        initializeNewProfile(cleanEmail, cleanName, friendCode)
        db.sessionDao().upsert(SessionEntity(id = 1, activeEmail = cleanEmail))

        // Auto-unlock owner controls if root owner signs up
        if (cleanEmail == rootOwnerEmail) {
            val existingOwner = db.ownerDao().getOwner() ?: OwnerSettingsEntity()
            db.ownerDao().upsert(existingOwner.copy(isUnlocked = true))
        }

        val hasGrant = db.ownerGrantDao().getGrant(cleanEmail) != null
        return Result.success(
            UserAccount(
                email = cleanEmail,
                displayName = cleanName,
                friendCode = friendCode,
                isRootOwner = cleanEmail == rootOwnerEmail,
                hasOwnerAccess = cleanEmail == rootOwnerEmail || hasGrant
            )
        )
    }

    suspend fun signIn(email: String, password: String): Result<UserAccount> {
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        if (cleanEmail.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter both email and password."))
        }
        val account = db.accountDao().getAccount(cleanEmail)
            ?: return Result.failure(IllegalStateException("Account not found. Tap Create Account to register."))

        val computed = sha256(account.passwordSalt + password)
        if (computed != account.passwordHash) {
            return Result.failure(IllegalStateException("Incorrect password."))
        }

        db.sessionDao().upsert(SessionEntity(id = 1, activeEmail = cleanEmail))
        if (db.profileDao().getProfile(cleanEmail) == null) {
            initializeNewProfile(cleanEmail, account.displayName, account.friendCode)
        }

        val hasGrant = db.ownerGrantDao().getGrant(cleanEmail) != null
        if (cleanEmail == rootOwnerEmail || hasGrant) {
            val existingOwner = db.ownerDao().getOwner() ?: OwnerSettingsEntity()
            db.ownerDao().upsert(existingOwner.copy(isUnlocked = true))
        } else {
            val existingOwner = db.ownerDao().getOwner() ?: OwnerSettingsEntity()
            db.ownerDao().upsert(existingOwner.copy(isUnlocked = false))
        }

        return Result.success(
            UserAccount(
                email = cleanEmail,
                displayName = account.displayName,
                friendCode = account.friendCode,
                isRootOwner = cleanEmail == rootOwnerEmail,
                hasOwnerAccess = cleanEmail == rootOwnerEmail || hasGrant
            )
        )
    }

    suspend fun signOut() {
        val existingOwner = db.ownerDao().getOwner() ?: OwnerSettingsEntity()
        db.ownerDao().upsert(existingOwner.copy(isUnlocked = false))
        db.sessionDao().upsert(SessionEntity(id = 1, activeEmail = null))
    }

    private suspend fun initializeNewProfile(email: String, displayName: String, friendCode: String) {
        db.profileDao().upsert(
            ProfileEntity(
                email = email,
                displayName = displayName,
                friendCode = friendCode,
                coins = if (email == rootOwnerEmail) 2500 else 350,
                totalCoinsEarned = if (email == rootOwnerEmail) 2500 else 350,
                unlockedLevelsCsv = if (email == rootOwnerEmail) "sector_1,sector_2,sector_3,sector_4" else "sector_1,sector_2,sector_3",
                ownedSkinsCsv = if (email == rootOwnerEmail) "drifter,abyss_sovereign" else "drifter"
            )
        )
        db.inventoryDao().upsert(InventoryEntity(email, "battery", 2))
        db.inventoryDao().upsert(InventoryEntity(email, "medkit", 1))
        db.inventoryDao().upsert(InventoryEntity(email, "flare", 1))

        // Seed starter AI contacts so Friends screen is immediately useful & interactive
        db.friendDao().insert(
            FriendEntity(
                ownerEmail = email,
                friendEmail = "vex.recon@squad.local",
                friendName = "VEX [AI]",
                friendCode = "DH-VX01",
                skinId = "hazmat",
                status = "ACCEPTED",
                presence = "ONLINE"
            )
        )
        db.friendDao().insert(
            FriendEntity(
                ownerEmail = email,
                friendEmail = "mara.medic@squad.local",
                friendName = "MARA [AI]",
                friendCode = "DH-MR02",
                skinId = "night_warden",
                status = "ACCEPTED",
                presence = "IN SECTOR"
            )
        )
    }

    // --- Friends List Operations ---

    suspend fun addFriend(queryInput: String): Result<String> {
        val myEmail = db.sessionDao().getSession()?.activeEmail ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = queryInput.trim()
        if (clean.length < 2) return Result.failure(IllegalArgumentException("Enter a friend email, callsign, or code."))
        if (clean.equals(myEmail, ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("You cannot add yourself as a friend."))
        }

        // Check if query matches another local account by email or friend code
        val matchedAccount = db.accountDao().getAccount(clean.lowercase(Locale.ROOT))
            ?: db.accountDao().getByFriendCode(clean.uppercase(Locale.ROOT))

        val targetEmail = matchedAccount?.email ?: if (clean.contains("@")) clean.lowercase(Locale.ROOT) else "${clean.lowercase(Locale.ROOT).replace(" ", ".")}@survivor.local"
        val targetName = matchedAccount?.displayName ?: clean.substringBefore("@").replaceFirstChar { it.uppercase() }.take(18)
        val targetCode = matchedAccount?.friendCode ?: generateFriendCode(targetEmail)

        if (db.friendDao().findFriend(myEmail, targetEmail) != null) {
            return Result.failure(IllegalStateException("$targetName is already on your friends list."))
        }

        val skinOptions = listOf("drifter", "hazmat", "night_warden", "plague_doctor", "spectral")
        val pickedSkin = skinOptions[kotlin.math.abs(targetEmail.hashCode()) % skinOptions.size]

        db.friendDao().insert(
            FriendEntity(
                ownerEmail = myEmail,
                friendEmail = targetEmail,
                friendName = targetName,
                friendCode = targetCode,
                skinId = pickedSkin,
                status = if (matchedAccount != null) "ACCEPTED" else "PENDING",
                presence = if (matchedAccount != null) "ONLINE" else "OFFLINE"
            )
        )
        return Result.success(
            if (matchedAccount != null) "$targetName added to your Friends List!"
            else "Invite sent to $targetName (local contact)"
        )
    }

    suspend fun acceptFriend(friendId: Long) {
        db.friendDao().updateStatus(friendId, "ACCEPTED")
    }

    suspend fun removeFriend(friendId: Long) {
        db.friendDao().deleteById(friendId)
    }

    // --- Owner Delegation (Grant / Revoke Owner Panel to Others) ---

    suspend fun grantOwnerAccess(targetEmail: String): Result<String> {
        val currentEmail = db.sessionDao().getSession()?.activeEmail ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTarget = targetEmail.trim().lowercase(Locale.ROOT)
        if (!cleanTarget.contains("@") || !cleanTarget.contains(".")) {
            return Result.failure(IllegalArgumentException("Enter a valid email address to grant Owner access."))
        }
        val canManage = currentEmail.equals(rootOwnerEmail, true) || db.ownerGrantDao().getGrant(currentEmail) != null
        if (!canManage) {
            return Result.failure(IllegalStateException("Only an Owner can grant Owner Panel access."))
        }
        db.ownerGrantDao().upsert(
            OwnerGrantEntity(
                email = cleanTarget,
                grantedByEmail = currentEmail,
                grantedAtMs = System.currentTimeMillis()
            )
        )
        return Result.success("Owner Panel granted to $cleanTarget")
    }

    suspend fun revokeOwnerAccess(targetEmail: String): Result<String> {
        val currentEmail = db.sessionDao().getSession()?.activeEmail ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTarget = targetEmail.trim().lowercase(Locale.ROOT)
        if (cleanTarget == rootOwnerEmail) {
            return Result.failure(IllegalStateException("The primary owner cannot be revoked."))
        }
        val canManage = currentEmail.equals(rootOwnerEmail, true) || db.ownerGrantDao().getGrant(currentEmail) != null
        if (!canManage) {
            return Result.failure(IllegalStateException("Only an Owner can revoke Owner access."))
        }
        db.ownerGrantDao().revoke(cleanTarget)
        return Result.success("Owner Panel revoked from $cleanTarget")
    }

    // --- Profile, Economy & Loadout ---

    private suspend fun requireActiveEmail(): String? = db.sessionDao().getSession()?.activeEmail

    suspend fun updateDisplayName(name: String) {
        val email = requireActiveEmail() ?: return
        val clean = name.trim().take(18).ifBlank { "Survivor" }
        val current = db.profileDao().getProfile(email) ?: ProfileEntity(email = email)
        db.profileDao().upsert(current.copy(displayName = clean))
        db.accountDao().getAccount(email)?.let { db.accountDao().upsert(it.copy(displayName = clean)) }
    }

    suspend fun toggleSound(enabled: Boolean) {
        val email = requireActiveEmail() ?: return
        val current = db.profileDao().getProfile(email) ?: ProfileEntity(email = email)
        db.profileDao().upsert(current.copy(soundEnabled = enabled))
    }

    suspend fun toggleHaptics(enabled: Boolean) {
        val email = requireActiveEmail() ?: return
        val current = db.profileDao().getProfile(email) ?: ProfileEntity(email = email)
        db.profileDao().upsert(current.copy(hapticsEnabled = enabled))
    }

    suspend fun setMicEnabled(enabled: Boolean) {
        val email = requireActiveEmail() ?: return
        val current = db.profileDao().getProfile(email) ?: ProfileEntity(email = email)
        db.profileDao().upsert(current.copy(micEnabled = enabled))
    }

    suspend fun buyItem(item: ItemType): Result<String> {
        val email = requireActiveEmail() ?: return Result.failure(IllegalStateException("Sign in first"))
        val current = db.profileDao().getProfile(email) ?: ProfileEntity(email = email)
        if (current.coins < item.price) {
            return Result.failure(IllegalStateException("Not enough coins for ${item.title}"))
        }
        db.profileDao().upsert(current.copy(coins = current.coins - item.price))
        val existing = db.inventoryDao().getItem(email, item.id)
        val newQty = (existing?.quantity ?: 0) + 1
        db.inventoryDao().upsert(InventoryEntity(email, item.id, newQty))
        return Result.success("Bought ${item.title} (x$newQty)")
    }

    suspend fun consumeItem(itemId: String): Boolean {
        val email = requireActiveEmail() ?: return false
        val existing = db.inventoryDao().getItem(email, itemId) ?: return false
        if (existing.quantity <= 0) return false
        db.inventoryDao().upsert(existing.copy(quantity = existing.quantity - 1))
        return true
    }

    suspend fun equipQuickItem(itemId: String) {
        val email = requireActiveEmail() ?: return
        val current = db.profileDao().getProfile(email) ?: ProfileEntity(email = email)
        db.profileDao().upsert(current.copy(quickItemId = itemId))
    }

    suspend fun addItemToInventory(itemId: String, amount: Int = 1) {
        val email = requireActiveEmail() ?: return
        val existing = db.inventoryDao().getItem(email, itemId)
        db.inventoryDao().upsert(InventoryEntity(email, itemId, (existing?.quantity ?: 0) + amount))
    }

    suspend fun buyOrEquipSkin(skin: SkinDef, ownerUnlocked: Boolean): Result<String> {
        val email = requireActiveEmail() ?: return Result.failure(IllegalStateException("Sign in first"))
        val current = db.profileDao().getProfile(email) ?: ProfileEntity(email = email)
        val owned = current.ownedSkinsCsv.split(",").filter { it.isNotBlank() }.toSet().ifEmpty { setOf("drifter") }
        if (owned.contains(skin.id)) {
            db.profileDao().upsert(current.copy(equippedSkinId = skin.id))
            return Result.success("Equipped ${skin.name}")
        }
        if (skin.ownerExclusive && !ownerUnlocked) {
            return Result.failure(IllegalStateException("${skin.name} requires Owner Access"))
        }
        if (current.coins < skin.price) {
            return Result.failure(IllegalStateException("Need ${skin.price} coins for ${skin.name}"))
        }
        db.profileDao().upsert(
            current.copy(
                coins = current.coins - skin.price,
                ownedSkinsCsv = (owned + skin.id).joinToString(","),
                equippedSkinId = skin.id
            )
        )
        return Result.success("Unlocked & equipped ${skin.name}")
    }

    suspend fun unlockLevel(level: LevelDef): Result<String> {
        val email = requireActiveEmail() ?: return Result.failure(IllegalStateException("Sign in first"))
        val current = db.profileDao().getProfile(email) ?: ProfileEntity(email = email)
        val unlocked = current.unlockedLevelsCsv.split(",").filter { it.isNotBlank() }.toSet()
        if (unlocked.contains(level.id)) return Result.success("${level.name} already unlocked")
        if (current.coins < level.unlockCost) {
            return Result.failure(IllegalStateException("Need ${level.unlockCost} coins to unlock ${level.name}"))
        }
        db.profileDao().upsert(
            current.copy(
                coins = current.coins - level.unlockCost,
                unlockedLevelsCsv = (unlocked + level.id).joinToString(",")
            )
        )
        return Result.success("Unlocked ${level.name}")
    }

    suspend fun recordMatchResult(result: MatchResult) {
        val email = requireActiveEmail() ?: return
        val current = db.profileDao().getProfile(email) ?: ProfileEntity(email = email)
        db.profileDao().upsert(
            current.copy(
                coins = current.coins + result.totalCoinsAwarded,
                totalCoinsEarned = current.totalCoinsEarned + result.totalCoinsAwarded,
                totalMatches = current.totalMatches + 1,
                totalEscapes = current.totalEscapes + if (result.escaped && !result.playedAsMonster) 1 else 0,
                totalKillsAsMonster = current.totalKillsAsMonster + result.survivorsEliminated
            )
        )
        db.matchHistoryDao().insert(
            MatchRecordEntity(
                ownerEmail = email,
                levelName = result.levelName,
                sectorCode = result.sectorCode,
                escaped = result.escaped,
                playedAsMonster = result.playedAsMonster,
                objectivesFound = result.objectivesFound,
                objectivesTotal = result.objectivesTotal,
                coinsEarned = result.totalCoinsAwarded,
                survivalSec = result.survivalSeconds,
                playedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun sendChatMessage(
        senderName: String,
        text: String,
        channel: ChatChannel = ChatChannel.SQUAD,
        isOwner: Boolean = false,
        isBot: Boolean = false
    ) {
        val clean = text.trim().take(200)
        if (clean.isBlank()) return
        db.chatDao().insert(
            ChatMessageEntity(
                senderName = senderName,
                text = clean,
                channel = channel.name,
                timestampMs = System.currentTimeMillis(),
                isOwner = isOwner,
                isBot = isBot
            )
        )
    }

    // --- Owner Access & Overrides ---

    suspend fun unlockOwnerPanel(emailInput: String, pinInput: String): Result<String> {
        val cleanEmail = emailInput.trim().lowercase(Locale.ROOT)
        val cleanPin = pinInput.trim()
        val hasGrant = cleanEmail == rootOwnerEmail || db.ownerGrantDao().getGrant(cleanEmail) != null
        if (!hasGrant) {
            return Result.failure(IllegalStateException("Access denied. Ask the Owner to grant you Owner Panel access."))
        }
        if (cleanPin.length < 4 || cleanPin.length > 12) {
            return Result.failure(IllegalStateException("Passcode must be 4 to 12 characters."))
        }
        val existing = db.ownerDao().getOwner() ?: OwnerSettingsEntity()
        return if (existing.passcodeHash.isBlank() || cleanEmail != rootOwnerEmail) {
            if (cleanEmail == rootOwnerEmail) {
                val salt = generateSalt()
                val hash = sha256(salt + cleanPin)
                db.ownerDao().upsert(existing.copy(passcodeSalt = salt, passcodeHash = hash, isUnlocked = true))
            } else {
                db.ownerDao().upsert(existing.copy(isUnlocked = true))
            }
            Result.success("Owner Panel unlocked!")
        } else {
            val expectedHash = sha256(existing.passcodeSalt + cleanPin)
            if (expectedHash == existing.passcodeHash) {
                db.ownerDao().upsert(existing.copy(isUnlocked = true))
                Result.success("Owner Panel unlocked.")
            } else {
                Result.failure(IllegalStateException("Incorrect owner passcode."))
            }
        }
    }

    suspend fun lockOwnerPanel() {
        val existing = db.ownerDao().getOwner() ?: OwnerSettingsEntity()
        db.ownerDao().upsert(existing.copy(isUnlocked = false))
    }

    suspend fun updateOwnerConfig(transform: (OwnerSettingsEntity) -> OwnerSettingsEntity) {
        val existing = db.ownerDao().getOwner() ?: OwnerSettingsEntity()
        db.ownerDao().upsert(transform(existing))
    }

    suspend fun ownerGrantCoins(amount: Int) {
        val email = requireActiveEmail() ?: return
        val profile = db.profileDao().getProfile(email) ?: ProfileEntity(email = email)
        val updatedCoins = (profile.coins + amount).coerceIn(0, 9_999_999)
        db.profileDao().upsert(
            profile.copy(
                coins = updatedCoins,
                totalCoinsEarned = profile.totalCoinsEarned + amount.coerceAtLeast(0)
            )
        )
    }

    suspend fun ownerSetCoins(amount: Int) {
        val email = requireActiveEmail() ?: return
        val profile = db.profileDao().getProfile(email) ?: ProfileEntity(email = email)
        db.profileDao().upsert(profile.copy(coins = amount.coerceIn(0, 9_999_999)))
    }

    suspend fun ownerUnlockEverything() {
        val email = requireActiveEmail() ?: return
        val profile = db.profileDao().getProfile(email) ?: ProfileEntity(email = email)
        db.profileDao().upsert(
            profile.copy(
                unlockedLevelsCsv = GameCatalog.levels.joinToString(",") { it.id },
                ownedSkinsCsv = GameCatalog.skins.joinToString(",") { it.id }
            )
        )
        ItemType.entries.forEach { item ->
            db.inventoryDao().upsert(InventoryEntity(email, item.id, 10))
        }
    }

    suspend fun ownerResetProgress() {
        val email = requireActiveEmail() ?: return
        val acc = db.accountDao().getAccount(email)
        db.profileDao().upsert(
            ProfileEntity(
                email = email,
                displayName = acc?.displayName ?: "Survivor",
                friendCode = acc?.friendCode ?: "DH-0000"
            )
        )
        db.inventoryDao().clearForEmail(email)
        db.inventoryDao().upsert(InventoryEntity(email, "battery", 2))
        db.inventoryDao().upsert(InventoryEntity(email, "medkit", 1))
        db.inventoryDao().upsert(InventoryEntity(email, "flare", 1))
        db.matchHistoryDao().clearForEmail(email)
    }

    private fun generateFriendCode(seed: String): String {
        val h = kotlin.math.abs(seed.hashCode())
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            append("DH-")
            var n = h
            repeat(4) {
                append(chars[n % chars.length])
                n = (n / chars.length) + 7
            }
        }
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
