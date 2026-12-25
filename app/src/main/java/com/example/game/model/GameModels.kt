package com.example.game.model

enum class GameScreen {
    MAIN_MENU,
    PLAYING,
    CHARACTER_SELECT,
    CAR_GARAGE,
    BIKE_GARAGE,
    MISSIONS,
    WORLD_MAP,
    SETTINGS,
    PAUSED,
}

enum class RenderMode {
    MENU_CINEMATIC,
    WORLD_PLAY,
    HERO_SHOWROOM,
    VEHICLE_SHOWROOM,
}

enum class HeroType(
    val displayName: String,
    val title: String,
    val unlockCost: Int,
    val speedStat: Int,
    val strengthStat: Int,
    val defenseStat: Int,
    val agilityStat: Int,
    val powerStat: Int,
    val bio: String,
    val abilities: List<String>,
) {
    JNSP_MASTER(
        displayName = "JNSP Master Hero",
        title = "Prime Guardian",
        unlockCost = 0,
        speedStat = 95,
        strengthStat = 94,
        defenseStat = 96,
        agilityStat = 88,
        powerStat = 99,
        bio = "Armored protector of JNSP City powered by a radiant cyan-blue chest reactor. Fully sealed black & crimson exoskeleton.",
        abilities = listOf("Energy Blast", "Blue Reactor Wave", "Controlled Flight", "Energy Shield", "Super Speed", "Super Jump"),
    ),
    SPIDER_STRIKER(
        displayName = "Arachnid Sentinel",
        title = "Skyline Acrobat",
        unlockCost = 0,
        speedStat = 90,
        strengthStat = 78,
        defenseStat = 72,
        agilityStat = 99,
        powerStat = 86,
        bio = "High-agility urban vigilante with flexible crimson-obsidian weave armor, expressive glowing lenses, and skyline web-swing physics.",
        abilities = listOf("Web Swing", "Web Shot", "Wall Climb & Run", "High Jump", "Acrobatic Dodge", "Spider Strike"),
    ),
    DARK_DETECTIVE(
        displayName = "Night Detective",
        title = "Shadow Strategist",
        unlockCost = 0,
        speedStat = 80,
        strengthStat = 86,
        defenseStat = 92,
        agilityStat = 85,
        powerStat = 82,
        bio = "Tall armored investigator with a pointed cowl and dynamic flowing cape. Excels at stealth, grappling, and tactical driving.",
        abilities = listOf("Grappling Hook", "Cape Glide", "Detective Vision", "Stealth Mode", "Tactical Strike", "Night Vision"),
    ),
    BLADE_HUNTER(
        displayName = "Eclipse Hunter",
        title = "Supernatural Swordsman",
        unlockCost = 0,
        speedStat = 96,
        strengthStat = 90,
        defenseStat = 80,
        agilityStat = 95,
        powerStat = 91,
        bio = "Futuristic dark hunter clad in a long tactical coat and protective visor, wielding a plasma-forged katana with swift aerial combos.",
        abilities = listOf("Plasma Slash", "Phantom Dash", "Energy Arc", "Acrobatic Leap", "Hunter Sense", "Blade Tempest"),
    ),
}

enum class VehicleCategory(val label: String, val isBike: Boolean = false) {
    SUPERCAR("Supercar"),
    SPORTS("Sports Car"),
    LUXURY_SEDAN("Luxury Sedan"),
    LUXURY_SUV("Luxury SUV"),
    RACING("Race Car"),
    OFFROAD("Off-Road"),
    MUSCLE("Muscle Car"),
    ELECTRIC("Electric"),
    POLICE("Police Interceptor"),
    PICKUP("Pickup Truck"),
    BIKE_SUPERSPORT("Super Sport", true),
    BIKE_STREET("Street Fighter", true),
    BIKE_RACING("Track Bike", true),
    BIKE_ADVENTURE("Adventure", true),
    BIKE_OFFROAD("Dirt Bike", true),
    BIKE_TOURING("Touring", true),
}

data class VehicleSpec(
    val id: String,
    val name: String,
    val category: VehicleCategory,
    val maxSpeed: Float,       // m/s (35 m/s ~ 126 km/h arcade display scaled to 260+)
    val displaySpeedScale: Float,
    val acceleration: Float,   // m/s^2
    val brakePower: Float,
    val handling: Float,       // turn rad/s factor
    val mass: Float,
    val grip: Float,           // lateral damping
    val suspensionStiff: Float,
    val defaultColor: Int,
    val length: Float,
    val width: Float,
    val height: Float,
    val wheelRadius: Float,
    val clearance: Float,
    val unlockCost: Int,
    val topSpeedStat: Int,
    val accelStat: Int,
    val handlingStat: Int,
    val armorStat: Int,
) {
    val isBike: Boolean get() = category.isBike
}

enum class GraphicsQuality(val label: String, val drawDistance: Float, val rainCount: Int, val treeDensity: Int, val trafficCount: Int, val npcCount: Int) {
    LOW("Low", 190f, 0, 1, 5, 10),
    MEDIUM("Medium", 290f, 90, 2, 9, 18),
    HIGH("High", 420f, 180, 3, 14, 28),
}

