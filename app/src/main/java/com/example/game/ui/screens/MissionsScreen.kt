package com.example.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.model.GameCatalog
import com.example.game.model.MissionDef
import com.example.game.model.SaveData
import com.example.ui.theme.HealthEmerald
import com.example.ui.theme.HeroCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ReactorCyan
import com.example.ui.theme.ShieldGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MissionsScreen(
    saveData: SaveData,
    onLaunchMission: (MissionDef) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.88f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = ObsidianGlass) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("missions_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back", tint = TextPrimary)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("MISSION COMMAND", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text(
                    "${saveData.completedMissions.size} / ${GameCatalog.missions.size} Completed",
                    style = MaterialTheme.typography.labelSmall,
                    color = ReactorCyan,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(GameCatalog.missions, key = { it.id }) { mission ->
                val done = mission.id in saveData.completedMissions
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianGlass)
                        .border(1.dp, if (done) HealthEmerald.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ReactorCyan.copy(alpha = 0.18f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(mission.type.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = ReactorCyan)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (done) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = HealthEmerald, modifier = Modifier.size(16.dp))
                            }
                            Text("+$${mission.rewardCredits}  ·  ${mission.rewardXp} XP", style = MaterialTheme.typography.labelSmall, color = ShieldGold)
                        }
                    }

                    Text(mission.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(mission.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = mission.recommendedHero?.let { "Hero: ${it.displayName}" } ?: "Any Hero / Vehicle",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        Button(
                            onClick = { onLaunchMission(mission) },
                            colors = ButtonDefaults.buttonColors(containerColor = HeroCrimson, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("launch_mission_${mission.id}"),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (done) "REPLAY" else "START", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
