package com.example.game.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.game.model.HudSnapshot
import com.example.ui.theme.HealthEmerald
import com.example.ui.theme.HeroCrimson
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ReactorCyan
import com.example.ui.theme.ShieldGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HudOverlay(
    hud: HudSnapshot,
    onPause: () -> Unit,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        // Top Left: Mini-map + Status Bars + Active Mission Tracker
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MiniMapRadar(hud = hud, onClick = onOpenMap)

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianGlass)
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    StatusBarRow(label = "HP", ratio = hud.health / hud.maxHealth, color = HealthEmerald)
                    StatusBarRow(label = "EN", ratio = hud.energy / hud.maxEnergy, color = ReactorCyan)
                    StatusBarRow(label = "AR", ratio = hud.armor / 100f, color = ShieldGold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(hud.realm.accentHex), modifier = Modifier.size(12.dp))
                        Text(
                            text = "${hud.realm.displayName.uppercase()} · LV ${hud.heroLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            if (hud.activeMissionTitle.isNotEmpty() && hud.activeMissionTitle != "Free Roam") {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianGlass)
                        .border(1.dp, ReactorCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = hud.activeMissionTitle.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = ReactorCyan,
                    )
                    Text(
                        text = if (hud.missionDistanceMeters > 0) {
                            "${hud.activeMissionProgress} · ${hud.missionDistanceMeters}m"
                        } else {
                            hud.activeMissionProgress
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                    )
                }
            }
        }

        // Top Right: Credits, Time/Weather & Pause Button
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianGlass)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = "$${hud.credits}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ShieldGold,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.WbSunny, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(11.dp))
                    Text(
                        text = "${hud.timeOfDayLabel} · ${hud.weatherLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianGlass,
                modifier = Modifier
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
            ) {
                IconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .testTag("hud_pause_btn")
                        .semantics { contentDescription = "Pause game" },
                ) {
                    Icon(Icons.Default.Pause, contentDescription = null, tint = TextPrimary)
                }
            }
        }

        // Boss Health Bar (Shadow Warrior)
        if (hud.bossName != null) {
            val hpRatio = (hud.bossHp / hud.bossMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xDC13081C))
                    .border(1.4.dp, Color(0xFFAE38FA), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "${hud.bossName}  ·  ${hud.bossHp.toInt()} HP",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFE08AFF),
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(210.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(hpRatio)
                            .height(8.dp)
                            .background(Brush.horizontalGradient(listOf(Color(0xFFAE38FA), HeroCrimson))),
                    )
                }
            }
        }

        // Combo Counter Badge
        AnimatedVisibility(
            visible = hud.comboCount >= 2,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 62.dp, end = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xDD1F0912))
                    .border(1.2.dp, ShieldGold, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "x${hud.comboCount} COMBO!",
                    style = MaterialTheme.typography.labelLarge,
                    color = ShieldGold,
                )
            }
        }

        // Center Banner for Mission / Vehicle / Power Notifications
        AnimatedVisibility(
            visible = hud.missionBannerText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (hud.bossName != null) 68.dp else 64.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(HeroCrimson.copy(alpha = 0.88f), Color(0xEE101A2C), ReactorCyan.copy(alpha = 0.85f))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 22.dp, vertical = 8.dp),
            ) {
                Text(
                    text = hud.missionBannerText ?: "",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
            }
        }

        // Vehicle Digital Speedometer & Gear Gauge (shown while driving)
        if (hud.inVehicle) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianGlass)
                    .border(1.2.dp, ReactorCyan.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${hud.vehicleSpeedKmh}",
                        style = MaterialTheme.typography.displayMedium,
                        color = if (hud.vehicleSpeedKmh > 220) HeroCrimson else TextPrimary,
                    )
                    Column(horizontalAlignment = Alignment.Start) {
                        Text("G${hud.vehicleGear}", style = MaterialTheme.typography.labelLarge, color = ShieldGold)
                        Text("KM/H", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
                Spacer(Modifier.height(4.dp))
                // RPM progress bar
                Box(
                    modifier = Modifier
                        .width(126.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(hud.vehicleRpmRatio.coerceIn(0.05f, 1f))
                            .height(6.dp)
                            .background(
                                if (hud.vehicleRpmRatio > 0.8f) HeroCrimson else ReactorCyan
                            ),
                    )
                }
                Text(
                    text = hud.vehicleName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun StatusBarRow(label: String, ratio: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, modifier = Modifier.width(20.dp))
        Box(
            modifier = Modifier
                .width(86.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.14f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .height(6.dp)
                    .background(color),
            )
        }
    }
}
