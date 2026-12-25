package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.engine.GameGLSurfaceView
import com.example.game.model.GameScreen
import com.example.game.ui.GameViewModel
import com.example.game.ui.components.GameControlsOverlay
import com.example.game.ui.components.HudOverlay
import com.example.game.ui.screens.GarageScreen
import com.example.game.ui.screens.HeroSelectionScreen
import com.example.game.ui.screens.MainMenuScreen
import com.example.game.ui.screens.MissionsScreen
import com.example.game.ui.screens.SettingsScreen
import com.example.game.ui.screens.UpgradesScreen
import com.example.game.ui.screens.WorldMapScreen
import com.example.ui.theme.HeroCrimson
import com.example.ui.theme.JnspGameTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ReactorCyan
import com.example.ui.theme.ShieldGold
import com.example.ui.theme.TextPrimary

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JnspGameTheme {
                JnspSuperheroApp(viewModel = viewModel)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.savePosition()
    }
}

@Composable
private fun JnspSuperheroApp(viewModel: GameViewModel) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val saveData by viewModel.saveData.collectAsStateWithLifecycle()
    val hud by viewModel.hud.collectAsStateWithLifecycle()
    val previewHero by viewModel.previewHero.collectAsStateWithLifecycle()
    val garageVehicleId by viewModel.garageVehicleId.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glView = remember {
        GameGLSurfaceView(context, viewModel.renderer, viewModel.simulation)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    glView.onResume()
                    viewModel.soundEngine.resume()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    glView.onPause()
                    viewModel.soundEngine.pause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back navigation across screens
    if (screen != GameScreen.MAIN_MENU) {
        BackHandler {
            when (screen) {
                GameScreen.PLAYING -> viewModel.navigate(GameScreen.PAUSED)
                GameScreen.PAUSED -> viewModel.navigate(GameScreen.PLAYING)
                else -> viewModel.navigate(GameScreen.MAIN_MENU)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        // Persistent Full-Bleed Real-Time 3D OpenGL ES Viewport
        AndroidView(
            factory = { glView },
            modifier = Modifier.fillMaxSize(),
        )

        // Safe-area UI overlay layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            when (screen) {
                GameScreen.MAIN_MENU -> MainMenuScreen(
                    saveData = saveData,
                    onStartGame = { viewModel.startNewGame() },
                    onContinue = { viewModel.continueGame() },
                    onNavigate = { viewModel.navigate(it) },
                )

                GameScreen.PLAYING -> {
                    HudOverlay(
                        hud = hud,
                        onPause = { viewModel.navigate(GameScreen.PAUSED) },
                        onOpenMap = { viewModel.navigate(GameScreen.WORLD_MAP) },
                    )
                    GameControlsOverlay(
                        hud = hud,
                        heroType = saveData.selectedHero,
                        sim = viewModel.simulation,
                        onSelectElement = { viewModel.selectElement(it) },
                    )
                }

                GameScreen.PAUSED -> PauseOverlay(
                    onResume = { viewModel.navigate(GameScreen.PLAYING) },
                    onNavigate = { viewModel.navigate(it) },
                )

                GameScreen.CHARACTER_SELECT -> HeroSelectionScreen(
                    previewHero = previewHero,
                    equippedHero = saveData.selectedHero,
                    onPreview = { viewModel.previewHero(it) },
                    onEquip = { viewModel.selectHero(it) },
                    onRotate = { viewModel.rotateShowroom(it) },
                    onZoom = { viewModel.zoomShowroom(it) },
                    onBack = { viewModel.navigate(GameScreen.MAIN_MENU) },
                    onDeploy = { viewModel.navigate(GameScreen.PLAYING) },
                )

                GameScreen.CAR_GARAGE -> GarageScreen(
                    isBikeGarage = false,
                    selectedVehicleId = garageVehicleId,
                    saveData = saveData,
                    onSelectVehicle = { viewModel.selectGarageVehicle(it) },
                    onPaintChange = { id, col -> viewModel.setVehiclePaint(id, col) },
                    onWheelChange = { id, style -> viewModel.setVehicleWheelStyle(id, style) },
                    onUpgrade = { viewModel.upgradeVehicle(it) },
                    onDriveOrUnlock = { viewModel.driveVehicleNow(it) },
                    onRotate = { viewModel.rotateShowroom(it) },
                    onBack = { viewModel.navigate(GameScreen.MAIN_MENU) },
                )

                GameScreen.BIKE_GARAGE -> GarageScreen(
                    isBikeGarage = true,
                    selectedVehicleId = garageVehicleId,
                    saveData = saveData,
                    onSelectVehicle = { viewModel.selectGarageVehicle(it) },
                    onPaintChange = { id, col -> viewModel.setVehiclePaint(id, col) },
                    onWheelChange = { id, style -> viewModel.setVehicleWheelStyle(id, style) },
                    onUpgrade = { viewModel.upgradeVehicle(it) },
                    onDriveOrUnlock = { viewModel.driveVehicleNow(it) },
                    onRotate = { viewModel.rotateShowroom(it) },
                    onBack = { viewModel.navigate(GameScreen.MAIN_MENU) },
                )

                GameScreen.MISSIONS -> MissionsScreen(
                    saveData = saveData,
                    onLaunchMission = { viewModel.launchMission(it) },
                    onBack = { viewModel.navigate(GameScreen.MAIN_MENU) },
                )

                GameScreen.WORLD_MAP -> WorldMapScreen(
                    hud = hud,
                    onSetWaypoint = { x, z -> viewModel.setMapWaypoint(x, z) },
                    onFastTravel = { x, z -> viewModel.fastTravel(x, z) },
                    onTravelRealm = { viewModel.travelToRealm(it) },
                    onBack = { viewModel.navigate(GameScreen.PLAYING) },
                )

                GameScreen.UPGRADES -> UpgradesScreen(
                    saveData = saveData,
                    onUpgrade = { viewModel.upgradeHeroStat(it) },
                    onBack = { viewModel.navigate(GameScreen.MAIN_MENU) },
                )

                GameScreen.SETTINGS -> SettingsScreen(
                    saveData = saveData,
                    onGraphics = { viewModel.setGraphicsQuality(it) },
                    onTime = { viewModel.setTimePreset(it) },
                    onWeather = { viewModel.setWeather(it) },
                    onSound = { viewModel.setSoundEnabled(it) },
                    onCameraDist = { viewModel.setCameraDistance(it) },
                    onBack = { viewModel.navigate(GameScreen.MAIN_MENU) },
                )
            }
        }
    }
}

