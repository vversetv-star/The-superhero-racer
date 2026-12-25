package com.example.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.game.audio.SoundEngine
import com.example.game.engine.GameSimulation
import com.example.game.engine.WorldRenderer
import com.example.game.model.ElementPower
import com.example.game.model.GameCatalog
import com.example.game.model.GameScreen
import com.example.game.model.GraphicsQuality
import com.example.game.model.HeroType
import com.example.game.model.HudSnapshot
import com.example.game.model.MissionDef
import com.example.game.model.RealmType
import com.example.game.model.RenderMode
import com.example.game.model.SaveData
import com.example.game.model.TimePreset
import com.example.game.model.VehicleCustomization
import com.example.game.model.WeatherType
import com.example.game.storage.SaveManager
import com.example.game.ui.screens.HeroStatUpgrade
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val saveManager = SaveManager(application)
    val soundEngine = SoundEngine()

    private val _saveData = MutableStateFlow(saveManager.load())
    val saveData: StateFlow<SaveData> = _saveData.asStateFlow()

    private val _screen = MutableStateFlow(GameScreen.MAIN_MENU)
    val screen: StateFlow<GameScreen> = _screen.asStateFlow()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _garageVehicleId = MutableStateFlow(_saveData.value.selectedCarId)
    val garageVehicleId: StateFlow<String> = _garageVehicleId.asStateFlow()

    private val _previewHero = MutableStateFlow(_saveData.value.selectedHero)
    val previewHero: StateFlow<HeroType> = _previewHero.asStateFlow()

    val simulation = GameSimulation(
        sound = soundEngine,
        onMissionReward = { missionId, _, _ ->
            _saveData.update { cur ->
                val updated = cur.copy(
                    credits = cur.credits + (GameCatalog.missions.firstOrNull { it.id == missionId }?.rewardCredits ?: 0),
                    xp = cur.xp + (GameCatalog.missions.firstOrNull { it.id == missionId }?.rewardXp ?: 0),
                    completedMissions = cur.completedMissions + missionId,
                )
                saveManager.save(updated)
                updated
            }
        },
        onHudUpdate = { snapshot ->
            _hud.value = snapshot
        },
        onAutosave = {
            savePosition()
        },
    )

    val renderer = WorldRenderer(simulation)

    init {
        val s = _saveData.value
        soundEngine.enabled = s.soundEnabled
        simulation.selectedHero = s.selectedHero
        simulation.graphicsQuality = s.graphicsQuality
        simulation.applyTimePreset(s.timePreset)
        simulation.weatherType = s.weatherType
        simulation.preferredCameraDistance = s.cameraDistance
        simulation.credits = s.credits
        simulation.xp = s.xp
        simulation.selectedElement = s.selectedElement
        simulation.activeRealm = s.currentRealm
        simulation.applyHeroUpgrades(s.heroHealthLevel, s.heroEnergyLevel, s.heroPowerLevel, s.heroSpeedLevel)
        simulation.setCustomizations(s.customizations)
        if (s.hasSavedPosition) {
            simulation.playerPos.set(s.lastPlayerX, 0f, s.lastPlayerZ)
        }
        renderer.showroomHeroType = s.selectedHero
        renderer.showroomVehicleId = s.selectedCarId
        renderer.showroomVehicleCustom = s.customizations[s.selectedCarId]
        renderer.renderMode = RenderMode.MENU_CINEMATIC
        soundEngine.start()
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.stop()
    }

    fun navigate(target: GameScreen) {
        soundEngine.playUiClick()
        _screen.value = target
        when (target) {
            GameScreen.MAIN_MENU -> {
                savePosition()
                renderer.renderMode = RenderMode.MENU_CINEMATIC
            }
            GameScreen.PLAYING -> {
                renderer.renderMode = RenderMode.WORLD_PLAY
                simulation.pushHud()
            }
            GameScreen.CHARACTER_SELECT -> {
                _previewHero.value = _saveData.value.selectedHero
                renderer.showroomHeroType = _saveData.value.selectedHero
                renderer.showroomYawDeg = 22f
                renderer.showroomZoom = 1.0f
                renderer.showroomAutoRotate = true
                renderer.renderMode = RenderMode.HERO_SHOWROOM
            }
            GameScreen.CAR_GARAGE -> {
                val id = _saveData.value.selectedCarId
                _garageVehicleId.value = id
                updateGarageRenderer(id)
                renderer.renderMode = RenderMode.VEHICLE_SHOWROOM
            }
            GameScreen.BIKE_GARAGE -> {
                val id = _saveData.value.selectedBikeId
                _garageVehicleId.value = id
                updateGarageRenderer(id)
                renderer.renderMode = RenderMode.VEHICLE_SHOWROOM
            }
            GameScreen.MISSIONS, GameScreen.WORLD_MAP, GameScreen.UPGRADES, GameScreen.SETTINGS, GameScreen.PAUSED -> {
                renderer.renderMode = RenderMode.MENU_CINEMATIC
            }
        }
    }

    fun startNewGame() {
        simulation.teleportTo(0f, 18f)
        simulation.startMission(GameCatalog.missions.first())
        navigate(GameScreen.PLAYING)
    }

    fun continueGame() {
        navigate(GameScreen.PLAYING)
    }

    fun previewHero(hero: HeroType) {
        _previewHero.value = hero
        renderer.showroomHeroType = hero
        renderer.showroomAutoRotate = true
    }

    fun selectHero(hero: HeroType) {
        _saveData.update { cur ->
            val updated = cur.copy(selectedHero = hero)
            saveManager.save(updated)
            updated
        }
        simulation.selectedHero = hero
        simulation.isFlying = false
        simulation.isWebSwinging = false
        simulation.detectiveVision = false
        simulation.isStealth = false
        renderer.showroomHeroType = hero
        simulation.showBanner("${hero.displayName.uppercase()} READY")
    }

    fun selectGarageVehicle(vehicleId: String) {
        _garageVehicleId.value = vehicleId
        updateGarageRenderer(vehicleId)
    }

    private fun updateGarageRenderer(vehicleId: String) {
        renderer.showroomVehicleId = vehicleId
        renderer.showroomVehicleCustom = _saveData.value.customizations[vehicleId]
        renderer.showroomAutoRotate = true
        renderer.showroomZoom = 1.0f
    }

    fun unlockOrSelectVehicle(vehicleId: String): Boolean {
        val spec = GameCatalog.findVehicle(vehicleId)
        val cur = _saveData.value
        if (vehicleId in cur.unlockedVehicles) {
            val updated = if (spec.isBike) cur.copy(selectedBikeId = vehicleId) else cur.copy(selectedCarId = vehicleId)
            _saveData.value = updated
            saveManager.save(updated)
            return true
        }
        if (cur.credits >= spec.unlockCost) {
            val updated = cur.copy(
                credits = cur.credits - spec.unlockCost,
                unlockedVehicles = cur.unlockedVehicles + vehicleId,
                selectedCarId = if (spec.isBike) cur.selectedCarId else vehicleId,
                selectedBikeId = if (spec.isBike) vehicleId else cur.selectedBikeId,
            )
            _saveData.value = updated
            simulation.credits = updated.credits
            saveManager.save(updated)
            soundEngine.playMissionComplete()
            return true
        }
        return false
    }

    fun driveVehicleNow(vehicleId: String) {
        if (unlockOrSelectVehicle(vehicleId)) {
            navigate(GameScreen.PLAYING)
            simulation.spawnSelectedVehicleNearPlayer(vehicleId)
        }
    }

    fun setVehiclePaint(vehicleId: String, colorArgb: Int) {
        val cur = _saveData.value
        val existing = cur.customizations[vehicleId] ?: VehicleCustomization(colorArgb)
        val next = cur.customizations + (vehicleId to existing.copy(colorArgb = colorArgb))
        val updated = cur.copy(customizations = next)
        _saveData.value = updated
        simulation.setCustomizations(next)
        renderer.showroomVehicleCustom = next[vehicleId]
        saveManager.save(updated)
    }

    fun setVehicleWheelStyle(vehicleId: String, style: Int) {
        val cur = _saveData.value
        val spec = GameCatalog.findVehicle(vehicleId)
        val existing = cur.customizations[vehicleId] ?: VehicleCustomization(spec.defaultColor)
        val next = cur.customizations + (vehicleId to existing.copy(wheelStyle = style))
        val updated = cur.copy(customizations = next)
        _saveData.value = updated
        simulation.setCustomizations(next)
        renderer.showroomVehicleCustom = next[vehicleId]
        saveManager.save(updated)
    }

    fun upgradeVehicle(vehicleId: String): Boolean {
        val cur = _saveData.value
        val spec = GameCatalog.findVehicle(vehicleId)
        val existing = cur.customizations[vehicleId] ?: VehicleCustomization(spec.defaultColor)
        if (existing.upgradeLevel >= 4) return false
        val cost = existing.upgradeLevel * 1200
        if (cur.credits < cost) return false
        val next = cur.customizations + (vehicleId to existing.copy(upgradeLevel = existing.upgradeLevel + 1))
        val updated = cur.copy(credits = cur.credits - cost, customizations = next)
        _saveData.value = updated
        simulation.credits = updated.credits
        simulation.setCustomizations(next)
        renderer.showroomVehicleCustom = next[vehicleId]
        saveManager.save(updated)
        soundEngine.playCheckpoint()
        return true
    }

    fun launchMission(mission: MissionDef) {
        mission.recommendedHero?.let { selectHero(it) }
        simulation.startMission(mission)
        navigate(GameScreen.PLAYING)
    }

    fun setGraphicsQuality(q: GraphicsQuality) {
        val updated = _saveData.value.copy(graphicsQuality = q)
        _saveData.value = updated
        simulation.graphicsQuality = q
        saveManager.save(updated)
    }

    fun setTimePreset(t: TimePreset) {
        val updated = _saveData.value.copy(timePreset = t)
        _saveData.value = updated
        simulation.applyTimePreset(t)
        saveManager.save(updated)
    }

    fun setWeather(w: WeatherType) {
        val updated = _saveData.value.copy(weatherType = w)
        _saveData.value = updated
        simulation.weatherType = w
        saveManager.save(updated)
    }

    fun setSoundEnabled(enabled: Boolean) {
        val updated = _saveData.value.copy(soundEnabled = enabled)
        _saveData.value = updated
        soundEngine.enabled = enabled
        saveManager.save(updated)
    }

    fun setCameraDistance(dist: Float) {
        val updated = _saveData.value.copy(cameraDistance = dist)
        _saveData.value = updated
        simulation.preferredCameraDistance = dist
        saveManager.save(updated)
    }

    fun fastTravel(x: Float, z: Float) {
        simulation.teleportTo(x, z)
        simulation.setWaypoint(x, z)
        navigate(GameScreen.PLAYING)
    }

    fun setMapWaypoint(x: Float, z: Float) {
        simulation.setWaypoint(x, z)
    }

    fun rotateShowroom(deltaDeg: Float) {
        renderer.showroomAutoRotate = false
        renderer.showroomYawDeg += deltaDeg
    }

    fun zoomShowroom(delta: Float) {
        renderer.showroomZoom = (renderer.showroomZoom + delta).coerceIn(0.65f, 1.85f)
    }

    fun selectElement(element: ElementPower) {
        simulation.selectElement(element)
        _saveData.update { cur ->
            val updated = cur.copy(selectedElement = element)
            saveManager.save(updated)
            updated
        }
    }

    fun travelToRealm(realm: RealmType) {
        simulation.travelToRealm(realm)
        _saveData.update { cur ->
            val updated = cur.copy(
                currentRealm = realm,
                lastPlayerX = realm.spawnX,
                lastPlayerZ = realm.spawnZ,
                hasSavedPosition = true,
            )
            saveManager.save(updated)
            updated
        }
        navigate(GameScreen.PLAYING)
    }

    fun upgradeHeroStat(stat: HeroStatUpgrade): Boolean {
        val cur = _saveData.value
        val curLevel = when (stat) {
            HeroStatUpgrade.HEALTH -> cur.heroHealthLevel
            HeroStatUpgrade.ENERGY -> cur.heroEnergyLevel
            HeroStatUpgrade.POWER -> cur.heroPowerLevel
            HeroStatUpgrade.SPEED -> cur.heroSpeedLevel
        }
        if (curLevel >= 5) return false
        val cost = curLevel * 1500
        if (cur.credits < cost) return false
        val updated = when (stat) {
            HeroStatUpgrade.HEALTH -> cur.copy(credits = cur.credits - cost, heroHealthLevel = curLevel + 1)
            HeroStatUpgrade.ENERGY -> cur.copy(credits = cur.credits - cost, heroEnergyLevel = curLevel + 1)
            HeroStatUpgrade.POWER -> cur.copy(credits = cur.credits - cost, heroPowerLevel = curLevel + 1)
            HeroStatUpgrade.SPEED -> cur.copy(credits = cur.credits - cost, heroSpeedLevel = curLevel + 1)
        }
        _saveData.value = updated
        simulation.credits = updated.credits
        simulation.applyHeroUpgrades(updated.heroHealthLevel, updated.heroEnergyLevel, updated.heroPowerLevel, updated.heroSpeedLevel)
        simulation.health = simulation.maxHealth
        simulation.energy = simulation.maxEnergy
        saveManager.save(updated)
        soundEngine.playCheckpoint()
        return true
    }

    fun savePosition() {
        val updated = _saveData.value.copy(
            credits = simulation.credits,
            xp = simulation.xp,
            selectedElement = simulation.selectedElement,
            currentRealm = simulation.activeRealm,
            lastPlayerX = simulation.playerPos.x,
            lastPlayerZ = simulation.playerPos.z,
            hasSavedPosition = true,
        )
        _saveData.value = updated
        saveManager.save(updated)
    }
}
