package com.example.game.engine

import com.example.game.audio.SoundEngine
import com.example.game.model.ElementPower
import com.example.game.model.GameCatalog
import com.example.game.model.GraphicsQuality
import com.example.game.model.HeroType
import com.example.game.model.HudSnapshot
import com.example.game.model.MissionDef
import com.example.game.model.RealmType
import com.example.game.model.TimePreset
import com.example.game.model.Vec3Data
import com.example.game.model.VehicleCustomization
import com.example.game.model.VehicleSpec
import com.example.game.model.WeatherType
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class VehicleInstance(
    val spec: VehicleSpec,
    val pos: Vec3,
    var yaw: Float,
    val isTraffic: Boolean = false,
) {
    var speed: Float = 0f
    var steerAngle: Float = 0f
    var wheelSpinDeg: Float = 0f
    var pitchDeg: Float = 0f
    var rollDeg: Float = 0f
    var braking: Boolean = false
    var damage: Float = 0f
    var vy: Float = 0f
    var trafficAxisX: Boolean = false
    var trafficDir: Float = 1f
}

class NpcInstance(
    val pos: Vec3,
    var yaw: Float,
    var walkPhase: Float,
    val speed: Float,
    val shirtArgb: Int,
    val pantsArgb: Int,
    val minZ: Float,
    val maxZ: Float,
    val axisX: Boolean,
)

class EnemyInstance(
    val pos: Vec3,
    var hp: Float,
    val isHumanoid: Boolean,
    var alive: Boolean = true,
    var attackCooldown: Float = 1.6f,
    val isBoss: Boolean = false,
    val maxHp: Float = hp,
    var slowTimer: Float = 0f,
    var yaw: Float = 0f,
)

class EnergyProjectile(
    val pos: Vec3,
    val vel: Vec3,
    val r: Float,
    val g: Float,
    val b: Float,
    var life: Float = 1.8f,
    val radius: Float = 0.42f,
    val damage: Float = 45f,
    val fromEnemy: Boolean = false,
    val element: ElementPower = ElementPower.PLASMA,
)

class EnergyWave(
    val x: Float,
    val y: Float,
    val z: Float,
    var radius: Float = 1.2f,
    val maxRadius: Float = 20f,
    val r: Float = 0.05f,
    val g: Float = 0.85f,
    val b: Float = 1.0f,
    var alpha: Float = 0.9f,
)

class InputState {
    @Volatile var moveX: Float = 0f
    @Volatile var moveY: Float = 0f
    @Volatile var camDeltaYaw: Float = 0f
    @Volatile var camDeltaPitch: Float = 0f
    @Volatile var sprint: Boolean = false
    @Volatile var accel: Boolean = false
    @Volatile var brake: Boolean = false
    @Volatile var handbrake: Boolean = false
    @Volatile var steerLeft: Boolean = false
    @Volatile var steerRight: Boolean = false
    @Volatile var flyUp: Boolean = false
    @Volatile var flyDown: Boolean = false
}

