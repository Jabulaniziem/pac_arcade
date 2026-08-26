package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import com.example.model.*
import kotlin.math.*

@Composable
fun ArcadeMazeCanvas(
    maze: Array<IntArray>,
    pacman: PacmanState,
    ghosts: List<GhostEntity>,
    activeFruit: ActiveFruit?,
    particles: List<Particle>,
    floatingScores: List<FloatingScore>,
    frightenedTimerMs: Long,
    freezeTimerMs: Long,
    gameStatus: GameStatus,
    deathProgress: Float,
    screenShake: Float,
    onDirectionChange: (Direction) -> Unit,
    modifier: Modifier = Modifier
) {
    var accumulatedDragX by remember { mutableFloatStateOf(0f) }
    var accumulatedDragY by remember { mutableFloatStateOf(0f) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        accumulatedDragX = 0f
                        accumulatedDragY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accumulatedDragX += dragAmount.x
                        accumulatedDragY += dragAmount.y

                        val threshold = 30f
                        if (abs(accumulatedDragX) > threshold || abs(accumulatedDragY) > threshold) {
                            if (abs(accumulatedDragX) > abs(accumulatedDragY)) {
                                if (accumulatedDragX > 0) onDirectionChange(Direction.RIGHT)
                                else onDirectionChange(Direction.LEFT)
                            } else {
                                if (accumulatedDragY > 0) onDirectionChange(Direction.DOWN)
                                else onDirectionChange(Direction.UP)
                            }
                            accumulatedDragX = 0f
                            accumulatedDragY = 0f
                        }
                    }
                )
            }
    ) {
        val rows = MazeData.ROWS
        val cols = MazeData.COLS
        val tileW = size.width / cols
        val tileH = size.height / rows
        val tileSize = minOf(tileW, tileH)

        val offsetX = (size.width - tileSize * cols) / 2f + (if (screenShake > 0) (Math.random().toFloat() - 0.5f) * screenShake * 20f else 0f)
        val offsetY = (size.height - tileSize * rows) / 2f + (if (screenShake > 0) (Math.random().toFloat() - 0.5f) * screenShake * 20f else 0f)

        // Background
        drawRect(
            color = Color(0xFF060814),
            topLeft = Offset(offsetX, offsetY),
            size = Size(tileSize * cols, tileSize * rows)
        )

        // Maze grid drawing
        if (maze.isNotEmpty()) {
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val tile = maze[r][c]
                    val x = offsetX + c * tileSize
                    val y = offsetY + r * tileSize

                    when (tile) {
                        TileType.WALL.code -> {
                            drawMazeWall(x, y, tileSize, r, c, maze)
                        }
                        TileType.GHOST_HOUSE_DOOR.code -> {
                            // Pink/White glowing door
                            drawLine(
                                color = Color(0xFFFF80AB),
                                start = Offset(x, y + tileSize / 2f),
                                end = Offset(x + tileSize, y + tileSize / 2f),
                                strokeWidth = 4f
                            )
                        }
                        TileType.PELLET.code -> {
                            drawCircle(
                                color = Color(0xFFFFD54F),
                                radius = tileSize * 0.12f,
                                center = Offset(x + tileSize / 2f, y + tileSize / 2f)
                            )
                        }
                        TileType.ENERGIZER.code -> {
                            // Pulsating glow
                            val pulse = (sin(System.currentTimeMillis() / 150.0).toFloat() + 1f) * 0.5f
                            val radius = tileSize * (0.28f + pulse * 0.08f)
                            drawCircle(
                                color = Color(0x55FFEE58),
                                radius = radius * 1.5f,
                                center = Offset(x + tileSize / 2f, y + tileSize / 2f)
                            )
                            drawCircle(
                                color = Color(0xFFFFEB3B),
                                radius = radius,
                                center = Offset(x + tileSize / 2f, y + tileSize / 2f)
                            )
                        }
                        TileType.POWER_SPEED.code -> {
                            drawPowerUpTile(x, y, tileSize, "⚡", Color(0xFF00E676))
                        }
                        TileType.POWER_FREEZE.code -> {
                            drawPowerUpTile(x, y, tileSize, "❄️", Color(0xFF00B0FF))
                        }
                        TileType.POWER_SHIELD.code -> {
                            drawPowerUpTile(x, y, tileSize, "🛡️", Color(0xFFE040FB))
                        }
                        TileType.POWER_BOMB.code -> {
                            drawPowerUpTile(x, y, tileSize, "💣", Color(0xFFFF1744))
                        }
                    }
                }
            }
        }

        // Active Fruit
        activeFruit?.let { fruit ->
            val fx = offsetX + fruit.col * tileSize + tileSize / 2f
            val fy = offsetY + fruit.row * tileSize + tileSize / 2f
            val pulse = (sin(System.currentTimeMillis() / 200.0).toFloat() + 1f) * 0.5f

            drawCircle(
                color = fruit.type.color.copy(alpha = 0.35f + pulse * 0.25f),
                radius = tileSize * 0.5f,
                center = Offset(fx, fy)
            )

            drawContext.canvas.nativeCanvas.apply {
                val paint = Paint().apply {
                    textSize = tileSize * 0.75f
                    textAlign = Paint.Align.CENTER
                }
                drawText(fruit.type.emoji, fx, fy + tileSize * 0.25f, paint)
            }
        }

        // Draw Pac-Man
        if (gameStatus != GameStatus.PACMAN_DYING) {
            drawPacman(pacman, offsetX, offsetY, tileSize)
        } else {
            drawDyingPacman(pacman, deathProgress, offsetX, offsetY, tileSize)
        }

        // Draw Ghosts
        val isFrightenedFlashing = frightenedTimerMs in 1L..2000L && ((frightenedTimerMs / 200L) % 2L == 0L)
        for (ghost in ghosts) {
            drawGhost(ghost, offsetX, offsetY, tileSize, isFrightenedFlashing, freezeTimerMs > 0)
        }

        // Draw Particles
        for (p in particles) {
            val px = offsetX + p.x * tileSize
            val py = offsetY + p.y * tileSize
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = p.size * (p.life / p.maxLife),
                center = Offset(px, py)
            )
        }

        // Draw Floating Scores
        for (fs in floatingScores) {
            val sx = offsetX + fs.x * tileSize + tileSize / 2f
            val sy = offsetY + fs.y * tileSize + tileSize / 2f
            drawContext.canvas.nativeCanvas.apply {
                val paint = Paint().apply {
                    color = android.graphics.Color.argb(
                        (fs.alpha * 255).toInt().coerceIn(0, 255),
                        (fs.color.red * 255).toInt(),
                        (fs.color.green * 255).toInt(),
                        (fs.color.blue * 255).toInt()
                    )
                    textSize = tileSize * 0.65f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                    setShadowLayer(6f, 0f, 0f, android.graphics.Color.BLACK)
                }
                drawText(fs.text, sx, sy, paint)
            }
        }
    }
}

