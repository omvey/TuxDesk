package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TuxDeskDao {
    @Query("SELECT * FROM vnc_profiles ORDER BY lastConnectedMs DESC, id ASC")
    fun observeVncProfiles(): Flow<List<VncProfileEntity>>

    @Query("SELECT COUNT(*) FROM vnc_profiles")
    suspend fun countVncProfiles(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVncProfile(profile: VncProfileEntity): Long

    @Update
    suspend fun updateVncProfile(profile: VncProfileEntity)

    @Delete
    suspend fun deleteVncProfile(profile: VncProfileEntity)

    @Query("UPDATE vnc_profiles SET lastConnectedMs = :timestamp WHERE id = :id")
    suspend fun markProfileConnected(id: Long, timestamp: Long)

    @Query("SELECT * FROM command_snippets ORDER BY id ASC")
    fun observeSnippets(): Flow<List<CommandSnippetEntity>>

    @Query("SELECT COUNT(*) FROM command_snippets")
    suspend fun countSnippets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnippet(snippet: CommandSnippetEntity): Long

    @Delete
    suspend fun deleteSnippet(snippet: CommandSnippetEntity)
}

@Database(
    entities = [VncProfileEntity::class, CommandSnippetEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class TuxDeskDatabase : RoomDatabase() {
    abstract fun dao(): TuxDeskDao

    companion object {
        @Volatile
        private var instance: TuxDeskDatabase? = null

        fun getInstance(context: Context): TuxDeskDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TuxDeskDatabase::class.java,
                    "tuxdesk.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
