package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FruitType
import com.example.model.GhostType
import com.example.model.PowerUpType
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HowToPlayScreen(
    onBack: () -> Unit,
    onPlay: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Intel",
                            tint = NeonCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ARCADE GUIDE & GHOST INTEL",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = NeonCyan
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("guide_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ArcadeDarkSurface
                )
            )
        },
        bottomBar = {
            Surface(
                color = ArcadeDarkSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, ArcadeBorderGlow)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .navigationBarsPadding(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Button(
                        onClick = onPlay,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("play_game_from_guide_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonYellow,
                            contentColor = ArcadeBlack
                        )
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("START PLAYING", fontWeight = FontWeight.Black, fontSize = 16.sp)
                    }
                }
            }
        },
        containerColor = ArcadeBlack
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
        ) {
            // Objective Card
            item {
                SectionCard(
                    title = "OBJECTIVE & CONTROLS",
                    color = NeonYellow
                ) {
                    Text(
                        text = "• Navigate through the neon maze eating all pellets & power items.\n" +
                                "• Use the responsive on-screen D-Pad or swipe gestures on the maze to queue turns.\n" +
                                "• Avoid hungry ghosts, or eat Power Pellets to turn the tables and devour them for huge bonus points!",
                        fontSize = 14.sp,
                        color = TextPrimary,
                        lineHeight = 20.sp
                    )
                }
            }

            // Ghost AI Personalities
            item {
                Text(
                    text = "GHOST PROFILES & AI BEHAVIORS",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = NeonPink,
                    letterSpacing = 1.sp
                )
            }

            items(GhostType.entries) { ghost ->
                GhostProfileCard(ghost = ghost)
            }

            // Power-ups section
            item {
                Text(
                    text = "POWER-UPS & COLLECTIBLES",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = NeonGreen,
                    letterSpacing = 1.sp
                )
            }

            items(PowerUpType.entries) { powerUp ->
                PowerUpGuideCard(powerUp = powerUp)
            }

            // Bonus Fruits
            item {
                SectionCard(
                    title = "STAGE FRUITS & REWARDS",
                    color = NeonOrange
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FruitType.entries.take(4).forEach { fruit ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = fruit.emoji, fontSize = 24.sp)
                                Text(text = "${fruit.points} pts", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FruitType.entries.drop(4).forEach { fruit ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = fruit.emoji, fontSize = 24.sp)
                                Text(text = "${fruit.points} pts", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    color: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ArcadeDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, ArcadeBorderGlow)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                color = color,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun GhostProfileCard(ghost: GhostType) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ArcadeDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, ghost.baseColor.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(ghost.baseColor.copy(alpha = 0.25f))
                    .border(2.dp, ghost.baseColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "👻", fontSize = 22.sp)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = ghost.ghostName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = ghost.baseColor
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "\"${ghost.nickname}\"",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = ghost.personality,
                    fontSize = 12.sp,
                    color = TextPrimary,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun PowerUpGuideCard(powerUp: PowerUpType) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ArcadeDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, powerUp.color.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(powerUp.color.copy(alpha = 0.2f))
                    .border(1.5.dp, powerUp.color, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = powerUp.iconEmoji, fontSize = 22.sp)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = powerUp.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = powerUp.color
                )
                Text(
                    text = powerUp.description,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }
    }
}
