package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BenchmarkDao {
    @Query("SELECT * FROM benchmarks ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<BenchmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: BenchmarkEntity): Long

    @Query("DELETE FROM benchmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM benchmarks")
    suspend fun clearAll()
}

@Dao
interface GameProfileDao {
    @Query("SELECT * FROM game_profiles")
    fun observeAll(): Flow<List<GameProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: GameProfileEntity)

    @Query("DELETE FROM game_profiles WHERE packageName = :packageName")
    suspend fun delete(packageName: String)
}
