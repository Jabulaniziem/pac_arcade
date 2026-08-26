package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.model.*
import kotlin.math.*
import kotlin.random.Random

class PacGameEngine(
    var difficulty: Difficulty = Difficulty.NORMAL,
    val audio: ArcadeAudioEngine = ArcadeAudioEngine()
) {
    var maze: Array<IntArray> = MazeData.getMapForLevel(1)
    var level: Int = 1
    var score: Int = 0
    var lives: Int = difficulty.startingLives
    var gameStatus: GameStatus = GameStatus.READY
    var pelletsLeft: Int = 0
    var totalPellets: Int = 0

    var pacman = PacmanState()
    var ghosts = mutableListOf<GhostEntity>()
    var activeFruit: ActiveFruit? = null
    var floatingScores = mutableListOf<FloatingScore>()
    var particles = mutableListOf<Particle>()

    var frightenedTimerMs: Long = 0L
    var frightenedGhostStreak: Int = 0
    var freezeTimerMs: Long = 0L
    var fruitSpawnTimerMs: Long = 20000L
    var globalTimerMs: Long = 0L
    var screenShake: Float = 0f
    var deathAnimationProgress: Float = 0f

    var stats = GameSessionStats()

    private val spawnPacX = 10f
    private val spawnPacY = 16f

    init {
        resetGame(difficulty, 1)
    }

    fun resetGame(diff: Difficulty = difficulty, startLevel: Int = 1) {
        difficulty = diff
        level = startLevel
        score = 0
        lives = diff.startingLives
        stats = GameSessionStats()
        loadLevel(level)
        gameStatus = GameStatus.READY
    }

    fun loadLevel(targetLevel: Int) {
        level = targetLevel
        maze = MazeData.getMapForLevel(level)
        totalPellets = 0
        for (r in 0 until MazeData.ROWS) {
            for (c in 0 until MazeData.COLS) {
                val t = maze[r][c]
                if (t == TileType.PELLET.code || t == TileType.ENERGIZER.code ||
                    t == TileType.POWER_SPEED.code || t == TileType.POWER_FREEZE.code ||
                    t == TileType.POWER_SHIELD.code || t == TileType.POWER_BOMB.code) {
                    totalPellets++
                }
            }
        }
        pelletsLeft = totalPellets
        frightenedTimerMs = 0L
        frightenedGhostStreak = 0
        freezeTimerMs = 0L
        fruitSpawnTimerMs = 15000L
        activeFruit = null
        resetPositions()
        gameStatus = GameStatus.READY
    }

    fun resetPositions() {
        pacman = PacmanState(
            x = spawnPacX,
            y = spawnPacY,
            dir = Direction.NONE,
            nextDir = Direction.NONE,
            mouthAngle = 0f,
            isMouthOpening = true,
            shieldActive = false,
            shieldRemainingMs = 0L,
            speedBoostRemainingMs = 0L
        )

        val ghostTypes = when (difficulty.ghostCount) {
            3 -> listOf(GhostType.BLINKY, GhostType.PINKY, GhostType.INKY)
            4 -> listOf(GhostType.BLINKY, GhostType.PINKY, GhostType.INKY, GhostType.CLYDE)
            else -> listOf(GhostType.BLINKY, GhostType.PINKY, GhostType.INKY, GhostType.CLYDE, GhostType.PHANTOM)
        }

        ghosts = ghostTypes.mapIndexed { idx, type ->
            val startX = when (type) {
                GhostType.BLINKY -> 10f
                GhostType.PINKY -> 9f
                GhostType.INKY -> 10f
                GhostType.CLYDE -> 11f
                GhostType.PHANTOM -> 10f
            }
            val startY = when (type) {
                GhostType.BLINKY -> 8f
                else -> 10f
            }
            val releaseDelay = when (type) {
                GhostType.BLINKY -> 0L
                GhostType.PINKY -> 2000L
                GhostType.INKY -> 4500L
                GhostType.CLYDE -> 7500L
                GhostType.PHANTOM -> 10500L
            }
            val initialState = if (type == GhostType.BLINKY) GhostState.CHASE else GhostState.IN_HOUSE
            GhostEntity(
                id = idx,
                type = type,
                x = startX,
                y = startY,
                dir = if (type == GhostType.BLINKY) Direction.LEFT else Direction.UP,
                state = initialState,
                houseReleaseDelayMs = releaseDelay
            )
        }.toMutableList()
    }

    fun setNextDirection(dir: Direction) {
        if (gameStatus == GameStatus.READY) {
            gameStatus = GameStatus.PLAYING
        }
        if (gameStatus != GameStatus.PLAYING) return

        pacman = pacman.copy(nextDir = dir)
        // Immediate 180 reverse turnaround
        if (dir == pacman.dir.opposite()) {
            pacman = pacman.copy(dir = dir)
        }
    }

    fun update(deltaSeconds: Float) {
        val dt = deltaSeconds.coerceIn(0.001f, 0.05f)
        val deltaMs = (dt * 1000f).toLong()
        globalTimerMs += deltaMs

        if (screenShake > 0f) {
            screenShake = maxOf(0f, screenShake - dt * 5f)
        }

        updateParticlesAndScores(dt, deltaMs)

        when (gameStatus) {
            GameStatus.READY -> {
                // Wait for player tap / swipe
            }
            GameStatus.PLAYING -> {
                updatePlaying(dt, deltaMs)
            }
            GameStatus.PACMAN_DYING -> {
                deathAnimationProgress += dt * 1.2f
                if (deathAnimationProgress >= 1f) {
                    deathAnimationProgress = 0f
                    if (lives <= 0) {
                        gameStatus = GameStatus.GAME_OVER
                    } else {
                        resetPositions()
                        gameStatus = GameStatus.READY
                    }
                }
            }
            GameStatus.LEVEL_COMPLETED -> {
                // Handled in UI transition
            }
            GameStatus.PAUSED, GameStatus.GAME_OVER, GameStatus.VICTORY -> {
                // Static states
            }
        }
    }

    private fun updatePlaying(dt: Float, deltaMs: Long) {
        stats = stats.copy(durationSeconds = (globalTimerMs / 1000L).toInt())

        // Timers
        if (frightenedTimerMs > 0L) {
            frightenedTimerMs = maxOf(0L, frightenedTimerMs - deltaMs)
            if (frightenedTimerMs == 0L) {
                frightenedGhostStreak = 0
                ghosts = ghosts.map { g ->
                    if (g.state == GhostState.FRIGHTENED) g.copy(state = GhostState.CHASE) else g
                }.toMutableList()
            }
        }

        if (freezeTimerMs > 0L) {
            freezeTimerMs = maxOf(0L, freezeTimerMs - deltaMs)
        }

        if (pacman.shieldRemainingMs > 0L) {
            val rem = maxOf(0L, pacman.shieldRemainingMs - deltaMs)
            pacman = pacman.copy(shieldRemainingMs = rem, shieldActive = rem > 0L)
        }

        if (pacman.speedBoostRemainingMs > 0L) {
            val rem = maxOf(0L, pacman.speedBoostRemainingMs - deltaMs)
            pacman = pacman.copy(speedBoostRemainingMs = rem)
            if (Random.nextFloat() < 0.35f) {
                createTrailParticle(pacman.x, pacman.y, Color(0xFF00E676))
            }
        }

        // Fruit spawn logic
        fruitSpawnTimerMs -= deltaMs
        if (fruitSpawnTimerMs <= 0L && activeFruit == null) {
            activeFruit = ActiveFruit(
                type = FruitType.forLevel(level),
                col = 10,
                row = 12,
                remainingMs = 10000L
            )
            fruitSpawnTimerMs = 25000L
        }
        activeFruit?.let { fruit ->
            val rem = fruit.remainingMs - deltaMs
            if (rem <= 0) {
                activeFruit = null
            } else {
                activeFruit = fruit.copy(remainingMs = rem)
            }
        }

        // Update Pac-Man
        updatePacman(dt)

        // Update Ghosts
        if (freezeTimerMs <= 0L) {
            updateGhosts(dt, deltaMs)
        }

        // Collisions
        checkCollisions()

        // Check Win Condition
        if (pelletsLeft <= 0) {
            audio.playLevelClear()
            gameStatus = GameStatus.LEVEL_COMPLETED
            spawnVictoryParticles(pacman.x, pacman.y)
        }
    }

    private fun updatePacman(dt: Float) {
        val baseSpeed = 5.0f * difficulty.pacmanSpeedMultiplier * (1f + (level - 1) * 0.03f)
        val actualSpeed = if (pacman.speedBoostRemainingMs > 0L) baseSpeed * 1.75f else baseSpeed

        // Try apply nextDir
        if (pacman.nextDir != Direction.NONE && pacman.nextDir != pacman.dir) {
            if (canMoveInDirection(pacman.x, pacman.y, pacman.nextDir, isGhost = false)) {
                // Snap to alignment
                val alignedX = when (pacman.nextDir) {
                    Direction.UP, Direction.DOWN -> round(pacman.x)
                    else -> pacman.x
                }
                val alignedY = when (pacman.nextDir) {
                    Direction.LEFT, Direction.RIGHT -> round(pacman.y)
                    else -> pacman.y
                }
                pacman = pacman.copy(x = alignedX, y = alignedY, dir = pacman.nextDir)
            }
        }

        // Move in current dir
        if (pacman.dir != Direction.NONE) {
            if (canMoveInDirection(pacman.x, pacman.y, pacman.dir, isGhost = false)) {
                var newX = pacman.x + pacman.dir.dx * actualSpeed * dt
                var newY = pacman.y + pacman.dir.dy * actualSpeed * dt

                // Tunnel wrap
                if (newX < -0.5f) newX = (MazeData.COLS - 0.5f)
                if (newX > MazeData.COLS - 0.5f) newX = -0.5f
                if (newY < -0.5f) newY = (MazeData.ROWS - 0.5f)
                if (newY > MazeData.ROWS - 0.5f) newY = -0.5f

                // Animate mouth
                val mouthDelta = dt * 140f
                var mouthAngle = pacman.mouthAngle
                var mouthOpening = pacman.isMouthOpening
                if (mouthOpening) {
                    mouthAngle += mouthDelta
                    if (mouthAngle >= 45f) {
                        mouthAngle = 45f
                        mouthOpening = false
                    }
                } else {
                    mouthAngle -= mouthDelta
                    if (mouthAngle <= 0f) {
                        mouthAngle = 0f
                        mouthOpening = true
                    }
                }

                pacman = pacman.copy(
                    x = newX,
                    y = newY,
                    mouthAngle = mouthAngle,
                    isMouthOpening = mouthOpening
                )

                // Eat tile items
                val tileCol = round(newX).toInt().coerceIn(0, MazeData.COLS - 1)
                val tileRow = round(newY).toInt().coerceIn(0, MazeData.ROWS - 1)
                val distFromCenter = hypot(newX - tileCol, newY - tileRow)

                if (distFromCenter < 0.4f) {
                    handleEatTile(tileCol, tileRow)
                }

                // Check fruit eating
                activeFruit?.let { fruit ->
                    if (tileCol == fruit.col && tileRow == fruit.row && distFromCenter < 0.5f) {
                        val pts = fruit.type.points
                        score += pts
                        stats = stats.copy(fruitsEaten = stats.fruitsEaten + 1, totalScore = score)
                        audio.playFruitEaten()
                        addFloatingScore("+${pts}", fruit.col.toFloat(), fruit.row.toFloat(), fruit.type.color)
                        spawnFruitParticles(fruit.col.toFloat(), fruit.row.toFloat(), fruit.type.color)
                        activeFruit = null
                    }
                }
            } else {
                // Wall hit - stop
                pacman = pacman.copy(
                    x = round(pacman.x),
                    y = round(pacman.y),
                    dir = Direction.NONE
                )
            }
        }
    }

    private fun handleEatTile(c: Int, r: Int) {
        val tile = maze[r][c]
        if (tile == TileType.EMPTY.code || tile == TileType.WALL.code ||
            tile == TileType.GHOST_HOUSE_DOOR.code || tile == TileType.GHOST_HOUSE_INTERIOR.code) {
            return
        }

        when (tile) {
            TileType.PELLET.code -> {
                maze[r][c] = TileType.EMPTY.code
                score += 10
                pelletsLeft--
                stats = stats.copy(pelletsEaten = stats.pelletsEaten + 1, totalScore = score)
                audio.playChomp()
                createEatParticle(c.toFloat(), r.toFloat(), Color(0xFFFFD54F))
            }
            TileType.ENERGIZER.code -> {
                maze[r][c] = TileType.EMPTY.code
                score += 50
                pelletsLeft--
                stats = stats.copy(
                    energizersEaten = stats.energizersEaten + 1,
                    totalScore = score
                )
                frightenedTimerMs = difficulty.frightenedDurationMs
                frightenedGhostStreak = 0
                audio.playPowerPellet()
                addFloatingScore("+50", c.toFloat(), r.toFloat(), Color(0xFFFFEB3B))
                spawnBurstParticles(c.toFloat(), r.toFloat(), Color(0xFFFFEB3B), 16)

                // Trigger frightened state for eligible ghosts
                ghosts = ghosts.map { g ->
                    if (g.state == GhostState.CHASE || g.state == GhostState.SCATTER) {
                        g.copy(
                            state = GhostState.FRIGHTENED,
                            dir = g.dir.opposite()
                        )
                    } else g
                }.toMutableList()
            }
            TileType.POWER_SPEED.code -> {
                maze[r][c] = TileType.EMPTY.code
                score += 100
                pelletsLeft--
                pacman = pacman.copy(speedBoostRemainingMs = PowerUpType.SPEED_BOOST.durationMs)
                stats = stats.copy(powerUpsCollected = stats.powerUpsCollected + 1, totalScore = score)
                audio.playPowerUp()
                addFloatingScore("⚡ TURBO!", c.toFloat(), r.toFloat(), Color(0xFF00E676))
                spawnBurstParticles(c.toFloat(), r.toFloat(), Color(0xFF00E676), 20)
            }
            TileType.POWER_FREEZE.code -> {
                maze[r][c] = TileType.EMPTY.code
                score += 100
                pelletsLeft--
                freezeTimerMs = PowerUpType.TIME_FREEZE.durationMs
                stats = stats.copy(powerUpsCollected = stats.powerUpsCollected + 1, totalScore = score)
                audio.playPowerUp()
                addFloatingScore("❄️ FREEZE!", c.toFloat(), r.toFloat(), Color(0xFF00B0FF))
                spawnBurstParticles(c.toFloat(), r.toFloat(), Color(0xFF00B0FF), 20)
            }
            TileType.POWER_SHIELD.code -> {
                maze[r][c] = TileType.EMPTY.code
                score += 100
                pelletsLeft--
                pacman = pacman.copy(shieldActive = true, shieldRemainingMs = PowerUpType.FORCE_SHIELD.durationMs)
                stats = stats.copy(powerUpsCollected = stats.powerUpsCollected + 1, totalScore = score)
                audio.playPowerUp()
                addFloatingScore("🛡️ SHIELD!", c.toFloat(), r.toFloat(), Color(0xFFE040FB))
                spawnBurstParticles(c.toFloat(), r.toFloat(), Color(0xFFE040FB), 20)
            }
            TileType.POWER_BOMB.code -> {
                maze[r][c] = TileType.EMPTY.code
                score += 300
                pelletsLeft--
                stats = stats.copy(powerUpsCollected = stats.powerUpsCollected + 1, totalScore = score)
                screenShake = 1.2f
                audio.playBomb()
                addFloatingScore("💣 EMP BLAST!", c.toFloat(), r.toFloat(), Color(0xFFFF1744))
                spawnBurstParticles(c.toFloat(), r.toFloat(), Color(0xFFFF1744), 30)

                // Blast active ghosts back to house
                ghosts = ghosts.map { g ->
                    if (g.state == GhostState.CHASE || g.state == GhostState.SCATTER || g.state == GhostState.FRIGHTENED) {
                        spawnBurstParticles(g.x, g.y, g.type.baseColor, 12)
                        g.copy(
                            state = GhostState.EATEN,
                            targetX = 10,
                            targetY = 10
                        )
                    } else g
                }.toMutableList()
            }
        }
    }

    private fun updateGhosts(dt: Float, deltaMs: Long) {
        val baseGhostSpeed = 4.2f * difficulty.ghostSpeedMultiplier * (1f + (level - 1) * 0.04f)

        ghosts = ghosts.mapIndexed { _, ghost ->
            var g = ghost

            // House release timer
            if (g.houseReleaseDelayMs > 0L) {
                g = g.copy(houseReleaseDelayMs = maxOf(0L, g.houseReleaseDelayMs - deltaMs))
            }

            when (g.state) {
                GhostState.IN_HOUSE -> {
                    if (g.houseReleaseDelayMs <= 0L) {
                        g = g.copy(state = GhostState.LEAVING_HOUSE)
                    } else {
                        // Bob up and down inside house
                        val newY = 10f + 0.3f * sin(globalTimerMs / 200.0).toFloat()
                        g = g.copy(y = newY)
                    }
                }
                GhostState.LEAVING_HOUSE -> {
                    val targetDoorX = 10f
                    val targetDoorY = 8f
                    val dx = targetDoorX - g.x
                    val dy = targetDoorY - g.y
                    val dist = hypot(dx, dy)
                    if (dist < 0.15f) {
                        g = g.copy(
                            x = targetDoorX,
                            y = targetDoorY,
                            state = if (frightenedTimerMs > 0L) GhostState.FRIGHTENED else GhostState.CHASE,
                            dir = Direction.LEFT
                        )
                    } else {
                        val step = baseGhostSpeed * 0.6f * dt
                        val nx = g.x + (dx / dist) * minOf(step, dist)
                        val ny = g.y + (dy / dist) * minOf(step, dist)
                        g = g.copy(x = nx, y = ny, dir = Direction.UP)
                    }
                }
                GhostState.EATEN -> {
                    // Fast return to ghost house door
                    val targetHouseX = 10f
                    val targetHouseY = 9f
                    val dx = targetHouseX - g.x
                    val dy = targetHouseY - g.y
                    val dist = hypot(dx, dy)
                    if (dist < 0.25f) {
                        // Reached house, revive
                        g = g.copy(
                            x = 10f,
                            y = 10f,
                            state = GhostState.LEAVING_HOUSE,
                            dir = Direction.UP
                        )
                    } else {
                        val eatenSpeed = baseGhostSpeed * 2.2f * dt
                        val chosenDir = pickBestDirectionForTarget(g.x, g.y, g.dir, targetHouseX.toInt(), targetHouseY.toInt(), isGhost = true, canUseGhostDoor = true)
                        var nx = g.x + chosenDir.dx * eatenSpeed
                        var ny = g.y + chosenDir.dy * eatenSpeed
                        // Wrap
                        if (nx < -0.5f) nx = MazeData.COLS - 0.5f
                        if (nx > MazeData.COLS - 0.5f) nx = -0.5f
                        g = g.copy(x = nx, y = ny, dir = chosenDir)
                    }
                }
                GhostState.CHASE, GhostState.SCATTER, GhostState.FRIGHTENED -> {
                    val speed = when {
                        g.state == GhostState.FRIGHTENED -> baseGhostSpeed * 0.55f
                        g.type == GhostType.BLINKY && pelletsLeft < totalPellets * 0.2f -> baseGhostSpeed * 1.2f
                        else -> baseGhostSpeed
                    }

                    val (targetX, targetY) = calculateGhostTarget(g)
                    val chosenDir = if (g.state == GhostState.FRIGHTENED) {
                        pickFrightenedDirection(g.x, g.y, g.dir)
                    } else {
                        pickBestDirectionForTarget(g.x, g.y, g.dir, targetX, targetY, isGhost = true, canUseGhostDoor = false)
                    }

                    var nx = g.x + chosenDir.dx * speed * dt
                    var ny = g.y + chosenDir.dy * speed * dt

                    // Tunnel wrap
                    if (nx < -0.5f) nx = MazeData.COLS - 0.5f
                    if (nx > MazeData.COLS - 0.5f) nx = -0.5f
                    if (ny < -0.5f) ny = MazeData.ROWS - 0.5f
                    if (ny > MazeData.ROWS - 0.5f) ny = -0.5f

                    g = g.copy(
                        x = nx,
                        y = ny,
                        dir = chosenDir,
                        targetX = targetX,
                        targetY = targetY
                    )
                }
            }
            g
        }.toMutableList()
    }

    private fun calculateGhostTarget(ghost: GhostEntity): Pair<Int, Int> {
        val pacCol = round(pacman.x).toInt()
        val pacRow = round(pacman.y).toInt()

        // Scatter mode cycle (7 seconds scatter every 25 seconds)
        val cycle = (globalTimerMs / 1000L) % 28L
        val isScatter = cycle < 6L

        if (isScatter && ghost.state != GhostState.FRIGHTENED) {
            return Pair(ghost.type.homeCorner.col, ghost.type.homeCorner.row)
        }

        return when (ghost.type) {
            GhostType.BLINKY -> {
                // Direct chaser
                Pair(pacCol, pacRow)
            }
            GhostType.PINKY -> {
                // Predictor (4 tiles ahead)
                val targetX = pacCol + pacman.dir.dx * 4
                val targetY = pacRow + pacman.dir.dy * 4
                Pair(targetX.coerceIn(0, MazeData.COLS - 1), targetY.coerceIn(0, MazeData.ROWS - 1))
            }
            GhostType.INKY -> {
                // Flanker
                val blinky = ghosts.find { it.type == GhostType.BLINKY }
                val bx = blinky?.x?.toInt() ?: pacCol
                val by = blinky?.y?.toInt() ?: pacRow
                val pivotX = pacCol + pacman.dir.dx * 2
                val pivotY = pacRow + pacman.dir.dy * 2
                val targetX = pivotX + (pivotX - bx)
                val targetY = pivotY + (pivotY - by)
                Pair(targetX.coerceIn(0, MazeData.COLS - 1), targetY.coerceIn(0, MazeData.ROWS - 1))
            }
            GhostType.CLYDE -> {
                // Coward: chase when > 8 tiles, scatter when closer
                val dist = hypot((ghost.x - pacman.x).toDouble(), (ghost.y - pacman.y).toDouble())
                if (dist > 8.0) {
                    Pair(pacCol, pacRow)
                } else {
                    Pair(ghost.type.homeCorner.col, ghost.type.homeCorner.row)
                }
            }
            GhostType.PHANTOM -> {
                // Glitch Cyber Ghost: fast switches between direct chase and unpredictable flanking
                val glitchSeed = (globalTimerMs / 3000L) % 3L
                when (glitchSeed) {
                    0L -> Pair(pacCol, pacRow)
                    1L -> Pair(MazeData.COLS - 1 - pacCol, MazeData.ROWS - 1 - pacRow)
                    else -> Pair(Random.nextInt(MazeData.COLS), Random.nextInt(MazeData.ROWS))
                }
            }
        }
    }

    private fun pickBestDirectionForTarget(
        x: Float,
        y: Float,
        currentDir: Direction,
        tx: Int,
        ty: Int,
        isGhost: Boolean,
        canUseGhostDoor: Boolean
    ): Direction {
        val col = round(x).toInt()
        val row = round(y).toInt()
        val distToCenter = hypot(x - col, y - row)

        // Only choose new direction at intersections/near tile center
        if (distToCenter > 0.35f && currentDir != Direction.NONE) {
            return currentDir
        }

        val candidates = listOf(Direction.UP, Direction.LEFT, Direction.DOWN, Direction.RIGHT)
            .filter { it != currentDir.opposite() } // Cannot immediately reverse in normal state
            .filter { canStepTile(col + it.dx, row + it.dy, isGhost, canUseGhostDoor) }

        if (candidates.isEmpty()) {
            return if (canStepTile(col + currentDir.opposite().dx, row + currentDir.opposite().dy, isGhost, canUseGhostDoor)) {
                currentDir.opposite()
            } else currentDir
        }

        // Pick direction with shortest Euclidean distance to target tile
        return candidates.minByOrNull { dir ->
            val nextCol = col + dir.dx
            val nextRow = row + dir.dy
            val dx = nextCol - tx
            val dy = nextRow - ty
            (dx * dx + dy * dy).toFloat()
        } ?: currentDir
    }

    private fun pickFrightenedDirection(x: Float, y: Float, currentDir: Direction): Direction {
        val col = round(x).toInt()
        val row = round(y).toInt()
        val distToCenter = hypot(x - col, y - row)

        if (distToCenter > 0.35f && currentDir != Direction.NONE) {
            return currentDir
        }

        val candidates = listOf(Direction.UP, Direction.LEFT, Direction.DOWN, Direction.RIGHT)
            .filter { it != currentDir.opposite() }
            .filter { canStepTile(col + it.dx, row + it.dy, isGhost = true, canUseGhostDoor = false) }

        return candidates.randomOrNull() ?: currentDir
    }

    private fun canMoveInDirection(x: Float, y: Float, dir: Direction, isGhost: Boolean): Boolean {
        val col = round(x).toInt()
        val row = round(y).toInt()

        // If turning perpendicular, check alignment
        if (dir.dx != 0 && abs(y - row) > 0.35f) return false
        if (dir.dy != 0 && abs(x - col) > 0.35f) return false

        val nextCol = col + dir.dx
        val nextRow = row + dir.dy
        return canStepTile(nextCol, nextRow, isGhost, canUseGhostDoor = false)
    }

    private fun canStepTile(c: Int, r: Int, isGhost: Boolean, canUseGhostDoor: Boolean): Boolean {
        // Horizontal tunnel wrap boundaries
        if ((r == 10 || r == 9 || r == 7 || r == 13) && (c < 0 || c >= MazeData.COLS)) return true
        if (r < 0 || r >= MazeData.ROWS || c < 0 || c >= MazeData.COLS) return false

        val tile = maze[r][c]
        if (tile == TileType.WALL.code) return false
        if (tile == TileType.GHOST_HOUSE_DOOR.code) {
            return isGhost && canUseGhostDoor
        }
        if (tile == TileType.GHOST_HOUSE_INTERIOR.code) {
            return isGhost && canUseGhostDoor
        }
        return true
    }

    private fun checkCollisions() {
        for (i in ghosts.indices) {
            val ghost = ghosts[i]
            val dist = hypot(pacman.x - ghost.x, pacman.y - ghost.y)
            if (dist < 0.75f) {
                when (ghost.state) {
                    GhostState.FRIGHTENED -> {
                        // Ghost eaten!
                        frightenedGhostStreak++
                        val streakMultiplier = 1 shl (frightenedGhostStreak.coerceIn(1, 4))
                        val pointsAwarded = 100 * streakMultiplier
                        score += pointsAwarded
                        stats = stats.copy(ghostsEaten = stats.ghostsEaten + 1, totalScore = score)

                        ghosts[i] = ghost.copy(state = GhostState.EATEN)
                        audio.playGhostEaten()
                        addFloatingScore("+${pointsAwarded}", ghost.x, ghost.y, Color(0xFF00E5FF))
                        spawnGhostEatenParticles(ghost.x, ghost.y, ghost.type.baseColor)
                    }
                    GhostState.CHASE, GhostState.SCATTER -> {
                        if (pacman.shieldActive) {
                            // Shield absorbs hit
                            pacman = pacman.copy(shieldActive = false, shieldRemainingMs = 0L)
                            screenShake = 0.8f
                            audio.playBomb()
                            addFloatingScore("SHIELD BROKEN!", pacman.x, pacman.y, Color(0xFFE040FB))
                            spawnBurstParticles(ghost.x, ghost.y, Color(0xFFE040FB), 24)
                            ghosts[i] = ghost.copy(
                                state = GhostState.EATEN,
                                targetX = 10,
                                targetY = 10
                            )
                        } else {
                            // Pacman dies
                            lives--
                            screenShake = 1.0f
                            deathAnimationProgress = 0f
                            gameStatus = GameStatus.PACMAN_DYING
                            audio.playDeath()
                            spawnPacmanDeathParticles(pacman.x, pacman.y)
                            break
                        }
                    }
                    GhostState.IN_HOUSE, GhostState.LEAVING_HOUSE, GhostState.EATEN -> {
                        // Harmless
                    }
                }
            }
        }
    }

    private fun addFloatingScore(text: String, x: Float, y: Float, color: Color) {
        floatingScores.add(
            FloatingScore(
                text = text,
                x = x,
                y = y,
                color = color,
                alpha = 1f,
                lifeMs = 1200L
            )
        )
    }

    private fun updateParticlesAndScores(dt: Float, deltaMs: Long) {
        // Floating scores
        val updatedScores = mutableListOf<FloatingScore>()
        for (fs in floatingScores) {
            val rem = fs.lifeMs - deltaMs
            if (rem > 0) {
                val alpha = (rem.toFloat() / 1200f).coerceIn(0f, 1f)
                val newY = fs.y - dt * 1.0f
                updatedScores.add(fs.copy(y = newY, alpha = alpha, lifeMs = rem))
            }
        }
        floatingScores = updatedScores

        // Particles
        val updatedParticles = mutableListOf<Particle>()
        for (p in particles) {
            val newLife = p.life - dt * 1.5f
            if (newLife > 0) {
                updatedParticles.add(
                    p.copy(
                        x = p.x + p.vx * dt,
                        y = p.y + p.vy * dt,
                        life = newLife
                    )
                )
            }
        }
        particles = updatedParticles
    }

    private fun createEatParticle(x: Float, y: Float, color: Color) {
        for (i in 0 until 4) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val speed = Random.nextFloat() * 2f + 1f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    color = color,
                    size = Random.nextFloat() * 3f + 2f,
                    life = 0.5f,
                    maxLife = 0.5f
                )
            )
        }
    }

    private fun createTrailParticle(x: Float, y: Float, color: Color) {
        particles.add(
            Particle(
                x = x + (Random.nextFloat() - 0.5f) * 0.3f,
                y = y + (Random.nextFloat() - 0.5f) * 0.3f,
                vx = (Random.nextFloat() - 0.5f) * 0.5f,
                vy = (Random.nextFloat() - 0.5f) * 0.5f,
                color = color,
                size = Random.nextFloat() * 4f + 3f,
                life = 0.4f,
                maxLife = 0.4f
            )
        )
    }

    private fun spawnBurstParticles(x: Float, y: Float, color: Color, count: Int) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val speed = Random.nextFloat() * 4f + 1.5f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    color = color,
                    size = Random.nextFloat() * 5f + 3f,
                    life = 0.8f,
                    maxLife = 0.8f
                )
            )
        }
    }

    private fun spawnGhostEatenParticles(x: Float, y: Float, color: Color) {
        spawnBurstParticles(x, y, Color(0xFF00E5FF), 18)
        spawnBurstParticles(x, y, color, 12)
    }

    private fun spawnFruitParticles(x: Float, y: Float, color: Color) {
        spawnBurstParticles(x, y, color, 16)
        spawnBurstParticles(x, y, Color(0xFFFFD54F), 10)
    }

    private fun spawnPacmanDeathParticles(x: Float, y: Float) {
        for (i in 0 until 30) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val speed = Random.nextFloat() * 5f + 2f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    color = Color(0xFFFFEB3B),
                    size = Random.nextFloat() * 6f + 3f,
                    life = 1.0f,
                    maxLife = 1.0f
                )
            )
        }
    }

    private fun spawnVictoryParticles(x: Float, y: Float) {
        val colors = listOf(Color(0xFFFFEB3B), Color(0xFF00E676), Color(0xFF00E5FF), Color(0xFFFF4081), Color(0xFFB388FF))
        for (i in 0 until 50) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val speed = Random.nextFloat() * 7f + 2f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    color = colors.random(),
                    size = Random.nextFloat() * 7f + 4f,
                    life = 1.2f,
                    maxLife = 1.2f
                )
            )
        }
    }
}
