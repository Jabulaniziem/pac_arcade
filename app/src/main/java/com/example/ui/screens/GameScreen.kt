package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Difficulty
import com.example.model.Direction
import com.example.model.GameStatus
import com.example.ui.components.ArcadeDpad
import com.example.ui.components.ArcadeMazeCanvas
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.UiGameState

@Composable
fun GameScreen(
    gameState: UiGameState,
    highScore: Int,
    onDirectionInput: (Direction) -> Unit,
    onTogglePause: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenDifficulty: () -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onSaveScore: (String) -> Unit,
    onDismissSaveScore: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDifficultyDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArcadeBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("game_screen_root")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top HUD Bar
            GameHudBar(
                score = gameState.score,
                highScore = maxOf(highScore, gameState.score),
                level = gameState.level,
                lives = gameState.lives,
                difficulty = gameState.difficulty,
                isMuted = gameState.isMuted,
                isPaused = gameState.gameStatus == GameStatus.PAUSED,
                onTogglePause = onTogglePause,
                onToggleMute = onToggleMute,
                onOpenLeaderboard = onOpenLeaderboard,
                onOpenGuide = onOpenGuide,
                onOpenDifficulty = { showDifficultyDialog = true }
            )

            // Active PowerUp status indicators
            PowerUpStatusBar(gameState = gameState)

            // Main Arcade Game Board Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                // Canvas Game Arena
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(21f / 23f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(2.dp, ArcadeBorderGlow, RoundedCornerShape(12.dp))
                ) {
                    ArcadeMazeCanvas(
                        maze = gameState.maze,
                        pacman = gameState.pacman,
                        ghosts = gameState.ghosts,
                        activeFruit = gameState.activeFruit,
                        particles = gameState.particles,
                        floatingScores = gameState.floatingScores,
                        frightenedTimerMs = gameState.frightenedTimerMs,
                        freezeTimerMs = gameState.freezeTimerMs,
                        gameStatus = gameState.gameStatus,
                        deathProgress = 0f,
                        screenShake = gameState.screenShake,
                        onDirectionChange = onDirectionInput
                    )

                    // Ready / Tap to Start Overlay
                    if (gameState.gameStatus == GameStatus.READY) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x88060814))
                                .clickable { onDirectionInput(Direction.LEFT) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "STAGE ${gameState.level}",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = NeonYellow,
                                    letterSpacing = 2.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "READY! TAP OR SWIPE TO MOVE",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }

                    // Level Completed Celebration
                    if (gameState.gameStatus == GameStatus.LEVEL_COMPLETED) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xCC060814)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = "🎉 LEVEL CLEARED! 🎉",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    color = NeonGreen,
                                    letterSpacing = 1.5.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "SCORE: ${gameState.score}",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonYellow
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onNextLevel,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonGreen,
                                        contentColor = ArcadeBlack
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("next_level_button")
                                ) {
                                    Text("CONTINUE TO STAGE ${gameState.level + 1}", fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }

                    // Pause Overlay
                    if (gameState.gameStatus == GameStatus.PAUSED) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xCC060814)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "GAME PAUSED",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = NeonYellow,
                                    letterSpacing = 2.sp
                                )

                                Button(
                                    onClick = onTogglePause,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonYellow,
                                        contentColor = ArcadeBlack
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.width(180.dp)
                                ) {
                                    Text("RESUME", fontWeight = FontWeight.Black)
                                }

                                OutlinedButton(
                                    onClick = onRestart,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonRed),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.width(180.dp)
                                ) {
                                    Text("RESTART", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Controller & Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Quick restart & pause buttons
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onRestart,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ArcadeDarkSurface)
                            .border(1.dp, ArcadeBorderGlow, CircleShape)
                            .testTag("game_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Restart",
                            tint = NeonRed
                        )
                    }

                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ArcadeDarkSurface)
                            .border(1.dp, ArcadeBorderGlow, CircleShape)
                            .testTag("game_pause_button")
                    ) {
                        Icon(
                            imageVector = if (gameState.gameStatus == GameStatus.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = "Pause",
                            tint = NeonYellow
                        )
                    }
                }

                // Tactile Arcade D-Pad
                ArcadeDpad(
                    currentDir = gameState.pacman.dir,
                    onDirectionClick = onDirectionInput
                )

                // High score leaderboard shortcut
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onOpenLeaderboard,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ArcadeDarkSurface)
                            .border(1.dp, ArcadeBorderGlow, CircleShape)
                            .testTag("game_leaderboard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Leaderboard",
                            tint = NeonYellow
                        )
                    }

                    IconButton(
                        onClick = onOpenGuide,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ArcadeDarkSurface)
                            .border(1.dp, ArcadeBorderGlow, CircleShape)
                            .testTag("game_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Guide",
                            tint = NeonCyan
                        )
                    }
                }
            }
        }

        // Save Score Dialog on Game Over
        if (gameState.showSaveScoreDialog) {
            SaveScoreDialog(
                score = gameState.score,
                level = gameState.level,
                difficultyName = gameState.difficulty.name,
                stats = gameState.stats,
                onSave = onSaveScore,
                onDismiss = onDismissSaveScore
            )
        }

        // Difficulty selection dialog
        if (showDifficultyDialog) {
            DifficultyDialog(
                currentDifficulty = gameState.difficulty,
                onSelectDifficulty = { diff ->
                    onSelectDifficulty(diff)
                    showDifficultyDialog = false
                },
                onDismiss = { showDifficultyDialog = false }
            )
        }
    }
}

