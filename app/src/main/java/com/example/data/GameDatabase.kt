package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_accounts")
data class AccountEntity(
    @PrimaryKey val email: String,
    val displayName: String,
    val passwordHash: String,
    val passwordSalt: String,
    val friendCode: String,
    val createdAtMs: Long
)

@Entity(tableName = "session_state")
data class SessionEntity(
    @PrimaryKey val id: Int = 1,
    val activeEmail: String? = null
)

@Entity(tableName = "player_profile")
data class ProfileEntity(
    @PrimaryKey val email: String,
    val displayName: String = "Survivor",
    val friendCode: String = "DH-0000",
    val coins: Int = 350,
    val equippedSkinId: String = "drifter",
    val quickItemId: String = "flare",
    val totalEscapes: Int = 0,
    val totalMatches: Int = 0,
    val totalKillsAsMonster: Int = 0,
    val totalCoinsEarned: Int = 350,
    val unlockedLevelsCsv: String = "sector_1,sector_2,sector_3",
    val ownedSkinsCsv: String = "drifter",
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val micEnabled: Boolean = false
)

@Entity(tableName = "inventory_items", primaryKeys = ["email", "itemId"])
data class InventoryEntity(
    val email: String,
    val itemId: String,
    val quantity: Int
)

@Entity(tableName = "friends")
data class FriendEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerEmail: String,
    val friendEmail: String,
    val friendName: String,
    val friendCode: String,
    val skinId: String,
    val status: String, // "ACCEPTED", "PENDING"
    val presence: String // "ONLINE", "IN SECTOR", "OFFLINE"
)

@Entity(tableName = "owner_grants")
data class OwnerGrantEntity(
    @PrimaryKey val email: String,
    val grantedByEmail: String,
    val grantedAtMs: Long
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val senderName: String,
    val text: String,
    val channel: String,
    val timestampMs: Long,
    val isOwner: Boolean = false,
    val isBot: Boolean = false
)

@Entity(tableName = "match_history")
data class MatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerEmail: String,
    val levelName: String,
    val sectorCode: String,
    val escaped: Boolean,
    val playedAsMonster: Boolean = false,
    val objectivesFound: Int,
    val objectivesTotal: Int,
    val coinsEarned: Int,
    val survivalSec: Int,
    val playedAtMs: Long
)

@Entity(tableName = "owner_settings")
data class OwnerSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val passcodeHash: String = "",
    val passcodeSalt: String = "",
    val isUnlocked: Boolean = false,
    val godMode: Boolean = false,
    val infiniteStamina: Boolean = false,
    val infiniteBattery: Boolean = false,
    val fullbrightVision: Boolean = false,
    val monstersFrozen: Boolean = false,
    val monstersEnraged: Boolean = false,
    val monsterSpeedMultiplier: Float = 1.0f,
    val coinMultiplier: Float = 1.0f,
    val extraMonsterCount: Int = 0,
    val playableMonsterId: String = "hollow_nurse"
)

@Dao
interface AccountDao {
    @Query("SELECT * FROM user_accounts ORDER BY createdAtMs ASC")
    fun observeAllAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM user_accounts WHERE email = :email")
    suspend fun getAccount(email: String): AccountEntity?

    @Query("SELECT * FROM user_accounts WHERE friendCode = :code LIMIT 1")
    suspend fun getByFriendCode(code: String): AccountEntity?

    @Query("SELECT * FROM user_accounts")
    suspend fun getAllAccounts(): List<AccountEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(account: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: AccountEntity)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM session_state WHERE id = 1")
    fun observeSession(): Flow<SessionEntity?>

    @Query("SELECT * FROM session_state WHERE id = 1")
    suspend fun getSession(): SessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: SessionEntity)
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM player_profile WHERE email = :email")
    fun observeProfile(email: String): Flow<ProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE email = :email")
    suspend fun getProfile(email: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)
}

@Dao
interface InventoryDao {
    @Query("SELECT * FROM inventory_items WHERE email = :email")
    fun observeInventory(email: String): Flow<List<InventoryEntity>>

    @Query("SELECT * FROM inventory_items WHERE email = :email AND itemId = :itemId")
    suspend fun getItem(email: String, itemId: String): InventoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: InventoryEntity)

    @Query("DELETE FROM inventory_items WHERE email = :email")
    suspend fun clearForEmail(email: String)
}

@Dao
interface FriendDao {
    @Query("SELECT * FROM friends WHERE ownerEmail = :ownerEmail ORDER BY status ASC, friendName ASC")
    fun observeFriends(ownerEmail: String): Flow<List<FriendEntity>>

    @Query("SELECT * FROM friends WHERE ownerEmail = :ownerEmail AND friendEmail = :friendEmail LIMIT 1")
    suspend fun findFriend(ownerEmail: String, friendEmail: String): FriendEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(friend: FriendEntity)

    @Query("UPDATE friends SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("DELETE FROM friends WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface OwnerGrantDao {
    @Query("SELECT * FROM owner_grants ORDER BY grantedAtMs ASC")
    fun observeAll(): Flow<List<OwnerGrantEntity>>

    @Query("SELECT * FROM owner_grants WHERE email = :email LIMIT 1")
    suspend fun getGrant(email: String): OwnerGrantEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(grant: OwnerGrantEntity)

    @Query("DELETE FROM owner_grants WHERE email = :email")
    suspend fun revoke(email: String)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY id DESC LIMIT 60")
    fun observeRecent(): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insert(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface MatchHistoryDao {
    @Query("SELECT * FROM match_history WHERE ownerEmail = :email ORDER BY id DESC LIMIT 20")
    fun observeHistory(email: String): Flow<List<MatchRecordEntity>>

    @Insert
    suspend fun insert(record: MatchRecordEntity)

    @Query("DELETE FROM match_history WHERE ownerEmail = :email")
    suspend fun clearForEmail(email: String)
}

@Dao
interface OwnerDao {
    @Query("SELECT * FROM owner_settings WHERE id = 1")
    fun observeOwner(): Flow<OwnerSettingsEntity?>

    @Query("SELECT * FROM owner_settings WHERE id = 1")
    suspend fun getOwner(): OwnerSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: OwnerSettingsEntity)
}

@Database(
    entities = [
        AccountEntity::class,
        SessionEntity::class,
        ProfileEntity::class,
        InventoryEntity::class,
        FriendEntity::class,
        OwnerGrantEntity::class,
        ChatMessageEntity::class,
        MatchRecordEntity::class,
        OwnerSettingsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class DreadHavenDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun sessionDao(): SessionDao
    abstract fun profileDao(): ProfileDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun friendDao(): FriendDao
    abstract fun ownerGrantDao(): OwnerGrantDao
    abstract fun chatDao(): ChatDao
    abstract fun matchHistoryDao(): MatchHistoryDao
    abstract fun ownerDao(): OwnerDao

    companion object {
        @Volatile
        private var INSTANCE: DreadHavenDatabase? = null

        fun getInstance(context: Context): DreadHavenDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DreadHavenDatabase::class.java,
                    "dread_haven_local_v2.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