enum class WeatherType(val label: String) {
    CLEAR("Clear"),
    CLOUDY("Cloudy"),
    FOG("Fog"),
    RAIN("Rain"),
}

enum class TimePreset(val label: String, val hour: Float) {
    AUTO("Auto Cycle", -1f),
    SUNRISE("Sunrise", 6.2f),
    MORNING("Morning", 9.5f),
    AFTERNOON("Afternoon", 14.5f),
    SUNSET("Sunset", 18.4f),
    NIGHT("Night", 22.5f),
}

enum class MissionType(val label: String) {
    STORY("Story"),
    RACING("Racing"),
    RESCUE("Rescue"),
    COMBAT("Combat"),
    INVESTIGATION("Investigation"),
    HUNTER("Hunter"),
    EXPLORATION("Exploration"),
}

data class Vec3Data(val x: Float, val y: Float, val z: Float)

data class MissionDef(
    val id: String,
    val title: String,
    val type: MissionType,
    val description: String,
    val objectiveHint: String,
    val recommendedHero: HeroType?,
    val rewardCredits: Int,
    val rewardXp: Int,
    val waypoints: List<Vec3Data>,
    val targetEnemies: Int = 0,
    val isRace: Boolean = false,
)

data class MapPoi(
    val id: String,
    val name: String,
    val category: String,
    val x: Float,
    val z: Float,
    val colorHex: Long,
)

data class DistrictDef(
    val name: String,
    val centerX: Float,
    val centerZ: Float,
    val radius: Float,
    val description: String,
)

data class VehicleCustomization(
    val colorArgb: Int,
    val wheelStyle: Int = 0, // 0=Chrome, 1=Obsidian, 2=Gold, 3=Crimson
    val upgradeLevel: Int = 1, // 1..4
)

data class SaveData(
    val credits: Int = 12500,
    val xp: Int = 0,
    val selectedHero: HeroType = HeroType.JNSP_MASTER,
    val selectedCarId: String = "apex_gt",
    val selectedBikeId: String = "viper_rr",
    val unlockedHeroes: Set<HeroType> = HeroType.entries.toSet(),
    val unlockedVehicles: Set<String> = setOf(
        "apex_gt", "pulse_rs", "obsidian_sedan", "police_cruiser", "viper_rr", "street_600",
    ),
    val completedMissions: Set<String> = emptySet(),
    val customizations: Map<String, VehicleCustomization> = emptyMap(),
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val timePreset: TimePreset = TimePreset.AFTERNOON,
    val weatherType: WeatherType = WeatherType.CLEAR,
    val soundEnabled: Boolean = true,
    val cameraDistance: Float = 7.5f,
    val lastPlayerX: Float = 0f,
    val lastPlayerZ: Float = 18f,
    val hasSavedPosition: Boolean = false,
)

data class HudSnapshot(
    val health: Float = 100f,
    val maxHealth: Float = 100f,
    val energy: Float = 100f,
    val maxEnergy: Float = 100f,
    val armor: Float = 100f,
    val playerX: Float = 0f,
    val playerY: Float = 0f,
    val playerZ: Float = 18f,
    val playerYaw: Float = 0f,
    val districtName: String = "Downtown Core",
    val isFlying: Boolean = false,
    val isWebSwinging: Boolean = false,
    val isShieldActive: Boolean = false,
    val isDetectiveVision: Boolean = false,
    val isStealth: Boolean = false,
    val inVehicle: Boolean = false,
    val isBike: Boolean = false,
    val vehicleName: String = "",
    val vehicleSpeedKmh: Int = 0,
    val vehicleGear: Int = 1,
    val vehicleRpmRatio: Float = 0f,
    val vehicleDamage: Float = 0f,
    val cockpitCamera: Boolean = false,
    val canEnterVehicle: Boolean = false,
    val nearbyVehicleName: String = "",
    val nearbyVehicleIsBike: Boolean = false,
    val powerCooldownRatio: Float = 0f,
    val blastCooldownRatio: Float = 0f,
    val waveCooldownRatio: Float = 0f,
    val timeOfDayLabel: String = "14:30",
    val weatherLabel: String = "Clear",
    val activeMissionTitle: String = "",
    val activeMissionObjective: String = "",
    val activeMissionProgress: String = "",
    val activeMissionTargetX: Float? = null,
    val activeMissionTargetZ: Float? = null,
    val missionDistanceMeters: Int = 0,
    val customWaypointX: Float? = null,
    val customWaypointZ: Float? = null,
    val enemyCountAlive: Int = 0,
    val missionBannerText: String? = null,
    val credits: Int = 0,
    val xp: Int = 0,
    val vehicleMarkers: List<Triple<Float, Float, Boolean>> = emptyList(), // x, z, isBike
    val enemyMarkers: List<Pair<Float, Float>> = emptyList(),
)
