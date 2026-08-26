package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "leaderboard_scores")
data class ScoreEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val playerName: String,
    val score: Int,
    val levelReached: Int,
    val difficulty: String, // EASY, NORMAL, HARD, INSANE
    val ghostsEaten: Int,
    val pelletsEaten: Int,
    val powerUpsCollected: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val durationSeconds: Int = 0
)
