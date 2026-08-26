package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.ScoreEntity
import com.example.data.repository.ScoreRepository
import com.example.engine.ArcadeAudioEngine
import com.example.engine.PacGameEngine
import com.example.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppScreen {
    GAME,
    LEADERBOARD,
    HOW_TO_PLAY,
    DIFFICULTY_MODAL
}

data class UiGameState(
    val level: Int = 1,
    val score: Int = 0,
    val highScore: Int = 0,
    val lives: Int = 3,
    val maxLives: Int = 4,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val gameStatus: GameStatus = GameStatus.READY,
    val maze: Array<IntArray> = emptyArray(),
    val pelletsLeft: Int = 0,
    val totalPellets: Int = 0,
    val pacman: PacmanState = PacmanState(),
    val ghosts: List<GhostEntity> = emptyList(),
    val activeFruit: ActiveFruit? = null,
    val floatingScores: List<FloatingScore> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val frightenedTimerMs: Long = 0L,
    val freezeTimerMs: Long = 0L,
    val screenShake: Float = 0f,
    val stats: GameSessionStats = GameSessionStats(),
    val isMuted: Boolean = false,
    val currentScreen: AppScreen = AppScreen.GAME,
    val leaderboardFilter: Difficulty? = null,
    val savedScoreId: Long? = null,
    val showSaveScoreDialog: Boolean = false
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ScoreRepository(AppDatabase.getDatabase(application).scoreDao())
    private val audio = ArcadeAudioEngine()
    private val engine = PacGameEngine(Difficulty.NORMAL, audio)

    private val _uiState = MutableStateFlow(UiGameState())
    val uiState: StateFlow<UiGameState> = _uiState.asStateFlow()

    private var gameLoopJob: Job? = null
    private var lastUpdateTime: Long = System.nanoTime()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val leaderboardScores: StateFlow<List<ScoreEntity>> = _uiState
        .flatMapLatest { state ->
            if (state.leaderboardFilter == null) {
                repository.getTopScores(50)
            } else {
                repository.getTopScoresByDifficulty(state.leaderboardFilter.name, 50)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val overallHighScore: StateFlow<Int> = repository.getHighScore()
        .map { it ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        // Initial snapshot
        syncWithEngine()
        startGameLoop()
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            lastUpdateTime = System.nanoTime()
            while (isActive) {
                val now = System.nanoTime()
                val deltaSec = ((now - lastUpdateTime) / 1_000_000_000.0).toFloat().coerceIn(0.005f, 0.05f)
                lastUpdateTime = now

                if (_uiState.value.currentScreen == AppScreen.GAME &&
                    _uiState.value.gameStatus != GameStatus.PAUSED
                ) {
                    val prevStatus = engine.gameStatus
                    engine.update(deltaSec)
                    val newStatus = engine.gameStatus

                    if (prevStatus != GameStatus.GAME_OVER && newStatus == GameStatus.GAME_OVER) {
                        // Trigger score save prompt
                        _uiState.update { it.copy(showSaveScoreDialog = true) }
                    }

                    syncWithEngine()
                }

                delay(16) // Target 60 FPS
            }
        }
    }

    private fun syncWithEngine() {
        _uiState.update { current ->
            current.copy(
                level = engine.level,
                score = engine.score,
                lives = engine.lives,
                maxLives = engine.difficulty.startingLives,
                difficulty = engine.difficulty,
                gameStatus = engine.gameStatus,
                maze = engine.maze,
                pelletsLeft = engine.pelletsLeft,
                totalPellets = engine.totalPellets,
                pacman = engine.pacman,
                ghosts = engine.ghosts,
                activeFruit = engine.activeFruit,
                floatingScores = engine.floatingScores.toList(),
                particles = engine.particles.toList(),
                frightenedTimerMs = engine.frightenedTimerMs,
                freezeTimerMs = engine.freezeTimerMs,
                screenShake = engine.screenShake,
                stats = engine.stats,
                isMuted = audio.isMuted
            )
        }
    }

    fun onDirectionInput(dir: Direction) {
        engine.setNextDirection(dir)
        syncWithEngine()
    }

    fun togglePause() {
        if (engine.gameStatus == GameStatus.PLAYING) {
            engine.gameStatus = GameStatus.PAUSED
        } else if (engine.gameStatus == GameStatus.PAUSED) {
            engine.gameStatus = GameStatus.PLAYING
        }
        syncWithEngine()
    }

    fun restartGame() {
        engine.resetGame(engine.difficulty, 1)
        _uiState.update { it.copy(showSaveScoreDialog = false, savedScoreId = null) }
        syncWithEngine()
    }

    fun nextLevel() {
        engine.loadLevel(engine.level + 1)
        syncWithEngine()
    }

    fun setDifficulty(diff: Difficulty) {
        engine.resetGame(diff, 1)
        _uiState.update {
            it.copy(
                difficulty = diff,
                showSaveScoreDialog = false,
                currentScreen = AppScreen.GAME
            )
        }
        syncWithEngine()
    }

    fun setScreen(screen: AppScreen) {
        if (screen != AppScreen.GAME && engine.gameStatus == GameStatus.PLAYING) {
            engine.gameStatus = GameStatus.PAUSED
        }
        _uiState.update { it.copy(currentScreen = screen) }
        syncWithEngine()
    }

    fun toggleMute() {
        audio.isMuted = !audio.isMuted
        _uiState.update { it.copy(isMuted = audio.isMuted) }
    }

    fun setLeaderboardFilter(diff: Difficulty?) {
        _uiState.update { it.copy(leaderboardFilter = diff) }
    }

    fun saveScore(playerName: String) {
        val trimmedName = playerName.trim().ifEmpty { "PAC-CHAMP" }
        viewModelScope.launch {
            val entry = ScoreEntity(
                playerName = trimmedName.uppercase(),
                score = engine.score,
                levelReached = engine.level,
                difficulty = engine.difficulty.name,
                ghostsEaten = engine.stats.ghostsEaten,
                pelletsEaten = engine.stats.pelletsEaten,
                powerUpsCollected = engine.stats.powerUpsCollected,
                durationSeconds = engine.stats.durationSeconds
            )
            val id = repository.saveScore(entry)
            _uiState.update { it.copy(savedScoreId = id, showSaveScoreDialog = false) }
        }
    }

    fun dismissSaveScoreDialog() {
        _uiState.update { it.copy(showSaveScoreDialog = false) }
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
    }
}