@Composable
private fun GameHudBar(
    score: Int,
    highScore: Int,
    level: Int,
    lives: Int,
    difficulty: Difficulty,
    isMuted: Boolean,
    isPaused: Boolean,
    onTogglePause: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenDifficulty: () -> Unit
) {
    Surface(
        color = ArcadeDarkSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, ArcadeBorderGlow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            // First Row: Scores & Level
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Score
                Column {
                    Text(
                        text = "1UP",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonRed,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "$score",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary
                    )
                }

                // High Score
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "HIGH SCORE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonCyan,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "$highScore",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonYellow
                    )
                }

                // Stage & Difficulty Pill
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "STAGE $level",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonGreen,
                        letterSpacing = 1.sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(difficulty.color.copy(alpha = 0.25f))
                            .clickable(onClick = onOpenDifficulty)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("difficulty_badge")
                    ) {
                        Text(
                            text = difficulty.name,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = difficulty.color
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Second Row: Lives & Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Lives (Pac-Man icons)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "LIVES: ",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                    for (i in 0 until lives.coerceAtLeast(0)) {
                        Text(
                            text = "🟡",
                            fontSize = 13.sp
                        )
                    }
                }

                // Audio & Quick actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("sound_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            contentDescription = "Sound Toggle",
                            tint = if (isMuted) TextSecondary else NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenDifficulty,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Difficulty",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PowerUpStatusBar(gameState: UiGameState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Frightened Ghosts Bar
        if (gameState.frightenedTimerMs > 0L) {
            val progress = (gameState.frightenedTimerMs.toFloat() / gameState.difficulty.frightenedDurationMs).coerceIn(0f, 1f)
            PowerUpIndicatorPill(
                emoji = "⭐",
                title = "GHOSTS VULNERABLE",
                color = Color(0xFF1E88E5),
                progress = progress,
                modifier = Modifier.weight(1f)
            )
        }

        // Speed Boost Bar
        if (gameState.pacman.speedBoostRemainingMs > 0L) {
            val progress = (gameState.pacman.speedBoostRemainingMs.toFloat() / 6000f).coerceIn(0f, 1f)
            PowerUpIndicatorPill(
                emoji = "⚡",
                title = "TURBO",
                color = NeonGreen,
                progress = progress,
                modifier = Modifier.weight(1f)
            )
        }

        // Freeze Bar
        if (gameState.freezeTimerMs > 0L) {
            val progress = (gameState.freezeTimerMs.toFloat() / 4500f).coerceIn(0f, 1f)
            PowerUpIndicatorPill(
                emoji = "❄️",
                title = "FROZEN",
                color = NeonCyan,
                progress = progress,
                modifier = Modifier.weight(1f)
            )
        }

        // Shield Bar
        if (gameState.pacman.shieldActive) {
            val progress = (gameState.pacman.shieldRemainingMs.toFloat() / 8000f).coerceIn(0f, 1f)
            PowerUpIndicatorPill(
                emoji = "🛡️",
                title = "SHIELD",
                color = NeonPink,
                progress = progress,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PowerUpIndicatorPill(
    emoji: String,
    title: String,
    color: Color,
    progress: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(26.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.2f))
            .border(1.dp, color, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        // Progress fill
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress)
                .background(color.copy(alpha = 0.35f))
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 2.dp)
        ) {
            Text(text = emoji, fontSize = 12.sp)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = color
            )
        }
    }
}
