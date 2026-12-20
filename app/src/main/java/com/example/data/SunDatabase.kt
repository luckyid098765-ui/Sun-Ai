package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "block_rules",
    indices = [Index(value = ["pattern", "ruleType"], unique = true)]
)
data class BlockRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val pattern: String,
    val ruleType: String,
    val category: String,
    val enabled: Boolean = true,
    val isSystemRule: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "blocked_events")
data class BlockedEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val targetLabel: String,
    val sourceApp: String,
    val detectionLayer: String,
    val category: String,
    val redirectedHome: Boolean = true
)

@Dao
interface BlockRuleDao {
    @Query("SELECT * FROM block_rules ORDER BY isSystemRule ASC, createdAt DESC")
    fun observeAllRules(): Flow<List<BlockRuleEntity>>

    @Query("SELECT * FROM block_rules WHERE enabled = 1")
    suspend fun getEnabledRulesSync(): List<BlockRuleEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRule(rule: BlockRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRules(rules: List<BlockRuleEntity>)

    @Query("UPDATE block_rules SET enabled = :enabled WHERE id = :id")
    suspend fun setRuleEnabled(id: Int, enabled: Boolean)

    @Query("DELETE FROM block_rules WHERE id = :id AND isSystemRule = 0")
    suspend fun deleteCustomRule(id: Int)

    @Query("SELECT COUNT(*) FROM block_rules WHERE enabled = 1")
    fun observeEnabledCount(): Flow<Int>
}

@Dao
interface BlockedEventDao {
    @Query("SELECT * FROM blocked_events ORDER BY timestamp DESC LIMIT 100")
    fun observeRecentEvents(): Flow<List<BlockedEventEntity>>

    @Query("SELECT COUNT(*) FROM blocked_events WHERE timestamp >= :sinceMs")
    fun observeCountSince(sinceMs: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM blocked_events")
    fun observeTotalCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: BlockedEventEntity)

    @Query("DELETE FROM blocked_events")
    suspend fun clearAll()
}

@Database(
    entities = [BlockRuleEntity::class, BlockedEventEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SunDatabase : RoomDatabase() {
    abstract fun blockRuleDao(): BlockRuleDao
    abstract fun blockedEventDao(): BlockedEventDao

    companion object {
        @Volatile
        private var instance: SunDatabase? = null

        fun get(context: Context): SunDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SunDatabase::class.java,
                    "sun_ai_guard.db"
                ).build().also { instance = it }
            }
        }
    }
}
