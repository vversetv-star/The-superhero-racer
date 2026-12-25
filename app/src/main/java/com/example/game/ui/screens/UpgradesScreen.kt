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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Whatshot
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.model.SaveData
import com.example.ui.theme.HealthEmerald
import com.example.ui.theme.HeroCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ReactorCyan
import com.example.ui.theme.ShieldGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class HeroStatUpgrade {
    HEALTH, ENERGY, POWER, SPEED
}

@Composable
fun UpgradesScreen(
    saveData: SaveData,
    onUpgrade: (HeroStatUpgrade) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val xpInLevel = saveData.xp % 500
    val xpRatio = (xpInLevel / 500f).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.90f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header
        Row(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(12.dp), color = ObsidianGlass) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("upgrades_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back", tint = TextPrimary)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("HERO UPGRADES", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Power Progression · Level ${saveData.heroLevel}", style = MaterialTheme.typography.labelSmall, color = ReactorCyan)
                }
            }
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianGlass)
                    .border(1.dp, ShieldGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text("$${saveData.credits}", style = MaterialTheme.typography.titleMedium, color = ShieldGold)
                Text("${saveData.xp} XP", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Level & XP Progress Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianGlass)
                    .border(1.dp, ReactorCyan.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("LEVEL ${saveData.heroLevel} · ${saveData.selectedHero.displayName.uppercase()}", style = MaterialTheme.typography.labelLarge, color = ReactorCyan)
                    Text("$xpInLevel / 500 XP", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(xpRatio.coerceAtLeast(0.04f))
                            .height(8.dp)
                            .background(ReactorCyan),
                    )
                }
            }

            UpgradeStatCard(
                title = "Vitality Core",
                subtitle = "+30 Max Health per level (Current: ${100 + (saveData.heroHealthLevel - 1) * 30} HP)",
                icon = Icons.Default.Favorite,
                accent = HealthEmerald,
                level = saveData.heroHealthLevel,
                credits = saveData.credits,
                tag = "upgrade_health_btn",
                onUpgrade = { onUpgrade(HeroStatUpgrade.HEALTH) },
            )

            UpgradeStatCard(
                title = "Reactor Capacity",
                subtitle = "+25 Max Energy & faster regen (Current: ${100 + (saveData.heroEnergyLevel - 1) * 25} EN)",
                icon = Icons.Default.Bolt,
                accent = ReactorCyan,
                level = saveData.heroEnergyLevel,
                credits = saveData.credits,
                tag = "upgrade_energy_btn",
                onUpgrade = { onUpgrade(HeroStatUpgrade.ENERGY) },
            )

            UpgradeStatCard(
                title = "Elemental Mastery",
                subtitle = "+18% damage on all 8 powers & melee (Current: x${"%.2f".format(1f + (saveData.heroPowerLevel - 1) * 0.18f)})",
                icon = Icons.Default.Whatshot,
                accent = HeroCrimson,
                level = saveData.heroPowerLevel,
                credits = saveData.credits,
                tag = "upgrade_power_btn",
                onUpgrade = { onUpgrade(HeroStatUpgrade.POWER) },
            )

            UpgradeStatCard(
                title = "Thruster Agility",
                subtitle = "+12% sprint, web-swing & flight speed (Current: x${"%.2f".format(1f + (saveData.heroSpeedLevel - 1) * 0.12f)})",
                icon = Icons.Default.Speed,
                accent = ShieldGold,
                level = saveData.heroSpeedLevel,
                credits = saveData.credits,
                tag = "upgrade_speed_btn",
                onUpgrade = { onUpgrade(HeroStatUpgrade.SPEED) },
            )
        }
    }
}

@Composable
private fun UpgradeStatCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    level: Int,
    credits: Int,
    tag: String,
    onUpgrade: () -> Unit,
) {
    val maxLevel = 5
    val isMax = level >= maxLevel
    val cost = level * 1500
    val canAfford = !isMax && credits >= cost

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianGlass)
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
            Text("LV $level/$maxLevel", style = MaterialTheme.typography.labelLarge, color = accent)
        }

        // Segmented level bar
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 1..maxLevel) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (i <= level) accent else Color.White.copy(alpha = 0.14f)),
                )
            }
        }

        Button(
            onClick = onUpgrade,
            enabled = canAfford,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF06090F)),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag(tag),
        ) {
            Text(
                text = if (isMax) "MAXED OUT" else "UPGRADE · $$cost",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
