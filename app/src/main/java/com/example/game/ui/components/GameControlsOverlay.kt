package com.example.game.ui.components

import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.engine.GameSimulation
import com.example.game.model.ElementPower
import com.example.game.model.HeroType
import com.example.game.model.HudSnapshot
import com.example.ui.theme.HeroCrimson
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ReactorCyan
import com.example.ui.theme.ShieldGold
import com.example.ui.theme.StealthViolet
import com.example.ui.theme.TextPrimary
import kotlin.math.sqrt

@Composable
fun GameControlsOverlay(
    hud: HudSnapshot,
    heroType: HeroType,
    sim: GameSimulation,
    onSelectElement: (ElementPower) -> Unit = { sim.selectElement(it) },
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (hud.inVehicle) {
            VehicleDrivingControls(hud = hud, sim = sim)
        } else {
            SuperheroFootControls(hud = hud, heroType = heroType, sim = sim, onSelectElement = onSelectElement)
        }
    }
}

@Composable
private fun SuperheroFootControls(
    hud: HudSnapshot,
    heroType: HeroType,
    sim: GameSimulation,
    onSelectElement: (ElementPower) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 18.dp),
    ) {
        // Left: Virtual Joystick + Sprint Hold + Altitude arrows while flying
        Column(
            modifier = Modifier.align(Alignment.BottomStart),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (hud.isFlying) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HoldActionChip(
                        icon = Icons.Default.ArrowUpward,
                        label = "UP",
                        accent = ReactorCyan,
                        tag = "fly_up_btn",
                        cd = "Fly higher",
                        onHoldChanged = { sim.input.flyUp = it },
                    )
                    HoldActionChip(
                        icon = Icons.Default.ArrowDownward,
                        label = "DN",
                        accent = ReactorCyan,
                        tag = "fly_down_btn",
                        cd = "Fly lower",
                        onHoldChanged = { sim.input.flyDown = it },
                    )
                }
                Spacer(Modifier.height(10.dp))
            } else {
                HoldActionChip(
                    icon = Icons.Default.FlashOn,
                    label = "SPRINT",
                    accent = ShieldGold,
                    tag = "sprint_btn",
                    cd = "Sprint",
                    onHoldChanged = { sim.input.sprint = it },
                )
                Spacer(Modifier.height(10.dp))
            }

            VirtualJoystick(
                onMove = { mx, my ->
                    sim.input.moveX = mx
                    sim.input.moveY = my
                },
            )
        }

        // Right: Enter Vehicle CTA + Superhero Power Wheel
        Column(
            modifier = Modifier.align(Alignment.BottomEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (hud.canEnterVehicle) {
                Surface(
                    onClick = { sim.toggleEnterExitVehicle() },
                    shape = RoundedCornerShape(14.dp),
                    color = ShieldGold,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("enter_vehicle_btn")
                        .semantics { contentDescription = "Enter vehicle" },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (hud.nearbyVehicleIsBike) Icons.Default.TwoWheeler else Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = Color(0xFF0A0E16),
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "DRIVE ${hud.nearbyVehicleName.uppercase()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF0A0E16),
                        )
                    }
                }
            }

            // Secondary Ability Row
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionCircleButton(
                    icon = if (heroType == HeroType.DARK_DETECTIVE) Icons.Default.Visibility else Icons.Default.Shield,
                    label = if (heroType == HeroType.DARK_DETECTIVE) "STLTH" else "SHLD",
                    active = hud.isShieldActive || hud.isStealth,
                    accent = if (heroType == HeroType.DARK_DETECTIVE) StealthViolet else ReactorCyan,
                    size = 52.dp,
                    tag = "shield_btn",
                    cd = "Energy shield",
                    onClick = { sim.toggleShieldOrStealth() },
                )
                ActionCircleButton(
                    icon = if (heroType == HeroType.JNSP_MASTER) Icons.Default.Flight
                    else if (heroType == HeroType.DARK_DETECTIVE) Icons.Default.Visibility
                    else Icons.Default.Waves,
                    label = when (heroType) {
                        HeroType.JNSP_MASTER -> if (hud.isFlying) "LAND" else "FLY"
                        HeroType.DARK_DETECTIVE -> "VISION"
                        else -> "WEB"
                    },
                    active = hud.isFlying || hud.isDetectiveVision || hud.isWebSwinging,
                    accent = ReactorCyan,
                    size = 56.dp,
                    tag = "flight_web_btn",
                    cd = "Toggle flight or web swing",
                    onClick = { sim.toggleFlight() },
                )
            }

            // Primary Combat / Power Row (tinted by active elemental power)
            val elemColor = Color(hud.selectedElement.colorHex)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionCircleButton(
                    icon = Icons.Default.Waves,
                    label = "WAVE",
                    active = false,
                    accent = elemColor,
                    size = 54.dp,
                    tag = "wave_btn",
                    cd = "Energy wave",
                    onClick = { sim.triggerEnergyWave() },
                )
                ActionCircleButton(
                    icon = Icons.Default.Bolt,
                    label = hud.selectedElement.shortLabel,
                    active = false,
                    accent = elemColor,
                    size = 62.dp,
                    tag = "blast_btn",
                    cd = "Elemental energy blast",
                    onClick = { sim.triggerEnergyBlast() },
                )
            }

            // Melee Attack & Double-Jump Row
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                ActionCircleButton(
                    icon = Icons.Default.SportsMma,
                    label = if (heroType == HeroType.BLADE_HUNTER) "SLASH" else "HIT",
                    active = false,
                    accent = HeroCrimson,
                    size = 58.dp,
                    tag = "attack_btn",
                    cd = "Attack",
                    onClick = { sim.triggerAttack() },
                )
                ActionCircleButton(
                    icon = Icons.Default.ArrowUpward,
                    label = if (hud.jumpsRemaining == 1 && !hud.isFlying) "2X JMP" else "JUMP",
                    active = false,
                    accent = Color.White,
                    size = 60.dp,
                    tag = "jump_btn",
                    cd = "Jump or double jump",
                    onClick = { sim.triggerJump() },
                )
            }
        }

        // Bottom Center: 8 Elemental Powers Quick-Selector Bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 132.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ElementPower.entries.forEach { el ->
                val isSelected = el == hud.selectedElement
                val accent = Color(el.colorHex)
                Surface(
                    onClick = { onSelectElement(el) },
                    shape = RoundedCornerShape(24.dp),
                    color = if (isSelected) accent else ObsidianGlass,
                    modifier = Modifier
                        .height(48.dp)
                        .border(1.2.dp, accent.copy(alpha = if (isSelected) 1f else 0.55f), RoundedCornerShape(24.dp))
                        .testTag("element_${el.name.lowercase()}_btn")
                        .semantics { contentDescription = "${el.label} elemental power" },
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = el.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) Color(0xFF06090F) else accent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleDrivingControls(
    hud: HudSnapshot,
    sim: GameSimulation,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 18.dp),
    ) {
        // Bottom Left: Steering Left / Right pads
        Row(
            modifier = Modifier.align(Alignment.BottomStart),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HoldPedalButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                label = "LEFT",
                accent = ReactorCyan,
                width = 68.dp,
                height = 68.dp,
                tag = "steer_left_btn",
                cd = "Steer left",
                onHoldChanged = { sim.input.steerLeft = it },
            )
            HoldPedalButton(
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                label = "RIGHT",
                accent = ReactorCyan,
                width = 68.dp,
                height = 68.dp,
                tag = "steer_right_btn",
                cd = "Steer right",
                onHoldChanged = { sim.input.steerRight = it },
            )
        }

        // Bottom Right: Camera/Exit + Brake/Drift/Gas pedals
        Column(
            modifier = Modifier.align(Alignment.BottomEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!hud.isBike) {
                    Surface(
                        onClick = { sim.toggleCameraMode() },
                        shape = RoundedCornerShape(12.dp),
                        color = if (hud.cockpitCamera) ReactorCyan else ObsidianGlass,
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, ReactorCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .testTag("cockpit_cam_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Default.Cameraswitch,
                                contentDescription = "Switch camera view",
                                tint = if (hud.cockpitCamera) Color(0xFF06090F) else TextPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (hud.cockpitCamera) "CHASE" else "COCKPIT",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hud.cockpitCamera) Color(0xFF06090F) else TextPrimary,
                            )
                        }
                    }
                }
                Surface(
                    onClick = { sim.toggleEnterExitVehicle() },
                    shape = RoundedCornerShape(12.dp),
                    color = HeroCrimson,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("exit_vehicle_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Exit vehicle", tint = Color.White, modifier = Modifier.size(18.dp))
                        Text("EXIT", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                HoldPedalButton(
                    icon = Icons.Default.Bolt,
                    label = "DRIFT",
                    accent = ShieldGold,
                    width = 58.dp,
                    height = 58.dp,
                    tag = "handbrake_btn",
                    cd = "Handbrake",
                    onHoldChanged = { sim.input.handbrake = it },
                )
                HoldPedalButton(
                    icon = Icons.Default.ArrowDownward,
                    label = "BRAKE",
                    accent = HeroCrimson,
                    width = 66.dp,
                    height = 68.dp,
                    tag = "brake_btn",
                    cd = "Brake and reverse",
                    onHoldChanged = { sim.input.brake = it },
                )
                HoldPedalButton(
                    icon = Icons.Default.ArrowUpward,
                    label = "GAS",
                    accent = ReactorCyan,
                    width = 72.dp,
                    height = 84.dp,
                    tag = "gas_btn",
                    cd = "Accelerate",
                    onHoldChanged = { sim.input.accel = it },
                )
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit,
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val baseRadiusDp = 62.dp

    Box(
        modifier = Modifier
            .size(baseRadiusDp * 2)
            .testTag("virtual_joystick")
            .semantics { contentDescription = "Virtual movement joystick" }
            .pointerInput(Unit) {
                val maxDist = size.width * 0.36f
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val nx = knobOffset.x + dragAmount.x
                        val ny = knobOffset.y + dragAmount.y
                        val dist = sqrt(nx * nx + ny * ny)
                        knobOffset = if (dist > maxDist) Offset(nx / dist * maxDist, ny / dist * maxDist) else Offset(nx, ny)
                        onMove((knobOffset.x / maxDist).coerceIn(-1f, 1f), (knobOffset.y / maxDist).coerceIn(-1f, 1f))
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(Color(0x550B111E), radius = size.width * 0.48f, center = c)
            drawCircle(ReactorCyan.copy(alpha = 0.55f), radius = size.width * 0.48f, center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
            drawCircle(ReactorCyan.copy(alpha = 0.85f), radius = 22.dp.toPx(), center = c + knobOffset)
            drawCircle(Color.White.copy(alpha = 0.9f), radius = 8.dp.toPx(), center = c + knobOffset)
        }
    }
}

@Composable
private fun ActionCircleButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    size: Dp,
    tag: String,
    cd: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) accent else ObsidianGlass,
        modifier = Modifier
            .size(size)
            .border(1.5.dp, accent.copy(alpha = if (active) 1f else 0.72f), CircleShape)
            .testTag(tag)
            .semantics { contentDescription = cd },
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) Color(0xFF070A10) else accent,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) Color(0xFF070A10) else TextPrimary,
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun HoldPedalButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    width: Dp,
    height: Dp,
    tag: String,
    cd: String,
    onHoldChanged: (Boolean) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(if (pressed) accent else ObsidianGlass)
            .border(1.5.dp, accent.copy(alpha = if (pressed) 1f else 0.7f), RoundedCornerShape(16.dp))
            .testTag(tag)
            .semantics { contentDescription = cd }
            .pointerInteropFilter { event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        pressed = true
                        onHoldChanged(true)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        pressed = false
                        onHoldChanged(false)
                        true
                    }
                    else -> false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = if (pressed) Color(0xFF070A10) else accent, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (pressed) Color(0xFF070A10) else TextPrimary)
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun HoldActionChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    tag: String,
    cd: String,
    onHoldChanged: (Boolean) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (pressed) accent else ObsidianGlass)
            .border(1.2.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
            .testTag(tag)
            .semantics { contentDescription = cd }
            .pointerInteropFilter { event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        pressed = true
                        onHoldChanged(true)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        pressed = false
                        onHoldChanged(false)
                        true
                    }
                    else -> false
                }
            }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = if (pressed) Color(0xFF070A10) else accent, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (pressed) Color(0xFF070A10) else TextPrimary)
        }
    }
}