private fun DrawScope.drawPowerUpTile(x: Float, y: Float, tileSize: Float, emoji: String, glowColor: Color) {
    val cx = x + tileSize / 2f
    val cy = y + tileSize / 2f
    val pulse = (sin(System.currentTimeMillis() / 180.0).toFloat() + 1f) * 0.5f

    drawCircle(
        color = glowColor.copy(alpha = 0.3f + pulse * 0.3f),
        radius = tileSize * 0.45f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = glowColor,
        radius = tileSize * 0.38f,
        center = Offset(cx, cy),
        style = Stroke(width = 2.5f)
    )

    drawContext.canvas.nativeCanvas.apply {
        val paint = Paint().apply {
            textSize = tileSize * 0.55f
            textAlign = Paint.Align.CENTER
        }
        drawText(emoji, cx, cy + tileSize * 0.18f, paint)
    }
}

private fun DrawScope.drawMazeWall(
    x: Float,
    y: Float,
    tileSize: Float,
    r: Int,
    c: Int,
    maze: Array<IntArray>
) {
    val wallColor = Color(0xFF192562)
    val neonEdge = Color(0xFF2979FF)

    drawRoundRect(
        color = wallColor,
        topLeft = Offset(x + 1f, y + 1f),
        size = Size(tileSize - 2f, tileSize - 2f),
        cornerRadius = CornerRadius(tileSize * 0.18f, tileSize * 0.18f)
    )

    drawRoundRect(
        color = neonEdge,
        topLeft = Offset(x + 1f, y + 1f),
        size = Size(tileSize - 2f, tileSize - 2f),
        cornerRadius = CornerRadius(tileSize * 0.18f, tileSize * 0.18f),
        style = Stroke(width = 1.5f)
    )
}

