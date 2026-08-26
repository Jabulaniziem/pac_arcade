package com.example.data.repository

import com.example.data.db.ScoreDao
import com.example.data.db.ScoreEntity
import kotlinx.coroutines.flow.Flow

class ScoreRepository(private val scoreDao: ScoreDao) {
    fun getTopScores(limit: Int = 100): Flow<List<ScoreEntity>> =
        scoreDao.getTopScores(limit)

    fun getTopScoresByDifficulty(difficulty: String, limit: Int = 100): Flow<List<ScoreEntity>> =
        scoreDao.getTopScoresByDifficulty(difficulty, limit)

    fun getHighScore(): Flow<Int?> = scoreDao.getHighScore()

    fun getHighScoreByDifficulty(difficulty: String): Flow<Int?> =
        scoreDao.getHighScoreByDifficulty(difficulty)

    suspend fun saveScore(score: ScoreEntity): Long =
        scoreDao.insertScore(score)

    suspend fun clearScores() = scoreDao.clearAllScores()
}
