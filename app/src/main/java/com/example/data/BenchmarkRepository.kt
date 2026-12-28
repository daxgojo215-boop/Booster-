package com.example.data

import com.example.data.local.BenchmarkDao
import com.example.data.local.BenchmarkEntity
import com.example.data.local.GameProfileDao
import com.example.data.local.GameProfileEntity
import kotlinx.coroutines.flow.Flow

class BenchmarkRepository(
    private val benchmarkDao: BenchmarkDao,
    private val gameProfileDao: GameProfileDao,
) {
    val benchmarks: Flow<List<BenchmarkEntity>> = benchmarkDao.observeAll()
    val gameProfiles: Flow<List<GameProfileEntity>> = gameProfileDao.observeAll()

    suspend fun saveBenchmark(entity: BenchmarkEntity): Long = benchmarkDao.insert(entity)

    suspend fun deleteBenchmark(id: Long) = benchmarkDao.deleteById(id)

    suspend fun clearAllBenchmarks() = benchmarkDao.clearAll()

    suspend fun upsertGameProfile(profile: GameProfileEntity) = gameProfileDao.upsert(profile)
}
