package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScoreDao {
    @Query("SELECT * FROM leaderboard_scores ORDER BY score DESC LIMIT :limit")
    fun getTopScores(limit: Int = 100): Flow<List<ScoreEntity>>

    @Query("SELECT * FROM leaderboard_scores WHERE difficulty = :difficulty ORDER BY score DESC LIMIT :limit")
    fun getTopScoresByDifficulty(difficulty: String, limit: Int = 100): Flow<List<ScoreEntity>>

    @Query("SELECT MAX(score) FROM leaderboard_scores")
    fun getHighScore(): Flow<Int?>

    @Query("SELECT MAX(score) FROM leaderboard_scores WHERE difficulty = :difficulty")
    fun getHighScoreByDifficulty(difficulty: String): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(score: ScoreEntity): Long

    @Query("DELETE FROM leaderboard_scores WHERE id = :id")
    suspend fun deleteScore(id: Long)

    @Query("DELETE FROM leaderboard_scores")
    suspend fun clearAllScores()
}