private fun DrawScope.drawPacman(
    pacman: PacmanState,
    offsetX: Float,
    offsetY: Float,
    tileSize: Float
) {
    val px = offsetX + pacman.x * tileSize + tileSize / 2f
    val py = offsetY + pacman.y * tileSize + tileSize / 2f
    val radius = tileSize * 0.46f

    // Shield Aura
    if (pacman.shieldActive) {
        val angle = (System.currentTimeMillis() % 1000) / 1000f * 360f
        rotate(angle, pivot = Offset(px, py)) {
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(Color(0xFFE040FB), Color(0xFF00E5FF), Color(0xFFE040FB))
                ),
                radius = radius * 1.45f,
                center = Offset(px, py),
                style = Stroke(width = 3.5f)
            )
        }
    }

    // Speed Boost Glow
    if (pacman.speedBoostRemainingMs > 0L) {
        drawCircle(
            color = Color(0x6600E676),
            radius = radius * 1.35f,
            center = Offset(px, py)
        )
    }

    // Pacman Body
    val rotationAngle = pacman.dir.angle
    val mouthAngle = if (pacman.dir == Direction.NONE) 0f else pacman.mouthAngle

    rotate(rotationAngle, pivot = Offset(px, py)) {
        val sweepAngle = 360f - (mouthAngle * 2f)
        val startAngle = mouthAngle

        drawArc(
            color = Color(0xFFFFEB3B),
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = true,
            topLeft = Offset(px - radius, py - radius),
            size = Size(radius * 2f, radius * 2f)
        )

        // Eye
        if (mouthAngle < 40f) {
            val eyeX = px + radius * 0.15f
            val eyeY = py - radius * 0.48f
            drawCircle(
                color = Color(0xFF060814),
                radius = radius * 0.12f,
                center = Offset(eyeX, eyeY)
            )
        }
    }
}

private fun DrawScope.drawDyingPacman(
    pacman: PacmanState,
    progress: Float,
    offsetX: Float,
    offsetY: Float,
    tileSize: Float
) {
    val px = offsetX + pacman.x * tileSize + tileSize / 2f
    val py = offsetY + pacman.y * tileSize + tileSize / 2f
    val radius = tileSize * 0.46f * (1f - progress * 0.3f)

    val mouthOpening = (progress * 180f).coerceIn(0f, 180f)
    val sweepAngle = maxOf(0f, 360f - mouthOpening * 2f)

    if (sweepAngle > 0f) {
        drawArc(
            color = Color(0xFFFFEB3B).copy(alpha = 1f - progress),
            startAngle = mouthOpening,
            sweepAngle = sweepAngle,
            useCenter = true,
            topLeft = Offset(px - radius, py - radius),
            size = Size(radius * 2f, radius * 2f)
        )
    }
}

