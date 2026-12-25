package com.example.game.storage

import android.content.Context
import com.example.game.model.ElementPower
import com.example.game.model.GraphicsQuality
import com.example.game.model.HeroType
import com.example.game.model.RealmType
import com.example.game.model.SaveData
import com.example.game.model.TimePreset
import com.example.game.model.VehicleCustomization
import com.example.game.model.WeatherType

class SaveManager(context: Context) {
    private val prefs = context.getSharedPreferences("jnsp_superhero_save", Context.MODE_PRIVATE)

    fun load(): SaveData {
        val defaultSave = SaveData()
        val heroName = prefs.getString("selected_hero", defaultSave.selectedHero.name) ?: defaultSave.selectedHero.name
        val selectedHero = runCatching { HeroType.valueOf(heroName) }.getOrDefault(defaultSave.selectedHero)
        val graphicsName = prefs.getString("graphics", defaultSave.graphicsQuality.name) ?: defaultSave.graphicsQuality.name
        val timeName = prefs.getString("time_preset", defaultSave.timePreset.name) ?: defaultSave.timePreset.name
        val weatherName = prefs.getString("weather", defaultSave.weatherType.name) ?: defaultSave.weatherType.name

        val unlockedVehicles = prefs.getStringSet("unlocked_vehicles", defaultSave.unlockedVehicles)
            ?.toSet() ?: defaultSave.unlockedVehicles
        val completedMissions = prefs.getStringSet("completed_missions", emptySet())?.toSet() ?: emptySet()

        val customRaw = prefs.getString("customizations", "") ?: ""
        val customMap = HashMap<String, VehicleCustomization>()
        if (customRaw.isNotEmpty()) {
            customRaw.split(";").forEach { entry ->
                val parts = entry.split(",")
                if (parts.size == 4) {
                    val id = parts[0]
                    val col = parts[1].toIntOrNull() ?: return@forEach
                    val wheel = parts[2].toIntOrNull() ?: 0
                    val upg = parts[3].toIntOrNull() ?: 1
                    customMap[id] = VehicleCustomization(col, wheel, upg)
                }
            }
        }

        return SaveData(
            credits = prefs.getInt("credits", defaultSave.credits),
            xp = prefs.getInt("xp", defaultSave.xp),
            selectedHero = selectedHero,
            selectedCarId = prefs.getString("selected_car", defaultSave.selectedCarId) ?: defaultSave.selectedCarId,
            selectedBikeId = prefs.getString("selected_bike", defaultSave.selectedBikeId) ?: defaultSave.selectedBikeId,
            unlockedHeroes = HeroType.entries.toSet(),
            unlockedVehicles = unlockedVehicles,
            completedMissions = completedMissions,
            customizations = customMap,
            graphicsQuality = runCatching { GraphicsQuality.valueOf(graphicsName) }.getOrDefault(defaultSave.graphicsQuality),
            timePreset = runCatching { TimePreset.valueOf(timeName) }.getOrDefault(defaultSave.timePreset),
            weatherType = runCatching { WeatherType.valueOf(weatherName) }.getOrDefault(defaultSave.weatherType),
            soundEnabled = prefs.getBoolean("sound_enabled", true),
            cameraDistance = prefs.getFloat("camera_distance", 7.5f),
            lastPlayerX = prefs.getFloat("last_x", 0f),
            lastPlayerZ = prefs.getFloat("last_z", 18f),
            hasSavedPosition = prefs.getBoolean("has_pos", false),
            selectedElement = runCatching {
                ElementPower.valueOf(prefs.getString("selected_element", defaultSave.selectedElement.name) ?: defaultSave.selectedElement.name)
            }.getOrDefault(defaultSave.selectedElement),
            currentRealm = runCatching {
                RealmType.valueOf(prefs.getString("current_realm", defaultSave.currentRealm.name) ?: defaultSave.currentRealm.name)
            }.getOrDefault(defaultSave.currentRealm),
            heroHealthLevel = prefs.getInt("hero_hp_lvl", 1).coerceIn(1, 5),
            heroEnergyLevel = prefs.getInt("hero_en_lvl", 1).coerceIn(1, 5),
            heroPowerLevel = prefs.getInt("hero_pwr_lvl", 1).coerceIn(1, 5),
            heroSpeedLevel = prefs.getInt("hero_spd_lvl", 1).coerceIn(1, 5),
        )
    }

    fun save(data: SaveData) {
        val customSerialized = data.customizations.entries.joinToString(";") { (id, c) ->
            "$id,${c.colorArgb},${c.wheelStyle},${c.upgradeLevel}"
        }
        prefs.edit()
            .putInt("credits", data.credits)
            .putInt("xp", data.xp)
            .putString("selected_hero", data.selectedHero.name)
            .putString("selected_car", data.selectedCarId)
            .putString("selected_bike", data.selectedBikeId)
            .putStringSet("unlocked_vehicles", data.unlockedVehicles)
            .putStringSet("completed_missions", data.completedMissions)
            .putString("customizations", customSerialized)
            .putString("graphics", data.graphicsQuality.name)
            .putString("time_preset", data.timePreset.name)
            .putString("weather", data.weatherType.name)
            .putBoolean("sound_enabled", data.soundEnabled)
            .putFloat("camera_distance", data.cameraDistance)
            .putFloat("last_x", data.lastPlayerX)
            .putFloat("last_z", data.lastPlayerZ)
            .putBoolean("has_pos", data.hasSavedPosition)
            .putString("selected_element", data.selectedElement.name)
            .putString("current_realm", data.currentRealm.name)
            .putInt("hero_hp_lvl", data.heroHealthLevel)
            .putInt("hero_en_lvl", data.heroEnergyLevel)
            .putInt("hero_pwr_lvl", data.heroPowerLevel)
            .putInt("hero_spd_lvl", data.heroSpeedLevel)
            .apply()
    }
}
