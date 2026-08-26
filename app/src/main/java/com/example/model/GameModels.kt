package com.example.model

import androidx.compose.ui.graphics.Color

enum class Difficulty(
    val displayName: String,
    val subtitle: String,
    val pacmanSpeedMultiplier: Float,
    val ghostSpeedMultiplier: Float,
    val frightenedDurationMs: Long,
    val startingLives: Int,
    val color: Color,
    val ghostCount: Int
) {
    EASY(
        displayName = "Easy (Chill)",
        subtitle = "Slower ghosts, 10s power pellets, 4 lives",
        pacmanSpeedMultiplier = 1.05f,
        ghostSpeedMultiplier = 0.70f,
        frightenedDurationMs = 10000L,
        startingLives = 4,
        color = Color(0xFF4CAF50),
        ghostCount = 3
    ),
    NORMAL(
        displayName = "Normal (Arcade)",
        subtitle = "Classic arcade speed & timing, 3 lives",
        pacmanSpeedMultiplier = 1.0f,
        ghostSpeedMultiplier = 0.90f,
        frightenedDurationMs = 7000L,
        startingLives = 3,
        color = Color(0xFFFFB300),
        ghostCount = 4
    ),
    HARD(
        displayName = "Hard (Turbo)",
        subtitle = "Fast ghosts, 4s power pellets, 5 ghosts",
        pacmanSpeedMultiplier = 1.1f,
        ghostSpeedMultiplier = 1.15f,
        frightenedDurationMs = 4000L,
        startingLives = 2,
        color = Color(0xFFFF5722),
        ghostCount = 5
    ),
    INSANE(
        displayName = "Insane (Nightmare)",
        subtitle = "Ultra speed, 2.5s pellets, relentless AI, 1 life",
        pacmanSpeedMultiplier = 1.2f,
        ghostSpeedMultiplier = 1.35f,
        frightenedDurationMs = 2500L,
        startingLives = 1,
        color = Color(0xFFE91E63),
        ghostCount = 5
    )
}

enum class Direction(val dx: Int, val dy: Int, val angle: Float) {
    NONE(0, 0, 0f),
    UP(0, -1, 270f),
    DOWN(0, 1, 90f),
    LEFT(-1, 0, 180f),
    RIGHT(1, 0, 0f);

    fun opposite(): Direction = when (this) {
        UP -> DOWN
        DOWN -> UP
        LEFT -> RIGHT
        RIGHT -> LEFT
        NONE -> NONE
    }
}

enum class TileType(val code: Int) {
    EMPTY(0),
    WALL(1),
    PELLET(2),
    ENERGIZER(3),
    GHOST_HOUSE_DOOR(4),
    GHOST_HOUSE_INTERIOR(5),
    WARP_TUNNEL(6),
    POWER_SPEED(7),
    POWER_FREEZE(8),
    POWER_SHIELD(9),
    POWER_BOMB(10);

    companion object {
        fun fromCode(code: Int): TileType = entries.find { it.code == code } ?: EMPTY
    }
}

enum class GhostType(
    val ghostName: String,
    val nickname: String,
    val personality: String,
    val baseColor: Color,
    val homeCorner: GridPos
) {
    BLINKY(
        ghostName = "Blinky",
        nickname = "Shadow",
        personality = "Relentless Chaser. Targets you directly and accelerates when pellets run low.",
        baseColor = Color(0xFFFF3333),
        homeCorner = GridPos(19, 0)
    ),
    PINKY(
        ghostName = "Pinky",
        nickname = "Speedy",
        personality = "Ambusher. Predicts your moves and targets 4 tiles ahead of you.",
        baseColor = Color(0xFFFF85C0),
        homeCorner = GridPos(1, 0)
    ),
    INKY(
        ghostName = "Inky",
        nickname = "Bashful",
        personality = "Flanker. Uses Blinky's position to coordinate pincer traps.",
        baseColor = Color(0xFF00E5FF),
        homeCorner = GridPos(19, 21)
    ),
    CLYDE(
        ghostName = "Clyde",
        nickname = "Pokey",
        personality = "Coward. Chases from afar, but flees to his corner when close.",
        baseColor = Color(0xFFFF9100),
        homeCorner = GridPos(1, 21)
    ),
    PHANTOM(
        ghostName = "Phantom",
        nickname = "Glitch",
        personality = "Mystery Cyber Ghost. Unpredictable pathing with sudden phase dashes.",
        baseColor = Color(0xFFB388FF),
        homeCorner = GridPos(10, 10)
    )
}

