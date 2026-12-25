package com.example.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.game.model.GameCatalog
import com.example.game.model.SaveData
import com.example.game.model.VehicleCustomization
import com.example.ui.theme.HeroCrimson
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ReactorCyan
import com.example.ui.theme.ShieldGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GarageScreen(
    isBikeGarage: Boolean,
    selectedVehicleId: String,
    saveData: SaveData,
    onSelectVehicle: (String) -> Unit,
    onPaintChange: (String, Int) -> Unit,
    onWheelChange: (String, Int) -> Unit,
    onUpgrade: (String) -> Unit,
    onDriveOrUnlock: (String) -> Unit,
    onRotate: (Float) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val list = if (isBikeGarage) GameCatalog.bikes else GameCatalog.cars
    val spec = GameCatalog.findVehicle(selectedVehicleId)
    val custom = saveData.customizations[spec.id] ?: VehicleCustomization(spec.defaultColor)
    val unlocked = spec.id in saveData.unlockedVehicles
    val upgradeCost = custom.upgradeLevel * 1200

    Box(modifier = modifier.fillMaxSize()) {
        // Top Header Bar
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("garage_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back", tint = TextPrimary)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isBikeGarage) "MOTORCYCLE GARAGE" else "3D CAR SHOWROOM",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(spec.category.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = ShieldGold)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianGlass)
                        .border(1.dp, ShieldGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text("$${saveData.credits}", style = MaterialTheme.typography.labelLarge, color = ShieldGold)
                }
                Surface(shape = RoundedCornerShape(10.dp), color = ObsidianGlass) {
                    Row {
                        IconButton(onClick = { onRotate(-40f) }) {
                            Icon(Icons.Default.RotateLeft, contentDescription = "Rotate left", tint = ReactorCyan)
                        }
                        IconButton(onClick = { onRotate(40f) }) {
                            Icon(Icons.Default.RotateRight, contentDescription = "Rotate right", tint = ReactorCyan)
                        }
                    }
                }
            }
        }

        // Bottom Customization Panel
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .padding(14.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(ObsidianGlass)
                .border(1.dp, ShieldGold.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            // Vehicle Picker Carousel
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                list.forEach { v ->
                    val isSel = v.id == spec.id
                    val isOwn = v.id in saveData.unlockedVehicles
                    Surface(
                        onClick = { onSelectVehicle(v.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) ShieldGold else Color.White.copy(alpha = 0.08f),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("vehicle_chip_${v.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (!isOwn) {
                                Icon(Icons.Default.Lock, contentDescription = "Locked", tint = if (isSel) Color.Black else TextSecondary, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                text = v.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSel) Color(0xFF0A0E16) else TextPrimary,
                            )
                        }
                    }
                }
            }

            // Stats row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    GarageStat("SPD", spec.topSpeedStat + (custom.upgradeLevel - 1) * 4, ReactorCyan)
                    GarageStat("ACC", spec.accelStat + (custom.upgradeLevel - 1) * 4, ShieldGold)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    GarageStat("HDL", spec.handlingStat + (custom.upgradeLevel - 1) * 3, Color(0xFF2CE58B))
                    GarageStat("ARM", spec.armorStat, HeroCrimson)
                }
            }

            // Paint Color Swatches
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("PAINT", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.padding(end = 6.dp))
                GameCatalog.paintPalette.forEach { (name, argb) ->
                    val isCur = custom.colorArgb == argb
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(if (isCur) 2.5.dp else 1.dp, if (isCur) Color.White else Color.White.copy(alpha = 0.25f), CircleShape)
                            .semantics { contentDescription = "$name paint" }
                            .clickable { onPaintChange(spec.id, argb) },
                    )
                }
            }

            // Wheel Rim Style
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("WHEELS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                GameCatalog.wheelStyleNames.forEachIndexed { idx, label ->
                    val isCur = custom.wheelStyle == idx
                    Surface(
                        onClick = { onWheelChange(spec.id, idx) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCur) ReactorCyan else Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = if (isCur) Color.Black else TextPrimary)
                        }
                    }
                }
            }

            // Action Buttons: Upgrade + Unlock/Drive
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onUpgrade(spec.id) },
                    enabled = unlocked && custom.upgradeLevel < 4 && saveData.credits >= upgradeCost,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2B40), contentColor = ReactorCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("upgrade_vehicle_btn"),
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (custom.upgradeLevel >= 4) "MAX LVL 4" else "TUNE LV${custom.upgradeLevel + 1} ($${upgradeCost})",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Button(
                    onClick = { onDriveOrUnlock(spec.id) },
                    enabled = unlocked || saveData.credits >= spec.unlockCost,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (unlocked) HeroCrimson else ShieldGold,
                        contentColor = if (unlocked) Color.White else Color(0xFF0A0E16),
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("drive_unlock_vehicle_btn"),
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Default.PlayArrow else Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (unlocked) "DRIVE NOW" else "UNLOCK $${spec.unlockCost}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun GarageStat(label: String, value: Int, color: Color) {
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
                    .fillMaxWidth((value / 110f).coerceIn(0.05f, 1f))
                    .height(6.dp)
                    .background(color),
            )
        }
    }
}
