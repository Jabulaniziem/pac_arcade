package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.Direction
import com.example.ui.theme.*

@Composable
fun ArcadeDpad(
    currentDir: Direction,
    onDirectionClick: (Direction) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(170.dp)
            .testTag("arcade_dpad"),
        contentAlignment = Alignment.Center
    ) {
        // Dpad background cross
        Box(
            modifier = Modifier
                .size(width = 54.dp, height = 156.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(ArcadeDarkSurface)
                .border(1.5.dp, ArcadeBorderGlow, RoundedCornerShape(16.dp))
        )
        Box(
            modifier = Modifier
                .size(width = 156.dp, height = 54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(ArcadeDarkSurface)
                .border(1.5.dp, ArcadeBorderGlow, RoundedCornerShape(16.dp))
        )

        // Center hub
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(ArcadeCardSurface, ArcadeDarkSurface)
                    )
                )
                .border(1.dp, ArcadeBorderGlow, CircleShape)
        )

        // UP
        DpadButton(
            direction = Direction.UP,
            icon = Icons.Default.KeyboardArrowUp,
            isActive = currentDir == Direction.UP,
            onClick = { onDirectionClick(Direction.UP) },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 2.dp)
                .testTag("dpad_up_button")
        )

        // DOWN
        DpadButton(
            direction = Direction.DOWN,
            icon = Icons.Default.KeyboardArrowDown,
            isActive = currentDir == Direction.DOWN,
            onClick = { onDirectionClick(Direction.DOWN) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
                .testTag("dpad_down_button")
        )

        // LEFT
        DpadButton(
            direction = Direction.LEFT,
            icon = Icons.Default.KeyboardArrowLeft,
            isActive = currentDir == Direction.LEFT,
            onClick = { onDirectionClick(Direction.LEFT) },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 2.dp)
                .testTag("dpad_left_button")
        )

        // RIGHT
        DpadButton(
            direction = Direction.RIGHT,
            icon = Icons.Default.KeyboardArrowRight,
            isActive = currentDir == Direction.RIGHT,
            onClick = { onDirectionClick(Direction.RIGHT) },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 2.dp)
                .testTag("dpad_right_button")
        )
    }
}

@Composable
private fun DpadButton(
    direction: Direction,
    icon: ImageVector,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val glowColor = if (isActive || isPressed) NeonYellow else NeonCyan
    val bgColor = if (isActive || isPressed) ArcadeCardSurface else Color.Transparent

    Box(
        modifier = modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = direction.name,
            tint = glowColor,
            modifier = Modifier.size(34.dp)
        )
    }
}
