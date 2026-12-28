package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "benchmarks")
data class BenchmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val tierId: String,
    val tierLabel: String,
    val score: Int,
    val avgFps: Float,
    val onePercentLowFps: Float,
    val maxFps: Float,
    val stabilityPercent: Float,
    val frameDrops: Int,
    val durationSec: Int,
    val startTempC: Float,
    val peakTempC: Float,
    val gpuRenderer: String,
)

@Entity(tableName = "game_profiles")
data class GameProfileEntity(
    @PrimaryKey val packageName: String,
    val modeId: String,
    val enableDnd: Boolean,
    val maxRefreshPrep: Boolean,
    val keepAwake: Boolean,
    val launchCount: Int = 0,
    val lastLaunchedMs: Long = 0L,
)
