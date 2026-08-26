package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.DifficultyDialog
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HowToPlayScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.theme.ArcadeBlack
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ArcadeBlack
                ) {
                    PacArcadeApp()
                }
            }
        }
    }
}

@Composable
fun PacArcadeApp(viewModel: GameViewModel = viewModel()) {
    val gameState by viewModel.uiState.collectAsStateWithLifecycle()
    val leaderboardScores by viewModel.leaderboardScores.collectAsStateWithLifecycle()
    val highScore by viewModel.overallHighScore.collectAsStateWithLifecycle()

    when (gameState.currentScreen) {
        AppScreen.GAME -> {
            GameScreen(
                gameState = gameState,
                highScore = highScore,
                onDirectionInput = { viewModel.onDirectionInput(it) },
                onTogglePause = { viewModel.togglePause() },
                onRestart = { viewModel.restartGame() },
                onNextLevel = { viewModel.nextLevel() },
                onToggleMute = { viewModel.toggleMute() },
                onOpenLeaderboard = { viewModel.setScreen(AppScreen.LEADERBOARD) },
                onOpenGuide = { viewModel.setScreen(AppScreen.HOW_TO_PLAY) },
                onOpenDifficulty = { viewModel.setScreen(AppScreen.DIFFICULTY_MODAL) },
                onSelectDifficulty = { viewModel.setDifficulty(it) },
                onSaveScore = { name -> viewModel.saveScore(name) },
                onDismissSaveScore = { viewModel.dismissSaveScoreDialog() }
            )
        }
        AppScreen.LEADERBOARD -> {
            LeaderboardScreen(
                scores = leaderboardScores,
                selectedDifficulty = gameState.leaderboardFilter,
                onFilterSelect = { viewModel.setLeaderboardFilter(it) },
                onBack = { viewModel.setScreen(AppScreen.GAME) },
                onPlayAgain = {
                    viewModel.restartGame()
                    viewModel.setScreen(AppScreen.GAME)
                }
            )
        }
        AppScreen.HOW_TO_PLAY -> {
            HowToPlayScreen(
                onBack = { viewModel.setScreen(AppScreen.GAME) },
                onPlay = { viewModel.setScreen(AppScreen.GAME) }
            )
        }
        AppScreen.DIFFICULTY_MODAL -> {
            DifficultyDialog(
                currentDifficulty = gameState.difficulty,
                onSelectDifficulty = { diff -> viewModel.setDifficulty(diff) },
                onDismiss = { viewModel.setScreen(AppScreen.GAME) }
            )
        }
    }
}

