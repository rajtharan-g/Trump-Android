package com.r2vstudios.trump.data.local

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

@Entity(tableName = "player_stats")
data class PlayerStatsEntity(
    @PrimaryKey val uid: String,
    val payload: String
)

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey val id: Int = 0,
    val payload: String
)

@Dao
interface TrumpDao {
    @Query("SELECT * FROM player_stats WHERE uid = :uid LIMIT 1")
    fun observePlayerStats(uid: String): Flow<PlayerStatsEntity?>

    @Query("SELECT * FROM player_stats WHERE uid = :uid LIMIT 1")
    suspend fun getPlayerStats(uid: String): PlayerStatsEntity?

    @Query("SELECT * FROM player_stats")
    suspend fun getAllPlayerStats(): List<PlayerStatsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePlayerStats(stats: PlayerStatsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAllPlayerStats(stats: List<PlayerStatsEntity>)

    @Query("DELETE FROM player_stats WHERE uid = :uid")
    suspend fun deletePlayerStats(uid: String)

    @Query("SELECT * FROM match_history WHERE id = 0 LIMIT 1")
    fun observeMatchHistory(): Flow<MatchHistoryEntity?>

    @Query("SELECT * FROM match_history WHERE id = 0 LIMIT 1")
    suspend fun getMatchHistory(): MatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMatchHistory(history: MatchHistoryEntity)

    @Query("DELETE FROM match_history")
    suspend fun deleteMatchHistory()
}

@Database(
    entities = [PlayerStatsEntity::class, MatchHistoryEntity::class],
    version = 1,
    exportSchema = true
)
abstract class TrumpDatabase : RoomDatabase() {
    abstract fun dao(): TrumpDao

    companion object {
        @Volatile private var instance: TrumpDatabase? = null

        fun get(context: Context): TrumpDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                TrumpDatabase::class.java,
                "trump_local.db"
            ).build().also { instance = it }
        }
    }
}
