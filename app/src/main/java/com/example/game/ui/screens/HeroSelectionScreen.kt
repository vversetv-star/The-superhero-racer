package com.example.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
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
import com.example.game.model.HeroType
import com.example.ui.theme.HeroCrimson
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ReactorCyan
import com.example.ui.theme.ShieldGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HeroSelectionScreen(
    previewHero: HeroType,
    equippedHero: HeroType,
    onPreview: (HeroType) -> Unit,
    onEquip: (HeroType) -> Unit,
    onRotate: (Float) -> Unit,
    onZoom: (Float) -> Unit,
    onBack: () -> Unit,
    onDeploy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(12.dp), color = ObsidianGlass) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("hero_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back", tint = TextPrimary)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("3D HERO ROSTER", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Drag or use controls to inspect armor", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }

            // 3D Inspection Camera Controls
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianGlass)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
            ) {
                IconButton(onClick = { onRotate(-35f) }) {
                    Icon(Icons.Default.RotateLeft, contentDescription = "Rotate left", tint = ReactorCyan)
                }
                IconButton(onClick = { onRotate(35f) }) {
                    Icon(Icons.Default.RotateRight, contentDescription = "Rotate right", tint = ReactorCyan)
                }
                IconButton(onClick = { onZoom(0.2f) }) {
                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = TextPrimary)
                }
                IconButton(onClick = { onZoom(-0.2f) }) {
                    Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = TextPrimary)
                }
            }
        }

        // Bottom Hero Details & Stats Sheet (center stage remains open for 3D model!)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(14.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(ObsidianGlass)
                .border(1.dp, ReactorCyan.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Hero Switcher Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroType.entries.forEach { hero ->
                    val selected = hero == previewHero
                    Surface(
                        onClick = { onPreview(hero) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) ReactorCyan else Color.White.copy(alpha = 0.08f),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hero_tab_${hero.name.lowercase()}"),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = hero.displayName.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color(0xFF070A10) else TextPrimary,
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(previewHero.displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(previewHero.bio, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2)
            }

            // Stats Bars
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    HeroStatBar("SPD", previewHero.speedStat, ReactorCyan)
                    HeroStatBar("STR", previewHero.strengthStat, HeroCrimson)
                    HeroStatBar("DEF", previewHero.defenseStat, ShieldGold)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    HeroStatBar("AGI", previewHero.agilityStat, Color(0xFF2CE58B))
                    HeroStatBar("PWR", previewHero.powerStat, ReactorCyan)
                }
            }

            // Ability Chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                previewHero.abilities.forEach { ability ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, ReactorCyan.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(ability, style = MaterialTheme.typography.labelSmall, color = ReactorCyan)
                    }
                }
            }

            val isEquipped = previewHero == equippedHero
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onEquip(previewHero) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isEquipped) Color(0xFF203044) else ReactorCyan,
                        contentColor = if (isEquipped) ReactorCyan else Color(0xFF070A10),
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("equip_hero_btn"),
                ) {
                    if (isEquipped) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isEquipped) "EQUIPPED" else "SELECT HERO", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = {
                        onEquip(previewHero)
                        onDeploy()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HeroCrimson, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("deploy_hero_btn"),
                ) {
                    Text("DEPLOY NOW", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun HeroStatBar(label: String, value: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(30.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.14f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value / 100f)
                    .height(6.dp)
                    .background(color),
            )
        }
        Text("$value", style = MaterialTheme.typography.labelSmall, color = TextPrimary, modifier = Modifier.width(24.dp))
    }
}