class GameSimulation(
    private val sound: SoundEngine,
    private val onMissionReward: (missionId: String, credits: Int, xp: Int) -> Unit,
    private val onHudUpdate: (HudSnapshot) -> Unit,
    private val onAutosave: () -> Unit = {},
) {
    val world: WorldData = WorldBuilder.build()
    val input = InputState()

    // Core Player State
    val playerPos = Vec3(0f, 0f, 18f)
    var playerYaw = Math.PI.toFloat() // Facing JNSP Tower HQ north (-Z)
    var playerVelY = 0f
    var playerGrounded = true
    var jumpsRemaining = 2
    var maxHealth = 100f
    var maxEnergy = 100f
    var health = 100f
    var energy = 100f
    var armor = 100f
    var credits = 12500
    var xp = 0

    // Hero Upgrade Levels (1..5)
    @Volatile var heroHealthLevel = 1
    @Volatile var heroEnergyLevel = 1
    @Volatile var heroPowerLevel = 1
    @Volatile var heroSpeedLevel = 1

    // Combat Combo State
    private var comboCount = 0
    private var comboTimer = 0f
    private var autosaveTimer = 0f

    @Volatile var selectedHero: HeroType = HeroType.JNSP_MASTER
    @Volatile var selectedElement: ElementPower = ElementPower.PLASMA
    @Volatile var activeRealm: RealmType = RealmType.MEGA_CITY
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM
    @Volatile var timePreset: TimePreset = TimePreset.AFTERNOON
        private set
    @Volatile var weatherType: WeatherType = WeatherType.CLEAR
    @Volatile var preferredCameraDistance: Float = 7.5f
    var currentHour: Float = 14.5f

    private var customizations: Map<String, VehicleCustomization> = emptyMap()

    // Superhero States
    val heroAnim = HeroAnimState()
    var isFlying = false
    var isWebSwinging = false
    val webAnchor = Vec3()
    var isShieldActive = false
    var detectiveVision = false
    var isStealth = false
    private var attackTimer = 0f
    private var powerTimer = 0f
    private var blastCooldown = 0f
    private var waveCooldown = 0f
    private var simTime = 0f

    // Camera
    val cameraPos = Vec3(0f, 3.2f, 25.5f)
    val cameraTarget = Vec3(0f, 1.5f, 18f)
    var camYaw = Math.PI.toFloat()
    var camPitch = 0.24f
    @Volatile var cockpitCamera = false

    // World Entities (thread-safe for simultaneous GL render thread + Compose UI thread access)
    val vehicles = CopyOnWriteArrayList<VehicleInstance>()
    val npcs = ArrayList<NpcInstance>()
    val enemies = CopyOnWriteArrayList<EnemyInstance>()
    val projectiles = CopyOnWriteArrayList<EnergyProjectile>()
    val waves = CopyOnWriteArrayList<EnergyWave>()
    @Volatile var activeVehicle: VehicleInstance? = null
    val inVehicle: Boolean get() = activeVehicle != null

    // Mission State
    @Volatile private var activeMission: MissionDef? = null
    private var waypointIndex = 0
    @Volatile var customWaypointX: Float? = null
    @Volatile var customWaypointZ: Float? = null
    private var missionBannerText: String? = null
    private var missionBannerTimer = 0f
    private var hudPushTimer = 0f

    init {
        spawnInitialVehicles()
        spawnNpcs()
        startMission(GameCatalog.missions.first())
    }

    fun setCustomizations(map: Map<String, VehicleCustomization>) {
        customizations = map
    }

    fun getCustomization(id: String): VehicleCustomization? = customizations[id]

    fun applyTimePreset(preset: TimePreset) {
        timePreset = preset
        if (preset.hour >= 0f) currentHour = preset.hour
    }

    private fun spawnInitialVehicles() {
        vehicles.clear()
        // Immediately parked near JNSP Plaza so player can test driving & cockpit right away!
        vehicles.add(VehicleInstance(GameCatalog.findVehicle("apex_gt"), Vec3(-5.2f, 0f, 12f), 0f))
        vehicles.add(VehicleInstance(GameCatalog.findVehicle("viper_rr"), Vec3(5.0f, 0f, 13f), 0f))
        vehicles.add(VehicleInstance(GameCatalog.findVehicle("police_cruiser"), Vec3(-22f, 0f, 44f), (Math.PI * 0.5).toFloat()))
        vehicles.add(VehicleInstance(GameCatalog.findVehicle("ion_hyper"), Vec3(24f, 0f, 44f), (-Math.PI * 0.5).toFloat()))
        vehicles.add(VehicleInstance(GameCatalog.findVehicle("dunerunner_4x4"), Vec3(-95f, 0f, -95f), 0.4f))
        vehicles.add(VehicleInstance(GameCatalog.findVehicle("valkyrie_lm"), Vec3(-8f, 0f, 110f), (Math.PI * 0.5).toFloat()))
        vehicles.add(VehicleInstance(GameCatalog.findVehicle("dirt_mx"), Vec3(-124f, 0f, -142f), 1.5f))

        // Ambient AI Traffic cars cruising roads
        val trafficColors = listOf("obsidian_sedan", "pulse_rs", "titan_suv", "raptor_pickup", "fury_v8")
        for (i in 0 until 6) {
            val spec = GameCatalog.findVehicle(trafficColors[i % trafficColors.size])
            val onHoriz = i % 2 == 0
            val v = if (onHoriz) {
                VehicleInstance(spec, Vec3(-60f + i * 26f, 0f, if (i % 4 == 0) 45f else -45f), (Math.PI * 0.5).toFloat(), isTraffic = true).apply {
                    trafficAxisX = true
                    trafficDir = if (i % 4 == 0) 1f else -1f
                    yaw = if (trafficDir > 0) (Math.PI * 0.5).toFloat() else (-Math.PI * 0.5).toFloat()
                    speed = 11f
                }
            } else {
                VehicleInstance(spec, Vec3(if (i % 3 == 0) 54.5f else -54.5f, 0f, -40f + i * 18f), 0f, isTraffic = true).apply {
                    trafficAxisX = false
                    trafficDir = if (i % 3 == 0) -1f else 1f
                    yaw = if (trafficDir > 0) 0f else Math.PI.toFloat()
                    speed = 10f
                }
            }
            vehicles.add(v)
        }
    }

    private fun spawnNpcs() {
        val shirts = listOf(0xFF2B5B84.toInt(), 0xFFB84343.toInt(), 0xFFD9C7A6.toInt(), 0xFF3E7A56.toInt(), 0xFF5D4B7A.toInt(), 0xFF202A3A.toInt())
        val pants = listOf(0xFF222832.toInt(), 0xFF364558.toInt(), 0xFF4B433B.toInt(), 0xFF1A1D24.toInt())
        val rng = Random(404)
        for (i in 0 until 26) {
            val axisX = i % 2 == 0
            val x = if (axisX) -60f + rng.nextFloat() * 120f else (if (i % 4 == 1) 10.5f else -10.5f)
            val z = if (axisX) (if (i % 4 == 0) 10.5f else -10.5f) else -70f + rng.nextFloat() * 140f
            npcs.add(
                NpcInstance(
                    pos = Vec3(x, 0f, z),
                    yaw = if (axisX) (Math.PI * 0.5).toFloat() else 0f,
                    walkPhase = rng.nextFloat() * 6.28f,
                    speed = 1.4f + rng.nextFloat() * 0.9f,
                    shirtArgb = shirts[i % shirts.size],
                    pantsArgb = pants[i % pants.size],
                    minZ = -82f,
                    maxZ = 82f,
                    axisX = axisX,
                )
            )
        }
    }

    fun applyHeroUpgrades(hpLvl: Int, enLvl: Int, pwrLvl: Int, spdLvl: Int) {
        heroHealthLevel = hpLvl.coerceIn(1, 5)
        heroEnergyLevel = enLvl.coerceIn(1, 5)
        heroPowerLevel = pwrLvl.coerceIn(1, 5)
        heroSpeedLevel = spdLvl.coerceIn(1, 5)
        maxHealth = 100f + (heroHealthLevel - 1) * 30f
        maxEnergy = 100f + (heroEnergyLevel - 1) * 25f
        health = health.coerceAtMost(maxHealth)
        energy = energy.coerceAtMost(maxEnergy)
    }

    fun selectElement(element: ElementPower) {
        selectedElement = element
        sound.playUiClick()
        showBanner("${element.label.uppercase()} POWER ACTIVE")
        pushHud()
    }

    fun travelToRealm(realm: RealmType) {
        activeRealm = realm
        teleportTo(realm.spawnX, realm.spawnZ)
        showBanner("ENTERED ${realm.displayName.uppercase()}")
    }

    fun startMission(mission: MissionDef) {
        activeMission = mission
        activeRealm = mission.realm
        waypointIndex = 0
        enemies.clear()
        if (mission.targetEnemies > 0 || mission.hasBoss) {
            val center = mission.waypoints.firstOrNull() ?: Vec3Data(0f, 0f, -6f)
            val isHumanoid = mission.id == "m_eclipse_hunt"
            for (i in 0 until mission.targetEnemies) {
                val angle = i * (2f * Math.PI.toFloat() / mission.targetEnemies.coerceAtLeast(1))
                val dist = 9f + (i % 2) * 5f
                val hp = if (isHumanoid) 95f else 65f
                enemies.add(
                    EnemyInstance(
                        pos = Vec3(center.x + cos(angle) * dist, 0f, center.z + sin(angle) * dist),
                        hp = hp,
                        isHumanoid = isHumanoid,
                        maxHp = hp,
                    )
                )
            }
            if (mission.hasBoss) {
                enemies.add(
                    EnemyInstance(
                        pos = Vec3(center.x, 0f, center.z - 6f),
                        hp = 520f,
                        isHumanoid = true,
                        isBoss = true,
                        maxHp = 520f,
                        attackCooldown = 1.4f,
                    )
                )
            }
        }
        showBanner(if (mission.hasBoss) "BOSS: SHADOW WARRIOR!" else "MISSION: ${mission.title.uppercase()}")
        if (mission.waypoints.isNotEmpty()) {
            val wp = mission.waypoints.first()
            if (playerPos.distanceXZ(wp.x, wp.z) > 120f) {
                teleportTo(wp.x, wp.z + 18f)
            }
        }
        pushHud()
    }

    fun spawnSelectedVehicleNearPlayer(vehicleId: String) {
        val spec = GameCatalog.findVehicle(vehicleId)
        // Reuse existing non-traffic instance or add new near player
        val existing = vehicles.firstOrNull { !it.isTraffic && it.spec.id == vehicleId }
        val spawnX = playerPos.x + sin(playerYaw) * 5.2f
        val spawnZ = playerPos.z + cos(playerYaw) * 5.2f
        if (existing != null) {
            existing.pos.set(spawnX, 0f, spawnZ)
            existing.yaw = playerYaw
            existing.speed = 0f
            activeVehicle = existing
        } else {
            val v = VehicleInstance(spec, Vec3(spawnX, 0f, spawnZ), playerYaw)
            vehicles.add(0, v)
            activeVehicle = v
        }
        isFlying = false
        isWebSwinging = false
        sound.playVehicleDoor()
        showBanner("DRIVING ${spec.name.uppercase()}")
        pushHud()
    }

    fun teleportTo(x: Float, z: Float) {
        val av = activeVehicle
        if (av != null) {
            av.pos.set(x, 0f, z)
            av.speed = 0f
        }
        playerPos.set(x, 0f, z)
        playerVelY = 0f
        isFlying = false
        isWebSwinging = false
        pushHud()
    }

    fun setWaypoint(x: Float?, z: Float?) {
        customWaypointX = x
        customWaypointZ = z
        pushHud()
    }

    fun currentMissionTarget(): Vec3Data? {
        val m = activeMission ?: return null
        if (enemies.any { it.alive }) {
            val nearest = enemies.filter { it.alive }.minByOrNull { it.pos.distanceXZ(playerPos.x, playerPos.z) }
            if (nearest != null) return Vec3Data(nearest.pos.x, nearest.pos.y, nearest.pos.z)
        }
        return m.waypoints.getOrNull(waypointIndex)
    }

    // === ACTION TRIGGERS (Called from Compose HUD) ===

    private fun registerComboHit(e: EnemyInstance, baseDamage: Float, element: ElementPower? = null) {
        comboCount++
        comboTimer = 3.2f
        val comboMult = (1f + (comboCount - 1) * 0.12f).coerceAtMost(2.2f)
        val powerMult = 1f + (heroPowerLevel - 1) * 0.18f
        val dmg = baseDamage * comboMult * powerMult
        e.hp -= dmg
        if (element == ElementPower.ICE) {
            e.slowTimer = 3.5f
        } else if (element == ElementPower.WIND && !e.isBoss) {
            val dx = e.pos.x - playerPos.x
            val dz = e.pos.z - playerPos.z
            val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.5f)
            e.pos.x += (dx / d) * 4.5f
            e.pos.z += (dz / d) * 4.5f
        }
        if (e.hp <= 0f) {
            e.alive = false
            if (e.isBoss) {
                credits += 2500
                xp += 450
                showBanner("SHADOW WARRIOR DEFEATED!")
                sound.playMissionComplete()
            } else {
                credits += 250
                xp += 55
            }
        }
    }

    fun triggerJump() {
        if (inVehicle) return
        if (isFlying) {
            playerVelY = 12f
            return
        }
        if (playerGrounded || jumpsRemaining > 0) {
            val isDouble = !playerGrounded
            val superBoost = when (selectedHero) {
                HeroType.JNSP_MASTER -> 15.5f
                HeroType.SPIDER_STRIKER -> 16.8f
                HeroType.BLADE_HUNTER -> 14.5f
                HeroType.DARK_DETECTIVE -> 12.6f
            }
            playerVelY = if (isDouble) superBoost * 0.96f else superBoost
            playerGrounded = false
            jumpsRemaining = (jumpsRemaining - 1).coerceAtLeast(0)
            if (isDouble) {
                val el = selectedElement
                waves.add(EnergyWave(playerPos.x, playerPos.y + 0.15f, playerPos.z, 0.5f, 4.5f, el.r, el.g, el.b, 0.85f))
                showBanner("DOUBLE JUMP!")
            }
            sound.playJump()
        }
    }

    fun triggerAttack() {
        if (inVehicle) return
        attackTimer = 0.36f
        heroAnim.isAttacking = true
        heroAnim.attackProgress = 0f
        if (selectedHero == HeroType.BLADE_HUNTER) sound.playSwordSlash() else sound.playEnergyBlast()

        val range = if (selectedHero == HeroType.BLADE_HUNTER) 8.0f else 6.4f
        val damage = if (selectedHero == HeroType.BLADE_HUNTER) 52f else 40f
        for (e in enemies) {
            if (!e.alive) continue
            if (e.pos.distanceTo(playerPos) <= range + (if (e.isBoss) 1.4f else 0f)) {
                registerComboHit(e, damage, selectedElement)
            }
        }
    }

    fun triggerEnergyBlast() {
        val el = selectedElement
        if (inVehicle || blastCooldown > 0f || energy < el.energyCost) return
        blastCooldown = 0.40f
        energy = (energy - el.energyCost).coerceAtLeast(0f)
        powerTimer = 0.38f
        heroAnim.isPowerCasting = true

        val dirX = sin(playerYaw)
        val dirZ = cos(playerYaw)
        val baseDmg = if (selectedHero == HeroType.JNSP_MASTER) 58f else 44f
        val speed = 34f * el.speedMult
        projectiles.add(
            EnergyProjectile(
                pos = Vec3(playerPos.x + dirX * 1.1f, playerPos.y + 1.45f, playerPos.z + dirZ * 1.1f),
                vel = Vec3(dirX * speed, if (isFlying) -1f else 0f, dirZ * speed),
                r = el.r, g = el.g, b = el.b,
                radius = if (el == ElementPower.EARTH) 0.56f else 0.44f,
                damage = baseDmg * el.damageMult,
                element = el,
            )
        )
        sound.playEnergyBlast()
    }

    fun triggerEnergyWave() {
        val el = selectedElement
        if (inVehicle || waveCooldown > 0f || energy < 26f) return
        waveCooldown = 2.4f
        energy = (energy - 26f).coerceAtLeast(0f)
        powerTimer = 0.52f
        heroAnim.isPowerCasting = true
        waves.add(EnergyWave(playerPos.x, playerPos.y + 0.9f, playerPos.z, 1.4f, el.waveRadius, el.r, el.g, el.b, 0.92f))
        for (e in enemies) {
            if (!e.alive) continue
            if (e.pos.distanceXZ(playerPos.x, playerPos.z) < el.waveRadius) {
                registerComboHit(e, 82f * el.damageMult, el)
            }
        }
        sound.playEnergyWave()
    }

    fun toggleFlight() {
        if (inVehicle) return
        if (selectedHero == HeroType.JNSP_MASTER) {
            isFlying = !isFlying
            if (isFlying) {
                playerPos.y = (playerPos.y + 1.8f).coerceAtLeast(2.2f)
                playerGrounded = false
                playerVelY = 0f
                isWebSwinging = false
            }
            sound.playFlightToggle()
        } else if (selectedHero == HeroType.DARK_DETECTIVE) {
            detectiveVision = !detectiveVision
            sound.playShieldToggle()
            showBanner(if (detectiveVision) "DETECTIVE VISION ON" else "DETECTIVE VISION OFF")
        } else {
            triggerWebSwing()
        }
    }

    fun toggleShieldOrStealth() {
        if (inVehicle) return
        if (selectedHero == HeroType.DARK_DETECTIVE) {
            isStealth = !isStealth
            showBanner(if (isStealth) "STEALTH ENGAGED" else "STEALTH OFF")
        } else {
            isShieldActive = !isShieldActive
        }
        sound.playShieldToggle()
    }

    fun triggerWebSwing() {
        if (inVehicle) return
        if (isWebSwinging) {
            isWebSwinging = false
            playerVelY = 8.5f
            return
        }
        // Attach web / grapple line to nearest elevated building anchor ahead
        val best = world.webAnchors
            .filter { it.distanceXZ(playerPos.x, playerPos.z) in 8f..88f }
            .minByOrNull { it.distanceXZ(playerPos.x, playerPos.z) }
            ?: Vec3(playerPos.x + sin(playerYaw) * 28f, 36f, playerPos.z + cos(playerYaw) * 28f)
        webAnchor.copyFrom(best)
        isWebSwinging = true
        isFlying = false
        playerGrounded = false
        playerVelY = 12f
        sound.playWebZip()
    }

    fun toggleEnterExitVehicle() {
        val current = activeVehicle
        if (current != null) {
            // Exit vehicle onto driver side
            val sideX = -cos(current.yaw) * (current.spec.width * 0.9f + 0.9f)
            val sideZ = sin(current.yaw) * (current.spec.width * 0.9f + 0.9f)
            playerPos.set(current.pos.x + sideX, 0f, current.pos.z + sideZ)
            playerYaw = current.yaw
            current.speed *= 0.25f
            activeVehicle = null
            cockpitCamera = false
            sound.playVehicleDoor()
        } else {
            val nearest = vehicles.minByOrNull { it.pos.distanceXZ(playerPos.x, playerPos.z) }
            if (nearest != null && nearest.pos.distanceXZ(playerPos.x, playerPos.z) < 6.5f) {
                activeVehicle = nearest
                isFlying = false
                isWebSwinging = false
                isShieldActive = false
                cockpitCamera = false
                sound.playVehicleDoor()
                showBanner("ENTERED ${nearest.spec.name.uppercase()}")
            }
        }
        pushHud()
    }

    fun toggleCameraMode() {
        if (inVehicle && activeVehicle?.spec?.isBike == false) {
            cockpitCamera = !cockpitCamera
        } else {
            preferredCameraDistance = when {
                preferredCameraDistance < 6f -> 7.8f
                preferredCameraDistance < 10f -> 11.5f
                else -> 5.0f
            }
        }
        pushHud()
    }

    fun showBanner(text: String) {
        missionBannerText = text
        missionBannerTimer = 2.6f
    }

    fun stepMenuIdle(dt: Float) {
        simTime += dt
        heroAnim.animTime = simTime
        heroAnim.speedNorm = 0f
        heroAnim.isFlying = false
        heroAnim.isShieldActive = false
        sound.engineRpm = 0f
        sound.actionIntensity = 0.08f
        updateWorldAmbient(dt)
    }

    fun step(dt: Float) {
        simTime += dt
        heroAnim.animTime = simTime
        if (timePreset == TimePreset.AUTO) {
            currentHour = (currentHour + dt * 0.08f) % 24f
        } else {
            currentHour = timePreset.hour
        }

        blastCooldown = (blastCooldown - dt).coerceAtLeast(0f)
        waveCooldown = (waveCooldown - dt).coerceAtLeast(0f)
        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) comboCount = 0
        }
        if (missionBannerTimer > 0f) {
            missionBannerTimer -= dt
            if (missionBannerTimer <= 0f) missionBannerText = null
        }

        // Regenerate energy (scaled by Energy upgrade)
        val regenRate = 11f + (heroEnergyLevel - 1) * 3.5f
        if (isShieldActive) {
            energy = (energy - dt * 6f).coerceAtLeast(0f)
            if (energy <= 0f) isShieldActive = false
        } else {
            energy = (energy + dt * regenRate).coerceAtMost(maxEnergy)
        }
        if (!enemies.any { it.alive } && health < maxHealth) {
            health = (health + dt * 2.5f).coerceAtMost(maxHealth)
        }

        // Periodic autosave every 15 seconds during gameplay
        autosaveTimer += dt
        if (autosaveTimer >= 15f) {
            autosaveTimer = 0f
            onAutosave()
        }

        if (attackTimer > 0f) {
            attackTimer -= dt
            heroAnim.isAttacking = true
            heroAnim.attackProgress = 1f - (attackTimer / 0.36f).coerceIn(0f, 1f)
        } else {
            heroAnim.isAttacking = false
        }
        if (powerTimer > 0f) {
            powerTimer -= dt
            heroAnim.isPowerCasting = true
        } else {
            heroAnim.isPowerCasting = false
        }

        // Camera touch drag rotation
        camYaw += input.camDeltaYaw
        camPitch = GlMath.clamp(camPitch + input.camDeltaPitch, -0.25f, 0.92f)
        input.camDeltaYaw = 0f
        input.camDeltaPitch = 0f

        val av = activeVehicle
        if (av != null) {
            stepActiveVehicle(av, dt)
        } else {
            stepPlayerOnFoot(dt)
        }

        updateWorldAmbient(dt)
        stepProjectilesAndWaves(dt)
        stepEnemies(dt)
        stepMissionProgress()
        updateCamera(dt)

        heroAnim.isFlying = isFlying
        heroAnim.isWebSwinging = isWebSwinging
        heroAnim.isShieldActive = isShieldActive
        heroAnim.isStealth = isStealth
        heroAnim.isRidingBike = av?.spec?.isBike == true
        heroAnim.isAirborne = !playerGrounded && !isFlying && av == null
        heroAnim.velocityY = playerVelY

        // Live audio feedback for reactive engine rumble & dynamic BGM intensity
        sound.engineRpm = if (av != null) (abs(av.speed) / av.spec.maxSpeed).coerceIn(0.08f, 1f) else 0f
        sound.actionIntensity = when {
            av != null -> (0.55f + (abs(av.speed) / av.spec.maxSpeed) * 0.45f).coerceIn(0.55f, 1f)
            isFlying || isWebSwinging -> 0.85f
            enemies.any { it.alive } -> 0.78f
            else -> 0.42f
        }

        hudPushTimer += dt
        if (hudPushTimer >= 0.11f) {
            hudPushTimer = 0f
            pushHud()
        }
    }

    private fun stepPlayerOnFoot(dt: Float) {
        val ix = input.moveX
        val iy = input.moveY
        val mag = sqrt(ix * ix + iy * iy).coerceAtMost(1f)

        val baseSpeed = when (selectedHero) {
            HeroType.JNSP_MASTER -> 11.5f
            HeroType.BLADE_HUNTER -> 12.2f
            HeroType.SPIDER_STRIKER -> 11.8f
            HeroType.DARK_DETECTIVE -> 9.8f
        }
        val spdBoost = 1f + (heroSpeedLevel - 1) * 0.12f
        val moveSpeed = when {
            isFlying -> (if (input.sprint) 34f else 22f) * spdBoost
            isWebSwinging -> 26f * spdBoost
            input.sprint -> baseSpeed * 1.65f * spdBoost
            else -> baseSpeed * spdBoost
        }

        if (mag > 0.08f) {
            val fwdX = -sin(camYaw)
            val fwdZ = -cos(camYaw)
            val rightX = cos(camYaw)
            val rightZ = -sin(camYaw)
            // Joystick UP is negative iy
            val dx = fwdX * (-iy) + rightX * ix
            val dz = fwdZ * (-iy) + rightZ * ix
            val targetYaw = GlMath.yawFromVector(dx, dz)
            playerYaw = GlMath.dampAngleRad(playerYaw, targetYaw, 10f, dt)

            val stepDist = moveSpeed * mag * dt
            val nx = playerPos.x + sin(playerYaw) * stepDist
            val nz = playerPos.z + cos(playerYaw) * stepDist
            if (isFlying || !collidesWithBuilding(nx, nz, 0.65f, playerPos.y)) {
                playerPos.x = GlMath.clamp(nx, -185f, 195f)
                playerPos.z = GlMath.clamp(nz, -195f, 175f)
            }
            heroAnim.speedNorm = GlMath.damp(heroAnim.speedNorm, if (input.sprint) 1.35f else mag * 0.95f, 10f, dt)
            heroAnim.capeTrail = GlMath.damp(heroAnim.capeTrail, if (input.sprint) 1f else 0.5f, 6f, dt)
        } else {
            heroAnim.speedNorm = GlMath.damp(heroAnim.speedNorm, 0f, 10f, dt)
            heroAnim.capeTrail = GlMath.damp(heroAnim.capeTrail, 0f, 5f, dt)
        }

        // Web Swing / Grapple pull motion
        if (isWebSwinging) {
            val tx = webAnchor.x - playerPos.x
            val ty = webAnchor.y - playerPos.y
            val tz = webAnchor.z - playerPos.z
            val d = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1f)
            playerPos.x += (tx / d) * 26f * dt
            playerPos.z += (tz / d) * 26f * dt
            playerVelY = (ty / d) * 14f - 2.5f
            playerPos.y = (playerPos.y + playerVelY * dt).coerceAtLeast(0f)
            if (d < 8f || playerPos.y > 42f) {
                isWebSwinging = false
                playerVelY = 7.5f
            }
        } else if (isFlying) {
            var climb = 0f
            if (input.flyUp) climb += 18f
            if (input.flyDown) climb -= 18f
            playerPos.y = GlMath.clamp(playerPos.y + climb * dt, 0.2f, 88f)
            if (playerPos.y <= 0.25f && input.flyDown) {
                isFlying = false
                playerPos.y = 0f
                playerGrounded = true
            }
        } else {
            // Gravity & landing
            playerVelY -= 32f * dt
            playerPos.y += playerVelY * dt
            if (playerPos.y <= 0f) {
                playerPos.y = 0f
                playerVelY = 0f
                playerGrounded = true
                jumpsRemaining = 2
            }
        }
    }

    private fun stepActiveVehicle(v: VehicleInstance, dt: Float) {
        val spec = v.spec
        val upgradeLevel = customizations[spec.id]?.upgradeLevel ?: 1
        val upgMult = 1f + (upgradeLevel - 1) * 0.09f
        val maxSpd = spec.maxSpeed * upgMult

        val throttle = if (input.accel || input.moveY < -0.25f) 1f else 0f
        val rev = if (input.brake || input.moveY > 0.35f) 1f else 0f
        val steerInput = (if (input.steerLeft) 1f else 0f) - (if (input.steerRight) 1f else 0f) - input.moveX * 0.9f

        v.braking = rev > 0.1f && v.speed > 1.5f || input.handbrake

        if (throttle > 0.1f) {
            v.speed += spec.acceleration * upgMult * throttle * dt
        } else if (rev > 0.1f) {
            if (v.speed > 0.5f) v.speed -= spec.brakePower * rev * dt
            else v.speed -= spec.acceleration * 0.55f * rev * dt
        } else {
            // Rolling drag
            v.speed *= (1f - 1.35f * dt).coerceAtLeast(0f)
        }

        if (input.handbrake) {
            v.speed *= (1f - 3.6f * dt).coerceAtLeast(0f)
        }

        v.speed = GlMath.clamp(v.speed, -14f, maxSpd)

        val targetSteer = GlMath.clamp(steerInput, -1f, 1f) * 0.52f
        v.steerAngle = GlMath.damp(v.steerAngle, targetSteer, 8.5f, dt)

        val speedFactor = GlMath.clamp(abs(v.speed) / 8f, 0f, 1f)
        val dirSign = if (v.speed >= 0f) 1f else -1f
        val driftBoost = if (input.handbrake) 1.35f else 1f
        v.yaw += v.steerAngle * spec.handling * driftBoost * speedFactor * dirSign * dt

        val nx = v.pos.x + sin(v.yaw) * v.speed * dt
        val nz = v.pos.z + cos(v.yaw) * v.speed * dt
        val radius = spec.width * 0.65f
        if (!collidesWithBuilding(nx, nz, radius, v.pos.y)) {
            v.pos.x = GlMath.clamp(nx, -185f, 195f)
            v.pos.z = GlMath.clamp(nz, -195f, 175f)
        } else {
            if (abs(v.speed) > 8f) {
                v.damage = (v.damage + abs(v.speed) * 0.4f).coerceAtMost(100f)
                sound.playCollision()
            }
            v.speed = -v.speed * 0.25f
        }

        // Stunt ramp jumps!
        var onRamp = false
        for (ramp in world.ramps) {
            if (abs(v.pos.x - ramp.x) < ramp.d * 0.55f && abs(v.pos.z - ramp.z) < ramp.w * 0.65f && abs(v.speed) > 10f) {
                onRamp = true
                if (v.pos.y < ramp.h * 0.9f) v.vy = 11.5f
            }
        }
        v.vy -= 26f * dt
        v.pos.y += v.vy * dt
        if (v.pos.y <= 0f) {
            v.pos.y = 0f
            v.vy = 0f
        }

        // Wheel spin & dynamic suspension body pitch / roll
        v.wheelSpinDeg += (v.speed / spec.wheelRadius) * dt * GlMath.RAD2DEG
        val targetPitch = if (onRamp) -16f else (rev * 2.8f - throttle * 2.1f) * speedFactor
        val targetRoll = v.steerAngle * 14f * speedFactor * (if (spec.isBike) 1.6f else 1f)
        v.pitchDeg = GlMath.damp(v.pitchDeg, targetPitch, 7f, dt)
        v.rollDeg = GlMath.damp(v.rollDeg, targetRoll, 7f, dt)

        // Sync hero position & camera yaw smoothly behind car
        playerPos.copyFrom(v.pos)
        playerYaw = v.yaw
        heroAnim.steerAngle = v.steerAngle
        if (abs(v.speed) > 1.2f) {
            camYaw = GlMath.dampAngleRad(camYaw, v.yaw + Math.PI.toFloat(), 4.2f, dt)
        }
    }

    private fun updateWorldAmbient(dt: Float) {
        // AI Traffic cars
        for (v in vehicles) {
            if (!v.isTraffic) continue
            if (v.trafficAxisX) {
                v.pos.x += v.trafficDir * v.speed * dt
                if (v.pos.x > 88f) v.trafficDir = -1f
                if (v.pos.x < -88f) v.trafficDir = 1f
                v.yaw = if (v.trafficDir > 0) (Math.PI * 0.5).toFloat() else (-Math.PI * 0.5).toFloat()
            } else {
                v.pos.z += v.trafficDir * v.speed * dt
                if (v.pos.z > 95f) v.trafficDir = -1f
                if (v.pos.z < -85f) v.trafficDir = 1f
                v.yaw = if (v.trafficDir > 0) 0f else Math.PI.toFloat()
            }
            v.wheelSpinDeg += (v.speed / v.spec.wheelRadius) * dt * GlMath.RAD2DEG
        }

        // NPC Pedestrians
        for (npc in npcs) {
            npc.walkPhase += dt * 4.5f * npc.speed
            if (npc.axisX) {
                npc.pos.x += sin(npc.yaw) * npc.speed * dt
                if (npc.pos.x > 75f) npc.yaw = (-Math.PI * 0.5).toFloat()
                if (npc.pos.x < -75f) npc.yaw = (Math.PI * 0.5).toFloat()
            } else {
                npc.pos.z += cos(npc.yaw) * npc.speed * dt
                if (npc.pos.z > npc.maxZ) npc.yaw = Math.PI.toFloat()
                if (npc.pos.z < npc.minZ) npc.yaw = 0f
            }
        }
    }

    private fun stepProjectilesAndWaves(dt: Float) {
        if (projectiles.isNotEmpty()) {
            val deadProjectiles = ArrayList<EnergyProjectile>()
            for (p in projectiles) {
                p.life -= dt
                p.pos.x += p.vel.x * dt
                p.pos.y += p.vel.y * dt
                p.pos.z += p.vel.z * dt
                var hit = false
                if (p.fromEnemy) {
                    if (!inVehicle && !isShieldActive && !isStealth && p.pos.distanceXZ(playerPos.x, playerPos.z) < 1.8f && abs(p.pos.y - (playerPos.y + 1.2f)) < 2.4f) {
                        health = (health - p.damage).coerceAtLeast(10f)
                        hit = true
                    }
                } else {
                    for (e in enemies) {
                        if (!e.alive) continue
                        val hitRadius = if (e.isBoss) 3.1f else 2.2f
                        if (e.pos.distanceXZ(p.pos.x, p.pos.z) < hitRadius) {
                            registerComboHit(e, p.damage, p.element)
                            hit = true
                            break
                        }
                    }
                }
                if (hit || p.life <= 0f) deadProjectiles.add(p)
            }
            if (deadProjectiles.isNotEmpty()) projectiles.removeAll(deadProjectiles.toSet())
        }

        if (waves.isNotEmpty()) {
            val deadWaves = ArrayList<EnergyWave>()
            for (w in waves) {
                w.radius += 26f * dt
                w.alpha = (1f - w.radius / w.maxRadius).coerceIn(0f, 1f)
                if (w.radius >= w.maxRadius) deadWaves.add(w)
            }
            if (deadWaves.isNotEmpty()) waves.removeAll(deadWaves.toSet())
        }
    }

    private fun stepEnemies(dt: Float) {
        for (e in enemies) {
            if (!e.alive) continue
            if (e.slowTimer > 0f) e.slowTimer -= dt
            val speedMult = if (e.slowTimer > 0f) 0.45f else 1f
            val dist = e.pos.distanceXZ(playerPos.x, playerPos.z)
            if (dist > 0.5f) {
                e.yaw = GlMath.yawFromVector(playerPos.x - e.pos.x, playerPos.z - e.pos.z)
            }
            val chaseRange = if (e.isBoss) 95f else 42f
            val stopDist = if (e.isBoss) 8.5f else 6f
            val moveSpd = (if (e.isBoss) 6.2f else 3.2f) * speedMult
            if (dist < chaseRange && dist > stopDist) {
                val tx = (playerPos.x - e.pos.x) / dist
                val tz = (playerPos.z - e.pos.z) / dist
                e.pos.x += tx * moveSpd * dt
                e.pos.z += tz * moveSpd * dt
            }
            e.attackCooldown -= dt
            if (e.isBoss && dist < 44f && e.attackCooldown <= 0f && !isStealth) {
                e.attackCooldown = if (e.hp < e.maxHp * 0.4f) 1.55f else 2.25f
                val dx = (playerPos.x - e.pos.x) / dist.coerceAtLeast(1f)
                val dz = (playerPos.z - e.pos.z) / dist.coerceAtLeast(1f)
                projectiles.add(
                    EnergyProjectile(
                        pos = Vec3(e.pos.x + dx * 1.4f, 2.1f, e.pos.z + dz * 1.4f),
                        vel = Vec3(dx * 22f, 0f, dz * 22f),
                        r = 0.88f, g = 0.14f, b = 0.98f,
                        radius = 0.62f, damage = 11f, fromEnemy = true, element = ElementPower.SHADOW,
                    )
                )
                if (dist < 14f) {
                    waves.add(EnergyWave(e.pos.x, 0.8f, e.pos.z, 1.2f, 14f, 0.78f, 0.12f, 0.98f, 0.85f))
                }
            } else if (!e.isBoss && dist < 10f && e.attackCooldown <= 0f && !isShieldActive && !isStealth && !inVehicle) {
                e.attackCooldown = 2.0f
                health = (health - 6f).coerceAtLeast(25f)
            }
        }
    }

    private fun stepMissionProgress() {
        val m = activeMission ?: return
        val hasAliveEnemies = enemies.any { it.alive }
        if (m.targetEnemies > 0 && hasAliveEnemies) return

        val wp = m.waypoints.getOrNull(waypointIndex)
        if (wp != null) {
            val reachRadius = if (m.isRace || inVehicle) 11f else 7.5f
            if (playerPos.distanceXZ(wp.x, wp.z) < reachRadius) {
                waypointIndex++
                if (waypointIndex >= m.waypoints.size) {
                    completeMission(m)
                } else {
                    sound.playCheckpoint()
                    showBanner("CHECKPOINT $waypointIndex / ${m.waypoints.size}")
                }
            }
        } else if (m.targetEnemies > 0 && !hasAliveEnemies) {
            completeMission(m)
        }
    }

    private fun completeMission(m: MissionDef) {
        credits += m.rewardCredits
        xp += m.rewardXp
        sound.playMissionComplete()
        showBanner("COMPLETED! +$${m.rewardCredits}")
        onMissionReward(m.id, m.rewardCredits, m.rewardXp)
        activeMission = null
        pushHud()
    }

    private fun updateCamera(dt: Float) {
        val av = activeVehicle
        if (av != null && cockpitCamera && !av.spec.isBike) {
            // Exact driver eye position inside the 3D cockpit
            val eyeLocalX = 0.36f
            val eyeLocalY = av.spec.clearance + 0.88f
            val eyeLocalZ = 0.08f
            val sinY = sin(av.yaw)
            val cosY = cos(av.yaw)
            cameraPos.set(
                av.pos.x + eyeLocalX * cosY + eyeLocalZ * sinY,
                av.pos.y + eyeLocalY,
                av.pos.z - eyeLocalX * sinY + eyeLocalZ * cosY,
            )
            cameraTarget.set(
                cameraPos.x + sinY * 22f,
                cameraPos.y - 0.5f,
                cameraPos.z + cosY * 22f,
            )
            return
        }

        val targetDist = when {
            av != null -> if (av.spec.isBike) 5.6f else 8.4f
            isFlying -> 9.2f
            else -> preferredCameraDistance
        }
        val focusY = if (av != null) av.pos.y + 1.35f else playerPos.y + 1.55f
        val focusX = if (av != null) av.pos.x else playerPos.x
        val focusZ = if (av != null) av.pos.z else playerPos.z

        var dist = targetDist
        val desiredX = focusX + sin(camYaw) * cos(camPitch) * dist
        val desiredY = focusY + sin(camPitch) * dist + 0.65f
        val desiredZ = focusZ + cos(camYaw) * cos(camPitch) * dist

        // Simple building camera collision pullback so camera never clips inside skyscrapers
        while (dist > 2.2f && collidesWithBuilding(
                focusX + sin(camYaw) * cos(camPitch) * dist,
                focusZ + cos(camYaw) * cos(camPitch) * dist,
                0.8f, focusY
            )
        ) {
            dist -= 1.0f
        }

        val cx = if (dist < targetDist) focusX + sin(camYaw) * cos(camPitch) * dist else desiredX
        val cz = if (dist < targetDist) focusZ + cos(camYaw) * cos(camPitch) * dist else desiredZ

        cameraPos.x = GlMath.damp(cameraPos.x, cx, 10f, dt)
        cameraPos.y = GlMath.damp(cameraPos.y, desiredY.coerceAtLeast(1.1f), 10f, dt)
        cameraPos.z = GlMath.damp(cameraPos.z, cz, 10f, dt)
        cameraTarget.set(focusX, focusY, focusZ)
    }

    private fun collidesWithBuilding(x: Float, z: Float, radius: Float, y: Float): Boolean {
        for (b in world.buildings) {
            if (!b.collides) continue
            if (y > b.topY) continue
            if (x > b.x - b.halfW - radius && x < b.x + b.halfW + radius &&
                z > b.z - b.halfD - radius && z < b.z + b.halfD + radius
            ) {
                return true
            }
        }
        return false
    }

    private fun currentDistrictName(): String {
        val d = GameCatalog.districts.minByOrNull {
            val dx = playerPos.x - it.centerX
            val dz = playerPos.z - it.centerZ
            dx * dx + dz * dz
        }
        return d?.name ?: "JNSP City"
    }

    private fun formatTime(): String {
        val h = currentHour.toInt() % 24
        val m = ((currentHour - currentHour.toInt()) * 60f).toInt().coerceIn(0, 59)
        return "%02d:%02d".format(h, m)
    }

    fun pushHud() {
        val av = activeVehicle
        val nearby = if (av == null) {
            vehicles.minByOrNull { it.pos.distanceXZ(playerPos.x, playerPos.z) }
                ?.takeIf { it.pos.distanceXZ(playerPos.x, playerPos.z) < 6.5f }
        } else null

        val speedKmh = if (av != null) (abs(av.speed) * av.spec.displaySpeedScale).toInt() else 0
        val gear = when {
            speedKmh < 2 -> 1
            speedKmh < 55 -> 1
            speedKmh < 105 -> 2
            speedKmh < 155 -> 3
            speedKmh < 210 -> 4
            speedKmh < 265 -> 5
            else -> 6
        }
        val rpm = if (av != null) ((abs(av.speed) / av.spec.maxSpeed) * 1.15f).coerceIn(0.08f, 1f) else 0f

        val target = currentMissionTarget()
        val distMeters = if (target != null) playerPos.distanceXZ(target.x, target.z).toInt() else 0
        val aliveCount = enemies.count { it.alive }
        val mission = activeMission
        val progressText = when {
            mission == null -> ""
            aliveCount > 0 -> "$aliveCount Targets Remaining"
            else -> "Checkpoint ${(waypointIndex + 1).coerceAtMost(mission.waypoints.size.coerceAtLeast(1))} / ${mission.waypoints.size}"
        }

        val boss = enemies.firstOrNull { it.alive && it.isBoss }
        onHudUpdate(
            HudSnapshot(
                health = health,
                maxHealth = maxHealth,
                energy = energy,
                maxEnergy = maxEnergy,
                armor = armor,
                playerX = playerPos.x,
                playerY = playerPos.y,
                playerZ = playerPos.z,
                playerYaw = playerYaw,
                districtName = currentDistrictName(),
                isFlying = isFlying,
                isWebSwinging = isWebSwinging,
                isShieldActive = isShieldActive,
                isDetectiveVision = detectiveVision,
                isStealth = isStealth,
                inVehicle = av != null,
                isBike = av?.spec?.isBike == true,
                vehicleName = av?.spec?.name ?: "",
                vehicleSpeedKmh = speedKmh,
                vehicleGear = gear,
                vehicleRpmRatio = rpm,
                vehicleDamage = av?.damage ?: 0f,
                cockpitCamera = cockpitCamera,
                canEnterVehicle = nearby != null,
                nearbyVehicleName = nearby?.spec?.name ?: "",
                nearbyVehicleIsBike = nearby?.spec?.isBike == true,
                powerCooldownRatio = (blastCooldown / 0.40f).coerceIn(0f, 1f),
                blastCooldownRatio = (blastCooldown / 0.40f).coerceIn(0f, 1f),
                waveCooldownRatio = (waveCooldown / 2.4f).coerceIn(0f, 1f),
                timeOfDayLabel = formatTime(),
                weatherLabel = weatherType.label,
                activeMissionTitle = activeMission?.title ?: "Free Roam",
                activeMissionObjective = if (aliveCount > 0) "Neutralize hostile targets" else activeMission?.objectiveHint ?: "Explore JNSP Universe or start a mission",
                activeMissionProgress = progressText,
                activeMissionTargetX = target?.x,
                activeMissionTargetZ = target?.z,
                missionDistanceMeters = distMeters,
                customWaypointX = customWaypointX,
                customWaypointZ = customWaypointZ,
                enemyCountAlive = aliveCount,
                missionBannerText = missionBannerText,
                credits = credits,
                xp = xp,
                vehicleMarkers = vehicles.filter { !it.isTraffic }.map { Triple(it.pos.x, it.pos.z, it.spec.isBike) },
                enemyMarkers = enemies.filter { it.alive && !it.isBoss }.map { it.pos.x to it.pos.z },
                selectedElement = selectedElement,
                realm = activeRealm,
                comboCount = comboCount,
                bossName = if (boss != null) "SHADOW WARRIOR" else null,
                bossHp = boss?.hp ?: 0f,
                bossMaxHp = boss?.maxHp ?: 1f,
                bossMarker = boss?.let { it.pos.x to it.pos.z },
                heroLevel = 1 + (xp / 500),
                jumpsRemaining = jumpsRemaining,
            )
        )
    }
}