@Composable
private fun PauseOverlay(
    onResume: () -> Unit,
    onNavigate: (GameScreen) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA05070C))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ObsidianGlass)
                .border(1.dp, ReactorCyan.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("PAUSED", style = MaterialTheme.typography.headlineMedium, color = ReactorCyan)
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onResume,
                colors = ButtonDefaults.buttonColors(containerColor = HeroCrimson, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_btn"),
            ) {
                Text("RESUME GAME", style = MaterialTheme.typography.labelLarge)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PauseNavChip("HEROES", ReactorCyan, Modifier.weight(1f)) { onNavigate(GameScreen.CHARACTER_SELECT) }
                PauseNavChip("CARS", ShieldGold, Modifier.weight(1f)) { onNavigate(GameScreen.CAR_GARAGE) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PauseNavChip("BIKES", HeroCrimson, Modifier.weight(1f)) { onNavigate(GameScreen.BIKE_GARAGE) }
                PauseNavChip("MAP", ReactorCyan, Modifier.weight(1f)) { onNavigate(GameScreen.WORLD_MAP) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PauseNavChip("MISSIONS", ShieldGold, Modifier.weight(1f)) { onNavigate(GameScreen.MISSIONS) }
                PauseNavChip("UPGRADES", HeroCrimson, Modifier.weight(1f)) { onNavigate(GameScreen.UPGRADES) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PauseNavChip("SETTINGS", TextPrimary, Modifier.weight(1f)) { onNavigate(GameScreen.SETTINGS) }
            }

            Surface(
                onClick = { onNavigate(GameScreen.MAIN_MENU) },
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_main_menu_btn"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("MAIN MENU", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun PauseNavChip(label: String, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = modifier
            .height(48.dp)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = accent)
        }
    }
}
