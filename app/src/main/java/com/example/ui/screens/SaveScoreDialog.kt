package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.window.Dialog
import com.example.model.GameSessionStats
import com.example.ui.theme.*

@Composable
fun SaveScoreDialog(
    score: Int,
    level: Int,
    difficultyName: String,
    stats: GameSessionStats,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("save_score_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ArcadeDarkSurface),
            border = androidx.compose.foundation.BorderStroke(2.dp, NeonYellow)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Trophy",
                    tint = NeonYellow,
                    modifier = Modifier.size(44.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "GAME OVER",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = NeonRed,
                    letterSpacing = 2.sp
                )

                Text(
                    text = "RECORD YOUR HIGH SCORE",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Score Highlight Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(ArcadeCardSurface, ArcadeDarkSurface)
                            )
                        )
                        .border(1.dp, ArcadeBorderGlow, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$score",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = NeonYellow
                        )
                        Text(
                            text = "Level $level • $difficultyName",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Stats row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MiniStatItem(label = "Ghosts Eaten", value = "${stats.ghostsEaten} 👻")
                    MiniStatItem(label = "Pellets", value = "${stats.pelletsEaten} 🟡")
                    MiniStatItem(label = "Power-Ups", value = "${stats.powerUpsCollected} ⭐")
                }

                Spacer(modifier = Modifier.height(18.dp))

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 12) nameInput = it },
                    label = { Text("Player Initials / Name", color = TextSecondary) },
                    placeholder = { Text("PAC-CHAMP", color = Color(0x66FFFFFF)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = NeonYellow,
                        unfocusedBorderColor = ArcadeBorderGlow,
                        focusedContainerColor = ArcadeCardSurface,
                        unfocusedContainerColor = ArcadeCardSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_name_input")
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ArcadeBorderGlow)
                    ) {
                        Text("Skip", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            onSave(nameInput)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("submit_score_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonYellow,
                            contentColor = ArcadeBlack
                        )
                    ) {
                        Text("Save Score", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = TextSecondary
        )
    }
}
