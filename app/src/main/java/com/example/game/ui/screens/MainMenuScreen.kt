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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.GameScreen
import com.example.game.model.SaveData
import com.example.ui.theme.HeroCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ReactorCyan
import com.example.ui.theme.ShieldGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MainMenuScreen(
    saveData: SaveData,
    onStartGame: () -> Unit,
    onContinue: () -> Unit,
    onNavigate: (GameScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0x8807090F),
                        Color(0x1107090F),
                        Color(0xB807090F),
                        ObsidianBg.copy(alpha = 0.94f),
                    )
                )
            )
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        // Top Header: Studio identity + player credits
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 6.dp, height = 22.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Brush.verticalGradient(listOf(HeroCrimson, ReactorCyan))),
                    )
                    Text(
                        text = "JNSP GAMES",
                        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.8.sp),
                        color = ReactorCyan,
                    )
                }
                Text(
                    text = "THE POWER UNIVERSE",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
            }

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianGlass)
                    .border(1.dp, ShieldGold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = "$${saveData.credits}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ShieldGold,
                )
                Text(
                    text = "${saveData.xp} XP",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }

        // Bottom Command Dock (keeps live 3D JNSP Master Hero unobstructed in center!)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Active Hero pill
            Text(
                text = "LV ${saveData.heroLevel} · ${saveData.selectedHero.displayName.uppercase()}  ·  ${saveData.selectedElement.label.uppercase()}  ·  ${saveData.completedMissions.size} MISSIONS",
                style = MaterialTheme.typography.labelSmall,
                color = ReactorCyan,
                modifier = Modifier.padding(start = 4.dp),
            )

            // Primary Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onStartGame,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HeroCrimson, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1.15f)
                        .height(54.dp)
                        .testTag("start_game_btn"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("START GAME", style = MaterialTheme.typography.labelLarge)
                }

                if (saveData.hasSavedPosition) {
                    Surface(
                        onClick = onContinue,
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianGlass,
                        modifier = Modifier
                            .weight(0.95f)
                            .height(54.dp)
                            .border(1.5.dp, ReactorCyan.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .testTag("continue_game_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("CONTINUE", style = MaterialTheme.typography.labelLarge, color = ReactorCyan)
                        }
                    }
                }
            }

            // Secondary Navigation Tiles
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuTile("HEROES", Icons.Default.Person, ReactorCyan, "menu_heroes_btn", Modifier.weight(1f)) {
                    onNavigate(GameScreen.CHARACTER_SELECT)
                }
                MenuTile("CARS", Icons.Default.DirectionsCar, ShieldGold, "menu_cars_btn", Modifier.weight(1f)) {
                    onNavigate(GameScreen.CAR_GARAGE)
                }
                MenuTile("BIKES", Icons.Default.TwoWheeler, HeroCrimson, "menu_bikes_btn", Modifier.weight(1f)) {
                    onNavigate(GameScreen.BIKE_GARAGE)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuTile("MISSIONS", Icons.Default.Flag, ShieldGold, "menu_missions_btn", Modifier.weight(1f)) {
                    onNavigate(GameScreen.MISSIONS)
                }
                MenuTile("UPGRADES", Icons.Default.Bolt, HeroCrimson, "menu_upgrades_btn", Modifier.weight(1f)) {
                    onNavigate(GameScreen.UPGRADES)
                }
                MenuTile("WORLD MAP", Icons.Default.Map, ReactorCyan, "menu_map_btn", Modifier.weight(1f)) {
                    onNavigate(GameScreen.WORLD_MAP)
                }
                MenuTile("SETTINGS", Icons.Default.Settings, TextSecondary, "menu_settings_btn", Modifier.weight(1f)) {
                    onNavigate(GameScreen.SETTINGS)
                }
            }
        }
    }
}

@Composable
private fun MenuTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianGlass,
        modifier = modifier
            .height(60.dp)
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(21.dp))
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        }
    }
}