enum class GhostState {
    IN_HOUSE,
    LEAVING_HOUSE,
    CHASE,
    SCATTER,
    FRIGHTENED,
    EATEN
}

enum class PowerUpType(
    val title: String,
    val description: String,
    val iconEmoji: String,
    val color: Color,
    val durationMs: Long
) {
    ENERGIZER("Energizer", "Turn ghosts vulnerable & eat them!", "⭐", Color(0xFFFFEB3B), 7000L),
    SPEED_BOOST("Turbo Surge", "2x Player Speed + Neon Dash trail", "⚡", Color(0xFF00E676), 6000L),
    TIME_FREEZE("Chrono Freeze", "Freezes all ghosts in their tracks", "❄️", Color(0xFF00B0FF), 4500L),
    FORCE_SHIELD("Plasma Shield", "Blocks one ghost collision safely", "🛡️", Color(0xFFE040FB), 8000L),
    EMP_BOMB("EMP Shockwave", "Clears area & banishes ghosts to cage", "💣", Color(0xFFFF1744), 0L),
    BONUS_FRUIT("Bonus Fruit", "Extra score multiplier", "🍒", Color(0xFFFF5252), 0L)
}

enum class FruitType(val fruitName: String, val points: Int, val emoji: String, val color: Color) {
    CHERRY("Cherry", 100, "🍒", Color(0xFFFF1744)),
    STRAWBERRY("Strawberry", 300, "🍓", Color(0xFFFF4081)),
    ORANGE("Orange", 500, "🍊", Color(0xFFFF9100)),
    APPLE("Apple", 700, "🍎", Color(0xFFF44336)),
    MELON("Melon", 1000, "🍈", Color(0xFF76FF03)),
    GALAXIAN("Galaxian Flag", 2000, "🛸", Color(0xFFFFEA00)),
    BELL("Bell", 3000, "🔔", Color(0xFFFFD600)),
    KEY("Key", 5000, "🔑", Color(0xFF00E5FF));

    companion object {
        fun forLevel(level: Int): FruitType = when (level) {
            1 -> CHERRY
            2 -> STRAWBERRY
            3 -> ORANGE
            4 -> APPLE
            5 -> MELON
            6 -> GALAXIAN
            7 -> BELL
            else -> KEY
        }
    }
}

data class GridPos(val col: Int, val row: Int)

data class PacmanState(
    val x: Float = 10f,
    val y: Float = 16f,
    val dir: Direction = Direction.NONE,
    val nextDir: Direction = Direction.NONE,
    val mouthAngle: Float = 0f,
    val isMouthOpening: Boolean = true,
    val shieldActive: Boolean = false,
    val shieldRemainingMs: Long = 0L,
    val speedBoostRemainingMs: Long = 0L
)

data class GhostEntity(
    val id: Int,
    val type: GhostType,
    val x: Float,
    val y: Float,
    val dir: Direction = Direction.UP,
    val state: GhostState = GhostState.IN_HOUSE,
    val houseReleaseDelayMs: Long = 0L,
    val targetX: Int = 0,
    val targetY: Int = 0,
    val eatenReturnProgress: Float = 0f
)

data class ActiveFruit(
    val type: FruitType,
    val col: Int,
    val row: Int,
    val remainingMs: Long
)

data class FloatingScore(
    val text: String,
    val x: Float,
    val y: Float,
    val color: Color,
    val alpha: Float = 1f,
    val lifeMs: Long = 1200L
)

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val size: Float,
    val life: Float, // 1.0 to 0.0
    val maxLife: Float = 1.0f
)

enum class GameStatus {
    READY,
    PLAYING,
    PAUSED,
    LEVEL_COMPLETED,
    PACMAN_DYING,
    GAME_OVER,
    VICTORY
}

data class GameSessionStats(
    val ghostsEaten: Int = 0,
    val pelletsEaten: Int = 0,
    val energizersEaten: Int = 0,
    val powerUpsCollected: Int = 0,
    val fruitsEaten: Int = 0,
    val totalScore: Int = 0,
    val durationSeconds: Int = 0
)