private fun DrawScope.drawGhost(
    ghost: GhostEntity,
    offsetX: Float,
    offsetY: Float,
    tileSize: Float,
    isFrightenedFlashing: Boolean,
    isFrozen: Boolean
) {
    val gx = offsetX + ghost.x * tileSize + tileSize / 2f
    val gy = offsetY + ghost.y * tileSize + tileSize / 2f
    val radius = tileSize * 0.44f

    if (ghost.state == GhostState.EATEN) {
        // Draw Eyes Only
        drawGhostEyes(gx, gy, radius, ghost.dir)
        return
    }

    val bodyColor = when {
        isFrozen -> Color(0xFF80D8FF)
        ghost.state == GhostState.FRIGHTENED -> {
            if (isFrightenedFlashing) Color(0xFFFFFFFF) else Color(0xFF1E88E5)
        }
        else -> ghost.type.baseColor
    }

    // Ghost body path with undulating skirt
    val path = Path()
    val topY = gy - radius
    val botY = gy + radius * 0.85f
    val leftX = gx - radius
    val rightX = gx + radius

    // Top dome
    path.moveTo(leftX, gy)
    path.arcTo(
        rect = androidx.compose.ui.geometry.Rect(leftX, topY, rightX, topY + radius * 2f),
        startAngleDegrees = 180f,
        sweepAngleDegrees = 180f,
        forceMoveTo = false
    )
    path.lineTo(rightX, botY)

    // Animated wavy bottom
    val waveOffset = (sin((System.currentTimeMillis() + ghost.id * 200) / 120.0).toFloat()) * 2f
    val step = (rightX - leftX) / 3f
    path.quadraticTo(rightX - step * 0.5f, botY + waveOffset - 3f, rightX - step, botY)
    path.quadraticTo(rightX - step * 1.5f, botY - waveOffset + 3f, rightX - step * 2f, botY)
    path.quadraticTo(rightX - step * 2.5f, botY + waveOffset - 3f, leftX, botY)
    path.close()

    drawPath(path = path, color = bodyColor, style = Fill)

    // Eyes
    if (ghost.state == GhostState.FRIGHTENED) {
        // Frightened face (small eyes + squiggly mouth)
        val eyeColor = if (isFrightenedFlashing) Color(0xFFFF1744) else Color(0xFFFFEB3B)
        drawCircle(color = eyeColor, radius = radius * 0.12f, center = Offset(gx - radius * 0.35f, gy - radius * 0.15f))
        drawCircle(color = eyeColor, radius = radius * 0.12f, center = Offset(gx + radius * 0.35f, gy - radius * 0.15f))

        // Scared wavy mouth
        val mouthY = gy + radius * 0.35f
        val mouthPath = Path().apply {
            moveTo(gx - radius * 0.4f, mouthY)
            lineTo(gx - radius * 0.2f, mouthY - 3f)
            lineTo(gx, mouthY + 3f)
            lineTo(gx + radius * 0.2f, mouthY - 3f)
            lineTo(gx + radius * 0.4f, mouthY)
        }
        drawPath(path = mouthPath, color = eyeColor, style = Stroke(width = 2.5f))
    } else {
        drawGhostEyes(gx, gy, radius, ghost.dir)
    }
}

private fun DrawScope.drawGhostEyes(
    gx: Float,
    gy: Float,
    radius: Float,
    dir: Direction
) {
    val eyeOffsetX = when (dir) {
        Direction.LEFT -> -radius * 0.15f
        Direction.RIGHT -> radius * 0.15f
        else -> 0f
    }
    val eyeOffsetY = when (dir) {
        Direction.UP -> -radius * 0.15f
        Direction.DOWN -> radius * 0.15f
        else -> 0f
    }

    val leftEyeCenter = Offset(gx - radius * 0.35f + eyeOffsetX, gy - radius * 0.15f + eyeOffsetY)
    val rightEyeCenter = Offset(gx + radius * 0.35f + eyeOffsetX, gy - radius * 0.15f + eyeOffsetY)

    // White Sclera
    drawCircle(color = Color.White, radius = radius * 0.26f, center = leftEyeCenter)
    drawCircle(color = Color.White, radius = radius * 0.26f, center = rightEyeCenter)

    // Blue Pupil
    val pupilOffsetX = when (dir) {
        Direction.LEFT -> -radius * 0.1f
        Direction.RIGHT -> radius * 0.1f
        else -> 0f
    }
    val pupilOffsetY = when (dir) {
        Direction.UP -> -radius * 0.1f
        Direction.DOWN -> radius * 0.1f
        else -> 0f
    }

    drawCircle(color = Color(0xFF0D47A1), radius = radius * 0.13f, center = Offset(leftEyeCenter.x + pupilOffsetX, leftEyeCenter.y + pupilOffsetY))
    drawCircle(color = Color(0xFF0D47A1), radius = radius * 0.13f, center = Offset(rightEyeCenter.x + pupilOffsetX, rightEyeCenter.y + pupilOffsetY))
}
